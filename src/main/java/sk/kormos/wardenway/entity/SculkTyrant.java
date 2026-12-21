package sk.kormos.wardenway.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import org.jspecify.annotations.Nullable;

/**
 * Sculk Tyrant (12-15, Lonzi's picture): the boss on top of the Battle Tower. A hunched sculk body, bone horns, soul flames on its
 * shoulders and two fists that float beside it. Sleeps (kneels, fists on the floor) until a survival player comes within WAKE_RANGE
 * or hurts it, then: a boss bar, punches up close, a heavy two-fist slam (wind-up you can see - step back), and every FIRE_COOLDOWN
 * a blue soul fireball (SoulFireball - no block damage). Under half health the fireballs come faster.
 * 12-20 second round (Lonzi): twice the health (600: Warden 500, Ender Dragon 200, Colossus 1024); waking up it first stands and
 * ROARS; a roar attack (jaw wide open, a long roar, every sculk speck flares up to full - client - and every player around is
 * stunned for 1.5 s and gets Nausea for 10 s); a player in the air when the slam lands is thrown only a third as far (so jump!).
 * Model / skin: client SculkTyrantModel, tools/texgen/gen_tyrant.py. Loot: loot_table/entities/sculk_tyrant.
 */
public class SculkTyrant extends PathfinderMob implements Enemy {
	public static final int IDLE = 0;
	public static final int SLAM = 1;
	public static final int CAST = 2;
	public static final int PUNCH = 3;
	public static final int WAKE = 4;
	public static final int ROAR = 5;

	public static final float MAX_HEALTH = 600.0F;     // 12-20 Lonzi: twice as much (was 300)
	public static final int WAKE_TICKS = 60;            // stands up (WAKE_STAND_TICKS), then roars
	public static final int WAKE_STAND_TICKS = 20;
	public static final int ROAR_TICKS = 50;
	public static final int ROAR_HIT_TICK = 12;
	private static final int ROAR_COOLDOWN = 440;       // 22 s
	private static final double ROAR_RANGE = 16.0;
	private static final int ROAR_STUN_TICKS = 30;   // 12-20 Lonzi: 1.5 s
	private static final int ROAR_NAUSEA_TICKS = 200;
	private static final double AIRBORNE_KNOCKBACK = 1.0 / 3.0;
	public static final int SLAM_TICKS = 30;
	public static final int SLAM_HIT_TICK = 18;
	public static final int CAST_TICKS = 16;
	public static final int CAST_FIRE_TICK = 10;
	public static final int PUNCH_TICKS = 12;
	public static final int PUNCH_HIT_TICK = 6;
	public static final float SLAM_DAMAGE = 14.0F;
	public static final float PUNCH_DAMAGE = 9.0F;
	public static final int FIRE_COOLDOWN = 160;        // ~8 s (Lonzi)
	public static final int FIRE_COOLDOWN_ANGRY = 110;  // under half health
	private static final int SLAM_COOLDOWN = 100;
	private static final int PUNCH_COOLDOWN = 25;
	private static final double SLAM_RANGE = 5.0;
	private static final double SLAM_REACH = 4.0;       // radius of the blast in front of it
	private static final double PUNCH_RANGE = 4.0;
	private static final double WAKE_RANGE = 9.0;
	private static final double TARGET_RANGE = 32.0;
	private static final double BAR_RANGE = 48.0;
	private static final double SHOULDER_SIDE = 1.26;   // soul flames: where the shoulder fire blocks are (blocks from the middle, height)
	private static final double SHOULDER_HEIGHT = 2.9;

