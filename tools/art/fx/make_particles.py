#!/usr/bin/env python3
"""Draw the FairyCraft magic particle sprites (original 16x16 pixel art, generated).

Sprites are white and light grey with the dark ink outline (#16121F); the game tints
them to the school's palette at spawn time, so the ink stays dark. Frames of one kind
sit next to each other on textures/fx/particles.png (16 per row). Run from the repo root:
    python3 tools/art/fx/make_particles.py
Order and frame counts must match FxParticles.Sprite.
"""
import math
from pathlib import Path
from PIL import Image

T = 16
INK = (22, 18, 31, 255)
OUT = Path("common/src/main/resources/assets/arcaneguilds/textures/fx/particles.png")

def blank():
    return [[0] * T for _ in range(T)]   # 0 clear, 1 white, 2 light grey

def put(g, x, y, v=1):
    if 0 <= x < T and 0 <= y < T: g[y][x] = v

def disc(g, cx, cy, r, v=1):
    for y in range(T):
        for x in range(T):
            if (x + .5 - cx) ** 2 + (y + .5 - cy) ** 2 <= r * r: put(g, x, y, v)

def poly(g, pts, v=1):
    for y in range(T):
        for x in range(T):
            px, py, inside = x + .5, y + .5, False
            for i in range(len(pts)):
                (x1, y1), (x2, y2) = pts[i], pts[i - 1]
                if (y1 > py) != (y2 > py) and px < (x2 - x1) * (py - y1) / (y2 - y1) + x1: inside = not inside
            if inside: put(g, x, y, v)

def seg(g, x0, y0, x1, y1, v=1):
    n = int(max(abs(x1 - x0), abs(y1 - y0)) * 2) + 1
    for i in range(n + 1):
        t = i / n; put(g, round(x0 + (x1 - x0) * t), round(y0 + (y1 - y0) * t), v)

def glint(f):
    g = blank(); L = 6 if f == 0 else 4
    for d in range(-L, L + 1): put(g, 8, 8 + d); put(g, 8 + d, 8)
    disc(g, 8.5, 8.5, 1.6); return g
def flake(f):
    g = blank()
    for a in range(6):
        ang = a * math.pi / 3; seg(g, 8, 8, 8 + math.cos(ang) * 5.5, 8 + math.sin(ang) * 5.5)
    put(g, 8, 8, 2); return g
def shard(f):
    g = blank(); poly(g, [(8, 1.5), (11, 7), (8.5, 14.5), (5.5, 8)]); poly(g, [(8, 3), (9.5, 7), (8, 11)], 2); return g
def flame(f):
    g = blank(); sway = [0, 1, 0, -1][f]; h = [0, -1, 1, 0][f]
    poly(g, [(8 + sway, 1.5 + h), (11.5, 8), (12, 11.5), (8, 14.5), (4, 11.5), (4.5, 8)])
    poly(g, [(8 + sway * .5, 6 + h), (10, 10.5), (8, 13), (6, 10.5)], 2); return g
def ember(f):
    g = blank(); disc(g, 8, 8, 3.2 if f == 0 else 2.4); put(g, 8, 8, 2); return g
def rune(f):
    g = blank(); seg(g, 8, 2, 8, 13); seg(g, 8, 5, 12, 2) if f == 0 else seg(g, 8, 5, 4, 2); seg(g, 8, 9, 4, 7) if f == 0 else seg(g, 8, 9, 12, 7); return g
def chip(f):
    g = blank(); poly(g, [(4, 6), (9, 3.5), (13, 7), (11, 12.5), (5, 12)]); poly(g, [(9, 3.5), (13, 7), (9.5, 8)], 2); return g
def puff(f):
    g = blank(); r = [3, 4, 5, 5.5][f]
    disc(g, 8, 8.5, r); disc(g, 6, 7, r * .6, 2) if f < 3 else None
    if f == 3:
        for (x, y) in ((5, 5), (11, 6), (9, 12)): put(g, x, y, 0)
    return g
def spark(f):
    g = blank()
    if f == 0: seg(g, 3, 13, 13, 3); seg(g, 3, 3, 13, 13)
    else: seg(g, 8, 2, 8, 14); seg(g, 2, 8, 14, 8)
    disc(g, 8.5, 8.5, 1.5); return g
