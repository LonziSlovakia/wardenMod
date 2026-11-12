package sk.kormos.wardenway.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.DyeColor;

@Mixin(Wolf.class)
public interface WolfAccessor {
	@Invoker("setCollarColor")
	void wardenheart$setCollarColor(DyeColor color);
}
