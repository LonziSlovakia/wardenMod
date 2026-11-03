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
	public static final ResourceKey<Item> VOID_SHARD = create("void_shard");
	public static final ResourceKey<Item> ANCIENT_FLINT = create("ancient_flint");
	public static final ResourceKey<Item> RESONANT_IGNITER = create("resonant_igniter");
	public static final ResourceKey<Item> WARDEN_SKULL = create("warden_skull");
}
