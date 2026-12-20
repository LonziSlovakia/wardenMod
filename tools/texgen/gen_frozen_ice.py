# Deep Ice and Frozen Cache, new look 12-15 (Lonzi): our ice a little turquoise (so it can't be mixed up with vanilla's blue
# ices, 26.4 has several new ones), the Frozen Cache like real thick ice, not glass: frosty and cloudy with air bubbles and a
# white rim, clearer in the middle where the frozen item shows. Melting stages 1-3 crack like a block being mined: the
# cracks start at one spot and spread, every stage keeps the cracks of the one before.
# Run: python3 tools/texgen/gen_frozen_ice.py [preview.png]
import colorsys
import math
import os
import random
import sys
import zipfile

sys.path.insert(0, os.path.dirname(__file__))
from png import get, new_image, put, read_png, write_png

MC_JAR = os.environ.get("MC_JAR", "/mnt/c/Users/lonzi/.gradle/caches/fabric-loom/26.2/minecraft-client.jar")
TEX = os.path.join(os.path.dirname(__file__), "..", "..", "src/main/resources/assets/wardenheart/textures/block")
TURQUOISE = 0.50     # hue: 0.5 = cyan, vanilla ice ~0.61
CACHE_ALPHA = (200, 185, 168, 150)   # the ice thins as it melts


def vanilla(name):
    return read_png(zipfile.ZipFile(MC_JAR).read(f"assets/minecraft/textures/{name}.png"))


# Recolors an ice texture toward turquoise; light = brightness shift, contrast = pattern strength.
def turquoise(img, light=0.0, contrast=1.3, sat=1.15):
    out = new_image(16, 16)
    for y in range(16):
        for x in range(16):
            r, g, b, a = get(img, x, y)
            h, l, s = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
            l = min(1.0, max(0.0, 0.5 + (l - 0.5) * contrast + light))
            nr, ng, nb = colorsys.hls_to_rgb(h + (TURQUOISE - h) * 0.45, l, min(1.0, s * sat))
            put(out, x, y, (int(nr * 255), int(ng * 255), int(nb * 255), a))
    return out


def deep_ice(packed):
    return turquoise(packed, light=-0.10)


# The intact cache: turquoise ice, frosted (whiter, denser) toward the rim, clearer in the middle, a few air bubbles.
def cache_base(ice, alpha):
    rnd = random.Random(7)
    out = new_image(16, 16)
    tq = turquoise(ice, light=-0.02, contrast=1.15, sat=1.2)
    for y in range(16):
        for x in range(16):
            r, g, b, _ = get(tq, x, y)
            edge = min(x, y, 15 - x, 15 - y)
            frost = max(0.0, 1.0 - edge / 3.5) * 0.55     # milky frost near the rim
            r, g, b = (int(c + (235 - c) * frost) for c in (r, g, b))
            clear = max(0.0, 1.0 - math.hypot(x - 7.5, y - 7.5) / 6.0)   # clearer toward the middle, smoothly
            a = alpha + int(45 * frost) - int(40 * clear)
            put(out, x, y, (r, g, b, min(255, a)))
    for x in range(16):     # a white frost line on the very edge, so it reads as a block of ice
        for y in (0, 15):
            put(out, x, y, (230, 248, 250, 235))
            put(out, y, x, (230, 248, 250, 235))
    for _ in range(5):      # small air bubbles: a white dot with a darker underside
        x, y = rnd.randrange(2, 14), rnd.randrange(2, 13)
        put(out, x, y, (245, 255, 255, 230))
        put(out, x, y + 1, (90, 170, 175, 210))
    return out


# Cracks from one spot (like mining): branches that grow each stage; stage n draws the first n "rounds" of the same branches.
def cracks(img, stage):
    rnd = random.Random(42)
    branches = []
    for _ in range(7):
        x, y = 6 + rnd.randrange(4), 6 + rnd.randrange(4)
        angle = rnd.random() * math.tau
        steps = []
        for _ in range(9):
            angle += rnd.uniform(-0.6, 0.6)
            x, y = x + math.cos(angle), y + math.sin(angle)
            steps.append((int(round(x)), int(round(y))))
        branches.append(steps)
    for round_ in range(stage):
        for b, steps in enumerate(branches):
            if b > 2 + 2 * round_:
                continue
            for x, y in steps[: 3 + 3 * round_]:
                if 0 < x < 15 and 0 < y < 15:
                    put(img, x, y, (250, 255, 255, 250))
                    if 0 < y + 1 < 15 and get(img, x, y + 1)[0] < 240:
                        r, g, b2, a = get(img, x, y + 1)
                        put(img, x, y + 1, (int(r * 0.7), int(g * 0.78), int(b2 * 0.8), min(255, a + 20)))   # the crack's shadow
    return img


# Melting: a wet sheen (lighter, thinner) and a few drops running down from the cracks.
def melt(img, stage):
    rnd = random.Random(stage * 13)
    for _ in range(stage * 2):
        x, y = rnd.randrange(2, 14), rnd.randrange(3, 10)
        for dy in range(rnd.randint(2, 4)):
            put(img, x, min(14, y + dy), (210, 250, 250, 235))
    return img


def main(preview=None):
    # 12-20 Lonzi: Deep Ice is gone (the cache is wrapped in vanilla blue ice now); deep_ice() stays only for previews of the old look
    faces = []
    for stage, alpha in enumerate(CACHE_ALPHA):
        img = melt(cracks(cache_base(vanilla("block/ice"), alpha), stage), stage)
        write_png(img, os.path.join(TEX, "frozen_cache.png" if stage == 0 else f"frozen_cache_melt{stage}.png"))
        faces.append(img)
    print("ok: frozen_cache + 3 melt stages")


if __name__ == "__main__":
    main()
