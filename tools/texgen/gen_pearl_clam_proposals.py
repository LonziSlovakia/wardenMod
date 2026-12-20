# DOČASNÉ (12-20 second round): Pearl Clam redesign proposals - Lonzi: "navrhni nový dizajn... model a hlavne item nech vyzerá inak
# ako 3D model (ako campfire)". Three looks, each a 3D model (open, the pearl inside) + a different flat item icon:
#   a - giant clam: wide ridged shell, zigzag lips, blue-violet mantle with specks; icon = the closed clam from the front, zigzag mouth
#   b - scallop: pink-orange fan with ribs, little "ears" at the hinge; icon = the fan from above (the classic shell shape)
#   c - sculk clam: low dark teal shell with sculk veins, glowing cyan inside; icon = the shell from the side, a cyan gap and the pearl
# No blocks or items are registered: the files live under .../proposal/ and are shown by item_display entities with an item_model
# component (test pearlClamProposals) or in the game: /give @s stick[item_model="wardenheart:proposal/pearl_clam_a"] (or _a_icon).
# After Lonzi picks one: delete this script, assets/wardenheart/{items,models/item,textures/item}/proposal/ and the test section.
# Run: python3 tools/texgen/gen_pearl_clam_proposals.py
import json
import os

from png import new_image, put, write_png

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/wardenheart")
NAMES = ["a", "b", "c"]


def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", newline="\n") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


# --- textures: 16x16, painted per pixel by a function (x, y) -> rgba or None --------------------------

def paint(fn):
    img = new_image(16, 16)
    for y in range(16):
        for x in range(16):
            c = fn(x, y)
            if c is not None:
                put(img, x, y, c if len(c) == 4 else (*c, 255))
    return img


def noise(x, y, seed):
    return ((x * 73 + y * 151 + seed * 37) * 2654435761 >> 7) % 100 / 100.0


