package sk.kormos.wardenway.client.entity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.entity.SculkTyrant;

public class SculkTyrantRenderer extends MobRenderer<SculkTyrant, SculkTyrantRenderState, SculkTyrantModel> {
	private static final Identifier TEXTURE = WardenHeart.id("textures/entity/sculk_tyrant.png");
	// eyes, the heart in its chest, the sculk veins and the cracks in the fists - lit only while it is awake
	private static final Identifier GLOW = WardenHeart.id("textures/entity/sculk_tyrant_glow.png");

	public SculkTyrantRenderer(final EntityRendererProvider.Context context) {
		super(context, new SculkTyrantModel(context.bakeLayer(SculkTyrantModel.LAYER)), 1.1F);
		this.addLayer(new GlowLayer<>(this, state -> state.awake ? GLOW : null));
	}

	@Override
	public Identifier getTextureLocation(final SculkTyrantRenderState state) {
		return TEXTURE;
	}

	@Override
	public SculkTyrantRenderState createRenderState() {
		return new SculkTyrantRenderState();
	}

	@Override
	public void extractRenderState(final SculkTyrant entity, final SculkTyrantRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.awake = entity.isAwake();
		state.action = entity.getAction();
		state.actionTime = entity.getActionTime(partialTicks);
		state.punchLeft = entity.isPunchLeft();
	}
}
