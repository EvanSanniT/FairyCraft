"""The training grounds and the road to them: the tutorial's five lessons, one stop each, in a park new mages walk round."""
import math

import numpy as np

from kit import Site

SITES = {}
COS, SIN, TAU = math.cos, math.sin, math.tau
PAVE = ("stone_bricks", "polished_andesite", "stone_bricks", "andesite", "smooth_stone")
DIGITS = {1: ("010", "110", "010", "010", "111"), 2: ("111", "001", "111", "100", "111"), 3: ("111", "001", "111", "001", "111"),
          4: ("101", "101", "111", "001", "001"), 5: ("111", "100", "111", "001", "111")}


def site(f):
    SITES[f.__name__] = f
    return f


def number(s, n, x, z, colour, along="z"):
    """A signboard on two posts with the stop's number in gold, readable from both sides. along: the axis it runs along."""
    y = s.g(x, z)
    at = (lambda u, h, d, b: s.set(x + d, y + h, z + u, b)) if along == "z" else (lambda u, h, d, b: s.set(x + u, y + h, z + d, b))
    for u in (-3, 3):
        for h in range(1, 11): at(u, h, 0, "stripped_dark_oak_log")
        at(u, 11, 0, "lantern")
    for u in range(-2, 3):
        for h in range(4, 11): at(u, h, 0, f"{colour}_concrete")
    for r, row in enumerate(DIGITS[n]):
        for c, on in enumerate(row):
            if on == "1":
                # mirrored on the far side, so the number reads right from either
                u = c - 1
                at(u if along == "x" else -u, 9 - r, 1, "gold_block"), at(-u if along == "x" else u, 9 - r, -1, "gold_block")
    for u in range(-3, 4): at(u, 3, 0, "dark_oak_planks") if abs(u) < 3 else None


