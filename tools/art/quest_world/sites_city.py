"""The one build inside the city: the hall of the Magic Council, on top of the hill over the Northeast Mine.

Evan, Dec 25 2026: there is one Council and its hall stands in the city. In the show the Council sits at Era, in a great
white house on a mountain, so this one crowns the only hill with room. "Much more grand", he said after the first one: there is one Council, and
many may want to serve. So the terrace now runs out over the meadow in the north on high arches, and carries a rotunda, an
assembly hall for a hundred officers, the archive and the Rune Knights' quarters. The mine under it, its mouth in the south,
the fields round it and the meadow with its pond under the arches stay as they are: nothing is set below the ground.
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
# What the city's own map has in the way: a path, a corner of the farm, a few stones. It stays.
BUILT = [(x, 1, -45) for x in (-31, -30, -29)] + [(-31, 1, z) for z in range(21, 26)] + [(-33, 1, 26), (-32, 2, 27), (-31, 2, 27), (-31, 3, 27), (22, 5, -46), (20, 5, -44)]
HILL = Path(__file__).with_name("council_hill.txt").read_text().split()


LAMPS = dict(lantern=15, soul_lantern=10, sea_lantern=15, glowstone=15, shroomlight=15, ochre_froglight=15, verdant_froglight=15, pearlescent_froglight=15,
             end_rod=14, torch=14, wall_torch=14, soul_torch=10, light=14)


def brighten(s, least=9):
    """Puts light nobody sees wherever somebody could stand in the dark, so no monster ever appears in here."""
    names = [n.split("[")[0].replace("minecraft:", "") for n in s.pal]
    thin = ("air", "light", "lantern", "glass", "pane", "chain", "stairs", "slab", "wall", "carpet", "rod", "torch", "fence", "bars", "sign", "banner", "water", "lever")
    clear = np.array([i > 0 and any(t in n for t in thin) and not n.startswith("light_blue_c") for i, n in enumerate(names)])[s.a]
    air = s.a == s.id("air")
    floor = np.array([i > 0 and n not in ("air", "water", "light", "chain") for i, n in enumerate(names)])[s.a]
    feet = np.zeros_like(air)
    feet[1:-1] = air[1:-1] & air[2:] & floor[:-2]
    light = np.array([LAMPS.get(n, 0) for n in names], np.int8)[s.a]
    def spread():
        for _ in range(15):
            best = light.copy()
            for ax in range(3):
                for d in (1, -1):
                    near = np.roll(light, d, ax) - 1
                    np.moveaxis(near, ax, 0)[0 if d > 0 else -1] = 0
                    np.maximum(best, np.where(clear, near, 0), out=best)
            if (best == light).all(): return
            light[:] = best
    spread()
    n = 0
    while (dark := np.argwhere(feet & (light < least))).size:
        y, z, x = dark[np.lexsort((dark[:, 2] // 7, dark[:, 1] // 7, dark[:, 0]))[0]]
        for dz, dx in ((3, 3), (2, 2), (1, 1), (0, 0)):                          # rather in the open than in the corner
            c = (y + 1, min(z + dz, s.a.shape[1] - 1), min(x + dx, s.a.shape[2] - 1))
            if air[c]: break
        else: c = (y, z, x)
        if light[c] >= 14: c = (y, z, x)
        s.a[c] = s.id("light[level=14]")
        air[c] = False
        light[c] = 14
        n += 1
        spread()
    return n


def site(f):
    SITES[f.__name__] = f
    return f


def hill(x, z):
    if not (0 <= z + 53 < len(HILL) and 0 <= x + 33 < len(HILL[0])): return 1
    c = HILL[z + 53][x + 33]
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


CZ = -8                                                         # the middle of the rotunda; the clerk's desk stands north of it


def terrace(x, z):
    """Where the great terrace is: a circle round the rotunda, and a broad wing to the north with its corners cut."""
    if math.hypot(x, z - CZ) <= 28.6: return True
    return abs(x) <= 32 and -48 <= z <= -18 and abs(x) + abs(z + 33) <= 43


def edge(x, z):
    return terrace(x, z) and not all(terrace(x + d, z + e) for d, e in ((1, 0), (-1, 0), (0, 1), (0, -1)))


def pointed(s, x, y, z, r, h, tip=True):
    """A copper roof on a round tower, with gold at its tip."""
    s.tube(x, y - 1, y - 1, z, r + .9, "smooth_quartz", 2), s.cone(x, y, z, r + 1, h, ROOF)
    for k in range(4):
        for i in range(h): s.set(x + (r + 1) * (1 - i / h) * COS(k * TAU / 4), y + i, z + (r + 1) * (1 - i / h) * SIN(k * TAU / 4), "gold_block")
    if tip: s.box(x, y + h, z, x, y + h + 1, z, "gold_block"), s.set(x, y + h + 2, z, "lightning_rod")


@site
def council_hall():
    """A white citadel on a high terrace. In front a portico with the scales over it and broad steps down the side of the
    hill; behind it the rotunda under a green copper dome, the assembly hall with benches for a hundred officers under the
    Council's nine seats, the archive in the east wing, the Rune Knights' quarters and cells in the west wing, and two
    bell towers that can be seen from everywhere in the city."""
    s = Site("council_hall", "The Hall of the Magic Council", (33, 53), 92, 33, depth=0)
    X, Z = range(-33, 34), range(-53, 32)
    COLS = [(x, z) for x in X for z in Z if terrace(x, z)]

    # ---- the terrace: a walled crag in the south, high arches over the meadow in the north ----
    for x, z in COLS:
        low = max(hill(x, z) + 1, 1)
        rim, north = edge(x, z), z < -17
        for y in range(F + 1, F + 24): s.set(x, y, z, "air")
        for y in range(max(low, F - 2), F): s.set(x, y, z, "stone_bricks" if y < F - 1 or not rim else "polished_andesite")
        s.set(x, F, z, "polished_deepslate" if rim else ("polished_andesite", "smooth_stone", "stone_bricks"))
        if rim and not north:
            for y in range(low, F - 1): s.set(x, y, z, STONE)
    def pillar(x, z, w, b=STONE):
        for dx in range(-w, w + 1):
            for dz in range(-w, w + 1):
                if not terrace(x + dx, z + dz): continue
                for y in range(max(hill(x + dx, z + dz) + 1, 1), F - 1): s.set(x + dx, y, z + dz, b)
    posts = [(x, z) for x in (-30, -20, -10, 0, 10, 20, 30) for z in (-46, -36, -26) if terrace(x, z)]
    for x, z in posts:
        pillar(x, z, 1)
        for dx in range(-4, 5):                                      # vaults spring from every pillar
            for dz in range(-4, 5):
                d = max(abs(dx), abs(dz)) + min(abs(dx), abs(dz)) * .4
                for y in range(F - 7, F - 2):
                    if d < 1.6 + (y - F + 7) * .8 and terrace(x + dx, z + dz) and y > hill(x + dx, z + dz): s.set(x + dx, y, z + dz, "stone_bricks")
        for dx, dz in ((2, 0), (-2, 0), (0, 2), (0, -2)):
            if terrace(x + dx, z + dz): s.set(x + dx, 5, z + dz, "stone_brick_wall"), s.set(x + dx, 6, z + dz, "lantern")
    for x in range(-25, 26, 10):                                     # lamps in the ceiling between them
        for z in (-41, -31, -21):
            if terrace(x, z): s.set(x, F - 2, z, "sea_lantern")
    for x, z in COLS:                                                # the outer arches, one every ten blocks
        if not edge(x, z) or z >= -17: continue
        u = min((abs(x - q) for q in range(-30, 31, 10))) if abs(z + 48) < 3 else min(abs(z - q) for q in (-46, -36, -26, -16))
        for y in range(max(hill(x, z) + 1, 1), F - 1):
            if u <= 1 or y > F - 3 or y > F - 7 + math.sqrt(max(0, 16 - (5 - u) ** 2)): s.set(x, y, z, STONE)
    for i in range(30):                                              # buttresses lean against the crag, but not over the mine's mouth
        a = -.35 + i * (math.pi + .7) / 29
        for d, top in ((29.3, F - 2), (30.3, F - 6)):
            x, z = round(d * COS(a)), round(CZ + d * SIN(a))
            if z > 17 and x > -14 or terrace(x, z): continue
            for y in range(max(hill(x, z) + 1, 1), top + 1): s.set(x, y, z, "polished_andesite" if y == top else STONE)
    stairs = lambda x, z: z > 14 and -15 < x < -3
    n = 0
    for x, z in sorted((c for c in COLS if edge(*c)), key=lambda c: math.atan2(c[1] + 15, c[0])):
        n += 1
        if stairs(x, z): continue
        s.set(x, F + 1, z, "stone_brick_wall")
        if n % 8 == 0: s.set(x, F + 1, z, "chiseled_stone_bricks"), s.set(x, F + 2, z, "stone_brick_wall"), s.set(x, F + 3, z, "lantern")

    # ---- the assembly hall, north of the rotunda ----
    TOP = F + 17                                                     # its walls; the rotunda's are as high
    s.box(-15, F, -46, 15, F, -22, ("polished_diorite", "smooth_quartz")), s.box(-15, F + 1, -46, 15, TOP, -20, "air")
    for q in (-1, 1):
        s.box(q * 15, F + 1, -46, q * 15, TOP, -22, WHITE), s.box(q * 16, F + 1, -46, q * 16, F + 2, -22, "polished_andesite")
        for z in range(-44, -23, 5):                                 # tall windows between pillars
            s.box(q * 16, F + 1, z - 2, q * 16, TOP, z - 2, "quartz_pillar"), s.set(q * 16, TOP, z - 2, "chiseled_quartz_block")
            s.box(q * 15, F + 7, z - 1, q * 15, F + 14, z + 2, "light_blue_stained_glass"), s.box(q * 15, F + 13, z - 1, q * 15, F + 14, z + 2, "blue_stained_glass")
            for e in (-1, 2): s.set(q * 15, F + 14, z + e, WHITE)
            s.box(q * 15, F + 10, z - 1, q * 15, F + 10, z + 2, "smooth_quartz")
    s.box(-15, F + 1, -46, 15, TOP, -46, WHITE)
    s.box(-17, TOP + 1, -47, 17, TOP + 1, -20, "smooth_quartz"), s.box(-17, TOP + 1, -47, -17, TOP + 1, -20, "gold_block"), s.box(17, TOP + 1, -47, 17, TOP + 1, -20, "gold_block")
    s.box(-13, TOP + 1, -45, 13, TOP + 1, -20, "air")
    for k in range(13):                                              # a steep copper roof, open to the hall
        w = 16 - round(k * 1.25)
        for q in (-1, 1):
            s.box(q * w, TOP + 2 + k, -47, q * max(0, w - 1), TOP + 2 + k, -20, ROOF)
            for z in range(-42, -21, 5): s.set(q * max(0, w - 2), TOP + 2 + k, z, "dark_oak_planks")
        s.box(-w + 1, TOP + 2 + k, -46, w - 1, TOP + 2 + k, -46, WHITE)
    s.box(0, TOP + 14, -47, 0, TOP + 15, -20, "gold_block")
    for z in range(-42, -21, 5): s.box(-13, TOP + 3, z, 13, TOP + 3, z, "dark_oak_log[axis=x]")
    for z in (-37, -27):                                             # chandeliers
        s.box(0, TOP - 3, z, 0, TOP + 13, z, "chain"), s.disc(0, TOP - 4, z, 3.4, "gold_block", 2.4), s.disc(0, TOP - 4, z, 1.2, "gold_block")
        for i in range(8): s.set(3 * COS(i * TAU / 8), TOP - 3, z + 3 * SIN(i * TAU / 8), "lantern")
        for i in range(4): s.line((0, TOP - 4, z), (3 * COS(i * TAU / 4), TOP - 4, z + 3 * SIN(i * TAU / 4)), "gold_block")
    s.box(-1, F, -46, 1, F, -20, "blue_concrete"), s.box(-2, F, -46, -2, F, -20, "gold_block"), s.box(2, F, -46, 2, F, -20, "gold_block")
    for q in (-1, 1):                                                # benches in four rising rows for a hundred officers
        for k in range(4):
            x = 5 + 2 * k
            for z in range(-38, -23):
                if z in (-31, -35, -34): continue                    # an aisle, and the way to the wings
                s.box(q * x, F + 1, z, q * (x + 1), F + k, z, "dark_oak_planks") if k else None
                s.set(q * x, F + 1 + k, z, "dark_oak_stairs[facing=%s]" % ("east" if q > 0 else "west")), s.set(q * (x + 1), F + 1 + k, z, "dark_oak_planks")
            for z in (-38, -24): s.set(q * x, F + 1 + k, z, "dark_oak_planks"), s.set(q * x, F + 2 + k, z, "gold_block" if k == 3 else "dark_oak_slab")
            s.set(q * x, F + 1 + k, -31, "dark_oak_slab") if k == 0 else s.box(q * x, F + 1, -31, q * x, F + k, -31, "dark_oak_planks")
            s.box(q * (x + 1), F + 1, -31, q * (x + 1), F + k, -31, "dark_oak_planks") if k else None
    s.box(-13, F + 1, -45, 13, F + 1, -40, "polished_diorite"), s.box(-13, F + 1, -40, 13, F + 1, -40, "gold_block"), s.box(-11, F + 2, -45, 11, F + 2, -42, "dark_oak_planks")
    s.box(-2, F + 1, -39, 2, F + 1, -39, "quartz_stairs[facing=north]"), s.box(-2, F + 2, -41, 2, F + 2, -41, "quartz_stairs[facing=north]"), s.box(-1, F + 1, -40, 1, F + 1, -40, "blue_concrete")
    for i in range(9):                                               # nine seats; the high one is the Chairman's
        x, h = round((i - 4) * 2.5), 9 if i == 4 else 4
        s.box(x, F + 3, -45, x, F + 3 + h, -45, "blue_wool"), s.set(x, F + 4 + h, -45, "gold_block"), s.set(x, F + 3, -44, "blue_wool")
        if i == 4: s.box(-1, F + 3, -45, 1, F + 11, -45, "blue_wool"), s.set(-1, F + 12, -45, "gold_block"), s.set(1, F + 12, -45, "gold_block")
        if i != 4: s.set(x, F + 3, -42, "dark_oak_slab[type=top]")
    emblem(lambda u, h, b: s.set(u, TOP - 4 + h, -45, b))
    for q in (-1, 1):
        for x in (8, 12): s.box(q * x, F + 9, -45, q * x, TOP, -45, "blue_wool"), s.set(q * x, F + 12, -45, "gold_block")
        s.set(q * 12, F + 2, -41, "gold_block"), s.set(q * 12, F + 3, -41, "soul_lantern")

    # ---- the wings: the archive in the east, the Rune Knights in the west ----
    for q in (-1, 1):
        s.box(q * 17, F, -45, q * 29, F, -21, ("polished_andesite", "smooth_stone") if q < 0 else "dark_oak_planks")
        for z in range(-45, -20):
            for x in range(17, 30):
                if math.hypot(x, z - CZ) < 21.5: continue
                s.box(q * x, F + 1, z, q * x, F + 9, z, "air"), s.set(q * x, F + 10, z, "smooth_quartz")
                if x == 29 or z in (-45, -21): s.box(q * x, F + 1, z, q * x, F + 9, z, WHITE), s.set(q * x, F + 1, z, "polished_andesite"), s.set(q * x, F + 11, z, "stone_brick_wall" if (x + z) % 4 else "polished_andesite")
        for z in range(-42, -23, 4): s.box(q * 29, F + 4, z, q * 29, F + 7, z + 1, "light_blue_stained_glass"), s.box(q * 30, F + 1, z - 1, q * 30, F + 9, z - 1, "quartz_pillar")
        for x in range(19, 28, 4): s.box(q * x, F + 4, -45, q * (x + 1), F + 7, -45, "light_blue_stained_glass")
        s.box(q * 30, F + 10, -45, q * 30, F + 10, -21, "gold_block"), s.box(q * 17, F + 10, -46, q * 30, F + 10, -46, "gold_block")
        s.box(q * 14, F + 1, -35, q * 17, F + 4, -34, "air"), s.box(q * 14, F + 5, -35, q * 16, F + 5, -34, "gold_block"), s.box(q * 3, F, -35, q * 17, F, -34, "blue_concrete")
        for x in (20, 25):
            for z in (-41, -35, -28): s.set(q * x, F + 9, z, "lantern[hanging=true]")
        s.cyl(q * 29, F + 1, F + 13, -45, 2.6, WHITE), pointed(s, q * 29, F + 14, -45, 2.6, 7)
    for z in (-43, -40, -38, -31, -28, -25):                         # shelves up to the ceiling
        for x in range(19, 28):
            if math.hypot(x, z - CZ) < 23 or x == 23: continue
            s.box(x, F + 1, z, x, F + 6, z, "bookshelf" if (x + z) % 5 else "chiseled_bookshelf"), s.set(x, F + 7, z, "dark_oak_slab")
    for x, z, b in ((20, -35, "lectern[facing=west]"), (22, -34, "cartography_table"), (24, -35, "enchanting_table"), (26, -34, "lectern[facing=west]"), (27, -36, "amethyst_block")): s.set(x, F + 1, z, b)
    for z in range(-43, -36):                                        # the knights' beds along the north wall, their armour and the training floor
        s.set(-19, F + 1, z, "blue_wool" if z % 2 else "white_wool"), s.set(-20, F + 1, z, "blue_carpet" if z % 2 else "air")
    s.box(-27, F, -43, -22, F, -38, "blue_concrete"), s.box(-26, F, -42, -23, F, -39, "polished_diorite")
    for x in (-27, -22): s.set(x, F + 1, -43, "target"), s.set(x, F + 2, -43, "target"), s.set(x, F + 3, -43, "carved_pumpkin[facing=south]")
    for z in range(-31, -22):                                        # three cells
        if z % 4 == 1 or z == -31: s.box(-28, F + 1, z, -24, F + 6, z, "polished_deepslate")
        s.box(-28, F + 7, z, -24, F + 7, z, "polished_deepslate"), s.box(-24, F + 1, z, -24, F + 6, z, "iron_bars") if z % 4 != 1 and z != -31 else None
    s.box(-28, F + 1, -29, -28, F + 1, -29, "hay_block"), s.set(-28, F + 1, -25, "hay_block"), s.set(-20, F + 1, -33, "anvil"), s.set(-20, F + 1, -30, "smithing_table"), s.set(-18, F + 1, -30, "grindstone[face=floor]")

    # ---- the rotunda: a ring of white wall with tall windows between pillars ----
    R = 20
    s.cyl(0, F, F, CZ, R, ("polished_diorite", "smooth_quartz")), s.cyl(0, F + 1, TOP + 1, CZ, R - .5, "air")
    s.tube(0, F + 1, TOP, CZ, R + .4, WHITE, 1.7), s.tube(0, F + 1, F + 2, CZ, R + .9, "polished_andesite", 1.4)
    s.tube(0, TOP + 1, TOP + 1, CZ, R + 1.4, "smooth_quartz", 2.6), s.tube(0, TOP + 2, TOP + 2, CZ, R + 1.4, "gold_block", 1), s.tube(0, TOP + 2, TOP + 2, CZ, R + .4, "smooth_quartz", 7.5)
    for i in range(24):
        a, b = (i + .5) * TAU / 24, i * TAU / 24
        for y in range(F + 1, TOP + 1): s.set((R + 1) * COS(a), y, CZ + (R + 1) * SIN(a), "quartz_pillar")
        if -2.6 < math.atan2(SIN(b), COS(b)) < -.5: continue         # the assembly hall is behind these
        for y in range(F + 5, TOP - 1):
            for d in (-.05, 0, .05):
                for r in (R - .8, R): s.set(r * COS(b + d), y, CZ + r * SIN(b + d), "light_blue_stained_glass" if y < TOP - 4 else "blue_stained_glass")
    for i in range(60): s.set((R + 1.2) * COS(i * TAU / 60), TOP + 3, CZ + (R + 1.2) * SIN(i * TAU / 60), "stone_brick_wall" if i % 5 else "polished_andesite")
    s.box(-6, F + 1, -29, 6, F + 11, -25, "air"), s.box(-5, F + 12, -29, 5, F + 12, -25, "air"), s.box(-3, F + 13, -29, 3, F + 13, -25, "air")   # the great arch into the assembly
    for q in (-1, 1): s.box(q * 7, F + 1, -28, q * 7, F + 12, -27, "quartz_pillar"), s.set(q * 6, F + 12, -27, "gold_block")

    # the drum and the dome, open to the hall below
    D, U = 14.4, TOP + 2                                             # the drum's radius and foot
    s.tube(0, U, U + 10, CZ, D, WHITE, 1.4), s.tube(0, U + 10, U + 10, CZ, D + 1, "smooth_quartz", 2.4), s.tube(0, U + 11, U + 11, CZ, D + 1, "gold_block", 1)
    for i in range(20):
        a = i * TAU / 20
        for y in range(U + 2, U + 9):
            for r in (D - 1.2, D - .5):
                for d in (-.06, 0, .06): s.set(r * COS(a + d), y, CZ + r * SIN(a + d), "yellow_stained_glass")
        for y in range(U + 1, U + 10): s.set((D + .6) * COS(a + TAU / 40), y, CZ + (D + .6) * SIN(a + TAU / 40), "quartz_pillar")
    V = U + 11
    for y in range(0, 17):
        r = 14.6 * math.sqrt(max(0, 1 - (y / 16.4) ** 2))
        s.disc(0, V + y, CZ, r, ROOF, max(-1, r - 2.2 if y < 14 else -1))
        for i in range(10): s.set(r * COS(i * TAU / 10), V + y, CZ + r * SIN(i * TAU / 10), "gold_block")
    W = V + 16                                                       # the lantern on top
    s.cyl(0, W, W, CZ, 4, "smooth_quartz"), s.tube(0, W + 1, W + 1, CZ, 4, "stone_brick_wall", 1)
    for i in range(8): s.box(2.8 * COS(i * TAU / 8), W + 1, CZ + 2.8 * SIN(i * TAU / 8), 2.8 * COS(i * TAU / 8), W + 6, CZ + 2.8 * SIN(i * TAU / 8), "quartz_pillar")
    s.box(0, W + 1, CZ, 0, W + 6, CZ, "sea_lantern"), s.cone(0, W + 7, CZ, 3.8, 6, ROOF), s.box(0, W + 13, CZ, 0, W + 15, CZ, "gold_block"), s.set(0, W + 16, CZ, "lightning_rod")

    # ---- towers: two round ones beside the portico, two bell towers at the far end ----
    for q in (-1, 1):
        x, z, h = q * 16, 6, F + 27
        s.cyl(x, F + 1, h, z, 4.4, WHITE), s.tube(x, F + 1, F + 2, z, 4.9, "polished_andesite", 1), s.tube(x, F + 17, F + 17, z, 5.1, "gold_block", 1)
        for k in range(8):
            b = k * TAU / 8
            for y in range(h - 7, h - 1): s.set(x + 4.4 * COS(b), y, z + 4.4 * SIN(b), "yellow_stained_glass" if k % 2 == 0 else "quartz_pillar")
        pointed(s, x, h + 1, z, 4.4, 13)
        for d in (-1, 0, 1):
            for y in range(F + 5, F + 16): s.set(x + d, y, z + 5, "blue_wool" if y > F + 5 or not d else "air")
            s.set(x + d, F + 11, z + 5, "gold_block" if not d else "blue_wool"), s.set(x + d, F + 16, z + 5, "gold_block")
        x, z, h = q * 16, -44, F + 44
        s.box(x - 4, F + 1, z - 3, x + 4, h, z + 4, WHITE), s.box(x - 3, F + 1, z - 2, x + 3, h - 12, z + 3, "stone_bricks")
        for dx in (-4, 4):
            for dz in (-3, 4): s.box(x + dx, F + 1, z + dz, x + dx, h, z + dz, "quartz_pillar")
        for y in (F + 18, F + 32, h): s.walls(x - 5, y, z - 4, x + 5, y, z + 5, "gold_block" if y != F + 32 else "smooth_quartz")
        s.box(x - 3, h - 10, z - 2, x + 3, h - 1, z + 3, "air"), s.box(x - 3, h - 11, z - 2, x + 3, h - 11, z + 3, "smooth_quartz")
        for dx in (-4, 4): s.box(x + dx, h - 10, z - 1, x + dx, h - 3, z + 2, "air")          # open where the bell hangs
        for dz in (-3, 4): s.box(x - 2, h - 10, z + dz, x + 2, h - 3, z + dz, "air")
        s.box(x, h - 3, z, x, h, z, "chain"), s.box(x - 1, h - 7, z - 1, x + 1, h - 4, z + 1, "gold_block"), s.walls(x - 2, h - 8, z - 2, x + 2, h - 8, z + 2, "raw_gold_block"), s.set(x, h - 9, z, "gold_block")
        for dz, f in ((-4, -1), (5, 1)):                             # a clock on both sides
            for u in range(-3, 4):
                for v in range(-3, 4):
                    if math.hypot(u, v) < 3.4: s.set(x + u, h - 17 + v, z + dz, "gold_block" if math.hypot(u, v) > 2.5 else "smooth_quartz")
            s.box(x, h - 17, z + dz, x, h - 15, z + dz, "polished_blackstone"), s.box(x, h - 17, z + dz, x + 2, h - 17, z + dz, "polished_blackstone")
        for k in range(14):
            w = 5 - k * 5 / 13
            s.box(x - w, h + 1 + k, z + .5 - w, x + w, h + 1 + k, z + .5 + w, ROOF)
            for dx in (-1, 1):
                for dz in (-1, 1): s.set(x + dx * w, h + 1 + k, z + .5 + dz * w, "gold_block")
        s.box(x, h + 15, z, x, h + 17, z, "gold_block"), s.set(x, h + 18, z, "lightning_rod")

    # ---- the portico: eight pillars, a gable, the scales ----
    P0, P1 = 11, 18
    s.box(-10, F + 1, P0, 10, F + 14, P1, "air"), s.box(-10, F, P0, 10, F, P1 + 1, "smooth_quartz")
    for x in (-10, -7, -4, 4, 7, 10):
        s.box(x, F + 1, P1, x, F + 13, P1, "quartz_pillar"), s.set(x, F + 1, P1, "chiseled_quartz_block"), s.set(x, F + 13, P1, "chiseled_quartz_block")
        if abs(x) > 4: s.box(x, F + 1, P1 - 4, x, F + 13, P1 - 4, "quartz_pillar")
    s.box(-11, F + 14, P0, 11, F + 14, P1 + 1, "smooth_quartz"), s.box(-11, F + 15, P0, 11, F + 15, P1, "smooth_quartz"), s.box(-11, F + 15, P1 + 1, 11, F + 15, P1 + 1, "gold_block")
    for k in range(12):
        w = 11 - k
        s.box(-w, F + 16 + k, P0, w, F + 16 + k, P1, WHITE)
        for q in (-1, 1): s.box(q * (w + 1), F + 16 + k, P0 - 2, q * (w + 1), F + 16 + k, P1 + 1, ROOF)
    s.box(0, F + 28, P0 - 2, 0, F + 28, P1 + 1, "gold_block"), s.box(0, F + 29, P1 + 1, 0, F + 30, P1 + 1, "gold_block")
    emblem(lambda u, h, b: s.set(u, F + 15 + h, P1 + 1, b) if abs(u) <= 11 - max(0, h - 1) else None)
    s.box(-10, F + 1, P0, 10, F + 13, P0, WHITE), s.box(-3, F + 1, P0 - 1, 3, F + 8, P0, "air"), s.box(-2, F + 9, P0 - 1, 2, F + 9, P0, "air")
    for q in (-1, 1):
        s.box(q * 4, F + 1, P0, q * 4, F + 9, P0, "polished_deepslate"), s.set(q * 3, F + 9, P0, "gold_block"), s.box(q * 2, F + 10, P0, 0, F + 10, P0, "gold_block")
        s.box(q * 6, F + 3, P0 + 1, q * 8, F + 12, P0 + 1, "blue_wool"), s.set(q * 7, F + 7, P0 + 1, "gold_block"), s.set(q * 7, F + 9, P0 + 1, "gold_block"), s.set(q * 7, F + 3, P0 + 1, "gold_block")
        s.set(q * 6, F + 3, P0 + 1, "air"), s.set(q * 8, F + 3, P0 + 1, "air")
        for x in (4, 9): s.set(q * x, F + 13, P1 - 2, "lantern[hanging=true]")
        s.box(q * 13, F + 1, 13, q * 13, F + 3, 13, "polished_blackstone") if terrace(q * 13, 13) else None, s.set(q * 13, F + 4, 13, "soul_campfire")
        x, z = q * 25, CZ                                            # a fountain on either side of the terrace
        s.disc(x, F + 1, z, 2.6, "smooth_quartz", 1.6), s.disc(x, F, z, 1.6, "smooth_quartz"), s.disc(x, F + 1, z, 1.6, "water"), s.box(x, F + 1, z, x, F + 3, z, "quartz_pillar"), s.set(x, F + 4, z, "sea_lantern")
    s.box(-1, F, 2, 1, F, P1 + 1, "blue_concrete"), s.box(-2, F, 2, -2, F, P1 + 1, "gold_block"), s.box(2, F, 2, 2, F, P1 + 1, "gold_block")

    # ---- inside the rotunda: a magic circle, and the clerk's desk where officers sign in and get their missions ----
    s.disc(0, F, CZ, 13.4, "blue_concrete", 12.4), s.disc(0, F, CZ, 12.4, "polished_diorite"), s.disc(0, F, CZ, 11.4, "gold_block", 10.6), s.disc(0, F, CZ, 4.4, "sea_lantern", 3.4), s.disc(0, F, CZ, 2.4, "gold_block")
    for i in range(6): s.line((10.8 * COS(i * TAU / 6 + .52), F, CZ + 10.8 * SIN(i * TAU / 6 + .52)), (10.8 * COS((i + 2) * TAU / 6 + .52), F, CZ + 10.8 * SIN((i + 2) * TAU / 6 + .52)), "light_blue_concrete")
    z = CZ - 6
    s.box(-3, F + 1, z, 3, F + 1, z, "stripped_dark_oak_log[axis=x]"), s.box(-3, F + 1, z - 2, -3, F + 1, z - 1, "dark_oak_planks"), s.box(3, F + 1, z - 2, 3, F + 1, z - 1, "dark_oak_planks")
    s.set(-3, F + 2, z, "lantern"), s.set(3, F + 2, z, "lantern"), s.set(2, F + 2, z, "candle[candles=3,lit=true]")
    for q in (-1, 1):
        for i in range(3):                                           # benches for those who wait, and statues of white knights in the round
            a = (.12 + .27 * i) if q > 0 else math.pi - .12 - .27 * i
            x, zz = 17 * COS(a), CZ + 17 * SIN(a)
            s.box(x, F + 1, zz, x, F + 2, zz, "polished_andesite"), s.box(x, F + 3, zz, x, F + 5, zz, "quartz_pillar"), s.set(x, F + 6, zz, "chiseled_quartz_block"), s.set(x, F + 7, zz, "gold_block")
        s.box(q * 11, F + 1, -14, q * 11, F + 1, -11, "dark_oak_stairs[facing=%s]" % ("east" if q > 0 else "west"))
    for i in range(44): s.set(9 * COS(i * TAU / 44), TOP + 1, CZ + 9 * SIN(i * TAU / 44), "gold_block" if i % 4 else "sea_lantern")
    for i in range(4): s.box(9 * COS(i * TAU / 4), TOP + 2, CZ + 9 * SIN(i * TAU / 4), 9 * COS(i * TAU / 4), V + 12, CZ + 9 * SIN(i * TAU / 4), "chain")
    for i in range(12):
        a = (i + .5) * TAU / 12
        if SIN(a) > -.4: s.set((R - 2) * COS(a), TOP, CZ + (R - 2) * SIN(a), "lantern[hanging=true]")

    # ---- down to the street: a landing, broad steps west along the hill, and a path past the field ----
    def column(x, z, y, b):
        low = max(hill(x, z) + 1, 1)
        for h in range(low, y): s.set(x, h, z, STONE)
        s.set(x, y, z, b), s.box(x, y + 1, z, x, max(y + 6, hill(x, z) + 3), z, "air")
    for x in range(-14, -3):
        for z in range(14, 29):
            if not terrace(x, z): column(x, z, F, ("polished_andesite", "smooth_stone", "stone_bricks"))
    for k in range(1, 17):
        for z in range(20, 29):
            side = z in (20, 28)
            column(-14 - k, z, F - k + 1 if side else F - k, STONE if side else "blue_concrete" if z == 24 and k % 4 == 0 else "quartz_stairs[facing=east]")
        for z in (20, 28):
            s.set(-14 - k, F - k + 2, z, "stone_brick_wall")
            if k % 5 == 0: s.set(-14 - k, F - k + 2, z, "chiseled_stone_bricks"), s.set(-14 - k, F - k + 3, z, "lantern")
    for x, w, top in ((-7, 2, F - 3), (-13, 2, F - 4), (-19, 1, F - 8), (-23, 1, F - 12)):       # blind arches in the wall of the steps
        for u in range(-w, w + 1):
            for y in range(1, top + 1 - (abs(u) == w)):
                if s.get(x + u, y, 28) not in ("", "air"): s.set(x + u, y, 28, "deepslate_bricks" if abs(u) < w or y < top - 1 else "chiseled_stone_bricks")
    for z in range(14, 29):
        if not terrace(-4, z): s.set(-4, F + 1, z, "stone_brick_wall")
    for x in range(-14, -3): s.set(x, F + 1, 28, "stone_brick_wall")
    for x in (-4, -14): s.set(x, F + 1, 28, "chiseled_stone_bricks"), s.set(x, F + 2, 28, "lantern")
    for z in range(21, 31):
        for x in range(-33, -30): s.set(x, 1, z, ("stone_bricks", "polished_andesite", "andesite")), s.box(x, 2, z, x, 5, z, "air")
    for x, y, z in BUILT: s.a[y, z + s.hz, x + s.hx] = 0                        # else the server takes it for somebody's house and won't build
    brighten(s)
    return s
