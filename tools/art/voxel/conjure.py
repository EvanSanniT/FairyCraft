"""Things that spells make: Ice-Make's weapons and beasts, Earth's rocks, and what later schools call up.

Read by ConjureFx.java. Three conventions, told by the model's flags:
  up      a held or thrown thing: its grip is at (0, 0, 0) and it points up (-y)
  feet    a creature or a building: it stands with its feet at y 24 and looks along -z
  (none)  a thing that flies as it is: centred on (0, 0, 0), looking along -z
"""

from __future__ import annotations

import math

import creatures
from figure import spike
from voxkit import Mat, Model, shift

ICE, DEEP, FROST = "#8FDCFB", "#4FA9E0", "#E4F8FF"


def thing(name, *flags, scale=1.0):
    m = Model(name)
    m.flags = list(flags)
    m.scale = scale
    m.bone("root", (0, 0, 0))
    return m


def ice(c=ICE):
    return Mat(c, "ice")


def edge(m, mat, w, h, d, y, x=0, z=0, bone="root", tip=True, both=True, rot=None, pivot=None, line=None):
    """A flat blade growing up from y, its end cut to a point; `both` False gives a single-edged one."""
    e = line

    def fn(face, px, py, bw, bh, c):
        if face in ("front", "back"):
            q = px if face == "front" else bw - 1 - px
            if tip and py < (bw / 2 if both else bw):
                if both and (q < bw / 2 - py - .5 or q > bw / 2 + py - .5) or not both and q < bw - py - 1:
                    return None
            if e and (q == 0 or both and q == bw - 1):
                return (*shift(e, 1.0), 255)
        return c
    return m.box(bone, x - w / 2, y - h, z - d / 2, w, h, d, mat, fn=fn, rot=rot, pivot=pivot)


def shards(m, bone, pts, col=ICE, tip=FROST, pattern="ice", hook=0):
    for x, y, z, ln, t, rx, rz in pts:
        spike(m, col, x, y, z, ln, t, (rx, 0, rz), bone=bone, pattern=pattern, tip=tip, hook=hook)


def shaft(m, mat, up, down=6, t=1.5, wrap=None):
    m.box("root", -t / 2, -up, -t / 2, t, up + down, t, mat)
    if wrap:
        for y in (-2, 1.5):
            m.box("root", -t / 2, y, -t / 2, t, 1, t, wrap, .3, key="wrap")


# ---------------------------------------------------------------- Ice-Make

def ice_hammer():
    m = thing("ice_hammer", "up")
    a, b, c = ice(), ice(DEEP), ice(FROST)
    shaft(m, b, 22, 6, 2, c)
    m.box("root", -9, -30, -5, 18, 10, 10, a)
    for s in (-1, 1):
        m.box("root", s * 9 - 1.5, -31, -6, 3, 12, 12, b, key="cap")
        m.box("root", s * 11.5 - 1, -29, -4, 2, 8, 8, c, key="face")
    m.box("root", -2, -31, -5.5, 4, 12, 11, c)
    shards(m, "root", [(0, -31, 0, 6, 3, 0, 0), (0, 6, 0, 4, 2, 180, 0)])
    return m


def ice_axe():
    m = thing("ice_axe", "up")
    a, b, c = ice(), ice(DEEP), ice(FROST)
    shaft(m, b, 30, 8, 2, c)
    for s in (-1, 1):
        for i, (w, h) in enumerate(((3, 9), (3, 12), (3, 16), (2, 20))):
            m.box("root", s * (2.4 + i * 2.7) - w / 2, -24 - h / 2, -1.25 + i * .25, w, h, 2.5 - i * .5, c if i == 3 else a, key=f"ax{i}")
    m.box("root", -2.5, -28, -2.5, 5, 9, 5, b)
    shards(m, "root", [(0, -29, 0, 8, 3, 0, 0), (0, 8, 0, 5, 2, 180, 0)])
    return m


def ice_sword():
    """Cold Excalibur: a broad crystal greatsword with a winged guard."""
    m = thing("ice_sword", "up")
    a, b, c = ice(), ice(DEEP), ice(FROST)
    m.box("root", -1, -2, -1, 2, 9, 2, b)
    m.box("root", -1.5, 6.5, -1.5, 3, 3, 3, c)
    m.box("root", -2, -5, -1.5, 4, 3.5, 3, b)
    shards(m, "root", [(s * 1.5, -3.5, 0, 9, 3, 0, s * 78) for s in (-1, 1)] + [(s * 1.5, -4, 0, 6, 2.5, 0, s * 50) for s in (-1, 1)])
    edge(m, a, 6, 34, 1.5, -4, line=FROST)
    edge(m, c, 2, 28, 2, -5)
    return m


