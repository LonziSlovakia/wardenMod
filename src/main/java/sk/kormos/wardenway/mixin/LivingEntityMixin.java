package sk.kormos.wardenway.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import sk.kormos.wardenway.item.WardenArmorEffects;
import sk.kormos.wardenway.item.WardenStun;

/**
 * Full warden set bonus, part 2: immunity to the Darkness effect while all four pieces are worn.
 * canBeAffected() is the exact hook vanilla's own addEffect() checks before an effect is ever
 * applied (verified against decompiled source) - blocking Darkness there means it's blocked
 * regardless of source (Warden roar, our own arena/portal shriekers, anything else), not just the
 * ones this mod happens to control.
 *
 * Targets LivingEntity, not Player: canBeAffected() is declared on LivingEntity and never
 * overridden by Player (same "Mixin needs the exact declaring class" lesson as EntityMixin's
 * dampensVibrations()).
 */
@Mixin(LivingEntity.class)
public class LivingEntityMixin {
	@Inject(method = "canBeAffected", at = @At("HEAD"), cancellable = true)
	private void wardenheart$fullSetDarknessImmunity(final MobEffectInstance newEffect, final CallbackInfoReturnable<Boolean> cir) {
		if (!((Object) this instanceof Player self) || !newEffect.is(MobEffects.DARKNESS)) {
			return;
		}

		if (WardenArmorEffects.hasFullSet(self)) {
			cir.setReturnValue(false);
		}
	}

	// Warden Horn stun: "immobile" makes LivingEntity#aiStep skip the mob's whole AI for the duration.
	@Inject(method = "isImmobile", at = @At("HEAD"), cancellable = true)
	private void wardenheart$stunned(final CallbackInfoReturnable<Boolean> cir) {
		if (((LivingEntity) (Object) this).hasAttached(WardenStun.STUNNED)) {
			cir.setReturnValue(true);
		}
	}
}
