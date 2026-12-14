#!/usr/bin/env python3
"""Art for plan step E4.2 (the Dorma Anim raid). Original pixel art, drawn by code.

  textures/entity/dorma_anim.png          128x128 atlas in flat zones (hull, dark metal, gold, glow, crimson);
                                          DormaAnimModel and RaidTurretModel map every cube into one zone
  textures/entity/dorma_anim_glow.png     the same layout with only the lacrima glow (drawn full-bright)
  textures/entity/dorma_anim_shield.png   64x64 hex lattice for the lacrima shield's swirl layer
  textures/models/armor/kingslayer_layer_1.png / _layer_2.png   the cosmetic Kingslayer armour
  textures/item/kingslayer_<piece>.png    16x16 icons, and models/item/kingslayer_<piece>.json

Run from the repository root:
    python3 tools/art/edolas/make_raid.py
"""
import json
import random
from pathlib import Path

from PIL import Image

ASSETS = Path("common/src/main/resources/assets/arcaneguilds")
NS = "arcaneguilds"

HULL = (58, 70, 88)
DARK = (34, 38, 46)
GOLD = (201, 162, 74)
GLOW = (127, 232, 240)
CRIMSON = (142, 42, 42)
LACQUER = (30, 27, 34)
INK = (16, 14, 20)


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


def zone(img, x0, y0, w, h, base, rng, panel=8, rivets=False):
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            k = 0.92 + rng.random() * 0.12
            if panel and ((x - x0) % panel == 0 or (y - y0) % panel == 0):
                k *= 0.78
            if rivets and (x - x0) % panel == 2 and (y - y0) % panel == 2:
                k = 1.25
            img.putpixel((x, y), shade(base, k) + (255,))


def atlas():
    rng = random.Random(42)
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    zone(img, 0, 0, 64, 64, HULL, rng, panel=8, rivets=True)
    zone(img, 64, 0, 64, 64, DARK, rng, panel=4)
    zone(img, 0, 64, 64, 64, GOLD, rng, panel=0)
    zone(img, 64, 64, 64, 32, GLOW, rng, panel=0)
    zone(img, 64, 96, 64, 32, CRIMSON, rng, panel=6)
    img.save(ASSETS / "textures/entity/dorma_anim.png")
    glow = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    for y in range(64, 96):
        for x in range(64, 128):
            glow.putpixel((x, y), GLOW + (255,))
    glow.save(ASSETS / "textures/entity/dorma_anim_glow.png")


