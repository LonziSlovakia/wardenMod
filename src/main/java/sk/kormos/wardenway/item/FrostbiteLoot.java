package sk.kormos.wardenway.item;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;

import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemKilledByPlayerCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

/**
 * 26.4's Frostbite (the cold zombie) drops a Frozen Echo Shard 2 % of the time (Lonzi) - only when a player killed it,
 * like vanilla's rare zombie drops. Added as an extra pool to vanilla's loot table, so vanilla's own drops stay as they are.
 */
public final class FrostbiteLoot {
	public static final float CHANCE = 0.02F;

	private FrostbiteLoot() {
	}

	public static void register() {
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			if (EntityTypes.FROSTBITE.getDefaultLootTable().filter(key::equals).isPresent()) {
				table.withPool(LootPool.lootPool()
						.add(LootItem.lootTableItem(ModItems.FROZEN_ECHO_SHARD))
						.when(LootItemKilledByPlayerCondition.killedByPlayer())
						.when(LootItemRandomChanceCondition.randomChance(CHANCE)));
			}
		});
	}
}
