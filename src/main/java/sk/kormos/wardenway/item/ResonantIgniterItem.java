package sk.kormos.wardenway.item;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import sk.kormos.wardenway.block.AncientPortalShape;
import sk.kormos.wardenway.block.AncientPortalShriekerTrigger;

/**
 * Limited-use igniter for the Ancient Portal (roadmap step 10) - durability 3, set on the item's
 * own registration (ModItems.RESONANT_IGNITER). hurtAndBreak(1, ...) is only ever called after a
 * successful light (see useOn() below), same "only spend durability on an actual success" pattern
 * vanilla's own FlintAndSteelItem.useOn() uses (verified against decompiled source) - a failed
 * attempt (wrong location, no valid frame, already-lit portal) never touches durability. Differs
 * from vanilla flint and steel in two ways: it only works while the clicked position is inside an
 * actually-generated Ancient City structure (not just anywhere reinforced_deepslate happens to be
 * stacked up), and instead of placing fire and waiting for it to catch, it directly searches for
 * and forms the portal itself - there's no in-between "lit fire" state.
 */
public class ResonantIgniterItem extends Item {
	public ResonantIgniterItem(final Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Level level = context.getLevel();
		if (!(level instanceof ServerLevel serverLevel)) {
			return InteractionResult.SUCCESS;
		}

		Player player = context.getPlayer();
		BlockPos clickedPos = context.getClickedPos();

		// Only even attempt/comment on this click if it actually hit a frame block - clicking
		// something unrelated (any random block in the city) should do and say nothing, not throw
		// a "no frame found" hint at every single right-click.
		if (!serverLevel.getBlockState(clickedPos).is(Blocks.REINFORCED_DEEPSLATE)) {
			return InteractionResult.FAIL;
		}

		// The position ONE STEP OUT from the clicked face, not the clicked block itself - same as
		// vanilla FlintAndSteelItem placing fire at pos.relative(context.getClickedFace()). Frame
		// validation needs to start from the empty interior cell, not from a solid frame block -
		// in practice this means clicking a frame block from its INSIDE face (facing into the
		// hollow interior), same as lighting a normal obsidian nether portal.
		BlockPos pos = clickedPos.relative(context.getClickedFace());

		if (!isWithinAncientCity(serverLevel, pos)) {
			announce(player, "item.wardenheart.resonant_igniter.wrong_location");
			return InteractionResult.FAIL;
		}

		Direction.Axis preferredAxis = context.getHorizontalDirection().getAxis();
		Optional<AncientPortalShape> shape = AncientPortalShape.findEmptyPortalShape(serverLevel, pos, preferredAxis);
		if (shape.isEmpty()) {
			// Now we know for sure they clicked an actual frame block (checked above), just not
			// from a side/position that resolves to a valid empty frame - worth the hint here,
			// unlike the silent no-op above for clicking something unrelated entirely.
			announce(player, "item.wardenheart.resonant_igniter.no_frame");
			return InteractionResult.FAIL;
		}

		shape.get().createPortalBlocks(serverLevel);
		serverLevel.playSound(null, pos, SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 1.0F, 1.0F);

		if (player instanceof ServerPlayer serverPlayer) {
			// Roadmap step 11 - every shrieker in range shrieks, up to a cap of the CLOSEST ones to
			// the activation point force-spawn a Warden directly (see AncientPortalShriekerTrigger's
			// own comment for why, and why "closest" specifically - vanilla's own warning-level
			// ladder turned out to cap this at 0 Wardens no matter how many shriekers fired, and the
			// first fix for that spawned Wardens near whichever shriekers came first in scan order,
			// which could be on the far side of the whole search radius from the player).
			AncientPortalShriekerTrigger.Result result = AncientPortalShriekerTrigger.triggerNearbyShriekers(serverLevel, pos, serverPlayer);
			// TEMPORARY diagnostic - remove once confirmed working in-game.
			serverPlayer.sendSystemMessage(Component.literal(
					"[debug] shriekers in range: " + result.shriekersFound() + ", wardens spawned near closest: " + result.wardensSpawned()));
		}

		if (player != null) {
			context.getItemInHand().hurtAndBreak(1, player, context.getHand().asEquipmentSlot());
		}

		return InteractionResult.SUCCESS;
	}

	private static boolean isWithinAncientCity(final ServerLevel level, final BlockPos pos) {
		Structure ancientCity = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValueOrThrow(BuiltinStructures.ANCIENT_CITY);
		StructureStart start = level.structureManager().getStructureWithPieceAt(pos, ancientCity);
		return start != StructureStart.INVALID_START;
	}

	private static void announce(final Player player, final String translationKey) {
		if (player instanceof ServerPlayer serverPlayer) {
			serverPlayer.sendOverlayMessage(Component.translatable(translationKey));
		}
	}
}
