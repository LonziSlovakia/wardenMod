package sk.kormos.wardenway.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/**
 * 12-15: the Ancient City Map (wardenheart:items/ancient_city_map, AncientCityMap) in a normal world: it must turn into a filled map
 * with the marker (26.2 ours, 26.4 vanilla's buried_ancient_city_map), and the expert cartographer must sell it. Screenshot of the map in hand: warden_map_ancient_city.
 * Only when asked (a normal world + structure search is slow): gradlew runClientGameTest -Ptests=ancientCityMap
 */
public class AncientCityMapTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!TestFilter.asked("ancientCityMap")) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false)
				.adjustSettings(settings -> settings.setSeed("wardenheart")).create()) {
			world.getConnection().waitForChunksRender();
			cmd(world, "gamemode creative @a");
			cmd(world, "time set noon");
			cmd(world, "clear @a");
			cmd(world, "loot give @a loot wardenheart:items/ancient_city_map");
			context.waitTicks(20);
			String marker = world.getServer().computeOnServer(server -> {
				ServerPlayer player = player(server);
				ItemStack map = player.getInventory().getItem(0);
				if (!map.has(net.minecraft.core.component.DataComponents.MAP_ID)) {   // 26.2 filled_map, 26.4 buried_ancient_city_map
					return "no filled map: " + map;
				}
				MapItemSavedData data = MapItem.getSavedData(map, player.level());
				StringBuilder out = new StringBuilder(map.getHoverName().getString());
				for (var decoration : data.getDecorations()) {
					out.append(" | ").append(decoration.type().unwrapKey().map(key -> key.identifier().toString()).orElse("?"));
				}
				return out.toString();
			});
			System.out.println("[wardenheart-test] ancient city map: " + marker);
			check(marker.contains("Ancient City Map") && marker.contains(":ancient_city"), "the map is filled and marks an Ancient City");
			// HUD stays on: hiding it hides the hand with the map too.
			cmd(world, "tp @a ~ ~ ~ 0 70");
			context.waitTicks(60);
			context.takeScreenshot("warden_map_ancient_city");

			// The expert (level 4) cartographer: our trade comes on top of vanilla's.
			int sellers = world.getServer().computeOnServer(server -> {
				var level = server.overworld();
				var profession = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.VILLAGER_PROFESSION)
						.getOrThrow(net.minecraft.world.entity.npc.villager.VillagerProfession.CARTOGRAPHER);
				int found = 0;
				for (int i = 0; i < 3; i++) {
					var villager = net.minecraft.world.entity.EntityTypes.VILLAGER.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
					villager.setPos(player(server).position());
					villager.setVillagerData(villager.getVillagerData().withProfession(profession).withLevel(4));
					found += villager.getOffers().stream().anyMatch(offer -> offer.getResult().has(net.minecraft.core.component.DataComponents.MAP_ID)
							&& offer.getResult().getHoverName().getString().contains("Ancient City Map")) ? 1 : 0;
					villager.discard();
				}
				return found;
			});
			check(sellers == 3, "expert cartographers sell the Ancient City Map (" + sellers + "/3)");
		}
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
