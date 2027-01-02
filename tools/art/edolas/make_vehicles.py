#!/usr/bin/env python3
"""Generate the E2.4 vehicle models, their textures and the item icons (original art).

One table (MODELS) describes each vehicle as named parts made of boxes. From it this script writes:
  common/.../world/edolas/vehicle/client/VehicleModels.java   the model code (do not edit by hand)
  textures/entity/vehicle/<frame>.png                          a texture laid out to match
  textures/item/<item>.png and models/item/<item>.json         inventory icons
so the model and its texture can never drift apart. A modeller can replace any vehicle with a Blockbench
export later; until then these are low-poly placeholders in the style guide's look (cel shading, ink edges).

Coordinates are model units (1/16 block), y pointing down, the ground at y = 24 and the front toward -z.
Part names carry their role: wheel_* spin with distance, prop_* spin while the engine runs,
engine_* only show with an engine fitted, and *glow* parts light up while it has fuel.

Run from the repository root:
    python3 tools/art/edolas/make_vehicles.py
"""
import json
import sys
from pathlib import Path
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from settle import settle

RES = Path("common/src/main/resources/assets/arcaneguilds")
JAVA = Path("common/src/main/java/com/arcaneguilds/world/edolas/vehicle/client/VehicleModels.java")
INK = (22, 18, 31)

# Each colour: (light top, base side, shadow bottom).
PAL = {
    "wood":    ((176, 124, 80), (139, 94, 60), (98, 64, 42)),
    "wood_lt": ((206, 160, 108), (178, 132, 86), (130, 92, 58)),
    "brass":   ((242, 214, 134), (214, 176, 84), (158, 120, 50)),
    "iron":    ((150, 150, 160), (112, 112, 124), (78, 78, 90)),
    "dark":    ((70, 66, 78), (48, 45, 54), (30, 28, 36)),
    "tire":    ((70, 64, 74), (44, 40, 48), (30, 26, 34)),
    "leather": ((190, 78, 70), (152, 52, 50), (108, 34, 36)),
    "seat":    ((92, 74, 66), (70, 54, 50), (48, 36, 34)),
    "royal":   ((92, 136, 214), (56, 96, 172), (36, 62, 122)),
    "envelope": ((120, 160, 226), (84, 124, 196), (56, 86, 148)),
    "red":     ((236, 84, 64), (198, 44, 38), (136, 24, 28)),
    "cream":   ((250, 240, 212), (234, 220, 184), (190, 174, 140)),
    "teal":    ((96, 204, 190), (56, 168, 156), (34, 118, 112)),
    "ivory":   ((250, 248, 236), (230, 226, 210), (184, 178, 160)),
    "glass":   ((214, 248, 240), (168, 228, 218), (120, 186, 180)),
    "canvas":  ((244, 236, 206), (222, 210, 172), (178, 164, 128)),
    "crystal": ((150, 248, 232), (86, 224, 208), (40, 150, 150)),
    "lamp":    ((255, 250, 210), (255, 236, 160), (220, 190, 110)),
    "taillight": ((255, 120, 110), (230, 60, 56), (170, 30, 34)),
    "ember":   ((255, 214, 90), (255, 150, 50), (210, 80, 30)),
    "navgreen": ((150, 255, 176), (70, 214, 110), (40, 150, 70)),
}
FLAME_OUT, FLAME_IN = (255, 146, 36), (255, 222, 84)


def box(x, y, z, w, h, d, color, *decals):
    """A cuboid in model units. Decals paint over its faces: flames, sigil, planks, panels, grille, stripe:<colour>,
    smooth (no ink edge on top or front),
    clear (glass to look through)."""
    return (x, y, z, w, h, d, color, decals)


def wheel(name, x, y, z, w, r):
    """A round tyre, stepped out of four boxes, with a spoked rim and a hubcap that stand a little proud of it. All spin."""
    tyre = [box(-w / 2, -r * up, -r * out, w, 2 * r * up, 2 * r * out, "tire", "tyre")
            for up, out in ((1, .38), (.9, .62), (.62, .9), (.38, 1))]
    return (name, (x, y, z), tyre + [box(-w / 2 - .3, -r * .7, -r * .7, w + .6, r * 1.4, r * 1.4, "iron", "rim"),
                                     box(-w / 2 - .7, -r * .2, -r * .2, w + 1.4, r * .4, r * .4, "brass")])


def wheels(xs, zs_r, w):
    """Four wheels: per axle (z, radius), one each side; the pivot is the hub, resting on the ground (y 24)."""
    out = []
    for (z, r), axle in zip(zs_r, ("front", "back")):
        for x, side in zip(xs, ("l", "r")):
            out.append(wheel(f"wheel_{axle}_{side}", x, 24 - r, z, w, r))
    return out


def part(name, boxes, pivot=(0, 0, 0)):
    px, py, pz = pivot
    return (name, pivot, [(x - px, y - py, z - pz, w, h, d, c, dec) for (x, y, z, w, h, d, c, dec) in boxes])


def mirror(b):
    """The same box on the other side (x flipped), for left/right pairs."""
    x, y, z, w, h, d, c, dec = b
    return box(-x - w, y, z, w, h, d, c, *dec)


# Designs (see docs/terraforming/edolas/VEHICLES.md for the research behind them):
#  - lacrima_cart: a one-seat open runabout, cream and teal, the lacrima caged in its nose.
#  - magic_four_wheel: the Edolas street racer. A low red wedge rising to a high tail, flames licking along its
#    flanks and our guild crest on the doors; the lacrima engine sits exposed behind the seats and feeds twin
#    exhausts (which burn mobs behind it at speed), and its wheels throw flames when it's flat out.
#  - river_skiff: an ivory runabout boat with a teal stripe, a raked windscreen and a stern lacrima jet.
#  - sky_skiff: a small Royal-Army-style airship: a planked gondola under a blue gasbag, with propeller pods on
#    outriggers and a stern propeller.
# The flanks rise in steps from the hood to the tail, so the car reads as one long wedge (canon: "triangular").
SIDE_STEPS = [box(-13, 10.5, -8, 2, 6.5, 8, "red", "flames"), box(-13, 9.5, 0, 2, 7.5, 7, "red", "flames", "sigil"),
              box(-13, 8.5, 7, 2, 8.5, 7, "red", "flames"), box(-13, 7, 14, 2, 10, 6, "red", "flames")]
FENDER_F = box(-17.5, 12.6, -24, 5.5, 1.4, 12, "red", "smooth")
FENDER_B = box(-17.5, 11, 9.5, 5.5, 1.4, 13, "red", "smooth")
RUN_SIDE = box(-9, 12, -10, 2, 5, 22, "teal", "stripe:cream")
RUN_FENDER = box(-12, 13, -15, 4, 1, 8, "teal")
SKIFF_SIDE = box(-10, 15, -20, 2, 9, 40, "ivory", "stripe:teal")
# The prow narrows in short steps and lifts a little towards its tip, under a planked foredeck.
SKIFF_BOW = [b for i, (half, top, deep) in enumerate(((9.5, 15, 8.5), (8.5, 14.9, 8.2), (7.2, 14.7, 7.8), (5.7, 14.5, 7.3), (4, 14.2, 6.6), (2, 13.9, 5.6)))
             for b in (box(-half, top, -22 - 2 * i, 2 * half, deep, 2, "ivory", "stripe:teal", "smooth"),
                       box(-half, top - 1, -22 - 2 * i, 2 * half, 1, 2, "wood_lt", "smooth"))] + [box(-.75, 12.4, -33.2, 1.5, 7.6, 1.2, "brass")]
GONDOLA_SIDE = box(-12, 12, -22, 2, 12, 44, "wood", "planks")
STRUT = box(-12, -21, -16, 1, 33, 1, "brass")
OUTRIGGER = box(-24, 16, -2, 12, 2, 2, "brass")
POD = box(-29, 13, -7, 6, 6, 10, "brass")

