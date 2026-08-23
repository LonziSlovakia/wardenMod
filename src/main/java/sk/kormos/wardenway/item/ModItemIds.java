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
}
