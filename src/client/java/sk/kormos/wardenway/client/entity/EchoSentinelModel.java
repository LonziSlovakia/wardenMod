package sk.kormos.wardenway.client.entity;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

import sk.kormos.wardenway.WardenHeart;

/**
 * A narrower catalyst body that darkens toward the top, a trimmed collar and a sensor-like head that turns
 * toward what it watches (the body never does). UV layout: tools/texgen/gen_v12_art.py (sentinel_textures).
 */
public class EchoSentinelModel extends EntityModel<EchoSentinelRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(WardenHeart.id("echo_sentinel"), "main");
	public static final int TEXTURE_HEIGHT = 80;
	private static final float MAX_PITCH = 35.0F;

	private final ModelPart head;

	public EchoSentinelModel(final ModelPart root) {
		super(root);
		this.head = root.getChild("head");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-7.0F, -14.0F, -7.0F, 14.0F, 14.0F, 14.0F), PartPose.offset(0.0F, 24.0F, 0.0F));
		root.addOrReplaceChild("collar", CubeListBuilder.create().texOffs(0, 28).addBox(-8.0F, -3.0F, -8.0F, 16.0F, 3.0F, 16.0F), PartPose.offset(0.0F, 11.0F, 0.0F));
		root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 48).addBox(-6.5F, -12.0F, -6.5F, 13.0F, 12.0F, 13.0F), PartPose.offset(0.0F, 8.5F, 0.0F));
		return LayerDefinition.create(mesh, 64, TEXTURE_HEIGHT);
	}

	@Override
	public void setupAnim(final EchoSentinelRenderState state) {
		super.setupAnim(state);
		this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
		this.head.xRot = Mth.clamp(state.xRot, -MAX_PITCH, MAX_PITCH) * Mth.DEG_TO_RAD;
	}
}
