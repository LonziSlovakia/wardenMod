# Sculk Hound and Frost Hound skins, redrawn 12-15 (Lonzi: "vylepšiť grafiku"). Same wolf model, so the drawing follows the
# vanilla wolf_tame UV map (64x32): the fur shading comes from the wolf, on top of it structured details instead of random specks.
# Variants for Lonzi to pick: a / b (frost c = a + b's stripe). In the mod: sculk a, frost c.
# Run: python3 tools/texgen/gen_hounds.py <sculk a|b> <frost a|b|c>
import os
import random
import sys
import zipfile

sys.path.insert(0, os.path.dirname(__file__))
from png import get, new_image, put, read_png, write_png

MC_JAR = os.environ.get("MC_JAR", "/mnt/c/Users/lonzi/.gradle/caches/fabric-loom/26.2/minecraft-client.jar")
TEX = os.path.join(os.path.dirname(__file__), "..", "..", "src/main/resources/assets/wardenheart/textures/entity")

# Faces of the wolf model on its 64x32 texture: (x, y, w, h). Body and mane are turned 90 degrees in the model,
# so their "north" face is the back of the wolf and their "south" face the belly.
HEAD_FRONT = (4, 4, 6, 6)
HEAD_TOP = (4, 0, 6, 4)
EARS = (16, 14, 6, 3)
SNOUT_FRONT = (4, 14, 3, 3)
SNOUT_TOP = (4, 10, 3, 4)
BODY_BACK = (24, 20, 6, 9)
BODY_SIDES = ((18, 20, 6, 9), (30, 20, 6, 9))
BODY_BELLY = (36, 20, 6, 9)
MANE_BACK = (28, 7, 8, 6)
MANE_SIDES = ((21, 7, 7, 6), (36, 7, 7, 6))
MANE_BELLY = (43, 7, 8, 6)
LEGS = (0, 20, 8, 8)
PAWS = (0, 26, 8, 2)
TAIL = (9, 20, 8, 8)
TAIL_TIP = (9, 25, 8, 3)
TAIL_END = (13, 18, 2, 2)
EYES = ((4, 6), (5, 6), (8, 6), (9, 6))


def cells(rect):
    x0, y0, w, h = rect
    return [(x, y) for y in range(y0, y0 + h) for x in range(x0, x0 + w)]


def lum(wolf, x, y):
    r, g, b, a = get(wolf, x, y)
    return (r + g + b) / 765.0 if a else None


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


# Recolors the whole wolf along a dark -> light ramp of the hound, keeping the fur's shading.
def base(wolf, dark, light, contrast=1.0):
    skin = new_image(wolf["w"], wolf["h"])
    for y in range(wolf["h"]):
        for x in range(wolf["w"]):
            v = lum(wolf, x, y)
            if v is not None:
                put(skin, x, y, lerp(dark, light, min(1.0, max(0.0, 0.5 + (v - 0.55) * 1.6 * contrast))))
    return skin


# Column k blocks down from the spine on a flank face (the body and mane are turned, so the spine is a side edge of the face).
def spine_x(x0, w, k):
    return x0 + k if x0 in (18, 21) else x0 + w - 1 - k


def paint(img, rect, color, glow=None, glow_color=None):
    for x, y in cells(rect):
        put(img, x, y, color)
        if glow is not None:
            put(glow, x, y, glow_color or color)


def tint(img, rect, color, t):
    for x, y in cells(rect):
        c = get(img, x, y)
        if c[3]:
            put(img, x, y, lerp(c, color, t))


