package sk.kormos.wardenway.block;

import com.mojang.serialization.MapCodec;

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
 * Siphoning Table (roadmap step 9): pulls one specific enchantment off an item into a book,
 * consuming a sponge (which becomes wet_sponge - dry it back in a furnace, vanilla already has
 * that smelting recipe, nothing to add there) in the process.
 *
 * Deliberately stateless, no BlockEntity: same as vanilla's own Stonecutter/Grindstone, the actual
 * item/book/sponge slots only exist transiently inside the open SiphoningTableMenu, nothing needs
 * to persist in the world when nobody has the menu open. Pattern (useWithoutItem + getMenuProvider
 * + SimpleMenuProvider) verified directly against decompiled StonecutterBlock.java, not guessed.
 */
public class SiphoningTableBlock extends Block {
	public static final MapCodec<SiphoningTableBlock> CODEC = simpleCodec(SiphoningTableBlock::new);
	private static final Component CONTAINER_TITLE = Component.translatable("container.wardenheart.siphoning_table");

	@Override
	protected MapCodec<SiphoningTableBlock> codec() {
		return CODEC;
	}

	public SiphoningTableBlock(final BlockBehaviour.Properties properties) {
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
				(containerId, inventory, menuPlayer) -> new SiphoningTableMenu(containerId, inventory, ContainerLevelAccess.create(level, pos)),
				CONTAINER_TITLE);
	}
}
