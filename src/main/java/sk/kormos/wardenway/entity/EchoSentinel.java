package sk.kormos.wardenway.entity;

import java.util.Comparator;
import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import sk.kormos.wardenway.block.PocketDimensionBoss;

/**
 * Echo Sentinel: a guard that never moves. Built like a golem - a player puts a Sculk Sensor on top of a
 * Sculk Catalyst (tryBuild, called from BlockItemMixin; only a player's placement counts, so Ancient Cities
 * don't build them by themselves). Its eyes open dark blue when a hostile mob comes within RANGE (a cube,
 * like the shrines) and every ATTACK_TICKS it hurts the nearest one for a tenth of its health from afar -
 * no beam, no projectile. Friendly mobs and bosses are never touched.
 */
public class EchoSentinel extends Mob {
	public static final int ASLEEP = 0;
	public static final int WATCHING = 1;
	public static final int STRIKING = 2;

	private static final double RANGE = 25.0; // v1.5 Lonzi (was 30)
	// v1.5: Sentinels within CROWD_RANGE of each other share the work. With n of them each strikes n^0.25 times less often
	// and n^0.25 times weaker, so a crowd hits like sqrt(n) Sentinels (4 = 2, 9 = 3, 16 = 4), not like n of them.
	private static final double CROWD_RANGE = 25.0;
	private static final int ATTACK_TICKS = 60;
	private static final int SCAN_TICKS = 10;
	private static final int FLASH_TICKS = 12;
	private static final float DAMAGE_SHARE = 0.1F;
	private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(EchoSentinel.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DATA_CROWD = SynchedEntityData.defineId(EchoSentinel.class, EntityDataSerializers.INT); // how many share the work, 1 = alone

	private static final int MAX_HEAD_TURN = 130;

	private @Nullable LivingEntity watched;
	private int attackCooldown = ATTACK_TICKS;
	private int flashTicks;

	public EchoSentinel(final EntityType<? extends EchoSentinel> type, final Level level) {
		super(type, level);
		this.setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 60.0)
				.add(Attributes.MOVEMENT_SPEED, 0.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
	}

	// A Sculk Sensor was just placed by a player: if it stands on a Sculk Catalyst, both become a Sentinel.
	public static void tryBuild(final ServerLevel level, final BlockPos sensor, final Player builder) {
		BlockPos catalyst = sensor.below();
		if (!level.getBlockState(sensor).is(Blocks.SCULK_SENSOR) || !level.getBlockState(catalyst).is(Blocks.SCULK_CATALYST)) {
			return;
		}

		EchoSentinel sentinel = ModEntities.ECHO_SENTINEL.create(level, EntitySpawnReason.TRIGGERED);
		if (sentinel == null) {
			return;
		}

		level.removeBlock(sensor, false);
		level.removeBlock(catalyst, false);
		float facing = builder.getYRot() + 180.0F; // looks at whoever built it
		sentinel.snapTo(catalyst.getX() + 0.5, catalyst.getY(), catalyst.getZ() + 0.5, facing, 0.0F);
		sentinel.setYBodyRot(facing);
		sentinel.setYHeadRot(facing);
		level.addFreshEntity(sentinel);
		level.playSound(null, catalyst, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.BLOCKS, 1.5F, 0.6F);
		level.sendParticles(ParticleTypes.SCULK_SOUL, catalyst.getX() + 0.5, catalyst.getY() + 1.0, catalyst.getZ() + 0.5, 30, 0.4, 0.8, 0.4, 0.04);
	}

	public int getState() {
		return this.entityData.get(DATA_STATE);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(DATA_STATE, ASLEEP);
		entityData.define(DATA_CROWD, 1);
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.tickCount % SCAN_TICKS == 0) {
			this.watched = findNearestEnemy(level);
			this.entityData.set(DATA_CROWD, level.getEntitiesOfClass(EchoSentinel.class, this.getBoundingBox().inflate(CROWD_RANGE), EchoSentinel::isAlive).size());
		}
		if (this.watched != null) {
			this.getLookControl().setLookAt(this.watched, 40.0F, 40.0F); // only the head turns, see createBodyControl
		}
		if (this.flashTicks > 0) {
			this.flashTicks--;
		}
		if (this.watched != null && this.watched.isAlive() && --this.attackCooldown <= 0) {
			strike(level, this.watched);
			this.attackCooldown = Math.round(ATTACK_TICKS * crowdFactor());
			this.flashTicks = FLASH_TICKS;
		}
		int state = this.flashTicks > 0 ? STRIKING : this.watched != null ? WATCHING : ASLEEP;
		playEyeSound(level, getState(), state);
		this.entityData.set(DATA_STATE, state);
	}

