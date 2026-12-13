package sk.kormos.wardenway.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

import sk.kormos.wardenway.item.BuilderWandItem;
import sk.kormos.wardenway.item.ModItems;

/**
 * The sparkling star of the Builder's Wand as the holder sees it (2026-12, Lonzi: "like a sparkler").
 * Other players get theirs from the server (BuilderWandItem.inventoryTick). In first person the sparks sit
 * about where the star of the drawn wand is on the screen, further from the camera, so they stay small.
 */
public final class WandSparkles {
	private WandSparkles() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(WandSparkles::tick);
	}

	private static void tick(final Minecraft mc) {
		final LocalPlayer player = mc.player;
		if (player == null || mc.level == null || mc.isPaused() || player.tickCount % BuilderWandItem.SPARK_TICKS != 0) {
			return;
		}
		for (final InteractionHand hand : InteractionHand.values()) {
			if (player.getItemInHand(hand).is(ModItems.BUILDER_WAND)) {
				final boolean right = BuilderWandItem.isRightHand(player, hand == InteractionHand.MAIN_HAND);
				final Vec3 tip = mc.options.getCameraType().isFirstPerson() ? screenTip(player, right) : BuilderWandItem.handTip(player, right);
				mc.level.addParticle(ParticleTypes.WITCH, tip.x, tip.y, tip.z, 0.0, 0.0, 0.0);
				if (player.tickCount % (BuilderWandItem.SPARK_TICKS * 4) == 0) {
					final double vx = (player.getRandom().nextDouble() - 0.5) * 0.06, vz = (player.getRandom().nextDouble() - 0.5) * 0.06;
					mc.level.addParticle(ParticleTypes.FIREWORK, tip.x, tip.y, tip.z, vx, 0.03, vz);
				}
			}
		}
	}

	// In first person: 1.3 blocks ahead along the view and far to the side of the hand - where the star is drawn (default FOV 70).
	private static Vec3 screenTip(final LocalPlayer player, final boolean rightHand) {
		final Vec3 look = player.getLookAngle();
		final double yaw = Math.toRadians(player.getYRot());
		final double side = rightHand ? 1.1 : -1.1;
		return player.getEyePosition().add(look.scale(1.3)).add(-Math.cos(yaw) * side, -0.08, -Math.sin(yaw) * side);
	}
}
