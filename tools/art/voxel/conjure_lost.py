"""More things that spells make: clocks and orbs of time, everything Embodiment can picture, things out of memory,
Crash's cubes, meteors, rune boxes, doors. Same conventions as conjure.py, which exports them.
"""

from __future__ import annotations

import math

import conjure
import creatures
from conjure import edge, icy, recolour, shards
from voxkit import Mat, shift

GOLD, OLD, INK = "#F2C14E", "#A8762A", "#1B1A26"


def thing(name, *flags, scale=1.0):
    """A model whose boxes may turn `about` a point given in the same coordinates as the box."""
    m = conjure.thing(name, *flags, scale=scale)
    plain = m.box

    def box(bone, x, y, z, *a, about=None, **k):
        if about:
            x, y, z, k["pivot"] = x - about[0], y - about[1], z - about[2], about
        return plain(bone, x, y, z, *a, **k)
    m.box = box
    return m


def plate(m, bone, r, d, mat, y=0, z=0, step=1.5, key="pl", glow=False):
    """A round plate standing up, facing -z, built from rows."""
    n = int(r * 2 / step)
    for i in range(n):
        yy = -r + step * (i + .5)
        w = 2 * math.sqrt(max(0, r * r - yy * yy))
        if w > .5:
            m.box(bone, -round(w) / 2, y + yy - step / 2, z - d / 2, round(w), step, d, mat, key=f"{key}{i}", glow=glow)


def ball(m, bone, r, mat, step=2, key="ba", glow=False, y=0):
    n = int(r * 2 / step)
    for i in range(n):
        yy = -r + step * (i + .5)
        w = round(2 * math.sqrt(max(0, r * r - yy * yy)))
        for a in (0, 45):
            m.box(bone, -w * .46, y + yy - step / 2, -w * .46, w * .92, step, w * .92, mat, rot=(0, a, 0), key=f"{key}{i}", glow=glow)


def hoop(m, bone, r, w, d, mat, n=20, key="ho", glow=False, gap=()):
    """A ring standing up, facing -z."""
    for i in range(n):
        if i in gap:
            continue
        ln = 2 * r * math.tan(math.pi / n) * 1.06
        m.box(bone, -ln / 2, -r - w / 2, -d / 2, ln, w, d, mat, rot=(0, 0, i * 360 / n), key=key, glow=glow)


# ---------------------------------------------------------------- Arc of Time

def time_orb():
    """Ultear's crystal ball: glass with a slow light inside, a pale shine on top."""
    m = thing("time_orb")
    ball(m, "root", 6, Mat("#9FB4F0", "ice"))
    m.box("root", -3.4, -5.4, -4.6, 3, 2, 1, Mat("#FFFFFF", "glow"), rot=(-28, 0, -18), glow=True)
    m.bone("spin_in", (0, 0, 0), parent="root")
    for i in range(3):
        m.box("spin_in", -6.9, -.4, -.4, 13.8, .8, .8, Mat("#E9D7FF", "glow"), rot=(0, i * 60, 24), key="ax", glow=True)
    return m


def time_clock():
    """A clock face as tall as a man, its hands turning backward."""
    m = thing("time_clock")
    plate(m, "root", 13, 1, Mat("#F3EAD2", "plain"))
    hoop(m, "root", 13.4, 2.4, 2.6, Mat(GOLD, "metal"), 24)
    hoop(m, "root", 9.4, .5, 1.5, Mat(OLD, "plain"), 24, "in")
    for i in range(12):
        big = i % 3 == 0
        m.box("root", -.5 - big * .3, -11.6, -.9, 1 + big * .6, 2.6, 1.8, Mat(INK, "plain"), rot=(0, 0, i * 30), key=f"h{big}")
    for name, ln, w in (("turn_minute", 9.5, 1.1), ("turn_hour", 6.2, 1.7)):
        m.bone(name, (0, 0, -1.2), parent="root")
        m.box(name, -w / 2, -ln, -.4, w, ln + 2, .8, Mat(INK, "metal"))
        m.box(name, -w, -ln - 1, -.4, w * 2, 2, .8, Mat(OLD, "metal"), rot=(0, 0, 45), about=(0, -ln, 0))
    m.box("root", -1.25, -1.25, -2, 2.5, 2.5, 4, Mat(GOLD, "metal"))
    for s in (-1, 1):
        shards(m, "root", [(s * 13, 0, 0, 5, 2.5, 0, s * 90), (0, s * 13, 0, 5, 2.5, 0, 0 if s < 0 else 180)], GOLD, "#FFF3C4", "metal")
    return m


