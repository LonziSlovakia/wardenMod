# Sculk shimmer like the Warden tools: every cyan speck (44, 169, 150) of a still texture brightens and fades
# over 6 frames, each speck a bit later than the one before. Writes a vertical strip + .mcmeta (frametime 2).
# Run: python3 tools/texgen/gen_sculk_shimmer.py <still.png> <out.png>
import sys

from png import blit, get, new_image, put, read_png, write_png

SPECK = (44, 169, 150)
LEVELS = {"dim": (23, 85, 83), "base": SPECK, "bright": (37, 219, 191), "peak": (100, 238, 218)}  # colours of the tools
CURVE = ("base", "bright", "peak", "bright", "base", "dim")  # one speck over the 6 frames
FRAMES = len(CURVE)
MCMETA = '{\n  "animation": {\n    "frametime": 2\n  }\n}\n'


# Positions of the specks, top to bottom.
def find_specks(img):
    return [(x, y) for y in range(img["w"]) for x in range(img["w"]) if get(img, x, y)[:3] == SPECK]


# Frame number f of the still image: each speck at its own point of CURVE.
def frame(still, specks, f):
    out = blit(new_image(still["w"], still["w"]), still, 0, 0, 0, 0, still["w"], still["w"])
    for i, (x, y) in enumerate(specks):
        phase = (i * 2 + i // 3) % FRAMES
        put(out, x, y, LEVELS[CURVE[(f + phase) % FRAMES]] + (255,))
    return out


# Vertical strip of all frames.
def strip(still):
    specks = find_specks(still)
    w = still["w"]
    out = new_image(w, w * FRAMES)
    for f in range(FRAMES):
        blit(out, frame(still, specks, f), 0, f * w)
    return out


if __name__ == "__main__":
    write_png(strip(read_png(sys.argv[1])), sys.argv[2])
    with open(sys.argv[2] + ".mcmeta", "w") as fh:
        fh.write(MCMETA)
