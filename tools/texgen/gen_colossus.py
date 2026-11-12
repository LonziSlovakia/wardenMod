# Generates the Sculk Colossus (preview of a new boss model): the Java model with auto-packed UVs and both textures.
# Change the shape in PARTS, then run: python3 tools/texgen/gen_colossus.py   (UVs and paint follow automatically)
import os
import random

from png import get, new_image, put, write_png

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
JAVA_OUT = os.path.join(ROOT, "src/client/java/sk/kormos/wardenway/client/entity/SculkColossusModel.java")
TEX_OUT = os.path.join(ROOT, "src/main/resources/assets/wardenheart/textures/entity")
TEX_SIZE = 512


# One part: name, parent ("" = root), pivot, rotation, boxes [(x, y, z, w, h, d, material, decor)].
def part(name, parent, pivot, rotation, boxes):
    return {"name": name, "parent": parent, "pivot": pivot, "rot": rotation, "boxes": boxes}


# Left and right copies of a part chain: mirrors x of pivots/boxes and flips y/z rotation.
def mirrored(parts):
    out = []
    for p in parts:
        for side, sign in (("left", 1), ("right", -1)):
            boxes = [((x if sign == 1 else -x - w), y, z, w, h, d, m, decor) for x, y, z, w, h, d, m, decor in p["boxes"]]
            px, py, pz = p["pivot"]
            rx, ry, rz = p["rot"]
            parent = p["parent"].replace("$", side)
            out.append(part(p["name"].replace("$", side), parent, (px * sign, py, pz), (rx, ry * sign, rz * sign), boxes))
    return out


