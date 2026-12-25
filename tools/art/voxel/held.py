"""The Holder items in the mage's hands: every gun, card, key, sword, doll and staff looks like its own menu picture
(tools/art/item_icons.py, which also gives the colours).

They hang on the player's own joints. `aim_r` and `aim_l` sit in the fists and are kept level by the game (HeldItems.java),
with the barrel along -z and the handle down; `fix_r` and `fix_l` move with the arm like a sword. The first flag names the hold.
"""

from __future__ import annotations

import math
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))

from conjure import edge, shards
from conjure_holder import FACES, carved
from conjure_lost import hoop
from item_icons import CARDS, GOLD, GUNS
from requip import worn
from voxkit import Mat, rgb, shift

INKY = rgb("#241A22")


def held(name, hold, *hands, fixed=False, left=False):
    m = worn(name)
    m.flags = [hold]
    if left:
        m.flags.append("left")
    kind = "fix" if fixed else "aim"
    m.bone(f"{kind}_r", (-1, 9.5, -.5), (0, 0, 0), "right_arm")
    if left:
        m.bone(f"{kind}_l", (1, 9.5, -.5), (0, 0, 0), "left_arm")
    return m


# ---------------------------------------------------------------- Guns

def wood(c):
    return Mat(c, "wood")


def steel(c):
    return Mat(c, "metal")


def grip(m, b, mat, cap):
    m.box(b, -.75, -.8, -1, 1.5, 5, 2.2, mat, rot=(-16, 0, 0), pivot=(0, 0, 0), key="grip")
    m.box(b, -.95, 3.6, -1.2, 1.9, 1, 2.6, cap, rot=(-16, 0, 0), pivot=(0, 0, 0), key="cap")
    m.box(b, -.25, 1.4, -3.4, .5, .5, 2.6, cap, key="guard")            # trigger guard
    m.box(b, -.25, -1, -3.4, .5, 2.6, .5, cap, key="guard2")


def pistol(m, b, metal, stock, light, drum, length=9):
    s, dark, l = steel(metal), steel("#%02x%02x%02x" % shift(metal, .62)), steel(light)
    grip(m, b, wood(stock), dark)
    m.box(b, -1, -3.4, -4, 2, 2.8, 5.4, s, key="frame")
    m.box(b, -.75, -3.2, -4 - length + 1, 1.5, 1.6, length - 1, s, key="barrel")
    m.box(b, -1, -3.5, -4 - length, 2, 2.1, 1.2, l, key="mouth")
    m.box(b, -.5, -2.9, -4 - length - .05, 1, .9, .3, Mat("#17131C"), key="bore")
    m.box(b, -.25, -4.1, -4 - length + .3, .5, .8, .8, l, key="sight")
    m.box(b, -.4, -4.6, .4, .8, 1.6, 1.2, dark, rot=(24, 0, 0), pivot=(0, 0, 0), key="hammer")
    if drum:
        m.box(b, -1.5, -3.6, -3.3, 3, 3, 3.2, l, key="drum", fn=lambda f, x, y, w, h, c: shift(c, .6) if f in ("left", "right", "top", "bottom") and (y if f in ("left", "right") else x) % 3 == 1 else c)
    else:
        m.box(b, -1.2, -1.6, -3.5, 2.4, .8, 4, l, key="rail")
    return -4 - length


def rifle(m, b, metal, stock, light, length=17):
    s, dark, w, l = steel(metal), steel("#%02x%02x%02x" % shift(metal, .62)), wood(stock), steel(light)
    m.box(b, -.75, -1, -1, 1.5, 4, 2, w, rot=(-24, 0, 0), pivot=(0, 0, 0), key="grip")
    m.box(b, -1, -3, .5, 2, 2.6, 5, w, rot=(-10, 0, 0), pivot=(0, 0, 0), key="wrist")
    m.box(b, -1.1, -2.2, 5, 2.2, 4.6, 4.5, w, rot=(-10, 0, 0), pivot=(0, 0, 0), key="butt")
    m.box(b, -1.2, -2.3, 9.3, 2.4, 4.8, .7, dark, rot=(-10, 0, 0), pivot=(0, 0, 0), key="plate")
    m.box(b, -1.1, -3.8, -5, 2.2, 3, 6, s, key="lock")
    m.box(b, -1, -2.2, -13, 2, 1.5, 8, w, key="fore")
    m.box(b, -.75, -3.7, -5 - length, 1.5, 1.5, length, s, key="barrel")
    m.box(b, -1, -4, -6 - length, 2, 2, 1.5, l, key="mouth")
    m.box(b, -.5, -3.4, -6.1 - length, 1, .9, .3, Mat("#17131C"), key="bore")
    m.box(b, -.25, -4.7, -5 - length, .5, .9, .8, l, key="sight")
    m.box(b, .9, -3, -.6, 1.4, .7, .8, l, key="bolt")
    m.box(b, -.25, 1, -3.6, .5, .5, 3, dark, key="guard")
    m.box(b, -.25, -1, -3.6, .5, 2.4, .5, dark, key="guard2")
    return -6 - length


def spark(m, b, pts, t, col):
    """A bolt of light through the points."""
    g = Mat(col, "glow")
    for (x0, y0, z0), (x1, y1, z1) in zip(pts, pts[1:]):
        dy, dz = y1 - y0, z1 - z0
        ln = math.hypot(dy, dz)
        m.box(b, -t / 2, -t / 2, -ln, t, t, ln + t / 2, g, rot=(math.degrees(math.atan2(dy, -dz)), 0, 0), pivot=(x0, y0, z0), glow=True)


