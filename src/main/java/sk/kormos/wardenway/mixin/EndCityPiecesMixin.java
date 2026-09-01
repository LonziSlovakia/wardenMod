package sk.kormos.wardenway.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.structure.structures.EndCityPieces;

import sk.kormos.wardenway.item.ModItems;

/**
 * Swaps Elytra for Void Shard as the End City "ship" reward (roadmap step 10 - Elytra moved to
 * Trial Chambers, so End City needed its own standalone reward instead).
 *
 * Turned out NOT to be loot-table-driven at all, and also NOT baked into the ship.nbt structure
 * template (confirmed both empirically: end_city_treasure.json has no elytra entry, and dumping
 * ship.nbt's own "entities" list with a throwaway tool built from this project's own vanilla NBT
 * classes showed it empty - zero entities baked into the template). The item frame is placed
 * entirely in Java instead: EndCityPieces.EndCityPiece#handleDataMarker(), triggered by a
 * "Elytra"-prefixed structure marker block in the template, hardcodes `new ItemStack(Items.ELYTRA)`
 * (verified against decompiled source, not guessed). Retargeting the ELYTRA field read at that
 * exact point - rather than the ItemStack constructor call itself - keeps this to the one line
 * that actually matters, nothing else about the item frame's placement/rotation changes.
 */
@Mixin(EndCityPieces.EndCityPiece.class)
public class EndCityPiecesMixin {
	@ModifyExpressionValue(method = "handleDataMarker", at = @At(value = "FIELD", target = "Lnet/minecraft/world/item/Items;ELYTRA:Lnet/minecraft/world/item/Item;"))
	private Item wardenheart$replaceEndCityElytraReward(Item original) {
		return ModItems.VOID_SHARD;
	}
}