def time_glass():
    """An hourglass big enough to be shut in, sand running through its neck."""
    m = thing("time_glass", "feet", scale=1.15)
    g, w = Mat("#CFE3F6", "ice"), Mat(GOLD, "metal")
    for y in (-10, 22):
        m.box("root", -9, y, -9, 18, 2, 18, w, key="cap")
        m.box("root", -7.5, y + (2 if y < 0 else -1.5), -7.5, 15, 1.5, 15, Mat(OLD, "metal"), key="cap2")
    for x in (-1, 1):
        for z in (-1, 1):
            m.box("root", x * 8 - .75, -8, z * 8 - .75, 1.5, 30, 1.5, w, key="post")
    for i in range(10):
        r = 1.2 + 5.6 * abs(i - 4.5) / 4.5
        lit = i > 6 or 1 < i < 4
        for wall in ((-r, -r, 2 * r, .75), (-r, r - .75, 2 * r, .75), (-r, -r, .75, 2 * r), (r - .75, -r, .75, 2 * r)):
            m.box("root", wall[0], -6.5 + i * 2.7, wall[1], wall[2], 2.8, wall[3], g, key=f"gl{i}{wall[2] > 1}", fn=lambda f, x, y, w_, h, c: c if x in (0, w_ - 1) or (x - y) % 7 == 0 else None)
        if lit:
            q = r - .9
            m.box("root", -q, -6.4 + i * 2.7, -q, 2 * q, 2.6, 2 * q, Mat("#F0C268", "rock"), key=f"sd{i}")
    m.box("root", -.4, 3, -.4, .8, 16, .8, Mat("#F7D88A", "plain"))
    return m


def time_hand():
    """The long hand of a great clock, held like a blade."""
    m = thing("time_hand", "up")
    k, g = Mat(INK, "metal"), Mat(GOLD, "metal")
    hoop(m, "root", 3, 1.5, 1.5, g, 10)
    edge(m, k, 3.5, 26, 1.25, -3, line=GOLD)
    m.box("root", -3.5, -23, -1, 7, 7, 2, k, rot=(0, 0, 45), about=(0, -19.5, 0))
    m.box("root", -2, -21.5, -1.25, 4, 4, 2.5, g, rot=(0, 0, 45), about=(0, -19.5, 0))
    shards(m, "root", [(0, -28, 0, 12, 3, 0, 0)], INK, GOLD, "metal")
    return m


def time_pendulum():
    m = thing("time_pendulum", "up")
    g = Mat(GOLD, "metal")
    m.box("root", -.75, -26, -.75, 1.5, 32, 1.5, Mat(OLD, "metal"))
    m.bone("disc", (0, -29, 0), parent="root")
    plate(m, "disc", 6.5, 2, g)
    hoop(m, "disc", 6.6, 1.5, 3, Mat(OLD, "metal"), 16)
    m.box("disc", -2, -2, -1.6, 4, 4, 3.2, Mat("#FFF3C4", "glow"), rot=(0, 0, 45), glow=True)
    return m


def time_bell():
    m = thing("time_bell", "feet", scale=1.1)
    g, d = Mat(GOLD, "metal"), Mat(OLD, "metal")
    for i, (r, h) in enumerate(((8.5, 2), (7.4, 4), (6.4, 5), (5.4, 4), (4, 2.5))):
        y = 24 - (2, 6, 11, 15, 17.5)[i]
        for a in (0, 45):
            m.box("root", -r * .92, y, -r * .92, r * 1.84, h, r * 1.84, d if i in (0,) else g, rot=(0, a, 0), key=f"be{i}")
    hoop(m, "root", 2.5, 1.2, 1.2, d, 8)
    m.box("root", -1.5, 24, -1.5, 3, 3, 3, d)
    return m


# ---------------------------------------------------------------- Arc of Embodiment

def gold_arm():
    """Belcusas, the Golden Arm of Thunder: a giant's gauntlet with a lightning crest."""
    m = thing("gold_arm")
    g, d, k = Mat(GOLD, "metal"), Mat(OLD, "metal"), Mat("#5E3C1C", "metal")
    m.box("root", -4, -4, 6, 8, 8, 14, g)
    for i in range(3):
        m.box("root", -5, -5, 7 + i * 4.5, 10, 10, 2.5, d if i % 2 else k, key=f"b{i % 2}")
    m.box("root", -6.5, -6.5, -3, 13, 13, 9.5, g)
    for i in range(4):
        m.box("root", -6.6 + i * 3.35, -6, -9, 3.1, 7, 6.5, d if i % 2 else g, key=f"f{i % 2}")
        m.box("root", -6.4 + i * 3.35, .5, -7.5, 2.7, 4.5, 4, g, key="f2")
    m.box("root", -8, -2, -6, 3, 4, 7.5, d, rot=(0, -18, 0))
    m.box("root", -2.5, -7.3, 0, 5, 1, 5, Mat("#8FE0FF", "glow"), rot=(0, 45, 0), about=(0, -7, 2.5), glow=True)
    for s in (-1, 1):
        shards(m, "root", [(s * 6, -4, 5, 8, 3, 70, s * 24), (s * 5, 0, 12, 6, 2.5, 60, s * 60)], GOLD, "#FFF3C4", "metal")
    return m


