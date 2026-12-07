#!/usr/bin/env python3
"""Draw the FairyCraft ground-mark decals (original 32x32 pixel art, generated).

Decals are grey-scale with alpha; the game tints them per school (a dark tint for scorch,
pale blue for frost) and fades them over 10 s. Tiles sit 4 per row on textures/fx/decals.png.
Run from the repo root:
    python3 tools/art/fx/make_decals.py
Order must match Decals.Mark: scorch, crack, frost, splash, star, slash, rune, claw.
"""
import math
import random
from pathlib import Path
from PIL import Image

T = 32
OUT = Path("common/src/main/resources/assets/arcaneguilds/textures/fx/decals.png")


def tile():
    return [[(0, 0)] * T for _ in range(T)]  # (value 0..255, alpha 0..255)


def put(g, x, y, v, a):
    if 0 <= x < T and 0 <= y < T:
        ov, oa = g[y][x]
        if a >= oa: g[y][x] = (v, a)


def seg(g, x0, y0, x1, y1, v, a, w=1):
    n = int(max(abs(x1 - x0), abs(y1 - y0)) * 2) + 1
    for i in range(n + 1):
        t = i / n
        x, y = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
        for dx in range(w):
            for dy in range(w):
                put(g, int(x) + dx, int(y) + dy, v, a)


def blotch(g, rnd, r, v_in, v_out, a_in, a_out, ragged=.25):
    c = T / 2
    bumps = [rnd.uniform(1 - ragged, 1 + ragged) for _ in range(12)]
    for y in range(T):
        for x in range(T):
            dx, dy = x + .5 - c, y + .5 - c
            d = math.hypot(dx, dy)
            ang = (math.atan2(dy, dx) / (2 * math.pi) * 12) % 12
            i, f = int(ang), ang - int(ang)
            edge = r * (bumps[i] * (1 - f) + bumps[(i + 1) % 12] * f)
            if d <= edge and rnd.random() > (d / edge) ** 6 * .5:
                k = d / edge
                put(g, x, y, int(v_in + (v_out - v_in) * k), int(a_in + (a_out - a_in) * k))


def scorch(g, rnd):
    blotch(g, rnd, 13, 40, 120, 235, 120, .3)
    for _ in range(6):
        a = rnd.uniform(0, 2 * math.pi)
        seg(g, 16 + math.cos(a) * 9, 16 + math.sin(a) * 9, 16 + math.cos(a) * 15, 16 + math.sin(a) * 15, 70, 150)


def crack(g, rnd):
    for k in range(7):
        a = k * 2 * math.pi / 7 + rnd.uniform(-.3, .3)
        x, y = 16.0, 16.0
        for step in range(5):
            a += rnd.uniform(-.5, .5)
            nx, ny = x + math.cos(a) * 3, y + math.sin(a) * 3
            seg(g, x, y, nx, ny, 25, 240, 2 if step < 2 else 1)
            x, y = nx, ny
    blotch(g, rnd, 5, 30, 60, 230, 160, .2)


def frost(g, rnd):
    blotch(g, rnd, 14, 255, 220, 110, 40, .35)
    for k in range(6):
        a = k * math.pi / 3
        seg(g, 16, 16, 16 + math.cos(a) * 13, 16 + math.sin(a) * 13, 255, 230)
        for j in (5, 9):
            bx, by = 16 + math.cos(a) * j, 16 + math.sin(a) * j
            for s in (-1, 1):
                seg(g, bx, by, bx + math.cos(a + s * .9) * 3, by + math.sin(a + s * .9) * 3, 245, 220)
    for _ in range(30):
        put(g, rnd.randrange(T), rnd.randrange(T), 255, 200)


def splash(g, rnd):
    blotch(g, rnd, 11, 150, 200, 170, 90, .35)
    for _ in range(9):
        a, d = rnd.uniform(0, 2 * math.pi), rnd.uniform(12, 15)
        x, y = 16 + math.cos(a) * d, 16 + math.sin(a) * d
        for dx in range(2):
            for dy in range(2): put(g, int(x) + dx, int(y) + dy, 190, 160)


def star(g, rnd):
    blotch(g, rnd, 12, 70, 120, 140, 60, .2)
    pts = []
    for k in range(16):
        r = 15 if k % 2 == 0 else 5
        a = k * math.pi / 8
        pts.append((16 + math.cos(a) * r, 16 + math.sin(a) * r))
    for y in range(T):
        for x in range(T):
            px, py, inside = x + .5, y + .5, False
            for i in range(len(pts)):
                (x1, y1), (x2, y2) = pts[i], pts[i - 1]
                if (y1 > py) != (y2 > py) and px < (x2 - x1) * (py - y1) / (y2 - y1) + x1: inside = not inside
            if inside: put(g, x, y, 235 if math.hypot(px - 16, py - 16) < 4 else 40, 245)


def slash(g, rnd):
    for off, (x0, y0, x1, y1) in enumerate([(3, 6, 28, 25), (5, 25, 27, 8)]):
        seg(g, x0, y0, x1, y1, 30, 245, 2)
        seg(g, x0 + 1, y0 + 2, x1 + 1, y1 + 2, 120, 140)


def rune(g, rnd):
    for k in range(64):
        a = k * 2 * math.pi / 64
        for r in (13, 14):
            put(g, int(16 + math.cos(a) * r), int(16 + math.sin(a) * r), 50, 230)
        put(g, int(16 + math.cos(a) * 8), int(16 + math.sin(a) * 8), 60, 210)
    for k in range(8):
        a = k * math.pi / 4
        seg(g, 16 + math.cos(a) * 9, 16 + math.sin(a) * 9, 16 + math.cos(a) * 12, 16 + math.sin(a) * 12, 40, 230)
    blotch(g, rnd, 6, 90, 120, 120, 50, .2)


def claw(g, rnd):
    for k in range(3):
        x = 9 + k * 7
        seg(g, x - 3, 4, x + 3, 28, 25, 245, 2)
        seg(g, x - 1, 6, x + 4, 26, 110, 130)
    blotch(g, rnd, 6, 80, 120, 90, 30, .3)


DRAW = [scorch, crack, frost, splash, star, slash, rune, claw]


def main():
    sheet = Image.new("RGBA", (T * 4, T * 2), (0, 0, 0, 0))
    for i, fn in enumerate(DRAW):
        g = tile()
        fn(g, random.Random(1000 + i))
        for y in range(T):
            for x in range(T):
                v, a = g[y][x]
                if a: sheet.putpixel(((i % 4) * T + x, (i // 4) * T + y), (v, v, v, a))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(OUT)
    print("wrote", OUT, sheet.size)


if __name__ == "__main__":
    main()
