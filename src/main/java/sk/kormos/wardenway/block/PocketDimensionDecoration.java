package sk.kormos.wardenway.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One-time cosmetic pass around the boss arena (roadmap step 12) - Ancient City-style ruins in a
 * ring just outside the fight and a mixed reinforced/deepslate/sculk arena floor. User's own
 * direction: "ancient city štýl... len okolo portálu". Since v1.1 the rest of the world (hills,
 * ponds, boulders, birches, towers) is real worldgen of the Sculk Realm (tools/worldgen/
 * gen_sculk_realm.py) - the hand-placed deepslate hills ring that used to live here was dropped.
 *
 * Both rings are centered on PocketDimensionBoss's own arenaCenter() rather than the portal's
 * ARRIVAL_POS (only 15 blocks apart) - the boss fight itself scatters phase blocks/trees and 4
 * shriekers up to ~40 blocks out from that center, so FIGHT_CLEAR_RADIUS has to be measured from
 * there for "nebiť sa so stromami/blokmi pri fighte" to actually hold. Because the portal sits only
 * 15 blocks from that same center, a ring starting at FIGHT_CLEAR_RADIUS ends up wrapping the whole
 * playable clearing (arena + the walk in from the portal) rather than hugging the portal block
 * itself specifically - the closest geometry that satisfies both "ruins near the portal" and "never
 * inside the fight" at once.
 *
 * The floor's own top few layers (mixFloorLayers) get overwritten with a per-block random pick of
 * reinforced_deepslate/deepslate/sculk, inside FIGHT_CLEAR_RADIUS only - everywhere else keeps the
 * Sculk Realm's own sculk ground.
 */
public class PocketDimensionDecoration {
	private static final int FIGHT_CLEAR_RADIUS = 55;

	// True per-block material mixing, not the vertically-banded "layer 1 is all reinforced, layer 2
	// is all deepslate" version tried first - the user's own correction: they wanted EACH layer
	// itself to be a random mix of all three materials, not one uniform block per layer. Worldgen
	// surface rules can't cheaply do a per-block random pick like that, so this overwrites the
	// clearing's sculk floor with a random pick per block, scoped to where the player actually
	// walks/fights (not the whole ruins ring) to keep the one-time setup
	// cost reasonable.
	private static final int FLOOR_MIX_DEPTH = 4;
	private static final int FLOOR_MIX_RADIUS = FIGHT_CLEAR_RADIUS;
	private static final float SCULK_CHANCE = 0.12F;
	private static final float DEEPSLATE_CHANCE = 0.43F; // cumulative: sculk 12%, deepslate +43% = 55%, rest reinforced

	private static final int RUINS_RING_MIN = FIGHT_CLEAR_RADIUS;
	private static final int RUINS_RING_MAX = 80;
	private static final int RUIN_FRAGMENT_COUNT = 16;
	private static final int RUIN_SCULK_PATCH_RADIUS = 2;

	private PocketDimensionDecoration() {
	}

	public static void decorate(final ServerLevel pocket) {
		BlockPos center = PocketDimensionBoss.arenaCenter();
		mixFloorLayers(pocket, center);
		placeRuins(pocket, center);
	}

	private static void mixFloorLayers(final ServerLevel pocket, final BlockPos center) {
		RandomSource random = pocket.getRandom();
		for (int dx = -FLOOR_MIX_RADIUS; dx <= FLOOR_MIX_RADIUS; dx++) {
			for (int dz = -FLOOR_MIX_RADIUS; dz <= FLOOR_MIX_RADIUS; dz++) {
				if (dx * dx + dz * dz > FLOOR_MIX_RADIUS * FLOOR_MIX_RADIUS) {
					continue;
				}
				for (int depth = 1; depth <= FLOOR_MIX_DEPTH; depth++) {
					pocket.setBlock(center.offset(dx, -depth, dz), randomFloorMaterial(random), 3);
				}
			}
		}
	}