def gun_marks(m, b, mark, kind, metal, stock, light, end):
    g, l = Mat(light, "glow"), steel(light)
    long = kind in ("long", "short")
    if mark == "flint":
        m.box(b, .9, -4.2, -2.4, .8, 1.4, 2.6, l)
        m.box(b, .9, -5.2, -1.2, .7, 1.4, .9, Mat("#6d6a72", "stone"))
    if mark == "bell":
        for i, r in enumerate((1.5, 2, 2.6)):
            m.box(b, -r, -2.4 - r, end - i * 1.2, 2 * r, 2 * r, 1.4, steel(metal))
        m.box(b, -2.8, -5.2, end - 3, 5.6, 5.6, .8, l)
        m.box(b, -1.8, -4.2, end - 3.1, 3.6, 3.6, .3, Mat("#17131C"))
    if mark in ("bolt", "bigbolt"):
        t = .9 if mark == "bigbolt" else .6
        for s in (-1, 1):
            spark(m, b, [(s * 1.25, -3.2, -1), (s * 1.25, -1.6, -3.4), (s * 1.25, -4.2, -4.8), (s * 1.25, -1.9, -7.4), (s * 1.25, -3.6, end + 1)], t, light)
        if mark == "bigbolt":
            for x, r in ((-1, -38), (1, 38)):
                m.box(b, -.4, -4.5, -.4, .8, 4.5, .8, g, rot=(18, 0, r), pivot=(x * .8, -3.4, end + 2), glow=True, key="horn")
            m.box(b, -1.25, -3.75, end + 1.6, 2.5, 2.6, 1, l)
    if mark == "embers":
        for z in range(3):
            m.box(b, -.85, -3.4, end + 2 + z * 1.6, 1.7, .5, .7, g, glow=True, key="slot")
        for x, y, z, ln, rx, rz in ((0, -3, end + .4, 4, -70, 0), (-.7, -3.3, end + .8, 3, -48, -24), (.7, -3.3, end + .8, 3, -48, 24), (0, -3.6, end + 2.4, 2.5, -24, 0)):
            m.box(b, -.6, -ln * .6, -.6, 1.2, ln * .6, 1.2, Mat("#E8501E", "glow"), rot=(rx, 0, rz), pivot=(x, y, z), glow=True, key=f"fl{ln}")
            m.box(b, -.35, -ln, -.35, .7, ln, .7, g, rot=(rx, 0, rz), pivot=(x, y, z), glow=True, key=f"fh{ln}")
    if mark == "ice":
        shards(m, b, [(x, -3.2, z, ln, 1.4, rx, rz) for x, z, ln, rx, rz in ((0, -5, 3.5, 30, 0), (.4, -8, 3, 40, 14), (-.5, end + 2, 2.6, 46, -16))], metal, light)
        for z, h in ((-6, 2), (-8.5, 3), (-11, 2)):
            m.box(b, -.4, -1.7, z, .8, h, .8, Mat(light, "ice"))
    if mark == "bands":
        for z in (-8, -13, -18):
            m.box(b, -1.25, -4, z, 2.5, 3.5, 1.2, l, key="band")
        m.box(b, -1.25, -1.2, 5.6, 2.5, 2.4, 2.4, l, rot=(-10, 0, 0), pivot=(0, 0, 0))
    if mark == "wings":
        for s in (-1, 1):
            for k in range(3):
                m.box(b, 0 if s > 0 else -.5, -6.5 + k, -.8, .5, 6.5 - k, 1.6, Mat(light, "feather"), rot=(-38 - k * 24, 0, s * 34), pivot=(s * 1.1, -3, -3 - k), key=f"fe{k}")
    if mark == "scope":
        d = steel("#2A2733")
        m.box(b, -.9, -6.4, -7, 1.8, 1.8, 7.5, d)
        for z in (-8, .2):
            m.box(b, -1.2, -6.7, z, 2.4, 2.4, 1.4, d, key="ring")
        m.box(b, -.8, -6.3, -8.2, 1.6, 1.6, .3, g, glow=True)
        m.box(b, -.8, -6.3, 1.5, 1.6, 1.6, .3, g, glow=True)
        for z in (-5.5, -1.5):
            m.box(b, -.4, -4.8, z, .8, 1.2, 1, d, key="foot")
    if mark == "star":
        for x, y, z, r in ((0, -6.6, -2, 1.9), (0, -5.6, end + 1.5, 1.4)):
            for a in (0, 90, 45, 135):
                q = r if a % 90 == 0 else r * .55
                m.box(b, -.35, -q, -.35, .7, 2 * q, .7, g, rot=(0, 0, a), pivot=(x, y, z), glow=True)
        for z in (-9, -13, -17):
            m.box(b, -.95, -3.2, z, 1.9, .7, .7, g, glow=True, key="dot")
    if mark == "lance":
        i = Mat(light, "ice")
        for k, (w, ln) in enumerate(((2.4, 3), (1.6, 3), (.8, 3))):
            m.box(b, -w / 2, -2.95 - w / 2, end - 2.6 * (k + 1), w, w, ln, i)
        for s in (-1, 1):
            shards(m, b, [(s * .9, -3, end + 1.5, 4.5, 1.6, -58, s * 40), (s * .9, -3.4, -6, 3.5, 1.4, -40, s * 34)], metal, light)
    if mark == "crown":
        r = Mat(stock, "gem")
        m.box(b, -1.6, -4.2, end - .6, 3.2, 2.8, 1.6, l)
        for a in range(5):
            x = (a - 2) * .8
            m.box(b, x - .35, -5.6 - (a % 2 == 0) * .8, end - .4, .7, 2.2, .8, steel(metal), key=f"pt{a % 2}")
        m.box(b, -.6, -3.8, end - .9, 1.2, .9, .4, r)
        for z in (-9, -14):
            m.box(b, -1.25, -4, z, 2.5, 3.5, 1, steel(metal), key="band")
        for s in (-1, 1):
            m.box(b, s * 1.15 - .2, -3, -3.4, .4, 1.6, 1.6, r, rot=(45, 0, 0), pivot=(0, 0, 0), key="ruby")


