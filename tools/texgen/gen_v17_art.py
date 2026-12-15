# 2026-12-13 proposals for Lonzi (pick, then the chosen ones go to src): Warden armour icons, Ancient Flint,
# Builder's Wand with a star, Pearl, Cloud Boots, Mason plan badges (farm, build), Warden Horn.
# Vanilla shapes are recoloured by brightness, so their shading stays.
# Run: python3 tools/texgen/gen_v17_art.py <out dir>     (files <name>_<variant>.png; armour as still images)
import math
import os
import sys
import zipfile

import gen_v12_art as v12
from png import get, new_image, put, read_png, write_png

SPECK = (44, 169, 150)
WARDEN_RAMP = [(6, 14, 18), (11, 25, 32), (18, 34, 38), (18, 53, 56), (17, 70, 70), (27, 96, 91), (37, 125, 116)]
GLOW, GLOW_W = (41, 223, 235), (170, 252, 255)
BONE_RAMP = [(40, 44, 40), (62, 66, 58), (84, 90, 80), (112, 120, 104), (140, 150, 128), (162, 175, 134),
             (190, 198, 165), (209, 214, 182), (232, 234, 212)]


# Vanilla item texture from the Minecraft jar.
def vanilla(name):
    return read_png(zipfile.ZipFile(v12.MC_JAR).read(f"assets/minecraft/textures/item/{name}.png"))


# Brightness of a colour (0-255).
def lum(c):
    return round(0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2])


# Copy of img where each colour becomes the ramp colour of the same brightness rank (dark -> light).
def recolor(img, ramp):
    levels = sorted({lum(get(img, x, y)) for y in range(img["h"]) for x in range(img["w"]) if get(img, x, y)[3]})
    out = new_image(img["w"], img["h"])
    for y in range(img["h"]):
        for x in range(img["w"]):
            c = get(img, x, y)
            if c[3]:
                i = round(levels.index(lum(c)) / max(1, len(levels) - 1) * (len(ramp) - 1))
                put(out, x, y, ramp[i] + (255,))
    return out


# Puts letters of rows at (x0, y0) with the colours of pal; "." is skipped.
def paint(img, x0, y0, rows, pal):
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                put(img, x0 + x, y0 + y, pal[ch] + (255,))
    return img


# Warden armour icon: netherite shape in the warden colours (shading kept) + the specks of our current icon.
def armor(piece, current):
    out = recolor(vanilla(f"netherite_{piece}"), WARDEN_RAMP)
    for y in range(16):
        for x in range(16):
            if get(current, x, y)[:3] == SPECK and get(out, x, y)[3] and get(out, x, y)[:3] != WARDEN_RAMP[0]:
                put(out, x, y, SPECK + (255,))
    return out


# Ancient Flint: vanilla flint, a: deepslate grey with a glowing cyan edge, b: dark sculk.
def ancient_flint(variant):
    ramps = {"a": [(8, 10, 14), (20, 24, 30), (30, 35, 42), (42, 48, 56), (58, 66, 74), (41, 180, 190), (90, 240, 250)],
             "b": [(5, 8, 12), (9, 14, 18), (12, 30, 36), (15, 58, 66), (20, 110, 125), GLOW, GLOW_W]}
    return recolor(vanilla("flint"), ramps[variant])


STAR = ["..Y..", "YYWYY", ".YYY.", ".Y.y."]  # 12-14: a bigger star and Lonzi's own drawing were tried - he wants this small one
STAR_COLORS = {"a": {"Y": (255, 215, 64), "W": (255, 250, 210), "y": (214, 150, 30)},
               "b": {"Y": GLOW, "W": (220, 255, 255), "y": (20, 110, 125)},
               "c": {"Y": (196, 122, 255), "W": (244, 222, 255), "y": (120, 58, 190)}}  # c: purple, Lonzi's pick


