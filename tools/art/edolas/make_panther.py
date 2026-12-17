#!/usr/bin/env python3
"""Art for the Panther Captain (E3.7, redrawn): a tall Exceed warrior in his battle form, black-furred with a
cat's head, ears, muzzle and tail, a scar over one eye, in the Royal Army's dark plate with brass trim.
Original pixel art, drawn by code. Layout matches PantherModel (a HumanoidModel plus extra cubes, 64x64).

  textures/entity/panther_captain_exceed.png

Run from the repository root:
    python3 tools/art/edolas/make_panther.py
"""
import random
from pathlib import Path

from PIL import Image

OUT = Path("common/src/main/resources/assets/arcaneguilds/textures/entity/panther_captain_exceed.png")
FUR = (30, 27, 38)
SHEEN = (52, 44, 70)
MUZZLE = (70, 66, 78)
STEEL = (44, 48, 58)
BRASS = (184, 146, 70)
EYE = (226, 196, 92)
SCAR = (150, 140, 150)
NOSE = (16, 14, 20)
CRIMSON = (120, 34, 40)


def faces(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
            "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def fill(img, rect, base, rng, trim=None, sheen=False):
    x0, y0, w, h = rect
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            c = base
            if sheen and rng.random() < 0.18:
                c = SHEEN
            k = 0.92 + rng.random() * 0.12
            c = tuple(min(255, int(v * k)) for v in c)
            if trim and (y == y0 + h - 1 or x in (x0, x0 + w - 1) and h > 3):
                c = trim
            img.putpixel((x, y), c + (255,))


def cube(img, u, v, w, h, d, base, rng, trim=None, sheen=False):
    for r in faces(u, v, w, h, d).values():
        fill(img, r, base, rng, trim, sheen)


def main():
    rng = random.Random(11)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    cube(img, 0, 0, 8, 8, 8, FUR, rng, sheen=True)          # head
    fx, fy = 8, 8                                            # the head's front face
    for x, y in ((fx + 1, fy + 3), (fx + 2, fy + 3), (fx + 5, fy + 3), (fx + 6, fy + 3)):
        img.putpixel((x, y), EYE + (255,))
    for x in (fx + 2, fx + 5):
        img.putpixel((x, fy + 3), (20, 16, 10, 255))          # slit pupils
    for i in range(5):                                       # the scar over his left eye
        img.putpixel((fx + 5 + (i % 2), fy + 1 + i), SCAR + (255,))
    cube(img, 32, 0, 2, 3, 1, FUR, rng)                      # ears (shared)
    for x, y in ((33, 2), (33, 3)):
        img.putpixel((x, y), (90, 60, 80, 255))              # inner ear
    cube(img, 40, 0, 4, 3, 2, MUZZLE, rng)                   # muzzle
    img.putpixel((40 + 2 + 1, 2 + 0), NOSE + (255,))
    img.putpixel((40 + 2 + 2, 2 + 0), NOSE + (255,))
    cube(img, 16, 16, 8, 12, 4, STEEL, rng, trim=BRASS)      # body: breastplate
    bx, by = 20, 20
    for y in range(by + 3, by + 9):
        img.putpixel((bx + 3, y), CRIMSON + (255,))
        img.putpixel((bx + 4, y), CRIMSON + (255,))
    cube(img, 40, 16, 4, 12, 4, FUR, rng, sheen=True)        # arms: fur with a bracer
    for x in range(40, 56):
        for y in (26, 27):
            img.putpixel((x, y), STEEL + (255,))
        img.putpixel((x, 25), BRASS + (255,))
    cube(img, 0, 16, 4, 12, 4, STEEL, rng)                   # legs: greaves
    for x in range(0, 16):
        img.putpixel((x, 22), BRASS + (255,))
        for y in (27, 28, 29, 30, 31):
            img.putpixel((x, y), FUR + (255,))               # feet
    cube(img, 0, 32, 2, 2, 12, FUR, rng, sheen=True)         # tail
    cube(img, 32, 32, 5, 3, 5, STEEL, rng, trim=BRASS)       # pauldrons
    cube(img, 16, 48, 8, 4, 4, CRIMSON, rng, trim=BRASS)     # belt and tasset
    img.save(OUT)
    print("panther captain written")


if __name__ == "__main__":
    main()
