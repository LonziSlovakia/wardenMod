package sk.kormos.wardenway.item;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

import sk.kormos.wardenway.WardenHeart;

public class ModItemIds {
	public static ResourceKey<Item> create(String name) {
		return ResourceKey.create(Registries.ITEM,
				Identifier.fromNamespaceAndPath(WardenHeart.MOD_ID, name));
	}

	public static final ResourceKey<Item> WARDEN_HEART = create("warden_heart");
	public static final ResourceKey<Item> SIPHONING_TABLE = create("siphoning_table");
	public static final ResourceKey<Item> SCULK_DIGESTER = create("sculk_digester");
	public static final ResourceKey<Item> ROSITE_ORE = create("rosite_ore");
	public static final ResourceKey<Item> ROSITE = create("rosite");
	public static final ResourceKey<Item> WARDEN_PICKAXE = create("warden_pickaxe");
	public static final ResourceKey<Item> WARDEN_UPGRADE_SMITHING_TEMPLATE = create("warden_upgrade_smithing_template");
	public static final ResourceKey<Item> WARDEN_AXE = create("warden_axe");
	public static final ResourceKey<Item> WARDEN_SWORD = create("warden_sword");
	public static final ResourceKey<Item> WARDEN_SHOVEL = create("warden_shovel");
	public static final ResourceKey<Item> WARDEN_HOE = create("warden_hoe");
	public static final ResourceKey<Item> WARDEN_BOW = create("warden_bow");
	public static final ResourceKey<Item> WARDEN_HELMET = create("warden_helmet");
	public static final ResourceKey<Item> WARDEN_CHESTPLATE = create("warden_chestplate");
	public static final ResourceKey<Item> WARDEN_LEGGINGS = create("warden_leggings");
	public static final ResourceKey<Item> WARDEN_BOOTS = create("warden_boots");
	public static final ResourceKey<Item> WARDEN_SPEAR = create("warden_spear");
	public static final ResourceKey<Item> ECHO_SHEARS = create("echo_shears");
	public static final ResourceKey<Item> CLAW = create("claw");
	public static final ResourceKey<Item> DOUBLE_CLAW = create("double_claw");
	public static final ResourceKey<Item> BUILDER_WAND = create("builder_wand");
	public static final ResourceKey<Item> STAFF = create("staff");
	public static final ResourceKey<Item> WARDEN_HORN = create("warden_horn");
	public static final ResourceKey<Item> TUFF_MASON = create("tuff_mason");
	public static final ResourceKey<Item> MASON_PLAN = create("mason_plan");
	public static final ResourceKey<Item> SCULK_WISP = create("sculk_wisp");
	public static final ResourceKey<Item> SCULK_WISP_BUCKET = create("sculk_wisp_bucket");
	public static final ResourceKey<Item> SCULK_COLOSSUS_SPAWN_EGG = create("sculk_colossus_spawn_egg");
	public static final ResourceKey<Item> SCULK_TYRANT_SPAWN_EGG = create("sculk_tyrant_spawn_egg");
	public static final ResourceKey<Item> SCULK_TYRANT_2_SPAWN_EGG = create("sculk_tyrant_2_spawn_egg");
	public static final ResourceKey<Item> SCULK_TYRANT_3_SPAWN_EGG = create("sculk_tyrant_3_spawn_egg");
	public static final ResourceKey<Item> SCULK_TYRANT_4_SPAWN_EGG = create("sculk_tyrant_4_spawn_egg");
	public static final ResourceKey<Item> SCULK_TYRANT_5_SPAWN_EGG = create("sculk_tyrant_5_spawn_egg");
	public static final ResourceKey<Item> SCULK_TYRANT_8_SPAWN_EGG = create("sculk_tyrant_8_spawn_egg");
	public static final ResourceKey<Item> SCULK_TYRANT_6_SPAWN_EGG = create("sculk_tyrant_6_spawn_egg");
	public static final ResourceKey<Item> SCULK_TYRANT_7_SPAWN_EGG = create("sculk_tyrant_7_spawn_egg");
	public static final ResourceKey<Item> SCULK_TYRANT_10_SPAWN_EGG = create("sculk_tyrant_10_spawn_egg");
	public static final ResourceKey<Item> SCULK_TYRANT_9_SPAWN_EGG = create("sculk_tyrant_9_spawn_egg");
	public static final ResourceKey<Item> SCULK_ARMOR_TRIM_SMITHING_TEMPLATE = create("sculk_armor_trim_smithing_template");
	public static final ResourceKey<Item> VOID_SHARD = create("void_shard");
	public static final ResourceKey<Item> ANCIENT_FLINT = create("ancient_flint");
	public static final ResourceKey<Item> RESONANT_IGNITER = create("resonant_igniter");
	public static final ResourceKey<Item> WARDEN_SKULL = create("warden_skull");
	public static final ResourceKey<Item> ECHO_PEARL = create("echo_pearl");
	public static final ResourceKey<Item> SPORE_HONEY = create("spore_honey");
	public static final ResourceKey<Item> FROZEN_ECHO_SHARD = create("frozen_echo_shard");
	public static final ResourceKey<Item> CLOUD_BOOTS = create("cloud_boots");
	public static final ResourceKey<Item> PEARL = create("pearl");
	public static final ResourceKey<Item> AMBER = create("amber");
	public static final ResourceKey<Item> DECRAFTING_TABLE = create("decrafting_table");
	public static final ResourceKey<Item> AUTODECRAFTER = create("autodecrafter");
	public static final ResourceKey<Item> AMBER_BLOCK = create("amber_block");
	public static final ResourceKey<Item> PEARL_CHUNK = create("pearl_chunk");
	public static final ResourceKey<Item> TIDE_RING = create("tide_ring");
	public static final ResourceKey<Item> LANTERN_GEM = create("lantern_gem");
	public static final ResourceKey<Item> PEARL_CLAM = create("pearl_clam");
	public static final ResourceKey<Item> FROZEN_CACHE = create("frozen_cache");
}
