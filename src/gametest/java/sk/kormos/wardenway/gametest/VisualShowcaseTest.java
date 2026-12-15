package sk.kormos.wardenway.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

import sk.kormos.wardenway.client.screen.SiphoningTableScreen;
import sk.kormos.wardenway.item.WardenArmorEffects;

/**
 * Not a pass/fail test - a "photo studio". Builds a scene with the Warden Skull (floor, wall, worn on an
 * armor stand and on the player) and the Siphoning Table, then saves screenshots to
 * build/run/clientGameTest/screenshots so textures/models can be checked without playing.
 *
 * Also asserts a few things (fails the run if wrong): /enchant accepts raised caps, the Warden Skull
 * gives the same armor numbers/effects/full set as the Warden Helmet. Plus Siphoning Table GUI shots.
 *
 * Run: gradlew runClientGameTest   (opens a game window for ~a minute, closes itself)
 *
 * Item frame on a block behind the armor stand shows the "fixed" display transform.
 *
 * Scene sits at x -2..4, z 0..1 on the superflat floor (surface y = -60); camera looks south (+z).
 */
public class VisualShowcaseTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!TestFilter.on("VisualShowcaseTest")) {
			return; // not picked with -Ptests=...
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			buildScene(world);
			setHudHidden(context, true);

			shot(context, world, "1_front", "tp @a 1 -60 -3.2 0 25");
			shot(context, world, "2_left_diagonal", "tp @a -1.6 -60 -2.4 -35 30");
			shot(context, world, "3_right_close", "tp @a 3 -60 -1.8 25 20");

