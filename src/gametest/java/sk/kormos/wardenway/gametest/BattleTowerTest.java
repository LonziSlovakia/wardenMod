package sk.kormos.wardenway.gametest;

import java.util.Locale;

import com.mojang.datafixers.util.Pair;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.entity.SculkTyrant;
import sk.kormos.wardenway.entity.SoulFireball;
import sk.kormos.wardenway.block.ModDimensions;

/**
 * 12-15: the Battle Tower (tools/worldgen/gen_battle_tower.py) and its boss, the Sculk Tyrant.
 * Template in a flat world: 5 trial spawners, 2 vaults, 5 chests, the boss asleep on the arena; screenshots outside, inside, the
 * arena, the boss up close. Then a fight: it wakes up, throws soul fireballs, hurts the player - and no block of the tower breaks.
 * Its loot (a Totem always), and the tower generating by itself in the Sculk Realm. Screenshots warden_battle_tower_*.
 * Only when asked: gradlew runClientGameTest -Ptests=battleTower
 */
public class BattleTowerTest implements FabricClientGameTest {
	private static final int X = 0;
	private static final int Y = -61;     // template origin: its floor replaces the grass of the flat world
	private static final int Z = 0;
	private static final int ARENA_Y = Y + 36;    // 12-20: the 6-floor tower (70 % of them); 7 and 8 floors are 6 and 12 higher
	private static final String IN_REALM = "execute in wardenheart:sculk_realm run ";

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!TestFilter.asked("battleTower")) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(settings -> settings.setGenerateStructures(true)).create()) {
			world.getConnection().waitForChunksRender();
			cmd(world, "gamemode spectator @a");
			cmd(world, "difficulty normal");
			cmd(world, "time set noon");
			cmd(world, "gamerule advance_time false");
			cmd(world, "tp @a 7 -40 40");
			context.waitTicks(10);
			cmd(world, String.format(Locale.ROOT, "place template wardenheart:battle_tower/tower_6_2 %d %d %d", X, Y, Z));
			context.waitTicks(20);
			world.getConnection().waitForChunksRender();
			template(world);
			showcase(context, world);
			fight(context, world);
			loot(context, world);
			natural(context, world);
		}
	}

	private static void template(final TestSingleplayerContext world) {
		int[] counts = world.getServer().computeOnServer(server -> new int[] { count(server, Blocks.TRIAL_SPAWNER), count(server, Blocks.VAULT),
				count(server, Blocks.CHEST), count(server, Blocks.DECORATED_POT), tyrants(server).length, tyrants(server).length == 1 && !tyrants(server)[0].isAwake() ? 1 : 0 });
		log("spawners " + counts[0] + ", vaults " + counts[1] + ", chests " + counts[2] + ", pots " + counts[3] + ", tyrants " + counts[4]);
		int ominous = world.getServer().computeOnServer(server -> {
			int n = 0;
			for (BlockPos pos : BlockPos.betweenClosed(X, ARENA_Y + 1, Z, X + 16, ARENA_Y + 1, Z + 16)) {
				BlockState state = server.overworld().getBlockState(pos);
				n += state.is(Blocks.VAULT) && state.getValue(net.minecraft.world.level.block.VaultBlock.OMINOUS) ? 1 : 0;
			}
			return n;
		});
		check(counts[0] == 6 && counts[1] == 5 && ominous == 1 && counts[2] == 6 && counts[3] == 12,
				"the 6-floor tower has 6 trial spawners, 5 vaults on the roof (" + ominous + " ominous), 6 chests, 12 pots");
		check(counts[4] == 1 && counts[5] == 1, "one Sculk Tyrant sleeps on the arena");
	}

	private static void showcase(final ClientGameTestContext context, final TestSingleplayerContext world) {
		context.runOnClient(mc -> {
			if (!mc.gui.hud.isHidden()) {
				mc.gui.hud.toggle();
			}
		});
		shot(context, world, "warden_battle_tower_1_outside", "tp @a 32 -40 36 141 4");
		// 12-21 Lonzi: the top floor has 3x3 windows on all four sides, the stairs' one too (east) - seen level with it, not from below
		shot(context, world, "warden_battle_tower_1b_top_east", "tp @a 21.5 -29.6 8.5 90 0");
		shot(context, world, "warden_battle_tower_1c_top_south", "tp @a 8.5 -29.6 21.5 180 0");
		shot(context, world, "warden_battle_tower_2_floor", "tp @a 4.5 -58.4 10.5 -135 18");
		shot(context, world, "warden_battle_tower_3_stairs", "tp @a 5 -57.6 6 -100 -5");
		shot(context, world, "warden_battle_tower_4_arena", "tp @a 1.5 -21.5 13.5 -135 22");
		cmd(world, "summon wardenheart:sculk_tyrant 7.5 -60 30.5 {NoAI:1b,Awake:1b,Rotation:[0f,0f]}");
		shot(context, world, "warden_battle_tower_5_tyrant", "tp @a 9.5 -58.2 36.5 160 8");
		cmd(world, "time set midnight");
		shot(context, world, "warden_battle_tower_6_tyrant_night", "tp @a 9.5 -58.2 36.5 160 8");
		shot(context, world, "warden_battle_tower_7_outside_night", "tp @a 32 -40 36 141 4");
		cmd(world, "kill @e[type=wardenheart:sculk_tyrant,x=7,y=-60,z=30,distance=..3]");
		cmd(world, "time set noon");
		context.runOnClient(mc -> mc.gui.hud.toggle());
	}

	// Survival with 200 hp on the arena: the boss must wake, throw fireballs, hurt the player - and break nothing.
	private static void fight(final ClientGameTestContext context, final TestSingleplayerContext world) {
		int blocksBefore = world.getServer().computeOnServer(BattleTowerTest::solidBlocks);
		cmd(world, "gamemode survival @a");
		cmd(world, "attribute @p minecraft:max_health base set 200");
		cmd(world, "effect give @a minecraft:instant_health 1 20 true");
		cmd(world, "effect give @a minecraft:saturation 60 5 true");
		String stand = String.format(Locale.ROOT, "tp @a 12.5 %d 7.5 facing entity @e[type=wardenheart:sculk_tyrant,limit=1] eyes", ARENA_Y + 1);
		cmd(world, stand);
		boolean fireball = false;
		boolean slamShot = false;
		boolean awake = false;
		float minHealth = 200.0F;
		for (int tick = 0; tick < 400; tick++) {
			context.waitTick();
			Object[] state = world.getServer().computeOnServer(server -> {
				SculkTyrant[] tyrants = tyrants(server);
				SculkTyrant boss = tyrants.length == 0 ? null : tyrants[0];
				boolean ball = !server.overworld().getEntities(EntityTypeTest.forClass(SoulFireball.class), e -> true).isEmpty();
				float health = server.getPlayerList().getPlayers().getFirst().getHealth();
				return new Object[] { boss != null && boss.isAwake(), ball, health, boss == null ? -1 : boss.getAction(), boss == null ? 0.0F : boss.getActionTime(0.0F) };
			});
			awake |= (Boolean) state[0];
			minHealth = Math.min(minHealth, (Float) state[2]);
			if (tick == 15) {
				context.takeScreenshot("warden_battle_tower_8_awake");
			}
			if ((Boolean) state[1] && !fireball) {
				fireball = true;
				context.waitTicks(3);
				context.takeScreenshot("warden_battle_tower_9_fireball");
			}
			if ((Integer) state[3] == SculkTyrant.SLAM && (Float) state[4] >= 13.0F && !slamShot) {
				slamShot = true;
				context.takeScreenshot("warden_battle_tower_10_slam");
			}
			if (tick % 40 == 39) {
				cmd(world, stand);
			}
		}
		// 12-20 Lonzi: after dying the boss bar stayed on the screen. Die, respawn: nobody gone may stay on the bar.
		// (the boss is kept from before: with the player dead its chunk may stop being looked up)
		SculkTyrant boss = world.getServer().computeOnServer(server -> tyrants(server)[0]);
		int barBefore = world.getServer().computeOnServer(server -> boss.bossBarPlayers().size());
		cmd(world, "kill @a");
		context.waitTicks(25);
		int deadOnBar = world.getServer().computeOnServer(server -> boss.bossBarPlayers().size());
		context.runOnClient(mc -> mc.player.respawn());
		context.waitTicks(40);
		int staleOnBar = world.getServer().computeOnServer(server -> (int) boss.bossBarPlayers().stream().filter(p -> p.isRemoved() || !p.isAlive()).count());
		cmd(world, stand);   // back next to the boss, so its chunk is loaded for the loot check
		context.waitTicks(10);
		log("boss bar: " + barBefore + " player(s) in the fight, " + deadOnBar + " after death, " + staleOnBar + " stale after respawn");
		check(barBefore == 1 && deadOnBar == 0 && staleOnBar == 0, "the boss bar is gone when the player dies (" + deadOnBar + " left) and no old player stays on it after respawn ("
				+ staleOnBar + ")");
		int blocksAfter = world.getServer().computeOnServer(BattleTowerTest::solidBlocks);
		log("fight: awake " + awake + ", fireball " + fireball + ", slam seen " + slamShot + ", player health min " + minHealth
				+ ", blocks " + blocksBefore + " -> " + blocksAfter);
		cmd(world, "gamemode spectator @a");
		check(awake, "the Sculk Tyrant wakes up when a survival player comes onto the arena");
		check(fireball, "it throws a soul fireball");
		check(minHealth < 195.0F, "it hurts the player");
		check(blocksAfter == blocksBefore, "the fight breaks no block (" + blocksBefore + " -> " + blocksAfter + ")");
	}

	private static void loot(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=minecraft:item]");
		cmd(world, "kill @e[type=wardenheart:sculk_tyrant]");
		context.waitTicks(30);
		boolean totem = world.getServer().computeOnServer(server -> !server.overworld().getEntities(EntityTypeTest.forClass(ItemEntity.class),
				e -> e.getItem().is(Items.TOTEM_OF_UNDYING)).isEmpty());
		boolean key = world.getServer().computeOnServer(server -> !server.overworld().getEntities(EntityTypeTest.forClass(ItemEntity.class),
				e -> e.getItem().is(Items.OMINOUS_TRIAL_KEY)).isEmpty());
		check(totem && key, "the Sculk Tyrant drops a Totem of Undying (" + totem + ") and the Ominous Trial Key for the roof (" + key + ")");
	}

	// The world places the tower by itself in the Sculk Realm, with the boss on top.
	private static void natural(final ClientGameTestContext context, final TestSingleplayerContext world) {
		BlockPos start = world.getServer().computeOnServer(server -> {
			ServerLevel realm = server.getLevel(ModDimensions.POCKET);
			Holder<Structure> structure = realm.registryAccess().lookupOrThrow(Registries.STRUCTURE)
					.getOrThrow(ResourceKey.create(Registries.STRUCTURE, WardenHeart.id("battle_tower")));
			Pair<BlockPos, Holder<Structure>> found = realm.getChunkSource().getGenerator()
					.findNearestMapStructure(realm, HolderSet.direct(structure), new BlockPos(600, 64, 600), 100, false);
			return found == null ? null : found.getFirst();
		});
		check(start != null, "the Sculk Realm generates Battle Towers by itself (locate)");
		log("natural tower near " + start.getX() + " " + start.getZ());
		cmd(world, IN_REALM + String.format(Locale.ROOT, "tp @a %d 130 %d", start.getX() + 30, start.getZ() + 30));
		cmd(world, "effect give @a minecraft:night_vision 600 0 true");
		context.waitTicks(80);
		world.getConnection().waitForChunksRender();
		int[] found = world.getServer().computeOnServer(server -> {
			ServerLevel realm = server.getLevel(ModDimensions.POCKET);
			int spawners = 0;
			for (BlockPos pos : BlockPos.betweenClosed(start.getX() - 40, 30, start.getZ() - 40, start.getX() + 40, 140, start.getZ() + 40)) {
				if (realm.getBlockState(pos).is(Blocks.TRIAL_SPAWNER)) {
					spawners++;
				}
			}
			int bosses = realm.getEntities(EntityTypeTest.forClass(SculkTyrant.class), new AABB(start.getX() - 48, 0, start.getZ() - 48, start.getX() + 48, 160, start.getZ() + 48), e -> true).size();
			return new int[] { spawners, bosses };
		});
		log("natural tower: spawners " + found[0] + ", tyrants " + found[1]);
		context.runOnClient(mc -> mc.gui.hud.toggle());
		cmd(world, IN_REALM + String.format(Locale.ROOT, "tp @a %d 105 %d facing %d 85 %d", start.getX() + 30, start.getZ() + 30, start.getX() + 8, start.getZ() + 8));
		context.waitTicks(30);
		world.getConnection().waitForChunksRender();
		context.takeScreenshot("warden_battle_tower_11_realm");
		check(found[0] >= 6 && found[0] <= 8 && found[1] == 1, "a generated tower has its 6-8 spawners (" + found[0] + ") and the boss");
	}

	private static SculkTyrant[] tyrants(final MinecraftServer server) {
		return server.overworld().getEntities(EntityTypeTest.forClass(SculkTyrant.class), e -> true).toArray(new SculkTyrant[0]);
	}

	private static int count(final MinecraftServer server, final Block block) {
		int n = 0;
		for (BlockPos pos : BlockPos.betweenClosed(X, Y, Z, X + 16, Y + 39, Z + 16)) {
			if (server.overworld().getBlockState(pos).is(block)) {
				n++;
			}
		}
		return n;
	}

	private static int solidBlocks(final MinecraftServer server) {
		int n = 0;
		for (BlockPos pos : BlockPos.betweenClosed(X, Y, Z, X + 16, Y + 33, Z + 16)) {
			if (!server.overworld().getBlockState(pos).isAir()) {
				n++;
			}
		}
		return n;
	}

	private static void shot(final ClientGameTestContext context, final TestSingleplayerContext world, final String name, final String tp) {
		cmd(world, tp);
		context.waitTicks(30);
		world.getConnection().waitForChunksRender();
		context.takeScreenshot(name);
	}

	private static void cmd(final TestSingleplayerContext world, final String command) {
		world.getServer().runCommand(command);
	}

	private static void log(final String message) {
		System.out.println("[wardenheart-test] " + message);
	}

	private static void check(final boolean ok, final String message) {
		if (!ok) {
			throw new AssertionError(message);
		}
		log("OK: " + message);
	}
}
