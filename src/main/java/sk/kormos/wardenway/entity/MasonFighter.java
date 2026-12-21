package sk.kormos.wardenway.entity;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;

import sk.kormos.wardenway.item.ModItems;

/**
 * 12-20 second round (Lonzi): the Mason's last level, the fighter (upgrade: Rosite on a miner). A teammate like a tamed wolf: it
 * follows its owner and attacks hostile mobs - what attacks the owner, what the owner hits, and monsters nearby (not creepers,
 * endermen, zombified piglins, wardens or bosses on its own). Damage like a player with a Rosite upgrade: the sword in its hand
 * + 10, a bare fist 11 (the Rosite bracelet's +10). With a bow in its other hand it shoots what flies or shoots back (blazes,
 * ghasts, the dragon, skeletons, strays, spiders, vexes, phantoms, witches, breezes, shulkers...) and whatever is out of reach.
 * Orders (TuffMason.mobInteract): empty hand = follow me / stay here; a Plan on a cushion = go sit on it (home), and it guards the
 * place: a monster comes within GUARD_RADIUS -> it gets up, fights, and sits back down. A Plan on the Mason = back to work.
 */
public final class MasonFighter {
	public static final int WORK = 0;    // the jobs around its chest, like before the upgrade
	public static final int FOLLOW = 1;
	public static final int SIT = 2;     // on a cushion
	public static final int STAY = 3;    // on the spot where it was told

	public static final double FIST_DAMAGE = 11.0;  // 1 + the Rosite bracelet's 10; a sword adds its own damage on top
	public static final double FIGHTER_HEALTH = 80.0;
	static final int GUARD_RADIUS = 12;
	private static final double FOLLOW_START = 6.0;
	private static final double FOLLOW_STOP = 3.0;
	private static final double TELEPORT_DISTANCE = 24.0;
	private static final double CALL_RANGE = 32.0;     // how far a Plan on a cushion reaches its Mason
	private static final double BOW_RANGE = 14.0;
	private static final int MELEE_COOLDOWN = 12;      // a sword swing every 0.6 s, like a player's
	private static final int BOW_COOLDOWN = 30;
	private static final int OWNER_MEMORY_TICKS = 100;
	private static final Set<EntityType<?>> SHOOT_AT = Set.of(EntityTypes.BLAZE, EntityTypes.GHAST, EntityTypes.ENDER_DRAGON, EntityTypes.SPIDER,
			EntityTypes.CAVE_SPIDER, EntityTypes.VEX, EntityTypes.PHANTOM, EntityTypes.BREEZE, EntityTypes.SHULKER);

	private MasonFighter() {
	}

