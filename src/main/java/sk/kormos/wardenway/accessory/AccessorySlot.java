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
	public static final int CLAW_Y = 44;
	public static final int[] YS = { TOTEM_Y, RING_Y, CLAW_Y };
	private static final Identifier EMPTY_TOTEM = WardenHeart.id("container/slot/totem");
	private static final Identifier EMPTY_RING = WardenHeart.id("container/slot/ring");
	private static final Identifier EMPTY_CLAW = WardenHeart.id("container/slot/claw");
	private final net.minecraft.world.entity.player.Player owner;

	public AccessorySlot(final AccessoryContainer container, final int slot, final net.minecraft.world.entity.player.Player owner) {
		super(container, slot, X, YS[slot], Slot.Section.EQUIPMENT);
		this.owner = owner;
	}

	// the Claw slot is there only while an emerald bracelet is worn
	@Override
	public boolean isActive() {
		return getContainerSlot() != AccessoryContainer.CLAW || Accessories.hasClawSlot(this.owner);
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
		return switch (getContainerSlot()) {
			case AccessoryContainer.TOTEM -> EMPTY_TOTEM;
			case AccessoryContainer.RING -> EMPTY_RING;
			default -> EMPTY_CLAW;
		};
	}
}
