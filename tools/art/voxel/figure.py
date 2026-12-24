"""Parts shared by every standing figure: head and face, hair, torso, limbs, skirts, wings, weapons."""

from __future__ import annotations

import math

from voxkit import Mat, Model, rgb, shift

SKIN, TAN, DARK_SKIN = "#F6D3B3", "#D9A06B", "#A66A42"


def eyes(iris, lash="#2A1C22", y=7, closed=False, white="#FFFFFF", gap=0):
    """Two drawn eyes for a 16 x 16 face, as decals."""
    if closed:
        a = ["....", "L..L", ".LL.", "...."]
        pal = {"L": lash}
        return [("front", 2 - gap, y, a, pal), ("front", 10 + gap, y, a, pal)]
    pal = {"L": lash, "W": white, "I": iris, "P": shift(iris, .45), "i": shift(iris, 1.35)}
    left = ["LLLL", "LWIP", ".WIP", ".iiI"]
    right = [r[::-1] for r in left]
    right = ["LLLL", "PIWL", "PIW.", "Iii."]
    return [("front", 2 - gap, y, left, pal), ("front", 10 + gap, y, right, pal)]


def brows(col, y=5, angry=False):
    a, b = (["LL..", "..LL"], ["..LL", "LL.."]) if angry else ([".LLL"], ["LLL."])
    return [("front", 2, y, a, {"L": col}), ("front", 10, y, b, {"L": col})]


def mouth(kind="smile", col="#A9574A", y=12):
    art = {"smile": ["M..M", ".MM."], "flat": ["MMMM"], "small": [".MM."], "frown": [".MM.", "M..M"],
           "open": ["MMMM", ".TT."], "grin": ["MWWM", ".MM."]}[kind]
    return [("front", 6, y, art, {"M": col, "T": "#E58A84", "W": "#FFFFFF"})]


def blush(col="#F2A79B", y=11):
    return [("front", 2, y, ["BB"], {"B": col}), ("front", 12, y, ["BB"], {"B": col})]


def glasses(lens, rim="#20202A", y=7):
    a = ["RRRRRRRRRRRRRR", "RGGGGR..RGGGGR", "RGHGGRRRRGHGGR", ".RRRR....RRRR."]
    return [("front", 1, y, a, {"R": rim, "G": lens, "H": shift(lens, 1.5)})]


def rig(m: Model, slim=True, y=0):
    """The six parts every humanoid uses, at a player's own joints."""
    m.bone("body", (0, y, 0))
    m.bone("head", (0, y, 0))
    m.bone("right_arm", (-5, y + 2, 0))
    m.bone("left_arm", (5, y + 2, 0))
    m.bone("right_leg", (-2.05, y + 12, 0))
    m.bone("left_leg", (2.05, y + 12, 0))
    m.slim = slim
    return m


def head(m, skin, face, grow=0):
    m.box("head", -4, -8, -4, 8, 8, 8, Mat(skin, "skin"), grow, face)


def hair(m, col, fringe=lambda x: 5 + (x * 5 % 4), side=10, back=16, face_sides=2, grow=.5):
    """A shell of hair over the head with a drawn fringe; `side` and `back` are its lengths in texels."""
    def fn(face, x, y, w, h, c):
        if face == "bottom":
            return None
        if face == "front":
            edge = x < face_sides or x >= w - face_sides
            return c if y < (side if edge else fringe(x if x < w / 2 else w - 1 - x)) else None
        if face in ("right", "left"):
            k = x if face == "right" else w - 1 - x          # 0 at the back
            lim = back if k < w * .55 else side - (1 if k % 3 == 0 else 0)
            return c if y < lim else None
        return c if y < back else None
    m.box("head", -4, -8, -4, 8, 8, 8, Mat(col, "hair"), grow, fn=fn)