MODELS = {
    "lacrima_cart": [
        part("body_floor", [box(-8, 16, -16, 16, 3, 30, "cream")]),
        part("body_nose", [box(-6, 13, -21, 12, 5, 6, "teal", "grille"), box(-4, 15, -24, 8, 3, 3, "teal")]),
        part("body_sides", [RUN_SIDE, mirror(RUN_SIDE)]),
        part("body_fenders", [RUN_FENDER, mirror(RUN_FENDER)]),
        part("body_seat", [box(-5, 12, 0, 10, 2, 8, "leather"), box(-5, 4, 8, 10, 8, 2, "leather")]),
        part("body_rollbar", [box(-7, -3, 10, 1, 15, 1, "brass"), box(6, -3, 10, 1, 15, 1, "brass"),
                              box(-7, -4, 10, 14, 1, 1, "brass")]),
        part("body_steering", [box(-1, 9, -7, 2, 7, 1, "iron"), box(-3, 6, -7, 6, 3, 1, "dark")]),
        part("body_tail", [box(-7, 13, 14, 14, 4, 2, "cream")]),
        part("body_bumper", [box(-7, 17, -25.5, 14, 2, 1.5, "brass", "rivets"), box(-7, 17, 16, 14, 1.5, 1.5, "brass")]),
        part("body_dash", [box(-5, 9, -9, 10, 3, 2, "dark", "gauge")]),
        part("body_rack", [box(-6, 11, 16, 12, 1, 5, "wood_lt", "planks"), box(-6, 8, 20, 1, 3, 1, "brass"),
                           box(5, 8, 20, 1, 3, 1, "brass"), box(-6, 8, 20, 12, 1, 1, "brass")]),
        part("body_lanterns", [box(-8.5, -2, 9.5, 2, 3, 2, "brass"), box(6.5, -2, 9.5, 2, 3, 2, "brass")]),
        part("glow_lanterns", [box(-8.25, -1.5, 9.25, 1.5, 2, 2.5, "crystal"), box(6.75, -1.5, 9.25, 1.5, 2, 2.5, "crystal")]),
        part("glow_headlamp", [box(-2, 13, -25, 4, 3, 1, "lamp", "lens")]),
        part("body_mudflaps", [box(-12, 17, 13, 4, 4, 0.5, "dark"), box(8, 17, 13, 4, 4, 0.5, "dark")]),
        part("glow_tail", [box(-6, 14, 16, 3, 1, 1, "taillight"), box(3, 14, 16, 3, 1, 1, "taillight")]),
        part("engine_cage", [box(-5, 12, -17, 10, 1, 8, "brass"), box(-5, 7, -17, 1, 5, 1, "brass"),
                             box(4, 7, -17, 1, 5, 1, "brass"), box(-5, 7, -10, 1, 5, 1, "brass"),
                             box(4, 7, -10, 1, 5, 1, "brass"), box(-5, 6, -17, 10, 1, 8, "brass")]),
        part("engine_glow", [box(-3, 8, -16, 6, 4, 6, "crystal")]),
        *wheels((-10, 10), ((-12, 4), (9, 5)), 3),
    ],
    "magic_four_wheel": [
        part("body_floor", [box(-12, 16, -26, 24, 3, 52, "dark")]),
        # The wedge: thin steps, one unit higher every few, so it reads as a slope from the nose up to the windshield.
        part("body_nose", [box(-7, 17, -37, 14, 2, 3, "red", "smooth"), box(-9, 16, -34, 18, 3, 4, "red", "flames", "smooth"),
                           box(-11, 15, -30, 22, 4, 4, "red", "flames", "smooth"), box(-12, 14, -26, 24, 5, 4, "red", "flames", "smooth"),
                           box(-12, 13, -22, 24, 6, 4, "red", "flames", "smooth")]),
        part("body_hood", [box(-12, 12, -18, 24, 7, 5, "red", "flames", "flametop", "smooth"),
                           box(-12, 11, -13, 24, 8, 4, "red", "flames", "flametop", "smooth")]),
        part("body_scoop", [box(-4, 9.5, -17, 8, 2.5, 7, "red", "smooth"), box(-4.5, 9, -11, 9, 3, 1, "dark", "grille")]),
        part("glow_scoop", [box(-3, 10, -17.5, 6, 1.5, 1, "crystal")]),
        part("body_splitter", [box(-12, 18.5, -38.5, 24, 1, 4, "dark"), box(-13, 18, -36, 2, 2, 3, "dark"),
                               box(11, 18, -36, 2, 2, 3, "dark")]),
        part("body_sidepipes", [box(-14, 15.5, -8, 1.5, 1.5, 20, "iron", "rivets"), box(12.5, 15.5, -8, 1.5, 1.5, 20, "iron", "rivets")]),
        part("body_intakes", [box(-13.5, 10, 13, 1, 5, 6, "dark", "stripe:iron"), box(12.5, 10, 13, 1, 5, 6, "dark", "stripe:iron")]),
        part("body_mirrors", [box(-15, 6, -8, 3, 2, 1, "red"), box(12, 6, -8, 3, 2, 1, "red"),
                              box(-15, 6, -8.25, 3, 2, 0.25, "glass"), box(12, 6, -8.25, 3, 2, 0.25, "glass")]),
        part("body_dash", [box(-11, 9, -8, 22, 3, 2, "dark", "gauge"), box(-3, 7.5, -6, 6, 4, 0.75, "dark"),
                           box(-0.5, 9, -6, 1, 2, 3, "iron")]),
        part("body_rollhoop", [box(-8, -1, 18.5, 1, 13, 1, "iron"), box(7, -1, 18.5, 1, 13, 1, "iron"),
                               box(-8, -2, 18.5, 16, 1, 1, "iron")]),
        part("body_diffuser", [box(-11, 16, 30, 22, 2, 2, "dark"), box(-6, 16, 31, 1, 3, 1, "dark"),
                               box(5, 16, 31, 1, 3, 1, "dark")]),
        part("body_sides", SIDE_STEPS + [mirror(b) for b in SIDE_STEPS]),
        part("body_fenders", [FENDER_F, mirror(FENDER_F), FENDER_B, mirror(FENDER_B)]),
        part("body_deck", [box(-12, 5, 20, 24, 12, 10, "red", "flames", "sigil"), box(-11, 4, 21, 22, 1, 8, "red", "smooth")]),
        part("body_spoiler", [box(-14, 1, 26, 28, 1, 5, "dark"), box(-10, 2, 28, 1, 4, 1, "dark"),
                              box(9, 2, 28, 1, 4, 1, "dark")]),
        part("body_windshield", [box(-11, 5, -9, 22, 6, 1, "glass")]),
        part("body_pillars", [box(-12, 5, -9, 1, 6, 1, "dark"), box(11, 5, -9, 1, 6, 1, "dark")]),
        part("body_seat_front", [box(-6, 12, -6, 12, 2, 8, "seat"), box(-6, 4, 2, 12, 8, 2, "seat")]),
        part("body_seat_back", [box(-6, 12, 9, 12, 2, 8, "seat"), box(-6, 5, 17, 12, 7, 2, "seat")]),
        part("glow_lamp", [box(-12, 14, -27, 3, 2, 1, "lamp", "lens"), box(9, 14, -27, 3, 2, 1, "lamp", "lens"),
                           box(-8, 17.5, -37.5, 2, 1, 0.5, "lamp"), box(6, 17.5, -37.5, 2, 1, 0.5, "lamp")]),
        part("glow_tail", [box(-11, 9, 30, 4, 2, 1, "taillight"), box(7, 9, 30, 4, 2, 1, "taillight")]),
        part("engine_block", [box(-6, 3, 21, 12, 3, 7, "brass"), box(-9, 12, 30, 3, 3, 5, "iron"),
                              box(6, 12, 30, 3, 3, 5, "iron")]),
        part("engine_glow", [box(-3, 0, 22, 6, 3, 5, "crystal"), box(-9, 12, 35, 3, 3, 1, "ember"),
                             box(6, 12, 35, 3, 3, 1, "ember")]),
        *wheels((-15, 15), ((-18, 4.5), (16, 5.5)), 3),
    ],
    "river_skiff": [
        part("body_hull", [box(-8, 21, -20, 16, 3, 40, "teal")]),
        part("body_sides", [SKIFF_SIDE, mirror(SKIFF_SIDE)]),
        part("body_bow", SKIFF_BOW + [box(-8, 14, -20, 16, 1, 2, "wood_lt", "planks")]),
        part("body_stern", [box(-8, 15, 20, 16, 8, 2, "ivory", "stripe:teal")]),
        part("body_rail", [box(-10, 14, -20, 2, 1, 40, "brass"), box(8, 14, -20, 2, 1, 40, "brass")]),
        part("body_windscreen", [box(-7, 9, -9, 14, 5, 1, "glass"), box(-8, 9, -9, 1, 6, 1, "brass"),
                                 box(7, 9, -9, 1, 6, 1, "brass")]),
        part("body_bench_front", [box(-8, 17, -4, 16, 2, 6, "wood_lt", "planks")]),
        part("body_bench_back", [box(-8, 17, 10, 16, 2, 6, "wood_lt", "planks")]),
        part("body_pennant", [box(0, 1, 18, 1, 13, 1, "brass"), box(1, 1, 18, 6, 4, 1, "red")]),
        part("body_keel", [box(-1, 23.5, -26, 2, 1.5, 44, "teal")]),
        part("body_trim", [box(-10.75, 16, -20, 0.75, 1, 40, "iron"), box(10, 16, -20, 0.75, 1, 40, "iron")]),
        part("body_dash", [box(-7, 12.5, -8.5, 14, 3.5, 2, "wood_lt", "gauge"), box(-4, 9.5, -7, 4, 4, 0.75, "wood"),
                           box(-2.5, 11, -7.5, 1, 1, 1.5, "brass")]),
        part("body_cushions", [box(-7.5, 16, -3.5, 15, 1, 5, "leather"), box(-7.5, 16, 10.5, 15, 1, 5, "leather"),
                               box(-7.5, 12, 15, 15, 4, 1, "leather")]),
        part("body_cleats", [box(-5, 13, -23.5, 2, 1, 1, "brass"), box(3, 13, -23.5, 2, 1, 1, "brass"),
                             box(-6, 14, 19, 2, 1, 1, "brass"), box(4, 14, 19, 2, 1, 1, "brass")]),
        part("body_lifering", [box(-7, 15.5, 21.5, 5, 5, 1, "red", "stripe:ivory")]),
        part("body_rudder", [box(-0.5, 20, 22, 1, 5, 3, "iron")]),
        part("glow_navlights", [box(-9.5, 12.5, -15, 1, 1.6, 1.5, "taillight"), box(8.5, 12.5, -15, 1, 1.6, 1.5, "navgreen")]),
        part("engine_pod", [box(-4, 13, 22, 8, 7, 6, "brass")]),
        part("engine_glow", [box(-2, 11, 23, 4, 2, 4, "crystal")]),
        part("prop_main", [box(-5, 18, 28, 10, 2, 1, "iron")], pivot=(0, 19, 28)),
    ],
    "sky_skiff": [
        part("body_hull", [box(-10, 19, -22, 20, 5, 44, "wood", "planks"), box(-3, 23, -18, 6, 1, 36, "brass")]),
        part("body_sides", [GONDOLA_SIDE, mirror(GONDOLA_SIDE)]),
        part("body_rail", [box(-12, 11, -22, 2, 1, 44, "brass"), box(10, 11, -22, 2, 1, 44, "brass")]),
        part("body_bow", [box(-10, 12, -26, 20, 9, 4, "wood", "planks"), box(-7, 13, -29, 14, 6, 3, "wood")]),
        part("body_stern", [box(-10, 12, 22, 20, 8, 3, "wood", "planks")]),
        part("body_bench_front", [box(-10, 15, -4, 20, 2, 6, "wood_lt")]),
        part("body_bench_back", [box(-10, 15, 10, 20, 2, 6, "wood_lt")]),
        part("body_struts", [STRUT, mirror(STRUT), box(-12, -21, 15, 1, 33, 1, "brass"),
                             box(11, -21, 15, 1, 33, 1, "brass")]),
        # The gasbag: layered so its silhouette is rounded, tapering to a nose and a tail.
        part("body_envelope", [box(-12, -36, -30, 24, 12, 60, "envelope", "panels", "bigsigil"),
                               box(-10, -40, -28, 20, 4, 56, "envelope", "panels"),
                               box(-7, -42, -24, 14, 2, 48, "envelope"),
                               box(-10, -24, -28, 20, 2, 56, "envelope"),
                               box(-6, -22, -20, 12, 1, 40, "envelope"),
                               box(-10, -35, -34, 20, 10, 4, "envelope"), box(-6, -33, -37, 12, 6, 3, "envelope"),
                               box(-10, -35, 30, 20, 10, 3, "envelope"), box(-6, -33, 33, 12, 6, 3, "envelope"),
                               box(-12.5, -37, -16, 25, 14, 1, "brass"), box(-12.5, -37, 15, 25, 14, 1, "brass"),
                               # rounded flanks and a longer nose cone
                               box(-13, -33.5, -26, 1, 7, 52, "envelope", "panels"),
                               box(12, -33.5, -26, 1, 7, 52, "envelope", "panels"),
                               box(-4, -31.5, -39.5, 8, 3, 2.5, "envelope"), box(-4, -31.5, 36, 8, 3, 2, "envelope")]),
        part("body_fins", [box(-1, -50, 26, 2, 10, 10, "royal", "stripe:brass"), box(-20, -31, 28, 8, 2, 8, "royal"),
                           box(12, -31, 28, 8, 2, 8, "royal"), box(-1.5, -50.5, 25.5, 3, 1, 11, "brass")]),
        part("body_bands", [box(-12.5, -37, -2, 25, 14, 1, "brass", "rivets"), box(-10.5, -41, -29, 21, 3, 1, "brass")]),
        part("body_windows", [box(-12.4, 14, -14, 0.5, 4, 26, "glass"), box(11.9, 14, -14, 0.5, 4, 26, "glass")]),
        part("body_crossbars", [box(-12, -21, 0, 1, 33, 1, "brass"), box(11, -21, 0, 1, 33, 1, "brass"),
                                box(-12, -10, -16, 1, 1, 32, "brass"), box(11, -10, -16, 1, 1, 32, "brass")]),
        part("body_ballast", [box(-13.5, 17, -18, 1.5, 3, 3, "canvas"), box(12, 17, -18, 1.5, 3, 3, "canvas"),
                              box(-13.5, 17, 12, 1.5, 3, 3, "canvas"), box(12, 17, 12, 1.5, 3, 3, "canvas")]),
        part("body_helm", [box(-3, 7, -17.5, 6, 6, 1, "wood_lt"), box(-0.5, 12, -17, 1, 7, 1, "wood")]),
        part("body_nameplate", [box(-5, 13.5, -29.5, 10, 3, 0.5, "brass", "rivets")]),
        part("body_anchor", [box(-1, 24, -12, 2, 3, 2, "iron"), box(-2.5, 26.5, -12, 5, 1, 2, "iron")]),
        part("glow_searchlight", [box(-1.5, 21, -24, 3, 2, 3, "lamp", "lens")]),
        part("body_prophubs", [box(-27, 14.5, -9, 2, 3, 1, "brass"), box(25, 14.5, -9, 2, 3, 1, "brass"),
                               box(-1, 10.5, 29, 2, 3, 1, "brass")]),
        part("body_outriggers", [OUTRIGGER, mirror(OUTRIGGER), POD, mirror(POD)]),
        part("glow_pods", [box(-28, 11, -4, 4, 2, 4, "crystal"), box(24, 11, -4, 4, 2, 4, "crystal")]),
        part("glow_bow", [box(-2, 11, -31, 4, 4, 2, "lamp")]),
        part("engine_block", [box(-4, 9, 25, 8, 6, 5, "brass")]),
        part("engine_glow", [box(-2, 7, 26, 4, 2, 3, "crystal")]),
        part("prop_l", [box(-31, 15, -8, 10, 2, 1, "iron")], pivot=(-26, 16, -8)),
        part("prop_r", [box(21, 15, -8, 10, 2, 1, "iron")], pivot=(26, 16, -8)),
        part("prop_main", [box(-5, 11, 30, 10, 2, 1, "iron")], pivot=(0, 12, 30)),
    ],
    # The Royal transport: an original design. A long royal-blue hull with ivory trim, a cabin aft, benches for
    # five behind the helm, and a great banded gasbag on brass rigging. Four propellers on outriggers and a stern
    # screw; lanterns along the rails. Seized in the hijack event (E3.5), not built.
    "royal_airship": [
        part("body_hull", [box(-14, 15, -40, 28, 9, 80, "royal", "panels"), box(-12, 23, -34, 24, 3, 68, "royal"),
                           box(-4, 25, -28, 8, 2, 56, "brass", "rivets")]),
        part("body_deck", [box(-13, 14.5, -38, 26, 0.5, 66, "wood_lt", "planks")]),
        part("body_sides", [box(-16, 6, -40, 2, 18, 80, "royal", "stripe:ivory"),
                            box(14, 6, -40, 2, 18, 80, "royal", "stripe:ivory")]),
        part("body_rail", [box(-16.5, 5, -40, 3, 1, 80, "brass"), box(13.5, 5, -40, 3, 1, 80, "brass")]),
        part("body_bow", [box(-14, 8, -46, 28, 16, 6, "royal", "panels"), box(-10, 9, -51, 20, 13, 5, "royal"),
                          box(-6, 11, -55, 12, 9, 4, "ivory"), box(-2, 12, -59, 4, 6, 4, "brass", "rivets")]),
        part("body_stern", [box(-14, 4, 40, 28, 20, 6, "royal", "panels"), box(-12, 6, 46, 24, 14, 2, "ivory")]),
        part("body_cabin", [box(-12, 2, 26, 24, 12.5, 14, "ivory", "panels"), box(-13.5, 1, 25, 27, 1, 16, "royal"),
                            box(-8, -1, 27, 16, 2, 12, "royal")]),
        part("body_cabin_windows", [box(-12.4, 5, 28, 0.5, 4, 10, "glass"), box(11.9, 5, 28, 0.5, 4, 10, "glass"),
                                    box(-4, 4, 25.6, 8, 5, 0.5, "glass")]),
        part("body_stern_windows", [box(-9, 8, 47.6, 18, 5, 0.5, "glass")]),
        part("body_bench_front", [box(-13, 12, -8, 9, 2, 6, "wood_lt"), box(4, 12, -8, 9, 2, 6, "wood_lt")]),
        part("body_bench_back", [box(-13, 12, 8, 9, 2, 6, "wood_lt"), box(4, 12, 8, 9, 2, 6, "wood_lt"),
                                 box(-3, 12, 20, 6, 2, 5, "wood_lt")]),
        part("body_cushions", [box(-12.5, 11.5, -7.5, 8, 0.5, 5, "leather"), box(4.5, 11.5, -7.5, 8, 0.5, 5, "leather"),
                               box(-12.5, 11.5, 8.5, 8, 0.5, 5, "leather"), box(4.5, 11.5, 8.5, 8, 0.5, 5, "leather")]),
        part("body_helm", [box(-4, 3, -27, 8, 8, 1, "wood_lt"), box(-0.5, 7, -26.5, 1, 8, 1, "wood"),
                           box(-5, 10, -32, 10, 4.5, 4, "wood", "gauge")]),
        part("body_crates", [box(-12, 8, 18, 6, 6, 6, "wood", "planks"), box(-12, 3, 19, 5, 5, 5, "wood", "planks")]),
        part("body_struts", [box(-15, -25, -30, 1, 31, 1, "brass"), box(14, -25, -30, 1, 31, 1, "brass"),
                             box(-15, -25, 0, 1, 31, 1, "brass"), box(14, -25, 0, 1, 31, 1, "brass"),
                             box(-15, -25, 32, 1, 26, 1, "brass"), box(14, -25, 32, 1, 26, 1, "brass")]),
        part("body_envelope", [box(-18, -46, -48, 36, 18, 96, "cream", "panels", "bigsigil"),
                               box(-15, -51, -44, 30, 5, 88, "cream", "panels"),
                               box(-10, -53, -38, 20, 2, 76, "cream"),
                               box(-15, -28, -44, 30, 3, 88, "cream"),
                               box(-9, -25, -34, 18, 1, 68, "cream"),
                               box(-14, -44, -54, 28, 14, 6, "royal"), box(-9, -41, -58, 18, 8, 4, "royal"),
                               box(-14, -44, 48, 28, 14, 5, "royal"), box(-9, -41, 53, 18, 8, 4, "royal"),
                               box(-19, -42, -42, 1, 10, 84, "cream", "panels"),
                               box(18, -42, -42, 1, 10, 84, "cream", "panels")]),
        part("body_bands", [box(-18.5, -47, -24, 37, 20, 1, "brass", "rivets"), box(-18.5, -47, 0, 37, 20, 1, "brass", "rivets"),
                            box(-18.5, -47, 24, 37, 20, 1, "brass", "rivets"), box(-1, -54, -38, 2, 1, 76, "brass")]),
        part("body_fins", [box(-1, -66, 44, 2, 14, 16, "royal", "stripe:brass"), box(-1.5, -66.5, 43.5, 3, 1, 17, "brass"),
                           box(-32, -40, 46, 14, 2, 12, "royal"), box(18, -40, 46, 14, 2, 12, "royal"),
                           box(-1, -26, 46, 2, 8, 10, "royal")]),
        part("body_pennant", [box(-0.5, -76, 52, 1, 10, 1, "brass"), box(0, -76, 53, 0.5, 4, 8, "red")]),
        part("body_sails", [box(-36, 10, -14, 20, 1, 22, "canvas", "stripe:royal"), box(16, 10, -14, 20, 1, 22, "canvas", "stripe:royal"),
                            box(-36, 9, -15, 20, 1, 1, "brass"), box(16, 9, -15, 20, 1, 1, "brass")]),
        part("body_outriggers", [box(-30, 15, -32, 14, 2, 2, "brass"), box(16, 15, -32, 14, 2, 2, "brass"),
                                 box(-30, 15, 30, 14, 2, 2, "brass"), box(16, 15, 30, 14, 2, 2, "brass"),
                                 box(-36, 12, -37, 6, 6, 10, "brass", "rivets"), box(30, 12, -37, 6, 6, 10, "brass", "rivets"),
                                 box(-36, 12, 25, 6, 6, 10, "brass", "rivets"), box(30, 12, 25, 6, 6, 10, "brass", "rivets")]),
        part("body_prophubs", [box(-34, 13.5, -39, 2, 3, 2, "brass"), box(32, 13.5, -39, 2, 3, 2, "brass"),
                               box(-34, 13.5, 23, 2, 3, 2, "brass"), box(32, 13.5, 23, 2, 3, 2, "brass"),
                               box(-1, 10.5, 48, 2, 3, 2, "brass")]),
        part("body_lanterns", [box(-17, 2, -36, 2, 3, 2, "brass"), box(15, 2, -36, 2, 3, 2, "brass"),
                               box(-17, 2, 36, 2, 3, 2, "brass"), box(15, 2, 36, 2, 3, 2, "brass")]),
        part("glow_lanterns", [box(-16.5, 2.5, -35.5, 1, 2, 1, "lamp"), box(15.5, 2.5, -35.5, 1, 2, 1, "lamp"),
                               box(-16.5, 2.5, 36.5, 1, 2, 1, "lamp"), box(15.5, 2.5, 36.5, 1, 2, 1, "lamp")]),
        part("glow_navlights", [box(-16.5, 13, -10, 0.5, 2, 2, "taillight"), box(16, 13, -10, 0.5, 2, 2, "navgreen")]),
        part("glow_searchlight", [box(-2, 20, -50, 4, 3, 3, "lamp", "lens"), box(-1.5, 13, -60, 3, 3, 1, "lamp")]),
        part("glow_pods", [box(-35, 10, -34, 4, 2, 4, "crystal"), box(31, 10, -34, 4, 2, 4, "crystal"),
                           box(-35, 10, 28, 4, 2, 4, "crystal"), box(31, 10, 28, 4, 2, 4, "crystal")]),
        part("engine_block", [box(-6, 6, 42, 12, 8, 6, "brass", "rivets")]),
        part("engine_glow", [box(-3, 4, 43, 6, 2, 4, "crystal")]),
        part("prop_fl", [box(-39, 14, -40, 12, 2, 1, "iron")], pivot=(-33, 15, -40)),
        part("prop_fr", [box(27, 14, -40, 12, 2, 1, "iron")], pivot=(33, 15, -40)),
        part("prop_bl", [box(-39, 14, 22, 12, 2, 1, "iron")], pivot=(-33, 15, 22)),
        part("prop_br", [box(27, 14, 22, 12, 2, 1, "iron")], pivot=(33, 15, 22)),
        part("prop_main", [box(-7, 11, 50, 14, 2, 1, "iron")], pivot=(0, 12, 50)),
    ],
}


