#!/usr/bin/env python3
"""Draw the twelve signs for the Spirit World's sky: a round seal for each, and the star and line they are traced with.

  assets/arcaneguilds/textures/environment/spirit_signs.png   1024 x 1024, 4 x 4 cells: twelve seals in the order of
                                                              SkyChart.SIGNS, then the star, then the line (across v)

Original art, made by code: the glyphs are our own strokes after the old astrological symbols, as on the Zodiac Isles.
White on nothing, tinted in the game (SpiritSigns.java). Where the light is faint, both colour and alpha are low: the
game's text shader drops anything under a tenth, and this way nobody sees the edge.

Run from the repository root:
    python3 tools/art/spirit/make_sky_signs.py
"""
import math
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

OUT = Path("common/src/main/resources/assets/arcaneguilds/textures/environment/spirit_signs.png")
CELL, UP = 256, 4


def arc(cx, cy, r, a0, a1, ry=None, n=40):
    """Points of an arc, degrees, counter-clockwise from the right; y is up."""
    return [(cx + r * math.cos(math.radians(a0 + (a1 - a0) * i / n)), cy + (ry or r) * math.sin(math.radians(a0 + (a1 - a0) * i / n))) for i in range(n + 1)]


ARROW = [(-.2, .8), (.8, .8), (.8, -.2)]
GLYPHS = [                                                                        # in a box from -1 to 1
    [arc(-.42, .38, .42, 200, 0) + [(0, -.9)], arc(.42, .38, .42, -20, 180) + [(0, -.9)]],                       # the Ram's horns
    [arc(0, -.32, .56, 0, 360), arc(0, .8, .72, 180, 360, .56)],                                                 # the Bull's head
    [arc(0, 1.9, 1.3, 232, 308), arc(0, -1.9, 1.3, 52, 128), [(-.38, .66), (-.38, -.66)], [(.38, .66), (.38, -.66)]],  # the Twins' pillars
    [arc(-.5, .22, .26, 0, 360), arc(-.02, .1, .78, 165, 30, .62), arc(.5, -.22, .26, 0, 360), arc(.02, -.1, .78, -15, -150, .62)],  # the Crab's claws
    [arc(-.5, -.18, .28, 0, 360), arc(.02, .42, .46, 215, -20, .46) + [(.34, -.3)] + arc(.58, -.56, .24, 180, 330)],  # the Lion's mane and tail
    [[(-.9, .7), (-.72, .5), (-.72, -.6)], arc(-.5, .46, .22, 180, 0) + [(-.28, -.6)], arc(-.06, .46, .22, 180, 0) + [(.16, -.5)] + arc(.42, -.5, .26, 180, 300),
     [(.16, .1)] + arc(.44, .1, .28, 120, -60) + [(.05, -.85)]],                                                 # the Maiden
    [[(-.85, -.62), (.85, -.62)], [(-.85, -.2), (-.3, -.2)] + arc(0, .2, .48, 235, -55) + [(.3, -.2), (.85, -.2)]],  # the Scales
    [[(-.9, .7), (-.72, .5), (-.72, -.6)], arc(-.5, .46, .22, 180, 0) + [(-.28, -.6)], arc(-.06, .46, .22, 180, 0) + [(.16, -.5)] + arc(.4, -.5, .24, 180, 300) + [(.86, -.3)],
     [(.6, -.28), (.88, -.28), (.84, -.56)]],                                                                    # the Scorpion's sting
    [[(-.8, -.8), (.8, .8)], ARROW, [(-.62, -.08), (.08, -.78)]],                                                # the Archer's arrow
    [[(-.85, .7), (-.6, .45), (-.6, -.35)], arc(-.3, .36, .3, 180, 0) + [(0, -.3)] + arc(-.28, -.42, .28, 0, -100), arc(.34, -.22, .3, 200, 540)],  # the Sea-Goat
    [[(-.9, .14), (-.5, .5), (-.24, .14), (.16, .5), (.42, .14), (.82, .5)], [(-.9, -.5), (-.5, -.14), (-.24, -.5), (.16, -.14), (.42, -.5), (.82, -.14)]],  # the Water-Bearer
    [arc(-1.12, 0, .78, -62, 62, .95), arc(1.12, 0, .78, 118, 242, .95), [(-.62, 0), (.62, 0)]],                 # the Fishes
]