@site
def training_grounds():
    """Five lessons round a Mana crystal, clockwise from the landing: a range with a giant bullseye, a lane of swinging
    hammers that ends at a Mana spring, a sparring ring under a crossed sword and staff, a helmet you walk into to dress,
    and a library made of three giant books."""
    s = Site("training_grounds", "The Training Grounds", (59, 59), 48, 29)
    # a low green rise: level with the city's streets (one block over the sea) at its edge, three blocks up at the court
    X, Z = s.XZ
    R = np.hypot(X, Z) + 2.5 * s.fbm(15, 29, 2)
    H = 1 + 3 * np.clip((54 - R) / 9, 0, 1)
    for x, z, r, up in ((-46, 0, 8, 5), (43, 33, 9, 5), (-38, 38, 9, 4), (40, -40, 8, 4)):
        H = H + up * np.clip(1 - np.hypot(X - x, Z - z) / r, 0, 1) ** 1.3 * np.clip((57 - R) / 8, 0, 1)
    H = np.where((np.abs(X) < 4) & (Z > 30), 1 + 3 * np.clip((56 - Z) / 9, 0, 1), H)       # the walk up from the road
    s.terrain(np.where(np.hypot(X, Z) > 58.5 + s.fbm(9, 31, 2), np.nan, H), beach=(), seed=29)
    for (x, z), y in s.ground.items():
        if y == 0 and x < 0 and abs(z) < 2: continue                     # three blocks low in the west: the way up from the water on other maps
        if y <= 1: s.set(x, 1, z, "grass_block"), s.set(x, 0, z, "dirt"), s.ground.update({(x, z): 1})      # no beach: the mainland goes on from here
    # the middle: a paved court and the crystal every path starts from
    s.disc(0, 4, 0, 11, PAVE), s.disc(0, 4, 0, 11, "polished_deepslate", 10), s.disc(0, 4, 0, 7, "polished_deepslate", 6)
    for i in range(5):
        a = i * TAU / 5 + TAU / 4
        s.line((7 * COS(a), 4, 7 * SIN(a)), (10 * COS(a), 4, 10 * SIN(a)), "gold_block")
    s.disc(0, 4, 0, 5, "water"), s.disc(0, 3, 0, 5, "sea_lantern"), s.tube(0, 5, 5, 0, 5.9, "polished_deepslate_slab", 1), s.cyl(0, 3, 5, 0, 2.4, "calcite")
    for y in range(6, 23):
        r = 2.6 * min(1, (y - 5) / 4) * min(1, (24 - y) / 9)
        s.disc(0, y, 0, max(.4, r), ("light_blue_stained_glass", "blue_ice", "light_blue_stained_glass", "sea_lantern"))
    for i in range(6):
        a = i * TAU / 6
        s.curve([(2.4 * COS(a), 5, 2.4 * SIN(a)), (3.4 * COS(a), 8 + i % 3 * 2, 3.4 * SIN(a))], ("blue_ice", "light_blue_stained_glass"), .9, .4)
    for h, r in ((13, 5), (18, 4)):                                     # two gold rings turning round it
        for i in range(60):
            a = i * TAU / 60
            s.set(r * COS(a), h + 1.6 * SIN(a + h), r * SIN(a), "gold_block")
    # the ring road, the landing and its gate
    ring = [(26 * COS(i * TAU / 40), 26 * SIN(i * TAU / 40)) for i in range(41)]
    s.path([(0, 59), (0, 10)], PAVE, 2.4)
    for x, z in ((-13, 13), (-20, -10), (0, -14), (14, -12), (14, 13)): s.path([(0, 0), (x, z)], PAVE, 1.6)
    s.path([(0, 26), (-14, 20), (-19, 14), (-20, 0), (-24, -8)], PAVE, 1.8), s.path([(-24, -26), (-13, -18), (0, -14), (13, -18), (17, -16), (19, 0), (17, 14), (12, 21), (0, 26)], PAVE, 1.8)
    for q in (-1, 1):
        s.box(q * 6 - 1, 4, 35, q * 6 + 1, 14, 37, ("stone_bricks", "stone_bricks", "chiseled_stone_bricks")), s.box(q * 6 - 2, 15, 34, q * 6 + 2, 15, 38, "polished_andesite")
        s.cone(q * 6, 16, 36, 3, 5, "red_terracotta"), s.set(q * 6, 22, 36, "gold_block"), s.box(q * 6, 8, 38, q * 6, 13, 38, "red_wool"), s.set(q * 6, 9, 38, "gold_block"), s.set(q * 4, 8, 36, "lantern")
        s.box(q * 4, 7, 36, q * 4, 7, 36, "polished_andesite")
    for x in range(-5, 6): s.box(x, 13 + round(2.4 * COS(x * .3)), 35, x, 14 + round(2.4 * COS(x * .3)), 37, "stone_bricks"), s.set(x, 12 + round(2.4 * COS(x * .3)), 36, "gold_block")

    # 1: the range. The firing line looks west over open sand at a bullseye as tall as a house.
    s.box(-38, 4, 6, -22, 4, 22, ("sand", "sand", "smooth_sandstone")), s.box(-21, 4, 5, -20, 4, 23, "smooth_quartz"), s.box(-22, 4, 5, -22, 4, 23, "red_concrete")
    for z in (5, 23): s.box(-38, 5, z, -23, 5, z, "spruce_fence"), [s.set(x, 6, z, "lantern") for x in (-38, -30, -23)]
    for dy in range(-9, 10):
        for dz in range(-9, 10):
            d = math.hypot(dy, dz)
            if d > 9.3: continue
            b = "gold_block" if d < 1.6 else ("red_concrete", "white_concrete")[int((d - 1.6) / 2) % 2]
            s.set(-39, 14 + dy, 14 + dz, b), s.set(-40, 14 + dy, 14 + dz, "stripped_spruce_wood"), s.set(-38, 14 + dy, 14 + dz, b) if d < 1.6 else None
    for z in (7, 21): s.line((-41, 4, z), (-41, 20, 14 + (z - 14) * .3), "dark_oak_wood", .9), s.line((-45, 3, z), (-41, 14, z), "dark_oak_wood")
    for z, y, c in ((11, 17, "orange"), (18, 11, "light_blue"), (16, 19, "purple")): s.line((-38, y, z), (-34, y + 1, z), f"{c}_stained_glass"), s.set(-33, y + 1, z, "sea_lantern")      # spells that stuck
    for z in (8, 11, 14, 17, 20): s.set(-28, 4, z, "target")
    number(s, 1, -12, 20, "red", "x")

    # 2: footwork. Three hammers hang over the lane at different points of their swing; the spring is at the end of it.
    s.box(-32, 4, -26, -24, 4, -8, ("smooth_stone", "stone_bricks", "polished_andesite")), s.box(-32, 4, -26, -32, 4, -8, "yellow_concrete"), s.box(-24, 4, -26, -24, 4, -8, "yellow_concrete")
    for i, (z, swing) in enumerate(((-11, -.75), (-16, .1), (-21, .8))):
        for x in (-34, -22): s.box(x, 3, z, x, 17, z, "stripped_dark_oak_log"), s.line((x + (-2 if x < -28 else 2), 4, z), (x, 11, z), "dark_oak_wood")
        s.box(-35, 18, z, -21, 18, z, "stripped_dark_oak_log[axis=x]"), s.set(-35, 19, z, "lantern"), s.set(-21, 19, z, "lantern")
        hx, hy = -28 + 8.5 * SIN(swing), 18 - 8.5 * COS(swing)
        s.line((-28, 17, z), (hx, hy, z), "chain" if swing == .1 else "polished_deepslate")
        s.ball(hx, hy, z, 2.3, ("iron_block", "iron_block", "light_gray_concrete")), s.set(hx, hy, z + 3, "gold_block"), s.set(hx, hy, z - 3, "gold_block")
        for a in range(0, 8): s.set(hx + 3 * COS(a * TAU / 8), hy + 3 * SIN(a * TAU / 8), z, "gold_block" if a % 2 else "iron_block")
    for z in (-13, -18): s.box(-31, 4, z, -25, 4, z, "yellow_concrete")
    s.pad(-28, -31, 5.5, 4, ("calcite", "polished_diorite")), s.disc(-28, 4, -31, 4.5, "light_blue_concrete", 3.6), s.disc(-28, 4, -31, 2.4, "sea_lantern")
    for i in range(7):
        a = math.pi + i * math.pi / 6
        x, z = -28 + 6 * COS(a), -31 + 6 * SIN(a)
        s.curve([(x, 3, z), (x + .7 * COS(a), 8 + i * 5 % 4, z + .7 * SIN(a))], ("blue_ice", "light_blue_stained_glass", "amethyst_block"), 1.1, .4)
    number(s, 2, -19, -8, "yellow", "x")

    # 3: the ring. Sand inside, a low wall, seats on the north side, a sword and a staff crossed over it.
    s.disc(0, 4, -28, 14, "stone_bricks"), s.disc(0, 4, -28, 11, ("sand", "sand", "packed_mud")), s.disc(0, 4, -28, 7, "orange_terracotta", 6.1), s.disc(0, 4, -28, 1.6, "orange_terracotta")
    for i in range(140):
        a = i * TAU / 140
        x, z = 12 * COS(a), -28 + 12 * SIN(a)
        if z > -20 and abs(x) < 4: continue
        s.box(x, 5, z, x, 6, z, ("stone_bricks", "cracked_stone_bricks", "stone_bricks"))
        for k in range(3) if z < -31 else ():
            X, Z = (13.2 + k * 1.3) * COS(a), -28 + (13.2 + k * 1.3) * SIN(a)
            s.box(X, 3, Z, X, 7 + k, Z, ("spruce_planks", "stripped_spruce_wood", "spruce_planks")[k])
    for i in range(10):
        a = -.3 + i * (math.pi + .6) / 9 + math.pi
        x, z = 12 * COS(a), -28 + 12 * SIN(a)
        s.box(x, 5, z, x, 9, z, "polished_deepslate"), s.set(x, 10, z, "lantern" if i % 2 else "campfire[lit=true]")
    for q in (-1, 1): s.box(q * 4, 5, -17, q * 4, 9, -17, "polished_deepslate"), s.set(q * 4, 10, -17, "lantern")
    z = -45
    s.line((-15, 4, z), (11, 30, z), ("iron_block", "light_gray_concrete"), 1.5), s.line((-15, 4, z + 1), (11, 30, z + 1), "white_concrete")             # the blade, point down in the rock
    s.line((7, 33, z), (15, 25, z), "gold_block", 1.1), s.line((11, 30, z), (17, 36, z), "red_terracotta", 1.2), s.ball(18, 37, z, 2, "gold_block")
    s.line((15, 3, z + 2), (-13, 31, z + 2), "stripped_dark_oak_wood", 1.1), s.ball(-15, 33, z + 2, 3, ("light_blue_stained_glass", "sea_lantern"))
    for a in (.3, 1.3, 2.3, 3.4, 5.6): s.curve([(-13, 30, z + 2), (-15 + 4.6 * COS(a), 33 + 4.6 * SIN(a), z + 2)], "gold_block", .7, .4)
    s.cyl(-15, 0, 5, z, 3.4, ("stone", "andesite", "stone_bricks")), s.cyl(15, 0, 5, z + 1, 3.4, ("stone", "andesite", "stone_bricks"))
    number(s, 3, 9, -13, "orange", "x")

    # 4: a knight's helmet to walk into. The open visor looks at the crystal; inside are the fitting room's chests.
    cx, cz = 29, -14
    s.disc(cx, 4, cz, 10, PAVE)
    for y in range(5, 25):
        for x in range(-11, 12):
            for z in range(-10, 11):
                up = max(0, y - 14)
                d = math.sqrt((x / 1.06) ** 2 + z * z + (up * 1.0) ** 2)
                if d > 9.2: continue
                b = "air" if d < 7.7 else "iron_block" if abs(z) > 1.2 else "gold_block"
                if b != "air" and y in (5, 6): b = "polished_deepslate"
                if b != "air" and y == 14 and x < 3: b = "gold_block"
                s.set(cx + x, y, cz + z, b)
    s.disc(cx, 4, cz, 7.6, ("spruce_planks", "spruce_planks", "stripped_spruce_wood"))
    for z in range(-6, 7):                                              # the eye slit, then the breaths under it, then the way in
        if abs(z) > 1: s.box(cx - 11, 12, cz + z, cx - 6, 13, cz + z, "air"), s.box(cx - 7, 12, cz + z, cx - 7, 13, cz + z, "orange_stained_glass")
    for z in (-6, -4, 4, 6): s.box(cx - 11, 8, cz + z, cx - 6, 10, cz + z, "air")
    s.box(cx - 11, 5, cz - 2, cx - 5, 8, cz + 2, "air"), s.box(cx - 10, 4, cz - 2, cx - 6, 4, cz + 2, "red_wool"), s.box(cx - 10, 9, cz - 3, cx - 8, 9, cz + 3, "gold_block")
    for q in (-3, 3): s.box(cx - 10, 5, cz + q, cx - 8, 9, cz + q, "gold_block")
    s.curve([(cx - 7, 23, cz), (cx - 1, 28, cz), (cx + 8, 26, cz), (cx + 13, 18, cz), (cx + 13, 11, cz)], ("red_wool", "red_wool", "red_concrete"), 2.3, 1.2)
    for a in (-1.1, -.55, 0, .55, 1.1):                                 # racks along the back wall
        x, z = cx + 6.2 * COS(a), cz + 6.2 * SIN(a)
        s.set(x, 5, z, "chest[facing=west]"), s.set(x, 7, z, "polished_deepslate"), s.set(x, 8, z, ("red_wool", "blue_wool", "gold_block", "green_wool", "purple_wool")[round(a / .55) + 2])
    s.set(cx + 1, 5, cz + 5, "anvil"), s.set(cx - 1, 5, cz + 5, "smithing_table"), s.set(cx + 1, 5, cz - 5, "loom"), s.set(cx - 1, 5, cz - 5, "smithing_table")
    s.box(cx, 12, cz, cx, 22, cz, "chain"), s.disc(cx, 11, cz, 2, "gold_block", 1), s.disc(cx, 11, cz, 1, "shroomlight"), [s.set(cx + a, 10, cz + b, "lantern[hanging=true]") for a, b in ((2, 0), (-2, 0), (0, 2), (0, -2))]
    for a in (-.83, -.28, .28, .83): s.set(cx + 7 * COS(a), 6, cz + 7 * SIN(a), "shroomlight")
    [s.set(cx + a, 16, cz + b, "shroomlight") for a, b in ((7, 3), (7, -3), (-2, 7), (-2, -7))]
    number(s, 4, 25, -2, "blue", "x")

    # 5: the library. The lowest of three giant books is the reading room; the top one lies open.
    bx, bz = 30, 15

    def book(x0, y0, z0, x1, y1, z1, cover, spine):
        s.box(x0, y0, z0, x1, y1, z1, ("white_terracotta", "birch_planks", "smooth_sandstone")), s.box(x0 - 1, y0, z0 - 1, x1 + 1, y0, z1 + 1, cover), s.box(x0 - 1, y1, z0 - 1, x1 + 1, y1, z1 + 1, cover)
        for y in range(y0 + 1, y1): s.box(x0, y, z0, x1, y, z1, "birch_planks" if y % 2 else "smooth_quartz")
        s.box(x1 + 1, y0, z0 - 1, x1 + 2, y1, z1 + 1, cover), [s.box(x1 + 3, y0 + 1, z, x1 + 3, y1 - 1, z, spine) for z in (z0 + 1, (z0 + z1) // 2, z1 - 1)]
    book(bx - 9, 4, bz - 8, bx + 7, 13, bz + 8, "purple_terracotta", "gold_block")
    s.box(bx - 8, 5, bz - 7, bx + 6, 12, bz + 7, "air"), s.box(bx - 9, 4, bz - 7, bx + 6, 4, bz + 7, ("dark_oak_planks", "spruce_planks")), s.box(bx - 3, 4, bz - 3, bx + 3, 4, bz + 3, "red_wool")
    s.box(bx - 10, 4, bz - 2, bx - 9, 4, bz + 2, PAVE), s.box(bx - 10, 5, bz - 2, bx - 9, 9, bz + 2, "air")
    for q in (-3, 3): s.box(bx - 10, 5, bz + q, bx - 9, 10, bz + q, "gold_block"), s.set(bx - 10, 11, bz + q, "lantern")
    s.box(bx - 10, 10, bz - 2, bx - 9, 10, bz + 2, "gold_block")
    for z in (-7, 7):
        s.box(bx - 7, 5, bz + z, bx + 6, 11, bz + z, "bookshelf"), [s.box(bx + x, 5, bz + z, bx + x, 12, bz + z, "stripped_dark_oak_log") for x in (-8, -3, 2)]
        for x in (-6, 0, 5): s.box(bx + x - 1, 8, bz + z, bx + x, 9, bz + z, "yellow_stained_glass"), s.box(bx + x - 1, 8, bz + z + (1 if z > 0 else -1), bx + x, 9, bz + z + (1 if z > 0 else -1), "yellow_stained_glass")
    s.box(bx + 6, 5, bz - 6, bx + 6, 11, bz + 6, "bookshelf"), s.box(bx + 6, 7, bz - 1, bx + 6, 10, bz + 1, "gold_block"), s.box(bx + 6, 8, bz, bx + 6, 9, bz, "sea_lantern")
    for q in (-4, 4): s.set(bx, 5, bz + q, "lectern[facing=west]"), s.set(bx - 5, 5, bz + q, "spruce_stairs[facing=west]"), s.box(bx - 4, 5, bz + q, bx - 3, 5, bz + q, "dark_oak_slab[type=top]"), s.set(bx - 4, 6, bz + q, "candle[candles=3,lit=true]")
    for x in (-5, 3):
        for z in (-4, 0, 4): s.set(bx + x, 12, bz + z, "chain"), s.set(bx + x, 11, bz + z, "lantern[hanging=true]")
    book(bx - 6, 14, bz - 6, bx + 7, 18, bz + 5, "green_terracotta", "gold_block")
    for x in range(-10, 11):                                            # the open book, pages curling up from its spine
        h = 19 + round(1.2 + 2.6 * SIN(min(1, abs(x) / 9) * 2.6))
        for z in range(-8, 9):
            s.set(bx + x, h - 1, bz + z, "red_terracotta"), s.set(bx + x, h, bz + z, "red_terracotta" if abs(z) == 8 or abs(x) == 10 else "smooth_quartz")
            if abs(z) < 7 and 2 < abs(x) < 9 and z % 2 == 0 and (x * 5 + z * 3) % 11: s.set(bx + x, h, bz + z, "light_gray_concrete")
    s.box(bx, 19, bz - 8, bx, 20, bz + 8, "red_terracotta"), s.curve([(bx, 21, bz + 5), (bx, 20, bz + 10), (bx, 14, bz + 11), (bx, 9, bz + 10)], "yellow_wool", .7)
    for i, (dx, dy, dz) in enumerate(((-4, 4, -2), (2, 6, 1), (-1, 9, -1), (4, 8, 3))): s.set(bx + dx, 20 + dy, bz + dz, ("sea_lantern", "shroomlight")[i % 2]), [s.set(bx + dx + a, 20 + dy + b, bz + dz, "gold_block") for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]      # letters taking off
    number(s, 5, 17, 22, "purple", "x")

    keep = [(0, 0, 15), (0, 26, 14), (25, -2, 6), (-26, -2, 11), (16, 8, 8), (16, -7, 7), (0, 45, 8), (-30, 14, 15), (-28, -16, 14), (-28, -31, 9), (0, -28, 20), (29, -14, 15), (30, 15, 15), (-12, 20, 8), (17, 22, 6), (-19, 0, 5), (19, 0, 5), (-41, 14, 13), (0, -45, 18), (-14, 20, 5), (12, 21, 5)]
    for x, z in ((-4, 30), (4, 23), (-16, 20), (-17, 4), (-17, -4), (-15, -16), (15, -5), (15, 6), (8, 20), (-8, 11), (7, -11)): s.lamp(x, z) if s.free_ground(x, z, 0) or s.get(x, 5, z) == "air" else None
    s.grove(9, lambda x, z: s.bigtree(x, z, "cherry", s.r.randint(8, 11), 5, 1), 9, keep), s.grove(9, lambda x, z: s.bigtree(x, z, "oak", s.r.randint(8, 12), 5, 1), 8, keep), s.boulders(6, keep=keep)
    s.garden(("poppy", "dandelion", "cornflower", "oxeye_daisy", "orange_tulip"), .75)
    s.place("training_grounds", 0, 5, 9, 62), s.place("training_landing", 0, 5, 31, 6)
    s.place("training_range", -20, 5, 14, 9), s.place("training_target", -28, 5, 14, 6), s.place("training_footwork", -28, 5, -20, 13)
    s.place("training_ring", 0, 5, -27, 10), s.place("training_armoury", 28, 5, -14, 8), s.place("training_library", 28, 5, 15, 9)
    s.person("guild_trainer#1", -20, 5, 20, 150), s.person("guild_trainer#2", -22, 5, -28, -60), s.person("guild_trainer#3", 6, 5, -15, 0), s.person("guild_trainer#4", 32, 5, -14, 90)
    s.person("guild_master#1", 33, 5, 15, 90)
    return s


@site
def west_road():
    """The road from the city's West Gate past the training grounds, on a bank of its own where there is no land yet.
    It goes on from the gate's paving (east end) and stops at x -324, where the mainland's road takes over. No spots: only the hub has it."""
    s = Site("west_road", "The West Road", (46, 8), 14, 31)
    old = 36                                                            # from here on the city's beach is under it: only pave
    for x in range(-46, 43):
        for z in range(-8, 7):
            road, spur = abs(z) <= 3, abs(x + 42) <= 2 and z < -3
            if x >= old:
                if not road: continue
            else:
                s.box(x, s.y0, z, x, -2, z, "stone"), s.box(x, -2, z, x, 0, z, "dirt")
            s.ground[x, z] = 1
            s.set(x, 1, z, ("stone_bricks", "stone_bricks", "cracked_stone_bricks") if abs(z) == 3 and not (abs(x + 42) <= 2 and z < 0) else PAVE if road or spur else "grass_block")
            if x < old: s.box(x, 2, z, x, 5, z, "air")
    for x in range(-34, old, 12): s.lamp(x, -5), s.lamp(x + 6, 5)
    # a bullseye on a post where the way to the training grounds turns off, facing whoever comes out of the gate
    x, z = -29, -5
    s.box(x, 2, z, x, 5, z, "stripped_dark_oak_log")
    for dy in range(-2, 3):
        for dz in range(-2, 3):
            d = math.hypot(dy, dz)
            if d < 2.5: s.set(x, 8 + dy, z + dz, "gold_block" if d < .5 else "red_concrete" if d < 1.5 else "white_concrete"), s.set(x - 1, 8 + dy, z + dz, "stripped_spruce_wood")
    s.set(x, 11, z, "lantern")
    for q in (-46, -38): s.set(q, 2, -8, "stone_brick_wall"), s.set(q, 3, -8, "lantern")
    s.garden(("poppy", "dandelion", "cornflower", "oxeye_daisy", "orange_tulip"), .5)
    return s
