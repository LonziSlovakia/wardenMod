package sk.kormos.wardenway.block;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 12-28 Lonzi: the Brick Chest - an ordinary chest (27 slots, joins into a double chest, hoppers, comparators) in bricks.
 * Its one difference is for Copper Golems (GolemSorting): what they can store nowhere else goes here instead of back into the
 * copper chest, and what a Brick Chest already holds they bring straight to it.
 */
public class BrickChestBlock extends ChestBlock {
	public BrickChestBlock(final Properties properties) {
		super(() -> ModBlocks.BRICK_CHEST_ENTITY, SoundEvents.CHEST_OPEN, SoundEvents.CHEST_CLOSE, properties);
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new BrickChestBlockEntity(pos, state);
	}
}
