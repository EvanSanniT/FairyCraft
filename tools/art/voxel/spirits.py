"""The Celestial spirits, recognisable from the show but built and painted here from scratch as voxel figures."""

from __future__ import annotations

import math

from figure import *
from voxkit import Mat, Model, shift

GOLD = Mat("#E9B93F", "gold")
SILVER = Mat("#CBD3DF", "metal")
STEEL = Mat("#AEB8C8", "metal")
INK = "#1E1A24"


def leo():
    m = rig(Model("leo"), slim=False)
    m.slim = False
    suit, shirt, pants = Mat("#25232F", "cloth", trim="#17161F"), Mat("#E8E3DC"), Mat("#201F2A")
    head(m, SKIN, eyes("#7A5A2A") + brows("#B5602A", 5, True) + glasses("#4FA3D8", "#1D2740") + mouth("grin"))
    orange, light = "#F08A2C", "#F9A945"
    hair(m, orange, fringe=lambda x: [7, 5, 6, 4, 3, 5, 4, 3][x], side=11, back=16)
    # the mane: flat pointed blades of hair sweeping out and back round the head, and two that stand like ears
    for s in (-1, 1):
        spike(m, orange, s * 2.4, -7.5, -.5, 6.5, 4, (-4, 0, s * 14), flat=.6, hook=-6, tip=light)
        for y, z, ln, rx, rz in ((-6.5, .5, 8.5, -24, 50), (-4.5, 1.5, 9, -34, 76), (-2.5, 1.5, 8.5, -34, 104), (-.5, 1, 7, -28, 132),
                                 (-6.5, 3, 8, -66, 30), (-3.5, 3.5, 8.5, -88, 34), (-1, 3.5, 8, -118, 30)):
            spike(m, orange, s * 3, y, z, ln, 5, (rx, 0, s * rz), flat=.5, hook=8, tip=light)
    for y, ln, rx in ((-7.5, 7, -40), (-5.5, 8, -72), (-3, 8, -100), (-.5, 7.5, -130)):
        spike(m, orange, 0, y, 3, ln, 5, (rx, 0, 0), flat=.5, hook=8, tip=light)
    art = ["...WWWWWWWW...", "...WWWRRWWW...", "....WWRRWW....", "....WWRRWW....", ".....WRRW.....", ".....WRRW.....", "......RR......",
           "......RR......", "......b......."]
    torso(m, suit, decals=[("front", 1, 0, art, {"W": "#EFEAE2", "R": "#C2303A", "b": "#E9B93F"})])
    # open jacket: lapels and tails standing off the body
    for s in (-1, 1):
        m.box("body", -1.25, 0, -.25, 2.5, 13, .5, suit, rot=(-3, s * 6, s * -3), pivot=(s * 3, 0, -2.4))
        m.box("body", -2, 0, -.25, 4, 6, .5, suit, rot=(8, 0, s * -4), pivot=(s * 2, 11, 2.2))
    arms(m, suit, Mat(SKIN, "skin"), 10, 4)
    both(m, "arm", lambda b, s: (cuff(m, b, 7, 1, shirt, .25, 4),
                                 m.box(b, (-3 if s < 0 else -1), 9.25, -2, 4, .5, 4, GOLD, .2)))
    for b in ("right_arm", "left_arm"):                                     # Regulus: only lit while he strikes
        x = -1 if b == "right_arm" else 1
        m.bone(f"atk_{b}", (x, 9, 0), (0, 0, 0), b)
        m.box(f"atk_{b}", -2.5, -2, -2.5, 5, 5, 5, Mat("#FFE27A", "glow"), glow=True)
        for a in range(0, 360, 60):
            spike(m, "#FFC83A", math.sin(math.radians(a)) * 2, 0, math.cos(math.radians(a)) * 2, 6, 2.5, (-150, a, 0), bone=f"atk_{b}", glow=True, tip="#FFF6D0")
    legs(m, pants, Mat("#15141B", "leather"), 9)
    m.box("body", -4, 10.5, -2, 8, 1.5, 4, Mat("#C9B48A", "leather", accent=None), .15)
    m.scale = 1.05
    return m


def aries():
    m = rig(Model("aries"))
    wool, pink = Mat("#FFF7F0", "wool"), "#F59AB5"
    head(m, SKIN, eyes("#8A5A3A") + brows("#D06C8C") + mouth("small") + blush("#F7A3A8", 11))
    hair(m, pink, fringe=lambda x: [8, 6, 5, 4, 5, 6, 4, 5][x], side=13, back=16)
    for x, z, ln, r in ((-4, 1, 5, 14), (4, 1, 5, -14), (-3, 3.8, 5.5, 8), (0, 4.2, 6, 0), (3, 3.8, 5.5, -8)):
        lock(m, pink, x, -2.5, z, 3, ln, 2, (10 if z > 3 else 0, 0, r))
    horn = Mat("#C99A62", "wood")
    for s in (-1, 1):                                       # curled horns: a ring of short blocks
        for i in range(7):
            a = math.radians(-40 + i * 46)
            r = 2.7 - i * .16
            t = 2.2 - i * .2
            t = max(1, round(t * 2) / 2)
            m.box("head", -t / 2, -t / 2, -t / 2, t, t, t, horn, rot=(math.degrees(a), 0, 0),
                  pivot=(s * (5 + i * .12), -5.5 - math.cos(a) * r, math.sin(a) * r))
    torso(m, wool, wool, True)
    m.box("body", -4, 0, -2, 8, 5, 4, wool, .6)
    m.box("body", -1, -.5, -3, 2, 2, 1, Mat("#F06A8A", "gem"))
    skirt(m, wool, 8, 7, 26, 9, 3.6, depth=1.5)
    for i in range(10):                                     # puffs along the hem and shoulders
        a = i * math.pi / 5
        m.box("body", -1.5, -1.5, -1.5, 3, 3, 3, wool, rot=(0, math.degrees(a), 0), key="puff",
              pivot=(math.sin(a) * 6.6, 14.6, math.cos(a) * 5.4))
    skin = Mat(SKIN, "skin")
    arms(m, skin, None, 12)
    both(m, "arm", lambda b, s: (cuff(m, b, 5, 4, wool, .7), cuff(m, b, -2, 2, wool, .7)))
    legs(m, skin, Mat("#F7C6D3"), 9)
    both(m, "leg", lambda b, s: cuff(m, b, 6, 4, wool, .7))
    m.scale = .92
    return m


