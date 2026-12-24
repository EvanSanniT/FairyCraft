"""Star Dress: the outfits a Celestial mage wears when a Zodiac spirit lends its power, one per gold key."""

from __future__ import annotations

import math

from figure import *
from requip import (belt, blade, boots, bow_knot, bust, chest, hand, head_wings, leggings, pauldron, polearm, ring, skirt, sleeves,
                    spikes, tiara, worn)
from spirits import GOLD, STEEL
from voxkit import Mat, shift

BLACK = Mat("#1F1C28", "cloth", trim="#E9B93F")
WHITE = Mat("#FBF8F4")


def sigil(m, col="#FFE07A"):
    """Every Star Dress carries a glowing star at the breast."""
    m.box("body", -1, -1, -.25, 2, 2, .5, Mat(col, "glow"), rot=(0, 0, 45), pivot=(0, 2, -3), glow=True)
    m.box("body", -1, -1, -.25, 2, 2, .5, Mat("#FFF6D0", "glow"), pivot=(0, 2, -3.05), glow=True)


def leo():
    m = worn("star_dress_leo")
    chest(m, BLACK, 0, 12, .4)
    belt(m, Mat("#E9B93F", "cloth"), 8, 3, .75)
    skirt(m, BLACK, 10, 12, 15, 10, 4.2)
    skirt(m, Mat("#2E2A3A", "wool"), 10, 6, 28, 10, 4.4)
    bow_knot(m, Mat("#E9B93F"), 0, 9, 3.4, 3.5, tails=11)
    m.box("body", -4, -.5, -2, 8, 1, 4, GOLD, .6)
    sleeves(m, BLACK, 4, 6, .35)
    leggings(m, Mat("#1F1C28"), 0, 7)
    boots(m, Mat("#1F1C28", "leather"), 6, .4, GOLD)
    mane = Mat("#F08A2C", "hair")
    for i in range(9):                                                      # a lion's mane for a collar
        a = -120 + i * 30
        spike(m, "#F08A2C", math.sin(math.radians(a + 180)) * 3.6, .5, math.cos(math.radians(a + 180)) * 2.8, 5, 3, (-58, a, 0), bone="body", flat=.5, tip="#F9B95A")
    m.box("head", 3.6, -8.5, -1, 2.5, 2.5, 2.5, Mat("#1F1C28", "wool"))
    for s, b in ((-1, "right_arm"), (1, "left_arm")):
        m.box(b, -2.5, -1, -2.5, 5, 4, 5, Mat("#FFE27A", "glow"), glow=True, pivot=(s, 9, 0), rot=(0, 0, 0), key="reg")
    sigil(m)
    return m


def aries():
    m = worn("star_dress_aries")
    wool, pink = Mat("#FFF7F0", "wool"), Mat("#F59AB5", "wool")
    chest(m, Mat("#F7C6D3"), 0, 12)
    bust(m, wool, 0, 5, .8)
    m.box("body", -4, -2, -2, 8, 2.5, 4, pink, 1)                           # scarf
    m.box("body", -1.25, 0, -.5, 2.5, 9, 1, pink, rot=(-6, 0, 8), pivot=(2, 0, -3.4))
    skirt(m, pink, 9, 5, 34, 10, 4.2, depth=1.5)
    skirt(m, wool, 12, 5, 26, 10, 6.6, depth=1.5)
    sleeves(m, wool, 5, 5, .9)

    def stripe(face, x, y, w, h, c):
        return (*shift("#F59AB5", 1), 255) if y % 4 < 2 else c
    for b in ("right_leg", "left_leg"):
        m.box(b, -2, 0, -2, 4, 10, 4, WHITE, .28, fn=stripe, key="ast")
        m.box(b, -2, 9, -2, 4, 3, 4, wool, .6, key="abt")
    horn = Mat("#C99A62", "wood")
    for s in (-1, 1):
        for i in range(7):
            a, r, t = math.radians(-40 + i * 46), 2.7 - i * .16, max(1, round((2.2 - i * .2) * 2) / 2)
            m.box("head", -t / 2, -t / 2, -t / 2, t, t, t, horn, rot=(math.degrees(a), 0, 0), pivot=(s * (5.2 + i * .12), -5.5 - math.cos(a) * r, math.sin(a) * r))
    sigil(m)
    return m


