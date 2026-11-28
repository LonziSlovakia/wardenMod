# Echo Sentinel as an echo golem (v1.6.5, Lonzi): dark teal stone body with spiral carvings, legs and arms, a square head
# with a face (eyes, a small pale nose), a rim around the top of the head and a soul cube on it.
#   echo_sentinel.png            the skin: eyes closed, the cube a calm cyan
#   echo_sentinel_watching.png   glow: eyes open (something is in range)
#   echo_sentinel_striking.png   glow: eyes open and the whole cube lit up (the attack)
#   ..._tired.png                the same glows dimmer (it shares the work with Sentinels close by)
# UV layout = EchoSentinelModel (64x64). Run: python3 tools/texgen/gen_echo_golem.py
import os
import random

from png import get, new_image, put, write_png

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
OUT = os.path.join(ROOT, "src/main/resources/assets/wardenheart/textures/entity")
SIZE = 64

# (name, u, v, w, h, d) - must match EchoSentinelModel.createBodyLayer
HEAD = ("head", 0, 0, 10, 8, 8)
CORE = ("core", 0, 16, 8, 8, 8)
RIM = ("rim", 0, 32, 12, 2, 10)
BODY = ("body", 0, 44, 10, 9, 6)
LEG = ("leg", 36, 0, 4, 5, 4)
ARM = ("arm", 36, 16, 3, 9, 3)
NOSE = ("nose", 52, 0, 2, 2, 1)

STONE = (74, 112, 118)        # lighter teal-grey stone, like the picture
STONE_DARK = (62, 96, 102)
STONE_LIGHT = (88, 128, 134)
CARVING = (40, 64, 70)
CARVING_LIT = (110, 200, 200)
RIM_COLOR = (52, 76, 82)
ACCENT = (110, 225, 222)
CORE_CALM = (72, 168, 170)
CORE_EDGE = (150, 225, 220)
EYE_LID = (20, 33, 37)
EYE_WHITE = (226, 240, 236)
EYE_PUPIL = (60, 190, 200)
NOSE_COLOR = (196, 214, 210)


# The six faces of a box in Minecraft's cube UV layout: name -> (x, y, width, height).
def faces(box):
    _, u, v, w, h, d = box
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
            "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def fill(img, rect, pick):
    x0, y0, w, h = rect
    for y in range(h):
        for x in range(w):
            put(img, x0 + x, y0 + y, (*pick(x, y, w, h), 255))


# Rough stone: a little random light and dark, darker toward the edges of a face.
def stone(rng):
    def pick(x, y, w, h):
        r = rng.random()
        base = STONE_LIGHT if r < 0.08 else STONE_DARK if r < 0.18 else STONE  # only a little grain
        edge = x in (0, w - 1) or y in (0, h - 1)
        return tuple(int(c * 0.85) for c in base) if edge else base
    return pick


# A small square spiral carved into a face, like the Ancient City's carvings; a few of its cells faintly lit.
def spiral(img, x0, y0, rng):
    cells = [(0, 0), (1, 0), (2, 0), (3, 0), (4, 0), (4, 1), (4, 2), (4, 3), (4, 4), (3, 4), (2, 4), (1, 4), (0, 4), (0, 3), (0, 2), (1, 2), (2, 2)]
    for i, (x, y) in enumerate(cells):
        put(img, x0 + x, y0 + y, (*(CARVING_LIT if rng.random() < 0.18 else CARVING), 255))


def paint_box(img, box, pick):
    for rect in faces(box).values():
        fill(img, rect, pick)


def skin_texture():
    rng = random.Random(7)
    img = new_image(SIZE, SIZE)
    for box in (HEAD, BODY, LEG, ARM):
        paint_box(img, box, stone(rng))
    paint_box(img, RIM, lambda x, y, w, h: RIM_COLOR if y else STONE_LIGHT)
    for side in ("front", "back", "left", "right"):  # cyan accents on the rim, as on the picture
        fx, fy, fw, fh = faces(RIM)[side]
        for x in (1, fw - 2):
            put(img, fx + x, fy + 1, (*ACCENT, 255))
    paint_box(img, CORE, core_calm)
    paint_box(img, NOSE, lambda x, y, w, h: NOSE_COLOR)
    # carvings: two spirals on the chest, one on the back, one on each side of the head
    bx, by, _, _ = faces(BODY)["front"]
    spiral(img, bx + 0, by + 2, rng)
    spiral(img, bx + 5, by + 2, rng)
    bx, by, _, _ = faces(BODY)["back"]
    spiral(img, bx + 2, by + 2, rng)
    for side in ("left", "right"):
        hx, hy, _, _ = faces(HEAD)[side]
        spiral(img, hx + 1, hy + 2, rng)
    # face: brow line, closed eyes (a dark lid), the mouth line
    hx, hy, hw, hh = faces(HEAD)["front"]
    for x in range(1, hw - 1):
        put(img, hx + x, hy + 1, (*CARVING, 255))
    for ex in EYES:
        for x in range(ex, ex + 3):
            put(img, hx + x, hy + 3, (*EYE_LID, 255))
            put(img, hx + x, hy + 4, (*EYE_LID, 255))
    for x in range(3, 7):
        put(img, hx + x, hy + 7, (*CARVING, 255))
    return img


EYES = (1, 6)  # x of each eye on the head's front face (3 wide, rows 3-4)


def core_calm(x, y, w, h):
    edge = x in (0, w - 1) or y in (0, h - 1)
    return CORE_EDGE if edge else CORE_CALM


# Glow overlay: open eyes - a pale slit with a cyan pupil.
def open_eyes(img, strength):
    hx, hy, _, _ = faces(HEAD)["front"]
    for ex in EYES:
        for x in range(ex, ex + 3):
            put(img, hx + x, hy + 3, (*dim(EYE_WHITE, strength), 255))
            put(img, hx + x, hy + 4, (*dim(EYE_WHITE if x != ex + 1 else EYE_PUPIL, strength), 255))


# Glow overlay: the soul cube lit up - bright edges, a glowing heart in the middle of every face.
def lit_core(img, strength):
    def pick(x, y, w, h):
        cx, cy = abs(x - (w - 1) / 2) / (w / 2), abs(y - (h - 1) / 2) / (h / 2)
        t = max(cx, cy)
        color = (255, 255, 255) if t < 0.3 else (170, 255, 250) if t < 0.65 else (90, 230, 235) if t < 0.9 else (200, 255, 252)
        return dim(color, strength)
    paint_box(img, CORE, pick)


def dim(color, strength):
    return tuple(int(c * strength) for c in color)


def glow(eyes, core, strength):
    img = new_image(SIZE, SIZE)
    if core:
        lit_core(img, strength)
    if eyes:
        open_eyes(img, strength)
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    write_png(skin_texture(), os.path.join(OUT, "echo_sentinel.png"))
    write_png(glow(True, False, 1.0), os.path.join(OUT, "echo_sentinel_watching.png"))
    write_png(glow(True, True, 1.0), os.path.join(OUT, "echo_sentinel_striking.png"))
    write_png(glow(True, False, 0.45), os.path.join(OUT, "echo_sentinel_watching_tired.png"))
    write_png(glow(True, True, 0.45), os.path.join(OUT, "echo_sentinel_striking_tired.png"))


if __name__ == "__main__":
    main()
