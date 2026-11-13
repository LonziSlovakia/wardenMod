package sk.kormos.wardenway.mixin;

import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

// v1.5.5 Lonzi: the vanilla Warden a little weaker - 20 % less health (500 -> 400). Its sonic boom: SonicBoomMixin.
@Mixin(Warden.class)
public abstract class VanillaWardenMixin {
	@ModifyConstant(method = "createAttributes", constant = @Constant(doubleValue = 500.0))
	private static double wardenheart$health(final double health) {
		return health * 0.8;
	}
}
