# Minimal PNG read/write in pure Python (no Pillow needed, nothing to install).
# Image = dict(w, h, px) where px is a flat list of (r, g, b, a) tuples, row by row.
import struct
import zlib


# Creates an empty (transparent) image of the given size.
def new_image(w, h, color=(0, 0, 0, 0)):
    return {"w": w, "h": h, "px": [color] * (w * h)}


# Returns the pixel at (x, y).
def get(img, x, y):
    return img["px"][y * img["w"] + x]


# Sets the pixel at (x, y); colors without alpha get alpha 255.
def put(img, x, y, color):
    if 0 <= x < img["w"] and 0 <= y < img["h"]:
        img["px"][y * img["w"] + x] = color if len(color) == 4 else (*color, 255)


# Copies a rectangle from src into dst at (dx, dy).
def blit(dst, src, dx=0, dy=0, sx=0, sy=0, w=None, h=None):
    w = src["w"] if w is None else w
    h = src["h"] if h is None else h
    for y in range(h):
        for x in range(w):
            put(dst, dx + x, dy + y, get(src, sx + x, sy + y))
    return dst


# Paeth predictor used by PNG filter type 4.
def _paeth(a, b, c):
    p = a + b - c
    pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
    if pa <= pb and pa <= pc:
        return a
    return b if pb <= pc else c


# Reverses PNG scanline filters, returns list of raw byte rows.
def _unfilter(data, h, stride, bpp):
    rows, prev, i = [], bytearray(stride), 0
    for _ in range(h):
        ftype, line = data[i], bytearray(data[i + 1:i + 1 + stride])
        i += 1 + stride
        for x in range(stride):
            a = line[x - bpp] if x >= bpp else 0
            b, c = prev[x], (prev[x - bpp] if x >= bpp else 0)
            add = (0, a, b, (a + b) // 2, _paeth(a, b, c))[ftype]
            line[x] = (line[x] + add) & 0xFF
        rows.append(line)
        prev = line
    return rows


# Splits a byte row into samples of the given bit depth (1, 2, 4 or 8 bits).
def _samples(row, depth, count):
    if depth == 8:
        return list(row[:count])
    per, mask, out = 8 // depth, (1 << depth) - 1, []
    for byte in row:
        for k in range(per):
            out.append((byte >> (8 - depth * (k + 1))) & mask)
    return out[:count]


# Reads a non-interlaced PNG (gray, rgb, palette, gray+alpha, rgba; 8-bit or palette/gray <8-bit).
# Accepts a file path or the raw PNG bytes.
def read_png(path):
    raw = path if isinstance(path, bytes) else open(path, "rb").read()
    pos, idat, plte, trns = 8, b"", None, None
    while pos < len(raw):
        length, ctype = struct.unpack(">I4s", raw[pos:pos + 8])
        chunk = raw[pos + 8:pos + 8 + length]
        if ctype == b"IHDR":
            w, h, depth, color, _, _, interlace = struct.unpack(">IIBBBBB", chunk)
        elif ctype == b"PLTE":
            plte = [tuple(chunk[i:i + 3]) for i in range(0, len(chunk), 3)]
        elif ctype == b"tRNS":
            trns = chunk
        elif ctype == b"IDAT":
            idat += chunk
        pos += 12 + length
    assert interlace == 0 and (depth == 8 or color in (0, 3)), f"unsupported png {path}"
    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[color]
    stride = (w * channels * depth + 7) // 8
    rows = _unfilter(zlib.decompress(idat), h, stride, max(1, channels * depth // 8))
    img = new_image(w, h)
    for y, row in enumerate(rows):
        s = _samples(row, depth, w * channels)
        for x in range(w):
            v = s[x * channels:(x + 1) * channels]
            if color == 3:
                a = trns[v[0]] if trns and v[0] < len(trns) else 255
                put(img, x, y, (*plte[v[0]], a))
            elif color == 0:
                # tRNS on a gray image = one gray value that means "transparent" (e.g. iron_ingot.png).
                transparent = trns is not None and v[0] == struct.unpack(">H", trns[:2])[0]
                g = v[0] * 255 // ((1 << depth) - 1)
                put(img, x, y, (g, g, g, 0 if transparent else 255))
            elif color == 4:
                put(img, x, y, (v[0], v[0], v[0], v[1]))
            elif color == 2:
                put(img, x, y, (*v, 255))
            else:
                put(img, x, y, tuple(v))
    return img


# Writes an image as 8-bit RGBA PNG.
def write_png(img, path):
    def chunk(t, d):
        return struct.pack(">I", len(d)) + t + d + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)
    raw = b"".join(b"\x00" + bytes(c for p in img["px"][y * img["w"]:(y + 1) * img["w"]] for c in p)
                   for y in range(img["h"]))
    data = (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", img["w"], img["h"], 8, 6, 0, 0, 0))
            + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))
    open(path, "wb").write(data)


# Nearest-neighbour upscale (for previews), transparent pixels get a checker background.
def upscale(img, k, checker=True):
    out = new_image(img["w"] * k, img["h"] * k)
    for y in range(out["h"]):
        for x in range(out["w"]):
            c = get(img, x // k, y // k)
            if checker and c[3] < 255:
                bg = 60 if ((x // 8) + (y // 8)) % 2 else 40
                a = c[3] / 255
                c = tuple(int(c[i] * a + bg * (1 - a)) for i in range(3)) + (255,)
            put(out, x, y, c)
    return out
