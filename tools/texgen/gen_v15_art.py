# Generates the v1.5 art from vanilla textures (read from the Loom-cached client jar, nothing downloaded) and a few
# hand-placed pixels: Pearl Clam (shell, inside, pearl), Pearl and Tide Ring items, Deep Ice, Frozen Cache, Frost Hound
# (skin + glowing eyes), the empty-slot icons of the totem and ring slots.
# Run: python3 tools/texgen/gen_v15_art.py
import colorsys
import json
import os
import random
import zipfile

from png import get, new_image, put, read_png, write_png
from gen_v13_art import recolor, write_item_json

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/wardenheart")
TEX = os.path.join(ASSETS, "textures")
MC_JAR = os.environ.get("MC_JAR", "/mnt/c/Users/lonzi/.gradle/caches/fabric-loom/26.2/minecraft-client.jar")
SILHOUETTE = (85, 85, 85, 255)  # vanilla's empty-slot icons


def first_frame(img):
    if img["h"] <= img["w"]:
        return img
    out = new_image(img["w"], img["w"])
    for y in range(img["w"]):
        for x in range(img["w"]):
            put(out, x, y, get(img, x, y))
    return out


# Shell: pale sandy pink with darker growth ridges running across, like a real clam.
def clam_shell():
    rnd = random.Random(15)
    out = new_image(16, 16)
    for y in range(16):
        for x in range(16):
            ridge = (y % 3 == 0)
            base = (196, 168, 160) if not ridge else (150, 120, 118)
            j = rnd.randint(-8, 8)
            put(out, x, y, (base[0] + j, base[1] + j, base[2] + j, 255))
    return out


# Inside: mother-of-pearl, pinkish white with a faint blue sheen.
def clam_inside():
    out = new_image(16, 16)
    for y in range(16):
        for x in range(16):
            t = ((x + y) % 8) / 8.0
            put(out, x, y, (int(232 - 20 * t), int(214 - 10 * t), int(226 + 14 * t), 255))
    return out


# The pearl itself (on the model it is a 2x2x2 cube): white, a little pink in the shade, a bright spot.
def pearl_block():
    out = new_image(16, 16)
    for y in range(16):
        for x in range(16):
            d = ((x - 5) ** 2 + (y - 5) ** 2) ** 0.5
            v = max(0.0, 1.0 - d / 16.0)
            put(out, x, y, (int(225 + 30 * v), int(215 + 40 * v), int(225 + 30 * v), 255))
    return out


# Item: a round pearl with a highlight and a soft pink shadow.
def pearl_item():
    out = new_image(16, 16)
    cx, cy, r = 7.5, 8.5, 4.6
    for y in range(16):
        for x in range(16):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if d <= r:
                shade = min(1.0, max(0.0, ((x - 5.5) ** 2 + (y - 6.0) ** 2) ** 0.5 / (r * 1.8)))
                c = (int(252 - 50 * shade), int(248 - 64 * shade), int(250 - 40 * shade), 255)
                if d > r - 1.0:
                    c = (150, 130, 150, 255)  # outline
                put(out, x, y, c)
    for x, y in ((5, 6), (6, 6), (5, 7)):
        put(out, x, y, (255, 255, 255, 255))
    return out


# Tide Bracelet (item id tide_ring). v1.5.2 Lonzi: seen a little from above (so it looks 3D), centred in the slot, pearly white
# with a very faint green and a dark outline so it doesn't melt into the grey slot; the charm a stone set on its front.
PEARLY = ((244, 248, 240), (214, 222, 210), (176, 188, 172), (128, 140, 124))  # light .. dark, a touch of green
OUTLINE = (58, 66, 58)


