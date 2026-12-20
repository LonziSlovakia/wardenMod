package sk.kormos.wardenway.mixin;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sk.kormos.wardenway.item.ModItems;

/**
 * v1.5 Lonzi: the Tide Bracelet (item id tide_ring) is made on the anvil - a Dried Kelp Block and a Pearl, either way round, 3 levels.
 * Vanilla's anvil empties the whole left slot when you take the result; here only one of that stack is used.
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilTideRingMixin extends ItemCombinerMenu {
	@Unique
	private static final int RING_LEVEL_COST = 3;

	@Shadow
	@Final
	private DataSlot cost;

	@Shadow
	private int repairItemCountCost;

	@Unique
	private ItemStack wardenheart$kelpLeft = ItemStack.EMPTY;

	private AnvilTideRingMixin(final @Nullable MenuType<?> type, final int id, final Inventory inventory, final ContainerLevelAccess access,
			final ItemCombinerMenuSlotDefinition slots) {
		super(type, id, inventory, access, slots);
	}

	@Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
	private void wardenheart$tideRing(final CallbackInfo ci) {
		ItemStack left = this.inputSlots.getItem(0);
		ItemStack right = this.inputSlots.getItem(1);
		if (left.is(Items.DRIED_KELP_BLOCK) && right.is(ModItems.PEARL_CHUNK) || left.is(ModItems.PEARL_CHUNK) && right.is(Items.DRIED_KELP_BLOCK)) {
			this.resultSlots.setItem(0, new ItemStack(ModItems.TIDE_RING));
			this.cost.set(RING_LEVEL_COST);
			this.repairItemCountCost = 1;
			this.broadcastChanges();
			ci.cancel();
		}
	}

	// v1.5.2 Lonzi: shift-click on the bracelet makes as many as the stacks (and your levels, and room in the inventory) allow -
	// vanilla's anvil makes only one per click. Each bracelet goes into a slot of its own (they don't stack).
	@Override
	public ItemStack quickMoveStack(final Player player, final int slotIndex) {
		int result = this.getResultSlot();
		if (slotIndex != result || !this.slots.get(result).getItem().is(ModItems.TIDE_RING)) {
			return super.quickMoveStack(player, slotIndex);
		}
		ItemStack first = ItemStack.EMPTY;
		for (int made = 0; made < 64; made++) {
			net.minecraft.world.inventory.Slot slot = this.slots.get(result);
			if (!slot.hasItem() || !slot.getItem().is(ModItems.TIDE_RING) || !slot.mayPickup(player)) {
				break;
			}
			ItemStack bracelet = slot.getItem().copy();
			if (!this.moveItemStackTo(bracelet, result + 1, this.slots.size(), true)) {
				break;
			}
			slot.set(ItemStack.EMPTY);
			slot.onTake(player, bracelet.isEmpty() ? new ItemStack(ModItems.TIDE_RING) : bracelet);
			if (first.isEmpty()) {
				first = new ItemStack(ModItems.TIDE_RING);
			}
			this.createResult();
		}
		return ItemStack.EMPTY;
	}

	@Shadow
	public abstract void createResult();

	@Inject(method = "onTake", at = @At("HEAD"))
	private void wardenheart$rememberKelp(final Player player, final ItemStack carried, final CallbackInfo ci) {
		ItemStack left = this.inputSlots.getItem(0);
		boolean ours = carried.is(ModItems.TIDE_RING) && (left.is(Items.DRIED_KELP_BLOCK) || left.is(ModItems.PEARL_CHUNK));
		this.wardenheart$kelpLeft = ours ? left.copyWithCount(left.getCount() - 1) : ItemStack.EMPTY;
	}

	@Inject(method = "onTake", at = @At("TAIL"))
	private void wardenheart$giveKelpBack(final Player player, final ItemStack carried, final CallbackInfo ci) {
		if (!this.wardenheart$kelpLeft.isEmpty()) {
			this.inputSlots.setItem(0, this.wardenheart$kelpLeft);
			this.wardenheart$kelpLeft = ItemStack.EMPTY;
		}
	}
}
