package sk.kormos.wardenway.accessory;

import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import sk.kormos.wardenway.WardenHeart;

// One accessory slot in the inventory (InventoryMenuMixin): one item, only what fits it, a faint icon while empty.
public class AccessorySlot extends Slot {
	// The column between the player and the crafting grid, above the off-hand slot (77, 62).
	public static final int X = 77;
	public static final int TOTEM_Y = 8;
	public static final int RING_Y = 26;
	private static final Identifier EMPTY_TOTEM = WardenHeart.id("container/slot/totem");
	private static final Identifier EMPTY_RING = WardenHeart.id("container/slot/ring");

	public AccessorySlot(final AccessoryContainer container, final int slot) {
		super(container, slot, X, slot == AccessoryContainer.TOTEM ? TOTEM_Y : RING_Y);
	}

	@Override
	public boolean mayPlace(final ItemStack stack) {
		return AccessoryContainer.fits(getContainerSlot(), stack);
	}

	@Override
	public int getMaxStackSize() {
		return 1;
	}

	@Override
	public @Nullable Identifier getNoItemIcon() {
		return getContainerSlot() == AccessoryContainer.TOTEM ? EMPTY_TOTEM : EMPTY_RING;
	}
}
