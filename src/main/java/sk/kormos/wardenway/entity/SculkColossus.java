package sk.kormos.wardenway.entity;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import sk.kormos.wardenway.WardenHeart;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult;

/**
 * Sculk Colossus: the boss of the Sculk Realm (replaced the scaled-up Warden; the fight's phases, shield
 * and rewards still live in PocketDimensionBoss/BossFightEvents and work on any Mob). Huge and slow.
 * It walks at the nearest player and uses one action at a time (synced, so the model can animate it):
 *   SLAM  - swings both arms down: heavy damage and knockback to everyone close.
 *   PULL  - its heart pounds, then a wave drags every player around about 5 blocks toward it.
 *   BEAM  - a long wind-up, then a sonic beam far stronger than a Warden's. Like SLAM, PULL and CHARGE it
 *           locks its aim when the action starts and doesn't turn after you, so stepping aside dodges it.
 *   ROAR  - no damage, shakes the screen of everyone near.
 *   CHARGE - rare: mouth open, it runs very fast to where the player stood when it started (aim locked),
 *            tramples whoever is in the way, then stands DAZED for a second - the moment to hit back.
 * Spawned from its egg it is the same mob, just without the boss fight around it.
 */
public class SculkColossus extends PathfinderMob implements Enemy {
	public static final int IDLE = 0;
	public static final int ROAR = 1;
	public static final int SLAM = 2;
	public static final int PULL = 3;
	public static final int CHARGE = 5;
	public static final int DAZED = 6;
	public static final int BEAM = 4;
	public static final int SHRIEK = 7; // v1.5.1: once, at 40 % health - see ColossusShriek
	// How long each action lasts and when it "lands" - the model's animations use the same numbers.
	// Lonzi: first 1.3x longer wind-ups (17 / 29 / 78), then 30 % shorter again - the aim lock stays.
	public static final int ROAR_TICKS = 44;
	public static final int SLAM_TICKS = 20;
	public static final int SLAM_HIT_TICK = 7; // v1.4 Lonzi: a quick throw of the arms to the ground (was 12/26)
	public static final int PULL_TICKS = 36;
	public static final int PULL_WAVE_TICK = 20;
	public static final int BEAM_TICKS = 71;
	public static final int BEAM_FIRE_TICK = 55;
	public static final int CHARGE_WINDUP_TICKS = 14;
	public static final int DAZED_TICKS = 20;
	public static final int SHRIEK_TICKS = 60;
	public static final int SHRIEK_BOOM_TICK = 30;
	// once, at 40 % health (v1.5.6 had 90 % too, only to test it)
	private static final float[] SHRIEK_AT_HEALTH = { 0.4F };
	// v1.5.2 Lonzi: the roar (the one that shakes the screen) takes turns - Nausea 5 s + Hunger 10 s, then Darkness 10 s;
	// the slam does only damage; a charge that hits slows for 6 s
	private static final int ROAR_NAUSEA_TICKS = 100;
	private static final int ROAR_HUNGER_TICKS = 200;
	private static final int ROAR_DARKNESS_TICKS = 200;
	private static final int CHARGE_SLOW_TICKS = 120;
	private static final int SHRIEK_BOOM_SHOW_TICKS = 100; // the sonic boom stays over it 5 s, so it can't be missed
	// v1.5.1 Lonzi: every 90 s of fighting a few monsters join in; they die with the Colossus (only these, tagged ADD_TAG)
	private static final int REINFORCE_TICKS = 20 * 50; // v1.5.2 Lonzi: every 50 s (was 90)
	public static final String ADD_TAG = "wardenheart_colossus_add";
	private static final int CHARGE_MAX_RUN_TICKS = 45;
	private static final double CHARGE_SPEED = 0.9;       // blocks per tick, ~4x its walking pace
	private static final double CHARGE_MIN_DISTANCE = 9.0;
	private static final double CHARGE_RANGE = 30.0;
	private static final float CHARGE_DAMAGE = 14.0F;
	private static final int CHARGE_COOLDOWN = 700;

