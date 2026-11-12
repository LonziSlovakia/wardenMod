# Generates the v1.5 art from vanilla textures (read from the Loom-cached client jar, nothing downloaded) and a few
# hand-placed pixels: Pearl Clam (shell, inside, pearl), Pearl and Tide Ring items, Deep Ice, Frozen Cache, Frost Hound
# (skin + glowing eyes), the empty-slot icons of the totem and ring slots.
# Run: python3 tools/texgen/gen_v15_art.py
import colorsys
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


# Tide Bracelet (item id tide_ring), v1.5.1 Lonzi: a pearly band - white and grey with a very faint green - and the charm as a
# coloured stone set on top of it (no stone = no charm).
PEARLY = ((236, 240, 232), (206, 214, 204), (170, 180, 168), (130, 140, 128))  # light .. dark, a touch of green


def tide_ring_item():
    out = new_image(16, 16)
    cx, cy = 8.0, 8.5
    for y in range(16):
        for x in range(16):
            d = ((x - cx) ** 2 + ((y - cy) * 1.15) ** 2) ** 0.5
            if 3.4 <= d <= 5.8:
                shade = 0 if (x + y) % 5 == 0 else 1 if y < cy else 2
                if d > 5.2 or d < 3.9:
                    shade = 3
                put(out, x, y, (*PEARLY[shade], 255))
    return out


def charmed(ring, color):
    out = new_image(16, 16)
    out["px"] = list(ring["px"])
    dark = tuple(int(c * 0.55) for c in color)
    light = tuple(min(255, int(c * 1.25) + 30) for c in color)
    for x, y, c in ((7, 2, dark), (8, 2, dark), (6, 3, dark), (7, 3, light), (8, 3, color), (9, 3, dark),
                    (6, 4, dark), (7, 4, color), (8, 4, color), (9, 4, dark), (7, 5, dark), (8, 5, dark)):
        put(out, x, y, (*c, 255))
    return out


# The band on the wrist (BraceletLayer, a 4x2x4 box at UV 0,0 of a 16x8 texture), with the stone on each side.
def bracelet_entity(color):
    out = new_image(16, 8)
    for y in range(8):
        for x in range(16):
            put(out, x, y, (*PEARLY[1 if (x + y) % 3 else 0], 255))
    for x in range(16):
        put(out, x, 5, (*PEARLY[2], 255))
    if color:
        for side in (0, 4, 8, 12):
            for x, y in ((side + 1, 4), (side + 2, 4), (side + 1, 5), (side + 2, 5)):
                put(out, x, y, (*color, 255))
    return out


# Deep Ice: the next step after Ice and Packed Ice (Lonzi v1.5.1): Packed Ice's own hues, only a little more saturated and a little
# darker, and its pattern a bit stronger (more contrast), as if thicker.
def deep_ice(packed):
    out = new_image(packed["w"], packed["h"])
    for y in range(packed["h"]):
        for x in range(packed["w"]):
            r, g, b, a = get(packed, x, y)
            h, l, sat = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
            l = min(1.0, max(0.0, 0.5 + (l - 0.5) * 1.3 - 0.07))
            nr, ng, nb = colorsys.hls_to_rgb(h, l, min(1.0, sat * 1.18))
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


# v1.5.1 Lonzi: the Colossus' glowing specks blink like sculk - its glow texture (from gen_colossus.py) split into three:
# some always lit, some blinking fast, some slowly (SculkColossusRenderer). Grouped by little 3x3 patches, so whole specks blink.
# Run again after gen_colossus.py.
def split_colossus_glow():
    glow = read_png(os.path.join(TEX, "entity/sculk_colossus_glow.png"))
    parts = {name: new_image(glow["w"], glow["h"]) for name in ("steady", "fast", "slow")}
    for y in range(glow["h"]):
        for x in range(glow["w"]):
            c = get(glow, x, y)
            if c[3] == 0:
                continue
            roll = random.Random((x // 3) * 7919 + (y // 3) * 104729).random()
            put(parts["steady" if roll < 0.45 else "fast" if roll < 0.7 else "slow"], x, y, c)
    for name, img in parts.items():
        write_png(img, os.path.join(TEX, f"entity/sculk_colossus_glow_{name}.png"))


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
    write_item_json("tide_ring")
    ring = tide_ring_item()
    write_png(bracelet_entity(None), os.path.join(TEX, "entity/bracelet.png"))
    for charm, color in (("copper", (196, 110, 70)), ("iron", (150, 160, 170)), ("gold", (250, 204, 40)), ("diamond", (70, 226, 216))):
        write_png(charmed(ring, color), os.path.join(TEX, f"item/tide_ring_{charm}.png"))
        write_png(bracelet_entity(color), os.path.join(TEX, f"entity/bracelet_{charm}.png"))
    skin, glow = frost_hound(read_png(jar.read("assets/minecraft/textures/entity/wolf/wolf_tame.png")))
    write_png(skin, os.path.join(TEX, "entity/frost_hound.png"))
    write_png(glow, os.path.join(TEX, "entity/frost_hound_glow.png"))
    write_png(silhouette(vanilla("item/totem_of_undying")), os.path.join(TEX, "gui/sprites/container/slot/totem.png"))
    write_png(ring_silhouette(), os.path.join(TEX, "gui/sprites/container/slot/ring.png"))
    split_colossus_glow()


if __name__ == "__main__":
    main()
