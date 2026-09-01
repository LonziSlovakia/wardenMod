package sk.kormos.wardenway.item;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import sk.kormos.wardenway.WardenHeart;

/**
 * Client -> server: "the shared tool-mode toggle key was just pressed, cycle the mode of
 * whatever the player is currently holding." No fields - which item, and its current mode, are
 * both looked up server-side from the player's main hand ItemStack, which is the authority
 * (ModDataComponents.TOOL_MODE lives on the stack itself).
 */
public record ToggleToolModePayload() implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<ToggleToolModePayload> TYPE =
			new CustomPacketPayload.Type<>(WardenHeart.id("toggle_tool_mode"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ToggleToolModePayload> CODEC =
			StreamCodec.unit(new ToggleToolModePayload());

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
