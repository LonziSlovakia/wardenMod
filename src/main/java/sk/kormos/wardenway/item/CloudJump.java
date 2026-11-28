package sk.kormos.wardenway.item;

import sk.kormos.wardenway.ModSounds;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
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
 * Cloud Boots: a higher jump from the ground (LivingEntityMixin), a second jump in mid-air and no fall damage at all.
 * Movement is the client's job, so the client gives the mid-air push (CloudJumpClient, LocalPlayerCloudJumpMixin)
 * and tells the server, which shows the puff of cloud and its sound to everyone.
 */
public final class CloudJump {
	// v1.5.15 Lonzi: both jumps bigger. Heights from a tick-by-tick simulation (v -= 0.08, *0.98):
	public static final double JUMP_POWER = 1.2;          // mid-air: ~8.2 blocks (was 1.02 = 6.1)
	public static final float GROUND_JUMP_BONUS = 0.28F;  // jump power 0.42 -> 0.70: ~3.1 blocks from the ground (vanilla 1.25), LivingEntityMixin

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

	public static boolean wearsBoots(final Player player) {
		return player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.CLOUD_BOOTS);
	}

	public static boolean canDoubleJump(final Player player) {
		return player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.CLOUD_BOOTS) && !player.onGround() && !player.getAbilities().flying
				&& !player.isInWater() && !player.isInLava() && !player.onClimbable() && !player.isPassenger() && !player.isFallFlying();
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Payload.TYPE, Payload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Payload.TYPE, (payload, context) -> onJump(context.player()));
		// v1.6 Lonzi: full fall damage immunity while worn, like the Warden Boots (WardenArmorEffects).
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
				!(source.is(DamageTypes.FALL) && entity instanceof Player player && wearsBoots(player)));
	}

	private static void onJump(final ServerPlayer player) {
		if (!player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.CLOUD_BOOTS)) {
			return;
		}
		ServerLevel level = player.level();
		level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 14, 0.35, 0.05, 0.35, 0.02);
		level.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY(), player.getZ(), 6, 0.3, 0.05, 0.3, 0.01);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.vanilla("block.wool.place"), SoundSource.PLAYERS, 0.8F, 1.6F);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.5F, 1.8F);
	}
}
