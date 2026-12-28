package sk.kormos.wardenway.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.entity.TuffMason;

/**
 * 12-21 Lonzi: what a Mason needs, above the hotbar - only while you look at it (TuffMason.getHints), so it never pops up in
 * the middle of other things. 12-27: its chest, a porkchop, room in the chest, or a job.
 * 12-28 Lonzi ("prepisuje to"): its own line just above the action bar - a click's answer (compass, Plan) stays readable below it.
 */
public final class MasonHints {
	private static final double LOOK_RANGE = 16.0;
	private static final int EVERY_TICKS = 5;
	private static final int HINT_Y = 83;        // from the bottom: one line above vanilla's action bar (68 + 4 + a line)
	private static final int HINT_COLOR = 0xFFFFFFFF;
	private static Component current;

	private MasonHints() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(MasonHints::tick);
		HudElementRegistry.attachElementAfter(VanillaHudElements.OVERLAY_MESSAGE, WardenHeart.id("mason_hint"), MasonHints::draw);
	}

	private static void tick(final Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null) {
			current = null;
			return;
		}
		if (mc.isPaused() || player.tickCount % EVERY_TICKS != 0) {
			return;
		}
		TuffMason mason = lookedAt(player);
		current = mason != null && mason.getHints() != 0
				? Component.translatable("entity.wardenheart.tuff_mason.hint." + Integer.numberOfTrailingZeros(mason.getHints())) : null;
	}

	// Only while you look at it - it is gone the moment you look away.
	private static void draw(final GuiGraphicsExtractor graphics) {
		Minecraft mc = Minecraft.getInstance();
		Component hint = current;
		if (hint == null || mc.gui.screen() != null) {
			return;
		}
		graphics.text(mc.font, hint, (graphics.guiWidth() - mc.font.width(hint)) / 2, graphics.guiHeight() - HINT_Y, HINT_COLOR);
	}

	// What the hint line shows now (null = nothing) - for the tests.
	public static Component current() {
		return current;
	}

	// The Mason under the crosshair up to 16 blocks away, not through a wall.
	public static TuffMason lookedAt(final LocalPlayer player) {
		HitResult block = player.pick(LOOK_RANGE, 1.0F, false);
		double reach = block.getType() == HitResult.Type.MISS ? LOOK_RANGE : block.getLocation().distanceTo(player.getEyePosition());
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getLookAngle().scale(reach));
		AABB box = player.getBoundingBox().expandTowards(player.getLookAngle().scale(reach)).inflate(1.0);
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, box, e -> e instanceof TuffMason m && !m.isInvisible(), reach * reach);
		return hit != null && hit.getEntity() instanceof TuffMason mason ? mason : null;
	}
}
