package sk.kormos.wardenway.gametest;

import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * 12-15: the new look of the Frozen Cache (Deep Ice is gone since 12-20, the cache sits in blue ice) (tools/texgen/gen_frozen_ice.py) next to vanilla's ices.
 * Row left to right: ice, packed ice, blue ice, Frozen Cache melt 0-3 (a diamond sword inside). Screenshots warden_ice_*.
 * Only when asked: gradlew runClientGameTest -Ptests=ice
 */
public class IceShowcaseTest implements FabricClientGameTest {
	private static final String[] ROW = { "minecraft:ice", "minecraft:packed_ice", "minecraft:blue_ice",
			"wardenheart:frozen_cache[melt=0]", "wardenheart:frozen_cache[melt=1]", "wardenheart:frozen_cache[melt=2]", "wardenheart:frozen_cache[melt=3]" };

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!TestFilter.asked("ice")) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			cmd(world, "gamemode spectator @a");
			cmd(world, "time set noon");
			cmd(world, "gamerule advance_time false");
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			for (int i = 0; i < ROW.length; i++) {
				cmd(world, String.format(Locale.ROOT, "setblock %d -60 0 %s", i, ROW[i]));
				if (ROW[i].contains("frozen_cache")) {
					cmd(world, String.format(Locale.ROOT, "data merge block %d -60 0 {Item:{id:\"minecraft:diamond_sword\",count:1}}", i));
				}
			}
			shot(context, world, "warden_ice_1_row", "tp @a 3.5 -58.6 4.2 180 22");
			shot(context, world, "warden_ice_2_cache_close", "tp @a 4.5 -58.8 1.9 180 30");
			shot(context, world, "warden_ice_3_melt3_close", "tp @a 7.5 -58.8 1.9 180 30");
			cmd(world, "time set midnight");
			shot(context, world, "warden_ice_4_row_night", "tp @a 3.5 -58.6 4.2 180 22");
		}
	}

	private static void shot(final ClientGameTestContext context, final TestSingleplayerContext world, final String name, final String tp) {
		world.getServer().runCommand(tp);
		context.waitTicks(30);
		world.getConnection().waitForChunksRender();
		context.takeScreenshot(name);
	}

	private static void cmd(final TestSingleplayerContext world, final String command) {
		world.getServer().runCommand(command);
	}
}
