package sk.kormos.wardenway.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.client.renderer.MultiblockChestResources;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.renderer.blockentity.state.ChestRenderState;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.world.level.block.state.properties.ChestType;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.block.ModBlocks;

// 12-28: the Brick Chest is drawn by vanilla's chest renderer; only its texture (single / left / right half) is ours.
@Mixin(ChestRenderer.class)
public abstract class BrickChestRendererMixin {
	@Unique
	private static final MultiblockChestResources<SpriteId> BRICK = new MultiblockChestResources<>(
			WardenHeart.id("brick"), WardenHeart.id("brick_left"), WardenHeart.id("brick_right")).map(Sheets.CHEST_MAPPER::apply);

	@WrapOperation(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/ChestRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Sheets;chooseSprite(Lnet/minecraft/client/renderer/blockentity/state/ChestRenderState$ChestMaterialType;Lnet/minecraft/world/level/block/state/properties/ChestType;)Lnet/minecraft/client/resources/model/sprite/SpriteId;"))
	private SpriteId wardenheart$brick(final ChestRenderState.ChestMaterialType material, final ChestType type, final Operation<SpriteId> original,
			@Local(argsOnly = true) final ChestRenderState state) {
		return state.blockEntityType == ModBlocks.BRICK_CHEST_ENTITY ? BRICK.select(type) : original.call(material, type);
	}
}
