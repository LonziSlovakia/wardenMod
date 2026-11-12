package sk.kormos.wardenway.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

import sk.kormos.wardenway.item.CloudJump;

/**
 * Cloud Boots, the client half: jump pressed again in mid-air (a fresh press, not the held key from the
 * first jump) pushes you up once; landing - or water, a ladder, flying - gives the jump back.
 */
public final class CloudJumpClient {
	private static boolean wasJumpDown;
	private static boolean used;

	private CloudJumpClient() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(CloudJumpClient::tick);
	}

	private static void tick(final Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		if (player == null) {
			return;
		}
		boolean jumpDown = minecraft.options.keyJump.isDown() && minecraft.gui.screen() == null;
		if (player.onGround() || player.isInWater() || player.onClimbable() || player.getAbilities().flying) {
			used = false;
		} else if (jumpDown && !wasJumpDown && !used && CloudJump.canDoubleJump(player)) {
			Vec3 motion = player.getDeltaMovement();
			player.setDeltaMovement(motion.x, CloudJump.JUMP_POWER, motion.z);
			player.resetFallDistance();
			used = true;
			ClientPlayNetworking.send(new CloudJump.Payload());
		}
		wasJumpDown = jumpDown;
	}
}
