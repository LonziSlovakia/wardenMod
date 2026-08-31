package sk.kormos.wardenway.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import sk.kormos.wardenway.item.ModItems;

/**
 * Full warden set bonus: dampensVibrations() is the exact hook the Warden itself uses to ignore
 * its own footsteps - reusing it here means sculk sensors/shriekers stop noticing the player at
 * all while all four warden pieces are worn, with zero custom vibration-suppression logic needed.
 *
 * Targets Entity, not Player: dampensVibrations() is declared on Entity and never overridden by
 * Player, so Mixin can only find it there (targeting Player directly failed at runtime -
 * "could not find any targets matching 'dampensVibrations'" - Player's own bytecode doesn't
 * contain the method, it's purely inherited).
 */
@Mixin(Entity.class)
public class EntityMixin {
	@Inject(method = "dampensVibrations", at = @At("HEAD"), cancellable = true)
	private void wardenheart$fullSetDampensVibrations(CallbackInfoReturnable<Boolean> cir) {
		if (!((Object) this instanceof Player self)) {
			return;
		}

		boolean fullSet = self.getItemBySlot(EquipmentSlot.HEAD).getItem() == ModItems.WARDEN_HELMET
				&& self.getItemBySlot(EquipmentSlot.CHEST).getItem() == ModItems.WARDEN_CHESTPLATE
				&& self.getItemBySlot(EquipmentSlot.LEGS).getItem() == ModItems.WARDEN_LEGGINGS
				&& self.getItemBySlot(EquipmentSlot.FEET).getItem() == ModItems.WARDEN_BOOTS;
		if (fullSet) {
			cir.setReturnValue(true);
		}
	}
}
