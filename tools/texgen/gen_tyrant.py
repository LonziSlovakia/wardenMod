# Sculk Tyrant skin (12-15, Lonzi's picture): dark sculk body with lighter sculk specks, a bone ribcage on the chest around a glowing
# heart, a skull-like face (dark sockets, cyan eyes, bone teeth), bone horns, spines and shoulder plates, bone kneecaps, and dark
# stone fists with bone knuckles and glowing cracks.
#   sculk_tyrant.png        the skin
#   sculk_tyrant_glow.png   what glows while it is awake (eyes, heart, veins, cracks, specks)
# UV layout = SculkTyrantModel (128x64). Run: python3 tools/texgen/gen_tyrant.py
import os
import random

from png import new_image, put, write_png

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
OUT = os.path.join(ROOT, "src/main/resources/assets/wardenheart/textures/entity")
W, H = 128, 64

# (u, v, w, h, d) - must match SculkTyrantModel.createBodyLayer
BODY = (0, 0, 16, 16, 9)
HEAD = (52, 0, 8, 8, 8)
HORN = (86, 0, 2, 6, 2)
HORN_TIP = (96, 0, 2, 4, 2)
SPINE = (106, 0, 2, 5, 2)
LEG = (0, 26, 6, 14, 6)
FIST = (26, 26, 8, 8, 8)
SHOULDER = (60, 26, 6, 5, 8)

SCULK = (12, 40, 50)
SCULK_DARK = (6, 24, 31)
SCULK_LIGHT = (20, 62, 74)
BONE = (222, 218, 196)
BONE_SHADE = (184, 178, 152)
BONE_DARK = (140, 136, 114)
STONE = (46, 50, 60)
STONE_DARK = (30, 32, 40)
STONE_LIGHT = (62, 66, 78)
SOCKET = (4, 8, 12)
CYAN = (41, 223, 235)
CYAN_LIGHT = (170, 252, 255)
CYAN_DARK = (20, 140, 160)


# The six faces of a box in Minecraft's cube UV layout: name -> (x, y, width, height).
def faces(box):
    u, v, w, h, d = box
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
            "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def fill(img, rect, pick):
    x0, y0, w, h = rect
    for y in range(h):
        for x in range(w):
            c = pick(x, y, w, h)
            if c is not None:
                put(img, x0 + x, y0 + y, (*c, 255))


def paint_box(img, box, pick):
    for rect in faces(box).values():
        fill(img, rect, pick)


# Grainy material: mostly base, some dark and light pixels, edges a little darker.
def grain(rng, base, dark, light, light_chance=0.12, dark_chance=0.18):
    def pick(x, y, w, h):
        r = rng.random()
        c = light if r < light_chance else dark if r < light_chance + dark_chance else base
        if x in (0, w - 1) or y in (0, h - 1):
            c = tuple(int(v * 0.82) for v in c)
        return c
    return pick


# Bone: light on top, darker toward the bottom of the face.
def bone(x, y, w, h):
    return BONE if y < h * 0.4 else BONE_SHADE if y < h * 0.8 else BONE_DARK


