package sk.kormos.wardenway.block;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import org.jspecify.annotations.Nullable;

/**
 * 12-21 Lonzi: the Autodecrafter (vanilla Crafter's recipe with a Decrafting Table in the middle). One row of 9 slots:
 * the first is the input, the other 8 hold what came out. Every 8 ticks it decrafts one recipe's worth of the input if all
 * of it fits into the 8 slots. A redstone signal stops it (like a hopper). Hoppers put into the input from the top and the
 * sides, and take the results out from the bottom.
 */
public class AutodecrafterBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	public static final int SIZE = 9;
	private static final int INTERVAL = 8;
	private static final int[] INPUT = { 0 };
	private static final int[] OUTPUTS = { 1, 2, 3, 4, 5, 6, 7, 8 };
	private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
	private int cooldown;

	public AutodecrafterBlockEntity(final BlockPos pos, final BlockState state) {
		super(ModBlocks.AUTODECRAFTER_ENTITY, pos, state);
	}

	public static void serverTick(final Level level, final BlockPos pos, final BlockState state, final AutodecrafterBlockEntity self) {
		if (--self.cooldown > 0 || !(level instanceof ServerLevel server)) {
			return;
		}
		self.cooldown = INTERVAL;
		if (level.hasNeighborSignal(pos)) {
			return;
		}
		ItemStack input = self.items.get(0);
		Decrafting.Result result = Decrafting.of(server.getServer(), input);
		if (!Decrafting.givesSomething(result)) {
			return;
		}
		List<ItemStack> out = new ArrayList<>();
		for (ItemStack cell : result.grid()) {
			if (!cell.isEmpty()) {
				out.add(cell.copy());
			}
		}
		if (!self.fits(out)) {
			return;
		}
		for (ItemStack stack : out) {
			self.insert(stack);
		}
		input.shrink(result.needed());
		self.setChanged();
		level.playSound(null, pos, SoundEvents.CRAFTER_CRAFT, SoundSource.BLOCKS, 0.6F, 0.7F);
	}

	// Would all of these fit into the output slots (tried on a copy)?
	private boolean fits(final List<ItemStack> stacks) {
		NonNullList<ItemStack> saved = this.items;
		NonNullList<ItemStack> copy = NonNullList.withSize(SIZE, ItemStack.EMPTY);
		for (int i = 0; i < SIZE; i++) {
			copy.set(i, saved.get(i).copy());
		}
		this.items = copy;
		boolean ok = true;
		for (ItemStack stack : stacks) {
			ok &= this.insert(stack.copy()).isEmpty();
		}
		this.items = saved;
		return ok;
	}

	// Into the output slots: first onto the same items, then into empty slots. Returns what didn't fit.
	private ItemStack insert(final ItemStack stack) {
		for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
			for (int slot : OUTPUTS) {
				ItemStack there = this.items.get(slot);
				if (pass == 0 && !there.isEmpty() && ItemStack.isSameItemSameComponents(there, stack)) {
					int move = Math.min(stack.getCount(), there.getMaxStackSize() - there.getCount());
					there.grow(move);
					stack.shrink(move);
				} else if (pass == 1 && there.isEmpty()) {
					this.items.set(slot, stack.copy());
					stack.setCount(0);
				}
				if (stack.isEmpty()) {
					break;
				}
			}
		}
		return stack;
	}

	@Override
	public int[] getSlotsForFace(final Direction side) {
		return side == Direction.DOWN ? OUTPUTS : INPUT;
	}

	@Override
	public boolean canPlaceItemThroughFace(final int slot, final ItemStack stack, final @Nullable Direction side) {
		return slot == 0;
	}

	@Override
	public boolean canTakeItemThroughFace(final int slot, final ItemStack stack, final Direction side) {
		return slot != 0 && side == Direction.DOWN;
	}

	@Override
	public int getContainerSize() {
		return SIZE;
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return this.items;
	}

	@Override
	protected void setItems(final NonNullList<ItemStack> items) {
		this.items = items;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("container.wardenheart.autodecrafter");
	}

	@Override
	protected AbstractContainerMenu createMenu(final int containerId, final Inventory inventory) {
		return new ChestMenu(MenuType.GENERIC_9x1, containerId, inventory, this, 1);
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, this.items);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.items);
	}
}
