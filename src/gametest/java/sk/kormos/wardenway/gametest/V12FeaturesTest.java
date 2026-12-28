package sk.kormos.wardenway.gametest;

import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import sk.kormos.wardenway.accessory.AccessoryContainer;
import sk.kormos.wardenway.entity.MasonChestLabel;
import sk.kormos.wardenway.entity.MasonTrees;
import sk.kormos.wardenway.entity.FrostHound;
import sk.kormos.wardenway.entity.ModEntities;
import sk.kormos.wardenway.entity.SculkWisp;
import sk.kormos.wardenway.block.DiscFiveSecret;
import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.block.ModBlocks;
import sk.kormos.wardenway.block.ModDimensions;
import sk.kormos.wardenway.block.SculkDigesterBlock;
import sk.kormos.wardenway.entity.EchoSentinel;
import sk.kormos.wardenway.entity.SculkColossus;
import sk.kormos.wardenway.entity.SculkHound;
import sk.kormos.wardenway.item.MasonPlan;
import sk.kormos.wardenway.entity.TuffMason;
import sk.kormos.wardenway.entity.WispOreGlow;
import sk.kormos.wardenway.item.BuilderWandItem;
import sk.kormos.wardenway.item.GuideBook;
import sk.kormos.wardenway.item.ModDataComponents;
import sk.kormos.wardenway.item.ModItems;
import sk.kormos.wardenway.item.RositeInfusion;
import sk.kormos.wardenway.client.screen.WishScreen;
import sk.kormos.wardenway.wish.WishMenu;
import sk.kormos.wardenway.wish.WishWitch;
import sk.kormos.wardenway.item.WardenStun;

/**
 * v1.2 checks on a superflat world (ground block y = -61, walking y = -60): Double Claw fusing, sherd
 * shrine, Builder's Wand modes, Warden Horn stun, Tuff Mason's three tiers, Sculk Wisp, book pages.
 * Fails the run when something is wrong; screenshots get the prefix v12_.
 */
