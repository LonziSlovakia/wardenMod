package sk.kormos.wardenway.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import sk.kormos.wardenway.item.ModItems;

/**
 * Pearl Clam (v1.5): lies on the floor of the (not warm) oceans, slightly open, with a glowing Pearl inside - a small point
 * of light down in the dark. Right-click: it gives you the Pearl, then its lid sinks shut (LID 4 -> 0, a few bubbles) and goes dark; a new Pearl grows
 * in about a Minecraft day (random ticks). A hand does nothing to it - only a pickaxe breaks it (the Pearl drops,
 * the clam itself only with Silk Touch).
 */
public class PearlClamBlock extends Block implements SimpleWaterloggedBlock {
	public static final BooleanProperty HAS_PEARL = BooleanProperty.create("has_pearl");
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
	// how far the lid is open, 4 = open (with or without the Pearl), 0 = shut; it closes one step every CLOSE_STEP_TICKS
	public static final IntegerProperty LID = IntegerProperty.create("lid", 0, 4);
	private static final int CLOSE_STEP_TICKS = 5;
	public static final int PEARL_LIGHT = 6;
	// a random tick comes about every 68 s; 1 in 18 = about one Minecraft day (20 min) to grow a new Pearl
	private static final int REGROW_CHANCE = 18;
	private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 4.5, 13.0);

	public PearlClamBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(HAS_PEARL, false).setValue(LID, 0).setValue(WATERLOGGED, false));
	}


	@Override
	public @Nullable BlockState getStateForPlacement(final BlockPlaceContext context) {
		boolean water = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;
		return this.defaultBlockState().setValue(WATERLOGGED, water);
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult) {
		if (!state.getValue(HAS_PEARL)) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel server) {
			// the Pearl goes first, then the lid sinks shut step by step (tick), letting out a few bubbles
			server.setBlock(pos, state.setValue(HAS_PEARL, false).setValue(LID, 4), 3);
			server.scheduleTick(pos, this, CLOSE_STEP_TICKS);
			ItemStack pearl = new ItemStack(ModItems.PEARL);
			if (!player.getInventory().add(pearl)) {
				dropInFront(player, pearl);
			}
			server.playSound(null, pos, SoundEvents.SHULKER_OPEN, SoundSource.BLOCKS, 0.6F, 1.6F);
			server.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.4F);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void tick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		int lid = state.getValue(LID);
		if (state.getValue(HAS_PEARL) || lid == 0) {
			return;
		}
		level.setBlock(pos, state.setValue(LID, lid - 1), 3);
		if (state.getValue(WATERLOGGED)) {
			level.sendParticles(ParticleTypes.BUBBLE, pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.35, lid == 1 ? 5 : 1, 0.15, 0.03, 0.1, 0.02);
		}
		if (lid == 1) {
			level.playSound(null, pos, SoundEvents.SHULKER_CLOSE, SoundSource.BLOCKS, 0.35F, 1.7F);
		} else {
			level.scheduleTick(pos, this, CLOSE_STEP_TICKS);
		}
	}

	@Override
	protected boolean isRandomlyTicking(final BlockState state) {
		return !state.getValue(HAS_PEARL);
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (state.getValue(WATERLOGGED) && random.nextInt(REGROW_CHANCE) == 0) {
			level.setBlock(pos, state.setValue(HAS_PEARL, true).setValue(LID, 4), 3);
		}
	}

	// Bare hands (and anything but a pickaxe) don't even scratch it.
	@Override
	protected float getDestroyProgress(final BlockState state, final Player player, final BlockGetter level, final BlockPos pos) {
		return player.getMainHandItem().is(ItemTags.PICKAXES) ? super.getDestroyProgress(state, player, level, pos) : 0.0F;
	}

	@Override
	protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos) {
		BlockPos below = pos.below();
		return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
	}

	@Override
	protected BlockState updateShape(final BlockState state, final LevelReader level, final ScheduledTickAccess ticks, final BlockPos pos,
			final Direction directionToNeighbour, final BlockPos neighbourPos, final BlockState neighbourState, final RandomSource random) {
		if (!state.canSurvive(level, pos)) {
			return Blocks.AIR.defaultBlockState();
		}
		if (state.getValue(WATERLOGGED)) {
			ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		}
		return super.updateShape(state, level, ticks, pos, directionToNeighbour, neighbourPos, neighbourState, random);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected FluidState getFluidState(final BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(state);
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(HAS_PEARL, LID, WATERLOGGED);
	}

	// In front of the player, like a dropped item (26.4's Player.drop also swings the arm).
	private static void dropInFront(final net.minecraft.world.entity.player.Player player, final net.minecraft.world.item.ItemStack stack) {
		net.minecraft.world.entity.item.ItemEntity entity = player.createItemStackToDrop(stack, false, false);
		if (entity != null) {
			player.level().addFreshEntity(entity);
		}
	}
}
