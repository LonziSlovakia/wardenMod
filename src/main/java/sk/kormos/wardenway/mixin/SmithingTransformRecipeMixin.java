package sk.kormos.wardenway.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import sk.kormos.wardenway.item.WardenEnchantExclusions;

/**
 * Strips redundant enchants (Unbreaking, Mending, and the piece-specific one - Thorns, Swift
 * Sneak, etc.) when the netherite -> warden smithing upgrade carries an item's existing
 * enchantments over onto its warden result - see WardenEnchantExclusions. Without this, a
 * netherite chestplate enchanted with real Thorns III before upgrading would keep that Thorns III
 * stacked alongside the warden chestplate's own built-in thorns-style proc.
 *
 * assemble() just copies the base item's components (including enchantments) onto a fresh
 * ItemStack of the result type (TransmuteRecipe.createWithOriginalComponents) with no filtering
 * of its own, so this only needs to run after that copy, once, on the final component - it
 * doesn't need to touch the recipe's ingredient-matching logic at all.
 *
 * Mixin target verified against the decompiled SmithingTransformRecipe.java for this project's
 * exact Minecraft version, not guessed from memory.
 *
 * Targeted by full descriptor, not just "assemble" - the IDE's Mixin plugin flagged that name
 * alone as ambiguous (SmithingTransformRecipe/its Recipe<T> hierarchy has more than one method
 * named assemble, generics bridge methods being a likely cause), so the plain name could have
 * silently bound to the wrong overload.
 */
@Mixin(SmithingTransformRecipe.class)
public class SmithingTransformRecipeMixin {
	@ModifyReturnValue(
			method = "assemble(Lnet/minecraft/world/item/crafting/SmithingRecipeInput;)Lnet/minecraft/world/item/ItemStack;",
			at = @At("RETURN"))
	private ItemStack wardenheart$stripRedundantEnchantsOnUpgrade(ItemStack original) {
		ItemEnchantments stripped = WardenEnchantExclusions.stripBanned(
				EnchantmentHelper.getEnchantmentsForCrafting(original), original.getItem());
		EnchantmentHelper.setEnchantments(original, stripped);
		return original;
	}
}
