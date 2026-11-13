package sk.kormos.wardenway.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

// v1.5.5 Lonzi: the vanilla Warden's sonic boom a third weaker (10 -> 6.67, before armor). The Colossus' beam is a sonic boom
// too, but its attacker is the Colossus, so it stays as it is.
@Mixin(LivingEntity.class)
public abstract class SonicBoomMixin {
	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
	private float wardenheart$weakerSonicBoom(final float amount, final ServerLevel level, final DamageSource source) {
		return source.is(DamageTypes.SONIC_BOOM) && source.getEntity() instanceof Warden ? amount * 2.0F / 3.0F : amount;
	}
}
