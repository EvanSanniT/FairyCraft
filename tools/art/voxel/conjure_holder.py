"""What Holder mages call up: Seith's dolls, Cana's pictured cards, Kagura's sheathed sword and the weight it brings,
Mystogan's staves. Same conventions as conjure_lost.py.

A model with bones named kind0, kind1, ... holds several things: the game shows one of them for each copy it draws.
"""

from __future__ import annotations

import math

from conjure import edge, shards
from conjure_lost import ball, hoop, thing
from voxkit import Mat, rgb


# ---------------------------------------------------------------- Seith Magic

FACES = [  # wood, paint, eyes, mouth
    ("#B07A42", "#3FBF6A", "round", "grin"), ("#8E5A34", "#E0533D", "slant", "teeth"), ("#C99556", "#4B8FE2", "sleepy", "oh"),
    ("#9C6B3C", "#F2C14E", "wide", "tongue"), ("#7C4E30", "#A86BE0", "slant", "grin")]


def carved(kind, paint):
    """The carved face of a doll, painted on the front: 16 x 20 texels."""
    _, _, eyes, mouth = kind
    dark, white, col = rgb("#23140C"), rgb("#FFF6DC"), rgb(paint)

    def fn(face, x, y, w, h, c):
        if face != "front":
            return col if y in (h - 3, h - 4) and face in ("left", "right", "back") else c
        u, v = (x - w // 2) if x >= w // 2 else (w // 2 - 1 - x), y      # mirrored: 0 is the middle
        if v < 3:
            return col if (u + v) % 3 else c
        if 4 <= v <= 8:
            shape = {"round": 1.0, "wide": 1.0, "slant": 1.0, "sleepy": 1.0}[eyes]
            cx, cy = 4, 6
            r = math.hypot(u - cx, (v - cy) * shape)
            if eyes == "slant" and v < 4 + (6 - u) * .6:
                return dark if v >= 3 + (6 - u) * .6 else c
            if eyes == "sleepy" and v < 6:
                return col if r < 3 else c
            if r < 1.2:
                return dark if eyes != "wide" else rgb("#5CF0A0")
            if r < 2.6:
                return white
            if r < 3.4:
                return dark
        if u == 0 and 8 <= v <= 11 or u == 1 and v == 11:
            return dark
        if 13 <= v <= 17:
            if mouth == "oh":
                r = math.hypot(u, v - 15)
                return rgb("#5A1E1E") if r < 2 else dark if r < 3 else c
            if u <= 6:
                if v in (13, 17) or u == 6:
                    return dark
                if mouth == "tongue" and u < 2 and v > 14:
                    return rgb("#E86A7A")
                return white if mouth == "teeth" and u % 2 == 0 or mouth != "teeth" and v < 15 else rgb("#5A1E1E")
        if v >= h - 2:
            return col
        return c
    return fn


def doll(m, bone, i, y=0):
    wood, paint, *_ = FACES[i % 5]
    a, p, g = Mat(wood, "wood"), Mat(paint, "wood"), Mat("#6CF5B4", "glow")
    m.box(bone, -4, y - 5, -4, 8, 10, 8, a, key=f"head{i}", fn=carved(FACES[i % 5], paint))
    m.box(bone, -4.6, y - 6, -4.6, 9.2, 1.5, 9.2, p, key=f"brim{i}")
    if i % 5 == 0:
        m.box(bone, -2, y - 9, -2, 4, 3, 4, p, key="top0")
    elif i % 5 == 1:
        for s in (-1, 1):
            m.box(bone, -1, -5, -1, 2, 5, 2, p, rot=(0, 0, s * 28), pivot=(s * 3, y - 5.5, 0), key="horn")
    elif i % 5 == 2:
        for k in (-1, 0, 1):
            m.box(bone, -.8, -4.5, -.6, 1.6, 4.5, 1.2, p, rot=(0, 0, k * 26), pivot=(k * 1.5, y - 5.5, 0), key="tuft")
    elif i % 5 == 3:
        m.box(bone, -3, y - 8, -3, 6, 2, 6, p, key="top3")
        m.box(bone, -1.5, y - 10, -1.5, 3, 2, 3, p, key="top3b")
    else:
        m.box(bone, -.8, y - 10.5, -3.5, 1.6, 5, 7, p, key="crest")
    for s in (-1, 1):       # stubby wings
        m.box(bone, 0 if s > 0 else -4, -1.5, -.6, 4, 4, 1.2, p, rot=(0, 0, s * -22), pivot=(s * 4, y, 0), key=f"wing{i}")
    m.box(bone, -5.2, y - 7, -5.2, 10.4, 13.5, 10.4, g, glow=True, key="soul", fn=lambda f, x, yy, w, h, c: c if (x * 5 + yy * 3) % 13 == 0 and f not in ("top", "bottom") else None)


def seith_doll():
    m = thing("seith_doll", scale=.82)
    for i in range(5):
        m.bone(f"kind{i}", (0, 0, 0))
        doll(m, f"kind{i}", i)
    return m


def seith_totem():
    """The five of them stood on each other."""
    m = thing("seith_totem", "feet", scale=.72)
    for i in range(5):
        m.bone(f"tier{i}", (0, 19 - i * 11, 0), (0, (i % 3 - 1) * 9, 0), "root")
        doll(m, f"tier{i}", i)
    return m


# ---------------------------------------------------------------- Card Magic

def heart(x, y):
    x, y = abs(x) * 1.25, -y * 1.25 + .15
    return (x * x + y * y - .5) ** 3 - x * x * y ** 3 * 1.6 < 0


def picture(name):
    """What is on a card: x and y run from -1 to 1 across the picture. Returns a colour or None (paper)."""
    c = {k: rgb(v) for k, v in dict(red="#D8342E", ink="#2A2030", gold="#F2B53A", sky="#4E9BE8", sea="#2F6FC4", foam="#D8F2FF", moon="#F6EEC2", night="#2C2F66",
                                    pink="#F08CA8", skin="#F2C9A0", green="#3FA463", grey="#A9B4C4", white="#FFFFFF", violet="#7A4AC8", fire="#F2602A").items()}

    def sun(x, y):
        r, a = math.hypot(x, y), math.atan2(y, x)
        return c["gold"] if r < .42 else c["fire"] if r < .82 and math.cos(a * 8) > .25 else None

    def moon(x, y):
        if math.hypot(x, y) < .62 and math.hypot(x - .32, y + .1) > .5:
            return c["moon"]
        return c["white"] if (round(x * 9) * 7 + round(y * 9) * 3) % 23 == 0 else c["night"]

    def star(x, y):
        r, a = math.hypot(x, y), math.atan2(y, x) + math.pi / 2
        return c["gold"] if r < .34 + .4 * abs(math.cos(a * 2.5)) ** 3 else c["night"]

    def spade(x, y):
        return c["ink"] if heart(x, -y + .12) or abs(x) < .1 + max(0, y - .5) * .6 and .2 < y < .85 else None

    def club(x, y):
        return c["ink"] if min(math.hypot(x, y + .38), math.hypot(x - .38, y - .1), math.hypot(x + .38, y - .1)) < .34 or abs(x) < .1 + max(0, y - .5) * .6 and -.1 < y < .85 else None

    def diamond(x, y):
        return c["red"] if abs(x) * 1.35 + abs(y) < .85 else None

    def lovers(x, y):
        return c["pink"] if heart(x + .22, y + .18) and not heart(x - .2, y - .2) else c["red"] if heart(x - .2, y - .2) else None

    def fountain(x, y):
        if y > .45:
            return c["grey"] if abs(x) < .8 - (y - .45) * .5 else None
        jet = abs(abs(x) - (y + .75) ** 2 * .6) < .13 and y > -.75
        return c["foam"] if abs(x) < .09 and y > -.8 else c["sea"] if jet else None

    def bolt(x, y):
        return c["gold"] if (abs(x - .25 + (y + .8) * .45) < .2 and y < .1) or (abs(x + .1 + (y - .1) * .35 - .25) < .17 and y >= -.05) else c["violet"]

    def tower(x, y):
        if abs(x) < .3 + (.12 if y < -.5 else 0) and y > -.7:
            return c["ink"] if abs(x) < .1 and (-.35 < y < -.1 or y > .5) else c["gold"] if (y < -.5 and round(x * 9) % 2 == 0 and y < -.6) else c["grey"]
        return c["fire"] if y < -.35 and math.hypot(abs(x) - .5, y + .6) < .25 else c["night"]

    def world(x, y):
        r = math.hypot(x, y)
        return None if r > .75 else c["green"] if math.sin(x * 5 + 1) + math.cos(y * 6 + x * 3) > .5 else c["sea"]

    def mirror(x, y):
        r = math.hypot(x * 1.3, y + .12)
        return c["gold"] if .62 < r < .8 or abs(x) < .1 and y > .5 else (c["white"] if abs(x + y + .3) < .12 else c["foam"]) if r <= .62 else None

    def shield(x, y):
        edge_ = abs(x) - (.68 if y < 0 else .68 - y * y * .75)
        return None if edge_ > 0 or abs(y) > .85 else c["gold"] if edge_ > -.14 or y < -.7 else c["white"] if abs(x) < .1 or abs(y + .15) < .1 else c["sky"]

    def woman(x, y):
        if math.hypot(x, y + .48) < .24:
            return c["skin"]
        if math.hypot(x, y + .5) < .36:
            return c["fire"]
        return c["sky"] if abs(x) < .16 + max(0, y + .25) * .5 and y > -.25 else None

    def joker(x, y):
        if math.hypot(x, y - .15) < .34:
            return c["ink"] if y > .2 and abs(math.hypot(x, y - .1) - .2) < .05 or math.hypot(abs(x) - .13, y - .05) < .06 else c["skin"]
        for s, k in ((-1, "red"), (1, "violet")):
            if s * x >= 0 and abs(abs(x) - (.2 + (.0 - y) * .55)) < .2 and -.75 < y < .1:
                return c[k]
            if math.hypot(x - s * .62, y + .7) < .13:
                return c["gold"]
        return c["red"] if y > .5 and abs(x) < (y - .3) else None

    def crown(x, y):
        return c["gold"] if abs(x) < .66 and (-.45 + .5 * abs(math.sin(x * 4.7 + math.pi / 2)) if y < .1 else -9) < y < .45 else c["red"] if .45 <= y < .6 and abs(x) < .66 else None

    def drops(x, y):
        return c["sea"] if abs(math.sin(x * 5 + y * 2)) < .28 + .2 * y else c["foam"] if y > .3 else c["sky"]

    def wind(x, y):
        r, a = math.hypot(x, y), math.atan2(y, x)
        return c["green"] if r < .8 and math.sin(a * 2 + r * 9) > .35 else None

    return dict(sun=sun, moon=moon, star=star, spade=spade, club=club, diamond=diamond, heart=lambda x, y: c["red"] if heart(x, y) else None, lovers=lovers, fountain=fountain,
                bolt=bolt, tower=tower, world=world, mirror=mirror, shield=shield, woman=woman, joker=joker, crown=crown, water=drops, wind=wind)[name]


PAPER, FRAME, BACK = rgb("#FFF6DE"), rgb("#8C5A2E"), rgb("#8E2F3C")


def card(m, bone, name, key):
    draw = picture(name)

    def fn(face, px, py, w, h, c):
        if face not in ("front", "back"):
            return rgb("#E8D8B0")
        if px in (0, w - 1) or py in (0, h - 1):
            return rgb("#241A22")
        if px in (1, 2, w - 2, w - 3) or py in (1, 2, h - 2, h - 3):
            return PAPER
        if px in (3, w - 4) or py in (3, h - 4):
            return FRAME
        got = draw((px + .5 - w / 2) / (w / 2 - 4), (py + .5 - h / 2) / (h / 2 - 4) * 1.12)
        return got or PAPER
    m.box(bone, -6, -8.5, -.5, 12, 17, 1, Mat("#FFF6DE", "cloth"), key=key, fn=fn, glow=True)


def one_card(name):
    def make():
        m = thing(f"card_{name}", scale=1.0)
        card(m, "root", name, "card")
        return m
    make.__name__ = f"card_{name}"
    return make


def standing_card(name):
    """The same, tall enough to hide behind."""
    def make():
        m = thing(f"card_{name}", "feet", scale=2.0)
        m.bone("c", (0, 15.5, 0), (0, 0, 0), "root")
        card(m, "c", name, "card")
        return m
    make.__name__ = f"card_{name}"
    return make


def card_deck():
    m = thing("card_deck")
    for i, n in enumerate(("heart", "spade", "crown", "diamond", "star", "club", "sun", "joker")):
        m.bone(f"kind{i}", (0, 0, 0))
        card(m, f"kind{i}", n, f"c{i}")
    return m


# ---------------------------------------------------------------- Gravity Sword

def scabbard(m, top):
    k, w, g = Mat("#2A2436", "metal"), Mat("#EDE6DA", "bandage"), Mat("#C9A04A", "gold")
    m.box("root", -1.5, -4, -1, 3, 12, 2, w, key="grip")                         # the hilt, bound in white
    m.box("root", -1.8, 7.5, -1.3, 3.6, 1.5, 2.6, g, key="cap")
    m.box("root", -4, -5.5, -2, 8, 1.5, 4, g, key="guard")
    if top:
        m.box("root", -2, -42, -1.25, 4, 36.5, 2.5, k, key="sheath")
        for y in (-41.5, -26, -9):
            m.box("root", -2.3, y, -1.5, 4.6, 2, 3, g, key="band")
        m.box("root", -2.2, -23, -1.4, 4.4, 9, 2.8, w, key="wrap")


def sheathed_sword():
    """Archenemy, which Kagura never draws: she fights with it in its scabbard."""
    m = thing("sheathed_sword", "up", scale=.85)
    scabbard(m, True)
    aura(m, -44, 40)
    return m


def drawn_sword():
    m = thing("drawn_sword", "up", scale=.85)
    scabbard(m, False)
    edge(m, Mat("#D8D2EA", "metal"), 3, 38, 1, -5.5, both=False, line="#8E5BE0")
    aura(m, -46, 40)
    return m


def aura(m, y, h):
    m.box("root", -3.4, y, -2.6, 6.8, h, 5.2, Mat("#9C6AE8", "glow"), glow=True, key="au", fn=lambda f, x, yy, w, hh, c: c if (x * 3 + yy * 5) % 17 == 0 and f not in ("top", "bottom") else None)


def gravity_press():
    """Weight you can see: a slab of dark air coming down, arrows burnt into its sides."""
    m = thing("gravity_press", "feet")
    a, g = Mat("#2A1840", "stone"), Mat("#B98CFF", "glow")

    def arrows(face, x, y, w, h, c):
        if face in ("top", "bottom"):
            return c if (x // 3 + y // 3) % 2 else rgb("#3C2458")
        k = abs((x % 12) - 5.5)
        return rgb("#C9A2FF") if 4 <= y - k * .8 + 2 <= 7 or 9 <= y - k * .8 + 2 <= 12 else c
    m.box("root", -12, 15, -12, 24, 9, 24, a, fn=arrows)
    m.box("root", -12.6, 22.8, -12.6, 25.2, 1.4, 25.2, g, glow=True, key="rim", fn=lambda f, x, y, w, h, c: c)
    for i in range(8):
        t = i * math.pi / 4 + .3
        m.box("root", math.cos(t) * 11 - .4, 1 + i % 3 * 3, math.sin(t) * 11 - .4, .8, 10, .8, g, glow=True, key="fall")
    return m


def gravity_rock():
    """A piece of ground that has forgotten which way is down."""
    m = thing("gravity_rock")
    a, b, g = Mat("#6E6478", "rock"), Mat("#57802F", "stone"), Mat("#B98CFF", "glow")
    m.box("root", -4, -2, -4, 8, 4, 8, a)
    m.box("root", -4.2, -3, -4.2, 8.4, 1.5, 8.4, b)
    m.box("root", -2.5, 2, -2.5, 5, 3, 5, a)
    m.box("root", -1, 5, -1, 2, 2.5, 2, a)
    m.bone("turn_ring", (0, 1, 0), (90, 0, 0), "root")
    hoop(m, "turn_ring", 7, .8, .8, g, 16, glow=True)
    return m


def gravity_hole():
    """A point so heavy that light bends round it."""
    m = thing("gravity_hole")
    ball(m, "root", 6, Mat("#07040E", "cloth"), 2)
    g = Mat("#C9A2FF", "glow")
    for i, (r, tilt) in enumerate(((9, 72), (12, 80), (15, 76))):
        m.bone(f"tilt{i}", (0, 0, 0), (tilt, 0, i * 12 - 12), "root")
        m.bone("turn_minute" if i == 0 else "turn_hour" if i == 1 else "ring2", (0, 0, 0), (0, 0, 0), f"tilt{i}")
        hoop(m, "turn_minute" if i == 0 else "turn_hour" if i == 1 else "ring2", r, 1.2 - i * .2, .8, Mat(("#FFFFFF", "#C9A2FF", "#7A46C8")[i], "glow"), 24, key=f"h{i}", glow=True, gap=(3, 4, 11, 17, 18) if i else ())
    return m


# ---------------------------------------------------------------- Edolas Staves

def staff_head(m, b, i):
    w, g, l = Mat("#6B4A34", "wood"), Mat("#C9A04A", "gold"), Mat(("#8FD0FF", "#C98CFF", "#7FF0C0", "#FFD35A", "#FF9AB0")[i], "glow")
    m.box(b, -.9, -30, -.9, 1.8, 54, 1.8, w, key="pole")
    for y in (-28, -4, 20):
        m.box(b, -1.3, y, -1.3, 2.6, 1.8, 2.6, g, key="ring")
    if i == 0:                                                  # an open ring round a lacrima
        m.bone("h0", (0, -36, 0), (0, 0, 0), b)
        hoop(m, "h0", 5, 1.4, 1.6, g, 12)
        m.box("h0", -2, -2, -2, 4, 4, 4, l, rot=(45, 0, 45), key="lac0", glow=True)
    elif i == 1:                                                # a crescent
        m.bone("h1", (0, -36, 0), (0, 0, 40), b)
        hoop(m, "h1", 5.5, 2, 1.6, g, 12, key="cr", gap=(0, 1, 2, 11))
        m.box("h1", -1.4, -1.4, -1.4, 2.8, 2.8, 2.8, l, rot=(45, 0, 45), key="lac1", glow=True)
    elif i == 2:                                                # a three-pronged fork
        for s in (-1, 0, 1):
            m.box(b, -.7, -10, -.7, 1.4, 10, 1.4, g, rot=(0, 0, s * 24), pivot=(s * 1.2, -30, 0), key="fork")
        m.box(b, -1.5, -1.5, -1.5, 3, 3, 3, l, rot=(45, 0, 45), pivot=(0, -42, 0), key="lac2", glow=True)
    elif i == 3:                                                # a caged light
        for a in range(4):
            m.box(b, -.5, -9, -3, 1, 9, 1, g, rot=(0, a * 90, 0), pivot=(0, -30, 0), key="cage")
        m.box(b, -3.4, -40, -3.4, 6.8, 1.4, 6.8, g, key="lid")
        m.box(b, -1.8, -37, -1.8, 3.6, 5, 3.6, l, key="lac3", glow=True)
    else:                                                       # a hook with a hanging drop
        m.box(b, -.8, -38, -.8, 1.6, 9, 1.6, g, key="hk")
        m.box(b, -.8, -39, -.8, 7, 1.6, 1.6, g, key="hk2")
        m.box(b, 4.6, -38, -.8, 1.6, 3, 1.6, g, key="hk3")
        m.box(b, -1.3, -1.3, -1.3, 2.6, 2.6, 2.6, l, rot=(45, 0, 45), pivot=(5.4, -33, 0), key="lac4", glow=True)


def edolas_staff():
    """One of Mystogan's five staves in the hand, or flying point first."""
    m = thing("edolas_staff", "up", scale=.6)
    for i in range(5):
        m.bone(f"kind{i}", (0, 6, 0))
        staff_head(m, f"kind{i}", i)
    return m


def staff_planted():
    m = thing("staff_planted", "feet", scale=.75)
    for i in range(5):
        m.bone(f"kind{i}", (0, 3, 0), ((-4, 3, 5, -3, 2)[i], 0, (3, -4, 2, 5, -3)[i]))
        staff_head(m, f"kind{i}", i)
    return m


ALL = [seith_doll, seith_totem, *[one_card(n) for n in ("sun", "moon", "star", "spade", "club", "diamond", "heart", "lovers", "fountain", "bolt", "tower", "world", "mirror", "joker", "crown", "water", "wind")],
       standing_card("shield"), standing_card("woman"), card_deck, sheathed_sword, drawn_sword, gravity_press, gravity_rock, gravity_hole, edolas_staff, staff_planted]
