"""The one build inside the city: the hall of the Magic Council, a street south of the plaza where everybody starts.

It stands where the city had an empty walled yard for training. The Council got it once the Training Grounds outside the West
Gate had opened (Evan, Dec 25 2026: not in front of Fairy Tail, and very close to spawn). y = 1 is the street."""
import math

from kit import Site

SITES = {}
F, U = 5, 21                                                    # the ground floor, and the floor of the assembly above it
CZ = 2                                                          # the middle of the rotunda
TAU, COS, SIN = math.tau, math.cos, math.sin
STONE = ("stone_bricks", "stone_bricks", "stone_bricks", "polished_andesite", "andesite")
WHITE = ("smooth_quartz", "smooth_quartz", "calcite", "quartz_block")
ROOF = ("waxed_oxidized_cut_copper", "waxed_oxidized_cut_copper", "waxed_oxidized_copper", "waxed_weathered_cut_copper")


def site(f):
    SITES[f.__name__] = f
    return f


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


def pointed(s, x, y, z, r, h, tip=True):
    """A copper roof on a round tower, with gold at its tip."""
    s.tube(x, y - 1, y - 1, z, r + .9, "smooth_quartz", 2), s.cone(x, y, z, r + 1, h, ROOF)
    for k in range(4):
        for i in range(h): s.set(x + (r + 1) * (1 - i / h) * COS(k * TAU / 4), y + i, z + (r + 1) * (1 - i / h) * SIN(k * TAU / 4), "gold_block")
    if tip: s.box(x, y + h, z, x, y + h + 1, z, "gold_block"), s.set(x, y + h + 2, z, "lightning_rod")


