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
 *   - Frozen Caches (12-20 Lonzi) in icebergs of frozen oceans 1 try in 10 chunks, ice spikes 1 in 20 (half - the biome is big and
 *     common), frozen peaks 1 in 5 (double - he never met one there), under the ice of frozen rivers 1 in 25, buried in the ground or
 *     in a cave wall of the cold biomes 1 in 30 (ice spikes 1 in 60, frozen peaks 1 in 15), 26.4 ice caves 0.134 a chunk.
 */
public final class ModWorldgen {
	static {
		Registry.register(BuiltInRegistries.FEATURE_TYPE, WardenHeart.id("frozen_cache"), FrozenCacheFeature.ICEBERG_CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, WardenHeart.id("frozen_cache_river"), FrozenCacheFeature.RIVER_CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, WardenHeart.id("frozen_cache_ground"), FrozenCacheFeature.GROUND_CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, WardenHeart.id("frozen_cache_ice_cave"), FrozenCacheFeature.ICE_CAVE_CODEC);
		Registry.register(BuiltInRegistries.FEATURE_TYPE, WardenHeart.id("frozen_cache_peak"), FrozenCacheFeature.PEAK_CODEC);
	}
	private static final ResourceKey<PlacedFeature> PEARL_CLAM_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, WardenHeart.id("pearl_clam"));
	private static final ResourceKey<PlacedFeature> FROZEN_CACHE_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, WardenHeart.id("frozen_cache"));
	private static final ResourceKey<PlacedFeature> FROZEN_CACHE_SPIKES_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, WardenHeart.id("frozen_cache_spikes"));
	private static final ResourceKey<PlacedFeature> FROZEN_CACHE_PEAK_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, WardenHeart.id("frozen_cache_peak"));
	private static final ResourceKey<PlacedFeature> FROZEN_CACHE_GROUND_SPIKES_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, WardenHeart.id("frozen_cache_ground_spikes"));
	private static final ResourceKey<PlacedFeature> FROZEN_CACHE_GROUND_PEAK_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, WardenHeart.id("frozen_cache_ground_peak"));
	private static final ResourceKey<PlacedFeature> FROZEN_CACHE_RIVER_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, WardenHeart.id("frozen_cache_river"));
	private static final ResourceKey<PlacedFeature> FROZEN_CACHE_GROUND_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, WardenHeart.id("frozen_cache_ground"));
	private static final ResourceKey<PlacedFeature> FROZEN_CACHE_ICE_CAVE_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, WardenHeart.id("frozen_cache_ice_cave"));

	private ModWorldgen() {
	}

	public static void initialize() {
		BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.OCEAN, Biomes.DEEP_OCEAN, Biomes.COLD_OCEAN, Biomes.DEEP_COLD_OCEAN,
				Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN, Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN),
				GenerationStep.Decoration.VEGETAL_DECORATION, PEARL_CLAM_PLACED);
		BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN),
				GenerationStep.Decoration.TOP_LAYER_MODIFICATION, FROZEN_CACHE_PLACED);
		BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.ICE_SPIKES), GenerationStep.Decoration.TOP_LAYER_MODIFICATION, FROZEN_CACHE_SPIKES_PLACED);
		BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.FROZEN_PEAKS), GenerationStep.Decoration.TOP_LAYER_MODIFICATION, FROZEN_CACHE_PEAK_PLACED);
		BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.FROZEN_RIVER), GenerationStep.Decoration.TOP_LAYER_MODIFICATION, FROZEN_CACHE_RIVER_PLACED);
		BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.SNOWY_PLAINS, Biomes.SNOWY_TAIGA, Biomes.SNOWY_SLOPES, Biomes.GROVE,
				Biomes.JAGGED_PEAKS, Biomes.SNOWY_BEACH), GenerationStep.Decoration.TOP_LAYER_MODIFICATION, FROZEN_CACHE_GROUND_PLACED);
		BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.ICE_SPIKES), GenerationStep.Decoration.TOP_LAYER_MODIFICATION, FROZEN_CACHE_GROUND_SPIKES_PLACED);
		BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.FROZEN_PEAKS), GenerationStep.Decoration.TOP_LAYER_MODIFICATION, FROZEN_CACHE_GROUND_PEAK_PLACED);
		// 26.4 ice caves (Lonzi 12-20: 13.4 % is fine)
		BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.ICE_CAVES), GenerationStep.Decoration.UNDERGROUND_DECORATION, FROZEN_CACHE_ICE_CAVE_PLACED);
	}
}
