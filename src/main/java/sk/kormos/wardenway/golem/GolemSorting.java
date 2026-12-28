package sk.kormos.wardenway.golem;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import sk.kormos.wardenway.block.BrickChestBlockEntity;
import sk.kormos.wardenway.block.ModBlocks;
import sk.kormos.wardenway.mixin.CompoundContainerAccessor;

/**
 * 12-28 Lonzi: how a Copper Golem sorts (TransportItemsMixin calls in here; the state lives on the golem, CopperGolemMixin).
 *   - storing: first onto the chest's unfull stacks of that item, then into the first empty slot after its last stack (a row
 *     of iron stays a row of iron), else the first empty slot - vanilla dropped it into the first empty slot it met;
 *   - order (12-28 Lonzi, variant 1): chests that already hold the item (a Brick Chest too) -> a Brick Chest in reach with room
 *     (the clutter chest) -> an empty chest (vanilla took an empty chest at once, so with a Brick Chest near nothing reached it);
 *   - nowhere at all: it carries it back to a copper chest, into the last empty slot, and takes something else - never
 *     the item it just returned while there is another, items held fewest times first (all tried once -> those again), with
 *     vanilla's 7 s rest once every item there has been tried.
 */
public final class GolemSorting {
	private static final int TAKE = 16;          // as vanilla
	private static final int REST_TICKS = 140;   // vanilla's cooldown after finding no target

	public static final int SORTING = 0;   // to chests and Brick Chests that hold the item
	public static final int CLUTTER = 1;   // none: to a Brick Chest with room
	public static final int FRESH = 2;     // none: to an empty chest (vanilla's rule)
	public static final int RETURNING = 3; // none either: back to a copper chest

	// The state each golem carries (CopperGolemMixin).
	public interface Golem {
		int wardenheart$phase();

		void wardenheart$setPhase(int phase);

		default boolean wardenheart$isReturning() {
			return wardenheart$phase() == RETURNING;
		}

		Map<Item, Integer> wardenheart$tries();

		@Nullable Item wardenheart$lastReturned();

		void wardenheart$setLastReturned(@Nullable Item item);
	}

	private GolemSorting() {
	}

