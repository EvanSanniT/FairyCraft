"""The towns of Fiore's outer ring (Dec 25 2026), further along the Fiore Railway: Malba, Clover, Margaret, Freesia, Balsam and Oak.

Built like the first five (see sites_outer.py): y 1 is the ground, people walk on y 2, and the track crosses each town from
edge to edge along one side. The show gives their names and a hint of each (Oak had a dark guild castle, Clover hosts the
guild masters' meetings, Margaret is the home of a guild with a serpent for its mark, Balsam has baths); the rest, and every
build, is original.
"""
import math

import sites_outer
from sites_more import cart, field, garland, pen, tent, well
from sites_outer import PALE, beds, bunting, depot, fountain, gate, ground, inn, spring, track
from kit import Site
from sites_towns import stall

SITES = {}
COS, SIN, TAU = math.cos, math.sin, math.tau
TRACKS = {"malba": ("z", 48, -1), "clover": ("z", 48, -1), "margaret": ("x", 48, -1), "freesia": ("x", 48, -1), "balsam": ("z", -48, 1), "oak": ("x", -48, 1)}
sites_outer.TRACKS.update(TRACKS)


def site(f):
    SITES[f.__name__] = f
    return f


def houses(s, rows, looks, **more):
    """rows: x, z, width, depth, floors, door, axis. looks: wall, post, roof name, roof block, trim name, trim block."""
    for i, (x, z, w, d, f, door, axis) in enumerate(rows):
        k = looks[(i * 3 + i // len(looks)) % len(looks)]
        s.cottage(x, z, x + w, z + d, 1, f, k[0], k[1], k[2] + "_stairs", k[3], (k[4] + "_stairs", k[5]), door=door, axis=axis, **more)


def lamps(s, spots, h=4, *a):
    for x, z in spots:
        if not s.solid(x, 2, z) and s.g(x, z, None) is not None: s.lamp(x, z, h, 1, *a)


# ------------------------------------------------------------------------------------------------------------------ Malba

def flat_house(s, x0, z0, x1, z1, floors, wall, trim, door, awning, dome=None):
    """A desert house: thick pale walls, small arched windows, a roof terrace with a parapet, a striped awning over the door."""
    y = 1
    s.box(x0, y, z0, x1, y, z1, "cut_sandstone")
    for k in range(floors):
        q = 0 if k < floors - 1 or floors == 1 else 2                   # the top floor steps back behind a terrace
        a0, b0, a1, b1 = x0 + q, z0 + q, x1 - q, z1 - q
        s.box(a0, y + 1, b0, a1, y + 5, b1, "air"), s.walls(a0, y + 1, b0, a1, y + 5, b1, wall), s.box(a0, y + 5, b0, a1, y + 5, b1, trim)
        for x in range(a0 + 2, a1 - 1, 3):
            for z in (b0, b1): s.box(x, y + 2, z, x, y + 3, z, "light_blue_stained_glass_pane" if k else "acacia_fence")
        for z in range(b0 + 2, b1 - 1, 3):
            for x in (a0, a1): s.box(x, y + 2, z, x, y + 3, z, "light_blue_stained_glass_pane" if k else "acacia_fence")
        s.set((a0 + a1) // 2, y + 4, (b0 + b1) // 2, "lantern[hanging=true]")
        if q:
            for x in range(x0, x1 + 1):
                for z in (z0, z1): s.set(x, y + 1, z, trim if x % 2 else "smooth_sandstone_slab")
            for z in range(z0, z1 + 1):
                for x in (x0, x1): s.set(x, y + 1, z, trim if z % 2 else "smooth_sandstone_slab")
            s.box(a0, y + 1, (b0 + b1) // 2, a0, y + 2, (b0 + b1) // 2, "air")
        y += 5
    q = 2 if floors > 1 else 0
    if dome: s.cyl((x0 + x1) / 2, y, y + 1, (z0 + z1) / 2, 3.6, trim), s.ball((x0 + x1) / 2, y + 2, (z0 + z1) / 2, 3.6, dome), s.box((x0 + x1) // 2, y + 6, (z0 + z1) // 2, (x0 + x1) // 2, y + 7, (z0 + z1) // 2, "gold_block")
    else: s.walls(x0 + q, y + 1, z0 + q, x1 - q, y + 1, z1 - q, trim)
    dx, dz = {"n": (0, -1), "s": (0, 1), "w": (-1, 0), "e": (1, 0)}[door]
    cx, cz = ((x0 + x1) // 2, z0 if door == "n" else z1) if dz else (x0 if door == "w" else x1, (z0 + z1) // 2)
    for u in (0, 1):
        px, pz = (cx + u, cz) if dz else (cx, cz + u)
        s.box(px, 2, pz, px, 4, pz, "air")
    for u in range(-2, 4):
        for d in (1, 2): s.set(cx + (u if dz else dx * d), 6 - d, cz + (u if dx else dz * d), f"{awning}_wool" if u % 2 else "white_wool")


@site
def malba():
    """The desert city: flat-roofed houses round an oasis, a sun temple with a golden dome, wind towers, a covered bazaar and camel pens."""
    s = Site("malba", "Noonreach, the City of the Sun", 58, 60, 71, -6)
    ground(s, ("sand", "sand", "smooth_sandstone", "sand"), "sandstone", ("sandstone", "smooth_sandstone", "cut_sandstone"), 71)
    way = ("smooth_sandstone", "cut_sandstone", "smooth_sandstone", "terracotta")
    s.path([(26, 0), (-50, 0)], way, 3), s.path([(14, -50), (14, 50)], way, 2.4), s.path([(-34, -48), (-34, 48)], way, 2.2), s.path([(-34, -30), (14, -30)], way, 1.8), s.path([(-34, 32), (14, 32)], way, 1.8)
    # the oasis, with a mosaic walk round it
    for x in range(-28, 9):
        for z in range(-19, 20):
            d = math.hypot((x + 10) / 1.25, z)
            if d < 10: s.set(x, 1, z, "water"), s.set(x, 0, z, "water"), s.set(x, -1, z, ("sand", "clay")), s.box(x, 2, z, x, 7, z, "air")
            elif d < 11.4: s.set(x, 1, z, ("light_blue_glazed_terracotta", "cyan_terracotta", "smooth_quartz")[(x + z) % 3])
            elif d < 14.4: s.set(x, 1, z, "moss_block" if d < 13 else "grass_block")
    s.disc(-10, 1, 0, 3, "moss_block"), s.disc(-10, 0, 0, 3, "sandstone"), s.palm(-10, 0, 12, 1), s.palm(-11, 2, 8, 1)
    for i in range(12):
        a = i * TAU / 12 + .2
        s.palm(round(-10 + 16 * COS(a)), round(13 * SIN(a)), s.r.randint(7, 11), 1) if abs(SIN(a)) > .3 else None
    # the sun temple: a stepped base, columns, the golden dome with rays
    tx, tz = -46, 0
    for i in range(3): s.box(tx - 9 + i, 1 + i, -13 + i, tx + 8 - i, 1 + i, 13 - i, "cut_sandstone" if i % 2 else "smooth_sandstone")
    s.box(tx - 7, 4, -10, tx + 5, 15, 10, "air"), s.walls(tx - 7, 4, -10, tx + 5, 15, 10, ("smooth_sandstone", "sandstone")), s.box(tx - 8, 16, -11, tx + 6, 17, 11, "chiseled_sandstone")
    for z in range(-10, 11, 4): s.box(tx + 6, 4, z, tx + 6, 15, z, "quartz_pillar"), s.box(tx + 5, 8, z + 1, tx + 5, 12, z + 2, "orange_stained_glass") if z < 10 else None
    s.box(tx + 5, 4, -2, tx + 6, 10, 2, "air"), s.box(tx - 6, 3, -9, tx + 4, 3, 9, ("orange_terracotta", "yellow_terracotta")), s.cyl(tx - 1, 17, 19, 0, 8, "smooth_quartz"), s.ball(tx - 1, 20, 0, 7.6, "gold_block", 6.4), s.box(tx - 1, 28, 0, tx - 1, 34, 0, "gold_block")
    for i in range(16): s.line((tx - 1, 33, 0), (tx - 1, 33 + 5 * SIN(i * TAU / 16), 5 * COS(i * TAU / 16)), "gold_block" if i % 2 else "shroomlight")
    s.box(tx - 5, 4, -1, tx - 4, 5, 1, "gold_block"), s.set(tx - 4, 6, 0, "shroomlight"), s.box(tx - 1, 17, -1, tx - 1, 18, 1, "chain"), s.disc(tx - 1, 16, 0, 2, "shroomlight")
    for z in (-1, 0, 1, -2, 2):
        for i in range(3): s.set(tx + 9 - i, 1 + i, z, "smooth_sandstone_stairs[facing=west]"), s.box(tx + 9 - i, 2 + i, z, tx + 9 - i, 6 + i, z, "air")
    # houses with terraces and domes
    rows = [(-28, -48, 11, 10, 3, "s", None), (-13, -48, 10, 11, 2, "s", "light_blue_terracotta"), (1, -47, 9, 11, 3, "w", None), (18, -48, 9, 11, 2, "w", "orange_terracotta"), (-28, 37, 11, 10, 2, "n", "cyan_terracotta"), (-13, 37, 10, 11, 3, "n", None),
            (1, 36, 9, 11, 2, "w", "light_blue_terracotta"), (18, 37, 9, 11, 3, "w", None), (-52, -46, 12, 11, 2, "e", None), (-52, -30, 12, 11, 3, "e", "orange_terracotta"), (-52, 18, 12, 11, 2, "e", "cyan_terracotta"), (-52, 34, 12, 11, 3, "e", None), (18, -31, 8, 10, 2, "w", None), (18, 21, 8, 10, 2, "w", None)]
    walls = (("smooth_sandstone", "sandstone"), ("white_terracotta", "smooth_sandstone"), ("orange_terracotta", "terracotta"), ("mud_bricks", "packed_mud"))
    for i, (x, z, w, d, f, door, dome) in enumerate(rows): flat_house(s, x, z, x + w, z + d, f, walls[i % 4], ("cut_sandstone", "acacia_planks", "smooth_sandstone")[i % 3], door, ("red", "cyan", "orange", "purple", "lime")[i % 5], dome)
    # the bazaar along the north street, under strips of cloth
    for i, x in enumerate(range(-29, 11, 8)):
        stall(s, x, -26, 1, ("red", "orange", "cyan", "purple", "yellow")[i % 5], (("melon", "honeycomb_block", "cake"), ("gold_block", "lapis_block", "copper_block"), ("red_wool", "orange_wool", "cyan_wool"), ("decorated_pot", "amethyst_block", "barrel"))[i % 4])
        c = ("red", "yellow", "cyan", "orange", "purple")[i % 5]
        for q in range(4):
            for z in range(-34, -25): s.set(x + q, 9 - round(1.5 * SIN((z + 34) / 8 * math.pi)), z, f"{c}_wool") if s.get(x + q, 9, z) in ("air", "") else None
        for z in (-34, -26): s.box(x, 2, z, x, 9, z, "stripped_acacia_log") if s.get(x, 5, z) in ("air", "") else None
    # wind towers: tall, open at the top, sails turning over them
    for x, z in ((6, 26), (-40, 12 - 24)):
        s.box(x - 2, 1, z - 2, x + 2, 24, z + 2, ("smooth_sandstone", "sandstone")), s.box(x - 1, 2, z - 1, x + 1, 23, z + 1, "air"), s.walls(x - 3, 25, z - 3, x + 3, 25, z + 3, "cut_sandstone"), s.box(x - 2, 25, z - 2, x + 2, 25, z + 2, "cut_sandstone")
        for y in range(17, 23): s.box(x - 2, y, z, x + 2, y, z, "air"), s.box(x, y, z - 2, x, y, z + 2, "air")
        s.box(x - 1, 2, z - 2, x + 1, 4, z - 2, "air") if z > 0 else s.box(x + 2, 2, z - 1, x + 2, 4, z + 1, "air")
        for y in range(6, 16, 4): s.box(x - 3, y, z, x + 3, y, z, "stripped_acacia_log[axis=x]")
        s.box(x, 26, z, x, 31, z, "stripped_acacia_log")
        for a in range(4): s.line((x, 30, z), (x + round(6 * COS(a * TAU / 4 + .5)), 30 + round(6 * SIN(a * TAU / 4 + .5)), z), "white_wool")
    for x, z in ((-24, 24), (-3, 24)): pen(s, x - 5, z - 3, x + 5, z + 4, 1, "acacia_fence"), s.box(x - 4, 1, z - 2, x + 4, 1, z + 3, "sand")
    track(s, *TRACKS["malba"], roof=("orange_terracotta", "stripped_acacia_log", "smooth_sandstone"))
    depot(s, "z", 48, -1, 11, ("smooth_sandstone", "white_terracotta"), "stripped_acacia_log", "acacia_stairs", "acacia_planks", ("smooth_sandstone_stairs", "smooth_sandstone"), clock=True)
    lamps(s, [(16, -6), (16, 6), (-31, -6), (-31, 6), (16, -20), (16, 20), (11, 34), (-31, 34), (11, -36), (-31, -36)], 4, "acacia_fence", "cut_sandstone")
    s.grove(12, lambda x, z: s.palm(x, z, s.r.randint(7, 11), 1), 8, [(-10, 0, 20), (tx, 0, 18), (44, 0, 30)], on=("sand",))
    for x, z in s.grove(26, lambda x, z: None, 4, [(-10, 0, 17), (44, 0, 30)], on=("sand",)): s.set(x, 2, z, "cactus") if all(s.get(x + a, 2, z + b) in ("air", "") for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))) else None
    s.place("malba_oasis", 4, 2, 0, 14), s.place("malba_station", 42, 3, 0, 12)
    s.person("malba_sand_sailor", 12, 2, 4, 90), s.person("malba_sun_priest", tx + 11, 2, -4, -90), s.person("job_board_clerk#6", 12, 2, -4, 90)
    return s


# ------------------------------------------------------------------------------------------------------------------ Clover

@site
def clover():
    """The meadow town: a square shaped like a four-leaf clover, a round meeting hall under a leaf-green roof, dairies, beehives and a brook."""
    s = Site("clover", "Greenhollow, the Meeting Town", 56, 54, 72, -6)
    ground(s, ("grass_block", "grass_block", "moss_block"), seed=72)
    way = ("cobblestone", "mossy_cobblestone", "stone_bricks", "andesite", "gravel")
    s.path([(26, 0), (0, 0)], way, 2.8), s.path([(-8, 0), (-50, 0)], way, 2.2), s.path([(-4, -12), (-4, -50)], way, 2), s.path([(-4, 12), (-4, 50)], way, 2), s.path([(18, -44), (18, 44)], way, 2), s.path([(-36, -40), (-36, 40)], way, 1.8), s.path([(-36, 40), (18, 40)], way, 1.8), s.path([(-36, -40), (18, -40)], way, 1.8)
    # the four leaves
    for a in range(4):
        cx, cz = -4 + 9 * COS(a * TAU / 4 + TAU / 8), 9 * SIN(a * TAU / 4 + TAU / 8)
        s.disc(cx, 1, cz, 8, "polished_andesite"), s.disc(cx, 1, cz, 7, ("lime_terracotta", "green_terracotta", "moss_block")), s.disc(cx, 1, cz, 3, "polished_andesite"), s.disc(cx, 1, cz, 2.2, "water"), s.set(cx, 1, cz, "sea_lantern"), s.set(cx, 2, cz, "lily_pad") if False else None
        for i in range(10):
            b = i * TAU / 10
            s.set(cx + 5 * COS(b), 2, cz + 5 * SIN(b), ("azalea", "flowering_azalea")[i % 2]) if i % 5 else None
    s.disc(-4, 1, 0, 4, "smooth_quartz"), s.disc(-4, 1, 0, 3, "emerald_block"), s.disc(-4, 1, 0, 2, "smooth_quartz")
    # the meeting hall, a great round house
    hx, hz = -20, -26
    s.cyl(hx, 1, 2, hz, 13, COB := ("stone_bricks", "mossy_stone_bricks", "polished_andesite")), s.tube(hx, 3, 12, hz, 12, ("white_terracotta", "birch_planks", "white_terracotta"), 1.4), s.cyl(hx, 3, 12, hz, 10.4, "air"), s.disc(hx, 2, hz, 10.4, "birch_planks")
    for i in range(16):
        a = i * TAU / 16
        s.box(hx + 12 * COS(a), 3, hz + 12 * SIN(a), hx + 12 * COS(a), 13, hz + 12 * SIN(a), "dark_oak_log")
        for w in (.17, .23): [s.box(hx + r * COS(a + w), 5, hz + r * SIN(a + w), hx + r * COS(a + w), 9, hz + r * SIN(a + w), "lime_stained_glass" if i % 2 else "yellow_stained_glass") for r in (10.8, 11.4, 12)]
    for i in range(13): s.tube(hx, 13 + i, 13 + i, hz, 14 - i, ("oxidized_cut_copper", "oxidized_copper", "weathered_cut_copper") if i % 4 else "dark_oak_planks", 2)
    s.cyl(hx, 26, 31, hz, 2, "dark_oak_planks"), s.cone(hx, 32, hz, 3, 6, "oxidized_cut_copper"), s.box(hx, 38, hz, hx, 41, hz, "gold_block")
    for a in range(4): s.ball(hx + 2.4 * COS(a * TAU / 4), 41, hz + 2.4 * SIN(a * TAU / 4), 1.3, "emerald_block")
    for q in range(-2, 3): s.box(hx + q, 3, hz + 9, hx + q, 7 - abs(q) // 2, hz + 13, "air"), s.set(hx + q, 2, hz + 13, "stone_brick_stairs[facing=north]"), s.box(hx + q, 3, hz + 13, hx + q, 8, hz + 15, "air")
    s.disc(hx, 3, hz, 4.2, "dark_oak_slab[type=top]", 2.8), s.set(hx, 3, hz, "campfire[lit=true]"), [s.set(hx + 6.4 * COS(i * TAU / 9), 3, hz + 6.4 * SIN(i * TAU / 9), "birch_stairs") for i in range(9)], s.path([(hx, hz + 15), (hx, 0)], way, 2)
    s.box(hx, 14, hz, hx, 24, hz, "chain"), s.disc(hx, 13, hz, 2.6, "gold_block", 1.6), s.disc(hx, 13, hz, 1.4, "shroomlight")
    looks = (("white_terracotta", "dark_oak_log", "oxidized_cut_copper", "oxidized_cut_copper", "spruce", "spruce_planks"), ("birch_planks", "stripped_oak_log", "dark_prismarine", "dark_prismarine", "dark_oak", "dark_oak_planks"), ("lime_terracotta", "oak_log", "spruce", "spruce_planks", "birch", "birch_planks"), ("white_terracotta", "spruce_log", "mossy_cobblestone", "mossy_cobblestone", "spruce", "spruce_planks"))
    houses(s, [(1, -30, 11, 9, 2, "e", "x"), (3, -51, 11, 9, 3, "s", "x"), (1, 24, 11, 9, 3, "e", "x"), (3, 43, 11, 9, 2, "n", "x"), (-20, 43, 11, 9, 3, "n", "x"), (-20, 26, 11, 9, 2, "s", "x"), (-51, -14, 10, 10, 2, "e", "z"), (-51, 6, 10, 10, 3, "e", "z"), (22, -46, 9, 11, 2, "w", "z"), (22, -30, 6, 11, 2, "w", "z"), (22, 20, 6, 11, 2, "w", "z"), (22, 35, 9, 11, 3, "w", "z"), (-32, 9, 10, 10, 2, "n", "x")], looks)
    field(s, -53, 24, -40, 38, 1), pen(s, -53, -38, -40, -22, 1, "oak_fence")
    for i, (x, z) in enumerate(((-52, 44), (-47, 47), (-42, 44), (-46, 41))): s.box(x, 2, z, x, 3, z, "oak_fence"), s.set(x, 4, z, "bee_nest[facing=east,honey_level=5]"), s.set(x, 5, z, "oak_slab")
    for i in range(3): s.cyl(-48 + i * 5, 2, 4, -48, 2, "hay_block"), s.cone(-48 + i * 5, 5, -48, 2.4, 3, "hay_block")
    stall(s, 8, -11, 1, "lime", ("honey_block", "honeycomb_block", "cake")), stall(s, 8, 8, 1, "green", ("melon", "moss_block", "pumpkin")), well(s, -30, -6, 1, ("dark_prismarine_stairs", "dark_prismarine")), cart(s, 10, -17, 1), cart(s, -28, 36, 1, ("melon", "pumpkin", "hay_block"))
    for a, b in (((-4, 9, -13), (13, 9, -2)), ((-4, 9, 13), (13, 9, 2)), ((-4, 9, -13), (-21, 9, -2)), ((-4, 9, 13), (-21, 9, 2))):
        for p in (a, b): s.box(p[0], 2, p[2], p[0], 9, p[2], "stripped_birch_log")
        bunting(s, (a[0], a[2]), (b[0], b[2]), 9, ("lime", "white", "green"), 2)
    track(s, *TRACKS["clover"], roof=("oxidized_cut_copper", "stripped_birch_log", "white_terracotta"))
    depot(s, "z", 48, -1, 11, "white_terracotta", "dark_oak_log", "oxidized_cut_copper_stairs", "oxidized_cut_copper", ("birch_stairs", "birch_planks"))
    lamps(s, [(21, -5), (21, 5), (15, -36), (15, 36), (-33, -4), (-33, 4), (-1, -36), (-1, 36), (-39, -18), (-39, 18), (-7, -46), (-7, 46)], 4, "birch_fence", "mossy_stone_bricks")
    s.grove(26, lambda x, z: s.bigtree(x, z, s.r.choice(("oak", "birch")), s.r.randint(8, 12), 5, 1), 8, [(-4, 0, 21), (hx, hz, 18), (42, 0, 24)], on=("grass_block", "moss_block"))
    s.garden(("oxeye_daisy", "lily_of_the_valley", "azure_bluet", "dandelion"), 1)
    s.place("clover_square", -4, 2, 6, 14), s.place("clover_station", 42, 3, 0, 12)
    s.person("clover_hall_steward", hx + 4, 2, hz + 18, 0), s.person("clover_beekeeper", -38, 2, 42, 180), s.person("job_board_clerk#7", 5, 2, 0, 90)
    return s


# ------------------------------------------------------------------------------------------------------------------ Margaret

@site
def margaret():
    """The town of canals and arches: a great stone serpent coiled round the fountain, blue roofs, an aqueduct and stepped gardens."""
    s = Site("margaret", "Serpent Canals, the Water Town", 58, 58, 73, -6)
    ground(s, ("grass_block",), seed=73)
    way = ("calcite", "polished_diorite", "smooth_quartz", "polished_diorite")
    WATER = [(x, 0) for x in (-30, 26)]
    for x0 in (-30, 26):                                                # two canals with walks on both sides
        for z in range(-58, 38):
            for d in range(-7, 8):
                x = x0 + d
                if (x, z) not in s.ground: continue
                if abs(d) <= 3: s.set(x, 1, z, "air"), s.box(x, -1, z, x, 0, z, "water"), s.set(x, -2, z, ("light_blue_terracotta", "prismarine")), s.ground.update({(x, z): 0})
                elif abs(d) == 4: s.set(x, 1, z, "smooth_quartz"), s.set(x, 2, z, "diorite_wall") if z % 6 else (s.set(x, 2, z, "smooth_quartz"), s.set(x, 3, z, "lantern"))
                else: s.set(x, 1, z, way)
        for z in (-58, 37): s.box(x0 - 4, -2, z, x0 + 4, 4, z, ("stone_bricks", "polished_diorite")), s.box(x0 - 2, 0, z, x0 + 2, 2, z, "iron_bars")
    s.path([(-52, 0), (52, 0)], way, 3), s.path([(-52, -36), (52, -36)], way, 2.2), s.path([(-52, 26), (52, 26)], way, 2.2), s.path([(0, 26), (0, -54)], way, 2.6)
    for x0 in (-30, 26):                                                # bridges
        for z0, w in ((0, 3), (-36, 2), (26, 2)):
            for d in range(-7, 8):
                y = 1 + round(2.4 * COS(d / 7 * math.pi / 2))
                for q in range(-w, w + 1): s.set(x0 + d, y, z0 + q, "polished_diorite" if abs(q) < w else "smooth_quartz"), s.box(x0 + d, y + 1, z0 + q, x0 + d, y + 5, z0 + q, "air"), s.ground.update({(x0 + d, z0 + q): y})
                for q in (-w, w): s.set(x0 + d, y + 1, z0 + q, "diorite_wall") if abs(d) < 6 else None
        s.boat(x0, -18, 0, ("light_blue", "white")[x0 > 0], .7) if False else None
        for z in (-20, 14): s.box(x0 - 1, 1, z, x0 + 1, 1, z + 5, "spruce_slab[type=bottom]"), s.box(x0, 1, z + 1, x0, 1, z + 4, "light_blue_wool"), s.box(x0, 1, z - 1, x0, 3, z - 1, "gold_block")
    # the serpent, three coils round a pillar in a round basin, head raised over the square
    cx, cz = -2, 0
    s.disc(cx, 1, cz, 19, way), s.disc(cx, 1, cz, 19, "light_blue_terracotta", 17.6), s.tube(cx, 1, 2, cz, 13, "smooth_quartz", 1.3), s.cyl(cx, -1, 0, cz, 12, "prismarine"), s.cyl(cx, 1, 1, cz, 11.7, "water"), s.cyl(cx, 0, 20, cz, 2.4, ("quartz_bricks", "smooth_quartz")), s.cyl(cx, 21, 21, cz, 3.4, "smooth_quartz")
    pts = [(cx + (9.5 - 4.6 * t) * COS(t * TAU * 2.6), 2 + 19 * t, cz + (9.5 - 4.6 * t) * SIN(t * TAU * 2.6)) for t in [i / 60 for i in range(61)]]
    s.curve([(cx - 6, 2, cz + 9), (cx + 3, 2, cz + 10)] + pts, ("prismarine_bricks", "dark_prismarine", "prismarine_bricks", "prismarine"), 1.2, 2, None, .4)
    ex, ey, ez = pts[-1]
    s.curve([(ex, ey, ez), (cx - 2, 26, cz + 3), (cx, 29, cz + 7), (cx, 28, cz + 11)], ("prismarine_bricks", "dark_prismarine", "prismarine"), 2, 2.3), s.ball(cx, 28, cz + 12, 3, ("dark_prismarine", "prismarine_bricks")), s.box(cx - 2, 26, cz + 14, cx + 2, 26, cz + 16, "prismarine_bricks"), s.box(cx - 2, 28, cz + 13, cx + 2, 29, cz + 16, "dark_prismarine")
    for q in (-1, 1): s.set(cx + q * 3, 30, cz + 13, "sea_lantern"), s.set(cx + q * 2, 30, cz + 14, "gold_block"), s.box(cx + q, 27, cz + 16, cx + q, 27, cz + 16, "smooth_quartz"), s.curve([(cx + q * 2, 30, cz + 11), (cx + q * 4, 33, cz + 8)], "gold_block", .7)
    s.box(cx, 27, cz + 16, cx, 27, cz + 19, "red_wool")
    # the aqueduct along the north edge
    for x in range(-56, 57):
        u = (x + 56) % 14 - 7
        if (x, -50) not in s.ground: continue
        rise = 14 - round((max(0, abs(u) - 1) ** 1.8) * .4)
        for z in range(-52, -47):
            for y in range(1, 19):
                if abs(u) >= 6 or y > rise + 1: s.set(x, y, z, ("stone_bricks", "polished_diorite", "calcite", "stone_bricks")) if not (abs(x) < 4 and y < 9) else None
        s.box(x, 18, -51, x, 18, -49, "water"), [s.set(x, 19, z, "stone_brick_slab") for z in (-52, -48)]
    s.box(-30, 1, -47, -29, 17, -47, "water"), s.box(26, 1, -47, 27, 17, -47, "water")
    looks = (("white_terracotta", "stripped_birch_log", "dark_prismarine", "dark_prismarine", "smooth_quartz", "smooth_quartz"), ("light_blue_terracotta", "stripped_oak_log", "warped", "warped_planks", "birch", "birch_planks"), ("calcite", "stripped_birch_log", "deepslate_tile", "deepslate_tiles", "smooth_quartz", "smooth_quartz"), ("cyan_terracotta", "stripped_birch_log", "dark_prismarine", "dark_prismarine", "birch", "birch_planks"))
    houses(s, [(-52, -32, 11, 11, 3, "s", "x"), (-52, -16, 11, 11, 2, "s", "x"), (-52, 6, 11, 12, 3, "n", "x"), (-52, 30, 11, 9, 2, "n", "x"), (37, -32, 12, 11, 2, "s", "x"), (37, -16, 12, 11, 3, "s", "x"), (37, 6, 12, 12, 2, "n", "x"), (37, 30, 11, 7, 3, "n", "x"),
               (-20, -32, 9, 9, 3, "n", "x"), (6, -32, 9, 9, 2, "n", "x"), (-20, 13, 0 + 7, 9, 2, "s", "x"), (9, 13, 7, 9, 3, "s", "x")], looks)
    for q in (-1, 1):                                                   # stepped gardens beside the north street
        for i in range(4): s.box(q * 9 - 4 + i, 1 + i, -45 + 0, q * 9 + 4 - i, 1 + i, -40, "calcite"), [s.set(x, 2 + i, z, ("flowering_azalea", "azalea", "blue_orchid", "cornflower")[(x + z) % 2]) for x in (q * 9 - 4 + i, q * 9 + 4 - i) for z in range(-45, -39, 2)]
        s.box(q * 9, 5, -44, q * 9, 5, -41, "moss_block")
    for i, x in enumerate((-18, 11)): stall(s, x, 5, 1, ("light_blue", "blue")[i], ("azalea", "tube_coral_block", "barrel"))
    track(s, *TRACKS["margaret"], roof=("dark_prismarine", "stripped_birch_log", "smooth_quartz"))
    depot(s, "x", 48, -1, 13, "white_terracotta", "stripped_birch_log", "dark_prismarine_stairs", "dark_prismarine", ("smooth_quartz_stairs", "smooth_quartz"))
    lamps(s, [(-18, -5), (15, -5), (-3, 24), (4, -22), (-4, -28), (18, 23), (-20, 23), (-40, 23), (36, 23), (-40, -4), (35, -4)], 4, "birch_fence", "smooth_quartz")
    s.grove(20, lambda x, z: s.bigtree(x, z, s.r.choice(("birch", "cherry", "birch")), s.r.randint(8, 12), 5, .9), 8, [(cx, cz, 21), (0, 42, 26)], on=("grass_block",)), s.garden(("cornflower", "blue_orchid", "white_tulip"), .8)
    s.place("margaret_fountain", -2, 2, 16, 14), s.place("margaret_station", 0, 3, 42, 12)
    s.person("margaret_gondolier", -21, 2, 3, -90), s.person("margaret_stonecarver", 4, 2, 17, 180), s.person("job_board_clerk#8", -9, 2, 16, 180)
    return s


# ------------------------------------------------------------------------------------------------------------------ Freesia

@site
def freesia():
    """The perfume town: striped flower fields, glass houses, copper stills under a giant freesia, and drying lofts hung with petals."""
    s = Site("freesia", "Scentwater, the Perfume Town", 56, 54, 74, -6)
    ground(s, ("grass_block",), seed=74)
    way = ("polished_granite", "smooth_sandstone", "brick_slab[type=double]", "smooth_sandstone")
    s.path([(0, 26), (0, -50)], way, 2.6), s.path([(-50, 0), (50, 0)], way, 2.4), s.path([(-50, 25), (50, 25)], way, 2), s.path([(-50, -28), (50, -28)], way, 2)
    s.disc(0, 1, 0, 14, way), s.disc(0, 1, 0, 14, "pink_terracotta", 12.8), s.disc(0, 1, 0, 9, "yellow_terracotta", 8)
    # the giant freesia: a bent stem of blossoms, the smallest at the tip
    s.disc(0, 1, 0, 5, "moss_block"), s.disc(0, 2, 0, 5.6, "smooth_quartz", 4.6), s.disc(0, 2, 0, 4.5, "moss_block")
    stem = [(0, 2, 0), (-1, 12, 0), (1, 21, 0), (8, 26, 1), (17, 25, 2)]
    s.curve(stem, ("lime_terracotta", "green_terracotta", "lime_wool"), 1.5, .6)
    for i, (x, y, z, r, c) in enumerate(((0, 19, 0, 4.4, "magenta"), (3, 24, 0, 4, "pink"), (8, 28, 1, 3.4, "pink"), (12.5, 28, 1, 2.8, "yellow"), (16, 27, 2, 2, "white"))):
        for k in range(6):                                              # six petals opening upward round a lit heart
            a = k * TAU / 6 + i * .4
            s.curve([(x, y, z), (x + r * .6 * COS(a), y + r * .7, z + r * .6 * SIN(a)), (x + r * 1.15 * COS(a), y + r * 1.3, z + r * 1.15 * SIN(a))], (f"{c}_wool", f"{c}_wool", f"{c}_concrete"), r * .38, r * .22)
        s.ball(x, y + r * .5, z, max(1, r * .28), "shroomlight")
    for q in (-1, 1): s.curve([(0, 2, 0), (q * 5, 10, q * 2), (q * 9, 8, q * 4)], ("lime_terracotta", "lime_wool", "green_terracotta"), 1.6, .4)
    # glass houses
    for x0, z0 in ((-48, -48), (-26, -48), (10, -48), (32, -48)):
        x1, z1 = x0 + 15, z0 + 16
        s.box(x0, 1, z0, x1, 1, z1, "smooth_sandstone"), s.walls(x0, 2, z0, x1, 2, z1, "bricks"), s.walls(x0, 3, z0, x1, 6, z1, "glass"), s.box(x0 + 1, 2, z0 + 1, x1 - 1, 11, z1 - 1, "air")
        for x in (x0, x0 + 5, x0 + 10, x1):
            for z in (z0, z1): s.box(x, 2, z, x, 7, z, "stripped_birch_log")
        for i in range(9):
            for x in range(x0, x1 + 1): [s.set(x, 7 + i, z, "stripped_birch_log[axis=x]" if x in (x0, x1) or i == 8 else "glass") for z in (z0 + i, z1 - i)]
            for x in (x0, x1): s.box(x, 7 + i, z0 + i, x, 7 + i, z1 - i, "glass") if i < 8 else None
        for x in range(x0 + 2, x1 - 1):
            if (x - x0) % 4 == 0: continue
            for z in range(z0 + 2, z1 - 1): s.set(x, 1, z, "podzol"), s.set(x, 2, z, ("pink_tulip", "allium", "orange_tulip", "blue_orchid", "lily_of_the_valley")[(x - x0) // 4 % 5])
        mx = (x0 + x1) // 2
        s.box(mx, 2, z1, mx + 1, 4, z1, "air"), s.path([(mx, z1 + 1), (mx, -28)], way, 1.2)
    # the still house: copper pots and curling pipes under a roof on posts
    s.box(-32, 1, 6, -16, 1, 20, "polished_granite"), [s.box(x, 2, z, x, 8, z, "stripped_birch_log") for x in (-32, -24, -16) for z in (6, 20)], s.pitched(-32, 6, -16, 20, 9, "brick_stairs", "bricks", ("birch_stairs", "birch_planks"), "x", 1, "white_terracotta")
    for x, c in ((-29, "copper_block"), (-23, "exposed_copper"), (-19, "copper_block")): s.cyl(x, 2, 2, 13, 2, "bricks"), s.set(x, 2, 11, "campfire[lit=true]"), s.ball(x, 5, 13, 2.3, c), s.box(x, 7, 13, x, 8, 13, c), s.curve([(x, 8, 13), (x + 2, 8, 15), (x + 2, 4, 17)], c, .5), s.set(x + 2, 2, 17, "water_cauldron[level=3]")
    # striped fields out to the edge
    row = ("pink_tulip", "allium", "dandelion", "cornflower", "red_tulip", "white_tulip", "orange_tulip")
    cells = [(x, z, (z + 60) // 2) for x, z in s.ground if (z + 60) % 2 == 0 and ((-54 < x < -34 or 30 < x < 54) and 4 < z < 22 or (-54 < x < -18 or 18 < x < 54) and -24 < z < -5)]
    looks = (("pink_terracotta", "stripped_birch_log", "brick", "bricks", "birch", "birch_planks"), ("white_terracotta", "stripped_cherry_log", "purpur", "purpur_block", "cherry", "cherry_planks"), ("yellow_terracotta", "stripped_birch_log", "mangrove", "mangrove_planks", "birch", "birch_planks"), ("magenta_terracotta", "stripped_oak_log", "dark_oak", "dark_oak_planks", "smooth_quartz", "smooth_quartz"))
    houses(s, [(-15, -25, 9, 9, 3, "e", "x"), (6, -25, 9, 9, 2, "w", "x"), (-14, 14, 9, 8, 2, "e", "x"), (6, 14, 9, 8, 3, "w", "x"), (19, 8, 9, 10, 2, "n", "x"), (-52, 28, 10, 9, 2, "n", "x"), (-37, 28, 10, 9, 3, "n", "x"), (27, 28, 10, 9, 3, "n", "x"), (42, 28, 10, 9, 2, "n", "x")], looks)
    beds(s, cells, row)
    for x, z in ((-46, -15), (44, -15), (44, 13)):                      # little windmills with petal sails in the fields
        s.cyl(x, 1, 12, z, 2.6, ("white_terracotta", "calcite")), s.cone(x, 13, z, 3.6, 5, "bricks"), s.box(x, 10, z + 3, x, 10, z + 4, "stripped_birch_log[axis=z]")
        for k in range(6): s.curve([(x, 10, z + 4), (x + 6 * COS(k * TAU / 6 + .3), 10 + 6 * SIN(k * TAU / 6 + .3), z + 4)], ("pink_wool", "white_wool", "magenta_wool")[k % 3], .5, 1.1)
    for a, b in (((-10, 9, 0), (-32, 7, 0)), ((10, 9, 0), (32, 7, 0))): [s.box(p[0], 2, p[2] + 3, p[0], p[1], p[2] + 3, "stripped_birch_log") for p in (a, b)], bunting(s, (a[0], 3), (b[0], 3), 8, ("pink", "yellow", "magenta"), 2)
    for i, (x, z) in enumerate(((-8, 5), (4, 5), (-8, -10), (4, -10))): stall(s, x, z, 1, ("pink", "magenta", "yellow", "purple")[i], (("honey_block", "pink_stained_glass", "azalea"), ("flowering_azalea", "yellow_stained_glass", "barrel"))[i % 2]) if abs(z) > 5 else None
    track(s, *TRACKS["freesia"], roof=("pink_terracotta", "stripped_birch_log", "white_terracotta"))
    depot(s, "x", 48, -1, 12, "white_terracotta", "stripped_cherry_log", "brick_stairs", "bricks", ("cherry_stairs", "cherry_planks"))
    lamps(s, [(-4, 24), (4, 24), (-18, -3), (18, -3), (-18, 3), (-36, -3), (36, -3), (4, -30), (-4, -30), (-30, 27), (24, 27), (52, 3), (-52, 3)], 4, "birch_fence", "smooth_quartz")
    s.grove(10, lambda x, z: s.bigtree(x, z, "cherry", s.r.randint(8, 11), 5, .9), 9, [(0, 0, 18), (0, 42, 26)], on=("grass_block",)), s.garden(("pink_tulip", "allium", "azure_bluet"), .8)
    s.place("freesia_square", 0, 2, 11, 14), s.place("freesia_station", 0, 3, 42, 12)
    s.person("freesia_perfumer", -14, 2, 11, 90), s.person("freesia_flower_picker", 17, 2, -14, 90), s.person("job_board_clerk#9", 10, 2, 5, 90)
    return s


# ------------------------------------------------------------------------------------------------------------------ Balsam

@site
def balsam():
    """The terrace village: baths and tea houses on green steps under a waterfall, rice pools, red gates and a rainbow-leaved cherry."""
    s = Site("balsam", "Teahill, the Terrace Village", 56, 62, 75, -6)
    ground(s, ("grass_block", "moss_block"), seed=75)
    way = ("polished_andesite", "stone_bricks", "andesite", "mossy_stone_bricks")
    # a hill in four steps, each step a street, going down again to the edge of town
    def step(x, z):
        e = x + 3 * SIN(z / 13)
        return 0 if e < 8 else 1 + int(min(3, (e - 8) // 9))

    def high(x, z): return min(1 + step(x, z) * 4, 1 + int(max(0, min(56 - x, 56 - abs(z)) - 1) * .9))
    for x, z in list(s.ground):
        k, y = step(x, z), high(x, z)
        if not k or y < 2: continue
        s.box(x, 2, z, x, y - 1, z, ("stone", "andesite", "mossy_cobblestone", "stone_bricks")), s.set(x, y, z, ("grass_block", "moss_block", "grass_block")), s.ground.update({(x, z): y})
        if step(x - 1, z) < k and y == 1 + k * 4: s.box(x, y - 3, z, x, y, z, ("mossy_stone_bricks", "stone_bricks", "mossy_cobblestone")), s.set(x, y + 1, z, "stone_brick_wall" if z % 5 else "chiseled_stone_bricks"), s.set(x, y + 2, z, "lantern") if z % 10 == 0 else None
    # the great stair up the middle, a gate on every landing
    x = -10
    y = 1
    while x < 53:
        up = max(s.g(x + 3, 0, y), y) if x < 38 else y
        if x >= 38 and s.g(x + 1, 0, 1) < y: y = s.g(x + 1, 0, 1)
        if up > y and y < 17: y += 1
        for q in range(-3, 4): s.box(x, 1, q, x, y, q, "stone_bricks"), s.set(x, y, q, "stone_brick_stairs[facing=east]" if up > y - 1 and s.get(x - 1, y, q).split("[")[0] in ("air", "") and abs(q) < 3 and y > 1 else ("polished_andesite", "stone_bricks")), s.box(x, y + 1, q, x, y + 8, q, "air"), s.ground.update({(x, q): y})
        x += 1
    # the fall from the top step into a pool, and the brook down to the rice
    for z in range(-40, -31):
        for x in range(5, 40):
            k = step(x, z)
            if not k: continue
            y = 1 + k * 4
            if abs(z + 36) <= 2: s.set(x, y, z, "water"), s.set(x, y - 1, z, "stone"), s.box(x, y + 1, z, x, y + 3, z, "air"), s.box(x - 1, y - 4, z, x - 1, y, z, "water") if step(x - 1, z) < k else None
            elif abs(z + 36) == 3: s.set(x, y, z, ("mossy_cobblestone", "stone", "andesite")), s.set(x, y + 1, z, "air")
    s.disc(0, 1, -36, 7, ("mossy_cobblestone", "stone")), s.cyl(0, 0, 1, -36, 6, "water"), s.disc(0, -1, -36, 6, ("clay", "gravel"))
    s.blob(41, 17, -36, 4, ("mossy_cobblestone", "stone", "andesite"), .8, .3, only=None)
    for i in range(3):                                                  # rice pools on the lowest ground
        z0 = 14 + i * 13
        s.box(-20, 1, z0, 2, 1, z0 + 10, "water"), s.box(-20, 0, z0, 2, 0, z0 + 10, "mud"), s.walls(-21, 1, z0 - 1, 3, 1, z0 + 11, "packed_mud"), s.walls(-21, 2, z0 - 1, 3, 2, z0 + 11, "mud_brick_slab"), [s.set(x, 2, z, "short_grass") or s.set(x, 1, z, "mud") for x in range(-19, 2, 2) for z in range(z0 + 1, z0 + 10, 2)]
    # tea houses and baths on the steps
    def at(x0, z0, x1, z1, *a, **k):
        y = max(s.g(x, z, 1) for x in (x0, x1) for z in (z0, z1))
        s.level(x0 - 3, z0 - 3, x1 + 3, z1 + 3, y, ("polished_andesite", "stone_bricks", "andesite"), ("stone", "stone_bricks")), inn(s, x0, z0, x1, z1, *a, y=y, **k)
        return y
    ys = [at(12, 12, 24, 24, 2, "w", block="dark_prismarine", stair="dark_prismarine_stairs"), at(12, -24, 24, -10, 2, "w"), at(32, 10, 43, 24, 3, "w", wall="light_gray_terracotta"), at(32, -26, 43, -10, 2, "w", block="dark_prismarine", stair="dark_prismarine_stairs"), at(14, 32, 25, 42, 1, "w", wall="brown_terracotta")]
    s.level(-22, -28, -8, -8, 1, way), inn(s, -21, -26, -9, -12, 2, "s", wall="brown_terracotta")
    spring(s, -16, -46, 5, 4), spring(s, 4, -48, 4, 3)
    # the rainbow cherry: one trunk, a crown in seven colours
    tx, tz = -14, 4 + 0
    s.disc(-6, 1, 0, 9, way), s.disc(-6, 1, 0, 9, "polished_blackstone", 8)
    bx, bz = -16, 0
    s.curve([(bx, 1, bz + 7), (bx - 1, 8, bz + 7), (bx + 2, 14, bz + 6), (bx, 18, bz + 6)], "cherry_wood", 2, 1.2), [s.curve([(bx, 10 + i, bz + 7), (bx + 8 * COS(i * 1.3), 16 + i % 3, bz + 6 + 8 * SIN(i * 1.3))], "cherry_wood", 1, .5) for i in range(6)]
    for i, c in enumerate(("red", "orange", "yellow", "lime", "light_blue", "blue", "purple")):
        a = i * TAU / 7
        s.blob(bx + 8 * COS(a), 18 + i % 2 * 2, bz + 6 + 8 * SIN(a), 4.4, (f"{c}_wool", f"{c}_wool", f"{c}_stained_glass", "cherry_leaves[persistent=true]"), .7, .35)
    s.blob(bx, 22, bz + 6, 5.5, ("cherry_leaves[persistent=true]", "pink_wool", "shroomlight"), .7, .3)
    gate(s, -10 + 2, 0, "z", 4, 8)
    for x in (12, 21, 30):
        y = s.g(x, 0, 1)
        for q in (-4, 4): s.box(x, y - 3, q, x, y + 7, q, "red_terracotta")
        s.box(x, y + 8, -6, x, y + 8, 6, "red_terracotta"), s.box(x, y + 9, -7, x, y + 9, 7, "polished_blackstone"), s.box(x, y + 6, -5, x, y + 6, 5, "red_terracotta"), s.set(x, y + 7, 0, "gold_block")
    s.path([(-26, 0), (-10, 0)], way, 2.6), s.path([(-25, -40), (-25, 46)], way, 1.8), s.path([(-25, -30), (-8, -30)], way, 1.5)
    stall(s, -23, -6, 1, "red", ("cake", "honey_block", "barrel")), stall(s, -4, -16, 1, "purple", ("azalea", "barrel", "cake")), cart(s, 6 - 1, 9, 1, ("hay_block", "barrel", "bamboo_block"))
    track(s, *TRACKS["balsam"], roof=("dark_prismarine", "stripped_dark_oak_log", "red_terracotta"))
    depot(s, "z", -48, 1, 10, "white_terracotta", "stripped_dark_oak_log", "dark_prismarine_stairs", "dark_prismarine", ("dark_oak_stairs", "dark_oak_planks"), clock=False)
    lamps(s, [(-27, -8), (-27, 8), (-27, -22), (-27, 22), (-23, -36), (-23, 40)], 3, "dark_oak_fence", "polished_andesite")
    keep = [(-16, 6, 13), (0, -36, 12), (-10, 28, 22), (-42, 0, 24), (18, 18, 13), (18, -17, 13), (38, 17, 13), (38, -18, 13), (20, 37, 12)] + [(q, 0, 6) for q in range(0, 56, 5)]
    s.grove(20, lambda x, z: s.bigtree(x, z, s.r.choice(("cherry", "azalea", "cherry")), s.r.randint(7, 10), 5, .9), 7, keep, on=("grass_block", "moss_block"))
    for x, z in s.grove(60, lambda x, z: None, 2, keep, r=1):
        h, y = s.r.randint(5, 9), s.g(x, z)
        s.box(x, y + 1, z, x, y + h, z, "bamboo[leaves=none,age=1]"), s.box(x, y + h + 1, z, x, y + h + 2, z, "bamboo[leaves=large,age=1]")
    s.garden(("azure_bluet", "pink_tulip", "lily_of_the_valley"), .7)
    s.place("balsam_square", -6, 2, 0, 12), s.place("balsam_station", -42, 3, 0, 12)
    s.person("balsam_tea_master", -7, 2, -7, 0), s.person("balsam_rice_farmer", -23, 2, 20, -90), s.person("job_board_clerk#10", -7, 2, 7, 180)
    return s


# ------------------------------------------------------------------------------------------------------------------ Oak

@site
def oak():
    """The town under the oaks: dark timber houses between giant trees, walks high in the branches, and the empty castle of a fallen guild."""
    s = Site("oak", "Timberkeep, the Town Under the Trees", 58, 66, 76, -6)
    ground(s, ("grass_block", "podzol", "grass_block", "moss_block"), seed=76)
    way = ("cobblestone", "gravel", "coarse_dirt", "mossy_cobblestone")
    s.path([(0, -26), (0, 20)], way, 2.8), s.path([(-50, 0), (50, 0)], way, 2.4), s.path([(-50, -24), (50, -24)], way, 2), s.path([(-30, 0), (-30, 44)], way, 1.8), s.path([(32, 0), (32, 44)], way, 1.8), s.disc(0, 1, 0, 12, ("cobblestone", "stone_bricks", "mossy_cobblestone")), s.disc(0, 1, 0, 12, "polished_deepslate", 11)
    # the castle: dark towers round a hall, a torn banner, ivy, a broken corner; its gate stands open
    K, T, R = ("deepslate_bricks", "deepslate_bricks", "cracked_deepslate_bricks", "polished_deepslate"), "polished_blackstone", ("purple_terracotta", "deepslate_tiles", "deepslate_tiles")
    s.box(-19, 1, 24, 21, 3, 52, "deepslate_bricks"), s.box(-17, 4, 26, 19, 20, 50, "air"), s.walls(-18, 4, 25, 20, 20, 51, K), s.box(-17, 3, 26, 19, 3, 50, ("polished_deepslate", "deepslate_tiles")), s.pitched(-18, 25, 20, 51, 21, "deepslate_tile_stairs", "deepslate_tiles", ("polished_blackstone_stairs", "polished_blackstone"), "z", 1, K, True)
    for z in range(29, 50, 6):
        for x in (-18, 20): s.box(x, 8, z, x, 15, z + 1, "purple_stained_glass")
    for x, z, r, h in ((-19, 24, 5, 34), (21, 24, 5, 30), (-19, 51, 4, 24), (21, 51, 5, 40)): s.tower(x, z, r, 1, h, K, T, R, 15, "purple_stained_glass", "dark_oak_planks", flare=1)
    for r0, b in ((6, T), (5, "purple_stained_glass"), (2.2, T), (1.2, "magenta_stained_glass")):        # a round window at the back, buttresses beside it
        for u in range(-7, 8):
            for v in range(-7, 8):
                if math.hypot(u, v) <= r0: s.set(1 + u, 15 + v, 51, b if r0 != 5 or u % 3 or v % 3 else T)
    for x in (-12, -8, 10, 14): s.box(x, 1, 52, x, 16, 53, T), s.box(x, 1, 54, x, 9, 54, T), s.set(x, 17, 52, "polished_blackstone_slab")
    s.tower(1, 45, 6, 20, 46, K, T, R, 20, "purple_stained_glass", "dark_oak_planks", flare=2)
    for q in range(-3, 4): s.box(1 + q, 4, 23, 1 + q, 11 - abs(q) // 2, 27, "air"), [s.set(1 + q, 3 - i, 23 - i, "polished_blackstone_brick_stairs[facing=south]") for i in range(3)], [s.box(1 + q, 4 - i, 23 - i, 1 + q, 9, 23 - i, "air") for i in range(3)]
    for q in (-5, 7): s.box(q, 1, 22, q + (0), 13, 22, "polished_blackstone"), s.set(q, 14, 22, "soul_lantern")
    s.box(-3, 13, 24, 5, 19, 24, "purple_wool"), s.box(0, 14, 23, 2, 18, 23, "black_wool"), s.box(-1, 16, 23, 3, 17, 23, "black_wool"), s.set(0, 17, 23, "soul_lantern") if False else None
    for i in range(12): s.box(-3 + i % 9, 13 - i % 4, 24, -3 + i % 9, 13, 24, "purple_wool")
    s.box(-15, 4, 38, -13, 5, 48, "dark_oak_planks"), s.box(0, 4, 47, 2, 6, 48, "polished_blackstone"), s.box(0, 7, 48, 2, 10, 48, "purple_wool"), s.box(0, 3, 27, 2, 3, 46, "purple_terracotta"), [s.box(x, 4, z, x, 19, z, T) for x in (-9, 11) for z in (31, 38, 45)], [s.set(x, 8, z + 1, "soul_lantern") or s.set(x, 7, z + 1, T) for x in (-9, 11) for z in (31, 38, 45)]
    for i in range(70):                                                 # moss and ivy down the walls
        x, z = s.r.choice(((s.r.randint(-18, 20), 24), (-19, s.r.randint(28, 48)), (21, s.r.randint(28, 48))))
        h = s.r.randint(5, 20)
        for y in range(h, max(3, h - s.r.randint(3, 9)), -1): s.set(x, y, z, "oak_leaves[persistent=true]") if s.get(x, y, z) in ("air", "") else None
    # giant oaks, joined by walks in the branches
    big = [(-42, 14, 26), (-14, -14, 22), (17, -13, 24), (44, 16, 27), (-46, -12, 22), (46, -11, 22)]
    for x, z, h in big: s.bigtree(x, z, "oak", h, 9, 2.6, 1)
    y = 13
    for x, z, h in big: s.disc(x, y, z, 5, "dark_oak_planks", 2), [s.set(x + 5 * COS(i * TAU / 16), y + 1, z + 5 * SIN(i * TAU / 16), "dark_oak_fence") for i in range(16)], s.box(x - 4, y + 1, z, x + 4, y + 3, z, "air") if False else None, s.set(x + 3, y + 1, z + 3, "lantern")
    for a, b in ((4, 0), (0, 0), (4, 1), (1, 2), (2, 5), (5, 3)):
        if a == b: continue
        p, q = big[a], big[b]
        n = int(math.hypot(q[0] - p[0], q[1] - p[1]) * 2)
        wide = abs(q[0] - p[0]) > abs(q[1] - p[1])
        for i in range(n + 1):
            t = i / n
            x, z, h = p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t, y - round(2 * SIN(t * math.pi))
            if min(math.hypot(x - p[0], z - p[1]), math.hypot(x - q[0], z - q[1])) < 4: continue
            for d in (-1, 0, 1): s.set(x + (0 if wide else d), h, z + (d if wide else 0), "dark_oak_planks"), s.box(x + (0 if wide else d), h + 1, z + (d if wide else 0), x + (0 if wide else d), h + 3, z + (d if wide else 0), "air")
            for d in (-2, 2): s.set(x + (0 if wide else d), h + 1, z + (d if wide else 0), "dark_oak_fence"), s.set(x + (0 if wide else d), h, z + (d if wide else 0), "dark_oak_planks")
            if i % 14 == 7: s.set(x, h - 1, z, "lantern[hanging=true]")
    for x, z, h in (big[1], big[2]):                                    # ladders up two of the trunks
        s.box(x, 2, z + 4, x, y, z + 4, "dark_oak_log"), [s.set(x, yy, z + 5, "ladder[facing=south]") for yy in range(2, y + 1)], s.box(x, y + 1, z + 3, x, y + 3, z + 5, "air"), s.box(x - 1, y, z + 3, x + 1, y, z + 4, "dark_oak_planks")
    looks = (("spruce_planks", "dark_oak_log", "dark_oak", "dark_oak_planks", "spruce", "spruce_planks"), ("stripped_oak_wood", "dark_oak_log", "deepslate_tile", "deepslate_tiles", "dark_oak", "dark_oak_planks"), ("brown_terracotta", "oak_log", "spruce", "spruce_planks", "dark_oak", "dark_oak_planks"), ("white_terracotta", "dark_oak_log", "mossy_cobblestone", "mossy_cobblestone", "spruce", "spruce_planks"))
    houses(s, [(-34, -19, 10, 9, 2, "n", "x"), (28, -19, 10, 9, 3, "n", "x"), (-26, 5, 9, 9, 3, "w", "z"), (22, 5, 8, 9, 2, "e", "z"), (-43, 30, 10, 10, 2, "e", "z"), (-43, 44, 10, 9, 3, "e", "z"), (36, 30, 10, 10, 3, "w", "z"), (36, 44, 10, 9, 2, "w", "z")], looks)
    # the sawyers' yard: a great saw, log piles
    s.box(-55, 1, 20, -43, 1, 28, "coarse_dirt"), s.box(-54, 2, 22, -48, 2, 22, "stripped_oak_log[axis=x]"), s.box(-54, 2, 25, -48, 3, 26, "oak_log[axis=x]"), s.box(-53, 4, 25, -49, 4, 26, "oak_log[axis=x]"), s.disc(-51, 1, 22, .5, "iron_block"), s.set(-51, 3, 22, "stonecutter")
    # the square's old stump: a table for the whole town
    s.cyl(0, 2, 2, 0, 4, "stripped_oak_wood"), s.disc(0, 2, 0, 4.4, "oak_wood", 3.5), s.disc(0, 2, 0, 2.4, "oak_planks", 1.4), s.set(0, 3, 0, "lantern"), [s.set(6.6 * COS(i * TAU / 10), 2, 6.6 * SIN(i * TAU / 10), "oak_slab") for i in range(10) if i % 5]
    stall(s, -11, -21 + 0, 1, "brown", ("oak_log", "red_mushroom_block", "barrel")), stall(s, 8, 5, 1, "orange", ("honeycomb_block", "pumpkin", "barrel")), tent(s, 50, 34, 1, "brown", 3, 3)
    track(s, *TRACKS["oak"], roof=("dark_oak_planks", "stripped_oak_log", "moss_block"))
    depot(s, "x", -48, 1, 12, "spruce_planks", "dark_oak_log", "dark_oak_stairs", "dark_oak_planks", ("spruce_stairs", "spruce_planks"))
    lamps(s, [(-4, -22), (4, -22), (-20, -3), (20, -3), (-33, 22), (35, 22), (-33, 41), (35, 41), (-24, -22), (24, -22), (-4, 17), (6, 17)], 4)
    s.grove(20, lambda x, z: s.bigtree(x, z, s.r.choice(("oak", "dark_oak")), s.r.randint(9, 14), 6, 1.3), 8, [(0, 0, 16), (1, 38, 34), (0, -44, 30)], on=("grass_block", "podzol", "moss_block"))
    s.garden(("fern", "lily_of_the_valley", "oxeye_daisy"), .8)
    s.place("oak_square", 0, 2, 9, 12), s.place("oak_station", 0, 3, -42, 12), s.place("oak_castle", 1, 4, 33, 12)
    s.person("oak_lumberjack", -45, 2, 24, 90), s.person("oak_castle_watchman", 7, 2, 18, 180), s.person("job_board_clerk#11", 5, 2, 9, 180)
    return s