SHELL_A = lambda x, y: [(222, 214, 196), (196, 186, 168), (240, 234, 220), (170, 160, 146)][(y // 2 + (x // 4) % 2) % 4]
MANTLE_A = lambda x, y: (120, 230, 255) if noise(x, y, 1) > 0.86 else [(52, 58, 150), (70, 64, 172), (40, 90, 160)][(x + y // 2) % 3]
SHELL_B = lambda x, y: [(236, 132, 96), (250, 170, 120), (214, 104, 82), (250, 196, 150)][(x // 2) % 4] if y % 5 else (196, 92, 72)
INSIDE_B = lambda x, y: (252, 214, 206) if (x + y) % 5 else (240, 190, 186)
SHELL_C = lambda x, y: (41, 223, 235) if noise(x, y, 3) > 0.93 else (20, 120, 130) if noise(x, y, 4) > 0.8 else [(12, 40, 48), (18, 54, 62), (10, 32, 40)][(x + 2 * y) % 3]
INSIDE_C = lambda x, y: (190, 255, 240) if noise(x, y, 5) > 0.8 else (60, 210, 220)


# Item icons: what you see in the inventory, deliberately not the 3D model's view.
def icon_a(x, y):
    # closed giant clam from the front: wide oval, ribs, a zigzag mouth across the middle, a pearl gleam in one gap
    dx, dy = (x - 7.5) / 7.5, (y - 8.5) / 5.5
    if dx * dx + dy * dy > 1.0:
        return None
    zig = 8 + (1 if (x // 2) % 2 else -1)
    if y == zig:
        return (250, 250, 255) if x in (7, 8) else (40, 30, 90)
    if abs(y - zig) == 1 and x in (7, 8):
        return (230, 236, 255)
    edge = dx * dx + dy * dy > 0.7
    return (150, 140, 128) if edge else (226, 218, 200) if x % 3 else (190, 180, 164)


def icon_b(x, y):
    # scallop from above: a fan of ribs from the hinge at the bottom, two ears
    cx, cy = 7.5, 13.5
    dx, dy = x - cx, cy - y
    if 12 <= y <= 14 and 3 <= x <= 12:
        return (214, 104, 82) if y == 14 or x in (3, 12) else (236, 140, 100)
    r = (dx * dx + dy * dy) ** 0.5
    if dy < 0 or r > 11.5:
        return None
    import math
    a = math.atan2(dx, dy)
    if abs(a) > 1.25:
        return None
    rib = int((a + 1.25) / 2.5 * 9)
    if r > 10.6:
        return (196, 92, 72)
    return [(250, 170, 120), (236, 132, 96)][rib % 2] if r > 2 else (214, 104, 82)


def icon_c(x, y):
    # sculk clam from the side: dark shell halves, a glowing cyan gap with the pearl
    if 5 <= y <= 7 and 2 <= x <= 13:
        return (18, 54, 62) if y == 5 or x in (2, 13) else (20, 120, 130)
    if y == 8 and 2 <= x <= 13:
        return (250, 250, 255) if x in (9, 10) else (60, 210, 220)
    if y == 7 and x in (9, 10):
        return (235, 240, 255)
    if 9 <= y <= 12 and 1 + (y - 9) <= x <= 14 - (y - 9):
        return (41, 223, 235) if (x * 3 + y) % 11 == 0 else (12, 40, 48) if y > 9 else (18, 54, 62)
    return None


# --- models -----------------------------------------------------------------------------------------

def box(frm, to, tex, rot=None, uv_faces=None):
    faces = {}
    for face in ("north", "south", "east", "west", "up", "down"):
        faces[face] = {"texture": f"#{(uv_faces or {}).get(face, tex)}"}
    e = {"from": frm, "to": to, "faces": faces}
    if rot:
        e["rotation"] = rot
    return e


PEARL = box([6.5, 1.5, 6.5], [9.5, 4.5, 9.5], "pearl")


def model_a():
    lid = {"origin": [8, 3, 13], "axis": "x", "angle": 45}
    ridge = [box([2 + i * 2, 3, 3], [4 + i * 2, 3 + (1 if i % 2 else 2), 4], "shell") for i in range(6)]   # zigzag lip in front
    return [box([2, 0, 3], [14, 3, 13], "shell", uv_faces={"up": "inside"}), PEARL] + ridge + [
        box([2, 3, 3], [14, 6, 13], "shell", rot=lid, uv_faces={"down": "inside"})]


def model_b():
    lid = {"origin": [8, 1, 13], "axis": "x", "angle": 45}
    bottom = [box([2, 0, 3], [14, 1, 8], "shell", uv_faces={"up": "inside"}), box([3, 0, 8], [13, 1, 11], "shell", uv_faces={"up": "inside"}),
              box([5, 0, 11], [11, 1, 13], "shell", uv_faces={"up": "inside"}), box([3, 0, 12], [5, 1, 14], "shell"), box([11, 0, 12], [13, 1, 14], "shell")]
    top = [box([2, 1, 3], [14, 2, 8], "shell", rot=lid, uv_faces={"down": "inside"}), box([3, 1, 8], [13, 2, 11], "shell", rot=lid, uv_faces={"down": "inside"}),
           box([5, 1, 11], [11, 2, 13], "shell", rot=lid, uv_faces={"down": "inside"})]
    pearl = box([6.5, 1, 5.5], [9.5, 4, 8.5], "pearl")
    return bottom + top + [pearl]


def model_c():
    lid = {"origin": [8, 2, 12], "axis": "x", "angle": 22.5}
    return [box([1, 0, 4], [15, 2, 12], "shell", uv_faces={"up": "inside"}), box([6.5, 1, 6], [9.5, 4, 9], "pearl"),
            box([1, 2, 4], [15, 3.5, 12], "shell", rot=lid, uv_faces={"down": "inside"})]


TEXTURES = {"a": (SHELL_A, MANTLE_A, icon_a, model_a), "b": (SHELL_B, INSIDE_B, icon_b, model_b), "c": (SHELL_C, INSIDE_C, icon_c, model_c)}
DISPLAY = {"gui": {"rotation": [30, 225, 0], "scale": [0.8, 0.8, 0.8]},
           "ground": {"translation": [0, 3, 0], "scale": [0.5, 0.5, 0.5]},
           "fixed": {"scale": [1, 1, 1]},
           "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
           "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.4, 0.4, 0.4]}}


# The pearl copied next to the proposals: an item model may use only one atlas (items), wardenheart:block/pearl is in blocks.
def main():
    tex = os.path.join(ASSETS, "textures/item/proposal")
    os.makedirs(tex, exist_ok=True)
    with open(os.path.join(ASSETS, "textures/block/pearl.png"), "rb") as src, open(os.path.join(tex, "pearl_clam_pearl.png"), "wb") as dst:
        dst.write(src.read())
    for name, (shell, inside, icon, model) in TEXTURES.items():
        tex = os.path.join(ASSETS, "textures/item/proposal")
        os.makedirs(tex, exist_ok=True)
        write_png(paint(shell), os.path.join(tex, f"pearl_clam_{name}_shell.png"))
        write_png(paint(inside), os.path.join(tex, f"pearl_clam_{name}_inside.png"))
        write_png(paint(icon), os.path.join(tex, f"pearl_clam_{name}_icon.png"))
        write_json(os.path.join(ASSETS, f"models/item/proposal/pearl_clam_{name}.json"), {
            "parent": "minecraft:block/block", "ambientocclusion": False, "display": DISPLAY,
            "textures": {"shell": f"wardenheart:item/proposal/pearl_clam_{name}_shell", "inside": f"wardenheart:item/proposal/pearl_clam_{name}_inside",
                         "pearl": "wardenheart:item/proposal/pearl_clam_pearl", "particle": f"wardenheart:item/proposal/pearl_clam_{name}_shell"},
            "elements": model()})
        write_json(os.path.join(ASSETS, f"models/item/proposal/pearl_clam_{name}_icon.json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": f"wardenheart:item/proposal/pearl_clam_{name}_icon"}})
        for suffix in ("", "_icon"):
            write_json(os.path.join(ASSETS, f"items/proposal/pearl_clam_{name}{suffix}.json"),
                       {"model": {"type": "minecraft:model", "model": f"wardenheart:item/proposal/pearl_clam_{name}{suffix}"}})
    print("ok: pearl clam proposals a, b, c (model + icon)")


if __name__ == "__main__":
    main()
