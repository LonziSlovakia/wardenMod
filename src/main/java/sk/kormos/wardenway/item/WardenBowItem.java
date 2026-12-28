package sk.kormos.wardenway.item;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Warden bow (roadmap step 7). Two behaviors on top of vanilla BowItem, both keyed off the shared
 * ToolModes toggle system (index 0 "single" / index 1 "sonic" - see ToolModes.MODES):
 *
 *   - EVERY shot, in either mode, always fires as a SpectralArrow (glowing-on-hit), regardless of
 *     what arrow item is actually loaded as ammo - createProjectile() is overridden to always
 *     construct one directly instead of asking the ammo ItemStack's own Item what to create. This
 *     deliberately overrides tipped-arrow potion effects too, not just plain arrows - "any arrow"
 *     was explicit. In normal mode specifically it's actually WardenSpectralArrow, not plain
 *     SpectralArrow - see that class for the bow's own damage bonus (flat + distance-scaled),
 *     which sonic mode's own separate, fixed SONIC_DAMAGE below has nothing to do with.
 *   - In "sonic" mode, a FULL draw release fires a sonic boom wave instead of an arrow: no ammo
 *     consumed, hits every LivingEntity near the aim line (not just one target, unlike the actual
 *     Warden's own single-target version - see fireSonicBoom()'s comment), reuses vanilla's own
 *     sonic_boom damage type (bypasses armor - same as the mob) and its particle/sound assets.
 *     Releasing early (not fully drawn) in sonic mode fires nothing - no arrow, no wave, no cost.
 *     A short cooldown after firing (SONIC_COOLDOWN_TICKS) blocks the whole bow item from being
 *     drawn again for a bit, so it can't be spammed - normal-mode arrow shots are completely
 *     unaffected by any of this and keep vanilla's draw timing.
 *
 * Unbreakable + Infinity-allowed + Unbreaking/Mending banned were already set up before this file
 * existed (ModItems.WARDEN_BOW's Item.Properties, WardenEnchantExclusions.BANNED_PER_ITEM) -
 * nothing to add there.
 *
 * All overridden methods/fields (getPowerForTime, MAX_DRAW_DURATION's 20-tick full draw, use(),
 * onUseTick(), releaseUsing(), createProjectile()) verified against decompiled BowItem.java,
 * ProjectileWeaponItem.java and Item.java - not guessed. The AOE sweep itself is adapted from the
 * real Warden's own attack (net.minecraft.world.entity.ai.behavior.warden.SonicBoom), reusing its
 * exact damage source/particle/sound calls.
 */
public class WardenBowItem extends BowItem {
	private static final int SONIC_MODE_INDEX = 1;

	// 3s cooldown after a sonic shot (up from an initial 34-tick/~1.7s guess) - normal-mode arrows
	// never touch this cooldown.
	private static final int SONIC_COOLDOWN_TICKS = 60;

	// "Weaker but noticeable" per-target damage than the real Warden's single-target 10.0F, since
	// this can hit an entire wave of mobs at once instead of just one - these five numbers (damage,
	// range, hit radius, knockback) are this session's own tuning call, not specified, easy to
	// retune in one place.
	private static final float SONIC_DAMAGE = 6.0F;
	private static final double SONIC_RANGE = 14.0;
	private static final double SONIC_HIT_RADIUS = 4.0;
	private static final double SONIC_KNOCKBACK_HORIZONTAL = 0.75;
	private static final double SONIC_KNOCKBACK_VERTICAL = 0.2;

	public WardenBowItem(final Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack itemStack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(itemStack)) {
			return InteractionResult.FAIL;
		}

		// Sonic mode needs no ammo at all - skip vanilla's "must have an arrow" check for it.
		// Normal mode keeps that check exactly as BowItem#use() has it.
		boolean sonicMode = isSonicMode(itemStack);
		boolean foundProjectile = !player.getProjectile(itemStack).isEmpty();
		if (!sonicMode && !player.hasInfiniteMaterials() && !foundProjectile) {
			return InteractionResult.FAIL;
		}

		player.startUsingItem(hand);
		return InteractionResult.CONSUME;
	}

	@Override
	public void onUseTick(final Level level, final LivingEntity livingEntity, final ItemStack itemStack, final int ticksRemaining) {
		super.onUseTick(level, livingEntity, itemStack, ticksRemaining);
		if (!(livingEntity instanceof ServerPlayer serverPlayer) || !isSonicMode(itemStack)) {
			return;
		}

		int timeHeld = this.getUseDuration(itemStack, livingEntity) - ticksRemaining;
		if (getPowerForTime(timeHeld) >= 1.0F) {
			serverPlayer.sendOverlayMessage(Component.translatable("wardenheart.warden_bow.sonic_ready"));
		}
	}

	@Override
	public boolean releaseUsing(final ItemStack itemStack, final Level level, final LivingEntity entity, final int remainingTime) {
		if (entity instanceof ServerPlayer serverPlayer) {
			// Clear the "Sonic Ready" toast the instant the player lets go, whether that fired a
			// shot or not, instead of leaving it to fade out on its own timer (same trick as
			// ToolModes' own toast-clear-on-switch).
			serverPlayer.sendOverlayMessage(Component.empty());
		}

		if (!isSonicMode(itemStack)) {
			return super.releaseUsing(itemStack, level, entity, remainingTime);
		}

		if (!(entity instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
			return false;
		}

		int timeHeld = this.getUseDuration(itemStack, entity) - remainingTime;
		if (getPowerForTime(timeHeld) < 1.0F) {
			return false;
		}

		fireSonicBoom(serverLevel, serverPlayer);
		serverPlayer.getCooldowns().addCooldown(itemStack, SONIC_COOLDOWN_TICKS);
		serverPlayer.awardStat(Stats.ITEM_USED.get(this));
		return true;
	}

	@Override
	protected Projectile createProjectile(final Level level, final LivingEntity shooter, final ItemStack weapon, final ItemStack projectile, final boolean isCrit) {
		WardenSpectralArrow arrow = new WardenSpectralArrow(level, shooter, projectile.copyWithCount(1), weapon);
		if (isCrit) {
			arrow.setCritArrow(true);
		}

		return arrow;
	}

	private static boolean isSonicMode(ItemStack itemStack) {
		return itemStack.getOrDefault(ModDataComponents.TOOL_MODE, 0) == SONIC_MODE_INDEX;
	}

	// Unlike the real Warden's SonicBoom behavior (single attack-target only), this sweeps every
	// LivingEntity near the aim line - "waves of mobs" was the explicit use case. Particle line and
	// damage/knockback math are otherwise a direct adaptation of that same vanilla behavior.
	private static void fireSonicBoom(ServerLevel level, ServerPlayer player) {
		Vec3 source = player.getEyePosition();
		Vec3 direction = player.getLookAngle().normalize();
		Vec3 end = source.add(direction.scale(SONIC_RANGE));

		int steps = (int) SONIC_RANGE + 2;
		for (int i = 1; i < steps; i++) {
			Vec3 particlePos = source.add(direction.scale(i));
			level.sendParticles(ParticleTypes.SONIC_BOOM, particlePos.x, particlePos.y, particlePos.z, 1, 0.0, 0.0, 0.0, 0.0);
		}

		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 3.0F, 1.0F);

		AABB searchBox = new AABB(source, end).inflate(SONIC_HIT_RADIUS);
		for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, searchBox, e -> e != player && e.isAlive() && isSonicTarget(e, player))) {
			if (distanceFromSegment(target.position(), source, direction, SONIC_RANGE) > SONIC_HIT_RADIUS) {
				continue;
			}

			if (target.hurtServer(level, level.damageSources().sonicBoom(player), SONIC_DAMAGE)) {
				double resistance = 1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
				target.push(
						direction.x() * SONIC_KNOCKBACK_HORIZONTAL * resistance,
						SONIC_KNOCKBACK_VERTICAL * resistance,
						direction.z() * SONIC_KNOCKBACK_HORIZONTAL * resistance);
			}
		}
	}

	// Closest distance from point to the [source, source + direction*length] segment - used so the
	// AOE only catches entities actually near the beam, not just anywhere inside its bounding box.
	// 12-28 Lonzi (team play): monsters, and anything that is after the shooter; players too - vanilla's PvP and team rules
	// (friendly fire) decide for them in hurtServer. Pets, horses, villagers and other players' Masons are left alone.
	public static boolean isSonicTarget(final LivingEntity target, final Player shooter) {
		return target instanceof net.minecraft.world.entity.monster.Enemy || target instanceof Player
				|| target instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() == shooter;
	}

	private static double distanceFromSegment(Vec3 point, Vec3 source, Vec3 direction, double length) {
		double t = Math.clamp(point.subtract(source).dot(direction), 0.0, length);
		Vec3 closest = source.add(direction.scale(t));
		return point.distanceTo(closest);
	}
}
