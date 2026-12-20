# Sculk armor trim in the game (12-20 second round, Lonzi chose from the 3x3 matrix: bottom right = "srdce a žilky" × "zo srdca"):
# a heart on the chest, veins grow out of it over all armor pieces; lub-dub from the heart, the light runs out along the veins.
# Uses the pattern and the animation of gen_sculk_trim_matrix.py, drawn into the armor textures' UV instead of the 4-view doll.
# Always sculk colours (not the trim material's colour, like in the mockup): SculkTrimMixin uses these textures without a palette
# and swaps them by time (FRAMES frames, FRAME_MILLIS each - one heartbeat every 1.2 s).
# Pixels only where every vanilla armor (iron, gold, diamond, netherite) has a pixel, so nothing floats next to the armor.
#   textures/trims/entity/humanoid/sculk_<i>.png, textures/trims/entity/humanoid_leggings/sculk_<i>.png (i = 0..FRAMES-1)
#   textures/item/sculk_armor_trim_smithing_template.png - the vanilla Ward template recoloured to sculk, with a small heart
# Run: python3 tools/texgen/gen_sculk_trim.py
import glob
import os
import zipfile

os.environ.setdefault("MC_JAR", "/mnt/c/Users/lonzi/.gradle/caches/fabric-loom/26.4.1/minecraft-client.jar")
import gen_sculk_trim_matrix as m
from png import get, new_image, put, read_png, write_png

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
TEX = os.path.join(ROOT, "src/main/resources/assets/wardenheart/textures")
FRAMES = 16          # SculkTrimMixin.FRAMES
MASK_MATERIALS = ["iron", "gold", "diamond", "netherite"]
LAYERS = {"humanoid": "humanoid", "humanoid_leggings": "humanoid_leggings"}
OWN_PARTS = ["head", "body", "right_arm", "right_leg"]   # the left limbs share the right limbs' UV (mirrored)


def vanilla(path):
    return read_png(zipfile.ZipFile(m.MC_JAR).read(f"assets/minecraft/textures/{path}.png"))


# True where every masking material has an armor pixel in this layer.
def mask(layer):
    textures = [vanilla(f"entity/equipment/{layer}/{material}") for material in MASK_MATERIALS]
    return lambda u, v: all(get(t, u, v)[3] > 0 for t in textures)


# Every side-face texture pixel of the parts: (u, v, element, fake doll pixel for intensity()).
def pattern_pixels(veins):
    out = []
    for part in OWN_PARTS:
        (u0, v0), (w, h, d), _, kind, _ = m.PARTS[part]
        for face in ("front", "left", "back", "right"):
            for i in range(m.face_width(part, face)):
                for ly in range(h):
                    s = m.s_of(part, face, i)
                    element = veins[kind].get((m.pattern_s(part, s), ly))
                    if element is not None:
                        px = {"part": part, "pos": m.model_pos(part, s, ly)}
                        out.append((m.tex_u(part, face, i), v0 + d + ly, element, px))
    return out


def colour(g):
    rgb = m.lerp(m.SCULK_DARK, m.lerp(m.SCULK, m.SCULK_CORE, g * 0.5), g)
    return (*rgb, 255)


def write_frames(pixels):
    for layer in LAYERS:
        folder = os.path.join(TEX, "trims/entity", layer)
        os.makedirs(folder, exist_ok=True)
        for old in glob.glob(os.path.join(folder, "sculk_*.png")):
            os.remove(old)
        inside = mask(layer)
        for f in range(FRAMES):
            img = new_image(64, 32)
            for u, v, element, px in pixels:
                if inside(u, v):
                    put(img, u, v, colour(m.intensity("heart", px, element, f / FRAMES)))
            write_png(img, os.path.join(folder, f"sculk_{f}.png"))


HEART_ICON = [(6, 7), (8, 7), (5, 8), (6, 8), (7, 8), (8, 8), (9, 8), (6, 9), (7, 9), (8, 9), (7, 10)]


# The Ward template recoloured by brightness into sculk tones, a glowing heart on the tablet.
def write_icon():
    ward = vanilla("item/ward_armor_trim_smithing_template")
    tones = [(6, 30, 38), (12, 62, 72), (22, 110, 118), (52, 178, 170), (120, 236, 214), (200, 255, 242)]
    img = new_image(16, 16)
    for y in range(16):
        for x in range(16):
            r, g, b, a = get(ward, x, y)
            if a == 0:
                continue
            light = (r * 0.3 + g * 0.59 + b * 0.11) / 255
            put(img, x, y, (*tones[min(len(tones) - 1, int(light * len(tones)))], a))
    for x, y in HEART_ICON:
        if get(img, x, y)[3] > 0:
            put(img, x, y, (190, 255, 240, 255) if (x, y) in ((6, 8), (7, 9)) else (41, 223, 235, 255))
    write_png(img, os.path.join(TEX, "item/sculk_armor_trim_smithing_template.png"))


def main():
    pixels = pattern_pixels(m.veins())
    write_frames(pixels)
    write_icon()
    print(f"ok: sculk trim, {FRAMES} frames x {len(LAYERS)} layers, {len(pixels)} vein pixels + template icon")


if __name__ == "__main__":
    main()
