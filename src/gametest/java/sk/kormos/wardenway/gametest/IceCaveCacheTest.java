package sk.kormos.wardenway.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

import sk.kormos.wardenway.block.ModBlocks;

/**
 * 12-21: Frozen Caches in the ice caves' packed ice walls, in a normal world (the other tests are superflat - no ice caves there).
 * Only when asked (a normal world + biome search is slow): gradlew runClientGameTest -Ptests=iceCaveCache
 */
public class IceCaveCacheTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!TestFilter.asked("iceCaveCache")) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false)
				.adjustSettings(settings -> settings.setSeed("wardenheart")).create()) {
			world.getConnection().waitForChunksRender();
			run(context, world);
		}
	}

	// 12-21 Lonzi ("blúdim po ice caves a nenachádzam žiadne frozen cache"): the nearest ice caves, 9x9 chunks generated around
	// them, count the caches in their packed ice walls (37.5 % of the ice cave chunks).
	private static void run(final ClientGameTestContext context, final TestSingleplayerContext world) {
		BlockPos cave = world.getServer().computeOnServer(server -> {
			var found = server.overworld().findClosestBiome3d(biome -> biome.is(net.minecraft.world.level.biome.Biomes.ICE_CAVES),
					new BlockPos(0, 0, 0), 6400, 32, 16);
			return found == null ? null : found.getFirst();
		});
		check(cave != null, "an ice cave biome exists within 6400 blocks");
		cmd(world, "gamemode spectator @a");
		cmd(world, "tp @a " + cave.getX() + " " + cave.getY() + " " + cave.getZ());
		context.waitTicks(200);
		int[] counted = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			int[] result = new int[3];
			BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
			for (int cx = -4; cx <= 4; cx++) {
				for (int cz = -4; cz <= 4; cz++) {
					var chunk = level.getChunk((cave.getX() >> 4) + cx, (cave.getZ() >> 4) + cz);
					boolean ice = false;
					for (int x = 0; x < 16; x++) {
						for (int z = 0; z < 16; z++) {
							for (int y = level.getMinY(); y < 160; y++) {
								pos.set(chunk.getPos().getMinBlockX() + x, y, chunk.getPos().getMinBlockZ() + z);
								var state = chunk.getBlockState(pos);
								if (state.is(ModBlocks.FROZEN_CACHE)) {
									result[0]++;
								} else if (state.is(Blocks.PACKED_ICE)) {
									ice = true;
								}
							}
						}
					}
					result[1] += ice ? 1 : 0;
					result[2]++;
				}
			}
			return result;
		});
		cmd(world, "gamemode survival @a");
		check(counted[0] >= 1, "Frozen Caches in the ice caves at " + cave.toShortString() + ": " + counted[0] + " in " + counted[2]
				+ " chunks (" + counted[1] + " with packed ice)");
	}

	private static void cmd(final TestSingleplayerContext world, final String command) {
		world.getServer().runCommand(command);
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
		System.out.println("[wardenheart-test] OK: " + what);
	}
}
