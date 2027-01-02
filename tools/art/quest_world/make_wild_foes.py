#!/usr/bin/env python3
"""Twelve more monsters of the wild (Brad, January 2027): models (FoeMeshes.java), textures, loot and spawn egg models, in
the kit of make_wild_beasts.py. The designs and names are our own. Run from the repository root:

    python3 tools/art/quest_world/make_wild_foes.py             write the Java meshes, textures and data
    python3 tools/art/quest_world/make_wild_foes.py --preview   and draw them to build/edolas-preview/foes.png
"""
import json
import math
import sys
from pathlib import Path

import wild_loot
from make_wild_beasts import ASSETS, pair, twin

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "edolas"))
from make_mobs import paint_all  # noqa: E402
from meshkit import B, INK, P, java_file, java_method, pack, shade  # noqa: E402

JAVA = Path("common/src/main/java/com/arcaneguilds/quest/client/FoeMeshes.java")
SIDES = ("front", "back", "left", "right")

# ---- paints
def coat(c, how=None, alt=None, jitter=1):
    def go(t, b):
        fs = t.box(b, c, jitter)
        a = alt or shade(c, .72)
        for k, r in fs.items():
            x, y, w, h = r
            if how == "fur": t.fur(r, c, max(3, w * h // 26))
            elif how == "planks":
                for i in range(4, w, 5): t.at(r, i, 1, 1, h - 2, shade(c, .66))
            elif how == "rock":
                for _ in range(max(1, w * h // 90)):
                    px, py = t.rng.randrange(1, max(2, w - 3)), t.rng.randrange(1, max(2, h - 2)); t.at(r, px, py, 3, 1, a); t.at(r, px + 2, py + 1, 1, 2, a)
            elif how == "plate":
                t.at(r, 1, 1, w - 2, 1, shade(c, 1.35)); t.rivets(r, [(2, 2), (w - 4, 2), (2, h - 4), (w - 4, h - 4)] if w > 9 and h > 9 else [], c)
            elif how == "cloth": t.weave(r, c, .88); t.at(r, 1, h - 3, w - 2, 1, a)
            elif how == "scales":
                for yy in range(2, h - 1, 3):
                    for xx in range(1 + (yy // 3 % 2) * 2, w - 1, 4): t.at(r, xx, yy, 2, 1, a)
            elif how == "stripes":
                for yy in range(2, h - 1, 5): t.at(r, 1, yy, w - 2, 2, a)
            elif how == "trim": t.at(r, 1, h - 3, w - 2, 2, a); t.at(r, 1, 1, w - 2, 1, a)
            elif how == "ragged" and k in SIDES:
                for xx in range(0, w, 3):
                    n = t.rng.randrange(0, max(2, h // 3)); t.hole(r, xx, h - n, 3, n)
    return go

def glow(c, core=None):
    def go(t, b):
        for k, (x, y, w, h) in t.faces(b).items():
            for yy in range(h):
                for xx in range(w):
                    d = min(xx, yy, w - 1 - xx, h - 1 - yy); col = shade(c, .8) if d == 0 else c if d < 3 else (core or shade(c, 1.35))
                    t.img.putpixel((x + xx, y + yy), tuple(col) + (254,))
    return go

def light(t, r, x, y, w, h, c):
    fx, fy, fw, fh = r
    for yy in range(y, y + h):
        for xx in range(x, x + w):
            if 0 <= xx < fw and 0 <= yy < fh: t.img.putpixel((fx + xx, fy + yy), tuple(c) + (254,))

def face(c, draw_, how=None, alt=None):
    base = coat(c, how, alt)
    def go(t, b):
        base(t, b); draw_(t, t.faces(b)["front"])
    return go

def eyes(c, y=.4, gap=.24, w=4, h=4, white=None):
    def go(t, r):
        fw, fh = r[2], r[3]
        for s in (-1, 1):
            x = int(fw / 2 + s * gap * fw - w / 2); yy = int(fh * y)
            t.at(r, x - 1, yy - 1, w + 2, h + 2, INK); light(t, r, x, yy, w, h, c)
            if white: light(t, r, x + (w // 2), yy, 1, 1, white)
    return go

def both(*fs):
    def go(t, r):
        for f in fs: f(t, r)
    return go

def mouth(y=.72, w=.5, teeth=(240, 234, 214), dark=(60, 20, 30), h=4):
    def go(t, r):
        fw, fh = r[2], r[3]; W = int(fw * w); x = (fw - W) // 2; yy = int(fh * y)
        t.at(r, x, yy, W, h, dark)
        for i in range(0, W - 1, 4): t.at(r, x + i, yy, 2, max(1, h // 2), teeth); t.at(r, x + i + 2, yy + h - 1, 2, 1, teeth)
    return go

def grille(t, r):
    fw, fh = r[2], r[3]
    t.at(r, 3, int(fh * .36), fw - 6, 4, INK); light(t, r, int(fw * .24), int(fh * .38), 5, 2, (120, 214, 255)); light(t, r, int(fw * .62), int(fh * .38), 5, 2, (120, 214, 255))
    for i in range(6, fw - 5, 4): t.at(r, i, int(fh * .6), 2, int(fh * .28), INK)

def sigil(c):
    def go(t, b):
        coat((112, 118, 128), "rock")(t, b)
        for k in SIDES:
            r = t.faces(b)[k]; fw, fh = r[2], r[3]
            for i in range(3, fh - 4, 6):
                light(t, r, fw // 2 - 3, i, 6, 1, c); light(t, r, fw // 2 - 3 + (i // 6 % 2) * 5, i, 1, 4, c)
    return go

# ---- shapes: y 24 is the ground, front is -z
def powder_imp():
    head = P("head", (0, 14, -1), boxes=[B(-3.5, -6, -3.5, 7, 6, 6.5, "face"), B(-1, -2.6, -5, 2, 1.6, 1.8, "skin")], kids=[
        *[twin(s, "ear" + n, (3.2, -4, 0), [(0, -2.4, -.4, 4, 2.8, .9, "skin")], (0, -.2, .35)) for s, n in ((1, "_l"), (-1, "_r"))],
        *[twin(s, "horn" + n, (1.8, -5.6, -1.5), [(-.7, -3, -.7, 1.4, 3.4, 1.4, "horn")], (.2, 0, -.25)) for s, n in ((1, "_l"), (-1, "_r"))]])
    keg = P("keg", (0, 14.2, 3.4), (.25, 0, 0), [B(-4, -5, -.4, 8, 9.5, 7, "keg"), B(-4.4, -3.8, -.8, 8.8, 1.2, 7.8, "band"), B(-4.4, 1.8, -.8, 8.8, 1.2, 7.8, "band"), B(-.5, -8, 2.6, 1, 3.2, 1, "rope"), B(-1, -9.6, 2.1, 2, 2, 2, "spark")])
    body = P("body", (0, 13.6, 0), (.12, 0, 0), [B(-2.8, 0, -2, 5.6, 5.8, 4, "skin"), B(-3, .6, -2.3, 1.3, 5, 4.6, "strap", id="st"), B(1.7, .6, -2.3, 1.3, 5, 4.6, None, share="st"), B(-3.1, 4.6, -2.4, 6.2, 2.6, 4.8, "cloth")])
    return [head, keg, body, *pair("arm", (2.8, 14.6, 0), [(0, -.8, -1, 1.8, 6.4, 2, "skin"), (-.2, 5, -1.3, 2.2, 1.8, 2.6, "claw")]), *pair("leg", (1.5, 20, 0), [(-1.1, 0, -1.1, 2.2, 3, 2.2, "skin"), (-1.3, 2.5, -2.4, 2.6, 1.5, 3.8, "claw")])]

def cinder_wraith():
    cage = P("cage", (0, 5, 0), boxes=[B(-3, -3, -3, 6, 6, 6, "core"), B(-4.5, -5, -4.5, 9, 1.4, 9, "iron"), B(-4.5, 3.6, -4.5, 9, 1.4, 9, "iron"), B(-3, -7, -3, 6, 2, 6, "iron"), B(-1, -9.4, -1, 2, 2.6, 2, "iron"),
        *[B(x, -3.8, z, 1.2, 7.6, 1.2, "iron") for x in (-4.3, 3.1) for z in (-4.3, 3.1)], B(-2.3, -1.6, -3.5, 1.6, 2, .7, "eye"), B(.7, -1.6, -3.5, 1.6, 2, .7, "eye")])
    cloak = P("cloak", (0, 10, 0), boxes=[B(-4, 0, -3.5, 8, 4.5, 7, "smoke"), B(-3, 4, -2.6, 6, 4, 5.2, "smoke"), B(-1.8, 7.6, -1.6, 3.6, 4, 3.2, "smoke2")])
    coals = [P(f"coal{i}", (math.cos(a) * 9, 9.5 + math.sin(a * 2) * 2.4, math.sin(a) * 9), (a, a, 0), [B(-1.3, -1.3, -1.3, 2.6, 2.6, 2.6, "coal")]) for i, a in enumerate(math.tau * k / 6 + .05 for k in range(6))]
    arms = pair("arm", (4.6, 9.6, -1), [(0, 0, -1, 2, 7.6, 2, "smoke2"), (-.4, 7, -1.4, 2.8, 2.4, 2.8, "coal")])
    return [cage, cloak, *coals, *arms]

def hollow_mail():
    head = P("head", (0, -1.5, 0), boxes=[B(-4.2, -8.4, -4.4, 8.4, 8.8, 8.6, "helm"), B(-.8, -10.4, -4.8, 1.6, 2.4, 9.4, "trim"), B(-1.2, -14, -2, 2.4, 4, 8, "plume"), B(-4.8, -1, -4.8, 9.6, 1.6, 9.4, "trim")])
    body = P("body", (0, 0, 0), boxes=[B(-5.4, -.4, -3.2, 10.8, 7.4, 6.4, "plate"), B(-4.4, 6.8, -2.7, 8.8, 4, 5.4, "mail"), B(-5, 10.2, -3.2, 10, 2, 6.4, "trim"), B(-2.4, 11.8, -3.3, 4.8, 7.4, 1, "cloth"), B(-1.4, 1.6, -3.8, 2.8, 2.8, .9, "gem")])
    def shield(s):
        if s < 0: return [P("sword", (-1.8, 10.6, -1), (-1.25, 0, 0), [B(-.8, -3, -.8, 1.6, 5, 1.6, "strap"), B(-3, 1.6, -1, 6, 1.2, 2, "trim"), B(-1.1, 2.6, -.5, 2.2, 14, 1, "blade")])]
        return [P("shield", (2.4, 7.5, -3.4), (0, -.12, 0), [B(-6, -8, -1, 12, 18, 1.6, "shield"), B(-6.5, -8.5, -1.3, 13, 1.6, 2.2, "trim"), B(-6.5, 9, -1.3, 13, 1.6, 2.2, "trim"), B(-1.8, -1.6, -2, 3.6, 3.6, 1.4, "gem")])]
    return [head, body, *pair("arm", (5.4, .8, 0), [(-.4, -2.4, -3, 5.4, 4.4, 6, "plate"), (.4, 1.6, -1.8, 3.4, 5, 3.6, "mail"), (0, 6, -2.2, 4.2, 5.6, 4.4, "plate")], shield), *pair("leg", (2.6, 12, 0), [(-2.2, 0, -2.2, 4.4, 5.6, 4.4, "mail"), (-2.5, 5, -2.5, 5, 5, 5, "plate"), (-2.6, 9.6, -3.8, 5.2, 2.4, 6.6, "plate")])]

def lantern_lurker():
    jaw = P("jaw", (0, 18, 5), (.18, 0, 0), [B(-9, 0, -15, 18, 5, 16, "belly"), *[B(-8.4 + i * 3.05, -2.8, -14.6, 1.5, 3, 1.5, "tooth") for i in range(6)], *[B(sx, -2.4, z, 1.4, 2.8, 1.4, "tooth") for sx in (-8.6, 7.2) for z in (-10.6, -6.4)], B(-3.4, -1, -11, 6.8, 1.4, 10, "tongue")])
    lure = P("lure", (0, -7.4, -9), (.35, 0, 0), [B(-.6, -9, -.6, 1.2, 9.4, 1.2, "stalk")], [P("lure2", (0, -8.8, 0), (1.15, 0, 0), [B(-.5, -9, -.5, 1, 9.2, 1, "stalk")], [P("lamp", (0, -9, 0), (-1.5, 0, 0), [B(-2.2, 0, -2.2, 4.4, 4.8, 4.4, "lamp"), B(-2.6, -1, -2.6, 5.2, 1.2, 5.2, "iron"), B(-2.6, 4.6, -2.6, 5.2, 1, 5.2, "iron")])])])
    top = P("top", (0, 17.6, 5), (-.42, 0, 0), [B(-9.5, -7.5, -15.5, 19, 8, 17, "hide"), B(-6.5, -9.4, -11, 13, 2.2, 11, "moss"), *[B(-8.6 + i * 3.12, .2, -15, 1.6, 3, 1.6, "tooth") for i in range(6)], B(-9, -9.6, -12.6, 4, 3.6, 4, "eyeb"), B(5, -9.6, -12.6, 4, 3.6, 4, "eyeb"), B(-3, -11.8, -5, 1, 3, 1, "reed"), B(3.4, -13.2, -3, 1, 4.4, 1, "reed")], [lure])
    body = P("body", (0, 18, 5), boxes=[B(-8, -6, 0, 16, 11.6, 9, "hide"), B(-5.5, -3.5, 8.4, 11, 8.4, 6, "hide"), B(-1, -8, 2, 2, 3, 11, "moss")])
    return [jaw, top, body, *pair("leg", (8.4, 20.4, 4), [(-1, -1.4, -2, 6, 3, 4.4, "hide"), (3.2, .8, -4, 4, 2.6, 6, "foot")])]

def rune_sentry():
    core = P("core", (0, 6, 0), boxes=[B(-4.5, -9, -4.5, 9, 15, 9, "stone"), B(-3.4, -12, -3.4, 6.8, 3.2, 6.8, "stone2"), B(-1.6, -14.4, -1.6, 3.2, 2.6, 3.2, "rune"), B(-3.2, 6, -3.2, 6.4, 3.4, 6.4, "stone2"), B(-1.6, 9.2, -1.6, 3.2, 3, 3.2, "rune"), B(-3.4, -5.4, -5.2, 6.8, 6.8, 1, "frame"), B(-2.2, -4.2, -5.9, 4.4, 4.4, 1, "eye")])
    tabs = [P(f"tab{i}", (math.sin(a) * 12.5, 6, -math.cos(a) * 12.5), (0, -a, 0), [B(-2.8, -5.5, -.8, 5.6, 11, 1.6, "tablet")]) for i, a in enumerate((.95, 2.2, -2.2, -.95))]
    ring = P("ring", (0, 15, 0), boxes=[B(-7, 0, -7, 14, .9, 1.6, "rune"), B(-7, 0, 5.4, 14, .9, 1.6, "rune"), B(-7, 0, -5.4, 1.6, .9, 10.8, "rune"), B(5.4, 0, -5.4, 1.6, .9, 10.8, "rune")])
    return [core, *tabs, ring]

def frost_moth():
    head = P("head", (0, 8, -5), boxes=[B(-3, -3, -4, 6, 6, 5, "face")], kids=[*[twin(s, "feel" + n, (1.4, -2.8, -3), [(-.4, -7, -.4, .8, 7.4, .8, "dark"), (-.4, -6.6, -.3, 3, .8, .6, "dark"), (-.4, -4.2, -.3, 2.4, .8, .6, "dark")], (.5, 0, .45)) for s, n in ((1, "_l"), (-1, "_r"))]])
    body = P("body", (0, 8, -4), (-.3, 0, 0), [B(-3.8, -3.4, 0, 7.6, 7, 6.4, "ruff"), B(-2.9, -2, 6, 5.8, 5.4, 5, "band"), B(-2.2, -1.2, 10.6, 4.4, 4, 4.6, "band")])
    wings = [*pair("wing", (3, 5.6, -1), [(0, 0, -8, 15, .8, 12, "wing"), (13, .05, -10, 5, .7, 9, "tip")]), *pair("wing2", (2.6, 7.4, 4), [(0, 0, -2, 11, .8, 11, "wing2")])]
    wings[0].rot, wings[1].rot, wings[2].rot, wings[3].rot = (0, -.1, -.5), (0, .1, .5), (0, -.35, -.18), (0, .35, .18)
    return [head, body, *wings, *pair("leg", (1.8, 11, -2), [(-.4, 0, -.4, .8, 4.4, .8, "dark"), (-.4, 4, -2, .8, .8, 2.2, "dark")]), *[P(f"ice{i}", p, (.6, .6, .2), [B(-.7, -.7, -.7, 1.4, 1.4, 1.4, "ice")]) for i, p in enumerate(((-11, 17, 2), (8, 19, 5), (-4, 21, -3), (13, 15, -4), (1, 18, 9)))]]

def bramble_stag():
    def antler(s, n):
        bx = lambda i, *a: B(a[0] if s > 0 else -a[0] - a[3], *a[1:], "wood" if s > 0 else None, **({"id": f"an{i}"} if s > 0 else {"share": f"an{i}"}))
        return P("antler" + n, (2 * s, -5.6, 0), (-.1, 0, .28 * s), [bx(0, -.8, -11, -.8, 1.7, 11.6, 1.7), bx(1, .6, -7, -.6, 6, 1.4, 1.4), bx(2, 5.4, -13, -.6, 1.4, 7, 1.4), bx(3, .6, -11, -.6, 4, 1.3, 1.3), bx(4, 3.6, -16.4, -.6, 1.3, 6, 1.3), bx(5, -.6, -16, -.6, 1.3, 5.4, 1.3), bx(6, -.5, -4.4, -6, 1.3, 1.3, 6)],
                 [P("bloom" + n, (5.8 * s, -13, 0), boxes=[B(-1.5, -1.5, -1.5, 3, 3, 3, "bloom")]), P("bloomb" + n, (0, -16.4, 0), boxes=[B(-1.3, -1.3, -1.3, 2.6, 2.6, 2.6, "bloom")])])
    head = P("head", (0, -7, -10), (.12, 0, 0), [B(-2.8, -6, -4.4, 5.6, 6.4, 6.4, "face"), B(-2, -3, -9, 4, 3.6, 5, "muzzle"), B(-1.6, .2, -6.6, 3.2, 3.6, 2.6, "moss")], [antler(1, "_l"), antler(-1, "_r"), *[twin(s, "ear" + n, (2.6, -5, 1), [(0, -1, -.5, 4, 2.2, 1, "leaf")], (0, -.3, -.2)) for s, n in ((1, "_l"), (-1, "_r"))]])
    neck = P("neck", (0, 2, -7), (.5, 0, 0), [B(-2.6, -10, -2.6, 5.2, 12, 6, "bark"), B(-3.2, -5, -3.2, 6.4, 7, 7, "leaf")])
    body = P("body", (0, 3, 0), boxes=[B(-4.6, -3, -8.6, 9.2, 9.4, 9, "bark"), B(-4, -2.4, 0, 8, 8, 9, "bark"), B(-5, -4.4, -8, 10, 2.6, 15, "moss"), B(-3.4, -.6, -9.4, 6.8, 6, 1.4, "heart"), B(-1.2, -6.4, -3, 1, 2.4, 1, "sprout"), B(1.6, -7, 2, 1, 3, 1, "sprout"), B(-1.6, -2, 8.6, 3.2, 5, 2, "leaf")])
    legs = [*pair("fore", (3, 8, -6), [(-1.6, 0, -1.6, 3.2, 8, 3.2, "bark"), (-1.1, 7.6, -1.1, 2.2, 6.4, 2.2, "wood"), (-1.5, 14, -1.9, 3, 2, 3.4, "hoof")]), *pair("hind", (2.8, 7.6, 6.4), [(-1.7, 0, -2, 3.4, 8, 4.2, "bark"), (-1.1, 7.6, .2, 2.2, 6.8, 2.2, "wood"), (-1.5, 14.4, -.6, 3, 2, 3.4, "hoof")])]
    return [head, neck, body, *legs]

def mana_leech():
    segs, prev = [], None
    root = P("s0", (0, 19.6, 6), (-.1, 0, 0), [B(-2.4, -2, -4, 4.8, 4.2, 5, "skin"), B(-1.4, -2.9, -3, 2.8, 1.2, 3, "vein")])
    cur = root
    for i, (w, h, rx) in enumerate(((5.8, 5, -.25), (6.6, 5.6, -.5), (6.2, 5.4, -.45), (5.4, 5, .25))):
        k = P(f"s{i+1}", (0, 0, -3.6), (rx, 0, 0), [B(-w / 2, -h / 2, -4.6, w, h, 5, "skin" if i % 2 else "skin2"), B(-1.5, -h / 2 - .9, -3.8, 3, 1.2, 3.2, "vein")]); cur.kids.append(k); cur = k
    cur.kids.append(P("maw", (0, 0, -4.4), (.2, 0, 0), [B(-3.6, -3.4, -2.2, 7.2, 6.8, 2.4, "ring"), B(-2.3, -2.2, -2.7, 4.6, 4.4, .8, "maw"), *[P.__call__ if False else B(x, y, -4, 1, 1, 2, "tooth") for x, y in ((-2.6, -2.5), (1.6, -2.5), (-2.6, 1.4), (1.6, 1.4))]]))
    fins = pair("fin", (2.6, 21, 1), [(0, -.4, -2.5, 5, .8, 5, "fin")]); tail = P("tail", (0, 20, 7), (.15, 0, 0), [B(-1.5, -1.2, 0, 3, 2.6, 5, "skin2"), B(-.4, -3, 2, .8, 5.6, 6, "fin")])
    return [root, *fins, tail]

BONE, IRON = (232, 224, 200), (92, 96, 112)
C = {
 "powder_imp": (powder_imp, dict(face=face((188, 72, 52), both(eyes((255, 226, 90), .34, .24, 5, 4), mouth(.68, .56)), None), skin=coat((188, 72, 52), None), horn=coat((70, 54, 60), "stripes", (110, 92, 92)), keg=coat((150, 98, 56), "planks"), band=coat(IRON, "plate"), rope=coat((206, 186, 140), "stripes"), spark=glow((255, 180, 60), (255, 246, 190)), strap=coat((84, 56, 44)), cloth=coat((62, 74, 104), "cloth"), claw=coat((136, 46, 42)))),
 "cinder_wraith": (cinder_wraith, dict(core=glow((255, 132, 40), (255, 226, 120)), iron=coat((70, 66, 78), "plate"), eye=glow((255, 250, 214)), smoke=coat((74, 62, 70), "ragged"), smoke2=coat((98, 76, 78), "ragged"), coal=coat((54, 44, 48), "rock", (255, 128, 44)))),
 "hollow_mail": (hollow_mail, dict(helm=face((118, 128, 146), grille, "plate"), plate=coat((118, 128, 146), "plate"), mail=lambda t, b: [t.box(b, (74, 80, 96)), [t.chain(r, (82, 88, 104)) for r in t.faces(b).values()]], trim=coat((200, 164, 84), "plate"), plume=coat((62, 120, 196), "fur"), cloth=coat((44, 78, 140), "trim", (200, 164, 84)), gem=glow((120, 214, 255), (226, 250, 255)), strap=coat((84, 56, 44)), blade=coat((190, 200, 214), "plate"), shield=coat((56, 92, 156), "trim", (200, 164, 84)))),
 "lantern_lurker": (lantern_lurker, dict(hide=coat((66, 92, 70), "scales", (48, 70, 56)), belly=coat((156, 160, 116), "stripes", (132, 136, 96)), tooth=coat(BONE), tongue=coat((196, 84, 110)), moss=coat((104, 140, 62), "fur"), eyeb=face((66, 92, 70), lambda t, r: (t.at(r, 2, 3, r[2] - 4, r[3] - 5, INK), light(t, r, 3, 4, r[2] - 6, r[3] - 7, (255, 208, 84)), t.at(r, r[2] // 2 - 1, 4, 2, r[3] - 7, INK))), reed=coat((150, 170, 84)), stalk=coat((54, 74, 60)), lamp=glow((255, 206, 96), (255, 246, 206)), iron=coat(IRON, "plate"), foot=coat((48, 68, 54)))),
 "rune_sentry": (rune_sentry, dict(stone=coat((112, 118, 128), "rock"), stone2=coat((90, 96, 108), "rock"), rune=glow((90, 236, 196), (220, 255, 240)), frame=coat((196, 164, 92), "plate"), eye=lambda t, b: (glow((90, 236, 196), (220, 255, 240))(t, b), t.at(t.faces(b)["front"], 7, 2, 4, 14, INK)), tablet=sigil((90, 236, 196)))),
 "frost_moth": (frost_moth, dict(face=face((226, 234, 244), eyes((84, 130, 255), .34, .26, 7, 9, (255, 255, 255)), "fur"), ruff=coat((240, 244, 250), "fur"), band=coat((190, 206, 228), "stripes", (120, 148, 196)), dark=coat((70, 84, 124)), ice=glow((190, 236, 255), (250, 255, 255)),
    wing=lambda t, b: (coat((206, 226, 246), None)(t, b), [(t.disc(t.faces(b)[k], 34, 24, 11, (86, 128, 206)), t.disc(t.faces(b)[k], 34, 24, 7, (236, 246, 255)), t.disc(t.faces(b)[k], 34, 24, 3.4, (54, 70, 130)), [t.line(t.faces(b)[k], 1, 40, 58, y, (154, 186, 226)) for y in (4, 44)]) for k in ("top", "bottom")]), tip=coat((120, 158, 220), "stripes", (206, 226, 246)),
    wing2=lambda t, b: (coat((184, 208, 238), None)(t, b), [(t.disc(t.faces(b)[k], 24, 24, 7, (86, 128, 206)), t.disc(t.faces(b)[k], 24, 24, 3.6, (236, 246, 255))) for k in ("top", "bottom")]))),
 "bramble_stag": (bramble_stag, dict(face=face((112, 82, 58), eyes((170, 255, 110), .36, .34, 4, 4), "planks"), muzzle=coat((92, 66, 48), "planks"), bark=coat((112, 82, 58), "planks"), wood=coat((150, 116, 80), "planks"), moss=coat((96, 140, 66), "fur"), leaf=coat((74, 122, 62), "ragged", (54, 96, 50)), heart=glow((170, 255, 110), (240, 255, 210)), bloom=coat((240, 130, 176), "rock", (255, 206, 226)), sprout=coat((130, 184, 84)), hoof=coat((58, 44, 40)))),
 "mana_leech": (mana_leech, dict(skin=coat((54, 52, 110), "stripes", (78, 74, 150)), skin2=coat((68, 62, 132), "stripes", (54, 52, 110)), vein=glow((92, 176, 255), (214, 240, 255)), ring=coat((168, 90, 150), "scales", (206, 124, 182)), maw=coat((44, 20, 44)), tooth=coat(BONE), fin=coat((110, 96, 196), "stripes", (146, 130, 226)))),
}
# ---- the four reworked: drawn eyes, worn surfaces, painted stones in place of light
def noise(t, r, c, n=130, lo=.86, hi=1.12):
    for _ in range(max(1, r[2] * r[3] // n)):
        t.at(r, t.rng.randrange(1, max(2, r[2] - 4)), t.rng.randrange(1, max(2, r[3] - 3)), t.rng.randrange(2, 5), t.rng.randrange(1, 3), shade(c, t.rng.choice((lo, hi))), 3)

def crack(t, r, c, x=None, y=0, n=99, k=.5):
    x = r[2] * .3 if x is None else x
    while y < r[3] - 3 and n > 0:
        nx, ny = max(1, min(r[2] - 2, x + t.rng.randrange(-4, 5))), y + t.rng.randrange(2, 6)
        t.line(r, x, y, nx, ny, shade(c, k)); x, y, n = nx, ny, n - 1

def stitch(t, r, x0, y0, x1, y1, c):
    n = int(max(abs(x1 - x0), abs(y1 - y0)))
    for i in range(0, n + 1, 4): t.at(r, int(x0 + (x1 - x0) * i / max(1, n)), int(y0 + (y1 - y0) * i / max(1, n)), 2 if x1 != x0 else 1, 1 if x1 != x0 else 2, c)

def eye(t, r, x, y, iris, side, w=6, h=5, white=(240, 236, 222)):
    """A drawn eye as our beasts have: white, iris, pupil and a brow that slants down to the nose."""
    t.at(r, x - 1, y - 1, w + 2, h + 2, INK); t.at(r, x, y, w, h, white)
    ix = x + (w - 4 if side < 0 else 1); t.at(r, ix, y, 3, h, iris); t.at(r, ix + 1, y + 1, 1, h - 2, INK); t.at(r, ix, y, 1, 1, (255, 255, 255))
    for i in range(w + 3): t.at(r, x - 1 + i, y - 3 + ((i if side < 0 else w + 2 - i) // 3), 1, 2, INK)

def stone(c):
    """A cut stone that shines without giving light."""
    def go(t, b):
        for k, r in t.box(b, c, 2).items():
            x, y, w, h = r; t.at(r, 1, 1, max(1, w // 2), max(1, h // 2), shade(c, 1.3)); t.at(r, w // 2, h // 2, w // 2 - 1, h // 2 - 1, shade(c, .72)); t.at(r, 2, 2, 2, 1, (250, 255, 255))
    return go

def folds(c, edge=None, torn=False, patches=(), sew=None):
    """Heavy cloth: long folds, a worn hem, patches sewn on."""
    def go(t, b):
        fs = t.box(b, c, 3)
        if torn: t.hole(fs['bottom'], 0, 0, fs['bottom'][2], fs['bottom'][3])
        for k, r in fs.items():
            if torn and k == 'bottom': continue
            w, h = r[2], r[3]; t.weave(r, c, .88)
            if k in SIDES:
                x = t.rng.randrange(2, 6)
                while x < w - 2:
                    y0 = t.rng.randrange(0, max(1, h // 3)); t.line(r, x, y0, x + t.rng.randrange(-2, 3), h - 2, shade(c, .6)); t.line(r, x + 1, y0 + 1, x + 1, h - 3, shade(c, 1.28)); x += t.rng.randrange(5, 10)
                for p in patches:
                    if w > 14 and h > 14 and t.rng.random() < .8:
                        px, py = t.rng.randrange(2, w - 9), t.rng.randrange(3, h - 9); t.at(r, px, py, 8, 7, shade(p, .6)); t.at(r, px + 1, py + 1, 6, 5, p, 4)
                        for i in range(0, 8, 3): t.at(r, px + i, py - 1, 1, 2, sew or shade(p, 1.5)); t.at(r, px + i, py + 6, 1, 2, sew or shade(p, 1.5))
                if edge: t.at(r, 0, h - 4, w, 2, edge); [t.at(r, i, h - 6, 1, 1, edge) for i in range(1, w, 4)]
                if torn:
                    for x in range(0, w, 3): n = t.rng.randrange(1, max(3, h // 3)); t.hole(r, x, h - n, 3, n)
                    for _ in range(w * h // 420): t.hole(r, t.rng.randrange(1, w - 2), t.rng.randrange(h // 3, h - 3), 2, t.rng.randrange(2, 4))
    return go

def fluffy(c, mark=None):
    def go(t, b):
        for k, r in t.box(b, c, 5).items():
            t.fur(r, c, r[2] * r[3] // 14, .76); t.fur(r, c, r[2] * r[3] // 30, 1.22)
            for x in range(1, r[2] - 2, 3): t.at(r, x, r[3] - 3 - (x * 7) % 4, 1, 3, shade(c, .66))
            if mark and k == "top":
                for y in range(3, r[3] - 3, 7): w = max(4, int(r[2] * .5) - y // 3); t.at(r, (r[2] - w) // 2, y, w, 3, mark, 4)
    return go

# -- Dust Djinn
SKIN, GOLD = (186, 126, 76), (214, 164, 72)
def hide(where):
    def go(t, b):
        for k, r in t.box(b, SKIN, 4).items():
            w, h = r[2], r[3]; noise(t, r, SKIN, 110)
            d, l = shade(SKIN, .62), shade(SKIN, 1.2)
            if where == "chest" and k == "front":
                m = w // 2
                for s in (-1, 1): t.disc(r, m + s * 8, h * .42, 7, l, ry=6); t.disc(r, m + s * 8, h * .36, 6, shade(SKIN, 1.06), ry=5)
                t.line(r, m, 2, m, h - 2, d); [t.at(r, m + s * 8 - 6, int(h * .68), 12, 1, d) for s in (-1, 1)]
            elif where == "belly" and k == "front":
                m = w // 2; t.line(r, m, 0, m, h, d)
                for y in range(4, h, 5): t.at(r, m - 7, y, 14, 1, d); t.at(r, m - 6, y - 3, 4, 1, l); t.at(r, m + 3, y - 3, 4, 1, l)
            elif where == "arm" and k in SIDES:
                t.line(r, 3, 3, w - 5, h * .7, l); t.line(r, 4, 5, w - 4, h * .75, d); crack(t, r, SKIN, w * .7, h * .3, 4, .55)
                for y in (h - 9, h - 6): t.at(r, 0, y, w, 1, (74, 44, 52)); [t.at(r, x, y - 1, 1, 3, (74, 44, 52)) for x in range(2, w, 5)]
            elif where == "fist" and k in SIDES:
                for x in range(4, w - 2, 5): t.line(r, x, h // 2, x, h - 2, d)
                noise(t, r, (222, 190, 128), 60, 1, 1.1)
    return go
def djinn_face(t, b):
    hide("face")(t, b); r = t.faces(b)["front"]; w, h = r[2], r[3]; d = shade(SKIN, .6)
    eye(t, r, 4, 12, (40, 156, 150), -1); eye(t, r, w - 10, 12, (40, 156, 150), 1)
    t.at(r, w // 2 - 2, 13, 4, 7, shade(SKIN, 1.16)); t.at(r, w // 2 - 3, 19, 6, 2, d); t.at(r, 3, 19, 3, 1, d); t.at(r, w - 6, 19, 3, 1, d)
    t.at(r, w // 2 - 5, 22, 10, 3, (66, 26, 30)); t.at(r, w // 2 - 4, 22, 8, 1, (240, 232, 210))
def wrap(t, b):
    c = (228, 212, 176)
    for k, r in t.box(b, c, 3).items():
        for i in range(-r[3], r[2], 6): t.line(r, i, r[3], i + r[3] * 1.4, 0, shade(c, .62)); t.line(r, i + 1, r[3], i + 1 + r[3] * 1.4, 0, shade(c, 1.1))
def vest(t, b):
    c = (124, 40, 58)
    for k, r in t.box(b, c, 3).items():
        w, h = r[2], r[3]; t.weave(r, c, .84)
        if k in SIDES:
            t.at(r, 1, h - 5, w - 2, 1, GOLD); t.at(r, 1, h - 2, w - 2, 1, GOLD); [t.at(r, x, h - 4, 2, 2, GOLD) for x in range(2, w - 2, 5)]
            for y in range(6, h - 9, 9): x = w // 2; t.at(r, x - 1, y - 2, 2, 6, GOLD); t.at(r, x - 3, y, 6, 2, GOLD); t.at(r, x - 1, y, 2, 2, (44, 150, 146))
def swirl(c):
    def go(t, b):
        for k, r in t.box(b, c, 5).items():
            w, h = r[2], r[3]; noise(t, r, c, 70, .8, 1.16)
            for y in range(-4, h, 5):
                for x in range(w): yy = y + int(2.2 * math.sin(x * .32 + y)); t.at(r, x, yy, 1, 2, shade(c, .68)); t.at(r, x, yy + 2, 1, 1, shade(c, 1.2))
            for _ in range(w * h // 260): x, y = t.rng.randrange(1, max(2, w - 4)), t.rng.randrange(1, max(2, h - 3)); t.at(r, x, y, 3, 2, (128, 96, 66)); t.at(r, x, y, 2, 1, (170, 134, 94))
    return go
def dust_djinn():
    head = P("head", (0, -7, -.5), boxes=[B(-3.6, -7, -3.6, 7.2, 7, 7.2, "face"), B(-4.3, -9, -4.3, 8.6, 3.2, 8.6, "turban"), B(-3.6, -11.2, -3.6, 7.2, 2.4, 7.2, "turban"), B(-2, -12.8, -2, 4, 1.8, 4, "turban"), B(-1.2, -9.6, -5, 2.4, 2.8, 1.1, "gem"), B(-2, -.6, -4.2, 4, 2, 2.2, "beard"), B(-1.2, 1.2, -4, 2.4, 2.4, 1.8, "beard"),
        B(-4.3, -3, -.8, .8, 2.4, 1.4, "gold"), B(3.5, -3, -.8, .8, 2.4, 1.4, "gold")], kids=[P("tail", (2.6, -7.4, 3.6), (.35, 0, -.15), [B(-1.6, 0, 0, 3.2, 9, .8, "turban")])])
    body = P("body", (0, -7, 0), boxes=[B(-6.2, 0, -3.5, 12.4, 7, 7, "chest"), B(-4.6, 6.6, -2.9, 9.2, 3.6, 5.8, "belly"), B(-6.6, -.5, -3.9, 3.2, 10.2, 7.8, "vest", id="v"), B(3.4, -.5, -3.9, 3.2, 10.2, 7.8, None, share="v"), B(-5.2, 9.6, -3.5, 10.4, 2.6, 7, "sash"), B(-1.5, 9.5, -4.2, 3, 2.9, 1, "gem"), B(-4, 11.6, -3.8, 2, 5, .8, "sash")])
    whirl = [P(f"w{i}", (dx, y, dz), (0, r, 0), [B(-w / 2, 0, -w / 2, w, h, w, "sand" if i % 2 else "sand2")]) for i, (w, y, h, r, dx, dz) in enumerate(((9, 5, 2.6, .2, 0, 0), (12, 7.4, 2.4, .6, .7, -.4), (10, 9.6, 2.8, 1, -.5, .5), (8, 12.2, 2.8, .3, .7, 0), (6, 14.8, 3, .8, -.5, .2), (4.2, 17.6, 3, .4, .4, -.2), (2.6, 20.4, 3.6, .9, 0, 0)))]
    arms = pair("arm", (6.2, -5.6, 0), [(0, -2, -2.5, 4.8, 8, 5, "arm"), (-.3, -2.5, -2.9, 5.4, 2.4, 5.8, "gold"), (.2, 5.4, -2.2, 4.2, 2.2, 4.4, "gold"), (.3, 7.4, -2.2, 4, 6, 4.4, "arm"), (-.2, 13, -2.7, 5, 3.6, 5.4, "fist")]); arms[0].rot, arms[1].rot = (-.5, 0, -.35), (-1.1, 0, .25)
    return [head, body, *whirl, *arms, *[P(f"g{i}", p, (.4, .7, .1), [B(-.9, -.9, -.9, 1.8, 1.8, 1.8, "sand")]) for i, p in enumerate(((9, 14, 3), (-9, 11, -3), (7, 20, -4), (-7, 19, 4)))]]
def beard(t, b):
    c = (62, 42, 40)
    for r in t.box(b, c, 4).values(): [t.line(r, x, 0, x + t.rng.randrange(-1, 2), r[3], shade(c, t.rng.choice((.6, 1.4)))) for x in range(1, r[2], 2)]
C["dust_djinn"] = (dust_djinn, dict(face=djinn_face, turban=wrap, gem=stone((38, 150, 146)), beard=beard, chest=hide("chest"), belly=hide("belly"), arm=hide("arm"), fist=hide("fist"), vest=vest, sash=folds(GOLD, (150, 62, 60)), gold=coat(GOLD, "plate"), sand=swirl((214, 180, 120)), sand2=swirl((196, 158, 100))))

# -- Veil Strider
VEIL, TRIM = (84, 68, 116), (158, 148, 184)
def veil_mask(t, b):
    c = (214, 206, 200)
    for k, r in t.box(b, c, 3).items(): noise(t, r, c, 120, .9, 1.06)
    r = t.faces(b)["front"]; w, h = r[2], r[3]; m = w // 2; v = (104, 58, 138)
    for s in (-1, 1):
        x = m + s * 7
        t.disc(r, x, 11, 4.4, INK, ry=3); t.at(r, x - 2, 10, 4, 3, (198, 130, 236)); t.at(r, x - 1, 10, 1, 3, INK); t.at(r, x + 1, 10, 1, 1, (255, 255, 255))
        t.line(r, x - s * 5, 9, x + s * 4, 5, INK, 2); t.line(r, x, 15, x, 23, v); t.line(r, x - s, 15, x - s, 19, v)
    t.at(r, m - 1, 12, 2, 6, shade(c, .74)); t.at(r, m - 4, 22, 8, 1, INK); [t.at(r, x, 21, 1, 3, INK) for x in range(m - 4, m + 5, 2)]
    t.disc(r, m, 3.5, 2.4, v); t.disc(r, m, 3.5, 1.1, c); crack(t, r, c, w * .8, 1, 4, .45); crack(t, r, c, 4, 18, 3, .45)
def sleeve(t, b):
    folds(VEIL)(t, b)
    for k in SIDES: r = t.faces(b)[k]; [t.at(r, 0, y, r[2], 2, shade(VEIL, 1.5)) for y in range(8, r[3] - 2, 13)]; [t.line(r, 0, y, r[2], y + 5, shade(VEIL, .6)) for y in range(3, r[3], 9)]
def starred(t, b):
    folds(VEIL, TRIM)(t, b); r = t.faces(b)["front"]; w, h = r[2], r[3]; last = None
    for x, y in ((.5, .12), (.26, .3), (.7, .42), (.4, .6), (.62, .8)):
        x, y = int(w * x), int(h * y)
        if last: t.line(r, *last, x, y, shade(VEIL, 1.7))
        t.at(r, x - 1, y, 3, 1, TRIM); t.at(r, x, y - 1, 1, 3, TRIM); last = (x, y)
def knuckled(c):
    def go(t, b):
        for k, r in t.box(b, c, 4).items():
            noise(t, r, c, 60, .76, 1.2)
            for y in range(7, r[3] - 1, 11): t.at(r, 0, y, r[2], 1, shade(c, .5)); t.at(r, 0, y + 1, r[2], 2, shade(c, 1.24))
    return go
def dark_glass(t, b):
    c = (78, 58, 122)
    for k, r in t.box(b, c, 2).items():
        w, h = r[2], r[3]; t.line(r, 1, h * .7, w - 2, h * .2, shade(c, 1.5)); t.line(r, 1, h * .8, w - 2, h * .3, shade(c, 1.24)); t.at(r, 1, 1, 1, h - 2, (176, 150, 220)); t.line(r, w - 2, h * .5, 2, h - 2, shade(c, .6))
def veil_strider():
    head = P("head", (0, -18, 0), (.08, 0, 0), [B(-3.3, -7, -3.5, 6.6, 7.4, 5, "mask"), B(-4.2, -8.4, -2.9, 1.5, 9.4, 7, "hood", id="hs"), B(2.7, -8.4, -2.9, 1.5, 9.4, 7, None, share="hs"), B(-4.2, -9, -3.9, 8.4, 2, 8, "hood"), B(-3, -7.6, 2, 6, 9, 2.6, "hood")], [P("peak", (0, -7.6, 3.4), (.7, 0, 0), [B(-2.2, -1, 0, 4.4, 3, 5, "hood")])])
    body = P("body", (0, -18, 0), boxes=[B(-3.6, .6, -2.2, 7.2, 12, 4.4, "robe"), B(-4.2, 12, -2.6, 8.4, 11, 5.2, "starred"), B(-5, 22.6, -3, 10, 9.6, 6, "rag"), B(-4.4, 11.4, -2.9, 8.8, 1.6, 5.8, "belt"), B(-1.1, 11, -3.4, 2.2, 2.4, 1, "stone")], kids=[
        P("mantle", (0, -.6, 0), boxes=[B(-6.4, 0, -3.6, 12.8, 4.6, 7.2, "mantle"), B(-5.4, 3.6, -3.1, 10.8, 5, 6.2, "mantle2")]), P("cape", (0, 1, 3), (.12, 0, 0), [B(-5, 0, 0, 10, 29, .9, "cape")])])
    arms = pair("arm", (4.8, -16.4, 0), [(0, -1.4, -1.7, 3.4, 12, 3.4, "sleeve"), (.5, 10, -1.2, 2.4, 11, 2.4, "skin"), (.1, 9.4, -1.7, 3.2, 2.4, 3.4, "belt"), (-.2, 20.4, -1.5, .9, 5, .9, "claw"), (1.1, 20.6, -1.8, .9, 5.8, .9, "claw"), (2.4, 20.4, -1.3, .9, 5, .9, "claw")]); arms[0].rot, arms[1].rot = (-.12, 0, -.1), (-.45, 0, .1)
    legs = pair("leg", (2, 10, 0), [(-1, 0, -1, 2, 13, 2, "skin"), (-1.1, 12.6, -2.8, 2.2, 1.4, 4, "claw")])
    shards = [P(f"v{i}", p, (.3, .5, r), [B(-1.1, -3, -.4, 2.2, 6, .8, "shard")]) for i, (p, r) in enumerate((((-10.5, -20, 2), .3), ((10.5, -23, 3), -.3), ((11, -2, 4), .2), ((-11, 2, 3), -.2)))]
    return [head, body, *arms, *legs, *shards]
C["veil_strider"] = (veil_strider, dict(mask=veil_mask, hood=folds(shade(VEIL, .84), TRIM), robe=folds(VEIL), starred=starred, rag=folds(shade(VEIL, .84), None, True), mantle=folds(shade(VEIL, 1.22), TRIM, True), mantle2=folds(shade(VEIL, .9), None, True), cape=folds(shade(VEIL, .74), None, True), sleeve=sleeve, belt=coat(TRIM, "plate"), stone=stone((120, 72, 168)), shard=dark_glass, skin=knuckled((80, 70, 98)), claw=knuckled((158, 148, 160))))

# -- Bone Piper
OLD = (216, 204, 172)
def bone(t, b):
    for k, r in t.box(b, OLD, 4).items():
        noise(t, r, OLD, 70, .82, 1.08)
        if r[3] > 14: crack(t, r, OLD, r[2] * .4, 3, 3, .55); t.at(r, 0, 2, r[2], 1, shade(OLD, .6)); t.at(r, 0, r[3] - 4, r[2], 1, shade(OLD, .6))
        if r[2] > 18 and k in ("front", "back"): t.at(r, r[2] // 2 - 1, 0, 3, r[3], shade(OLD, .55)); [t.at(r, x, r[3] - 2, 2, 2, shade(OLD, .5)) for x in range(3, r[2], 6)]
def skull(t, b):
    bone(t, b); r = t.faces(b)["front"]; w, h = r[2], r[3]; m = w // 2; dark = (44, 30, 36)
    for s in (-1, 1):
        x = m + s * 7; t.disc(r, x, 13, 5.2, shade(OLD, .58), ry=4.8); t.disc(r, x, 13, 4.3, dark, ry=4); light(t, r, x - 1, 12, 3, 3, (134, 226, 164)); t.at(r, x, 13, 1, 1, INK)
        t.line(r, m + s * 2, 9, m + s * 12, 6, shade(OLD, .5), 2); t.at(r, m + s * 11 - 1, 19, 3, 5, shade(OLD, .68))
    t.at(r, m - 2, 17, 1, 3, dark); t.at(r, m + 1, 17, 1, 3, dark); t.at(r, m - 7, 22, 14, 7, shade(OLD, .5))
    for x in range(m - 7, m + 7, 3): t.at(r, x, 22, 2, 3, (238, 228, 198)); t.at(r, x, 26, 2, 3, (226, 212, 178))
    crack(t, r, OLD, w * .74, 1, 3, .45)
def knit(c, alt):
    def go(t, b):
        for k, r in t.box(b, c, 3).items():
            for y in range(1, r[3] - 1, 3):
                for x in range((y // 3 % 2), r[2] - 1, 3): t.at(r, x, y, 1, 2, shade(c, .7)); t.at(r, x + 1, y, 1, 1, shade(c, 1.2))
            if k in SIDES: [t.at(r, x, 0, 3, r[3], alt, 4) for x in range(4, r[2], 12)]
    return go
def pipewood(t, b):
    c = (134, 84, 48)
    for k, r in t.box(b, c, 3).items():
        for x in range(1, r[2], 2): t.line(r, x, 0, x, r[3], shade(c, t.rng.choice((.72, .86, 1.16))))
        if k == "front": [(t.disc(r, r[2] / 2, y, 1.8, INK), t.at(r, r[2] // 2 - 1, y - 3, 2, 1, shade(c, 1.4))) for y in range(9, r[3] - 7, 7)]
        for y in (3, r[3] - 9): t.at(r, 0, y, r[2], 2, GOLD)
def note(t, b):
    c = (92, 158, 122); [t.at(r, 1, 1, max(1, r[2] // 2), 1, shade(c, 1.4)) for r in t.box(b, c, 2).values()]
def plume(t, b):
    c = (54, 128, 104)
    for k, r in t.box(b, c, 3).items():
        for y in range(1, r[3], 3): t.line(r, 0, y + 3, r[2] // 2, y, shade(c, .6)); t.line(r, r[2] // 2, y, r[2], y + 3, shade(c, 1.25))
        t.at(r, r[2] // 2, 0, 1, r[3], (206, 196, 150)); t.at(r, 0, 0, r[2], 4, (196, 120, 62), 4)
def boot(t, b):
    c = (84, 56, 44)
    for k, r in t.box(b, c, 4).items(): noise(t, r, c, 50, .7, 1.25); k in SIDES and (t.at(r, 0, r[3] - 2, r[2], 2, shade(c, .5)), t.at(r, 0, 3, r[2], 1, (196, 160, 110)))
def bone_piper():
    head = P("head", (0, 1, 0), (.1, 0, 0), [B(-3.8, -7.6, -3.8, 7.6, 7.6, 7.6, "skull"), B(-6, -8.6, -6, 12, 1.4, 12, "hat"), B(-3.6, -11.6, -3.6, 7.2, 3.2, 7.2, "hat"), B(-3.9, -9.6, -3.9, 7.8, 1.3, 7.8, "band"), B(-1, -10, -4.5, 2, 2, .8, "gold")], [
        P("crown", (.4, -11, .6), (-.3, 0, .18), [B(-2.6, -3.6, -2.6, 5.2, 4, 5.2, "hat")]), P("feather", (3.8, -9, 1), (-.5, 0, .5), [B(-.4, -8, -1.2, .8, 8, 2.6, "feather")])])
    body = P("body", (0, 1, 0), boxes=[B(-.9, 0, -.6, 1.8, 11, 1.8, "bone"), B(-3.8, 1.6, -2.1, 7.6, 1.3, 4.2, "bone"), B(-3.5, 3.6, -2, 7, 1.2, 4, "bone"), B(-3.2, 5.6, -1.9, 6.4, 1.2, 3.8, "bone"), B(-2.6, 7.5, -1.7, 5.2, 1, 3.4, "bone"), B(-3.4, 9.4, -1.9, 6.8, 2.2, 3.8, "bone"),
        B(-4.4, -1, -3.2, 8.8, 2.4, 6.4, "scarf"), B(1, 1, -3.4, 2.4, 6.4, 1, "scarf"), B(-5, 1, -1.8, 2, 8.6, 4.4, "coat", id="co"), B(3, 1, -1.8, 2, 8.6, 4.4, None, share="co"), B(-3.8, 8.4, -2.3, 7.6, 1.4, 4.6, "belt"), B(-4, 9.6, -2.8, 2.4, 3, 1.4, "pouch")], kids=[P("cape", (0, 1, 2.3), (.1, 0, 0), [B(-5, 0, 0, 10, 17, .9, "cape")])])
    arm = lambda s: [P("elbow" + str(s), (0, 5.2, 0), (-1.35, 0, 0), [B(-.8, 0, -.8, 1.6, 5.6, 1.6, "bone", id="fa") if s > 0 else B(-.8, 0, -.8, 1.6, 5.6, 1.6, None, share="fa")])]
    a = pair("arm", (4.4, 2, 0), [(-.9, -.9, -.9, 1.8, 6.4, 1.8, "bone"), (-1.4, -1.4, -1.5, 3, 4.4, 3, "coat")], arm); a[0].rot, a[1].rot = (-.75, .45, .1), (-.75, -.45, -.1)
    pipe = P("pipe", (0, -.6, -4.4), (-.95, 0, 0), [B(-.9, 0, -.9, 1.8, 11, 1.8, "pipe"), B(-1.5, 9.8, -1.5, 3, 2, 3, "gold")])
    notes = [P(f"n{i}", (x, y, z), (0, 0, r), [B(-1, -1, -.4, 2, 1.8, .8, "note"), B(.4, -5, -.3, .7, 4.4, .6, "note"), B(.4, -5, -.3, 2.4, 1, .6, "note")]) for i, (x, y, z, r) in enumerate(((-9, -5, -4, .2), (9.5, -8, -2, -.2)))]
    return [head, body, *a, pipe, *notes, *pair("leg", (1.9, 12, 0), [(-.9, 0, -.9, 1.8, 11, 1.8, "bone"), (-1.5, 0, -1.5, 3, 5, 3, "trouser"), (-1.5, 8.4, -1.6, 3, 3.6, 3.2, "boot"), (-1.5, 10, -3.4, 3, 2, 2.2, "boot")])]
PLUM = (96, 54, 102)
C["bone_piper"] = (bone_piper, dict(skull=skull, bone=bone, hat=folds(PLUM, None, False, ((136, 84, 62),), (222, 200, 150)), band=knit((176, 120, 62), (120, 60, 56)), gold=coat(GOLD, "plate"), feather=plume, scarf=knit((172, 62, 68), (214, 176, 120)), coat=folds((82, 62, 66), (150, 112, 74), False, ((110, 90, 70),)), belt=coat((88, 58, 44), "plate"), pouch=boot, cape=folds(shade(PLUM, .8), None, True, ((74, 92, 96), (136, 84, 62)), (222, 200, 150)), trouser=folds((70, 72, 88), None, True), pipe=pipewood, note=note, boot=boot))

# -- Prism Spinner: a furry jumping spider that lifts a fan of coloured glass, no longer a dark bug with crystals
FUR, PALE = (164, 98, 58), (232, 212, 176)
def spinner_face(t, b):
    fluffy(FUR)(t, b); r = t.faces(b)["front"]; w, h = r[2], r[3]; m = w // 2
    t.at(r, 2, h - 9, w - 4, 7, PALE, 5); t.fur(r, PALE, 20, .86)
    for s in (-1, 1):
        for x, y, q in ((m + s * 7, 10, 5.4), (m + s * 15, 7, 3)):
            t.disc(r, x, y, q + 1, INK); t.disc(r, x, y, q, (58, 128, 124)); t.disc(r, x, y + .5, q * .62, INK); t.at(r, int(x - q * .5), int(y - q * .6), 2, 2, (255, 255, 255))
        t.line(r, m + s * 2, 4, m + s * 12, 1, shade(FUR, .45), 2)
def banded(t, b):
    for k, r in t.box(b, FUR, 4).items():
        along = r[2] > r[3]; n = r[2] if along else r[3]
        for i in range(0, n, 16): t.at(r, *((i, 0, 7, r[3]) if along else (0, i, r[2], 7)), PALE, 5)
        t.fur(r, FUR, r[2] * r[3] // 16, .74)
def pane(c, core):
    def go(t, b):
        for k, r in t.box(b, c, 2).items():
            w, h = r[2], r[3]
            if k in ("front", "back"):
                m = w // 2; t.at(r, 2, 2, m - 2, h - 4, shade(c, 1.16)); t.at(r, m, 2, w - m - 2, h - 4, shade(c, .86))
                t.disc(r, m, 11, 5.4, INK); t.disc(r, m, 11, 4.4, core); t.disc(r, m, 11, 2, INK); t.at(r, m - 2, 8, 2, 1, (255, 255, 255))
                t.line(r, m, 18, m, h - 2, shade(c, .5)); [(t.line(r, m, y + 5, 2, y, shade(c, .62)), t.line(r, m, y + 5, w - 3, y, shade(c, .62))) for y in range(20, h - 5, 8)]
                t.line(r, 3, 4, 3, h - 8, shade(c, 1.5))
    return go
def prism_spinner():
    body = P("body", (0, 15, -2), boxes=[B(-4.6, -3.4, -4, 9.2, 6.4, 7.6, "fur"), B(-4.9, -2.8, -8.2, 9.8, 5.6, 4.6, "face"), B(-3, 2.2, -9, 1.9, 2.4, 2, "jaw", id="j"), B(1.1, 2.2, -9, 1.9, 2.4, 2, None, share="j"), B(-2.5, 4.2, -8.7, 1, 1.6, 1, "fang", id="f"), B(1.5, 4.2, -8.7, 1, 1.6, 1, None, share="f")],
        kids=[twin(s, "palp" + n, (4, 1.4, -7.4), [(-.9, 0, -2.4, 1.8, 1.8, 3.2, "jaw"), (-1, 0, -3.8, 2, 3, 1.8, "pale")], (.2, -.2, 0)) for s, n in ((1, "_l"), (-1, "_r"))])
    col = ("red", "gold", "green", "blue", "red2"); fan = [P(f"f{i}", (0, -4, 9.6 + abs(i - 2) * .25), (.1, 0, (i - 2) * .56), [B(-2.4, -12.5, -.5, 4.8, 12.5, 1, col[i])]) for i in range(5)]
    rear = P("rear", (0, 13.6, 1.6), (.5, 0, 0), [B(-4, -4, 0, 8, 7.6, 9.4, "fur2"), B(-3, -5, 1.4, 6, 1.4, 6.6, "fur2"), B(-1, -1, 9, 2, 2, 1.6, "pale")], fan)
    legs = []
    for i, (z, yaw, up) in enumerate(((-4.4, .85, -.75), (-2, .3, -.5), (.2, -.3, -.5), (2, -.8, -.6))):
        for s, n in ((1, "_l"), (-1, "_r")):
            k = f"leg{i}"; b = lambda *a, key, paint: B(a[0] if s > 0 else -a[0] - a[3], *a[1:], paint if s > 0 else None, **({"id": key} if s > 0 else {"share": key}))
            legs.append(P(k + n, (4 * s, 15, z), (0, yaw * s, up * s), [b(0, -1.1, -1.1, 6.4, 2.2, 2.2, key=k + "a", paint="leg")], [P(k + "x" + n, (6 * s, 0, 0), (0, 0, (1.25 - up) * s), [b(0, -.9, -.9, 9.6 if i in (0, 3) else 8.4, 1.8, 1.8, key=k + "b", paint="leg")])]))
    return [body, rear, *legs]
C["prism_spinner"] = (prism_spinner, dict(face=spinner_face, fur=fluffy(FUR, PALE), fur2=fluffy(shade(FUR, .84), PALE), pale=fluffy(PALE), jaw=fluffy((118, 66, 46)), fang=coat((54, 38, 42)), leg=banded, red=pane((196, 84, 78), (236, 190, 96)), gold=pane((220, 168, 76), (72, 150, 158)), green=pane((96, 160, 110), (236, 190, 96)), blue=pane((74, 134, 176), (236, 190, 96)), red2=pane((146, 92, 158), (236, 190, 96))))


def antler():
    """The Bramble Stag's trophy: one side of its antlers, in blossom."""
    from PIL import Image
    img = Image.new("RGBA", (32, 32))
    wood, dark, lit, bloom = (122, 88, 54), (72, 48, 30), (164, 124, 80), (240, 150, 190)
    branches = [((8, 29), (13, 18)), ((13, 18), (22, 11)), ((22, 11), (25, 3)), ((13, 18), (9, 7)), ((18, 14), (17, 5)), ((10, 24), (19, 22)), ((19, 22), (26, 17))]
    spots = {}
    for (ax, ay), (bx, by) in branches:
        for i in range(41):
            x, y = ax + (bx - ax) * i / 40, ay + (by - ay) * i / 40
            for dx in range(-1, 2): spots[int(x) + dx, int(y)] = lit if dx < 0 else wood if dx == 0 else dark
    for (x, y), c in spots.items():
        for nx, ny in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (x + nx, y + ny) not in spots and 0 <= x + nx < 32 and 0 <= y + ny < 32: img.putpixel((x + nx, y + ny), (38, 26, 20, 255))
    for (x, y), c in spots.items():
        if 0 <= x < 32 and 0 <= y < 32: img.putpixel((x, y), c + (255,))
    for cx, cy in ((25, 4), (9, 8), (26, 17), (17, 6), (14, 18)):
        for x in range(-2, 3):
            for y in range(-2, 3):
                if abs(x) + abs(y) < 3: img.putpixel((min(31, cx + x), max(0, cy + y)), ((250, 222, 130) if x == y == 0 else tuple(max(0, v - 14 * (x + y)) if v < 250 else v for v in bloom)) + (255,))
    img.save(ASSETS / "textures/item/bramble_antler.png")
    (ASSETS / "models/item/bramble_antler.json").write_text(json.dumps({"parent": "minecraft:item/generated", "textures": {"layer0": "arcaneguilds:item/bramble_antler"}}, indent=2) + "\n")


def main():
    methods, built = [], {}
    for i, (name, (make, paints)) in enumerate(C.items()):
        parts = make()
        tw, th = pack(parts)
        built[name] = (parts, tw, th)
        methods.append(java_method(name, parts, tw, th, False, f"The {name.replace('_', ' ').title()}. Texture {tw}x{th} units, painted at 4x."))
        paint_all(parts, tw, th, 4, paints, 900 + i, ASSETS / f"textures/entity/wild/{name}_wild.png")
        (ASSETS / f"models/item/{name}_spawn_egg.json").write_text(json.dumps({"parent": "minecraft:item/template_spawn_egg"}, indent=2) + "\n")
    JAVA.write_text(java_file("com.arcaneguilds.quest.client", "FoeMeshes", methods, "tools/art/quest_world/make_wild_foes.py").replace("import net.minecraft.client.model.HumanoidModel;\n", "").replace("import net.minecraft.client.model.geom.builders.CubeDeformation;\n", ""))
    antler()
    wild_loot.generate()
    if "--preview" in sys.argv:
        sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "edolas"))
        sys.modules.pop("preview", None)
        import preview
        from PIL import Image
        W = 420
        img = Image.new("RGB", (W * 4, W * 3))
        for n, (name, (parts, tw, th)) in enumerate(built.items()):
            img.paste(preview.render(preview.quads(parts, tw, th, {}), Image.open(ASSETS / f"textures/entity/wild/{name}_wild.png"), .5, -.25), (n % 4 * W, n // 4 * W))
        Path("build/edolas-preview").mkdir(parents=True, exist_ok=True)
        img.save("build/edolas-preview/foes.png")


if __name__ == "__main__": main()
