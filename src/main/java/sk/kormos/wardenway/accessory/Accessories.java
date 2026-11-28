package sk.kormos.wardenway.accessory;

import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import sk.kormos.wardenway.WardenHeart;

/**
 * v1.5: what the accessory slots do (the slots themselves: AccessorySlot, InventoryMenuMixin, PlayerAccessoryMixin).
 *   - Totem slot: a Totem of Undying there saves you like one in your hand (TotemSlotMixin), hands first.
 *   - Ring slot, Tide Ring: sprinting is 1.5x as fast on land and swimming 1.5x as fast in water (walking stays the same),
 *     and air runs out half as fast under water (oxygen bonus 1, the same as Respiration I); plus its charm (RingCharm).
 */
public final class Accessories {
	public static final double RING_SPRINT = 0.5;  // +50 % on top of the sprint
	public static final float RING_SWIM = 1.5F;    // the swimming push, LivingEntityWaterMixin
	private static final Identifier SPRINT_ID = WardenHeart.id("tide_ring_sprint");
	private static final Identifier AIR_ID = WardenHeart.id("tide_ring_air");

	private Accessories() {
	}

	public static void register() {
		// The new player after death or the End takes what is still in the slots (after a normal death they were dropped already).
		ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> AccessoryContainer.of(newPlayer).copyFrom(AccessoryContainer.of(oldPlayer)));
	}

	public static boolean swimsFaster(final Player player) {
		return player.isSprinting() && AccessoryContainer.of(player).hasRing();
	}

	// Every tick on both sides (the client moves its own player): the ring's modifiers on or off.
	public static void tick(final Player player) {
		boolean ring = AccessoryContainer.of(player).hasRing();
		toggle(player, Attributes.MOVEMENT_SPEED, SPRINT_ID, RING_SPRINT, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, ring && player.isSprinting());
		toggle(player, Attributes.OXYGEN_BONUS, AIR_ID, 1.0, AttributeModifier.Operation.ADD_VALUE, ring);
		RingCharm worn = ring ? RingCharm.of(AccessoryContainer.of(player).getItem(AccessoryContainer.RING)) : null;
		for (RingCharm charm : RingCharm.values()) {
			if (charm.attribute != null) {
				boolean on = charm == worn && (charm != RingCharm.ROSITE || player.getMainHandItem().isEmpty()); // Rosite: bare fist only
				toggle(player, charm.attribute, WardenHeart.id("tide_ring_charm_" + charm.id), charm.amount, charm.operation, on);
			}
		}
		// the Claw slot exists only with an emerald bracelet - take that off and the claw in it falls out in front of you
		ItemStack claw = AccessoryContainer.of(player).getItem(AccessoryContainer.CLAW);
		if (!claw.isEmpty() && !hasClawSlot(player) && !player.level().isClientSide()) {
			AccessoryContainer.of(player).setItem(AccessoryContainer.CLAW, ItemStack.EMPTY);
			dropInFront(player, claw);
		}
	}

	public static boolean hasClawSlot(final Player player) {
		AccessoryContainer accessories = AccessoryContainer.of(player);
		return accessories.hasRing() && RingCharm.of(accessories.getItem(AccessoryContainer.RING)) == RingCharm.EMERALD;
	}

	public static boolean hasGoldCharm(final Player player) {
		AccessoryContainer accessories = AccessoryContainer.of(player);
		return accessories.hasRing() && RingCharm.of(accessories.getItem(AccessoryContainer.RING)) == RingCharm.GOLD;
	}

	public static void toggle(final Player player, final Holder<Attribute> attribute, final Identifier id, final double amount,
			final AttributeModifier.Operation operation, final boolean on) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null || instance.hasModifier(id) == on) {
			return;
		}
		if (on) {
			instance.addTransientModifier(new AttributeModifier(id, amount, operation));
		} else {
			instance.removeModifier(id);
		}
	}

	// In front of the player, like a dropped item (26.4's Player.drop also swings the arm).
	private static void dropInFront(final net.minecraft.world.entity.player.Player player, final net.minecraft.world.item.ItemStack stack) {
		net.minecraft.world.entity.item.ItemEntity entity = player.createItemStackToDrop(stack, false, false);
		if (entity != null) {
			player.level().addFreshEntity(entity);
		}
	}
}
