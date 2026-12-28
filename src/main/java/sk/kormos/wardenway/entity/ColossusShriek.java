package sk.kormos.wardenway.entity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import sk.kormos.wardenway.WardenHeart;

/**
 * v1.5.1 Lonzi: so the Colossus can't simply be shot down from afar - at 40 % health it shrieks a sonic boom straight up and
 * every player close by can't use bows, crossbows or tridents any more, until the Colossus dies, the player leaves the
 * dimension, or LOCK_TICKS (10 min) have passed (in case the fight is never finished). The client is told too, so the bow
 * isn't even drawn (ClientLocked in the client's own UseItemCallback).
 */
public final class ColossusShriek {
	public static final int LOCK_TICKS = 20 * 60 * 10;
	private static final Map<UUID, Lock> LOCKED = new HashMap<>();
	private static boolean clientLocked;

	private record Lock(UUID colossus, long until) {
	}

	public record Payload(boolean locked) implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<Payload> TYPE = new CustomPacketPayload.Type<>(WardenHeart.id("ranged_lock"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Payload::locked, Payload::new);

		@Override
		public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	private ColossusShriek() {
	}


	// 12-28: a new server (or another singleplayer world) starts with nothing left over from the last one.
	public static void reset() {
		LOCKED.clear();
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Payload.TYPE, Payload.CODEC);
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (isRanged(player.getItemInHand(hand)) && isLocked(player)) {
				if (player instanceof ServerPlayer serverPlayer) {
					serverPlayer.sendOverlayMessage(Component.translatable("entity.wardenheart.sculk_colossus.ranged_locked").withStyle(ChatFormatting.DARK_AQUA));
				}
				return InteractionResult.FAIL;
			}
			return InteractionResult.PASS;
		});
		ServerTickEvents.END_SERVER_TICK.register(ColossusShriek::expire);
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, from, to) -> unlock(player));
	}

	public static boolean isRanged(final ItemStack stack) {
		return stack.getItem() instanceof ProjectileWeaponItem || stack.is(Items.TRIDENT);
	}

	public static boolean isLocked(final Player player) {
		return player.level().isClientSide() ? clientLocked : LOCKED.containsKey(player.getUUID());
	}

	public static void setClientLocked(final boolean locked) {
		clientLocked = locked;
	}

	public static void lock(final ServerPlayer player, final UUID colossus) {
		LOCKED.put(player.getUUID(), new Lock(colossus, player.level().getGameTime() + LOCK_TICKS));
		player.stopUsingItem();
		ServerPlayNetworking.send(player, new Payload(true));
		player.sendSystemMessage(Component.translatable("entity.wardenheart.sculk_colossus.shriek").withStyle(ChatFormatting.DARK_AQUA));
	}

	// The Colossus died: everyone it silenced can shoot again.
	public static void release(final MinecraftServer server, final UUID colossus) {
		LOCKED.entrySet().removeIf(entry -> {
			if (!entry.getValue().colossus().equals(colossus)) {
				return false;
			}
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			if (player != null) {
				tellUnlocked(player);
			}
			return true;
		});
	}

	private static void unlock(final ServerPlayer player) {
		if (LOCKED.remove(player.getUUID()) != null) {
			tellUnlocked(player);
		}
	}

	private static void tellUnlocked(final ServerPlayer player) {
		ServerPlayNetworking.send(player, new Payload(false));
		player.sendSystemMessage(Component.translatable("entity.wardenheart.sculk_colossus.shriek_over").withStyle(ChatFormatting.GRAY));
	}

	private static void expire(final MinecraftServer server) {
		if (server.getTickCount() % 20 != 0) {
			return;
		}
		Iterator<Map.Entry<UUID, Lock>> it = LOCKED.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<UUID, Lock> entry = it.next();
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			if (player == null || player.level().getGameTime() >= entry.getValue().until()) {
				it.remove();
				if (player != null) {
					tellUnlocked(player);
				}
			}
		}
	}
}
