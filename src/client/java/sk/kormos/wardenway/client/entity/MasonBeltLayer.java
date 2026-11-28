package sk.kormos.wardenway.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

import sk.kormos.wardenway.WardenHeart;

/** The dyed belt: a white strip tinted with the belt color, the same way a wolf collar works. */
public class MasonBeltLayer extends RenderLayer<TuffMasonRenderState, TuffMasonModel> {
	private static final Identifier BELT = WardenHeart.id("textures/entity/tuff_mason_belt.png");

	public MasonBeltLayer(final RenderLayerParent<TuffMasonRenderState, TuffMasonModel> renderer) {
		super(renderer);
	}

	@Override
	public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords, final TuffMasonRenderState state,
			final float yRot, final float xRot) {
		if (state.beltColor != null && !state.isInvisible) {
			collector.order(1).submitModel(this.getParentModel(), state, poseStack, RenderTypes.entityCutout(BELT), lightCoords,
					OverlayTexture.NO_OVERLAY, net.minecraft.util.CommonColors.TEXTURE_TINT_COLORS.pick(state.beltColor), null, state.outlineColor);
		}
	}
}