# Builder's Wand with a star on the tip instead of the purple crystal (a: gold, b: sculk cyan, c: purple), two sparkles.
def builder_wand(variant, sparkles=True):
    rows = ["." * 16] * 4 + v12.ICONS["builder_wand"][4:]
    img = v12.icon_image(rows)
    pal = STAR_COLORS[variant]
    paint(img, 11, 0, STAR, pal)
    if sparkles:
        put(img, 9, 1, pal["W"] + (255,))
        put(img, 15, 5, pal["W"] + (255,))
    return img


WHITE = (255, 255, 255)
# 8 frames: the star twinkles (centre or tips go white) and sparks fly off it and fade (white -> purple -> dark purple).
# 12-14 Lonzi: a 32-frame version was worse - back to 8, only without the frame where both bottom points went white.
WAND_FRAMES = 8
# 12-14 Lonzi: more sparks flying off it - 7 paths, 2-3 sparks in the air in every frame
WAND_TWINKLE = {1: [(13, 1), (13, 0)], 2: [(11, 1), (15, 1)], 4: [(13, 1)]}
WAND_SPARKS = [((10, 2), (9, 1), (8, 0), 0), ((10, 1), (8, 2), (7, 2), 1), ((13, 4), (13, 5), (14, 6), 2),
               ((14, 4), (15, 5), (15, 6), 3), ((10, 3), (9, 3), (8, 4), 4), ((11, 0), (10, 0), (9, 0), 5),
               ((15, 3), (15, 4), (15, 5), 6)]


# Builder's Wand as an animated strip (purple star, Lonzi 12-14: "twinkle and let sparks fly off it").
def builder_wand_frames():
    pal = STAR_COLORS["c"]
    frames = []
    for f in range(WAND_FRAMES):
        img = builder_wand("c", sparkles=False)
        for x, y in WAND_TWINKLE.get(f, []):
            put(img, x, y, WHITE + (255,))
        for *path, start in WAND_SPARKS:
            age = (f - start) % WAND_FRAMES
            if age < 3:
                x, y = path[age]
                put(img, x, y, (pal["W"], pal["Y"], pal["y"])[age] + (255,))
        frames.append(img)
    out = new_image(16, 16 * len(frames))
    for i, img in enumerate(frames):
        for y in range(16):
            for x in range(16):
                put(out, x, 16 * i + y, get(img, x, y))
    return out


PEARL_TONES = {"a": [(120, 112, 132), (176, 168, 186), (208, 202, 216), (230, 226, 236), (246, 244, 250), (255, 255, 255)],
               "b": [(140, 96, 120), (200, 150, 175), (226, 186, 204), (242, 214, 226), (252, 236, 242), (255, 255, 255)]}
PEARL_RIM = {"a": ((198, 214, 236), (236, 204, 222)), "b": ((214, 196, 236), (246, 206, 196))}


# Pearl: a shaded ball lit from the top left, a white shine, a bluish and a pinkish shimmer on the rim.
def pearl(variant):
    tones, (cool, warm) = PEARL_TONES[variant], PEARL_RIM[variant]
    img, r, c = new_image(16, 16), 4.6, 8.0
    light = (-0.5, -0.6, 0.62)
    norm = math.sqrt(sum(a * a for a in light))
    for y in range(16):
        for x in range(16):
            dx, dy = (x + 0.5 - c) / r, (y + 0.5 - c) / r
            d = dx * dx + dy * dy
            if d > 1:
                continue
            nz = math.sqrt(1 - d)
            shade = (dx * light[0] + dy * light[1] + nz * light[2]) / norm
            tone = 0 if d > 0.8 and shade < 0.55 else min(4, max(1, int((shade + 0.2) * 4.2)))
            put(img, x, y, tones[tone] + (255,))
    put(img, 6, 6, tones[5] + (255,))
    put(img, 5, 7, cool + (255,))
    put(img, 10, 10, warm + (255,))
    return img


