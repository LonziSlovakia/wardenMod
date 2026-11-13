package sk.kormos.wardenway.item;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.entity.EntityTypeTest;

import sk.kormos.wardenway.WardenHeart;

/**
 * Reach of the Claw family, recomputed every tick:
 *   one Claw                    300 %  (ModItems.CLAW's own modifier)
 *   Double Claw (any hand)      450 %, one hand stays free
 *   SECRET: a Claw in BOTH hands 600 %
 *
 * SECRET items/bonuses (Lonzi: "nikde to nepíšme"): the two-hand bonus, the Double Claw and how to get
 * it stay out of the guide book and the creative tab. Double Claw: two Claws lying on the ground within
 * FUSE_DISTANCE fuse after a moment - see fuseClaws. Vanilla's own stacking alone isn't enough, its merge
 * radius is 0.5 blocks, so thrown items often land too far apart.
 *
 * The tick also fixes a vanilla quirk: both hands carry the same modifier id, so they collapse into one
 * and putting either item away removes it although the other hand still holds one.
 */
public class ClawReach {
	// Same ids as the items' own modifiers in ModItems; amount is what's added on top of 100 %.
	private static final Identifier CLAW_BLOCK = WardenHeart.id("claw_block_range");
	private static final Identifier CLAW_ENTITY = WardenHeart.id("claw_entity_range");
	public static final double CLAW_AMOUNT = 2.0;
	public static final double DOUBLE_CLAW_AMOUNT = 3.5;

	// Pair bonus multiplies on top: x(1 + 1.0) = 2x the single-claw reach.
	private static final Identifier PAIR_BLOCK = WardenHeart.id("claw_pair_block_range");
	private static final Identifier PAIR_ENTITY = WardenHeart.id("claw_pair_entity_range");
	private static final double PAIR_AMOUNT = 1.0;

	private static final int FUSE_CHECK_TICKS = 10;
	private static final double FUSE_DISTANCE = 1.5;

	private ClawReach() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer player : server.getPlayerList().getPlayers()) {
				update(player);
			}
		});
		ServerTickEvents.END_LEVEL_TICK.register(ClawReach::fuseClaws);
	}

	private static void update(final ServerPlayer player) {
		// v1.5.6: a claw in the Claw slot (emerald bracelet) counts as if held
		ItemStack slot = sk.kormos.wardenway.accessory.Accessories.hasClawSlot(player)
				? sk.kormos.wardenway.accessory.AccessoryContainer.of(player).getItem(sk.kormos.wardenway.accessory.AccessoryContainer.CLAW) : ItemStack.EMPTY;
		boolean main = player.getMainHandItem().is(ModItems.CLAW);
		boolean off = player.getOffhandItem().is(ModItems.CLAW);
		boolean inSlot = slot.is(ModItems.CLAW);
		boolean anyDouble = player.getMainHandItem().is(ModItems.DOUBLE_CLAW) || player.getOffhandItem().is(ModItems.DOUBLE_CLAW) || slot.is(ModItems.DOUBLE_CLAW);
		boolean pair = (main ? 1 : 0) + (off ? 1 : 0) + (inSlot ? 1 : 0) >= 2;
		main |= inSlot;

		double amount = anyDouble ? DOUBLE_CLAW_AMOUNT : (main || off) ? CLAW_AMOUNT : 0.0;
		setModifier(player, Attributes.BLOCK_INTERACTION_RANGE, CLAW_BLOCK, amount);
		setModifier(player, Attributes.ENTITY_INTERACTION_RANGE, CLAW_ENTITY, amount);
		setModifier(player, Attributes.BLOCK_INTERACTION_RANGE, PAIR_BLOCK, pair ? PAIR_AMOUNT : 0.0);
		setModifier(player, Attributes.ENTITY_INTERACTION_RANGE, PAIR_ENTITY, pair ? PAIR_AMOUNT : 0.0);
	}

	// Makes the modifier match amount; 0 means no modifier at all.
	private static void setModifier(final ServerPlayer player, final Holder<Attribute> attribute, final Identifier id, final double amount) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null) {
			return;
		}

		AttributeModifier current = instance.getModifier(id);
		double currentAmount = current == null ? 0.0 : current.amount();
		if (currentAmount == amount) {
			return;
		}

		instance.removeModifier(id);
		if (amount != 0.0) {
			instance.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}

	private static void fuseClaws(final ServerLevel level) {
		if (level.getGameTime() % FUSE_CHECK_TICKS != 0) {
			return;
		}

		List<? extends ItemEntity> claws = level.getEntities(EntityTypeTest.forClass(ItemEntity.class), ClawReach::isClawOnGround);
		for (ItemEntity claw : claws) {
			ItemEntity partner = claw.getItem().getCount() >= 2 ? claw : findPartner(claws, claw);
			if (!claw.isRemoved() && partner != null) {
				takeOne(claw);
				takeOne(partner);
				spawnDoubleClaw(level, claw);
			}
		}
	}

	private static boolean isClawOnGround(final ItemEntity entity) {
		return entity.onGround() && entity.getItem().is(ModItems.CLAW);
	}

	private static @Nullable ItemEntity findPartner(final List<? extends ItemEntity> claws, final ItemEntity claw) {
		for (ItemEntity other : claws) {
			if (other != claw && !other.isRemoved() && other.distanceToSqr(claw) <= FUSE_DISTANCE * FUSE_DISTANCE) {
				return other;
			}
		}
		return null;
	}

	private static void takeOne(final ItemEntity entity) {
		ItemStack rest = entity.getItem().copy();
		rest.shrink(1);
		if (rest.isEmpty()) {
			entity.discard();
		} else {
			entity.setItem(rest);
		}
	}

	private static void spawnDoubleClaw(final ServerLevel level, final ItemEntity at) {
		ItemEntity fused = new ItemEntity(level, at.getX(), at.getY() + 0.1, at.getZ(), new ItemStack(ModItems.DOUBLE_CLAW));
		fused.setDefaultPickUpDelay();
		level.addFreshEntity(fused);
		level.playSound(null, at.getX(), at.getY(), at.getZ(), SoundEvents.SCULK_BLOCK_CHARGE, SoundSource.PLAYERS, 1.0F, 1.2F);
		level.sendParticles(ParticleTypes.SCULK_SOUL, at.getX(), at.getY() + 0.3, at.getZ(), 12, 0.2, 0.2, 0.2, 0.03);
	}
}
