package sk.kormos.wardenway.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.entity.IceWisp;

/**
 * Ice Wisp: the Sculk Wisp model in frosty colors, inside a see-through block of ice (IceShell) that gets
 * smaller and clearer with every phase of melting. While frozen it doesn't move at all.
 * Textures: tools/texgen/gen_v13_art.py.
 */
public class IceWispRenderer extends MobRenderer<IceWisp, IceWispRenderer.State, SculkWispModel> {
	private static final Identifier TEXTURE = WardenHeart.id("textures/entity/ice_wisp.png");

	public static class State extends LivingEntityRenderState {
		public int phase;
	}

	public IceWispRenderer(final EntityRendererProvider.Context context) {
		super(context, new SculkWispModel(context.bakeLayer(SculkWispModel.LAYER)), 0.35F);
		this.addLayer(new IceShellLayer(this, new IceShell(context.bakeLayer(IceShell.LAYER))));
	}

	@Override
	public Identifier getTextureLocation(final State state) {
		return TEXTURE;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(final IceWisp entity, final State state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.phase = entity.getPhase();
		if (state.phase > 0) {
			state.ageInTicks = 0.0F; // frozen still: no bobbing, no flapping
			state.walkAnimationSpeed = 0.0F;
		}
	}

	@Override
	protected int getBlockLightLevel(final IceWisp entity, final BlockPos pos) {
		return 12; // a soft glow of its own
	}

	// The block of ice: one cube around the Wisp, scaled down per phase (it melts from the top).
	public static class IceShell extends EntityModel<State> {
		public static final ModelLayerLocation LAYER = new ModelLayerLocation(WardenHeart.id("ice_wisp"), "shell");
		private static final float[] SCALE_BY_PHASE = { 0.0F, 0.8F, 0.9F, 1.0F };
		private final ModelPart shell;

		public IceShell(final ModelPart root) {
			super(root, RenderTypes::entityTranslucent);
			this.shell = root.getChild("shell");
		}

		public static LayerDefinition createBodyLayer() {
			MeshDefinition mesh = new MeshDefinition();
			mesh.getRoot().addOrReplaceChild("shell", CubeListBuilder.create().texOffs(0, 0).addBox(-10.0F, -21.0F, -10.0F, 20.0F, 20.0F, 20.0F),
					PartPose.offset(0.0F, 24.0F, 0.0F));
			return LayerDefinition.create(mesh, 80, 40);
		}

		@Override
		public void setupAnim(final State state) {
			super.setupAnim(state);
			float scale = SCALE_BY_PHASE[Math.clamp(state.phase, 0, IceWisp.FROZEN_PHASES)];
			this.shell.visible = state.phase > 0;
			this.shell.xScale = scale;
			this.shell.yScale = scale;
			this.shell.zScale = scale;
		}
	}

	private static final class IceShellLayer extends RenderLayer<State, SculkWispModel> {
		private final IceShell shell;

		private IceShellLayer(final RenderLayerParent<State, SculkWispModel> renderer, final IceShell shell) {
			super(renderer);
			this.shell = shell;
		}

		@Override
		public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords, final State state, final float yRot, final float xRot) {
			if (state.phase <= 0 || state.isInvisible) {
				return;
			}
			Identifier texture = WardenHeart.id("textures/entity/ice_wisp_shell_" + Math.clamp(state.phase, 1, IceWisp.FROZEN_PHASES) + ".png");
			collector.order(1).submitModel(this.shell, state, poseStack, RenderTypes.entityTranslucent(texture), lightCoords,
					OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor, null);
		}
	}
}
