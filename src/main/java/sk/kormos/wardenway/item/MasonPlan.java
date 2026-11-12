package sk.kormos.wardenway.item;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;

/** What a Mason's Plan remembers: the chest and the two corners of the box to build. */
public record MasonPlan(Optional<BlockPos> chest, Optional<BlockPos> cornerA, Optional<BlockPos> cornerB) {
	public static final MasonPlan EMPTY = new MasonPlan(Optional.empty(), Optional.empty(), Optional.empty());
	public static final Codec<MasonPlan> CODEC = RecordCodecBuilder.create(i -> i.group(
			BlockPos.CODEC.optionalFieldOf("chest").forGetter(MasonPlan::chest),
			BlockPos.CODEC.optionalFieldOf("corner_a").forGetter(MasonPlan::cornerA),
			BlockPos.CODEC.optionalFieldOf("corner_b").forGetter(MasonPlan::cornerB))
			.apply(i, MasonPlan::new));

	public boolean isEmpty() {
		return this.chest.isEmpty() && (this.cornerA.isEmpty() || this.cornerB.isEmpty());
	}

	public MasonPlan withChest(final BlockPos pos) {
		return new MasonPlan(Optional.of(pos), this.cornerA, this.cornerB);
	}

	// First click = corner A, second = corner B, a third starts a new box.
	public MasonPlan withCorner(final BlockPos pos) {
		boolean first = this.cornerA.isEmpty() || this.cornerB.isPresent();
		return first ? new MasonPlan(this.chest, Optional.of(pos), Optional.empty())
				: new MasonPlan(this.chest, this.cornerA, Optional.of(pos));
	}

	public MasonPlan withoutCorners() {
		return new MasonPlan(this.chest, Optional.empty(), Optional.empty());
	}
}
