package sk.kormos.wardenway.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

// The Brick Chest's contents - a vanilla chest's, under its own name (and its own type, so the renderer knows its texture).
public class BrickChestBlockEntity extends ChestBlockEntity {
	public BrickChestBlockEntity(final BlockPos pos, final BlockState state) {
		super(ModBlocks.BRICK_CHEST_ENTITY, pos, state);
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("container.wardenheart.brick_chest");
	}
}
