package sk.kormos.wardenway.entity;

import net.minecraft.world.item.component.SwingAnimation;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.DustParticleOptions;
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

import sk.kormos.wardenway.ModSounds;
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
 * Where it works (12-27 Lonzi): one job at a time, picked by the Plan clicked on it - the Plan's mode is the job, its box
 * where. Up to 3 boxes of that job (a 4th replaces the oldest); a box in another mode switches the job and forgets the
 * old boxes. A Plan without a box (a second click of the same Plan) changes nothing. Pen, forest and field: a box at
 * random each round; building and mining: one box after another. Without a box Plan it only strolls around its chest.
 * Nothing to do (or a full chest - it keeps its load and waits): it sleeps on a cushion near the chest (only drawn).
 * Hunger: a Cooked Porkchop every 1-2 Minecraft days, from up to 16 given by hand; none left = it stands, eyes closed,
 * a porkchop above its head, until fed. An empty hand shows its job, boxes (outlined with particles) and porkchops.
 * A dye gives it a colored belt (shears remove it); the pouch on its back swells with what it carries.
 * 40 HP, heals slowly. Shift + empty hand picks it up as an item (tier and belt stay, chest and jobs don't).
 */
public class TuffMason extends PathfinderMob {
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
	// bits of getHints (MasonHints, only while you look at it)
	public static final int HINT_CHEST = 5;   // not tied to a chest yet
	public static final int HINT_FULL = 6;    // its chest is full, it waits
	public static final int HINT_HUNGRY = 7;  // no porkchop left
	public static final int HINT_NO_JOB = 8;  // no box Plan: it only strolls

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
	private static final int MAX_AREAS = 3;          // 12-27 Lonzi: up to 3 boxes of the one job
	public static final int MAX_PORKCHOPS = 16;
	private static final int MEAL_MIN_TICKS = 24000;  // a meal every 1-2 Minecraft days (Lonzi)
	private static final int MEAL_MAX_TICKS = 48000;
	private static final int NAP_RADIUS = 3;          // it sleeps on a free spot this close to its chest
	private static final int INFO_TICKS = 100;        // a click shows its boxes and job for 5 s
	private static final int FULL_RETRY_TICKS = 200;  // a full chest is tried again every 10 s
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
	// what it needs from you (bits HINT_*), shown only while the player looks at it (MasonHints)
	private static final EntityDataAccessor<Integer> DATA_HINTS = SynchedEntityData.defineId(TuffMason.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> DATA_ASLEEP = SynchedEntityData.defineId(TuffMason.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> DATA_HUNGRY = SynchedEntityData.defineId(TuffMason.class, EntityDataSerializers.BOOLEAN);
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
	public static final int ACT_HUNGRY = 10;
	private static final int PROBLEM_TICKS = 20 * 8;
	private int problemTicks;

	private @Nullable UUID owner;
	private @Nullable BlockPos chest;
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
	private ItemStack tool = ItemStack.EMPTY;              // the miner's pickaxe, borrowed from the chest
	private boolean warnedNoPickaxe;
	private final List<MasonArea> areas = new ArrayList<>(); // 12-27: up to MAX_AREAS boxes of the one job (planMode)
	private @Nullable MasonArea workArea;                    // the box of this round, picked at random
	private int planMode = PLAN_NONE; // the one job, from the last box Plan
	private final List<ItemStack> seedBag = new ArrayList<>(); // a farmer's seeds of every kind, sown evenly
	private final Map<Block, Integer> cropCounts = new HashMap<>(); // plants per kind in the field being sown
	private int porkchops;
	private int mealTicks = -1;   // until the next meal; -1 = not rolled yet
	private int fullWait;         // its chest was full: it waits this long before trying again
	private int infoTicks;
	private @Nullable UUID infoPlayer;
	private @Nullable BlockPos napSpot;
	private int guard = MasonFighter.WORK;   // the fighter's order: MasonFighter.WORK / FOLLOW / SIT / STAY
	private @Nullable BlockPos spot;         // where it stays
	private final MasonExpedition expedition = new MasonExpedition(this); // 12-20: the compass layer (MasonExpedition)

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
		this.goalSelector.addGoal(0, new HungryGoal(this));
		this.goalSelector.addGoal(1, new MasonExpedition.TripGoal(this));
		this.goalSelector.addGoal(1, new WorkGoal(this));
		this.goalSelector.addGoal(1, new MasonFighter.FollowOwnerGoal(this));
		this.goalSelector.addGoal(1, new MasonFighter.GuardSpotGoal(this));
		this.goalSelector.addGoal(2, new SleepGoal(this));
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
				this.entityData.set(DATA_HINTS, hints());   // here, not in the AI step: also a Mason with NoAI shows it
			}
			if (this.infoTicks > 0 && this.infoTicks-- % 10 == 0) {
				showAreaOutline(level);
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

	public void orderStay(final BlockPos at) {
		this.guard = MasonFighter.STAY;
		this.spot = at;
		this.setHomeTo(at, 2);
		if (this.isPassenger()) {
			this.stopRiding();
		}
	}

	public void orderFollow() {
		this.guard = MasonFighter.FOLLOW;
		this.spot = null;
		this.clearHome();
		if (this.isPassenger()) {
			this.stopRiding();
		}
	}

	// Back to its jobs around the chest (a Plan given to it).
	private void orderWork() {
		this.guard = MasonFighter.WORK;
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

	public int getHints() {
		return this.entityData.get(DATA_HINTS);
	}

	public boolean isAsleep() {
		return this.entityData.get(DATA_ASLEEP);
	}

	public boolean isHungry() {
		return this.entityData.get(DATA_HUNGRY);
	}

	// The one thing it needs most: its chest, food, room in the chest, a job.
	private int hints() {
		if (this.guard != MasonFighter.WORK || !this.expedition.isHome()) {
			return 0;
		}
		if (this.chest == null) {
			return 1 << HINT_CHEST;   // 12-21 Lonzi: also before the first Plan
		}
		if (isHungry()) {
			return 1 << HINT_HUNGRY;
		}
		if (this.fullWait > 0) {
			return 1 << HINT_FULL;
		}
		return this.areas.isEmpty() && getTier() >= TIER_BREEDER ? 1 << HINT_NO_JOB : 0;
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
		entityData.define(DATA_HINTS, 0);
		entityData.define(DATA_ASLEEP, false);
		entityData.define(DATA_HUNGRY, false);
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
		mealTick(level);
		if (this.fullWait > 0) {
			this.fullWait--;
		}
		if (this.problemTicks > 0) {
			this.problemTicks--;
		} else if (this.infoTicks > 0) {
			// the job from a click stays on show
		} else if (isHungry()) {
			this.entityData.set(DATA_ACTIVITY, ACT_HUNGRY);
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
		return this.planMode == PLAN_BUILD && !this.areas.isEmpty();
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
		return this.planMode == PLAN_MINE && !this.areas.isEmpty();
	}

	// A Plan's box: one more box of the same job (up to MAX_AREAS, the oldest goes), or a new job that forgets the old boxes.
	// Also the entry point for tests.
	public void assignArea(final int mode, final BlockPos a, final BlockPos b) {
		if (mode != this.planMode) {
			clearJobs();
		}
		this.planMode = mode;
		this.areas.add(MasonArea.of(a, b));
		if (this.areas.size() > MAX_AREAS) {
			this.areas.removeFirst();
		}
		this.warnedNoBlocks = false;
		this.warnedNoPickaxe = false;
	}

	public List<MasonArea> getAreas() {
		return List.copyOf(this.areas);
	}

	// Forgets the job, its boxes and what it queued; the borrowed pickaxe and spare seeds go back to the chest with the load.
	// A tree already being cut is finished first, so no half tree is left standing.
	private void clearJobs() {
		this.planMode = PLAN_NONE;
		this.areas.clear();
		this.workArea = null;
		this.feedQueue.clear();
		this.cropQueue.clear();
		this.boneMealQueue.clear();
		this.sowQueue.clear();
		this.harvest.addAll(this.seedBag);
		this.seedBag.clear();
		if (!this.tool.isEmpty()) {
			this.harvest.add(this.tool);
			this.tool = ItemStack.EMPTY;
		}
	}

	public int getPlanMode() {
		return this.planMode;
	}

	public int getPorkchops() {
		return this.porkchops;
	}

	// --- hunger (12-27 Lonzi) ---

	private void mealTick(final ServerLevel level) {
		if (this.mealTicks < 0) {
			this.mealTicks = rollMeal();
		}
		if (isHungry() || --this.mealTicks > 0) {
			return;
		}
		if (this.porkchops > 0) {
			eat(level);
		} else {
			this.entityData.set(DATA_HUNGRY, true);   // it stops where it is (HungryGoal)
			this.getNavigation().stop();
		}
	}

	private int rollMeal() {
		return MEAL_MIN_TICKS + this.getRandom().nextInt(MEAL_MAX_TICKS - MEAL_MIN_TICKS + 1);
	}

	private void eat(final ServerLevel level) {
		this.porkchops--;
		this.mealTicks = rollMeal();
		this.entityData.set(DATA_HUNGRY, false);
		level.playSound(null, getX(), getY(), getZ(), ModSounds.vanilla("entity.generic.eat"), SoundSource.NEUTRAL, 0.8F, 1.2F);
		level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.7, getZ(), 5, 0.3, 0.3, 0.3, 0.0);
	}

	// Cooked Porkchops by hand, up to MAX_PORKCHOPS; a hungry Mason eats one at once.
	private void feed(final Player player, final ItemStack held) {
		int given = Math.min(MAX_PORKCHOPS - this.porkchops, held.getCount());
		if (given <= 0) {
			tell(player, Component.translatable("entity.wardenheart.tuff_mason.porkchops_full", MAX_PORKCHOPS));
			return;
		}
		this.porkchops += given;
		if (!player.hasInfiniteMaterials()) {
			held.shrink(given);
		}
		if (isHungry() && this.level() instanceof ServerLevel level) {
			eat(level);
		}
		tell(player, Component.translatable("entity.wardenheart.tuff_mason.porkchops", this.porkchops, MAX_PORKCHOPS));
	}

	// --- what it shows on a click ---

	private void showInfo(final Player player) {
		this.infoTicks = INFO_TICKS;
		this.infoPlayer = player.getUUID();
		this.entityData.set(DATA_ACTIVITY, jobIcon());
		tell(player, Component.translatable("entity.wardenheart.tuff_mason.info", jobName(), this.areas.size(), MAX_AREAS, this.porkchops, MAX_PORKCHOPS));
	}

	private int jobIcon() {
		return switch (this.planMode) {
			case PLAN_ANIMALS -> ACT_FEED;
			case PLAN_TREES -> ACT_CUT;
			case PLAN_FARM -> ACT_FARM;
			case PLAN_BUILD -> ACT_BUILD;
			case PLAN_MINE -> ACT_MINE;
			default -> ACT_NONE;
		};
	}

	private Component jobName() {
		return Component.translatable(this.planMode == PLAN_NONE ? "entity.wardenheart.tuff_mason.job.none" : "entity.wardenheart.tuff_mason.job." + this.planMode);
	}

	// The outline of its boxes, for the player who clicked: boxes that overlap or touch make one shape (only the outer edge glows).
	private void showAreaOutline(final ServerLevel level) {
		ServerPlayer player = this.infoPlayer == null || level.getServer() == null ? null : level.getServer().getPlayerList().getPlayer(this.infoPlayer);
		if (player == null || this.areas.isEmpty()) {
			return;
		}
		Map<Long, Integer> cells = new HashMap<>();   // column -> the height of its glow
		for (MasonArea area : this.areas) {
			for (int x = area.min().getX(); x <= area.max().getX(); x++) {
				for (int z = area.min().getZ(); z <= area.max().getZ(); z++) {
					cells.merge(column(x, z), area.min().getY() + 1, Math::max);
				}
			}
		}
		DustParticleOptions dust = new DustParticleOptions(OUTLINE_COLORS[Math.clamp(this.planMode, 0, OUTLINE_COLORS.length - 1)], 1.2F);
		for (Map.Entry<Long, Integer> cell : cells.entrySet()) {
			int x = (int) (cell.getKey() >> 32);
			int z = (int) (long) cell.getKey();
			double y = cell.getValue() + 0.1;
			int[][] sides = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
			for (int[] side : sides) {
				if (cells.containsKey(column(x + side[0], z + side[1]))) {
					continue;   // inside the shape
				}
				for (double t : new double[] { 0.25, 0.75 }) {
					double px = side[0] != 0 ? x + (side[0] > 0 ? 1.0 : 0.0) : x + t;
					double pz = side[1] != 0 ? z + (side[1] > 0 ? 1.0 : 0.0) : z + t;
					level.sendParticles(player, dust, true, true, px, y, pz, 1, 0.0, 0.0, 0.0, 0.0);
				}
			}
		}
	}

	// pen gold, forest copper, field green, building white, mine purple
	private static final int[] OUTLINE_COLORS = { 0xFFD24A, 0xE77C56, 0x6CC24A, 0xF0F0F0, 0xA070E0 };

	private static long column(final int x, final int z) {
		return ((long) x << 32) | (z & 0xFFFFFFFFL);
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
		} else if (held.is(Items.COOKED_PORKCHOP)) {
			feed(player, held);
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
			this.infoTicks = INFO_TICKS;   // and its boxes glow
			this.infoPlayer = player.getUUID();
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
			showInfo(player);   // 12-27 Lonzi: an empty hand shows its job, boxes and porkchops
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
		BlockPos newChest = plan.chest().orElse(null);
		if (!hasBox && (newChest == null || newChest.equals(this.chest))) {
			// 12-27 Lonzi: the same Plan again (its box already taken) changes nothing - a double click must not wipe the job
			tell(player, Component.translatable("entity.wardenheart.tuff_mason.plan_no_area"));
			return;
		}

		assignJob(newChest, null, null);
		this.owner = player.getUUID();
		orderWork(); // a fighter given a Plan goes back to work
		if (hasBox) {
			assignArea(mode, plan.cornerA().get(), plan.cornerB().get());
			planStack.set(ModDataComponents.MASON_PLAN, plan.withoutCorners());
			tell(player, Component.translatable("entity.wardenheart.tuff_mason.area_added", jobName(), this.areas.size(), MAX_AREAS));
		} else {
			tell(player, Component.translatable("entity.wardenheart.tuff_mason.plan_taken"));
		}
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
		if (isHungry() || this.fullWait > 0) {
			return false;   // it stands hungry, or waits for room in its chest
		}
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
		if (this.sowQueue.isEmpty() && !this.seedBag.isEmpty()) {
			this.harvest.addAll(this.seedBag);   // spare seeds back to the chest
			this.seedBag.clear();
		}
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
		if ((this.problemTicks <= 0 && this.infoTicks <= 0) || activity == ACT_PROBLEM) {
			this.entityData.set(DATA_ACTIVITY, activity);
		}
	}

	// Called while idle: looks for something to do in one of its boxes.
	private void findChores(final ServerLevel level) {
		// A countdown, not tickCount % N: goals are polled every 2nd tick, and which tick depends on the
		// entity id - with an odd id "tickCount % 100 == 0" would never come up.
		if (this.chest == null || this.areas.isEmpty() || --this.choreDelay > 0) {
			return;
		}
		this.choreDelay = CHORE_POLLS;
		// 12-27 Lonzi: several boxes of one job - a different one at random each round, not always the first
		this.workArea = this.areas.get(this.getRandom().nextInt(this.areas.size()));
		if ((doesJob(PLAN_FARM) || doesJob(PLAN_TREES)) && !chestHasRoom(level)) {
			this.fullWait = FULL_RETRY_TICKS;   // nowhere to put a harvest: it waits
			return;
		}
		if (doesJob(PLAN_FARM)) {
			this.cropQueue.addAll(findRipeCrops(level));
			if (this.cropQueue.isEmpty()) {
				planSowing(level);
			}
			if (this.cropQueue.isEmpty() && this.sowQueue.isEmpty()) {
				planBoneMeal(level);
			}
		}
		if (doesJob(PLAN_ANIMALS)) {
			planFeeding(level);
		}
		if (doesJob(PLAN_TREES) && !hasWork() && ++this.treeChoreRound >= TREE_CHORE_ROUNDS) {
			this.treeChoreRound = 0;
			MasonTrees.findNearest(level, this.workArea.from(TREE_HEIGHT_RANGE), this.workArea.to(TREE_HEIGHT_RANGE), this.blockPosition()).ifPresent(this::startTree);
		}
	}

	// Its job, and it has a box for it. Build and mine have their own checks (canBuild, canMine).
	private boolean doesJob(final int mode) {
		return this.planMode == mode && getTier() >= mode + 1 && !this.areas.isEmpty();
	}

	private boolean chestHasRoom(final ServerLevel level) {
		Container container = chestContainer(level);
		if (container == null) {
			return false;
		}
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			if (container.getItem(slot).isEmpty()) {
				return true;
			}
		}
		return false;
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
		return this.workArea != null ? this.workArea : this.areas.isEmpty() ? MasonArea.around(this.chest, WORK_RADIUS) : this.areas.getFirst();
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
			this.areas.removeFirst();   // this box is dug out: the next one, in order
			if (this.areas.isEmpty()) {
				this.planMode = PLAN_NONE;
				this.harvest.add(this.tool);
				this.tool = ItemStack.EMPTY;
			}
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
		if (this.areas.isEmpty()) {
			return null;
		}
		MasonArea site = this.areas.getFirst();
		for (int y = site.max().getY(); y >= site.min().getY(); y--) {
			for (int x = site.min().getX(); x <= site.max().getX(); x++) {
				for (int z = site.min().getZ(); z <= site.max().getZ(); z++) {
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
			this.areas.removeFirst();   // built: the next box, in order
			if (this.areas.isEmpty()) {
				this.planMode = PLAN_NONE;
			}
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
		if (this.areas.isEmpty()) {
			return null;
		}
		BlockPos min = this.areas.getFirst().min();
		BlockPos max = this.areas.getFirst().max();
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

	// Takes up to max of a random matching stack (12-27 Lonzi: pigs get carrots, potatoes and beetroots, not always the first).
	private ItemStack takeAnyFromChest(final ServerLevel level, final java.util.function.Predicate<ItemStack> filter, final int max) {
		Container container = chestContainer(level);
		if (container == null) {
			return ItemStack.EMPTY;
		}
		List<Integer> slots = new ArrayList<>();
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			if (!container.getItem(slot).isEmpty() && filter.test(container.getItem(slot))) {
				slots.add(slot);
			}
		}
		if (slots.isEmpty()) {
			return ItemStack.EMPTY;
		}
		int slot = slots.get(this.getRandom().nextInt(slots.size()));
		ItemStack taken = container.removeItem(slot, Math.min(max, container.getItem(slot).getCount()));
		container.setChanged();
		return taken;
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

	// Feeding (12-27 Lonzi): one animal per block of the pen (a 4x4 box = 16, babies count), in an even mix - the room is
	// shared out equally, a kind over its share keeps what it has (nothing is culled) and the other kinds fill the rest:
	// 16 blocks with 12 sheep and 2 cows -> the sheep stay 12, the cows grow to 4. Boxes that overlap or touch are one pen,
	// every block counted once. It feeds the kind furthest below its target; a kind needs two adults of its own.
	private void planFeeding(final ServerLevel level) {
		List<MasonArea> pen = penOf(this.workArea);
		Set<Long> columns = new HashSet<>();
		Set<Animal> animals = new HashSet<>();
		for (MasonArea area : pen) {
			for (int x = area.min().getX(); x <= area.max().getX(); x++) {
				for (int z = area.min().getZ(); z <= area.max().getZ(); z++) {
					columns.add(column(x, z));
				}
			}
			animals.addAll(level.getEntitiesOfClass(Animal.class, area.box(ANIMAL_HEIGHT, ANIMAL_HEIGHT), Animal::isAlive));
		}
		Map<EntityType<?>, List<Animal>> kinds = new HashMap<>();
		animals.forEach(animal -> kinds.computeIfAbsent(animal.getType(), type -> new ArrayList<>()).add(animal));
		Map<EntityType<?>, Integer> counts = new HashMap<>();
		kinds.forEach((type, list) -> counts.put(type, list.size()));
		Map<EntityType<?>, Integer> targets = shareOut(counts, columns.size());

		List<EntityType<?>> order = new ArrayList<>(kinds.keySet());
		order.removeIf(type -> counts.get(type) >= targets.get(type));
		order.sort(Comparator.comparingInt(type -> counts.get(type) - targets.get(type)));   // most missing first
		for (EntityType<?> type : order) {
			List<Animal> ready = kinds.get(type).stream().filter(TuffMason::isReadyToBreed).limit(2).toList();
			if (ready.size() == 2 && hasFoodFor(level, ready.getFirst())) {
				this.feedQueue.addAll(ready);
				return;
			}
		}
	}

	// The box and every box of the job that overlaps or touches it, and theirs.
	private List<MasonArea> penOf(final MasonArea start) {
		List<MasonArea> pen = new ArrayList<>(List.of(start));
		for (int i = 0; i < pen.size(); i++) {
			AABB near = pen.get(i).box(0, 0).inflate(1.0, 64.0, 1.0);
			for (MasonArea other : this.areas) {
				if (!pen.contains(other) && near.intersects(other.box(0, 0))) {
					pen.add(other);
				}
			}
		}
		return pen;
	}

	// Equal shares of the room; a kind at or over its share keeps its count and the rest is shared again among the others.
	public static Map<EntityType<?>, Integer> shareOut(final Map<EntityType<?>, Integer> counts, final int room) {
		Map<EntityType<?>, Integer> targets = new HashMap<>();
		List<EntityType<?>> open = new ArrayList<>(counts.keySet());
		int left = room;
		boolean settled = false;
		while (!settled && !open.isEmpty()) {
			settled = true;
			int share = left / open.size();
			for (java.util.Iterator<EntityType<?>> it = open.iterator(); it.hasNext();) {
				EntityType<?> type = it.next();
				if (counts.get(type) >= share) {
					targets.put(type, counts.get(type));
					left -= counts.get(type);
					it.remove();
					settled = false;
				}
			}
		}
		for (int i = 0; i < open.size(); i++) {
			targets.put(open.get(i), left / open.size() + (i < left % open.size() ? 1 : 0));
		}
		return targets;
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
			this.carried = takeAnyFromChest(level, animal::isFood, this.feedQueue.size());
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

	// Sowing: the air above empty farmland in the box, when the chest has seeds. It also counts the plants of every kind
	// there, so the field stays even (12-27 Lonzi: potatoes, carrots and wheat alike, not only the first stack's kind).
	private void planSowing(final ServerLevel level) {
		if (!chestHas(level, TuffMason::isSeed)) {
			return;
		}

		this.cropCounts.clear();
		for (BlockPos pos : BlockPos.betweenClosed(farmland().from(FARM_HEIGHT), farmland().to(FARM_HEIGHT))) {
			BlockState state = level.getBlockState(pos);
			if (state.getBlock() instanceof CropBlock) {
				this.cropCounts.merge(state.getBlock(), 1, Integer::sum);
			} else if (state.is(Blocks.FARMLAND) && level.getBlockState(pos.above()).isAir() && this.sowQueue.size() < HARVEST_BATCH) {
				this.sowQueue.add(pos.above().immutable());
			}
		}
	}

	// The seed kind with the fewest plants in the field, a tie at random.
	private @Nullable Item leastPlanted(final List<Item> kinds, final Map<Block, Integer> counts) {
		List<Item> shuffled = new ArrayList<>(kinds);
		java.util.Collections.shuffle(shuffled, new java.util.Random(this.getRandom().nextLong()));
		return shuffled.stream().min(Comparator.comparingInt(item -> counts.getOrDefault(((BlockItem) item).getBlock(), 0))).orElse(null);
	}

	private static boolean isSeed(final ItemStack stack) {
		return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof CropBlock;
	}

	private void sowTick(final ServerLevel level) {
		BlockPos pos = this.sowQueue.peek();
		if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.below()).is(Blocks.FARMLAND)) {
			this.sowQueue.poll();
		} else if (!this.carried.isEmpty()) {
			depositTick(level);   // food or bone meal in its hands goes back first
		} else if (this.seedBag.isEmpty()) {
			fetchSeeds(level);
		} else if (walkTo(pos, CROP_REACH)) {
			Item kind = leastPlanted(this.seedBag.stream().map(ItemStack::getItem).distinct().toList(), this.cropCounts);
			ItemStack seed = this.seedBag.stream().filter(stack -> stack.is(kind)).findFirst().orElseThrow();
			BlockState crop = ((BlockItem) kind).getBlock().defaultBlockState();
			if (crop.canSurvive(level, pos)) {
				level.setBlock(pos, crop, 3);
				level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
				this.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
				seed.shrink(1);
				this.seedBag.removeIf(ItemStack::isEmpty);
				this.cropCounts.merge(crop.getBlock(), 1, Integer::sum);
			}
			this.sowQueue.poll();
			this.workDelay = PLACE_DELAY_TICKS;
		}
	}

	// Seeds for the whole queue, spread over every kind in the chest: each spot goes to the kind with the fewest plants,
	// counting what it already means to sow.
	private void fetchSeeds(final ServerLevel level) {
		if (!walkTo(this.chest, CHEST_REACH)) {
			return;
		}
		Container container = chestContainer(level);
		Map<Item, Integer> inChest = new HashMap<>();
		for (int slot = 0; container != null && slot < container.getContainerSize(); slot++) {
			ItemStack stack = container.getItem(slot);
			if (!stack.isEmpty() && isSeed(stack)) {
				inChest.merge(stack.getItem(), stack.getCount(), Integer::sum);
			}
		}
		Map<Block, Integer> planned = new HashMap<>(this.cropCounts);
		Map<Item, Integer> wanted = new HashMap<>();
		for (int i = 0; i < this.sowQueue.size(); i++) {
			List<Item> left = inChest.keySet().stream().filter(item -> wanted.getOrDefault(item, 0) < inChest.get(item)).toList();
			Item kind = leastPlanted(left, planned);
			if (kind == null) {
				break;
			}
			wanted.merge(kind, 1, Integer::sum);
			planned.merge(((BlockItem) kind).getBlock(), 1, Integer::sum);
		}
		wanted.forEach((kind, count) -> {
			for (int need = count; need > 0;) {
				ItemStack taken = takeFromChest(level, stack -> stack.is(kind), need);
				if (taken.isEmpty()) {
					break;
				}
				need -= taken.getCount();
				this.seedBag.add(taken);
			}
		});
		if (this.seedBag.isEmpty()) {
			this.sowQueue.clear();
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

	// Empties everything it carries into the chest. 12-27 Lonzi: what doesn't fit stays in its pouch, nothing lands on the
	// ground - it waits (asleep on its cushion) and tries again in a while. A chest that is gone: the load drops there.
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
				if (rest.isEmpty()) {
					continue;
				}
				if (container == null) {
					level.addFreshEntity(new ItemEntity(level, getX(), getY() + 0.5, getZ(), rest));
				} else {
					this.harvest.add(rest);
				}
			}
			if (!this.harvest.isEmpty()) {
				this.fullWait = FULL_RETRY_TICKS;
			}
		}
	}

	private void dropCarried() {
		if (this.level() instanceof ServerLevel level) {
			List<ItemStack> load = new ArrayList<>(this.harvest);
			load.add(this.carried);
			load.add(this.tool);
			load.addAll(this.seedBag);
			this.seedBag.clear();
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
		output.store("Areas", MasonArea.CODEC.listOf(), this.areas);
		output.putInt("Porkchops", this.porkchops);
		output.putInt("MealTicks", this.mealTicks);
		output.putBoolean("Hungry", isHungry());
		if (!this.tool.isEmpty()) {
			output.store("Tool", ItemStack.CODEC, this.tool);
		}
		output.storeNullable("Owner", UUIDUtil.CODEC, this.owner);
		output.storeNullable("Chest", BlockPos.CODEC, this.chest);
		if (!this.carried.isEmpty()) {
			output.store("Carried", ItemStack.CODEC, this.carried);
		}
		List<ItemStack> pouch = new ArrayList<>(this.harvest);
		pouch.addAll(this.seedBag);   // spare seeds wait in the pouch like a harvest
		output.store("Harvest", ItemStack.CODEC.listOf(), pouch);
		output.putInt("Guard", this.guard);
		output.storeNullable("Spot", BlockPos.CODEC, this.spot);
		this.expedition.save(output);
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		setTier(input.getIntOr("Tier", TIER_NONE));
		this.planMode = input.getIntOr("PlanMode", PLAN_NONE);
		this.areas.clear();
		input.read("Areas", MasonArea.CODEC.listOf()).ifPresent(this.areas::addAll);
		if (this.areas.isEmpty()) {   // a save from before 12-27: one box per job
			String[][] old = { { "AnimalArea" }, { "TreeArea" }, { "FarmArea" }, { "CornerA", "CornerB" }, { "MineA", "MineB" } };
			if (this.planMode >= PLAN_ANIMALS && this.planMode <= PLAN_MINE) {
				String[] keys = old[this.planMode];
				if (keys.length == 1) {
					input.read(keys[0], MasonArea.CODEC).ifPresent(this.areas::add);
				} else {
					BlockPos a = input.read(keys[0], BlockPos.CODEC).orElse(null);
					BlockPos b = input.read(keys[1], BlockPos.CODEC).orElse(null);
					if (a != null && b != null) {
						this.areas.add(MasonArea.of(a, b));
					}
				}
			}
		}
		if (this.areas.isEmpty()) {
			this.planMode = PLAN_NONE;
		}
		this.porkchops = input.getIntOr("Porkchops", 0);
		this.mealTicks = input.getIntOr("MealTicks", -1);
		this.entityData.set(DATA_HUNGRY, input.getBooleanOr("Hungry", false));
		this.tool = input.read("Tool", ItemStack.CODEC).orElse(ItemStack.EMPTY);
		this.entityData.set(DATA_BELT, input.getIntOr("Belt", MasonChestLabel.NO_BELT));
		this.owner = input.read("Owner", UUIDUtil.CODEC).orElse(null);
		this.chest = input.read("Chest", BlockPos.CODEC).orElse(null);
		if (this.chest != null) {
			this.setHomeTo(this.chest, IDLE_RADIUS);
		}
		this.carried = input.read("Carried", ItemStack.CODEC).orElse(ItemStack.EMPTY);
		this.harvest.clear();
		input.read("Harvest", ItemStack.CODEC.listOf()).ifPresent(this.harvest::addAll);
		this.guard = input.getIntOr("Guard", MasonFighter.WORK);
		if (this.guard == MasonFighter.SIT) {
			this.guard = MasonFighter.STAY;   // sat on a cushion before 12-27: now it just stays there
		}
		this.spot = input.read("Spot", BlockPos.CODEC).orElse(null);
		this.expedition.load(input);
		if (this.spot != null) {
			this.setHomeTo(this.spot, 2);
		} else if (this.guard == MasonFighter.FOLLOW) {
			this.clearHome();
		}
	}

	// Out of porkchops (12-27 Lonzi): it stops where it is, eyes closed, a porkchop above its head, until it is fed.
	private static final class HungryGoal extends Goal {
		private final TuffMason mason;

		private HungryGoal(final TuffMason mason) {
			this.mason = mason;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return this.mason.isHungry() && this.mason.guard == MasonFighter.WORK && this.mason.expedition.isHome();
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			this.mason.getNavigation().stop();
		}
	}

	// 12-27 Lonzi: a job but nothing to do right now (or a full chest): it lies down on a cushion on a free spot within
	// NAP_RADIUS of its chest, picked at random, and sleeps until there is work again. The cushion is only drawn
	// (TuffMasonRenderer): nothing in the world to break or trip over. Without a job it strolls around the chest instead.
	private static final class SleepGoal extends Goal {
		private final TuffMason mason;
		private int repath;
		private int walking;

		private SleepGoal(final TuffMason mason) {
			this.mason = mason;
			this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
		}

		private boolean sleepy() {
			TuffMason m = this.mason;
			return m.guard == MasonFighter.WORK && m.expedition.isHome() && m.chest != null && !m.isHungry() && m.getTarget() == null
					&& (!m.areas.isEmpty() || m.fullWait > 0) && !m.hasWork();
		}

		@Override
		public boolean canUse() {
			if (!sleepy() || !(this.mason.level() instanceof ServerLevel level)) {
				return false;
			}
			this.mason.napSpot = this.mason.findNapSpot(level);
			return this.mason.napSpot != null;
		}

		@Override
		public boolean canContinueToUse() {
			return sleepy() && this.mason.napSpot != null;
		}

		@Override
		public void start() {
			this.repath = 0;
			this.walking = 0;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			BlockPos spot = this.mason.napSpot;
			if (spot == null || this.mason.isAsleep()) {
				this.mason.getNavigation().stop();
				return;
			}
			Vec3 center = Vec3.atBottomCenterOf(spot);
			if (this.mason.position().distanceToSqr(center) > 0.4 * 0.4 && ++this.walking < 200) {
				if (--this.repath <= 0) {
					this.mason.getNavigation().moveTo(center.x, center.y, center.z, 0.8);
					this.repath = 20;
				}
				return;
			}
			this.mason.getNavigation().stop();
			if (this.walking < 200) {
				this.mason.setPos(center.x, center.y, center.z);
			}
			this.mason.entityData.set(DATA_ASLEEP, true);
			this.mason.playSound(SoundEvents.CUSHION_SIT, 0.8F, 1.3F);
		}

		@Override
		public void stop() {
			if (this.mason.isAsleep()) {
				this.mason.playSound(SoundEvents.CUSHION_SIT, 0.6F, 1.6F);   // up again
			}
			this.mason.entityData.set(DATA_ASLEEP, false);
			this.mason.napSpot = null;
		}
	}

	// A free spot near the chest: room for it, solid ground under it, no water.
	private @Nullable BlockPos findNapSpot(final ServerLevel level) {
		for (int i = 0; i < 24; i++) {
			BlockPos pos = this.chest.offset(this.getRandom().nextIntBetweenInclusive(-NAP_RADIUS, NAP_RADIUS),
					this.getRandom().nextIntBetweenInclusive(-1, 1), this.getRandom().nextIntBetweenInclusive(-NAP_RADIUS, NAP_RADIUS));
			if (!pos.equals(this.chest) && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
					&& level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
					&& level.getFluidState(pos).isEmpty()
					&& level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) {
				return pos;
			}
		}
		return null;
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
