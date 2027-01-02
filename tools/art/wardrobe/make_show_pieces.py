#!/usr/bin/env python3
"""Art for the show pieces: wearable items from Fairy Tail, each with its own effect (ShowPieces.java).

Writes the textures, the icons, the cube tables (ShowPieceModels.java) and the lang keys. Every pixel is drawn here:
the pieces follow what the show's items are described as, with our own shapes, and no picture is copied.

Run from anywhere: python3 tools/art/wardrobe/make_show_pieces.py
"""
from __future__ import annotations

import json
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / "common/src/main/resources/assets/arcaneguilds"
JAVA = ROOT / "common/src/main/java/com/arcaneguilds/magic/client/ShowPieceModels.java"
LANG = ASSETS / "lang/en_us.json"
SIZE = 128
INK = (24, 21, 30)

HEAD, BODY, RARM, LARM, RLEG, LLEG, SWING, BACK = range(8)


def rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def mul(c, k):
    return tuple(max(0, min(255, round(v * k))) for v in c)


def mix(a, b, t):
    return tuple(round(x * (1 - t) + y * t) for x, y in zip(a, b))


def noise(x, y, s=0):
    n = (x * 374761393 + y * 668265263 + s * 974711) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 255) / 255


# ---- Paints: (face, x, y, w, h) -> colour, or None for a hole -------------------------------------------------

def cloth(base, fold=.12, trim=None, rows=0, edge=True):
    base = rgb(base)
    trim = rgb(trim) if trim else None

    def paint(face, x, y, w, h):
        c = mul(base, 1 + (fold if x % 4 == 1 else -fold if x % 4 == 3 else 0))
        if trim and rows and y >= h - rows and face not in ("top", "bottom"):
            c = trim if y != h - rows else mul(trim, .7)
        return c
    paint.edge = edge
    return paint


