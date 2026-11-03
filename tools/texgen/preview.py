# Preview helper: flat upscaled sheet of textures + an isometric cube (top / left / right faces).
# Run: python3 tools/texgen/preview.py out.png top.png left.png right.png [more flat textures...]
import sys

from png import blit, get, new_image, put, read_png, upscale, write_png


# Returns the first 16x16 frame of a (possibly animated) texture.
def first_frame(img):
    return blit(new_image(img["w"], img["w"]), img, 0, 0, 0, 0, img["w"], img["w"])


# Multiplies RGB by f (face shading like in game).
def shade(color, f):
    return tuple(int(c * f) for c in color[:3]) + (color[3],)


# Draws an isometric cube from three square textures; k = pixel size.
def iso_cube(top, left, right, k=8):
    n = top["w"]
    out = new_image(2 * n * k, 2 * n * k)
    # (texture, origin, u axis, v axis, light) - screen-space parallelogram per face
    faces = ((top, (n * k, 0), (k, k / 2), (-k, k / 2), 1.0),
             (left, (0, n * k / 2), (k, k / 2), (0, k), 0.8),
             (right, (n * k, n * k), (k, -k / 2), (0, k), 0.6))
    steps = 2 * k
    for tex, (ox, oy), (ux, uy), (vx, vy), light in faces:
        for i in range(n * steps):
            for j in range(n * steps):
                u, v = i / steps, j / steps
                put(out, int(ox + u * ux + v * vx), int(oy + u * uy + v * vy), shade(get(tex, int(u), int(v)), light))
    return out


# Builds a preview sheet: iso cube on the left, flat textures to the right.
def main(out, top, left, right, *flats):
    faces = [first_frame(read_png(p)) for p in (top, left, right)]
    cube = iso_cube(*faces)
    flat = [upscale(first_frame(read_png(p)), 8) for p in (top, left, right) + flats]
    sheet = new_image(cube["w"] + sum(f["w"] + 8 for f in flat), max(cube["h"], 128), (30, 30, 34, 255))
    blit(sheet, cube, 0, 0)
    x = cube["w"]
    for f in flat:
        blit(sheet, f, x, 0)
        x += f["w"] + 8
    write_png(sheet, out)


if __name__ == "__main__":
    main(*sys.argv[1:])
