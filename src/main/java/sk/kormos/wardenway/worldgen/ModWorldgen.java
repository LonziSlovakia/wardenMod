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
 *   - Frozen Caches in the top of icebergs (frozen oceans), ice spikes and frozen peaks (1 try in 8 chunks, was 5), under the ice of
 *     frozen rivers (1 in 32 - about one or two a river, v1.5.7), buried in the ground or in a cave wall of the cold biomes (1 in 40) - v1.5.6 Lonzi.
 */
public final class ModWorldgen {
	public static final FrozenCacheFeature FROZEN_CACHE = Registry.register(BuiltInRegistries.FEATURE, WardenHeart.id("frozen_cache"), new FrozenCacheFeature(FrozenCacheFeature.Kind.ICEBERG));
	public static final FrozenCacheFeature FROZEN_CACHE_RIVER = Registry.register(BuiltInRegistries.FEATURE, WardenHeart.id("frozen_cache_river"), new FrozenCacheFeature(FrozenCacheFeature.Kind.RIVER));
	public static final FrozenCacheFeature FROZEN_CACHE_GROUND = Registry.register(BuiltInRegistries.FEATURE, WardenHeart.id("frozen_cache_ground"), new FrozenCacheFeature(FrozenCacheFeature.Kind.GROUND));
	private static final ResourceKey<PlacedFeature> PEARL_CLAM_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, WardenHeart.id("pearl_clam"));
	private static final ResourceKey<PlacedFeature> FROZEN_CACHE_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, WardenHeart.id("frozen_cache"));
	private static final ResourceKey<PlacedFeature> FROZEN_CACHE_RIVER_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, WardenHeart.id("frozen_cache_river"));
	private static final ResourceKey<PlacedFeature> FROZEN_CACHE_GROUND_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, WardenHeart.id("frozen_cache_ground"));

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
	}
}
