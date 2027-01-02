#!/usr/bin/env python3
"""The big beasts of the story's private battles: models (StoryMeshes.java) and textures, from one table each, with the same kit
as the wild beasts. The apes stand on the Vulcan of make_wild_mobs.py. Our own designs, after what the show has there: a horned
ape king, a demon of living wood with a three-eyed skull, a demon of disaster, a giant flying rat in a maid's apron and a jade
dragon. (The Dorma Anim uses its raid model.) Run from the repository root:

    python3 tools/art/quest_world/make_story_beasts.py             write the Java meshes and textures
    python3 tools/art/quest_world/make_story_beasts.py --preview   and draw them to build/edolas-preview/story.png
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "edolas"))
import make_wild_mobs as mobs  # noqa: E402
from make_mobs import paint_all  # noqa: E402
from make_wild_beasts import BONE, SIDES, pair, painters, twin  # noqa: E402
from meshkit import B, INK, P, java_file, java_method, pack, shade  # noqa: E402

ASSETS = Path("common/src/main/resources/assets/arcaneguilds")
JAVA = Path("common/src/main/java/com/arcaneguilds/quest/client/StoryMeshes.java")
SIDED = ((1, "_l"), (-1, "_r"))


# ---------------------------------------------------------------- the shapes (y 24 is the ground, front is -z)

def ape():
    body, head, *limbs = mobs.vulcan_parts()
    head.kids += [P("horns", kids=[twin(s, "horn" + n, (4.2, -6, -2), [(-.6, -1.6, -1.6, 4.6, 3.2, 3.2, "horn"), (2.6, -6.2, -1.3, 2.7, 6, 2.6, "horn"), (3, -10, -.9, 1.8, 4.2, 1.8, "horn")], (.1, -.2, .12)) for s, n in SIDED]),
                  P("crown", pivot=(0, -7, -2), boxes=[B(-5.4, -1.6, -5.2, 10.8, 2.6, 9.6, "gold"), *[B(x, -4.4, -5.3, 2, 3.2, 1.6, "gold", id=f"c{x}") for x in (-5.3, -1, 3.3)], B(-1.2, -1.4, -6, 2.4, 2.2, 1.2, "gem")]),
                  P("beard", boxes=[B(-4, 3, -7.4, 8, 5, 4, "mane"), B(-2.4, 7.6, -6.8, 4.8, 3.4, 3, "mane")])]
    body.kids += [P("mantle", boxes=[B(-10, -19.6, -5.6, 20, 5, 12.4, "mane"), B(-9, -15, 6.4, 18, 19, 2, "mane"), B(-9.6, -14.8, -6, 3, 4.6, 2, "bone"), B(6.6, -14.8, -6, 3, 4.6, 2, "bone")]),
                  P("spikes", boxes=[B(-1.4, y, 7.6, 2.8, 2.8, h, "ice", id=f"i{y}") for y, h in ((-16, 5), (-11, 6), (-6, 5), (-1, 3.6))])]
    return [body, head, *limbs]


def lullaby():
    claws = lambda s: [twin(s, f"twig{i}" + ("_l" if s > 0 else "_r"), (x, 27, z), [(-.7, 0, -.7, 1.4, 7, 1.4, "bark")], (rx, 0, rz)) for i, (x, z, rx, rz) in enumerate(((.6, -1.6, -.35, .15), (2.6, -2, -.4, -.05), (4.4, -1, -.25, -.3), (2.4, 1.6, .3, 0)))]
    head = P("head", pivot=(0, -14, -4), boxes=[B(-4.4, -9.6, -5, 8.8, 8, 8.4, "skull"), B(-3.4, -2, -5.4, 6.8, 2.6, 6, "teeth"), B(-4.8, -10.8, -5.8, 9.6, 2.4, 3.4, "bark")], kids=[
        P("jaw", pivot=(0, -.4, 0), rot=(.3, 0, 0), boxes=[B(-3.6, .4, -5.6, 7.2, 2.8, 6.6, "jaw")]),
        P("horns", kids=[twin(s, "horn" + n, (3.6, -9.4, -1), [(-.6, -2, -1.4, 5, 3, 3, "bark"), (3, -7.6, -1.2, 2.6, 6.8, 2.6, "bark"), (1.4, -12.6, -.8, 2.2, 6, 2, "bark"), (5.2, -5, -.6, 4, 1.4, 1.4, "bark")], (.1, 0, .2)) for s, n in SIDED]),
        P("reed", boxes=[B(-1.1, -16, -1, 2.2, 7, 2.2, "bark"), B(-1.7, -17.2, -1.6, 3.4, 1.8, 3.4, "bone")])])
    body = P("body", pivot=(0, 6, 0), rot=(.1, 0, 0), boxes=[B(-8.4, -20, -5, 16.8, 11, 10.4, "ribs"), B(-5, -9.6, -3.8, 10, 8, 7.6, "flute"), B(-6.4, -2.4, -4.4, 12.8, 5, 8.8, "bark"), B(-9.6, -21.6, -4, 19.2, 3.4, 8.8, "bark")], kids=[
        *[twin(s, "branch" + n, (7, -21, 1.6), [(-1, -7, -1, 2, 8, 2, "bark"), (.4, -10.6, -.7, 1.4, 4.4, 1.4, "bark"), (-2.8, -5.4, -.5, 2.6, 1.2, 1.2, "bark")], (-.3, 0, .5)) for s, n in SIDED],
        P("roots", boxes=[B(x, 2, z, 2, h, 2, "bark", id=f"r{x}{z}") for x, z, h in ((-5.6, -4.6, 7), (-1.4, -5, 9), (3, -4.6, 6), (-4, 3, 8), (2, 3, 7))])])
    arms = pair("arm", (9, -12.6, -.4), [(-1, -3, -2.8, 6.4, 8, 5.6, "bark"), (.2, 4.6, -1.9, 3.8, 11, 3.8, "flute"), (-.4, 15, -2.6, 5, 12.4, 5.2, "bark")], claws)
    return [head, body, *arms, *pair("leg", (4.2, 8, .4), [(-2.8, -1, -2.8, 5.6, 9, 5.8, "bark"), (-2, 7.4, -1.8, 4, 6, 4, "flute"), (-3.4, 12.6, -5.4, 6.8, 3.4, 8.6, "root")])]


def ice_demon():
    head = P("head", pivot=(0, -13, -6.6), boxes=[B(-4.2, -7, -4.6, 8.4, 7, 8, "face"), B(-3.6, -1.8, -7.6, 7.2, 3, 5.6, "teeth"), B(-4.8, -7.8, -5.4, 9.6, 2.8, 4.6, "plate")], kids=[
        P("jaw", pivot=(0, .6, 0), rot=(.35, 0, 0), boxes=[B(-3.8, .4, -8, 7.6, 2.6, 8.6, "jaw"), B(-3.2, -1.2, -7.6, 6.4, 1.8, 5, "fangs")]),
        P("horns", kids=[twin(s, "horn" + n, (3.8, -6.4, -1), [(-.6, -1.6, -1.6, 6, 3.2, 3.2, "horn"), (4, -7.4, -1.3, 2.8, 7.4, 2.6, "horn"), (3.2, -12, -.8, 1.8, 5, 1.8, "horn")], (.35, .15, .1)) for s, n in SIDED]),
        P("mane", boxes=[B(-4.8, -9, 2, 9.6, 12, 4.4, "mane"), B(-3.8, -10.6, -2, 7.6, 2.4, 6, "mane"), B(-3.6, 2, 3.4, 7.2, 7, 4, "mane")])])
    body = P("body", pivot=(0, 3, 0), rot=(.28, 0, 0), boxes=[B(-10, -18, -6.4, 20, 12.6, 12.4, "chest"), B(-6.6, -6, -4.6, 13.2, 9, 9.4, "belly"), B(-7.2, 1.6, -5.2, 14.4, 4.4, 10.4, "plate")], kids=[
        P("spines", boxes=[B(-1.5, y, 5.4, 3, 3.4, h, "ice", id=f"s{y}") for y, h in ((-19, 7), (-13.6, 8), (-8.4, 6), (-3.2, 4.4))]),
        P("tail", pivot=(0, 3, 4.4), rot=(-.6, 0, 0), boxes=[B(-2.6, -2.2, 0, 5.2, 4.8, 9, "hull")], kids=[P("tail2", pivot=(0, 0, 8.4), rot=(.25, 0, 0), boxes=[B(-1.8, -1.6, 0, 3.6, 3.4, 9, "hull"), B(-.8, -3.6, 1.6, 1.6, 2.4, 5, "ice")], kids=[P("tail3", pivot=(0, 0, 8.4), rot=(.25, 0, 0), boxes=[B(-1, -1, 0, 2, 2, 7, "hull"), B(-2.4, -2.4, 5.4, 4.8, 4.8, 4, "ice")])])])])
    arms = pair("arm", (10, -12.4, -4), [(-1, -3.6, -3.6, 7.6, 10, 7.4, "hull"), (-.2, 6, -3, 6, 10.6, 6, "hull"), (-1, 14, -4, 7.6, 9, 8, "plate"), (0, 22.6, -3.6, 6, 4, 6.6, "fist"), *[(x, 25, -5.6, 1.4, 4, 2.4, "bone") for x in (.1, 2.3, 4.5)]],
                lambda s: [twin(s, "pauldron" + ("_l" if s > 0 else "_r"), (2.6, -3, 0), [(-4.4, -3.4, -5, 9.6, 5.4, 10, "ice"), (-1, -8.6, -1.6, 3.2, 6, 3.2, "ice"), (3, -7, -1.2, 2.4, 4.6, 2.4, "ice")], (0, 0, .25))])
    return [head, body, *arms, *pair("leg", (4.8, 7, 1), [(-3.6, -2, -4, 7.4, 9.4, 8, "hull"), (-2.6, 6.6, -1, 5.2, 7, 5.4, "hull"), (-3.6, 6.4, -4.4, 7, 5, 3.6, "ice"), (-3.6, 13, -6, 7.2, 4, 10, "claw")])]


def temple_rat():
    head = P("head", pivot=(0, 1, -2), boxes=[B(-6, -10, -5.4, 12, 10.4, 10.4, "face"), B(-3.6, -5, -9.6, 7.2, 5, 5, "muzzle"), B(-1.4, -5.8, -10.6, 2.8, 2.2, 2, "nose"), B(-1.4, -.2, -9.2, 2.8, 2.6, .8, "tooth")], kids=[
        *[twin(s, "ear" + n, (4.4, -9, 0), [(-1, -7.4, -.7, 8, 8, 1.4, "ear")], (0, -.25, .2)) for s, n in SIDED],
        *[twin(s, "whisker" + n, (3.4, -2.6, -7), [(0, -1.4, 0, 6, 3, .1, "whisker")], (0, -.4, 0)) for s, n in SIDED],
        P("frill", boxes=[B(-5, -13, -2.6, 10, 3.6, 2, "frill"), B(-6.3, -10.6, -2.8, 12.6, 2.2, 2.6, "ribbon")])])
    tail = P("tail", pivot=(0, 14, 6), rot=(.9, 0, 0), boxes=[B(-1.3, -1.3, 0, 2.6, 2.6, 10, "skin")], kids=[P("tail2", pivot=(0, 0, 9.4), rot=(.6, 0, 0), boxes=[B(-1.1, -1.1, 0, 2.2, 2.2, 11, "skin")], kids=[
        P("tail3", pivot=(0, 0, 10.4), rot=(.5, 0, 0), boxes=[B(-.9, -.9, 0, 1.8, 1.8, 11, "skin"), B(-2.4, -2.4, 10, 4.8, 4.8, 4.8, "tuft")])])])
    body = P("body", pivot=(0, 0, 0), boxes=[B(-6.4, .4, -5, 12.8, 9, 10.4, "dress"), B(-8, 8.6, -6.6, 16, 7, 13.4, "dress"), B(-8.4, 15, -7, 16.8, 2.4, 14.2, "frill"), B(-4.6, 2, -5.8, 9.2, 6.6, 1.2, "apron"), B(-6, 8.6, -7.4, 12, 7.4, 1.2, "apron"), B(-6.8, -.8, -5.4, 13.6, 2.2, 11.2, "frill"), B(-2, -.8, -6.6, 4, 2.8, 1.6, "ribbon")],
             kids=[tail, P("bow", pivot=(0, 8, 6), boxes=[B(.6, -3, 0, 6, 5, 2, "ribbon", id="bw"), B(-6.6, -3, 0, 6, 5, 2, None, share="bw"), B(-1.2, -2, -.4, 2.4, 3, 2.8, "ribbon")])])
    arms = pair("arm", (6.4, 2.6, -1), [(-.6, -1.6, -2.4, 4.6, 4.8, 4.8, "frill"), (0, 2.6, -1.7, 3.4, 5.6, 3.4, "fur"), (-.2, 7.6, -2.2, 3.8, 2.6, 4, "paw")])
    return [head, body, *arms, *pair("leg", (4, 16.4, -.6), [(-2.2, 0, -2.2, 4.4, 4.6, 4.4, "fur"), (-2.6, 4.4, -5.4, 5.2, 3.2, 8.4, "paw")])]


def jade_dragon():
    jaw = P("jaw", pivot=(0, .8, 0), rot=(.28, 0, 0), boxes=[B(-3, 0, -11.6, 6, 2.2, 12, "jaw"), B(-2.6, -1.3, -11.2, 5.2, 1.4, 7, "teeth")])
    head = P("head", pivot=(0, -1, -13), rot=(.75, 0, 0), boxes=[B(-4.6, -5.4, -5, 9.2, 7, 8, "face"), B(-3.6, -3.2, -12.4, 7.2, 4.2, 8, "snout"), B(-3, .6, -12, 6, 1.6, 7, "teeth"), B(-1.2, -4.6, -13, 2.4, 2, 2.4, "horn")], kids=[
        jaw, *[twin(s, "horn" + n, (3, -4.4, 1.6), [(-1.2, -1.2, 0, 2.4, 2.4, 6, "horn"), (-.8, -2, 5, 1.7, 1.7, 6, "horn")], (.5, .3, 0)) for s, n in SIDED],
        *[twin(s, "fan" + n, (4.4, -2, 2), [(0, -3, -.4, 5.4, 6.4, .8, "fin")], (0, -.8, 0)) for s, n in SIDED]])
    neck = P("neck", pivot=(0, -4, -9), rot=(-.7, 0, 0), boxes=[B(-4, -4, -14, 8, 8, 16, "hull"), *[B(-1, -7, z, 2, 3.4, 3.2, "gem", id=f"n{z}") for z in (-12, -7.4, -2.8)]], kids=[head])
    tail = P("tail", pivot=(0, -1, 11), rot=(-.18, 0, 0), boxes=[B(-3.8, -3.4, 0, 7.6, 7, 11, "hull"), B(-1, -6.4, 1.4, 2, 3.4, 3.4, "gem"), B(-1, -6, 6.4, 2, 3, 3, "gem")], kids=[
        P("tail2", pivot=(0, .4, 10.4), rot=(.05, 0, 0), boxes=[B(-2.7, -2.5, 0, 5.4, 5, 11, "hull"), B(-.9, -5, 2.4, 1.8, 2.8, 3, "gem")], kids=[
            P("tail3", pivot=(0, .2, 10.4), rot=(.15, 0, 0), boxes=[B(-1.6, -1.5, 0, 3.2, 3.2, 12, "hull"), B(-4, -.6, 9, 8, 1.2, 6, "gem")])])])
    body = P("body", pivot=(0, -1, 0), boxes=[B(-7.4, -7, -11, 14.8, 13, 13, "hull"), B(-6.4, -6, 1.4, 12.8, 11.4, 11, "hull"), *[B(-1.2, -10.4, z, 2.4, 4.4, 3.8, "gem", id=f"b{z}") for z in (-9.4, -4)], *[B(-1.2, -9.2, z, 2.4, 4, 3.6, "gem", id=f"d{z}") for z in (2, 7)],
                                               B(-8, -5.4, -9.4, 1.4, 6, 8, "plate", id="fl"), B(6.6, -5.4, -9.4, 1.4, 6, 8, None, share="fl")], kids=[tail])
    wings = pair("wing", (6.4, -6.4, -5), [(0, -1.7, -1.7, 16, 3.4, 3.4, "scales"), (0, -.3, 1, 16, .6, 17, "web")],
                 lambda s: [twin(s, "wing2", (16, 0, 0), [(0, -1.2, -1.2, 20, 2.4, 2.4, "scales"), (0, -.2, .8, 20, .5, 17, "web"), (-1, -1.2, -4.8, 2.2, 2.2, 4, "talon")])])
    legs = [p for n, z, y in (("fore", -7.4, 1), ("hind", 7.4, 0)) for p in pair(n, (6, y, z), [(-2.4, -3, -3.6, 5.6, 11, 7.2, "scales"), (-1.8, 7, -2, 4.4, 12.4 - y, 4.6, "scales"), (-2.6, 19 - y, -5.6, 6, 4, 9, "claw"), (-2.2, 6.6, -3.4, 5, 3, 2, "plate")])]
    return [neck, body, *wings, *legs]


# ---------------------------------------------------------------- the paint

APES = {"white_fur_alpha": dict(fur=(238, 242, 250), pale=(176, 206, 236), mark=(82, 118, 176), skin=(92, 104, 138), eye=(255, 84, 60)),
        "hakobe_ape_king": dict(fur=(198, 212, 236), pale=(140, 172, 216), mark=(54, 74, 132), skin=(84, 76, 104), eye=(255, 196, 40)),
        "snow_vulcan": mobs.VULCANS["vulcan_snow"]}
COATS = {"lullaby_demon": dict(main=(104, 74, 56), alt=(164, 128, 92), mark=(58, 38, 38), eye=(255, 60, 74)),
         "ice_demon": dict(main=(98, 116, 160), alt=(178, 226, 255), mark=(54, 62, 104), mane=(214, 226, 244), eye=(150, 250, 255)),
         "giant_temple_rat": dict(main=(120, 176, 210), alt=(236, 228, 214), mark=(70, 118, 164), eye=(196, 60, 90)),
         "eclipse_dragon": dict(main=(62, 156, 110), alt=(196, 240, 204), mark=(30, 98, 84), web=(150, 220, 168), eye=(255, 206, 60)),
         "black_dragon": dict(main=(40, 38, 48), alt=(196, 198, 214), mark=(18, 16, 24), web=(92, 40, 62), eye=(255, 74, 58))}


def ape_paint(name):
    mobs.VULCANS[name] = APES[name]
    q = APES[name]
    kit = mobs.vulcan_paint(name)
    more = painters("golem", dict(main=q["fur"], alt=(150, 220, 255), mark=q["mark"], glow=(255, 255, 255)))

    def gold(t, b):
        fs = t.box(b, (226, 176, 66), 3)
        for k in SIDES: t.at(fs[k], 0, 2, 99, 1, (255, 232, 150)), t.rivets(fs[k], [(x, fs[k][3] // 2) for x in range(4, fs[k][2] - 2, 8)], (170, 60, 60))

    return {**kit, "horn": more["horn"], "gold": gold, "gem": lambda t, b: t.box(b, (90, 210, 255), 2), "bone": more["bone"], "ice": more["gem"]}


def beast_paint(name):
    q = COATS[name]
    main, alt, mark, eye = q["main"], q["alt"], q["mark"], q["eye"]
    kit = painters({"ice_demon": "sand_beast", "giant_temple_rat": "goblin", "eclipse_dragon": "wyvern", "black_dragon": "wyvern"}.get(name, "golem"), {**q, "glow": eye, "spine": alt})

    def glare(t, f, spots, w, h):
        """Lit eyes: only these pixels go on the glow texture too."""
        for x, y, s in spots:
            t.at(f, x - 2, y - 2, w + 4, h + 4, INK), t.at(f, x, y, w, h, eye), t.at(f, x + w // 2 - 1, y + 1, 2, max(1, h - 2), (255, 255, 254))
            for i in range(2): t.at(f, x if s > 0 else x + w - 4 + i * 2, y + i, 4 - i * 2, 1, INK)

    def bark(c):
        def go(t, b):
            fs = t.box(b, c, 5)
            for k, f in fs.items():
                tall = f[3] >= f[2] or k in SIDES
                for i in range(max(2, (f[2] if tall else f[3]) // 4)):                                               # long grain with a lit edge
                    x = t.rng.randrange(1, max(2, (f[2] if tall else f[3]) - 2))
                    for y in range(1, (f[3] if tall else f[2]) - 1):
                        if t.rng.random() < .14: x += t.rng.choice((-1, 1))
                        t.dot(f, x if tall else y, y if tall else x, shade(c, .58)), t.dot(f, x + 1 if tall else y, y if tall else x + 1, shade(c, 1.22))
                for i in range(f[2] * f[3] // 900):
                    x, y = t.rng.randrange(4, max(5, f[2] - 4)), t.rng.randrange(5, max(6, f[3] - 5))
                    t.disc(f, x, y, 3, shade(c, .5), ry=4), t.disc(f, x, y, 1.6, shade(c, 1.1), ry=2.4)
            return fs
        return go

    def flute(t, b):
        fs = bark(alt)(t, b)
        for k in SIDES:                                                                                              # finger holes, lit from within
            f = fs[k]
            for y in range(7, f[3] - 5, 12): t.disc(f, f[2] / 2, y, 3.8, shade(alt, 1.3)), t.disc(f, f[2] / 2, y, 3, INK), t.disc(f, f[2] / 2, y + .5, 1.4, (150, 30, 60))
            for y in (1, f[3] - 3): t.at(f, 0, y, 99, 2, mark)

    def ribs(t, b):
        fs = bark(main)(t, b)
        for k in SIDES:
            f = fs[k]
            t.at(f, 5, 7, f[2] - 10, f[3] - 12, shade(mark, .6), 4)
            for y in range(7, f[3] - 8, 8):
                for x in range(3, f[2] - 3): t.at(f, x, y + int(3 * abs(x - f[2] / 2) / (f[2] / 2)), 1, 4, BONE), t.dot(f, x, y + 4 + int(3 * abs(x - f[2] / 2) / (f[2] / 2)), shade(BONE, .6))
            if k in ("front", "back"): t.at(f, f[2] // 2 - 3, 5, 6, f[3] - 8, shade(BONE, .92)), t.ink((f[0] + f[2] // 2 - 3, f[1] + 5, 6, f[3] - 8), BONE)

    def skull(t, b):
        fs = t.box(b, BONE, 4)
        f = fs["front"]
        m = f[2] // 2
        for s, x in ((1, 3), (-1, f[2] - 14)): t.disc(f, x + 5, 16, 6.6, INK, ry=6), t.disc(f, x + 5, 16, 3, eye), t.disc(f, x + 5, 16, 1.2, (255, 255, 254))
        t.disc(f, m, 6, 4.6, INK, ry=4), t.disc(f, m, 6, 2.4, eye), t.disc(f, m, 6, 1, (255, 255, 254))
        t.line(f, m - 3, 28, m - 1, 23, INK, 2), t.line(f, m + 2, 28, m, 23, INK, 2)
        for a, bb in (((m + 6, 0), (m + 11, 10)), ((2, 26), (8, 31))): t.line(f, *a, *bb, shade(BONE, .5))
        for k in ("right", "left"): t.disc(fs[k], fs[k][2] / 2, 20, 6, shade(BONE, .6)), t.line(fs[k], 4, 2, 12, 12, shade(BONE, .5))

    def fierce(t, b):
        kit["scales" if name == "ice_demon" else "fur"](t, b)
        fs = t.faces(b)
        f = fs["front"]
        if name == "ice_demon":
            glare(t, f, ((4, 13, 1), (f[2] - 12, 13, -1)), 8, 5)
            t.line(f, 2, 7, 15, 12, shade(main, .4), 3), t.line(f, f[2] - 3, 7, f[2] - 16, 12, shade(main, .4), 3)
            for k in ("right", "left"): t.line(fs[k], 5, 8, 20, 20, alt, 2), t.line(fs[k], 6, 16, 16, 25, alt, 1)
            return
        w = f[2]
        t.disc(f, w / 2, 31, 17, alt, ry=11)
        for s, x in ((1, 7), (-1, w - 16)):
            t.at(f, x - 1, 11, 11, 13, INK), t.at(f, x, 12, 9, 11, (255, 252, 244)), t.at(f, x + (3 if s > 0 else 0), 13, 6, 9, eye), t.at(f, x + (4 if s > 0 else 1), 14, 4, 7, INK), t.at(f, x + (4 if s > 0 else 1), 14, 2, 2, (255, 255, 255))
            for i in (0, 4, 8): t.at(f, x + i, 9, 1, 3, INK)                                                          # lashes
            t.disc(f, x + 4, 29, 3.4, (246, 160, 170), ry=2.2)

    def cloth(c, trim=None):
        def go(t, b):
            fs = t.box(b, c, 3)
            for k in SIDES:
                f = fs[k]
                for x in range(4, f[2], 8): t.at(f, x, 2, 2, f[3] - 3, shade(c, .84))
                if trim: t.at(f, 0, f[3] - 4, 99, 3, trim), t.at(f, 0, f[3] - 5, 99, 1, shade(trim, .6))
            return fs
        return go

    def frill(t, b):
        c = (250, 248, 252)
        fs = t.box(b, c, 2, shadow=.4)
        for k in SIDES:
            f = fs[k]
            for x in range(0, f[2]): t.hole(f, x, f[3] - (2 if x % 8 in (0, 7) else 1 if x % 8 in (1, 6) else 0), 1, 3)
            for x in range(4, f[2], 8): t.at(f, x, 1, 1, f[3] - 2, (188, 190, 214))

    def apron(t, b):
        fs = t.box(b, (252, 250, 250), 2)
        f = fs["front"]
        t.at(f, 2, 2, f[2] - 4, 1, (226, 150, 176)), t.at(f, 2, f[3] - 4, f[2] - 4, 1, (226, 150, 176))
        if f[2] > 40: t.disc(f, f[2] * .32, f[3] / 2, 5, (238, 170, 192), ry=4), t.disc(f, f[2] * .68, f[3] / 2, 5, (238, 170, 192), ry=4)

    def whisker(t, b):
        for f in t.faces(b).values():
            if f[2] > 10:
                for y0, y1 in ((2, 0), (6, 6), (9, 11)): t.line(f, 0, y0, f[2] - 1, y1, (40, 44, 60))

    def round_ear(t, b):
        fs = kit["fur"](t, b)
        r = fs["front"][2] / 2
        for k in ("front", "back"):
            f = fs[k]
            if k == "front": t.disc(f, r, r, r * .68, (244, 172, 178))
            for y in range(f[3]):
                for x in range(f[2]):
                    if ((x - r + .5) / r) ** 2 + ((y - r + .5) / r) ** 2 > 1.02 and y < f[3] * .75: t.hole(f, x, y)

    def frost(t, b):
        fs = kit["scales"](t, b)
        for k in ("front", "right", "left", "back"):                                                                 # rime creeping up from below
            f = fs[k]
            for x in range(f[2]): t.at(f, x, f[3] - 3 - (x * 7 % 11) * f[3] // 60, 1, 99, alt, 4)

    def plates(t, b):
        c = shade(mark, 1.15)
        fs = t.box(b, c, 3)
        for k, f in fs.items():
            for y in range(6, f[3], 9): t.at(f, 0, y, 99, 1, shade(c, .5)), t.at(f, 0, y + 1, 99, 1, shade(c, 1.45))

    def pecs(t, b):
        fs = kit["scales"](t, b)
        f = fs["front"]
        for x in (.28, .72): t.disc(f, f[2] * x, 18, f[2] * .2, shade(main, 1.28), ry=14), t.line(f, f[2] * (x - .16), 32, f[2] * (x + .16), 33, shade(main, .5), 2)
        for a, bb in ((10, 26), (30, 46), (52, 68)): t.line(f, a, 6, bb, 44, alt, 2), t.line(f, a + 1, 6, bb + 1, 44, (240, 252, 255))
        for k in ("back", "top"): t.disc(fs[k], fs[k][2] / 2, fs[k][3] / 2, 16, mark, ry=10)

    crystal = kit["gem"]

    def gemmed(t, b):
        crystal(t, b)
        for f in t.faces(b).values(): t.ink(f, alt)

    kit.update(bark=bark(main), flute=flute, ribs=ribs, skull=skull, root=bark(mark), dress=cloth((92, 66, 128), (250, 248, 252)), frill=frill, apron=apron, ribbon=cloth((226, 84, 122)), whisker=whisker, ice=gemmed, gem=gemmed,
               nose=lambda t, b: t.box(b, (236, 120, 140), 2), tooth=lambda t, b: t.box(b, (255, 252, 240), 1), tuft=kit["fur"], skin=lambda t, b: [t.at(f, 0, y, 99, 1, (206, 140, 150)) for f in t.box(b, (240, 176, 180), 3).values() for y in range(3, f[3], 5)],
               fangs=lambda t, b: [t.hole(f, x, 0, 1, [6, 3, 0, 2, 5][x % 5] * f[3] // 7) for k, f in t.box(b, BONE, 2, ink=False).items() for x in range(f[2])])
    if name == "lullaby_demon":
        kit.update(jaw=lambda t, b: t.box(b, BONE, 4))
    if name in ("ice_demon", "giant_temple_rat"): kit["face"] = fierce
    if name == "giant_temple_rat": kit["ear"] = round_ear
    if name == "ice_demon":
        scaly = painters("lizardman", {**q})
        kit.update(scales=scaly["scales"])
        kit.update(chest=pecs, plate=plates, hull=frost, jaw=scaly["jaw"], belly=scaly["scales"], claw=scaly["claw"], fist=scaly["claw"])
    if name in ("eclipse_dragon", "black_dragon"): kit["plate"] = gemmed
    return kit


SHAPES = {"ape": (ape, "An ape of Mount Frostspine: the Vulcan with horns, crown, beard, mantle and ice along its back; the renderer picks which."),
          "lullaby": (lullaby, "A demon of living wood: flute-holed limbs, ribs, a three-eyed skull, branching horns and twig claws."),
          "ice_demon": (ice_demon, "A demon of disaster: a hunched giant with a pale mane, heavy horns and frozen shoulders."),
          "temple_rat": (temple_rat, "A giant rat in a maid's dress; it flies by whirling its tail."),
          "jade_dragon": (jade_dragon, "A four-legged dragon with jade plates down its back.")}
LOOKS = {"snow_vulcan": "ape", "white_fur_alpha": "ape", "hakobe_ape_king": "ape", "lullaby_demon": "lullaby", "ice_demon": "ice_demon", "giant_temple_rat": "temple_rat", "eclipse_dragon": "jade_dragon", "black_dragon": "jade_dragon"}
#: What each ape leaves off (StoryBeastRenderer hides the same parts).
HIDDEN = {"snow_vulcan": {"horns", "crown", "beard", "mantle", "spikes"}, "white_fur_alpha": {"crown", "beard", "spikes"}}
POSES = {"jade_dragon": {("wing_l",): (0, .1, -.45), ("wing_r",): (0, -.1, .45)}}


def glow_of(path, colours):
    """The lit pixels alone, for the layer that shines in the dark."""
    from PIL import Image
    img = Image.open(path).convert("RGBA")
    out = Image.new("RGBA", img.size, (0, 0, 0, 0))
    src, dst = img.load(), out.load()
    for y in range(img.height):
        for x in range(img.width):
            if src[x, y][3] and src[x, y][:3] in colours: dst[x, y] = src[x, y]
    out.save(path.with_name(path.stem + "_glow.png"))


def main():
    methods, built = [], {}
    for name, (make, doc) in SHAPES.items():
        parts = make()
        tw, th = pack(parts)
        built[name] = (parts, tw, th)
        methods.append(java_method(name, parts, tw, th, False, doc + f" Texture {tw}x{th} units, painted at 4x."))
    JAVA.write_text(java_file("com.arcaneguilds.quest.client", "StoryMeshes", methods, "tools/art/quest_world/make_story_beasts.py").replace("import net.minecraft.client.model.HumanoidModel;\n", "").replace("import net.minecraft.client.model.geom.builders.CubeDeformation;\n", ""))
    out = ASSETS / "textures/entity/story"
    out.mkdir(parents=True, exist_ok=True)
    for i, (look, shape) in enumerate(LOOKS.items()):
        parts, tw, th = built[shape]
        paint_all(parts, tw, th, 4, ape_paint(look) if shape == "ape" else beast_paint(look), 400 + i, out / f"{look}.png")
        glow_of(out / f"{look}.png", {(APES if shape == "ape" else COATS)[look]["eye"], (255, 255, 254)})
    if "--preview" in sys.argv:
        import preview
        from PIL import Image
        W, views = 420, ((0.35, -0.2), (0.9, -0.25), (2.6, -0.3))
        img = Image.new("RGB", (W * 6, W * 4))
        for n, (look, shape) in enumerate(LOOKS.items()):
            parts, tw, th = built[shape]
            qs = preview.quads(parts, tw, th, POSES.get(shape, {}), HIDDEN.get(look, ()))
            for i, (yaw, pitch) in enumerate(views): img.paste(preview.render(qs, Image.open(out / f"{look}.png"), yaw, pitch), ((n % 2 * 3 + i) * W, n // 2 * W))
        Path("build/edolas-preview").mkdir(parents=True, exist_ok=True)
        img.save("build/edolas-preview/story.png")


if __name__ == "__main__": main()
