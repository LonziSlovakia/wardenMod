package sk.kormos.wardenway.client.entity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.resources.Identifier;

import sk.kormos.wardenway.WardenHeart;

/** A wolf in every way (model, armor, collar) with a sculk skin and eyes that glow in the dark. */
public class SculkHoundRenderer extends WolfRenderer {
	private static final Identifier TEXTURE = WardenHeart.id("textures/entity/sculk_hound.png");
	private static final Identifier GLOW = WardenHeart.id("textures/entity/sculk_hound_glow.png");

	public SculkHoundRenderer(final EntityRendererProvider.Context context) {
		super(context);
		this.addLayer(new GlowLayer<>(this, state -> GLOW));
	}

	@Override
	public Identifier getTextureLocation(final WolfRenderState state) {
		return TEXTURE;
	}
}
