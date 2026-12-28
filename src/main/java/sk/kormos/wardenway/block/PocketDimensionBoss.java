package sk.kormos.wardenway.block;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.SpawnUtil;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SculkShriekerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import sk.kormos.wardenway.entity.ModEntities;
import sk.kormos.wardenway.entity.SculkColossus;
import sk.kormos.wardenway.item.ModItems;
import sk.kormos.wardenway.item.WardenArmorEffects;

/**
 * The pocket dimension's "special" occupant (roadmap step 10, replacing the earlier placeholder
 * single Warden PocketDimensionSetup used to spawn directly) - a scaled-up, slowed-down, buffed
 * Warden boss fight with three tool-specific phases. The actual damage-gating/phase-progression
 * logic lives in BossFightEvents; this class only spawns things and holds the state both classes
 * read and write.
 *
 * Deliberately plain static state, not persisted to disk or attached to the entity via NBT - this
 * dimension only ever has one boss alive at a time, so a singleton in-memory holder is enough
 * (same reasoning as PortalReturnTracker/AncientPortalShriekerTrigger elsewhere in this project).
 * A server restart mid-fight loses phase progress (the boss itself, an ordinary entity, still
 * reloads fine either way) - an accepted simplification for a 2-player LAN world, not a "the world
 * state is now broken" problem.
 *
 * The four arena shriekers are deliberately NEVER hooked into vanilla's own vibration/game-event
 * listening for anything that matters here - they're placed with CAN_SUMMON left false (vanilla's
 * own default), so even if the boss's own movement happens to trigger a natural vibration shriek
 * near one (sound/animation only), that can never itself summon anything. The actual escalation
 * (tryShriek() + Darkness) is entirely synthetic, fired only from onPhaseBlockBroken() when a
 * PLAYER breaks one of the tracked phase blocks near a shrieker - satisfying "only players and
 * breaking those blocks can activate it, never the boss itself" exactly, rather than trying to
 * selectively suppress vanilla's vibration system.
 *
 * PICKAXE and AXE blocks are grouped into "units" (phaseUnits) - a single block for PICKAXE, or
 * all TREE_HEIGHT trunk logs of one tree for AXE - and clearing a WHOLE unit (not just any one
 * block) is what pays out a small bonus hit of direct damage to the boss plus a progress message,
 * via onPhaseBlockBroken(). HOE works the other way around: its 5 grass plots (hoePendingPositions)
 * are protected from being broken at all, and instead pay out the same way once a plot is actually
 * tilled and PLANTED with wheat (onCropPlanted(), fired from BlockItemMixin). Either way, that
 * bonus damage deliberately bypasses the normal ALLOW_DAMAGE/AFTER_DAMAGE pipeline (see
 * applyBonusDamage) - the boss is immune through that pipeline for as long as the phase isn't
 * cleared (isPhaseCleared()), which is exactly the whole time this bonus damage needs to land.
 */
public class PocketDimensionBoss {
	public enum Phase {
		NONE,
		PICKAXE,
		AXE,
		HOE,
		DONE
	}

	private static final double MAX_HEALTH = 1000.0;
	private static final double MOVEMENT_SPEED = 0.18;
	private static final double SCALE = 1.8;

	// Off to the side of the arrival point, not right on top of it - matches the original
	// placeholder Warden's own spawn spot (PocketDimensionSetup's old WARDEN_SPAWN_NEAR), kept
	// here now that this class owns the boss entirely. Y comes from PocketDimensionSetup's own
	// FLOOR_SURFACE_Y (the single source of truth for this dimension's ground level), not a
	// separately hardcoded copy.
	private static final BlockPos ARENA_CENTER = new BlockPos(0, PocketDimensionSetup.FLOOR_SURFACE_Y, 15);
	private static final int SPAWN_ATTEMPTS = 20;
	private static final int SPAWN_RANGE_XZ = 5;
	private static final int SPAWN_RANGE_Y = 6;

	// Kept comfortably inside the shrieker corners below (~50 blocks out) so a normal fight -
	// chasing the player between phase blocks - never actually brings the boss within vibration
	// range of one, even though that natural path is harmless anyway (see class comment).
	private static final int PHASE_BLOCK_RADIUS = 20;
	private static final int SHIELD_BLOCK_COUNT = 5;
	private static final int TREE_COUNT = 3;
	private static final int TREE_HEIGHT = 5;
	private static final int CROP_COUNT = 5;
	private static final int SEED_CHEST_COUNT = 16;

	private static final int PICKAXE_THRESHOLD_PERCENT = 75;
	private static final int AXE_THRESHOLD_PERCENT = 50;
	private static final int HOE_THRESHOLD_PERCENT = 25;

	// Bonus damage per unit cleared - a reward on top of normal combat, not a replacement for it
	// (MAX_HEALTH is 1000, threshold gaps are 250 each). Trees pay more per unit since a whole tree
	// (5 logs) is more work than a single block. Originally 20/60/20 (too subtle to notice on a
	// 1000 HP bar), bumped to 40/100/40, then dialed block/tree damage back down a bit per the
	// user's own follow-up ("trošku menšíí damage za tie bloky a stromy") - hoe/crop damage stays,
	// that one was confirmed feeling right as-is.
	private static final float SHIELD_BLOCK_DAMAGE = 25.0F;
	private static final float TREE_DAMAGE = 60.0F;
	private static final float CROP_DAMAGE = 40.0F;

