#!/usr/bin/env python3
"""The beasts of the wild: models (BeastMeshes.java), textures, loot and spawn egg models, from one table each, with the same
kit as the Edolas mobs (tools/art/edolas/meshkit.py). The kinds are the show's (goblins, lizardmen, Sand Beasts, weretigers,
Rollidillos, Doscadons, golems, harpies, sea serpents, Wyverns); the designs are our own. Run from the repository root:

    python3 tools/art/quest_world/make_wild_beasts.py             write the Java meshes, textures and data
    python3 tools/art/quest_world/make_wild_beasts.py --preview   and draw them to build/edolas-preview/beasts.png
"""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "edolas"))
from make_mobs import paint_all  # noqa: E402
from meshkit import B, INK, P, java_file, java_method, pack, shade  # noqa: E402

ASSETS = Path("common/src/main/resources/assets/arcaneguilds")
DATA = Path("common/src/main/resources/data/arcaneguilds")
JAVA = Path("common/src/main/java/com/arcaneguilds/quest/client/BeastMeshes.java")
SIDES = ("front", "back", "right", "left")
BONE, HORN = (236, 226, 200), (196, 178, 140)


def pair(name, pivot, boxes, kids=None):
    """A left and a right part. boxes: (x, y, z, w, h, d, paint) for the left one, whose x grows outwards. kids(side, mirrored): parts on it."""
    out = []
    for s, tail in ((1, "_l"), (-1, "_r")):
        bs = [B(b[0] if s > 0 else -b[0] - b[3], *b[1:6], b[6] if s > 0 else None, **({"id": f"{name}{i}"} if s > 0 else {"share": f"{name}{i}"})) for i, b in enumerate(boxes)]
        out.append(P(name + tail, pivot=(pivot[0] * s, *pivot[1:]), boxes=bs, kids=kids(s) if kids else []))
    return out


def twin(s, name, pivot, boxes, rot=(0, 0, 0), kids=()):
    """One side of a mirrored child part."""
    key = name[:-2] if name[-2:] in ("_l", "_r") else name
    bs = [B(b[0] if s > 0 else -b[0] - b[3], *b[1:6], b[6] if s > 0 else None, **({"id": f"{key}{i}"} if s > 0 else {"share": f"{key}{i}"})) for i, b in enumerate(boxes)]
    return P(name, pivot=(pivot[0] * s, *pivot[1:]), rot=(rot[0], rot[1] * s, rot[2] * s), boxes=bs, kids=list(kids))


# ---------------------------------------------------------------- the shapes (y 24 is the ground, front is -z)

def goblin():
    head = P("head", pivot=(0, 12.5, -.5), boxes=[B(-4, -7.5, -3.8, 8, 7.5, 7.4, "face"), B(-2.2, -3.4, -5.4, 4.4, 2.8, 2, "muzzle"), B(-1.4, -8.6, -2, 2.8, 1.6, 4, "tuft")], kids=[
        *[twin(s, "ear" + n, (3.4, -6.6, .4), [(0, -3, -.6, 3.4, 3.4, 1.2, "ear")], (0, 0, .3)) for s, n in ((1, "_l"), (-1, "_r"))],
        P("horns", boxes=[B(1.6, -10.4, -2.6, 1.4, 3.4, 1.4, "horn", id="h"), B(-3, -10.4, -2.6, 1.4, 3.4, 1.4, None, share="h")])])
    body = P("body", pivot=(0, 12, 0), boxes=[B(-3, 0, -2.2, 6, 5, 4.6, "fur"), B(-3.3, 4.4, -2.5, 6.6, 3.4, 5.2, "pants"), B(-3.4, -.4, -2.6, 6.8, 1.2, 5.4, "collar")], kids=[
        P("tail", pivot=(0, 5.6, 2), rot=(.5, 0, 0), boxes=[B(-1.4, -1.4, 0, 2.8, 2.8, 5, "fur"), B(-2.2, -2.4, 4, 4.4, 4.4, 6, "tuft")])])
    arms = pair("arm", (3, 13.4, 0), [(0, -1, -1.2, 2.2, 6.4, 2.4, "fur"), (-.1, 4.8, -1.4, 2.4, 1.8, 2.8, "paw")],
                lambda s: [] if s > 0 else [P("club", pivot=(-1.1, 5.4, -.4), rot=(-1.35, 0, 0), boxes=[B(-.6, -2, -.6, 1.2, 7, 1.2, "wood"), B(-1.6, 4, -1.6, 3.2, 6, 3.2, "wood"), B(-2.2, 6, -.4, 4.4, .9, .9, "bone")])])
    return [head, body, *arms, *pair("leg", (1.6, 19, 0), [(-1.3, 0, -1.4, 2.6, 3.4, 2.8, "pants"), (-1.4, 3, -2.6, 2.8, 2, 4, "paw")])]


def lizardman():
    head = P("head", pivot=(0, .5, -2.4), boxes=[B(-3.2, -5.6, -4, 6.4, 5.6, 6.4, "face"), B(-2.4, -2.9, -8.4, 4.8, 1.9, 4.6, "snout"), B(-2.2, -1, -7.8, 4.4, 1.3, 4.4, "jaw"), B(-2.4, -6.6, -4.7, 4.8, 3, 2, "plate"),
                                                  B(-1, -7.4, -2, 2, 2.4, 6, "mane")],
             kids=[P("visor", boxes=[B(-3.6, -6.2, -5, 7.2, 2.4, 3, "plate"), B(-1.6, -5, -10.2, 3.2, 2.8, 5.8, "plate")]),
                   P("croc", boxes=[B(-1.9, -2.7, -12.6, 3.8, 1.6, 4.6, "snout"), B(-1.8, -1, -12, 3.6, 1.1, 4.4, "jaw")])])
    tail = P("tail", pivot=(0, 11, 2), rot=(-.75, 0, 0), boxes=[B(-2, -2, 0, 4, 4, 7, "scales")], kids=[
        P("tail2", pivot=(0, 0, 6.6), rot=(.3, 0, 0), boxes=[B(-1.5, -1.5, 0, 3, 3, 7, "scales")], kids=[P("tail3", pivot=(0, 0, 6.6), rot=(.3, 0, 0), boxes=[B(-1, -1, 0, 2, 2, 7, "scales")])])])
    body = P("body", pivot=(0, 1, 0), rot=(.12, 0, 0), boxes=[B(-5, -1, -3, 10, 8, 6, "chest"), B(-3.9, 7, -2.5, 7.8, 5.6, 5, "chest"), B(-1.2, -2.4, 2.6, 2.4, 11, 1.8, "mane"), B(-4.4, 10.6, -3, 8.8, 3, 6, "belt")], kids=[
        tail, P("spikes", boxes=[B(4.4, -3.4, -1, 2, 3.6, 2, "horn", id="sp"), B(-6.4, -3.4, -1, 2, 3.6, 2, None, share="sp"), B(3, 2, 2.8, 1.6, 1.6, 3, "horn", id="sq"), B(-4.6, 2, 2.8, 1.6, 1.6, 3, None, share="sq"),
                               B(3, 6, 2.4, 1.4, 1.4, 2.6, "horn", id="sr"), B(-4.4, 6, 2.4, 1.4, 1.4, 2.6, None, share="sr")])])
    blade = lambda s: [] if s > 0 else [P("blade", pivot=(-1.7, 11.4, -.6), rot=(-1.3, 0, 0), boxes=[B(-.7, -3, -.7, 1.4, 5, 1.4, "wood"), B(-1.8, 1.8, -.9, 3.6, 1, 1.8, "steel"), B(-.4, 2.6, -1.4, .8, 11, 2.8, "steel"), B(-.4, 12.4, -.4, .8, 3.4, 2.4, "steel")])]
    arms = pair("arm", (5, 1.6, 0), [(0, -1.6, -1.9, 3.8, 6.4, 3.8, "scales"), (.2, 4.6, -1.7, 3.4, 5.6, 3.4, "scales"), (0, 9.8, -2, 3.6, 2.6, 4, "claw")], blade)
    return [head, body, *arms, *pair("leg", (2.6, 13, .6), [(-2.1, -.6, -2.6, 4.2, 6, 5, "scales"), (-1.5, 4.6, 0, 3, 4.8, 3, "scales"), (-2, 8.6, -2.4, 4, 2.4, 5.4, "hoof")])]


def sand_beast():
    head = P("head", pivot=(0, -9, -6), boxes=[B(-4.4, -6, -5, 8.8, 8, 7.6, "face"), B(-3.4, -1.4, -8, 6.8, 4.4, 4, "muzzle"), B(-4.8, -7, -3.6, 9.6, 2.4, 6.6, "shag")], kids=[
        *[twin(s, "horn" + n, (3.6, -5, -1.4), [(0, -1.4, -1.4, 5, 2.8, 2.8, "horn"), (3.4, -7, -1.1, 2.2, 6.4, 2.2, "horn"), (3.2, -10.4, -.7, 1.4, 3.8, 1.4, "horn")], (.15, 0, .1)) for s, n in ((1, "_l"), (-1, "_r"))],
        *[twin(s, "ear" + n, (4.2, -2.4, .6), [(0, -1.2, -.6, 7, 2.6, 1.2, "ear")], (0, -.2, .5)) for s, n in ((1, "_l"), (-1, "_r"))]])
    body = P("body", pivot=(0, -8, 0), rot=(.22, 0, 0), boxes=[B(-9, -4, -5.4, 18, 12, 11, "chest"), B(-6.4, 8, -4.2, 12.8, 8.4, 8.6, "belly"), B(-8, -5.4, -3.6, 16, 3, 9.6, "shag"), B(-9.4, -2.6, -5.8, 5.4, 12, 11.8, "rag")])
    loin = P("loin", pivot=(0, 7, .8), boxes=[B(-6.8, -1, -4.6, 13.6, 3, 9.2, "belt"), B(-5.6, 1.6, -4.4, 11.2, 7, 8.6, "rag")])
    arms = pair("arm", (9, -8.6, -1.6), [(-.6, -3, -3.4, 7, 11, 6.8, "hide"), (0, 7.6, -3.2, 6, 9.4, 6.2, "shag"), (-.4, 16.4, -3.8, 6.8, 5, 7.2, "fist")])
    return [head, body, loin, *arms, *pair("leg", (4, 9, .6), [(-3.2, -1, -3.4, 6.4, 7.4, 7, "shag"), (-2.4, 6, -.6, 4.8, 6.4, 4.8, "hide"), (-3, 11.8, -3, 6, 3.2, 7, "hoof")])]