def ice_scythe():
    m = thing("ice_scythe", "up")
    a, b, c = ice(), ice(DEEP), ice(FROST)
    shaft(m, b, 32, 12, 1.5, c)
    m.box("root", -2, -34, -1.5, 4, 5, 3, b)
    m.bone("blade", (1, -32, 0), (0, 0, 0), "root")
    prev, x = "blade", 0
    for i, (ln, h) in enumerate(((7, 6), (7, 5.5), (6, 4.5), (5, 3.5), (4, 2))):
        nm = f"bl{i}"
        m.bone(nm, (x, 0, 0), (0, 0, 13), prev)
        m.box(nm, -.5, -h / 2, -.6 + i * .06, ln + .5, h, 1.2 - i * .12, a, fn=lambda f, px, py, w, hh, col, l=i: (*shift(FROST, 1.0), 255) if f in ("front", "back") and py >= hh - 2 else None if l == 4 and f in ("front", "back") and py < px * hh / w - 1 and f == "front" else col)
        prev, x = nm, ln
    shards(m, "root", [(-1.5, -32, 0, 6, 2.5, 0, -80), (0, -34, 0, 5, 2, 0, 0)])
    return m


def ice_gungnir():
    """A long war spear with a barbed head and an ice spiral round the shaft."""
    m = thing("ice_gungnir", "up")
    a, b, c = ice(), ice(DEEP), ice(FROST)
    m.box("root", -1, -22, -1, 2, 46, 2, b)
    for i in range(10):
        m.box("root", -2, -.5, -2, 4, 1, 4, c, rot=(0, i * 36, 12), pivot=(0, -18 + i * 3.6, 0), key="sp")
    edge(m, a, 7, 16, 2, -22, line=FROST)
    edge(m, c, 3, 20, 3, -21)
    shards(m, "root", [(s * 2, -22, 0, 7, 2.5, 0, s * 128) for s in (-1, 1)] + [(0, 24, 0, 6, 2.5, 180, 0)])
    return m


def ice_arrow():
    m = thing("ice_arrow", "up")
    m.box("root", -.5, -12, -.5, 1, 26, 1, ice(DEEP))
    edge(m, ice(FROST), 4, 7, 1, -11, line="#FFFFFF")
    for k in range(3):
        m.box("root", -.25, 7, .4, .5, 7, 3, ice(), rot=(0, k * 120, 0), key="fl")
    return m


def ice_bow():
    """Super Freeze Arrow: a great recurve bow with its arrow drawn."""
    m = thing("ice_bow", "", scale=1.2)
    a, b, c = ice(), ice(DEEP), ice(FROST)
    m.box("root", -1.5, -3, -1.5, 3, 6, 3, b)
    for s in (-1, 1):
        prev, piv = "root", (0, s * 2.5, 0)
        for i, (ln, t) in enumerate(((7, 3), (7, 2.5), (6, 2), (5, 1.5))):
            nm = f"limb{s}{i}"
            m.bone(nm, piv, (s * (16, 14, 6, -34)[i], 0, 0), prev)
            m.box(nm, -t / 2, -ln if s < 0 else 0, -t / 2, t, ln, t, a if i % 2 == 0 else c, key=f"lb{i}")
            prev, piv = nm, (0, s * ln, 0)
        m.box("root", -.25, -20 if s < 0 else 0, -.25, .5, 20, .5, Mat(FROST, "glow"), rot=(s * 14, 0, 0), pivot=(0, 0, 13), glow=True, key="st")
    m.bone("arrow", (0, 0, 13), (90, 0, 0), "root")
    m.box("arrow", -.5, -22, -.5, 1, 22, 1, b)
    edge(m, c, 4, 6, 1, -21, bone="arrow", line="#FFFFFF")
    return m


def ice_crescent():
    """A thrown blade shaped like the new moon."""
    m = thing("ice_crescent", "")
    for i in range(-3, 4):
        w = 3.5 - abs(i) * .7
        m.box("root", -2.4, -.5, -w, 4.8, 1, w, ice(FROST if abs(i) == 3 else ICE), rot=(0, i * -21, 0), pivot=(math.sin(math.radians(i * 21)) * 9, 0, 9 - math.cos(math.radians(i * 21)) * 9), key=f"cr{abs(i)}")
    return m


def ice_saucer():
    m = thing("ice_saucer", "")
    a, b, c = ice(), ice(DEEP), ice(FROST)
    for i in range(4):
        m.box("root", -9, -1, -3.75, 18, 2, 7.5, a, rot=(0, i * 45, 0), key="disc")
        m.box("root", -5, -2, -2, 10, 4, 4, b, rot=(0, i * 45 + 22, 0), key="hub")
    for i in range(8):
        t = math.radians(i * 45)
        m.box("root", -2, -.5, -3.5, 4, 1, 4, c, rot=(0, i * 45 + 24, 0), pivot=(-math.sin(t) * 9, 0, -math.cos(t) * 9), key="tooth",
              fn=lambda f, px, py, w, h, col: None if f in ("top", "bottom") and (px > py + 1 if f == "bottom" else px > py + 1) else col)
    return m


