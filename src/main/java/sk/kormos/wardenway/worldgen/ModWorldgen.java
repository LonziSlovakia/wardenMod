package sk.kormos.wardenway.worldgen;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import sk.kormos.wardenway.WardenHeart;

/**
 * v1.5 worldgen in vanilla biomes (the json files are in data/wardenheart/worldgen):
 *   - Pearl Clams on the floor of the oceans that aren't warm (no coral), at least 20 blocks under the surface - so out at sea,
 *     only now and then closer to the shore where it drops deep - and really rare: one try in 240 chunks, about one per sea (v1.5.2 Lonzi: 20x rarer than 12),
 *   - Frozen Caches in the top of icebergs (frozen oceans), ice spikes and frozen peaks (1 try in 7 chunks), under the ice of
 *     frozen rivers (1 in 20), buried in the ground or in a cave wall of the cold biomes (1 in 28) - v1.5.8 Lonzi: a little more than v1.5.7.
 */
public final class ModWorldgen {
	static {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, WardenHeart.id("frozen_cache"), FrozenCacheFeature.ICEBERG_CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, WardenHeart.id("frozen_cache_river"), FrozenCacheFeature.RIVER_CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, WardenHeart.id("frozen_cache_ground"), FrozenCacheFeature.GROUND_CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, WardenHeart.id("frozen_cache_ice_cave"), FrozenCacheFeature.ICE_CAVE_CODEC);
	}
	private static final ResourceKey<PlacedFeature> PEARL_CLAM_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, WardenHeart.id("pearl_clam"));
	private static final ResourceKey<PlacedFeature> FROZEN_CACHE_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, WardenHeart.id("frozen_cache"));
	private static final ResourceKey<PlacedFeature> FROZEN_CACHE_RIVER_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, WardenHeart.id("frozen_cache_river"));
	private static final ResourceKey<PlacedFeature> FROZEN_CACHE_GROUND_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, WardenHeart.id("frozen_cache_ground"));
	private static final ResourceKey<PlacedFeature> FROZEN_CACHE_ICE_CAVE_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, WardenHeart.id("frozen_cache_ice_cave"));

	private ModWorldgen() {
	}

	public static void initialize() {
		BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.OCEAN, Biomes.DEEP_OCEAN, Biomes.COLD_OCEAN, Biomes.DEEP_COLD_OCEAN,
				Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN, Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN),
				GenerationStep.Decoration.VEGETAL_DECORATION, PEARL_CLAM_PLACED);
		BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN, Biomes.ICE_SPIKES, Biomes.FROZEN_PEAKS),
				GenerationStep.Decoration.TOP_LAYER_MODIFICATION, FROZEN_CACHE_PLACED);
		BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.FROZEN_RIVER), GenerationStep.Decoration.TOP_LAYER_MODIFICATION, FROZEN_CACHE_RIVER_PLACED);
		BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.SNOWY_PLAINS, Biomes.SNOWY_TAIGA, Biomes.SNOWY_SLOPES, Biomes.GROVE, Biomes.ICE_SPIKES,
				Biomes.FROZEN_PEAKS, Biomes.JAGGED_PEAKS, Biomes.SNOWY_BEACH), GenerationStep.Decoration.TOP_LAYER_MODIFICATION, FROZEN_CACHE_GROUND_PLACED);
		// 26.4 ice caves (Lonzi): as often as in ice spikes, a quarter less - ice spikes get 1/7 + 1/28 = 0.179 tries a chunk, here 0.134
		BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.ICE_CAVES), GenerationStep.Decoration.UNDERGROUND_DECORATION, FROZEN_CACHE_ICE_CAVE_PLACED);
	}
}
