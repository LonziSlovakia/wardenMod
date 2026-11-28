package sk.kormos.wardenway.block;

import java.util.Comparator;
import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import sk.kormos.wardenway.ModSounds;

/**
 * Server-authoritative logic for the Siphoning Table (see SiphoningTableBlock's own comment for
 * why there's no BlockEntity). Interaction pattern is adapted from vanilla's StonecutterMenu - an
 * item goes in, a dynamically-computed list of "options" appears (there: recipes; here: the
 * enchantments currently on the item), the client picks one via clickMenuButton(), and the result
 * slot reacts. Slot layout (3 inputs + 1 output before player inventory) is adapted from
 * GrindstoneMenu. Both verified against decompiled sources, not guessed.
 *
 * Recipe: item (must have at least one enchant) + book + sponge -> the selected enchant moves off
 * the item and into an enchanted book (book slot is consumed to become it), sponge is consumed and
 * a wet_sponge is handed to the player directly (not placed back in the sponge slot - vanilla's
 * own furnace already has the wet_sponge -> sponge smelting recipe to dry it back out).
 */
public class SiphoningTableMenu extends AbstractContainerMenu {
	private static final int ITEM_SLOT = 0;
	private static final int BOOK_SLOT = 1;
	private static final int SPONGE_SLOT = 2;
	private static final int RESULT_SLOT = 3;
	private static final int INV_SLOT_START = 4;
	private static final int USE_ROW_SLOT_START = 31;
	private static final int USE_ROW_SLOT_END = 40;

	private final ContainerLevelAccess access;
	private final DataSlot selectedEnchantIndex = DataSlot.standalone();
	// Server game time (truncated to int - fine, the screen only ever compares it by subtraction
	// over a couple-second window, not by equality) at the moment an extraction last actually
	// completed. Lets the screen show a "this just happened" flash tied to the real completion
	// event instead of to "a valid preview currently exists", which used to make the border sit
	// there continuously the whole time book+sponge+selection were all valid - not what was wanted.
	private final DataSlot lastCompletedGameTime = DataSlot.standalone();
	private final Slot itemSlot;
	private final Slot bookSlot;
	private final Slot spongeSlot;

	private final Container inputContainer = new SimpleContainer(3) {
		@Override
		public void setChanged() {
			super.setChanged();
			SiphoningTableMenu.this.slotsChanged(this);
		}
	};
	private final Container resultContainer = new SimpleContainer(1);

	// Compared by actual enchant CONTENT, not by item type/identity - two different enchanted
	// books (or two different swords with different enchants) are still the same Item, so an
	// isSameItem()-style check would miss the change entirely and leave availableEnchants stale
	// (confirmed in-game: swapping one enchanted item for another left old, now-nonexistent
	// entries in the list, each showing "enchantment.level.0" since their live level lookup
	// correctly returned 0 for the new item while the stale list still offered them as options).
	private ItemEnchantments lastInputEnchantments = ItemEnchantments.EMPTY;
	private List<Holder<Enchantment>> availableEnchants = List.of();

	public SiphoningTableMenu(final int containerId, final Inventory inventory) {
		this(containerId, inventory, ContainerLevelAccess.NULL);
	}