def weretiger():
    head = P("head", pivot=(0, -4, -2.4), boxes=[B(-3.6, -6.4, -4, 7.2, 6.8, 6.4, "face"), B(-2.2, -2.6, -6.2, 4.4, 2.8, 2.6, "muzzle"), B(-4.8, -7.4, -1.4, 9.6, 9.6, 4.4, "mane"), B(-3.8, -7.8, 2.2, 7.6, 12, 3, "mane")], kids=[
        *[twin(s, "ear" + n, (2.4, -7, -1.6), [(-.6, -2.8, -.6, 2.8, 3, 1.2, "ear")], (0, 0, .25)) for s, n in ((1, "_l"), (-1, "_r"))]])
    tail = P("tail", pivot=(0, 13.6, 2), rot=(-.5, 0, 0), boxes=[B(-.9, -.9, 0, 1.8, 1.8, 8, "fur")], kids=[P("tail2", pivot=(0, 0, 7.6), rot=(.7, 0, 0), boxes=[B(-.8, -.8, 0, 1.6, 1.6, 7, "fur"), B(-1.3, -1.3, 5.6, 2.6, 2.6, 3, "mane")])])
    body = P("body", pivot=(0, -3, 0), rot=(.16, 0, 0), boxes=[B(-5, -1, -3, 10, 7.6, 6, "chest"), B(-3.6, 6.6, -2.4, 7.2, 6, 4.8, "chest"), B(-4.2, 11.8, -2.8, 8.4, 3.4, 5.6, "belt"), B(-2.4, 15, -3, 4.8, 5, .8, "cloth")], kids=[tail])
    arms = pair("arm", (5, -2.4, -.4), [(0, -1.6, -1.9, 3.6, 7, 3.8, "fur"), (0, 5.4, -2.2, 3.8, 6.6, 4.2, "fur"), (-.2, 11.8, -2.6, 4, 2.6, 4.6, "paw"), (.3, 13.6, -3.6, .8, 2.4, 1, "bone"), (1.5, 13.6, -3.8, .8, 2.6, 1, "bone"), (2.7, 13.6, -3.6, .8, 2.4, 1, "bone")])
    return [head, body, *arms, *pair("leg", (2.4, 11, .4), [(-2, -.6, -2.5, 4, 6.6, 5, "fur"), (-1.4, 5.4, .4, 2.8, 5.4, 2.8, "fur"), (-1.8, 10.8, -3, 3.6, 2.2, 5.4, "paw")])]


def rollidillo():
    head = P("head", pivot=(0, 13, -8), boxes=[B(-3.6, -3.6, -6, 7.2, 5, 7, "face"), B(-2.8, -2.4, -10.4, 5.6, 3, 4.8, "snout"), B(-3, -4.6, -5, 6, 1.6, 6, "plate")], kids=[
        P("jaw", pivot=(0, 1.2, -1), rot=(.22, 0, 0), boxes=[B(-2.5, -.4, -8.6, 5, 1.8, 8.4, "jaw")]),
        *[twin(s, "ear" + n, (2.6, -4, .4), [(-.4, -3, -.5, 2, 3.4, 1, "horn")], (0, 0, .4)) for s, n in ((1, "_l"), (-1, "_r"))]])
    body = P("body", pivot=(0, 13, 0), boxes=[B(-6, -3, -8, 12, 8, 16, "hide"), B(-7.6, -5.6, -9, 15.2, 8.2, 5.4, "shell"), B(-8.2, -7, -4, 16.4, 9.8, 4.6, "shell"), B(-8.2, -7, .2, 16.4, 9.8, 4.6, "shell"), B(-7.4, -5.6, 4.4, 14.8, 8.4, 5, "shell")],
             kids=[P("spine", boxes=[B(-1, -9.4, z, 2, 3, 2.4, "horn", id=f"k{z}") for z in (-7, -2.6, 1.6)]),
                   P("tail", pivot=(0, -1, 9), rot=(-.35, 0, 0), boxes=[B(-2.2, -1.8, 0, 4.4, 3.6, 5, "shell"), B(-1.4, -1.2, 4.6, 2.8, 2.4, 6, "shell")])])
    ball = P("ball", pivot=(0, 14.5, 0), boxes=[B(-8.2, -6.4, -6.4, 16.4, 12.8, 12.8, "shell"), B(-6.8, -9.4, -5.4, 13.6, 18.8, 10.8, "shell"), B(-6.8, -5.4, -9.4, 13.6, 10.8, 18.8, "shell"), B(-6.8, -8, -8, 13.6, 16, 16, "shell"),
                                                *[B(-1, *q, 2, 2.6, 2.6, "horn", id=f"b{i}") for i, q in enumerate(((-11.4, -1.3), (8.8, -1.3), (-1.3, -11.4), (-1.3, 8.8)))]])
    legs = [p for n, z in (("fore", -5.4), ("hind", 5.4)) for p in pair(n, (5.4, 17, z), [(-2, -1, -2.2, 4, 5.4, 4.4, "hide"), (-2.2, 4.2, -3.2, 4.4, 2.8, 5.6, "claw")])]
    return [head, body, ball, *legs]


def doscadon():
    head = P("head", pivot=(0, -23, -13), boxes=[B(-5.4, -7, -5, 10.8, 9, 10, "face"), B(-4.4, -4.6, -13.6, 8.8, 5.4, 9, "snout"), B(-4, .6, -13, 8, 1.8, 8.6, "teeth"), B(-4.6, -11.4, -8.2, 9.2, 7, 9, "dome"), B(-3.6, -12.8, -6.8, 7.2, 1.8, 6.4, "dome")], kids=[
        P("jaw", pivot=(0, 1.4, 2), rot=(.3, 0, 0), boxes=[B(-4.6, 0, -14.6, 9.2, 3, 14.6, "jaw"), B(-3.6, -1.6, -14, 7.2, 1.8, 8, "teeth")])])
    neck = P("neck", pivot=(0, -14, -8), rot=(-.75, 0, 0), boxes=[B(-4.6, -4.6, -11, 9.2, 10, 12, "scales"), B(-1.2, -7, -8, 2.4, 3, 6, "horn")])
    tail = P("tail", pivot=(0, -3, 11), rot=(-.12, 0, 0), boxes=[B(-4.6, -4, 0, 9.2, 9, 11, "scales"), B(-1, -6.6, 2, 2, 3, 5, "horn")], kids=[
        P("tail2", pivot=(0, .4, 10.4), rot=(.08, 0, 0), boxes=[B(-3.2, -3, 0, 6.4, 6.4, 11, "scales")], kids=[P("tail3", pivot=(0, .2, 10.4), rot=(.12, 0, 0), boxes=[B(-1.9, -1.9, 0, 3.8, 3.8, 12, "scales")])])])
    body = P("body", pivot=(0, -9, 0), boxes=[B(-7.6, -8, -10, 15.2, 15, 12, "hull"), B(-6.6, -7, 1, 13.2, 12.6, 11, "hull"), B(-1.2, -10.8, -8, 2.4, 3.4, 5, "horn"), B(-1.2, -10.4, -1, 2.4, 3.4, 5, "horn"), B(-1.2, -9.6, 5.6, 2.4, 3, 4, "horn")],
             kids=[tail, *pair("arm", (7, 1.6, -8), [(-.6, -1, -1.6, 2.8, 5.6, 3.2, "scales"), (-.4, 3.8, -4.2, 2.4, 2.4, 4.6, "claw")])])
    return [head, neck, body, *pair("leg", (6.4, -5, 2), [(-2.6, -4.4, -5, 6.6, 15, 10.4, "scales"), (-1.6, 9.4, 0, 5, 14, 5.6, "scales"), (-2.6, 22.6, -8, 7, 6.4, 13, "claw")])]


def golem():
    head = P("head", pivot=(0, -14, -4), boxes=[B(-4, -7, -4.6, 8, 8, 8, "face"), B(-4.8, -8, -5.4, 9.6, 3, 9.4, "rock")], kids=[
        P("sprout", boxes=[B(-3.6, -9.4, -3.6, 7.2, 1.6, 6, "moss"), B(-.6, -13, -1, 1.2, 3.8, 1.2, "wood"), B(-2.4, -15.4, -2.6, 4.8, 3, 4.6, "moss")]),
        P("crown", boxes=[B(-1.2, -14.6, -1.4, 2.6, 7, 2.6, "gem"), B(2.2, -11.6, -.8, 1.8, 4.4, 1.8, "gem", id="c"), B(-4, -11.6, -.8, 1.8, 4.4, 1.8, None, share="c")])])
    body = P("body", pivot=(0, -4, 0), rot=(.1, 0, 0), boxes=[B(-11, -11, -6, 22, 12, 12, "chest"), B(-7.4, .8, -4.6, 14.8, 8, 9.2, "rock")], kids=[
        P("moss", boxes=[B(-11.6, -12.2, -5, 9.6, 3.4, 11.4, "moss"), B(4, -12, 1, 7.6, 2.6, 5.6, "moss")]),
        P("gems", boxes=[B(-8.6, -18, 1.6, 3.4, 8, 3.4, "gem"), B(-4.6, -16, 3.6, 2.6, 6, 2.6, "gem"), B(5.4, -16.6, 1.8, 3, 7, 3, "gem"), B(-1.4, -9, 5.6, 3.6, 3.6, 5, "gem")])])
    arms = pair("arm", (11.4, -12, -1), [(-.6, -3.4, -4, 8, 11, 8, "rock"), (.4, 7.4, -3.4, 6.4, 7, 6.8, "rock"), (-1.4, 14, -5, 9.8, 11, 10, "fist")])
    return [head, body, *arms, *pair("leg", (5, 6, 0), [(-3.8, -2, -4, 7.6, 10.6, 8, "rock"), (-4.4, 8.4, -5.6, 8.8, 9.6, 10.4, "fist")])]


