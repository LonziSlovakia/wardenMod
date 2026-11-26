package sk.kormos.wardenway.gametest;

import java.util.Arrays;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;

import sk.kormos.wardenway.accessory.AccessoryContainer;
import sk.kormos.wardenway.entity.ModEntities;
import sk.kormos.wardenway.entity.TuffMason;
import sk.kormos.wardenway.item.ModDataComponents;
import sk.kormos.wardenway.item.ModItems;

/**
 * Performance (Lonzi 2026-11-27: "aby to nesekalo"): how long a server tick takes with the mod's busy things around,
 * against the same world without them. Only on request - gradlew runClientGameTest -Ptests=perf - never in a full run.
 *
 * Each scenario runs 3 x 100 ticks (15 s, so a Mason's tree scan every ~10 s is caught) and prints
 * "[wardenheart-perf] name: avg X ms, worst Y ms" from MinecraftServer.getTickTimesNanos (the last 100 ticks).
 * A tick has 50 ms; above that the game lags. The worst tick is what you feel as a stutter.
 */
public class PerformanceTest implements FabricClientGameTest {
	private static final int Y = -60;
	private static final int WINDOWS = 3;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!TestFilter.asked("perf")) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			cmd(world, "gamerule advance_time false");
			cmd(world, "gamemode survival @a");
			cmd(world, "effect give @a minecraft:resistance infinite 5 true");
			cmd(world, "tp @a 0.5 -60 0.5 0 20");
			world.getConnection().waitForChunksRender();
			context.waitTicks(100);

			measure(context, world, "baseline (nothing of the mod)", () -> { });
			masons(context, world);
			lantern(context, world);
			wisps(context, world);
			sentinels(context, world);
			frozenCaches(context, world);
			helmet(context, world);
			realm(context, world);
		}
	}

	// 8 Masons that know every job, each at its own chest, nothing to do: their chore scans (crops 41x41, trees 65x65x21).
	private static void masons(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			for (int i = 0; i < 8; i++) {
				BlockPos chest = new BlockPos(-40 + (i % 4) * 25, Y, -15 + (i / 4) * 30);
				server.overworld().setBlock(chest, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState(), 3);
				TuffMason mason = ModEntities.TUFF_MASON.create(server.overworld(), null, chest.east(), EntitySpawnReason.EVENT, false, false);
				mason.setTier(TuffMason.TIER_MINER);
				server.overworld().addFreshEntity(mason);
				mason.assignJob(chest, null, null);
			}
		});
		measure(context, world, "8 Masons (all jobs, idle at their chests)", () -> { });
		long scan = world.getServer().computeOnServer(server -> {
			BlockPos chest = new BlockPos(-40, Y, -15);
			long t0 = System.nanoTime();
			sk.kormos.wardenway.entity.MasonTrees.findNearest(server.overworld(), chest.offset(-32, -10, -32), chest.offset(32, 10, 32), chest);
			return System.nanoTime() - t0;
		});
		System.out.printf("[wardenheart-perf] one Mason tree scan (65x65x21 around the chest): %.2f ms%n", scan / 1e6);
		cmd(world, "kill @e[type=wardenheart:tuff_mason]");
	}

	// Running with the Lantern charm: the light block moves every 2 ticks. Same run without it first.
	private static void lantern(final ClientGameTestContext context, final TestSingleplayerContext world) {
		double[] x = { 0.5 };
		Runnable run = () -> {
			x[0] += 0.28; // sprinting speed
			cmd(world, "tp @a " + x[0] + " -60 0.5");
		};
		measure(context, world, "running, no charm", run);
		world.getServer().runOnServer(server -> {
			ItemStack lantern = new ItemStack(ModItems.TIDE_RING);
			lantern.set(ModDataComponents.RING_CHARM, "lantern");
			AccessoryContainer.of(player(server)).setItem(AccessoryContainer.RING, lantern);
		});
		long before = sk.kormos.wardenway.accessory.LanternLight.changes;
		measure(context, world, "running with the Lantern charm", run);
		System.out.printf("[wardenheart-perf] Lantern charm: %d light block changes in 15 s of running%n", sk.kormos.wardenway.accessory.LanternLight.changes - before);
		world.getServer().runOnServer(server -> AccessoryContainer.of(player(server)).clearContent());
		cmd(world, "tp @a 0.5 -60 0.5");
		context.waitTicks(20);
	}

	private static void wisps(final ClientGameTestContext context, final TestSingleplayerContext world) {
		for (int i = 0; i < 20; i++) {
			cmd(world, "summon wardenheart:sculk_wisp " + (i % 5 * 3) + " -57 " + (i / 5 * 3 + 5));
		}
		measure(context, world, "20 Sculk Wisps", () -> { });
		cmd(world, "kill @e[type=wardenheart:sculk_wisp]");
	}

	// Sentinels watching 20 zombies; the zombies alone first.
	private static void sentinels(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "tp @a 0.5 -60 -30.5");
		for (int i = 0; i < 20; i++) {
			cmd(world, "summon minecraft:zombie " + (i % 5 * 2) + " -60 " + (i / 5 * 2 + 10) + " {NoAI:1b,Invulnerable:1b}");
		}
		measure(context, world, "20 zombies (for the sentinels)", () -> { });
		for (int i = 0; i < 10; i++) {
			cmd(world, "summon wardenheart:echo_sentinel " + (i * 3 - 15) + " -60 0");
		}
		measure(context, world, "20 zombies + 10 Echo Sentinels", () -> { });
		cmd(world, "kill @e[type=!player]");
		cmd(world, "tp @a 0.5 -60 0.5");
	}

	// Frozen Caches add up the heat around them once a second (a 7x7x7 scan each).
	private static void frozenCaches(final ClientGameTestContext context, final TestSingleplayerContext world) {
		for (int i = 0; i < 40; i++) {
			cmd(world, "setblock " + (i % 8 * 4 - 16) + " -60 " + (i / 8 * 4 + 20) + " wardenheart:frozen_cache");
		}
		measure(context, world, "40 Frozen Caches", () -> { });
		cmd(world, "fill -16 -60 20 16 -60 40 minecraft:air");
	}

	private static void helmet(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "item replace entity @a armor.head with wardenheart:warden_helmet");
		measure(context, world, "Warden Helmet worn", () -> { });
		cmd(world, "clear @a");
	}

	// Walking into new Sculk Realm land: chunk generation (towers, remains, caches) - the usual cause of stutter when exploring.
	// Compared with the vanilla Nether: first arrival in a dimension, then a second jump to new land in the same one.
	private static void realm(final ClientGameTestContext context, final TestSingleplayerContext world) {
		arrive(context, world, "Nether, first arrival", "minecraft:the_nether", 3000, 70, 3000);
		arrive(context, world, "Nether, new land again", "minecraft:the_nether", -3000, 70, -3000);
		arrive(context, world, "Sculk Realm, first arrival", "wardenheart:sculk_realm", 5000, 120, 5000);
		arrive(context, world, "Sculk Realm, new land again", "wardenheart:sculk_realm", -5000, 120, -5000);
	}

	private static void arrive(final ClientGameTestContext context, final TestSingleplayerContext world, final String name, final String dimension,
			final int x, final int y, final int z) {
		boolean[] done = { false }; // the tp in the first measured tick: the arrival itself is what stutters
		measure(context, world, name, () -> {
			if (!done[0]) {
				done[0] = true;
				cmd(world, "execute in " + dimension + " run tp @a " + x + " " + y + " " + z);
			}
		});
		world.getConnection().waitForChunksRender();
	}

	private static void measure(final ClientGameTestContext context, final TestSingleplayerContext world, final String name, final Runnable eachTick) {
		double avgSum = 0;
		double worst = 0;
		for (int w = 0; w < WINDOWS; w++) {
			for (int t = 0; t < 100; t++) {
				eachTick.run();
				context.waitTick();
			}
			long[] times = world.getServer().computeOnServer(MinecraftServer::getTickTimesNanos).clone();
			avgSum += Arrays.stream(times).average().orElse(0) / 1e6;
			worst = Math.max(worst, Arrays.stream(times).max().orElse(0) / 1e6);
		}
		int fps = context.computeOnClient(mc -> mc.getFps());
		System.out.printf("[wardenheart-perf] %s: avg %.2f ms, worst %.2f ms, client %d fps%n", name, avgSum / WINDOWS, worst, fps);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void cmd(final TestSingleplayerContext world, final String command) {
		world.getServer().runCommand(command);
	}
}
