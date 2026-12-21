# DOČASNÉ (12-20 third round): Pearl Clam - Lonzi kept the current look ("je to fajn") and wants proposals that are the same clam
# with small improvements. Each builds on the one before:
#   d - ribs fanning out from the hinge (instead of flat stripes), lighter towards the lips, a shine on the pearl
#   e - d + mother-of-pearl inside that shifts pink -> violet -> blue -> mint, a bigger round pearl
#   f - e + the lid a bit more open, little wavy teeth on its lip, a dark hinge at the back
# (The rejected a/b/c - giant clam, scallop, sculk clam - are deleted.)
# No blocks or items are registered: the files live under .../proposal/ and are shown by item_display entities with an item_model
# component (test pearlClamProposals) or in the game: /give @s stick[item_model="wardenheart:proposal/pearl_clam_d"].
# After Lonzi picks one: copy its textures/elements into the real pearl_clam models (gen_v15_art.py), then delete this script,
# assets/wardenheart/{items,models/item,textures/item}/proposal/ and the test section.
# Run: python3 tools/texgen/gen_pearl_clam_proposals.py
import copy
import json
import math
import os

from png import new_image, put, write_png

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/wardenheart")
NAMES = ["d", "e", "f"]
SIDES = ["north", "south", "east", "west", "up", "down"]


def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", newline="\n") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


def paint(fn):
    img = new_image(16, 16)
    for y in range(16):
        for x in range(16):
            put(img, x, y, (*fn(x, y), 255))
    return img


def jitter(x, y, seed):
    return ((x * 73 + y * 151 + seed * 37) * 2654435761 >> 7) % 17 - 8


# Shell: the current pinkish grey, but ribs fanning out from the hinge (back middle) and lighter towards the lips.
def shell_ribs(x, y):
    angle = math.atan2(x - 7.5, 16.5 - y)
    rib = int((angle + 1.6) * 4.2) % 2 == 0
    light = 0.92 + 0.08 * (1 - y / 15)
    base = (200, 172, 164) if not rib else (176, 146, 140)
    j = jitter(x, y, 15) // 4
    return tuple(max(0, min(255, int(c * light) + j)) for c in base)


# Inside, current: mother-of-pearl, pinkish white with a faint blue sheen.
def inside_now(x, y):
    t = ((x + y) % 8) / 8.0
    return (int(232 - 20 * t), int(214 - 10 * t), int(226 + 14 * t))


# Inside, iridescent: soft diagonal bands pink -> violet -> blue -> mint, all pale.
def inside_iridescent(x, y):
    bands = [(240, 214, 226), (226, 212, 244), (210, 226, 248), (214, 242, 232)]
    t = ((x + y * 0.6) / 4.0) % len(bands)
    a, b = bands[int(t)], bands[(int(t) + 1) % len(bands)]
    f = t - int(t)
    return tuple(int(a[i] + (b[i] - a[i]) * f) for i in range(3))


# Pearl with a shine: the faces take their UV from where the pearl sits (x 6-10, y 6-10), the top-left of that is brightest.
def pearl_shiny(x, y):
    d = math.hypot(x - 6.6, y - 6.6)
    if d < 1.0:
        return (255, 255, 255)
    v = max(0.0, 1.0 - d / 6.0)
    return (int(218 + 34 * v), int(206 + 40 * v), int(220 + 32 * v))


def load_current():
    with open(os.path.join(ASSETS, "models/block/pearl_clam_open.json")) as f:
        return json.load(f)


def is_lid(element):
    return element.get("rotation") is not None


def is_pearl(element):
    return all(face["texture"] == "#pearl" for face in element["faces"].values())


def box(a, b, texture, rotation=None):
    element = {"from": a, "to": b, "faces": {side: {"texture": texture} for side in SIDES}}
    if rotation is not None:
        element["rotation"] = dict(rotation)
    return element


# e/f: a rounder, bigger pearl - three crossing boxes of 3 instead of one 2x2x2 cube.
def round_pearl():
    return [box([6.5, 1, 7], [9.5, 3.5, 9], "#pearl"), box([7, 1, 6.5], [9, 3.5, 9.5], "#pearl"), box([7, 0.75, 7], [9, 4, 9], "#pearl")]


# f: the lid's lip gets little wavy teeth.
def lid_teeth(rotation):
    return [box([x0, 2.0, 2.6], [x0 + 2.0, 3.0, 3.0], "#shell", rotation) for x0 in [4.5, 7.0, 9.5]]


def variant_model(name, current):
    model = copy.deepcopy(current)
    elements = model["elements"]
    if name in ("e", "f"):
        elements = [e for e in elements if not is_pearl(e)] + round_pearl()
    if name == "f":
        for e in elements:
            if is_lid(e):
                e["rotation"]["angle"] = 30.0
        lid_rotation = next(e["rotation"] for e in elements if is_lid(e))
        elements += lid_teeth(lid_rotation) + [box([5.5, 1, 12.6], [10.5, 3.2, 13.6], "#hinge")]
    model["elements"] = elements
    tex = f"wardenheart:item/proposal/pearl_clam_{name}"
    model["textures"] = {"shell": tex + "_shell", "inside": tex + "_inside", "pearl": tex + "_pearl", "particle": tex + "_shell"}
    if name == "f":
        model["textures"]["hinge"] = tex + "_hinge"
    return model


def write_textures(name, tex_dir):
    write_png(paint(shell_ribs), os.path.join(tex_dir, f"pearl_clam_{name}_shell.png"))
    write_png(paint(inside_now if name == "d" else inside_iridescent), os.path.join(tex_dir, f"pearl_clam_{name}_inside.png"))
    write_png(paint(pearl_shiny), os.path.join(tex_dir, f"pearl_clam_{name}_pearl.png"))
    if name == "f":
        write_png(paint(lambda x, y: (92 + jitter(x, y, 3) // 2, 74, 72)), os.path.join(tex_dir, f"pearl_clam_{name}_hinge.png"))


# The rejected proposals a/b/c and their pearl copy go.
def delete_old():
    old = {f"pearl_clam_{n}{suffix}" for n in "abc" for suffix in ["", "_icon"]} | {"pearl_clam_pearl"}
    for kind in ["items", "models/item", "textures/item"]:
        folder = os.path.join(ASSETS, kind, "proposal")
        if os.path.isdir(folder):
            for file in os.listdir(folder):
                if os.path.splitext(file)[0] in old:
                    os.remove(os.path.join(folder, file))


def main():
    tex_dir = os.path.join(ASSETS, "textures/item/proposal")
    os.makedirs(tex_dir, exist_ok=True)
    delete_old()
    current = load_current()
    for name in NAMES:
        write_textures(name, tex_dir)
        write_json(os.path.join(ASSETS, f"models/item/proposal/pearl_clam_{name}.json"), variant_model(name, current))
        write_json(os.path.join(ASSETS, f"items/proposal/pearl_clam_{name}.json"),
                   {"model": {"type": "minecraft:model", "model": f"wardenheart:item/proposal/pearl_clam_{name}"}})
    print("ok: pearl clam proposals", ", ".join(NAMES), "(the current clam with small improvements)")


if __name__ == "__main__":
    main()