def aquarius():
    m = worn("star_dress_aquarius")

    def zig(face, x, y, w, h, c):
        return (*shift("#EAF4FF", 1), 255) if face not in ("top", "bottom") and (y + abs(x % 8 - 4)) % 6 < 2 else c
    blue = Mat("#2A6FC8", "cloth", trim="#E9B93F")
    m.box("body", -4, 0, -2, 8, 12, 4, blue, .4, fn=zig)
    belt(m, GOLD, 9, 1)
    skirt(m, Mat("#58B4EA", "scale", trim="#FFFFFF"), 10, 7, 20, 10, 4.2)
    fin = Mat("#8FD8F6", "feather")
    for i in range(7):
        a = -90 + i * 30
        m.box("body", -2, 0, -.25, 4, 13, .5, fin, rot=(16, a, 0), pivot=(math.sin(math.radians(a)) * 4.6, 10, math.cos(math.radians(a)) * 3.4), key="qfn")
    sleeves(m, Mat("#58B4EA", "scale", trim="#E9B93F"), 5, 5, .4)
    leggings(m, Mat("#2A6FC8", "scale"), 0, 12, .28)
    boots(m, Mat("#E9B93F", "gold"), 10, .4)
    tiara(m, GOLD, gem="#5AD8FF")
    for s in (-1, 1):
        for i, a in enumerate((40, 66, 92)):
            m.box("head", -1, -6 + i, -.25, 2, 6 - i, .5, fin, rot=(-10, s * 40, s * a), pivot=(s * 4.4, -4.5 + i * .8, 0), key=f"qhf{i}")
    ring(m, "body", Mat("#7FE0FF", "glow"), 10, 9, 20, (3, 1, 1), tilt=(14, 0, 8))
    sigil(m, "#7FE0FF")
    return m


def taurus():
    m = worn("star_dress_taurus")

    def cow(face, x, y, w, h, c):
        return (*shift("#2A2628", 1), 255) if math.sin(x * .7 + 1) + math.sin(y * .55 + 2) + math.sin((x + y) * .4) > .9 else c
    hide = Mat("#F6F2EA", "fur")
    m.box("body", -4, 0, -2, 8, 10, 4, hide, .4, fn=cow)
    for b, x in (("right_arm", -3), ("left_arm", -1)):
        m.box(b, x, -2, -2, 4, 7, 4, hide, .4, fn=cow, key="tcw")
        m.box(b, x, 6, -2, 4, 5, 4, Mat("#5A3820", "leather"), .5, key="tgl")
        m.box(b, x, 6, -2, 4, 1, 4, GOLD, .7, key="tgr")
    belt(m, Mat("#7A4B2A", "leather"), 9.5, 2)
    m.box("body", -1.5, 9.25, -3.6, 3, 2.5, 1, GOLD)
    m.box("left_leg", -2, 0, -2, 4, 7, 4, hide, .4, fn=cow, key="tpl")      # one leg covered, one bare
    m.box("right_leg", -2, 0, -2, 4, 2, 4, hide, .4, fn=cow, key="tps")
    boots(m, Mat("#5A3820", "leather"), 6, .45, GOLD)
    for s in (-1, 1):
        m.box("head", 0 if s > 0 else -3, -1, -1, 3, 2, 2, Mat("#E8DCC0", "wood"), rot=(0, 0, s * -12), pivot=(s * 4.4, -6.5, 0), key="thn")
        spike(m, "#E8DCC0", s * 7, -6.6, 0, 5, 2, (0, 0, s * 8), pattern="wood")
    n = hand(m)                                                             # a whip, as in the show
    prev, piv = n, (0, 0, 0)
    for i, a in enumerate((70, -16, -18, 26, 30, 30)):
        b = f"{n}_{i}"
        m.bone(b, piv, (a, 0, 0), prev)
        m.box(b, -.5, -4, -.5, 1, 4.25, 1, Mat("#6B4226", "leather"))
        prev, piv = b, (0, -4, 0)
    sigil(m)
    return m


