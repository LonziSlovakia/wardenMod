package sk.kormos.wardenway.block;

import org.jspecify.annotations.Nullable;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/**
 * Extends NetherPortalBlock rather than reimplementing it: most of the actual teleport machinery
 * (entityInside, getExitPortal/createDimensionTransition math, random piglin spawning) is inherited
 * unchanged. animateTick() is the one exception - overridden below purely to swap the particle
 * color (see its own comment), everything else about it stays identical to vanilla's.
 *
 * getPortalDestination() IS overridden now, though - originally this inherited NetherPortalBlock's
 * own "currentLevel.dimension() == NETHER ? OVERWORLD : NETHER" logic as a placeholder (the user's
 * own explicit choice at the time, over the project's recommendation), superseded by a proper
 * small custom pocket dimension (see ModDimensions/PocketDimensionSetup) once that was actually
 * built. Unlike Nether travel, there's no coordinate-scaled "find or carve a matching portal"
 * search here - the pocket dimension is a single small area, so entry always lands at the same
 * fixed ARRIVAL_POS (building the frame + Warden there once, idempotently, on first arrival).
 *
 * The return trip goes back to wherever the player actually stepped in FROM (PortalReturnTracker
 * records portalEntryPos per player on entry), not the overworld's world spawn - confirmed in-game
 * that world spawn has no relation to wherever a given player's ancient city actually is, so it
 * was landing people "somewhere completely different". Falls back to world spawn only if that
 * lookup fails (e.g. server restarted mid-visit, or the origin dimension no longer exists).
 *
 * The other thing that has to be overridden is updateShape(): NetherPortalBlock's own version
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
	public @Nullable TeleportTransition getPortalDestination(final ServerLevel currentLevel, final Entity entity, final BlockPos portalEntryPos) {
		if (currentLevel.dimension().equals(ModDimensions.POCKET)) {
			return getReturnDestination(currentLevel, entity);
		}

		ServerLevel pocket = currentLevel.getServer().getLevel(ModDimensions.POCKET);
		if (pocket == null) {
			return null;
		}

		PortalReturnTracker.rememberOrigin(entity.getUUID(), new GlobalPos(currentLevel.dimension(), portalEntryPos));
		PocketDimensionSetup.ensureSetup(pocket);
		return new TeleportTransition(pocket, Vec3.atBottomCenterOf(PocketDimensionSetup.ARRIVAL_POS), Vec3.ZERO, 0.0F, 0.0F, TeleportTransition.DO_NOTHING);
	}

	private static @Nullable TeleportTransition getReturnDestination(final ServerLevel pocket, final Entity entity) {
		Optional<GlobalPos> origin = PortalReturnTracker.getOrigin(entity.getUUID());
		if (origin.isPresent()) {
			ServerLevel originLevel = pocket.getServer().getLevel(origin.get().dimension());
			if (originLevel != null) {
				return new TeleportTransition(originLevel, Vec3.atBottomCenterOf(origin.get().pos()), Vec3.ZERO, 0.0F, 0.0F, TeleportTransition.DO_NOTHING);
			}
		}

		ServerLevel overworld = pocket.getServer().getLevel(Level.OVERWORLD);
		if (overworld == null) {
			return null;
		}

		BlockPos spawnPos = overworld.getLevelData().getRespawnData().globalPos().pos();
		return new TeleportTransition(overworld, Vec3.atBottomCenterOf(spawnPos), Vec3.ZERO, 0.0F, 0.0F, TeleportTransition.DO_NOTHING);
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

	// A line-for-line copy of NetherPortalBlock#animateTick (verified against decompiled source),
	// with only ParticleTypes.PORTAL swapped for ParticleTypes.SCULK_SOUL - the block's own texture
	// is blue, but inheriting animateTick unchanged meant it was still throwing off vanilla's purple
	// nether-portal particle, a known mismatch flagged back in the step-12 cosmetics pass. Reuses an
	// existing vanilla particle instead of registering a whole new custom one - already blue/cyan,
	// and already used elsewhere in this mod's own pocket dimension boss fight, so it fits the
	// sculk/deep-dark theme this portal shares with that content for free.
	@Override
	public void animateTick(final BlockState state, final Level level, final BlockPos pos, final RandomSource random) {
		if (random.nextInt(100) == 0) {
			level.playLocalSound(
					pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS, 0.5F, random.nextFloat() * 0.4F + 0.8F, false);
		}

		for (int i = 0; i < 4; i++) {
			double x = pos.getX() + random.nextDouble();
			double y = pos.getY() + random.nextDouble();
			double z = pos.getZ() + random.nextDouble();
			double xa = (random.nextFloat() - 0.5) * 0.5;
			double ya = (random.nextFloat() - 0.5) * 0.5;
			double za = (random.nextFloat() - 0.5) * 0.5;
			int flip = random.nextInt(2) * 2 - 1;
			if (!level.getBlockState(pos.west()).is(this) && !level.getBlockState(pos.east()).is(this)) {
				x = pos.getX() + 0.5 + 0.25 * flip;
				xa = random.nextFloat() * 2.0F * flip;
			} else {
				z = pos.getZ() + 0.5 + 0.25 * flip;
				za = random.nextFloat() * 2.0F * flip;
			}

			level.addParticle(ParticleTypes.SCULK_SOUL, x, y, z, xa, ya, za);
		}
	}
}
