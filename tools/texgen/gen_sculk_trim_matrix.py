# Sculk trim - 3x3 matrix (12-18, Lonzi: "b c d sú skvelé... matica 3x3: spojité čiary, bodky, srdce a žilky × vlna, random bodky,
# žiara zo stredu ako d; trošku zložitejšie; na všetkých častiach armoru; len na armore, nie na tele; všetky 4 strany").
#   rows (pattern):    čiary  - two zigzag loops around the torso, helix strands round the arms/legs, helmet brow + zigzag, boot bands
#                      bodky  - sculk specks spread evenly over the whole armor (some with a dim tail pixel)
#                      žilky  - a heart on the chest, veins grow out of it over all pieces, round to the back (spine) too
#   columns (animation): vlna    - a bright crest runs up from the boots to the helmet, twisted so it goes round the body, with a fading tail
#                        náhodne - each piece of the pattern flashes on its own (quick flash, slow fade)
#                        zo srdca - lub-dub from the heart; the light spreads outward (along the veins for žilky), fading with distance
# Each cell shows the doll from 4 sides: front, player's right, back, player's left. The pattern lives only on armor pixels (skin stays dark).
# At rest the pattern is a dark sculk line (shows on diamond too), it lights up from there. A mockup to choose from, not in the game.
# Output: grafika/trim/sculk_trim_matica_<material>.gif (+ _peak.png). Run: python3 tools/texgen/gen_sculk_trim_matrix.py
import math
import os
import random
import subprocess
import tempfile
import zipfile
import zlib

from png import get, new_image, put, read_png, write_png

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
OUT = os.path.join(ROOT, "grafika/trim")
MC_JAR = os.environ.get("MC_JAR", "/mnt/c/Users/lonzi/.gradle/caches/fabric-loom/26.2/minecraft-client.jar")
MATERIALS = ["iron", "diamond", "netherite"]
PATTERNS = ["lines", "dots", "veins"]
ANIMS = ["wave", "random", "heart"]
ROW_LABELS = {"lines": "spojite ciary", "dots": "bodky", "veins": "srdce a zilky"}
COL_LABELS = {"wave": "vlna", "random": "nahodne", "heart": "zo srdca (ako d)"}
SCULK = (70, 235, 205)
SCULK_CORE = (190, 255, 240)
SCULK_DARK = (8, 44, 52)
BACKGROUND = (28, 30, 36)
SKIN = (70, 64, 60)
FRAMES = 48
SCALE = 6
GAP = 6
LEFT = 26                        # room for the row labels (doll pixels)
TOP = 8
CELL_W = 16 + 2 + 8 + 2 + 16 + 2 + 8
HEART = (8.0, 12.0, 2.0)         # chest front, model coords (X right in the front view, Y down, Z towards the viewer)

# Boxes: texture origin, size (w, h, d), model position (x0, y0, z0), kind (patterns are shared by kind), mirrored, armor layers
PARTS = {
    "head": ((0, 0), (8, 8, 8), (4, 0, -4), "head", False),
    "body": ((16, 16), (8, 12, 4), (4, 8, -2), "body", False),
    "right_arm": ((40, 16), (4, 12, 4), (0, 8, -2), "arm", False),
    "left_arm": ((40, 16), (4, 12, 4), (12, 8, -2), "arm", True),
    "right_leg": ((0, 16), (4, 12, 4), (4, 20, -2), "leg", False),
    "left_leg": ((0, 16), (4, 12, 4), (8, 20, -2), "leg", True),
}


def vanilla(path):
    return read_png(zipfile.ZipFile(MC_JAR).read(f"assets/minecraft/textures/{path}.png"))


def perimeter(part):
    w, _, d = PARTS[part][1]
    return 2 * (w + d)


# Geometric s (round the box: front from the player's right edge, player's left side, back, player's right side) of view column i on a face.
def s_of(part, face, i):
    w, _, d = PARTS[part][1]
    return {"front": i, "left": w + i, "back": w + d + i, "right": 2 * w + d + i}[face]


