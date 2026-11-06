package sk.kormos.wardenway.item;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import sk.kormos.wardenway.WardenHeart;

/**
 * SECRET bonus (Lonzi: "nikde to nepíšme, skrytý bonus" - keep it out of the guide book, lang, tooltips):
 * a Claw in BOTH hands doubles the claw's reach again -> 6x vanilla (27 blocks / 18 for entities).
 *
 * Also fixes a vanilla quirk for two Claws: both hands carry the same modifier id, so they collapse into
 * one, and putting either claw away removes it although the other hand still holds one. Each tick this
 * re-adds the single-claw modifier while any hand holds a Claw, and adds/removes the pair bonus.
 */
public class ClawReach {
	// Same ids + amount as the Claw item's own modifiers in ModItems (ADD_MULTIPLIED_TOTAL 2.0 = x3).
	private static final Identifier CLAW_BLOCK = WardenHeart.id("claw_block_range");
	private static final Identifier CLAW_ENTITY = WardenHeart.id("claw_entity_range");
	private static final double CLAW_AMOUNT = 2.0;

	// Pair bonus multiplies on top: x(1 + 1.0) = 2x the single-claw reach.
	private static final Identifier PAIR_BLOCK = WardenHeart.id("claw_pair_block_range");
	private static final Identifier PAIR_ENTITY = WardenHeart.id("claw_pair_entity_range");
	private static final double PAIR_AMOUNT = 1.0;

	private ClawReach() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				update(player);
			}
		});
	}

	private static void update(final ServerPlayer player) {
		boolean main = player.getMainHandItem().is(ModItems.CLAW);
		boolean off = player.getOffhandItem().is(ModItems.CLAW);
		boolean any = main || off;
		boolean pair = main && off;

		setModifier(player, Attributes.BLOCK_INTERACTION_RANGE, CLAW_BLOCK, CLAW_AMOUNT, any);
		setModifier(player, Attributes.ENTITY_INTERACTION_RANGE, CLAW_ENTITY, CLAW_AMOUNT, any);
		setModifier(player, Attributes.BLOCK_INTERACTION_RANGE, PAIR_BLOCK, PAIR_AMOUNT, pair);
		setModifier(player, Attributes.ENTITY_INTERACTION_RANGE, PAIR_ENTITY, PAIR_AMOUNT, pair);
	}

	// Adds the modifier if wanted and missing, removes it if present and not wanted.
	private static void setModifier(final ServerPlayer player, final Holder<Attribute> attribute, final Identifier id,
			final double amount, final boolean wanted) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null || instance.hasModifier(id) == wanted) {
			return;
		}

		if (wanted) {
			instance.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		} else {
			instance.removeModifier(id);
		}
	}
}