def shield():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    for y in range(64):
        for x in range(64):
            # A hex-ish lattice: three families of lines.
            a = (x + y // 2) % 8 == 0
            b = (x - y // 2) % 8 == 0
            c = y % 8 == 0
            if a or b or c:
                img.putpixel((x, y), (110, 220, 235, 200))
            elif (x * 7 + y * 3) % 23 == 0:
                img.putpixel((x, y), (180, 250, 255, 120))
    img.save(ASSETS / "textures/entity/dorma_anim_shield.png")


# ---- Kingslayer armour (vanilla humanoid armour layout) ----

def faces(u, v, w, h, d):
    """Rectangles (x, y, w, h) of a cube's six faces in its texture: top, bottom, right, front, left, back."""
    return {
        "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h),
    }


def fill(img, rect, base, rng, trim=True):
    x0, y0, w, h = rect
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            edge = trim and (x in (x0, x0 + w - 1) or y in (y0, y0 + h - 1))
            c = GOLD if edge else shade(base, 0.9 + rng.random() * 0.15)
            img.putpixel((x, y), c + (255,))


def put(img, x, y, c):
    img.putpixel((x, y), c + (255,))


def armour():
    rng = random.Random(7)
    one = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    # Helmet: head cube 8x8x8 at (0, 0).
    for name, r in faces(0, 0, 8, 8, 8).items():
        fill(one, r, LACQUER, rng)
    fx, fy, _, _ = faces(0, 0, 8, 8, 8)["front"]
    for x in range(fx + 1, fx + 7):  # the visor slit
        put(one, x, fy + 4, INK)
    put(one, fx + 3, fy + 1, GLOW)  # a lacrima gem on the brow
    put(one, fx + 4, fy + 1, GLOW)
    for x in range(fx + 2, fx + 6):  # a crimson crown band
        put(one, x, fy + 2, CRIMSON)
    # Chest: body cube 8x12x4 at (16, 16); arms 4x12x4 at (40, 16).
    for name, r in faces(16, 16, 8, 12, 4).items():
        fill(one, r, LACQUER, rng)
    bx, by, _, _ = faces(16, 16, 8, 12, 4)["front"]
    for y in range(by + 2, by + 10):  # a crimson sash
        put(one, bx + 1 + (y - by - 2) * 6 // 8, y, CRIMSON)
    put(one, bx + 3, by + 3, GLOW)
    put(one, bx + 4, by + 3, GLOW)
    put(one, bx + 3, by + 4, GLOW)
    put(one, bx + 4, by + 4, GLOW)
    for name, r in faces(40, 16, 4, 12, 4).items():
        fill(one, r, LACQUER, rng)
    # Boots: leg cube 4x12x4 at (0, 16), only the bottom third shows in game but fill it all.
    for name, r in faces(0, 16, 4, 12, 4).items():
        fill(one, r, LACQUER, rng)
    one.save(ASSETS / "textures/models/armor/kingslayer_layer_1.png")

    two = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    for name, r in faces(16, 16, 8, 12, 4).items():
        fill(two, r, LACQUER, rng)
    for name, r in faces(0, 16, 4, 12, 4).items():
        fill(two, r, LACQUER, rng)
    lx, ly, _, _ = faces(0, 16, 4, 12, 4)["front"]
    for y in range(ly + 2, ly + 11, 3):  # gold knee and shin bands
        for x in range(lx, lx + 4):
            put(two, x, y, GOLD)
    two.save(ASSETS / "textures/models/armor/kingslayer_layer_2.png")


ICONS = {
    "helm": [
        "................",
        "................",
        "....GGGGGGGG....",
        "...GLLLLLLLLG...",
        "..GLLLLCCLLLLG..",
        "..GLLLLAALLLLG..",
        "..GLLLLLLLLLLG..",
        "..GLIIIIIIIILG..",
        "..GLLLLLLLLLLG..",
        "..GLLLLLLLLLLG..",
        "..GLLG....GLLG..",
        "..GGG......GGG..",
        "................",
        "................",
        "................",
        "................",
    ],
    "cuirass": [
        "................",
        "..GGGG....GGGG..",
        ".GLLLLGGGGLLLLG.",
        ".GLLLLLLLLLLLLG.",
        ".GLLCLLLLLLLLLG.",
        ".GGLLCLLAALLLGG.",
        "..GLLLCLAALLLG..",
        "..GLLLLCLLLLLG..",
        "..GLLLLLCLLLLG..",
        "..GLLLLLLCLLLG..",
        "..GLLLLLLLCLLG..",
        "..GLLLLLLLLLLG..",
        "..GGGGGGGGGGGG..",
        "................",
        "................",
        "................",
    ],
    "greaves": [
        "................",
        "...GGGGGGGGGG...",
        "...GLLLLLLLLG...",
        "...GLLLCCLLLG...",
        "...GLLLGGLLLG...",
        "...GLLG..GLLG...",
        "...GGGG..GGGG...",
        "...GLLG..GLLG...",
        "...GLLG..GLLG...",
        "...GGGG..GGGG...",
        "...GLLG..GLLG...",
        "...GLLG..GLLG...",
        "...GGGG..GGGG...",
        "................",
        "................",
        "................",
    ],
    "sabatons": [
        "................",
        "................",
        "................",
        "................",
        "................",
        "..GGGG....GGGG..",
        "..GLLG....GLLG..",
        "..GLLG....GLLG..",
        "..GGGG....GGGG..",
        "..GLLG....GLLG..",
        ".GLLLG....GLLLG.",
        "GLLLLG....GLLLLG",
        "GGGGGG....GGGGGG",
        "................",
        "................",
        "................",
    ],
}
KEY = {"G": GOLD, "L": LACQUER, "C": CRIMSON, "A": GLOW, "I": INK}


def icons():
    for piece, rows in ICONS.items():
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch in KEY:
                    img.putpixel((x, y), KEY[ch] + (255,))
        img.save(ASSETS / f"textures/item/kingslayer_{piece}.png")
        (ASSETS / f"models/item/kingslayer_{piece}.json").write_text(json.dumps(
            {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/kingslayer_{piece}"}}, indent=2) + "\n")


if __name__ == "__main__":
    (ASSETS / "textures/models/armor").mkdir(parents=True, exist_ok=True)
    atlas()
    shield()
    armour()
    icons()
    print("raid art written")
