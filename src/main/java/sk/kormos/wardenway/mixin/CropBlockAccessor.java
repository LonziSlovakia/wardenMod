package sk.kormos.wardenway.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

/**
 * Exposes CropBlock#getBaseSeedId() (protected - it's how wheat/carrots/potatoes/beetroot each
 * report their own replant item, e.g. CarrotBlock overrides it to Items.CARROT) so HoeHarvest can
 * ask a harvested crop what to consume from the player's inventory to replant it, instead of
 * hardcoding a Block-to-Item table that would silently go stale against any future crop.
 *
 * An @Invoker accessor mixin, not reflection: cleaner and this project already leans on Mixin
 * throughout. Verified against decompiled CropBlock.java - see HoeHarvest's own comment.
 */
@Mixin(CropBlock.class)
public interface CropBlockAccessor {
	@Invoker("getBaseSeedId")
	ItemLike wardenheart$getBaseSeedId();
}