	public SiphoningTableMenu(final int containerId, final Inventory inventory, final ContainerLevelAccess access) {
		super(ModMenuTypes.SIPHONING_TABLE, containerId);
		this.access = access;

		// Standard 176px-wide vanilla layout (user's own sketch): item/book/sponge stacked in the left
		// column, result beside the bottom (sponge) slot, decorative sponge block above the result.
		// Positions must match tools/texgen/gen_siphoning_gui.py, which paints the slot frames.
		this.itemSlot = this.addSlot(new Slot(this.inputContainer, ITEM_SLOT, 8, 17, Slot.Section.INPUT) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return EnchantmentHelper.hasAnyEnchantments(stack);
			}
		});
		this.bookSlot = this.addSlot(new Slot(this.inputContainer, BOOK_SLOT, 8, 35, Slot.Section.SECOND_INPUT) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return stack.is(Items.BOOK);
			}
		});
		this.spongeSlot = this.addSlot(new Slot(this.inputContainer, SPONGE_SLOT, 8, 53, Slot.Section.SECOND_INPUT) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return stack.is(Items.SPONGE);
			}
		});
		// Beside the bottom ingredient slot, with a small arrow painted between them.
		this.addSlot(new Slot(this.resultContainer, 0, 36, 53, Slot.Section.RESULT) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return false;
			}

			@Override
			public void onTake(final Player player, final ItemStack carried) {
				SiphoningTableMenu.this.onResultTaken(player);
				super.onTake(player, carried);
			}
		});

		// Vanilla's standard inventory position for a 176x166 container screen.
		this.addStandardInventorySlots(inventory, 8, 84);
		this.addDataSlot(this.selectedEnchantIndex);
		this.addDataSlot(this.lastCompletedGameTime);
	}

	public int getSelectedEnchantIndex() {
		return this.selectedEnchantIndex.get();
	}

	public List<Holder<Enchantment>> getAvailableEnchants() {
		return this.availableEnchants;
	}

	public ItemStack getItemInSlot() {
		return this.itemSlot.getItem();
	}

	// Server game time of the last completed extraction, or 0 if none yet this session - the
	// screen compares this against its own client-side game time to time a completion flash.
	public int getLastCompletedGameTime() {
		return this.lastCompletedGameTime.get();
	}

	@Override
	public void slotsChanged(final Container container) {
		super.slotsChanged(container);
		if (container != this.inputContainer) {
			return;
		}

		ItemEnchantments currentEnchantments = EnchantmentHelper.getEnchantmentsForCrafting(this.itemSlot.getItem());
		if (!currentEnchantments.equals(this.lastInputEnchantments)) {
			this.lastInputEnchantments = currentEnchantments;
			this.updateAvailableEnchants();
		}

		this.updateResultSlot();
	}

	@Override
	public boolean clickMenuButton(final Player player, final int buttonId) {
		if (!this.isValidIndex(buttonId)) {
			return false;
		}

		this.selectedEnchantIndex.set(buttonId);
		this.updateResultSlot();
		return true;
	}

	private boolean isValidIndex(final int index) {
		return index >= 0 && index < this.availableEnchants.size();
	}

	private void updateAvailableEnchants() {
		this.selectedEnchantIndex.set(-1);
		ItemStack item = this.itemSlot.getItem();
		if (item.isEmpty()) {
			this.availableEnchants = List.of();
			return;
		}

		// Sorted by registry path so the list doesn't visually reshuffle between menu opens - the
		// underlying ItemEnchantments map has no defined iteration order.
		this.availableEnchants = EnchantmentHelper.getEnchantmentsForCrafting(item).keySet().stream()
				.sorted(Comparator.comparing(holder -> holder.unwrapKey().map(key -> key.identifier().toString()).orElse("")))
				.toList();
	}

	private void updateResultSlot() {
		ItemStack result = ItemStack.EMPTY;
		int index = this.selectedEnchantIndex.get();
		if (this.isValidIndex(index) && !this.bookSlot.getItem().isEmpty() && !this.spongeSlot.getItem().isEmpty()) {
			Holder<Enchantment> enchant = this.availableEnchants.get(index);
			int level = EnchantmentHelper.getEnchantmentsForCrafting(this.itemSlot.getItem()).getLevel(enchant);
			if (level > 0) {
				ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
				ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
				mutable.set(enchant, level);
				book.set(DataComponents.STORED_ENCHANTMENTS, mutable.toImmutable());
				result = book;
			}
		}

		this.resultContainer.setItem(0, result);
		this.broadcastChanges();
	}

	private void onResultTaken(Player player) {
		int index = this.selectedEnchantIndex.get();
		if (!this.isValidIndex(index)) {
			return;
		}

		Holder<Enchantment> enchant = this.availableEnchants.get(index);
		EnchantmentHelper.updateEnchantments(this.itemSlot.getItem(), mutable -> mutable.set(enchant, 0));
		this.bookSlot.remove(1);
		ItemStack spongeUsed = this.spongeSlot.remove(1);

		if (!spongeUsed.isEmpty()) {
			ItemStack wetSponge = new ItemStack(Items.WET_SPONGE);
			if (!player.getInventory().add(wetSponge)) {
				dropInFront(player, wetSponge);
			}
		}

		this.access.execute((level, pos) -> {
			// Our own siphon sound (ModSounds), layered with a deep sculk bloom and a ringing amethyst.
			level.playSound(null, pos, ModSounds.SIPHONING_TABLE_SIPHON, SoundSource.BLOCKS, 1.0F, 1.0F);
			level.playSound(null, pos, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.BLOCKS, 1.2F, 0.6F);
			level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.8F, 0.5F);
			this.lastCompletedGameTime.set((int) level.getGameTime());
		});

		this.updateAvailableEnchants();
		this.lastInputEnchantments = EnchantmentHelper.getEnchantmentsForCrafting(this.itemSlot.getItem());
		this.updateResultSlot();
	}

	@Override
	public boolean stillValid(final Player player) {
		return stillValid(this.access, player, ModBlocks.SIPHONING_TABLE);
	}

	@Override
	public void removed(final Player player) {
		super.removed(player);
		this.access.execute((level, pos) -> this.clearContainer(player, this.inputContainer));
	}

	@Override
	public ItemStack quickMoveStack(final Player player, final int slotIndex) {
		ItemStack copy = ItemStack.EMPTY;
		Slot slot = this.slots.get(slotIndex);
		if (slot != null && slot.hasItem()) {
			ItemStack stack = slot.getItem();
			copy = stack.copy();
			if (slotIndex == RESULT_SLOT) {
				if (!this.moveItemStackTo(stack, INV_SLOT_START, USE_ROW_SLOT_END, true)) {
					return ItemStack.EMPTY;
				}

				slot.onQuickCraft(stack, copy);
			} else if (slotIndex == ITEM_SLOT || slotIndex == BOOK_SLOT || slotIndex == SPONGE_SLOT) {
				if (!this.moveItemStackTo(stack, INV_SLOT_START, USE_ROW_SLOT_END, false)) {
					return ItemStack.EMPTY;
				}
			} else if (this.itemSlot.getItem().isEmpty() && this.itemSlot.mayPlace(stack)) {
				if (!this.moveItemStackTo(stack, ITEM_SLOT, ITEM_SLOT + 1, false)) {
					return ItemStack.EMPTY;
				}
			} else if (this.bookSlot.getItem().isEmpty() && this.bookSlot.mayPlace(stack)) {
				if (!this.moveItemStackTo(stack, BOOK_SLOT, BOOK_SLOT + 1, false)) {
					return ItemStack.EMPTY;
				}
			} else if (this.spongeSlot.getItem().isEmpty() && this.spongeSlot.mayPlace(stack)) {
				if (!this.moveItemStackTo(stack, SPONGE_SLOT, SPONGE_SLOT + 1, false)) {
					return ItemStack.EMPTY;
				}
			} else if (slotIndex >= INV_SLOT_START && slotIndex < USE_ROW_SLOT_START) {
				if (!this.moveItemStackTo(stack, USE_ROW_SLOT_START, USE_ROW_SLOT_END, false)) {
					return ItemStack.EMPTY;
				}
			} else if (slotIndex >= USE_ROW_SLOT_START && slotIndex < USE_ROW_SLOT_END) {
				if (!this.moveItemStackTo(stack, INV_SLOT_START, USE_ROW_SLOT_START, false)) {
					return ItemStack.EMPTY;
				}
			} else {
				return ItemStack.EMPTY;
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

	// In front of the player, like a dropped item (26.4's Player.drop also swings the arm).
	private static void dropInFront(final net.minecraft.world.entity.player.Player player, final net.minecraft.world.item.ItemStack stack) {
		net.minecraft.world.entity.item.ItemEntity entity = player.createItemStackToDrop(stack, false, false);
		if (entity != null) {
			player.level().addFreshEntity(entity);
		}
	}
}