# Lonzi liked the old pearl best: same shape and outline, but shaded round like an ender pearl (12-14: "not a straight
# shadow"): a ball lit from the top left, darker in a ring toward the edge, a white shine, a pink and a blue shimmer.
PEARL_RING = [(172, 152, 184), (190, 172, 200), (208, 193, 217), (225, 214, 231), (240, 233, 244), (250, 247, 251)]
PEARL_OUTLINE = (150, 130, 150)


def pearl_touched(old):
    img = new_image(16, 16)
    cx, cy, r = 8.0, 9.0, 5.0
    light = (-0.45, -0.55, 0.7)
    norm = math.sqrt(sum(a * a for a in light))
    for y in range(16):
        for x in range(16):
            c = get(old, x, y)
            if not c[3]:
                continue
            if c[:3] == PEARL_OUTLINE:
                put(img, x, y, c)
                continue
            dx, dy = (x + 0.5 - cx) / r, (y + 0.5 - cy) / r
            d = min(1.0, dx * dx + dy * dy)
            shade = (dx * light[0] + dy * light[1] + math.sqrt(1 - d) * light[2]) / norm
            tone = min(5, max(0, int((shade + 0.3) * 4.4)))
            if d > 0.55:
                tone = max(0, tone - 1)
            put(img, x, y, PEARL_RING[tone] + (255,))
    for x, y, col in ((6, 6, (255, 255, 255)), (5, 7, (255, 255, 255)), (6, 7, (252, 250, 253)),
                      (10, 10, (232, 198, 220)), (5, 11, (200, 210, 234))):
        put(img, x, y, col + (255,))
    return img


BOOT_RAMPS = {
    "white": [(48, 58, 82), (78, 92, 120), (150, 168, 200), (192, 206, 230), (226, 236, 250), (242, 248, 255), (255, 255, 255)],
    "blue": [(12, 22, 52), (24, 46, 96), (40, 82, 160), (60, 112, 204), (90, 150, 232), (130, 186, 246), (182, 216, 255)],
}
WING_LEFT = [(0, 3, "W"), (0, 4, "w"), (1, 4, "W"), (1, 5, "w"), (2, 5, "W"), (1, 6, "W"), (2, 6, "w"), (2, 7, "W")]
PUFFS = [(1, 13, "w"), (2, 13, "W"), (3, 13, "w"), (5, 13, "W"), (10, 13, "W"), (12, 13, "w"), (13, 13, "W"), (14, 13, "w"),
         (0, 12, "W"), (15, 12, "W")]


# Cloud Boots from the iron boots shape. a: white cloud boots with puffs under the soles, b: blue with white wings,
# c: white with light blue wings, d: blue with wings and cloud puffs.
def cloud_boots(variant):
    img = recolor(vanilla("iron_boots"), BOOT_RAMPS["white" if variant in "ac" else "blue"])
    wing = {"W": (255, 255, 255), "w": (200, 214, 236)} if variant in "bd" else {"W": (150, 205, 255), "w": (90, 150, 230)}
    puff = {"W": (255, 255, 255), "w": (214, 226, 244)}
    if variant != "a":
        for x, y, ch in WING_LEFT:
            put(img, x, y, wing[ch] + (255,))
            put(img, 15 - x, y, wing[ch] + (255,))
    if variant in "ad":
        for x, y, ch in PUFFS:
            put(img, x, y, puff[ch] + (255,))
    return img


# 12-14 Lonzi: row 6 (was 8, then 5), two pixels per boot are enough
GOLD_BAND = [(4, 6, (252, 222, 92)), (5, 6, (232, 186, 48)), (10, 6, (252, 222, 92)), (11, 6, (232, 186, 48))]


# Lonzi's pick: blue Cloud Boots with white wings (b) and a gold band around the ankle (the recipe has a gold ingot).
def cloud_boots_chosen():
    img = cloud_boots("b")
    for x, y, col in GOLD_BAND:
        put(img, x, y, col + (255,))
    return img


