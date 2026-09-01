package sk.kormos.wardenway.block;

import java.util.Optional;
import java.util.function.Predicate;

import org.apache.commons.lang3.mutable.MutableInt;
import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Direct adaptation of vanilla's PortalShape (net.minecraft.world.level.portal.PortalShape) for
 * the Ancient Portal: same algorithm line-for-line, only the frame material changed (reinforced_
 * deepslate instead of obsidian) and the block it stamps down (ModBlocks.ANCIENT_PORTAL instead
 * of Blocks.NETHER_PORTAL).
 *
 * A full re-adaptation rather than reuse, because PortalShape's FRAME predicate is a private
 * static final field hardcoded to Blocks.OBSIDIAN with no injection point, and its constructor is
 * private - there's no way to subclass or configure it. Copying it was the only option once that
 * was confirmed (checked the decompiled source directly, not guessed).
 *
 * Deliberately does NOT duplicate PortalShape#getRelativePosition/findCollisionFreePosition -
 * those are only used by the *destination*-side teleport math in NetherPortalBlock (finding/
 * carving the exit portal in the Nether), which AncientPortalBlock inherits unmodified from
 * NetherPortalBlock and which still correctly calls vanilla's own PortalShape for that, since the
 * exit side is always a normal obsidian portal regardless of how the entry side was framed.
 */
public class AncientPortalShape {
	private static final int MIN_WIDTH = 2;
	public static final int MAX_WIDTH = 21;
	private static final int MIN_HEIGHT = 3;
	public static final int MAX_HEIGHT = 21;
	private static final BlockBehaviour.StatePredicate FRAME = (state, level, pos) -> state.is(Blocks.REINFORCED_DEEPSLATE);

	private final Direction.Axis axis;
	private final Direction rightDir;
	private final int numPortalBlocks;
	private final BlockPos bottomLeft;
	private final int height;
	private final int width;

	private AncientPortalShape(
			final Direction.Axis axis, final int portalBlockCount, final Direction rightDir, final BlockPos bottomLeft, final int width, final int height) {
		this.axis = axis;
		this.numPortalBlocks = portalBlockCount;
		this.rightDir = rightDir;
		this.bottomLeft = bottomLeft;
		this.width = width;
		this.height = height;
	}

	public static Optional<AncientPortalShape> findEmptyPortalShape(final LevelAccessor level, final BlockPos pos, final Direction.Axis preferredAxis) {
		return findPortalShape(level, pos, shape -> shape.isValid() && shape.numPortalBlocks == 0, preferredAxis);
	}

	public static Optional<AncientPortalShape> findPortalShape(
			final LevelAccessor level, final BlockPos pos, final Predicate<AncientPortalShape> isValid, final Direction.Axis preferredAxis) {
		Optional<AncientPortalShape> firstAxis = Optional.of(findAnyShape(level, pos, preferredAxis)).filter(isValid);
		if (firstAxis.isPresent()) {
			return firstAxis;
		}

		Direction.Axis otherAxis = preferredAxis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
		return Optional.of(findAnyShape(level, pos, otherAxis)).filter(isValid);
	}

	public static AncientPortalShape findAnyShape(final BlockGetter level, final BlockPos pos, final Direction.Axis axis) {
		Direction rightDir = axis == Direction.Axis.X ? Direction.WEST : Direction.SOUTH;
		BlockPos bottomLeft = calculateBottomLeft(level, rightDir, pos);
		if (bottomLeft == null) {
			return new AncientPortalShape(axis, 0, rightDir, pos, 0, 0);
		}

		int width = calculateWidth(level, bottomLeft, rightDir);
		if (width == 0) {
			return new AncientPortalShape(axis, 0, rightDir, bottomLeft, 0, 0);
		}

		MutableInt portalBlockCountOutput = new MutableInt();
		int height = calculateHeight(level, bottomLeft, rightDir, width, portalBlockCountOutput);
		return new AncientPortalShape(axis, portalBlockCountOutput.intValue(), rightDir, bottomLeft, width, height);
	}

	private static @Nullable BlockPos calculateBottomLeft(final BlockGetter level, final Direction rightDir, BlockPos pos) {
		int minY = Math.max(level.getMinY(), pos.getY() - 21);

		while (pos.getY() > minY && isEmpty(level.getBlockState(pos.below()))) {
			pos = pos.below();
		}

		Direction leftDir = rightDir.getOpposite();
		int edge = getDistanceUntilEdgeAboveFrame(level, pos, leftDir) - 1;
		return edge < 0 ? null : pos.relative(leftDir, edge);
	}