def uv_size(b):
    import math
    w, h, d = (max(1, math.ceil(v - 1e-6)) for v in b[3:6])
    return 2 * d + 2 * w, d + h

# Earth Land shares the Edolas renderer and engine parts. Distinct silhouettes keep
# the enclosed bonnet, single-track bike and wooden river hull readable at a glance.
MOBILE_SIDE = [box(9, 12.5, -6, 2, 4.5, 25, "royal", "stripe:cream"), box(11, 13.5, 0, .5, 1, 3, "brass"),
               box(9, 16.5, -8, 3.5, 1, 15, "dark"),                                       # door, handle, running board
               box(10, 11.5, -20, 4.5, 1.2, 11, "royal", "smooth"), box(10, 12.7, -9.5, 4.5, 2.6, 1.2, "royal"),
               box(10, 11.5, 8.5, 4.5, 1.2, 11, "royal", "smooth"), box(10, 12.7, 7.5, 4.5, 2.6, 1.2, "royal"),
               box(10, 12.7, 19.3, 4.5, 2.6, 1.2, "royal"), box(10.5, 6, -6.5, 2.5, 2, 1, "brass")]     # wings and mirror
MODELS["magic_mobile"] = [
    part("body_floor", [box(-9.5, 15, -21, 19, 3.5, 42, "dark")]),
    part("body_bonnet", [box(-9, 9, -21, 18, 6, 15, "royal"), box(-7, 8, -20, 14, 1, 14, "royal", "smooth"),
                         box(-7.5, 9.5, -23, 15, 6, 2, "brass"), box(-6.5, 10, -23.4, 13, 5, .5, "iron", "grille"),
                         box(-.5, 6.6, -21, 1, 1.5, 3, "brass")]),
    part("body_sides", MOBILE_SIDE + [mirror(b) for b in MOBILE_SIDE]),
    part("body_boot", [box(-9, 10, 19, 18, 6.5, 4, "royal"), box(-7, 9.2, 19, 14, 1, 3.5, "royal", "smooth"),
                       box(-2, 12.5, 23, 4, 1, .4, "brass")]),
    part("body_bumpers", [box(-12, 16.5, -25, 24, 1.6, 1.4, "brass", "rivets"), box(-12, 16.5, 23.5, 24, 1.6, 1.4, "brass", "rivets"),
                          box(-6, 16.6, -23.6, 1.5, 1.4, 3, "iron"), box(4.5, 16.6, -23.6, 1.5, 1.4, 3, "iron")]),
    part("body_windscreen", [box(-9, 3.5, -6, 18, 5.5, .6, "glass"), box(-9.8, 2.7, -6.2, 19.6, .9, 1, "brass"),
                             box(-9.8, 3.6, -6.2, .9, 6, 1, "brass"), box(8.9, 3.6, -6.2, .9, 6, 1, "brass")]),
    part("body_dash", [box(-9, 9, -5.4, 18, 3.5, 2, "wood_lt", "gauge"), box(-3, 7.4, -2.6, 6, 4.4, .7, "dark"),
                       box(-.5, 9, -3.6, 1, 1.2, 1.2, "brass")]),
    part("body_seats", [box(-8, 12, -1, 16, 3, 8, "leather"), box(-8, 6, 6, 16, 7, 2, "leather"),
                        box(-8, 12, 9.5, 16, 3, 7, "leather"), box(-8, 6, 16.5, 16, 7, 2, "leather")]),
    part("body_lamp_rims", [box(-11, 9, -23.5, 4.4, 4.4, 2.5, "brass"), box(6.6, 9, -23.5, 4.4, 4.4, 2.5, "brass")]),
    part("glow_lamps", [box(-10.5, 9.5, -23.9, 3.4, 3.4, .6, "lamp", "lens"), box(7.1, 9.5, -23.9, 3.4, 3.4, .6, "lamp", "lens"),
                        box(-8.5, 12.5, 23, 3, 1.5, .5, "taillight"), box(5.5, 12.5, 23, 3, 1.5, .5, "taillight")]),
    part("engine_glow", [box(-3, 7.2, -17, 6, 1.6, 7, "crystal")]),
    *wheels((-11.5, 11.5), ((-14.5, 5), (14, 5)), 3),
]
MODELS["magic_bike"] = [
    part("body_frame", [box(-1.5, 12.5, -11, 3, 3, 22, "iron"), box(-1, 15, 6, 2, 3.6, 9, "iron"),
                        box(-3, 11, 8, 6, 2.5, 8, "teal")]),
    part("body_tank", [box(-3.5, 8, -8, 7, 4.5, 11, "teal", "stripe:cream"), box(-2.5, 7, -7, 5, 1, 9, "teal", "smooth"),
                       box(-1, 6.3, -5, 2, .8, 2, "brass")]),
    part("body_seat", [box(-3.5, 8.5, 3, 7, 2.5, 8, "leather"), box(-3.5, 7.5, 9, 7, 3.5, 7, "seat"), box(-2.5, 6, 15, 5, 4, 1.2, "seat")]),
    part("body_fork", [box(-3.2, 5, -16.8, 1.2, 14, 1.4, "iron"), box(2, 5, -16.8, 1.2, 14, 1.4, "iron"),
                       box(-3.2, 4.4, -17, 6.4, 1.4, 3, "iron"), box(-1, 5.5, -14.5, 2, 7.5, 3.6, "iron")]),
    part("body_handlebar", [box(-7, 3.2, -14.6, 14, 1.2, 1.2, "brass"), box(-8.4, 2.8, -14.9, 3.4, 2, 2, "dark"), box(5, 2.8, -14.9, 3.4, 2, 2, "dark"),
                            box(-6.5, .6, -14.4, 2.4, 1.6, .6, "brass"), box(4.1, .6, -14.4, 2.4, 1.6, .6, "brass"),
                            box(-5.4, 2, -14.3, .5, 1.4, .5, "iron"), box(4.9, 2, -14.3, .5, 1.4, .5, "iron")]),
    part("body_guards", [box(-2, 11, -20, 4, 1, 8, "teal", "smooth"), box(-2, 11.8, -21.2, 4, 2.4, 1.4, "teal"),
                         box(-2.2, 11, 12, 4.4, 1, 8, "teal", "smooth"), box(-2.2, 11.8, 19.6, 4.4, 2.6, 1.4, "teal")]),
    part("body_lamp_rim", [box(-2.5, 4.8, -19, 5, 4, 2.4, "brass")]),
    part("glow_lamp", [box(-2, 5.3, -19.4, 4, 3, .6, "lamp", "lens"), box(-1.5, 12.4, 21, 3, 1.3, .5, "taillight")]),
    part("engine_block", [box(-3.5, 13, -5, 7, 5, 10, "dark"), box(-4, 13.8, -4.5, 8, .8, 9, "iron"), box(-4, 15.4, -4.5, 8, .8, 9, "iron"),
                          box(3.4, 16.6, -3, 1.6, 1.6, 20, "iron"), box(3.1, 16.3, 14, 2.2, 2.2, 5, "brass"),
                          box(-5, 16.6, -3, 1.6, 1.6, 20, "iron"), box(-5.3, 16.3, 14, 2.2, 2.2, 5, "brass")]),
    part("engine_glow", [box(-4.3, 14, -2, 8.6, 2.6, 4, "crystal")]),
    wheel("wheel_front", 0, 18, -16, 2.6, 6),
    wheel("wheel_back", 0, 18, 15, 3, 6),
]

