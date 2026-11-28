package sk.kormos.wardenway.item;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.block.Block;

import sk.kormos.wardenway.WardenHeart;

public class ModToolMaterials {
	// Required field on the ToolMaterial record, but functionally irrelevant for us: vanilla
	// Item Tool components (including which blocks each vanilla tier "denies drops" on) are
	// baked once at game bootstrap, before any datapack/mod data loads - so datapack additions
	// to e.g. incorrect_for_netherite_tool.json can NOT retroactively change already-registered
	// vanilla items (confirmed in-game: diamond/netherite pickaxes still dropped
	// reinforced_deepslate even with that tag override in place). The actual "only warden
	// pickaxe gets the drop" gate lives in the reinforced_deepslate loot table instead, via a
	// minecraft:match_tool condition, which evaluates live against the held item at break time
	// and isn't subject to this bootstrap-baking problem. An empty tag (26.4 needs the file - a missing tag is an error now).
	public static final TagKey<Block> INCORRECT_FOR_WARDEN_TOOL =
			TagKey.create(Registries.BLOCK, WardenHeart.id("incorrect_for_warden_tool"));

	public static final TagKey<Item> WARDEN_REPAIR_MATERIALS =
			TagKey.create(Registries.ITEM, WardenHeart.id("warden_repair_materials"));

	// Reference (vanilla NETHERITE): durability 2031, speed 9.0, attackDamageBonus 4.0, enchantmentValue 15.
	// durability below is mostly moot - warden tools also get the UNBREAKABLE data component at
	// registration (see ModItems), so they never actually lose durability - but ToolMaterial
	// still requires a positive int here, so it's set to a big number for consistency's sake.
	// speed is my own pick (netherite 9.0 + 1 = "a bit faster", per request). attackDamageBonus
	// is netherite 4.0 + 1 = 5.0 (was +2, reduced - user only wanted the sword's own total damage
	// pinned to 9, and this field is shared across the whole material, so every tool now gets a
	// uniform +1 over netherite instead of +2). enchantmentValue set to 19 (above netherite's 15,
	// below gold's 22) - user's call.
	public static final ToolMaterial WARDEN = new ToolMaterial(
			INCORRECT_FOR_WARDEN_TOOL,
			6093,
			10.0F,
			5.0F,
			19,
			WARDEN_REPAIR_MATERIALS
	);
}