def gold_shield():
    """The golden shield from any side: a great round shield with a lion boss."""
    m = thing("gold_shield")
    g, d = Mat(GOLD, "metal"), Mat(OLD, "metal")
    plate(m, "root", 12, 1.5, d)
    hoop(m, "root", 12, 2.5, 3, g, 24)
    hoop(m, "root", 7.5, 1.25, 2.4, g, 16, "in")
    for i in range(8):
        m.box("root", -.9, -11, -1.2, 1.8, 4, 2.2, g, rot=(0, 0, i * 45 + 22), key="ray")
    plate(m, "root", 4.5, 2.5, g, z=-1, key="boss")
    m.box("root", -2, -1.5, -3.6, 4, 4, 2, g)
    m.box("root", -2.6, -2.6, -3, 1.4, 1, .6, Mat("#D3392B", "glow"), glow=True, key="eye")
    m.box("root", 1.2, -2.6, -3, 1.4, 1, .6, Mat("#D3392B", "glow"), glow=True, key="eye")
    return m


def black_sword():
    """The Jet-Black Sword: a slab of night with a violet edge."""
    m = thing("black_sword", "up")
    k, v = Mat("#1C1724", "metal"), Mat("#7A46C8", "metal")
    m.box("root", -1, -2, -1, 2, 8, 2, Mat("#3A2F48", "cloth"))
    m.box("root", -1.5, 5.5, -1.5, 3, 3, 3, v, rot=(0, 45, 0), about=(0, 0, 0))
    m.box("root", -6.5, -4.5, -1.5, 13, 2.75, 3, k)
    shards(m, "root", [(s * 6, -3, 0, 6, 2.5, 0, s * 60) for s in (-1, 1)], "#1C1724", "#9C6AE8", "metal")
    edge(m, k, 7, 34, 1.75, -4.5, line="#9C6AE8")
    m.box("root", -.75, -30, -1.1, 1.5, 24, 2.2, v)
    return m


