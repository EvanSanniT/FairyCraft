#!/usr/bin/env python3
"""The people and beasts of the wild quest biomes: models (WildMeshes.java) and textures from one table each, like the
Edolas mobs (tools/art/edolas/make_mobs.py, meshkit.py). Original designs. Run from the repository root:

    python3 tools/art/quest_world/make_wild_mobs.py             write the Java meshes and the textures
    python3 tools/art/quest_world/make_wild_mobs.py --preview   and draw them to build/edolas-preview/
"""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "edolas"))
from make_mobs import paint_all  # noqa: E402
from meshkit import B, INK, P, java_file, java_method, pack, shade  # noqa: E402

ASSETS = Path("common/src/main/resources/assets/arcaneguilds")
JAVA = Path("common/src/main/java/com/arcaneguilds/quest/client/WildMeshes.java")
SIDES = ("front", "back", "right", "left")

# ---- bandits and dark mages: the vanilla humanoid with kit over it ----


def folk_parts():
    head = P("head", base=True, boxes=[B(-4, -8, -4, 8, 8, 8, "head", uv=(0, 0), emit=False)], kids=[
        P("hood", boxes=[B(-4.6, -8.7, -4.5, 9.2, 8.9, 9.2, "hood"), B(-2.5, -9.6, 1.5, 5, 5, 4.6, "hoodtip")]),
        P("scarf", boxes=[B(-4.4, -3.2, -4.6, 8.8, 3.6, 9, "scarf"), B(1.2, -0.6, 3.9, 2.4, 6, 0.6, "tail")]),
        P("band", boxes=[B(-4.4, -7, -4.4, 8.8, 2, 8.8, "band"), B(-3.4, -6.6, 4.2, 1.6, 5, 0.6, "tail")]),
        P("horns", boxes=[B(-6.2, -8, -1.2, 2.4, 2.4, 2.4, "horn", id="root"), B(3.8, -8, -1.2, 2.4, 2.4, 2.4, None, share="root"), B(-6.9, -12, -0.9, 1.8, 5, 1.8, "horn", id="horn"), B(5.1, -12, -0.9, 1.8, 5, 1.8, None, share="horn")]),
    ])
    body = P("body", base=True, boxes=[B(-4, 0, -2, 8, 12, 4, "body", uv=(16, 16), emit=False)], kids=[
        P("vest", boxes=[B(-4.4, -0.3, -2.5, 8.8, 8.6, 5, "vest")]),
        P("belt", boxes=[B(-4.5, 8.6, -2.6, 9, 1.8, 5.2, "belt"), B(2, 9.2, -3.6, 2.4, 2.6, 1.4, "pouch"), B(-4.2, 9.2, -3.4, 1.9, 2.2, 1.2, "pouch")]),
        P("skirt", boxes=[B(-4.4, 10, -2.4, 8.8, 8.4, 4.8, "skirt")]),
        P("cloak", pivot=(0, 0, 2.5), rot=(0.08, 0, 0), boxes=[B(-5, -0.4, 0, 10, 17, 0.7, "cloak")]),
    ])
    rarm = P("right_arm", pivot=(-5, 2, 0), base=True, boxes=[B(-3, -2, -2, 4, 12, 4, "arm", uv=(40, 16), emit=False)], kids=[
        P("pad", boxes=[B(-4, -3, -2.7, 5, 4, 5.4, "pad"), B(-3.2, -4.4, -0.7, 1.4, 1.6, 1.4, "horn")]),
        P("wrap", boxes=[B(-3.3, 5.2, -2.3, 4.6, 3.6, 4.6, "wrap", id="wrap")])])
    larm = P("left_arm", pivot=(5, 2, 0), base=True, boxes=[B(-1, -2, -2, 4, 12, 4, None, uv=(40, 16), emit=False, mirror=True)], kids=[
        P("wrap", boxes=[B(-1.3, 5.2, -2.3, 4.6, 3.6, 4.6, None, share="wrap")])])
    rleg = P("right_leg", pivot=(-1.9, 12, 0), base=True, boxes=[B(-2, 0, -2, 4, 12, 4, "leg", uv=(0, 16), emit=False)], kids=[
        P("boot", boxes=[B(-2.3, 6.5, -2.4, 4.6, 5.6, 4.7, "boot", id="boot")])])
    lleg = P("left_leg", pivot=(1.9, 12, 0), base=True, boxes=[B(-2, 0, -2, 4, 12, 4, None, uv=(0, 16), emit=False, mirror=True)], kids=[
        P("boot", boxes=[B(-2.3, 6.5, -2.4, 4.6, 5.6, 4.7, None, share="boot")])])
    return [head, body, rarm, larm, rleg, lleg]


