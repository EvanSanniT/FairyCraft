#!/usr/bin/env python3
"""Tartaros T1.4, blocky pass: the gate demons as Minecraft entity models (original art).

Evan (Dec 16) picked the blocky look for the demons: every part is a box with a pixel texture, like vanilla mobs,
painted at 3 texels per model unit so faces and hides carry more detail than a vanilla skin.

This script is the single source of the demons' shapes and skins. For each of the ten keepers it
  * builds the model from boxes (in "up" coordinates: y up from the feet, +z the demon's front, +x its left),
  * packs every box's net into one texture and paints it, with a second texture of what glows (eyes, embers, ice),
  * and writes common/.../world/tartaros/client/DemonShapes.java, which bakes the same boxes into model parts.

Run it again after changing a demon; it is deterministic. Output:
  assets/arcaneguilds/textures/entity/demon/<kind>.png and <kind>_glow.png
  world/tartaros/client/DemonShapes.java
"""
import math
import os
import random
import zlib

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", ".."))
TEX_DIR = os.path.join(ROOT, "common/src/main/resources/assets/arcaneguilds/textures/entity/demon")
JAVA = os.path.join(ROOT, "common/src/main/java/com/arcaneguilds/world/tartaros/client/DemonShapes.java")
K = 3                 # texels per model unit
TW = 128              # texture width in model units

# ---------------------------------------------------------------- colour helpers


def cl(v):
    return max(0, min(255, int(round(v))))


def rgb(c):
    return (c >> 16) & 255, (c >> 8) & 255, c & 255


def sh(c, f):
    r, g, b = rgb(c)
    return (cl(r * f) << 16) | (cl(g * f) << 8) | cl(b * f)


def mix(a, b, t):
    A, B = rgb(a), rgb(b)
    return (cl(A[0] + (B[0] - A[0]) * t) << 16) | (cl(A[1] + (B[1] - A[1]) * t) << 8) | cl(A[2] + (B[2] - A[2]) * t)


def q(v):
    """Snap a size to whole texels (thirds of a unit)."""
    return round(v * K) / K


class Grid:
    """One face of a box: base colours (None = clear) and a glow layer."""

    def __init__(self, w, h):
        self.W, self.H = w, h
        self.d = [[0] * w for _ in range(h)]
        self.g = [[None] * w for _ in range(h)]

    def ok(self, x, y):
        return 0 <= x < self.W and 0 <= y < self.H

    def set(self, x, y, c):
        x, y = int(math.floor(x)), int(math.floor(y))
        if self.ok(x, y):
            self.d[y][x] = c

    def get(self, x, y):
        x, y = max(0, min(self.W - 1, int(x))), max(0, min(self.H - 1, int(y)))
        return self.d[y][x]

    def glow(self, x, y, c):
        x, y = int(math.floor(x)), int(math.floor(y))
        if self.ok(x, y):
            self.d[y][x] = c
            self.g[y][x] = c

    def fill(self, fn):
        for y in range(self.H):
            for x in range(self.W):
                self.d[y][x] = fn(x, y)


CLEAR = None

# ---------------------------------------------------------------- painters
# A painter is paint(grid, face, rnd) with face one of px (left side), nx (right side), py (top), ny (bottom),
# pz (front), nz (back); every face is painted as seen from outside, upright.

GOLD = 0xE8B83A


def solid(c, a=.06):
    return lambda g, f, R: g.fill(lambda x, y: sh(c, 1 + (R() - .5) * 2 * a))


def glowing(c):
    def p(g, f, R):
        for y in range(g.H):
            for x in range(g.W):
                edge = x in (0, g.W - 1) or y in (0, g.H - 1)
                g.glow(x, y, sh(c, .9) if edge else mix(c, 0xFFFFFF, .25 + R() * .15))
    return p


def gold(c=GOLD):
    def p(g, f, R):
        def px(x, y):
            k = 1 + (R() - .5) * .14
            if y == 0:
                k *= 1.25
            if y == g.H - 1:
                k *= .7
            if (x + y) % 5 == 0:
                k *= 1.15
            return sh(c, k)
        g.fill(px)
    return p


def robe(col, trim=GOLD, hem=True, folds=True, rag=False, top=False):
    def p(g, f, R):
        side = f not in ("py", "ny")

        def px(x, y):
            k = 1 + (R() - .5) * .08
            if side and folds:
                m = x % 6
                k *= .8 if m == 0 else .9 if m == 1 else 1.07 if m == 3 else 1
            cx, cy = x % 8 - 4, y % 8 - 4
            if abs(cx) + abs(cy) == 2:
                k *= 1.1
            return sh(col, k)
        g.fill(px)
        if side and hem:
            for x in range(g.W):
                g.set(x, g.H - 1, sh(trim, .7))
                g.set(x, g.H - 2, trim if x % 2 else sh(trim, 1.22))
                g.set(x, g.H - 3, trim)
                g.set(x, g.H - 4, sh(col, .55))
                if rag and x % 3 == 0:
                    g.set(x, g.H - 1, CLEAR)
                    g.set(x, g.H - 2, CLEAR)
        if side and top:
            for x in range(g.W):
                g.set(x, 0, sh(trim, 1.2))
                g.set(x, 1, trim)
    return p


def fur(c):
    def p(g, f, R):
        def px(x, y):
            k = 1 + (R() - .5) * .16
            if x % 3 == 0:
                k *= .82
            if (x * 7 + y) % 9 == 0:
                k *= 1.2
            return sh(c, k)
        g.fill(px)
    return p


def ridged(c):
    return lambda g, f, R: g.fill(lambda x, y: sh(c, (.82 if y % 2 else 1.05) + (R() - .5) * .08))


def iron(c=0x8C8C9C, edge=True):
    def p(g, f, R):
        def px(x, y):
            k = 1 + (R() - .5) * .1
            if edge and (y == 0 or x == 0):
                k *= 1.3
            if edge and (y == g.H - 1 or x == g.W - 1):
                k *= .7
            return sh(c, k)
        g.fill(px)
    return p


def blade():
    def p(g, f, R):
        def px(x, y):
            k = 1 + (R() - .5) * .06
            if f in ("px", "nx") and (y == 0 or y == g.H - 1):
                return 0xF2F4F8
            if f == "py" and (x == 0 or x == g.W - 1):
                return 0xF2F4F8
            return sh(0xA8AEB8, k * (1.1 if (x + y) % 7 == 0 else 1))
        g.fill(px)
    return p


def feather(c=0xF2ECDD):
    def p(g, f, R):
        def px(x, y):
            k = 1 + (R() - .5) * .08
            if f in ("pz", "nz") and x == g.W // 2:
                return sh(c, .7)
            if y > g.H - 4:
                k *= .82
            if (y + x) % 4 == 0:
                k *= .93
            return sh(c, k)
        g.fill(px)
        if f in ("pz", "nz", "px", "nx"):
            for x in range(g.W):
                if x % 2:
                    g.set(x, g.H - 1, CLEAR)
    return p