def cancer():
    m = worn("star_dress_cancer")
    red = Mat("#C8362F", "cloth", trim="#E9B93F")

    def wave(face, x, y, w, h, c):
        return (*shift("#F6D7A8", 1), 255) if (x + y * 2) % 17 == 0 else c
    m.box("body", -4, 0, -2, 8, 12, 4, red, .4, fn=wave)
    belt(m, Mat("#22202C"), 7, 3)
    bow_knot(m, Mat("#22202C"), 0, 8, 3.4, 3, tails=8)
    for z, r in ((-2.8, -6), (2.8, 6)):
        m.box("body", -3.5, 0, -.25, 7, 12, .5, red, fn=wave, rot=(r, 0, 0), pivot=(0, 10, z))
    for b, x in (("right_arm", -3), ("left_arm", -1)):
        m.box(b, x, 3, -2, 4, 7, 5, red, .5, fn=wave, key="csw")
    leggings(m, Mat("#22202C"), 5, 6)
    boots(m, Mat("#8C2F1E", "leather"), 9, .4)
    claw = "#E4672F"
    for s in (-1, 1):
        spike(m, claw, s * 3.8, -7.5, 1, 5.5, 2.5, (-10, 0, s * 26), pattern="metal", hook=0, tip="#FFB07A")
        spike(m, claw, s * 5, -6, 1, 5, 2, (-10, 0, s * 66), pattern="metal", tip="#FFB07A")
        for i in range(3):
            nm = f"crab{i}{'r' if s < 0 else 'l'}"
            m.bone(nm, (s * 2, 2 + i * 2.6, 2.4), (0, s * -28, s * (-32 + i * 30)), "body")
            m.box(nm, 0 if s > 0 else -7, -.75, -.75, 7, 1.5, 1.5, Mat(claw, "metal"), key="ck")
            m.bone(nm + "b", (s * 6.6, 0, 0), (0, s * 28, s * 62), nm)
            m.box(nm + "b", 0 if s > 0 else -7, -.5, -.5, 7, 1, 1, Mat("#B8431E", "metal"), key="ck2")
    for a in ("right_arm", "left_arm"):
        blade(m, a, Mat("#E8EEF6", "metal"), Mat("#E4672F", "metal"), 14, 2)
    sigil(m)
    return m


def virgo():
    m = worn("star_dress_virgo")
    vio, frill = Mat("#5A3F8C"), Mat("#FFFFFF", "wool")
    chest(m, vio, 0, 12)
    m.box("body", -4, -.5, -2, 8, 1.5, 4, frill, .7)
    m.box("body", -3, 1, -2.9, 6, 6, .5, WHITE)
    bow_knot(m, Mat("#F28BB5"), 0, .8, -3.4, 1.5, tails=3)
    skirt(m, vio, 9.5, 8, 26, 10, 4.2)
    skirt(m, frill, 16.5, 1.5, 26, 10, 7.4)
    m.box("body", -3.5, 0, -.25, 7, 8, .5, WHITE, rot=(-25, 0, 0), pivot=(0, 9.6, -3.2),
          decals=[("front", 5, 4, ["V..V", "VV.V", "V.VV", "V..V", "...V"], {"V": "#F28BB5"})])
    bow_knot(m, WHITE, 0, 9.5, 3.4, 3, tails=8)
    sleeves(m, vio, -2, 4, .7)
    iron = Mat("#8790A0", "metal")
    sleeves(m, iron, 7, 2, .7)
    for b, s in (("right_arm", -1), ("left_arm", 1)):
        for i in range(4):
            m.box(b, -.5 if i % 2 else -1, 8.5 + i * 1.75, -1 if i % 2 else -.5, 1 if i % 2 else 2, 2, 2 if i % 2 else 1, iron, pivot=(s * .5, 0, 2.6), rot=(0, 0, 0), key=f"vch{i % 2}")
    leggings(m, WHITE, 0, 10)
    boots(m, Mat("#1B1820", "leather"), 9.5, .4)
    m.box("head", -4.5, -9.5, -2.5, 9, 2, 1.5, frill)
    m.box("head", -3, -10.5, -2, 6, 1.5, 1, frill)
    sigil(m, "#FFB0D8")
    return m