	private static final EntityDataAccessor<Integer> DATA_ACTION = SynchedEntityData.defineId(SculkTyrant.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> DATA_AWAKE = SynchedEntityData.defineId(SculkTyrant.class, EntityDataSerializers.BOOLEAN);

	private final ServerBossEvent bossBar = new ServerBossEvent(java.util.UUID.randomUUID(), Component.translatable("entity.wardenheart.sculk_tyrant"),
			BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
	private int actionStartTick;
	private int actionTicks;
	private int fireCooldown = 60;
	private int slamCooldown;
	private int punchCooldown;
	private int roarCooldown = 240;
	private boolean punchLeft;
	private @Nullable Vec3 slamAim;

	public SculkTyrant(final EntityType<? extends SculkTyrant> type, final Level level) {
		super(type, level);
		this.setPersistenceRequired();
		this.xpReward = 80;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, MAX_HEALTH)
				.add(Attributes.MOVEMENT_SPEED, 0.24)
				.add(Attributes.FOLLOW_RANGE, TARGET_RANGE)
				.add(Attributes.ARMOR, 10.0)
				.add(Attributes.STEP_HEIGHT, 1.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.9);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(DATA_ACTION, IDLE);
		entityData.define(DATA_AWAKE, false);
	}

	@Override
	public void onSyncedDataUpdated(final EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (DATA_ACTION.equals(accessor)) {
			this.actionStartTick = this.tickCount;
		}
	}

	public int getAction() {
		return this.entityData.get(DATA_ACTION);
	}

	public boolean isAwake() {
		return this.entityData.get(DATA_AWAKE);
	}

	// Ticks since the current action began (the model animates the fists by it).
	public float getActionTime(final float partialTicks) {
		return this.tickCount - this.actionStartTick + partialTicks;
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		if (!isAwake() && source.getEntity() instanceof Player) {
			wake(level);
		}
		return super.hurtServer(level, source, damage);
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level().isClientSide() && isAwake()) {
			// blue soul flames burning on both shoulders
			float yaw = this.yBodyRot * Mth.DEG_TO_RAD;
			for (int side = -1; side <= 1; side += 2) {
				double x = this.getX() - Mth.cos(yaw) * SHOULDER_SIDE * side;
				double z = this.getZ() - Mth.sin(yaw) * SHOULDER_SIDE * side;
				this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, x + (this.random.nextDouble() - 0.5) * 0.3, this.getY() + SHOULDER_HEIGHT,
						z + (this.random.nextDouble() - 0.5) * 0.3, 0.0, 0.03 + this.random.nextDouble() * 0.03, 0.0);
			}
		}
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.tickCount % 10 == 0) {
			updateBossBar(level);
		}
		Player target = findTarget(level);
		if (!isAwake()) {
			if (target != null && target.distanceTo(this) <= WAKE_RANGE) {
				wake(level);
			}
			return;
		}
		this.setTarget(target);
		this.fireCooldown = Math.max(0, this.fireCooldown - 1);
		this.slamCooldown = Math.max(0, this.slamCooldown - 1);
		this.punchCooldown = Math.max(0, this.punchCooldown - 1);
		this.roarCooldown = Math.max(0, this.roarCooldown - 1);
		if (target != null && getAction() != WAKE) {
			this.getLookControl().setLookAt(target, 30.0F, 30.0F);
		}
		if (getAction() != IDLE) {
			continueAction(level, target);
			return;
		}
		if (target == null) {
			this.getNavigation().stop();
			return;
		}
		double distance = this.distanceTo(target);
		if (this.roarCooldown == 0 && distance < ROAR_RANGE * 0.75) {
			start(ROAR, target);
		} else if (this.slamCooldown == 0 && distance < SLAM_RANGE) {
			start(SLAM, target);
		} else if (this.punchCooldown == 0 && distance < PUNCH_RANGE) {
			start(PUNCH, target);
		} else if (this.fireCooldown == 0 && this.hasLineOfSight(target)) {
			start(CAST, target);
		} else if (distance > 2.5) {
			this.getNavigation().moveTo(target, 1.0);
		} else {
			this.getNavigation().stop();
		}
	}

	// 12-20 Lonzi: it stands up from kneeling and the first thing it does is roar (the WAKE action, no attacks until it's done).
	private void wake(final ServerLevel level) {
		this.entityData.set(DATA_AWAKE, true);
		this.entityData.set(DATA_ACTION, WAKE);
		this.actionStartTick = this.tickCount;
		this.actionTicks = 0;
		this.getNavigation().stop();
		updateBossBar(level);
		this.fireCooldown = 40;
		level.sendParticles(ParticleTypes.SCULK_SOUL, this.getX(), this.getY() + 1.5, this.getZ(), 30, 0.8, 1.0, 0.8, 0.05);
	}

	private int wakeTick(final ServerLevel level, final int tick) {
		if (tick == WAKE_STAND_TICKS) {
			roarSound(level);
		}
		return WAKE_TICKS;
	}

	private void roarSound(final ServerLevel level) {
		level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 4.0F, 0.55F);
		level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 3.0F, 0.5F);
		level.sendParticles(ParticleTypes.SCULK_SOUL, this.getX(), this.getY() + 2.5, this.getZ(), 40, 1.2, 1.0, 1.2, 0.08);
	}

	// Roar attack: jaw wide open, a long roar; every player around is stunned for a second and sick for 10 s.
	private int roarTick(final ServerLevel level, final int tick) {
		if (tick == 0) {
			roarSound(level);
		}
		if (tick == ROAR_HIT_TICK) {
			for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(ROAR_RANGE),
					p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && p.distanceTo(this) <= ROAR_RANGE)) {
				sk.kormos.wardenway.item.WardenStun.apply(player, ROAR_STUN_TICKS);
				player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NAUSEA, ROAR_NAUSEA_TICKS, 0), this);
			}
			level.sendParticles(ParticleTypes.SONIC_BOOM, this.getX(), this.getY() + 2.6, this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
			this.roarCooldown = ROAR_COOLDOWN;
		}
		return ROAR_TICKS;
	}

	private void start(final int action, final LivingEntity target) {
		this.entityData.set(DATA_ACTION, action);
		this.actionStartTick = this.tickCount;
		this.actionTicks = 0;
		this.getNavigation().stop();
		Vec3 ahead = target.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
		this.slamAim = this.position().add(ahead.length() < 0.01 ? Vec3.ZERO : ahead.normalize().scale(Math.min(2.5, ahead.length())));
		if (action == PUNCH) {
			this.punchLeft = !this.punchLeft;
		}
	}

	private void continueAction(final ServerLevel level, final @Nullable LivingEntity target) {
		int tick = this.actionTicks++;
		int length = switch (getAction()) {
			case WAKE -> wakeTick(level, tick);
			case ROAR -> roarTick(level, tick);
			case SLAM -> slamTick(level, tick);
			case CAST -> castTick(level, tick, target);
			case PUNCH -> punchTick(level, tick, target);
			default -> 0;
		};
		if (this.actionTicks >= length) {
			this.entityData.set(DATA_ACTION, IDLE);
		}
	}

	// Both fists up over its head (the wind-up), then down in front of it: everything within SLAM_REACH is hurt and thrown up.
	private int slamTick(final ServerLevel level, final int tick) {
		if (tick == 0) {
			level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.HOSTILE, 0.6F, 0.5F);
		}
		if (tick == SLAM_HIT_TICK && this.slamAim != null) {
			Vec3 at = this.slamAim;
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(SLAM_RANGE + SLAM_REACH),
					e -> e != this && e.isAlive() && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
				if (victim.distanceToSqr(at.x, victim.getY(), at.z) <= SLAM_REACH * SLAM_REACH && Math.abs(victim.getY() - this.getY()) < 2.5
						&& victim.hurtServer(level, this.damageSources().mobAttack(this), SLAM_DAMAGE)) {
					Vec3 away = victim.position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
					// 12-20 Lonzi: in the air when it lands (jumped) = thrown only a third as far
					double k = victim.onGround() ? 1.0 : AIRBORNE_KNOCKBACK;
					victim.setDeltaMovement(away.x * 0.9 * k, 0.75 * k, away.z * 0.9 * k);
					victim.syncVelocity = true;
				}
			}
			level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.5F, 0.6F);
			level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, this.getY() + 0.2, at.z, 25, 1.5, 0.1, 1.5, 0.05);
			level.sendParticles(ParticleTypes.EXPLOSION, at.x, this.getY() + 0.3, at.z, 3, 1.0, 0.1, 1.0, 0.0);
			BlockPos below = BlockPos.containing(at.x, this.getY() - 0.5, at.z);
			level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(below)),
					at.x, this.getY() + 0.1, at.z, 40, 1.5, 0.1, 1.5, 0.15);
			this.slamCooldown = SLAM_COOLDOWN;
		}
		return SLAM_TICKS;
	}

	// The right fist pulls back, then throws a soul fireball from in front of it.
	private int castTick(final ServerLevel level, final int tick, final @Nullable LivingEntity target) {
		if (tick == 0) {
			level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 1.0F, 0.5F);
		}
		if (tick == CAST_FIRE_TICK && target != null) {
			float yaw = this.yBodyRot * Mth.DEG_TO_RAD;
			Vec3 from = new Vec3(this.getX() - Mth.sin(yaw) * 1.4, this.getY() + 1.6, this.getZ() + Mth.cos(yaw) * 1.4);
			Vec3 direction = target.getEyePosition().subtract(0.0, 0.4, 0.0).subtract(from);
			SoulFireball fireball = new SoulFireball(level, this, direction.normalize());
			fireball.setPos(from);
			level.addFreshEntity(fireball);
			level.playSound(null, from.x, from.y, from.z, SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 2.0F, 0.8F);
			this.fireCooldown = this.getHealth() < this.getMaxHealth() / 2.0F ? FIRE_COOLDOWN_ANGRY : FIRE_COOLDOWN;
		}
		return CAST_TICKS;
	}

	private int punchTick(final ServerLevel level, final int tick, final @Nullable LivingEntity target) {
		if (tick == PUNCH_HIT_TICK && target != null && this.distanceTo(target) < PUNCH_RANGE + 0.5
				&& target.hurtServer(level, this.damageSources().mobAttack(this), PUNCH_DAMAGE)) {
			Vec3 away = target.position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
			target.setDeltaMovement(away.x * 0.8, 0.3, away.z * 0.8);
			target.syncVelocity = true;
			level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 1.0F, 0.6F);
			this.punchCooldown = PUNCH_COOLDOWN;
		} else if (tick == PUNCH_HIT_TICK) {
			this.punchCooldown = PUNCH_COOLDOWN / 2;
		}
		return PUNCH_TICKS;
	}

	public boolean isPunchLeft() {
		return this.punchLeft;
	}

	private @Nullable Player findTarget(final ServerLevel level) {
		return level.getNearestPlayer(this.getX(), this.getY(), this.getZ(), TARGET_RANGE,
				e -> e instanceof Player p && !p.isCreative() && !p.isSpectator() && p.isAlive());
	}

	// The boss bar: only while it is awake and alive, only for players within BAR_RANGE (not the whole tracking range).
	private void updateBossBar(final ServerLevel level) {
		this.bossBar.setProgress(this.getHealth() / this.getMaxHealth());
		boolean show = isAwake() && this.isAlive();
		for (ServerPlayer player : level.players()) {
			if (show && player.distanceTo(this) <= BAR_RANGE) {
				this.bossBar.addPlayer(player);
			} else {
				this.bossBar.removePlayer(player);
			}
		}
		// 12-20 Lonzi: after dying the bar stayed on screen - respawn makes a NEW ServerPlayer, the old one was never in
		// level.players() again; so everyone on the bar is checked: gone, dead, elsewhere or too far = off the bar
		for (ServerPlayer player : new java.util.ArrayList<>(this.bossBar.getPlayers())) {
			if (!show || player.isRemoved() || !player.isAlive() || player.level() != level || player.distanceTo(this) > BAR_RANGE) {
				this.bossBar.removePlayer(player);
			}
		}
	}

	// Who sees the bar now (BattleTowerTest).
	public java.util.Collection<ServerPlayer> bossBarPlayers() {
		return this.bossBar.getPlayers();
	}

	// When a player stops tracking it (walked far away, chunk unloaded, other dimension) the bar goes too - the boss doesn't
	// tick then, so updateBossBar wouldn't run.
	@Override
	public void stopSeenByPlayer(final ServerPlayer player) {
		super.stopSeenByPlayer(player);
		this.bossBar.removePlayer(player);
	}

	@Override
	public void die(final DamageSource source) {
		super.die(source);
		this.bossBar.removeAllPlayers();
	}

	@Override
	public void remove(final RemovalReason reason) {
		super.remove(reason);
		this.bossBar.removeAllPlayers();
	}

	@Override
	protected void addAdditionalSaveData(final net.minecraft.world.level.storage.ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("Awake", isAwake());
	}

	@Override
	protected void readAdditionalSaveData(final net.minecraft.world.level.storage.ValueInput input) {
		super.readAdditionalSaveData(input);
		boolean awake = input.getBooleanOr("Awake", false);
		this.entityData.set(DATA_AWAKE, awake);
	}

	@Override
	public boolean removeWhenFarAway(final double distance) {
		return false;
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isAwake() ? SoundEvents.WARDEN_AMBIENT : null;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.RAVAGER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.WARDEN_DEATH;
	}

	@Override
	public float getVoicePitch() {
		return 0.6F;
	}
}
