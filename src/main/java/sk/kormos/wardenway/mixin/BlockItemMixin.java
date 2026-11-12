package sk.kormos.wardenway.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import sk.kormos.wardenway.block.BossAltar;
import sk.kormos.wardenway.block.PocketDimensionBoss;
import sk.kormos.wardenway.entity.EchoSentinel;

/**
 * Hooks two roadmap step 10 (follow-up) mechanics off the same event, since both need "a block
 * just finished placing" and there's no dedicated Fabric API event for that (checked -
 * fabric-events-interaction-v0 only has USE_ITEM_ON/USE_WITHOUT_ITEM, both for interacting with an
 * EXISTING block, not placing a new one):
 *   - the boss respawn altar: was it sculk? -> BossAltar.tryActivate() checks for a completed 3x3
 *     reinforced_deepslate ring.
 *   - the HOE phase's crop-planting objective: was it wheat? -> PocketDimensionBoss.onCropPlanted()
 *     checks whether it landed on one of the still-pending tilled plots.
 *
 * Targets BlockItem#place() directly - the single method vanilla itself routes every ordinary
 * item-based block placement through (verified against decompiled source), which covers wheat
 * seeds being planted the same way it covers sculk being placed. Injects at RETURN rather than the
 * top so it only ever reacts to an actually-successful placement - consumesAction() is false for
 * FAIL, so a blocked placement (can't-place, obstructed, etc.) is a no-op here too.
 */
@Mixin(BlockItem.class)
public class BlockItemMixin {
	@Inject(method = "place", at = @At("RETURN"))
	private void wardenheart$onBlockPlaced(final BlockPlaceContext placeContext, final CallbackInfoReturnable<InteractionResult> cir) {
		if (!cir.getReturnValue().consumesAction()) {
			return;
		}

		Level level = placeContext.getLevel();
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}

		BlockPos pos = placeContext.getClickedPos();
		if (serverLevel.getBlockState(pos).is(Blocks.SCULK)) {
			BossAltar.tryActivate(serverLevel, pos);
		} else if (serverLevel.getBlockState(pos).is(Blocks.SCULK_SENSOR) && placeContext.getPlayer() != null) {
			EchoSentinel.tryBuild(serverLevel, pos, placeContext.getPlayer());
		} else if (serverLevel.getBlockState(pos).is(Blocks.WHEAT)) {
			Player player = placeContext.getPlayer();
			if (player instanceof ServerPlayer serverPlayer) {
				// Wheat itself lands ONE BLOCK ABOVE the farmland it was planted on (same as any
				// vanilla crop) - PocketDimensionBoss tracks the farmland/grass position, i.e. one
				// below where the wheat block actually ends up, so translate here before checking.
				PocketDimensionBoss.onCropPlanted(serverLevel, pos.below(), serverPlayer);
			}
		}
	}
}
