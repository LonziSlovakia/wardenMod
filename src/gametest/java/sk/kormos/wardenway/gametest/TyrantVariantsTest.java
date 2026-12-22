package sk.kormos.wardenway.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * 12-22: Sculk Tyrant 1, 2 (arms from the shoulders, fists on the ground) and 3 (wider) side by side, awake; 4 and 5 (wider heads) in front. Screenshots
 * tyrant_variants_front and tyrant_variants_side. Only when asked: gradlew runClientGameTest -Ptests=tyrants
 */
public class TyrantVariantsTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!TestFilter.asked("tyrants")) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			cmd(world, "time set noon");
			cmd(world, "gamemode spectator @a");
			cmd(world, "summon wardenheart:sculk_tyrant -7 -60 0 {NoAI:1b,Awake:1b,Rotation:[0f,0f]}");
			cmd(world, "summon wardenheart:sculk_tyrant_2 0 -60 0 {NoAI:1b,Awake:1b,Rotation:[0f,0f]}");
			cmd(world, "summon wardenheart:sculk_tyrant_3 8 -60 0 {NoAI:1b,Awake:1b,Rotation:[0f,0f]}");
			// 12-22: IV and V (wider heads) in a second row, right in front of the camera
			cmd(world, "summon wardenheart:sculk_tyrant_4 -3 -60 7 {NoAI:1b,Awake:1b,Rotation:[0f,0f]}");
			cmd(world, "summon wardenheart:sculk_tyrant_5 4.5 -60 7 {NoAI:1b,Awake:1b,Rotation:[0f,0f]}");
			context.runOnClient(mc -> mc.gui.hud.toggle());
			cmd(world, "tp @a 0.5 -56.5 18 180 10");
			context.waitTicks(40);
			world.getConnection().waitForChunksRender();
			context.takeScreenshot("tyrant_variants_front");
			cmd(world, "tp @a 13 -57 9 135 10");
			context.waitTicks(20);
			context.takeScreenshot("tyrant_variants_side");
			// 12-22: IV and VIII (odd widths, a 3-wide middle eye) side by side, close
			cmd(world, "summon wardenheart:sculk_tyrant_8 -3 -60 -14 {NoAI:1b,Awake:1b,Rotation:[0f,0f]}");
			cmd(world, "summon wardenheart:sculk_tyrant_4 4 -60 -14 {NoAI:1b,Awake:1b,Rotation:[0f,0f]}");
			cmd(world, "tp @a 0.5 -56.3 -5 180 8");
			context.waitTicks(20);
			context.takeScreenshot("tyrant_variants_8_vs_4");
			// 12-22: VI (another face on VIII) close, face to face
			cmd(world, "summon wardenheart:sculk_tyrant_6 0.5 -60 -30 {NoAI:1b,Awake:1b,Rotation:[0f,0f]}");
			cmd(world, "tp @a 0.5 -56.6 -24 180 3");
			context.waitTicks(20);
			context.takeScreenshot("tyrant_variants_6_face");
			cmd(world, "summon wardenheart:sculk_tyrant_7 0.5 -60 -50 {NoAI:1b,Awake:1b,Rotation:[0f,0f]}");
			cmd(world, "tp @a 0.5 -56.6 -44 180 3");
			context.waitTicks(20);
			context.takeScreenshot("tyrant_variants_7_face");
			cmd(world, "summon wardenheart:sculk_tyrant_10 0.5 -60 -70 {NoAI:1b,Awake:1b,Rotation:[0f,0f]}");
			cmd(world, "tp @a 0.5 -56.6 -64 180 3");
			context.waitTicks(20);
			context.takeScreenshot("tyrant_variants_10_face");
			cmd(world, "summon wardenheart:sculk_tyrant_9 0.5 -60 -90 {NoAI:1b,Awake:1b,Rotation:[0f,0f]}");
			cmd(world, "tp @a 0.5 -56.6 -84 180 3");
			context.waitTicks(20);
			context.takeScreenshot("tyrant_variants_9_face");
			context.runOnClient(mc -> mc.gui.hud.toggle());
		}
	}

	private static void cmd(final TestSingleplayerContext world, final String command) {
		world.getServer().runCommand(command);
	}
}