def ice_cannon():
    """The shoulder cannon Gray makes: a fat barrel with a flared mouth, a grip and a sight."""
    m = thing("ice_cannon", "")
    a, b, c = ice(), ice(DEEP), ice(FROST)
    for i in range(2):
        m.box("root", -3.5, -3.5, -14, 7, 7, 24, a, rot=(0, 0, i * 45), key="bar")
        m.box("root", -4.5, -4.5, -17, 9, 9, 4, b, rot=(0, 0, i * 45), key="mouth")
        m.box("root", -4, -4, 7, 8, 8, 5, b, rot=(0, 0, i * 45), key="butt")
        m.box("root", -4, -4, -6, 8, 8, 2, c, rot=(0, 0, i * 45), key="band")
    m.box("root", -2.5, -2.5, -17.4, 5, 5, 1, Mat("#123A66"))
    m.box("root", -1, 4, -3, 2, 6, 3, b)
    m.box("root", -.5, -8, -9, 1, 4, 2, c)
    return m


def ice_ball():
    m = thing("ice_ball", "")
    for i in range(3):
        m.box("root", -3, -3, -3, 6, 6, 6, ice(FROST if i else ICE), rot=(i * 30, i * 30, i * 15), key="b")
    return m


def recolour(m, name, *flags):
    """A creature cut from ice: its star is taken off and every bone keeps its joints for running and flying."""
    m.name = name
    m.flags = list(flags)
    drop = [n for n, b in m.bones.items() if n in m.glow]
    for n in drop:
        del m.bones[n]
    m.glow.clear()
    return m


def icy(fn):
    """Runs a creature builder with every colour turned into ice."""
    def mat(base, pattern="cloth", *a, **k):
        return Mat(base, "ice")
    old = creatures.Mat
    creatures.Mat = mat
    try:
        return fn()
    finally:
        creatures.Mat = old


def ice_eagle():
    m = recolour(icy(lambda: creatures.bird("ice_eagle", ICE, FROST, FROST, 3, tail=DEEP, leg=DEEP, span=17, legs_len=3, beak_t=2)), "ice_eagle", "feet")
    shards(m, "head", [(0, -4.6, 1, 4, 1.5, -40, 0)])
    return m


def ice_tiger():
    """Snow Tiger: a heavy running cat with sabre teeth and dark stripes in the ice."""
    m = icy(lambda: creatures.beast("ice_tiger", ICE, FROST, body=(9, 9, 18), leg=9, head=(8, 7, 7), snout=(4.5, 3, 3), ears="round", tail=4, eye="#1B4E8C"))
    recolour(m, "ice_tiger", "feet")
    for i in range(4):
        for s in (-1, 1):
            m.box("body", s * 4.6 - .25, -8 + (i % 2), -6 + i * 4, .5, 5, 1.5, ice(DEEP), key="str")
        m.box("body", -3, -9.3, -6 + i * 4, 6, .5, 1.5, ice(DEEP), key="str2")
    for s in (-1, 1):
        shards(m, "head", [(s * 1.6, .6, -8, 4, 1, 180, 0)], FROST, "#FFFFFF")
    prev, piv = "tail", (0, 0, 3)
    for i in range(4):
        m.bone(f"tl{i}", piv, (24, 0, 0), prev)
        m.box(f"tl{i}", -1, -1, 0, 2, 2, 5, ice(DEEP if i % 2 else ICE), key=f"tl{i % 2}")
        prev, piv = f"tl{i}", (0, 0, 4.6)
    for i in range(2):
        shards(m, f"leg{i}", [(k * .9, 7.6, -1, 2, .75, 100, 0) for k in (-1, 0, 1)], FROST, "#FFFFFF")
    return m


def ice_mouse():
    m = icy(lambda: creatures.beast("ice_mouse", ICE, FROST, body=(6, 6, 9), leg=3, head=(6, 5, 5), snout=(2.5, 2, 3), ears="none", tail=3, eye="#1B4E8C"))
    recolour(m, "ice_mouse", "feet")
    for n in [n for n in m.bones if n.startswith("head_k")]:
        m.bones[n].boxes = []
    for s in (-1, 1):
        m.box("head", -2, -4, -.5, 4, 4, 1, ice(FROST), rot=(0, 0, s * 24), pivot=(s * 2.6, -3, -1), key="ear2")
    prev, piv = "tail", (0, 0, 2.5)
    for i in range(3):
        m.bone(f"tl{i}", piv, (14, 0, 0), prev)
        m.box(f"tl{i}", -.5, -.5, 0, 1, 1, 5, ice(DEEP), key="tl")
        prev, piv = f"tl{i}", (0, 0, 4.7)
    return m


