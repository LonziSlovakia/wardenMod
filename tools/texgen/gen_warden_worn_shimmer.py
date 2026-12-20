# Warden armor on the body blinks like its item icons (12-20, Lonzi: "armor ako itemy pekne sculkuje ale reálne armor nie").
# Entity textures can't be animated with .mcmeta (only atlas sprites can), so this writes the 6 frames as separate textures
# warden_shimmer_<f>.png next to warden.png (humanoid and humanoid_leggings); client EquipmentShimmerMixin swaps the texture
# by time. 12-20 second round, Lonzi: slower and smoother than the icons - 24 frames over 3.6 s, each speck's colour slides
# along dim -> base -> bright -> peak on a cosine wave (the icons jump between 4 colours), same speck phases as the icons.
# Run: python3 tools/texgen/gen_warden_worn_shimmer.py
import math
import os

import gen_sculk_shimmer as shimmer
from png import blit, get, new_image, put, read_png, write_png

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
EQUIPMENT = os.path.join(ROOT, "src/main/resources/assets/wardenheart/textures/entity/equipment")


FRAMES = 24  # EquipmentShimmerMixin.FRAMES
GRADIENT = [shimmer.LEVELS["dim"], shimmer.LEVELS["base"], shimmer.LEVELS["bright"], shimmer.LEVELS["peak"]]


# A colour along the gradient, v from 0 (dim) to 1 (peak).
def blend(v):
    pos = v * (len(GRADIENT) - 1)
    k = min(int(pos), len(GRADIENT) - 2)
    t = pos - k
    a, b = GRADIENT[k], GRADIENT[k + 1]
    return tuple(round(a[c] + (b[c] - a[c]) * t) for c in range(3))


def frames(still):
    w, h = still["w"], still["h"]
    specks = [(x, y) for y in range(h) for x in range(w) if get(still, x, y)[:3] == shimmer.SPECK and get(still, x, y)[3]]
    out = []
    for f in range(FRAMES):
        img = blit(new_image(w, h), still, 0, 0, 0, 0, w, h)
        for i, (x, y) in enumerate(specks):
            phase = (i * 2 + i // 3) % shimmer.FRAMES / shimmer.FRAMES
            put(img, x, y, blend(0.5 - 0.5 * math.cos(2 * math.pi * (f / FRAMES + phase))) + (255,))
        out.append(img)
    return out, len(specks)


def main():
    for layer in ("humanoid", "humanoid_leggings"):
        still = read_png(os.path.join(EQUIPMENT, layer, "warden.png"))
        imgs, count = frames(still)
        for old in os.listdir(os.path.join(EQUIPMENT, layer)):
            if old.startswith("warden_shimmer_"):
                os.remove(os.path.join(EQUIPMENT, layer, old))
        for f, img in enumerate(imgs):
            write_png(img, os.path.join(EQUIPMENT, layer, f"warden_shimmer_{f}.png"))
        print(f"ok: {layer} {count} specks, {len(imgs)} frames")


if __name__ == "__main__":
    main()