def torn(base, patch=None, depth=5, seed=0, trim=None):
    """Cloth whose hem hangs in rags, with a few stitched patches."""
    inner = cloth(base)
    patchc = rgb(patch) if patch else None

    def paint(face, x, y, w, h):
        if face not in ("top", "bottom"):
            cut = int(noise(x // 2, len(face), seed) * depth) + (1 if x % 2 else 0)
            if y >= h - cut:
                return None
            if y >= h - cut - 1:
                return mul(rgb(base), .5)
            if noise(x, y, seed + 9) > .985 and y > h // 2:
                return None
        if patchc and face == "back" and w >= 8 and 2 <= x <= 5 and h // 2 <= y <= h // 2 + 3:
            return mul(patchc, .6) if x in (2, 5) or y in (h // 2, h // 2 + 3) else patchc
        if trim and y == 0:
            return rgb(trim)
        return inner(face, x, y, w, h)
    paint.edge = False
    return paint


def scales(base, line):
    base, line = rgb(base), rgb(line)

    def paint(face, x, y, w, h):
        if (x + (2 if y // 2 % 2 else 0)) % 4 == 0 or (y % 2 == 1 and (x + (2 if y // 2 % 2 else 0)) % 4 in (1, 3)):
            return line
        return base
    paint.edge = False
    return paint


def fur(base):
    base = rgb(base)

    def paint(face, x, y, w, h):
        n = noise(x, y, 3)
        if face not in ("top", "bottom") and y == h - 1 and n > .55:
            return None
        return mul(base, .78 + .4 * n)
    paint.edge = False
    return paint


def solid(base, shine=True):
    base = rgb(base)

    def paint(face, x, y, w, h):
        return mul(base, 1.3) if shine and x == min(1, w - 1) and y == min(1, h - 1) and w > 2 else base
    paint.edge = True
    return paint


def flat(base):
    base = rgb(base)

    def paint(face, x, y, w, h):
        return base
    paint.edge = False
    return paint


def camo(a, b, c):
    cs = [rgb(a), rgb(b), rgb(c)]

    def paint(face, x, y, w, h):
        n = noise(x // 2, y // 2, len(face))
        return cs[0] if n < .45 else cs[1] if n < .75 else cs[2]
    paint.edge = False
    return paint


def rows(*lines, on=("front",), rest=None, **key):
    """Pixels by hand for the faces in ``on``; ``.`` is a hole, and ``rest`` paints the other faces."""
    pal = {k: rgb(v) for k, v in key.items()}

    def paint(face, x, y, w, h):
        if face in on:
            ch = lines[min(y, len(lines) - 1)]
            ch = ch[min(x, len(ch) - 1)]
            return None if ch == "." else pal[ch]
        return rest(face, x, y, w, h) if rest else None
    paint.edge = False
    return paint


def robe():
    """Zeref's robe: black, gold down the opening, with the white toga slung from the left shoulder."""
    black, gold, white = rgb("#26232e"), rgb("#d2a743"), rgb("#efeae0")

    def paint(face, x, y, w, h):
        if face in ("front", "back"):
            d = (x if face == "front" else w - 1 - x) + y * .8
            if 5.5 <= d <= 10.5:
                return mul(white, .86) if int(d) % 3 == 0 else white
            if x in (w // 2 - 1, w // 2) and face == "front":
                return gold
        if y == 0 and face not in ("top", "bottom"):
            return gold
        return mul(black, 1.12 if x % 3 == 1 else 1)
    paint.edge = True
    return paint


def frog(belly=False, seed=0):
    pink, spot, tan = rgb("#f29bb6"), rgb("#3a2a35"), rgb("#f7e3cf")

    def paint(face, x, y, w, h):
        if belly and face == "front" and 1 <= x <= w - 2 and 3 <= y <= h - 2:
            return tan
        if face != "bottom" and noise(x // 2, y // 2, seed + len(face)) > .86:
            return spot
        return mul(pink, 1.06 if y % 5 == 0 else 1)
    paint.edge = True
    return paint


def frog_hood():
    skin = frog(seed=5)
    lip = rgb("#c96a8a")

    def paint(face, x, y, w, h):
        if face == "front" and 1 <= x <= w - 2 and 3 <= y:
            return lip if y == 3 else None  # the wearer's own face looks out of the frog's mouth
        return skin(face, x, y, w, h)
    paint.edge = True
    return paint


def pumpkin():
    o, d, glow = rgb("#ee8a2a"), rgb("#b85a18"), rgb("#ffe27a")
    face_rows = [
        "............", "............", ".##......##.", "####....####", "####....####", ".##..##..##.",
        "............", "#..........#", "##.##..##.##", ".##########.", "...##..##...", "............"]

    def paint(face, x, y, w, h):
        if face == "front":
            ch = face_rows[min(y, 11)][min(x, 11)]
            if ch == "#":
                return glow if (x + y) % 5 else mul(glow, 1.1)
        return d if x % 4 == 3 else mul(o, 1.1) if x % 4 == 1 else o
    paint.edge = True
    return paint


# ---- The pieces: (part, x, y, z, w, h, d, inflate, paint) -----------------------------------------------------

STEEL, GOLD, SILVER = "#9aa0ac", "#e8bd45", "#d5dbe6"


def natsu():
    dark = "#3b3440"
    scarf = scales("#f4efe4", "#b9b2a6")
    return [
        (BODY, -6, -1, -3, 12, 4, 6, .55, torn(dark, depth=2, seed=4)),
        (RARM, -3, -2, -2, 4, 9, 4, .62, torn(dark, depth=5, seed=1)),
        (LARM, -1, -2, -2, 4, 9, 4, .62, torn(dark, depth=5, seed=2)),
        (BODY, -5, 2, -3, 3, 12, 1, .2, torn(dark, depth=6, seed=6)),
        (BODY, 2, 2, -3, 3, 13, 1, .2, torn(dark, depth=6, seed=7)),
        (SWING, -6, 0, 0, 12, 21, 1, .3, torn(dark, "#6d5a4b", 9, 3)),
        (BODY, -4, -2, -3, 8, 3, 6, .75, scarf),
        (SWING, 1, 0, 1, 3, 12, 1, .15, scarf),
        (BODY, -4, 0, -4, 3, 7, 1, .1, scarf),
    ]


def laxus_coat():
    brown, trim = "#5b3f2c", fur("#c9a878")
    return [
        (BODY, -7, -2, -3, 14, 4, 6, .7, trim),
        (SWING, -6, 1, 0, 12, 20, 1, .5, cloth(brown, trim="#46301f", rows=2)),
        (SWING, -9, 1, 0, 3, 14, 3, .25, cloth(brown)),
        (SWING, 6, 1, 0, 3, 14, 3, .25, cloth(brown)),
        (SWING, -9, 14, 0, 3, 3, 3, .6, trim),
        (SWING, 6, 14, 0, 3, 3, 3, .6, trim),
        (BODY, -6, 1, -3, 3, 10, 1, .25, cloth(brown)),
        (BODY, 3, 1, -3, 3, 10, 1, .25, cloth(brown)),
    ]


def gildarts():
    dark, plate = "#322f36", solid(STEEL)
    return [
        (BODY, -5, -4, -3, 10, 4, 6, .35, rows("aaa....aaa", "aaa....aaa", "aaaa..aaaa", "aaaaaaaaaa", a="#413d47",
                                                rest=cloth("#413d47"))),
        (BODY, -6, -1, -3, 12, 4, 6, .5, torn(dark, depth=2, seed=12)),
        (RARM, -4, -3, -3, 5, 3, 6, .3, plate),
        (LARM, -1, -3, -3, 5, 3, 6, .3, plate),
        (RARM, -4, 0, -2, 4, 2, 4, .6, solid("#737985")),
        (LARM, 0, 0, -2, 4, 2, 4, .6, solid("#737985")),
        (SWING, -7, 0, 0, 14, 22, 1, .3, torn(dark, "#4c4550", 10, 13)),
        (BODY, -5, 2, -3, 2, 13, 1, .25, torn(dark, depth=6, seed=14)),
        (BODY, 3, 2, -3, 2, 14, 1, .25, torn(dark, depth=6, seed=15)),
        (BODY, -4, 9, -2, 8, 2, 4, .5, rows("bbbggbbb", "bbbggbbb", b="#5f422c", g=GOLD, rest=cloth("#5f422c"))),
    ]


def mystogan():
    blue = "#27355c"
    pieces = [
        (HEAD, -4, -4, -4, 8, 4, 8, .45, camo("#5e7a4c", "#43593a", "#87a06a")),
        (HEAD, -4, -9, -4, 8, 4, 8, .55, cloth("#24304f")),
        (HEAD, -3, -7, -5, 6, 2, 1, .2, solid(SILVER)),
        (HEAD, -1, -7, 4, 2, 7, 1, .15, cloth("#24304f")),
        (BODY, -6, -1, -3, 12, 4, 6, .55, cloth(blue, trim="#1b2542", rows=1)),
        (SWING, -6, 0, 0, 12, 20, 1, .35, cloth(blue, trim="#1b2542", rows=2)),
        (RARM, -3, -2, -2, 4, 7, 4, .5, cloth(blue)),
        (LARM, -1, -2, -2, 4, 7, 4, .5, cloth(blue)),
        (RARM, -3, 6, -2, 4, 4, 4, .28, rows("wwww", "vvvv", w="#e9e3d4", v="#c5bda9", on=("front", "back", "left", "right"),
                                              rest=flat("#e9e3d4"))),
        (LARM, -1, 6, -2, 4, 4, 4, .28, rows("wwww", "vvvv", w="#e9e3d4", v="#c5bda9", on=("front", "back", "left", "right"),
                                              rest=flat("#e9e3d4"))),
    ]
    for i, (x, top, col) in enumerate([(-5, -9, "#7e5a3a"), (-3, -11, "#8e4038"), (-1, -12, "#5b6f8e"), (1, -11, "#8a6d3c"),
                                       (3, -9, "#4c6b58")]):
        pieces.append((BACK, x, top, 0, 1, 24, 1, .12, solid(col, False)))
        pieces.append((BACK, x, top - 2, 0, 1, 2, 1, .55, solid([GOLD, SILVER, "#7fd0e8", "#d77a4a", "#b78fe0"][i])))
    return pieces


def zeref():
    black, gold, toga = "#26232e", "#d2a743", cloth("#efeae0", .1)
    hem = cloth(black, trim=gold, rows=1)
    return [
        (BODY, -4, 0, -2, 8, 12, 4, .5, robe()),
        (BODY, -4, -2, -2, 8, 2, 4, .55, cloth(black, trim=gold, rows=1)),
        (BODY, 0, -2, -3, 6, 4, 6, .5, toga),
        (RARM, -3, -2, -2, 4, 7, 4, .4, cloth(black)),
        (LARM, -1, -2, -2, 4, 7, 4, .4, cloth(black)),
        (RARM, -4, 5, -3, 5, 4, 6, .2, hem),
        (LARM, -1, 5, -3, 5, 4, 6, .2, hem),
        (RLEG, -2, -1, -2, 4, 12, 4, .6, hem),
        (LLEG, -2, -1, -2, 4, 12, 4, .6, hem),
        (LLEG, -2, -1, -3, 4, 9, 1, .5, toga),
        (SWING, -3, 0, 0, 7, 19, 1, .3, toga),
        (BODY, -1, 2, -4, 2, 2, 1, .1, solid(gold)),
    ]


def frosch():
    p = frog
    return [
        (HEAD, -4, -8, -4, 8, 8, 8, .8, frog_hood()),
        (HEAD, -4, -12, -3, 3, 3, 3, .3, frog(seed=8)),
        (HEAD, 1, -12, -3, 3, 3, 3, .3, frog(seed=9)),
        (HEAD, -3, -11, -4, 1, 1, 1, .4, solid("#221c26")),
        (HEAD, 2, -11, -4, 1, 1, 1, .4, solid("#221c26")),
        (BODY, -4, 0, -2, 8, 12, 4, .6, p(True, 1)),
        (RARM, -3, -2, -2, 4, 10, 4, .45, p(seed=2)),
        (LARM, -1, -2, -2, 4, 10, 4, .45, p(seed=3)),
        (RARM, -4, 8, -3, 5, 2, 6, .1, solid("#f7b3c8")),
        (LARM, -1, 8, -3, 5, 2, 6, .1, solid("#f7b3c8")),
        (RLEG, -2, 0, -2, 4, 11, 4, .4, p(seed=4)),
        (LLEG, -2, 0, -2, 4, 11, 4, .4, p(seed=6)),
        (RLEG, -3, 10, -5, 5, 2, 7, .1, solid("#f7b3c8")),
        (LLEG, -2, 10, -5, 5, 2, 7, .1, solid("#f7b3c8")),
    ]


def sound_pod():
    dark, spike = solid("#34323c"), solid("#c9ced8")
    return [
        (HEAD, -6, -6, -2, 2, 4, 4, .1, dark), (HEAD, 4, -6, -2, 2, 4, 4, .1, dark),
        (HEAD, -7, -5, -1, 1, 2, 2, .15, spike), (HEAD, 6, -5, -1, 1, 2, 2, .15, spike),
        (HEAD, -10, -5, -1, 3, 1, 1, .2, spike), (HEAD, 7, -5, -1, 3, 1, 1, .2, spike),
        (BODY, 3, 0, -3, 1, 10, 1, -.32, flat("#1e1c24")),
        (BODY, 2, 9, -4, 3, 3, 1, .2, rows("ddd", "dgd", "ddd", d="#34323c", g="#f0c840", rest=solid("#34323c"))),
    ]


def gale_glasses():
    o = "#e2712e"
    front = rows("oooooooo", "o..oo..o", ".oo..oo.", o=o)
    return [
        (HEAD, -4, -5, -5, 8, 3, 1, .1, front),
        (HEAD, -5, -5, -4, 1, 1, 5, -.1, solid(o)), (HEAD, 4, -5, -4, 1, 1, 5, -.1, solid(o)),
        (HEAD, -7, -7, -4, 2, 2, 1, 0, solid("#ffffff")), (HEAD, 5, -7, -4, 2, 2, 1, 0, solid("#ffffff")),
        (HEAD, -6, -6, -4, 2, 2, 1, .1, solid("#f2f6ff")), (HEAD, 4, -6, -4, 2, 2, 1, .1, solid("#f2f6ff")),
    ]


def mavis_wings():
    w, pieces = solid("#fffdf4"), []
    for s in (-1, 1):
        def at(x, width):
            return x if s > 0 else -x - width
        pieces += [
            (HEAD, at(4, 1), -5, -1, 1, 3, 3, .2, w),
            (HEAD, at(5, 1), -7, 1, 1, 3, 4, .1, w),
            (HEAD, at(6, 1), -9, 3, 1, 3, 4, 0, solid("#f4ecd2")),
            (HEAD, at(5, 1), -4, 1, 1, 1, 3, .1, solid("#f4ecd2")),
            (HEAD, at(4, 1), -2, -1, 1, 1, 1, .1, solid(GOLD)),
        ]
    return pieces


def happy_bundle():
    g = cloth("#4f9c4a", .1)
    return [
        (BODY, -4, 1, 2, 8, 8, 5, .3, g),
        (BODY, -5, 3, 3, 10, 5, 3, .2, g),
        (BODY, -4, -1, -3, 8, 2, 6, .4, g),
        (BODY, -1, 0, -4, 2, 2, 1, .3, solid("#3d7f39")),
        (BODY, -3, 1, -4, 2, 3, 1, 0, g), (BODY, 1, 1, -4, 2, 3, 1, 0, g),
        (BODY, 0, -3, 4, 2, 4, 1, .1, solid("#5aa9e0")),
        (BODY, -1, -5, 4, 4, 2, 1, .1, rows("bb.bb", ".bbb.", b="#3f86c4", on=("front", "back"), rest=flat("#3f86c4"))),
    ]


def rain_doll():
    white = solid("#fbfaf5")
    return [
        (BODY, -6, -1, -3, 12, 3, 6, .5, cloth("#23305c")),
        (BODY, -6, 2, -3, 12, 1, 6, .6, fur("#efe3c6")),
        (BODY, -2, 2, -6, 3, 3, 3, .1, rows("www", "kwk", "www", w="#fbfaf5", k="#25222c", rest=white)),
        (BODY, -2, 5, -6, 3, 1, 3, -.1, solid("#d8516a")),
        (BODY, -3, 6, -6, 5, 3, 3, 0, torn("#f4f2ea", depth=2, seed=21)),
    ]


def loke_shades():
    f = "#2e3240"
    return [
        (HEAD, -4, -5, -5, 8, 3, 1, .22, rows("ffffffff", "faAffaAf", "faaffaaf", f=f, a="#3d8fe0", A="#a9dcff")),
        (HEAD, -5, -5, -4, 1, 1, 5, -.2, solid(f)), (HEAD, 4, -5, -4, 1, 1, 5, -.2, solid(f)),
    ]


def key_ring():
    def key(col):
        return rows("ccc", "c.c", "ccc", ".c.", ".cc", ".c.", ".cc", c=col, on=("left", "right", "front", "back"), rest=flat(col))
    return [
        (BODY, -4, 9, -2, 8, 2, 4, .4, rows("bbbssbbb", "bbbssbbb", b="#6a4630", s=SILVER, rest=cloth("#6a4630"))),
        (BODY, -6, 9, -2, 1, 3, 3, 0, rows("ggg", "g.g", "ggg", g=GOLD, on=("left", "right"), rest=flat(GOLD))),
        (BODY, -6, 12, -3, 1, 7, 3, -.05, key(GOLD)),
        (BODY, -7, 12, -1, 1, 7, 3, -.05, key(SILVER)),
        (BODY, -6, 12, 1, 1, 7, 3, -.05, key("#f3cf66")),
    ]


def gray_necklace():
    return [
        (BODY, -4, 0, -3, 8, 5, 1, -.2, rows("s......s", "s......s", ".s....s.", "..s..s..", "...ss...", s="#c3c9d6")),
        (BODY, -1, 4, -4, 2, 5, 1, -.1, solid(SILVER)),
        (BODY, -2, 5, -4, 4, 1, 1, .05, solid(SILVER)),
        (BODY, -1, 5, -4, 1, 1, 1, .25, solid("#4aa8ee")),
    ]


def mato_head():
    hat = cloth("#2f7a45", .08)
    return [
        (HEAD, -6, -10, -6, 12, 11, 12, -.2, pumpkin()),
        (HEAD, -7, -11, -7, 14, 1, 14, 0, cloth("#27683a", .08)),
        (HEAD, -4, -15, -4, 8, 4, 8, .2, rows("gggggggg", "gggggggg", "yyyyyyyy", "yyyyyyyy", g="#2f7a45", y="#e8bd45",
                                              on=("front", "back", "left", "right"), rest=hat)),
        (HEAD, -3, -19, -2, 5, 4, 5, .1, hat),
        (HEAD, -2, -22, 0, 3, 3, 3, 0, hat),
        (HEAD, -1, -23, 2, 2, 2, 2, .2, solid("#f6e27a")),
    ]


def master_coat():
    """The coat of a Guild Master: white, open in front, gold hem and shoulders, a thick fur collar."""
    white, gold = "#f1ece0", solid(GOLD)
    trimmed = cloth(white, .06, trim=GOLD, rows=2)
    front = rows(*["wwg"] * 11, "ggg", w=white, g=GOLD, rest=cloth(white, .06))
    front2 = rows(*["gww"] * 11, "ggg", w=white, g=GOLD, rest=cloth(white, .06))
    return [
        (BODY, -6, -2, -3, 12, 3, 6, .75, fur("#fbf8f0")),
        (SWING, -6, 0, 0, 12, 21, 1, .5, rows(
            *["wwwwwwwwwwww"] * 5, "wwwwwggwwwww", "wwwwggggwwww", "wwwggwwggwww", "wwggwwwwggww", "wwwggwwggwww",
            "wwwwggggwwww", "wwwwwggwwwww", *["wwwwwwwwwwww"] * 6, "gggggggggggg", "wwwwwwwwwwww", "gggggggggggg",
            on=("front", "back"), w=white, g=GOLD, rest=trimmed)),
        (BODY, -6, 1, -3, 3, 12, 1, .3, front),
        (BODY, 3, 1, -3, 3, 12, 1, .3, front2),
        (RARM, -4, -3, -3, 5, 2, 6, .35, gold),
        (LARM, -1, -3, -3, 5, 2, 6, .35, gold),
        (RARM, -4, -1, -3, 5, 1, 6, .2, rows("g.g.g.", "g.g.g.", g=GOLD, on=("front", "back", "left", "right"))),
        (LARM, -1, -1, -3, 5, 1, 6, .2, rows("g.g.g.", "g.g.g.", g=GOLD, on=("front", "back", "left", "right"))),
        (BODY, -2, 0, -4, 4, 1, 1, .1, gold),
    ]


def master_crown():
    """A light golden circlet with five points and a ruby."""
    band = ("front", "back", "left", "right")
    return [
        (HEAD, -4, -9, -4, 8, 2, 8, .7, rows("dggggggd", "gddddddg", g=GOLD, d="#b98a24", on=band)),
        (HEAD, -4, -12, -4, 8, 3, 8, .7, rows("g..gg..g", "gg.gg.gg", "gggggggg", g=GOLD, on=band)),
        (HEAD, -1, -10, -6, 2, 2, 1, .1, solid("#d8344a")),
    ]


# ---- Looks that grow with their wearer (GrowingLooks.java), stage 1 to 5 --------------------------------------

def burnt(base, depth, seed, patch=None):
    """Torn cloth whose hem still glows."""
    rag = torn(base, patch, depth, seed)
    hot = [rgb("#ffe08a"), rgb("#ff9a3c"), rgb("#d8432c"), rgb("#6e2230")]

    def paint(face, x, y, w, h):
        c = rag(face, x, y, w, h)
        if c is None or face in ("top", "bottom"):
            return c
        for i in range(4):
            if rag(face, x, y + i + 1, w, h) is None or y + i + 1 >= h:
                return hot[i]
        return mul(c, .8) if noise(x, y, seed + 5) > .8 else c
    paint.edge = False
    return paint


def battle_cloak(stage):
    base = ["#8c4038", "#81382f", "#702f2c", "#5c2628", "#452026"][stage - 1]
    hem = (lambda depth, seed, patch=None: burnt(base, depth, seed, patch)) if stage >= 4 else (lambda depth, seed, patch=None: torn(base, patch, depth, seed)) if stage > 1 \
        else (lambda depth, seed, patch=None: cloth(base, trim="#d9b45c", rows=2))
    long = [16, 18, 20, 21, 22][stage - 1]
    out = [
        (BODY, -6, -1, -3, 12, 4, 6, .5, cloth(base) if stage < 3 else torn(base, depth=2, seed=31)),
        (SWING, -6, 0, 0, 12, long, 1, .3, hem([0, 4, 7, 9, 11][stage - 1], 33, "#b58a5a" if stage > 1 else None)),
        (BODY, -2, 0, -4, 4, 2, 1, .1, solid(GOLD if stage < 5 else "#f2efe2")),
    ]
    if stage >= 2:
        out += [(BODY, -5, 2, -3, 2, 9 + stage, 1, .2, hem(4, 35)), (BODY, 3, 2, -3, 2, 8 + stage, 1, .2, hem(5, 36))]
    if stage >= 3:                                                  # a trophy on the shoulder: plate, then bone
        out += [(LARM, -1, -3, -3, 5, 3, 6, .35, solid(STEEL)), (LARM, 1, -6, -1, 2, 3, 2, .1, solid("#efe4cc"))]
    if stage >= 4:
        out += [(RARM, -4, -3, -3, 5, 3, 6, .35, solid("#4c4650")), (RARM, -3, -6, -1, 2, 3, 2, .1, solid("#efe4cc"))]
    if stage >= 5:
        out += [(LARM, 3, -5, -1, 2, 2, 2, .1, solid("#efe4cc")), (RARM, -5, -5, -1, 2, 2, 2, .1, solid("#efe4cc")),
                (SWING, -9, 1, 0, 3, 15, 1, .25, burnt(base, 9, 41)), (SWING, 6, 1, 0, 3, 14, 1, .25, burnt(base, 9, 42))]
    return out


def scale_scarf(stage):
    """A knitted scarf with one broad band of scales for each great foe, and a trophy of its own on top of some: every
    band has one colour and overlapping rows, so they read as hides sewn on and not as confetti."""
    wool = rgb("#e9dcc4")
    hides = [rgb(c) for c in ("#a83a32", "#3c6ea6", "#3f8a58", "#b98a34", "#6a4c9c")][:stage]

    def band(skip):
        """Bands five high from the lower end up: four of hide, one of wool with a seam."""
        def paint(face, x, y, w, h):
            up = h - 1 - y
            n, at = up // 5, up % 5
            if at == 4 or n >= len(hides) or face in ("top", "bottom"):
                return mul(wool, .82 if (x + y) % 3 == 0 else .95 if y % 2 else 1)
            c = hides[(n + skip) % len(hides)]
            tip = (x + (up // 2 % 2) * 1) % 2 == 0                 # each scale: a light top, a dark tip between its neighbours
            return mul(c, .66) if up % 2 == 0 and tip else mul(c, 1.16) if up % 2 and tip else c
        paint.edge = False
        return paint

    def collar(face, x, y, w, h):
        if y == 1 and stage >= 2 and x % 4 < 3 and x // 4 < stage:
            return hides[x // 4 % len(hides)]
        return mul(wool, .84 if y == h - 1 else .95 if x % 2 else 1)
    collar.edge = False
    long = [6, 9, 12, 15, 18][stage - 1]
    out = [(BODY, -5, -1, -4, 10, 3, 8, .5 + .08 * stage, collar), (SWING, 0, 1, 2, 4, long, 1, .2, band(0))]
    if stage >= 3:
        out += [(SWING, -5, 1, 2, 4, long - 4, 1, .2, band(1))]
    if stage >= 2:                                                  # a claw on a cord
        out += [(BODY, -4, 2, -5, 4, 3 + stage, 1, .2, band(0)), (BODY, 2, 2, -5, 1, 3, 1, .1, solid("#efe4cc"))]
    if stage >= 3:                                                  # a blue feather at the longer end
        out += [(SWING, 3, long - 4, 3, 1, 6, 1, .05, rows("b", "b", "b", "b", "b", "w", b="#5aa9e0", w="#f4f8ff", on=("front", "back", "left", "right"), rest=flat("#5aa9e0")))]
    if stage >= 4:                                                  # two fangs in gold hold it shut
        out += [(BODY, 1, 1, -6, 1, 4, 1, .1, solid("#efe4cc")), (BODY, 3, 1, -6, 1, 4, 1, .1, solid("#efe4cc")), (BODY, 1, 0, -6, 3, 1, 1, .25, solid(GOLD))]
    if stage >= 5:                                                  # a horn on the shoulder, and one row of spines
        out += [(BODY, 5, -3, -2, 2, 3, 2, .1, solid("#4c4650")), (BODY, 6, -5, -2, 1, 2, 1, .1, solid("#efe4cc"))]
        out += [(SWING, 1, 3 + 5 * i, 3, 2, 2, 1, .05, solid("#efe4cc")) for i in range(3)]
    return out


def courier_hat(stage):
    felt, band = "#7a5a3c", ["#4d3826", "#a03a34", "#a03a34", "#2f5fa0", "#2f5fa0"][stage - 1]
    out = [(HEAD, -6, -8, -6, 12, 1, 12, .1, cloth(felt, .05)), (HEAD, -4, -12, -4, 8, 4, 8, .3, cloth(felt, .06)), (HEAD, -4, -9, -4, 8, 1, 8, .5, solid(band, False))]
    pins = [((-3, -10, -5), GOLD), ((1, -10, -5), "#5aa9e0"), ((-1, -11, -5), "#d8374f"), ((3, -11, -5), "#6cb84a"), ((-4, -12, -5), "#c9a0dc")]
    out += [(HEAD, *at, 1, 1, 1, .15, solid(c)) for at, c in pins[:stage]]
    if stage >= 2:
        out += [(HEAD, 4, -14, -1, 1, 5, 2, .05, rows("a.", "aa", "aa", "aa", ".a", a="#f4efe4", on=("left", "right"), rest=flat("#f4efe4")))]
    if stage >= 3:
        out += [(HEAD, 5, -10, -2, 1, 2, 2, .1, solid("#fff8e4")), (HEAD, -5, -10, 0, 1, 1, 1, .2, solid(GOLD)), (HEAD, -5, -11, -2, 1, 1, 1, .2, solid("#e86ea0"))]
    if stage >= 4:
        out += [(HEAD, 4, -17, 0, 1, 8, 2, .05, rows("a.", "aa", "aa", "aa", "aa", "aa", ".a", ".a", a="#d8374f", on=("left", "right"), rest=flat("#d8374f"))),
                (HEAD, -4, -13, -4, 8, 1, 8, .1, cloth("#6b4d32", .05))]
    if stage >= 5:                                                  # a golden letter on the front, and gold round the brim
        out += [(HEAD, -2, -13, -6, 4, 3, 1, .1, rows("gwwg", "wggw", "wwww", g="#c8433a", w="#fff8e4", rest=flat("#e8dcc0"))), (HEAD, -6, -8, -6, 12, 1, 12, .35, rows(
            *["gggggggggggg"], g=GOLD, on=("front", "back", "left", "right"), rest=lambda *a: None))]
    return out


# id: (title, how to get it, what it does, model by stage)
GROWING = {
    "cape_battle_cloak": ("Battle-Worn Cloak", "Beat a boss. It grows with every boss you beat",
                          "Every boss leaves a mark on it, until its hem never stops burning", battle_cloak),
    "acc_scale_scarf": ("Scarf of Broken Scales", "Break a part off a boss in a rematch. It grows with every part you break",
                        "Whatever you break off a boss is sewn on, scale by scale", scale_scarf),
    "acc_courier_hat": ("Courier's Hat", "Finish 5 quests. It grows with every quest you finish",
                        "Grateful people keep pinning things to it", courier_hat),
}
STAGES = 5


# id: (title, how to get it, what it does, model, icon rows/palette)
HINT = "Found in the Cosmetic Trunk"

PIECES = {
    "cape_natsu_cloak": ("Wanderer's Torn Cloak", HINT,
                         "Embers rise from the rags, your steps leave flames and snow turns to steam", natsu),
    "cape_laxus_coat": ("Storm Coat", HINT,
                        "Sparks crawl over the fur, and you land like a thunderclap", laxus_coat),
    "cape_gildarts_cloak": ("Faultline Cloak", HINT,
                            "The ground seems to crack into squares wherever you walk or land", gildarts),
    "cape_mystogan_cloak": ("Mistwalker's Cloak", HINT,
                            "Sleepy mist curls round your feet", mystogan),
    "outfit_zeref_robe": ("Ashen Petal Robes", HINT,
                          "Shadow drifts round you and grey petals fall where you walk", zeref),
    "outfit_frosch_suit": ("Pond Frog Suit", HINT,
                           "Every step and jump makes ripples, as if the ground were a pond", frosch),
    "acc_sound_pod": ("Humming Headphones", HINT,
                      "Music notes float up while you stand still", sound_pod),
    "acc_gale_glasses": ("Gale-Force Reading Glasses", HINT,
                         "Pages and letters whirl round your head while you stand still", gale_glasses),
    "acc_mavis_wings": ("Petal Wing Clips", HINT,
                        "Flowers of light bloom in your footsteps", mavis_wings),
    "acc_happy_bundle": ("Angler's Bundle", HINT,
                         "Smells of fish: one tries to jump out now and then", happy_bundle),
    "acc_rain_doll": ("Rain Charm", HINT,
                      "A little cloud rains on you, but when it really rains you get your own sun", rain_doll),
    "acc_loke_shades": ("Sunflare Shades", HINT,
                        "The lenses flash and golden glitter follows you", loke_shades),
    "acc_lucy_keys": ("Stargazer's Key Ring", HINT,
                      "Stars twinkle round the keys, and more of them at night", key_ring),
    "acc_gray_necklace": ("Frostbite Pendant", HINT,
                          "Snow drifts round you and frost grows under your feet", gray_necklace),
    "acc_mato_head": ("Harvest Pumpkin Head", HINT,
                      "Confetti pops out of the hat when you jump", mato_head),
}

MASTER_HINT = "Lead a guild. It is yours for as long as you are its Guild Master"

# Only for whoever leads a guild (Wardrobe.MASTER_ONLY): same models, no effect of their own.
MASTER = {
    "cape_guild_master": ("Guild Master's Coat", MASTER_HINT, "", master_coat),
    "acc_guild_crown": ("Guild Master's Crown", MASTER_HINT, "", master_crown),
}

def vault_key():
    """A key as long as a sword, slung across the back on a chain."""
    dark, gem = "#b8862a", "#9a5ad0"
    return [
        (SWING, -1, 2, 1, 2, 14, 2, .1, solid(GOLD)), (SWING, -1, 5, 1, 2, 1, 2, .35, solid(dark)), (SWING, -1, 12, 1, 2, 1, 2, .35, solid(dark)),
        (SWING, -4, -5, 1, 8, 2, 2, 0, solid(GOLD)), (SWING, -4, 0, 1, 8, 2, 2, 0, solid(GOLD)), (SWING, -4, -3, 1, 2, 3, 2, 0, solid(GOLD)), (SWING, 2, -3, 1, 2, 3, 2, 0, solid(GOLD)),
        (SWING, -1, -3, 1, 2, 3, 2, .2, solid(gem)), (SWING, -1, -7, 1, 2, 2, 2, 0, solid(dark)),
        (SWING, 1, 13, 1, 4, 3, 2, -.1, solid(GOLD)), (SWING, 1, 10, 1, 3, 2, 2, -.1, solid(GOLD)),
        (BODY, -4, 0, -3, 8, 2, 1, .1, rows("g.......", ".gg.....", g=GOLD, on=("front",), rest=lambda *a: None)),
        (BODY, -4, 2, -3, 8, 6, 1, .1, rows("...g....", "....gg..", "......g.", ".......g", "........", "........", g=GOLD, on=("front",), rest=lambda *a: None)),
    ]


# Won in the game, not found in a crate, and always the same.
WON = {
    "acc_vault_key": ("Key of the Last Vault", "Empty a hidden vault. Five torn map pieces lead to one", "It has nothing left to open", vault_key),
}

TRICKS = {
    "cape_natsu_cloak": "a whirl of fire, a pillar of flame or just a cough of smoke",
    "cape_laxus_coat": "lightning strikes you, a ball of static or a ring of sparks",
    "cape_gildarts_cloak": "the ground round you comes apart in cubes and falls back into place",
    "cape_mystogan_cloak": "five magic circles, a wall of fog or a yawn",
    "outfit_zeref_robe": "a dark wave, lost souls or a storm of dead petals",
    "outfit_frosch_suit": "a croak and a random number of tiny frogs",
    "acc_sound_pod": "one of six tunes that everyone near you hears",
    "acc_gale_glasses": "a random reading speed from 2x to 120x and a whirl of pages",
    "acc_mavis_wings": "butterflies, a fairy ring or a burst of flowers",
    "acc_happy_bundle": "fishing in the bundle: a fish, a golden fish, bones or an old boot",
    "acc_rain_doll": "a rainbow, a burst of sun or a tiny thunderstorm",
    "acc_loke_shades": "hearts, a golden flare or a lion's mane of light",
    "acc_lucy_keys": "one of the twelve zodiac signs shines behind you",
    "acc_gray_necklace": "a snow flurry, and your cape and outfit vanish for a moment",
    "acc_mato_head": "confetti and a random Magic Power Finder score up to 9999",
}


# ---- Build ----------------------------------------------------------------------------------------------------

LIGHT = {"top": 1.14, "bottom": .72, "left": .86, "front": 1.0, "right": .92, "back": .95}


def pack(cubes):
    """Shelf packing of the box layouts, tallest first. Returns texture offsets in cube order."""
    order = sorted(range(len(cubes)), key=lambda i: -(cubes[i][5] + cubes[i][6]))
    spots, x, y, shelf = {}, 0, 0, 0
    for i in order:
        w, h, d = cubes[i][4:7]
        bw, bh = 2 * (w + d), h + d
        if x + bw > SIZE:
            x, y, shelf = 0, y + shelf, 0
        assert y + bh <= SIZE, "texture is full"
        spots[i] = (x, y)
        x += bw
        shelf = max(shelf, bh)
    return [spots[i] for i in range(len(cubes))]


def texture(cubes, spots):
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    px = img.load()
    for (_, _, _, _, w, h, d, _, paint), (u, v) in zip(cubes, spots):
        faces = [("top", u + d, v, w, d), ("bottom", u + d + w, v, w, d), ("left", u, v + d, d, h),
                 ("front", u + d, v + d, w, h), ("right", u + d + w, v + d, d, h), ("back", u + 2 * d + w, v + d, w, h)]
        for face, fx, fy, fw, fh in faces:
            for x in range(fw):
                for y in range(fh):
                    c = paint(face, x, y, fw, fh)
                    if c is None:
                        continue
                    c = mul(c, LIGHT[face])
                    if paint.edge and fw > 2 and fh > 2 and (x in (0, fw - 1) or y in (0, fh - 1)):
                        c = mix(mul(c, .5), INK, .45)
                    px[fx + x, fy + y] = c + (255,)
    return img


def icon(cubes, spots, tex):
    """The piece itself, seen from the front (capes from the back), shrunk into a 24 x 24 tile."""
    back = any(c[0] == SWING for c in cubes)
    offset = {HEAD: (0, 0), BODY: (0, 0), RARM: (-5, 2), LARM: (5, 2), RLEG: (-2, 12), LLEG: (2, 12), SWING: (0, 0), BACK: (0, 0)}
    order = []
    for c, s in zip(cubes, spots):
        part, x, y, z, w, h, d, grow, _ = c
        ox, oy = offset[part]
        depth = z + (100 if part in (SWING, BACK) else 0)
        order.append(((depth + d) if back else -z, x + ox, y + oy, w, h, d, s))
    order.sort(key=lambda t: t[0])
    canvas = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    for _, x, y, w, h, d, (u, v) in order:
        fu = u + (2 * d + w if back else d)
        face = tex.crop((fu, v + d, fu + w, v + d + h))
        px = 32 + (-x - w if back else x)
        canvas.alpha_composite(face, (px, 26 + y))
    canvas = canvas.crop(canvas.getbbox())
    k = min(22 / canvas.width, 22 / canvas.height)
    k = int(k) if k >= 1 else k
    canvas = canvas.resize((max(1, round(canvas.width * k)), max(1, round(canvas.height * k))),
                           Image.NEAREST if k >= 1 else Image.BOX)
    out = Image.new("RGBA", (24, 24), (0, 0, 0, 0))
    at = ((24 - canvas.width) // 2, (24 - canvas.height) // 2)
    shade = Image.new("RGBA", canvas.size, INK + (255,))
    mask = canvas.getchannel("A").point(lambda a: 255 if a > 90 else 0)
    for ox, oy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
        out.paste(shade, (at[0] + ox, at[1] + oy), mask)
    solid_canvas = canvas.copy()
    solid_canvas.putalpha(mask)
    out.alpha_composite(solid_canvas, at)
    return out


def lang(entries):
    raw = LANG.read_text(encoding="utf-8")
    have = json.loads(raw)
    lines = raw.rstrip().removesuffix("}").rstrip().split("\n")
    for key, value in entries.items():
        line = f"  {json.dumps(key)}: {json.dumps(value, ensure_ascii=False)}"
        if key in have:
            at = next(i for i, l in enumerate(lines) if l.strip().startswith(json.dumps(key) + ":"))
            lines[at] = line + ("," if lines[at].rstrip().endswith(",") else "")
        else:
            lines[-1] = lines[-1].rstrip(",") + ","
            lines.append(line)
    LANG.write_text("\n".join(lines) + "\n}\n", encoding="utf-8")
    json.loads(LANG.read_text(encoding="utf-8"))


def main():
    out = ["package com.arcaneguilds.magic.client;", "", "import java.util.Map;", "",
           "/** Generated by tools/art/wardrobe/make_show_pieces.py: the cubes of every show piece. */",
           "final class ShowPieceModels {", "    private ShowPieceModels() {}", "",
           f"    static final int TEXTURE = {SIZE};", "",
           "    /**",
           "     * Rows of {part, x, y, z, w, h, d, u, v, inflate * 100}. Parts: 0 head, 1 body, 2 right arm, 3 left arm,",
           "     * 4 right leg, 5 left leg, 6 cloth that swings from the shoulders, 7 slung across the back.",
           "     */",
           "    static final Map<String, int[][]> PIECES = Map.ofEntries("]
    entries = {}
    models = PIECES | MASTER | WON
    for pid, (title, hint, effect, build) in GROWING.items():
        for stage in range(1, STAGES + 1):
            models[f"{pid}_{stage}"] = (title, hint, effect, lambda build=build, stage=stage: build(stage))
    for n, (pid, (title, hint, effect, build)) in enumerate(models.items()):
        cubes = build()
        spots = pack(cubes)
        tex = texture(cubes, spots)
        tex.save(ASSETS / f"textures/entity/wardrobe/{pid}.png")
        grown = next((g for g in GROWING if pid.startswith(g)), None)
        icon(cubes, spots, tex).save(ASSETS / f"textures/gui/wardrobe/{pid}.png")
        out.append(f'            Map.entry("{pid}", new int[][] {{')
        for (part, x, y, z, w, h, d, grow, _), (u, v) in zip(cubes, spots):
            out.append(f"                    {{{part}, {x}, {y}, {z}, {w}, {h}, {d}, {u}, {v}, {round(grow * 100)}}},")
        out.append("            })" + ("," if n < len(models) - 1 else ""))
        if grown:
            continue
        key = f"cosmetic.arcaneguilds.{pid}"
        entries[key] = title
        entries[key + ".hint"] = hint
        if pid in PIECES:
            entries[key + ".effect"] = f"{effect}. Sneak twice: {TRICKS[pid]}."
    for pid, (title, hint, effect, _) in GROWING.items():
        key = f"cosmetic.arcaneguilds.{pid}"
        entries |= {key: title, key + ".hint": hint, key + ".effect": effect + "."}
    out += ["    );", "}", ""]
    JAVA.write_text("\n".join(out), encoding="utf-8")
    lang(entries)
    print(f"{len(PIECES)} show pieces")


if __name__ == "__main__":
    main()