	private static BlockState randomFloorMaterial(final RandomSource random) {
		float roll = random.nextFloat();
		if (roll < SCULK_CHANCE) {
			return Blocks.SCULK.defaultBlockState();
		} else if (roll < SCULK_CHANCE + DEEPSLATE_CHANCE) {
			return Blocks.DEEPSLATE.defaultBlockState();
		} else {
			return Blocks.REINFORCED_DEEPSLATE.defaultBlockState();
		}
	}

	private static void placeRuins(final ServerLevel pocket, final BlockPos center) {
		RandomSource random = pocket.getRandom();
		for (int i = 0; i < RUIN_FRAGMENT_COUNT; i++) {
			BlockPos anchor = randomRingPos(pocket, random, center, RUINS_RING_MIN, RUINS_RING_MAX);
			if (random.nextBoolean()) {
				placeRuinWall(pocket, anchor, random);
			} else {
				placeRuinPillar(pocket, anchor, random);
			}

			if (random.nextInt(4) == 0) {
				pocket.setBlock(anchor.offset(1, 0, 1), Blocks.SCULK_CATALYST.defaultBlockState(), 3);
			}

			placeGroundSculkPatch(pocket, anchor, random);
		}
	}

	// A short, irregular wall - jagged top (each column a random height under the fragment's own
	// cap, some columns randomly missing blocks entirely) and a cracked-brick mix instead of a
	// clean rectangle, so it reads as a ruin rather than a built structure.
	private static void placeRuinWall(final ServerLevel pocket, final BlockPos anchor, final RandomSource random) {
		int length = 2 + random.nextInt(4);
		int maxHeight = 2 + random.nextInt(4);
		Direction along = Direction.Plane.HORIZONTAL.getRandomDirection(random);

		for (int i = 0; i < length; i++) {
			BlockPos column = anchor.relative(along, i);
			int columnHeight = Math.max(1, maxHeight - random.nextInt(3));
			for (int y = 0; y < columnHeight; y++) {
				if (random.nextInt(10) == 0) {
					continue;
				}
				BlockState block = random.nextInt(3) == 0
						? Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState()
						: Blocks.DEEPSLATE_BRICKS.defaultBlockState();
				pocket.setBlock(column.above(y), block, 3);
			}
		}
	}

	private static void placeRuinPillar(final ServerLevel pocket, final BlockPos anchor, final RandomSource random) {
		int height = 3 + random.nextInt(4);
		BlockState block = random.nextBoolean() ? Blocks.DEEPSLATE_BRICKS.defaultBlockState() : Blocks.REINFORCED_DEEPSLATE.defaultBlockState();
		for (int y = 0; y < height; y++) {
			pocket.setBlock(anchor.above(y), block, 3);
		}
	}

	// Small, sparse ground patch (not the dense shrieker-corner patches) - just enough to read as
	// "sculk is creeping across this ruin", not a full infestation.
	private static void placeGroundSculkPatch(final ServerLevel pocket, final BlockPos anchor, final RandomSource random) {
		BlockState sculk = Blocks.SCULK.defaultBlockState();
		for (int dx = -RUIN_SCULK_PATCH_RADIUS; dx <= RUIN_SCULK_PATCH_RADIUS; dx++) {
			for (int dz = -RUIN_SCULK_PATCH_RADIUS; dz <= RUIN_SCULK_PATCH_RADIUS; dz++) {
				if (dx * dx + dz * dz > RUIN_SCULK_PATCH_RADIUS * RUIN_SCULK_PATCH_RADIUS || random.nextFloat() < 0.5F) {
					continue;
				}
				pocket.setBlock(anchor.offset(dx, -1, dz), sculk, 3);
			}
		}
	}

	private static BlockPos randomRingPos(final ServerLevel pocket, final RandomSource random, final BlockPos center, final int minRadius, final int maxRadius) {
		double angle = random.nextDouble() * Math.PI * 2.0;
		double radius = minRadius + random.nextDouble() * (maxRadius - minRadius);
		int x = center.getX() + (int) Math.round(Math.cos(angle) * radius);
		int z = center.getZ() + (int) Math.round(Math.sin(angle) * radius);
		return new BlockPos(x, PocketDimensionSetup.surfaceY(pocket, x, z), z);
	}
}
