package sk.kormos.wardenway.client.entity;

import net.minecraft.client.model.monster.witch.WitchModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.WitchRenderState;
import net.minecraft.resources.Identifier;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.wish.WishWitch;

/**
 * The vanilla witch model in her own colors: dark blue robe and hat, red belt, healthy skin (tools/texgen/gen_v12_art.py).
 * The red stone on her hat glows until she grants a wish, then it's out (very dark red).
 */
public class WishWitchRenderer extends MobRenderer<WishWitch, WishWitchRenderer.State, WitchModel> {
	private static final Identifier TEXTURE = WardenHeart.id("textures/entity/wish_witch.png");
	private static final Identifier SPENT = WardenHeart.id("textures/entity/wish_witch_spent.png");
	private static final Identifier GLOW = WardenHeart.id("textures/entity/wish_witch_glow.png");

	public static class State extends WitchRenderState {
		public boolean spent;
	}

	public WishWitchRenderer(final EntityRendererProvider.Context context) {
		super(context, new WitchModel(context.bakeLayer(ModelLayers.WITCH)), 0.5F);
		this.addLayer(new GlowLayer<>(this, state -> state.spent ? null : GLOW));
	}

	@Override
	public Identifier getTextureLocation(final State state) {
		return state.spent ? SPENT : TEXTURE;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(final WishWitch entity, final State state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.spent = entity.isSpent();
	}
}
