package sk.kormos.wardenway.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.core.Holder;
import net.minecraft.server.commands.EnchantCommand;
import net.minecraft.world.item.enchantment.Enchantment;

import sk.kormos.wardenway.item.EnchantLevelCaps;

/**
 * /enchant refuses levels above Enchantment#getMaxLevel() ("... the maximum level supported is 5").
 * Both getMaxLevel() calls in EnchantCommand#enchant (the check and the error message) now return the
 * raised caps from EnchantLevelCaps, e.g. /enchant @s sharpness 8 works. Verified against the
 * decompiled 26.2 EnchantCommand.java.
 */
@Mixin(EnchantCommand.class)
public class EnchantCommandMixin {
	@ModifyExpressionValue(method = "enchant", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/Enchantment;getMaxLevel()I"))
	private static int wardenheart$raisedMaxLevel(int original, @Local(argsOnly = true) Holder<Enchantment> enchantmentHolder) {
		return EnchantLevelCaps.maxLevel(enchantmentHolder, original);
	}
}
