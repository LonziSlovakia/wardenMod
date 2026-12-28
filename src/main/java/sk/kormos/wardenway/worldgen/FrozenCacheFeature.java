package sk.kormos.wardenway.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.chunk.ChunkGenerator;
import com.mojang.serialization.MapCodec;
import sk.kormos.wardenway.block.ModBlocks;

/**
 * 12-20 Lonzi (2nd round): the wrap is vanilla Chiseled Packed Ice (before that blue ice, before that our Deep Ice) - it never
 * spawns naturally, so a patch of it gives the cache away ("blue ice" below = this wrap). Before: v1.5 a Frozen Cache wrapped in blue ice. The wrap only ever replaces blocks of the place itself (ice, or stone/earth/snow) -
 * never air or water - so the dark patch follows the place's own shape instead of being a ball (Lonzi). Three kinds (v1.5.6):
 *   ICEBERG - half the time in the top of an iceberg or an icy peak (the highest ice of the chunk, 3-8 down where it is ice all
 *             around, a crooked trail of blue ice up to a small dark patch on the surface), half the time in its side (v1.5.8):
 *             a flat dark patch on the wall face and a half ball of blue ice into the ice behind it;
 *   RIVER   - in a half ball of blue ice hanging from the river's ice down into the water (12-27 Lonzi's drawing), the cache
 *             2 under the ice: dug from above it is ice all the way, no water; from above the dark patch in the ice gives it away;
 *   GROUND  - buried 3-5 deep in the ground of a cold biome (trail + patch at the surface), or half the time in a cave wall.
 */
// 26.4: a feature is a record with a codec, its type registered in FEATURE_TYPE (ModWorldgen) - one type per kind.
public record FrozenCacheFeature(Kind kind) implements Feature {
	public enum Kind { ICEBERG, RIVER, GROUND, ICE_CAVE, PEAK }

	public static final MapCodec<FrozenCacheFeature> ICEBERG_CODEC = MapCodec.unit(() -> new FrozenCacheFeature(Kind.ICEBERG));
	public static final MapCodec<FrozenCacheFeature> RIVER_CODEC = MapCodec.unit(() -> new FrozenCacheFeature(Kind.RIVER));
	public static final MapCodec<FrozenCacheFeature> GROUND_CODEC = MapCodec.unit(() -> new FrozenCacheFeature(Kind.GROUND));
	public static final MapCodec<FrozenCacheFeature> ICE_CAVE_CODEC = MapCodec.unit(() -> new FrozenCacheFeature(Kind.ICE_CAVE));
	public static final MapCodec<FrozenCacheFeature> PEAK_CODEC = MapCodec.unit(() -> new FrozenCacheFeature(Kind.PEAK));

	private static final int MAX_TRAIL = 16;
	private static final int ICE_CAVE_TOP = 160;   // ice caves are underground; no need to scan the sky
	private static final int WRAP = 3;
	private static final float CORE = 1.6F;  // all blue ice up to here
	private static final float FADE = 3.4F;  // then fewer and fewer single blocks until here (v1.5.8 Lonzi: "do stratena")
	private static final float DOME_CORE = 2.6F;  // the river's hanging half ball: solid this far from the ice on top
	private static final float DOME_FADE = 4.2F;
	@Override
	public MapCodec<FrozenCacheFeature> codec() {
		return switch (this.kind) {
			case ICEBERG -> ICEBERG_CODEC;
			case RIVER -> RIVER_CODEC;
			case GROUND -> GROUND_CODEC;
			case ICE_CAVE -> ICE_CAVE_CODEC;
			case PEAK -> PEAK_CODEC;
		};
	}

	@Override
	public boolean place(final WorldGenLevel level, final ChunkGenerator generator, final RandomSource random, final BlockPos origin) {
		ChunkPos chunk = ChunkPos.containing(origin);
		return switch (this.kind) {
			case ICEBERG -> iceberg(level, chunk, random);
			case RIVER -> river(level, chunk, random);
			case GROUND -> random.nextBoolean() ? buried(level, chunk, random) : cave(level, chunk, random);
			case ICE_CAVE -> iceCave(level, origin, random);
			case PEAK -> random.nextBoolean() && wall(level, chunk, random) || peak(level, chunk, random) || buried(level, chunk, random);
		};
	}

