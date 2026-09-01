package sk.kormos.wardenway.mixin;

import com.llamalad7.mixinextras.sugar.Local;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

import sk.kormos.wardenway.item.ModItems;

/**
 * Sprinting (and everything else routed through causeFoodExhaustion) costs no hunger while
 * wearing warden_leggings. causeFoodExhaustion is declared directly on Player, unlike
 * dampensVibrations (see EntityMixin) which is only inherited - Mixin needs the exact class a
 * method is declared in, not just any subclass that happens to inherit it. Learned the hard way:
 * the first version of this targeted Player for both and failed at runtime with
 * "could not find any targets matching 'dampensVibrations' in .../Player" - Player never
 * overrides it, so it doesn't exist in Player's own bytecode for Mixin to find.
 *
 * Also: the warden sword's vampire heal (see wardenheart$vampireSword below).
 */
@Mixin(Player.class)
public class PlayerMixin {
	// Cap 2 hearts (4.0 HP) per hit, per the original design note, to keep mob-farming from
	// turning into effective immortality.
	private static final float VAMPIRE_LIFESTEAL_RATIO = 0.15F;
	private static final float VAMPIRE_HEAL_CAP = 4.0F;

	@Inject(method = "causeFoodExhaustion", at = @At("HEAD"), cancellable = true)
	private void wardenheart$noExhaustionInWardenLeggings(float amount, CallbackInfo ci) {
		Player self = (Player) (Object) this;
		if (self.getItemBySlot(EquipmentSlot.LEGS).getItem() == ModItems.WARDEN_LEGGINGS) {
			ci.cancel();
		}
	}

	// Heals the wielder for 15% of the damage dealt (capped at 4.0 HP), but only on a "full
	// strength" hit - vanilla's own threshold (attackStrengthScale > 0.9F) for critical-eligible
	// hits, verified against the decompiled Player#attack(Entity). That's what makes this "fair":
	// spam-clicking resets the attack cooldown before it recovers, so those hits fail this check
	// and heal nothing, exactly like they'd deal reduced damage and never crit.
	//
	// Injected directly into attack() rather than a damage event: the AFTER_DAMAGE event (used
	// for the chestplate's thorns proc) fires after the whole attack, by which point the attack
	// cooldown has likely already reset for the next swing - reading attackStrengthScale there
	// would silently read the wrong value. Capturing "fullStrengthAttack" and "totalDamage" as
	// locals right where attack() itself computes them sidesteps that entirely. Captured by name
	// (not ordinal/type) since there are several other booleans/floats in scope at this point in
	// the method - safe here because this project's Minecraft mappings are unobfuscated
	// (name-based @Local explicitly doesn't work on obfuscated code, per MixinExtras' own docs).
	@Inject(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;causeFoodExhaustion(F)V"))
	private void wardenheart$vampireSword(
			Entity target, CallbackInfo ci,
			@Local(name = "fullStrengthAttack") boolean fullStrengthAttack,
			@Local(name = "totalDamage") float totalDamage) {
		Player self = (Player) (Object) this;
		if (fullStrengthAttack && self.getWeaponItem().getItem() == ModItems.WARDEN_SWORD) {
			self.heal(Math.min(totalDamage * VAMPIRE_LIFESTEAL_RATIO, VAMPIRE_HEAL_CAP));
		}
	}
}
