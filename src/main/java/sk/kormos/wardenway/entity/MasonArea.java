package sk.kormos.wardenway.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

/** A box marked with a Mason's Plan: where the Mason breeds, farms or cuts trees instead of "around the chest". */
public record MasonArea(BlockPos min, BlockPos max) {
	public static final int MAX_SIDE = 48;
	public static final Codec<MasonArea> CODEC = RecordCodecBuilder.create(i -> i.group(
			BlockPos.CODEC.fieldOf("min").forGetter(MasonArea::min),
			BlockPos.CODEC.fieldOf("max").forGetter(MasonArea::max))
			.apply(i, MasonArea::new));

	public static MasonArea of(final BlockPos a, final BlockPos b) {
		return new MasonArea(BlockPos.min(a, b), BlockPos.max(a, b));
	}

	public static MasonArea around(final BlockPos center, final int radius) {
		return new MasonArea(center.offset(-radius, 0, -radius), center.offset(radius, 0, radius));
	}

	public boolean isTooBig() {
		return this.max.getX() - this.min.getX() >= MAX_SIDE || this.max.getY() - this.min.getY() >= MAX_SIDE
				|| this.max.getZ() - this.min.getZ() >= MAX_SIDE;
	}

	// The two corners with extra room below and above (the Plan is usually clicked on flat ground).
	public BlockPos from(final int down) {
		return this.min.below(down);
	}

	public BlockPos to(final int up) {
		return this.max.above(up);
	}

	public AABB box(final int down, final int up) {
		return AABB.encapsulatingFullBlocks(from(down), to(up));
	}
}
