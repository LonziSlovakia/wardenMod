package sk.kormos.wardenway.client.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sk.kormos.wardenway.accessory.AccessoryContainer;
import sk.kormos.wardenway.mixin.SlotAccessor;

/**
 * v1.5.1 Lonzi: the totem and bracelet slots in the creative inventory tab too. Vanilla would put them over the hotbar
 * (it lays out every slot it doesn't know as inventory) - here they go to the right of the armor, mirroring the off-hand
 * on the left, and get a slot frame (the tab's background has none there).
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeInventoryMixin {
	private static final int X = 142;
	private static final int[] Y = { 11, 29, 47 };
	private static final Identifier SLOT = Identifier.withDefaultNamespace("container/slot");

	@Shadow
	private static CreativeModeTab selectedTab;

	@Inject(method = "selectTab", at = @At("TAIL"))
	private void wardenheart$placeAccessories(final CreativeModeTab tab, final CallbackInfo ci) {
		// in creative every slot is wrapped and getContainerSlot() gives the menu index (46, 47) - so go by their order: totem, bracelet
		int next = 0;
		for (Slot slot : ((AbstractContainerScreen<?>) (Object) this).getMenu().slots) {
			if (slot.container instanceof AccessoryContainer && next < Y.length) {
				((SlotAccessor) slot).wardenheart$setX(X);
				((SlotAccessor) slot).wardenheart$setY(Y[next++]);
			}
		}
	}

	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void wardenheart$accessoryFrames(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float a, final CallbackInfo ci) {
		if (selectedTab.getType() != CreativeModeTab.Type.INVENTORY) {
			return;
		}
		ContainerScreenAccessor screen = (ContainerScreenAccessor) this;
		for (int i = 0; i < Y.length; i++) {
			if (i == sk.kormos.wardenway.accessory.AccessoryContainer.CLAW && !sk.kormos.wardenway.accessory.Accessories.hasClawSlot(net.minecraft.client.Minecraft.getInstance().player)) {
				continue; // the Claw slot only with an emerald bracelet
			}
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT, screen.wardenheart$leftPos() + X - 1, screen.wardenheart$topPos() + Y[i] - 1, 18, 18);
		}
	}
}
