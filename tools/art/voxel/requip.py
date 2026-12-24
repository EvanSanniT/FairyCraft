"""The Requip armours, worn over the player's own body: plates, wings, skirts and the weapons that come with them.

Boxes hug the player's body (grown a little so the skin never shows through) and hang on the player's own joints.
Bones called wpn_* are the armour's weapons, kept in the hands.
"""

from __future__ import annotations

import math

from figure import *
from spirits import GOLD, STEEL
from voxkit import Mat, Model, shift

WRAP = Mat("#6A3A2A", "leather")


def worn(name):
    m = Model(name)
    for b, p in (("body", (0, 0, 0)), ("head", (0, 0, 0)), ("right_arm", (-5, 2, 0)), ("left_arm", (5, 2, 0)),
                 ("right_leg", (-1.9, 12, 0)), ("left_leg", (1.9, 12, 0))):
        m.bone(b, p)
    m.slim = False
    return m


def chest(m, mat, y=0, h=12, grow=.35, decals=()):
    m.box("body", -4, y, -2, 8, h, 4, mat, grow, decals=decals)


def bust(m, mat, y=0, h=6, grow=.7, decals=()):
    """A breastplate standing a little off the chest."""
    m.box("body", -4, y, -2, 8, h, 4, mat, grow, decals=decals)


def sleeves(m, mat, y=-2, h=8, grow=.3):
    for b, x in (("right_arm", -3), ("left_arm", -1)):
        m.box(b, x, y, -2, 4, h, 4, mat, grow, key=f"sl{id(mat)}{y}{h}{grow}")


def leggings(m, mat, y=0, h=12, grow=.28):
    for b in ("right_leg", "left_leg"):
        m.box(b, -2, y, -2, 4, h, 4, mat, grow, key=f"lg{id(mat)}{y}{h}{grow}")


def boots(m, mat, y=5, grow=.45, cuffs=None):
    leggings(m, mat, y, 12 - y, grow)
    if cuffs:
        leggings(m, cuffs, y - .5, 1.5, grow + .25)


def pauldron(m, mat, layers=2, size=5.5, drop=1.8, tilt=18, trim=None):
    """Overlapping shoulder plates, largest on top."""
    for b, s in (("right_arm", -1), ("left_arm", 1)):
        for i in range(layers):
            w, d = size - i * .5, 6 - i * .5
            m.box(b, -w / 2, -1, -d / 2, w, 2, d, trim if trim and i % 2 else mat, rot=(0, 0, s * (tilt + i * 8)),
                  pivot=(s * (1.4 + i * .35), -1.8 + i * drop, 0), key=f"pa{i}{id(mat)}")


def spikes(m, col, b, pts, length=4, thick=1.5, pattern="metal"):
    for x, y, z, rx, rz in pts:
        spike(m, col, x, y, z, length, thick, (rx, 0, rz), bone=b, pattern=pattern)


def belt(m, mat, y=10, h=1.5, grow=.7):
    m.box("body", -4, y, -2, 8, h, 4, mat, grow)


def tiara(m, mat, y=-6.5, h=1, gem=None, grow=.6):
    m.box("head", -4, y, -4, 8, h, 8, mat, grow, fn=lambda f, x, yy, w, hh, c: None if f in ("top", "bottom") else c)
    if gem:
        m.box("head", -1, y - .5, -5.1, 2, 2, 1, Mat(gem, "gem"))


def head_wings(m, mat, tip, n=4, length=6, y=-6, start=28, sweep=16, width=1.5, yaw=62):
    for s in (-1, 1):
        feather_wing(m, s, mat, tip, 4.6, y, -.5, n, length, width, sweep, start, bone="head", name=f"hw{s}", yaw=yaw)


def hand(m, side="right_arm"):
    n = f"wpn_{'r' if side[0] == 'r' else 'l'}"
    if n not in m.bones:
        m.bone(n, (-1 if side[0] == "r" else 1, 9.5, -.5), (0, 0, 0), side)
    return n


