package sk.kormos.wardenway.entity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.mojang.math.Transformation;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import sk.kormos.wardenway.block.ModBlocks;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Brightness;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;

/**
 * The ore's reaction when a Wisp's vibration reaches it: a slightly larger glowing copy of the block
 * (vanilla block display, its outline shows through walls), pulsing and shaking for GLOW_TICKS.
 * The displays are tagged and cleaned up on every tick round, so a stop mid-glow can't leave one behind.
 */
public class WispOreGlow {
	public static final String TAG = "wardenheart_ore_glow";
	private static final int GLOW_TICKS = 30;
	private static final int SHAKE_EVERY_TICKS = 2;
	private static final int CLEANUP_TICKS = 40;
	public static final int GLOW_COLOR = 0x29DFEB;
	private static final float SHAKE = 0.035F;
	private static final float BASE_SCALE = 1.03F;
	private static final float PULSE_SCALE = 0.07F;
	// The Amethyst Wisp's wave: purple, no shaking, a quiet chime that climbs with each step. The outline
	// flares up in SOFT_RISE_TICKS, then fades toward dark purple and goes out - one after another = the wave.
	private static final int SOFT_GLOW_TICKS = 30;
	private static final int SOFT_RISE_TICKS = 4;
	public static final int SOFT_GLOW_COLOR = 0xB57BFF;
	private static final int SOFT_FADED_COLOR = 0x1C1030;
	private static final float SOFT_PULSE_SCALE = 0.05F;

	private static final List<Pending> PENDING = new ArrayList<>();
	private static final List<Glow> ACTIVE = new ArrayList<>();

	private static final class Pending {
		private final ServerLevel level;
		private final BlockPos pos;
		private final int waveIndex; // -1 = a normal ping
		private final boolean amethyst; // a normal ping of an Amethyst Wisp: shakes and dings like any ping, but purple
		private int ticksLeft;

		private Pending(final ServerLevel level, final BlockPos pos, final int ticksLeft, final int waveIndex, final boolean amethyst) {
			this.amethyst = amethyst;
			this.level = level;
			this.pos = pos;
			this.ticksLeft = ticksLeft;
			this.waveIndex = waveIndex;
		}
	}

	private static final class Glow {
		private final Display.BlockDisplay display;
		private final boolean soft;
		private int age;

		private Glow(final Display.BlockDisplay display, final boolean soft) {
			this.display = display;
			this.soft = soft;
		}
	}

	private WispOreGlow() {
	}


	// 12-28: a new server (or another singleplayer world) starts with nothing left over from the last one.
	public static void reset() {
		PENDING.clear();
		ACTIVE.clear();
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(WispOreGlow::tick);
	}

	public static void schedule(final ServerLevel level, final BlockPos ore, final int delayTicks, final boolean amethyst) {
		PENDING.add(new Pending(level, ore, delayTicks, -1, amethyst));
	}

	// One ore of an Amethyst Wisp's wave; index = its place in the wave (sets the chime's pitch).
	public static void scheduleSoft(final ServerLevel level, final BlockPos ore, final int delayTicks, final int index) {
		PENDING.add(new Pending(level, ore, delayTicks, index, true));
	}

	private static void tick(final MinecraftServer server) {
		PENDING.removeIf(WispOreGlow::tickPending);
		ACTIVE.removeIf(WispOreGlow::tickGlow);
		if (server.getTickCount() % CLEANUP_TICKS == 0) {
			server.getAllLevels().forEach(WispOreGlow::removeStrayDisplays);
		}
	}

	// Returns true once the wave has arrived.
	private static boolean tickPending(final Pending pending) {
		if (--pending.ticksLeft > 0) {
			return false;
		}

		BlockState state = pending.level.getBlockState(pending.pos);
		if (!state.isAir()) {
			startGlow(pending.level, pending.pos, state, pending.waveIndex, pending.amethyst);
		}
		return true;
	}