FOLK = {  # skin, hair, cloth (hood, scarf, cloak), shirt, vest, trousers, leather, metal, eyes
    "bandit_raider": dict(skin=(226, 178, 140), hair=(74, 44, 28), cloth=(166, 44, 40), shirt=(198, 178, 142), vest=(104, 66, 40), legs=(78, 72, 66), hide=(66, 44, 30), metal=(168, 170, 178), eye=(120, 70, 30)),
    "bandit_archer": dict(skin=(210, 160, 120), hair=(40, 34, 32), cloth=(62, 92, 58), shirt=(150, 134, 100), vest=(84, 74, 46), legs=(70, 60, 46), hide=(92, 62, 38), metal=(150, 130, 86), eye=(70, 110, 60)),
    "bandit_brute": dict(skin=(198, 144, 108), hair=(120, 60, 30), cloth=(58, 54, 66), shirt=(198, 144, 108), vest=(62, 48, 42), legs=(92, 58, 38), hide=(48, 36, 32), metal=(130, 132, 142), eye=(170, 60, 40)),
    "dark_mage": dict(skin=(206, 188, 190), hair=(60, 50, 84), cloth=(44, 34, 66), shirt=(70, 50, 98), vest=(54, 40, 80), legs=(36, 30, 48), hide=(30, 26, 38), metal=(196, 160, 72), eye=(214, 60, 190)),
    "dark_mage_flame": dict(skin=(214, 164, 130), hair=(120, 34, 24), cloth=(92, 26, 24), shirt=(140, 52, 30), vest=(70, 26, 24), legs=(44, 26, 26), hide=(38, 24, 22), metal=(232, 160, 60), eye=(255, 150, 40)),
    "dark_mage_frost": dict(skin=(214, 220, 230), hair=(206, 224, 240), cloth=(38, 66, 104), shirt=(96, 140, 184), vest=(44, 74, 116), legs=(34, 46, 68), hide=(30, 40, 58), metal=(206, 226, 240), eye=(90, 200, 255)),
    "dark_mage_storm": dict(skin=(196, 156, 120), hair=(226, 196, 84), cloth=(40, 44, 58), shirt=(92, 88, 60), vest=(52, 54, 70), legs=(34, 36, 46), hide=(28, 28, 36), metal=(240, 212, 80), eye=(250, 230, 90)),
}


#: What each look leaves off (FolkModel hides the same parts).
HIDDEN = {
    "bandit_raider": {("head", "hood"), ("head", "horns"), ("body", "skirt"), ("body", "cloak"), ("right_arm", "pad")},
    "bandit_archer": {("head", "scarf"), ("head", "band"), ("head", "horns"), ("body", "skirt"), ("right_arm", "pad")},
    "bandit_brute": {("head", "hood"), ("head", "scarf"), ("head", "band"), ("body", "vest"), ("body", "cloak")},
    "dark_mage": {("head", "scarf"), ("head", "band"), ("head", "horns"), ("right_arm", "pad")},
}
HIDDEN |= {f"dark_mage_{e}": HIDDEN["dark_mage"] for e in ("flame", "frost", "storm")}