def ice_knight():
    """One of the Heavy Knights: closed helm, tower shield, lance held low."""
    m = thing("ice_knight", "feet", scale=1.05)
    a, b, c = ice(), ice(DEEP), ice(FROST)
    m.bone("body", (0, 0, 0))
    m.box("body", -5, 0, -3, 10, 7, 6, a)
    m.box("body", -4, 6.5, -2.5, 8, 6, 5, b)
    m.bone("head", (0, 0, 0))
    m.box("head", -4, -9, -4, 8, 9, 8, a, decals=[("front", 2, 8, ["KKKKKKKKKKKK", ".....KK.....", ".....KK....."], {"K": "#1B4E8C"})])
    shards(m, "head", [(0, -9, 0, 7, 2.5, -24, 0)])
    for n, s in (("right_arm", -1), ("left_arm", 1)):
        m.bone(n, (s * 6, 2, 0), (-24 if s > 0 else -50, 0, 0))
        m.box(n, -2.5 + s, -2, -2.5, 5, 13, 5, a, key="arm")
        m.box(n, -3.5 + s, -3.5, -3.5, 7, 4, 7, c, key="pau")
    m.box("left_arm", -4.5, 0, -6, 10, 17, 1.5, c, rot=(24, 0, 0), decals=[("front", 8, 4, ["KKKK", ".KK.", ".KK.", ".KK.", ".KK.", "KKKK"], {"K": DEEP})])
    m.bone("lance", (-1, 10, 0), (140, 0, 0), "right_arm")
    m.box("lance", -1, -8, -1, 2, 16, 2, b)
    shards(m, "lance", [(0, -7, 0, 24, 6, 0, 0)])
    for n, s in (("right_leg", -1), ("left_leg", 1)):
        m.bone(n, (s * 2.5, 12, 0))
        m.box(n, -2.25, 0, -2.25, 4.5, 12, 4.5, a, key="leg")
        m.box(n, -2.5, 8, -3.5, 5, 4, 6, b, key="boot")
    return m


def ice_knuckle():
    """Ice fists on thick wrists, punching out of the floor."""
    m = thing("ice_knuckle", "feet")
    a, b, c = ice(), ice(DEEP), ice(FROST)
    m.box("root", -3.5, 8, -3.5, 7, 16, 7, b)
    m.box("root", -5, 0, -4.5, 10, 9, 9, a)
    for i in range(4):
        m.box("root", -5.25 + i * 2.65, -2.5, -5, 2.4, 5, 9.5, c if i % 2 else a, key=f"kn{i % 2}")
    m.box("root", -6.5, 2, -5.5, 3, 6, 5, a)
    return m


def ice_foot():
    """Titan Feet: a giant's armoured foot, out of the sky."""
    m = thing("ice_foot", "feet", scale=1.5)
    a, b, c = ice(), ice(DEEP), ice(FROST)
    m.box("root", -5, -8, -3, 10, 24, 10, a)
    m.box("root", -6, 0, -4, 12, 4, 12, c)
    m.box("root", -6, 14, -12, 12, 9, 20, a)
    m.box("root", -6.5, 21, -13, 13, 3, 22, b)
    for i in range(4):
        m.box("root", -6 + i * 3.1, 17, -15, 2.75, 5, 4, c, key="toe")
    shards(m, "root", [(0, 16, 8, 8, 3, -110, 0)])
    return m


def ice_spikes():
    """A cluster of great crystals."""
    m = thing("ice_spikes", "feet")
    shards(m, "root", [(0, 24, 0, 30, 9, 0, 0), (-5, 24, 1, 20, 7, 6, -18), (5, 24, -1, 22, 7, -4, 17), (1, 24, -5, 17, 6, 20, 5),
                       (-1, 24, 5, 16, 6, -20, -6), (-8, 24, -2, 10, 5, 8, -36), (8, 24, 3, 11, 5, -8, 35)])
    return m


def ice_wall():
    """Wall: a rampart of upright slabs, thickest in the middle."""
    m = thing("ice_wall", "feet")
    for i in range(-3, 4):
        h = 34 - abs(i) * 3 + (i % 2) * 3
        m.box("root", i * 6.5 - 3.5, 24 - h, -2 + (i % 2) * .75, 7, h, 4, ice(ICE if i % 2 else "#A8E6FF"), key=f"w{h}{i % 2}")
        shards(m, "root", [(i * 6.5, 25 - h, .5, 7, 5, 0, i * 3)])
    m.box("root", -24, 20, -3.5, 48, 4, 7, ice(DEEP))
    return m


def ice_rampart():
    """Rampart: a castle wall with teeth and two round towers."""
    m = thing("ice_rampart", "feet")
    a, b, c = ice(), ice(DEEP), ice(FROST)
    m.box("root", -22, -4, -2.5, 44, 28, 5, a)
    for i in range(6):
        m.box("root", -20 + i * 7, -8, -3, 4.5, 4.5, 6, c, key="mer")
    for s in (-1, 1):
        m.box("root", s * 24 - 5, -14, -5, 10, 38, 10, b, key="tow")
        m.box("root", s * 24 - 6, -16, -6, 12, 4, 12, c, key="top")
        shards(m, "root", [(s * 24, -16, 0, 10, 8, 0, 0)])
    m.box("root", -5, 8, -3.2, 10, 16, 1, b)
    return m