def aquarius():
    m = rig(Model("aquarius"), y=-3)
    m.bones.pop("right_leg"), m.bones.pop("left_leg")
    blue = "#58B4EA"
    skin = Mat(SKIN, "skin")
    head(m, SKIN, eyes("#2F6FC4", white="#D8ECFF") + brows("#2C6CA8", 5, True) + mouth("flat"))
    hair(m, blue, fringe=lambda x: [9, 7, 6, 5, 4, 4, 3, 3][x], side=16, back=16)
    for x, z, ln, r, w in ((-4.3, -1.5, 9, 5, 2), (4.3, -1.5, 9, -5, 2), (-3, 3.6, 17, 6, 4), (0, 4.3, 19, 0, 4), (3, 3.6, 17, -6, 4)):
        lock(m, blue, x, -5, z, w, ln, 2, (7 if z > 3 else 0, 0, r))
    m.box("head", -4, -6.5, -4, 8, 1, 8, GOLD, .7)
    m.box("head", -1, -7.5, -5, 2, 2, 1, Mat("#4FD0F0", "gem"))
    top = Mat("#1F3F92", "cloth", trim="#E9B93F")
    mark = ["B..B..B.", ".BB.BB.B", "........", "B..B..B.", ".BB.BB.B"]
    m.box("body", -4, -3, -2, 8, 2, 4, skin, decals=[("front", 4, 0, mark, {"B": "#2A55A8"})])
    m.box("body", -4, -1, -2, 8, 4, 4, top, .15)
    m.box("body", -3, 3, -1.5, 6, 3, 3, skin)
    m.box("body", -3.5, 6, -2, 7, 1.5, 4, GOLD, .3)
    arms(m, skin, None, 12)
    both(m, "arm", lambda b, s: (cuff(m, b, 1, 1.5, GOLD, .3), cuff(m, b, 7, 1, GOLD, .3)))
    # the tail: bends forward, then curls back and up to a wide fluke
    scale = Mat("#2D63C8", "scale")
    m.bone("tail", (0, 6, 0), (-10, 0, 0), "body")
    m.box("tail", -3.75, 0, -2.25, 7.5, 6, 4.5, scale)
    m.bone("tail1", (0, 5.5, 0), (22, 0, 0), "tail")
    m.box("tail1", -3, 0, -2, 6, 6, 4, scale)
    m.bone("tail2", (0, 5.5, 0), (34, 0, 0), "tail1")
    m.box("tail2", -2.25, 0, -1.5, 4.5, 5, 3, scale)
    m.bone("tail3", (0, 4.5, 0), (38, 0, 0), "tail2")
    m.box("tail3", -1.5, 0, -1, 3, 4, 2, scale)
    fin = Mat("#7CC8F4", "feather")
    for s in (-1, 1):
        for i, (ln, a) in enumerate(((8, 62), (7.5, 40), (6, 20))):
            m.box("tail3", -1, 0, -.25, 2, ln, .5, fin, rot=(0, 0, -s * a), pivot=(s * .5, 3.5, 0), key=f"fl{i}")
    for s in (-1, 1):
        m.box("tail", -.25, 0, 0, .5, 5, 3, fin, rot=(-20, s * 30, 0), pivot=(s * 3.6, 1, 0))
    # the urn on her shoulder arm
    urn = Mat("#E3B04A", "gold")
    m.bone("urn", (-1, 9, -2), (62, 0, 12), "right_arm")
    m.box("urn", -3, -2, -3, 6, 6, 6, urn)
    m.box("urn", -2, -4, -2, 4, 2, 4, Mat("#3F78CF", "metal"))
    m.box("urn", -2.5, -5, -2.5, 5, 1, 5, urn)
    m.box("urn", -2, 4, -2, 4, 1.5, 4, urn)
    m.box("urn", -1.5, -5.25, -1.5, 3, .5, 3, Mat("#8FE4FF", "glow"), glow=True)
    m.hover, m.scale = 2.0, 1.06
    return m


def taurus():
    m = rig(Model("taurus"), slim=False)
    m.bones["right_arm"].pivot, m.bones["left_arm"].pivot = (-8, 0, 0), (8, 0, 0)
    m.bones["head"].pivot = (0, -2, -1)
    hide = Mat("#F4F0E8", "fur")
    black = shift("#2A2628", 1)
    def cow(seed):
        def fn(face, x, y, w, h, c):
            v = math.sin(x * .55 + seed) + math.sin(y * .42 + seed * 2.1) + math.sin((x + y) * .31 + seed * .7)
            return (*shift(black, 1.05 - .15 * y / h), 255) if v > .95 else c
        return fn
    m.box("body", -7, -2, -3.5, 14, 8, 7, hide, fn=cow(1.2))
    m.box("body", -5.5, 6, -2.5, 11, 5, 5, hide, fn=cow(3.3), decals=[("front", 5, 1, ["....LL....", "LLLLLLLLLL", "....LL....", "LLLLLLLLLL"], {"L": "#CFC6BA"})])
    m.box("body", -5.5, 10.5, -3, 11, 3, 6, Mat("#1D1A20", "leather"))
    m.box("body", -5.5, 10, -3, 11, 1.5, 6, Mat("#7A4B2A", "leather"), .25)
    m.box("body", -1.5, 9.5, -3.75, 3, 2.5, 1, GOLD)
    m.box("body", -1, 0, -.5, 2, 15, 1, Mat("#6B4226", "leather"), rot=(0, 0, 42), pivot=(5.5, -2, -3.6))   # the strap of his axe
    head(m, "#F4F0E8", [])
    m.bones["head"].boxes[-1].mat = hide
    m.bones["head"].boxes[-1].decals = [("front", 0, 0, ["KKKKKK..", "KKKKK...", "KKKK....", "KKK.....", "KK......", "K......."], {"K": "#2A2628"})] \
        + eyes("#3A2A22", y=5) + brows("#2A2628", 3, True)
    m.box("head", -3, -4, -7, 6, 4, 3, Mat("#EBA9A0", "skin"), decals=[("front", 2, 2, ["KK....KK", "KK....KK"], {"K": "#6B3A38"}),
                                                                   ("front", 3, 6, ["KKKKKK"], {"K": "#8C4C48"})])
    m.box("head", -1.5, -1.5, -8, 3, 2, 1, GOLD, fn=lambda f, x, y, w, h, c: None if f in ("front", "back") and 1 < x < w - 2 and y < h - 1 else c)
    horn = Mat("#E8DCC0", "wood")
    for s in (-1, 1):
        m.box("head", 0 if s > 0 else -4, -1.25, -1.25, 4, 2.5, 2.5, horn, rot=(0, 0, s * -12), pivot=(s * 4, -7, 0))
        spike(m, "#E8DCC0", s * 7.6, -7.4, 0, 6, 2.5, (12, 0, s * 8), pattern="wood")
        m.box("head", 0 if s > 0 else -4, -1, -.5, 4, 2, 1, hide, rot=(0, 0, s * 18), pivot=(s * 4, -4.5, 0), fn=cow(5))
    for b, x in (("right_arm", -4), ("left_arm", -1)):
        m.box(b, x, -2.5, -2.5, 5, 7, 5, hide, fn=cow(2 if x < -2 else 4))
        m.box(b, x + .5, 4.5, -2, 4, 4, 4, hide)
        m.box(b, x, 8, -2.5, 5, 4, 5, Mat("#5A3820", "leather", top="#E9B93F"))
    for b in ("right_leg", "left_leg"):
        m.box(b, -2.5, 0, -2.5, 5, 6, 5, hide, fn=cow(6 if b[0] == "r" else 8))
        m.box(b, -2.5, 6, -2.5, 5, 6, 5, Mat("#5A3820", "leather", top="#E9B93F"), .15)
    m.bones["right_leg"].pivot, m.bones["left_leg"].pivot = (-3, 12, 0), (3, 12, 0)
    # the great double axe in his right hand
    m.bone("axe", (-1.5, 10, 0), (78, 0, 0), "right_arm")
    m.box("axe", -.75, -20, -.75, 1.5, 32, 1.5, Mat("#6B4226", "wood"))
    blade = Mat("#C9D2DE", "metal")
    def crescent(face, x, y, w, h, c):
        if face in ("front", "back"):
            k = x if face == "front" else w - 1 - x
            cy = abs(y - h / 2 + .5)
            if cy > h * .28 + k * .5:
                return None
            if k >= w - 2:
                return (*shift("#F3F7FC", 1), 255)
        return c
    m.box("axe", 0, -6, -.5, 6.5, 12, 1, blade, rot=(0, 0, 0), pivot=(.5, -15, 0), fn=crescent, key="axeb")
    m.box("axe", 0, -6, -.5, 6.5, 12, 1, blade, rot=(0, 180, 0), pivot=(-.5, -15, 0), key="axeb")
    m.box("axe", -1.25, -17.5, -1.25, 2.5, 5, 2.5, GOLD)
    m.box("axe", -1, 11, -1, 2, 2, 2, GOLD)
    m.scale = 1.12
    return m


