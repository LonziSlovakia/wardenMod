package sk.kormos.wardenway.mixin;

import org.jspecify.annotations.Nullable;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.SculkShriekerBlockEntity;

import sk.kormos.wardenway.block.PocketDimensionBoss;

/**
 * The single funnel point for the pocket dimension boss's arena shriekers (roadmap step 10
 * follow-up): tryShriek() is the exact method BOTH natural vibration listening (relayed through the
 * real Sculk Sensor now placed next to each shrieker, see PocketDimensionBoss#placeShriekers) AND
 * this project's own direct calls (nudgeNearbyShrieker) go through - verified against decompiled
 * source (SculkShriekerBlockEntity.VibrationUser#onReceiveVibration calls tryShriek() directly).
 * Hooking it here once, instead of only reacting to this project's own call sites, is what makes the
 * arena shriekers react "classically" to anything nearby (footsteps, breaking/placing any block
 * within the paired sensor's listening range) rather than only the narrow phase-block case - the
 * user's own explicit follow-up request.
 *
 * Injects at HEAD unconditionally (not only when it actually shrieks) - PocketDimensionBoss.
 * onArenaShriekerTriggered() itself is idempotent per shrieker per fight (triggeredShriekers guard),
 * so firing this once too often is harmless, and checking "is this even one of our 4 known arena
 * positions" there is cheap enough not to need gating here.
 */
@Mixin(SculkShriekerBlockEntity.class)
public class SculkShriekerBlockEntityMixin {
	@Inject(method = "tryShriek", at = @At("HEAD"))
	private void wardenheart$onTryShriek(final ServerLevel level, final @Nullable ServerPlayer player, final CallbackInfo ci) {
		if (player == null) {
			return;
		}

		SculkShriekerBlockEntity self = (SculkShriekerBlockEntity) (Object) this;
		BlockPos pos = self.getBlockPos();
		PocketDimensionBoss.onArenaShriekerTriggered(level, pos, player);
	}
}
