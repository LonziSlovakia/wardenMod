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
	public static final ResourceKey<Block> SCULK_DIGESTER = create("sculk_digester");
	public static final ResourceKey<Block> ROSITE_ORE = create("rosite_ore");
	public static final ResourceKey<Block> PEARL_CLAM = create("pearl_clam");
	public static final ResourceKey<Block> FROZEN_CACHE = create("frozen_cache");
	public static final ResourceKey<Block> DECRAFTING_TABLE = create("decrafting_table");
	public static final ResourceKey<Block> AUTODECRAFTER = create("autodecrafter");
	public static final ResourceKey<Block> AMBER_BLOCK = create("amber_block");
	public static final ResourceKey<Block> BRICK_CHEST = create("brick_chest");
}
