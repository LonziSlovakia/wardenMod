# Sculk trim - 5 proposals to pick from (12-15, Lonzi: "pásy čo svietia/pulzujú, mexická vlna, bodky ako na sculk brnení... rôzne
# prístupy"). A front view of a player in real vanilla armor (iron, diamond, netherite), animated, on a dark background like the Realm:
#   a  pulzujúce pásy   stripes (chevrons on the chest, knee and arm bands) pulse from the armor's own colour to sculk green and back
#   b  mexická vlna     the same stripes, a bright band runs up them from the boots to the helmet, again and again
#   c  sculk bodky      single dots like on the Warden armor, each lights up on its own (twinkling)
#   d  srdce a žilky    veins branch from a heart on the chest; it beats twice and the light flows out along the veins
#   e  celé brnenie     Lonzi's first idea: every pixel of the armor breathes from its colour to sculk green and back
# At rest a/b/c/d are dark sculk lines (like a normal trim), they light up from that. A mockup for choosing (drawn here, not in the game) - the chosen one then gets made for real.
# Output: grafika/trim/sculk_trim_navrhy.gif (+ _peak.png). Run: python3 tools/texgen/gen_sculk_trim_preview.py
import math
import os
import random
import subprocess
import tempfile
import zipfile

from png import get, new_image, put, read_png, write_png

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
OUT = os.path.join(ROOT, "grafika/trim")
MC_JAR = os.environ.get("MC_JAR", "/mnt/c/Users/lonzi/.gradle/caches/fabric-loom/26.2/minecraft-client.jar")
MATERIALS = ["iron", "diamond", "netherite"]
VARIANTS = ["a", "b", "c", "d", "e"]
LABELS = {"a": "a pulzujuce pasy", "b": "b mexicka vlna", "c": "c sculk bodky", "d": "d srdce a zilky", "e": "e cele brnenie"}
SCULK = (70, 235, 205)           # light turquoise-green (Lonzi)
SCULK_CORE = (190, 255, 240)
SCULK_DARK = (8, 44, 52)         # the trim at rest: dark sculk
BACKGROUND = (28, 30, 36)
SKIN = (70, 64, 60)
FRAMES = 40
SCALE = 7
GAP = 5                          # doll pixels between dolls

# front faces on the 64x32 armor texture -> where they go on the 16x32 doll; (u, v, w, h, doll x, doll y, mirrored)
FACES = {"head": (8, 8, 8, 8, 4, 0, False), "body": (20, 20, 8, 12, 4, 8, False),
         "right_arm": (44, 20, 4, 12, 0, 8, False), "left_arm": (44, 20, 4, 12, 12, 8, True),
         "right_leg": (4, 20, 4, 12, 4, 20, False), "left_leg": (4, 20, 4, 12, 8, 20, True)}
PIECES = [("leggings", "humanoid_leggings", ["body", "right_leg", "left_leg"]), ("boots", "humanoid", ["right_leg", "left_leg"]),
          ("chestplate", "humanoid", ["body", "right_arm", "left_arm"]), ("helmet", "humanoid", ["head"])]


def vanilla(path):
    return read_png(zipfile.ZipFile(MC_JAR).read(f"assets/minecraft/textures/{path}.png"))


# The doll: {(x, y): rgba} of the armor's front, layered like in the game (boots only the lowest 4 rows of the legs).
def doll(material):
    pixels = {}
    for piece, layer, faces in PIECES:
        tex = vanilla(f"entity/equipment/{layer}/{material}")
        for face in faces:
            u, v, w, h, dx, dy, mirrored = FACES[face]
            for y in range(h):
                if piece == "boots" and y < h - 4:
                    continue
                if piece == "leggings" and face == "body" and y < h - 4:
                    continue
                for x in range(w):
                    c = get(tex, u + (w - 1 - x if mirrored else x), v + y)
                    if c[3] > 0:
                        pixels[(dx + x, dy + y)] = c
    return pixels


def stripes():
    cells = set()
    for i in range(4):     # two chevrons on the chest
        for row in (9, 14):
            cells |= {(4 + i, row + i), (11 - i, row + i)}
    cells |= {(x, 1) for x in range(4, 12)}                    # helmet brow
    cells |= {(x, y) for x in (0, 1, 2, 3, 12, 13, 14, 15) for y in (10, 11)}   # arm bands
    cells |= {(x, 24) for x in range(4, 12)}                   # knee band
    cells |= {(4, y) for y in range(21, 28)} | {(11, y) for y in range(21, 28)}   # down the outer side of the legs
    cells |= {(x, 30) for x in range(4, 12)}                   # boots
    return cells


def dots():
    rnd = random.Random(4)
    return {(rnd.randrange(16), rnd.randrange(32)): (rnd.random(), 0.6 + rnd.random() * 0.8) for _ in range(34)}


HEART = (7, 13)


