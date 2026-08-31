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

/**
 * Registers the passive warden armor effects that aren't a real enchantment or vanilla
 * mechanism, so they need their own hooks:
 *   - boots: full fall damage immunity
 *   - chestplate: custom thorns-style retaliation (75% chance, 2-6 damage)
 *   - helmet: water breathing + night vision while it's dark, refreshed every server tick
 * Sprint-without-hunger (leggings) and the sculk-silence set bonus live in PlayerMixin instead,
 * since those hook methods aren't exposed as Fabric API events.
 */
public class WardenArmorEffects {
	private static final int EFFECT_DURATION_TICKS = 220;
	private static final int DARK_LIGHT_LEVEL_THRESHOLD = 8;
	private static final float THORNS_CHANCE = 0.75F;
	private static final int THORNS_MIN_DAMAGE = 2;
	private static final int THORNS_MAX_DAMAGE = 6;

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (source.is(DamageTypes.FALL) && entity.getItemBySlot(EquipmentSlot.FEET).getItem() == ModItems.WARDEN_BOOTS) {
				return false;
			}

			return true;
		});

		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamageTaken, damageTaken, blocked) -> {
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
				if (player.getItemBySlot(EquipmentSlot.HEAD).getItem() != ModItems.WARDEN_HELMET) {
					continue;
				}

				player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, EFFECT_DURATION_TICKS, 0, true, false));
				if (player.level().getMaxLocalRawBrightness(player.blockPosition()) < DARK_LIGHT_LEVEL_THRESHOLD) {
					player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, EFFECT_DURATION_TICKS, 0, true, false));
				}
			}
		});
	}
}
