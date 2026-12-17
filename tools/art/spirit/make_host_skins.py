#!/usr/bin/env python3
"""Paint the Spirit World hosts' cloth and skin (original pixel art) into the last four slots of the fx sheet.

Like every tile there, each is a near-white greyscale pattern that the renderer multiplies by a material's lit or
shade colour. Only slots 28 to 31 are touched; the rest of the sheet is kept exactly as it is.
Run from the repository root:  python3 tools/art/spirit/make_host_skins.py
Slot order must match Materials.Tile (BROCADE, SILK, FLEECE, PORCELAIN).
"""
import math
import random
from pathlib import Path

from PIL import Image

T = 16
SHEET = Path("common/src/main/resources/assets/arcaneguilds/textures/fx/materials.png")
FIRST = 28


def brocade(x, y, r):
    # Heavy woven cloth: a fine twill, and a repeating four-point star worked in raised thread.
    v = 210 + (8 if (x + y) % 3 == 0 else 0) + 6 * math.sin(x * .8) + r.randint(-4, 4)
    cx, cy = (x + 4) % 8 - 3.5, (y + (x // 8) * 4) % 8 - 3.5
    if (abs(cx) < .6 and abs(cy) < 2.6) or (abs(cy) < .6 and abs(cx) < 2.6) or (abs(cx) < 1.1 and abs(cy) < 1.1):
        v = 255
    elif abs(cx) < 1.6 and abs(cy) < 1.6:
        v = 180                                   # a shadow round each star, so it reads as raised
    return v


def silk(x, y, r):
    # Soft drapery: long vertical folds catching light, with a faint sheen across them.
    v = 222 + 26 * math.sin(x * .75 + .6 * math.sin(y * .35)) + 6 * math.sin((x + y) * .4)
    return v + r.randint(-3, 3)


def fleece(x, y, r):
    # Curled wool or mane: small round tufts, bright on top and shadowed below.
    a = ((x + (y // 3) % 2 * 2) % 4) - 1.5
    b = (y % 3) - 1
    d = math.hypot(a, b * 1.2)
    v = 250 - d * 26 - (12 if b > 0 else 0)
    return v + r.randint(-6, 6)


def porcelain(x, y, r):
    # Smooth glazed skin: nearly flat, a soft highlight and a few glints of starlight.
    v = 238 + 10 * math.cos((x - 5) * .25) * math.cos((y - 5) * .25)
    if (x * 5 + y * 11) % 37 == 0:
        v = 255
    return v + r.randint(-2, 2)


def tile(fn, seed):
    rnd = random.Random(seed)
    img = Image.new("RGBA", (T, T))
    for y in range(T):
        for x in range(T):
            v = max(0, min(255, int(fn(x, y, rnd))))
            img.putpixel((x, y), (v, v, v, 255))
    return img


def main():
    sheet = Image.open(SHEET).convert("RGBA")
    cols = sheet.width // T
    for i, fn in enumerate((brocade, silk, fleece, porcelain)):
        slot = FIRST + i
        sheet.paste(tile(fn, 1300 + i * 19), ((slot % cols) * T, (slot // cols) * T))
    sheet.save(SHEET)
    print(f"painted slots {FIRST}..{FIRST + 3} of {SHEET}")


if __name__ == "__main__":
    main()
