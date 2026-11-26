# Cloud Boots' jump bar (CloudJumpClient): the horse's jump bar in one color (Lonzi, v1.5.12).
#   cloud_jump_bar_ready.png = vanilla jump_bar_progress, light blue (the orange end too)
#   cloud_jump_bar_used.png  = vanilla jump_bar_background, dark blue-grey (the green end too)
# Each pixel keeps its brightness within the bar, only the hue changes. Run: python3 tools/texgen/gen_cloud_bar.py
import os
import sys
import zipfile

sys.path.insert(0, os.path.dirname(__file__))
from png import read_png, write_png, new_image, get, put

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
OUT = os.path.join(ROOT, "src/main/resources/assets/wardenheart/textures/gui/sprites/hud")
MC_JAR = os.environ.get("MC_JAR", "/mnt/c/Users/lonzi/.gradle/caches/fabric-loom/26.2/minecraft-client.jar")

READY_DARK, READY_LIGHT = (70, 140, 200), (185, 230, 255)
USED_DARK, USED_LIGHT = (18, 24, 38), (62, 74, 96)


# Brightness of a pixel, 0..255.
def luma(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


# Same picture, every pixel moved onto the dark..light ramp by its brightness within the image.
def recolor(img, dark, light):
    pixels = [get(img, i, j) for j in range(img["h"]) for i in range(img["w"])]
    lumas = [luma(c) for c in pixels if c[3] > 0]
    lo, hi = min(lumas), max(lumas)
    out = new_image(img["w"], img["h"])
    for j in range(img["h"]):
        for i in range(img["w"]):
            c = get(img, i, j)
            if c[3] > 0:
                t = (luma(c) - lo) / (hi - lo)
                put(out, i, j, tuple(round(dark[k] + (light[k] - dark[k]) * t) for k in range(3)) + (c[3],))
    return out


def main():
    jar = zipfile.ZipFile(MC_JAR)
    sprite = lambda name: read_png(jar.read(f"assets/minecraft/textures/gui/sprites/hud/{name}.png"))
    os.makedirs(OUT, exist_ok=True)
    write_png(recolor(sprite("jump_bar_progress"), READY_DARK, READY_LIGHT), os.path.join(OUT, "cloud_jump_bar_ready.png"))
    write_png(recolor(sprite("jump_bar_background"), USED_DARK, USED_LIGHT), os.path.join(OUT, "cloud_jump_bar_used.png"))


if __name__ == "__main__":
    main()
