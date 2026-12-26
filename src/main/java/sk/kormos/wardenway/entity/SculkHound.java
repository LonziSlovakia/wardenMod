package sk.kormos.wardenway.entity;

import sk.kormos.wardenway.ModSounds;
import java.util.EnumSet;
import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.ConversionType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;

import sk.kormos.wardenway.item.ModItems;
import sk.kormos.wardenway.item.WardenHornItem;
import sk.kormos.wardenway.item.WardenStun;
import sk.kormos.wardenway.mixin.WolfAccessor;

/**
 * Sculk Hound: a tamed wolf that had an Echo Shard thrown at it (convertNearbyWolves - the same kind of
 * "drop it and see" secret as the Double Claw). Still a wolf in every way - sits, wears wolf armor, has a
 * dyeable collar, eats meat - plus:
 *   - runs ahead of its owner in the direction they look, instead of trailing behind,
 *   - goes for hostile mobs on its own (never creepers), bites a bit harder,
 *   - its first bite stuns the target for 3 s, at most once every 10 s,
 *   - Echo Shards heal it, a Warden Heart gives it one revive (like a Totem; needs a new heart afterwards).
 */
public class SculkHound extends Wolf {
	private static final double ATTACK_DAMAGE = 6.0; // a tamed wolf has 4
	private static final double MAX_HEALTH = 50.0;  // a tamed wolf has 40
	private static final double MOVEMENT_SPEED = 0.4; // a wolf has 0.3
	private static final int STUN_TICKS = 60;
	private static final int STUN_COOLDOWN_TICKS = 200;
	private static final float SHARD_HEAL = 8.0F;
	private static final double LEAD_DISTANCE = 3.5;
	private static final double LEAD_TOLERANCE = 1.5;
	private static final double LEAD_SPEED = 1.35;
	private static final double LEAD_MAX_OWNER_DISTANCE = 12.0;
	private static final double CONVERT_DISTANCE = 1.5;
	private static final int CONVERT_CHECK_TICKS = 10;
	private static final int REVIVE_SPARKLE_TICKS = 40;

	private int stunCooldown;
	private boolean hasRevive;

