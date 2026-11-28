package sk.kormos.wardenway.entity;

import sk.kormos.wardenway.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Frost Hound (v1.5): a tamed wolf that had a Frozen Echo Shard dropped next to it (SculkHound.convertNearbyWolves).
 * Still a wolf in every way - sits, wears wolf armor, has its collar - plus:
 *   - a little tougher and faster than a wolf, goes for hostile mobs on its own (never creepers),
 *   - its bite slows the target (Slowness II for 3 s) and frosts it over like powder snow does - only the look, no freeze damage,
 *   - Snowballs heal it. Unlike the first idea its path doesn't freeze (Lonzi).
 */
public class FrostHound extends Wolf {
	private static final double ATTACK_DAMAGE = 5.0; // a tamed wolf has 4, a Sculk Hound 6
	private static final double MAX_HEALTH = 45.0;  // a tamed wolf has 40, a Sculk Hound 50
	private static final double MOVEMENT_SPEED = 0.35; // a wolf has 0.3, a Sculk Hound 0.4
	private static final int SLOW_TICKS = 60;
	private static final int FROST_TICKS = 120; // below the 140 at which powder snow starts to hurt
	private static final float SNOWBALL_HEAL = 4.0F;

	public FrostHound(final EntityType<? extends FrostHound> type, final Level level) {
		super(type, level);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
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
			this.setHealth((float) MAX_HEALTH);
		}
	}

	@Override
	public boolean canMate(final Animal partner) {
		return false; // a pup would be a plain wolf
	}

	@Override
	public boolean canFreeze() {
		return false; // made of frost itself
	}

	@Override
	public boolean doHurtTarget(final ServerLevel level, final Entity target) {
		boolean hit = super.doHurtTarget(level, target);
		if (hit && target instanceof LivingEntity living) {
			living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SLOW_TICKS, 1), this);
			if (living.canFreeze()) {
				living.setTicksFrozen(Math.max(living.getTicksFrozen(), FROST_TICKS));
			}
			level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY() + target.getBbHeight() / 2.0, target.getZ(), 10, 0.3, 0.3, 0.3, 0.02);
			level.playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.vanilla("block.powder_snow.step"), SoundSource.NEUTRAL, 1.0F, 0.8F);
		}
		return hit;
	}

	@Override
	public InteractionResult mobInteract(final Player player, final InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		if (!held.is(Items.SNOWBALL) || !this.isTame() || this.getHealth() >= this.getMaxHealth()) {
			return super.mobInteract(player, hand);
		}
		if (this.level() instanceof ServerLevel level) {
			this.heal(SNOWBALL_HEAL);
			held.consume(1, player);
			level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.6, getZ(), 8, 0.3, 0.3, 0.3, 0.02);
			level.playSound(null, getX(), getY(), getZ(), ModSounds.vanilla("block.snow.place"), SoundSource.NEUTRAL, 1.0F, 1.2F);
		}
		return InteractionResult.SUCCESS;
	}
}
