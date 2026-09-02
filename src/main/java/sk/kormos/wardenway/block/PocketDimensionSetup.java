package sk.kormos.wardenway.block;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Builds the pocket dimension's one-time arrival setup: a reinforced_deepslate portal frame (lit
 * immediately, leading back out) a few blocks from where the player lands, plus the boss fight
 * itself (see PocketDimensionBoss - originally a single placeholder Warden spawned directly here,
 * now a whole multi-phase fight). Runs once per world - idempotent via checking whether the
 * frame's interior is already an ANCIENT_PORTAL block before doing anything.
 *
 * The floor itself needs no code at all - the dimension's own flat generator (data/wardenheart/
 * dimension/pocket.json) already fills the whole world with reinforced_deepslate, so "celý z
 * reinforced deepslatu" (the user's own words) is free from the world generator, not built here.
 *
 * Portal lighting reuses AncientPortalShape exactly like ResonantIgniterItem does - place the raw
 * frame blocks, then let the same shape-finding algorithm validate and fill it in, rather than
 * hand-placing ANCIENT_PORTAL blocks directly and risking a shape createPortalBlocks() itself
 * wouldn't recognize as valid (e.g. if updateShape() ever re-validated it and found it "incomplete").
 */
public class PocketDimensionSetup {
	// Player lands here - matches the flat generator's single reinforced_deepslate layer at min_y
	// 0 (data/wardenheart/dimension/pocket.json), so the walkable surface is y=1.
	public static final BlockPos ARRIVAL_POS = new BlockPos(0, 1, 0);

	// Bottom-left corner of the OUTER frame rectangle (4 wide x 5 tall - the minimum valid shape
	// AncientPortalShape/vanilla PortalShape accepts is a 2x3 interior, so 4x5 outer including the
	// frame border itself). A few blocks in front of the arrival point, along -Z.
	private static final BlockPos FRAME_ORIGIN = new BlockPos(-2, 1, -5);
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
