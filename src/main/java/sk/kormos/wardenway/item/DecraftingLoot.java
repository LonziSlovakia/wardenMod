package sk.kormos.wardenway.item;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

/**
 * 12-21 Lonzi (decided 12-15): the Decrafting Table is buried in trail ruins. One more find in their rare suspicious gravel,
 * as likely as each of vanilla's 12 (sherds, trims, the Relic disc) - 1 in 13 per brushed rare gravel, so roughly every
 * 5th ruin has one. Added into vanilla's only pool: a brushed block gives exactly one item.
 * 12-21 Lonzi: the abandoned camp's tent chest has exactly one Amber 80 % of the time (own pool, 1 roll), and "kopec gunpowderu"
 * 3-14 in the camp's and the igloo's chest (one chest each).
 * 12-27 Lonzi: Amber also in jungle temple (up to 16), desert pyramid (up to 5) and pillager outpost chests (up to 3), every
 * chest half the time, 1 to the max.
 */
public final class DecraftingLoot {
	public static final ResourceKey<LootTable> TRAIL_RUINS_RARE =
			ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace("archaeology/trail_ruins_rare"));
	public static final ResourceKey<LootTable> CAMP_CHEST =
			ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace("chests/abandoned_camp_common_chest"));
	public static final ResourceKey<LootTable> IGLOO_CHEST =
			ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace("chests/igloo_chest"));
	private static final float CAMP_AMBER_CHANCE = 0.8F;
	private static final float TEMPLE_AMBER_CHANCE = 0.5F;
	private static final java.util.Map<ResourceKey<LootTable>, Integer> AMBER_MAX = java.util.Map.of(
			chest("jungle_temple"), 16, chest("desert_pyramid"), 5, chest("pillager_outpost"), 3);

	private static ResourceKey<LootTable> chest(final String name) {
		return ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace("chests/" + name));
	}

	private DecraftingLoot() {
	}

	public static void register() {
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			if (key.equals(TRAIL_RUINS_RARE)) {
				table.modifyPools(pool -> pool.add(LootItem.lootTableItem(ModItems.DECRAFTING_TABLE)));
			}
			if (key.equals(CAMP_CHEST)) {
				table.withPool(LootPool.lootPool().add(LootItem.lootTableItem(ModItems.AMBER))
						.when(LootItemRandomChanceCondition.randomChance(CAMP_AMBER_CHANCE)));
			}
			Integer amberMax = AMBER_MAX.get(key);
			if (amberMax != null) {
				table.withPool(LootPool.lootPool().add(LootItem.lootTableItem(ModItems.AMBER)
						.apply(SetItemCountFunction.setCount(ContextIntProviders.between(1, amberMax))))
						.when(LootItemRandomChanceCondition.randomChance(TEMPLE_AMBER_CHANCE)));
			}
			if (key.equals(CAMP_CHEST) || key.equals(IGLOO_CHEST)) {
				table.withPool(LootPool.lootPool().add(LootItem.lootTableItem(Items.GUNPOWDER)
						.apply(SetItemCountFunction.setCount(ContextIntProviders.between(3, 14)))));
			}
		});
	}
}