def ice_cage():
    """Prison: thick bars that close over the target, frozen to the ground."""
    m = thing("ice_cage", "feet")
    a, b, c = ice(), ice(DEEP), ice(FROST)
    n = 10
    for i in range(n):
        t = math.radians(i * 360 / n)
        m.box("root", -1.25, -14, -1.25, 2.5, 38, 2.5, a, rot=(0, math.degrees(t), 0), pivot=(math.sin(t) * 13, 0, math.cos(t) * 13), key="bar")
    for y, r in ((22, 14), (-14, 13.5)):
        for i in range(12):
            t = math.radians(i * 30)
            m.box("root", -4, -1.5, -1.5, 8, 3, 3, b, rot=(0, math.degrees(t), 0), pivot=(math.sin(t) * r, y, math.cos(t) * r), key="ring")
    for i in range(6):
        t = i * 60
        m.box("root", -1, 0, 0, 2, 2, 14, c, rot=(-34, t, 0), pivot=(0, -23, 0), key="roof")
    shards(m, "root", [(0, -22, 0, 9, 5, 0, 0)])
    return m


def ice_diamond():
    """Diamond Cage: one cut crystal round the target. The faces are open so the captive shows."""
    m = thing("ice_diamond", "feet")
    a, c = ice(), ice(FROST)
    for i in range(6):
        t = i * 60
        m.box("root", -1, 0, -1, 2, 18, 2, c, rot=(-44, t, 0), pivot=(0, -24, 0), key="up")
        m.box("root", -1, -37, -1, 2, 38, 2, c, rot=(19, t, 0), pivot=(0, 24, 0), key="dn")
        q = math.radians(t + 30)
        m.box("root", -6.5, -1, -1, 13, 2, 2, a, rot=(0, t + 30, 0), pivot=(math.sin(q) * 11.5, -11 + 0, math.cos(q) * 11.5), key="gi")
        m.box("root", -5.5, -4, -.25, 11, 8, .5, a, rot=(-40, t + 30, 0), pivot=(math.sin(q) * 6.5, -17, math.cos(q) * 6.5), key="fa")
    shards(m, "root", [(0, -23, 0, 8, 5, 0, 0)])
    return m


def ice_cocoon():
    """Cocoon: an egg of overlapping plates."""
    m = thing("ice_cocoon", "feet")
    for r, (y, rad, tilt, h) in enumerate(((17, 12, -14, 14), (6, 14, 0, 14), (-5, 12, 20, 13), (-14, 7, 48, 11))):
        for i in range(10):
            t = math.radians(i * 36 + r * 18)
            m.box("root", -4.5, -h / 2, -1, 9, h, 2, ice((ICE, "#A8E6FF", FROST)[(i + r) % 3]), rot=(-tilt, math.degrees(t), 0),
                  pivot=(math.sin(t) * rad, y, math.cos(t) * rad), key=f"p{r}{(i + r) % 3}")
    shards(m, "root", [(0, -17, 0, 9, 6, 0, 0)])
    return m


def ice_coffin():
    """Iced Shell: a great uncut crystal that closes over the target."""
    m = thing("ice_coffin", "feet")
    for i, (w, y0, y1) in enumerate(((26, 24, 4), (30, 10, -10), (22, -8, -20), (13, -18, -27))):
        for k in range(2):
            m.box("root", -w / 2, y1, -w / 2, w, y0 - y1, w, ice((ICE, "#A8E6FF", ICE, FROST)[i]), rot=(0, 45 * k + i * 11, 0), key=f"c{i}")
    shards(m, "root", [(-12, 24, -8, 16, 8, 12, -30), (13, 24, 6, 14, 8, -10, 34), (3, 24, -14, 12, 7, 34, 6), (-4, 24, 14, 12, 7, -34, -8), (0, -25, 0, 9, 7, 0, 0)])
    return m


def ice_net():
    m = thing("ice_net", "feet")
    a, c = ice(), ice(FROST)
    for i in range(-3, 4):
        ln = 40 - abs(i) * 5
        lift = abs(i) * 2.2
        m.box("root", i * 6 - .5, 19 + lift, -ln / 2, 1, 1, ln, a, key=f"n{abs(i)}")
        m.box("root", -ln / 2, 19 + lift, i * 6 - .5, ln, 1, 1, a, key=f"m{abs(i)}")
        for k in (-1, 1):
            shards(m, "root", [(i * 6, 21, k * ln / 2, 5, 3, 0, 0), (k * ln / 2, 21, i * 6, 5, 3, 0, 0)])
    for x in range(-2, 3):
        for z in range(-2, 3):
            m.box("root", x * 6 - 1, 18.5 + max(abs(x), abs(z)) * 2.2, z * 6 - 1, 2, 2, 2, c, key="knot")
    return m