def gun(name):
    kind, metal, stock, light, mark = GUNS[name]

    def make():
        long, twin = kind in ("long", "short"), kind == "twin"
        m = held("gun_" + name, "rifle" if long else "pistol", left=twin)
        for i, b in enumerate(("aim_r", "aim_l") if twin else ("aim_r",)):
            if long:
                end = rifle(m, b, metal, stock, light, 13 if kind == "short" else 17)
            else:
                end = pistol(m, b, metal, stock, light, kind == "revolver" or mark == "revolver", 10 if twin or kind == "revolver" else 8)
            gun_marks(m, b, mark, kind, metal, stock, light, end)
            if name == "twin_vipers":                          # a snake's head round each mouth: eyes and fangs
                for s in (-1, 1):
                    m.box(b, s * 1.05 - .3, -3.6, end + .6, .6, .8, 1, Mat("#FFE14A", "glow"), glow=True, key="eye")
                    m.box(b, s * .7 - .2, -1.5, end - .1, .4, 1.6, .5, Mat("#FFFFFF"), key="fang")
                m.box(b, -1.3, -4, end - .4, 2.6, 1, 3, Mat(metal, "scale"))
            if name == "twin_hunter":
                m.box(b, -1.1, .6, -1.2, 2.2, 1, 2.6, Mat("#d6c27a", "bandage"), rot=(-16, 0, 0), pivot=(0, 0, 0), key="wrap")
                m.box(b, -.4, -2, end + 1, .8, 2.6, 4, steel("#c8ccd4"), key="bayonet")
        return m
    return make


# ---------------------------------------------------------------- Cards: the picture in the fingers, two more fanned behind it