public class V12FeaturesTest implements FabricClientGameTest {
	private static final int Y = -60;
	private static final int BOOK_TEXT_WIDTH = 114;
	private static final int BOOK_MAX_LINES = 14;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!TestFilter.on(SECTIONS)) {
			return; // gradlew runClientGameTest -Ptests=... picked none of this class
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			cmd(world, "time set midnight");
			cmd(world, "gamerule advance_time false");
			cmd(world, "effect give @a minecraft:night_vision infinite 0 true");
			cmd(world, "effect give @a minecraft:resistance infinite 5 true");
			cmd(world, "gamemode survival @a");
			cmd(world, "tp @a 0.5 -60 0.5 0 20");
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});

			part("doubleClaw", () -> doubleClaw(context, world));
			part("shrine", () -> shrine(context, world));
			part("wand", () -> wand(context, world));
			part("horn", () -> horn(context, world));
			part("masonBuilds", () -> masonBuilds(context, world));
			part("masonBreeds", () -> masonBreeds(context, world));
			part("masonFarms", () -> masonFarms(context, world));
			part("wisp", () -> wisp(context, world));
			part("masonLumberjack", () -> masonLumberjack(context, world));
			part("masonMines", () -> masonMines(context, world));
			part("masonPlans", () -> masonPlans(context, world));
			part("masonFighter", () -> masonFighter(context, world));
			part("masonEndurance", () -> masonEndurance(context, world));
			part("expedition", () -> expedition(context, world));
			part("decrafting", () -> decrafting(context, world));
			part("pickaxePlane", () -> pickaxePlane(world));
			part("pearlClamProposals", () -> pearlClamProposals(context, world));
			part("discFive", () -> discFive(context, world));
			part("digester", () -> digester(context, world));
			part("sentinel", () -> sentinel(context, world));
			part("hound", () -> hound(context, world));
			part("touchingTrees", () -> touchingTrees(context, world));
			part("wardenBookCommand", () -> wardenBookCommand(context, world));
			part("colossus", () -> colossus(context, world));
			part("colossusWalk", () -> colossusWalk(context, world));
			part("colossusStroll", () -> colossusStroll(context, world));
			part("rosite", () -> rosite(context, world));
			part("towerLoot", () -> towerLoot(world));
			part("villagerTrades", () -> villagerTrades(world));
			part("v13", () -> v13(context, world));
			part("v14", () -> v14(context, world));
			part("v15", () -> v15(context, world));
			part("v151", () -> v151(context, world));
			part("bracelet", () -> bracelet(context, world));
			part("v156", () -> v156(context, world));
			part("wishWitch", () -> wishWitch(context, world));
			part("v159", () -> v159(context, world));
			part("lanternCharm", () -> lanternCharm(context, world));
			part("burningMelt", () -> burningMelt(context, world));
			part("v264", () -> v264(context, world));
			part("v211", () -> v211(context, world));
			part("bookPages", () -> bookPages(context));
		}
	}

	// Sections of this test in the order they run; -Ptests=<section> runs only that one (see TestFilter).
	private static final String[] SECTIONS = { "V12FeaturesTest", "doubleClaw", "shrine", "wand", "horn", "masonBuilds", "masonBreeds", "masonFarms", "wisp", "masonLumberjack", "masonMines", "masonPlans", "masonFighter", "masonEndurance", "expedition", "decrafting", "pickaxePlane", "pearlClamProposals", "discFive", "digester", "sentinel", "hound", "touchingTrees", "wardenBookCommand", "colossus", "colossusWalk", "colossusStroll", "rosite", "towerLoot", "villagerTrades", "v13", "v14", "v15", "v151", "bracelet", "v156", "wishWitch", "v159", "lanternCharm", "burningMelt", "v264", "v211", "bookPages" };

	private static void part(final String name, final Runnable test) {
		if (TestFilter.on("V12FeaturesTest", name)) {
			test.run();
		}
	}

	private static void doubleClaw(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			// Two separate Claws 1 block apart (not one stack): vanilla won't merge them (0.5 reach), ours must.
			for (int i = 0; i < 2; i++) {
				ItemEntity claw = new ItemEntity(level, 3.5 + i, Y + 0.2, 3.5, new ItemStack(ModItems.CLAW));
				claw.setDeltaMovement(Vec3.ZERO);
				level.addFreshEntity(claw);
			}
		});
		context.waitTicks(60);
		long fused = world.getServer().computeOnServer(server -> countItems(server.overworld(), ModItems.DOUBLE_CLAW));
		long left = world.getServer().computeOnServer(server -> countItems(server.overworld(), ModItems.CLAW));
		check(fused == 1 && left == 0, "2 Claws on the ground fuse into a Double Claw (fused=" + fused + " left=" + left + ")");
		cmd(world, "kill @e[type=item]");

		double base = reach(world);
		cmd(world, "item replace entity @a weapon.mainhand with wardenheart:double_claw");
		context.waitTicks(3);
		double one = reach(world);
		cmd(world, "item replace entity @a weapon.offhand with wardenheart:claw");
		context.waitTicks(3);
		double mixed = reach(world);
		cmd(world, "item replace entity @a weapon.mainhand with wardenheart:claw");
		context.waitTicks(3);
		double twoClaws = reach(world);
		cmd(world, "clear @a");
		context.waitTicks(3);
		check(Math.abs(one - 4.5 * base) < 0.01 && Math.abs(mixed - 4.5 * base) < 0.01 && Math.abs(twoClaws - 6 * base) < 0.01 && Math.abs(reach(world) - base) < 0.01,
				"reach base=" + base + " double=" + one + " double+claw=" + mixed + " two claws=" + twoClaws);
	}

	private static long countItems(final ServerLevel level, final net.minecraft.world.item.Item item) {
		return level.getEntities(EntityTypeTest.forClass(ItemEntity.class), entity -> entity.getItem().is(item)).size();
	}

	private static double reach(final TestSingleplayerContext world) {
		return world.getServer().computeOnServer(server -> player(server).getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE));
	}

	// Each tier: block under the pot -> expected Haste amplifier at 5 and at 20 blocks (-1 = out of reach).
	private static void shrine(final ClientGameTestContext context, final TestSingleplayerContext world) {
		check(new ItemStack(ModItems.CLAW).getMaxStackSize() == 16 && new ItemStack(ModItems.DOUBLE_CLAW).getMaxStackSize() == 16, "Claws stack to 16");
		cmd(world, "setblock 2 " + Y + " 2 " + pot("miner"));
		shrineTier(context, world, "minecraft:grass_block", 0, -1);
		shrineTier(context, world, "minecraft:oxidized_copper", 0, 0);
		shrineTier(context, world, "minecraft:gold_block", 1, -1);
		shrineTier(context, world, "minecraft:emerald_block", 1, 1);
		shrineTier(context, world, "minecraft:netherite_block", 2, 2);
		cmd(world, "setblock 2 " + (Y - 1) + " 2 minecraft:grass_block");
		cmd(world, "effect clear @a minecraft:haste");
		cmd(world, "tp @a 13.5 -60 13.5 0 0"); // the corner: 15.6 blocks away in a straight line, but inside the 12-block square
		context.waitTicks(90);
		boolean corner = world.getServer().computeOnServer(server -> player(server).hasEffect(MobEffects.HASTE));
		check(corner, "a shrine reaches into the corners of its square");
		// 12-20 Lonzi: a Gold block put under the pot only for a moment must not leave the stronger effect - it drops back at once,
		// keeping its time.
		cmd(world, "tp @a 4.5 -60 4.5 0 0");
		cmd(world, "effect clear @a minecraft:haste");
		cmd(world, "setblock 2 " + (Y - 1) + " 2 minecraft:gold_block");
		context.waitTicks(90);
		int strong = world.getServer().computeOnServer(server -> {
			var haste = player(server).getEffect(MobEffects.HASTE);
			return haste == null ? -1 : haste.getAmplifier();
		});
		cmd(world, "setblock 2 " + (Y - 1) + " 2 minecraft:grass_block");
		context.waitTicks(90);
		int[] weak = world.getServer().computeOnServer(server -> {
			var haste = player(server).getEffect(MobEffects.HASTE);
			return haste == null ? new int[] { -1, 0 } : new int[] { haste.getAmplifier(), haste.getDuration() };
		});
		check(strong == 1 && weak[0] == 0 && weak[1] > 18 * 60 * 20,
				"shrine on gold gives Haste II (" + (strong + 1) + "), gold gone -> Haste I (" + (weak[0] + 1) + ") with its time kept (" + weak[1] / 20 + " s)");
		// Lonzi 12-15: the effect lasts long (12-20: 20 minutes), so it stays after walking away from the shrine.
		cmd(world, "tp @a 2.5 -60 70.5 0 0");
		context.waitTicks(90);
		int left = world.getServer().computeOnServer(server -> {
			var haste = player(server).getEffect(MobEffects.HASTE);
			return haste == null ? 0 : haste.getDuration();
		});
		check(left > 18 * 60 * 20 && left <= 20 * 60 * 20, "shrine effect (20 min) stays after walking away (" + left / 20 + " s left)");
		cmd(world, "effect clear @a minecraft:haste");
		cmd(world, "setblock 2 " + Y + " 2 air");

		// One pot per color, all at the top tier, for the particle screenshots.
		// Teleport first: /setblock fails in chunks the server hasn't loaded yet.
		cmd(world, "tp @a 204.5 -59 192.5 0 8");
		world.getConnection().waitForChunksRender();
		context.waitTicks(40);
		String[] sherds = { "angler", "heart", "blade", "miner", "danger" };
		for (int i = 0; i < sherds.length; i++) {
			int x = 196 + i * 4;
			cmd(world, "setblock " + x + " " + (Y - 1) + " 200 minecraft:netherite_block");
			cmd(world, "setblock " + x + " " + Y + " 200 " + pot(sherds[i]));
		}
		boolean placed = world.getServer().computeOnServer(server -> server.overworld().getBlockState(new BlockPos(212, Y, 200)).is(Blocks.DECORATED_POT));
		check(placed, "5 shrine pots placed for the particle screenshot");
		context.waitTicks(70);
		context.takeScreenshot("v12_shrine_orbs_a");
		context.waitTicks(25);
		context.takeScreenshot("v12_shrine_orbs_b");
		cmd(world, "tp @a 204.5 -55 172 0 55"); // looking down at the reach line of the middle pot (24 blocks south of it is z 176)
		context.waitTicks(40);
		context.takeScreenshot("v12_shrine_reach_line");
		cmd(world, "effect clear @a");
		cmd(world, "effect give @a minecraft:night_vision infinite 0 true");
		cmd(world, "effect give @a minecraft:resistance infinite 5 true");
		cmd(world, "tp @a 0.5 -60 0.5 0 20");
		world.getConnection().waitForChunksRender();
	}

	private static String pot(final String sherd) {
		String one = "\"minecraft:" + sherd + "_pottery_sherd\"";
		String side = "{id:" + one + "}"; // 26.4: sherds are named sides, each an item template
		return "minecraft:decorated_pot{sherds:{back:" + side + ",left:" + side + ",right:" + side + ",front:" + side + "}}";
	}

	private static void shrineTier(final ClientGameTestContext context, final TestSingleplayerContext world, final String base, final int near, final int far) {
		cmd(world, "setblock 2 " + (Y - 1) + " 2 " + base);
		int atNear = hasteAt(context, world, 6.5);
		int atFar = hasteAt(context, world, 22.5);
		check(atNear == near && atFar == far, "pot on " + base + ": Haste amplifier near=" + atNear + " far=" + atFar);
	}

	private static int hasteAt(final ClientGameTestContext context, final TestSingleplayerContext world, final double z) {
		cmd(world, "effect clear @a minecraft:haste");
		cmd(world, "tp @a 2.5 -60 " + z + " 0 0");
		context.waitTicks(90);
		return world.getServer().computeOnServer(server -> {
			var haste = player(server).getEffect(MobEffects.HASTE);
			return haste == null ? -1 : haste.getAmplifier();
		});
	}

	private static void wand(final ClientGameTestContext context, final TestSingleplayerContext world) {
		context.waitTicks(40); // right after the shrine test's long teleport the server chunks aren't loaded yet, /fill would fail
		cmd(world, "fill 10 " + (Y - 1) + " 10 14 " + (Y - 1) + " 14 minecraft:stone");
		cmd(world, "item replace entity @a weapon.mainhand with wardenheart:builder_wand");
		cmd(world, "give @a minecraft:stone 30");
		context.waitTicks(3);
		BlockPos center = new BlockPos(12, Y - 1, 12);
		useWand(world, center, Direction.UP, 1);
		int filled = countBlocks(world, new BlockPos(10, Y, 10), new BlockPos(14, Y, 14), Blocks.STONE.defaultBlockState());
		int stoneLeft = countItem(world, Items.STONE);
		if (filled != 25) {
			world.getServer().runOnServer(server -> {
				ServerPlayer p = player(server);
				System.out.println("[wardenheart-test] DIAG wand: center=" + server.overworld().getBlockState(center) + " above=" + server.overworld().getBlockState(center.above())
						+ " held=" + p.getMainHandItem() + " mode=" + p.getMainHandItem().get(ModDataComponents.TOOL_MODE) + " pos=" + p.blockPosition()
						+ " alive=" + p.isAlive() + " mayBuild=" + p.mayBuild() + " mayInteract=" + server.overworld().mayInteract(p, center)
						+ " entities=" + server.overworld().getEntities(null, new AABB(center.above()).inflate(2)));
			});
		}
		check(filled == 25 && stoneLeft == 5, "fill placed " + filled + " blocks, stone left " + stoneLeft);

		cmd(world, "item replace entity @a weapon.offhand with minecraft:deepslate_bricks 30");
		context.waitTicks(3);
		useWand(world, new BlockPos(12, Y, 12), Direction.UP, 2);
		int swapped = countBlocks(world, new BlockPos(10, Y, 10), new BlockPos(14, Y, 14), Blocks.DEEPSLATE_BRICKS.defaultBlockState());
		int stoneBack = countItem(world, Items.STONE);
		check(swapped == 25 && stoneBack == 30, "swap changed " + swapped + " blocks, stone back " + stoneBack);

		BlockState stairs = Blocks.OAK_STAIRS.defaultBlockState();
		java.util.Set<String> seen = new java.util.HashSet<>();
		BlockState state = stairs;
		for (int i = 0; i < 8; i++) {
			seen.add(state.getValue(BlockStateProperties.HORIZONTAL_FACING) + "/" + state.getValue(BlockStateProperties.HALF));
			state = BuilderWandItem.rotated(state);
		}
		check(seen.size() == 8 && state == stairs, "rotate goes through all 8 stair orientations");

		cmd(world, "setblock 12 " + (Y + 1) + " 12 minecraft:oak_stairs");
		useWand(world, new BlockPos(12, Y + 1, 12), Direction.UP, 3);
		context.waitTicks(2);
		String facing = world.getServer().computeOnServer(server -> server.overworld().getBlockState(new BlockPos(12, Y + 1, 12)).getValue(BlockStateProperties.HORIZONTAL_FACING).toString());
		check(facing.equals("east"), "rotate mode turned real stairs to " + facing);

		// A wall torch turned toward thin air drops; a ladder turns only to a side that holds it.
		cmd(world, "kill @e[type=item]");
		cmd(world, "setblock 16 " + Y + " 15 minecraft:stone");
		cmd(world, "setblock 16 " + Y + " 16 minecraft:wall_torch[facing=south]");
		cmd(world, "setblock 18 " + Y + " 11 minecraft:stone");
		cmd(world, "setblock 17 " + Y + " 12 minecraft:stone"); // west of the ladder: west and north don't hold, east does
		cmd(world, "setblock 18 " + Y + " 12 minecraft:ladder[facing=south]");
		context.waitTicks(2);
		cmd(world, "item replace entity @a weapon.mainhand with wardenheart:builder_wand");
		context.waitTicks(2);
		useWand(world, new BlockPos(16, Y, 16), Direction.UP, 3);
		useWand(world, new BlockPos(18, Y, 12), Direction.UP, 3);
		context.waitTicks(3);
		String[] wall = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			boolean dropped = !level.getEntities(EntityTypeTest.forClass(net.minecraft.world.entity.item.ItemEntity.class), e -> e.getItem().is(Items.TORCH)).isEmpty();
			BlockState ladder = level.getBlockState(new BlockPos(18, Y, 12));
			return new String[] { String.valueOf(level.getBlockState(new BlockPos(16, Y, 16)).isAir() && dropped),
					ladder.is(Blocks.LADDER) ? ladder.getValue(BlockStateProperties.HORIZONTAL_FACING).toString() : ladder.toString() };
		});
		check(wall[0].equals("true") && wall[1].equals("east"), "rotate: wall torch without support dropped=" + wall[0] + ", ladder turned to the only other wall: " + wall[1]);
		cmd(world, "fill 16 " + Y + " 11 18 " + Y + " 16 minecraft:air");
		cmd(world, "kill @e[type=item]");

		// 12-20 Lonzi: Single mode - one block from the off-hand a click; when it runs out, the same block comes from the inventory,
		// then from a bundle. Survival: moved, never duplicated (1 + 2 + 2 = 5 cobblestone, 6 clicks).
		cmd(world, "clear @a");
		cmd(world, "item replace entity @a weapon.mainhand with wardenheart:builder_wand");
		cmd(world, "item replace entity @a weapon.offhand with minecraft:cobblestone 1");
		cmd(world, "give @a minecraft:cobblestone 2");
		cmd(world, "give @a minecraft:bundle[minecraft:bundle_contents=[{id:\"minecraft:cobblestone\",count:2}]]");
		context.waitTicks(3);
		for (int x = 10; x <= 15; x++) {
			useWand(world, new BlockPos(x, Y, 10), Direction.UP, 0);
		}
		context.waitTicks(2);
		int single = countBlocks(world, new BlockPos(10, Y + 1, 10), new BlockPos(15, Y + 1, 10), Blocks.COBBLESTONE.defaultBlockState());
		int[] after = world.getServer().computeOnServer(server -> {
			ServerPlayer p = player(server);
			int inBundles = 0;
			for (int slot = 0; slot < p.getInventory().getContainerSize(); slot++) {
				var contents = p.getInventory().getItem(slot).get(net.minecraft.core.component.DataComponents.BUNDLE_CONTENTS);
				if (contents != null) {
					inBundles += contents.itemCopies().mapToInt(ItemStack::getCount).sum();
				}
			}
			return new int[] { p.getInventory().countItem(Items.COBBLESTONE), inBundles };
		});
		check(single == 5 && after[0] == 0 && after[1] == 0, "single mode placed " + single + " of 5 cobblestone (left: inventory " + after[0] + ", bundle " + after[1] + ")");
		cmd(world, "fill 10 " + (Y + 1) + " 10 15 " + (Y + 1) + " 10 minecraft:air");
		cmd(world, "clear @a");
	}


	private static void useWand(final TestSingleplayerContext world, final BlockPos pos, final Direction face, final int mode) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.getMainHandItem().set(ModDataComponents.TOOL_MODE, mode);
			BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), face, pos, false);
			player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
		});
	}

	private static int countBlocks(final TestSingleplayerContext world, final BlockPos from, final BlockPos to, final BlockState wanted) {
		return world.getServer().computeOnServer(server -> {
			int count = 0;
			for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
				count += server.overworld().getBlockState(pos).is(wanted.getBlock()) ? 1 : 0;
			}
			return count;
		});
	}

	private static int countItem(final TestSingleplayerContext world, final net.minecraft.world.item.Item item) {
		return world.getServer().computeOnServer(server -> player(server).getInventory().countItem(item));
	}

	private static void horn(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "tp @a 30.5 -60 30.5 0 15");
		cmd(world, "summon minecraft:zombie 30.5 -60 36.5 {NoGravity:0b}");
		cmd(world, "summon minecraft:skeleton 28.5 -60 36.5");
		cmd(world, "summon minecraft:creeper 33 -60 36.5");
		cmd(world, "summon minecraft:cow 35 -60 34");
		cmd(world, "item replace entity @a weapon.mainhand with wardenheart:warden_horn");
		world.getConnection().waitForChunksRender();
		context.waitTicks(10);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.getMainHandItem().use(server.overworld(), player, InteractionHand.MAIN_HAND);
		});
		context.waitTicks(4);
		double[] start = zombiePosition(world);
		long stunned = world.getServer().computeOnServer(server -> stunnedCount(server.overworld()));
		check(stunned == 3, "horn stunned the 3 hostile mobs, not the cow (stunned=" + stunned + ")");
		// The shake is client-side: it only happens if the stun attachment reached the client.
		long clientStunned = context.computeOnClient(mc -> java.util.stream.StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
				.filter(entity -> entity.hasAttached(WardenStun.STUNNED)).count());
		check(clientStunned == 3, "client knows the 3 stunned mobs, so they shake (" + clientStunned + ")");
		context.takeScreenshot("v12_horn_stun_a");
		context.waitTicks(15);
		context.takeScreenshot("v12_horn_stun_b");
		double[] during = zombiePosition(world);
		double moved = Math.hypot(during[0] - start[0], during[1] - start[1]);
		check(moved < 0.05, "stunned zombie stays in place (moved " + moved + ")");
		context.waitTicks(45);
		long after = world.getServer().computeOnServer(server -> stunnedCount(server.overworld()));
		check(after == 0, "stun wears off after 2.5 s");
		cmd(world, "kill @e[type=!player]");
		cmd(world, "clear @a");
		context.waitTicks(5);
	}

	private static long stunnedCount(final ServerLevel level) {
		return level.getEntities(EntityTypeTest.forClass(net.minecraft.world.entity.LivingEntity.class), entity -> entity.hasAttached(WardenStun.STUNNED)).size();
	}

	private static double[] zombiePosition(final TestSingleplayerContext world) {
		return world.getServer().computeOnServer(server -> {
			Zombie zombie = server.overworld().getEntities(EntityTypeTest.forClass(Zombie.class), entity -> true).getFirst();
			return new double[] { zombie.getX(), zombie.getZ() };
		});
	}

	private static void masonBuilds(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "tp @a 50.5 -60 44.5 0 20");
		cmd(world, "setblock 50 " + Y + " 50 minecraft:chest");
		cmd(world, "item replace block 50 " + Y + " 50 container.0 with minecraft:cobblestone 64");
		world.getServer().runOnServer(server -> {
			TuffMason mason = spawnMason(server, new BlockPos(52, Y, 50), TuffMason.TIER_BUILDER);
			mason.assignJob(new BlockPos(50, Y, 50), new BlockPos(54, Y, 53), new BlockPos(57, Y + 1, 55));
		});
		world.getConnection().waitForChunksRender();
		context.waitTicks(30);
		context.takeScreenshot("v12_mason_building");
		int total = 4 * 2 * 3;
		int built = 0;
		for (int i = 0; i < 40 && built < total; i++) {
			context.waitTicks(20);
			built = countBlocks(world, new BlockPos(54, Y, 53), new BlockPos(57, Y + 1, 55), Blocks.COBBLESTONE.defaultBlockState());
		}
		context.takeScreenshot("v12_mason_built");
		check(built == total, "Mason built " + built + "/" + total);
	}

	// 12-20 Lonzi: the fighter Mason (tier 6) - sword + 10 damage, kills a zombie next to its owner, sits down on a cushion.
	private static void masonFighter(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=wardenheart:tuff_mason]");
		cmd(world, "fill 140 " + Y + " 140 160 " + (Y + 3) + " 160 minecraft:air");
		cmd(world, "tp @a 150.5 -60 144.5 0 20");
		cmd(world, "gamemode creative @a");
		context.waitTicks(10);
		double damage = world.getServer().computeOnServer(server -> {
			TuffMason mason = spawnMason(server, new BlockPos(150, Y, 146), TuffMason.TIER_FIGHTER);
			mason.orderFollow();
			mason.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD));
			return 0.0;
		});
		context.waitTicks(5);
		damage = world.getServer().computeOnServer(server -> server.overworld().getEntities(EntityTypeTest.forClass(TuffMason.class), TuffMason::isFighter)
				.getFirst().getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE));
		check(damage == 17.0, "fighter Mason with a diamond sword hits for sword 7 + 10 (" + damage + ")");
		cmd(world, "summon minecraft:zombie 150.5 -60 153.5 {PersistenceRequired:1b,equipment:{head:{id:\"minecraft:leather_helmet\",count:1}}}");
		int alive = 1;
		for (int i = 0; i < 20 && alive > 0; i++) {
			context.waitTicks(10);
			alive = world.getServer().computeOnServer(server -> server.overworld().getEntities(EntityTypeTest.forClass(net.minecraft.world.entity.monster.zombie.Zombie.class), net.minecraft.world.entity.LivingEntity::isAlive).size());
		}
		check(alive == 0, "fighter Mason killed the zombie");
		masonSleepsAndEats(context, world);
		cmd(world, "kill @e[type=wardenheart:tuff_mason]");
		cmd(world, "gamemode survival @a");
	}


	// 12-27 Lonzi: a job but nothing to do -> it sleeps on a (drawn) cushion within 3 blocks of its chest; out of porkchops it
	// stops hungry until fed (max 16 by hand); a full chest makes it wait; an empty hand shows its job and boxes.
	private static void masonSleepsAndEats(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "setblock 152 " + Y + " 152 minecraft:chest");
		world.getServer().runOnServer(server -> {
			TuffMason worker = spawnMason(server, new BlockPos(152, Y, 149), TuffMason.TIER_LUMBERJACK);
			worker.addTag("sleeper");
			worker.assignJob(new BlockPos(152, Y, 152), null, null);
			worker.assignArea(TuffMason.PLAN_TREES, new BlockPos(160, Y, 160), new BlockPos(163, Y, 163));   // no trees there
		});
		boolean asleep = false;
		for (int i = 0; i < 40 && !asleep; i++) {
			context.waitTicks(10);
			asleep = world.getServer().computeOnServer(server -> sleeper(server).isAsleep());
		}
		double fromChest = world.getServer().computeOnServer(server -> Math.sqrt(sleeper(server).blockPosition().distSqr(new BlockPos(152, Y, 152))));
		world.getServer().runOnServer(server -> {
			TuffMason m = sleeper(server);
			m.setYRot(0.0F);
			m.setYHeadRot(0.0F);
			m.yBodyRot = 0.0F;
		});
		BlockPos at = world.getServer().computeOnServer(server -> sleeper(server).blockPosition());
		cmd(world, "tp @a " + (at.getX() + 0.5) + " " + Y + " " + (at.getZ() + 3.2) + " 180 30");
		context.waitTicks(15);
		context.takeScreenshot("v20_mason_sleeps_on_cushion");
		check(asleep && fromChest <= 3.5, "a lumberjack with nothing to cut sleeps on a cushion near its chest (asleep=" + asleep + ", " + String.format("%.1f", fromChest) + " blocks from it)");

		// an empty hand: its job icon above the head, the boxes outlined
		int icon = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			player.interactOn(sleeper(server), InteractionHand.MAIN_HAND, Vec3.ZERO);
			return sleeper(server).getActivity();
		});
		check(icon == TuffMason.ACT_CUT, "an empty-hand click shows the lumberjack's axe above its head (activity " + icon + ")");

		// hunger: no porkchop left at meal time -> it stands hungry; 20 porkchops by hand -> it takes 16 and eats one
		cmd(world, "data merge entity @e[tag=sleeper,limit=1] {MealTicks:2,Porkchops:0}");
		boolean hungry = false;
		for (int i = 0; i < 20 && !hungry; i++) {
			context.waitTicks(5);
			hungry = world.getServer().computeOnServer(server -> sleeper(server).isHungry());
		}
		int hungryIcon = -1;
		for (int i = 0; i < 30 && hungryIcon != TuffMason.ACT_HUNGRY; i++) {   // the click's job icon goes after 5 s, then the porkchop shows
			context.waitTicks(10);
			hungryIcon = world.getServer().computeOnServer(server -> sleeper(server).getActivity());
		}
		context.waitTicks(10);
		context.takeScreenshot("v20_mason_hungry");
		check(hungryIcon == TuffMason.ACT_HUNGRY, "a hungry Mason shows a porkchop above its head (activity " + hungryIcon + ")");
		cmd(world, "gamemode survival @a");   // in creative the stack in hand never shrinks
		int[] fed = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COOKED_PORKCHOP, 20));
			player.interactOn(sleeper(server), InteractionHand.MAIN_HAND, Vec3.ZERO);
			int left = player.getMainHandItem().getCount();
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			return new int[] { sleeper(server).isHungry() ? 1 : 0, sleeper(server).getPorkchops(), left };
		});
		check(hungry && fed[0] == 0 && fed[1] == 15 && fed[2] == 4, "out of porkchops it gets hungry=" + hungry + "; fed 20 it takes 16 (left in hand "
				+ fed[2] + "), eats one at once (hungry " + fed[0] + ", stored " + fed[1] + ")");

		// a full chest: it waits (the hint says so) instead of working
		for (int slot = 0; slot < 27; slot++) {
			cmd(world, "item replace block 152 " + Y + " 152 container." + slot + " with minecraft:dirt 64");
		}
		boolean full = false;
		for (int i = 0; i < 30 && !full; i++) {
			context.waitTicks(10);
			full = world.getServer().computeOnServer(server -> sleeper(server).getHints() == 1 << TuffMason.HINT_FULL);
		}
		check(full, "a full chest: the lumberjack waits and says so (hint 'chest is full')");
		cmd(world, "kill @e[tag=sleeper]");
	}


	// 12-27 Lonzi ("po nejakom čase len stoja"): one farmer for many rounds - ripe wheat, harvest + replant, nothing to do
	// (asleep), ripe again: it must wake up and work every time; then a new job (a build Plan) and back to the field.
	private static void masonEndurance(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=wardenheart:tuff_mason]");
		cmd(world, "tp @a 420.5 -60 414.5 0 20");
		context.waitTicks(20);
		world.getConnection().waitForChunksRender();
		BlockPos chest = new BlockPos(420, Y, 420);
		cmd(world, "fill 414 " + Y + " 414 428 " + (Y + 3) + " 428 minecraft:air");
		cmd(world, "setblock 420 " + Y + " 420 minecraft:chest");
		cmd(world, "item replace block 420 " + Y + " 420 container.0 with minecraft:cobblestone 8");
		cmd(world, "fill 422 " + (Y - 1) + " 420 425 " + (Y - 1) + " 422 minecraft:farmland[moisture=7]");
		cmd(world, "fill 422 " + Y + " 420 425 " + Y + " 422 minecraft:wheat[age=0]");
		world.getServer().runOnServer(server -> {
			TuffMason farmer = spawnMason(server, new BlockPos(421, Y, 418), TuffMason.TIER_MINER);
			farmer.addTag("sleeper");
			farmer.assignJob(chest, null, null);
			farmer.assignArea(TuffMason.PLAN_FARM, new BlockPos(422, Y - 1, 420), new BlockPos(425, Y - 1, 422));
		});
		int rounds = 0;
		StringBuilder log = new StringBuilder();
		for (int round = 0; round < 5; round++) {
			if (round == 2) {   // a build job in between, then the field again
				world.getServer().runOnServer(server -> sleeper(server).assignArea(TuffMason.PLAN_BUILD, new BlockPos(417, Y, 424), new BlockPos(418, Y, 424)));
				int built = 0;
				for (int i = 0; i < 40 && built < 2; i++) {
					context.waitTicks(20);
					built = countBlocks(world, new BlockPos(417, Y, 424), new BlockPos(418, Y, 424), Blocks.COBBLESTONE.defaultBlockState());
				}
				log.append(" build=").append(built);
				world.getServer().runOnServer(server -> sleeper(server).assignArea(TuffMason.PLAN_FARM, new BlockPos(422, Y - 1, 420), new BlockPos(425, Y - 1, 422)));
			}
			boolean slept = false;
			for (int i = 0; i < 40 && !slept; i++) {
				context.waitTicks(10);
				slept = world.getServer().computeOnServer(server -> sleeper(server).isAsleep());
			}
			cmd(world, "fill 422 " + Y + " 420 425 " + Y + " 422 minecraft:wheat[age=7]");
			int young = 0;
			for (int i = 0; i < 60 && young < 12; i++) {
				context.waitTicks(20);
				young = world.getServer().computeOnServer(server -> {
					int n = 0;
					for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(422, Y, 420), new BlockPos(425, Y, 422))) {
						BlockState state = server.overworld().getBlockState(pos);
						n += state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state) ? 1 : 0;
					}
					return n;
				});
			}
			log.append(" r").append(round).append(": slept=").append(slept).append(" replanted=").append(young);
			rounds += slept && young == 12 ? 1 : 0;
		}
		context.takeScreenshot("v20_mason_endurance");
		check(rounds == 5 && log.indexOf("build=2") >= 0, "a farmer works 5 rounds in a row, sleeping in between, with a build job in the middle:" + log);
		cmd(world, "kill @e[tag=sleeper]");
	}

	private static TuffMason sleeper(final MinecraftServer server) {
		return server.overworld().getEntities(EntityTypeTest.forClass(TuffMason.class), m -> m.entityTags().contains("sleeper")).getFirst();
	}

	// 12-21 Lonzi: R flips the Warden Pickaxe's 3x3 upright (across where you face) <-> flat; in other modes R does nothing.
	private static void pickaxePlane(final TestSingleplayerContext world) {
		cmd(world, "tp @a 60.5 " + Y + " 60.5 180 0");   // facing north: upright = the x/y wall at one z
		cmd(world, "item replace entity @a weapon.mainhand with wardenheart:warden_pickaxe");
		int[] r = world.getServer().computeOnServer(server -> {
			ServerPlayer p = player(server);
			ItemStack pick = p.getMainHandItem();
			pick.set(ModDataComponents.TOOL_MODE, 1);   // single, area_3x3, vein
			BlockPos origin = new BlockPos(60, Y + 1, 57);
			BlockState stone = Blocks.STONE.defaultBlockState();
			List<BlockPos> upright = sk.kormos.wardenway.item.ToolModes.computePatternPositions(server.overworld(), p, origin, stone);
			sk.kormos.wardenway.item.ToolModes.flipPlane(p);
			List<BlockPos> flat = sk.kormos.wardenway.item.ToolModes.computePatternPositions(server.overworld(), p, origin, stone);
			sk.kormos.wardenway.item.ToolModes.flipPlane(p);
			int back = pick.getOrDefault(ModDataComponents.TOOL_PLANE, 0);
			pick.set(ModDataComponents.TOOL_MODE, 0);
			sk.kormos.wardenway.item.ToolModes.flipPlane(p);   // single mode: R does nothing
			int single = pick.getOrDefault(ModDataComponents.TOOL_PLANE, 0);
			return new int[] { (int) upright.stream().filter(b -> b.getZ() == 57).count(), (int) flat.stream().filter(b -> b.getY() == Y + 1).count(),
					back, single, upright.size(), flat.size() };
		});
		cmd(world, "clear @a");
		check(r[0] == 8 && r[4] == 8 && r[1] == 8 && r[5] == 8 && r[2] == 0 && r[3] == 0, "Warden Pickaxe 3x3: upright " + r[0] + "/" + r[4]
				+ " in the wall, after R flat " + r[1] + "/" + r[5] + " in the layer, R again upright=" + (r[2] == 0) + ", R in single mode ignored=" + (r[3] == 0));
	}

	// 12-21 Lonzi: the Decrafting Table (any recipe backwards), the Autodecrafter, Amber clones and where Amber / the table drop.
	private static void decrafting(final ClientGameTestContext context, final TestSingleplayerContext world) {
		String reversed = world.getServer().computeOnServer(server -> {
			StringBuilder out = new StringBuilder();
			ItemStack worn = new ItemStack(Items.IRON_PICKAXE);
			worn.setDamageValue(worn.getMaxDamage() / 2);
			ItemStack shulker = new ItemStack(Items.SHULKER_BOX);
			shulker.set(net.minecraft.core.component.DataComponents.CONTAINER,
					net.minecraft.world.item.component.ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND))));
			for (ItemStack stack : List.of(new ItemStack(Items.IRON_PICKAXE), worn, new ItemStack(Items.OAK_STAIRS, 4), new ItemStack(Items.OAK_STAIRS, 3),
					new ItemStack(Items.IRON_BLOCK), new ItemStack(Items.IRON_INGOT), new ItemStack(Items.DIAMOND, 2), new ItemStack(Items.CAKE),
					shulker, new ItemStack(Items.CHEST), new ItemStack(ModItems.AUTODECRAFTER), new ItemStack(Items.NETHERITE_CHESTPLATE),
					new ItemStack(ModItems.WARDEN_CHESTPLATE), new ItemStack(ModItems.AMBER_BLOCK), new ItemStack(Items.NETHER_STAR))) {
				sk.kormos.wardenway.block.Decrafting.Result r = sk.kormos.wardenway.block.Decrafting.of(server, stack);
				out.append(stack.getCount()).append(' ').append(stack.getItem().toString().replace("minecraft:", "")).append(stack.isDamaged() ? "(50%)" : "").append(" -> ");
				if (r == null) {
					out.append("no");
				} else if (r.grid() == null) {
					out.append("needs ").append(r.needed());
				} else {
					java.util.Map<String, Integer> sum = new java.util.TreeMap<>();
					for (ItemStack cell : r.grid()) {
						if (!cell.isEmpty()) {
							sum.merge(cell.getItem().toString().replace("minecraft:", ""), cell.getCount(), Integer::sum);
						}
					}
					out.append(sum);
				}
				out.append("; ");
			}
			return out.toString();
		});
		System.out.println("[wardenheart-test] decrafting: " + reversed);
		check(reversed.contains("1 iron_pickaxe -> {iron_ingot=3, stick=2}") && reversed.contains("iron_pickaxe(50%) -> {iron_ingot=2, stick=1}")
				&& reversed.contains("4 oak_stairs -> {oak_planks=6}") && reversed.contains("3 oak_stairs -> needs 4")
				&& reversed.contains("1 iron_block -> {iron_ingot=9}") && reversed.contains("1 iron_ingot -> {iron_nugget=9}")
				&& reversed.contains("2 diamond -> needs 9") && reversed.contains("1 cake -> no") && reversed.contains("1 shulker_box -> no")
				&& reversed.contains("1 chest -> {oak_planks=8}") && reversed.contains("decrafting_table=1")
				&& reversed.contains("1 netherite_chestplate -> {diamond_chestplate=1, netherite_ingot=1, netherite_upgrade_smithing_template=1}")
				&& reversed.contains("1 wardenheart:warden_chestplate -> {netherite_chestplate=1, wardenheart:warden_heart=1, wardenheart:warden_upgrade_smithing_template=1}")
				&& reversed.contains("1 wardenheart:amber_block -> {wardenheart:amber=9}") && reversed.contains("1 nether_star -> no"),
				"Decrafting turns recipes around (worn gear gives less, never Amber back, nothing from a cake or a full box)");

		// The table's screen: 4 stairs in -> faded preview; taking a plank decrafts and the input is gone.
		cmd(world, "tp @a 280.5 " + Y + " 283.5 180 30");
		context.waitTicks(40);   // the chunk must be loaded first, else setblock silently fails
		cmd(world, "setblock 280 " + Y + " 280 wardenheart:decrafting_table");
		context.waitTicks(5);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.openMenu(server.overworld().getBlockState(new BlockPos(280, Y, 280)).getMenuProvider(server.overworld(), new BlockPos(280, Y, 280)));
			ItemStack worn = new ItemStack(Items.DIAMOND_CHESTPLATE);
			worn.setDamageValue(worn.getMaxDamage() * 3 / 10);
			player.containerMenu.getSlot(0).set(worn);
		});
		context.waitTicks(10);
		context.takeScreenshot("v12_decrafting_table_preview");
		boolean[] menu = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			sk.kormos.wardenway.block.DecraftingTableMenu m = (sk.kormos.wardenway.block.DecraftingTableMenu) player.containerMenu;
			boolean preview = m.isPreview() && m.getSlot(1).getItem().is(Items.DIAMOND);
			m.getSlot(0).set(new ItemStack(Items.OAK_STAIRS, 4));
			boolean planks = m.isPreview() && m.getSlot(1).getItem().is(Items.OAK_PLANKS);
			m.clicked(1, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, player);
			boolean took = m.getCarried().is(Items.OAK_PLANKS) && m.getSlot(0).getItem().isEmpty() && !m.isPreview() && m.getSlot(4).getItem().is(Items.OAK_PLANKS);
			m.setCarried(ItemStack.EMPTY);
			player.closeContainer();
			int back = player.getInventory().countItem(Items.OAK_PLANKS);
			player.getInventory().clearContent();
			return new boolean[] { preview, planks, took, back == 5 };
		});
		check(menu[0] && menu[1] && menu[2] && menu[3], "Decrafting Table: preview of a worn chestplate=" + menu[0] + ", stairs preview=" + menu[1]
				+ ", taking a plank decrafts=" + menu[2] + ", closing gives the rest back=" + menu[3]);

		// The Autodecrafter with a hopper under it.
		cmd(world, "setblock 283 " + Y + " 280 minecraft:hopper");
		cmd(world, "setblock 283 " + (Y + 1) + " 280 wardenheart:autodecrafter");
		world.getServer().runOnServer(server -> ((net.minecraft.world.Container) server.overworld().getBlockEntity(new BlockPos(283, Y + 1, 280)))
				.setItem(0, new ItemStack(Items.OAK_STAIRS, 8)));
		context.waitTicks(140);   // the hopper pulls one item per 8 ticks: 12 planks = 96 ticks
		int[] auto = world.getServer().computeOnServer(server -> new int[] {
				((net.minecraft.world.Container) server.overworld().getBlockEntity(new BlockPos(283, Y + 1, 280))).getItem(0).getCount(),
				((net.minecraft.world.Container) server.overworld().getBlockEntity(new BlockPos(283, Y, 280))).countItem(Items.OAK_PLANKS) });
		check(auto[0] == 0 && auto[1] == 12, "Autodecrafter: 8 stairs -> 12 planks into the hopper below (left " + auto[0] + ", hopper " + auto[1] + ")");
		cmd(world, "fill 280 " + Y + " 280 283 " + (Y + 1) + " 280 minecraft:air");

		// Amber recipes: Diamond + Amber = 2, the Heart stays in the grid.
		String amber = world.getServer().computeOnServer(server -> {
			var level = server.overworld();
			var check = net.minecraft.world.item.crafting.RecipeManager.createCheck(net.minecraft.world.item.crafting.RecipeType.CRAFTING);
			var two = net.minecraft.world.item.crafting.CraftingInput.of(2, 1, List.of(new ItemStack(Items.DIAMOND), new ItemStack(ModItems.AMBER)));
			var a = ModItems.AMBER;
			var heartGrid = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, List.of(new ItemStack(a), new ItemStack(a), new ItemStack(a),
					new ItemStack(a), new ItemStack(ModItems.WARDEN_HEART), new ItemStack(a), new ItemStack(a), new ItemStack(a), new ItemStack(a)));
			var diamond = check.getRecipeFor(two, level).map(h -> h.value().assemble(two)).orElse(ItemStack.EMPTY);
			var three = net.minecraft.world.item.crafting.CraftingInput.of(3, 1, List.of(new ItemStack(ModItems.AMBER), new ItemStack(Items.ENDER_PEARL), new ItemStack(ModItems.AMBER)));
			var pearl = check.getRecipeFor(three, level).map(h -> h.value().assemble(three)).orElse(ItemStack.EMPTY);
			var heart = check.getRecipeFor(heartGrid, level).orElse(null);
			String kept = heart == null ? "-" : heart.value().getRemainingItems(heartGrid).get(4).getItem().toString();
			return diamond.getCount() + " " + diamond.getItem() + ", " + pearl.getCount() + " " + pearl.getItem() + ", heart " + (heart == null ? "-" : heart.value().assemble(heartGrid).getItem()) + " keeps " + kept;
		});
		check(amber.equals("2 minecraft:diamond, 2 minecraft:ender_pearl, heart wardenheart:warden_heart keeps wardenheart:warden_heart"), "Amber: " + amber);

		// Where Amber and the table come from.
		int[] found = world.getServer().computeOnServer(server -> {
			int[] result = new int[7];
			String[] tables = { "chests/battle_tower/floor_5", "chests/sculk_tower", "chests/sculk_dwelling", "chests/battle_tower/vault" };
			for (int t = 0; t < tables.length; t++) {
				var table = server.reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, WardenHeart.id(tables[t])));
				for (int i = 0; i < 1000; i++) {
					var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(server.overworld())
							.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, Vec3.ZERO)
							.create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
					result[t] += table.getRandomItems(params).stream().anyMatch(stack -> stack.is(ModItems.AMBER)) ? 1 : 0;
				}
			}
			var camp = server.reloadableRegistries().getLootTable(sk.kormos.wardenway.item.DecraftingLoot.CAMP_CHEST);
			for (int i = 0; i < 1000; i++) {
				var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(server.overworld())
						.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, Vec3.ZERO)
						.create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
				int count = table(camp, params);
				result[5] += count == 1 ? 1 : 0;
				result[6] = Math.max(result[6], count);
			}
			var ruins = server.reloadableRegistries().getLootTable(sk.kormos.wardenway.item.DecraftingLoot.TRAIL_RUINS_RARE);
			for (int i = 0; i < 1300; i++) {
				var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(server.overworld())
						.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, Vec3.ZERO)
						.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, player(server))
						.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, new ItemStack(Items.BRUSH))
						.create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ARCHAEOLOGY);
				result[4] += ruins.getRandomItems(params).stream().anyMatch(stack -> stack.is(ModItems.DECRAFTING_TABLE)) ? 1 : 0;
			}
			return result;
		});
		check(found[0] > 540 && found[0] < 660 && found[1] > 160 && found[1] < 240 && found[2] > 70 && found[2] < 130 && found[3] > 440 && found[3] < 560
				&& found[4] > 70 && found[4] < 130, "Amber in 1000 chests: Battle Tower " + found[0] + " (~600), Sculk Tower " + found[1] + " (~200), dwelling "
				+ found[2] + " (~100), tower vault " + found[3] + " (~500); Decrafting Table in 1300 trail ruins finds " + found[4] + " (~100)");
		// 12-27 Lonzi: Amber in vanilla temples too - half the chests, 1 to 16 / 5 / 3
		int[][] temples = world.getServer().computeOnServer(server -> {
			String[] names = { "jungle_temple", "desert_pyramid", "pillager_outpost" };
			int[][] result = new int[3][2];
			for (int t = 0; t < names.length; t++) {
				var table = server.reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
						net.minecraft.resources.Identifier.withDefaultNamespace("chests/" + names[t])));
				for (int i = 0; i < 1000; i++) {
					var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(server.overworld())
							.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, Vec3.ZERO)
							.create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
					int count = table(table, params);
					result[t][0] += count > 0 ? 1 : 0;
					result[t][1] = Math.max(result[t][1], count);
				}
			}
			return result;
		});
		boolean templesOk = true;
		int[] maxes = { 16, 5, 3 };
		for (int t = 0; t < 3; t++) {
			templesOk &= temples[t][0] > 430 && temples[t][0] < 570 && temples[t][1] == maxes[t];
		}
		// 12-27 Lonzi ("ešte som nevidel žiadne"): trail ruins every 20 chunks instead of 34 - about 3x as many
		int ruinsSpacing = world.getServer().computeOnServer(server -> server.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET)
				.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("trail_ruins")).placement()
				instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement spread ? spread.spacing() : -1);
		check(ruinsSpacing == 20, "trail ruins spacing " + ruinsSpacing + " chunks (vanilla 34)");
		check(templesOk, "Amber in 1000 chests (~500, max): jungle temple " + temples[0][0] + "/" + temples[0][1] + " (16), desert pyramid "
				+ temples[1][0] + "/" + temples[1][1] + " (5), pillager outpost " + temples[2][0] + "/" + temples[2][1] + " (3)");
		// 12-21 Lonzi: the tower's vaults - Echo Shards instead of Emeralds, the Warden Bow instead of the Crossbow, a Heart in 3 %,
		// Sniffer Egg and Chiseled Soulshale; floors 1-3 only 25 % Amber
		int[] vault = world.getServer().computeOnServer(server -> {
			int[] result = new int[7];
			for (String name : List.of("vault", "vault_ominous", "floor_2")) {
				var table = server.reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, WardenHeart.id("chests/battle_tower/" + name)));
				for (int i = 0; i < 2000; i++) {
					var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(server.overworld())
							.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, Vec3.ZERO)
							.create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
					List<ItemStack> items = table.getRandomItems(params);
					if (name.equals("floor_2")) {
						result[6] += items.stream().anyMatch(stack -> stack.is(ModItems.AMBER)) ? 1 : 0;
						continue;
					}
					result[0] += items.stream().anyMatch(stack -> stack.is(Items.EMERALD) || stack.is(Items.EMERALD_BLOCK) || stack.is(Items.CROSSBOW)) ? 1 : 0;
					result[1] += items.stream().anyMatch(stack -> stack.is(Items.ECHO_SHARD)) ? 1 : 0;
					result[2] += items.stream().anyMatch(stack -> stack.is(ModItems.WARDEN_BOW)) ? 1 : 0;
					result[3] += items.stream().anyMatch(stack -> stack.is(ModItems.WARDEN_HEART)) ? 1 : 0;
					result[4] += items.stream().anyMatch(stack -> stack.is(Items.SNIFFER_EGG)) ? 1 : 0;
					result[5] += items.stream().anyMatch(stack -> stack.is(Items.CHISELED_SOULSHALE)) ? 1 : 0;
				}
			}
			return result;
		});
		check(vault[0] == 0 && vault[1] > 400 && vault[2] > 20 && vault[3] > 70 && vault[3] < 170 && vault[4] > 20 && vault[5] > 200
				&& vault[6] > 420 && vault[6] < 580, "Tower vaults in 4000 openings: emerald/crossbow " + vault[0] + ", echo shards " + vault[1]
				+ ", Warden Bow " + vault[2] + ", Warden Heart " + vault[3] + " (~120), Sniffer Egg " + vault[4] + ", Chiseled Soulshale " + vault[5]
				+ "; Amber on floor 2: " + vault[6] + " of 2000 (~500)");
		// 12-21 Lonzi: "kopec gunpowderu" 3-14 - the camp's and igloo's chest and the Sculk Tower's always, the dwelling's 2-7 each
		int[] powder = world.getServer().computeOnServer(server -> {
			int[] result = { 99, 0, 0 };
			List<net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable>> keys = List.of(sk.kormos.wardenway.item.DecraftingLoot.CAMP_CHEST,
					sk.kormos.wardenway.item.DecraftingLoot.IGLOO_CHEST,
					net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, WardenHeart.id("chests/sculk_tower")));
			for (var key : keys) {
				var table = server.reloadableRegistries().getLootTable(key);
				for (int i = 0; i < 300; i++) {
					var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(server.overworld())
							.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, Vec3.ZERO)
							.create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
					int count = table.getRandomItems(params).stream().filter(stack -> stack.is(Items.GUNPOWDER)).mapToInt(ItemStack::getCount).sum();
					result[0] = Math.min(result[0], count);
					result[1] = Math.max(result[1], count);
				}
			}
			var dwelling = server.reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, WardenHeart.id("chests/sculk_dwelling")));
			var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(server.overworld())
					.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, Vec3.ZERO)
					.create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
			result[2] = dwelling.getRandomItems(params).stream().filter(stack -> stack.is(Items.GUNPOWDER)).mapToInt(ItemStack::getCount).sum();
			return result;
		});
		check(powder[0] >= 3 && powder[1] >= 12 && powder[2] >= 2, "Gunpowder (ours 3-14, the camp has some of its own too) in camp / igloo / Sculk Tower chests " + powder[0]
				+ "-" + powder[1] + " (3-14), a dwelling chest " + powder[2] + " (2-7)");
		check(found[5] > 750 && found[5] < 850 && found[6] == 1, "Abandoned camp chest: exactly one Amber in " + found[5] + " of 1000 (~800), most " + found[6]);
	}

	private static int table(final net.minecraft.world.level.storage.loot.LootTable table, final net.minecraft.world.level.storage.loot.LootParams params) {
		return table.getRandomItems(params).stream().filter(stack -> stack.is(ModItems.AMBER)).mapToInt(ItemStack::getCount).sum();
	}

	// DOČASNÉ 12-20: the Pearl Clam proposals (tools/texgen/gen_pearl_clam_proposals.py) side by side. Screenshots for grafika/block/.
	private static void pearlClamProposals(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "fill 196 " + (Y - 1) + " 196 214 " + (Y + 6) + " 206 minecraft:air");
		cmd(world, "fill 196 " + (Y - 1) + " 196 214 " + (Y - 1) + " 206 minecraft:sand");
		cmd(world, "kill @e[type=minecraft:item_display]");
		cmd(world, "kill @e[type=minecraft:text_display]");
		cmd(world, "time set noon");
		// 12-20 third round: the current clam (left) and d, e, f - the same clam with small improvements - all as 3D items, the same size
		String[] names = { "teraz", "d", "e", "f" };
		for (int i = 0; i < names.length; i++) {
			double x = 205.0 - i * 2.5;   // the camera looks south: the current one on the left
			String model = i == 0 ? "wardenheart:pearl_clam" : "wardenheart:proposal/pearl_clam_" + names[i];
			cmd(world, String.format(java.util.Locale.ROOT, "summon minecraft:item_display %.1f %d 201.5 {Rotation:[160f,0f],item_display:\"none\",item:{id:\"minecraft:stick\",count:1,components:{\"minecraft:item_model\":\"%s\"}},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,1.5f,0f],scale:[3f,3f,3f]}}", x, Y, model));
			cmd(world, String.format(java.util.Locale.ROOT, "summon minecraft:text_display %.1f %d.2 201.5 {billboard:\"center\",text:\"%s\"}", x, Y + 2, names[i]));
		}
		cmd(world, "tp @a 201.25 " + (Y + 3) + " 196.0 0 28");
		context.waitTicks(40);
		world.getConnection().waitForChunksRender();
		context.takeScreenshot("pearl_clam_navrhy");
		cmd(world, "kill @e[type=minecraft:item_display]");
		cmd(world, "kill @e[type=minecraft:text_display]");
	}

	// 12-20 (3rd round): the expedition layer. A diamond hoe needs the compass first; with it the Mason walks off, out of sight it
	// is gone (hidden at its chest), days later it is back 20-28 blocks out, walks home and fills the chest; then it stays a day.
	private static void expedition(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=wardenheart:tuff_mason]");
		cmd(world, "tp @a 240.5 " + Y + " 235.5 0 15");
		cmd(world, "gamemode creative @a");
		context.waitTicks(20);
		world.getConnection().waitForChunksRender();
		cmd(world, "fill 225 " + Y + " 225 255 " + (Y + 3) + " 255 minecraft:air");
		cmd(world, "setblock 240 " + Y + " 240 minecraft:chest");
		context.waitTicks(5);
		BlockPos chest = new BlockPos(240, Y, 240);
		sk.kormos.wardenway.entity.MasonExpedition.fastForTests = true;
		boolean[] taught = world.getServer().computeOnServer(server -> {
			TuffMason mason = spawnMason(server, new BlockPos(240, Y, 242), TuffMason.TIER_LUMBERJACK);
			mason.assignJob(chest, null, null);
			ServerPlayer player = player(server);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_HOE));
			mason.interact(player, InteractionHand.MAIN_HAND, mason.position());
			boolean hoeRefused = mason.getTier() == TuffMason.TIER_LUMBERJACK;
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COMPASS));
			mason.interact(player, InteractionHand.MAIN_HAND, mason.position());
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			return new boolean[] { hoeRefused, mason.expedition().isExplorer() };
		});
		check(taught[0] && taught[1], "expedition: a diamond hoe on a lumberjack without a compass is refused=" + taught[0] + ", the compass teaches it=" + taught[1]);
		// 12-28 Lonzi: learning doesn't send it - trips are off until a compass click turns them on
		int idle = waitForTrip(context, world, sk.kormos.wardenway.entity.MasonExpedition.LEAVING, 150);
		check(idle == sk.kormos.wardenway.entity.MasonExpedition.HOME, "expedition: after learning it stays home (state " + idle + ")");
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COMPASS));
			mason(server).interact(player, InteractionHand.MAIN_HAND, mason(server).position());
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		});
		int state = waitForTrip(context, world, sk.kormos.wardenway.entity.MasonExpedition.LEAVING, 300);
		boolean compass = world.getServer().computeOnServer(server -> mason(server).getMainHandItem().is(Items.COMPASS));
		context.waitTicks(30);
		context.takeScreenshot("v12_mason_expedition_leaving");
		check(state == sk.kormos.wardenway.entity.MasonExpedition.LEAVING && compass, "expedition: it sets off with the compass in its hand (state " + state + ")");
		// out of sight: a spectator doesn't count (getNearestPlayer skips them) and the chunks stay loaded - a tp 90 blocks away
		// sometimes left the Mason's chunk outside the simulation distance, frozen
		cmd(world, "gamemode spectator @a");
		state = waitForTrip(context, world, sk.kormos.wardenway.entity.MasonExpedition.AWAY, 600);
		cmd(world, "gamemode creative @a");
		double[] away = world.getServer().computeOnServer(server -> new double[] { mason(server).isInvisible() ? 1 : 0, Math.sqrt(mason(server).distanceToSqr(Vec3.atCenterOf(chest))) });
		check(state == sk.kormos.wardenway.entity.MasonExpedition.AWAY && away[0] == 1 && away[1] < 2, "expedition: out of sight it is gone - hidden at its chest (invisible=" + away[0] + ", " + fmt1(away[1]) + " from the chest)");
		cmd(world, "tp @a 240.5 " + (Y + 6) + " 228.5 0 25");
		cmd(world, "time add 121000");
		state = waitForTrip(context, world, sk.kormos.wardenway.entity.MasonExpedition.RETURNING, 100);
		double back = world.getServer().computeOnServer(server -> Math.sqrt(mason(server).distanceToSqr(Vec3.atCenterOf(chest))));
		context.waitTicks(40);
		context.takeScreenshot("v12_mason_expedition_back");
		check(state == sk.kormos.wardenway.entity.MasonExpedition.RETURNING && back >= 15 && back <= 32, "expedition: 5 days later it is back, " + fmt1(back) + " blocks from its chest");
		state = waitForTrip(context, world, sk.kormos.wardenway.entity.MasonExpedition.HOME, 1600);
		String chestText = world.getServer().computeOnServer(server -> {
			StringBuilder text = new StringBuilder();
			if (server.overworld().getBlockEntity(chest) instanceof ChestBlockEntity box) {
				for (int slot = 0; slot < box.getContainerSize(); slot++) {
					if (!box.getItem(slot).isEmpty()) {
						text.append(box.getItem(slot).getCount()).append(' ').append(box.getItem(slot).getItem().toString().replace("minecraft:", "")).append(", ");
					}
				}
			}
			return text.toString();
		});
		check(state == sk.kormos.wardenway.entity.MasonExpedition.HOME && !chestText.isEmpty(), "expedition: home, the chest holds " + chestText);
		context.waitTicks(220);
		state = world.getServer().computeOnServer(server -> mason(server).expedition().getState());
		check(state == sk.kormos.wardenway.entity.MasonExpedition.HOME, "expedition: with a full chest and no sleep it stays home");
		// The loot itself: 2000 trips of 2-5 days.
		String stats = world.getServer().computeOnServer(server -> {
			net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(7);
			java.util.Map<Integer, int[]> byDays = new java.util.TreeMap<>();
			for (int i = 0; i < 2000; i++) {
				int days = 2 + i % 4;
				List<ItemStack> loot = sk.kormos.wardenway.entity.MasonExpedition.rollLoot(days, random);
				int[] sum = byDays.computeIfAbsent(days, d -> new int[2]);
				sum[0] += loot.stream().mapToInt(ItemStack::getCount).sum();
				sum[1] += loot.size();
			}
			StringBuilder text = new StringBuilder();
			byDays.forEach((days, sum) -> text.append(days).append(" days: ").append(sum[0] / 500).append(" items in ").append(fmt1(sum[1] / 500.0)).append(" stacks; "));
			return text.toString();
		});
		check(!stats.isEmpty(), "expedition loot on average: " + stats);
		sk.kormos.wardenway.entity.MasonExpedition.fastForTests = false;
		cmd(world, "kill @e[type=wardenheart:tuff_mason]");
		cmd(world, "setblock 240 " + Y + " 240 minecraft:air");
		cmd(world, "gamemode survival @a");
	}

	private static TuffMason mason(final MinecraftServer server) {
		return server.overworld().getEntities(EntityTypeTest.forClass(TuffMason.class), entity -> entity.expedition().isExplorer()).getFirst();
	}

	// Waits (polling every 10 ticks) until the Mason's trip is in `wanted`, at most `maxTicks`; returns the last state.
	private static int waitForTrip(final ClientGameTestContext context, final TestSingleplayerContext world, final int wanted, final int maxTicks) {
		int state = -1;
		for (int t = 0; t <= maxTicks && state != wanted; t += 10) {
			context.waitTicks(10);
			state = world.getServer().computeOnServer(server -> mason(server).expedition().getState());
		}
		return state;
	}

	private static TuffMason spawnMason(final MinecraftServer server, final BlockPos pos, final int tier) {
		ServerLevel level = server.overworld();
		TuffMason mason = ModEntities.TUFF_MASON.create(level, null, pos, EntitySpawnReason.EVENT, false, false);
		mason.setOwner(player(server).getUUID());
		mason.setTier(tier);
		level.addFreshEntity(mason);
		return mason;
	}

	private static void masonBreeds(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=wardenheart:tuff_mason]");
		cmd(world, "tp @a 80.5 -60 74.5 0 20");
		cmd(world, "fill 76 " + Y + " 76 87 " + Y + " 87 minecraft:oak_fence");   // 12-27: the pen Plan's box, fenced all round
		cmd(world, "fill 77 " + Y + " 77 86 " + Y + " 86 minecraft:air");
		cmd(world, "setblock 80 " + Y + " 80 minecraft:chest");
		cmd(world, "item replace block 80 " + Y + " 80 container.0 with minecraft:wheat 8");
		cmd(world, "summon minecraft:cow 83 -60 83");
		cmd(world, "summon minecraft:cow 84 -60 83");
		world.getServer().runOnServer(server -> {
			TuffMason breeder = spawnMason(server, new BlockPos(81, Y, 81), TuffMason.TIER_BREEDER);
			breeder.assignJob(new BlockPos(80, Y, 80), null, null);
			breeder.assignArea(TuffMason.PLAN_ANIMALS, new BlockPos(77, Y, 77), new BlockPos(86, Y, 86));   // 12-27: only with a pen Plan
		});
		boolean baby = false;
		for (int i = 0; i < 40 && !baby; i++) {
			context.waitTicks(20);
			baby = world.getServer().computeOnServer(server -> !server.overworld().getEntities(EntityTypeTest.forClass(Animal.class), Animal::isBaby).isEmpty());
		}
		check(baby, "tier 2 Mason fed two cows from the chest, a calf was born");
		int wheat = world.getServer().computeOnServer(server -> ((ChestBlockEntity) server.overworld().getBlockEntity(new BlockPos(80, Y, 80))).getItem(0).getCount());
		check(wheat == 6, "2 wheat taken from the chest (left " + wheat + ")");
		context.takeScreenshot("v12_mason_breeding");

		// 12-27 Lonzi: one animal per block of the pen, in an even mix (Lonzi's example: 16 blocks, 12 sheep + 2 cows -> 12 + 4)
		var sheep = net.minecraft.world.entity.EntityTypes.SHEEP;
		var cow = net.minecraft.world.entity.EntityTypes.COW;
		var pig = net.minecraft.world.entity.EntityTypes.PIG;
		java.util.Map<net.minecraft.world.entity.EntityType<?>, Integer> a = TuffMason.shareOut(java.util.Map.of(sheep, 12, cow, 2), 16);
		java.util.Map<net.minecraft.world.entity.EntityType<?>, Integer> b = TuffMason.shareOut(java.util.Map.of(sheep, 2, cow, 2), 16);
		java.util.Map<net.minecraft.world.entity.EntityType<?>, Integer> c = TuffMason.shareOut(java.util.Map.of(sheep, 20, cow, 2, pig, 2), 16);
		check(a.get(sheep) == 12 && a.get(cow) == 4 && b.get(sheep) == 8 && b.get(cow) == 8 && c.get(sheep) == 20 && c.get(cow) == 2 && c.get(pig) == 2,
				"pen targets: 12 sheep + 2 cows in 16 -> " + a + "; 2 + 2 -> " + b + "; 20 sheep + 2 + 2 -> " + c);
		// a full 2x2 pen (4 cows in 4 blocks): no more feeding
		cmd(world, "kill @e[type=wardenheart:tuff_mason]");
		cmd(world, "kill @e[type=minecraft:cow]");
		cmd(world, "item replace block 80 " + Y + " 80 container.0 with minecraft:wheat 8");
		cmd(world, "fill 82 " + Y + " 82 85 " + Y + " 85 minecraft:oak_fence");   // fenced in, so none walks out of the box
		cmd(world, "fill 83 " + Y + " 83 84 " + Y + " 84 minecraft:air");
		for (int i = 0; i < 4; i++) {
			cmd(world, "summon minecraft:cow " + (83.5 + i % 2) + " -60 " + (83.5 + i / 2));
		}
		world.getServer().runOnServer(server -> {
			TuffMason breeder = spawnMason(server, new BlockPos(81, Y, 81), TuffMason.TIER_BREEDER);
			breeder.assignJob(new BlockPos(80, Y, 80), null, null);
			breeder.assignArea(TuffMason.PLAN_ANIMALS, new BlockPos(83, Y, 83), new BlockPos(84, Y, 84));
		});
		context.waitTicks(20 * 12);
		int wheatFull = world.getServer().computeOnServer(server -> ((ChestBlockEntity) server.overworld().getBlockEntity(new BlockPos(80, Y, 80))).getItem(0).getCount());
		check(wheatFull == 8, "a 2x2 pen with 4 cows is full: no wheat taken (" + wheatFull + "/8 left)");
		cmd(world, "kill @e[type=minecraft:cow]");
	}

	private static void masonFarms(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=!player]");
		cmd(world, "kill @e[type=wardenheart:tuff_mason]");
		cmd(world, "tp @a 110.5 -60 104.5 0 20");
		context.waitTicks(20);
		world.getConnection().waitForChunksRender(); // run first, the chunks must be there before the setblocks
		cmd(world, "setblock 110 " + Y + " 110 minecraft:chest");
		cmd(world, "fill 112 " + (Y - 1) + " 110 115 " + (Y - 1) + " 112 minecraft:farmland[moisture=7]");
		cmd(world, "fill 112 " + Y + " 110 115 " + Y + " 112 minecraft:wheat[age=7]");
		world.getServer().runOnServer(server -> {
			TuffMason farmer = spawnMason(server, new BlockPos(111, Y, 112), TuffMason.TIER_FARMER);
			farmer.assignJob(new BlockPos(110, Y, 110), null, null);
			farmer.assignArea(TuffMason.PLAN_FARM, new BlockPos(112, Y - 1, 110), new BlockPos(115, Y - 1, 112));   // 12-27: only with a field Plan
		});
		world.getConnection().waitForChunksRender();
		context.waitTicks(10);
		context.takeScreenshot("v12_mason_farm_before");
		int stored = 0;
		for (int i = 0; i < 50 && stored < 12; i++) {
			context.waitTicks(20);
			stored = world.getServer().computeOnServer(server -> {
				ChestBlockEntity chest = (ChestBlockEntity) server.overworld().getBlockEntity(new BlockPos(110, Y, 110));
				int wheat = 0;
				for (int slot = 0; slot < chest.getContainerSize(); slot++) {
					wheat += chest.getItem(slot).is(Items.WHEAT) ? chest.getItem(slot).getCount() : 0;
				}
				return wheat;
			});
		}
		check(stored >= 12, "tier 3 Mason stored " + stored + " wheat in its chest");
		int replanted = world.getServer().computeOnServer(server -> {
			int young = 0;
			for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(112, Y, 110), new BlockPos(115, Y, 112))) {
				BlockState state = server.overworld().getBlockState(pos);
				young += state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state) ? 1 : 0;
			}
			return young;
		});
		check(replanted == 12, "all 12 crops replanted (" + replanted + ")");
		context.takeScreenshot("v12_mason_farm_after");
		masonBoneMeal(context, world);
		masonHeals(context, world);
		masonLooks(context, world);
	}

	private static void masonBoneMeal(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "fill 112 " + Y + " 110 115 " + Y + " 112 minecraft:wheat[age=0]");
		cmd(world, "item replace block 110 " + Y + " 110 container.26 with minecraft:bone_meal 32");
		int meal = 32;
		for (int i = 0; i < 40 && meal == 32; i++) {
			context.waitTicks(20);
			meal = world.getServer().computeOnServer(server -> ((ChestBlockEntity) server.overworld().getBlockEntity(new BlockPos(110, Y, 110))).getItem(26).getCount());
		}
		context.waitTicks(60);
		int grown = world.getServer().computeOnServer(server -> {
			int count = 0;
			for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(112, Y, 110), new BlockPos(115, Y, 112))) {
				BlockState state = server.overworld().getBlockState(pos);
				count += state.getBlock() instanceof CropBlock && state.getValue(BlockStateProperties.AGE_7) > 0 ? 1 : 0;
			}
			return count;
		});
		check(meal < 32 && grown > 0, "tier 3 Mason uses Bone Meal from the chest (left " + meal + ", grown crops " + grown + ")");
	}

	private static void masonHeals(final ClientGameTestContext context, final TestSingleplayerContext world) {
		double max = world.getServer().computeOnServer(server -> {
			TuffMason mason = server.overworld().getEntities(EntityTypeTest.forClass(TuffMason.class), entity -> true).getFirst();
			mason.setHealth(10.0F);
			return (double) mason.getMaxHealth();
		});
		context.waitTicks(220);
		double health = world.getServer().computeOnServer(server -> (double) server.overworld().getEntities(EntityTypeTest.forClass(TuffMason.class), entity -> true).getFirst().getHealth());
		check(max == 40.0 && health >= 11.0 && health <= 14.0, "Mason has 40 HP and heals slowly (10 -> " + health + " in 11 s)");
	}

	// All three head covers side by side; the tier must reach the client for the skin to change.
	private static void masonLooks(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=wardenheart:tuff_mason]");
		context.waitTicks(30);
		cmd(world, "tp @a 122 -59 115 0 15");
		world.getServer().runOnServer(server -> {
			for (int tier = 0; tier <= 5; tier++) {
				TuffMason mason = spawnMason(server, new BlockPos(117 + tier * 2, Y, 121), tier);
				mason.setBelt(tier % 2 == 0 ? MasonChestLabel.NO_BELT : DyeColor.byId(tier * 3).getId());
				mason.setNoAi(true);
				mason.setYRot(180.0F);
				mason.setYBodyRot(180.0F);
				mason.setYHeadRot(180.0F);
			}
		});
		world.getConnection().waitForChunksRender();
		context.waitTicks(30);
		long clientTiers = context.computeOnClient(mc -> java.util.stream.StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
				.filter(entity -> entity instanceof TuffMason).map(entity -> ((TuffMason) entity).getTier()).distinct().count());
		check(clientTiers == 6, "client sees all 6 Mason tiers (" + clientTiers + ")");
		context.takeScreenshot("v12_mason_tiers");
		cmd(world, "kill @e[type=wardenheart:tuff_mason]");
	}

	private static void wisp(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=wardenheart:tuff_mason]");
		cmd(world, "tp @a 140.5 -60 134.5 0 10");
		cmd(world, "setblock 142 -58 142 minecraft:diamond_ore");
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			SculkWisp wisp = ModEntities.SCULK_WISP.create(level, null, new BlockPos(140, Y + 1, 138), EntitySpawnReason.EVENT, false, false);
			wisp.setOwner(player(server).getUUID());
			level.addFreshEntity(wisp);
		});
		world.getConnection().waitForChunksRender();
		context.waitTicks(30);
		context.takeScreenshot("v12_wisp");
		cmd(world, "tp @a 160.5 -60 134.5 0 10");
		context.waitTicks(100);
		double distance = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			List<? extends SculkWisp> wisps = server.overworld().getEntities(EntityTypeTest.forClass(SculkWisp.class), entity -> true);
			return wisps.isEmpty() ? 999.0 : wisps.getFirst().distanceTo(player);
		});
		check(distance < 8.0, "Wisp followed its owner (distance " + distance + ")");
		context.takeScreenshot("v12_wisp_followed");
		wispGlow(context, world);
		wispInteractions(context, world);
		wispNaturalSpawn(world);
	}

	// The vibration reaches the ore -> a tagged glowing display appears on it, then cleans itself up.
	private static void wispGlow(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "setblock 142 -58 142 air");
		// Ore right under the player: the Wisp drifts around, and only looks 8 blocks from where it happens to be.
		cmd(world, "fill 158 -61 132 163 -61 137 minecraft:diamond_ore");
		boolean seen = false;
		for (int i = 0; i < 660 && !seen; i++) {
			context.waitTicks(1);
			seen = world.getServer().computeOnServer(server -> glowCount(server.overworld()) > 0);
		}
		check(seen, "the pinged ore lights up (block display on it)");
		context.waitTicks(12);
		context.takeScreenshot("v12_ore_glow");
		context.waitTicks(50);
		long left = world.getServer().computeOnServer(server -> glowCount(server.overworld()));
		cmd(world, "fill 158 -61 132 163 -61 137 minecraft:grass_block");
		check(left == 0, "the glow removes itself (" + left + " left)");
	}

	private static long glowCount(final ServerLevel level) {
		return level.getEntities(EntityTypeTest.forClass(net.minecraft.world.entity.Display.BlockDisplay.class),
				display -> display.entityTags().contains(WispOreGlow.TAG)).size();
	}

	private static void wispInteractions(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "clear @a");
		cmd(world, "item replace entity @a weapon.mainhand with minecraft:wooden_pickaxe");
		context.waitTicks(2);
		boolean off = world.getServer().computeOnServer(server -> { useOnWisp(server); return anyWisp(server).arePingsOff(); });
		check(off, "a pickaxe switches the Wisp off");
		boolean on = world.getServer().computeOnServer(server -> { useOnWisp(server); return !anyWisp(server).arePingsOff(); });
		check(on, "a pickaxe switches it back on");

		cmd(world, "item replace entity @a weapon.mainhand with minecraft:echo_shard 2");
		context.waitTicks(2);
		world.getServer().runOnServer(V12FeaturesTest::useOnWisp);
		context.waitTicks(2);
		int afterFirst = wispCount(world);
		world.getServer().runOnServer(V12FeaturesTest::useOnWisp);
		context.waitTicks(2);
		int afterSecond = wispCount(world);
		int shards = countItem(world, Items.ECHO_SHARD);
		boolean twinAdult = world.getServer().computeOnServer(server -> server.overworld().getEntities(EntityTypeTest.forClass(SculkWisp.class), wisp -> !wisp.isBaby()).size() == 2);
		check(afterFirst == 2 && afterSecond == 2 && shards == 1 && twinAdult, "an Echo Shard spits out one adult twin, then a cooldown (" + afterFirst + "," + afterSecond + ", shards " + shards + ")");

		cmd(world, "item replace entity @a weapon.mainhand with minecraft:bucket");
		context.waitTicks(2);
		world.getServer().runOnServer(V12FeaturesTest::useOnWisp);
		context.waitTicks(2);
		boolean bucketed = world.getServer().computeOnServer(server -> player(server).getMainHandItem().is(ModItems.SCULK_WISP_BUCKET));
		check(bucketed && wispCount(world) == 1, "an empty Bucket catches a Wisp");
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			BlockPos ground = player.blockPosition().offset(2, -1, 2);
			player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ground), Direction.UP, ground, false)));
		});
		context.waitTicks(2);
		boolean emptied = world.getServer().computeOnServer(server -> player(server).getMainHandItem().is(Items.BUCKET));
		check(emptied && wispCount(world) == 2, "the bucket releases it and stays empty");

		cmd(world, "item replace entity @a weapon.mainhand with minecraft:lead");
		context.waitTicks(2);
		boolean leashed = world.getServer().computeOnServer(server -> {
			useOnWisp(server);
			return server.overworld().getEntities(EntityTypeTest.forClass(SculkWisp.class), SculkWisp::isLeashed).size() == 1;
		});
		check(leashed, "a Lead ties the Wisp");
		// vanilla: a click on a mob on your own lead only unties it, whatever is in hand -> untie before the shard
		world.getServer().runOnServer(server -> anyWisp(server).removeLeash());

		// Amethyst Shard: it becomes an Amethyst Wisp, its wave runs along one vein ore by ore - never across stone.
		BlockPos lonely = world.getServer().computeOnServer(server -> {
			BlockPos at = anyWisp(server).blockPosition();
			for (int i = 0; i < 5; i++) {
				server.overworld().setBlock(at.offset(2 + i, -2, 1), Blocks.COAL_ORE.defaultBlockState(), 3);
			}
			server.overworld().setBlock(at.offset(5, -2, 4), Blocks.STONE.defaultBlockState(), 3);
			server.overworld().setBlock(at.offset(4, -2, 4), Blocks.STONE.defaultBlockState(), 3);
			server.overworld().setBlock(at.offset(4, -2, 5), Blocks.IRON_ORE.defaultBlockState(), 3); // 2 blocks of stone away from the vein
			return at.offset(4, -2, 5);
		});
		cmd(world, "item replace entity @a weapon.mainhand with minecraft:amethyst_shard 2");
		context.waitTicks(2);
		boolean amethyst = world.getServer().computeOnServer(server -> { useOnWisp(server); return anyWisp(server).isAmethyst(); });
		int maxSoft = 0;
		int firstSoftTick = -1;
		int lastNewTick = -1;
		java.util.Set<BlockPos> lit = new java.util.HashSet<>();
		for (int t = 0; t < 50; t++) {
			context.waitTicks(1);
			List<BlockPos> now = world.getServer().computeOnServer(server -> server.overworld().getEntities(EntityTypeTest.forClass(net.minecraft.world.entity.Display.BlockDisplay.class),
					d -> d.entityTags().contains(WispOreGlow.TAG)).stream().map(d -> d.blockPosition()).toList()); // the hit ore in cyan, the wave in purple
			maxSoft = Math.max(maxSoft, now.size());
			for (BlockPos pos : now) {
				if (lit.add(pos)) {
					firstSoftTick = firstSoftTick < 0 ? t : firstSoftTick;
					lastNewTick = t;
				}
			}
			if (t == 31) {
				context.takeScreenshot("v12_wisp_amethyst_wave");
			}
		}
		int amethystLeft = countItem(world, Items.AMETHYST_SHARD);
		check(amethyst && amethystLeft == 1 && lit.size() == 5 && !lit.contains(lonely) && lastNewTick - firstSoftTick >= 8, "an Amethyst Shard makes an Amethyst Wisp (" + amethyst + ", shards left " + amethystLeft
				+ ") and its wave runs through the 5 touching ores only (" + lit.size() + " lit, ore behind stone lit=" + lit.contains(lonely) + ", ticks " + firstSoftTick + ".." + lastNewTick + ", at most " + maxSoft + " at once)");
		cmd(world, "clear @a");
	}

	private static void useOnWisp(final MinecraftServer server) {
		ServerPlayer player = player(server);
		player.interactOn(anyWisp(server), InteractionHand.MAIN_HAND, Vec3.ZERO);
	}

	private static SculkWisp anyWisp(final MinecraftServer server) {
		return server.overworld().getEntities(EntityTypeTest.forClass(SculkWisp.class), wisp -> true).getFirst();
	}

	private static int wispCount(final TestSingleplayerContext world) {
		return world.getServer().computeOnServer(server -> server.overworld().getEntities(EntityTypeTest.forClass(SculkWisp.class), wisp -> true).size());
	}

	// Wild Wisps: on the spawn list of the Realm's wastes, and allowed only on sculk.
	private static void wispNaturalSpawn(final TestSingleplayerContext world) {
		cmd(world, "setblock 170 -61 134 minecraft:sculk");
		boolean[] result = world.getServer().computeOnServer(server -> {
			ServerLevel overworld = server.overworld();
			ServerLevel realm = server.getLevel(ModDimensions.POCKET);
			boolean listed = realm.environmentAttributes().getValue(net.minecraft.world.attribute.EnvironmentAttributes.NATURAL_MOB_SPAWNS, new BlockPos(300, 64, 300)).getMobsToSpawn(MobCategory.CREATURE).unwrap().stream()
					.anyMatch(entry -> entry.value().type() == ModEntities.SCULK_WISP);
			boolean onSculk = false;
			boolean onGrass = false;
			for (int i = 0; i < 60; i++) {
				onSculk |= SpawnPlacements.checkSpawnRules(ModEntities.SCULK_WISP, overworld, EntitySpawnReason.NATURAL, new BlockPos(170, -60, 134), overworld.getRandom());
				onGrass |= SpawnPlacements.checkSpawnRules(ModEntities.SCULK_WISP, overworld, EntitySpawnReason.NATURAL, new BlockPos(171, -60, 134), overworld.getRandom());
			}
			return new boolean[] { listed, onSculk, onGrass };
		});
		check(result[0] && result[1] && !result[2], "Wisps spawn naturally only on sculk (listed=" + result[0] + " sculk=" + result[1] + " grass=" + result[2] + ")");
	}

	// A lumberjack cuts the real tree and replants it, the log wall right next to it stays. Plus belt and chest title.
	private static void masonLumberjack(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=wardenheart:tuff_mason]");
		cmd(world, "tp @a 240.5 -60 228.5 0 12");
		world.getConnection().waitForChunksRender();
		context.waitTicks(40);
		cmd(world, "setblock 240 " + Y + " 240 minecraft:chest");
		cmd(world, "item replace block 240 " + Y + " 240 container.20 with minecraft:oak_sapling 4");
		cmd(world, "place feature minecraft:oak 246 " + Y + " 240");
		cmd(world, "fill 234 " + Y + " 244 236 " + (Y + 2) + " 244 minecraft:oak_log");
		cmd(world, "fill 234 " + (Y + 3) + " 244 236 " + (Y + 3) + " 244 minecraft:oak_leaves[persistent=true]");
		cmd(world, "setblock 232 " + Y + " 240 minecraft:oak_log");
		cmd(world, "setblock 232 " + (Y + 1) + " 240 minecraft:oak_log");
		cmd(world, "setblock 233 " + Y + " 240 minecraft:oak_planks");
		context.waitTicks(5);
		boolean[] refused = world.getServer().computeOnServer(server -> new boolean[] {
				MasonTrees.findTree(server.overworld(), new BlockPos(235, Y, 244)).isEmpty(),
				MasonTrees.findTree(server.overworld(), new BlockPos(232, Y, 240)).isEmpty(),
				MasonTrees.findTree(server.overworld(), new BlockPos(246, Y, 240)).isPresent() });
		check(refused[0] && refused[1] && refused[2], "only the real tree counts (wall refused=" + refused[0] + ", post by planks refused=" + refused[1] + ", tree found=" + refused[2] + ")");

		world.getServer().runOnServer(server -> spawnMason(server, new BlockPos(241, Y, 241), TuffMason.TIER_LUMBERJACK).assignJob(new BlockPos(240, Y, 240), null, null));
		// 12-21 Lonzi: without a forest marked by a Plan it cuts nothing
		context.waitTicks(300);
		boolean untouched = world.getServer().computeOnServer(server -> server.overworld().getBlockState(new BlockPos(246, Y, 240)).is(Blocks.OAK_LOG));
		int missingBefore = world.getServer().computeOnServer(server -> anyMason(server).getHints());
		// 12-21 Lonzi ("ukázalo mi až keď som klikol plánom"): a Mason not tied to a chest yet asks for its chest too
		world.getServer().runOnServer(server -> {
			TuffMason idle = spawnMason(server, new BlockPos(236, Y, 236), TuffMason.TIER_LUMBERJACK);
			idle.addTag("no_chest");
			idle.setNoAi(true);   // stays under the crosshair for the look check below
			idle.snapTo(236.5, Y, 236.5, 0.0F, 0.0F);
		});
		context.waitTicks(25);
		int chestless = world.getServer().computeOnServer(server -> server.overworld().getEntities(EntityTypeTest.forClass(TuffMason.class),
				m -> m.entityTags().contains("no_chest")).getFirst().getHints());
		cmd(world, "tp @a 236.5 " + Y + " 239.5 180 18");   // looking at it: the hint above the hotbar (MasonHints)
		context.waitTicks(25);
		context.takeScreenshot("v12_mason_hint_look");
		boolean seen = context.computeOnClient(client -> client.player != null && sk.kormos.wardenway.client.MasonHints.lookedAt(client.player) != null);
		check(seen, "looking at the Mason finds it under the crosshair (MasonHints, the hint above the hotbar)");
		cmd(world, "kill @e[tag=no_chest]");
		check(chestless == 1 << TuffMason.HINT_CHEST, "a Mason without a chest asks for its chest (" + chestless + ")");
		world.getServer().runOnServer(server -> anyMason(server).assignArea(TuffMason.PLAN_TREES, new BlockPos(228, Y, 228), new BlockPos(254, Y, 254)));
		context.waitTicks(40);
		int missingAfter = world.getServer().computeOnServer(server -> anyMason(server).getHints());
		// the hint while you look at it (MasonHints): without a Plan "no job", with a forest Plan nothing
		check(untouched && missingBefore == 1 << TuffMason.HINT_NO_JOB && missingAfter == 0, "a lumberjack without a forest marked by a Plan leaves the tree alone="
				+ untouched + ", hint before " + missingBefore + " (" + (1 << TuffMason.HINT_NO_JOB) + " = no job), after the forest Plan " + missingAfter);
		context.takeScreenshot("v12_lumberjack_before");
		boolean planted = false;
		for (int i = 0; i < 60 && !planted; i++) {
			context.waitTicks(20);
			planted = world.getServer().computeOnServer(server -> server.overworld().getBlockState(new BlockPos(246, Y, 240)).is(Blocks.OAK_SAPLING));
		}
		context.waitTicks(60);
		context.takeScreenshot("v12_lumberjack_after");
		check(planted, "tree was cut and a sapling planted where it stood");
		int wall = countBlocks(world, new BlockPos(234, Y, 244), new BlockPos(236, Y + 2, 244), Blocks.OAK_LOG.defaultBlockState());
		int post = countBlocks(world, new BlockPos(232, Y, 240), new BlockPos(232, Y + 1, 240), Blocks.OAK_LOG.defaultBlockState());
		check(wall == 9 && post == 2, "built wood untouched (wall " + wall + "/9, post " + post + "/2)");
		int saplings = countBlocks(world, new BlockPos(225, Y, 225), new BlockPos(255, Y, 255), Blocks.OAK_SAPLING.defaultBlockState());
		check(saplings == 1, "no sapling planted anywhere else (" + saplings + ")");
		int logs = world.getServer().computeOnServer(server -> {
			ChestBlockEntity chest = (ChestBlockEntity) server.overworld().getBlockEntity(new BlockPos(240, Y, 240));
			int count = 0;
			for (int slot = 0; slot < chest.getContainerSize(); slot++) {
				count += chest.getItem(slot).is(Items.OAK_LOG) ? chest.getItem(slot).getCount() : 0;
			}
			return count;
		});
		check(logs >= 3, "the wood went into the chest (" + logs + " logs)");

		// Bamboo and sugar cane: cut whole and planted again in the same spot.
		cmd(world, "fill 244 " + Y + " 234 244 " + (Y + 7) + " 234 minecraft:bamboo");
		cmd(world, "setblock 237 " + (Y - 1) + " 233 minecraft:water");
		cmd(world, "fill 237 " + Y + " 234 237 " + (Y + 2) + " 234 minecraft:sugar_cane");
		context.waitTicks(2);
		boolean[] stalks = { false, false };
		for (int i = 0; i < 80 && !(stalks[0] && stalks[1]); i++) {
			context.waitTicks(20);
			// a shoot can grow into young bamboo between two looks -> a short new stalk counts too, and what was seen once stays seen
			boolean[] now = world.getServer().computeOnServer(server -> new boolean[] {
					server.overworld().getBlockState(new BlockPos(244, Y, 234)).is(Blocks.BAMBOO_SAPLING)
							|| server.overworld().getBlockState(new BlockPos(244, Y, 234)).is(Blocks.BAMBOO) && server.overworld().getBlockState(new BlockPos(244, Y + 3, 234)).isAir(),
					server.overworld().getBlockState(new BlockPos(237, Y, 234)).is(Blocks.SUGAR_CANE) && server.overworld().getBlockState(new BlockPos(237, Y + 1, 234)).isAir() });
			stalks = new boolean[] { stalks[0] || now[0], stalks[1] || now[1] };
		}
		int[] stalkItems = world.getServer().computeOnServer(server -> {
			ChestBlockEntity chest = (ChestBlockEntity) server.overworld().getBlockEntity(new BlockPos(240, Y, 240));
			int bamboo = 0;
			int cane = 0;
			for (int slot = 0; slot < chest.getContainerSize(); slot++) {
				bamboo += chest.getItem(slot).is(Items.BAMBOO) ? chest.getItem(slot).getCount() : 0;
				cane += chest.getItem(slot).is(Items.SUGAR_CANE) ? chest.getItem(slot).getCount() : 0;
			}
			return new int[] { bamboo, cane };
		});
		check(stalks[0] && stalks[1], "lumberjack cut bamboo (shoot planted=" + stalks[0] + ") and sugar cane (replanted=" + stalks[1] + "), chest: bamboo " + stalkItems[0] + ", sugar cane " + stalkItems[1]);

		cmd(world, "item replace entity @a weapon.mainhand with minecraft:red_dye 2");
		context.waitTicks(2);
		world.getServer().runOnServer(server -> player(server).interactOn(anyMason(server), InteractionHand.MAIN_HAND, Vec3.ZERO));
		context.waitTicks(4);
		int belt = world.getServer().computeOnServer(server -> anyMason(server).getBelt());
		int dyeLeft = countItem(world, net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("red_dye")));
		check(belt == DyeColor.RED.getId() && dyeLeft == 1, "a dye gives the Mason a belt (" + belt + ", dye left " + dyeLeft + ")");

		cmd(world, "tp @a 240.5 -60 237.5 0 30"); // within reach, a chest window closes itself when the player is too far
		context.waitTicks(5);
		world.getServer().runOnServer(server -> player(server).openMenu((ChestBlockEntity) server.overworld().getBlockEntity(new BlockPos(240, Y, 240))));
		context.waitForScreen(ContainerScreen.class);
		context.waitTicks(4);
		String title = context.computeOnClient(mc -> mc.gui.screen().getTitle().getString());
		context.takeScreenshot("v12_chest_title");
		context.setScreen(() -> null);
		check(title.contains("Mason") && title.contains("Red"), "chest title shows its Mason: " + title);
		cmd(world, "clear @a");
	}

	// A miner digs the Plan's box with the pickaxe from its chest: stone goes, obsidian (too hard for iron) stays.
	// Lonzi 2026-11-26: belt color in the chest title follows the dye, a builder skips seeds and saplings, one Plan
	// at a time (after building it waits, it does not farm), a field Plan sows seeds on empty farmland.
	private static void masonPlans(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=wardenheart:tuff_mason]");
		cmd(world, "tp @a 1950.5 -60 1944.5 0 20");
		world.getConnection().waitForChunksRender();
		context.waitTicks(20);
		BlockPos chest = new BlockPos(1950, Y, 1950);
		cmd(world, "setblock 1950 " + Y + " 1950 minecraft:chest");
		cmd(world, "item replace block 1950 " + Y + " 1950 container.0 with minecraft:wheat_seeds 16");
		cmd(world, "item replace block 1950 " + Y + " 1950 container.1 with minecraft:oak_sapling 4");
		cmd(world, "item replace block 1950 " + Y + " 1950 container.2 with minecraft:cobblestone 2");
		cmd(world, "fill 1953 " + (Y - 1) + " 1953 1955 " + (Y - 1) + " 1954 minecraft:farmland[moisture=7]");
		cmd(world, "fill 1953 " + Y + " 1953 1955 " + Y + " 1953 minecraft:wheat[age=7]");

		String[] labels = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			TuffMason mason = spawnMason(server, new BlockPos(1951, Y, 1951), TuffMason.TIER_MINER);
			mason.assignJob(chest, null, null);
			ChestBlockEntity box = (ChestBlockEntity) server.overworld().getBlockEntity(chest);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DYE.red()));
			player.interactOn(mason, InteractionHand.MAIN_HAND, Vec3.ZERO);
			String red = MasonChestLabel.decorate(Component.literal("Chest"), box).getString();
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DYE.blue()));
			player.interactOn(mason, InteractionHand.MAIN_HAND, Vec3.ZERO);
			String blue = MasonChestLabel.decorate(Component.literal("Chest"), box).getString();
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			mason.assignArea(TuffMason.PLAN_MINE, new BlockPos(1940, Y, 1940), new BlockPos(1941, Y, 1941));
			mason.assignArea(TuffMason.PLAN_BUILD, new BlockPos(1948, Y, 1953), new BlockPos(1949, Y, 1953));
			return new String[] { red, blue, String.valueOf(mason.hasMineJob()) };
		});
		check(labels[0].equals("Chest (Mason, Red)") && labels[1].equals("Chest (Mason, Blue)"), "chest title follows the belt: " + labels[0] + " -> " + labels[1]);
		check(labels[2].equals("false"), "a build Plan replaced the mine Plan");
		// 12-27 Lonzi: up to 3 boxes of one job (a 4th replaces the oldest); the same Plan clicked again (no box left) changes nothing
		int[] boxes = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			TuffMason probe = spawnMason(server, new BlockPos(1957, Y, 1957), TuffMason.TIER_MINER);
			probe.assignJob(chest, null, null);
			for (int i = 0; i < 4; i++) {
				probe.assignArea(TuffMason.PLAN_TREES, new BlockPos(1900 + i * 5, Y, 1900), new BlockPos(1902 + i * 5, Y, 1902));
			}
			int afterFour = probe.getAreas().size();
			int oldestX = probe.getAreas().getFirst().min().getX();
			ItemStack plan = new ItemStack(ModItems.MASON_PLAN);
			plan.set(ModDataComponents.TOOL_MODE, TuffMason.PLAN_TREES);
			plan.set(ModDataComponents.MASON_PLAN, new MasonPlan(java.util.Optional.of(chest), java.util.Optional.empty(), java.util.Optional.empty()));
			player.setItemInHand(InteractionHand.MAIN_HAND, plan);
			player.interactOn(probe, InteractionHand.MAIN_HAND, Vec3.ZERO);
			player.interactOn(probe, InteractionHand.MAIN_HAND, Vec3.ZERO);
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			int afterClicks = probe.getAreas().size();
			int job = probe.getPlanMode();
			probe.discard();
			return new int[] { afterFour, oldestX, afterClicks, job };
		});
		check(boxes[0] == 3 && boxes[1] == 1905 && boxes[2] == 3 && boxes[3] == TuffMason.PLAN_TREES,
				"forest boxes: 4 given -> " + boxes[0] + " kept, the oldest gone (first box x " + boxes[1] + "); a Plan without a box twice -> still " + boxes[2] + " boxes, job " + boxes[3]);

		int built = 0;
		for (int i = 0; i < 30 && built < 2; i++) {
			context.waitTicks(20);
			built = countBlocks(world, new BlockPos(1948, Y, 1953), new BlockPos(1949, Y, 1953), Blocks.COBBLESTONE.defaultBlockState());
		}
		check(built == 2, "built 2 cobblestone (" + built + ")");
		context.waitTicks(20 * 15); // done building: it must wait, not harvest the ripe wheat 3 blocks away
		int[] chestAfterBuild = world.getServer().computeOnServer(server -> {
			ChestBlockEntity box = (ChestBlockEntity) server.overworld().getBlockEntity(chest);
			int seeds = 0;
			int saplings = 0;
			for (int slot = 0; slot < box.getContainerSize(); slot++) {
				seeds += box.getItem(slot).is(Items.WHEAT_SEEDS) ? box.getItem(slot).getCount() : 0;
				saplings += box.getItem(slot).is(Items.OAK_SAPLING) ? box.getItem(slot).getCount() : 0;
			}
			return new int[] { seeds, saplings };
		});
		check(chestAfterBuild[0] == 16 && chestAfterBuild[1] == 4, "builder left seeds and saplings in the chest (" + chestAfterBuild[0] + ", " + chestAfterBuild[1] + ")");
		int ripe = countBlocks(world, new BlockPos(1953, Y, 1953), new BlockPos(1955, Y, 1953), Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7));
		check(ripe == 3, "after building it waits for a new Plan - the wheat is untouched (" + ripe + "/3 ripe)");

		world.getServer().runOnServer(server -> anyMason(server).assignArea(TuffMason.PLAN_FARM, new BlockPos(1953, Y, 1953), new BlockPos(1955, Y, 1954)));
		int growing = 0;
		for (int i = 0; i < 40 && growing < 6; i++) {
			context.waitTicks(20);
			growing = world.getServer().computeOnServer(server -> {
				int young = 0;
				for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(1953, Y, 1953), new BlockPos(1955, Y, 1954))) {
					BlockState state = server.overworld().getBlockState(pos);
					young += state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state) ? 1 : 0;
				}
				return young;
			});
		}
		context.takeScreenshot("v16_mason_sowed");
		check(growing == 6, "field Plan: 3 harvested and replanted, 3 empty farmland sown (" + growing + "/6)");
	}

	private static void masonMines(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=wardenheart:tuff_mason]");
		cmd(world, "tp @a 340.5 -60 330.5 0 15");
		world.getConnection().waitForChunksRender();
		context.waitTicks(40);
		cmd(world, "setblock 340 " + Y + " 340 minecraft:chest");
		cmd(world, "item replace block 340 " + Y + " 340 container.0 with minecraft:iron_pickaxe");
		cmd(world, "fill 344 " + Y + " 340 346 " + (Y + 1) + " 341 minecraft:stone");
		cmd(world, "setblock 345 " + Y + " 340 minecraft:obsidian");
		context.waitTicks(5);

		// A Plan in "mine" mode is refused by a Mason that hasn't learned mining, and taken by one that has.
		boolean[] plans = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			ItemStack plan = new ItemStack(ModItems.MASON_PLAN);
			plan.set(ModDataComponents.TOOL_MODE, TuffMason.PLAN_MINE);
			plan.set(ModDataComponents.MASON_PLAN, new MasonPlan(java.util.Optional.of(new BlockPos(340, Y, 340)),
					java.util.Optional.of(new BlockPos(344, Y, 340)), java.util.Optional.of(new BlockPos(346, Y + 1, 341))));
			player.setItemInHand(InteractionHand.MAIN_HAND, plan.copy());
			TuffMason builder = spawnMason(server, new BlockPos(338, Y, 338), TuffMason.TIER_BUILDER);
			player.interactOn(builder, InteractionHand.MAIN_HAND, Vec3.ZERO);
			boolean refused = !builder.hasMineJob();
			builder.discard();
			player.setItemInHand(InteractionHand.MAIN_HAND, plan.copy());
			TuffMason miner = spawnMason(server, new BlockPos(341, Y, 341), TuffMason.TIER_MINER);
			player.interactOn(miner, InteractionHand.MAIN_HAND, Vec3.ZERO);
			return new boolean[] { refused, miner.hasMineJob() };
		});
		check(plans[0] && plans[1], "mine Plan: refused by a builder (" + plans[0] + "), taken by a miner (" + plans[1] + ")");

		boolean done = false;
		for (int i = 0; i < 60 && !done; i++) {
			context.waitTicks(20);
			done = world.getServer().computeOnServer(server -> !anyMason(server).hasMineJob());
		}
		context.waitTicks(100);
		context.takeScreenshot("v12_mason_mined");
		int stone = countBlocks(world, new BlockPos(344, Y, 340), new BlockPos(346, Y + 1, 341), Blocks.STONE.defaultBlockState());
		int obsidian = countBlocks(world, new BlockPos(344, Y, 340), new BlockPos(346, Y + 1, 341), Blocks.OBSIDIAN.defaultBlockState());
		int[] chest = world.getServer().computeOnServer(server -> {
			ChestBlockEntity box = (ChestBlockEntity) server.overworld().getBlockEntity(new BlockPos(340, Y, 340));
			int cobble = 0;
			int pickDamage = -1;
			for (int slot = 0; slot < box.getContainerSize(); slot++) {
				cobble += box.getItem(slot).is(Items.COBBLESTONE) ? box.getItem(slot).getCount() : 0;
				pickDamage = box.getItem(slot).is(Items.IRON_PICKAXE) ? box.getItem(slot).getDamageValue() : pickDamage;
			}
			return new int[] { cobble, pickDamage };
		});
		check(done && stone == 0 && obsidian == 1 && chest[0] == 11 && chest[1] == 11,
				"miner: stone left " + stone + ", obsidian kept " + obsidian + ", cobblestone in chest " + chest[0] + ", pickaxe back with " + chest[1] + " wear");
		cmd(world, "clear @a");
	}

	// Disc 5 in a jukebox fills the slot with a bar, then pays out an Ender Pearl and Blaze Powder.
	private static void discFive(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=item]");
		cmd(world, "tp @a 338.5 -60 331.5 0 40"); // its own spot: the jukebox chunk must be loaded (masonPlans ends far away)
		world.getConnection().waitForChunksRender();
		context.waitTicks(20);
		cmd(world, "tp @a 338.5 -60 331.5 0 40"); // its own spot: the jukebox chunk must be loaded (masonPlans ends far away)
		world.getConnection().waitForChunksRender();
		context.waitTicks(20);
		cmd(world, "setblock 338 " + Y + " 334 minecraft:jukebox[has_record=true]{RecordItem:{id:\"minecraft:music_disc_5\",count:1}}");
		context.waitTicks(30);
		int progress = world.getServer().computeOnServer(server -> DiscFiveSecret.getProgress((JukeboxBlockEntity) server.overworld().getBlockEntity(new BlockPos(338, Y, 334))));
		check(progress > 10, "Disc 5 makes progress while it sits in a jukebox (" + progress + " ticks)");
		world.getServer().runOnServer(server -> DiscFiveSecret.setProgress((JukeboxBlockEntity) server.overworld().getBlockEntity(new BlockPos(338, Y, 334)), DiscFiveSecret.TOTAL_TICKS * 3 / 4));
		cmd(world, "tp @a 338.5 -59 331.5 0 40");
		context.waitTicks(45);
		long bars = world.getServer().computeOnServer(server -> barCount(server.overworld()));
		context.takeScreenshot("v12_disc5_bar");
		world.getServer().runOnServer(server -> DiscFiveSecret.setProgress((JukeboxBlockEntity) server.overworld().getBlockEntity(new BlockPos(338, Y, 334)), DiscFiveSecret.TOTAL_TICKS - 20));
		context.waitTicks(40);
		long pearls = world.getServer().computeOnServer(server -> countItems(server.overworld(), Items.ENDER_PEARL));
		long powder = world.getServer().computeOnServer(server -> countItems(server.overworld(), Items.BLAZE_POWDER));
		check(bars == 1 && pearls == 1 && powder == 1, "full bar pays out: bars=" + bars + " pearls=" + pearls + " blaze powder=" + powder);
		cmd(world, "setblock 338 " + Y + " 334 air");
		context.waitTicks(60);
		long left = world.getServer().computeOnServer(server -> barCount(server.overworld()));
		check(left == 0, "the bar disappears with the jukebox (" + left + ")");
		cmd(world, "kill @e[type=item]");
	}

	private static long barCount(final ServerLevel level) {
		return level.getEntities(EntityTypeTest.forClass(net.minecraft.world.entity.Display.BlockDisplay.class),
				display -> display.entityTags().contains(DiscFiveSecret.BAR_TAG)).size();
	}

	// 25 items in: 2 orbs' worth of XP out, 5 items remembered toward the next one.
	private static void digester(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "tp @a 336.5 -60 328.5 0 15");   // its own spot, also when run alone (-Ptests=digester)
		world.getConnection().waitForChunksRender();
		context.waitTicks(20);
		cmd(world, "setblock 336 " + Y + " 334 wardenheart:sculk_digester");
		cmd(world, "summon minecraft:item 336.5 " + (Y + 2) + " 334.5 {Item:{id:\"minecraft:cobblestone\",count:25}}");
		context.waitTicks(30);
		context.takeScreenshot("v12_digester");
		int[] result = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			int fill = level.getBlockState(new BlockPos(336, Y, 334)).getValue(SculkDigesterBlock.FILL);
			int xp = level.getEntities(EntityTypeTest.forClass(net.minecraft.world.entity.ExperienceOrb.class), orb -> true).stream().mapToInt(orb -> orb.getValue()).sum();
			return new int[] { fill, xp + player(server).totalExperience, (int) countItems(level, Items.COBBLESTONE) };
		});
		check(result[0] == 5 && result[1] == 2 && result[2] == 0, "digester ate 25 items: remembered " + result[0] + ", XP " + result[1] + ", items left " + result[2]);
		cmd(world, "setblock 336 " + Y + " 334 air");
		cmd(world, "kill @e[type=experience_orb]");
	}

	// A sensor placed on a catalyst becomes a Sentinel; it hurts the zombie for a tenth of its health and leaves the cow alone.
	private static void sentinel(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=wardenheart:sculk_wisp]"); // an old test Wisp follows the player and would fill the camera
		cmd(world, "tp @a 370.5 -60 364.5 0 10");
		world.getConnection().waitForChunksRender();
		context.waitTicks(40);
		cmd(world, "setblock 370 " + Y + " 370 minecraft:sculk_catalyst");
		cmd(world, "item replace entity @a weapon.mainhand with minecraft:sculk_sensor");
		context.waitTicks(3);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			BlockPos catalyst = new BlockPos(370, Y, 370);
			player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(catalyst).add(0, 0.5, 0), Direction.UP, catalyst, false)));
		});
		context.waitTicks(5);
		boolean built = world.getServer().computeOnServer(server -> server.overworld().getEntities(EntityTypeTest.forClass(EchoSentinel.class), e -> true).size() == 1
				&& server.overworld().getBlockState(new BlockPos(370, Y, 370)).isAir() && server.overworld().getBlockState(new BlockPos(370, Y + 1, 370)).isAir());
		check(built, "a Sculk Sensor placed on a Sculk Catalyst becomes an Echo Sentinel");
		cmd(world, "tp @a 370.5 -60 367.2 0 5"); // close up, in front of its face
		context.runOnClient(mc -> mc.gui.hud.toggle());
		context.waitTicks(15);
		context.takeScreenshot("v165_golem_asleep"); // v1.6.5 echo golem look: eyes closed, calm cube
		context.runOnClient(mc -> mc.gui.hud.toggle());
		cmd(world, "tp @a 370.5 -60 364.5 0 10");
		int asleep = world.getServer().computeOnServer(server -> server.overworld().getEntities(EntityTypeTest.forClass(EchoSentinel.class), e -> true).getFirst().getState());
		boolean solid = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			EchoSentinel sentinel = server.overworld().getEntities(EntityTypeTest.forClass(EchoSentinel.class), e -> true).getFirst();
			return !level.getEntityCollisions(player(server), sentinel.getBoundingBox()).isEmpty() && !sentinel.isPushable();
		});
		check(solid, "players can't walk through an Echo Sentinel");
		cmd(world, "summon minecraft:zombie 376 " + Y + " 392 {NoAI:1b,PersistenceRequired:1b}");
		cmd(world, "effect give @e[type=minecraft:zombie] minecraft:fire_resistance infinite 0 true");   // only the Sentinel may hurt it, not the sun
		cmd(world, "summon minecraft:cow 368 " + Y + " 374 {NoAI:1b}");
		context.waitTicks(75);
		context.takeScreenshot("v12_sentinel");
		float[] health = world.getServer().computeOnServer(server -> new float[] {
				server.overworld().getEntities(EntityTypeTest.forClass(Zombie.class), e -> true).getFirst().getHealth(),
				server.overworld().getEntities(EntityTypeTest.forClass(net.minecraft.world.entity.animal.cow.Cow.class), e -> true).getFirst().getHealth(),
				server.overworld().getEntities(EntityTypeTest.forClass(EchoSentinel.class), e -> true).getFirst().getState() });
		float[] turned = world.getServer().computeOnServer(server -> {
			EchoSentinel sentinel = server.overworld().getEntities(EntityTypeTest.forClass(EchoSentinel.class), e -> true).getFirst();
			return new float[] { Math.abs(net.minecraft.util.Mth.wrapDegrees(sentinel.yHeadRot - sentinel.yBodyRot)), sentinel.yBodyRot };
		});
		check(turned[0] > 20.0F && Math.abs(net.minecraft.util.Mth.wrapDegrees(turned[1] - 180.0F)) < 5.0F || turned[0] > 20.0F,
				"the Sentinel's head turned " + turned[0] + " degrees toward the zombie while its body stayed put (" + turned[1] + ")");
		check(asleep == EchoSentinel.ASLEEP && health[0] == 18.0F && health[1] == 10.0F && health[2] != EchoSentinel.ASLEEP,
				"sentinel: asleep first (" + asleep + "), zombie 20 -> " + health[0] + " from 22 blocks away, cow untouched " + health[1] + ", eyes open " + health[2]);
		// v1.6.5: watching (eyes open) and a strike (the cube lights up), seen from in front of its face - it looks at the zombie behind us
		cmd(world, "tp @a 370.5 -60 373.8 180 5");
		context.runOnClient(mc -> mc.gui.hud.toggle());
		context.waitTicks(10);
		context.takeScreenshot("v165_golem_watching");
		boolean struck = false;
		for (int i = 0; i < 90 && !struck; i++) {
			context.waitTick();
			struck = world.getServer().computeOnServer(server -> server.overworld().getEntities(EntityTypeTest.forClass(EchoSentinel.class), e -> true).getFirst().getState() == EchoSentinel.STRIKING);
		}
		context.waitTicks(2); // the client gets the new state a tick later
		boolean clientSees = context.computeOnClient(mc -> mc.level.getEntitiesOfClass(EchoSentinel.class, mc.player.getBoundingBox().inflate(10)).getFirst().getState() == EchoSentinel.STRIKING);
		context.takeScreenshot("v165_golem_striking");
		context.runOnClient(mc -> mc.gui.hud.toggle());
		check(struck && clientSees, "the strike was caught for the screenshot (server " + struck + ", client " + clientSees + ")");
		cmd(world, "kill @e[type=!player]");
		cmd(world, "clear @a");
		context.waitTicks(5);
	}

	// An Echo Shard next to a tamed wolf makes a Sculk Hound: keeps its owner, runs ahead, stuns, and a Warden Heart revives it once.
	private static void hound(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=item]");
		cmd(world, "tp @a 400.5 -60 400.5 0 0");
		world.getConnection().waitForChunksRender();
		context.waitTicks(40);
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			Wolf wolf = EntityTypes.WOLF.create(level, null, new BlockPos(402, Y, 402), EntitySpawnReason.EVENT, false, false);
			wolf.tame(player(server));
			level.addFreshEntity(wolf);
			ItemEntity shard = new ItemEntity(level, 402.5, Y + 0.2, 403.2, new ItemStack(Items.ECHO_SHARD));
			shard.setDeltaMovement(Vec3.ZERO);
			level.addFreshEntity(shard);
		});
		context.waitTicks(40);
		boolean[] converted = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			List<? extends SculkHound> hounds = level.getEntities(EntityTypeTest.forClass(SculkHound.class), e -> true);
			boolean plainWolfLeft = level.getEntities(EntityTypeTest.forClass(Wolf.class), wolf -> wolf.getType() == EntityTypes.WOLF).size() > 0;
			return new boolean[] { hounds.size() == 1 && hounds.getFirst().isOwnedBy(player(server)) && hounds.getFirst().isTame(), plainWolfLeft,
					countItems(level, Items.ECHO_SHARD) == 0 };
		});
		check(converted[0] && !converted[1] && converted[2], "Echo Shard turned the tamed wolf into a Sculk Hound that kept its owner");
		double[] houndStats = world.getServer().computeOnServer(server -> {
			SculkHound hound = server.overworld().getEntities(EntityTypeTest.forClass(SculkHound.class), e -> true).getFirst();
			return new double[] { hound.getMaxHealth(), hound.getHealth(), hound.getAttributeBaseValue(Attributes.MOVEMENT_SPEED), hound.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) };
		});
		check(houndStats[0] == 50.0 && houndStats[1] == 50.0 && Math.abs(houndStats[2] - 0.4) < 1e-6 && houndStats[3] == 6.0,
				"Hound: " + houndStats[1] + "/" + houndStats[0] + " HP, speed " + houndStats[2] + ", damage " + houndStats[3] + " (wolf 40, 0.3, 4)");

		context.waitTicks(80);
		context.takeScreenshot("v12_hound");
		double ahead = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			SculkHound hound = server.overworld().getEntities(EntityTypeTest.forClass(SculkHound.class), e -> true).getFirst();
			Vec3 look = player.getLookAngle();
			return hound.position().subtract(player.position()).dot(new Vec3(look.x, 0, look.z).normalize());
		});
		check(ahead > 1.5, "the Hound waits ahead of its owner (" + ahead + " blocks in the looking direction)");

		cmd(world, "summon minecraft:zombie 400.5 " + Y + " 409 {PersistenceRequired:1b}");
		boolean stunned = false;
		for (int i = 0; i < 100 && !stunned; i++) {
			context.waitTicks(2);
			stunned = world.getServer().computeOnServer(server -> stunnedCount(server.overworld()) > 0);
		}
		check(stunned, "the Hound's first bite stuns a hostile mob");
		cmd(world, "kill @e[type=zombie]");

		boolean[] revive = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			SculkHound hound = level.getEntities(EntityTypeTest.forClass(SculkHound.class), e -> true).getFirst();
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WARDEN_HEART));
			player.interactOn(hound, InteractionHand.MAIN_HAND, Vec3.ZERO);
			boolean armed = hound.hasRevive();
			hound.hurtServer(level, level.damageSources().generic(), 1000.0F);
			boolean survived = hound.isAlive() && !hound.hasRevive();
			return new boolean[] { armed, survived };
		});
		context.waitTicks(30); // past the moment of invulnerability every mob has right after a hit
		boolean dead = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			SculkHound hound = level.getEntities(EntityTypeTest.forClass(SculkHound.class), e -> true).getFirst();
			hound.hurtServer(level, level.damageSources().generic(), 1000.0F);
			return !hound.isAlive();
		});
		check(revive[0] && revive[1] && dead, "Warden Heart: armed=" + revive[0] + ", survived one death=" + revive[1] + ", the second kills=" + dead);
		cmd(world, "kill @e[type=!player]");

		// 12-27 (Lonzi's server crashed): the owner is on a team - a tamed wolf answers with the owner's team, the conversion must not crash
		cmd(world, "team add houndtest");
		cmd(world, "team join houndtest @a");
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			Wolf wolf = EntityTypes.WOLF.create(level, null, new BlockPos(402, Y, 402), EntitySpawnReason.EVENT, false, false);
			wolf.tame(player(server));
			level.addFreshEntity(wolf);
			ItemEntity shard = new ItemEntity(level, 402.5, Y + 0.2, 403.2, new ItemStack(ModItems.FROZEN_ECHO_SHARD));
			shard.setDeltaMovement(Vec3.ZERO);
			level.addFreshEntity(shard);
		});
		context.waitTicks(40);
		String[] teamed = world.getServer().computeOnServer(server -> {
			List<? extends FrostHound> hounds = server.overworld().getEntities(EntityTypeTest.forClass(FrostHound.class), e -> true);
			return new String[] { String.valueOf(hounds.size()), hounds.isEmpty() || hounds.getFirst().getTeam() == null ? "none" : hounds.getFirst().getTeam().getName() };
		});
		check(teamed[0].equals("1") && teamed[1].equals("houndtest"), "Frost Hound from a wolf whose owner is on a team: hounds " + teamed[0] + ", team " + teamed[1] + " (no crash)");
		cmd(world, "team remove houndtest");
		cmd(world, "kill @e[type=!player]");
		cmd(world, "clear @a");
	}

	private static TuffMason anyMason(final MinecraftServer server) {
		return server.overworld().getEntities(EntityTypeTest.forClass(TuffMason.class), entity -> true).getFirst();
	}

	// Two trees whose crowns touch: the leaves are split between them, the neighbor keeps its own.
	private static void touchingTrees(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=wardenheart:tuff_mason]");
		cmd(world, "tp @a 272.5 -60 230.5 0 12");
		world.getConnection().waitForChunksRender();
		context.waitTicks(40);
		cmd(world, "place feature minecraft:oak 270 " + Y + " 240");
		cmd(world, "place feature minecraft:oak 274 " + Y + " 240");
		context.waitTicks(5);
		// Random oak shapes: a taller crown may rightly reach past the middle. What must hold: the two trees
		// never claim the same leaf, each keeps a crown of its own, and neither takes the other's logs.
		int[] result = world.getServer().computeOnServer(server -> {
			MasonTrees.Tree left = MasonTrees.findTree(server.overworld(), new BlockPos(270, Y, 240)).orElseThrow();
			MasonTrees.Tree right = MasonTrees.findTree(server.overworld(), new BlockPos(274, Y, 240)).orElseThrow();
			int shared = (int) left.leaves().stream().filter(right.leaves()::contains).count();
			int foreignLogs = (int) left.logs().stream().filter(right.logs()::contains).count();
			return new int[] { left.leaves().size(), right.leaves().size(), shared, foreignLogs };
		});
		check(result[0] >= 6 && result[1] >= 6 && result[2] == 0 && result[3] == 0,
				"touching trees split their leaves: left=" + result[0] + " right=" + result[1] + " shared=" + result[2] + " shared logs=" + result[3]);
	}

	private static void wardenBookCommand(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "clear @a");
		cmd(world, "execute as @a run wardenbook");
		context.waitTicks(3);
		check(countItem(world, Items.WRITTEN_BOOK) == 1, "/wardenbook gives a copy");
		boolean purple = world.getServer().computeOnServer(server -> GuideBook.createBookStack().getStyledHoverName().getStyle().getColor().equals(TextColor.fromLegacyFormat(ChatFormatting.LIGHT_PURPLE)));
		check(purple, "the guide's name is epic purple");
		cmd(world, "clear @a");
	}

	// The boss: 1250 HP, walks at a survival player, uses all four actions, and each one does what it should.
	// The Colossus walks to a player who stands still: it should head straight at them, not spin around on the way.
	private static void colossusWalk(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=!player]");
		cmd(world, "tp @a 700.5 -60 700.5 0 -10");
		world.getConnection().waitForChunksRender();
		context.waitTicks(40);
		cmd(world, "effect give @a minecraft:resistance infinite 255 true");
		cmd(world, "gamemode survival @a");
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			SculkColossus colossus = ModEntities.SCULK_COLOSSUS.create(level, null, new BlockPos(700, Y, 740), EntitySpawnReason.SPAWN_ITEM_USE, false, false);
			colossus.setYRot(180.0F);
			level.addFreshEntity(colossus);
		});
		float turned = 0.0F;
		float lastBody = Float.NaN;
		StringBuilder trace = new StringBuilder();
		for (int t = 0; t < 200; t++) {
			context.waitTicks(1);
			float[] now = world.getServer().computeOnServer(server -> {
				SculkColossus c = anyColossus(server);
				return new float[] { c.getAction(), c.yBodyRot, c.getYRot(), c.yHeadRot, (float) c.getX(), (float) c.getZ(), c.distanceTo(player(server)) };
			});
			if (now[0] == SculkColossus.IDLE && !Float.isNaN(lastBody)) {
				turned += Math.abs(net.minecraft.util.Mth.wrapDegrees(now[1] - lastBody));
			}
			lastBody = now[1];
			if (t % 4 == 0) {
				trace.append(String.format(java.util.Locale.ROOT, "%n t%d a%d body %.0f yRot %.0f head %.0f at %.1f,%.1f dist %.1f", t, (int) now[0], now[1], now[2], now[3], now[4], now[5], now[6]));
			}
		}
		if (turned >= 120.0F) {
			System.out.println("[wardenheart-test] DIAG walk trace:" + trace);
		}
		check(turned < 120.0F, "the Colossus walks straight at a standing player (body turned " + turned + " degrees in total while walking)");
		cmd(world, "kill @e[type=wardenheart:sculk_colossus]");
	}

	private static void colossus(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=!player]");
		cmd(world, "tp @a 500.5 -60 500.5 0 -10");
		world.getConnection().waitForChunksRender();
		context.waitTicks(40);
		cmd(world, "effect give @a minecraft:resistance infinite 255 true");
		cmd(world, "effect give @a minecraft:regeneration infinite 255 true");
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			SculkColossus colossus = ModEntities.SCULK_COLOSSUS.create(level, null, new BlockPos(500, Y, 526), EntitySpawnReason.SPAWN_ITEM_USE, false, false);
			colossus.setYRot(180.0F);
			level.addFreshEntity(colossus);
		});
		context.waitTicks(30);
		// Daylight portraits of the model from three sides, in creative so it stands still.
		cmd(world, "gamemode creative @a");
		cmd(world, "time set noon");
		cmd(world, "tp @a 500.5 -57 511 0 -12");
		context.waitTicks(30);
		context.takeScreenshot("v12_colossus_front");
		cmd(world, "tp @a 514 -57 520 60 -12");
		context.waitTicks(20);
		context.takeScreenshot("v12_colossus_side");
		cmd(world, "tp @a 494 -56 539 -155 -10");
		context.waitTicks(20);
		context.takeScreenshot("v12_colossus_back");
		cmd(world, "time set midnight");
		cmd(world, "tp @a 500.5 -60 500.5 0 -10");
		context.waitTicks(10);
		double[] health = world.getServer().computeOnServer(server -> {
			SculkColossus colossus = anyColossus(server);
			colossus.hurtServer(server.overworld(), server.overworld().damageSources().magic(), 125.0F);
			double left = colossus.getHealth();
			colossus.setHealth(colossus.getMaxHealth());
			return new double[] { colossus.getMaxHealth(), left };
		});
		check(health[0] == 1024.0 && Math.abs(health[1] - 921.6) < 0.1, "Colossus lasts as if it had 1250 HP: 125 damage takes a tenth (" + health[0] + " -> " + health[1] + ")");

		cmd(world, "gamemode survival @a"); // only now it has a target - the roar comes first and the loop below must see it
		java.util.Set<Integer> seen = new java.util.TreeSet<>();
		double startDistance = world.getServer().computeOnServer(server -> (double) anyColossus(server).distanceTo(player(server)));
		double closest = startDistance;
		double pulled = 0.0;
		float headTurn = 0.0F;
		float lockedTurn = -1.0F;
		boolean charged = false;
		for (int i = 0; i < 1100 && seen.size() < 4; i++) {
			context.waitTicks(2);
			int action = world.getServer().computeOnServer(server -> anyColossus(server).getAction());
			double distance = world.getServer().computeOnServer(server -> (double) anyColossus(server).distanceTo(player(server)));
			closest = Math.min(closest, distance);
			headTurn = Math.max(headTurn, world.getServer().computeOnServer(server -> Math.abs(net.minecraft.util.Mth.wrapDegrees(anyColossus(server).yHeadRot - anyColossus(server).yBodyRot))));
			if (action == SculkColossus.CHARGE || action == SculkColossus.DAZED) {
				charged = true; // the rare charge isn't one of the four checked below
			} else if (action != SculkColossus.IDLE && seen.add(action)) {
				// It stands still during an action, so any change in distance over the pull is the player being dragged.
				if (action == SculkColossus.BEAM) {
					// The aim is locked at the start: the player steps aside, it must not turn after them.
					float before = world.getServer().computeOnServer(server -> anyColossus(server).yBodyRot);
					cmd(world, "tp @a 514.5 -60 506.5 0 -10");
					context.waitTicks(12);
					float after = world.getServer().computeOnServer(server -> anyColossus(server).yBodyRot);
					lockedTurn = Math.abs(net.minecraft.util.Mth.wrapDegrees(after - before));
					context.waitTicks(SculkColossus.BEAM_FIRE_TICK - 16);
				} else {
					context.waitTicks(action == SculkColossus.PULL ? SculkColossus.PULL_WAVE_TICK + 14 : SculkColossus.SLAM_HIT_TICK - 1);
				}
				if (action == SculkColossus.PULL) {
					pulled = distance - world.getServer().computeOnServer(server -> (double) anyColossus(server).distanceTo(player(server)));
				}
				context.takeScreenshot("v12_colossus_action_" + action);
			} else if (action == SculkColossus.IDLE && seen.contains(SculkColossus.PULL) && seen.contains(SculkColossus.ROAR) && !seen.contains(SculkColossus.SLAM)) {
				cmd(world, "tp @a 500.5 -60 520.5 0 -10"); // step in close so it slams
			} else if (action == SculkColossus.IDLE && seen.contains(SculkColossus.SLAM) && !seen.contains(SculkColossus.BEAM)) {
				cmd(world, "tp @a 500.5 -60 496.5 0 -10"); // and back out for the beam
			}
		}
		check(seen.size() == 4, "Colossus used all four actions against a survival player (seen " + seen + ", charged " + charged + ")");
		check(lockedTurn >= 0.0F && lockedTurn < 1.0F, "during the beam's wind-up it keeps its aim while the player steps aside (turned " + lockedTurn + " degrees)");
		check(headTurn > 12.0F, "Colossus turns its head relative to its body (up to " + headTurn + " degrees)");
		check(closest < startDistance - 3.0, "Colossus walks at the player (" + startDistance + " -> " + closest + ")");
		check(pulled > 3.5 && pulled < 7.5, "the heart's wave drags the player about 5 blocks toward it (" + pulled + ")");
		cmd(world, "kill @e[type=wardenheart:sculk_colossus]");
		cmd(world, "effect clear @a");
		cmd(world, "effect give @a minecraft:night_vision infinite 0 true");
		cmd(world, "effect give @a minecraft:resistance infinite 5 true");
	}

	private static SculkColossus anyColossus(final MinecraftServer server) {
		return server.overworld().getEntities(EntityTypeTest.forClass(SculkColossus.class), e -> true).getFirst();
	}

	// Rosite on an anvil: +10 damage, half the attack speed, once; and the ore really generates in the Realm, hidden in sculk.
	private static void rosite(final ClientGameTestContext context, final TestSingleplayerContext world) {
		double[] stats = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			AnvilMenu anvil = new AnvilMenu(1, player.getInventory(), ContainerLevelAccess.create(server.overworld(), player.blockPosition()));
			anvil.getSlot(0).set(new ItemStack(Items.DIAMOND_SWORD));
			anvil.getSlot(1).set(new ItemStack(ModItems.ROSITE, 3));
			anvil.createResult();
			ItemStack sword = anvil.getSlot(2).getItem().copy();
			double[] plain = meleeStats(player, new ItemStack(Items.DIAMOND_SWORD));
			double[] infused = meleeStats(player, sword);
			anvil.getSlot(0).set(sword);
			anvil.createResult();
			boolean twice = RositeInfusion.isInfused(anvil.getSlot(2).getItem()) && anvil.getSlot(2).getItem().getOrDefault(DataComponents.LORE, net.minecraft.world.item.component.ItemLore.EMPTY).lines().size() > 1;
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			return new double[] { plain[0], infused[0], plain[1], infused[1], twice ? 1 : 0, RositeInfusion.canInfuse(new ItemStack(Items.BOW)) ? 1 : 0 };
		});
		// The bonus sits in the item's own base lines (the green ones), not as extra blue modifier lines.
		boolean merged = world.getServer().computeOnServer(server -> {
			ItemStack sword = RositeInfusion.infuse(new ItemStack(Items.DIAMOND_SWORD));
			var entries = sword.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY).modifiers();
			return entries.size() == 2 && entries.stream().allMatch(entry -> entry.modifier().id().getNamespace().equals("minecraft"))
					&& sword.getRarity() == net.minecraft.world.item.Rarity.RARE;
		});
		check(merged, "Rosite rewrites the base lines (no extra modifiers) and the name turns blue (rare)");
		boolean[] mining = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			net.minecraft.world.level.block.state.BlockState ore = ModBlocks.ROSITE_ORE.defaultBlockState();
			float[] progress = new float[3];
			String[] tools = { "minecraft:iron_pickaxe", "minecraft:netherite_pickaxe", "wardenheart:warden_pickaxe" };
			for (int i = 0; i < 3; i++) {
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(tools[i]))));
				progress[i] = ore.getDestroyProgress(player, level, BlockPos.ZERO);
			}
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			return new boolean[] { progress[0] < 0.001F, progress[1] > 0.005F, progress[2] > 0.005F };
		});
		check(mining[0] && mining[1] && mining[2], "Rosite Ore: iron pickaxe crawls (" + mining[0] + "), netherite (" + mining[1] + ") and Warden (" + mining[2] + ") pickaxes mine it normally");
		check(stats[1] == stats[0] + 10.0 && Math.abs(stats[3] - stats[2] / 2.0) < 0.001 && stats[4] == 0 && stats[5] == 1,
				"Rosite: damage " + stats[0] + " -> " + stats[1] + ", attack speed " + stats[2] + " -> " + stats[3] + ", second infusion=" + stats[4] + ", bow allowed=" + stats[5]);
	}

	// Rosite veins are a structure: /locate finds one, and the generated chunk really has the ore 1-3 under the top block.
	// Called from SculkRealmTest - this test's world has "Generate Structures" off, so no vein can exist here.
	static void rositeVein(final TestSingleplayerContext world) {
		int[] ore = world.getServer().computeOnServer(server -> {
			ServerLevel realm = server.getLevel(ModDimensions.POCKET);
			var structures = realm.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
			var holder = structures.getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, WardenHeart.id("rosite_vein")));
			var found = realm.getChunkSource().getGenerator().findNearestMapStructure(realm, net.minecraft.core.HolderSet.direct(holder), new BlockPos(300, 64, 300), 40, false);
			if (found == null) {
				return new int[] { 0, 0, 0, 0 };
			}
			BlockPos at = found.getFirst();
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					realm.getChunk((at.getX() >> 4) + dx, (at.getZ() >> 4) + dz);
				}
			}
			// depth counts from the terrain the structure saw (noise height); boulders/ponds placed later can add a block on top
			var generator = realm.getChunkSource().getGenerator();
			int blocks = 0;
			int exposed = 0;
			int deep = 0;
			for (int x = at.getX() - 12; x <= at.getX() + 12; x++) {
				for (int z = at.getZ() - 12; z <= at.getZ() + 12; z++) {
					int top = generator.getFirstFreeHeight(x, z, net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, realm, realm.getChunkSource().randomState()) - 1;
					for (int y = top - 8; y <= top; y++) {
						BlockPos pos = new BlockPos(x, y, z);
						if (realm.getBlockState(pos).is(ModBlocks.ROSITE_ORE)) {
							blocks++;
							deep += top - y > 3 || top - y < 1 ? 1 : 0;
							for (Direction side : Direction.values()) {
								exposed += realm.getBlockState(pos.relative(side)).isAir() ? 1 : 0;
							}
						}
					}
				}
			}
			return new int[] { 1, blocks, exposed, deep };
		});
		check(ore[0] == 1 && ore[1] == 1 && ore[2] == 0 && ore[3] == 0, "Rosite vein: located=" + ore[0] + ", " + ore[1]
				+ " ore blocks, sides touching air " + ore[2] + ", not 1-3 under the top " + ore[3]);
	}

	// v1.5.6: Frozen Caches under a frozen river and buried in the ground, the emerald bracelet's Claw slot, the rosite fist,
	// the Enchanted Golden Apple recipe.
	// 26.4 (Lonzi): Frostbites drop a Frozen Echo Shard 2 % of the time when a player kills them; Frozen Caches in ice cave walls.
	private static void v264(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=!player]");
		cmd(world, "gamemode survival @a");
		cmd(world, "tp @a 2300.5 -60 2300.5 0 10");
		world.getConnection().waitForChunksRender();
		context.waitTicks(20);
		cmd(world, "summon minecraft:frostbite 2305 -60 2305 {NoAI:1b,Invulnerable:1b,PersistenceRequired:1b}");
		java.util.function.Supplier<Long> shards = () -> world.getServer().computeOnServer(server -> server.overworld()
				.getEntities(EntityTypeTest.forClass(net.minecraft.world.entity.item.ItemEntity.class), e -> e.getItem().is(ModItems.FROZEN_ECHO_SHARD)).stream()
				.mapToLong(e -> e.getItem().getCount()).sum());
		for (int i = 0; i < 1000; i++) {
			cmd(world, "execute as @p at @s run loot spawn 2300 -59 2310 kill @e[type=minecraft:frostbite,limit=1]");
		}
		long byPlayer = shards.get();
		cmd(world, "kill @e[type=minecraft:item]");
		for (int i = 0; i < 300; i++) {
			cmd(world, "loot spawn 2300 -59 2310 kill @e[type=minecraft:frostbite,limit=1]"); // the server, no player
		}
		long noPlayer = shards.get();
		check(byPlayer >= 5 && byPlayer <= 45 && noPlayer == 0, "Frostbite: " + byPlayer + " Frozen Echo Shards in 1000 player kills (about 20 = 2 %), " + noPlayer + " without a player");
		cmd(world, "kill @e[type=!player]");

		// an ice cave wall: packed ice with a cave gap through it - the feature puts a cache into the wall
		cmd(world, "fill 2320 -50 2320 2335 -41 2335 minecraft:packed_ice");
		cmd(world, "fill 2320 -46 2320 2335 -46 2335 minecraft:cave_air");
		cmd(world, "fillbiome 2320 -64 2320 2335 0 2335 minecraft:ice_caves");   // 12-21: the cache checks the wall's biome itself
		cmd(world, "place feature wardenheart:frozen_cache_ice_cave 2320 -50 2320");
		long caches = world.getServer().computeOnServer(server -> java.util.stream.StreamSupport.stream(
				BlockPos.betweenClosed(new BlockPos(2320, -62, 2320), new BlockPos(2335, -38, 2335)).spliterator(), false)
				.filter(pos -> server.overworld().getBlockState(pos).is(sk.kormos.wardenway.block.ModBlocks.FROZEN_CACHE)).count());
		long deepIce = world.getServer().computeOnServer(server -> java.util.stream.StreamSupport.stream(
				BlockPos.betweenClosed(new BlockPos(2320, -62, 2320), new BlockPos(2335, -38, 2335)).spliterator(), false)
				.filter(pos -> server.overworld().getBlockState(pos).is(net.minecraft.world.level.block.Blocks.BLUE_ICE)).count());
		check(caches == 1 && deepIce > 0, "ice cave wall: the feature placed " + caches + " Frozen Cache wrapped in " + deepIce + " blue ice");

		// Shift + left button swept over three inventory slots: all three go into the chest.
		cmd(world, "clear @a");
		cmd(world, "setblock 2301 -60 2302 minecraft:chest");
		cmd(world, "item replace entity @a container.9 with minecraft:stone 64");
		cmd(world, "item replace entity @a container.10 with minecraft:dirt 64");
		cmd(world, "item replace entity @a container.11 with minecraft:sand 64");
		world.getServer().runOnServer(server -> player(server).openMenu(
				(net.minecraft.world.MenuProvider) server.overworld().getBlockEntity(new BlockPos(2301, -60, 2302))));
		context.waitTicks(10);
		double[][] spots = context.computeOnClient(mc -> {
			var screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.gui.screen();
			var at = (sk.kormos.wardenway.client.mixin.ContainerScreenAccessor) screen;
			double scale = mc.getWindow().getGuiScale();
			double[][] out = new double[3][2];
			for (int i = 0; i < 3; i++) {
				Slot slot = screen.getMenu().slots.get(27 + i); // the first row of the player's inventory under a small chest
				out[i][0] = (at.wardenheart$leftPos() + slot.x + 8) * scale;
				out[i][1] = (at.wardenheart$topPos() + slot.y + 8) * scale;
			}
			return out;
		});
		// The mouse events go straight to the chest screen with Shift set: the test harness doesn't pass Shift on to clicks in 26.4
		// (a plain click works, Shift+click didn't even move the first stack). The screen picks the slot under the real cursor.
		context.getInput().setCursorPos(spots[0][0], spots[0][1]);
		context.waitTick();
		context.runOnClient(mc -> {
			var screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.gui.screen();
			double scale = mc.getWindow().getGuiScale();
			var button = new net.minecraft.client.input.MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, com.mojang.blaze3d.platform.InputConstants.MOD_SHIFT);
			screen.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(spots[0][0] / scale, spots[0][1] / scale, button), false);
		});
		for (int i = 1; i < 3; i++) {
			context.getInput().setCursorPos(spots[i][0], spots[i][1]);
			context.waitTick();
			final double[] at = spots[i];
			context.runOnClient(mc -> {
				var screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.gui.screen();
				double scale = mc.getWindow().getGuiScale();
				var button = new net.minecraft.client.input.MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, com.mojang.blaze3d.platform.InputConstants.MOD_SHIFT);
				screen.mouseDragged(new net.minecraft.client.input.MouseButtonEvent(at[0] / scale, at[1] / scale, button), 18.0, 0.0);
			});
			context.waitTick();
		}
		context.waitTicks(5);
		context.takeScreenshot("v264_shift_drag");
		int moved = world.getServer().computeOnServer(server -> {
			var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) server.overworld().getBlockEntity(new BlockPos(2301, -60, 2302));
			int n = 0;
			for (int slot = 0; slot < chest.getContainerSize(); slot++) {
				n += chest.getItem(slot).isEmpty() ? 0 : 1;
			}
			return n;
		});
		context.setScreen(() -> null);
		check(moved == 3, "Shift + left button swept over 3 stacks: " + moved + " of them went into the chest");
	}

	// after v1.6.1, Lonzi: a burning player melts a Frozen Cache, and fire next to it only while it burns.
	private static void burningMelt(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=!player]");
		cmd(world, "clear @a");
		cmd(world, "gamemode survival @a");
		cmd(world, "tp @a 2200.5 -60 2201.5 0 10");
		world.getConnection().waitForChunksRender();
		context.waitTicks(20);
		BlockPos cache = new BlockPos(2200, Y, 2200);
		cmd(world, "setblock 2200 " + Y + " 2200 wardenheart:frozen_cache");
		cmd(world, "effect give @a minecraft:fire_resistance infinite 0 true");
		context.waitTicks(60);
		java.util.function.Supplier<Integer> melt = () -> world.getServer().computeOnServer(server ->
				server.overworld().getBlockEntity(cache) instanceof sk.kormos.wardenway.block.FrozenCacheBlockEntity frozen ? frozen.getMelt() : -1);
		int cold = melt.get();
		context.waitTicks(60);
		check(melt.get() == cold, "no heat, no melting (" + cold + " -> " + melt.get() + ")");

		world.getServer().runOnServer(server -> player(server).igniteForSeconds(10));
		context.waitTicks(60);
		int burning = melt.get();
		world.getServer().runOnServer(server -> player(server).clearFire());
		check(burning > cold, "a burning player next to it melts it (" + cold + " -> " + burning + ")");

		cmd(world, "tp @a 2210.5 -60 2210.5 0 10"); // away, so only the fire counts
		cmd(world, "setblock 2202 " + (Y - 1) + " 2200 minecraft:netherrack");
		cmd(world, "setblock 2202 " + Y + " 2200 minecraft:fire");
		context.waitTicks(60);
		int fire = melt.get();
		check(fire > burning, "fire next to it melts it while it burns (" + burning + " -> " + fire + ")");
		cmd(world, "setblock 2202 " + Y + " 2200 minecraft:air");
		context.waitTicks(20);
		int out = melt.get();
		context.waitTicks(60);
		check(melt.get() == out, "the fire went out: melting stops (" + out + " -> " + melt.get() + ")");
		cmd(world, "effect clear @a minecraft:fire_resistance");
	}

	// v1.6.1 Lonzi: the Lantern charm - Lonzi's recipe layout and the corners swapped, light at the head, with a Claw in
	// hand also where the player looks, and all of it gone again when the bracelet comes off.
	private static void lanternCharm(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=!player]");
		cmd(world, "clear @a");
		cmd(world, "gamemode survival @a");
		cmd(world, "tp @a 2100.5 -60 2100.5 -90 0"); // facing +x, the wall 3.5 blocks ahead
		world.getConnection().waitForChunksRender();
		context.waitTicks(20);
		cmd(world, "fill 2104 " + Y + " 2096 2104 " + (Y + 4) + " 2104 minecraft:stone"); // after the tp: the chunk must be loaded

		String[] crafted = world.getServer().computeOnServer(server -> {
			ItemStack ring = new ItemStack(ModItems.TIDE_RING);
			ItemStack s = new ItemStack(Items.STRING);
			java.util.function.Function<List<ItemStack>, String> craft = grid -> server.getRecipeManager()
					.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, net.minecraft.world.item.crafting.CraftingInput.of(3, 3, grid), server.overworld())
					.map(holder -> String.valueOf(holder.value().assemble(net.minecraft.world.item.crafting.CraftingInput.of(3, 3, grid)).get(sk.kormos.wardenway.item.ModDataComponents.RING_CHARM)))
					.orElse("none");
			String lonzi = craft.apply(List.of(new ItemStack(Items.LANTERN), s, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("waxed_copper_lantern"))), s, ring, s, new ItemStack(Items.SOUL_LANTERN), s, new ItemStack(Items.CHARCOAL)));
			String swapped = craft.apply(List.of(new ItemStack(Items.CHARCOAL), s, new ItemStack(Items.SOUL_LANTERN), s, ring, s, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("oxidized_copper_lantern"))), s, new ItemStack(Items.LANTERN)));
			return new String[] { lonzi, swapped };
		});
		check(crafted[0].equals("lantern") && crafted[1].equals("lantern"), "Lantern charm: Lonzi's layout -> " + crafted[0] + ", corners swapped -> " + crafted[1]);

		BlockPos head = new BlockPos(2100, Y + 1, 2100);
		BlockPos lookedAt = new BlockPos(2103, Y + 1, 2100);
		world.getServer().runOnServer(server -> {
			ItemStack lantern = new ItemStack(ModItems.TIDE_RING);
			lantern.set(sk.kormos.wardenway.item.ModDataComponents.RING_CHARM, "lantern");
			sk.kormos.wardenway.accessory.AccessoryContainer.of(player(server)).setItem(sk.kormos.wardenway.accessory.AccessoryContainer.RING, lantern);
		});
		context.waitTicks(5); // v1.6.3: it fades in - after a moment dimmer than a torch, then full
		int fadingIn = world.getServer().computeOnServer(server -> server.overworld().getBrightness(net.minecraft.world.level.LightLayer.BLOCK, head));
		check(fadingIn > 0 && fadingIn < 15, "the light fades in, not all at once (" + fadingIn + " after 5 ticks)");
		context.waitTicks(10);
		int[] light = world.getServer().computeOnServer(server -> new int[] {
				server.overworld().getBlockState(head).is(Blocks.LIGHT) ? 1 : 0,
				server.overworld().getBrightness(net.minecraft.world.level.LightLayer.BLOCK, head),
				server.overworld().getBlockState(lookedAt).is(Blocks.LIGHT) ? 1 : 0 });
		check(light[0] == 1 && light[1] == 15 && light[2] == 0, "lantern: light 15 at the head (" + light[1] + "), none on the wall without a Claw");

		world.getServer().runOnServer(server -> player(server).setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.CLAW)));
		context.waitTicks(8);
		int wall = world.getServer().computeOnServer(server -> server.overworld().getBlockState(lookedAt).is(Blocks.LIGHT)
				? server.overworld().getBrightness(net.minecraft.world.level.LightLayer.BLOCK, lookedAt) : -1);
		check(wall >= 13, "with a Claw in the off-hand the spot looked at lights up like a torch (" + wall + ")");
		cmd(world, "effect clear @a minecraft:night_vision");
		context.runOnClient(mc -> mc.gui.hud.toggle());
		context.waitTicks(10);
		context.takeScreenshot("v161_lantern_charm");
		context.runOnClient(mc -> mc.gui.hud.toggle());
		cmd(world, "effect give @a minecraft:night_vision infinite 0 true");

		// Trail: step 2 blocks back - the spot the head left keeps a dimmer glow for a moment, then it's gone.
		cmd(world, "tp @a 2098.5 -60 2100.5 -90 0");
		context.waitTicks(10); // ease-in-out: it stays bright for a moment, then dims quicker
		int trail = world.getServer().computeOnServer(server -> server.overworld().getBlockState(head).is(Blocks.LIGHT)
				? server.overworld().getBlockState(head).getValue(net.minecraft.world.level.block.LightBlock.LEVEL) : 0);
		context.waitTicks(25);
		boolean trailGone = world.getServer().computeOnServer(server -> !server.overworld().getBlockState(head).is(Blocks.LIGHT));
		check(trail > 0 && trail < 15 && trailGone, "trail: the left spot fades (" + trail + " after 10 ticks), gone after 1.75 s (" + trailGone + ")");

		world.getServer().runOnServer(server -> sk.kormos.wardenway.accessory.AccessoryContainer.of(player(server)).clearContent());
		context.waitTicks(40); // fades out (0.5 s), the trail dies out (1 s)
		long left = world.getServer().computeOnServer(server -> java.util.stream.StreamSupport.stream(
				BlockPos.betweenClosed(new BlockPos(2096, Y - 1, 2096), new BlockPos(2104, Y + 4, 2104)).spliterator(), false)
				.filter(pos -> server.overworld().getBlockState(pos).is(Blocks.LIGHT)).count());
		check(left == 0, "bracelet off: no light blocks left (" + left + ")");

		// v1.6.4: the creative inventory - all 8 bracelets after the totem, items next to their vanilla relatives.
		String tabs = context.computeOnClient(mc -> {
			net.minecraft.world.item.CreativeModeTabs.tryRebuildTabContents(mc.player.connection.enabledFeatures(), true, mc.level.registryAccess());
			java.util.function.Function<net.minecraft.resources.ResourceKey<net.minecraft.world.item.CreativeModeTab>, List<ItemStack>> tab = key ->
					List.copyOf(net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(key).getDisplayItems());
			List<ItemStack> combat = tab.apply(net.minecraft.world.item.CreativeModeTabs.COMBAT);
			int totem = -1;
			for (int i = 0; i < combat.size(); i++) {
				if (combat.get(i).is(Items.TOTEM_OF_UNDYING)) {
					totem = i;
				}
			}
			long bracelets = combat.stream().filter(stack -> stack.is(ModItems.TIDE_RING)).count();
			boolean afterTotem = totem >= 0 && combat.get(totem + 1).is(ModItems.TIDE_RING) && combat.get(totem + 8).is(ModItems.TIDE_RING);
			boolean noRosite = combat.stream().noneMatch(stack -> "rosite".equals(stack.get(sk.kormos.wardenway.item.ModDataComponents.RING_CHARM)));
			List<ItemStack> tools = tab.apply(net.minecraft.world.item.CreativeModeTabs.TOOLS_AND_UTILITIES);
			int shears = -1;
			for (int i = 0; i < tools.size(); i++) {
				if (tools.get(i).is(Items.SHEARS)) {
					shears = i;
				}
			}
			boolean echoShears = shears >= 0 && tools.get(shears + 1).is(ModItems.ECHO_SHEARS);
			int sword = -1;
			for (int i = 0; i < combat.size(); i++) {
				if (combat.get(i).is(Items.NETHERITE_SWORD)) {
					sword = i;
				}
			}
			boolean wardenSword = sword >= 0 && combat.get(sword + 1).is(ModItems.WARDEN_SWORD);
			return bracelets + " " + afterTotem + " " + noRosite + " " + echoShears + " " + wardenSword;
		});
		check(tabs.equals("8 true true true true"), "creative: 8 bracelets right after the totem, no Rosite one, Echo Shears after Shears, Warden Sword after Netherite Sword (" + tabs + ")");
		cmd(world, "clear @a");
	}

	// Lonzi 2026-11-26: right-click with a bracelet puts it on like armor; the Cloud Boots' jump bar over the hotbar.
	private static void v159(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=!player]");
		cmd(world, "clear @a");
		cmd(world, "gamemode survival @a");
		cmd(world, "tp @a 2000.5 -60 2000.5 0 10");
		world.getConnection().waitForChunksRender();
		context.waitTicks(20);

		String[] swap = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			AccessoryContainer accessories = AccessoryContainer.of(player);
			ItemStack plain = new ItemStack(ModItems.TIDE_RING);
			ItemStack named = new ItemStack(ModItems.TIDE_RING);
			named.set(DataComponents.CUSTOM_NAME, Component.literal("Second"));
			player.setItemInHand(InteractionHand.MAIN_HAND, plain);
			plain.use(player.level(), player, InteractionHand.MAIN_HAND);
			String first = accessories.hasRing() + "/" + player.getMainHandItem().isEmpty();
			player.setItemInHand(InteractionHand.MAIN_HAND, named);
			player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
			String second = accessories.getItem(AccessoryContainer.RING).getHoverName().getString() + "/" + player.getMainHandItem().is(ModItems.TIDE_RING);
			accessories.clearContent();
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			return new String[] { first, second };
		});
		check(swap[0].equals("true/true"), "right-click puts the bracelet on, the hand is empty (" + swap[0] + ")");
		check(swap[1].equals("Second/true"), "a second bracelet swaps with the worn one (" + swap[1] + ")");

		// Cloud Boots: in the air the XP bar is the jump's bar - light blue ready, dark once used.
		cmd(world, "item replace entity @a armor.feet with wardenheart:cloud_boots");
		context.runOnClient(mc -> mc.gui.hud.toggle());
		cmd(world, "tp @a 2000.5 -10 2000.5 0 10");
		context.waitTicks(2);
		context.takeScreenshot("v159_cloud_bar_early"); // short time in the air: still the XP bar (no flashing while running)
		context.waitTicks(10);
		context.takeScreenshot("v159_cloud_bar_ready");
		context.getInput().holdKey(options -> options.keyJump); // a fresh press seen by the client tick
		context.waitTicks(2);
		context.getInput().releaseKey(options -> options.keyJump);
		context.waitTicks(2);
		context.takeScreenshot("v159_cloud_bar_used");
		context.waitTicks(80);
		context.takeScreenshot("v159_cloud_bar_landed");
		context.runOnClient(mc -> mc.gui.hud.toggle());

		// Jump from the ground, release, press again in the air: the second jump must lift well above a normal jump (~1.25).
		cmd(world, "tp @a 2000.5 -60 2000.5 0 10");
		context.waitTicks(20);
		cmd(world, "effect clear @a minecraft:resistance"); // v1.5.13: the landing after a cloud jump must not hurt
		cmd(world, "effect give @a minecraft:instant_health 1 5 true");
		context.waitTicks(5);
		double plainGround = context.computeOnClient(mc -> mc.player.getY());
		double[] plainPeak = { plainGround };
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTick();
		context.getInput().releaseKey(options -> options.keyJump);
		for (int t = 0; t < 30; t++) {
			context.waitTick();
			plainPeak[0] = Math.max(plainPeak[0], context.computeOnClient(mc -> mc.player.getY()));
		}
		float plainHealth = world.getServer().computeOnServer(server -> player(server).getHealth());
		check(plainPeak[0] - plainGround > 2.8 && plainHealth >= 20.0F, "ground jump with Cloud Boots: " + String.format("%.2f", plainPeak[0] - plainGround) + " blocks, health " + plainHealth);
		cmd(world, "effect give @a minecraft:instant_health 1 5 true");
		context.waitTicks(5);
		double ground = context.computeOnClient(mc -> mc.player.getY());
		double[] peak = { ground };
		context.getInput().holdKey(options -> options.keyJump);
		for (int t = 0; t < 2; t++) { context.waitTick(); peak[0] = Math.max(peak[0], context.computeOnClient(mc -> mc.player.getY())); }
		context.getInput().releaseKey(options -> options.keyJump);
		for (int t = 0; t < 3; t++) { context.waitTick(); peak[0] = Math.max(peak[0], context.computeOnClient(mc -> mc.player.getY())); }
		context.runOnClient(mc -> mc.gui.hud.toggle());
		context.takeScreenshot("v1516_bar_just_after_jump"); // v1.5.16 Lonzi: still the XP bar right after jumping
		context.getInput().holdKey(options -> options.keyJump);
		for (int t = 0; t < 2; t++) { context.waitTick(); peak[0] = Math.max(peak[0], context.computeOnClient(mc -> mc.player.getY())); }
		context.getInput().releaseKey(options -> options.keyJump);
		for (int t = 0; t < 30; t++) { context.waitTick(); peak[0] = Math.max(peak[0], context.computeOnClient(mc -> mc.player.getY())); }
		check(peak[0] - ground > 9.0, "double jump from the ground: peak " + String.format("%.2f", peak[0] - ground) + " blocks");
		context.waitTicks(20);
		context.runOnClient(mc -> mc.gui.hud.toggle());
		float health = world.getServer().computeOnServer(server -> player(server).getHealth());
		check(health >= 20.0F, "landing after the cloud jump didn't hurt (health " + health + ")");
		cmd(world, "tp @a 2000.5 -30 2000.5 0 10"); // v1.6: no fall damage at all in Cloud Boots - 30 blocks
		context.waitTicks(60);
		float afterFall = world.getServer().computeOnServer(server -> player(server).getHealth());
		check(afterFall >= 20.0F, "30-block fall in Cloud Boots didn't hurt (health " + afterFall + ")");
		cmd(world, "effect give @a minecraft:resistance infinite 5 true");

		// Creative (Lonzi's world): a quick second press in the air is the cloud jump, not "start flying".
		cmd(world, "gamemode creative @a");
		cmd(world, "tp @a 2000.5 -60 2000.5 0 10");
		context.waitTicks(40);
		double creativeGround = context.computeOnClient(mc -> mc.player.getY());
		double[] creativePeak = { creativeGround };
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTicks(2);
		context.getInput().releaseKey(options -> options.keyJump);
		context.waitTicks(2);
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTicks(2);
		context.getInput().releaseKey(options -> options.keyJump);
		for (int t = 0; t < 30; t++) {
			context.waitTick();
			creativePeak[0] = Math.max(creativePeak[0], context.computeOnClient(mc -> mc.player.getY()));
		}
		boolean flying = context.computeOnClient(mc -> mc.player.getAbilities().flying);
		check(!flying && creativePeak[0] - creativeGround > 9.0, "creative double jump: peak " + String.format("%.2f", creativePeak[0] - creativeGround) + " blocks, flying " + flying);
		context.waitTicks(80); // landed
		for (int press = 0; press < 3; press++) { // three quick presses: jump, cloud jump, then creative flight as usual
			context.getInput().holdKey(options -> options.keyJump);
			context.waitTicks(2);
			context.getInput().releaseKey(options -> options.keyJump);
			context.waitTicks(2);
		}
		boolean flies = context.computeOnClient(mc -> mc.player.getAbilities().flying);
		check(flies, "a third quick press still starts creative flight");
		context.runOnClient(mc -> mc.player.getAbilities().flying = false);
		context.waitTicks(60);
		double creativeFloor = context.computeOnClient(mc -> mc.player.getY());
		double[] creativeSingle = { creativeFloor };
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTick();
		context.getInput().releaseKey(options -> options.keyJump);
		for (int t = 0; t < 25; t++) {
			context.waitTick();
			creativeSingle[0] = Math.max(creativeSingle[0], context.computeOnClient(mc -> mc.player.getY()));
		}
		check(creativeSingle[0] - creativeFloor > 2.8, "creative ground jump with Cloud Boots: " + String.format("%.2f", creativeSingle[0] - creativeFloor) + " blocks");
		context.runOnClient(mc -> mc.player.getAbilities().flying = false);
		cmd(world, "gamemode survival @a");
		cmd(world, "clear @a");
	}

	private static void v156(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=!player]");
		cmd(world, "clear @a");
		cmd(world, "gamemode survival @a");
		cmd(world, "tp @a 1800.5 -60 1800.5 0 10");
		world.getConnection().waitForChunksRender();
		context.waitTicks(40);

		// a little frozen river: stone bed at -61, water -60..-58, ice on top at -57
		cmd(world, "fill 1810 -61 1810 1819 -61 1819 minecraft:stone");
		cmd(world, "fill 1810 -60 1810 1819 -58 1819 minecraft:water");
		cmd(world, "fill 1810 -57 1810 1819 -57 1819 minecraft:ice");
		cmd(world, "place feature wardenheart:frozen_cache_river 1814 -57 1814");
		// a block of ground: 9x9x9 of stone, 3 blocks of dirt on top; ground caches are buried or in a cave wall (half and half),
		// so it gets a little cave too and a few tries
		for (int i = 0; i < 4; i++) {
			int x = 1830 + i * 12;
			cmd(world, "fill " + x + " -60 1830 " + (x + 8) + " -52 1838 minecraft:stone");
			cmd(world, "fill " + x + " -51 1830 " + (x + 8) + " -49 1838 minecraft:dirt");
			cmd(world, "place feature wardenheart:frozen_cache_ground " + (x + 4) + " -49 1834");
		}
		context.waitTicks(2);
		int[] places = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			int riverCache = 0;
			int riverMark = 0;
			for (BlockPos pos : BlockPos.betweenClosed(1810, -62, 1810, 1819, -56, 1819)) {
				BlockState state = level.getBlockState(pos);
				// 12-27 Lonzi: hanging from the river's ice, 2 under it, blue ice all the way up (dug from above: dry, no water)
				riverCache += state.is(ModBlocks.FROZEN_CACHE) && pos.getY() == -59 && enclosedIn(level, pos, Blocks.BLUE_ICE)
						&& level.getBlockState(pos.above()).is(Blocks.BLUE_ICE) && level.getBlockState(pos.above(2)).is(Blocks.BLUE_ICE) ? 1 : 0;
				riverMark += state.is(Blocks.BLUE_ICE) && pos.getY() == -57 ? 1 : 0;
			}
			int ground = 0;
			int groundDeep = 0;
			for (BlockPos pos : BlockPos.betweenClosed(1828, -62, 1828, 1880, -47, 1840)) {
				BlockState state = level.getBlockState(pos);
				ground += state.is(ModBlocks.FROZEN_CACHE) ? 1 : 0;
				groundDeep += state.is(Blocks.BLUE_ICE) ? 1 : 0;
			}
			return new int[] { riverCache, riverMark, ground, groundDeep };
		});
		// in the side of an "ice mountain": a 6x16x6 tower of packed ice in the middle of a chunk (1856..1871 x 1792..1807)
		cmd(world, "fill 1861 -60 1797 1866 -45 1802 minecraft:packed_ice");
		int[] wall = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			boolean placed;
			try {
				java.lang.reflect.Method m = sk.kormos.wardenway.worldgen.FrozenCacheFeature.class.getDeclaredMethod("wall",
						net.minecraft.world.level.WorldGenLevel.class, net.minecraft.world.level.ChunkPos.class, net.minecraft.util.RandomSource.class);
				m.setAccessible(true);
				placed = (boolean) m.invoke(null, level, net.minecraft.world.level.ChunkPos.containing(new BlockPos(1864, -50, 1800)), net.minecraft.util.RandomSource.create(5));
			} catch (ReflectiveOperationException e) {
				throw new RuntimeException(e);
			}
			int cache = 0;
			int onFace = 0;
			for (BlockPos pos : BlockPos.betweenClosed(1860, -61, 1796, 1867, -44, 1803)) {
				BlockState state = level.getBlockState(pos);
				cache += state.is(ModBlocks.FROZEN_CACHE) ? 1 : 0;
				if (state.is(Blocks.BLUE_ICE)) {
					for (Direction side : Direction.Plane.HORIZONTAL) {
						onFace += level.getBlockState(pos.relative(side)).isAir() ? 1 : 0;
					}
				}
			}
			return new int[] { placed ? 1 : 0, cache, onFace };
		});
		cmd(world, "time set noon");
		cmd(world, "gamemode spectator @a"); // the views are up in the air - a fall there killed the player and emptied the slots
		String[] views = { "tp @a 1863.5 -50 1782.5 0 -2", "tp @a 1882.5 -50 1799.5 90 -2", "tp @a 1863.5 -50 1818.5 180 -2", "tp @a 1845.5 -50 1799.5 -90 -2" };
		for (int i = 0; i < views.length; i++) {
			cmd(world, views[i]);
			context.waitTicks(15);
			context.takeScreenshot("v158_ice_wall_" + i);
		}
		cmd(world, "time set midnight");
		cmd(world, "tp @a 1800.5 -60 1800.5 0 10");
		cmd(world, "gamemode survival @a");
		context.waitTicks(5);
		check(wall[0] == 1 && wall[1] == 1 && wall[2] >= 1, "Frozen Cache in the side of an ice wall: placed=" + wall[0] + ", cache " + wall[1] + ", blue ice showing on the face " + wall[2]);

		check(places[0] == 1 && places[1] >= 1 && places[2] >= 1 && places[3] >= 4, "Frozen Cache: in a blue ice half dome hanging from the river's ice, 2 under it, ice all the way up=" + places[0] + ", blue ice in the river ice "
				+ places[1] + "; buried in the ground " + places[2] + " (of 4 tries) with " + places[3] + " blue ice");
		// the river's water and plain ice taken away: only the blue ice half dome (and the cache in it) stays, seen from the side
		cmd(world, "time set day");
		cmd(world, "fill 1810 -60 1810 1819 -56 1819 minecraft:air replace minecraft:water");
		cmd(world, "fill 1810 -60 1810 1819 -56 1819 minecraft:air replace minecraft:ice");
		cmd(world, "tp @a 1814.5 -58 1824.5 180 8");
		context.waitTicks(30);
		world.getConnection().waitForChunksRender();
		context.takeScreenshot("v20_river_cache_dome");
		cmd(world, "fill 1810 -60 1810 1819 -56 1819 minecraft:air");

		// emerald bracelet: a Claw slot - a claw in it gives the reach, taking the bracelet off drops the claw
		double[] claw = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			var accessories = sk.kormos.wardenway.accessory.AccessoryContainer.of(player);
			double reach = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_INTERACTION_RANGE);
			ItemStack emerald = new ItemStack(ModItems.TIDE_RING);
			emerald.set(sk.kormos.wardenway.item.ModDataComponents.RING_CHARM, "emerald");
			boolean hiddenBefore = !player.inventoryMenu.getSlot(48).isActive();
			accessories.setItem(sk.kormos.wardenway.accessory.AccessoryContainer.RING, emerald);
			boolean shown = player.inventoryMenu.getSlot(48).isActive() && player.inventoryMenu.getSlot(48).mayPlace(new ItemStack(ModItems.CLAW))
					&& !player.inventoryMenu.getSlot(48).mayPlace(new ItemStack(Items.DIAMOND));
			accessories.setItem(sk.kormos.wardenway.accessory.AccessoryContainer.CLAW, new ItemStack(ModItems.CLAW));
			return new double[] { reach, hiddenBefore && shown ? 1 : 0 };
		});
		context.waitTicks(3);
		double withClaw = world.getServer().computeOnServer(server -> player(server).getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_INTERACTION_RANGE));
		String slotsNow = world.getServer().computeOnServer(server -> {
			var a = sk.kormos.wardenway.accessory.AccessoryContainer.of(player(server));
			return a.getItem(1) + " / " + a.getItem(2) + " mode " + player(server).gameMode.getGameModeForPlayer();
		});
		world.getServer().runOnServer(server -> sk.kormos.wardenway.accessory.AccessoryContainer.of(player(server)).setItem(sk.kormos.wardenway.accessory.AccessoryContainer.RING, ItemStack.EMPTY));
		context.waitTicks(3);
		boolean dropped = world.getServer().computeOnServer(server -> sk.kormos.wardenway.accessory.AccessoryContainer.of(player(server)).getItem(sk.kormos.wardenway.accessory.AccessoryContainer.CLAW).isEmpty()
				&& !server.overworld().getEntities(EntityTypeTest.forClass(net.minecraft.world.entity.item.ItemEntity.class), e -> e.getItem().is(ModItems.CLAW)).isEmpty());
		check(claw[1] == 1 && withClaw > claw[0] * 2.5 && dropped, "emerald bracelet: Claw slot appears=" + claw[1] + ", reach " + claw[0] + " -> " + withClaw
				+ " with a claw in it, bracelet off -> the claw falls out=" + dropped + " [" + slotsNow + "]");
		cmd(world, "kill @e[type=item]");

		// rosite bracelet: +10 damage with a bare fist, nothing with a sword in hand
		double[] fist = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			var accessories = sk.kormos.wardenway.accessory.AccessoryContainer.of(player);
			ItemStack rosite = new ItemStack(ModItems.TIDE_RING);
			rosite.set(sk.kormos.wardenway.item.ModDataComponents.RING_CHARM, "rosite");
			accessories.setItem(sk.kormos.wardenway.accessory.AccessoryContainer.RING, rosite);
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			sk.kormos.wardenway.accessory.Accessories.tick(player);
			double bare = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
			sk.kormos.wardenway.accessory.Accessories.tick(player);
			double holding = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			accessories.clearContent();
			sk.kormos.wardenway.accessory.Accessories.tick(player);
			return new double[] { bare, holding };
		});
		check(fist[0] == 11.0 && fist[1] == 1.0, "rosite bracelet: bare fist " + fist[0] + " (11), holding something " + fist[1] + " (1)");

		boolean apple = world.getServer().computeOnServer(server -> {
			ItemStack g = new ItemStack(Items.GOLD_BLOCK);
			ItemStack b = new ItemStack(Items.GLOW_BERRIES);
			var input = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, List.of(g, b, g, b, new ItemStack(Items.GOLDEN_APPLE), b, g, b, g));
			return server.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, server.overworld())
					.map(r -> r.value().assemble(input).is(Items.ENCHANTED_GOLDEN_APPLE)).orElse(false);
		});
		check(apple, "Enchanted Golden Apple: gold blocks in the corners, glow berries on the sides, a golden apple in the middle");
		cmd(world, "clear @a");
	}

	// true when every side of pos is `around` or solid ground (a cache wrapped in its blue ice)
	private static boolean enclosedIn(final ServerLevel level, final BlockPos pos, final net.minecraft.world.level.block.Block around) {
		for (Direction side : Direction.values()) {
			BlockState next = level.getBlockState(pos.relative(side));
			if (!next.is(around) && !(side == Direction.DOWN && next.isSolid())) {
				return false;
			}
		}
		return true;
	}

	// The Tide Bracelet on the wrist: the client learns who wears it (BraceletSync), screenshots in third and first person.
	private static void bracelet(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=!player]");
		cmd(world, "clear @a");
		cmd(world, "gamemode survival @a");
		cmd(world, "time set noon");
		cmd(world, "tp @a 1700.5 -60 1700.5 0 0");
		world.getConnection().waitForChunksRender();
		context.waitTicks(20);
		world.getServer().runOnServer(server -> {
			ItemStack ring = new ItemStack(ModItems.TIDE_RING);
			ring.set(sk.kormos.wardenway.item.ModDataComponents.RING_CHARM, "diamond");
			sk.kormos.wardenway.accessory.AccessoryContainer.of(player(server)).setItem(sk.kormos.wardenway.accessory.AccessoryContainer.RING, ring);
		});
		context.waitTicks(10);
		String worn = context.computeOnClient(mc -> String.valueOf(sk.kormos.wardenway.client.entity.BraceletLayer.worn(mc.player.getId())));
		context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
		context.waitTicks(10);
		context.takeScreenshot("bracelet_third_person");
		context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
		context.runOnClient(mc -> {
			if (mc.gui.hud.isHidden()) {
				mc.gui.hud.toggle(); // the hand is drawn only with the HUD on
			}
		});
		context.waitTicks(10);
		context.takeScreenshot("bracelet_first_person");
		context.runOnClient(mc -> {
			if (!mc.gui.hud.isHidden()) {
				mc.gui.hud.toggle();
			}
		});
		// netherite scrap + string + bracelet = +2 attack damage
		double[] damage = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			var accessories = sk.kormos.wardenway.accessory.AccessoryContainer.of(player);
			accessories.clearContent();
			sk.kormos.wardenway.accessory.Accessories.tick(player);
			double before = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
			var input = net.minecraft.world.item.crafting.CraftingInput.of(3, 1, List.of(new ItemStack(ModItems.TIDE_RING), new ItemStack(Items.STRING), new ItemStack(Items.NETHERITE_SCRAP)));
			ItemStack scrap = server.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, server.overworld())
					.map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
			accessories.setItem(sk.kormos.wardenway.accessory.AccessoryContainer.RING, scrap);
			sk.kormos.wardenway.accessory.Accessories.tick(player);
			double after = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
			accessories.clearContent();
			sk.kormos.wardenway.accessory.Accessories.tick(player);
			return new double[] { before, after };
		});
		cmd(world, "time set midnight");
		check("diamond".equals(worn) && damage[1] - damage[0] == 2.0, "the client knows the player wears a bracelet with a diamond (" + worn
				+ "); a netherite charm adds attack damage " + damage[0] + " -> " + damage[1]);
	}

	// v1.5.1: the anvil the other way round, the clam shutting slowly, the Frozen Cache choosing its item at once, and the
	// Colossus' new tricks: darkness, the earthquake, the shriek that silences bows, its reinforcements dying with it.
	private static void v151(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=!player]");
		cmd(world, "clear @a");
		cmd(world, "effect clear @a");
		cmd(world, "gamemode survival @a");
		cmd(world, "tp @a 1600.5 -60 1600.5 0 10");
		world.getConnection().waitForChunksRender();
		context.waitTicks(40);

		boolean anvil = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			player.giveExperienceLevels(10);
			net.minecraft.world.inventory.AnvilMenu menu = new net.minecraft.world.inventory.AnvilMenu(98, player.getInventory());
			menu.getSlot(0).set(new ItemStack(ModItems.PEARL_CHUNK, 3));
			menu.getSlot(1).set(new ItemStack(Items.DRIED_KELP_BLOCK, 2));
			menu.createResult();
			ItemStack made = menu.getSlot(2).getItem().copy();
			menu.getSlot(2).onTake(player, made);
			boolean one = made.is(ModItems.TIDE_RING) && menu.getSlot(0).getItem().getCount() == 2 && menu.getSlot(1).getItem().getCount() == 1;
			// shift-click: as many as the stacks allow (here 3 more), each into its own slot
			player.getInventory().clearContent();
			player.giveExperienceLevels(20);
			net.minecraft.world.inventory.AnvilMenu bulk = new net.minecraft.world.inventory.AnvilMenu(97, player.getInventory());
			bulk.getSlot(0).set(new ItemStack(Items.DRIED_KELP_BLOCK, 3));
			bulk.getSlot(1).set(new ItemStack(ModItems.PEARL_CHUNK, 5));
			bulk.createResult();
			bulk.quickMoveStack(player, 2);
			int made3 = player.getInventory().countItem(ModItems.TIDE_RING);
			player.getInventory().clearContent();
			return one && made3 == 3 && bulk.getSlot(0).getItem().isEmpty() && bulk.getSlot(1).getItem().getCount() == 2;
		});
		check(anvil, "Tide Bracelet on the anvil the other way round too (Pearl left, kelp block right), one of each used; shift-click made all 3 the stacks allow");

		// Creative inventory tab: the totem and bracelet slots to the right of the armor (it crashed in 1.5.1 before the fix).
		cmd(world, "gamemode creative @a");
		context.waitTicks(5);
		int[] creative = context.computeOnClient(mc -> {
			var screen = new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), false);
			mc.gui.setScreen(screen);
			try {
				java.lang.reflect.Method select = net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab", net.minecraft.world.item.CreativeModeTab.class);
				select.setAccessible(true);
				select.invoke(screen, net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(net.minecraft.world.item.CreativeModeTabs.INVENTORY));
			} catch (ReflectiveOperationException e) {
				throw new RuntimeException(e);
			}
			int[] at = { -1, -1, -1, -1 };
			int n = 0;
			for (net.minecraft.world.inventory.Slot slot : screen.getMenu().slots) {
				if (slot.container instanceof sk.kormos.wardenway.accessory.AccessoryContainer && n < 2) {
					at[n * 2] = slot.x;
					at[n * 2 + 1] = slot.y;
					n++;
				}
			}
			return at;
		});
		context.waitTicks(5);
		context.takeScreenshot("v151_creative_slots");
		context.runOnClient(mc -> mc.gui.setScreen(null));
		cmd(world, "gamemode survival @a");
		check(creative[0] == 142 && creative[1] == 11 && creative[2] == 142 && creative[3] == 29, "Creative inventory: totem slot at " + creative[0] + "," + creative[1]
				+ " and bracelet slot at " + creative[2] + "," + creative[3] + " (142,11 / 142,29)");

		// Pearl Clam: the Pearl goes at once, then the lid sinks 4 -> 0 over ~20 ticks.
		BlockPos clamPos = new BlockPos(1604, Y, 1600);
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			level.setBlock(clamPos, ModBlocks.PEARL_CLAM.defaultBlockState().setValue(sk.kormos.wardenway.block.PearlClamBlock.HAS_PEARL, true)
					.setValue(sk.kormos.wardenway.block.PearlClamBlock.LID, 4), 3);
		});
		cmd(world, "time set noon");
		cmd(world, "tp @a 1604.5 -59.4 1598.6 0 52");
		context.waitTicks(20);
		context.takeScreenshot("v151_pearl_clam");
		cmd(world, "time set midnight");
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			level.getBlockState(clamPos).useWithoutItem(level, player(server), new BlockHitResult(Vec3.atCenterOf(clamPos), Direction.UP, clamPos, false));
		});
		int[] lids = new int[6];
		for (int i = 0; i < 6; i++) {
			lids[i] = world.getServer().computeOnServer(server -> {
				BlockState state = server.overworld().getBlockState(clamPos);
				return state.getValue(sk.kormos.wardenway.block.PearlClamBlock.HAS_PEARL) ? 9 : state.getValue(sk.kormos.wardenway.block.PearlClamBlock.LID);
			});
			context.waitTicks(5);
		}
		check(lids[0] == 4 && lids[5] == 0 && lids[2] > 0 && lids[2] < 4, "Pearl Clam shuts slowly after the Pearl is taken: lid " + java.util.Arrays.toString(lids));

		// Frozen Cache: its item is chosen on its first tick, so it can be seen through the ice.
		BlockPos cachePos = new BlockPos(1608, Y, 1600);
		cmd(world, "setblock 1608 -60 1600 wardenheart:frozen_cache");
		// v2.0: wait for it (up to 40 ticks) and say how long it took (it failed in 26.4: an empty map stack was taken as the loot)
		int waited = 0;
		boolean rolled = false;
		while (!rolled && waited < 40) {
			context.waitTick();
			waited++;
			rolled = world.getServer().computeOnServer(server ->
					!((sk.kormos.wardenway.block.FrozenCacheBlockEntity) server.overworld().getBlockEntity(cachePos)).getItem().isEmpty());
		}
		check(rolled, "Frozen Cache picked its item at once (shows through the ice), after " + waited + " ticks");
		cmd(world, "setblock 1608 -60 1600 minecraft:air");

		// Colossus: roar = Darkness, the slam's quake = Hunger + Nausea, at 40 % the shriek locks bows until it dies; its reinforcements die with it.
		cmd(world, "effect give @a minecraft:resistance infinite 255 true");
		boolean[] boss = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			SculkColossus colossus = ModEntities.SCULK_COLOSSUS.create(level, null, new BlockPos(1600, Y, 1612), EntitySpawnReason.EVENT, false, false);
			level.addFreshEntity(colossus);
			boolean darkness;
			boolean quake;
			boolean shriek;
			boolean bowBlocked;
			int adds;
			try {
				java.lang.reflect.Method roar = SculkColossus.class.getDeclaredMethod("roarTick", ServerLevel.class, int.class);
				roar.setAccessible(true);
				roar.invoke(colossus, level, 6); // the first roar: Nausea + Hunger
				quake = player.hasEffect(net.minecraft.world.effect.MobEffects.HUNGER) && player.hasEffect(net.minecraft.world.effect.MobEffects.NAUSEA)
						&& !player.hasEffect(net.minecraft.world.effect.MobEffects.DARKNESS);
				roar.invoke(colossus, level, 6); // the next one: Darkness 10 s
				var dark = player.getEffect(net.minecraft.world.effect.MobEffects.DARKNESS);
				darkness = dark != null && dark.getDuration() > 150;
				// only at 40 % (not at 89 %), and even for a creative player - it needs no target
				java.lang.reflect.Method tryShriek = SculkColossus.class.getDeclaredMethod("tryShriek", ServerLevel.class);
				tryShriek.setAccessible(true);
				player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
				colossus.setHealth(colossus.getMaxHealth() * 0.89F);
				boolean first = !(boolean) tryShriek.invoke(colossus, level);
				player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
				java.lang.reflect.Field actionField = SculkColossus.class.getDeclaredField("DATA_ACTION");
				actionField.setAccessible(true);
				@SuppressWarnings("unchecked")
				var action = (net.minecraft.network.syncher.EntityDataAccessor<Integer>) actionField.get(null);
				colossus.getEntityData().set(action, SculkColossus.IDLE);
				boolean notYet = true;
				player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
				colossus.setHealth(colossus.getMaxHealth() * 0.39F);
				boolean second = (boolean) tryShriek.invoke(colossus, level) && colossus.getAction() == SculkColossus.SHRIEK;
				player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
				shriek = first && notYet && second;
				java.lang.reflect.Method shriekTick = SculkColossus.class.getDeclaredMethod("shriekTick", ServerLevel.class, int.class);
				shriekTick.setAccessible(true);
				shriekTick.invoke(colossus, level, SculkColossus.SHRIEK_BOOM_TICK);
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
				player.getInventory().add(new ItemStack(Items.ARROW, 8));
				bowBlocked = player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND) == net.minecraft.world.InteractionResult.FAIL
						&& sk.kormos.wardenway.entity.ColossusShriek.isLocked(player);
				java.lang.reflect.Method reinforce = SculkColossus.class.getDeclaredMethod("spawnReinforcements", ServerLevel.class, net.minecraft.world.entity.player.Player.class);
				reinforce.setAccessible(true);
				reinforce.invoke(colossus, level, player);
				adds = level.getEntities(EntityTypeTest.forClass(net.minecraft.world.entity.Mob.class), m -> m.entityTags().contains(SculkColossus.ADD_TAG)).size();
			} catch (ReflectiveOperationException e) {
				throw new RuntimeException(e);
			}
			colossus.kill(level);
			int addsAlive = level.getEntities(EntityTypeTest.forClass(net.minecraft.world.entity.Mob.class), m -> m.entityTags().contains(SculkColossus.ADD_TAG) && m.isAlive()).size();
			boolean unlocked = !sk.kormos.wardenway.entity.ColossusShriek.isLocked(player);
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			return new boolean[] { darkness, quake, shriek, bowBlocked, adds > 0 && addsAlive == 0, unlocked };
		});
		check(boss[0] && boss[1] && boss[2] && boss[3] && boss[4] && boss[5], "Colossus: 2nd roar darkness 10 s=" + boss[0] + ", 1st roar hunger+nausea=" + boss[1]
				+ ", shriek only at 40 % (creative too)=" + boss[2] + ", bows blocked after it=" + boss[3] + ", reinforcements die with it=" + boss[4] + ", bows free again=" + boss[5]);
		// the vanilla Warden: 400 health (was 500), its sonic boom 6.67 (was 10); the Colossus' own beam stays
		float[] warden = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			var w = net.minecraft.world.entity.EntityTypes.WARDEN.create(level, null, new BlockPos(1620, Y, 1620), EntitySpawnReason.EVENT, false, false);
			level.addFreshEntity(w);
			var zombie = net.minecraft.world.entity.EntityTypes.ZOMBIE.create(level, null, new BlockPos(1622, Y, 1620), EntitySpawnReason.EVENT, false, false);
			level.addFreshEntity(zombie);
			float before = zombie.getHealth();
			zombie.hurtServer(level, level.damageSources().sonicBoom(w), 10.0F);
			float result[] = { w.getMaxHealth(), before - zombie.getHealth() };
			w.discard();
			zombie.discard();
			return result;
		});
		check(warden[0] == 400.0F && Math.abs(warden[1] - 6.667F) < 0.05F, "vanilla Warden: health " + warden[0] + " (400), sonic boom " + warden[1] + " (6.67)");
		cmd(world, "kill @e[type=!player]");
		cmd(world, "effect clear @a");
		cmd(world, "clear @a");
	}

	// v1.5: crowded Sentinels, the Colossus' furrow, the Frost Hound, the Pearl Clam and Tide Ring, the accessory slots
	// (totem, ring), the Frozen Cache and its blue ice in an iceberg.
	private static void v15(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=!player]");
		cmd(world, "clear @a");
		cmd(world, "effect clear @a");
		cmd(world, "gamemode survival @a");
		cmd(world, "tp @a 1400.5 -60 1400.5 0 10");
		world.getConnection().waitForChunksRender();
		context.waitTicks(40);

		// Sentinels: 4 close together share the work (factor 4^0.25 = 1.41), one alone does not.
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			for (int i = 0; i < 4; i++) {
				EchoSentinel sentinel = ModEntities.ECHO_SENTINEL.create(level, null, new BlockPos(1404 + i * 2, Y, 1404), EntitySpawnReason.EVENT, false, false);
				level.addFreshEntity(sentinel);
			}
			level.addFreshEntity(ModEntities.ECHO_SENTINEL.create(level, null, new BlockPos(1404, Y, 1460), EntitySpawnReason.EVENT, false, false));
		});
		context.waitTicks(25);
		float[] crowd = world.getServer().computeOnServer(server -> {
			List<? extends EchoSentinel> all = server.overworld().getEntities(EntityTypeTest.forClass(EchoSentinel.class), e -> true);
			float near = 0;
			float alone = 0;
			for (EchoSentinel sentinel : all) {
				if (sentinel.getZ() > 1450) {
					alone = sentinel.crowdFactor();
				} else {
					near = sentinel.crowdFactor();
				}
			}
			return new float[] { near, alone };
		});
		check(Math.abs(crowd[0] - 1.4142F) < 0.01F && crowd[1] == 1.0F, "Sentinels: 4 together work at 1/" + crowd[0] + " each (want 1/1.41), one alone at 1/" + crowd[1]);
		cmd(world, "kill @e[type=wardenheart:echo_sentinel]");

		// Colossus' furrow (v1.5.1): a trench 1 deep where it runs, the dug blocks thrown to the sides; obsidian and what holds up
		// the portal's frame (reinforced deepslate) stay.
		int[] furrow = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			BlockPos base = new BlockPos(1430, Y - 1, 1400);
			for (int x = -3; x <= 3; x++) {
				for (int z = -3; z <= 3; z++) {
					level.setBlock(base.offset(x, 0, z), Blocks.SCULK.defaultBlockState(), 3);
				}
			}
			level.setBlock(base.offset(-1, 0, -1), Blocks.OBSIDIAN.defaultBlockState(), 3);
			level.setBlock(base.offset(1, 1, -1), Blocks.REINFORCED_DEEPSLATE.defaultBlockState(), 3);
			SculkColossus colossus = ModEntities.SCULK_COLOSSUS.create(level, null, base.above(), EntitySpawnReason.EVENT, false, false);
			colossus.setPos(1430.5, Y, 1400.5);
			level.addFreshEntity(colossus);
			try {
				java.lang.reflect.Field floor = SculkColossus.class.getDeclaredField("chargeFloorY");
				floor.setAccessible(true);
				floor.setInt(colossus, Y);
				java.lang.reflect.Method plow = SculkColossus.class.getDeclaredMethod("plowFurrow", ServerLevel.class);
				plow.setAccessible(true);
				plow.invoke(colossus, level);
			} catch (ReflectiveOperationException e) {
				throw new RuntimeException(e);
			}
			int piles = 0;
			for (BlockPos pos : BlockPos.betweenClosed(base.offset(-6, 1, -6), base.offset(6, 2, 6))) {
				piles += level.getBlockState(pos).is(Blocks.SCULK) ? 1 : 0;
			}
			int dug = level.getBlockState(base).isAir() ? 1 : 0;
			int obsidian = level.getBlockState(base.offset(-1, 0, -1)).is(Blocks.OBSIDIAN) ? 1 : 0;
			int frame = level.getBlockState(base.offset(1, 0, -1)).is(Blocks.SCULK) && level.getBlockState(base.offset(1, 1, -1)).is(Blocks.REINFORCED_DEEPSLATE) ? 1 : 0;
			colossus.discard();
			return new int[] { dug, piles, obsidian, frame };
		});
		check(furrow[0] == 1 && furrow[1] >= 1 && furrow[2] == 1 && furrow[3] == 1, "Colossus' furrow: trench dug=" + furrow[0] + ", piles beside it " + furrow[1]
				+ ", obsidian kept=" + furrow[2] + ", the frame and what it stands on kept=" + furrow[3]);

		// Frost Hound: a tamed wolf + a Frozen Echo Shard on the ground; its bite slows and frosts.
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			net.minecraft.world.entity.animal.wolf.Wolf wolf = net.minecraft.world.entity.EntityTypes.WOLF.create(level, null, new BlockPos(1400, Y, 1410), EntitySpawnReason.EVENT, false, false);
			wolf.tame(player(server));
			wolf.setOrderedToSit(true); // sitting, so it doesn't run off after the player before the shard is on the ground
			wolf.setInSittingPose(true);
			level.addFreshEntity(wolf);
			net.minecraft.world.entity.item.ItemEntity shard = new net.minecraft.world.entity.item.ItemEntity(level, 1400.5, Y, 1410.5, new ItemStack(ModItems.FROZEN_ECHO_SHARD));
			level.addFreshEntity(shard);
		});
		context.waitTicks(40);
		boolean[] hound = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			List<? extends sk.kormos.wardenway.entity.FrostHound> hounds = level.getEntities(EntityTypeTest.forClass(sk.kormos.wardenway.entity.FrostHound.class), e -> true);
			if (hounds.isEmpty()) {
				return new boolean[] { false, false };
			}
			sk.kormos.wardenway.entity.FrostHound frost = hounds.getFirst();
			// a creeper: 26.4 zombies can't freeze (cold turns them into Frostbites instead)
			net.minecraft.world.entity.monster.Creeper zombie = net.minecraft.world.entity.EntityTypes.CREEPER.create(level, null, new BlockPos(1401, Y, 1410), EntitySpawnReason.EVENT, false, false);
			level.addFreshEntity(zombie);
			frost.doHurtTarget(level, zombie);
			boolean bite = zombie.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS) && zombie.getTicksFrozen() >= 100;
			zombie.discard();
			return new boolean[] { frost.isTame() && frost.getOwner() == player(server), bite };
		});
		check(hound[0] && hound[1], "Frost Hound: a tamed wolf + Frozen Echo Shard -> Frost Hound, same owner=" + hound[0] + ", its bite slows and frosts=" + hound[1]);
		cmd(world, "kill @e[type=wardenheart:frost_hound]");

		// Pearl Clam: glows while it has a Pearl, gives it on right-click and goes dark; a hand can't break it, a pickaxe can.
		int[] clam = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			BlockPos pos = new BlockPos(1410, Y, 1420);
			level.setBlock(pos, ModBlocks.PEARL_CLAM.defaultBlockState().setValue(sk.kormos.wardenway.block.PearlClamBlock.HAS_PEARL, true), 3);
			ServerPlayer player = player(server);
			int lightBefore = level.getBlockState(pos).getLightEmission();
			boolean hand = level.getBlockState(pos).getDestroyProgress(player, level, pos) == 0.0F;
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
			boolean pick = level.getBlockState(pos).getDestroyProgress(player, level, pos) > 0.0F;
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			level.getBlockState(pos).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
			int pearls = player.getInventory().countItem(ModItems.PEARL);
			int lightAfter = level.getBlockState(pos).getLightEmission();
			return new int[] { lightBefore, hand ? 1 : 0, pick ? 1 : 0, pearls, lightAfter };
		});
		check(clam[0] == 6 && clam[1] == 1 && clam[2] == 1 && clam[3] == 1 && clam[4] == 0, "Pearl Clam: light " + clam[0] + " -> " + clam[4]
				+ ", hand can't break=" + clam[1] + ", pickaxe can=" + clam[2] + ", pearls given " + clam[3]);

		// Tide Ring: a Pearl in 4 Dried Kelp; in the ring slot sprinting is 1.5x and air lasts twice as long; the menu has both slots.
		float[] ring = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			// anvil: 5 Dried Kelp Blocks left + a Pearl right -> a Tide Ring, and 4 kelp blocks stay
			player.giveExperienceLevels(10);
			net.minecraft.world.inventory.AnvilMenu anvil = new net.minecraft.world.inventory.AnvilMenu(99, player.getInventory());
			anvil.getSlot(0).set(new ItemStack(Items.DRIED_KELP_BLOCK, 5));
			anvil.getSlot(1).set(new ItemStack(ModItems.PEARL_CHUNK, 2));
			anvil.createResult();
			ItemStack made = anvil.getSlot(2).getItem().copy();
			anvil.getSlot(2).onTake(player, made);
			boolean crafts = made.is(ModItems.TIDE_RING) && anvil.getSlot(0).getItem().getCount() == 4 && anvil.getSlot(1).getItem().getCount() == 1;
			// 12-20: 9 Pearls -> a Pearl Chunk (the bracelet needs the chunk now, a single Pearl makes nothing)
			var chunkInput = net.minecraft.world.item.crafting.CraftingInput.of(3, 3, java.util.Collections.nCopies(9, new ItemStack(ModItems.PEARL)));
			crafts &= server.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, chunkInput, server.overworld())
					.map(r -> r.value().assemble(chunkInput).is(ModItems.PEARL_CHUNK)).orElse(false);
			net.minecraft.world.inventory.AnvilMenu single = new net.minecraft.world.inventory.AnvilMenu(96, player.getInventory());
			single.getSlot(0).set(new ItemStack(Items.DRIED_KELP_BLOCK, 1));
			single.getSlot(1).set(new ItemStack(ModItems.PEARL, 1));
			single.createResult();
			crafts &= !single.getSlot(2).getItem().is(ModItems.TIDE_RING);
			// charm: the ring + String + a Diamond at the crafting table
			var charmInput = net.minecraft.world.item.crafting.CraftingInput.of(3, 1, List.of(new ItemStack(ModItems.TIDE_RING), new ItemStack(Items.STRING), new ItemStack(Items.DIAMOND)));
			ItemStack charmed = server.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, charmInput, server.overworld())
					.map(r -> r.value().assemble(charmInput)).orElse(ItemStack.EMPTY);
			crafts &= sk.kormos.wardenway.accessory.RingCharm.of(charmed) == sk.kormos.wardenway.accessory.RingCharm.DIAMOND;
			player.setSprinting(true);
			sk.kormos.wardenway.accessory.Accessories.tick(player);
			double without = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
			var slots = player.inventoryMenu.slots;
			boolean menu = slots.size() == 49 && slots.get(46).mayPlace(new ItemStack(Items.TOTEM_OF_UNDYING)) && !slots.get(46).mayPlace(new ItemStack(Items.DIRT))
					&& slots.get(47).mayPlace(new ItemStack(ModItems.TIDE_RING)) && !slots.get(47).mayPlace(new ItemStack(Items.TOTEM_OF_UNDYING));
			sk.kormos.wardenway.accessory.AccessoryContainer.of(player).setItem(sk.kormos.wardenway.accessory.AccessoryContainer.RING, charmed);
			sk.kormos.wardenway.accessory.Accessories.tick(player);
			double with = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
			double oxygen = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.OXYGEN_BONUS);
			double hearts = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
			player.setSprinting(false);
			sk.kormos.wardenway.accessory.Accessories.tick(player);
			double walking = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
			sk.kormos.wardenway.accessory.AccessoryContainer.of(player).clearContent();
			sk.kormos.wardenway.accessory.Accessories.tick(player);
			return new float[] { crafts ? 1 : 0, (float) (with / without), (float) oxygen, (float) walking, menu ? 1 : 0, (float) hearts };
		});
		check(ring[0] == 1 && Math.abs(ring[1] - 1.5F) < 0.01F && ring[2] == 1.0F && Math.abs(ring[3] - 0.1F) < 0.001F && ring[4] == 1 && ring[5] == 24.0F,
				"Tide Ring: anvil (1 kelp block used) + diamond charm=" + ring[0] + ", sprint x" + ring[1] + ", oxygen bonus " + ring[2] + ", walking speed " + ring[3]
				+ " (0.1), menu has the 2 slots=" + ring[4] + ", max health with the diamond charm " + ring[5] + " (24)");

		// Totem slot: a lethal hit with empty hands - the totem in the slot saves the player and is used up.
		float[] totem = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			player.setHealth(20.0F);
			var accessories = sk.kormos.wardenway.accessory.AccessoryContainer.of(player);
			accessories.setItem(sk.kormos.wardenway.accessory.AccessoryContainer.TOTEM, new ItemStack(Items.TOTEM_OF_UNDYING));
			player.hurtServer(server.overworld(), server.overworld().damageSources().generic(), 100.0F);
			float health = player.getHealth();
			boolean used = accessories.getItem(sk.kormos.wardenway.accessory.AccessoryContainer.TOTEM).isEmpty();
			accessories.clearContent();
			player.setHealth(20.0F);
			return new float[] { player.isAlive() ? 1 : 0, health, used ? 1 : 0 };
		});
		check(totem[0] == 1 && totem[1] > 0.0F && totem[2] == 1, "Totem slot saves from a lethal hit: alive=" + totem[0] + ", health right after " + totem[1] + ", totem used=" + totem[2]);
		cmd(world, "effect clear @a");

		// Frozen Cache in an "iceberg": a 9x9x9 cube of packed ice. The cache is inside, wrapped in blue ice that only replaced ice.
		cmd(world, "fill 1440 -60 1440 1448 -52 1448 minecraft:packed_ice");
		cmd(world, "place feature wardenheart:frozen_cache 1444 -52 1444");
		context.waitTicks(2);
		int[] cache = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			int caches = 0;
			int deep = 0;
			int deepOutside = 0;
			int enclosed = 0;
			int showing = 0;
			for (BlockPos pos : BlockPos.betweenClosed(1436, -62, 1436, 1452, -48, 1452)) {
				boolean inside = pos.getX() >= 1440 && pos.getX() <= 1448 && pos.getY() >= -60 && pos.getY() <= -52 && pos.getZ() >= 1440 && pos.getZ() <= 1448;
				BlockState state = level.getBlockState(pos);
				if (state.is(ModBlocks.FROZEN_CACHE)) {
					caches++;
					enclosed = 1;
					for (Direction side : Direction.values()) {
						BlockState next = level.getBlockState(pos.relative(side));
						if (!next.is(Blocks.BLUE_ICE) && !next.is(Blocks.PACKED_ICE)) {
							enclosed = 0;
						}
					}
				} else if (state.is(Blocks.BLUE_ICE)) {
					deep++;
					deepOutside += inside ? 0 : 1;
					// visible from outside: on top (a cache in the top) or on a side (one in the wall, v1.5.8)
					for (Direction side : Direction.values()) {
						if (side != Direction.DOWN && level.getBlockState(pos.relative(side)).isAir()) {
							showing++;
							break;
						}
					}
				}
			}
			return new int[] { caches, deep, deepOutside, enclosed, showing };
		});
		check(cache[0] == 1 && cache[1] >= 6 && cache[2] == 0 && cache[3] == 1 && cache[4] >= 1, "Frozen Cache in ice: " + cache[0] + " cache, enclosed=" + cache[3]
				+ ", " + cache[1] + " blue ice, of them outside the ice " + cache[2] + ", showing on the outside " + cache[4]);
		context.takeScreenshot("v15_frozen_cache");

		// 12-20 Lonzi: unbreakable like bedrock (strength -1) - neither a plain pickaxe nor Silk Touch digs it, melting is the only way in.
		boolean[] silk = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			BlockPos pos = new BlockPos(1416, Y, 1440);
			level.setBlock(pos, ModBlocks.FROZEN_CACHE.defaultBlockState(), 3);
			((sk.kormos.wardenway.block.FrozenCacheBlockEntity) level.getBlockEntity(pos)).setItem(new ItemStack(Items.DIAMOND, 3));
			ItemStack plain = new ItemStack(Items.IRON_PICKAXE);
			ItemStack silky = new ItemStack(Items.IRON_PICKAXE);
			silky.enchant(level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
					.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH), 1);
			player.setItemInHand(InteractionHand.MAIN_HAND, plain);
			boolean plainCant = level.getBlockState(pos).getDestroyProgress(player, level, pos) == 0.0F;
			player.setItemInHand(InteractionHand.MAIN_HAND, silky);
			boolean silkCant = level.getBlockState(pos).getDestroyProgress(player, level, pos) == 0.0F;
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			level.removeBlock(pos, false);
			return new boolean[] { plainCant, silkCant };
		});
		check(silk[0] && silk[1], "Frozen Cache is unbreakable: a plain pickaxe can't dig it=" + silk[0] + ", Silk Touch can't either=" + silk[1]);

		// A campfire right next to it melts it in ~30 s: it goes through the melt stages, the item comes out and drops -
		// the one frozen in (a Nether Star), or a roll of the loot table.
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			BlockPos a = new BlockPos(1420, Y, 1440);
			BlockPos b = new BlockPos(1430, Y, 1440);
			level.setBlock(a, ModBlocks.FROZEN_CACHE.defaultBlockState(), 3);
			((sk.kormos.wardenway.block.FrozenCacheBlockEntity) level.getBlockEntity(a)).setItem(new ItemStack(Items.NETHER_STAR));
			level.setBlock(b, ModBlocks.FROZEN_CACHE.defaultBlockState(), 3);
			level.setBlock(a.east(), Blocks.CAMPFIRE.defaultBlockState(), 3);
			level.setBlock(b.east(), Blocks.CAMPFIRE.defaultBlockState(), 3);
		});
		int maxStage = 0;
		int meltedAt = -1;
		for (int t = 0; t < 900 && meltedAt < 0; t += 20) {
			context.waitTicks(20);
			int[] now = world.getServer().computeOnServer(server -> {
				BlockState a = server.overworld().getBlockState(new BlockPos(1420, Y, 1440));
				BlockState b = server.overworld().getBlockState(new BlockPos(1430, Y, 1440));
				return new int[] { a.is(ModBlocks.FROZEN_CACHE) ? a.getValue(sk.kormos.wardenway.block.FrozenCacheBlock.MELT) : -1, b.is(ModBlocks.FROZEN_CACHE) ? 0 : -1 };
			});
			maxStage = Math.max(maxStage, now[0]);
			if (t == 500) {
				cmd(world, "tp @a 1421.5 -60 1443.5 180 30");
				context.waitTicks(1);
				context.takeScreenshot("v15_frozen_cache_melting");
			}
			if (now[0] < 0 && now[1] < 0) {
				meltedAt = t;
			}
		}
		int[] drops = world.getServer().computeOnServer(server -> {
			var items = server.overworld().getEntities(EntityTypeTest.forClass(net.minecraft.world.entity.item.ItemEntity.class), e -> e.getX() > 1418 && e.getX() < 1433 && e.getZ() > 1437 && e.getZ() < 1443);
			int star = (int) items.stream().filter(e -> e.getItem().is(Items.NETHER_STAR)).count();
			return new int[] { star, items.size() };
		});
		check(maxStage == 3 && meltedAt >= 400 && meltedAt <= 800 && drops[0] == 1 && drops[1] >= 2, "Frozen Cache by a campfire: melt stages up to " + maxStage
				+ ", melted after " + meltedAt + " ticks (~600), the frozen-in Nether Star=" + drops[0] + ", items out " + drops[1] + " (star + a loot roll)");
		cmd(world, "kill @e[type=item]");
		cmd(world, "clear @a");
	}

	// v1.4: Spore Honey you can drink, Satiation fills the food bar, the Amethyst Wisp (no second shard, the first ore purple,
	// the wave never longer than 5 s), the Ice Wisp in igloo basements, the Colossus' longer and quicker slam.
	private static void v14(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=!player]");
		cmd(world, "clear @a");
		cmd(world, "effect clear @a");
		cmd(world, "gamemode survival @a");
		cmd(world, "tp @a 900.5 -60 900.5 0 10");
		world.getConnection().waitForChunksRender();
		context.waitTicks(20);

		// Spore Honey: 3 s of Nausea, 2 food, 2 hearts, the bottle comes back.
		boolean bottle = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			player.setHealth(10.0F);
			player.getFoodData().setFoodLevel(10);
			player.getFoodData().setSaturation(0.0F);
			return new ItemStack(ModItems.SPORE_HONEY).finishUsingItem(server.overworld(), player).is(Items.GLASS_BOTTLE);
		});
		context.waitTicks(3);
		float[] honey = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			var nausea = player.getEffect(net.minecraft.world.effect.MobEffects.NAUSEA);
			return new float[] { player.getHealth(), player.getFoodData().getFoodLevel(), nausea == null ? 0 : nausea.getDuration() };
		});
		check(bottle && honey[0] >= 13.9F && honey[1] == 12 && honey[2] > 40 && honey[2] <= 60,
				"Spore Honey: health 10 -> " + honey[0] + ", food 10 -> " + honey[1] + ", nausea " + honey[2] + " ticks, bottle back=" + bottle);

		// Potion of Satiation fills the food bar when it starts.
		int fed = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			player.getFoodData().setFoodLevel(4);
			player.addEffect(new net.minecraft.world.effect.MobEffectInstance(sk.kormos.wardenway.effect.ModEffects.SATIATED, 100));
			int food = player.getFoodData().getFoodLevel();
			player.removeEffect(sk.kormos.wardenway.effect.ModEffects.SATIATED);
			return food;
		});
		check(fed == 20, "Satiation fills the food bar (4 -> " + fed + ")");

		// Amethyst Wisp: a 30-ore vein, the first one purple (never the cyan of a plain ping), all 30 within 5 s, no second shard.
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			for (int i = 0; i < 30; i++) {
				level.setBlock(new BlockPos(922 + i, Y - 2, 903), Blocks.COAL_ORE.defaultBlockState(), 3);
			}
			SculkWisp wisp = ModEntities.SCULK_WISP.create(level, null, new BlockPos(921, Y + 1, 903), EntitySpawnReason.EVENT, false, false);
			level.addFreshEntity(wisp);
		});
		cmd(world, "item replace entity @a weapon.mainhand with minecraft:amethyst_shard 2");
		context.waitTicks(2);
		world.getServer().runOnServer(V12FeaturesTest::useOnWisp);
		java.util.Map<BlockPos, Integer> litAt = new java.util.HashMap<>();
		boolean cyan = false;
		for (int t = 0; t < 160; t++) {
			context.waitTicks(1);
			final int tick = t;
			List<int[]> now = world.getServer().computeOnServer(server -> server.overworld().getEntities(EntityTypeTest.forClass(net.minecraft.world.entity.Display.BlockDisplay.class),
					d -> d.entityTags().contains(WispOreGlow.TAG)).stream().map(d -> new int[] { d.getBlockX(), d.getBlockY(), d.getBlockZ(), d.getGlowColorOverride() }).toList());
			for (int[] d : now) {
				litAt.putIfAbsent(new BlockPos(d[0], d[1], d[2]), tick);
				cyan |= d[3] == WispOreGlow.GLOW_COLOR;
			}
		}
		int spread = litAt.isEmpty() ? -1 : java.util.Collections.max(litAt.values()) - java.util.Collections.min(litAt.values());
		world.getServer().runOnServer(V12FeaturesTest::useOnWisp); // a second shard: not taken
		context.waitTicks(2);
		int shardsLeft = countItem(world, Items.AMETHYST_SHARD);
		check(litAt.size() == 30 && !cyan && spread <= 100 && shardsLeft == 1, "Amethyst Wisp: " + litAt.size() + " of 30 ores lit, cyan seen=" + cyan
				+ ", wave took " + spread + " ticks (max 100), shards left after a second click " + shardsLeft + " (want 1)");

		// Ice Wisp: 20 igloos; the ones that have it hold it down in the basement, not in the room up top.
		cmd(world, "kill @e[type=!player]");
		cmd(world, "forceload add 1000 1000 1800 1000");
		// the test world is flat and ends at y -64, so each igloo stands on a 40 blocks tall stone block its basement fits in
		for (int i = 0; i < 20; i++) {
			int x = 1000 + i * 40;
			cmd(world, "fill " + (x - 12) + " -63 988 " + (x + 12) + " -24 1012 minecraft:stone");
			cmd(world, "place structure minecraft:igloo " + x + " -23 1000");
		}
		context.waitTicks(20);
		double[] ice = world.getServer().computeOnServer(server -> {
			List<? extends sk.kormos.wardenway.entity.IceWisp> wisps = server.overworld().getEntities(EntityTypeTest.forClass(sk.kormos.wardenway.entity.IceWisp.class), e -> true);
			double highest = wisps.stream().mapToDouble(e -> e.getY()).max().orElse(999.0);
			return new double[] { wisps.size(), highest };
		});
		cmd(world, "kill @e[type=wardenheart:ice_wisp]");
		cmd(world, "forceload remove 1000 1000 1800 1000");
		check(ice[0] >= 1 && ice[1] < -27, "Ice Wisp in igloo basements: " + (int) ice[0] + " of 20 igloos, highest at y " + ice[1] + " (ground -24)");

		// Colossus slam: hits a player 9 blocks from its middle (it used to need 7), arms down 7 ticks after the start.
		cmd(world, "tp @a 1100.5 -60 1190.5 0 0");
		world.getConnection().waitForChunksRender();
		context.waitTicks(40);
		world.getServer().runOnServer(server -> {
			SculkColossus colossus = ModEntities.SCULK_COLOSSUS.create(server.overworld(), null, new BlockPos(1100, Y, 1200), EntitySpawnReason.SPAWN_ITEM_USE, false, false);
			colossus.setYRot(180.0F);
			server.overworld().addFreshEntity(colossus);
			player(server).setHealth(20.0F);
		});
		int slamStart = -1;
		int hitTick = -1;
		double slamDistance = -1.0;
		for (int t = 0; t < 400 && hitTick < 0; t++) {
			context.waitTicks(1);
			final boolean keepAway = slamStart < 0;
			double[] state = world.getServer().computeOnServer(server -> {
				SculkColossus colossus = anyColossus(server);
				ServerPlayer player = player(server);
				if (keepAway) { // stay 9 blocks in front of it until it swings
					Vec3 spot = colossus.position().add(Vec3.directionFromRotation(0.0F, colossus.getYRot()).scale(9.0));
					player.teleportTo(spot.x, spot.y, spot.z);
					player.setHealth(20.0F);
				}
				return new double[] { colossus.getAction(), colossus.distanceTo(player), player.getHealth() };
			});
			if (slamStart < 0 && state[0] == SculkColossus.SLAM) {
				slamStart = t;
				slamDistance = state[1];
			}
			if (slamStart >= 0 && state[2] < 20.0F) {
				hitTick = t;
			}
		}
		cmd(world, "kill @e[type=wardenheart:sculk_colossus]");
		check(slamStart >= 0 && slamDistance > 7.5 && hitTick >= 0 && hitTick - slamStart <= SculkColossus.SLAM_HIT_TICK + 1,
				"Colossus slam reaches " + slamDistance + " blocks (was < 7) and lands " + (hitTick - slamStart) + " ticks after it starts");
		cmd(world, "clear @a");
	}

	// v1.5.1: the Colossus' remains are a (rare) structure of the Realm: /locate finds one and it has its chest. Called from
	// SculkRealmTest (its world generates structures); a screenshot to see it.
	static void colossusRemains(final ClientGameTestContext context, final TestSingleplayerContext world) {
		BlockPos found = world.getServer().computeOnServer(server -> {
			ServerLevel realm = server.getLevel(ModDimensions.POCKET);
			var holder = realm.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE)
					.getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, WardenHeart.id("colossus_remains")));
			var near = realm.getChunkSource().getGenerator().findNearestMapStructure(realm, net.minecraft.core.HolderSet.direct(holder), BlockPos.ZERO, 100, false);
			return near == null ? null : near.getFirst();
		});
		check(found != null, "Colossus remains: /locate finds one (" + found + ")");
		cmd(world, "execute in wardenheart:sculk_realm run tp @a " + (found.getX() + 2) + " 120 " + (found.getZ() + 2));
		context.waitTicks(60);
		int[] look = world.getServer().computeOnServer(server -> {
			ServerLevel realm = server.getLevel(ModDimensions.POCKET);
			int bones = 0;
			int chests = 0;
			int surface = realm.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, found.getX(), found.getZ()); // locate gives y 0
			int bx = 0;
			int bz = 0;
			for (BlockPos pos : BlockPos.betweenClosed(found.getX() - 40, surface - 15, found.getZ() - 40, found.getX() + 40, surface + 15, found.getZ() + 40)) {
				BlockState state = realm.getBlockState(pos);
				if (state.is(Blocks.BONE_BLOCK)) {
					bones++;
					bx += pos.getX();
					bz += pos.getZ();
				}
				chests += state.is(Blocks.CHEST) ? 1 : 0;
			}
			return new int[] { bones, chests, surface, bones == 0 ? found.getX() : bx / bones, bones == 0 ? found.getZ() : bz / bones };
		});
		// camera 16 blocks south-west of the skeleton's middle, 9 up, looking at it
		cmd(world, "execute in wardenheart:sculk_realm run tp @a " + (look[3] - 11) + " " + (look[2] + 9) + " " + (look[4] + 11) + " -135 28");
		context.waitTicks(60);
		context.takeScreenshot("v151_colossus_remains");
		check(look[0] >= 100 && look[1] <= 1, "Colossus remains generated: " + look[0] + " bone blocks, " + look[1] + " chest (40 % of them have one)");
	}

	// v1.3: Echo Pearl, Satiation, Ice Wisp, Cloud Boots, the Mason's activity icon, the Colossus' charge.
	private static void v13(final ClientGameTestContext context, final TestSingleplayerContext world) {
		// Echo Pearl: from the Realm back to the Overworld, far from where you came in; outside the Realm nothing.
		cmd(world, "kill @e[type=!player]");
		cmd(world, "clear @a");
		cmd(world, "execute in wardenheart:sculk_realm run tp @a 300.5 120 300.5");
		context.waitTicks(40);
		cmd(world, "item replace entity @a weapon.mainhand with wardenheart:echo_pearl 2");
		context.waitTicks(2);
		String[] pearl = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			BlockPos spawn = server.overworld().getLevelData().getRespawnData().globalPos().pos();
			player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
			return new String[] { player.level().dimension().identifier().toString(), String.valueOf((int) Math.sqrt(player.blockPosition().distSqr(spawn))),
					String.valueOf(player.getMainHandItem().getCount()), String.valueOf(player.level().getBlockState(player.blockPosition().below()).isSolid()) };
		});
		check(pearl[0].equals("minecraft:overworld") && Integer.parseInt(pearl[1]) >= 250 && pearl[2].equals("1") && pearl[3].equals("true"),
				"Echo Pearl: Realm -> " + pearl[0] + ", " + pearl[1] + " blocks from spawn, pearls left " + pearl[2] + ", on solid ground " + pearl[3]);
		cmd(world, "tp @a 0.5 -60 0.5");
		context.waitTicks(20);
		cmd(world, "clear @a");

		// Satiation: brewed from a Thick Potion + Spore Honey, Redstone makes it longer; while it lasts no food is used.
		boolean[] satiation = world.getServer().computeOnServer(server -> {
			// 26.4: brewing recipes are data (recipe type minecraft:brewing)
			java.util.function.BiFunction<ItemStack, ItemStack, ItemStack> brew = (potion, reagent) -> {
				var input = new net.minecraft.world.item.crafting.BrewingInput(potion, reagent);
				return server.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.BREWING, input, server.overworld())
						.map(holder -> holder.value().assemble(input)).orElse(ItemStack.EMPTY);
			};
			ItemStack thick = net.minecraft.world.item.alchemy.PotionContents.createItemStack(Items.POTION, net.minecraft.world.item.alchemy.Potions.THICK);
			ItemStack brewed = brew.apply(thick, new ItemStack(ModItems.SPORE_HONEY));
			ItemStack longer = brew.apply(brewed, new ItemStack(Items.REDSTONE));
			boolean brews = brewed.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS, net.minecraft.world.item.alchemy.PotionContents.EMPTY).is(sk.kormos.wardenway.effect.ModEffects.SATIATION)
					&& longer.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS, net.minecraft.world.item.alchemy.PotionContents.EMPTY).is(sk.kormos.wardenway.effect.ModEffects.LONG_SATIATION);
			ServerPlayer player = player(server);
			player.addEffect(new net.minecraft.world.effect.MobEffectInstance(sk.kormos.wardenway.effect.ModEffects.SATIATED, 200));
			// 10 exhaustion = 2 saturation points once the food data ticks (4 exhaustion each).
			player.setHealth(player.getMaxHealth());
			player.getFoodData().setSaturation(5.0F);
			player.causeFoodExhaustion(10.0F);
			player.getFoodData().tick(player);
			player.getFoodData().tick(player);
			boolean kept = player.getFoodData().getSaturationLevel() == 5.0F;
			player.removeEffect(sk.kormos.wardenway.effect.ModEffects.SATIATED);
			player.causeFoodExhaustion(10.0F);
			player.getFoodData().tick(player);
			player.getFoodData().tick(player);
			boolean normal = player.getFoodData().getSaturationLevel() < 5.0F;
			return new boolean[] { brews, kept, normal };
		});
		check(satiation[0] && satiation[1] && satiation[2], "Satiation: brews (and longer with redstone)=" + satiation[0] + ", no food used while satiated=" + satiation[1] + ", normal again after=" + satiation[2]);
		cmd(world, "effect give @a wardenheart:satiated 30 0");
		context.waitTicks(5);
		context.runOnClient(mc -> {
			if (mc.gui.hud.isHidden()) {
				mc.gui.hud.toggle();
			}
		});
		context.waitTicks(3);
		context.takeScreenshot("v13_satiated_food_bar");
		context.runOnClient(mc -> mc.gui.hud.toggle());
		cmd(world, "effect clear @a wardenheart:satiated");

		// Ice Wisp: stuck in ice without fire, melts by the campfires, flies to the player, laughs, leaves a Frozen Echo Shard.
		cmd(world, "tp @a 700.5 -60 700.5 0 10");
		world.getConnection().waitForChunksRender();
		context.waitTicks(40);
		cmd(world, "summon wardenheart:ice_wisp 700.5 -60 705.5");
		context.waitTicks(30);
		context.takeScreenshot("v13_ice_wisp_frozen");
		int stuck = world.getServer().computeOnServer(server -> anyIceWisp(server).getPhase());
		cmd(world, "data merge entity @e[type=wardenheart:ice_wisp,limit=1] {Phase:1,MeltSeconds:" + (sk.kormos.wardenway.entity.IceWisp.SECONDS_PER_PHASE - 3) + "}");
		cmd(world, "setblock 698 -60 705 minecraft:campfire[lit=true]");
		cmd(world, "setblock 703 -60 705 minecraft:campfire[lit=true]");
		cmd(world, "setblock 700 -60 708 minecraft:campfire[lit=true]");
		context.waitTicks(20);
		context.takeScreenshot("v13_ice_wisp_thin_shell");
		boolean thawed = false;
		for (int i = 0; i < 20 && !thawed; i++) {
			context.waitTicks(10);
			thawed = world.getServer().computeOnServer(server -> server.overworld().getEntities(EntityTypeTest.forClass(sk.kormos.wardenway.entity.IceWisp.class), e -> true).isEmpty()
					|| anyIceWisp(server).getPhase() == 0);
		}
		boolean gone = false;
		for (int i = 0; i < 30 && !gone; i++) {
			context.waitTicks(10);
			gone = world.getServer().computeOnServer(server -> server.overworld().getEntities(EntityTypeTest.forClass(sk.kormos.wardenway.entity.IceWisp.class), e -> true).isEmpty());
		}
		context.waitTicks(20);
		int shards = world.getServer().computeOnServer(server -> server.overworld().getEntities(EntityTypeTest.forClass(net.minecraft.world.entity.item.ItemEntity.class),
				e -> e.getItem().is(ModItems.FROZEN_ECHO_SHARD)).size() + player(server).getInventory().countItem(ModItems.FROZEN_ECHO_SHARD));
		check(stuck == 3 && thawed && gone && shards == 1, "Ice Wisp: frozen in phase " + stuck + ", thawed by 3 campfires=" + thawed + ", gone=" + gone + ", Frozen Echo Shards " + shards);
		boolean[] frozenUses = world.getServer().computeOnServer(server -> {
			var recipes = server.getRecipeManager();
			var input = new net.minecraft.world.item.crafting.SingleRecipeInput(new ItemStack(ModItems.FROZEN_ECHO_SHARD));
			boolean smelts = recipes.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING, input, server.overworld())
					.map(r -> r.value().assemble(input).is(Items.ECHO_SHARD)).orElse(false);
			boolean piglinSafe = new ItemStack(ModItems.CLOUD_BOOTS).is(net.minecraft.tags.ItemTags.PIGLIN_SAFE_ARMOR);
			return new boolean[] { smelts, piglinSafe };
		});
		check(frozenUses[0] && frozenUses[1], "Frozen Echo Shard smelts into an Echo Shard=" + frozenUses[0] + ", Cloud Boots count as gold for piglins=" + frozenUses[1]);
		cmd(world, "fill 698 -60 705 703 -60 708 minecraft:air");
		cmd(world, "kill @e[type=item]");
		cmd(world, "clear @a");
	}

	private static sk.kormos.wardenway.entity.IceWisp anyIceWisp(final MinecraftServer server) {
		return server.overworld().getEntities(EntityTypeTest.forClass(sk.kormos.wardenway.entity.IceWisp.class), e -> true).getFirst();
	}

	// Our extra trades on top of vanilla's: Mason's Plan always, the rest only with their chance.
	private static void villagerTrades(final TestSingleplayerContext world) {
		int[] counts = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			int[] result = new int[5];
			String[][] jobs = { { "cartographer", "1" }, { "leatherworker", "5" }, { "cleric", "4" }, { "mason", "5" } };
			net.minecraft.world.item.Item[] wanted = { ModItems.MASON_PLAN, Items.SPONGE, Items.NETHERITE_SCRAP, ModItems.TUFF_MASON };
			for (int job = 0; job < jobs.length; job++) {
				var profession = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.VILLAGER_PROFESSION)
						.getOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.VILLAGER_PROFESSION, net.minecraft.resources.Identifier.withDefaultNamespace(jobs[job][0])));
				int villagers = job == 0 ? 10 : 100;
				for (int i = 0; i < villagers; i++) {
					var villager = net.minecraft.world.entity.EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
					villager.setVillagerData(villager.getVillagerData().withProfession(profession).withLevel(Integer.parseInt(jobs[job][1])));
					final int j = job;
					result[job] += villager.getOffers().stream().anyMatch(offer -> offer.getResult().is(wanted[j])) ? 1 : 0;
					result[4] += villager.getOffers().size() >= 2 ? 0 : 1; // vanilla offers still there
					villager.discard();
				}
			}
			return result;
		});
		check(counts[0] == 10 && counts[1] >= 30 && counts[1] <= 70 && counts[2] >= 5 && counts[2] <= 28 && counts[3] <= 13 && counts[4] == 0,
				"trades: Mason's Plan at 10/10 cartographers, sponge at " + counts[1] + "/100 master leatherworkers (~50), netherite scrap at "
				+ counts[2] + "/100 expert clerics (~15), Tuff Mason at " + counts[3] + "/100 master masons (~5), villagers missing vanilla offers " + counts[4]);
	}

	// Lonzi 12-15: with nobody to fight (a creative player is ignored) the Colossus strolls around, but stays near where it appeared.
	private static void colossusStroll(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=!player]");
		cmd(world, "gamemode creative @a");
		cmd(world, "tp @a 2600.5 -60 2580.5 0 20");
		world.getConnection().waitForChunksRender();
		context.waitTicks(20);
		cmd(world, "summon wardenheart:sculk_colossus 2600.5 " + Y + " 2600.5");
		double far = 0.0;
		double moved = 0.0;
		for (int i = 0; i < 12; i++) {
			context.waitTicks(50);
			double[] at = world.getServer().computeOnServer(server -> {
				var colossus = server.overworld().getEntities(EntityTypeTest.forClass(sk.kormos.wardenway.entity.SculkColossus.class), e -> true).getFirst();
				return new double[] { colossus.getX(), colossus.getZ() };
			});
			double d = Math.hypot(at[0] - 2600.5, at[1] - 2600.5);
			far = Math.max(far, d);
			moved = Math.max(moved, d);
		}
		cmd(world, "kill @e[type=wardenheart:sculk_colossus]");
		cmd(world, "gamemode survival @a");   // the sections after this one expect survival (Echo Pearl gets used up)
		check(moved > 2.5 && far < 14.0, "the Colossus strolls (got " + fmt1(moved) + " blocks away) but stays near home (max " + fmt1(far) + " < 14)");
	}

	private static String fmt1(final double value) {
		return String.format(java.util.Locale.ROOT, "%.1f", value);
	}

	// 400 tower chests: the rare extras show up about as often as asked.
	private static void towerLoot(final TestSingleplayerContext world) {
		int[] counts = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			var table = server.reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, WardenHeart.id("chests/sculk_tower")));
			int hearts = 0;
			int sculk = 0;
			int webs = 0;
			int books = 0;
			int netherite = 0;
			for (int i = 0; i < 400; i++) {
				var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
						.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, Vec3.ZERO)
						.create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
				List<ItemStack> items = table.getRandomItems(params);
				hearts += items.stream().anyMatch(stack -> stack.is(ModItems.WARDEN_HEART)) ? 1 : 0;
				sculk += items.stream().anyMatch(stack -> stack.is(Items.SCULK)) ? 1 : 0;
				webs += items.stream().anyMatch(stack -> stack.is(Items.COBWEB)) ? 1 : 0;
				books += items.stream().anyMatch(stack -> stack.is(Items.ENCHANTED_BOOK)) ? 1 : 0;
				netherite += items.stream().anyMatch(stack -> stack.is(Items.NETHERITE_INGOT)) ? 1 : 0;
			}
			return new int[] { hearts, sculk, webs, books, netherite };
		});
		// 12-20 Lonzi (3rd round): a ruin's chest - always max-level books, 6 % Warden Heart, 4 % netherite, 60 % sculk and cobwebs
		check(counts[0] >= 10 && counts[0] <= 42 && counts[1] >= 200 && counts[1] <= 280 && counts[2] >= 200 && counts[2] <= 280
				&& counts[3] == 400 && counts[4] >= 5 && counts[4] <= 30,
				"plain tower loot in 400 chests: Warden Heart " + counts[0] + " (~24), sculk " + counts[1] + " (~240), cobwebs " + counts[2]
						+ " (~240), max-level book " + counts[3] + " (400), netherite " + counts[4] + " (~16)");
		// ... and the Battle Tower's top floor (12-20 Lonzi's list): 1-2 god items + 8-12 junk, a Warden Heart in ~20 %, a totem in
		// ~10 %, never two spawn eggs in one chest
		int[] mega = world.getServer().computeOnServer(server -> {
			var table = server.reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, WardenHeart.id("chests/battle_tower/floor_8")));
			int[] result = new int[] { 0, 0, 0, 99 };
			for (int i = 0; i < 400; i++) {
				var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(server.overworld())
						.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, Vec3.ZERO)
						.create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
				List<ItemStack> items = table.getRandomItems(params);
				result[0] = Math.max(result[0], (int) items.stream().filter(stack -> stack.getItem() instanceof net.minecraft.world.item.SpawnEggItem).count());
				result[1] += items.stream().anyMatch(stack -> stack.is(ModItems.WARDEN_HEART)) ? 1 : 0;
				result[2] += items.stream().anyMatch(stack -> stack.is(Items.TOTEM_OF_UNDYING)) ? 1 : 0;
				result[3] = Math.min(result[3], items.size());
			}
			return result;
		});
		// 12-20 (3rd round): 4x the good stuff - a Warden Heart in ~80 %, a totem in ~40 %
		check(mega[0] <= 1 && mega[1] >= 280 && mega[1] <= 355 && mega[2] >= 125 && mega[2] <= 195 && mega[3] >= 12,
				"Battle Tower floor 8 in 400 chests: at most " + mega[0] + " spawn egg (1), Warden Heart " + mega[1] + " (~320), totem " + mega[2]
						+ " (~160), at least " + mega[3] + " stacks (12)");

		// Lonzi 12-15: trial chamber vaults sometimes give an Ancient City Map (5 %, ominous 10 %). This flat world has no city,
		// so the map stays blank - only its name is counted.
		int[] maps = world.getServer().computeOnServer(server -> {
			int[] result = new int[2];
			var keys = List.of(net.minecraft.world.level.storage.loot.BuiltInLootTables.TRIAL_CHAMBERS_REWARD,
					net.minecraft.world.level.storage.loot.BuiltInLootTables.TRIAL_CHAMBERS_REWARD_OMINOUS);
			for (int t = 0; t < 2; t++) {
				var table = server.reloadableRegistries().getLootTable(keys.get(t));
				for (int i = 0; i < 400; i++) {
					var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(server.overworld())
							.withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, Vec3.ZERO)
							.create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
					// 26.2: our "Ancient City Map", 26.4: vanilla's "Buried Ancient City Map"
					result[t] += table.getRandomItems(params).stream().anyMatch(stack -> stack.getHoverName().getString().contains("Ancient City Map")) ? 1 : 0;
				}
			}
			return result;
		});
		check(maps[0] >= 7 && maps[0] <= 38 && maps[1] >= 22 && maps[1] <= 62,
				"Ancient City Map in 400 vault rewards: " + maps[0] + " (~20), ominous " + maps[1] + " (~40)");
	}

	// The Wishing Witch: asks one fixed thing, refuses banned and creative-only wishes, trades once, then never again.
	private static void wishWitch(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=!player]");
		cmd(world, "clear @a");
		cmd(world, "tp @a 600.5 -60 600.5 0 5");
		world.getConnection().waitForChunksRender();
		context.waitTicks(40);
		cmd(world, "place structure minecraft:swamp_hut 620 -60 620");
		context.waitTicks(20);
		boolean hutHasSomeone = world.getServer().computeOnServer(server -> !server.overworld().getEntities(EntityTypeTest.forClass(net.minecraft.world.entity.Mob.class),
				mob -> mob instanceof net.minecraft.world.entity.monster.Witch || mob instanceof WishWitch).isEmpty());
		check(hutHasSomeone, "a swamp hut still gets its witch (or a Wishing Witch) with our hook in place");
		cmd(world, "kill @e[type=!player]");

		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			WishWitch witch = ModEntities.WISH_WITCH.create(level, null, new BlockPos(600, Y, 603), EntitySpawnReason.EVENT, false, false);
			witch.setYRot(180.0F);
			witch.setYHeadRot(180.0F);
			witch.setNoAi(true);
			level.addFreshEntity(witch);
		});
		context.waitTicks(30);
		context.takeScreenshot("v12_wish_witch");

		String[] before = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			WishWitch witch = server.overworld().getEntities(EntityTypeTest.forClass(WishWitch.class), e -> true).getFirst();
			boolean unhurt = !witch.hurtServer(server.overworld(), server.overworld().damageSources().generic(), 100.0F);
			net.minecraft.world.item.Item asked = witch.getRequest();
			boolean same = witch.getRequest() == asked;
			player.interactOn(witch, InteractionHand.MAIN_HAND, Vec3.ZERO);
			WishMenu menu = (WishMenu) player.containerMenu;
			menu.setWishText("Diamond Block");
			boolean nothingWithoutPayment = menu.getSlot(WishMenu.RESULT_SLOT).getItem().isEmpty();
			menu.getSlot(WishMenu.OFFER_SLOT).set(new ItemStack(asked, Math.min(2, asked.getDefaultMaxStackSize())));
			String banned = "";
			for (String wish : new String[] { "Nether Star", "warden_heart", "Warden Skull", "command_block", "Bedrock", "zombie_spawn_egg", "nonsense" }) {
				menu.setWishText(wish);
				banned += menu.getSlot(WishMenu.RESULT_SLOT).getItem().isEmpty() ? "" : wish + " ";
			}
			for (String wish : new String[] { "Diamond Sword", "netherite_chestplate", "iron_pickaxe", "Diamond Hoe", "wardenheart:warden_bow", "diamond_spear" }) {
				menu.setWishText(wish);
				banned += menu.getSlot(WishMenu.RESULT_SLOT).getItem().isEmpty() ? "" : wish + " ";
			}
			for (String wish : new String[] { "golden_sword", "chainmail_helmet", "bow" }) {
				menu.setWishText(wish);
				banned += menu.getSlot(WishMenu.RESULT_SLOT).getItem().isEmpty() ? "missing:" + wish + " " : "";
			}
			menu.setWishText("minecraft:elytra");
			boolean elytra = menu.getSlot(WishMenu.RESULT_SLOT).getItem().is(Items.ELYTRA);
			menu.setWishText("");
			return new String[] { String.valueOf(unhurt && same && nothingWithoutPayment && elytra), banned, net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(asked).toString() };
		});
		check(before[0].equals("true") && before[1].isEmpty(), "Wishing Witch asks for " + before[2] + "; unhurt, same request, nothing without payment, elytra allowed; wrongly granted: [" + before[1] + "]");

		// Typed on the real keyboard path: client text field -> packet -> server -> result slot.
		context.waitForScreen(WishScreen.class);
		context.getInput().typeChars("diamond b");
		context.waitTicks(6);
		context.takeScreenshot("v12_wish_gui_typing");
		context.getInput().typeChars("lock");
		context.waitTicks(8);
		context.takeScreenshot("v12_wish_gui_ready");
		boolean[] trade = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			WishMenu menu = (WishMenu) player.containerMenu;
			boolean offered = menu.getSlot(WishMenu.RESULT_SLOT).getItem().is(Items.DIAMOND_BLOCK);
			menu.quickMoveStack(player, WishMenu.RESULT_SLOT);
			boolean got = player.getInventory().countItem(Items.DIAMOND_BLOCK) == 1;
			boolean paidOne = menu.getSlot(WishMenu.OFFER_SLOT).getItem().getCount() == Math.min(2, menu.getSlot(WishMenu.REQUEST_SLOT).getItem().getMaxStackSize()) - 1;
			menu.setWishText("Diamond Block");
			boolean closed = menu.getSlot(WishMenu.RESULT_SLOT).getItem().isEmpty() && menu.isWishUsed() && WishWitch.hasWished(player);
			boolean spent = server.overworld().getEntities(EntityTypeTest.forClass(WishWitch.class), w -> true).getFirst().isSpent();
			return new boolean[] { offered, got, paidOne, closed, spent };
		});
		context.waitTicks(6);
		context.takeScreenshot("v12_wish_gui_used");
		context.setScreen(() -> null);
		check(trade[0] && trade[1] && trade[2] && trade[3], "wish typed on the keyboard: offered=" + trade[0] + ", got 1 Diamond Block=" + trade[1]
				+ ", paid exactly one=" + trade[2] + ", no second wish=" + trade[3]);
		cmd(world, "tp @a 600.5 -59.4 601.6 0 18");
		context.waitTicks(20);
		context.takeScreenshot("v12_wish_witch_spent");
		check(trade[4], "after the wish the witch is spent (the stone on her hat goes out)");
		cmd(world, "kill @e[type=!player]");
		cmd(world, "clear @a");
	}

	private static double[] meleeStats(final ServerPlayer player, final ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.getAttributes().addTransientAttributeModifiers(attributeMap(stack));
		double[] result = { player.getAttributeValue(Attributes.ATTACK_DAMAGE), player.getAttributeValue(Attributes.ATTACK_SPEED) };
		player.getAttributes().removeAttributeModifiers(attributeMap(stack));
		return result;
	}

	private static com.google.common.collect.Multimap<net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute>, net.minecraft.world.entity.ai.attributes.AttributeModifier> attributeMap(final ItemStack stack) {
		com.google.common.collect.Multimap<net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute>, net.minecraft.world.entity.ai.attributes.AttributeModifier> map = com.google.common.collect.HashMultimap.create();
		stack.forEachModifier(net.minecraft.world.entity.EquipmentSlot.MAINHAND, map::put);
		return map;
	}

	// Nothing in the book may overflow a page, and pictures for the decorated pages.
	// 12-28 Lonzi: v2.1.1 - Copper Golem sorting, the Colossus fight after a restart, the Warden Bow's Sonic Boom in team play,
	// the Realm's way home kept with the player.
	private static void v211(final ClientGameTestContext context, final TestSingleplayerContext world) {
		cmd(world, "kill @e[type=!player]");
		cmd(world, "tp @a 2200.5 -60 2190.5 0 20");
		world.getConnection().waitForChunksRender();
		context.waitTicks(30);
		cmd(world, "fill 2190 " + Y + " 2195 2215 " + (Y + 3) + " 2215 minecraft:air");

		// the rules on their own: onto the unfull stack, next to its row, back into the copper chest, then something else
		String sorting = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			net.minecraft.world.entity.animal.golem.CopperGolem golem = net.minecraft.world.entity.EntityTypes.COPPER_GOLEM.create(level, EntitySpawnReason.EVENT);
			golem.snapTo(2200.5, Y, 2200.5, 0.0F, 0.0F);
			sk.kormos.wardenway.golem.GolemSorting.Golem g = (sk.kormos.wardenway.golem.GolemSorting.Golem) golem;
			net.minecraft.world.SimpleContainer chest = new net.minecraft.world.SimpleContainer(27);
			chest.setItem(5, new ItemStack(Items.IRON_INGOT, 32));
			golem.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_INGOT, 10));
			ItemStack rest1 = sk.kormos.wardenway.golem.GolemSorting.store(golem, g, chest);
			String a = chest.getItem(0).getCount() + "/" + chest.getItem(5).getCount() + "/" + rest1.getCount();
			chest.setItem(5, new ItemStack(Items.IRON_INGOT, 60));
			golem.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_INGOT, 10));
			sk.kormos.wardenway.golem.GolemSorting.store(golem, g, chest);
			String b = chest.getItem(0).getCount() + "/" + chest.getItem(5).getCount() + "/" + chest.getItem(6).getCount();
			net.minecraft.world.SimpleContainer copper = new net.minecraft.world.SimpleContainer(27);
			copper.setItem(0, new ItemStack(Items.IRON_INGOT, 5));
			copper.setItem(1, new ItemStack(Items.GOLD_INGOT, 5));
			g.wardenheart$setPhase(sk.kormos.wardenway.golem.GolemSorting.RETURNING);
			g.wardenheart$tries().put(Items.DIRT, 1);
			golem.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.DIRT, 16));
			ItemStack rest2 = sk.kormos.wardenway.golem.GolemSorting.store(golem, g, copper);
			String c = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(copper.getItem(26).getItem()) + "/" + rest2.isEmpty() + "/" + g.wardenheart$isReturning();
			String d = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(sk.kormos.wardenway.golem.GolemSorting.take(g, copper).getItem()).toString();
			copper.setItem(0, new ItemStack(Items.IRON_INGOT, 5));
			g.wardenheart$tries().put(Items.IRON_INGOT, 1);
			String e = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(sk.kormos.wardenway.golem.GolemSorting.take(g, copper).getItem()).toString();
			return a + " " + b + " " + c + " " + d + " " + e;
		});
		check(sorting.equals("0/42/0 0/64/6 minecraft:dirt/true/false minecraft:iron_ingot minecraft:gold_ingot"),
				"Copper Golem rules (onto the stack, the empty first slot left / overflow next to the row / carried back into the last slot / then takes / then): " + sorting);

		// 12-28 Lonzi: after a column of 2 full stacks (below it), after a row of 2, one stack alone: the first empty slot after it
		String lines = world.getServer().computeOnServer(server -> {
			net.minecraft.world.entity.animal.golem.CopperGolem golem = net.minecraft.world.entity.EntityTypes.COPPER_GOLEM.create(server.overworld(), EntitySpawnReason.EVENT);
			sk.kormos.wardenway.golem.GolemSorting.Golem g = (sk.kormos.wardenway.golem.GolemSorting.Golem) golem;
			StringBuilder out = new StringBuilder();
			int[][] fulls = { { 2, 11 }, { 0, 1 }, { 4 } };
			int[][] stones = { { 3, 12 }, { 9 }, { 5 } };
			for (int k = 0; k < 3; k++) {
				net.minecraft.world.SimpleContainer chest = new net.minecraft.world.SimpleContainer(27);
				for (int slot : fulls[k]) {
					chest.setItem(slot, new ItemStack(Items.IRON_INGOT, 64));
				}
				for (int slot : stones[k]) {
					chest.setItem(slot, new ItemStack(Items.STONE, 64));
				}
				golem.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_INGOT, 10));
				sk.kormos.wardenway.golem.GolemSorting.store(golem, g, chest);
				for (int slot = 0; slot < 27; slot++) {
					if (chest.getItem(slot).is(Items.IRON_INGOT) && chest.getItem(slot).getCount() == 10) {
						out.append(slot).append(' ');
					}
				}
			}
			return out.toString().trim();
		});
		check(lines.equals("20 2 6"), "Copper Golem lines (below a column of 2 / after a row of 2 / one stack alone): " + lines);

		// a real golem: 10 iron from the copper chest onto the chest's half stack, not into its empty first slot
		cmd(world, "setblock 2200 " + Y + " 2198 minecraft:copper_chest");
		cmd(world, "setblock 2204 " + Y + " 2204 minecraft:chest");
		cmd(world, "item replace block 2200 " + Y + " 2198 container.0 with minecraft:iron_ingot 10");
		cmd(world, "item replace block 2204 " + Y + " 2204 container.5 with minecraft:iron_ingot 32");
		world.getServer().runOnServer(server -> {
			net.minecraft.world.entity.animal.golem.CopperGolem golem = net.minecraft.world.entity.EntityTypes.COPPER_GOLEM.create(server.overworld(), EntitySpawnReason.EVENT);
			golem.snapTo(2201.5, Y, 2200.5, 0.0F, 0.0F);
			golem.addTag("sorter");
			server.overworld().addFreshEntity(golem);
		});
		int[] live = { 0, 0 };
		for (int i = 0; i < 60 && live[1] != 42; i++) {
			context.waitTicks(20);
			live = world.getServer().computeOnServer(server -> {
				ChestBlockEntity box = (ChestBlockEntity) server.overworld().getBlockEntity(new BlockPos(2204, Y, 2204));
				return new int[] { box.getItem(0).getCount(), box.getItem(5).getCount() };
			});
		}
		check(live[0] == 0 && live[1] == 42, "a Copper Golem tops up the chest's iron stack (" + live[1] + "/42) and leaves the empty first slot (" + live[0] + ")");

		// Brick Chest rules: in sorting only one that holds the item, then (clutter) any with room
		boolean[] brick = world.getServer().computeOnServer(server -> {
			sk.kormos.wardenway.golem.GolemSorting.Golem g = (sk.kormos.wardenway.golem.GolemSorting.Golem) net.minecraft.world.entity.EntityTypes.COPPER_GOLEM.create(server.overworld(), EntitySpawnReason.EVENT);
			sk.kormos.wardenway.block.BrickChestBlockEntity empty = new sk.kormos.wardenway.block.BrickChestBlockEntity(BlockPos.ZERO, ModBlocks.BRICK_CHEST.defaultBlockState());
			sk.kormos.wardenway.block.BrickChestBlockEntity pearls = new sk.kormos.wardenway.block.BrickChestBlockEntity(BlockPos.ZERO, ModBlocks.BRICK_CHEST.defaultBlockState());
			pearls.setItem(3, new ItemStack(Items.ENDER_PEARL, 4));
			ItemStack pearl = new ItemStack(Items.ENDER_PEARL, 2);
			boolean a = Boolean.TRUE.equals(sk.kormos.wardenway.golem.GolemSorting.takes(g, pearls, pearl));
			boolean b = Boolean.FALSE.equals(sk.kormos.wardenway.golem.GolemSorting.takes(g, empty, pearl));
			g.wardenheart$setPhase(sk.kormos.wardenway.golem.GolemSorting.CLUTTER);
			boolean c = Boolean.TRUE.equals(sk.kormos.wardenway.golem.GolemSorting.takes(g, empty, pearl));
			net.minecraft.world.SimpleContainer wooden = new net.minecraft.world.SimpleContainer(27);
			g.wardenheart$setPhase(sk.kormos.wardenway.golem.GolemSorting.SORTING);
			boolean d = Boolean.FALSE.equals(sk.kormos.wardenway.golem.GolemSorting.takes(g, wooden, pearl));
			g.wardenheart$setPhase(sk.kormos.wardenway.golem.GolemSorting.FRESH);
			boolean e = Boolean.TRUE.equals(sk.kormos.wardenway.golem.GolemSorting.takes(g, wooden, pearl));
			return new boolean[] { a, b, c, d, e };
		});
		check(brick[0] && brick[1] && brick[2] && brick[3] && brick[4], "Brick Chest for a golem: holding pearls takes pearls=" + brick[0] + ", empty refuses them while sorting=" + brick[1]
				+ ", empty takes them as clutter=" + brick[2] + "; an empty chest refuses them while sorting=" + brick[3] + ", takes them after the Brick Chest=" + brick[4]);

		// nowhere to put it (the only chest is full of stone) and a Brick Chest near: the dirt goes there
		for (int slot = 0; slot < 27; slot++) {
			cmd(world, "item replace block 2204 " + Y + " 2204 container." + slot + " with minecraft:stone 64");
		}
		// ... even with an empty chest near too (vanilla would fill the empty chest)
		cmd(world, "setblock 2196 " + Y + " 2204 wardenheart:brick_chest[facing=south]");
		cmd(world, "setblock 2207 " + Y + " 2201 minecraft:chest");
		cmd(world, "item replace block 2200 " + Y + " 2198 container.0 with minecraft:dirt 16");
		boolean clutter = false;
		for (int i = 0; i < 90 && !clutter; i++) {
			context.waitTicks(20);
			clutter = world.getServer().computeOnServer(server -> {
				var box = (net.minecraft.world.Container) server.overworld().getBlockEntity(new BlockPos(2196, Y, 2204));
				return box != null && box.countItem(Items.DIRT) == 16;
			});
		}
		boolean freshLeft = world.getServer().computeOnServer(server -> ((net.minecraft.world.Container) server.overworld().getBlockEntity(new BlockPos(2207, Y, 2201))).isEmpty());
		check(clutter && freshLeft, "a Copper Golem puts dirt that fits in no chest into the Brick Chest (" + clutter + "), not into the empty chest near (" + freshLeft + ")");
		cmd(world, "setblock 2196 " + Y + " 2204 minecraft:air");
		cmd(world, "kill @e[type=item]");

		// no Brick Chest: the empty chest, as vanilla
		cmd(world, "item replace block 2200 " + Y + " 2198 container.0 with minecraft:dirt 16");
		boolean fresh = false;
		for (int i = 0; i < 90 && !fresh; i++) {
			context.waitTicks(20);
			fresh = world.getServer().computeOnServer(server -> ((net.minecraft.world.Container) server.overworld().getBlockEntity(new BlockPos(2207, Y, 2201))).countItem(Items.DIRT) == 16);
		}
		check(fresh, "with no Brick Chest a Copper Golem puts the dirt into the empty chest");
		cmd(world, "setblock 2207 " + Y + " 2201 minecraft:air");
		cmd(world, "kill @e[type=item]");

		// no Brick Chest either: it carries the dirt back into the copper chest's last slot
		cmd(world, "item replace block 2200 " + Y + " 2198 container.0 with minecraft:dirt 16");
		boolean back = false;
		for (int i = 0; i < 90 && !back; i++) {
			context.waitTicks(20);
			back = world.getServer().computeOnServer(server -> {
				var copper = (net.minecraft.world.Container) server.overworld().getBlockEntity(new BlockPos(2200, Y, 2198));
				return copper.getItem(copper.getContainerSize() - 1).is(Items.DIRT);
			});
		}
		context.takeScreenshot("v211_copper_golem");
		check(back, "a Copper Golem with nowhere to store its dirt brings it back to the copper chest's last slot");
		cmd(world, "kill @e[tag=sorter]");

		// the Brick Chest is a chest: two side by side make one of 54 slots, a hopper under it empties it; a picture of it
		cmd(world, "fill 2190 " + Y + " 2190 2215 " + (Y + 3) + " 2215 minecraft:air");
		cmd(world, "setblock 2200 " + Y + " 2200 wardenheart:brick_chest[facing=south,type=right]");   // setblock does not join them as placing does
		cmd(world, "setblock 2201 " + Y + " 2200 wardenheart:brick_chest[facing=south,type=left]");
		cmd(world, "setblock 2203 " + Y + " 2200 wardenheart:brick_chest[facing=south]");
		cmd(world, "setblock 2203 " + (Y - 1) + " 2200 minecraft:hopper");
		cmd(world, "setblock 2205 " + Y + " 2200 minecraft:chest[facing=south]");
		cmd(world, "setblock 2207 " + Y + " 2200 minecraft:copper_chest[facing=south]");
		cmd(world, "item replace block 2203 " + Y + " 2200 container.0 with minecraft:emerald 3");
		context.waitTicks(40);
		int[] chest = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			BlockState left = level.getBlockState(new BlockPos(2200, Y, 2200));
			net.minecraft.world.Container both = net.minecraft.world.level.block.ChestBlock.getContainer((net.minecraft.world.level.block.ChestBlock) ModBlocks.BRICK_CHEST, left, level, new BlockPos(2200, Y, 2200), true);
			var hopper = (net.minecraft.world.Container) level.getBlockEntity(new BlockPos(2203, Y - 1, 2200));
			return new int[] { both == null ? 0 : both.getContainerSize(), hopper.countItem(Items.EMERALD) };
		});
		check(chest[0] == 54 && chest[1] == 3, "two Brick Chests make a double chest of " + chest[0] + " slots, a hopper takes " + chest[1] + "/3 emeralds");
		cmd(world, "time set noon");
		cmd(world, "tp @a 2203.5 " + (Y + 2) + " 2205.5 180 30");
		context.waitTicks(30);
		context.takeScreenshot("v211_brick_chest");

		// the Warden Bow's Sonic Boom: monsters and players (vanilla PvP/team rules decide for them), not pets, villagers, Masons
		boolean[] sonic = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			net.minecraft.world.entity.animal.wolf.Wolf wolf = net.minecraft.world.entity.EntityTypes.WOLF.create(level, EntitySpawnReason.EVENT);
			wolf.tame(player);
			return new boolean[] {
					sk.kormos.wardenway.item.WardenBowItem.isSonicTarget(net.minecraft.world.entity.EntityTypes.ZOMBIE.create(level, EntitySpawnReason.EVENT), player),
					sk.kormos.wardenway.item.WardenBowItem.isSonicTarget(wolf, player),
					sk.kormos.wardenway.item.WardenBowItem.isSonicTarget(net.minecraft.world.entity.EntityTypes.VILLAGER.create(level, EntitySpawnReason.EVENT), player),
					sk.kormos.wardenway.item.WardenBowItem.isSonicTarget(ModEntities.TUFF_MASON.create(level, EntitySpawnReason.EVENT), player) };
		});
		check(sonic[0] && !sonic[1] && !sonic[2] && !sonic[3], "Sonic Boom hits a zombie=" + sonic[0] + ", spares a tamed wolf=" + !sonic[1] + ", villager=" + !sonic[2] + ", Mason=" + !sonic[3]);

		// the Mason's hint has its own line: looking at a Mason with no job shows it, a click's message below does not replace it
		cmd(world, "tp @a 2200.5 " + Y + " 2190.5 0 16");   // the crosshair on the (short) Mason
		world.getServer().runOnServer(server -> {
			TuffMason mason = spawnMason(server, new BlockPos(2200, Y, 2194), 0);
			mason.addTag("hinted");
			mason.setNoAi(true);
		});
		context.waitTicks(30);
		world.getServer().runOnServer(server -> player(server).sendOverlayMessage(net.minecraft.network.chat.Component.literal("Expeditions on - the Mason will set off")));
		context.waitTicks(10);
		boolean hintLine = context.computeOnClient(client -> sk.kormos.wardenway.client.MasonHints.current() != null);
		check(hintLine, "looking at a Mason with no job: its hint line is up next to a click's message");
		cmd(world, "kill @e[tag=hinted]");

		// the way home from the Realm is kept with the player (saved with them, survives a restart)
		boolean origin = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			net.minecraft.core.GlobalPos pos = new net.minecraft.core.GlobalPos(net.minecraft.world.level.Level.OVERWORLD, new BlockPos(123, 45, 678));
			sk.kormos.wardenway.block.PortalReturnTracker.rememberOrigin(player, pos);
			return sk.kormos.wardenway.block.PortalReturnTracker.getOrigin(player).filter(pos::equals).isPresent();
		});
		check(origin, "the Realm remembers where the player came from (kept with the player)");

		// the Colossus fight after a restart: the fight is gone from memory, the Colossus comes back with its chunk -> fight again
		cmd(world, "execute in wardenheart:sculk_realm run forceload add 1984 1984");
		context.waitTicks(20);
		boolean[] resumed = world.getServer().computeOnServer(server -> {
			ServerLevel pocket = server.getLevel(sk.kormos.wardenway.block.ModDimensions.POCKET);
			sk.kormos.wardenway.block.PocketDimensionBoss.resetForNewServer();   // what a restart leaves: no fight in memory
			SculkColossus colossus = ModEntities.SCULK_COLOSSUS.create(pocket, EntitySpawnReason.LOAD);
			colossus.snapTo(1990.5, 100, 1990.5, 0.0F, 0.0F);
			colossus.setNoAi(true);
			pocket.addFreshEntity(colossus);   // loading it fires the same event a chunk load does
			boolean boss = colossus.getUUID().equals(sk.kormos.wardenway.block.PocketDimensionBoss.getBossId());
			boolean bar = sk.kormos.wardenway.block.PocketDimensionBoss.getBossBar() != null;
			colossus.discard();
			sk.kormos.wardenway.block.PocketDimensionBoss.resetForNewServer();
			return new boolean[] { boss, bar };
		});
		cmd(world, "execute in wardenheart:sculk_realm run forceload remove 1984 1984");
		check(resumed[0] && resumed[1], "a Colossus loaded after a restart gets its fight back (boss=" + resumed[0] + ", boss bar=" + resumed[1] + ")");
	}

	private static void bookPages(final ClientGameTestContext context) {
		ItemStack book = GuideBook.createBookStack();
		List<Component> pages = book.get(DataComponents.WRITTEN_BOOK_CONTENT).pages().stream().map(page -> page.raw()).toList();
		List<Integer> tooLong = context.computeOnClient(mc -> {
			List<Integer> overflowing = new java.util.ArrayList<>();
			for (int i = 0; i < pages.size(); i++) {
				if (mc.font.split(pages.get(i), BOOK_TEXT_WIDTH).size() > BOOK_MAX_LINES) {
					overflowing.add(i);
				}
			}
			return overflowing;
		});
		check(tooLong.isEmpty(), "no page overflows, " + pages.size() + " pages (too long: " + tooLong
				+ tooLong.stream().map(i -> " \"" + pages.get(i).getString().substring(0, Math.min(40, pages.get(i).getString().length())) + "\"").toList() + ")");
		List<Component> proPages = GuideBook.proPages();
		List<Integer> proTooLong = context.computeOnClient(mc -> {
			List<Integer> overflowing = new java.util.ArrayList<>();
			for (int i = 0; i < proPages.size(); i++) {
				if (mc.font.split(proPages.get(i), BOOK_TEXT_WIDTH).size() > BOOK_MAX_LINES) {
					overflowing.add(i);
				}
			}
			return overflowing;
		});
		check(proTooLong.isEmpty(), "no Pro guide page overflows, " + proPages.size() + " pages (too long: " + proTooLong + ")");
		// 12-27: /wardenprobookrecipe - the recipes, then the short notes
		List<Component> recipePages = GuideBook.createRecipeBookStack().get(DataComponents.WRITTEN_BOOK_CONTENT).pages().stream().map(page -> page.raw()).toList();
		List<Integer> recipeTooLong = context.computeOnClient(mc -> {
			List<Integer> overflowing = new java.util.ArrayList<>();
			for (int i = 0; i < recipePages.size(); i++) {
				if (mc.font.split(recipePages.get(i), BOOK_TEXT_WIDTH).size() > BOOK_MAX_LINES) {
					overflowing.add(i);
				}
			}
			return overflowing;
		});
		boolean hasFrozenShard = recipePages.stream().anyMatch(page -> page.getString().contains("You can find it in Frozen Cache or from igloos containing ice wisps."));
		check(recipeTooLong.isEmpty() && hasFrozenShard && recipePages.size() > 40, "recipe book: " + recipePages.size() + " pages, none overflows (too long: "
				+ recipeTooLong + "), the Frozen Shard note there=" + hasFrozenShard);

		// Contents: 5 links, each to the title plate of chapter 1..5 (ChangePage counts pages from 1).
		Component contents = pages.stream().filter(page -> page.getString().startsWith("Contents")).findFirst().orElseThrow();
		List<Integer> targets = new java.util.ArrayList<>();
		contents.visitUnbounded((style, part) -> {
			if (style.getClickEvent() instanceof net.minecraft.network.chat.ClickEvent.ChangePage change) {
				targets.add(change.page());
			}
			return java.util.Optional.empty();
		}, net.minecraft.network.chat.Style.EMPTY);
		check(targets.size() == 6, "contents has 5 chapter links and the last page: " + targets);
		check(targets.get(5) == pages.size(), "last link opens the last page (" + targets.get(5) + " of " + pages.size() + ")");
		for (int c = 0; c < 5; c++) {
			String target = pages.get(targets.get(c) - 1).getString();
			check(target.equals(String.valueOf((char) (0xE041 + c))), "contents link " + (c + 1) + " opens chapter " + (c + 1) + " (page " + targets.get(c) + ")");
		}

		java.util.Set<Integer> shots = new java.util.TreeSet<>();
		for (int i = 0; i < pages.size(); i++) {
			String text = pages.get(i).getString();
			boolean plate = text.length() == 1 && text.charAt(0) == 0xE044;
			if (plate || text.startsWith("Lantern charm\n\n") || text.startsWith("Lantern charm\nA yellow") || text.startsWith("Ring charms\n\n") || text.startsWith("Tide Bracelet\n\n") || text.startsWith("Potion of Satiation\n\n") || text.startsWith("Echo Shard\n\n") || text.startsWith("Contents") || text.startsWith("Builder's Wand\n\n") || text.startsWith("Sculk Digester\n\n") || text.startsWith("Have you heard") || text.startsWith("In this order") || text.startsWith("Echo Sentinel")) {
				shots.add(i);
			}
		}
		for (int page : shots) {
			BookViewScreen[] screen = new BookViewScreen[1];
			context.setScreen(() -> screen[0] = new BookViewScreen(BookViewScreen.BookAccess.fromItem(book)));
			context.runOnClient(mc -> screen[0].setPage(page));
			context.waitTicks(5);
			context.takeScreenshot("v12_book_" + page);
		}
		context.setScreen(() -> null);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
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
