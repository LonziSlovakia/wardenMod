package sk.kormos.wardenway.client.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.LightCoordsUtil.BrightnessGetter;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import sk.kormos.wardenway.block.FrozenCacheBlockEntity;

/**
 * v1.5: while a Frozen Cache melts, its item slowly comes out of the side the heat is on - the way Suspicious Sand shows
 * its item while you brush it (vanilla BrushableBlockRenderer, which this follows).
 */
public class FrozenCacheRenderer implements BlockEntityRenderer<FrozenCacheBlockEntity, FrozenCacheRenderState> {
	private final ItemModelResolver itemModelResolver;

	public FrozenCacheRenderer(final BlockEntityRendererProvider.Context context) {
		this.itemModelResolver = context.itemModelResolver();
	}

	@Override
	public FrozenCacheRenderState createRenderState() {
		return new FrozenCacheRenderState();
	}

	@Override
	public void extractRenderState(final FrozenCacheBlockEntity cache, final FrozenCacheRenderState state, final float partialTicks, final Vec3 cameraPosition,
			final ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(cache, state, partialTicks, cameraPosition, breakProgress);
		state.face = cache.getFace();
		state.progress = (float) cache.getMelt() / FrozenCacheBlockEntity.MELT_POINTS;
		if (cache.getLevel() != null && state.face != null) {
			state.lightCoords = LightCoordsUtil.getLightCoords(BrightnessGetter.DEFAULT, cache.getLevel(), cache.getBlockState(), cache.getBlockPos().relative(state.face));
		}
		this.itemModelResolver.updateForTopItem(state.itemState, cache.getItem(), ItemDisplayContext.FIXED, cache.getLevel(), null, 0);
	}

	@Override
	public void submit(final FrozenCacheRenderState state, final PoseStack poseStack, final SubmitNodeCollector submitNodeCollector, final CameraRenderState camera) {
		if (state.progress <= 0.0F || state.face == null || state.itemState.isEmpty()) {
			return;
		}
		// from just under the face (hidden) to half out of it
		float out = 0.2F + state.progress * 0.45F;
		poseStack.pushPose();
		poseStack.translate(0.5F + state.face.getStepX() * out, 0.5F + state.face.getStepY() * out, 0.5F + state.face.getStepZ() * out);
		boolean eastWest = state.face == Direction.EAST || state.face == Direction.WEST;
		poseStack.mulPose(Axis.YP.rotationDegrees((eastWest ? 90 : 0) + 11));
		if (state.face.getAxis() == Direction.Axis.Y) {
			poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
		}
		poseStack.scale(0.5F, 0.5F, 0.5F);
		state.itemState.submit(poseStack, submitNodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		poseStack.popPose();
	}
}
