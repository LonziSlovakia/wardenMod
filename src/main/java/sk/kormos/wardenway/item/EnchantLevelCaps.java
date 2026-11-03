package sk.kormos.wardenway.item;

import java.util.Map;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Raised enchantment level caps - the one shared table. Used by the anvil (AnvilMenuMixin, combining
 * up to these levels) and the /enchant command (EnchantCommandMixin, so it stops reporting vanilla's
 * old caps). Deliberately NOT the enchantments' own data-driven max_level: the enchanting table reads
 * that too and would start rolling these levels directly (see AnvilMenuMixin's class comment).
 */
public class EnchantLevelCaps {
	private static final Map<ResourceKey<Enchantment>, Integer> RAISED_MAX_LEVELS = Map.of(
			Enchantments.FORTUNE, 5,
			Enchantments.UNBREAKING, 5,
			Enchantments.EFFICIENCY, 7,
			Enchantments.SHARPNESS, 8,
			Enchantments.PROTECTION, 6,
			Enchantments.BLAST_PROTECTION, 6,
			Enchantments.FIRE_PROTECTION, 6,
			Enchantments.PROJECTILE_PROTECTION, 6,
			Enchantments.THORNS, 5
	);

	// Raised cap for this enchantment, or vanillaMax when it isn't one of the raised ones.
	public static int maxLevel(final Holder<Enchantment> enchantment, final int vanillaMax) {
		for (Map.Entry<ResourceKey<Enchantment>, Integer> entry : RAISED_MAX_LEVELS.entrySet()) {
			if (enchantment.is(entry.getKey())) {
				return entry.getValue();
			}
		}

		return vanillaMax;
	}
}
