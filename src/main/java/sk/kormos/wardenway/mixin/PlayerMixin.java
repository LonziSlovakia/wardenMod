package sk.kormos.wardenway.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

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
 */
@Mixin(Player.class)
public class PlayerMixin {
	@Inject(method = "causeFoodExhaustion", at = @At("HEAD"), cancellable = true)
	private void wardenheart$noExhaustionInWardenLeggings(float amount, CallbackInfo ci) {
		Player self = (Player) (Object) this;
		if (self.getItemBySlot(EquipmentSlot.LEGS).getItem() == ModItems.WARDEN_LEGGINGS) {
			ci.cancel();
		}
	}
}