def ice_floor():
    """Floor: a sheet of ice with a snowflake cut in it and a jagged rim."""
    m = thing("ice_floor", "feet")
    a, b, c = ice(), ice(DEEP), ice(FROST)
    for i in range(4):
        m.box("root", -24, 23, -10, 48, 1, 20, a, rot=(0, i * 45, 0), pivot=(0, .02 * i, 0), key="fl")
    for i in range(6):
        m.box("root", -1, 22.4, -20, 2, 1, 20, c, rot=(0, i * 60, 0), key="arm")
        for z in (-9, -15):
            for s in (-1, 1):
                m.box("root", -.75, 22.4, -6, 1.5, 1, 6, c, rot=(0, i * 60, 0), pivot=(math.sin(math.radians(i * 60)) * z, 0, math.cos(math.radians(i * 60)) * z), key="tw") if s < 0 else None
    for i in range(12):
        t = math.radians(i * 30)
        shards(m, "root", [(math.sin(t) * 24, 24, math.cos(t) * 24, 5 + (i * 5 % 4), 4, -math.cos(t) * 26, math.sin(t) * 26)])
    return m


# ---------------------------------------------------------------- Earth

# Sunlit rock, not grey (Evan, Dec 25: the earlier look felt warmer).
IRON, IRON2, DIRT = "#CC9058", "#9A6334", "#D0803A"


def rock(c=IRON):
    return Mat(c, "rock")


def earth_boulder():
    m = thing("earth_boulder", "")
    for i, (w, h, d) in enumerate(((16, 14, 14), (14, 16, 13), (13, 13, 17), (15, 12, 15))):
        m.box("root", -w / 2, -h / 2, -d / 2, w, h, d, rock((IRON, IRON2, "#E2AA68", IRON)[i]), rot=(i * 24, i * 38, i * 17))
    return m


def earth_fist():
    """Iron Rock Fist: a stone forearm with banded iron plates and heavy knuckles, pointing along -z."""
    m = thing("earth_fist", "", scale=1.15)
    a, b, c = rock(), rock(IRON2), Mat("#6E4A34", "metal")
    m.box("root", -6, -5.5, -7, 12, 11, 10, a)
    for i in range(4):
        m.box("root", -6.25 + i * 3.15, -6, -10.5, 2.9, 7, 5, b if i % 2 else a, key=f"kn{i % 2}")
        m.box("root", -6.25 + i * 3.15, 1, -9, 2.9, 4, 3, b, key="kf")
    m.box("root", -8, -2, -8, 3, 7, 6, b)
    for i in range(4):
        w = 9 + i * 1.25
        m.box("root", -w / 2, -w / 2 + .25, 2 + i * 6, w, w - .5, 6.5, a if i % 2 else b)
        m.box("root", -w / 2 - .5, -w / 2 - .25, 3 + i * 6, w + 1, w + .5, 1.5, c)
    return m


def earth_knuckle():
    """A fist of rock punching up out of the ground."""
    m = thing("earth_knuckle", "feet", scale=1.2)
    a, b, c = rock(), rock(IRON2), Mat("#6E4A34", "metal")
    m.box("root", -4.5, 6, -4.5, 9, 18, 9, b)
    m.box("root", -5, 13, -5, 10, 2, 10, c)
    m.box("root", -6, -3, -5.5, 12, 10, 11, a)
    for i in range(4):
        m.box("root", -6.25 + i * 3.15, -6, -6, 2.9, 6, 11.5, b if i % 2 else a, key=f"kn{i % 2}")
    m.box("root", -8, -1, -6.5, 3.5, 7, 6, b)
    shards(m, "root", [(-7, 24, 3, 8, 6, 0, -30), (7, 24, -3, 9, 6, 0, 30), (0, 24, 7, 8, 6, -30, 0)], IRON, "#F8D490", "rock")
    return m


def earth_wall():
    """Iron Rock Wall: three carved slabs shoulder to shoulder, with a rubble foot."""
    m = thing("earth_wall", "feet")
    for i, (x, h, y) in enumerate(((-15, 32, 0), (0, 38, -1), (15, 33, .5))):
        m.box("root", x - 7.5, 24 - h, -3 + y, 15, h, 6, rock((IRON, "#E2AA68", IRON)[i]))
        m.box("root", x - 8, 24 - h - 1, -3.5 + y, 16, 4, 7, rock(IRON2), key="cap")
        m.box("root", x - 4, 24 - h + 9, -3.75 + y, 8, 8, 1, Mat(IRON2, "metal"), key="seal",
              decals=[("front", 2, 2, ["GGGGGGGGGGGG", "G..........G", "G.GGGGGGGG.G", "G.G......G.G", "G.G.GGGG.G.G", "G.G.G..G.G.G", "G.G.GGGG.G.G", "G.G......G.G", "G.GGGGGGGG.G", "G..........G", "GGGGGGGGGGGG"], {"G": "#D8A24C"})])
    for i in range(9):
        m.box("root", -2.5, -2, -2.5, 5, 4, 5, rock(IRON2 if i % 2 else DIRT), rot=(i * 31, i * 47, i * 13), pivot=(-21 + i * 5.2, 23, -4 + (i % 3) * .8), key=f"rub{i % 2}")
    return m


