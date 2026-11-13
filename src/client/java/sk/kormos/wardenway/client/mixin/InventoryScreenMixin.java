package sk.kormos.wardenway.client.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sk.kormos.wardenway.accessory.AccessorySlot;

// v1.5: the inventory's background has no frames where the totem and ring slots are - draw vanilla's slot frame there.
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin {
	private static final Identifier SLOT = Identifier.withDefaultNamespace("container/slot");

	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void wardenheart$accessoryFrames(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		ContainerScreenAccessor screen = (ContainerScreenAccessor) this;
		for (int i = 0; i < AccessorySlot.YS.length; i++) {
			if (i == sk.kormos.wardenway.accessory.AccessoryContainer.CLAW && !sk.kormos.wardenway.accessory.Accessories.hasClawSlot(net.minecraft.client.Minecraft.getInstance().player)) {
				continue; // the Claw slot only with an emerald bracelet
			}
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT, screen.wardenheart$leftPos() + AccessorySlot.X - 1, screen.wardenheart$topPos() + AccessorySlot.YS[i] - 1, 18, 18);
		}
	}
}
