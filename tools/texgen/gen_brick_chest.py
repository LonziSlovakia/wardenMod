# Brick Chest (12-28 Lonzi: "chestka z brickov ... iný štýl, ale identické prvky zachovaj"): vanilla's chest texture, every
# part where it is - the dark frame, the latch, the inside - only the planks become vanilla bricks and the frame dark mortar.
# Writes textures/entity/chest/brick.png, brick_left.png, brick_right.png.
import os
import sys
import zipfile

sys.path.insert(0, os.path.dirname(__file__))
from png import get, new_image, put, read_png, upscale, write_png  # noqa: E402

MC_JAR = os.environ.get("MC_JAR", "/mnt/c/Users/lonzi/.gradle/caches/fabric-loom/26.4.1/minecraft-client-only.jar")
OUT = os.path.join(os.path.dirname(__file__), "../../src/main/resources/assets/wardenheart/textures/entity/chest")
PREVIEW = os.path.join(os.path.dirname(__file__), "../../build/texgen")


def vanilla(name):
    import io, tempfile
    data = zipfile.ZipFile(MC_JAR).read(f"assets/minecraft/textures/{name}.png")
    with tempfile.NamedTemporaryFile(suffix=".png", delete=False) as f:
        f.write(data)
    img = read_png(f.name)
    os.unlink(f.name)
    return img


# what a pixel of vanilla's chest is: latch, hole, frame, inside or plank
def part(c):
    r, g, b, a = c
    if a == 0:
        return "none"
    if r == g == b:
        return "latch" if r > 90 else "hole"
    if b == 0 or (r - b > 50 and r < 100):
        return "inside"
    if r < 75 and r - b < 25:
        return "frame"
    return "plank"


def frame(c):
    v = (c[0] + c[1] + c[2]) // 3
    return (v + 6, v + 2, v, 255)   # dark mortar, a touch warm


def inside(c):
    return (c[0] + 18, c[1] // 2 + 8, c[2] // 2 + 10, 255)   # the dark of a brick kiln


# few dark pixels around: a knot, the inside of the lid is a large dark square
def lone(base, x, y):
    near = 0
    for dy in (-1, 0, 1):
        for dx in (-1, 0, 1):
            if 0 <= x + dx < base["w"] and 0 <= y + dy < base["h"] and part(get(base, x + dx, y + dy)) == "inside":
                near += 1
    return near < 6


def brick_chest(base, bricks):
    out = new_image(base["w"], base["h"])
    for y in range(base["h"]):
        for x in range(base["w"]):
            c = get(base, x, y)
            kind = part(c)
            if kind == "inside" and lone(base, x, y):
                kind = "plank"   # a knot in the wood (vanilla's dark spots), not the inside of the lid
            if kind == "plank":
                c = get(bricks, x % 16, y % 16)
            elif kind == "frame":
                c = frame(c)
            elif kind == "inside":
                c = inside(c)
            put(out, x, y, c)
    return out


def main():
    bricks = vanilla("block/bricks")
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(PREVIEW, exist_ok=True)
    for name, src in (("brick", "normal"), ("brick_left", "normal_left"), ("brick_right", "normal_right")):
        img = brick_chest(vanilla(f"entity/chest/{src}"), bricks)
        write_png(img, os.path.join(OUT, name + ".png"))
        write_png(upscale(img, 8), os.path.join(PREVIEW, name + "_x8.png"))
    print("written to", os.path.abspath(OUT))


if __name__ == "__main__":
    main()
