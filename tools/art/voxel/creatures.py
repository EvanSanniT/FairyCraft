"""The other silver spirits: our own designs, each drawn from its constellation."""

from __future__ import annotations

import math

from figure import *
from spirits import GOLD, SILVER, STEEL
from voxkit import Mat, Model, shift


def star(m, bone, x, y, z, s=2):
    """The gold star every silver spirit wears."""
    m.box(bone, -s / 2, -s / 2, -.25, s, s, .5, Mat("#FFE07A", "glow"), rot=(0, 0, 45), pivot=(x, y, z), glow=True)
    m.box(bone, -s / 2, -s / 2, -.25, s, s, .5, Mat("#FFF2B8", "glow"), rot=(0, 0, 0), pivot=(x, y, z - .05), glow=True)


def bird(name, col, belly, beak, beak_len=3, neck=0, size=1.0, tail=None, leg="#E8A23A", span=9, legs_len=3, crest=None, beak_t=2, fly=True):
    m = Model(name)
    f, b = Mat(col, "feather"), Mat(belly, "feather")
    base = 24 - legs_len
    m.bone("body", (0, base, 0))
    m.box("body", -3.5, -7, -5, 7, 7, 10, f)
    m.box("body", -3, -6.5, -5.6, 6, 6, 1, b)
    m.box("body", -3, -.5, -4.5, 6, 1, 8, b)
    m.bone("tail", (0, -5, 5), (-14, 0, 0), "body")
    for i, x in enumerate((-2, 0, 2)):
        m.box("tail", -1, -.25, 0, 2, .5, 6 + (2 if i == 1 else 0), Mat(tail or col, "feather"), rot=(0, x * 5, 0), pivot=(x * .8, 0, 0))
    prev, piv, lean = "body", (0, -6, -3.5), 0
    if neck:
        seg = max(1, neck // 4)
        for i in range(seg):
            m.bone(f"neck{i}", piv, ((-22, 10, 14, 0)[min(i, 3)], 0, 0), prev)
            m.box(f"neck{i}", -1.25, -4.4, -1.25, 2.5, 5, 2.5, f)
            prev, piv, lean = f"neck{i}", (0, -4.2, 0), lean + (-22, 10, 14, 0)[min(i, 3)]
    m.bone("head", piv, (-lean, 0, 0), prev)
    eye = ["KKK", "KWK", "KKK"]
    m.box("head", -2.5, -5, -3, 5, 5, 5, f, decals=[(s, 4 if s == "right" else 3, 3, eye, {"K": "#14141C", "W": "#FFFFFF"}) for s in ("left", "right")])
    m.box("head", -beak_t / 2, -3, -3 - beak_len, beak_t, beak_t * .75 if beak_t > 1.5 else 1, beak_len, Mat(beak, "gold"))
    if crest:
        for k in (-1, 0, 1):
            spike(m, crest, k * 1.2, -4.8, .5, 4, 1.5, (-38, 0, k * 18), pattern="feather")
    for s, n in ((-1, "wing_r"), (1, "wing_l")):
        m.bone(n, (s * 3.5, -6, -1), (0, 0, s * -10), "body")
        m.box(n, 0 if s > 0 else -span * .5, -.5, -3, span * .5, 1, 6, f, key="bw1")
        for i in range(5):
            m.box(n, -1, -.25, 0, 2, .5, span * (.9 - .07 * i), Mat(shift(col, .8), "feather"), rot=(0, s * (78 - i * 17), 0), pivot=(s * span * .42, 0, 1.2 * i - 2.5), key=f"bf{i}")
    for i, s in enumerate((-1, 1)):
        m.bone(f"leg{i}", (s * 1.6, 0, 0), parent="body")
        m.box(f"leg{i}", -.5, 0, -.5, 1, legs_len, 1, Mat(leg), key="bl")
        m.box(f"leg{i}", -1, legs_len - .5, -2, 2, .5, 3, Mat(leg), key="bt")
    star(m, "body", 0, -4, -5.9)
    m.scale = size
    return m


def beast(name, col, belly, body=(7, 7, 13), leg=6, head=(6, 6, 6), snout=(3, 2.5, 2.5), ears="round", tail=3, size=1.0, pattern="fur", neck=0,
          mane=None, eye="#14141C", hoof=None):
    m = Model(name)
    f, b = Mat(col, pattern), Mat(belly, pattern)
    w, h, d = body
    m.bone("body", (0, 24 - leg, 0))
    m.box("body", -w / 2, -h, -d / 2, w, h, d, f)
    m.box("body", -w / 2 + .5, -.75, -d / 2 + .5, w - 1, 1.25, d - 1, b)
    prev, piv = "body", (0, -h + 1.5, -d / 2 + .5)
    if neck:
        m.bone("neck", piv, (28, 0, 0), "body")
        m.box("neck", -2, -neck, -2.5, 4, neck + 1, 5, f)
        if mane:
            m.box("neck", -1, -neck - 2, 1.5, 2, neck + 3, 3, Mat(mane, "hair"))
        prev, piv = "neck", (0, -neck + .5, -.5)
    m.bone("head", piv, (-28 if neck else 0, 0, 0), prev)
    hw, hh, hd = head
    e = ["KK", "KW"]
    m.box("head", -hw / 2, -hh + 1.5, -hd + 1, hw, hh, hd, f, decals=[("front", 1, 3, e, {"K": eye, "W": "#FFFFFF"}), ("front", int(hw * 2) - 3, 3, e, {"K": eye, "W": "#FFFFFF"})])
    sw, sh, sd = snout
    m.box("head", -sw / 2, -sh + 1, -hd + 1 - sd, sw, sh, sd, b, decals=[("front", int(sw) - 1, 0, ["KK"], {"K": "#2A2026"})])
    for s in (-1, 1):
        if ears == "round":
            m.box("head", s * hw * .36 - 1, -hh - .25, -1.5, 2, 2, 1, f, key="ear")
        elif ears == "long":
            m.box("head", -1, -8, -.5, 2, 8, 1, f, rot=(-10, 0, s * 9), pivot=(s * 1.5, -hh + 1.8, -1), key="ear",
                  decals=[("front", 1, 3, ["PP"] * 10, {"P": "#F2A8B4"})])
        else:
            spike(m, col, s * 1.8, -hh + 1.6, -1, 3, 1.5, (0, 0, s * 12), pattern=pattern)
    m.bone("tail", (0, -h + 1.5, d / 2), (30 if tail > 4 else 0, 0, 0), "body")
    if tail > 4:
        m.box("tail", -1, 0, 0, 2, tail, 2, Mat(mane or col, "hair"))
    else:
        m.box("tail", -1.5, -1.5, 0, 3, 3, tail, b)
    lw = 2.5 if w >= 6 else 1.5
    for i, (x, z) in enumerate(((-1, -1), (1, -1), (-1, 1), (1, 1))):
        m.bone(f"leg{i}", (x * (w / 2 - lw / 2), 0, z * (d / 2 - lw / 2 - .5)), parent="body")
        m.box(f"leg{i}", -lw / 2, -1, -lw / 2, lw, leg, lw, f, key="bl")
        m.box(f"leg{i}", -lw / 2, leg - 1, -lw / 2, lw, 1, lw, Mat(hoof or belly, "wood"), .1, key="bh")
    star(m, "body", 0, -h + 3, -d / 2 - .3)
    m.scale = size
    return m


def corvus():
    return bird("corvus", "#2C2838", "#4A4260", "#3A3440", 4, size=1.15, span=12, tail="#201C2C", leg="#4A4450")


def columba():
    return bird("columba", "#F4F6FC", "#FFFFFF", "#F2A48A", 2, size=.9, span=10, leg="#F2A48A")


def grus():
    return bird("grus", "#E4EAF2", "#FFFFFF", "#3A3440", 6, neck=12, legs_len=9, span=13, crest="#C8323A", leg="#3A3440", tail="#3A3F55")


def tucana():
    return bird("tucana", "#26222E", "#F6E8C8", "#F29A2C", 8, beak_t=3.5, span=9, leg="#4F78C8")


def apus():
    m = bird("apus", "#E86A2C", "#F8D24A", "#5A7FD8", 4, span=9, tail="#F8E27A", crest="#38B48A", leg="#5A7FD8")
    for s in (-1, 1):
        for i in range(3):
            m.box("tail", -.5, -.25, 0, 1, .5, 15 - i * 3, Mat(("#F8E27A", "#F6A83A", "#FFF4C8")[i], "feather"), rot=(6 * i, s * (8 + i * 9), 0), pivot=(s * .5, 0, 3))
    return m


def cygnus():
    return bird("cygnus", "#FFFFFF", "#F4F7FF", "#F29A2C", 4, neck=12, legs_len=2, size=1.2, span=14, leg="#3A3440")


def phoenix():
    m = bird("phoenix", "#F0642C", "#FFC23A", "#FFE07A", 4, neck=4, size=1.15, span=14, crest="#FFD23F", tail="#C8322E", leg="#E8A23A")
    for s in (-1, 0, 1):
        m.box("tail", -1, -.25, 0, 2, .5, 16, Mat("#FFB02E", "feather"), rot=(8, s * 16, 0), pivot=(s, 0, 4))
        m.box("tail", -1.5, -.5, 0, 3, 1, 3, Mat("#FF6A3A", "glow"), rot=(8, s * 16, 0), pivot=(s * 5.4, -2.2, 19), glow=True)
    m.hover = 3
    return m


def lepus():
    return beast("lepus", "#EDE6E0", "#FFFFFF", (5, 5, 8), 3, (5, 5, 5), (2.5, 2, 1), "long", 2, .95)


def ursa_minor():
    return beast("ursa_minor", "#8FA8C8", "#DCE8F6", (8, 8, 12), 5, (7, 7, 6), (3.5, 3, 2.5), "round", 2, .95)


def pegasus():
    m = beast("pegasus", "#F6F8FF", "#E2E8F6", (8, 8, 17), 11, (5, 5, 6), (4, 3.5, 4), "point", 13, 1.05, neck=9, mane="#B8CCF2", hoof="#E9B93F")
    for s, n in ((-1, "wing_r"), (1, "wing_l")):
        m.bone(n, (s * 4, -7, -3), (0, 0, s * -16), "body")
        m.box(n, 0 if s > 0 else -8, -.75, -3, 8, 1.5, 5, Mat("#FFFFFF", "feather"), key="pw")
        for i in range(6):
            m.box(n, -1.25, -.25, 0, 2.5, .5, 14 - i * 1.5, Mat("#E8F0FF" if i % 2 else "#FFFFFF", "feather"), rot=(0, s * (84 - i * 15), 0), pivot=(s * 7, 0, i - 2.5), key=f"pf{i}")
    return m


def delphinus():
    m = Model("delphinus")
    b, w = Mat("#4F8FDC", "skin"), Mat("#EAF4FF", "skin")
    m.bone("body", (0, 14, 0), (-6, 0, 0))
    e = ["KK", "KW"]
    m.box("body", -4, -4, -8, 8, 8, 12, b)
    m.box("body", -3.5, 1.5, -8, 7, 3, 11, w)
    m.bone("head", (0, 0, -8), parent="body")
    m.box("head", -3.5, -3.5, -5, 7, 7, 5, b, decals=[(s, 4, 5, e, {"K": "#14141C", "W": "#FFFFFF"}) for s in ("left", "right")])
    m.box("head", -1.5, .5, -9.5, 3, 1.5, 5, b)
    m.box("head", -1.5, 2, -8.5, 3, 1, 4, w)
    m.box("body", -.5, -9, -1, 1, 6, 5, b, rot=(-24, 0, 0), pivot=(0, 1, -3))
    m.bone("tail", (0, 0, 4), (8, 0, 0), "body")
    m.box("tail", -2.5, -2.5, 0, 5, 5, 7, b)
    m.bone("tail1", (0, 0, 7), (10, 0, 0), "tail")
    m.box("tail1", -1.5, -1.5, 0, 3, 3, 5, b)
    for s in (-1, 1):
        m.box("tail1", -1.5, -.5, 0, 3, 1, 7, b, rot=(0, s * 48, 0), pivot=(s * .5, 0, 3.5), key="dfl")
        m.box("body", 0 if s > 0 else -6, -.5, -1.5, 6, 1, 3, b, rot=(0, s * -24, s * 34), pivot=(s * 3.6, 2, -4), key="dfs")
    star(m, "body", 0, -.5, -13.2)
    m.hover = 2.5
    return m


def lacerta():
    m = beast("lacerta", "#5FB25A", "#D8E89A", (6, 4, 12), 3, (5, 4, 6), (4, 2.5, 3), "point", 3, .95, "scale")
    m.bones["tail"].boxes.clear()
    prev = "tail"
    for i, t in enumerate((3, 2.5, 2, 1)):
        nm = f"tail{i + 1}"
        m.bone(nm, (0, 0, 0 if i == 0 else 5.5), (6, 0, 0), prev)
        m.box(nm, -t / 2, -t / 2, 0, t, t, 6, Mat("#5FB25A", "scale"))
        prev = nm
    for i in range(5):
        spike(m, "#3AA0C8", 0, -3.8, -4 + i * 2.2, 2.5, 1, (-20, 0, 0), bone="body", pattern="scale")
    return m


def draco():
    m = Model("draco")
    s1, bl = Mat("#D8662C", "scale"), Mat("#F6D48A", "feather")
    m.bone("body", (0, 12, 2), (-18, 0, 0))
    m.box("body", -4, -5, -6, 8, 9, 12, s1)
    m.box("body", -3, -4.5, -6.6, 6, 8.5, 1, bl)
    prev, piv = "body", (0, -4, -4)
    for i, r in enumerate((14, 10, 4)):
        m.bone(f"neck{i}", piv, (r, 0, 0), prev)
        m.box(f"neck{i}", -2.5 + i * .25, -5, -2.5, 5 - i * .5, 5.5, 5, s1)
        m.box(f"neck{i}", -1.5, -5, -3, 3, 5, .75, bl)
        spike(m, "#8C2F1E", 0, -2.5, 2.2, 3, 1.5, (-60, 0, 0), bone=f"neck{i}", pattern="scale")
        prev, piv = f"neck{i}", (0, -4.8, 0)
    m.bone("head", piv, (-4, 0, 0), prev)
    m.box("head", -3, -4.5, -5, 6, 5, 7, s1, decals=[(k, 5, 2, ["YYY", "YKY"], {"Y": "#FFE07A", "K": "#14141C"}) for k in ("left", "right")])
    m.box("head", -2, -3, -10, 4, 2.5, 5, s1)
    m.bone("jaw", (0, -.5, -4), (12, 0, 0), "head")
    m.box("jaw", -2, 0, -5.5, 4, 1.25, 6, bl)
    for s in (-1, 1):
        spike(m, "#F4E8C8", s * 2, -4, .5, 6, 1.5, (-58, 0, s * 14), pattern="wood")
    prev, piv = "body", (0, 0, 6)
    for i, t in enumerate((6, 5, 4, 3, 2)):
        m.bone(f"tail{i}", piv, ((-24, -8, 6, 12, 14)[i], 0, 0), prev)
        m.box(f"tail{i}", -t / 2, -t / 2, 0, t, t, 6, s1)
        prev, piv = f"tail{i}", (0, 0, 5.6)
    spike(m, "#FFD23F", 0, 0, 5, 5, 2.5, (-90, 0, 0), bone=prev, pattern="gold")
    for s, n in ((-1, "wing_r"), (1, "wing_l")):
        m.bone(n, (s * 3.5, -4, 0), (0, s * -14, s * -22), "body")
        m.box(n, 0 if s > 0 else -13, -.75, -1, 13, 1.5, 1.5, s1, key="dw")
        for i in range(4):
            m.box(n, -2, -.2, 0, 4, .5, 11 - i, Mat("#F29A4A", "feather"), rot=(0, s * (30 - i * 12), 0), pivot=(s * (11 - i * 3.1), 0, 0), key=f"dm{i}")
    for i, (x, z) in enumerate(((-3, -4), (3, -4), (-3, 4), (3, 4))):
        m.bone(f"leg{i}", (x, 3, z), (18, 0, 0), "body")
        m.box(f"leg{i}", -1.5, 0, -1.5, 3, 5, 3, s1, key="dl")
        m.box(f"leg{i}", -1.5, 5, -3, 3, 1.5, 4.5, Mat("#8C2F1E", "scale"), key="df")
    star(m, "body", 0, -1, -7)
    m.hover = 2
    return m


def hydra():
    m = Model("hydra")
    s1, bl = Mat("#3E8E5E", "scale"), Mat("#C8E89A", "feather")
    m.bone("body", (0, 18, 2))
    m.box("body", -6, -6, -7, 12, 8, 14, s1)
    m.box("body", -5, -5, -7.6, 10, 7, 1, bl)
    for k, (yaw, lean) in enumerate(((0, 0), (-34, 10), (34, 10))):
        prev, piv = "body", (0 if yaw == 0 else (-4 if yaw < 0 else 4), -5, -3)
        for i, r in enumerate((-10, 14, 18, 10)):
            nm = f"tail{k}{i}"
            m.bone(nm, piv, (r, 0, 0 if i else yaw * .8), prev)
            t = 4 - i * .5
            m.box(nm, -t / 2, -5.4, -t / 2, t, 6, t, s1, key=f"hn{i}")
            prev, piv = nm, (0, -5, 0)
        h = f"head{k}" if k else "head"
        m.bone(h, piv, (-20, yaw * -.4, -yaw * .5), prev)
        m.box(h, -2.5, -3, -5, 5, 4, 7, s1, decals=[(f, 5, 2, ["YY", "YK"], {"Y": "#FFE07A", "K": "#C2303A"}) for f in ("left", "right")], key="hh")
        m.box(h, -2, -1.5, -8, 4, 2, 3, s1, key="hs")
        for s in (-1, 1):
            m.box(h, s * 1.4 - .25, .5, -7.5, .5, 2, .5, Mat("#FFFFFF"), key="hf")
            m.box(h, 0 if s > 0 else -4, -2.5, 0, 4, 4, .5, Mat("#F06A3A", "feather"), rot=(0, s * -34, 0), pivot=(s * 2.2, 0, 1), key="hfr")
    prev, piv = "body", (0, -2, 7)
    for i, t in enumerate((6, 4, 2)):
        m.bone(f"tailb{i}", piv, ((-10, 10, 10)[i], 0, 0), prev)
        m.box(f"tailb{i}", -t / 2, -t / 2, 0, t, t, 7, s1)
        prev, piv = f"tailb{i}", (0, 0, 6.5)
    for i, (x, z) in enumerate(((-5, -4), (5, -4), (-5, 4), (5, 4))):
        m.bone(f"leg{i}", (x, 1, z), parent="body")
        m.box(f"leg{i}", -2, 0, -2, 4, 5, 4, s1, key="hl")
    star(m, "body", 0, -2, -8)
    return m


def knight(name, skin, hairc, armour, trim, cloth, fem=False):
    m = rig(Model(name), slim=fem)
    a, t = Mat(armour, "metal"), Mat(trim, "gold")
    m.a, m.t = a, t
    torso(m, a, Mat(cloth) if fem else None, fem)
    return m


def orion():
    m = rig(Model("orion"), slim=False)
    head(m, TAN, eyes("#5A86D8") + brows("#4A2E1E", 5, True) + mouth("flat") + [("front", 3, 12, ["BBBBBBBBBB", "BBB....BBB", "BBBBBBBBBB", ".BBBBBBBB."], {"B": "#5E3A24"})])
    hair(m, "#5E3A24", fringe=lambda x: [7, 5, 4, 4, 5, 3, 4, 3][x], side=10, back=15)
    pelt = Mat("#B98A5A", "fur")
    torso(m, Mat(TAN, "skin"))
    m.box("body", -4, 0, -2, 8, 12, 4, Mat("#7A4B2A", "leather", trim="#4A2E1E"), .2, fn=lambda f, x, y, w, h, c: None if f == "front" and x > y * .9 + 3 else c)
    m.box("body", -5.5, -1.5, -3, 11, 3.5, 6, pelt)
    m.box("body", -4, 9.5, -2, 8, 2, 4, Mat("#4A2E1E", "leather"), .35)
    for x in (-2, 0, 2):                                                     # his belt of three stars
        m.box("body", -.75, -.75, -.25, 1.5, 1.5, .5, Mat("#FFF2B8", "glow"), rot=(0, 0, 45), pivot=(x * 1.1, 10.5, -2.7), glow=True)
    skirt(m, pelt, 11, 6, 9, 8, 4)
    arms(m, Mat(TAN, "skin"), None, 12, 4)
    both(m, "arm", lambda b, s: cuff(m, b, 5, 4, Mat("#7A4B2A", "leather"), .3, 4))
    legs(m, Mat("#6B4A32"), Mat("#4A2E1E", "leather"), 6)
    m.bone("spear", (-1, 10, 0), (80, 0, 0), "right_arm")
    m.box("spear", -.5, -20, -.5, 1, 34, 1, Mat("#8A5A34", "wood"))
    m.box("spear", -1.5, -27, -.5, 3, 7, 1, Mat("#E8F0FA", "metal"), fn=lambda f, x, y, w, h, c: None if f in ("front", "back") and y < 3 and (x < 3 - y or x >= w - 3 + y) else c)
    m.scale = 1.1
    return m


def perseus():
    m = rig(Model("perseus"), slim=False)
    head(m, SKIN, eyes("#3E7FD0") + brows("#A8763A") + mouth("smile"))
    hair(m, "#E2B25A", fringe=lambda x: [7, 6, 5, 4, 4, 5, 4, 3][x], side=11, back=15)
    helm = Mat("#D9B048", "gold")
    m.box("head", -4, -8, -4, 8, 4, 8, helm, .9, fn=lambda f, x, y, w, h, c: None if f == "bottom" else c)
    for i in range(6):
        spike(m, "#C8323A", 0, -8.5, -3 + i * 1.6, 5 - abs(i - 2) * .5, 2, (-14 - i * 14, 0, 0), pattern="feather")
    for s in (-1, 1):
        feather_wing(m, s, Mat("#FFFFFF", "feather"), "#E6EEFA", 4.8, -6, 0, 3, 5, 1.5, 22, 20, bone="head", name=f"helmw{s}", yaw=60)
    plate = Mat("#D9B048", "gold")
    torso(m, plate, decals=[("front", 3, 3, ["LLL..LLL..", "...LL...LL", "..........", ".LL.LL.LL.", "...LL.....", ".LL.LL.LL."], {"L": "#A87A24"})])
    skirt(m, Mat("#C8323A", "cloth", trim="#E9B93F"), 10.5, 6, 11, 10, 4)
    arms(m, Mat(SKIN, "skin"), None, 12, 4)
    both(m, "arm", lambda b, s: (cuff(m, b, 5, 4, plate, .3, 4), cuff(m, b, -2.5, 3, plate, .6, 4)))
    legs(m, Mat(SKIN, "skin"), plate, 6)
    m.box("body", -4.5, 0, -.25, 9, 18, .5, Mat("#C8323A", "cloth", trim="#E9B93F"), rot=(9, 0, 0), pivot=(0, 0, 2.6))
    sword(m, "right_arm", Mat("#E8F0FA", "metal"), GOLD, Mat("#7A4B2A", "leather"), 14, 2, -1)
    m.bone("shield", (3, 6, -1), (0, 90, 0), "left_arm")
    m.box("shield", -4.5, -4.5, -1.5, 9, 9, 1, SILVER, decals=[("front", 5, 5, ["GGGGGGGG", "G......G", "G.GGGG.G", "G.G..G.G", "G.G..G.G", "G.GGGG.G", "G......G", "GGGGGGGG"], {"G": "#E9B93F"})])
    return m


def cassiopeia():
    m = rig(Model("cassiopeia"))
    head(m, SKIN, eyes("#8A5AC0") + brows("#5A3A7A") + mouth("small", "#B0406A"))
    hair(m, "#6A4A9A", fringe=lambda x: [9, 7, 5, 4, 3, 3, 3, 3][x], side=16, back=16)
    for x, z, w in ((-4.2, -1, 2), (4.2, -1, 2), (-2.5, 3.8, 4), (2.5, 3.8, 4)):
        lock(m, "#6A4A9A", x, -4, z, w, 13, 2, (6 if z > 0 else 0, 0, 0))
    m.box("head", -4, -9, -4, 8, 1.5, 8, GOLD, .7)
    for i, x in enumerate((-4, -2, 0, 2, 4)):                               # five points: the W of her stars
        spike(m, "#E9B93F", x, -9.2, -4.2, (4, 2.5, 5, 2.5, 4)[i], 1.5, (4, 0, x * 3), pattern="gold")
    gown = Mat("#8E4FB8", "cloth", trim="#E9B93F", trim_px=2)
    torso(m, gown, gown, True)
    m.box("body", -4, 0, -2, 8, 1.5, 4, Mat("#FFFFFF", "wool"), .9)
    skirt(m, gown, 9, 15, 13, 10, 3.6)
    arms(m, gown, Mat(SKIN, "skin"), 9)
    both(m, "arm", lambda b, s: cuff(m, b, 4, 3, Mat("#B98AE0"), .7))
    legs(m, gown, Mat("#5A3A7A"), 9)
    m.box("body", -5, 0, -.25, 10, 23, .5, Mat("#4A2A7A", "cloth", trim="#FFFFFF", trim_px=2), rot=(8, 0, 0), pivot=(0, 0, 2.8))
    m.bone("sceptre", (-1, 10, 0), (60, 0, 0), "right_arm")
    m.box("sceptre", -.5, -9, -.5, 1, 18, 1, GOLD)
    m.box("sceptre", -1.5, -12, -1.5, 3, 3, 3, Mat("#E8D0FF", "glow"), glow=True)
    return m


def andromeda():
    m = rig(Model("andromeda"))
    head(m, SKIN, eyes("#4FA3D8") + brows("#C88A9A") + mouth("small"))
    hair(m, "#F4D6E4", fringe=lambda x: [9, 8, 6, 5, 4, 5, 4, 4][x], side=16, back=16)
    for x, z, w in ((-4.2, -1, 2), (4.2, -1, 2), (-2.5, 3.8, 4), (2.5, 3.8, 4)):
        lock(m, "#F4D6E4", x, -4, z, w, 16, 2, (6 if z > 0 else 0, 0, 0))
    dress = Mat("#EDE6FA", "cloth", trim="#B48AE0", trim_px=3)
    torso(m, dress, dress, True)
    skirt(m, dress, 9, 13, 14, 10, 3.6)
    arms(m, Mat(SKIN, "skin"), None, 12)
    ch = Mat("#C8B4F0", "metal")
    for b, s in (("right_arm", -1), ("left_arm", 1)):
        cuff(m, b, 6.5, 2, ch, .5)
        for i in range(6):
            m.box(b, -.5 if i % 2 else -1, 8 + i * 1.6, -1 if i % 2 else -.5, 1 if i % 2 else 2, 2, 2 if i % 2 else 1, ch, key=f"ac{i % 2}", rot=(0, 0, 0), pivot=(s * .5, 0, 2))
    legs(m, Mat(SKIN, "skin"), Mat("#B48AE0"), 9)
    star(m, "head", 0, -7, -4.8, 1.5)
    m.hover = 2
    return m


def sculptor():
    m = rig(Model("sculptor"), slim=False)
    st, dk = Mat("#B8B4AC", "stone"), Mat("#8C887F", "stone")
    m.box("head", -3.5, -7, -3.5, 7, 7, 7, st, decals=[("front", 2, 5, ["GGG", "GGG"], {"G": "#FFE07A"}), ("front", 9, 5, ["GGG", "GGG"], {"G": "#FFE07A"}), ("front", 4, 10, ["DDDDDD"], {"D": "#6E6A62"})])
    m.box("body", -5.5, -1, -3, 11, 8, 6, st)
    m.box("body", -4, 7, -2.5, 8, 5, 5, dk)
    m.bones["right_arm"].pivot, m.bones["left_arm"].pivot = (-6.5, 1, 0), (6.5, 1, 0)
    for b, x in (("right_arm", -4), ("left_arm", -1)):
        m.box(b, x, -2.5, -2.5, 5, 6, 5, st, key="s1")
        m.box(b, x - .5, 3.5, -3, 6, 7, 6, dk, key="s2")
    for b in ("right_leg", "left_leg"):
        m.box(b, -2.25, 0, -2.5, 4.5, 12, 5, st, key="s3")
    m.box("right_arm", -.75, -10, -.75, 1.5, 10, 1.5, STEEL, rot=(80, 0, 0), pivot=(-1.5, 9, -2))
    m.bone("maul", (1.5, 9, -1), (80, 0, 0), "left_arm")
    m.box("maul", -.75, -9, -.75, 1.5, 12, 1.5, Mat("#8A5A34", "wood"))
    m.box("maul", -2.5, -13, -2, 5, 4, 4, Mat("#8A5A34", "wood"))
    star(m, "body", 0, 2, -3.3)
    m.scale = 1.05
    return m


def fornax():
    m = Model("fornax")
    iron, fire = Mat("#5A4F55", "stone"), Mat("#FF9A2E", "glow")
    m.bone("body", (0, 20, 0))
    m.box("body", -6, -13, -5, 12, 13, 10, iron, fn=lambda f, x, y, w, h, c: None if f == "front" and 5 <= x < w - 5 and 12 <= y < h - 3 else c)
    m.box("body", -4, -7.5, -4, 8, 6, 5, fire, glow=True)
    m.box("body", -4.5, -15, -4, 9, 2, 8, Mat("#7A6A6E", "stone"))
    m.box("body", -2.5, -20, 0, 5, 6, 4, iron)
    m.box("body", -2, -20.5, .5, 4, .5, 3, fire, glow=True)
    m.box("body", -4, -11.5, -5.5, 2.5, 2, .75, fire, glow=True)
    m.box("body", 1.5, -11.5, -5.5, 2.5, 2, .75, fire, glow=True)
    for x in (-2.5, 0, 2.5):
        m.box("body", x - .5, -7, -5.25, 1, 5.5, .75, Mat("#2A2428", "metal"), key="grate")
    for s, a in ((-1, "right_arm"), (1, "left_arm")):
        m.bone(a, (s * 6.5, -9, 0), parent="body")
        m.box(a, -1.5, -1, -1.5, 3, 7, 3, iron, key="fa")
        m.box(a, -2.5, 6, -2.5, 5, 4, 5, Mat("#7A6A6E", "stone"), key="fh")
        m.bone(f"leg{0 if s < 0 else 1}", (s * 3.5, 0, 0), parent="body")
        m.box(f"leg{0 if s < 0 else 1}", -2, 0, -2, 4, 4, 4, iron, key="fl")
    return m


def sagitta():
    m = Model("sagitta")
    m.bone("body", (0, 12, 0))
    g = Mat("#FFE08A", "gold")
    m.box("body", -.75, -.75, -12, 1.5, 1.5, 26, g)
    for i, (w, z) in enumerate(((6, -13), (4, -15.5), (2, -18))):
        m.box("body", -w / 2, -.75, z, w, 1.5, 2.5, Mat("#FFF6D0", "metal"))
        m.box("body", -.75, -w / 2, z, 1.5, w, 2.5, Mat("#FFF6D0", "metal"))
    for a in range(0, 360, 90):
        m.box("body", -.25, 0, 0, .5, 4.5, 7, Mat("#8FC4F2", "feather"), rot=(-18, 0, a + 45), pivot=(0, 0, 8), key="sf")
    m.box("body", -1.5, -1.5, -6, 3, 3, 3, Mat("#7FD0F6", "gem"))
    m.bone("spin", (0, 0, 2), (90, 0, 0), "body")
    for i in range(12):
        m.box("spin", -1, -.25, -.25, 2, .5, .5, Mat("#FFF2B8", "glow"), rot=(0, i * 30, 0), pivot=(math.sin(i * math.pi / 6) * 4.4, 0, math.cos(i * math.pi / 6) * 4.4), glow=True, key="sr")
    m.hover = 3
    return m


def triangulum():
    m = Model("triangulum")
    m.bone("body", (0, 14, 0))
    m.bone("spin", (0, 0, 0), (0, 0, 0), "body")
    gl = Mat("#BFE0FF", "gem")
    for i in range(9):
        w = 14 - i * 1.5
        m.box("spin", -w / 2, 5 - i * 1.5, -1.5, w, 1.5, 3, gl)
    m.box("spin", -1.5, -9, -1.5, 3, 1.5, 3, GOLD)
    for s in (-1, 1):
        m.box("spin", s * 7 - 1.25, 5.25, -2, 2.5, 2.5, 4, GOLD, key="tc")
    m.box("spin", -2, -.5, -2.25, 4, 4, 4.5, Mat("#FFFFFF", "glow"), glow=True)
    m.box("spin", -1, .5, -2.5, 2, 2, 5, Mat("#2A3C6E", "gem"))
    m.hover = 3
    return m


def norma():
    m = Model("norma")
    m.bone("body", (0, 13, 0))
    w = Mat("#C89A5A", "wood")
    m.box("body", -7, -10, -1.25, 3, 19, 2.5, w, decals=[("front", 4, 2 + i * 4, ["KK"], {"K": "#5A3A20"}) for i in range(9)])
    m.box("body", -7, 6, -1.25, 16, 3, 2.5, w, decals=[("front", 6 + i * 4, 0, ["K", "K"], {"K": "#5A3A20"}) for i in range(7)])
    m.box("body", -1, 0, -.75, 2, 16, 1.5, STEEL, rot=(0, 0, -47), pivot=(-5.5, -4, 0))
    e = ["KK", "KW"]
    m.box("body", -7.5, -13, -2, 4, 4, 4, GOLD, decals=[("front", 1, 3, e, {"K": "#14141C", "W": "#FFFFFF"}), ("front", 5, 3, e, {"K": "#14141C", "W": "#FFFFFF"})])
    for x, y in ((-5.5, 7.5), (7.5, 7.5)):
        m.box("body", x - 1, y - 1, -1.75, 2, 2, 3.5, GOLD, key="nb")
    star(m, "body", -1, 4, -1.6, 2)
    m.hover = 2
    return m
