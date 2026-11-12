package sk.kormos.wardenway.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sk.kormos.wardenway.accessory.Accessories;

// v1.5: a Tide Ring with a gold charm in the ring slot counts as gold for piglins, like a piece of golden armor.
@Mixin(PiglinAi.class)
public abstract class PiglinGoldRingMixin {
	@Inject(method = "isWearingSafeArmor", at = @At("RETURN"), cancellable = true)
	private static void wardenheart$goldRing(final LivingEntity entity, final CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && entity instanceof Player player && Accessories.hasGoldCharm(player)) {
			cir.setReturnValue(true);
		}
	}
}
