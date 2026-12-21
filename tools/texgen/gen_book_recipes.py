# Generates crafting-grid pictures of the mod's recipes for the guide book (Chapter 4).
# Each picture is one glyph of a custom bitmap font (assets/wardenheart/font/recipes.json); GuideBook writes
# that character with the font -> the written book shows the picture. Pictures are drawn straight from
# data/wardenheart/recipe/*.json and item/block textures (ours + vanilla from the Loom-cached client jar).
# Run: python3 tools/texgen/gen_book_recipes.py   then keep RECIPES order in sync with GuideBook.RECIPE_GLYPHS.
import json
import math
import os
import zipfile

from png import blit, get, new_image, put, read_png, write_png

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
RES = os.path.join(ROOT, "src/main/resources")
FONT_TEX_OUT = os.path.join(RES, "assets/wardenheart/textures/font")
FONT_JSON_OUT = os.path.join(RES, "assets/wardenheart/font/recipes.json")
MC_JAR = os.environ.get("MC_JAR", "/mnt/c/Users/lonzi/.gradle/caches/fabric-loom/26.2/minecraft-client.jar")

# (picture name, recipe file). Glyph i = chr(0xE000 + i) - GuideBook.RECIPE_GLYPHS uses the same order.
RECIPES = [
    ("claw", "claw"),
    ("echo_shears", "echo_shears"),
    ("ancient_flint", "ancient_flint"),
    ("resonant_igniter", "resonant_igniter"),
    ("template_duplicate", "warden_upgrade_smithing_template_duplicate"),
    ("elytra", "elytra"),
    ("trident", "trident"),
    ("siphoning_table", "siphoning_table"),
    ("warden_gear", "warden_pickaxe_smithing"),
    ("warden_bow", "warden_bow_smithing"),
    ("warden_horn", "warden_horn"),
    ("tuff_mason", "tuff_mason"),
    ("mason_plan", "mason_plan"),
    ("sculk_wisp", "sculk_wisp"),
    ("staff", "staff"),
    ("builder_wand", "builder_wand"),
    ("sculk_digester", "sculk_digester"),
    ("echo_pearl", "echo_pearl"),
    ("spore_honey", "spore_honey"),
    ("cloud_boots", "cloud_boots"),
    # Not crafting-table recipes (v1.5.9, Lonzi: drawn like the others). Anvil and brewing live in code, not in JSON.
    ("tide_bracelet", {"type": "anvil", "left": "minecraft:dried_kelp_block", "right": "wardenheart:pearl_chunk",
                       "result": {"id": "wardenheart:tide_ring"}}),
    ("satiation", {"type": "brewing", "steps": [("potion#385DC6", "wardenheart:spore_honey", "potion#F2B230"),
                                                ("potion#F2B230", "minecraft:redstone", "potion#F2B230")]}),
    ("echo_shard_smelting", "echo_shard_from_frozen"),
    # Bracelet charms: one crafting row each, the charmed bracelet as the result (Rosite is secret - not here).
    ("charms_1", {"type": "rows", "rows": [["wardenheart:tide_ring", "minecraft:string", f"minecraft:{gem}", f"wardenheart:tide_ring_{charm}"]
                                           for gem, charm in (("copper_nugget", "copper"), ("iron_nugget", "iron"), ("gold_nugget", "gold"))]}),
    ("charms_2", {"type": "rows", "rows": [["wardenheart:tide_ring", "minecraft:string", f"minecraft:{gem}", f"wardenheart:tide_ring_{charm}"]
                                           for gem, charm in (("diamond", "diamond"), ("netherite_scrap", "netherite"), ("emerald", "emerald"))]}),
    ("lantern_charm", "tide_ring_charm_lantern"),  # v1.6.1: the ingredients are listed in grid order, so the 3x3 shows Lonzi's layout
    ("pearl_chunk", "pearl_chunk"),  # 12-20: 9 Pearls, the bracelet needs the chunk
    # 12-21 Lonzi: the Autodecrafter and the Amber clones (a + Amber = 2 a; the Heart keeps the original, drawn as 2)
    ("autodecrafter", "autodecrafter"),
    ("amber_pearl", "amber_pearl"),
    ("amber_heart", {"type": "minecraft:crafting_shaped", "pattern": ["AAA", "AHA", "AAA"],
                     "key": {"A": "wardenheart:amber", "H": "wardenheart:warden_heart"}, "result": {"id": "wardenheart:warden_heart", "count": 2}}),
    ("amber_1", {"type": "plus_rows", "rows": [f"minecraft:{m}" for m in ("iron_ingot", "gold_ingot", "copper_ingot", "coal")]}),
    ("amber_2", {"type": "plus_rows", "rows": [f"minecraft:{m}" for m in ("diamond", "emerald", "lapis_lazuli", "redstone")]}),
    ("amber_3", {"type": "plus_rows", "rows": [f"minecraft:{m}" for m in ("quartz", "amethyst_shard", "netherite_scrap")]}),
    ("amber_block", "amber_block"),
]

