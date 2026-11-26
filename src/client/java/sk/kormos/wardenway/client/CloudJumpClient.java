package sk.kormos.wardenway.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.item.CloudJump;

/**
 * Cloud Boots, the client half (rewritten in v1.5.13, Lonzi: "it never worked for me").
 *
 * The jump press is read where vanilla reads it - LocalPlayerCloudJumpMixin calls onInput right after
 * LocalPlayer.aiStep's input.tick(), with the same "pressed now, not the tick before" test vanilla uses
 * for creative flight. A fresh press in the air with the boots on and the jump unused pushes the player up
 * once; landing, water, a ladder or flying gives it back. The creative double-tap timer is cleared at the
 * same moment, so that press never also starts flying.
 *
 * While in the air the XP bar turns into the jump's bar, like the horse's: light blue = ready, dark = used.
 * Light blue only after BAR_DELAY_TICKS in the air (Lonzi: no flashing while running or hopping down a block);
 * dark at once when the jump is used.
 */
public final class CloudJumpClient {
	private static final int BAR_DELAY_TICKS = 9; // 0.45 s (Lonzi, after v1.6.0 - 0.3 s was a bit too quick)
	// tools/texgen/gen_cloud_bar.py: the horse's jump bar in one color.
	private static final Identifier BAR_READY = WardenHeart.id("hud/cloud_jump_bar_ready");
	private static final Identifier BAR_USED = WardenHeart.id("hud/cloud_jump_bar_used");
	private static final int BAR_WIDTH = 182;
	private static final int BAR_HEIGHT = 5;
	private static final int BAR_BOTTOM = 24; // ContextualBar.MARGIN_BOTTOM

	private static boolean used;
	private static int airTicks;

	private CloudJumpClient() {
	}

	public static void register() {
		HudElementRegistry.replaceElement(VanillaHudElements.INFO_BAR, CloudJumpClient::barOrVanilla);
		HudElementRegistry.replaceElement(VanillaHudElements.EXPERIENCE_LEVEL, vanilla -> (graphics, delta) -> {
			if (!showBar(Minecraft.getInstance().player)) {
				vanilla.extractRenderState(graphics, delta);
			}
		});
	}

	// Every tick from LocalPlayerCloudJumpMixin, right after the keys were read. True = a cloud jump happened.
	public static boolean onInput(final LocalPlayer player, final boolean jumpPressedNow) {
		if (isGrounded(player)) {
			used = false;
			airTicks = 0;
			return false;
		}
		airTicks++;
		if (!jumpPressedNow || used || !CloudJump.canDoubleJump(player)) {
			return false;
		}
		Vec3 motion = player.getDeltaMovement();
		player.setDeltaMovement(motion.x, CloudJump.JUMP_POWER, motion.z);
		player.resetFallDistance();
		used = true;
		ClientPlayNetworking.send(new CloudJump.Payload());
		return true;
	}

	// The jump is still ready: a press now would be ours, not creative flight.
	public static boolean ready(final LocalPlayer player) {
		return !used && CloudJump.canDoubleJump(player);
	}

	private static boolean isGrounded(final LocalPlayer player) {
		return player.onGround() || player.isInWater() || player.onClimbable() || player.getAbilities().flying;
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

	private static boolean showBar(final LocalPlayer player) {
		return player != null && !player.isSpectator()
				&& ((used && !player.onGround()) || (airTicks >= BAR_DELAY_TICKS && CloudJump.canDoubleJump(player)));
	}

	private static void drawBar(final GuiGraphicsExtractor graphics) {
		int left = (graphics.guiWidth() - BAR_WIDTH) / 2;
		int top = graphics.guiHeight() - BAR_BOTTOM - BAR_HEIGHT;
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, used ? BAR_USED : BAR_READY, left, top, BAR_WIDTH, BAR_HEIGHT);
	}
}