def folk_paint(name):
    q = FOLK[name]
    skin, hair, cloth, shirt, vest, legs, hide, metal = (q[k] for k in ("skin", "hair", "cloth", "shirt", "vest", "legs", "hide", "metal"))
    mage, brute = name.startswith("dark_mage"), name == "bandit_brute"

    def folds(t, fs, c, step=6):
        for k in SIDES:
            f = fs[k]
            for x in range(3, f[2], step): t.at(f, x, 1, 2, f[3] - 2, shade(c, .84))
            t.weave(f, c, .93)

    def head(t, b):
        fs = t.box(b, skin, 2)
        fr = fs["front"]
        t.cel(fr, skin, "front", 2, shadow=.12)
        t.at(fs["top"], 0, 0, 32, 32, hair, 6)
        for k in ("back", "right", "left"): t.at(fs[k], 0, 0, 32, 22 if k == "back" else 13, hair, 6)
        for x in range(0, 32, 4): t.at(fr, x, 0, 4, 6 + (x * 7) % 5, hair, 5)
        for ex, side in ((6, 1), (18, -1)):
            t.at(fr, ex, 13, 8, 6, INK), t.at(fr, ex + 1, 14, 6, 4, (246, 242, 236))
            t.at(fr, ex + (3 if side > 0 else 1), 14, 3, 4, q["eye"]), t.at(fr, ex + (4 if side > 0 else 2), 15, 1, 2, INK)
            t.line(fr, ex - 1 if side > 0 else ex + 8, 9, ex + 7 if side > 0 else ex, 12, shade(hair, .6), 2)      # a scowl
        t.at(fr, 14, 17, 3, 5, shade(skin, .8))
        t.at(fr, 10, 25, 12, 2, (92, 44, 40)), t.at(fr, 12, 25, 2, 1, (240, 236, 224))
        t.line(fr, 20, 8, 25, 22, (176, 86, 76))                                                                    # an old scar
        if brute:
            for x in range(4, 28): t.at(fr, x, 22 + (x % 3), 1, 10, hair) if not 11 < x < 21 else t.at(fr, x, 28, 1, 4, hair)

    def hood(t, b):
        fs = t.box(b, cloth, 3)
        folds(t, fs, cloth)
        fr = fs["front"]
        t.hole(fr, 5, 7, fr[2] - 10, fr[3] - 7)
        t.at(fr, 4, 6, fr[2] - 8, 1, metal if mage else shade(cloth, .6)), t.at(fr, 4, 6, 1, 99, metal if mage else shade(cloth, .6)), t.at(fr, fr[2] - 5, 6, 1, 99, metal if mage else shade(cloth, .6))
        t.hole(fs["bottom"], 0, 0, 99, 99)

    def plain(c, step=6):
        def go(t, b): folds(t, t.box(b, c, 3), c, step)
        return go

    def scarf(t, b):
        fs = t.box(b, cloth, 3)
        for k in SIDES:
            f = fs[k]
            for y in (4, 9): t.line(f, 0, y, f[2], y + 2, shade(cloth, .72))
            for x in range(5, f[2], 9): t.at(f, x, 11, 2, 2, shade(cloth, 1.4))

    def band(t, b):
        fs = t.box(b, cloth, 3)
        t.at(fs["front"], 12, 1, 11, 6, metal), t.at(fs["front"], 14, 2, 7, 4, shade(metal, .7)), t.at(fs["front"], 16, 3, 3, 2, shade(metal, 1.3))
        for k in ("top", "bottom"): t.hole(fs[k], 0, 0, 99, 99)

    def horn(t, b):
        fs = t.box(b, (222, 208, 176), 3)
        for k in SIDES:
            for y in range(2, fs[k][3], 4): t.at(fs[k], 0, y, 99, 1, (150, 132, 98))

    def body(t, b):
        fs = t.box(b, shirt, 2)
        folds(t, fs, shirt)
        fr = fs["front"]
        if brute:
            t.at(fr, 6, 9, 9, 1, shade(skin, .72)), t.at(fr, 17, 9, 9, 1, shade(skin, .72)), t.at(fr, 15, 3, 2, 26, shade(skin, .8))
            for y in (15, 20, 25): t.at(fr, 9, y, 14, 1, shade(skin, .78))
        else: t.at(fr, 13, 0, 6, 9, skin), t.line(fr, 12, 0, 16, 9, shade(shirt, .6)), t.line(fr, 20, 0, 16, 9, shade(shirt, .6))

    def vest_(t, b):
        fs = t.box(b, vest, 3)
        fr = fs["front"]
        t.hole(fr, 12, 0, fr[2] - 24, fr[3])
        for k in SIDES:
            f = fs[k]
            t.at(f, 0, -3, f[2], 1, shade(vest, 1.35))
            for x in range(2, f[2], 4): t.dot(f, x, f[3] - 5, shade(vest, 1.5))                                       # stitching
        for y in (8, 16, 24): t.at(fr, 8, y, 4, 2, metal), t.at(fr, fr[2] - 12, y, 4, 2, metal)
        if mage:
            for cx in (6, fr[2] - 7): t.disc(fr, cx, 14, 4, metal), t.disc(fr, cx, 14, 2.6, vest)
        for x, y in ((9, 9), (24, 20)): t.at(fs["back"], x, y, 6, 5, shade(vest, .7)), t.ink((fs["back"][0] + x, fs["back"][1] + y, 6, 5), vest)
        for k in ("top", "bottom"): t.hole(fs[k], 4, 4, fs[k][2] - 8, fs[k][3] - 8)

    def belt(t, b):
        fs = t.box(b, hide, 2)
        fr = fs["front"]
        t.at(fr, 14, 0, 9, 7, metal), t.at(fr, 16, 2, 5, 3, hide)
        for k in SIDES: t.rivets(fs[k], [(x, 3) for x in range(3, fs[k][2] - 2, 7) if k != "front" or not 11 < x < 24], metal)

    def pouch(t, b):
        fs = t.box(b, shade(hide, 1.35), 2)
        t.at(fs["front"], 0, 0, 99, 4, hide), t.at(fs["front"], 3, 3, 2, 2, metal)

    def skirt(t, b):
        fs = t.box(b, shirt if mage else cloth, 3)
        folds(t, fs, shirt if mage else cloth, 5)
        for k in SIDES:
            f = fs[k]
            if mage: t.at(f, 0, -5, 99, 2, metal)
            else:
                for x in range(f[2]): t.hole(f, x, f[3] - 2 - (x * 5) % 7, 1, 9)
        t.hole(fs["front"], fs["front"][2] // 2 - 3, 10, 6, 99)
        for k in ("top", "bottom"): t.hole(fs[k], 0, 0, 99, 99)

    def cloak(t, b):
        fs = t.box(b, cloth, 3)
        for k in ("front", "back"):
            f = fs[k]
            for x in range(3, f[2], 7): t.at(f, x, 2, 2, f[3] - 2, shade(cloth, .8))
            for x in range(f[2]): t.hole(f, x, f[3] - (3 + (x * 13) % 8), 1, 12)
        if mage:                                                                                                    # a many-pointed star, the mark of no real guild
            f = fs["back"]
            for i in range(4): t.line(f, 20 - [0, 9, 7, 7][i], 26 - [9, 0, 7, -7][i], 20 + [0, 9, 7, 7][i], 26 + [9, 0, 7, -7][i], metal)
            t.disc(f, 20.5, 26.5, 3, q["eye"])

    def arm(t, b):
        c = skin if brute else shirt
        fs = t.box(b, c, 2, over={"bottom": skin})
        for k in SIDES:
            f = fs[k]
            t.at(f, 0, 36, f[2], 12, skin), t.at(f, 0, 44, f[2], 4, shade(skin, .85))
            for x in range(3, f[2], 4): t.at(f, x, 43, 1, 5, shade(skin, .6))
            if not brute: t.at(f, 0, 35, f[2], 1, shade(shirt, .6))
            elif k != "back": t.line(f, 2, 14, 13, 18, (70, 60, 96), 2), t.line(f, 2, 18, 13, 14, (70, 60, 96), 2)     # tattoo

    def pad(t, b):
        fs = t.box(b, metal if not mage else cloth, 3)
        for k in SIDES: t.at(fs[k], 0, -4, 99, 2, hide if not mage else metal), t.rivets(fs[k], [(x, 3) for x in range(3, fs[k][2] - 2, 6)], metal)

    def wrap(t, b):
        c = (206, 192, 160) if not mage else hide
        fs = t.box(b, c, 2)
        for k in SIDES:
            for y in range(0, fs[k][3], 4): t.line(fs[k], 0, y, fs[k][2], y + 2, shade(c, .72))

    def leg(t, b):
        fs = t.box(b, legs, 3)
        folds(t, fs, legs, 5)
        t.at(fs["front"], 4, 16, 8, 7, shade(legs, .75))

    def boot(t, b):
        fs = t.box(b, hide, 2)
        for k in SIDES: t.at(fs[k], 0, 0, 99, 4, shade(hide, 1.5), 6), t.at(fs[k], 0, -3, 99, 3, shade(hide, .5))
        for y in (8, 13): t.at(fs["front"], 4, y, 10, 1, metal)

    return dict(head=head, hood=hood, hoodtip=plain(cloth), scarf=scarf, tail=plain(cloth, 4), band=band, horn=horn, body=body, vest=vest_, belt=belt, pouch=pouch,
                skirt=skirt, cloak=cloak, arm=arm, pad=pad, wrap=wrap, leg=leg, boot=boot)


# ---- Vulcans: great apes with a pointed crest, long arms and a grin ----

def vulcan_parts():
    head = P("head", pivot=(0, -9, -6), boxes=[
        B(-4.5, -7, -6, 9, 9, 8, "face"), B(-5, -1.5, -8.4, 10, 5, 5, "muzzle"), B(-4.8, -5.6, -6.8, 9.6, 1.8, 1.4, "brow"),
    ], kids=[P("crest", pivot=(0, -7, -2), rot=(-0.35, 0, 0), boxes=[B(-3, -4, -3, 6, 4.4, 6, "crest"), B(-1.8, -8, -1.8, 3.6, 4.2, 3.6, "crest"), B(-0.8, -10.6, -0.8, 1.6, 2.8, 1.6, "crest")]),
             P("ear_l", pivot=(4.5, -4, -2), rot=(0, -0.3, 0.35), boxes=[B(0, -1.6, -0.6, 6, 3.2, 1.2, "ear", id="ear")]),
             P("ear_r", pivot=(-4.5, -4, -2), rot=(0, 0.3, -0.35), boxes=[B(-6, -1.6, -0.6, 6, 3.2, 1.2, None, share="ear")])])
    body = P("body", pivot=(0, 4, 2), rot=(0.42, 0, 0), boxes=[
        B(-8, -17, -5, 16, 12, 11, "chest"), B(-6.5, -5, -4, 13, 9, 9, "belly"), B(-8.6, -18.4, -4, 17.2, 3, 9, "mane"), B(-5, -14, 5.6, 10, 12, 2.4, "mane")])
    limbs = []
    for s, n in ((1, "arm_l"), (-1, "arm_r")):
        x = lambda a, w: a if s > 0 else -a - w
        k = lambda i: dict(id=i) if s > 0 else dict(share=i)
        paint = lambda p: p if s > 0 else None
        limbs.append(P(n, pivot=(8.5 * s, -9, -4), boxes=[
            B(x(-1, 6.4), -3, -3.2, 6.4, 13, 6.4, paint("upper"), **k("upper")), B(x(-1.4, 7.2), 9.5, -4, 7.2, 13, 7.4, paint("fore"), **k("fore")),
            B(x(-1, 6.4), 22, -4.6, 6.4, 4.6, 6.6, paint("fist"), **k("fist")), B(x(-1.8, 8), 12, -4.4, 8, 2, 8.2, paint("cuff"), **k("cuff"))]))
    for s, n in ((1, "leg_l"), (-1, "leg_r")):
        k = lambda i: dict(id=i) if s > 0 else dict(share=i)
        paint = lambda p: p if s > 0 else None
        limbs.append(P(n, pivot=(4.4 * s, 9, 4), boxes=[B(-3.2, -2, -3.4, 6.4, 12, 6.8, paint("thigh"), **k("thigh")), B(-3.6, 11, -7, 7.2, 4, 10, paint("foot"), **k("foot"))]))
    return [body, head] + limbs


VULCANS = {  # fur, pale fur, marks, skin
    "vulcan_forest": dict(fur=(64, 128, 76), pale=(196, 214, 150), mark=(34, 84, 58), skin=(150, 116, 92), eye=(236, 196, 60)),
    "vulcan_snow": dict(fur=(226, 234, 244), pale=(168, 190, 216), mark=(120, 146, 186), skin=(112, 122, 150), eye=(230, 90, 60)),
    "vulcan_ash": dict(fur=(74, 66, 70), pale=(148, 124, 110), mark=(206, 86, 36), skin=(92, 70, 66), eye=(255, 170, 40)),
}


def vulcan_paint(name):
    q = VULCANS[name]
    fur, pale, mark, skin = q["fur"], q["pale"], q["mark"], q["skin"]

    def furry(c, n=60):
        def go(t, b):
            fs = t.box(b, c, 5)
            for f in fs.values():
                t.fur(f, c, n * f[2] * f[3] // 1200 + 8)
                for x in range(1, f[2] - 2, 3): t.at(f, x, f[3] - 3 - (x * 7) % 4, 1, 3, shade(c, .7))
            return fs
        return go

    def face(t, b):
        fs = furry(fur)(t, b)
        fr = fs["front"]
        t.disc(fr, fr[2] / 2, 24, 16, skin, ry=15)
        for cx in (10, 26):
            t.disc(fr, cx, 18, 5.6, INK), t.disc(fr, cx, 18, 4.4, (250, 246, 230)), t.disc(fr, cx + (1 if cx < 18 else -1), 19, 2.6, q["eye"]), t.disc(fr, cx + (1 if cx < 18 else -1), 19, 1.2, INK)

    def muzzle(t, b):
        fs = t.box(b, shade(skin, 1.12), 3)
        fr = fs["front"]
        t.at(fr, 14, 2, 4, 3, INK), t.at(fr, 22, 2, 4, 3, INK)
        t.at(fr, 3, 9, fr[2] - 6, 8, (70, 24, 30))
        for x in range(4, fr[2] - 5, 5): t.at(fr, x, 9, 4, 3, (246, 240, 220)), t.at(fr, x + 1, 14, 4, 3, (232, 224, 200))
        for x in (6, fr[2] - 9): t.at(fr, x, 9, 3, 7, (252, 248, 234))                                                  # fangs

    def chest(t, b):
        fs = furry(fur)(t, b)
        fr = fs["front"]
        t.disc(fr, 21, 22, 14, pale, ry=17), t.disc(fr, 43, 22, 14, pale, ry=17), t.at(fr, 31, 8, 2, 36, shade(pale, .7))
        for x, y in ((14, 14), (50, 14), (18, 34), (46, 34)): t.disc(fr, x, y, 3, mark)
        for x, y in ((12, 12), (30, 20), (48, 12), (22, 34), (42, 34)): t.disc(fs["back"], x, y, 5, mark), t.disc(fs["back"], x, y, 2.6, shade(fur, 1.1))

    def belly(t, b):
        fs = furry(fur)(t, b)
        t.disc(fs["front"], 26, 16, 18, pale, ry=17), t.disc(fs["front"], 26, 20, 2, shade(pale, .6))

    def banded(t, b):
        fs = furry(fur)(t, b)
        for k in SIDES:
            for y in (10, 26, 40): t.at(fs[k], 0, y, fs[k][2], 5, mark, 5)

    def fist(t, b):
        fs = t.box(b, skin, 3)
        for x in (6, 12, 18): t.at(fs["front"], x, 6, 1, 99, shade(skin, .55)), t.at(fs["bottom"], x, 0, 1, 99, shade(skin, .55))

    def ear(t, b):
        fs = t.box(b, skin, 3)
        t.at(fs["front"], 3, 4, 17, 4, shade(skin, 1.35))

    return dict(face=face, muzzle=muzzle, brow=furry(shade(fur, .75)), crest=furry(mark), ear=ear, chest=chest, belly=belly, mane=furry(shade(fur, .82)), upper=furry(fur), fore=banded,
                fist=fist, cuff=furry(pale), thigh=furry(fur), foot=fist)


MODELS = {"folk": (folk_parts, True, 4, "Bandits and dark mages: hood, scarf, headband, vest, cloak, shoulder pad and robe over the vanilla figure."),
          "vulcan": (vulcan_parts, False, 4, "A Vulcan: a great ape with a pointed crest, long ears, long banded arms and a wide grin.")}


def main():
    methods, built = [], {}
    for name, (make, humanoid, scale, doc) in MODELS.items():
        parts = make()
        tw, th = pack(parts, reserve=(64, 32) if humanoid else None)
        built[name] = (parts, tw, th, scale)
        methods.append(java_method(name, parts, tw, th, humanoid, doc + f" Texture {tw}x{th} units, painted at {scale}x."))
    JAVA.write_text(java_file("com.arcaneguilds.quest.client", "WildMeshes", methods, "tools/art/quest_world/make_wild_mobs.py"))
    out = ASSETS / "textures/entity/wild"
    out.mkdir(parents=True, exist_ok=True)
    for kind, table, paint in (("folk", FOLK, folk_paint), ("vulcan", VULCANS, vulcan_paint)):
        parts, tw, th, s = built[kind]
        for i, name in enumerate(table): paint_all(parts, tw, th, s, paint(name), 60 + i, out / f"{name}.png")
    for egg in ("bandit", "dark_mage", "vulcan"):
        (ASSETS / f"models/item/{egg}_spawn_egg.json").write_text(json.dumps({"parent": "minecraft:item/template_spawn_egg"}, indent=2) + "\n")
    if "--preview" in sys.argv:
        import preview
        from PIL import Image
        W, views = 420, ((0.0, -0.25), (0.7, -0.3), (2.5, -0.3), (3.14, -0.2))
        looks = [("folk", n) for n in FOLK] + [("vulcan", n) for n in VULCANS]
        img = Image.new("RGB", (W * 4, W * len(looks)))
        for j, (kind, name) in enumerate(looks):
            parts, tw, th, _ = built[kind]
            qs = preview.quads(parts, tw, th, {}, HIDDEN.get(name, ()))
            for i, (yaw, pitch) in enumerate(views): img.paste(preview.render(qs, Image.open(out / f"{name}.png"), yaw, pitch), (i * W, j * W))
        Path("build/edolas-preview").mkdir(parents=True, exist_ok=True)
        img.save("build/edolas-preview/wild.png")


if __name__ == "__main__": main()
