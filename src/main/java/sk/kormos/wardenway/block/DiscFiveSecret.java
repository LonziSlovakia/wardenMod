package sk.kormos.wardenway.block;

import java.util.List;

import com.mojang.math.Transformation;
import com.mojang.serialization.Codec;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;

import sk.kormos.wardenway.WardenHeart;

/**
 * Easter egg (hinted at by one odd page in the guide book): while Music Disc 5 sits in a jukebox, the disc
 * slot slowly fills with a blue bar. After two Minecraft days it is full and the jukebox spits out an
 * Ender Pearl and Blaze Powder, then starts over. Progress is kept on the jukebox itself.
 * Called from JukeboxBlockEntityMixin - a jukebox ticks for as long as it holds a record.
 */
public final class DiscFiveSecret {
	public static final int TOTAL_TICKS = 2 * 24000;
	public static final String BAR_TAG = "wardenheart_disc5_bar";
	private static final int BAR_UPDATE_TICKS = 20;
	private static final int CLEANUP_TICKS = 40;
	// The slot on a jukebox's top: 2 pixels wide in the middle, 10 pixels long.
	private static final float SLOT_X = 7.0F / 16.0F;
	private static final float SLOT_Z = 3.0F / 16.0F;
	private static final float SLOT_WIDTH = 2.0F / 16.0F;
	private static final float SLOT_LENGTH = 10.0F / 16.0F;
	private static final float BAR_HEIGHT = 0.02F;
	private static final Identifier BAR_BLOCK = Identifier.withDefaultNamespace("light_blue_concrete");

	private static final AttachmentType<Integer> PROGRESS =
			AttachmentRegistry.createPersistent(WardenHeart.id("disc5_progress"), Codec.INT);

	private DiscFiveSecret() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.getGameTime() % CLEANUP_TICKS == 0) {
				removeStrayBars(level);
			}
		});
	}

	public static int getProgress(final JukeboxBlockEntity jukebox) {
		return jukebox.getAttachedOrElse(PROGRESS, 0);
	}

	public static void setProgress(final JukeboxBlockEntity jukebox, final int ticks) {
		jukebox.setAttached(PROGRESS, ticks);
	}

	public static void tick(final ServerLevel level, final BlockPos pos, final JukeboxBlockEntity jukebox) {
		int progress = getProgress(jukebox) + 1;
		if (progress >= TOTAL_TICKS) {
			progress = 0;
			reward(level, pos);
		}
		setProgress(jukebox, progress);
		if (progress % BAR_UPDATE_TICKS == 0) {
			updateBar(level, pos, (float) progress / TOTAL_TICKS);
		}
	}

	private static void reward(final ServerLevel level, final BlockPos pos) {
		Block.popResource(level, pos.above(), new ItemStack(Items.ENDER_PEARL));
		Block.popResource(level, pos.above(), new ItemStack(Items.BLAZE_POWDER));
		level.playSound(null, pos, SoundEvents.ENDER_EYE_DEATH, SoundSource.BLOCKS, 1.0F, 1.0F);
		level.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 40, 0.3, 0.3, 0.3, 0.4);
		level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 12, 0.2, 0.1, 0.2, 0.02);
	}

	private static void updateBar(final ServerLevel level, final BlockPos pos, final float filled) {
		Display.BlockDisplay bar = findBar(level, pos);
		if (bar == null) {
			bar = EntityTypes.BLOCK_DISPLAY.create(level, EntitySpawnReason.TRIGGERED);
			if (bar == null) {
				return;
			}
			bar.setPos(pos.getX(), pos.getY(), pos.getZ());
			bar.setBlockState(BuiltInRegistries.BLOCK.getValue(BAR_BLOCK).defaultBlockState());
			bar.setBrightnessOverride(Brightness.FULL_BRIGHT);
			bar.addTag(BAR_TAG);
			level.addFreshEntity(bar);
		}

		Vector3f translation = new Vector3f(SLOT_X, 1.0F, SLOT_Z);
		Vector3f scale = new Vector3f(SLOT_WIDTH, BAR_HEIGHT, Math.max(0.01F, SLOT_LENGTH * filled));
		bar.setTransformation(new Transformation(translation, new Quaternionf(), scale, new Quaternionf()));
		bar.setTransformationInterpolationDelay(0);
		bar.setTransformationInterpolationDuration(BAR_UPDATE_TICKS);
	}

	private static Display.@org.jspecify.annotations.Nullable BlockDisplay findBar(final ServerLevel level, final BlockPos pos) {
		List<Display.BlockDisplay> bars = level.getEntities(EntityTypeTest.forClass(Display.BlockDisplay.class), new AABB(pos).inflate(0.1),
				display -> display.entityTags().contains(BAR_TAG));
		return bars.isEmpty() ? null : bars.getFirst();
	}

	// A bar whose jukebox no longer holds Disc 5 (disc taken out, jukebox broken) goes away.
	private static void removeStrayBars(final ServerLevel level) {
		for (Display.BlockDisplay bar : level.getEntities(EntityTypeTest.forClass(Display.BlockDisplay.class), display -> display.entityTags().contains(BAR_TAG))) {
			boolean playing = level.getBlockEntity(bar.blockPosition()) instanceof JukeboxBlockEntity jukebox && jukebox.getTheItem().is(Items.MUSIC_DISC_5);
			if (!playing) {
				bar.discard();
			}
		}
	}
}