def libra():
    m = worn("star_dress_libra")
    vio, cloth = Mat("#7A3FB0", "cloth", trim="#E9B93F"), Mat("#E7B94A", "cloth", trim="#7A3FB0", trim_px=3)
    chest(m, vio, 0, 12)
    m.box("body", -4, -.5, -2, 8, 1.5, 4, GOLD, .7)
    belt(m, GOLD, 9, 1.5)
    for z, r in ((-2.9, -8), (2.9, 8)):
        m.box("body", -2.5, 0, -.25, 5, 13, .5, cloth, rot=(r, 0, 0), pivot=(0, 10, z))
    for b in ("right_leg", "left_leg"):
        m.box(b, -2, 0, -2, 4, 9, 4, Mat("#A987D8"), .7, key="ltr")
        m.box(b, -2, 9, -2, 4, 1, 4, GOLD, .6, key="lan")
    sleeves(m, GOLD, 1, 1, .5)
    sleeves(m, GOLD, 8, 1, .5)
    tiara(m, GOLD, gem="#C88AFF")
    for s in (-1, 1):
        m.box("head", -1.75, -1.75, -1.75, 3.5, 3.5, 3.5, Mat("#2F2A3C", "hair"), rot=(0, 0, s * 20), pivot=(s * 4.2, -8, 1.5), key="lbn")
        nm = f"wpn_{'r' if s < 0 else 'l'}"
        m.bone(nm, (-1 if s < 0 else 1, 10, -.5), (0, 0, 0), "right_arm" if s < 0 else "left_arm")
        for i in range(3):
            m.box(nm, -.25, 0, -.25, .5, 8, .5, Mat("#F1D27A", "gold"), rot=(19, i * 120, 0), pivot=(0, 0, 0), key="pch")
        m.box(nm, -3, 7, -3, 6, 1, 6, GOLD, key="pan")
        m.box(nm, -2, 8, -2, 4, 1, 4, GOLD, key="pan2")
    ring(m, "body", Mat("#C88AFF", "glow"), 10, 10, 20, (3, .5, .5), tilt=(-12, 0, 10))
    sigil(m, "#D8B0FF")
    return m


def scorpio():
    m = worn("star_dress_scorpio")

    def stripe(face, x, y, w, h, c):
        return (*shift("#F4EFE8", 1.03 - .1 * y / max(1, h)), 255) if face not in ("top", "bottom") and x % 4 < 2 else c
    red, plate = Mat("#C8322E"), Mat("#C9A33A", "gold")
    m.box("body", -4, 0, -2, 8, 12, 4, red, .35, fn=stripe)
    for b in ("right_leg", "left_leg"):
        m.box(b, -2, 0, -2, 4, 8, 4, red, .3, fn=stripe, key="scl")
    pauldron(m, plate, 2, 5.5)
    sleeves(m, plate, 5, 5, .5)
    belt(m, plate, 9, 2)
    boots(m, plate, 6, .45)
    tiara(m, plate, gem="#FF6A5A")
    prev, piv = "body", (0, 10, 2.4)
    for i, a in enumerate((-75, 20, 30, 32, 34, 30)):                       # a chain tail that arches over the shoulder
        nm = f"tail{i}"
        m.bone(nm, piv, (a, 0, 0), prev)
        m.box(nm, -1.5, -4.5, -1.5, 3, 4.5, 3, Mat("#B9493A" if i % 2 else "#8C2F28", "metal"))
        prev, piv = nm, (0, -4.2, 0)
    spike(m, "#E9B93F", 0, -4, 0, 6, 2.5, (24, 0, 0), bone=prev, pattern="gold", hook=12)
    sigil(m, "#FFB45A")
    return m


