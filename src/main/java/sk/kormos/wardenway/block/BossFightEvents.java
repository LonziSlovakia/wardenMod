package sk.kormos.wardenway.block;

import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import sk.kormos.wardenway.block.PocketDimensionBoss.Phase;

/**
 * Wires the pocket dimension boss's mechanics into Fabric's own events - all the actual fight
 * state (phase, tracked blocks, boss bar) lives in PocketDimensionBoss, this class only reacts to
 * damage/block-break/tick and calls into it (same split ToolModes uses for its payload+state vs.
 * event registration).
 *
 * Damage immunity while shielded: ALLOW_DAMAGE simply refuses ALL damage to the boss whenever its
 * current phase still has tracked blocks remaining - not just pickaxe/axe/hoe damage, any damage
 * source, matching what the user asked for ("kým su bloky tam tak nedostáva boss damage").
 *
 * Phase progression is driven entirely off AFTER_DAMAGE, which (thanks to the immunity above) can
 * only ever fire while the boss is actually vulnerable - so it's safe to just check "did health
 * cross the next threshold" every time without worrying about it firing mid-shield.
 *
 * Death itself is NOT detected via AFTER_DAMAGE, even though an earlier version of this class tried
 * exactly that (checking entity.isDeadOrDying() inside the AFTER_DAMAGE handler) - Fabric API's own
 * javadoc on AfterDamage says outright "Called after a living entity took damage, UNLESS THEY WERE
 * KILLED", and a real in-game miss (no boss drops on an actual kill) confirmed that's not just a
 * theoretical caveat. AFTER_DEATH is the correct, documented "fires for any death cause, cannot be
 * canceled at this point" event instead - used below for exactly that, and only that.
 *
 * "Cleared" is phase-dependent (PocketDimensionBoss.isPhaseCleared()): PICKAXE/AXE clear by
 * breaking tracked blocks, HOE clears by PLANTING wheat on tracked plots instead (see
 * BlockItemMixin -> PocketDimensionBoss.onCropPlanted) - those plots are additionally protected
 * from being broken outright via the new BEFORE hook below.
 */
public class BossFightEvents {
	private static final int SHIELD_PARTICLE_INTERVAL_TICKS = 10;
	private static int particleTick;

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DAMAGE.register(BossFightEvents::allowDamage);
		ServerLivingEntityEvents.AFTER_DAMAGE.register(BossFightEvents::afterDamage);
		ServerLivingEntityEvents.AFTER_DEATH.register(BossFightEvents::afterDeath);
		PlayerBlockBreakEvents.BEFORE.register(BossFightEvents::onBeforeBlockBroken);
		PlayerBlockBreakEvents.AFTER.register(BossFightEvents::onBlockBroken);
		ServerTickEvents.END_SERVER_TICK.register(BossFightEvents::tick);
		// 12-28: after a server restart the Colossus is loaded back with its chunk - give it its fight again
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof sk.kormos.wardenway.entity.SculkColossus colossus && level.dimension() == ModDimensions.POCKET) {
				PocketDimensionBoss.resume(level, colossus);
			}
		});
	}

	private static boolean isBoss(final LivingEntity entity) {
		UUID bossId = PocketDimensionBoss.getBossId();
		return bossId != null && entity.getUUID().equals(bossId);
	}

	private static boolean allowDamage(final LivingEntity entity, final DamageSource source, final float amount) {
		if (!isBoss(entity)) {
			return true;
		}

		boolean shielded = PocketDimensionBoss.getPhase() != Phase.NONE && !PocketDimensionBoss.isPhaseCleared();
		return !shielded;
	}

	private static void afterDamage(
			final LivingEntity entity, final DamageSource source, final float amount, final float actualAmount, final boolean blocked) {
		if (blocked || !isBoss(entity) || !(entity instanceof Mob warden) || !(entity.level() instanceof ServerLevel pocket)) {
			return;
		}

		ServerBossEvent bossBar = PocketDimensionBoss.getBossBar();
		if (bossBar != null) {
			bossBar.setProgress(Math.max(0.0F, entity.getHealth() / entity.getMaxHealth()));
		}

		float percent = entity.getHealth() / entity.getMaxHealth() * 100.0F;
		Phase phase = PocketDimensionBoss.getPhase();
		if (phase == Phase.NONE && percent <= PocketDimensionBoss.pickaxeThreshold()) {
			PocketDimensionBoss.startPhase(pocket, Phase.PICKAXE, warden);
		} else if (phase == Phase.PICKAXE
				&& PocketDimensionBoss.isPhaseCleared()
				&& percent <= PocketDimensionBoss.axeThreshold()) {
			PocketDimensionBoss.startPhase(pocket, Phase.AXE, warden);
		} else if (phase == Phase.AXE
				&& PocketDimensionBoss.isPhaseCleared()
				&& percent <= PocketDimensionBoss.hoeThreshold()) {
			PocketDimensionBoss.startPhase(pocket, Phase.HOE, warden);
		}
	}

	// The one and only place the boss's death is actually detected (see class comment for why this
	// has to be AFTER_DEATH, not AFTER_DAMAGE). Fires for every death cause uniformly - a normal
	// killing blow, /kill, void, fire, whatever - so drops/rewards land no matter how the boss
	// actually died. isBoss() naturally guards against double-firing even if applyBonusDamage's own
	// direct onBossDefeated call (the rare "bonus damage itself was the killing blow" case) already
	// ran first: that call clears bossId via clearFight(), so isBoss() here would then see bossId
	// == null and correctly no-op.
	private static void afterDeath(final LivingEntity entity, final DamageSource damageSource) {
		if (isBoss(entity) && entity instanceof Mob warden && entity.level() instanceof ServerLevel pocket) {
			PocketDimensionBoss.onBossDefeated(pocket, warden);
		}
	}

	// Cancels breaking a HOE-phase grass/farmland plot before it's been planted - the user wants
	// those "indestructible" (must be properly tilled+planted, not just mined away).
	private static boolean onBeforeBlockBroken(final Level level, final Player player, final BlockPos pos, final BlockState state, final BlockEntity blockEntity) {
		return !PocketDimensionBoss.isHoeProtected(pos);
	}

	private static void onBlockBroken(final Level level, final Player player, final BlockPos pos, final BlockState state, final BlockEntity blockEntity) {
		if (!(level instanceof ServerLevel pocket) || !(player instanceof ServerPlayer serverPlayer)) {
			return;
		}

		PocketDimensionBoss.onPhaseBlockBroken(pocket, pos, serverPlayer);
	}

	private static void tick(final MinecraftServer server) {
		if (PocketDimensionBoss.getBossId() == null) {
			return;
		}

		ServerLevel pocket = server.getLevel(ModDimensions.POCKET);
		if (pocket == null) {
			return;
		}

		PocketDimensionBoss.syncBossBarPlayers(pocket);

		particleTick++;
		if (particleTick < SHIELD_PARTICLE_INTERVAL_TICKS) {
			return;
		}
		particleTick = 0;

		if (PocketDimensionBoss.isPhaseCleared()) {
			return;
		}

		PocketDimensionBoss.markPhaseBlocks(pocket);
		if (pocket.getEntity(PocketDimensionBoss.getBossId()) instanceof Mob warden) {
			PocketDimensionBoss.spawnShieldParticles(pocket, warden);
		}
	}
}
