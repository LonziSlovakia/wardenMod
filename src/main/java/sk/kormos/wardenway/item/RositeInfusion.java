package sk.kormos.wardenway.item;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;

import sk.kormos.wardenway.WardenHeart;

/**
 * Rosite: the pink ore hidden under the Sculk Realm's surface (secret - the guide book only hints at it).
 * On an anvil (AnvilRositeMixin) one Rosite goes into a sword, tool, spear or bow, once per item:
 * +10 damage on every hit, attack speed halved (Lonzi: "za mňa fér").
 * Melee weapons get it as attribute modifiers, so the tooltip shows the new numbers. A bow has no damage
 * attribute, so its arrows deal the extra 10 as a second hit right after they land (its draw speed stays).
 */
public final class RositeInfusion {
	public static final int ANVIL_LEVEL_COST = 5;
	private static final double BONUS_DAMAGE = 10.0;
	private static final double SPEED_FACTOR = 0.5;
	private static final double PLAYER_BASE_SPEED = 4.0; // the attribute's own value; an item's base line is added to it
	private static final int LORE_COLOR = 0xFF7AC8;

	private static boolean dealingBonus;

	private RositeInfusion() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damage, blocked) -> {
			boolean infusedArrow = source.getDirectEntity() instanceof AbstractArrow arrow && arrow.getWeaponItem() != null && isInfused(arrow.getWeaponItem());
			if (infusedArrow && !blocked && !dealingBonus && entity.isAlive() && entity.level() instanceof ServerLevel level) {
				dealingBonus = true; // the bonus hit comes through this same event
				entity.setInvulnerableTime(0);
				entity.hurtServer(level, source, (float) BONUS_DAMAGE);
				dealingBonus = false;
			}
		});
	}

	public static boolean isInfused(final ItemStack stack) {
		return stack.getOrDefault(ModDataComponents.ROSITE_INFUSED, false);
	}

	// Swords, tools, spears, tridents, maces (anything with an attack damage of its own) and bows/crossbows.
	public static boolean canInfuse(final ItemStack stack) {
		return !stack.isEmpty() && !isInfused(stack) && (stack.getItem() instanceof ProjectileWeaponItem || hasAttackDamage(stack));
	}

	private static boolean hasAttackDamage(final ItemStack stack) {
		return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers().stream()
				.anyMatch(entry -> entry.attribute().equals(Attributes.ATTACK_DAMAGE));
	}

	public static ItemStack infuse(final ItemStack original) {
		ItemStack stack = original.copy();
		stack.set(ModDataComponents.ROSITE_INFUSED, true);
		stack.set(DataComponents.LORE, stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY)
				.withLineAdded(Component.translatable("item.wardenheart.rosite.infused").withStyle(style -> style.withColor(LORE_COLOR).withItalic(false))));
		if (stack.getOrDefault(DataComponents.RARITY, Rarity.COMMON).ordinal() < Rarity.RARE.ordinal()) {
			stack.set(DataComponents.RARITY, Rarity.RARE); // blue name (an already epic item keeps its purple)
		}
		if (hasAttackDamage(stack)) {
			stack.set(DataComponents.ATTRIBUTE_MODIFIERS, withBonus(stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)));
		}
		return stack;
	}

	// The bonus goes INTO the item's own base lines, so the tooltip shows the final numbers in the usual
	// green lines ("17 Attack Damage", "0.8 Attack Speed") instead of extra blue "+10" lines.
	private static ItemAttributeModifiers withBonus(final ItemAttributeModifiers original) {
		ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
		boolean damageDone = false;
		boolean speedDone = false;
		for (ItemAttributeModifiers.Entry entry : original.modifiers()) {
			AttributeModifier modifier = entry.modifier();
			if (entry.attribute().equals(Attributes.ATTACK_DAMAGE) && modifier.id().equals(Item.BASE_ATTACK_DAMAGE_ID)) {
				modifier = new AttributeModifier(modifier.id(), modifier.amount() + BONUS_DAMAGE, modifier.operation());
				damageDone = true;
			} else if (entry.attribute().equals(Attributes.ATTACK_SPEED) && modifier.id().equals(Item.BASE_ATTACK_SPEED_ID)) {
				modifier = new AttributeModifier(modifier.id(), (PLAYER_BASE_SPEED + modifier.amount()) * SPEED_FACTOR - PLAYER_BASE_SPEED, modifier.operation());
				speedDone = true;
			}
			builder.add(entry.attribute(), modifier, entry.slot(), entry.display());
		}

		// An item with its own, differently named lines falls back to the two extra modifiers.
		if (!damageDone) {
			builder.add(Attributes.ATTACK_DAMAGE, new AttributeModifier(WardenHeart.id("rosite_damage"), BONUS_DAMAGE, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
		}
		if (!speedDone) {
			builder.add(Attributes.ATTACK_SPEED, new AttributeModifier(WardenHeart.id("rosite_speed"), SPEED_FACTOR - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL), EquipmentSlotGroup.MAINHAND);
		}
		return builder.build();
	}
}
