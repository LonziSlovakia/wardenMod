package sk.kormos.wardenway.block;


import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import org.jspecify.annotations.Nullable;

/**
 * 12-21 Lonzi: the Decrafting Table - any crafting recipe backwards (Decrafting, DecraftingTableMenu). Not craftable: it is
 * buried in trail ruins (DecraftingLoot - a rare find in their suspicious gravel). No BlockEntity, same as the Siphoning Table.
 */
public class DecraftingTableBlock extends Block {
	private static final Component CONTAINER_TITLE = Component.translatable("container.wardenheart.decrafting_table");


	public DecraftingTableBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult) {
		if (!level.isClientSide()) {
			player.openMenu(state.getMenuProvider(level, pos));
		}

		return InteractionResult.SUCCESS;
	}

	@Override
	protected @Nullable MenuProvider getMenuProvider(final BlockState state, final Level level, final BlockPos pos) {
		return new SimpleMenuProvider(
				(containerId, inventory, menuPlayer) -> new DecraftingTableMenu(containerId, inventory, ContainerLevelAccess.create(level, pos)),
				CONTAINER_TITLE);
	}
}
