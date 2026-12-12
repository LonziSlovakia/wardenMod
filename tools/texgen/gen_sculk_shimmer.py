# Sculk shimmer like the Warden tools: every cyan speck (44, 169, 150) of a still texture brightens and fades
# over 6 frames, each speck a bit later than the one before. Writes a vertical strip + .mcmeta (frametime 2).
# Run: python3 tools/texgen/gen_sculk_shimmer.py <still.png> <out.png> [steady colours, e.g. 20d0b2,20f5d2]
# Specks touching a steady colour (also diagonally) stay still - e.g. the arrow of the smithing template.
import sys

from png import blit, get, new_image, put, read_png, write_png

SPECK = (44, 169, 150)
LEVELS = {"dim": (23, 85, 83), "base": SPECK, "bright": (37, 219, 191), "peak": (100, 238, 218)}  # colours of the tools
CURVE = ("base", "bright", "peak", "bright", "base", "dim")  # one speck over the 6 frames
FRAMES = len(CURVE)
MCMETA = '{\n  "animation": {\n    "frametime": 2\n  }\n}\n'


# True when a pixel next to (x, y), diagonals included, has one of the colours.
def touches(img, x, y, colours):
    n = img["w"]
    return any(get(img, x + dx, y + dy)[:3] in colours
               for dx in (-1, 0, 1) for dy in (-1, 0, 1) if 0 <= x + dx < n and 0 <= y + dy < n)


# Positions of the specks that may blink, top to bottom.
def find_specks(img, steady=()):
    n = img["w"]
    return [(x, y) for y in range(n) for x in range(n) if get(img, x, y)[:3] == SPECK and not touches(img, x, y, steady)]


# Frame number f of the still image: each speck at its own point of CURVE.
def frame(still, specks, f):
    out = blit(new_image(still["w"], still["w"]), still, 0, 0, 0, 0, still["w"], still["w"])
    for i, (x, y) in enumerate(specks):
        phase = (i * 2 + i // 3) % FRAMES
        put(out, x, y, LEVELS[CURVE[(f + phase) % FRAMES]] + (255,))
    return out


# Vertical strip of all frames.
def strip(still, steady=()):
    specks = find_specks(still, steady)
    w = still["w"]
    out = new_image(w, w * FRAMES)
    for f in range(FRAMES):
        blit(out, frame(still, specks, f), 0, f * w)
    return out


if __name__ == "__main__":
    steady = [tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) for h in sys.argv[3].split(",")] if len(sys.argv) > 3 else ()
    write_png(strip(read_png(sys.argv[1]), steady), sys.argv[2])
    with open(sys.argv[2] + ".mcmeta", "w") as fh:
        fh.write(MCMETA)