def harpy():
    head = P("head", pivot=(0, 0, -.4), boxes=[B(-3.2, -6.6, -3.4, 6.4, 6.6, 6.4, "face"), B(-3.7, -7.4, -2.6, 7.4, 6.6, 6.6, "plume"), B(-3.6, -2.4, 2, 7.2, 6.4, 2.2, "plume"), B(-1, -10, -1.4, 2, 3.4, 5.4, "crest")], kids=[
        *[twin(s, "ear" + n, (3.2, -3.6, -.4), [(0, -1.2, -.4, 5, 1.8, .9, "skin")], (0, -.35, -.35)) for s, n in ((1, "_l"), (-1, "_r"))]])
    body = P("body", pivot=(0, 0, 0), boxes=[B(-3.4, 0, -2.2, 6.8, 6, 4.4, "feather"), B(-2.8, 6, -1.9, 5.6, 4.6, 3.8, "feather"), B(-4.2, -.8, -2.8, 8.4, 2.6, 5.4, "ruff"), B(-3.6, 9, -2.5, 7.2, 3, 5, "ruff")], kids=[
        P("tail", pivot=(0, 10, 1.6), rot=(-.5, 0, 0), boxes=[B(-3.2, -.3, 0, 6.4, .7, 9, "vane"), B(-1.6, -.9, 0, 3.2, .7, 11, "vane")])])
    wings = pair("arm", (3.4, 1.4, 0), [(0, -1.1, -1.1, 8, 2.2, 2.2, "feather"), (0, 0, -.4, 8, 8, .9, "vane")],
                 lambda s: [twin(s, "wing2", (8, 0, 0), [(0, -.9, -.9, 9, 1.8, 1.8, "feather"), (0, 0, -.35, 13, 10, .8, "vane")])])
    return [head, body, *wings, *pair("leg", (1.8, 11, 0), [(-1.7, -.6, -1.9, 3.4, 6, 3.8, "ruff"), (-.7, 5, -.7, 1.4, 6.4, 1.4, "talon"), (-1.8, 11, -3, 3.6, 1.6, 5, "talon")])]


def wyvern():
    jaw = P("jaw", pivot=(0, .6, 0), rot=(.25, 0, 0), boxes=[B(-2.6, 0, -10.6, 5.2, 1.8, 10.6, "jaw"), B(-2.2, -1.1, -10.2, 4.4, 1.2, 6, "teeth")])
    head = P("head", pivot=(0, -1, -11), rot=(.55, 0, 0), boxes=[B(-3.8, -4.4, -5, 7.6, 5.8, 7, "face"), B(-3, -2.8, -11.4, 6, 3.4, 6.6, "snout"), B(-2.4, .4, -11, 4.8, 1.4, 6, "teeth")], kids=[
        jaw, *[twin(s, "horn" + n, (2.6, -3.6, 1), [(-.9, -1, 0, 1.8, 1.8, 6.4, "horn")], (.45, .3, 0)) for s, n in ((1, "_l"), (-1, "_r"))]])
    neck = P("neck", pivot=(0, 4, -9), rot=(-.45, 0, 0), boxes=[B(-3.2, -3.2, -12, 6.4, 6.4, 13, "belly"), B(-.8, -5.6, -9.4, 1.6, 2.8, 3, "spine"), B(-.8, -5.6, -4.4, 1.6, 2.8, 3, "spine"), B(-3.7, -3.7, -10.6, 7.4, 7.4, 2, "collar")], kids=[head])
    tail = P("tail", pivot=(0, -1, 9.6), rot=(-.1, 0, 0), boxes=[B(-3, -2.6, 0, 6, 5.6, 9, "belly"), B(-.8, -5, 1.6, 1.6, 2.8, 3, "spine")], kids=[
        P("tail2", pivot=(0, 0, 8.6), rot=(.05, 0, 0), boxes=[B(-2.1, -1.9, 0, 4.2, 4, 9, "belly"), B(-.7, -3.8, 2, 1.4, 2.2, 2.6, "spine")], kids=[
            P("tail3", pivot=(0, 0, 8.6), rot=(.08, 0, 0), boxes=[B(-1.3, -1.2, 0, 2.6, 2.6, 10, "belly"), B(-2.8, -.4, 8.4, 5.6, .9, 5, "spine")])])])
    body = P("body", pivot=(0, 6, 0), boxes=[B(-5.4, -5, -10, 10.8, 10, 11, "belly"), B(-4.6, -4.2, .6, 9.2, 8.4, 9.6, "belly"), *[B(-.9, -8, z, 1.8, 3.4, 3.2, "spine") for z in (-8.6, -3.6)], B(-.9, -7, 2.4, 1.8, 3.2, 3.2, "spine")], kids=[tail])
    wings = pair("wing", (5, 2.4, -6), [(0, -1.4, -1.4, 14, 2.8, 2.8, "scales"), (0, -.2, 1, 14, .6, 15, "web")],
                 lambda s: [twin(s, "wing2", (14, 0, 0), [(0, -1, -1, 17, 2, 2, "scales"), (0, -.15, .8, 17, .5, 15, "web"), (-.8, -1, -4, 1.8, 1.8, 3.4, "talon")])])
    return [neck, body, *wings, *pair("leg", (4.4, 9, 4), [(-2.2, -2.4, -3.2, 4.6, 8, 6.6, "scales"), (-1.4, 5, .4, 3, 7.4, 3.2, "scales"), (-2.4, 12, -4.6, 5, 3, 7.6, "talon")])]


def sea_serpent():
    head = P("head", pivot=(0, 14, -13), boxes=[B(-4.4, -5, -6, 8.8, 8, 8, "face"), B(-3.4, -3, -13.4, 6.8, 4, 8, "snout"), B(-2.8, .9, -13, 5.6, 1.4, 7, "teeth")], kids=[
        P("jaw", pivot=(0, 1.6, 0), rot=(.25, 0, 0), boxes=[B(-3, 0, -12.8, 6, 2, 13, "jaw")]),
        P("crest", boxes=[B(-.5, -11, -3, 1, 6.4, 9, "fin")]),
        *[twin(s, "gill" + n, (4.2, -1, .4), [(0, -3.4, -.4, 6.4, 7, .8, "fin")], (0, -.7, 0)) for s, n in ((1, "_l"), (-1, "_r"))]])
    end = P("tail3", pivot=(0, 0, 10.6), boxes=[B(-1.8, -1.8, 0, 3.6, 3.6, 10, "hull"), B(-.4, -5.4, 5, .8, 11, 9, "fin")])
    for i, (w, l) in enumerate(((5.2, 11), (6.6, 12), (7.6, 12))):
        name = ("tail2", "tail", "coil")[i]
        end = P(name, pivot=(0, 0, (11.6, 11.6, 9.6)[i]), boxes=[B(-w / 2, -w / 2, 0, w, w, l, "hull"), B(-.4, -w / 2 - 3.6, 1.6, .8, 4, l - 3, "fin")], kids=[end])
    body = P("body", pivot=(0, 14, -11), boxes=[B(-4, -4, 0, 8, 8, 10.4, "hull"), B(-.4, -8, 2, .8, 4.4, 7, "fin")], kids=[end, *pair("fin", (3.8, 1, 3), [(0, -.4, -1, 9, .8, 6, "fin")])])
    return [head, body]


def legs(rows):
    """Pairs of jointed legs that reach out sideways. rows: name, z, turn about y, reach."""
    out = []
    for name, z, turn, w in rows:
        for s, tail in ((1, "_l"), (-1, "_r")):
            out.append(twin(s, name + tail, (w, 16, z), [(0, -1, -1, 6, 2, 2, "shell")], (0, turn, -.45), [
                twin(s, name + "b" + tail, (5.6, 0, 0), [(-.8, -.4, -.8, 1.6, 11.6, 1.6, "shell")], (0, 0, .3))]))
    return out


def dire_wolf():
    head = P("head", pivot=(0, 10, -8), boxes=[B(-3.4, -3.8, -5, 6.8, 6.6, 6.4, "face"), B(-2, -.8, -9.4, 4, 2.4, 4.6, "muzzle"), B(-4.4, -4.6, -.6, 8.8, 9.4, 4.6, "mane")], kids=[
        P("jaw", pivot=(0, 1.8, -4), rot=(.15, 0, 0), boxes=[B(-1.7, -.2, -5, 3.4, 1.2, 5.4, "jaw")]),
        *[twin(s, "ear" + n, (2.2, -3.6, -1.6), [(-1, -3.6, -.5, 2.2, 3.8, 1, "ear")], (0, 0, .18)) for s, n in ((1, "_l"), (-1, "_r"))]])
    tail = P("tail", pivot=(0, -2, 8), rot=(-.7, 0, 0), boxes=[B(-1.4, -1.4, 0, 2.8, 2.8, 5, "fur")], kids=[P("tail2", pivot=(0, 0, 4.4), rot=(.3, 0, 0), boxes=[B(-2, -2, 0, 4, 4, 8, "mane")])])
    body = P("body", pivot=(0, 11.6, 0), boxes=[B(-4, -4, -8, 8, 8.4, 8, "fur"), B(-3.3, -3.4, 0, 6.6, 6.8, 8.6, "fur"), B(-4.8, -5.2, -8.6, 9.6, 8.4, 5, "mane"), B(-1.4, -5, -3.6, 2.8, 2, 9, "mane")], kids=[tail])
    paws = [p for n, z in (("fore", -5.6), ("hind", 6)) for p in pair(n, (2.6, 14, z), [(-1.5, -1.2, -1.7, 3, 6, 3.4, "fur"), (-1.1, 4.4, -1, 2.2, 4, 2.2, "fur"), (-1.4, 8, -2.2, 2.8, 2, 3.6, "paw")])]
    return [head, body, *paws]


def giant_scorpion():
    head = P("head", pivot=(0, 15.4, -8), boxes=[B(-4, -2.2, -4, 8, 4.2, 5, "face"), B(-2.4, .4, -6, 4.8, 1.8, 2.4, "horn")])
    end = P("sting", pivot=(0, 0, 6.8), rot=(1.05, 0, 0), boxes=[B(-2, -2, 0, 4, 4, 4.4, "shell"), B(-.7, -.7, 4, 1.4, 1.4, 4.4, "horn")])
    for i, (w, turn) in enumerate(((3, 1), (3.6, .75), (4.2, .6))): end = P(("tail3", "tail2", "tail")[i], pivot=(0, 0, 6.8) if i < 2 else (0, -1, 9), rot=(turn, 0, 0), boxes=[B(-w / 2, -w / 2, 0, w, w, 7.2, "shell")], kids=[end])
    body = P("body", pivot=(0, 15.4, 0), boxes=[B(-5, -2.8, -8, 10, 5.4, 5.6, "shell"), B(-5.8, -3.4, -2.6, 11.6, 6.2, 5.2, "shell"), B(-5, -3, 2.4, 10, 5.4, 4.2, "shell"), B(-3.6, -2.4, 6.4, 7.2, 4.4, 3.2, "shell")], kids=[end])
    claws = pair("arm", (4.6, 15.6, -8), [(-.6, -1.2, -6.4, 2.6, 2.6, 7, "shell"), (-1.4, -2.2, -13.4, 4.8, 4.4, 7.4, "shell")],
                 lambda s: [twin(s, "pinch" + ("_l" if s > 0 else "_r"), (0, 0, -13), [(-1.2, -1.2, -6, 1.6, 2.6, 6.4, "horn"), (1.8, -1.2, -5.4, 1.6, 2.6, 5.8, "horn")])])
    return [head, body, *claws, *legs((("leg1", -5, .5, 4.6), ("leg2", -1, .1, 5.2), ("leg3", 3, -.35, 4.8), ("leg4", 6, -.75, 4)))]


