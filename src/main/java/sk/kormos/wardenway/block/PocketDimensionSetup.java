package sk.kormos.wardenway.block;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Builds the pocket dimension's one-time arrival setup: a reinforced_deepslate portal frame (lit
 * immediately, leading back out) a few blocks from where the player lands, the boss fight itself
 * (see PocketDimensionBoss - originally a single placeholder Warden spawned directly here, now a
 * whole multi-phase fight), and the cosmetic terrain pass around it (see PocketDimensionDecoration -
 * roadmap step 12, ruins + hills so the whole place isn't just a bare flatland). Runs once per
 * world - idempotent via checking whether the frame's interior is already an ANCIENT_PORTAL block
 * before doing anything.
 *
 * The terrain itself is real worldgen since v1.1 (Sculk Realm, see ModDimensions) - flat only in
 * the clearing around 0,0, so everything here that depends on ground height goes through surfaceY().
 * First arrival generates ~150 chunks synchronously (decoration rings) - a few seconds of freeze,
 * once per world.
 *
 * Portal lighting reuses AncientPortalShape exactly like ResonantIgniterItem does - place the raw
 * frame blocks, then let the same shape-finding algorithm validate and fill it in, rather than
 * hand-placing ANCIENT_PORTAL blocks directly and risking a shape createPortalBlocks() itself
 * wouldn't recognize as valid (e.g. if updateShape() ever re-validated it and found it "incomplete").
 */
public class PocketDimensionSetup {
	// Flat ground level of the Sculk Realm's clearing around 0,0 (first air block above the ground).
	// Must match GROUND_Y in tools/worldgen/gen_sculk_realm.py - the noise settings make the terrain
	// exactly flat at this height within ~66 blocks of 0,0, so the arena and portal never sit on a slope.
	public static final int FLOOR_SURFACE_Y = 64;

	// Player lands here - on the portal pad, a few blocks in front of the return portal.
	public static final BlockPos ARRIVAL_POS = new BlockPos(0, FLOOR_SURFACE_Y, -2);

	// Bottom-left corner of the OUTER frame rectangle (4 wide x 5 tall - the minimum valid shape
	// AncientPortalShape/vanilla PortalShape accepts is a 2x3 interior, so 4x5 outer including the
	// frame border itself).
	private static final BlockPos FRAME_ORIGIN = new BlockPos(-2, FLOOR_SURFACE_Y, -5);
	private static final int FRAME_WIDTH = 4;
	private static final int FRAME_HEIGHT = 5;

	// Portal safe zone (Lonzi: "portál v safe zone 6x6, na rovnej ploche, aby sa mu nič nestalo"):
	// a 6x6 polished deepslate pad around the frame, nothing of the boss fight (phase blocks, trees,
	// crop plots, mob waves) is ever placed on it or within SAFE_ZONE_MARGIN blocks of it.
	private static final int PAD_MIN_X = -3;
	private static final int PAD_MAX_X = 2;
	private static final int PAD_MIN_Z = -6;
	private static final int PAD_MAX_Z = -1;
	private static final int PAD_CLEAR_HEIGHT = 8;
	private static final int SAFE_ZONE_MARGIN = 3;

	// Way home (Lonzi: "ako nájdem portál, keď sa stratím?"): a Lodestone on the pad's back-right corner
	// with a soul lantern on top. Vanilla mechanic - use a compass on it and that compass points to the
	// portal from anywhere in the Realm. Explained in the guide book.
	private static final BlockPos LODESTONE_POS = new BlockPos(PAD_MAX_X, FLOOR_SURFACE_Y, PAD_MIN_Z);

	public static void ensureSetup(final ServerLevel pocket) {
		BlockPos interiorProbe = FRAME_ORIGIN.offset(1, 1, 0);
		if (pocket.getBlockState(interiorProbe).is(ModBlocks.ANCIENT_PORTAL)) {
			// Worlds set up before the lodestone existed (v1.1 test builds) get it on their next arrival.
			if (!pocket.getBlockState(LODESTONE_POS).is(Blocks.LODESTONE)) {
				placeLodestone(pocket);
			}
			return;
		}

		PocketDimensionDecoration.decorate(pocket);
		buildPad(pocket);
		buildFrame(pocket);
		lightFrame(pocket, interiorProbe);
		placeLodestone(pocket);
		PocketDimensionBoss.spawn(pocket);
	}

	private static void placeLodestone(final ServerLevel pocket) {
		pocket.setBlock(LODESTONE_POS, Blocks.LODESTONE.defaultBlockState(), 3);
		pocket.setBlock(LODESTONE_POS.above(), Blocks.SOUL_LANTERN.defaultBlockState(), 3);
	}

	// Center of the portal (for the victory fireworks).
	public static BlockPos portalCenter() {
		return FRAME_ORIGIN.offset(FRAME_WIDTH / 2, 0, 0);
	}

	public static boolean isInSafeZone(final BlockPos pos) {
		return pos.getX() >= PAD_MIN_X - SAFE_ZONE_MARGIN && pos.getX() <= PAD_MAX_X + SAFE_ZONE_MARGIN
				&& pos.getZ() >= PAD_MIN_Z - SAFE_ZONE_MARGIN && pos.getZ() <= PAD_MAX_Z + SAFE_ZONE_MARGIN;
	}

	// First air block above the ground at x/z (the terrain is real now, not a flat y=4 floor) - every
	// boss-fight placement goes through this so nothing ends up buried underground or floating.
	public static int surfaceY(final ServerLevel level, final int x, final int z) {
		return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
	}

	// Flat polished deepslate pad, air above it, chiseled corners with soul lanterns so the way home
	// is visible in the dark.
	private static void buildPad(final ServerLevel pocket) {
		BlockState floor = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
		BlockState corner = Blocks.CHISELED_DEEPSLATE.defaultBlockState();
		BlockState lantern = Blocks.SOUL_LANTERN.defaultBlockState();
		BlockState air = Blocks.AIR.defaultBlockState();

		for (int x = PAD_MIN_X; x <= PAD_MAX_X; x++) {
			for (int z = PAD_MIN_Z; z <= PAD_MAX_Z; z++) {
				boolean isCorner = (x == PAD_MIN_X || x == PAD_MAX_X) && (z == PAD_MIN_Z || z == PAD_MAX_Z);
				pocket.setBlock(new BlockPos(x, FLOOR_SURFACE_Y - 1, z), isCorner ? corner : floor, 3);
				for (int y = 0; y < PAD_CLEAR_HEIGHT; y++) {
					pocket.setBlock(new BlockPos(x, FLOOR_SURFACE_Y + y, z), air, 3);
				}
				if (isCorner) {
					pocket.setBlock(new BlockPos(x, FLOOR_SURFACE_Y, z), lantern, 3);
				}
			}
		}
	}

	private static void buildFrame(final ServerLevel pocket) {
		BlockState frame = Blocks.REINFORCED_DEEPSLATE.defaultBlockState();
		BlockState air = Blocks.AIR.defaultBlockState();

		for (int x = 0; x < FRAME_WIDTH; x++) {
			for (int y = 0; y < FRAME_HEIGHT; y++) {
				boolean border = x == 0 || x == FRAME_WIDTH - 1 || y == 0 || y == FRAME_HEIGHT - 1;
				pocket.setBlock(FRAME_ORIGIN.offset(x, y, 0), border ? frame : air, 3);
			}
		}
	}

	private static void lightFrame(final ServerLevel pocket, final BlockPos interiorProbe) {
		// The frame's WIDTH runs along X (fixed Z) - matches PortalShape's own axis convention
		// (rightDir is WEST/EAST for axis=X), so X is the correct preferred axis here.
		Optional<AncientPortalShape> shape = AncientPortalShape.findEmptyPortalShape(pocket, interiorProbe, Direction.Axis.X);
		shape.ifPresent(portalShape -> portalShape.createPortalBlocks(pocket));
	}
}
