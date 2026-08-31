package sk.kormos.wardenway.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import net.minecraft.client.gui.screens.inventory.AnvilScreen;

import sk.kormos.wardenway.WardenHeart;

/**
 * Client-side twin of AnvilMenuMixin: AnvilScreen independently hardcodes the
 * same 40 threshold to decide whether to render "Too Expensive!" instead of
 * the cost number. Without this, the UI would show "Too Expensive!" in red
 * even though the (already-raised) server-side cap would actually let the
 * player take the result.
 *
 * Verified against decompiled AnvilScreen.java (`gradlew genClientOnlySources`)
 * — only one occurrence of the literal 40 in this class, so no ordinal needed.
 */
@Mixin(AnvilScreen.class)
public class AnvilScreenMixin {
	@ModifyConstant(method = "extractLabels", constant = @Constant(intValue = 40))
	private int wardenheart$raiseTooExpensiveCap(int original) {
		return WardenHeart.ANVIL_TOO_EXPENSIVE_COST;
	}
}
