package sk.kormos.wardenway.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sk.kormos.wardenway.accessory.Accessories;
import sk.kormos.wardenway.accessory.AccessoryContainer;
import sk.kormos.wardenway.accessory.AccessoryHolder;

/**
 * v1.5: every player carries the two accessory slots (totem, ring): saved with the player, dropped on death like
 * the rest of the inventory (kept with keepInventory), and the ring's effects are updated every tick.
 */
@Mixin(Player.class)
public abstract class PlayerAccessoryMixin implements AccessoryHolder {
	@Unique
	private final AccessoryContainer wardenheart$accessories = new AccessoryContainer();

	@Override
	public AccessoryContainer wardenheart$accessories() {
		return this.wardenheart$accessories;
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void wardenheart$saveAccessories(final ValueOutput output, final CallbackInfo ci) {
		this.wardenheart$accessories.storeAsSlots(output.list("WardenHeartAccessories", ItemStackWithSlot.CODEC));
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void wardenheart$loadAccessories(final ValueInput input, final CallbackInfo ci) {
		this.wardenheart$accessories.fromSlots(input.listOrEmpty("WardenHeartAccessories", ItemStackWithSlot.CODEC));
	}

	@Inject(method = "dropEquipment", at = @At("TAIL"))
	private void wardenheart$dropAccessories(final ServerLevel level, final CallbackInfo ci) {
		if (level.getGameRules().get(GameRules.KEEP_INVENTORY)) {
			return;
		}
		Player self = (Player) (Object) this;
		for (int i = 0; i < this.wardenheart$accessories.getContainerSize(); i++) {
			ItemStack stack = this.wardenheart$accessories.removeItemNoUpdate(i);
			if (!stack.isEmpty()) {
				net.minecraft.world.entity.item.ItemEntity drop = self.createItemStackToDrop(stack, true, false); // like Inventory.dropAll
				if (drop != null) {
					self.level().addFreshEntity(drop);
				}
			}
		}
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void wardenheart$ringTick(final CallbackInfo ci) {
		Accessories.tick((Player) (Object) this);
	}
}