# Pattern s: left limbs use the right limb's pattern mirrored (like vanilla armor textures do).
def pattern_s(part, s):
    w = PARTS[part][1][0]
    return (w - 1 - s) % perimeter(part) if PARTS[part][4] else s


# Texture column of view column i on a face (faces as seen: front/back from outside, right side back->front, left side front->back).
def tex_u(part, face, i):
    (u, _), (w, _, d), _, _, mirrored = PARTS[part]
    if not mirrored:
        return {"right": u + i, "front": u + d + i, "left": u + d + w + i, "back": u + 2 * d + w + i}[face]
    # mirrored box: faces swap sides and flip
    return {"left": u + d - 1 - i, "front": u + d + w - 1 - i, "right": u + 2 * d + w - 1 - i, "back": u + 2 * d + 2 * w - 1 - i}[face]


def model_pos(part, s, ly):
    _, (w, _, d), (x0, y0, z0), _, _ = PARTS[part]
    k = s
    if k < w:
        x, z = x0 + k + 0.5, z0 + d
    elif k < w + d:
        x, z = x0 + w, z0 + d - (k - w) - 0.5
    elif k < 2 * w + d:
        x, z = x0 + w - (k - w - d) - 0.5, z0
    else:
        x, z = x0, z0 + (k - 2 * w - d) + 0.5
    return x, y0 + ly + 0.5, z


# Which faces each view shows and where: (part, face, view x, view y)
VIEWS = {
    "front": [("head", "front", 4, 0), ("body", "front", 4, 8), ("right_arm", "front", 0, 8), ("left_arm", "front", 12, 8),
              ("right_leg", "front", 4, 20), ("left_leg", "front", 8, 20)],
    "right": [("head", "right", 0, 0), ("right_arm", "right", 2, 8), ("right_leg", "right", 2, 20)],
    "back": [("head", "back", 4, 0), ("body", "back", 4, 8), ("left_arm", "back", 0, 8), ("right_arm", "back", 12, 8),
             ("left_leg", "back", 4, 20), ("right_leg", "back", 8, 20)],
    "left": [("head", "left", 0, 0), ("left_arm", "left", 2, 8), ("left_leg", "left", 2, 20)],
}
VIEW_X = {"front": 0, "right": 18, "back": 28, "left": 46}


def face_width(part, face):
    w, _, d = PARTS[part][1]
    return w if face in ("front", "back") else d


# Armor colour of one box pixel, topmost piece first (chestplate over leggings, boots over leggings), None = no armor there.
def armor_color(textures, part, face, i, ly):
    (_, v), (_, _, d), _, kind, _ = PARTS[part]
    layers = {"head": ["humanoid"], "body": ["humanoid", "leggings"], "arm": ["humanoid"],
              "leg": ["humanoid", "leggings"] if ly >= 8 else ["leggings"]}[kind]
    for layer in layers:
        c = get(textures[layer], tex_u(part, face, i), v + d + ly)
        if c[3] > 0:
            return c[:3]
    return None


# Pixels of the 4 views: list of dicts with view pos, armor colour, part, pattern s, local y and model position.
def doll_pixels(material):
    textures = {"humanoid": vanilla(f"entity/equipment/humanoid/{material}"),
                "leggings": vanilla(f"entity/equipment/humanoid_leggings/{material}")}
    pixels = []
    for view, faces in VIEWS.items():
        for part, face, vx, vy in faces:
            h = PARTS[part][1][1]
            for i in range(face_width(part, face)):
                for ly in range(h):
                    s = s_of(part, face, i)
                    pixels.append({"x": VIEW_X[view] + vx + i, "y": vy + ly, "rgb": armor_color(textures, part, face, i, ly),
                                   "part": part, "kind": PARTS[part][3], "sp": pattern_s(part, s), "ly": ly,
                                   "pos": model_pos(part, s, ly)})
    return pixels


KIND_SIZE = {"head": (32, 8), "body": (24, 12), "arm": (16, 12), "leg": (16, 12)}


