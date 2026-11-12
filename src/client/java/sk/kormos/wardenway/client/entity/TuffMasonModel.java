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

/** Stubby tuff golem with a copper brow. UV layout must match tools/texgen/gen_v12_art.py. */
public class TuffMasonModel extends EntityModel<TuffMasonRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(WardenHeart.id("tuff_mason"), "main");

	private static final float POUCH_GROWTH = 0.45F;

	private final ModelPart head;
	private final ModelPart leftArm;
	private final ModelPart rightArm;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;
	private final ModelPart pouch;

	public TuffMasonModel(final ModelPart root) {
		super(root);
		this.head = root.getChild("head");
		this.leftArm = root.getChild("left_arm");
		this.rightArm = root.getChild("right_arm");
		this.leftLeg = root.getChild("left_leg");
		this.rightLeg = root.getChild("right_leg");
		this.pouch = root.getChild("pouch");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("head", CubeListBuilder.create()
						.texOffs(0, 0).addBox(-4.0F, -6.0F, -3.0F, 8.0F, 6.0F, 6.0F)
						.texOffs(0, 28).addBox(-4.5F, -6.5F, -3.5F, 9.0F, 2.0F, 7.0F),
				PartPose.offset(0.0F, 14.0F, 0.0F));
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 14).addBox(-4.0F, 0.0F, -2.5F, 8.0F, 6.0F, 5.0F),
				PartPose.offset(0.0F, 14.0F, 0.0F));
		CubeListBuilder arm = CubeListBuilder.create().texOffs(30, 0).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 7.0F, 2.0F);
		root.addOrReplaceChild("left_arm", arm, PartPose.offset(5.0F, 14.5F, 0.0F));
		root.addOrReplaceChild("right_arm", arm, PartPose.offset(-5.0F, 14.5F, 0.0F));
		CubeListBuilder leg = CubeListBuilder.create().texOffs(30, 12).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F);
		root.addOrReplaceChild("left_leg", leg, PartPose.offset(2.0F, 20.0F, 0.0F));
		root.addOrReplaceChild("right_leg", leg, PartPose.offset(-2.0F, 20.0F, 0.0F));
		root.addOrReplaceChild("pouch", CubeListBuilder.create().texOffs(44, 0).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 3.0F, 2.0F),
				PartPose.offset(1.5F, 17.5F, 2.5F));
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(final TuffMasonRenderState state) {
		super.setupAnim(state);
		float pouchSize = 1.0F + POUCH_GROWTH * state.load; // the pouch behind the belt swells with the load
		this.pouch.xScale = pouchSize;
		this.pouch.yScale = pouchSize;
		this.pouch.zScale = pouchSize;
		this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
		this.head.xRot = state.xRot * Mth.DEG_TO_RAD;
		float swing = Mth.cos(state.walkAnimationPos * 0.9F) * 1.1F * state.walkAnimationSpeed;
		this.leftLeg.xRot = swing;
		this.rightLeg.xRot = -swing;
		this.leftArm.xRot = -swing;
		this.rightArm.xRot = swing;
	}
}