	// Death rewards (user's own numbers): 10 Warden Hearts (this is a 2-player game - each player
	// wants their own full set without a second full farming run), a pile of sculk materials, one
	// cosmetic trophy, 1-4 Warden Upgrade Smithing Templates (a second, reliable source alongside
	// the low-odds Ancient City chest find), and a lot of XP. Ender Dragon's own repeat-kill XP is
	// 500 (verified against decompiled EnderDragon#tickDeath - 12000 is a first-kill-only bonus
	// that has no equivalent for a repeatable boss like this one, so 500 is the right number to
	// scale from) - "about 1/4 more" is 625.
	private static final int WARDEN_HEART_DROP_COUNT = 10;
	private static final int ECHO_SHARD_DROP_COUNT = 8;
	private static final int SCULK_DROP_COUNT = 16;
	private static final int SCULK_CATALYST_DROP_COUNT = 4;
	private static final int TEMPLATE_DROP_MAX_COUNT = 4;
	private static final int XP_REWARD = 625 * 3; // v1.5.5 Lonzi: 3x as much

	// 20 minutes, user's own follow-up addition to the death rewards.
	private static final int HERO_OF_THE_VILLAGE_DURATION_TICKS = 20 * 60 * 20;

	// Matches vanilla's own sculk sensor/shrieker listening radius - the distance within which a
	// broken phase block counts as "near" a given shrieker for the synthetic trigger below.
	private static final int SHRIEKER_TRIGGER_RADIUS = 8;
	private static final int SHRIEKER_DARKNESS_RADIUS = 40;

	// Four corners of a square centered on the arena, side length exactly 2*CORNER_OFFSET (70)
	// between adjacent corners - opposite corners end up even further apart (~99 blocks) so no
	// pair is ever "too close". Each gets its own small sculk patch (see placeSculkPatch) - the
	// user's own reasoning: a shrieker needs sculk around it for a Warden to plausibly "come from"
	// (purely visual/thematic here, nothing about the trigger logic actually depends on it).
	private static final int CORNER_OFFSET = 35;
	private static final List<BlockPos> SHRIEKER_POSITIONS = List.of(
			ARENA_CENTER.offset(CORNER_OFFSET, 0, CORNER_OFFSET),
			ARENA_CENTER.offset(-CORNER_OFFSET, 0, CORNER_OFFSET),
			ARENA_CENTER.offset(CORNER_OFFSET, 0, -CORNER_OFFSET),
			ARENA_CENTER.offset(-CORNER_OFFSET, 0, -CORNER_OFFSET));

	// Bounding box radius for each shrieker's sculk patch (11x11) - the inner disc is always solid,
	// the outer band is randomly included per-cell so the patch isn't a hard square. Bumped up from
	// the original 7x7 fallback per the user's own follow-up: "trošku viac sculku... a trošku
	// širšie a väčšie".
	private static final int SCULK_PATCH_RADIUS = 5;
	private static final int SOUL_TORCH_COUNT = 5;
	private static final int SOUL_TORCH_PLACEMENT_ATTEMPTS = SOUL_TORCH_COUNT * 6;

	// Backup Warden re-added per the user's own follow-up ("nechce sa spawnúť warden") - forced
	// directly via SpawnUtil, same as AncientPortalShriekerTrigger's already-proven approach, NOT
	// through vanilla's own natural warning ladder. The user's own research confirms what this
	// project already knew from building that first system: a manually PLACED shrieker's
	// CAN_SUMMON defaults false (so the natural ladder can't summon anything from it even if
	// triggered), and even flipping that flag doesn't help here since the ladder ALSO needs 4
	// separate warning-level increments spaced 10s apart per player to ever reach a summon - a
	// direct force-spawn sidesteps both problems entirely. This was removed once already at the
	// user's own earlier request ("nech sa ten malý warden nespawnuje") and is now being
	// reinstated at their explicit follow-up request.
	//
	// Kept small/local rather than wide (SpawnUtil.trySpawnMob bypasses light-level checks entirely
	// - Mob#checkSpawnRules defaults to `true` and Warden doesn't override it, verified against
	// decompiled source) so a successful spawn lands visibly right near the shrieker instead of
	// somewhere up to 20 blocks off in a pitch-dark arena. The real "no warden" bug turned out to be
	// unrelated to this range at all - see placeShriekers/SculkShriekerBlockEntityMixin.
	private static final int BACKUP_WARDEN_RANGE_XZ = 6;
	private static final int BACKUP_WARDEN_RANGE_Y = 6;
	private static final int BACKUP_WARDEN_SPAWN_ATTEMPTS = 30;

	private static final int PLACEMENT_ATTEMPTS = 30;
	private static final int SHOCKWAVE_RINGS = 4;
	private static final double SHOCKWAVE_RING_STEP = 3.0;
	private static final double SHOCKWAVE_POINTS_PER_BLOCK = 3.0;

	// Mob waves, one per phase, escalating (Lonzi's pick): 2 zombies, then 2 skeletons, then
	// 2 zombies + 2 skeletons + 1 spider. Spawned around the player closest to the boss (not around
	// the boss itself - a Warden attacks any mob that makes vibrations next to it, it would just eat them).
	private static final int WAVE_MIN_DISTANCE = 6;
	private static final int WAVE_MAX_DISTANCE = 11;

	private static final Direction[] CARDINAL_DIRECTIONS =
			{ Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST };

	private static @Nullable UUID bossId;
	private static @Nullable ServerBossEvent bossBar;
	private static Phase phase = Phase.NONE;
	private static final Set<BlockPos> remainingPhaseBlocks = new HashSet<>();
	private static final List<Set<BlockPos>> phaseUnits = new ArrayList<>();
	private static int totalUnitsThisPhase;
	// HOE phase tracks separately from remainingPhaseBlocks/phaseUnits above: its "unit complete"
	// signal is a PLANT (a BlockItem#place of wheat seeds, caught by BlockItemMixin), not a BREAK -
	// these positions are actively protected from breaking for as long as they're in here (see
	// isHoeProtected), unlike the other two phases' blocks.
	private static final Set<BlockPos> hoePendingPositions = new HashSet<>();
	// Stable snapshot of all 5 HOE plot positions, taken at spawn time and never shrunk (unlike
	// hoePendingPositions above) - needed so clearHoePlots() still knows where every plot was even
	// after the last one gets removed from hoePendingPositions.
	private static final List<BlockPos> hoePlotPositions = new ArrayList<>();
	private static final Set<BlockPos> triggeredShriekers = new HashSet<>();

