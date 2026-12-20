# Sculk Tyrant spawn egg (12-20 Lonzi: "sculk like monster s rohami dole a troma očami"), drawn like the Colossus egg
# (gen_colossus_egg: same egg shape, light and outline): bone horns hanging DOWN along both sides of the egg, three glowing eyes
# (the middle one higher), soul fire tufts on the shoulders, the glowing chest core. 6 frames: the specks blink, the core beats.
# Run: python3 tools/texgen/gen_tyrant_egg.py
import os

import gen_colossus_egg as egg
from png import get, new_image, put, write_png

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
OUT = os.path.join(ROOT, "src/main/resources/assets/wardenheart/textures/item/sculk_tyrant_spawn_egg.png")
COLORS = dict(egg.COLORS, F=(40, 190, 230, 255), f2=(120, 235, 255, 255), m=(120, 150, 96, 255))

# left horn: a bone knob at the top of the head, hanging down past the cheek (the right one is mirrored, in shadow)
HORN_LEFT = [(4, 3, "c"), (3, 3, "c"), (3, 4, "d"), (2, 5, "c"), (2, 6, "d"), (2, 7, "d"), (2, 8, "e"), (2, 9, "e"), (3, 10, "m")]
EYES = [(5, 6, "G"), (6, 6, "W"), (7, 5, "W"), (8, 5, "W"), (9, 6, "W"), (10, 6, "G")]
FIRE = [(1, 6, "F"), (1, 5, "f2"), (14, 6, "F"), (14, 5, "f2")]
CORE = [(7, 10, "G"), (8, 10, "G"), (7, 11, "W"), (8, 11, "G")]
SPECKS = [(5, 13), (10, 13), (11, 9), (4, 9)]


def build():
    grid = [[egg.egg_shade(x, y) if egg.inside(x, y) else None for x in range(16)] for y in range(16)]
    grid[4][6] = "7"
    for x, y in SPECKS:
        grid[y][x] = "G"
    for x, y, ch in HORN_LEFT:
        grid[y][x] = ch
        grid[y][15 - x] = {"c": "d", "d": "e", "e": "b", "b": "b", "m": "m"}[ch]
    for x, y, ch in EYES + FIRE + CORE:
        grid[y][x] = ch
    for x in range(5, 11):   # the mouth under the eyes
        grid[8][x] = "f"
    return grid


def frames():
    grid = build()
    out = new_image(16, 16 * len(egg.SPECK_CURVE))
    for f in range(len(egg.SPECK_CURVE)):
        img = egg.draw(grid, COLORS)
        for i, (x, y) in enumerate(SPECKS):
            put(img, x, y, egg.SPECK_LEVELS[egg.SPECK_CURVE[(f + i * 2) % len(egg.SPECK_CURVE)]] + (255,))
        if f in (0, 2):
            for x, y, ch in CORE:
                put(img, x, y, egg.HEART_BEAT + (255,))
        for y in range(16):
            for x in range(16):
                put(out, x, 16 * f + y, get(img, x, y))
    return out


if __name__ == "__main__":
    write_png(frames(), OUT)
    with open(OUT + ".mcmeta", "w", newline="\n") as fh:
        fh.write(egg.MCMETA)
    print("ok:", OUT)
