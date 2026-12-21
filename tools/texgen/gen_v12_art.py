# Generates the v1.2 art: item textures + JSON models, Double Claw (Claw + a rotated copy behind it),
# Tuff Mason and Sculk Wisp entity textures. UV boxes must match TuffMasonModel / SculkWispModel.
# Run: python3 tools/texgen/gen_v12_art.py   (tuff texture is read from the Loom-cached client jar)
import colorsys
import json
import math
import os
import random
import zipfile

import gen_double_claw
from png import get, new_image, put, read_png, write_png

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/wardenheart")
MC_JAR = os.environ.get("MC_JAR", "/mnt/c/Users/lonzi/.gradle/caches/fabric-loom/26.2/minecraft-client.jar")
DOUBLE_CLAW_ANGLE = 28.0   # degrees the back claw is turned
DOUBLE_CLAW_SHIFT = (2, -1)
DOUBLE_CLAW_SHADE = 0.72

PALETTE = {
    ".": (0, 0, 0, 0),
    "k": (9, 14, 18), "d": (15, 58, 66), "t": (20, 110, 125), "c": (41, 223, 235), "C": (170, 255, 250),
    "o": (107, 58, 38), "p": (180, 104, 77), "P": (224, 148, 111),
    "a": (90, 60, 140), "A": (170, 130, 225), "w": (235, 230, 215), "b": (190, 180, 160), "s": (120, 110, 95),
    "R": (255, 150, 210), "r": (240, 96, 176), "m": (176, 52, 128), "q": (92, 24, 70),
    "g": (88, 90, 82), "G": (125, 128, 118), "h": (58, 60, 55), "H": (36, 38, 34), "l": (166, 169, 156), "y": (214, 196, 140), "Y": (240, 228, 190), "u": (120, 100, 70),
}

# Head cover of the Tuff Mason per tier (index = tier): (main color, highlight), None = plain tuff like the body.
MASON_CAPS = [
    None,
    ((232, 186, 52), (255, 232, 130)),    # 1 breeder: gold
    ((180, 104, 77), (224, 148, 111)),    # 2 lumberjack: copper
    ((72, 216, 204), (176, 247, 240)),    # 3 farmer: diamond
    ((214, 204, 84), (244, 238, 150)),    # 4 builder: sulfur
    ((58, 52, 60), (104, 94, 108)),       # 5 miner: netherite
    ((206, 84, 134), (248, 162, 198)),    # 6 fighter: rosite (12-20)
]
PLAN_TILT = -12.0
# Plan modes in ToolModes order; the mini icon sits in the bottom right corner of the plan.
PLAN_MODES = {
    "animals": ["..oo..", ".oPPo.", "oPPPPo", ".oPPo.", "..oo..", "......"],
    "trees": [".tttt.", "tttttt", "tttttt", ".tuut.", "..uu..", "..uu.."],
    "farm": ["y.y.y.", "yyyyy.", ".yyy..", "..u...", "..u...", "..u..."],
    "build": ["GGGGGG", "GhGGhG", "GGGGGG", "hGGhGG", "GGGGGG", "GGhGGh"],
    "mine": ["CCCCC.", "...uC.", "..u.C.", ".u..C.", "u.....", "......"],
}

