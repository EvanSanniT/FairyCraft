"""The magic items of the other schools, each with a look of its own: in the hand, round the wrists, at the neck, on the
belt or on the head. Same bones and flags as held.py; an item flagged "worn" leaves the arms alone.
"""

from __future__ import annotations

import math

from cast_body import ring as hoop_round
from conjure import edge, shards
from conjure_lost import ball, hoop
from held import held
from requip import worn
from voxkit import Mat, rgb, shift

ALL = []
R, L = "right_arm", "left_arm"
DARK = "#241A22"


def item(school, slug, hold="worn", left=False, fixed=False):
    """Registers a painter: it gets the model, and the bone in the hand if there is one."""
    def deco(fn):
        def make():
            name = f"gear_{school}_{slug}"
            if hold == "worn":
                m = worn(name)
                m.flags = ["worn"]
                fn(m)
            else:
                m = held(name, hold, fixed=fixed, left=left)
                if fixed:
                    m.bone("sw", (0, 0, 0), (72, 0, 0), "fix_r")
                fn(m, "sw" if fixed else "aim_r")
            return m
        make.__name__ = slug
        ALL.append(make)
        return fn
    return deco


# ---------------------------------------------------------------- pieces

def metal(c):
    return Mat(c, "metal")


def glow(c):
    return Mat(c, "glow")


def band(m, arm, y, h, mat, grow=.4, fn=None, key=None):
    m.box(arm, -3 if arm == R else -1, y, -2, 4, h, 4, mat, grow, fn=fn, key=key)


def both(fn):
    for arm in (R, L):
        fn(arm, -1 if arm == R else 1)       # the arm, and which way is out


def gem(m, b, x, y, z, r, c, k="gem"):
    m.box(b, -r, -r, -r, 2 * r, 2 * r, 2 * r, Mat(c, k), rot=(45, 0, 45), pivot=(x, y, z), glow=True, key=f"g{c}{r}")


def flames(m, b, x, y, z, c, tip, s=1.0, tilt=0):
    for dx, dz, h, a in ((0, 0, 5, 0), (-1.1, .4, 3.4, -16), (1.1, -.3, 3.8, 14), (.2, 1, 3, 6)):
        t = 1.7 * s if dx == 0 else 1.2 * s
        m.box(b, -t / 2, -h * s * .65, -t / 2, t, h * s * .65, t, glow(c), rot=(tilt, 0, a), pivot=(x + dx * s, y, z + dz * s), glow=True, key=f"fa{c}{h}{s}")
        m.box(b, -t / 4, -h * s, -t / 4, t / 2, h * s * .8, t / 2, glow(tip), rot=(tilt, 0, a), pivot=(x + dx * s, y, z + dz * s), glow=True, key=f"fb{tip}{h}{s}")


def cord(m, c, pat="leather", drop=4):
    """A cord round the neck, down to the chest."""
    for s in (-1, 1):
        m.box("body", -.35, 0, -.35, .7, drop + 1.2, .7, Mat(c, pat), rot=(0, 0, s * 42), pivot=(s * 3.7, -.2, -2.5), key="cord")
        m.box("body", s * 3.6 - .4, -.5, -2.6, .8, .8, 5.2, Mat(c, pat), key="cord2")


def drop(m, y=5.2):
    m.bone("charm", (0, y, -3.1), (0, 0, 0), "body")
    return "charm"


def belt(m, c, buckle, w=2, pat="leather"):
    m.box("body", -4, 9.6, -2, 8, w, 4, Mat(c, pat), .45)
    m.box("body", -1.6, 9.2, -3.1, 3.2, w + .8, 1, buckle)


def scale_charm(m, c, rim, light):
    b = drop(m)
    for y, w, h in ((-2.2, 4.4, 2.4), (.2, 3.4, 1.4), (1.6, 2, 1.2), (2.8, .8, .8)):
        m.box(b, -w / 2, y, -.4, w, h, .9, Mat(c, "scale"))
    m.box(b, -2.5, -2.8, -.6, 5, .9, 1.3, metal(rim))
    m.box(b, -.5, -1.4, -.7, 1, 3, .5, glow(light), glow=True)


def lacrima(m, c, light, claw):
    """A dragon's lacrima, held at the breast by its claws."""
    cord(m, claw)
    b = drop(m, 5.6)
    ball(m, b, 2, Mat(c, "ice"), 1)
    m.box(b, -.9, -.9, -2.3, 1.8, 1.8, .6, glow(light), glow=True)
    for a in range(5):
        shards(m, b, [(math.sin(math.radians(a * 72)) * 2.4, -math.cos(math.radians(a * 72)) * 2.4, -.2, 2.6, 1, -32 if a else -20, a * 72 + 180)], claw, "#F4ECDC", "metal")


def fang(m, b, c, ln=5, t=1.6, y=-1, x=0, z=0, rz=180, tip="#FFFFFF"):
    shards(m, b, [(x, y, z, ln, t, 0, rz)], c, tip, "cloth", hook=5)


def book(m, b, cover, page, trim, sign=None, open_=True):
    """An open book, its pages to the reader's front."""
    lines = lambda f, x, y, w, h, c: rgb("#6A5A4A") if f == "front" and y % 3 == 1 and 1 < x < w - 2 and (x * 7 + y) % 5 else c
    for s in (-1, 1):
        n = f"leaf{s}"
        m.bone(n, (0, -4, 0), (0, s * (-24 if open_ else -82), 0), b)
        m.box(n, 0 if s > 0 else -5.2, -4, .2, 5.2, 8, .7, Mat(cover, "leather"), key="cover")
        m.box(n, 0 if s > 0 else -4.7, -3.6, -.7, 4.7, 7.2, .9, Mat(page), fn=lines, key="page")
        for y in (-4.1, 3.2):
            m.box(n, 4.3 if s > 0 else -5.4, y, .1, 1.1, .9, .9, metal(trim), key="corner")
    m.box(b, -.6, -8, .1, 1.2, 8, 1, Mat(cover, "leather"))
    if sign:
        gem(m, b, 0, -9.2, 0, .9, sign)


def tablet(m, b, c, pat, ink, rows, w=5.5, h=8):
    def fn(f, x, y, tw, th, col):
        i, j = x - (tw - len(rows[0])) // 2, y - (th - len(rows)) // 2
        return rgb(ink) if f in ("front", "back") and 0 <= j < len(rows) and 0 <= i < len(rows[0]) and rows[j][i] == "#" else col
    m.box(b, -w / 2, -h - .5, -.75, w, h, 1.5, Mat(c, pat), fn=fn)


def lantern(m, b, frame, light, tip, glass=None, r=2):
    """Hangs from the fist by its ring."""
    f = metal(frame)
    m.box(b, -.4, -.5, -.4, .8, 3, .8, f)
    m.box(b, -r - .4, 2.4, -r - .4, 2 * r + .8, 1, 2 * r + .8, f, key="lid")
    m.box(b, -r - .4, 8, -r - .4, 2 * r + .8, 1.1, 2 * r + .8, f, key="lid")
    for x in (-1, 1):
        for z in (-1, 1):
            m.box(b, x * r - .35, 3.2, z * r - .35, .7, 5, .7, f, key="post")
    flames(m, b, 0, 8, 0, light, tip, .9)


def censer(m, b, frame, light, tip, smoke):
    """A bowl on three chains, with a pierced lid."""
    f = metal(frame)
    for a in range(3):
        m.box(b, -.25, 0, -.25, .5, 6.5, .5, f, rot=(20, a * 120, 0), pivot=(0, -.4, 0), key="chain")
    m.box(b, -2.4, 6, -2.4, 4.8, 2.6, 4.8, f)
    m.box(b, -1.6, 8.6, -1.6, 3.2, 1.2, 3.2, f)
    m.box(b, -1.9, 4.6, -1.9, 3.8, 1.5, 3.8, f)
    m.box(b, -2.5, 6.6, -2.5, 5, .8, 5, glow(light), glow=True, fn=lambda ff, x, y, w, h, c: c if x % 3 else None)
    flames(m, b, 0, 4.8, 0, light, tip, .6)
    for i in range(3):
        m.box(b, -.6, -.6, -.6, 1.2 - i * .2, 1.2 - i * .2, 1.2 - i * .2, Mat(smoke, "stone"), rot=(20 * i, 40 * i, 10), pivot=((-1) ** i * 1.6, 2 - i * 1.6, .8), key=f"sm{i}")


def bell(m, b, c, clap, y=0, s=1.0, x=0):
    k = Mat(c, "gold")
    m.box(b, x - .6 * s, y, -.6 * s, 1.2 * s, 1.2 * s, 1.2 * s, k, key=f"b0{s}{c}")
    m.box(b, x - 1.5 * s, y + 1 * s, -1.5 * s, 3 * s, 2.6 * s, 3 * s, k, key=f"b1{s}{c}")
    m.box(b, x - 2.1 * s, y + 3.4 * s, -2.1 * s, 4.2 * s, 1.1 * s, 4.2 * s, k, key=f"b2{s}{c}")
    m.box(b, x - .5 * s, y + 4.3 * s, -.5 * s, 1 * s, 1.4 * s, 1 * s, glow(clap), glow=True, key=f"b3{s}")


def chimes(m, b, bar, tubes, tag):
    """Tubes of different lengths hanging from a bar, and a paper tag in the wind."""
    m.box(b, -.35, -.4, -.35, .7, 2, .7, Mat(bar, "wood"))
    m.box(b, -3.4, 1.4, -.8, 6.8, 1.1, 1.6, Mat(bar, "wood"))
    for i, ln in enumerate((4, 5.6, 7, 5)):
        m.box(b, -2.9 + i * 1.7, 2.4, -.45, .9, ln, .9, metal(tubes), key=f"tb{ln}")
    m.box(b, -.9, 9.6, -.1, 1.8, 3.4, .3, Mat(tag), rot=(8, 0, 6), pivot=(0, 0, 0))


def shrine(m, b, stone, light, tip, rows):
    """A black god's shrine in the palm: a gate of stone with his fire inside."""
    s, k = Mat(stone, "stone"), metal("#2A2433")
    m.box(b, -3, -1.2, -1.8, 6, 1.4, 3.6, s)
    for x in (-1, 1):
        m.box(b, x * 2.3 - .6, -7, -.7, 1.2, 6, 1.4, k, key="leg")
    m.box(b, -3.2, -6.2, -.6, 6.4, .8, 1.2, k)
    m.box(b, -4, -8, -1, 8, 1.3, 2, s)
    for x in (-1, 1):
        m.box(b, -.6, -1.8, -1, 1.4, 1.8, 2, s, rot=(0, 0, x * 26), pivot=(x * 3.7, -7.2, 0), key="eave")
    flames(m, b, 0, -1.4, 0, light, tip, .85)


