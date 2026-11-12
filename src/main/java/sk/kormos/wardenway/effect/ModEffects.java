package sk.kormos.wardenway.effect;

import net.fabricmc.fabric.api.registry.FabricPotionBrewingBuilder;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.item.ModItems;

/**
 * Satiated: fills the food bar when it starts, and while it lasts the food bar doesn't go down (PlayerMixin cancels food exhaustion; healing from
 * a full bar still costs food as usual). The food icons get a golden outline (client HudFoodMixin).
 * Brewing: Thick Potion + Spore Honey = Potion of Satiation (4 min), + Redstone = 20 min (Lonzi).
 */
public final class ModEffects {
	public static final Holder<MobEffect> SATIATED = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, WardenHeart.id("satiated"),
			new SatiatedEffect(MobEffectCategory.BENEFICIAL, 0xF2B230));

	public static final Holder<Potion> SATIATION = Registry.registerForHolder(BuiltInRegistries.POTION, WardenHeart.id("satiation"),
			new Potion("satiation", new MobEffectInstance(SATIATED, 20 * 60 * 4)));
	public static final Holder<Potion> LONG_SATIATION = Registry.registerForHolder(BuiltInRegistries.POTION, WardenHeart.id("long_satiation"),
			new Potion("satiation", new MobEffectInstance(SATIATED, 20 * 60 * 20)));

	private ModEffects() {
	}

	// The effect does nothing per tick - what it changes lives in the mixins. It starts with a full food bar (v1.4 Lonzi).
	private static final class SatiatedEffect extends MobEffect {
		private SatiatedEffect(final MobEffectCategory category, final int color) {
			super(category, color);
		}

		@Override
		public void onEffectAdded(final LivingEntity mob, final int amplifier) {
			super.onEffectAdded(mob, amplifier);
			if (mob instanceof Player player) {
				player.getFoodData().setFoodLevel(20);
			}
		}
	}

	public static void initialize() {
		FabricPotionBrewingBuilder.BUILD.register(builder -> {
			builder.addMix(Potions.THICK, ModItems.SPORE_HONEY, SATIATION);
			builder.addMix(SATIATION, Items.REDSTONE, LONG_SATIATION);
		});
	}
}