ICONS = {
    "builder_wand": [
        "..............aA",
        ".............aAA",
        "............aAa.",
        "...........oPa..",
        "..........opP...",
        ".........opo....",
        "........opo.....",
        ".......opo......",
        "......opo.......",
        ".....opo........",
        "....tct.........",
        "...opo..........",
        "..opo...........",
        ".opo............",
        "opo.............",
        "oo..............",
    ],
    "rosite": [
        "................",
        "................",
        "......qqqq......",
        ".....qRRrrq.....",
        "....qRwRrrrq....",
        "...qRwRRrrrrq...",
        "...qRRRrrrrmq...",
        "...qRRrrrrmmq...",
        "...qrrrrrmmmq...",
        "....qrrrmmmq....",
        ".....qrmmmq.....",
        "......qmmq......",
        ".......qq.......",
        "................",
        "................",
        "................",
    ],
    "staff": [
        "..............oo",
        ".............opo",
        "............opo.",
        "...........opo..",
        "..........opP...",
        ".........opo....",
        "........opo.....",
        ".......opo......",
        "......opo.......",
        ".....opo........",
        "....tct.........",
        "...opo..........",
        "..opo...........",
        ".opo............",
        "opo.............",
        "oo..............",
    ],
    "warden_horn": [
        "................",
        "............bw..",
        "...........bwwb.",
        "..........swwbk.",
        ".........swwbk..",
        "........swcbk...",
        ".......swtcdk...",
        "......sbctdk....",
        ".....sbbtdk.....",
        "...kssbsdk......",
        "..kdtsbskk......",
        ".kctdssk........",
        ".kCctdk.........",
        "..kcdk..........",
        "...kk...........",
        "................",
    ],
    "tuff_mason": [
        "................",
        "....HHHHHHHH....",
        "...HllllllGgH...",
        "..HllGGGGGGggH..",
        "..HgGGGGGGgggH..",
        "..HHHHHHHHHHHH..",
        "...HlGGGGGGgH...",
        "...HGCcGGCcgH...",
        "...HGccGGccgH...",
        "...HGGGHHGggH...",
        "..HHHHHHHHHHHH..",
        ".HlGHlGGGGgHGgH.",
        ".HGgHGGGGggHggH.",
        ".HHHHGGggggHHHH.",
        "....HggHHggH....",
        "....HHH..HHH....",
    ],
    "sculk_colossus_spawn_egg": [
        "................",
        "......kkkk......",
        ".....kddtdk.....",
        "....kdtddcdk....",
        "....kddcdddk....",
        "...kdtdddtddk...",
        "...kddwdddwdk...",
        "...kdcddtdddk...",
        "..kddddcddtddk..",
        "..kdtdddddcddk..",
        "..kddcdtddddtk..",
        "..kdddddcdddk...",
        "...kdtdddtdk....",
        "....kkddddk.....",
        "......kkkk......",
        "................",
    ],
    "mason_plan": [
        "................",
        "..uyyyyyyyyyyu..",
        "..yYYYYYYYYYYy..",
        "..yYddddddddYy..",
        "..yYdYYYYYYdYy..",
        "..yYdYYYYYYdYy..",
        "..yYdYYccYYdYy..",
        "..yYdYYccYYdYy..",
        "..yYdYYYYYYdYy..",
        "..yYdYYYYYYdYy..",
        "..yYddddddddYy..",
        "..yYYYYYYYYYYy..",
        "..yYYYYYYpPYYy..",
        "..uyyyyyyyyyyu..",
        "................",
        "................",
    ],
    "sculk_wisp": [
        "................",
        "................",
        ".....kkkkkk.....",
        "....kddddddk....",
        ".k.kdtttttcdk.k.",
        "ktkkdtCttCtdkktk",
        "kttkdtCttCtdkttk",
        ".ktkdtttttcdktk.",
        "..kkddtcttddkk..",
        "....kdddddk.....",
        ".....kkddkk.....",
        ".......kdk......",
        ".......kck......",
        ".......kdk......",
        "........k.......",
        "................",
    ],
}


# Shrine orb: a soft white ball (the game tints it per effect), bright core, fading edge, small highlight.
def shrine_orb_texture(size=16):
    img = new_image(size, size)
    center = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            distance = math.hypot(x - center, y - center) / (size / 2)
            if distance < 1.0:
                put(img, x, y, (255, 255, 255, int(255 * min(1.0, (1.0 - distance) ** 1.6 * 1.6))))   # 12-15: bright core, soft halo
    return img


# Shrine sparkle (Lonzi 12-15): a white 4-point star with a soft glowing middle, tinted per effect like the orb.
def shrine_sparkle_texture(size=16):
    img = new_image(size, size)
    center = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            dx, dy = abs(x - center), abs(y - center)
            ray = max(0.0, 1.0 - min(dx, dy) / 1.2) * max(0.0, 1.0 - max(dx, dy) / (size / 2))   # thin arms along the axes
            glow = max(0.0, 1.0 - math.hypot(dx, dy) / 3.2)
            alpha = min(1.0, ray + glow * glow)
            if alpha > 0.03:
                put(img, x, y, (255, 255, 255, int(255 * alpha)))
    return img


# Animated textures are tall strips of square frames - keep only the first one.
def first_frame(img):
    if img["h"] <= img["w"]:
        return img
    out = new_image(img["w"], img["w"])
    for y in range(img["w"]):
        for x in range(img["w"]):
            put(out, x, y, get(img, x, y))
    return out