	// Lonzi wants a quarter more than the old Warden boss (1000) = 1250, but the game caps health at 1024.
	// So: 1024 HP, and every hit is scaled down so that it takes 1250 damage to kill it.
	public static final double EFFECTIVE_HEALTH = 1250.0; // back in v1.5.5 - Lonzi meant the vanilla Warden (VanillaWardenMixin), not this
	public static final double MAX_HEALTH = 1024.0;
	private static final double TARGET_RANGE = 48.0;
	private static final double SLAM_RANGE = 9.5; // from its middle; it is 4 wide and has long arms (v1.4, was 7)
	private static final int SLAM_EARLY_TICKS = 15; // a player right next to it gets slammed this soon after the last action, not after the whole gap
	private static final float SLAM_DAMAGE = 16.0F;
	private static final double PULL_RANGE = 28.0;
	private static final double PULL_MIN_DISTANCE = 4.0;
	private static final double PULL_SPEED = 1.0;   // 26.4 measured: 1.8 dragged a player 8.9 blocks (26.2: ~5) - 1.0 for ~5 again
	private static final double PULL_HOP = 0.42;
	private static final double BEAM_RANGE = 44.0;
	private static final double BEAM_WIDTH = 2.0;
	private static final float BEAM_DAMAGE = 16.5F; // back in v1.5.5 (the cut was meant for the vanilla Warden) // a Warden's sonic boom does 10; Lonzi: a quarter less than the first 22
	private static final double SHAKE_RANGE = 40.0;
	private static final int SLAM_COOLDOWN = 60;
	private static final int PULL_COOLDOWN = 280;
	private static final int BEAM_COOLDOWN = 360;
	private static final int ROAR_COOLDOWN = 600;
	private static final int REPATH_TICKS = 10;
	private static final float HEART_HEIGHT = 5.2F;

	private static final EntityDataAccessor<Integer> DATA_ACTION = SynchedEntityData.defineId(SculkColossus.class, EntityDataSerializers.INT);

	private int actionStartTick;
	private int actionTicks;
	private static final int ACTION_GAP_TICKS = 55; // a breather after every action: it just walks at you
	private static final float HEAD_TURN_SPEED = 30.0F;
	private static final float BODY_TURN_SPEED = 8.0F;
	private static final float HEAD_PITCH_SPEED = 40.0F;

