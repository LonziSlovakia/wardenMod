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
import sk.kormos.wardenway.entity.SculkTyrant;

/**
 * Sculk Tyrant (12-15): a hunched sculk body on short thick legs, a low head with two curved bone horns, shoulder plates (the soul
 * flames burning on them are particles - SculkTyrant.tick) and two big fists floating beside it with nothing joining them.
 * Asleep it kneels with the fists on the floor. Texture and UV layout: tools/texgen/gen_tyrant.py (box sizes / UV origins must match).
 */
public class SculkTyrantModel extends EntityModel<SculkTyrantRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(WardenHeart.id("sculk_tyrant"), "main");

	// fist rest position (model pixels): beside the hips, a little forward
	private static final float FIST_X = 15.0F;
	private static final float FIST_Y = 3.0F;
	private static final float FIST_Z = -3.0F;

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;
	private final ModelPart leftFist;
	private final ModelPart rightFist;

	public SculkTyrantModel(final ModelPart root) {
		super(root);
		this.body = root.getChild("body");
		this.head = this.body.getChild("head");
		this.leftLeg = root.getChild("left_leg");
		this.rightLeg = root.getChild("right_leg");
		this.leftFist = root.getChild("left_fist");
		this.rightFist = root.getChild("right_fist");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, -16.0F, -4.5F, 16.0F, 16.0F, 9.0F),
				PartPose.offset(0.0F, 10.0F, 0.0F));
		// back spines: three bone spikes along the spine
		for (int i = 0; i < 3; i++) {
			body.addOrReplaceChild("spine" + i, CubeListBuilder.create().texOffs(106, 0).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F),
					PartPose.offsetAndRotation(0.0F, -13.0F + i * 4.5F, 4.5F, -0.9F, 0.0F, 0.0F));
		}
		body.addOrReplaceChild("left_shoulder", CubeListBuilder.create().texOffs(60, 26).addBox(-1.0F, -3.0F, -4.0F, 6.0F, 5.0F, 8.0F),
				PartPose.offsetAndRotation(8.0F, -14.0F, 0.0F, 0.0F, 0.0F, -0.2F));
		body.addOrReplaceChild("right_shoulder", CubeListBuilder.create().texOffs(60, 26).mirror().addBox(-5.0F, -3.0F, -4.0F, 6.0F, 5.0F, 8.0F),
				PartPose.offsetAndRotation(-8.0F, -14.0F, 0.0F, 0.0F, 0.0F, 0.2F));
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(52, 0).addBox(-4.0F, -7.0F, -7.0F, 8.0F, 8.0F, 8.0F),
				PartPose.offset(0.0F, -14.0F, -3.0F));
		// horns: out to the side, then curving up and forward
		for (int side = -1; side <= 1; side += 2) {
			String name = side < 0 ? "right" : "left";
			PartDefinition horn = head.addOrReplaceChild(name + "_horn", CubeListBuilder.create().texOffs(86, 0).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F),
					PartPose.offsetAndRotation(side * 4.0F, -6.0F, -4.0F, 0.0F, 0.0F, side * 1.05F));
			horn.addOrReplaceChild(name + "_horn_tip", CubeListBuilder.create().texOffs(96, 0).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
					PartPose.offsetAndRotation(0.0F, -5.5F, 0.0F, -0.35F, 0.0F, -side * 0.85F));
		}
		root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 26).addBox(-3.0F, 0.0F, -3.0F, 6.0F, 14.0F, 6.0F),
				PartPose.offset(4.5F, 10.0F, 0.0F));
		root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 26).mirror().addBox(-3.0F, 0.0F, -3.0F, 6.0F, 14.0F, 6.0F),
				PartPose.offset(-4.5F, 10.0F, 0.0F));
		root.addOrReplaceChild("left_fist", CubeListBuilder.create().texOffs(26, 26).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F),
				PartPose.offset(FIST_X, FIST_Y, FIST_Z));
		root.addOrReplaceChild("right_fist", CubeListBuilder.create().texOffs(26, 26).mirror().addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F),
				PartPose.offset(-FIST_X, FIST_Y, FIST_Z));
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	public void setupAnim(final SculkTyrantRenderState state) {
		super.setupAnim(state);
		float t = state.ageInTicks;
		this.head.yRot = Math.clamp(state.yRot, -45.0F, 45.0F) * Mth.DEG_TO_RAD;
		this.head.xRot = Math.clamp(state.xRot, -30.0F, 30.0F) * Mth.DEG_TO_RAD;
		float walk = state.walkAnimationPos * 0.55F;
		float stride = Math.min(1.0F, state.walkAnimationSpeed);
		this.leftLeg.xRot = Mth.cos(walk) * 0.9F * stride;
		this.rightLeg.xRot = -Mth.cos(walk) * 0.9F * stride;
		this.body.xRot = 0.22F;   // hunched
		this.body.zRot = Mth.cos(walk) * 0.05F * stride;

		// fists float: a slow bob, each a little out of step
		float bob = Mth.sin(t * 0.09F) * 1.2F;
		setFist(this.leftFist, FIST_X, FIST_Y + bob, FIST_Z, 0.0F);
		setFist(this.rightFist, -FIST_X, FIST_Y - bob, FIST_Z, 0.0F);

		if (!state.awake) {
			// asleep: kneeling, head down, fists resting on the floor
			this.body.xRot = 0.55F;
			this.body.y = 13.0F;
			this.head.xRot = 0.6F;
			this.leftLeg.xRot = -0.35F;
			this.rightLeg.xRot = -0.35F;
			setFist(this.leftFist, FIST_X - 2.0F, 20.0F, -6.0F, 0.0F);
			setFist(this.rightFist, -FIST_X + 2.0F, 20.0F, -6.0F, 0.0F);
			return;
		}
		this.body.y = 10.0F;
		float a = state.actionTime;
		switch (state.action) {
			case SculkTyrant.SLAM -> {
				float hit = SculkTyrant.SLAM_HIT_TICK;
				if (a < hit) {
					// up over the head and together
					float up = ease(a / hit);
					setFist(this.leftFist, Mth.lerp(up, FIST_X, 7.0F), Mth.lerp(up, FIST_Y, -30.0F), Mth.lerp(up, FIST_Z, 0.0F), -up * 0.6F);
					setFist(this.rightFist, Mth.lerp(up, -FIST_X, -7.0F), Mth.lerp(up, FIST_Y, -30.0F), Mth.lerp(up, FIST_Z, 0.0F), -up * 0.6F);
					this.body.xRot = 0.22F - up * 0.35F;
				} else {
					// down in front, then slowly back
					float down = Math.min(1.0F, (a - hit) / 3.0F);
					float back = Math.max(0.0F, (a - hit - 6.0F) / (SculkTyrant.SLAM_TICKS - hit - 6.0F));
					float y = Mth.lerp(back, Mth.lerp(down, -30.0F, 20.0F), FIST_Y);
					float z = Mth.lerp(back, Mth.lerp(down, 0.0F, -20.0F), FIST_Z);
					setFist(this.leftFist, Mth.lerp(back, 6.0F, FIST_X), y, z, 0.0F);
					setFist(this.rightFist, Mth.lerp(back, -6.0F, -FIST_X), y, z, 0.0F);
					this.body.xRot = 0.22F + (1.0F - back) * 0.45F;
				}
			}
			case SculkTyrant.CAST -> {
				// right fist pulled back, then thrown forward (the fireball comes out of it)
				float fire = SculkTyrant.CAST_FIRE_TICK;
				float z = a < fire ? Mth.lerp(ease(a / fire), FIST_Z, 8.0F) : Mth.lerp(Math.min(1.0F, (a - fire) / 2.0F), 8.0F, -18.0F);
				setFist(this.rightFist, -11.0F, -6.0F, z, 0.0F);
			}
			case SculkTyrant.PUNCH -> {
				float hit = SculkTyrant.PUNCH_HIT_TICK;
				float z = a < hit ? Mth.lerp(ease(a / hit), FIST_Z, 5.0F) : Mth.lerp(Math.min(1.0F, (a - hit) / 2.0F), 5.0F, -16.0F);
				if (state.punchLeft) {
					setFist(this.leftFist, 9.0F, -4.0F, z, 0.0F);
				} else {
					setFist(this.rightFist, -9.0F, -4.0F, z, 0.0F);
				}
			}
			default -> {
			}
		}
	}

	private static void setFist(final ModelPart fist, final float x, final float y, final float z, final float xRot) {
		fist.x = x;
		fist.y = y;
		fist.z = z;
		fist.xRot = xRot;
	}

	private static float ease(final float t) {
		float c = Math.clamp(t, 0.0F, 1.0F);
		return c * c * (3.0F - 2.0F * c);
	}
}
