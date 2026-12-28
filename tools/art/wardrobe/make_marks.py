#!/usr/bin/env python3
"""The emblems a guild mark can show, and that a guild's leader can start a drawing from: textures/cosmetic/crest_*.png.

Each is one flat shape, white on clear, so the wearer's ink can colour it. They are drawn like tattoos, out of curved blades
that swell and end in a point, at eight times their size and then scaled down, so the edges are smooth. All are original.
Run from the repository root:

    python3 tools/art/wardrobe/make_marks.py [sheet.png]        a file name also draws all of them on one sheet
"""
import math
import sys
from pathlib import Path

from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parents[3] / "common/src/main/resources/assets/arcaneguilds/textures/cosmetic"
SIZE, OVER = 128, 8
N = SIZE * OVER


class Mark:
    """Draws from -1 to 1, y down. ink=False cuts away again."""

    def __init__(self):
        self.im = Image.new("L", (N, N), 0)
        self.d = ImageDraw.Draw(self.im)

    def at(self, p):
        return N / 2 + p[0] * N * .47, N / 2 + p[1] * N * .47

    def poly(self, pts, ink=True, both=False):
        self.d.polygon([self.at(p) for p in pts], fill=255 if ink else 0)
        if both: self.d.polygon([self.at((-x, y)) for x, y in pts], fill=255 if ink else 0)

    def disc(self, x, y, r, ink=True, both=False):
        for q in (1, -1) if both else (1,):
            (a, b), (c, d) = self.at((x * q - r, y - r)), self.at((x * q + r, y + r))
            self.d.ellipse((a, b, c, d), fill=255 if ink else 0)

    def blade(self, pts, w, ink=True, both=False, peak=.4, blunt=0.0):
        """A stroke along a curve through control points: pointed at the end, and at the start unless blunt."""
        n = 60
        line = [bezier(pts, i / n) for i in range(n + 1)]
        left, right = [], []
        for i, (x, y) in enumerate(line):
            t = i / n
            (x0, y0), (x1, y1) = line[max(0, i - 1)], line[min(n, i + 1)]
            q = math.hypot(x1 - x0, y1 - y0) or 1
            grow = t / peak if t < peak else (1 - t) / (1 - peak)
            half = w / 2 * max(math.sin(min(1, grow) * math.pi / 2) ** .8, blunt * (1 - t))
            nx, ny = -(y1 - y0) / q * half, (x1 - x0) / q * half
            left.append((x + nx, y + ny)), right.append((x - nx, y - ny))
        self.poly(left + right[::-1], ink, both)

    def star(self, x, y, r, points=4, notch=.32, turn=0.0, ink=True, both=False):
        pts = []
        for i in range(points * 2):
            a, q = turn + math.pi * i / points, r if i % 2 == 0 else r * notch
            pts.append((x + q * math.sin(a), y - q * math.cos(a)))
        self.poly(pts, ink, both)

    def done(self):
        return self.im.resize((SIZE, SIZE), Image.LANCZOS)


def bezier(pts, t):
    pts = list(pts)
    while len(pts) > 1:
        pts = [((1 - t) * a + t * c, (1 - t) * b + t * d) for (a, b), (c, d) in zip(pts, pts[1:])]
    return pts[0]


def guild(m):
    """A shield with a star: what a guild wears until its leader has drawn something."""
    m.poly([bezier([(0, -.95), (.4, -.72), (.8, -.8)], t / 20) for t in range(21)] + [bezier([(.8, -.8), (.98, .45), (0, 1)], t / 30) for t in range(31)], both=True)
    m.poly([bezier([(0, -.76), (.34, -.58), (.64, -.63)], t / 20) for t in range(21)] + [bezier([(.64, -.63), (.76, .36), (0, .8)], t / 30) for t in range(31)], False, True)
    m.star(0, -.04, .56, 4, .3), m.star(0, -.04, .3, 4, .34, math.pi / 4)


def winged(m):
    m.star(0, -.1, .8, 4, .26), m.star(0, -.1, .36, 4, .4, math.pi / 4)
    for i, (x, y) in enumerate(((1.0, -.62), (.98, -.2), (.86, .16), (.66, .46), (.4, .72))):
        m.blade([(.1, .3 + i * .05), (.46 - i * .03, .36 + i * .08), (.72 - i * .06, .02 + i * .13), (x, y)], .2 - i * .012, both=True, peak=.5)


