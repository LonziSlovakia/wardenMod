# Generates the Siphoning Table GUI background (176x166 on a 256x256 sheet) from vanilla's stonecutter
# texture, so the frame, inventory grid and slot bevels are pixel-identical to vanilla screens.
# Layout constants must match SiphoningTableMenu (slot positions) and SiphoningTableScreen (list, icon).
# Run: python3 tools/texgen/gen_siphoning_gui.py
import os
import zipfile

from png import blit, new_image, put, read_png, write_png

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
OUT = os.path.join(ROOT, "src/main/resources/assets/wardenheart/textures/gui/container/siphoning_table.png")
MC_JAR = os.environ.get("MC_JAR", "/mnt/c/Users/lonzi/.gradle/caches/fabric-loom/26.2/minecraft-client.jar")

PANEL = (198, 198, 198)
INSET_DARK, INSET_LIGHT = (55, 55, 55), (255, 255, 255)
LIST_FILL, TRACK_FILL = (81, 73, 58), (139, 139, 139)   # stonecutter list brown, scrollbar track gray
ARROW = (139, 139, 139)

# Item positions (top-left of the 16x16 item) - the slot frame is drawn 1px around it.
INPUT_SLOTS = [(8, 17), (8, 35), (8, 53)]      # item, book, sponge
RESULT_SLOT = (36, 53)
LIST_BOX = (57, 15, 96, 56)                     # x, y, w, h incl. 1px bevel (rows live inside)
TRACK_BOX = (154, 15, 14, 56)                   # scrollbar track incl. bevel, scroller sprite is 12 wide


# Fills a rectangle with one color.
def fill(img, x, y, w, h, color):
    for yy in range(y, y + h):
        for xx in range(x, x + w):
            put(img, xx, yy, color)
    return img


# Sunken box like vanilla slots: dark top/left, white bottom/right.
def inset_box(img, x, y, w, h, color):
    fill(img, x, y, w, h, color)
    fill(img, x, y, w - 1, 1, INSET_DARK)
    fill(img, x, y, 1, h - 1, INSET_DARK)
    fill(img, x + 1, y + h - 1, w - 1, 1, INSET_LIGHT)
    fill(img, x + w - 1, y + 1, 1, h - 1, INSET_LIGHT)
    return img


# Small right-pointing arrow (shaft + head) from the sponge slot to the result slot.
def arrow(img, x, y):
    fill(img, x, y + 2, 4, 2, ARROW)
    for i, h in enumerate((6, 4, 2)):
        fill(img, x + 4 + i, y + 3 - h // 2, 1, h, ARROW)
    return img


# Stonecutter background with its upper half cleared, then our slots, arrow, list and track painted in.
def background(stonecutter):
    img = new_image(256, 256)
    blit(img, stonecutter, 0, 0, 0, 0, 176, 166)
    fill(img, 4, 4, 168, 78, PANEL)
    slot = blit(new_image(18, 18), stonecutter, 0, 0, 7, 83, 18, 18)   # a real inventory slot frame
    for x, y in INPUT_SLOTS + [RESULT_SLOT]:
        blit(img, slot, x - 1, y - 1)
    arrow(img, 27, 57)
    inset_box(img, *LIST_BOX, LIST_FILL)
    inset_box(img, *TRACK_BOX, TRACK_FILL)
    return img


# Writes the texture.
def main():
    with zipfile.ZipFile(MC_JAR) as jar:
        stonecutter = read_png(jar.read("assets/minecraft/textures/gui/container/stonecutter.png"))
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    write_png(background(stonecutter), OUT)


if __name__ == "__main__":
    main()
