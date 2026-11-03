# Generates Siphoning Table textures (top is animated) + block model.
# Run: python3 tools/texgen/gen_siphoning_table.py   (vanilla textures are read from the Loom-cached client jar)
import json
import math
import os
import zipfile

from png import blit, get, new_image, put, read_png, write_png

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
TEX_OUT = os.path.join(ROOT, "src/main/resources/assets/wardenheart/textures/block")
MODEL_OUT = os.path.join(ROOT, "src/main/resources/assets/wardenheart/models/block/siphoning_table.json")
MC_JAR = os.environ.get("MC_JAR", "/mnt/c/Users/lonzi/.gradle/caches/fabric-loom/26.2/minecraft-client.jar")
TOP_FRAMES = 8

PALETTE = {
    "p": (180, 104, 77), "P": (224, 148, 111), "o": (107, 58, 38),        # copper: mid, light, dark
    "g": (150, 190, 200), "G": (210, 240, 245),                         # glass edge, glass shine
    "c": (41, 223, 235), "C": (170, 255, 250), "t": (20, 110, 125),     # sculk cyan: glow, white-hot, deep
    "y": (199, 181, 74), "Y": (226, 212, 102), "h": (143, 127, 44),     # sponge: mid, light, hole
    "k": (9, 14, 18),                                                    # near-black
}

# Front panel icon: a copper siphon pipe dripping enchant essence into a glass vial.
ICON_FRONT = [
    "....oP....",
    "....op....",
    "....op....",
    "...oppo...",
    "....cC....",
    "...G..g...",
    "...gtcg...",
    "...gccg...",
    "...gcCg...",
    "....gg....",
]

# Side panel icon: a sponge (the table consumes it).
ICON_SIDE = [
    "..........",
    ".YYYYYYYy.",
    ".YyhyyYyy.",
    ".yyyyyhyy.",
    ".yhyYyyyy.",
    ".yyyyyyhy.",
    ".yYyhyyyy.",
    ".yyyyyYyh.",
    ".hyyyyyyy.",
    "..........",
]


# Multiplies RGB of a color by f (darken < 1 < lighten).
def shade(color, f):
    return tuple(min(255, int(c * f)) for c in color[:3]) + (color[3],)


# Draws an ASCII icon onto img at (x0, y0); '.' is transparent.
def draw_icon(img, icon, x0, y0):
    for y, row in enumerate(icon):
        for x, ch in enumerate(row):
            if ch != ".":
                put(img, x0 + x, y0 + y, PALETTE[ch])
    return img


# Smithing-table-like side: dark top band, deepslate frame, sculk panel in the middle.
def side_base(vanilla):
    tiles, polished, sculk = (read_png(vanilla.read(f"assets/minecraft/textures/block/{n}.png"))
                              for n in ("deepslate_tiles", "polished_deepslate", "sculk"))
    img = new_image(16, 16)
    blit(img, polished, 0, 0, 0, 0, 16, 16)
    for x in range(16):
        for y in range(16):
            put(img, x, y, shade(get(img, x, y), 0.8))
    blit(img, tiles, 0, 0, 0, 0, 16, 3)                       # top rim
    for x in range(16):
        put(img, x, 3, shade(get(tiles, x, 3), 0.45))         # shadow under the rim
        put(img, x, 15, shade(get(tiles, x, 15), 0.6))        # dark foot
    blit(img, sculk, 2, 5, 2, 5, 12, 10)                      # sculk panel
    for x in range(2, 14):
        put(img, x, 4, shade(get(polished, x, 4), 0.5))       # panel top shadow
    return img


# Front texture = side base + siphon icon.
def front_texture(vanilla):
    return draw_icon(side_base(vanilla), ICON_FRONT, 3, 5)


# Side texture = side base + sponge icon.
def side_texture(vanilla):
    return draw_icon(side_base(vanilla), ICON_SIDE, 3, 5)


# Bottom texture = plain darkened deepslate tiles.
def bottom_texture(vanilla):
    tiles = read_png(vanilla.read("assets/minecraft/textures/block/deepslate_tiles.png"))
    img = new_image(16, 16)
    for x in range(16):
        for y in range(16):
            put(img, x, y, shade(get(tiles, x, y), 0.7))
    return img


# One top frame: deepslate rim, sculk basin, glowing rings sinking into the central drain.
def top_frame(vanilla, frame):
    tiles, sculk = (read_png(vanilla.read(f"assets/minecraft/textures/block/{n}.png")) for n in ("deepslate_tiles", "sculk"))
    img = new_image(16, 16)
    blit(img, tiles, 0, 0, 0, 0, 16, 16)
    blit(img, sculk, 2, 2, 2, 2, 12, 12)
    for i in range(2, 14):                                     # inner bevel of the basin
        put(img, i, 2, shade(get(img, i, 2), 0.5))
        put(img, 2, i, shade(get(img, 2, i), 0.5))
    phase = frame / TOP_FRAMES
    for y in range(2, 14):
        for x in range(2, 14):
            d = math.hypot(x - 7.5, y - 7.5)
            a = math.atan2(y - 7.5, x - 7.5)
            wave = (d / 2.6 + phase + a / (2 * math.pi)) % 1.0  # spiral that moves inward over time
            if d > 1.6 and wave < 0.22:
                glow = 1.0 - d / 7.0
                c = PALETTE["C"] if glow > 0.62 else PALETTE["c"] if glow > 0.3 else PALETTE["t"]
                put(img, x, y, c)
    for x, y in ((7, 7), (8, 7), (7, 8), (8, 8)):              # the drain
        put(img, x, y, PALETTE["k"])
    for x, y in ((0, 0), (15, 0), (0, 15), (15, 15)):          # copper rivets in the corners
        put(img, x, y, PALETTE["p"])
    return img


# Stacks animation frames vertically (Minecraft animated texture format).
def top_texture(vanilla):
    img = new_image(16, 16 * TOP_FRAMES)
    for f in range(TOP_FRAMES):
        blit(img, top_frame(vanilla, f), 0, 16 * f)
    return img


# Block model: non-directional like the smithing table (front art on north+south).
def block_model():
    t = "wardenheart:block/siphoning_table_"
    return {
        "parent": "minecraft:block/cube",
        "textures": {
            "particle": t + "front", "north": t + "front", "south": t + "front",
            "east": t + "side", "west": t + "side", "up": t + "top", "down": t + "bottom",
        },
    }


# Writes all outputs.
def main(vanilla):
    write_png(top_texture(vanilla), os.path.join(TEX_OUT, "siphoning_table_top.png"))
    with open(os.path.join(TEX_OUT, "siphoning_table_top.png.mcmeta"), "w") as f:
        json.dump({"animation": {"frametime": 3}}, f, indent=2)
    write_png(front_texture(vanilla), os.path.join(TEX_OUT, "siphoning_table_front.png"))
    write_png(side_texture(vanilla), os.path.join(TEX_OUT, "siphoning_table_side.png"))
    write_png(bottom_texture(vanilla), os.path.join(TEX_OUT, "siphoning_table_bottom.png"))
    with open(MODEL_OUT, "w") as f:
        json.dump(block_model(), f, indent=2)


if __name__ == "__main__":
    with zipfile.ZipFile(MC_JAR) as jar:
        main(jar)