	// A Plan on a cushion sends its owner's nearest fighter there to sit.
	public static void register() {
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (!(entity instanceof Cushion cushion) || !player.getItemInHand(hand).is(ModItems.MASON_PLAN)) {
				return InteractionResult.PASS;
			}
			if (!(level instanceof ServerLevel serverLevel)) {
				return InteractionResult.SUCCESS;
			}
			// 12-20 Lonzi (3rd round): every Mason, not only the fighter - the nearest one of yours. A fighter sits there and guards,
			// any other Mason takes it as its bed: it sleeps on it at night.
			TuffMason mason = serverLevel.getEntitiesOfClass(TuffMason.class, cushion.getBoundingBox().inflate(CALL_RANGE),
							m -> player.getUUID().equals(m.getOwner()))
					.stream().min(Comparator.comparingDouble(m -> m.distanceToSqr(cushion))).orElse(null);
			if (mason == null) {
				tell(player, Component.translatable("entity.wardenheart.tuff_mason.no_fighter"));
			} else if (mason.isFighter()) {
				mason.orderSit(cushion);
				tell(player, Component.translatable("entity.wardenheart.tuff_mason.sit"));
			} else {
				mason.setBed(cushion);
				tell(player, Component.translatable("entity.wardenheart.tuff_mason.bed"));
			}
			return InteractionResult.SUCCESS;
		});
	}

	static void tell(final Player player, final Component message) {
		if (player instanceof ServerPlayer serverPlayer) {
			serverPlayer.sendOverlayMessage(message);
		}
	}

	// Monsters it attacks on its own. Creepers would blow up its owner's base, endermen and zombified piglins are neutral,
	// a warden or a boss is the owner's call (OwnerTargetGoal still follows the owner into those fights).
	static boolean isFoe(final LivingEntity entity) {
		return entity instanceof Enemy && entity.isAlive() && !(entity instanceof Creeper) && !(entity instanceof Enderman)
				&& !(entity instanceof ZombifiedPiglin) && !(entity instanceof Warden) && !(entity instanceof SculkColossus)
				&& !(entity instanceof SculkTyrant) && entity.getType() != EntityTypes.ENDER_DRAGON && entity.getType() != EntityTypes.WITHER;
	}

	// The bow is for what flies or shoots back, and anything the fist can't reach.
	static boolean wantsBow(final TuffMason mason, final LivingEntity target) {
		return target instanceof RangedAttackMob || SHOOT_AT.contains(target.getType()) || target.getY() > mason.getY() + 2.5;
	}

	private static @Nullable Player owner(final TuffMason mason) {
		return mason.getOwner() == null ? null : mason.level().getPlayerByUUID(mason.getOwner());
	}

	// Picks the target: who hurt the owner, who the owner hit, then the nearest monster in sight. Following it looks around its
	// owner; sitting or staying it guards GUARD_RADIUS around its spot.
	static final class FoeTargetGoal extends TargetGoal {
		private final TuffMason mason;
		private @Nullable LivingEntity pick;

		FoeTargetGoal(final TuffMason mason) {
			super(mason, false);
			this.mason = mason;
			this.setFlags(EnumSet.of(Goal.Flag.TARGET));
		}

		@Override
		public boolean canUse() {
			if (!this.mason.isFighter() || this.mason.getGuard() == WORK && this.mason.getRandom().nextInt(10) != 0) {
				return false;
			}
			this.pick = choose();
			return this.pick != null;
		}

		private @Nullable LivingEntity choose() {
			Player owner = owner(this.mason);
			if (owner != null && this.mason.getGuard() == FOLLOW && owner.distanceToSqr(this.mason) < 32 * 32) {
				LivingEntity attacker = owner.getLastHurtByMob();
				if (attacker != null && attacker.isAlive() && attacker != this.mason && owner.tickCount - owner.getLastHurtByMobTimestamp() < OWNER_MEMORY_TICKS) {
					return attacker;
				}
				LivingEntity hit = owner.getLastHurtMob();
				if (hit != null && hit.isAlive() && hit != this.mason && !(hit instanceof Player)
						&& owner.tickCount - owner.getLastHurtMobTimestamp() < OWNER_MEMORY_TICKS && !(hit instanceof TuffMason)) {
					return hit;
				}
			}
			BlockPos center = this.mason.getGuard() == SIT || this.mason.getGuard() == STAY ? this.mason.getSpot() : null;
			AABB box = center != null ? new AABB(center).inflate(GUARD_RADIUS) : this.mason.getBoundingBox().inflate(GUARD_RADIUS, 6, GUARD_RADIUS);
			return this.mason.level().getEntitiesOfClass(LivingEntity.class, box, MasonFighter::isFoe).stream()
					.filter(this.mason::hasLineOfSight)
					.min(Comparator.comparingDouble(this.mason::distanceToSqr)).orElse(null);
		}

		@Override
		public void start() {
			this.mason.setTarget(this.pick);
			if (this.mason.isPassenger()) {
				this.mason.stopRiding(); // up from the cushion
			}
			super.start();
		}
	}

	// Melee with the sword (or fist), or shoots with the bow in its other hand.
	static final class FightGoal extends Goal {
		private final TuffMason mason;
		private int cooldown;
		private int repath;

		FightGoal(final TuffMason mason) {
			this.mason = mason;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			LivingEntity target = this.mason.getTarget();
			return this.mason.isFighter() && target != null && target.isAlive() && this.mason.distanceToSqr(target) < 40 * 40;
		}

		@Override
		public void stop() {
			this.mason.setTarget(null);
			this.mason.getNavigation().stop();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			LivingEntity target = this.mason.getTarget();
			if (target == null || !(this.mason.level() instanceof ServerLevel level)) {
				return;
			}
			this.mason.getLookControl().setLookAt(target, 30.0F, 30.0F);
			this.cooldown = Math.max(0, this.cooldown - 1);
			this.repath = Math.max(0, this.repath - 1);
			boolean sees = this.mason.hasLineOfSight(target);
			if (!this.mason.getOffhandItem().isEmpty() && wantsBow(this.mason, target)) {
				if (this.mason.distanceToSqr(target) > BOW_RANGE * BOW_RANGE || !sees) {
					moveTo(target);
				} else {
					this.mason.getNavigation().stop();
					if (this.cooldown == 0) {
						shoot(level, target);
						this.cooldown = BOW_COOLDOWN;
					}
				}
				return;
			}
			moveTo(target);
			if (this.cooldown == 0 && this.mason.isWithinMeleeAttackRange(target) && sees) {
				this.mason.swingForAttack(InteractionHand.MAIN_HAND);
				this.mason.doHurtTarget(level, target);
				this.cooldown = MELEE_COOLDOWN;
			}
		}

		private void moveTo(final LivingEntity target) {
			if (this.repath == 0) {
				this.mason.getNavigation().moveTo(target, 1.2);
				this.repath = 8;
			}
		}

		// Like a skeleton's shot from the bow it holds (enchantments count); the arrow can't be picked up.
		private void shoot(final ServerLevel level, final LivingEntity target) {
			ItemStack bow = this.mason.getOffhandItem();
			ItemStack arrowItem = new ItemStack(Items.ARROW);
			AbstractArrow arrow = ProjectileUtil.getMobArrow(this.mason, arrowItem, 1.0F, bow);
			arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
			arrow.setBaseDamage(4.0); // 2 by default: a bit stronger, like a Power I bow
			double dx = target.getX() - this.mason.getX();
			double dy = target.getY(1.0 / 3.0) - arrow.getY();
			double dz = target.getZ() - this.mason.getZ();
			double flat = Math.sqrt(dx * dx + dz * dz);
			Projectile.spawnProjectileUsingShoot(arrow, level, arrowItem, dx, dy + flat * arrow.getTrajectoryCorrectionFactor(), dz, 1.6F, 2.0F);
			this.mason.swingForAttack(InteractionHand.OFF_HAND);
			this.mason.playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 1.2F);
		}
	}

	// Follows its owner like a wolf: walks after them past FOLLOW_START, teleports next to them past TELEPORT_DISTANCE.
	static final class FollowOwnerGoal extends Goal {
		private final TuffMason mason;
		private @Nullable Player owner;
		private int repath;

		FollowOwnerGoal(final TuffMason mason) {
			this.mason = mason;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (!this.mason.isFighter() || this.mason.getGuard() != FOLLOW || this.mason.getTarget() != null) {
				return false;
			}
			this.owner = owner(this.mason);
			return this.owner != null && !this.owner.isSpectator() && this.mason.distanceToSqr(this.owner) > FOLLOW_START * FOLLOW_START;
		}

		@Override
		public boolean canContinueToUse() {
			return this.owner != null && this.owner.isAlive() && this.mason.getGuard() == FOLLOW && this.mason.getTarget() == null
					&& this.mason.distanceToSqr(this.owner) > FOLLOW_STOP * FOLLOW_STOP;
		}

		@Override
		public void stop() {
			this.owner = null;
			this.mason.getNavigation().stop();
		}

		@Override
		public void tick() {
			if (this.owner == null) {
				return;
			}
			this.mason.getLookControl().setLookAt(this.owner, 10.0F, this.mason.getMaxHeadXRot());
			if (--this.repath > 0) {
				return;
			}
			this.repath = 10;
			if (this.mason.distanceToSqr(this.owner) > TELEPORT_DISTANCE * TELEPORT_DISTANCE) {
				teleportNear(this.owner);
			} else {
				this.mason.getNavigation().moveTo(this.owner, 1.15);
			}
		}

		// A free spot 2-3 blocks from the owner with ground under it, like a tamed wolf's teleport.
		private void teleportNear(final Player owner) {
			BlockPos base = owner.blockPosition();
			for (int i = 0; i < 10; i++) {
				BlockPos pos = base.offset(this.mason.getRandom().nextIntBetweenInclusive(-3, 3), this.mason.getRandom().nextIntBetweenInclusive(-1, 1),
						this.mason.getRandom().nextIntBetweenInclusive(-3, 3));
				if (Math.abs(pos.getX() - base.getX()) < 2 && Math.abs(pos.getZ() - base.getZ()) < 2) {
					continue;
				}
				if (this.mason.level().getBlockState(pos.below()).isFaceSturdy(this.mason.level(), pos.below(), net.minecraft.core.Direction.UP)
						&& this.mason.level().noCollision(this.mason, this.mason.getBoundingBox().move(net.minecraft.world.phys.Vec3.atBottomCenterOf(pos).subtract(this.mason.position())))
						&& this.mason.getPathfindingMalus(PathType.WALKABLE) >= 0) {
					this.mason.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, this.mason.getYRot(), this.mason.getXRot());
					this.mason.getNavigation().stop();
					return;
				}
			}
		}
	}

	// Sitting or staying: back to its spot after a fight, onto the cushion if it has one (gone cushion = it just stays there).
	static final class GuardSpotGoal extends Goal {
		private final TuffMason mason;
		private int repath;

		GuardSpotGoal(final TuffMason mason) {
			this.mason = mason;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			int guard = this.mason.getGuard();
			return this.mason.isFighter() && (guard == SIT || guard == STAY) && this.mason.getTarget() == null && !this.mason.isPassenger()
					&& this.mason.getSpot() != null;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			BlockPos spot = this.mason.getSpot();
			if (spot == null) {
				return;
			}
			Entity cushion = this.mason.getGuard() == SIT ? this.mason.findCushion() : null;
			if (this.mason.getGuard() == SIT && cushion == null) {
				this.mason.orderStay(spot); // the cushion is gone: it stays where the cushion was
			}
			double reach = cushion != null ? 1.6 : 1.2;
			if (this.mason.position().distanceToSqr(net.minecraft.world.phys.Vec3.atBottomCenterOf(spot)) > reach * reach) {
				if (--this.repath <= 0) {
					this.mason.getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 1.0);
					this.repath = 20;
				}
			} else {
				this.mason.getNavigation().stop();
				if (cushion != null && !cushion.isVehicle()) {
					this.mason.startRiding(cushion);
					this.mason.playSound(SoundEvents.CUSHION_SIT, 0.8F, 1.3F);
				}
			}
		}
	}
}