	private int actionGap;
	private int slamCooldown;
	private int pullCooldown = 120;
	private int beamCooldown = 200;
	private int roarCooldown;
	private int chargeCooldown = 400;
	private @Nullable Vec3 chargeTarget;
	private final java.util.Set<java.util.UUID> chargeHit = new java.util.HashSet<>();
	private @Nullable Vec3 beamAim;
	private static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> CANNOT_DIG =
			net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, WardenHeart.id("colossus_cannot_dig"));
	private int lastAction = IDLE;
	private static final double WANDER_RADIUS = 12.0;
	private static final double WANDER_SPEED = 0.7;   // 12-20: was 0.45 = half a block a second, too slow to read as walking
	private static final int WANDER_PAUSE_MIN = 120;
	private static final int WANDER_GIVE_UP = 200;
	private static final int WANDER_LOOK_FIRST = 25;
	private static final float MAX_HEAD_TURN = 60.0F; // 12-20 Lonzi: the head turns up to 60 degrees before the body follows (75 was too much)
	private static final float LOOK_AROUND_SPEED = 4.0F; // slow, calm head turns when nobody is around
	private net.minecraft.core.@Nullable BlockPos home;
	private @Nullable Vec3 wanderTarget;
	private int wanderPause = 60;
	private int wanderLeft;
	private int wanderLookFirst; // ticks it only looks at where it will walk, before it sets off
	private @Nullable Vec3 lookSpot; // where it looks around at while it stands
	private int lookSpotTicks;
	private int shrieks; // how many of SHRIEK_AT_HEALTH it has done
	private int roars;
	private int boomShowTicks;
	private int reinforceTimer;
	private int chargeFloorY;
	private float lockedYaw; // where it faced when the action started - it doesn't turn during the wind-up

	public SculkColossus(final EntityType<? extends SculkColossus> type, final Level level) {
		super(type, level);
		// a heavy body: it turns BODY_TURN_SPEED a tick when walking (vanilla 90), so the head swings first and the body follows
		this.moveControl = new MoveControl(this) {
			@Override
			protected float rotlerp(final float a, final float b, final float max) {
				return super.rotlerp(a, b, Math.min(max, BODY_TURN_SPEED));
			}
		};
		this.setPersistenceRequired();
		this.xpReward = 0; // the fight pays out its own rewards
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, MAX_HEALTH)
				.add(Attributes.MOVEMENT_SPEED, 0.21)
				.add(Attributes.FOLLOW_RANGE, TARGET_RANGE)
				.add(Attributes.ARMOR, 8.0)
				.add(Attributes.STEP_HEIGHT, 2.5)
				.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		return super.hurtServer(level, source, (float) (damage * MAX_HEALTH / EFFECTIVE_HEALTH));
	}

	public int getAction() {
		return this.entityData.get(DATA_ACTION);
	}

	// Ticks since the current action began; used by the model on the client.
	public float getActionTime(final float partialTicks) {
		return this.tickCount - this.actionStartTick + partialTicks;
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(DATA_ACTION, IDLE);
	}

	@Override
	public void onSyncedDataUpdated(final EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (DATA_ACTION.equals(accessor)) {
			this.actionStartTick = this.tickCount;
		}
	}

	// The aim is taken right at the start and kept: during the wind-up it neither turns nor re-aims,
	// so a player who sees it coming can step out of the way.
	private void startAction(final int action, final Player target) {
		this.entityData.set(DATA_ACTION, action);
		this.actionStartTick = this.tickCount;
		this.actionTicks = 0;
		this.getNavigation().stop();
		// the move control still has the last walk step and would turn the body toward it once more this tick
		this.getMoveControl().setWantedPosition(this.getX(), this.getY(), this.getZ(), 0.0);
		Vec3 toTarget = target.position().subtract(this.position());
		this.lockedYaw = Mth.wrapDegrees((float) (Mth.atan2(toTarget.z, toTarget.x) * Mth.RAD_TO_DEG) - 90.0F); // -180..180, like vanilla yaw
		this.beamAim = target.getEyePosition();
		this.chargeTarget = target.position();
		this.chargeFloorY = this.blockPosition().getY();
		this.chargeHit.clear();
		if (isAimLocked()) {
			holdLockedFacing(); // right away, not a tick later
		}
	}

	private boolean isAimLocked() {
		int action = getAction();
		return action == SLAM || action == PULL || action == BEAM || action == CHARGE || action == DAZED;
	}

	private void holdLockedFacing() {
		this.setYRot(this.lockedYaw);
		this.yBodyRot = this.lockedYaw;
		this.yHeadRot = this.lockedYaw;
		// the look control still has the player from before the lock: it would turn the head back to them, and the body follows the head
		Vec3 ahead = this.getEyePosition().add(Vec3.directionFromRotation(0.0F, this.lockedYaw).scale(8.0));
		this.getLookControl().setLookAt(ahead.x, ahead.y, ahead.z, 360.0F, 90.0F);
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		this.slamCooldown = Math.max(0, this.slamCooldown - 1);
		this.pullCooldown = Math.max(0, this.pullCooldown - 1);
		this.beamCooldown = Math.max(0, this.beamCooldown - 1);
		this.roarCooldown = Math.max(0, this.roarCooldown - 1);
		this.chargeCooldown = Math.max(0, this.chargeCooldown - 1);
		this.actionGap = Math.max(0, this.actionGap - 1);

		Player target = findTarget(level);
		this.setTarget(target);
		if (isAimLocked()) {
			holdLockedFacing();
		} else if (target != null) {
			// Head first: it swings toward the player quickly, the body follows only when the head would turn too far.
			this.getLookControl().setLookAt(target, HEAD_TURN_SPEED, HEAD_PITCH_SPEED);
		}

		if (this.boomShowTicks > 0 && this.boomShowTicks-- % 4 == 0) {
			// the shriek's sonic boom hangs in the air over it for 5 s - the same rings a Warden's sonic boom makes
			for (int i = 0; i < 14; i++) {
				level.sendParticles(ParticleTypes.SONIC_BOOM, this.getX(), this.getY() + HEART_HEIGHT + 4.0 + i * 1.6, this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
			}
		}
		tryShriek(level);
		if (target != null && ++this.reinforceTimer >= REINFORCE_TICKS) {
			this.reinforceTimer = 0;
			spawnReinforcements(level, target);
		}
		if (getAction() != IDLE) {
			continueAction(level, target);
		} else if (target != null) {
			if (this.actionGap == 0) {
				chooseAction(target);
			} else if (this.lastAction != SLAM && this.actionGap <= ACTION_GAP_TICKS - SLAM_EARLY_TICKS && this.slamCooldown == 0 && this.distanceTo(target) < SLAM_RANGE) {
				// never two early slams in a row - otherwise a player knocked back and walked up to again only ever gets slammed
				startAction(SLAM, target);
				this.slamCooldown = SLAM_COOLDOWN;
			} else {
				walkTo(target);
			}
		} else if (target == null && getAction() == IDLE) {
			wander();
		}
	}

	// Lonzi 12-15: with nobody to fight it strolls around (it used to stand like a statue), but only within WANDER_RADIUS of
	// where it appeared - in the Realm that is next to the portal. Straight lines like walkTo (its pathfinding spins), a stroll
	// that gets stuck is given up after WANDER_GIVE_UP ticks.
	private void wander() {
		if (this.home == null) {
			this.home = this.blockPosition();
		}
		if (this.wanderTarget != null) {
			if (this.position().distanceToSqr(this.wanderTarget.x, this.getY(), this.wanderTarget.z) < 4.0 || --this.wanderLeft <= 0) {
				this.wanderTarget = null;
				this.wanderPause = WANDER_PAUSE_MIN + this.random.nextInt(WANDER_PAUSE_MIN);
			} else if (this.wanderLookFirst > 0) {
				// 12-20 Lonzi: like other mobs it looks first (the head up to 75 degrees), then the body turns and it sets off
				this.wanderLookFirst--;
				this.getLookControl().setLookAt(this.wanderTarget.x, this.getEyeY(), this.wanderTarget.z, LOOK_AROUND_SPEED, HEAD_PITCH_SPEED);
			} else {
				this.getMoveControl().setWantedPosition(this.wanderTarget.x, this.wanderTarget.y, this.wanderTarget.z, WANDER_SPEED);
			}
			return;
		}
		lookAround();
		if (--this.wanderPause > 0) {
			return;
		}
		double angle = this.random.nextDouble() * Math.PI * 2.0;
		double distance = 4.0 + this.random.nextDouble() * (WANDER_RADIUS - 4.0);
		int x = (int) Math.floor(this.home.getX() + 0.5 + Math.cos(angle) * distance);
		int z = (int) Math.floor(this.home.getZ() + 0.5 + Math.sin(angle) * distance);
		int y = this.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		if (Math.abs(y - this.home.getY()) <= 3) {   // no cliffs, no pits
			this.wanderTarget = new Vec3(x + 0.5, y, z + 0.5);
			this.wanderLeft = WANDER_GIVE_UP + WANDER_LOOK_FIRST;
			this.wanderLookFirst = WANDER_LOOK_FIRST;
		} else {
			this.wanderPause = 20;
		}
	}

	// 12-20 Lonzi: standing, it looks around - now and then the head turns to a spot up to MAX_HEAD_TURN degrees to a side and
	// stays there a while. Far to a side the body slowly follows the head (vanilla BodyRotationControl), like other mobs.
	private void lookAround() {
		if (--this.lookSpotTicks <= 0) {
			boolean ahead = this.random.nextInt(3) == 0;
			float yaw = this.yBodyRot + (ahead ? 0.0F : (this.random.nextFloat() * 2.0F - 1.0F) * MAX_HEAD_TURN);
			this.lookSpot = this.getEyePosition().add(Vec3.directionFromRotation((this.random.nextFloat() - 0.6F) * 20.0F, yaw).scale(10.0));
			this.lookSpotTicks = 40 + this.random.nextInt(60);
		}
		if (this.lookSpot != null) {
			this.getLookControl().setLookAt(this.lookSpot.x, this.lookSpot.y, this.lookSpot.z, LOOK_AROUND_SPEED, HEAD_PITCH_SPEED);
		}
	}

	@Override
	public int getMaxHeadYRot() {
		return (int) MAX_HEAD_TURN;
	}

	// Straight at the player when nothing is in the way; the pathfinder only around walls.
	// (Vanilla paths for a 4-wide mob put the waypoints off to one side, and every new path made it turn round
	// to its first node - it spun ~1600 degrees walking 10 blocks to a player who stood still.)
	private void walkTo(final Player target) {
		Vec3 from = this.position().add(0.0, 1.5, 0.0);
		Vec3 to = target.position().add(0.0, 1.0, 0.0);
		boolean open = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
		if (open) {
			this.getNavigation().stop();
			this.getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.0);
		} else if (this.tickCount % REPATH_TICKS == 0 || this.getNavigation().isDone()) {
			this.getNavigation().moveTo(target, 1.0);
		}
	}

	private @Nullable Player findTarget(final ServerLevel level) {
		return level.getNearestPlayer(this.getX(), this.getY(), this.getZ(), TARGET_RANGE,
				entity -> entity instanceof Player player && !player.isCreative() && !player.isSpectator() && player.isAlive());
	}

	private void chooseAction(final Player target) {
		double distance = this.distanceTo(target);
		if (this.roarCooldown == 0) {
			startAction(ROAR, target);
			this.roarCooldown = ROAR_COOLDOWN;
		} else if (distance < SLAM_RANGE && this.slamCooldown == 0) {
			startAction(SLAM, target);
			this.slamCooldown = SLAM_COOLDOWN;
		} else if (distance > CHARGE_MIN_DISTANCE && distance < CHARGE_RANGE && this.chargeCooldown == 0 && this.random.nextInt(3) == 0) {
			startAction(CHARGE, target);
			this.chargeCooldown = CHARGE_COOLDOWN;
		} else if (distance < PULL_RANGE && distance > SLAM_RANGE && this.pullCooldown == 0) {
			startAction(PULL, target);
			this.pullCooldown = PULL_COOLDOWN;
		} else if (distance < BEAM_RANGE && this.beamCooldown == 0) {
			startAction(BEAM, target);
			this.beamCooldown = BEAM_COOLDOWN;
		} else {
			walkTo(target);
		}
	}

	private void continueAction(final ServerLevel level, final @Nullable Player target) {
		int tick = this.actionTicks++;
		int duration = switch (getAction()) {
			case ROAR -> roarTick(level, tick);
			case SLAM -> slamTick(level, tick);
			case PULL -> pullTick(level, tick);
			case CHARGE -> chargeTick(level, tick);
			case DAZED -> dazedTick(level, tick);
			case SHRIEK -> shriekTick(level, tick);
			default -> beamTick(level, tick, target);
		};
		if (tick >= duration) {
			this.lastAction = getAction();
			this.entityData.set(DATA_ACTION, IDLE);
			this.actionGap = ACTION_GAP_TICKS;
		}
	}

	private int roarTick(final ServerLevel level, final int tick) {
		if (tick == 6) {
			playLoud(level, SoundEvents.WARDEN_ROAR, 0.55F);
			if (this.roars++ % 2 == 0) {
				affectPlayersNear(level, new MobEffectInstance(MobEffects.NAUSEA, ROAR_NAUSEA_TICKS), new MobEffectInstance(MobEffects.HUNGER, ROAR_HUNGER_TICKS));
			} else {
				affectPlayersNear(level, new MobEffectInstance(MobEffects.DARKNESS, ROAR_DARKNESS_TICKS));
			}
		}
		if (tick >= 6 && tick <= 30 && tick % 6 == 0) {
			shakeScreens(level);
		}
		return ROAR_TICKS;
	}

	private int slamTick(final ServerLevel level, final int tick) {
		if (tick == SLAM_HIT_TICK) {
			Vec3 front = this.position().add(this.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(4.0));
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(SLAM_RANGE), this::canHurt)) {
				if (victim.distanceToSqr(front.x, victim.getY(), front.z) <= SLAM_RANGE * SLAM_RANGE
						&& victim.hurtServer(level, this.damageSources().mobAttack(this), SLAM_DAMAGE)) {
					Vec3 away = victim.position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
					victim.setDeltaMovement(away.x * 1.4, 0.5, away.z * 1.4);
					victim.syncVelocity = true;
				}
			}
			playLoud(level, SoundEvents.WARDEN_ATTACK_IMPACT, 0.5F);
			level.sendParticles(ParticleTypes.EXPLOSION, front.x, this.getY() + 0.5, front.z, 6, 2.0, 0.2, 2.0, 0.0);
			spawnRing(level, front, 5.0, 0.0);
			shakeScreens(level);
		}
		return SLAM_TICKS;
	}

	private int pullTick(final ServerLevel level, final int tick) {
		if (tick == 0 || tick == 9 || tick == 16) {
			playLoud(level, SoundEvents.WARDEN_HEARTBEAT, 0.6F + tick * 0.02F);
		}
		if (tick == PULL_WAVE_TICK) {
			for (ServerPlayer player : level.players()) {
				double distance = player.distanceTo(this);
				if (canHurt(player) && distance <= PULL_RANGE && distance > PULL_MIN_DISTANCE) {
					Vec3 toward = this.position().subtract(player.position()).multiply(1.0, 0.0, 1.0).normalize();
					player.setDeltaMovement(toward.x * PULL_SPEED, PULL_HOP, toward.z * PULL_SPEED);
					player.syncVelocity = true;
				}
			}
			playLoud(level, SoundEvents.WARDEN_SONIC_BOOM, 0.5F);
			for (double radius = PULL_RANGE; radius > 4.0; radius -= 6.0) {
				spawnRing(level, this.position(), radius, -0.35);
			}
			shakeScreens(level);
		}
		return PULL_TICKS;
	}

	// Wind-up with the mouth opening, then the run. Returns "not yet" until it arrives, then switches to DAZED.
	private int chargeTick(final ServerLevel level, final int tick) {
		if (tick == 0) {
			playLoud(level, SoundEvents.RAVAGER_ROAR, 0.55F);
		}
		if (tick < CHARGE_WINDUP_TICKS || this.chargeTarget == null) {
			return this.chargeTarget == null ? 0 : Integer.MAX_VALUE;
		}

		Vec3 toTarget = this.chargeTarget.subtract(this.position()).multiply(1.0, 0.0, 1.0);
		Vec3 facing = Vec3.directionFromRotation(0.0F, this.lockedYaw);
		boolean arrived = toTarget.length() < 1.5 || toTarget.dot(facing) < 0.0;
		if (arrived || this.horizontalCollision || tick - CHARGE_WINDUP_TICKS > CHARGE_MAX_RUN_TICKS) {
			playLoud(level, SoundEvents.WARDEN_ATTACK_IMPACT, 0.4F);
			level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 0.5, this.getZ(), 4, 1.5, 0.2, 1.5, 0.0);
			shakeScreens(level);
			this.setDeltaMovement(Vec3.ZERO);
			this.entityData.set(DATA_ACTION, DAZED);
			this.actionTicks = 0;
			return Integer.MAX_VALUE;
		}

		// v1.5.2: it runs over its own trench at the height it started from (it used to drop in and catch on the edges)
		boolean ground = !level.getBlockState(BlockPos.containing(this.getX(), this.chargeFloorY - 2, this.getZ())).isAir();
		if (ground && this.getY() < this.chargeFloorY) {
			this.setPos(this.getX(), this.chargeFloorY, this.getZ());
		}
		this.setDeltaMovement(facing.x * CHARGE_SPEED, ground ? 0.0 : this.getDeltaMovement().y, facing.z * CHARGE_SPEED);
		plowFurrow(level);
		if (tick % 4 == 0) {
			playLoud(level, SoundEvents.WARDEN_STEP, 0.6F);
			level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, this.getX(), this.getY() + 0.3, this.getZ(), 6, 1.2, 0.1, 1.2, 0.0);
		}
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(0.6), this::canHurt)) {
			if (this.chargeHit.add(victim.getUUID()) && victim.hurtServer(level, this.damageSources().mobAttack(this), CHARGE_DAMAGE)) {
				Vec3 away = victim.position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
				victim.setDeltaMovement(away.x * 1.6 + facing.x * 0.8, 0.7, away.z * 1.6 + facing.z * 0.8);
				victim.syncVelocity = true;
				if (victim instanceof Player) {
					victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, CHARGE_SLOW_TICKS, 1), this);
				}
			}
		}
		return Integer.MAX_VALUE;
	}

	// v1.5.1 Lonzi: the charge digs a trench one block deep along its path (at the height it started from, so it never digs on
	// down), and throws what it dug up onto both sides of it. Never touched: hard or unbreakable blocks (#colossus_cannot_dig:
	// obsidian, bedrock, reinforced deepslate, portals...), anything with a block entity, and the boss' challenge blocks -
	// neither them nor what they stand on.
	private void plowFurrow(final ServerLevel level) {
		AABB box = this.getBoundingBox();
		int ground = this.chargeFloorY - 1;
		Vec3 facing = Vec3.directionFromRotation(0.0F, this.lockedYaw);
		Vec3 side = new Vec3(-facing.z, 0.0, facing.x);
		double reach = this.getBbWidth() / 2.0 + 1.5;
		for (int x = Mth.floor(box.minX); x <= Mth.floor(box.maxX - 0.01); x++) {
			for (int z = Mth.floor(box.minZ); z <= Mth.floor(box.maxZ - 0.01); z++) {
				BlockPos pos = new BlockPos(x, ground, z);
				BlockState state = level.getBlockState(pos);
				if (!canDig(level, pos, state)) {
					continue;
				}
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
				level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, state), x + 0.5, ground + 1.0, z + 0.5, 3, 0.3, 0.1, 0.3, 0.05);
				if (this.random.nextInt(3) == 0) {
					double sign = this.random.nextBoolean() ? 1.0 : -1.0;
					BlockPos pile = BlockPos.containing(this.getX() + side.x * reach * sign + this.random.nextGaussian() * 0.6, ground + 1,
							this.getZ() + side.z * reach * sign + this.random.nextGaussian() * 0.6);
					for (int up = 0; up < 3 && !level.getBlockState(pile).canBeReplaced(); up++) {
						pile = pile.above();
					}
					if (level.getBlockState(pile).canBeReplaced() && level.getBlockState(pile.below()).isFaceSturdy(level, pile.below(), net.minecraft.core.Direction.UP)) {
						level.setBlock(pile, state.getBlock().defaultBlockState(), 3);
					}
				}
			}
		}
	}

	private static boolean canDig(final ServerLevel level, final BlockPos pos, final BlockState state) {
		if (state.isAir() || !state.getFluidState().isEmpty() || state.hasBlockEntity() || state.is(CANNOT_DIG)) {
			return false;
		}
		float hardness = state.getDestroySpeed(level, pos);
		if (hardness < 0.0F || hardness >= 30.0F) {
			return false;
		}
		BlockState above = level.getBlockState(pos.above());
		if (above.is(CANNOT_DIG) || above.hasBlockEntity()) {
			return false; // the portal's frame and its lanterns stay standing
		}
		return !isChallenge(pos) && !isChallenge(pos.above());
	}

	private static boolean isChallenge(final BlockPos pos) {
		return sk.kormos.wardenway.block.PocketDimensionBoss.getRemainingPhaseBlocks().contains(pos)
				|| sk.kormos.wardenway.block.PocketDimensionBoss.isHoeProtected(pos)
				|| sk.kormos.wardenway.block.PocketDimensionBoss.getShriekerPositions().contains(pos);
	}

	// The shriek doesn't wait for its turn among the actions (nor for a target it would attack - a creative player is none):
	// as soon as it is idle below the next mark, it shrieks if any player is near. Returns true when it started.
	private boolean tryShriek(final ServerLevel level) {
		if (getAction() != IDLE || this.shrieks >= SHRIEK_AT_HEALTH.length || this.getHealth() > this.getMaxHealth() * SHRIEK_AT_HEALTH[this.shrieks]) {
			return false;
		}
		Player near = level.getNearestPlayer(this, TARGET_RANGE);
		if (near == null || near.isSpectator()) {
			return false;
		}
		startAction(SHRIEK, near);
		this.shrieks++;
		return true;
	}

	// v1.5.1: head back, arms up, a long shriek - then a sonic boom shoots straight up and silences every bow around (ColossusShriek).
	private int shriekTick(final ServerLevel level, final int tick) {
		// v1.5.2 Lonzi: scarier - a dinosaur's scream: the Warden's roar pitched up, layered with a Ravager and the Ender Dragon
		if (tick == 0 || tick == 12) {
			playLoud(level, SoundEvents.WARDEN_ROAR, 1.25F);
			playLoud(level, SoundEvents.RAVAGER_ROAR, 1.5F);
			playLoud(level, SoundEvents.ENDER_DRAGON_GROWL, 1.35F);
		}
		if (tick % 8 == 0 && tick < SHRIEK_BOOM_TICK) {
			shakeScreens(level);
		}
		if (tick == SHRIEK_BOOM_TICK) {
			playLoud(level, SoundEvents.WARDEN_SONIC_BOOM, 0.5F);
			playLoud(level, SoundEvents.ENDER_DRAGON_GROWL, 0.8F);
			this.boomShowTicks = SHRIEK_BOOM_SHOW_TICKS;
			shakeScreens(level);
			for (ServerPlayer player : level.players()) {
				if (player.distanceToSqr(this) <= TARGET_RANGE * TARGET_RANGE && !player.isSpectator()) {
					ColossusShriek.lock(player, this.getUUID());
				}
			}
		}
		return SHRIEK_TICKS;
	}

	private void affectPlayersNear(final ServerLevel level, final MobEffectInstance... effects) {
		for (ServerPlayer player : level.players()) {
			if (player.distanceToSqr(this) <= SHAKE_RANGE * SHAKE_RANGE && !player.isCreative() && !player.isSpectator()) {
				for (MobEffectInstance effect : effects) {
					player.addEffect(new MobEffectInstance(effect), this);
				}
			}
		}
	}

	// A group of monsters around the player: 22 % 2-3 Strays, 22 % 3-4 Spiders, 14 % 1-2 Breezes, 16 % 1-2 Pillagers,
	// 12 % a Vex, 12 % an Enderman, 2 % a Ravager.
	private void spawnReinforcements(final ServerLevel level, final Player target) {
		int roll = this.random.nextInt(100);
		net.minecraft.world.entity.EntityType<? extends Mob> type;
		int count;
		if (roll < 22) {
			type = net.minecraft.world.entity.EntityTypes.STRAY;
			count = 2 + this.random.nextInt(2);
		} else if (roll < 44) {
			type = net.minecraft.world.entity.EntityTypes.SPIDER;
			count = 3 + this.random.nextInt(2);
		} else if (roll < 58) {
			type = net.minecraft.world.entity.EntityTypes.BREEZE;
			count = 1 + this.random.nextInt(2);
		} else if (roll < 74) {
			type = net.minecraft.world.entity.EntityTypes.PILLAGER;
			count = 1 + this.random.nextInt(2);
		} else if (roll < 86) {
			type = net.minecraft.world.entity.EntityTypes.VEX;
			count = 1;
		} else if (roll < 98) {
			type = net.minecraft.world.entity.EntityTypes.ENDERMAN;
			count = 1;
		} else {
			type = net.minecraft.world.entity.EntityTypes.RAVAGER;
			count = 1;
		}
		for (int i = 0; i < count; i++) {
			double angle = this.random.nextDouble() * Math.PI * 2.0;
			double distance = 8.0 + this.random.nextDouble() * 8.0;
			int x = Mth.floor(target.getX() + Math.cos(angle) * distance);
			int z = Mth.floor(target.getZ() + Math.sin(angle) * distance);
			int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			Mob mob = type.create(level, EntitySpawnReason.REINFORCEMENT);
			if (mob == null) {
				continue;
			}
			BlockPos at = new BlockPos(x, y, z);
			mob.snapTo(x + 0.5, y, z + 0.5, this.random.nextFloat() * 360.0F, 0.0F);
			mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.REINFORCEMENT, null);
			mob.addTag(ADD_TAG);
			mob.setPersistenceRequired();
			mob.setTarget(target);
			level.addFreshEntityWithPassengers(mob);
			level.sendParticles(ParticleTypes.SCULK_SOUL, x + 0.5, y + 0.5, z + 0.5, 12, 0.4, 0.6, 0.4, 0.03);
		}
		level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.HOSTILE, 1.0F, 0.6F);
	}

	// v1.5.1: with the Colossus its reinforcements die, and every bow it silenced works again.
	@Override
	public void die(final DamageSource source) {
		super.die(source);
		if (this.level() instanceof ServerLevel level) {
			for (Mob add : level.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(Mob.class), mob -> mob.entityTags().contains(ADD_TAG) && mob.isAlive())) {
				add.kill(level);
			}
			ColossusShriek.release(level.getServer(), this.getUUID());
		}
	}

	@Override
	protected void addAdditionalSaveData(final net.minecraft.world.level.storage.ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("Shrieks", this.shrieks);
		if (this.home != null) {
			output.putIntArray("Home", new int[] { this.home.getX(), this.home.getY(), this.home.getZ() });
		}
	}

	@Override
	protected void readAdditionalSaveData(final net.minecraft.world.level.storage.ValueInput input) {
		super.readAdditionalSaveData(input);
		this.shrieks = input.getIntOr("Shrieks", input.getBooleanOr("Shrieked", false) ? SHRIEK_AT_HEALTH.length : 0);
		input.getIntArray("Home").filter(home -> home.length == 3).ifPresent(home -> this.home = new net.minecraft.core.BlockPos(home[0], home[1], home[2]));
	}

	// A second of standing still, head reeling, after the charge.
	private int dazedTick(final ServerLevel level, final int tick) {
		if (tick % 5 == 0) {
			Vec3 head = this.position().add(0.0, HEART_HEIGHT + 2.0, 0.0);
			level.sendParticles(ParticleTypes.CRIT, head.x, head.y, head.z, 4, 0.8, 0.3, 0.8, 0.05);
		}
		return DAZED_TICKS;
	}

	private int beamTick(final ServerLevel level, final int tick, final @Nullable Player target) {
		Vec3 heart = this.position().add(0.0, HEART_HEIGHT, 0.0);
		if (tick == 0 || tick == 30) {
			playLoud(level, SoundEvents.WARDEN_SONIC_CHARGE, tick == 0 ? 0.5F : 0.65F);
		}
		if (tick < BEAM_FIRE_TICK && tick % 2 == 0) {
			level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, heart.x, heart.y, heart.z, 3, 2.5, 2.5, 2.5, 0.0);
		}
		if (tick == BEAM_FIRE_TICK && this.beamAim != null) {
			fireBeam(level, heart, this.beamAim.subtract(heart).normalize());
		}
		return BEAM_TICKS;
	}

	private void fireBeam(final ServerLevel level, final Vec3 from, final Vec3 direction) {
		for (double step = 2.0; step < BEAM_RANGE; step += 1.5) {
			Vec3 point = from.add(direction.scale(step));
			level.sendParticles(ParticleTypes.SONIC_BOOM, point.x, point.y, point.z, 1, 0.0, 0.0, 0.0, 0.0);
		}
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(BEAM_RANGE), this::canHurt)) {
			Vec3 offset = victim.getBoundingBox().getCenter().subtract(from);
			double along = offset.dot(direction);
			if (along > 0.0 && along < BEAM_RANGE && offset.subtract(direction.scale(along)).length() <= BEAM_WIDTH
					&& victim.hurtServer(level, this.damageSources().sonicBoom(this), BEAM_DAMAGE)) {
				victim.setDeltaMovement(direction.x * 2.0, 0.6, direction.z * 2.0);
				victim.syncVelocity = true;
			}
		}
		playLoud(level, SoundEvents.WARDEN_SONIC_BOOM, 0.7F);
		shakeScreens(level);
	}

	// Players (not in creative) and their side: pets, golems, helpers. Never other monsters.
	private boolean canHurt(final LivingEntity entity) {
		return entity != this && entity.isAlive() && !(entity instanceof Enemy)
				&& !(entity instanceof Player player && (player.isCreative() || player.isSpectator()));
	}

	// A ring of sculk on the ground; a negative speed makes it rush inward (the pull).
	private void spawnRing(final ServerLevel level, final Vec3 center, final double radius, final double speed) {
		int points = (int) (radius * 5.0);
		for (int i = 0; i < points; i++) {
			double angle = Math.PI * 2.0 * i / points;
			double dx = Math.cos(angle);
			double dz = Math.sin(angle);
			level.sendParticles(speed == 0.0 ? ParticleTypes.SCULK_CHARGE_POP : ParticleTypes.SCULK_SOUL,
					center.x + dx * radius, center.y + 0.3, center.z + dz * radius, 0, dx * speed, 0.02, dz * speed, 1.0);
		}
	}

	// A short camera jolt for everyone near: the same tilt the game shows when you take a hit, without the damage.
	private void shakeScreens(final ServerLevel level) {
		for (ServerPlayer player : level.players()) {
			if (player.distanceToSqr(this) <= SHAKE_RANGE * SHAKE_RANGE) {
				player.connection.send(new ClientboundHurtAnimationPacket(player));
			}
		}
	}

	private void playLoud(final ServerLevel level, final SoundEvent sound, final float pitch) {
		level.playSound(null, this.getX(), this.getY() + 3.0, this.getZ(), sound, SoundSource.HOSTILE, 5.0F, pitch);
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return SoundEvents.WARDEN_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(final DamageSource source) {
		return SoundEvents.WARDEN_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.WARDEN_DEATH;
	}

	@Override
	protected void playStepSound(final BlockPos pos, final BlockState state) {
		this.playSound(SoundEvents.WARDEN_STEP, 6.0F, 0.5F);
	}

	@Override
	public float getVoicePitch() {
		return 0.55F;
	}

	@Override
	protected float getSoundVolume() {
		return 4.0F;
	}
}
