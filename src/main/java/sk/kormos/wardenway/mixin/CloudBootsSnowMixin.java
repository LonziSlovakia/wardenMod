package sk.kormos.wardenway.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.PowderSnowBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sk.kormos.wardenway.item.ModItems;

// v1.5.2 Lonzi: Cloud Boots walk on powder snow like Leather Boots (vanilla has the leather ones written into the code).
@Mixin(PowderSnowBlock.class)
public abstract class CloudBootsSnowMixin {
	@Inject(method = "canEntityWalkOnPowderSnow", at = @At("RETURN"), cancellable = true)
	private static void wardenheart$cloudBoots(final Entity entity, final CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && entity instanceof LivingEntity living && living.getItemBySlot(EquipmentSlot.FEET).is(ModItems.CLOUD_BOOTS)) {
			cir.setReturnValue(true);
		}
	}
}
