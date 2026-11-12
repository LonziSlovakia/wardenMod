package sk.kormos.wardenway.client.entity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.resources.Identifier;

import sk.kormos.wardenway.WardenHeart;

/** v1.5: a wolf in every way (model, armor, collar) with an icy skin and pale eyes that glow in the dark. */
public class FrostHoundRenderer extends WolfRenderer {
	private static final Identifier TEXTURE = WardenHeart.id("textures/entity/frost_hound.png");
	private static final Identifier GLOW = WardenHeart.id("textures/entity/frost_hound_glow.png");

	public FrostHoundRenderer(final EntityRendererProvider.Context context) {
		super(context);
		this.addLayer(new GlowLayer<>(this, state -> GLOW));
	}

	@Override
	public Identifier getTextureLocation(final WolfRenderState state) {
		return TEXTURE;
	}
}
