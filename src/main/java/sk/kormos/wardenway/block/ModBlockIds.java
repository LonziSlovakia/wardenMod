package sk.kormos.wardenway.block;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;

import sk.kormos.wardenway.WardenHeart;

public class ModBlockIds {
	public static ResourceKey<Block> create(String name) {
		return ResourceKey.create(Registries.BLOCK,
				Identifier.fromNamespaceAndPath(WardenHeart.MOD_ID, name));
	}

	public static final ResourceKey<Block> SIPHONING_TABLE = create("siphoning_table");
	public static final ResourceKey<Block> ANCIENT_PORTAL = create("ancient_portal");
	public static final ResourceKey<Block> WARDEN_SKULL = create("warden_skull");
}
