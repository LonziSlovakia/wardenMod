package sk.kormos.wardenway.client.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;
import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.item.ModItems;

/**
 * 12-15 Lonzi: little wings at the heels of worn Cloud Boots that flap like the Sculk Wisp's fins (same sine, SculkWispModel.setupAnim).
 * A flat 6x5 feather plane on the outer side of each ankle, pointing back; texture from tools/texgen/gen_v17_art.cloud_wings.
 */
public class CloudWingsLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(WardenHeart.id("cloud_wings"), "main");
	private static final Identifier TEXTURE = WardenHeart.id("textures/entity/cloud_wings.png");
	private static final float OPEN = 0.95F;      // resting angle away from the leg (edge-on from behind when it was 0.45)
	private static @Nullable ModelPart parts;

	public CloudWingsLayer(final RenderLayerParent<AvatarRenderState, PlayerModel> renderer) {
		super(renderer);
	}

	// One wing: a plane in the leg's side (x size 0), 5 high, 6 long backwards from the pivot. Pivot = outer ankle in leg coordinates.
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// two parts: submitted parts are drawn later, so one shared part would end up twice in the last pose set (both on one leg)
		for (String name : new String[] { "right", "left" }) {
			root.addOrReplaceChild(name, CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -4.0F, 0.0F, 0.0F, 5.0F, 6.0F), PartPose.ZERO);
		}
		return LayerDefinition.create(mesh, 16, 16);
	}

	private static ModelPart wing(final String name) {
		if (parts == null) {
			parts = Minecraft.getInstance().getEntityModels().bakeLayer(LAYER);
		}
		return parts.getChild(name);
	}

	@Override
	public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords, final AvatarRenderState state,
			final float yRot, final float xRot) {
		if (state.isInvisible || !state.feetEquipment.is(ModItems.CLOUD_BOOTS)) {
			return;
		}
		float flap = Mth.sin(state.ageInTicks * 0.55F) * 0.65F;
		PlayerModel model = this.getParentModel();
		submitWing(model.rightLeg, -1.0F, flap, poseStack, collector, lightCoords);
		submitWing(model.leftLeg, 1.0F, flap, poseStack, collector, lightCoords);
	}

	// side: -1 = right leg (outer side is -x), 1 = left leg.
	private static void submitWing(final ModelPart leg, final float side, final float flap, final PoseStack poseStack,
			final SubmitNodeCollector collector, final int lightCoords) {
		ModelPart wing = wing(side < 0 ? "right" : "left");
		wing.resetPose();
		wing.x = side * 2.3F;
		wing.y = 10.0F;
		wing.z = 1.0F;
		wing.yRot = side * (OPEN + flap * 0.55F);   // swings the back end out and in
		wing.zRot = side * 0.25F;                  // tips lean a bit up and out
		poseStack.pushPose();
		leg.translateAndRotate(poseStack);
		collector.submitModelPart(wing, poseStack, RenderTypes.entityCutout(TEXTURE), lightCoords, OverlayTexture.NO_OVERLAY, null);
		poseStack.popPose();
	}
}
