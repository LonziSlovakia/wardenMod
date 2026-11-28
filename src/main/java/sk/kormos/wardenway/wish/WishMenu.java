package sk.kormos.wardenway.wish;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import sk.kormos.wardenway.block.ModMenuTypes;

/**
 * The Wishing Witch's window, built like a villager trade: she shows the one thing she asks of this player
 * (REQUEST_SLOT, look only), the player puts it into OFFER_SLOT and types the name of anything they wish
 * for; the wished item then appears in RESULT_SLOT. Taking it out seals the deal - one wish per player,
 * ever (WishWitch keeps that on the player).
 */
public class WishMenu extends AbstractContainerMenu {
	public static final int OFFER_SLOT = 0;
	public static final int REQUEST_SLOT = 1;
	public static final int RESULT_SLOT = 2;
	public static final int OFFER_X = 35;
	public static final int REQUEST_X = 98;
	public static final int RESULT_X = 125;
	public static final int REQUEST_Y = 16;
	public static final int TRADE_Y = 62;
	public static final int INVENTORY_Y = 102; // the window is 18 px taller than a chest so nothing overlaps
	private static final int INVENTORY_START = 3;
	private static final int INVENTORY_END = 39;
	private static final double MAX_DISTANCE = 8.0;

	private final Container offer = new SimpleContainer(1) {
		@Override
		public void setChanged() {
			super.setChanged();
			WishMenu.this.updateResult();
		}
	};
	private final Container request = new SimpleContainer(1);
	private final Container result = new SimpleContainer(1);
	private final DataSlot wishUsed = DataSlot.standalone();
	private final Player player;
	private final @Nullable WishWitch witch;
	private String wishText = "";

	// Client side.
	public WishMenu(final int containerId, final Inventory inventory) {
		this(containerId, inventory, null);
	}

	public WishMenu(final int containerId, final Inventory inventory, final @Nullable WishWitch witch) {
		super(ModMenuTypes.WISH, containerId);
		this.player = inventory.player;
		this.witch = witch;
		this.addSlot(new Slot(this.offer, 0, OFFER_X, TRADE_Y, Slot.Section.INPUT));
		this.addSlot(new LockedSlot(this.request, REQUEST_X, REQUEST_Y));
		this.addSlot(new Slot(this.result, 0, RESULT_X, TRADE_Y, Slot.Section.RESULT) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return false;
			}

			@Override
			public void onTake(final Player taker, final ItemStack carried) {
				WishMenu.this.completeWish();
				super.onTake(taker, carried);
			}
		});
		this.addStandardInventorySlots(inventory, 8, INVENTORY_Y);
		this.addDataSlot(this.wishUsed);

		if (this.player instanceof ServerPlayer serverPlayer) {
			this.wishUsed.set(WishWitch.hasWished(serverPlayer) || witch != null && witch.isSpent() ? 1 : 0);
			if (witch != null) {
				this.request.setItem(0, new ItemStack(witch.getRequest()));
			}
		}
	}

	public boolean isWishUsed() {
		return this.wishUsed.get() == 1;
	}

	public void setWishText(final String text) {
		this.wishText = text;
		updateResult();
	}

	// The wished item shows up only when the right payment is in and the name means something she can give.
	private void updateResult() {
		if (!(this.player instanceof ServerPlayer serverPlayer)) {
			return;
		}

		boolean paid = !this.request.getItem(0).isEmpty() && this.offer.getItem(0).is(this.request.getItem(0).getItem());
		Item wish = isWishUsed() || !paid ? null : WishPool.resolve(this.wishText, serverPlayer.level().enabledFeatures()).orElse(null);
		this.result.setItem(0, wish == null ? ItemStack.EMPTY : new ItemStack(wish));
		this.broadcastChanges();
	}

	private void completeWish() {
		if (!(this.player instanceof ServerPlayer serverPlayer)) {
			return;
		}

		this.offer.removeItem(0, 1);
		this.wishUsed.set(1);
		WishWitch.markWished(serverPlayer);
		ServerLevel level = serverPlayer.level();
		level.playSound(null, serverPlayer.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.NEUTRAL, 1.0F, 1.2F);
		level.playSound(null, serverPlayer.blockPosition(), SoundEvents.WITCH_CELEBRATE, SoundSource.NEUTRAL, 1.0F, 1.3F);
		if (this.witch != null) {
			level.sendParticles(ParticleTypes.ENCHANT, this.witch.getX(), this.witch.getY() + 1.6, this.witch.getZ(), 60, 0.4, 0.6, 0.4, 0.6);
			level.sendParticles(ParticleTypes.WITCH, this.witch.getX(), this.witch.getY() + 1.2, this.witch.getZ(), 25, 0.3, 0.5, 0.3, 0.02);
			this.witch.markSpent(level);
		}
		updateResult();
	}

	@Override
	public ItemStack quickMoveStack(final Player mover, final int slotIndex) {
		Slot slot = this.slots.get(slotIndex);
		if (!slot.hasItem() || slotIndex == REQUEST_SLOT) {
			return ItemStack.EMPTY;
		}

		ItemStack moving = slot.getItem();
		ItemStack original = moving.copy();
		boolean moved = slotIndex < INVENTORY_START
				? this.moveItemStackTo(moving, INVENTORY_START, INVENTORY_END, true)
				: this.moveItemStackTo(moving, OFFER_SLOT, OFFER_SLOT + 1, false);
		if (!moved) {
			return ItemStack.EMPTY;
		}

		if (moving.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		slot.onTake(mover, original);
		return original;
	}

	@Override
	public void removed(final Player leaver) {
		super.removed(leaver);
		this.clearContainer(leaver, this.offer);
	}

	@Override
	public boolean stillValid(final Player user) {
		return this.witch == null || (this.witch.isAlive() && this.witch.distanceTo(user) <= MAX_DISTANCE);
	}

	// Shows an item, nothing can be put in or taken out.
	private static final class LockedSlot extends Slot {
		private LockedSlot(final Container container, final int x, final int y) {
			super(container, 0, x, y, Slot.Section.CONTAINER);
		}

		@Override
		public boolean mayPlace(final ItemStack stack) {
			return false;
		}

		@Override
		public boolean mayPickup(final Player player) {
			return false;
		}
	}

	// For tests: the id of what she asks from this menu's player.
	public Identifier requestId() {
		return BuiltInRegistries.ITEM.getKey(this.request.getItem(0).getItem());
	}
}