def sagittarius():
    m = worn("star_dress_sagittarius")
    grn = Mat("#3E8E4E", "cloth", trim="#F0C846")
    chest(m, WHITE, 0, 12)
    bust(m, grn, 0, 9, .6)
    m.box("body", -1.5, 0, -2.9, 3, 8, .5, WHITE)
    for s in (-1, 1):                                                       # twin-tailed coat
        m.box("body", -2, 0, -.25, 4, 13, .5, grn, rot=(12, s * 14, s * -6), pivot=(s * 2.4, 9, 2.7))
    belt(m, Mat("#6B4226", "leather"), 9, 1.5)
    sleeves(m, WHITE, -2, 8, .3)
    sleeves(m, Mat("#6B4226", "leather"), 6, 4, .45)
    leggings(m, Mat("#F0E8D8"), 0, 5)
    boots(m, Mat("#6B4226", "leather"), 2, .4, Mat("#F0C846"))
    m.box("head", -4, -6.5, -4, 8, 1, 8, Mat("#C8362F"), .6, fn=lambda f, x, y, w, h, c: None if f in ("top", "bottom") else c)
    feather_wing(m, 1, Mat("#FFFFFF", "feather"), "#F0C846", 4.4, -6, 0, 3, 7, 1.5, 16, 20, bone="head", name="plume", yaw=60)
    m.bone("quiver", (3, 1, 3.6), (0, 0, 28), "body")
    m.box("quiver", -1.5, -2, -1.5, 3, 11, 3, Mat("#7A4B2A", "leather", top="#E9B93F"))
    for x, z in ((-1, -1), (.5, 0), (-.5, .75), (1, -.75)):
        m.box("quiver", x - .25, -6, z - .25, .5, 4, .5, Mat("#C9A574", "wood"))
        m.box("quiver", x - .75, -6.5, z - .25, 1.5, 2, .5, Mat("#F6F2EA", "feather"))
    n = hand(m, "left_arm")
    w = Mat("#E9B93F", "gold")
    m.box(n, -.5, -.5, -2, 1, 1, 4, Mat("#6B4226", "leather"))
    for s in (-1, 1):
        nm = f"{n}_{'a' if s < 0 else 'b'}"
        m.bone(nm, (0, 0, s * 2), (s * 16, 0, 0), n)
        m.box(nm, -.5, -.5, 0 if s > 0 else -5, 1, 1, 5, w)
        m.bone(nm + "t", (0, 0, s * 5), (s * -40, 0, 0), nm)
        m.box(nm + "t", -.5, -.5, 0 if s > 0 else -4, 1, 1, 4, w)
    sigil(m)
    return m


def capricorn():
    m = worn("star_dress_capricorn")
    vio, blk = Mat("#4A2A6A", "cloth", trim="#C9B4E8"), Mat("#1F1C28")
    chest(m, blk, 0, 12)
    bust(m, vio, 0, 5, .6)
    m.box("body", -4, -2, -2, 8, 2.5, 4, WHITE, .5, fn=lambda f, x, y, w, h, c: None if f == "front" and 5 < x < w - 6 else c)
    belt(m, Mat("#C9B4E8", "metal"), 9, 1)
    skirt(m, vio, 10, 6, 18, 10, 4.2)
    for s in (-1, 1):
        m.box("body", -2, 0, -.25, 4, 12, .5, blk, rot=(12, 0, s * -7), pivot=(s * 2.2, 10, 3))
    sleeves(m, blk, -2, 9, .35)
    sleeves(m, WHITE, 7, 3, .5)
    boots(m, WHITE, 2, .4, Mat("#4A2A6A"))
    horn = Mat("#6A5548", "wood")
    for s in (-1, 1):
        prev, piv, a = "head", (s * 3, -7.5, 0), (-22, 0, s * 14)
        for i, (t, ln) in enumerate(((2, 4), (1.5, 4), (1.5, 3.5), (1, 3))):
            nm = f"horn{i}{s}"
            m.bone(nm, piv, a, prev)
            m.box(nm, -t / 2, -ln, -t / 2, t, ln + .4, t, horn, key=f"cho{i}")
            prev, piv, a = nm, (0, -ln, 0), (-30, 0, s * 2)
    sigil(m, "#C9B4FF")
    return m


