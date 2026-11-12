package sk.kormos.wardenway.wish;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import sk.kormos.wardenway.WardenHeart;

/** Client -> server: what the player has typed into the Wishing Witch's text field so far. */
public record WishTextPayload(String text) implements CustomPacketPayload {
	public static final int MAX_LENGTH = 48;
	public static final CustomPacketPayload.Type<WishTextPayload> TYPE = new CustomPacketPayload.Type<>(WardenHeart.id("wish_text"));
	public static final StreamCodec<RegistryFriendlyByteBuf, WishTextPayload> CODEC =
			ByteBufCodecs.stringUtf8(MAX_LENGTH).map(WishTextPayload::new, WishTextPayload::text).cast();

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
