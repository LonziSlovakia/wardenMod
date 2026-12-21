package sk.kormos.wardenway.item;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The shared area-mining mode toggle (roadmap step 8): a single keybind cycles whichever warden
 * tool is currently held through its own mode list, shown in the action bar, and stored on the
 * tool's own ItemStack (ModDataComponents.TOOL_MODE).
 *
 * Two Mixin/event hooks work off the SAME pattern computation (computePatternPositions below),
 * so "what's in the pattern" is defined exactly once:
 *   - BlockStateMixin (pre-break): makes the whole pattern take as long to break as its single
 *     slowest member, instead of instant-breaking the moment the targeted block's own time is up.
 *   - onBlockBroken (post-break, this class): actually destroys the rest of the pattern once the
 *     targeted block finally breaks, via ServerPlayerGameMode#destroyBlock(BlockPos) - the exact
 *     same method vanilla itself uses for a normal player break, so tool checks, Fortune, Silk
 *     Touch, XP and stats all just work identically to breaking each block by hand.
 *
 * IMPORTANT: destroyBlock() re-fires PlayerBlockBreakEvents.AFTER for each block it breaks -
 * including the extra ones WE break here. Without a re-entrancy guard, breaking the first extra
 * block would trigger onBlockBroken() again, starting its OWN pattern pass, breaking more blocks,
 * re-triggering again... (confirmed in-game: this crashed with a StackOverflowError on first real
 * use of 3x3 mode). PROCESSING guards against exactly that.
 *
 * computePatternPositions() takes a plain Player, not ServerPlayer, deliberately: the "slow down
 * to the hardest block" logic (BlockStateMixin) needs to run for BOTH the server's authoritative
 * ServerPlayer AND the client's own LocalPlayer, because the client predicts mining-crack progress
 * independently of the server for responsiveness. Gating this on ServerPlayer only "fixed" the
 * server-side timing while leaving the client's crack overlay completing at the unmodified,
 * un-slowed speed - visually indistinguishable from it not working at all, which is what got
 * reported. onBlockBroken (the part that actually destroys blocks) still requires ServerPlayer,
 * since only the server is allowed to mutate the world.
 *
 * Hoe auto-harvest/replant is NOT part of this - it needs completely different logic (crop age,
 * seed inventory) and is intentionally left for a separate pass.
 */
public class ToolModes {
	private static final int VEIN_LIMIT = 64;
	private static final int TREE_LIMIT = 150;
	private static final int LAYER_FILL_LIMIT = 100; // "10x10" as a block count, not a literal square
	private static final int LAYER_FALLBACK_RADIUS = 3; // 7x7 (3 either side of origin)
	private static final Direction[] HORIZONTAL_DIRECTIONS =
			{ Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST };

	// Fabric Convention Tags' umbrella ore tag (coal/copper/diamond/emerald/gold/iron/lapis/
	// netherite_scrap/quartz/redstone, both stone and deepslate variants) - vanilla itself has no
	// single combined "ores" block tag, only per-metal ones, so this is the right source for
	// "is this an ore at all" rather than hand-listing every ore block ourselves.
	private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores"));

	// Ground vs. inventory for area-mining drops - the agreed default is ground (matches a normal
	// break), same as vanilla. Flip to true to have them go straight into the player's inventory
	// instead (falls back to a normal ground drop if the inventory is full).
	private static final boolean COLLECT_DROPS_TO_INVENTORY = false;

	private static boolean processingBreak = false;

	// Last main-hand Item seen per player, purely to detect "just switched TO a warden tool" for
	// the mode reminder below - not persisted, rebuilt from whatever's in hand on first tick/join.
	private static final Map<UUID, Item> lastHeldItem = new HashMap<>();

