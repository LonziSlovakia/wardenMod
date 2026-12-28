package sk.kormos.wardenway.mixin;

import java.util.HashMap;
import java.util.Map;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.item.Item;

import sk.kormos.wardenway.golem.GolemSorting;

// 12-28 Lonzi: what a Copper Golem remembers while sorting (GolemSorting) - in memory only, a reload just starts over.
@Mixin(CopperGolem.class)
public abstract class CopperGolemMixin implements GolemSorting.Golem {
	@Unique
	private int wardenheart$phase;
	@Unique
	private final Map<Item, Integer> wardenheart$tries = new HashMap<>();
	@Unique
	private @Nullable Item wardenheart$lastReturned;

	@Override
	public int wardenheart$phase() {
		return this.wardenheart$phase;
	}

	@Override
	public void wardenheart$setPhase(final int phase) {
		this.wardenheart$phase = phase;
	}

	@Override
	public Map<Item, Integer> wardenheart$tries() {
		return this.wardenheart$tries;
	}

	@Override
	public @Nullable Item wardenheart$lastReturned() {
		return this.wardenheart$lastReturned;
	}

	@Override
	public void wardenheart$setLastReturned(final @Nullable Item item) {
		this.wardenheart$lastReturned = item;
	}
}
