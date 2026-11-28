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
import sk.kormos.wardenway.entity.EchoSentinel;

/**
 * Echo golem look (v1.6.5, Lonzi): a stone body with legs and arms, a square head with a face, a rim around its top
 * and a soul cube on it. Head, rim, nose and cube turn together toward what it watches; the body never turns.
 * Texture and UV layout: tools/texgen/gen_echo_golem.py (the box sizes and UV origins there must match these).
 */
public class EchoSentinelModel extends EntityModel<EchoSentinelRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(WardenHeart.id("echo_sentinel"), "main");
	public static final int TEXTURE_HEIGHT = 64;
	private static final float MAX_PITCH = 35.0F;
	private static final float STRIKE_ARMS = -0.5F; // arms lift a little while the cube flashes

	private final ModelPart head;
	private final ModelPart leftArm;
	private final ModelPart rightArm;

	public EchoSentinelModel(final ModelPart root) {
		super(root);
		this.head = root.getChild("head");
		this.leftArm = root.getChild("left_arm");
		this.rightArm = root.getChild("right_arm");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 44).addBox(-5.0F, -9.0F, -3.0F, 10.0F, 9.0F, 6.0F), PartPose.offset(0.0F, 19.0F, 0.0F));
		root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(36, 0).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F), PartPose.offset(2.5F, 19.0F, 0.0F));
		root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(36, 0).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F), PartPose.offset(-2.5F, 19.0F, 0.0F));
		root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(36, 16).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F), PartPose.offset(6.5F, 10.0F, 0.0F));
		root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(36, 16).mirror().addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F), PartPose.offset(-6.5F, 10.0F, 0.0F));
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -8.0F, -4.0F, 10.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 10.0F, 0.0F));
		head.addOrReplaceChild("rim", CubeListBuilder.create().texOffs(0, 32).addBox(-6.0F, -10.0F, -5.0F, 12.0F, 2.0F, 10.0F), PartPose.ZERO);
		head.addOrReplaceChild("core", CubeListBuilder.create().texOffs(0, 16).addBox(-4.0F, -18.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.ZERO);
		head.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(52, 0).addBox(-1.0F, -4.0F, -5.0F, 2.0F, 2.0F, 1.0F), PartPose.ZERO);
		return LayerDefinition.create(mesh, 64, TEXTURE_HEIGHT);
	}

	@Override
	public void setupAnim(final EchoSentinelRenderState state) {
		super.setupAnim(state);
		this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
		this.head.xRot = Math.clamp(state.xRot, -MAX_PITCH, MAX_PITCH) * Mth.DEG_TO_RAD;
		float arms = state.eyes == EchoSentinel.STRIKING ? STRIKE_ARMS : 0.0F;
		this.leftArm.xRot = arms;
		this.rightArm.xRot = arms;
	}
}