PARTS = [
    part("hips", "", (0, 2, 0), (0, 0, 0), [(-10, -5, -7, 20, 9, 14, "sculk", None)]),
    part("torso", "hips", (0, -4, 2), (0.34, 0, 0), [
        (-15, -26, -11, 30, 26, 22, "sculk", "ribs"),
        (-11, -33, -8, 22, 8, 18, "sculk", None),
    ]),
    # The heart: two lobes, a body and a tip, sitting in the open chest behind three pairs of real ribs.
    part("heart", "torso", (0, -14, -12.5), (0, 0, 0), [
        (-5, -3, -2, 10, 6, 4, "glow", None),
        (-6, -7, -2, 5, 5, 4, "glow", None),
        (1, -7, -2, 5, 5, 4, "glow", None),
        (-3, 3, -2, 6, 3, 4, "glow", None),
        (-1, 6, -1, 2, 2, 2, "glow", None),
    ]),
    part("spine_a", "torso", (-7, -32, 6), (0.5, 0, -0.2), [(-2, -11, -2, 4, 11, 4, "bone", None)]),
    part("spine_b", "torso", (0, -33, 5), (0.45, 0, 0), [(-2, -15, -2, 4, 15, 4, "bone", None)]),
    part("spine_c", "torso", (7, -32, 6), (0.5, 0, 0.2), [(-2, -11, -2, 4, 11, 4, "bone", None)]),
    part("head", "torso", (0, -30, -8), (-0.3, 0, 0), [
        (-9, -12, -14, 18, 12, 16, "sculk", "face"),
        (-10, -13, -15, 20, 3, 6, "dark", None),
    ]),
    part("jaw", "head", (0, -1, -1), (0.16, 0, 0), [
        (-7, 0, -12, 14, 4, 12, "bone", None),
        (-6, -3, -12, 2, 3, 1, "bone", None), (-3, -2, -12, 2, 2, 1, "bone", None), (0, -3, -12, 2, 3, 1, "bone", None), (4, -4, -12, 2, 4, 1, "bone", None),
    ]),
]
# Irregular bits so it doesn't read as a stack of plain boxes (like the Warden's tendrils or the Creaking's
# branches): lumps of sculk at odd angles, bone plates and spurs, single teeth, flat cut-out tendrils.
# These are NOT mirrored on purpose - the two sides differ.
PARTS += [
    part("back_hump", "torso", (0, -20, 10), (0.12, 0.06, 0.05), [(-10, -10, 0, 19, 20, 6, "sculk", None)]),
    part("hump_plate_a", "back_hump", (-4, -8, 6), (0.35, 0, -0.1), [(-3, -6, 0, 6, 10, 2, "bone", None)]),
    part("hump_plate_b", "back_hump", (4, 0, 6), (0.3, 0, 0.14), [(-3, -5, 0, 6, 9, 2, "bone", None)]),
    part("hump_plate_c", "back_hump", (-1, 7, 6), (0.25, 0, -0.05), [(-2, -3, 0, 5, 7, 2, "bone", None)]),
    part("shoulder_growth", "torso", (14, -30, -2), (0.1, 0.25, 0.28), [(-4, -6, -5, 10, 7, 11, "sculk", None), (-1, -9, -2, 5, 4, 5, "dark", None)]),
    part("side_growth", "torso", (-16, -10, -2), (0.12, -0.1, -0.2), [(-3, -5, -5, 5, 10, 9, "sculk", None)]),
    part("belly_plate", "torso", (0, -3, -11.5), (0.1, 0, 0.04), [(-8, -3, -2, 15, 6, 3, "dark", None)]),
    part("chest_growth", "torso", (-9, -27, -11), (0, 0, 0.18), [(-3, -2, -2, 7, 5, 3, "sculk", None)]),
    part("back_tendrils", "torso", (2, -31, 9), (-0.5, 0.2, 0.1), [(-9, -20, 0, 18, 20, 0, "tendril", None)]),
    part("left_tendril", "torso", (16, -29, 2), (0.1, -0.5, 0.5), [(-6, -18, 0, 12, 18, 0, "tendril", None)]),
    part("right_tendril", "torso", (-15, -27, 3), (0.15, 0.6, -0.65), [(-5, -14, 0, 10, 14, 0, "tendril", None)]),
    part("hip_veins", "hips", (0, 3, -7.2), (-0.08, 0, 0), [(-9, 0, 0, 18, 11, 0, "tendril", None)]),
    part("crest", "head", (-1, -12, -6), (0.05, 0, 0.12), [(-2, -4, -7, 5, 4, 13, "sculk", None), (-1, -6, -3, 3, 3, 6, "bone", None)]),
    part("brow_growth", "head", (6, -11, -13), (0.1, 0.2, 0.15), [(-2, -2, -2, 6, 4, 4, "sculk", None)]),
    part("cheek_plate", "head", (-9, -5, -8), (0, 0.12, -0.1), [(-1, -3, -4, 2, 6, 9, "bone", None)]),
    part("upper_teeth", "head", (0, 0, -13), (0, 0, 0), [
        (-7, 0, 0, 2, 3, 1, "bone", None), (-4, 0, 0, 2, 4, 1, "bone", None), (-1, 0, 0, 2, 3, 1, "bone", None),
        (2, 0, 0, 2, 4, 1, "bone", None), (5, 0, 0, 2, 2, 1, "bone", None)]),
]

