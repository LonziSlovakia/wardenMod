package sk.kormos.wardenway.entity;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Sculk Tyrant's blue soul fireball (12-15): flies straight, hurts what it hits and bursts in a small blast that throws
 * things back - but never breaks or burns a block. No model, it is all soul-fire particles (client tick + the trail).
 */
public class SoulFireball extends AbstractHurtingProjectile {
	public static final float HIT_DAMAGE = 7.0F;
	public static final float BLAST_DAMAGE = 4.0F;
	public static final double BLAST_RADIUS = 2.5;
	private static final int MAX_AGE = 200;

	public SoulFireball(final EntityType<? extends SoulFireball> type, final Level level) {
		super(type, level);
	}

	public SoulFireball(final Level level, final LivingEntity owner, final Vec3 direction) {
		super(ModEntities.SOUL_FIREBALL, owner, direction, level);
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level().isClientSide()) {
			for (int i = 0; i < 3; i++) {
				this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, this.getX() + (this.random.nextDouble() - 0.5) * 0.5,
						this.getY() + this.random.nextDouble() * 0.5, this.getZ() + (this.random.nextDouble() - 0.5) * 0.5, 0.0, 0.01, 0.0);
			}
			if (this.random.nextInt(3) == 0) {
				this.level().addParticle(ParticleTypes.SOUL, this.getX(), this.getY() + 0.25, this.getZ(), 0.0, 0.02, 0.0);
			}
		} else if (this.tickCount > MAX_AGE) {
			this.discard();
		}
	}

	@Override
	protected ParticleOptions getTrailParticle() {
		return ParticleTypes.SOUL_FIRE_FLAME;
	}

	@Override
	protected boolean shouldBurn() {
		return false;
	}

	@Override
	protected void onHitEntity(final EntityHitResult hit) {
		super.onHitEntity(hit);
		if (this.level() instanceof ServerLevel level && this.getOwner() instanceof LivingEntity owner) {
			hit.getEntity().hurtServer(level, this.damageSources().mobProjectile(this, owner), HIT_DAMAGE);
		}
	}

	// A blast without an Explosion: vanilla's would break blocks or need a per-version damage calculator to spare the boss.
	@Override
	protected void onHit(final HitResult hit) {
		super.onHit(hit);
		if (!(this.level() instanceof ServerLevel level)) {
			return;
		}
		Entity owner = this.getOwner();
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(BLAST_RADIUS),
				e -> e != owner && e.isAlive() && e.distanceTo(this) <= BLAST_RADIUS)) {
			victim.hurtServer(level, this.damageSources().mobProjectile(this, owner instanceof LivingEntity living ? living : null), BLAST_DAMAGE);
			Vec3 away = victim.position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
			victim.setDeltaMovement(victim.getDeltaMovement().add(away.x * 0.6, 0.35, away.z * 0.6));
			victim.syncVelocity = true;
		}
		level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY(), this.getZ(), 40, 0.6, 0.6, 0.6, 0.08);
		level.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY(), this.getZ(), 10, 0.5, 0.5, 0.5, 0.03);
		level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY(), this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
		level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.2F, 1.4F);
		this.discard();
	}
}
