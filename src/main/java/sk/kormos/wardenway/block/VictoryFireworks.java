package sk.kormos.wardenway.block;

import java.util.ArrayList;
import java.util.List;

import it.unimi.dsi.fastutil.ints.IntList;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.Level;

/**
 * Victory fireworks around the return portal after the boss dies (Lonzi: "nech pri zabití bossa
 * vyletujú random rakety okolo portálu"). A short show: one rocket every few ticks for ~10 seconds,
 * random spots in a ring around the portal, random colors/shapes. Ticked from END_SERVER_TICK; plain
 * in-memory state (a show interrupted by a server restart just stops - it's only decoration).
 */
public class VictoryFireworks {
	private static final int SHOW_TICKS = 20 * 10;
	private static final int TICKS_BETWEEN_ROCKETS = 4;
	private static final int RING_MIN_RADIUS = 4;
	private static final int RING_MAX_RADIUS = 9;

	// Sculk/Warden palette plus a few bright party colors.
	private static final int[] COLORS = { 0x29DFEB, 0x0F5A66, 0xFFFFFF, 0x8A2BE2, 0xFFD700, 0xFF5577, 0x55FF88 };
	private static final FireworkExplosion.Shape[] SHAPES = FireworkExplosion.Shape.values();

	private static final List<Show> SHOWS = new ArrayList<>();

	private record Show(ResourceKey<Level> dimension, BlockPos center, int[] ticksLeft) {
	}

	private VictoryFireworks() {
	}


	// 12-28: a new server (or another singleplayer world) starts with nothing left over from the last one.
	public static void reset() {
		SHOWS.clear();
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(VictoryFireworks::tick);
	}

	public static void start(final ServerLevel level, final BlockPos center) {
		SHOWS.add(new Show(level.dimension(), center, new int[] { SHOW_TICKS }));
	}

	private static void tick(final MinecraftServer server) {
		SHOWS.removeIf(show -> {
			ServerLevel level = server.getLevel(show.dimension());
			int left = --show.ticksLeft()[0];
			if (level != null && left % TICKS_BETWEEN_ROCKETS == 0) {
				launchRocket(level, show.center());
			}
			return level == null || left <= 0;
		});
	}

	private static void launchRocket(final ServerLevel level, final BlockPos center) {
		RandomSource random = level.getRandom();
		double angle = random.nextDouble() * Math.PI * 2.0;
		double radius = RING_MIN_RADIUS + random.nextDouble() * (RING_MAX_RADIUS - RING_MIN_RADIUS);
		int x = center.getX() + (int) Math.round(Math.cos(angle) * radius);
		int z = center.getZ() + (int) Math.round(Math.sin(angle) * radius);
		int y = PocketDimensionSetup.surfaceY(level, x, z);

		ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
		rocket.set(DataComponents.FIREWORKS, new Fireworks(1 + random.nextInt(2), List.of(randomExplosion(random))));
		level.addFreshEntity(new FireworkRocketEntity(level, x + 0.5, y, z + 0.5, rocket));
	}

	private static FireworkExplosion randomExplosion(final RandomSource random) {
		IntList colors = IntList.of(COLORS[random.nextInt(COLORS.length)], COLORS[random.nextInt(COLORS.length)]);
		IntList fade = IntList.of(COLORS[random.nextInt(COLORS.length)]);
		return new FireworkExplosion(SHAPES[random.nextInt(SHAPES.length)], colors, fade, random.nextBoolean(), random.nextBoolean());
	}
}