# Writes the item JSON files for a flat item.
def write_item_json(name):
    model = {"parent": "minecraft:item/generated", "textures": {"layer0": f"wardenheart:item/{name}"}}
    item = {"model": {"type": "minecraft:model", "model": f"wardenheart:item/{name}"}}
    for rel, data in ((f"models/item/{name}.json", model), (f"items/{name}.json", item)):
        with open(os.path.join(ASSETS, rel), "w", newline="\n") as f:
            json.dump(data, f, indent=2)
            f.write("\n")


# Turns a character map into a 16x16 image.
def icon_image(rows):
    img = new_image(16, 16)
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            color = PALETTE[ch]
            put(img, x, y, color if len(color) == 4 else (*color, 255))
    return img


# Rotated copy of img around its center (nearest neighbour), shifted by (sx, sy).
def rotated(img, degrees, sx, sy):
    out = new_image(img["w"], img["h"])
    rad = math.radians(degrees)
    cx, cy = (img["w"] - 1) / 2, (img["h"] - 1) / 2
    for y in range(img["h"]):
        for x in range(img["w"]):
            dx, dy = x - sx - cx, y - sy - cy
            srcx = round(math.cos(rad) * dx + math.sin(rad) * dy + cx)
            srcy = round(-math.sin(rad) * dx + math.cos(rad) * dy + cy)
            if 0 <= srcx < img["w"] and 0 <= srcy < img["h"]:
                put(out, x, y, get(img, srcx, srcy))
    return out


# The original Claw on top of a darker, rotated copy of itself.
def double_claw(claw):
    out = rotated(claw, DOUBLE_CLAW_ANGLE, *DOUBLE_CLAW_SHIFT)
    for y in range(out["h"]):
        for x in range(out["w"]):
            c = get(out, x, y)
            put(out, x, y, (int(c[0] * DOUBLE_CLAW_SHADE), int(c[1] * DOUBLE_CLAW_SHADE), int(c[2] * DOUBLE_CLAW_SHADE), c[3]))
    for y in range(claw["h"]):
        for x in range(claw["w"]):
            c = get(claw, x, y)
            if c[3] > 0:
                put(out, x, y, c)
    return out


# Fills the texture area of a model box (w, h, d) at (u, v) with colors from pick(x, y).
def fill_box(img, u, v, w, h, d, pick):
    for y in range(v, v + d + h):
        for x in range(u, u + 2 * (w + d)):
            put(img, x, y, pick(x, y))


# Belt overlay (tinted in game): two white rows around the body with a slightly darker buckle in front.
def mason_belt_texture():
    img = new_image(64, 64)
    u, v, w, h, d = 0, 14, 8, 6, 5  # same box as the body in TuffMasonModel
    for y in (v + d + 3, v + d + 4):
        for x in range(u, u + 2 * (w + d)):
            put(img, x, y, (255, 255, 255, 255))
    for y in (v + d + 3, v + d + 4):
        for x in (u + d + 3, u + d + 4):
            put(img, x, y, (190, 190, 190, 255))
    return img


EYELID_U, EYELID_V = 56, 56   # a free corner of the 64x64 Mason skin


# Tuff Mason skin: vanilla tuff stone, head cover in the tier's colors, glowing cyan eyes and a stitched mouth.
def tuff_mason_texture(tuff, cap):
    img = new_image(64, 64)
    stone = lambda x, y: get(tuff, x % 16, y % 16)
    copper = stone if cap is None else (lambda x, y: (*(cap[0] if (x + y) % 3 else cap[1]), 255))
    leather = lambda x, y: (*((104, 68, 40) if y > 2 else (72, 46, 28)), 255) if (x + y) % 4 else (128, 88, 54, 255)
    fill_box(img, 44, 0, 3, 3, 2, leather)  # the pouch behind the belt
    fill_box(img, 0, 0, 8, 6, 6, stone)
    fill_box(img, 0, 14, 8, 6, 5, stone)
    fill_box(img, 30, 0, 2, 7, 2, stone)
    fill_box(img, 30, 12, 3, 4, 3, stone)
    fill_box(img, 0, 28, 9, 2, 7, copper)
    fx, fy = 6, 6  # head front face (u + d, v + d)
    for ex in (1, 5):
        for dx in (0, 1):
            put(img, fx + ex + dx, fy + 2, (*PALETTE["c"], 255))
            put(img, fx + ex + dx, fy + 3, (*PALETTE["t"], 255))
    for mx in range(2, 6):
        put(img, fx + mx, fy + 5, (*PALETTE["h"], 255))
    # 12-21 Lonzi ("nech zavrie oči keď spí"): the eyelids (TuffMasonModel "eyelids", 2x2 planes over the eyes, shown asleep):
    # stone over a dark closed-eye line
    for x in (EYELID_U, EYELID_U + 1):
        put(img, x, EYELID_V, stone(fx + 1, fy + 2))
        put(img, x, EYELID_V + 1, (*PALETTE["H"], 255))
    return img


