package sk.kormos.wardenway.mixin;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import sk.kormos.wardenway.accessory.AccessoryContainer;
import sk.kormos.wardenway.accessory.AccessorySlot;

/**
 * v1.5: the player's inventory gets the totem and ring slots (menu slots 46 and 47, after the off-hand at 45).
 * Shift-click moves a Totem / Tide Ring into its empty slot, and out of it back into the inventory.
 */
@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin extends AbstractCraftingMenu {
	private static final int FIRST_ACCESSORY = 46;

	protected InventoryMenuMixin(final MenuType<?> type, final int id, final int width, final int height) {
		super(type, id, width, height);
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void wardenheart$addAccessorySlots(final Inventory inventory, final boolean active, final Player owner, final CallbackInfo ci) {
		AccessoryContainer accessories = AccessoryContainer.of(owner);
		this.addSlot(new AccessorySlot(accessories, AccessoryContainer.TOTEM, owner));
		this.addSlot(new AccessorySlot(accessories, AccessoryContainer.RING, owner));
		this.addSlot(new AccessorySlot(accessories, AccessoryContainer.CLAW, owner));
	}

	@Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
	private void wardenheart$quickMoveAccessory(final Player player, final int slotIndex, final CallbackInfoReturnable<ItemStack> cir) {
		Slot slot = this.slots.get(slotIndex);
		if (!slot.hasItem()) {
			return;
		}
		ItemStack stack = slot.getItem();
		int from;
		int to;
		if (slotIndex >= FIRST_ACCESSORY) {
			from = 9;
			to = 45;
		} else if (slotIndex >= 9 && slotIndex <= 45) {
			int target = -1;
			for (int i = 0; i < 3; i++) {
				Slot accessory = this.slots.get(FIRST_ACCESSORY + i);
				if (AccessoryContainer.fits(i, stack) && !accessory.hasItem() && accessory.isActive()) {
					target = FIRST_ACCESSORY + i;
				}
			}
			if (target < 0) {
				return; // vanilla moves it as usual
			}
			from = target;
			to = target + 1;
		} else {
			return;
		}
		ItemStack before = stack.copy();
		if (!this.moveItemStackTo(stack, from, to, false)) {
			cir.setReturnValue(ItemStack.EMPTY);
			return;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY, before);
		} else {
			slot.setChanged();
		}
		cir.setReturnValue(before);
	}
}
