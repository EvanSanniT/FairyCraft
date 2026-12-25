"""Take Over magic: the body a mage has while transformed. Unlike armour, these replace the player's own body.

* Beast Soul (Elfman): the whole mage turns into a monster, big in the shoulders, own head and muzzle.
* Satan Soul (Mirajane): a demon that still has the mage's face (flag `face`), with hair standing up, horns and scales;
  the lesser souls are creatures of their own.
* Animal Soul (Lisanna): the mage's face looks out of the animal: ears, paws, tail and coat.

Everything hangs on the player's joints. Flags are read by TakeOverWorn.java: `face` keeps the player's head, `fours`
runs on all fours, `mermaid` swims with a tail instead of legs. Bones called `crest` also show on a partial take over.
"""

from __future__ import annotations

import math

from figure import *
from requip import worn
from voxkit import Mat, Model, rgb, shift

BONE, CLAW, NIGHT = "#EFE6D2", "#2A2228", "#1A1620"
ARMS, LEGS = ("right_arm", "left_arm"), ("right_leg", "left_leg")


class Marked(Mat):
    """A coat with markings: tiger stripes, spots, a dark back, cracks or a hoop pattern."""

    def __init__(self, base, pattern="fur", mark="#2A2024", kind="stripes", **kw):
        super().__init__(base, pattern, **kw)
        self.mark, self.kind = rgb(mark), kind

    def pixel(self, face, x, y, w, h, rnd):
        c = super().pixel(face, x, y, w, h, rnd)
        k = self.kind
        if k == "stripes":
            reach = w * .36 if face == "front" else w
            on = (y + (min(x, w - 1 - x) // 2)) % 5 == 0 and (min(x, w - 1 - x) < reach)
        elif k == "spots":
            on = (x * 5 + (y // 3) * 7) % 11 in (0, 1) and y % 3 != 2
        elif k == "back":
            on = face in ("back", "top") or face in ("left", "right") and y < h * .3
        elif k == "cracks":
            on = (x * 3 + y * 2 + (y // 4) * 5) % 17 == 0
        else:
            on = y % 6 < 2
        return (*shift(self.mark, .9 + rnd.random() * .15), 255) if on else c


class Striped(Mat):
    """The badger's head: two dark bands from the nose to the neck."""

    def pixel(self, face, x, y, w, h, rnd):
        c = super().pixel(face, x, y, w, h, rnd)
        band = face in ("front", "top", "back") and (w * .1 < x < w * .36 or w * .64 <= x < w * .9)
        return (*shift("#26222A", .95 + rnd.random() * .1), 255) if band else c


def flags(m, *f):
    m.flags = list(f)
    return m


def creature(name, *f):
    return flags(worn(name), *f)


# ---------------------------------------------------------------- parts

def trunk(m, coat, belly=None, chest=(10, 7, 6), waist=(8, 6, 5), hump=0, ruff=None):
    cw, ch, cd = chest
    ww, wh, wd = waist
    m.box("body", -cw / 2, -.5, -cd / 2, cw, ch, cd, coat)
    m.box("body", -ww / 2, ch - 1, -wd / 2, ww, 13 - ch, wd, coat)
    if belly:
        m.box("body", -cw * .3, .5, -cd / 2 - .5, cw * .6, ch - 1, 1, belly)
        m.box("body", -ww * .3, ch - 1, -wd / 2 - .5, ww * .6, 12 - ch, 1, belly)
    if hump:
        m.box("body", -cw * .35, -hump, -cd / 2 + 1, cw * .7, hump + 2, cd, coat)
    if ruff:
        for i in range(9):
            a = i * 40
            m.box("body", -1.75, 0, -1, 3.5, 5, 2, ruff, rot=(24, a, 0),
                  pivot=(math.sin(math.radians(a)) * 3.2, -1.2, math.cos(math.radians(a)) * 2.4), key="ruff")


def limbs(m, coat, upper=4.5, fore=5, hand=None, claws=CLAW, claw=1.5, n=3, elbow=None, length=12, only=ARMS):
    """Arms: an upper arm, a heavier forearm, a paw or fist and its claws."""
    for b in only:
        s = -1 if b[0] == "r" else 1
        cx = s * (upper / 2 - 1)
        m.box(b, cx - upper / 2, -2.25, -upper / 2, upper, 6.5, upper, coat, key="ua")
        m.box(b, cx - fore / 2, 3.25, -fore / 2, fore, length - 7.5, fore, coat, key="fa")
        hw = fore + .5 if hand else fore
        m.box(b, cx - hw / 2, length - 4.75, -hw / 2, hw, 2.75, hw, hand or coat, key="ha")
        if elbow:
            spike(m, elbow, cx, 4, fore / 2 - .5, 4, 1.5, (-118, 0, 0), bone=b, pattern="stone")
        for i in range(n if claws else 0):
            m.box(b, cx - hw / 2 + .25 + i * (hw - 1) / max(1, n - 1) - .0, length - 2.25, -hw / 2 - .25, .75, claw, 1, Mat(claws, "stone"),
                  key="cl")
        if claws and n:
            m.box(b, cx - s * hw / 2 - (.5 if s > 0 else 0), length - 3.5, -.5, .5, claw + .5, 1, Mat(claws, "stone"), key="th")


def hind(m, coat, thigh=5, foot=None, claws=CLAW, kind="paw", w=3.5):
    """Legs that bend like an animal's: thigh forward, hock back, foot under the body. Kinds: paw, hoof, bird, trunk."""
    for b in LEGS:
        s = -1 if b[0] == "r" else 1
        f = foot or coat
        if kind == "trunk":
            m.box(b, -thigh / 2 + s * .5, -1, -thigh / 2, thigh, 9.5, thigh, coat, key="tk")
            m.box(b, -thigh / 2 - .25 + s * .5, 8.5, -thigh / 2 - 1.25, thigh + .5, 3.5, thigh + 1.5, f, key="tf")
            z, fw = -thigh / 2 - 1.75, thigh
            for i in range(3 if claws else 0):
                m.box(b, s * .5 - fw / 2 + i * (fw - 1) / 2, 11, z, 1, 1, 1, Mat(claws, "stone"), key="tc")
            continue
        thin = 1.5 if kind == "bird" else w - .5
        m.box(b, -thigh / 2 + s * .25, -1.5, -2.5, thigh, 7.5, 5, coat, rot=(-14, 0, 0), pivot=(0, 0, .5), key="hi")
        m.box(b, -thin / 2, 0, -thin / 2, thin, 5.5, thin, f if kind == "bird" else coat, rot=(34, 0, 0), pivot=(0, 4.4, -1), key="ho")
        m.box(b, -thin / 2, 0, -thin / 2, thin, 4, thin, f if kind == "bird" else coat, rot=(-14, 0, 0), pivot=(0, 8, 1.9), key="sk")
        if kind == "hoof":
            m.box(b, -1.75, 10, -.75, 3.5, 2, 3.5, f, key="hf")
        elif kind == "bird":
            for k in (-1, 0, 1):
                m.box(b, -.5, 11, -3.5, 1, 1, 4, f, rot=(0, k * 24, 0), pivot=(0, 0, 1), key="bt")
            m.box(b, -.5, 11, .5, 1, 1, 2.5, f, key="bk")
        else:
            m.box(b, -w / 2 - .25, 10, -2.75, w + .5, 2, 5, f, key="pw")
            for i in range(3 if claws else 0):
                m.box(b, -w / 2 + i * (w - .75) / 2, 11, -3.5, .75, 1, 1, Mat(claws, "stone"), key="pc")


EYE = {"round": ["KKK", "KIK", "KKK"], "fierce": ["K...", "KIII", ".KKK"], "slit": [".III", "IIKI", ".II."], "glow": ["III.", "IIII", ".III"]}


def skull(m, coat, size=(8, 7, 7), muzzle=(4.5, 3.5, 4), jaw=None, eye="#F2C230", nose="#2A2026", kind="fierce", y=0, teeth=True, brow=None,
          mask=None, open_jaw=8):
    """A creature's head: eyes and muzzle on the front, a jaw that hangs open a little, teeth."""
    w, h, d = (round(v * 1.14 * 2) / 2 for v in size)
    top = y - h
    art = EYE[kind]
    pal = {"K": NIGHT, "I": eye}
    tw = int(w * 2)
    ex, ey = 1, 3 if brow else 2
    dec = [("front", ex, ey, art, pal), ("front", tw - ex - len(art[0]), ey, [r[::-1] for r in art], pal)]
    m.box("head", -w / 2, top, -d / 2 - .5, w, h, d, coat, decals=dec)
    z = -d / 2 - .5
    if brow:
        m.box("head", -w / 2 - .25, top + .25, z - .75, w + .5, 1.25, 1.5, brow)
    if muzzle:
        mw, mh, md = muzzle
        mm = mask or coat
        my = y - .4 - mh * .5
        m.box("head", -mw / 2, my - mh * .5, z - md, mw, mh * .62, md + .5, mm,
              decals=[("front", int(mw) - 1, 0, ["NNN", ".N."] if mw >= 3 else ["NN"], {"N": nose})] if nose else ())
        m.bone("jaw", (0, my + mh * .1, z), (open_jaw, 0, 0), "head")
        m.box("jaw", -mw / 2 + .25, 0, -md + .25, mw - .5, max(1, mh * .36), md, jaw or mm)
        if teeth:
            t = Mat(BONE, "stone")
            for s in (-1, 1):
                m.box("head", s * (mw / 2 - .5) - .25, my + mh * .1, z - md + .1, .5, 1.25, .5, t, key="ft")
                m.box("jaw", s * (mw / 2 - 1) - .25, -1, -md + .5, .5, 1, .5, t, key="fb")


def crest(m):
    if "crest" not in m.bones:
        m.bone("crest", (0, 0, 0), parent="head")
    return "crest"


def ears(m, coat, inner="#E8A8A0", kind="cat", x=2.6, y=-7.6, z=0, size=1.0, bone=None):
    b = bone or crest(m)
    r = lambda v: max(.5, round(v * size * 2) / 2)
    for s in (-1, 1):
        if kind == "cat":
            def fn(face, px, py, w, h, c):
                e = (h - 1 - py) * w / (2 * h)
                if face in ("front", "back"):
                    if px < e - .4 or px > w - 1 - e + .4:
                        return None
                    if face == "front" and e + 1 <= px <= w - 2 - e:
                        return (*rgb(inner), 255)
                elif face in ("left", "right"):
                    return c if py > h - 3 else None
                elif face == "top":
                    return None
                return c
            m.box(b, -r(1.75), -r(4), -.5, r(3.5), r(4), 1, coat, rot=(-6, -s * 14, s * 16), pivot=(s * x, y + 1, z), fn=fn, key=f"er{size}")
        elif kind == "round":
            m.box(b, -r(1.5), -r(2.5), -.5, r(3), r(2.5), 1, coat, rot=(0, -s * 16, s * 24), pivot=(s * x, y + .8, z), key="er",
                  decals=[("front", 1, 1, ["PP" * max(1, int(size * 2))] * int(3 * size), {"P": inner})])
        elif kind == "long":
            m.box(b, -1.25, -9, -.5, 2.5, 9, 1, coat, rot=(-8, -s * 8, s * 9), pivot=(s * 1.9, y + .4, z), key="er", decals=[("front", 1, 2, ["PPP"] * 13, {"P": inner})])
        elif kind == "flop":
            m.box(b, -1.5, 0, -.5, 3, r(4), 1, coat, rot=(-10, 0, -s * 28), pivot=(s * (x + .8), y + .6, z), key="er")
        elif kind == "side":          # ears that stand out sideways
            m.box(b, 0 if s > 0 else -r(4), -r(1), -.5, r(4), r(2), 1, coat, rot=(0, s * 14, -s * 12), pivot=(s * (x + 1), y + 2.4, z), key="er")
        elif kind == "elf":
            for i, (w, h, q) in enumerate(((2, 2, 0), (1.5, 1.5, 1.6), (1, 1, 3))):
                m.box(b, q if s > 0 else -q - w, -h / 2 - q * .35, -.25, w, h, .5, coat, rot=(0, s * -22, 0), pivot=(s * 4, y + 4, z), key=f"el{i}")


def horns(m, col, kind="up", x=2.6, y=-7.4, z=-1, length=6, thick=2, tip=None, bone=None):
    b = bone or crest(m)
    for s in (-1, 1):
        if kind == "up":
            spike(m, col, s * x, y, z, length, thick, (8, 0, s * 22), bone=b, pattern="stone", tip=tip)
        elif kind == "bull":
            spike(m, col, s * (x + .8), y + 1.5, z, length, thick, (-6, 0, s * 78), bone=b, pattern="stone", tip=tip)
        elif kind == "ram":
            prev, piv, r = b, (s * (x + .6), y + 1.4, z), (-50, s * 24, 0)
            for i in range(6):
                m.n += 1
                nm = f"{b}_r{m.n}"
                t = max(1, thick * (1 - i * .12) // .5 * .5)
                m.bone(nm, piv, r if i == 0 else (-48, s * -4, 0), prev)
                m.box(nm, -t / 2, -length / 3, -t / 2, t, length / 3 + .5, t, Mat(shift(col, 1 + (.06 if i % 2 else -.06)), "stone"))
                prev, piv = nm, (0, -length / 3, 0)
        elif kind == "back":
            spike(m, col, s * x, y + .8, z + 1.5, length, thick, (-62, 0, s * 14), bone=b, pattern="stone", tip=tip, hook=8)
        elif kind == "curl":
            spike(m, col, s * (x + .4), y + 1, z, length, thick, (0, 0, s * 52), bone=b, pattern="stone", tip=tip)
            spike(m, col, s * (x + .4 + length * .62), y - length * .28, z, length * .6, thick * .7, (0, 0, s * -8), bone=b, pattern="stone", tip=tip)
        elif kind == "antler":
            mat = Mat(col, "wood")
            m.box(b, -.5, -7, -.5, 1, 7, 1, mat, rot=(-10, 0, s * 24), pivot=(s * 1.8, y + .6, z), key="an")
            for h, a, ln in ((3, 62, 3), (5, 70, 3.5), (6.6, 46, 3)):
                m.box(b, -.4, -ln, -.4, .8, ln, .8, mat, rot=(16, 0, s * a), pivot=(s * (1.8 + h * .4), y + .6 - h * .9, z + h * .15), key=f"an{h}")


def tail(m, coat, segs=4, seg=4, thick=2.5, taper=.12, tip=None, drop=38, curl=-14, fluffy=False, end=None, y=11):
    """A chain of boxes from the hips; `tail` and `tail1`.. sway in game."""
    m.bone("tail", (0, y, 2), (90 - drop, 0, 0), "body")
    prev = "tail"
    for i in range(segs):
        nm = "tail" if i == 0 else f"tail{i}"
        if i:
            m.bone(nm, (0, seg - .5, 0), (-curl, 0, 0), prev)
        t = thick * (1 - i * taper)
        if fluffy:
            t = thick * (.7, 1.15, 1.3, 1.0, .6, .5)[min(i, 5)]
        t = max(1, round(t * 2) / 2)
        m.box(nm, -t / 2, 0, -t / 2, t, seg, t, tip if tip and i >= segs - (2 if fluffy else 1) else coat)
        prev = nm
    if end == "barb":
        for s in (-1, 1):
            m.box(prev, -1 if s < 0 else 0, seg - 1, -.5, 1, 3, 1, Mat(CLAW, "stone"), rot=(0, 0, -s * 24), pivot=(0, 0, 0))
        spike(m, CLAW, 0, seg + .5, 0, 3, 2, (180, 0, 0), bone=prev, pattern="stone")
    elif end == "tuft":
        m.box(prev, -1.5, seg - 1, -1.5, 3, 3.5, 3, tip or coat)
    elif end == "fin":
        for s in (-1, 1):
            m.box(prev, -1.5, 0, -.5, 3, 7, 1, tip or coat, rot=(0, 0, -s * 38), pivot=(0, seg - 1.5, 0))
    elif end == "flame":
        flame(m, prev, 0, seg, 0, 1.2, down=True)
    return prev


def flame(m, bone, x, y, z, s=1.0, col=("#FF6A22", "#FFB02E", "#FFF0A0"), down=False, lean=(0, 0)):
    """Pixel fire on a point: three tongues round a bright heart."""
    f = 180 if down else 0
    side = -1 if down else 1
    for k, (dx, h, w, c, t) in enumerate(((0, 6, 2.5, col[0], col[1]), (-1.1, 4, 2, col[0], col[1]), (1.1, 3.5, 2, col[0], col[1]), (0, 3.5, 1.5, col[2], col[2]))):
        spike(m, c, x + dx * s, y, z - (.6 * s if k == 3 else 0), h * s, w * s, (f + lean[0], 0, side * dx * 13 + lean[1]), bone=bone, pattern="glow", glow=True, tip=t,
              hook=6 if k % 2 else -6)


def bat_wings(m, skin, bone_col, span=16, y=2, fold=0, tatter=False):
    """Three-fingered leather wings. `wing_r` and `wing_l` beat in game."""
    bn = Mat(bone_col, "leather")
    for s, n in ((-1, "wing_r"), (1, "wing_l")):
        m.bone(n, (s * 1.8, y, 2.6), (0, -s * (30 + fold), 0), "body")
        a = span * .5
        m.box(n, 0 if s > 0 else -a, -.75, -.75, a, 1.5, 1.5, bn, rot=(0, 0, -s * 38), pivot=(0, 0, 0), key="bwa")
        ex, ey = s * a * .79, -a * .62
        spike(m, bone_col, ex, ey, 0, 2.5, 1, (0, 0, s * 10), bone=n, pattern="stone")
        for i, (ang, ln) in enumerate(((14, .95), (48, .85), (82, .7))):
            ln = round(span * ln * 2) / 2

            def fn(face, px, py, w, h, c, i=i):
                if face in ("front", "back"):
                    k = px if (s > 0) == (face == "front") else w - 1 - px      # the ragged, scalloped lower edge
                    lim = h * (.98 - .30 * math.sin(math.pi * min(1, k / max(1, w - 1)))) - (py * 0)
                    if py > lim or tatter and (k * 7 + py * 3) % 29 == 0:
                        return None
                    return (*shift(c[:3], .82 + .28 * py / h), 255)
                return None if face == "bottom" else c
            hgt = round(span * .42 * 2) / 2
            m.box(n, 0 if s > 0 else -ln, 0, -.25, ln, hgt, .5, skin, rot=(0, 0, s * ang), pivot=(ex, ey, .15 * i), fn=fn, key=f"bwm{i}")
            m.box(n, 0 if s > 0 else -ln, -.5, -.5, ln, 1, 1, bn, rot=(0, 0, s * ang), pivot=(ex, ey, .15 * i), key=f"bwf{i}")


def bird_wings(m, mat, tip, span=13, y=1.5, n=7, width=3):
    for s, nm in ((-1, "wing_r"), (1, "wing_l")):
        feather_wing(m, s, mat, tip, 1.6, y, 2.6, n, span, width, 13, 38, name=nm, yaw=22)
        m.box(nm, -2.5, -3, -.75, 5, 4, 1.5, mat, rot=(0, 0, s * 30), key="bwr")


def arm_feathers(m, mat, tip, length=9, n=5):
    """A winged arm: long feathers hanging from the forearm."""
    for b in ARMS:
        s = -1 if b[0] == "r" else 1
        for i in range(n):
            ln = length - abs(i - 1.5) * 1.2
            ln = round(ln * 2) / 2
            m.box(b, -.25, 0, -1, .5, ln, 2, tip if i % 2 else mat, rot=(28 + i * 4, 0, -s * 14), pivot=(s * 2.2, -1 + i * 2, 1.6), key=f"af{ln}{i % 2}")


def hood(m, coat, top=None, grow=.62):
    """The animal's head worn round the player's own face."""
    def fn(face, x, y, w, h, c):
        if face == "bottom":
            return None
        if face == "front":
            return c if y < 3 or (x < 2 or x > w - 3) and y > 0 else None
        return c
    m.box("head", -4, -8, -4, 8, 8, 8, coat, grow, fn=fn)


def wild_hair(m, col, tip=None, n=5, length=6, y=-7.4, sweep=-30):
    """Hair standing on end, as when Mirajane calls a demon."""
    b = crest(m)
    hair(m, col, fringe=lambda x: 4 + x % 3, side=11, back=14, grow=.62)
    for i in range(n):
        k = i - (n - 1) / 2
        spike(m, col, k * 1.7, y, -1.5 + abs(k) * .5, length - abs(k) * .7, 2.5, (sweep + 26, 0, k * 11), bone=b, tip=tip)
        spike(m, col, k * 1.7, y + .4, 2.4, length - .5 - abs(k) * .5, 2.5, (sweep, 0, k * 14), bone=b, tip=tip)


def dress(m, mat, skin, trim=None, neck=3):
    """Mirajane's demon outfit: a fitted one-piece over demon skin."""
    m.box("body", -4, 0, -2, 8, 12, 4, skin, .3)
    m.box("body", -4, neck, -2, 8, 12 - neck, 4, mat, .55)
    if trim:
        m.box("body", -4, neck, -2, 8, 1, 4, trim, .8)
        m.box("body", -4, 10, -2, 8, 1.5, 4, trim, .8)


def plates(m, mat, bones=ARMS, y=4, h=5, grow=.55, spikes_col=None):
    for b in bones:
        x = -2 if b in LEGS else (-3 if b[0] == "r" else -1)
        s = -1 if b[0] == "r" else 1
        m.box(b, x, y, -2, 4, h, 4, mat, grow, key=f"pl{id(mat)}{y}")
        if spikes_col:
            for i in range(2):
                spike(m, spikes_col, x + 2 + s * 2, y + 1 + i * 2.2, 0, 3, 1.5, (0, 0, s * 62), bone=b, pattern="stone")


# ---------------------------------------------------------------- Beast Soul

def beast_soul():
    """The Beast: green hide, a white mane, bull horns and a chest like a wall."""
    m = creature("beast_soul")
    hide, belly, mane = Mat("#4E7A5A", "leather"), Mat("#C8B48A", "leather"), Mat("#ECEAF2", "hair")
    trunk(m, hide, belly, (13, 8, 8), (9, 6, 6), hump=2, ruff=mane)
    skull(m, hide, (8, 7, 7), (6, 4, 2.5), eye="#FFD24A", nose=None, y=1, brow=hide)
    horns(m, "#E8DCC0", "curl", 3.2, -5.4, -1, 7, 2.5, tip="#8A6A4A")
    for i in range(5):
        spike(m, "#ECEAF2", (i - 2) * 1.6, -5.2, 1.5, 7, 3, (-48, 0, (i - 2) * 14), bone="head")
    limbs(m, hide, 6.5, 8, claws="#F2EAD8", claw=2, elbow="#E8DCC0")
    hind(m, hide, 5.5, kind="trunk", claws="#F2EAD8")
    m.box("body", -5, 10, -3.5, 10, 3, 7, Mat("#3A2A44", "cloth"))
    tail(m, hide, 5, 4, 3.5, drop=46)
    return m


def lizardman():
    m = creature("lizardman")
    sc, belly = Mat("#3E9A62", "scale"), Mat("#E6DC9A", "scale")
    trunk(m, sc, belly, (9, 7, 6), (7.5, 6, 5))
    skull(m, sc, (6.5, 5, 7), (4.5, 3.5, 6), eye="#F2D23A", kind="slit", nose=None, jaw=belly)
    for i in range(5):
        spike(m, "#E8743A", 0, -4.6 + i * .6, -2 + i * 1.6, 4.5 - i * .3, 1.5, (-38 - i * 8, 0, 0), bone="head", pattern="scale")
    for i in range(5):
        spike(m, "#E8743A", 0, .5 + i * 2.3, 2.6, 3.5 - i * .3, 1.5, (-82, 0, 0), bone="body", pattern="scale")
    limbs(m, sc, 4.5, 5, claws=BONE, claw=1.5)
    plates(m, Mat("#2F7E4E", "scale", trim="#1E5A38"), y=-2.4, h=3.5, grow=.9)
    hind(m, sc, 5, claws=BONE)
    tail(m, sc, 6, 4, 4, .13, drop=40, curl=-10)
    return m


def bull_arm(name, plate, rivet, horn, dark=False):
    """Elfman's bull arms: a huge plated fist with rivets."""
    m = creature(name)
    p, r = Mat(plate, "metal"), Mat(rivet, "gold")
    for b in ARMS:
        s = -1 if b[0] == "r" else 1
        c = s * 1.5
        m.box(b, c - 3, -2.5, -3, 6, 5.5, 6, p, key="a")
        m.box(b, c - 4, 3, -4, 8, 6, 8, p, key="b")
        m.box(b, c - 4.25, 5, -4.25, 8.5, 1.5, 8.5, r, key="c")
        for i in range(4):
            m.box(b, c - 4 + i * 2, 9, -4.25, 2, 2.5, 5, p, key="d")
            m.box(b, c - 3.5 + i * 2, 8.5, -4.75, 1, 1, 1, r, key="e")
        m.box(b, c - s * 4.5 - .75, 7.5, -3.5, 1.5, 3, 3, p, key="f")
        for i in range(2):
            spike(m, horn, c + s * 3.6, 0 + i * 4.4, 0, 5, 2, (0, 0, s * 52), bone=b, pattern="stone", tip="#6A5A4A")
    return m


def iron_bull():
    return bull_arm("iron_bull", "#7E8AA0", "#C8A24A", "#EFE6D2")


def black_bull():
    return bull_arm("black_bull", "#2E2A38", "#A83A3A", "#B8A890")


def bear_arm():
    m = creature("bear_arm")
    limbs(m, Mat("#6A4630", "fur"), 6, 7.5, Mat("#53351F", "fur"), "#EFE6D2", 2.5, 4)
    return m


def cat_beast(name, coat, belly, eye, big=1.0, mane=None, tuft=None, ear="round", tail_segs=5, tail_t=2.5, tip=None):
    m = creature(name, "fours")
    trunk(m, coat, belly, (9.5 * big // .5 * .5, 7, 6), (7.5, 6, 5), ruff=mane)
    skull(m, coat, (7.5, 6.5, 6.5), (4.5, 3.5, 2.5), eye=eye, nose="#C86A6A", mask=belly, y=.5)
    ears(m, coat, "#F2E4D0", ear, 2.8, -6, size=.9 if ear == "round" else 1.0, bone="head")
    if tuft:
        for s in (-1, 1):
            spike(m, tuft, s * 3.7, -8.6, .2, 2.5, 1, (0, 0, s * 14), pattern="hair")
            m.box("head", -1.5, 0, -.5, 3, 3.5, 1, belly, rot=(0, 0, s * 24), pivot=(s * 3.6, -2.6, -1), key="chk")
    limbs(m, coat, 5 * big // .5 * .5, 5.5 * big // .5 * .5, belly, "#F4EEE0", 2, 4)
    hind(m, coat, 5, belly, "#F4EEE0")
    tail(m, coat, tail_segs, 3.5, tail_t, .06, tip=tip, drop=34, curl=-12)
    return m


def weretiger():
    m = cat_beast("weretiger", Marked("#F2A33C", "fur", "#2A1E1C"), Mat("#FFF6E2", "fur"), "#7CE05A", 1.1, Mat("#FFF1D6", "fur"), tip=Mat("#2A1E1C", "fur"))
    m.box("body", -4.5, 10, -3, 9, 3, 6, Mat("#4A5A8A", "cloth", trim="#C8D2F0"))
    return m


def lynx():
    return cat_beast("lynx", Marked("#CDB596", "fur", "#8A6A4E", "spots"), Mat("#F8F0E4", "fur"), "#8FE0F0", tuft="#2A2024", ear="cat", tail_segs=2, tail_t=3,
                     tip=Mat("#2A2024", "fur"))


def canine(name, coat, belly, eye, ruff=None, snout=5, tail_kw=None, ear="cat", back=None):
    m = creature(name, "fours")
    trunk(m, coat, belly, (9, 7, 6.5), (7, 6, 5), ruff=ruff)
    skull(m, coat, (6.5, 6, 6), (3.5, 3.5, snout), eye=eye, mask=belly)
    ears(m, coat, "#4A3A3E", ear, 2.2, -5.4, size=1.0, bone="head")
    if back:
        for i in range(6):
            spike(m, back, 0, -.5 + i * 2, 2.6, 4 - i * .3, 1.5, (-58, 0, (-1) ** i * 9), bone="body")
    limbs(m, coat, 4.5, 5, belly, CLAW, 1.5)
    hind(m, coat, 4.5, belly)
    tail(m, coat, **(tail_kw or dict(segs=4, seg=4, thick=3, fluffy=True, drop=30)))
    return m


def wolf():
    return canine("wolf", Mat("#8C90A2", "fur"), Mat("#E6E8F0", "fur"), "#F6D24A", Mat("#B8BCCC", "hair"))


def jackal():
    m = canine("jackal", Marked("#C99556", "fur", "#3A2C2A", "back"), Mat("#F0D9AE", "fur"), "#5AD0C0", None, 5.5, dict(segs=4, seg=3.5, thick=2, drop=28, tip=Mat("#2A2024", "fur")))
    gold = Mat("#E9B93F", "gold")
    m.box("body", -5, -.75, -3.75, 10, 2, 7.5, gold)
    m.box("body", -4, 10, -3, 8, 1.5, 6, gold)
    m.box("body", -1.5, 11, -3.25, 3, 6, .5, Mat("#F2EAD8", "cloth", trim="#3A8AC0"))
    return m


def hyena():
    m = canine("hyena", Marked("#B99A66", "fur", "#4A382E", "spots"), Mat("#4A3A34", "fur"), "#E8603A", None, 4, dict(segs=3, seg=3, thick=2, drop=20, tip=Mat("#3A2C2A", "fur")),
               "round", "#5A4438")
    return m


def boar():
    m = creature("boar", "fours")
    coat, sn = Mat("#7A4E34", "fur"), Mat("#C88A7A", "skin")
    trunk(m, coat, Mat("#A87A5A", "fur"), (11, 8, 8), (9, 6, 7), hump=1.5)
    skull(m, coat, (7.5, 6.5, 7), (4.5, 4, 4), eye="#E8503A", nose=None, mask=coat, y=1)
    m.box("head", -2.5, -3.6, -9.25, 5, 3.5, 1, sn, decals=[("front", 2, 2, ["KK..KK", "KK..KK"], {"K": "#5A2A2A"})])
    for s in (-1, 1):
        spike(m, BONE, s * 2.8, -1, -7, 5, 1.5, (18, 0, s * 26), pattern="stone")
    ears(m, coat, kind="side", x=2.4, y=-6.4, bone="head", size=.8)
    for i in range(7):
        spike(m, "#3A2620", 0, -6 + (i if i < 2 else 0), 3 if i < 2 else 3.4, 4, 2, (-50 - i * 6, 0, 0), bone="head" if i < 2 else "body") if i < 2 else \
            spike(m, "#3A2620", 0, -2 + (i - 2) * 2.4, 3.6, 4, 2, (-62, 0, (-1) ** i * 8), bone="body")
    limbs(m, coat, 5.5, 5.5, Mat("#3A2C2A", "stone"), "#D8CCB8", 1, 2)
    hind(m, coat, 5.5, Mat("#3A2C2A", "stone"), kind="hoof")
    tail(m, coat, 3, 2.5, 1, 0, tip=Mat("#3A2620", "fur"), drop=20)
    return m


def ape(name, coat, face, belly, eye, long=1.0, horn=None, top=None, back=None):
    m = creature(name)
    trunk(m, coat, belly, (13, 8, 8), (9.5, 6, 6.5), hump=2)
    skull(m, coat, (7.5, 7, 6.5), (5.5, 4, 2), eye=eye, nose=None, y=1, mask=face, brow=face)
    m.box("head", -3.5, -5.5, -5, 7, 2.5, 1, face, decals=[("front", 2, 1, ["KKK....KKK", "KIK....KIK", "KKK....KKK"], {"K": NIGHT, "I": eye})])
    if top:
        for i in range(4):
            spike(m, top, 0, -5.8 + i * .5, -2 + i * 1.5, 4 - i * .4, 2.5, (-24 - i * 12, 0, 0))
    if horn:
        horns(m, horn, "curl", 3, -5, -1, 6, 2, bone="head")
    if back:
        m.box("body", -5, 0, 3.6, 10, 8, 1, back)
    limbs(m, coat, 6.5, 7.5, face, None, elbow=None, length=13)
    for b in ARMS:
        c = -2.25 if b[0] == "r" else 2.25
        for i in range(4):
            m.box(b, c - 3.75 + i * 2, 10.5, -4, 1.5, 2.5, 3, face, key="kn")
    hind(m, coat, 5, face, None, "trunk")
    return m


def vulcan():
    m = ape("vulcan", Mat("#F0ECE4", "fur"), Mat("#6E5A72", "leather"), Mat("#C8BCD0", "fur"), "#F23A3A", horn="#4A3A4E", top="#F8F6F0")
    for s in (-1, 1):                                                       # the snowy vulcan's long pointed ears
        spike(m, "#6E5A72", s * 3.6, -3.4, 0, 5, 1.5, (0, 0, s * 76), pattern="leather")
    for i in range(3):
        m.box("body", -4.5, 1.5 + i * 2.5, -4.75, 9, 1, .5, Mat("#5A4A60", "fur"), decals=())
    return m


def forest_vulcan():
    leaf = Mat("#4E8A3A", "feather")
    m = ape("forest_vulcan", Mat("#6A8E46", "fur"), Mat("#8A6A4A", "wood"), Mat("#B8C878", "fur"), "#F2D23A", horn="#6A4A2E")
    for i in range(9):
        a = i * 40
        m.box("body", -1.75, 0, -.5, 3.5, 5.5, 1, leaf, rot=(26, a, 0), pivot=(math.sin(math.radians(a)) * 5, -1.5, math.cos(math.radians(a)) * 3.4), key="lf")
    for i, x in enumerate((-2, 0, 2)):
        m.box("head", -1.5, -4, -.5, 3, 4, 1, leaf, rot=(-20, x * 20, x * 12), pivot=(x, -5.5, 0), key="lh")
    m.box("head", -.75, -8.5, -.75, 1.5, 1.5, 1.5, Mat("#E8503A", "glow"), pivot=(0, 0, 0), rot=(0, 0, 0), glow=True)
    return m


def gorilla():
    m = ape("gorilla", Mat("#34323C", "fur"), Mat("#5A5460", "leather"), Mat("#5A5460", "leather"), "#F0B040", back=Mat("#B4B6C2", "fur"))
    m.box("head", -3, -9.5, -1.5, 6, 3, 5, Mat("#34323C", "fur"))
    return m


def rhino():
    m = creature("rhino", "fours")
    hide = Mat("#8E8E9A", "stone")
    plate = Mat("#74747F", "stone", trim="#5A5A66")
    trunk(m, hide, Mat("#B0ACB0", "stone"), (12, 8, 8), (10, 6, 7), hump=1.5)
    skull(m, hide, (7, 6, 7), (5.5, 4.5, 4.5), eye="#F0B040", nose=None, y=1, teeth=False)
    spike(m, "#EFE6D2", 0, -3.4, -7.6, 7, 3, (24, 0, 0), pattern="stone", tip="#A89A84")
    spike(m, "#EFE6D2", 0, -4.6, -4.4, 3.5, 2, (12, 0, 0), pattern="stone", tip="#A89A84")
    ears(m, hide, kind="round", x=2.6, y=-5.4, z=2, size=.7, bone="head")
    for i in range(3):
        m.box("body", -6.5 + i * .5, -.75 + i * 4, -3.75 + i * .25, 13 - i, 3.5, 8.5 - i * .5, plate, fn=lambda f, x, y, w, h, c: None if f == "front" else c)
    limbs(m, hide, 6, 6.5, plate, "#D8CCB8", 1, 3)
    plates(m, plate, y=-2.5, h=4, grow=1.4)
    hind(m, hide, 6, plate, "#D8CCB8", "trunk")
    tail(m, hide, 3, 3, 1.5, .1, end="tuft", drop=18)
    return m


def bison():
    m = creature("bison", "fours")
    coat, mane = Mat("#7A5638", "fur"), Mat("#3E2A20", "wool")
    trunk(m, coat, None, (12, 8, 8), (8.5, 6, 6), hump=3.5, ruff=mane)
    m.box("body", -6.5, -2.5, -4.5, 13, 8, 9, mane)
    skull(m, mane, (8, 7, 7), (5, 4, 3), eye="#F0C040", mask=coat, y=1)
    m.box("head", -4.25, -7, -4.5, 8.5, 3.5, 8, mane, .25)
    for i, x in enumerate((-1, 0, 1)):
        m.box("head", x * 1.25 - .5, 1, -6.5, 1, 4 - abs(x), 1.5, mane)
    horns(m, "#D8CCB8", "curl", 3.4, -4.6, -.5, 6, 2.5, tip="#2A2024", bone="head")
    limbs(m, coat, 6, 5.5, Mat("#2E2622", "stone"), None)
    m.box("right_arm", -5, -3, -3.5, 7, 6, 7, mane, key="sm"), m.box("left_arm", -2, -3, -3.5, 7, 6, 7, mane, key="sm")
    hind(m, coat, 5, Mat("#2E2622", "stone"), kind="hoof")
    tail(m, coat, 3, 3, 1.5, .1, tip=mane, end="tuft", drop=18)
    return m


def goat():
    m = creature("goat")
    coat = Mat("#E8E2D6", "wool")
    trunk(m, coat, None, (10, 7, 7), (8.5, 6, 6), ruff=Mat("#F8F4EC", "hair"))
    skull(m, Mat("#E8E2D6", "fur"), (6, 6, 6), (4, 3.5, 3.5), eye="#E8B030", kind="slit", teeth=False)
    m.box("head", -1.5, 1, -6, 3, 4.5, 1.5, Mat("#F8F4EC", "hair"))
    horns(m, "#8A7A66", "ram", 2.2, -5.6, 0, 9, 3, bone="head")
    ears(m, Mat("#D8CCBA", "fur"), kind="side", x=2, y=-5, bone="head", size=.8)
    limbs(m, coat, 5, 5, Mat("#4A3E38", "stone"), None)
    hind(m, coat, 5, Mat("#4A3E38", "stone"), kind="hoof")
    tail(m, coat, 1, 4, 3, drop=60)
    return m


def badger():
    m = creature("badger", "fours")
    coat, dark = Mat("#8A8488", "fur"), Mat("#26222A", "fur")
    trunk(m, coat, dark, (10.5, 7, 7), (9.5, 6, 7))
    
    skull(m, Striped("#F4F0EA", "fur"), (6.9, 6, 6.8), (3, 3, 4), eye="#F05A3A", kind="round", mask=Mat("#F4F0EA", "fur"))
    ears(m, dark, "#F4F0EA", "round", 2.8, -5.4, size=.7, bone="head")
    limbs(m, dark, 5, 6, dark, "#F4EEE0", 3.5, 4)
    hind(m, dark, 5, dark, "#F4EEE0")
    tail(m, coat, 2, 3.5, 3, drop=24, tip=Mat("#F4F0EA", "fur"))
    return m


def sand_beast():
    m = creature("sand_beast")
    sand, rock = Marked("#D9B777", "stone", "#A8834C", "cracks"), Mat("#A07A4A", "stone")
    trunk(m, sand, Mat("#EBD09A", "stone"), (13, 8, 8), (9, 6, 6), hump=1)
    skull(m, sand, (7, 6, 6.5), (6, 3, 2), eye="#7AF0E8", kind="glow", nose=None, y=.5, brow=rock)
    for i in range(6):
        x = (-5, -3, -1, 1.5, 3.5, 5)[i]
        spike(m, "#A07A4A", x, .5, 2.8, 6 - abs(x) * .5, 2.5, (-38, 0, x * 5), bone="body", pattern="stone", tip="#F0D8A0")
    limbs(m, sand, 6, 8, rock, "#6A5030", 2, 3)
    hind(m, sand, 6, rock, None, "trunk")
    for i in range(6):                                                      # grains that never stop falling
        m.box("body", -.5, 0, -.5, 1, 1, 1, Mat("#F0D8A0", "stone"), pivot=((i - 2.5) * 2.4, 13 + (i * 5 % 4), (i % 3 - 1) * 2), rot=(0, i * 30, 0), key="gr")
    return m


def croc():
    m = creature("croc")
    sc, belly = Mat("#4F7E46", "scale"), Mat("#D8D49A", "scale")
    trunk(m, sc, belly, (11, 7, 7), (9, 6, 6.5))
    skull(m, sc, (6.5, 4.5, 6), (5, 3, 9), eye="#F2D23A", kind="slit", nose=None, jaw=belly, open_jaw=14)
    for s in (-1, 1):
        m.box("head", s * 2 - 1, -6.25, -3, 2, 2, 2.5, sc, key="ey", decals=[("front", 1, 1, ["IK"], {"I": "#F2D23A", "K": NIGHT})])
        for i in range(4):
            m.box("head", s * 2.3 - .25, -1.2, -12 + i * 2, .5, 1, .5, Mat(BONE, "stone"), key="ct")
    for i in range(4):
        for s in (-1, 1):
            spike(m, "#3A6236", s * 2.4, 1 + i * 2.8, 3, 2, 1.5, (-86, 0, 0), bone="body", pattern="scale")
    limbs(m, sc, 5, 5.5, None, BONE, 1.5)
    hind(m, sc, 5.5, None, BONE, "trunk")
    e = tail(m, sc, 6, 4, 5, .13, drop=34, curl=-8)
    return m


def wyvern():
    m = creature("wyvern")
    sc, belly = Mat("#3E8A6E", "scale"), Mat("#C8E0A8", "scale")
    trunk(m, sc, belly, (10, 7, 7), (7.5, 6, 5.5))
    skull(m, sc, (6, 5.5, 7), (4, 3.5, 5.5), eye="#F26A3A", kind="slit", nose=None, jaw=belly, brow=sc)
    horns(m, "#E8DCC0", "back", 2, -5.4, 0, 8, 2, tip="#5A4A3A", bone="head")
    for i in range(4):
        spike(m, "#2C6A54", 0, .5 + i * 2.8, 3.2, 3.5, 1.5, (-74, 0, 0), bone="body", pattern="scale")
    limbs(m, sc, 4.5, 5, None, BONE, 2)
    hind(m, sc, 5, None, BONE)
    bat_wings(m, Mat("#8AC890", "leather"), "#2C6A54", 21)
    tail(m, sc, 6, 4, 3.5, .13, drop=44, curl=-10, end="barb")
    return m


BEASTS = [beast_soul, lizardman, iron_bull, black_bull, bear_arm, weretiger, vulcan, forest_vulcan, wyvern, boar, wolf, gorilla, rhino, badger, hyena, goat, jackal,
          sand_beast, lynx, bison, croc]


# ---------------------------------------------------------------- Satan Soul

def face_mark(m, col="#1E1424"):
    """The black crack over Mirajane's right eye."""
    m.box("head", -4, -8, -4, 8, 8, 8, Mat(col), .27,
          fn=lambda f, x, y, w, h, c: c if f == "front" and (x == 4 - (y % 4 == 1) + (y % 5 == 2) and y > 2 or y == 8 and x in (3, 5)) else None)


def satan_soul():
    """Mirajane's Satan Soul: silver hair on end, a scaled red-black outfit, clawed arms and bat wings."""
    m = creature("satan_soul", "face")
    sc, out = Mat("#5B4A78", "scale"), Mat("#7A1E3A", "cloth")
    skin = Mat("#F2D8CC", "skin")
    dress(m, out, skin, Mat("#D8A24A", "gold"))
    wild_hair(m, "#E9E4F4", "#FFFFFF", 5, 8)
    ears(m, skin, kind="elf")
    face_mark(m)
    limbs(m, sc, 4.5, 5.5, None, "#2A1A3A", 2, 4, elbow="#8A78B0")
    plates(m, Mat("#463660", "scale", trim="#A892D0"), y=2, h=2.5, grow=.9)
    hind(m, sc, 4.5, Mat("#463660", "scale"), "#2A1A3A")
    bat_wings(m, Mat("#8A3A6A", "leather"), "#463660", 21)
    tail(m, sc, 6, 4, 2.5, .1, drop=48, curl=-12, end="barb")
    return m


def halphas():
    """Halphas: greater wings, blue-green scales up to the neck, hair in long blades."""
    m = creature("halphas", "face")
    sc, dk = Mat("#3A7A8A", "scale"), Mat("#22495E", "scale", trim="#8AE0E8")
    trunk(m, sc, None, (8.5, 7, 4.75), (7.5, 6, 4.75))
    m.box("body", -4, 0, -2, 8, 5, 4, dk, 1)
    wild_hair(m, "#DDE8F4", "#8AD0E8", 5, 9, sweep=-44)
    horns(m, "#22495E", "back", 3.2, -6.5, -1, 7, 2, tip="#8AE0E8")
    ears(m, sc, kind="elf")
    face_mark(m)
    limbs(m, sc, 5, 6.5, dk, "#C8F0F4", 2.5, 4, elbow="#8AE0E8")
    hind(m, sc, 5, dk, "#C8F0F4")
    bat_wings(m, Mat("#5AB0C0", "leather"), "#22495E", 25, y=1)
    tail(m, sc, 7, 4, 3, .1, drop=48, curl=-10, end="barb")
    for b in ARMS:
        m.box(b, -.5, 0, -.5, 1, 5, 1, Mat("#BFF4FF", "glow"), rot=(12, 0, 8), pivot=((-3.6 if b[0] == "r" else 3.6), 3.5, -2.5), glow=True)
    return m


def sitri():
    """Sitri: a demon of war in dark plate with fire at the shoulders, wrists and ankles."""
    m = creature("sitri", "face")
    arm, em = Mat("#3A2430", "metal"), Mat("#E8A23A", "gold")
    skin = Mat("#E9C0A8", "skin")
    dress(m, arm, skin, em, neck=2)
    wild_hair(m, "#F4EDE6", "#FF9A3A", 5, 9, sweep=-20)
    horns(m, "#3A2430", "curl", 3, -6.4, -1, 7, 2.5, tip="#FF7A2A")
    ears(m, skin, kind="elf")
    limbs(m, arm, 4.5, 5.5, em, "#FFB03A", 2, 4)
    hind(m, arm, 4.5, arm, "#FFB03A")
    for b in ARMS:
        s = -1 if b[0] == "r" else 1
        flame(m, b, s * 2, -2.4, 0, 1.3, lean=(0, s * 18))
        flame(m, b, s * 3.6, 5, .5, 1, lean=(20, s * 60))
    for b in LEGS:
        flame(m, b, (-1 if b[0] == "r" else 1) * 2.2, 9, 1, .9, lean=(-30, 0))
    skirt(m, Mat("#8A1E2A", "cloth", trim="#FF9A3A", trim_px=2), 10, 7, 16, 8, split=True)
    bat_wings(m, Mat("#D8502A", "leather"), "#3A2430", 21)
    tail(m, arm, 5, 4, 2, .08, drop=48, end="flame")
    return m


def alegria():
    """Alegria: the prison demon. White hair, a violet gown of living flesh and spines, one bar over the eye."""
    m = creature("alegria", "face")
    flesh, gown = Mat("#C04A8A", "scale"), Mat("#4A2A66", "cloth", trim="#F08AC8", trim_px=2)
    dress(m, gown, Mat("#F2D8CC", "skin"), Mat("#F08AC8", "scale"), 4)
    wild_hair(m, "#F6F0FA", "#F08AC8", 5, 7, sweep=-58)
    for i in range(3):
        lock(m, "#F6F0FA", (i - 1) * 2.4, -2, 4.4, 3, 13 - abs(i - 1), 1.5, (10, 0, (i - 1) * -6))
    horns(m, "#4A2A66", "ram", 3, -6.6, -1, 7, 2.5)
    limbs(m, flesh, 4.5, 6, gown, "#F8E0F0", 2.5, 4, elbow="#F08AC8")
    skirt(m, gown, 10, 13, 13, 9)
    hind(m, flesh, 3.5, None, "#F8E0F0")
    for i in range(4):
        s = -1 if i % 2 else 1
        m.bone(f"crab{i // 2}{'l' if s > 0 else 'r'}", (s * 2.6, 3 + i // 2 * 4, 2.4), (18 - i * 8, 0, s * (64 + i * 14)), "body")
        nm = f"crab{i // 2}{'l' if s > 0 else 'r'}"
        prev = nm
        for k in range(4):
            if k:
                m.bone(f"{nm}{k}", (0, -4, 0), (0, 0, -s * 24), prev)
                prev = f"{nm}{k}"
            t = 2.5 - k * .5
            m.box(prev, -t / 2, -4.5, -t / 2, t, 5, t, flesh if k < 3 else Mat("#F08AC8", "glow"))
    return m


def small_demon(name, skin, belly=None, eye="#FFE05A", pattern="leather", w=(8.5, 6.5, 5), arm=(4, 4.5), claws=CLAW, legs_kind="paw", cloth=None):
    m = creature(name)
    coat = Mat(skin, pattern)
    trunk(m, coat, Mat(belly, pattern) if belly else None, w, (w[0] - 1.5, 6, w[2] - .5))
    limbs(m, coat, arm[0], arm[1], None, claws, 1.5)
    hind(m, coat, 4.5, None, claws, legs_kind)
    if cloth:
        m.box("body", -w[0] / 2 + .5, 10, -w[2] / 2 - .25, w[0] - 1, 2.5, w[2] + .5, Mat(cloth, "leather"))
        for z in (-w[2] / 2 - .5, w[2] / 2):
            m.box("body", -2, 12, z, 4, 5, .5, Mat(cloth, "leather"))
    return m, coat


def imp():
    m, c = small_demon("imp", "#C8402E", "#F08A5A", cloth="#3A2430")
    skull(m, c, (8, 6.5, 6.5), (4.5, 2.5, 1.5), eye="#FFE05A", kind="glow", nose=None)
    horns(m, "#2A1A22", "up", 2.4, -5.8, -1, 5, 2, bone="head")
    ears(m, c, kind="side", x=3, y=-6, bone="head", size=1.1)
    tail(m, c, 6, 3.5, 1.5, .02, drop=48, curl=-18, end="barb")
    return m


def gargoyle():
    m = creature("gargoyle")
    c, d = Marked("#8C8C98", "stone", "#565662", "cracks"), Mat("#6A6A76", "stone")
    trunk(m, c, d, (11, 8, 7), (8.5, 6, 6), hump=1)
    skull(m, c, (7, 6.5, 6.5), (5, 3.5, 2.5), eye="#FF8A3A", kind="glow", nose=None, brow=d)
    horns(m, "#565662", "back", 2.4, -6, -1, 7, 2.5, bone="head")
    ears(m, c, "#565662", "cat", 3.4, -4.6, bone="head", size=.8)
    limbs(m, c, 5.5, 6.5, d, "#4A4A54", 2, 3, elbow="#565662")
    hind(m, c, 5.5, d, "#4A4A54")
    bat_wings(m, Mat("#7A7A86", "stone"), "#565662", 20)
    tail(m, c, 5, 4, 2.5, .1, drop=44, end="barb")
    return m


def hellhound():
    m = canine("hellhound", Marked("#2E2226", "fur", "#FF7A2A", "cracks"), Mat("#4A2A28", "fur"), "#FFD23A", None, 5, dict(segs=3, seg=3.5, thick=2, drop=30, end="flame"), "cat")
    for i in range(6):
        flame(m, "body", 0, .5 + i * 1.9, 3, 1.4 - i * .1, lean=(-60, (-1) ** i * 14))
    for k in (-1, 0, 1):
        flame(m, "head", k * 1.8, -5.6, 1, 1.3, lean=(-34, k * 20))
    for b in ARMS + LEGS:
        flame(m, b, 0, 9 if b in ARMS else 8.4, 2.4 if b in LEGS else 2, .8, lean=(-50, 0))
    return m


def shade():
    m = creature("shade")
    c, veil = Mat("#2A2438", "cloth"), Mat("#3A3250", "cloth", trim="#8A6AE0")
    trunk(m, c, None, (9, 7, 5.5), (7, 6, 4.5))
    m.box("head", -4, -8, -4, 8, 8, 8, veil, .75, fn=lambda f, x, y, w, h, cc: None if f == "bottom" or f == "front" and 3 < x < w - 4 and y > 4 else cc)
    m.box("head", -3.5, -7.5, -3.5, 7, 7.5, 7, Mat("#0E0A16"), decals=[("front", 2, 6, ["PP......PP", "WPP....PPW", ".PP....PP."], {"P": "#B88AFF", "W": "#FFFFFF"})])
    for i in range(3):
        spike(m, "#3A3250", (i - 1) * 2.4, -7.6, 2.5, 6 - abs(i - 1), 3, (-50, 0, (i - 1) * 14), bone="head", pattern="cloth")
    limbs(m, c, 4, 4, Mat("#1A1426", "cloth"), "#B88AFF", 3, 4)
    for b in LEGS:
        m.box(b, -2.25, -1, -2.25, 4.5, 8, 4.5, c, key="sl")
        for i in range(3):
            m.box(b, -1.5 + i, 7, -1 + i * .5, 1.5, 4.5 - i, 1.5, veil, key=f"sw{i}")
    skirt(m, veil, 9, 12, 12, 9)
    m.box("body", -5, -1, 2.4, 10, 20, .5, veil, rot=(10, 0, 0), fn=lambda f, x, y, w, h, cc: None if f in ("front", "back") and y > h - 8 and (x // 2 + y // 3) % 2 else cc)
    return m


def goblin():
    m, c = small_demon("goblin", "#6E9E48", "#A8C878", "#F23A3A", "leather", (8, 6, 5), cloth="#6A4A2E")
    skull(m, c, (8.5, 6.5, 6.5), (4.5, 3, 1), eye="#F2D23A", kind="round", nose=None)
    m.box("head", -1, -4, -7.5, 2, 2, 4, c)
    ears(m, c, kind="side", x=3.2, y=-6.4, bone="head", size=1.4)
    m.box("head", -5.25, -8, -4.5, 10.5, 1.5, 9, Mat("#8A2E2E", "cloth"))
    m.box("body", -4.5, -.5, -3, 9, 2, 6, Mat("#8A6A4A", "leather"))
    return m


def gremlin():
    m, c = small_demon("gremlin", "#5878A8", "#B8CCE8", "#FFF05A", "fur", (8, 6, 5))
    skull(m, c, (8, 6.5, 6.5), (4, 2.5, 1.5), eye="#FFF05A", kind="glow", nose=None)
    ears(m, c, "#F2B8C8", "cat", 3.6, -5.2, bone="head", size=1.7)
    for i in range(3):
        m.box("head", -.5, -4, -.5, 1, 4.5, 1, Mat("#FFF05A", "glow"), rot=(0, 0, (i - 1) * 34), pivot=((i - 1) * 1.2, -6, 0), glow=True, key="zp")
    bat_wings(m, Mat("#88A8D8", "leather"), "#3A5078", 13)
    tail(m, c, 4, 3.5, 1.5, .02, drop=40, tip=Mat("#FFF05A", "glow"))
    return m


def wisp():
    m = creature("wisp")
    blue = ("#4AA8F0", "#8AE0FF", "#F0FFFF")
    c, g = Mat("#6AB8E8", "glow"), Mat("#C8F4FF", "glow")
    trunk(m, c, g, (7.5, 6, 5), (6, 6, 4))
    m.box("head", -3.5, -7.5, -3.5, 7, 7, 7, c, decals=[("front", 2, 5, ["KKK....KKK", "KKK....KKK", ".K......K."], {"K": "#123A5A"}), ("front", 5, 11, ["KKKK"], {"K": "#123A5A"})])
    for k in range(5):
        flame(m, "head", (k - 2) * 1.5, -6.8, (k % 2) * 2 - .5, 1.7 - abs(k - 2) * .25, blue, lean=(-14, (k - 2) * 12))
    limbs(m, c, 3.5, 4, g, None)
    for b in ARMS:
        flame(m, b, 0, 10, 0, 1, blue, down=True)
    for b in LEGS:
        m.box(b, -1.75, -1, -1.75, 3.5, 6, 3.5, c, key="wl")
        flame(m, b, 0, 5, 0, 1.6, blue, down=True)
    return m


def ghoul():
    m, c = small_demon("ghoul", "#8C9C86", None, "#F23A3A", "skin", (8, 6.5, 5), cloth="#5A4A4A")
    skull(m, c, (7, 7, 6.5), (4.5, 3.5, 1), eye="#F23A3A", kind="round", nose=None, open_jaw=18, mask=c)
    for i in range(4):
        m.box("body", -3.5, 1.5 + i * 1.6, -2.75, 7, .5, .5, Mat("#D8DCC8", "stone"))
    for i in range(4):
        lock(m, "#3A3A36", -3 + i * 2, -8, 3.8, 2, 9 - i % 2 * 3, 1, (8, 0, 0))
    m.box("body", -4.5, 0, -2.75, 4, 7, 5.5, Mat("#5A4A4A", "cloth"), fn=lambda f, x, y, w, h, cc: None if y > h - 5 and (x + y) % 3 == 0 else cc)
    return m


def kobold():
    m, c = small_demon("kobold", "#B0683E", "#E8C08A", "#F2D23A", "scale", (8.5, 6.5, 5.5), cloth="#4A3A5A")
    skull(m, c, (6.5, 5.5, 6), (3.5, 3, 4.5), eye="#F2D23A", kind="slit", nose=None)
    horns(m, "#E8DCC0", "back", 2, -5.2, 0, 5, 1.5, bone="head")
    m.box("body", -5, 0, -3.25, 10, 5, 6.5, Mat("#7A7E8C", "metal"))
    m.box("left_arm", -1.5, -3, -3, 5.5, 3.5, 6, Mat("#7A7E8C", "metal"))
    for i in range(3):
        spike(m, "#E8743A", 0, -4.6, -1 + i * 1.8, 3, 1.5, (-30 - i * 10, 0, 0), pattern="scale")
    tail(m, c, 5, 3.5, 3, .13, drop=40)
    return m


def gorgon():
    m = creature("gorgon")
    sc, belly = Mat("#5E8E50", "scale"), Mat("#D8E0A0", "scale")
    trunk(m, sc, belly, (8.5, 7, 5), (7, 6, 4.75))
    m.box("body", -4.5, 1, -3, 9, 5, 6, Mat("#D8A83A", "gold"))
    m.box("head", -3.75, -7.75, -3.75, 7.5, 7.75, 7.5, Mat("#9ABE84", "skin"),
          decals=[("front", 1, 6, ["KKKK.....KKKK", "KIII.....IIIK", ".III.....III."], {"K": NIGHT, "I": "#FF5AC8"}), ("front", 5, 12, ["KKKKK", ".W.W."], {"K": "#5A2A44", "W": "#FFFFFF"})])
    for i in range(9):                                                      # a head of snakes
        a = i * 40 + 20
        x, z = math.sin(math.radians(a)) * 3, math.cos(math.radians(a)) * 3
        prev = crest(m)
        for k in range(4):
            nm = f"sn{i}{k}"
            m.bone(nm, (x, -7, z) if k == 0 else (0, -2.6, 0), (z * 14, 0, x * 13) if k == 0 else ((24, 0, (-1) ** i * 24) if k == 1 else (-26, 0, (-1) ** i * -30)), prev)
            t = 1.5 if k < 3 else 2
            m.box(nm, -t / 2, -3, -t / 2, t, 3, t, Mat("#4A7A3E" if i % 2 else "#6FA052", "scale"), key=f"sn{k}{i % 2}",
                  decals=[("front", 0, 1, ["IKKI"], {"I": "#FFE05A", "K": "#4A7A3E"})] if k == 3 else ())
            prev = nm
    limbs(m, sc, 4.5, 5, None, "#D8A83A", 2.5, 4)
    hind(m, sc, 5, None, "#D8A83A")
    tail(m, sc, 7, 4, 4, .11, drop=50, curl=-8)
    return m


def banshee():
    m = creature("banshee")
    pale, gown = Mat("#C8D4F4", "skin"), Mat("#8C9CD0", "cloth", trim="#E8F0FF", trim_px=2)
    trunk(m, gown, None, (8.5, 6, 5), (6.5, 7, 4.5))
    m.box("head", -3.75, -7.75, -3.75, 7.5, 7.75, 7.5, pale, decals=[("front", 2, 5, ["KKK.....KKK", "KWK.....KWK", "KKK.....KKK", ".K.......K."], {"K": "#2A3058", "W": "#BFF4FF"}), ("front", 5, 11, ["KKKKK", "KKKKK", ".KKK."], {"K": "#1A1C38"})])
    hair(m, "#EEF2FF", fringe=lambda x: 3 + x % 2, side=16, back=16, grow=.4)
    for i in range(7):
        a = math.radians(90 + 30 * (i - 3) - 90)
        lock(m, "#EEF2FF", math.sin(a) * 4, -6, 3 + math.cos(a), 3, 18 - abs(i - 3) * 2, 1, (26, math.degrees(a), 0))
    limbs(m, gown, 4, 5.5, pale, "#E8F0FF", 2.5, 4)
    skirt(m, gown, 9, 15, 11, 10)
    for b in LEGS:
        m.box(b, -1.75, -1, -1.75, 3.5, 11, 3.5, gown, key="bl")
    return m


def mephit():
    m, c = small_demon("mephit", "#8A3024", "#F08A3A", "#FFF05A", "stone", (8, 6, 5))
    skull(m, c, (7.5, 6.5, 6.5), (4, 2.5, 1.5), eye="#FFF05A", kind="glow", nose=None)
    for k in (-1, 0, 1):
        flame(m, "head", k * 2.2, -6, 0, 1.5 - abs(k) * .3, ("#D8502A", "#FF9A3A", "#FFE07A"), lean=(-20, k * 22))
    bat_wings(m, Marked("#D8602E", "leather", "#FFC24A", "cracks"), "#5A2018", 15, tatter=True)
    tail(m, c, 4, 3.5, 2, .1, end="flame")
    return m


def sprite():
    m, c = small_demon("sprite", "#6E4890", "#C08AE0", "#8AFFC8", "skin", (7.5, 6, 4.75), (4, 4.5), "#2A1A3A")
    skull(m, c, (7, 6.5, 6.5), None, eye="#8AFFC8", kind="glow")
    m.box("head", -1.5, -2, -4, 3, .5, .5, Mat("#2A1A3A"))
    ears(m, c, kind="side", x=2.6, y=-6, bone="head", size=1.2)
    for s in (-1, 1):
        m.box("head", -.25, -5, -.25, .5, 5, .5, Mat("#2A1A3A"), rot=(24, 0, s * 22), pivot=(s * 1.4, -6, -2), key="an")
        m.box("head", -.75, -6.5, -.75, 1.5, 1.5, 1.5, Mat("#8AFFC8", "glow"), rot=(24, 0, s * 22), pivot=(s * 1.4, -6, -2), glow=True, key="ab")
    for s, n in ((-1, "wing_r"), (1, "wing_l")):
        m.bone(n, (s * 1.4, 2.5, 2.6), (0, -s * 28, 0), "body")
        for i, (a, ln) in enumerate(((42, 13), (100, 9))):
            m.box(n, -2.5, -ln, -.25, 5, ln, .5, Mat("#B08AF0", "feather", top="#8AFFC8", trim_px=2), rot=(0, 0, s * a), pivot=(0, i * 1.5, 0), key=f"fw{i}",
                  fn=lambda f, x, y, w, h, cc: None if f in ("front", "back") and (min(x, w - 1 - x) < (4 - y if y < 4 else (y - h + 5) * .8 if y > h - 5 else 0)) else cc)
    hood_leaf = Mat("#3A2A5A", "feather", trim="#8AFFC8")
    skirt(m, hood_leaf, 9, 6, 20, 7)
    return m


DEMONS = [satan_soul, halphas, sitri, alegria, gorgon, imp, gargoyle, hellhound, shade, goblin, gremlin, wisp, ghoul, kobold, banshee, mephit, sprite]


# ---------------------------------------------------------------- Animal Soul

def animal(name, coat, belly, *f, paws=None, claws=CLAW, claw=1, fluff=None, legs_kind="paw", hooded=True, arm=(4, 4.5), chest=(8.5, 7, 5)):
    m = creature(name, "face", *f)
    trunk(m, coat, belly, chest, (chest[0] - .5, 6, 4.75))
    if hooded:
        hood(m, coat)
    if fluff:
        for i in range(9):
            a = i * 40
            m.box("body", -1.5, 0, -1, 3, 3, 2, fluff, rot=(38, a, 0), pivot=(math.sin(math.radians(a)) * 2.8, -1, math.cos(math.radians(a)) * 1.8), key="nf")
    limbs(m, coat, arm[0], arm[1], paws, claws, claw)
    hind(m, coat, 4.5, paws, claws, legs_kind)
    return m


def cat():
    c, w = Marked("#F2C28A", "fur", "#C88A4A"), Mat("#FFF6E8", "fur")
    m = animal("cat", c, w, "fours", paws=w, claws="#F8F0E4", claw=1.5, fluff=w)
    ears(m, c, "#F2A8B4", "cat", 2.8, -8, size=1.15)
    m.box("body", -4.5, -.25, -2.75, 9, 1.5, 5.5, Mat("#D83A4A", "cloth"))
    m.box("body", -1, 1, -3.75, 2, 2, 1.5, Mat("#F2C230", "gold"))
    tail(m, c, 6, 3.5, 2, 0, tip=w, drop=30, curl=-20)
    return m


def bird():
    c, w = Mat("#4A9AE0", "feather"), Mat("#F4F8FF", "feather")
    m = animal("bird", c, w, claws=None, paws=w, legs_kind="bird")
    m.box("head", -1.5, -8.5, -6.5, 3, 1.5, 2.5, Mat("#F2A23A", "gold"), .1)
    for k in (-1, 0, 1):
        spike(m, "#4A9AE0", k * 1.3, -8.2, 0, 5, 2, (-30, 0, k * 16), bone=crest(m), pattern="feather", tip="#F8D24A")
    bird_wings(m, c, "#F8D24A", 18)
    for k in (-1, 0, 1):
        m.box("body", -1.25, 0, -.25, 2.5, 8, .5, c, rot=(38, 0, -k * 18), pivot=(k, 10.5, 2), key="bt2")
    return m


def rabbit():
    c, w = Mat("#F6F0EC", "fur"), Mat("#FFFFFF", "fur")
    m = animal("rabbit", c, w, paws=w, claws=None, fluff=w)
    ears(m, c, "#F2A8B4", "long", y=-8)
    for b in LEGS:                                                          # big kicking feet
        m.box(b, -2.5, 9.75, -4.5, 5, 2.5, 7.5, w, key="rf", decals=[("bottom", 3, 3, ["PPPP"] * 3, {"P": "#F2A8B4"})])
    m.box("body", -2, 9, 2, 4, 4, 3.5, w)
    m.box("body", -4.5, -.25, -2.75, 9, 1.5, 5.5, Mat("#5A8AE0", "cloth"))
    return m


def penguin():
    c, w = Mat("#2E3A5A", "feather"), Mat("#FFFFFF", "feather")
    m = creature("penguin", "face")
    m.box("body", -6, -1, -4.5, 12, 14, 9, c)
    m.box("body", -4.5, 1, -5.25, 9, 12, 1.5, w)
    m.box("body", -2.5, -1, -5.25, 5, 2.5, 1, Mat("#F8C83A", "feather"))
    hood(m, c, grow=.8)
    m.box("head", -1.75, -8.5, -7.5, 3.5, 1.5, 3.5, Mat("#F2A23A", "gold"))
    for b in ARMS:
        s = -1 if b[0] == "r" else 1
        m.box(b, -1 + s * 1.5, -2, -2.5, 2, 12, 5, c, rot=(0, 0, 0), key="fl")
    for b in LEGS:
        m.box(b, -2.5, 0, -2.5, 5, 10.5, 5, c, key="pl")
        m.box(b, -2.75, 10.5, -4.5, 5.5, 1.5, 7, Mat("#F2A23A", "leather"), key="pf")
    return m


def harpy():
    """Harpy: green feathers, winged arms and bird's legs."""
    c, w = Mat("#4E9E6E", "feather"), Mat("#F2E6C0", "feather")
    m = creature("harpy", "face")
    skin = Mat("#F2D3B8", "skin")
    m.box("body", -4, 0, -2, 8, 12, 4, skin, .3)
    m.box("body", -4, 2, -2, 8, 4, 4, c, .7)
    m.box("body", -4, 9, -2, 8, 3.5, 4, c, .7)
    ears(m, c, "#F2E6C0", "cat", 3.4, -6.6, size=1.2)
    for k in (-1, 0, 1):
        spike(m, "#4E9E6E", k * 1.4, -8, 1, 6, 2, (-44, 0, k * 14), bone=crest(m), pattern="feather", tip="#F2E6C0")
    limbs(m, c, 4.5, 5, Mat("#E8A23A", "scale"), "#3A3028", 2.5, 4)
    arm_feathers(m, c, Mat("#F2E6C0", "feather"), 11, 6)
    hind(m, c, 5.5, Mat("#E8A23A", "scale"), None, "bird")
    bird_wings(m, c, "#F2E6C0", 20, n=8, width=3)
    for k in (-1, 0, 1):
        m.box("body", -1.25, 0, -.25, 2.5, 9, .5, c, rot=(34, 0, -k * 18), pivot=(k, 10.5, 2), key="ht")
    return m


def griffin():
    c, g = Mat("#E8C060", "fur"), Mat("#FFF8E8", "feather")
    m = animal("griffin", c, g, paws=Mat("#E8A23A", "scale"), claws="#3A3028", claw=2, fluff=g, hooded=False, arm=(5, 5.5), chest=(9.5, 7, 6))
    hood(m, g)
    m.box("head", -1.75, -9, -7.5, 3.5, 2, 3.5, Mat("#F2A23A", "gold"))
    m.box("head", -1, -7.25, -7.5, 2, 1.5, 1, Mat("#D8822A", "gold"))
    ears(m, g, "#E8C060", "cat", 3, -8, size=1.1)
    bird_wings(m, g, "#C8923A", 22, n=8, width=3)
    tail(m, c, 5, 4, 1.5, 0, tip=Mat("#8A5A2A", "hair"), end="tuft", drop=34)
    return m


def fox():
    """Nine tails, as on Lisanna's Nine-Tailed Fox."""
    c, w = Mat("#E8743A", "fur"), Mat("#FFF4E4", "fur")
    dk = Mat("#4A2A24", "fur")
    m = animal("fox", c, w, "fours", paws=dk, claws="#F8F0E4", fluff=w)
    ears(m, c, "#4A2A24", "cat", 2.8, -8, size=1.35)
    for i in range(9):
        a = (i - 4) * 21
        nm = f"ft{i}"
        m.bone(nm, (0, 10.5, 2), (152 - abs(i - 4) * 5, 0, -a), "body")
        m.box(nm, -1.25, 0, -1.25, 2.5, 7, 2.5, c, key="n0")
        m.bone(nm + "b", (0, 6.5, 0), (-16, 0, -(i - 4) * 3), nm)
        m.box(nm + "b", -1.75, 0, -1.75, 3.5, 7, 3.5, c, key="n1")
        m.bone(nm + "c", (0, 6.5, 0), (-20, 0, 0), nm + "b")
        m.box(nm + "c", -1.25, 0, -1.25, 2.5, 4.5, 2.5, w, key="n2")
    return m


def owl():
    c, w = Marked("#A07E5A", "feather", "#6A4E36", "spots"), Mat("#F4E8D0", "feather")
    m = animal("owl", c, w, claws=None, paws=Mat("#E8B04A", "scale"), legs_kind="bird", fluff=w)
    for s in (-1, 1):
        spike(m, "#6A4E36", s * 3, -8, -2, 4, 2, (8, 0, s * 26), bone=crest(m), pattern="feather")
        m.box("head", s * 2 - 1.5, -9.25, -4.75, 3, 2.5, .75, Mat("#F2C23A", "glow"), key="oe", decals=[("front", 2, 1, ["KK", "KK", "KK"], {"K": NIGHT})])
    m.box("head", -.75, -7.75, -5.5, 1.5, 1.5, 1.5, Mat("#E8A23A", "gold"))
    bird_wings(m, c, "#F4E8D0", 19, n=8, width=3)
    return m


def hawk():
    c, w = Marked("#8E6844", "feather", "#4A3424", "hoops"), Mat("#F2E2C4", "feather")
    m = animal("hawk", c, w, claws="#2A2024", claw=2, paws=Mat("#F2C23A", "scale"), legs_kind="bird")
    m.box("head", -1.5, -9, -7, 3, 1.75, 3, Mat("#F2C23A", "gold"))
    m.box("head", -.75, -7.5, -7, 1.5, 1.5, 1, Mat("#2A2024", "stone"))
    for k in (-1, 0, 1):
        spike(m, "#5A3E28", k * 1.8, -8, 1.5, 5, 2.5, (-66, 0, k * 16), bone=crest(m), pattern="feather")
    bird_wings(m, c, "#4A3424", 24, n=7, width=2.5)
    for k in (-1, 0, 1):
        m.box("body", -1.5, 0, -.25, 3, 9, .5, Mat("#C8623A", "feather", trim="#4A2A1E", trim_px=2), rot=(36, 0, -k * 16), pivot=(k, 10.5, 2), key="hk")
    return m


def bat():
    c, w = Mat("#54426A", "fur"), Mat("#A890C0", "fur")
    m = animal("bat", c, w, claws=BONE, claw=2, fluff=w)
    ears(m, c, "#E8A8C0", "cat", 3, -8, size=1.9)
    for s in (-1, 1):
        m.box("head", s * 1.6 - .25, -6.3, -4.9, .5, 1.25, .5, Mat("#FFFFFF"), key="bf")
    bat_wings(m, Mat("#8A5A8A", "leather"), "#3A2C4E", 20)
    return m


def duck():
    c, w = Mat("#F4DE62", "feather"), Mat("#FFF8D8", "feather")
    m = animal("duck", c, w, claws=None, paws=c, arm=(4, 4.5))
    m.box("head", -2.25, -8.75, -7.75, 4.5, 1, 4, Mat("#F2902A", "gold"))
    m.box("head", -2, -7.75, -6.75, 4, .5, 2.5, Mat("#D8742A", "gold"))
    for i in range(2):
        spike(m, "#F4DE62", i * 1.2 - .5, -8.4, 2, 4, 1.5, (-30 + i * 40, 0, 0), bone=crest(m), pattern="feather")
    arm_feathers(m, c, w, 8, 5)
    for b in LEGS:
        m.box(b, -3, 11, -5, 6, 1, 7, Mat("#F2902A", "leather"), key="wf")
        m.box(b, -1.25, 7, -1.25, 2.5, 4, 2.5, Mat("#F2902A", "leather"), key="wl")
    bird_wings(m, c, "#FFF8D8", 11, n=5, width=3)
    m.box("body", -2.5, 9, 1.5, 5, 3, 5, c, rot=(-0, 0, 0))
    m.box("body", -1.5, 7.5, 5, 3, 2.5, 2.5, w)
    return m


def sea_tail(m, coat, fin, belly=None):
    """The tail that replaces the legs in water (drawn only while swimming)."""
    m.bone("fin_tail", (0, 11, 0), (6, 0, 0), "body")
    prev = "fin_tail"
    for i, (w, d, l) in enumerate(((7.5, 5, 5), (6, 4.5, 5), (4.5, 3.5, 4.5), (3, 2.5, 4))):
        nm = "fin_tail" if i == 0 else f"fin_tail{i}"
        if i:
            m.bone(nm, (0, (5, 5, 4.5)[i - 1] - .5, 0), (4, 0, 0), prev)
        m.box(nm, -w / 2, 0, -d / 2, w, l, d, coat)
        prev = nm
    for s in (-1, 1):
        m.box(prev, -2, 0, -.5, 4, 9, 1, fin, rot=(0, 0, -s * 52), pivot=(0, 2.5, 0),
              fn=lambda f, x, y, w, h, c: None if f in ("front", "back") and y > h - 6 and (abs(x - w / 2 + .5) > (h - y) * .7) else c)


def fish():
    c, f = Mat("#4FA8E0", "scale"), Mat("#F8C85A", "feather")
    m = animal("fish", c, Mat("#D8F0FF", "scale"), "mermaid", claws=None, paws=f, arm=(4, 4.5))
    spine = lambda ff, x, y, w, h, cc: None if ff in ("left", "right") and y < (x if x < w / 2 else w - x) * -.5 + 4 else cc
    m.box(crest(m), -.5, -6, -4, 1, 6.5, 9, f, rot=(-6, 0, 0), pivot=(0, -8, 0), fn=spine)
    for s in (-1, 1):
        m.box(crest(m), 0 if s > 0 else -4.5, -2.5, -.25, 4.5, 5, .5, f, rot=(0, -s * 34, 0), pivot=(s * 4.3, -4, 0), key="gf")
    for b in ARMS:
        s = -1 if b[0] == "r" else 1
        m.box(b, 0 if s > 0 else -4, 0, -.25, 4, 7, .5, f, rot=(0, -s * 60, 0), pivot=(s * 2.4, 2, 1), key="af",
              fn=lambda ff, x, y, w, h, cc: None if ff in ("front", "back") and y > h * .4 + (abs(x - w / 2)) else cc)
    for b in LEGS:
        m.box(b, -.25, 5, 1.5, .5, 5, 4, f, key="lf")
        m.box(b, -2.5, 11, -5, 5, 1, 7, f, key="ff")
    sea_tail(m, c, f)
    return m


def dolphin():
    c, w = Mat("#5A9EDC", "skin"), Mat("#F0F8FF", "skin")
    m = animal("dolphin", c, w, "mermaid", claws=None, arm=(4.5, 4.5))
    m.box("head", -2, -9, -8, 4, 2, 4, c)
    m.box("head", -1.75, -7.25, -7.5, 3.5, .75, 3.5, w)
    m.box("body", -.75, -6, 0, 1.5, 7, 5, c, rot=(-50, 0, 0), pivot=(0, 5, 1), key="df")
    for b in ARMS:
        s = -1 if b[0] == "r" else 1
        m.box(b, -1 + s * 1.2, 5, -3.5, 1.5, 6, 6, c, rot=(0, 0, 0), key="flp")
    sea_tail(m, c, c)
    return m


def otter():
    c, w = Mat("#8E6846", "fur"), Mat("#F0E0C4", "fur")
    m = animal("otter", c, w, "fours", paws=Mat("#5E4430", "fur"), claws=None, fluff=w)
    ears(m, c, "#5E4430", "round", 3.8, -7, size=.8)
    tail(m, c, 5, 4, 4.5, .13, drop=28, curl=-10)
    m.box("body", -1.5, 4, -4.25, 3, 2.5, 1.5, Mat("#D8C8B8", "stone"))       # its favourite stone
    return m


def turtle():
    c, w = Mat("#5AA06A", "scale"), Mat("#E8E0A8", "leather")
    sh = Marked("#7A5A34", "stone", "#4A3420", "cracks")
    m = animal("turtle", c, w, claws=BONE, arm=(5, 5.5))
    m.box("body", -6.5, -1, 2, 13, 14, 3, sh)
    m.box("body", -5, 1, 5, 10, 10, 2, sh)
    m.box("body", -3, 3, 7, 6, 6, 1, Mat("#9A7644", "stone"))
    m.box("body", -7, 12, 1.75, 14, 1.5, 3.5, Mat("#C8A85A", "stone"))
    m.box("body", -5, .5, -3.5, 10, 11.5, 1.5, w)
    m.box("left_arm", 2.5, 0, -4, 1.5, 9, 8, sh)
    tail(m, c, 2, 3, 2, .3, drop=40)
    return m


def crab():
    c, d = Mat("#DC5C40", "stone"), Mat("#F6C8A0", "stone")
    m = animal("crab", c, d, claws=None, arm=(4.5, 5), chest=(10, 7, 6))
    for s in (-1, 1):
        b = crest(m)
        m.box(b, -.5, -4, -.5, 1, 4.5, 1, c, rot=(0, 0, s * 14), pivot=(s * 2.2, -8.4, -2), key="es")
        m.box(b, -1, -5.5, -1, 2, 2, 2, Mat("#1E1A26"), rot=(0, 0, s * 14), pivot=(s * 2.2, -8.4, -2), key="eb", decals=[("front", 1, 0, ["WW"], {"W": "#FFFFFF"})])
        for i in range(3):
            nm = f"crab{i}{'l' if s > 0 else 'r'}"
            m.bone(nm, (s * 4, 5 + i * 2.2, 2), (0, s * (20 + i * 14), s * 34), "body")
            m.box(nm, 0 if s > 0 else -7, -.75, -.75, 7, 1.5, 1.5, c, key="cr0")
            m.box(nm, -.5, 0, -.5, 1, 6, 1, d, rot=(0, 0, -s * 26), pivot=(s * 6.6, 0, 0), key="cr1")
    for b, k in ((ARMS[0], 1.0), (ARMS[1], .8)):                             # one great claw, one small
        c0 = -1.25 if b[0] == "r" else 1.25
        w = 8 * k // .5 * .5
        m.box(b, c0 - w / 2, 7, -3, w, 5, 6 * k // .5 * .5, c, key=f"cc{k}")
        for s in (-1, 1):
            m.box(b, -w * .23, 0, -2, w * .46 // .5 * .5, 6 * k // .5 * .5, 4, c, rot=(0, 0, s * 10), pivot=(c0 + s * w * .28, 11, 0), key=f"cp{k}{s}")
            m.box(b, -.25, 1, -1.5, .5, 4 * k // .5 * .5, 3, d, rot=(0, 0, s * 10), pivot=(c0 + s * w * .06, 11, 0), key=f"ct{k}{s}")
    return m


def frog():
    c, w = Marked("#6CBA4A", "skin", "#3E8A36", "spots"), Mat("#F0F2B0", "skin")
    m = animal("frog", c, w, claws=None, arm=(4, 4.5), chest=(10, 7, 6))
    for s in (-1, 1):
        m.box(crest(m), s * 2.8 - 1.75, -11, -4.25, 3.5, 3, 3.5, c, key="fe", decals=[("front", 1, 1, ["YYYYY", "YKKKY", "YYYYY"], {"Y": "#F8E05A", "K": NIGHT})])
    for b in ARMS + LEGS:
        c0 = 0 if b in LEGS else (-1.25 if b[0] == "r" else 1.25)
        y, z = (11, -4.5) if b in LEGS else (10, -2.5)
        for i in (-1, 0, 1):
            m.box(b, -.5, 0, -1, 1, 1, 4, c, rot=(0, -i * 24, 0), pivot=(c0 + i * 1.6, y, z), key="fg")
            m.box(b, -1, -.25, -2, 2, 1.25, 1.5, Mat("#F2A23A", "skin"), rot=(0, -i * 24, 0), pivot=(c0 + i * 1.6, y, z), key="fp")
    return m


def snake():
    c, w = Marked("#4E9A8A", "scale", "#2A5A5A", "hoops"), Mat("#F0E8B8", "scale")
    m = animal("snake", c, w, claws=None, arm=(4, 4.5))
    for s in (-1, 1):
        m.box("head", 0 if s > 0 else -5, -7.5, -.5, 5, 11, 1.5, c, rot=(0, s * 14, 0), pivot=(s * 4, 0, 1), key="ho",
              fn=lambda f, x, y, wd, h, cc: None if f in ("front", "back") and (y < 3 or y > h - 7) and min(x, wd - 1 - x) < (3 - y if y < 3 else y - h + 7) else cc)
        m.box("head", s * 2.6 - 1, -9.25, -4.75, 2, 1.25, .75, Mat("#F2D23A", "glow"), key="se", decals=[("front", 1, 0, ["KK", "KK"], {"K": NIGHT})])
    m.box("head", -.5, -7.8, -7.5, 1, .5, 3, Mat("#E83A5A"))
    for b in ARMS:                                                          # a snake wound round each arm
        s = -1 if b[0] == "r" else 1
        cx = s * 1
        for i in range(3):
            m.box(b, cx - 3, i * 3.2, -3, 6, 1.5, 6, Mat("#8ACBB0", "scale"), rot=(0, 0, s * 12), pivot=(0, 0, 0), key="co")
        m.box(b, cx - 1.5, 9.5, -5, 3, 2.5, 4, Mat("#8ACBB0", "scale"), key="sh", decals=[("front", 0, 1, ["YK..KY"], {"Y": "#F2D23A", "K": NIGHT})])
    tail(m, c, 8, 4, 4, .1, drop=60, curl=-8)
    return m


def pig():
    c, w = Mat("#F0A8B0", "skin"), Mat("#FFD8DC", "skin")
    m = creature("pig", "face")
    m.box("body", -6, -.5, -4.5, 12, 13, 9, c)
    m.box("body", -4.5, 2, -5.25, 9, 10, 1.5, w)
    hood(m, c, grow=.8)
    m.box("head", -2, -9.25, -6.5, 4, 3, 2.5, Mat("#E88896", "skin"), decals=[("front", 1, 2, ["KK..KK", "KK..KK"], {"K": "#8A3A4A"})])
    ears(m, c, "#E88896", "flop", 2.6, -9)
    limbs(m, c, 5, 5, Mat("#8A4A54", "stone"), None)
    hind(m, c, 5, Mat("#8A4A54", "stone"), None, "trunk")
    tail(m, c, 5, 1.5, 1, 0, drop=0, curl=-70)
    return m


def squirrel():
    c, w = Mat("#B87440", "fur"), Mat("#FFF0D8", "fur")
    m = animal("squirrel", c, w, "fours", claws="#4A2E20", claw=1, fluff=w)
    ears(m, c, "#FFD8B0", "cat", 2.8, -8, size=1.0)
    m.bone("tail", (0, 11, 2), (140, 0, 0), "body")                         # a tail taller than its owner
    prev = "tail"
    for i, (t, l, r) in enumerate(((3, 5, 0), (6, 6, 26), (7.5, 7, 12), (7, 6, -44), (4.5, 5, -52))):
        nm = "tail" if i == 0 else f"tail{i}"
        if i:
            m.bone(nm, (0, (5, 6, 7, 6)[i - 1] - 1, 0), (r, 0, 0), prev)
        m.box(nm, -t / 2, 0, -t / 2, t, l, t, Marked("#B87440", "hair", "#8A4E28", "back") if i < 4 else Mat("#E8B07A", "hair"))
        prev = nm
    return m


def deer():
    c, w = Marked("#B8824E", "fur", "#F8E8C8", "spots"), Mat("#FFF4E0", "fur")
    dk = Mat("#4A3428", "stone")
    m = animal("deer", c, w, "fours", paws=dk, claws=None, legs_kind="hoof", fluff=w)
    horns(m, "#8A6440", "antler", 2, -8.4, -.5)
    ears(m, c, kind="side", x=3.2, y=-8, size=1.1)
    m.box("body", -1.5, 9, 2, 3, 3.5, 2, w)
    return m


ANIMALS = [cat, bird, rabbit, penguin, harpy, griffin, fox, owl, dolphin, squirrel, frog, bat, turtle, fish, pig, crab, duck, snake, hawk, otter, deer]
ALL = BEASTS + DEMONS + ANIMALS
