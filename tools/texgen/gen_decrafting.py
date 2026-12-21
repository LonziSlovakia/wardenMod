# 12-21 Lonzi: textures for Amber, the Decrafting Table, the Autodecrafter and the Decrafting Table's GUI.
# - Amber: a drop of orange tree resin with a tiny insect caught inside (the "cloning gem").
# - Decrafting Table: vanilla's crafting table aged like a find from trail ruins (terracotta-brown, cracks, a bit of moss).
# - Autodecrafter: vanilla's crafter with the same aged tint.
# - GUI: vanilla's crafting table screen turned around - big input slot on the left, arrow, 3x3 grid on the right
#   (positions must match DecraftingTableMenu INPUT_X/Y, GRID_X/Y).
# Previews 8x for grafika/: grafika/item/amber.png, grafika/block/decrafting_table.png, grafika/block/autodecrafter.png.
# Run: python3 tools/texgen/gen_decrafting.py
import os
import random
import zipfile

from png import blit, get, new_image, put, read_png, upscale, write_png

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
TEX = os.path.join(ROOT, "src/main/resources/assets/wardenheart/textures")
GRAFIKA = os.path.join(ROOT, "grafika")
MC_JAR = os.environ.get("MC_JAR", "/mnt/c/Users/lonzi/.gradle/caches/fabric-loom/26.4.1/minecraft-client.jar")

# Amber, dark -> light, and the outline.
AMBER = [(110, 40, 4), (158, 66, 6), (204, 102, 12), (236, 144, 22), (250, 188, 58), (255, 236, 160)]
AMBER_EDGE = (84, 34, 10)
BUG = (52, 26, 14)
AGED = (150, 92, 62)        # terracotta-brown tint of the aged tables
MOSS = [(92, 112, 52), (120, 140, 66)]
PANEL = (198, 198, 198)

# The amber gem: rows of (first x, last x) - a rounded cabochon 12 wide, 11 high.
DROP = {3: (6, 9), 4: (4, 11), 5: (3, 12), 6: (3, 12), 7: (3, 12), 8: (3, 12), 9: (3, 12), 10: (3, 12), 11: (4, 11), 12: (6, 9)}


