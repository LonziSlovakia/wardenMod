package sk.kormos.wardenway.client.entity;

import net.minecraft.util.Mth;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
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
	private static final RenderType GLOW_STEADY = RenderTypes.eyes(WardenHeart.id("textures/entity/sculk_colossus_glow_steady.png"));
	private static final RenderType GLOW_FAST = RenderTypes.eyes(WardenHeart.id("textures/entity/sculk_colossus_glow_fast.png"));
	private static final RenderType GLOW_SLOW = RenderTypes.eyes(WardenHeart.id("textures/entity/sculk_colossus_glow_slow.png"));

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

	// Eyes, heart and sculk specks glow in the dark - and blink like sculk (v1.5.1 Lonzi): some always lit, some blinking fast,
	// some slowly (the glow texture split in three by gen_v15_art.py).
	private static final class GlowLayer extends EyesLayer<SculkColossusRenderState, SculkColossusModel> {
		private GlowLayer(final RenderLayerParent<SculkColossusRenderState, SculkColossusModel> renderer) {
			super(renderer);
		}

		@Override
		public RenderType renderType() {
			return GLOW_STEADY;
		}

		@Override
		public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords, final SculkColossusRenderState state,
				final float yRot, final float xRot) {
			submitGlow(poseStack, collector, lightCoords, state, GLOW_STEADY);
			if (Mth.sin(state.ageInTicks * 0.9F) > -0.2F) {
				submitGlow(poseStack, collector, lightCoords, state, GLOW_FAST);
			}
			if (Mth.sin(state.ageInTicks * 0.12F + 1.0F) > 0.0F) {
				submitGlow(poseStack, collector, lightCoords, state, GLOW_SLOW);
			}
		}

		private void submitGlow(final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords, final SculkColossusRenderState state,
				final RenderType type) {
			collector.order(1).submitModel(this.getParentModel(), state, poseStack, type, lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor, null);
		}
	}
}
