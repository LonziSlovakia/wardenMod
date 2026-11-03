package sk.kormos.wardenway.block;

import java.util.Map;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Warden Skull trophy: placeable on the floor or a wall, wearable on the head (Equippable on the item).
 *
 * Not built on vanilla SkullBlock on purpose: skull types are a hardcoded enum + SkullBlockRenderer
 * models, a custom type would need mixins. A plain block model (JSON elements, horns included) gets
 * the same look, and the worn version renders through CustomHeadLayer's item path - the same one the
 * carved pumpkin uses. Trade-off: only 4 floor rotations instead of the skulls' 16.
 *
 * FACE/FACING handling borrowed from GrindstoneBlock (also FaceAttached + canSurvive always true, so it
 * can float like vanilla skulls). Ceiling is never chosen on placement, see getStateForPlacement.
 */
public class WardenSkullBlock extends FaceAttachedHorizontalDirectionalBlock {
	public static final MapCodec<WardenSkullBlock> CODEC = simpleCodec(WardenSkullBlock::new);
	private static final VoxelShape FLOOR_SHAPE = Block.box(4.0, 0.0, 4.0, 12.0, 8.0, 12.0);
	private static final Map<Direction, VoxelShape> WALL_SHAPES = Shapes.rotateHorizontal(Block.box(4.0, 4.0, 8.0, 12.0, 12.0, 16.0));

	@Override
	protected MapCodec<WardenSkullBlock> codec() {
		return CODEC;
	}

	public WardenSkullBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FACE, AttachFace.FLOOR));
	}

	// Like vanilla skulls: clicking a wall side hangs it on the wall, anything else stands it on the floor facing the player.
	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		Direction clicked = context.getClickedFace();
		if (clicked.getAxis().isHorizontal()) {
			return this.defaultBlockState().setValue(FACE, AttachFace.WALL).setValue(FACING, clicked);
		}

		return this.defaultBlockState().setValue(FACE, AttachFace.FLOOR).setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos) {
		return true;
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return state.getValue(FACE) == AttachFace.WALL ? WALL_SHAPES.get(state.getValue(FACING)) : FLOOR_SHAPE;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, FACE);
	}
}
