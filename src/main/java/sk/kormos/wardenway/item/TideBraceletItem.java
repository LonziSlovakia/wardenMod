package sk.kormos.wardenway.item;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import sk.kormos.wardenway.accessory.AccessoryContainer;

/**
 * Tide Bracelet (item id tide_ring). Right-click puts it on like armor (Lonzi, v1.5.9): into the bracelet slot,
 * and the bracelet worn so far comes into your hand. The same one again does nothing.
 */
public class TideBraceletItem extends Item {
	public TideBraceletItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		AccessoryContainer accessories = AccessoryContainer.of(player);
		ItemStack worn = accessories.getItem(AccessoryContainer.RING);
		if (ItemStack.isSameItemSameComponents(held, worn)) {
			return InteractionResult.FAIL;
		}

		if (!level.isClientSide()) {
			accessories.setItem(AccessoryContainer.RING, held.copy());
			player.setItemInHand(hand, worn.copy());
			level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.PLAYERS, 1.0F, 1.2F);
		}
		return InteractionResult.SUCCESS;
	}
}