# Sculk Hound a: a warden-like hound - pale bone ribs on the flanks with soul light between them, a glowing vein along
# the spine, glowing ear tips (the warden's "antlers") and tail tip, a dark muzzle and paws.
def sculk_a(wolf):
    skin, glow = base(wolf, (6, 16, 22), (24, 78, 88)), new_image(64, 32)
    vein, bright, bone = (20, 140, 150, 255), (90, 245, 240, 255), (196, 200, 184, 255)
    for x0, y0, w, h in (BODY_BACK, MANE_BACK):
        mid = x0 + w // 2 - 1
        for y in range(y0, y0 + h):
            for x in (mid, mid + 1):
                put(skin, x, y, bright if (y + x) % 4 == 0 else vein)
                if (y + x) % 4 == 0:
                    put(glow, x, y, bright)
    for x0, y0, w, h in BODY_SIDES:
        for i, y in enumerate(range(y0 + 1, y0 + h - 1, 2)):   # 4 ribs along the flank, from the spine down
            length = 4 if i in (1, 2) else 3
            for k in range(length):
                put(skin, spine_x(x0, w, k), y, bone)
            soul = (spine_x(x0, w, 2), y + 1)
            if y + 1 < y0 + h:
                put(skin, *soul, (40, 210, 220, 255))
                put(glow, *soul, (60, 235, 240, 255))
    for x, y in cells(EARS):
        if y == EARS[1] and get(skin, x, y)[3]:
            put(skin, x, y, bright)
            put(glow, x, y, bright)
    tint(skin, SNOUT_FRONT, (4, 8, 10), 0.75)
    tint(skin, SNOUT_TOP, (4, 8, 10), 0.4)
    tint(skin, PAWS, (3, 6, 8), 0.8)
    tint(skin, BODY_BELLY, (3, 8, 10), 0.5)
    for x, y in cells(TAIL_TIP) + cells(TAIL_END):
        if get(skin, x, y)[3]:
            put(skin, x, y, vein if y < 27 else bright)
            put(glow, x, y, bright if y >= 26 or y < 20 else vein)
    eyes(skin, glow, (170, 255, 250, 255), (6, 14, 18, 255))
    return skin, glow


