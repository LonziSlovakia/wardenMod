# Generates crafting-grid pictures of the mod's recipes for the guide book (Chapter 4).
# Each picture is one glyph of a custom bitmap font (assets/wardenheart/font/recipes.json); GuideBook writes
# that character with the font -> the written book shows the picture. Pictures are drawn straight from
# data/wardenheart/recipe/*.json and item/block textures (ours + vanilla from the Loom-cached client jar).
# Run: python3 tools/texgen/gen_book_recipes.py   then keep RECIPES order in sync with GuideBook.RECIPE_GLYPHS.
import json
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
def icon(item_id):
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


def ingredient(value):
    return value if isinstance(value, str) else value[0]


# Picture of one recipe: 3x3 grid (crafting) or 3 slots in a row (smithing), arrow, result slot.
def recipe_picture(recipe):
    kind = recipe["type"]
    result = recipe["result"]["id"]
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


def main():
    os.makedirs(FONT_TEX_OUT, exist_ok=True)
    os.makedirs(os.path.dirname(FONT_JSON_OUT), exist_ok=True)
    providers = []
    for i, (name, recipe_file) in enumerate(RECIPES):
        recipe = json.load(open(os.path.join(RES, f"data/wardenheart/recipe/{recipe_file}.json")))
        img = recipe_picture(recipe)
        write_png(img, os.path.join(FONT_TEX_OUT, f"recipe_{name}.png"))
        providers.append({"type": "bitmap", "file": f"wardenheart:font/recipe_{name}.png",
                          "height": img["h"], "ascent": GLYPH_ASCENT, "chars": [chr(0xE000 + i)]})
        print(f"U+{0xE000 + i:04X} recipe_{name}.png {img['w']}x{img['h']}")
    with open(FONT_JSON_OUT, "w", newline="\n") as f:
        json.dump({"providers": providers}, f, indent=2, ensure_ascii=True)
        f.write("\n")


if __name__ == "__main__":
    main()
