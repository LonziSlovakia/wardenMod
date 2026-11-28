package sk.kormos.wardenway.entity;

import sk.kormos.wardenway.ModSounds;
import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import sk.kormos.wardenway.item.ModItems;

/**
 * Ice Wisp: frozen in a block of ice in some igloos (IglooPieceMixin). It can't be hurt or moved. Light at
 * least NEEDED_CAMPFIRES campfires within CAMPFIRE_RANGE and the ice melts, one phase every
 * SECONDS_PER_PHASE (3 phases, the shell gets smaller and clearer). Thawed, it flies to the nearest player,
 * laughs and is simply gone (no death) - leaving a Frozen Echo Shard behind.
 */
public class IceWisp extends PathfinderMob {
	// v1.4: in the basement (Lonzi), and only half of all igloos have one -> 0.4 of basements keeps it at ~1 igloo in 5
	public static final float IGLOO_CHANCE = 0.4F;
	public static final int FROZEN_PHASES = 3;
	public static final int SECONDS_PER_PHASE = 50;
	public static final int NEEDED_CAMPFIRES = 3;
	private static final int CAMPFIRE_RANGE = 4;
	private static final double FIND_PLAYER_RANGE = 32.0;
	private static final int MAX_FLIGHT_TICKS = 200;
	private static final int LAUGH_TICKS = 25;

	private static final EntityDataAccessor<Integer> DATA_PHASE = SynchedEntityData.defineId(IceWisp.class, EntityDataSerializers.INT);

	private int meltSeconds;
	private int flightTicks;
	private int laughTicks = -1;

	public IceWisp(final EntityType<? extends IceWisp> type, final Level level) {
		super(type, level);
		this.moveControl = new FlyingMoveControl<>(this, 20, true);
		this.setNoGravity(true);
		this.setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 10.0)
				.add(Attributes.FLYING_SPEED, 0.25F)
				.add(Attributes.MOVEMENT_SPEED, 0.2F);
	}

	@Override
	protected PathNavigation createNavigation(final Level level) {
		FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
		navigation.setCanFloat(true);
		return navigation;
	}

	// 3 = deep in ice ... 1 = a thin shell, 0 = free.
	public int getPhase() {
		return this.entityData.get(DATA_PHASE);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(DATA_PHASE, FROZEN_PHASES);
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (getPhase() > 0) {
			this.setDeltaMovement(Vec3.ZERO);
			if (this.tickCount % 20 == 0) {
				meltSecond(level);
			}
		} else {
			thawedTick(level);
		}
	}

	private void meltSecond(final ServerLevel level) {
		if (litCampfires(level) < NEEDED_CAMPFIRES) {
			return;
		}
		this.meltSeconds++;
		level.sendParticles(ParticleTypes.DRIPPING_WATER, this.getX(), this.getY() + 0.4, this.getZ(), 3, 0.35, 0.3, 0.35, 0.0);
		if (this.meltSeconds % 6 == 0) {
			level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.NEUTRAL, 0.8F, 1.0F);
		}
		if (this.meltSeconds >= SECONDS_PER_PHASE) {
			this.meltSeconds = 0;
			int phase = getPhase() - 1;
			this.entityData.set(DATA_PHASE, phase);
			level.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.vanilla("block.glass.break"), SoundSource.NEUTRAL, 0.7F, phase == 0 ? 1.4F : 0.7F);
			level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 0.5, this.getZ(), phase == 0 ? 40 : 15, 0.4, 0.4, 0.4, 0.05);
			if (phase == 0) {
				this.setPersistenceRequired();
				level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, SoundSource.NEUTRAL, 1.0F, 1.5F);
			}
		}
	}

	private int litCampfires(final ServerLevel level) {
		int lit = 0;
		BlockPos at = this.blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(at.offset(-CAMPFIRE_RANGE, -2, -CAMPFIRE_RANGE), at.offset(CAMPFIRE_RANGE, 2, CAMPFIRE_RANGE))) {
			BlockState state = level.getBlockState(pos);
			if (state.is(BlockTags.CAMPFIRES) && state.getValue(CampfireBlock.LIT)) {
				lit++;
			}
		}
		return lit;
	}

	// Free: off to the nearest player, a laugh, gone.
	private void thawedTick(final ServerLevel level) {
		if (this.laughTicks >= 0) {
			this.setDeltaMovement(Vec3.ZERO);
			this.setYRot(this.getYRot() + 25.0F); // a happy spin
			if (++this.laughTicks >= LAUGH_TICKS) {
				vanish(level);
			}
			return;
		}

		Player player = level.getNearestPlayer(this, FIND_PLAYER_RANGE);
		if (player == null || ++this.flightTicks > MAX_FLIGHT_TICKS || this.distanceTo(player) < 1.8) {
			startLaugh(level);
			return;
		}
		this.getMoveControl().setWantedPosition(player.getX(), player.getEyeY(), player.getZ(), 1.6);
		this.getLookControl().setLookAt(player);
		if (this.tickCount % 3 == 0) {
			level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 0.3, this.getZ(), 1, 0.1, 0.1, 0.1, 0.0);
		}
	}

	private void startLaugh(final ServerLevel level) {
		this.laughTicks = 0;
		level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WITCH_CELEBRATE, SoundSource.NEUTRAL, 1.0F, 1.9F);
		level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ALLAY_ITEM_TAKEN, SoundSource.NEUTRAL, 1.0F, 1.3F);
	}

	private void vanish(final ServerLevel level) {
		level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 0.3, this.getZ(), 30, 0.3, 0.3, 0.3, 0.08);
		level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.3, this.getZ(), 8, 0.2, 0.2, 0.2, 0.02);
		level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.0F, 1.6F);
		this.spawnAtLocation(level, new ItemStack(ModItems.FROZEN_ECHO_SHARD));
		this.discard();
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurtServer(level, source, damage);
	}

	@Override
	public boolean isPushable() {
		return getPhase() == 0;
	}

	@Override
	public boolean canBeCollidedWith(final @Nullable Entity other) {
		return getPhase() > 0 && this.isAlive(); // a solid block of ice
	}

	@Override
	public boolean removeWhenFarAway(final double distanceSqr) {
		return false;
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("Phase", getPhase());
		output.putInt("MeltSeconds", this.meltSeconds);
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.entityData.set(DATA_PHASE, input.getIntOr("Phase", FROZEN_PHASES));
		this.meltSeconds = input.getIntOr("MeltSeconds", 0);
	}
}
