# Sculk Tyrant skin, 12-20 redesign after Lonzi's picture ("nech vyzerá presne ako na obrázku aj tie rohy dole, tri oči"):
# a wide hunched sculk torso with grey stone patches, a low dark head with THREE glowing eyes in a row, big cream bone horns that hang
# DOWN beside the face (mossy tips), grey stone shoulders with blocks of blue soul fire on top, two tall dark sculk pillars on the back,
# grey stone legs, and two floating sculk fists with cream bone knuckles and three bone claws hanging under each.
# 12-20 second round (Lonzi): the middle eye higher than the other two, a jaw with teeth (it opens), a chest with bone ribs and a
# glowing core under the head and a waist (it looked like only a head), moss also in the middle of the fists' bone, the fire in
# a core and four tongues (they flicker in the model), the specks glow like the Colossus' (8 groups, each its own slow colour).
#   sculk_tyrant.png               the skin
#   sculk_tyrant_glow.png          what glows steadily while it is awake (eyes, chest core, soul fire)
#   sculk_tyrant_glow_speck<i>.png the specks of group i, white (SculkTyrantRenderer tints them)
# UV layout = SculkTyrantModel (256x128): BOXES below must match its texOffs and box sizes. Run: python3 tools/texgen/gen_tyrant.py
import os
import random

from png import get, new_image, put, read_png, write_png

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
OUT = os.path.join(ROOT, "src/main/resources/assets/wardenheart/textures/entity")
W, H = 256, 128

# (u, v, w, h, d) - must match SculkTyrantModel.createBodyLayer
BOXES = {
    "body": (0, 64, 26, 17, 16),     # 12-20 (3rd round) Lonzi: a bigger body (was 22x14x14 at 0,0), the head clearly smaller
    "head": (72, 0, 10, 10, 9),      # 2 px higher forehead (was 8 high)
    "jaw": (90, 28, 9, 3, 8),
    "chest": (124, 28, 16, 10, 3),
    "waist": (162, 28, 14, 7, 12),    # 12-21 Lonzi: a thin dark band between the legs and the torso (narrower, a glowing seam)
    "leg": (110, 0, 7, 8, 7),
    "pillar": (138, 0, 5, 13, 5),
    "shoulder": (158, 0, 9, 9, 9),
    "flame": (194, 0, 5, 10, 5),
    "tongue": (214, 0, 4, 8, 4),
    "fist": (0, 28, 12, 9, 12),
    "horn_top": (48, 28, 4, 4, 5),
    "horn": (66, 28, 4, 10, 4),
    "claw": (82, 28, 2, 5, 2),
}

SCULK = [(5, 30, 38), (8, 40, 50), (12, 52, 62), (16, 64, 74)]          # dark -> light
STONE = [(88, 94, 98), (118, 124, 126), (146, 150, 150), (176, 180, 178)]
BONE = [(176, 168, 128), (214, 204, 156), (236, 228, 184), (248, 242, 206)]
MOSS = [(120, 150, 96), (158, 186, 126)]
SPECK = (40, 200, 230)
SPECK_GLOW = (90, 230, 255)
EYE = (210, 240, 255)
EYE_EDGE = (120, 200, 255)
FIRE = [(20, 120, 170), (40, 190, 230), (120, 235, 255), (220, 252, 255)]
MOUTH = [(10, 4, 8), (26, 10, 18)]
CORE = [(40, 200, 230), (190, 250, 255)]
# 12-21 Lonzi (a picture): a green-grey head, a lighter warm-grey crest on the forehead, a grey snout under the eyes, a sculk jaw
HEAD = [(36, 52, 50), (48, 68, 64), (62, 84, 78), (78, 100, 92)]
CREST = [(112, 106, 92), (138, 130, 110)]


def faces(box):
    u, v, w, h, d = box
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
            "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def px(img, x, y, c):
    put(img, x, y, (*c, 255))


# Grainy surface from a 4-step ramp: mostly the 2nd shade, some darker and lighter, the face's rim a step darker.
def grain(img, rect, ramp, rng, rim=True):
    x0, y0, w, h = rect
    for y in range(h):
        for x in range(w):
            r = rng.random()
            i = 2 if r < 0.18 else 0 if r < 0.34 else 1
            if rim and (x in (0, w - 1) or y in (0, h - 1)):
                i = max(0, i - 1)
            px(img, x0 + x, y0 + y, ramp[i])


