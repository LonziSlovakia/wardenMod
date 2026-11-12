package sk.kormos.wardenway.client.entity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.entity.SculkWisp;

public class SculkWispRenderer extends MobRenderer<SculkWisp, SculkWispRenderer.State, SculkWispModel> {
	private static final Identifier TEXTURE = WardenHeart.id("textures/entity/sculk_wisp.png");
	private static final Identifier AMETHYST = WardenHeart.id("textures/entity/sculk_wisp_amethyst.png"); // purple tendril tips

	public static class State extends LivingEntityRenderState {
		public boolean amethyst;
	}

	public SculkWispRenderer(final EntityRendererProvider.Context context) {
		super(context, new SculkWispModel(context.bakeLayer(SculkWispModel.LAYER)), 0.2F);
	}

	@Override
	public Identifier getTextureLocation(final State state) {
		return state.amethyst ? AMETHYST : TEXTURE;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(final SculkWisp entity, final State state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.amethyst = entity.isAmethyst();
	}

	// Glows: always fully lit, also in the Realm's total darkness.
	@Override
	protected int getBlockLightLevel(final SculkWisp entity, final BlockPos pos) {
		return 15;
	}
}
