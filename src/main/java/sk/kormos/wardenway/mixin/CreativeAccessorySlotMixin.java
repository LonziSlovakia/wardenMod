package sk.kormos.wardenway.mixin;

import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * v1.5.2: in creative the client moves items itself and only tells the server about menu slots 1-45 - the totem and bracelet
 * slots (46, 47) were never taken over, so a bracelet put on or off in creative stayed as it was on the server (and on the wrist).
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class CreativeAccessorySlotMixin {
	private static final int FIRST = 46;
	private static final int LAST = 48;

	@Shadow
	public ServerPlayer player;

	@Inject(method = "handleSetCreativeModeSlot", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V"))
	private void wardenheart$accessorySlots(final ServerboundSetCreativeModeSlotPacket packet, final CallbackInfo ci) {
		int index = packet.slotNum();
		if (!this.player.hasInfiniteMaterials() || index < FIRST || index > LAST || index >= this.player.inventoryMenu.slots.size()) {
			return;
		}
		Slot slot = this.player.inventoryMenu.getSlot(index);
		ItemStack stack = packet.itemStack();
		if (stack.isEmpty() || slot.mayPlace(stack) && slot.isActive() && stack.getCount() == 1) {
			slot.setByPlayer(stack);
			this.player.inventoryMenu.setRemoteSlot(index, stack);
			this.player.inventoryMenu.broadcastChanges();
		}
		ci.cancel();
	}
}