# Sculk Wisp skin (64x32): dark head with cyan specks and white eyes, body with a glowing core, shaped fins and tendrils.
def sculk_wisp_texture():
    rnd = random.Random(5)
    img = new_image(64, 32)

    def sculk(x, y):
        roll = rnd.random()
        return (*PALETTE["c" if roll < 0.08 else "t" if roll < 0.3 else "d"], 255)

    def dark(x, y):
        return (*PALETTE["k" if rnd.random() < 0.3 else "d"], 255)

    fill_box(img, 0, 0, 6, 5, 6, sculk)
    fill_box(img, 0, 11, 4, 4, 4, dark)
    fill_box(img, 16, 11, 2, 3, 2, sculk)
    fill_box(img, 24, 11, 1, 2, 1, lambda x, y: (*PALETTE["c"], 255))

    for ex in (1, 4):               # eyes on the head's front face (6, 6)
        for ey in (2, 3):
            put(img, 6 + ex, 6 + ey, (*PALETTE["C"], 255))
    for cx, cy, ch in ((0, 0, "c"), (3, 0, "c"), (0, 3, "c"), (3, 3, "c"), (1, 0, "t"), (2, 0, "t"), (0, 1, "t"), (0, 2, "t"),
                       (3, 1, "t"), (3, 2, "t"), (1, 3, "t"), (2, 3, "t"), (1, 1, "C"), (2, 1, "C"), (1, 2, "C"), (2, 2, "C")):
        put(img, 4 + cx, 15 + cy, (*PALETTE[ch], 255))   # glowing core on the body's front face

    draw_shape(img, 0, 20, ["ttttc..", "ttdttc.", "tddtttc", "ttdttc.", "ttttc..", "ttc...."])  # main fin
    draw_shape(img, 8, 20, ["ttc.", "tc..", "c..."])                                             # lower fin
    draw_shape(img, 30, 0, ["..C.", ".cc.", ".t..", ".t..", "t...", "t..."])                     # tendril
    return img


# Amethyst Wisp (fed an Amethyst Shard): the same Wisp, only the tendrils' tips turned purple.
def sculk_wisp_amethyst_texture():
    img = sculk_wisp_texture()
    draw_shape(img, 30, 0, ["..A.", ".aA.", ".a.."])
    return img


# Draws a character map at (x0, y0), "." stays transparent.
def draw_shape(img, x0, y0, rows):
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                put(img, x0 + x, y0 + y, (*PALETTE[ch], 255))


# Vanilla bucket with a dark sculk fill and two glowing eyes looking out of it.
def wisp_bucket(bucket):
    out = new_image(16, 16)
    for y in range(16):
        for x in range(16):
            put(out, x, y, get(bucket, x, y))
    for x, y, ch in ((5, 3, "d"), (6, 3, "d"), (7, 3, "t"), (8, 3, "d"), (9, 3, "d"), (10, 3, "d"),
                     (5, 4, "d"), (6, 4, "C"), (7, 4, "d"), (8, 4, "d"), (9, 4, "C"), (10, 4, "d"),
                     # 2026-12-13 Lonzi: the row under the eyes is still the inside of the bucket, not its rim
                     (5, 5, "d"), (6, 5, "d"), (7, 5, "d"), (8, 5, "d"), (9, 5, "d"), (10, 5, "d"),
                     # 2026-12-13 Lonzi: antennae out of the bucket, tips glowing
                     (5, 2, "t"), (4, 1, "t"), (3, 0, "c"), (10, 2, "t"), (11, 1, "t"), (12, 0, "c"),
                     (3, 1, "d"), (12, 1, "d")):  # 12-14: a darker pixel under each glowing tip
        put(out, x, y, (*PALETTE[ch], 255))
    return out


