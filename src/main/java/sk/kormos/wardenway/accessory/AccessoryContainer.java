package sk.kormos.wardenway.accessory;

import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import sk.kormos.wardenway.item.ModItems;

// v1.5: the player's two accessory slots - a Totem of Undying and a ring (Tide Ring). Saved with the player like the Ender Chest.
public class AccessoryContainer extends SimpleContainer {
	public static final int TOTEM = 0;
	public static final int RING = 1;
	public static final int CLAW = 2; // v1.5.6: only with an emerald bracelet

	public AccessoryContainer() {
		super(3);
	}

	public static AccessoryContainer of(final Player player) {
		return ((AccessoryHolder) player).wardenheart$accessories();
	}

	// What may go into each slot.
	public static boolean fits(final int slot, final ItemStack stack) {
		return switch (slot) {
			case TOTEM -> stack.is(Items.TOTEM_OF_UNDYING);
			case RING -> stack.is(ModItems.TIDE_RING);
			default -> stack.is(ModItems.CLAW) || stack.is(ModItems.DOUBLE_CLAW);
		};
	}

	public boolean hasRing() {
		return getItem(RING).is(ModItems.TIDE_RING);
	}

	public void fromSlots(final ValueInput.TypedInputList<ItemStackWithSlot> list) {
		clearContent();
		for (ItemStackWithSlot item : list) {
			if (item.isValidInContainer(getContainerSize())) {
				setItem(item.slot(), item.stack());
			}
		}
	}

	public void storeAsSlots(final ValueOutput.TypedOutputList<ItemStackWithSlot> output) {
		for (int i = 0; i < getContainerSize(); i++) {
			if (!getItem(i).isEmpty()) {
				output.add(new ItemStackWithSlot(i, getItem(i)));
			}
		}
	}

	public void copyFrom(final AccessoryContainer other) {
		for (int i = 0; i < getContainerSize(); i++) {
			setItem(i, other.getItem(i).copy());
		}
	}
}
