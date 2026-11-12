package sk.kormos.wardenway.client.entity;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

import sk.kormos.wardenway.WardenHeart;

/**
 * Floating sculk spirit: round head with two sensor-like tendrils, small body with a glowing core,
 * two pairs of fins and a two-part tail that sways. UV layout: tools/texgen/gen_v12_art.py.
 */
public class SculkWispModel extends EntityModel<LivingEntityRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(WardenHeart.id("sculk_wisp"), "main");

	private final ModelPart core;
	private final ModelPart head;
	private final ModelPart leftTendril;
	private final ModelPart rightTendril;
	private final ModelPart leftFin;
	private final ModelPart rightFin;
	private final ModelPart leftLowerFin;
	private final ModelPart rightLowerFin;
	private final ModelPart tail;
	private final ModelPart tailTip;

	public SculkWispModel(final ModelPart root) {
		super(root);
		this.core = root.getChild("core");
		this.head = this.core.getChild("head");
		this.leftTendril = this.head.getChild("left_tendril");
		this.rightTendril = this.head.getChild("right_tendril");
		this.leftFin = this.core.getChild("left_fin");
		this.rightFin = this.core.getChild("right_fin");
		this.leftLowerFin = this.core.getChild("left_lower_fin");
		this.rightLowerFin = this.core.getChild("right_lower_fin");
		this.tail = this.core.getChild("tail");
		this.tailTip = this.tail.getChild("tail_tip");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition core = root.addOrReplaceChild("core",
				CubeListBuilder.create().texOffs(0, 11).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 4.0F, 4.0F),
				PartPose.offset(0.0F, 15.0F, 0.0F));
		PartDefinition head = core.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -5.0F, -3.0F, 6.0F, 5.0F, 6.0F),
				PartPose.ZERO);
		head.addOrReplaceChild("left_tendril", CubeListBuilder.create().texOffs(30, 0).addBox(0.0F, -6.0F, 0.0F, 4.0F, 6.0F, 0.0F),
				PartPose.offset(1.5F, -5.0F, 0.0F));
		head.addOrReplaceChild("right_tendril", CubeListBuilder.create().texOffs(30, 0).mirror().addBox(-4.0F, -6.0F, 0.0F, 4.0F, 6.0F, 0.0F),
				PartPose.offset(-1.5F, -5.0F, 0.0F));
		core.addOrReplaceChild("left_fin", CubeListBuilder.create().texOffs(0, 20).addBox(0.0F, -3.0F, 0.0F, 7.0F, 6.0F, 0.0F),
				PartPose.offset(2.0F, 0.5F, 0.0F));
		core.addOrReplaceChild("right_fin", CubeListBuilder.create().texOffs(0, 20).mirror().addBox(-7.0F, -3.0F, 0.0F, 7.0F, 6.0F, 0.0F),
				PartPose.offset(-2.0F, 0.5F, 0.0F));
		core.addOrReplaceChild("left_lower_fin", CubeListBuilder.create().texOffs(8, 20).addBox(0.0F, 0.0F, 0.0F, 4.0F, 3.0F, 0.0F),
				PartPose.offset(2.0F, 2.5F, 0.0F));
		core.addOrReplaceChild("right_lower_fin", CubeListBuilder.create().texOffs(8, 20).mirror().addBox(-4.0F, 0.0F, 0.0F, 4.0F, 3.0F, 0.0F),
				PartPose.offset(-2.0F, 2.5F, 0.0F));
		PartDefinition tail = core.addOrReplaceChild("tail",
				CubeListBuilder.create().texOffs(16, 11).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F),
				PartPose.offset(0.0F, 4.0F, 0.0F));
		tail.addOrReplaceChild("tail_tip", CubeListBuilder.create().texOffs(24, 11).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F),
				PartPose.offset(0.0F, 3.0F, 0.0F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void setupAnim(final LivingEntityRenderState state) {
		super.setupAnim(state);
		float age = state.ageInTicks;
		this.core.y += Mth.sin(age * 0.12F) * 1.2F;
		this.head.yRot = state.yRot * Mth.DEG_TO_RAD;
		this.head.xRot = state.xRot * Mth.DEG_TO_RAD;

		float flap = Mth.sin(age * 0.55F) * 0.65F;
		this.leftFin.yRot = flap;
		this.rightFin.yRot = -flap;
		this.leftLowerFin.yRot = flap * 0.7F;
		this.rightLowerFin.yRot = -flap * 0.7F;

		float sway = Mth.sin(age * 0.09F) * 0.18F;
		this.leftTendril.zRot = sway;
		this.rightTendril.zRot = -sway;
		this.tail.zRot = Mth.sin(age * 0.14F) * 0.22F;
		this.tailTip.zRot = Mth.sin(age * 0.14F + 0.8F) * 0.35F;
	}
}