def scales(m):
    m.blade([(0, .98), (0, 0), (0, -.98)], .2, peak=.62, blunt=.4)
    m.blade([(0, -.52), (.42, -.8), (.94, -.44)], .17, both=True, peak=.35, blunt=.9)
    for s in (1, -1):
        m.poly([(s * .72 - .025, -.52), (s * .72 + .025, -.52), (s * .42 + .025, .12), (s * .42 - .025, .12)])
        m.poly([(s * .72 - .025, -.52), (s * .72 + .025, -.52), (s * 1.0 + .0, .12), (s * 1.0 - .05, .12)])
        m.poly([(s * .72 + .33 * math.cos(a / 20 * math.pi), .1 + .28 * math.sin(a / 20 * math.pi)) for a in range(21)])
    m.blade([(0, .72), (.3, .72), (.48, .95)], .17, both=True, blunt=1)


def spark(m):
    for q in (1, -1):
        m.blade([(q * .3, -q * .92), (q * 1.3, -q * .62), (q * 1.12, q * .5), (q * .42, q * .84)], .2)
    m.poly([(.3, -1), (-.5, .12), (-.08, .12), (-.3, 1), (.52, -.2), (.1, -.2)])


def phoenix(m):
    m.blade([(-.02, -.62), (.2, -.2), (-.16, .2), (.02, .98)], .34, peak=.35)
    m.disc(-.02, -.66, .13), m.blade([(-.1, -.72), (-.3, -.72), (-.36, -.52)], .13, blunt=1, peak=.1)
    m.blade([(.04, -.72), (.12, -.98), (.32, -.98)], .1), m.blade([(.05, -.68), (.24, -.8), (.36, -.72)], .09)
    m.disc(-.05, -.68, .035, False)
    for i, (x, y) in enumerate(((.86, -.86), (.98, -.44), (.9, -.06), (.68, .22))):
        m.blade([(.04, -.18 + i * .07), (.36, .1 + i * .04), (.62 - i * .04, -.2 + i * .1), (x, y)], .25 - i * .02, both=True, peak=.42)
    m.blade([(.02, .3), (.1, .8), (.62, .98), (.56, .56)], .15, both=True, peak=.35)


def dragon(m):
    """A winged serpent coiled into an S."""
    m.blade([(.3, -.66), (-.75, -.98), (-.6, .02), (.12, .06), (.92, .16), (.6, .98), (-.72, .92)], .34, peak=.42, blunt=.62)
    m.poly([(.16, -.84), (.42, -.86), (.86, -.6), (.8, -.5), (.52, -.55), (.76, -.38), (.68, -.32), (.3, -.48), (.12, -.56)])
    m.blade([(.32, -.8), (.14, -.98), (-.2, -1)], .12, blunt=.8, peak=.1), m.blade([(.22, -.78), (-.04, -.86), (-.3, -.82)], .1, blunt=.8, peak=.1)
    m.poly([(.4, -.72), (.53, -.68), (.42, -.65)], False)
    for i, (x, y) in enumerate(((.98, -.3), (.92, .0), (.7, .16))):
        m.blade([(-.12, .02), (.1, -.44 + i * .12), (.52, -.4 + i * .12), (x, y)], .15, peak=.35)
    m.blade([(-.5, .84), (-.86, .98), (-.98, .62)], .14), m.blade([(-.5, .86), (-.8, .8), (-.8, .5)], .12)
    for x, y, a in ((-.42, -.6, 3.7), (-.5, -.34, 3.2), (-.36, -.08, 2.5), (.5, .3, -.5), (.52, .56, .1), (.34, .8, .8)):
        m.poly([(x + .2 * math.cos(a), y + .2 * math.sin(a)), (x + .1 * math.cos(a + 1.9), y + .1 * math.sin(a + 1.9)), (x + .1 * math.cos(a - 1.9), y + .1 * math.sin(a - 1.9))])


def wolf(m):
    m.poly([(0, -.42), (.2, -.52), (.62, -1), (.7, -.4), (.96, .06), (.7, .1), (.78, .36), (.5, .38), (.46, .62), (.24, .66), (.14, .96), (0, 1)], both=True)
    m.poly([(.34, -.5), (.56, -.76), (.58, -.38)], False, True)
    m.poly([(.16, .02), (.5, -.16), (.44, .06), (.26, .12)], False, True)
    m.blade([(.06, -.3), (.1, .1), (.2, .54)], .07, False, True), m.blade([(.52, .2), (.42, .3), (.26, .32)], .07, False, True)
    m.poly([(0, .62), (.1, .66), (0, .78)], False, True)