	private static int calculateWidth(final BlockGetter level, final BlockPos bottomLeft, final Direction rightDir) {
		int width = getDistanceUntilEdgeAboveFrame(level, bottomLeft, rightDir);
		return width >= MIN_WIDTH && width <= MAX_WIDTH ? width : 0;
	}

	private static int getDistanceUntilEdgeAboveFrame(final BlockGetter level, final BlockPos pos, final Direction direction) {
		BlockPos.MutableBlockPos blockPos = new BlockPos.MutableBlockPos();

		for (int width = 0; width <= MAX_WIDTH; width++) {
			blockPos.set(pos).move(direction, width);
			BlockState blockState = level.getBlockState(blockPos);
			if (!isEmpty(blockState)) {
				if (FRAME.test(blockState, level, blockPos)) {
					return width;
				}
				break;
			}

			BlockState belowState = level.getBlockState(blockPos.move(Direction.DOWN));
			if (!FRAME.test(belowState, level, blockPos)) {
				break;
			}
		}

		return 0;
	}

	private static int calculateHeight(
			final BlockGetter level, final BlockPos bottomLeft, final Direction rightDir, final int width, final MutableInt portalBlockCount) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int height = getDistanceUntilTop(level, bottomLeft, rightDir, pos, width, portalBlockCount);
		return height >= MIN_HEIGHT && height <= MAX_HEIGHT && hasTopFrame(level, bottomLeft, rightDir, pos, width, height) ? height : 0;
	}

	private static boolean hasTopFrame(
			final BlockGetter level, final BlockPos bottomLeft, final Direction rightDir, final BlockPos.MutableBlockPos pos, final int width, final int height) {
		for (int i = 0; i < width; i++) {
			BlockPos.MutableBlockPos framePos = pos.set(bottomLeft).move(Direction.UP, height).move(rightDir, i);
			if (!FRAME.test(level.getBlockState(framePos), level, framePos)) {
				return false;
			}
		}

		return true;
	}

	private static int getDistanceUntilTop(
			final BlockGetter level,
			final BlockPos bottomLeft,
			final Direction rightDir,
			final BlockPos.MutableBlockPos pos,
			final int width,
			final MutableInt portalBlockCount) {
		for (int height = 0; height < MAX_HEIGHT; height++) {
			pos.set(bottomLeft).move(Direction.UP, height).move(rightDir, -1);
			if (!FRAME.test(level.getBlockState(pos), level, pos)) {
				return height;
			}

			pos.set(bottomLeft).move(Direction.UP, height).move(rightDir, width);
			if (!FRAME.test(level.getBlockState(pos), level, pos)) {
				return height;
			}

			for (int i = 0; i < width; i++) {
				pos.set(bottomLeft).move(Direction.UP, height).move(rightDir, i);
				BlockState state = level.getBlockState(pos);
				if (!isEmpty(state)) {
					return height;
				}

				if (state.is(ModBlocks.ANCIENT_PORTAL)) {
					portalBlockCount.increment();
				}
			}
		}

		return MAX_HEIGHT;
	}

	// Sculk vein counts as "empty" for frame validation - it's Ancient City's own decorative
	// covering (thin, breakable, no real presence, like vines), naturally scattered across nearly
	// every surface generation puts down there, including inside any reinforced_deepslate opening.
	// Without this, a real player-found frame would almost never validate, since scrubbing every
	// last vein off by hand before lighting isn't reasonable (confirmed in-game: this was the
	// actual cause of "no frame found here" on an otherwise-correct frame). createPortalBlocks()
	// already overwrites every interior cell unconditionally, so no separate "clear it" step is
	// needed - deliberately NOT extended to any other block, so a real obstruction (a chest, a
	// wall) still correctly blocks ignition, same as vanilla's own obsidian-frame strictness.
	private static boolean isEmpty(final BlockState state) {
		return state.isAir() || state.is(BlockTags.FIRE) || state.is(ModBlocks.ANCIENT_PORTAL) || state.is(Blocks.SCULK_VEIN);
	}

	public boolean isValid() {
		return this.width >= MIN_WIDTH && this.width <= MAX_WIDTH && this.height >= MIN_HEIGHT && this.height <= MAX_HEIGHT;
	}

	public void createPortalBlocks(final LevelAccessor level) {
		BlockState portalState = ModBlocks.ANCIENT_PORTAL.defaultBlockState().setValue(AncientPortalBlock.AXIS, this.axis);
		BlockPos.betweenClosed(this.bottomLeft, this.bottomLeft.relative(Direction.UP, this.height - 1).relative(this.rightDir, this.width - 1))
				.forEach(pos -> level.setBlock(pos, portalState, 18));
	}

	public boolean isComplete() {
		return this.isValid() && this.numPortalBlocks == this.width * this.height;
	}
}