PARTS += mirrored([
    part("$_pauldron", "$_arm", (2, -5, 0), (0.1, 0.15, -0.22), [(-6, -4, -6, 11, 5, 12, "dark", None), (1, -8, -1, 3, 5, 3, "bone", None)]),
    part("$_arm_growth", "$_arm", (5, 8, 1), (0.2, 0, -0.12), [(-1, -3, -4, 4, 8, 7, "sculk", None)]),
    part("$_blade", "$_forearm", (5, 3, 1), (0.08, 0, -0.1), [(0, 0, -2, 2, 13, 5, "bone", None)]),
    part("$_elbow_spur", "$_forearm", (0, 1, 5), (0.7, 0, 0), [(-1, -1, 0, 2, 2, 8, "bone", None)]),
    part("$_knee_plate", "$_leg", (0, 8, -6), (-0.25, 0, 0), [(-3, -2, -2, 6, 5, 3, "bone", None)]),
    part("$_thigh_growth", "$_leg", (4, 3, 2), (0, 0.2, -0.15), [(0, -2, -3, 4, 7, 6, "sculk", None)]),
    part("$_heel_spur", "$_shin", (0, 5, 5), (0.6, 0, 0), [(-1, -1, 0, 2, 2, 6, "bone", None)]),
    part("$_toes", "$_shin", (0, 8, -8), (0, 0, 0), [(-5, 0, -3, 3, 2, 4, "bone", None), (-1, 0, -4, 3, 2, 5, "bone", None), (3, 0, -3, 3, 2, 4, "bone", None)]),
])

PARTS += mirrored([
    part("$_rib_a", "torso", (8, -21, -13), (0, 0.25, 0.12), [(-1, -1, -2, 9, 2, 2, "bone", None)]),
    part("$_rib_b", "torso", (8, -15, -13.5), (0, 0.25, 0), [(-1, -1, -2, 9, 2, 2, "bone", None)]),
    part("$_rib_c", "torso", (8, -9, -13), (0, 0.25, -0.12), [(-1, -1, -2, 8, 2, 2, "bone", None)]),
    part("$_horn_a", "head", (9, -10, -5), (0, 0, -0.5), [(0, -3, -3, 8, 6, 6, "bone", None)]),
    part("$_horn_b", "$_horn_a", (7, 0, 0), (0, 0, 0.75), [(-2, -10, -2, 5, 10, 5, "bone", None)]),
    part("$_horn_c", "$_horn_b", (0, -10, 0), (0, 0, 0.32), [(-1, -10, -2, 4, 10, 4, "bone", None)]),
    part("$_horn_d", "$_horn_c", (0, -10, 0), (0, 0, -0.38), [(0, -9, -1, 2, 9, 2, "bone", None)]),
    part("$_arm", "torso", (20, -22, -3), (-0.32, 0, -0.12), [
        (-7, -5, -7, 14, 10, 14, "sculk", None),
        (-5, 3, -5, 10, 18, 10, "sculk", None),
    ]),
    part("$_forearm", "$_arm", (0, 21, 0), (-0.55, 0, 0), [
        (-5, 0, -5, 10, 18, 10, "sculk", None),
        (-5, 18, -5, 10, 3, 10, "dark", None),
        (-4, 21, -4, 2, 9, 2, "bone", None),
        (-1, 21, -4, 2, 11, 2, "bone", None),
        (2, 21, -4, 2, 9, 2, "bone", None),
    ]),
    part("$_leg", "", (8, 4, 0), (0, 0, 0), [(-6, 0, -6, 12, 10, 12, "sculk", None)]),
    part("$_shin", "$_leg", (0, 10, 0), (0, 0, 0), [
        (-5, 0, -5, 10, 8, 10, "sculk", None),
        (-6, 8, -8, 12, 2, 14, "dark", None),
    ]),
])

# One horn is broken: its last segment is gone and the one before it is a stump.
PARTS = [p for p in PARTS if p["name"] != "right_horn_d"]
for p in PARTS:
    if p["name"] == "right_horn_c":
        p["boxes"] = [(-1, -5, -2, 4, 5, 4, "bone", None)]

PALETTE = {
    "dark": [(10, 14, 20), (14, 20, 28), (8, 11, 16)],
    "sculk": [(9, 34, 42), (13, 50, 60), (7, 26, 34), (16, 62, 72)],
    "bone": [(226, 217, 188), (206, 196, 164), (178, 168, 138), (238, 231, 207)],
    "glow": [(120, 250, 255), (70, 232, 244), (41, 223, 235)],
    "tendril": [(12, 60, 70), (16, 78, 88)],
}
GLOW = (92, 240, 250, 255)
SPECK_CHANCE = 0.06


