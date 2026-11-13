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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import sk.kormos.wardenway.block.ModBlocks;

/**
 * v1.5: a Frozen Cache wrapped in Deep Ice. The Deep Ice only ever replaces blocks of the place itself (ice, or stone/earth/snow) -
 * never air or water - so the dark patch follows the place's own shape instead of being a ball (Lonzi). Three kinds (v1.5.6):
 *   ICEBERG - in the top of an iceberg or an icy peak: the highest ice of the chunk, 3-8 down where it is ice all around, and a
 *             crooked trail of Deep Ice up to a small dark patch on the surface;
 *   RIVER   - in a dome of Deep Ice hanging from a frozen river's ice down to its bed (v1.5.7, like a geode); from above only the
 *             dark patch in the river's ice gives it away;
 *   GROUND  - buried 3-5 deep in the ground of a cold biome (trail + patch at the surface), or half the time in a cave wall.
 */
public class FrozenCacheFeature extends Feature<NoneFeatureConfiguration> {
	public enum Kind { ICEBERG, RIVER, GROUND }

	private static final int MAX_TRAIL = 16;
	private static final int WRAP = 2;
	private final Kind kind;

	public FrozenCacheFeature(final Kind kind) {
		super(NoneFeatureConfiguration.CODEC);
		this.kind = kind;
	}

	@Override
	public boolean place(final FeaturePlaceContext<NoneFeatureConfiguration> context) {
		WorldGenLevel level = context.level();
		RandomSource random = context.random();
		ChunkPos chunk = ChunkPos.containing(context.origin());
		return switch (this.kind) {
			case ICEBERG -> iceberg(level, chunk, random);
			case RIVER -> river(level, chunk, random);
			case GROUND -> random.nextBoolean() ? buried(level, chunk, random) : cave(level, chunk, random);
		};
	}

	private static boolean iceberg(final WorldGenLevel level, final ChunkPos chunk, final RandomSource random) {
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
			// v1.5.7 Lonzi: like a geode hanging from the ice - a dome of Deep Ice from the river's ice down to the bed, the cache
			// wrapped inside it, sticking out under the ice; only the dark patch in the ice above gives it away from the top
			BlockPos cache = pos.above().immutable();
			Predicate<BlockState> waterOrBed = state -> state.is(Blocks.WATER) || isBuriable(state) || state.is(Blocks.ICE);
			for (int y = cache.getY() - 1; y < ice.getY(); y++) {
				float radius = y <= cache.getY() + 1 ? 1.7F : 1.1F; // round around the cache, a thinner neck up to the ice
				for (int dx = -2; dx <= 2; dx++) {
					for (int dz = -2; dz <= 2; dz++) {
						BlockPos at = new BlockPos(cache.getX() + dx, y, cache.getZ() + dz);
						float dy = y < cache.getY() ? 1.0F : 0.0F;
						if (dx * dx + dz * dz + dy <= radius * radius + random.nextFloat() * 0.8F && waterOrBed.test(level.getBlockState(at))) {
							level.setBlock(at, ModBlocks.DEEP_ICE.defaultBlockState(), 2);
						}
					}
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

	// Deep Ice around the cache, in an uneven radius of about 2, only where `kind` already is.
	private static void wrap(final WorldGenLevel level, final BlockPos center, final RandomSource random, final Predicate<BlockState> kind) {
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-WRAP, -WRAP, -WRAP), center.offset(WRAP, WRAP, WRAP))) {
			int dx = pos.getX() - center.getX();
			int dy = pos.getY() - center.getY();
			int dz = pos.getZ() - center.getZ();
			if (dx * dx + dy * dy + dz * dz <= 2 + random.nextFloat() * 3.5F && kind.test(level.getBlockState(pos))) {
				level.setBlock(pos, ModBlocks.DEEP_ICE.defaultBlockState(), 2);
			}
		}
	}

	// A crooked line of Deep Ice from the cache up to the surface, one or two blocks thick (Lonzi: the dark ice shows on the
	// outside and whoever digs along it finds the cache). Returns the last block before the surface.
	private static BlockPos trail(final WorldGenLevel level, final BlockPos center, final RandomSource random, final Predicate<BlockState> kind) {
		BlockPos pos = center;
		for (int step = 0; step < MAX_TRAIL; step++) {
			BlockPos next = random.nextInt(3) == 0 ? pos.relative(Direction.Plane.HORIZONTAL.getRandomDirection(random)) : pos.above();
			if (!kind.test(level.getBlockState(next)) && !level.getBlockState(next).is(ModBlocks.DEEP_ICE)) {
				next = pos.above();
				if (!kind.test(level.getBlockState(next)) && !level.getBlockState(next).is(ModBlocks.DEEP_ICE)) {
					return pos; // the surface is right above
				}
			}
			pos = next;
			level.setBlock(pos, ModBlocks.DEEP_ICE.defaultBlockState(), 2);
			BlockPos side = pos.relative(Direction.getRandom(random));
			if (random.nextBoolean() && kind.test(level.getBlockState(side))) {
				level.setBlock(side, ModBlocks.DEEP_ICE.defaultBlockState(), 2);
			}
		}
		return pos;
	}

	// Where it comes out: a small uneven patch of Deep Ice on the surface (only blocks of `kind` that touch the open air or water).
	private static void patch(final WorldGenLevel level, final BlockPos exit, final RandomSource random, final Predicate<BlockState> kind) {
		for (BlockPos pos : BlockPos.betweenClosed(exit.offset(-2, -1, -2), exit.offset(2, 1, 2))) {
			int dx = pos.getX() - exit.getX();
			int dz = pos.getZ() - exit.getZ();
			if (dx * dx + dz * dz <= 1 + random.nextFloat() * 3.5F && kind.test(level.getBlockState(pos)) && touchesOpen(level, pos)) {
				level.setBlock(pos, ModBlocks.DEEP_ICE.defaultBlockState(), 2);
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
		return state.is(BlockTags.ICE) || state.is(ModBlocks.DEEP_ICE);
	}

	// natural ground the cache may be buried in
	private static boolean isBuriable(final BlockState state) {
		return state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.DIRT) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.GRAVEL)
				|| state.is(Blocks.PACKED_ICE) || state.is(Blocks.BLUE_ICE) || state.is(Blocks.CALCITE) || state.is(Blocks.TUFF);
	}

	private static boolean isSnow(final BlockState state) {
		return state.isAir() || state.is(Blocks.SNOW) || state.is(Blocks.POWDER_SNOW);
	}
}