BADGE_COLORS = {"Y": (232, 196, 80), "y": (176, 130, 40), "g": (110, 150, 50), "O": (242, 140, 40), "o": (196, 88, 20),
                "G": (70, 170, 50), "R": (196, 64, 52), "r": (150, 44, 40), "w": (226, 212, 172), "c": GLOW, "d": (107, 58, 38),
                "B": (176, 80, 60), "b": (140, 60, 46), "m": (210, 200, 186)}
BADGES = {
    "farm_a": ["..Y...", ".YyY..", "..Yy..", ".yYy..", "..g...", ".g...."],     # wheat
    "farm_b": ["....GG", "...GG.", "..OO..", ".OOo..", "OOo...", "o....."],     # carrot
    "build_a": ["..RR..", ".RRrr.", "RRRrrr", ".wwww.", ".wcwd.", ".wwwd."],    # little house
    "build_b": ["BBmBBb", "mmmmmm", "BbBBmB", "mmmmmm", "BBmBbB", "mmmmmm"],    # brick wall
}


# Mason plan with a new badge in the bottom right corner (same paper as now).
def mason_plan(badge):
    img = v12.rotated(v12.icon_image(v12.ICONS["mason_plan"]), v12.PLAN_TILT, 0, 0)
    return paint(img, 10, 10, BADGES[badge], BADGE_COLORS)


# Warden Horn from the goat horn shape. a: bone horn with a sculk band, b: dark sculk horn with a bone mouthpiece.
# Both have a glowing cyan mouth.
def warden_horn(variant):
    horn = vanilla("goat_horn")
    if variant == "a":
        img = recolor(horn, BONE_RAMP)
        band = [(2, 8, (15, 58, 66)), (3, 8, (20, 110, 125)), (4, 8, GLOW), (5, 8, (20, 110, 125)), (6, 8, (15, 58, 66)),
                (2, 9, (11, 25, 32)), (3, 9, (15, 58, 66)), (4, 9, (15, 58, 66)), (5, 9, (11, 25, 32)), (6, 9, (15, 58, 66))]
    else:
        img = recolor(horn, [(4, 8, 10), (6, 14, 18), (9, 20, 25)] + WARDEN_RAMP[1:])
        bone = recolor(horn, BONE_RAMP)
        band = [(x, y, get(bone, x, y)[:3]) for y in range(16) for x in range(11, 16) if get(bone, x, y)[3]]
        band += [(4, 7, SPECK), (6, 10, SPECK), (8, 12, SPECK)]
    for x, y, col in band:
        if get(img, x, y)[3]:
            put(img, x, y, col + (255,))
    for x, col in ((2, (16, 62, 60)), (3, (12, 48, 48)), (4, (9, 38, 38)), (5, (12, 48, 48)), (6, (16, 62, 60))):  # 12-14 Lonzi: dark sculk green inside
        put(img, x, 4, col + (255,))
    return img


# Writes the textures Lonzi chose on 2026-12-13 (Cloud Boots on 12-14) into the mod (tex = textures dir). Still pictures of the
# blinking ones are in tools/texgen/still. gen_v12_art.main() calls this at the end, so a full regeneration keeps them.
# 12-15 Lonzi: the boots on the player blue like the item (they were grey), gold band around the ankle (row 27 of the leg sides).
# still/cloud_worn_gray.png = the old grey texture; its shades keep their order on the item's blue ramp.
CLOUD_RAMP = [(60, 112, 204), (90, 150, 232), (130, 186, 246), (182, 216, 255)]
WORN_GOLD = [(232, 186, 48), (252, 222, 92)]