# Blotches of another material over a face (the grey stone patches on the sculk, sculk patches on the stone).
def patches(img, rect, ramp, rng, count, size):
    x0, y0, w, h = rect
    for _ in range(count):
        cx, cy = rng.randrange(w), rng.randrange(h)
        for y in range(h):
            for x in range(w):
                if (x - cx) ** 2 + ((y - cy) * 1.3) ** 2 < size * size * (0.6 + rng.random() * 0.5):
                    px(img, x0 + x, y0 + y, ramp[1 + (rng.random() < 0.3)])


SPECK_GROUPS = 8
SPECK_LAYERS = []  # one white image per group, filled by skin()


def specks(img, glow, rect, rng, per):
    x0, y0, w, h = rect
    for _ in range(max(1, w * h // per)):
        x, y = x0 + rng.randrange(w), y0 + rng.randrange(h)
        px(img, x, y, SPECK)
        px(SPECK_LAYERS[rng.randrange(SPECK_GROUPS)], x, y, (255, 255, 255))


def paint(img, glow, name, ramp, rng, speck_every=None, stone=None):
    for face, rect in faces(BOXES[name]).items():
        grain(img, rect, ramp, rng)
        if stone:
            patches(img, rect, stone[0], rng, stone[1], stone[2])
        if speck_every:
            specks(img, glow, rect, rng, speck_every)


# Bone that darkens downward and turns mossy at the very bottom (horn tips, claws).
def bone(img, name, rng, moss_rows=2):
    for face, rect in faces(BOXES[name]).items():
        x0, y0, w, h = rect
        for y in range(h):
            for x in range(w):
                if face in ("top", "bottom"):
                    c = BONE[3] if face == "top" else MOSS[0]
                elif y >= h - moss_rows:
                    c = MOSS[(x + y) % 2]
                else:
                    c = BONE[3 - min(3, int(y / h * 3.2))]
                    if rng.random() < 0.12:
                        c = BONE[max(0, BONE.index(c) - 1)]
                px(img, x0 + x, y0 + y, c)


# Soul fire: blue at the bottom of each side face, white-cyan tongues licking up; the top face stays empty (12-20 Lonzi: no white
# plates on top of the flames).
def flame(img, glow, rng, name):
    for face, rect in faces(BOXES[name]).items():
        x0, y0, w, h = rect
        tongues = [rng.random() for _ in range(w)]
        for y in range(h):
            for x in range(w):
                if face == "top":
                    continue
                elif face == "bottom":
                    k = 0
                else:
                    height = 1.0 - y / h                      # 0 at the bottom, 1 at the top
                    reach = 0.45 + tongues[x] * 0.55
                    if height > reach:
                        continue                              # air between the tongues
                    k = 3 if height < 0.25 else 2 if height < reach - 0.25 else 1
                c = FIRE[min(3, k)]
                px(img, x0 + x, y0 + y, c)
                px(glow, x0 + x, y0 + y, c)


# 12-21 Lonzi's picture: the head repainted green-grey (its specks stay, except on the face), a light crest like an upside-down V
# from the top of the forehead down to the eyes' brows (and along the top), and a grey snout under the eyes - under the middle eye
# between the other two, then the full width at the bottom. The eyes and the mouth are drawn over it in skin().
def head(img, rng):
    rects = faces(BOXES["head"])
    for face, (x0, y0, w, h) in rects.items():
        for y in range(h):
            for x in range(w):
                lit = any(get(layer, x0 + x, y0 + y)[3] for layer in SPECK_LAYERS)
                if lit and face == "front":
                    for layer in SPECK_LAYERS:
                        put(layer, x0 + x, y0 + y, (0, 0, 0, 0))
                elif lit:
                    continue
                r = rng.random()
                i = 2 if r < 0.2 else 0 if r < 0.36 else 1
                px(img, x0 + x, y0 + y, HEAD[max(0, i - 1) if x in (0, w - 1) or y in (0, h - 1) else i])
    hx, hy, hw, hh = rects["front"]
    sh = (hw - 10) // 2   # a head wider than 10: the face stays the same, in the middle
    c = hw // 2   # an odd head (v2.0): everything around its one middle pixel
    crest = [(c + dx, y) for dx, y in ((0, 0), (0, 1), (-1, 2), (0, 2), (1, 2), (-2, 3), (2, 3), (-3, 4), (3, 4))] if FACE["odd"] \
        else [(sh + x, y) for x, y in ((4, 0), (5, 0), (4, 1), (5, 1), (3, 2), (4, 2), (5, 2), (6, 2), (3, 3), (6, 3), (2, 4), (7, 4))]
    for x, y in crest:
        px(img, hx + x, hy + y, CREST[(x + y) % 2 if y > 1 else 1])
    tx, ty, tw, td = rects["top"]
    for y in range(td - 5, td):   # the crest runs back over the top of the head, fading
        for x in (c,) if FACE["odd"] else (sh + 4, sh + 5):
            if rng.random() < 0.5 + (y - td + 5) * 0.12:
                px(img, tx + x, ty + y, CREST[0])
    nose = range(c - 2, c + 3) if FACE["odd"] else range(3 + sh, 7 + sh)
    snout = [(x, y) for y in (6, 7) for x in nose] + [(x, y) for y in (8, 9) for x in range(hw)]
    for x, y in snout:
        px(img, hx + x, hy + y, STONE[1 + (rng.random() < 0.3)] if 0 < x < hw - 1 else STONE[0])
    for face, near in (("right", lambda w: range(w - 3, w)), ("left", lambda w: range(3))):   # the snout wraps round the sides
        x0, y0, w, h = rects[face]
        for y in (h - 2, h - 1):
            for x in near(w):
                px(img, x0 + x, y0 + y, STONE[0 + (rng.random() < 0.4)])


def skin():
    rng = random.Random(20)
    img, glow = new_image(W, H), new_image(W, H)
    SPECK_LAYERS[:] = [new_image(W, H) for _ in range(SPECK_GROUPS)]
    paint(img, glow, "body", SCULK, rng, speck_every=18, stone=(STONE, 3, 3.2))
    paint(img, glow, "head", SCULK, rng, speck_every=30)   # kept: the rest of the skin keeps its random pattern
    head(img, random.Random(21))
    paint(img, glow, "jaw", SCULK, rng, speck_every=40)
    paint(img, glow, "chest", SCULK, rng, speck_every=14)
    paint(img, glow, "waist", SCULK, rng)
    for face in ("front", "back", "left", "right"):   # a glowing seam around the middle, broken like cracks
        wx, wy, ww, wh = faces(BOXES["waist"])[face]
        for x in range(ww):
            if (x * 7) % 5 != 0:
                px(img, wx + x, wy + 4, EYE_EDGE)
                px(glow, wx + x, wy + 4, EYE_EDGE)
    paint(img, glow, "pillar", SCULK, rng, speck_every=16)
    paint(img, glow, "fist", SCULK, rng, speck_every=20)
    paint(img, glow, "leg", STONE, rng, stone=(SCULK, 1, 2.0))
    paint(img, glow, "shoulder", STONE, rng, stone=(SCULK, 2, 2.6))
    bone(img, "horn_top", rng, moss_rows=0)
    bone(img, "horn", rng)
    bone(img, "claw", rng, moss_rows=1)
    flame(img, glow, rng, "flame")
    flame(img, glow, rng, "tongue")

    # stone legs: cracks of deepslate-like bricks (darker lines)
    for face in ("front", "left", "right", "back"):
        x0, y0, w, h = faces(BOXES["leg"])[face]
        for y in (3, 7, 11):
            for x in range(w):
                px(img, x0 + x, y0 + y, STONE[0])
        for x, y in ((2, 1), (5, 5), (1, 9)):
            px(img, x0 + x % w, y0 + y, STONE[0])

    # face: three eyes, the middle one higher (12-20 Lonzi), each under its own dark brow; the bottom of the head is the roof of
    # the mouth with the upper teeth along its front edge
    hx, hy, hw, hh = faces(BOXES["head"])["front"]
    c = hw // 2
    # (x, y, width): 2 px lower than before - the forehead above them is higher; an odd head (v2.0): the middle eye 3 wide
    i = FACE["eye_inset"]   # v2.0: the side eyes 1 px closer to the middle
    m, d = FACE["eye_drop"]   # v2.0: the middle eye m px lower, the side eyes d px lower
    eyes = ((c - 6 + i, 6 + d, 2), (c - 1, 4 + m, 3), (c + 5 - i, 6 + d, 2)) if FACE["odd"] else \
        tuple((x + (hw - 10) // 2, y, 2) for x, y in ((1, 6), (4, 4), (7, 6)))
    for ex, ey, ew in eyes:
        for dx in range(ew):
            px(img, hx + ex + dx, hy + ey - 1, SCULK[0])
            for dy in range(2):
                c = EYE if dy == 0 else EYE_EDGE
                px(img, hx + ex + dx, hy + ey + dy, c)
                px(glow, hx + ex + dx, hy + ey + dy, c)
    # 12-21 Lonzi: the mouth rises in the middle (like a Warden's) - now a small one in the grey snout: the bottom row, a notch up
    for x, y in [] if FACE["mouth_cols"] else [(x, hh - 1) for x in range(3, 7)] + [(4, hh - 2), (5, hh - 2)]:
        px(img, hx + (hw - 10) // 2 + x, hy + y, MOUTH[(x + y) % 2])
    # 12-21 Lonzi ("daj preč zuby"): no teeth anywhere - no fangs, no upper teeth, no lower teeth
    mx, my, mw, mh = faces(BOXES["head"])["bottom"]
    for y in range(mh):
        for x in range(mw):
            px(img, mx + x, my + y, MOUTH[(x * 3 + y) % 2])

    # 12-21 Lonzi ("daj aj spodnú časť sánky sivú"): the jaw grey like the snout - front, bottom and sides, its specks off;
    # the inside (top face) and the mouth band on the front are drawn over it below
    jaw_rng = random.Random(22)
    for face, (x0, y0, w, h) in faces(BOXES["jaw"]).items():
        if face == "top":
            continue
        for y in range(h):
            for x in range(w):
                for layer in SPECK_LAYERS:
                    put(layer, x0 + x, y0 + y, (0, 0, 0, 0))
                rim = x in (0, w - 1) or y == h - 1
                px(img, x0 + x, y0 + y, STONE[0] if rim or face == "bottom" else STONE[1 + (jaw_rng.random() < 0.3)])
    # jaw: the mouth inside (top face)
    jx, jy, jw, jh = faces(BOXES["jaw"])["top"]
    for y in range(jh):
        for x in range(jw):
            px(img, jx + x, jy + y, MOUTH[(x + y * 3) % 2])
    fx, fy, fw, fh = faces(BOXES["jaw"])["front"]
    # 12-21 Lonzi (a drawing): the mouth is a stepped band - in the middle it is the notch in the head, at the sides it drops into
    # the top two rows of the jaw, between them one row; the jaw's middle rises into the notch like a bump of plain sculk.
    if FACE["mouth_cols"]:
        flat_mouth(img, fx, fy, fw)
    else:
        c = fw // 2   # the bump's middle; 9 wide: rows 2 2 1 0 0 0 1 2 2 (a wider jaw: longer sides)
        for x in range(fw):
            rows = 0 if abs(x - c) <= 1 else 1 if abs(x - c) == 2 else 2
            for y in range(rows):
                px(img, fx + x, fy + y, MOUTH[(x + y) % 2])
    # no teeth on the jaw's front: they sat on the old teeth's pixels (every 2nd column) and the band didn't show (Lonzi: "nezmenil sa")

    # chest: three pairs of bone ribs and a glowing sculk core in the middle
    cx, cy, cw, ch = faces(BOXES["chest"])["front"]
    for ry in (2, 5, 8):
        for x in list(range(1, 6)) + list(range(cw - 6, cw - 1)):
            px(img, cx + x, cy + ry, BONE[2] if x not in (1, cw - 2) else BONE[1])
    odd = cw % 2   # v2.0: an odd chest, the core around its middle column
    for dx in range(-2, 2 + odd):
        for dy in range(-2, 2):
            core = CORE[1] if dx in ((0,) if odd else (-1, 0)) and dy in (-1, 0) else CORE[0]
            if abs(dx + 0.5 - 0.5 * odd) + abs(dy + 0.5) <= 2.5:
                px(img, cx + cw // 2 + dx, cy + ch // 2 + dy, core)
                px(glow, cx + cw // 2 + dx, cy + ch // 2 + dy, core)

    # fists: cream bone knuckle plates around the bottom edge of the side faces, a darker band above
    for face in ("front", "left", "right", "back"):
        x0, y0, w, h = faces(BOXES["fist"])[face]
        for x in range(w):
            jag = (x * 7) % 3
            for y in range(h - 3 - jag, h):
                px(img, x0 + x, y0 + y, BONE[2] if y < h - 1 else BONE[1])
    x0, y0, w, h = faces(BOXES["fist"])["bottom"]
    for y in range(h):
        for x in range(w):
            px(img, x0 + x, y0 + y, BONE[1] if (x + y) % 5 else BONE[0])
    # 12-20 Lonzi: moss also in the middle of the fists' bone, not only on the claw tips
    for face in ("front", "left", "right", "back", "bottom"):
        x0, y0, w, h = faces(BOXES["fist"])[face]
        mid_y = h - 2 if face != "bottom" else h // 2
        for dx in range(-2, 3):
            for dy in (-1, 0, 1):
                if rng.random() < 0.75 - abs(dx) * 0.12:
                    px(img, x0 + w // 2 + dx, y0 + max(0, min(h - 1, mid_y + dy)), MOSS[rng.randrange(2)])
    return img, glow


# The mouth from FACE["mouth_cols"], centred in the jaw's front: every column is (rows in the head's bottom, rows in the jaw's top)
# - v2.0: a 1 px band that steps up into the head in the middle (1, 0) and runs along the jaw at the sides (0, 1). The head's
# front (for its bottom row) is one face-height above the jaw's front in the UV.
def flat_mouth(img, fx, fy, fw):
    cols = FACE["mouth_cols"]
    hx, hy, hw, hh = faces(BOXES["head"])["front"]
    x0 = (fw - len(cols)) // 2
    for i, (up, down) in enumerate(cols):
        x = x0 + i
        if up:
            px(img, hx + (hw - fw) // 2 + x, hy + hh - 1, MOUTH[(x + 1) % 2])
        for y in range(down):
            px(img, fx + x, fy + y, MOUTH[(x + y) % 2])


# face settings (main sets v2.0's): odd = an odd-wide head - the crest, snout and a 3-wide middle eye around the middle pixel;
# eye_inset = side eyes that many px closer in; eye_drop = (middle, side) eyes that many px lower; mouth_cols = see flat_mouth
# (None = the old stepped band)
FACE = {"odd": False, "eye_inset": 0, "mouth_cols": None, "eye_drop": (0, 0)}


# 12-22 Lonzi: the final head and jaw are 1 px narrower on each side than drawn, "zachovaj jej farby aj otvor" - not drawn again
# (a new box size would roll new random pixels), but cut out of the finished wide files: the 2nd column from each edge of the faces
# that run across (front, back, top, bottom) goes, the dark rim stays; the side faces are copied as they are.
def narrow_copy(src, dst, boxes):
    for suffix in [""] + ["_glow"] + [f"_glow_speck{i}" for i in range(SPECK_GROUPS)]:
        img = read_png(os.path.join(OUT, f"{src}{suffix}.png"))
        out = read_png(os.path.join(OUT, f"{src}{suffix}.png"))
        for old, new in boxes:
            u, v, w, h, d = old
            for y in range(v, v + d + h):   # clear the old box's area, then lay the new faces in
                for x in range(u, u + 2 * (w + d)):
                    put(out, x, y, (0, 0, 0, 0))
            olds, news = faces(old), faces(new)
            for face, (nx, ny, nw, nh) in news.items():
                ox, oy, ow, oh = olds[face]
                for y in range(nh):
                    for x in range(nw):
                        sx = x if ow == nw else 0 if x == 0 else ow - 1 if x == nw - 1 else x + 1
                        put(out, nx + x, ny + y, get(img, ox + sx, oy + y))
        write_png(out, os.path.join(OUT, f"{dst}{suffix}.png"))
    print(f"ok: {dst} cut out of {src}")


def write(name):
    img, glow = skin()
    write_png(img, os.path.join(OUT, f"{name}.png"))
    write_png(glow, os.path.join(OUT, f"{name}_glow.png"))
    for i, layer in enumerate(SPECK_LAYERS):
        write_png(layer, os.path.join(OUT, f"{name}_glow_speck{i}.png"))
    print(f"ok: {name} + glow + {SPECK_GROUPS} speck groups (256x128)")


# v2.0 (12-22 Lonzi, after ten trial variants he picked "X"): odd widths so the 3-wide middle eye has a middle pixel - torso 27,
# chest and waist 15; the face: side eyes 1 px in, the middle eye 2 px lower and the side ones 1 px lower, the mouth a 1 px band whose
# middle 5 steps up into the head. The head and jaw are drawn 15 / 13 wide and then cut to 13 / 11 (narrow_copy) - that is how
# Lonzi saw and chose it ("zachovaj jej farby aj otvor"); drawing them 13 wide straight would roll other random pixels.
FINAL = dict(BOXES, body=(0, 64, 27, 17, 16), chest=(124, 28, 15, 10, 3), waist=(162, 28, 15, 7, 12),
             head=(110, 64, 13, 10, 9), jaw=(160, 64, 11, 3, 8))
NAMES = {"body": "trup", "head": "hlava", "jaw": "sánka", "chest": "hruď (rebrá, jadro)", "waist": "pás", "leg": "noha (obe rovnaké)",
         "pillar": "stĺp na chrbte (aj predlaktie ruky)", "shoulder": "rameno", "flame": "oheň – jadro", "tongue": "oheň – jazyky",
         "fist": "päsť", "horn_top": "roh – horný diel", "horn": "roh – visiaci diel", "claw": "pazúr"}
FACE_NAMES = {"top": "vrch", "bottom": "spodok", "right": "pravý bok", "front": "predok", "left": "ľavý bok", "back": "zadok"}
FACE_LIGHT = {"front": 1.0, "top": 0.85, "left": 0.7, "right": 0.7, "back": 0.55, "bottom": 0.4}
GRAFIKA = os.path.join(ROOT, "grafika", "entity", "tyrant")


# For Lonzi to paint by hand (grafika/entity/tyrant): the skin, a map with every part in its own colour (the front brightest,
# the bottom darkest) and casti.txt with where each face is.
def write_grafika(boxes):
    rng = random.Random(5)
    uv = new_image(256, 128)
    lines = ["Sculk Tyrant – kde je na textúre ktorá časť (256 x 128 px). Súradnice x, y = ľavý horný roh, potom šírka x výška.",
             "Farba v sculk_tyrant_uv.png = časť, najsvetlejšia plocha je predná (front), najtmavšia spodná (bottom).", ""]
    for part, box in boxes.items():
        colour = [rng.randrange(60, 256) for _ in range(3)]
        lines.append(f"{part} – {NAMES[part]}:")
        for face, (x0, y0, w, h) in faces(box).items():
            k = FACE_LIGHT[face]
            for y in range(h):
                for x in range(w):
                    put(uv, x0 + x, y0 + y, (*(int(c * k) for c in colour), 255))
            lines.append(f"   {FACE_NAMES[face]:<10} x {x0:3}, y {y0:3}, {w} x {h}")
    write_png(uv, os.path.join(GRAFIKA, "sculk_tyrant_uv.png"))
    for f in ("sculk_tyrant.png", "sculk_tyrant_glow.png"):
        with open(os.path.join(OUT, f), "rb") as src, open(os.path.join(GRAFIKA, f), "wb") as dst:
            dst.write(src.read())
    with open(os.path.join(GRAFIKA, "casti.txt"), "w", encoding="utf-8") as out:
        out.write("\n".join(lines) + "\n")


def main():
    BOXES.update(FINAL, head=(110, 64, 15, 10, 9), jaw=(160, 64, 13, 3, 8))
    FACE.update(odd=True, eye_inset=1, eye_drop=(2, 1), mouth_cols=[(0, 1)] * 3 + [(1, 0)] * 5 + [(0, 1)] * 3)
    write("sculk_tyrant_wide")
    narrow_copy("sculk_tyrant_wide", "sculk_tyrant", [((110, 64, 15, 10, 9), FINAL["head"]), ((160, 64, 13, 3, 8), FINAL["jaw"])])
    for f in os.listdir(OUT):
        if f.startswith("sculk_tyrant_wide"):
            os.remove(os.path.join(OUT, f))
    write_grafika(FINAL)


if __name__ == "__main__":
    main()