# Veins: random walks out of the heart -> {(x, y): distance from the heart along the vein}
def veins():
    rnd = random.Random(9)
    out = {(7, 13): 0, (8, 13): 0, (7, 12): 0, (8, 12): 0}
    for dx, dy, n in ((-1, -1, 9), (1, -1, 9), (-1, 1, 14), (1, 1, 14), (0, -1, 12), (-1, 0, 8), (1, 0, 8)):
        x, y = HEART
        for step in range(1, n + 1):
            x += dx if rnd.random() < 0.7 else rnd.choice((-1, 0, 1))
            y += dy if rnd.random() < 0.7 else rnd.choice((-1, 0, 1))
            x, y = max(0, min(15, x)), max(0, min(31, y))
            out.setdefault((x, y), step)
    return out


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def luminance(c):
    return (0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2]) / 255.0


def in_mask(variant, x, y, masks):
    return (x, y) in masks["stripes" if variant in ("a", "b") else "dots" if variant == "c" else "veins"]


# Glow 0..1 of one doll pixel in frame t (0..1) for a variant.
def intensity(variant, x, y, t, masks):
    pulse = (1 - math.cos(2 * math.pi * t)) / 2
    if variant == "a":
        return pulse if (x, y) in masks["stripes"] else 0.0
    if variant == "b":
        if (x, y) not in masks["stripes"]:
            return 0.0
        front = (t * 1.4) % 1.4 - 0.2          # runs from the bottom (0) up to the top (1), with a short pause
        height = 1.0 - y / 31.0
        return max(0.0, 1.0 - abs(height - front) * 5.0) ** 1.5
    if variant == "c":
        if (x, y) not in masks["dots"]:
            return 0.0
        phase, speed = masks["dots"][(x, y)]
        return max(0.0, math.sin(2 * math.pi * (t * round(speed * 2) + phase))) ** 4
    if variant == "d":
        if (x, y) not in masks["veins"]:
            return 0.0
        d = masks["veins"][(x, y)]
        beat = 0.0
        for start in (0.0, 0.16):              # lub-dub
            age = t - start - d * 0.025
            beat = max(beat, math.exp(-((age % 1.0) * 9.0)) if age >= 0 else 0.0)
        return max(0.15, beat)
    return pulse * 0.75                         # e: the whole armor breathes


def frame(t, dolls, masks):
    cols = len(VARIANTS)
    width = cols * (16 + GAP) + GAP
    height = len(MATERIALS) * (32 + GAP) + GAP
    img = new_image(width * SCALE, height * SCALE)
    for x in range(width * SCALE):
        for y in range(height * SCALE):
            put(img, x, y, (*BACKGROUND, 255))
    for row, material in enumerate(MATERIALS):
        for col, variant in enumerate(VARIANTS):
            ox, oy = GAP + col * (16 + GAP), GAP + row * (32 + GAP)
            for x in range(16):
                for y in range(32):
                    c = dolls[material].get((x, y))
                    if c is None:
                        body = (x >= 4 and x < 12) or (8 <= y < 20)
                        if not body:
                            continue
                        c = (*SKIN, 255)
                        glow = 0.0
                    else:
                        glow = intensity(variant, x, y, t, masks)
                    rgb = c[:3]
                    if variant != "e" and in_mask(variant, x, y, masks):
                        rgb = lerp(rgb, SCULK_DARK, 0.75)    # at rest the trim is a dark sculk line, so it shows even on diamond
                    if glow > 0:
                        target = lerp(SCULK, SCULK_CORE, glow * 0.5) if variant != "e" else lerp(rgb, SCULK, 0.35 + 0.65 * luminance(rgb))
                        rgb = lerp(rgb, target, glow)
                    for sx in range(SCALE):
                        for sy in range(SCALE):
                            put(img, (ox + x) * SCALE + sx, (oy + y) * SCALE + sy, (*rgb, 255))
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    dolls = {m: doll(m) for m in MATERIALS}
    masks = {"stripes": stripes(), "dots": dots(), "veins": veins()}
    with tempfile.TemporaryDirectory() as tmp:
        names = []
        for i in range(FRAMES):
            name = os.path.join(tmp, f"f{i:02d}.png")
            write_png(frame(i / FRAMES, dolls, masks), name)
            names.append(name)
        labels = []
        for col, variant in enumerate(VARIANTS):
            x = (GAP + col * (16 + GAP)) * SCALE
            labels += ["-annotate", f"+{x}+{GAP * SCALE - 10}", LABELS[variant]]
        gif = os.path.join(OUT, "sculk_trim_navrhy.gif")
        subprocess.run(["convert", "-delay", "5", "-loop", "0", *names, "-fill", "white", "-pointsize", "16", *labels, gif], check=True)
        peak = os.path.join(OUT, "sculk_trim_navrhy_peak.png")
        subprocess.run(["convert", names[FRAMES // 2], "-fill", "white", "-pointsize", "16", *labels, peak], check=True)
    print("ok:", gif)


if __name__ == "__main__":
    main()
