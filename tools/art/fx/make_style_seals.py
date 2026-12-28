#!/usr/bin/env python3
"""Draw the magic circles of the spell styles (original art) and a colourless copy of every school's circle.

textures/fx/seals_plain.png starts with the circles of seals.png in white and grey, in the same places, so the game can
give them any colour; after them come the circles below, three layers each. Order must match SpellStyles.CIRCLES.
Run from the repository root, after make_seals.py:
    python3 tools/art/fx/make_style_seals.py
"""
import math
import random
from PIL import Image, ImageDraw

import make_seals as base
from make_seals import K, P, S, canvas, circle, inked, line

W, G = (255, 255, 255, 255), (206, 206, 214, 255)
OUT = base.OUT.with_name("seals_plain.png")
FIRST, COLUMNS, ROWS = 42, 8, 20
TAU = math.tau

def at(a, r):
    return (math.cos(a) * r, math.sin(a) * r)

def poly(d, pts, col):
    d.polygon([P(*p) for p in pts], fill=col)

def dot(d, x, y, r, col):
    d.ellipse([P(x - r, y - r), P(x + r, y + r)], fill=col)

def star(d, x, y, r, col, n=5, inner=.42):
    poly(d, [(x + math.cos(-math.pi / 2 + i * math.pi / n) * r * (1 if i % 2 == 0 else inner),
              y + math.sin(-math.pi / 2 + i * math.pi / n) * r * (1 if i % 2 == 0 else inner)) for i in range(2 * n)], col)

def moon(d, x, y, r, lit, col, back):
    """A moon that is lit from -1 (just past new) over 0 (full) to 1 (almost new)."""
    dot(d, x, y, r, back)
    pts = []
    for i in range(33):
        a = -math.pi / 2 + i * math.pi / 32
        pts.append((x + math.cos(a) * r * (1 if lit <= 0 else 1 - 2 * lit), y + math.sin(a) * r))
    for i in range(33):
        a = math.pi / 2 - i * math.pi / 32
        pts.append((x - math.cos(a) * r * (1 if lit >= 0 else 1 + 2 * lit), y + math.sin(a) * r))
    poly(d, pts, col)

def gear(d, r, teeth, depth, col, w):
    pts = []
    for i in range(teeth):
        for f, rr in ((0, r), (.22, r + depth), (.5, r + depth), (.72, r)):
            pts.append(at((i + f) * TAU / teeth, rr))
    line(d, pts + pts[:2], col, w)

def petal(a, r0, r1, wide):
    mid = (r0 + r1) / 2
    return [at(a, r0), at(a - wide * .8, mid * .9), at(a - wide, mid * 1.1), at(a, r1), at(a + wide, mid * 1.1), at(a + wide * .8, mid * .9)]

# Each returns outer ring, middle, emblem.
def clockwork(o, m, e):
    gear(o, .84, 24, .1, G, 3); circle(o, .74, W, 2)
    for i in range(12):
        a = i * TAU / 12; line(o, [at(a, .64), at(a, .74)], W, 4 if i % 3 == 0 else 2)
    gear(m, .46, 12, .1, W, 2.6); circle(m, .34, G, 2)
    for i in range(6):
        dot(m, *at(i * TAU / 6, .4), .025, G)
    gear(e, .2, 8, .06, W, 4); dot(e, 0, 0, .05, G)
    line(e, [(0, 0), (0, -.17)], W, 3.6); line(e, [(0, 0), (.12, .07)], W, 3.6)

def moons(o, m, e):
    circle(o, .98, G, 2.4); circle(o, .66, G, 1.6)
    for i in range(8):
        moon(o, *at(i * TAU / 8 - math.pi / 2, .82), .11, 1 - abs(i - 4) / 2 if i < 4 else -(1 - abs(i - 4) / 2) if i > 4 else 0, W, (90, 90, 104, 255))
    for i in range(24):
        if i % 3: dot(o, *at(i * TAU / 24 - math.pi / 2, .82), .014, G)
    for i in range(3):
        a = i * TAU / 3; m.arc([P(-.56, -.56), P(.56, .56)], math.degrees(a), math.degrees(a + 1.5), fill=W, width=int(3 * K))
    circle(m, .42, G, 1.6)
    dot(e, 0, 0, .28, W); dot(e, .11, -.07, .23, (0, 0, 0, 0)); star(e, .13, -.04, .1, W)