def horned_toad():
    head = P("head", pivot=(0, 12, -5), boxes=[B(-6.4, -5, -6.6, 12.8, 5.6, 8.6, "face"), B(-6.7, .2, -6.9, 13.4, 1, 8.6, "teeth")], kids=[
        P("jaw", pivot=(0, 1.2, 1.4), rot=(.08, 0, 0), boxes=[B(-6, 0, -8, 12, 3.8, 9, "belly")]),
        *[twin(s, "horn" + n, (3.8, -4.6, -3), [(-2, -2.6, -2, 4, 3.4, 4, "eyeball"), (-.8, -5.6, .6, 1.6, 4, 1.6, "horn")], (-.1, 0, .15)) for s, n in ((1, "_l"), (-1, "_r"))]])
    body = P("body", pivot=(0, 13, 1), rot=(-.18, 0, 0), boxes=[B(-7, -5.4, -5.4, 14, 11.4, 9.6, "hull"), B(-5.8, -4, 4, 11.6, 9.6, 6, "hull"), *[B(x, y, z, 2.6, 1.6, 2.6, "wart", id=f"w{i}") for i, (x, y, z) in enumerate(((-5, -6.4, -3), (1.4, -6.6, -1), (-2.4, -6.4, 1.4), (3.4, -5, 4.6), (-4.6, -5, 5.4)))]])
    fore = pair("fore", (6, 16, -4), [(-1.4, -1, -1.6, 3.2, 6.4, 3.2, "scales"), (-2, 5.2, -4, 4.6, 2.8, 5.4, "claw")])
    hind = pair("hind", (6, 14, 5), [(-1.6, -2, -5, 4.6, 6, 9.6, "scales"), (-1, 3.4, 1, 3.2, 4.6, 3.4, "scales"), (-1.8, 7.4, -6.4, 5, 2.6, 10, "claw")])
    return [head, body, *fore, *hind]


def reef_crab():
    head = P("head", pivot=(0, 11.6, -6), boxes=[B(-4, -1.6, -3, 8, 4, 3.6, "face")], kids=[
        *[twin(s, "eye" + n, (2.2, -1.4, -2), [(-.5, -4, -.5, 1, 4, 1, "shell"), (-1.2, -6, -1.2, 2.4, 2.4, 2.4, "eyeball")], (0, 0, .15)) for s, n in ((1, "_l"), (-1, "_r"))]])
    body = P("body", pivot=(0, 11.6, 0), boxes=[B(-9, -3, -6, 18, 6, 12, "shell"), B(-7.4, -5.6, -4.6, 14.8, 3, 9.4, "shell"), B(-8, 2.6, -5, 16, 2, 10, "belly"),
                                                  *[B(x, -8.4, z, 2, 3.4, 2, "horn", id=f"n{i}") for i, (x, z) in enumerate(((-5, -2), (-1, 1), (3, -2.4)))], B(2.4, -8.6, 1.4, 4, 3.4, 3, "gem")])
    claws = pair("arm", (8.4, 12, -4), [(-1, -1.6, -7, 3.6, 3.6, 7.6, "shell"), (-2, -3.4, -15.4, 6.6, 6.4, 9, "shell")],
                 lambda s: [twin(s, "pinch" + ("_l" if s > 0 else "_r"), (1.2, 0, -15), [(-2.8, -3, -5.4, 5.4, 2.4, 6, "horn"), (-2.4, 1, -4.4, 4.6, 1.8, 5, "horn")])])
    return [head, body, *claws, *legs((("leg1", -2.4, .3, 8.2), ("leg2", 1, -.05, 8.4), ("leg3", 4, -.4, 8)))]


def mandragora():
    head = P("head", pivot=(0, 5, 0), boxes=[B(-4.4, -8, -4, 8.8, 8, 8, "face")], kids=[
        P("petals", pivot=(0, -7.4, 0), boxes=[B(-1.8, -3, -1.8, 3.6, 3, 3.6, "bud")], kids=[
            P(f"petal{i}", rot=(0, i * 1.2566, 0), kids=[P(f"petal{i}b", rot=(.5, 0, 0), boxes=[B(-3, -1, 0, 6, 1, 10, "petal", **({"id": "pt"} if i == 0 else {"share": "pt"}))])]) for i in range(5)])])
    body = P("body", pivot=(0, 5, 0), boxes=[B(-2.4, 0, -2, 4.8, 6, 4, "bark"), B(-3.8, 5.4, -3, 7.6, 5.4, 6, "bark"), B(-4.4, -.8, -3.4, 8.8, 1.6, 6.8, "leaf")], kids=[
        *[twin(s, "frond" + n, (3, 1, 1.6), [(0, -.4, -2.4, 9, .8, 4.8, "leaf")], (0, -.5, -.5)) for s, n in ((1, "_l"), (-1, "_r"))]])
    arms = pair("arm", (3.6, 6.4, 0), [(-.4, -1, -1.2, 4, 2.4, 2.4, "bark"), (2, .8, -1, 2, 7, 2, "bark"), (1.2, 7.4, -1.6, 3.6, 3, 3.6, "root")])
    return [head, body, *arms, *pair("leg", (2.2, 15.4, 0), [(-1.5, -.6, -1.5, 3, 5.4, 3, "bark"), (-2.2, 4.4, -2.8, 4.4, 4.2, 5, "root")])]


def iron_boar():
    head = P("head", pivot=(0, 10.4, -9), rot=(.12, 0, 0), boxes=[B(-4.8, -5.2, -6.6, 9.6, 9.6, 8.6, "face"), B(-2.9, -1, -12, 5.8, 4.8, 6, "muzzle"), B(-1.8, -7.6, -5, 3.6, 3.4, 9, "mane")], kids=[
        *[twin(s, "tusk" + n, (2.8, 2.4, -9), [(0, -1, -1, 3, 2, 2, "horn"), (1.8, -5, -1.6, 1.6, 4.8, 1.8, "horn"), (1.6, -7, -2.6, 1.2, 2.6, 1.4, "horn")], (0, .15, .1)) for s, n in ((1, "_l"), (-1, "_r"))],
        *[twin(s, "ear" + n, (4, -4.6, .4), [(-.6, -3, -.6, 3, 3.8, 1.2, "ear")], (0, 0, .5)) for s, n in ((1, "_l"), (-1, "_r"))]])
    body = P("body", pivot=(0, 11, 0), boxes=[B(-6.6, -7, -9, 13.2, 13, 10, "fur"), B(-5.6, -5.4, .6, 11.2, 11, 9.6, "fur"), B(-1.8, -9.6, -9, 3.6, 3.4, 16, "mane")], kids=[
        P("plates", boxes=[B(-7.4, -7.8, -7.6, 14.8, 7, 6, "plate"), B(-6.4, -6.2, 2, 12.8, 6, 5.6, "plate")]),
        P("tail", pivot=(0, -3, 10), rot=(-.9, 0, 0), boxes=[B(-.6, -.6, 0, 1.2, 1.2, 5, "fur"), B(-1.2, -1.2, 4, 2.4, 2.4, 2.8, "mane")])])
    trotters = [p for n, z in (("fore", -5.6), ("hind", 6.6)) for p in pair(n, (4, 15.6, z), [(-2, -1.4, -2.2, 4, 6.4, 4.4, "fur"), (-1.6, 4.8, -1.6, 3.2, 3.8, 3.4, "hoof")])]
    return [head, body, *trotters]


def crystal_beetle():
    head = P("head", pivot=(0, 14, -9), boxes=[B(-4, -3, -5, 8, 6, 6, "face"), B(-1.4, -4.4, -7.4, 2.8, 3, 3, "horn"), B(-1.2, -9.6, -10, 2.4, 6.4, 3, "gem"), B(-2.6, -11, -10.6, 5.2, 2.2, 2.4, "gem")], kids=[
        *[twin(s, "mandible" + n, (1.8, 1.6, -5), [(0, -.8, -4.6, 1.8, 1.8, 5, "horn")], (0, -.25, 0)) for s, n in ((1, "_l"), (-1, "_r"))]])
    body = P("body", pivot=(0, 14, 0), boxes=[B(-6.4, -5, -9, 12.8, 8.4, 6, "shell"), B(-7.6, -7, -3.2, 15.2, 10, 7.2, "shell"), B(-6.4, -6, 3.8, 12.8, 8.6, 5.4, "shell"), B(-5.6, 2.6, -8, 11.2, 2, 16, "belly")], kids=[
        P("gems", boxes=[B(-5.4, -13.4, -1.6, 3.2, 7.6, 3.2, "gem"), B(-1.4, -16.4, .4, 3.6, 10, 3.6, "gem"), B(3, -12.4, -1, 3, 6.4, 3, "gem"), B(-3.8, -11.4, 4.4, 2.6, 6, 2.6, "gem"), B(1.6, -11.6, 4.8, 3, 6.4, 3, "gem")])])
    return [head, body, *legs((("leg1", -6, .5, 5.6), ("leg2", 0, 0, 6.6), ("leg3", 5.6, -.5, 5.6)))]