def gemini():
    m = worn("star_dress_gemini")
    a, b2 = "#2A2630", "#F0F4FA"

    def two(face, x, y, w, h, c):
        right = face == "right" or (face in ("front", "top", "bottom") and x < w / 2) or (face == "back" and x >= w / 2)
        return (*shift(a if right else b2, 1.05 - .15 * y / max(1, h)), 255)
    m.box("body", -4, 0, -2, 8, 12, 4, Mat(a), .4, fn=two)
    m.box("body", -4, -3, -2, 8, 3.5, 4, Mat(a), .7, fn=lambda f, x, y, w, h, c: None if f in ("front", "top", "bottom") else two(f, x, y, w, h, c))
    belt(m, Mat("#E8842C"), 9, 1.5)
    for i in range(10):
        an = i * 36 + 18
        col = Mat("#7FC4F2" if an < 180 else "#E8842C", "cloth", trim="#FFFFFF")
        m.box("body", -2.25, 0, -.5, 4.5, 8, 1, col, rot=(20, an, 0), pivot=(math.sin(math.radians(an)) * 4.2, 10, math.cos(math.radians(an)) * 2.6))
    m.box("right_arm", -3, 3, -2, 4, 7, 4, Mat(a), .4)
    m.box("left_arm", -1, 3, -2, 4, 7, 4, Mat(b2), .4)
    m.box("right_leg", -2, 0, -2, 4, 12, 4, Mat(b2), .35)
    m.box("left_leg", -2, 5, -2, 4, 7, 4, Mat(a, "leather"), .45)
    tiara(m, Mat("#7FC4F2", "metal"), -7.5, 2)
    for x, ln in ((-3.5, 3), (-1.75, 4.5), (0, 6), (1.75, 4.5), (3.5, 3)):  # a tall fan headdress
        m.box("head", -1, -ln, -.5, 2, ln, 1, Mat("#7FC4F2" if x < 0 else "#E8842C" if x else "#FFFFFF", "metal"), pivot=(x, -7, -4.2), rot=(0, 0, x * 5))
    for s in (-1, 1):
        m.bone(f"ant{s}", (s * 3, -8, 0), (-10, 0, s * 24), "head")
        m.box(f"ant{s}", -.5, -5, -.5, 1, 5, 1, Mat("#7FC4F2", "skin"))
        m.box(f"ant{s}", -1, -7, -1, 2, 2, 2, Mat("#FFE27A" if s > 0 else "#D8ECFF", "gem"))
    sigil(m, "#A8DCFF")
    return m


def pisces():
    m = worn("star_dress_pisces")

    def half(c1, c2):
        def fn(face, x, y, w, h, c):
            left = face == "left" or (face in ("front", "top") and x >= w / 2) or (face == "back" and x < w / 2)
            k = .9 if (x + (y // 2 % 2) * 2) % 4 == 3 else 1.04
            return (*shift(c1 if left else c2, k), 255)
        return fn
    wh, bk = "#F3F5FA", "#2B2C3C"
    m.box("body", -4, 0, -2, 8, 12, 4, Mat(wh, "scale"), .4, fn=half(wh, bk))
    belt(m, GOLD, 9, 1)
    for i in range(10):
        an = i * 36 + 18
        col = Mat("#F29BB0" if an < 180 else "#6F7FD0", "feather", trim="#FFFFFF")
        ln = 14 if 90 < an < 270 else 9
        m.box("body", -2.25, 0, -.25, 4.5, 14 if an < 90 or an > 270 else 8, .5, col, rot=(18, an, 0), pivot=(math.sin(math.radians(an)) * 4.3, 10, math.cos(math.radians(an)) * 2.8))
    m.box("right_arm", -3, 4, -2, 4, 6, 4, Mat(bk, "scale"), .4)
    m.box("left_arm", -1, 4, -2, 4, 6, 4, Mat(wh, "scale"), .4)
    m.box("right_leg", -2, 0, -2, 4, 12, 4, Mat(bk, "scale"), .3)
    m.box("left_leg", -2, 0, -2, 4, 12, 4, Mat(wh, "scale"), .3)
    for s, col in ((-1, "#6F7FD0"), (1, "#F29BB0")):
        b = "right_arm" if s < 0 else "left_arm"
        for i, (ln, a) in enumerate(((8, 40), (7, 66), (5, 92))):
            m.box(b, -1.25, -ln, -.25, 2.5, ln, .5, Mat(col, "feather"), rot=(0, 0, s * a), pivot=(s * 2, -1.5 + i * .5, .3 * i))
            m.box("head", -1, -6 + i, -.25, 2, 6 - i, .5, Mat(col, "feather"), rot=(-10, s * 40, s * (30 + i * 26)), pivot=(s * 4.4, -5 + i * .8, 0))
    b = polearm(m, "right_arm", GOLD, 32, 20)
    for x in (-2.5, 0, 2.5):
        m.box(b, x - .5, -28 if x == 0 else -26, -.5, 1, 8 if x == 0 else 6, 1, Mat("#DDEBFA", "metal"))
    m.box(b, -3, -21, -.75, 6, 1.5, 1.5, GOLD)
    sigil(m, "#A8E0FF")
    return m


ALL = [aries, taurus, gemini, cancer, leo, virgo, libra, scorpio, sagittarius, capricorn, aquarius, pisces]