# The Earth Land boat keeps the River Skiff's hull, seats, and jet. Its wood finish
# and brass rails identify the Earth Land build.
BOAT_COLOURS = {"ivory": "wood", "teal": "brass", "cream": "wood_lt"}
MODELS["river_boat"] = [
    (name, pivot, [(x, y, z, w, h, d, BOAT_COLOURS.get(color, color), decals)
                   for x, y, z, w, h, d, color, decals in boxes])
    for name, pivot, boxes in MODELS["river_skiff"]
]

# Three for Fiore's bigger world. The party airship carries six under two slim gasbags, like a flying longboat; the
# submarine is a brass fish whose riders sit under a clear dome; the dune glider is a sled with swept canvas wings.
PARTY_BAG = [box(8, -45, -40, 18, 14, 80, "red", "panels"), box(10, -48, -36, 14, 3, 72, "red", "panels"),
             box(10, -31, -36, 14, 2, 72, "cream"), box(6.5, -42, -34, 1.5, 8, 68, "red"), box(26, -42, -34, 1.5, 8, 68, "red", "bigsigil"),
             box(10, -43, -46, 14, 10, 6, "cream"), box(13, -41, -50, 8, 6, 4, "brass"),
             box(10, -43, 40, 14, 10, 6, "cream"), box(13, -41, 46, 8, 6, 5, "red")]
PARTY_BANDS = [box(7.5, -46, z, 19, 16, 1.5, "brass", "rivets") for z in (-24, 0, 24)]
PARTY_ROPES = [box(12, -29, z, 1, 34, 1, "brass") for z in (-26, 0, 26)]
PARTY_WING = [box(14, 12, -10, 22, 1, 20, "canvas", "stripe:red"), box(14, 11, -11, 24, 1, 1, "brass"),
              box(14, 11, -1, 22, 1, 1, "brass"), box(14, 11, 9, 20, 1, 1, "brass")]
PARTY_SIDE = [box(12, 7, -34, 2, 13, 68, "wood", "planks"), box(11.5, 6, -34, 3, 1, 68, "brass"),
              box(14, 13, -30, 0.5, 2, 60, "red"), box(14, 9, -26, 1, 5, 5, "red", "sigil"), box(14, 9, 18, 1, 5, 5, "red", "sigil")]
