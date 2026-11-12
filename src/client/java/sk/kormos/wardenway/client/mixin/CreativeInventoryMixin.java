package sk.kormos.wardenway.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sk.kormos.wardenway.accessory.AccessoryContainer;
import sk.kormos.wardenway.mixin.SlotAccessor;

// v1.5: the creative inventory tab would put the accessory slots over the hotbar - hide them there (survival shows them).
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeInventoryMixin {
	@Inject(method = "selectTab", at = @At("TAIL"))
	private void wardenheart$hideAccessories(final CreativeModeTab tab, final CallbackInfo ci) {
		for (Slot slot : ((AbstractContainerScreen<?>) (Object) this).getMenu().slots) {
			if (slot.container instanceof AccessoryContainer) {
				((SlotAccessor) slot).wardenheart$setX(-2000);
				((SlotAccessor) slot).wardenheart$setY(-2000);
			}
		}
	}
}