	// 12-20 Lonzi: on frozen peaks he never met one - the packed ice there is only thin stripes in snow and stone, so "ice all
	// around" (top) hardly ever fits. Here under a packed ice surface, wrapped in whatever the mountain is made of.
	private static boolean peak(final WorldGenLevel level, final ChunkPos chunk, final RandomSource random) {
		List<BlockPos> tops = surfaceTops(level, chunk, FrozenCacheFeature::isIce);
		for (int tries = 0; tries < 12 && !tops.isEmpty(); tries++) {
			BlockPos center = tops.get(random.nextInt(tops.size())).below(3 + random.nextInt(3));
			if (enclosed(level, center, FrozenCacheFeature::isBuriable)) {
				wrap(level, center, random, FrozenCacheFeature::isBuriable);
				patch(level, trail(level, center, random, FrozenCacheFeature::isBuriable), random, FrozenCacheFeature::isBuriable);
				level.setBlock(center, ModBlocks.FROZEN_CACHE.defaultBlockState(), 2);
				return true;
			}
		}
		return false;
	}

	private static boolean iceberg(final WorldGenLevel level, final ChunkPos chunk, final RandomSource random) {
		return random.nextBoolean() && wall(level, chunk, random) || top(level, chunk, random);
	}

	// v1.5.8 Lonzi: in the side of an iceberg or an ice mountain, like ore in a cliff - a flat dark patch on the wall face, and
	// behind it a half ball of blue ice going into the ice with the cache in it.
	private static boolean wall(final WorldGenLevel level, final ChunkPos chunk, final RandomSource random) {
		for (int tries = 0; tries < 80; tries++) {
			int x = chunk.getMinBlockX() + random.nextInt(16);
			int z = chunk.getMinBlockZ() + random.nextInt(16);
			int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			if (top - level.getSeaLevel() < 6) {
				continue;
			}
			BlockPos pos = new BlockPos(x, level.getSeaLevel() + 2 + random.nextInt(top - level.getSeaLevel() - 3), z);
			for (Direction out : Direction.Plane.HORIZONTAL) {
				BlockPos center = pos.relative(out.getOpposite(), 2);
				if (isIce(level.getBlockState(pos)) && isSnow(level.getBlockState(pos.relative(out))) && enclosed(level, center, FrozenCacheFeature::isIce)) {
					for (BlockPos at : BlockPos.betweenClosed(center.offset(-WRAP, -WRAP, -WRAP), center.offset(WRAP, WRAP, WRAP))) {
						int dx = at.getX() - center.getX();
						int dy = at.getY() - center.getY();
						int dz = at.getZ() - center.getZ();
						int toward = dx * out.getStepX() + dz * out.getStepZ(); // how far toward the face
						float distance = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
						if (toward <= 2 && fadeKeeps(distance, random) && isIce(level.getBlockState(at))) {
							level.setBlock(at, Blocks.BLUE_ICE.defaultBlockState(), 2); // stops at the face: flat outside
						}
					}
					level.setBlock(center, ModBlocks.FROZEN_CACHE.defaultBlockState(), 2);
					return true;
				}
			}
		}
		return false;
	}

	private static boolean top(final WorldGenLevel level, final ChunkPos chunk, final RandomSource random) {
		// the highest ice columns first: the first one with a spot 3-8 down that is ice all around
		for (BlockPos top : surfaceTops(level, chunk, FrozenCacheFeature::isIce)) {
			for (int depth = 3; depth <= 8; depth++) {
				BlockPos center = top.below(depth);
				if (enclosed(level, center, FrozenCacheFeature::isIce)) {
					wrap(level, center, random, FrozenCacheFeature::isIce);
					patch(level, trail(level, center, random, FrozenCacheFeature::isIce), random, FrozenCacheFeature::isIce);
					level.setBlock(center, ModBlocks.FROZEN_CACHE.defaultBlockState(), 2);
					return true;
				}
			}
		}
		return false;
	}

