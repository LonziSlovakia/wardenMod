package sk.kormos.wardenway.client.mixin;

import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import sk.kormos.wardenway.WardenHeart;

// 12-20 Lonzi: Warden armor on the body blinks like its item icons. Entity textures can't animate, so the worn texture is
// swapped by time for one of 6 frames (tools/texgen/gen_warden_worn_shimmer.py), 2 ticks each like the icons' .mcmeta.
@Mixin(EquipmentLayerRenderer.class)
public abstract class EquipmentShimmerMixin {
	private static final int FRAMES = 6;
	private static final long FRAME_MILLIS = 100; // 2 ticks

	@ModifyArg(method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)I",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCull(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
	private Identifier wardenheart$shimmer(final Identifier texture) {
		return frame(texture);
	}

	@ModifyArg(method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)I",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCullGlint(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
	private Identifier wardenheart$shimmerGlint(final Identifier texture) {
		return frame(texture);
	}

	private static Identifier frame(final Identifier texture) {
		if (!texture.getNamespace().equals(WardenHeart.MOD_ID) || !texture.getPath().endsWith("/warden.png")) {
			return texture;
		}
		int frame = (int) (System.currentTimeMillis() / FRAME_MILLIS % FRAMES);
		return texture.withPath(texture.getPath().replace("/warden.png", "/warden_shimmer_" + frame + ".png"));
	}
}