def ogre():
    head = P("head", pivot=(0, -15, -4), boxes=[B(-5, -8, -5, 10, 9, 9, "face"), B(-4, -1.6, -6.4, 8, 3.6, 4, "snout2"), B(-1.6, -9.6, -3, 3.2, 2.4, 7, "mane")], kids=[
        *[twin(s, "tusk" + n, (2.4, -.4, -6.6), [(-.6, -3.4, -.7, 1.4, 4, 1.4, "horn")], (0, 0, .12)) for s, n in ((1, "_l"), (-1, "_r"))],
        *[twin(s, "horn" + n, (3.6, -7.4, -2), [(-1, -4.6, -1.2, 2.4, 5, 2.4, "horn")], (0, 0, .45)) for s, n in ((1, "_l"), (-1, "_r"))],
        *[twin(s, "ear" + n, (4.8, -4, 0), [(0, -1.2, -.6, 5, 2.6, 1.2, "ear")], (0, -.3, .1)) for s, n in ((1, "_l"), (-1, "_r"))]])
    body = P("body", pivot=(0, -14, 0), rot=(.12, 0, 0), boxes=[B(-10, -2, -5.6, 20, 11, 11.4, "chest"), B(-9.4, 8.6, -7.4, 18.8, 11.4, 14, "belly"), B(-10.4, -3, -6, 6, 13, 12.2, "strap")])
    loin = P("loin", pivot=(0, 5, .8), boxes=[B(-9.6, -1.4, -6.6, 19.2, 3.4, 13, "belt"), B(-7, 1.6, -6.4, 14, 7.6, 1.6, "rag"), B(-7, 1.6, 4.4, 14, 7.6, 1.6, "rag")])
    club = lambda s: [] if s > 0 else [P("club", pivot=(-3.4, 19, -1), rot=(-1.25, 0, 0), boxes=[B(-1.3, -4, -1.3, 2.6, 12, 2.6, "wood"), B(-3.2, 7, -3.2, 6.4, 13, 6.4, "wood"), B(-3.7, 10, -3.7, 7.4, 2, 7.4, "steel"), B(-3.7, 15.6, -3.7, 7.4, 2, 7.4, "steel"),
                                                                                                *[B(x, 12.6, z, w, 1.8, d, "bone", id=f"s{i}") for i, (x, z, w, d) in enumerate(((-5.2, -.9, 2.2, 1.8), (3, -.9, 2.2, 1.8), (-.9, -5.2, 1.8, 2.2), (-.9, 3, 1.8, 2.2)))]])]
    arms = pair("arm", (10, -12.6, -.6), [(-.6, -3, -3.4, 7.4, 11, 7, "hide2"), (0, 7.6, -3, 6.2, 8.4, 6.2, "hide2"), (-.6, 15.4, -3.8, 7.2, 5.4, 7.4, "fist")], club)
    return [head, body, loin, *arms, *pair("leg", (5, 9, .6), [(-4, -1.4, -4, 8, 9.4, 8.4, "hide2"), (-4.4, 7.6, -5.8, 8.6, 7.4, 10.2, "claw")])]


# ---------------------------------------------------------------- the paint

COATS = {
    "goblin": dict(field=dict(main=(236, 150, 172), alt=(250, 214, 220), mark=(176, 74, 112), cloth=(96, 82, 128), eye=(70, 160, 90)),
                   horned=dict(main=(150, 92, 158), alt=(214, 176, 206), mark=(84, 40, 96), cloth=(84, 66, 48), eye=(240, 190, 50))),
    "lizardman": dict(spiked=dict(main=(74, 118, 84), alt=(206, 196, 146), mark=(44, 78, 62), cloth=(122, 58, 42), eye=(250, 190, 50)),
                      crocodile=dict(main=(122, 128, 66), alt=(224, 210, 160), mark=(82, 84, 42), cloth=(58, 74, 108), eye=(230, 110, 50))),
    "sand_beast": dict(desert=dict(main=(188, 140, 92), alt=(224, 190, 140), mark=(116, 110, 112), cloth=(128, 74, 56), eye=(250, 90, 40)),
                       canyon=dict(main=(164, 88, 62), alt=(214, 148, 108), mark=(94, 74, 74), cloth=(82, 92, 74), eye=(255, 200, 60))),
    "weretiger": dict(tawny=dict(main=(230, 162, 74), alt=(248, 232, 200), mark=(84, 48, 30), mane=(246, 240, 226), cloth=(70, 84, 120), eye=(110, 210, 120)),
                      snow=dict(main=(216, 226, 238), alt=(250, 252, 255), mark=(92, 112, 146), mane=(170, 192, 222), cloth=(132, 52, 60), eye=(90, 190, 250)),
                      dusk=dict(main=(98, 90, 122), alt=(190, 180, 206), mark=(44, 38, 62), mane=(52, 46, 70), cloth=(150, 118, 58), eye=(250, 210, 70))),
    "rollidillo": dict(jungle=dict(main=(150, 112, 78), alt=(222, 192, 146), mark=(96, 122, 84), eye=(240, 180, 40)),
                       dune=dict(main=(190, 152, 106), alt=(236, 214, 170), mark=(178, 112, 66), eye=(230, 80, 50))),
    "doscadon": dict(tenrou=dict(main=(96, 134, 96), alt=(222, 206, 154), mark=(52, 84, 74), dome=(50, 44, 66), eye=(250, 200, 50)),
                     rust=dict(main=(172, 98, 66), alt=(232, 200, 156), mark=(112, 56, 48), dome=(40, 38, 48), eye=(170, 230, 90))),
    "golem": dict(stone=dict(main=(142, 144, 142), alt=(116, 158, 78), mark=(94, 96, 98), glow=(140, 236, 150)),
                  lacrima=dict(main=(176, 180, 204), alt=(172, 108, 226), mark=(122, 124, 156), glow=(110, 232, 250)),
                  ash=dict(main=(74, 68, 74), alt=(252, 132, 44), mark=(46, 42, 50), glow=(255, 176, 60)),
                  frost=dict(main=(168, 200, 226), alt=(226, 244, 255), mark=(112, 150, 192), glow=(90, 170, 255))),
    "harpy": dict(black=dict(main=(58, 54, 72), alt=(236, 236, 244), mark=(34, 30, 44), skin=(222, 188, 168), plume=(40, 36, 54), eye=(226, 70, 80)),
                  green=dict(main=(82, 158, 104), alt=(248, 196, 84), mark=(46, 100, 80), skin=(232, 200, 170), plume=(206, 88, 62), eye=(120, 80, 200))),
    "wyvern": dict(green=dict(main=(84, 146, 74), alt=(240, 236, 214), mark=(50, 98, 58), spine=(240, 142, 44), web=(150, 178, 88), eye=(250, 220, 70)),
                   blizzard=dict(main=(232, 238, 246), alt=(252, 252, 255), mark=(172, 192, 216), spine=(48, 48, 60), web=(196, 214, 236), eye=(90, 170, 250)),
                   dusk=dict(main=(146, 82, 72), alt=(238, 210, 172), mark=(96, 46, 52), spine=(240, 196, 92), web=(204, 130, 84), eye=(150, 240, 130))),
    "sea_serpent": dict(sunlit=dict(main=(58, 160, 178), alt=(242, 232, 190), mark=(32, 104, 140), web=(250, 150, 96), eye=(255, 214, 80)),
                        storm=dict(main=(62, 78, 108), alt=(190, 202, 214), mark=(38, 46, 74), web=(120, 92, 178), eye=(120, 250, 220))),
    "dire_wolf": dict(frost=dict(main=(176, 200, 224), alt=(244, 250, 255), mark=(84, 112, 150), mane=(236, 244, 252), eye=(80, 200, 255)),
                      ember=dict(main=(84, 62, 62), alt=(206, 128, 84), mark=(46, 32, 36), mane=(236, 104, 44), eye=(255, 214, 70)),
                      shade=dict(main=(74, 78, 98), alt=(176, 178, 196), mark=(38, 40, 56), mane=(46, 48, 66), eye=(250, 210, 90))),
    "giant_scorpion": dict(sand=dict(main=(206, 160, 92), alt=(244, 218, 158), mark=(178, 124, 62), eye=(240, 70, 50)),
                           red=dict(main=(166, 62, 48), alt=(232, 146, 96), mark=(138, 44, 42), eye=(250, 220, 80))),
    "horned_toad": dict(green=dict(main=(98, 152, 74), alt=(236, 222, 156), mark=(58, 104, 58), eye=(250, 176, 50)),
                        violet=dict(main=(128, 92, 164), alt=(232, 200, 226), mark=(78, 54, 116), eye=(140, 240, 160))),
    "reef_crab": dict(coral=dict(main=(228, 104, 78), alt=(255, 176, 190), mark=(212, 82, 66), eye=(60, 60, 80)),
                      storm=dict(main=(72, 96, 138), alt=(130, 226, 226), mark=(58, 78, 122), eye=(250, 220, 90))),
    "mandragora": dict(rose=dict(main=(150, 116, 78), alt=(240, 116, 160), mark=(96, 66, 46), leaf=(96, 160, 72), eye=(255, 214, 80)),
                       ghost=dict(main=(110, 104, 124), alt=(170, 214, 255), mark=(66, 60, 84), leaf=(72, 122, 126), eye=(130, 240, 255)),
                       ember=dict(main=(122, 78, 58), alt=(255, 172, 62), mark=(72, 42, 36), leaf=(150, 142, 54), eye=(255, 90, 60))),
    "iron_boar": dict(bristle=dict(main=(124, 86, 62), alt=(206, 160, 130), mark=(148, 150, 160), mane=(66, 44, 38), eye=(240, 80, 50)),
                      frost=dict(main=(150, 156, 170), alt=(222, 214, 214), mark=(104, 134, 170), mane=(232, 238, 246), eye=(90, 180, 250))),
    "crystal_beetle": dict(amethyst=dict(main=(84, 66, 120), alt=(196, 124, 242), mark=(74, 58, 112), eye=(255, 220, 90)),
                           azure=dict(main=(52, 90, 118), alt=(110, 222, 250), mark=(44, 80, 110), eye=(255, 150, 90))),
    "ogre": dict(moss=dict(main=(122, 148, 86), alt=(198, 204, 142), mark=(74, 92, 58), mane=(56, 46, 40), cloth=(110, 72, 48), eye=(250, 210, 70)),
                 clay=dict(main=(190, 122, 92), alt=(234, 186, 148), mark=(128, 74, 62), mane=(224, 214, 196), cloth=(70, 78, 102), eye=(110, 210, 250))),
}


