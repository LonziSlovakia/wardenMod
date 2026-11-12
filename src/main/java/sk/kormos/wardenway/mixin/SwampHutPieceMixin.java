package sk.kormos.wardenway.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.structures.SwampHutPiece;

import sk.kormos.wardenway.wish.WishWitch;

// A swamp hut's witch is sometimes a Wishing Witch instead, see WishWitch.tryReplace.
@Mixin(SwampHutPiece.class)
public class SwampHutPieceMixin {
	@WrapOperation(method = "postProcess", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/WorldGenLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"))
	private void wardenheart$wishingWitch(final WorldGenLevel level, final Entity witch, final Operation<Void> original) {
		if (!WishWitch.tryReplace(level, witch, level.getRandom())) {
			original.call(level, witch);
		}
	}
}