SLOT = 18
ARROW_W = 22
GLYPH_ASCENT = 7  # top of the picture = top of the text line

# Vanilla slot colors.
SLOT_DARK = (55, 55, 55, 255)
SLOT_LIGHT = (255, 255, 255, 255)
SLOT_FILL = (139, 139, 139, 255)
ARROW = (90, 90, 90, 255)


# --- textures ------------------------------------------------------------------------------------

_jar = None


# Reads a texture "ns:path" (e.g. minecraft:block/sponge) from our resources or the vanilla jar; None if missing.
def load_texture(ref):
    global _jar
    ns, path = ref.split(":", 1) if ":" in ref else ("minecraft", ref)
    rel = f"assets/{ns}/textures/{path}.png"
    local = os.path.join(RES, rel)
    if os.path.exists(local):
        return first_frame(read_png(local))
    if _jar is None:
        _jar = zipfile.ZipFile(MC_JAR)
    try:
        return first_frame(read_png(_jar.read(rel)))
    except KeyError:
        return None


# Reads a model JSON "ns:block/x" from our resources or the vanilla jar; None if missing.
def load_model(ref):
    global _jar
    ns, path = ref.split(":", 1) if ":" in ref else ("minecraft", ref)
    rel = f"assets/{ns}/models/{path}.json"
    local = os.path.join(RES, rel)
    if os.path.exists(local):
        return json.load(open(local))
    if _jar is None:
        _jar = zipfile.ZipFile(MC_JAR)
    try:
        return json.loads(_jar.read(rel))
    except KeyError:
        return None


# Animated textures are tall strips of square frames - keep only the first one.
def first_frame(img):
    if img["h"] <= img["w"]:
        return img
    out = new_image(img["w"], img["w"])
    blit(out, img, 0, 0, 0, 0, img["w"], img["w"])
    return out


