package sk.kormos.wardenway.block;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.SpawnUtil;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.SculkShriekerBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SculkShriekerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/**
 * Roadmap step 11: lighting the Ancient Portal triggers every Sculk Shrieker within range at once
 * (the user's own explicit call, after being told the project's original design had specifically
 * planned staggered waves + an alive-warden cap instead, for performance).
 *
 * Turned out vanilla's own warning-level ladder (WardenSpawnTracker) makes "trigger many shriekers
 * in the same tick" summon at most ONE Warden no matter how many shriekers fire, and in practice
 * summoned ZERO in testing - increaseWarningLevel() has a hardcoded 200-tick (10s) PER-PLAYER
 * cooldown (verified against decompiled source), so out of however many tryShriek() calls happen
 * in one activation, only the very first one actually increments the level (0 -> 1). So Wardens are
 * NOT spawned through that ladder at all - up to WARDEN_SPAWN_CAP of them are force-spawned
 * directly via SpawnUtil.trySpawnMob, the same call SculkShriekerBlockEntity's own (private,
 * otherwise unreachable) trySummonWarden() uses (verified against decompiled source).
 *
 * Second bug, found from the FIRST attempt at this (confirmed in-game: /effect found the 8 spawned
 * Wardens existed somewhere, but /tp to them repeatedly failed and they were never seen) - the
 * chunk scan below was picking whichever shriekers happened to come first in chunk iteration
 * order, which has nothing to do with distance from the player. A shrieker clear on the other side
 * of a 200-block search box is a perfectly valid match for the OLD code, and that's almost
 * certainly where those 8 actually ended up. Fixed by collecting every in-range shrieker first,
 * sorting by actual distance to the activation point, and only spawning Wardens at the CLOSEST
 * WARDEN_SPAWN_CAP of them - shrieking (the sound/animation, tryShriek()) still happens for every
 * shrieker in the full radius, only the guaranteed Warden spawn is distance-limited.
 *
 * Scans by CHUNK, not by iterating every block in the (400x100x400) volume - only the block
 * entities actually present in each already-loaded chunk are checked (ServerChunkCache#getChunkNow
 * returns null instead of force-loading anything outside render distance), then each candidate is
 * still precisely distance-checked against the real radius so the chunk-grid scan doesn't just
 * approximate a square instead of the requested box.
 */
public class AncientPortalShriekerTrigger {
	private static final int RADIUS_XZ = 200;
	private static final int RADIUS_Y = 50;

	// User's own choice: real chaos, but not literally "every one of 150+ shriekers gets its own
	// Warden" - that would hang the server, not just risk lag. Bumped 8 -> 15 once 8 was confirmed
	// running fine in-game.
	private static final int WARDEN_SPAWN_CAP = 15;
	private static final int WARDEN_SPAWN_ATTEMPTS = 20;
	private static final int WARDEN_SPAWN_RANGE_XZ = 5;
	private static final int WARDEN_SPAWN_RANGE_Y = 6;

	// Same radius vanilla's own SculkShriekerBlockEntity#tryRespond() uses for this exact effect.
	private static final int DARKNESS_RADIUS = 40;

	public record Result(int shriekersFound, int wardensSpawned) {
	}

	public static Result triggerNearbyShriekers(final ServerLevel level, final BlockPos center, final ServerPlayer player) {
		List<SculkShriekerBlockEntity> found = findShriekersInRange(level, center);
		found.sort(Comparator.comparingDouble(shrieker -> shrieker.getBlockPos().distSqr(center)));

		for (SculkShriekerBlockEntity shrieker : found) {
			BlockPos pos = shrieker.getBlockPos();
			BlockState state = shrieker.getBlockState();
			if (!state.getValue(SculkShriekerBlock.CAN_SUMMON)) {
				level.setBlock(pos, state.setValue(SculkShriekerBlock.CAN_SUMMON, true), 2);
			}

			shrieker.tryShriek(level, player);
			// tryShriek() alone only plays the shriek sound/animation AT the shrieker's own
			// position - too far to notice for most of these. The actual "scary" part (Darkness
			// debuff on nearby players) normally only happens 90 ticks later, inside vanilla's own
			// tryRespond(), which this class deliberately never calls (that's also where the
			// warning-level-gated Warden summon lives, replaced above by the direct spawn). Calling
			// it here directly is harmless for shriekers too far to matter - addEffectToPlayersAround
			// only actually affects players within DARKNESS_RADIUS regardless.
			Warden.applyDarknessAround(level, Vec3.atCenterOf(pos), null, DARKNESS_RADIUS);
		}

		int wardensSpawned = 0;
		for (SculkShriekerBlockEntity shrieker : found) {
			if (wardensSpawned >= WARDEN_SPAWN_CAP) {
				break;
			}

			Optional<Warden> spawned = SpawnUtil.trySpawnMob(
					EntityTypes.WARDEN,
					EntitySpawnReason.TRIGGERED,
					level,
					shrieker.getBlockPos(),
					WARDEN_SPAWN_ATTEMPTS,
					WARDEN_SPAWN_RANGE_XZ,
					WARDEN_SPAWN_RANGE_Y,
					SpawnUtil.Strategy.ON_TOP_OF_COLLIDER,
					false);
			if (spawned.isPresent()) {
				wardensSpawned++;
			}
		}

		return new Result(found.size(), wardensSpawned);
	}

	private static List<SculkShriekerBlockEntity> findShriekersInRange(final ServerLevel level, final BlockPos center) {
		ServerChunkCache chunkSource = level.getChunkSource();
		ChunkPos centerChunk = new ChunkPos(center.getX() >> 4, center.getZ() >> 4);
		int chunkRadius = (RADIUS_XZ >> 4) + 1;
		List<SculkShriekerBlockEntity> found = new ArrayList<>();

		for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
			for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
				LevelChunk chunk = chunkSource.getChunkNow(centerChunk.x() + dx, centerChunk.z() + dz);
				if (chunk == null) {
					continue;
				}

				for (BlockEntity blockEntity : new ArrayList<>(chunk.getBlockEntities().values())) {
					if (!(blockEntity instanceof SculkShriekerBlockEntity shrieker)) {
						continue;
					}

					BlockPos pos = shrieker.getBlockPos();
					if (Math.abs(pos.getX() - center.getX()) > RADIUS_XZ
							|| Math.abs(pos.getZ() - center.getZ()) > RADIUS_XZ
							|| Math.abs(pos.getY() - center.getY()) > RADIUS_Y) {
						continue;
					}

					found.add(shrieker);
				}
			}
		}

		return found;
	}
}
