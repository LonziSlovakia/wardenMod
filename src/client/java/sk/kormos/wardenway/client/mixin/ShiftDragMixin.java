package sk.kormos.wardenway.client.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

// Lonzi: hold Shift + the left button and sweep the mouse over items - each one moves to the other side (chest <-> inventory)
// as if Shift-clicked. Vanilla only moves the first one; the drag does nothing while the hand is empty.
@Mixin(AbstractContainerScreen.class)
public abstract class ShiftDragMixin {
	@Shadow
	@Final
	protected AbstractContainerMenu menu;

	@Unique
	private @Nullable Slot wardenheart$lastMoved;

	@Shadow
	private @Nullable Slot getHoveredSlot(final double x, final double y) {
		throw new AssertionError();
	}

	@Shadow
	protected abstract void slotClicked(Slot slot, int slotId, int buttonNum, ContainerInput containerInput);

	// The click itself already moved the slot under the mouse - the sweep must not move it back.
	@Inject(method = "mouseClicked", at = @At("HEAD"))
	private void wardenheart$sweepStart(final MouseButtonEvent event, final boolean doubleClick, final CallbackInfoReturnable<Boolean> cir) {
		this.wardenheart$lastMoved = getHoveredSlot(event.x(), event.y());
	}

	@Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
	private void wardenheart$sweep(final MouseButtonEvent event, final double dx, final double dy, final CallbackInfoReturnable<Boolean> cir) {
		if (event.button() != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT || !event.hasShiftDown() || !this.menu.getCarried().isEmpty()) {
			return;
		}
		Slot hovered = getHoveredSlot(event.x(), event.y());
		if (hovered != null && hovered != this.wardenheart$lastMoved && hovered.hasItem()) {
			slotClicked(hovered, hovered.index, 0, ContainerInput.QUICK_MOVE);
			this.wardenheart$lastMoved = hovered;
			cir.setReturnValue(true);
		}
	}
}