def lock(m, col, x, y, z, w, h, d, rot=(0, 0, 0), bone="head", taper=True):
    """One hanging or standing lock of hair (its root at the pivot, growing towards +y)."""
    def fn(face, px, py, bw, bh, c):
        if taper and face not in ("top", "bottom") and py >= bh - 2 and (px == 0 or px == bw - 1) and bw > 2:
            return None
        return c
    m.box(bone, -w / 2, 0, -d / 2, w, h, d, Mat(col, "hair"), fn=fn, rot=rot, pivot=(x, y, z))


def spike(m, col, x, y, z, length, thick, rot, bone="head", pattern="hair", glow=False, flat=1.0, hook=0, tip=None):
    """A pointed spike growing up (-y) from its pivot: four shrinking steps, lighter towards the tip. `hook` bends it."""
    base = rgb(col)
    end = rgb(tip) if tip else None
    r5 = lambda v: max(.5, round(v * 2) / 2)
    at, prev, piv, first = 0.0, bone, (x, y, z), rot
    parts = ((1.0, .34), (.74, .28), (.48, .22), (.2, .16))
    for i, (tw, tl) in enumerate(parts):
        ln, w = r5(length * tl), r5(thick * tw)
        d = r5(thick * tw * flat)
        lo, hi = at / length, (at + ln) / length

        def fn(face, px, py, bw, bh, c, lo=lo, hi=hi):
            t = hi if face == "top" else lo if face == "bottom" else hi - (hi - lo) * py / max(1, bh)
            streak = -.07 if (px + int(lo * 7)) % 3 == 0 and face not in ("top", "bottom") else 0
            shade = -.10 if face in ("left", "right") else 0
            cc = base if end is None or t < .62 else end
            return (*shift(cc, .84 + .34 * t + streak + shade), 255)
        m.n += 1
        nm = f"{bone}_k{m.n}"
        m.bone(nm, piv, first if i == 0 else (hook, 0, 0), prev)
        m.box(nm, -w / 2, -ln, -d / 2, w, ln + (.5 if i else 0), d, Mat(col, pattern), fn=fn, glow=glow)
        prev, piv, at = nm, (0, -ln, 0), at + ln


def torso(m, chest, waist=None, female=False, y=0, decals=()):
    waist = waist or chest
    if female:
        m.box("body", -4, y, -2, 8, 5, 4, chest, decals=decals)
        m.box("body", -3, y + 5, -1.5, 6, 4, 3, waist)
        m.box("body", -3.5, y + 9, -2, 7, 3, 4, waist)
    else:
        m.box("body", -4, y, -2, 8, 12, 4, chest, decals=decals)


def arms(m, sleeve, hand=None, cut=9, width=None, grow=0.0):
    """Both arms: a sleeve down to `cut`, then the hand's material."""
    w = width or (3 if m.slim else 4)
    for b, x in (("right_arm", -w + 1), ("left_arm", -1)):
        m.box(b, x, -2, -2, w, cut, 4, sleeve, grow, key=f"sleeve{w}{cut}")
        if hand and cut < 12:
            m.box(b, x, -2 + cut, -2, w, 12 - cut, 4, hand, key=f"hand{w}{cut}")


def legs(m, thigh, boot=None, cut=7, width=4, foot=True, grow=0.0):
    w = width
    for b in ("right_leg", "left_leg"):
        m.box(b, -w / 2, 0, -2, w, cut, 4, thigh, grow, key=f"thigh{cut}")
        if boot:
            m.box(b, -w / 2, cut, -2, w, 12 - cut, 4, boot, .15, key=f"boot{cut}")
            if foot:
                m.box(b, -w / 2, 10, -3, w, 2, 1, boot, .15, key="toe")


