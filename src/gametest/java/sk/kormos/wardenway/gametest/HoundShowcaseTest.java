package sk.kormos.wardenway.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * 12-15: portraits of the Sculk Hound (left) and Frost Hound (right) for picking their skins (tools/texgen/gen_hounds.py a|b):
 * side, front, from above (the spine) and at night (what glows). Screenshots warden_hounds_*.
 * Only when asked: gradlew runClientGameTest -Ptests=hounds
 */
public class HoundShowcaseTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!TestFilter.asked("hounds")) {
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
			cmd(world, "summon wardenheart:sculk_hound -1.0 -60 0.5 {NoAI:1b,Rotation:[-90f,0f]}");
			cmd(world, "summon wardenheart:frost_hound 1.6 -60 0.5 {NoAI:1b,Rotation:[-90f,0f]}");
			shot(context, world, "warden_hounds_1_side", "tp @a 0.3 -59.35 2.7 180 10");
			shot(context, world, "warden_hounds_2_front", "tp @a 3.5 -59.2 1.6 115 16");
			shot(context, world, "warden_hounds_3_above", "tp @a 0.3 -57.3 0.5 0 90");
			cmd(world, "time set midnight");
			shot(context, world, "warden_hounds_4_night", "tp @a 0.3 -59.35 2.7 180 10");
		}
	}

	private static void shot(final ClientGameTestContext context, final TestSingleplayerContext world, final String name, final String tp) {
		cmd(world, tp);
		context.waitTicks(30);
		world.getConnection().waitForChunksRender();
		context.takeScreenshot(name);
	}

	private static void cmd(final TestSingleplayerContext world, final String command) {
		world.getServer().runCommand(command);
	}
}