def wisp(f):
    g = blank(); off = [0, 1, 2, 1][f]
    poly(g, [(8, 2 + off), (12, 8), (11, 13), (8, 14.5), (5, 13), (4, 8)])
    for (x, y) in ((6, 9), (10, 9)): put(g, x, y, 0)
    return g
def star(f):
    g = blank(); r1, r2 = (6.5, 2.6) if f == 0 else (5.5, 2.2)
    poly(g, [(8 + math.cos(-math.pi / 2 + i * math.pi / 5) * (r1 if i % 2 == 0 else r2),
              8 + math.sin(-math.pi / 2 + i * math.pi / 5) * (r1 if i % 2 == 0 else r2)) for i in range(10)]); return g
def card(f):
    g = blank(); w = 4 if f == 0 else 2
    poly(g, [(8 - w, 2.5), (8 + w, 2.5), (8 + w, 13.5), (8 - w, 13.5)])
    if f == 0: poly(g, [(8, 5), (10, 8), (8, 11), (6, 8)], 2)
    return g
def ring(f):
    g = blank(); r = [2.5, 4, 5.5][f]
    disc(g, 8, 8, r); disc(g, 8, 8, max(0, r - 1.6), 0); return g
def drop(f):
    g = blank(); poly(g, [(8, 2), (11, 9), (10, 12.5), (8, 13.5), (6, 12.5), (5, 9)]); put(g, 7, 9, 2); put(g, 7, 10, 2); return g
def streak(f):
    g = blank(); y = 8 if f == 0 else 7
    seg(g, 1, y, 14, y); seg(g, 4, y + 3, 12, y + 3); return g

# The pets' own (docs/crates/DESIGN.md, section 4b).
def zed(f):
    g = blank()
    for i in (0, 1): seg(g, 4, 3 + i, 11, 3 + i); seg(g, 4, 11 + i, 11, 11 + i); seg(g, 11, 4 + i, 4, 10 + i)
    return g
def note(f):
    g = blank(); disc(g, 6, 12, 2.4); poly(g, [(7, 2), (9, 2), (9, 12), (7, 12)]); poly(g, [(9, 2), (13, 5), (13, 8), (9, 5.5)]); return g
def leaf(f):
    g = blank(); poly(g, [(13.5, 2.5), (13, 8), (9, 12), (4, 12), (4, 7), (8, 3)]); seg(g, 3, 13, 11, 5, 2); return g
def moon(f):
    g = blank(); disc(g, 7.5, 8, 5.6); disc(g, 10.5, 6.5, 4.8, 0); return g
def bolt(f):
    g = blank(); poly(g, [(9.5, 1.5), (4, 8.6), (7.4, 8.6), (5.5, 14.5), (12.5, 6.4), (8.8, 6.4), (11.5, 1.5)]); return g
