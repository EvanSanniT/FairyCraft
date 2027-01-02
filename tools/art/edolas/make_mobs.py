#!/usr/bin/env python3
"""Models and textures for plan step E3.4 (Edolas mobs). Original art, drawn by code.

Each model is a table of parts and boxes below. From the tables this script writes
  common/.../world/edolas/mobs/client/EdolasMobMeshes.java   the geometry (generated: do not edit by hand)
  textures/entity/<name>.png                                  textures painted on the same boxes
so the two never drift. Textures are painted at several pixels per model unit (SCALE), so faces carry real detail:
eyes with irises and highlights, rivets, chain mail, trim and insignia, fur and feathers.

  royal_soldier / royal_lancer / royal_rifleman / fairy_hunter   army(): humanoid + helm, plate, cape, rank pieces
  drained_husk                                                    husk(): humanoid + hood, tattered cloak, dead crystals
  legion, legion_tamed, legion_white(_tamed)                      legion(): a horned, winged beast; the tamed one saddled;
                                                                  the White Legion is a rare, smaller pale variant
  exceed_0..2                                                     exceed(): a cat folk citizen in three outfits
  lacrima_mite                                                    mite()
  skyfin_ray                                                      ray()
  item/royal_lance, item/royal_rifle, spawn egg models and lang

Designs follow the anime's design language (the Royal Army's plate, capes and helms; Legion's dark coat, flat
angular head, round beady eyes, big black horns and whip tail; the Exceeds' big heads, round eyes and clothes)
but every design, emblem and colour scheme here is our own. No canon characters or canon emblems.

Run from the repository root:
    python3 tools/art/edolas/make_mobs.py
"""
import json
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from meshkit import B, P, Tex, INK, pack, java_method, java_file, shade, mix, clamp  # noqa: E402

ASSETS = Path("common/src/main/resources/assets/arcaneguilds")
NS = "arcaneguilds"
ENTITY = ASSETS / "textures/entity"
JAVA = Path("common/src/main/java/com/arcaneguilds/world/edolas/mobs/client/EdolasMobMeshes.java")
GOLD, GOLD_LT, GOLD_DK = (226, 182, 72), (250, 222, 130), (150, 108, 40)
WHITE = (250, 250, 252)


# ================================================================ shared emblems