def cloud_worn(grey):
    lums = sorted({sum(get(grey, x, y)[:3]) for x in range(64) for y in range(32) if get(grey, x, y)[3]})
    out = new_image(64, 32)
    for y in range(32):
        for x in range(64):
            c = get(grey, x, y)
            if not c[3]:
                continue
            i = lums.index(sum(c[:3])) * (len(CLOUD_RAMP) - 1) // max(1, len(lums) - 1)
            put(out, x, y, CLOUD_RAMP[i] + (255,))
    for x in range(16):
        if get(out, x, 27)[3]:
            put(out, x, 27, WORN_GOLD[(x // 4) % 2 == 1] + (255,))   # front and back faces light, sides darker
    return out


# Little wings at the heels (CloudWingsLayer): a flat 6x5 feather plane, both faces (west at u 0, east at u 6, v 6).
WING = ["....LW", "..LWWW", ".LWWWS", "LWWWS.", "SSWS.."]
WING_COLORS = {"W": (255, 255, 255), "L": (200, 214, 236), "S": (150, 186, 236)}


def cloud_wings():
    img = new_image(16, 16)
    for face_u in (0, 6):
        for v, row in enumerate(WING):
            for u, ch in enumerate(row if face_u == 0 else row[::-1]):
                if ch != ".":
                    put(img, face_u + u, 6 + v, WING_COLORS[ch] + (255,))
    return img


def apply_chosen(tex):
    import gen_sculk_shimmer
    here = os.path.dirname(os.path.abspath(__file__))
    for piece in ("helmet", "chestplate", "leggings", "boots"):
        target = os.path.join(tex, f"item/warden_{piece}.png")
        write_png(gen_sculk_shimmer.strip(read_png(os.path.join(here, f"still/warden_{piece}.png"))), target)
        with open(target + ".mcmeta", "w", newline="\n") as fh:
            fh.write(gen_sculk_shimmer.MCMETA)
    write_png(warden_horn("b"), os.path.join(tex, "item/warden_horn.png"))
    # 12-14 Lonzi drew his own 8-frame wand (still/builder_wand_lonzi.gif, 32x32 with 2x2 pixels, grey background);
    # still/builder_wand_lonzi.png is it at 16x16 with a transparent background - used as it is
    write_png(read_png(os.path.join(here, "still/builder_wand_lonzi.png")), os.path.join(tex, "item/builder_wand.png"))
    with open(os.path.join(tex, "item/builder_wand.png.mcmeta"), "w", newline="\n") as fh:
        fh.write(gen_sculk_shimmer.MCMETA)
    write_png(pearl_touched(read_png(os.path.join(here, "still/pearl.png"))), os.path.join(tex, "item/pearl.png"))
    write_png(mason_plan("farm_b"), os.path.join(tex, "item/mason_plan_farm.png"))
    write_png(mason_plan("build_a"), os.path.join(tex, "item/mason_plan_build.png"))
    write_png(cloud_boots_chosen(), os.path.join(tex, "item/cloud_boots.png"))
    write_png(cloud_worn(read_png(os.path.join(here, "still/cloud_worn_gray.png"))), os.path.join(tex, "entity/equipment/humanoid/cloud.png"))
    write_png(cloud_wings(), os.path.join(tex, "entity/cloud_wings.png"))


if __name__ == "__main__":
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    tex = os.path.join(v12.ASSETS, "textures/item")
    for piece in ("helmet", "chestplate", "leggings", "boots"):
        write_png(armor(piece, read_png(os.path.join(tex, f"warden_{piece}.png"))), os.path.join(out, f"warden_{piece}_a.png"))
    for var in "ab":
        write_png(ancient_flint(var), os.path.join(out, f"ancient_flint_{var}.png"))
        write_png(builder_wand(var), os.path.join(out, f"builder_wand_{var}.png"))
        write_png(pearl(var), os.path.join(out, f"pearl_{var}.png"))
        write_png(warden_horn(var), os.path.join(out, f"warden_horn_{var}.png"))
    for var in "abcd":
        write_png(cloud_boots(var), os.path.join(out, f"cloud_boots_{var}.png"))
    for badge in BADGES:
        name, var = badge.split("_")
        write_png(mason_plan(badge), os.path.join(out, f"mason_plan_{name}_{var}.png"))
    print("ok")
