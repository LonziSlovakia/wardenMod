# Sculk Colossus spawn egg (16x16), drawn like the 26.4 vanilla eggs: egg body lit from the top left,
# outline a darker shade of the body (never black at the top), the mob's look on it
# (bone horns, glowing eyes, ribs, glowing heart).
# Run: python3 tools/texgen/gen_colossus_egg.py <variant> <out.png>   (variant: a, b) - animated strip + .mcmeta
import sys

from png import get, new_image, put, write_png

COLORS = {
    "K": (1, 1, 3, 255),        # outline bottom right
    "k": (8, 22, 30, 255),      # outline top left
    "f": (10, 16, 22, 255),     # shadow
    "3": (14, 30, 38, 255),     # dark body
    "4": (6, 46, 55, 255),      # body
    "8": (3, 65, 80, 255),      # lit body
    "5": (5, 98, 93, 255),      # highlight
    "7": (0, 146, 149, 255),    # shine
    "G": (41, 223, 235, 255),   # glow
    "W": (170, 252, 255, 255),  # glow centre
    "c": (209, 214, 182, 255),  # bone light
    "d": (162, 175, 134, 255),  # bone
    "e": (129, 153, 136, 255),  # bone shade
    "b": (85, 92, 98, 255),     # bone root
}

# egg rows: y -> (first x, last x); vanilla egg shape moved one pixel down to leave room for the horns
EGG = {2: (6, 9), 3: (5, 10), 4: (4, 11), 5: (3, 12), 6: (3, 12), 7: (2, 13), 8: (2, 13), 9: (2, 13),
       10: (2, 13), 11: (2, 13), 12: (2, 13), 13: (3, 12), 14: (4, 11), 15: (5, 10)}
CENTER = (7.5, 8.5)

HORN_LEFT = [(3, 5, "e"), (2, 5, "d"), (2, 4, "c"), (1, 4, "d"), (1, 3, "c"), (2, 3, "e"), (1, 2, "c"), (2, 1, "c"), (0, 3, "b"), (0, 2, "b")]
EYES = [(5, 5, "G"), (6, 5, "W"), (9, 5, "W"), (10, 5, "G")]
HEART = [".G..G.", "7GWGG7", ".7GG7.", "..77.."]  # drawn from (5, 8)
RIBS = [(3, 9, "c"), (4, 9, "c"), (5, 9, "d"), (3, 11, "d"), (4, 11, "d"), (5, 11, "e"),
        (10, 9, "d"), (11, 9, "d"), (12, 9, "e"), (10, 11, "e"), (11, 11, "e"), (12, 11, "b")]
SPECKS = [(4, 7), (11, 7), (4, 13), (11, 13), (8, 14)]


# True when (x, y) is inside the egg.
def inside(x, y):
    return y in EGG and EGG[y][0] <= x <= EGG[y][1]


# Letter for one egg pixel: outline on the edge, otherwise a shade from the light coming from the top left.
def egg_shade(x, y):
    if not all(inside(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
        return "k" if (x - CENTER[0]) + (y - CENTER[1]) < 1 else "K"
    if not (inside(x + 1, y) and inside(x, y + 1) and inside(x + 1, y + 1)):
        return "f"
    light = -((x - CENTER[0]) * 0.55 + (y - CENTER[1]) * 0.85) / 6.0
    return "5" if light > 0.3 else "8" if light > 0.0 else "4" if light > -0.4 else "3"


# Grid of letters (None = transparent) with the egg and the features of the chosen variant.
def build(variant):
    grid = [[egg_shade(x, y) if inside(x, y) else None for x in range(16)] for y in range(16)]
    grid[4][6] = grid[5][4] = "7"  # shine, like the light spot on vanilla eggs
    for x, y in SPECKS:
        grid[y][x] = "G"
    for x, y, ch in HORN_LEFT:
        grid[y][x] = ch
        grid[y][15 - x] = {"c": "d", "d": "e", "e": "b", "b": "b"}[ch]  # right horn is in shadow
    for x, y, ch in EYES:
        grid[y][x] = ch
    for dy, row in enumerate(HEART):
        for dx, ch in enumerate(row):
            if ch != ".":
                grid[8 + dy][5 + dx] = ch
    if variant == "a":
        for x, y, ch in RIBS:
            grid[y][x] = ch
    return grid


# Paints a letter grid into a new image.
def draw(grid, colors):
    img = new_image(16, 16)
    for y, row in enumerate(grid):
        for x, ch in enumerate(row):
            if ch:
                put(img, x, y, colors[ch])
    return img


SPECK_LEVELS = [(20, 110, 125), COLORS["G"][:3], (120, 240, 250), COLORS["W"][:3]]  # dim, base, bright, peak
SPECK_CURVE = (1, 2, 3, 2, 1, 0)  # one speck over the 6 frames, like the Warden tools
HEART_BEAT = (110, 245, 252)  # the heart glows brighter on frames 0 and 2 ("lub-dub")
MCMETA = '{\n  "animation": {\n    "frametime": 2\n  }\n}\n'


# 6 frames (12-14 Lonzi: "the egg can blink too"): specks brighten one after another, the heart beats.
def frames(variant):
    grid = build(variant)
    heart = [(5 + dx, 8 + dy) for dy, row in enumerate(HEART) for dx, ch in enumerate(row) if ch == "G"]
    out = new_image(16, 16 * len(SPECK_CURVE))
    for f in range(len(SPECK_CURVE)):
        img = draw(grid, COLORS)
        for i, (x, y) in enumerate(SPECKS):
            put(img, x, y, SPECK_LEVELS[SPECK_CURVE[(f + i * 2) % len(SPECK_CURVE)]] + (255,))
        if f in (0, 2):
            for x, y in heart:
                put(img, x, y, HEART_BEAT + (255,))
        for y in range(16):
            for x in range(16):
                put(out, x, 16 * f + y, get(img, x, y))
    return out


if __name__ == "__main__":
    write_png(frames(sys.argv[1]), sys.argv[2])
    with open(sys.argv[2] + ".mcmeta", "w", newline="\n") as fh:
        fh.write(MCMETA)