# Sculk Hound b: a "catalyst" hound - darker, with clusters of glowing sculk spots on flanks and shoulders like the
# catalyst's, a dotted spine, and no bones.
def sculk_b(wolf):
    rnd = random.Random(15)
    skin, glow = base(wolf, (5, 12, 16), (18, 60, 70)), new_image(64, 32)
    dim, bright = (18, 120, 132, 255), (80, 240, 236, 255)
    for rect in BODY_SIDES + MANE_SIDES:
        x0, y0, w, h = rect
        for _ in range(3):
            cx, cy = x0 + rnd.randint(1, w - 2), y0 + rnd.randint(1, h - 2)
            for dx, dy in ((0, 0), (1, 0), (0, 1), (-1, 0), (0, -1)):
                x, y = cx + dx, cy + dy
                if x0 <= x < x0 + w and y0 <= y < y0 + h:
                    centre = dx == 0 and dy == 0
                    put(skin, x, y, bright if centre else dim)
                    put(glow, x, y, bright if centre else dim)
    for x0, y0, w, h in (BODY_BACK, MANE_BACK):
        for y in range(y0, y0 + h, 2):
            put(skin, x0 + w // 2, y, bright)
            put(glow, x0 + w // 2, y, bright)
    tint(skin, SNOUT_FRONT, (3, 6, 8), 0.7)
    tint(skin, PAWS, (3, 6, 8), 0.7)
    for x, y in cells(TAIL_END):
        put(skin, x, y, bright)
        put(glow, x, y, bright)
    eyes(skin, glow, (170, 255, 250, 255), (4, 10, 12, 255))
    return skin, glow


# Frost Hound a: a polar hound - snow-white fur, blue-grey underside and paws, short icicles hanging from the spine
# down the flanks, icy blue ear tips and tail tip that glow faintly.
def frost_a(wolf):
    skin, glow = base(wolf, (168, 196, 222), (250, 253, 255), 0.8), new_image(64, 32)
    ice, deep, tip = (150, 205, 240, 255), (96, 150, 200, 255), (175, 235, 255, 255)
    for x0, y0, w, h in BODY_SIDES + MANE_SIDES:
        # a flank face runs along the body top to bottom; the spine is its left (18, 21) or right edge (30, 36)
        for y in range(y0, y0 + h):
            length = (1, 3, 2, 1, 2, 3, 1)[(y - y0) % 7]
            for k in range(length):
                put(skin, spine_x(x0, w, k), y, ice if k < length - 1 else deep)
    tint(skin, BODY_BELLY, (120, 160, 200), 0.45)
    tint(skin, MANE_BELLY, (120, 160, 200), 0.3)
    tint(skin, PAWS, (110, 150, 190), 0.55)
    for x, y in cells(EARS):
        if y == EARS[1] and get(skin, x, y)[3]:
            put(skin, x, y, tip)
            put(glow, x, y, tip)
    for x, y in cells(TAIL_TIP) + cells(TAIL_END):
        if get(skin, x, y)[3] and (y >= 26 or y < 20):
            put(skin, x, y, tip)
            put(glow, x, y, tip)
    eyes(skin, glow, (200, 248, 255, 255), (40, 70, 110, 255))
    return skin, glow


# Frost Hound b: a glacier hound - pale ice-blue fur with a thick white snow collar (mane), darker blue cracks
# across the flanks that glow faintly, white paws.
def frost_b(wolf):
    skin, glow = base(wolf, (120, 165, 205), (215, 238, 252), 0.9), new_image(64, 32)
    crack, light = (70, 130, 190, 255), (190, 240, 255, 255)
    for rect in (MANE_BACK, MANE_BELLY) + MANE_SIDES:
        tint(skin, rect, (252, 254, 255), 0.7)
    for x0, y0, w, h in BODY_SIDES:
        path = [(1, 1), (2, 2), (2, 3), (3, 4), (2, 5), (3, 6), (4, 7)]
        for dx, dy in path:
            x = spine_x(x0, w, dx)
            put(skin, x, y0 + dy, crack)
            put(glow, x, y0 + dy, (90, 170, 230, 255))
    for x0, y0, w, h in (BODY_BACK,):
        for y in range(y0, y0 + h):
            put(skin, x0 + w // 2, y, light)
    tint(skin, PAWS, (250, 252, 255), 0.8)
    eyes(skin, glow, (200, 248, 255, 255), (30, 60, 100, 255))
    return skin, glow


# Frost Hound c (Lonzi 12-15: "a" with the stripe on the flank from "b"): polar icicles plus a faintly glowing ice-blue crack
# running diagonally down each flank.
def frost_c(wolf):
    skin, glow = frost_a(wolf)
    for x0, y0, w, h in BODY_SIDES:
        for dx, dy in ((1, 1), (2, 2), (2, 3), (3, 4), (2, 5), (3, 6), (4, 7)):
            x = spine_x(x0, w, dx)
            put(skin, x, y0 + dy, (70, 130, 190, 255))
            put(glow, x, y0 + dy, (90, 170, 230, 255))
    return skin, glow


# Glowing eyes with a dark socket pixel row under them.
def eyes(skin, glow, eye, socket):
    for x, y in EYES:
        put(skin, x, y, eye)
        put(glow, x, y, eye)
        put(skin, x, y + 1, lerp(get(skin, x, y + 1), socket, 0.5))


SCULK = {"a": sculk_a, "b": sculk_b}
FROST = {"a": frost_a, "b": frost_b, "c": frost_c}


def write(name, skin_glow):
    skin, glow = skin_glow
    write_png(skin, os.path.join(TEX, name + ".png"))
    write_png(glow, os.path.join(TEX, name + "_glow.png"))


if __name__ == "__main__":
    wolf = read_png(zipfile.ZipFile(MC_JAR).read("assets/minecraft/textures/entity/wolf/wolf_tame.png"))
    write("sculk_hound", SCULK[sys.argv[1]](wolf))
    write("frost_hound", FROST[sys.argv[2]](wolf))
    print("ok: sculk", sys.argv[1], "frost", sys.argv[2])
