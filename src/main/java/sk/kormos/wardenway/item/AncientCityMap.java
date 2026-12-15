package sk.kormos.wardenway.item;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

import sk.kormos.wardenway.WardenHeart;

/**
 * Lonzi 12-15: a map to the nearest Ancient City (vanilla has maps to mansions, monuments, trial chambers, but not this).
 * Sold by expert cartographers (data: villager_trade/cartographer/4) and a rare reward from trial chamber vaults.
 * The map itself is the loot table wardenheart:items/ancient_city_map; here only its marker and the vault hook.
 */
public final class AncientCityMap {
	// Marker on the map: textures/map/decorations/ancient_city.png (tools/texgen/gen_ancient_city_map.py). The color tints the map item.
	public static final MapDecorationType DECORATION = Registry.register(BuiltInRegistries.MAP_DECORATION_TYPE, WardenHeart.id("ancient_city"),
			new MapDecorationType(WardenHeart.id("ancient_city"), true, 0x0F4F56, true, true));
	private static final ResourceKey<LootTable> MAP = ResourceKey.create(Registries.LOOT_TABLE, WardenHeart.id("items/ancient_city_map"));
	private static final float VAULT_CHANCE = 0.05F;
	private static final float OMINOUS_VAULT_CHANCE = 0.10F;

	private AncientCityMap() {
	}

	public static void register() {
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			if (!source.isBuiltin()) {
				return;
			}
			if (key.equals(BuiltInLootTables.TRIAL_CHAMBERS_REWARD)) {
				table.withPool(mapPool(VAULT_CHANCE));
			} else if (key.equals(BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS)) {
				table.withPool(mapPool(OMINOUS_VAULT_CHANCE));
			}
		});
	}

	private static LootPool.Builder mapPool(final float chance) {
		return LootPool.lootPool().when(LootItemRandomChanceCondition.randomChance(chance)).add(NestedLootTable.lootTableReference(MAP));
	}
}
