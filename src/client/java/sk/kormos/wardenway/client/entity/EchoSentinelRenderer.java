package sk.kormos.wardenway.client.entity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.entity.EchoSentinel;

public class EchoSentinelRenderer extends MobRenderer<EchoSentinel, EchoSentinelRenderState, EchoSentinelModel> {
	private static final Identifier TEXTURE = WardenHeart.id("textures/entity/echo_sentinel.png");
	private static final Identifier WATCHING = WardenHeart.id("textures/entity/echo_sentinel_watching.png");
	private static final Identifier STRIKING = WardenHeart.id("textures/entity/echo_sentinel_striking.png");
	// v1.5: tired eyes - shown while it shares the work with other Sentinels close by (weaker, slower strikes)
	private static final Identifier WATCHING_TIRED = WardenHeart.id("textures/entity/echo_sentinel_watching_tired.png");
	private static final Identifier STRIKING_TIRED = WardenHeart.id("textures/entity/echo_sentinel_striking_tired.png");

	public EchoSentinelRenderer(final EntityRendererProvider.Context context) {
		super(context, new EchoSentinelModel(context.bakeLayer(EchoSentinelModel.LAYER)), 0.6F);
		// Eyes: closed while asleep, dark blue while a hostile mob is near, bright cyan for the strike.
		this.addLayer(new GlowLayer<>(this, state -> state.eyes == EchoSentinel.STRIKING ? (state.tired ? STRIKING_TIRED : STRIKING)
				: state.eyes == EchoSentinel.WATCHING ? (state.tired ? WATCHING_TIRED : WATCHING) : null));
	}

	@Override
	public Identifier getTextureLocation(final EchoSentinelRenderState state) {
		return TEXTURE;
	}

	@Override
	public EchoSentinelRenderState createRenderState() {
		return new EchoSentinelRenderState();
	}

	@Override
	public void extractRenderState(final EchoSentinel entity, final EchoSentinelRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.eyes = entity.getState();
		state.tired = entity.getCrowd() > 1;
	}
}