def page(f):
    g = blank(); poly(g, [(3, 3.5), (11, 2), (13, 12.5), (5, 14)])
    for y in (5, 8, 11): seg(g, 5 + y // 5, y + 1, 9 + y // 5, y, 2)
    return g
def lamp(f):
    g = blank(); poly(g, [(4, 5), (12, 5), (12, 12), (4, 12)]); poly(g, [(6, 3), (10, 3), (10, 14), (6, 14)])
    seg(g, 6, 5, 6, 11, 2); seg(g, 10, 5, 10, 11, 2); return g

# The spell styles' own (SpellStyles).
def petal(f):
    g = blank()
    if f == 0: poly(g, [(8, 2), (12, 5), (12, 9), (8, 14), (4.5, 9), (4.5, 5)]); poly(g, [(8, 2), (9.2, 4), (8, 5.4), (6.8, 4)], 0); seg(g, 8, 8, 8, 12, 2)
    else: poly(g, [(3, 9), (7, 6), (13, 6.5), (13, 9), (8, 11)]); seg(g, 5, 9, 11, 8, 2)
    return g
def feather(f):
    g = blank(); poly(g, [(13, 2), (13.5, 6), (9.5, 11), (5, 12), (4.5, 8.5), (8, 4)]); seg(g, 2, 14, 11, 5, 2); return g
def heart(f):
    g = blank(); disc(g, 5.6, 6, 2.9); disc(g, 10.4, 6, 2.9); poly(g, [(2.9, 7.2), (13.1, 7.2), (8, 13.6)]); put(g, 5, 5, 2); return g
def bubble(f):
    g = blank(); disc(g, 8, 8, 5.6); disc(g, 8, 8, 4.4, 0); put(g, 6, 6); put(g, 7, 5); put(g, 6, 7); return g
def coin(f):
    g = blank()
    if f == 0: disc(g, 8, 8, 5.4); disc(g, 8, 8, 3.6, 2); poly(g, [(7, 5.5), (9, 5.5), (9, 10.5), (7, 10.5)])
    else: poly(g, [(6.4, 2.6), (9.6, 2.6), (9.6, 13.4), (6.4, 13.4)]); seg(g, 8, 4, 8, 11, 2)
    return g
def confetti(f):
    g = blank(); poly(g, [(5, 4), (11, 6), (10, 11), (4, 9)] if f == 0 else [(6, 3), (9, 4), (10, 12), (7, 11)]); return g
def butterfly(f):
    g = blank(); w = 5.5 if f == 0 else 2.5
    for s in (-1, 1):
        poly(g, [(8, 7), (8 + s * w, 2.5), (8 + s * (w + .8), 6.5), (8, 9)]); poly(g, [(8, 8), (8 + s * w * .85, 9), (8 + s * w * .6, 13), (8, 10)], 2)
    return g
def cloud(f):
    g = blank()
    for x, y, r in ((4.5, 10, 2.6), (8, 7.6, 3.6), (11.6, 9.6, 2.8)):
        poly(g, [(x + math.cos(i * math.tau / 14) * r, y + math.sin(i * math.tau / 14) * r) for i in range(14)])
    poly(g, [(3, 9.6), (13.4, 9.6), (13.4, 12.6), (3, 12.6)]); return g
def blade(f):
    g = blank(); poly(g, [(8, 15.5), (7, 13), (6.8, 6), (9.2, 6), (9, 13)]); seg(g, 8, 7, 8, 13, 2)
    seg(g, 5, 5, 11, 5); poly(g, [(7.2, 1), (8.8, 1), (8.8, 4), (7.2, 4)]); return g

SPRITES = [("glint", glint, 2), ("flake", flake, 1), ("shard", shard, 1), ("flame", flame, 4),
           ("ember", ember, 2), ("rune", rune, 2), ("chip", chip, 1), ("puff", puff, 4),
           ("spark", spark, 2), ("wisp", wisp, 4), ("star", star, 2), ("card", card, 2),
           ("ring", ring, 3), ("drop", drop, 1), ("streak", streak, 2),
           ("zed", zed, 1), ("note", note, 1), ("leaf", leaf, 1), ("moon", moon, 1), ("bolt", bolt, 1), ("page", page, 1), ("lamp", lamp, 1),
           ("petal", petal, 2), ("feather", feather, 1), ("heart", heart, 1), ("bubble", bubble, 1), ("coin", coin, 2),
           ("confetti", confetti, 2), ("butterfly", butterfly, 2), ("blade", blade, 1), ("cloud", cloud, 1)]

def render(g):
    img = Image.new("RGBA", (T, T), (0, 0, 0, 0))
    for y in range(T):
        for x in range(T):
            if g[y][x]:
                img.putpixel((x, y), (255, 255, 255, 255) if g[y][x] == 1 else (205, 205, 215, 255))
            elif any(0 <= x + dx < T and 0 <= y + dy < T and g[y + dy][x + dx]
                     for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                img.putpixel((x, y), INK)
    return img

def main():
    sheet = Image.new("RGBA", (T * 16, T * 4), (0, 0, 0, 0))
    k = 0
    for name, fn, frames in SPRITES:
        for f in range(frames):
            sheet.paste(render(fn(f)), ((k % 16) * T, (k // 16) * T)); k += 1
    OUT.parent.mkdir(parents=True, exist_ok=True); sheet.save(OUT)
    print(f"wrote {OUT}: {k} frames")

if __name__ == "__main__":
    main()