# Spojité čiary: {kind: {(s, ly): element}}
def lines():
    out = {k: {} for k in KIND_SIZE}
    for s in range(32):                                   # helmet: brow band all round, zigzag on the sides/back, ticks between
        out["head"][(s, 1)] = ("brow", s // 4)
        if s >= 8:
            out["head"][(s, 5 + (s // 2) % 2)] = ("zig", s // 4)
        if s in (12, 19, 20, 27):
            for ly in (2, 3, 4):
                out["head"][(s, ly)] = ("tick", s)
    for s in range(24):                                   # torso: two zigzag loops (a V on the front and on the back, flat on the sides)
        if s < 8 or 12 <= s < 20:
            c = abs(s - (3.5 if s < 8 else 15.5))
            levels = (6 - int(c), 10 - int(c))
        else:
            levels = (3, 7)
        for n, ly in enumerate(levels):
            out["body"][(s, ly)] = ("loop", n, s // 3)
    for ly in range(12):                                  # arms: two helix strands
        for s in range(16):
            if (s + ly) % 8 == 0:
                out["arm"][(s, ly)] = ("helix", (s + ly) // 8, ly // 3)
    for s in range(16):                                   # legs: helix the other way on the leggings, bands and ticks on the boots
        for ly in range(8):
            if (s - ly) % 8 == 0:
                out["leg"][(s, ly)] = ("helix", ((s - ly) % 16) // 8, ly // 3)
        out["leg"][(s, 9)] = ("boot", s // 4)
        if s % 4 == 2:
            out["leg"][(s, 10)] = ("boot", s // 4)
            out["leg"][(s, 11)] = ("boot", s // 4)
    return out


# Bodky: evenly spread specks (no two touching), some with a dim tail pixel.
def dots():
    rnd = random.Random(11)
    out = {k: {} for k in KIND_SIZE}
    for kind, (p, h) in KIND_SIZE.items():
        taken = set()
        target = int(p * h * 0.085)
        tries = 0
        while len(out[kind]) < target * 1.3 and tries < 4000:
            tries += 1
            s, ly = rnd.randrange(p), rnd.randrange(h)
            if any(((s + a) % p, ly + b) in taken for a in (-1, 0, 1) for b in (-1, 0, 1)):
                continue
            dot = len(taken)
            taken.add((s, ly))
            out[kind][(s, ly)] = ("dot", dot, 1.0)
            if rnd.random() < 0.35:
                a, b = rnd.choice(((1, 0), (-1, 0), (0, 1), (0, -1)))
                if 0 <= ly + b < h:
                    out[kind][((s + a) % p, ly + b)] = ("dot", dot, 0.55)
    return out


# One vein: a random walk from start towards target on a box surface (s wraps round), maybe with short side branches.
# Writes {(s, ly): (walk id, distance)} into cells, returns the end and its distance.
def walk(cells, kind, start, d0, target, rnd, wid, branches=0.08):
    p, h = KIND_SIZE[kind]
    s, ly = start
    d = d0
    cells.setdefault((s % p, ly), (wid, d))
    for _ in range(80):
        ds = (target[0] - s + p // 2) % p - p // 2
        dy = target[1] - ly
        if ds == 0 and dy == 0:
            break
        if rnd.random() < 0.8:
            if abs(ds) >= abs(dy) and ds != 0:
                s += 1 if ds > 0 else -1
            else:
                ly += 1 if dy > 0 else -1
        elif abs(ds) >= abs(dy):
            ly += rnd.choice((-1, 1))
        else:
            s += rnd.choice((-1, 1))
        ly = max(0, min(h - 1, ly))
        s %= p
        d += 1
        cells.setdefault((s, ly), (wid, d))
        if rnd.random() < branches:
            bs, bl, bd = s, ly, d
            a, b = rnd.choice(((1, 1), (1, -1), (-1, 1), (-1, -1)))
            for _ in range(rnd.randint(2, 4)):
                if rnd.random() < 0.5:
                    bs = (bs + a) % p
                else:
                    bl = max(0, min(h - 1, bl + b))
                bd += 1
                cells.setdefault((bs, bl), (wid + 100, bd))
    return (s, ly), d


def veins():
    rnd = random.Random(23)
    out = {k: {} for k in KIND_SIZE}
    body = out["body"]
    for cell in ((3, 3), (4, 3), (3, 4), (4, 4)):
        body[cell] = (0, 0)
    _, shoulder = walk(body, "body", (3, 3), 1, (0, 0), rnd, 1)
    walk(body, "body", (4, 3), 1, (7, 0), rnd, 2)
    _, neck = walk(body, "body", (4, 3), 1, (4, 0), rnd, 3, 0.0)
    _, hip = walk(body, "body", (3, 4), 1, (1, 11), rnd, 4)
    walk(body, "body", (4, 4), 1, (6, 11), rnd, 5)
    end, d = walk(body, "body", (4, 4), 1, (10, 6), rnd, 6, 0.05)            # round the player's left side to the spine
    _, spine = walk(body, "body", end, d, (15, 5), rnd, 6, 0.05)
    end, d = walk(body, "body", (3, 4), 1, (22, 7), rnd, 7, 0.05)            # and round the right side
    walk(body, "body", end, d, (16, 7), rnd, 7, 0.05)
    walk(body, "body", (15, 5), spine, (15, 0), rnd, 8, 0.2)                 # spine up and down
    walk(body, "body", (16, 6), spine, (16, 11), rnd, 9, 0.2)
    arm = out["arm"]                                                         # arms: down the front, round the outside, down the back
    end, d = walk(arm, "arm", (1, 0), shoulder, (13, 5), rnd, 10)
    walk(arm, "arm", end, d, (10, 11), rnd, 10)
    walk(arm, "arm", (2, 2), shoulder + 2, (2, 11), rnd, 11, 0.15)
    leg = out["leg"]                                                         # legs: from the hip down to the boots, front and outside
    end, d = walk(leg, "leg", (1, 0), hip, (13, 5), rnd, 12)
    walk(leg, "leg", end, d, (10, 11), rnd, 12)
    walk(leg, "leg", (2, 0), hip, (2, 11), rnd, 13, 0.15)
    head = out["head"]                                                       # helmet: up the sides and the back, one over the brow
    end, d = walk(head, "head", (28, 7), neck + 3, (20, 1), rnd, 14)
    walk(head, "head", end, d, (12, 3), rnd, 14)
    walk(head, "head", (20, 7), neck + 2, (21, 0), rnd, 16, 0.0)
    walk(head, "head", (30, 3), neck + 6, (6, 0), rnd, 17, 0.0)
    for kind in out:
        out[kind] = {cell: ("vein", wid, dist // 3, dist) for cell, (wid, dist) in out[kind].items()}
    return out


def unit(seed):
    return (zlib.crc32(repr(seed).encode()) % 10000) / 10000.0


# Surface distance from the heart, roughly: straight across the front, plus the way round the side to the back.
def heart_distance(px, element):
    if element[0] == "vein":
        return element[3]
    x, y, z = px["pos"]
    return math.hypot(x - HEART[0], y - HEART[1]) + max(0.0, HEART[2] - z) * 1.3


# Glow 0..1 of a pattern pixel in frame t (0..1).
def intensity(anim, px, element, t):
    if anim == "wave":
        x, y, z = px["pos"]
        height = 1.0 - y / 32.0
        twist = (math.atan2(x - 8.0, z) / (2 * math.pi)) * 0.12               # the crest climbs round the body like a screw
        h = height + twist
        front = (t * 1.35) % 1.35 - 0.2
        crest = math.exp(-((h - front) / 0.055) ** 2)
        tail = 0.4 * math.exp(-(front - h) / 0.12) if h < front else 0.0
        return max(crest, tail)
    if anim == "random":
        key = (px["part"],) + tuple(element[:2] if element[0] == "dot" else element[:3])
        phase, rate = unit(key), 1 + int(unit(("rate",) + key) * 3)
        age = (t * rate + phase) % 1.0
        flash = math.exp(-age * 7.0) if age < 0.6 else 0.0
        return max(0.08, flash) * (element[2] if element[0] == "dot" else 1.0)
    d = heart_distance(px, element)
    beat = 0.0
    for start, strength in ((0.0, 1.0), (0.17, 0.75)):                       # lub-dub
        age = (t - start - d * 0.016) % 1.0
        beat = max(beat, strength * math.exp(-age * 8.0))
    beat *= 1.0 - min(d, 34) / 34 * 0.45                                    # weaker further out
    core = 0.35 if d <= 1 else 0.06
    return max(core, beat) * (element[2] if element[0] == "dot" else 1.0)


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


# One cell (a pattern × an animation, 4 views) into img at (ox, oy).
def draw_cell(img, ox, oy, pixels, pattern, anim, t):
    glow = {}
    for px in pixels:
        element = pattern[px["kind"]].get((px["sp"], px["ly"]))
        if px["rgb"] is not None and element is not None:
            glow[(px["x"], px["y"])] = intensity(anim, px, element, t)
    for px in pixels:
        if px["rgb"] is None:
            rgb = SKIN
        elif (px["x"], px["y"]) in glow:
            g = glow[(px["x"], px["y"])]
            rgb = lerp(px["rgb"], SCULK_DARK, 0.75)
            rgb = lerp(rgb, lerp(SCULK, SCULK_CORE, g * 0.5), g)
        else:
            halo = max((glow.get((px["x"] + a, px["y"] + b), 0.0) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))), default=0.0)
            rgb = lerp(px["rgb"], SCULK, halo * 0.22)
        put(img, ox + px["x"], oy + px["y"], (*rgb, 255))


def cell_origin(row, col):
    return LEFT + GAP + col * (CELL_W + GAP), TOP + GAP + row * (32 + GAP)


def frame(t, pixels, patterns):
    width = LEFT + GAP + len(ANIMS) * (CELL_W + GAP)
    height = TOP + GAP + len(PATTERNS) * (32 + GAP)
    img = new_image(width, height, (*BACKGROUND, 255))
    for row, name in enumerate(PATTERNS):
        for col, anim in enumerate(ANIMS):
            draw_cell(img, *cell_origin(row, col), pixels, patterns[name], anim, t)
    return img


def labels():
    out = []
    for col, anim in enumerate(ANIMS):
        x, y = cell_origin(0, col)
        out += ["-annotate", f"+{x * SCALE}+{y * SCALE - 14}", COL_LABELS[anim]]
    for row, name in enumerate(PATTERNS):
        x, y = cell_origin(row, 0)
        out += ["-annotate", f"+10+{(y + 16) * SCALE}", ROW_LABELS[name]]
    return ["-fill", "white", "-pointsize", "17", *out]


def render(material, patterns):
    pixels = doll_pixels(material)
    with tempfile.TemporaryDirectory() as tmp:
        names = []
        for i in range(FRAMES):
            name = os.path.join(tmp, f"f{i:02d}.png")
            write_png(frame(i / FRAMES, pixels, patterns), name)
            names.append(name)
        gif = os.path.join(OUT, f"sculk_trim_matica_{material}.gif")
        subprocess.run(["convert", "-delay", "5", "-loop", "0", *names, "-scale", f"{SCALE * 100}%", *labels(), gif], check=True)
        if material == MATERIALS[0]:
            peak = os.path.join(OUT, "sculk_trim_matica_peak.png")
            subprocess.run(["convert", names[4], "-scale", f"{SCALE * 100}%", *labels(), peak], check=True)
    print("ok:", gif)


def main():
    os.makedirs(OUT, exist_ok=True)
    patterns = {"lines": lines(), "dots": dots(), "veins": veins()}
    for material in MATERIALS:
        render(material, patterns)


if __name__ == "__main__":
    main()