			// worn on the player, seen from the front in third person
			world.getServer().runCommand("item replace entity @a armor.head with wardenheart:warden_skull");
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			shot(context, world, "4_worn_player", "tp @a 1 -60 -6 180 0");
			// 12-15: Cloud Boots worn - blue, gold band, little wings at the heels flapping like the wisp's fins (4 moments)
			world.getServer().runCommand("item replace entity @a armor.head with minecraft:air");
			world.getServer().runCommand("item replace entity @a armor.feet with wardenheart:cloud_boots");
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			for (int i = 0; i < 4; i++) {
				shot(context, world, "4b_cloud_wings_back_" + i, "tp @a 1 -60 -6 30 45");
				context.waitTicks(3);
			}
			// a mannequin (player model) with the boots, seen from its side and from behind in first person
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			world.getServer().runCommand("summon minecraft:mannequin 6.5 -60 -6.5 {Rotation:[90f,0f],equipment:{feet:{id:\"wardenheart:cloud_boots\",count:1}}}");
			for (int i = 0; i < 3; i++) {
				shot(context, world, "4c_cloud_wings_side_" + i, "tp @a 6.5 -60 -8.6 0 30");
				context.waitTicks(3);
			}
			shot(context, world, "4d_cloud_wings_behind", "tp @a 8.6 -60 -6.5 90 30");
			creativeInventory(context);
			world.getServer().runCommand("item replace entity @a armor.feet with minecraft:air");
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));

			// item icons in the hotbar
			world.getServer().runCommand("item replace entity @a hotbar.0 with wardenheart:warden_skull");
			world.getServer().runCommand("item replace entity @a hotbar.1 with wardenheart:siphoning_table");
			world.getServer().runCommand("item replace entity @a hotbar.2 with minecraft:wither_skeleton_skull");
			world.getServer().runCommand("item replace entity @a hotbar.3 with minecraft:smithing_table");
			// textures redrawn 2026-12 (egg in the vanilla 26.4 egg style, blinking bow and template, Double Claw, wisp bucket)
			world.getServer().runCommand("item replace entity @a hotbar.4 with wardenheart:sculk_colossus_spawn_egg");
			world.getServer().runCommand("item replace entity @a hotbar.5 with wardenheart:warden_bow");
			world.getServer().runCommand("item replace entity @a hotbar.6 with wardenheart:warden_upgrade_smithing_template");
			world.getServer().runCommand("item replace entity @a hotbar.7 with wardenheart:double_claw");
			world.getServer().runCommand("item replace entity @a hotbar.8 with wardenheart:sculk_wisp_bucket");
			setHudHidden(context, false);
			shot(context, world, "5_hotbar_items", "tp @a 1 -60 -3.2 0 25");

			// 2026-12-13 textures + the sparkling star of the Builder's Wand in the hand (slot 0 is selected)
			final String[] redrawn = { "builder_wand", "cloud_boots", "warden_horn", "warden_helmet", "warden_chestplate", "warden_leggings",
					"warden_boots", "mason_plan[wardenheart:tool_mode=2]", "mason_plan[wardenheart:tool_mode=3]" };
			for (int i = 0; i < redrawn.length; i++) {
				world.getServer().runCommand("item replace entity @a hotbar." + i + " with wardenheart:" + redrawn[i]);
			}
			shot(context, world, "5b_hotbar_wand_sparkles", "tp @a 1 -60 -3.2 0 25");

			checkEnchantCommandCaps(context, world);
			checkSkullIsHelmetEquivalent(context, world);
			siphoningTableGui(context, world);
		}
	}

	// /enchant must accept the raised caps (EnchantLevelCaps), e.g. Sharpness VIII.
	private static void checkEnchantCommandCaps(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runCommand("clear @a");
		world.getServer().runCommand("item replace entity @a weapon.mainhand with minecraft:diamond_sword");
		world.getServer().runCommand("enchant @a minecraft:sharpness 8");
		context.waitTicks(2);
		int level = world.getServer().computeOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			Holder<Enchantment> sharpness = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
			return EnchantmentHelper.getItemEnchantmentLevel(sharpness, player.getMainHandItem());
		});
		check(level == 8, "/enchant sharpness 8 gave level " + level);
	}

	// Skull on the head + rest of the warden set: full set bonus, helmet effects and the same armor numbers.
	private static void checkSkullIsHelmetEquivalent(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runCommand("clear @a");
		world.getServer().runCommand("item replace entity @a armor.chest with wardenheart:warden_chestplate");
		world.getServer().runCommand("item replace entity @a armor.legs with wardenheart:warden_leggings");
		world.getServer().runCommand("item replace entity @a armor.feet with wardenheart:warden_boots");
		world.getServer().runCommand("item replace entity @a armor.head with wardenheart:warden_helmet");
		context.waitTicks(5);
		double[] helmet = armorStats(world);
		world.getServer().runCommand("effect clear @a");
		world.getServer().runCommand("item replace entity @a armor.head with wardenheart:warden_skull");
		context.waitTicks(5);
		double[] skull = armorStats(world);
		check(java.util.Arrays.equals(helmet, skull), "armor/toughness/knockback/fullset/nightvision helmet="
				+ java.util.Arrays.toString(helmet) + " skull=" + java.util.Arrays.toString(skull));
		check(skull[3] == 1.0 && skull[4] == 1.0, "skull must give the full set + night vision");
	}

	// [armor, toughness, knockback resistance, has full set (1/0), has night vision (1/0)]
	private static double[] armorStats(final TestSingleplayerContext world) {
		return world.getServer().computeOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			return new double[] {
					player.getAttributeValue(Attributes.ARMOR),
					player.getAttributeValue(Attributes.ARMOR_TOUGHNESS),
					player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE),
					WardenArmorEffects.hasFullSet(player) ? 1 : 0,
					player.hasEffect(MobEffects.NIGHT_VISION) ? 1 : 0,
			};
		});
	}

	// Opens the Siphoning Table with a long-named enchant list (Bane of Arthropods scrolls), 2 shots
	// ~1.5 s apart so the scrolling name is visible in different positions.
	private static void siphoningTableGui(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runCommand("clear @a");
		world.getServer().runCommand("give @a minecraft:diamond_sword[enchantments={bane_of_arthropods:5,sharpness:5,unbreaking:3,mending:1,fire_aspect:2,looting:3}]");
		world.getServer().runCommand("give @a minecraft:book 3");
		world.getServer().runCommand("give @a minecraft:sponge 4");
		context.waitTicks(2);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			BlockPos pos = new BlockPos(-2, -60, 0);
			player.openMenu(player.level().getBlockState(pos).getMenuProvider(player.level(), pos));
			AbstractContainerMenu menu = player.containerMenu;
			for (int i = 0; i < 3; i++) {
				menu.getSlot(i).set(player.getInventory().removeItemNoUpdate(i));
			}
			menu.clickMenuButton(player, 1);
			menu.broadcastChanges();
		});
		context.waitForScreen(SiphoningTableScreen.class);
		context.waitTicks(10);
		context.takeScreenshot("warden_6_siphoning_gui_a");
		context.waitTicks(30);
		context.takeScreenshot("warden_7_siphoning_gui_b");
	}

	private static void check(final boolean ok, final String message) {
		if (!ok) {
			throw new AssertionError(message);
		}
		System.out.println("[wardenheart-test] OK: " + message);
	}

	// Places every variant of the new blocks next to a vanilla skull/workstation for scale comparison.
	private static void buildScene(final TestSingleplayerContext world) {
		String[] commands = {
				"time set noon",
				"weather clear",
				"gamemode creative @a",
				"setblock -2 -60 0 wardenheart:siphoning_table",
				"setblock -2 -60 2 minecraft:smithing_table",
				"setblock 0 -60 0 wardenheart:warden_skull[face=floor,facing=north]",
				"setblock 0 -60 2 minecraft:wither_skeleton_skull[rotation=8]",
				"setblock 2 -59 1 minecraft:polished_deepslate",
				"setblock 2 -59 0 wardenheart:warden_skull[face=wall,facing=north]",
				"setblock 4 -59 2 minecraft:polished_deepslate",
				"summon minecraft:item_frame 4 -59 1 {Facing:2,Item:{id:\"wardenheart:warden_skull\",count:1}}",
				"summon minecraft:armor_stand 4 -60 0.5 {Rotation:[180f,0f],equipment:{head:{id:\"wardenheart:warden_skull\",count:1}}}",
		};
		for (String command : commands) {
			world.getServer().runCommand(command);
		}
	}

	// Moves the player (camera) with a tp command, lets chunks/entities settle, saves a screenshot.
	// 12-15 Lonzi's bug: in the creative inventory tab (26.4) the totem/bracelet slots sat over the hotbar. They must be right of the armor.
	private static void creativeInventory(final ClientGameTestContext context) {
		// the screen is kept from the supplier: 26.2 has mc.screen, 26.4 mc.gui.screen() - this works on both branches
		net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen[] screen = { null };
		context.setScreen(() -> screen[0] = new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(
				net.minecraft.client.Minecraft.getInstance().player, net.minecraft.client.Minecraft.getInstance().player.connection.enabledFeatures(), true));
		context.waitTicks(5);
		String where = context.computeOnClient(mc -> {
			try {
				var select = net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.class
						.getDeclaredMethod("selectTab", net.minecraft.world.item.CreativeModeTab.class);
				select.setAccessible(true);
				select.invoke(screen[0], net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB
						.getValueOrThrow(net.minecraft.world.item.CreativeModeTabs.INVENTORY));
			} catch (ReflectiveOperationException e) {
				throw new RuntimeException(e);
			}
			StringBuilder out = new StringBuilder();
			for (var slot : screen[0].getMenu().slots) {
				if (slot.container instanceof sk.kormos.wardenway.accessory.AccessoryContainer) {
					out.append(slot.x).append(',').append(slot.y).append(' ');
				}
			}
			return out.toString().trim();
		});
		context.waitTicks(5);
		context.takeScreenshot("warden_4e_creative_inventory");
		context.setScreen(() -> null);
		System.out.println("[wardenheart-test] creative accessory slots at " + where);
		if (!where.startsWith("142,11 142,29")) {
			throw new AssertionError("creative inventory: accessory slots right of the armor (" + where + ")");
		}
	}

	private static void shot(final ClientGameTestContext context, final TestSingleplayerContext world, final String name, final String tp) {
		world.getServer().runCommand(tp);
		world.getConnection().waitForChunksRender();
		context.waitTicks(20);
		context.takeScreenshot("warden_" + name);
	}

	// Same as pressing F1.
	private static void setHudHidden(final ClientGameTestContext context, final boolean hidden) {
		context.runOnClient(mc -> {
			if (mc.gui.hud.isHidden() != hidden) {
				mc.gui.hud.toggle();
			}
		});
	}
}
