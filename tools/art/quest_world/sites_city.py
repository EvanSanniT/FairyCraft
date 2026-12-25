"""The one build inside the city: the hall of the Magic Council, on top of the hill over the Northeast Mine.

Evan, Dec 25 2026: there is one Council and its hall stands in the city. In the show the Council sits at Era, in a great
white house on a mountain, so this one crowns the only hill with room. The mine under it, its mouth in the south and the
fields round it stay as they are: nothing is set below the hill's own surface.
"""
import math
from pathlib import Path

import numpy as np

from kit import Site

SITES = {}
COS, SIN, TAU = math.cos, math.sin, math.tau
F = 17                                                          # the hall's floor: y 79 on the hub map, whose streets are y 1 (63)
STONE = ("stone_bricks", "stone_bricks", "polished_andesite", "andesite", "stone_bricks", "mossy_stone_bricks")
WHITE = ("smooth_quartz", "smooth_quartz", "calcite", "quartz_block")
ROOF = ("waxed_oxidized_cut_copper", "waxed_oxidized_cut_copper", "waxed_oxidized_copper", "waxed_weathered_cut_copper")
#: how high the hill is round the middle (146, -62), read from the map: a letter a column, a = the street
HILL = Path(__file__).with_name("council_hill.txt").read_text().split()


def site(f):
    SITES[f.__name__] = f
    return f


def hill(x, z):
    c = HILL[z + 31][x + 31]
    return 0 if c == "." else ord(c) - 96


def emblem(put):
    """The Council's scales in gold on blue, 9 wide and 11 high: put(across, up, block)."""
    for u in range(-4, 5):
        for h in range(11):
            if abs(u) < 4 or 0 < h < 10: put(u, h, "blue_concrete")
    for h in range(1, 10): put(0, h, "gold_block")
    for u in range(-3, 4): put(u, 8, "gold_block")
    for q in (-3, 3): put(q, 7, "gold_block"), put(q, 6, "gold_block")
    for q in (-1, 1):
        for u in (2, 3): put(q * u, 5, "raw_gold_block")
        put(q, 1, "gold_block")
    put(0, 10, "gold_block")


