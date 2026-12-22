package sk.kormos.wardenway.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;


import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.block.ModMenuTypes;
import sk.kormos.wardenway.client.entity.EchoSentinelModel;
import sk.kormos.wardenway.client.entity.EchoSentinelRenderer;
import sk.kormos.wardenway.client.entity.SculkColossusModel;
import sk.kormos.wardenway.client.entity.SculkTyrantModel;
import sk.kormos.wardenway.client.entity.SculkTyrantRenderer;
import sk.kormos.wardenway.client.entity.FrostHoundRenderer;
import sk.kormos.wardenway.client.entity.SculkHoundRenderer;
import sk.kormos.wardenway.client.entity.SculkColossusRenderer;
import sk.kormos.wardenway.client.entity.SculkWispModel;
import sk.kormos.wardenway.client.entity.SculkWispRenderer;
import sk.kormos.wardenway.client.entity.IceWispRenderer;
import sk.kormos.wardenway.client.entity.TuffMasonModel;
import sk.kormos.wardenway.client.entity.TuffMasonRenderer;
import sk.kormos.wardenway.client.particle.ShrineOrbParticle;
import sk.kormos.wardenway.client.entity.WishWitchRenderer;
import sk.kormos.wardenway.client.screen.SiphoningTableScreen;
import sk.kormos.wardenway.client.screen.WishScreen;
import sk.kormos.wardenway.entity.ModEntities;
import sk.kormos.wardenway.item.ModParticles;
import sk.kormos.wardenway.item.ToggleToolModePayload;

