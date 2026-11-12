package sk.kormos.wardenway.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import sk.kormos.wardenway.accessory.Accessories;

// v1.5 Tide Ring: swimming (sprinting in water) pushes 1.5x as hard -> 1.5x the speed; the water's drag stays the same.
@Mixin(LivingEntity.class)
public abstract class RingSwimMixin {
	@ModifyArg(method = "travelInWater", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;moveRelative(FLnet/minecraft/world/phys/Vec3;)V"), index = 0)
	private float wardenheart$ringSwim(final float speed) {
		return (Object) this instanceof Player player && Accessories.swimsFaster(player) ? speed * Accessories.RING_SWIM : speed;
	}
}