def iron_maiden():
    """An iron maiden standing open round its victim: a hooded casket with a face, spikes inside."""
    m = thing("iron_maiden", "feet", scale=1.15)
    a, b, s_ = Mat("#6B6F7C", "metal"), Mat("#454856", "metal"), Mat("#C9CDD8", "metal")
    m.box("root", -9, -10, 6, 18, 34, 2, a)
    for s in (-1, 1):
        m.box("root", s * 9 - 1, -8, -6, 2, 32, 13, b, key="side")
        m.bone(f"door{s}", (s * 9, 0, -7), (0, s * -64, 0), "root")
        m.box(f"door{s}", -9 if s > 0 else 0, -8, -1, 9, 32, 2, a, key="door")
        for i in range(3):
            m.box(f"door{s}", (-9 if s > 0 else 0) + .0, -5 + i * 11, -1.6, 9, 1.5, 3, b, key="band")
        for i in range(8):
            shards(m, f"door{s}", [(-s * (2.5 + 4 * (i % 2)), -4 + (i // 2) * 7, 1, 4, 1.4, -90, 0)], "#C9CDD8", "#FFFFFF", "metal")
    for i in range(3):
        m.box("root", -8 + i * 2, -12 - i * 2.5, -5 + i, 16 - i * 4, 2.5, 12 - i * 2, b, key=f"hd{i}")
    m.box("root", -4, -9.5, -7.5, 8, 8, 2, s_, decals=[("front", 1, 5, ["KKKK....KKKK", "K..K....K..K", "............", ".....KK.....", "...KKKKKK..."], {"K": INK})])
    return m


def dingir_tower():
    """The Tower of Dingir: rings of old stone climbing to a horned crown, windows lit from inside."""
    m = thing("dingir_tower", "feet", scale=1.0)
    a, b, w = Mat("#C2A878", "rock"), Mat("#97784C", "rock"), Mat("#FFD36B", "glow")
    y = 24
    for i, (r, h) in enumerate(((13, 9), (11, 10), (9, 11), (7.5, 11), (6, 10))):
        y -= h
        for t in (0, 45):
            m.box("root", -r * .92, y, -r * .92, r * 1.84, h, r * 1.84, a, rot=(0, t, 0), key=f"tw{i}")
        for t in (0, 45):
            m.box("root", -r * .92 - 1, y - .5, -r * .92 - 1, r * 1.84 + 2, 2, r * 1.84 + 2, b, rot=(0, t, 0), key=f"rim{i}")
        for t in range(4):
            m.box("root", -1, y + 3.5, -r - .35, 2, 4, 1, w, rot=(0, t * 90 + i * 45, 0), key="win", glow=True)
    shards(m, "root", [(math.sin(t) * 4.5, y, math.cos(t) * 4.5, 10, 3, -math.cos(t) * 10, math.sin(t) * 10) for t in (0, 1.57, 3.14, 4.71)], "#97784C", GOLD, "rock")
    return m


def brittia_ghost():
    """One of the Ghosts of Brittia: a hooded wisp with a skull and trailing rags."""
    m = thing("brittia_ghost")
    a, k = Mat("#B9C6EA", "cloth"), Mat("#6F7FB8", "cloth")
    m.box("root", -4, -5, -4, 8, 8, 8, k, .5, fn=lambda f, x, y, w, h, c: None if f == "front" and 1 <= x < w - 1 and 2 <= y else c)
    m.box("root", -3, -4, -3.6, 6, 6.5, 5, Mat("#EEF2FF", "plain"), decals=[("front", 1, 3, ["KKK..KKK", "KKK..KKK", "........", "K.K.K.K."], {"K": "#26305E"})])
    m.box("root", -3.5, 3, -2.5, 7, 6, 6, a)
    for i in range(5):
        m.bone(f"tail{i}", (-3 + i * 1.5, 7, 1), (40 + (i % 2) * 14, 0, (i - 2) * 7), "root")
        m.box(f"tail{i}", -1, 0, -.5, 2, 10 - abs(i - 2) * 2, 1, a if i % 2 else k, key=f"rg{i}")
    for s in (-1, 1):
        m.bone(f"arm{s}", (s * 4, 4, 0), (-78, 0, s * -14), "root")
        m.box(f"arm{s}", -1, 0, -1, 2, 8, 2, a, key="ar")
        for i in range(3):
            m.box(f"arm{s}", -1.3 + i, 7.5, -.5, .75, 3.5, .75, Mat("#EEF2FF", "plain"), key="cl")
    return m


def brass_beast(name, col, dark, head="cat", eye="#D3392B", **k):
    m = creatures.beast(name, col, dark, eye=eye, **k)
    return recolour(m, name, "feet")


def chain_beast():
    """A wolf made of chain and iron collar links."""
    m = brass_beast("chain_beast", "#8A8F9E", "#5B5F6E", body=(9, 9, 17), leg=9, head=(8, 7, 7), snout=(4.5, 3.5, 4), ears="point", tail=4)
    for i in range(6):
        for s in (-1, 1):
            m.box("body", s * 5 - .75, -9.5 + (i % 2) * 2, -8 + i * 2.8, 1.5, 6, 2, Mat("#C9CDD8" if i % 2 else "#454856", "metal"), rot=(0, 0, s * 14), key=f"lk{i % 2}")
    for i in range(4):
        m.box("body", -1.5, -10.5, -7 + i * 4.4, 3, 2, 3, Mat("#454856", "metal"), key="sp")
    return m


def glass_hound():
    m = icy(lambda: creatures.beast("glass_hound", "#C8F2EC", "#8FD8D8", body=(7, 7, 16), leg=10, head=(6, 6, 6), snout=(3.5, 3, 5), ears="point", tail=5, eye="#2A6F7E"))
    recolour(m, "glass_hound", "feet")
    shards(m, "body", [(0, -7, -5 + i * 3.5, 5 - i * .6, 2, -24, 0) for i in range(4)], "#C8F2EC", "#FFFFFF")
    return m


def paper_drake():
    """A folded paper dragon: sharp creases, writing on the wings."""
    m = thing("paper_drake")
    p, q, r = Mat("#F6F0E0", "plain"), Mat("#DCD2BA", "plain"), Mat("#C8423B", "plain")
    m.box("root", -2, -2, -5, 4, 4, 12, p, rot=(0, 0, 45))
    m.bone("neck", (0, -1, -5), (-24, 0, 0), "root")
    m.box("neck", -1.5, -1.5, -8, 3, 3, 8, q, rot=(0, 0, 45))
    m.bone("head", (0, 0, -8), (28, 0, 0), "neck")
    m.box("head", -2, -2, -6, 4, 3.5, 7, p)
    m.box("head", -1.2, -.5, -9, 2.4, 1.6, 3.5, q)
    shards(m, "head", [(s * 1.5, -2, 0, 5, 1.4, -56, s * 14) for s in (-1, 1)], "#C8423B", "#F6F0E0", "plain")
    prev, piv = "root", (0, 0, 7)
    for i in range(4):
        m.bone(f"tl{i}", piv, (10 if i % 2 else -8, 0, 0), prev)
        t = 3 - i * .55
        m.box(f"tl{i}", -t / 2, -t / 2, 0, t, t, 6, q if i % 2 else p, rot=(0, 0, 45), key=f"tl{i}")
        prev, piv = f"tl{i}", (0, 0, 5.6)
    for s in (-1, 1):
        m.bone("wing_r" if s < 0 else "wing_l", (s * 1.5, -1.5, -2), (0, 0, s * -20), "root")
        n = "wing_r" if s < 0 else "wing_l"
        for i in range(5):
            m.box(n, s * (i * 3 + 1.5) - 1.6, -.25 + (i % 2) * .4, -3 + i * 1.3, 3.2, .5, 11 - i * 1.7, p if i % 2 else q, key=f"wi{i}", decals=[("top", 1, 3, ["R", "R", ".", "R", "R"], {"R": "#C8423B"})] if i in (1, 3) else ())
    return m


def brass_sentinel():
    """A brass automaton with a halberd: Embodiment's palace guard."""
    m = thing("brass_sentinel", "feet", scale=1.1)
    a, d, r = Mat("#D59A43", "metal"), Mat("#8E5B22", "metal"), Mat("#6FE3D0", "glow")
    m.box("root", -5.5, 0, -3.5, 11, 8, 7, a)
    m.box("root", -2, 2, -4.2, 4, 4, 1.5, r, glow=True, rot=(0, 0, 45), about=(0, 4, 0))
    m.box("root", -4, 8, -2.5, 8, 5, 5, d)
    m.box("root", -4, -9, -4, 8, 8.5, 8, a)
    m.box("root", -3.5, -6, -4.6, 7, 1.5, 1, r, glow=True)
    m.box("root", -1, -13, -5, 2, 5, 10, Mat("#C8423B", "cloth"))
    for s in (-1, 1):
        m.box("root", s * 7.5 - 2.5, -1.5, -3, 5, 5, 6, d, key="pau")
        m.box("root", s * 7.5 - 1.75, 3, -2, 3.5, 9, 4, a, key="arm")
        m.box("root", s * 2.6 - 2, 12.5, -2, 4, 9, 4, a, key="leg")
        m.box("root", s * 2.6 - 2.5, 21, -3.5, 5, 3, 6, d, key="foot")
    m.box("root", -9.5, -16, -5.5, 1.5, 40, 1.5, Mat("#5E3C1C", "cloth"))
    m.box("root", -13, -15, -5.2, 5, 8, 1, Mat("#C9CDD8", "metal"))
    shards(m, "root", [(-8.75, -16, -4.75, 8, 2.5, 0, 0)], "#C9CDD8", "#FFFFFF", "metal")
    return m


def bronze_chariot():
    m = thing("bronze_chariot", "feet", scale=1.2)
    a, d = Mat("#C98A3C", "metal"), Mat("#7D4F20", "metal")
    m.box("root", -7, 14, -6, 14, 2, 14, d)
    m.box("root", -7, 4, -7, 14, 10, 2, a)
    for s in (-1, 1):
        m.box("root", s * 7 - 1, 7, -6, 2, 8, 11, a, key="wl")
        n = "wheel_r" if s < 0 else "wheel_l"
        m.bone(n + "_axle", (s * 10, 17, 1), (0, 90, 0), "root")
        m.bone(n, (0, 0, 0), (0, 0, 0), n + "_axle")    # so that the wheel rolls about its own axle
        hoop(m, n, 6.2, 1.8, 2, d, 14)
        for i in range(4):
            m.box(n, -.6, -6, -.6, 1.2, 12, 1.2, a, rot=(0, 0, i * 45), key="sp")
        shards(m, n, [(0, 0, 0, 7, 2, 90 * s, 0)], "#C9CDD8", "#FFFFFF", "metal")
    m.box("root", -1, 14, -18, 2, 2, 12, d)
    shards(m, "root", [(s * 4, 8, -8, 12, 3, 90, s * 8) for s in (-1, 0, 1)], "#C98A3C", "#FFE3A8", "metal")
    return m


def mind_citadel():
    """An imagined castle: white walls, blue roofs, a gate."""
    m = thing("mind_citadel", "feet", scale=1.05)
    w, b, r = Mat("#ECE6DA", "rock"), Mat("#C9BFAE", "rock"), Mat("#4C6FC4", "cloth")
    m.box("root", -14, 8, -5, 28, 16, 10, w)
    for i in range(7):
        m.box("root", -14 + i * 4.2, 5, -6, 2.6, 4, 12, b, key="cr")
    m.box("root", -4, 12, -5.6, 8, 12, 1.5, Mat("#6B4526", "cloth"))
    for x, h, t in ((-14, 26, 7), (14, 26, 7), (0, 34, 9)):
        z = 0 if x else 3
        m.box("root", x - t / 2, 24 - h, z - t / 2, t, h, t, w, key=f"to{t}")
        m.box("root", x - t / 2 - 1, 24 - h, z - t / 2 - 1, t + 2, 2, t + 2, b, key=f"tr{t}")
        for i in range(4):
            q = t + 1 - i * (t + 1) / 4
            m.box("root", x - q / 2, 24 - h - 2.5 * (i + 1), z - q / 2, q, 2.5, q, r, key=f"rf{t}{i}")
        m.box("root", x - 1, 28 - h + 3, z - t / 2 - .4, 2, 4, 1, Mat("#FFD36B", "glow"), key="wi", glow=True)
    return m


def clay_colossus(name="clay_colossus", a=Mat("#C9A47E", "rock"), b=Mat("#9C7550", "rock")):
    """A half-made giant leaning out of the ground: unfinished clay with a drawn-on face."""
    m = thing(name, "feet", scale=1.5)
    m.box("root", -9, 2, -6, 18, 22, 12, a)
    m.box("root", -11, 14, -8, 22, 10, 16, b)
    m.box("root", -6, -11, -6, 12, 13, 12, a, decals=[("front", 3, 6, ["KKK......KKK", "KKK......KKK", "............", "............", "..KKKKKKKK.."], {"K": "#4A2F1C"})])
    for s in (-1, 1):
        m.bone(f"arm{s}", (s * 11, 5, 0), (-62, 0, s * -8), "root")
        m.box(f"arm{s}", -4, -4, -4, 8, 18, 8, b, key="ar")
        m.box(f"arm{s}", -5, 13, -5, 10, 9, 10, a, key="fi")
    return m


def glass_colossus():
    """The Colossus of Glass, up and running."""
    m = clay_colossus("glass_colossus", Mat("#C8F2EC", "ice"), Mat("#8FD8D8", "ice"))
    for n, s in (("right_leg", -1), ("left_leg", 1)):
        m.bone(n, (s * 5, 16, 0))
        m.box(n, -3.5, 0, -3.5, 7, 8, 7, Mat("#8FD8D8", "ice"), key="leg")
    return m


# ---------------------------------------------------------------- Memory-Make

def memory_sword():
    """Sword of Frozen Black Lightning: black ice with violet bolts running through it."""
    m = thing("memory_sword", "up")
    k, i_ = Mat("#2A2540", "ice"), Mat("#B79BFF", "bolt")
    m.box("root", -1, -2, -1, 2, 8, 2, Mat("#D9C27A", "metal"))
    shards(m, "root", [(s * 1.5, -3, 0, 9, 3, 0, s * 70) for s in (-1, 1)], "#2A2540", "#B79BFF")
    edge(m, k, 6, 32, 1.75, -4, line="#B79BFF")
    for n, (x, y) in enumerate(((-1, -8), (.8, -13), (-.8, -18), (1, -23), (-.4, -28))):
        m.box("root", x - 2, y, -1.2, 4, 1.4, 2.4, i_, rot=(0, 0, 34 if n % 2 else -34), about=(x, y, 0), key="bt", glow=True)
    shards(m, "root", [(s * 2.8, -14 - n * 6, 0, 4, 1.5, 0, s * 50) for s in (-1, 1) for n in range(3)], "#2A2540", "#B79BFF")
    return m


def memory_mirror():
    """A tall mirror in a gilded frame, remembering what it saw."""
    m = thing("memory_mirror", "feet", scale=1.0)
    g, gl = Mat("#D9C27A", "metal"), Mat("#C9DCF6", "ice")
    m.box("root", -9, -8, -.5, 18, 32, 1, gl)
    for s in (-1, 1):
        m.box("root", s * 9.5 - 1.25, -9, -1.5, 2.5, 33, 3, g, key="fr")
        m.box("root", -9.5, 23 if s > 0 else -10.5, -1.5, 19, 2.5, 3, g, key="fr2")
        m.box("root", s * 9.5 - 2, -11, -2, 4, 4, 4, g, rot=(0, 0, 45), about=(s * 9.5, -9, 0), key="cn")
    m.box("root", -3, -14, -1.5, 6, 5, 3, g, rot=(0, 0, 45), about=(0, -11, 0))
    for i in range(3):
        m.box("root", -6 + i * 2, -4 + i * 5, -.9, 1.25, 12, .5, Mat("#FFFFFF", "glow"), rot=(0, 0, 24), key="sh", glow=True)
    return m


def memory_swordsman():
    """An ancient master out of memory: a pale samurai shade with a drawn blade."""
    m = thing("memory_swordsman", "feet", scale=1.05)
    a, b, h = Mat("#CFC4F2", "cloth"), Mat("#8F7FCB", "cloth"), Mat("#EDE8FF", "plain")
    m.bone("body", (0, 0, 0))
    m.box("body", -4, 0, -2, 8, 12, 4, a, .25)
    m.box("body", -4.5, 9, -2.5, 9, 2, 5, b)
    for s in (-1, 1):
        m.box("body", s * 2.4 - 2.6, 11, -2.8, 5.2, 11, 5.6, b, rot=(0, 0, s * -4), key="hak")
    m.bone("head", (0, 0, 0))
    m.box("head", -4, -8, -4, 8, 8, 8, h, decals=[("front", 3, 8, ["KKK....KKK"], {"K": "#5B4A9E"})])
    m.box("head", -7, -9.5, -7, 14, 1.5, 14, b)
    m.box("head", -4.5, -11.5, -4.5, 9, 2, 9, b)
    m.box("head", -2, -13, -2, 4, 1.5, 4, b)
    for n, s in (("right_arm", -1), ("left_arm", 1)):
        m.bone(n, (s * 5, 2, 0), (-70, s * -14, 0))
        m.box(n, -2 + s, -2, -2, 4, 12, 4, a, .3, key="arm")
    m.bone("blade", (-1, 10, -1), (62, 0, 0), "right_arm")
    m.box("blade", -.5, -24, -.75, 1, 22, 1.5, h)
    m.box("blade", -1.5, -2, -1.5, 3, 1, 3, Mat("#D9C27A", "metal"))
    return m


def memory_shrine():
    """The Shrine of Turbulent Fang: a red gate standing in a wheel of wind."""
    m = thing("memory_shrine", "feet", scale=1.1)
    r, k = Mat("#C8423B", "cloth"), Mat("#2A2540", "cloth")
    for s in (-1, 1):
        m.box("root", s * 9 - 1.5, -8, -1.5, 3, 32, 3, r, key="po")
        m.box("root", s * 9 - 2, 20, -2, 4, 4, 4, k, key="ba")
    m.box("root", -14, -12, -2, 28, 3, 4, k)
    m.box("root", -13, -9.5, -1.5, 26, 2, 3, r)
    m.box("root", -11, -3, -1, 22, 2, 2, r)
    for s in (-1, 1):
        m.box("root", s * 14 - 2, -13.5, -2, 4, 3, 4, k, rot=(0, 0, s * -18), key="tp")
    m.box("root", -2, -8, -1.4, 4, 6, 2.8, Mat("#D9C27A", "metal"))
    for i in range(4):
        n = f"spin_w{i}"
        m.bone(n, (0, 18 - i * 8, 0), parent="root")
        for j in range(5):
            a = j * 24 + i * 40
            m.box(n, -3, -.75, -13 + i, 6, 1.5, 1, Mat("#DDF7E6", "gust"), rot=(0, a, 8), key=f"wd{i}")
    return m


def memory_tome():
    """An open book of the Archive, pages lifting."""
    m = thing("memory_tome")
    c, p = Mat("#4B3A86", "cloth"), Mat("#F6F0E0", "plain")
    for s in (-1, 1):
        n = f"half{s}"
        m.bone(n, (0, 2, 0), (0, 0, s * 14), "root")
        m.box(n, 0 if s > 0 else -9, 0, -6, 9, 1, 12, c, key="co")
        m.box(n, .3 if s > 0 else -8.3, -1.8, -5.4, 8, 1.8, 10.8, p, key="pg", decals=[("top", 1, 3 + k * 3, ["KKKKK"], {"K": "#7B6CB0"}) for k in range(3)])
    for i in range(3):
        m.bone(f"drift_p{i}", (0, 0, 0), (0, 0, -34 + i * 34), "root")
        m.box(f"drift_p{i}", -.2, -9, -5, .4, 9, 10, p, key="lp")
    m.box("root", -1, -.5, -6.2, 2, 3, 12.4, Mat("#D9C27A", "metal"))
    return m


# ---------------------------------------------------------------- Crash, Heavenly Body, Script Magic, Teleport

def crash_cubes():
    """What Crash leaves: a man-sized block cut into cubes along a glowing net of lines, coming apart."""
    m = thing("crash_cubes", "feet")
    for x in range(3):
        for y in range(5):
            for z in range(3):
                if (x * 7 + y * 5 + z * 3) % 6 == 5:
                    continue
                n = f"cube{x}{y}{z}"
                g = 1.25
                m.bone(n, ((x - 1) * 5 * g, 21 - y * 5.6 * 1.1, (z - 1) * 5 * g), ((x * 5 + y * 3) % 5 * 5 - 10, (y * 7 + z) % 5 * 6 - 12, (x + z * 3) % 5 * 5 - 10), "root")
                s = 4 - (x + y + z) % 3 * .5
                m.box(n, -s / 2, -s / 2, -s / 2, s, s, s, Mat("#E8EDF6", "glow"), key=f"cu{s}", fn=lambda f, px, py, w, h, c: (120, 180, 255, 255) if px in (0, w - 1) or py in (0, h - 1) else (*shift("#F4F7FD", 1), 255))
    return m


def crash_cube():
    m = thing("crash_cube")
    m.box("root", -3, -3, -3, 6, 6, 6, Mat("#E8EDF6", "glow"), fn=lambda f, px, py, w, h, c: (120, 180, 255, 255) if px in (0, w - 1) or py in (0, h - 1) else (*shift("#F4F7FD", 1), 255))
    return m


def crash_wall():
    m = thing("crash_wall", "feet")
    for x in range(7):
        for y in range(6):
            s = 4.6 - (x * 3 + y) % 3 * .4
            m.box("root", -17.5 + x * 5 + (5 - s) / 2, 19 - y * 5, -s / 2 + (x * 5 + y * 3) % 4 * .7 - 1, s, s, s, Mat("#E8EDF6", "glow"), key=f"cw{s}", fn=lambda f, px, py, w, h, c: (120, 180, 255, 255) if px in (0, w - 1) or py in (0, h - 1) else (*shift("#F4F7FD", 1), 255))
    return m


def star_meteor():
    """The rock Sema calls down: black stone cracked with fire, a burning face."""
    m = thing("star_meteor")
    a, h = Mat("#4A3A3A", "rock"), Mat("#FF8A2A", "glow")
    for r in ((0, 0, 0), (45, 20, 0), (20, 50, 45)):
        m.box("root", -6, -6, -6, 12, 12, 12, a, rot=r, key="rk")
    for r in ((12, 30, 20), (50, 10, 60)):
        m.box("root", -6.1, -6.1, -6.1, 12.2, 12.2, 12.2, h, rot=r, key="cr", glow=True, fn=lambda f, x, y, w, hh, c: c if (x * 3 + y * 7) % 11 < 2 or (x - y) % 9 == 0 else None)
    return m


def star_orb():
    """A small planet with a ring."""
    m = thing("star_orb")
    ball(m, "root", 5, Mat("#5B78D8", "water"))
    m.bone("tilt", (0, 0, 0), (74, 0, 18), "root")
    hoop(m, "tilt", 8, 1.6, .6, Mat("#FFE39A", "glow"), 18, glow=True)
    return m


def speed_ghost():
    """An afterimage: someone running so fast that they are in several places."""
    m = thing("speed_ghost", "feet")
    a = Mat("#CFF5E4", "gust")
    m.bone("body", (0, 0, 0), (16, 0, 0))
    m.box("body", -4, 0, -2, 8, 12, 4, a)
    m.box("body", -4, -8, -4, 8, 8, 8, a, key="hd")
    for n, s, r in (("arm_r", -1, 58), ("arm_l", 1, -66)):
        m.bone(n, (s * 5.8, 1.5, 0), (r, 0, 0), "body")
        m.box(n, -2, -1, -2, 4, 11, 4, a, key="arm")
    for n, s in (("right_leg", -1), ("left_leg", 1)):
        m.bone(n, (s * 1.9, 12, 3))
        m.box(n, -2, 0, -2, 4, 12, 4, a, key="leg")
    for i in range(7):
        m.box("root", (i * 5 % 9) - 4.5, -6 + i * 3.6, 5, .6, .6, 10 + i % 3 * 5, Mat("#FFFFFF", "glow"), key=f"sk{i % 3}", glow=True)
    return m


def rune_box():
    """Jutsu Shiki: walls of violet runes standing round whoever stepped on them."""
    m = thing("rune_box", "feet", scale=1.05)
    glyphs = ["KK.K..KK", "K..KK..K", "KKK..K.K", ".K.KKK..", "K.KK..KK"]
    for i in range(4):
        n = f"wall{i}"
        m.bone(n, (0, 0, 0), (0, i * 90, 0), "root")
        for r in range(5):
            m.box(n, -12, -10 + r * 7, -12.3, 24, 5, .6, Mat("#B77BE8", "glow"), glow=True, key=f"ru{(r + i) % 5}",
                  fn=lambda f, x, y, w, h, c, r=r, i=i: c if f in ("front", "back") and (y in (0, h - 1) or (glyphs[(y + r) % 5][(x // 2 + i * 3 + r) % 8] == "K" and 2 <= y < h - 2)) else None)
        m.box(n, -12.75, -12, -12.75, 1.5, 36, 1.5, Mat("#5A2E8C", "glow"), glow=True, key="cn")
    return m


def rapier():
    """Freed's sword: thin, straight, a swept guard."""
    m = thing("rapier", "up")
    s_, g, v = Mat("#E4E8F0", "metal"), Mat(GOLD, "metal"), Mat("#8E44AD", "glow")
    m.box("root", -.75, -1, -.75, 1.5, 6, 1.5, Mat("#5A2E3C", "cloth"))
    m.box("root", -1.25, 4.5, -1.25, 2.5, 2, 2.5, g)
    m.box("root", -4, -2.5, -.75, 8, 1.5, 1.5, g)
    hoop(m, "root", 2.6, .8, .8, g, 10, gap=(0, 1, 9))
    m.box("root", -.6, -30, -.4, 1.2, 28, .8, s_)
    for i in range(6):
        m.box("root", -.35, -26 + i * 4, -.6, .7, 2, 1.2, v, glow=True, key="rn")
    shards(m, "root", [(0, -29.5, 0, 5, 1.2, 0, 0)], "#E4E8F0", "#FFFFFF", "metal")
    return m


def path_door():
    """Direct Line's doorway: a slit in the air held open by a frame, another place's sky behind it."""
    m = thing("path_door", "feet", scale=1.0)
    f, s_ = Mat("#2C3E78", "metal"), Mat("#8FD0FF", "glow")
    m.box("root", -7, -8, -.3, 14, 32, .6, s_, glow=True, fn=lambda fc, x, y, w, h, c: (*shift("#BFE6FF" if (x * 3 + y * 5) % 17 < 3 else "#5FA8EE" if y < h * .6 else "#8FCF8F", 1), 255))
    for s in (-1, 1):
        m.box("root", s * 7.75 - 1, -10, -1.5, 2, 34, 3, f, key="po")
        for i in range(4):
            m.box("root", s * 10 - 1, -6 + i * 8, -.4, 2 + i % 2, 3, .8, s_, glow=True, key=f"bit{i % 2}")
    m.box("root", -8.75, -11, -1.5, 17.5, 2, 3, f)
    return m


def way_stone():
    m = thing("way_stone", "feet", scale=.9)
    a, g = Mat("#7E8BA6", "rock"), Mat("#8FD0FF", "glow")
    for i, (w, h) in enumerate(((14, 4), (10, 22), (12, 3))):
        m.box("root", -w / 2, 24 - (4, 26, 29)[i], -w / 2 * .7, w, h, w * .7, a, key=f"ws{i}")
    m.box("root", -2.5, 6, -4, 5, 5, 1.5, g, glow=True, rot=(0, 0, 45), about=(0, 8.5, 0))
    m.box("root", -.6, 13, -3.9, 1.2, 7, 1, g, glow=True)
    return m


ALL = [time_orb, time_clock, time_glass, time_hand, time_pendulum, time_bell, gold_arm, gold_shield, black_sword, iron_maiden, dingir_tower,
       brittia_ghost, chain_beast, glass_hound, paper_drake, brass_sentinel, bronze_chariot, mind_citadel, clay_colossus, glass_colossus, memory_sword, memory_mirror,
       memory_swordsman, memory_shrine, memory_tome, crash_cubes, crash_cube, crash_wall, star_meteor, star_orb, speed_ghost, rune_box, rapier,
       path_door, way_stone]
