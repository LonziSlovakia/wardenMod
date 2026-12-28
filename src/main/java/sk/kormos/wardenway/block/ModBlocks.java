package sk.kormos.wardenway.block;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class ModBlocks {
	public static final Block SIPHONING_TABLE = Registry.register(
			BuiltInRegistries.BLOCK,
			ModBlockIds.SIPHONING_TABLE,
			new SiphoningTableBlock(BlockBehaviour.Properties.of()
					.setId(ModBlockIds.SIPHONING_TABLE)
					.strength(3.5F)
					.requiresCorrectToolForDrops()
					.sound(BlockSoundSets.DEEPSLATE_BRICKS)));

	// Properties mirror vanilla's own Blocks.NETHER_PORTAL registration exactly (verified against
	// decompiled Blocks.java) - noCollision/randomTicks/strength(-1)/lightLevel(11)/GLASS sound
	// are all load-bearing for "feels like a portal", not arbitrary.
	public static final Block ANCIENT_PORTAL = Registry.register(
			BuiltInRegistries.BLOCK,
			ModBlockIds.ANCIENT_PORTAL,
			new AncientPortalBlock(BlockBehaviour.Properties.of()
					.setId(ModBlockIds.ANCIENT_PORTAL)
					.noCollision()
					.randomTicks()
					.strength(-1.0F)
					.sound(BlockSoundSets.GLASS)
					.lightLevel(state -> 11)
					.pushReaction(PushReaction.IMMOVEABLE)));

	// Properties mirror vanilla's skull blocks (strength 1, DESTROY push reaction, noOcclusion since
	// the model is smaller than a full block), plus the BONE_BLOCK sound for a skull-ish clack.
	public static final Block WARDEN_SKULL = Registry.register(
			BuiltInRegistries.BLOCK,
			ModBlockIds.WARDEN_SKULL,
			new WardenSkullBlock(BlockBehaviour.Properties.of()
					.setId(ModBlockIds.WARDEN_SKULL)
					.strength(1.0F)
					.sound(BlockSoundSets.BONE_BLOCK)
					.pushReaction(PushReaction.POPPED)
					.noOcclusion()));

	public static final Block SCULK_DIGESTER = Registry.register(
			BuiltInRegistries.BLOCK,
			ModBlockIds.SCULK_DIGESTER,
			new SculkDigesterBlock(BlockBehaviour.Properties.of()
					.setId(ModBlockIds.SCULK_DIGESTER)
					.strength(0.6F)
					.sound(BlockSoundSets.SCULK)
					.noOcclusion()));

	// Secret pink ore under the Sculk Realm's surface (worldgen: tools/worldgen/gen_sculk_realm.py). See RositeInfusion.
	public static final Block ROSITE_ORE = Registry.register(
			BuiltInRegistries.BLOCK,
			ModBlockIds.ROSITE_ORE,
			new RositeOreBlock(BlockBehaviour.Properties.of()
					.setId(ModBlockIds.ROSITE_ORE)
					.strength(3.0F)
					.requiresCorrectToolForDrops()
					.sound(BlockSoundSets.SCULK)
					.lightLevel(state -> 2)));

	// v1.5: on the ocean floor (worldgen: data/wardenheart/worldgen/placed_feature/pearl_clam.json, ModWorldgen).
	public static final Block PEARL_CLAM = Registry.register(
			BuiltInRegistries.BLOCK,
			ModBlockIds.PEARL_CLAM,
			new PearlClamBlock(BlockBehaviour.Properties.of()
					.setId(ModBlockIds.PEARL_CLAM)
					.strength(1.5F)
					.sound(BlockSoundSets.CALCITE)
					.noOcclusion()
					.lightLevel(state -> state.getValue(PearlClamBlock.HAS_PEARL) ? PearlClamBlock.PEARL_LIGHT : 0)));

	public static final Block FROZEN_CACHE = Registry.register(
			BuiltInRegistries.BLOCK,
			ModBlockIds.FROZEN_CACHE,
			new FrozenCacheBlock(BlockBehaviour.Properties.of()
					.setId(ModBlockIds.FROZEN_CACHE)
					.strength(-1.0F, 3600000.0F) // 12-20 Lonzi: unbreakable like bedrock, melting is the only way in
					.pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE)
					.noOcclusion() // see-through ice, the item inside shows (FrozenCacheRenderer)
					.friction(0.98F)
					.sound(BlockSoundSets.GLASS)
					.pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE)));

	public static final net.minecraft.world.level.block.entity.BlockEntityType<FrozenCacheBlockEntity> FROZEN_CACHE_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE,
			sk.kormos.wardenway.WardenHeart.id("frozen_cache"),
			new net.minecraft.world.level.block.entity.BlockEntityType<>(FrozenCacheBlockEntity::new, java.util.Set.of(FROZEN_CACHE)));

	// 12-21 Lonzi: any crafting recipe backwards (Decrafting). Wood like the crafting table, found in trail ruins.
	public static final Block DECRAFTING_TABLE = Registry.register(
			BuiltInRegistries.BLOCK,
			ModBlockIds.DECRAFTING_TABLE,
			new DecraftingTableBlock(BlockBehaviour.Properties.of()
					.setId(ModBlockIds.DECRAFTING_TABLE)
					.strength(2.5F)
					.sound(BlockSoundSets.WOOD)));

	// The Crafter's properties (iron-ish, needs a pickaxe).
	public static final Block AUTODECRAFTER = Registry.register(
			BuiltInRegistries.BLOCK,
			ModBlockIds.AUTODECRAFTER,
			new AutodecrafterBlock(BlockBehaviour.Properties.of()
					.setId(ModBlockIds.AUTODECRAFTER)
					.strength(1.5F, 3.5F)
					.requiresCorrectToolForDrops()));

	// 12-21 Lonzi: 9 Amber, glows (light 10) - looks between a gold block and a honey block.
	public static final Block AMBER_BLOCK = Registry.register(
			BuiltInRegistries.BLOCK,
			ModBlockIds.AMBER_BLOCK,
			new Block(BlockBehaviour.Properties.of()
					.setId(ModBlockIds.AMBER_BLOCK)
					.strength(3.0F, 6.0F)
					.requiresCorrectToolForDrops()
					.sound(BlockSoundSets.AMETHYST_BLOCK)
					.lightLevel(state -> 10)));

	// 12-28 Lonzi: a chest in bricks where Copper Golems put what fits nowhere else (BrickChestBlock).
	public static final Block BRICK_CHEST = Registry.register(
			BuiltInRegistries.BLOCK,
			ModBlockIds.BRICK_CHEST,
			new BrickChestBlock(BlockBehaviour.Properties.of()
					.setId(ModBlockIds.BRICK_CHEST)
					.mapColor(net.minecraft.world.level.material.MapColor.COLOR_RED)
					.strength(2.5F, 6.0F)
					.sound(BlockSoundSets.MUD_BRICKS)));

	public static final net.minecraft.world.level.block.entity.BlockEntityType<BrickChestBlockEntity> BRICK_CHEST_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE,
			sk.kormos.wardenway.WardenHeart.id("brick_chest"),
			new net.minecraft.world.level.block.entity.BlockEntityType<>(BrickChestBlockEntity::new, java.util.Set.of(BRICK_CHEST)));

	public static final net.minecraft.world.level.block.entity.BlockEntityType<AutodecrafterBlockEntity> AUTODECRAFTER_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE,
			sk.kormos.wardenway.WardenHeart.id("autodecrafter"),
			new net.minecraft.world.level.block.entity.BlockEntityType<>(AutodecrafterBlockEntity::new, java.util.Set.of(AUTODECRAFTER)));

	public static void initialize() {
		// Nothing to do here beyond forcing this class (and SIPHONING_TABLE) to load.
	}
}
