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
 * Sculk Tyrant. 12-20 redesign after Lonzi's picture: a wide hunched sculk torso, a head with three eyes and big bone horns hanging
 * down beside the face, grey stone shoulders with soul fire on top, two dark sculk pillars on the back, stone legs, and two
 * floating sculk fists with bone knuckles and three bone claws under each. Drawn MODEL_SCALE bigger (SculkTyrantRenderer).
 * 12-20 second round (Lonzi): more body (a chest under the head and a waist over the legs - it looked like only a head), a jaw that
 * opens (roar, wake-up), the fire in tongues that flicker, the fists float together and the body sinks a little as they rise
 * (breathing), a wake-up (stands up from kneeling, then roars) and a roar attack.
 * Asleep it kneels with the fists on the floor. Texture and UV layout: tools/texgen/gen_tyrant.py (box sizes / UV origins must match).
 */
public class SculkTyrantModel extends EntityModel<SculkTyrantRenderState> {
	private static final float FIST_FLOOR = 14.5F;   // fist on the ground (its claws touch the floor)

	// 12-22 Lonzi: Tyrant 2 and 3 (spawn eggs only, same fight as the Battle Tower boss) after his pictures - arms that hang from
	// the shoulders (a sculk forearm down to the fist, which rests on the ground on its claws), and Tyrant 3 the same but wider.
	// bodyHalf: half the torso's width; shoulderX / pillarX / legX / fistX: how far out those sit; fistY/Z: the fist at rest.
	public enum Variant {
		ONE("sculk_tyrant", "sculk_tyrant", 13.0F, 15.5F, 7.0F, 6.5F, 21.5F, 3.0F, -6.0F, false, false),   // fists floating beside the hips (12-21: 3 up with the body)
		TWO("sculk_tyrant_2", "sculk_tyrant", 13.0F, 15.5F, 7.0F, 6.5F, 16.5F, FIST_FLOOR, -4.0F, true, false),
		THREE("sculk_tyrant_3", "sculk_tyrant_3", 17.0F, 19.5F, 9.0F, 8.5F, 21.0F, FIST_FLOOR, -4.0F, true, false),
		// 12-22 Lonzi: IV = II and V = III with a wider head (14 instead of 10, the jaw 13, the horns 2 further out)
		FOUR("sculk_tyrant_4", "sculk_tyrant_4", 13.0F, 15.5F, 7.0F, 6.5F, 16.5F, FIST_FLOOR, -4.0F, true, true),
		FIVE("sculk_tyrant_5", "sculk_tyrant_5", 17.0F, 19.5F, 9.0F, 8.5F, 21.0F, FIST_FLOOR, -4.0F, true, true),
		// 12-22 Lonzi: VIII = IV with odd widths (a 3-wide middle eye needs a middle pixel): head 15, jaw 13, torso 27, chest and
		// waist 15 (gen_tyrant.py writes sculk_tyrant_8 with the same UV origins)
		EIGHT("sculk_tyrant_8", "sculk_tyrant_8", 13.5F, 16.0F, 7.0F, 6.5F, 17.0F, FIST_FLOOR, -4.0F, true, true),
		// 12-22 Lonzi (a drawing on VIII): VI = VIII's body, another face (only the texture differs)
		SIX("sculk_tyrant_6", "sculk_tyrant_6", 13.5F, 16.0F, 7.0F, 6.5F, 17.0F, FIST_FLOOR, -4.0F, true, true),
		SEVEN("sculk_tyrant_7", "sculk_tyrant_7", 13.5F, 16.0F, 7.0F, 6.5F, 17.0F, FIST_FLOOR, -4.0F, true, true),   // VI, side eyes 1 px out
		// 12-22 Lonzi: X = VI with the head 13 and the jaw 11 (1 px off each side; the texture cut out of VI's - gen_tyrant.narrow_copy)
		TEN("sculk_tyrant_10", "sculk_tyrant_10", 13.5F, 16.0F, 7.0F, 6.5F, 17.0F, FIST_FLOOR, -4.0F, true, true),
		// 12-22 Lonzi: IX = X with the mouth's raised middle 3 wide (only the texture differs)
		NINE("sculk_tyrant_9", "sculk_tyrant_9", 13.5F, 16.0F, 7.0F, 6.5F, 17.0F, FIST_FLOOR, -4.0F, true, true);

