package sk.kormos.wardenway.item;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

/**
 * Registers the passive warden armor effects that aren't a real enchantment or vanilla
 * mechanism, so they need their own hooks:
 *   - boots: full fall damage immunity
 *   - chestplate: custom thorns-style retaliation (75% chance, 2-6 damage)
 *   - helmet (or Warden Skull): water breathing + night vision, always on, refreshed every server tick (night vision
 *     used to be dark-only, but with torches now scattered around the pocket dimension boss arena
 *     for atmosphere/farming, that made it flicker in and out near them - the user's own follow-up
 *     asked for it to just stay on unconditionally instead, matching water breathing)
 * Sprint-without-hunger (leggings) and the full-set bonuses (sculk-silence, Darkness immunity)
 * live in EntityMixin/LivingEntityMixin instead, since those hook methods (dampensVibrations,
 * canBeAffected) aren't exposed as Fabric API events - hasFullSet() below is the one shared
 * "is this entity wearing the complete set" check both of those Mixins call into.
 */
public class WardenArmorEffects {
	private static final int EFFECT_DURATION_TICKS = 220;
	private static final int REFRESH_BELOW = 210; // margin: a LAN client gets the refresh a tick or two later
	private static final float THORNS_CHANCE = 0.75F;
	private static final int THORNS_MIN_DAMAGE = 2;
	private static final int THORNS_MAX_DAMAGE = 6;

	// The Warden Skull is a full helmet equivalent (same effects, counts toward the set).
	public static boolean isWardenHelmet(final Item item) {
		return item == ModItems.WARDEN_HELMET || item == ModItems.WARDEN_SKULL;
	}

	public static boolean hasFullSet(final LivingEntity entity) {
		return isWardenHelmet(entity.getItemBySlot(EquipmentSlot.HEAD).getItem())
				&& entity.getItemBySlot(EquipmentSlot.CHEST).getItem() == ModItems.WARDEN_CHESTPLATE
				&& entity.getItemBySlot(EquipmentSlot.LEGS).getItem() == ModItems.WARDEN_LEGGINGS
				&& entity.getItemBySlot(EquipmentSlot.FEET).getItem() == ModItems.WARDEN_BOOTS;
	}

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, _) ->
				!(source.is(DamageTypes.FALL) && entity.getItemBySlot(EquipmentSlot.FEET).getItem() == ModItems.WARDEN_BOOTS));

		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, _, _, blocked) -> {
			if (blocked || entity.getItemBySlot(EquipmentSlot.CHEST).getItem() != ModItems.WARDEN_CHESTPLATE) {
				return;
			}

			Entity attackerEntity = source.getEntity();
			if (!(attackerEntity instanceof LivingEntity attacker) || !(attacker.level() instanceof ServerLevel serverLevel)) {
				return;
			}

			if (entity.getRandom().nextFloat() >= THORNS_CHANCE) {
				return;
			}

			float reflected = THORNS_MIN_DAMAGE + entity.getRandom().nextInt(THORNS_MAX_DAMAGE - THORNS_MIN_DAMAGE + 1);
			attacker.hurtServer(serverLevel, attacker.damageSources().generic(), reflected);
		});

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				if (!isWardenHelmet(player.getItemBySlot(EquipmentSlot.HEAD).getItem())) {
					continue;
				}

				refresh(player, MobEffects.WATER_BREATHING);
				refresh(player, MobEffects.NIGHT_VISION);
			}
		});
	}

	// Performance (2026-11-27): re-adding the effects every tick sent the client an update every tick. Now only when
	// fewer than REFRESH_BELOW ticks are left - still always above 200, where night vision would start to flicker.
	private static void refresh(final ServerPlayer player, final net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect) {
		MobEffectInstance current = player.getEffect(effect);
		if (current == null || current.getDuration() <= REFRESH_BELOW) {
			player.addEffect(new MobEffectInstance(effect, EFFECT_DURATION_TICKS, 0, true, false));
		}
	}
}
