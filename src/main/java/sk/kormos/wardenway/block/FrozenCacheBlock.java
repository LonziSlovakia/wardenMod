package sk.kormos.wardenway.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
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
 * Frozen Cache (v1.5): something frozen in the heart of an iceberg or an icy peak, wrapped in Deep Ice (FrozenCacheFeature).
 * It has to be melted (FrozenCacheBlockEntity): heat close by - a torch, lantern, campfire, fire, lava, a lit furnace, or a
 * player holding a torch or lantern, or a burning player - or, very slowly, the open sun. Fire counts only while it burns. While it melts (MELT 0-3) the item slowly comes out of
 * the side the heat is on, like from Suspicious Sand, and at the end it drops. Only Silk Touch digs it out - with the item
 * still inside, so it can be carried away. Creative: right-click with an item to freeze that item inside.
 */
public class FrozenCacheBlock extends BaseEntityBlock {
	public static final MapCodec<FrozenCacheBlock> CODEC = simpleCodec(FrozenCacheBlock::new);
	public static final IntegerProperty MELT = IntegerProperty.create("melt", 0, 3);

	public FrozenCacheBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(MELT, 0));
	}

	@Override
	protected MapCodec<? extends BaseEntityBlock> codec() {
		return CODEC;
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

	// Frozen too hard for anything but Silk Touch - melt it, or carry it away whole.
	@Override
	protected float getDestroyProgress(final BlockState state, final Player player, final BlockGetter level, final BlockPos pos) {
		return hasSilkTouch(player, player.getMainHandItem()) ? super.getDestroyProgress(state, player, level, pos) : 0.0F;
	}

	public static boolean hasSilkTouch(final Player player, final ItemStack tool) {
		return EnchantmentHelper.getItemEnchantmentLevel(
				player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), tool) > 0;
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
