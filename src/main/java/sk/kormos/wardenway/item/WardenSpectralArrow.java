package sk.kormos.wardenway.item;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.SpectralArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Warden Bow's own arrow (roadmap step 7 follow-up, normal/"single" mode only - sonic mode
 * doesn't fire an arrow at all, its damage is untouched by this). A plain SpectralArrow in every
 * way except damage: a flat bonus, plus an extra bonus that scales with how far the arrow actually
 * traveled before hitting, rewarding a real long-range shot over point-blank spam. User's own
 * numbers: +2.0 flat, plus +0.5 hearts (1.0 damage) per 20 blocks traveled, capped at 100 blocks
 * (+2.5 hearts / 5.0 damage there) - so up to +7.0 total damage at max range.
 *
 * Applied by bumping AbstractArrow's own baseDamage field right before delegating to its
 * onHitEntity() - that's the one number vanilla's own damage calculation there actually reads
 * (verified against decompiled source: arrowDamage = this.baseDamage, then multiplied by the
 * arrow's current speed, enchantments applied after), so this needed no reimplementation of crits,
 * enchantments, knockback, or piercing - all of that still runs exactly as vanilla does, just
 * against a higher starting number. There's no getter for the current baseDamage to add onto (only
 * setBaseDamage exists on AbstractArrow) - not a problem here since this class owns the one and
 * only write to it for this arrow, so setting it to vanilla's own default (2.0, the same value
 * AbstractArrow itself initializes to) plus these bonuses is exactly equivalent to "adding" them.
 */
public class WardenSpectralArrow extends SpectralArrow {
	private static final double DEFAULT_BASE_DAMAGE = 2.0;
	private static final double FLAT_BONUS_DAMAGE = 2.0;
	private static final double BONUS_PER_STEP = 1.0; // 0.5 heart
	private static final double DISTANCE_STEP = 20.0;
	private static final double MAX_BONUS_DISTANCE = 100.0;
	private static final double MAX_DISTANCE_BONUS = MAX_BONUS_DISTANCE / DISTANCE_STEP * BONUS_PER_STEP; // 5.0

	private final Vec3 firedFrom;

	public WardenSpectralArrow(final Level level, final LivingEntity owner, final ItemStack pickupItemStack, final @Nullable ItemStack firedFromWeapon) {
		super(level, owner, pickupItemStack, firedFromWeapon);
		this.firedFrom = this.position();
	}

	@Override
	protected void onHitEntity(final EntityHitResult hitResult) {
		double traveled = this.position().distanceTo(this.firedFrom);
		double distanceBonus = Math.min(traveled / DISTANCE_STEP * BONUS_PER_STEP, MAX_DISTANCE_BONUS);
		this.setBaseDamage(DEFAULT_BASE_DAMAGE + FLAT_BONUS_DAMAGE + distanceBonus);
		super.onHitEntity(hitResult);
	}
}
