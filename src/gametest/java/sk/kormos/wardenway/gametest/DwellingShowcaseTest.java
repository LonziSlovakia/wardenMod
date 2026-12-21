package sk.kormos.wardenway.gametest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import com.mojang.datafixers.util.Pair;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.block.ModDimensions;
import sk.kormos.wardenway.block.PocketDimensionSetup;

/**
 * 12-15: the underground dwellings (tools/worldgen/gen_dwellings.py) side by side in the Sculk Realm - one row per entrance
 * (hatch, stairs, iron_door, piston_door), 3 layouts each - so Lonzi can walk around them. Checks that every row's chest rolls
 * rotten flesh, that layout 0 has its painting, that layout 1 has the vault (12-20: a painting over the way in, a fully armored
 * stand under the room) and that the doors open (iron door button, both piston door levers, trapdoor).
 * Then saves the world and copies it to run/saves/WardenHeart - domceky (open it with gradlew runClient).
 * Only when asked: gradlew runClientGameTest -Ptests=dwellings
 */
public class DwellingShowcaseTest implements FabricClientGameTest {
	private static final String IN_REALM = "execute in wardenheart:sculk_realm run ";
	private static final String[] ENTRANCES = { "hatch", "stairs", "iron_door", "piston_door" };
	private static final int X0 = 300;
	private static final int Z0 = 300;
	private static final int COLUMN = 12;     // x distance between dwellings of one row
	private static final int ROW = 22;        // z distance between rows (stair dwellings are 14 long)
	private static final int GROUND = 5;      // the ground's top block above the room's floor (gen_dwellings.GROUND)
	private static final int BASE = 4;        // template y of the room's floor - the vault is under it (gen_dwellings.BASE)
	private static final int TRENCH = 7;      // stair entrances: room starts 7 blocks into the template (gen_dwellings.TRENCH)
	private static final int CUTAWAY_X = X0 + 60; // the same grid once more without ceilings, for the pictures from above
	private static final String WORLD_NAME = "WardenHeart - domceky";

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!TestFilter.asked("dwellings")) {
			return;
		}
		// Structures on (normal worlds have them on): the natural dwellings are checked too and the copied world has them around.
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setGenerateStructures(true)).create()) {
			world.getConnection().waitForChunksRender();
			cmd(world, "gamemode creative @a");
			cmd(world, "effect give @a minecraft:night_vision infinite 0 true");
			world.getServer().runOnServer(server -> PocketDimensionSetup.ensureSetup(server.getLevel(ModDimensions.POCKET)));
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});

			// Flat building site so the three of a kind stand side by side at the same height.
			cmd(world, IN_REALM + String.format("tp @a %d 90 %d", X0 + 18, Z0 + 40));
			context.waitTicks(40);
			world.getConnection().waitForChunksRender();
			int ground = world.getServer().computeOnServer(server ->
					PocketDimensionSetup.surfaceY(server.getLevel(ModDimensions.POCKET), X0 + 18, Z0 + 40)) - 1;
			int x1 = X0 - 4;
			int x2 = CUTAWAY_X + 2 * COLUMN + 10;
			int z1 = Z0 - 4;
			int z2 = Z0 + 3 * ROW + 18;
			for (int y = ground - 8; y <= ground + 13; y++) {
				String block = y < ground ? "deepslate" : y == ground ? "sculk" : "air";
				cmd(world, IN_REALM + fmt("fill %d %d %d %d %d %d minecraft:%s", x1, y, z1, x2, y, z2, block));
			}
			for (int grid : new int[] { X0, CUTAWAY_X }) {
				for (int row = 0; row < ENTRANCES.length; row++) {
					for (int k = 0; k < 3; k++) {
						cmd(world, IN_REALM + fmt("place template wardenheart:sculk_dwelling/%s_%d %d %d %d",
								ENTRANCES[row], k, grid + k * COLUMN, ground - GROUND - BASE, Z0 + row * ROW));
					}
					cmd(world, IN_REALM + fmt("setblock %d %d %d minecraft:oak_sign[rotation=4]{front_text:{messages:[\"%s\",\"\",\"\",\"\"]}}",
							grid - 3, ground + 1, Z0 + row * ROW + 3, ENTRANCES[row]));
				}
			}
			context.waitTicks(20);
			// Cutaway copy: everything from the ceilings up removed.
			for (int y = ground - GROUND + 3; y <= ground + 3; y++) {
				cmd(world, IN_REALM + fmt("fill %d %d %d %d %d %d minecraft:air", CUTAWAY_X - 1, y, z1 + 3, x2, y, z2));
			}

			for (int row = 0; row < ENTRANCES.length; row++) {
				int zRoom = Z0 + row * ROW + (row == 0 ? 0 : TRENCH);
				checkLoot(world, ENTRANCES[row], X0, ground - GROUND, zRoom);
			}
			java.util.List<String> hung = world.getServer().computeOnServer(server -> server.getLevel(ModDimensions.POCKET)
					.getEntitiesOfClass(Painting.class, new AABB(x1, ground - 10, z1, X0 + 3 * COLUMN, ground + 10, z2)).stream()
					.map(p -> p.getPos().toShortString() + " " + p.getDirection() + " " + p.getVariant().getRegisteredName()).toList());
			int paintings = hung.size();
			check(paintings >= 2 * ENTRANCES.length, "layouts 0 and 1 (vault) of every entrance have their paintings (" + paintings + ")");
			// 12-20 (3rd round) Lonzi's vault painting was gone: a hanging entity checks every 100 ticks that it still fits - wait for it
			context.waitTicks(220);
			java.util.List<String> left = world.getServer().computeOnServer(server -> server.getLevel(ModDimensions.POCKET)
					.getEntitiesOfClass(Painting.class, new AABB(x1, ground - 10, z1, X0 + 3 * COLUMN, ground + 10, z2)).stream()
					.map(p -> p.getPos().toShortString() + " " + p.getDirection() + " " + p.getVariant().getRegisteredName()).toList());
			check(left.size() == paintings, "after 11 s every painting still hangs (" + left.size() + " of " + paintings + "), fell: "
					+ hung.stream().filter(h -> !left.contains(h)).toList());
			int stands = world.getServer().computeOnServer(server -> server.getLevel(ModDimensions.POCKET)
					.getEntitiesOfClass(ArmorStand.class, new AABB(x1, ground - 10, z1, X0 + 3 * COLUMN, ground + 10, z2)).size());
			check(stands >= ENTRANCES.length + 4, "armor stands are common now: " + stands + " in " + ENTRANCES.length * 3 + " dwellings (" + ENTRANCES.length + " of them in vaults)");
			vaults(world, ground, x1, z1, z2);
			// the hatch row's vault (layout 1) from its east end: the row of chests, the stand, the remains
			shot(context, world, "dwelling_7_vault_inside", fmt("tp @a %.1f %d %.1f 105 12", X0 + COLUMN + 6.3, ground - GROUND - 3, Z0 + 3.5));

			for (int row = 0; row < ENTRANCES.length; row++) {
				int zRow = Z0 + row * ROW;
				int zRoom = zRow + (row == 0 ? 0 : TRENCH);
				shot(context, world, "dwelling_" + (row + 1) + "a_" + ENTRANCES[row] + "_outside",
						fmt("tp @a %d %d %d 0 30", X0 + 15, ground + 6, zRow - 6));
				for (int k = 0; k < 3; k++) {
					shot(context, world, "dwelling_" + (row + 1) + "c_" + ENTRANCES[row] + "_from_above_" + k,
							fmt("tp @a %d %d %d 0 54", CUTAWAY_X + k * COLUMN + 3, ground + 12, zRoom - 2));
				}
				for (int k = 0; k < 3; k++) {
					shot(context, world, "dwelling_" + (row + 1) + "b_" + ENTRANCES[row] + "_inside_" + k,
							fmt("tp @a %.1f %d %.1f 180 15", X0 + k * COLUMN + 3.5, ground - GROUND + 1, zRoom + 5.4));
				}
			}

			doors(context, world, ground);
			walkOut(context, world, ground, 1);   // stairs (the door opened here)
			walkOut(context, world, ground, 3);   // piston door (open since doors())
			natural(context, world);

			// Leave the player looking at the rows, save, and hand the world over.
			cmd(world, IN_REALM + fmt("tp @a %d %d %d -45 30", X0 - 10, ground + 8, Z0 - 10));
			cmd(world, "save-all flush");
			context.waitTicks(40);
			world.getServer().runOnServer(server -> copyWorld(server.getWorldPath(LevelResource.ROOT)));
		}
	}

	// Rolls the chest of the first dwelling of a row and checks the leftovers.
	private static void checkLoot(final TestSingleplayerContext world, final String entrance, final int x, final int y, final int zRoom) {
		List<String> items = world.getServer().computeOnServer(server -> {
			ServerLevel realm = server.getLevel(ModDimensions.POCKET);
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			List<String> found = new ArrayList<>();
			for (BlockPos pos : BlockPos.betweenClosed(x, y + 1, zRoom, x + 6, y + 1, zRoom + 6)) {
				if (realm.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity box && realm.getBlockState(pos).is(Blocks.CHEST)) {
					box.unpackLootTable(player);
					for (int i = 0; i < box.getContainerSize(); i++) {
						ItemStack stack = box.getItem(i);
						if (!stack.isEmpty()) {
							found.add(stack.getCount() + "x " + stack.getItem());
						}
					}
				}
			}
			return found;
		});
		System.out.println("[wardenheart-test] dwelling " + entrance + " chest: " + items);
		check(items.stream().anyMatch(line -> line.contains("rotten_flesh")), entrance + " chest has rotten flesh");
	}

	// Layout 1 of every row has the vault: a 1x2 painting on the east wall over the doorway of signs, and under the room a stand
	// in a full set of armor.
	private static void vaults(final TestSingleplayerContext world, final int ground, final int x1, final int z1, final int z2) {
		int floor = ground - GROUND;
		int[] found = world.getServer().computeOnServer(server -> {
			ServerLevel realm = server.getLevel(ModDimensions.POCKET);
			int full = 0;
			for (ArmorStand stand : realm.getEntitiesOfClass(ArmorStand.class, new AABB(x1, floor - 5, z1, CUTAWAY_X - 4, floor, z2))) {
				boolean all = true;
				for (EquipmentSlot slot : new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET }) {
					all &= !stand.getItemBySlot(slot).isEmpty();
				}
				full += all ? 1 : 0;
			}
			int tall = 0;
			int overSigns = 0;
			for (Painting painting : realm.getEntitiesOfClass(Painting.class, new AABB(x1, floor, z1, CUTAWAY_X - 4, floor + 3, z2))) {
				boolean isTall = painting.getVariant().value().height() == 2;
				tall += isTall ? 1 : 0;
				overSigns += isTall && realm.getBlockState(painting.getPos().relative(painting.getDirection().getOpposite()))
						.getBlock() instanceof net.minecraft.world.level.block.SignBlock ? 1 : 0;
			}
			int chests = 0;
			for (int x = x1; x < CUTAWAY_X - 4; x++) {
				for (int z = z1; z < z2; z++) {
					chests += realm.getBlockEntity(new net.minecraft.core.BlockPos(x, floor - 3, z)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity ? 1 : 0;
				}
			}
			return new int[] { full, overSigns, tall, chests };
		});
		System.out.println("[wardenheart-test] vaults: " + found[0] + " fully armored stands, " + found[2] + " tall paintings in all rooms");
		check(found[0] == ENTRANCES.length, "every vault has its fully armored stand (" + found[0] + ")");
		check(found[1] == ENTRANCES.length && found[2] > 2 * ENTRANCES.length, "every vault's way in is hidden behind a tall painting (" + found[1]
				+ "), and tall paintings are common in other rooms too (" + found[2] + " in all)");
		check(found[3] == 6 * ENTRANCES.length, "every vault has 6 chests (" + found[3] + ")");
	}

	// Uses the trapdoor, the iron door's outside button and the piston door's lever like a player would.
	private static void doors(final ClientGameTestContext context, final TestSingleplayerContext world, final int ground) {
		int y = ground - GROUND;
		BlockPos hatch = new BlockPos(X0 + 3, y + GROUND, Z0 + 1);
		BlockPos ironButton = new BlockPos(X0 + 3, y + 2, Z0 + 2 * ROW + TRENCH - 1);
		BlockPos ironDoor = new BlockPos(X0 + 3, y + 1, Z0 + 2 * ROW + TRENCH);
		BlockPos lever = new BlockPos(X0 + 2, y + 2, Z0 + 3 * ROW + TRENCH - 1);
		BlockPos pistonDoor = new BlockPos(X0 + 3, y + 1, Z0 + 3 * ROW + TRENCH);
		world.getServer().runOnServer(server -> {
			ServerLevel realm = server.getLevel(ModDimensions.POCKET);
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			for (BlockPos pos : List.of(hatch, ironButton, lever)) {
				BlockState state = realm.getBlockState(pos);
				state.useWithoutItem(realm, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
			}
		});
		context.waitTicks(6);
		boolean[] open = world.getServer().computeOnServer(server -> {
			ServerLevel realm = server.getLevel(ModDimensions.POCKET);
			return new boolean[] {
				realm.getBlockState(hatch).getValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN),
				realm.getBlockState(ironDoor).getValue(DoorBlock.OPEN),
				realm.getBlockState(pistonDoor).isAir() && realm.getBlockState(pistonDoor.above()).isAir()
			};
		});
		check(open[0], "hatch trapdoor opens");
		check(open[1], "iron door opens with the outside button");
		check(open[2], "piston door opens with the lever (both blocks pulled away)");
		// 12-20 Lonzi: a lever inside too - flipping it closes the door again
		BlockPos insideLever = new BlockPos(X0 + 1, y + 2, Z0 + 3 * ROW + TRENCH + 1);
		world.getServer().runOnServer(server -> {
			ServerLevel realm = server.getLevel(ModDimensions.POCKET);
			realm.getBlockState(insideLever).useWithoutItem(realm, server.getPlayerList().getPlayers().getFirst(),
					new BlockHitResult(Vec3.atCenterOf(insideLever), Direction.UP, insideLever, false));
		});
		context.waitTicks(6);
		boolean closed = world.getServer().computeOnServer(server -> !server.getLevel(ModDimensions.POCKET).getBlockState(pistonDoor).isAir());
		check(closed, "piston door closes again with the lever inside");
		world.getServer().runOnServer(server -> {   // and open again for walkOut
			ServerLevel realm = server.getLevel(ModDimensions.POCKET);
			realm.getBlockState(insideLever).useWithoutItem(realm, server.getPlayerList().getPlayers().getFirst(),
					new BlockHitResult(Vec3.atCenterOf(insideLever), Direction.UP, insideLever, false));
		});
		context.waitTicks(6);
		shot(context, world, "dwelling_5_doors_open", fmt("tp @a %d %d %d 0 50", X0 + 3, y + 8, Z0 + 3 * ROW + 1));
	}

	// Lonzi 12-15: the way out must be walkable - a ceiling over the landing used to stop the player's head. So really walk it:
	// survival, from the middle of the room hold W (north) through the door, up the stairs and out onto the ground.
	private static void walkOut(final ClientGameTestContext context, final TestSingleplayerContext world, final int ground, final int row) {
		int y = ground - GROUND;
		int zRoom = Z0 + row * ROW + TRENCH;
		BlockPos door = new BlockPos(X0 + 3, y + 1, zRoom);
		world.getServer().runOnServer(server -> {
			ServerLevel realm = server.getLevel(ModDimensions.POCKET);
			BlockState state = realm.getBlockState(door);
			if (state.getBlock() instanceof DoorBlock && !state.getValue(DoorBlock.OPEN)) {
				state.useWithoutItem(realm, server.getPlayerList().getPlayers().getFirst(), new BlockHitResult(Vec3.atCenterOf(door), Direction.UP, door, false));
			}
		});
		cmd(world, "gamemode survival @a");
		cmd(world, IN_REALM + fmt("tp @a %.1f %d %.1f 180 0", X0 + 3.5, y + 1, zRoom + 2.5));
		context.waitTicks(10);
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(80);
		context.getInput().releaseKey(options -> options.keyUp);
		double[] at = context.computeOnClient(mc -> new double[] { mc.player.getY(), mc.player.getZ() });
		cmd(world, "gamemode creative @a");
		System.out.println("[wardenheart-test] walk out of " + ENTRANCES[row] + ": y " + fmt("%.1f", at[0]) + " (ground " + ground + "), z " + fmt("%.1f", at[1]) + " (stairs top " + (zRoom - TRENCH) + ")");
		check(at[0] >= ground + 0.9 && at[1] < zRoom - TRENCH, "walked out of the " + ENTRANCES[row] + " dwelling up the stairs");
	}

	// A dwelling the world generated itself: the room must be dug in under the ground (floor 4-8 blocks under the surface).
	private static void natural(final ClientGameTestContext context, final TestSingleplayerContext world) {
		BlockPos start = world.getServer().computeOnServer(server -> {
			ServerLevel realm = server.getLevel(ModDimensions.POCKET);
			Holder<Structure> structure = realm.registryAccess().lookupOrThrow(Registries.STRUCTURE)
					.getOrThrow(ResourceKey.create(Registries.STRUCTURE, WardenHeart.id("sculk_dwelling")));
			Pair<BlockPos, Holder<Structure>> found = realm.getChunkSource().getGenerator()
					.findNearestMapStructure(realm, HolderSet.direct(structure), new BlockPos(-700, 64, -700), 60, false);
			return found == null ? null : found.getFirst();
		});
		check(start != null, "the world generates dwellings by itself (locate)");
		cmd(world, IN_REALM + fmt("tp @a %d 120 %d", start.getX(), start.getZ()));
		context.waitTicks(40);
		world.getConnection().waitForChunksRender();
		int[] found = world.getServer().computeOnServer(server -> {
			ServerLevel realm = server.getLevel(ModDimensions.POCKET);
			for (BlockPos pos : BlockPos.betweenClosed(start.getX() - 20, 20, start.getZ() - 20, start.getX() + 36, 140, start.getZ() + 36)) {
				if (realm.getBlockState(pos).is(Blocks.CRAFTING_TABLE)) {
					return new int[] { pos.getX(), pos.getY(), pos.getZ(), PocketDimensionSetup.surfaceY(realm, pos.getX(), pos.getZ()) };
				}
			}
			return null;
		});
		check(found != null, "natural dwelling near " + start + " has its crafting table");
		int depth = found[3] - (found[1] - 1);
		System.out.println("[wardenheart-test] natural dwelling: table at " + found[0] + " " + found[1] + " " + found[2] + ", surface " + found[3]);
		// floor GROUND under the ground's top block -> surface (first air) GROUND + 1 above it; 12-20 the trapdoor stuck out at 5
		check(depth >= 6 && depth <= 7, "natural dwelling floor is dug in under the ground (" + depth + " blocks)");
		shot(context, world, "dwelling_6_natural_entrance", fmt("tp @a %d %d %d 0 50", found[0], found[3] + 9, found[2] - 9));
	}

	// Copies the test world to run/saves/WARDEN_NAME (replacing an older copy) so Lonzi can open it in gradlew runClient.
	private static void copyWorld(final Path from) {
		Path saves = Path.of(System.getProperty("user.dir")).resolve("../../../run/saves").normalize();
		Path to = saves.resolve(WORLD_NAME);
		try {
			if (Files.exists(to)) {
				try (Stream<Path> old = Files.walk(to)) {
					for (Path p : old.sorted(Comparator.reverseOrder()).toList()) {
						Files.delete(p);
					}
				}
			}
			try (Stream<Path> files = Files.walk(from)) {
				for (Path p : files.toList()) {
					if (p.getFileName().toString().equals("session.lock")) {
						continue;
					}
					Path target = to.resolve(from.relativize(p).toString());
					if (Files.isDirectory(p)) {
						Files.createDirectories(target);
					} else {
						Files.copy(p, target, StandardCopyOption.REPLACE_EXISTING);
					}
				}
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		System.out.println("[wardenheart-test] OK: world copied to " + to);
	}

	// Commands need a dot in decimals - String.format with the Slovak locale writes a comma.
	private static String fmt(final String format, final Object... args) {
		return String.format(Locale.ROOT, format, args);
	}

	private static void shot(final ClientGameTestContext context, final TestSingleplayerContext world, final String name, final String tp) {
		cmd(world, IN_REALM + tp);
		context.waitTicks(10);
		world.getConnection().waitForChunksRender();
		context.waitTicks(10);
		context.takeScreenshot(name);
	}

	private static void cmd(final TestSingleplayerContext world, final String command) {
		world.getServer().runCommand(command);
	}

	private static void check(final boolean ok, final String message) {
		if (!ok) {
			throw new AssertionError(message);
		}
		System.out.println("[wardenheart-test] OK: " + message);
	}
}