def rose_window(o, m, e):
    circle(o, .98, G, 3)
    for i in range(16):
        a = i * TAU / 16
        line(o, petal(a, .66, .94, .15) + [at(a, .66)], W, 2); dot(o, *at(a + TAU / 32, .92), .02, G)
    for i in range(8):
        a = i * TAU / 8
        line(m, petal(a, .26, .62, .3) + [at(a, .26)], W if i % 2 else G, 2.4); dot(m, *at(a, .46), .035, W)
    for i in range(6): poly(e, petal(i * TAU / 6, .05, .3, .42), W if i % 2 else G)
    dot(e, 0, 0, .07, W)

def star_map(o, m, e):
    r = random.Random(7)
    circle(o, .98, G, 1.8); circle(o, .68, G, 1.8)
    for k in range(6):
        pts = [at(k * TAU / 6 + j * .22 + r.uniform(-.05, .05), r.uniform(.74, .92)) for j in range(4)]
        line(o, pts, G, 1.3)
        for j, p in enumerate(pts): star(o, *p, .05 if j % 2 else .032, W, 4, .3)
    for i in range(3):
        a = i * TAU / 6
        m.arc([P(-.6, -.6), P(.6, .6)], math.degrees(a * 2), math.degrees(a * 2 + 1.3), fill=G, width=int(1.8 * K))
    pts = [at(i * 3 * TAU / 7 - math.pi / 2, .56) for i in range(8)]
    line(m, pts, W, 1.6)
    for p in pts[:7]: star(m, *p, .055, W, 4, .3)
    star(e, 0, 0, .32, W, 4, .2); star(e, 0, 0, .16, G, 4, .5)

def dragon_eye(o, m, e):
    for i in range(18):
        a = i * TAU / 18
        poly(o, [at(a - .15, .7), at(a, .98), at(a + .15, .7), at(a, .77)], W if i % 2 else G)
    circle(o, .68, W, 2)
    for i in range(12):
        a = i * TAU / 12
        line(m, [at(a - .2, .42), at(a + .06, .6), at(a + .2, .42)], W if i % 2 else G, 2.2)
    circle(m, .4, W, 1.6)
    top = [(x / 12 * .33, -.21 * math.cos(x / 12 * math.pi / 2)) for x in range(-12, 13)]
    poly(e, top + [(x, -y) for x, y in reversed(top)], G)
    line(e, top, W, 3.4); line(e, [(x, -y) for x, y in top], W, 3.4)
    poly(e, [(0, -.2), (.055, 0), (0, .2), (-.055, 0)], (22, 18, 31, 255))

def crystal(o, m, e):
    circle(o, .7, G, 1.8)
    for i in range(12):
        a = i * TAU / 12; far = .98 if i % 2 == 0 else .88
        line(o, [at(a - .09, .74), at(a - .07, far - .08), at(a, far), at(a + .07, far - .08), at(a + .09, .74), at(a, .7), at(a - .09, .74)], W, 2)
        line(o, [at(a, .72), at(a, far)], G, 1.2)
    for i in range(6):
        a = i * TAU / 6 + TAU / 12
        line(m, [at(a, .6), at(a + TAU / 6, .6), (0, 0), at(a, .6)], W if i % 2 else G, 1.6)
        line(m, [at(a, .42), at(a + TAU / 6, .42)], W, 2.2)
    poly(e, [(0, -.34), (.15, -.1), (.1, .2), (0, .34), (-.1, .2), (-.15, -.1)], W)
    poly(e, [(0, -.34), (.15, -.1), (.1, .2), (0, .34)], G); line(e, [(-.15, -.1), (0, -.02), (.15, -.1)], W, 2); line(e, [(0, -.02), (0, .34)], W, 2)

def score(o, m, e):
    for k in range(5): circle(o, .7 + k * .06, G, 1.3)
    r = random.Random(3)
    for i in range(12):
        a = i * TAU / 12; h = .7 + r.randrange(9) * .03
        x, y = at(a, h); dot(o, x, y, .035, W)
        line(o, [(x, y), at(a + .035, h - .17 if h > .82 else h + .17)], W, 1.8)
    for i in range(48):
        a = i * TAU / 48; h = .5 + .09 * math.sin(i * TAU / 8) * math.cos(i * TAU / 24)
        line(m, [at(a, h - .03), at(a, h + .03)], W if i % 2 else G, 2)
    circle(m, .38, W, 1.6)
    dot(e, -.13, .2, .09, W); dot(e, .15, .14, .09, W)
    line(e, [(-.055, .2), (-.055, -.22)], W, 3.6); line(e, [(.225, .14), (.225, -.28)], W, 3.6)
    poly(e, [(-.075, -.24), (.245, -.31), (.245, -.2), (-.075, -.13)], W)

