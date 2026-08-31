package sk.kormos.wardenway.mixin;

import java.util.Map;

import com.llamalad7.mixinextras.sugar.Local;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

import sk.kormos.wardenway.WardenHeart;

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
			Enchantments.PROJECTILE_PROTECTION, 6
	);

	@Redirect(method = "createResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/Enchantment;getMaxLevel()I"))
	private int wardenheart$anvilMaxLevel(Enchantment enchantment, @Local Holder<Enchantment> enchantmentHolder) {
		for (Map.Entry<ResourceKey<Enchantment>, Integer> entry : ANVIL_MAX_LEVEL_OVERRIDES.entrySet()) {
			if (enchantmentHolder.is(entry.getKey())) {
				return entry.getValue();
			}
		}

		return enchantment.getMaxLevel();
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
