package sk.kormos.wardenway.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;

import org.lwjgl.glfw.GLFW;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.block.ModMenuTypes;
import sk.kormos.wardenway.client.screen.SiphoningTableScreen;
import sk.kormos.wardenway.item.ToggleToolModePayload;

public class WardenHeartClient implements ClientModInitializer {
	// Shared across every mode-switchable warden tool (pickaxe/axe/shovel for now) - the held
	// item decides what its own modes mean, per the roadmap's "one keybind, not one per tool" call.
	private static final KeyMapping TOGGLE_TOOL_MODE = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.wardenheart.toggle_tool_mode", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, KeyMapping.Category.MISC));

	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (TOGGLE_TOOL_MODE.consumeClick()) {
				ClientPlayNetworking.send(new ToggleToolModePayload());
			}
		});

		MenuScreens.register(ModMenuTypes.SIPHONING_TABLE, SiphoningTableScreen::new);
	}
}
