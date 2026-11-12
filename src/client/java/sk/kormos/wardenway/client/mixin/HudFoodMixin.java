package sk.kormos.wardenway.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.effect.ModEffects;

// Satiated: every drumstick of the food bar gets a golden outline - it won't go down while it lasts.
@Mixin(Hud.class)
public abstract class HudFoodMixin {
	private static final Identifier GOLDEN_OUTLINE = WardenHeart.id("textures/gui/food_golden_outline.png");

	@Inject(method = "extractFood", at = @At("TAIL"))
	private void wardenheart$goldenFood(final GuiGraphicsExtractor graphics, final Player player, final int yLineBase, final int xRight, final CallbackInfo ci) {
		if (!player.hasEffect(ModEffects.SATIATED)) {
			return;
		}
		for (int i = 0; i < 10; i++) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, GOLDEN_OUTLINE, xRight - i * 8 - 9, yLineBase, 0.0F, 0.0F, 9, 9, 9, 9);
		}
	}
}
