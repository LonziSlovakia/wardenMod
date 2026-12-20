package sk.kormos.wardenway.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Frozen Cache (v1.5): something frozen in the heart of an iceberg or an icy peak, wrapped in blue ice (FrozenCacheFeature; our Deep Ice until 12-20).
 * It has to be melted (FrozenCacheBlockEntity): heat close by - a torch, lantern, campfire, fire, lava, a lit furnace, or a
 * player holding a torch or lantern, or a burning player - or, very slowly, the open sun. Fire counts only while it burns. While it melts (MELT 0-3) the item slowly comes out of
 * the side the heat is on, like from Suspicious Sand, and at the end it drops. 12-20 Lonzi: it can't be broken at all (not even
 * with Silk Touch, explosions or pistons) - the only way in is melting it. Creative: right-click with an item to freeze that item inside.
 */
public class FrozenCacheBlock extends BaseEntityBlock {
	public static final IntegerProperty MELT = IntegerProperty.create("melt", 0, 3);

	public FrozenCacheBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(MELT, 0));
	}


	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(MELT);
	}

	@Override
	public @Nullable BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new FrozenCacheBlockEntity(pos, state);
	}

	@Override
	protected RenderShape getRenderShape(final BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() ? null : createTickerHelper(type, ModBlocks.FROZEN_CACHE_ENTITY, FrozenCacheBlockEntity::serverTick);
	}

	// Creative only: right-click with an item freezes a copy of it inside (replaces what was there).
	@Override
	protected InteractionResult useItemOn(final ItemStack stack, final BlockState state, final Level level, final BlockPos pos, final Player player,
			final InteractionHand hand, final BlockHitResult hitResult) {
		if (!player.isCreative() || !(level.getBlockEntity(pos) instanceof FrozenCacheBlockEntity cache)) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (!level.isClientSide()) {
			cache.setItem(stack.copy());
			player.sendOverlayMessage(Component.translatable("block.wardenheart.frozen_cache.set", stack.getHoverName()));
		}
		return InteractionResult.SUCCESS;
	}
}