		public final ModelLayerLocation layer;
		public final String texture;   // textures/entity/<texture>.png + _glow + _glow_speck<i> (gen_tyrant.py); Tyrant 2 wears Tyrant 1's
		final float bodyHalf, shoulderX, pillarX, legX, fistX, fistY, fistZ;
		final boolean arms;
		final boolean wideHead;   // head / jaw UV moved: gen_tyrant.py WIDE_HEAD (110, 64), WIDE_JAW (160, 64)
		final boolean odd;   // VI, VII, VIII: head 15, jaw 13, chest and waist 15
		final boolean narrow;   // IX, X: head 13, jaw 11

		Variant(final String name, final String texture, final float bodyHalf, final float shoulderX, final float pillarX, final float legX,
				final float fistX, final float fistY, final float fistZ, final boolean arms, final boolean wideHead) {
			this.wideHead = wideHead;
			this.odd = name.endsWith("_6") || name.endsWith("_7") || name.endsWith("_8") || name.endsWith("_9") || name.endsWith("_10");
			this.narrow = name.endsWith("_9") || name.endsWith("_10");
			this.layer = new ModelLayerLocation(WardenHeart.id(name), "main");
			this.texture = texture;
			this.bodyHalf = bodyHalf;
			this.shoulderX = shoulderX;
			this.pillarX = pillarX;
			this.legX = legX;
			this.fistX = fistX;
			this.fistY = fistY;
			this.fistZ = fistZ;
			this.arms = arms;
		}
	}

	public static final ModelLayerLocation LAYER = Variant.ONE.layer;
	private static final float BODY_Y = 9.0F;   // 12-21 Lonzi: the torso 3 higher, the thin waist shows under it
	private static final float LEG_Y = 16.0F;
	private static final float HEAD_Y = -15.0F;
	private static final int TONGUES = 4;
	// soul fire tongues on a shoulder: x, z, height (the core in the middle is taller)
	private static final float[][] TONGUE_AT = { { -2.5F, -2.5F, 7.0F }, { 2.5F, -2.0F, 6.0F }, { -2.0F, 2.5F, 7.0F }, { 2.5F, 2.5F, 8.0F } };

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;
	private final ModelPart leftFist;
	private final ModelPart rightFist;
	private final ModelPart[] flames = new ModelPart[2 * (TONGUES + 1)];
	private final Variant variant;
	private final float FIST_X;
	private final float FIST_Y;
	private final float FIST_Z;

	public SculkTyrantModel(final ModelPart root) {
		this(root, Variant.ONE);
	}

	public SculkTyrantModel(final ModelPart root, final Variant variant) {
		super(root);
		this.variant = variant;
		this.FIST_X = variant.fistX;
		this.FIST_Y = variant.fistY;
		this.FIST_Z = variant.fistZ;
		this.body = root.getChild("body");
		this.head = this.body.getChild("head");
		this.jaw = this.head.getChild("jaw");
		this.leftLeg = root.getChild("left_leg");
		this.rightLeg = root.getChild("right_leg");
		this.leftFist = root.getChild("left_fist");
		this.rightFist = root.getChild("right_fist");
		int i = 0;
		for (String name : new String[] { "left", "right" }) {
			ModelPart shoulder = this.body.getChild(name + "_shoulder");
			this.flames[i++] = shoulder.getChild(name + "_flame_core");
			for (int t = 0; t < TONGUES; t++) {
				this.flames[i++] = shoulder.getChild(name + "_flame" + t);
			}
		}
	}

	public static LayerDefinition createBodyLayer() {
		return createBodyLayer(Variant.ONE);
	}