# Digester: the rim around the mouth (sculk with a cyan lip) and the throat seen from above.
def digester_textures(sculk):
    top, inside = new_image(16, 16), new_image(16, 16)
    for y in range(16):
        for x in range(16):
            put(top, x, y, get(sculk, x, y))
            ring = max(abs(x - 7.5), abs(y - 7.5))
            put(inside, x, y, (*PALETTE["k" if ring < 3 else "d" if ring < 5 else "t" if (x + y) % 3 else "c"], 255))
    for i in range(2, 14):
        for x, y in ((i, 1), (i, 14), (1, i), (14, i)):
            put(top, x, y, (*PALETTE["c" if i % 3 == 0 else "t"], 255))
    return top, inside


# Sculk Hound: the vanilla wolf recolored into dark sculk, with a few cyan specks; the eyes go to the glow texture.
def hound_textures(wolf):
    rnd = random.Random(9)
    skin, glow = new_image(wolf["w"], wolf["h"]), new_image(wolf["w"], wolf["h"])
    for y in range(wolf["h"]):
        for x in range(wolf["w"]):
            r, g, b, a = get(wolf, x, y)
            if a == 0:
                continue
            light = (r + g + b) / 765.0
            color = (int(6 + 22 * light), int(22 + 70 * light), int(30 + 84 * light), 255)
            if rnd.random() < 0.035:
                color = (*PALETTE["c"], 255)
                put(glow, x, y, (41, 223, 235, 255))
            put(skin, x, y, color)
    for x in (4, 5, 8, 9):  # the wolf's eyes on the head's front face
        put(skin, x, 6, (*PALETTE["C"], 255))
        put(glow, x, 6, (190, 255, 252, 255))
    return skin, glow