def castle(o, m, e):
    circle(o, .98, G, 2); circle(o, .72, W, 2)
    for i in range(20):
        a = i * TAU / 20; line(o, [at(a - .07, .74), at(a - .07, .9), at(a + .07, .9), at(a + .07, .74)], W if i % 2 else G, 2.2)
    for i in range(5):
        a = i * TAU / 5 - math.pi / 2
        poly(m, [at(a - .22, .4), at(a - .2, .56), at(a, .68), at(a + .2, .56), at(a + .22, .4)], W if i % 2 else G); dot(m, *at(a, .52), .035, (22, 18, 31, 255))
    circle(m, .38, W, 1.8)
    for x, h in ((-.2, .02), (0, -.2), (.2, .02)):
        poly(e, [(x - .075, .24), (x - .075, h), (x + .075, h), (x + .075, .24)], W); poly(e, [(x - .11, h), (x, h - .15), (x + .11, h)], G)
    poly(e, [(-.27, .24), (-.27, .13), (.27, .13), (.27, .24)], W); poly(e, [(-.05, .24), (-.05, .14), (0, .08), (.05, .14), (.05, .24)], (22, 18, 31, 255))

def maze(o, m, e):
    r = random.Random(12)
    def rings(d, radii, col, w, n):
        for k, rad in enumerate(radii):
            gap = r.uniform(0, 360)
            d.arc([P(-rad, -rad), P(rad, rad)], gap + 24, gap + 336, fill=W if k % 2 else col, width=int(w * K))
            for _ in range(n):
                a = math.radians(gap + r.uniform(40, 320))
                if k + 1 < len(radii): line(d, [at(a, rad), at(a, radii[k + 1])], col, w)
    rings(o, (.96, .87, .78, .69), G, 2.2, 5)
    rings(m, (.6, .51, .42), G, 2.4, 3)
    circle(e, .3, W, 2)
    for i, (x, y) in enumerate(((-.17, .13), (-.06, .04), (.05, -.05), (.16, -.14))): poly(e, [(x - .055, .2), (x - .055, y), (x + .055, y), (x + .055, .2)], W if i % 2 else G)
    star(e, .16, -.21, .07, W, 4, .35)

STYLES = [clockwork, moons, rose_window, star_map, dragon_eye, crystal, score, castle, maze]

def plain(img):
    """The brightest channel as grey, so ink stays dark and pale lines stay the lightest."""
    px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = px[x, y]
            if a:
                top, low = max(r, g, b), min(r, g, b)
                v = top if top < 70 else min(255, int(170 + 85 * low / max(1, top)) * max(top, 180) // 255 + 20)
                px[x, y] = (v, v, v, a)
    return img

def main():
    sheet = Image.new("RGBA", (S * COLUMNS, S * ROWS), (0, 0, 0, 0))
    with Image.open(base.OUT) as schools: sheet.paste(plain(schools.convert("RGBA")), (0, 0))
    for i, style in enumerate(STYLES):
        layers = [canvas() for _ in range(3)]
        base.SCALE = 1.0
        o, m, e = (ImageDraw.Draw(img) for img in layers)
        style(o, m, _Scaled(e))
        for j, layer in enumerate(layers):
            k = (FIRST + i) * 3 + j
            sheet.paste(inked(layer), ((k % COLUMNS) * S, (k // COLUMNS) * S))
    sheet.save(OUT)
    # pictures for the My Look page
    for i, style in enumerate(STYLES):
        tile = Image.new("RGBA", (S, S))
        for j in range(3):
            k = (FIRST + i) * 3 + j
            tile.alpha_composite(sheet.crop(((k % COLUMNS) * S, (k // COLUMNS) * S, (k % COLUMNS + 1) * S, (k // COLUMNS + 1) * S)))
        icon = Image.new("RGBA", (48, 48)); d = ImageDraw.Draw(icon)
        d.rounded_rectangle([0, 0, 47, 47], radius=6, fill=(46, 40, 66, 255)); icon.alpha_composite(tile.resize((44, 44), Image.LANCZOS), (2, 2))
        icon.save(base.OUT.parents[1] / f"gui/wardrobe/style_circle_{style.__name__}.png")
    print(f"wrote {OUT}: {len(STYLES)} styles")

class _Scaled:
    """Draws emblems 1.4 times larger, like the schools' own."""
    def __init__(self, d): self.d = d
    def __getattr__(self, name):
        fn = getattr(self.d, name)
        def scaled(xy, *a, **kw):
            c = base.C
            return fn([(c + (x - c) * 1.4, c + (y - c) * 1.4) for x, y in xy], *a, **kw)
        return scaled

if __name__ == "__main__":
    main()