def earth_spikes():
    m = thing("earth_spikes", "feet")
    shards(m, "root", [(0, 24, 0, 32, 11, 0, 0), (-7, 24, 1, 22, 9, 4, -16), (7, 24, -1, 24, 9, -6, 15), (1, 24, -7, 18, 8, 18, 4),
                       (-1, 24, 7, 18, 8, -18, -5), (-11, 24, -3, 12, 7, 8, -32), (11, 24, 4, 12, 7, -8, 32)], IRON, "#F8D490", "rock")
    return m


def earth_pillar():
    m = thing("earth_pillar", "feet")
    m.box("root", -7, -10, -7, 14, 34, 14, rock())
    m.box("root", -7, -10, -7, 14, 34, 14, rock("#E2AA68"), -.25, rot=(0, 45, 0))
    for y in (-13, 4, 20):
        m.box("root", -8.5, y, -8.5, 17, 4, 17, rock(IRON2), key="cap")
    return m


def earth_slab():
    m = thing("earth_slab", "")
    m.box("root", -12, -3, -9, 24, 6, 18, rock())
    m.box("root", -10, -4.5, -7, 20, 9, 14, rock("#E2AA68"))
    m.box("root", -9, -3.5, -11, 14, 6, 6, rock(IRON2), rot=(0, 20, 8))
    return m


def earth_tablet():
    """A standing slate carved with prayers."""
    m = thing("earth_tablet", "feet")
    lines = ["GG.GGG.G.GG.GGGG", "................", "G.GGGG.GG.G.GG.G", "................"]
    m.box("root", -10, -10, -2, 20, 34, 4, rock("#C28D56"), decals=[("front", 12, 10 + i * 8, lines, {"G": "#E3B25C"}) for i in range(6)])
    m.box("root", -8, -14, -2, 16, 5, 4, rock("#C28D56"))
    m.box("root", -12, 20, -4, 24, 4, 8, rock(IRON2))
    return m


def earth_beads():
    """A ring of prayer beads, each as big as a head, with one gold bead."""
    m = thing("earth_beads", "")
    n = 14
    for i in range(n):
        t = math.radians(i * 360 / n)
        c = Mat("#D8A24C", "gold") if i == 0 else rock("#8E5A34" if i % 2 else "#754625")
        for k in range(2):
            m.box("root", -2.5, -2.5, -2.5, 5, 5, 5, c, rot=(k * 45, math.degrees(t), k * 45), pivot=(math.sin(t) * 15, 0, math.cos(t) * 15), key=f"bd{0 if i == 0 else 1 + i % 2}{k}")
    return m


def earth_bead():
    m = thing("earth_bead", "")
    for k in range(3):
        m.box("root", -3, -3, -3, 6, 6, 6, Mat("#D8A24C" if k == 2 else "#8E5A34", "gold" if k == 2 else "rock"), -.4 if k == 2 else 0, rot=(k * 30, k * 30, k * 45))
    return m


def earth_fuji():
    """Rumbling Mt. Fuji: the mountain itself, snow on its head."""
    m = thing("earth_fuji", "feet", scale=1.6)
    for i in range(9):
        w = 40 - i * 4.4
        y = 24 - (i + 1) * 4.5
        c = "#EDF3F6" if i > 6 else ("#A98A70", "#8A6446", IRON2, "#A87246")[(0 if i > 5 else 1 + i % 3)]
        for k in range(2):
            m.box("root", -w / 2, y, -w / 2, w, 5, w, rock(c), rot=(0, k * 45 + i * 7, 0), key=f"f{i}")
    shards(m, "root", [(math.sin(a) * 12, 0, math.cos(a) * 12, 10, 5, 0, 0) for a in (0.3, 2.2, 4.4)], "#EDF3F6", "#FFFFFF", "rock")
    return m


def earth_dome():
    m = thing("earth_dome", "feet")
    for r, (y, rad, tilt, h) in enumerate(((15, 20, 0, 18), (2, 18, 24, 14), (-7, 11, 52, 14))):
        for i in range(10):
            t = math.radians(i * 36 + r * 18)
            m.box("root", -6.5, -h / 2, -2, 13, h, 4, rock((IRON, "#E2AA68", IRON2)[(i + r) % 3]), rot=(-tilt, math.degrees(t), (i * 7 % 5) - 2),
                  pivot=(math.sin(t) * rad, y, math.cos(t) * rad), key=f"d{r}{(i + r) % 3}")
    m.box("root", -7, -14, -7, 14, 4, 14, rock(IRON2))
    return m


# ---------------------------------------------------------------- Wind and Lightning

