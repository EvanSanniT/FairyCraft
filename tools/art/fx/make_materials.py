#!/usr/bin/env python3
"""Draw the FairyCraft spell material sheet (original pixel art, generated).

Each 16x16 tile is a near-white grey pattern. The renderer multiplies it by a
material's lit or shade colour, so one tile serves both cel tones. Run from the
repository root:  python3 tools/art/fx/make_materials.py
Tile order must match Materials.java (Tile enum).
"""
import math, random
from pathlib import Path
from PIL import Image

T = 16
COLS, ROWS = 8, 4
OUT = Path("common/src/main/resources/assets/arcaneguilds/textures/fx/materials.png")


def tile(fn, seed):
    rnd = random.Random(seed)
    img = Image.new("RGBA", (T, T))
    for y in range(T):
        for x in range(T):
            v = fn(x, y, rnd)
            if isinstance(v, tuple):
                img.putpixel((x, y), v)
            else:
                v = max(0, min(255, int(v)))
                img.putpixel((x, y), (v, v, v, 255))
    return img


def white(x, y, r):
    return 255


def flare(x, y, r):
    # Soft round glow with a pixel-stepped falloff (alpha carries the shape).
    d = math.hypot(x - 7.5, y - 7.5) / 7.5
    a = 0 if d >= 1 else int(255 * (1 - d) ** 1.6)
    a = (a // 32) * 32
    return (255, 255, 255, a)


def ice(x, y, r):
    # Faceted ice: diagonal cleavage planes and bright glints.
    band = ((x + 2 * y) // 5) % 3
    v = (226, 240, 250)[band]
    if (x - y) % 11 == 0:
        v = 255
    if (x * 7 + y * 3) % 23 == 0:
        v = 205
    return v


def water(x, y, r):
    w = math.sin((x + 3 * math.sin(y * 0.7)) * 0.8)
    return 222 + 22 * w + (14 if (x + y * 5) % 17 == 0 else 0)


def flame(x, y, r):
    t = math.sin(x * 1.3 + math.sin(y * 0.9) * 2) * (1 - y / 18)
    return 230 + 25 * t


def wind(x, y, r):
    s = (y * 3 + x // 4) % 7
    return 255 if s == 0 else 232 if s < 3 else 244


def lightning(x, y, r):
    zig = 7 + (2 if (y // 2) % 2 else -2)
    return 255 if abs(x - zig) <= 1 else 236


def earth(x, y, r):
    v = 214 + r.randint(-14, 14)
    if (x * 5 + y * 9) % 19 < 2:
        v = 186
    if (x + y) % 13 == 0:
        v = 245
    return v


def steel(x, y, r):
    v = 228 + 10 * math.sin(y * 1.1)
    if x == y or x == y + 1:
        v = 255
    return v


def card(x, y, r):
    edge = x in (0, 15) or y in (0, 15)
    inner = x in (2, 13) or y in (2, 13)
    return 200 if edge else 255 if inner else 240


def gun(x, y, r):
    d = math.hypot(x - 7.5, y - 7.5)
    return 255 if int(d) % 4 == 0 else 235


def fur(x, y, r):
    return 210 + 30 * ((x * 3 + y) % 4 == 0) + r.randint(-8, 8)


def iron(x, y, r):
    rivet = (x % 8 in (2, 3)) and (y % 8 in (2, 3))
    seam = x % 8 == 7 or y % 8 == 7
    return 255 if rivet else 196 if seam else 228


def demon(x, y, r):
    crack = abs((x * 2 + y) % 13 - 6) < 1 or abs((y * 3 - x) % 17 - 8) < 1
    return 255 if crack else 214 + ((x ^ y) & 3) * 6


def rune(x, y, r):
    ring = abs(math.hypot(x - 7.5, y - 7.5) - 5) < 0.8
    return 255 if ring or (x == 7 and 4 < y < 11) else 225


def main():
    tiles = [white, flare, ice, water, flame, wind, lightning, earth,
             steel, card, gun, fur, iron, demon, rune]
    sheet = Image.new("RGBA", (T * COLS, T * ROWS), (0, 0, 0, 0))
    for i, fn in enumerate(tiles):
        sheet.paste(tile(fn, i * 31 + 7), ((i % COLS) * T, (i // COLS) * T))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(OUT)
    print(f"wrote {OUT} with {len(tiles)} tiles")


if __name__ == "__main__":
    main()
