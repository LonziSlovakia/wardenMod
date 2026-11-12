package sk.kormos.wardenway.worldgen;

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
 * v1.5: a Frozen Cache in the top of an iceberg or an icy peak. Finds the highest ice of the chunk, goes 3-8 blocks down
 * until the spot is ice on all six sides (trying lower columns when the highest is too thin), puts the cache there and turns the ice around it into Deep Ice - only blocks that
 * are ice already (never air or water), within an uneven radius of about 2, so the dark patch follows the berg's own shape
 * instead of being a ball (Lonzi). A crooked trail of
 * Deep Ice leads from it up to a small dark patch on the surface - dig along it and you find the cache.
 */
public class FrozenCacheFeature extends Feature<NoneFeatureConfiguration> {
	private static final int MIN_DEPTH = 3;
	private static final int MAX_DEPTH = 8;
	private static final int MAX_TRAIL = 16;
	private static final int WRAP = 2;

	public FrozenCacheFeature() {
		super(NoneFeatureConfiguration.CODEC);
	}

	@Override
	public boolean place(final FeaturePlaceContext<NoneFeatureConfiguration> context) {
		WorldGenLevel level = context.level();
		// the highest ice columns first: the first one with a spot 2-6 down that is ice all around
		BlockPos center = null;
		for (BlockPos top : iceTops(level, ChunkPos.containing(context.origin()))) {
			for (int depth = MIN_DEPTH; depth <= MAX_DEPTH && center == null; depth++) {
				if (enclosed(level, top.below(depth))) {
					center = top.below(depth);
				}
			}
			if (center != null) {
				break;
			}
		}
		if (center == null) {
			return false;
		}
		RandomSource random = context.random();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-WRAP, -WRAP, -WRAP), center.offset(WRAP, WRAP, WRAP))) {
			int dx = pos.getX() - center.getX();
			int dy = pos.getY() - center.getY();
			int dz = pos.getZ() - center.getZ();
			if (dx * dx + dy * dy + dz * dz <= 2 + random.nextFloat() * 3.5F && isIce(level.getBlockState(pos))) {
				level.setBlock(pos, ModBlocks.DEEP_ICE.defaultBlockState(), 2);
			}
		}
		BlockPos exit = trail(level, center, random);
		patch(level, exit, random);
		level.setBlock(center, ModBlocks.FROZEN_CACHE.defaultBlockState(), 2);
		return true;
	}

	// A crooked line of Deep Ice from the cache up to the surface, one or two blocks thick (v1.5 Lonzi: the dark ice shows
	// on the outside and whoever digs along it finds the cache). Returns the last ice block before the surface.
	private static BlockPos trail(final WorldGenLevel level, final BlockPos center, final RandomSource random) {
		BlockPos pos = center;
		for (int step = 0; step < MAX_TRAIL; step++) {
			BlockPos next = random.nextInt(3) == 0 ? pos.relative(Direction.Plane.HORIZONTAL.getRandomDirection(random)) : pos.above();
			if (!isIce(level.getBlockState(next))) {
				next = pos.above();
				if (!isIce(level.getBlockState(next))) {
					return pos; // the surface is right above
				}
			}
			pos = next;
			level.setBlock(pos, ModBlocks.DEEP_ICE.defaultBlockState(), 2);
			BlockPos side = pos.relative(Direction.getRandom(random));
			if (random.nextBoolean() && isIce(level.getBlockState(side))) {
				level.setBlock(side, ModBlocks.DEEP_ICE.defaultBlockState(), 2);
			}
		}
		return pos;
	}

	// Where the trail comes out: a small uneven patch of Deep Ice on the surface (only ice that touches the open air).
	private static void patch(final WorldGenLevel level, final BlockPos exit, final RandomSource random) {
		for (BlockPos pos : BlockPos.betweenClosed(exit.offset(-2, -1, -2), exit.offset(2, 1, 2))) {
			int dx = pos.getX() - exit.getX();
			int dz = pos.getZ() - exit.getZ();
			if (dx * dx + dz * dz <= 1 + random.nextFloat() * 3.5F && isIce(level.getBlockState(pos)) && touchesOpen(level, pos)) {
				level.setBlock(pos, ModBlocks.DEEP_ICE.defaultBlockState(), 2);
			}
		}
	}

	private static boolean touchesOpen(final WorldGenLevel level, final BlockPos pos) {
		for (Direction side : Direction.values()) {
			if (isSnow(level.getBlockState(pos.relative(side)))) {
				return true;
			}
		}
		return false;
	}

	// The top ice block of every column of the chunk that has ice on top (snow on it skipped), highest first.
	private static java.util.List<BlockPos> iceTops(final WorldGenLevel level, final ChunkPos chunk) {
		java.util.List<BlockPos> tops = new java.util.ArrayList<>();
		for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
			for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
				BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
				while (pos.getY() > level.getMinY() && isSnow(level.getBlockState(pos))) {
					pos.move(Direction.DOWN);
				}
				if (isIce(level.getBlockState(pos))) {
					tops.add(pos.immutable());
				}
			}
		}
		tops.sort((a, b) -> Integer.compare(b.getY(), a.getY()));
		return tops;
	}

	private static boolean enclosed(final WorldGenLevel level, final BlockPos pos) {
		if (!isIce(level.getBlockState(pos))) {
			return false;
		}
		for (Direction side : Direction.values()) {
			if (!isIce(level.getBlockState(pos.relative(side)))) {
				return false;
			}
		}
		return true;
	}

	private static boolean isIce(final BlockState state) {
		return state.is(BlockTags.ICE) || state.is(ModBlocks.DEEP_ICE);
	}

	private static boolean isSnow(final BlockState state) {
		return state.isAir() || state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW);
	}
}
