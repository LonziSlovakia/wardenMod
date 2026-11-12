package sk.kormos.wardenway.entity;

import java.util.EnumSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Deque;
import java.util.ArrayDeque;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.VibrationParticleOption;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.BlockPositionSource;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import sk.kormos.wardenway.block.ModDimensions;
import sk.kormos.wardenway.item.ModDataComponents;
import sk.kormos.wardenway.item.ModItems;

/**
 * Sculk Wisp: a small glowing companion that flies like an Allay. Follows its owner and every PING_TICKS
 * sends a vibration toward the closest ore within PING_RADIUS - the ore lights up and shakes when the wave
 * arrives (WispOreGlow). Wild ones drift over the Sculk Realm and have no owner until released from a bucket.
 *
 * Right-click with: a Bucket = catch it (the only way to carry one), any pickaxe = pings off/on,
 * an Echo Shard = it spits out a second adult Wisp, an Amethyst Shard = it becomes an Amethyst Wisp (purple tendril
 * tips, for good) and sends a wave through all ores around, a Lead = vanilla leash (Entity#interact, keeps it put).
 */
public class SculkWisp extends PathfinderMob {
	private static final int PING_TICKS = 20 * 30;
	private static final int PING_RADIUS = 8;
	private static final int REALM_PING_RADIUS = 16; // Lonzi: twice as far in the Sculk Realm
	private static final double WILD_AUDIENCE_RANGE = 60.0;
	// Amethyst Wisp: its ping hits the nearest ore like a normal one, then a "Mexican wave" runs through that
	// vein only - from ore to touching ore, never across stone - each glow fading out behind it.
	// One ore after another, each with its own sound, so the chimes can be counted = ores in the vein.
	private static final int WAVE_STEP_TICKS = 6; // v1.4 slower (was 4)
	private static final int WAVE_MAX_TICKS = 100;
	private static final int WAVE_MAX_ORES = 64;
	private static final int PING_FLIGHT_TICKS = 25;
	private static final int DUPLICATE_COOLDOWN_TICKS = 20 * 30;
	private static final double FOLLOW_START_DISTANCE = 5.0;
	private static final double FOLLOW_SPEED = 2.0;
	private static final double TELEPORT_DISTANCE = 24.0;
	private static final double SPIT_SPEED = 0.45;
	private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "ores"));

	private static final EntityDataAccessor<Boolean> AMETHYST = SynchedEntityData.defineId(SculkWisp.class, EntityDataSerializers.BOOLEAN);

	private @Nullable UUID owner;
	private boolean pingsOff;
	private int duplicateCooldown;

	public SculkWisp(final EntityType<? extends SculkWisp> type, final Level level) {
		super(type, level);
		this.moveControl = new FlyingMoveControl<>(this, 20, true);
		this.setNoGravity(true);
		this.setPersistenceRequired();
	}

	// Same flight numbers as the Allay.
	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 10.0)
				.add(Attributes.FLYING_SPEED, 0.1F)
				.add(Attributes.MOVEMENT_SPEED, 0.1F);
	}

	@Override
	protected PathNavigation createNavigation(final Level level) {
		FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
		navigation.setCanOpenDoors(false);
		navigation.setCanFloat(true);
		navigation.setRequiredPathLength(48.0F);
		return navigation;
	}

	@Override
	public void travel(final Vec3 input) {
		this.travelFlying(input, this.getSpeed());
	}

	@Override
	protected void checkFallDamage(final double ya, final boolean onGround, final BlockState onState, final BlockPos pos) {
		// flying, never takes fall damage
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(1, new FollowOwnerGoal(this));
		this.goalSelector.addGoal(3, new WaterAvoidingRandomFlyingGoal(this, 1.0));
	}

	public void setOwner(final UUID owner) {
		this.owner = owner;
	}

	public boolean isAmethyst() {
		return this.entityData.get(AMETHYST);
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(AMETHYST, false);
	}

	public boolean arePingsOff() {
		return this.pingsOff;
	}

	public void setPingsOff(final boolean pingsOff) {
		this.pingsOff = pingsOff;
	}

	private @Nullable Player ownerPlayer() {
		return this.owner == null ? null : this.level().getPlayerByUUID(this.owner);
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.duplicateCooldown > 0) {
			this.duplicateCooldown--;
		}
		if (this.tickCount % PING_TICKS == 0 && !this.pingsOff && hasAudience(level)) {
			if (isAmethyst()) {
				sendWave(level);
			} else {
				pingNearestOre(level, false);
			}
		}
	}

	// Its owner is somewhere, or - for a wild Wisp of the Sculk Realm - any player is close enough to follow the wave.
	private boolean hasAudience(final ServerLevel level) {
		return ownerPlayer() != null || level.getNearestPlayer(this, WILD_AUDIENCE_RANGE) != null;
	}

	private static int pingRadius(final ServerLevel level) {
		return level.dimension() == ModDimensions.POCKET ? REALM_PING_RADIUS : PING_RADIUS;
	}

	// Returns the pinged ore, null when there is none in range.
	private @Nullable BlockPos pingNearestOre(final ServerLevel level, final boolean amethyst) {
		BlockPos ore = findNearestOre(level, this.blockPosition(), pingRadius(level));
		if (ore != null) {
			level.sendParticles(new VibrationParticleOption(new BlockPositionSource(ore), PING_FLIGHT_TICKS),
					this.getX(), this.getY() + 0.25, this.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
			// A low Allay giggle: clearly not a sculk sensor, and quiet. The soft "ding" is in WispOreGlow.
			level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ALLAY_AMBIENT_WITH_ITEM, SoundSource.NEUTRAL, 0.35F, 0.7F);
			WispOreGlow.schedule(level, ore, PING_FLIGHT_TICKS, amethyst);
		}
		return ore;
	}

	private static @Nullable BlockPos findNearestOre(final ServerLevel level, final BlockPos center, final int radius) {
		List<BlockPos> ores = findOres(level, center, radius);
		return ores.isEmpty() ? null : ores.getFirst();
	}

	// All ores within radius, closest first.
	private static List<BlockPos> findOres(final ServerLevel level, final BlockPos center, final int radius) {
		List<BlockPos> ores = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
			if (pos.distSqr(center) <= (double) radius * radius && level.getBlockState(pos).is(ORES)) {
				ores.add(pos.immutable());
			}
		}
		ores.sort(Comparator.comparingDouble(pos -> pos.distSqr(center)));
		return ores;
	}

	// Exactly the normal ping (vibration, giggle, the hit ore shakes in cyan with its "ding") plus a few sparkles,
	// and then the Mexican wave through the ores touching the hit one (faces, edges, corners), never across
	// stone: closest first, one ore every WAVE_STEP_TICKS with one chime each. Ding + chimes = ores in the vein.
	private void sendWave(final ServerLevel level) {
		level.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 0.25, this.getZ(), 8, 0.15, 0.15, 0.15, 0.04);
		BlockPos first = pingNearestOre(level, true);
		if (first == null) {
			return;
		}

		level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, 0.4F, 1.2F);
		List<BlockPos> vein = new ArrayList<>(connectedOres(level, first).keySet()); // in the order the wave reaches them
		// the whole wave lasts at most WAVE_MAX_TICKS (5 s): a big vein just runs faster, every ore still chimes once
		int step = vein.size() < 2 ? WAVE_STEP_TICKS : Math.max(1, Math.min(WAVE_STEP_TICKS, WAVE_MAX_TICKS / (vein.size() - 1)));
		for (int i = 1; i < vein.size(); i++) {
			WispOreGlow.scheduleSoft(level, vein.get(i), PING_FLIGHT_TICKS + i * step, i);
		}
	}

	// Ores connected to start through other ores, with how many steps away each one is (at most WAVE_MAX_ORES).
	private static Map<BlockPos, Integer> connectedOres(final ServerLevel level, final BlockPos start) {
		Map<BlockPos, Integer> steps = new LinkedHashMap<>();
		Deque<BlockPos> queue = new ArrayDeque<>(List.of(start));
		steps.put(start, 0);
		while (!queue.isEmpty() && steps.size() < WAVE_MAX_ORES) {
			BlockPos pos = queue.poll();
			for (BlockPos next : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
				if (!steps.containsKey(next) && level.getBlockState(next).is(ORES) && steps.size() < WAVE_MAX_ORES) {
					steps.put(next.immutable(), steps.get(pos) + 1);
					queue.add(next.immutable());
				}
			}
		}
		return steps;
	}

	@Override
	protected InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		boolean handled = held.is(Items.BUCKET) || held.is(ItemTags.PICKAXES) || held.is(Items.ECHO_SHARD) || held.is(Items.AMETHYST_SHARD) && !isAmethyst(); // v1.4: an Amethyst Wisp takes no more shards
		if (!handled) {
			return super.mobInteract(player, hand);
		}

		if (this.level() instanceof ServerLevel level) {
			if (held.is(Items.BUCKET)) {
				catchInBucket(player, hand, held);
			} else if (held.is(Items.ECHO_SHARD)) {
				spitTwin(level, player, held);
			} else if (held.is(Items.AMETHYST_SHARD)) {
				eatAmethyst(level, player, held);
			} else {
				togglePings(level, player);
			}
		}
		return InteractionResult.SUCCESS;
	}

	private void catchInBucket(final Player player, final InteractionHand hand, final ItemStack bucket) {
		ItemStack filled = new ItemStack(ModItems.SCULK_WISP_BUCKET);
		filled.set(ModDataComponents.WISP_PINGS_OFF, this.pingsOff);
		player.setItemInHand(hand, ItemUtils.createFilledResult(bucket, player, filled));
		this.playSound(SoundEvents.BUCKET_FILL_AXOLOTL, 1.0F, 1.2F);
		this.discard();
	}

	private void togglePings(final ServerLevel level, final Player player) {
		this.pingsOff = !this.pingsOff;
		level.playSound(null, this.getX(), this.getY(), this.getZ(), this.pingsOff ? SoundEvents.SCULK_CLICKING_STOP : SoundEvents.SCULK_CLICKING, SoundSource.NEUTRAL, 1.0F, 1.0F);
		tell(player, Component.translatable(this.pingsOff ? "entity.wardenheart.sculk_wisp.off" : "entity.wardenheart.sculk_wisp.on"));
	}

	// An adult twin straight away, no baby. One shard, then a cooldown so a stack can't flood the base.
	private void spitTwin(final ServerLevel level, final Player player, final ItemStack shard) {
		if (this.duplicateCooldown > 0) {
			tell(player, Component.translatable("entity.wardenheart.sculk_wisp.tired"));
			return;
		}

		SculkWisp twin = ModEntities.SCULK_WISP.create(level, EntitySpawnReason.BREEDING);
		if (twin == null) {
			return;
		}

		twin.setOwner(player.getUUID());
		twin.setPingsOff(this.pingsOff);
		twin.duplicateCooldown = DUPLICATE_COOLDOWN_TICKS; // a newborn can't be duplicated right away either
		twin.setPos(this.getX(), this.getY() + 0.2, this.getZ());
		twin.setDeltaMovement(this.getLookAngle().scale(SPIT_SPEED).add(0.0, 0.15, 0.0));
		level.addFreshEntity(twin);
		if (!player.hasInfiniteMaterials()) {
			shard.shrink(1);
		}
		this.duplicateCooldown = DUPLICATE_COOLDOWN_TICKS;
		level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ALLAY_THROW, SoundSource.NEUTRAL, 1.0F, 0.8F);
		level.sendParticles(ParticleTypes.SCULK_SOUL, this.getX(), this.getY() + 0.3, this.getZ(), 10, 0.2, 0.2, 0.2, 0.03);
	}

	// One shard: it turns into an Amethyst Wisp for good (its pings become waves) and sends a wave right away.
	private void eatAmethyst(final ServerLevel level, final Player player, final ItemStack shard) {
		if (!player.hasInfiniteMaterials()) {
			shard.shrink(1);
		}
		if (!isAmethyst()) {
			this.entityData.set(AMETHYST, true);
			level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Items.AMETHYST_SHARD), this.getX(), this.getY() + 0.4, this.getZ(), 12, 0.2, 0.2, 0.2, 0.05);
			level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.0F, 1.0F);
		}
		sendWave(level);
	}

	private static void tell(final Player player, final Component message) {
		if (player instanceof ServerPlayer serverPlayer) {
			serverPlayer.sendOverlayMessage(message);
		}
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.storeNullable("Owner", UUIDUtil.CODEC, this.owner);
		output.putBoolean("PingsOff", this.pingsOff);
		output.putBoolean("Amethyst", isAmethyst());
		output.putInt("DuplicateCooldown", this.duplicateCooldown);
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.owner = input.read("Owner", UUIDUtil.CODEC).orElse(null);
		this.pingsOff = input.getBooleanOr("PingsOff", false);
		this.entityData.set(AMETHYST, input.getBooleanOr("Amethyst", false));
		this.duplicateCooldown = input.getIntOr("DuplicateCooldown", 0);
	}

	private static final class FollowOwnerGoal extends Goal {
		private final SculkWisp wisp;

		private FollowOwnerGoal(final SculkWisp wisp) {
			this.wisp = wisp;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE));
		}

		@Override
		public boolean canUse() {
			Player owner = this.wisp.ownerPlayer();
			return owner != null && !this.wisp.isLeashed() && this.wisp.distanceToSqr(owner) > FOLLOW_START_DISTANCE * FOLLOW_START_DISTANCE;
		}

		@Override
		public void tick() {
			Player owner = this.wisp.ownerPlayer();
			if (owner == null) {
				return;
			}

			if (this.wisp.distanceToSqr(owner) > TELEPORT_DISTANCE * TELEPORT_DISTANCE) {
				this.wisp.teleportTo(owner.getX(), owner.getY() + 1.5, owner.getZ());
				this.wisp.getNavigation().stop();
			} else {
				this.wisp.getNavigation().moveTo(owner.getX(), owner.getY() + 1.6, owner.getZ(), FOLLOW_SPEED);
			}
		}
	}
}