public class WardenHeartClient implements ClientModInitializer {
	// Shared across every mode-switchable warden tool (pickaxe/axe/shovel for now) - the held
	// item decides what its own modes mean, per the roadmap's "one keybind, not one per tool" call.
	private static final KeyMapping TOGGLE_TOOL_MODE = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.wardenheart.toggle_tool_mode", InputConstants.KEY_G, KeyMapping.Category.MISC));
	// 12-21 Lonzi: R flips the Warden Pickaxe's 3x3 upright <-> flat (vanilla has nothing on R)
	private static final KeyMapping TOGGLE_TOOL_PLANE = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.wardenheart.toggle_tool_plane", InputConstants.KEY_R, KeyMapping.Category.MISC));

	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (TOGGLE_TOOL_MODE.consumeClick()) {
				ClientPlayNetworking.send(new ToggleToolModePayload());
			}
			while (TOGGLE_TOOL_PLANE.consumeClick()) {
				ClientPlayNetworking.send(new sk.kormos.wardenway.item.ToggleToolPlanePayload());
			}
		});

		MenuScreens.register((net.minecraft.core.WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN, ModMenuTypes.SIPHONING_TABLE, SiphoningTableScreen::new);
		MenuScreens.register((net.minecraft.core.WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN, ModMenuTypes.DECRAFTING_TABLE, sk.kormos.wardenway.client.screen.DecraftingTableScreen::new);
		MenuScreens.register((net.minecraft.core.WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) net.minecraft.client.core.registries.BuiltInClientRegistries.MENU_SCREEN, ModMenuTypes.WISH, WishScreen::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.WISH_WITCH, WishWitchRenderer::new);

		ParticleProviderRegistry.getInstance().register(ModParticles.SHRINE_ORB, ShrineOrbParticle.Provider::new);
		ModelLayerRegistry.registerModelLayer(TuffMasonModel.LAYER, TuffMasonModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(SculkWispModel.LAYER, SculkWispModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(SculkColossusModel.LAYER, SculkColossusModel::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.SCULK_COLOSSUS, SculkColossusRenderer::new);
		ModelLayerRegistry.registerModelLayer(SculkTyrantModel.LAYER, SculkTyrantModel::createBodyLayer);
		for (SculkTyrantModel.Variant variant : new SculkTyrantModel.Variant[] { SculkTyrantModel.Variant.TWO, SculkTyrantModel.Variant.THREE, SculkTyrantModel.Variant.FOUR, SculkTyrantModel.Variant.FIVE,
				SculkTyrantModel.Variant.EIGHT, SculkTyrantModel.Variant.SIX,
				SculkTyrantModel.Variant.SEVEN, SculkTyrantModel.Variant.TEN, SculkTyrantModel.Variant.NINE }) {
			ModelLayerRegistry.registerModelLayer(variant.layer, () -> SculkTyrantModel.createBodyLayer(variant));
		}
		net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.SCULK_TYRANT_2,
				context -> new SculkTyrantRenderer(context, SculkTyrantModel.Variant.TWO));
		net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.SCULK_TYRANT_3,
				context -> new SculkTyrantRenderer(context, SculkTyrantModel.Variant.THREE));
		net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.SCULK_TYRANT_4,
				context -> new SculkTyrantRenderer(context, SculkTyrantModel.Variant.FOUR));
		net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.SCULK_TYRANT_5,
				context -> new SculkTyrantRenderer(context, SculkTyrantModel.Variant.FIVE));
		net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.SCULK_TYRANT_8,
				context -> new SculkTyrantRenderer(context, SculkTyrantModel.Variant.EIGHT));
		net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.SCULK_TYRANT_6,
				context -> new SculkTyrantRenderer(context, SculkTyrantModel.Variant.SIX));
		net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.SCULK_TYRANT_7,
				context -> new SculkTyrantRenderer(context, SculkTyrantModel.Variant.SEVEN));
		net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.SCULK_TYRANT_10,
				context -> new SculkTyrantRenderer(context, SculkTyrantModel.Variant.TEN));
		net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.SCULK_TYRANT_9,
				context -> new SculkTyrantRenderer(context, SculkTyrantModel.Variant.NINE));
		net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.SCULK_TYRANT, SculkTyrantRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.SOUL_FIREBALL, net.minecraft.client.renderer.entity.NoopRenderer::new); // all particles
		ModelLayerRegistry.registerModelLayer(EchoSentinelModel.LAYER, EchoSentinelModel::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.ECHO_SENTINEL, EchoSentinelRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.SCULK_HOUND, SculkHoundRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.FROST_HOUND, FrostHoundRenderer::new);
		WardenHints.register();
		WandSparkles.register();
		MasonHints.register();
		ModelLayerRegistry.registerModelLayer(sk.kormos.wardenway.client.entity.BraceletLayer.LAYER, sk.kormos.wardenway.client.entity.BraceletLayer::createLayer);
		ModelLayerRegistry.registerModelLayer(sk.kormos.wardenway.client.entity.CloudWingsLayer.LAYER, sk.kormos.wardenway.client.entity.CloudWingsLayer::createLayer);
		sk.kormos.wardenway.client.entity.BraceletLayer.registerClient();
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(sk.kormos.wardenway.entity.ColossusShriek.Payload.TYPE,
				(payload, context) -> sk.kormos.wardenway.entity.ColossusShriek.setClientLocked(payload.locked()));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			sk.kormos.wardenway.client.entity.BraceletLayer.clearClient();
			sk.kormos.wardenway.entity.ColossusShriek.setClientLocked(false);
		});
		net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof net.minecraft.client.renderer.entity.player.AvatarRenderer<?> avatar) {
				helper.register(new sk.kormos.wardenway.client.entity.BraceletLayer(avatar));
				helper.register(new sk.kormos.wardenway.client.entity.CloudWingsLayer(avatar));
			}
		});
		net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register((net.minecraft.core.WritableRegistry<net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<?, ?>>) net.minecraft.client.core.registries.BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, sk.kormos.wardenway.block.ModBlocks.FROZEN_CACHE_ENTITY,
				sk.kormos.wardenway.client.block.FrozenCacheRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.TUFF_MASON, TuffMasonRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.SCULK_WISP, SculkWispRenderer::new);
		ModelLayerRegistry.registerModelLayer(IceWispRenderer.IceShell.LAYER, IceWispRenderer.IceShell::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.ICE_WISP, IceWispRenderer::new);
		CloudJumpClient.register();
	}
}
