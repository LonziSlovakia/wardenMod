package sk.kormos.wardenway.block;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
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
 * The floor itself needs no code at all - the dimension's own flat generator (data/wardenheart/
 * dimension/pocket.json) already fills the whole world for free. Originally a single
 * reinforced_deepslate layer ("celý z reinforced deepslatu", the user's own first request); grown
 * to 4 alternating layers (reinforced_deepslate / deepslate / sculk / reinforced_deepslate, bottom
 * to top) per their step-12 follow-up wanting real depth instead of one flat material - done as a
 * plain declarative generator change rather than any per-block procedural pass specifically because
 * that's effectively free performance-wise (no runtime code, no setBlock calls at all), unlike
 * PocketDimensionDecoration's placement work which the user explicitly flagged as a lag risk to
 * watch.
 *
 * Portal lighting reuses AncientPortalShape exactly like ResonantIgniterItem does - place the raw
 * frame blocks, then let the same shape-finding algorithm validate and fill it in, rather than
 * hand-placing ANCIENT_PORTAL blocks directly and risking a shape createPortalBlocks() itself
 * wouldn't recognize as valid (e.g. if updateShape() ever re-validated it and found it "incomplete").
 */
public class PocketDimensionSetup {
	// The one place this whole dimension's "ground level" is defined - matches the flat generator's
	// 4-layer floor (data/wardenheart/dimension/pocket.json), which occupies y=0..3, so the walkable
	// surface sits at y=4. Every other class that needs to know where the floor is (PocketDimension-
	// Boss, PocketDimensionDecoration) reads this instead of hardcoding their own copy of the number -
	// when the floor got thicker per the user's own step-12 follow-up, this was the only place that
	// needed to change to keep everything else (arena, shriekers, phase blocks, ruins, hills) lined
	// up correctly, since they all build relative offsets from a position derived from this.
	public static final int FLOOR_SURFACE_Y = 4;

	// Player lands here.
	public static final BlockPos ARRIVAL_POS = new BlockPos(0, FLOOR_SURFACE_Y, 0);

	// Bottom-left corner of the OUTER frame rectangle (4 wide x 5 tall - the minimum valid shape
	// AncientPortalShape/vanilla PortalShape accepts is a 2x3 interior, so 4x5 outer including the
	// frame border itself). A few blocks in front of the arrival point, along -Z.
	private static final BlockPos FRAME_ORIGIN = new BlockPos(-2, FLOOR_SURFACE_Y, -5);
	private static final int FRAME_WIDTH = 4;
	private static final int FRAME_HEIGHT = 5;

	public static void ensureSetup(final ServerLevel pocket) {
		BlockPos interiorProbe = FRAME_ORIGIN.offset(1, 1, 0);
		if (pocket.getBlockState(interiorProbe).is(ModBlocks.ANCIENT_PORTAL)) {
			return;
		}

		buildFrame(pocket);
		lightFrame(pocket, interiorProbe);
		PocketDimensionBoss.spawn(pocket);
		PocketDimensionDecoration.decorate(pocket);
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
