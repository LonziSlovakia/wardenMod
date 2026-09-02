package sk.kormos.wardenway.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/**
 * The boss respawn trigger (roadmap step 10 follow-up, user's own design): build a 3x3
 * reinforced_deepslate ring with an empty center ANYWHERE in the pocket dimension, then place a
 * plain sculk block into that center - the whole 3x3 (ring + the sculk that completed it) vanishes
 * and the boss fight spawns fresh at its usual fixed arena spot (PocketDimensionBoss.ARENA_CENTER,
 * not wherever the altar itself was built - keeps the arena's shrieker geometry consistent no
 * matter where a player chooses to build the altar).
 *
 * Detection hooks BlockItemMixin, which fires right after ANY block finishes placing anywhere in
 * the game - filtered here to "was it sculk, and are we in the pocket dimension" before doing any
 * of the (cheap, but not free) ring-checking work.
 *
 * Checks all three axis-aligned planes (Direction.Axis.Y = flat ring on the ground, X/Z = a
 * standing wall facing either horizontal direction) rather than just one - the first version only
 * checked the flat/horizontal case, which meant a player building this the same way the Ancient
 * Portal's own frame looks (a standing wall, exactly what got built in testing) was silently never
 * recognized as complete, no matter how correctly it was built.
 *
 * Deliberately refuses to activate while a boss is already alive (getBossId() != null) - otherwise
 * building a second altar mid-fight would spawn a second Warden on top of the existing fight.
 */
public class BossAltar {
	private BossAltar() {
	}

	public static void tryActivate(final ServerLevel level, final BlockPos sculkPos) {
		if (!level.dimension().equals(ModDimensions.POCKET) || PocketDimensionBoss.getBossId() != null) {
			return;
		}

		for (Direction.Axis normalAxis : Direction.Axis.values()) {
			if (ringIsComplete(level, sculkPos, normalAxis)) {
				clearAltar(level, sculkPos, normalAxis);
				PocketDimensionBoss.spawn(level);
				return;
			}
		}
	}

	private static boolean ringIsComplete(final ServerLevel level, final BlockPos center, final Direction.Axis normalAxis) {
		for (int a = -1; a <= 1; a++) {
			for (int b = -1; b <= 1; b++) {
				if (a == 0 && b == 0) {
					continue;
				}
				if (!level.getBlockState(offsetInPlane(center, normalAxis, a, b)).is(Blocks.REINFORCED_DEEPSLATE)) {
					return false;
				}
			}
		}

		return true;
	}

	private static void clearAltar(final ServerLevel level, final BlockPos center, final Direction.Axis normalAxis) {
		for (int a = -1; a <= 1; a++) {
			for (int b = -1; b <= 1; b++) {
				level.setBlock(offsetInPlane(center, normalAxis, a, b), Blocks.AIR.defaultBlockState(), 3);
			}
		}
	}

	// normalAxis is the axis the 3x3 plane is PERPENDICULAR to (i.e. the ring's own "facing"
	// direction) - Y for a ring lying flat on the ground, X/Z for a wall standing up facing that
	// horizontal direction. a/b are the two in-plane offsets, each -1/0/1.
	private static BlockPos offsetInPlane(final BlockPos center, final Direction.Axis normalAxis, final int a, final int b) {
		return switch (normalAxis) {
			case Y -> center.offset(a, 0, b);
			case X -> center.offset(0, a, b);
			case Z -> center.offset(a, b, 0);
		};
	}
}
