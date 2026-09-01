package sk.kormos.wardenway.mixin;

import java.util.stream.Stream;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import sk.kormos.wardenway.item.WardenEnchantExclusions;

/**
 * Blocks the enchanting table from ever rolling e.g. Thorns onto a warden_chestplate - see
 * WardenEnchantExclusions. Further-filters the Stream returned by the Stream#filter call inside
 * EnchantmentHelper#getAvailableEnchantmentResults (which is what decides which enchantments the
 * table is even allowed to consider for a given item) rather than the surrounding lambda, which
 * would be a synthetic method with a fragile name to target.
 *
 * Uses @ModifyExpressionValue (MixinExtras), not @Redirect: @Redirect claims a call site
 * exclusively, and another mod redirecting the same Stream#filter call (unlikely here, but
 * AnvilMenuMixin got bitten by exactly this with Fabric API on a different call) would crash
 * the game at bootstrap. @ModifyExpressionValue chains safely instead.
 *
 * Mixin target verified against the decompiled EnchantmentHelper.java for this project's exact
 * Minecraft version, not guessed from memory.
 */
@Mixin(EnchantmentHelper.class)
public class EnchantmentHelperMixin {
	@ModifyExpressionValue(method = "getAvailableEnchantmentResults", at = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;filter(Ljava/util/function/Predicate;)Ljava/util/stream/Stream;"))
	private static Stream<Holder<Enchantment>> wardenheart$excludeConflictingEnchants(
			Stream<Holder<Enchantment>> original, @Local(argsOnly = true) ItemStack itemStack) {
		return original.filter(holder -> !WardenEnchantExclusions.isBanned(itemStack.getItem(), holder));
	}
}