# Assigns each box a free rectangle of the texture, row by row.
def pack_uvs(parts):
    boxes = [box for p in parts for box in p["boxes"]]
    order = sorted(range(len(boxes)), key=lambda i: -(boxes[i][5] + boxes[i][4]))
    uvs, x, y, row = {}, 0, 0, 0
    for i in order:
        _, _, _, w, h, d, _, _ = boxes[i]
        cw, ch = 2 * (w + d), d + h
        if x + cw > TEX_SIZE:
            x, y, row = 0, y + row, 0
        uvs[id(boxes[i])] = (x, y)
        x += cw
        row = max(row, ch)
    assert y + row <= TEX_SIZE, "texture too small"
    return uvs


# The six faces of a box in its texture rectangle: (x, y, width, height).
def box_faces(u, v, w, h, d):
    return [(u + d, v, w, d), (u + d + w, v, w, d), (u, v + d, d, h), (u + d, v + d, w, h), (u + d + w, v + d, d, h), (u + 2 * d + w, v + d, w, h)]


# Paints one box into the color and glow textures; the front face may get a decor.
def paint_box(img, glow, rnd, box, uv):
    _, _, _, w, h, d, material, decor = box
    u, v = uv
    if material == "tendril":
        paint_tendrils(img, glow, rnd, u, v, w, h)
        return
    for py in range(v, v + d + h):
        for px in range(u, u + 2 * (w + d)):
            shade = 1.0 - 0.28 * (py - v) / max(1, d + h - 1)
            base = rnd.choice(PALETTE[material])
            put(img, px, py, (int(base[0] * shade), int(base[1] * shade), int(base[2] * shade), 255))
            if material == "glow" and (px + 2 * py) % 5 == 0:
                put(img, px, py, (20, 120, 140, 255))  # darker veins across the heart
                put(glow, px, py, (30, 150, 170, 255))
            elif material == "glow" or (material == "sculk" and rnd.random() < SPECK_CHANCE):
                put(glow, px, py, GLOW)
                if material == "sculk":
                    put(img, px, py, (41, 223, 235, 255))
    for fx, fy, fw, fh in box_faces(u, v, w, h, d):
        if material != "glow":
            darken_rim(img, fx, fy, fw, fh)
        if material == "sculk" and fw * fh >= 60:
            for _ in range(max(1, fw * fh // 150)):
                paint_vein(img, glow, rnd, fx, fy, fw, fh)
    if decor == "ribs":
        paint_ribs(img, glow, u + d, v + d, w, h)
    elif decor == "face":
        paint_face(img, glow, u + d, v + d, w, h)


# A darker one-pixel rim on every face: edges read as edges instead of one flat slab.
def darken_rim(img, fx, fy, fw, fh):
    if fw < 3 or fh < 3:
        return
    for y in range(fy, fy + fh):
        for x in range(fx, fx + fw):
            if x in (fx, fx + fw - 1) or y in (fy, fy + fh - 1):
                r, g, b, a = get(img, x, y)
                put(img, x, y, (int(r * 0.7), int(g * 0.7), int(b * 0.7), a))


# A crooked glowing crack wandering across a face.
def paint_vein(img, glow, rnd, fx, fy, fw, fh):
    x, y = fx + rnd.randrange(fw), fy + rnd.randrange(fh)
    dx, dy = rnd.choice((-1, 1)), rnd.choice((-1, 0, 1))
    for _ in range(rnd.randint(4, max(5, (fw + fh) // 3))):
        if not (fx < x < fx + fw - 1 and fy < y < fy + fh - 1):
            break
        put(img, x, y, (30, 170, 185, 255))
        put(glow, x, y, (40, 190, 205, 255))
        if rnd.random() < 0.45:
            dy = rnd.choice((-1, 0, 1))
        x, y = x + (dx if rnd.random() < 0.8 else 0), y + dy


# A flat plane cut into branching tendrils (everything else stays transparent), glowing at the tips.
# The plane's two sides share the drawing, mirrored.
def paint_tendrils(img, glow, rnd, u, v, w, h):
    cells = {}
    for stem in range(max(2, w // 4)):
        x = rnd.uniform(1, w - 2)
        for y in range(h - 1, -1, -1):
            cells[(int(x), y)] = y
            if y < h - 2:
                cells[(min(w - 1, int(x) + 1), y)] = y
            x = min(w - 2, max(1, x + rnd.uniform(-0.9, 0.9)))
            if rnd.random() < 0.12 and y > 3:   # a side twig
                tx, ty = x, y
                for _ in range(rnd.randint(2, 5)):
                    tx, ty = tx + rnd.choice((-1, 1)), ty - 1
                    if 0 <= tx < w and ty >= 0:
                        cells[(int(tx), ty)] = ty
            if rnd.random() < 0.06:
                break
    for (x, y), _ in cells.items():
        tip = (x, y - 1) not in cells and (x - 1, y - 1) not in cells and (x + 1, y - 1) not in cells
        color = (120, 250, 255, 255) if tip else (*rnd.choice(PALETTE["tendril"]), 255)
        for px in (u + x, u + 2 * w - 1 - x):
            put(img, px, v + y, color)
            if tip:
                put(glow, px, v + y, GLOW)


# Rib bones over a dark cavity, with a thin glowing seam between them.
def paint_ribs(img, glow, fx, fy, w, h):
    for y in range(4, h - 3):
        for x in range(4, w - 4):
            put(img, fx + x, fy + y, (6, 10, 14, 255))
    for row in range(6, h - 4, 4):
        for x in range(3, w - 3):
            if abs(x - w // 2) > 1:
                put(img, fx + x, fy + row, (226, 217, 188, 255))
                put(img, fx + x, fy + row + 1, (178, 168, 138, 255))
        for x in range(5, w - 5):
            put(img, fx + x, fy + row + 2, (41, 223, 235, 255))
            put(glow, fx + x, fy + row + 2, GLOW)


# Sunken dark sockets with glowing slit eyes.
def paint_face(img, glow, fx, fy, w, h):
    for side in (2, w - 8):
        for y in range(3, 9):
            for x in range(side, side + 6):
                put(img, fx + x, fy + y, (5, 7, 10, 255))
        for x in range(side + 1, side + 5):
            for y in (5, 6):
                put(img, fx + x, fy + y, (130, 252, 255, 255))
                put(glow, fx + x, fy + y, (150, 255, 255, 255))


def fmt(value):
    return f"{float(value)}F"


# The Java source: the mesh comes from PARTS, setupAnim is written by hand below.
def java_model(parts, uvs):
    lines = []
    for p in parts:
        builder = "CubeListBuilder.create()"
        for box in p["boxes"]:
            x, y, z, w, h, d, _, _ = box
            u, v = uvs[id(box)]
            builder += f".texOffs({u}, {v}).addBox({fmt(x)}, {fmt(y)}, {fmt(z)}, {fmt(w)}, {fmt(h)}, {fmt(d)})"
        px, py, pz = p["pivot"]
        rx, ry, rz = p["rot"]
        pose = f"PartPose.offsetAndRotation({fmt(px)}, {fmt(py)}, {fmt(pz)}, {fmt(rx)}, {fmt(ry)}, {fmt(rz)})"
        lines.append(f'\t\tPartDefinition {var(p["name"])} = {var(p["parent"]) if p["parent"] else "root"}.addOrReplaceChild("{p["name"]}", {builder}, {pose});')
    return JAVA_TEMPLATE.replace("@@MESH@@", "\n".join(lines)).replace("@@SIZE@@", str(TEX_SIZE))


def var(name):
    head, *rest = name.split("_")
    return head + "".join(r.capitalize() for r in rest) + "Part"


JAVA_TEMPLATE = """package sk.kormos.wardenway.client.entity;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

import sk.kormos.wardenway.WardenHeart;
import sk.kormos.wardenway.entity.SculkColossus;

/** GENERATED by tools/texgen/gen_colossus.py - change the shape and the animations there, not here. */
public class SculkColossusModel extends EntityModel<SculkColossusRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(WardenHeart.id("sculk_colossus"), "main");

	private final ModelPart hips;
	private final ModelPart torso;
	private final ModelPart heart;
	private final ModelPart head;
	private final ModelPart jaw;
	private final ModelPart leftArm;
	private final ModelPart rightArm;
	private final ModelPart leftForearm;
	private final ModelPart rightForearm;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;
	private final ModelPart leftShin;
	private final ModelPart rightShin;

	public SculkColossusModel(final ModelPart root) {
		super(root);
		this.hips = root.getChild("hips");
		this.torso = this.hips.getChild("torso");
		this.heart = this.torso.getChild("heart");
		this.head = this.torso.getChild("head");
		this.jaw = this.head.getChild("jaw");
		this.leftArm = this.torso.getChild("left_arm");
		this.rightArm = this.torso.getChild("right_arm");
		this.leftForearm = this.leftArm.getChild("left_forearm");
		this.rightForearm = this.rightArm.getChild("right_forearm");
		this.leftLeg = root.getChild("left_leg");
		this.rightLeg = root.getChild("right_leg");
		this.leftShin = this.leftLeg.getChild("left_shin");
		this.rightShin = this.rightLeg.getChild("right_shin");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
@@MESH@@
		return LayerDefinition.create(mesh, @@SIZE@@, @@SIZE@@);
	}

	@Override
	public void setupAnim(final SculkColossusRenderState state) {
		super.setupAnim(state);
		float age = state.ageInTicks;
		float breath = Mth.sin(age * 0.05F);
		this.torso.xRot += breath * 0.025F;
		this.head.yRot = Mth.clamp(state.yRot, -80.0F, 80.0F) * Mth.DEG_TO_RAD;
		this.head.xRot += Mth.clamp(state.xRot, -35.0F, 35.0F) * Mth.DEG_TO_RAD;
		this.jaw.xRot += (breath + 1.0F) * 0.05F;
		this.leftArm.zRot += breath * 0.04F;
		this.rightArm.zRot -= breath * 0.04F;
		walk(state.walkAnimationPos, state.walkAnimationSpeed);
		// The head looks around on its own while it stands idle, and sways a little with every step.
		if (state.action == SculkColossus.IDLE && state.walkAnimationSpeed < 0.05F) {
			this.head.yRot += Mth.sin(age * 0.035F) * 0.28F;
			this.head.xRot += Mth.sin(age * 0.021F + 1.3F) * 0.06F;
		}
		this.head.yRot += Mth.cos(state.walkAnimationPos * 0.45F) * 0.09F * state.walkAnimationSpeed;

		float heartSize = 1.0F + Math.max(0.0F, Mth.sin(age * 0.22F)) * 0.22F; // resting heartbeat
		float t = state.actionTime;
		switch (state.action) {
			case SculkColossus.ROAR -> roar(t);
			case SculkColossus.SLAM -> slam(t);
			case SculkColossus.PULL -> heartSize = pull(t);
			case SculkColossus.BEAM -> heartSize = beam(t);
			case SculkColossus.CHARGE -> charge(t);
			case SculkColossus.DAZED -> dazed(t, age);
			case SculkColossus.SHRIEK -> shriek(t);
			default -> {
			}
		}
		this.heart.xScale = heartSize;
		this.heart.yScale = heartSize;
		this.heart.zScale = heartSize;
	}

	// 0 before start, 1 after end, eased in between.
	private static float ramp(final float t, final float start, final float end) {
		float x = Mth.clamp((t - start) / (end - start), 0.0F, 1.0F);
		return x * x * (3.0F - 2.0F * x);
	}

	// Heavy, swaying steps: the whole upper body rolls from side to side, the knees bend on the lifted leg.
	private void walk(final float position, final float speed) {
		float stride = Mth.cos(position * 0.45F);
		this.leftLeg.xRot = stride * 0.75F * speed;
		this.rightLeg.xRot = -stride * 0.75F * speed;
		this.leftShin.xRot = Math.max(0.0F, -stride) * 0.6F * speed;
		this.rightShin.xRot = Math.max(0.0F, stride) * 0.6F * speed;
		this.torso.zRot = stride * 0.07F * speed;
		this.hips.yRot = stride * 0.1F * speed;
		this.leftArm.xRot -= stride * 0.45F * speed;
		this.rightArm.xRot += stride * 0.45F * speed;
	}

	// v1.5.1: the long shriek at 40 % health - face to the sky, jaw open, both arms thrown up over the head.
	private void shriek(final float t) {
		float k = ramp(t, 0.0F, 14.0F) * (1.0F - ramp(t, 46.0F, SculkColossus.SHRIEK_TICKS));
		this.head.xRot -= 1.0F * k;
		this.jaw.xRot += 1.0F * k;
		this.torso.xRot -= 0.3F * k;
		this.leftArm.xRot -= 2.7F * k;
		this.rightArm.xRot -= 2.7F * k;
		this.leftArm.zRot -= 0.25F * k;
		this.rightArm.zRot += 0.25F * k;
		this.head.zRot = Mth.sin(t * 3.0F) * 0.05F * k;
	}

	// Head thrown back, jaw wide open, arms spread, the head trembling.
	private void roar(final float t) {
		float k = ramp(t, 0.0F, 8.0F) * (1.0F - ramp(t, 34.0F, SculkColossus.ROAR_TICKS));
		this.head.xRot -= 0.55F * k;
		this.head.zRot = Mth.sin(t * 2.2F) * 0.06F * k;
		this.jaw.xRot += 0.9F * k;
		this.torso.xRot -= 0.22F * k;
		this.leftArm.zRot -= 0.7F * k;
		this.rightArm.zRot += 0.7F * k;
		this.leftArm.xRot += 0.3F * k;
		this.rightArm.xRot += 0.3F * k;
	}

	// Both arms raised overhead, then brought down hard.
	private void slam(final float t) {
		float raised = ramp(t, 0.0F, 5.0F) * (1.0F - ramp(t, 5.0F, SculkColossus.SLAM_HIT_TICK));
		float down = ramp(t, 5.0F, SculkColossus.SLAM_HIT_TICK) * (1.0F - ramp(t, 12.0F, SculkColossus.SLAM_TICKS));
		float arms = -2.3F * raised + 0.35F * down;
		this.leftArm.xRot += arms;
		this.rightArm.xRot += arms;
		this.leftForearm.xRot += 0.4F * raised;
		this.rightForearm.xRot += 0.4F * raised;
		this.torso.xRot += -0.25F * raised + 0.35F * down;
	}

	// Hunched over, arms drawn to the chest, the heart pounding harder and harder. Returns the heart's size.
	private float pull(final float t) {
		float k = ramp(t, 0.0F, 8.0F) * (1.0F - ramp(t, 27.0F, SculkColossus.PULL_TICKS));
		this.torso.xRot += 0.2F * k;
		this.leftArm.xRot -= 0.9F * k;
		this.rightArm.xRot -= 0.9F * k;
		this.leftArm.zRot += 0.35F * k;
		this.rightArm.zRot -= 0.35F * k;
		this.leftForearm.xRot -= 0.6F * k;
		this.rightForearm.xRot -= 0.6F * k;
		return 1.0F + Math.max(0.0F, Mth.sin(t * 0.8F)) * (0.5F + 0.6F * ramp(t, 0.0F, SculkColossus.PULL_WAVE_TICK)) * k;
	}

	// Crouches with the jaw dropping open, then runs bent forward, arms swept back, mouth wide open.
	private void charge(final float t) {
		float open = ramp(t, 0.0F, SculkColossus.CHARGE_WINDUP_TICKS);
		this.jaw.xRot += 1.0F * open;
		this.head.xRot -= 0.25F * open;
		this.torso.xRot += 0.45F * open;
		this.leftArm.xRot += 0.9F * open;
		this.rightArm.xRot += 0.9F * open;
		this.leftArm.zRot -= 0.25F * open;
		this.rightArm.zRot += 0.25F * open;
	}

	// After the charge: slumped, jaw hanging, the head reeling in small circles.
	private void dazed(final float t, final float age) {
		float k = 1.0F - ramp(t, SculkColossus.DAZED_TICKS - 6.0F, SculkColossus.DAZED_TICKS);
		this.jaw.xRot += 0.45F * k;
		this.head.zRot = Mth.sin(age * 0.6F) * 0.18F * k;
		this.head.xRot += 0.15F * k + Mth.cos(age * 0.6F) * 0.08F * k;
		this.torso.xRot += 0.2F * k;
		this.leftArm.xRot += 0.15F * k;
		this.rightArm.xRot += 0.15F * k;
	}

	// Leans back with arms spread while the heart swells, then lunges forward as the beam fires. Returns the heart's size.
	private float beam(final float t) {
		float charge = ramp(t, 0.0F, SculkColossus.BEAM_FIRE_TICK);
		float fire = ramp(t, SculkColossus.BEAM_FIRE_TICK, SculkColossus.BEAM_FIRE_TICK + 3.0F);
		float recover = ramp(t, SculkColossus.BEAM_FIRE_TICK + 8.0F, SculkColossus.BEAM_TICKS);
		this.torso.xRot += -0.3F * charge * (1.0F - fire) + 0.25F * fire * (1.0F - recover);
		this.leftArm.zRot -= 0.9F * charge * (1.0F - recover);
		this.rightArm.zRot += 0.9F * charge * (1.0F - recover);
		this.leftArm.xRot += 0.5F * charge * (1.0F - fire);
		this.rightArm.xRot += 0.5F * charge * (1.0F - fire);
		this.jaw.xRot += 0.2F * charge + 0.8F * fire * (1.0F - recover);
		return 1.0F + 1.2F * charge * (1.0F - fire) + Mth.sin(t * 1.3F) * 0.08F * charge;
	}
}
"""


# Parents before their children, whatever order PARTS was written in (the Java code needs it that way).
def parents_first(parts):
    ordered, placed = [], {""}
    while len(ordered) < len(parts):
        ready = [p for p in parts if p["name"] not in placed and p["parent"] in placed]
        assert ready, "a part's parent doesn't exist"
        ordered += ready
        placed |= {p["name"] for p in ready}
    return ordered


def main():
    global PARTS
    PARTS = parents_first(PARTS)
    rnd = random.Random(21)
    uvs = pack_uvs(PARTS)
    img = new_image(TEX_SIZE, TEX_SIZE)
    glow = new_image(TEX_SIZE, TEX_SIZE)
    for p in PARTS:
        for box in p["boxes"]:
            paint_box(img, glow, rnd, box, uvs[id(box)])
    write_png(img, os.path.join(TEX_OUT, "sculk_colossus.png"))
    write_png(glow, os.path.join(TEX_OUT, "sculk_colossus_glow.png"))
    with open(JAVA_OUT, "w", newline="\n") as f:
        f.write(java_model(PARTS, uvs))
    print("ok", sum(len(p["boxes"]) for p in PARTS), "boxes")


if __name__ == "__main__":
    main()
