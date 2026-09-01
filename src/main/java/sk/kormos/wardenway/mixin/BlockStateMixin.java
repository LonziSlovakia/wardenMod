package sk.kormos.wardenway.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

import sk.kormos.wardenway.item.ToolModes;

/**
 * Makes an area-mining pattern (warden pickaxe 3x3/vein, axe tree capitator, shovel area_soft)
 * take as long to break as its single slowest/hardest member, instead of instant-breaking the
 * moment the targeted block's own break time is up. Without this, mining a 3x3 wall with 2
 * gravel/5 stone/2 obsidian in it would pop instantly the moment the targeted block (say, a
 * gravel) finished, ignoring that obsidian is in the pattern too.
 *
 * getDestroyProgress(Player, BlockGetter, BlockPos) is the single choke point every vanilla
 * break-speed check goes through - instant-mine, progressive mining tick-by-tick, and the
 * "commit early" check on release are all in ServerPlayerGameMode and all call this same method
 * (verified against its decompiled source) - so hooking it once here covers all three instead of
 * needing three separate Mixins.
 *
 * Declared on BlockBehaviour.BlockStateBase, not BlockState: BlockState only extends it (a thin
 * generated subclass), and the method itself is declared on BlockStateBase - verified against
 * decompiled BlockBehaviour.java, not guessed (this project already got bitten once by targeting
 * an inherited-but-not-overridden method on the wrong class - see EntityMixin's own comment).
 *
 * Deliberately does NOT restrict this to ServerPlayer: the client predicts mining-crack progress
 * independently of the server (for swing responsiveness), via its own LocalPlayer, calling this
 * exact same getDestroyProgress method. An earlier ServerPlayer-only version "worked" server-side
 * (the real break was correctly delayed) but the client's crack overlay still completed at the
 * unmodified speed - visually indistinguishable from the feature doing nothing, which is what got
 * reported ("it just used the single block's speed"). ToolModes.computePatternPositions only
 * needs a plain Player (getMainHandItem/held-item components work identically client and server
 * side), so there was no actual reason to require ServerPlayer here in the first place.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public class BlockStateMixin {
	// Re-entrancy guard: computing the pattern's minimum progress calls getDestroyProgress again
	// on each neighbor, which would otherwise re-trigger this same hook and try to expand a
	// pattern from each neighbor's own position too.
	private static boolean computingPattern = false;

	@Inject(method = "getDestroyProgress", at = @At("RETURN"), cancellable = true)
	private void wardenheart$patternAwareDestroySpeed(Player player, BlockGetter levelAccessor, BlockPos pos, CallbackInfoReturnable<Float> cir) {
		if (computingPattern || !(levelAccessor instanceof Level level)) {
			return;
		}

		BlockState self = (BlockState) (Object) this;
		List<BlockPos> pattern = ToolModes.computePatternPositions(level, player, pos, self);
		if (pattern.isEmpty()) {
			return;
		}

		computingPattern = true;
		try {
			float slowest = cir.getReturnValue();
			for (BlockPos extra : pattern) {
				BlockState extraState = level.getBlockState(extra);
				if (extraState.isAir()) {
					continue;
				}

				slowest = Math.min(slowest, extraState.getDestroyProgress(player, level, extra));
			}

			cir.setReturnValue(slowest);
		} finally {
			computingPattern = false;
		}
	}
}
