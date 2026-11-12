package sk.kormos.wardenway.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.entity.SculkColossus;

/** The Realm's boss. Model and textures come from tools/texgen/gen_colossus.py. */
public class SculkColossusRenderer extends MobRenderer<SculkColossus, SculkColossusRenderState, SculkColossusModel> {
	private static final float MODEL_SCALE = 1.5F;
	private static final Identifier TEXTURE = WardenHeart.id("textures/entity/sculk_colossus.png");
	private static final RenderType GLOW = RenderTypes.eyes(WardenHeart.id("textures/entity/sculk_colossus_glow.png"));

	public SculkColossusRenderer(final EntityRendererProvider.Context context) {
		super(context, new SculkColossusModel(context.bakeLayer(SculkColossusModel.LAYER)), 3.0F);
		this.addLayer(new GlowLayer(this));
	}

	@Override
	public Identifier getTextureLocation(final SculkColossusRenderState state) {
		return TEXTURE;
	}

	@Override
	public SculkColossusRenderState createRenderState() {
		return new SculkColossusRenderState();
	}

	@Override
	public void extractRenderState(final SculkColossus entity, final SculkColossusRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.action = entity.getAction();
		state.actionTime = entity.getActionTime(partialTicks);
	}

	@Override
	protected void scale(final SculkColossusRenderState state, final PoseStack poseStack) {
		poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
	}

	// Eyes, heart and sculk specks stay lit in the dark.
	private static final class GlowLayer extends EyesLayer<SculkColossusRenderState, SculkColossusModel> {
		private GlowLayer(final RenderLayerParent<SculkColossusRenderState, SculkColossusModel> renderer) {
			super(renderer);
		}

		@Override
		public RenderType renderType() {
			return GLOW;
		}
	}
}
