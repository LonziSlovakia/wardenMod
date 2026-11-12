package sk.kormos.wardenway.item;

import java.util.List;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import sk.kormos.wardenway.block.PocketDimensionBoss;
import sk.kormos.wardenway.entity.SculkColossus;

/**
 * Warden Horn (v1.2): blowing it freezes every hostile mob within RADIUS on the spot for 2.5 seconds -
 * they shake and spark (see WardenStun). Bosses (Ender Dragon, Wither, the Realm's Warden boss) ignore
 * it, otherwise it would trivialise the fights. Reusable, COOLDOWN_TICKS between blows.
 */
public class WardenHornItem extends Item {
	private static final double RADIUS = 16.0;
	private static final int STUN_TICKS = 50; // 2.5 s
	private static final int COOLDOWN_TICKS = 20 * 20;
	private static final int USE_TICKS = 30;
	private static final int RING_COUNT = 4;
	private static final int RING_POINTS = 24;

	public WardenHornItem(final Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		player.startUsingItem(hand);
		player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
		if (level instanceof ServerLevel serverLevel) {
			blow(serverLevel, player);
		}
		return InteractionResult.CONSUME;
	}

	@Override
	public int getUseDuration(final ItemStack stack, final LivingEntity user) {
		return USE_TICKS;
	}

	@Override
	public ItemUseAnimation getUseAnimation(final ItemStack stack) {
		return ItemUseAnimation.TOOT_HORN;
	}

	private static void blow(final ServerLevel level, final Player player) {
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(6).value(), SoundSource.PLAYERS, 4.0F, 0.7F);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.5F, 1.3F);
		spawnRings(level, player);

		AABB area = player.getBoundingBox().inflate(RADIUS);
		List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area, WardenHornItem::canBeStunned);
		for (LivingEntity target : targets) {
			if (target.distanceToSqr(player) <= RADIUS * RADIUS) {
				WardenStun.apply(target, STUN_TICKS);
			}
		}
	}

	public static boolean canBeStunned(final LivingEntity entity) {
		return entity instanceof Enemy
				&& !(entity instanceof EnderDragon)
				&& !(entity instanceof WitherBoss)
				&& !(entity instanceof SculkColossus)
				&& !entity.getUUID().equals(PocketDimensionBoss.getBossId());
	}

	// Rings of sculk particles spreading out to the horn's reach.
	private static void spawnRings(final ServerLevel level, final Player player) {
		level.sendParticles(ParticleTypes.SONIC_BOOM, player.getX(), player.getY() + 1.0, player.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
		for (int ring = 1; ring <= RING_COUNT; ring++) {
			double radius = RADIUS * ring / RING_COUNT;
			for (int i = 0; i < RING_POINTS * ring; i++) {
				double angle = Math.PI * 2.0 * i / (RING_POINTS * ring);
				level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, player.getX() + Math.cos(angle) * radius, player.getY() + 0.6,
						player.getZ() + Math.sin(angle) * radius, 1, 0.0, 0.1, 0.0, 0.0);
			}
		}
	}
}