def skin():
    rng = random.Random(15)
    img = new_image(W, H)
    glow = new_image(W, H)
    sculk = grain(rng, SCULK, SCULK_DARK, SCULK_LIGHT)
    for box in (BODY, HEAD, LEG):
        paint_box(img, box, sculk)
    for box in (HORN, HORN_TIP, SPINE, SHOULDER):
        paint_box(img, box, bone)
    paint_box(img, FIST, grain(rng, STONE, STONE_DARK, STONE_LIGHT))

    # glowing sculk specks all over the body, head and legs (skin a lighter cyan, glow layer the bright one)
    for box in (BODY, HEAD, LEG):
        for name, (x0, y0, w, h) in faces(box).items():
            for _ in range(max(1, w * h // 22)):
                x, y = x0 + rng.randrange(w), y0 + rng.randrange(h)
                put(img, x, y, (*CYAN_DARK, 255))
                put(glow, x, y, (*CYAN, 255))

    # chest: ribcage around a heart
    fx, fy, fw, fh = faces(BODY)["front"]
    for row in (3, 6, 9):
        for x in range(2, fw - 2):
            if abs(x - fw / 2 + 0.5) > 2.0:
                put(img, fx + x, fy + row, (*(BONE if row < 8 else BONE_SHADE), 255))
                put(img, fx + x, fy + row + 1, (*BONE_DARK, 255))
    for y in range(2, 12):   # sternum
        put(img, fx + 7, fy + y, (*BONE_SHADE, 255))
        put(img, fx + 8, fy + y, (*BONE, 255))
    for x, y, c in ((6, 5, CYAN), (9, 5, CYAN), (6, 6, CYAN_LIGHT), (7, 6, CYAN_LIGHT), (8, 6, CYAN_LIGHT), (9, 6, CYAN),
                    (6, 7, CYAN), (7, 7, CYAN_LIGHT), (8, 7, CYAN), (9, 7, CYAN), (7, 8, CYAN), (8, 8, CYAN)):
        put(img, fx + x, fy + y, (*c, 255))
        put(glow, fx + x, fy + y, (*c, 255))
    # veins from the heart, out over the chest and back
    for side in (-1, 1):
        x, y = (7 if side < 0 else 8), 8
        for _ in range(7):
            x += side
            y += rng.choice((0, 1, 1))
            if 0 <= x < fw and y < fh:
                put(img, fx + x, fy + y, (*CYAN_DARK, 255))
                put(glow, fx + x, fy + y, (*CYAN, 255))
    bx, by, bw, bh = faces(BODY)["back"]
    for y in range(1, bh - 1):   # spine line on the back
        put(img, bx + bw // 2, by + y, (*BONE_DARK, 255))

    # face: dark sockets with cyan eyes, a bone jaw with teeth
    hx, hy, hw, hh = faces(HEAD)["front"]
    for x in range(hw):
        put(img, hx + x, hy + 1, (*SCULK_DARK, 255))   # brow
    for ex in (1, 5):
        for dx in range(2):
            put(img, hx + ex + dx, hy + 2, (*SOCKET, 255))
            put(img, hx + ex + dx, hy + 3, (*SOCKET, 255))
        put(img, hx + ex + 1, hy + 3, (*CYAN, 255))
        put(glow, hx + ex + 1, hy + 3, (*CYAN, 255))
        put(img, hx + ex, hy + 3, (*CYAN_LIGHT, 255))
        put(glow, hx + ex, hy + 3, (*CYAN_LIGHT, 255))
    for x in range(1, hw - 1):
        put(img, hx + x, hy + 5, (*BONE, 255) if x % 2 else (*SOCKET, 255))   # teeth
        put(img, hx + x, hy + 6, (*BONE_SHADE, 255))
        put(img, hx + x, hy + 7, (*BONE_DARK, 255))
    for name in ("left", "right"):   # bone jaw along the sides
        x0, y0, w, h = faces(HEAD)[name]
        for x in range(w):
            put(img, x0 + x, y0 + h - 2, (*BONE_SHADE, 255))
            put(img, x0 + x, y0 + h - 1, (*BONE_DARK, 255))

    # legs: bone kneecaps on the front
    lx, ly, lw, lh = faces(LEG)["front"]
    for x in range(1, lw - 1):
        for y in range(5, 8):
            put(img, lx + x, ly + y, (*(BONE if y == 5 else BONE_SHADE), 255))

    # fists: bone knuckles on the front, glowing cracks on every face
    kx, ky, kw, kh = faces(FIST)["front"]
    for x in range(kw):
        put(img, kx + x, ky + 1, (*(BONE if x % 2 == 0 else BONE_SHADE), 255))
        put(img, kx + x, ky + 2, (*(BONE_SHADE if x % 2 == 0 else BONE_DARK), 255))
        put(img, kx + x, ky + 3, (*STONE_DARK, 255))
    for name, (x0, y0, w, h) in faces(FIST).items():
        x, y = rng.randrange(1, w - 1), (4 if name == "front" else rng.randrange(1, h - 2))
        for _ in range(5):
            if 0 <= x < w and 0 <= y < h:
                put(img, x0 + x, y0 + y, (*CYAN_DARK, 255))
                put(glow, x0 + x, y0 + y, (*CYAN, 255))
            x += rng.choice((-1, 0, 1))
            y += 1

    # shoulder plates: a dark rim, the soul flames burn on top (particles)
    sx, sy, sw, sh = faces(SHOULDER)["top"]
    for x in range(1, sw - 1):
        for y in range(2, sh - 2):
            put(img, sx + x, sy + y, (*SCULK_DARK, 255))
    for x in range(2, sw - 2):
        for y in range(3, sh - 3):
            put(img, sx + x, sy + y, (*CYAN_DARK, 255))
            put(glow, sx + x, sy + y, (60, 140, 255, 255))   # soul-blue embers under the flames
    return img, glow


def main():
    img, glow = skin()
    write_png(img, os.path.join(OUT, "sculk_tyrant.png"))
    write_png(glow, os.path.join(OUT, "sculk_tyrant_glow.png"))
    print("ok: sculk_tyrant + glow")


if __name__ == "__main__":
    main()