	private static boolean river(final WorldGenLevel level, final ChunkPos chunk, final RandomSource random) {
		List<BlockPos> tops = surfaceTops(level, chunk, state -> state.is(Blocks.ICE));
		// 12-27: away from the bank - river ice on all four sides, so the hanging dome is ice all round. 12-28 Lonzi ("skoro žiadnu
		// neviem nájsť"): only preferred - requiring it dropped most chunks (narrow rivers, ice of the next chunk not frozen yet),
		// so with no such spot it takes any river ice as before
		List<BlockPos> inner = tops.stream()
				.filter(top -> Direction.Plane.HORIZONTAL.stream().allMatch(side -> level.getBlockState(top.relative(side)).is(Blocks.ICE))).toList();
		if (!inner.isEmpty()) {
			tops = new java.util.ArrayList<>(inner);
		}
		for (int tries = 0; tries < 12 && !tops.isEmpty(); tries++) {
			BlockPos ice = tops.get(random.nextInt(tops.size()));
			BlockPos.MutableBlockPos pos = ice.below().mutable();
			int water = 0;
			while (level.getBlockState(pos).is(Blocks.WATER) && water < 12) {
				pos.move(Direction.DOWN);
				water++;
			}
			if (water == 0 || !isBuriable(level.getBlockState(pos))) {
				continue;
			}
			// 12-27 Lonzi ("nie je spojený s ľadom rieky"): no longer a ball floating in the water under the ice but a half ball
			// hanging from the river's ice, the cache 2 under it - whoever digs down from the ice reaches it dry-footed
			int bed = pos.getY();
			BlockPos cache = new BlockPos(ice.getX(), Math.max(bed + 1, ice.getY() - 2), ice.getZ());
			if (cache.getY() >= ice.getY()) {
				continue;
			}
			Predicate<BlockState> waterOrBed = state -> state.is(Blocks.WATER) || isBuriable(state) || state.is(Blocks.ICE);
			hangingDome(level, ice, random, waterOrBed);
			for (Direction side : Direction.values()) {
				if (waterOrBed.test(level.getBlockState(cache.relative(side))) || level.getBlockState(cache.relative(side)).isAir()) {
					level.setBlock(cache.relative(side), Blocks.BLUE_ICE.defaultBlockState(), 2); // always closed all round
				}
			}
			level.setBlock(cache, ModBlocks.FROZEN_CACHE.defaultBlockState(), 2);
			patch(level, ice, random, state -> state.is(Blocks.ICE)); // the dark patch in the river's ice
			return true;
		}
		return false;
	}

	private static boolean buried(final WorldGenLevel level, final ChunkPos chunk, final RandomSource random) {
		List<BlockPos> tops = surfaceTops(level, chunk, FrozenCacheFeature::isBuriable);
		for (int tries = 0; tries < 12 && !tops.isEmpty(); tries++) {
			BlockPos top = tops.get(random.nextInt(tops.size()));
			BlockPos center = top.below(3 + random.nextInt(3));
			if (enclosed(level, center, FrozenCacheFeature::isBuriable)) {
				wrap(level, center, random, FrozenCacheFeature::isBuriable);
				patch(level, trail(level, center, random, FrozenCacheFeature::isBuriable), random, FrozenCacheFeature::isBuriable);
				level.setBlock(center, ModBlocks.FROZEN_CACHE.defaultBlockState(), 2);
				return true;
			}
		}
		return false;
	}

