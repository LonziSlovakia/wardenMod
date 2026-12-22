package sk.kormos.wardenway.item;

import java.util.List;
import java.util.function.Function;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.Equippable;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.block.ModBlocks;
import sk.kormos.wardenway.entity.ModEntities;

public class ModItems {
	public static Item register(ResourceKey<Item> itemKey,
			Function<Item.Properties, Item> itemFactory,
			Item.Properties settings) {
		Item item = itemFactory.apply(settings.setId(itemKey));
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		return item;
	}

	// EPIC = light purple name, same rarity tier as vanilla's Mace - the "legendary" look.
	public static final Item WARDEN_HEART =
			register(ModItemIds.WARDEN_HEART, Item::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)); // v1.5.2 Lonzi: one at a time

	// Truly unbreakable per design decision - the UNBREAKABLE component overrides the
	// ToolMaterial's own durability number entirely, so it never takes damage.
	// Rarity.RARE (aqua) rather than EPIC (purple) - keeps warden_heart visually the single
	// most special item, gear one tier below. Change to EPIC if you'd rather match it exactly.
	// fireResistant() matches netherite tools (added retroactively - warden is meant to be at
	// least as good as netherite in every stat that isn't deliberately "different, not more").
	public static final Item WARDEN_PICKAXE =
			register(ModItemIds.WARDEN_PICKAXE, Item::new, new Item.Properties()
					.pickaxe(ModToolMaterials.WARDEN, 1.0F, -2.8F)
					.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
					.rarity(Rarity.RARE)
					.fireResistant());

	// Constructed directly (not via SmithingTemplateItem.createNetheriteUpgradeTemplate) so the
	// tooltip text/slot icons are our own instead of vanilla's netherite-upgrade wording.
	// No dedicated bow slot icon exists in vanilla (bow was never netherite-upgradeable), so the
	// base slot list stops at the armor/tool pieces - the bow recipe still works, it just won't
	// get its own icon hint in the smithing table.
	public static final Item WARDEN_UPGRADE_SMITHING_TEMPLATE = register(
			ModItemIds.WARDEN_UPGRADE_SMITHING_TEMPLATE,
			properties -> new SmithingTemplateItem(
					Component.translatable("item.wardenheart.smithing_template.applies_to"),
					Component.translatable("item.wardenheart.smithing_template.ingredients"),
					Component.translatable("item.wardenheart.smithing_template.base_slot_description"),
					Component.translatable("item.wardenheart.smithing_template.additions_slot_description"),
					List.of(
							Identifier.withDefaultNamespace("container/slot/helmet"),
							Identifier.withDefaultNamespace("container/slot/sword"),
							Identifier.withDefaultNamespace("container/slot/chestplate"),
							Identifier.withDefaultNamespace("container/slot/pickaxe"),
							Identifier.withDefaultNamespace("container/slot/leggings"),
							Identifier.withDefaultNamespace("container/slot/axe"),
							Identifier.withDefaultNamespace("container/slot/boots"),
							Identifier.withDefaultNamespace("container/slot/hoe"),
							Identifier.withDefaultNamespace("container/slot/shovel"),
							Identifier.withDefaultNamespace("container/slot/spear")),
					List.of(Identifier.withDefaultNamespace("container/slot/ingot")),
					properties),
			new Item.Properties().rarity(Rarity.UNCOMMON));

	// Same ToolMaterial.WARDEN, same +1-over-netherite damage bonus (baked into the material's
	// attackDamageBonus field already, so the baseline numbers here match vanilla diamond/netherite
	// axe exactly: 5.0F attack damage baseline, -3.0F attack speed baseline).
	public static final Item WARDEN_AXE =
			register(ModItemIds.WARDEN_AXE, Item::new,
					new Item.Properties()
							.axe(ModToolMaterials.WARDEN, 5.0F, -3.0F) // 26.4: tools are properties, no AxeItem class
							.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
							.rarity(Rarity.RARE)
							.fireResistant());

	// Pinned to an exact total: attack damage = 1.0 (player base) + 3.0 (baseline, unchanged from
	// vanilla) + 5.0 (ModToolMaterials.WARDEN.attackDamageBonus) = 9.0. Attack speed =
	// 4.0 (player base) + -2.2 (baseline here, vanilla sword uses -2.4) = 1.8. Both formulas
	// verified against ToolMaterial.applySwordProperties/CombatRules, not guessed.
	public static final Item WARDEN_SWORD =
			register(ModItemIds.WARDEN_SWORD,
					properties -> new WardenEffectItem(properties, "item.wardenheart.effect.vampire"),
					new Item.Properties()
							.sword(ModToolMaterials.WARDEN, 3.0F, -2.2F)
							.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
							.rarity(Rarity.RARE)
							.fireResistant());

	// Baseline matches vanilla diamond/netherite shovel exactly (1.5F, -3.0F).
	public static final Item WARDEN_SHOVEL =
			register(ModItemIds.WARDEN_SHOVEL, Item::new,
					new Item.Properties()
							.shovel(ModToolMaterials.WARDEN, 1.5F, -3.0F)
							.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
							.rarity(Rarity.RARE)
							.fireResistant());

	// Baseline matches vanilla NETHERITE hoe specifically (-4.0F, 0.0F) - diamond's hoe baseline
	// differs (-3.0F), vanilla itself isn't consistent across tiers here.
	public static final Item WARDEN_HOE =
			register(ModItemIds.WARDEN_HOE, Item::new,
					new Item.Properties()
							.hoe(ModToolMaterials.WARDEN, -4.0F, 0.0F)
							.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
							.rarity(Rarity.RARE)
							.fireResistant());

	// Bow isn't part of the ToolMaterial/tiered system at all in vanilla (no "netherite bow"
	// exists), so this doesn't extend ModToolMaterials.WARDEN - it's built on the same base
	// properties as vanilla's plain BOW (durability 384, enchantable 1), just made unbreakable/
	// fire resistant/rare and with enchantable value matched to the rest of the warden gear (19).
	// The actual sonic-on-full-draw behavior is a later step, not part of this material pass.
	public static final Item WARDEN_BOW =
			register(ModItemIds.WARDEN_BOW, WardenBowItem::new, new Item.Properties()
					.durability(384)
					.enchantable(19)
					.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
					.rarity(Rarity.RARE)
					.fireResistant());

	// Passive effects (water breathing + night vision in the dark) are applied by
	// WardenArmorEffects via a server tick check, not a real potion-granting mechanism baked
	// into the item - tooltip lines here are the only thing telling the player about them.
	public static final Item WARDEN_HELMET =
			register(ModItemIds.WARDEN_HELMET,
					properties -> new WardenEffectItem(properties,
							"item.wardenheart.effect.water_breathing",
							"item.wardenheart.effect.night_vision",
							"item.wardenheart.effect.set_bonus"),
					new Item.Properties()
							.humanoidArmor(ModArmorMaterials.WARDEN, ArmorType.HELMET)
							.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
							.rarity(Rarity.RARE)
							.fireResistant());

	// Thorns here is a custom passive proc (WardenArmorEffects, via ServerLivingEntityEvents.AFTER_DAMAGE),
	// not the real Thorns enchantment - it uses different numbers (75% / 2-6 hearts) than vanilla
	// Thorns ever produces at any level, so it couldn't just be the real enchant at a raised cap.
	public static final Item WARDEN_CHESTPLATE =
			register(ModItemIds.WARDEN_CHESTPLATE,
					properties -> new WardenEffectItem(properties,
							"item.wardenheart.effect.thorns",
							"item.wardenheart.effect.set_bonus"),
					new Item.Properties()
							.humanoidArmor(ModArmorMaterials.WARDEN, ArmorType.CHESTPLATE)
							.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
							.rarity(Rarity.RARE)
							.fireResistant());

	// Swift Sneak IV's real effect (Attributes.SNEAKING_SPEED, +0.15/level) baked directly as an
	// extra attribute modifier - not the real enchantment (same bootstrap-timing problem as
	// baking any dynamic-registry enchantment onto a default ItemStack; a plain attribute
	// modifier sidesteps that entirely and is exactly what the enchantment does under the hood
	// anyway, verified against data/minecraft/enchantment/swift_sneak.json). humanoidArmor()
	// already set .attributes(...) to just armor/toughness/knockback - withModifierAdded() below
	// returns a new combined set rather than losing those.
	// Sprint-without-hunger is a separate mechanic (see PlayerMixin#causeFoodExhaustion).
	public static final Item WARDEN_LEGGINGS =
			register(ModItemIds.WARDEN_LEGGINGS,
					properties -> new WardenEffectItem(properties,
							"item.wardenheart.effect.swift_sneak",
							"item.wardenheart.effect.tireless_sprint",
							"item.wardenheart.effect.set_bonus"),
					new Item.Properties()
							.humanoidArmor(ModArmorMaterials.WARDEN, ArmorType.LEGGINGS)
							.attributes(ModArmorMaterials.WARDEN.createAttributes(ArmorType.LEGGINGS)
									.withModifierAdded(
											Attributes.SNEAKING_SPEED,
											new AttributeModifier(WardenHeart.id("swift_sneak_bonus"), 0.6, AttributeModifier.Operation.ADD_VALUE),
											EquipmentSlotGroup.LEGS))
							.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
							.rarity(Rarity.RARE)
							.fireResistant());

	public static final Item WARDEN_BOOTS =
			register(ModItemIds.WARDEN_BOOTS,
					properties -> new WardenEffectItem(properties,
							"item.wardenheart.effect.fall_immunity",
							"item.wardenheart.effect.set_bonus"),
					new Item.Properties()
							.humanoidArmor(ModArmorMaterials.WARDEN, ArmorType.BOOTS)
							.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
							.rarity(Rarity.RARE)
							.fireResistant());

	// Spear is a new-to-me weapon type in this MC version (kinetic/piercing charge-attack
	// mechanics via .spear(), verified against the decompiled Item.Properties#spear signature -
	// not something I had prior knowledge of). Numbers are NOT pinned down anywhere - I
	// extrapolated one more step past vanilla's own diamond->netherite trend for each of the 9
	// parameters (same delta applied again), which is a reasonable "one tier further" guess but
	// genuinely just that. Vanilla diamond/netherite for reference:
	//   diamond:   1.05, 1.075, 0.5, 3.0, 10.0, 6.5, 5.1, 10.0, 4.6
	//   netherite: 1.15, 1.2,   0.4, 2.5,  9.0, 5.5, 5.1,  8.75, 4.6
	//   warden:    1.25, 1.325, 0.3, 2.0,  8.0, 4.5, 5.1,  7.5,  4.6
	// attack damage total = 1.0 (base) + material.attackDamageBonus() only for spears (no extra
	// baseline like sword) = 1 + 5.0 = 6.0. Test this one in-game and adjust freely.
	public static final Item WARDEN_SPEAR =
			register(ModItemIds.WARDEN_SPEAR, Item::new, new Item.Properties()
					.spear(ModToolMaterials.WARDEN, 1.25F, 1.325F, 0.3F, 2.0F, 8.0F, 4.5F, 5.1F, 7.5F, 4.6F)
					.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
					.rarity(Rarity.RARE)
					.fireResistant());

	// Echo shards instead of iron, otherwise the exact same ShearsItem behavior/tool component -
	// wool, vines, cobwebs, all normal. The bulk-leaf-clear ability (EchoShears.java) isn't a
	// property of the item itself, it's a block-break-event hook keyed on holding this item.
	// Durability doubled over iron shears (238->476) since echo shards are a rarer material -
	// not requested, my own call, easy to change.
	public static final Item ECHO_SHEARS =
			register(ModItemIds.ECHO_SHEARS, ShearsItem::new, new Item.Properties()
					.durability(476)
					.delayedComponent(DataComponents.TOOL, ShearsItem::createToolProperties)
					.rarity(Rarity.UNCOMMON));

	// Grants 3x block AND entity interaction range while held in either hand (EquipmentSlotGroup.HAND
	// covers both main and offhand) - vanilla defaults are 4.5 blocks/3.0 entities, so this gives
	// 13.5/9.0. ADD_MULTIPLIED_TOTAL with amount 2.0 means final = base * (1 + 2.0) = base * 3,
	// verified against the attribute's own base value in Attributes.java. Placing blocks further
	// away and destroying blocks further away both fall out of BLOCK_INTERACTION_RANGE for free -
	// no extra code needed, that's the same attribute vanilla itself uses for both.
	public static final Item CLAW =
			register(ModItemIds.CLAW, Item::new, new Item.Properties()
					.rarity(Rarity.UNCOMMON)
					.stacksTo(16)
					.attributes(ItemAttributeModifiers.builder()
							.add(
									Attributes.BLOCK_INTERACTION_RANGE,
									new AttributeModifier(WardenHeart.id("claw_block_range"), 2.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
									EquipmentSlotGroup.HAND)
							.add(
									Attributes.ENTITY_INTERACTION_RANGE,
									new AttributeModifier(WardenHeart.id("claw_entity_range"), 2.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
									EquipmentSlotGroup.HAND)
							.build()));

	// SECRET (see ClawReach): 450 %, in one hand. Not in any creative tab or the guide book.
	public static final Item DOUBLE_CLAW =
			register(ModItemIds.DOUBLE_CLAW, Item::new, new Item.Properties()
					.rarity(Rarity.RARE)
					.stacksTo(16)
					.attributes(ItemAttributeModifiers.builder()
							.add(
									Attributes.BLOCK_INTERACTION_RANGE,
									new AttributeModifier(WardenHeart.id("claw_block_range"), ClawReach.DOUBLE_CLAW_AMOUNT, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
									EquipmentSlotGroup.HAND)
							.add(
									Attributes.ENTITY_INTERACTION_RANGE,
									new AttributeModifier(WardenHeart.id("claw_entity_range"), ClawReach.DOUBLE_CLAW_AMOUNT, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
									EquipmentSlotGroup.HAND)
							.build()));

	public static final Item BUILDER_WAND =
			register(ModItemIds.BUILDER_WAND, BuilderWandItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.RARE)
					// 12-20 Lonzi: Knockback III - it hits like a fist, so it only pushes mobs away (+1 per level, like the enchantment)
					.attributes(ItemAttributeModifiers.builder().add(Attributes.ATTACK_KNOCKBACK,
							new AttributeModifier(WardenHeart.id("wand_knockback"), 3.0, AttributeModifier.Operation.ADD_VALUE),
							EquipmentSlotGroup.MAINHAND).build()));

	// Crafting step toward the Builder's Wand: the wand without its amethyst tip.
	public static final Item STAFF = register(ModItemIds.STAFF, Item::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));

	public static final Item WARDEN_HORN =
			register(ModItemIds.WARDEN_HORN, WardenHornItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));

	public static final Item TUFF_MASON =
			register(ModItemIds.TUFF_MASON, properties -> new CompanionItem(() -> ModEntities.TUFF_MASON, properties),
					new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));

	public static final Item MASON_PLAN =
			register(ModItemIds.MASON_PLAN, MasonPlanItem::new, new Item.Properties().stacksTo(1));

	public static final Item SCULK_WISP =
			register(ModItemIds.SCULK_WISP, properties -> new CompanionItem(() -> ModEntities.SCULK_WISP, properties),
					new Item.Properties().stacksTo(1).rarity(Rarity.RARE));

	// Model preview only, see SculkColossus.
	public static final Item SCULK_COLOSSUS_SPAWN_EGG =
			register(ModItemIds.SCULK_COLOSSUS_SPAWN_EGG, SpawnEggItem::new, new Item.Properties().spawns(ModEntities.SCULK_COLOSSUS));

	// 12-20 Lonzi: an egg for the Sculk Tyrant too (gen_tyrant_egg.py)
	public static final Item SCULK_TYRANT_SPAWN_EGG =
			register(ModItemIds.SCULK_TYRANT_SPAWN_EGG, SpawnEggItem::new, new Item.Properties().spawns(ModEntities.SCULK_TYRANT));
	// 12-22 Lonzi: Tyrant 2 and 3 only from these eggs (the same egg picture)
	public static final Item SCULK_TYRANT_2_SPAWN_EGG =
			register(ModItemIds.SCULK_TYRANT_2_SPAWN_EGG, SpawnEggItem::new, new Item.Properties().spawns(ModEntities.SCULK_TYRANT_2));
	public static final Item SCULK_TYRANT_3_SPAWN_EGG =
			register(ModItemIds.SCULK_TYRANT_3_SPAWN_EGG, SpawnEggItem::new, new Item.Properties().spawns(ModEntities.SCULK_TYRANT_3));
	public static final Item SCULK_TYRANT_4_SPAWN_EGG =
			register(ModItemIds.SCULK_TYRANT_4_SPAWN_EGG, SpawnEggItem::new, new Item.Properties().spawns(ModEntities.SCULK_TYRANT_4));
	public static final Item SCULK_TYRANT_5_SPAWN_EGG =
			register(ModItemIds.SCULK_TYRANT_5_SPAWN_EGG, SpawnEggItem::new, new Item.Properties().spawns(ModEntities.SCULK_TYRANT_5));
	public static final Item SCULK_TYRANT_8_SPAWN_EGG =
			register(ModItemIds.SCULK_TYRANT_8_SPAWN_EGG, SpawnEggItem::new, new Item.Properties().spawns(ModEntities.SCULK_TYRANT_8));
	public static final Item SCULK_TYRANT_6_SPAWN_EGG =
			register(ModItemIds.SCULK_TYRANT_6_SPAWN_EGG, SpawnEggItem::new, new Item.Properties().spawns(ModEntities.SCULK_TYRANT_6));
	public static final Item SCULK_TYRANT_7_SPAWN_EGG =
			register(ModItemIds.SCULK_TYRANT_7_SPAWN_EGG, SpawnEggItem::new, new Item.Properties().spawns(ModEntities.SCULK_TYRANT_7));
	public static final Item SCULK_TYRANT_10_SPAWN_EGG =
			register(ModItemIds.SCULK_TYRANT_10_SPAWN_EGG, SpawnEggItem::new, new Item.Properties().spawns(ModEntities.SCULK_TYRANT_10));
	public static final Item SCULK_TYRANT_9_SPAWN_EGG =
			register(ModItemIds.SCULK_TYRANT_9_SPAWN_EGG, SpawnEggItem::new, new Item.Properties().spawns(ModEntities.SCULK_TYRANT_9));

	// 12-20 Lonzi: the sculk trim (heart + veins, lub-dub glow from the heart - SculkTrimMixin). Found in Battle Towers (floors 7-8)
	// and dropped by the Sculk Tyrant; copied like vanilla templates (7 diamonds + sculk).
	public static final Item SCULK_ARMOR_TRIM_SMITHING_TEMPLATE = register(ModItemIds.SCULK_ARMOR_TRIM_SMITHING_TEMPLATE,
			net.minecraft.world.item.SmithingTemplateItem::createArmorTrimTemplate, new Item.Properties().rarity(Rarity.EPIC));

	public static final Item SCULK_WISP_BUCKET =
			register(ModItemIds.SCULK_WISP_BUCKET, properties -> new CompanionItem(() -> ModEntities.SCULK_WISP, properties),
					new Item.Properties().stacksTo(1).rarity(Rarity.RARE));

	public static final Item SCULK_DIGESTER =
			register(ModItemIds.SCULK_DIGESTER, properties -> new BlockItem(ModBlocks.SCULK_DIGESTER, properties), new Item.Properties());

	// SECRET like the Double Claw: not in any creative tab, the book only hints at "something pink".
	public static final Item ROSITE_ORE =
			register(ModItemIds.ROSITE_ORE, properties -> new BlockItem(ModBlocks.ROSITE_ORE, properties), new Item.Properties());
	public static final Item ROSITE = register(ModItemIds.ROSITE, Item::new, new Item.Properties().rarity(Rarity.EPIC));

	public static final Item SIPHONING_TABLE =
			register(ModItemIds.SIPHONING_TABLE, properties -> new BlockItem(ModBlocks.SIPHONING_TABLE, properties), new Item.Properties());

	// Ancient Portal item chain (roadmap step 10). End City's standalone reward now that elytra
	// moved to Trial Chambers - placed directly into the "ship" structure's item frame (baked into
	// data/minecraft/structure/end_city/ship.nbt, not loot-table-driven - elytra isn't in
	// end_city_treasure.json either, it's the same mechanism).
	public static final Item VOID_SHARD =
			register(ModItemIds.VOID_SHARD, Item::new, new Item.Properties().rarity(Rarity.RARE));

	// Intermediate craft step: VOID_SHARD + echo shards -> this (bluish flint, per the user's own
	// Minecraft Story Mode reference - flavor note for whenever a real texture replaces the
	// placeholder, no mechanical change).
	public static final Item ANCIENT_FLINT =
			register(ModItemIds.ANCIENT_FLINT, Item::new, new Item.Properties().rarity(Rarity.RARE));

	// ANCIENT_FLINT + nether star -> this. Durability 3 (only spent on an actual successful light,
	// never on a failed/no-op click - ResonantIgniterItem only calls hurtAndBreak after
	// createPortalBlocks succeeds) - lore line calls out the limited-use nature in the tooltip
	// too (italic gray, same convention as vanilla's own lore text), not just implied by the
	// durability bar.
	public static final Item RESONANT_IGNITER =
			register(ModItemIds.RESONANT_IGNITER, ResonantIgniterItem::new, new Item.Properties().component(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
					.durability(3)
					.rarity(Rarity.EPIC)
					.fireResistant()
					.component(DataComponents.LORE, new ItemLore(List.of(
							Component.translatable("item.wardenheart.resonant_igniter.lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)))));

	// Trophy drop from the pocket dimension boss (roadmap step 10). Placeable (floor/wall) like vanilla
	// skulls AND a full warden helmet equivalent (user's call): same attributes, durability, enchantability,
	// unbreakable, same effects + counts toward the full set (WardenArmorEffects.isWardenHelmet), in the
	// head_armor tag so it takes helmet enchants. Everything humanoidArmor() sets except setAsset(): without
	// an equipment asset the worn skull renders as its own 3D model (horns) instead of the armor texture.
	// Swappable (Equippable default): right-click into air puts it on, right-click a block places it.
	public static final Item WARDEN_SKULL =
			register(ModItemIds.WARDEN_SKULL,
					properties -> new WardenSkullItem(ModBlocks.WARDEN_SKULL, properties,
							"item.wardenheart.effect.water_breathing",
							"item.wardenheart.effect.night_vision",
							"item.wardenheart.effect.set_bonus"),
					new Item.Properties()
							.durability(ArmorType.HELMET.getDurability(ModArmorMaterials.WARDEN.durability()))
							.attributes(ModArmorMaterials.WARDEN.createAttributes(ArmorType.HELMET))
							.enchantable(ModArmorMaterials.WARDEN.enchantmentValue())
							.component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD)
									.setEquipSound(ModArmorMaterials.WARDEN.equipSound())
									.build())
							.repairable(ModArmorMaterials.WARDEN.repairIngredient())
							.component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
							.rarity(Rarity.EPIC)
							.fireResistant());

	// v1.3
	public static final Item ECHO_PEARL =
			register(ModItemIds.ECHO_PEARL, EchoPearlItem::new, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)
					.component(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));

	// Honey Bottle + Spore Blossom; brewed into a Thick Potion it makes the Potion of Satiation (ModEffects).
	// v1.4 Lonzi: drinkable - 3 s of Nausea, 1 hunger shank (2 food) and 2 hearts at once; the bottle stays, like Honey
	public static final Item SPORE_HONEY = register(ModItemIds.SPORE_HONEY, Item::new, new Item.Properties().stacksTo(16)
			.craftRemainder(Items.GLASS_BOTTLE).usingConvertsTo(Items.GLASS_BOTTLE)
			.food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).alwaysEdible().build(),
					net.minecraft.world.item.component.Consumables.defaultDrink().onConsume(new net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect(java.util.List.of(
							new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NAUSEA, 60, 0),
							new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.INSTANT_HEALTH, 1, 0)))).build()));

	// What a thawed Ice Wisp leaves behind: smelts into an Echo Shard, or makes Cloud Boots.
	public static final Item FROZEN_ECHO_SHARD =
			register(ModItemIds.FROZEN_ECHO_SHARD, Item::new, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)
					.component(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));

	// Double jump (CloudJump), and piglins take them for gold.
	// v1.5: from a Pearl Clam on the ocean floor; 4 Dried Kelp around it make a Tide Ring (worn in the ring slot, see Accessories).
	// v1.5.1 Lonzi: the shimmer of enchantment on Pearl, Echo Pearl, Frozen Echo Shard and Resonant Igniter (not on the Builder's Wand -
	// on a tool it would look like an enchantment it doesn't have).
	public static final Item PEARL = register(ModItemIds.PEARL, Item::new, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)
			.component(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));
	// 12-20 Lonzi: 9 Pearls make a Pearl Chunk (shaped like vanilla's ice ball, pearly white); the Chunk + a Dried Kelp Block
	// on an anvil make the bracelet (AnvilTideRingMixin) - one Pearl was too cheap for it.
	public static final Item PEARL_CHUNK = register(ModItemIds.PEARL_CHUNK, Item::new, new Item.Properties().stacksTo(16).rarity(Rarity.RARE)
			.component(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));
	public static final Item TIDE_RING = register(ModItemIds.TIDE_RING, TideBraceletItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
	// The Lantern charm's yellow stone, only drawn on the wrist (BraceletLayer) - no recipe, in no creative tab.
	public static final Item LANTERN_GEM = register(ModItemIds.LANTERN_GEM, Item::new, new Item.Properties());
	public static final Item PEARL_CLAM =
			register(ModItemIds.PEARL_CLAM, properties -> new BlockItem(ModBlocks.PEARL_CLAM, properties), new Item.Properties());

	// 12-21 Lonzi: Amber (the Cloning Gem) - Amber + a material = 2 of it (recipes), from Battle Tower, dwelling and Sculk Tower chests
	// and the Battle Tower's vaults. The Decrafting Table from trail ruins (DecraftingLoot), the Autodecrafter = Crafter's recipe with it.
	public static final Item AMBER = register(ModItemIds.AMBER, Item::new, new Item.Properties().rarity(Rarity.RARE));
	public static final Item DECRAFTING_TABLE =
			register(ModItemIds.DECRAFTING_TABLE, properties -> new BlockItem(ModBlocks.DECRAFTING_TABLE, properties), new Item.Properties().rarity(Rarity.RARE));
	public static final Item AUTODECRAFTER =
			register(ModItemIds.AUTODECRAFTER, properties -> new BlockItem(ModBlocks.AUTODECRAFTER, properties), new Item.Properties());
	public static final Item AMBER_BLOCK =
			register(ModItemIds.AMBER_BLOCK, properties -> new BlockItem(ModBlocks.AMBER_BLOCK, properties), new Item.Properties().rarity(Rarity.RARE));

	public static final Item FROZEN_CACHE = register(ModItemIds.FROZEN_CACHE, properties -> new BlockItem(ModBlocks.FROZEN_CACHE, properties), new Item.Properties());

	public static final Item CLOUD_BOOTS =
			register(ModItemIds.CLOUD_BOOTS, Item::new, new Item.Properties()
					.humanoidArmor(ModArmorMaterials.CLOUD, ArmorType.BOOTS)
					.rarity(Rarity.RARE));

	// v1.6.4 Lonzi: every item next to its vanilla relatives (insertAfter; if the anchor isn't there, the end of the tab).
	// Secret things (Double Claw, Rosite and its ore, the Rosite bracelet) and the Lantern Gem stay out.
	public static void initialize() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> {
			output.insertAfter(Items.NETHERITE_HOE, WARDEN_SHOVEL, WARDEN_PICKAXE, WARDEN_AXE, WARDEN_HOE);
			output.insertAfter(Items.TADPOLE_BUCKET, SCULK_WISP_BUCKET);
			output.insertAfter(Items.FLINT_AND_STEEL, RESONANT_IGNITER);
			output.insertAfter(Items.SHEARS, ECHO_SHEARS);
			output.insertAfter(Items.BRUSH, CLAW, STAFF, BUILDER_WAND, MASON_PLAN, TUFF_MASON, SCULK_WISP);
			output.insertAfter(Items.ENDER_PEARL, ECHO_PEARL);
			output.insertAfter(Items.GOAT_HORN, WARDEN_HORN);
		});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(output -> {
			output.insertAfter(Items.NETHERITE_SWORD, WARDEN_SWORD);
			output.insertAfter(Items.NETHERITE_SPEAR, WARDEN_SPEAR);
			output.insertAfter(Items.LEATHER_BOOTS, CLOUD_BOOTS);
			output.insertAfter(Items.NETHERITE_BOOTS, WARDEN_HELMET, WARDEN_CHESTPLATE, WARDEN_LEGGINGS, WARDEN_BOOTS);
			output.insertAfter(Items.TOTEM_OF_UNDYING, bracelets()); // they sit next to the totem in the inventory too
			output.insertAfter(Items.BOW, WARDEN_BOW);
		});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
			output.insertAfter(Items.GRINDSTONE, SIPHONING_TABLE);
			output.insertAfter(Items.CRAFTING_TABLE, DECRAFTING_TABLE);
			output.insertAfter(Items.COMPOSTER, SCULK_DIGESTER);
			output.insertAfter(Items.PIGLIN_HEAD, WARDEN_SKULL);
		});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register(output -> {
			output.insertAfter(Items.BLUE_ICE, FROZEN_CACHE);
			output.insertAfter(Items.SEA_PICKLE, PEARL_CLAM);
			output.insertAfter(Items.ANCIENT_DEBRIS, ROSITE_ORE); // 12-20 Lonzi: Rosite in creative too
		});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(output -> output.insertAfter(Items.HONEY_BOTTLE, SPORE_HONEY));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register(output -> {
			output.insertAfter(Items.ECHO_SHARD, FROZEN_ECHO_SHARD, WARDEN_HEART, VOID_SHARD, ANCIENT_FLINT, ROSITE);
			output.insertAfter(Items.NAUTILUS_SHELL, PEARL, PEARL_CHUNK);
			output.insertAfter(Items.AMETHYST_SHARD, AMBER);
			output.insertAfter(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, WARDEN_UPGRADE_SMITHING_TEMPLATE);
			output.insertAfter(Items.WARD_ARMOR_TRIM_SMITHING_TEMPLATE, SCULK_ARMOR_TRIM_SMITHING_TEMPLATE);
		});
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS).register(output -> output.insertAfter(Items.GOLD_BLOCK, AMBER_BLOCK));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.REDSTONE_BLOCKS).register(output -> output.insertAfter(Items.CRAFTER, AUTODECRAFTER));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(output -> output.insertAfter(Items.SALMON_SPAWN_EGG, SCULK_COLOSSUS_SPAWN_EGG, SCULK_TYRANT_SPAWN_EGG, SCULK_TYRANT_2_SPAWN_EGG, SCULK_TYRANT_3_SPAWN_EGG,
				SCULK_TYRANT_4_SPAWN_EGG, SCULK_TYRANT_5_SPAWN_EGG, SCULK_TYRANT_6_SPAWN_EGG, SCULK_TYRANT_7_SPAWN_EGG,
				SCULK_TYRANT_8_SPAWN_EGG, SCULK_TYRANT_9_SPAWN_EGG, SCULK_TYRANT_10_SPAWN_EGG));
	}

	// The plain Tide Bracelet and one with each charm, as the recipes make them (Rosite is secret - not here).
	private static java.util.List<ItemStack> bracelets() {
		java.util.List<ItemStack> stacks = new java.util.ArrayList<>();
		stacks.add(new ItemStack(TIDE_RING));
		for (sk.kormos.wardenway.accessory.RingCharm charm : sk.kormos.wardenway.accessory.RingCharm.values()) {
			if (charm != sk.kormos.wardenway.accessory.RingCharm.ROSITE) {
				ItemStack charmed = new ItemStack(TIDE_RING);
				charmed.set(ModDataComponents.RING_CHARM, charm.id);
				charmed.set(net.minecraft.core.component.DataComponents.RARITY, Rarity.EPIC);
				stacks.add(charmed);
			}
		}
		return stacks;
	}

}