# Mixes two colors, t = 0 a, t = 1 b.
def lerp(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


# Is (x, y) part of the drop?
def inside(x, y):
    return y in DROP and DROP[y][0] <= x <= DROP[y][1]


# 16x16 Amber: like real amber the light comes through - dark rim at the top left, glowing bottom right, a white glint
# up left and a tiny mosquito caught inside.
def amber():
    img = new_image(16, 16)
    for y, (x0, x1) in DROP.items():
        for x in range(x0, x1 + 1):
            if not all(inside(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                put(img, x, y, AMBER_EDGE + (255,))
                continue
            glow = ((x - 4) + (y - 3)) / 15.0          # 0 top left -> 1 bottom right
            k = max(1, min(4, round(1 + glow * 3.4)))
            put(img, x, y, AMBER[k] + (255,))
    for x, y in ((5, 5), (6, 4), (7, 4), (4, 6)):     # the glossy rim highlight, top left
        put(img, x, y, AMBER[5] + (255,))
    put(img, 5, 6, AMBER[4] + (255,))
    for x, y in ((8, 8), (9, 9)):                     # the mosquito: a dark body, one pale wing
        put(img, x, y, BUG + (255,))
    put(img, 9, 8, (238, 206, 140, 255))
    return img


# Vanilla texture tinted towards the aged brown, with a few cracks and moss at the bottom edge (seeded per face).
def aged(src, seed, moss=True, cracks=3):
    rng = random.Random(seed)
    img = new_image(16, 16)
    for y in range(16):
        for x in range(16):
            r, g, b, a = get(src, x, y)
            lum = (r * 0.3 + g * 0.59 + b * 0.11) / 255.0
            c = lerp((r, g, b), tuple(round(v * (0.55 + lum)) for v in AGED), 0.55)
            put(img, x, y, c + (a,))
    for _ in range(cracks):
        x, y = rng.randrange(2, 14), rng.randrange(2, 14)
        for _ in range(rng.randint(2, 4)):
            r, g, b, a = get(img, x, y)
            put(img, x, y, (int(r * 0.6), int(g * 0.6), int(b * 0.6), a))
            x, y = x + rng.choice((-1, 0, 1)), y + 1
            if not (0 <= x < 16 and 0 <= y < 16):
                break
    if moss:
        for x in range(16):
            for y in range(13, 16):
                if rng.random() < 0.35 - (15 - y) * 0.1:
                    put(img, x, y, rng.choice(MOSS) + (255,))
    return img


# 12-21 Lonzi: Block of Amber, "between a gold block and a honey block": the gold block's bevels and shine in amber colors
# (by brightness), a third of the honey block's color through it, and one tiny mosquito.
def amber_block(gold, honey):
    lums = [(lambda c: c[0] * 0.3 + c[1] * 0.59 + c[2] * 0.11)(get(gold, x, y)) for y in range(16) for x in range(16)]
    lo, hi = min(lums), max(lums)
    img = new_image(16, 16)
    for y in range(16):
        for x in range(16):
            t = (lums[y * 16 + x] - lo) / (hi - lo)          # 0 the gold block's darkest pixel, 1 its brightest
            t = 0.6 + t * 3.6                                 # -> from deep orange (between AMBER 0 and 1) up to the light glint
            i = min(len(AMBER) - 2, int(t))
            c = lerp(AMBER[i], AMBER[i + 1], t - i)
            hr, hg, hb, _ = get(honey, x, y)
            put(img, x, y, lerp(c, (hr, hg, hb), 0.15) + (255,))
    put(img, 10, 9, BUG + (255,))
    put(img, 11, 10, BUG + (255,))
    put(img, 11, 9, (238, 206, 140, 255))
    return img


# The GUI: vanilla crafting table screen, its upper part cleared and re-laid (input -> arrow -> grid).
def gui(vanilla):
    img = new_image(256, 256)
    blit(img, vanilla, 0, 0, 0, 0, 176, 166)
    for y in range(4, 82):
        for x in range(4, 172):
            put(img, x, y, PANEL + (255,))
    blit(img, vanilla, 33 - 5, 35 - 5, 119, 30, 26, 26)    # the big result frame -> input
    blit(img, vanilla, 65, 34, 89, 34, 24, 17)            # the arrow
    blit(img, vanilla, 98 - 1, 17 - 1, 29, 16, 54, 54)     # the 3x3 grid
    return img


def main():
    with zipfile.ZipFile(MC_JAR) as jar:
        def tex(name):
            return read_png(jar.read(f"assets/minecraft/textures/{name}.png"))
        gold_ref, honey_ref = tex("block/gold_block"), tex("block/honey_block_side")
        outputs = {
            "item/amber": amber(),
            "block/decrafting_table_top": aged(tex("block/crafting_table_top"), 1, moss=False),
            "block/decrafting_table_front": aged(tex("block/crafting_table_front"), 2),
            "block/decrafting_table_side": aged(tex("block/crafting_table_side"), 3),
            "block/decrafting_table_bottom": aged(tex("block/oak_planks"), 4, moss=False, cracks=1),
            "block/autodecrafter_top": aged(tex("block/crafter_top"), 5, moss=False),
            "block/autodecrafter_side": aged(tex("block/crafter_east"), 6, moss=False),
            "block/autodecrafter_front": aged(tex("block/crafter_north"), 7, moss=False),
            "block/autodecrafter_bottom": aged(tex("block/crafter_bottom"), 8, moss=False, cracks=0),
            "gui/container/decrafting_table": gui(tex("gui/container/crafting_table")),
            "block/amber_block": amber_block(tex("block/gold_block"), tex("block/honey_block_side")),
        }
    for name, img in outputs.items():
        os.makedirs(os.path.dirname(os.path.join(TEX, name)), exist_ok=True)
        write_png(img, os.path.join(TEX, name + ".png"))
    os.makedirs(os.path.join(GRAFIKA, "item"), exist_ok=True)
    os.makedirs(os.path.join(GRAFIKA, "block"), exist_ok=True)
    write_png(upscale(outputs["item/amber"], 16), os.path.join(GRAFIKA, "item/amber.png"))
    row = new_image(16 * 3 + 4, 16)   # the block next to vanilla's gold and honey block, for comparing
    blit(row, gold_ref, 0, 0)
    blit(row, outputs["block/amber_block"], 18, 0)
    blit(row, honey_ref, 36, 0)
    write_png(upscale(row, 8, checker=False), os.path.join(GRAFIKA, "block/amber_block_vs_gold_honey.png"))
    for block, faces in (("decrafting_table", ("top", "front", "side")), ("autodecrafter", ("top", "front", "side"))):
        sheet = new_image(16 * 3 + 2 * 2, 16)
        for i, face in enumerate(faces):
            blit(sheet, outputs[f"block/{block}_{face}"], i * 18, 0)
        write_png(upscale(sheet, 8, checker=False), os.path.join(GRAFIKA, f"block/{block}.png"))
    print("ok: amber, decrafting table, autodecrafter, gui")


if __name__ == "__main__":
    main()