	// Puts the held stack away; returns what is left in its hand.
	public static ItemStack store(final PathfinderMob mob, final Golem golem, final Container container) {
		ItemStack held = mob.getMainHandItem();
		if (golem.wardenheart$isReturning()) {
			return putBack(mob, golem, container, held);
		}
		int last = -1;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack stack = container.getItem(slot);
			if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, held)) {
				last = slot;
				int room = Math.min(stack.getMaxStackSize(), container.getMaxStackSize(stack)) - stack.getCount();
				if (room > 0) {
					int moved = Math.min(room, held.getCount());
					stack.grow(moved);
					held.shrink(moved);
					container.setItem(slot, stack);
				}
				if (held.isEmpty()) {
					golem.wardenheart$tries().remove(stack.getItem());
					golem.wardenheart$setPhase(SORTING);
					return ItemStack.EMPTY;
				}
			}
		}
		int empty = firstEmpty(container, last + 1);
		if (empty < 0) {
			empty = firstEmpty(container, 0);
		}
		if (empty < 0) {
			return held;   // full: it tries the next chest, then carries it back
		}
		golem.wardenheart$tries().remove(held.getItem());
		golem.wardenheart$setPhase(SORTING);
		container.setItem(empty, held);
		return ItemStack.EMPTY;
	}

	// Back into the copper chest, the last empty slot.
	private static ItemStack putBack(final PathfinderMob mob, final Golem golem, final Container container, final ItemStack held) {
		for (int slot = container.getContainerSize() - 1; slot >= 0; slot--) {
			if (container.getItem(slot).isEmpty()) {
				container.setItem(slot, held);
				golem.wardenheart$setPhase(SORTING);
				golem.wardenheart$setLastReturned(held.getItem());
				if (allTried(golem, container)) {
					mob.getBrain().setMemory(MemoryModuleType.TRANSPORT_ITEMS_COOLDOWN_TICKS, REST_TICKS);
				}
				return ItemStack.EMPTY;
			}
		}
		return held;
	}

	// No chest took what it holds: the next place in the order (SORTING -> CLUTTER -> FRESH -> RETURNING).
	public static void nextPhase(final PathfinderMob mob, final Golem golem) {
		int next = Math.min(golem.wardenheart$phase() + 1, RETURNING);
		golem.wardenheart$setPhase(next);
		if (next == RETURNING) {
			golem.wardenheart$tries().merge(mob.getMainHandItem().getItem(), 1, Integer::sum);
		}
		mob.getBrain().eraseMemory(MemoryModuleType.VISITED_BLOCK_POSITIONS);
		mob.getBrain().eraseMemory(MemoryModuleType.UNREACHABLE_TRANSPORT_BLOCK_POSITIONS);
	}

	// Where it walks with an item in hand (null = vanilla's chests).
	public static @Nullable Boolean wants(final Golem golem, final BlockState state, final boolean vanillaDestination, final boolean source) {
		return switch (golem.wardenheart$phase()) {
			case RETURNING -> source;
			case CLUTTER -> state.is(ModBlocks.BRICK_CHEST);
			case FRESH -> vanillaDestination;
			default -> vanillaDestination || state.is(ModBlocks.BRICK_CHEST);
		};
	}

	// Whether this chest takes what it holds.
	public static @Nullable Boolean takes(final Golem golem, final Container container, final ItemStack held) {
		return switch (golem.wardenheart$phase()) {
			case RETURNING -> hasEmptySlot(container);
			case CLUTTER -> hasRoomFor(container, held);
			case FRESH -> container.isEmpty();
			default -> holds(container, held);
		};
	}

	// A Brick Chest - single, or either half of a double one.
	public static boolean isBrick(final Container container) {
		if (container instanceof CompoundContainer both) {
			CompoundContainerAccessor halves = (CompoundContainerAccessor) both;
			return halves.wardenheart$first() instanceof BrickChestBlockEntity || halves.wardenheart$second() instanceof BrickChestBlockEntity;
		}
		return container instanceof BrickChestBlockEntity;
	}

	private static boolean holds(final Container container, final ItemStack held) {
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			if (ItemStack.isSameItem(container.getItem(slot), held)) {
				return true;
			}
		}
		return false;
	}

	private static boolean hasRoomFor(final Container container, final ItemStack held) {
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack stack = container.getItem(slot);
			if (stack.isEmpty() || ItemStack.isSameItemSameComponents(stack, held) && stack.getCount() < stack.getMaxStackSize()) {
				return true;
			}
		}
		return false;
	}

	// What it takes from a copper chest: the item it held fewest times, not the one it just put back (unless it is all there is),
	// the earliest slot of it; up to 16.
	public static ItemStack take(final Golem golem, final Container container) {
		List<Integer> slots = new ArrayList<>();
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			if (!container.getItem(slot).isEmpty()) {
				slots.add(slot);
			}
		}
		if (slots.isEmpty()) {
			return ItemStack.EMPTY;
		}
		Item skip = golem.wardenheart$lastReturned();
		boolean other = slots.stream().anyMatch(slot -> !container.getItem(slot).is(skip));
		int best = -1;
		int bestTries = Integer.MAX_VALUE;
		for (int slot : slots) {
			Item item = container.getItem(slot).getItem();
			int tries = golem.wardenheart$tries().getOrDefault(item, 0);
			if ((other && item == skip) || tries >= bestTries) {
				continue;
			}
			best = slot;
			bestTries = tries;
		}
		golem.wardenheart$setLastReturned(null);
		ItemStack stack = container.getItem(best);
		return container.removeItem(best, Math.min(stack.getCount(), TAKE));
	}

	public static boolean hasEmptySlot(final Container container) {
		return firstEmpty(container, 0) >= 0;
	}

	private static boolean allTried(final Golem golem, final Container container) {
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack stack = container.getItem(slot);
			if (!stack.isEmpty() && golem.wardenheart$tries().getOrDefault(stack.getItem(), 0) == 0) {
				return false;
			}
		}
		return true;
	}

	private static int firstEmpty(final Container container, final int from) {
		for (int slot = Math.max(0, from); slot < container.getContainerSize(); slot++) {
			if (container.getItem(slot).isEmpty()) {
				return slot;
			}
		}
		return -1;
	}
}