	public static LayerDefinition createBodyLayer(final Variant v) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		float headHalf = v.narrow ? 6.5F : v.odd ? 7.5F : v.wideHead ? 7.0F : 5.0F;
		float jawHalf = v.odd ? headHalf - 1.0F : headHalf - 0.5F;
		float chestHalf = v.odd ? 7.5F : 8.0F;
		float waistHalf = v.odd ? 7.5F : 7.0F;
		// 12-20 (3rd round) Lonzi: a bigger body (was 22x14x14), the head stays - it was almost as big as the body
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 64).addBox(-v.bodyHalf, -17.0F, -8.0F, 2 * v.bodyHalf, 17.0F, 16.0F)
				// the chest under the head: a sculk plate with bone ribs and the glowing core
				.texOffs(124, 28).addBox(-chestHalf, -13.0F, -10.0F, 2 * chestHalf, 10.0F, 3.0F),
				PartPose.offset(0.0F, BODY_Y, 0.0F));
		// the waist between the torso and the legs - 12-21 Lonzi: a thin band (legs, a thin band, then the torso), legs 4 shorter
		root.addOrReplaceChild("waist", CubeListBuilder.create().texOffs(162, 28).addBox(-waistHalf, 0.0F, -6.0F, 2 * waistHalf, 7.0F, 12.0F),   // the top 2 px hide under the hunched torso
				PartPose.offset(0.0F, BODY_Y, 0.0F));
		float hornOut = headHalf - 5.0F;
		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(v.wideHead ? 110 : 72, v.wideHead ? 64 : 0)
						.addBox(-headHalf, -10.0F, -9.0F, 2 * headHalf, 10.0F, 9.0F),
				PartPose.offset(0.0F, HEAD_Y, -5.0F));   // 10 high: a higher forehead over the eyes
		// the jaw hangs from the back of the head: opening it shows the dark mouth with its teeth
		head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(v.wideHead ? 160 : 90, v.wideHead ? 64 : 28).addBox(-jawHalf, 0.0F, -8.0F, 2 * jawHalf, 3.0F, 8.0F),
				PartPose.offset(0.0F, 0.0F, -0.5F));
		for (int side = -1; side <= 1; side += 2) {
			String name = side < 0 ? "right" : "left";
			// horns: a bone block on the side of the head, the horn hanging down from it past the jaw; 12-20 (3rd round) Lonzi's
			// picture: further out from the head (the bone block sticks out of the side, the horn hangs a gap away from the cheek)
			// 12-21 Lonzi: the horns grow out of the head and both parts are one piece (they stood off the head and bent away)
			head.addOrReplaceChild(name + "_horn_top", mirror(CubeListBuilder.create().texOffs(48, 28), side).addBox(-2.0F, -2.0F, -2.5F, 4.0F, 4.0F, 5.0F),
					PartPose.offset(side * (6.8F + hornOut), -7.5F, -5.0F));
			head.addOrReplaceChild(name + "_horn", mirror(CubeListBuilder.create().texOffs(66, 28), side).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 10.0F, 4.0F),
					PartPose.offsetAndRotation(side * (8.8F + hornOut), -6.0F, -5.0F, -0.08F, 0.0F, 0.0F));
			// dark sculk pillars on the back
			body.addOrReplaceChild(name + "_pillar", mirror(CubeListBuilder.create().texOffs(138, 0), side).addBox(-2.5F, -10.0F, -2.5F, 5.0F, 13.0F, 5.0F),
					PartPose.offsetAndRotation(side * v.pillarX, -17.0F, 3.0F, -0.2F, 0.0F, side * 0.08F));
			// stone shoulders with soul fire on top: a tall core and four tongues around it (each flickers on its own)
			PartDefinition shoulder = body.addOrReplaceChild(name + "_shoulder",
					mirror(CubeListBuilder.create().texOffs(158, 0), side).addBox(-4.5F, -4.5F, -4.5F, 9.0F, 9.0F, 9.0F),
					PartPose.offset(side * v.shoulderX, -13.5F, -1.0F));
			shoulder.addOrReplaceChild(name + "_flame_core", CubeListBuilder.create().texOffs(194, 0).addBox(-2.5F, -10.0F, -2.5F, 5.0F, 10.0F, 5.0F),
					PartPose.offset(0.0F, -4.5F, 0.0F));
			for (int t = 0; t < TONGUES; t++) {
				float[] at = TONGUE_AT[t];
				shoulder.addOrReplaceChild(name + "_flame" + t, CubeListBuilder.create().texOffs(214, 0).addBox(-2.0F, -at[2], -2.0F, 4.0F, at[2], 4.0F),
						PartPose.offset(at[0], -4.5F, at[1]));
			}
			root.addOrReplaceChild(name + "_leg", mirror(CubeListBuilder.create().texOffs(110, 0), side).addBox(-3.5F, 0.0F, -3.5F, 7.0F, 8.0F, 7.0F),
					PartPose.offset(side * v.legX, LEG_Y, 0.0F));
			PartDefinition fist = root.addOrReplaceChild(name + "_fist",
					mirror(CubeListBuilder.create().texOffs(0, 28), side).addBox(-6.0F, -4.5F, -6.0F, 12.0F, 9.0F, 12.0F),
					PartPose.offset(side * v.fistX, v.fistY, v.fistZ));
			if (v.arms) {   // Tyrant 2 / 3: a sculk forearm from the fist up into the shoulder (moves with the fist; UV = the pillar's)
				fist.addOrReplaceChild(name + "_forearm", mirror(CubeListBuilder.create().texOffs(138, 0), side).addBox(-2.5F, -10.5F, -2.5F, 5.0F, 10.5F, 5.0F),
						PartPose.offset(side * (v.shoulderX - v.fistX), -4.5F, 0.0F));
			}
			for (int c = 0; c < 3; c++) {   // three bone claws hanging under the front of the fist
				fist.addOrReplaceChild(name + "_claw" + c, CubeListBuilder.create().texOffs(82, 28).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F),
						PartPose.offsetAndRotation((c - 1) * 4.0F, 4.5F, -3.5F, 0.25F, 0.0F, 0.0F));
			}
		}
		return LayerDefinition.create(mesh, 256, 128);
	}

	private static CubeListBuilder mirror(final CubeListBuilder cubes, final int side) {
		return side < 0 ? cubes.mirror() : cubes;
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
		this.jaw.xRot = 0.05F;

		// breathing (12-20 Lonzi): both fists rise and fall together, the body sinks a little as they rise and the chest swells
		float breath = Mth.sin(t * 0.09F);
		this.body.y = BODY_Y + breath * 0.7F;
		this.body.xScale = 1.0F + breath * 0.015F;
		this.body.zScale = 1.0F + breath * 0.02F;
		this.jaw.xRot += (breath + 1.0F) * 0.04F;
		float lift = this.variant.arms ? 0.0F : breath * 1.5F;   // fists on the ground stay down
		setFist(this.leftFist, FIST_X, FIST_Y - lift, FIST_Z, 0.0F);
		setFist(this.rightFist, -FIST_X, FIST_Y - lift, FIST_Z, 0.0F);
		flicker(t, state.awake ? 1.0F : 0.0F);

		float a = state.actionTime;
		// kneeling: 1 asleep, going to 0 over the first WAKE_STAND_TICKS of the wake-up
		float kneel = !state.awake ? 1.0F : state.action == SculkTyrant.WAKE ? 1.0F - ease(a / SculkTyrant.WAKE_STAND_TICKS) : 0.0F;
		if (kneel > 0.0F) {
			this.body.xRot = Mth.lerp(kneel, this.body.xRot, 0.55F);
			this.body.y = Mth.lerp(kneel, this.body.y, BODY_Y + 3.0F);
			this.head.xRot = Mth.lerp(kneel, this.head.xRot, 0.6F);
			this.leftLeg.xRot = Mth.lerp(kneel, this.leftLeg.xRot, -0.35F);
			this.rightLeg.xRot = Mth.lerp(kneel, this.rightLeg.xRot, -0.35F);
			setFist(this.leftFist, Mth.lerp(kneel, this.leftFist.x, FIST_X - 3.0F), Mth.lerp(kneel, this.leftFist.y, FIST_FLOOR),
					Mth.lerp(kneel, this.leftFist.z, -9.0F), 0.0F);
			setFist(this.rightFist, Mth.lerp(kneel, this.rightFist.x, -FIST_X + 3.0F), Mth.lerp(kneel, this.rightFist.y, FIST_FLOOR),
					Mth.lerp(kneel, this.rightFist.z, -9.0F), 0.0F);
		}
		if (!state.awake) {
			return;
		}
		switch (state.action) {
			case SculkTyrant.WAKE -> {
				// standing up, then the first thing it does: a roar, head back and jaw wide open
				float roar = a < SculkTyrant.WAKE_STAND_TICKS ? 0.0F : roarCurve(a - SculkTyrant.WAKE_STAND_TICKS, SculkTyrant.WAKE_TICKS - SculkTyrant.WAKE_STAND_TICKS);
				roarPose(roar, t);
			}
			case SculkTyrant.ROAR -> roarPose(roarCurve(a, SculkTyrant.ROAR_TICKS), t);
			case SculkTyrant.SLAM -> {
				float hit = SculkTyrant.SLAM_HIT_TICK;
				if (a < hit) {
					// up over the head and together
					float up = ease(a / hit);
					setFist(this.leftFist, Mth.lerp(up, FIST_X, 8.0F), Mth.lerp(up, FIST_Y, -32.0F), Mth.lerp(up, FIST_Z, 0.0F), -up * 0.6F);
					setFist(this.rightFist, Mth.lerp(up, -FIST_X, -8.0F), Mth.lerp(up, FIST_Y, -32.0F), Mth.lerp(up, FIST_Z, 0.0F), -up * 0.6F);
					this.body.xRot = 0.22F - up * 0.35F;
					this.jaw.xRot = 0.05F + up * 0.35F;
				} else {
					// down in front, then slowly back
					float down = Math.min(1.0F, (a - hit) / 3.0F);
					float back = Math.max(0.0F, (a - hit - 6.0F) / (SculkTyrant.SLAM_TICKS - hit - 6.0F));
					float y = Mth.lerp(back, Mth.lerp(down, -32.0F, FIST_FLOOR), FIST_Y);
					float z = Mth.lerp(back, Mth.lerp(down, 0.0F, -22.0F), FIST_Z);
					setFist(this.leftFist, Mth.lerp(back, 7.0F, FIST_X), y, z, 0.0F);
					setFist(this.rightFist, Mth.lerp(back, -7.0F, -FIST_X), y, z, 0.0F);
					this.body.xRot = 0.22F + (1.0F - back) * 0.45F;
				}
			}
			case SculkTyrant.CAST -> {
				// right fist pulled back, then thrown forward (the fireball comes out of it)
				float fire = SculkTyrant.CAST_FIRE_TICK;
				float z = a < fire ? Mth.lerp(ease(a / fire), FIST_Z, 8.0F) : Mth.lerp(Math.min(1.0F, (a - fire) / 2.0F), 8.0F, -20.0F);
				setFist(this.rightFist, this.variant.arms ? -FIST_X : -13.0F, -4.0F, z, 0.0F);
			}
			case SculkTyrant.PUNCH -> {
				float hit = SculkTyrant.PUNCH_HIT_TICK;
				float z = a < hit ? Mth.lerp(ease(a / hit), FIST_Z, 5.0F) : Mth.lerp(Math.min(1.0F, (a - hit) / 2.0F), 5.0F, -20.0F);
				float x = this.variant.arms ? FIST_X : 11.0F;   // arms from the shoulders punch straight from there
				if (state.punchLeft) {
					setFist(this.leftFist, x, -2.0F, z, 0.0F);
				} else {
					setFist(this.rightFist, -x, -2.0F, z, 0.0F);
				}
			}
			default -> {
			}
		}
	}

	// 0 -> 1 quickly, held, then back to 0 at the end (how wide the roar is at time a of length ticks).
	public static float roarCurve(final float a, final float length) {
		return Math.max(0.0F, Math.min(ease(a / 6.0F), ease((length - a) / 8.0F)));
	}

	// Head thrown back, jaw wide open, fists spread out to the sides, the whole body shaking a little.
	private void roarPose(final float k, final float t) {
		if (k <= 0.0F) {
			return;
		}
		this.head.xRot = Mth.lerp(k, this.head.xRot, -0.55F);
		this.head.zRot = Mth.sin(t * 2.4F) * 0.05F * k;
		this.jaw.xRot = Mth.lerp(k, this.jaw.xRot, 0.95F);
		this.body.xRot = Mth.lerp(k, this.body.xRot, -0.05F);
		this.body.zRot += Mth.sin(t * 2.1F) * 0.025F * k;
		setFist(this.leftFist, Mth.lerp(k, this.leftFist.x, FIST_X + 7.0F), Mth.lerp(k, this.leftFist.y, -6.0F), Mth.lerp(k, this.leftFist.z, 2.0F), 0.0F);
		setFist(this.rightFist, Mth.lerp(k, this.rightFist.x, -FIST_X - 7.0F), Mth.lerp(k, this.rightFist.y, -6.0F), Mth.lerp(k, this.rightFist.z, 2.0F), 0.0F);
	}

	// Soul fire (12-20 Lonzi: "ten oheň vieš animovať?"): every tongue stretches and shrinks and sways on its own; asleep only
	// a low smoulder.
	private void flicker(final float t, final float awake) {
		for (int i = 0; i < this.flames.length; i++) {
			ModelPart flame = this.flames[i];
			float phase = i * 1.7F;
			float stretch = 0.75F + 0.25F * Mth.sin(t * 0.55F + phase) + 0.12F * Mth.sin(t * 1.37F + phase * 2.3F);
			flame.yScale = Mth.lerp(awake, 0.25F, stretch);
			float width = 1.0F - 0.12F * Mth.sin(t * 0.9F + phase);
			flame.xScale = width;
			flame.zScale = width;
			flame.xRot = Mth.sin(t * 0.33F + phase) * 0.12F * awake;
			flame.zRot = Mth.cos(t * 0.41F + phase) * 0.12F * awake;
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