def one(m, b, name, field, sign, rows, w=7, h=10.5, behind=False):
    paper, col, ink = rgb("#F3E6C4"), rgb(field), rgb(sign)

    def fn(face, x, y, tw, th, c):
        if face not in ("front", "back"):
            return rgb("#E8D8B0")
        if x in (0, tw - 1) or y in (0, th - 1):
            return INKY
        if x in (1, tw - 2) or y in (1, th - 2):
            return paper
        base = shift(col, 1.08 - .3 * y / th)
        if behind:
            return ink if (x + y) % 4 == 0 and (x - y) % 4 == 0 else base
        if (x, y) in ((3, 3), (tw - 4, 3), (3, th - 4), (tw - 4, th - 4)):
            return ink
        i, j = x - (tw - 9) // 2, y - (th - 9) // 2
        if face == "back":
            i = 8 - i
        if 0 <= i < 9 and 0 <= j < 9 and rows[j][i] != ".":
            return ink if rows[j][i] == "#" else tuple((p + q) // 2 for p, q in zip(ink, col))
        return base
    return dict(mat=Mat("#F3E6C4"), fn=fn, w=w, h=h)


def card(name):
    def make():
        m = held("card_" + name, "card")
        field, sign, rows = CARDS[name]
        for i, (a, z) in enumerate(((0, -.5), (-22, .1), (22, .7))):
            c = one(m, "aim_r", name, field, sign, rows, behind=i > 0)
            m.box("aim_r", -c["w"] / 2, -c["h"] - .5, -.25, c["w"], c["h"], .5, c["mat"], fn=c["fn"], rot=(0, 0, a), pivot=(0, 1, z - 1.6), glow=i == 0, key=f"c{min(i, 1)}")
        return m
    return make


# ---------------------------------------------------------------- Celestial keys: a gate key as long as a dagger, its sign on the bow

ZODIAC = {  # colour of the enamel, and the sign: 9 by 9
    "leo": ("#E07A1F", ["..###....", ".#...#...", ".#...#...", "..#..#...", ".##.#....", "#..##....", "#..#...#.", ".##.#..#.", ".....##.."]),
    "aries": ("#E88FB0", [".##...##.", "#..#.#..#", "#..#.#..#", "...#.#...", "...#.#...", "....#....", "....#....", "....#....", "....#...."]),
    "aquarius": ("#2F78C4", [".........", ".#...#...", "#.#.#.#.#", "...#...#.", ".........", ".#...#...", "#.#.#.#.#", "...#...#.", "........."]),
    "taurus": ("#5A3A2A", ["#.......#", ".#.....#.", "..#####..", "..#...#..", ".#.....#.", ".#.....#.", ".#.....#.", "..#...#..", "...###..."]),
    "cancer": ("#B8323A", [".........", "..#####..", ".##.....#", "#..#.....", ".##...##.", ".....#..#", "#.....##.", "..#####..", "........."]),
    "virgo": ("#8A6AC0", ["#.#.#....", "##.#.#...", "#..#..##.", "#..#..#.#", "#..#..#.#", "#..#..##.", "#..#..#..", "......##.", ".....#..#"]),
    "libra": ("#2FA08A", [".........", "...###...", "..#...#..", "..#...#..", "...#.#...", "####.####", ".........", "#########", "........."]),
    "scorpio": ("#A8481E", ["#.#.#....", "##.#.#...", "#..#..#..", "#..#..#..", "#..#..#..", "#..#..#.#", "#..#..###", ".......##", "......###"]),
    "sagittarius": ("#4E9A3A", ["...######", ".......##", "......#.#", ".#...#..#", "..#.#...#", "...#.....", "..#.#....", ".#...#...", "#........"]),
    "capricorn": ("#3A3F5A", ["#..#.....", ".##.#....", ".#...#...", ".#...#...", ".#...###.", ".#...#..#", ".....#..#", "....#.##.", "..##....."]),
    "gemini": ("#4B8FE2", ["#.......#", ".#######.", "..#...#..", "..#...#..", "..#...#..", "..#...#..", "..#...#..", ".#######.", "#.......#"]),
    "pisces": ("#5A5AD0", ["#.......#", ".#.....#.", "..#...#..", "..#...#..", "#########", "..#...#..", "..#...#..", ".#.....#.", "#.......#"]),
    "ophiuchus": ("#6A3A9A", ["#...#...#", "#...#...#", "#...#...#", "#...##..#", ".#.###.#.", "..##.##..", "...#.....", "..#......", "........."]),
}
STARS = {  # enamel, then the stars and the lines between them on a 9 by 9 field
    "canis_minor": ("#D98A3A", [(1, 6), (7, 2)], [(0, 1)]),
    "lyra": ("#C05A8A", [(4, 0), (2, 3), (5, 3), (3, 8), (6, 8)], [(0, 1), (0, 2), (1, 3), (2, 4), (3, 4)]),
    "horologium": ("#7A5230", [(1, 0), (4, 2), (7, 4), (5, 8)], [(0, 1), (1, 2), (2, 3)]),
    "crux": ("#4A6AA0", [(4, 0), (4, 8), (0, 4), (8, 3)], [(0, 1), (2, 3)]),
    "pyxis": ("#C0483A", [(1, 1), (4, 4), (7, 8)], [(0, 1), (1, 2)]),
    "caelum": ("#5A7A7A", [(2, 0), (3, 4), (6, 8)], [(0, 1), (1, 2)]),
    "corvus": ("#2E2A3E", [(1, 1), (7, 2), (6, 7), (2, 6)], [(0, 1), (1, 2), (2, 3), (3, 0)]),
    "lepus": ("#E8C8D0", [(1, 0), (2, 4), (6, 4), (7, 0), (4, 8)], [(0, 1), (1, 2), (2, 3), (1, 4), (2, 4)]),
    "delphinus": ("#3A8AD8", [(0, 8), (3, 5), (5, 2), (8, 1), (6, 5)], [(0, 1), (1, 2), (2, 3), (3, 4), (4, 1)]),
    "columba": ("#8FA8C8", [(0, 2), (4, 4), (8, 1), (4, 8)], [(0, 1), (1, 2), (1, 3)]),
    "grus": ("#C8404A", [(1, 0), (3, 3), (4, 5), (8, 4), (5, 8), (0, 6)], [(0, 1), (1, 2), (2, 3), (2, 4), (2, 5)]),
    "lacerta": ("#5AA040", [(1, 0), (3, 2), (1, 4), (4, 5), (6, 8)], [(0, 1), (1, 2), (2, 3), (3, 4)]),
    "tucana": ("#E0902A", [(0, 3), (4, 1), (8, 3), (6, 7), (2, 7)], [(0, 1), (1, 2), (2, 3), (3, 4), (4, 0)]),
    "sculptor": ("#8A8478", [(0, 6), (3, 7), (7, 5), (6, 1)], [(0, 1), (1, 2), (2, 3)]),
    "fornax": ("#C85A20", [(0, 2), (4, 6), (8, 5)], [(0, 1), (1, 2)]),
    "sagitta": ("#7A8A40", [(0, 2), (0, 6), (3, 4), (8, 4)], [(0, 2), (1, 2), (2, 3)]),
    "triangulum": ("#4AB0B0", [(1, 7), (7, 8), (5, 0)], [(0, 1), (1, 2), (2, 0)]),
    "apus": ("#D05AA0", [(0, 1), (3, 5), (6, 5), (8, 8)], [(0, 1), (1, 2), (2, 3)]),
    "norma": ("#A07A30", [(1, 1), (1, 7), (7, 7)], [(0, 1), (1, 2)]),
    "cygnus": ("#5AA8E0", [(4, 0), (4, 4), (4, 8), (0, 3), (8, 3)], [(0, 2), (3, 1), (1, 4)]),
    "draco": ("#2E8A4A", [(1, 1), (3, 0), (3, 3), (1, 5), (5, 6), (8, 3), (8, 8)], [(0, 1), (1, 2), (2, 0), (2, 3), (3, 4), (4, 5), (5, 6)]),
    "pegasus": ("#9A8AE0", [(1, 1), (6, 1), (6, 6), (1, 6), (8, 8)], [(0, 1), (1, 2), (2, 3), (3, 0), (2, 4)]),
    "orion": ("#A04030", [(1, 0), (7, 1), (3, 4), (4, 4), (5, 4), (1, 8), (7, 8)], [(0, 2), (1, 4), (2, 4), (2, 5), (4, 6)]),
    "perseus": ("#B08A2A", [(4, 0), (4, 4), (0, 6), (7, 8)], [(0, 1), (1, 2), (1, 3)]),
    "cassiopeia": ("#8A3AB0", [(0, 2), (2, 7), (4, 3), (6, 7), (8, 1)], [(0, 1), (1, 2), (2, 3), (3, 4)]),
    "andromeda": ("#B0A0E0", [(0, 0), (3, 3), (5, 5), (8, 8), (6, 1), (2, 7)], [(0, 1), (1, 2), (2, 3), (1, 4), (1, 5)]),
    "phoenix": ("#E8541E", [(4, 1), (0, 4), (4, 6), (8, 4)], [(0, 1), (1, 2), (2, 3), (3, 0)]),
    "ursa_minor": ("#5A80B0", [(0, 0), (2, 2), (3, 4), (5, 5), (4, 8), (8, 7), (8, 4)], [(0, 1), (1, 2), (2, 3), (3, 4), (4, 5), (5, 6), (6, 3)]),
    "hydra": ("#2A7A6A", [(8, 0), (6, 1), (5, 4), (2, 4), (1, 7), (5, 8)], [(0, 1), (1, 2), (2, 3), (3, 4), (4, 5)]),
}


def constellation(stars, lines):
    rows = [["."] * 9 for _ in range(9)]
    for a, b in lines:
        (x0, y0), (x1, y1) = stars[a], stars[b]
        n = max(abs(x1 - x0), abs(y1 - y0), 1)
        for k in range(n + 1):
            rows[round(y0 + (y1 - y0) * k / n)][round(x0 + (x1 - x0) * k / n)] = "+"
    for x, y in stars:
        rows[y][x] = "#"
    return ["".join(r) for r in rows]


def key(name):
    gold = name in ZODIAC
    enamel, rows = ZODIAC[name] if gold else (STARS[name][0], constellation(*STARS[name][1:]))

    def make():
        m = held("key_" + name, "key")
        b = "key"                                                          # pinched at the end of the bow, so its sign shows
        m.bone(b, (0, 0, -7), (0, 0, 0), "aim_r")
        base = "#F2BE3A" if name in GOLD else "#C8D2E2"
        a, dark = Mat(base, "gold" if gold else "metal"), Mat("#C8861E" if gold else "#8492AC", "metal")

        def sign(face, x, y, w, h, c):
            if face not in ("right", "left"):
                return c
            if (x in (0, w - 1)) or (y in (0, h - 1)):
                return shift(base, 1.1)
            i, j = x - (w - 9) // 2, y - (h - 9) // 2
            if face == "left":
                i = 8 - i
            if 0 <= i < 9 and 0 <= j < 9 and rows[j][i] != ".":
                return rgb("#FFF8DC") if rows[j][i] == "#" else shift(enamel, 1.5)
            return rgb(enamel)
        m.box(b, -.75, -4, 1.4, 1.5, 6.5, 6.5, a, fn=sign)                 # the bow, its enamel on both sides
        for y in (-4.7, 2.2):
            m.box(b, -.95, y, 2.6, 1.9, 1, 4, a, key="rim")
        m.box(b, -.95, -2.8, 7.6, 1.9, 4, 1, a)
        m.box(b, -1.2, -2, -.2, 2.4, 2.4, 1.6, dark)
        m.box(b, -.6, -1.4, -11, 1.2, 1.2, 11, a)                          # the shaft
        for z in (-3, -7.6):
            m.box(b, -.9, -1.7, z, 1.8, 1.8, .9, dark, key="band")
        n = sum(ord(c) for c in name)
        if gold:                                                           # broad wards, each key cut its own way
            for i in range(4):
                h = 2 + (n >> i & 1) * 1.5
                m.box(b, -.5, -.3, -11 + i * 1.2, 1, h, .9, a)
            m.box(b, -.9, -1.7, -11.6, 1.8, 1.8, 1, dark)
            for s in (-1, 1):
                m.box(b, -.45, -3, -.6, .9, 3, 1.2, a, rot=(s * 48 + (0 if s > 0 else 180), 0, 0), pivot=(0, -.8, 1), key="wing")
        else:
            for i in range(3):
                if i != n % 3 or n % 2:
                    m.box(b, -.4, -.3, -10.8 + i * 1.4, .8, 2.2 + (n + i) % 2, 1, a)
        if name == "ophiuchus":
            m.box(b, -.9, -2.4, -5.6, 1.8, .7, 1.4, Mat("#5CC06A", "scale"))
        return m
    return make


# ---------------------------------------------------------------- Gravity swords

def sword(name):
    def make():
        m = held("gear_gravity_sword_" + name, "blade", fixed=True)
        b = "sw"
        m.bone(b, (0, 0, 0), (72, 0, 0), "fix_r")
        gold, bind = Mat("#C9A04A", "gold"), Mat("#EDE6DA", "bandage")
        purple = Mat("#C9A2FF", "glow")

        def hilt(wrap, guard, w=6):
            m.box(b, -.75, -1.5, -.75, 1.5, 5.5, 1.5, wrap)
            m.box(b, -1, 3.8, -1, 2, 1.2, 2, guard)
            m.box(b, -w / 2, -2.6, -1.1, w, 1.2, 2.2, guard)
        if name == "weighted_practice_blade":
            hilt(Mat("#5A3420", "leather"), Mat("#8A5A30", "wood"))
            edge(m, Mat("#C8A26A", "wood"), 2.5, 19, 1, -2.6, bone=b)
            for y in (-8, -14):                                 # iron weights strapped to the wood
                m.box(b, -2.2, y - 1.6, -1.5, 4.4, 3.2, 3, Mat("#7D8088", "metal"), key="weight")
                m.box(b, -2.4, y - .3, -1.7, 4.8, .7, 3.4, Mat("#3A2A22", "leather"), key="strap")
        elif name == "stone_weighted_scabbard":
            hilt(bind, Mat("#6E7484", "metal"))
            m.box(b, -1.5, -24, -1, 3, 21.4, 2, Mat("#4A4660", "leather"))
            for i, y in enumerate((-6, -12, -18, -23.6)):
                m.box(b, -1.8, y, -1.3, 3.6, 1, 2.6, Mat("#8D93A2", "metal"), key="band")
                if i < 3:
                    m.box(b, -2.6 + i % 2 * 2.4, y - 4, -2, 2.8, 2.8, 4, Mat("#8A8790", "rock"), key="stone")
        elif name == "lodestone_sword":
            hilt(Mat("#3A2A3A", "leather"), Mat("#C23A3A", "metal"), 5)
            for s in (-1, 1):                                   # the guard is a magnet
                m.box(b, s * 3.2 - 1, -5, -1.1, 2, 3, 2.2, Mat("#C23A3A", "metal"), key="arm")
                m.box(b, s * 3.2 - 1.05, -6.4, -1.15, 2.1, 1.5, 2.3, Mat("#E8EEF8", "metal"), key="pole")
            edge(m, Mat("#59606E", "metal"), 3, 22, 1, -2.6, bone=b, line="#A9B2C2")
            for i, (x, y, z) in enumerate(((2.6, -12, 1), (-2.8, -16, -1), (2.2, -20, -1.4))):
                m.box(b, -.6, -.6, -.6, 1.2, 1.2, 1.2, Mat("#7D8088", "metal"), rot=(i * 30, i * 50, 20), pivot=(x, y, z), key="bit")
        elif name == "sealed_gravity_blade":
            hilt(Mat("#4A3490", "bandage"), gold)
            edge(m, Mat("#8A6AD8", "metal"), 3, 23, 1, -2.6, bone=b, line="#D8C2FF")

            def seal(f, x, y, w, h, c):                         # paper seals, written on
                return rgb("#6A2A8A") if f in ("front", "back") and 2 < y < h - 2 and (x + y // 2) % 3 == 1 and 0 < x < w - 1 else c
            for y, r in ((-9, 12), (-15, -14), (-20.5, 10)):
                m.box(b, -1.2, -2.5, -.9, 2.4, 4.6, 1.8, Mat("#F6EBCB"), fn=seal, rot=(0, 0, r), pivot=(0, y, 0), key="seal")
            m.box(b, -.9, -3.2, -1.3, 1.8, 1.8, 2.6, purple, glow=True)
        else:                                                   # Archenemy, never drawn from its white-bound scabbard
            hilt(bind, gold, 7)
            m.box(b, -1.6, -27, -1.1, 3.2, 24.4, 2.2, Mat("#4A3490", "metal"))
            for y in (-26.6, -17, -5):
                m.box(b, -1.9, y, -1.4, 3.8, 1.4, 2.8, gold, key="band")
            m.box(b, -1.75, -15, -1.25, 3.5, 7, 2.5, bind)
            m.box(b, -1.4, -28.2, -.9, 2.8, 1.4, 1.8, gold)
            for s in (-1, 1):
                m.box(b, -.3, 0, -.3, .6, 6, .6, Mat("#C23A4A", "cloth"), rot=(0, 0, s * 24), pivot=(0, 4.6, 0), key="cord")
            m.box(b, -2.5, -28.6, -2, 5, 25, 4, purple, glow=True, key="au", fn=lambda f, x, yy, w, h, c: c if (x * 3 + yy * 5) % 23 == 0 and f not in ("top", "bottom") else None)
        return m
    return make


# ---------------------------------------------------------------- Seith's totems and dolls

SOUL = "#5CF5A8"


def head(m, b, i, s=1.0, y=0, tag=""):
    """One carved head standing on y."""
    wood_, paint, *_ = FACES[i % 5]
    m.box(b, -2, y - 5, -2, 4, 5, 4, Mat(wood_, "wood"), key=f"hd{i}{tag}", fn=small_face(FACES[i % 5]))
    m.box(b, -2.4, y - 5.8, -2.4, 4.8, 1, 4.8, Mat(paint, "wood"), key=f"br{i}{tag}")


def small_face(kind):
    _, paint, eyes, mouth = kind

    def fn(face, x, y, w, h, c):
        if face != "front":
            return rgb(paint) if y == h - 2 and face != "top" and face != "bottom" else c
        u = min(x, w - 1 - x)
        if 3 <= y <= 5 and u in (1, 2):
            return rgb(SOUL) if y == 4 or eyes in ("round", "wide") and y == 3 else rgb("#23140C") if y == 5 and eyes != "slant" or y == 3 else c
        if y == 7 and u >= 1 or y == 8 and u >= 2 and mouth != "oh":
            return rgb("#FFF6DC") if mouth == "teeth" and x % 2 and y == 7 else rgb("#23140C")
        return c
    return fn


def seith(name):
    def make():
        m = held("gear_seith_magic_" + name, "totem", left=name == "carved_soul_spools")
        b = "aim_r"
        w, g = Mat("#9C6B3C", "wood"), Mat(SOUL, "glow")
        if name == "threaded_wood_totem":
            m.box(b, -1, -1, -1, 2, 4.5, 2, w)
            head(m, b, 0, y=-1)
            head(m, b, 2, y=-6.8)
            for i, y in enumerate((-2, -4.4, -7.6, -10)):         # red thread wound round it
                m.box(b, -2.3, y, -2.3, 4.6, .5, 4.6, Mat("#D23F4E", "cloth"), .1, rot=(0, 0, (-1) ** i * 9), pivot=(0, 0, 0), key="thread")
            m.box(b, 2, -4, -.25, .5, 6, .5, Mat("#D23F4E", "cloth"), rot=(0, 0, -18), pivot=(0, 0, 0))
        elif name == "carved_soul_spools":
            for q, col in (("aim_r", "#5AD08A"), ("aim_l", "#B06AE0")):
                m.box(q, -.6, -7, -.6, 1.2, 10, 1.2, w, key="pin")
                for y in (-7, -1.6):
                    m.box(q, -2.4, y, -2.4, 4.8, 1.2, 4.8, w, key="flange")
                m.box(q, -1.9, -5.8, -1.9, 3.8, 4.2, 3.8, Mat(col, "bandage"), key=col, fn=lambda f, x, y, tw, h, c, col=col: shift(col, .7) if y % 3 == 2 and f not in ("top", "bottom") else c)
                m.box(q, -.2, -3, -2.4, .4, 8, .4, Mat(col, "glow"), rot=(12, 0, 14), pivot=(1.6, 0, 0), glow=True, key="line" + col)
        elif name == "masked_orbit_totems":
            m.box(b, -.7, -3, -.7, 1.4, 7, 1.4, w)

            def mask(f, x, y, tw, h, c):
                if f != "front":
                    return c
                u = min(x, tw - 1 - x)
                return rgb("#7A2FA0") if 4 <= y <= 6 and 2 <= u <= 3 else rgb("#C03A4A") if y == h - 4 and u > 2 else c
            m.box(b, -2.5, -9.5, -1.4, 5, 6.5, 1.6, Mat("#EFE6D2"), fn=mask)
            m.box(b, -1.5, -3, -1.2, 3, 1, 1.2, Mat("#EFE6D2"))
            m.bone("spin_o", (0, -6, 0), (14, 0, 0), b)
            for q in range(3):
                a = math.radians(q * 120)
                n = f"spin_o{q}x"
                m.bone(n, (math.sin(a) * 6, 1, math.cos(a) * 6), (0, q * 120 + 180, 0), "spin_o")
                m.box(n, -1, -2, -1, 2, 3.4, 2, w, key="tot", fn=lambda f, x, y, tw, h, c: rgb(SOUL) if f == "front" and y in (2, 3) and x in (0, tw - 1) else c)
            for q in range(18):
                m.box("spin_o", -1.1, -.2, 5.8, 2.2, .4, .4, g, rot=(0, q * 20, 0), pivot=(0, 1, 0), glow=True, key="orb")
        elif name == "soul_totem_ring":
            m.bone("rg", (0, -4.2, 0), (0, 0, 0), b)
            hoop(m, "rg", 3.8, 1.4, 1.4, Mat("#D8B04A", "gold"), 12)
            m.box(b, -.8, -1, -.8, 1.6, 4, 1.6, Mat("#8A6A24", "gold"))
            head(m, b, 4, y=-8.4)
            m.box(b, -1, -5.2, -1, 2, 2, 2, g, glow=True, rot=(45, 0, 45), pivot=(0, 0, 0))
        else:                                                    # Bickslow's five babies: one on the hand, four about his shoulders
            m.box(b, -1, -1, -1, 2, 4, 2, w)
            head(m, b, 3, y=-1)
            for q, (x, y, z) in enumerate(((-10, 0, 3), (10, 0, 3), (-8, -9, 4), (8, -9, 4))):
                n = f"bob{q}"
                m.bone(n, (x, y, z), (0, 0, (-1) ** q * 8), "body")
                i = (0, 1, 2, 4)[q]
                head(m, n, i, y=2)
                m.box(n, -2.8, -4.4, -2.8, 5.6, 7, 5.6, g, glow=True, key="soul", fn=lambda f, x, yy, tw, h, c: c if (x * 5 + yy * 3) % 13 == 0 and f not in ("top", "bottom") else None)
        return m
    return make


# ---------------------------------------------------------------- Edolas staves

def pole(m, b, col, top=-18, foot=14, pattern="wood"):
    m.box(b, -.75, top, -.75, 1.5, foot - top, 1.5, Mat(col, pattern), key="pole" + col)


def gem(m, b, x, y, col, r=1.6, z=0):
    m.box(b, -r, -r, -r, 2 * r, 2 * r, 2 * r, Mat(col, "gem"), rot=(45, 0, 45), pivot=(x, y, z), glow=True, key=f"gm{col}{r}")


def staff(name):
    def make():
        m = held("gear_edolas_staves_" + name, "staff")
        b = "aim_r"
        gold = Mat("#C9A04A", "gold")
        if name == "lacrima_reed_staff":
            pole(m, b, "#7FA05A")
            for y in (-13, -7, 5, 10):
                m.box(b, -1.05, y, -1.05, 2.1, .8, 2.1, Mat("#B8D88A", "wood"), key="node")
            for y, r, t in ((-9, 52, 0), (-13, -48, 180), (6, 56, 90)):
                m.box(b, -.6, -5, -.2, 1.2, 5, .4, Mat("#9CC46A", "feather"), rot=(0, t, r), pivot=(0, y, 0), key="leaf")
            for q in range(4):
                m.box(b, -.4, -4.5, -.4, .8, 4.5, .8, Mat("#7FA05A", "wood"), rot=(0, q * 90, 24), pivot=(0, -17.5, 0), key="claw")
            gem(m, b, 0, -21.5, "#5AC8E8", 1.8)
        elif name == "lacrima_fork_staff":
            pole(m, b, "#8A5A30")
            for s in (-1, 1):
                m.box(b, -.75, -6, -.75, 1.5, 6, 1.5, Mat("#8A5A30", "wood"), rot=(0, 0, s * 42), pivot=(0, -17, 0), key="fork")
                m.box(b, -.65, -5, -.65, 1.3, 5, 1.3, Mat("#8A5A30", "wood"), rot=(0, 0, s * -8), pivot=(s * 4, -21.2, 0), key="fork2")
            m.box(b, -1.1, -18, -1.1, 2.2, 3, 2.2, Mat("#D8C08A", "bandage"))
            gem(m, b, 0, -22, "#F0A03A", 1.9)
        elif name == "illusion_lacrima_staff":
            pole(m, b, "#5A4A80")
            m.bone("cr", (0, -22, 0), (0, 0, 40), b)
            hoop(m, "cr", 4.6, 1.8, 1.2, Mat("#C89AF0", "metal"), 14, gap=(0, 1, 2, 13))
            gem(m, b, 0, -22, "#E86AD8", 1.6)
            for y in (-17.5, -3, 9):
                m.box(b, -1.1, y, -1.1, 2.2, 1, 2.2, gold, key="ring")
            m.bone("spin_i", (0, -20, 0), (12, 0, 0), b)
            for q in range(4):                                   # copies of its own gem that are not there
                gem2 = Mat("#C89AF0", "glow")
                a = math.radians(q * 90)
                m.box("spin_i", -.5, -.5, -.5, 1, 1, 1, gem2, rot=(45, q * 90, 45), pivot=(math.sin(a) * 7, q % 2 * 3 - 1.5, math.cos(a) * 7), glow=True, key="ghost")
        elif name == "layered_circle_staves":
            pole(m, b, "#6A4A2C")
            gem(m, b, 0, -20, "#5AC8E8", 1.5)
            for i, (col, r) in enumerate((("#5AC8E8", 6), ("#F0C84A", 4.8), ("#E86A6A", 3.6))):
                n = f"spin_c{i}"
                m.bone(n, (0, -20 + i * 3, 0), (10, 0, 0), b)
                for q in range(16):
                    m.box(n, -r * .2, -.25, r - .35, r * .4, .5, .7, Mat(col, "glow"), rot=(0, q * 22.5, 0), pivot=(0, 0, 0), glow=True, key=f"ci{i}")
            back(m, [("#3F4A6A", "#F0C84A", 24)])
        else:
            pole(m, b, "#8A6A24")
            m.bone("h0", (0, -21.5, 0), (0, 0, 0), b)
            hoop(m, "h0", 3.4, 1.2, 1.2, gold, 12)
            gem(m, b, 0, -21.5, "#5AC8E8", 1.5)
            for y in (-17.5, -4, 9):
                m.box(b, -1.1, y, -1.1, 2.2, 1.1, 2.2, gold, key="ring")
            back(m, [("#5A3A22", "#E85A4A", -36), ("#3F4A6A", "#F0C84A", -13), ("#3F4A6A", "#B06AE0", 13), ("#5A3A22", "#5AD08A", 36)])
            m.box("body", -4, 1.5, -2, 8, 1.4, 4, Mat("#2F6AB0", "cloth"), .45, rot=(0, 0, 0), pivot=(0, 0, 0))
        return m
    return make


def back(m, staves):
    for q, (col, stone, a) in enumerate(staves):
        n = f"bk{q}"
        m.bone(n, (0, 7, 3 + q % 2 * 1.1), (0, 0, a), "body")
        m.box(n, -.5, -15, -.5, 1, 26, 1, Mat(col, "wood"), key="bp" + col)
        m.box(n, -.9, -15.4, -.9, 1.8, 1, 1.8, Mat("#C9A04A", "gold"), key="bc")
        gem(m, n, 0, -17, stone, 1.2)


ALL = ([gun(n) for n in GUNS] + [card(n) for n in CARDS] + [key(n) for n in [*ZODIAC, *STARS]]
       + [sword(n) for n in ("weighted_practice_blade", "stone_weighted_scabbard", "lodestone_sword", "sealed_gravity_blade", "archenemy")]
       + [seith(n) for n in ("threaded_wood_totem", "carved_soul_spools", "masked_orbit_totems", "soul_totem_ring", "soul_dolls")]
       + [staff(n) for n in ("lacrima_reed_staff", "lacrima_fork_staff", "illusion_lacrima_staff", "layered_circle_staves", "five_magic_staves")])
