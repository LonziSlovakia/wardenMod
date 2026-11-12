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
 *   - Frozen Caches in the top of icebergs (frozen oceans), ice spikes and frozen peaks.
 */
public final class ModWorldgen {
	public static final FrozenCacheFeature FROZEN_CACHE = Registry.register(BuiltInRegistries.FEATURE, WardenHeart.id("frozen_cache"), new FrozenCacheFeature());
	private static final ResourceKey<PlacedFeature> PEARL_CLAM_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, WardenHeart.id("pearl_clam"));
	private static final ResourceKey<PlacedFeature> FROZEN_CACHE_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, WardenHeart.id("frozen_cache"));

	private ModWorldgen() {
	}

	public static void initialize() {
		BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.OCEAN, Biomes.DEEP_OCEAN, Biomes.COLD_OCEAN, Biomes.DEEP_COLD_OCEAN,
				Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN, Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN),
				GenerationStep.Decoration.VEGETAL_DECORATION, PEARL_CLAM_PLACED);
		BiomeModifications.addFeature(BiomeSelectors.includeByKey(Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN, Biomes.ICE_SPIKES, Biomes.FROZEN_PEAKS),
				GenerationStep.Decoration.TOP_LAYER_MODIFICATION, FROZEN_CACHE_PLACED);
	}
}