@site
def council_hall():
    """A round white hall under a green copper dome, four towers, a portico with the scales over it and a long flight of
    steps down the side of the hill. Inside: the Council's nine seats round a magic circle, the archive and two cells."""
    s = Site("council_hall", "The Hall of the Magic Council", (31, 31), 60, 33, depth=0)
    X, Z = np.arange(-31, 32), np.arange(-31, 32)

    # the crag it stands on is walled up to a round terrace; every wall ends on the hill
    s.cyl(0, F + 1, F + 26, 0, 21.6, "air")
    for x in X:
        for z in Z:
            r = math.hypot(x, z)
            if r > 22.5: continue
            low = max(hill(x, z) + 1, 1)
            if r > 20.4:
                for y in range(low, F): s.set(x, y, z, STONE)
            for y in range(max(low, F - 2), F): s.set(x, y, z, "stone_bricks")
    for i in range(24):                                              # buttresses lean against the terrace, but not over the mine's mouth
        a = (i + .5) * TAU / 24
        for d, top in ((23.2, F - 2), (24.2, F - 6)):
            x, z = round(d * COS(a)), round(d * SIN(a))
            if z > 17 and x > -8: continue
            for y in range(max(hill(x, z) + 1, 1), top + 1): s.set(x, y, z, "polished_andesite" if y == top else STONE)
    s.disc(0, F, 0, 22.5, ("polished_andesite", "smooth_stone", "stone_bricks")), s.disc(0, F, 0, 22.5, "polished_deepslate", 21.4)
    for i in range(72):
        a = i * TAU / 72
        x, z = round(21.9 * COS(a)), round(21.9 * SIN(a))
        if z > 17 and -13 < x < -2: continue                         # the steps come up here
        s.set(x, F + 1, z, "stone_brick_wall")
        if i % 6 == 0: s.set(x, F + 1, z, "chiseled_stone_bricks"), s.set(x, F + 2, z, "stone_brick_wall"), s.set(x, F + 3, z, "lantern")

    # the hall: a ring of white wall with tall windows between pillars
    s.cyl(0, F, F, 0, 16, ("polished_diorite", "smooth_quartz"))
    s.tube(0, F + 1, F + 12, 0, 16.4, WHITE, 1.6), s.tube(0, F + 1, F + 2, 0, 16.9, "polished_andesite", 1.4)
    s.tube(0, F + 12, F + 12, 0, 17.4, "smooth_quartz", 2.6), s.tube(0, F + 13, F + 13, 0, 17.4, "gold_block", 1), s.tube(0, F + 13, F + 13, 0, 16.4, "smooth_quartz", 6.5)
    for i in range(20):
        a = (i + .5) * TAU / 20
        for y in range(F + 1, F + 12): s.set(17 * COS(a), y, 17 * SIN(a), "quartz_pillar")
        b = i * TAU / 20
        for y in range(F + 4, F + 11):
            for d in (-.045, 0, .045):
                for r in (15.3, 16.1): s.set(r * COS(b + d), y, r * SIN(b + d), "light_blue_stained_glass" if y < F + 9 else "blue_stained_glass")
    for i in range(48): s.set(17.2 * COS(i * TAU / 48), F + 14, 17.2 * SIN(i * TAU / 48), "stone_brick_wall" if i % 4 else "polished_andesite")

    # the drum and the dome, open to the hall below
    s.tube(0, F + 13, F + 20, 0, 11.4, WHITE, 1.4), s.tube(0, F + 20, F + 20, 0, 12.4, "smooth_quartz", 2.4)
    for i in range(16):
        a = i * TAU / 16
        for y in range(F + 15, F + 19):
            for r in (10.2, 10.9): s.set(r * COS(a), y, r * SIN(a), "yellow_stained_glass"), s.set(r * COS(a + .09), y, r * SIN(a + .09), "yellow_stained_glass")
        for y in range(F + 14, F + 20): s.set(12 * COS(a + TAU / 32), y, 12 * SIN(a + TAU / 32), "quartz_pillar")
    for y in range(0, 13):
        r = 11.9 * math.sqrt(max(0, 1 - (y / 12.6) ** 2))
        s.disc(0, F + 21 + y, 0, r, ROOF, max(-1, r - 2.2 if y < 11 else -1))
        for i in range(8): s.set(r * COS(i * TAU / 8), F + 21 + y, r * SIN(i * TAU / 8), "gold_block")
    s.cyl(0, F + 33, F + 33, 0, 3, "smooth_quartz")
    for i in range(8): s.box(2.6 * COS(i * TAU / 8), F + 34, 2.6 * SIN(i * TAU / 8), 2.6 * COS(i * TAU / 8), F + 36, 2.6 * SIN(i * TAU / 8), "quartz_pillar")
    s.box(0, F + 34, 0, 0, F + 36, 0, "sea_lantern"), s.cone(0, F + 37, 0, 3.4, 4, ROOF), s.box(0, F + 41, 0, 0, F + 42, 0, "gold_block"), s.set(0, F + 43, 0, "lightning_rod")

    # four towers with pointed roofs and long blue banners
    for q in (1, 3, 5, 7):
        a = q * TAU / 8
        x, z = 16.5 * COS(a), 16.5 * SIN(a)
        s.cyl(x, F + 1, F + 22, z, 3.6, WHITE), s.tube(x, F + 1, F + 2, z, 4, "polished_andesite", 1)
        s.tube(x, F + 13, F + 13, z, 4.3, "gold_block", 1), s.tube(x, F + 22, F + 22, z, 4.5, "smooth_quartz", 2)
        s.cone(x, F + 23, z, 4.6, 9, ROOF), s.set(x, F + 32, z, "gold_block"), s.set(x, F + 33, z, "lightning_rod")
        for k in range(8):
            b = k * TAU / 8
            for y in range(F + 17, F + 21): s.set(x + 3.6 * COS(b), y, z + 3.6 * SIN(b), "yellow_stained_glass" if k % 2 == 0 else "quartz_pillar")
        for d in (-.22, 0, .22):
            for y in range(F + 5, F + 13): s.set(x + 4.2 * COS(a + d), y, z + 4.2 * SIN(a + d), "blue_wool" if y > F + 5 or not d else "air")
            s.set(x + 4.2 * COS(a + d), F + 9, z + 4.2 * SIN(a + d), "gold_block" if not d else "blue_wool")

    # the portico: six pillars, a gable, the scales
    s.box(-7, F + 1, 13, 7, F + 12, 19, "air"), s.box(-7, F, 14, 7, F, 20, "smooth_quartz")
    for x in (-7, -4, 4, 7):
        s.box(x, F + 1, 20, x, F + 10, 20, "quartz_pillar"), s.set(x, F + 1, 20, "chiseled_quartz_block"), s.set(x, F + 10, 20, "chiseled_quartz_block")
        s.box(x, F + 1, 17, x, F + 10, 17, "quartz_pillar")
    s.box(-8, F + 11, 14, 8, F + 11, 21, "smooth_quartz"), s.box(-8, F + 12, 21, 8, F + 12, 21, "gold_block"), s.box(-8, F + 12, 14, 8, F + 12, 20, "smooth_quartz")
    for k in range(9):
        w = 8 - k
        s.box(-w, F + 13 + k, 15, w, F + 13 + k, 20, WHITE)
        for q in (-1, 1): s.box(q * (w + 1), F + 13 + k, 14, q * (w + 1), F + 13 + k, 21, ROOF)
    s.box(0, F + 22, 14, 0, F + 22, 21, "gold_block")
    emblem(lambda u, h, b: s.set(u, F + 12 + h, 21, b) if abs(u) <= 8 - max(0, h - 1) else None)
    s.box(-7, F + 1, 13, 7, F + 11, 14, WHITE)
    s.box(-2, F + 1, 13, 2, F + 6, 14, "air"), s.box(-1, F + 7, 13, 1, F + 7, 14, "air"), s.box(-3, F + 1, 14, -3, F + 7, 14, "polished_deepslate"), s.box(3, F + 1, 14, 3, F + 7, 14, "polished_deepslate")
    s.box(-2, F + 8, 14, 2, F + 8, 14, "gold_block")
    for q in (-1, 1):
        s.box(q * 5, F + 3, 15, q * 6, F + 9, 15, "blue_wool"), s.set(q * 5, F + 6, 15, "gold_block"), s.set(q * 6, F + 6, 15, "gold_block")
        s.set(q * 3, F + 10, 17, "lantern[hanging=true]"), s.set(q * 6, F + 1, 18, "dark_oak_planks")
    s.box(-1, F, 9, 1, F, 21, "blue_concrete"), s.box(-2, F, 9, -2, F, 21, "gold_block"), s.box(2, F, 9, 2, F, 21, "gold_block")

    # inside: a magic circle to stand in, and the nine seats above it
    s.disc(0, F, 0, 9.4, "blue_concrete", 8.4), s.disc(0, F, 0, 8.4, "polished_diorite"), s.disc(0, F, 0, 7.4, "gold_block", 6.6), s.disc(0, F, 0, 3.4, "sea_lantern", 2.4), s.disc(0, F, 0, 1.4, "gold_block")
    for i in range(6): s.line((6.8 * COS(i * TAU / 6 + .52), F, 6.8 * SIN(i * TAU / 6 + .52)), (6.8 * COS((i + 2) * TAU / 6 + .52), F, 6.8 * SIN((i + 2) * TAU / 6 + .52)), "light_blue_concrete")
    for x in X:
        for z in Z:
            r, a = math.hypot(x, z), math.atan2(-z, x)               # a: from the east over the north to the west
            if not .12 < a < math.pi - .12 or not 9.5 < r < 14.9: continue
            h = 1 if r < 12 else 2
            for y in range(F + 1, F + h + 1): s.set(x, y, z, "dark_oak_planks")
            if r < 10.5: s.set(x, F + 2, z, "polished_blackstone_wall" if (x + z) % 2 else "dark_oak_planks"), s.set(x, F + 3, z, "dark_oak_slab")
    for i in range(9):                                               # the middle one is the Chairman's
        a = -(math.pi * (i + 1) / 10)
        x, z, big = 13 * COS(a), 13 * SIN(a), i == 4
        s.set(x, F + 3, z, "blue_wool")
        for y in range(F + 3, F + (9 if big else 6)): s.set(14.1 * COS(a), y, 14.1 * SIN(a), "blue_wool")
        s.set(14.1 * COS(a), F + (9 if big else 6), 14.1 * SIN(a), "gold_block")
    for q in (-1, 1):                                                # steps up to the seats at both ends
        s.set(q * 11, F + 1, 0, "dark_oak_slab"), s.set(q * 10, F + 1, 0, "dark_oak_slab"), s.set(q * 12, F + 1, -1, "dark_oak_planks"), s.set(q * 13, F + 1, 0, "dark_oak_planks"), s.set(q * 14, F + 1, 0, "dark_oak_planks")
    # the clerk's desk under the Chairman, where officers sign in and get their missions
    s.box(-2, F + 1, -6, 2, F + 1, -6, "dark_oak_planks"), s.box(-2, F + 1, -7, -2, F + 1, -8, "dark_oak_planks"), s.box(2, F + 1, -7, 2, F + 1, -8, "dark_oak_planks")
    s.set(-2, F + 2, -6, "lantern"), s.set(2, F + 2, -6, "candle[candles=3,lit=true]"), s.box(-1, F + 1, -6, 1, F + 1, -6, "stripped_dark_oak_log[axis=x]")
    s.set(0, F + 1, -8, "air")
    # the archive in the east, two cells in the west
    for z in range(3, 9):
        for q in (-1, 1):
            x = q * math.floor(math.sqrt(14.6 ** 2 - z * z))
            if q > 0: s.box(x - 1, F + 1, z, x + 1, F + 5, z, "bookshelf" if z != 5 else "chiseled_bookshelf"), s.box(x - 1, F + 6, z, x + 1, F + 6, z, "dark_oak_slab")
            else:
                s.box(x, F + 6, z, -10, F + 6, z, "smooth_stone")
                for y in range(F + 1, F + 6): s.set(-10, y, z, "iron_bars")
                if z in (3, 8, 5): s.box(x, F + 1, z, -10, F + 5, z, "polished_deepslate")
    s.set(9, F + 1, 7, "lectern[facing=west]"), s.set(9, F + 1, 5, "cartography_table")
    # a ring of light under the dome
    for i in range(32): s.set(6 * COS(i * TAU / 32), F + 17, 6 * SIN(i * TAU / 32), "gold_block" if i % 4 else "sea_lantern")
    for i in range(4): s.box(6 * COS(i * TAU / 4), F + 18, 6 * SIN(i * TAU / 4), 6 * COS(i * TAU / 4), F + 21 + 10, 6 * SIN(i * TAU / 4), "chain")
    for i in range(10):
        a = (i + .5) * TAU / 10
        if abs(COS(a)) > .4 or SIN(a) < 0: s.set(14.4 * COS(a), F + 11, 14.4 * SIN(a), "lantern[hanging=true]")

    # down to the street: a landing, seventeen steps west along the hill, and a path past the field
    def column(x, z, y, b):
        low = max(hill(x, z) + 1, 1)
        for h in range(low, y): s.set(x, h, z, STONE)
        s.set(x, y, z, b), s.box(x, y + 1, z, x, max(y + 5, hill(x, z) + 3), z, "air")
    for x in range(-12, -2):
        for z in range(19, 28):
            if math.hypot(x, z) > 21.4: column(x, z, F, ("polished_andesite", "smooth_stone", "stone_bricks"))
    for k in range(1, 17):
        for z in range(22, 28): column(-12 - k, z, F - k + 1 if z in (22, 27) else F - k, STONE if z in (22, 27) else "quartz_stairs[facing=east]")
        for z in (22, 27):
            s.set(-12 - k, F - k + 2, z, "stone_brick_wall")
            if k % 5 == 0: s.set(-12 - k, F - k + 2, z, "chiseled_stone_bricks"), s.set(-12 - k, F - k + 3, z, "lantern")
    for x, w, top in ((-6, 2, F - 3), (-12, 2, F - 4), (-17, 1, F - 8), (-21, 1, F - 12)):       # blind arches in the wall of the steps
        for u in range(-w, w + 1):
            for y in range(1, top + 1 - (abs(u) == w)):
                if s.get(x + u, y, 27) not in ("", "air"): s.set(x + u, y, 27, "deepslate_bricks" if abs(u) < w or y < top - 1 else "chiseled_stone_bricks")
    for z in range(19, 28): s.set(-3, F + 1, z, "stone_brick_wall") if math.hypot(3, z) > 21.4 else None
    for x in range(-12, -2): s.set(x, F + 1, 27, "stone_brick_wall")
    for x in (-3, -12): s.set(x, F + 1, 27, "chiseled_stone_bricks"), s.set(x, F + 2, 27, "lantern")
    for z in range(23, 31):
        for x in range(-31, -28): s.set(x, 1, z, ("stone_bricks", "polished_andesite", "andesite")), s.box(x, 2, z, x, 5, z, "air")
    return s