	private static void startGlow(final ServerLevel level, final BlockPos pos, final BlockState state, final int waveIndex, final boolean amethyst) {
		boolean soft = waveIndex >= 0;
		Display.BlockDisplay display = EntityTypes.BLOCK_DISPLAY.create(level, EntitySpawnReason.TRIGGERED);
		if (display == null) {
			return;
		}

		display.setPos(pos.getX(), pos.getY(), pos.getZ());
		display.setBlockState(state);
		display.setBrightnessOverride(Brightness.FULL_BRIGHT);
		display.setGlowingTag(true);
		display.setGlowColorOverride(soft ? SOFT_FADED_COLOR : amethyst ? SOFT_GLOW_COLOR : GLOW_COLOR);
		display.addTag(TAG);
		level.addFreshEntity(display);
		ACTIVE.add(new Glow(display, soft));
		if (soft) {
			// Loud enough to count, a little higher with every ore.
			level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.9F, 0.8F + (waveIndex % 12) * 0.1F);
		} else {
			level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.2F, 1.8F); // a soft ding
		}
		if (amethyst && state.is(ModBlocks.ROSITE_ORE)) {
			// v1.4: the Amethyst Wisp found Rosite - a bright bell-like sparkle over a deep hum, unlike any ore's chime
			level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 1.0F, 2.0F);
			level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, 1.0F, 0.6F);
			level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.35F, 1.7F);
		}
	}

	// Returns true when finished.
	private static boolean tickGlow(final Glow glow) {
		if (glow.display.isRemoved() || ++glow.age >= (glow.soft ? SOFT_GLOW_TICKS : GLOW_TICKS)) {
			glow.display.discard();
			return true;
		}

		if (glow.soft) {
			applyFade(glow);
		} else if (glow.age % SHAKE_EVERY_TICKS == 0) {
			applyShake(glow);
		}
		return false;
	}

	// 0 -> 1 quickly, then slowly back to 0.
	private static float softStrength(final int age) {
		return age < SOFT_RISE_TICKS ? (float) age / SOFT_RISE_TICKS : 1.0F - (float) (age - SOFT_RISE_TICKS) / (SOFT_GLOW_TICKS - SOFT_RISE_TICKS);
	}

	private static void applyFade(final Glow glow) {
		float strength = Math.max(0.0F, softStrength(glow.age));
		glow.display.setGlowColorOverride(mixColor(SOFT_FADED_COLOR, SOFT_GLOW_COLOR, strength));
		glow.display.setGlowingTag(strength > 0.06F);
		float scale = 1.0F + 0.01F + SOFT_PULSE_SCALE * strength;
		float center = (1.0F - scale) / 2.0F;
		glow.display.setTransformation(new Transformation(new Vector3f(center), new Quaternionf(), new Vector3f(scale), new Quaternionf()));
		glow.display.setTransformationInterpolationDelay(0);
		glow.display.setTransformationInterpolationDuration(1);
	}

	private static int mixColor(final int from, final int to, final float t) {
		int r = Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * t);
		int g = Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * t);
		int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
		return r << 16 | g << 8 | b;
	}

	private static void applyShake(final Glow glow) {
		RandomSource random = glow.display.getRandom();
		float pulse = (float) Math.sin(Math.PI * glow.age / (glow.soft ? SOFT_GLOW_TICKS : GLOW_TICKS));
		float scale = BASE_SCALE + (glow.soft ? SOFT_PULSE_SCALE : PULSE_SCALE) * pulse;
		float center = (1.0F - scale) / 2.0F;
		float strength = glow.soft ? 0.0F : SHAKE * pulse;
		Vector3f translation = new Vector3f(
				center + (random.nextFloat() - 0.5F) * 2.0F * strength,
				center + (random.nextFloat() - 0.5F) * 2.0F * strength,
				center + (random.nextFloat() - 0.5F) * 2.0F * strength);
		glow.display.setTransformation(new Transformation(translation, new Quaternionf(), new Vector3f(scale), new Quaternionf()));
		glow.display.setTransformationInterpolationDelay(0);
		glow.display.setTransformationInterpolationDuration(SHAKE_EVERY_TICKS);
	}

	private static void removeStrayDisplays(final ServerLevel level) {
		Set<UUID> tracked = new HashSet<>();
		ACTIVE.forEach(glow -> tracked.add(glow.display.getUUID()));
		for (Display.BlockDisplay display : level.getEntities(EntityTypeTest.forClass(Display.BlockDisplay.class), d -> d.entityTags().contains(TAG))) {
			if (!tracked.contains(display.getUUID())) {
				display.discard();
			}
		}
	}
}