	public SculkHound(final EntityType<? extends SculkHound> type, final Level level) {
		super(type, level);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		this.goalSelector.addGoal(6, new LeadOwnerGoal(this));
		this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false,
				(target, level) -> this.isTame() && !this.isOrderedToSit() && !(target instanceof Creeper)));
	}

	@Override
	protected void applyTamingSideEffects() {
		super.applyTamingSideEffects();
		if (this.isTame()) {
			this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(ATTACK_DAMAGE);
			this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(MAX_HEALTH);
			this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(MOVEMENT_SPEED);
			this.setHealth((float) MAX_HEALTH); // like vanilla's wolf, which sets 40 here
		}
	}

	@Override
	public boolean canMate(final Animal partner) {
		return false; // a pup would be a plain wolf
	}

	public boolean hasRevive() {
		return this.hasRevive;
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.stunCooldown > 0) {
			this.stunCooldown--;
		}
		if (this.hasRevive && this.tickCount % REVIVE_SPARKLE_TICKS == 0) {
			level.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + 0.5, getZ(), 1, 0.2, 0.2, 0.2, 0.0);
		}
	}

	@Override
	public boolean doHurtTarget(final ServerLevel level, final Entity target) {
		boolean hit = super.doHurtTarget(level, target);
		if (hit && this.stunCooldown == 0 && target instanceof LivingEntity living && WardenHornItem.canBeStunned(living)) {
			WardenStun.apply(living, STUN_TICKS);
			this.stunCooldown = STUN_COOLDOWN_TICKS;
			level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.NEUTRAL, 0.3F, 1.6F);
		}
		return hit;
	}

	@Override
	public InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		boolean heal = held.is(Items.ECHO_SHARD) && this.isTame() && this.getHealth() < this.getMaxHealth();
		boolean heart = held.is(ModItems.WARDEN_HEART) && this.isTame() && !this.hasRevive;
		if (!heal && !heart) {
			return super.mobInteract(player, hand);
		}

		if (this.level() instanceof ServerLevel level) {
			if (heal) {
				this.heal(SHARD_HEAL);
				level.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.8, getZ(), 3, 0.3, 0.2, 0.3, 0.0);
				this.playSound(SoundEvents.SCULK_BLOCK_CHARGE, 0.8F, 1.4F);
			} else {
				this.hasRevive = true;
				level.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + 0.5, getZ(), 20, 0.3, 0.4, 0.3, 0.05);
				this.playSound(SoundEvents.WARDEN_HEARTBEAT, 1.5F, 1.2F);
			}
			if (!player.hasInfiniteMaterials()) {
				held.shrink(1);
			}
		}
		return InteractionResult.SUCCESS;
	}

	// Called when it would die (ModEntities, ALLOW_DEATH): true = the heart was spent and it lives on.
	public boolean useRevive() {
		if (!this.hasRevive) {
			return false;
		}

		this.hasRevive = false;
		this.setHealth(this.getMaxHealth() / 2.0F);
		this.removeAllEffects();
		this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 1));
		this.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100, 1));
		this.level().broadcastEntityEvent(this, (byte) 35); // the Totem of Undying burst
		return true;
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("HasRevive", this.hasRevive);
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.hasRevive = input.getBooleanOr("HasRevive", false);
	}

	// Echo Shards lying next to a tamed adult wolf turn it into a Sculk Hound, Frozen Echo Shards into a Frost Hound (v1.5),
	// one shard each.
	public static void convertNearbyWolves(final ServerLevel level) {
		if (level.getGameTime() % CONVERT_CHECK_TICKS != 0) {
			return;
		}
		convertNearbyWolves(level, Items.ECHO_SHARD, ModEntities.SCULK_HOUND);
		convertNearbyWolves(level, ModItems.FROZEN_ECHO_SHARD, ModEntities.FROST_HOUND);
	}

	private static void convertNearbyWolves(final ServerLevel level, final net.minecraft.world.item.Item shardItem, final EntityType<? extends Wolf> into) {
		List<? extends ItemEntity> shards = level.getEntities(EntityTypeTest.forClass(ItemEntity.class),
				item -> item.onGround() && item.getItem().is(shardItem));
		for (ItemEntity shard : shards) {
			Wolf wolf = findWolf(level, shard);
			if (wolf != null && !shard.isRemoved()) {
				convert(level, wolf, into);
				ItemStack rest = shard.getItem().copy();
				rest.shrink(1);
				if (rest.isEmpty()) {
					shard.discard();
				} else {
					shard.setItem(rest);
				}
			}
		}
	}

	private static @Nullable Wolf findWolf(final ServerLevel level, final ItemEntity shard) {
		List<Wolf> wolves = level.getEntitiesOfClass(Wolf.class, shard.getBoundingBox().inflate(CONVERT_DISTANCE),
				wolf -> wolf.getType() == EntityTypes.WOLF && wolf.isTame() && !wolf.isBaby() && wolf.isAlive());
		return wolves.isEmpty() ? null : wolves.getFirst();
	}

	private static void convert(final ServerLevel level, final Wolf wolf, final EntityType<? extends Wolf> into) {
		Vec3 at = wolf.position();
		// 12-27 server crash (Lonzi, players in teams): single() takes wolf.getTeam(), and a tamed wolf answers with its
		// OWNER's team without being on it -> the conversion tries to take the wolf off that team and throws
		// IllegalStateException. Only the team the wolf itself is on moves over; a tamed hound shows its owner's team anyway.
		PlayerTeam ownTeam = level.getScoreboard().getPlayersTeam(wolf.getScoreboardName());
		wolf.convertTo(into, new ConversionParams(ConversionType.SINGLE, true, false, ownTeam), EntitySpawnReason.CONVERSION, hound -> {
			hound.setTame(true, true);
			hound.setOwnerReference(wolf.getOwnerReference());
			((WolfAccessor) hound).wardenheart$setCollarColor(wolf.getCollarColor());
			hound.setOrderedToSit(wolf.isOrderedToSit());
			hound.setInSittingPose(wolf.isOrderedToSit());
			hound.setHealth(hound.getMaxHealth());
		});
		if (into == ModEntities.FROST_HOUND) {
			level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_HURT_FREEZE, SoundSource.NEUTRAL, 1.0F, 0.8F);
			level.playSound(null, at.x, at.y, at.z, ModSounds.vanilla("block.glass.break"), SoundSource.NEUTRAL, 0.6F, 1.4F);
			level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + 0.5, at.z, 30, 0.3, 0.4, 0.3, 0.05);
		} else {
			level.playSound(null, at.x, at.y, at.z, SoundEvents.SCULK_BLOCK_CHARGE, SoundSource.NEUTRAL, 1.0F, 1.2F);
			level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + 0.5, at.z, 20, 0.3, 0.4, 0.3, 0.04);
		}
	}

	// Stays a few blocks ahead of the owner, in the direction they look. Lets go when the owner gets far
	// away, so the wolf's own follow goal can catch up (and teleport if needed).
	private static final class LeadOwnerGoal extends Goal {
		private final SculkHound hound;

		private LeadOwnerGoal(final SculkHound hound) {
			this.hound = hound;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		private @Nullable Vec3 spotAhead() {
			LivingEntity owner = this.hound.getOwner();
			if (owner == null || owner.isSpectator() || this.hound.isOrderedToSit() || this.hound.getTarget() != null || this.hound.isLeashed()
					|| this.hound.distanceToSqr(owner) > LEAD_MAX_OWNER_DISTANCE * LEAD_MAX_OWNER_DISTANCE) {
				return null;
			}

			Vec3 look = owner.getLookAngle();
			Vec3 flat = new Vec3(look.x, 0.0, look.z);
			return flat.lengthSqr() < 1.0E-4 ? null : owner.position().add(flat.normalize().scale(LEAD_DISTANCE));
		}

		@Override
		public boolean canUse() {
			Vec3 spot = spotAhead();
			return spot != null && this.hound.distanceToSqr(spot) > LEAD_TOLERANCE * LEAD_TOLERANCE;
		}

		@Override
		public void tick() {
			Vec3 spot = spotAhead();
			if (spot != null) {
				this.hound.getNavigation().moveTo(spot.x, spot.y, spot.z, LEAD_SPEED);
			}
		}

		@Override
		public void stop() {
			this.hound.getNavigation().stop();
		}
	}
}