MODELS["party_airship"] = [
    part("body_hull", [box(-12, 17, -34, 24, 5, 68, "wood", "planks"), box(-8, 22, -28, 16, 2, 56, "wood", "planks"),
                       box(-2, 24, -30, 4, 1.5, 58, "brass", "rivets")]),
    part("body_deck", [box(-12, 14.5, -33, 24, 0.5, 66, "wood_lt", "planks")]),
    part("body_sides", PARTY_SIDE + [mirror(b) for b in PARTY_SIDE]),
    part("body_bow", [box(-12, 7, -39, 24, 13, 5, "wood", "planks"), box(-9, 5, -44, 18, 13, 5, "wood", "planks"),
                      box(-6, 2, -48, 12, 13, 4, "wood"), box(-3, -3, -51, 6, 15, 3, "brass", "rivets"),
                      box(-4, -8, -54, 8, 6, 7, "cream"), box(-3, -6, -57, 6, 3, 3, "brass"),
                      box(-7, -10, -51, 3, 3, 5, "brass"), box(4, -10, -51, 3, 3, 5, "brass")]),
    part("body_stern", [box(-12, 3, 34, 24, 17, 5, "wood", "planks"), box(-10, 1, 39, 20, 15, 3, "red", "panels"),
                        box(-13, 2, 33, 26, 1, 7, "brass")]),
    part("body_stern_windows", [box(-7, 5, 42, 14, 5, 0.5, "glass")]),
    part("body_benches", [box(-11, 11.5, -9, 8, 2, 7, "wood_lt"), box(3, 11.5, -9, 8, 2, 7, "wood_lt"),
                          box(-11, 11.5, 8, 8, 2, 7, "wood_lt"), box(3, 11.5, 8, 8, 2, 7, "wood_lt"),
                          box(-5, 11.5, 24, 10, 2, 7, "wood_lt")]),
    part("body_cushions", [box(-10.5, 11, -8.5, 7, 0.5, 6, "leather"), box(3.5, 11, -8.5, 7, 0.5, 6, "leather"),
                           box(-10.5, 11, 8.5, 7, 0.5, 6, "leather"), box(3.5, 11, 8.5, 7, 0.5, 6, "leather"),
                           box(-4.5, 11, 24.5, 9, 0.5, 6, "leather"), box(-5, 5, 31, 10, 7, 1.5, "leather")]),
    part("body_table", [box(-2.5, 9.5, 0, 5, 1, 6, "wood"), box(-0.5, 10.5, 2.5, 1, 4, 1, "brass"), box(-1.5, 8, 1, 2, 1.5, 2, "cream")]),
    part("body_helm", [box(-4, 4, -26, 8, 8, 1, "wood_lt"), box(-0.5, 8, -25.5, 1, 7, 1, "wood"),
                       box(-6, 10, -32, 12, 4.5, 4, "wood", "gauge")]),
    part("body_ropes", PARTY_ROPES + [mirror(b) for b in PARTY_ROPES]),
    part("body_envelope", PARTY_BAG + [mirror(b) for b in PARTY_BAG]),
    part("body_bands", PARTY_BANDS + [mirror(b) for b in PARTY_BANDS]),
    part("body_bridge", [box(-8, -36, -26, 16, 2, 4, "wood", "planks"), box(-8, -36, 22, 16, 2, 4, "wood", "planks"),
                         box(-1, -36, -22, 2, 1, 44, "brass")]),
    part("body_fins", [box(-1, -58, 28, 2, 22, 14, "red", "stripe:cream"), box(-1.5, -59, 27, 3, 1.5, 16, "brass"),
                       box(26, -40, 34, 12, 1.5, 12, "red"), box(-38, -40, 34, 12, 1.5, 12, "red")]),
    part("body_flag", [box(-0.5, -62, -24, 1, 27, 1, "brass"), box(0, -62, -23, 0.5, 9, 14, "cream", "sigil")]),
    part("body_wings", PARTY_WING + [mirror(b) for b in PARTY_WING]),
    part("body_pods", [box(30, 9, -6, 6, 6, 11, "brass", "rivets"), box(-36, 9, -6, 6, 6, 11, "brass", "rivets")]),
    part("glow_pods", [box(31, 7, -2, 4, 2, 4, "crystal"), box(-35, 7, -2, 4, 2, 4, "crystal")]),
    part("body_lanterns", [box(-14, 2, -33, 2, 4, 2, "brass"), box(12, 2, -33, 2, 4, 2, "brass"),
                           box(-14, -1, 33, 2, 4, 2, "brass"), box(12, -1, 33, 2, 4, 2, "brass")]),
    part("glow_lanterns", [box(-14.25, 2.5, -33.25, 2.5, 2.5, 2.5, "lamp"), box(11.75, 2.5, -33.25, 2.5, 2.5, 2.5, "lamp"),
                           box(-14.25, -0.5, 32.75, 2.5, 2.5, 2.5, "lamp"), box(11.75, -0.5, 32.75, 2.5, 2.5, 2.5, "lamp")]),
    part("engine_block", [box(-5, 6, 42.5, 10, 9, 5, "brass", "rivets")]),
    part("engine_glow", [box(-3, 4, 43, 6, 2, 4, "crystal")]),
    part("prop_l", [box(-39, 11, -8, 12, 2, 1, "iron"), box(-34, 6, -8, 2, 12, 1, "iron")], pivot=(-33, 12, -8)),
    part("prop_r", [box(27, 11, -8, 12, 2, 1, "iron"), box(32, 6, -8, 2, 12, 1, "iron")], pivot=(33, 12, -8)),
    part("prop_main", [box(-8, 9.5, 48, 16, 2, 1, "iron"), box(-1, 2.5, 48, 2, 16, 1, "iron")], pivot=(0, 10.5, 48)),
]
SUB_SIDE = [box(11, 8, -18, 3, 11, 36, "teal", "panels"), box(14, 11, -12, 1.5, 5, 24, "teal", "stripe:brass"),
            box(10, 6, -18, 2, 2, 36, "brass", "rivets")]
SUB_FIN = [box(15, 13, -6, 9, 1.5, 12, "brass"), box(24, 13, -3, 5, 1, 10, "teal"), box(29, 13, 1, 3, 1, 7, "teal")]
SUB_PORT = [box(15.5, 11.5, z, 0.75, 4, 4, "brass") for z in (-10, -2, 6)]
SUB_RIBS = [box(-11, -9, z, 22, 1, 1, "brass") for z in (-15, -1, 14)] + [
    b for z in (-15, -1, 14) for b in (box(-11, -8, z, 1, 15, 1, "brass"), box(10, -8, z, 1, 15, 1, "brass"))]
MODELS["submarine"] = [
    part("body_hull", [box(-11, 17, -20, 22, 5, 40, "teal", "panels"), box(-8, 22, -16, 16, 2, 32, "teal"),
                       box(-2, 23.5, -18, 4, 1.5, 36, "brass", "rivets")]),
    part("body_floor", [box(-11, 15.5, -18, 22, 1.5, 36, "wood_lt", "planks")]),
    part("body_sides", SUB_SIDE + [mirror(b) for b in SUB_SIDE]),
    part("body_ports", SUB_PORT + [mirror(b) for b in SUB_PORT]),
    part("glow_ports", [b for z in (-9.25, -1.25, 6.75) for b in (box(16, 12.25, z, 0.75, 2.5, 2.5, "lamp"), box(-16.75, 12.25, z, 0.75, 2.5, 2.5, "lamp"))]),
    # The nose: a round brass snout with two lamp eyes and a grin, so it reads as a fish from the front.
    part("body_nose", [box(-12, 8, -24, 24, 13, 6, "teal", "panels"), box(-9, 9, -28, 18, 11, 4, "teal"),
                       box(-6, 11, -31, 12, 7, 3, "brass", "rivets"), box(-7, 17.5, -29, 14, 1.5, 1.5, "dark")]),
    part("body_eyes", [box(-13, 8, -27, 6, 6, 4, "brass"), box(7, 8, -27, 6, 6, 4, "brass")]),
    part("glow_eyes", [box(-12, 9, -28, 4, 4, 1, "lamp", "lens"), box(8, 9, -28, 4, 4, 1, "lamp", "lens")]),
    part("body_tail", [box(-10, 7, 18, 20, 13, 6, "teal", "panels"), box(-7, 9, 24, 14, 9, 6, "teal"),
                       box(-4, 11, 30, 8, 5, 5, "brass", "rivets")]),
    part("body_fins", SUB_FIN + [mirror(b) for b in SUB_FIN] + [
        box(-1, -3, 24, 2, 12, 9, "teal", "stripe:brass"), box(-1, 18, 25, 2, 7, 8, "teal"),
        box(-1, -7, 30, 2, 6, 5, "teal"), box(4, 12.5, 30, 9, 1.5, 6, "teal"), box(-13, 12.5, 30, 9, 1.5, 6, "teal")]),
    part("body_canopy", [box(-10.5, -8.5, -14.5, 21, 15, 29, "glass", "clear")]),
    part("body_ribs", SUB_RIBS + [box(-0.5, -9.5, -15, 1, 1, 30, "brass"), box(-3, -11, -3, 6, 2, 5, "brass", "rivets")]),
    part("body_periscope", [box(5, -20, 9, 2, 12, 2, "brass"), box(4.5, -22, 6, 3, 3, 5, "brass")]),
    part("glow_periscope", [box(5, -21.5, 5.5, 2, 2, 0.5, "crystal")]),
    part("body_seats", [box(-5, 12, -9, 10, 3.5, 7, "leather"), box(-5, 5, -2, 10, 8, 1.5, "leather"),
                        box(-10, 12, 4, 9, 3.5, 7, "leather"), box(1, 12, 4, 9, 3.5, 7, "leather"),
                        box(-10, 6, 11, 20, 7, 1.5, "leather")]),
    part("body_helm", [box(-9, 9, -17, 18, 6.5, 3, "dark", "gauge"), box(-3, 6, -14, 6, 5, 0.75, "brass")]),
    part("engine_block", [box(-3, 8, 25, 6, 2, 5, "brass")]),
    part("engine_glow", [box(-2, 6.5, 26, 4, 1.5, 3, "crystal")]),
    part("prop_main", [box(-7, 12.5, 35, 14, 2, 1.5, "brass"), box(-1, 6.5, 35, 2, 14, 1.5, "brass"),
                       box(-1.5, 12, 34.5, 3, 3, 3, "iron")], pivot=(0, 13.5, 35)),
]
GLIDER_WING = [box(8, 12, -8, 9, 1, 24, "canvas", "stripe:teal"), box(17, 11.5, -2, 8, 1, 19, "canvas", "stripe:teal"),
               box(25, 11, 5, 6, 1, 13, "canvas", "stripe:teal"), box(8, 11, -9.5, 10, 1.5, 1.5, "brass"),
               box(17, 10.5, -3.5, 9, 1.5, 1.5, "brass"), box(25, 10, 3.5, 7, 1.5, 1.5, "brass"), box(31, 8, 6, 1, 5, 12, "teal")]
GLIDER_SKID = [box(7, 22, -24, 2.5, 2, 44, "wood_lt"), box(7, 20, -28, 2.5, 2, 4, "wood_lt"), box(7, 17, -30, 2.5, 3, 2, "wood_lt"),
               box(7.5, 18, -14, 1.5, 4, 1.5, "brass"), box(7.5, 18, 10, 1.5, 4, 1.5, "brass")]
MODELS["dune_glider"] = [
    part("body_board", [box(-7, 15, -20, 14, 3, 36, "teal", "stripe:cream"), box(-5, 14.5, -26, 10, 3, 6, "teal"),
                        box(-3, 13.5, -31, 6, 3, 5, "cream"), box(-1, 12, -34, 2, 3, 3, "brass")]),
    part("body_shield", [box(-6, 8, -17, 12, 6, 1, "glass", "clear"), box(-7, 7, -17, 1, 8, 1, "brass"),
                         box(6, 7, -17, 1, 8, 1, "brass"), box(-7, 6.5, -17, 14, 1, 1, "brass")]),
    part("body_bar", [box(-1, 7, -13, 2, 8, 1.5, "iron"), box(-7, 6, -13, 14, 1.5, 1.5, "brass"),
                      box(-8, 5.5, -13.5, 3, 2.5, 2.5, "dark"), box(5, 5.5, -13.5, 3, 2.5, 2.5, "dark")]),
    part("body_seats", [box(-4, 12, -6, 8, 3, 9, "leather"), box(-4, 11, 4, 8, 4, 9, "leather"), box(-4, 5, 13, 8, 8, 1.5, "leather")]),
    part("body_wings", GLIDER_WING + [mirror(b) for b in GLIDER_WING]),
    part("body_skids", GLIDER_SKID + [mirror(b) for b in GLIDER_SKID]),
    part("glow_skids", [box(7.5, 24, -20, 1.5, 0.5, 36, "crystal"), box(-9, 24, -20, 1.5, 0.5, 36, "crystal")]),
    part("body_tail", [box(-1, -2, 17, 2, 15, 9, "teal", "stripe:cream"), box(-1, -5, 21, 2, 4, 7, "cream"),
                       box(-1.5, -6, 20.5, 3, 1, 8, "brass"), box(-9, 1, 20, 18, 1, 6, "canvas")]),
    part("body_pennant", [box(-0.25, -4, 28, 0.5, 3, 10, "red")]),
    part("glow_lamp", [box(-2, 13, -31.5, 4, 2.5, 0.75, "lamp", "lens")]),
    part("engine_block", [box(-5, 10, 16, 10, 7, 6, "brass", "rivets")]),
    part("engine_glow", [box(-3, 11.5, 22, 6, 4, 2, "crystal")]),
]