	private PocketDimensionBoss() {
	}

	// Exposed for PocketDimensionDecoration (roadmap step 12) - it needs the same center point the
	// fight itself is built around so its "stay clear of the arena" ring can start in the right
	// place, without duplicating this coordinate a second time.
	public static BlockPos arenaCenter() {
		return ARENA_CENTER;
	}

	// The boss is the Sculk Colossus (v1.2; before that a scaled-up Warden). Everything below works on any Mob.
	public static void spawn(final ServerLevel pocket) {
		BlockPos at = new BlockPos(ARENA_CENTER.getX(), PocketDimensionSetup.surfaceY(pocket, ARENA_CENTER.getX(), ARENA_CENTER.getZ()), ARENA_CENTER.getZ());
		SculkColossus colossus = ModEntities.SCULK_COLOSSUS.create(pocket, null, at, EntitySpawnReason.TRIGGERED, false, false);
		if (colossus != null) {
			pocket.addFreshEntity(colossus);
			setUpBoss(pocket, colossus);
		}

		placeShriekers(pocket);
	}

	private static void setUpBoss(final ServerLevel pocket, final Mob warden) {
		warden.setHealth(warden.getMaxHealth());
		// v1.5.7 Lonzi: no name over its head - the boss bar at the top says who it is
		// Same flag a name tag sets on any vanilla mob - never removed by distance/inactivity
		// despawn. Note Warden already hardcodes removeWhenFarAway() to false (verified against
		// decompiled source, so vanilla Wardens never used that path to begin with), but this is
		// still the correct, idiomatic "this specific mob must never disappear" flag to set, and
		// covers it explicitly rather than relying on that vanilla quirk.
		warden.setPersistenceRequired();

		bossId = warden.getUUID();
		phase = Phase.NONE;
		remainingPhaseBlocks.clear();
		phaseUnits.clear();
		totalUnitsThisPhase = 0;
		hoePendingPositions.clear();
		hoePlotPositions.clear();
		triggeredShriekers.clear();

		if (bossBar != null) {
			bossBar.removeAllPlayers();   // set up twice (spawn + its own load event): no stale bar left on screens
		}
		bossBar = new ServerBossEvent(UUID.randomUUID(), Component.translatable("entity.wardenheart.pocket_boss"), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
		bossBar.setProgress(1.0F);
		for (ServerPlayer player : pocket.players()) {
			bossBar.addPlayer(player);
		}
	}

	private static void placeShriekers(final ServerLevel pocket) {
		BlockState shrieker = Blocks.SCULK_SHRIEKER.defaultBlockState();
		BlockState sensor = Blocks.SCULK_SENSOR.defaultBlockState();
		for (BlockPos pos : SHRIEKER_POSITIONS) {
			placeSculkPatch(pocket, pos);
			pocket.setBlock(pos, shrieker, 3);
			// A real Sculk Sensor, close enough to relay to the shrieker (well inside both blocks'
			// own 8-block listening radius) - the user's own follow-up: standalone shriekers (what
			// this was before) structurally cannot hear ANY normal vibration on their own (verified
			// against decompiled source - their listenable-events tag is ONLY the internal sensor
			// relay event), a real Ancient City always pairs the two for exactly this reason. With
			// this, footsteps/breaking any block/etc. nearby now genuinely reach the shrieker, not
			// just the specific phase-block-break case SculkShriekerBlockEntityMixin/
			// onArenaShriekerTriggered used to be the only way in.
			pocket.setBlock(pos.offset(2, 0, 2), sensor, 3);
			placeSoulTorches(pocket, pos);
		}
	}

	private static void placeSculkPatch(final ServerLevel pocket, final BlockPos shriekerPos) {
		BlockState sculk = Blocks.SCULK.defaultBlockState();
		for (int dx = -SCULK_PATCH_RADIUS; dx <= SCULK_PATCH_RADIUS; dx++) {
			for (int dz = -SCULK_PATCH_RADIUS; dz <= SCULK_PATCH_RADIUS; dz++) {
				double dist = Math.sqrt((double) (dx * dx) + (double) (dz * dz));
				boolean core = dist <= SCULK_PATCH_RADIUS - 2;
				boolean raggedEdge = dist <= SCULK_PATCH_RADIUS && pocket.getRandom().nextFloat() < 0.65F;
				if (core || raggedEdge) {
					// One below the shrieker's own y - the floor layer itself, not the shrieker's feet.
					pocket.setBlock(shriekerPos.offset(dx, -1, dz), sculk, 3);
				}
			}
		}
	}

	// A few standing soul torches (blue flame) scattered over the patch, per the user's own follow-
	// up request. Only lands on a cell that's actually sculk (so it never floats over bare floor)
	// and is currently air (never overwrites the shrieker itself or another torch).
	private static void placeSoulTorches(final ServerLevel pocket, final BlockPos shriekerPos) {
		BlockState torch = Blocks.SOUL_TORCH.defaultBlockState();
		int placed = 0;
		int attempts = 0;
		while (placed < SOUL_TORCH_COUNT && attempts < SOUL_TORCH_PLACEMENT_ATTEMPTS) {
			attempts++;
			int dx = pocket.getRandom().nextInt(SCULK_PATCH_RADIUS * 2 + 1) - SCULK_PATCH_RADIUS;
			int dz = pocket.getRandom().nextInt(SCULK_PATCH_RADIUS * 2 + 1) - SCULK_PATCH_RADIUS;
			if (dx == 0 && dz == 0) {
				continue;
			}

			BlockPos floorPos = shriekerPos.offset(dx, -1, dz);
			BlockPos torchPos = shriekerPos.offset(dx, 0, dz);
			if (pocket.getBlockState(floorPos).is(Blocks.SCULK) && pocket.getBlockState(torchPos).isAir()) {
				pocket.setBlock(torchPos, torch, 3);
				placed++;
			}
		}
	}

	public static @Nullable UUID getBossId() {
		return bossId;
	}

	public static @Nullable ServerBossEvent getBossBar() {
		return bossBar;
	}

	public static Phase getPhase() {
		return phase;
	}

	public static Set<BlockPos> getRemainingPhaseBlocks() {
		return remainingPhaseBlocks;
	}

	public static List<BlockPos> getShriekerPositions() {
		return SHRIEKER_POSITIONS;
	}

	public static int pickaxeThreshold() {
		return PICKAXE_THRESHOLD_PERCENT;
	}

	public static int axeThreshold() {
		return AXE_THRESHOLD_PERCENT;
	}

	public static int hoeThreshold() {
		return HOE_THRESHOLD_PERCENT;
	}

	// The one thing BossFightEvents actually needs to know to decide "is the boss still immune" -
	// PICKAXE/AXE clear by breaking (remainingPhaseBlocks), HOE clears by planting
	// (hoePendingPositions) instead, so this is the single place that knows which one to check.
	public static boolean isPhaseCleared() {
		return switch (phase) {
			case PICKAXE, AXE -> remainingPhaseBlocks.isEmpty();
			case HOE -> hoePendingPositions.isEmpty();
			default -> true;
		};
	}

	// Used by BossFightEvents' break-protection hook - a HOE-phase grass/farmland plot can't be
	// mined away instead of properly tilled+planted, for as long as it's still pending.
	public static boolean isHoeProtected(final BlockPos pos) {
		return phase == Phase.HOE && hoePendingPositions.contains(pos);
	}

	// Called periodically from BossFightEvents' tick handler - mirrors vanilla's own EndDragonFight
	// (which re-adds/removes players from its boss bar every tick rather than only once on spawn),
	// so a player who leaves/re-enters the pocket dimension mid-fight still sees the bar correctly.
	// addPlayer/removePlayer are both cheap no-ops for a player already in/out of the set.
	public static void syncBossBarPlayers(final ServerLevel pocket) {
		if (bossBar == null) {
			return;
		}

		Set<ServerPlayer> current = new HashSet<>(pocket.players());
		for (ServerPlayer player : current) {
			bossBar.addPlayer(player);
		}
		for (ServerPlayer player : new HashSet<>(bossBar.getPlayers())) {
			if (!current.contains(player)) {
				bossBar.removePlayer(player);
			}
		}
	}

	// 12-28 Lonzi (server restarts): the fight lives only in memory. A Colossus found in the Realm after a restart (or a world
	// reopened) with no fight running starts it again from the top - full health, first phase; nothing else would give it its
	// shield, phases and rewards back.
	public static void resume(final ServerLevel pocket, final Mob colossus) {
		if (bossId == null && colossus.isAlive()) {
			setUpBoss(pocket, colossus);
		}
	}

	// A new server (or another singleplayer world): nothing of the last one's fight may carry over.
	public static void resetForNewServer() {
		clearFight();
		phase = Phase.NONE;
	}

	public static void clearFight() {
		if (bossBar != null) {
			bossBar.removeAllPlayers();
		}

		bossId = null;
		bossBar = null;
		phase = Phase.DONE;
		remainingPhaseBlocks.clear();
		phaseUnits.clear();
		totalUnitsThisPhase = 0;
		hoePendingPositions.clear();
		hoePlotPositions.clear();
		triggeredShriekers.clear();
	}

	// Called by BossFightEvents once a phase's HP threshold is crossed. Picks a fresh set of phase
	// blocks matching the given phase, scattered around the boss (NOT wrapped around its body), and
	// announces the count to every player in the dimension.
	public static void startPhase(final ServerLevel pocket, final Phase newPhase, final Mob warden) {
		phase = newPhase;
		remainingPhaseBlocks.clear();
		phaseUnits.clear();
		totalUnitsThisPhase = 0;
		hoePendingPositions.clear();
		hoePlotPositions.clear();

		int count = switch (newPhase) {
			case PICKAXE -> spawnShieldBlocks(pocket, warden.blockPosition());
			case AXE -> spawnTrees(pocket, warden.blockPosition());
			case HOE -> spawnHoePlots(pocket, warden.blockPosition());
			default -> 0;
		};
		totalUnitsThisPhase = newPhase == Phase.HOE ? hoePendingPositions.size() : phaseUnits.size();

		if (count > 0) {
			String key = "block.wardenheart.pocket_boss.phase_started." + newPhase.name().toLowerCase(Locale.ROOT);
			announce(pocket, Component.translatable(key, count));
		}

		spawnWave(pocket, newPhase, warden);
		spawnPhaseShockwave(pocket, warden);
	}

	private static void spawnWave(final ServerLevel pocket, final Phase newPhase, final Mob warden) {
		List<EntityType<? extends Mob>> wave = switch (newPhase) {
			case PICKAXE -> List.of(EntityTypes.ZOMBIE, EntityTypes.ZOMBIE);
			case AXE -> List.of(EntityTypes.SKELETON, EntityTypes.SKELETON);
			case HOE -> List.of(EntityTypes.ZOMBIE, EntityTypes.ZOMBIE, EntityTypes.SKELETON, EntityTypes.SKELETON, EntityTypes.SPIDER);
			default -> List.of();
		};
		ServerPlayer target = nearestPlayer(pocket, warden);
		if (wave.isEmpty() || target == null) {
			return;
		}

		for (EntityType<? extends Mob> type : wave) {
			spawnWaveMob(pocket, type, target.blockPosition());
		}
		announce(pocket, Component.translatable("block.wardenheart.pocket_boss.wave"));
	}

	private static @Nullable ServerPlayer nearestPlayer(final ServerLevel pocket, final Mob warden) {
		ServerPlayer nearest = null;
		for (ServerPlayer player : pocket.players()) {
			if (player.isSpectator()) {
				continue;
			}
			if (nearest == null || player.distanceToSqr(warden) < nearest.distanceToSqr(warden)) {
				nearest = player;
			}
		}
		return nearest;
	}

	// Spawned directly (not SpawnUtil.trySpawnMob) - that one runs the normal spawn rules, which fail
	// next to the player's torches, and the wave must always come.
	private static void spawnWaveMob(final ServerLevel pocket, final EntityType<? extends Mob> type, final BlockPos around) {
		double angle = pocket.getRandom().nextDouble() * Math.PI * 2.0;
		int distance = WAVE_MIN_DISTANCE + pocket.getRandom().nextInt(WAVE_MAX_DISTANCE - WAVE_MIN_DISTANCE + 1);
		int x = around.getX() + (int) Math.round(Math.cos(angle) * distance);
		int z = around.getZ() + (int) Math.round(Math.sin(angle) * distance);
		BlockPos pos = new BlockPos(x, PocketDimensionSetup.surfaceY(pocket, x, z), z);

		Mob mob = type.create(pocket, null, pos, EntitySpawnReason.EVENT, false, false);
		if (mob != null) {
			pocket.addFreshEntityWithPassengers(mob);
			pocket.sendParticles(ParticleTypes.SCULK_SOUL, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 12, 0.4, 0.8, 0.4, 0.02);
		}
	}

	// Any height from ground level up to 6 blocks above it (not just flat on the floor) - the
	// user's own follow-up, "nech to je kúsok zaujímavejšie". Worth flagging: a block landing near
	// the top of that range can end up out of normal melee/pickaxe reach (~4.5 blocks) without
	// jumping or building up - that's an intentional bit of verticality/reach challenge per the
	// request, not an oversight, but it's the tradeoff of the wider range. Offsets ABOVE
	// the real ground at that x/z (heightmap, see randomNearbyGroundPos), not absolute Y.
	private static final int SHIELD_BLOCK_MIN_HEIGHT_OFFSET = 0;
	private static final int SHIELD_BLOCK_MAX_HEIGHT_OFFSET = 6;

	private static int spawnShieldBlocks(final ServerLevel pocket, final BlockPos around) {
		// Cobblestone, not deepslate - the user's own call, wanted something that actually stands
		// out against the dimension's all-reinforced_deepslate floor instead of blending in.
		BlockState cobblestone = Blocks.COBBLESTONE.defaultBlockState();
		for (int i = 0; i < SHIELD_BLOCK_COUNT; i++) {
			BlockPos pos = randomElevatedPos(pocket, around).immutable();
			pocket.setBlock(pos, cobblestone, 3);
			remainingPhaseBlocks.add(pos);
			phaseUnits.add(singleBlockUnit(pos));
		}

		return remainingPhaseBlocks.size();
	}

	private static BlockPos randomElevatedPos(final ServerLevel pocket, final BlockPos around) {
		int heightOffset = SHIELD_BLOCK_MIN_HEIGHT_OFFSET
				+ pocket.getRandom().nextInt(SHIELD_BLOCK_MAX_HEIGHT_OFFSET - SHIELD_BLOCK_MIN_HEIGHT_OFFSET + 1);
		return randomNearbyGroundPos(pocket, around).above(heightOffset);
	}

	private static int spawnTrees(final ServerLevel pocket, final BlockPos around) {
		BlockState log = Blocks.OAK_LOG.defaultBlockState();
		for (int i = 0; i < TREE_COUNT; i++) {
			BlockPos base = randomNearbyGroundPos(pocket, around);
			Set<BlockPos> trunk = new HashSet<>();
			for (int y = 0; y < TREE_HEIGHT; y++) {
				BlockPos trunkPos = base.above(y).immutable();
				pocket.setBlock(trunkPos, log, 3);
				remainingPhaseBlocks.add(trunkPos);
				trunk.add(trunkPos);
			}
			placeCanopy(pocket, base.above(TREE_HEIGHT - 1));
			phaseUnits.add(trunk);
		}

		return remainingPhaseBlocks.size();
	}

	// Purely decorative leaves around the top of the trunk - not added to remainingPhaseBlocks, so
	// the player never has to (and can't usefully) break them to progress. persistent=true so they
	// never decay away on their own regardless of distance-from-log rules. Sized up considerably
	// (four layers, up to a 5x5 footprint) per the user's own follow-up: "koruny na stromoch o
	// dosť väčšie".
	private static void placeCanopy(final ServerLevel pocket, final BlockPos topLog) {
		BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);

		placeLeafLayer(pocket, topLog.below(), 2, leaves);
		placeLeafLayer(pocket, topLog, 2, leaves);
		placeLeafLayer(pocket, topLog.above(), 1, leaves);

		BlockPos cap = topLog.above(2);
		pocket.setBlock(cap, leaves, 3);
		for (Direction direction : CARDINAL_DIRECTIONS) {
			pocket.setBlock(cap.relative(direction), leaves, 3);
		}
	}

