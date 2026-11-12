package sk.kormos.wardenway.gametest;

import java.util.ArrayList;
import java.util.List;

import com.mojang.datafixers.util.Pair;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.structure.Structure;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.block.ModDimensions;
import sk.kormos.wardenway.block.PocketDimensionBoss;
import sk.kormos.wardenway.block.PocketDimensionSetup;
import sk.kormos.wardenway.item.GuideBook;

/**
 * v1.1 "photo studio" for the Sculk Realm: portal pad, arena, open terrain, a Sculk Tower (+ its chest
 * loot, asserted), a boss phase with its mob wave, the victory fireworks and the guide book's recipe
 * pictures. Screenshots go to build/run/clientGameTest/screenshots (prefix realm_). Night vision on so
 * the dark dimension is visible at all.
 */
public class SculkRealmTest implements FabricClientGameTest {
	private static final String IN_REALM = "execute in wardenheart:sculk_realm run ";

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!TestFilter.on("SculkRealmTest", "rosite", "colossusRemains")) {
			return; // not picked with -Ptests=...
		}
		// Consistent test settings turn "Generate Structures" off - the towers need it on (normal worlds have it on).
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

			int[] peak = heightSurvey(world);
			shot(context, world, "realm_3c_highest_hill", String.format("tp @a %d %d %d -90 20", peak[0] - 45, peak[1] + 12, peak[2]));
			shot(context, world, "realm_1_portal_pad", "tp @a 0.5 64 4.5 180 15");
			shot(context, world, "realm_2_arena_from_above", "tp @a 0.5 95 55 180 35");
			shot(context, world, "realm_3_terrain_a", "tp @a 260 110 260 45 20");
			shot(context, world, "realm_4_terrain_b", "tp @a -400 100 120 -60 15");
			towerShots(context, world);
			V12FeaturesTest.rositeVein(world);
			V12FeaturesTest.colossusRemains(context, world);
			bossShots(context, world);
			clawReach(context, world);
			bookShots(context, world);
		}
	}

	// Hidden bonus: 1 Claw = 3x reach, Claw in both hands = 6x (survival 13.5 / 27 blocks); dropping one goes back to 3x.
	private static void clawReach(final ClientGameTestContext context, final TestSingleplayerContext world) {
		boolean lodestone = world.getServer().computeOnServer(server -> server.getLevel(ModDimensions.POCKET)
				.getBlockState(new BlockPos(2, 64, -6)).is(net.minecraft.world.level.block.Blocks.LODESTONE));
		check(lodestone, "lodestone next to the return portal");

		cmd(world, "clear @a");
		cmd(world, "item replace entity @a weapon.mainhand with wardenheart:claw");
		context.waitTicks(3);
		double one = blockReach(world);
		cmd(world, "item replace entity @a weapon.offhand with wardenheart:claw");
		context.waitTicks(3);
		double two = blockReach(world);
		cmd(world, "item replace entity @a weapon.offhand with minecraft:air");
		context.waitTicks(3);
		double back = blockReach(world);
		cmd(world, "clear @a");
		context.waitTicks(3);
		double none = blockReach(world);
		// Ratios, not absolute numbers: the test player is in creative (base 5.0 instead of survival 4.5).
		check(Math.abs(one - 3 * none) < 0.01 && Math.abs(two - 6 * none) < 0.01 && Math.abs(back - 3 * none) < 0.01,
				"claw block reach one=" + one + " two=" + two + " back=" + back + " none=" + none);
	}

	private static double blockReach(final TestSingleplayerContext world) {
		return world.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().getFirst()
				.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_INTERACTION_RANGE));
	}

	// Terrain heights from the noise alone (no chunk generation): histogram over a 1280x1280 area.
	// Returns the highest column {x, y, z} for a hill screenshot.
	private static int[] heightSurvey(final TestSingleplayerContext world) {
		return world.getServer().computeOnServer(server -> {
			int[] peak = { 0, 0, 0 };
			ServerLevel realm = server.getLevel(ModDimensions.POCKET);
			var generator = realm.getChunkSource().getGenerator();
			java.util.TreeMap<Integer, Integer> histogram = new java.util.TreeMap<>();
			for (int x = -640; x < 640; x += 16) {
				for (int z = -640; z < 640; z += 16) {
					int y = generator.getBaseHeight(x, z, net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, realm, realm.getChunkSource().randomState());
					histogram.merge(y / 4 * 4, 1, Integer::sum);
					if (y > peak[1]) {
						peak[0] = x;
						peak[1] = y;
						peak[2] = z;
					}
				}
			}
			System.out.println("[wardenheart-test] height histogram (y bucket of 4 -> columns): " + histogram);
			return peak;
		});
	}

	private static void towerShots(final ClientGameTestContext context, final TestSingleplayerContext world) {
		BlockPos tower = world.getServer().computeOnServer(server -> {
			ServerLevel realm = server.getLevel(ModDimensions.POCKET);
			Holder<Structure> structure = realm.registryAccess().lookupOrThrow(Registries.STRUCTURE)
					.getOrThrow(ResourceKey.create(Registries.STRUCTURE, WardenHeart.id("sculk_tower")));
			Pair<BlockPos, Holder<Structure>> found = realm.getChunkSource().getGenerator()
					.findNearestMapStructure(realm, HolderSet.direct(structure), BlockPos.ZERO, 100, false);
			return found == null ? null : found.getFirst();
		});
		if (tower == null) {
			world.getServer().runOnServer(server -> {
				ServerLevel realm = server.getLevel(ModDimensions.POCKET);
				System.out.println("[wardenheart-test] DIAG template: " + server.getStructureManager().get(WardenHeart.id("sculk_tower/tower"))
						.map(t -> t.getSize().toString()).orElse("MISSING"));
				Holder<Structure> structure = realm.registryAccess().lookupOrThrow(Registries.STRUCTURE)
						.getOrThrow(ResourceKey.create(Registries.STRUCTURE, WardenHeart.id("sculk_tower")));
				System.out.println("[wardenheart-test] DIAG structure biomes: " + structure.value().biomes().size()
						+ " " + structure.value().biomes().stream().map(h -> h.getRegisteredName()).toList());
				System.out.println("[wardenheart-test] DIAG biome at 300,300: " + realm.getBiome(new BlockPos(300, 64, 300)).getRegisteredName());
				System.out.println("[wardenheart-test] DIAG possible biomes: " + realm.getChunkSource().getGenerator().getBiomeSource().possibleBiomes()
						.stream().map(h -> h.getRegisteredName()).toList());
				System.out.println("[wardenheart-test] DIAG placements: " + realm.getChunkSource().getGeneratorState().getPlacementsForStructure(structure));
				var placement = (net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement)
						realm.getChunkSource().getGeneratorState().getPlacementsForStructure(structure).getFirst();
				for (int r = 0; r < 4; r++) {
					net.minecraft.world.level.ChunkPos cp = placement.getPotentialStructureChunk(realm.getSeed(), r, r);
					try {
						var ctx = new Structure.GenerationContext(realm.registryAccess(), realm.getChunkSource().getGenerator(),
								realm.getChunkSource().getGenerator().getBiomeSource(), realm.getChunkSource().randomState(),
								server.getStructureManager(), realm.getSeed(), cp, realm, b -> true);
						System.out.println("[wardenheart-test] DIAG chunk " + cp + " -> " + structure.value().findValidGenerationPoint(ctx)
								.map(stub -> stub.position().toString()).orElse("EMPTY"));
					} catch (Throwable t) {
						System.out.println("[wardenheart-test] DIAG chunk " + cp + " threw " + t);
						t.printStackTrace(System.out);
					}
				}
			});
		}
		check(tower != null, "a sculk tower exists within 100 chunks of 0,0");
		System.out.println("[wardenheart-test] nearest tower at " + tower);

		// Load the chunk, then find the real tower (structure start is the chunk corner, tower ~ there).
		int x = tower.getX();
		int z = tower.getZ();
		shot(context, world, "realm_5_tower_outside", String.format("tp @a %d 82 %d -45 12", x - 24, z - 24));
		BlockPos chest = world.getServer().computeOnServer(server -> findChest(server.getLevel(ModDimensions.POCKET), x, z));
		check(chest != null, "tower has a chest");
		List<String> loot = world.getServer().computeOnServer(server -> {
			ServerLevel realm = server.getLevel(ModDimensions.POCKET);
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			ChestBlockEntity be = (ChestBlockEntity) realm.getBlockEntity(chest);
			be.unpackLootTable(player);
			List<String> items = new ArrayList<>();
			for (int i = 0; i < be.getContainerSize(); i++) {
				ItemStack stack = be.getItem(i);
				if (!stack.isEmpty()) {
					items.add(stack.getCount() + "x " + stack.getItem() + " " + stack.getComponentsPatch());
				}
			}
			return items;
		});
		loot.forEach(line -> System.out.println("[wardenheart-test] tower loot: " + line));
		check(loot.stream().anyMatch(line -> line.contains("echo_shard")), "tower chest has echo shards");
		shot(context, world, "realm_6_tower_top_room", String.format("tp @a %d %d %d 0 30", chest.getX(), chest.getY(), chest.getZ() - 3));
		cmd(world, "setblock " + chest.getX() + " " + (chest.getY() + 1) + " " + chest.getZ() + " air");
	}

	// Scans the area around the structure start for the tower's chest.
	private static BlockPos findChest(final ServerLevel realm, final int x, final int z) {
		for (int dx = -8; dx <= 24; dx++) {
			for (int dz = -8; dz <= 24; dz++) {
				for (int y = 60; y < 120; y++) {
					BlockPos pos = new BlockPos(x + dx, y, z + dz);
					if (realm.getBlockEntity(pos) instanceof ChestBlockEntity) {
						return pos;
					}
				}
			}
		}
		return null;
	}

	// HOE phase (biggest wave: 2 zombies, 2 skeletons, spider), then kill the boss -> fireworks at the portal.
	private static void bossShots(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, IN_REALM + "tp @a 0.5 64 30 180 10");
		context.waitTicks(20);
		world.getServer().runOnServer(server -> {
			ServerLevel realm = server.getLevel(ModDimensions.POCKET);
			if (realm.getEntity(PocketDimensionBoss.getBossId()) instanceof net.minecraft.world.entity.Mob warden) {
				PocketDimensionBoss.startPhase(realm, PocketDimensionBoss.Phase.HOE, warden);
			}
		});
		context.waitTicks(10);
		int mobs = world.getServer().computeOnServer(server -> server.getLevel(ModDimensions.POCKET)
				.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(net.minecraft.world.entity.monster.Monster.class),
						e -> true).size());
		check(mobs >= 5, "HOE wave spawned 5 mobs (found " + mobs + ")");
		context.waitTicks(10);
		context.takeScreenshot("realm_7_hoe_phase_wave");

		world.getServer().runOnServer(server -> {
			ServerLevel realm = server.getLevel(ModDimensions.POCKET);
			if (realm.getEntity(PocketDimensionBoss.getBossId()) instanceof net.minecraft.world.entity.Mob warden) {
				// kill() is blocked while phase blocks stand (boss is immune) - go straight to the victory path.
				PocketDimensionBoss.onBossDefeated(realm, warden);
				warden.discard();
			}
		});
		cmd(world, IN_REALM + "tp @a 0.5 66 12 180 -25");
		context.waitTicks(45);
		context.takeScreenshot("realm_8_victory_fireworks");
		context.waitTicks(25);
		context.takeScreenshot("realm_9_victory_fireworks_b");
	}

	// Opens the guide book on a few recipe pages.
	private static void bookShots(final ClientGameTestContext context, final TestSingleplayerContext world) {
		ItemStack book = GuideBook.createBookStack();
		int[] pages = { 42 };
		for (int page : pages) {
			BookViewScreen[] screen = new BookViewScreen[1];
			context.setScreen(() -> screen[0] = new BookViewScreen(BookViewScreen.BookAccess.fromItem(book)));
			context.runOnClient(mc -> screen[0].setPage(page));
			context.waitTicks(5);
			context.takeScreenshot("realm_book_page_" + page);
		}
		context.setScreen(() -> null);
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