for frame, side, rear in (("magic_mobile", 11, 23), ("magic_four_wheel", 14, 34),
                          ("magic_bike", 5, 18), ("river_boat", 10, 23),
                          ("party_airship", 14.5, 36), ("submarine", 16, 34), ("dune_glider", 6, 20)):
    plate = box(-side - 1, 14, -7, 1, 4, 18, "iron", "panels")
    MODELS[frame] += [
        part("upgrade_armour", [plate, mirror(plate)]),
        part("upgrade_cannon", [box(side - 5, 8, -10, 5, 5, 7, "iron"),
                                box(side - 5, 8, -17, 4, 4, 8, "dark"),
                                box(side - 5.5, 7.5, -17, 5, 5, 2, "brass")]),
        part("upgrade_boost", [box(-4, 12, rear - 5, 8, 5, 7, "iron"),
                               box(-3, 13, rear + 2, 6, 3, 2, "crystal")]),
    ]



def pack(model):
    """Shelf-pack every box's UV area; returns {(part, index): (u, v)} and the texture size."""
    boxes = [(name, i, b) for name, _, bs in model for i, b in enumerate(bs)]
    boxes.sort(key=lambda t: -uv_size(t[2])[1])
    for width in (64, 128, 256, 512, 1024):
        x = y = row = 0
        spots, ok = {}, True
        for name, i, b in boxes:
            bw, bh = uv_size(b)
            if bw > width:
                ok = False
                break
            if x + bw > width:
                x, y, row = 0, y + row, 0
            spots[(name, i)] = (x, y)
            x, row = x + bw, max(row, bh)
        height = y + row
        if ok and height <= width:
            size = 16
            while size < height:
                size *= 2
            return spots, width, size
    raise SystemExit("model too big to pack")


S = 4  # pixels per model unit: textures are painted at 4x the UV size, so decals have real detail
SCALE = {"royal_airship": 2, "party_airship": 2}  # the big airships at 2x keep their sheets at 2048 px


def clampc(c):
    return tuple(max(0, min(255, int(round(v)))) for v in c[:3])


def sh(c, k):
    return clampc([v * k for v in c])


def blend(a, b, t):
    return clampc([a[i] * (1 - t) + b[i] * t for i in range(3)])


class Face:
    """One face of a box on the texture, in pixels."""

    def __init__(self, img, x0, y0, w, h, kind):
        self.img, self.x0, self.y0, self.w, self.h, self.kind = img, x0, y0, w, h, kind

    def put(self, x, y, c):
        x, y = int(x), int(y)
        if 0 <= x < self.w and 0 <= y < self.h:
            self.img.putpixel((self.x0 + x, self.y0 + y), clampc(c) + (255,))

    def get(self, x, y):
        return self.img.getpixel((self.x0 + int(x), self.y0 + int(y)))[:3]

    def rect(self, x, y, w, h, c):
        for yy in range(max(0, int(y)), min(self.h, int(y + h))):
            for xx in range(max(0, int(x)), min(self.w, int(x + w))):
                self.put(xx, yy, c)

    def disc(self, cx, cy, r, c, ry=None):
        ry = ry or r
        for yy in range(int(cy - ry - 1), int(cy + ry + 2)):
            for xx in range(int(cx - r - 1), int(cx + r + 2)):
                if ((xx + .5 - cx) / r) ** 2 + ((yy + .5 - cy) / ry) ** 2 <= 1:
                    self.put(xx, yy, c)

    def ring(self, cx, cy, r, t, c):
        for yy in range(int(cy - r - 1), int(cy + r + 2)):
            for xx in range(int(cx - r - 1), int(cx + r + 2)):
                d = ((xx + .5 - cx) ** 2 + (yy + .5 - cy) ** 2) ** .5
                if r - t <= d <= r:
                    self.put(xx, yy, c)

    def line(self, x0, y0, x1, y1, c, t=1):
        n = int(max(abs(x1 - x0), abs(y1 - y0))) + 1
        for i in range(n):
            k = i / max(1, n - 1)
            self.rect(round(x0 + (x1 - x0) * k), round(y0 + (y1 - y0) * k), t, t, c)


