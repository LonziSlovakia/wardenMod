package sk.kormos.wardenway.client.mixin;

import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.client.resources.palette.PalettedTextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import sk.kormos.wardenway.WardenHeart;

// 12-20 second round: the sculk trim always glows in sculk colours (not the material's, like the mockup Lonzi chose) and beats
// like a heart. So for the wardenheart:sculk pattern the trim texture is not paletted: a handle whose texture changes by time
// to one of FRAMES frames (tools/texgen/gen_sculk_trim.py). The game memoizes one handle per trim key - this one stays valid
// because it asks the clock every time the trim is drawn.
@Mixin(targets = "net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer$TrimTextureKey")
public abstract class SculkTrimMixin {
	private static final Identifier SCULK = WardenHeart.id("sculk");
	private static final int FRAMES = 16;
	private static final long FRAME_MILLIS = 75;

	@Shadow
	public abstract ArmorTrim trim();

	@Shadow
	public abstract EquipmentClientInfo.LayerType layerType();

	@Inject(method = "getOrPrepareTexture", at = @At("HEAD"), cancellable = true)
	private void wardenheart$sculkTrim(final PalettedTextureManager palettedTextures, final CallbackInfoReturnable<PalettedTextureManager.Handle> cir) {
		if (!trim().pattern().value().assetId().equals(SCULK)) {
			return;
		}
		String folder = "textures/" + layerType().trimAssetPrefix() + "/sculk_";
		Identifier[] frames = new Identifier[FRAMES];
		for (int i = 0; i < FRAMES; i++) {
			frames[i] = WardenHeart.id(folder + i + ".png");
		}
		cir.setReturnValue(new PalettedTextureManager.Handle() {
			@Override
			public Identifier textureLocation() {
				return frames[(int) (System.currentTimeMillis() / FRAME_MILLIS % FRAMES)];
			}

			@Override
			public float getU(final float offset) {
				return offset;
			}

			@Override
			public float getV(final float offset) {
				return offset;
			}
		});
	}
}