	// A (radius*2+1) square with the far corners clipped off (a rough circle), skipping the trunk
	// column itself, and never overwriting anything that isn't already air (so it can't swallow a
	// neighboring tree's trunk or another phase's blocks if two happen to land close together).
	private static void placeLeafLayer(final ServerLevel pocket, final BlockPos center, final int radius, final BlockState leaves) {
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				if (dx == 0 && dz == 0) {
					continue;
				}
				if (radius > 1 && Math.abs(dx) == radius && Math.abs(dz) == radius) {
					continue;
				}

				BlockPos pos = center.offset(dx, 0, dz);
				if (pocket.getBlockState(pos).isAir()) {
					pocket.setBlock(pos, leaves, 3);
				}
			}
		}
	}

	// HOE phase: 5 indestructible grass blocks (protected via isHoeProtected/BossFightEvents' BEFORE
	// hook) the player has to till with a hoe into farmland (plain vanilla behavior, no code needed
	// for that step itself) and then plant with Wheat Seeds - completion is detected in
	// BlockItemMixin the moment wheat actually gets placed on one of these positions, not by
	// breaking anything. A chest with seeds spawns nearby since the arena has no natural source.
	//
	// Each plot ALSO gets its own torch (see placePlotTorch) - root-caused via decompiled source:
	// CropBlock#canSurvive requires getRawBrightness(pos, 0) >= 8, and this dimension is pitch dark
	// (ambient_light 0, no other light source anywhere near these plots) - without a torch, placing
	// the seed was never silently "not counting", the game was outright refusing the placement
	// entirely (getPlacementState() returns null -> BlockItem#place() returns FAIL before ever
	// reaching BlockItemMixin), exactly matching "nejde sadiť" reported literally.
	private static int spawnHoePlots(final ServerLevel pocket, final BlockPos around) {
		BlockState grass = Blocks.GRASS_BLOCK.defaultBlockState();
		for (int i = 0; i < CROP_COUNT; i++) {
			BlockPos pos = randomNearbyGroundPos(pocket, around).immutable();
			pocket.setBlock(pos, grass, 3);
			hoePendingPositions.add(pos);
			hoePlotPositions.add(pos);
			placePlotTorch(pocket, pos);
		}

		placeSeedChest(pocket, around);
		return hoePendingPositions.size();
	}

	private static void placePlotTorch(final ServerLevel pocket, final BlockPos plotPos) {
		BlockState torch = Blocks.TORCH.defaultBlockState();
		for (Direction direction : CARDINAL_DIRECTIONS) {
			BlockPos torchPos = plotPos.relative(direction);
			if (pocket.getBlockState(torchPos).isAir()) {
				pocket.setBlock(torchPos, torch, 3);
				return;
			}
		}
	}

	private static void placeSeedChest(final ServerLevel pocket, final BlockPos around) {
		BlockPos chestPos = new BlockPos(around.getX() + 2, PocketDimensionSetup.surfaceY(pocket, around.getX() + 2, around.getZ() + 2), around.getZ() + 2);
		pocket.setBlock(chestPos, Blocks.CHEST.defaultBlockState(), 3);
		if (pocket.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
			chest.setItem(0, new ItemStack(Items.WHEAT_SEEDS, SEED_CHEST_COUNT));
		}
	}

	private static Set<BlockPos> singleBlockUnit(final BlockPos pos) {
		Set<BlockPos> unit = new HashSet<>();
		unit.add(pos);
		return unit;
	}

	// Random spot on top of the real ground (heightmap) within PHASE_BLOCK_RADIUS of `around`, never
	// in the portal's safe zone. v1.1 fix (Lonzi: "pozor aby sa nespawnovali pod zemou"): the y used
	// to be the fixed flat-world floor height, which on real terrain buries blocks inside hills.
	private static BlockPos randomNearbyGroundPos(final ServerLevel pocket, final BlockPos around) {
		BlockPos candidate = around;
		for (int attempt = 0; attempt < PLACEMENT_ATTEMPTS; attempt++) {
			int x = around.getX() + pocket.getRandom().nextInt(PHASE_BLOCK_RADIUS * 2 + 1) - PHASE_BLOCK_RADIUS;
			int z = around.getZ() + pocket.getRandom().nextInt(PHASE_BLOCK_RADIUS * 2 + 1) - PHASE_BLOCK_RADIUS;
			candidate = new BlockPos(x, PocketDimensionSetup.surfaceY(pocket, x, z), z);
			if (!PocketDimensionSetup.isInSafeZone(candidate)) {
				return candidate;
			}
		}
		return candidate;
	}

	private static void announce(final ServerLevel pocket, final Component message) {
		for (ServerPlayer player : pocket.players()) {
			player.sendSystemMessage(message);
		}
	}

	// A small sculk pop on every block still to be broken, so they can be found in the dark.
	public static void markPhaseBlocks(final ServerLevel pocket) {
		for (BlockPos pos : remainingPhaseBlocks) {
			pocket.sendParticles(ParticleTypes.SCULK_CHARGE_POP, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1, 0.45, 0.45, 0.45, 0.0);
		}
	}

	// Rings of sculk rolling out from the boss when a phase begins.
	private static void spawnPhaseShockwave(final ServerLevel pocket, final Mob warden) {
		for (int ring = 1; ring <= SHOCKWAVE_RINGS; ring++) {
			double radius = ring * SHOCKWAVE_RING_STEP;
			int points = (int) (radius * SHOCKWAVE_POINTS_PER_BLOCK);
			for (int i = 0; i < points; i++) {
				double angle = Math.PI * 2.0 * i / points;
				pocket.sendParticles(ParticleTypes.SCULK_CHARGE_POP, warden.getX() + Math.cos(angle) * radius, warden.getY() + 0.2,
						warden.getZ() + Math.sin(angle) * radius, 1, 0.0, 0.05, 0.0, 0.0);
			}
		}
		pocket.playSound(null, warden.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.HOSTILE, 3.0F, 0.6F);
	}

	private static void spawnDeathBurst(final ServerLevel pocket, final Mob warden) {
		double y = warden.getY() + warden.getBbHeight() / 2.0;
		pocket.sendParticles(ParticleTypes.SONIC_BOOM, warden.getX(), y, warden.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
		pocket.sendParticles(ParticleTypes.SCULK_SOUL, warden.getX(), y, warden.getZ(), 60, 1.2, 1.8, 1.2, 0.08);
	}

	public static void spawnShieldParticles(final ServerLevel pocket, final Mob warden) {
		pocket.sendParticles(
				ParticleTypes.SCULK_SOUL,
				warden.getX(),
				warden.getY() + warden.getBbHeight() / 2.0,
				warden.getZ(),
				3,
				warden.getBbWidth() / 2.0,
				warden.getBbHeight() / 2.0,
				warden.getBbWidth() / 2.0,
				0.0);
	}

	// Called by BossFightEvents for every block break that was one of remainingPhaseBlocks. Removes
	// it from tracking, checks the nearby-shrieker trigger, and - if that break just emptied its
	// WHOLE unit (a single block for PICKAXE/HOE, or every log of one tree for AXE) - pays out the
	// bonus damage/sound/progress-message for that unit.
	public static void onPhaseBlockBroken(final ServerLevel pocket, final BlockPos pos, final ServerPlayer player) {
		if (!remainingPhaseBlocks.remove(pos)) {
			return;
		}

		nudgeNearbyShrieker(pocket, pos, player);

		Set<BlockPos> unit = null;
		for (Set<BlockPos> candidate : phaseUnits) {
			if (candidate.contains(pos)) {
				unit = candidate;
				break;
			}
		}
		if (unit == null) {
			return;
		}

		unit.remove(pos);
		if (!unit.isEmpty()) {
			return;
		}

		phaseUnits.remove(unit);
		if (pocket.getEntity(bossId) instanceof Mob warden) {
			applyBonusDamage(pocket, warden, damageForCurrentPhase());
		}

		String key = "block.wardenheart.pocket_boss.progress." + phase.name().toLowerCase(Locale.ROOT);
		announce(pocket, Component.translatable(key, phaseUnits.size(), totalUnitsThisPhase));
	}

	// Called from BlockItemMixin the moment wheat is successfully placed anywhere in the pocket
	// dimension - a no-op unless it landed on one of the still-pending HOE plots. Mirrors
	// onPhaseBlockBroken's bonus-damage/progress-message payout, just triggered by a PLANT instead
	// of a BREAK (see hoePendingPositions' own comment for why HOE needs its own tracking).
	public static void onCropPlanted(final ServerLevel pocket, final BlockPos pos, final ServerPlayer player) {
		if (phase != Phase.HOE || !hoePendingPositions.remove(pos)) {
			return;
		}

		nudgeNearbyShrieker(pocket, pos, player);

		if (pocket.getEntity(bossId) instanceof Mob warden) {
			applyBonusDamage(pocket, warden, CROP_DAMAGE);
		}

		announce(pocket, Component.translatable("block.wardenheart.pocket_boss.progress.hoe", hoePendingPositions.size(), totalUnitsThisPhase));

		// All 5 planted - the user's own follow-up: clear the farmland/wheat away once the phase is
		// actually done, rather than leaving them sitting there for the rest of the fight.
		if (hoePendingPositions.isEmpty()) {
			clearHoePlots(pocket);
		}
	}

	private static void clearHoePlots(final ServerLevel pocket) {
		BlockState air = Blocks.AIR.defaultBlockState();
		for (BlockPos plotPos : hoePlotPositions) {
			pocket.setBlock(plotPos, air, 3);
			pocket.setBlock(plotPos.above(), air, 3);
		}
	}

	private static float damageForCurrentPhase() {
		return switch (phase) {
			case PICKAXE -> SHIELD_BLOCK_DAMAGE;
			case AXE -> TREE_DAMAGE;
			case HOE -> CROP_DAMAGE;
			default -> 0.0F;
		};
	}

	// Applies damage directly via setHealth rather than warden.hurtServer(...) - hurtServer goes
	// through the normal ALLOW_DAMAGE pipeline, which BossFightEvents uses to make the boss immune
	// for exactly as long as phase blocks remain - i.e. exactly whenever this method needs to land
	// a hit. Bypassing that pipeline also means AFTER_DAMAGE never fires for this damage, so it
	// can't itself trigger a phase transition or double-count towards one - only real combat damage
	// (dealt once the boss is vulnerable again) does that.
	private static void applyBonusDamage(final ServerLevel pocket, final Mob warden, final float amount) {
		float newHealth = Math.max(0.0F, warden.getHealth() - amount);
		warden.setHealth(newHealth);
		pocket.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_HURT, SoundSource.HOSTILE, 1.0F, 1.0F);

		if (bossBar != null) {
			bossBar.setProgress(warden.getMaxHealth() > 0.0F ? newHealth / warden.getMaxHealth() : 0.0F);
		}

		if (newHealth <= 0.0F) {
			// setHealth(0) alone eventually kills the entity through vanilla's own tick/death
			// handling - this just makes sure the rewards land and our own fight-tracking state
			// doesn't stay stale pointing at a dead boss (which would permanently block the altar
			// respawn).
			onBossDefeated(pocket, warden);
		}
	}

	// Called on every path that ends the fight with the boss actually dead (either a real combat
	// hit dropping it to 0 via BossFightEvents.afterDamage, or - rarer - bonus damage itself
	// finishing it off above). Drops the rewards once, then resets all fight-tracking state.
	public static void onBossDefeated(final ServerLevel pocket, final Mob warden) {
		dropRewards(pocket, warden);
		spawnDeathBurst(pocket, warden);
		clearFight();
	}

	private static void dropRewards(final ServerLevel pocket, final Mob warden) {
		Vec3 pos = warden.position();
		dropStack(pocket, pos, new ItemStack(ModItems.WARDEN_HEART, WARDEN_HEART_DROP_COUNT));
		dropStack(pocket, pos, new ItemStack(Items.ECHO_SHARD, ECHO_SHARD_DROP_COUNT));
		dropStack(pocket, pos, new ItemStack(Items.SCULK, SCULK_DROP_COUNT));
		dropStack(pocket, pos, new ItemStack(Items.SCULK_CATALYST, SCULK_CATALYST_DROP_COUNT));
		dropStack(pocket, pos, new ItemStack(ModItems.WARDEN_SKULL));
		// User's own follow-up: the Template is otherwise only found in Ancient City chests at a
		// low rate (2.4%) - a guaranteed 1-4 here gives a second, reliable source without making
		// the chest find pointless (still the only way to get your very first one before this boss
		// is even reachable).
		int templateCount = 1 + pocket.getRandom().nextInt(TEMPLATE_DROP_MAX_COUNT);
		dropStack(pocket, pos, new ItemStack(ModItems.WARDEN_UPGRADE_SMITHING_TEMPLATE, templateCount));
		ExperienceOrb.award(pocket, pos, XP_REWARD);

		for (ServerPlayer player : pocket.players()) {
			player.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, HERO_OF_THE_VILLAGE_DURATION_TICKS, 0, false, true));
		}

		VictoryFireworks.start(pocket, PocketDimensionSetup.portalCenter());
	}

	private static void dropStack(final ServerLevel pocket, final Vec3 pos, final ItemStack stack) {
		pocket.addFreshEntity(new ItemEntity(pocket, pos.x, pos.y, pos.z, stack));
	}

	// Directly nudges any untriggered arena shrieker within SHRIEKER_TRIGGER_RADIUS of a broken/
	// planted phase block into shrieking - a deliberate belt-and-suspenders backup alongside the
	// real Sculk Sensor now placed next to each shrieker (see placeShriekers): that sensor makes a
	// phase-block break/plant relay naturally like any other nearby vibration would, this call just
	// guarantees it even if that natural relay ever fails to reach for some reason. Either path ends
	// up calling tryShriek() the same way, so SculkShriekerBlockEntityMixin (which is what actually
	// does the escalation - see onArenaShriekerTriggered below) can't tell the difference and won't
	// double-fire (triggeredShriekers guards that).
	//
	// Skipped entirely for a full-set player: the real vibration path already respects
	// dampensVibrations() (verified against decompiled VibrationSystem source - the sensor itself
	// checks it before ever relaying anything), so this direct call bypassing it would otherwise be
	// the one way a fully-suited player could still set a shrieker off in the arena. User's own
	// explicit follow-up: full Warden armor should mean undetected here too, not just outside the
	// fight.
	private static void nudgeNearbyShrieker(final ServerLevel pocket, final BlockPos triggerPos, final ServerPlayer player) {
		if (WardenArmorEffects.hasFullSet(player)) {
			return;
		}

		for (BlockPos shriekerPos : SHRIEKER_POSITIONS) {
			if (!triggeredShriekers.contains(shriekerPos)
					&& shriekerPos.distSqr(triggerPos) <= (double) SHRIEKER_TRIGGER_RADIUS * SHRIEKER_TRIGGER_RADIUS
					&& pocket.getBlockEntity(shriekerPos) instanceof SculkShriekerBlockEntity shrieker) {
				shrieker.tryShriek(pocket, player);
			}
		}
	}

	// Called by SculkShriekerBlockEntityMixin the moment ANY tryShriek() call actually goes through
	// (state check passed, wasn't already shrieking) at one of our 4 arena shrieker positions -
	// whether from a real nearby vibration relayed by the paired Sculk Sensor (footsteps, breaking/
	// placing ANY block within its listening range - "classic" reactivity to anything nearby, per
	// the user's own follow-up, not just the specific phase-block-break/plant case) or from
	// nudgeNearbyShrieker's direct backup call above. Either way this is the one place the actual
	// escalation happens: the shriek sound/animation already played inside tryShriek() itself before
	// this fires, so this only adds Darkness (mirroring AncientPortalShriekerTrigger's own use of
	// these same two calls) and a force-spawned backup Warden (see BACKUP_WARDEN_RANGE_XZ/Y's own
	// comment for why a direct force-spawn, not the natural ladder).
	public static void onArenaShriekerTriggered(final ServerLevel pocket, final BlockPos shriekerPos, final ServerPlayer player) {
		if (!SHRIEKER_POSITIONS.contains(shriekerPos) || triggeredShriekers.contains(shriekerPos)) {
			return;
		}
		triggeredShriekers.add(shriekerPos);

		Warden.applyDarknessAround(pocket, Vec3.atCenterOf(shriekerPos), null, SHRIEKER_DARKNESS_RADIUS);

		SpawnUtil.trySpawnMob(
				EntityTypes.WARDEN,
				EntitySpawnReason.TRIGGERED,
				pocket,
				shriekerPos,
				BACKUP_WARDEN_SPAWN_ATTEMPTS,
				BACKUP_WARDEN_RANGE_XZ,
				BACKUP_WARDEN_RANGE_Y,
				SpawnUtil.Strategy.ON_TOP_OF_COLLIDER,
				false);
		announce(pocket, Component.translatable("block.wardenheart.pocket_boss.shrieker_triggered"));
	}
}