def painters(kind, q):
    main, alt, mark = q["main"], q["alt"], q["mark"]
    get = lambda k, d: q.get(k, d)

    def scaly(c, belly=None):
        def go(t, b):
            fs = t.box(b, c, 4)
            for k, f in fs.items():
                for y in range(2, f[3] - 2, 5):
                    for x in range((y // 5 % 2) * 3 + 1, f[2] - 3, 6): t.at(f, x, y, 4, 1, shade(c, .74)), t.at(f, x + 1, y + 1, 2, 1, shade(c, 1.16))
                if k in ("top", "back"):
                    for i in range(max(1, f[2] * f[3] // 700)): t.disc(f, t.rng.randrange(3, max(4, f[2] - 2)), t.rng.randrange(3, max(4, f[3] - 2)), 3.2, mark)
            for k in ("right", "left"):
                f = fs[k]
                for x in range(4, f[2] - 3, 11): t.at(f, x, 1, 4, max(3, f[3] // 3), mark, 3)
            if belly:
                f = fs["bottom"] if b.d > b.h else fs["front"]
                t.at(f, 3, 1, f[2] - 6, f[3] - 2, belly, 3)
                for y in range(3, f[3] - 1, 6): t.at(f, 3, y, f[2] - 6, 1, shade(belly, .72))
            return fs
        return go

    def furry(c, spots=None):
        def go(t, b):
            fs = t.box(b, c, 5)
            for f in fs.values():
                t.fur(f, c, 60 * f[2] * f[3] // 1200 + 8)
                for x in range(1, f[2] - 2, 3): t.at(f, x, f[3] - 3 - (x * 7) % 4, 1, 3, shade(c, .7))
            for k in ("back", "right", "left", "top"):
                f = fs[k]
                if spots == "dots":
                    for i in range(max(1, f[2] * f[3] // 220)): t.disc(f, t.rng.randrange(2, max(3, f[2] - 1)), t.rng.randrange(2, max(3, f[3] - 1)), 2.1, mark)
                if spots == "rings":
                    for i in range(max(1, f[2] * f[3] // 260)):
                        x, y = t.rng.randrange(3, max(4, f[2] - 2)), t.rng.randrange(3, max(4, f[3] - 2))
                        t.disc(f, x, y, 3.2, mark), t.disc(f, x, y, 1.6, shade(c, .92))
            return fs
        return go

    def rocky(c, glow=None):
        def go(t, b):
            fs = t.box(b, c, 6)
            for f in fs.values():
                for i in range(max(2, f[2] * f[3] // 300)):
                    x, y = t.rng.randrange(1, max(2, f[2] - 5)), t.rng.randrange(1, max(2, f[3] - 4))
                    w, h = t.rng.randrange(4, 10), t.rng.randrange(3, 7)
                    t.at(f, x, y, w, h, shade(c, t.rng.choice((.86, 1.12))), 4), t.at(f, x, y + h, w, 1, shade(c, .6))
                x, y = f[2] * .2, 0
                while y < f[3] - 3 and f[2] > 12:                                                                    # a crack from top to bottom, alight from within
                    nx, ny = max(2, min(f[2] - 3, x + t.rng.randrange(-5, 8))), y + t.rng.randrange(3, 8)
                    t.line(f, x, y, nx, ny, shade(c, .4), 2)
                    if glow: t.line(f, x, y, nx, ny, glow)
                    x, y = nx, ny
            return fs
        return go

    def feathers(c, tip=None):
        def go(t, b):
            fs = t.box(b, c, 4)
            for f in fs.values():
                for y in range(1, f[3] - 1, 5):
                    for x in range((y // 5 % 2) * 2, f[2], 5): t.at(f, x, y, 4, 3, shade(c, 1.12)), t.at(f, x + 1, y + 3, 2, 1, shade(c, .62))
            return fs
        return go

    def vane(t, b):
        fs = t.box(b, main, 4)
        for k in ("front", "back") if b.h > b.d else ("top", "bottom"):
            f = fs[k]
            t.at(f, 0, f[3] // 2, f[2], f[3], alt, 4), t.at(f, 0, f[3] // 2 - 1, f[2], 2, mark)
            for x in range(0, f[2], 7):
                t.at(f, x, 3, 1, f[3], shade(main, .5)), t.at(f, x + 3, f[3] // 2, 1, f[3], shade(alt, .8))
                t.hole(f, x, f[3] - 4, 1, 5), t.hole(f, x + 1, f[3] - 2, 1, 3), t.hole(f, x + 6, f[3] - 3, 1, 4)

    def web(t, b):
        c = get("web", alt)
        fs = t.box(b, c, 4)
        for k in ("top", "bottom"):
            f = fs[k]
            for i in range(4): t.line(f, 0 if k == "top" else f[2] - 1, 2, f[2] * (i + 1) // 4 - 2, f[3] - 2, shade(c, .6), 2)
            for x in range(f[2]):                                                                                    # torn along the hem
                n = 2 + abs((x * 2) % 34 - 17) // 3 + (x * 13) % 3
                t.hole(f, x, f[3] - n if k == "top" else 0, 1, n)
        for k in ("back",): t.hole(fs[k], 0, 0, 99, 9)

    def fin(t, b):
        c = q.get("web", alt)
        fs = t.box(b, c, 4)
        for k in ("right", "left") if b.w < 2 else ("top", "bottom") if b.h < 2 else ("front", "back"):
            f = fs[k]
            for x in range(1, f[2], 6): t.line(f, x, 0, x, f[3], shade(c, .62), 2)
            for x in range(f[2]): t.hole(f, x, 0, 1, abs(x % 12 - 6))

    def eyes(f, t, y, w=7, h=6, gap=5, c=None, brow=True):
        mid = f[2] // 2
        for s in (-1, 1):
            x = mid + (gap if s > 0 else -gap - w)
            t.at(f, x - 1, y - 1, w + 2, h + 2, INK), t.at(f, x, y, w, h, (252, 246, 230))
            t.at(f, x + (0 if s > 0 else w - 4), y + 1, 4, h - 1, c or q["eye"]), t.at(f, x + (1 if s > 0 else w - 3), y + 2, 2, h - 3, INK)
            if brow: t.line(f, x - 1 if s < 0 else x + w, y - 4, x + w if s < 0 else x - 1, y - 1, shade(main, .45), 2)

    def face(t, b):
        if kind == "golem":
            fs = rocky(main)(t, b)
            f = fs["front"]
            for x in (6, f[2] - 12): t.at(f, x - 1, 14, 8, 6, INK), t.at(f, x, 15, 6, 4, q["glow"]), t.at(f, x + 1, 16, 3, 2, (255, 255, 250))
            for x in range(6, f[2] - 6, 5): t.at(f, x, 24, 3, 3, INK)
            return
        if kind == "harpy":
            fs = t.box(b, q["skin"], 2)
            f = fs["front"]
            for ex, s in ((4, 1), (15, -1)): t.at(f, ex, 12, 7, 6, INK), t.at(f, ex + 1, 13, 5, 4, (250, 246, 240)), t.at(f, ex + (2 if s > 0 else 1), 13, 3, 4, q["eye"]), t.at(f, ex + (3 if s > 0 else 1), 14, 1, 2, INK), t.line(f, ex if s > 0 else ex + 7, 9, ex + 7 if s > 0 else ex, 11, mark, 2)
            t.at(f, 10, 21, 6, 1, (140, 60, 60)), t.at(f, 11, 22, 1, 1, (255, 255, 255)), t.at(f, 14, 22, 1, 1, (255, 255, 255))
            for x in range(0, f[2], 3): t.at(f, x, 0, 3, 4 + (x * 5) % 6, q["plume"], 4)
            for k in ("right", "left"): t.line(fs[k], 6, 18, 14, 18, mark), t.line(fs[k], 6, 21, 12, 21, mark)
            return
        hairy = kind in ("goblin", "weretiger", "sand_beast", "dire_wolf", "iron_boar")
        fs = furry(main, "dots" if kind == "goblin" else "rings" if kind == "weretiger" else None)(t, b) if hairy else scaly(main)(t, b)
        f = fs["front"]
        if kind == "goblin":
            t.disc(f, f[2] / 2, 20, 11, alt, ry=9), eyes(f, t, 9, 8, 8, 2)
        elif kind == "weretiger":
            t.disc(f, f[2] / 2, 20, 10, alt, ry=8), eyes(f, t, 11, 6, 5, 3)
            for x in (3, 8, 18, 23): t.line(f, x, 1, x + (2 if x < 14 else -2), 6, mark, 2)
        elif kind == "sand_beast": eyes(f, t, 12, 7, 5, 4)
        elif kind == "dire_wolf":
            t.disc(f, f[2] / 2, 22, 9, alt, ry=6), eyes(f, t, 9, 6, 5, 3)
        elif kind == "iron_boar": eyes(f, t, 10, 6, 5, 7)
        elif kind == "ogre":
            t.disc(f, f[2] / 2, 30, 14, alt, ry=8), eyes(f, t, 14, 8, 6, 3)
        elif kind == "mandragora":
            eyes(f, t, 12, 8, 8, 2, brow=False)
            t.at(f, f[2] // 2 - 6, 23, 12, 5, INK)
            for x in range(f[2] // 2 - 5, f[2] // 2 + 5, 4): t.at(f, x, 23, 2, 2, BONE)
        elif kind in ("giant_scorpion", "crystal_beetle"):
            for s in (-1, 1):
                for i, (dx, w) in enumerate(((3, 5), (10, 3))): t.at(f, f[2] // 2 + (dx if s > 0 else -dx - w), 4 + i, w + 1, w + 1, INK), t.at(f, f[2] // 2 + (dx if s > 0 else -dx - w), 4 + i, w, w, q["eye"]), t.at(f, f[2] // 2 + (dx if s > 0 else -dx - w), 4 + i, 2, 2, (255, 255, 240))
        elif kind == "reef_crab":
            t.at(f, 6, 7, f[2] - 12, 4, INK)
            for x in range(7, f[2] - 8, 4): t.at(f, x, 7, 2, 2, BONE)
        elif kind == "horned_toad": t.at(f, f[2] // 2 - 6, 6, 3, 3, INK), t.at(f, f[2] // 2 + 3, 6, 3, 3, INK)
        else:
            for k in ("right", "left"):                                                                              # a beast's eyes sit on the sides
                g = fs[k]
                x = 6 if k == "left" else g[2] - 14
                y = max(5, g[3] // 3)
                t.at(g, x - 1, y - 1, 10, 8, INK), t.at(g, x, y, 8, 6, q["eye"]), t.at(g, x + 3, y, 2, 6, INK), t.at(g, x + 1, y + 1, 2, 2, (255, 255, 240)), t.line(g, x - 2, y - 4, x + 9, y - 2, shade(main, .45), 2)
            if kind == "lizardman": eyes(f, t, 8, 5, 4, 4)

    def snout(t, b):
        hairy = kind in ("goblin", "weretiger", "sand_beast", "dire_wolf", "iron_boar")
        fs = (furry if hairy else scaly)(alt if hairy else main)(t, b)
        f = fs["front"]
        m = f[2] // 2
        if kind == "iron_boar": t.at(f, 2, 2, f[2] - 4, f[3] - 6, (226, 150, 146), 3), t.at(f, m - 6, 5, 4, 6, INK), t.at(f, m + 2, 5, 4, 6, INK)
        elif kind == "dire_wolf": t.at(f, m - 3, 0, 6, 4, INK), t.line(f, m, 4, m, 8, INK)
        elif kind in ("goblin", "weretiger"): t.at(f, m - 3, 0, 6, 4, mark), t.at(f, m, 4, 1, 4, INK), t.line(f, m - 6, 8, m, 7, INK), t.line(f, m, 7, m + 6, 8, INK), t.at(f, m - 4, 8, 2, 3, BONE), t.at(f, m + 2, 8, 2, 3, BONE)
        elif kind == "sand_beast":
            t.at(f, m - 6, 3, 4, 3, INK), t.at(f, m + 2, 3, 4, 3, INK), t.at(f, 3, 9, f[2] - 6, 6, (74, 26, 28))
            for x in range(4, f[2] - 5, 5): t.at(f, x, 9, 3, 3, BONE), t.at(f, x + 1, 13, 3, 2, BONE)
        else:
            t.at(f, m - 5, 2, 3, 3, INK), t.at(f, m + 2, 2, 3, 3, INK)
            for k in ("front", "right", "left"):
                g = fs[k]
                for x in range(1, g[2] - 2, 5): t.at(g, x, g[3] - 3, 2, 3, BONE)

    def jaw(t, b):
        fs = scaly(main)(t, b)
        t.at(fs["top"], 2, 1, fs["top"][2] - 4, fs["top"][3] - 2, (190, 84, 88), 5)
        t.at(fs["bottom"], 2, 1, fs["bottom"][2] - 4, fs["bottom"][3] - 2, alt, 3)

    def teeth(t, b):
        fs = t.box(b, BONE, 2, ink=False)
        for k in SIDES:
            f = fs[k]
            for x in range(f[2]):
                n = [0, 2, 4, 3, 1][x % 5] * f[3] // 6
                t.hole(f, x, f[3] - n if kind != "x" else 0, 1, n)
        for k in ("top", "bottom"): t.hole(fs[k], 0, 0, 99, 99)

    def plain(c, bands=0):
        def go(t, b):
            fs = t.box(b, c, 3)
            for k in SIDES:
                for y in range(3, fs[k][3], bands or 999): t.at(fs[k], 0, y, 99, 1, shade(c, .7))
            return fs
        return go

    def rag(t, b):
        c = q.get("cloth", mark)
        fs = t.box(b, c, 4)
        for k in SIDES:
            f = fs[k]
            for x in range(3, f[2], 6): t.at(f, x, 1, 2, f[3] - 2, shade(c, .84))
            t.weave(f, c, .9)
            for x in range(f[2]): t.hole(f, x, f[3] - 2 - (x * 7) % 9 * f[3] // 40, 1, 12)
        for k in ("bottom",): t.hole(fs[k], 0, 0, 99, 99)

    def belt(t, b):
        fs = t.box(b, (84, 58, 40), 2)
        f = fs["front"]
        t.at(f, f[2] // 2 - 5, 1, 10, f[3] - 2, (206, 168, 84)), t.at(f, f[2] // 2 - 3, 3, 6, max(1, f[3] - 6), (84, 58, 40))
        for k in SIDES: t.rivets(fs[k], [(x, f[3] // 2) for x in range(3, fs[k][2] - 2, 8)], (206, 168, 84))

    def collar(t, b):
        fs = t.box(b, (112, 116, 128), 3)
        for k, f in fs.items(): t.rivets(f, [(x, f[3] // 2) for x in range(3, f[2] - 2, 7)], (180, 186, 198))

    def chest(t, b):
        fs = {"golem": rocky(main, q.get("glow")), "weretiger": furry(main, "rings"), "sand_beast": furry(main)}.get(kind, scaly(main))(t, b)
        f = fs["front"]
        if kind == "golem":
            t.disc(f, f[2] / 2, 24, 11, shade(main, .5)), t.disc(f, f[2] / 2, 24, 8, q["glow"]), t.disc(f, f[2] / 2 - 2, 22, 3, (255, 255, 250))
            return
        w = f[2] // 2 - 3
        t.disc(f, f[2] * .3, f[3] * .42, w * .62, alt, ry=f[3] * .36), t.disc(f, f[2] * .7, f[3] * .42, w * .62, alt, ry=f[3] * .36), t.at(f, f[2] // 2 - 1, 3, 2, f[3] - 5, shade(alt, .66))
        t.line(f, f[2] * .14, f[3] * .74, f[2] * .46, f[3] * .8, shade(alt, .62), 2), t.line(f, f[2] * .54, f[3] * .8, f[2] * .86, f[3] * .74, shade(alt, .62), 2)

    def belly(t, b):
        if kind != "sand_beast": return scaly(main, alt)(t, b)
        f = furry(main)(t, b)["front"]
        for y in range(4, f[3] - 6, 9): t.at(f, 12, y, 12, 7, alt, 4), t.at(f, f[2] - 24, y, 12, 7, alt, 4)

    def digits(c):
        def go(t, b):
            fs = t.box(b, c, 3)
            for k in ("front", "top"):
                f = fs[k]
                for x in range(f[2] // 4, f[2] - 2, max(3, f[2] // 4)): t.at(f, x, f[3] // 3 if k == "front" else 0, 1, 99, shade(c, .5))
            f = fs["front"]
            for x in range(1, f[2] - 2, max(4, f[2] // 3)): t.at(f, x, -4, 3, 4, BONE if c != BONE else INK)
        return go

    def hoof(t, b):
        c = (62, 54, 56)
        fs = t.box(b, c, 3)
        f = fs["front"]
        t.at(f, f[2] // 2 - 1, 0, 2, 99, INK), t.at(f, 0, 0, 99, 2, shade(c, 1.5))

    def ear(t, b):
        fs = furry(main if kind != "sand_beast" else mark)(t, b)
        f = fs["front"]
        t.at(f, 3, 3, f[2] - 6, f[3] - 5, (232, 150, 150) if kind != "sand_beast" else shade(mark, 1.4), 3)

    def shell(t, b):
        fs = t.box(b, mark, 4)
        for k, f in fs.items():
            for y in range(0, f[3], 8):
                for x in range((y // 8 % 2) * 4, f[2], 9): t.at(f, x + 1, y + 1, 7, 6, shade(mark, 1.18), 5), t.at(f, x + 1, y + 6, 7, 1, shade(mark, .62)), t.dot(f, x + 3, y + 2, shade(mark, 1.55))
            t.ink(f, mark, t=2)

    def dome(t, b):
        c = q.get("dome", mark)
        fs = t.box(b, c, 3)
        for k, f in fs.items(): t.disc(f, f[2] * .36, f[3] * .3, f[2] * .16, shade(c, 1.9)), t.disc(f, f[2] * .33, f[3] * .26, f[2] * .06, (240, 238, 250))

    def gem(t, b):
        c = alt
        fs = t.box(b, c, 3, shadow=.4)
        for k in SIDES:
            f = fs[k]
            t.at(f, f[2] // 2, 0, f[2], f[3], shade(c, .78)), t.line(f, f[2] // 2, 0, f[2] // 2, f[3], shade(c, 1.5)), t.at(f, 2, 3, 2, f[3] // 2, (255, 250, 255))

    def steel(t, b):
        fs = t.box(b, (186, 192, 204), 2)
        for k in ("right", "left"): t.at(fs[k], 0, 0, 3, 99, (236, 240, 248))

    def wood(t, b):
        fs = t.box(b, (128, 88, 54), 4)
        for k in SIDES:
            for x in range(2, fs[k][2], 4): t.at(fs[k], x, 1, 1, 99, (92, 60, 38))

    def eyeball(t, b):
        fs = t.box(b, main, 3)
        for k in SIDES if kind == "reef_crab" else ("front", "right", "left"):
            f = fs[k]
            x, y = f[2] / 2, f[3] / 2
            t.disc(f, x, y, min(x, y) - .5, INK), t.disc(f, x, y, min(x, y) - 1.5, (252, 246, 230) if kind == "reef_crab" else q["eye"]), t.at(f, int(x) - 1, int(y - min(x, y) * .6), 3, int(min(x, y) * 1.2), INK), t.at(f, int(x) - 3, int(y) - 3, 2, 2, (255, 255, 250))

    def petal(t, b):
        fs = t.box(b, alt, 4)
        for k in ("top", "bottom"):
            f = fs[k]
            for y in range(f[3]): t.at(f, 0, y, f[2], 1, shade(alt, .72 + .5 * (y / f[3] if k == "top" else 1 - y / f[3])))
            t.line(f, f[2] // 2, 0, f[2] // 2, f[3], shade(alt, .66), 2)
            for x in range(f[2]):
                n = int(abs(x - f[2] / 2) ** 2 / f[2] * 1.9)
                t.hole(f, x, f[3] - n if k == "top" else 0, 1, n)

    def leaf(t, b):
        c = q.get("leaf", mark)
        fs = t.box(b, c, 4)
        for f in fs.values():
            for x in range(2, f[2], 5): t.line(f, x, 0, x + 3, f[3], shade(c, .66)), t.line(f, x + 1, 0, x + 4, f[3], shade(c, 1.25))

    def bark(t, b):
        fs = t.box(b, main, 5)
        for k in SIDES:
            f = fs[k]
            for x in range(1, f[2], 4): t.line(f, x, 0, x + (x * 3) % 3 - 1, f[3], shade(main, .62)), t.at(f, x + 1, (x * 5) % max(1, f[3] - 5), 1, 5, shade(main, 1.3))
            if f[2] > 10: t.disc(f, f[2] * .65, f[3] * .5, 2.4, shade(main, .5))

    fur = furry(main, {"goblin": "dots", "weretiger": "rings"}.get(kind))
    spine = q.get("spine", mark)
    return dict(face=face, muzzle=snout, snout=snout, jaw=jaw, teeth=teeth, tuft=furry(alt), ear=ear, horn=plain(HORN, 5), fur=fur, pants=rag, rag=rag, cloth=rag, collar=collar, paw=digits(alt), wood=wood, bone=plain(BONE),
                plate=plain(shade(mark, 1.25), 6), mane=furry(q.get("mane", (226, 212, 176))), scales=scaly(main), chest=chest, belt=belt, claw=digits(shade(main, .8)), steel=steel, hoof=hoof, shag=furry(mark), belly=belly,
                hide=(furry if kind == "sand_beast" else scaly)(main if kind == "sand_beast" else alt), fist=rocky(mark) if kind == "golem" else digits(shade(main, .75)), shell=shell, dome=dome, hull=scaly(main, alt), rock=rocky(main),
                moss=furry(alt), gem=gem, feather=feathers(main), plume=feathers(q.get("plume", mark)), crest=feathers(alt), skin=plain(q.get("skin", alt)), ruff=feathers(alt), vane=vane, talon=digits((70, 64, 74) if kind == "wyvern" and spine[0] < 90 else (232, 206, 130) if kind == "harpy" else (232, 232, 226)),
                spine=plain(spine, 4), web=web, fin=fin, eyeball=eyeball, wart=plain(alt if kind != "horned_toad" else shade(main, 1.35), 5), petal=petal, leaf=leaf, bark=bark, root=bark, bud=plain((250, 214, 96), 6), snout2=plain(alt, 5), hide2=plain(main, 7),
                strap=rag)


# ---------------------------------------------------------------- what they leave behind: (item, least, most, chance when a player did it, 1 = always)

LOOT = {
    "bandit": [("bread", 0, 2, 1), ("gold_nugget", 0, 4, 1), ("arrow", 0, 2, 1), ("leather", 0, 1, 1), ("lacrima_shard", 1, 1, .12), ("emerald", 1, 1, .1), ("treasure_map", 1, 1, .02)],
    "dark_mage": [("lacrima_shard", 1, 2, .4), ("redstone", 0, 3, 1), ("glowstone_dust", 0, 2, 1), ("paper", 0, 2, 1), ("bread", 1, 1, .25), ("emerald", 1, 1, .1)],
    "vulcan": [("leather", 0, 3, 1), ("bone", 0, 2, 1), ("mutton", 1, 2, 1), ("sweet_berries", 1, 3, .35)],
    "goblin": [("apple", 0, 1, 1), ("stick", 0, 2, 1), ("gold_nugget", 0, 3, 1), ("sweet_berries", 1, 2, .3), ("lacrima_shard", 1, 1, .06)],
    "lizardman": [("leather", 0, 2, 1), ("cod", 0, 2, 1), ("iron_nugget", 1, 4, .5), ("prismarine_shard", 1, 2, .2)],
    "sand_beast": [("leather", 1, 3, 1), ("mutton", 1, 3, 1), ("gold_nugget", 2, 6, .5), ("goat_horn", 1, 1, .04)],
    "weretiger": [("leather", 0, 2, 1), ("bone", 0, 2, 1), ("rabbit", 0, 2, 1), ("string", 1, 3, .4)],
    "rollidillo": [("bone", 0, 2, 1), ("armadillo_scute", 1, 2, 1), ("melon_slice", 0, 3, 1)],
    "doscadon": [("bone", 2, 5, 1), ("beef", 3, 6, 1), ("leather", 1, 4, 1), ("emerald", 1, 3, .5)],
    "golem": [("cobblestone", 2, 6, 1), ("lacrima_shard", 1, 3, .6), ("raw_iron", 1, 3, .6), ("amethyst_shard", 1, 3, .4), ("diamond", 1, 1, .04)],
    "harpy": [("feather", 1, 4, 1), ("chicken", 0, 2, 1), ("egg", 0, 1, 1), ("wind_charge", 1, 2, .3)],
    "wyvern": [("leather", 2, 5, 1), ("beef", 1, 4, 1), ("bone", 1, 3, 1), ("phantom_membrane", 1, 2, .5), ("lacrima_shard", 1, 2, .3)],
    "dire_wolf": [("leather", 0, 2, 1), ("bone", 0, 2, 1), ("mutton", 0, 2, 1), ("lacrima_shard", 1, 1, .08)],
    "giant_scorpion": [("string", 0, 3, 1), ("spider_eye", 1, 2, 1), ("gold_nugget", 1, 5, .5), ("lacrima_shard", 1, 1, .15)],
    "horned_toad": [("slime_ball", 1, 3, 1), ("leather", 0, 2, 1), ("lily_pad", 1, 2, .4)],
    "reef_crab": [("cod", 1, 3, 1), ("prismarine_shard", 1, 3, 1), ("nautilus_shell", 1, 1, .12), ("lacrima_shard", 1, 2, .2)],
    "mandragora": [("stick", 0, 3, 1), ("bone_meal", 1, 4, 1), ("glow_berries", 1, 4, .6), ("golden_carrot", 1, 1, .12)],
    "iron_boar": [("porkchop", 2, 5, 1), ("leather", 1, 3, 1), ("iron_nugget", 2, 7, .6)],
    "crystal_beetle": [("amethyst_shard", 1, 4, 1), ("lacrima_shard", 1, 3, .5), ("glowstone_dust", 0, 3, 1)],
    "ogre": [("beef", 2, 5, 1), ("bone", 2, 4, 1), ("emerald", 1, 3, .6), ("lacrima_shard", 1, 3, .4), ("treasure_map", 1, 1, .06)],
    "sea_serpent": [("cod", 1, 4, 1), ("salmon", 0, 3, 1), ("prismarine_crystals", 1, 3, .5), ("lacrima_shard", 1, 2, .3), ("nautilus_shell", 1, 1, .1)],
}


OURS = {"lacrima_shard", "treasure_map"}


def loot(rows):
    def pool(item, lo, hi, chance):
        n = {"type": "minecraft:uniform", "min": lo, "max": hi}
        p = {"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"arcaneguilds:{item}" if item in OURS else f"minecraft:{item}", "functions": [{"function": "minecraft:set_count", "count": n},
             {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}]}]}
        if chance < 1: p["conditions"] = [{"condition": "minecraft:killed_by_player"}, {"condition": "minecraft:random_chance", "chance": chance}]
        return p
    return {"type": "minecraft:entity", "pools": [pool(*r) for r in rows]}


SHAPES = {"goblin": (goblin, "A goblin: a big round head on a small spotted body, a bushy tail and a knobbed club; the cave kind has horns."),
          "lizardman": (lizardman, "A lizardman: scales, a pale mane down the back, a forehead plate and a curved blade; spiked with a beaked visor, or crocodile-snouted."),
          "sand_beast": (sand_beast, "A Sand Beast: a hulking horned brute with long ears, hooves and torn clothes."),
          "weretiger": (weretiger, "A weretiger: spotted, maned, long-clawed and quick."),
          "rollidillo": (rollidillo, "A Rollidillo: a plated reptile on four legs; ball: what it rolls up into."),
          "doscadon": (doscadon, "A Doscadon: a huge two-legged reptile with tiny arms and a dark dome on its head to ram with."),
          "golem": (golem, "A golem: boulders held together by a glowing core; mossy, or grown over with crystals."),
          "harpy": (harpy, "A harpy: feathered, with wings for arms and talons for feet."),
          "sea_serpent": (sea_serpent, "A sea serpent: a finned head and a long body of five coils."),
          "wyvern": (wyvern, "A Wyvern: jointed torn wings, spikes down the spine and a broken collar."),
          "dire_wolf": (dire_wolf, "A dire wolf: a great maned wolf of the snow, the ash or the night."),
          "giant_scorpion": (giant_scorpion, "A giant scorpion: plated, with two great claws and the sting held over its back."),
          "horned_toad": (horned_toad, "A horned toad as big as a cart, all mouth, with a horn over each eye."),
          "reef_crab": (reef_crab, "A reef crab: a broad shell with crystals grown on it and claws like doors."),
          "mandragora": (mandragora, "A mandragora: a root that walks, with a face and a flower on its head."),
          "iron_boar": (iron_boar, "An iron boar: a bristled boar with plates over its shoulders and curled tusks."),
          "crystal_beetle": (crystal_beetle, "A crystal beetle: a horned beetle with lacrima growing out of its back."),
          "ogre": (ogre, "An ogre: a pot-bellied giant with tusks and a banded club.")}
#: What each coat leaves off (BeastRenderers hides the same parts).
HIDDEN = {"goblin": {"field": {"horns"}}, "lizardman": {"spiked": {"croc"}, "crocodile": {"visor", "spikes"}}, "rollidillo": {None: {"ball"}},
          "golem": {"stone": {"crown", "gems"}, "lacrima": {"sprout", "moss"}, "ash": {"sprout", "moss"}, "frost": {"sprout", "moss"}}}
POSES = {"harpy": {("arm_l",): (0, .3, .5), ("arm_r",): (0, -.3, -.5)}, "wyvern": {("wing_l",): (0, .1, -.35), ("wing_r",): (0, -.1, .35)}}


def main():
    methods, built = [], {}
    for name, (make, doc) in SHAPES.items():
        parts = make()
        tw, th = pack(parts)
        built[name] = (parts, tw, th)
        methods.append(java_method(name, parts, tw, th, False, doc + f" Texture {tw}x{th} units, painted at 4x."))
    JAVA.write_text(java_file("com.arcaneguilds.quest.client", "BeastMeshes", methods, "tools/art/quest_world/make_wild_beasts.py").replace("import net.minecraft.client.model.HumanoidModel;\n", "").replace("import net.minecraft.client.model.geom.builders.CubeDeformation;\n", ""))
    out = ASSETS / "textures/entity/wild"
    out.mkdir(parents=True, exist_ok=True)
    for i, (kind, coats) in enumerate(COATS.items()):
        parts, tw, th = built[kind]
        for j, (coat, q) in enumerate(coats.items()): paint_all(parts, tw, th, 4, painters(kind, q), 200 + i * 10 + j, out / f"{kind}_{coat}.png")
        (ASSETS / f"models/item/{kind}_spawn_egg.json").write_text(json.dumps({"parent": "minecraft:item/template_spawn_egg"}, indent=2) + "\n")
    for who, rows in LOOT.items(): (DATA / f"loot_table/entities/{who}.json").write_text(json.dumps(loot(rows), indent=2) + "\n")
    if "--preview" in sys.argv:
        import preview
        from PIL import Image
        W, views = 420, ((0.35, -0.25), (0.8, -0.25), (2.5, -0.3))
        only = sys.argv[sys.argv.index("--preview") + 1:]                                                         # some kinds, or all
        looks = [(k, c) for k in only or COATS for c in COATS[k]]
        cols = 3
        img = Image.new("RGB", (W * 3 * cols, W * -(-len(looks) // cols)))
        for n, (kind, coat) in enumerate(looks):
            parts, tw, th = built[kind]
            hide = HIDDEN.get(kind, {})
            qs = preview.quads(parts, tw, th, POSES.get(kind, {}), hide.get(coat, hide.get(None, ())))
            for i, (yaw, pitch) in enumerate(views): img.paste(preview.render(qs, Image.open(out / f"{kind}_{coat}.png"), yaw, pitch), ((n % cols * 3 + i) * W, n // cols * W))
        Path("build/edolas-preview").mkdir(parents=True, exist_ok=True)
        img.save("build/edolas-preview/beasts.png")


if __name__ == "__main__": main()
