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

import sk.kormos.wardenway.WardenHeart;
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
	private static int sinceUsed;
	private static final int BAR_DELAY_TICKS = 25; // 1.25 s (Lonzi)
	// Like the horse's jump bar, one color (tools/texgen/gen_cloud_bar.py): light blue ready, dark used.
	private static final Identifier BAR_READY = WardenHeart.id("hud/cloud_jump_bar_ready");
	private static final Identifier BAR_USED = WardenHeart.id("hud/cloud_jump_bar_used");
	private static final int BAR_WIDTH = 182;
	private static final int BAR_HEIGHT = 5;
	private static final int BAR_BOTTOM = 24; // ContextualBar.MARGIN_BOTTOM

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

	private static void drawBar(final GuiGraphicsExtractor graphics) {
		int left = (graphics.guiWidth() - BAR_WIDTH) / 2;
		int top = graphics.guiHeight() - BAR_BOTTOM - BAR_HEIGHT;
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, used ? BAR_USED : BAR_READY, left, top, BAR_WIDTH, BAR_HEIGHT);
	}

	// In the air with the jump still unused, or used this very tick (the press may reach vanilla a tick later):
	// then a jump press is not creative flight (LocalPlayerCloudJumpMixin).
	public static boolean holdsOffFlight(final LocalPlayer player) {
		return (!used || sinceUsed <= 1) && CloudJump.canDoubleJump(player);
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
		sinceUsed++;
		if (jumpDown && !wasJumpDown && !used && CloudJump.canDoubleJump(player)) {
			Vec3 motion = player.getDeltaMovement();
			player.setDeltaMovement(motion.x, CloudJump.JUMP_POWER, motion.z);
			player.resetFallDistance();
			used = true;
			sinceUsed = 0;
			ClientPlayNetworking.send(new CloudJump.Payload());
		}
		wasJumpDown = jumpDown;
	}
}
