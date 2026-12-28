package sk.kormos.wardenway;

import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import sk.kormos.wardenway.block.BossFightEvents;
import sk.kormos.wardenway.block.DiscFiveSecret;
import sk.kormos.wardenway.block.ModBlocks;
import sk.kormos.wardenway.block.ModMenuTypes;
import sk.kormos.wardenway.block.VictoryFireworks;
import sk.kormos.wardenway.command.BossCommands;
import sk.kormos.wardenway.entity.MasonChestLabel;
import sk.kormos.wardenway.entity.ModEntities;
import sk.kormos.wardenway.entity.WispOreGlow;
import sk.kormos.wardenway.item.ClawReach;
import sk.kormos.wardenway.item.EchoShears;
import sk.kormos.wardenway.item.GuideBook;
import sk.kormos.wardenway.item.HoeHarvest;
import sk.kormos.wardenway.item.ModDataComponents;
import sk.kormos.wardenway.item.ModItems;
import sk.kormos.wardenway.item.ModParticles;
import sk.kormos.wardenway.item.RositeInfusion;
import sk.kormos.wardenway.item.SherdShrines;
import sk.kormos.wardenway.item.ToolModes;
import sk.kormos.wardenway.item.WardenArmorEffects;
import sk.kormos.wardenway.item.WardenStun;
import sk.kormos.wardenway.effect.ModEffects;
import sk.kormos.wardenway.item.CloudJump;

public class WardenHeart implements ModInitializer {
	public static final String MOD_ID = "wardenheart";

	// Anvil tuning (roadmap step 4). Vanilla hard-blocks the result item once the
	// XP cost reaches 40 ("Too Expensive!"); raised here so higher enchant levels
	// (step 3) are actually reachable. Tune this single value to change the cap
	// everywhere (server-side gate in AnvilMenuMixin, client-side label in
	// AnvilScreenMixin).
	public static final int ANVIL_TOO_EXPENSIVE_COST = 150;

	// Vanilla doubles an item's repair-cost penalty on every anvil use
	// (0 -> 1 -> 3 -> 7 -> 15 -> 31 -> 63...), which is what makes repeated
	// anvil work hit "Too Expensive!" so fast. This replaces it with a flat
	// per-use increment instead (0 -> 2 -> 4 -> 6 -> 8...). Tune in
	// AnvilMenuMixin's calculateIncreasedRepairCost injection.
	public static final int ANVIL_REPAIR_COST_INCREMENT = 2;

	// This logger is used to write text to the console and the log file.
	// It is considered best practice to use your mod id as the logger's name.
	// That way, it's clear which mod wrote info, warnings, and errors.
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// This code runs as soon as Minecraft is in a mod-load-ready state.
		// However, some things (like resources) may still be uninitialized.
		// Proceed with mild caution.

		ModSounds.initialize();
		ModDataComponents.initialize();
		ModParticles.initialize();
		ModBlocks.initialize();
		ModEntities.initialize();
		MasonChestLabel.initialize();
		ModMenuTypes.initialize();
		ModItems.initialize();
		WardenArmorEffects.register();
		ToolModes.register();
		EchoShears.register();
		ClawReach.register();
		SherdShrines.register();
		WardenStun.register();
		RositeInfusion.register();
		WispOreGlow.register();
		DiscFiveSecret.register();
		HoeHarvest.register();
		BossFightEvents.register();
		sk.kormos.wardenway.block.PortalReturnTracker.register();
		// 12-28 (Lonzi, server play): fight, fireworks, ore glows, shriek locks and bracelet states are kept in memory - cleared
		// when a server stops, so a singleplayer world opened next (same game, no restart) starts clean
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			sk.kormos.wardenway.block.PocketDimensionBoss.resetForNewServer();
			VictoryFireworks.reset();
			WispOreGlow.reset();
			sk.kormos.wardenway.entity.ColossusShriek.reset();
			sk.kormos.wardenway.accessory.BraceletSync.reset();
		});
		VictoryFireworks.register();
		BossCommands.register();
		GuideBook.register();
		ModEffects.initialize();
		CloudJump.register();
		sk.kormos.wardenway.item.FrostbiteLoot.register();
		sk.kormos.wardenway.item.DecraftingLoot.register();
		sk.kormos.wardenway.item.AmberKeepRecipe.register();
		sk.kormos.wardenway.accessory.Accessories.register();
		sk.kormos.wardenway.accessory.LanternLight.register();
		sk.kormos.wardenway.accessory.BraceletSync.register();
		sk.kormos.wardenway.entity.ColossusShriek.register();
		sk.kormos.wardenway.worldgen.ModWorldgen.initialize();

		LOGGER.info("WardenHeart initialized");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