def cancer():
    m = rig(Model("cancer"), slim=False)
    skin = Mat("#E9B98E", "skin")
    head(m, "#E9B98E", glasses("#2C4A3C", "#111318") + mouth("flat") + [("front", 7, 14, ["GG"], {"G": "#6A3A24"})])
    hair(m, "#3A2430", fringe=lambda x: 3, side=8, back=14)
    # cornrows gathered into two tufts that open like claws
    braid = "#C6452E"
    for x in (-3, -1, 1, 3):
        m.box("head", x - .5, -9, -4.5, 1, 1, 9, Mat(braid, "hair"))
    for s in (-1, 1):
        m.box("head", -1.5, -4, -1.5, 3, 4, 3, Mat(braid, "hair"), rot=(-24, 0, s * 30), pivot=(s * 2.5, -8, 2))
        n = f"head_{m.n}"
        m.box(n, -1, -4.5, -1.5, 2, 5, 2, Mat(braid, "hair"), rot=(30, 0, s * -10), pivot=(0, -3.5, -.5))
        m.box(n, -1, -3.5, -.5, 2, 4, 1.5, Mat("#E8694A", "hair"), rot=(-42, 0, s * -6), pivot=(0, -3.5, .8))
    shirt = Mat("#27406F")
    def stripes(face, x, y, w, h, c):
        return (*shift("#7FA7DE", 1.05 - .2 * y / h), 255) if face not in ("top", "bottom") and x % 4 == 1 else c
    m.box("body", -4, 0, -2, 8, 12, 4, shirt, fn=stripes, decals=[("front", 5, 0, ["SSSSSS", ".SSSS.", ".SSSS.", "..SS.."], {"S": "#E9B98E"})])
    for b, x in (("right_arm", -3), ("left_arm", -1)):
        m.box(b, x, -2, -2, 4, 7, 4, shirt, fn=stripes, key="csl")
        m.box(b, x, 5, -2, 4, 5, 4, skin, key="chd")
    legs(m, Mat("#1C1C26"), Mat("#3B2B26", "leather"), 9)
    shell, shade = Mat("#E4672F", "metal"), Mat("#B8431E", "metal")
    for s in (-1, 1):                                       # six crab legs from his back
        for i in range(3):
            nm = f"crab{i}{'r' if s < 0 else 'l'}"
            m.bone(nm, (s * 2, 2 + i * 2.6, 2), (0, s * -28, s * (-32 + i * 30)), "body")
            m.box(nm, 0 if s > 0 else -8, -1, -1, 8, 2, 2, shell, key="cl1")
            m.bone(nm + "b", (s * 7.5, 0, 0), (0, s * 28, s * 62), nm)
            m.box(nm + "b", 0 if s > 0 else -7, -.75, -.75, 7, 1.5, 1.5, shade, key="cl2")
            m.box(nm + "b", 0 if s > 0 else -2.5, -.5, -.5, 2.5, 1, 1, Mat("#FFD9A8", "wood"), rot=(0, 0, 0), pivot=(s * 7, 0, 0), key="cl3")
    blade = Mat("#DCE3EE", "metal")
    for b in ("right_arm", "left_arm"):                     # a pair of scissors in each hand
        nm = b + "_sc"
        m.bone(nm, (-1 if b[0] == "r" else 1, 10, -1), (82, 0, 0), b)
        for k in (-1, 1):
            m.box(nm, -.75, -10, -.25, 1.5, 9, .5, blade, rot=(0, 0, k * 9), pivot=(0, 0, k * .2), key="scb")
            m.box(nm, -1, -.5, -.5, 2.5, 2.5, 1, Mat("#C2303A", "metal"), rot=(0, 0, k * 9), pivot=(k * 1.2, .5, 0), key="sch",
                  fn=lambda f, x, y, w, h, c: None if f in ("front", "back") and 0 < x < w - 1 and 0 < y < h - 1 else c)
    return m


def virgo():
    m = rig(Model("virgo"))
    pink = "#F28BB5"
    head(m, SKIN, eyes("#3E7FD0") + brows("#C0608C") + mouth("flat"))
    hair(m, pink, fringe=lambda x: [9, 7, 7, 6, 6, 5, 5, 4][x], side=13, back=16)
    for x, z, r in ((-4.2, -1, 6), (4.2, -1, -6), (-3, 3.8, 6), (0, 4.2, 0), (3, 3.8, -6)):
        lock(m, pink, x, -3.5, z, 3 if z > 0 else 2, 4.5, 2, (8 if z > 0 else 0, 0, r))
    white, black = Mat("#FBF8F4", "cloth"), Mat("#26222E")
    frill = Mat("#FFFFFF", "wool")
    m.box("head", -4.5, -9.5, -2.5, 9, 2, 1.5, frill)                       # maid's headpiece
    m.box("head", -3, -10.5, -2, 6, 1.5, 1, frill)
    torso(m, black, black, True)
    apron = ["WWWWWWWWWW", ".WWWWWWWW.", ".WWWWWWWW.", ".WWWWWWWW.", ".WWWWWWWW.", ".WWWWWWWW.", ".WWWWWWWW.", "WWWWWWWWWW"]
    m.box("body", -2.75, .5, -2.5, 5.5, 5, .5, white)
    m.box("body", -4, 0, -2, 8, 1.5, 4, frill, .35)
    m.box("body", -1.5, -.25, -3, 3, 1.5, 1, Mat("#C2303A", "cloth"))
    skirt(m, black, 8.5, 7.5, 27, 10, 3.6)
    skirt(m, frill, 15, 1.5, 27, 10, 6.6, depth=1)
    m.box("body", -3.5, 0, -.25, 7, 7, .5, white, rot=(-25, 0, 0), pivot=(0, 8.4, -3))   # apron
    m.box("body", -3.5, 7, -.4, 7, 1, .75, frill, rot=(-25, 0, 0), pivot=(0, 8.4, -3))
    bow_knot(m, white, 0, 8.5, 2.8, 2, tails=6)
    arms(m, black, Mat(SKIN, "skin"), 9)
    both(m, "arm", lambda b, s: cuff(m, b, -2.5, 3, black, .8))
    iron = Mat("#8790A0", "metal")
    def shackle(b, s):
        cuff(m, b, 6.5, 2, iron, .6)
        x = -.5 if s < 0 else .5
        nm = b + "_chain"
        m.bone(nm, (x, 8.5, 2.2), (0, 0, 0), b)
        for i in range(4):
            m.box(nm, -.5 if i % 2 else -1, i * 1.75, -1 if i % 2 else -.5, 1 if i % 2 else 2, 2, 2 if i % 2 else 1, iron, key=f"ch{i % 2}")
    both(m, "arm", shackle)
    legs(m, Mat("#FBF8F4"), Mat("#1B1820", "leather"), 9.5)
    m.scale = .94
    return m


def libra():
    m = rig(Model("libra"))
    skin = "#E8B98F"
    dark = "#2F2A3C"
    head(m, skin, eyes("#8A5AC0", y=6) + brows("#2F2A3C", 4))
    hair(m, dark, fringe=lambda x: [6, 5, 4, 3, 3, 4, 3, 2][x], side=12, back=16)
    for s in (-1, 1):                                                       # ox-horn buns
        m.box("head", -2, -2, -2, 4, 4, 4, Mat(dark, "hair"), rot=(0, 0, s * 20), pivot=(s * 4.4, -8, 1), key="bun")
        m.box("head", -2, -.5, -2, 4, 1, 4, GOLD, .15, rot=(0, 0, s * 20), pivot=(s * 3.8, -6.6, 1), key="bunr")
        lock(m, dark, s * 4.4, -4, -2, 1.5, 9, 1.5, (0, 0, -s * 4))
    zig = lambda f, x, y, w, h, c: ((*shift("#C2303A", 1), 255) if f != "top" and (x + y) % 4 < 2 else c)
    m.box("head", -4, -6.5, -4, 8, 1, 8, GOLD, .65, fn=zig)
    veil = Mat("#9C6BD0", "cloth", trim="#E9B93F")
    m.box("head", -4, -3.5, -5, 8, 5, .5, veil, decals=[("front", 5, 3, ["GGGGGG", "......", "GG..GG", "..GG..", "GGGGGG"][0:5], {"G": "#FFE08A"})])
    m.box("body", -4, -.25, -2, 8, 1.25, 4, GOLD, .4)
    top = Mat("#7A3FB0", "cloth", trim="#E9B93F", trim_px=2)
    m.box("body", -4, 0, -2, 8, 5, 4, top)
    m.box("body", -3, 5, -1.5, 6, 4, 3, Mat(skin, "skin"))
    m.box("body", -3.5, 9, -2, 7, 3, 4, top, .1)
    m.box("body", -3.5, 8.5, -2, 7, 1, 4, GOLD, .4)
    cloth = Mat("#E7B94A", "cloth", trim="#7A3FB0", trim_px=3)
    m.box("body", -2.5, 0, -.25, 5, 12, .5, cloth, rot=(-6, 0, 0), pivot=(0, 9.5, -2.5))
    m.box("body", -2.5, 0, -.25, 5, 12, .5, cloth, rot=(6, 0, 0), pivot=(0, 9.5, 2.5))
    sheer = Mat("#A987D8", "cloth")
    for b in ("right_leg", "left_leg"):                                     # loose dancer's trousers
        m.box(b, -2, 0, -2, 4, 8, 4, sheer, .55, key="ltr")
        m.box(b, -2, 8, -2, 4, 1, 4, GOLD, .4, key="lan")
        m.box(b, -2, 9, -2, 4, 3, 4, Mat(skin, "skin"), key="lft")
    arms(m, Mat(skin, "skin"), None, 12)
    both(m, "arm", lambda b, s: [cuff(m, b, y, .75, GOLD, .3) for y in (0, 6, 7.25)])
    for b, s in (("right_arm", -1), ("left_arm", 1)):                       # a golden pan hangs from each hand
        nm = f"pan_{'r' if s < 0 else 'l'}"
        m.bone(nm, (-.5 if s < 0 else .5, 10, -.5), (0, 0, 0), b)
        for i in range(3):
            a = i * 120
            m.box(nm, -.25, 0, -.25, .5, 8, .5, Mat("#F1D27A", "gold"), rot=(19, a, 0), pivot=(0, 0, 0), key="pch")
        m.box(nm, -3, 7, -3, 6, 1, 6, GOLD, key="pan")
        m.box(nm, -2, 8, -2, 4, 1, 4, GOLD, key="pan2")
    return m


