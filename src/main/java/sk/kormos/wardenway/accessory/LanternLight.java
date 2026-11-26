package sk.kormos.wardenway.accessory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import sk.kormos.wardenway.item.ModItems;

/**
 * Lantern charm (v1.6.1, smooth since v1.6.3 - Lonzi: "nech to nebliká drasticky, ease-in ease-out, a nech to zanecháva trail"):
 * the player is a walking torch. The game has no moving light, so invisible vanilla light blocks stand in the air:
 *   - at the head (the feet if the head is in something), and with a Claw / Double Claw in either hand where the player looks;
 *   - putting the bracelet on or off fades the light in or out over FADE_TICKS on an ease-in-out curve;
 *   - a spot the light leaves keeps glowing and fades out over TRAIL_TICKS, also ease-in-out - a trail behind a running
 *     player, and no dark gap in front of them.
 * Light has only 16 levels and every change re-lights the area around it, so levels are rounded to STEPS (6 instead of 15)
 * and a block is only touched when its level really changes; overlapping spots take the brightest.
 *
 * Only ever placed into air and only ever changed or removed where we placed it (PLACED); set without neighbour updates, so
 * observers and redstone don't notice. Gone after the fade when the bracelet comes off; at once on logout and server stop.
 */
public final class LanternLight {
	public static final int LEVEL = 15;                       // around the player: the brightest there is (v1.6.4 Lonzi: "trošku silnejšie")
	private static final int LOOK_LEVEL = 14;                 // where a Claw holder looks: like a torch
	private static final int UPDATE_EVERY_TICKS = 2;
	private static final int FADE_TICKS = 10;                 // on / off: 0.5 s
	private static final int TRAIL_TICKS = 20;                // a left spot dies out in 1 s
	private static final int[] STEPS = { 0, 3, 6, 9, 12, 14, 15 }; // the levels used
	private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	// How many light blocks were set or removed - read by PerformanceTest.
	public static long changes;

	private static final class Spot {
		private final BlockPos pos;
		private int age;

		private Spot(final BlockPos pos) {
			this.pos = pos;
		}
	}

	private static final class Glow {
		private ResourceKey<Level> dimension;
		private BlockPos head;
		private BlockPos look;
		private float on;                                  // 0 = off, 1 = fully on (before easing)
		private final List<Spot> trail = new ArrayList<>();
	}

	private static final Map<UUID, Glow> GLOWS = new HashMap<>();
	private static final Map<ResourceKey<Level>, Map<BlockPos, Integer>> PLACED = new HashMap<>();

