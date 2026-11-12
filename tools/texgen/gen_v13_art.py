# Generates the v1.3 art by recoloring vanilla textures (read from the Loom-cached client jar, nothing downloaded):
# Echo Pearl, Spore Honey, Frozen Echo Shard, Cloud Boots (+ armor layer), the Satiated effect icon,
# the golden food outline, the Ice Wisp and its three ice shells (UV: IceWispRenderer.IceShell, 20^3 box = 80x40).
# Run: python3 tools/texgen/gen_v13_art.py
import colorsys
import json
import os
import random
import zipfile

from png import get, new_image, put, read_png, write_png

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/wardenheart")
TEX = os.path.join(ASSETS, "textures")
MC_JAR = os.environ.get("MC_JAR", "/mnt/c/Users/lonzi/.gradle/caches/fabric-loom/26.2/minecraft-client.jar")


# Recolors every pixel: new hue, saturation scaled, lightness = l * light_mul + light_add.
def recolor(img, hue, sat_mul=1.0, light_mul=1.0, light_add=0.0, keep=None):
    out = new_image(img["w"], img["h"])
    for y in range(img["h"]):
        for x in range(img["w"]):
            r, g, b, a = get(img, x, y)
            if a == 0:
                continue
            h, l, s = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
            if keep is not None and keep(h * 360, s, l):
                put(out, x, y, (r, g, b, a))
                continue
            l = min(1.0, max(0.0, l * light_mul + light_add))
            nr, ng, nb = colorsys.hls_to_rgb(hue / 360, l, min(1.0, s * sat_mul))
            put(out, x, y, (int(nr * 255), int(ng * 255), int(nb * 255), a))
    return out


# Pixels of the shape that touch the outside (transparent or the border) -> one color, the rest transparent.
def outline(img, color):
    out = new_image(img["w"], img["h"])
    for y in range(img["h"]):
        for x in range(img["w"]):
            if get(img, x, y)[3] == 0:
                continue
            edge = any(not (0 <= x + dx < img["w"] and 0 <= y + dy < img["h"]) or get(img, x + dx, y + dy)[3] == 0
                       for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            if edge:
                put(out, x, y, color)
    return out


# Tiles the ice texture over w x h with the given alpha; fewer phases left = clearer ice with more cracks.
def ice_shell(ice, alpha, cracks, seed):
    rnd = random.Random(seed)
    out = new_image(80, 40)
    for y in range(40):
        for x in range(80):
            r, g, b, _ = get(ice, x % 16, y % 16)
            put(out, x, y, (min(255, r + 10), min(255, g + 14), min(255, b + 20), alpha))
    for _ in range(cracks):
        x, y = rnd.randrange(80), rnd.randrange(40)
        for _ in range(rnd.randint(4, 9)):
            put(out, x, y, (240, 250, 255, min(255, alpha + 50)))
            x = max(0, min(79, x + rnd.choice((-1, 0, 1))))
            y = max(0, min(39, y + rnd.choice((-1, 1))))
    return out


def write_item_json(name):
    model = {"parent": "minecraft:item/generated", "textures": {"layer0": f"wardenheart:item/{name}"}}
    item = {"model": {"type": "minecraft:model", "model": f"wardenheart:item/{name}"}}
    for rel, data in ((f"models/item/{name}.json", model), (f"items/{name}.json", item)):
        with open(os.path.join(ASSETS, rel), "w", newline="\n") as f:
            json.dump(data, f, indent=2)
            f.write("\n")


def main():
    jar = zipfile.ZipFile(MC_JAR)
    vanilla = lambda path: read_png(jar.read(f"assets/minecraft/textures/{path}.png"))
    for folder in ("item", "entity/equipment/humanoid", "mob_effect", "gui"):
        os.makedirs(os.path.join(TEX, folder), exist_ok=True)

    # Echo Pearl: an ender pearl gone sculk teal.
    write_png(recolor(vanilla("item/ender_pearl"), 186, 1.1, 0.95, 0.03), os.path.join(TEX, "item/echo_pearl.png"))
    # Spore Honey: the honey bottle, its honey turned spore-blossom pink (the glass stays as it is).
    write_png(recolor(vanilla("item/honey_bottle"), 330, 0.9, 1.0, 0.04, keep=lambda h, s, l: s < 0.25),
              os.path.join(TEX, "item/spore_honey.png"))
    # Frozen Echo Shard: pale icy blue.
    write_png(recolor(vanilla("item/echo_shard"), 200, 0.55, 0.7, 0.42), os.path.join(TEX, "item/frozen_echo_shard.png"))
    # Cloud Boots: white-blue cloud, the darkest pixels keep a hint of gold.
    cloud = lambda img: recolor(img, 205, 0.18, 0.55, 0.47, keep=lambda h, s, l: l < 0.28)
    write_png(cloud(vanilla("item/golden_boots")), os.path.join(TEX, "item/cloud_boots.png"))
    write_png(cloud(vanilla("entity/equipment/humanoid/gold")), os.path.join(TEX, "entity/equipment/humanoid/cloud.png"))
    # Satiated: the saturation icon in gold.
    write_png(recolor(vanilla("mob_effect/saturation"), 42, 1.3, 1.0, 0.05), os.path.join(TEX, "mob_effect/satiated.png"))
    # The golden outline drawn over every drumstick while Satiated.
    write_png(outline(vanilla("gui/sprites/hud/food_full"), (255, 205, 40, 255)), os.path.join(TEX, "gui/food_golden_outline.png"))
    # Ice Wisp: the Sculk Wisp in frost blue and white.
    wisp = read_png(os.path.join(TEX, "entity/sculk_wisp.png"))
    write_png(recolor(wisp, 198, 0.6, 0.6, 0.4), os.path.join(TEX, "entity/ice_wisp.png"))
    ice = vanilla("block/ice")
    for phase, (alpha, cracks) in {3: (200, 3), 2: (160, 9), 1: (115, 18)}.items():
        write_png(ice_shell(ice, alpha, cracks, phase), os.path.join(TEX, f"entity/ice_wisp_shell_{phase}.png"))

    for name in ("echo_pearl", "spore_honey", "frozen_echo_shard", "cloud_boots"):
        write_item_json(name)
    with open(os.path.join(ASSETS, "equipment/cloud.json"), "w", newline="\n") as f:
        json.dump({"layers": {"humanoid": [{"texture": "wardenheart:cloud"}], "humanoid_baby": [{"texture": "wardenheart:cloud"}]}}, f, indent=2)
        f.write("\n")
    print("ok")


if __name__ == "__main__":
    main()
