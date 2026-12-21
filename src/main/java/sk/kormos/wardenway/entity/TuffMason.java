package sk.kormos.wardenway.entity;

import net.minecraft.world.item.component.SwingAnimation;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import sk.kormos.wardenway.block.ModBlocks;
import sk.kormos.wardenway.block.RositeOreBlock;
import sk.kormos.wardenway.item.MasonPlan;
import sk.kormos.wardenway.item.ModDataComponents;
import sk.kormos.wardenway.item.ModItems;

/**
 * Tuff Mason: a little helper linked to one chest through a Mason's Plan. Fresh from the item it does nothing
 * on its own; every upgrade adds a job and keeps the earlier ones (Lonzi's order):
 *   1 breeder (Golden Carrot, gold cap) - feeds adult animals from the chest.
 *   2 lumberjack (Copper Axe, copper cap) - cuts natural trees, tall bamboo and sugar cane (MasonTrees), replants exactly where they stood.
 *   3 farmer (Diamond Hoe, diamond cap) - harvests and replants ripe crops, uses Bone Meal from the chest.
 *   4 builder (Sulfur, sulfur cap) - fills a Plan's box with blocks from the chest.
 *   5 miner (Netherite Pickaxe, netherite cap) - digs a Plan's box out with a pickaxe from the chest,
 *     only what that pickaxe can mine.
 *   6 fighter (Rosite, rosite cap, 12-20) - a teammate that follows its owner and fights, see MasonFighter.
 * Where it works: without a box Plan it does every job it knows, 20 blocks around the chest for animals and crops,
 * 32 for trees. A Plan with a box = only that one job in that box, and it replaces the previous Plan (Lonzi:
 * one order at a time); a finished build or dig leaves it waiting for the next Plan. A farm Plan also sows
 * seeds from the chest on empty farmland. Building and mining always need a Plan. Idle, it stays within
 * 10 blocks of the chest.
 * A dye gives it a colored belt (shears remove it); the pouch on its back swells with what it carries.
 * 40 HP, heals slowly. Shift + empty hand picks it up as an item (tier and belt stay, chest and jobs don't).
 */
public class TuffMason extends PathfinderMob {
	private static final double CUSHION_SINK = 0.25;
	public static final int TIER_NONE = 0;
	public static final int TIER_BREEDER = 1;
	public static final int TIER_LUMBERJACK = 2;
	public static final int TIER_FARMER = 3;
	public static final int TIER_BUILDER = 4;
	public static final int TIER_MINER = 5;
	public static final int TIER_FIGHTER = 6;

	// Plan modes (ToolModes, G key): index = the tier it needs minus one. PLAN_NONE = no box Plan, every job around the chest.
	public static final int PLAN_NONE = -1;
	public static final int PLAN_ANIMALS = 0;
	public static final int PLAN_TREES = 1;
	public static final int PLAN_FARM = 2;
	public static final int PLAN_BUILD = 3;
	public static final int PLAN_MINE = 4;
	public static final int HINT_CHEST = 5;   // a bit in getMissingPlans: not tied to a chest yet

	// How far from its chest it may work, by job (Lonzi's worry: running out onto the meadow). Crops and
	// animals belong to one farm, trees need more room. IDLE_RADIUS keeps it home when there is nothing to do.
	private static final int WORK_RADIUS = 20;
	private static final int TREE_RADIUS = 32;
	private static final int TREE_HEIGHT_RANGE = 10;
	private static final int IDLE_RADIUS = 10;
	private static final int TREE_CHORE_ROUNDS = 2; // a tree scan is the expensive one: every 2nd round (~10 s)
	private static final int LEAVES_PER_TICK = 3;
	private static final double TREE_REACH = 3.2;
	private static final int FARM_HEIGHT = 3;
	private static final int ANIMAL_CAP = 16; // per kind near the chest - no endless breeding
	private static final int SCAN_TICKS = 100;
	private static final int HEAL_EVERY_TICKS = 100; // +0.5 heart every 5 s: full health in ~3 minutes
	private static final int BONE_MEAL_BATCH = 8;
	private static final int CHORE_POLLS = 50; // ~5 s of goal polls
	private static final int PLACE_DELAY_TICKS = 6;
	private static final int STUCK_TICKS = 120;
	private static final double CHEST_REACH = 2.6;
	private static final double BUILD_REACH = 4.0;
	private static final double ANIMAL_REACH = 2.4;
	private static final double CROP_REACH = 2.4;
	private static final int HARVEST_BATCH = 8;
	private static final int ANIMAL_HEIGHT = 4;
	private static final int BLOCKS_PER_SWING = 2;   // mining: two blocks at a time (Lonzi)
	private static final int MINE_DELAY_TICKS = 8;
	private static final int FULL_LOAD_STACKS = 12;  // a miner walks back to the chest with this many stacks
	private static final int LOAD_UPDATE_TICKS = 20;
	private static final int BIG_LOAD_ITEMS = 48;