def rose(m):
    m.disc(0, -.3, .62)
    for a0, turn, r0, r1, w in ((.3, 4.2, .1, .22, .07), (2.2, 2.7, .3, .38, .075), (4.6, 2.5, .3, .4, .075), (.4, 1.9, .47, .5, .07), (2.55, 1.9, .47, .5, .07), (4.7, 1.8, .47, .5, .07)):
        pts = [(((r0 + (r1 - r0) * i / 40) * math.cos(a0 + turn * i / 40)), -.3 + (r0 + (r1 - r0) * i / 40) * math.sin(a0 + turn * i / 40)) for i in range(41)]
        for i, (x, y) in enumerate(pts): m.disc(x, y, w / 2 * math.sin(math.pi * (i + 1) / 42) ** .6, False)
    m.blade([(0, .26), (.08, .6), (-.06, 1)], .13, blunt=1)
    m.blade([(.02, .74), (.3, .34), (.62, .4), (.92, .3)], .34, peak=.5), m.blade([(0, .88), (-.3, .52), (-.62, .58), (-.88, .5)], .3, peak=.5)
    m.blade([(.14, .62), (.45, .48), (.78, .36)], .04, False), m.blade([(-.12, .76), (-.42, .64), (-.74, .54)], .04, False)


def moon(m):
    m.disc(-.05, 0, .93), m.disc(.25, -.14, .76, False)
    m.star(.36, -.16, .5, 4, .26), m.star(.36, -.16, .22, 4, .4, math.pi / 4)
    m.star(.72, .5, .2, 4, .3), m.star(.66, -.74, .15, 4, .3)


def swords(m):
    for s in (1, -1):
        def p(u, v): return s * (u * .7071 - v * .7071), -(u * .7071 + v * .7071)
        m.poly([p(-.42, -.085), p(1.0, -.085), p(1.3, 0), p(1.0, .085), p(-.42, .085)]), m.poly([p(-.38, -.016), p(1.06, -.016), p(1.06, .016), p(-.38, .016)], False)
        m.poly([p(-.42, -.32), p(-.34, -.3), p(-.36, 0), p(-.34, .3), p(-.42, .32), p(-.54, 0)]), m.poly([p(-.96, -.05), p(-.46, -.05), p(-.46, .05), p(-.96, .05)])
        x, y = p(-1.02, 0)
        m.disc(x, y, .1)
    m.star(0, -.72, .24, 4, .32), m.star(0, .78, .2, 4, .32)


def crown(m):
    m.poly([(0, .34), (0, -.72), (.24, -.06), (.52, -.5), (.56, .02), (.96, -.3), (.74, .4)], both=True)
    m.disc(0, -.8, .11), m.disc(.54, -.58, .09, both=True), m.disc(.94, -.38, .085, both=True)
    m.poly([(0, .34), (.74, .4), (.74, .47), (0, .41)], False, True)
    m.poly([(0, .46), (.73, .52), (.68, .78), (0, .72)], both=True), m.star(0, .59, .1, 4, .5, ink=False), m.disc(.34, .62, .045, False, True)
    m.blade([(0, .92), (.3, .84), (.62, .98)], .1, both=True, peak=.3, blunt=1)


def flame(m):
    m.blade([(-.1, .98), (-1.15, .55), (-.5, -.1), (-.46, -.62)], .5, peak=.42)
    m.blade([(.1, .98), (1.15, .6), (.62, .1), (.72, -.4)], .46, peak=.42)
    m.blade([(0, .9), (-.62, .3), (.44, -.3), (.02, -1)], .62, peak=.42)
    m.disc(0, .62, .38), m.blade([(.02, .92), (-.36, .52), (.2, .3), (.04, -.12)], .3, False, peak=.38)


def fox(m):
    """The Ember Fox: a broad face with tall ears, pale cheeks and a small dark nose."""
    m.poly([(0, -.3), (.26, -.4), (.8, -1), (.92, -.3), (.98, .12), (.62, .42), (.2, .9), (0, 1)], both=True)
    m.poly([(.44, -.4), (.74, -.74), (.79, -.26)], False, True)
    m.poly([(.3, .06), (.66, -.12), (.56, .1), (.4, .14)], False, True)
    m.poly([(.86, .16), (.56, .36), (.2, .76), (.13, .62), (.4, .3)], False, True)
    m.blade([(0, -.24), (.02, -.02), (0, .2)], .13, False, peak=.35)
    m.poly([(0, .74), (.11, .74), (0, .88)], False, True)


MARKS = {f.__name__: f for f in (guild, winged, scales, spark, phoenix, dragon, wolf, rose, moon, swords, crown, flame, fox)}


def main():
    drawn = {}
    for name, f in MARKS.items():
        m = Mark()
        f(m)
        drawn[name] = m.done()
        im = Image.new("RGBA", (SIZE, SIZE), (255, 255, 255, 0))
        im.putalpha(drawn[name])
        im.save(OUT / f"crest_{name}.png")
    if len(sys.argv) > 1:
        sheet = Image.new("RGB", (6 * 180, 3 * 180), "#caa07a")
        for i, (name, a) in enumerate(drawn.items()): sheet.paste(Image.new("RGB", (SIZE, SIZE), "#7a1f2b"), (i % 6 * 180 + 26, i // 6 * 180 + 26), a)
        sheet.save(sys.argv[1])


if __name__ == "__main__":
    main()
