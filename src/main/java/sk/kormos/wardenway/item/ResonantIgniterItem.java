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
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import sk.kormos.wardenway.block.AncientPortalShape;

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
		// The position ONE STEP OUT from the clicked face, not the clicked block itself - same as
		// vanilla FlintAndSteelItem placing fire at pos.relative(context.getClickedFace()). Frame
		// validation needs to start from the empty interior cell, not from a solid frame block -
		// in practice this means clicking a frame block from its INSIDE face (facing into the
		// hollow interior), same as lighting a normal obsidian nether portal.
		BlockPos pos = context.getClickedPos().relative(context.getClickedFace());

		if (!isWithinAncientCity(serverLevel, pos)) {
			announce(player, "item.wardenheart.resonant_igniter.wrong_location");
			return InteractionResult.FAIL;
		}

		Direction.Axis preferredAxis = context.getHorizontalDirection().getAxis();
		Optional<AncientPortalShape> shape = AncientPortalShape.findEmptyPortalShape(serverLevel, pos, preferredAxis);
		if (shape.isEmpty()) {
			announce(player, "item.wardenheart.resonant_igniter.no_frame");
			return InteractionResult.FAIL;
		}

		shape.get().createPortalBlocks(serverLevel);
		serverLevel.playSound(null, pos, SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 1.0F, 1.0F);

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
