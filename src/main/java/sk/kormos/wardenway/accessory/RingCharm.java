package sk.kormos.wardenway.accessory;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import sk.kormos.wardenway.item.ModDataComponents;

/**
 * v1.5: the charm on a Tide Ring - String + a material at the crafting table (data/wardenheart/recipe/tide_ring_charm_*.json).
 * One at a time, a new one replaces the old. Works only while the ring is in the ring slot (Accessories.tick).
 *   copper nugget: mining +15 %   iron nugget: +2 armor   gold nugget: piglins see gold (PiglinGoldRingMixin) and Luck +1
 *   diamond: +2 hearts   netherite scrap: +2 attack damage
 */
public enum RingCharm {
	COPPER("copper", Attributes.BLOCK_BREAK_SPEED, 0.15, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
	IRON("iron", Attributes.ARMOR, 2.0, AttributeModifier.Operation.ADD_VALUE),
	GOLD("gold", Attributes.LUCK, 1.0, AttributeModifier.Operation.ADD_VALUE),
	DIAMOND("diamond", Attributes.MAX_HEALTH, 4.0, AttributeModifier.Operation.ADD_VALUE),
	NETHERITE("netherite", Attributes.ATTACK_DAMAGE, 2.0, AttributeModifier.Operation.ADD_VALUE), // v1.5.4 Lonzi
	// v1.5.6 Lonzi: a slot of its own for a Claw / Double Claw while worn (no attribute - see AccessorySlot, Accessories)
	EMERALD("emerald", null, 0.0, AttributeModifier.Operation.ADD_VALUE),
	// v1.5.6 Lonzi (secret, like Rosite itself): +10 damage, but only for a punch - with the main hand empty (Accessories.tick)
	ROSITE("rosite", Attributes.ATTACK_DAMAGE, 10.0, AttributeModifier.Operation.ADD_VALUE),
	// v1.6.1 Lonzi: light like a walking torch, and with a Claw in hand where you look (no attribute - see LanternLight)
	LANTERN("lantern", null, 0.0, AttributeModifier.Operation.ADD_VALUE);

	public final String id;
	public final @Nullable Holder<Attribute> attribute;
	public final double amount;
	public final AttributeModifier.Operation operation;

	RingCharm(final String id, final @Nullable Holder<Attribute> attribute, final double amount, final AttributeModifier.Operation operation) {
		this.id = id;
		this.attribute = attribute;
		this.amount = amount;
		this.operation = operation;
	}

	public static @Nullable RingCharm of(final ItemStack ring) {
		String id = ring.get(ModDataComponents.RING_CHARM);
		for (RingCharm charm : values()) {
			if (charm.id.equals(id)) {
				return charm;
			}
		}
		return null;
	}
}
