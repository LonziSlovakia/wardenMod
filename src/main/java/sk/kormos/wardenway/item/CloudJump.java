package sk.kormos.wardenway.item;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

import sk.kormos.wardenway.WardenHeart;

/**
 * Cloud Boots' double jump. Movement is the client's job, so the client gives the push (client CloudJumpClient:
 * jump pressed again in mid-air, once until you land) and tells the server, which forgives the fall so far
 * and shows the puff of cloud and its sound to everyone.
 */
public final class CloudJump {
	public static final double JUMP_POWER = 1.02; // v1.4 Lonzi: 3x as high - about 6 blocks (0.55 was 2, a normal jump 1.25)
	// Players who used the second jump and haven't landed yet: no fall damage from it (v1.4).
	private static final Set<UUID> AIRBORNE = new HashSet<>();

	public record Payload() implements CustomPacketPayload {
		public static final CustomPacketPayload.Type<Payload> TYPE = new CustomPacketPayload.Type<>(WardenHeart.id("cloud_jump"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.unit(new Payload());

		@Override
		public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	private CloudJump() {
	}

	public static boolean canDoubleJump(final Player player) {
		return player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.CLOUD_BOOTS) && !player.onGround() && !player.getAbilities().flying
				&& !player.isInWater() && !player.isInLava() && !player.onClimbable() && !player.isPassenger() && !player.isFallFlying();
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Payload.TYPE, Payload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Payload.TYPE, (payload, context) -> onJump(context.player()));
		ServerTickEvents.END_SERVER_TICK.register(CloudJump::forgiveFalls);
		// v1.5.13: resetting the fall each tick wasn't enough - the landing tick can still add up several blocks.
		// Until the END_SERVER_TICK after landing removes them from AIRBORNE, fall damage is simply refused.
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
				!(source.is(DamageTypes.FALL) && AIRBORNE.contains(entity.getUUID())));
	}

	// Until they land, the fall from a cloud jump never adds up to damage.
	private static void forgiveFalls(final MinecraftServer server) {
		AIRBORNE.removeIf(id -> {
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player == null || player.onGround() || player.isInWater() || player.onClimbable()) {
				return true;
			}
			player.resetFallDistance();
			return false;
		});
	}

	private static void onJump(final ServerPlayer player) {
		if (!player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.CLOUD_BOOTS)) {
			return;
		}
		player.resetFallDistance();
		AIRBORNE.add(player.getUUID());
		ServerLevel level = player.level();
		level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 14, 0.35, 0.05, 0.35, 0.02);
		level.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY(), player.getZ(), 6, 0.3, 0.05, 0.3, 0.01);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 0.8F, 1.6F);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.5F, 1.8F);
	}
}