def tide_ring_item():
    out = new_image(16, 16)
    cx, cy, rx, ry, thick = 7.5, 8.0, 6.3, 3.9, 1.9
    band = set()
    for y in range(16):
        for x in range(16):
            d = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2
            d_in = ((x - cx) / (rx - thick)) ** 2 + ((y - cy) / (ry - thick * 0.75)) ** 2
            if d <= 1.0 and d_in > 1.0:
                band.add((x, y))
    for x, y in band:
        front = y >= cy                      # the near half of the band is lit, the far half in shadow
        edge = any((x + dx, y + dy) not in band for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        shade = (0 if (x + y) % 6 == 0 else 1) if front else 2
        if edge and not front:
            shade = 3
        put(out, x, y, (*PEARLY[shade], 255))
    for x, y in band:                        # dark outline outside the band
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            n = (x + dx, y + dy)
            if n not in band and 0 <= n[0] < 16 and 0 <= n[1] < 16 and get(out, *n)[3] == 0:
                put(out, n[0], n[1], (*OUTLINE, 255))
    return out


# v1.5.4 Lonzi: the stone is the very item the bracelet was made with - the vanilla nugget / diamond / scrap texture, shrunk to
# 9x9 and set on the front of the band with an outline.
def charmed(ring, item):
    out = new_image(16, 16)
    out["px"] = list(ring["px"])
    size, x0, y0 = 9, 4, 7
    cells = {}
    for j in range(size):
        for i in range(size):
            best = None
            for sy in range(j * 16 // size, (j + 1) * 16 // size):
                for sx in range(i * 16 // size, (i + 1) * 16 // size):
                    c = get(item, sx, sy)
                    if c[3] > 0 and (best is None or sum(c[:3]) > sum(best[:3])):
                        best = c
            if best is not None:
                cells[(x0 + i, y0 + j)] = best
    for (x, y), c in cells.items():
        put(out, x, y, (c[0], c[1], c[2], 255))
    for (x, y) in cells:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            n = (x + dx, y + dy)
            if n not in cells and 0 <= n[0] < 16 and 0 <= n[1] < 16:
                put(out, n[0], n[1], (*OUTLINE, 255))
    return out


# The band on the wrist (BraceletLayer: a 4x1x4 box at UV 0,0, the stone's box at UV 0,6 of a 16x8 texture).
def bracelet_entity(color):
    out = new_image(16, 8)
    for y in range(5):
        for x in range(16):
            put(out, x, y, (*PEARLY[0 if (x + y) % 4 == 0 else 1], 255))
    for x in range(16):
        put(out, x, 4, (*PEARLY[2], 255))
    if color:
        light = tuple(min(255, int(c * 1.2) + 40) for c in color)
        for y in (6, 7):
            for x in range(16):
                put(out, x, y, (*(light if (x + y) % 3 == 0 else color), 255))
    return out


# Deep Ice: the next step after Ice and Packed Ice (Lonzi v1.5.1): Packed Ice's own hues, only a little more saturated and a little
# darker, and its pattern a bit stronger (more contrast), as if thicker.
def deep_ice(packed):
    out = new_image(packed["w"], packed["h"])
    for y in range(packed["h"]):
        for x in range(packed["w"]):
            r, g, b, a = get(packed, x, y)
            h, l, sat = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
            l = min(1.0, max(0.0, 0.5 + (l - 0.5) * 1.3 - 0.10))
            h = h + (0.62 - h) * 0.32  # v1.5.6 Lonzi: between the v1.5.4 and v1.5.5 shades  # v1.5.2 Lonzi: a little bluer, so it can be told apart from Packed Ice
            nr, ng, nb = colorsys.hls_to_rgb(h, l, min(1.0, sat * 1.5))
            put(out, x, y, (int(nr * 255), int(ng * 255), int(nb * 255), a))
    return out


# Frozen Cache: Deep Ice with something pale and blurry frozen in the middle.
def frozen_cache(deep):
    out = new_image(16, 16)
    for y in range(16):
        for x in range(16):
            r, g, b, a = get(deep, x, y)
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            t = max(0.0, 1.0 - d / 4.2)
            put(out, x, y, (int(r + (200 - r) * t * 0.55), int(g + (215 - g) * t * 0.55), int(b + (235 - b) * t * 0.55), a))
    return out


# A Frozen Cache face: Ice made a little bluer, see-through (alpha), with crooked white cracks.
def clear_cache(ice, alpha, cracks, seed):
    rnd = random.Random(31 + seed)
    out = new_image(16, 16)
    for y in range(16):
        for x in range(16):
            r, g, b, _ = get(ice, x, y)
            put(out, x, y, (max(0, r - 14), max(0, g - 6), min(255, b + 6), alpha))
    for x in range(16):  # a slightly denser rim, so the block still reads as a block
        for y in (0, 15):
            put(out, x, y, (150, 190, 235, min(255, alpha + 40)))
            put(out, y, x, (150, 190, 235, min(255, alpha + 40)))
    for _ in range(cracks):
        x, y = rnd.randrange(1, 15), rnd.randrange(1, 15)
        for _ in range(rnd.randint(3, 6)):
            put(out, x, y, (240, 250, 255, min(255, alpha + 60)))
            x = max(1, min(14, x + rnd.choice((-1, 0, 1))))
            y = max(1, min(14, y + rnd.choice((-1, 1))))
    return out


# Melting stages 1-3 of the Frozen Cache (until v1.5.1, opaque): paler and wetter each time, bright drops running down.
def melting(cache, stage):
    rnd = random.Random(stage * 7)
    out = new_image(16, 16)
    for y in range(16):
        for x in range(16):
            r, g, b, a = get(cache, x, y)
            t = 0.14 * stage
            put(out, x, y, (int(r + (175 - r) * t), int(g + (205 - g) * t), int(b + (235 - b) * t), a))
    # cracks (Lonzi: the melting shows as cracks in the ice): crooked white lines, more and longer each stage
    for _ in range(stage + 1):
        x, y = rnd.randrange(2, 14), rnd.randrange(2, 14)
        for _ in range(3 + 2 * stage):
            put(out, x, y, (235, 248, 255, 255))
            if rnd.random() < 0.5:
                put(out, max(0, min(15, x + 1)), y, (120, 150, 190, 255))  # the crack's shadow
            x = max(0, min(15, x + rnd.choice((-1, 0, 1))))
            y = max(0, min(15, y + rnd.choice((-1, 1))))
    for _ in range(2 * stage):
        x, y = rnd.randrange(16), rnd.randrange(12)
        for dy in range(rnd.randint(2, 4)):
            put(out, x, min(15, y + dy), (215, 238, 255, 255))
    return out


# Frost Hound: the tamed wolf recolored icy white and pale blue, eyes that glow pale cyan.
def frost_hound(wolf):
    rnd = random.Random(21)
    skin, glow = new_image(wolf["w"], wolf["h"]), new_image(wolf["w"], wolf["h"])
    for y in range(wolf["h"]):
        for x in range(wolf["w"]):
            r, g, b, a = get(wolf, x, y)
            if a == 0:
                continue
            light = (r + g + b) / 765.0
            color = (int(150 + 100 * light), int(180 + 70 * light), int(205 + 50 * light), 255)
            if rnd.random() < 0.03:
                color = (120, 170, 215, 255)  # a few frost crystals
            put(skin, x, y, color)
    for x in (4, 5, 8, 9):  # the wolf's eyes on the head's front face
        put(skin, x, 6, (210, 250, 255, 255))
        put(glow, x, 6, (190, 245, 255, 255))
    return skin, glow


# Empty-slot icons: a totem silhouette from the item's own shape, a ring drawn by hand.
def silhouette(item):
    out = new_image(16, 16)
    for y in range(16):
        for x in range(16):
            if get(item, x, y)[3] > 0:
                put(out, x, y, SILHOUETTE)
    return out


def ring_silhouette():
    out = new_image(16, 16)
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + ((y - 8.5) * 1.15) ** 2) ** 0.5
            if 3.0 <= d <= 5.4 or ((x - 7.5) ** 2 + (y - 3.5) ** 2) ** 0.5 <= 1.6:
                put(out, x, y, SILHOUETTE)
    return out


# v1.5.2 Lonzi: the Colossus' glowing specks change colour slowly and smoothly, each group at its own time (like the animated
# Warden gear): its glow texture (from gen_colossus.py) split into the "core" - eyes, heart, cracks: every glow pixel with more
# than 2 glowing neighbours - which stays as it is, and the single specks in 8 groups, made white so SculkColossusRenderer can
# tint each group with its colour of the moment. Run again after gen_colossus.py.
SPECK_GROUPS = 8


def split_colossus_glow():
    glow = read_png(os.path.join(TEX, "entity/sculk_colossus_glow.png"))
    core = new_image(glow["w"], glow["h"])
    specks = [new_image(glow["w"], glow["h"]) for _ in range(SPECK_GROUPS)]
    lit = lambda x, y: 0 <= x < glow["w"] and 0 <= y < glow["h"] and get(glow, x, y)[3] > 0
    for y in range(glow["h"]):
        for x in range(glow["w"]):
            c = get(glow, x, y)
            if c[3] == 0:
                continue
            neighbours = sum(lit(x + dx, y + dy) for dx in (-1, 0, 1) for dy in (-1, 0, 1) if dx or dy)
            if neighbours > 2:
                put(core, x, y, c)
            else:
                v = min(255, int(max(c[:3]) * 1.1))
                put(specks[random.Random(x * 7919 + y * 104729).randrange(SPECK_GROUPS)], x, y, (v, v, v, c[3]))
    write_png(core, os.path.join(TEX, "entity/sculk_colossus_glow_core.png"))
    for i, img in enumerate(specks):
        write_png(img, os.path.join(TEX, f"entity/sculk_colossus_glow_speck{i}.png"))
    for old in ("steady", "fast", "slow"):
        path = os.path.join(TEX, f"entity/sculk_colossus_glow_{old}.png")
        if os.path.exists(path):
            os.remove(path)


def main():
    jar = zipfile.ZipFile(MC_JAR)
    vanilla = lambda path: first_frame(read_png(jar.read(f"assets/minecraft/textures/{path}.png")))
    os.makedirs(os.path.join(TEX, "gui/sprites/container/slot"), exist_ok=True)
    write_png(clam_shell(), os.path.join(TEX, "block/pearl_clam.png"))
    write_png(clam_inside(), os.path.join(TEX, "block/pearl_clam_inside.png"))
    write_png(pearl_block(), os.path.join(TEX, "block/pearl.png"))
    deep = deep_ice(vanilla("block/packed_ice"))
    write_png(deep, os.path.join(TEX, "block/deep_ice.png"))
    # v1.5.1 Lonzi: like the Ice Wisp's shell - see-through ice with the item inside; cracks and thinner ice as it melts
    ice = vanilla("block/ice")
    for stage, (alpha, cracks) in enumerate(((190, 0), (170, 4), (150, 9), (125, 16))):
        name = "frozen_cache" if stage == 0 else f"frozen_cache_melt{stage}"
        write_png(clear_cache(ice, alpha, cracks, stage), os.path.join(TEX, f"block/{name}.png"))
    write_png(pearl_item(), os.path.join(TEX, "item/pearl.png"))
    write_png(tide_ring_item(), os.path.join(TEX, "item/tide_ring.png"))
    write_item_json("pearl")
    # tide_ring's items/*.json picks the model by its charm - written below, not by write_item_json (which once overwrote it)
    with open(os.path.join(ASSETS, "models/item/tide_ring.json"), "w", newline="\n") as f:
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "wardenheart:item/tide_ring"}}, f, indent=2)
        f.write("\n")
    ring = tide_ring_item()
    write_png(bracelet_entity(None), os.path.join(TEX, "entity/bracelet.png"))
    for charm, item in (("copper", "copper_nugget"), ("iron", "iron_nugget"), ("gold", "gold_nugget"), ("diamond", "diamond"), ("netherite", "netherite_scrap"),
                        ("emerald", "emerald")):
        write_png(charmed(ring, vanilla(f"item/{item}")), os.path.join(TEX, f"item/tide_ring_{charm}.png"))
    rosite = read_png(os.path.join(TEX, "item/rosite.png"))  # ours
    write_png(charmed(ring, rosite), os.path.join(TEX, "item/tide_ring_rosite.png"))
    write_png(silhouette(read_png(os.path.join(TEX, "item/claw.png"))), os.path.join(TEX, "gui/sprites/container/slot/claw.png"))
    # 12-15: the hound skins are drawn by gen_hounds.py (Lonzi's pick, variant a) - the old frost_hound() stays only as history
    import gen_hounds
    gen_hounds.write("frost_hound", gen_hounds.frost_a(read_png(jar.read("assets/minecraft/textures/entity/wolf/wolf_tame.png"))))
    write_png(silhouette(vanilla("item/totem_of_undying")), os.path.join(TEX, "gui/sprites/container/slot/totem.png"))
    write_png(ring_silhouette(), os.path.join(TEX, "gui/sprites/container/slot/ring.png"))
    split_colossus_glow()


if __name__ == "__main__":
    main()