# Cuts a rectangle out of an image and scales it (nearest neighbour) to size x size.
def crop_scaled(img, x0, y0, x1, y1, size=16):
    out = new_image(size, size)
    for y in range(size):
        for x in range(size):
            put(out, x, y, get(img, x0 + (x * (x1 - x0)) // size, y0 + (y * (y1 - y0)) // size))
    return out


# Multiplies RGB by a shade factor (GUI block faces are darker on the sides).
def shade(c, f):
    return (int(c[0] * f), int(c[1] * f), int(c[2] * f), c[3])


# Draws a 16x16 isometric cube icon from top/left/right face textures (like blocks in the inventory).
def iso_cube(top, left, right):
    out = new_image(16, 16)
    for py in range(16):
        for px in range(16):
            x, y = px + 0.5, py + 0.5
            u, v = (x - 8) / 16 + y / 8, y / 8 - (x - 8) / 16
            if 0 <= u < 1 and 0 <= v < 1 and y < 8.5:
                put(out, px, py, get(top, int(u * 16), int(v * 16)))
                continue
            if x < 8:
                a, w = x / 8, (y - 4 - 4 * (x / 8)) / 8
                if 0 <= a < 1 and 0 <= w < 1:
                    put(out, px, py, shade(get(left, int(a * 16), int(w * 16)), 0.8))
            else:
                a = (x - 8) / 8
                w = (y - 8 + 4 * a) / 8
                if 0 <= a < 1 and 0 <= w < 1:
                    put(out, px, py, shade(get(right, int(a * 16), int(w * 16)), 0.6))
    return out


# Collects the "textures" map of a model including its parents.
def model_textures(ref):
    textures = {}
    while ref:
        model = load_model(ref)
        if model is None:
            break
        for k, v in model.get("textures", {}).items():
            textures.setdefault(k, v)
        ref = model.get("parent")
    return textures


# 16x16 icon of an item id: flat item texture if there is one, else an isometric cube of its block model.
# A potion bottle with its liquid tinted, as the game colors it ("potion#RRGGBB").
def potion_icon(color_hex):
    tint = tuple(int(color_hex[i:i + 2], 16) for i in (0, 2, 4))
    img = new_image(16, 16)
    blit(img, load_texture("minecraft:item/potion"))
    overlay = load_texture("minecraft:item/potion_overlay")
    for j in range(16):
        for i in range(16):
            c = get(overlay, i, j)
            if c[3] > 0:
                put(img, i, j, tuple(c[k] * tint[k] // 255 for k in range(3)) + (c[3],))
    return img


def icon(item_id):
    if item_id.startswith("potion#"):
        return potion_icon(item_id[7:])
    ns, name = item_id.split(":")
    if name == "heavy_core":  # small cube with sub-UVs (top 0,0-8,8, side 0,8-8,16)
        tex = load_texture("minecraft:block/heavy_core")
        top, side = crop_scaled(tex, 0, 0, 8, 8), crop_scaled(tex, 0, 8, 8, 16)
        return iso_cube(top, side, side)
    for candidate in (f"{ns}:item/{name}", f"{ns}:item/{name}_single"):
        tex = load_texture(candidate)
        if tex is not None:
            return tex
    t = model_textures(f"{ns}:block/{name}")

    # Parent models refer to textures as "#top" - follow those to the real texture path.
    def resolve(value):
        while value.startswith("#"):
            value = t[value[1:]]
        return value

    pick = lambda *keys: load_texture(resolve(next(t[k] for k in keys if k in t)))
    if not any(k in t for k in ("up", "top", "end", "all")):  # flowers and other flat "cross" blocks: their block texture as is
        return load_texture(f"{ns}:block/{name}")
    return iso_cube(pick("up", "top", "end", "all"), pick("south", "front", "side", "all"), pick("east", "side", "all"))


# --- recipe pictures -----------------------------------------------------------------------------

def draw_slot(img, x, y, item=None):
    for i in range(SLOT):
        for j in range(SLOT):
            if i == 0 or j == 0:
                c = SLOT_DARK
            elif i == SLOT - 1 or j == SLOT - 1:
                c = SLOT_LIGHT
            else:
                c = SLOT_FILL
            put(img, x + i, y + j, c)
    if item:
        ic = icon(item)
        for j in range(16):
            for i in range(16):
                c = get(ic, i, j)
                if c[3] > 0:
                    put(img, x + 1 + i, y + 1 + j, c)


# Simple right-pointing arrow like the crafting table's.
def draw_arrow(img, x, y):
    for i in range(ARROW_W - 6):
        for j in range(-1, 2):
            put(img, x + i, y + j, ARROW)
    for k in range(6):
        for j in range(-5 + k, 6 - k):
            put(img, x + ARROW_W - 6 + k, y + j, ARROW)


def draw_count(img, x, y, count):
    # Tiny "2" in the slot's bottom-right corner (3x5 pixel digit, white with dark shadow).
    digits = {"2": ["111", "001", "111", "100", "111"]}
    for j, row in enumerate(digits.get(str(count), [])):
        for i, ch in enumerate(row):
            if ch == "1":
                put(img, x + 13 + i, y + 11 + j, (64, 64, 64, 255))
                put(img, x + 12 + i, y + 10 + j, (255, 255, 255, 255))


PLUS_W = 10


# The "+" between two slots: bars 2 px thick, all four arms 4 px long (an even size, so it has a true center).
def draw_plus(img, x, y):
    half = PLUS_W // 2
    for k in range(PLUS_W):
        for t in (-1, 0):
            put(img, x + k, y + t, ARROW)
            put(img, x + half + t, y - half + k, ARROW)


# One row: [a] + [b] -> [result], the anvil's layout (also each step of the brewing picture).
def plus_row(img, y, a, b, result):
    draw_slot(img, 0, y, a)
    draw_plus(img, SLOT + 3, y + SLOT // 2)
    bx = SLOT + 3 + PLUS_W + 3
    draw_slot(img, bx, y, b)
    draw_arrow(img, bx + SLOT + 4, y + SLOT // 2)
    draw_slot(img, bx + SLOT + 4 + ARROW_W + 4, y, result)


def plus_row_width():
    return SLOT + 3 + PLUS_W + 3 + SLOT + 4 + ARROW_W + 4 + SLOT


def anvil_picture(recipe):
    img = new_image(plus_row_width(), SLOT)
    plus_row(img, 0, recipe["left"], recipe["right"], recipe["result"]["id"])
    return img


# Brewing: one row per step, the bottle first, then what goes in on top.
def brewing_picture(recipe):
    steps = recipe["steps"]
    img = new_image(plus_row_width(), len(steps) * (SLOT + 2) - 2)
    for r, (bottle, added, result) in enumerate(steps):
        plus_row(img, r * (SLOT + 2), bottle, added, result)
    return img


# Crafting rows without a grid around them: [a][b][c] -> [result], one row per recipe.
def rows_picture(recipe):
    rows = recipe["rows"]
    img = new_image(3 * SLOT + 4 + ARROW_W + 4 + SLOT, len(rows) * SLOT)
    for r, (a, b, c, result) in enumerate(rows):
        for i, item in enumerate((a, b, c)):
            draw_slot(img, i * SLOT, r * SLOT, item)
        draw_arrow(img, 3 * SLOT + 4, r * SLOT + SLOT // 2)
        draw_slot(img, 3 * SLOT + 4 + ARROW_W + 4, r * SLOT, result)
    return img


# Amber clones: one row each - the material + Amber -> 2 of the material.
def plus_rows_picture(recipe):
    rows = recipe["rows"]
    img = new_image(plus_row_width(), len(rows) * SLOT)
    for r, item in enumerate(rows):
        plus_row(img, r * SLOT, item, "wardenheart:amber", item)
        draw_count(img, plus_row_width() - SLOT, r * SLOT, 2)
    return img


# Furnace: the item, the furnace's flame under it, arrow, result.
def smelting_picture(recipe):
    flame = load_texture("minecraft:gui/sprites/container/furnace/lit_progress")
    for j in range(flame["h"]):  # the sprite sits on the furnace's grey - only the flame on the book page
        for i in range(flame["w"]):
            c = get(flame, i, j)
            if c[:3] == (198, 198, 198):
                put(flame, i, j, (0, 0, 0, 0))
    img = new_image(SLOT + 4 + ARROW_W + 4 + SLOT, SLOT + 2 + flame["h"])
    draw_slot(img, 0, 0, ingredient(recipe["ingredient"]))
    blit(img, flame, (SLOT - flame["w"]) // 2, SLOT + 2)
    draw_arrow(img, SLOT + 4, SLOT // 2)
    draw_slot(img, SLOT + 4 + ARROW_W + 4, 0, recipe["result"]["id"])
    return img


def ingredient(value):
    return value if isinstance(value, str) else value[0]


# Picture of one recipe: 3x3 grid (crafting) or 3 slots in a row (smithing), arrow, result slot.
def recipe_picture(recipe):
    kind = recipe["type"]
    if kind == "anvil":
        return anvil_picture(recipe)
    if kind == "brewing":
        return brewing_picture(recipe)
    if kind == "rows":
        return rows_picture(recipe)
    if kind == "plus_rows":
        return plus_rows_picture(recipe)
    if kind == "minecraft:smelting":
        return smelting_picture(recipe)
    result = recipe["result"]["id"]
    charm = recipe["result"].get("components", {}).get("wardenheart:ring_charm")
    if charm:
        result = f"wardenheart:tide_ring_{charm}"  # the bracelet with that charm's stone, not the plain one
    if kind == "minecraft:smithing_transform":
        cells = [[ingredient(recipe["template"]), ingredient(recipe["base"]), ingredient(recipe["addition"])]]
    elif kind == "minecraft:crafting_shaped":
        key = recipe["key"]
        cells = [[ingredient(key[c]) if c in key else None for c in row.ljust(3)] for row in recipe["pattern"]]
        while len(cells) < 3:
            cells.append([None, None, None])
    else:
        items = [ingredient(i) for i in recipe["ingredients"]] + [None] * 9
        cells = [items[0:3], items[3:6], items[6:9]]

    rows = len(cells)
    grid_w = 3 * SLOT
    w, h = grid_w + 4 + ARROW_W + 4 + SLOT, rows * SLOT
    img = new_image(w, h)
    for r, row in enumerate(cells):
        for c, item in enumerate(row):
            draw_slot(img, c * SLOT, r * SLOT, item)
    mid = (rows * SLOT) // 2
    draw_arrow(img, grid_w + 4, mid)
    rx, ry = grid_w + 4 + ARROW_W + 4, mid - SLOT // 2
    draw_slot(img, rx, ry, result)
    count = recipe["result"].get("count", 1)
    if count > 1:
        draw_count(img, rx, ry, count)
    return img


# --- decorative chapter pages (full-page glyphs) ---------------------------------------------------

PLATE_W, PLATE_H = 224, 240   # 2x resolution: shown at 112x120, so text can be 1.5x its normal size
PLATE_INK = (11, 74, 85, 255)
PLATE_LINE = (15, 110, 122, 255)
PLATE_NODE = (32, 190, 204, 255)
PLATE_GLYPH_START = 0xE040
# (file, small line, title lines, icon item). Glyph i = chr(PLATE_GLYPH_START + i), order = GuideBook.PLATE_*.
PLATES = [
    ("cover", "A Field Guide", ["WardenHeart"], "wardenheart:warden_heart"),
    ("chapter_1", "Chapter I", ["Special", "Items"], "wardenheart:warden_heart"),
    ("chapter_2", "Chapter II", ["What You'll", "Need"], "minecraft:echo_shard"),
    ("chapter_3", "Chapter III", ["The Rare", "Stuff"], "wardenheart:warden_upgrade_smithing_template"),
    ("chapter_4", "Chapter IV", ["Every", "Recipe"], "minecraft:crafting_table"),
    ("chapter_5", "Chapter V", ["What It", "All Does"], "wardenheart:resonant_igniter"),
]


# Vanilla's ASCII font: returns (sheet, per-character pixel widths).
def load_ascii():
    global _jar
    if _jar is None:
        _jar = zipfile.ZipFile(MC_JAR)
    sheet = read_png(_jar.read("assets/minecraft/textures/font/ascii.png"))
    widths = {}
    for code in range(32, 127):
        cx, cy = (code % 16) * 8, (code // 16) * 8
        right = max((x for x in range(8) for y in range(8) if get(sheet, cx + x, cy + y)[3] > 0), default=2)
        widths[code] = right + 2
    return sheet, widths


def text_width(text, widths, scale):
    return sum(widths[ord(c)] for c in text) * scale


# Draws text with its top-left at (x, y), each font pixel = scale image pixels.
def draw_text(img, text, x, y, scale, color, font):
    sheet, widths = font
    for ch in text:
        code = ord(ch)
        cx, cy = (code % 16) * 8, (code // 16) * 8
        for py in range(8):
            for px in range(8):
                if get(sheet, cx + px, cy + py)[3] > 0:
                    for dy in range(scale):
                        for dx in range(scale):
                            put(img, x + px * scale + dx, y + py * scale + dy, color)
        x += widths[code] * scale


def draw_centered(img, text, y, scale, color, font):
    draw_text(img, text, (PLATE_W - text_width(text, font[1], scale)) // 2, y, scale, color, font)


def fill_rect(img, x, y, w, h, color):
    for py in range(y, y + h):
        for px in range(x, x + w):
            put(img, px, py, color)


# Frame with sculk-like wavy bands top and bottom and glowing nodes in the corners.
def draw_frame(img):
    for x in range(10, PLATE_W - 10):
        wave = int(round(4 * math.sin(x * 0.11)))
        for y0 in (14, PLATE_H - 16):
            fill_rect(img, x, y0 + wave, 2, 2, PLATE_LINE)
    for y in range(26, PLATE_H - 26):
        if y % 10 < 6:
            fill_rect(img, 6, y, 2, 2, PLATE_LINE)
            fill_rect(img, PLATE_W - 8, y, 2, 2, PLATE_LINE)
    for x in (6, PLATE_W - 12):
        for y in (8, PLATE_H - 14):
            fill_rect(img, x, y, 6, 6, PLATE_NODE)
            fill_rect(img, x + 2, y + 2, 2, 2, (210, 255, 255, 255))
    for x in range(40, PLATE_W - 40, 24):
        fill_rect(img, x, 13 + int(round(4 * math.sin(x * 0.11))), 4, 4, PLATE_NODE)


# Paints an icon scaled up, centered horizontally.
def draw_icon(img, item, y, scale):
    ic = icon(item)
    x0 = (PLATE_W - 16 * scale) // 2
    for j in range(16):
        for i in range(16):
            c = get(ic, i, j)
            if c[3] > 0:
                fill_rect(img, x0 + i * scale, y + j * scale, scale, scale, c)


def plate_picture(small, title_lines, item, font):
    img = new_image(PLATE_W, PLATE_H)
    draw_frame(img)
    draw_icon(img, item, 34, 6)
    draw_centered(img, small, 138, 2, PLATE_LINE, font)
    y = 162
    for line in title_lines:
        draw_centered(img, line, y, 3, PLATE_INK, font)
        y += 30
    return img


def main():
    os.makedirs(FONT_TEX_OUT, exist_ok=True)
    os.makedirs(os.path.dirname(FONT_JSON_OUT), exist_ok=True)
    providers = []
    for i, (name, recipe_file) in enumerate(RECIPES):
        recipe = recipe_file if isinstance(recipe_file, dict) else json.load(open(os.path.join(RES, f"data/wardenheart/recipe/{recipe_file}.json")))
        img = recipe_picture(recipe)
        write_png(img, os.path.join(FONT_TEX_OUT, f"recipe_{name}.png"))
        providers.append({"type": "bitmap", "file": f"wardenheart:font/recipe_{name}.png",
                          "height": img["h"], "ascent": GLYPH_ASCENT, "chars": [chr(0xE000 + i)]})
        print(f"U+{0xE000 + i:04X} recipe_{name}.png {img['w']}x{img['h']}")
    font = load_ascii()
    for i, (name, small, title, item) in enumerate(PLATES):
        write_png(plate_picture(small, title, item, font), os.path.join(FONT_TEX_OUT, f"plate_{name}.png"))
        providers.append({"type": "bitmap", "file": f"wardenheart:font/plate_{name}.png",
                          "height": PLATE_H // 2, "ascent": GLYPH_ASCENT, "chars": [chr(PLATE_GLYPH_START + i)]})
    with open(FONT_JSON_OUT, "w", newline="\n") as f:
        json.dump({"providers": providers}, f, indent=2, ensure_ascii=True)
        f.write("\n")


if __name__ == "__main__":
    main()