	// In the wall of a cave: a stone block with cave air beside it.
	// 26.4 ice caves (Lonzi): in a wall of their packed ice, near the height the placement picked - a block of packed ice
	// with cave air on exactly one side, wrapped in blue ice like the others. How often: placed_feature/frozen_cache_ice_cave.
	// 12-21 Lonzi ("nespawnujú sa tam vôbec"): random tries at a random height (-48..256) almost never hit the cave's packed ice
	// bands - now every packed ice block of the chunk's ice cave walls is a candidate (one open side, no sky), one is picked.
	private static boolean iceCave(final WorldGenLevel level, final BlockPos origin, final RandomSource random) {
		ChunkPos chunk = ChunkPos.containing(origin);
		List<BlockPos> walls = new java.util.ArrayList<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int top = Math.min(level.getMaxY() - 1, ICE_CAVE_TOP);
		for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
			for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
				for (int y = level.getMinY() + 4; y <= top; y++) {
					pos.set(x, y, z);
					if (!level.getBlockState(pos).is(Blocks.PACKED_ICE)) {
						continue;
					}
					int open = 0;
					for (Direction side : Direction.values()) {
						open += level.getBlockState(pos.relative(side)).isAir() ? 1 : 0;
					}
					// no biome filter in the placement (it tested one random height, mostly not the cave): the wall itself must be in the ice caves
					if (open == 1 && !level.canSeeSky(pos) && level.getBiome(pos).is(Biomes.ICE_CAVES)) {
						walls.add(pos.immutable());
					}
				}
			}
		}
		if (walls.isEmpty()) {
			return false;
		}
		BlockPos at = walls.get(random.nextInt(walls.size()));
		wrap(level, at, random, state -> state.is(Blocks.PACKED_ICE));
		level.setBlock(at, ModBlocks.FROZEN_CACHE.defaultBlockState(), 2);
		return true;
	}

	private static boolean cave(final WorldGenLevel level, final ChunkPos chunk, final RandomSource random) {
		for (int tries = 0; tries < 60; tries++) {
			BlockPos pos = new BlockPos(chunk.getMinBlockX() + random.nextInt(16), level.getMinY() + 12 + random.nextInt(60), chunk.getMinBlockZ() + random.nextInt(16));
			if (!isBuriable(level.getBlockState(pos)) || level.canSeeSky(pos)) {
				continue;
			}
			int open = 0;
			for (Direction side : Direction.values()) {
				open += level.getBlockState(pos.relative(side)).is(Blocks.CAVE_AIR) || level.getBlockState(pos.relative(side)).isAir() ? 1 : 0;
			}
			if (open == 1) { // a flat wall, not a lone pillar
				wrap(level, pos, random, FrozenCacheFeature::isBuriable);
				level.setBlock(pos, ModBlocks.FROZEN_CACHE.defaultBlockState(), 2);
				return true;
			}
		}
		return false;
	}

	// blue ice around the cache - full near it, thinning out further away (fadeKeeps) - only where `kind` already is.
	// A half ball of blue ice from the surface block down: solid up to DOME_CORE (the cache 2 under the top always inside),
	// then thinning out like wrap().
	private static void hangingDome(final WorldGenLevel level, final BlockPos top, final RandomSource random, final Predicate<BlockState> kind) {
		for (BlockPos pos : BlockPos.betweenClosed(top.offset(-WRAP - 1, -WRAP - 1, -WRAP - 1), top.offset(WRAP + 1, 0, WRAP + 1))) {
			int dx = pos.getX() - top.getX();
			int dy = pos.getY() - top.getY();
			int dz = pos.getZ() - top.getZ();
			float distance = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
			boolean keep = distance <= DOME_CORE || random.nextFloat() < Math.max(0.0F, (DOME_FADE - distance) / (DOME_FADE - DOME_CORE)) * 0.8F;
			if (keep && kind.test(level.getBlockState(pos))) {
				level.setBlock(pos, Blocks.BLUE_ICE.defaultBlockState(), 2);
			}
		}
	}

	private static void wrap(final WorldGenLevel level, final BlockPos center, final RandomSource random, final Predicate<BlockState> kind) {
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-WRAP, -WRAP, -WRAP), center.offset(WRAP, WRAP, WRAP))) {
			int dx = pos.getX() - center.getX();
			int dy = pos.getY() - center.getY();
			int dz = pos.getZ() - center.getZ();
			if (fadeKeeps((float) Math.sqrt(dx * dx + dy * dy + dz * dz), random) && kind.test(level.getBlockState(pos))) {
				level.setBlock(pos, Blocks.BLUE_ICE.defaultBlockState(), 2);
			}
		}
	}

	// Full up to CORE, then less and less likely until FADE - the dark ice thins out into single blocks instead of a clean ball.
	private static boolean fadeKeeps(final float distance, final RandomSource random) {
		if (distance <= CORE) {
			return true;
		}
		float k = (FADE - distance) / (FADE - CORE);
		return k > 0.0F && random.nextFloat() < k * k * 0.8F;
	}

	// A crooked line of blue ice from the cache up to the surface, one or two blocks thick (Lonzi: the dark ice shows on the
	// outside and whoever digs along it finds the cache). Returns the last block before the surface.
	private static BlockPos trail(final WorldGenLevel level, final BlockPos center, final RandomSource random, final Predicate<BlockState> kind) {
		BlockPos pos = center;
		for (int step = 0; step < MAX_TRAIL; step++) {
			BlockPos next = random.nextInt(3) == 0 ? pos.relative(Direction.Plane.HORIZONTAL.getRandomDirection(random)) : pos.above();
			if (!kind.test(level.getBlockState(next)) && !level.getBlockState(next).is(Blocks.BLUE_ICE)) {
				next = pos.above();
				if (!kind.test(level.getBlockState(next)) && !level.getBlockState(next).is(Blocks.BLUE_ICE)) {
					return pos; // the surface is right above
				}
			}
			pos = next;
			level.setBlock(pos, Blocks.BLUE_ICE.defaultBlockState(), 2);
			BlockPos side = pos.relative(Direction.getRandom(random));
			if (random.nextBoolean() && kind.test(level.getBlockState(side))) {
				level.setBlock(side, Blocks.BLUE_ICE.defaultBlockState(), 2);
			}
		}
		return pos;
	}

	// Where it comes out: a small uneven patch of blue ice on the surface (only blocks of `kind` that touch the open air or water).
	private static void patch(final WorldGenLevel level, final BlockPos exit, final RandomSource random, final Predicate<BlockState> kind) {
		for (BlockPos pos : BlockPos.betweenClosed(exit.offset(-2, -1, -2), exit.offset(2, 1, 2))) {
			int dx = pos.getX() - exit.getX();
			int dz = pos.getZ() - exit.getZ();
			if (dx * dx + dz * dz <= 1 + random.nextFloat() * 3.5F && kind.test(level.getBlockState(pos)) && touchesOpen(level, pos)) {
				level.setBlock(pos, Blocks.BLUE_ICE.defaultBlockState(), 2);
			}
		}
	}

	// The top block of every column of the chunk that is of `kind` (snow on it skipped), highest first.
	private static List<BlockPos> surfaceTops(final WorldGenLevel level, final ChunkPos chunk, final Predicate<BlockState> kind) {
		List<BlockPos> tops = new ArrayList<>();
		for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
			for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
				BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
				while (pos.getY() > level.getMinY() && isSnow(level.getBlockState(pos))) {
					pos.move(Direction.DOWN);
				}
				if (kind.test(level.getBlockState(pos))) {
					tops.add(pos.immutable());
				}
			}
		}
		tops.sort((a, b) -> Integer.compare(b.getY(), a.getY()));
		return tops;
	}

	private static boolean enclosed(final WorldGenLevel level, final BlockPos pos, final Predicate<BlockState> kind) {
		if (!kind.test(level.getBlockState(pos))) {
			return false;
		}
		for (Direction side : Direction.values()) {
			if (!kind.test(level.getBlockState(pos.relative(side)))) {
				return false;
			}
		}
		return true;
	}

	private static boolean touchesOpen(final WorldGenLevel level, final BlockPos pos) {
		for (Direction side : Direction.values()) {
			BlockState next = level.getBlockState(pos.relative(side));
			if (isSnow(next) || next.is(Blocks.WATER)) {
				return true;
			}
		}
		return false;
	}

	private static boolean isIce(final BlockState state) {
		return state.is(BlockTags.ICE); // the tag has blue ice too
	}

	// natural ground the cache may be buried in
	private static boolean isBuriable(final BlockState state) {
		return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.DIRT) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.GRAVEL)
				|| state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE) || state.is(Blocks.CHISELED_PACKED_ICE) || state.is(Blocks.CALCITE) || state.is(Blocks.TUFF);
	}

	private static boolean isSnow(final BlockState state) {
		return state.isAir() || state.is(Blocks.SNOW) || state.is(Blocks.POWDER_SNOW);
	}
}
