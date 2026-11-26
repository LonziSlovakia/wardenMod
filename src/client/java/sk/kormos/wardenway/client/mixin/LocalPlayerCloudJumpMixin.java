package sk.kormos.wardenway.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.player.LocalPlayer;

import sk.kormos.wardenway.client.CloudJumpClient;

// Creative: the second jump press in the air is the Cloud Boots' jump, not "start flying" (Lonzi tests in creative).
// Clearing the double-tap timer while the jump is ready makes vanilla count that press as a first tap -
// a third quick press still starts flying.
@Mixin(LocalPlayer.class)
public class LocalPlayerCloudJumpMixin {
	@Inject(method = "aiStep", at = @At("HEAD"))
	private void wardenheart$cloudJumpBeforeFlight(final CallbackInfo ci) {
		LocalPlayer player = (LocalPlayer) (Object) this;
		if (CloudJumpClient.holdsOffFlight(player)) {
			((PlayerJumpAccessor) player).wardenheart$setJumpTriggerTime(0);
		}
	}
}