	private LanternLight() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % UPDATE_EVERY_TICKS == 0) {
				tick(server);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			GLOWS.remove(handler.getPlayer().getUUID());
			apply(server, wantedLevels());
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			GLOWS.clear();
			apply(server, Map.of());
		});
	}

	public static boolean wearsLantern(final ServerPlayer player) {
		AccessoryContainer accessories = AccessoryContainer.of(player);
		return accessories.hasRing() && RingCharm.of(accessories.getItem(AccessoryContainer.RING)) == RingCharm.LANTERN;
	}

	private static void tick(final MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			boolean wearing = wearsLantern(player) && !player.isSpectator();
			Glow glow = GLOWS.get(player.getUUID());
			if (glow == null && !wearing) {
				continue;
			}
			if (glow == null) {
				glow = new Glow();
				GLOWS.put(player.getUUID(), glow);
			}
			follow(glow, player, wearing);
		}
		GLOWS.values().removeIf(glow -> glow.on <= 0 && glow.trail.isEmpty());
		apply(server, wantedLevels());
	}

	// Moves one player's glow along: the fade, a new head / look spot (the old one joins the trail), the trail ages.
	private static void follow(final Glow glow, final ServerPlayer player, final boolean wearing) {
		if (glow.dimension != player.level().dimension()) { // through a portal: start over there, the old lights just go
			glow.dimension = player.level().dimension();
			glow.head = null;
			glow.look = null;
			glow.trail.clear();
		}
		float step = (float) UPDATE_EVERY_TICKS / FADE_TICKS;
		glow.on = wearing ? Math.min(1, glow.on + step) : Math.max(0, glow.on - step);
		if (wearing) { // taken off: the light stays where it was and fades there
			glow.head = moveTo(glow, glow.head, headPos(player));
			glow.look = moveTo(glow, glow.look, holdsClaw(player) ? lookPos(player) : null);
		}
		for (Iterator<Spot> it = glow.trail.iterator(); it.hasNext();) {
			Spot spot = it.next();
			spot.age += UPDATE_EVERY_TICKS;
			if (spot.age >= TRAIL_TICKS) {
				it.remove();
			}
		}
	}

	private static BlockPos moveTo(final Glow glow, final BlockPos from, final BlockPos to) {
		if (from != null && !from.equals(to)) {
			glow.trail.add(new Spot(from));
		}
		return to;
	}

	// The level every spot should have now, per dimension; overlapping spots take the brightest.
	private static Map<ResourceKey<Level>, Map<BlockPos, Integer>> wantedLevels() {
		Map<ResourceKey<Level>, Map<BlockPos, Integer>> wanted = new HashMap<>();
		for (Glow glow : GLOWS.values()) {
			Map<BlockPos, Integer> levels = wanted.computeIfAbsent(glow.dimension, key -> new HashMap<>());
			float on = ease(glow.on);
			want(levels, glow.head, LEVEL * on);
			want(levels, glow.look, LOOK_LEVEL * on);
			for (Spot spot : glow.trail) {
				want(levels, spot.pos, LEVEL * on * (1 - ease((float) spot.age / TRAIL_TICKS)));
			}
		}
		return wanted;
	}

	private static void want(final Map<BlockPos, Integer> levels, final BlockPos pos, final float light) {
		int level = step(light);
		if (pos != null && level > 0) {
			levels.merge(pos, level, Math::max);
		}
	}

	// Ease-in-out (smoothstep): slow at the start and the end, quick in the middle.
	private static float ease(final float t) {
		return t * t * (3 - 2 * t);
	}

	// The nearest of STEPS.
	private static int step(final float level) {
		int best = 0;
		for (int candidate : STEPS) {
			if (Math.abs(candidate - level) < Math.abs(best - level)) {
				best = candidate;
			}
		}
		return best;
	}

	// Makes the world match: removes what's no longer wanted, sets what's new or changed - nothing else is touched.
	private static void apply(final MinecraftServer server, final Map<ResourceKey<Level>, Map<BlockPos, Integer>> wanted) {
		for (Map.Entry<ResourceKey<Level>, Map<BlockPos, Integer>> entry : PLACED.entrySet()) {
			ServerLevel level = server.getLevel(entry.getKey());
			Map<BlockPos, Integer> want = wanted.getOrDefault(entry.getKey(), Map.of());
			entry.getValue().entrySet().removeIf(placed -> {
				if (!want.containsKey(placed.getKey())) {
					setLight(level, placed.getKey(), 0);
					return true;
				}
				return false;
			});
		}
		for (Map.Entry<ResourceKey<Level>, Map<BlockPos, Integer>> entry : wanted.entrySet()) {
			ServerLevel level = server.getLevel(entry.getKey());
			Map<BlockPos, Integer> placed = PLACED.computeIfAbsent(entry.getKey(), key -> new HashMap<>());
			for (Map.Entry<BlockPos, Integer> want : entry.getValue().entrySet()) {
				Integer now = placed.get(want.getKey());
				if (now == null) {
					if (level != null && level.isLoaded(want.getKey()) && level.getBlockState(want.getKey()).isAir()) {
						setLight(level, want.getKey(), want.getValue());
						placed.put(want.getKey(), want.getValue());
					}
				} else if (now.intValue() != want.getValue()) {
					if (level != null && level.getBlockState(want.getKey()).is(Blocks.LIGHT)) {
						setLight(level, want.getKey(), want.getValue());
						placed.put(want.getKey(), want.getValue());
					} else {
						placed.remove(want.getKey()); // someone built there: not ours anymore
					}
				}
			}
		}
		PLACED.values().removeIf(Map::isEmpty);
	}

	// Level 0 = our light block goes away (only if it's still a light block).
	private static void setLight(final ServerLevel level, final BlockPos pos, final int lightLevel) {
		if (level == null || !level.isLoaded(pos)) {
			return;
		}
		if (lightLevel == 0) {
			if (level.getBlockState(pos).is(Blocks.LIGHT)) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
				changes++;
			}
		} else {
			level.setBlock(pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, lightLevel), FLAGS);
			changes++;
		}
	}

	// The head's block, or the feet's if the head is in something that isn't air or our light.
	private static BlockPos headPos(final ServerPlayer player) {
		BlockPos head = BlockPos.containing(player.getEyePosition());
		boolean free = player.level().getBlockState(head).isAir() || player.level().getBlockState(head).is(Blocks.LIGHT);
		return free ? head : player.blockPosition();
	}

	// In front of the block the player looks at, within reach - where a torch would go.
	private static BlockPos lookPos(final ServerPlayer player) {
		HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
		return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK ? block.getBlockPos().relative(block.getDirection()) : null;
	}

	private static boolean holdsClaw(final ServerPlayer player) {
		return player.getMainHandItem().is(ModItems.CLAW) || player.getMainHandItem().is(ModItems.DOUBLE_CLAW)
				|| player.getOffhandItem().is(ModItems.CLAW) || player.getOffhandItem().is(ModItems.DOUBLE_CLAW);
	}
}
