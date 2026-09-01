package sk.kormos.wardenway.mixin;

import java.util.Map;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.item.WardenEnchantExclusions;

/**
 * Raises the vanilla anvil "Too Expensive!" cap and replaces the exponential
 * prior-work repair-cost penalty with a gentler one, so enchant levels above
 * vanilla max are actually obtainable through the anvil.
 *
 * Deliberately does NOT raise the enchantments' own data-driven max_level
 * (data/minecraft/enchantment/*.json) - that field is also read by the
 * enchanting table's roll logic (EnchantmentHelper#getAvailableEnchantmentResults
 * loops enchantment.getMaxLevel() downward), so doing it there let the table
 * roll these higher levels directly too, which wasn't the intent: only
 * combining at the anvil should exceed vanilla max. Instead, the level clamp
 * inside createResult() is redirected to consult an anvil-only override map,
 * identifying the enchantment via the Holder already in scope at that call
 * site (captured with MixinExtras @Local) rather than its own getMaxLevel().
 *
 * Mixin targets verified against the decompiled AnvilMenu.java for this
 * project's exact Minecraft version (net/minecraft/world/inventory/AnvilMenu.java,
 * via `gradlew genCommonSources`), not guessed from memory.
 *
 * Uses @ModifyExpressionValue (MixinExtras), not @Redirect, throughout: @Redirect claims a call
 * site exclusively, and Fabric API's own fabric-item-api-v1 mixin also hooks AnvilMenu's
 * canEnchant() call (for its AllowEnchantingEvent) - two @Redirects on the identical instruction
 * crashed the game at bootstrap ("failed injection check, (0/1) succeeded"). That's also part of
 * why the enchant-exclusion logic below filters getEnchantmentsForCrafting() instead of
 * canEnchant() directly - see its own comment.
 */
@Mixin(AnvilMenu.class)
public class AnvilMenuMixin {
	@Unique
    private static final Map<ResourceKey<Enchantment>, Integer> ANVIL_MAX_LEVEL_OVERRIDES = Map.of(
			Enchantments.FORTUNE, 5,
			Enchantments.UNBREAKING, 5,
			Enchantments.EFFICIENCY, 7,
			Enchantments.SHARPNESS, 8,
			Enchantments.PROTECTION, 6,
			Enchantments.BLAST_PROTECTION, 6,
			Enchantments.FIRE_PROTECTION, 6,
			Enchantments.PROJECTILE_PROTECTION, 6,
			Enchantments.THORNS, 5
	);

	@ModifyExpressionValue(method = "createResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/Enchantment;getMaxLevel()I"))
	private int wardenheart$anvilMaxLevel(int original, @Local(name = "enchantmentHolder") Holder<Enchantment> enchantmentHolder) {
		for (Map.Entry<ResourceKey<Enchantment>, Integer> entry : ANVIL_MAX_LEVEL_OVERRIDES.entrySet()) {
			if (enchantmentHolder.is(entry.getKey())) {
				return entry.getValue();
			}
		}

		return original;
	}

	// Strips e.g. Thorns off both sides of the combine before compatibility is even checked - see
	// WardenEnchantExclusions for why (would stack with a warden piece's built-in equivalent
	// effect). This has to happen this early, not as a canEnchant()-level block: vanilla has
	// "if (player.hasInfiniteMaterials() || ...) compatible = true;" right after canEnchant() is
	// read, which would silently bypass a block placed there whenever the player is in creative -
	// confirmed in-game (Thorns V still went through in creative with the canEnchant-level
	// version tried first). Stripping the source ItemEnchantments instead means there's nothing
	// left for that override to make "compatible" again.
	//
	// getEnchantmentsForCrafting(ItemStack) is called twice in createResult(): ordinal 0 for the
	// base item being modified ("result", a copy of "input"), ordinal 1 for the addition
	// (typically an enchanted book). Both need the same filter, keyed on "input"'s item since
	// that's what's actually being enchanted either way.
	@ModifyExpressionValue(method = "createResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentsForCrafting(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/enchantment/ItemEnchantments;", ordinal = 0))
	private ItemEnchantments wardenheart$stripBannedFromBase(ItemEnchantments original, @Local(name = "input") ItemStack input) {
		return WardenEnchantExclusions.stripBanned(original, input.getItem());
	}

	@ModifyExpressionValue(method = "createResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentsForCrafting(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/enchantment/ItemEnchantments;", ordinal = 1))
	private ItemEnchantments wardenheart$stripBannedFromAddition(ItemEnchantments original, @Local(name = "input") ItemStack input) {
		return WardenEnchantExclusions.stripBanned(original, input.getItem());
	}

	// createResult() has three occurrences of the literal 40:
	//   ordinal 0 -> "price = 40" penalty when stacking multiple items (unrelated, left alone)
	//   ordinal 1 -> pure-rename cost clamp (unrelated to enchant cost, left alone)
	//   ordinal 2 -> the actual gate that empties the result slot ("Too Expensive!")
	// This only changes ordinal 2.
	@ModifyConstant(method = "createResult", constant = @Constant(intValue = 40, ordinal = 2))
	private int wardenheart$raiseTooExpensiveCap(int original) {
		return WardenHeart.ANVIL_TOO_EXPENSIVE_COST;
	}

	@Inject(method = "calculateIncreasedRepairCost", at = @At("HEAD"), cancellable = true)
	private static void wardenheart$linearRepairCost(int baseCost, CallbackInfoReturnable<Integer> cir) {
		cir.setReturnValue(baseCost + WardenHeart.ANVIL_REPAIR_COST_INCREMENT);
	}
}