@site
def council_hall():
    """A white citadel on a stone base, north side to the plaza. Below: the great hall with the clerk's desk, the archive in the
    east and the Rune Knights' quarters and cells in the west. Stairs in both wings lead to the terrace on the roof, and from
    there a door into the rotunda: the assembly, with four rising rings of seats round a magic circle, under a copper dome."""
    s = Site("council_hall", "The Hall of the Magic Council", (26, 31), 86, 33, depth=0)
    s.street = 1

    # ---- the old yard goes, and the base ----
    s.box(-26, 1, -24, 24, 1, 23, "grass_block"), s.box(-26, 2, -24, 24, 22, 23, "air")
    s.box(-11, 1, -29, 11, 1, -24, STONE), s.box(-5, 2, -29, 5, 8, -25, "air")
    for y in range(1, F + 1):
        w = 24 if y < 3 else 23
        s.box(-w, y, -19, w, y, 23, STONE if y < F else ("polished_andesite", "smooth_stone", "stone_bricks"))
        s.box(-11, y, -25, 11, y, -19, STONE if y < F else "smooth_quartz")
    for x in range(-24, 25): s.set(x, 3, 23, "stone_brick_stairs[facing=north]")
    for k in range(4):                                           # the steps, straight down to the street from the plaza
        s.box(-4, 1, -26 - k, 4, F - 1 - k, -26 - k, STONE), s.box(-4, F - k, -26 - k, 4, F - k, -26 - k, "quartz_stairs[facing=south]")
        s.set(0, F - k, -26 - k, "quartz_stairs[facing=south]")
        for q in (-5, 5): s.box(q, 1, -26 - k, q, F - k, -26 - k, STONE), s.set(q, F - k + 1, -26 - k, "stone_brick_wall")
    for q in (-5, 5): s.box(q, 1, -29, q, 4, -29, "chiseled_stone_bricks"), s.set(q, 5, -29, "lantern"), s.set(q, F + 2, -26, "lantern")

    # ---- the main block: white walls with tall windows between pillars ----
    s.box(-21, F + 1, -18, 21, U - 1, 22, WHITE), s.box(-20, F + 1, -17, 20, U - 1, 21, "air"), s.box(-20, F, -17, 20, F, 21, ("polished_diorite", "smooth_quartz"))
    s.walls(-22, F + 1, -19, 22, F + 2, 23, "polished_andesite")
    s.box(-22, U, -19, 22, U, 23, "smooth_quartz"), s.walls(-22, U - 1, -19, 22, U - 1, 23, "gold_block"), s.box(-21, U, -18, 21, U, 22, ("polished_andesite", "smooth_stone", "stone_bricks"))
    for z in range(-13, 16, 4):
        for q in (-1, 1):
            s.box(q * 22, F + 3, z - 2, q * 22, U - 2, z - 2, "quartz_pillar")
            for y0, y1, b in ((F + 5, F + 11, "light_blue_stained_glass"), (F + 12, F + 13, "blue_stained_glass")): s.box(q * 21, y0, z - 1, q * 21, y1, z + 1, b)
            for e in (-1, 1): s.set(q * 21, F + 13, z + e, WHITE)
    for x in (-12, -8, -4, 0, 4, 8, 12):                         # the back
        s.box(x - 2, F + 3, 23, x - 2, U - 2, 23, "quartz_pillar")
        if abs(x) > 4: s.box(x - 1, F + 5, 22, x + 1, F + 12, 22, "light_blue_stained_glass"), s.set(x, F + 13, 22, "blue_stained_glass")
    s.box(14, F + 3, 23, 14, U - 2, 23, "quartz_pillar")
    for x in range(-22, 23):
        for z in range(-19, 24):
            if abs(x) == 22 or z in (-19, 23): s.set(x, U + 1, z, "stone_brick_wall" if (x + z) % 5 else "polished_andesite")
            if (abs(x) == 22 or z in (-19, 23)) and (x + z) % 10 == 0: s.set(x, U + 2, z, "lantern")

    # ---- the great hall ----
    for q in (-1, 1):
        s.box(q * 11, F + 1, -17, q * 11, U - 1, 21, WHITE), s.box(q * 11, F + 1, -17, q * 11, F + 1, 21, "polished_andesite")
        for z in (-12, 14):                                      # doors into the wings
            s.box(q * 11, F + 1, z - 1, q * 11, F + 4, z + 1, "air"), s.box(q * 11, F + 5, z - 1, q * 11, F + 5, z + 1, "gold_block")
        for z in (-8, -4, 0, 4, 8):                              # pictures of the city's laws, in blue and gold
            s.box(q * 11, F + 4, z, q * 11, F + 10, z, "blue_wool"), s.set(q * 11, F + 7, z, "gold_block")
        for z in (-15, -9, -3, 3, 9, 18):
            s.box(q * 8, F + 1, z, q * 8, U - 1, z, "quartz_pillar"), s.set(q * 8, F + 1, z, "chiseled_quartz_block"), s.set(q * 8, U - 1, z, "gold_block"), s.set(q * 8, U - 2, z, "chiseled_quartz_block")
            s.set(q * 7, F + 6, z, "polished_andesite_slab[type=top]"), s.set(q * 7, F + 7, z, "lantern")
    for x, b in ((0, "blue_concrete"), (1, "blue_concrete"), (-1, "blue_concrete"), (2, "gold_block"), (-2, "gold_block")): s.box(x, F, -25, x, F, 11, b)
    s.disc(0, F, 0, 6.4, "blue_concrete"), s.disc(0, F, 0, 5.4, "gold_block", 4.6), s.disc(0, F, 0, 4.5, "polished_diorite"), s.disc(0, F, 0, 1.6, "sea_lantern")
    for i in range(6): s.line((4.2 * COS(i * TAU / 6 + .52), F, 4.2 * SIN(i * TAU / 6 + .52)), (4.2 * COS((i + 2) * TAU / 6 + .52), F, 4.2 * SIN((i + 2) * TAU / 6 + .52)), "light_blue_concrete")
    for z in (-10, 10):                                          # chandeliers
        s.box(0, U - 4, z, 0, U - 1, z, "chain"), s.disc(0, U - 5, z, 2.6, "gold_block", 1.6), s.line((-2, U - 5, z), (2, U - 5, z), "gold_block"), s.line((0, U - 5, z - 2), (0, U - 5, z + 2), "gold_block")
        for i in range(8): s.set(2.4 * COS(i * TAU / 8), U - 4, z + 2.4 * SIN(i * TAU / 8), "lantern")
    s.box(-4, F + 1, 12, 4, F + 1, 12, "stripped_dark_oak_log[axis=x]"), s.box(-4, F + 1, 13, -4, F + 1, 14, "dark_oak_planks"), s.box(4, F + 1, 13, 4, F + 1, 14, "dark_oak_planks")
    s.set(-4, F + 2, 12, "lantern"), s.set(4, F + 2, 12, "lantern"), s.set(2, F + 2, 12, "candle[candles=3,lit=true]")
    s.box(-6, F + 1, 21, 6, F + 14, 21, "blue_wool"), s.box(-6, F + 1, 21, -6, F + 14, 21, "gold_block"), s.box(6, F + 1, 21, 6, F + 14, 21, "gold_block")
    emblem(lambda u, h, b: s.set(u, F + 3 + h, 21, b))

    # the boards with the Council's missions, one on each side, and Fiore Living furniture (plain blocks without that mod)
    for x, way, e in ((-10, "east", -1), (10, "west", 1)):
        for c in range(5):
            for r in range(3): s.set(x, F + 1 + r, e * (c - 2), f"arcaneguilds:quest_board[facing={way},column={c},row={r}]")
        for z in (-2, 2): s.set(x, F + 1 + 3, z, "lantern")
        for z in (-9, 6): s.set(x, F + 1, z, f"fioreliving:wooden_bench[facing={way}]")
        s.set(x, F + 1, -16, f"fioreliving:trophy_case[facing={way}]"), s.set(x, F + 1, -15, f"fioreliving:crystal_lamp[facing={way}]"), s.set(x, F + 1, 20, f"fioreliving:fireplace_mantel[facing={way}]"), s.set(x, F + 1, 18, f"fioreliving:guildmaster_chair[facing={way}]")
    for u in range(-3, 4):                                       # the meeting table behind the clerk
        s.set(u, F + 1, 18, f"fioreliving:banquet_table[facing=south,left={str(u > -3).lower()},right={str(u < 3).lower()}]")
        if u % 2: s.set(u, F + 1, 17, "fioreliving:tavern_chair[facing=south]"), s.set(u, F + 1, 19, "fioreliving:tavern_chair[facing=north]")
    s.set(-2, F + 2, 12, "fioreliving:candle_holder[facing=north]")

    # ---- the wings: stairs up to the terrace, the archive in the east, the Rune Knights in the west ----
    for q in (-1, 1):
        for k in range(16):
            z = 7 - k
            s.box(q * 17, F + 1, z, q * 19, F + k, z, "stone_bricks") if k else None
            s.box(q * 17, F + 1 + k, z, q * 19, F + 1 + k, z, "polished_andesite_stairs[facing=north]" if k < 15 else "polished_andesite")
            if k > 2: s.set(q * 16, F + 2 + k, z, "stone_brick_wall") if F + 2 + k < U else None
            s.box(q * 16, F + 1, z, q * 16, F + 1 + k, z, "polished_diorite")
        s.box(q * 17, U, -7, q * 19, U, -2, "air")               # the way out
        for k in range(12, 15): s.box(q * 17, F + 1 + k, 7 - k, q * 19, F + 1 + k, 7 - k, "polished_andesite_stairs[facing=north]")
        s.box(q * 16, U + 1, -7, q * 16, U + 1, -1, "stone_brick_wall"), s.box(q * 17, U + 1, -1, q * 20, U + 1, -1, "stone_brick_wall"), s.set(q * 16, U + 2, -1, "lantern"), s.box(q * 20, U + 1, -7, q * 20, U + 1, -2, "stone_brick_wall")
        for z in (-15, -10, 12, 17): s.box(q * 14, U - 5, z, q * 14, U - 1, z, "chain"), s.set(q * 14, U - 6, z, "lantern[hanging=true]")
        s.box(q * 12, F, -17, q * 20, F, 21, ("polished_andesite", "smooth_stone") if q < 0 else "dark_oak_planks")
    for z in (10, 17, 20):                                       # shelves
        for x in range(13, 20): s.box(x, F + 1, z, x, F + 8, z, "bookshelf" if (x + z) % 5 else "chiseled_bookshelf"), s.set(x, F + 9, z, "dark_oak_slab")
    for z in range(-16, -9): s.box(20, F + 1, z, 20, F + 4, z, "bookshelf")
    for z in range(-7, 8): s.box(12, F + 1, z, 12, F + 8, z, "bookshelf" if z % 4 else "chiseled_bookshelf"), s.set(12, F + 9, z, "dark_oak_slab")
    for x, z, b in ((15, -14, "lectern[facing=west]"), (17, -15, "cartography_table"), (17, -12, "enchanting_table"), (14, 12, "lectern[facing=west]"), (18, 13, "amethyst_block"), (18, 14, "lectern[facing=west]")): s.set(x, F + 1, z, b)
    for z in range(-6, 7):                                       # the knights' beds, their armour and the training floor
        s.set(-12, F + 1, z, "blue_wool" if z % 2 else "white_wool"), s.set(-13, F + 1, z, "blue_carpet" if z % 2 else "air")
    s.box(-19, F, -16, -13, F, -9, "blue_concrete"), s.box(-18, F, -15, -14, F, -10, "polished_diorite")
    for x in (-19, -15): s.box(x, F + 1, -16, x, F + 2, -16, "target"), s.set(x, F + 3, -16, "carved_pumpkin[facing=south]")
    s.set(-20, F + 1, -11, "anvil"), s.set(-20, F + 1, -10, "smithing_table"), s.set(-20, F + 1, -9, "grindstone[face=floor]")
    for z in range(9, 22):                                       # three cells
        if z in (9, 13, 17, 21): s.box(-20, F + 1, z, -16, F + 6, z, "polished_deepslate")
        else: s.box(-16, F + 1, z, -16, F + 6, z, "iron_bars")
        s.box(-20, F + 7, z, -16, F + 7, z, "polished_deepslate")
    for z in (11, 15, 19): s.set(-20, F + 1, z, "hay_block")

    for z in (-16, -14, -12): s.set(-12, F + 1, z, "fioreliving:weapon_rack[facing=west]")
    for z in (-4, 0, 4): s.set(-15, F + 1, z, "fioreliving:display_table[facing=east]")
    s.set(-14, F + 1, 8, "fioreliving:guild_table[facing=east,left=false,right=false]"), s.set(-14, F + 1, 7, "fioreliving:tavern_chair[facing=south]"), s.set(-14, F + 1, 9, "fioreliving:tavern_chair[facing=north]")
    for x in (14, 15): s.set(x, F + 1, 4, f"fioreliving:guild_table[facing=south,left={str(x == 15).lower()},right={str(x == 14).lower()}]"), s.set(x, F + 1, 3, "fioreliving:tavern_chair[facing=south]"), s.set(x, F + 1, 5, "fioreliving:tavern_chair[facing=north]")
    for x in (13, 15): s.set(x, F + 1, -17, "fioreliving:display_table[facing=south]")
    for z in (-4, 0): s.set(15, F + 1, z, "fioreliving:trophy_case[facing=west]")
    s.person("council_records_keeper", 14, F + 1, -11, 90), s.person("council_jailer", -14, F + 1, 14, -90)

    # ---- the rotunda on the roof ----
    R, TOP = 17, U + 15
    s.cyl(0, U + 1, TOP + 1, CZ, R - .5, "air"), s.cyl(0, U, U, CZ, R - 1, ("polished_diorite", "smooth_quartz"))
    s.tube(0, U + 1, TOP, CZ, R + .4, WHITE, 1.7), s.tube(0, U + 1, U + 2, CZ, R + .9, "polished_andesite", 1.4)
    s.tube(0, TOP + 1, TOP + 1, CZ, R + 1.4, "smooth_quartz", 2.6), s.tube(0, TOP + 2, TOP + 2, CZ, R + 1.4, "gold_block", 1.2)
    for i in range(20):
        a, b = (i + .5) * TAU / 20, i * TAU / 20
        for y in range(U + 1, TOP + 1): s.set((R + 1) * COS(a), y, CZ + (R + 1) * SIN(a), "quartz_pillar")
        for y in range(U + 6, TOP - 1):
            for d in (-.06, 0, .06):
                for r in (R - .8, R): s.set(r * COS(b + d), y, CZ + r * SIN(b + d), "light_blue_stained_glass" if y < TOP - 4 else "yellow_stained_glass")
    # the assembly: rings of seats, cell by cell
    seats = 0
    for x in range(-15, 16):
        for z in range(-15, 16):
            d = math.hypot(x, z)
            if not 6.5 <= d < 14.9: continue
            a, h = abs(math.atan2(x, -z)), int((d - 6.5) // 2)  # 0 at the door in the north
            if abs(x) <= 2 and z < 0 or a > 2.35: continue       # the way in, and the Council's own side
            walk = abs(a - 1.2) < 1.2 / d
            for y in range(U + 1, U + 1 + h): s.set(x, y, CZ + z, "dark_oak_planks")
            if walk: continue
            if (d - 6.5) % 2 < 1.05:
                f = ("east" if x > 0 else "west") if abs(x) > abs(z) else ("south" if z > 0 else "north")
                s.set(x, U + 1 + h, CZ + z, "dark_oak_stairs[facing=%s]" % f)
                seats += 1
            else: s.set(x, U + 1 + h, CZ + z, "dark_oak_planks" if h < 3 else "polished_blackstone")
    for x in range(-11, 12):                                     # the dais, and nine seats: the high one is the Chairman's
        for z in range(7, 16):
            if math.hypot(x, z) < 15.4 and math.atan2(abs(x), z) < .79:
                s.box(x, U + 1, CZ + z, x, U + (2 if z > 9 else 1), CZ + z, "polished_diorite" if z not in (7, 10) else "gold_block")
    s.box(-1, U + 1, CZ + 7, 1, U + 1, CZ + 7, "quartz_stairs[facing=south]"), s.box(-1, U + 2, CZ + 10, 1, U + 2, CZ + 10, "quartz_stairs[facing=south]")
    for i in range(9):
        a = (i - 4) * .172
        x, z, h = 13.4 * SIN(a), CZ + 13.4 * COS(a), 9 if i == 4 else 4
        s.box(x, U + 3, z + 1, x, U + 3 + h, z + 1, "blue_wool"), s.set(x, U + 4 + h, z + 1, "gold_block"), s.set(x, U + 3, z, "fioreliving:guildmaster_chair[facing=north]")
        s.place(f"council_seat_{(0, 1, 2, 3, 4, 5, 6, 7, 8)[(4 - i) * 2 - 1 if i < 4 else (i - 4) * 2]}", x, U + 4, z, 1)     # the holograms (CouncilSeats)
        if i == 4:
            for e in (-1, 1): s.box(e, U + 3, z + 1, e, U + 10, z + 1, "blue_wool"), s.set(e, U + 11, z + 1, "gold_block")
    s.disc(0, U, CZ, 6.2, "blue_concrete"), s.disc(0, U, CZ, 5.4, "gold_block", 4.6), s.disc(0, U, CZ, 4.5, "polished_diorite"), s.disc(0, U, CZ, 2.4, "sea_lantern", 1.4), s.set(0, U, CZ, "gold_block")
    s.box(-1, U, -15, 1, U, -5, "blue_concrete"), s.box(-2, U, -15, -2, U, -5, "gold_block"), s.box(2, U, -15, 2, U, -5, "gold_block")
    s.box(-2, U + 1, -17, 2, U + 5, -13, "air"), s.box(-1, U + 6, -17, 1, U + 6, -13, "air")
    for q in (-3, 3): s.box(q, U + 1, -16, q, U + 6, -16, "quartz_pillar"), s.set(q, U + 7, -16, "gold_block"), s.set(q, U + 3, -17, "lantern")
    s.box(-2, U + 7, -16, 2, U + 7, -16, "gold_block")
    for q in (-1, 1): s.set(q * 9, U + 3, CZ + 12, "fioreliving:crystal_lamp[facing=north]")
    s.person("council_usher", 4, U + 2, CZ + 8, 180)
    # the dome
    V = TOP + 2
    for y in range(0, 20):
        r = 17.2 * math.sqrt(max(0, 1 - (y / 19.4) ** 2))
        s.disc(0, V + y, CZ, r, ROOF, max(-1, r - 2.2 if y < 17 else -1))
        for i in range(10): s.set(r * COS(i * TAU / 10), V + y, CZ + r * SIN(i * TAU / 10), "gold_block")
    W = V + 19                                                   # the lantern on top
    s.cyl(0, W, W, CZ, 4, "smooth_quartz"), s.tube(0, W + 1, W + 1, CZ, 4, "stone_brick_wall", 1)
    for i in range(8): s.box(2.8 * COS(i * TAU / 8), W + 1, CZ + 2.8 * SIN(i * TAU / 8), 2.8 * COS(i * TAU / 8), W + 6, CZ + 2.8 * SIN(i * TAU / 8), "quartz_pillar")
    s.box(0, W + 1, CZ, 0, W + 6, CZ, "sea_lantern"), s.cone(0, W + 7, CZ, 3.8, 6, ROOF), s.box(0, W + 13, CZ, 0, W + 15, CZ, "gold_block"), s.set(0, W + 16, CZ, "lightning_rod")
    for i in range(44): s.set(8 * COS(i * TAU / 44), TOP - 2, CZ + 8 * SIN(i * TAU / 44), "gold_block" if i % 4 else "sea_lantern")
    for i in range(4): s.box(8 * COS(i * TAU / 4), TOP - 1, CZ + 8 * SIN(i * TAU / 4), 8 * COS(i * TAU / 4), V + 15, CZ + 8 * SIN(i * TAU / 4), "chain")

    # ---- towers: two round ones to the plaza, two bell towers behind ----
    for q in (-1, 1):
        x, z, h = q * 19, -17, F + 32
        s.cyl(x, 2, h, z, 4.4, WHITE), s.tube(x, 2, F + 2, z, 4.9, "polished_andesite", 1), s.tube(x, U, U, z, 5.1, "gold_block", 1)
        for k in range(8):
            b = k * TAU / 8
            for y in range(h - 8, h - 1): s.set(x + 4.4 * COS(b), y, z + 4.4 * SIN(b), "yellow_stained_glass" if k % 2 == 0 else "quartz_pillar")
        pointed(s, x, h + 1, z, 4.4, 14)
        for d in (-1, 0, 1):
            for y in range(F + 6, U - 1): s.set(x + d, y, z - 5, "blue_wool" if y > F + 6 or not d else "air")
            s.set(x + d, F + 12, z - 5, "gold_block" if not d else "blue_wool"), s.set(x + d, U - 1, z - 5, "gold_block")
        x, z, h = q * 19, 18, F + 50
        s.box(x - 4, 2, z - 3, x + 4, h, z + 4, WHITE), s.box(x - 3, U + 1, z - 2, x + 3, h - 12, z + 3, "stone_bricks")
        s.box(x - 4 if q > 0 else x - 1, F + 1, z - 3, x + 1 if q > 0 else x + 4, U - 1, z + 3, "air")                     # the wings go on under them
        for dx in (-4, 4):
            for dz in (-3, 4): s.box(x + dx, U + 1, z + dz, x + dx, h, z + dz, "quartz_pillar")
        for y in (U + 1, F + 32, h): s.walls(x - 5, y, z - 4, x + 5, y, z + 5, "gold_block" if y != F + 32 else "smooth_quartz")
        s.box(x - 3, h - 10, z - 2, x + 3, h - 1, z + 3, "air"), s.box(x - 3, h - 11, z - 2, x + 3, h - 11, z + 3, "smooth_quartz")
        for dx in (-4, 4): s.box(x + dx, h - 10, z - 1, x + dx, h - 3, z + 2, "air")
        for dz in (-3, 4): s.box(x - 2, h - 10, z + dz, x + 2, h - 3, z + dz, "air")
        s.box(x, h - 3, z, x, h, z, "chain"), s.box(x - 1, h - 7, z - 1, x + 1, h - 4, z + 1, "gold_block"), s.walls(x - 2, h - 8, z - 2, x + 2, h - 8, z + 2, "raw_gold_block"), s.set(x, h - 9, z, "gold_block")
        for dz in (-4, 5):                                       # a clock on both sides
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

    # ---- the portico: pillars, a gable, the scales ----
    P0, P1 = -18, -25
    s.box(-10, F + 1, -24, 10, F + 14, -19, "air")
    for x in (-10, -7, -4, 4, 7, 10):
        s.box(x, F + 1, P1 + 1, x, F + 13, P1 + 1, "quartz_pillar"), s.set(x, F + 1, P1 + 1, "chiseled_quartz_block"), s.set(x, F + 13, P1 + 1, "chiseled_quartz_block")
    s.box(-11, F + 14, P1, 11, F + 14, P0, "smooth_quartz"), s.box(-11, F + 15, P1, 11, F + 15, P0, "smooth_quartz"), s.box(-11, F + 15, P1, 11, F + 15, P1, "gold_block")
    for k in range(12):
        w = 11 - k
        s.box(-w, F + 16 + k, P1 + 1, w, F + 16 + k, P0 - 2, WHITE)     # it leaves the terrace in front of the rotunda's door free
        for q in (-1, 1): s.box(q * (w + 1), F + 16 + k, P1, q * (w + 1), F + 16 + k, P0 - 2, ROOF)
    s.box(0, F + 28, P1, 0, F + 28, P0 - 2, "gold_block"), s.box(0, F + 29, P1, 0, F + 30, P1, "gold_block")
    emblem(lambda u, h, b: s.set(u, F + 15 + h, P1, b) if abs(u) <= 11 - max(0, h - 1) else None)
    s.box(-3, F + 1, P0 - 1, 3, F + 8, P0 + 1, "air"), s.box(-2, F + 9, P0 - 1, 2, F + 9, P0 + 1, "air")
    for q in (-1, 1):
        s.box(q * 4, F + 1, P0, q * 4, F + 9, P0, "polished_deepslate"), s.set(q * 3, F + 9, P0, "gold_block"), s.box(q * 2, F + 10, P0, 0, F + 10, P0, "gold_block")
        s.box(q * 7, F + 3, P0 - 1, q * 7, F + 12, P0 - 1, "blue_wool"), s.set(q * 7, F + 7, P0 - 1, "gold_block"), s.set(q * 7, F + 9, P0 - 1, "gold_block")
        for x in (4, 9): s.set(q * x, F + 13, P1 + 3, "lantern[hanging=true]")

    # ---- hedges and flowers round the base ----
    for x in range(-26, 25):
        for z in range(-24, 24):
            if s.get(x, 1, z) == "grass_block" and s.get(x, 2, z) == "air" and (x * 7 + z * 3) % 5 == 0: s.set(x, 2, z, ("cornflower", "white_tulip", "azalea", "allium", "blue_orchid"))
    s.light(9, sky=False)                                        # the city stays bright at night, and no monster ever appears in here
    s.lit = True
    return s