def wind_scythe():
    """The great scythe a wind mage swings, its edge blurred into the gale."""
    m = thing("wind_scythe", "up")
    steel, wood = Mat("#D8E6E0", "metal"), Mat("#5A3A2A", "wood")
    shaft(m, wood, 34, 14, 1.5, Mat("#B8362E", "bandage"))
    m.box("root", -1.75, -36, -1.75, 3.5, 6, 3.5, Mat("#3A3F46", "metal"))
    m.bone("blade", (1, -34, 0), (0, 0, 0), "root")
    prev, x = "blade", 0
    for i, (ln, h) in enumerate(((8, 6), (8, 5.5), (7, 4.5), (6, 3.5), (5, 2))):
        nm = f"bl{i}"
        m.bone(nm, (x, 0, 0), (0, 0, 12), prev)
        m.box(nm, -.5, -h / 2, -.6 + i * .06, ln + .5, h, 1.2 - i * .12, steel, fn=lambda f, px, py, w, hh, col: (*shift("#B9F2C8", 1.05), 255) if f in ("front", "back") and py >= hh - 2 else col)
        prev, x = nm, ln
    for k in range(3):
        m.box("root", -.25, 0, -1, .5, 7, 2, Mat("#B8362E", "cloth"), rot=(0, 0, 20 + k * 16), pivot=(-1.5, -33, 0), key="rib")
    return m


def thunder_lacrima():
    """One of the Thunder Palace's orbs: a crystal ball crowned with bolts."""
    m = thing("thunder_lacrima", "")
    g = Mat("#FFE27A", "gem")
    for k in range(3):
        m.box("root", -4, -4, -4, 8, 8, 8, g if k else Mat("#FFF6C8", "gem"), rot=(k * 30, k * 30, k * 45), key=f"o{min(k, 1)}")
    for i in range(6):
        t = i * 60
        m.box("root", -.5, -7, -.5, 1, 4, 1, Mat("#FFFBE0", "glow"), rot=(90, t, 0), pivot=(0, 0, 0), glow=True, key="ray")
        m.box("root", -.5, -10, -.5, 1, 3.5, 1, Mat("#C8A8FF", "glow"), rot=(90, t + 9, 10), pivot=(0, 0, 0), glow=True, key="ray2")
    return m


def bolt_spear():
    """A spear made of a single stroke of lightning."""
    m = thing("bolt_spear", "up")
    core, rim = Mat("#FFFCE4", "glow"), Mat("#FFD43B", "glow")
    y = 20
    for i in range(9):
        s = -1 if i % 2 else 1
        t = 1.5 + (2.5 if i == 8 else 0)
        m.box("root", -t / 2 - .5, -6, -t / 2 - .25, t + 1, 7, t + .5, rim, rot=(0, 0, s * 24), pivot=(s * -1.2, y, 0), glow=True, key=f"r{i == 8}")
        m.box("root", -t / 2 + .25, -6.4, -t / 2 - .5, max(.5, t - .5), 7.4, t + 1, core, rot=(0, 0, s * 24), pivot=(s * -1.2, y, 0), glow=True, key=f"c{i == 8}")
        y -= 5.4
    shards(m, "root", [(0, y + 3, 0, 14, 5, 0, 0)], "#FFD43B", "#FFFCE4", "glow")
    for s in (-1, 1):
        shards(m, "root", [(s * 1.5, y + 3, 0, 7, 2.5, 0, s * 130)], "#C8A8FF", "#FFFCE4", "glow")
    return m


def thunder_drum():
    m = thing("thunder_drum", "")
    red, gold, skin = Mat("#A8322E", "wood"), Mat("#F2C24A", "gold"), Mat("#F7EBCB", "leather")
    for i in range(4):
        m.box("root", -6, -2.5, -5, 12, 5, 10, red, rot=(0, 0, i * 45), key="dr")
    for i in range(4):
        m.box("root", -5.5, -2.3, -5.6, 11, 4.6, 11.2, skin, rot=(0, 0, i * 45), key="sk")
        m.box("root", -6.3, -2.6, -4.6, 12.6, 5.2, 1, gold, rot=(0, 0, i * 45), key="hp")
        m.box("root", -6.3, -2.6, 3.6, 12.6, 5.2, 1, gold, rot=(0, 0, i * 45), key="hp")
    return m


ALL = [ice_hammer, ice_axe, ice_sword, ice_scythe, ice_gungnir, ice_arrow, ice_bow, ice_crescent, ice_saucer, ice_cannon, ice_ball, ice_eagle,
       ice_tiger, ice_mouse, ice_knight, ice_knuckle, ice_foot, ice_spikes, ice_wall, ice_rampart, ice_cage, ice_diamond, ice_cocoon, ice_coffin,
       ice_net, ice_floor,
       earth_boulder, earth_fist, earth_knuckle, earth_wall, earth_spikes, earth_pillar, earth_slab, earth_tablet, earth_beads, earth_bead, earth_fuji, earth_dome,
       wind_scythe, thunder_lacrima, bolt_spear, thunder_drum]