def beads(m, b, c, n, r, z, pat="stone", big=None):
    for i in range(n):
        a = math.radians(i * 360 / n)
        s = z * (1.35 if big and i == n // 2 else 1)
        m.box(b, -s, -s, -s, 2 * s, 2 * s, 2 * s, Mat(big if big and i == n // 2 else c, pat), rot=(0, 0, i * 360 / n), pivot=(math.sin(a) * r, -math.cos(a) * r, 0), key=f"bd{big and i == n // 2}")


def staff(m, b, wood, foot=14, top=-17, pat="wood", rings="#C9A04A"):
    m.box(b, -.7, top, -.7, 1.4, foot - top, 1.4, Mat(wood, pat))
    for y in (top + .5, -3.4, 8):
        m.box(b, -1.05, y, -1.05, 2.1, .9, 2.1, metal(rings), key="sr")


def star(m, b, x, y, z, r, c, pts=4):
    for i in range(pts):
        q = r if i % 2 == 0 or pts == 2 else r * .6
        m.box(b, -r * .14, -q, -r * .14, r * .28, 2 * q, r * .28, glow(c), rot=(0, 0, i * 180 / pts), pivot=(x, y, z), glow=True, key=f"st{c}{r}{i}")


def bolt(m, b, pts, t, c):
    """A zigzag of light lying in the x y plane."""
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        ln = math.hypot(x1 - x0, y1 - y0)
        m.box(b, -t / 2, -ln, -t / 2, t, ln + t / 2, t, glow(c), rot=(0, 0, math.degrees(math.atan2(x1 - x0, -(y1 - y0)))), pivot=(x0, y0, 0), glow=True)


def dial(m, b, rim, face, hand, r=3.2, marks=None):
    """A round face with two hands: watches, compasses, chronographs."""
    hoop(m, b, r, 1, 1.4, metal(rim), 14, key="rim")
    n = int(r * 4)

    def fn(f, x, y, w, h, c):
        d = math.hypot(x - w / 2 + .5, y - h / 2 + .5)
        if d > w / 2:
            return None
        a = (math.degrees(math.atan2(y - h / 2 + .5, x - w / 2 + .5)) + 360) % 30
        return rgb(marks or rim) if w / 2 - 2 < d < w / 2 - .4 and (a < 9 or a > 21) else c
    m.box(b, -r, -r, -.3, 2 * r, 2 * r, .6, Mat(face), fn=fn)
    for a, ln in ((40, r * .8), (-70, r * .55)):
        m.box(b, -.25, -ln, -.65, .5, ln, .3, metal(hand), rot=(0, 0, a), pivot=(0, 0, 0))


def gauntlet(m, c, trim, plates="metal", arms=(R, L)):
    """A whole armoured hand: cuff, plates and knuckles."""
    for arm in arms:
        band(m, arm, 4.5, 6, Mat(c, plates), .5, key="gl")
        band(m, arm, 3.6, 1.5, metal(trim), .9, key="gc")
        band(m, arm, 8.4, 1.8, Mat(c, plates), .85, key="gk")


def knuckles(m, arm, out, c, ln=2, t=1.2, tip="#FFFFFF", y=9.6, pat="metal"):
    shards(m, arm, [(out * 3.2, y, z, ln, t, 0, out * 118) for z in (-1.5, 0, 1.5)], c, tip, pat)


# ---------------------------------------------------------------- Arc of Embodiment

@item("arc_of_embodiment", "sketchbook", "totem")
def _(m, b):
    def art(f, x, y, w, h, c):
        d = math.hypot(x - w * .45, y - h * .45)
        return rgb("#C0392B") if f == "front" and 2.4 < d < 3.6 else rgb("#3A6FC4") if f == "front" and abs(y - h * .8) < 1 and 2 < x < w - 2 else c
    m.box(b, -3.2, -9, 0, 6.4, 8.4, 1, Mat("#4A3A6A", "leather"))
    m.box(b, -2.9, -8.7, -.6, 5.8, 7.8, .7, Mat("#FBF6E8"), fn=art)
    for i in range(5):
        m.box(b, -2.6 + i * 1.2, -9.5, -.8, .5, 1.2, 1.8, metal("#C8CCD4"), key="coil")
    m.box(b, -.4, -5, -.4, .8, 6, .8, Mat("#E8B84A", "wood"), rot=(0, 0, 38), pivot=(3.2, -1.5, -1.2))


@item("arc_of_embodiment", "ivory_figure", "totem")
def _(m, b):
    i = Mat("#F2E8D0", "cloth")
    m.box(b, -2, -1.4, -2, 4, 1.4, 4, Mat("#5A4032", "wood"))
    m.box(b, -1.3, -5.6, -.9, 2.6, 4.2, 1.8, i)
    m.box(b, -1.2, -8, -1.2, 2.4, 2.4, 2.4, i)
    for s in (-1, 1):
        m.box(b, -.4, 0, -.4, .8, 3.6, .8, i, rot=(0, 0, s * -130), pivot=(s * 1.5, -5.2, 0), key="arm")
    gem(m, b, 0, -4.4, -1.2, .5, "#C98CFF")


@item("arc_of_embodiment", "figurine_mould", "totem")
def _(m, b):
    k = metal("#8A7A6A")

    def hollow(f, x, y, w, h, c):
        u, v = abs(x - w / 2 + .5), y
        return rgb("#C98CFF") if f == "front" and (math.hypot(u, v - 4) < 2.4 or 6 <= v <= 12 and u < 2.6 or 8 <= v <= 9 and u < 4.4) else c
    for s in (-1, 1):
        m.bone(f"half{s}", (s * .3, -4.6, .8), (0, s * -28, 0), b)
        m.box(f"half{s}", 0 if s > 0 else -5, -4, -1, 5, 8, 2, k, fn=hollow, key="half")
    m.box(b, -.5, -9, .4, 1, 9, 1, metal("#C9A04A"))


@item("arc_of_embodiment", "embodiment_seal", "totem")
def _(m, b):
    rows = ["..#####..", ".#..#..#.", "#.#####.#", "#.#...#.#", "###.#.###", "#.#...#.#", "#.#####.#", ".#..#..#.", "..#####.."]
    tablet(m, b, "#F6EBCB", "cloth", "#9A3AC0", rows, 5.5, 9)
    for y in (-9.8, -.8):
        m.box(b, -3.3, y, -1, 6.6, 1, 2, Mat("#6A3A8A", "wood"), key="rod")
    m.bone("spin_s", (0, -5, 0), (10, 0, 0), b)
    for a in range(6):
        m.box("spin_s", -.4, -.4, 5.2, .8, .8, .8, glow("#E0A8FF"), rot=(0, a * 60, 0), pivot=(0, 0, 0), glow=True, key="mote")


@item("arc_of_embodiment", "architects_folio", "totem")
def _(m, b):
    book(m, b, "#4A2A7A", "#FBF3DA", "#E8C35A", "#E0A8FF")
    c = glow("#C98CFF")                                # the drawing stands up out of its pages
    for x, h in ((-2.4, 3), (0, 5.4), (2.4, 3.6)):
        m.box(b, x - .8, -9 - h, -2.2, 1.6, h, 1.6, c, glow=True, fn=lambda f, px, y, w, hh, col: col if px in (0, w - 1) or y % 3 == 0 else None)
        m.box(b, x - .5, -10 - h, -1.9, 1, 1, 1, c, glow=True, key="roof")


# ---------------------------------------------------------------- Arc of Time

@item("arc_of_time", "ticking_bead")
def _(m):
    cord(m, "#6A5A8A")
    b = drop(m)
    ball(m, b, 1.8, Mat("#8FA8F0", "ice"), 1)
    for a, ln in ((0, 1.3), (110, 1)):
        m.box(b, -.2, -ln, -2.1, .4, ln, .3, Mat("#FFF6DC"), rot=(0, 0, a), pivot=(0, 0, 0))
    hoop(m, b, 2.4, .5, .8, metal("#C9A04A"), 12)


@item("arc_of_time", "hourglass_charm")
def _(m):
    cord(m, "#C9A04A", "gold")
    b = drop(m, 6)
    g, s = metal("#E0B84A"), glow("#FFE08A")
    for y in (-3, 2.2):
        m.box(b, -2, y, -1.2, 4, .9, 2.4, g, key="end")
    for i, w in enumerate((3, 2, 1, 2, 3)):
        m.box(b, -w / 2, -2.1 + i * .9, -w / 4, w, .9, w / 2, s if i in (0, 4, 3) else Mat("#CFE4FF", "ice"), glow=i in (0, 3, 4))
    for x in (-1, 1):
        m.box(b, x * 1.7 - .25, -2.4, -.3, .5, 5, .6, g, key="rod")


@item("arc_of_time", "reversing_pocket_watch", "totem")
def _(m, b):
    m.bone("w", (0, -5, 0), (0, 0, 0), b)
    dial(m, "w", "#E0B84A", "#FBF6E8", "#3A2A5A")
    m.box("w", -.6, -5, -.6, 1.2, 1.3, 1.2, metal("#C9A04A"))
    for i in range(5):
        m.box(b, -.45, 0, -.3, .9, 1.4, .6, metal("#C9A04A"), rot=(0, i % 2 * 90, 10 + i * 6), pivot=(-1 - i * .5, 1.5 + i * 1.2, 0), key="link")
    m.box("w", -.3, -2.6, -1, .6, 2.6, .3, glow("#8F7BFF"), rot=(0, 0, 200), pivot=(0, 0, 0), glow=True)


@item("arc_of_time", "timekeepers_dial")
def _(m):
    band(m, R, 5, 5, Mat("#3A2E5A", "leather"), .4)
    band(m, R, 4.4, 1, metal("#C9A04A"), .7, key="tb")
    band(m, R, 9.6, 1, metal("#C9A04A"), .7, key="tb")
    m.bone("w", (-3.9, 7.4, 0), (0, 90, 0), R)
    dial(m, "w", "#E0B84A", "#1E1A3A", "#FFE9A0", 2.2, "#B9A8FF")


@item("arc_of_time", "perpetual_orrery", "totem")
def _(m, b):
    g = metal("#D8B04A")
    m.box(b, -.5, -4, -.5, 1, 6, 1, g)
    ball(m, b, 1, g, 1)
    m.bone("o", (0, -7, 0), (0, 0, 0), b)
    ball(m, "o", 1.4, Mat("#FFE08A", "glow"), 1)
    for i, (r, c, t) in enumerate(((3, "#8FA8F0", 20), (4.4, "#C98CFF", -16), (5.8, "#7FF0C0", 10))):
        m.bone(f"spin_{i}", (0, 0, 0), (t, 0, t), "o")
        for a in range(16):
            m.box(f"spin_{i}", -r * .2, -.2, r - .2, r * .4, .4, .4, g, rot=(0, a * 22.5, 0), pivot=(0, 0, 0), key=f"or{i}")
        gem(m, f"spin_{i}", 0, 0, r, .8, c)


# ---------------------------------------------------------------- Crash

@item("crash", "cracked_knuckle_ring")
def _(m):
    crack = lambda f, x, y, w, h, c: rgb("#8FF0FF") if (x * 3 + y * 2) % 7 == 0 else c
    band(m, R, 8.6, 1.3, metal("#8A8F9A"), .5, crack)
    m.box(R, -4.4, 8.2, -1.6, 1.4, 2, 3.2, Mat("#C9CED8", "stone"), fn=crack)


@item("crash", "impact_bracer")
def _(m):
    band(m, R, 4.5, 4.5, metal("#7A6A5A"), .5)
    for y in (4.2, 6.2, 8.2):
        band(m, R, y, .8, metal("#D88A3A"), .85, key="rib")
    m.box(R, -4.6, 5, -1.5, 1.2, 3.4, 3, glow("#8FF0FF"), glow=True)


@item("crash", "faultline_gauntlet")
def _(m):
    gauntlet(m, "#6A5A52", "#A87A4A", "rock", (R,))
    band(m, R, 4.8, 5.6, glow("#7FE8FF"), .56, lambda f, x, y, w, h, c: c if abs((x + int(2 * math.sin(y))) - w / 2) < .9 else None)
    shards(m, R, [(-3.4, 6 + i * 1.6, z, 2.4, 1.4, 0, -70) for i, z in enumerate((-1, 1, 0))], "#7A6A60", "#B0A090", "rock")


@item("crash", "crash_lacrima_maul", fixed=True, hold="blade")
def _(m, b):
    m.box(b, -.8, -17, -.8, 1.6, 22, 1.6, Mat("#5A3A2A", "wood"))
    m.box(b, -5, -21, -2.6, 10, 5.4, 5.2, metal("#6E7484"))
    for s in (-1, 1):
        m.box(b, s * 5 - .8, -21.6, -3.2, 1.6, 6.6, 6.4, metal("#C98A3A"), key="face")
        gem(m, b, s * 6, -18.3, 0, 1.4, "#7FE8FF")
    m.box(b, -1.2, -21.8, -3, 2.4, 7, 6, metal("#C98A3A"))


@item("crash", "breakers_fists")
def _(m):
    gauntlet(m, "#4A4E5C", "#E0A040")
    both(lambda a, o: (m.box(a, o * 2.9 - 1.2, 8, -2.4, 2.4, 3, 4.8, metal("#C9CED8"), key="fist"),
                       [gem(m, a, o * 4.1, 9.4, z, .7, "#7FE8FF") for z in (-1.5, 1.5)],
                       band(m, a, 5, 5, glow("#7FE8FF"), .55, lambda f, x, y, w, h, c: c if (x * 2 + y * 3) % 13 == 0 or x == y else None, key="cr")))


# ---------------------------------------------------------------- Earth

@item("earth", "granite_worry_stone", "totem")
def _(m, b):
    s = Mat("#9A8F88", "rock")
    m.box(b, -2.4, -3.6, -1.5, 4.8, 3.4, 3, s, .2)
    m.box(b, -1.6, -4.4, -1.1, 3.2, 5, 2.2, s, .2)
    m.box(b, -1.1, -3, -1.9, 2.2, 1.8, .5, Mat("#C8B8A8", "cloth"))        # worn smooth by a thumb


@item("earth", "quarry_mallet", "blade", fixed=True)
def _(m, b):
    m.box(b, -.7, -11, -.7, 1.4, 16, 1.4, Mat("#8A5A30", "wood"))
    m.box(b, -4, -14.5, -2.2, 8, 4.4, 4.4, Mat("#8E857C", "rock"))
    for s in (-1, 1):
        m.box(b, s * 2.6 - .5, -14.8, -2.5, 1, 5, 5, metal("#6A5A4A"), key="hoop")


@item("earth", "slate_ward_tablet", "totem")
def _(m, b):
    tablet(m, b, "#5A6270", "rock", "#F0B85A", ["....#....", "...###...", "..#.#.#..", ".#..#..#.", "#########", "#..#.#..#", "#.#...#.#", "#########"], 6, 8.5)
    m.box(b, -3.4, -1, -1.2, 6.8, 1.2, 2.4, Mat("#8A5A30", "wood"))


@item("earth", "basalt_prayer_beads")
def _(m):
    m.bone("hang", (0, 3.4, -.6), (-14, 0, 0), "body")
    for i in range(16):
        a = math.radians(i * 22.5)
        m.box("hang", -.8, -.8, -.8, 1.6, 1.6, 1.6, Mat("#3A3640" if i % 4 else "#E08A3A", "stone"), pivot=(math.sin(a) * 4.6, -math.cos(a) * 4.4 + .6, -2.2 if math.cos(a) < .4 else 1.4), rot=(0, 0, i * 20), key=f"bb{i % 4 == 0}")


@item("earth", "iron_rock_prayer_beads")
def _(m):
    m.bone("hang", (0, 3.6, -.8), (-14, 0, 0), "body")          # Jura's great beads
    for i in range(12):
        a = math.radians(i * 30)
        s = 1.35 if i != 6 else 1.9
        m.box("hang", -s, -s, -s, 2 * s, 2 * s, 2 * s, Mat("#7A3A2A" if i != 6 else "#E8B84A", "rock" if i != 6 else "gold"), pivot=(math.sin(a) * 5.4, -math.cos(a) * 5 + 1, -2.6 if math.cos(a) < .4 else 1.6), rot=(0, 0, i * 30), key=f"jb{i == 6}")
    both(lambda a, o: hoop_round(m, a, f"spin_{a[0]}", 8, 3.6, Mat("#7A3A2A", "rock"), 10, 1.2, 0, 0, o))


# ---------------------------------------------------------------- Fire

@item("fire", "cinder_flint", "totem")
def _(m, b):
    m.box(b, -1.5, -3.4, -1, 3, 3.2, 2, Mat("#4A464E", "rock"))
    m.box(b, -1, -4.6, -.7, 2, 1.4, 1.4, Mat("#6A646E", "rock"))
    m.box(b, 1.2, -5.4, -.5, 1, 4.6, 1, metal("#C9CED8"), rot=(0, 0, 24), pivot=(0, 0, 0))
    for x, y in ((.4, -6), (1.6, -7), (-.6, -7.4)):
        gem(m, b, x, y, 0, .4, "#FFB03A", "glow")


@item("fire", "wick_lantern", "lantern")
def _(m, b):
    lantern(m, b, "#6A4A2C", "#F28A2A", "#FFE9A0")


@item("fire", "violet_flame_burner", "totem")
def _(m, b):
    g = metal("#5A4A7A")
    m.box(b, -2.4, -1, -2.4, 4.8, 1.2, 4.8, g)
    m.box(b, -1, -3, -1, 2, 2.2, 2, g)
    m.box(b, -2.2, -4.4, -2.2, 4.4, 1.6, 4.4, metal("#C9A04A"))
    flames(m, b, 0, -4.2, 0, "#9A4AE0", "#F0D0FF", 1.25)


@item("fire", "ember_gauntlet")
def _(m):
    gauntlet(m, "#7A2A1E", "#E0A040", arms=(R,))
    band(m, R, 5, 5, glow("#FF9A3A"), .56, lambda f, x, y, w, h, c: c if y % 4 == 1 and f not in ("top", "bottom") else None)
    flames(m, R, -3.6, 5, 0, "#F2702A", "#FFE08A", .7)


@item("fire", "seven_coloured_brazier", "lantern")
def _(m, b):
    g = Mat("#D8A83A", "gold")
    for a in range(3):
        m.box(b, -.25, 0, -.25, .5, 5, .5, g, rot=(28, a * 120, 0), pivot=(0, -.4, 0), key="chain")
    m.box(b, -3.4, 4.6, -3.4, 6.8, 2, 6.8, g)
    m.box(b, -2.2, 6.4, -2.2, 4.4, 1.6, 4.4, g)
    for i, c in enumerate(("#F2402A", "#F28A2A", "#F2D03A", "#4AC04A", "#3A9AE8", "#4A4AD0", "#B04AE0")):
        a = math.radians(i * 360 / 7)
        x, z = math.sin(a) * 2.4, math.cos(a) * 2.4
        m.box(b, -.8, -3, -.8, 1.6, 3, 1.6, glow(c), rot=(0, i * 51, 0), pivot=(x, 4.8, z), glow=True, key="f" + c)
        m.box(b, -.4, -4.4, -.4, .8, 2, .8, glow("#FFFFFF"), rot=(0, i * 51, 0), pivot=(x, 4.8, z), glow=True, key="ft")


# ---------------------------------------------------------------- Fire Dragon Slayer

@item("fire_dragon_slayer", "soot_band")
def _(m):
    band(m, R, 7, 2.2, Mat("#3A3034", "bandage"), .45, lambda f, x, y, w, h, c: rgb("#E8602A") if (x * 5 + y * 3) % 17 == 0 else c)


@item("fire_dragon_slayer", "kiln_tooth_pendant")
def _(m):
    cord(m, "#5A3420")
    b = drop(m, 4.8)
    m.box(b, -1.2, -1, -.8, 2.4, 1.4, 1.6, metal("#C98A3A"))
    fang(m, b, "#F2D8B0", 5.5, 2, 0, tip="#E8602A")


@item("fire_dragon_slayer", "flare_bracer")
def _(m):
    band(m, R, 4.4, 5, Mat("#A8321E", "scale"), .5)
    band(m, R, 4, 1, metal("#E0A040"), .8, key="r")
    band(m, R, 9, 1, metal("#E0A040"), .8, key="r")
    shards(m, R, [(-3.5, 5.4 + i * 1.7, 0, 3.4 - i * .5, 1.5, 0, -48) for i in range(3)], "#E8602A", "#FFD27A", "metal")


@item("fire_dragon_slayer", "dragonfire_knuckle_guard")
def _(m):
    both(lambda a, o: (band(m, a, 7.6, 2.8, Mat("#8A2A1E", "scale"), .6, key="kg"), knuckles(m, a, o, "#E0A040", 2.6, 1.3, "#FFF0C0"),
                       flames(m, a, o * 3, 7.8, 0, "#F2702A", "#FFE08A", .55)))


@item("fire_dragon_slayer", "fire_dragon_scale_charm")
def _(m):
    cord(m, "#5A2A1E")
    scale_charm(m, "#C8321E", "#E0A040", "#FFC25A")


# ---------------------------------------------------------------- Fire God Slayer

BLACKFIRE = ("#3A1E4A", "#C98CFF")


@item("fire_god_slayer", "charred_offering_stick", "totem")
def _(m, b):
    for i, (a, h) in enumerate(((-12, 8), (0, 10), (12, 8.6))):
        m.box(b, -.4, -h, -.4, .8, h + 2, .8, Mat("#2E262A" if i != 1 else "#4A3A34", "wood"), rot=(0, 0, a), pivot=(0, 0, 0), key=f"st{i}")
        gem(m, b, math.sin(math.radians(a)) * h, -math.cos(math.radians(a)) * h, 0, .6, "#B04AE0", "glow")
    m.box(b, -1.2, -2, -.8, 2.4, 1.2, 1.6, Mat("#C23A3A", "cloth"))


@item("fire_god_slayer", "sable_incense_bowl", "totem")
def _(m, b):
    k = Mat("#2A2230", "metal")
    m.box(b, -1.6, -1, -1.6, 3.2, 1.2, 3.2, k)
    m.box(b, -3, -3.6, -3, 6, 2.8, 6, k)
    m.box(b, -3.4, -4.2, -3.4, 6.8, .8, 6.8, metal("#C9A04A"))
    m.box(b, -2.6, -4.3, -2.6, 5.2, .5, 5.2, Mat("#8A8088", "stone"))
    flames(m, b, 0, -4.2, 0, *BLACKFIRE, .8)


@item("fire_god_slayer", "ash_shrine_bell", "lantern")
def _(m, b):
    m.box(b, -.3, -.5, -.3, .6, 2.4, .6, Mat("#C23A3A", "bandage"))
    bell(m, b, "#6A5E66", "#C98CFF", 1.6, 1.3)
    for s in (-1, 1):
        m.box(b, -.4, 0, -.1, 1, 4.4, .3, Mat("#F6EBCB"), rot=(0, 0, s * 16), pivot=(s * 1.2, 7, -1.6), key="shide")


@item("fire_god_slayer", "black_flame_shrine_relic", "totem")
def _(m, b):
    shrine(m, b, "#4A3E52", *BLACKFIRE, None)


@item("fire_god_slayer", "obsidian_censer", "lantern")
def _(m, b):
    censer(m, b, "#2A2433", "#9A4AE0", "#F0D0FF", "#4A3E52")


# ---------------------------------------------------------------- Heavenly Body

@item("heavenly_body", "star_chart_wand", "totem")
def _(m, b):
    m.box(b, -.5, -7, -.5, 1, 10, 1, Mat("#2E3A7A", "wood"))
    m.box(b, -.8, -1.6, -.8, 1.6, 1, 1.6, metal("#E0C05A"))
    star(m, b, 0, -9, 0, 2.4, "#FFE98A")


@item("heavenly_body", "meridian_staff", "staff")
def _(m, b):
    staff(m, b, "#3A4A8A")
    m.bone("h", (0, -21, 0), (0, 30, 0), b)
    hoop(m, "h", 3.6, .8, 1.2, metal("#E0C05A"), 14)
    m.box("h", -.3, -4.4, -.3, .6, 8.8, .6, metal("#E0C05A"))
    ball(m, "h", 1.4, Mat("#8FD0FF", "ice"), 1)


@item("heavenly_body", "cometglass_staff", "staff")
def _(m, b):
    staff(m, b, "#5A6A9A", rings="#C8D2E2")
    ball_ = Mat("#9FE0FF", "ice")
    m.bone("c", (0, -20.5, 0), (0, 0, 0), b)
    ball(m, "c", 2.4, ball_, 1)
    for i, (rz, ln) in enumerate(((62, 8), (76, 6), (48, 6))):         # its tail streams behind
        m.box("c", -.5, -ln, -.5, 1, ln, 1, glow("#D8F4FF"), rot=(0, 0, rz), pivot=(1, -.4, i - 1), glow=True, key=f"tail{ln}")


@item("heavenly_body", "orrery_staff", "staff")
def _(m, b):
    staff(m, b, "#4A3A6A")
    m.bone("o", (0, -22, 0), (0, 0, 0), b)
    ball(m, "o", 1.5, glow("#FFD35A"), 1)
    for i, (r, c, t) in enumerate(((3, "#E8705A", 24), (4.4, "#5AC8E8", -20))):
        m.bone(f"spin_{i}", (0, 0, 0), (t, 0, t), "o")
        for a in range(16):
            m.box(f"spin_{i}", -r * .2, -.2, r - .2, r * .4, .4, .4, metal("#E0C05A"), rot=(0, a * 22.5, 0), pivot=(0, 0, 0), key=f"or{i}")
        gem(m, f"spin_{i}", 0, 0, r, .9, c)


@item("heavenly_body", "seven_star_staff", "staff")
def _(m, b):
    staff(m, b, "#1E2A5A", rings="#FFE08A")
    pts = [(-5.4, -18.6), (-4.6, -22), (-1.6, -23.6), (1, -22), (1.4, -18.6), (5, -18), (5.8, -22.4)]      # Jellal's Grand Chariot: the Plough
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        ln = math.hypot(x1 - x0, y1 - y0)
        m.box(b, -.25, -ln, -.25, .5, ln, .5, metal("#E0C05A"), rot=(0, 0, math.degrees(math.atan2(x1 - x0, -(y1 - y0)))), pivot=(x0, y0, 0))
    for x, y in pts:
        star(m, b, x, y, -.2, 1.5, "#FFF3B0")


# ---------------------------------------------------------------- High Speed

@item("high_speed", "runners_ankle_wrap")
def _(m):
    for leg in ("right_leg", "left_leg"):
        m.box(leg, -2, 7, -2, 4, 3.4, 4, Mat("#E8E0D0", "bandage"), .35, key="wrap")
        m.box(leg, -2, 8, -2, 4, .8, 4, Mat("#E8703A", "cloth"), .5, key="line")


@item("high_speed", "stride_buckle")
def _(m):
    belt(m, "#5A3420", metal("#E8703A"))
    for s in (-1, 1):
        for k in range(3):
            m.box("body", 0 if s > 0 else -3.4 + k * .7, 9.2 + k * .9, -3.3, 3.4 - k * .7, .7, .5, Mat("#FFF0D0", "feather"), rot=(0, 0, s * -14), pivot=(0, 0, 0), key=f"w{k}")


@item("high_speed", "slipstream_baton", "totem")
def _(m, b):
    m.box(b, -.8, -7.5, -.8, 1.6, 10, 1.6, metal("#E8703A"))
    for y in (-7.8, -4.6, 1.8):
        m.box(b, -1, y, -1, 2, 1, 2, metal("#F4F0E4"), key="cap")
    for i in range(3):
        m.box(b, .8, -7 + i * 2.2, -.2, 4 - i * .8, .5, .4, glow("#9FE8FF"), glow=True)


@item("high_speed", "sprint_spikes")
def _(m):
    for leg in ("right_leg", "left_leg"):
        m.box(leg, -2, 9, -2, 4, 3, 4, Mat("#E8503A", "leather"), .45, key="shoe")
        m.box(leg, -2, 11.4, -3.4, 4, .8, 1.4, Mat("#F4F0E4"), .4, key="toe")
        for s in (-1, 1):
            for k in range(3):
                m.box(leg, 0 if s > 0 else -.5, -3.4 + k * .8, -.6, .5, 3.4 - k * .8, 1.2, Mat("#FFE9A0", "feather"), rot=(-40 - k * 22, 0, s * 20), pivot=(s * 2.5, 9.6, 1.6), key=f"wg{k}")
        shards(m, leg, [(x, 12.2, z, 1.4, .8, 180, 0) for x in (-1, 1) for z in (-1.6, 1)], "#C9CED8", "#FFFFFF", "metal")


@item("high_speed", "velocity_chronograph")
def _(m):
    band(m, R, 6.4, 2.6, Mat("#2A2433", "leather"), .4)
    m.bone("w", (-3.9, 7.6, 0), (0, 90, 0), R)
    dial(m, "w", "#E8703A", "#F6F2E4", "#C8202A", 2.3, "#2A2433")
    m.box("w", 2.6, -.5, -.5, 1, 1, 1, metal("#C9CED8"))
    hoop_round(m, R, "spin_v", 7.6, 4.6, glow("#9FE8FF"), 14, .4, 0, 12, -1, glow=True, d=.4)


# ---------------------------------------------------------------- Ice Devil Slayer

FROST = ("#8FC8F0", "#EAF8FF")


@item("ice_devil_slayer", "hoarfrost_ring")
def _(m):
    band(m, R, 8.4, 1.3, Mat(FROST[0], "ice"), .5)
    shards(m, R, [(-3.6, 9, z, 2.6, 1.1, z * 16, -80) for z in (-1.4, 0, 1.4)], *FROST)


@item("ice_devil_slayer", "rime_carving_knife", "blade", fixed=True)
def _(m, b):
    m.box(b, -.7, -1.4, -.7, 1.4, 5, 1.4, Mat("#3A4A7A", "bandage"))
    m.box(b, -1.5, -2.2, -.8, 3, .9, 1.6, metal("#5A6A9A"))
    edge(m, Mat("#BFE8FF", "ice"), 2, 9, .8, -2.2, bone=b, both=False)


@item("ice_devil_slayer", "devil_runed_ice_tablet", "totem")
def _(m, b):
    tablet(m, b, "#6AA8E0", "ice", "#4A1E7A", ["#.......#", "##.....##", ".#######.", ".#.#.#.#.", ".#######.", "..#.#.#..", "...###...", "....#...."], 6, 8.5)
    shards(m, b, [(s * 2.2, -9, 0, 3.4, 1.3, 0, s * 24) for s in (-1, 1)], "#4A5AB0", "#B0A0F0")


@item("ice_devil_slayer", "glacial_exorcism_blade", "blade", fixed=True)
def _(m, b):
    m.box(b, -.75, -1.5, -.75, 1.5, 5.5, 1.5, Mat("#2A2A4A", "bandage"))
    for s in (-1, 1):
        shards(m, b, [(s * 1, -2.2, 0, 4.4, 1.5, 0, s * 66)], "#4A5AB0", "#C8D8FF")
    edge(m, Mat("#8FD0F8", "ice"), 3, 21, 1, -2.4, bone=b, line="#F4FCFF")
    m.box(b, -.4, -19, -.6, .8, 14, 1.2, glow("#5A3AC0"), glow=True, fn=lambda f, x, y, w, h, c: c if y % 5 < 3 else None)


@item("ice_devil_slayer", "devil_frost_lacrima")
def _(m):
    lacrima(m, "#6AB0F0", "#F0F8FF", "#5A4AA0")


# ---------------------------------------------------------------- Iron Dragon Slayer

@item("iron_dragon_slayer", "iron_fang_token")
def _(m):
    cord(m, "#4A4A52", "metal")
    b = drop(m, 5)
    m.box(b, -2, -2, -.6, 4, 4, 1.2, metal("#8A8F9A"))
    fang(m, b, "#D8DCE4", 3.4, 1.4, -1.2, z=-.9)


@item("iron_dragon_slayer", "riveted_vambrace")
def _(m):
    dots = lambda f, x, y, w, h, c: rgb("#E8ECF4") if x % 4 == 1 and y % 4 == 1 else c
    band(m, R, 4, 5.6, metal("#5A5F6C"), .5, dots)
    band(m, R, 3.6, .9, metal("#9AA0AE"), .8, key="r")
    band(m, R, 9.2, .9, metal("#9AA0AE"), .8, key="r")


@item("iron_dragon_slayer", "steel_chain_cuff")
def _(m):
    band(m, R, 7, 2.4, metal("#7A808E"), .6)
    for i in range(6):
        m.box(R, -.7, 0, -.35, 1.4, 1.8, .7, metal("#B0B6C4"), rot=(0, i % 2 * 90, 0), pivot=(-3.8, 9 + i * 1.4, 0), key="link")


@item("iron_dragon_slayer", "ironjaw_gauntlet")
def _(m):
    gauntlet(m, "#4A4E5A", "#8A8F9A", "scale", (R,))
    shards(m, R, [(-3.6, 5 + i * 2.2, z, 2.4, 1.3, 0, -96 + i * 16) for i in range(3) for z in (-1.4, 1.4)], "#D8DCE4", "#FFFFFF", "metal")
    m.box(R, -3.9, 5, -.6, .8, 1, 1.2, glow("#FF4A3A"), glow=True)


@item("iron_dragon_slayer", "iron_dragon_scale_charm")
def _(m):
    cord(m, "#3A3A42")
    scale_charm(m, "#7A808E", "#3A3E4A", "#C8F0FF")


# ---------------------------------------------------------------- Lightning

@item("lightning", "copper_lightning_rod", "totem")
def _(m, b):
    m.box(b, -.5, -9, -.5, 1, 12, 1, metal("#C8703A"))
    m.box(b, -1.2, -9.6, -1.2, 2.4, 2, 2.4, metal("#E08A4A"))
    m.box(b, -.4, -12, -.4, .8, 2.6, .8, metal("#E08A4A"))
    bolt(m, b, [(1.4, -5), (2.6, -7.4), (1.6, -8), (3, -11)], .5, "#FFE45E")


@item("lightning", "coil_bracelet")
def _(m):
    for i in range(5):
        band(m, R, 5 + i * 1.1, .7, metal("#D8803A"), .45 + (i % 2) * .15, key=f"co{i % 2}")
    gem(m, R, -3.9, 7.4, 0, .9, "#FFE45E")


@item("lightning", "thunder_tuning_fork", "totem")
def _(m, b):
    s = metal("#B8C0D0")
    m.box(b, -.5, -3, -.5, 1, 6, 1, s)
    m.box(b, -2, -4, -.6, 4, 1.2, 1.2, s)
    for x in (-1, 1):
        m.box(b, x * 1.6 - .5, -11, -.5, 1, 7.4, 1, s, key="tine")
    bolt(m, b, [(-1.1, -10), (.2, -8.8), (-.4, -7.6), (1.2, -6.2)], .5, "#FFE45E")


@item("lightning", "storm_lacrima_headset")
def _(m):
    k = metal("#3A4270")                                            # Laxus's headphones, their spikes a pair of bolts
    m.box("head", -4.8, -9, -.8, 9.6, 1.2, 1.6, k)
    for s in (-1, 1):
        m.box("head", s * 4.7 - .5, -8.6, -.7, 1, 4, 1.4, k, key="arm")
        m.box("head", s * 4.9 - .9, -5.6, -1.9, 1.8, 3.8, 3.8, k, key="cup")
        gem(m, "head", s * 6, -3.7, 0, .9, "#FFE45E")
        m.box("head", -.4, -4, -.4, .8, 4, .8, glow("#FFE45E"), rot=(24, 0, s * 26), pivot=(s * 5.6, -5, .6), glow=True, key="spike")


@item("lightning", "thunder_palace_relay", "totem")
def _(m, b):
    g = metal("#C9A04A")
    m.box(b, -2, -1, -2, 4, 1.4, 4, g)
    m.bone("o", (0, -5.4, 0), (0, 0, 0), b)
    ball(m, "o", 2, Mat("#FFE45E", "ice"), 1)
    m.bone("spin_t", (0, 0, 0), (12, 0, 0), "o")
    for a in range(6):                                              # the ring of lacrima he hung over Magnolia
        r = math.radians(a * 60)
        gem(m, "spin_t", math.sin(r) * 4.6, 0, math.cos(r) * 4.6, .8, "#8FD0FF")
        m.box("spin_t", -2.4, -.15, 4, 4.8, .3, .3, glow("#FFF6B0"), rot=(0, a * 60 + 30, 0), pivot=(0, 0, 0), glow=True, key="arc")


# ---------------------------------------------------------------- Lightning Dragon Slayer

@item("lightning_dragon_slayer", "fulgurite_bead")
def _(m):
    cord(m, "#4A3A2A")
    b = drop(m, 5)
    m.box(b, -1.3, -1.6, -1, 2.6, 3.6, 2, Mat("#C8B07A", "rock"))
    bolt(m, b, [(.2, 2.6), (-.8, 1), (.6, 0), (-.4, -1.8)], .5, "#FFE45E")


@item("lightning_dragon_slayer", "copper_fang_band")
def _(m):
    band(m, R, 7.2, 1.8, metal("#C8703A"), .5)
    shards(m, R, [(-3.6, 8, z, 2.8, 1.2, 0, -110) for z in (-1.4, 1.4)], "#F4E8C8", "#FFFFFF", "cloth")


@item("lightning_dragon_slayer", "storm_dragon_conduit", "totem")
def _(m, b):
    m.box(b, -.8, -3, -.8, 1.6, 6, 1.6, Mat("#5A3A2A", "leather"))
    for i, w in enumerate((3.4, 2.8, 2.2)):
        m.box(b, -w / 2, -4 - i * 2, -w / 2, w, 1.1, w, metal("#D8803A"), key=f"d{i}")
        m.box(b, -.7, -5 - i * 2, -.7, 1.4, 1.2, 1.4, metal("#3A4270"), key="n")
    for s in (-1, 1):
        shards(m, b, [(s * .6, -9, 0, 4, 1.2, 0, s * 26)], "#E8C35A", "#FFF6B0", "metal")
    bolt(m, b, [(-1.8, -11.6), (-.4, -10.6), (.2, -12), (1.8, -11.4)], .5, "#FFE45E")


@item("lightning_dragon_slayer", "lightning_dragon_horn", "totem")
def _(m, b):
    for i in range(6):
        w = 3.4 - i * .5
        m.box(b, -w / 2, -2.4, -w / 2, w, 2.6, w, Mat("#E8D8A8", "wood"), rot=(0, 0, 6 + i * 7), pivot=(i * i * .28 - 1, -i * 2, 0), key=f"h{i}")
    m.box(b, -3, -.4, -2, 4, 1.4, 4, metal("#C9A04A"))
    bolt(m, b, [(-2, -2), (-1, -4.4), (-2.2, -5), (.4, -9.4)], .5, "#FFE45E")


@item("lightning_dragon_slayer", "lightning_dragon_lacrima_focus")
def _(m):
    lacrima(m, "#F2C83A", "#FFFFFF", "#5A4A2A")


# ---------------------------------------------------------------- Lightning God Slayer

BLACKBOLT = ("#2A1E4A", "#B0A0FF")


@item("lightning_god_slayer", "black_copper_ring")
def _(m):
    band(m, R, 8.4, 1.4, metal("#4A3A3E"), .5)
    m.box(R, -4.4, 8.1, -1.2, 1.2, 2, 2.4, metal("#8A5A3A"))
    gem(m, R, -4.6, 9.1, 0, .8, "#9A7AFF")


@item("lightning_god_slayer", "shrine_conductor", "totem")
def _(m, b):
    m.box(b, -.5, -8, -.5, 1, 11, 1, metal("#3A3440"))
    m.box(b, -2.4, -7, -.5, 4.8, .9, 1, metal("#8A5A3A"))
    m.box(b, -1.7, -5.2, -.5, 3.4, .8, 1, metal("#8A5A3A"))
    gem(m, b, 0, -9, 0, 1, "#9A7AFF")
    for s in (-1, 1):
        m.box(b, s * 2 - .5, -6.2, -.1, 1, 3, .3, Mat("#F6EBCB"), key="shide")


@item("lightning_god_slayer", "obsidian_insulator", "totem")
def _(m, b):
    for i, w in enumerate((3.4, 4.6, 3.8, 2.8)):
        m.box(b, -w / 2, -1.6 - i * 2, -w / 2, w, 1.2, w, Mat("#2A2433", "ice"), key=f"d{i}")
        m.box(b, -.8, -2.4 - i * 2, -.8, 1.6, 1, 1.6, metal("#6A5A8A"), key="n")
    bolt(m, b, [(-1.8, -8), (0, -9.6), (.4, -8.4), (2, -10)], .5, "#B0A0FF")


@item("lightning_god_slayer", "black_lightning_shrine_relic", "totem")
def _(m, b):
    shrine(m, b, "#3E3A56", *BLACKBOLT, None)
    bolt(m, b, [(-3.6, -8.4), (-2, -10.6), (-1.2, -9), (1.2, -11.6), (1.8, -9.6), (3.6, -11)], .55, "#B0A0FF")


@item("lightning_god_slayer", "thunder_shrine_cannon", "rifle")
def _(m, b):
    k, g = metal("#2E2A3A"), metal("#C9A04A")                       # carried like a rifle, thick as a drum
    m.box(b, -.8, -1, -1, 1.6, 4, 2, Mat("#5A3420", "wood"))
    m.box(b, -2.4, -6, -14, 4.8, 4.8, 18, k)
    for z in (-14.6, -9, -3, 3.4):
        m.box(b, -2.9, -6.5, z, 5.8, 5.8, 1.4, g, key="ring")
    m.box(b, -1.6, -5.2, -14.9, 3.2, 3.2, .5, glow("#B0A0FF"), glow=True)
    for s in (-1, 1):
        for i in range(3):                                          # three drums on each side
            m.box(b, s * 3 - .5, -4.6, -11.6 + i * 5.4, 1, 2.4, 2.4, Mat("#C23A3A", "leather"), key="drum")


# ---------------------------------------------------------------- Memory-Make

@item("memory_make", "reminder_slip", "totem")
def _(m, b):
    ink = lambda f, x, y, w, h, c: rgb("#5A3AA0") if f in ("front", "back") and y % 3 == 1 and 0 < x < w - 1 - y % 2 * 2 else c
    m.box(b, -1.7, -7, -.2, 3.4, 7, .4, Mat("#FBF3DA"), fn=ink, rot=(0, 0, -6), pivot=(0, 0, 0))
    m.box(b, -1, -7.6, -.5, 2, 1.2, 1, metal("#B48CE8"), rot=(0, 0, -6), pivot=(0, 0, 0))


@item("memory_make", "mnemonic_mirror", "totem")
def _(m, b):
    m.box(b, -.6, -2.6, -.6, 1.2, 5.4, 1.2, metal("#B48CE8"))
    m.bone("w", (0, -6, 0), (0, 0, 0), b)
    hoop(m, "w", 3.2, 1, 1.2, metal("#B48CE8"), 14)
    m.box("w", -3, -3, -.2, 6, 6, .5, Mat("#D8ECFF", "ice"), fn=lambda f, x, y, w, h, c: None if math.hypot(x - w / 2 + .5, y - h / 2 + .5) > w / 2 else rgb("#FFFFFF") if x - y in (1, 2) else c)
    gem(m, b, 0, -9.8, 0, .8, "#E86AD8")


@item("memory_make", "palimpsest_tome", "totem")
def _(m, b):
    book(m, b, "#5A3A7A", "#E8DCC0", "#B48CE8")
    for i in range(3):
        m.box(b, -1.6, -2.4, 0, 3.2, 2.2, .2, glow("#D8B8FF"), rot=(10 * i, 0, 20 - i * 24), pivot=(-3 + i * 3, -9.5 - i % 2 * 1.4, -.5), glow=True, key="loose", fn=lambda f, x, y, w, h, c: rgb("#6A4AA0") if y % 2 else c)


@item("memory_make", "recollection_locket")
def _(m):
    cord(m, "#C9A04A", "gold")
    b = drop(m, 5.4)
    g = metal("#E8C35A")
    for s in (-1, 1):                                                 # open, a face on either side
        m.bone(f"half{s}", (0, 0, 0), (0, s * -34, 0), b)
        m.box(f"half{s}", 0 if s > 0 else -3, -1.8, -.4, 3, 3.6, .9, g, key="half")
        m.box(f"half{s}", .5 if s > 0 else -2.5, -1.3, -.6, 2, 2.6, .3, Mat("#F2DCC0" if s > 0 else "#D8B8FF"))
        m.box(f"half{s}", .5 if s > 0 else -2.5, -1.3, -.7, 2, 1, .3, Mat("#5A3420" if s > 0 else "#7A4AC0"))


@item("memory_make", "archivists_memory_lens")
def _(m):
    g = metal("#C9A04A")                                              # Rufus reads his memories through it
    m.bone("lens", (-2, -3.8, -5), (0, 0, 0), "head")
    hoop(m, "lens", 1.8, .7, .8, g, 12)
    m.box("lens", -1.5, -1.5, -.1, 3, 3, .3, glow("#D8B8FF"), glow=True, fn=lambda f, x, y, w, h, c: c if x in (0, w - 1) or (x + y) % 3 == 0 else None)
    m.box("head", -4.6, -4.2, -4.6, .8, .8, 9, g)
    for i in range(6):
        m.box("lens", -.25, 0, -.2, .5, 1.1, .4, g, rot=(0, 0, -8 * i), pivot=(-1.6 - i * .3, 1.6 + i * .9, 0), key="ch")
    m.bone("spin_m", (0, -6, 0), (8, 0, 0), "head")
    for a in range(4):
        m.box("spin_m", -1.2, -1.6, 7, 2.4, 3.2, .2, glow("#C9A8FF"), rot=(0, a * 90, 0), pivot=(0, 0, 0), glow=True, key="mem", fn=lambda f, x, y, w, h, c: c if x in (0, w - 1) or y in (0, h - 1) or y % 3 == 1 else None)


# ---------------------------------------------------------------- Poison Dragon Slayer

@item("poison_dragon_slayer", "venom_bead")
def _(m):
    cord(m, "#3A2A4A")
    b = drop(m)
    ball(m, b, 1.7, Mat("#9A3AC0", "gem"), 1)
    for i in range(2):
        m.box(b, -.4, 0, -.4, .8, 1.4, .8, glow("#C8F05A"), pivot=(i * .8 - .4, 1.8 + i, 0), rot=(0, 0, 0), glow=True, key="drip")


@item("poison_dragon_slayer", "serpent_fang_sheath")
def _(m):
    belt(m, "#3A2A3A", metal("#8AB04A"))
    m.bone("sh", (4.6, 11, -.4), (0, 0, -10), "body")
    m.box("sh", -.9, -1, -1.4, 1.8, 6.4, 2.8, Mat("#6A3A8A", "scale"))
    m.box("sh", -1.1, -1.4, -1.6, 2.2, 1, 3.2, metal("#C8F05A"))
    fang(m, "sh", "#F4ECDC", 4, 1.4, -1.4, rz=0, tip="#C8F05A")


@item("poison_dragon_slayer", "miasma_flask", "totem")
def _(m, b):
    m.box(b, -2.4, -4.6, -2.4, 4.8, 4.8, 4.8, Mat("#8A5AB0", "ice"), fn=lambda f, x, y, w, h, c: rgb("#B8F04A") if y > h * .5 and (x + y) % 5 == 0 else c)
    m.box(b, -1, -6.8, -1, 2, 2.4, 2, Mat("#C8A8E0", "ice"))
    m.box(b, -1.3, -7.4, -1.3, 2.6, 1, 2.6, Mat("#8A5A30", "wood"))
    for i, (x, y) in enumerate(((.6, -9), (-1, -10.4), (.8, -12))):
        m.box(b, -.9 + i * .1, -.9, -.9, 1.8 - i * .3, 1.8 - i * .3, 1.8 - i * .3, glow("#A86AD0"), rot=(20, i * 40, 10), pivot=(x, y, 0), glow=True, key=f"mi{i}")


@item("poison_dragon_slayer", "toxic_fang_gauntlet")
def _(m):
    gauntlet(m, "#5A2A6A", "#8AB04A", "scale", (R,))
    shards(m, R, [(-2.8 + i * 1.3, 10.4, -1.6 + i % 2 * .4, 4, 1.2, 180, 0) for i in range(3)], "#E8E0C8", "#C8F05A", "cloth")
    gem(m, R, -4, 6.6, 0, .9, "#C8F05A")


@item("poison_dragon_slayer", "poison_dragon_lacrima_focus")
def _(m):
    lacrima(m, "#9A3AC0", "#E0FF8A", "#3A5A2A")


# ---------------------------------------------------------------- Script Magic

@item("script_magic", "rune_stylus", "totem")
def _(m, b):
    m.box(b, -.5, -7, -.5, 1, 10, 1, Mat("#5A3A6A", "wood"))
    m.box(b, -.7, -8, -.7, 1.4, 1.2, 1.4, metal("#C9A04A"))
    m.box(b, -.35, -10, -.35, .7, 2.2, .7, glow("#E88AFF"), glow=True)
    m.box(b, 1.2, -10.4, -.2, 2.2, .5, .3, glow("#E88AFF"), glow=True)
    m.box(b, 2, -11.4, -.2, .5, 2.6, .3, glow("#E88AFF"), glow=True)


@item("script_magic", "inkstone_ring")
def _(m):
    band(m, R, 8.4, 1.3, metal("#C9A04A"), .5)
    m.box(R, -4.9, 7.8, -1.5, 1.6, 2.6, 3, Mat("#1E1A26", "stone"))
    m.box(R, -5.1, 8.2, -1, .4, 1.8, 2, glow("#B05AE0"), glow=True)


@item("script_magic", "rulebook_clasp")
def _(m):
    belt(m, "#4A2A3A", metal("#C9A04A"))
    m.bone("bk", (4.7, 11.6, 0), (0, 0, -6), "body")
    m.box("bk", -1.2, -1, -2.4, 2.4, 6, 4.8, Mat("#7A2A3A", "leather"))
    m.box("bk", -.8, -.7, -2.7, 1.6, 5.4, 5, Mat("#F4E8C8"))
    m.box("bk", 1, 1, -1, .6, 2, 2, metal("#C9A04A"))


@item("script_magic", "rune_rapier", "blade", fixed=True)
def _(m, b):
    g = metal("#C9A04A")                                              # Freed's rapier
    m.box(b, -.6, -1.5, -.6, 1.2, 5, 1.2, Mat("#4A2A5A", "bandage"))
    m.box(b, -.9, 3.4, -.9, 1.8, 1.2, 1.8, g)
    m.box(b, -3, -2.4, -.7, 6, .9, 1.4, g)
    for s in (-1, 1):
        m.box(b, -.35, 0, -.35, .7, 5, .7, g, rot=(s * 18, 0, 0), pivot=(0, -1.8, s * 1.6 if s < 0 else 1.6), key="bow")
    m.box(b, -1.6, -3.2, -1.6, 3.2, 1, 3.2, g)
    m.box(b, -.5, -23, -.3, 1, 20, .6, metal("#E4EAF6"))
    m.box(b, -.25, -25, -.2, .5, 2, .4, metal("#FFFFFF"))
    m.box(b, -.8, -20, -.6, 1.6, 15, 1.2, glow("#C86AF0"), glow=True, fn=lambda f, x, y, w, h, c: c if y % 6 in (0, 1) or (x + y) % 7 == 0 else None)


@item("script_magic", "black_letter_grimoire", "totem")
def _(m, b):
    book(m, b, "#1E1A26", "#E8DCC0", "#B05AE0", "#E88AFF")
    m.bone("spin_g", (0, -9, 0), (0, 0, 0), b)
    for a in range(6):
        rune = lambda f, x, y, w, h, c, a=a: c if x == a % 3 or y == (a * 2) % 5 or x == w - 1 and a % 2 else None
        m.box("spin_g", -.9, -1.2, 5.4, 1.8, 2.4, .3, glow("#D88AFF"), rot=(0, a * 60, 0), pivot=(0, 0, 0), glow=True, fn=rune)


# ---------------------------------------------------------------- Sensory Link

LINK = "#FF8AC0"


@item("sensory_link", "binding_thread")
def _(m):
    for i in range(4):
        hoop_round(m, R, f"thr{i}", 6 + i * 1.1, 3.1, glow(LINK), 10, .45, 0, (-1) ** i * 12, -1, glow=True, d=.45)
    m.box(R, -3.6, 9, -.3, .5, 4.4, .5, glow(LINK), glow=True)


@item("sensory_link", "twin_signal_rings")
def _(m):
    both(lambda a, o: (band(m, a, 8.4, 1.3, metal("#C8B0D8"), .5, key="tr"), gem(m, a, o * 4, 9, 0, 1.1, LINK), hoop_round(m, a, f"spin_{a[0]}", 9, 4.4, glow(LINK), 12, .4, 3, 14, o, glow=True, d=.4)))


@item("sensory_link", "resonance_ribbon")
def _(m):
    c = Mat("#E86AA8", "cloth")
    band(m, R, 6, 2, c, .45)
    for s, ln in ((-1, 6), (1, 7.5)):
        m.box(R, -.8, 0, -.15, 1.6, ln, .4, c, rot=(12, 0, 14 + s * 12), pivot=(-3.6, 7, s * .7), key=f"tail{ln}")
    m.box(R, -4.4, 5.6, -1.2, 1.2, 2.8, 2.4, Mat("#FFB8D8", "cloth"))


@item("sensory_link", "sensory_link_spindle", "totem")
def _(m, b):
    w = Mat("#8A5A6A", "wood")
    m.box(b, -.4, -10, -.4, .8, 13, .8, w)
    m.box(b, -2, -2, -2, 4, 1, 4, w)
    for i, d in enumerate((2, 3, 3.4, 3, 2)):
        m.box(b, -d / 2, -3.1 - i * 1.1, -d / 2, d, 1.1, d, Mat(LINK, "bandage"), key=f"y{d}")
    m.box(b, 1, -7, -.2, .4, 8, .4, glow(LINK), rot=(0, 0, -24), pivot=(0, 0, 0), glow=True)


@item("sensory_link", "maguilty_loom", "totem")
def _(m, b):
    w, g = Mat("#6A3A5A", "wood"), glow(LINK)                         # Kinana's chain, strung between two hearts
    for x in (-1, 1):
        m.box(b, x * 3.4 - .6, -10, -.6, 1.2, 10, 1.2, w, key="post")
    for y in (-10.6, -.8):
        m.box(b, -4.2, y, -.8, 8.4, 1.2, 1.6, w, key="beam")
    for i in range(6):
        m.box(b, -2.4 + i * .95, -9.6, -.2, .35, 9, .4, g, glow=True, key="warp")
    heart = ["..#.#..", ".#####.", ".#####.", "..###..", "...#..."]
    m.box(b, -2, -7.4, -.6, 4, 3.4, 1.2, glow("#FF5A9A"), glow=True, fn=lambda f, x, y, tw, h, c: c if f in ("front", "back") and y < 6 and heart[min(4, y * 5 // h)][min(6, x * 7 // tw)] == "#" else None)
    m.box(b, -.5, .2, -.5, 1, 3, 1, w)


# ---------------------------------------------------------------- Shadow Dragon Slayer

SHADE = ("#2E2640", "#8A6AC0")


@item("shadow_dragon_slayer", "sootglass_ring")
def _(m):
    band(m, R, 8.4, 1.3, metal("#3A3440"), .5)
    m.box(R, -4.7, 7.9, -1.3, 1.5, 2.4, 2.6, Mat("#3A3450", "ice"))
    flames(m, R, -4, 8, 0, *SHADE, .45)


@item("shadow_dragon_slayer", "umbral_tail_charm")
def _(m):
    cord(m, "#2A2433")
    b = drop(m, 4.8)
    for i in range(5):
        w = 2.6 - i * .4
        m.box(b, -w / 2, 0, -.5, w, 1.8, 1.1, Mat("#3E3458", "scale"), rot=(0, 0, 8 + i * 9), pivot=(-i * i * .12, i * 1.5 - 1, 0), key=f"t{i}")
    shards(m, b, [(-1.8, 7, 0, 2, 1.2, 0, 230)], *SHADE)


@item("shadow_dragon_slayer", "blackwing_dagger", "blade", fixed=True)
def _(m, b):
    m.box(b, -.7, -1.5, -.7, 1.4, 5, 1.4, Mat("#2A2433", "bandage"))
    for s in (-1, 1):                                                  # a bat's wings for a guard
        for k in range(3):
            m.box(b, 0 if s > 0 else -4 + k, -2.6 - k * .7, -.4, 4 - k, .9, .8, Mat("#4A3E66", "scale"), rot=(0, 0, s * (-20 - k * 14)), pivot=(0, -1.4, 0), key=f"w{k}")
    edge(m, metal("#5A5078"), 2.4, 12, .8, -2.4, bone=b, line="#B090F0")


@item("shadow_dragon_slayer", "dusk_cloak_clasp")
def _(m):
    c = Mat("#2A2438", "cloth")
    m.box("body", -4, -.6, -2, 8, 2.4, 4, c, .7)
    m.bone("cape", (0, 0, 2.9), (7, 0, 0), "body")
    m.box("cape", -4.8, 0, 0, 9.6, 14, .6, Mat("#2E2640", "cloth", trim="#6A4AA0"), fn=lambda f, x, y, w, h, col: None if y > h - 5 and (x // 3 + y) % 4 == 0 and y > h - 3 else col)
    m.box("body", -1.4, -.2, -3.4, 2.8, 2.8, .9, metal("#6A5A8A"))
    gem(m, "body", 0, 1.2, -3.5, .8, "#B090F0")


@item("shadow_dragon_slayer", "shadow_dragon_lacrima_focus")
def _(m):
    lacrima(m, "#3E3458", "#C8B0FF", "#1E1A26")


# ---------------------------------------------------------------- Sky Dragon Slayer

def feather(m, b, c, spine, ln=6, w=2, rz=0, x=0, y=0, z=0):
    m.n += 1
    n = f"{b}_f{m.n}"
    m.bone(n, (x, y, z), (0, 0, rz), b)
    m.box(n, -w / 2, -ln, -.2, w, ln - 1, .4, Mat(c, "feather"), key=f"fe{c}{ln}", fn=lambda f, px, py, tw, h, col: None if py < tw / 2 and abs(px - tw / 2 + .5) > py + .5 else rgb(spine) if px in (tw // 2, (tw - 1) // 2) else col)
    m.box(n, -.2, -1.4, -.25, .4, 2.2, .5, Mat(spine), key="quill" + spine)


@item("sky_dragon_slayer", "sky_feather_pin")
def _(m):
    m.bone("pin", (-2.4, 3.4, -2.6), (0, 0, 0), "body")
    m.box("pin", -.9, -.6, -.4, 1.8, 1.2, .8, metal("#C8D2E2"))
    feather(m, "pin", "#BFE8F8", "#FFFFFF", 5.5, 2, 24)
    feather(m, "pin", "#8FD0F0", "#FFFFFF", 4.5, 1.6, 58, z=-.2)


@item("sky_dragon_slayer", "reed_flute", "totem")
def _(m, b):
    m.box(b, -.7, -9, -.7, 1.4, 11.5, 1.4, Mat("#B8D88A", "wood"), fn=lambda f, x, y, w, h, c: rgb("#3A4A2A") if f == "front" and y % 4 == 2 and 6 < y < h - 4 and 0 < x < w - 1 else c)
    for y in (-8.6, -2, 1.6):
        m.box(b, -.9, y, -.9, 1.8, .7, 1.8, Mat("#5AA8C8", "cloth"), key="tie")
    m.box(b, -.4, 1.8, -.2, .8, 4, .3, Mat("#8FD0F0", "cloth"), rot=(0, 0, 16), pivot=(0, 0, 0))


@item("sky_dragon_slayer", "tailwind_ribbon")
def _(m):
    c = Mat("#A8E0F8", "cloth", trim="#FFFFFF")                       # a bow at the back that trails like Wendy's
    m.box("body", -4, 8.4, -2, 8, 1.8, 4, c, .5)
    for s in (-1, 1):
        m.box("body", 0 if s > 0 else -4.6, -1.6, -.4, 4.6, 3.2, 1.2, c, rot=(0, s * 16, s * -18), pivot=(0, 9.4, 3), key="loop")
        m.box("body", -1.1, 0, -.2, 2.2, 10, .5, c, rot=(16, 0, s * -16), pivot=(s * 1, 9.6, 3.2), key="tail")
    m.box("body", -1.1, 8.4, 2.6, 2.2, 2, 1.8, Mat("#FFFFFF", "cloth"))


@item("sky_dragon_slayer", "sky_dragon_wind_chimes", "lantern")
def _(m, b):
    chimes(m, b, "#E8F0F8", "#8FD0F0", "#FFFFFF")
    for s in (-1, 1):
        feather(m, b, "#BFE8F8", "#FFFFFF", 4.5, 1.6, s * 70, s * 3, 1.8)


@item("sky_dragon_slayer", "sky_dragon_scale_charm")
def _(m):
    cord(m, "#C8D2E2")
    scale_charm(m, "#7AC8E8", "#F0F6FC", "#FFFFFF")
    for s in (-1, 1):
        feather(m, "charm", "#E4F6FF", "#8FD0F0", 4.6, 1.6, s * 74, s * 2, -2)


# ---------------------------------------------------------------- Sky God Slayer

@item("sky_god_slayer", "black_feather_cord")
def _(m):
    cord(m, "#2A2433", "bandage")
    b = drop(m, 4.6)
    for rz in (150, 180, 210):
        feather(m, b, "#3A3448", "#A890D8", 5.5, 1.8, rz)
    gem(m, b, 0, -.2, -.4, .7, "#B090F0")


@item("sky_god_slayer", "storm_shrine_chime", "lantern")
def _(m, b):
    chimes(m, b, "#2A2433", "#6A5A8A", "#D8C8F0")


@item("sky_god_slayer", "inkwind_sash")
def _(m):
    c = Mat("#2E2840", "cloth", trim="#8A6AC0")
    m.box("body", -4, 9, -2, 8, 2.6, 4, c, .55)
    m.box("body", 1.6, 8.6, -3.2, 2.4, 3.2, 1, Mat("#8A6AC0", "cloth"))
    for a, ln in ((-6, 9), (8, 7)):
        m.box("body", -1, 0, -.2, 2, ln, .4, c, rot=(-6, 0, a), pivot=(2.8, 11, -2.8), key=f"tail{ln}")
    m.box("body", -.9, 0, -.2, 1.8, 14, .5, c, rot=(0, 0, -38), pivot=(-3.6, 0, -2.6))


@item("sky_god_slayer", "black_wind_shrine_relic", "totem")
def _(m, b):
    shrine(m, b, "#46405A", "#2E2840", "#B8A0E8", None)
    m.bone("spin_w", (0, -4, 0), (12, 0, 0), b)
    for a in range(9):
        m.box("spin_w", -1.4, -.25, 4.4, 2.8, .5, .5, glow("#8A6AC0"), rot=(0, a * 30, 0), pivot=(0, a * .15, 0), glow=True, key="gust")


@item("sky_god_slayer", "onyx_sky_censer", "lantern")
def _(m, b):
    censer(m, b, "#23202E", "#8A6AC0", "#E0D0FF", "#5A5470")
    for s in (-1, 1):
        feather(m, b, "#3A3448", "#A890D8", 4.5, 1.6, s * 80, s * 2.4, 7.4)


# ---------------------------------------------------------------- Solid Script

@item("solid_script", "chalk_stub", "totem")
def _(m, b):
    m.box(b, -.8, -5, -.8, 1.6, 6, 1.6, Mat("#F8F6EE", "stone"))
    m.box(b, -.6, -5.6, -.6, 1.2, .8, 1.2, Mat("#FFFFFF"))
    m.box(b, -1, -1.4, -1, 2, 2.6, 2, Mat("#3A6FC4", "cloth"))


@item("solid_script", "leather_bound_primer", "totem")
def _(m, b):
    rows = [".#.", "#.#", "###", "#.#", "#.#"]
    m.box(b, -2.8, -8, -1, 5.6, 7.6, 2, Mat("#A8703A", "leather"), fn=lambda f, x, y, w, h, c: rgb("#FFE9A0") if f == "front" and 3 <= y < 13 and 2 <= x - w // 2 + 5 < 8 and rows[(y - 3) // 2][(x - w // 2 + 3) // 2] == "#" else c)
    m.box(b, -2.5, -8.2, -.7, 5.6, 7.9, 1.4, Mat("#FBF6E8"))
    m.box(b, 1.2, -1.4, -1.2, .8, 3, .3, Mat("#C23A3A", "cloth"))


@item("solid_script", "rune_typeset", "totem")
def _(m, b):
    m.box(b, -3.4, -1.6, -2, 6.8, 1.6, 4, Mat("#8A5A30", "wood"))
    for i, rows in enumerate((["###", ".#.", ".#."], ["#.#", "###", "#.#"], ["###", "##.", "###"])):       # three blocks of type
        m.box(b, -3 + i * 2.1, -4.6, -1.2, 1.9, 3, 2.4, metal(("#C9CED8", "#E8C35A", "#C9CED8")[i]), fn=lambda f, x, y, w, h, c, r=rows: rgb("#241A22") if f == "front" and 1 <= y < 4 and x < 3 and r[y - 1][x] == "#" else c)
    m.box(b, -1, -7.4, -.4, 2, 2, .8, glow("#5AA8F0"), rot=(0, 0, 12), pivot=(0, 0, 0), glow=True)


@item("solid_script", "silver_nib_quill", "totem")
def _(m, b):
    feather(m, b, "#F4F6FC", "#8FA8D0", 11, 2.6, 14, 0, 0)
    m.box(b, -.35, 0, -.35, .7, 3, .7, metal("#C9CED8"))
    m.box(b, -.5, 2.4, -.5, 1, 1, 1, metal("#E8ECF4"))


@item("solid_script", "gale_force_reading_glasses")
def _(m):
    f, g = metal("#C8323A"), glow("#BFF0FF")                          # Levy's Gale-Force Reading Glasses
    for s in (-1, 1):
        m.box("head", s * 2 - 1.7, -5.2, -4.9, 3.4, 2.8, .7, f, key="frame", fn=lambda ff, x, y, w, h, c: None if ff in ("front", "back") and 0 < x < w - 1 and 0 < y < h - 1 else c)
        m.box("head", s * 2 - 1.3, -4.8, -4.7, 2.6, 2, .2, g, glow=True, key="lens", fn=lambda ff, x, y, w, h, c: c if (x + y) % 4 in (0, 1) else None)
        m.box("head", s * 4.3 - .3, -4.6, -4.8, .6, .7, 6, f, key="temple")
        for k in range(2):
            m.box("head", 0 if s > 0 else -2.6, -.2, -.2, 2.6, .5, .4, g, rot=(0, 0, s * (-16 - k * 24)), pivot=(s * 3.8, -5 + k * .8, -4.4), glow=True, key="gust")
    m.box("head", -.5, -4.6, -4.9, 1, .6, .6, f)


# ---------------------------------------------------------------- Teleport

WARP = "#8A7AFF"


@item("teleport", "route_marker", "totem")
def _(m, b):
    m.box(b, -.4, -8, -.4, .8, 11, .8, Mat("#8A5A30", "wood"))
    m.box(b, .3, -8, -.2, 4.6, 3.4, .5, Mat("#5A4AC0", "cloth"), fn=lambda f, x, y, w, h, c: None if x > w - 3 and abs(y - h / 2 + .5) < x - w + 3 else rgb("#E0D8FF") if 2 <= x <= 4 and 2 <= y <= 4 else c)


@item("teleport", "crossroads_token")
def _(m):
    cord(m, "#4A3A6A")
    b = drop(m, 5.4)
    m.box(b, -2.2, -2.2, -.5, 4.4, 4.4, 1, Mat("#C9A04A", "gold"), rot=(0, 0, 45), pivot=(0, 0, 0))
    for a in (0, 90, 180, 270):
        m.box(b, -.4, -2.8, -.8, .8, 2.8, .4, glow(WARP), rot=(0, 0, a), pivot=(0, 0, 0), glow=True, key="way")


@item("teleport", "recall_compass", "totem")
def _(m, b):
    m.bone("w", (0, -4.6, 0), (-18, 0, 0), b)
    dial(m, "w", "#C9A04A", "#2A2450", "#C23A3A", 3, "#B8B0FF")
    star(m, "w", 0, 0, -.5, 1.6, WARP)


@item("teleport", "folded_map", "totem")
def _(m, b):
    def chart(f, x, y, w, h, c):
        if f != "front":
            return c
        return rgb("#C23A3A") if (x, y) in ((2, 4), (3, 5), (2, 5), (3, 4)) else rgb("#6A8A4A") if (x * 3 + y * 5) % 11 < 2 else rgb("#8A6A3A") if x + y == 9 else c
    for i in range(4):
        m.bone(f"p{i}", (-4 + i * 2, -4.4, 0 if i % 2 == 0 else -.9), (0, 24 if i % 2 == 0 else -24, 0), b)
        m.box(f"p{i}", 0, -3.8, -.15, 2.2, 7.6, .3, Mat("#EAD8A8"), fn=chart)
    m.box(b, -.3, -10, -1.4, .6, 1.6, .6, glow(WARP), glow=True)
    gem(m, b, 0, -10.6, -1.1, .7, WARP)


@item("teleport", "waystone", "totem")
def _(m, b):
    s = Mat("#7A7488", "rock")
    m.box(b, -2.4, -2, -1.8, 4.8, 2, 3.6, s)
    m.box(b, -1.9, -7.6, -1.4, 3.8, 5.8, 2.8, s, fn=lambda f, x, y, w, h, c: rgb("#C8C0FF") if f in ("front", "back") and (abs(x - w / 2 + .5) < 1 and 2 < y < h - 1 or y == 4 and 0 < x < w - 1) else c)
    m.box(b, -1.3, -8.8, -1, 2.6, 1.4, 2, s)
    m.bone("spin_y", (0, -5, 0), (14, 0, 0), b)
    for a in range(14):
        m.box("spin_y", -1, -.25, 4.2, 2, .5, .5, glow(WARP), rot=(0, a * 25.7, 0), pivot=(0, 0, 0), glow=True, key="ring")
    for a in range(3):
        m.box("spin_y", -.6, -.6, 4.4, 1.2, 1.2, 1.2, s, rot=(0, a * 120, 0), pivot=(0, a - 1, 0), key="chip")


# ---------------------------------------------------------------- Titan

@item("titan", "iron_hand_wrap")
def _(m):
    both(lambda a, o: (band(m, a, 6.4, 3.8, Mat("#B8A890", "bandage"), .35, key="hw"), band(m, a, 8.4, 1, metal("#7A808E"), .6, key="hi")))


@item("titan", "giants_wristband")
def _(m):
    both(lambda a, o: (band(m, a, 5.6, 4, Mat("#7A4A2A", "leather"), .8, key="gw"), m.box(a, o * 3.4 - .6, 6.4, -1.4, 1.2, 2.6, 2.8, metal("#E0A040"), key="gb")))


@item("titan", "titan_belt")
def _(m):
    m.box("body", -4, 8.6, -2, 8, 3.4, 4, Mat("#5A3420", "leather"), .7)
    m.box("body", -2.8, 7.8, -3.6, 5.6, 5, 1.2, Mat("#E0B040", "gold"))
    m.box("body", -1.6, 8.8, -4, 3.2, 3, .6, Mat("#C23A2A", "gem"))
    for s in (-1, 1):
        m.box("body", s * 3.6 - .9, 8.2, -3, 1.8, 4.2, 6, metal("#8A8F9A"), key="plate")


@item("titan", "giants_vambrace")
def _(m):
    both(lambda a, o: (band(m, a, 2.6, 7.4, metal("#7A6A4A"), .8, key="gv"), band(m, a, 2, 1.3, Mat("#E0B040", "gold"), 1.2, key="ge"), band(m, a, 9, 1.3, Mat("#E0B040", "gold"), 1.2, key="ge"),
                       shards(m, a, [(o * 2.8, 4.6 + i * 2, 0, 2.6, 1.6, 0, o * 74) for i in range(2)], "#C9CED8", "#FFFFFF", "metal")))


@item("titan", "colossus_gauntlets")
def _(m):
    both(lambda a, o: (m.box(a, (-4.6 if a == R else -2.6), 5, -3.6, 7.2, 7.6, 7.2, metal("#8A7A5A"), key="cf"),
                       m.box(a, (-5 if a == R else -3), 4, -4, 8, 1.8, 8, Mat("#E0B040", "gold"), key="cc"),
                       [m.box(a, o - 3.2 + i * 1.7, 12, -4.2, 1.4, 2.4, 3, metal("#B0A078"), key="cn") for i in range(4)],
                       gem(m, a, o * 4.6, 8.4, 0, 1.3, "#FF8A3A")))


# ---------------------------------------------------------------- Water

def flask(m, b, glass, fill, cork="#8A5A30", wrap=None):
    m.box(b, -1.8, -5, -1.8, 3.6, 5, 3.6, Mat(glass, "ice"), fn=lambda f, x, y, w, h, c: rgb(fill) if y >= h * .4 else c)
    m.box(b, -.9, -7, -.9, 1.8, 2.2, 1.8, Mat(glass, "ice"))
    m.box(b, -1.1, -7.8, -1.1, 2.2, 1.1, 2.2, Mat(cork, "wood"))
    if wrap:
        for y in (-4.6, -2.4, -.9):
            m.box(b, -2, y, -2, 4, 1, 4, Mat(wrap, "wood"), key="wrap")


@item("water", "rainwater_vial", "totem")
def _(m, b):
    flask(m, b, "#D8F0FF", "#4AA8E8")


@item("water", "reed_wrapped_flask", "totem")
def _(m, b):
    flask(m, b, "#8FD0C8", "#2F8AB0", wrap="#B0B85A")
    m.box(b, 1.6, -7, -.3, .6, 7, .6, Mat("#8A9A4A", "wood"), rot=(0, 0, 10), pivot=(0, 0, 0))


@item("water", "tideglass_bracelet")
def _(m):
    band(m, R, 6.6, 2.4, Mat("#5AC0E8", "water"), .55)
    band(m, R, 6.2, .6, metal("#E8F4FC"), .7, key="t")
    band(m, R, 9, .6, metal("#E8F4FC"), .7, key="t")
    gem(m, R, -4, 7.8, 0, 1, "#BFF0FF")


@item("water", "cloudburst_pendant")
def _(m):
    cord(m, "#C8D2E2", "metal")
    b = drop(m, 4.8)
    for x, y, r in ((0, 0, 1.6), (-1.8, .4, 1.2), (1.8, .4, 1.2)):
        m.box(b, x - r, y - r, -.7, 2 * r, 2 * r, 1.4, Mat("#E4EEF8", "wool"))
    for i, x in enumerate((-1.8, -.4, 1, 2.2)):
        m.box(b, x - .25, 2 + i % 2, -.25, .5, 1.6, .5, glow("#4AA8E8"), glow=True, key="rain")


@item("water", "rain_charm_doll")
def _(m):
    m.bone("hang", (2.6, 3.2, -3), (0, 0, 0), "body")                  # Juvia's teru teru bozu
    c = Mat("#F8F6F0", "cloth")
    m.box("hang", -.2, -2.4, -.2, .4, 1.6, .4, Mat("#C23A3A", "cloth"))
    dots = {(1, 3), (2, 3), (5, 3), (6, 3), (3, 5), (4, 5)}
    m.box("hang", -1.8, -1.2, -1.6, 3.6, 3.4, 3.2, c, .1, fn=lambda f, x, y, w, h, col: rgb(DARK) if f == "front" and (x, y) in dots else col)
    m.box("hang", -1.4, 2.1, -1.2, 2.8, .7, 2.4, Mat("#4AA8E8", "cloth"))
    m.box("hang", -2, 2.7, -1.8, 4, 2, 3.6, c)
    m.box("hang", -2.6, 4.6, -2.2, 5.2, 1.4, 4.4, c, fn=lambda f, x, y, w, h, col: None if f not in ("top", "bottom") and y > 1 and x % 4 == 0 else col)


# ---------------------------------------------------------------- White Dragon Slayer

@item("white_dragon_slayer", "chalkwhite_fang_pendant")
def _(m):
    cord(m, "#F4F0E4")
    b = drop(m, 4.8)
    m.box(b, -1.1, -1, -.8, 2.2, 1.3, 1.6, Mat("#E8C35A", "gold"))
    for x, ln in ((0, 5), (-1.8, 3.2), (1.8, 3.2)):
        fang(m, b, "#FBF8F0", ln, 1.5 if x == 0 else 1.1, 0, x)


@item("white_dragon_slayer", "sunlit_claw_ring")
def _(m):
    band(m, R, 8.4, 1.3, Mat("#E8C35A", "gold"), .5)
    shards(m, R, [(-3.6, 9.2, z, 3, 1.1, 0, -150) for z in (-1.4, 0, 1.4)], "#FFF8E0", "#FFFFFF", "metal")


@item("white_dragon_slayer", "prism_fang_bracer")
def _(m):
    band(m, R, 4.4, 5, Mat("#F0ECE0", "scale"), .5)
    band(m, R, 4, 1, Mat("#E8C35A", "gold"), .8, key="r")
    for i, c in enumerate(("#FF8A8A", "#FFE08A", "#8AF0B0", "#8AC8FF")):
        gem(m, R, -3.9, 5.4 + i * 1.2, 0, .6, c)
    shards(m, R, [(-3.4, 9, z, 2.6, 1.2, 0, -130) for z in (-1.4, 1.4)], "#FFFFFF", "#FFF0C0", "cloth")


@item("white_dragon_slayer", "stigma_gauntlet")
def _(m):
    gauntlet(m, "#F0ECE4", "#E8C35A", "scale", (R,))
    m.box(R, -3.7, 5, -1.6, .4, 3.2, 3.2, glow("#FFF6C0"), glow=True, fn=lambda f, x, y, w, h, c: c if x == w // 2 or y == h // 3 or x + y == w else None)
    star(m, R, -1, 7, -3, 1.6, "#FFF6C0")


@item("white_dragon_slayer", "white_dragon_lacrima_focus")
def _(m):
    lacrima(m, "#F4F0E0", "#FFFFFF", "#E8C35A")


# ---------------------------------------------------------------- Wind

@item("wind", "silk_streamer", "totem")
def _(m, b):
    m.box(b, -.4, -7, -.4, .8, 9.5, .8, Mat("#C8A86A", "wood"))
    m.bone("s0", (0, -7, 0), (0, 0, 0), b)
    prev = "s0"
    for i in range(5):                                                 # each length turns a little more
        n = f"s{i + 1}"
        m.bone(n, (0 if i == 0 else 2.4, 0, 0), (0, 0, (26, -30, -34, 30, 34)[i]), prev)
        m.box(n, 0, -.8, -.15, 2.6, 1.6, .3, Mat("#8AE0B8", "cloth", trim="#FFFFFF"), key="silk")
        prev = n


@item("wind", "reed_whistle", "totem")
def _(m, b):
    for i, h in enumerate((7, 6, 5, 4)):
        m.box(b, -2.4 + i * 1.25, -h, -.55, 1.1, h, 1.1, Mat("#B8C87A", "wood"), key=f"p{h}")
        m.box(b, -2.15 + i * 1.25, -h - .1, -.3, .6, .3, .6, Mat(DARK), key="hole")
    m.box(b, -2.7, -2.8, -.8, 5.6, 1, 1.6, Mat("#4AA88A", "cloth"))


@item("wind", "squall_chime", "lantern")
def _(m, b):
    m.box(b, -.3, -.5, -.3, .6, 2, .6, Mat("#4AA88A", "cloth"))
    bell(m, b, "#A8E8D0", "#FFFFFF", 1.2, 1.1)
    m.box(b, -.2, 6.4, -.2, .4, 1.6, .4, Mat("#4AA88A", "cloth"))
    m.box(b, -1.2, 7.8, -.1, 2.4, 4, .3, Mat("#F4F8F0", trim="#4AA88A"), rot=(10, 0, 8), pivot=(0, 0, 0), fn=lambda f, x, y, w, h, c: rgb("#4AA88A") if (x - 2) ** 2 + (y - 3) ** 2 in (1, 2) else c)


@item("wind", "gale_fan", "totem")
def _(m, b):
    for i in range(7):
        a = (i - 3) * 20
        n = f"rib{i}"
        m.bone(n, (0, 0, i * .1 - .3), (0, 0, a), b)
        m.box(n, -.3, -9, -.2, .6, 9.6, .4, Mat("#6A4A2C", "wood"), key="rib")
        m.box(n, -1.6, -8.8, -.1, 3.2, 5.4, .25, Mat("#6AD0A0" if i % 2 else "#E8FFF4", "cloth", top="#E8C35A"), key=f"leaf{i % 2}")
    m.box(b, -.8, -.8, -.8, 1.6, 1.6, 1.6, Mat("#E8C35A", "gold"))
    m.box(b, -.3, .6, -.2, .6, 3.6, .4, Mat("#C23A3A", "cloth"))


@item("wind", "cyclone_scythe", "staff")
def _(m, b):
    staff(m, b, "#4A7A6A", rings="#E8F4EC")                            # Erigor's scythe
    for i in range(5):
        w = 5 - i * .7
        m.box(b, 0, -1.4, -.4, w, 2.8 - i * .45, .8, metal("#D8F0E8"), rot=(0, 0, 10 + i * 15), pivot=(sum((5 - k * .7) * math.cos(math.radians(10 + k * 15)) for k in range(i)) * .84, -17 + sum((5 - k * .7) * math.sin(math.radians(10 + k * 15)) for k in range(i)) * .84, 0), key=f"bl{i}")
    m.box(b, -1.4, -19, -1, 2.8, 4, 2, metal("#6A9A8A"))
    m.bone("spin_z", (0, -17, 0), (10, 0, 0), b)
    for a in range(8):
        m.box("spin_z", -1.4, -.2, 5, 2.8, .4, .4, glow("#BFFFE0"), rot=(0, a * 33, 0), pivot=(0, a * .3 - 1, 0), glow=True, key="gust")
