package sk.kormos.wardenway.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.player.LocalPlayer;

import sk.kormos.wardenway.client.CloudJumpClient;

// Cloud Boots' jump, read exactly where vanilla reads the jump key: around input.tick() in aiStep.
// Before it: was jump held last tick? After it: is it held now? Held now, not before = a fresh press.
// The press that becomes a cloud jump clears the creative double-tap timer first, so vanilla's flight
// check later in aiStep only starts a new double-tap instead of flying.
@Mixin(LocalPlayer.class)
public class LocalPlayerCloudJumpMixin {
	@Unique
	private boolean wardenheart$jumpWasDown;

	@Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/ClientInput;tick()V"))
	private void wardenheart$beforeInput(final CallbackInfo ci) {
		this.wardenheart$jumpWasDown = ((LocalPlayer) (Object) this).input.keyPresses.jump();
	}

	@Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/ClientInput;tick()V", shift = At.Shift.AFTER))
	private void wardenheart$afterInput(final CallbackInfo ci) {
		LocalPlayer player = (LocalPlayer) (Object) this;
		boolean pressedNow = !this.wardenheart$jumpWasDown && player.input.keyPresses.jump();
		if (pressedNow && CloudJumpClient.ready(player)) {
			((PlayerJumpAccessor) player).wardenheart$setJumpTriggerTime(0);
		}
		CloudJumpClient.onInput(player, pressedNow);
	}
}
