package sk.kormos.wardenway.block;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import sk.kormos.wardenway.WardenHeart;

/**
 * The "pofidérna" pocket dimension (roadmap step 10, superseding the earlier Nether placeholder) -
 * a small flat void world made entirely of reinforced_deepslate (data/wardenheart/dimension/
 * pocket.json + dimension_type/pocket.json - both plain datapack files, no custom chunk generator
 * Java needed, matching the project's own "must stay data-driven to be feasible" note). Registered
 * automatically by the game itself once those files exist - nothing to do here beyond declaring
 * the key other classes reference it by.
 */
public class ModDimensions {
	public static final ResourceKey<Level> POCKET = ResourceKey.create(Registries.DIMENSION, WardenHeart.id("pocket"));
}