	// Opening and closing the eyes grinds like two stones moving against each other (Lonzi: grindstone).
	private void playEyeSound(final ServerLevel level, final int before, final int after) {
		boolean wasOpen = before != ASLEEP;
		boolean isOpen = after != ASLEEP;
		if (wasOpen != isOpen) {
			level.playSound(null, this.getX(), this.getY() + 1.5, this.getZ(), SoundEvents.GRINDSTONE_USE, SoundSource.NEUTRAL, 0.9F, isOpen ? 0.55F : 0.42F);
		}
	}

	private @Nullable LivingEntity findNearestEnemy(final ServerLevel level) {
		List<LivingEntity> enemies = level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(RANGE), EchoSentinel::isEnemy);
		return enemies.stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
	}

	private static boolean isEnemy(final LivingEntity entity) {
		return entity instanceof Enemy && entity.isAlive()
				&& !(entity instanceof WitherBoss) && !(entity instanceof SculkColossus)
				&& !entity.getUUID().equals(PocketDimensionBoss.getBossId());
	}

	public int getCrowd() {
		return this.entityData.get(DATA_CROWD);
	}

	// n^0.25 for n Sentinels close together: 1 alone, 1.41 for 4, 1.73 for 9, 2 for 16.
	public float crowdFactor() {
		return (float) Math.pow(Math.max(1, getCrowd()), 0.25);
	}

	private void strike(final ServerLevel level, final LivingEntity target) {
		float damage = Math.max(1.0F, target.getMaxHealth() * DAMAGE_SHARE / crowdFactor());
		target.hurtServer(level, this.damageSources().indirectMagic(this, this), damage);
		Vec3 at = target.position().add(0.0, target.getBbHeight() / 2.0, 0.0);
		level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, 8, target.getBbWidth() / 2.0, target.getBbHeight() / 3.0, target.getBbWidth() / 2.0, 0.02);
		level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, this.getX(), this.getY() + 1.6, this.getZ(), 6, 0.3, 0.2, 0.3, 0.01);
		level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.NEUTRAL, 2.0F, 0.5F);
		level.playSound(null, this.getX(), this.getY() + 1.5, this.getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.NEUTRAL, 1.6F, 0.6F); // the hum of the strike
		level.playSound(null, at.x, at.y, at.z, SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.NEUTRAL, 0.25F, 0.5F);
	}

	// The body never turns, whatever the head does.
	@Override
	protected BodyRotationControl createBodyControl() {
		return new BodyRotationControl(this) {
			@Override
			public void clientTick() {
			}
		};
	}

	@Override
	public int getMaxHeadYRot() {
		return MAX_HEAD_TURN;
	}

	// Solid like a boat or a shulker: players and mobs can't walk through it.
	@Override
	public boolean canBeCollidedWith(final @Nullable Entity other) {
		return this.isAlive();
	}

	// Never moves: can't be pushed, shoved by pistons aside, or knocked back.
	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(final Entity entity) {
	}

	@Override
	public void travel(final Vec3 input) {
		super.travel(Vec3.ZERO);
	}

	@Override
	protected void dropCustomDeathLoot(final ServerLevel level, final DamageSource source, final boolean killedByPlayer) {
		super.dropCustomDeathLoot(level, source, killedByPlayer);
		this.spawnAtLocation(level, new ItemStack(Items.SCULK_CATALYST));
		this.spawnAtLocation(level, new ItemStack(Items.SCULK_SENSOR));
	}
}
