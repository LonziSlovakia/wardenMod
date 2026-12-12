# Double Claw from the real Claw pixels (no resampling, so nothing turns into grey mush):
#   a = a second, shaded Claw behind it, moved up and right (like two stacked items)
#   b = a second, shaded, mirrored Claw behind it (opening the other way), moved up and right - two claws back to back
# Run: python3 tools/texgen/gen_double_claw.py <a|b> <claw.png> <out.png>
import sys

from png import get, new_image, put, read_png, write_png

BACK_SHADE = 0.62  # the back claw is darker, so the front one stays readable


# Copy of img with RGB multiplied by f.
def shaded(img, f):
    out = new_image(img["w"], img["h"])
    for y in range(img["h"]):
        for x in range(img["w"]):
            r, g, b, a = get(img, x, y)
            put(out, x, y, (int(r * f), int(g * f), int(b * f), a))
    return out


# Copy of img mirrored left to right.
def mirrored(img):
    out = new_image(img["w"], img["h"])
    for y in range(img["h"]):
        for x in range(img["w"]):
            put(out, img["w"] - 1 - x, y, get(img, x, y))
    return out


# Draws src onto dst moved by (dx, dy); transparent pixels and pixels outside the canvas are skipped.
def stamp(dst, src, dx, dy):
    for y in range(src["h"]):
        for x in range(src["w"]):
            c = get(src, x, y)
            if c[3] and 0 <= x + dx < dst["w"] and 0 <= y + dy < dst["h"]:
                put(dst, x + dx, y + dy, c)
    return dst


# Double Claw image for the variant.
def double_claw(claw, variant):
    out = new_image(claw["w"], claw["h"])
    if variant == "a":
        stamp(out, shaded(claw, BACK_SHADE), 2, -2)
        return stamp(out, claw, -1, 1)
    stamp(out, shaded(mirrored(claw), BACK_SHADE), 2, -2)
    return stamp(out, claw, -1, 1)


if __name__ == "__main__":
    write_png(double_claw(read_png(sys.argv[2]), sys.argv[1]), sys.argv[3])