def kingdom_crest(t, face, cx, cy, r, gold, gem=(110, 230, 240)):
    """The kingdom's crest (original): a ring with a lacrima diamond inside, a three-point crown on top and a
    small wing either side."""
    ink = shade(gold, .45)
    t.disc(face, cx, cy, r, ink)
    t.disc(face, cx, cy, r - 1, gold)
    t.disc(face, cx, cy, max(1, r - 2.2), shade(gold, .62))
    k = max(1, int(r * .55))
    for dy in range(-k, k + 1):
        span = k - abs(dy)
        for dx in range(-span, span + 1):
            col = gem if abs(dx) + abs(dy) < k else shade(gem, .55)
            if dx < 0 and dy < 0:
                col = mix(col, WHITE, .35)
            t.dot(face, int(cx + dx), int(cy + dy), col)
    top = int(cy - r - 1)
    for i, dx in enumerate((-r * .55, 0, r * .55)):
        h = 3 if i == 1 else 2
        t.at(face, int(cx + dx) - 1, top - h, 2, h + 1, gold)
        t.dot(face, int(cx + dx), top - h - 1, GOLD_LT)
    t.at(face, int(cx - r * .7), top, int(r * 1.4) + 1, 1, gold)
    for side in (-1, 1):
        for i in range(max(2, int(r * .8))):
            x = int(cx + side * (r + 1 + i))
            t.at(face, x if side > 0 else x, int(cy - 1 - i // 2), 1, 2 + (i % 2), gold)


def broken_wing(t, face, cx, cy, r, red):
    """The Crimson Huntresss' mark (original): a fairy wing cut through by a jagged slash."""
    t.disc(face, cx - r * .25, cy - r * .3, r * .7, red, ry=r * .45)
    t.disc(face, cx - r * .1, cy + r * .35, r * .5, shade(red, .8), ry=r * .32)
    for i in range(int(r * 2)):
        x = int(cx - r + i)
        y = int(cy + r * .6 - i * .7 + (1 if i % 3 == 0 else 0))
        t.dot(face, x, y, INK)
        t.dot(face, x, y + 1, INK)


def eye(t, face, x, y, w, h, iris, lash=INK, look=0, white=(248, 246, 240)):
    """An anime-style eye: a heavy upper lash line, white, a tall iris with a pupil and a highlight."""
    t.at(face, x, y + 1, w, h - 1, white)
    iw = max(2, w // 2)
    ix = x + (w - iw) // 2 + look
    t.at(face, ix, y + 1, iw, h - 1, iris)
    t.at(face, ix, y + h - 2, iw, 1, shade(iris, 1.3))
    t.at(face, ix + iw // 2 - (iw // 4), y + 1, max(1, iw // 2), max(1, h - 2), shade(iris, .35))
    t.dot(face, ix, y + 1, WHITE)
    t.at(face, x - 1, y, w + 2, 1, lash)
    t.dot(face, x + w, y + 1, lash)
    t.dot(face, x - 1, y + 1, lash)


# ================================================================ the Royal Army

ARMY = {
    "royal_soldier": dict(plate=(176, 186, 202), trim=GOLD, cloth=(44, 74, 150), lining=(170, 40, 48),
                          leather=(112, 74, 46), skin=(228, 180, 142), hair=(96, 62, 40), iris=(52, 96, 160),
                          plume=(52, 96, 210), under=(70, 66, 74), trousers=(58, 58, 72)),
    "royal_lancer": dict(plate=(214, 222, 234), trim=(238, 240, 248), cloth=(36, 64, 128), lining=(238, 240, 248),
                         leather=(96, 64, 44), skin=(214, 166, 128), hair=(40, 34, 38), iris=(92, 64, 40),
                         plume=(246, 246, 250), under=(84, 84, 96), trousers=(48, 48, 62)),
    "royal_rifleman": dict(plate=(150, 156, 168), trim=(200, 160, 84), cloth=(47, 79, 143), lining=(176, 46, 46),
                           leather=(128, 90, 56), skin=(200, 150, 112), hair=(70, 46, 32), iris=(60, 110, 70),
                           plume=(110, 80, 50), under=(92, 82, 72), trousers=(70, 62, 52)),
    "fairy_hunter": dict(plate=(46, 44, 54), trim=(196, 38, 44), cloth=(128, 22, 30), lining=(30, 28, 36),
                         leather=(44, 38, 40), skin=(60, 56, 64), hair=(28, 26, 30), iris=(220, 40, 40),
                         plume=(196, 38, 44), under=(36, 34, 42), trousers=(32, 30, 38)),
    # E3.7: the four captains (bosses). Our own colourways on the army frame, titles only.
    "rose_captain": dict(plate=(236, 230, 236), trim=GOLD, cloth=(196, 58, 104), lining=(250, 200, 214),
                         leather=(120, 70, 60), skin=(232, 186, 150), hair=(238, 204, 120), iris=(200, 60, 110),
                         plume=(232, 80, 122), under=(110, 84, 96), trousers=(70, 46, 60)),
    "conductor": dict(plate=(40, 40, 46), trim=(240, 240, 236), cloth=(26, 26, 30), lining=(80, 200, 170),
                      leather=(30, 30, 34), skin=(222, 176, 140), hair=(150, 40, 46), iris=(80, 200, 170),
                      plume=(80, 200, 170), under=(60, 60, 68), trousers=(240, 240, 236)),
    "chief_of_staff": dict(plate=(122, 116, 92), trim=(214, 176, 92), cloth=(70, 78, 52), lining=(140, 34, 40),
                           leather=(92, 66, 44), skin=(206, 160, 128), hair=(200, 200, 196), iris=(120, 120, 60),
                           plume=(214, 176, 92), under=(84, 80, 66), trousers=(56, 58, 44)),
    "panther_captain": dict(plate=(36, 36, 44), trim=(236, 196, 60), cloth=(30, 30, 40), lining=(236, 196, 60),
                            leather=(40, 36, 40), skin=(54, 52, 64), hair=(30, 30, 38), iris=(250, 210, 60),
                            plume=(236, 196, 60), under=(44, 44, 54), trousers=(34, 34, 42), horn=(40, 40, 50)),
}


# Parts each texture's model hides (the Java models hide the same ones: ArmyModel, ExceedModel, LegionModel).
HIDDEN = {
    "royal_soldier": {"visor", "brim", "goggles", "crest_lancer", "horn_l", "horn_r"},
    "royal_lancer": {"visor", "brim", "goggles", "crest_soldier", "horn_l", "horn_r", "pouch"},
    "royal_rifleman": {"visor", "nose", "cheek_l", "cheek_r", "crest_soldier", "crest_lancer", "horn_l", "horn_r"},
    "fairy_hunter": {"brim", "goggles", "nose", "crest_lancer", "pouch"},
    "rose_captain": {"visor", "brim", "goggles", "nose", "crest_soldier", "horn_l", "horn_r"},
    "conductor": {"visor", "goggles", "nose", "cheek_l", "cheek_r", "crest_soldier", "crest_lancer", "horn_l", "horn_r", "pouch"},
    "chief_of_staff": {"visor", "brim", "nose", "crest_lancer", "horn_l", "horn_r"},
    "panther_captain": {"visor", "brim", "goggles", "nose", "crest_soldier", "crest_lancer", "pouch"},
    "legion": {"saddle"},
    "legion_white": {"saddle"},
    "exceed_0": {"hat", "apron", "scarf"},
    "exceed_1": {"satchel", "scarf"},
    "exceed_2": {"hat", "apron", "satchel"},
}


def army_parts():
    head = P("head", base=True, boxes=[B(-4, -8, -4, 8, 8, 8, "a_head", uv=(0, 0), emit=False)], kids=[
        P("helm", boxes=[B(-4.5, -8.75, -4.5, 9, 4.25, 9, "a_dome"), B(-3.5, -9.5, -3.5, 7, 0.75, 7, "a_dometop")]),
        P("cheek_r", boxes=[B(-4.6, -4.75, -4.6, 1, 4.25, 4.5, "a_cheek", id="cheek")]),
        P("cheek_l", boxes=[B(3.6, -4.75, -4.6, 1, 4.25, 4.5, None, share="cheek")]),
        P("nose", boxes=[B(-0.5, -4.75, -4.85, 1, 2.75, 0.5, "a_nose")]),
        P("visor", boxes=[B(-4.4, -4.75, -4.9, 8.8, 4.5, 0.5, "a_visor")]),
        P("brim", boxes=[B(-4.25, -4.75, -6.5, 8.5, 0.5, 2, "a_brim")]),
        P("goggles", boxes=[B(-4.25, -7.5, -4.85, 8.5, 1.75, 0.5, "a_goggles")]),
        P("crest_soldier", boxes=[B(-0.6, -11.5, -4, 1.2, 2.25, 8.5, "a_plume"),
                                  B(-0.5, -10.25, 4.25, 1, 5.5, 1.25, "a_plume_tail")]),
        P("crest_lancer", boxes=[B(-0.75, -13.75, -2.5, 1.5, 4.5, 6, "a_plume_tall"),
                                 B(-0.6, -12, 3.5, 1.2, 7, 1.5, "a_plume_tail")]),
        P("horn_r", pivot=(-3.25, -8.25, -0.5), rot=(-0.45, 0, -0.55),
          boxes=[B(-0.8, -3, -0.8, 1.6, 3, 1.6, "a_horn", id="horn")],
          kids=[P("tip", pivot=(0, -3, 0), rot=(-0.6, 0, 0), boxes=[B(-0.5, -3.5, -0.5, 1, 3.5, 1, "a_horntip", id="horntip")])]),
        P("horn_l", pivot=(3.25, -8.25, -0.5), rot=(-0.45, 0, 0.55),
          boxes=[B(-0.8, -3, -0.8, 1.6, 3, 1.6, None, share="horn")],
          kids=[P("tip", pivot=(0, -3, 0), rot=(-0.6, 0, 0), boxes=[B(-0.5, -3.5, -0.5, 1, 3.5, 1, None, share="horntip")])]),
    ])
    body = P("body", base=True, boxes=[B(-4, 0, -2, 8, 12, 4, "a_body", uv=(16, 16), emit=False)], kids=[
        P("gorget", boxes=[B(-3.75, -0.75, -2.6, 7.5, 1.75, 5.2, "a_gorget")]),
        P("breastplate", boxes=[B(-4.4, 0.25, -2.8, 8.8, 7.25, 1, "a_breast")]),
        P("backplate", boxes=[B(-4.4, 0.25, 1.8, 8.8, 7, 1, "a_backplate")]),
        P("belt", boxes=[B(-4.3, 9, -2.4, 8.6, 1.5, 4.8, "a_belt"), B(-1, 8.75, -2.75, 2, 2, 0.5, "a_buckle")]),
        P("pouch", boxes=[B(2.1, 9.75, -3.1, 2, 2.25, 1, "a_pouch")]),
        P("tabard", boxes=[B(-2.75, 10.5, -2.65, 5.5, 5.5, 0.5, "a_tabard")]),
        P("cape", pivot=(0, 0, 2.3), boxes=[B(-4.6, -0.9, 0, 9.2, 1.5, 1, "a_collar"),
                                            B(-4.5, 0, 0.6, 9, 17, 0.5, "a_cape")]),
    ])
    rarm = P("right_arm", pivot=(-5, 2, 0), base=True, boxes=[B(-3, -2, -2, 4, 12, 4, "a_arm", uv=(40, 16), emit=False)], kids=[
        P("pauldron", boxes=[B(-3.9, -3, -2.7, 5, 2.25, 5.4, "a_pauldron", id="paul"),
                             B(-3.7, -0.9, -2.5, 4.4, 1.5, 5, "a_pauldron2", id="paul2")]),
        P("vambrace", boxes=[B(-3.3, 5.25, -2.3, 4.6, 3, 4.6, "a_vambrace", id="vamb")]),
    ])
    larm = P("left_arm", pivot=(5, 2, 0), base=True, boxes=[B(-1, -2, -2, 4, 12, 4, None, uv=(40, 16), emit=False, mirror=True)], kids=[
        P("pauldron", boxes=[B(-1.1, -3, -2.7, 5, 2.25, 5.4, None, share="paul"),
                             B(-0.7, -0.9, -2.5, 4.4, 1.5, 5, None, share="paul2")]),
        P("vambrace", boxes=[B(-1.3, 5.25, -2.3, 4.6, 3, 4.6, None, share="vamb")]),
    ])
    rleg = P("right_leg", pivot=(-1.9, 12, 0), base=True, boxes=[B(-2, 0, -2, 4, 12, 4, "a_leg", uv=(0, 16), emit=False)], kids=[
        P("greave", boxes=[B(-2.3, 4.25, -2.7, 4.6, 2.5, 1, "a_knee", id="knee"),
                           B(-2.3, 8.25, -2.3, 4.6, 1.5, 4.6, "a_cuff", id="cuff"),
                           B(-2.1, 10.5, -2.9, 4.2, 1.5, 1, "a_toe", id="toe")]),
    ])
    lleg = P("left_leg", pivot=(1.9, 12, 0), base=True, boxes=[B(-2, 0, -2, 4, 12, 4, None, uv=(0, 16), emit=False, mirror=True)], kids=[
        P("greave", boxes=[B(-2.3, 4.25, -2.7, 4.6, 2.5, 1, None, share="knee"),
                           B(-2.3, 8.25, -2.3, 4.6, 1.5, 4.6, None, share="cuff"),
                           B(-2.1, 10.5, -2.9, 4.2, 1.5, 1, None, share="toe")]),
    ])
    return [head, body, rarm, larm, rleg, lleg]


def army_paint(name):
    q = ARMY[name]
    hunter, rifle, lancer = name == "fairy_hunter", name == "royal_rifleman", name == "royal_lancer"
    plate, trim, cloth, lining = q["plate"], q["trim"], q["cloth"], q["lining"]
    leather, skin, hair = q["leather"], q["skin"], q["hair"]
    gold = GOLD if not hunter else trim
    mail = shade(q["under"], 1.5)
    s = 4

    def head(t, b):
        fs = t.box(b, skin, 1, over={"top": hair, "back": hair})
        fr = fs["front"]
        if hunter:  # under a closed visor: a shadowed jaw
            t.at(fr, 0, 0, 32, 32, shade(skin, .7), 2)
            return
        t.cel(fr, skin, "front", 1, shadow=.12)
        t.at(fr, 0, 12, 32, 3, hair, 2)  # fringe under the helm
        for x in range(0, 32, 3):
            t.at(fr, x, 15, 2, 1 + (x % 2), hair)
        t.at(fr, 0, 12, 3, 10, hair, 2)  # side locks
        t.at(fr, 29, 12, 3, 10, hair, 2)
        brow = shade(hair, .8)
        if lancer:  # a stern slant
            t.at(fr, 6, 15, 3, 1, brow)
            t.at(fr, 9, 16, 4, 1, brow)
            t.at(fr, 19, 16, 4, 1, brow)
            t.at(fr, 23, 15, 3, 1, brow)
        else:
            t.at(fr, 6, 16, 6, 1, brow)
            t.at(fr, 20, 16, 6, 1, brow)
        if rifle:  # squinting down a sight: one eye half closed
            eye(t, fr, 7, 18, 5, 3, q["iris"])
            t.at(fr, 20, 19, 6, 1, INK)
        else:
            eye(t, fr, 7, 18, 5, 3, q["iris"], look=1)
            eye(t, fr, 20, 18, 5, 3, q["iris"], look=-1)
        nose = shade(skin, .78)
        t.at(fr, 16, 19, 1, 5, nose)
        t.at(fr, 14, 24, 4, 1, nose)
        t.dot(fr, 14, 23, shade(skin, .65))
        t.dot(fr, 17, 23, shade(skin, .65))
        t.at(fr, 4, 22, 3, 2, mix(skin, (230, 120, 110), .25))  # cheeks
        t.at(fr, 25, 22, 3, 2, mix(skin, (230, 120, 110), .25))
        if lancer:  # a trimmed moustache
            t.at(fr, 11, 25, 10, 1, hair)
            t.at(fr, 10, 26, 3, 1, hair)
            t.at(fr, 19, 26, 3, 1, hair)
        t.at(fr, 13, 27, 6, 1, shade(skin, .55))
        t.at(fr, 14, 28, 4, 1, shade(skin, .88))
        if name == "royal_soldier":  # stubble
            for i in range(26):
                t.dot(fr, 8 + t.rng.randrange(16), 28 + t.rng.randrange(4), shade(skin, .82))
        for side in ("right", "left"):
            f = fs[side]
            t.cel(f, hair, side, 2)
            ex = 18 if side == "right" else 10
            t.at(f, ex, 16, 5, 8, skin)  # ear
            t.at(f, ex + 1, 18, 3, 4, shade(skin, .8))
            fx = 26 if side == "right" else 0  # the face's edge shows skin
            t.at(f, fx, 18, 6, 14, skin)
        t.cel(fs["back"], hair, "back", 3)
        t.at(fs["back"], 0, 26, 32, 6, shade(skin, .85))

    def dome(t, b):
        if rifle:  # a leather field cap
            fs = t.box(b, leather, 2)
            for kind, f in fs.items():
                for x in range(1, f[2] - 1, 3):
                    t.dot(f, x, 2, shade(leather, .7))
                t.at(f, 0, f[3] - 4, f[2], 4, shade(leather, .78))
            t.at(fs["top"], 17, 0, 2, 36, shade(leather, .8))
            return
        fs = t.box(b, plate, 1)
        band = trim if not lancer else GOLD
        for kind in ("front", "back", "left", "right"):
            f = fs[kind]
            t.at(f, 0, f[3] - 4, f[2], 3, band)
            t.at(f, 0, f[3] - 4, f[2], 1, shade(band, 1.2))
            for x in range(3, f[2] - 2, 6):
                t.dot(f, x, f[3] - 3, shade(band, .55))
            t.at(f, f[2] // 2 - 1, 0, 2, f[3] - 4, shade(plate, 1.18))  # the ridge
            t.at(f, f[2] // 2 + 1, 0, 1, f[3] - 4, shade(plate, .75))
        t.at(fs["top"], 17, 0, 2, 36, shade(plate, 1.2))
        t.at(fs["top"], 19, 0, 1, 36, shade(plate, .75))
        fr = fs["front"]
        if hunter:
            broken_wing(t, fr, 18, 6, 4, trim)
        else:
            kingdom_crest(t, fr, 18, 6.5, 3.5, GOLD)

    def dometop(t, b):
        fs = t.box(b, plate if not rifle else leather, 1)
        t.disc(fs["top"], 14, 14, 3, gold if not rifle else shade(leather, .8))
        t.dot(fs["top"], 13, 13, GOLD_LT)

    def cheek(t, b):
        fs = t.box(b, plate, 1)
        for kind in ("right", "left", "front"):
            f = fs[kind]
            t.at(f, 0, f[3] - 2, f[2], 2, trim)
            t.rivets(f, [(2, 3), (f[2] - 4, 3)] if f[2] > 8 else [(1, 3)], plate)

    def nose(t, b):
        fs = t.box(b, plate, 0)
        t.at(fs["front"], 1, 0, 1, 11, shade(plate, 1.3))
        t.at(fs["front"], 0, 9, 4, 2, trim)

    def visor(t, b):
        fs = t.box(b, plate, 1)
        fr = fs["front"]
        t.at(fr, 0, 3, 35, 3, INK)  # the eye slit, lit red from inside
        t.at(fr, 3, 4, 12, 1, (255, 70, 50))
        t.at(fr, 20, 4, 12, 1, (255, 70, 50))
        t.at(fr, 6, 4, 6, 1, (255, 170, 120))
        t.at(fr, 23, 4, 6, 1, (255, 170, 120))
        t.at(fr, 17, 6, 1, 12, shade(plate, 1.35))  # centre ridge
        for row in (10, 13):
            for x in range(9, 27, 3):
                if abs(x - 17) > 1:
                    t.at(fr, x, row, 1, 2, INK)
        t.at(fr, 0, 16, 35, 2, trim)
        t.rivets(fr, [(2, 8), (31, 8)], plate)

    def brim(t, b):
        fs = t.box(b, shade(leather, .85), 1)
        f = fs["top"]
        for x in range(2, f[2] - 1, 3):
            t.dot(f, x, f[3] - 2, shade(leather, .6))

    def goggles(t, b):
        fs = t.box(b, shade(leather, .7), 1)
        fr = fs["front"]
        for cx in (9, 25):
            t.disc(fr, cx, 3.5, 4.6, GOLD_DK)
            t.disc(fr, cx, 3.5, 3.4, (90, 200, 200))
            t.disc(fr, cx - 1, 2.5, 1.3, (210, 255, 250))

    def plume(t, b):
        c = q["plume"]
        fs = t.box(b, c, 0)
        for kind, f in fs.items():
            for x in range(f[2]):
                for y in range(f[3]):
                    k = .85 if (x + (y // 3)) % 3 == 0 else 1.08 if x % 4 == 1 else 1
                    t.dot(f, x, y, shade(c, k * (1.1 if kind == "top" else 1)))
            t.ink(f, c, "b")

    def horn(t, b, tip=False):
        c = q.get("horn", (34, 30, 36))
        fs = t.box(b, c, 0)
        for kind, f in fs.items():
            for y in range(0, f[3], 3):
                t.at(f, 0, y, f[2], 1, shade(c, 1.5))
            if tip:
                t.at(f, 0, 0, f[2], f[3] // 2, trim)
            t.at(f, 1, 0, 1, f[3], shade(c, 2.2))

    def body(t, b):
        fs = t.box(b, q["under"], 2)
        for kind in ("front", "back", "right", "left"):
            t.chain(fs[kind], mail)
            t.ink(fs[kind], q["under"])
        if rifle:  # a buttoned field shirt instead of mail
            for kind in ("front", "back", "right", "left"):
                t.cel(fs[kind], cloth, kind, 2)
            t.at(fs["front"], 15, 0, 2, 48, shade(cloth, .7))
            for y in range(4, 46, 6):
                t.at(fs["front"], 13, y, 2, 2, GOLD)

    def gorget(t, b):
        fs = t.box(b, plate, 1)
        for kind in ("front", "right", "left", "back"):
            f = fs[kind]
            t.at(f, 0, f[3] - 2, f[2], 2, trim)
            t.at(f, 0, 1, f[2], 1, shade(plate, 1.25))
        if rifle:
            for kind, f in fs.items():
                t.cel(f, q["lining"], kind, 3)  # a red scarf
            t.at(fs["front"], 20, 0, 5, 7, shade(q["lining"], .8))

    def breast(t, b):
        fs = t.box(b, plate if not rifle else leather, 1)
        fr = fs["front"]
        w, h = fr[2], fr[3]
        if rifle:  # a leather jerkin with a bandolier of lacrima cartridges
            for y in (8, 19):
                for x in range(1, w - 1, 2):
                    t.dot(fr, x, y, shade(leather, .65))
            for i in range(w + 4):
                x, y = i, int(i * .85) - 2
                t.at(fr, x - 2, y, 4, 4, shade(leather, .55))
                if i % 5 == 2:
                    t.at(fr, x - 1, y, 2, 3, (110, 236, 236))
                    t.dot(fr, x - 1, y, WHITE)
            for side in ("right", "left"):
                t.chain(fs[side], mail)
            return
        t.at(fr, 0, 0, w, 2, trim)
        t.at(fr, 0, 0, 2, h, trim)
        t.at(fr, w - 2, 0, 2, h, trim)
        t.at(fr, 0, h - 2, w, 2, trim)
        t.at(fr, w // 2, 2, 1, h - 4, shade(plate, 1.3))  # the keel
        t.at(fr, w // 2 + 1, 2, 1, h - 4, shade(plate, .7))
        for y in (h - 9, h - 5):  # lames over the belly
            t.at(fr, 2, y, w - 4, 1, shade(plate, .62))
            t.at(fr, 2, y + 1, w - 4, 1, shade(plate, 1.2))
        t.at(fr, 3, 3, 4, 12, shade(plate, 1.15))  # a highlight on the lit side
        if hunter:
            broken_wing(t, fr, w // 2, 10, 6, trim)
        elif lancer:
            for k in range(7):  # a blue chevron under the crest
                t.at(fr, 6 + k, 14 + k // 2, 2, 2, q["cloth"])
                t.at(fr, w - 8 - k, 14 + k // 2, 2, 2, q["cloth"])
            kingdom_crest(t, fr, w // 2 + .5, 8, 4.5, GOLD)
        else:
            kingdom_crest(t, fr, w // 2 + .5, 10, 5.5, GOLD)
        t.rivets(fr, [(4, 3), (w - 6, 3), (4, h - 13), (w - 6, h - 13)], plate)

    def backplate(t, b):
        fs = t.box(b, plate if not rifle else leather, 1)
        bk = fs["back"]
        t.at(bk, 0, 0, bk[2], 2, trim)
        t.at(bk, 0, bk[3] - 2, bk[2], 2, trim)
        t.at(bk, bk[2] // 2, 2, 1, bk[3] - 4, shade(plate, 1.3))

    def belt(t, b):
        fs = t.box(b, shade(leather, .9), 1)
        for kind in ("front", "back", "right", "left"):
            f = fs[kind]
            for x in range(2, f[2] - 1, 5):
                t.at(f, x, 2, 2, 2, gold)
            t.at(f, 0, 0, f[2], 1, shade(leather, 1.2))

    def buckle(t, b):
        fs = t.box(b, gold, 0)
        fr = fs["front"]
        t.at(fr, 2, 2, 4, 4, shade(leather, .7))
        t.at(fr, 3, 3, 2, 2, GOLD_LT)

    def pouch(t, b):
        fs = t.box(b, leather, 1)
        fr = fs["front"]
        t.at(fr, 0, 0, 8, 4, shade(leather, .78))
        t.at(fr, 3, 3, 2, 2, gold)
        for x in range(1, 7, 2):
            t.dot(fr, x, 7, shade(leather, .6))

    def tabard(t, b):
        c = cloth if not rifle else leather
        fs = t.box(b, c, 2)
        fr = fs["front"]
        w, h = fr[2], fr[3]
        t.weave(fr, c)
        t.at(fr, 0, 0, w, 2, trim)
        t.at(fr, 0, 0, 1, h, trim)
        t.at(fr, w - 1, 0, 1, h, trim)
        if hunter:
            broken_wing(t, fr, w // 2, 9, 4, (30, 28, 36))
        elif lancer:
            for k in range(5):
                t.at(fr, 4 + k, 5 + k, 2, 2, WHITE)
                t.at(fr, w - 6 - k, 5 + k, 2, 2, WHITE)
        elif not rifle:
            kingdom_crest(t, fr, w // 2 + .5, 10, 4, GOLD)
        for x in range(0, w, 2):  # a fringe
            t.hole(fr, x, h - 1)
            t.dot(fr, x + 1, h - 2, trim)
        t.weave(fs["back"], c)

    def collar(t, b):
        fs = t.box(b, shade(cloth, .8), 1)
        for kind in ("front", "back"):
            f = fs[kind]
            t.at(f, 0, f[3] - 1, f[2], 1, trim)
        fr = fs["front"]
        t.disc(fr, 3, 3, 2.5, gold)
        t.disc(fr, fr[2] - 4, 3, 2.5, gold)

    def cape(t, b):
        fs = t.box(b, cloth, 2, over={"front": lining})
        bk = fs["back"]  # seen from behind
        w, h = bk[2], bk[3]
        for x in range(4, w, 8):  # folds
            t.at(bk, x, 4, 2, h - 4, shade(cloth, .82))
            t.at(bk, x + 2, 4, 1, h - 4, shade(cloth, 1.12))
        t.at(bk, 0, 0, 2, h, trim)
        t.at(bk, w - 2, 0, 2, h, trim)
        t.at(bk, 0, h - 4, w, 2, trim)
        if hunter:
            broken_wing(t, bk, w // 2, 18, 9, (34, 30, 38))
            for x in range(0, w):  # tattered
                cut = int(3 + 3 * abs(((x * 7) % 11) - 5) / 5)
                t.hole(bk, x, h - cut, 1, cut)
                t.hole(fs["front"], w - 1 - x, h - cut, 1, cut)
        else:
            kingdom_crest(t, bk, w // 2 + .5, 20, 9, GOLD if not rifle else shade(GOLD, .85))
            for x in range(0, w, 3):
                t.hole(bk, x, h - 1)
                t.hole(fs["front"], w - 1 - x, h - 1)
        t.weave(fs["front"], lining)

    def pauldron(t, b, lower=False):
        fs = t.box(b, plate if not rifle else leather, 1)
        for kind in ("front", "back", "left", "right"):
            f = fs[kind]
            t.at(f, 0, f[3] - 2, f[2], 2, trim)
            if not lower:
                t.at(f, 0, 1, f[2], 1, shade(plate, 1.3))
        tp = fs["top"]
        if not lower:
            t.at(tp, 0, 0, tp[2], 2, trim)
            t.at(tp, 0, tp[3] - 2, tp[2], 2, trim)
            t.at(tp, 0, 0, 2, tp[3], trim)
            t.rivets(tp, [(4, 4), (4, tp[3] - 6), (tp[2] - 6, tp[3] // 2)], plate)
            if hunter:
                for k in range(3):  # spikes painted as ridges
                    t.at(tp, 6 + k * 4, 8, 2, tp[3] - 16, shade(trim, .9))

    def vambrace(t, b):
        fs = t.box(b, plate if not (rifle or hunter) else shade(leather, 1.15), 1)
        for kind in ("front", "back", "left", "right"):
            f = fs[kind]
            for y in (2, f[3] - 4):
                t.at(f, 0, y, f[2], 2, shade(leather, .75))
                t.at(f, f[2] // 2, y, 2, 2, gold)
            t.at(f, 0, 0, f[2], 1, shade(plate, 1.3))

    def arm(t, b):
        sleeve = cloth if rifle else mail
        fs = t.box(b, sleeve, 2, over={"bottom": shade(leather, .8)})
        for kind in ("front", "back", "left", "right"):
            f = fs[kind]
            if not rifle:
                t.chain(f, mail, 0, 0, f[2], 30)
            t.at(f, 0, 41, f[2], 7, shade(leather, .8))  # gloves
            t.at(f, 0, 41, f[2], 1, shade(leather, 1.1))
            t.ink(f, sleeve)

    def leg(t, b):
        tr = q["trousers"]
        fs = t.box(b, tr, 2, over={"bottom": shade(leather, .6)})
        for kind in ("front", "back", "left", "right"):
            f = fs[kind]
            t.at(f, 7, 0, 1, 33, shade(tr, .78))  # seam
            t.at(f, 0, 33, f[2], 15, leather)  # boots
            t.at(f, 0, 33, f[2], 1, shade(leather, 1.25))
            t.at(f, 0, 45, f[2], 3, shade(leather, .55))  # sole
            if kind == "front":
                for y in range(35, 44, 3):  # laces
                    t.at(f, 5, y, 6, 1, shade(leather, .6))
            t.ink(f, tr)

    def knee(t, b):
        fs = t.box(b, plate if not rifle else shade(leather, 1.1), 1)
        fr = fs["front"]
        t.disc(fr, fr[2] / 2, fr[3] / 2, 3, shade(plate, 1.25))
        t.dot(fr, fr[2] // 2, fr[3] // 2, gold)
        t.at(fr, 0, fr[3] - 2, fr[2], 2, trim)

    def cuff(t, b):
        fs = t.box(b, shade(leather, 1.1), 1)
        for kind in ("front", "back", "left", "right"):
            f = fs[kind]
            t.at(f, 0, 0, f[2], 1, shade(leather, 1.35))
            t.at(f, 0, f[3] - 1, f[2], 1, shade(leather, .6))

    def toe(t, b):
        fs = t.box(b, leather, 1)
        t.at(fs["front"], 1, 0, 15, 2, shade(leather, 1.3))
        t.at(fs["top"], 0, 0, 16, 4, shade(leather, 1.15))

    return {"a_head": head, "a_dome": dome, "a_dometop": dometop, "a_cheek": cheek, "a_nose": nose, "a_visor": visor,
            "a_brim": brim, "a_goggles": goggles, "a_plume": plume, "a_plume_tall": plume, "a_plume_tail": plume,
            "a_horn": horn, "a_horntip": lambda t, b: horn(t, b, True), "a_body": body, "a_gorget": gorget,
            "a_breast": breast, "a_backplate": backplate, "a_belt": belt, "a_buckle": buckle, "a_pouch": pouch,
            "a_tabard": tabard, "a_collar": collar, "a_cape": cape, "a_pauldron": pauldron,
            "a_pauldron2": lambda t, b: pauldron(t, b, True), "a_vambrace": vambrace, "a_arm": arm, "a_leg": leg,
            "a_knee": knee, "a_cuff": cuff, "a_toe": toe}


# ================================================================ Drained Husk

def husk_parts():
    crystal = lambda name, pivot, rot, w, h, k: P(name, pivot=pivot, rot=rot, boxes=[B(-w / 2, -h, -w / 2, w, h, w, k)])
    head = P("head", base=True, boxes=[B(-4, -8, -4, 8, 8, 8, "h_head", uv=(0, 0), emit=False)], kids=[
        P("hood", boxes=[B(-4.5, -8.6, -4.6, 9, 8.2, 9.1, "h_hood"), B(-2, -8, 4.3, 4, 4, 1.5, "h_hoodtail")]),
        P("jaw", pivot=(0, -1.5, -1), rot=(0.25, 0, 0), boxes=[B(-2.5, 0, -3.2, 5, 1.5, 3.5, "h_jaw")]),
        crystal("crystal_a", (-2, -8.4, -1), (-0.2, 0, -0.35), 2.2, 4.5, "h_crystal"),
        crystal("crystal_b", (1.5, -8.4, 0.5), (0.15, 0, 0.45), 1.5, 3, "h_crystal"),
        crystal("crystal_c", (0, -8.4, 2.5), (0.5, 0, 0.1), 1.2, 2.5, "h_crystal"),
    ])
    body = P("body", base=True, boxes=[B(-4, 0, -2, 8, 12, 4, "h_body", uv=(16, 16), emit=False)], kids=[
        P("cloak", pivot=(0, 0, 2.2), rot=(0.08, 0, 0), boxes=[B(-4.6, -0.5, 0, 9.2, 15, 0.6, "h_cloak")]),
        P("sash", boxes=[B(-4.3, 7.5, -2.35, 8.6, 1.5, 4.7, "h_sash")]),
        crystal("crystal_a", (-1.5, 3, 2.6), (1.1, 0, -0.3), 3, 6, "h_crystal"),
        crystal("crystal_b", (1.8, 6, 2.6), (1.3, 0, 0.5), 2, 4, "h_crystal"),
        crystal("crystal_c", (-2.6, 7.5, 2.4), (1.4, 0, -0.7), 1.5, 3, "h_crystal"),
        crystal("crystal_d", (2.4, 1.2, 2.4), (0.9, 0, 0.8), 1.4, 3.5, "h_crystal"),
    ])
    rarm = P("right_arm", pivot=(-5, 2, 0), base=True, boxes=[B(-3, -2, -2, 4, 12, 4, "h_arm", uv=(40, 16), emit=False)], kids=[
        P("wrap", boxes=[B(-3.25, 6, -2.25, 4.5, 2.5, 4.5, "h_wrap", id="wrap")]),
        crystal("crystal_a", (-2.4, -2, 0), (0, 0, -0.6), 2, 4.5, "h_crystal"),
        crystal("crystal_b", (-2.6, 0.5, -1), (-0.3, 0, -1.1), 1.3, 2.5, "h_crystal"),
    ])
    larm = P("left_arm", pivot=(5, 2, 0), base=True, boxes=[B(-1, -2, -2, 4, 12, 4, None, uv=(40, 16), emit=False, mirror=True)], kids=[P("wrap", boxes=[B(-1.25, 6, -2.25, 4.5, 2.5, 4.5, None, share="wrap")])])
    rleg = P("right_leg", pivot=(-1.9, 12, 0), base=True, boxes=[B(-2, 0, -2, 4, 12, 4, "h_leg", uv=(0, 16), emit=False)])
    lleg = P("left_leg", pivot=(1.9, 12, 0), base=True, boxes=[B(-2, 0, -2, 4, 12, 4, None, uv=(0, 16), emit=False, mirror=True)])
    return [head, body, rarm, larm, rleg, lleg]


def husk_paint():
    ash, rag, dead, bone = (126, 120, 116), (86, 78, 70), (82, 112, 118), (196, 188, 170)

    def head(t, b):
        fs = t.box(b, ash, 3)
        fr = fs["front"]
        t.cel(fr, ash, "front", 3, shadow=.1)
        for ex in (6, 19):  # sunken sockets with a faint teal ember deep inside
            t.at(fr, ex - 1, 13, 9, 7, shade(ash, .55))
            t.at(fr, ex, 14, 7, 5, (16, 14, 18))
            t.at(fr, ex + 3, 15, 2, 2, (80, 190, 200))
            t.dot(fr, ex + 3, 15, (190, 255, 255))
        t.at(fr, 15, 20, 2, 4, shade(ash, .5))  # a collapsed nose
        for k in range(10):  # cracks
            t.dot(fr, 25 - k // 2, 2 + k, (62, 58, 56))
            t.dot(fr, 4 + k // 3, 22 + k // 2, (62, 58, 56))
        for x in range(9, 23, 2):  # teeth
            t.at(fr, x, 26, 1, 2, bone)
        t.at(fr, 8, 25, 16, 1, (30, 26, 28))

    def hood(t, b):
        fs = t.box(b, rag, 3)
        fr = fs["front"]
        w, h = fr[2], fr[3]
        t.hole(fr, 4, 6, w - 8, h - 6)  # the face opening
        for x in range(4, w - 4):
            t.dot(fr, x, 5, shade(rag, .55))
        t.at(fr, 3, 6, 1, h - 6, shade(rag, .55))
        t.at(fr, w - 4, 6, 1, h - 6, shade(rag, .55))
        for kind in ("right", "left", "back"):
            f = fs[kind]
            t.weave(f, rag, .84)
            for x in range(0, f[2], 3):
                t.hole(f, x, f[3] - 1 - (x % 2))
            for _ in range(4):
                t.at(f, t.rng.randrange(4, f[2] - 6), t.rng.randrange(4, f[3] - 6), 3, 2, shade(rag, 1.25))  # patches
        t.hole(fs["bottom"], 0, 0, fs["bottom"][2], fs["bottom"][3])

    def hoodtail(t, b):
        fs = t.box(b, rag, 3)
        for f in fs.values():
            t.weave(f, rag, .84)

    def jaw(t, b):
        fs = t.box(b, ash, 2)
        for x in range(2, 19, 2):
            t.at(fs["front"], x, 0, 1, 2, bone)

    def crystal(t, b):
        fs = t.box(b, dead, 4)
        for kind, f in fs.items():
            t.at(f, 1, 0, max(1, f[2] // 4), f[3], shade(dead, 1.35))
            for k in range(0, f[3] - 2, 4):  # dead, grey cracks
                t.line(f, f[2] - 2, k, f[2] // 2, k + 3, shade(dead, .6))
        t.dot(fs["top"], 1, 1, (150, 220, 220))

    def body(t, b):
        fs = t.box(b, rag, 3)
        fr = fs["front"]
        t.hole(fr, 0, 0, 0, 0)
        t.at(fr, 6, 6, 20, 22, ash)  # a torn shirt showing ribs
        for y in range(8, 26, 4):
            t.at(fr, 8, y, 7, 2, shade(ash, 1.25))
            t.at(fr, 17, y, 7, 2, shade(ash, 1.25))
            t.at(fr, 8, y + 2, 7, 1, shade(ash, .6))
            t.at(fr, 17, y + 2, 7, 1, shade(ash, .6))
        t.at(fr, 15, 6, 2, 22, shade(ash, .7))
        for x in range(6, 26):  # ragged edge of the tear
            t.dot(fr, x, 5 + (x * 5) % 3, shade(rag, .6))
            t.dot(fr, x, 28 + (x * 7) % 3, shade(rag, .6))
        for kind in ("back", "right", "left"):
            t.weave(fs[kind], rag, .84)
        for x in range(0, 32, 3):
            t.hole(fr, x, 47)
            t.hole(fs["back"], x + 1, 47)

    def cloak(t, b):
        c = shade(rag, .8)
        fs = t.box(b, c, 3)
        for kind in ("back", "front"):
            f = fs[kind]
            w, h = f[2], f[3]
            for x in range(3, w, 7):
                t.at(f, x, 2, 2, h - 2, shade(c, .8))
            for x in range(w):  # long tatters
                cut = int(4 + 10 * abs(((x * 13) % 17) - 8) / 8)
                t.hole(f, x, h - cut, 1, cut)
            for _ in range(5):  # moth holes
                t.hole(f, t.rng.randrange(2, w - 3), t.rng.randrange(6, h - 16), 2, 2)

    def sash(t, b):
        fs = t.box(b, (60, 54, 50), 2)
        t.at(fs["front"], 14, 0, 6, 6, (96, 120, 126))  # a dead lacrima set in the clasp

    def arm(t, b):
        fs = t.box(b, ash, 3, over={"bottom": shade(ash, .7)})
        for kind in ("front", "back", "right", "left"):
            f = fs[kind]
            t.at(f, 0, 0, f[2], 14, rag, 3)  # sleeve stump
            for x in range(0, f[2], 2):
                t.at(f, x, 14, 1, 2 + (x % 3), rag)
            t.at(f, 0, 42, f[2], 6, shade(ash, .8))
            for x in range(1, f[2], 4):  # long fingers
                t.at(f, x, 44, 1, 4, shade(ash, .55))

    def wrap(t, b):
        fs = t.box(b, (176, 166, 140), 2)
        for kind in ("front", "back", "right", "left"):
            f = fs[kind]
            for y in range(0, f[3], 3):
                t.line(f, 0, y, f[2], y + 2, (130, 120, 100))

    def leg(t, b):
        fs = t.box(b, shade(rag, .85), 3, over={"bottom": shade(ash, .6)})
        for kind in ("front", "back", "right", "left"):
            f = fs[kind]
            t.at(f, 0, 36, f[2], 12, ash, 3)  # bare shins and feet
            for x in range(0, f[2], 2):
                t.at(f, x, 34, 1, 2 + (x % 3), shade(rag, .85))

    return {"h_head": head, "h_hood": hood, "h_hoodtail": hoodtail, "h_jaw": jaw, "h_crystal": crystal,
            "h_body": body, "h_cloak": cloak, "h_sash": sash, "h_arm": arm, "h_wrap": wrap, "h_leg": leg}


# ================================================================ Legion

def legion_parts():
    def wing(side, name, pivot, bone, length, depth, tip_len, tip_depth, ids):
        s = 1 if side == "l" else -1
        x0 = 0 if s > 0 else -length
        tx0 = 0 if s > 0 else -tip_len
        a, bb, c, d, e = (f"{ids}_{k}" for k in "abcde")
        sh = lambda k: dict(share=k) if s < 0 else dict(id=k)
        return P(f"{name}_{side}", pivot=(s * pivot[0], pivot[1], pivot[2]), boxes=[
            B(x0, -bone / 2, -bone / 2, length, bone, bone, "l_bone", **sh(a)),
            B(x0, -0.25, 0, length, 0.5, depth, "l_membrane", **sh(bb)),
        ], kids=[P("tip", pivot=(s * length, 0, 0), boxes=[
            B(tx0, -bone / 2.6, -bone / 2.6, tip_len, bone / 1.3, bone / 1.3, "l_bone", **sh(c)),
            B(tx0, -0.25, 0, tip_len, 0.5, tip_depth, "l_membrane_tip", **sh(d)),
            B(tx0 + (tip_len - 1 if s > 0 else 0), -0.6, -1.4, 1, 1.2, 1.2, "l_claw", **sh(e)),
        ])])

    def horn(side):
        s = 1 if side == "l" else -1
        sh = lambda k: dict(share=k) if s < 0 else dict(id=k)
        return P(f"horn_{side}", pivot=(s * 3.2, -4.2, -2.5), rot=(-0.95, 0, s * 0.3),
                 boxes=[B(-1.2, -5, -1.2, 2.4, 5, 2.4, "l_horn", **sh("horn_a"))],
                 kids=[P("tip", pivot=(0, -5, 0), rot=(-0.55, 0, s * 0.15),
                         boxes=[B(-0.85, -5, -0.85, 1.7, 5, 1.7, "l_horn", **sh("horn_b"))],
                         kids=[P("point", pivot=(0, -5, 0), rot=(-0.5, 0, 0),
                                 boxes=[B(-0.5, -3, -0.5, 1, 3, 1, "l_horntip", **sh("horn_c"))])])])

    def leg(i, x, z):
        sh = lambda k: dict(share=k) if i % 2 else dict(id=k)
        return P(f"leg{i}", pivot=(x, 13, z), boxes=[
            B(-2.25, -1, -2.75, 4.5, 7, 5.5, "l_thigh", **sh("thigh")),
            B(-1.6, 5.5, -1.6, 3.2, 4.75, 3.2, "l_shin", **sh("shin")),
            B(-2.2, 10, -3.2, 4.4, 1, 5, "l_paw", **sh("paw")),
            B(-2, 10.25, -4, 4, 0.75, 0.8, "l_claws", **sh("claws")),
        ])

    head = P("head", pivot=(0, 0, -8.5), rot=(0.55, 0, 0), boxes=[
        B(-5, -4.25, -8, 10, 5, 9, "l_skull"),
        B(-3.75, -3, -13.5, 7.5, 4, 5.5, "l_snout"),
        B(-3.5, 0.75, -12.5, 7, 2, 8, "l_jaw"),
        B(-5.6, -4.9, -7.5, 3.2, 1.3, 3.5, "l_brow", id="brow"),
        B(2.4, -4.9, -7.5, 3.2, 1.3, 3.5, None, share="brow"),
        B(-5.75, -3.6, -7, 1.2, 3, 3, "l_eye", id="eye"),
        B(4.55, -3.6, -7, 1.2, 3, 3, None, share="eye"),
        B(-1.5, -4.6, -6, 3, 0.75, 7, "l_crestline"),
        B(-4.6, -1, -1.5, 1, 2.5, 2.5, "l_cheekfin", id="fin"),
        B(3.6, -1, -1.5, 1, 2.5, 2.5, None, share="fin"),
    ], kids=[horn("l"), horn("r")])
    neck = P("neck", pivot=(0, -2, -11), rot=(-0.5, 0, 0), boxes=[B(-3.75, -3.75, -9.5, 7.5, 7.5, 10, "l_neck")],
             kids=[head])
    tail = P("tail1", pivot=(0, -2, 9.5), rot=(-0.12, 0, 0), boxes=[B(-3, -2.5, -0.5, 6, 5, 9.5, "l_tail1")], kids=[
        P("tail2", pivot=(0, 0, 8.75), boxes=[B(-2, -1.75, 0, 4, 3.5, 9, "l_tail2")], kids=[
            P("tail3", pivot=(0, 0, 8.75), boxes=[B(-1.1, -1.1, 0, 2.2, 2.2, 9, "l_tail3"),
                                                  B(-0.55, -0.55, 8.75, 1.1, 1.1, 7, "l_tail4"),
                                                  B(-2.5, -0.25, 13, 5, 0.5, 4, "l_tailfin")])])])
    body = P("body", pivot=(0, 9, 0), boxes=[
        B(-6, -5, -12, 12, 10, 13, "l_chest"),
        B(-5.5, -4.5, 0.5, 11, 9, 10, "l_haunch"),
        B(-1, -6, -10, 2, 1.25, 19, "l_ridge"),
        B(-5, 4.5, -11, 10, 1, 19, "l_belly"),
    ], kids=[neck, tail,
             P("saddle", boxes=[B(-4.5, -6.75, -7, 9, 2, 8, "l_saddle"), B(-1.5, -8, -7.5, 3, 1.75, 1.5, "l_pommel"),
                                B(-6.5, -5, -4.5, 13, 7, 3, "l_saddlecloth")]),
             wing("l", "wing", (5.75, -4.25, -7), 2, 13, 10, 11, 8, "wa"),
             wing("r", "wing", (5.75, -4.25, -7), 2, 13, 10, 11, 8, "wa"),
             wing("l", "back", (5.25, -4, 1.5), 1.5, 9, 7, 8, 6, "wb"),
             wing("r", "back", (5.25, -4, 1.5), 1.5, 9, 7, 8, 6, "wb")])
    legs = [leg(0, -4, -7), leg(1, 4, -7), leg(2, -3.75, 6.5), leg(3, 3.75, 6.5)]
    return [body] + legs


def legion_paint(tamed, white=False):
    coat, sheen, belly = (62, 68, 92), (104, 114, 146), (108, 108, 126)
    membrane, horn = (116, 96, 140), (24, 22, 28)
    if white:  # the rarer, smaller White Legion: a pale coat, grey horns, a rose membrane
        coat, sheen, belly = (218, 220, 230), (248, 250, 255), (196, 196, 210)
        membrane, horn = (226, 188, 204), (70, 66, 80)
    red, blue = (176, 40, 44), (44, 74, 150)

    def hide(t, b, over_bottom=True, spots=True):
        fs = t.box(b, coat, 2, over={"bottom": belly} if over_bottom else None)
        for kind in ("top", "right", "left"):  # the smooth coat's sheen
            f = fs[kind]
            t.at(f, 0, 1, f[2], max(1, f[3] // 6), shade(sheen, 1.0 if kind == "top" else .9))
        return fs

    def chest(t, b):
        fs = hide(t, b)
        for side in ("right", "left"):
            f = fs[side]
            for k in range(3):  # shoulder plates of thicker hide
                t.at(f, 6 + k * 14, 8, 10, 2, shade(coat, .7))
        if tamed:
            for side in ("right", "left"):
                f = fs[side]
                t.at(f, 18, 0, 4, f[3], red)
                t.at(f, 18, 0, 4, 2, GOLD)
            t.at(fs["top"], 0, 18, 48, 4, red)
            t.at(fs["bottom"], 0, 18, 40, 4, red)

    def haunch(t, b):
        fs = hide(t, b)
        for side in ("right", "left"):
            f = fs[side]
            t.disc(f, f[2] / 2, f[3] / 2, 10, shade(coat, 1.12), ry=9)
            t.disc(f, f[2] / 2, f[3] / 2 + 2, 8, coat, ry=6)

    def ridge(t, b):
        fs = t.box(b, horn, 0)
        for kind in ("right", "left", "top"):
            f = fs[kind]
            for x in range(0, f[2], 6):  # small dorsal spines
                t.at(f, x, 0, 3, f[3], shade(horn, 2.4))

    def belly_(t, b):
        fs = t.box(b, belly, 1)
        for y in range(0, fs["bottom"][3], 5):
            t.at(fs["bottom"], 0, y, fs["bottom"][2], 1, shade(belly, .75))

    def neck(t, b):
        fs = hide(t, b)
        bt = fs["bottom"]
        for y in range(2, bt[3], 5):
            t.at(bt, 2, y, bt[2] - 4, 1, shade(belly, .75))
        if tamed:
            for kind in ("front", "right", "left", "top", "bottom"):
                t.at(fs[kind], 0, 4 if kind in ("top", "bottom") else 0, fs[kind][2], 3, red)

    def skull(t, b):
        fs = hide(t, b)
        tp = fs["top"]
        t.at(tp, 0, 0, tp[2], 3, shade(coat, .8))
        for side in ("right", "left"):  # angular cheek lines
            f = fs[side]
            fx = f[2] - 1 if side == "right" else 0
            t.line(f, 4, f[3] - 3, f[2] - 6, 4, shade(coat, .72))
        if tamed:  # a bridle
            for side in ("right", "left"):
                f = fs[side]
                t.at(f, 8, 0, 3, f[3], red)
                t.disc(f, 9.5, f[3] / 2, 2.2, GOLD)

    def snout(t, b):
        fs = hide(t, b)
        fr = fs["front"]
        t.at(fr, 6, 4, 4, 3, INK)  # nostrils
        t.at(fr, 20, 4, 4, 3, INK)
        t.at(fr, 0, fr[3] - 2, fr[2], 2, shade(coat, .7))
        tp = fs["top"]
        t.at(tp, tp[2] // 2 - 1, 0, 2, tp[3], shade(sheen, 1.1))
        if tamed:
            for kind in ("front", "right", "left", "top"):
                t.at(fs[kind], 0, 8 if kind != "top" else 6, fs[kind][2], 3, red)

    def jaw(t, b):
        fs = hide(t, b)
        for kind in ("front", "right", "left"):
            f = fs[kind]
            for x in range(1, f[2] - 1, 3):  # a row of teeth along the lip
                t.at(f, x, 0, 2, 2, (238, 230, 214))

    def brow(t, b):
        fs = t.box(b, shade(coat, .8), 1)
        t.at(fs["top"], 0, 0, fs["top"][2], 2, shade(sheen, 1.1))

    def eye_(t, b):
        fs = t.box(b, coat, 0)
        for side in ("right", "left", "front", "top", "bottom", "back"):
            f = fs[side]
            if side in ("right", "left"):
                t.disc(f, f[2] / 2, f[3] / 2, 6, (226, 214, 150))  # a pale lid ring
                t.disc(f, f[2] / 2, f[3] / 2, 5, (12, 10, 16))  # round, beady and black
                t.disc(f, f[2] / 2 - 2, f[3] / 2 - 2, 1.6, WHITE)
                t.dot(f, int(f[2] / 2 + 2), int(f[3] / 2 + 2), (120, 120, 150))

    def crestline(t, b):
        fs = t.box(b, horn, 0)
        tp = fs["top"]
        for y in range(0, tp[3], 4):
            t.at(tp, 2, y, tp[2] - 4, 2, shade(horn, 2.4))

    def cheekfin(t, b):
        fs = t.box(b, membrane, 1)
        for kind in ("right", "left"):
            for x in range(0, fs[kind][2], 3):
                t.at(fs[kind], x, 0, 1, fs[kind][3], shade(membrane, .7))

    def horn_(t, b, point=False):
        fs = t.box(b, horn, 0)
        for kind in ("front", "back", "right", "left"):
            f = fs[kind]
            for y in range(1, f[3], 3):  # growth rings
                t.at(f, 0, y, f[2], 1, shade(horn, 2.0))
            t.at(f, 1, 0, 1, f[3], (110, 106, 124))  # gloss
        if point:
            for f in fs.values():
                t.at(f, 0, 0, f[2], f[3] // 3, (64, 60, 70))

    def bone(t, b):
        fs = t.box(b, shade(coat, 1.05), 1)
        for kind in ("top", "front"):
            t.at(fs[kind], 0, 0, fs[kind][2], 1, sheen)

    def membrane_(t, b, tip=False):
        fs = t.box(b, membrane, 0)
        for kind in ("top", "bottom"):
            f = fs[kind]
            w, h = f[2], f[3]
            t.at(f, 0, h - 2 if kind == "top" else 0, w, 2, coat)  # leading edge, by the bone
            for x in range(3, w, 9):  # finger bones fanning back
                t.line(f, x, h - 1 if kind == "top" else 0, x + 3, 0 if kind == "top" else h - 1, shade(coat, 1.1), 2)
            for x in range(w):  # a scalloped trailing edge
                cut = int(1 + 3 * abs(((x % 9) - 4.5) / 4.5))
                if kind == "top":
                    t.hole(f, x, 0, 1, cut)
                else:
                    t.hole(f, x, h - cut, 1, cut)
            t.weave(f, membrane, .9)
        for kind in ("front", "right", "left"):
            t.at(fs[kind], 0, 0, fs[kind][2], fs[kind][3], shade(membrane, .7))
        t.hole(fs["back"], 0, 0, fs["back"][2], fs["back"][3])

    def claw(t, b):
        t.box(b, (236, 228, 210), 0)

    def thigh(t, b):
        fs = hide(t, b, over_bottom=False)
        for kind in ("front", "right", "left"):
            f = fs[kind]
            t.at(f, 0, 0, f[2], 4, shade(sheen, .95))

    def shin(t, b):
        fs = hide(t, b, over_bottom=False)
        for kind in ("front", "back", "right", "left"):
            f = fs[kind]
            for y in range(4, f[3], 5):
                t.at(f, 0, y, f[2], 1, shade(coat, .7))

    def paw(t, b):
        fs = t.box(b, shade(coat, .85), 1)
        for x in range(1, fs["top"][2], 5):
            t.at(fs["top"], x, 0, 1, fs["top"][3], shade(coat, .6))

    def claws(t, b):
        fs = t.box(b, (236, 228, 210), 0)
        for kind in ("front", "top"):
            f = fs[kind]
            for x in range(3, f[2], 4):
                t.hole(f, x, 0, 1, f[3])

    def tail(t, b):
        hide(t, b)

    def tailfin(t, b):
        fs = t.box(b, membrane, 0)
        for kind in ("top", "bottom"):
            f = fs[kind]
            for x in range(0, f[2], 3):
                t.line(f, f[2] // 2, f[3] - 1, x, 0, shade(membrane, .7))
            t.hole(f, 0, 0, 2, 3)
            t.hole(f, f[2] - 2, 0, 2, 3)

    def saddle(t, b):
        fs = t.box(b, (112, 64, 36), 1)
        tp = fs["top"]
        t.at(tp, 0, 0, tp[2], 2, GOLD)
        t.at(tp, 0, tp[3] - 2, tp[2], 2, GOLD)
        for x in range(3, tp[2] - 2, 4):
            t.dot(tp, x, tp[3] // 2, shade((112, 64, 36), .6))

    def pommel(t, b):
        fs = t.box(b, GOLD, 0)
        t.at(fs["top"], 2, 1, 2, 2, GOLD_LT)

    def saddlecloth(t, b):
        fs = t.box(b, blue, 2)
        for kind in ("right", "left"):
            f = fs[kind]
        for kind in ("front", "back"):
            f = fs[kind]
            t.at(f, 0, f[3] - 3, f[2], 2, GOLD)
            for x in range(0, f[2], 3):
                t.hole(f, x, f[3] - 1)
        for kind in ("right", "left"):  # the cloth hangs on the flanks: the crest on each side
            f = fs[kind]
            t.at(f, 0, f[3] - 3, f[2], 2, GOLD)
        fr = fs["front"]
        kingdom_crest(t, fs["back"], fs["back"][2] / 2, 12, 6, GOLD)
        kingdom_crest(t, fr, fr[2] / 2, 12, 6, GOLD)

    return {"l_chest": chest, "l_haunch": haunch, "l_ridge": ridge, "l_belly": belly_, "l_neck": neck,
            "l_skull": skull, "l_snout": snout, "l_jaw": jaw, "l_brow": brow, "l_eye": eye_, "l_crestline": crestline,
            "l_cheekfin": cheekfin, "l_horn": horn_, "l_horntip": lambda t, b: horn_(t, b, True), "l_bone": bone,
            "l_membrane": membrane_, "l_membrane_tip": lambda t, b: membrane_(t, b, True), "l_claw": claw,
            "l_thigh": thigh, "l_shin": shin, "l_paw": paw, "l_claws": claws, "l_tail1": tail, "l_tail2": tail,
            "l_tail3": tail, "l_tail4": tail, "l_tailfin": tailfin, "l_saddle": saddle, "l_pommel": pommel,
            "l_saddlecloth": saddlecloth}


# ================================================================ Exceed

def exceed_parts():
    sh = lambda side, k: dict(share=k) if side < 0 else dict(id=k)
    head = P("head", pivot=(0, 14, 0), boxes=[
        B(-4, -7, -3.5, 8, 7, 7, "e_head"),
        B(-1.5, -2.25, -4.1, 3, 1.75, 0.6, "e_muzzle"),
        B(-1.25, -8, -1.5, 2.5, 1, 3, "e_tuft"),
    ], kids=[
        P("ear_l", pivot=(2.6, -7, -0.5), rot=(0, 0, 0.22), boxes=[B(-1.5, -1.25, -0.6, 3, 1.25, 1.2, "e_ear", id="ear"),
                                                                    B(-1, -2.25, -0.5, 2, 1, 1, "e_eartip", id="eartip"),
                                                                    B(-0.5, -3, -0.4, 1, 0.75, 0.8, "e_eartop", id="eartop")]),
        P("ear_r", pivot=(-2.6, -7, -0.5), rot=(0, 0, -0.22), boxes=[B(-1.5, -1.25, -0.6, 3, 1.25, 1.2, None, share="ear"),
                                                                     B(-1, -2.25, -0.5, 2, 1, 1, None, share="eartip"),
                                                                     B(-0.5, -3, -0.4, 1, 0.75, 0.8, None, share="eartop")]),
        P("hat", pivot=(0, -7, -0.5), rot=(-0.12, 0, 0), boxes=[B(-2.25, -2.5, -2.5, 4.5, 2.5, 5, "e_hat"),
                                                                B(-2.25, -0.5, -4.5, 4.5, 0.5, 2, "e_hatbrim")]),
    ])
    body = P("body", pivot=(0, 20, 0), boxes=[B(-3, -6, -2, 6, 6, 4, "e_body")], kids=[
        P("coat", boxes=[B(-3.3, -6.2, -2.3, 6.6, 4.4, 4.6, "e_coat"), B(-3.5, -2.2, -2.45, 7, 2.6, 4.9, "e_skirt"),
                         B(-3.4, -2.6, -2.4, 6.8, 0.75, 4.8, "e_belt")]),
        P("apron", boxes=[B(-2.6, -1.9, -2.75, 2.4, 3.6, 0.35, "e_apron", id="apron"),
                          B(0.2, -1.9, -2.75, 2.4, 3.6, 0.35, None, share="apron")]),
        P("scarf", boxes=[B(-2.9, -6.9, -2.5, 5.8, 1.1, 5, "e_scarf"),
                          B(0.6, -6, -2.75, 1.4, 3, 0.4, "e_scarftail")]),
        P("satchel", boxes=[B(3.1, -3.2, -1.2, 1.2, 2, 2.4, "e_satchel"), B(-3.5, -6.3, -2.45, 7, 0.4, 0.3, "e_strap"),
                            B(-3.5, -6.3, 2.15, 7, 0.4, 0.3, "e_strap")]),
    ])
    limbs = []
    for side, x, name in ((1, 1.5, "leg_l"), (-1, -1.5, "leg_r")):
        limbs.append(P(name, pivot=(x, 20, 0), boxes=[B(-1, 0, -1, 2, 4, 2, "e_leg", **sh(side, "leg")),
                                                      B(-1.25, 2.75, -1.75, 2.5, 1.25, 2.9, "e_boot", **sh(side, "boot"))]))
    for side, x, name in ((1, 3, "arm_l"), (-1, -3, "arm_r")):
        bx = 0 if side > 0 else -2
        limbs.append(P(name, pivot=(x, 14.5, 0), boxes=[B(bx, 0, -1, 2, 4, 2, "e_arm", **sh(side, "arm")),
                                                        B(bx - 0.2, 0, -1.2, 2.4, 2, 2.4, "e_sleeve", **sh(side, "sleeve"))]))
    tail = P("tail", pivot=(0, 19, 2), rot=(0.7, 0, 0), boxes=[B(-0.6, -0.6, 0, 1.2, 1.2, 4, "e_tail")], kids=[
        P("tip", pivot=(0, 0, 4), rot=(-0.5, 0, 0), boxes=[B(-0.5, -0.5, 0, 1, 1, 3.5, "e_tail"),
                                                          B(-0.75, -0.75, 3, 1.5, 1.5, 1.5, "e_tailtip")])])
    wings = [P("wing_l", pivot=(1, 15.5, 2.2), rot=(0, -0.6, 0), boxes=[B(0, -3.5, 0, 7, 6, 0.5, "e_wing", id="wing")]),
             P("wing_r", pivot=(-1, 15.5, 2.2), rot=(0, 0.6, 0), boxes=[B(-7, -3.5, 0, 7, 6, 0.5, None, share="wing")])]
    return [body, head] + limbs + [tail] + wings


COATS = [  # fur, light fur, markings, outfit
    dict(fur=(244, 240, 232), light=(255, 252, 248), mark=(214, 206, 196), iris=(70, 150, 90), outfit="satchel"),
    dict(fur=(52, 50, 60), light=(238, 232, 224), mark=(36, 34, 42), iris=(210, 170, 50), outfit="guard"),
    dict(fur=(232, 152, 72), light=(252, 226, 186), mark=(196, 108, 44), iris=(80, 120, 200), outfit="dress"),
]
OUTFITS = {  # coat, skirt, trim
    "satchel": ((94, 150, 92), (94, 150, 92), (232, 214, 160)),
    "guard": ((52, 84, 168), (60, 96, 70), (226, 182, 72)),
    "dress": ((176, 120, 196), (176, 120, 196), (255, 240, 248)),
}


def exceed_paint(i):
    q = COATS[i]
    fur, light, mark = q["fur"], q["light"], q["mark"]
    coat, skirt, trim = OUTFITS[q["outfit"]]
    pink = (240, 150, 166)

    def head(t, b):
        fs = t.box(b, fur, 2)
        for f in fs.values():
            t.fur(f, fur, 30)
        fr = fs["front"]  # 64 x 56
        t.cel(fr, fur, "front", 2, shadow=.1)
        t.disc(fr, 32, 44, 22, light, ry=13)  # a pale face mask
        if i == 2:  # tabby stripes on the forehead
            for x in (22, 32, 42):
                t.at(fr, x - 1, 0, 3, 10 - abs(x - 32) // 4, mark)
        for cx in (17, 47):  # big round eyes
            t.disc(fr, cx, 28, 9, INK, ry=10)
            t.disc(fr, cx, 28.5, 7.6, (250, 250, 246), ry=8.6)
            t.disc(fr, cx + (2 if cx < 32 else -2), 29, 6, q["iris"], ry=7.2)
            t.disc(fr, cx + (2 if cx < 32 else -2), 30, 3.6, shade(q["iris"], .3), ry=5)
            t.disc(fr, cx + (2 if cx < 32 else -2), 33, 4, shade(q["iris"], 1.35), ry=1.5)
            t.disc(fr, cx - 1, 25, 2.4, WHITE)
            t.disc(fr, cx + 3, 32, 1.2, WHITE)
            t.at(fr, cx - 9, 17, 18, 2, INK)  # lash line
            t.at(fr, cx - 6, 14, 10, 1, shade(fur, .6) if i != 1 else (90, 88, 100))  # brow
        for side in (-1, 1):  # whiskers
            for k in range(3):
                x0 = 32 + side * 16
                t.line(fr, x0, 42 + k * 3, x0 + side * 14, 39 + k * 5, shade(light, .55))
        for side in ("right", "left"):  # cheek fluff
            f = fs[side]
            fx = f[2] - 14 if side == "right" else 14
            t.disc(f, fx, f[3] * .8, 9, light, ry=7)
            for k in range(3):
                x = fx + (k - 1) * 6
                t.at(f, int(x), int(f[3] * .8 + 6), 3, 3, light)
        bk = fs["back"]  # the back of the head: fur swirling into a crown, a pale nape
        t.at(bk, 0, 0, 64, 56, fur, 2)
        t.fur(bk, fur, 80)
        for k in range(5):
            t.line(bk, 32, 10, 8 + k * 12, 0, shade(fur, .84 if i != 1 else 1.3))
        t.disc(bk, 32, 10, 3, shade(fur, .8 if i != 1 else 1.4))
        if i == 2:
            for y in (18, 28, 38):
                t.at(bk, 10, y, 44, 4, mark)
        t.disc(bk, 32, 58, 18, light if i != 1 else shade(fur, 1.25), ry=8)
        t.ink(bk, fur)

    def muzzle(t, b):
        fs = t.box(b, light, 1)
        fr = fs["front"]  # 24 x 14
        t.at(fr, 9, 1, 6, 1, pink)  # a small nose
        t.at(fr, 10, 2, 4, 1, pink)
        t.at(fr, 11, 3, 2, 1, shade(pink, .8))
        t.at(fr, 11, 4, 2, 3, shade(light, .6))
        t.line(fr, 12, 7, 8, 9, INK)  # a cat's mouth
        t.line(fr, 12, 7, 16, 9, INK)
        t.at(fr, 10, 10, 4, 2, (220, 100, 120))  # a tongue tip
        for x, y in ((4, 5), (6, 7), (4, 9), (19, 5), (17, 7), (19, 9)):
            t.dot(fr, x, y, shade(light, .6))

    def cheek(t, b):
        fs = t.box(b, light, 1)
        for f in fs.values():
            for x in range(0, f[2], 3):
                t.hole(f, x, f[3] - 1)

    def ear(t, b):
        fs = t.box(b, fur, 1)
        fr = fs["front"]
        t.at(fr, 4, 0, fr[2] - 8, fr[3], pink)
        t.at(fr, 7, 0, fr[2] - 14, fr[3], shade(pink, 1.1))

    def eartip(t, b):
        fs = t.box(b, fur, 1)
        t.at(fs["front"], 3, 0, fs["front"][2] - 6, fs["front"][3], pink)

    def tuft(t, b):
        fs = t.box(b, fur, 2)
        for kind in ("front", "back", "right", "left"):
            f = fs[kind]
            for x in range(0, f[2], 4):  # spiky fur
                t.hole(f, x, 0, 2, f[3] // 2)

    def eartop(t, b):
        fs = t.box(b, fur if i != 1 else mark, 1)
        if i == 2:
            for f in fs.values():
                t.at(f, 0, 0, f[2], f[3], mark)

    def hat(t, b):
        red = (196, 46, 44)
        fs = t.box(b, red, 1)
        for kind in ("front", "back", "right", "left"):
            f = fs[kind]
            t.at(f, 0, f[3] - 5, f[2], 4, (30, 30, 36))
        fr = fs["front"]  # the Extalian guard's badge (original): a crescent with two ears
        t.disc(fr, 18, 8, 6, GOLD)
        t.disc(fr, 21, 7, 5, red)
        t.at(fr, 12, 1, 2, 3, GOLD)
        t.at(fr, 16, 0, 2, 3, GOLD)

    def hatbrim(t, b):
        t.box(b, (30, 30, 36), 1)

    def body(t, b):
        fs = t.box(b, fur, 2)
        t.at(fs["front"], 12, 4, 24, 40, light)

    def coat_(t, b):
        fs = t.box(b, coat, 2)
        fr = fs["front"]
        w, h = fr[2], fr[3]
        if q["outfit"] == "guard":  # a buttoned army coat with gold piping
            t.at(fr, w // 2 - 1, 0, 2, h, trim)
            for y in range(6, h - 2, 8):
                t.disc(fr, w // 2 - 6, y, 1.6, trim)
                t.disc(fr, w // 2 + 6, y, 1.6, trim)
            t.at(fr, 0, 0, w, 3, shade(coat, .7))
            for kind in ("right", "left"):
                t.at(fs[kind], 0, 4, fs[kind][2], 3, trim)
        elif q["outfit"] == "satchel":  # a simple tunic with laced neck
            t.at(fr, w // 2 - 6, 0, 12, 10, light)
            for y in range(1, 10, 3):
                t.line(fr, w // 2 - 4, y, w // 2 + 4, y + 2, (150, 110, 60))
            t.weave(fr, coat)
        else:  # a dress with a white collar and a bow
            t.at(fr, 6, 0, w - 12, 6, trim)
            t.disc(fr, w // 2 - 4, 9, 3.5, (220, 80, 120))
            t.disc(fr, w // 2 + 4, 9, 3.5, (220, 80, 120))
            t.disc(fr, w // 2, 9, 2, shade((220, 80, 120), .7))
        for kind in ("back", "right", "left"):
            t.weave(fs[kind], coat)

    def skirt_(t, b):
        fs = t.box(b, skirt, 2)
        for kind in ("front", "back", "right", "left"):
            f = fs[kind]
            for x in range(3, f[2], 7):
                t.at(f, x, 0, 2, f[3], shade(skirt, .82))
            if q["outfit"] == "dress":
                t.at(f, 0, f[3] - 4, f[2], 3, trim)
                for x in range(0, f[2], 4):
                    t.hole(f, x, f[3] - 1, 2, 1)

    def belt(t, b):
        fs = t.box(b, (112, 74, 40), 1)
        t.at(fs["front"], 22, 0, 10, 6, GOLD)
        t.at(fs["front"], 25, 2, 4, 2, (112, 74, 40))

    def apron(t, b):
        fs = t.box(b, (238, 232, 216), 1)
        fr = fs["front"]
        t.at(fr, 0, 0, fr[2], 2, trim)
        t.disc(fr, fr[2] / 2, 12, 5, (52, 84, 168))  # the guard's crescent mark
        t.disc(fr, fr[2] / 2 + 2, 11, 4, (238, 232, 216))

    def scarf(t, b):
        c = (220, 70, 80) if q["outfit"] == "dress" else (230, 200, 90)
        fs = t.box(b, c, 2)
        for f in fs.values():
            for x in range(0, f[2], 6):
                t.at(f, x, 0, 3, f[3], shade(c, .85))

    def scarftail(t, b):
        c = (220, 70, 80) if q["outfit"] == "dress" else (230, 200, 90)
        fs = t.box(b, c, 2)
        for x in range(0, fs["front"][2], 2):
            t.hole(fs["front"], x, fs["front"][3] - 1)

    def satchel(t, b):
        c = (150, 102, 56)
        fs = t.box(b, c, 2)
        for kind in ("left", "front", "back"):
            f = fs[kind]
            t.at(f, 0, 0, f[2], f[3] // 2, shade(c, .8))
            t.disc(f, f[2] / 2, f[3] / 2, 2, GOLD)

    def strap(t, b):
        t.box(b, (120, 80, 44), 0)

    def leg(t, b):
        c = skirt if q["outfit"] == "guard" else fur
        fs = t.box(b, c, 2)

    def boot(t, b):
        c = (120, 78, 42) if q["outfit"] != "dress" else (170, 60, 90)
        fs = t.box(b, c, 1)
        t.at(fs["top"], 0, 0, fs["top"][2], 3, shade(c, 1.25))
        t.at(fs["front"], 0, fs["front"][3] - 2, fs["front"][2], 2, shade(c, .55))

    def arm(t, b):
        fs = t.box(b, fur, 2, over={"bottom": light})
        for kind in ("front", "back", "right", "left"):
            t.at(fs[kind], 0, fs[kind][3] - 6, fs[kind][2], 6, light)

    def sleeve(t, b):
        fs = t.box(b, coat, 2)
        for kind in ("front", "back", "right", "left"):
            t.at(fs[kind], 0, fs[kind][3] - 3, fs[kind][2], 2, trim)
        t.hole(fs["bottom"], 0, 0, fs["bottom"][2], fs["bottom"][3])

    def tail(t, b):
        fs = t.box(b, fur, 2)
        if i == 2:
            for f in fs.values():
                for y in range(0, f[3], 8):
                    t.at(f, 0, y, f[2], 3, mark)

    def tailtip(t, b):
        t.box(b, light if i != 1 else mark, 2)

    def wing(t, b):
        fs = t.box(b, (250, 250, 252), 1)
        for kind in ("front", "back"):
            f = fs[kind]
            w, h = f[2], f[3]
            root_left = kind == "front"
            for xx in range(w):  # the wing's outline: deep at the root, sweeping up to a point, feathered below
                k = xx / (w - 1) if root_left else 1 - xx / (w - 1)
                top = int(2 + 6 * k * k)
                bottom = int(h - 2 - (h - 14) * k ** 1.3)
                bottom -= 4 if (xx // 7) % 2 else 0
                t.hole(f, xx, 0, 1, top)
                t.hole(f, xx, bottom, 1, h - bottom)
                t.at(f, xx, top, 1, 3, (214, 222, 240))  # the leading edge
                for row in (bottom - 12, bottom - 24):  # feather rows
                    if row > top + 4:
                        t.at(f, xx, row, 1, 1, (204, 212, 230))
                t.at(f, xx, bottom - 1, 1, 1, (190, 198, 218))
        for kind in ("top", "bottom", "right", "left"):  # the shaped wing has no visible rim
            t.hole(fs[kind], 0, 0, fs[kind][2], fs[kind][3])

    return {"e_head": head, "e_muzzle": muzzle, "e_cheek": cheek, "e_ear": ear, "e_eartip": eartip, "e_tuft": tuft, "e_eartop": eartop, "e_hat": hat,
            "e_hatbrim": hatbrim, "e_body": body, "e_coat": coat_, "e_skirt": skirt_, "e_belt": belt, "e_apron": apron,
            "e_scarf": scarf, "e_scarftail": scarftail, "e_satchel": satchel, "e_strap": strap, "e_leg": leg,
            "e_boot": boot, "e_arm": arm, "e_sleeve": sleeve, "e_tail": tail, "e_tailtip": tailtip, "e_wing": wing}


# ================================================================ Lacrima Mite

def mite_parts():
    crystal = lambda n, pv, rot, w, h: P(n, pivot=pv, rot=rot, boxes=[B(-w / 2, -h, -w / 2, w, h, w, "m_crystal")])
    body = P("body", pivot=(0, 21, 0), boxes=[
        B(-3, -2, -4, 6, 3, 8, "m_body"),
        B(-3.4, -2.6, -3.6, 6.8, 1, 3.4, "m_plate"),
        B(-3.2, -2.5, -0.1, 6.4, 1, 3.4, "m_plate"),
        B(-2.5, -1.6, 3.8, 5, 2.4, 3, "m_abdomen"),
    ], kids=[crystal("crystal_a", (-0.5, -2.4, -1), (0.2, 0, -0.25), 2, 4.5),
             crystal("crystal_b", (1.6, -2.3, 1.2), (0.3, 0, 0.5), 1.4, 3.2),
             crystal("crystal_c", (-1.8, -2.2, 1.8), (-0.3, 0, -0.6), 1.2, 2.6),
             crystal("crystal_d", (0.6, -1.4, 4.4), (0.8, 0, 0.2), 1, 2.2)])
    head = P("head", pivot=(0, 21, -4), boxes=[
        B(-2, -1.5, -3, 4, 3, 3, "m_head"),
        B(-1.9, 0.6, -4.4, 1, 0.7, 1.8, "m_mandible", id="mand"),
        B(0.9, 0.6, -4.4, 1, 0.7, 1.8, None, share="mand"),
    ], kids=[P("antenna_l", pivot=(1, -1.4, -2.6), rot=(-0.5, -0.35, 0), boxes=[B(-0.25, -0.25, -4, 0.5, 0.5, 4, "m_antenna", id="ant")]),
             P("antenna_r", pivot=(-1, -1.4, -2.6), rot=(-0.5, 0.35, 0), boxes=[B(-0.25, -0.25, -4, 0.5, 0.5, 4, None, share="ant")])])
    legs = []
    for i in range(6):
        side = 1 if i < 3 else -1
        z = -2.5 + (i % 3) * 2.5
        x0 = 0 if side > 0 else -3
        kw = dict(id="leg_a") if i == 0 else dict(share="leg_a")
        kw2 = dict(id="leg_b") if i == 0 else dict(share="leg_b")
        legs.append(P(f"leg{i}", pivot=(side * 3, 21, z), rot=(0, 0, side * 0.6),
                      boxes=[B(x0, -0.5, -0.5, 3, 1, 1, "m_leg", **kw)],
                      kids=[P("lower", pivot=(side * 3, 0, 0), rot=(0, 0, side * 0.9),
                              boxes=[B(0 if side > 0 else -3, -0.4, -0.4, 3, 0.8, 0.8, "m_leg2", **kw2)])]))
    return [body, head] + legs


def mite_paint():
    shell, crystal = (58, 51, 70), (127, 232, 240)

    def body(t, b):
        fs = t.box(b, shade(shell, .85), 2)

    def plate(t, b):
        fs = t.box(b, shell, 2)
        tp = fs["top"]
        t.at(tp, 0, 0, tp[2], 3, (110, 92, 140))  # a violet sheen
        for x in range(4, tp[2], 8):
            t.at(tp, x, 3, 1, tp[3] - 3, shade(shell, .6))
        for kind in ("front", "right", "left", "back"):
            t.at(fs[kind], 0, 0, fs[kind][2], 2, (110, 92, 140))

    def abdomen(t, b):
        fs = t.box(b, shell, 2)
        for kind in ("top", "right", "left", "back"):
            f = fs[kind]
            for y in range(0, f[3], 5):
                t.at(f, 0, y, f[2], 1, shade(shell, .55))
            for y in range(2, f[3], 5):
                t.at(f, 0, y, f[2], 1, (110, 92, 140))
        t.disc(fs["back"], fs["back"][2] / 2, fs["back"][3] / 2, 3, (127, 232, 240))  # a glowing gland

    def head(t, b):
        fs = t.box(b, shade(shell, .92), 2)
        fr = fs["front"]  # 32 x 24
        for cx in (8, 24):  # clustered red eyes
            t.disc(fr, cx, 8, 4, (40, 8, 12))
            t.disc(fr, cx, 8, 3, (230, 50, 60))
            t.dot(fr, cx - 1, 6, (255, 190, 190))
            t.disc(fr, cx + (4 if cx > 16 else -4), 13, 1.6, (200, 40, 50))
        t.at(fr, 12, 16, 8, 2, shade(shell, .5))

    def mandible(t, b):
        fs = t.box(b, (196, 176, 150), 1)

    def antenna(t, b):
        t.box(b, shade(shell, .7), 0)

    def crystal_(t, b):
        fs = t.box(b, crystal, 3)
        for kind, f in fs.items():
            t.at(f, 1, 0, max(1, f[2] // 3), f[3], (220, 255, 255))
            t.at(f, f[2] - max(1, f[2] // 4), 0, max(1, f[2] // 4), f[3], shade(crystal, .65))
            t.at(f, 0, f[3] - 2, f[2], 2, shade(crystal, .55))

    def leg(t, b):
        fs = t.box(b, shade(shell, .9), 1)
        for kind in ("top", "front"):
            for x in range(0, fs[kind][2], 6):
                t.at(fs[kind], x, 0, 2, fs[kind][3], (110, 92, 140))

    return {"m_body": body, "m_plate": plate, "m_abdomen": abdomen, "m_head": head, "m_mandible": mandible,
            "m_antenna": antenna, "m_crystal": crystal_, "m_leg": leg, "m_leg2": leg}


# ================================================================ Skyfin Ray

def ray_parts():
    body = P("body", pivot=(0, 18, 0), boxes=[
        B(-6, -1, -6, 12, 2, 12, "r_body"),
        B(-4.5, -0.75, -8.5, 9, 1.5, 2.5, "r_bevel"),
        B(-4.5, -0.75, 6, 9, 1.5, 2.5, "r_bevel"),
        B(-1, -1.75, -5, 2, 0.75, 10, "r_ridge"),
        B(-3.75, -1.6, -6.5, 1.6, 0.75, 1.6, "r_eye", id="eye"),
        B(2.15, -1.6, -6.5, 1.6, 0.75, 1.6, None, share="eye"),
        B(-4.25, -0.5, -12, 2.25, 1, 3.75, "r_lobe", id="lobe"),
        B(2, -0.5, -12, 2.25, 1, 3.75, None, share="lobe"),
    ])
    wings = []
    for side in (1, -1):
        n = "l" if side > 0 else "r"
        sh = lambda k: dict(share=k) if side < 0 else dict(id=k)
        x0 = 0 if side > 0 else -9
        tx0 = 0 if side > 0 else -7
        wings.append(P(f"wing_{n}", pivot=(side * 6, 18, 0), boxes=[
            B(x0, -0.5, -5, 9, 1, 10, "r_wing", **sh("wing")),
        ], kids=[P("tip", pivot=(side * 9, 0, 0), boxes=[
            B(tx0, -0.5, -3.5, 7, 1, 7, "r_tip", **sh("tip")),
        ])]))
    tail = P("tail", pivot=(0, 18, 8), boxes=[B(-0.75, -0.6, 0, 1.5, 1.2, 8, "r_tail"),
                                              B(-0.25, -2, 1, 0.5, 1.4, 3.5, "r_dorsal")],
             kids=[P("tail2", pivot=(0, 0, 8), boxes=[B(-0.4, -0.4, 0, 0.8, 0.8, 9, "r_tail2"),
                                                      B(-0.7, -0.7, 8.5, 1.4, 1.4, 1.6, "r_barb")])])
    return [body] + wings + [tail]


def ray_paint():
    sky, under, edge = (108, 143, 184), (240, 232, 214), (58, 82, 120)

    def spots(t, f, n=10, r=1.8):
        for _ in range(n):
            t.disc(f, t.rng.uniform(3, f[2] - 3), t.rng.uniform(3, f[3] - 3), r, under)

    def body(t, b):
        fs = t.box(b, sky, 2, over={"bottom": under})
        tp = fs["top"]
        for x in range(0, tp[2], 6):  # radial bands from the centre
            t.line(tp, tp[2] // 2, tp[3] // 2, x, 0, shade(sky, .9))
            t.line(tp, tp[2] // 2, tp[3] // 2, x, tp[3] - 1, shade(sky, .9))
        spots(t, tp, 14)
        t.at(tp, 6, 18, 4, 3, (30, 40, 60))  # spiracles behind the eyes
        t.at(tp, 38, 18, 4, 3, (30, 40, 60))
        bt = fs["bottom"]
        for k in range(5):  # gill slits on the underside
            t.at(bt, 12, 10 + k * 4, 6, 1, shade(under, .65))
            t.at(bt, 30, 10 + k * 4, 6, 1, shade(under, .65))
        t.at(bt, 20, 6, 8, 2, shade(under, .55))  # the mouth

    def bevel(t, b):
        fs = t.box(b, sky, 2, over={"bottom": under})
        spots(t, fs["top"], 3, 1.4)

    def ridge(t, b):
        fs = t.box(b, edge, 1)
        for y in range(0, fs["top"][3], 4):
            t.at(fs["top"], 0, y, fs["top"][2], 2, shade(sky, 1.1))

    def eye_(t, b):
        fs = t.box(b, (20, 24, 34), 0)
        t.disc(fs["top"], 3, 3, 1.4, (240, 230, 160))
        t.dot(fs["top"], 2, 2, WHITE)
        t.dot(fs["front"], 2, 0, WHITE)

    def lobe(t, b):
        fs = t.box(b, edge, 1, over={"bottom": under})
        t.at(fs["top"], 0, 0, fs["top"][2], 2, shade(sky, 1.1))

    def wing(t, b, tip=False):
        fs = t.box(b, sky, 2, over={"bottom": under})
        tp = fs["top"]
        w, h = tp[2], tp[3]
        t.at(tp, 0, 0, w, 2, edge)
        t.at(tp, 0, h - 2, w, 2, edge)
        for y in range(4, h - 3, 5):
            t.at(tp, 0, y, w, 1, shade(sky, .88))  # cartilage rays
        spots(t, tp, 6 if not tip else 4, 1.6)
        for kind in ("front", "back", "right", "left"):
            t.at(fs[kind], 0, 0, fs[kind][2], fs[kind][3], edge)
        # a manta's wing: the trailing edge sweeps forward toward the tip (texture right is outboard, top is aft)
        sweep = .95 if tip else .35
        for kind in ("top", "bottom"):
            f = fs[kind]
            w, h = f[2], f[3]
            for xx in range(w):
                cut = int(h * sweep * xx / w)
                if cut:
                    t.hole(f, xx, 0, 1, cut)
                    t.at(f, xx, cut, 1, 2, edge)
        t.hole(fs["back"], 0, 0, fs["back"][2], fs["back"][3])
        if tip:
            t.hole(fs["left"], 0, 0, fs["left"][2], fs["left"][3])

    def trail(t, b):
        fs = t.box(b, edge, 1)
        for kind in ("top", "bottom"):
            f = fs[kind]
            for x in range(0, f[2], 4):
                t.hole(f, x, f[3] - 2, 2, 2)

    def tail(t, b):
        fs = t.box(b, edge, 1)
        for kind in ("top", "right", "left"):
            f = fs[kind]
            for y in range(0, f[3], 6):
                t.at(f, 0, y, f[2], 2, under)

    def dorsal(t, b):
        fs = t.box(b, edge, 1)
        for kind in ("right", "left"):
            f = fs[kind]
            for x in range(0, f[2], 3):
                t.at(f, x, 0, 1, f[3], shade(sky, 1.1))

    def barb(t, b):
        t.box(b, (236, 228, 214), 1)

    return {"r_body": body, "r_bevel": bevel, "r_ridge": ridge, "r_eye": eye_, "r_lobe": lobe, "r_wing": wing,
            "r_trail": trail, "r_tip": lambda t, b: wing(t, b, True), "r_tipend": trail, "r_tail": tail,
            "r_dorsal": dorsal, "r_tail2": tail, "r_barb": barb}


# ================================================================ writing

def paint_all(parts, tw, th, scale, painters, seed, path):
    from meshkit import all_boxes
    t = Tex(tw, th, scale, seed)
    for b in all_boxes(parts):
        if b.share is None and b.paint is not None:
            painters[b.paint](t, b)
    t.save(path)


MODELS = {  # method name: (parts builder, humanoid, scale, doc)
    "army": (army_parts, True, 4, "The Royal Army: helm, plate, cape, pauldrons and the rank pieces (plumes, horns, visor, cap)."),
    "husk": (husk_parts, True, 4, "A Drained Husk: hood, tattered cloak, a slack jaw and dead crystals."),
    "legion": (legion_parts, False, 4, "A Legion: horned head, jointed wings, whip tail; the tamed one saddled."),
    "exceed": (exceed_parts, False, 8, "An Exstallian citizen: big head, round eyes, clothes in three outfits."),
    "mite": (mite_parts, False, 8, "A Lacrima Mite: plated bug with crystals through its back."),
    "ray": (ray_parts, False, 4, "A Skyfin Ray: flat diamond body, jointed wings, a barbed whip tail."),
}


# ---------------------------------------------------------------- gear, eggs, lang

def put(img, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16:
        img.putpixel((x, y), c + (255,))


def outline(img):
    src = img.copy()
    for y in range(16):
        for x in range(16):
            if src.getpixel((x, y))[3]:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < 16 and 0 <= ny < 16 and src.getpixel((nx, ny))[3] and src.getpixel((nx, ny))[:3] != INK:
                    img.putpixel((x, y), INK + (255,))
                    break


def lance():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for i in range(0, 12):
        put(img, i, 15 - i, (120, 90, 60) if i < 4 else (200, 204, 214))
    for i in range(12, 16):
        put(img, i, 15 - i, (236, 238, 244))
    put(img, 13, 3, (200, 204, 214))
    put(img, 12, 2, (200, 204, 214))
    for x, y in ((8, 5), (9, 5), (8, 4), (7, 6), (9, 6), (10, 6)):  # pennant
        put(img, x, y, (47, 79, 143))
    put(img, 8, 6, (224, 176, 64))
    outline(img)
    return img


def rifle():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for i in range(1, 15):  # barrel
        put(img, i, 15 - i, (90, 92, 100) if i > 6 else (130, 92, 56))
        if i < 7:
            put(img, i + 1, 15 - i, (110, 76, 46))  # stock is wider
    for x, y in ((6, 8), (7, 8)):  # lacrima chamber
        put(img, x, y, (127, 232, 240))
    put(img, 4, 12, (180, 140, 70))  # trigger guard
    outline(img)
    return img


# ---------------------------------------------------------------- 3D weapons for the army's hands
# Item models with real geometry: each weapon is built upright through its grip at (3.5, 3.5), then every element is
# turned -45 degrees about the grip, so it lies on the diagonal like a sword sprite and the vanilla handheld poses fit.

SWATCH = {"wood": (128, 88, 52), "wood_dk": (92, 62, 38), "steel": (196, 202, 214), "steel_dk": (112, 116, 128),
          "gold": (226, 182, 72), "leather": (86, 56, 36), "blue": (47, 79, 143), "crystal": (110, 230, 236),
          "white": (238, 240, 246), "ink": (30, 26, 34)}


def swatch_texture():
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    for i, c in enumerate(SWATCH.values()):
        x0, y0 = (i % 8) * 4, (i // 8) * 4
        for y in range(4):
            for x in range(4):
                k = 1.12 if y == 0 else .86 if y == 3 else 1.0
                img.putpixel((x0 + x, y0 + y), tuple(max(0, min(255, int(v * k))) for v in c) + (255,))
    return img


def element(frm, to, colour):
    i = list(SWATCH).index(colour)
    u, v = (i % 8) * 2, (i // 8) * 2
    face = {"uv": [u + .25, v + .25, u + 1.75, v + 1.75], "texture": "#0"}
    return {"from": frm, "to": to, "rotation": {"angle": -45, "axis": "z", "origin": [3.5, 3.5, 8]},
            "faces": {d: dict(face) for d in ("north", "east", "south", "west", "up", "down")}}


LANCE = [([3, -8, 7.5], [4, 22, 8.5], "wood"), ([2.75, -0.5, 7.25], [4.25, 5, 8.75], "leather"),
         ([2.75, -9, 7.25], [4.25, -8, 8.75], "gold"), ([1.5, 5, 6], [5.5, 7, 10], "steel"),
         ([2, 7, 6.5], [5, 8, 9.5], "steel_dk"), ([2.6, 14, 7.4], [4.4, 15, 8.6], "gold"),
         ([2.75, 21, 7.25], [4.25, 23, 8.75], "steel_dk"), ([2.5, 23, 7.75], [4.5, 29, 8.25], "steel"),
         ([3.1, 29, 7.85], [3.9, 31.5, 8.15], "white"), ([4, 15, 7.95], [8.5, 19, 8.05], "blue"),
         ([8.5, 16, 7.95], [10, 18, 8.05], "blue"), ([3.95, 18.5, 7.9], [8.55, 19.05, 8.1], "gold")]
RIFLE = [([2.5, -6, 7], [4.5, 2, 9], "wood"), ([2.4, -6.5, 6.9], [4.6, -6, 9.1], "steel_dk"),
         ([2.75, 2, 7.25], [4.25, 4, 8.75], "wood_dk"), ([2.6, 4, 7.1], [4.4, 10, 8.9], "steel_dk"),
         ([4.4, 5.5, 7.4], [5.4, 8.5, 8.6], "crystal"), ([1.6, 5.5, 7.4], [2.6, 8.5, 8.6], "crystal"),
         ([4.4, 3, 7.75], [5.4, 5, 8.25], "gold"), ([2.75, 10, 7.25], [4.25, 16, 8.75], "wood"),
         ([2.7, 13, 7.2], [4.3, 13.5, 8.8], "gold"), ([3.1, 16, 7.6], [3.9, 24, 8.4], "steel"),
         ([2.9, 23.5, 7.4], [4.1, 25, 8.6], "steel_dk"), ([3, 11, 8.9], [4, 13, 9.6], "crystal")]
DISPLAY = {
    "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4, 0.5], "scale": [0.85, 0.85, 0.85]},
    "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4, 0.5], "scale": [0.85, 0.85, 0.85]},
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 3.2, 1.13], "scale": [0.68, 0.68, 0.68]},
    "gui": {"rotation": [0, 0, 0], "translation": [-1.3, -1.3, 0], "scale": [0.5, 0.5, 0.5]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.4, 0.4, 0.4]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [0.5, 0.5, 0.5]},
}


# A rifle is aimed along the arm, not held up like a blade: turn its third-person pose a quarter turn.
RIFLE_DISPLAY = dict(DISPLAY, thirdperson_righthand={"rotation": [0, -90, -35], "translation": [0, 3, 1], "scale": [0.85, 0.85, 0.85]},
                     thirdperson_lefthand={"rotation": [0, 90, 35], "translation": [0, 3, 1], "scale": [0.85, 0.85, 0.85]})


def weapon_model(item, elements):
    return {"gui_light": "front", "textures": {"0": f"{NS}:item/edolas_weapon_parts", "particle": f"{NS}:item/{item}"},
            "elements": [element(*e) for e in elements],
            "display": RIFLE_DISPLAY if item == "royal_rifle" else DISPLAY}


EGGS = ["royal_lancer", "royal_rifleman", "legion", "exceed_citizen", "lacrima_mite", "skyfin_ray", "drained_husk"]
NAMES = {
    "entity.arcaneguilds.royal_lancer": "Royal Lancer",
    "entity.arcaneguilds.royal_rifleman": "Royal Rifleman",
    "entity.arcaneguilds.legion": "Legion",
    "entity.arcaneguilds.exceed_citizen": "Exstallian Citizen",
    "entity.arcaneguilds.lacrima_mite": "Lacrima Mite",
    "entity.arcaneguilds.skyfin_ray": "Skyfin Ray",
    "entity.arcaneguilds.drained_husk": "Drained Husk",
    "item.arcaneguilds.royal_lance": "Royal Lance",
    "item.arcaneguilds.royal_rifle": "Royal Rifle",
}


def main():
    methods, written = [], 0
    built = {}
    for name, (make, humanoid, scale, doc) in MODELS.items():
        parts = make()
        tw, th = pack(parts, reserve=(64, 32) if humanoid else None)
        built[name] = (parts, tw, th, scale)
        methods.append(java_method(name, parts, tw, th, humanoid, doc + f" Texture {tw}x{th} units, painted at {scale}x."))
    JAVA.write_text(java_file("com.arcaneguilds.world.edolas.mobs.client", "EdolasMobMeshes", methods,
                              "tools/art/edolas/make_mobs.py"))
    parts, tw, th, s = built["army"]
    for i, name in enumerate(ARMY):
        paint_all(parts, tw, th, s, army_paint(name), 100 + i, ENTITY / f"{name}.png")
        written += 1
    parts, tw, th, s = built["husk"]
    paint_all(parts, tw, th, s, husk_paint(), 41, ENTITY / "drained_husk.png")
    parts, tw, th, s = built["legion"]
    for white in (False, True):
        for tamed in (False, True):
            name = "legion" + ("_white" if white else "") + ("_tamed" if tamed else "")
            paint_all(parts, tw, th, s, legion_paint(tamed, white), 7, ENTITY / f"{name}.png")
            written += 1
    parts, tw, th, s = built["exceed"]
    for i in range(len(COATS)):
        paint_all(parts, tw, th, s, exceed_paint(i), 20 + i, ENTITY / f"exceed_{i}.png")
    parts, tw, th, s = built["mite"]
    paint_all(parts, tw, th, s, mite_paint(), 31, ENTITY / "lacrima_mite.png")
    parts, tw, th, s = built["ray"]
    paint_all(parts, tw, th, s, ray_paint(), 51, ENTITY / "skyfin_ray.png")
    written += 1 + len(COATS) + 2
    lance().save(ASSETS / "textures/item/royal_lance.png")
    rifle().save(ASSETS / "textures/item/royal_rifle.png")
    swatch_texture().save(ASSETS / "textures/item/edolas_weapon_parts.png")
    for item, elements in (("royal_lance", LANCE), ("royal_rifle", RIFLE)):
        (ASSETS / f"models/item/{item}.json").write_text(json.dumps(weapon_model(item, elements), indent=2) + "\n")
    for egg in EGGS:
        (ASSETS / f"models/item/{egg}_spawn_egg.json").write_text(json.dumps(
            {"parent": "minecraft:item/template_spawn_egg"}, indent=2) + "\n")
    lang_path = ASSETS / "lang/en_us.json"
    lang = json.loads(lang_path.read_text())
    lang.update(NAMES)
    for egg in EGGS:
        lang[f"item.{NS}.{egg}_spawn_egg"] = lang[f"entity.{NS}.{egg}"] + " Spawn Egg"
    lang_path.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")
    for name, (parts, tw, th, s) in built.items():
        print(f"{name}: {tw}x{th} units -> {tw * s}x{th * s} px")
    print("wrote", written, "entity textures,", JAVA, ", 2 items,", len(EGGS), "eggs and lang")


if __name__ == "__main__":
    main()
