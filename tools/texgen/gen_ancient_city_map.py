# Ancient City map marker (Lonzi 12-15): 8x8 like the vanilla trial chambers marker - a deepslate frame
# (the city's portal) with a cyan sculk glow inside, black outline.
# Run: python3 tools/texgen/gen_ancient_city_map.py
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from png import new_image, put, write_png

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
OUT = os.path.join(ROOT, "src/main/resources/assets/wardenheart/textures/map/decorations/ancient_city.png")
ROWS = [
    "........",
    "KKKKKKK.",
    "KLLDLLK.",
    "KLtctLK.",
    "KDcCcDK.",
    "KLtctLK.",
    "KLLDLLK.",
    "KKKKKKK.",
]
COLORS = {"K": (0, 0, 0), "L": (78, 78, 86), "D": (52, 52, 60), "t": (12, 70, 80), "c": (40, 190, 205), "C": (150, 250, 255)}


# The marker from the rows above, '.' = transparent.
def marker():
    img = new_image(8, 8)
    for y, row in enumerate(ROWS):
        for x, ch in enumerate(row):
            if ch in COLORS:
                put(img, x, y, COLORS[ch] + (255,))
    return img


if __name__ == "__main__":
    write_png(marker(), OUT)
    print("ok:", os.path.normpath(OUT))