	// Mode lists per warden tool, in cycle order. The lang-key suffix doubles as the switch key
	// in computePatternPositions() below - keep them in sync if you rename one.
	private static final Map<Item, List<String>> MODES = Map.of(
			ModItems.WARDEN_PICKAXE, List.of("single", "area_3x3", "vein"),
			ModItems.WARDEN_AXE, List.of("single", "tree_capitator"),
			ModItems.WARDEN_SHOVEL, List.of("single", "area_soft"),
			ModItems.WARDEN_HOE, List.of("single", "area"),
			ModItems.WARDEN_BOW, List.of("single", "sonic"),
			ModItems.BUILDER_WAND, List.of("wand_single", "wand_fill", "wand_swap", "wand_rotate"),
			ModItems.MASON_PLAN, List.of("plan_animals", "plan_trees", "plan_farm", "plan_build", "plan_mine")
	);

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(ToggleToolModePayload.TYPE, ToggleToolModePayload.CODEC);
		// Fabric guarantees this handler runs on the server thread already, so it can safely
		// touch the world/inventory directly - no manual scheduling needed.
		ServerPlayNetworking.registerGlobalReceiver(ToggleToolModePayload.TYPE, (payload, context) -> cycleMode(context.player()));
		PayloadTypeRegistry.serverboundPlay().register(ToggleToolPlanePayload.TYPE, ToggleToolPlanePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ToggleToolPlanePayload.TYPE, (payload, context) -> flipPlane(context.player()));
		PlayerBlockBreakEvents.AFTER.register(ToolModes::onBlockBroken);
		ServerTickEvents.END_SERVER_TICK.register(ToolModes::onServerTick);
		ServerPlayConnectionEvents.DISCONNECT.register((listener, server) -> lastHeldItem.remove(listener.player.getUUID()));
	}

	private static void cycleMode(ServerPlayer player) {
		ItemStack held = player.getMainHandItem();
		List<String> modes = MODES.get(held.getItem());
		if (modes == null) {
			return;
		}

		int next = (held.getOrDefault(ModDataComponents.TOOL_MODE, 0) + 1) % modes.size();
		held.set(ModDataComponents.TOOL_MODE, next);
		announceMode(player, held, modes, next);
	}

	// 12-21 Lonzi: R with the Warden Pickaxe in its 3x3 mode - upright <-> flat. In any other mode (or tool) R does nothing.
	public static void flipPlane(ServerPlayer player) {
		ItemStack held = player.getMainHandItem();
		List<String> modes = MODES.get(held.getItem());
		int index = held.getOrDefault(ModDataComponents.TOOL_MODE, 0);
		if (modes == null || !"area_3x3".equals(modes.get(index))) {
			return;
		}
		held.set(ModDataComponents.TOOL_PLANE, 1 - held.getOrDefault(ModDataComponents.TOOL_PLANE, 0));
		announceMode(player, held, modes, index);
	}

	// Reminds the player which mode is active whenever a warden tool WITH modes newly becomes
	// their main-hand item - hotbar switch, pickup, item swap, anything - same action-bar message
	// the G-key toggle already shows, just triggered by a held-item change instead of a keypress.
	// No dedicated "player switched held item" Fabric event exists, so this polls once a
	// server tick (cheap: one Item reference compare per online player) rather than hooking every
	// individual way a held item can change (hotbar scroll, drop-and-pick-up, /give, dispensers...).
	private static void onServerTick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ItemStack held = player.getMainHandItem();
			Item current = held.getItem();
			Item previous = lastHeldItem.put(player.getUUID(), current);
			if (current == previous) {
				continue;
			}

			List<String> modes = MODES.get(current);
			if (modes != null) {
				announceMode(player, held, modes, held.getOrDefault(ModDataComponents.TOOL_MODE, 0));
			} else if (previous != null && MODES.containsKey(previous)) {
				// Switched AWAY from a mode tool to something without modes - clear the toast
				// immediately (an empty overlay message renders nothing) instead of leaving the
				// old "Mode: X" text to sit there for its usual few-second fade.
				player.sendOverlayMessage(Component.empty());
			}
		}
	}

	private static void announceMode(ServerPlayer player, ItemStack held, List<String> modes, int index) {
		String mode = modes.get(index);
		if (mode.equals("area_3x3")) {   // "Mode: 3x3 upright (R: flat)"
			mode += held.getOrDefault(ModDataComponents.TOOL_PLANE, 0) == 1 ? "_flat" : "_upright";
		}
		player.sendOverlayMessage(Component.translatable("wardenheart.tool_mode." + mode));
	}

	/**
	 * The full set of extra positions (NOT including origin) that the player's current tool+mode
	 * would additionally affect for a break starting at origin, or an empty list if the mode is
	 * "single"/not applicable/the origin block doesn't qualify (e.g. vein mode on a non-ore).
	 * Called both by BlockStateMixin (to slow the whole pattern to its hardest member) and by
	 * onBlockBroken below (to actually break the rest once the targeted block finally gives way) -
	 * kept as one method so both agree on exactly the same set of blocks.
	 */
	public static List<BlockPos> computePatternPositions(Level level, Player player, BlockPos origin, BlockState originState) {
		ItemStack held = player.getMainHandItem();
		List<String> modes = MODES.get(held.getItem());
		if (modes == null) {
			return List.of();
		}

		String mode = modes.get(held.getOrDefault(ModDataComponents.TOOL_MODE, 0));
		return switch (mode) {
			case "area_3x3" -> planePositions(player, origin, held.getOrDefault(ModDataComponents.TOOL_PLANE, 0) == 1);
			case "area_soft" -> layerPositions(level, player, origin, originState);
			case "vein" -> originState.is(ORES) ? connectedPositions(level, origin, originState, VEIN_LIMIT) : List.of();
			case "tree_capitator" -> originState.is(BlockTags.LOGS) ? connectedPositions(level, origin, originState, TREE_LIMIT) : List.of();
			default -> List.of();
		};
	}

	private static void onBlockBroken(Level level, Player player, BlockPos pos, BlockState state, BlockEntity entity) {
		if (processingBreak || !(player instanceof ServerPlayer serverPlayer)) {
			return;
		}

		List<BlockPos> pattern = computePatternPositions(level, serverPlayer, pos, state);
		if (pattern.isEmpty()) {
			return;
		}

		processingBreak = true;
		try {
			for (BlockPos extra : pattern) {
				// unbreakable blocks (bedrock, Frozen Cache) stay - destroyBlock itself doesn't check hardness
				if (!level.getBlockState(extra).isAir() && level.getBlockState(extra).getDestroySpeed(level, extra) >= 0.0F) {
					serverPlayer.gameMode.destroyBlock(extra);
					if (COLLECT_DROPS_TO_INVENTORY) {
						collectNearbyDrops(level, serverPlayer, extra);
					}
				}
			}
		} finally {
			processingBreak = false;
		}
	}

	// The 8 positions around pos lying in the plane perpendicular to the direction the player
	// approached from (i.e. mining straight into a wall gives a 3x3 in that wall's plane).
	// 12-21 Lonzi: no longer guessed from where you look - flat = a floor / ceiling layer, upright = a wall across the way you face
	// (also when you look down at the floor: then it cuts a slice down into it). R flips it (flipPlane).
	private static List<BlockPos> planePositions(Player player, BlockPos pos, boolean flat) {
		Direction.Axis axis = flat ? Direction.Axis.Y : player.getDirection().getAxis();

		List<BlockPos> positions = new ArrayList<>(8);
		for (int a = -1; a <= 1; a++) {
			for (int b = -1; b <= 1; b++) {
				if (a == 0 && b == 0) {
					continue;
				}

				positions.add(switch (axis) {
					case X -> pos.offset(0, a, b);
					case Y -> pos.offset(a, 0, b);
					case Z -> pos.offset(a, b, 0);
				});
			}
		}

		return positions;
	}

	// Shovel's "area_soft" mode: flood fills the single horizontal layer origin sits on (only
	// N/S/E/W neighbors, never up/down - a real terrain "level this patch of ground" tool, not a
	// digger), matching any shovel-mineable block (mixed dirt/grass/sand all count, not just
	// origin's own exact type - deliberately looser than vein/tree's same-Block requirement).
	//
	// If the connected patch turns out bigger than LAYER_FILL_LIMIT (e.g. the middle of an open
	// field with no natural edge), the flood fill is abandoned entirely in favor of a fixed 7x7
	// centered on origin at the same Y - an arbitrary truncation of the flood fill would just
	// carve a random-looking bite out of the field, where a fixed square is at least predictable.
	private static List<BlockPos> layerPositions(Level level, Player player, BlockPos origin, BlockState originState) {
		if (!originState.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
			return List.of();
		}

		Set<BlockPos> visited = new HashSet<>();
		visited.add(origin);
		Deque<BlockPos> queue = new ArrayDeque<>();
		queue.add(origin);
		List<BlockPos> found = new ArrayList<>();

		while (!queue.isEmpty() && found.size() <= LAYER_FILL_LIMIT) {
			BlockPos current = queue.poll();
			for (Direction direction : HORIZONTAL_DIRECTIONS) {
				BlockPos neighbor = current.relative(direction);
				if (!visited.add(neighbor)) {
					continue;
				}

				if (level.getBlockState(neighbor).is(BlockTags.MINEABLE_WITH_SHOVEL)) {
					found.add(neighbor);
					queue.add(neighbor);
					if (found.size() > LAYER_FILL_LIMIT) {
						break;
					}
				}
			}
		}

		if (found.size() > LAYER_FILL_LIMIT) {
			return fixedLayerSquare(level, player, origin);
		}

		return found;
	}

	// Fixed 7 (forward) x 7 (3 left + 3 right) area at origin's Y level, starting AT origin and
	// extending only in the direction the player is currently facing horizontally - not centered
	// front/back like planePositions' wall pattern, since "in front of me" for a ground-leveling
	// tool means forward, not forward-and-behind. Filtered to shovel-mineable blocks so it
	// doesn't try to break air or something unrelated on an uneven patch.
	private static List<BlockPos> fixedLayerSquare(Level level, Player player, BlockPos origin) {
		Direction forward = player.getDirection();
		Direction right = forward.getClockWise();

		List<BlockPos> positions = new ArrayList<>();
		for (int ahead = 0; ahead < 2 * LAYER_FALLBACK_RADIUS + 1; ahead++) {
			for (int lateral = -LAYER_FALLBACK_RADIUS; lateral <= LAYER_FALLBACK_RADIUS; lateral++) {
				if (ahead == 0 && lateral == 0) {
					continue;
				}

				BlockPos pos = origin.relative(forward, ahead).relative(right, lateral);
				if (level.getBlockState(pos).is(BlockTags.MINEABLE_WITH_SHOVEL)) {
					positions.add(pos);
				}
			}
		}

		return positions;
	}

	// Flood fill over 6-face-adjacent blocks matching the exact same Block as origin, up to
	// limit blocks. The caller already checked origin qualifies (is an ore / is a log) - this
	// only follows the SAME specific block further (e.g. an iron_ore vein won't bleed into an
	// adjacent diamond_ore, and vein mining can never bleed into surrounding stone/deepslate,
	// since those aren't the same Block as the ore that was targeted).
	// Public: also reused by EchoShears for its bulk-leaf-clear ability, which needs the exact
	// same "flood fill same Block type" logic but isn't one of the toggleable tool modes above.
	public static List<BlockPos> connectedPositions(Level level, BlockPos origin, BlockState originState, int limit) {
		Block targetBlock = originState.getBlock();
		Set<BlockPos> visited = new HashSet<>();
		visited.add(origin);
		Deque<BlockPos> queue = new ArrayDeque<>();
		queue.add(origin);
		List<BlockPos> found = new ArrayList<>();

		while (!queue.isEmpty() && found.size() < limit) {
			BlockPos current = queue.poll();
			for (Direction direction : Direction.values()) {
				BlockPos neighbor = current.relative(direction);
				if (!visited.add(neighbor)) {
					continue;
				}

				if (level.getBlockState(neighbor).is(targetBlock)) {
					found.add(neighbor);
					queue.add(neighbor);
					if (found.size() >= limit) {
						break;
					}
				}
			}
		}

		return found;
	}

	private static void collectNearbyDrops(Level level, ServerPlayer player, BlockPos pos) {
		for (ItemEntity itemEntity : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(0.5))) {
			ItemStack stack = itemEntity.getItem();
			if (player.getInventory().add(stack)) {
				itemEntity.discard();
			}
		}
	}
}