def ragged(c):
    def p(g, f, R):
        g.fill(lambda x, y: sh(c, (1 + (R() - .5) * .14) * (.8 if x % 3 == 0 else 1.12 if x % 3 == 1 else 1)
                               * (1.1 if y % 9 == 4 else 1)))
        for x in range(g.W):
            n = int(R() * 5)
            for y in range(g.H - n, g.H):
                g.set(x, y, CLEAR)
    return p


def hide(S, tex=None):
    """A demon's skin with its own texture on top."""
    def p(g, f, R):
        def px(x, y):
            k = 1 + (R() - .5) * .12
            if (x * 3 + y * 5) % 11 == 0:
                k *= .86
            return sh(S, k)
        g.fill(px)
        if tex:
            tex(g, f, R)
    return p


def plate(c, trim=None):
    def p(g, f, R):
        def px(x, y):
            k = 1 + (R() - .5) * .1
            if y % 5 == 0:
                k *= .7
            if x == 0 or x == g.W - 1:
                k *= .8
            return sh(c, k)
        g.fill(px)
        if trim is not None and f not in ("py", "ny"):
            for x in range(g.W):
                g.set(x, g.H - 1, sh(trim, .75))
                g.set(x, g.H - 2, trim)
        if trim is not None and f == "py":
            for x in range(g.W):
                g.set(x, g.H - 1, trim)
    return p


# --- textures laid over a hide


