package sk.kormos.wardenway.block;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * 12-21 Lonzi: the Decrafting Table's screen - an item goes in on the left, the 3x3 grid on the right shows what it turns
 * into (a preview, drawn faded by DecraftingTableScreen). Taking anything from the preview decrafts: the input loses one
 * recipe's worth (4 stairs) and the rest of the grid becomes real items to take. When the grid is empty again, the next
 * preview appears - shift-click on a cell decrafts again and again while that cell keeps the same item.
 * Like the Siphoning Table no BlockEntity: the slots exist only while the screen is open, closing gives everything back.
 * Positions must match tools/texgen/gen_decrafting.py (the GUI texture).
 */
public class DecraftingTableMenu extends AbstractContainerMenu {
	public static final int INPUT_X = 33;
	public static final int INPUT_Y = 35;
	public static final int GRID_X = 98;
	public static final int GRID_Y = 17;
	private static final int INPUT_SLOT = 0;
	private static final int GRID_START = 1;
	private static final int INV_SLOT_START = 10;
	private static final int USE_ROW_SLOT_START = 37;
	private static final int USE_ROW_SLOT_END = 46;

	private final ContainerLevelAccess access;
	private final DataSlot preview = DataSlot.standalone();  // 1 = the grid only shows what would come out
	private final DataSlot needed = DataSlot.standalone();   // > 0 = the input has fewer than one recipe's worth
	private int neededForPreview;
	private final Container input = new SimpleContainer(1) {
		@Override
		public void setChanged() {
			super.setChanged();
			DecraftingTableMenu.this.slotsChanged(this);
		}
	};
	private final Container grid = new SimpleContainer(9);

	public DecraftingTableMenu(final int containerId, final Inventory inventory) {
		this(containerId, inventory, ContainerLevelAccess.NULL);
	}

	public DecraftingTableMenu(final int containerId, final Inventory inventory, final ContainerLevelAccess access) {
		super(ModMenuTypes.DECRAFTING_TABLE, containerId);
		this.access = access;
		this.addSlot(new Slot(this.input, 0, INPUT_X, INPUT_Y, Slot.Section.INPUT));
		for (int i = 0; i < 9; i++) {
			this.addSlot(new Slot(this.grid, i, GRID_X + i % 3 * 18, GRID_Y + i / 3 * 18, Slot.Section.RESULT) {
				@Override
				public boolean mayPlace(final ItemStack stack) {
					return false;
				}

				@Override
				public void onTake(final Player player, final ItemStack taken) {
					DecraftingTableMenu.this.taken(player);
					super.onTake(player, taken);
				}
			});
		}
		this.addStandardInventorySlots(inventory, 8, 84);
		this.addDataSlot(this.preview);
		this.addDataSlot(this.needed);
	}

	public boolean isPreview() {
		return this.preview.get() == 1;
	}

	public int getNeeded() {
		return this.needed.get();
	}

	@Override
	public void slotsChanged(final Container container) {
		super.slotsChanged(container);
		if (container == this.input) {
			this.access.execute((level, pos) -> this.refresh(level.getServer()));
		}
	}

	// New preview from the input - only while the grid holds no real items.
	private void refresh(final net.minecraft.server.MinecraftServer server) {
		if (!this.isPreview() && !this.grid.isEmpty()) {
			return;
		}
		Decrafting.Result result = Decrafting.of(server, this.input.getItem(0));
		boolean ok = Decrafting.givesSomething(result);
		for (int i = 0; i < 9; i++) {
			this.grid.setItem(i, ok ? result.grid()[i].copy() : ItemStack.EMPTY);
		}
		this.preview.set(ok ? 1 : 0);
		this.neededForPreview = ok ? result.needed() : 0;
		this.needed.set(result != null && result.grid() == null ? result.needed() : 0);
		this.broadcastChanges();
	}

	// Something was taken from the grid: a preview becomes real (the input pays for it), an emptied grid shows the next one.
	private void taken(final Player player) {
		if (!(player.level() instanceof ServerLevel level)) {
			return;
		}
		if (this.isPreview()) {
			this.input.getItem(0).shrink(this.neededForPreview);
			this.preview.set(0);
			level.playSound(null, player.blockPosition(), SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, 0.8F, 0.6F);
			level.playSound(null, player.blockPosition(), SoundEvents.BRUSH_GENERIC, SoundSource.BLOCKS, 0.8F, 1.0F);
		}
		if (this.grid.isEmpty()) {
			this.refresh(level.getServer());
		}
	}

	@Override
	public boolean stillValid(final Player player) {
		return stillValid(this.access, player, ModBlocks.DECRAFTING_TABLE);
	}

	@Override
	public void removed(final Player player) {
		super.removed(player);
		this.access.execute((level, pos) -> {
			if (this.isPreview()) {
				this.grid.clearContent();
			}
			this.clearContainer(player, this.grid);
			this.clearContainer(player, this.input);
		});
	}

	@Override
	public ItemStack quickMoveStack(final Player player, final int slotIndex) {
		ItemStack copy = ItemStack.EMPTY;
		Slot slot = this.slots.get(slotIndex);
		if (slot != null && slot.hasItem()) {
			ItemStack stack = slot.getItem();
			copy = stack.copy();
			if (slotIndex >= GRID_START && slotIndex < INV_SLOT_START) {
				if (!this.moveItemStackTo(stack, INV_SLOT_START, USE_ROW_SLOT_END, true)) {
					return ItemStack.EMPTY;
				}
				slot.onQuickCraft(stack, copy);
			} else if (slotIndex == INPUT_SLOT) {
				if (!this.moveItemStackTo(stack, INV_SLOT_START, USE_ROW_SLOT_END, false)) {
					return ItemStack.EMPTY;
				}
			} else if (!this.moveItemStackTo(stack, INPUT_SLOT, INPUT_SLOT + 1, false)) {
				if (slotIndex < USE_ROW_SLOT_START) {
					if (!this.moveItemStackTo(stack, USE_ROW_SLOT_START, USE_ROW_SLOT_END, false)) {
						return ItemStack.EMPTY;
					}
				} else if (!this.moveItemStackTo(stack, INV_SLOT_START, USE_ROW_SLOT_START, false)) {
					return ItemStack.EMPTY;
				}
			}
			if (stack.isEmpty()) {
				slot.setByPlayer(ItemStack.EMPTY);
			} else {
				slot.setChanged();
			}
			if (stack.getCount() == copy.getCount()) {
				return ItemStack.EMPTY;
			}
			slot.onTake(player, stack);
		}
		return copy;
	}
}