def skirt(m, mat, y=9, length=9, flare=11, panels=8, top=4.2, bone="body", split=False, depth=1.0, inner=None):
    """A flared skirt: panels standing round the hips, each leaning outwards."""
    for i in range(panels):
        a = i * 360 / panels
        if split and i == panels // 2:
            continue
        rad = math.radians(a)
        # the panel hangs from a ring round the waist and tips outwards
        rx, rz = math.sin(rad) * top, math.cos(rad) * top * .62
        w = 2 * math.pi * (top + length * math.sin(math.radians(flare)) * .75) / panels * 1.02
        w = max(1, round(w * 2) / 2)
        m.box(bone, -w / 2, 0, -.5, w, length, depth, mat, rot=(flare, a, 0), pivot=(rx, y, rz), key=f"skirt{id(mat)}{w}{length}")


def cuff(m, bone, y, h, mat, grow=.5, w=None):
    w = w or (3 if m.slim else 4)
    if "arm" in bone:
        x = -w + 1 if bone == "right_arm" else -1
        m.box(bone, x, y, -2, w, h, 4, mat, grow, key=f"cuff{id(mat)}{h}")
    else:
        m.box(bone, -2, y, -2, 4, h, 4, mat, grow, key=f"cuffl{id(mat)}{h}")


def both(m, part, fn):
    """Runs fn(bone, side) for the right (-1) and left (+1) limb."""
    fn(f"right_{part}", -1)
    fn(f"left_{part}", 1)


def bow_knot(m, mat, x, y, z, s=2.0, bone="body", tails=5):
    for k in (-1, 1):
        m.box(bone, 0 if k > 0 else -s * 2, -s / 2, -.5, s * 2, s, 1, mat, rot=(0, 0, k * -18), pivot=(x, y, z))
        if tails:
            m.box(bone, -.75, 0, -.25, 1.5, tails, .5, mat, rot=(8, 0, -k * 16), pivot=(x + k * .6, y, z))
    m.box(bone, x - .75, y - .75, z - .75, 1.5, 1.5, 1.5, mat)


def feather_wing(m, side, mat, tip, x, y, z, n=6, length=12, width=2.0, sweep=14, start=20, bone="body", name=None, yaw=24,
                 thick=.5, shrink=.1):
    """A fan of separate feathers (or blades) from one shoulder; side -1 is the right."""
    nm = name or f"wing_{'r' if side < 0 else 'l'}"
    m.bone(nm, (x * side, y, z), (0, -yaw * side, 0), bone)
    for i in range(n):
        ln = round(length * (1 - i * shrink) * 2) / 2
        def fn(face, px, py, w, h, c, tipc=rgb(tip)):
            if face in ("front", "back"):
                if py < 3 and (px < 3 - py or px >= w - (3 - py)) and w > 3:
                    return None
                if py < h * .3:
                    return (*shift(tipc, 1.08 - .02 * py), 255)
            elif face == "top" and w > 3 or face in ("left", "right") and h > 6 and py < 3 and width > 1.5:
                return None
            return c
        m.box(nm, -width / 2, -ln, -thick / 2, width, ln, thick, mat, fn=fn, rot=(0, 0, side * (start + i * sweep)),
              pivot=(side * .4 * i, .5 * i, .12 * i), key=f"fea{id(mat)}{ln}")
    return nm


def sword(m, bone, blade, guard, grip, length=16, width=2, x=0, y=9.5, z=0, rot=(90, 0, 0), curve=False, glow=False):
    """A sword held in a hand; it points along the arm's front."""
    m.n += 1
    n = f"{bone}_s{m.n}"
    m.bone(n, (x, y, z), rot, bone)
    m.box(n, -.5, -1.5, -.5, 1, 4, 1, grip)
    m.box(n, -width / 2 - 1, -2.5, -.75, width + 2, 1, 1.5, guard)
    def fn(face, px, py, w, h, c):
        if face in ("front", "back"):
            if py < w / 2 and (px < w / 2 - py - .5 or px > w / 2 + py - .5):
                return None
        return c
    m.box(n, -width / 2, -2.5 - length, -.25, width, length, .5, blade, fn=fn, glow=False)
    return n
