package sk.kormos.wardenway.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import sk.kormos.wardenway.item.CloudJump;

/**
 * Cloud Boots, the client half: jump pressed again in mid-air (a fresh press, not the held key from the
 * first jump) pushes you up once; landing - or water, a ladder, flying - gives the jump back.
 * While in the air the XP bar turns into the jump's bar (Lonzi, v1.5.10): light blue = the jump is ready,
 * dark = used. On the ground the XP bar is back. Running and hopping down one block don't flash it: the bar
 * comes only after BAR_DELAY_TICKS in the air, or at once when the jump is used.
 */
public final class CloudJumpClient {
	private static boolean wasJumpDown;
	private static boolean used;
	private static int airTicks;
	private static final int BAR_DELAY_TICKS = 25; // 1.25 s (Lonzi)
	private static final Identifier BAR_BACKGROUND = Identifier.withDefaultNamespace("hud/experience_bar_background");
	private static final int BAR_WIDTH = 182;
	private static final int BAR_HEIGHT = 5;
	private static final int BAR_BOTTOM = 24; // ContextualBar.MARGIN_BOTTOM
	private static final int READY_COLOR = 0xFF7FD4FF;
	private static final int READY_SHINE = 0xFFC8EEFF;
	private static final int USED_COLOR = 0xFF22405A;

	private CloudJumpClient() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(CloudJumpClient::tick);
		HudElementRegistry.replaceElement(VanillaHudElements.INFO_BAR, CloudJumpClient::barOrVanilla);
		HudElementRegistry.replaceElement(VanillaHudElements.EXPERIENCE_LEVEL, vanilla -> (graphics, delta) -> {
			if (!showBar(Minecraft.getInstance().player)) {
				vanilla.extractRenderState(graphics, delta);
			}
		});
	}

	// In the air with Cloud Boots: our bar instead of the XP bar (or the locator bar).
	private static HudElement barOrVanilla(final HudElement vanilla) {
		return (graphics, delta) -> {
			if (showBar(Minecraft.getInstance().player)) {
				drawBar(graphics);
			} else {
				vanilla.extractRenderState(graphics, delta);
			}
		};
	}

	// Jump still ready in the air, or already used and not landed yet.
	private static boolean showBar(final LocalPlayer player) {
		return player != null && !player.isSpectator()
				&& ((used && !player.onGround()) || (airTicks >= BAR_DELAY_TICKS && CloudJump.canDoubleJump(player)));
	}

	// The vanilla XP bar frame, filled light blue (ready) or dark (used).
	private static void drawBar(final GuiGraphicsExtractor graphics) {
		int left = (graphics.guiWidth() - BAR_WIDTH) / 2;
		int top = graphics.guiHeight() - BAR_BOTTOM - BAR_HEIGHT;
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BAR_BACKGROUND, left, top, BAR_WIDTH, BAR_HEIGHT);
		graphics.fill(left + 1, top + 1, left + BAR_WIDTH - 1, top + BAR_HEIGHT - 1, used ? USED_COLOR : READY_COLOR);
		if (!used) {
			graphics.fill(left + 1, top + 1, left + BAR_WIDTH - 1, top + 2, READY_SHINE);
		}
	}

	private static void tick(final Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		if (player == null) {
			return;
		}
		boolean jumpDown = minecraft.options.keyJump.isDown() && minecraft.gui.screen() == null;
		if (player.onGround() || player.isInWater() || player.onClimbable() || player.getAbilities().flying) {
			used = false;
			airTicks = 0;
		} else {
			airTicks++;
		}
		if (jumpDown && !wasJumpDown && !used && CloudJump.canDoubleJump(player)) {
			Vec3 motion = player.getDeltaMovement();
			player.setDeltaMovement(motion.x, CloudJump.JUMP_POWER, motion.z);
			player.resetFallDistance();
			used = true;
			ClientPlayNetworking.send(new CloudJump.Payload());
		}
		wasJumpDown = jumpDown;
	}
}
