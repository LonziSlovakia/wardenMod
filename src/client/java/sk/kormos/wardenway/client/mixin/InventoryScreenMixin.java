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
		for (int y : new int[] { AccessorySlot.TOTEM_Y, AccessorySlot.RING_Y }) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT, screen.wardenheart$leftPos() + AccessorySlot.X - 1, screen.wardenheart$topPos() + y - 1, 18, 18);
		}
	}
}