def glow(light):
    """Light 0..1 as white with alpha, so that colour x alpha is the light and neither is ever cut off hard."""
    a = np.sqrt(np.clip(light, 0, 1))
    c = np.clip(np.where(a > 0, light / np.maximum(a, 1e-6), 0), 0, 1)
    return np.dstack([c * 255, c * 255, c * 255, a * 255]).round().astype(np.uint8)


def seal(strokes, k):
    n = CELL * UP
    img = Image.new("L", (n, n), 0)
    d = ImageDraw.Draw(img)
    mid, R = n / 2, n * .40

    def ring(r, w, v):
        d.ellipse([mid - r, mid - r, mid + r, mid + r], outline=v, width=round(w))
    ring(R, 9, 235), ring(R * .90, 4, 150)
    for i in range(36):                                                           # the degrees of its month; the sign's own twelfth is longer
        a = math.radians(i * 10)
        r0 = R * (.90 if i % 3 else .83)
        d.line([mid + r0 * math.cos(a), mid + r0 * math.sin(a), mid + R * math.cos(a), mid + R * math.sin(a)], fill=190, width=5)
    for i in range(12):
        a = math.radians(i * 30 - 90)
        r, x, y = (13 if i == k else 6), mid + R * 1.09 * math.cos(a), mid + R * 1.09 * math.sin(a)
        d.ellipse([x - r, y - r, x + r, y + r], fill=255 if i == k else 170)
    w, s = 30, R * .60
    for st in strokes:
        pts = [(mid + x * s, mid - y * s) for x, y in st]
        d.line(pts, fill=255, width=w, joint="curve")
        for x, y in pts:
            d.ellipse([x - w / 2, y - w / 2, x + w / 2, y + w / 2], fill=255)
    small = np.asarray(img.resize((CELL, CELL), Image.LANCZOS)).astype(float) / 255
    soft = np.asarray(img.resize((CELL, CELL), Image.LANCZOS).filter(ImageFilter.GaussianBlur(5))).astype(float) / 255
    return glow(np.clip(small * .9 + soft * .55, 0, 1))


def star():
    y, x = np.mgrid[0:CELL, 0:CELL]
    x, y = (x + .5) / CELL * 2 - 1, (y + .5) / CELL * 2 - 1
    r = np.hypot(x, y)
    fade = np.clip(1 - r, 0, 1) ** 2
    rays = np.exp(-np.abs(x) * 60) + np.exp(-np.abs(y) * 60) + .35 * (np.exp(-np.abs(x - y) * 45) + np.exp(-np.abs(x + y) * 45)) * (r < .5)
    return glow(np.clip(np.exp(-(r / .11) ** 2) + .55 * np.exp(-(r / .3) ** 2) + .8 * rays * fade, 0, 1) * np.clip((1 - r) * 6, 0, 1))


def line():
    v = np.abs((np.arange(CELL) + .5) / CELL * 2 - 1)
    row = np.exp(-(v / .16) ** 2) + .32 * np.exp(-(v / .45) ** 2)
    return glow(np.repeat((row * np.clip((1 - v) * 5, 0, 1))[:, None], CELL, 1))


def main():
    sheet = np.zeros((CELL * 4, CELL * 4, 4), np.uint8)
    for k, cell in enumerate([seal(g, k) for k, g in enumerate(GLYPHS)] + [star(), line()]):
        sheet[k // 4 * CELL:(k // 4 + 1) * CELL, k % 4 * CELL:(k % 4 + 1) * CELL] = cell
    Image.fromarray(sheet).save(OUT, optimize=True)
    print("wrote", OUT, OUT.stat().st_size // 1024, "KB")


if __name__ == "__main__":
    main()
