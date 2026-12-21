# Generates the Warden Skull texture (32x32 atlas) and its floor + wall block models with 3D horns.
# Run: python3 tools/texgen/gen_warden_skull.py
import json
import os

from png import get, new_image, put, write_png

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
ASSETS = os.path.join(ROOT, "src/main/resources/assets/wardenheart")
TEXTURE = "wardenheart:block/warden_skull"

PALETTE = {
    # v1.5.2 Lonzi: the same colours as the Warden armor (was navy blue): its darks, teals and its muted glow
    "K": (6, 16, 20), "N": (11, 25, 32), "M": (18, 34, 38),        # socket black, dark, darker teal
    "T": (18, 53, 56), "U": (17, 70, 70), "C": (44, 169, 150),     # teal, light teal, the armor's glow
    "B": (230, 232, 220), "b": (185, 194, 187), "x": (127, 149, 146),  # bone white, bone, bone shadow
}

# 8x8 faces. Left column of WEST is the skull's front, right column of EAST is the front.
FACES = {
    "front": ["MNTCCTNM",
              "NMUCCUMN",
              "bBMTTMBb",
              "BKKbbKKB",
              "BKCBBCKB",
              "xBKbbKBx",
              "MbBMMBbM",
              "NxMbbMxN"],
    "back": ["NMNMMNMN",
             "MNTNNTNM",
             "NMNMMNMN",
             "MNNUUNNM",
             "NTNMMNTN",
             "MNNMMNNM",
             "NMTNNTMN",
             "NNMNNMNN"],
    "west": ["bMNTNMNM",
             "BbMNMNTN",
             "bMNMNMNM",
             "KbMNUNMN",
             "xBMNMNMN",
             "bMNMNTNM",
             "BNMNMNMN",
             "xMNMNMNN"],
    "top": ["NMTCCTMN",
            "MNMUUMNM",
            "NTNTTNTN",
            "MNMUUMNM",
            "NMNTTNMN",
            "MNTNNTNM",
            "NMNMMNMN",
            "MNMNNMNM"],
    "bottom": ["KNKNNKNK",
               "NKNKKNKN",
               "KNbNNbNK",
               "NKNKKNKN",
               "KNKNNKNK",
               "NKNKKNKN",
               "KNKNNKNK",
               "NKNKKNKN"],
}

# Where each 8x8 face sits in the 32x32 atlas (pixels).
ATLAS = {"front": (0, 0), "back": (8, 0), "west": (16, 0), "east": (24, 0), "top": (0, 8), "bottom": (8, 8)}

# Horn colour patches (4x4 px each) in the atlas, base -> tip.
HORN_PATCHES = {"base": (16, 8, "xxbx"), "mid": (20, 8, "bxbb"), "upper": (24, 8, "BbBb"), "tip": (28, 8, "BBBb")}

# Left (west) horn segments in floor-model coordinates: (from, to, patch). Right horn is mirrored.
HORN_LEFT = [
    ([1.5, 4.5, 5.5], [4.0, 7.0, 9.0], "base"),       # thick root sticking out of the temple
    ([0.0, 5.5, 6.0], [1.5, 8.5, 8.5], "mid"),        # bends upward
    ([-0.5, 8.5, 6.5], [1.0, 11.5, 8.5], "upper"),    # leans outward
    ([0.0, 11.5, 6.75], [1.25, 13.5, 8.25], "upper"),
    ([0.75, 13.5, 7.0], [1.75, 15.0, 8.0], "tip"),    # tip curls back inward
]

# Item display transforms; sizes from vanilla template_skull, rotations like a carved pumpkin (our face is on north,
# vanilla skull models have it on the opposite side), head computed for an 8px skull.
DISPLAY = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, 3, 0], "scale": [1, 1, 1]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 4, 0], "scale": [1, 1, 1]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.5, 0.5, 0.5]},
    "thirdperson_righthand": {"rotation": [45, 45, 0], "translation": [0, 3, 0], "scale": [0.5, 0.5, 0.5]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 2, 0], "scale": [0.4, 0.4, 0.4]},
    "head": {"rotation": [0, 0, 0], "translation": [0, 7.6, 0], "scale": [1.9, 1.9, 1.9]},
}


# Mirrors a face pattern horizontally (east side is the mirror of west).
def mirror(rows):
    return [r[::-1] for r in rows]


# Paints the 32x32 atlas: skull faces + horn patches.
def skull_texture():
    img = new_image(32, 32)
    faces = dict(FACES, east=mirror(FACES["west"]))
    for name, (ox, oy) in ATLAS.items():
        for y, row in enumerate(faces[name]):
            for x, ch in enumerate(row):
                put(img, ox + x, oy + y, PALETTE[ch])
    for ox, oy, cols in HORN_PATCHES.values():
        for y in range(4):
            for x in range(4):
                put(img, ox + x, oy + y, PALETTE[cols[(x + y) % 4]])
    return img