def scorpio():
    m = rig(Model("scorpio"), slim=False)
    skin = "#B87A4B"
    head(m, skin, eyes("#C23A2C", y=7) + brows("#5A2A20", 5, True) + mouth("grin"))
    red, white = "#C8322E", "#F4EFE8"
    def half(face, x, y, w, h, c):
        lim = {"front": [6, 4, 5, 3, 4, 3, 2, 3][min(x, w - 1 - x)] if w == 16 else 9}.get(face, 11)
        if face in ("front",) and (x < 1 or x >= w - 1):
            lim = 8
        if face == "bottom" or y >= lim and face != "top":
            return None
        right = face == "right" or (face in ("front", "top") and x < w / 2) or (face == "back" and x >= w / 2)
        k = (x * 7 + y // 4 * 3) % 5
        return (*shift(red if right else white, 1.06 - .15 * y / max(1, h) - (.12 if k == 0 else 0)), 255)
    m.box("head", -4, -8, -4, 8, 8, 8, Mat(red, "hair"), .5, fn=half)
    for s, col in ((-1, red), (1, white)):
        for x, z, ln, rx, rz in ((1, -2, 5, -14, 10), (3, -1, 5.5, -10, 34), (1.5, 1.5, 5.5, -34, 14), (3.6, 1.5, 5, -26, 56), (2, 3.5, 5, -66, 24)):
            spike(m, col, s * x, -7.6 if x < 3.5 else -6, z, ln, 2.5, (rx, 0, s * rz))
    abs_ = ["......LL......", "..LL..LL..LL..", "..............", "......LL......", "..LLL....LLL..", "......LL......", "..LLL....LLL..", "......LL......"]
    m.box("body", -4, 0, -2, 8, 12, 4, Mat(skin, "skin"), decals=[("front", 1, 5, abs_, {"L": shift(skin, .72)})])
    collar = Mat("#B3262B", "cloth", trim="#E9B93F")
    for i in range(8):                                                      # flower collar
        a = i * 45
        m.box("body", -2, -4, -.25, 4, 4, .5, collar, rot=(-52, a, 0), pivot=(math.sin(math.radians(a)) * 3, 1, math.cos(math.radians(a)) * 2.2), key="fcol")
    m.box("body", -4, 9.5, -2, 8, 2.5, 4, Mat("#1D1A22"), .1)
    m.box("body", -4, 9, -2, 8, 1.5, 4, GOLD, .35)
    m.box("body", -1.5, 8.5, -3, 3, 2.5, 1, GOLD, decals=[("front", 1, 1, ["R.RR", "RR.R"], {"R": "#9A1F24"})])
    sash = Mat("#B3262B", "cloth", trim="#E9B93F")
    for s in (-1, 1):
        m.box("body", -2, 0, -.25, 4, 11, .5, sash, rot=(7, s * 18, s * -5), pivot=(s * 2.6, 10, 2.3))
        m.box("body", -.25, 0, -2, .5, 9, 4, sash, rot=(0, 0, s * -7), pivot=(s * 4.3, 10, 0))
    wrap = Mat("#EFE7D6", "bandage")
    arms(m, Mat(skin, "skin"), None, 12, 4)
    both(m, "arm", lambda b, s: cuff(m, b, 4, 5, wrap, .25, 4))
    legs(m, Mat("#1D1A22"), Mat("#EFE7D6", "bandage"), 6)
    metal, dark = Mat("#B9493A", "metal"), Mat("#5C2320", "metal")
    m.bone("tail", (0, 10, 2), (0, 0, 0), "body")                           # the tail gun, arching over his shoulder
    prev, ang = "tail", [-62, -38, -34, -34, -32, 4]
    for i, a in enumerate(ang):
        nm = f"tail{i + 1}"
        m.bone(nm, (0, 0 if i == 0 else -4.6, 0), (a if i else -62, 0, 0), prev)
        m.box(nm, -2 + i * .1, -5, -2, 4 - .2 * i, 5, 4, metal if i % 2 == 0 else dark)
        prev = nm
    # curl forward: rotate the other way
    for i, a in enumerate((-75, 20, 30, 32, 34, 30)):
        m.bones[f"tail{i + 1}"].rot = (a, 0, 0)
    m.box(prev, -3, -11, -3, 6, 7, 6, metal)
    m.box(prev, -2, -14, -2, 4, 3, 4, GOLD)
    m.box(prev, -1.5, -14.25, -1.5, 3, .5, 3, Mat("#2A1512"))
    spike(m, "#E9B93F", 0, -9, 3, 5, 2, (-50, 0, 0), bone=prev, pattern="gold")
    m.scale = 1.05
    return m


def sagittarius():
    m = rig(Model("sagittarius"), slim=False)
    head(m, SKIN, eyes("#33404E", y=7) + mouth("small") + brows("#1E1A20", 5))
    hair(m, "#221E28", fringe=lambda x: [8, 5, 4, 4, 3, 3, 3, 3][x], side=10, back=12, grow=.25)
    horse, mane = Mat("#A8703F", "fur"), Mat("#3A2618", "hair")
    def hood(face, x, y, w, h, c):
        if face == "bottom" or face == "front" and 2 <= x < w - 2 and y > 4:
            return None
        return c
    m.box("head", -4, -8, -4, 8, 8, 8, horse, 1, fn=hood)                   # the horse costume's hood...
    m.box("head", -3, -14, -9, 6, 5, 11, horse)                             # ...and its long face above his own
    m.box("head", -2.5, -13.5, -12, 5, 4.5, 3, Mat("#D9B48A", "fur"), decals=[("front", 1, 3, ["KK....KK", "........", ".KKKKKK."], {"K": "#4A2E1E"})])
    for s in (-1, 1):
        m.box("head", s * 3 - (.5 if s > 0 else .5), -13, -6, 1, 2, 2, Mat("#F8F4EA"), decals=[(k, 1, 1, ["KK", "KK"], {"K": "#1E1A20"}) for k in ("left", "right")])
        spike(m, "#A8703F", s * 2, -13.5, 0, 4, 2, (0, 0, s * 14), pattern="fur")
    m.box("head", -1, -16, -5, 2, 2.5, 9, mane)
    m.box("head", -1, -14, 3.5, 2, 14, 2, mane)
    vest = Mat("#3E8E4E", "cloth", trim="#F0C846", trim_px=2)
    art = ["WWWWWW", ".WWWW.", ".WWWW.", "..WW..", "..WW..", "..WW..", "..WW.."]
    torso(m, vest, decals=[("front", 5, 0, art, {"W": "#F6F2EA"}), ("front", 4, 0, ["Y", "Y.", ".Y"], {"Y": "#F0C846"}), ("front", 11, 0, ["Y", "Y", "Y"], {"Y": "#F0C846"})])
    arms(m, Mat("#F6F2EA"), Mat(SKIN, "skin"), 9, 4)
    def pants(face, x, y, w, h, c):
        return (*shift("#F0C846" if x % 4 < 2 else "#C8362F", 1.05 - .2 * y / max(1, h)), 255) if face not in ("top", "bottom") else c
    for b in ("right_leg", "left_leg"):
        m.box(b, -2, 0, -2, 4, 9, 4, Mat("#C8362F"), .4, fn=pants, key="spn")
        m.box(b, -2, 8, -2, 4, 1.5, 4, Mat("#8A5AC0", "wool"), .8, key="sfr")
        m.box(b, -2, 9.5, -2.5, 4, 2.5, 5, Mat("#4A2E1E", "leather"), .2, key="shf")
    m.bone("tail", (0, 11, 2), (28, 0, 0), "body")
    m.box("tail", -1, 0, -1, 2, 11, 2, mane)
    m.box("body", -.75, 0, -.5, 1.5, 14, 1, Mat("#6B4226", "leather"), rot=(0, 0, -40), pivot=(-4, 0, -2.2))
    m.bone("quiver", (3, 1, 3.4), (0, 0, 28), "body")
    m.box("quiver", -1.5, -2, -1.5, 3, 11, 3, Mat("#7A4B2A", "leather", top="#E9B93F"))
    for x, z in ((-1, -1), (.5, 0), (-.5, .75), (1, -.75)):
        m.box("quiver", x - .25, -6, z - .25, .5, 4, .5, Mat("#C9A574", "wood"))
        m.box("quiver", x - .75, -6.5, z - .25, 1.5, 2, .5, Mat("#F6F2EA", "feather"))
    m.bone("bow", (1, 10, -.5), (0, 0, 0), "left_arm")                      # bow in his left hand
    wood = Mat("#9AA4B4", "metal")
    m.box("bow", -.5, -.5, -2, 1, 1, 4, Mat("#6B4226", "leather"))
    for s in (-1, 1):
        nm = f"bow{'a' if s < 0 else 'b'}"
        m.bone(nm, (0, -.5, s * 2), (s * 16, 0, 0), "bow")
        m.box(nm, -.5, -.5, 0 if s > 0 else -5, 1, 1, 5, wood)
        m.bone(nm + "t", (0, 0, s * 5), (s * -40, 0, 0), nm)
        m.box(nm + "t", -.5, -.5, 0 if s > 0 else -4, 1, 1, 4, wood)
    m.scale = 1.05
    return m


def capricorn():
    m = rig(Model("capricorn"), slim=False)
    fur = Mat("#EDE6DA", "fur")
    m.box("head", -3.5, -8, -3.5, 7, 7, 7, fur)
    m.box("head", -2.5, -5, -7.5, 5, 4, 4, fur, decals=[("front", 2, 1, ["KK..KK"], {"K": "#5A4238"}), ("front", 2, 5, ["KKKKKK"], {"K": "#7A5A4C"})])
    m.box("head", -3.5, -6.5, -4, 7, 2, 1, Mat("#15151C", "metal"), .1)     # dark glasses
    for s in (-1, 1):
        m.box("head", s * 3.6 - .25, -6.25, -3.5, .5, 1, 5, Mat("#15151C"))
        m.box("head", 0 if s > 0 else -3.5, -.75, -.5, 3.5, 1.5, 1, fur, rot=(0, 0, s * 24), pivot=(s * 3.5, -5, .5))
    m.box("head", -1.5, 0, -.75, 3, 5, 1.5, Mat("#CFC5B4", "hair"), rot=(-6, 0, 0), pivot=(0, -1, -6))   # beard
    horn = Mat("#6A5548", "wood")
    for s in (-1, 1):                                                       # long horns sweeping back
        prev, piv, a = "head", (s * 2, -7.5, 0), (-22, 0, s * 12)
        for i, (t, ln) in enumerate(((2, 4), (1.5, 4), (1.5, 3.5), (1, 3))):
            nm = f"horn{i}{s}"
            m.bone(nm, piv, a, prev)
            m.box(nm, -t / 2, -ln, -t / 2, t, ln + .4, t, horn, key=f"cho{i}")
            prev, piv, a = nm, (0, -ln, 0), (-30, 0, s * 2)
    suit = Mat("#24222C", "cloth", trim="#15141B")
    art = ["WWWWWWWW", "WWWKKWWW", ".WWKKWW.", ".WWKKWW.", "..WKKW..", "..WKKW..", "...KK...", "...KK..."]
    m.box("body", -4.5, 0, -2.5, 9, 12, 5, suit, decals=[("front", 5, 0, art, {"W": "#F4F0EA", "K": "#4A2A6A"}),
                                                         ("front", 8, 12, ["G.", "..", "..", "G."], {"G": "#E9B93F"})])
    for s in (-1, 1):
        m.box("body", -2, 0, -.25, 4, 9, .5, suit, rot=(9, 0, s * -5), pivot=(s * 2.2, 11, 2.6))        # tailcoat
        m.box("body", -1, 0, -.25, 2, 9, .5, suit, rot=(-4, 0, s * -6), pivot=(s * 3.2, 0, -2.9))
    m.bones["right_arm"].pivot, m.bones["left_arm"].pivot = (-5.5, 2, 0), (5.5, 2, 0)
    arms(m, suit, Mat("#F8F6F2", "cloth"), 9.5, 4)
    both(m, "arm", lambda b, s: cuff(m, b, 6.5, 1, Mat("#F4F0EA"), .25, 4))
    legs(m, Mat("#1D1B24"), Mat("#3A2A22", "wood"), 9)
    m.scale = 1.08
    return m


def gemini():
    m = Model("gemini")
    m.twins = True
    for k, (nm, short, sash, mouth_art) in enumerate((("gemi", "#2A2630", 1, [".MM.", "M..M"]), ("mini", "#E8842C", -1, ["M..M", ".MM."]))):
        s = -1 if k == 0 else 1
        blue = Mat("#7FC4F2" if k == 0 else "#8FD0F6", "skin")
        m.bone(nm, (s * 6, 0, 0))
        eye = ["KKK", "KWK", "KKK", "KKK"]
        m.box(nm, -4.5, 6, -4, 9, 8, 8, blue, decals=[("front", 3, 6, eye, {"K": "#14141C", "W": "#FFFFFF"}), ("front", 12, 6, eye, {"K": "#14141C", "W": "#FFFFFF"}),
                                                      ("front", 7, 11, mouth_art, {"M": "#2B4C6A"})])
        m.box(nm, -3.5, 5, -3, 7, 1, 6, blue)
        for a in (-1, 1):                                                   # antennae
            n2 = f"{nm}_ant{a}"
            m.bone(n2, (a * 2, 5, 0), (-8, 0, a * 18), nm)
            m.box(n2, -.5, -4, -.5, 1, 4, 1, blue)
            m.box(n2, -1, -6, -1, 2, 2, 2, Mat("#FFE27A" if k else "#D8ECFF", "gem"))
        def sashf(face, x, y, w, h, c, d=sash):
            if face in ("front", "back"):
                e = x if (d > 0) == (face == "front") else w - 1 - x
                if abs(e - y * 1.1 - 1) < 1.6:
                    return (*shift("#F4F0E6", 1), 255)
            return c
        m.box(nm, -2.5, 14, -1.5, 5, 5, 3, blue, fn=sashf)
        m.box(nm, -2.5, 18, -1.5, 5, 2.5, 3, Mat(short), .3)
        for a in (-1, 1):
            m.box(nm, -.75, 0, -.75, 1.5, 5, 1.5, blue, rot=(0, 0, a * -28), pivot=(a * 2.8, 14.5, 0), key=f"gar{k}")
            m.box(nm, a * 1.4 - .75, 20, -.75, 1.5, 4, 1.5, blue, key=f"gle{k}")
            m.box(nm, a * 1.4 - .75, 23, -1.75, 1.5, 1, 1, blue, key=f"gft{k}")
    m.hover = 1.5
    m.scale = .85
    return m


def pisces():
    m = Model("pisces")
    for k, (col, belly, eye) in enumerate((("#F3F5FA", "#FFFFFF", "#C2303A"), ("#2B2C3C", "#565A74", "#FFD23F"))):
        s = -1 if k == 0 else 1
        nm = f"fish{k}"
        sc, fin = Mat(col, "scale"), Mat("#F29BB0" if k == 0 else "#6F7FD0", "feather")
        m.bone(nm, (s * 8, 10, 0), (0, s * -8, 0))
        m.box(nm, -3, -4, -12, 6, 8, 9, sc, decals=[(f, 5, 5, ["KKKK", "KEEK", "KEEK", "KKKK"], {"K": "#14141C", "E": eye}) for f in ("left", "right")]
              + [("front", 2, 11, ["KKKKKKKK"], {"K": "#5A3A44"})])
        m.box(nm, -2, -2.5, -13.5, 4, 5.5, 2, sc)
        m.box(nm, -3.5, -5, -3, 7, 10, 7, sc)
        m.bone(nm + "a", (0, 0, 4), (0, 0, 0), nm)
        m.box(nm + "a", -2.5, -4, 0, 5, 8, 6, sc)
        m.bone(nm + "b", (0, 0, 6), (0, 0, 0), nm + "a")
        m.box(nm + "b", -1.5, -2.5, 0, 3, 5, 5, sc)
        for a in (-1, 1):
            for i in range(3):
                m.box(nm + "b", -.25, -1.25, 0, .5, 2.5, 9 - i * 2, fin, rot=(a * (52 - i * 18), 0, 0), pivot=(0, 0, 4), key=f"pfl{k}{i}")
            m.box(nm, -.25, 0, 0, .5, 3, 7, fin, rot=(0, a * 40, 0), pivot=(a * 3, 1.5, -5), key=f"pfs{k}")
            m.box(nm, -.25, 0, -.25, .5, .5, 8, Mat("#E9B93F", "gold"), rot=(12, a * 34, 0), pivot=(a * 1.5, 1.5, -13), key=f"pwh{k}")
        m.box(nm, -.25, -5, -6, .5, 5, 12, fin, rot=(-6, 0, 0), pivot=(0, -4.5, 0), fn=lambda f, x, y, w, h, c:
              None if f in ("left", "right") and y < abs(x - w / 2) * .5 - 1 else c)
    m.hover = 3
    m.scale = .95
    return m


def plue():
    m = Model("plue")
    white = Mat("#FBFBFD", "skin")
    m.bone("body", (0, 24, 0))
    m.bone("head", (0, -9, 0), parent="body")
    eye = ["KKK", "KKK", "KKK"]
    m.box("head", -4, -7.5, -3.5, 8, 7.5, 7, white, decals=[("front", 2, 4, eye, {"K": "#14141C"}), ("front", 11, 4, eye, {"K": "#14141C"}),
                                                           ("front", 5, 12, ["K.K.K.", ".K.K.K"], {"K": "#5A5260"})])
    m.box("head", -3, -8.5, -2.5, 6, 1, 5, white)
    for i, (t, ln) in enumerate(((3, 1.5), (2, 1.5), (1, 1.5))):            # the drill nose
        m.box("head", -t / 2, -3.5 - t / 2, -3.5 - (i + 1) * 1.5, t, t, 1.5, Mat("#F0A83A" if i % 2 == 0 else "#D98A24", "gold"))
    m.box("body", -2.5, -9, -2, 5, 5, 4, white)
    m.box("body", -3, -5, -2.5, 6, 3.5, 5, white)
    m.bone("right_arm", (-2.5, -8, 0), (0, 0, 30), "body")
    m.bone("left_arm", (2.5, -8, 0), (0, 0, -30), "body")
    for b in ("right_arm", "left_arm"):
        m.box(b, -1, 0, -1, 2, 5, 2, white, key="par")
    m.bone("right_leg", (-1.5, -2.5, 0), parent="body")
    m.bone("left_leg", (1.5, -2.5, 0), parent="body")
    for b in ("right_leg", "left_leg"):
        m.box(b, -1.25, 0, -1.5, 2.5, 2.5, 3, white, key="ple")
    m.scale = .85
    return m


def lyra():
    m = rig(Model("lyra"))
    hairc = "#F2A46E"
    head(m, SKIN, eyes("#2A2430") + mouth("smile") + blush("#F58A8A", 11))
    hair(m, hairc, fringe=lambda x: [8, 7, 6, 6, 5, 5, 5, 5][x], side=16, back=16)
    for x, z, w, r in ((-4.2, -1.5, 2, 4), (4.2, -1.5, 2, -4), (-3, 3.6, 3, 8), (0, 4, 4, 0), (3, 3.6, 3, -8)):
        lock(m, hairc, x, -4, z, w, 12, 2, (6 if z > 0 else 0, 0, r))
        m.box("head", -1.25, 0, -1.25, 2.5, 2, 2.5, Mat(hairc, "hair"), rot=(0, 30, r), pivot=(x - math.sin(math.radians(r)) * 11, 6.8, z + (1.3 if z > 0 else 0)), key="curl")
    bon = Mat("#F28BA8", "cloth")
    m.box("head", -5, -9.5, -3, 10, 7, 8, bon, fn=lambda f, x, y, w, h, c: None if f in ("front", "bottom") else c)
    m.box("head", -5.5, -10, -4.5, 11, 6.5, 1.5, Mat("#FFF4F0", "wool"), fn=lambda f, x, y, w, h, c: None if f in ("front", "back") and 3 < x < w - 4 and y > 3 else c)
    dress = Mat("#5A86D8", "cloth", trim="#FFF4F0", trim_px=2)
    heart = ["H.H", "HHH", ".H."]
    torso(m, dress, dress, True, decals=[("front", 6, 3, heart, {"H": "#F06A8A"}), ("front", 10, 3, heart, {"H": "#F06A8A"})])
    m.box("body", -3.5, 8.5, -2, 7, 1.5, 4, Mat("#F28BA8"), .3)
    skirt(m, dress, 9.5, 11, 15, 10, 3.6)
    arms(m, dress, Mat(SKIN, "skin"), 9)
    both(m, "arm", lambda b, s: cuff(m, b, 5.5, 1.5, Mat("#FFF4F0", "wool"), .5))
    legs(m, Mat(SKIN, "skin"), Mat("#7A4B2A", "leather"), 9)
    # the harp on her back, turquoise with a gold heart; small white wings
    teal, pinkm = Mat("#3FB8B0", "metal"), Mat("#F28BA8", "metal")
    m.bone("harp", (0, 3, 4.5), (10, 0, 0), "body")
    for s in (-1, 1):
        for i, (px, py, rz, ln) in enumerate(((3, 6, 14, 8), (5, -1.5, -8, 7), (4, -8, -36, 5))):
            m.box("harp", -.75, -ln, -.75, 1.5, ln, 1.5, teal, rot=(0, 0, s * rz), pivot=(s * px, py, 0), key=f"hrp{i}")
        m.box("harp", -1, -1, -1, 2, 2, 2, pinkm, rot=(0, 0, 45), pivot=(s * 5.2, -2, 0), key="hrk")
    m.box("harp", -4, 5, -1, 8, 2, 2, teal)
    m.box("harp", -4.5, -9, -.5, 9, 1, 1, GOLD)
    m.box("harp", -1.5, -12, -.5, 3, 3, 1, GOLD, rot=(0, 0, 0), pivot=(0, 0, 0), decals=[(f, 0, 0, ["..  ..".replace(" ", ".")], {}) for f in ("front",)])
    for x in (-2.4, -1.2, 0, 1.2, 2.4):
        m.box("harp", x - .25, -8, -.25, .5, 13, .5, Mat("#FFF2B8", "glow"), key="hstr")
    for s in (-1, 1):
        feather_wing(m, s, Mat("#FFFFFF", "feather"), "#E6EEFA", 3, 3, 2.6, 4, 7, 2, 18, 40, yaw=30)
    m.scale = .85
    return m


def horologium():
    m = Model("horologium")
    wood, dark = Mat("#8A5A34", "wood"), Mat("#5E3A20", "wood")
    m.bone("body", (0, 24, 0))
    m.box("body", -6, -34, -4, 12, 30, 8, wood, fn=lambda f, x, y, w, h, c: None if f == "front" and 4 <= x < w - 4 and 26 <= y < h - 4 else c)
    m.box("body", -4, -21, 3, 8, 15, .5, Mat("#2A1A12", "wood"))
    m.box("body", -7, -4, -5, 14, 2.5, 10, dark)
    m.box("body", -7, -35.5, -5, 14, 2, 10, dark)
    m.box("body", -5, -37.5, -4, 10, 2, 8, wood)
    m.box("body", -2, -39.5, -2, 4, 2, 4, GOLD)
    for s in (-1, 1):
        m.box("body", s * 6 - 1, -38, -4.5, 2, 2.5, 2, GOLD, key="hfin")
        m.box("body", s * 5.5 - .75, -33, -4.75, 1.5, 28, 1, GOLD if False else Mat("#A8713F", "wood"), key="hcol")
    # the dial, with a small sleepy face above it
    def dial(face, x, y, w, h, c):
        if face != "front":
            return c
        cx, cy = (w - 1) / 2, (h - 1) / 2
        r = math.hypot(x - cx, y - cy)
        if r > w / 2:
            return None
        if r > w / 2 - 1.6:
            return (*shift("#E9B93F", 1), 255)
        a = math.degrees(math.atan2(y - cy, x - cx)) % 30
        if r > w / 2 - 3.6 and (a < 9 or a > 21):
            return (*shift("#3A2A22", 1), 255)
        return (*shift("#F7F0DC", 1), 255)
    m.box("body", -4, -30, -4.75, 8, 8, .75, Mat("#F7F0DC"), fn=dial)
    m.bone("hour", (0, -26, -5), (0, 0, 40), "body")
    m.box("hour", -.25, -2, -.25, .5, 2.25, .5, Mat("#1E1A24"))
    m.bone("minute", (0, -26, -5.1), (0, 0, 150), "body")
    m.box("minute", -.25, -3, -.25, .5, 3.25, .5, Mat("#1E1A24"))
    facea = ["KKK......KKK", "............", "K..KK..KK..K", ".KK..KK..KK."]
    m.box("body", -4, -33.5, -4.5, 8, 3, .5, wood, decals=[("front", 2, 1, facea, {"K": "#2A1A12"})])
    m.bone("pendulum", (0, -20, -1), (0, 0, 0), "body")
    m.box("pendulum", -.25, 0, -.25, .5, 9, .5, GOLD)
    m.box("pendulum", -1.5, 8.5, -.5, 3, 3, 1, GOLD)
    glass = Mat("#BFE6F5", "glow")
    m.box("body", -4, -21, -4.25, 8, 15, .25, glass, fn=lambda f, x, y, w, h, c: c if f == "front" and (x + y) % 9 in (0, 1) and 2 < y < h - 6 else None)
    black = Mat("#1D1B24")
    for s, b in ((-1, "right_arm"), (1, "left_arm")):
        m.bone(b, (s * 6.5, -25, 0), (0, 0, s * -8), "body")
        m.box(b, -1, 0, -1, 2, 13, 2, black, key="har")
        m.box(b, -1.5, 13, -1.5, 3, 3, 3, Mat("#F8F6F2"), key="hha")
        n = "right_leg" if s < 0 else "left_leg"
        m.bone(n, (s * 3, -2, 0), (0, 0, 0), "body")
        m.box(n, -1, 0, -1, 2, 2, 2, black, key="hle")
        m.box(n, -1.25, 1, -2.5, 2.5, 1, 4, black, key="hfo")
    m.scale = .92
    return m


def crux():
    m = Model("crux")
    metal = Mat("#C9D0DA", "metal")
    m.bone("body", (0, 8, 0))
    m.bone("head", (0, 2, 0), parent="body")
    flo = {"G": "#E9B93F"}
    m.box("head", -4, -20, -3, 8, 20, 6, metal, decals=[("front", 5, 1, ["..GG..", ".GGGG.", "GG..GG", ".GGGG.", "..GG.."], flo),
                                                        ("front", 5, 33, ["G....G", ".GGGG.", "..GG.."], flo)])
    for s in (-1, 1):
        m.box("head", s * 7.5 - 3.5, -15, -3, 7, 8, 6, metal, decals=[("front", 4, 4, [".GG...", "GGGG..", "GGGGGG", "GGGG..", ".GG..."] if s > 0 else ["...GG.", "..GGGG", "GGGGGG", "..GGGG", "...GG."], flo)])
    m.box("head", -3.5, -14.5, -3.5, 7, 8, .5, Mat("#E2A878", "skin"), decals=[("front", 1, 5, ["KKKK....KKKK", ".KK......KK."], {"K": "#5A4238"}),
                                                                            ("front", 1, 2, ["WWWW....WWWW"], {"W": "#FFFFFF"}), ("front", 5, 13, ["KKKK", "KWWK"], {"K": "#6B3A38", "W": "#FFFFFF"})])
    m.box("head", -1, -12, -5, 2, 3, 2, metal)
    m.box("head", -2.5, -11, -5, 5, 1, 1.5, metal)
    must = Mat("#FFFFFF", "hair")
    for s in (-1, 1):
        m.box("head", 0 if s > 0 else -5, -.75, -.5, 5, 1.5, 1, must, rot=(0, 0, s * 24), pivot=(s * .4, -8.7, -4.2), key="mus")
        m.box("head", -.5, 0, -.5, 1, 4, 1, must, rot=(0, 0, s * -8), pivot=(s * 4.6, -7.2, -4.2), key="mus2")
    tunic = Mat("#8C3B34", "cloth", trim="#E9B93F")
    m.box("body", -3, 1, -1.5, 6, 6, 3, tunic)
    limb, knob = Mat("#D98A4A", "skin"), Mat("#3F78CF", "gem")
    for s, a, l in ((-1, "right_arm", "right_leg"), (1, "left_arm", "left_leg")):
        m.bone(a, (s * 3.5, 2, 0), (0, 0, s * -24), "body")
        m.box(a, -.75, 0, -.75, 1.5, 7, 1.5, limb, key="xar")
        m.box(a, -1, 3, -1, 2, 1.5, 2, knob, key="xkn")
        m.box(a, -1, 6.5, -1, 2, 2, 2, limb, key="xha")
        m.bone(l, (s * 1.5, 7, 0), (-10, 0, 0), "body")
        m.box(l, -1, 0, -1, 2, 5, 2, Mat("#3E8E4E"), key="xle")
        m.box(l, -1, 5, -3.5, 2, 1.5, 4.5, Mat("#9A6A3E", "wood"), key="xsh")
        m.box(l, -.5, 4, -4.5, 1, 1.5, 1, Mat("#9A6A3E", "wood"), key="xtp")
    m.hover, m.scale = 4, .95
    return m


def pyxis():
    m = Model("pyxis")
    red = Mat("#D8402F", "feather")
    m.bone("body", (0, 24, 0))
    def tri(face, x, y, w, h, c):
        if face in ("front", "back") and h - 9 <= y < h - 3 and (x + (y - h)) % 6 < 6 - (h - 3 - y):
            return (*shift("#F6C04A", 1), 255)
        return c
    m.box("body", -5, -13, -4, 10, 11, 8, red, fn=tri)
    m.box("body", -4, -14, -3.5, 8, 1, 7, red)
    m.bone("head", (0, -14, 0), parent="body")
    eye = ["WWW", "WKW", "WWW"]
    m.box("head", -3.5, -6, -3.5, 7, 6, 7, red, decals=[("front", 1, 4, eye, {"W": "#FFFFFF", "K": "#14141C"}), ("front", 10, 4, eye, {"W": "#FFFFFF", "K": "#14141C"})])
    m.box("head", -1.5, -3.5, -6.5, 3, 1.5, 3, Mat("#F0A83A", "gold"))
    m.box("head", -1, -2, -5.5, 2, 1, 2, Mat("#D98A24", "gold"))
    m.bone("spin", (0, -6, 0), parent="head")
    def rose(face, x, y, w, h, c):
        if face == "top":
            r = math.hypot(x - w / 2 + .5, y - h / 2 + .5)
            if r > w / 2:
                return None
            if r < w / 2 - 2:
                if abs(x - w / 2 + .5) < 1:
                    return (*shift("#D8402F" if y < h / 2 else "#F4F0E6", 1), 255)
                return (*shift("#E8E4D4", 1 - .04 * ((x + y) % 2)), 255)
        return c
    m.box("spin", -5.5, -2, -5.5, 11, 2, 11, Mat("#4A4E5A", "metal"), fn=rose)
    m.box("spin", -.5, -4, -.5, 1, 2, 1, GOLD)
    m.box("spin", -.5, -2.75, -5, 1, .5, 10, Mat("#D8402F", "metal"))
    for s, n in ((-1, "wing_r"), (1, "wing_l")):
        m.bone(n, (s * 5, -11, 0), (0, 0, s * -28), "body")
        m.box(n, -.75, 0, -2, 1.5, 7, 4, red, key="pwi")
        m.bone(f"leg{0 if s < 0 else 1}", (s * 2.5, -2, 0), parent="body")
        m.box(f"leg{0 if s < 0 else 1}", -.5, 0, -.5, 1, 1.5, 1, Mat("#F0A83A"), key="pl1")
        m.box(f"leg{0 if s < 0 else 1}", -1.5, 1, -2.5, 3, 1, 3.5, Mat("#F0A83A"), key="pl2")
    m.box("body", -1.5, -4, 4, 3, 2, 3, red)
    m.scale = .8
    return m


def caelum():
    m = Model("caelum")
    metal, dark, green = Mat("#B9C2CE", "metal"), Mat("#474D5A", "metal"), Mat("#6CF08A", "glow")
    m.bone("body", (0, 10, 0))
    for w, h in ((10, 6), (8, 9), (6, 10)):                                 # a ball of three nested blocks
        m.box("body", -w / 2, -h / 2, -w / 2, w, h, w, metal)
    m.box("body", -h / 2 + 1, -3, -4, 8, 6, 8, metal) if False else None
    m.box("body", -3, -3, -6, 6, 6, 1.5, dark)
    m.box("body", -1.5, -1.5, -6.5, 3, 3, 1, Mat("#FFFFFF"), glow=False)
    m.box("body", -1, -1, -7, 2, 2, 1, green, glow=True)
    m.box("body", -5.25, -.5, -5.25, 10.5, 1, 10.5, dark)
    m.bone("spin", (0, -9, 0), (0, 0, 0), "body")                           # halo
    for i in range(12):
        m.box("spin", -1.25, -.5, -.5, 2.5, 1, 1, GOLD, rot=(0, i * 30, 0), key="halo",
              pivot=(math.sin(math.radians(i * 30)) * 4.4, 0, math.cos(math.radians(i * 30)) * 4.4))
    m.box("body", -2.5, -2.5, -10, 5, 5, 4, Mat("#F1F4F8", "metal"), rot=(0, 0, 0), pivot=(0, 4.5, 0))    # the cannon slung below
    m.box("body", -1.5, -1.5, -14, 3, 3, 5, Mat("#F1F4F8", "metal"), rot=(0, 0, 0), pivot=(0, 4.5, 0))
    m.box("body", -1, -1, -14.25, 2, 2, .5, green, rot=(0, 0, 0), pivot=(0, 4.5, 0), glow=True)
    for s in (-1, 1):
        n = "wing_r" if s < 0 else "wing_l"
        m.bone(n, (s * 5, -1, 1), (0, s * -16, s * -14), "body")
        m.box(n, 0 if s > 0 else -9, -.5, -2, 9, 1, 4, dark, key="cwi")
        m.box(n, 4 if s > 0 else -11, -.5, 1.5, 7, 1, 2, metal, key="cwt")
    m.hover = 3
    return m


def ophiuchus():
    m = Model("ophiuchus")
    scale, steel = Mat("#33294A", "scale", trim="#1E1830"), Mat("#8C93A8", "metal")
    slats = lambda f, x, y, w, h, c: (*shift("#4A4F62", 1), 255) if f in ("left", "right", "top") and x % 4 == 0 else c
    # coils on the ground: a ring of steel segments, then a scaled neck rising to a great jawed head
    n = 14
    for i in range(n):
        a = math.radians(i * 360 / n)
        m.box("coil", -3.5, -3, -3, 7, 6, 6, steel, fn=slats, rot=(0, math.degrees(a) + 90, 0), key="cs",
              pivot=(math.sin(a) * 11, 21, math.cos(a) * 11 + 5)) if "coil" in m.bones else None
        if "coil" not in m.bones:
            m.bone("coil", (0, 0, 0))
            m.box("coil", -3.5, -3, -3, 7, 6, 6, steel, fn=slats, rot=(0, 90, 0), pivot=(0, 21, 16), key="cs")
    for i in range(9):
        a = math.radians(20 + i * 360 / 9)
        m.box("coil", -3, -2.5, -2.5, 6, 5, 5, steel, fn=slats, rot=(0, math.degrees(a) + 90, 0), key="cs2",
              pivot=(math.sin(a) * 7, 15.6, math.cos(a) * 7 + 5))
    spike(m, "#8C93A8", 11, 18, 14, 11, 3, (-60, 30, 30), bone="coil", pattern="metal")
    prev, piv, rots = None, (0, 14, 8), [-14, 26, 20, -10, -34, -34]
    for i, r in enumerate(rots):
        nm = f"tail{i}"
        m.bone(nm, piv, (r, 0, 0), prev)
        w = 7 + (1.5 if i in (3, 4) else 0)
        def holes(f, x, y, w2, h, c):
            return (*shift("#120E1C", 1), 255) if f in ("left", "right") and 4 <= x < w2 - 4 and 4 <= y < 7 else c
        m.box(nm, -w / 2, -7, -3.5, w, 7.5, 7, scale, fn=holes, key=f"ns{w}")
        m.box(nm, -w / 2 + 1, -6.5, -4, w - 2, 6.5, .75, Mat("#B49AD8", "feather"), key=f"nb{w}")
        prev, piv = nm, (0, -6.6, 0)
    m.bone("head", (0, -6, 0), (44, 0, 0), prev)
    mark = ["PPPP....", ".PPPPP..", "...PPPPP"]
    m.box("head", -5, -6, -13, 10, 6, 14, scale, decals=[("top", 2, 6, ["PP", "PP", ".PP", ".PP", "..PP", "..PP"], {"P": "#9C6BD0"}), ("top", 14, 6, ["..PP", "..PP", ".PP", ".PP", "PP", "PP"], {"P": "#9C6BD0"})])
    m.box("head", -3.5, -5, -16, 7, 4.5, 3, scale)
    for s in (-1, 1):
        m.box("head", s * 5 - .75, -5, -9, 1.5, 2, 4, Mat("#FFF3B0", "glow"), glow=True, key="oey")
        m.box("head", -.75, 0, -.75, 1.5, 5.5, 1.5, Mat("#F4EEDC", "wood"), rot=(8, 0, 0), pivot=(s * 3, -.8, -13.5), key="ofa")
        for z in (-9, -5, -1):
            m.box("head", s * 4.6 - .5, -.5, z, 1, 4, 1, steel, key="opi")
    m.bone("jaw", (0, 1, 0), (24, 0, 0), "head")
    m.box("jaw", -4.5, 0, -13, 9, 2.5, 13, steel)
    for x in (-3.5, -1.5, .5, 2.5):
        m.box("jaw", x, -1.5, -12.5, 1, 1.5, 1, steel, key="ojt")
    m.scale = .95
    return m
