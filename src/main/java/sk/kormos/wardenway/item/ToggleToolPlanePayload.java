package sk.kormos.wardenway.item;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import sk.kormos.wardenway.WardenHeart;

/**
 * Client -> server: "R was pressed" - flips the held Warden Pickaxe's 3x3 between upright and flat (ModDataComponents.TOOL_PLANE).
 * Only in its 3x3 mode; otherwise R does nothing. No fields, like ToggleToolModePayload.
 */
public record ToggleToolPlanePayload() implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<ToggleToolPlanePayload> TYPE =
			new CustomPacketPayload.Type<>(WardenHeart.id("toggle_tool_plane"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ToggleToolPlanePayload> CODEC =
			StreamCodec.unit(new ToggleToolPlanePayload());

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
