# Pearl Chunk (12-20, Lonzi: "9 pearl v craftingu zrobí pearl chunk čo bude ako iceball len perleťovo biele", then Pearl Chunk +
# Dried Kelp Block = the basic bracelet). Proposals, 16x16 like vanilla items:
#   a  vanilla 26.4 ice_ball's shape, recoloured to our pearl's palette (light by light)
#   b  like a, plus a soft mother-of-pearl shimmer (pink / blue / mint tints across it)
#   c  a lump of fused pearls: five small round pearls stuck together, each with its own highlight
#   d  a raw chunk of nacre: an angular lump with wavy layers in it
# Output: grafika/item/pearl_chunk_<v>_new.png (x16) + pearl_chunk_navrhy.png (all of them next to ice_ball and our pearl);
# the CHOSEN variant goes to textures/item/pearl_chunk.png. Run: python3 tools/texgen/gen_pearl_chunk.py
import math
import os
import zipfile

from png import get, new_image, put, read_png, upscale, write_png

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
OUT = os.path.join(ROOT, "grafika/item")
TEXTURE = os.path.join(ROOT, "src/main/resources/assets/wardenheart/textures/item/pearl_chunk.png")
MC_JAR = os.environ.get("MC_JAR", "/mnt/c/Users/lonzi/.gradle/caches/fabric-loom/26.4.1/minecraft-client.jar")
CHOSEN = "b"

OUTLINE_LIGHT = (165, 148, 168)
OUTLINE_DARK = (132, 113, 137)
RAMP = [(190, 172, 200), (208, 193, 217), (225, 214, 231), (240, 233, 244), (250, 247, 251), (255, 255, 255)]
PINK = (240, 200, 222)
BLUE = (196, 212, 240)
MINT = (204, 238, 226)


def lum(c):
    return 0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2]


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def ice_ball():
    return read_png(zipfile.ZipFile(MC_JAR).read("assets/minecraft/textures/item/ice_ball.png"))


def is_edge(img, x, y):
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        nx, ny = x + dx, y + dy
        if not (0 <= nx < 16 and 0 <= ny < 16) or get(img, nx, ny)[3] == 0:
            return True
    return False


# a: every opaque pixel of ice_ball takes the pearl colour of the same brightness rank; the rim stays a rim.
def recolour(src):
    img = new_image(16, 16)
    inner = sorted({lum(get(src, x, y)) for x in range(16) for y in range(16) if get(src, x, y)[3] and not is_edge(src, x, y)})
    for y in range(16):
        for x in range(16):
            c = get(src, x, y)
            if c[3] == 0:
                continue
            if is_edge(src, x, y):
                put(img, x, y, (*(OUTLINE_LIGHT if x + y < 16 else OUTLINE_DARK), 255))
            else:
                rank = inner.index(lum(c)) / max(1, len(inner) - 1)
                put(img, x, y, (*RAMP[min(len(RAMP) - 1, int(rank * len(RAMP)))], 255))
    return img


# b: a with soft tints by position - mother-of-pearl shimmer, brightest pixels stay white.
def shimmer(src):
    img = recolour(src)
    for y in range(16):
        for x in range(16):
            c = get(img, x, y)
            if c[3] == 0 or is_edge(img, x, y) or c[:3] == RAMP[-1]:
                continue
            t = (x - y + 16) / 32.0
            tint = PINK if t > 0.58 else BLUE if t < 0.42 else MINT
            put(img, x, y, (*lerp(c[:3], tint, 0.45), 255))
    return img


def sphere_pixel(dx, dy, r):
    d = math.hypot(dx, dy) / r
    light = max(0.0, min(1.0, 0.55 - (dx + dy) / (r * 2.6) - d * d * 0.35))
    return d, light


