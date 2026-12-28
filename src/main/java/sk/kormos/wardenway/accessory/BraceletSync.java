package sk.kormos.wardenway.accessory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import sk.kormos.wardenway.WardenHeart;

/**
 * v1.5.1: the bracelet is drawn on the player's wrist (client BraceletLayer), so every client has to know who wears one and
 * with which charm - the accessory slots themselves only reach their own player. Sent when it changes and when a player
 * comes into view. state: NONE = no bracelet, "" = a bracelet without a charm, otherwise the charm id.
 */
public final class BraceletSync {
	public static final String NONE = "-";
	private static final Map<UUID, String> SENT = new HashMap<>();

	public record Payload(int entityId, String state) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<Payload> TYPE = new CustomPacketPayload.Type<>(WardenHeart.id("bracelet"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Payload::entityId, ByteBufCodecs.STRING_UTF8, Payload::state, Payload::new);

		@Override
		public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	private BraceletSync() {
	}


	// 12-28: a new server (or another singleplayer world) starts with nothing left over from the last one.
	public static void reset() {
		SENT.clear();
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Payload.TYPE, Payload.CODEC);
		ServerTickEvents.END_SERVER_TICK.register(BraceletSync::tick);
		EntityTrackingEvents.START_TRACKING.register((tracked, viewer) -> {
			if (tracked instanceof ServerPlayer wearer) {
				ServerPlayNetworking.send(viewer, new Payload(wearer.getId(), stateOf(wearer)));
			}
		});
	}

	public static String stateOf(final ServerPlayer player) {
		AccessoryContainer accessories = AccessoryContainer.of(player);
		if (!accessories.hasRing()) {
			return NONE;
		}
		RingCharm charm = RingCharm.of(accessories.getItem(AccessoryContainer.RING));
		return charm == null ? "" : charm.id;
	}

	private static void tick(final MinecraftServer server) {
		SENT.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			String state = stateOf(player);
			if (!state.equals(SENT.get(player.getUUID()))) {
				SENT.put(player.getUUID(), state);
				Payload payload = new Payload(player.getId(), state);
				ServerPlayNetworking.send(player, payload);
				for (ServerPlayer viewer : PlayerLookup.tracking(player)) {
					ServerPlayNetworking.send(viewer, payload);
				}
			}
		}
	}
}
