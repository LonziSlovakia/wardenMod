package sk.kormos.wardenway.item;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import sk.kormos.wardenway.mixin.CropBlockAccessor;

/**
 * Warden hoe: right-clicking a mature crop harvests it (via destroyBlock, so it still goes
 * through vanilla's normal drop/Fortune/stat logic) and immediately replants it, consuming one
 * matching seed from the player's inventory if they have one - exactly like breaking + replanting
 * by hand, just in one click. Toggle mode (shared G-key/action-bar system from ToolModes) switches
 * between a single crop and the whole connected field of the same crop type at once.
 *
 * Right-click, not break: the user wants this to feel like "use the hoe on a crop", not
 * "break the crop with a hoe" - and UseBlockCallback fires before the block would ever be mined,
 * so there's no separate break event to also guard against here (unlike ToolModes/EchoShears,
 * which hook PlayerBlockBreakEvents.AFTER and need a re-entrancy guard because destroyBlock()
 * re-fires that event; this class calls destroyBlock() too, but nothing here listens for
 * PlayerBlockBreakEvents itself, so no such recursion is possible).
 *
 * Only CropBlock (wheat/carrots/potatoes/beetroot - verified via decompiled source, all four
 * extend it and override getBaseSeedId/getAgeProperty) is handled. Nether wart and pumpkin/melon
 * stems use unrelated block classes and aren't in scope for "harvest+replant a field" the way the
 * user described it.
 */
public class HoeHarvest {
	// Fields are naturally bounded by farmland extent, unlike the shovel's open-ended terrain
	// flood fill - so unlike ToolModes.layerPositions this doesn't need a fixed-shape fallback,
	// just a generous safety cap. This limit (and area mode's very existence, since the user only
	// specified "single crop" vs "whole field") is this session's own reasonable-default call.
	private static final int FIELD_LIMIT = 128;
	// How far straight up/down (same X/Z), from the clicked block only, the flood fill probes for
	// a stacked farm layer - see fieldPositions()'s comment for why this isn't just 1 block.
	private static final int VERTICAL_REACH = 10;
	private static final Direction[] HORIZONTAL_DIRECTIONS =
			{ Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST };
	private static boolean processing = false;

	public static void register() {
		UseBlockCallback.EVENT.register(HoeHarvest::onUseBlock);
	}

	private static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hitResult) {
		if (processing || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.PASS;
		}

		ItemStack held = serverPlayer.getMainHandItem();
		if (held.getItem() != ModItems.WARDEN_HOE) {
			return InteractionResult.PASS;
		}

		BlockPos pos = hitResult.getBlockPos();
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof CropBlock cropBlock) || !cropBlock.isMaxAge(state)) {
			return InteractionResult.PASS;
		}

		boolean areaMode = held.getOrDefault(ModDataComponents.TOOL_MODE, 0) == 1;
		List<BlockPos> targets = new ArrayList<>();
		targets.add(pos);
		if (areaMode) {
			targets.addAll(fieldPositions(level, pos, cropBlock));
		}

		processing = true;
		try {
			for (BlockPos target : targets) {
				harvestAndReplant(level, serverPlayer, target);
			}
		} finally {
			processing = false;
		}

		return InteractionResult.SUCCESS;
	}

	private static void harvestAndReplant(Level level, ServerPlayer player, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof CropBlock cropBlock) || !cropBlock.isMaxAge(state)) {
			return;
		}

		Item seedItem = ((CropBlockAccessor) cropBlock).wardenheart$getBaseSeedId().asItem();
		boolean canReplant = consumeSeed(player, seedItem);

		player.gameMode.destroyBlock(pos);

		if (canReplant) {
			level.setBlockAndUpdate(pos, cropBlock.getStateForAge(0));
		}
	}

	private static boolean consumeSeed(ServerPlayer player, Item seedItem) {
		if (player.hasInfiniteMaterials()) {
			return true;
		}

		int slot = player.getInventory().findSlotMatchingItem(new ItemStack(seedItem));
		if (slot < 0) {
			return false;
		}

		player.getInventory().removeItem(slot, 1);
		return true;
	}

	private static List<BlockPos> fieldPositions(Level level, BlockPos origin, CropBlock originCrop) {
		Block cropType = originCrop;
		Set<BlockPos> visited = new HashSet<>();
		Deque<BlockPos> queue = new ArrayDeque<>();
		List<BlockPos> mature = new ArrayList<>();

		visited.add(origin);
		queue.add(origin);

		// Absolute vertical reach measured from the CLICKED block only (not chained hop-to-hop) -
		// catches a stacked-layer farm (e.g. a glass-floored tower) up to VERTICAL_REACH blocks
		// above/below where you clicked, even though the layers aren't directly touching, without
		// letting many such layers chain into an unbounded total height.
		for (int dy = -VERTICAL_REACH; dy <= VERTICAL_REACH; dy++) {
			if (dy == 0) {
				continue;
			}

			BlockPos vertical = origin.above(dy);
			if (!visited.add(vertical)) {
				continue;
			}

			BlockState verticalState = level.getBlockState(vertical);
			if (!verticalState.is(cropType)) {
				continue;
			}

			queue.add(vertical);
			if (originCrop.isMaxAge(verticalState)) {
				mature.add(vertical);
			}
		}

		while (!queue.isEmpty() && mature.size() < FIELD_LIMIT) {
			BlockPos current = queue.poll();
			for (Direction direction : HORIZONTAL_DIRECTIONS) {
				BlockPos neighbor = current.relative(direction);
				if (!visited.add(neighbor)) {
					continue;
				}

				BlockState neighborState = level.getBlockState(neighbor);
				if (!neighborState.is(cropType)) {
					continue;
				}

				// Keep traversing through immature plants too - they're still part of the same
				// field, just not ready yet - but only mature ones get harvested. Purely
				// horizontal here - the vertical jump only happens once, from origin, above.
				queue.add(neighbor);
				if (originCrop.isMaxAge(neighborState)) {
					mature.add(neighbor);
				}
			}
		}

		return mature;
	}
}
