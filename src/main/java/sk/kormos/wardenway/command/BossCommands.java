package sk.kormos.wardenway.command;

import net.minecraft.commands.CommandPermissionLevels;
import java.util.UUID;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.AABB;

import sk.kormos.wardenway.block.ModDimensions;
import sk.kormos.wardenway.block.PocketDimensionBoss;

/**
 * /wardenheart killstray - cleanup command for any ordinary Warden loose in the pocket dimension
 * (e.g. one that predates the boss fight replacing the old placeholder single spawn, or wandered
 * in some other way) without touching the boss fight itself. Deliberately scoped to ONLY the
 * pocket dimension, not every Warden in the world - a player could legitimately be fighting one
 * somewhere else (an Ancient City, a shrieker chain elsewhere), and this command has no business
 * touching those.
 */
public class BossCommands {
	// Generous but bounded - the pocket dimension is a small superflat arena near the origin, no
	// legitimate Warden (boss or stray) should ever be further than this from spawn.
	private static final double SCAN_RADIUS = 512.0;

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> registerCommands(dispatcher));
	}

	private static void registerCommands(final CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(
				Commands.literal("wardenheart")
						.then(Commands.literal("killstray")
								.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
								.executes(BossCommands::killStrayWardens)));
	}

	private static int killStrayWardens(final CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		ServerLevel pocket = source.getServer().getLevel(ModDimensions.POCKET);
		if (pocket == null) {
			source.sendFailure(Component.translatable("commands.wardenheart.killstray.no_pocket"));
			return 0;
		}

		UUID bossId = PocketDimensionBoss.getBossId();
		AABB scanArea = new AABB(-SCAN_RADIUS, -SCAN_RADIUS, -SCAN_RADIUS, SCAN_RADIUS, SCAN_RADIUS, SCAN_RADIUS);

		int killed = 0;
		for (Warden warden : pocket.getEntitiesOfClass(Warden.class, scanArea)) {
			if (bossId != null && warden.getUUID().equals(bossId)) {
				continue;
			}
			warden.kill(pocket);
			killed++;
		}

		int finalKilled = killed;
		source.sendSuccess(() -> Component.translatable("commands.wardenheart.killstray.success", finalKilled), true);
		return killed;
	}
}
