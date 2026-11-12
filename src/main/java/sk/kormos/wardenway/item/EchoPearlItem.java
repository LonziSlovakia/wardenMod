package sk.kormos.wardenway.item;

import java.util.Optional;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import sk.kormos.wardenway.block.ModDimensions;
import sk.kormos.wardenway.block.PortalReturnTracker;

/**
 * Echo Pearl (ender pearl + echo shard): the way out for a player lost in the Sculk Realm. Used anywhere in
 * the Realm it throws you back to the Overworld - not to the portal, but somewhere else in the world,
 * MIN_DISTANCE-MAX_DISTANCE blocks from where you entered (or from spawn), on safe dry ground.
 * Used up on use, then COOLDOWN_TICKS before the next one. Outside the Realm it does nothing.
 */
public class EchoPearlItem extends Item {
	private static final int COOLDOWN_TICKS = 20 * 60;
	private static final int MIN_DISTANCE = 300;
	private static final int MAX_DISTANCE = 900;
	private static final int TRIES = 12;

	public EchoPearlItem(final Item.Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!(level instanceof ServerLevel realm) || !(player instanceof ServerPlayer serverPlayer)) {
			return InteractionResult.SUCCESS;
		}
		if (!realm.dimension().equals(ModDimensions.POCKET)) {
			serverPlayer.sendOverlayMessage(Component.translatable("item.wardenheart.echo_pearl.nothing"));
			return InteractionResult.FAIL;
		}

		ServerLevel overworld = realm.getServer().overworld();
		BlockPos landing = findLanding(overworld, centre(overworld, player), player.getRandom());
		realm.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.4, 0.8, 0.4, 0.1);
		realm.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY() + 1.0, player.getZ(), 15, 0.4, 0.8, 0.4, 0.05);
		realm.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.6F, 1.4F);
		serverPlayer.teleportTo(overworld, landing.getX() + 0.5, landing.getY(), landing.getZ() + 0.5, Set.of(), player.getYRot(), player.getXRot(), true);
		overworld.playSound(null, landing, SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.8F);
		overworld.sendParticles(ParticleTypes.REVERSE_PORTAL, landing.getX() + 0.5, landing.getY() + 1.0, landing.getZ() + 0.5, 40, 0.4, 0.8, 0.4, 0.1);
		player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
		stack.consume(1, player);
		return InteractionResult.SUCCESS_SERVER;
	}

	// Where the player came into the Realm from (if it was the Overworld), else the world spawn.
	private static BlockPos centre(final ServerLevel overworld, final Player player) {
		Optional<GlobalPos> origin = PortalReturnTracker.getOrigin(player.getUUID());
		if (origin.isPresent() && origin.get().dimension().equals(Level.OVERWORLD)) {
			return origin.get().pos();
		}
		return overworld.getLevelData().getRespawnData().globalPos().pos();
	}

	// A random spot in the ring around centre with solid, dry ground; the spawn when nothing fits.
	private static BlockPos findLanding(final ServerLevel overworld, final BlockPos centre, final RandomSource random) {
		for (int i = 0; i < TRIES; i++) {
			double angle = random.nextDouble() * Math.PI * 2.0;
			int distance = MIN_DISTANCE + random.nextInt(MAX_DISTANCE - MIN_DISTANCE);
			int x = centre.getX() + (int) (Math.cos(angle) * distance);
			int z = centre.getZ() + (int) (Math.sin(angle) * distance);
			overworld.getChunk(x >> 4, z >> 4);
			int y = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			BlockState ground = overworld.getBlockState(new BlockPos(x, y - 1, z));
			if (y > overworld.getMinY() + 1 && ground.getFluidState().isEmpty() && ground.isSolid()) {
				return new BlockPos(x, y, z);
			}
		}
		BlockPos spawn = overworld.getLevelData().getRespawnData().globalPos().pos();
		return overworld.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn);
	}
}
