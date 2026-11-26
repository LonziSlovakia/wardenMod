package sk.kormos.wardenway.accessory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import sk.kormos.wardenway.item.ModItems;

/**
 * Lantern charm (v1.6.1, Lonzi): the player is a walking torch. The game has no moving light, so an invisible
 * vanilla light block (level 14, like a torch) stands in the air where the player's head is and moves along.
 * With a Claw or Double Claw in either hand, a second one stands where the player looks - on the face of the
 * block, as if a torch were placed there.
 *
 * Only ever placed into air and only ever removed where we placed it (PLACED); set without neighbour updates, so
 * observers and redstone don't notice. Gone again when the bracelet comes off, on logout and when the server stops.
 */
public final class LanternLight {
	public static final int LEVEL = 14;
	private static final int UPDATE_EVERY_TICKS = 2;
	private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	private record Placed(ResourceKey<Level> dimension, Set<BlockPos> positions) {
	}

	private static final Map<UUID, Placed> PLACED = new HashMap<>();

	private LanternLight() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % UPDATE_EVERY_TICKS == 0) {
				tick(server);
			}
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> clear(server, handler.getPlayer().getUUID()));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> new ArrayList<>(PLACED.keySet()).forEach(id -> clear(server, id)));
	}

	public static boolean wearsLantern(final ServerPlayer player) {
		AccessoryContainer accessories = AccessoryContainer.of(player);
		return accessories.hasRing() && RingCharm.of(accessories.getItem(AccessoryContainer.RING)) == RingCharm.LANTERN;
	}

	// First every player's old lights that are no longer wanted go away, then the wanted ones are placed -
	// so two players near each other never remove each other's light for good.
	private static void tick(final MinecraftServer server) {
		Map<UUID, Placed> before = new HashMap<>(PLACED);
		Map<UUID, Placed> wanted = new HashMap<>();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (wearsLantern(player) && !player.isSpectator()) {
				wanted.put(player.getUUID(), new Placed(player.level().dimension(), new HashSet<>(wantedPositions(player))));
			}
		}
		for (Map.Entry<UUID, Placed> old : new ArrayList<>(PLACED.entrySet())) {
			Placed now = wanted.get(old.getKey());
			for (BlockPos pos : old.getValue().positions()) {
				if (now == null || now.dimension() != old.getValue().dimension() || !now.positions().contains(pos)) {
					removeLight(server.getLevel(old.getValue().dimension()), pos);
				}
			}
			PLACED.remove(old.getKey());
		}
		for (Map.Entry<UUID, Placed> entry : wanted.entrySet()) {
			ServerLevel level = server.getLevel(entry.getValue().dimension());
			Placed old = before.get(entry.getKey());
			Set<BlockPos> ours = old != null && old.dimension() == entry.getValue().dimension() ? old.positions() : Set.of();
			Set<BlockPos> lit = new HashSet<>();
			for (BlockPos pos : entry.getValue().positions()) {
				if (placeLight(level, pos, ours.contains(pos))) {
					lit.add(pos);
				}
			}
			PLACED.put(entry.getKey(), new Placed(entry.getValue().dimension(), lit));
		}
	}

	// The head's block (the feet's if the head is in something), and with a Claw in hand the spot looked at.
	private static List<BlockPos> wantedPositions(final ServerPlayer player) {
		List<BlockPos> positions = new ArrayList<>();
		BlockPos head = BlockPos.containing(player.getEyePosition());
		positions.add(canLight(player.level(), head) ? head : player.blockPosition());
		if (holdsClaw(player)) {
			HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
			if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK) {
				positions.add(block.getBlockPos().relative(block.getDirection()));
			}
		}
		return positions;
	}

	private static boolean holdsClaw(final ServerPlayer player) {
		return player.getMainHandItem().is(ModItems.CLAW) || player.getMainHandItem().is(ModItems.DOUBLE_CLAW)
				|| player.getOffhandItem().is(ModItems.CLAW) || player.getOffhandItem().is(ModItems.DOUBLE_CLAW);
	}

	// Air, or a light block that is ours already.
	private static boolean canLight(final Level level, final BlockPos pos) {
		return level.getBlockState(pos).isAir() || level.getBlockState(pos).is(Blocks.LIGHT);
	}

	// True = the light there is ours now. A light block someone else placed is left alone and never becomes ours.
	private static boolean placeLight(final ServerLevel level, final BlockPos pos, final boolean oursAlready) {
		if (level == null || !level.isLoaded(pos)) {
			return false;
		}
		if (level.getBlockState(pos).isAir()) {
			level.setBlock(pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, LEVEL), FLAGS);
			return true;
		}
		return oursAlready && level.getBlockState(pos).is(Blocks.LIGHT);
	}

	private static void removeLight(final ServerLevel level, final BlockPos pos) {
		if (level != null && level.isLoaded(pos) && level.getBlockState(pos).is(Blocks.LIGHT)) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
		}
	}

	private static void clear(final MinecraftServer server, final UUID id) {
		Placed placed = PLACED.remove(id);
		if (placed != null) {
			placed.positions().forEach(pos -> removeLight(server.getLevel(placed.dimension()), pos));
		}
	}
}