# UV rectangle (in 0..16 model units, atlas is 32px so 1 unit = 2px) for a pixel rect.
def uv(px, py, w, h):
    return [px / 2, py / 2, (px + w) / 2, (py + h) / 2]


# The 8x8x8 skull cube with every face mapped to its atlas slot.
def skull_element(offset):
    f = [4 + offset[0], 0 + offset[1], 4 + offset[2]]
    t = [12 + offset[0], 8 + offset[1], 12 + offset[2]]
    names = {"north": "front", "south": "back", "west": "west", "east": "east", "up": "top", "down": "bottom"}
    return {"from": f, "to": t,
            "faces": {d: {"uv": uv(*ATLAS[n], 8, 8), "texture": "#skull"} for d, n in names.items()}}


# One horn cuboid; each face samples its patch with UV size equal to the face size (1 px per unit).
def horn_element(frm, to, patch):
    px, py, _ = HORN_PATCHES[patch]
    sx, sy, sz = (min(4, round(to[i] - frm[i] + 0.49)) or 1 for i in range(3))
    sizes = {"north": (sx, sy), "south": (sx, sy), "west": (sz, sy), "east": (sz, sy), "up": (sx, sz), "down": (sx, sz)}
    return {"from": frm, "to": to,
            "faces": {d: {"uv": uv(px, py, w, h), "texture": "#skull"} for d, (w, h) in sizes.items()}}


# Both horns (left as defined, right mirrored across x = 8), shifted by offset.
def horn_elements(offset):
    out = []
    for frm, to, patch in HORN_LEFT:
        f = [frm[i] + offset[i] for i in range(3)]
        t = [to[i] + offset[i] for i in range(3)]
        out.append(horn_element(f, t, patch))
        out.append(horn_element([16 - t[0], f[1], f[2]], [16 - f[0], t[1], t[2]], patch))
    return out


# Full block model; offset moves the skull (floor = 0,0,0; wall = up 4 and back 4 against the wall).
def skull_model(offset, with_display):
    model = {"textures": {"skull": TEXTURE, "particle": TEXTURE},
             "elements": [skull_element(offset)] + horn_elements(offset)}
    if with_display:
        model["display"] = DISPLAY
    return model


# Blockstate: FaceAttached block (face=floor|wall|ceiling, facing=4 directions).
def blockstate():
    rot = {"north": 0, "east": 90, "south": 180, "west": 270}
    variants = {}
    for facing, y in rot.items():
        variants[f"face=floor,facing={facing}"] = {"model": "wardenheart:block/warden_skull", "y": y}
        variants[f"face=wall,facing={facing}"] = {"model": "wardenheart:block/warden_skull_wall", "y": y}
        variants[f"face=ceiling,facing={facing}"] = {"model": "wardenheart:block/warden_skull", "x": 180, "y": (y + 180) % 360}
    return {"variants": variants}


# Writes a JSON file (creating folders as needed).
def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(data, f, indent=2)


# 12-20 Lonzi: the eyes pulse together like sculk (second round: faster, 2 ticks a frame, one pulse in 0.8 s) (vanilla sculk: interpolated frames). Eye pixels = the "C" in the front
# face's eye row; frames stacked top to bottom, eye colour per frame from the Warden armor's speck levels.
EYES = [(2, 4), (5, 4)]
EYE_PULSE = [(23, 85, 83), (44, 169, 150), (37, 219, 191), (100, 238, 218), (100, 238, 218), (37, 219, 191), (44, 169, 150), (23, 85, 83)]
EYE_MCMETA = '{\n  "animation": {\n    "frametime": 3,\n    "interpolate": true\n  }\n}\n'


def pulsing(still):
    out = new_image(32, 32 * len(EYE_PULSE))
    for f, colour in enumerate(EYE_PULSE):
        for y in range(32):
            for x in range(32):
                c = colour + (255,) if (x, y) in EYES else get(still, x, y)
                if c[3]:
                    put(out, x, f * 32 + y, c)
    return out


# Writes all outputs.
def main():
    texture = os.path.join(ASSETS, "textures/block/warden_skull.png")
    write_png(pulsing(skull_texture()), texture)
    with open(texture + ".mcmeta", "w", newline="\n") as f:
        f.write(EYE_MCMETA)
    write_json(os.path.join(ASSETS, "models/block/warden_skull.json"), skull_model([0, 0, 0], True))
    write_json(os.path.join(ASSETS, "models/block/warden_skull_wall.json"), skull_model([0, 4, 4], False))
    write_json(os.path.join(ASSETS, "blockstates/warden_skull.json"), blockstate())
    write_json(os.path.join(ASSETS, "items/warden_skull.json"),
               {"model": {"type": "minecraft:model", "model": "wardenheart:block/warden_skull"}})


if __name__ == "__main__":
    main()