# Paints the six faces of a model box at (u, v) from square block textures.
def paint_block_box(img, u, v, w, h, d, top, bottom, side):
    def face(x0, y0, fw, fh, tex):
        for y in range(fh):
            for x in range(fw):
                put(img, x0 + x, y0 + y, get(tex, x * tex["w"] // fw, y * tex["h"] // fh))
    face(u + d, v, w, d, top)
    face(u + d + w, v, w, d, bottom)
    for i, fw in enumerate((d, w, d, w)):
        face(u + sum((d, w, d, w)[:i]), v + d, fw, h, side)


# Samples a texture at (fx, fy) of a w x h face, stretched from the source image.
def sample(tex, x, y, w, h):
    return get(tex, min(tex["w"] - 1, x * tex["w"] // w), min(tex["h"] - 1, y * tex["h"] // h))


# Opaque pixel: where a texture is see-through (the sensor's sides are half empty), the base shows instead.
def solid(color, base):
    return color if color[3] == 255 else base


def mix(a, b, t):
    return (int(a[0] + (b[0] - a[0]) * t), int(a[1] + (b[1] - a[1]) * t), int(a[2] + (b[2] - a[2]) * t), 255)


# Echo Sentinel (64x80): a catalyst body that darkens toward the top (so it melts into the head), a trimmed collar,
# a sensor head with closed eyes; plus two glow textures for the eyes (dark blue watching, cyan striking).
def sentinel_textures(catalyst_top, catalyst_bottom, catalyst_side, sensor_top, sensor_side, sensor_bottom):
    skin = new_image(64, 80)

    def box(u, v, w, h, d, top, bottom, side_for_row):
        faces = [(u + d, v, w, d, top), (u + d + w, v, w, d, bottom)]
        for i, fw in enumerate((d, w, d, w)):
            faces.append((u + sum((d, w, d, w)[:i]), v + d, fw, h, None))
        for fx, fy, fw, fh, tex in faces:
            for y in range(fh):
                for x in range(fw):
                    put(skin, fx + x, fy + y, sample(tex, x, y, fw, fh) if tex else side_for_row(x, y, fw, fh))

    dark = lambda x, y, w, h: solid(sample(sensor_bottom, x, y, w, h), (8, 20, 26, 255))
    # body: the lower part is the catalyst's own pale side, fading into dark sculk higher up
    def body_side(x, y, w, h):
        t = (y / max(1, h - 1)) ** 1.6
        return mix(dark(x, y, w, h), sample(catalyst_side, x, y, w, h), t)
    box(0, 0, 14, 14, 14, catalyst_top, catalyst_bottom, body_side)
    # collar: dark with a thin cyan trim top and bottom
    def collar_side(x, y, w, h):
        return (*PALETTE["c" if y in (0, h - 1) else "t" if y in (1, h - 2) else "k"], 255)
    box(0, 28, 16, 3, 16, sensor_top, sensor_bottom, collar_side)
    # head: sensor top and bottom, sides with the empty half filled in dark
    def head_side(x, y, w, h):
        return solid(sample(sensor_side, x, y, w, h), mix(dark(x, y, w, h), (10, 40, 50, 255), 0.4))
    box(0, 48, 13, 12, 13, sensor_top, sensor_bottom, head_side)

    fx, fy = 13, 61  # head front face (u + d, v + d)
    for y in range(12):
        for x in range(13):
            base = PALETTE["k" if 3 < y < 9 else "d"]
            put(skin, fx + x, fy + y, (*base, 255))
    # v1.4 Lonzi: a few of sculk's glowing specks on the face too - fewer and dimmer than on the sides, none by the eyes
    for x, y, color in ((1, 1, (5, 98, 93)), (5, 0, (3, 65, 80)), (10, 2, (5, 98, 93)), (11, 1, (0, 146, 149)), (7, 2, (3, 65, 80)),
                        (2, 10, (5, 98, 93)), (6, 11, (3, 65, 80)), (9, 9, (0, 146, 149)), (12, 10, (5, 98, 93)), (10, 10, (41, 223, 235)),
                        (0, 9, (3, 65, 80)), (4, 3, (5, 98, 93))):
        put(skin, fx + x, fy + y, (*color, 255))
    watching, striking = new_image(64, 80), new_image(64, 80)
    for ex in (2, 8):
        for x in range(ex, ex + 4):
            put(skin, fx + x, fy + 6, (*PALETTE["d"], 255))  # closed: a thin slit
            for y in range(4, 8):
                put(watching, fx + x, fy + y, (22, 78, 132, 255))
                put(striking, fx + x, fy + y, (130, 250, 255, 255))
        for y in (5, 6):
            put(watching, fx + ex + 1, fy + y, (60, 140, 200, 255))
            put(watching, fx + ex + 2, fy + y, (60, 140, 200, 255))
    return skin, watching, striking


# v1.5: the eyes of a Sentinel that shares the work with others close by - the same glow at less than half its strength.
def tired_eyes(eyes):
    out = new_image(eyes["w"], eyes["h"])
    for y in range(eyes["h"]):
        for x in range(eyes["w"]):
            r, g, b, a = get(eyes, x, y)
            if a:
                put(out, x, y, (int(r * 0.4), int(g * 0.4), int(b * 0.4), a))
    return out


# Wishing Witch: the vanilla witch recolored by hue - purple robe and hat to dark blue, the green trim to
# a red belt, and the skin a little warmer so she looks healthy.
def wish_witch_texture(witch):
    out = new_image(witch["w"], witch["h"])
    for y in range(witch["h"]):
        for x in range(witch["w"]):
            r, g, b, a = get(witch, x, y)
            if a == 0:
                continue
            h, l, sat = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
            hue = h * 360
            if sat > 0.12 and 240 <= hue <= 330:      # robe, hat
                h, l, sat = 222 / 360, l * 0.8, min(1.0, sat * 1.3 + 0.2)
            elif sat > 0.15 and 70 <= hue <= 170:     # green trim -> red belt
                h, sat = 0.0, min(1.0, sat * 1.4 + 0.2)
            elif sat > 0.1 and (hue <= 50 or hue >= 345):  # skin
                l, sat = min(1.0, l * 1.06), min(1.0, sat * 1.25)
            nr, ng, nb = colorsys.hls_to_rgb(h, l, sat)
            put(out, x, y, (int(nr * 255), int(ng * 255), int(nb * 255), a))
    return out


# The red stone on her hat (x 9-11, y 83-86 of the witch texture).
def is_hat_gem(x, y, color):
    return 8 <= x <= 12 and 82 <= y <= 87 and color[3] and color[0] > color[1] + 30


# After the wish: the stone goes out - very dark red, the rest stays.
def wish_witch_spent(tex):
    out = new_image(tex["w"], tex["h"])
    out["px"] = list(tex["px"])
    for y in range(tex["h"]):
        for x in range(tex["w"]):
            c = get(tex, x, y)
            if is_hat_gem(x, y, c):
                put(out, x, y, (int(34 + c[0] * 0.16), 6, 7, 255))
    return out


# Only the glowing stone, for the emissive layer while she still has a wish to give.
def wish_witch_gem_glow(tex):
    out = new_image(tex["w"], tex["h"])
    for y in range(tex["h"]):
        for x in range(tex["w"]):
            c = get(tex, x, y)
            if is_hat_gem(x, y, c):
                put(out, x, y, (min(255, c[0] + 40), c[1] + 25, c[2] + 20, 255))
    return out


# The witch's window: a vanilla-style panel with her three slots, the text field and the player's inventory.
def wish_gui():
    img = new_image(256, 256)
    w, h = 176, 184
    panel, light, shadow, dark = (198, 198, 198, 255), (255, 255, 255, 255), (85, 85, 85, 255), (0, 0, 0, 255)

    def rect(x0, y0, x1, y1, color):
        for y in range(y0, y1):
            for x in range(x0, x1):
                put(img, x, y, color)

    rect(2, 0, w - 2, h, dark)
    rect(0, 2, w, h - 2, dark)
    rect(1, 1, w - 1, h - 1, dark)
    rect(2, 1, w - 2, h - 1, panel)
    rect(1, 2, w - 1, h - 2, panel)
    rect(2, 1, w - 3, 3, light)
    rect(1, 2, 3, h - 3, light)
    rect(3, h - 3, w - 2, h - 1, shadow)
    rect(w - 3, 3, w - 1, h - 2, shadow)

    def slot(x, y):  # x, y = where the item is drawn, the frame is one pixel around it
        rect(x - 1, y - 1, x + 17, y + 17, (139, 139, 139, 255))
        rect(x - 1, y - 1, x + 16, y, (55, 55, 55, 255))
        rect(x - 1, y - 1, x, y + 16, (55, 55, 55, 255))
        rect(x, y + 16, x + 17, y + 17, light)
        rect(x + 16, y, x + 17, y + 17, light)

    slot(98, 16)                       # what she asks for
    rect(97, 15, 115, 16, (30, 70, 150, 255))   # a blue rim marks it as hers, not a slot to fill
    rect(97, 15, 98, 33, (30, 70, 150, 255))
    rect(97, 32, 115, 33, (90, 140, 230, 255))
    rect(114, 15, 115, 33, (90, 140, 230, 255))
    slot(35, 62)                       # payment
    slot(125, 62)                      # the wish
    rect(7, 37, 169, 53, (55, 55, 55, 255))     # text field
    rect(8, 38, 169, 53, light)
    rect(8, 38, 168, 52, (20, 20, 28, 255))
    for i in range(34):                # arrow between payment and wish
        rect(62 + i, 69, 63 + i, 72, (110, 110, 110, 255))
    for k in range(8):
        rect(96 + k, 63 + k, 97 + k, 78 - k, (110, 110, 110, 255))
    for row in range(3):
        for col in range(9):
            slot(8 + col * 18, 102 + row * 18)
    for col in range(9):
        slot(8 + col * 18, 160)
    return img


def main():
    tex = os.path.join(ASSETS, "textures")
    os.makedirs(os.path.join(tex, "entity"), exist_ok=True)
    for name, rows in ICONS.items():
        write_png(icon_image(rows), os.path.join(tex, f"item/{name}.png"))
        write_item_json(name)

    os.makedirs(os.path.join(tex, "particle"), exist_ok=True)
    write_png(shrine_orb_texture(), os.path.join(tex, "particle/shrine_orb.png"))
    write_png(shrine_sparkle_texture(), os.path.join(tex, "particle/shrine_sparkle.png"))

    claw = read_png(os.path.join(tex, "item/claw.png"))
    write_png(gen_double_claw.double_claw(claw, "b"), os.path.join(tex, "item/double_claw.png"))  # 2026-12-13: new look, Lonzi chose b
    write_item_json("double_claw")

    tuff = read_png(zipfile.ZipFile(MC_JAR).read("assets/minecraft/textures/block/tuff.png"))
    for tier, cap in enumerate(MASON_CAPS):
        write_png(tuff_mason_texture(tuff, cap), os.path.join(tex, f"entity/tuff_mason_t{tier}.png"))

    plan = rotated(icon_image(ICONS["mason_plan"]), PLAN_TILT, 0, 0)  # tilted like a loose sheet of paper
    write_png(plan, os.path.join(tex, "item/mason_plan.png"))
    cases = []
    for mode, (name, rows) in enumerate(PLAN_MODES.items()):
        img = rotated(icon_image(ICONS["mason_plan"]), PLAN_TILT, 0, 0)
        draw_shape(img, 10, 10, rows)
        write_png(img, os.path.join(tex, f"item/mason_plan_{name}.png"))
        write_item_json(f"mason_plan_{name}")
        os.remove(os.path.join(ASSETS, f"items/mason_plan_{name}.json"))
        cases.append({"when": mode, "model": {"type": "minecraft:model", "model": f"wardenheart:item/mason_plan_{name}"}})
    with open(os.path.join(ASSETS, "items/mason_plan.json"), "w", newline="\n") as f:
        json.dump({"model": {"type": "minecraft:select", "property": "minecraft:component", "component": "wardenheart:tool_mode",
                             "cases": cases, "fallback": cases[0]["model"]}}, f, indent=2)
        f.write("\n")

    write_png(mason_belt_texture(), os.path.join(tex, "entity/tuff_mason_belt.png"))

    jar = zipfile.ZipFile(MC_JAR)
    block = lambda name: first_frame(read_png(jar.read(f"assets/minecraft/textures/block/{name}.png")))
    os.makedirs(os.path.join(tex, "block"), exist_ok=True)
    top, inside = digester_textures(block("sculk"))
    write_png(top, os.path.join(tex, "block/sculk_digester_top.png"))
    write_png(inside, os.path.join(tex, "block/sculk_digester_inside.png"))
    ore = block("sculk")  # Rosite Ore: sculk with pink crystals; Rosite: a pink gem
    for x, y, ch in ((3, 3, "R"), (4, 3, "r"), (4, 4, "R"), (10, 2, "r"), (11, 3, "R"), (11, 4, "r"), (6, 8, "R"), (7, 8, "r"), (7, 9, "R"),
                     (6, 9, "r"), (12, 10, "R"), (12, 11, "r"), (3, 12, "r"), (4, 12, "R"), (4, 13, "r"), (9, 13, "R")):
        put(ore, x, y, (*PALETTE[ch], 255))
    write_png(ore, os.path.join(tex, "block/rosite_ore.png"))
    write_png(icon_image(ICONS["rosite"]), os.path.join(tex, "item/rosite.png"))
    write_item_json("rosite")

    # 12-15: the hound skins are drawn by gen_hounds.py (Lonzi's pick, variant a) - the old hound_textures() stays only as history
    import gen_hounds
    gen_hounds.write("sculk_hound", gen_hounds.sculk_a(read_png(jar.read("assets/minecraft/textures/entity/wolf/wolf_tame.png"))))
    # Echo Sentinel textures: tools/texgen/gen_echo_golem.py since v1.6.5 (echo golem look) - not written here any more
    write_png(icon_image(ICONS["staff"]), os.path.join(tex, "item/staff.png"))
    witch = wish_witch_texture(read_png(jar.read("assets/minecraft/textures/entity/witch/witch.png")))
    write_png(witch, os.path.join(tex, "entity/wish_witch.png"))
    write_png(wish_witch_spent(witch), os.path.join(tex, "entity/wish_witch_spent.png"))
    write_png(wish_witch_gem_glow(witch), os.path.join(tex, "entity/wish_witch_glow.png"))
    os.makedirs(os.path.join(tex, "gui/container"), exist_ok=True)
    write_png(wish_gui(), os.path.join(tex, "gui/container/wish.png"))

    jar_bucket = read_png(zipfile.ZipFile(MC_JAR).read("assets/minecraft/textures/item/bucket.png"))
    write_png(wisp_bucket(jar_bucket), os.path.join(tex, "item/sculk_wisp_bucket.png"))
    write_item_json("sculk_wisp_bucket")
    write_png(sculk_wisp_texture(), os.path.join(tex, "entity/sculk_wisp.png"))
    write_png(sculk_wisp_amethyst_texture(), os.path.join(tex, "entity/sculk_wisp_amethyst.png"))
    import gen_v17_art  # textures chosen 2026-12-13 (armour, horn, wand, pearl, plans) - imported here, it imports this file
    gen_v17_art.apply_chosen(tex)
    print("ok")


if __name__ == "__main__":
    main()
