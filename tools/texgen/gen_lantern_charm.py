# The Lantern charm (v1.6.1, Lonzi): a yellow gem we didn't have yet - the vanilla diamond turned warm yellow -
# as the hidden lantern_gem item (only drawn on the wrist, BraceletLayer) and the charmed bracelet's icon.
# Also its models and the "lantern" case in items/tide_ring.json. Run: python3 tools/texgen/gen_lantern_charm.py
import colorsys
import json
import os
import zipfile

from png import get, new_image, put, read_png, write_png
from gen_v15_art import ASSETS, MC_JAR, TEX, charmed, first_frame, tide_ring_item

GEM_HUE = 48 / 360  # warm yellow, like a lantern's flame


# Same picture, every pixel moved to GEM_HUE; brightness kept, a bit more saturation.
def yellow(img):
    out = new_image(img["w"], img["h"])
    for j in range(img["h"]):
        for i in range(img["w"]):
            r, g, b, a = get(img, i, j)
            if a > 0:
                h, l, s = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
                rr, gg, bb = colorsys.hls_to_rgb(GEM_HUE, l, min(1.0, s * 1.2 + 0.15))
                put(out, i, j, (round(rr * 255), round(gg * 255), round(bb * 255), a))
    return out


def write_json(path, data):
    with open(path, "w", newline="\n") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


def main():
    jar = zipfile.ZipFile(MC_JAR)
    gem = yellow(first_frame(read_png(jar.read("assets/minecraft/textures/item/diamond.png"))))
    write_png(gem, os.path.join(TEX, "item/lantern_gem.png"))
    write_png(charmed(tide_ring_item(), gem), os.path.join(TEX, "item/tide_ring_lantern.png"))
    for name in ("lantern_gem", "tide_ring_lantern"):
        write_json(os.path.join(ASSETS, f"models/item/{name}.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": f"wardenheart:item/{name}"}})
    write_json(os.path.join(ASSETS, "items/lantern_gem.json"), {"model": {"type": "minecraft:model", "model": "wardenheart:item/lantern_gem"}})
    ring_path = os.path.join(ASSETS, "items/tide_ring.json")
    ring = json.load(open(ring_path))
    cases = ring["model"]["cases"]
    if not any(c["when"] == "lantern" for c in cases):
        cases.append({"when": "lantern", "model": {"type": "minecraft:model", "model": "wardenheart:item/tide_ring_lantern"}})
        write_json(ring_path, ring)


if __name__ == "__main__":
    main()