def base(f, colour, light, dark, ink, noise):
    """Cel shading: one lit tone, a shadow band low on the sides, a rim light on top edges and an ink edge."""
    import random
    rng = random.Random(f.x0 * 7919 + f.y0)
    tone = {"top": light, "bottom": dark}.get(f.kind, colour)
    for y in range(f.h):
        for x in range(f.w):
            j = rng.randint(-noise, noise) if noise else 0
            f.put(x, y, [v + j for v in tone])
    if f.kind in ("side", "front", "back") and f.h >= 8:
        f.rect(0, f.h - max(2, f.h // 5), f.w, max(2, f.h // 5), sh(tone, .84))
        f.rect(0, 1, f.w, 1, sh(tone, 1.12))
    if f.kind == "top" and f.h >= 8:
        f.rect(0, f.h - 2, f.w, 1, sh(tone, 1.1))
    if ink:
        e = blend(sh(tone, .45), INK, .6)
        f.rect(0, 0, f.w, 1, e)
        f.rect(0, f.h - 1, f.w, 1, e)
        f.rect(0, 0, 1, f.h, e)
        f.rect(f.w - 1, 0, 1, f.h, e)


def flames(f):
    """Tongues of flame licking up from the bottom edge: a dark red rim, orange, and a yellow heart."""
    import math
    rim = (176, 30, 24)
    for x in range(1, f.w - 1):
        i = x / S
        tongue = (f.h - 3) * (0.3 + 0.55 * abs(math.sin(i * 0.62 + 0.6)) * (0.65 + 0.35 * math.sin(i * 0.23 + 1)))
        for k in range(int(round(tongue))):
            y = f.h - 2 - k
            c = FLAME_IN if k < tongue * 0.42 else FLAME_OUT if k < tongue - 2 else rim
            if k < tongue * 0.18:
                c = (255, 246, 190)
            f.put(x, y, c)


def sigil(f, big=False):
    """Our guild crest (original): a faceted lacrima diamond with brass wings, centred on the face."""
    r = min(f.w / 9, f.h / 3.6) if not big else min(f.w / 7, f.h / 3)
    if r < 3:
        return
    cx, cy = f.w / 2, f.h / 2
    brass, crystal = PAL["brass"], PAL["crystal"]
    for side in (-1, 1):  # three-feather wings
        for k in range(3):
            y = cy - r * .5 + k * r * .38
            x0, x1 = cx + side * r * .9, cx + side * (r * (2.3 - k * .35))
            f.line(x0, y, x1, y - r * (.55 - k * .2), brass[0], max(1, int(r / 4)))
            f.line(x0, y + 1, x1, y - r * (.55 - k * .2) + 1, brass[2], 1)
    for yy in range(int(cy - r - 2), int(cy + r + 3)):
        for xx in range(int(cx - r - 2), int(cx + r + 3)):
            d = abs(xx + .5 - cx) / r + abs(yy + .5 - cy) / (r * 1.2)
            if d <= 1.15:
                f.put(xx, yy, INK)
            if d <= 1:
                left, upper = xx < cx, yy < cy
                c = crystal[0] if (left and upper) else crystal[1] if (left or upper) else crystal[2]
                f.put(xx, yy, c)
    f.disc(cx - r * .35, cy - r * .45, max(1, r * .18), (235, 255, 250))


def planks(f, colour):
    import random
    rng = random.Random(f.x0 + f.y0 * 31)
    step = 3 * S
    for y in range(0, f.h, step):
        f.rect(1, y, f.w - 2, 1, sh(PAL[colour][2], .85))
        off = rng.randrange(0, 9 * S)
        for x in range(off % (9 * S), f.w, 9 * S):  # butt joints with two nails
            f.rect(x, y + 1, 1, step - 1, PAL[colour][2])
            f.put(x + 2, y + 2, (70, 60, 56))
            f.put(x + 2, y + step - 3, (70, 60, 56))
        for _ in range(f.w // 6):  # grain
            gx, gy = rng.randrange(1, max(2, f.w - 6)), y + rng.randrange(2, step - 1)
            f.rect(gx, gy, rng.randrange(3, 8), 1, sh(PAL[colour][1], .9))


def panels(f, colour):
    for x in range(0, f.w, 6 * S):
        f.rect(x, 1, 1, f.h - 2, PAL[colour][2])
        f.rect(x + 1, 1, 1, f.h - 2, PAL[colour][0])
        for y in range(4, f.h - 2, 8):
            f.put(x + 3, y, sh(PAL[colour][0], 1.1))


def grille(f):
    for y in range(3, f.h - 3, 3):
        f.rect(3, y, f.w - 6, 2, INK)
        f.rect(3, y - 1, f.w - 6, 1, (190, 190, 204))


def tread(f):
    for y in range(0, f.h, 6):
        for x in range(2, f.w - 2, 6):
            f.rect(x + (3 if (y // 6) % 2 else 0), y + 1, 3, 3, (26, 22, 30))


def hub(f, colour="brass"):
    """A wheel's rim: a chrome ring and five spokes over a dark well, cut round."""
    cx, cy, r = f.w / 2, f.h / 2, min(f.w, f.h) / 2
    f.disc(cx, cy, r, (200, 204, 214))
    f.disc(cx, cy, r * .82, (60, 56, 66))
    import math
    for k in range(5):
        a = k * 2 * math.pi / 5
        f.line(cx, cy, cx + math.cos(a) * r * .82, cy + math.sin(a) * r * .82, PAL[colour][1], max(1, int(r / 6)))
    f.disc(cx, cy, r * .3, PAL[colour][2])


def glass(f):
    for k in range(0, f.w + f.h, 14):  # diagonal reflections
        f.line(k, 1, k - f.h, f.h - 1, sh(PAL["glass"][0], 1.08), 2)
        f.line(k + 5, 1, k + 5 - f.h, f.h - 1, sh(PAL["glass"][0], 1.04), 1)


def lens(f):
    f.disc(f.w / 2, f.h / 2, min(f.w, f.h) / 2 - 1, (255, 255, 236))
    f.disc(f.w / 2 - 1, f.h / 2 - 1, max(1, min(f.w, f.h) / 5), WHITE_HOT)


def rivets(f, colour):
    for x in range(3, f.w - 2, 2 * S):
        for y in (2, f.h - 4):
            if 0 < y < f.h - 1:
                f.put(x, y, sh(PAL[colour][0], 1.2))
                f.put(x + 1, y + 1, PAL[colour][2])


def stripe(f, colour):
    band = PAL[colour][1]
    mid = f.h // 3
    f.rect(1, mid, f.w - 2, max(2, S), band)
    f.rect(1, mid + max(2, S) + 1, f.w - 2, 1, band)
    f.rect(1, mid - 1, f.w - 2, 1, sh(band, 1.2))


def gauge(f):
    for cx in (f.w * .3, f.w * .7):
        f.disc(cx, f.h / 2, min(f.w / 5, f.h / 2) - 1, (30, 28, 36))
        f.disc(cx, f.h / 2, min(f.w / 5, f.h / 2) - 2, (236, 230, 206))
        f.line(cx, f.h / 2, cx + 2, f.h / 2 - 3, (200, 40, 40))


WHITE_HOT = (255, 255, 255)


def decorate(f, decal, colour):
    if f.w < 3 or f.h < 3:
        return
    k = f.kind
    if decal == "flames" and k == "side":
        flames(f)
    elif decal == "flametop" and k == "top":
        flames(f)
    elif decal == "sigil" and k in ("side", "top"):
        sigil(f)
    elif decal == "bigsigil" and k in ("side", "top"):
        sigil(f, True)
    elif decal == "planks" and k != "bottom":
        planks(f, colour)
    elif decal == "panels":
        panels(f, colour)
    elif decal == "grille" and k == "front":
        grille(f)
    elif decal == "tread" and k in ("front", "back", "top", "bottom"):
        tread(f)
    elif decal == "glass":
        glass(f)
    elif decal == "lens" and k == "front":
        lens(f)
    elif decal == "rivets" and k in ("side", "front", "back"):
        rivets(f, colour)
    elif decal == "gauge" and k == "back":
        gauge(f)
    elif decal.startswith("stripe:") and k in ("side", "front", "back"):
        stripe(f, decal.split(":")[1])


def paint(img, u, v, b, name):
    light, mid, dark = PAL[b[6]]
    U, V = u * S, v * S
    W, H, D = (max(1, int(round(t * S))) for t in b[3:6])  # exact sizes: the game maps UVs from the float box
    faces = [Face(img, U + D, V, W, D, "top"), Face(img, U + D + W, V, W, D, "bottom"),
             Face(img, U, V + D, D, H, "side"), Face(img, U + D, V + D, W, H, "front"),
             Face(img, U + D + W, V + D, D, H, "side"), Face(img, U + 2 * D + W, V + D, W, H, "back")]
    tyre, rim = "tyre" in b[7], "rim" in b[7]
    for f in faces:  # "smooth": no ink on top or front, so stacked steps read as one slope
        smooth = "smooth" in b[7] and f.kind in ("top", "front")
        base(f, mid if f.kind != "top" or not smooth else light, light, dark, not smooth, 0)
        if smooth:
            f.rect(0, 0, f.w, f.h, light)
    for decal in b[7]:
        for f in faces:
            decorate(f, decal, b[6])
    if tyre:  # plain sidewalls, so the four steps read as one round tyre; grooves where it meets the road
        for f in faces:
            f.rect(0, 0, f.w, f.h, mid if f.kind == "side" else dark)
            if f.kind != "side":
                for y in range(0, f.h, 4):
                    f.rect(f.w // 4, y, f.w - 2 * (f.w // 4), 2, light)
    if rim:  # only its two round sides are there
        for f in faces:
            if f.kind == "side":
                hub(f)
            r = min(f.w, f.h) / 2
            for yy in range(f.h):
                for xx in range(f.w):
                    if f.kind != "side" or (xx + .5 - f.w / 2) ** 2 + (yy + .5 - f.h / 2) ** 2 > r * r:
                        f.img.putpixel((f.x0 + xx, f.y0 + yy), (0, 0, 0, 0))
    if b[6] == "crystal":
        for f in faces:
            f.rect(1, 1, max(1, f.w // 4), f.h - 2, PAL["crystal"][0])
            f.put(2, 2, (240, 255, 252))
    if b[6] in ("lamp", "taillight") and "lens" not in b[7]:
        for f in faces:
            f.rect(1, 1, f.w - 2, max(1, f.h // 3), sh(PAL[b[6]][0], 1.08))
    if b[6] == "glass" and "glass" not in b[7]:
        for f in faces:
            if f.kind in ("front", "back"):
                glass(f)
    if "clear" in b[7]:  # a dome to look through: only its edges and a few glints are there
        for f in faces:
            for yy in range(2, f.h - 2):
                for xx in range(2, f.w - 2):
                    if f.kind == "bottom" or (xx + yy) % 46 not in (0, 1, 7):
                        f.img.putpixel((f.x0 + xx, f.y0 + yy), (0, 0, 0, 0))


def lifts(model):
    """How far each box is swollen so that no two faces lie in one plane and flicker (see tools/art/settle.py)."""
    flat = {"bones": [{"n": name, "o": list(pivot), "c": [[*b[:6], 0, 0, 0] for b in bs]} for name, pivot, bs in model]}
    settle(flat)
    return {(bone["n"], i): c[8] for bone in flat["bones"] for i, c in enumerate(bone["c"])}


def fmt(v):
    return f"{float(v):g}F"


def java(models):
    out = ["package com.arcaneguilds.world.edolas.vehicle.client;", "",
           "import com.arcaneguilds.world.edolas.vehicle.VehicleFrame;",
           "import net.minecraft.client.model.geom.PartPose;",
           "import net.minecraft.client.model.geom.builders.CubeDeformation;",
           "import net.minecraft.client.model.geom.builders.CubeListBuilder;",
           "import net.minecraft.client.model.geom.builders.LayerDefinition;",
           "import net.minecraft.client.model.geom.builders.MeshDefinition;",
           "import net.minecraft.client.model.geom.builders.PartDefinition;", "",
           "/** GENERATED by tools/art/edolas/make_vehicles.py from its MODELS table. Edit the table, not this file. */",
           "public final class VehicleModels {", "    private VehicleModels() {}", ""]
    out += ["    public static LayerDefinition of(VehicleFrame frame) {", "        return switch (frame) {"]
    for frame, (method, _) in models.items():
        out.append(f"            case {frame} -> {method}();")
    out += ["        };", "    }", "", "    public static String[] parts(VehicleFrame frame) {",
            "        return switch (frame) {"]
    for frame, (_, model) in models.items():
        names = ", ".join(f'"{n}"' for n, _, _ in model)
        out.append(f"            case {frame} -> new String[] {{{names}}};")
    out += ["        };", "    }"]
    for frame, (method, model) in models.items():
        spots, tw, th = pack(model)
        grow = lifts(model)
        out += ["", f"    static LayerDefinition {method}() {{", "        MeshDefinition mesh = new MeshDefinition();",
                "        PartDefinition root = mesh.getRoot();"]
        for name, (px, py, pz), bs in model:
            cubes = "".join(
                f".texOffs({spots[(name, i)][0]}, {spots[(name, i)][1]}).addBox({fmt(x)}, {fmt(y)}, {fmt(z)}, "
                f"{fmt(w)}, {fmt(h)}, {fmt(d)}" + (f", new CubeDeformation({fmt(grow[name, i])}))" if grow[name, i] else ")") for i, (x, y, z, w, h, d, *_) in enumerate(bs))
            out.append(f'        root.addOrReplaceChild("{name}", CubeListBuilder.create(){cubes}, '
                       f"PartPose.offset({fmt(px)}, {fmt(py)}, {fmt(pz)}));")
        out += [f"        return LayerDefinition.create(mesh, {tw}, {th});", "    }"]
    out.append("}")
    return "\n".join(out) + "\n"


# ---- item icons (16x16) ----

def icon():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def rect(img, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if 0 <= x < 16 and 0 <= y < 16:
                img.putpixel((x, y), c + (255,) if len(c) == 3 else c)


def outline(img):
    solid = {(x, y) for y in range(16) for x in range(16) if img.getpixel((x, y))[3]}
    for x, y in list(solid):
        for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if 0 <= nx < 16 and 0 <= ny < 16 and (nx, ny) not in solid:
                img.putpixel((nx, ny), INK + (255,))
    return img


def wheel_icon(img, cx, cy):
    rect(img, cx - 1, cy - 1, cx + 1, cy + 1, PAL["tire"][1])
    img.putpixel((cx, cy), PAL["brass"][1] + (255,))


def cart_icon():
    img = icon()
    rect(img, 2, 8, 13, 9, PAL["cream"][1]); rect(img, 2, 8, 13, 8, PAL["cream"][0])
    rect(img, 1, 7, 4, 9, PAL["teal"][1]); rect(img, 4, 7, 8, 7, PAL["teal"][1])
    rect(img, 9, 5, 10, 7, PAL["leather"][1]); rect(img, 11, 2, 11, 7, PAL["brass"][1]); rect(img, 9, 2, 11, 2, PAL["brass"][1])
    img.putpixel((2, 6), PAL["crystal"][1] + (255,)); img.putpixel((3, 6), PAL["crystal"][0] + (255,))
    wheel_icon(img, 4, 11); wheel_icon(img, 11, 11)
    return outline(img)


def mobile_icon():
    img = icon()
    rect(img, 1, 7, 6, 10, PAL["royal"][1]); rect(img, 1, 7, 6, 7, PAL["royal"][0]); rect(img, 7, 8, 14, 10, PAL["royal"][1])
    rect(img, 7, 9, 13, 9, PAL["cream"][1]); rect(img, 7, 4, 7, 7, PAL["glass"][1]); rect(img, 9, 5, 9, 7, PAL["leather"][1])
    rect(img, 13, 5, 13, 7, PAL["leather"][1]); rect(img, 3, 6, 4, 6, PAL["crystal"][1]); rect(img, 1, 8, 1, 9, PAL["lamp"][1])
    wheel_icon(img, 4, 11); wheel_icon(img, 11, 11)
    return outline(img)


def boat_icon():
    img = river_icon()
    swap = {PAL["ivory"][1]: PAL["wood"][1], PAL["teal"][1]: PAL["brass"][2]}
    for y in range(16):
        for x in range(16):
            c = img.getpixel((x, y))
            if c[:3] in swap:
                img.putpixel((x, y), swap[c[:3]] + (255,))
    return img


def four_wheel_icon():
    img = icon()
    for x in range(1, 15):  # the wedge: low nose, high tail
        top = 9 - (x - 1) * 4 // 13
        rect(img, x, top, x, 10, PAL["red"][1])
    rect(img, 6, 9, 9, 10, FLAME_OUT); rect(img, 7, 10, 8, 10, FLAME_IN); rect(img, 3, 10, 4, 10, FLAME_OUT)
    rect(img, 5, 6, 5, 7, PAL["glass"][1]); rect(img, 12, 4, 14, 4, PAL["dark"][1])
    img.putpixel((1, 9), PAL["lamp"][1] + (255,)); img.putpixel((11, 5), PAL["crystal"][1] + (255,))
    wheel_icon(img, 3, 12); wheel_icon(img, 12, 12)
    return outline(img)


def river_icon():
    img = icon()
    for x in range(1, 15):
        top = 8 if 2 < x < 13 else 9
        rect(img, x, top, x, 11 - (x < 3 or x > 12), PAL["ivory"][1])
    rect(img, 2, 10, 13, 10, PAL["teal"][1]); rect(img, 3, 8, 12, 8, PAL["brass"][1])
    rect(img, 5, 6, 5, 7, PAL["glass"][1]); rect(img, 12, 6, 14, 7, PAL["brass"][1])
    rect(img, 9, 3, 9, 7, PAL["brass"][1]); rect(img, 10, 3, 11, 4, PAL["red"][1])
    img.putpixel((13, 5), PAL["crystal"][1] + (255,))
    return outline(img)


def sky_icon():
    img = icon()
    rect(img, 2, 2, 13, 6, PAL["envelope"][1]); rect(img, 3, 1, 12, 1, PAL["envelope"][0])
    rect(img, 1, 3, 1, 5, PAL["envelope"][1]); rect(img, 14, 1, 14, 6, PAL["royal"][1])
    rect(img, 4, 7, 4, 9, PAL["brass"][1]); rect(img, 11, 7, 11, 9, PAL["brass"][1])
    rect(img, 3, 10, 12, 12, PAL["wood"][1]); rect(img, 3, 10, 12, 10, PAL["brass"][1])
    img.putpixel((7, 4), PAL["crystal"][1] + (255,)); img.putpixel((8, 4), PAL["crystal"][1] + (255,))
    img.putpixel((2, 11), PAL["lamp"][1] + (255,))
    return outline(img)


def airship_icon():
    img = icon()
    rect(img, 1, 1, 14, 5, PAL["envelope"][1]); rect(img, 2, 0, 13, 0, PAL["envelope"][0])
    rect(img, 4, 1, 4, 5, PAL["brass"][1]); rect(img, 11, 1, 11, 5, PAL["brass"][1])
    rect(img, 3, 6, 3, 8, PAL["brass"][1]); rect(img, 12, 6, 12, 8, PAL["brass"][1])
    rect(img, 1, 9, 14, 12, PAL["royal"][1]); rect(img, 1, 9, 14, 9, PAL["brass"][1])
    rect(img, 2, 11, 13, 11, PAL["ivory"][1]); rect(img, 11, 7, 14, 8, PAL["ivory"][1])
    img.putpixel((0, 10), PAL["lamp"][1] + (255,)); img.putpixel((15, 3), PAL["royal"][1] + (255,))
    img.putpixel((7, 3), PAL["crystal"][1] + (255,)); img.putpixel((8, 3), PAL["crystal"][1] + (255,))
    return outline(img)


def engine_icon(level):
    img = icon()
    rect(img, 3, 5, 12, 12, PAL["brass"][1]); rect(img, 3, 5, 12, 5, PAL["brass"][0])
    rect(img, 3, 12, 12, 12, PAL["brass"][2]); rect(img, 6, 2, 9, 4, PAL["crystal"][1])
    img.putpixel((6, 2), PAL["crystal"][0] + (255,))
    for i in range(level):
        rect(img, 5 + 2 * i, 8, 5 + 2 * i, 10, INK)
    return outline(img)


def blueprint_icon(level):
    img = icon()
    rect(img, 2, 2, 13, 13, (52, 98, 170)); rect(img, 2, 2, 13, 2, (80, 130, 204))
    for x, y in ((5, 6), (6, 6), (7, 6), (8, 6), (9, 6), (10, 6), (5, 7), (10, 7), (5, 8), (10, 8), (5, 9), (6, 9),
                 (7, 9), (8, 9), (9, 9), (10, 9), (7, 4), (8, 4), (7, 5), (8, 5)):
        img.putpixel((x, y), (220, 236, 255, 255))
    for i in range(level):
        img.putpixel((5 + 2 * i, 11), (255, 232, 140, 255))
    return outline(img)


def party_icon():
    img = icon()
    for x in (1, 9):
        rect(img, x, 1, x + 5, 5, PAL["red"][1]); rect(img, x + 1, 0, x + 4, 0, PAL["red"][0])
        rect(img, x + 2, 1, x + 3, 5, PAL["brass"][1])
    rect(img, 3, 6, 3, 9, PAL["brass"][1]); rect(img, 12, 6, 12, 9, PAL["brass"][1])
    rect(img, 1, 9, 14, 12, PAL["wood"][1]); rect(img, 1, 9, 14, 9, PAL["brass"][1]); rect(img, 3, 13, 12, 13, PAL["wood"][2])
    rect(img, 0, 7, 1, 10, PAL["cream"][1]); rect(img, 6, 10, 9, 11, PAL["red"][1])
    return outline(img)


def submarine_icon():
    img = icon()
    rect(img, 2, 7, 12, 12, PAL["teal"][1]); rect(img, 1, 8, 1, 11, PAL["brass"][1]); rect(img, 3, 7, 11, 7, PAL["brass"][1])
    rect(img, 4, 3, 10, 6, PAL["glass"][1]); rect(img, 5, 3, 6, 4, PAL["glass"][0]); rect(img, 9, 1, 9, 3, PAL["brass"][1])
    rect(img, 13, 6, 14, 8, PAL["teal"][2]); rect(img, 13, 11, 14, 13, PAL["teal"][2]); rect(img, 13, 9, 13, 10, PAL["brass"][1])
    for x in (2, 5, 8):
        rect(img, x, 9, x + 1, 10, PAL["lamp"][1])
    return outline(img)


def glider_icon():
    img = icon()
    for i in range(6):
        rect(img, 1 + i, 9 - i, 2 + i, 10 - i // 2, PAL["canvas"][1]); rect(img, 13 - i, 9 - i, 14 - i, 10 - i // 2, PAL["canvas"][1])
    rect(img, 6, 3, 9, 12, PAL["teal"][1]); rect(img, 7, 1, 8, 3, PAL["cream"][1]); rect(img, 7, 6, 8, 8, PAL["leather"][1])
    rect(img, 6, 12, 9, 13, PAL["crystal"][1]); rect(img, 1, 9, 2, 9, PAL["teal"][1]); rect(img, 13, 9, 14, 9, PAL["teal"][1])
    return outline(img)


def bike_icon():
    img = icon()
    rect(img, 2, 9, 6, 13, (58, 58, 73))
    rect(img, 10, 9, 14, 13, (58, 58, 73))
    rect(img, 4, 11, 5, 12, (164, 169, 171))
    rect(img, 11, 11, 12, 12, (164, 169, 171))
    rect(img, 5, 8, 11, 10, (57, 151, 150))
    rect(img, 10, 5, 11, 9, (194, 150, 65))
    rect(img, 9, 4, 12, 5, (222, 181, 91))
    rect(img, 4, 7, 7, 8, (114, 55, 48))
    return outline(img)


def part_icon(kind):
    img = icon()
    iron, dark, brass, wood, gem = (156, 161, 170), (66, 68, 82), (222, 175, 87), (142, 94, 63), (102, 224, 204)
    if kind == "chassis":
        rect(img, 3, 3, 5, 13, iron)
        rect(img, 10, 3, 12, 13, iron)
        rect(img, 4, 5, 11, 6, iron)
        rect(img, 4, 10, 11, 11, iron)
    elif kind == "wheel":
        rect(img, 4, 2, 11, 13, dark)
        rect(img, 2, 4, 13, 11, dark)
        rect(img, 5, 5, 10, 10, iron)
        rect(img, 7, 7, 8, 8, brass)
    elif kind == "hull":
        rect(img, 2, 6, 13, 9, wood)
        rect(img, 3, 10, 12, 11, wood)
        rect(img, 4, 12, 11, 12, wood)
        rect(img, 2, 6, 13, 6, brass)
    elif kind == "seat":
        rect(img, 4, 2, 9, 10, wood)
        rect(img, 4, 8, 12, 11, (165, 74, 58))
        rect(img, 5, 12, 11, 13, iron)
    elif kind == "se_plug":
        rect(img, 3, 6, 9, 11, iron)
        rect(img, 9, 7, 12, 7, brass)
        rect(img, 9, 10, 12, 10, brass)
        rect(img, 4, 7, 6, 10, gem)
        rect(img, 1, 8, 3, 9, dark)
    elif kind == "plating":
        rect(img, 3, 4, 12, 11, dark)
        rect(img, 4, 3, 11, 12, iron)
        rect(img, 5, 5, 10, 5, brass)
        rect(img, 5, 10, 10, 10, brass)
    elif kind == "cannon":
        rect(img, 2, 6, 8, 10, dark)
        rect(img, 8, 6, 13, 8, iron)
        rect(img, 11, 5, 13, 9, brass)
        rect(img, 4, 7, 6, 8, gem)
        rect(img, 4, 11, 7, 12, iron)
    elif kind == "boost":
        rect(img, 4, 3, 11, 12, iron)
        rect(img, 5, 5, 10, 9, gem)
        rect(img, 5, 12, 10, 13, brass)
        rect(img, 7, 4, 8, 10, (202, 255, 242))
    return outline(img)


ICONS = {"lacrima_cart": cart_icon, "magic_four_wheel": four_wheel_icon, "river_skiff": river_icon,
         "sky_skiff": sky_icon, "royal_airship": airship_icon,
         "magic_mobile": mobile_icon, "magic_bike": bike_icon, "river_boat": boat_icon,
         "party_airship": party_icon, "submarine": submarine_icon, "dune_glider": glider_icon,
         "dune_glider_blueprint": lambda: blueprint_icon(1), "submarine_blueprint": lambda: blueprint_icon(3),
         "party_airship_blueprint": lambda: blueprint_icon(4),
         **{f"{name}_blueprint": (lambda n=n: blueprint_icon(n))
            for n, name in enumerate(("magic_bike", "magic_mobile", "river_boat", "magic_four_wheel"), 1)},
         **{name: (lambda kind=kind: part_icon(kind)) for name, kind in {
             "vehicle_chassis": "chassis", "vehicle_wheel": "wheel", "vehicle_hull": "hull",
             "vehicle_seat": "seat", "se_plug": "se_plug", "vehicle_armour_plating": "plating",
             "mounted_lacrima_cannon": "cannon", "vehicle_boost": "boost"}.items()},
         **{f"{t}_engine": (lambda n=n: engine_icon(n)) for n, t in ((1, "spark"), (2, "flame"), (3, "sky"))},
         **{f"{t}_engine_blueprint": (lambda n=n: blueprint_icon(n)) for n, t in ((1, "spark"), (2, "flame"), (3, "sky"))}}

FRAMES = {"CART": "lacrima_cart", "FOUR_WHEEL": "magic_four_wheel", "RIVER_SKIFF": "river_skiff",
          "SKY_SKIFF": "sky_skiff", "ROYAL_AIRSHIP": "royal_airship",
          "MAGIC_MOBILE": "magic_mobile", "MAGIC_BIKE": "magic_bike", "RIVER_BOAT": "river_boat",
          "PARTY_AIRSHIP": "party_airship", "SUBMARINE": "submarine", "DUNE_GLIDER": "dune_glider"}

if __name__ == "__main__":
    methods = {}
    for frame, name in FRAMES.items():
        model = MODELS[name]
        S = SCALE.get(name, 4)
        spots, tw, th = pack(model)
        img = Image.new("RGBA", (tw * S, th * S), (0, 0, 0, 0))
        for pname, _, bs in model:
            for i, b in enumerate(bs):
                paint(img, *spots[(pname, i)], b, pname)
        out = RES / f"textures/entity/vehicle/{name}.png"
        out.parent.mkdir(parents=True, exist_ok=True)
        img.save(out)
        print("wrote", out, f"{tw}x{th} units, {tw * S}x{th * S} px")
        methods[frame] = ("".join(p.title() if i else p for i, p in enumerate(name.split("_"))), model)
    JAVA.parent.mkdir(parents=True, exist_ok=True)
    JAVA.write_text(java(methods))
    print("wrote", JAVA)
    for item, make in ICONS.items():
        out = RES / f"textures/item/{item}.png"
        make().save(out)
        (RES / f"models/item/{item}.json").write_text(json.dumps(
            {"parent": "minecraft:item/generated", "textures": {"layer0": f"arcaneguilds:item/{item}"}}, indent=2) + "\n")
    print("wrote", len(ICONS), "item icons")
