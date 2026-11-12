package sk.kormos.wardenway.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.player.Player;

import sk.kormos.wardenway.effect.ModEffects;

// Satiated: running, jumping, fighting, mining and the Hunger effect cost no food while it lasts.
@Mixin(Player.class)
public abstract class FoodExhaustionMixin {
	@Inject(method = "causeFoodExhaustion", at = @At("HEAD"), cancellable = true)
	private void wardenheart$satiated(final float amount, final CallbackInfo ci) {
		if (((Player) (Object) this).hasEffect(ModEffects.SATIATED)) {
			ci.cancel();
		}
	}
}