def blade(m, side, steel, guard, length=16, width=2, glow=None, rot=(78, 0, 0), grip=WRAP, edge=None):
    n = hand(m, side)
    m.n += 1
    b = f"{n}_{m.n}"
    m.bone(b, (0, 0, 0), rot, n)
    m.box(b, -.5, -1, -.5, 1, 4, 1, grip)
    m.box(b, -1, 3, -.75, 2, 1, 1.5, guard)
    m.box(b, -width / 2 - 1.25, -2, -.75, width + 2.5, 1, 1.5, guard)
    e = rgb(edge) if edge else None

    def fn(face, px, py, w, h, c):
        if face in ("front", "back"):
            if py < w / 2 and (px < w / 2 - py - .5 or px > w / 2 + py - .5):
                return None
            if e and px in (0, w - 1):
                return (*e, 255)
            if w >= 4 and px in (w // 2 - 1, w // 2) and py > 3:
                return (*shift(c[:3], .86), 255)
        return c
    m.box(b, -width / 2, -2 - length, -.25, width, length, .5, steel, fn=fn)
    return b


def polearm(m, side, shaft, length=30, up=20, rot=(78, 0, 0)):
    n = hand(m, side)
    m.n += 1
    b = f"{n}_{m.n}"
    m.bone(b, (0, 0, 0), rot, n)
    m.box(b, -.5, -up, -.5, 1, length, 1, shaft)
    return b


def ring(m, bone, mat, r, y, n=10, size=(1.5, 1, 1), z=0, tilt=(0, 0, 0)):
    m.n += 1
    b = f"{bone}_ring{m.n}"
    m.bone(b, (0, y, z), tilt, bone)
    for i in range(n):
        a = math.radians(i * 360 / n)
        m.box(b, -size[0] / 2, -size[1] / 2, -size[2] / 2, *size, mat, rot=(0, math.degrees(a), 0),
              pivot=(math.sin(a) * r, 0, math.cos(a) * r), key=f"rg{m.n}")
    return b


CROSS = ["....GG....", "....GG....", ".GGGGGGGG.", ".GGGGGGGG.", "....GG....", "....GG....", "....GG....", "....GG...."]


def heavens_wheel():
    m = worn("armor_heavens_wheel")
    sil, pale = Mat("#DDE4EE", "metal"), Mat("#F4F7FC", "feather")
    chest(m, Mat("#EEF1F7"), 5, 7)
    flower = ["..W..W..", ".WWWWWW.", "WWWGGWWW", ".WGGGGW.", "WWWGGWWW", ".WWWWWW.", "..W..W.."]
    bust(m, sil, 0, 6, decals=[("front", 4, 2, flower, {"W": "#FFFFFF", "G": "#A9BEDC"})])
    for i in range(7):                                                      # feather guard round the neck
        a = -90 + i * 30
        m.box("body", -1.25, -3.5, -.25, 2.5, 4, .5, pale, rot=(-28, a + 180, 0), key="ng",
              pivot=(math.sin(math.radians(a + 180)) * 4, .2, math.cos(math.radians(a + 180)) * 3))
    skirt(m, Mat("#FBFCFF", "cloth", trim="#C4D2E8"), 10, 12, 14, 10, 4.2)
    skirt(m, sil, 9.5, 5, 24, 10, 4.4, depth=.5)
    belt(m, sil, 9)
    pauldron(m, sil, 2, 5)
    sleeves(m, sil, 5, 5, .45)
    boots(m, sil, 5, .4, pale)
    for b, s in (("right_leg", -1), ("left_leg", 1)):
        feather_wing(m, s, pale, "#C4D2E8", 0, 0, 0, 2, 4, 1.5, 22, 30, bone=b, name=f"bw{s}", yaw=60)
        m.bones[f"bw{s}"].pivot = (s * 2.4, 7, 0)
    tiara(m, sil, gem="#BFD6F2")
    head_wings(m, pale, "#C4D2E8", 4, 6)
    for s in (-1, 1):                                                       # two pairs of great metal wings
        feather_wing(m, s, Mat("#E4EAF4", "metal"), "#B4C6E2", 1.5, 2, 2.6, 7, 19, 2.5, 13, 22, yaw=26, shrink=.07)
        feather_wing(m, s, Mat("#D3DCEA", "metal"), "#A4B8D8", 1.5, 6, 2.8, 5, 14, 2.5, 13, 96, yaw=30, shrink=.09, name=f"wing2_{'r' if s < 0 else 'l'}")
    blade(m, "right_arm", Mat("#EEF3FA", "metal"), Mat("#6E9BE0", "metal"), 15)
    blade(m, "left_arm", Mat("#EEF3FA", "metal"), Mat("#6E9BE0", "metal"), 15)
    return m


def bat_wing(m, side, bone_col, skin_col, x, y, z, size=1.0, yaw=24, fingers=4):
    nm = f"wing_{'r' if side < 0 else 'l'}"
    m.bone(nm, (x * side, y, z), (0, -yaw * side, side * 6), "body")
    arm = Mat(bone_col, "metal")
    L = round(12 * size)
    m.box(nm, -.75, -L, -.75, 1.5, L, 1.5, arm, rot=(0, 0, side * 38), key="bwa")
    tipx, tipy = side * math.sin(math.radians(38)) * L, -math.cos(math.radians(38)) * L
    spike(m, bone_col, tipx, tipy, 0, 4 * size, 1.5, (0, 0, side * 10), bone=nm, pattern="metal")
    web = Mat(skin_col, "leather")
    for i in range(fingers):
        ln = round(18 * size - i * 2.5 * size)
        a = 74 + i * 24
        m.box(nm, -.5, -ln, -.5, 1, ln, 1, arm, rot=(0, 0, side * a), pivot=(tipx, tipy, 0), key=f"bwf{i}")
        w = round(5.5 * size)

        def fn(face, px, py, bw, bh, c):
            if face in ("front", "back"):
                k = abs(px - bw / 2 + .5) / (bw / 2)
                if py < bh * (.10 + .22 * (1 - k)) or k > .25 + .85 * (1 - py / bh):
                    return None
            else:
                return None
            return c
        if i < fingers - 1:
            m.box(nm, -w / 2, -ln, 0, w, ln, .5, web, fn=fn, rot=(0, 0, side * (a + 12)), pivot=(tipx, tipy, 0), key=f"bww{i}")
    return nm


def black_wing():
    m = worn("armor_black_wing")
    blk, sil = Mat("#2A2733", "metal", trim="#C9D2E0"), Mat("#C9D2E0", "metal")
    chest(m, Mat("#1D1B24", "leather"), 5, 7)
    bust(m, blk, 0, 6, decals=[("front", 4, 1, CROSS, {"G": "#DDE4EE"})])
    m.box("body", -4, -3, -2, 8, 3.5, 4, blk, .9, fn=lambda f, x, y, w, h, c: None if f in ("front", "top", "bottom") else c)
    pauldron(m, blk, 2, 6, trim=sil)
    sleeves(m, blk, 4, 6, .45)
    belt(m, sil, 9.5, 1)
    for i in range(9):                                                      # waistguard of feather plates, open in front
        a = math.radians(-140 + i * 35)
        m.box("body", -2, 0, -.25, 4, 11, .5, blk, rot=(17, math.degrees(a), 0), pivot=(math.sin(a) * 4.4, 10, math.cos(a) * 3), key="bwp")
    leggings(m, Mat("#1D1B24", "leather"), 0, 5)
    boots(m, blk, 4, .45, sil)
    for s in (-1, 1):
        bat_wing(m, s, "#3A3646", "#4A3E62", 2, 2, 2.6, 1.05)
    blade(m, "right_arm", Mat("#B9A8E0", "metal"), sil, 18, 2.5, edge="#F0F4FA")
    return m


def flame_empress():
    m = worn("armor_flame_empress")
    red, org, blk = Mat("#A3221E", "scale"), Mat("#F0802C", "metal"), Mat("#2A1A1C", "leather")
    flame = [".F....F....F.", ".FF..FFF..FF.", "FFFFFFFFFFFFF"]
    chest(m, blk, 5, 7)
    bust(m, red, 0, 6, decals=[("front", 2, 9, flame, {"F": "#F59A34"}), ("back", 2, 9, flame, {"F": "#F59A34"})])
    belt(m, org, 9.5)
    skirt(m, Mat("#7E1A1A", "scale", trim="#F0802C", trim_px=2), 10, 7, 18, 9, 4.3)
    pauldron(m, red, 3, 6, trim=org)
    for b, s in (("right_arm", -1), ("left_arm", 1)):
        spikes(m, "#F0802C", b, [(s * 3, -3, z, z * -12, s * 62) for z in (-1.5, 1.5)], 5, 2)
        m.box(b, -3 if s < 0 else -1, 5, -2, 4, 5, 4, red, .6, key="fg")
        for z in (-1.5, 0, 1.5):
            m.box(b, -.5, 0, -.5, 1, 3, 1, org, pivot=(s * 1.5, 10, z), rot=(0, 0, s * -8), key="fcl")
    leggings(m, blk, 0, 5)
    boots(m, red, 4, .5, org)
    for b in ("right_leg", "left_leg"):
        for x in (-1.5, 0, 1.5):
            m.box(b, x - .5, 11, -3.8, 1, 1, 1.5, org, key="ftc")
    for s in (-1, 1):
        spike(m, "#F0802C", s * 3.6, -7.5, -1, 7, 2, (-34, 0, s * 26), pattern="metal", hook=-12, tip="#FFC45A")
        bat_wing(m, s, "#A3221E", "#E0602A", 2, 2, 2.6, .95)
    m.bone("tail", (0, 11, 2), (38, 0, 0), "body")
    m.box("tail", -1.5, 0, -1.5, 3, 7, 3, red)
    m.bone("tail1", (0, 7, 0), (18, 0, 0), "tail")
    m.box("tail1", -1, 0, -1, 2, 6, 2, red)
    m.box("tail1", -2, 5, -.5, 4, 3, 1, org)
    blade(m, "right_arm", Mat("#D8452A", "metal"), org, 19, 3, edge="#FFB24A")
    return m


def lightning_empress():
    m = worn("armor_lightning_empress")
    gold, blue, w = Mat("#E9C04A", "gold"), Mat("#8FC4F0", "metal"), Mat("#EEF4FB", "cloth", trim="#8FC4F0")
    bolt = ["...BB.", "..BB..", ".BBBB.", "...BB.", "..BB..", ".BB...", ".B...."]
    chest(m, w, 5, 7)
    bust(m, gold, 0, 6, decals=[("front", 5, 2, bolt, {"B": "#5AA8F0"})])
    belt(m, blue, 9.5)
    pauldron(m, gold, 3, 6.5, 1.6, 14, trim=blue)
    for b, s in (("right_arm", -1), ("left_arm", 1)):
        spikes(m, "#E9C04A", b, [(s * 3, -2.5, 0, 0, s * 50), (s * 3, -.5, 0, 0, s * 78)], 5, 2, "gold")
    sleeves(m, blue, 5, 5, .5)
    for s in (-1, 1):
        m.box("body", -2.5, 0, -.25, 5, 13, .5, w, rot=(8, s * 30, s * -4), pivot=(s * 3.2, 10, 2), key="lcl")
    m.box("body", -2, 0, -.25, 4, 11, .5, w, rot=(-7, 0, 0), pivot=(0, 10, -2.8))
    leggings(m, Mat("#D8E6F4"), 0, 6)
    boots(m, gold, 5, .45, blue)
    tiara(m, gold, gem="#5AC8FF")
    for s in (-1, 1):
        m.box("head", -1, 0, -.25, 2, 11, .5, Mat("#8FC4F0"), rot=(14, 0, s * 12), pivot=(s * 4.6, -5.5, 2), key="lrb")
        spike(m, "#E9C04A", s * 4.4, -6, 0, 5, 1.5, (-16, 0, s * 34), pattern="gold")
    b = polearm(m, "right_arm", Mat("#C9A33A", "gold"), 34, 21)
    m.box(b, -1.5, -30, -.5, 3, 9, 1, Mat("#BFE4FF", "gem"), fn=lambda f, x, y, w2, h, c: None if f in ("front", "back") and y < 4 and abs(x - w2 / 2 + .5) > y * .7 + .5 else c)
    ring(m, b, gold, 3.2, -20, 10, (2.2, 1, 1), tilt=(90, 0, 0))
    m.box(b, -1, 0, 0, 2, 9, .5, Mat("#5AA8F0"), rot=(24, 0, 12), pivot=(0, -19, .5))
    return m


def sea_empress():
    m = worn("armor_sea_empress")
    sea, blue, fin = Mat("#3FA89A", "scale"), Mat("#2E6FB8", "metal"), Mat("#8FE4DA", "feather")
    star5 = ["...Y...", "..YYY..", "YYYYYYY", ".YYYYY.", ".YY.YY.", "YY...YY"]
    chest(m, Mat("#1F5A8C", "cloth"), 5, 7)
    bust(m, sea, 0, 6, decals=[("front", 4, 3, star5, {"Y": "#F6E08A"})])
    belt(m, blue, 9.5)
    m.box("body", -1.5, 9, -3.5, 3, 3, 1, Mat("#F6E08A", "gold"))
    for i in range(7):                                                      # finned cloth, longest at the back
        a = math.radians(-105 + i * 35)
        ln = 12 - abs(i - 3) * 1.5
        m.box("body", -2.25, 0, -.25, 4.5, ln, .5, Mat("#56C4B8", "feather", trim="#C8F6EE", trim_px=2), rot=(20, math.degrees(a), 0),
              pivot=(math.sin(a) * 4.3, 10, math.cos(a) * 3), key=f"sfn{ln}")
    pauldron(m, sea, 2, 5.5)
    for b, s in (("right_arm", -1), ("left_arm", 1)):
        for i, (ln, a) in enumerate(((7, 44), (6, 66), (5, 90))):
            m.box(b, -1.25, -ln, -.25, 2.5, ln, .5, fin, rot=(0, 0, s * a), pivot=(s * 2, -1.5 + i * .5, .3 * i), key=f"spf{i}")
        m.box(b, -1, 0, -1, 2, 2, 2, Mat("#F2D8C4", "stone"), pivot=(s * 2, 4, 1.5), key="shl", rot=(0, 45, 0))
    sleeves(m, blue, 5, 5, .45)
    leggings(m, Mat("#1F5A8C"), 0, 6)
    boots(m, sea, 5, .45, fin)
    tiara(m, blue, gem="#7FF0E4")
    for s in (-1, 1):
        for i, a in enumerate((26, 50, 74)):
            m.box("head", -1, -6 + i, -.25, 2, 6 - i, .5, fin, rot=(-10, s * 40, s * a), pivot=(s * 4.4, -5.5 + i * .8, 0), key=f"shf{i}")
    blade(m, "right_arm", Mat("#7FE8F4", "gem"), Mat("#F6E08A", "gold"), 17, 2.5, edge="#E4FFFF")
    return m


def adamantine():
    m = worn("armor_adamantine")
    iron, blue, w = Mat("#7E8CA4", "metal"), Mat("#3F62A8", "metal"), Mat("#EEF1F6", "metal")
    chest(m, iron, 5, 7, .7)
    bust(m, blue, 0, 7, 1.3)
    belt(m, Mat("#C9D2DE", "metal"), 9.5, 2, 1.1)
    for s in (-1, 1):
        m.box("body", 0 if s > 0 else -4.5, -3.5, -4, 4.5, 4, 1.5, w, rot=(-10, s * -14, 0), pivot=(s * .4, .6, 0), key="nbr")
    skirt(m, iron, 10.5, 3.5, 24, 9, 4.8, depth=1)
    skirt(m, blue, 13, 4, 24, 9, 6, depth=1)
    pauldron(m, iron, 3, 7.5, 1.8, 12, trim=blue)
    sleeves(m, iron, 4, 7, .7)
    leggings(m, iron, 0, 6, .5)
    boots(m, blue, 5, .8, w)
    tiara(m, w, -7, 1.5)
    for x, ln in ((-4.4, 4), (-2.4, 5), (0, 6.5), (2.4, 5), (4.4, 4)):
        spike(m, "#EEF1F6", x, -7, -4.4, ln, 1.5, (4, 0, x * 5), pattern="metal")
    for b, s in (("right_arm", -1), ("left_arm", 1)):                       # the great shield, one half on each arm
        n = f"wpn_{'r' if s < 0 else 'l'}"
        m.bone(n, (s * 3.4, 6, -1), (0, s * -14, 0), b)

        def fn(face, x, y, w2, h, c, s=s):
            outer = (w2 - 1 - x) if (face == "front") == (s > 0) else x
            if face in ("front", "back") and (outer < 3 - y or outer < 5 - (h - 1 - y) or outer < 2 and abs(y - h / 2) > 9):
                return None
            return c
        m.box(n, -.5 if s > 0 else -8.5, -13, -2, 9, 26, 1.5, w, fn=fn,
              decals=[("front", 7, 14 + i * 8, ["BBBB", "BBBB"], {"B": "#3F62A8"}) for i in range(3)])
        m.box(n, 1 if s > 0 else -7, -9, -3, 6, 18, 1, blue)
        m.box(n, 2 if s > 0 else -6, -6, -3.5, 4, 12, 1, w)
    return m


def morning_star():
    m = worn("armor_morning_star")
    w, org, pink = Mat("#FBF7F0", "cloth"), Mat("#F5A52E", "gold"), Mat("#B83A6E")
    chest(m, w, 0, 12)
    bust(m, org, 0, 4, .7)
    belt(m, pink, 9)
    m.box("body", -1, -.5, -3.6, 2, 2, 1, Mat("#F06A9A", "gem"))
    skirt(m, w, 10.5, 5, 16, 9, 4.2)
    for s, b in ((-1, "right_arm"), (1, "left_arm")):
        feather_wing(m, s, org, "#FFD86A", 0, 0, 0, 4, 8, 2, 16, 30, bone=b, name=f"shw{s}", yaw=16)
        m.bones[f"shw{s}"].pivot = (s * 1.5, -1.5, 0)
        feather_wing(m, s, org, "#FFD86A", 4.4, 10, 0, 3, 7, 2, 18, 108, name=f"hpw{s}", yaw=16)
        feather_wing(m, s, Mat("#FFFFFF", "feather"), "#FFE9B4", 1.5, 2, 2.6, 6, 15, 2.5, 14, 26, yaw=26)
        spike(m, "#FFD23F", s * 3.4, -7.5, 1.5, 4.5, 2.5, (-8, 0, s * 30), pattern="gold", tip="#FFF2B8")
    sleeves(m, w, -2, 7, .3)
    sleeves(m, org, 5, 4, .5)
    leggings(m, w, 0, 6, .28)
    boots(m, org, 5, .45, pink)
    for a in ("right_arm", "left_arm"):
        blade(m, a, Mat("#FFF0B4", "glow"), org, 15, 2, edge="#FFC83A")
    return m


def purgatory():
    m = worn("armor_purgatory")
    blk, slate = Mat("#2E2C38", "metal"), Mat("#4A4C60", "metal")
    chest(m, Mat("#201E28", "leather"), 5, 7)
    bust(m, blk, 0, 6, .8)
    for i in range(8):                                                      # collar of spikes
        a = i * 45
        spike(m, "#6A6C84", math.sin(math.radians(a)) * 3.8, .2, math.cos(math.radians(a)) * 3, 3.5, 1.5, (-62, a + 180, 0), bone="body", pattern="metal")
    pauldron(m, blk, 3, 7, trim=slate)
    for b, s in (("right_arm", -1), ("left_arm", 1)):
        spikes(m, "#6A6C84", b, [(s * 2.5, -3, 0, 0, s * 30), (s * 3.6, -1.5, -1.5, 14, s * 66), (s * 3.6, -1.5, 1.5, -14, s * 66), (s * 3.6, 1, 0, 0, s * 88)], 6, 2)
        spikes(m, "#6A6C84", b, [(s * 2, 6, 0, 0, s * 60), (s * 2, 8.5, 0, 0, s * 70)], 3.5, 1.5)
    sleeves(m, blk, 4, 7, .5)
    belt(m, slate, 9.5)
    skirt(m, blk, 10, 5, 28, 9, 4.4, depth=.5)
    skirt(m, slate, 13.5, 5, 24, 9, 6.6, depth=.5)
    for i in range(9):
        a = i * 40
        spike(m, "#6A6C84", math.sin(math.radians(a)) * 8, 17.6, math.cos(math.radians(a)) * 6.6, 3.5, 1.5, (-142, a + 180, 0), bone="body", pattern="metal")
    leggings(m, blk, 0, 5)
    boots(m, blk, 4, .5, slate)
    for b in ("right_leg", "left_leg"):
        spikes(m, "#6A6C84", b, [(0, 5, -2.4, 52, 0)], 4, 1.5)
    tiara(m, blk, -7, 1.5)
    spike(m, "#6A6C84", 0, -7.5, -4.4, 8, 2, (26, 0, 0), pattern="metal", hook=-10)
    b = polearm(m, "right_arm", Mat("#3A3846", "metal"), 26, 18)            # the great spiked mace
    m.box(b, -3, -27, -3, 6, 11, 6, blk)
    m.box(b, -2, -29, -2, 4, 2, 4, slate)
    for y in (-25, -21.5, -18):
        for a in range(0, 360, 90):
            aa = a + (45 if y == -21.5 else 0)
            spike(m, "#8A8CA6", math.sin(math.radians(aa)) * 2.8, y, math.cos(math.radians(aa)) * 2.8, 4, 2, (-90, aa + 180, 0), bone=b, pattern="metal")
    return m


def ataraxia():
    m = worn("armor_ataraxia")
    w, red = Mat("#FBF6F2", "cloth", trim="#C8323A"), Mat("#C8323A")
    obi = Mat("#C8323A", "cloth", trim="#E9B93F")
    chest(m, w, 0, 12)
    m.box("body", -4, -.5, -2, 8, 2, 4, red, .8, fn=lambda f, x, y, w2, h, c: None if f == "front" and abs(x - w2 / 2 + .5) < 3 else c)
    m.box("body", -4, 6.5, -2, 8, 4, 4, obi, .7)
    bow_knot(m, obi, 0, 8, 3.4, 3.5, tails=12)
    skirt(m, w, 10, 13, 13, 10, 4.2)
    for s, b in ((-1, "right_arm"), (1, "left_arm")):                       # wide detached sleeves
        m.box(b, -3 if s < 0 else -1, 3, -2, 4, 3, 4, red, .45, key="asl")
        m.box(b, -3 if s < 0 else -1, 6, -2, 4, 4, 4, w, 1, key="asw")
        feather_wing(m, s, Mat("#E8EEF6", "metal"), "#C8323A", 1.5, 3, 3, 7, 18, 1.5, 17, 20, yaw=18, shrink=.05)      # swords for wings
    rose = Mat("#D83A4A", "wool")
    m.box("left_arm", 2.4, 5, -1.5, 1.5, 3, 3, rose)
    leggings(m, w, 0, 6)
    boots(m, Mat("#C8323A", "metal", trim="#E9B93F"), 5, .45, GOLD)
    m.box("head", 3.6, -7.5, -2, 2, 2.5, 2.5, rose)
    for a in ("right_arm", "left_arm"):
        blade(m, a, Mat("#F2F5FA", "metal"), Mat("#C8323A", "metal"), 17, 1.5, edge="#F28A90")
    return m


def nakagami():
    m = worn("armor_nakagami")
    blue, gold = Mat("#2F56B8", "cloth", trim="#E9B93F"), GOLD
    chest(m, blue, 0, 12, .4, decals=[("front", 6, 0, ["WGGW", "WGGW", ".WW.", ".GG."], {"W": "#F6F2EA", "G": "#E9B93F"})])
    belt(m, Mat("#C8323A"), 8.5, 2)
    m.box("body", -1, 8.5, -3.6, 2, 2, 1, gold)
    for s in (-1, 1):
        m.box("body", -.75, 0, -.25, 1.5, 8, .5, Mat("#C8323A"), rot=(-5, 0, s * -8), pivot=(s * .8, 10, -2.8), key="nrb")
    skirt(m, blue, 10.5, 7, 17, 9, 4.2)
    lion = ["K..K", "GKKG", ".GG."]
    for b, s in (("right_arm", -1), ("left_arm", 1)):                       # gold lion heads on the shoulders
        m.box(b, -2.5 if s > 0 else -3.5, -4, -3, 6, 5, 6, gold, .1, key="nlh", decals=[("front", 4, 3, lion, {"K": "#5A3A14", "G": "#FFE79A"})])
        spikes(m, "#E9B93F", b, [(s * 3.4, -3.5, z, z * -14, s * 40) for z in (-2, 0, 2)], 4, 2, "gold")
        m.box(b, -1.5, -1.5, -4.2, 3, 2, 1.5, Mat("#F6D06A", "gold"), pivot=(s * .5, 0, 0), rot=(0, 0, 0), key="nls")
    sleeves(m, Mat("#2F56B8"), 4, 6, .4)
    leggings(m, Mat("#F0EADC"), 0, 6)
    boots(m, blue, 5, .45, gold)
    tiara(m, Mat("#2F56B8", "metal"), gem="#E9B93F")
    sash = Mat("#FBFBFF")                                                    # the white sash floating in a loop overhead
    m.bone("spin_sash", (0, -2, 5), (0, 0, 0), "body")
    for i in range(13):
        a = math.radians(-125 + i * 250 / 12)
        m.box("spin_sash", -2.4, -.4, -1, 4.8, .8, 2, sash, rot=(0, 0, math.degrees(a)), pivot=(math.sin(a) * 11, -math.cos(a) * 11, 0), key="nsa")
    b = polearm(m, "right_arm", Mat("#6A3A8C", "wood"), 34, 20)
    ring(m, b, gold, 3.4, -20, 10, (2.3, 1, 1), tilt=(90, 0, 0))
    m.box(b, -2, -32, -.5, 5, 12, 1, Mat("#DDE6F2", "metal"), fn=lambda f, x, y, w, h, c: None if f in ("front", "back") and (y < x * .9 if f == "front" else y < (w - 1 - x) * .9) else c)
    m.box(b, -1, 0, 0, 2, 10, .5, Mat("#8A4FC0"), rot=(26, 0, -10), pivot=(0, -18, .5))
    return m


def armadura_fairy():
    m = worn("armor_armadura_fairy")
    pink, w = Mat("#F28AB8", "metal"), Mat("#FFF4FA", "metal")
    chest(m, Mat("#FBE4F0"), 5, 7)
    heart = [".HH..HH.", "HHHHHHHH", "HHHHHHHH", ".HHHHHH.", "..HHHH..", "...HH..."]
    bust(m, pink, 0, 6, decals=[("front", 4, 2, heart, {"H": "#FFFFFF"})])
    belt(m, w, 9.5, 1)
    for i in range(9):
        a = i * 40
        m.box("body", -2.25, 0, -.25, 4.5, 9, .5, Mat("#F9B4D4", "feather", trim="#FFFFFF"), rot=(22, a, 0),
              pivot=(math.sin(math.radians(a)) * 4.3, 10, math.cos(math.radians(a)) * 3), key="afp")
    pauldron(m, pink, 2, 5.5, trim=w)
    sleeves(m, pink, 5, 5, .45)
    leggings(m, Mat("#FBE4F0"), 0, 5)
    boots(m, pink, 4, .45, w)
    tiara(m, w, gem="#FF5AA0")
    head_wings(m, w, "#F9B4D4", 3, 7)
    glass = Mat("#FFD6EC", "glow")
    for s in (-1, 1):                                                       # four clear fairy wings
        nm = f"wing_{'r' if s < 0 else 'l'}"
        m.bone(nm, (s * 1.5, 3, 2.8), (0, -28 * s, 0), "body")

        def fn(face, x, y, w2, h, c):
            if face not in ("front", "back"):
                return None
            k = abs(x - w2 / 2 + .5) / (w2 / 2)
            t = y / h
            if k > math.sin(math.pi * min(1, .12 + t * .88)) ** .6:
                return None
            edge = k > math.sin(math.pi * min(1, .12 + t * .88)) ** .6 - .28
            return (255, 255, 255, 255) if edge or (x + y) % 11 == 0 else (*shift("#F79CCB", 1.1 - .2 * t), 255)
        m.box(nm, -4, -20, 0, 8, 20, .5, glass, fn=fn, rot=(0, 0, s * 42), key="fwu", glow=True)
        m.box(nm, -3, -14, .3, 6, 14, .5, glass, fn=fn, rot=(0, 0, s * 104), key="fwd", glow=True)
    for a in ("right_arm", "left_arm"):
        blade(m, a, Mat("#FFE4F2", "metal"), pink, 16, 2, edge="#F28AB8")
    return m


def heart_kreuz():
    m = worn("armor_heart_kreuz")
    sil = Mat("#C9D1DC", "metal")
    chest(m, Mat("#F6F2EA"), 5, 7, .3)
    bust(m, sil, 0, 7, .75, decals=[("front", 4, 3, CROSS, {"G": "#E9B93F"})])
    pauldron(m, sil, 2, 5.5)
    sleeves(m, Mat("#F6F2EA"), 2, 4, .25)
    sleeves(m, sil, 5, 5, .5)
    belt(m, Mat("#7A4B2A", "leather"), 9.5, 1)
    skirt(m, Mat("#2F4C94", "cloth", trim="#223A74"), 10, 7, 15, 9, 4.1)
    for s in (-1, 1):
        m.box("body", -2.5, 0, -.5, 5, 5, 1, sil, rot=(16, s * 80, 0), pivot=(s * 4.6, 9.5, 0), key="hkw")
    leggings(m, Mat("#2A2630"), 2, 5)
    boots(m, Mat("#2A2630", "leather"), 6, .4)
    blade(m, "right_arm", Mat("#E4EAF2", "metal"), GOLD, 16, 2)
    return m


def piercing():
    m = worn("armor_piercing")
    grn, sil = Mat("#8FB0A0", "metal"), Mat("#D3DCE4", "metal")
    chest(m, Mat("#2A2A30"), 5, 7)
    bust(m, grn, 0, 6, .75)
    belt(m, Mat("#6E7034", "leather"), 9.5, 2)
    pauldron(m, grn, 2, 6, trim=sil)
    sleeves(m, grn, 4, 6, .5)
    leggings(m, Mat("#22222A"), 0, 7)
    boots(m, grn, 6, .45, sil)
    tiara(m, grn, -6, 1.5)
    n = hand(m, "right_arm")
    m.bone(n + "_lance", (0, 0, 0), (82, 0, 0), n)
    b = n + "_lance"
    m.box(b, -.5, -2, -.5, 1, 9, 1, WRAP)
    for i, (w, ln) in enumerate(((5, 3), (4, 6), (3, 7), (2, 8), (1, 6))):
        y = -2 - sum((3, 6, 7, 8, 6)[:i + 1])
        m.box(b, -w / 2, y, -w / 2, w, ln, w, sil if i % 2 else grn)
    m.box(b, -3.5, -3, -3.5, 7, 1, 7, Mat("#B8C4CE", "metal"))
    return m


def rabbit():
    m = worn("armor_rabbit")
    w, pink = Mat("#FBF7F4", "wool"), Mat("#F7A8C0")
    chest(m, w, 0, 12, .8, decals=[("front", 4, 6, ["..PPPP..", ".PPPPPP.", "PPPPPPPP", "PPPPPPPP", "PPPPPPPP", ".PPPPPP."], {"P": "#FBD6E0"})])
    m.box("body", -1.5, -.5, -3.6, 3, 2, 1, Mat("#E8506A"))
    m.box("body", -1.5, 9, 2.5, 3, 3, 3, w)
    sleeves(m, w, -2, 9, .7)
    for b, s in (("right_arm", -1), ("left_arm", 1)):
        m.box(b, -3 if s < 0 else -1, 7, -2, 4, 4, 4, w, 1, key="rpaw", decals=[("bottom", 2, 2, ["P..P", ".PP.", ".PP."], {"P": "#F7A8C0"})])
    leggings(m, w, 0, 10, .6)
    for b in ("right_leg", "left_leg"):
        m.box(b, -2.5, 9.5, -5, 5, 2.5, 7, w, .1, key="rft")
    m.box("head", -4, -8, -4, 8, 8, 8, w, 1, fn=lambda f, x, y, w2, h, c: None if f == "bottom" or f == "front" and 2 <= x < w2 - 2 and y > 4 else c)
    for s in (-1, 1):
        n = f"ear{s}"
        m.bone(n, (s * 2.4, -8.5, 0), (-6, 0, s * 9), "head")
        m.box(n, -1.5, -7, -.75, 3, 7, 1.5, w, key="re1", decals=[("front", 2, 2, ["PP"] * 12, {"P": "#F7A8C0"})])
        m.bone(n + "b", (0, -6.8, 0), (34 if s > 0 else 8, 0, 0), n)
        m.box(n + "b", -1.25, -5, -.75, 2.5, 5, 1.5, w, key="re2", decals=[("front", 1, 3, ["PPP"] * 7, {"P": "#F7A8C0"})])
    n = hand(m, "right_arm")                                                # and a very serious mallet
    m.bone(n + "_m", (0, 0, 0), (78, 0, 0), n)
    m.box(n + "_m", -.5, -14, -.5, 1, 18, 1, Mat("#C89A5A", "wood"))
    m.box(n + "_m", -3, -19, -5, 6, 6, 10, Mat("#D8A860", "wood"))
    m.box(n + "_m", -3.25, -19.25, -5.5, 6.5, 6.5, 1.5, pink)
    m.box(n + "_m", -3.25, -19.25, 4, 6.5, 6.5, 1.5, pink)
    return m


def giants():
    m = worn("armor_giants")
    gold, brn = Mat("#D9A63A", "gold"), Mat("#6A4426", "leather")
    chest(m, brn, 5, 7, .5)
    bust(m, gold, 0, 7, 1)
    belt(m, brn, 9.5, 2, 1)
    m.box("body", -2, 9, -4, 4, 3, 1, gold)
    skirt(m, gold, 11, 6, 17, 8, 4.4, depth=1)
    m.box("left_arm", -1, -3, -2, 4, 3, 4, gold, .9)
    for i, g in enumerate((1.8, 1.4)):
        m.box("right_arm", -3, -4 + i * 3.5, -2, 4, 3.5, 4, gold if i == 0 else brn, g)    # the huge throwing arm
    m.box("right_arm", -3, 3, -2, 4, 4, 4, gold, 1.6)
    m.box("right_arm", -3, 7, -2, 4, 4, 4, gold, 2)
    spikes(m, "#E9C25A", "right_arm", [(-3.4, -4, 0, 0, -30), (-4.4, 5, 0, 0, -70)], 5, 2.5, "gold")
    m.box("left_arm", -1, 5, -2, 4, 5, 4, gold, .5)
    leggings(m, brn, 0, 6)
    boots(m, gold, 5, .6, brn)
    tiara(m, gold, -7, 1.5)
    for s in (-1, 1):
        spike(m, "#E9C25A", s * 4.6, -6.5, 0, 7, 2, (-4, 0, s * 42), pattern="gold", hook=-8)
    b = polearm(m, "right_arm", brn, 36, 22, (84, 0, 0))
    m.box(b, -1.5, -31, -.75, 3, 9, 1.5, Mat("#E8EEF6", "metal"), fn=lambda f, x, y, w, h, c: None if f in ("front", "back") and y < 4 and abs(x - w / 2 + .5) > y * .7 + .5 else c)
    m.box(b, -2.5, -22.5, -1, 5, 1.5, 2, gold)
    return m


def wind_god():
    m = worn("armor_wind_god")
    yel, fur = Mat("#C89A34", "cloth", trim="#8C6A20"), Mat("#F6F2E8", "wool")
    chest(m, yel, 0, 9, .45)
    m.box("body", -4, -1, -2, 8, 2, 4, fur, 1.1)
    m.box("body", -4, 8.5, -2, 8, 2, 4, Mat("#5F9A6A", "wool"), .9)
    m.box("body", -2, 0, -.5, 4, 12, 1, Mat("#6FAE7A", "wool"), rot=(5, 0, 18), pivot=(3, 10, 2.6))
    chest(m, Mat("#22222A"), 10, 2, .3)
    leggings(m, Mat("#22222A"), 0, 12, .35)
    boots(m, Mat("#8C6A3A", "leather"), 7, .45, fur)
    sleeves(m, Mat("#EFE7D6", "bandage"), 4, 6, .3)
    pauldron(m, Mat("#B9C8B0", "metal"), 1, 5)
    tiara(m, Mat("#B9C8B0", "metal"), gem="#8FF0B8")
    head_wings(m, Mat("#F4FBF4", "feather"), "#8FD8A8", 4, 8)
    for s in (-1, 1):
        for i in range(3):                                                  # ribbons of wind at the back
            m.box("body", -1, 0, -.25, 2, 14 - i * 2, .5, Mat("#BFF0D0", "glow"), rot=(28 + i * 16, 0, -s * (16 + i * 16)), pivot=(s * 2, 2 + i, 2.6), key=f"wr{i}")
    blade(m, "right_arm", Mat("#C8E8D4", "metal"), Mat("#C89A34", "gold"), 18, 3.5, edge="#F4FFF8")
    return m


def robe_of_yuen():
    m = worn("armor_robe_of_yuen")

    def petals(face, x, y, w, h, c):
        k = (x * 5 + y * 3) % 23
        return (*shift("#F6B8CC", 1), 255) if k in (0, 5) else (*shift("#FFFFFF", 1), 255) if k == 3 else c
    kim, obi = Mat("#7A3FA0", "cloth", trim="#F6B8CC"), Mat("#22202C")
    m.box("body", -4, 0, -2, 8, 12, 4, kim, .4, fn=petals, decals=[("front", 5, 0, ["W....W", ".W..W.", "..WW.."], {"W": "#FFFFFF"})])
    m.box("body", -4, 5, -2, 8, 5, 4, obi, .8)
    m.box("body", -4, 7, -2, 8, 1, 4, Mat("#F6F2EA"), 1)
    bow_knot(m, obi, 0, 6.5, 3.6, 4, tails=10)
    skirt(m, kim, 10, 6, 14, 9, 4.2)
    for b, s in (("right_arm", -1), ("left_arm", 1)):
        m.box(b, -3 if s < 0 else -1, -2, -2, 4, 7, 4, kim, .45, fn=petals, key="ysl")
        m.box(b, -3 if s < 0 else -1, 5, -2, 4, 6, 6, kim, .5, fn=petals, key="ysw")
    leggings(m, Mat("#F6F2EA"), 7, 4.5, .28)
    leggings(m, Mat("#C8323A"), 11, 1, .5)
    m.box("head", -5.5, -7.5, -1, 2, 3, 3, Mat("#F6B8CC", "wool"))
    m.box("head", -5, -5, 0, .5, 5, 1, Mat("#E9B93F", "gold"))
    b = polearm(m, "right_arm", Mat("#22202C", "wood"), 34, 21)
    m.box(b, -1.5, -34, -.5, 4, 13, 1, Mat("#DDE6F2", "metal"), fn=lambda f, x, y, w, h, c: None if f in ("front", "back") and y < (x if f == "front" else w - 1 - x) else c)
    m.box(b, -1.5, -22, -1, 3, 1.5, 2, GOLD)
    return m


def thousand_arms():
    m = worn("armor_thousand_arms")
    gold, w = Mat("#E9C25A", "gold"), Mat("#F6F2EA", "cloth", trim="#C8323A")
    chest(m, w, 0, 12)
    bust(m, gold, 0, 4, .8)
    belt(m, Mat("#C8323A"), 9, 2)
    skirt(m, w, 10.5, 11, 13, 9, 4.2)
    pauldron(m, gold, 2, 5.5)
    sleeves(m, gold, 5, 5, .5)
    leggings(m, w, 0, 6)
    boots(m, gold, 5, .45)
    tiara(m, gold, gem="#FF6A5A")
    for i, x in enumerate((-3, 0, 3)):
        spike(m, "#E9C25A", x, -7.5, -4, (4, 6, 4)[i], 1.5, (4, 0, x * 6), pattern="gold")
    ring(m, "body", gold, 7, -3, 16, (3, 1, 1.5), z=5, tilt=(90, 0, 0))     # a halo behind, and a fan of golden arms with swords
    steel = Mat("#E8EEF6", "metal")
    for s in (-1, 1):
        nm = f"wing_{'r' if s < 0 else 'l'}"
        m.bone(nm, (s * 1.5, 4, 3), (0, -20 * s, 0), "body")
        for i in range(6):
            a = 24 + i * 22
            m.box(nm, -1, -9, -1, 2, 9, 2, gold, rot=(0, 0, s * a), pivot=(0, 0, i * .3), key="tar")
            m.box(nm, -1.25, -11, -1.25, 2.5, 2.5, 2.5, Mat("#F6D88A", "skin"), rot=(0, 0, s * a), pivot=(0, 0, i * .3), key="tha")
            m.box(nm, -2, -12, -.5, 4, 1, 1, Mat("#C8323A", "metal"), rot=(0, 0, s * a), pivot=(0, 0, i * .3), key="tgd")
            m.box(nm, -.75, -22, -.25, 1.5, 10, .5, steel, rot=(0, 0, s * a), pivot=(0, 0, i * .3), key="tsw")
    for a in ("right_arm", "left_arm"):
        blade(m, a, steel, Mat("#C8323A", "metal"), 15, 2)
    return m


def seduction():
    m = worn("armor_seduction")
    blk, w, pink = Mat("#26222E"), Mat("#FFFFFF", "wool"), Mat("#E8507A")
    chest(m, blk, 0, 12)
    m.box("body", -3, 1, -2.9, 6, 5, .5, Mat("#FBF8F4"))
    m.box("body", -4, -.5, -2, 8, 1.5, 4, w, .7)
    m.box("body", -1, 0, -3.6, 2, 2, 1, pink)
    skirt(m, blk, 10, 8, 24, 10, 4.2)
    skirt(m, w, 17, 1.5, 24, 10, 7.2)
    m.box("body", -3.5, 0, -.25, 7, 7.5, .5, Mat("#FBF8F4", "cloth", trim="#E8507A"), rot=(-23, 0, 0), pivot=(0, 10, -3.2),
          decals=[("front", 4, 4, [".H.H.", "HHHHH", ".HHH.", "..H.."], {"H": "#E8507A"})])
    bow_knot(m, Mat("#FBF8F4"), 0, 10, 3.4, 3, tails=7)
    sleeves(m, blk, -2, 4, .7)
    sleeves(m, Mat("#D9A63A", "gold"), 5, 5, .45)
    for b, s in (("right_arm", -1), ("left_arm", 1)):                       # heart guards at the elbows
        m.box(b, -1.5, -1.5, -.5, 3, 3, 1, pink, rot=(0, s * 90, 45), pivot=(s * 3.2, 4.5, 0), key="heg")
        m.box(b, -.5, 0, -.25, 1, 6, .5, pink, rot=(12, 0, s * -14), pivot=(s * 2, 9, 1.5), key="hrb")
    leggings(m, Mat("#FBF8F4"), 0, 8, .28)
    boots(m, blk, 8, .45, pink)
    m.box("head", -4.5, -9.5, -2.5, 9, 2, 1.5, w)
    m.box("head", -1.5, -10, -3, 3, 2, 1, pink)
    blade(m, "right_arm", Mat("#FFE08A", "gold"), pink, 17, 2, edge="#FFF6D0")
    return m


def clear_heart():
    m = worn("clothing_clear_heart")
    m.box("body", -4, 0, -2, 8, 8, 4, Mat("#F6F2E8", "bandage"), .35)
    red = Mat("#B3262B")
    flame = ["F..F..F..F", "FF.FF.FF.F", "FFFFFFFFFF"]
    belt(m, Mat("#F6F2E8"), 8, 2)
    bow_knot(m, Mat("#F6F2E8"), 0, 9, -2.9, 1.5, tails=4)
    chest(m, red, 10, 2, .5)

    def hak(face, x, y, w, h, c):
        if face in ("top", "bottom"):
            return c
        if y > h - 7 + (x * 5 % 4) - (3 if x % 5 == 2 else 0):
            return (*shift("#F5A52E" if y < h - 2 else "#FFD86A", 1), 255)
        return (*shift(c[:3], .86), 255) if x % 4 == 0 else c
    for b in ("right_leg", "left_leg"):                                     # wide hakama with flames at the hem
        m.box(b, -2, 0, -2, 4, 4, 4, red, .6, key="ck1")
        m.box(b, -2.5, 3, -3, 5, 8, 6, red, .3, fn=hak, key="ck2")
    m.box("head", -4, -6.5, -4, 8, 1, 8, Mat("#4E9A5A"), .6, fn=lambda f, x, y, w, h, c: None if f in ("top", "bottom") else c)
    for s in (-1, 1):
        m.box("head", -.5, 0, -.25, 1, 7, .5, Mat("#4E9A5A"), rot=(20, 0, s * 16), pivot=(s * .5, -6, 4.6), key="chb")
    m.box("body", -4, 0, -2, 8, 8, 4, Mat("#F6F2E8"), .36, fn=lambda f, x, y, w, h, c: None)
    sleeves(m, Mat("#F6F2E8", "bandage"), 5, 4, .25)
    blade(m, "right_arm", Mat("#F28AB8", "metal"), Mat("#22202C", "metal"), 19, 1.5, edge="#FFE4F2")
    blade(m, "left_arm", Mat("#E8EEF6", "metal"), Mat("#22202C", "metal"), 17, 1.5)
    return m


ALL = [heavens_wheel, black_wing, flame_empress, lightning_empress, sea_empress, adamantine, morning_star, purgatory, ataraxia,
       nakagami, armadura_fairy, heart_kreuz, piercing, rabbit, giants, wind_god, robe_of_yuen, thousand_arms, seduction, clear_heart]


def dummy(hair_col="#B3262B", slim=False):
    """A plain player for the previews."""
    m = rig(Model("dummy"), slim=slim)
    m.slim = slim
    head(m, SKIN, eyes("#5A3A24") + mouth("small") + brows("#7A1A1E"))
    hair(m, hair_col, fringe=lambda x: [9, 7, 6, 5, 5, 4, 4, 4][x], side=14, back=16, grow=.4)
    torso(m, Mat("#8890A0"))
    arms(m, Mat("#8890A0"), Mat(SKIN, "skin"), 6, 4)
    legs(m, Mat("#5A6070"))
    return m
