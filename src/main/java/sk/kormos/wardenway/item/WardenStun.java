package sk.kormos.wardenway.item;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.Vec3;

import sk.kormos.wardenway.WardenHeart;

/**
 * The Warden Horn's stun. STUNNED is a synced, non-persistent attachment: LivingEntityMixin reads it
 * (isImmobile -> the mob's AI simply doesn't run) and the client's LivingEntityRendererMixin reads it
 * (vanilla's "freezing" shake without the freeze damage). Not persistent on purpose: a server stop or
 * chunk unload mid-stun can never leave a mob frozen forever.
 */
public class WardenStun {
	public static final AttachmentType<Boolean> STUNNED = AttachmentRegistry.create(WardenHeart.id("stunned"),
			builder -> builder.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));

	private static final int PARTICLE_EVERY_TICKS = 2;
	private static final List<Stun> ACTIVE = new ArrayList<>();

	private static final class Stun {
		private final LivingEntity entity;
		private int ticksLeft;

		private Stun(final LivingEntity entity, final int ticksLeft) {
			this.entity = entity;
			this.ticksLeft = ticksLeft;
		}
	}

	private WardenStun() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(WardenStun::tick);
	}

	public static void apply(final LivingEntity entity, final int ticks) {
		if (entity.hasAttached(STUNNED)) {
			return;
		}

		entity.setAttached(STUNNED, true);
		entity.setDeltaMovement(Vec3.ZERO);
		if (entity instanceof Creeper creeper) {
			creeper.setSwellDir(-1); // a mid-fuse creeper would otherwise still blow up while "stunned"
		}
		ACTIVE.add(new Stun(entity, ticks));
	}

	private static void tick(final MinecraftServer server) {
		ACTIVE.removeIf(WardenStun::tickStun);
	}

	// Returns true once the stun is over.
	private static boolean tickStun(final Stun stun) {
		LivingEntity entity = stun.entity;
		if (entity.isRemoved() || entity.isDeadOrDying() || --stun.ticksLeft <= 0) {
			entity.removeAttached(STUNNED);
			return true;
		}

		if (stun.ticksLeft % PARTICLE_EVERY_TICKS == 0 && entity.level() instanceof ServerLevel level) {
			spawnParticles(level, entity);
		}
		return false;
	}

	private static void spawnParticles(final ServerLevel level, final LivingEntity entity) {
		double width = entity.getBbWidth() / 2.0;
		double height = entity.getBbHeight() / 2.0;
		double y = entity.getY() + height;
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, entity.getX(), y, entity.getZ(), 3, width, height, width, 0.05);
		level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, entity.getX(), y, entity.getZ(), 2, width, height, width, 0.02);
	}
}
