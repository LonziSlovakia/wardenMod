package sk.kormos.wardenway.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Extends NetherPortalBlock rather than reimplementing it: every part of the actual teleport
 * behavior (entityInside, getPortalDestination, getExitPortal, animateTick's particles, sound,
 * random piglin spawning) is inherited unchanged - getPortalDestination's own
 * "currentLevel.dimension() == NETHER ? OVERWORLD : NETHER" logic already sends anyone stepping
 * through this to the Nether for free, matching the agreed placeholder destination, and the exit
 * side always gets/creates a normal obsidian portal there via vanilla's own PortalForcer - no
 * extra code needed for the return trip either.
 *
 * The ONE thing that has to be overridden is updateShape(): NetherPortalBlock's own version
 * revalidates the frame on every neighbor update using vanilla's PortalShape, which hardcodes
 * Blocks.OBSIDIAN - if left as-is, this reinforced_deepslate-framed portal would immediately
 * un-form itself back to air the moment anything nearby changed, since its real frame would never
 * satisfy that hardcoded obsidian check. Deliberately does NOT call super.updateShape() (that
 * would re-run the exact obsidian check this override exists to avoid) - falls through to
 * `state` unchanged instead, which is what BlockBehaviour's own default updateShape does anyway
 * (verified against decompiled source), so this is still "do nothing extra" for any update that
 * isn't specifically about the frame breaking.
 *
 * No codec() override: NetherPortalBlock's own codec() returns MapCodec<NetherPortalBlock>
 * specifically (not the wider MapCodec<? extends Block> BlockBehaviour declares), which is
 * invariant in Java generics - a MapCodec<AncientPortalBlock> can't covariantly override it, so
 * there's no clean way to give this its own codec identity without reimplementing codec() on
 * BlockBehaviour's own terms too. This block inherits NetherPortalBlock's codec instead, which
 * only matters for block-state codec round-tripping (rare - mainly some structure-template/
 * worldgen paths, not normal placement/interaction) - registered and used normally otherwise.
 */
public class AncientPortalBlock extends NetherPortalBlock {
	public AncientPortalBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected BlockState updateShape(
			final BlockState state,
			final LevelReader level,
			final ScheduledTickAccess ticks,
			final BlockPos pos,
			final Direction directionToNeighbour,
			final BlockPos neighbourPos,
			final BlockState neighbourState,
			final RandomSource random) {
		Direction.Axis updateAxis = directionToNeighbour.getAxis();
		Direction.Axis axis = state.getValue(AXIS);
		boolean wrongAxis = axis != updateAxis && updateAxis.isHorizontal();
		return !wrongAxis && !neighbourState.is(this) && !AncientPortalShape.findAnyShape(level, pos, axis).isComplete()
				? Blocks.AIR.defaultBlockState()
				: state;
	}
}
