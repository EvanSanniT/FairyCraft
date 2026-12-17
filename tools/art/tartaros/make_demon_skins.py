#!/usr/bin/env python3
"""Paint the gate demons' skins (Tartaros T1.4, original pixel art) into the free slots of the fx material sheet.

Like every tile there, each is a near-white greyscale pattern that the renderer multiplies by a material's lit or
shade colour. Only slots 20 to 27 are touched; the rest of the sheet is kept exactly as it is.
Run from the repository root:  python3 tools/art/tartaros/make_demon_skins.py
Slot order must match Materials.Tile (HIDE, CHITIN, EMBER, STORMHIDE, BONE, SHROUD, SINEW, FILIGREE).
"""
import math
import random
from pathlib import Path

from PIL import Image

T = 16
SHEET = Path("common/src/main/resources/assets/arcaneguilds/textures/fx/materials.png")
FIRST = 20


def cells(x, y, seed, n=7):
    """Distance to the nearest and second-nearest of n jittered points (tiling Worley noise)."""
    rnd = random.Random(seed)
    pts = [(rnd.uniform(0, T), rnd.uniform(0, T)) for _ in range(n)]
    ds = []
    for px, py in pts:
        for ox in (-T, 0, T):
            for oy in (-T, 0, T):
                ds.append(math.hypot(x + .5 - px - ox, y + .5 - py - oy))
    ds.sort()
    return ds[0], ds[1]


def hide(x, y, r):
    # Leathery plates with dark creases between them, and a faint pore grain.
    a, b = cells(x, y, 11, 6)
    edge = b - a
    v = 236 - a * 5
    if edge < 1.1:
        v = 150
    elif edge < 2:
        v = 196
    return v + r.randint(-6, 6)


def chitin(x, y, r):
    # Overlapping armour bands: a bright ridge at each band's top, darkening to a shadowed lip.
    band = (y + (x // 4) % 2 * 2) % 6
    v = (255, 238, 226, 214, 202, 160)[band]
    if x % 8 == 0 and band < 5:
        v -= 30
    return v + r.randint(-4, 4)


def ember(x, y, r):
    # A charred crust split by bright seams of heat (the seams read hot under an orange tint).
    a, b = cells(x, y, 23, 5)
    edge = b - a
    if edge < 1.0:
        return 255
    return 150 + min(60, a * 6) + r.randint(-8, 8)


def stormhide(x, y, r):
    # Slate hide with forked pale veins running across it.
    v = 196 + 16 * math.sin(x * .6 + y * .25) + r.randint(-6, 6)
    for k, (x0, slope) in enumerate(((2, .9), (9, -.7), (13, .5))):
        xx = (x0 + slope * y + 2 * math.sin(y * .9 + k)) % T
        if abs(x - xx) < .8:
            v = 255
    return v


def bone(x, y, r):
    # Weathered bone: a long grain, scattered pores, a few hairline cracks.
    v = 232 + 10 * math.sin(y * 1.3 + math.sin(x * .7) * 2) + r.randint(-5, 5)
    if (x * 7 + y * 13) % 29 == 0:
        v = 170
    if abs((x * 2 - y) % 19 - 9) < .6 and y % 7 < 4:
        v = 186
    return v


def shroud(x, y, r):
    # Heavy cloth: vertical folds with a woven fleck.
    v = 214 + 30 * math.sin(x * .9 + math.sin(y * .3) * .8)
    if (x + y) % 2 == 0:
        v -= 6
    return v + r.randint(-4, 4)


def sinew(x, y, r):
    # Bare muscle: diagonal striations bunched into bundles.
    v = 222 + 22 * math.sin((x + y * .5) * 1.4) * (0.6 + .4 * math.sin(y * .5))
    if (x + y * 2) % 8 == 0:
        v = 168
    return v + r.randint(-5, 5)


def filigree(x, y, r):
    # Worked gold: scrolling raised lines on a hammered ground.
    d = math.hypot((x % 8) - 3.5, (y % 8) - 3.5)
    v = 214 + r.randint(-10, 10)
    if abs(d - 2.6) < .6 or (x % 8 == 0) or (y % 8 == 0 and x % 4 < 2):
        v = 255
    return v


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
    for i, fn in enumerate((hide, chitin, ember, stormhide, bone, shroud, sinew, filigree)):
        slot = FIRST + i
        sheet.paste(tile(fn, 900 + i * 17), ((slot % cols) * T, (slot // cols) * T))
    sheet.save(SHEET)
    print(f"painted slots {FIRST}..{FIRST + 7} of {SHEET}")


if __name__ == "__main__":
    main()
