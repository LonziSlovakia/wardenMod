package sk.kormos.wardenway.client.entity;

import java.util.function.Function;

import com.mojang.blaze3d.vertex.PoseStack;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** Draws the model once more with a texture that ignores the light (glowing eyes); the texture may depend on the state. */
public class GlowLayer<S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {
	private final Function<S, @Nullable Identifier> texture;

	public GlowLayer(final RenderLayerParent<S, M> renderer, final Function<S, @Nullable Identifier> texture) {
		super(renderer);
		this.texture = texture;
	}

	@Override
	public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords, final S state, final float yRot, final float xRot) {
		Identifier glow = this.texture.apply(state);
		if (glow != null && !state.isInvisible) {
			collector.order(1).submitModel(this.getParentModel(), state, poseStack, RenderTypes.eyes(glow), lightCoords,
					OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor, null);
		}
	}
}