def embers(g, f, R):
    """Glowing cracks wandering over a cinder hide."""
    for _ in range(max(1, g.W * g.H // 90)):
        x, y = R() * g.W, R() * g.H
        for _ in range(6):
            g.glow(x, y, 0xFF8A2A if R() < .7 else 0xFFC04A)
            x += R() * 2 - 1
            y += 1


def veins(g, f, R):
    """Storm-light veins: zigzags of pale blue."""
    for _ in range(max(1, g.W * g.H // 160)):
        x, y = R() * g.W, R() * g.H
        for i in range(8):
            g.glow(x, y, 0x9FE8FF if i % 3 else 0xE9FBFF)
            x += 1 if (i // 2) % 2 else -1
            y += 1


def striations(g, f, R):
    for x in range(g.W):
        if x % 4 == 1:
            for y in range(g.H):
                g.set(x, y, sh(g.get(x, y), .82))


def hide_bumps(g, f, R):
    for _ in range(g.W * g.H // 40):
        x, y = int(R() * g.W), int(R() * g.H)
        g.set(x, y, sh(g.get(x, y), 1.25))
        g.set(x + 1, y + 1, sh(g.get(x + 1, y + 1), .7))


def ice(g, f, R):
    for i in range(0, g.W + g.H, 5):
        for k in range(min(g.W, g.H)):
            x, y = i - k, k
            if g.ok(x, y):
                g.set(x, y, mix(g.get(x, y), 0xFFFFFF, .3))


def boils(g, f, R):
    for _ in range(g.W * g.H // 30):
        x, y = R() * g.W, R() * g.H
        g.set(x, y, 0xE8D850)
        g.set(x + 1, y, 0xB8A830)
    for _ in range(g.W * g.H // 300 + 1):
        x, y = R() * g.W, R() * g.H
        g.glow(x, y, 0xC8FF60)


def bark(g, f, R):
    for x in range(g.W):
        if x % 5 == 2:
            for y in range(g.H):
                if R() < .8:
                    g.set(x + (y // 4) % 2, y, sh(g.get(x, y), .7))


# --- special parts


def furnace(g, f, R):
    g.fill(lambda x, y: sh(0x2A2A30, 1 + (R() - .5) * .12))
    if f != "pz":
        return
    for y in range(3, g.H - 2, 4):
        for x in range(3, g.W - 3):
            g.glow(x, y, 0xFF8A2A if (x + y) % 3 else 0xFFC04A)
            g.set(x, y + 1, 0x141418)
    for x in range(g.W):
        g.set(x, 0, 0x4A4A54)
        g.set(x, g.H - 1, 0x16161A)


def bomb_ball(g, f, R):
    def px(x, y):
        k = 1 + (R() - .5) * .1
        if f != "ny" and (x == 0 or y == 0):
            k *= 1.4
        return sh(0x2A2A30, k)
    g.fill(px)
    if f == "py":
        g.glow(g.W // 2, g.H // 2, 0xFFC04A)
        g.glow(g.W // 2 - 1, g.H // 2, 0xFF8A2A)


def maw(core):
    def p(g, f, R):
        g.fill(lambda x, y: sh(0x1C2E2C, 1 + (R() - .5) * .1))
        if f != "pz":
            return
        cx, cy = (g.W - 1) / 2, (g.H - 1) / 2
        for y in range(g.H):
            for x in range(g.W):
                d = math.hypot(x - cx, y - cy)
                if d < 4.5:
                    g.glow(x, y, mix(core, 0xFFFFFF, max(0, .6 - d / 6)))
                elif d < 6:
                    g.set(x, y, 0x0A1412)
                elif d < 7.6 and (int(math.atan2(y - cy, x - cx) * 4) % 2 == 0):
                    g.set(x, y, 0xEDE3C8)
    return p


def lantern(g, f, R):
    g.fill(lambda x, y: sh(0x3A3A42, 1 + (R() - .5) * .1))
    if f in ("py", "ny"):
        return
    for y in range(2, g.H - 2):
        for x in range(2, g.W - 2):
            g.glow(x, y, mix(0xB6FFF0, 0xFFFFFF, .2 if (x + y) % 3 else .5))


def censer(g, f, R):
    g.fill(lambda x, y: sh(0x8A7A52, 1 + (R() - .5) * .2))
    for y in range(g.H):
        for x in range(g.W):
            if y % 3 == 1 and x % 2:
                g.glow(x, y, 0xC8FF60)


def grimoire(g, f, R):
    g.fill(lambda x, y: sh(0x4A2E6A, 1 + (R() - .5) * .12))
    if f in ("px", "nx", "pz") and g.H < 6:
        for x in range(1, g.W - 1):
            g.set(x, g.H // 2, 0xEEE6D2)
    if f == "py":
        for y in range(2, g.H - 2):
            for x in range(2, g.W - 2):
                if x != g.W // 2:
                    g.set(x, y, 0xEEE6D2 if y % 2 else 0xC8BEA4)
        g.glow(g.W // 4, g.H // 2, 0xC4A8FF)
        g.glow(3 * g.W // 4, g.H // 2, 0xC4A8FF)


def rose(g, f, R):
    def px(x, y):
        c = abs(x - g.W / 2 + .5) + abs(y - g.H / 2 + .5)
        return sh(0xE0405E, .6 if c < 1.5 else 1.1 if c < 3 else .85)
    g.fill(px)


VINE = 0x3E7A2E


def vine(g, f, R):
    g.fill(lambda x, y: sh(VINE, (1 if (x + y) % 3 else .75) + (R() - .5) * .1))


def chest_ribs(g, f, R):
    g.fill(lambda x, y: sh(0x2A1E44, 1 + (R() - .5) * .1))
    if f != "pz":
        return
    W = g.W
    for y in range(3, g.H - 3, 4):
        for x in range(4, W - 4):
            if abs(x - W // 2) > 1:
                g.set(x, y, sh(0xE6DECB, 1 - abs(x - W / 2) / 30))
    for y in range(2, g.H - 2):
        g.set(W // 2 - 1, y, 0xE6DECB)
        g.set(W // 2, y, 0xD0C8B4)
    for (x, y) in ((W // 2 - 4, g.H // 2 - 2), (W // 2 - 3, g.H // 2 - 2), (W // 2 - 4, g.H // 2 - 1),
                   (W // 2 - 3, g.H // 2 - 1)):
        g.glow(x, y, 0xC4A8FF if (x + y) % 2 else 0xFFFFFF)


def skull(g, f, R):
    g.fill(lambda x, y: sh(0xE6DECB, 1 + (R() - .5) * .1))
    if f != "pz":
        return
    W, H = g.W, g.H
    for y in range(H):
        for x in range(W):
            u, v = x / (W - 1), y / (H - 1)
            if .28 < v < .58 and (.12 < u < .44 or .56 < u < .88):
                g.set(x, y, 0x0A0614)
            if .6 < v < .72 and .44 < u < .56:
                g.set(x, y, 0x0A0614)
            if .8 < v < .94 and .18 < u < .82:
                g.set(x, y, 0xC8C0AA if x % 2 else 0xF2EAD6)
    g.glow(round(.28 * (W - 1)), round(.43 * (H - 1)), 0xC4A8FF)
    g.glow(round(.72 * (W - 1)), round(.43 * (H - 1)), 0xC4A8FF)


# --- the 30 x 30 demon face


def demon_face(s):
    S = s["skin"]

    def p(g, f, R):
        hide(S, s.get("tex"))(g, f, R)
        if f != "pz":
            return
        dk, S1, SL = sh(S, .5), sh(S, .82), mix(S, 0xFFFFFF, .18)
        P = g.set

        def M2(x, y, c, glow=False):
            (g.glow if glow else g.set)(x, y, c)
            (g.glow if glow else g.set)(29 - x, y, c)
        for y in range(30):
            M2(0, y, sh(S, .72))
            M2(1, y, S1)
        for x in range(1, 29):
            P(x, 29, dk)
            P(x, 28, S1)
        is_skull = s.get("skull", False)
        brow = s.get("browC")
        for x in range(2, 15):                       # brow ridge, angled down toward the middle
            y = 8 + (x - 2) // 5
            M2(x, y - 1, mix(brow, S, .4) if brow else SL)
            M2(x, y, brow if brow else dk)
            M2(x, y + 1, sh(brow, .8) if brow else dk)
        for y in range(6, 11):
            P(14, y, S1)
            P(15, y, S1)
        E, Kc = s["eye"], s.get("socket", 0x150608)
        for m in (0, 1):
            X = (lambda x: 29 - x) if m else (lambda x: x)
            top, bot = (11, 17) if is_skull else (12, 15)
            for y in range(top, bot + 1):
                for x in range(5, 13):
                    if is_skull and y in (top, bot) and x in (5, 12):
                        continue
                    if not is_skull and y == top and x < 8:
                        continue
                    P(X(x), y, Kc)
            if is_skull:
                g.glow(X(8), 14, sh(E, .7))
                g.glow(X(9), 14, mix(E, 0xFFFFFF, .5))
                g.glow(X(8), 15, E)
                g.glow(X(9), 15, sh(E, .6))
                g.glow(X(7), 14, sh(E, .35))
                g.glow(X(10), 15, sh(E, .35))
            else:
                for x in range(6, 12):
                    g.glow(X(x), 13, sh(E, .65) if x in (6, 11) else E)
                    g.glow(X(x), 14, sh(E, .55) if x in (6, 11) else mix(E, 0xFFFFFF, .25))
                if s.get("slit", True):
                    g.glow(X(9), 13, sh(E, .2))
                    g.glow(X(9), 14, sh(E, .2))
                g.glow(X(7), 13, 0xFFFFFF)
                for x in range(6, 12):
                    P(X(x), 16, sh(S, .7))
        for x in range(3, 9):                        # cheekbones
            M2(x, 17, SL)
            M2(x, 19, S1)
        if is_skull:
            for (x, y) in ((13, 18), (14, 18), (15, 18), (16, 18), (14, 19), (15, 19), (14, 20), (15, 20)):
                P(x, y, Kc)
        else:
            for y in range(12, 18):
                P(14, y, SL)
                P(15, y, S)
            P(12, 18, dk)
            P(13, 19, 0x1A0606)
            P(17, 18, dk)
            P(16, 19, 0x1A0606)
        T = s.get("teeth", 0xF2EAD6)
        T2 = sh(T, .82)
        inner = s.get("mouthIn", 0x2A0808)
        if is_skull:
            for x in range(7, 23):
                P(x, 22, T)
                P(x, 23, T2 if x % 2 else T)
                P(x, 24, Kc)
                P(x, 25, T2 if x % 2 else T)
                P(x, 26, T)
            for x in range(8, 23, 2):
                for y in (22, 23, 25, 26):
                    P(x, y, sh(T, .6))
            for x in range(3, 8):
                M2(x, 20, sh(S, .7))
                M2(x, 21, sh(S, .62))
            for x in range(6, 24):
                P(x, 27, sh(S, .7))
        else:
            for x in range(6, 24):
                P(x, 21, dk)
                for y in range(22, 26):
                    P(x, y, sh(inner, .7) if y in (23, 24) else inner)
                P(x, 26, dk)
            M2(5, 22, dk)
            M2(5, 23, dk)
            M2(4, 21, dk)
            for x in range(12, 18):
                P(x, 24, 0x7A1A24)
                P(x, 25, 0x8E2430)
            for x in range(7, 23):
                P(x, 22, T if x % 2 else T2)
                if x % 2:
                    P(x, 23, sh(T, .9))
            for x in range(9, 21):
                if x % 2 == 0:
                    P(x, 25, T2)
            for (x, y) in ((7, 23), (7, 24), (8, 23)):
                M2(x, y, T)
            M2(9, 24, T)
            for x in range(6, 24):
                P(x, 27, S1)
            P(14, 28, dk)
            P(15, 28, dk)
        if "face" in s:
            s["face"](g, P, M2, dict(S=S, dk=dk, S1=S1, SL=SL))
    return p


# ---------------------------------------------------------------- models


class Model:
    def __init__(self, name):
        self.name = name
        self.bones = [("body", "root", (0, 15, 0))]
        self.cubes = []

    def bone(self, name, pivot, parent="root"):
        self.bones.append((name, parent, pivot))

    def has(self, name):
        return any(b[0] == name for b in self.bones)

    def cube(self, bone, size, centre, paint, rot=(0, 0, 0)):
        size = tuple(max(q(v), 1 / K) for v in size)
        self.cubes.append(dict(bone=bone, size=size, centre=centre, paint=paint, rot=rot))

    def chain(self, bone, pts, sizes, paint):
        for p, k in zip(pts, sizes):
            self.cube(bone, (k, k, k), p, paint)


def add(a, b):
    return tuple(x + y for x, y in zip(a, b))


HEAD = (0, 28.5, .5)


def build(name, s):
    m = Model(name)
    S = s["skin"]
    skin = hide(S, s.get("tex"))
    pl = plate(s.get("plate", s["dark"]), s.get("plateTrim"))
    claw = solid(s.get("claw", 0x2A1E1A))
    m.bone("head", HEAD)
    if not s.get("robe"):
        for side, x in ((1, 3.5), (-1, -3.5)):
            b = "leg_l" if side > 0 else "leg_r"
            m.bone(b, (x, 13, 0))
            m.cube(b, (5, 12, 5), (x, 7, 0), skin)
            m.cube(b, (6, 3, 7), (x, 1.5, .5), pl)
            for t in (-1, 0, 1):
                m.cube(b, (1, 1, 2), (x + t * 1.8, .5, 4.6), claw)
        m.cube("body", (14, 4, 9), (0, 13.5, 0), s.get("loin") or robe(sh(s["dark"], .8), trim=sh(s["dark"], .5), rag=True))
    else:
        m.cube("body", (15, 16, 11), (0, 8, 0), robe(s["robe"], trim=s.get("trimC", GOLD), rag=True))
    tw = s.get("torso", 13)
    m.cube("body", (tw, 14, 8), (0, 21.5, 0), s.get("torsoP") or skin)
    if not s.get("noPlates"):
        m.cube("body", (9, 9, 1), (0, 21, 4.5), s.get("chestP") or pl)
    m.cube("head", (10, 10, 10), add(HEAD, (0, 5, 0)), demon_face(s))
    for side in (1, -1):
        sp = s.get("pauldron", (7, 4, 9))
        m.cube("body", sp, (side * (tw / 2 + 2), 27.5, 0), s.get("pauldronP") or pl)
        for k, (ay, aw, al) in enumerate(s.get("arms", [(26, 5, 15)])):
            b = "arm_%s%d" % ("l" if side > 0 else "r", k)
            ax = side * (tw / 2 + aw / 2)
            m.bone(b, (ax, ay, .5))
            m.cube(b, (aw, al, aw), (ax, ay - al / 2 + .5, .5), skin)
            m.cube(b, (aw + 1, 3, aw + 1), (ax, ay - al + 5, .5), pl)
            for t in (-1, 0, 1):
                m.cube(b, (1, 3, 1), (ax + t * 1.8, ay - al - 1, 2.1), claw, rot=(.5, 0, 0))
    if s.get("spine"):
        for k in range(5):
            m.cube("body", (1.33, 3, 1.33), (0, 16 + k * 2.6, -4.6), ridged(s["horn"]), rot=(-.6, 0, 0))
    if s.get("tail"):
        pts, sizes = s["tail"]
        m.bone("tail", (0, 14, -4))
        m.chain("tail", pts, sizes, skin)
        end = pts[-1]
        if s.get("tailTip"):
            m.cube("tail", (2, 2, 2), add(end, (0, 0, -2)), glowing(s["tailTip"]))
        else:
            m.cube("tail", (1.33, 1.33, 3), add(end, (0, 0, -2.3)), ridged(s["horn"]))
    s["extra"](m, s)
    return m


def horns(m, s, pts, sizes, colour=None):
    for side in (1, -1):
        m.chain("head", [add(HEAD, (side * x, y, z)) for (x, y, z) in pts], sizes, ridged(colour or s["horn"]))


def hood(m, c, trim):
    p = robe(c, trim=trim, hem=False, folds=False)
    m.cube("head", (12, 1.33, 11.33), add(HEAD, (0, 10.6, -.4)), p)
    m.cube("head", (12, 11, 1.33), add(HEAD, (0, 5, -5.6)), p)
    for side in (1, -1):
        m.cube("head", (1.33, 11, 11.33), add(HEAD, (side * 5.7, 5, -.4)), p)


# --- a face of its own for each of the first keepers, who used to share one mouth and one pair of eyes


def wipe(g, P, c, x0, y0, x1, y1):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            g.g[y][x] = None
            P(x, y, c["S"] if (x * 7 + y * 13) % 5 else c["S1"])


def face_bomb(g, P, M2, c):
    """Small round coals for eyes and a furnace grate for a mouth."""
    wipe(g, P, c, 2, 11, 27, 27)
    for y in range(11, 18):
        for x in range(4, 12):
            d = math.hypot(x - 7.5, y - 14)
            if d < 3.6:
                M2(x, y, 0x1A0A06)
            if d < 2.1:
                M2(x, y, 0xFFD27A if d < 1.1 else 0xFF7A2E, True)
    for x in range(3, 27):
        for y in range(20, 29):
            edge = x in (3, 26) or y in (20, 28)
            bar = (x - 3) % 4 == 0
            if edge or bar:
                P(x, y, 0x2A1A16 if not edge else 0x46302A)
            else:
                g.glow(x, y, mix(0xFFB347, 0xC8330F, (y - 21) / 7))


def demon_jaw(s):
    """The bomb demon's jaw: iron, with the fire behind its bars."""
    iron_skin = hide(s["plate"], s.get("tex"))

    def p(g, f, R):
        iron_skin(g, f, R)
        if f != "pz":
            return
        for x in range(2, 32):
            for y in range(1, 11):
                if y in (1, 10) or x in (2, 31) or (x - 2) % 4 == 0:
                    g.set(x, y, 0x6A4A3E if y == 1 else 0x3A2620)
                else:
                    g.glow(x, y, mix(0xFFC25A, 0xD23A12, (y - 2) / 8))
    return p


def face_storm(g, P, M2, c):
    """No eyes and no teeth: one bolt runs across the face, and a thin mouth sparks."""
    wipe(g, P, c, 2, 7, 27, 27)
    bolt = [(3, 15), (6, 11), (9, 15), (12, 12), (15, 16), (18, 12), (21, 15), (24, 11), (27, 15)]
    for (ax, ay), (bx, by) in zip(bolt, bolt[1:]):
        for i in range(7):
            x, y = round(ax + (bx - ax) * i / 6), round(ay + (by - ay) * i / 6)
            for dy, col in ((-2, None), (-1, 0x6FD3FF), (0, 0xFFFFFF), (1, 0x6FD3FF), (2, None)):
                if col is None:
                    P(x, y + dy, 0x0E1826)
                else:
                    g.glow(x, y + dy, col)
    for x in range(9, 21):
        P(x, 23, 0x0E1826)
        P(x, 24, 0x0E1826)
        if x % 3 == 0:
            g.glow(x, 23 + (x // 3) % 2, 0xBFEFFF)


def face_soul(g, P, M2, c):
    """Hollow, drooping eyes and a mouth that never stops screaming."""
    wipe(g, P, c, 2, 7, 27, 28)
    for x in range(3, 13):
        for y in range(8, 20):
            d = math.hypot((x - 8) / 3.4, (y - 13.5) / 5.2)
            if d < 1:
                M2(x, y, 0x06100E)
            if d < .36:
                M2(x, y, 0x7FFFD9 if d > .2 else 0xE8FFF8, True)
    for x in range(9, 21):
        for y in range(18, 30):
            d = math.hypot((x - 14.5) / 4.6, (y - 23.8) / 5.6)
            if d < 1:
                if d > .72:
                    P(x, y, 0x06100E)
                else:
                    g.glow(x, y, mix(0x1E6A58, 0x7FFFD9, 1 - d))


def face_king(g, P, M2, c):
    """A closed, stern mouth between two tusks; he doesn't need to roar."""
    wipe(g, P, c, 3, 20, 26, 27)
    for x in range(7, 23):
        P(x, 23 + (abs(x - 14.5) > 5), 0x1A0408)
        P(x, 24 + (abs(x - 14.5) > 5), c["S1"])
    for i, y in enumerate(range(16, 25)):
        M2(6, y, 0xF2EAD6)
        if i > 2:
            M2(5, y, 0xD8CCB0)
        if i > 5:
            M2(7, y, 0xD8CCB0)
    for y in range(1, 10):                             # a scar of its own fire
        g.glow(20 + (y // 3), y + 1, 0xFF3A2A if y % 3 else 0xFF8A5A)


def face_arms(g, P, M2, c):
    """Four eyes over a riveted iron jaw."""
    for x in range(6, 12):
        M2(x, 18, 0x150608)
        M2(x, 19, 0x150608)
        if 7 < x < 11:
            M2(x, 18, 0xD8D8F0, True)
    for y in range(21, 30):
        for x in range(2, 28):
            P(x, y, 0xA8A8B8 if y == 21 else 0x50505E if y == 29 else 0x7A7A8A if (x + y) % 9 else 0x8C8C9C)
    for x in (4, 11, 18, 25):
        P(x, 23, 0xD8D8E4)
        P(x, 27, 0xD8D8E4)
    for x in range(7, 23, 3):
        for y in range(24, 27):
            P(x, y, 0x1A1A22)


def face_thorn(g, P, M2, c):
    """Bark split from ear to ear, with thorns for teeth."""
    wipe(g, P, c, 3, 20, 26, 28)
    for x in range(2, 28):
        mid = 24 - round(3.2 * math.cos((x - 14.5) / 12 * 1.5)) + (x % 3 == 0)
        for y in range(mid - 1, mid + 3):
            P(x, y, 0x1E0A0C)
        if x % 4 == 1:
            P(x, mid - 1, 0xD8B890)
            P(x, mid, 0xB89468)
        if x % 4 == 3:
            P(x, mid + 2, 0xD8B890)


# --- each keeper's own parts


def bomb_extra(m, s):
    m.cube("head", (11.33, 4, 11.33), add(HEAD, (0, 1, .2)), demon_jaw(s))           # a heavy jaw, like a stove door
    m.cube("head", (1, 4, 1), add(HEAD, (0, 11.5, -1)), solid(0x5A4632))              # and a fuse
    m.cube("head", (1.67, 1.67, 1.67), add(HEAD, (0, 13.8, -1)), glowing(0xFFE08A))
    horns(m, s, [(3.5, 10.5, 0), (4.5, 12.5, .5), (5, 14.5, 1)], [2.33, 2, 1.67])
    for side in (1, -1):
        m.cube("head", (1, 1, 1), add(HEAD, (side * 5, 16, 1)), glowing(0xFFC04A))
    for k in range(6):
        a = k * math.pi / 3 + .3
        m.cube("body", (3, 3, 3), (math.sin(a) * 7.6, 15.2, math.cos(a) * 5.6), bomb_ball)


def storm_extra(m, s):
    for side in (1, -1):                               # fins where ears would be
        for k in range(3):
            m.cube("head", (.67, 6 - k * 1.5, 1.67), add(HEAD, (side * 5.5, 5.5 + k * .8, 1.5 - k * 2)), ridged(s["horn"]), rot=(-.5, side * .5, 0))
    horns(m, s, [(4.5, 8.5, 1), (6, 9.5, .5)], [2, 1.67])
    for k in range(-3, 4):
        h = q(5.4 - abs(k) * .7)
        m.cube("head", (1, h, 1.33), add(HEAD, (k * 1.4, 10 + h / 2 - .4, -1 - abs(k) * .4)), ridged(s["horn"]),
               rot=(-.45, 0, 0))


def winged_extra(m, s):
    horns(m, s, [(3.5, 10, -1), (4.5, 11, -3.5), (5, 11.5, -6)], [2, 1.67, 1.33])
    m.cube("head", (2, 2.33, 5), add(HEAD, (0, 3.6, 6.6)), ridged(0xEDE3C8), rot=(.5, 0, 0))
    for side in (1, -1):
        b = "wing_l" if side > 0 else "wing_r"
        m.bone(b, (side * 3, 27, -4))
        root, elbow, tip = (side * 3, 27, -4), (side * 12, 32, -5.5), (side * 21, 30, -6)
        for a, c in ((root, elbow), (elbow, tip)):
            dx, dy = c[0] - a[0], c[1] - a[1]
            ln = math.hypot(dx, dy)
            mid = ((a[0] + c[0]) / 2, (a[1] + c[1]) / 2, (a[2] + c[2]) / 2)
            m.cube(b, (ln + 1, 2, 2), mid, plate(s["plate"]), rot=(0, 0, math.atan2(dy, dx) if side > 0 else math.atan2(-dy, -dx)))
        m.cube(b, (1.33, 1.33, 3), add(tip, (side * 1, 0, 0)), ridged(s["horn"]))
        for f in range(8):                                    # long feathers under the hand
            t = f / 7
            at = tuple(elbow[i] + (tip[i] - elbow[i]) * t for i in range(3))
            L = 15 - t * 5
            m.cube(b, (2.33, L, .67), (at[0], at[1] - L / 2, at[2] - .5), feather(), rot=(0, 0, side * (.05 + t * .25)))
        for f in range(5):                                    # coverts under the arm
            t = f / 4
            at = tuple(root[i] + (elbow[i] - root[i]) * t for i in range(3))
            m.cube(b, (2.33, 8, .67), (at[0], at[1] - 4, at[2] + .2), feather(0xE4DAC2), rot=(0, 0, side * .08))


SHROUD = 0x34524E


def soul_extra(m, s):
    hood(m, SHROUD, 0x7FFFD9)
    horns(m, s, [(5, 9, -1), (6.5, 10.5, -2)], [2, 1.67])
    m.bone("shroud", (0, 28, -1))
    strips = [(-6, -4.5, 16), (-3, -4.7, 19), (0, -4.8, 17), (3, -4.7, 20), (6, -4.5, 16),
              (-7.4, -1.5, 14), (7.4, -1.5, 13), (-7.4, 1.5, 11), (7.4, 1.5, 12)]
    for (x, z, L) in strips:
        m.cube("shroud", (2.33 if abs(x) < 7 else .67, L, .67 if abs(x) < 7 else 2.33), (x, 28 - L / 2, z),
               ragged(SHROUD))
    b = "arm_l0"
    for i in range(3):
        m.cube(b, (.67, 1, .67), (9, 9.3 - i * 1.1, 2.5), solid(0x3A3A42))
    m.cube(b, (3.67, .67, 3.67), (9, 6.8, 2.5), iron(0x3A3A42))
    m.cube(b, (3, 4, 3), (9, 4.4, 2.5), lantern)


def arms_extra(m, s):
    horns(m, s, [(4.5, 9.5, 1), (6, 10.5, 0)], [2.33, 2])
    m.cube("body", (15.33, 2, 10), (0, 29, 0), iron(0x8C8C9C))
    for k in range(8):
        a = k * math.pi / 4
        m.cube("body", (1, 3, 1), (math.cos(a) * 7.4, 30.6, math.sin(a) * 4.8), iron(0x9C9CAC),
               rot=(math.sin(a) * .5, 0, -math.cos(a) * .5))
    for k, (ay, aw, al) in enumerate(s["arms"]):
        for side in (1, -1):
            b = "arm_%s%d" % ("l" if side > 0 else "r", k)
            ax = side * (s["torso"] / 2 + aw / 2)
            hy = ay - al - .5
            m.cube(b, (2, 2, 2), (ax, hy, 1.6), gold())
            m.cube(b, (1, 2.33, 12 - k * 2), (ax, hy, 1.6 + (12 - k * 2) / 2 + 1), blade())


def king_extra(m, s):
    for k, x in enumerate((-3, 0, 3)):                                                # a beard of three horns
        m.cube("head", (1.33, 4.67 if x == 0 else 3.33, 1.33), add(HEAD, (x, -1.6 if x == 0 else -1, 4.2)), ridged(s["horn"]), rot=(.25, 0, 0))
    horns(m, s, [(5.5, 8.5, 0), (8, 10.5, -1.5), (10, 11.5, -3.5), (11.5, 12, -6), (12.5, 12.5, -8.5)],
          [3, 2.67, 2.33, 2, 1.67])
    m.bone("cape", (0, 28, -4.5))
    m.cube("cape", (16, 27, 1), (0, 14.5, -5.2), robe(0x22101A, trim=GOLD))
    g = gold()
    for z in (-5.2, 6.2):
        m.cube("head", (11.33, 2, 1), add(HEAD, (0, 10.4, z - .5)), g)
    for side in (1, -1):
        m.cube("head", (1, 2, 11.33), add(HEAD, (side * 5.6, 10.4, 0)), g)
    for k in range(9):
        a = k * math.pi * 2 / 9 + math.pi / 2
        h = 3.33 if k % 2 == 0 else 2.33
        m.cube("head", (1, h, 1), add(HEAD, (math.cos(a) * 5.4, 11.4 + h / 2, math.sin(a) * 5.4)), g)
    m.cube("head", (1.33, 1.33, .67), add(HEAD, (0, 10.4, 5.9)), glowing(0xFF3A3A))


def frost_extra(m, s):
    shard = glowing(0xD8F4FF)
    for (x, h, z) in [(-3, 3.67, .5), (-1, 5, 1), (1, 6, 0), (3, 4, .4), (0, 3.67, -2)]:
        m.cube("head", (1.67, h, 1.67), add(HEAD, (x * 1.3, 10 + h / 2, z)), shard, rot=(0, 0, -x * .08))
    for side in (1, -1):
        for i in range(3):
            m.cube("body", (2, 6 - i, 2), (side * (8 + i * 1.8), 31 + i * .6, -1 + i), shard,
                   rot=(0, 0, -side * (.4 + i * .25)))
    for x in range(-4, 5, 2):
        m.cube("head", (.67, 1.67, .67), add(HEAD, (x, -.6, 5.3)), glowing(0xE8F8FF))


def thorn_extra(m, s):
    for i in range(16):
        t = i * .7
        m.cube("body", (1, 1, 1), (math.cos(t) * 7, 16 + i * .8, math.sin(t) * 4.6), vine)
    for side in (1, -1):
        m.cube("body", (3, 3, 3), (side * 8.6, 30.4, 1.6), rose)
        m.cube("body", (2, .67, 2.67), (side * 10, 29.6, 2), vine)
    m.cube("head", (2.67, 2.67, 2.67), add(HEAD, (3.4, 10.6, 2)), rose)
    m.cube("head", (2, 2, 2), add(HEAD, (-3, 10.4, 1)), rose)
    horns(m, s, [(4.5, 10.6, 0), (6, 12.4, -.6), (6.6, 14.4, -1.4)], [2.33, 1.67, 1.33])
    for i in range(5):
        m.cube("body", (1.33, 4, 1.33), ((i - 2) * 2.4, 18 + (i % 2) * 5, -5), ridged(s["horn"]),
               rot=(-.9, 0, (i - 2) * .2))
    for i in range(6):
        m.cube("body", (1.33, 1, 5), (-6 + i * 2.4, .5, 6 + (i % 2)), vine, rot=(0, i * .5, 0))


def plague_extra(m, s):
    m.cube("body", (14, 10, 4), (0, 19, 4.6), hide(0x7EA040, boils))
    m.cube("head", (3.67, 3.33, 6), add(HEAD, (0, 2.8, 7)), ridged(0xD8CFA8), rot=(.35, 0, 0))
    m.cube("head", (2.33, 2, 3), add(HEAD, (0, 1.4, 10.2)), ridged(0xB8AE88), rot=(.6, 0, 0))
    horns(m, s, [(5.4, 9.6, 0), (6.8, 11.6, -.6), (7.4, 13.8, -1)], [2.33, 2, 1.67])
    b = "arm_l0"
    for i in range(4):
        m.cube(b, (.67, 1, .67), (9, 9.3 - i * 1.1, 2.5), solid(0x5A5048))
    m.cube(b, (3.33, 4, 3.33), (9, 3.4, 2.5), censer)


def necro_extra(m, s):
    hood(m, 0x1E1430, 0x9B7BFF)
    b = "arm_r0"
    m.cube(b, (1.67, 38, 1.67), (-9, 16, 3), ridged(0x3A2A22))
    m.cube(b, (4.33, 4.33, 4.33), (-9, 37, 3), skull)
    for k in range(8):
        a = k * math.pi / 4
        m.cube(b, (1, 1, 1), (-9 + math.cos(a) * 4.2, 37 + math.sin(a) * 4.2, 3), glowing(0xB090FF))
    m.bone("orbit", (0, 28, 0))
    for k, y in enumerate((30, 24, 36)):
        a = k * math.pi * 2 / 3
        m.cube("orbit", (3.33, 3.33, 3.33), (math.sin(a) * 14, y, math.cos(a) * 14), skull, rot=(0, a, 0))
    m.bone("hover", (13, 15, 6))
    m.cube("hover", (4.33, 1.33, 3.33), (13, 15, 6), grimoire, rot=(.3, 0, .1))


# --- the ten keepers (kind order matches GateBossRules)

DEMONS = [
    ("bomb", dict(skin=0x9A4220, dark=0x3A2420, plate=0x3A2420, horn=0x231512, eye=0xFF7A2E, tex=embers,
                  chestP=furnace, spine=True, browC=0x3A1A10, face=face_bomb,
                  tail=([(0, 13, -5.5), (0, 12, -8), (0, 11.5, -10.5), (0, 11.5, -13)], [3, 2.67, 2.33, 2]),
                  extra=bomb_extra)),
    ("storm", dict(skin=0x4A6A8C, dark=0x26364A, plate=0x26364A, horn=0x2A2026, eye=0x6FD3FF, tex=veins,
                   torso=11, spine=True, tailTip=0xE9FBFF, face=face_storm,
                   tail=([(0, 13, -5.5), (0, 12, -8), (0, 11.5, -10.5), (0, 11.5, -13)], [2.67, 2.33, 2, 1.67]),
                   extra=storm_extra)),
    ("winged", dict(skin=0xE4DAC2, dark=0xB9AC90, plate=0xB9AC90, horn=0x3A3430, eye=0xFFE9A0, torso=11,
                    claw=0x3A3430, socket=0x2A1E14, browC=0xEDE3C8,
                    face=lambda g, P, M2, c: [M2(x, y, 0xF2ECDA) for y in range(5, 11) for x in range(3, 15)
                                              if (x + y) % 5],
                    extra=winged_extra)),
    ("soul", dict(skin=0x2F6A60, dark=0x1C2E2C, plate=0x1C2E2C, horn=0x2A2026, eye=0x7FFFD9, tex=striations,
                  chestP=maw(0x7FFFD9), face=face_soul, extra=soul_extra)),
    ("arms", dict(skin=0x5C5C6E, dark=0x3A3A48, plate=0x7A7A8E, horn=0x2A2026, eye=0xD8D8F0, tex=hide_bumps,
                  torso=15, pauldron=(7, 5, 10), arms=[(26, 5, 15), (21.5, 4, 12), (17.5, 4, 10)],
                  face=face_arms, extra=arms_extra)),
    ("king", dict(skin=0x6A1A26, dark=0x2A1418, plate=0x2A1418, plateTrim=GOLD, horn=0x140C10, eye=0xFF3A2A,
                  tex=hide_bumps, pauldron=(8, 5, 10), spine=True, browC=0x2A0A10, face=face_king,
                  tail=([(0, 13, -5.5), (0, 12, -8.5), (0, 11, -11.5), (0, 10.5, -14.5), (0, 10.5, -17.5)],
                        [3.33, 3, 2.67, 2.33, 2]),
                  extra=king_extra)),
    ("frost", dict(skin=0x9ACBEA, dark=0x4E7DB0, plate=0x4E7DB0, horn=0xBFE8FF, eye=0x7FF4FF, tex=ice,
                   browC=0xF2FCFF, teeth=0xF4FCFF, mouthIn=0x0E2240, socket=0x10244A,
                   face=lambda g, P, M2, c: [P(x, y, 0xF4FCFF) for (x, y) in
                                             [(3, 3), (4, 4), (4, 5), (5, 6), (24, 2), (25, 3), (25, 4), (26, 5),
                                              (3, 20), (4, 21), (4, 22), (26, 19), (25, 20)]],
                   extra=frost_extra)),
    ("thorn", dict(skin=0x8A2236, dark=0x4A0E1A, plate=0x3E2A1E, horn=0x2A1810, eye=0xFF5878, browC=0x3A1E12,
                   tex=bark,
                   face=lambda g, P, M2, c: (face_thorn(g, P, M2, c),
                                              [P(x + ((y >> 1) % 2), y, c["dk"] if y % 3 else sh(c["dk"], 1.3))
                                              for y in range(7) for x in range(3, 27, 4)]
                                             + [M2(x, y, 0x2A1810) for (x, y) in [(5, 6), (10, 7), (7, 5)]]
                                             + [P(x, y, 0x4E8A3A) for (x, y) in [(3, 18), (4, 18), (4, 19)]]),
                   extra=thorn_extra)),
    ("plague", dict(skin=0x6E8F38, dark=0x3E5220, plate=0x3E5220, horn=0xC8BC98, eye=0xC8FF60, socket=0x1E2A10,
                    tex=boils, noPlates=True, loin=robe(0x5A4A2E, trim=0x3A2E1A, rag=True),
                    face=lambda g, P, M2, c: (
                        [M2(x, y, 0xC09A48 if d < 4.9 else 0x6A5020)
                         for x in range(3, 15) for y in range(10, 19)
                         for d in [math.hypot(x - 8.5, y - 14)] if 4.2 < d < 5.6]
                        + [P(x, 10, 0x4A3A20) for x in range(9, 21)]
                        + [P(23 + i, 20 + (i % 2), 0x2A1A10) for i in range(4)]
                        + [P(6, 27, 0xB8E050), P(6, 28, 0x9AC040)]),
                    extra=plague_extra)),
    ("necro", dict(skin=0xE6DECB, dark=0x2A1E44, plate=0x3A2A5C, horn=0x1A1426, eye=0xC4A8FF, socket=0x0A0614,
                   skull=True, robe=0x2A1E44, trimC=0x9B7BFF, noPlates=True, claw=0xE6DECB, torsoP=chest_ribs,
                   face=lambda g, P, M2, c: [P(x, y, 0x8A8070) for (x, y) in
                                             [(9, 1), (10, 2), (10, 3), (11, 4), (12, 5), (19, 3), (20, 4), (21, 4)]],
                   extra=necro_extra)),
]


# ---------------------------------------------------------------- packing, painting, writing

FACES = ("py", "ny", "nx", "pz", "px", "nz")


def regions(u, v, w, h, d):
    """Where each face of a box lands in Minecraft's box layout, in model units (x, y, width, height)."""
    return {"py": (u + d, v, w, d), "ny": (u + d + w, v, w, d), "nx": (u, v + d, d, h), "pz": (u + d, v + d, w, h),
            "px": (u + d + w, v + d, d, h), "nz": (u + 2 * d + w, v + d, w, h)}


def pack(cubes):
    order = sorted(range(len(cubes)), key=lambda i: -(cubes[i]["size"][2] + cubes[i]["size"][1]))
    x = y = row = 0
    for i in order:
        w, h, d = cubes[i]["size"]
        nw, nh = math.ceil(2 * (d + w)), math.ceil(d + h)
        if x + nw > TW:
            x, y, row = 0, y + row, 0
        cubes[i]["uv"] = (x, y)
        x += nw
        row = max(row, nh)
    th = y + row
    return ((th + 15) // 16) * 16


def paint(m):
    th = pack(m.cubes)
    base = Image.new("RGBA", (TW * K, th * K), (0, 0, 0, 0))
    glow = Image.new("RGBA", (TW * K, th * K), (0, 0, 0, 0))
    B, G = base.load(), glow.load()
    for n, c in enumerate(m.cubes):
        w, h, d = c["size"]
        u, v = c["uv"]
        for f, (fx, fy, fw, fh) in regions(u, v, w, h, d).items():
            g = Grid(round(fw * K), round(fh * K))
            rnd = random.Random(zlib.crc32(('%s/%d/%s' % (m.name, n, f)).encode()))
            c["paint"](g, f, rnd.random)
            ox, oy = round(fx * K), round(fy * K)
            for yy in range(g.H):
                for xx in range(g.W):
                    col = g.d[yy][xx]
                    if col is not None:
                        B[ox + xx, oy + yy] = rgb(col) + (255,)
                    gc = g.g[yy][xx]
                    if gc is not None:
                        G[ox + xx, oy + yy] = rgb(gc) + (255,)
    os.makedirs(TEX_DIR, exist_ok=True)
    base.save(os.path.join(TEX_DIR, m.name + ".png"))
    glow.save(os.path.join(TEX_DIR, m.name + "_glow.png"))
    return th


def mc(p):
    """Up coordinates (y up from the feet, +z front) to model space (y down from 24, front toward -z)."""
    return (p[0], 24 - p[1], -p[2])


def f(v):
    s = ("%.4f" % v).rstrip("0").rstrip(".")
    return (s if s not in ("-0", "") else "0") + "F"


def java(models, heights):
    out = ["package com.arcaneguilds.world.tartaros.client;", "",
           "import net.minecraft.client.model.geom.PartPose;",
           "import net.minecraft.client.model.geom.builders.CubeListBuilder;",
           "import net.minecraft.client.model.geom.builders.LayerDefinition;",
           "import net.minecraft.client.model.geom.builders.MeshDefinition;",
           "import net.minecraft.client.model.geom.builders.PartDefinition;", "",
           "/**",
           " * Tartaros T1.4, blocky pass: the gate demons' boxes. Generated by tools/art/tartaros/make_demon_models.py",
           " * together with their textures (textures/entity/demon); change the script and run it again, never this file.",
           " */",
           "final class DemonShapes {",
           "    private DemonShapes() {}", "",
           "    /** The model of each kind, in GateBossRules order. */",
           "    static LayerDefinition layer(int kind) {",
           "        return switch (kind) {"]
    for k, m in enumerate(models):
        out.append("            case %d -> %s();" % (k, m.name))
        if k == len(models) - 1:
            out[-1] = "            default -> %s();" % m.name
    out += ["        };", "    }", "", "    /** Each kind's texture name. */",
            "    static final String[] NAMES = {%s};" % ", ".join('"%s"' % m.name for m in models), ""]
    for m, th in zip(models, heights):
        out.append("    private static LayerDefinition %s() {" % m.name)
        out.append("        MeshDefinition mesh = new MeshDefinition();")
        out.append("        PartDefinition root = mesh.getRoot();")
        piv = {"root": (0, 0, 0)}
        for (name, parent, pivot) in m.bones:
            p = mc(pivot)
            piv[name] = p
            pp = piv[parent]
            out.append('        PartDefinition %s = %s.addOrReplaceChild("%s", CubeListBuilder.create(), PartPose.offset(%s, %s, %s));'
                       % (name, parent, name, f(p[0] - pp[0]), f(p[1] - pp[1]), f(p[2] - pp[2])))
        for n, c in enumerate(m.cubes):
            w, h, d = c["size"]
            p = mc(c["centre"])
            bp = piv[c["bone"]]
            rx, ry, rz = c["rot"]
            out.append('        %s.addOrReplaceChild("c%d", CubeListBuilder.create().texOffs(%d, %d).addBox(%s, %s, %s, %s, %s, %s), '
                       'PartPose.offsetAndRotation(%s, %s, %s, %s, %s, %s));'
                       % (c["bone"], n, c["uv"][0], c["uv"][1], f(-w / 2), f(-h / 2), f(-d / 2), f(w), f(h), f(d),
                          f(p[0] - bp[0]), f(p[1] - bp[1]), f(p[2] - bp[2]), f(rx), f(-ry), f(-rz)))
        out.append("        return LayerDefinition.create(mesh, %d, %d);" % (TW, th))
        out.append("    }")
        out.append("")
    out[-1] = "}"
    with open(JAVA, "w") as fh:
        fh.write("\n".join(out) + "\n")


def main():
    models, heights = [], []
    for name, spec in DEMONS:
        m = build(name, spec)
        heights.append(paint(m))
        models.append(m)
        print("%-7s %3d boxes, texture %dx%d" % (name, len(m.cubes), TW * K, heights[-1] * K))
    os.makedirs(os.path.dirname(JAVA), exist_ok=True)
    java(models, heights)


if __name__ == "__main__":
    main()