	private static final EntityDataAccessor<Integer> DATA_TIER = SynchedEntityData.defineId(TuffMason.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DATA_BELT = SynchedEntityData.defineId(TuffMason.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> DATA_LOAD = SynchedEntityData.defineId(TuffMason.class, EntityDataSerializers.INT);
	// 12-21 Lonzi: the jobs it knows but has no Plan box for (bit = PLAN_*), shown only while the player looks at it (MasonHints)
	private static final EntityDataAccessor<Integer> DATA_MISSING_PLANS = SynchedEntityData.defineId(TuffMason.class, EntityDataSerializers.INT);
	// What it is doing right now, shown as a small item above its head (TuffMasonRenderer). PROBLEM = it
	// told its owner something is missing (no blocks, saplings, pickaxe...) - shown for PROBLEM_TICKS.
	private static final EntityDataAccessor<Integer> DATA_ACTIVITY = SynchedEntityData.defineId(TuffMason.class, EntityDataSerializers.INT);
	public static final int ACT_NONE = 0;
	public static final int ACT_MINE = 1;
	public static final int ACT_BUILD = 2;
	public static final int ACT_FARM = 3;
	public static final int ACT_CUT = 4;
	public static final int ACT_PLANT = 5;
	public static final int ACT_CARRY = 6;
	public static final int ACT_BONE_MEAL = 7;
	public static final int ACT_FEED = 8;
	public static final int ACT_PROBLEM = 9;
	private static final int PROBLEM_TICKS = 20 * 8;
	private int problemTicks;

	private @Nullable UUID owner;
	private @Nullable BlockPos chest;
	private @Nullable BlockPos cornerA;
	private @Nullable BlockPos cornerB;
	private ItemStack carried = ItemStack.EMPTY;           // blocks for building or food for animals
	private final List<ItemStack> harvest = new ArrayList<>(); // crops on the way to the chest

	private final Deque<Animal> feedQueue = new ArrayDeque<>();
	private final Deque<BlockPos> cropQueue = new ArrayDeque<>();
	private final Deque<BlockPos> boneMealQueue = new ArrayDeque<>();
	private final Deque<BlockPos> sowQueue = new ArrayDeque<>();     // air above empty farmland (farm Plan only)
	private final Deque<BlockPos> cutQueue = new ArrayDeque<>();
	private final Deque<BlockPos> replantQueue = new ArrayDeque<>();
	private @Nullable BlockPos treeBase;
	private @Nullable Block saplingBlock;
	private boolean atTree;
	private int treeChoreRound;
	private int workDelay;
	private int choreDelay;
	private int stuckTicks;
	private boolean warnedNoBlocks;
	private @Nullable BlockPos mineA;
	private @Nullable BlockPos mineB;
	private ItemStack tool = ItemStack.EMPTY;              // the miner's pickaxe, borrowed from the chest
	private boolean warnedNoPickaxe;
	private @Nullable MasonArea animalArea;
	private @Nullable MasonArea treeArea;
	private @Nullable MasonArea farmArea;
	private int planMode = PLAN_NONE; // the one job of the last box Plan
	private int guard = MasonFighter.WORK;   // the fighter's order: MasonFighter.WORK / FOLLOW / SIT / STAY
	private @Nullable BlockPos spot;         // where it sits or stays
	private @Nullable UUID cushion;
	private final MasonExpedition expedition = new MasonExpedition(this); // 12-20: the compass layer (MasonExpedition)
	private @Nullable UUID bed;              // 12-20: a cushion it sleeps on at night (a Plan on the cushion)
	private @Nullable BlockPos bedPos;

	public TuffMason(final EntityType<? extends TuffMason> type, final Level level) {
		super(type, level);
		this.setPersistenceRequired();
		// Performance (2026-11-27): Masons loaded together used to scan for trees in the same tick (8 at once = a 50 ms stutter).
		// A random start spreads their chore scans over the whole cycle.
		this.choreDelay = 1 + this.getRandom().nextInt(CHORE_POLLS);
		this.treeChoreRound = this.getRandom().nextInt(TREE_CHORE_ROUNDS);
		this.setDropChance(EquipmentSlot.MAINHAND, 2.0F); // the fighter's sword and bow always drop, undamaged
		this.setDropChance(EquipmentSlot.OFFHAND, 2.0F);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 40.0)
				.add(Attributes.MOVEMENT_SPEED, 0.28)
				.add(Attributes.ATTACK_DAMAGE, 1.0)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(0, new MasonFighter.FightGoal(this));
		this.goalSelector.addGoal(0, new NapGoal(this));
		this.goalSelector.addGoal(1, new MasonExpedition.TripGoal(this));
		this.goalSelector.addGoal(1, new WorkGoal(this));
		this.goalSelector.addGoal(1, new MasonFighter.FollowOwnerGoal(this));
		this.goalSelector.addGoal(1, new MasonFighter.GuardSpotGoal(this));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6) {
			@Override
			public boolean canUse() {
				return TuffMason.this.guard == MasonFighter.WORK && TuffMason.this.expedition.isHome() && super.canUse(); // a fighter following or guarding doesn't wander off
			}
		});
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this, Player.class, TuffMason.class) {
			@Override
			public boolean canUse() {
				return isFighter() && super.canUse();
			}
		});
		this.targetSelector.addGoal(2, new MasonFighter.FoeTargetGoal(this));
	}

	public void setBed(final Cushion target) {
		this.bed = target.getUUID();
		this.bedPos = target.blockPosition();
	}

	public @Nullable BlockPos getBedPos() {
		return this.bedPos;
	}

	private @Nullable Cushion findBed() {
		return this.bed != null && this.level() instanceof ServerLevel level && level.getEntity(this.bed) instanceof Cushion c && c.isAlive() ? c : null;
	}

	public MasonExpedition expedition() {
		return this.expedition;
	}

	// Away on an expedition: hidden at its chest. The client only sees it invisible.
	private boolean isAwayOnTrip() {
		return this.level().isClientSide() ? this.isInvisible() : this.expedition.isAway();
	}

	@Override
	public boolean isPickable() {
		return !isAwayOnTrip() && super.isPickable();
	}

	@Override
	public boolean isPushable() {
		return !isAwayOnTrip() && super.isPushable();
	}

	@Override
	public boolean canBeSeenAsEnemy() {
		return !isAwayOnTrip() && super.canBeSeenAsEnemy();
	}

	@Override
	public boolean isAttackable() {
		return !isAwayOnTrip() && super.isAttackable();
	}

	@Override
	public boolean shouldShowName() {
		return !isAwayOnTrip() && super.shouldShowName();
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level() instanceof ServerLevel level) {
			this.expedition.tick(level); // also while away, when it has no AI
			if (this.tickCount % LOAD_UPDATE_TICKS == 0) {
				this.entityData.set(DATA_MISSING_PLANS, missingPlans());   // here, not in the AI step: also a Mason with NoAI shows it
			}
		}
	}

	boolean carriesNothing() {
		return this.carried.isEmpty() && this.harvest.isEmpty();
	}

	// Back on its leash around the chest.
	void goHome() {
		if (this.chest != null) {
			this.setHomeTo(this.chest, IDLE_RADIUS);
		}
	}

	public void setOwner(final UUID owner) {
		this.owner = owner;
	}

	public void setTier(final int tier) {
		this.entityData.set(DATA_TIER, tier);
		boolean fighter = tier >= TIER_FIGHTER;
		this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(fighter ? MasonFighter.FIST_DAMAGE : 1.0);
		this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(fighter ? MasonFighter.FIGHTER_HEALTH : 40.0);
	}

	public boolean isFighter() {
		return getTier() >= TIER_FIGHTER;
	}

	public @Nullable UUID getOwner() {
		return this.owner;
	}

	public int getGuard() {
		return this.guard;
	}

	public @Nullable BlockPos getSpot() {
		return this.spot;
	}

	// 12-21 Lonzi ("mason levituje nad cushionom"): on a cushion its legs stick straight forward, so it sits a leg lower (4 px)
	@Override
	public Vec3 getVehicleAttachmentPoint(final Entity vehicle) {
		Vec3 point = super.getVehicleAttachmentPoint(vehicle);
		return vehicle instanceof Cushion ? point.add(0.0, CUSHION_SINK, 0.0) : point;
	}

	// The cushion it was sent to, if it still exists.
	public @Nullable Entity findCushion() {
		return this.cushion != null && this.level() instanceof ServerLevel level && level.getEntity(this.cushion) instanceof Cushion c && c.isAlive() ? c : null;
	}

	public void orderSit(final Cushion target) {
		this.guard = MasonFighter.SIT;
		this.cushion = target.getUUID();
		this.spot = target.blockPosition();
		this.setHomeTo(this.spot, 2);
		this.setTarget(null);
	}

	public void orderStay(final BlockPos at) {
		this.guard = MasonFighter.STAY;
		this.cushion = null;
		this.spot = at;
		this.setHomeTo(at, 2);
		if (this.isPassenger()) {
			this.stopRiding();
		}
	}

	public void orderFollow() {
		this.guard = MasonFighter.FOLLOW;
		this.cushion = null;
		this.spot = null;
		this.clearHome();
		if (this.isPassenger()) {
			this.stopRiding();
		}
	}

	// Back to its jobs around the chest (a Plan given to it).
	private void orderWork() {
		this.guard = MasonFighter.WORK;
		this.cushion = null;
		this.spot = null;
		if (this.isPassenger()) {
			this.stopRiding();
		}
		if (this.chest != null) {
			this.setHomeTo(this.chest, IDLE_RADIUS);
		}
	}

	// A fighter takes no hits from its owner (sweeps, stray arrows).
	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float damage) {
		if (isFighter() && source.getEntity() instanceof Player player && player.getUUID().equals(this.owner)) {
			return false;
		}
		return super.hurtServer(level, source, damage);
	}

	public int getTier() {
		return this.entityData.get(DATA_TIER);
	}

	// How full the pouch is: 0 empty, 1 some, 2 a lot.
	public int getLoad() {
		return this.entityData.get(DATA_LOAD);
	}

	public int getMissingPlans() {
		return this.entityData.get(DATA_MISSING_PLANS);
	}

	// Bit PLAN_x set = it does job x (knows it, and the last Plan didn't pick another one) but has no box for it.
	private int missingPlans() {
		if (this.guard != MasonFighter.WORK || !this.expedition.isHome()) {
			return 0;
		}
		boolean[] has = { this.animalArea != null, this.treeArea != null, this.farmArea != null, hasBuildJob(), hasMineJob() };
		int missing = this.chest == null ? 1 << HINT_CHEST : 0;   // 12-21 Lonzi: also before the first Plan, when it has no chest yet
		for (int mode = PLAN_ANIMALS; mode <= PLAN_MINE; mode++) {
			missing |= doesJob(mode) && !has[mode] ? 1 << mode : 0;
		}
		return missing;
	}

	// Belt color id, MasonChestLabel.NO_BELT without one.
	public int getBelt() {
		return this.entityData.get(DATA_BELT);
	}

	public void setBelt(final int belt) {
		this.entityData.set(DATA_BELT, belt);
		if (this.level() instanceof ServerLevel level) {
			markChest(level);
		}
	}

	@Override
	protected void defineSynchedData(final SynchedEntityData.Builder entityData) {
		super.defineSynchedData(entityData);
		entityData.define(DATA_TIER, TIER_NONE); // synced: the head cover shows the tier on the client
		entityData.define(DATA_LOAD, 0);
		entityData.define(DATA_MISSING_PLANS, 0);
		entityData.define(DATA_ACTIVITY, ACT_NONE);
		entityData.define(DATA_BELT, MasonChestLabel.NO_BELT);
	}

	private void markChest(final ServerLevel level) {
		if (this.chest != null && level.getBlockEntity(this.chest) instanceof BaseContainerBlockEntity container) {
			MasonChestLabel.mark(container, getBelt());
		}
	}

	private void unmarkChest(final ServerLevel level) {
		if (this.chest != null && level.getBlockEntity(this.chest) instanceof BaseContainerBlockEntity container) {
			MasonChestLabel.clear(container);
		}
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (this.tickCount % HEAL_EVERY_TICKS == 0 && this.getHealth() < this.getMaxHealth()) {
			this.heal(1.0F);
		}
		if (this.problemTicks > 0) {
			this.problemTicks--;
		} else if (!hasWork() || this.chest == null) {
			setActivity(ACT_NONE);
		}
		if (this.tickCount % LOAD_UPDATE_TICKS == 0) {
			int items = this.carried.getCount() + this.harvest.stream().mapToInt(ItemStack::getCount).sum() + this.expedition.lootCount();
			this.entityData.set(DATA_LOAD, items == 0 ? 0 : items < BIG_LOAD_ITEMS ? 1 : 2);
		}
	}

	public @Nullable BlockPos getChest() {
		return this.chest;
	}

	public boolean hasBuildJob() {
		return this.cornerA != null && this.cornerB != null;
	}

	// The Plan's job, also the entry point for tests.
	public void assignJob(final @Nullable BlockPos chest, final @Nullable BlockPos cornerA, final @Nullable BlockPos cornerB) {
		if (chest != null) {
			if (this.level() instanceof ServerLevel level) {
				unmarkChest(level);
			}
			this.chest = chest;
			this.setHomeTo(chest, IDLE_RADIUS);
			if (this.level() instanceof ServerLevel level) {
				markChest(level);
			}
		}
		if (cornerA != null && cornerB != null) {
			assignArea(PLAN_BUILD, cornerA, cornerB);
		}
		this.warnedNoBlocks = false;
	}

	public boolean hasMineJob() {
		return this.mineA != null && this.mineB != null;
	}

	// What a Plan's box means depends on the Plan's mode. Also the entry point for tests.
	// A new box replaces whatever the last Plan said: one job at a time.
	public void assignArea(final int mode, final BlockPos a, final BlockPos b) {
		clearJobs();
		this.planMode = mode;
		switch (mode) {
			case PLAN_ANIMALS -> this.animalArea = MasonArea.of(a, b);
			case PLAN_TREES -> this.treeArea = MasonArea.of(a, b);
			case PLAN_FARM -> this.farmArea = MasonArea.of(a, b);
			case PLAN_MINE -> {
				this.mineA = a;
				this.mineB = b;
			}
			default -> {
				this.cornerA = a;
				this.cornerB = b;
			}
		}
		this.warnedNoBlocks = false;
		this.warnedNoPickaxe = false;
	}

	// Forgets every Plan job and what it queued; the borrowed pickaxe goes back to the chest with the load.
	// A tree already being cut is finished first, so no half tree is left standing.
	private void clearJobs() {
		this.planMode = PLAN_NONE;
		this.cornerA = null;
		this.cornerB = null;
		this.mineA = null;
		this.mineB = null;
		this.animalArea = null;
		this.treeArea = null;
		this.farmArea = null;
		this.feedQueue.clear();
		this.cropQueue.clear();
		this.boneMealQueue.clear();
		this.sowQueue.clear();
		if (!this.tool.isEmpty()) {
			this.harvest.add(this.tool);
			this.tool = ItemStack.EMPTY;
		}
	}

	public int getPlanMode() {
		return this.planMode;
	}

	// --- interaction ---

	@Override
	protected InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (this.level().isClientSide()) {
			return InteractionResult.SUCCESS;
		}

		ItemStack held = player.getItemInHand(hand);
		if (held.is(ModItems.MASON_PLAN)) {
			takePlan(player, held);
		} else if (held.is(Items.GOLDEN_CARROT) && getTier() == TIER_NONE) {
			upgrade(player, held, TIER_BREEDER);
		} else if (held.is(Items.COPPER_AXE) && getTier() == TIER_BREEDER) {
			upgrade(player, held, TIER_LUMBERJACK);
		} else if (held.is(Items.COMPASS) && getTier() >= TIER_LUMBERJACK) {
			this.expedition.useCompass(player, held);
		} else if (held.is(Items.DIAMOND_HOE) && getTier() == TIER_LUMBERJACK && !this.expedition.isExplorer()) {
			tell(player, Component.translatable("entity.wardenheart.tuff_mason.needs_compass"));
		} else if (held.is(Items.DIAMOND_HOE) && getTier() == TIER_LUMBERJACK) {
			upgrade(player, held, TIER_FARMER);
		} else if ((held.is(Items.SULFUR) || held.is(Items.POTENT_SULFUR) || held.is(Items.GUNPOWDER)) && getTier() == TIER_FARMER) { // the Sulfur block; gunpowder too
			upgrade(player, held, TIER_BUILDER);
		} else if (held.is(Items.NETHERITE_PICKAXE) && getTier() == TIER_BUILDER) {
			upgrade(player, held, TIER_MINER);
		} else if (held.is(ModItems.ROSITE) && getTier() == TIER_MINER) {
			upgrade(player, held, TIER_FIGHTER);
			this.owner = player.getUUID();
			orderFollow();
		} else if (isFighter() && (held.is(ItemTags.SWORDS) || held.getItem() instanceof BowItem)) {
			arm(player, hand, held);
		} else if (isFighter() && held.isEmpty() && !player.isShiftKeyDown()) {
			this.owner = this.owner == null ? player.getUUID() : this.owner;
			if (this.guard == MasonFighter.FOLLOW) {
				orderStay(this.blockPosition());
				tell(player, Component.translatable("entity.wardenheart.tuff_mason.stay"));
			} else {
				orderFollow();
				tell(player, Component.translatable("entity.wardenheart.tuff_mason.follow"));
			}
		} else if (held.has(DataComponents.DYE) && held.get(DataComponents.DYE).getId() != getBelt()) {
			setBelt(held.get(DataComponents.DYE).getId());
			this.playSound(SoundEvents.DYE_USE, 1.0F, 1.0F);
			if (!player.hasInfiniteMaterials()) {
				held.shrink(1);
			}
		} else if (held.is(Items.SHEARS) && getBelt() != MasonChestLabel.NO_BELT) {
			setBelt(MasonChestLabel.NO_BELT);
			this.playSound(SoundEvents.SHEARS_SNIP, 1.0F, 1.0F);
		} else if (held.isEmpty() && player.isShiftKeyDown()) {
			pickUp(player, hand);
		} else {
			tell(player, Component.translatable("entity.wardenheart.tuff_mason.status", getTier(),
					this.chest == null ? "-" : this.chest.toShortString(), (hasBuildJob() ? 1 : 0) + (hasMineJob() ? 1 : 0)));
		}
		return InteractionResult.SUCCESS;
	}

	// The fighter takes a sword into its right hand or a bow into its left; the one it held goes back to the player.
	private void arm(final Player player, final InteractionHand hand, final ItemStack held) {
		EquipmentSlot slot = held.getItem() instanceof BowItem ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
		ItemStack old = this.getItemBySlot(slot);
		this.setItemSlot(slot, held.copyWithCount(1));
		if (!player.hasInfiniteMaterials()) {
			held.shrink(1);
		}
		if (!old.isEmpty() && !player.getInventory().add(old)) {
			this.spawnAtLocation((ServerLevel) this.level(), old);
		}
		this.playSound(SoundEvents.ARMOR_EQUIP_GENERIC.value(), 1.0F, 1.0F);
		tell(player, Component.translatable(slot == EquipmentSlot.OFFHAND ? "entity.wardenheart.tuff_mason.took_bow" : "entity.wardenheart.tuff_mason.took_sword"));
	}

	private void takePlan(final Player player, final ItemStack planStack) {
		MasonPlan plan = planStack.getOrDefault(ModDataComponents.MASON_PLAN, MasonPlan.EMPTY);
		if (plan.isEmpty()) {
			tell(player, Component.translatable("item.wardenheart.mason_plan.empty"));
			return;
		}

		int mode = planStack.getOrDefault(ModDataComponents.TOOL_MODE, 0);
		boolean hasBox = plan.cornerA().isPresent() && plan.cornerB().isPresent();
		if (hasBox && getTier() < mode + 1) {
			tell(player, Component.translatable("entity.wardenheart.tuff_mason.tier_too_low"));
			return;
		}
		if (hasBox && MasonArea.of(plan.cornerA().get(), plan.cornerB().get()).isTooBig()) {
			tell(player, Component.translatable("entity.wardenheart.tuff_mason.plan_too_big", MasonArea.MAX_SIDE));
			return;
		}

		assignJob(plan.chest().orElse(null), null, null);
		if (hasBox) {
			assignArea(mode, plan.cornerA().get(), plan.cornerB().get());
		} else {
			clearJobs(); // a Plan with only the chest: back to every job around the chest
		}
		this.owner = player.getUUID();
		orderWork(); // a fighter given a Plan goes back to work
		planStack.set(ModDataComponents.MASON_PLAN, plan.withoutCorners());
		tell(player, Component.translatable("entity.wardenheart.tuff_mason.plan_taken"));
	}

	private void upgrade(final Player player, final ItemStack item, final int newTier) {
		setTier(newTier);
		if (!player.hasInfiniteMaterials()) {
			item.shrink(1);
		}
		this.playSound(SoundEvents.SMITHING_TABLE_USE, 1.0F, 1.0F);
		if (this.level() instanceof ServerLevel level) {
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.7, getZ(), 12, 0.3, 0.4, 0.3, 0.0);
		}
		tell(player, Component.translatable("entity.wardenheart.tuff_mason.tier_" + newTier));
	}

	private void pickUp(final Player player, final InteractionHand hand) {
		ItemStack item = new ItemStack(ModItems.TUFF_MASON);
		item.set(ModDataComponents.MASON_TIER, getTier());
		item.set(ModDataComponents.MASON_BELT, getBelt());
		item.set(ModDataComponents.MASON_EXPLORER, this.expedition.isExplorer());
		if (this.level() instanceof ServerLevel level) {
			this.expedition.cancel(level);
			unmarkChest(level);
		}
		player.setItemInHand(hand, item);
		dropCarried();
		for (EquipmentSlot slot : new EquipmentSlot[] { EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND }) {
			if (!this.getItemBySlot(slot).isEmpty() && !player.getInventory().add(this.getItemBySlot(slot))) {
				this.spawnAtLocation((ServerLevel) this.level(), this.getItemBySlot(slot));
			}
		}
		this.discard();
	}

	static void tell(final Player player, final Component message) {
		if (player instanceof ServerPlayer serverPlayer) {
			serverPlayer.sendOverlayMessage(message);
		}
	}

	// A line in the owner's chat as if the Mason said it: "<Tuff Mason> I'm home!" (12-21 Lonzi: expeditions talk in the chat).
	void sayToOwner(final Component message) {
		if (this.owner != null && this.level().getServer() != null) {
			ServerPlayer player = this.level().getServer().getPlayerList().getPlayer(this.owner);
			if (player != null) {
				player.sendSystemMessage(Component.translatable("chat.type.text", this.getDisplayName(), message));
			}
		}
	}

	void tellOwner(final Component message) {
		// "no_blocks", "no_saplings", "no_pickaxe", "pickaxe_broke"...: something is missing -> a barrier above its head.
		if (message.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents key
				&& (key.getKey().contains(".no_") || key.getKey().endsWith("_broke"))) {
			setActivity(ACT_PROBLEM);
			this.problemTicks = PROBLEM_TICKS;
		}
		Player player = this.owner == null ? null : this.level().getPlayerByUUID(this.owner);
		if (player != null) {
			tell(player, message);
		}
	}

	// --- work ---

	private boolean hasWork() {
		return canBuild() || canMine() || !this.harvest.isEmpty() || !this.feedQueue.isEmpty() || !this.cropQueue.isEmpty() || !this.boneMealQueue.isEmpty() || !this.sowQueue.isEmpty()
				|| !this.cutQueue.isEmpty() || !this.replantQueue.isEmpty()
				|| (!this.carried.isEmpty() && this.chest != null);
	}

	private boolean canBuild() {
		return hasBuildJob() && getTier() >= TIER_BUILDER;
	}

	private boolean canMine() {
		return hasMineJob() && getTier() >= TIER_MINER;
	}

	private void workTick(final ServerLevel level) {
		if (this.workDelay > 0) {
			this.workDelay--;
		} else if (canMine()) {
			setActivity(ACT_MINE);
			mineTick(level);
		} else if (canBuild()) {
			setActivity(ACT_BUILD);
			buildTick(level);
		} else if (!this.cropQueue.isEmpty()) {
			setActivity(ACT_FARM);
			farmTick(level);
		} else if (!this.sowQueue.isEmpty()) {
			setActivity(ACT_PLANT);
			sowTick(level);
		} else if (!this.cutQueue.isEmpty()) {
			setActivity(ACT_CUT);
			cutTick(level);
		} else if (!this.replantQueue.isEmpty()) {
			setActivity(ACT_PLANT);
			replantTick(level);
		} else if (!this.harvest.isEmpty()) {
			setActivity(ACT_CARRY);
			depositTick(level);
		} else if (!this.boneMealQueue.isEmpty()) {
			setActivity(ACT_BONE_MEAL);
			boneMealTick(level);
		} else if (!this.feedQueue.isEmpty()) {
			setActivity(ACT_FEED);
			feedTick(level);
		} else if (!this.carried.isEmpty()) {
			setActivity(ACT_CARRY);
			depositTick(level);
		}
	}

	public int getActivity() {
		return this.entityData.get(DATA_ACTIVITY);
	}

	// A problem stays on show for a while, whatever it does meanwhile.
	private void setActivity(final int activity) {
		if (this.problemTicks <= 0 || activity == ACT_PROBLEM) {
			this.entityData.set(DATA_ACTIVITY, activity);
		}
	}

	// Called while idle: looks for something to do around the chest.
	private void findChores(final ServerLevel level) {
		// A countdown, not tickCount % N: goals are polled every 2nd tick, and which tick depends on the
		// entity id - with an odd id "tickCount % 100 == 0" would never come up.
		if (this.chest == null || --this.choreDelay > 0) {
			return;
		}
		this.choreDelay = CHORE_POLLS;
		if (doesJob(PLAN_FARM)) {
			this.cropQueue.addAll(findRipeCrops(level));
			if (this.cropQueue.isEmpty() && this.planMode == PLAN_FARM) {
				planSowing(level);
			}
			if (this.cropQueue.isEmpty() && this.sowQueue.isEmpty()) {
				planBoneMeal(level);
			}
		}
		if (doesJob(PLAN_ANIMALS) && this.cropQueue.isEmpty() && this.boneMealQueue.isEmpty() && this.sowQueue.isEmpty()) {
			planFeeding(level);
		}
		if (doesJob(PLAN_TREES) && !hasWork() && ++this.treeChoreRound >= TREE_CHORE_ROUNDS) {
			this.treeChoreRound = 0;
			// 12-21 Lonzi: it cuts only in the forest marked with a Plan (trees mode) - no more "32 blocks around the chest"
			if (this.treeArea != null) {   // no forest: a hint only while you look at it (MasonHints), not in your way
				MasonTrees.findNearest(level, this.treeArea.from(TREE_HEIGHT_RANGE), this.treeArea.to(TREE_HEIGHT_RANGE), this.blockPosition()).ifPresent(this::startTree);
			}
		}
	}

	// Knows the job, and the last Plan (if any) asked for it. Build and mine have their own checks (canBuild, canMine).
	private boolean doesJob(final int mode) {
		return getTier() >= mode + 1 && (this.planMode == PLAN_NONE || this.planMode == mode);
	}

	// Walks toward pos, true once within reach. A long time without arriving = hop right next to it.
	boolean walkTo(final BlockPos pos, final double reach) {
		Vec3 center = Vec3.atCenterOf(pos);
		if (this.distanceToSqr(center) <= reach * reach) {
			this.getNavigation().stop();
			this.stuckTicks = 0;
			return true;
		}

		if (this.getNavigation().isDone()) {
			this.getNavigation().moveTo(center.x, center.y, center.z, 1.0);
		}
		if (++this.stuckTicks > STUCK_TICKS) {
			this.stuckTicks = 0;
			this.teleportTo(center.x, pos.getY() + 1.0, center.z);
		}
		return false;
	}

	@Nullable Container chestContainer(final ServerLevel level) {
		return this.chest == null ? null : HopperBlockEntity.getContainerAt(level, this.chest);
	}

	private MasonArea farmland() {
		return this.farmArea != null ? this.farmArea : MasonArea.around(this.chest, WORK_RADIUS);
	}

	// Mining: from the first corner, top layer first, two blocks a swing. The pickaxe comes from the chest and
	// decides what can be dug: anything it can't mine (or that holds things, like a chest) stays.
	private void mineTick(final ServerLevel level) {
		if (this.harvest.size() >= FULL_LOAD_STACKS) {
			depositTick(level);
			return;
		}
		if (this.tool.isEmpty()) {
			fetchPickaxe(level);
			return;
		}

		BlockPos target = nextMinePos(level);
		if (target == null) {
			this.mineA = null;
			this.mineB = null;
			this.harvest.add(this.tool);
			this.tool = ItemStack.EMPTY;
			tellOwner(Component.translatable("entity.wardenheart.tuff_mason.mine_done"));
		} else if (walkTo(target, BUILD_REACH)) {
			for (int i = 0; i < BLOCKS_PER_SWING && target != null && !this.tool.isEmpty(); i++) {
				mineBlock(level, target);
				target = nextMinePos(level);
			}
			this.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
			this.workDelay = MINE_DELAY_TICKS;
		}
	}

	private void fetchPickaxe(final ServerLevel level) {
		if (!this.carried.isEmpty()) {
			depositTick(level);
		} else if (this.chest == null || walkTo(this.chest, CHEST_REACH)) {
			this.tool = this.chest == null ? ItemStack.EMPTY : takeFromChest(level, stack -> stack.is(ItemTags.PICKAXES), 1);
			if (this.tool.isEmpty()) {
				if (!this.warnedNoPickaxe) {
					this.warnedNoPickaxe = true;
					tellOwner(Component.translatable("entity.wardenheart.tuff_mason.no_pickaxe"));
				}
				this.workDelay = SCAN_TICKS;
			}
		}
	}

	private @Nullable BlockPos nextMinePos(final ServerLevel level) {
		int stepX = this.mineB.getX() >= this.mineA.getX() ? 1 : -1;
		int stepZ = this.mineB.getZ() >= this.mineA.getZ() ? 1 : -1;
		int top = Math.max(this.mineA.getY(), this.mineB.getY());
		int bottom = Math.min(this.mineA.getY(), this.mineB.getY());
		for (int y = top; y >= bottom; y--) {
			for (int x = this.mineA.getX(); x != this.mineB.getX() + stepX; x += stepX) {
				for (int z = this.mineA.getZ(); z != this.mineB.getZ() + stepZ; z += stepZ) {
					BlockPos pos = new BlockPos(x, y, z);
					if (canMineBlock(level, pos)) {
						return pos;
					}
				}
			}
		}
		return null;
	}

	private boolean canMineBlock(final ServerLevel level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return !state.isAir() && state.getFluidState().isEmpty() && !state.hasBlockEntity()
				&& (!state.is(ModBlocks.ROSITE_ORE) || RositeOreBlock.canMine(this.tool))
				&& state.getDestroySpeed(level, pos) >= 0.0F
				&& (!state.requiresCorrectToolForDrops() || this.tool.isCorrectToolForDrops(state));
	}

	private void mineBlock(final ServerLevel level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		Block.getDrops(state, level, pos, null, this, this.tool).stream().filter(stack -> !stack.isEmpty()).forEach(this.harvest::add);
		level.destroyBlock(pos, false);
		this.tool.hurtAndBreak(1, level, null, item -> tellOwner(Component.translatable("entity.wardenheart.tuff_mason.pickaxe_broke")));
	}

	// Building: bottom layer first, so walls grow upward and the mason can stand on what it built.
	private void buildTick(final ServerLevel level) {
		BlockPos target = nextBuildPos(level);
		if (target == null) {
			this.cornerA = null;
			this.cornerB = null;
			tellOwner(Component.translatable("entity.wardenheart.tuff_mason.job_done"));
			return;
		}

		if (!this.carried.isEmpty() && !(this.carried.getItem() instanceof BlockItem)) {
			depositTick(level); // left-over food or bone meal goes back first
		} else if (this.carried.isEmpty()) {
			fetchBlocks(level);
		} else if (walkTo(target, BUILD_REACH)) {
			placeBlock(level, target);
		}
	}

	private @Nullable BlockPos nextBuildPos(final ServerLevel level) {
		BlockPos min = BlockPos.min(this.cornerA, this.cornerB);
		BlockPos max = BlockPos.max(this.cornerA, this.cornerB);
		for (int y = min.getY(); y <= max.getY(); y++) {
			for (int x = min.getX(); x <= max.getX(); x++) {
				for (int z = min.getZ(); z <= max.getZ(); z++) {
					BlockPos pos = new BlockPos(x, y, z);
					if (level.getBlockState(pos).canBeReplaced()) {
						return pos;
					}
				}
			}
		}
		return null;
	}

	private void fetchBlocks(final ServerLevel level) {
		if (this.chest == null) {
			warnNoBlocks();
		} else if (walkTo(this.chest, CHEST_REACH)) {
			this.carried = takeFromChest(level, TuffMason::isBuildingBlock, Integer.MAX_VALUE);
			if (this.carried.isEmpty()) {
				warnNoBlocks();
				this.workDelay = SCAN_TICKS;
			}
		}
	}

	private void warnNoBlocks() {
		if (!this.warnedNoBlocks) {
			this.warnedNoBlocks = true;
			tellOwner(Component.translatable("entity.wardenheart.tuff_mason.no_blocks"));
		}
	}

	// Only real blocks: no seeds, saplings, flowers, torches or rails (nothing you walk through), nothing that holds items.
	private static boolean isBuildingBlock(final ItemStack stack) {
		return stack.getItem() instanceof BlockItem item && !(item.getBlock() instanceof EntityBlock)
				&& !(item.getBlock() instanceof VegetationBlock) && item.getBlock().defaultBlockState().isSolid();
	}

	private void placeBlock(final ServerLevel level, final BlockPos target) {
		Block block = ((BlockItem) this.carried.getItem()).getBlock();
		BlockState state = block.defaultBlockState();
		level.setBlock(target, state, 3);
		state.getSounds(level).placeSound().ifPresent(sound -> level.playSound(null, target, sound, SoundSource.BLOCKS, 1.0F, 1.0F));
		this.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
		this.carried.shrink(1);
		this.workDelay = PLACE_DELAY_TICKS;
		if (this.getBoundingBox().intersects(new AABB(target))) {
			this.setPos(getX(), target.getY() + 1.0, getZ()); // built under its own feet: step up
		}
	}

	// Takes up to max of the first matching stack in the chest.
	private ItemStack takeFromChest(final ServerLevel level, final java.util.function.Predicate<ItemStack> filter, final int max) {
		Container container = chestContainer(level);
		if (container == null) {
			return ItemStack.EMPTY;
		}

		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack stack = container.getItem(slot);
			if (!stack.isEmpty() && filter.test(stack)) {
				ItemStack taken = container.removeItem(slot, Math.min(max, stack.getCount()));
				container.setChanged();
				return taken;
			}
		}
		return ItemStack.EMPTY;
	}

	// Feeding: pairs of the same kind, food from the chest, as a player would hand-feed them.
	private void planFeeding(final ServerLevel level) {
		AABB area = (this.animalArea != null ? this.animalArea : MasonArea.around(this.chest, WORK_RADIUS)).box(ANIMAL_HEIGHT, ANIMAL_HEIGHT);
		List<Animal> animals = level.getEntitiesOfClass(Animal.class, area, Animal::isAlive);
		for (Animal animal : animals) {
			List<Animal> kind = animals.stream().filter(other -> other.getType() == animal.getType()).toList();
			List<Animal> ready = kind.stream().filter(TuffMason::isReadyToBreed).limit(2).toList();
			if (ready.size() == 2 && kind.size() < ANIMAL_CAP && hasFoodFor(level, animal)) {
				this.feedQueue.addAll(ready);
				return;
			}
		}
	}

	private static boolean isReadyToBreed(final Animal animal) {
		return animal.getAge() == 0 && animal.canFallInLove();
	}

	private boolean hasFoodFor(final ServerLevel level, final Animal animal) {
		Container container = chestContainer(level);
		if (container == null) {
			return false;
		}

		int food = 0;
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack stack = container.getItem(slot);
			food += animal.isFood(stack) ? stack.getCount() : 0;
		}
		return food >= 2;
	}

	private void feedTick(final ServerLevel level) {
		Animal animal = this.feedQueue.peek();
		if (animal == null || !animal.isAlive() || !isReadyToBreed(animal)) {
			this.feedQueue.poll();
		} else if (this.carried.isEmpty() || !animal.isFood(this.carried)) {
			fetchFood(level, animal);
		} else if (walkTo(animal.blockPosition(), ANIMAL_REACH)) {
			animal.setInLove(null);
			this.carried.shrink(1);
			this.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
			this.feedQueue.poll();
		}
	}

	private void fetchFood(final ServerLevel level, final Animal animal) {
		if (!this.carried.isEmpty()) {
			depositTick(level); // left-over food of another kind goes back first
		} else if (walkTo(this.chest, CHEST_REACH)) {
			this.carried = takeFromChest(level, animal::isFood, this.feedQueue.size());
			if (this.carried.isEmpty()) {
				this.feedQueue.clear();
			}
		}
	}

	// Farming: ripe crops around the chest, replanted from their own drops.
	private List<BlockPos> findRipeCrops(final ServerLevel level) {
		List<BlockPos> crops = new ArrayList<>();
		BlockPos from = farmland().from(FARM_HEIGHT);
		BlockPos to = farmland().to(FARM_HEIGHT);
		for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
			BlockState state = level.getBlockState(pos);
			if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state) && crops.size() < HARVEST_BATCH) {
				crops.add(pos.immutable());
			}
		}
		return crops;
	}

	// Bone meal from the chest on crops that are still growing. Only when nothing is ripe.
	private void planBoneMeal(final ServerLevel level) {
		if (!chestHas(level, Items.BONE_MEAL)) {
			return;
		}

		BlockPos from = farmland().from(FARM_HEIGHT);
		BlockPos to = farmland().to(FARM_HEIGHT);
		for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
			BlockState state = level.getBlockState(pos);
			if (state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state) && this.boneMealQueue.size() < BONE_MEAL_BATCH) {
				this.boneMealQueue.add(pos.immutable());
			}
		}
	}

	// Sowing (farm Plan only): the air above empty farmland in the box, when the chest has seeds.
	private void planSowing(final ServerLevel level) {
		if (this.farmArea == null || !chestHas(level, TuffMason::isSeed)) {
			return;
		}

		for (BlockPos pos : BlockPos.betweenClosed(this.farmArea.from(FARM_HEIGHT), this.farmArea.to(FARM_HEIGHT))) {
			if (level.getBlockState(pos).is(Blocks.FARMLAND) && level.getBlockState(pos.above()).isAir() && this.sowQueue.size() < HARVEST_BATCH) {
				this.sowQueue.add(pos.above().immutable());
			}
		}
	}

	private static boolean isSeed(final ItemStack stack) {
		return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof CropBlock;
	}

	private void sowTick(final ServerLevel level) {
		BlockPos pos = this.sowQueue.peek();
		if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.below()).is(Blocks.FARMLAND)) {
			this.sowQueue.poll();
		} else if (!this.carried.isEmpty() && !isSeed(this.carried)) {
			depositTick(level);
		} else if (this.carried.isEmpty()) {
			fetchSeeds(level);
		} else if (walkTo(pos, CROP_REACH)) {
			BlockState crop = ((BlockItem) this.carried.getItem()).getBlock().defaultBlockState();
			if (crop.canSurvive(level, pos)) {
				level.setBlock(pos, crop, 3);
				level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
				this.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
				this.carried.shrink(1);
			}
			this.sowQueue.poll();
			this.workDelay = PLACE_DELAY_TICKS;
		}
	}

	private void fetchSeeds(final ServerLevel level) {
		if (walkTo(this.chest, CHEST_REACH)) {
			this.carried = takeFromChest(level, TuffMason::isSeed, this.sowQueue.size());
			if (this.carried.isEmpty()) {
				this.sowQueue.clear();
			}
		}
	}

	private boolean chestHas(final ServerLevel level, final java.util.function.Predicate<ItemStack> filter) {
		Container container = chestContainer(level);
		if (container == null) {
			return false;
		}

		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			if (!container.getItem(slot).isEmpty() && filter.test(container.getItem(slot))) {
				return true;
			}
		}
		return false;
	}

	private boolean chestHas(final ServerLevel level, final Item item) {
		Container container = chestContainer(level);
		if (container == null) {
			return false;
		}

		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			if (container.getItem(slot).is(item)) {
				return true;
			}
		}
		return false;
	}

	private void boneMealTick(final ServerLevel level) {
		BlockPos pos = this.boneMealQueue.peek();
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof CropBlock crop) || crop.isMaxAge(state)) {
			this.boneMealQueue.poll();
		} else if (!this.carried.isEmpty() && !this.carried.is(Items.BONE_MEAL)) {
			depositTick(level);
		} else if (this.carried.isEmpty()) {
			fetchBoneMeal(level);
		} else if (walkTo(pos, CROP_REACH)) {
			if (BoneMealItem.growCrop(this.carried, level, pos)) {
				level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, pos, 15);
				this.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
			}
			this.boneMealQueue.poll();
			this.workDelay = PLACE_DELAY_TICKS;
		}
	}

	private void fetchBoneMeal(final ServerLevel level) {
		if (walkTo(this.chest, CHEST_REACH)) {
			this.carried = takeFromChest(level, stack -> stack.is(Items.BONE_MEAL), this.boneMealQueue.size());
			if (this.carried.isEmpty()) {
				this.boneMealQueue.clear();
			}
		}
	}

	private void startTree(final MasonTrees.Tree tree) {
		this.cutQueue.addAll(tree.cuttingOrder());
		this.replantQueue.addAll(tree.roots());
		this.treeBase = tree.roots().getFirst();
		this.saplingBlock = tree.sapling();
		this.atTree = false;
	}

	private void cutTick(final ServerLevel level) {
		if (!this.atTree) {
			this.atTree = walkTo(this.treeBase, TREE_REACH);
			return;
		}

		BlockPos first = this.cutQueue.peek();
		boolean leaves = level.getBlockState(first).is(BlockTags.LEAVES);
		for (int i = 0; i < (leaves ? LEAVES_PER_TICK : 1) && !this.cutQueue.isEmpty(); i++) {
			breakForHarvest(level, this.cutQueue.poll());
		}
		this.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
		this.workDelay = leaves ? 0 : PLACE_DELAY_TICKS / 2;
	}

	private void breakForHarvest(final ServerLevel level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES) || state.is(Blocks.BAMBOO) || state.is(Blocks.SUGAR_CANE)) {
			Block.getDrops(state, level, pos, null, this, ItemStack.EMPTY).stream().filter(stack -> !stack.isEmpty()).forEach(this.harvest::add);
			level.destroyBlock(pos, false);
		}
	}

	// Only where a tree was just cut, never anywhere else. Saplings from its own leaves first, then the chest.
	private void replantTick(final ServerLevel level) {
		BlockPos pos = this.replantQueue.peek();
		Item sapling = MasonTrees.plantItem(this.saplingBlock);
		if (!level.getBlockState(pos).canBeReplaced() || !this.saplingBlock.defaultBlockState().canSurvive(level, pos)) {
			this.replantQueue.poll();
		} else if (this.carried.is(sapling)) {
			if (walkTo(pos, TREE_REACH)) {
				level.setBlock(pos, this.saplingBlock.defaultBlockState(), 3);
				level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
				this.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
				this.carried.shrink(1);
				this.replantQueue.poll();
				this.workDelay = PLACE_DELAY_TICKS;
			}
		} else if (!this.carried.isEmpty()) {
			depositTick(level);
		} else if (!takeSaplingFromHarvest(sapling)) {
			fetchSapling(level, sapling);
		}
	}

	private boolean takeSaplingFromHarvest(final Item sapling) {
		for (ItemStack stack : this.harvest) {
			if (stack.is(sapling)) {
				this.carried = stack.split(this.replantQueue.size());
				this.harvest.removeIf(ItemStack::isEmpty);
				return !this.carried.isEmpty();
			}
		}
		return false;
	}

	private void fetchSapling(final ServerLevel level, final Item sapling) {
		if (walkTo(this.chest, CHEST_REACH)) {
			this.carried = takeFromChest(level, stack -> stack.is(sapling), this.replantQueue.size());
			if (this.carried.isEmpty()) {
				this.replantQueue.clear();
				tellOwner(Component.translatable("entity.wardenheart.tuff_mason.no_saplings"));
			}
		}
	}

	private void farmTick(final ServerLevel level) {
		BlockPos pos = this.cropQueue.peek();
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state)) {
			this.cropQueue.poll();
		} else if (walkTo(pos, CROP_REACH)) {
			harvestCrop(level, pos, state, crop);
			this.cropQueue.poll();
		}
	}

	private void harvestCrop(final ServerLevel level, final BlockPos pos, final BlockState state, final CropBlock crop) {
		List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, level, pos, null, this, ItemStack.EMPTY));
		boolean replanted = useSeed(drops, state.getBlock().asItem().getDefaultInstance());
		level.setBlock(pos, replanted ? crop.getStateForAge(0) : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
		level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
		this.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
		drops.stream().filter(stack -> !stack.isEmpty()).forEach(this.harvest::add);
		this.workDelay = PLACE_DELAY_TICKS;
	}

	// Takes one seed out of the drops; false when the crop dropped none.
	private static boolean useSeed(final List<ItemStack> drops, final ItemStack seed) {
		for (ItemStack drop : drops) {
			if (ItemStack.isSameItem(drop, seed)) {
				drop.shrink(1);
				return true;
			}
		}
		return false;
	}

	// Empties everything it carries into the chest; what doesn't fit lands next to it.
	private void depositTick(final ServerLevel level) {
		if (this.chest == null) {
			dropCarried();
		} else if (walkTo(this.chest, CHEST_REACH)) {
			Container container = chestContainer(level);
			List<ItemStack> load = new ArrayList<>(this.harvest);
			load.add(this.carried);
			this.harvest.clear();
			this.carried = ItemStack.EMPTY;
			for (ItemStack stack : load) {
				ItemStack rest = container == null ? stack : HopperBlockEntity.addItem(null, container, stack, null);
				if (!rest.isEmpty()) {
					level.addFreshEntity(new ItemEntity(level, getX(), getY() + 0.5, getZ(), rest));
				}
			}
		}
	}

	private void dropCarried() {
		if (this.level() instanceof ServerLevel level) {
			List<ItemStack> load = new ArrayList<>(this.harvest);
			load.add(this.carried);
			load.add(this.tool);
			this.tool = ItemStack.EMPTY;
			this.harvest.clear();
			this.carried = ItemStack.EMPTY;
			load.stream().filter(stack -> !stack.isEmpty())
					.forEach(stack -> level.addFreshEntity(new ItemEntity(level, getX(), getY() + 0.5, getZ(), stack)));
		}
	}

	@Override
	protected void dropCustomDeathLoot(final ServerLevel level, final net.minecraft.world.damagesource.DamageSource source, final boolean killedByPlayer) {
		this.expedition.cancel(level); // first: the sword it stashed for the compass goes back into its hand and drops with it
		super.dropCustomDeathLoot(level, source, killedByPlayer);
		dropCarried();
		unmarkChest(level);
	}

	// --- saving ---

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("Tier", getTier());
		output.putInt("Belt", getBelt());
		output.putInt("PlanMode", this.planMode);
		output.storeNullable("MineA", BlockPos.CODEC, this.mineA);
		output.storeNullable("MineB", BlockPos.CODEC, this.mineB);
		output.storeNullable("AnimalArea", MasonArea.CODEC, this.animalArea);
		output.storeNullable("TreeArea", MasonArea.CODEC, this.treeArea);
		output.storeNullable("FarmArea", MasonArea.CODEC, this.farmArea);
		if (!this.tool.isEmpty()) {
			output.store("Tool", ItemStack.CODEC, this.tool);
		}
		output.storeNullable("Owner", UUIDUtil.CODEC, this.owner);
		output.storeNullable("Chest", BlockPos.CODEC, this.chest);
		output.storeNullable("CornerA", BlockPos.CODEC, this.cornerA);
		output.storeNullable("CornerB", BlockPos.CODEC, this.cornerB);
		if (!this.carried.isEmpty()) {
			output.store("Carried", ItemStack.CODEC, this.carried);
		}
		output.store("Harvest", ItemStack.CODEC.listOf(), this.harvest);
		output.putInt("Guard", this.guard);
		output.storeNullable("Spot", BlockPos.CODEC, this.spot);
		output.storeNullable("Cushion", UUIDUtil.CODEC, this.cushion);
		this.expedition.save(output);
		output.storeNullable("Bed", UUIDUtil.CODEC, this.bed);
		output.storeNullable("BedPos", BlockPos.CODEC, this.bedPos);
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		setTier(input.getIntOr("Tier", TIER_NONE));
		this.planMode = input.getIntOr("PlanMode", PLAN_NONE);
		this.mineA = input.read("MineA", BlockPos.CODEC).orElse(null);
		this.mineB = input.read("MineB", BlockPos.CODEC).orElse(null);
		this.animalArea = input.read("AnimalArea", MasonArea.CODEC).orElse(null);
		this.treeArea = input.read("TreeArea", MasonArea.CODEC).orElse(null);
		this.farmArea = input.read("FarmArea", MasonArea.CODEC).orElse(null);
		this.tool = input.read("Tool", ItemStack.CODEC).orElse(ItemStack.EMPTY);
		this.entityData.set(DATA_BELT, input.getIntOr("Belt", MasonChestLabel.NO_BELT));
		this.owner = input.read("Owner", UUIDUtil.CODEC).orElse(null);
		this.chest = input.read("Chest", BlockPos.CODEC).orElse(null);
		if (this.chest != null) {
			this.setHomeTo(this.chest, IDLE_RADIUS);
		}
		this.cornerA = input.read("CornerA", BlockPos.CODEC).orElse(null);
		this.cornerB = input.read("CornerB", BlockPos.CODEC).orElse(null);
		this.carried = input.read("Carried", ItemStack.CODEC).orElse(ItemStack.EMPTY);
		this.harvest.clear();
		input.read("Harvest", ItemStack.CODEC.listOf()).ifPresent(this.harvest::addAll);
		this.guard = input.getIntOr("Guard", MasonFighter.WORK);
		this.spot = input.read("Spot", BlockPos.CODEC).orElse(null);
		this.cushion = input.read("Cushion", UUIDUtil.CODEC).orElse(null);
		this.expedition.load(input);
		this.bed = input.read("Bed", UUIDUtil.CODEC).orElse(null);
		this.bedPos = input.read("BedPos", BlockPos.CODEC).orElse(null);
		if (this.spot != null) {
			this.setHomeTo(this.spot, 2);
		} else if (this.guard == MasonFighter.FOLLOW) {
			this.clearHome();
		}
	}

	// 12-20 Lonzi (3rd round): at night a Mason with a bed (a cushion) walks to it and sleeps on it until morning.
	private static final class NapGoal extends Goal {
		private final TuffMason mason;
		private int repath;

		private NapGoal(final TuffMason mason) {
			this.mason = mason;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		private boolean sleepy() {
			return this.mason.bedPos != null && this.mason.guard == MasonFighter.WORK && this.mason.expedition.isHome()
					&& this.mason.level().isDarkOutside() && this.mason.getTarget() == null
					&& this.mason.distanceToSqr(Vec3.atBottomCenterOf(this.mason.bedPos)) < 48 * 48;
		}

		@Override
		public boolean canUse() {
			if (!sleepy()) {
				return false;
			}
			if (this.mason.findBed() == null) {
				this.mason.bed = null;   // the cushion is gone
				this.mason.bedPos = null;
				return false;
			}
			return true;
		}

		@Override
		public boolean canContinueToUse() {
			return sleepy() && this.mason.findBed() != null;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			Cushion cushion = this.mason.findBed();
			if (cushion == null || this.mason.getVehicle() == cushion) {
				return;
			}
			if (this.mason.distanceToSqr(cushion) > 1.6 * 1.6) {
				if (--this.repath <= 0) {
					this.mason.getNavigation().moveTo(cushion.getX(), cushion.getY(), cushion.getZ(), 0.8);
					this.repath = 20;
				}
			} else if (!cushion.isVehicle()) {
				this.mason.getNavigation().stop();
				this.mason.startRiding(cushion);
				this.mason.playSound(SoundEvents.CUSHION_SIT, 0.8F, 1.3F);
			}
		}

		@Override
		public void stop() {
			if (this.mason.getVehicle() instanceof Cushion) {
				this.mason.stopRiding(); // morning
			}
		}
	}

	private static final class WorkGoal extends Goal {
		private final TuffMason mason;

		private WorkGoal(final TuffMason mason) {
			this.mason = mason;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (this.mason.guard != MasonFighter.WORK || !this.mason.expedition.isHome()) {
				return false; // a fighter following or guarding doesn't work, nor one on an expedition
			}
			if (this.mason.level() instanceof ServerLevel level && !this.mason.hasWork()) {
				this.mason.findChores(level);
			}
			return this.mason.hasWork();
		}

		@Override
		public boolean canContinueToUse() {
			return this.mason.guard == MasonFighter.WORK && this.mason.expedition.isHome() && this.mason.hasWork();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			if (this.mason.level() instanceof ServerLevel level) {
				this.mason.workTick(level);
			}
		}
	}
}