# c: five round pearls fused into one lump, each shaded on its own, the front ones over the back ones.
def fused():
    img = new_image(16, 16)
    pearls = [(5.6, 5.8, 3.4, PINK), (10.4, 5.4, 3.1, BLUE), (4.8, 10.6, 3.0, MINT), (11.0, 10.6, 3.1, PINK), (8.0, 8.4, 3.8, None)]
    depth = {}
    for i, (cx, cy, r, tint) in enumerate(pearls):
        for y in range(16):
            for x in range(16):
                d, light = sphere_pixel(x + 0.5 - cx, y + 0.5 - cy, r)
                if d > 1.0:
                    continue
                c = RAMP[min(len(RAMP) - 1, int(light * len(RAMP)))]
                if tint and light < 0.75:
                    c = lerp(c, tint, 0.4)
                if d > 0.8:
                    c = lerp(c, OUTLINE_DARK, 0.45)
                if 0.3 < math.hypot(x + 0.5 - cx + r * 0.4, y + 0.5 - cy + r * 0.4) < 0.9:
                    c = (255, 255, 255)
                depth[(x, y)] = i
                put(img, x, y, (*c, 255))
    for (x, y) in list(depth):
        if is_edge(img, x, y):
            put(img, x, y, (*(OUTLINE_LIGHT if x + y < 16 else OUTLINE_DARK), 255))
    return img


# d: an angular lump of raw nacre with wavy pink / blue / mint layers through it.
def nacre():
    img = new_image(16, 16)
    poly = [(4, 3), (10, 2), (13, 5), (14, 10), (11, 13), (5, 14), (2, 10), (2, 6)]
    def inside(px, py):
        hit = False
        for i in range(len(poly)):
            (x1, y1), (x2, y2) = poly[i], poly[(i + 1) % len(poly)]
            if (y1 > py) != (y2 > py) and px < x1 + (py - y1) * (x2 - x1) / (y2 - y1):
                hit = not hit
        return hit
    for y in range(16):
        for x in range(16):
            if not inside(x + 0.5, y + 0.5):
                continue
            facet = 0.85 if x < 8 and y < 8 else 0.7 if x >= 8 and y < 9 else 0.55 if y >= 9 and x < 9 else 0.45
            band = math.sin((y + 0.5) * 1.3 + math.sin((x + 0.5) * 0.7) * 1.6)
            c = RAMP[int(facet * (len(RAMP) - 1))]
            tint = PINK if band > 0.45 else BLUE if band < -0.45 else MINT
            c = lerp(c, tint, 0.35 + 0.15 * abs(band))
            put(img, x, y, (*c, 255))
    for y in range(16):
        for x in range(16):
            if get(img, x, y)[3] and is_edge(img, x, y):
                put(img, x, y, (*(OUTLINE_LIGHT if x + y < 16 else OUTLINE_DARK), 255))
    put(img, 5, 5, (255, 255, 255, 255))
    put(img, 6, 4, (255, 255, 255, 255))
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    src = ice_ball()
    variants = {"a": recolour(src), "b": shimmer(src), "c": fused(), "d": nacre()}
    pearl = read_png(os.path.join(ROOT, "src/main/resources/assets/wardenheart/textures/item/pearl.png"))
    for name, img in variants.items():
        write_png(upscale(img, 16, checker=False), os.path.join(OUT, f"pearl_chunk_{name}_new.png"))
    row = [src, pearl] + list(variants.values())
    sheet = new_image(len(row) * 20, 20, (40, 42, 48, 255))
    for i, img in enumerate(row):
        for y in range(16):
            for x in range(16):
                c = get(img, x, y)
                if c[3]:
                    put(sheet, i * 20 + 2 + x, 2 + y, c)
    write_png(upscale(sheet, 10, checker=False), os.path.join(OUT, "pearl_chunk_navrhy.png"))
    write_png(variants[CHOSEN], TEXTURE)
    print("ok: ice_ball | pearl | a b c d ->", os.path.join(OUT, "pearl_chunk_navrhy.png"))


if __name__ == "__main__":
    main()
