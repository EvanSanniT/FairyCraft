"""The towns of the outer provinces, joined by the Fiore Railway (see railway.py): Crocus, Shirotsume, Hosenka, Acalypha and Onibus.

They stand on wild country, not in the sea: y 1 is the level the ground outside is brought to, people walk on y 2. The
track crosses each town from edge to edge along one side, with its bed at y 1, so the railway goes on from there. What each
town looks like follows the show (the flower capital round its lake palace, the snow town, the hot spring inns, the
merchants, the theatre); every build is original.
"""
import math

from kit import Site
from sites_towns import shed, stall

SITES = {}
COS, SIN, TAU = math.cos, math.sin, math.tau
PAVE = ("stone_bricks", "polished_andesite", "stone_bricks", "andesite", "cobblestone")
PALE = ("calcite", "smooth_sandstone", "calcite", "polished_diorite")
#: Where the middle of the track runs: axis it runs along, how far off the middle, and the side the platform is on (+1: higher).
TRACKS = {"crocus": ("x", -68, 1), "shirotsume": ("x", 47, -1), "hosenka": ("z", 47, -1), "acalypha": ("z", -51, 1), "onibus": ("x", 49, -1)}


def site(f):
    SITES[f.__name__] = f
    return f


def ground(s, top, under="dirt", rock=("stone", "andesite", "stone", "tuff"), seed=1):
    """Level ground at y 1 with round corners."""
    import numpy as np
    X, Z = s.XZ
    s.terrain(np.ones(X.shape), top=top, under=under, rock=rock, beach=(), seed=seed)
    far = np.hypot(np.maximum(np.abs(X) - s.hx + 16, 0), np.maximum(np.abs(Z) - s.hz + 16, 0)) > 16.5
    s.a[:, far] = 0
    for z, x in zip(*np.where(far)): s.ground.pop((int(x) - s.hx, int(z) - s.hz), None)


def track(s, axis, c, side, half=26, stone=("smooth_stone", "polished_andesite", "smooth_stone"), roof=None):
    """The railway from edge to edge of the town with its platform. roof: (block, trim) of a canopy over the platform."""
    h = s.hx if axis == "x" else s.hz

    def put(u, y, d, b):
        s.set(u, y, c + d * side, b) if axis == "x" else s.set(c + d * side, y, u, b)
    way = lambda d: {("x", 1): "south", ("x", -1): "north", ("z", 1): "east", ("z", -1): "west"}[axis, side * d]
    for u in range(-h, h + 1):
        for d in range(-3, 4):
            for y in range(2, 11): put(u, y, d, "air")
            if abs(d) < 3: put(u, 1, d, "dark_oak_planks" if u % 3 == 0 else ("gravel", "gravel", "andesite")), put(u, 0, d, "stone")
        for d in (-1, 1): put(u, 2, d, "light_gray_carpet")
    for u in range(-half, half + 1):
        for d in range(3, 10):
            put(u, 1, d, "stone_bricks"), put(u, 2, d, "yellow_terracotta" if d == 4 else "polished_andesite" if d in (3, 9) else stone)
            for y in range(3, 10): put(u, y, d, "air")
        put(u, 2, 10, f"stone_brick_stairs[facing={way(-1)}]")
    for d in range(3, 10):
        for q in (-1, 1): put(q * (half + 1), 2, d, "stone_brick_slab")
    for u in range(-half + 3, half, 9):                                # canopy posts with benches between them
        if roof and abs(u) > 3:
            for y in range(3, 8): put(u, y, 8, roof[1])
            put(u, 6, 7, "lantern[hanging=true]"), put(u, 7, 7, roof[1])
        if abs(u) > 6:
            for k in (3, 4, 5): put(u + k, 3, 8, f"spruce_stairs[facing={way(1)}]") if abs(u + k) < half else None
    if roof:
        for u in range(-half, half + 1):
            for d in range(4, 11): put(u, 8 + (1 if d in (6, 7, 8) else 0), d, roof[0] if (u // 3) % 2 or d in (4, 10) else roof[2])


def depot(s, axis, c, side, long, walls, post, stair, block, trim, floors=2, clock=True):
    """The station's house behind the platform, open from the platform to the town, with a clock over its door."""
    a, b = sorted((c + side * 12, c + side * 20))
    if axis == "x": s.cottage(-long, a, long, b, 2, floors, walls, post, stair, block, trim, door="ns", chimney=False, high=5, jetty=False)
    else: s.cottage(a, -long, b, long, 2, floors, walls, post, stair, block, trim, door="ew", axis="z", chimney=False, high=5, jetty=False)
    if not clock: return
    top = 4 + floors * 6
    for f in (a - 1, b + 1):
        for u in range(-3, 4):
            for v in range(-3, 4):
                r = math.hypot(u, v)
                if r > 3.4: continue
                k = "gold_block" if r > 2.6 else "black_concrete" if u == 0 and 0 <= v < 3 or v == 0 and 0 <= u < 2 else "smooth_quartz"
                s.set(u, top + v, f, k) if axis == "x" else s.set(f, top + v, u, k)


def beds(s, cells, flowers):
    """Rows of flowers: cells gives (x, z, row)."""
    for x, z, k in cells:
        if s.get(x, 1, z).split("[")[0] in ("grass_block", "moss_block", "podzol") and s.get(x, 2, z) in ("air", ""): s.set(x, 2, z, flowers[k % len(flowers)])


def bunting(s, p, q, y, colours, sag=1.6):
    """A string of little flags from p to q."""
    n = int(math.hypot(q[0] - p[0], q[1] - p[1]))
    for i in range(n + 1):
        x, z, h = p[0] + (q[0] - p[0]) * i / n, p[1] + (q[1] - p[1]) * i / n, y - sag * SIN(i / n * math.pi)
        s.set(x, h, z, f"{colours[i // 2 % len(colours)]}_wool")
        if i % 2: s.set(x, h - 1, z, f"{colours[i // 2 % len(colours)]}_wool")


def fountain(s, x, z, r, stone, top="sea_lantern", y=1):
    s.disc(x, y, z, r + 2, stone), s.disc(x, y + 1, z, r, stone, r - 1.1), s.disc(x, y, z, r - 1, "light_blue_concrete"), s.disc(x, y + 1, z, r - 1.1, "water")
    s.box(x, y + 1, z, x, y + 4, z, "quartz_pillar"), s.disc(x, y + 3, z, r * .45, "smooth_quartz_slab", .4), s.set(x, y + 5, z, top)


# ------------------------------------------------------------------------------------------------------------------ Crocus

@site
def crocus():
    """The flower capital: the palace on an island in a round lake, two bridges, ring streets of bright pointed houses, flowers everywhere."""
    s = Site("crocus", "Kingsbloom, the Flower Capital", 74, 74, 61, -6)
    ground(s, ("grass_block",), seed=61)
    L = (0, 6)                                                          # the middle of the lake
    far = lambda x, z: math.hypot(x - L[0], z - L[1])
    ang = lambda x, z: math.atan2(z - L[1], x - L[0])
    cells = sorted(p for p in s.ground if p[1] > -56)
    for x, z in cells:                                                  # streets: a promenade round the lake, a ring, eight spokes
        d, a = far(x, z), ang(x, z)
        off = abs((a / (TAU / 8) + .5) % 1 - .5) * TAU / 8 * d          # blocks from the nearest spoke
        if 28 < d <= 34.5:
            tile = int((a + math.pi) * 28 / TAU * 1.0)
            s.set(x, 1, z, "smooth_sandstone" if d > 33.4 or d < 29.2 else ("calcite", "light_gray_terracotta")[tile % 2] if abs(d - 31.3) < 1.3 else "polished_diorite")
        elif d > 34 and off < 2.7 and d < 70 or 48.6 < d < 52.4: s.set(x, 1, z, PALE if off > 1.9 and d > 34 and not 48.6 < d < 52.4 else ("polished_diorite", "calcite", "polished_andesite"))
        elif d <= 28:
            s.set(x, 1, z, "air" if d <= 27 else "smooth_quartz"), [s.set(x, y, z, "water") for y in (-3, -2, -1, 0)] if d <= 27 else None
            if d <= 27: s.set(x, -4, z, ("sand", "clay", "light_blue_terracotta")), s.ground.update({(x, z): 0})
            elif (int(a * 28) % 5) == 0: s.set(x, 2, z, "smooth_quartz"), s.set(x, 3, z, "lantern")
            else: s.set(x, 2, z, "diorite_wall")
    for i in range(8):                                                  # round mosaics where the spokes meet the ring
        a = i * TAU / 8
        mx, mz = L[0] + 50.5 * COS(a), L[1] + 50.5 * SIN(a)
        if (round(mx), round(mz)) not in s.ground or mz < -52: continue
        for r, b in ((5, "polished_diorite"), (4, ("pink", "yellow", "magenta", "light_blue")[i % 4] + "_terracotta"), (2.6, "smooth_quartz"), (1.4, "gold_block")): s.disc(mx, 1, mz, r, b)
    # the palace
    W, T, R = ("calcite", "smooth_quartz", "calcite"), "smooth_quartz", ("oxidized_cut_copper", "oxidized_copper", "oxidized_cut_copper", "weathered_cut_copper")
    s.cyl(L[0], -4, 1, L[1], 17, ("stone", "andesite", "stone_bricks")), s.disc(L[0], 1, L[1], 17, "grass_block"), s.disc(L[0], 1, L[1], 17, "smooth_quartz", 16)
    for x in range(-17, 18):
        for z in range(-11, 24):
            if far(x, z) <= 17: s.ground[x, z] = 1
    s.cyl(0, 1, 3, 6, 13.4, "smooth_quartz"), s.cyl(0, 4, 20, 6, 12, W), s.cyl(0, 4, 19, 6, 10.4, "air"), s.disc(0, 3, 6, 10.4, ("polished_diorite", "smooth_quartz"))
    s.disc(0, 12, 6, 10.4, "birch_planks", 6), s.disc(0, 20, 6, 13, T), s.tube(0, 21, 22, 6, 13, "quartz_bricks", 1.2)
    for i in range(24):
        a = i * TAU / 24
        for r in (12.4, 13):
            if i % 2 == 0: s.box(r * COS(a), 4, 6 + r * SIN(a), r * COS(a), 20, 6 + r * SIN(a), "quartz_pillar")
        if i % 2:
            for y0, y1 in ((6, 10), (14, 18)):
                for r in (10.6, 11.4, 12): s.box(r * COS(a), y0, 6 + r * SIN(a), r * COS(a), y1, 6 + r * SIN(a), "pink_stained_glass" if y0 == 6 else "yellow_stained_glass")
        if i % 2 == 0: s.set(13 * COS(a), 23, 6 + 13 * SIN(a), "quartz_bricks"), s.set(13 * COS(a), 24, 6 + 13 * SIN(a), "lantern")
    s.tower(0, 6, 7, 20, 42, W, T, R, 22, "yellow_stained_glass", "birch_planks", flare=2, every=8, spike=1.5)
    for i, (h, r) in enumerate(((31, 3.4), (26, 3), (34, 3.4), (28, 3), (34, 3.4), (26, 3), (31, 3.4), (24, 2.6))):
        a = TAU / 16 + i * TAU / 8
        s.tower(13 * COS(a), 6 + 13 * SIN(a), r, 1, h, W, T, R, 12, "light_blue_stained_glass", "birch_planks", flare=1, every=9, spike=1.4)
    for i in range(4):                                                  # flying ribs up to the great tower
        a = i * TAU / 4 + TAU / 8
        s.curve([(12 * COS(a), 22, 6 + 12 * SIN(a)), (10 * COS(a), 29, 6 + 10 * SIN(a)), (7.4 * COS(a), 32, 6 + 7.4 * SIN(a))], "smooth_quartz", .9)
    for q in (-1, 1):                                                   # gates and bridges, north and south
        zz = lambda d: 6 + q * d
        for d in range(9, 15): s.box(-2, 4, zz(d), 2, 9, zz(d), "air"), s.box(-2, 3, zz(d), 2, 3, zz(d), "polished_diorite")
        s.box(-4, 4, zz(14), -3, 13, zz(14), "quartz_pillar"), s.box(3, 4, zz(14), 4, 13, zz(14), "quartz_pillar"), s.box(-5, 14, zz(13), 5, 15, zz(14), T), s.set(0, 16, zz(14), "gold_block")
        for u in (-1, 0, 1): s.box(u, 10, zz(13), u, 13, zz(13), "pink_stained_glass")
        for d in range(13, 32):
            y = 3 if d < 27 else 2 if d < 29 else 1
            if d > 16 and d < 29:
                for u in range(-4, 5): s.set(u, y, zz(d), "calcite" if abs(u) > 2 else ("polished_diorite", "smooth_quartz")), s.set(u, y - 1, zz(d), "smooth_quartz") if abs((d - 17) % 6 - 3) > 1 else None
                for u in (-4, 4): s.set(u, y + 1, zz(d), "diorite_wall" if d % 4 else "smooth_quartz"), s.set(u, y + 2, zz(d), "lantern") if d % 4 == 0 else None
                if d % 6 == 5: [s.box(u, -4, zz(d), u, y - 1, zz(d), "quartz_pillar") for u in (-4, 0, 4)]
            for u in range(-3, 4): s.box(u, y + 1, zz(d), u, y + 5, zz(d), "air"), s.ground.update({(u, zz(d)): y})
            if d <= 16: s.box(-2, 1, zz(d), 2, y, zz(d), "polished_diorite")
    for i in range(40):                                                 # rose beds round the palace's foot
        a = i * TAU / 40
        x, z = round(15.2 * COS(a)), round(6 + 15.2 * SIN(a))
        if abs(x) > 4 and not s.solid(x, 2, z): s.set(x, 2, z, ("flowering_azalea", "azalea", "rose_bush[half=lower]")[i % 3]), s.set(x, 3, z, "rose_bush[half=upper]") if i % 3 == 2 else None
    for i in range(26):                                                 # lilies on the lake
        a, d = s.r.uniform(0, TAU), s.r.uniform(19, 26)
        x, z = round(d * COS(a)), round(6 + d * SIN(a))
        if abs(x) > 6 and s.get(x, 0, z) == "water": s.set(x, 1, z, "lily_pad")

    # houses in two rings, each a bright colour under a steep tiled roof
    looks = (("pink_terracotta", "stripped_birch_log", "brick", "bricks", "birch", "birch_planks"), ("yellow_terracotta", "stripped_oak_log", "dark_prismarine", "dark_prismarine", "birch", "birch_planks"),
             ("light_blue_terracotta", "stripped_birch_log", "deepslate_tile", "deepslate_tiles", "smooth_quartz", "smooth_quartz"), ("white_terracotta", "stripped_cherry_log", "purpur", "purpur_block", "cherry", "cherry_planks"),
             ("orange_terracotta", "stripped_birch_log", "mangrove", "mangrove_planks", "birch", "birch_planks"), ("magenta_terracotta", "stripped_oak_log", "dark_oak", "dark_oak_planks", "smooth_quartz", "smooth_quartz"))
    spots = [(41.5, TAU / 16 + i * TAU / 8, 4, 3) for i in range(8)] + [(62, TAU / 32 + i * TAU / 16, 4, 2 + i % 2) for i in range(16)]
    keep = [(0, 6, 36), (0, -60, 30)]
    for i, (d, a, w, f) in enumerate(spots):
        x, z = round(L[0] + d * COS(a)), round(L[1] + d * SIN(a))
        if z < -40 or abs(x) > 66 or z > 66: continue
        k = looks[(i * 5 + (i > 7)) % 6]
        door = ("w" if x > 0 else "e") if abs(x) > abs(z - L[1]) else ("n" if z > L[1] else "s")
        s.cottage(x - w, z - w, x + w, z + w, 1, f, k[0], k[1], k[2] + "_stairs", k[3], (k[4] + "_stairs", k[5]), door=door, axis="x" if door in "ns" else "z", shutter="birch_trapdoor", base=("smooth_sandstone", "calcite"), floor="birch_planks")
        keep.append((x, z, 9))
    for i in range(8):                                                  # little flags over the spokes
        a = i * TAU / 8
        c, q = (COS(a), SIN(a)), (-SIN(a), COS(a))
        for d in (38, 45):
            p = [(L[0] + d * c[0] + g * 4.6 * q[0], L[1] + d * c[1] + g * 4.6 * q[1]) for g in (-1, 1)]
            if min(p[0][1], p[1][1]) < -50: continue
            for x, z in p: s.box(x, 1, z, x, 9, z, "stripped_birch_log"), s.set(x, 10, z, "lantern")
            bunting(s, *p, 9, (("pink", "white"), ("blue", "light_blue"), ("yellow", "white"), ("purple", "magenta"))[i % 4])
    tracks(s, "crocus", ("oxidized_cut_copper", "stripped_birch_log", "smooth_quartz"))
    depot(s, "x", -68, 1, 13, "white_terracotta", "stripped_birch_log", "dark_prismarine_stairs", "dark_prismarine", ("smooth_quartz_stairs", "smooth_quartz"))
    s.path([(0, -47), (0, -26)], ("polished_diorite", "calcite"), 2.6), s.path([(-26, -46), (26, -46)], ("polished_diorite", "calcite", "polished_andesite"), 1.8)
    for q in (-1, 1): s.path([(q * 26, -46), (q * 36, -36)], ("polished_diorite", "calcite", "polished_andesite"), 1.8), fountain(s, q * 19, -39, 4, "smooth_quartz"), keep.append((q * 19, -39, 7))
    # flower stalls along the south avenue, and a floral clock
    for i, (x, z) in enumerate(((7, 40), (7, 46), (-12, 40), (-12, 46))): stall(s, x, z, 1, ("pink", "yellow", "magenta", "light_blue")[i], (("flowering_azalea", "azalea", "pink_wool"), ("potted_red_tulip", "potted_dandelion", "potted_cornflower"))[i % 2])
    for d in range(1, 9):
        for i in range(64):
            a = i * TAU / 64
            x, z = round(-56 + d * COS(a)), round(-34 + d * SIN(a))
            s.set(x, 2, z, ("dandelion", "red_tulip", "white_tulip", "pink_tulip")[(d + int(i / 5.4) % 2) % 4]) if d < 8 and s.get(x, 1, z) == "grass_block" else s.set(x, 1, z, "smooth_quartz") if d == 8 else None
    s.line((-56, 2, -34), (-56, 2, -39), "gold_block"), s.line((-56, 2, -34), (-53, 2, -33), "gold_block"), keep.append((-56, -34, 9))
    # crocus rows out to the edge, like the fields round the capital
    ring = [(x, z, int(far(x, z) / 2)) for x, z in s.ground if far(x, z) > 53 and not any(math.hypot(x - a, z - b) < r - 1 for a, b, r in keep[1:]) and z > -48]
    beds(s, [c for c in ring if int(far(c[0], c[1])) % 2 and s.r.random() < .85], ("allium", "white_tulip", "pink_tulip", "allium", "dandelion", "red_tulip"))
    beds(s, [(x, z, int((ang(x, z) + math.pi) * 6)) for x, z in s.ground if 34.5 < far(x, z) <= 37 and z > -48], ("pink_tulip", "white_tulip", "allium", "red_tulip", "cornflower", "orange_tulip"))
    s.grove(20, lambda x, z: s.bigtree(x, z, "cherry", s.r.randint(8, 11), 5, .9), 9, keep, lambda x, z: 37 < far(x, z) < 72, on=("grass_block",))
    s.garden(("allium", "pink_tulip", "white_tulip", "cornflower", "azure_bluet"), .9)
    for i in range(16):
        a = i * TAU / 16 + .1
        x, z = L[0] + 35.6 * COS(a), L[1] + 35.6 * SIN(a)
        if s.g(x, z, None) is not None and not s.solid(x, 2, z): s.lamp(round(x), round(z), 4, 1, "birch_fence", "smooth_quartz")
    s.place("crocus_capital", 0, 2, -25, 6), s.place("domus_flau_arena", 50, 2, 6, 6), s.place("pandemonium", 50, 2, 0, 5), s.place("labyrinth", 50, 2, 12, 5), s.person("games_herald", 46, 2, 9, 180)     # the Games: before the palace and on the east mosaic
    s.place("crocus_square", 0, 2, 38, 14), s.place("crocus_station", 0, 3, -62, 12)
    P = lambda who, x, z, yaw: s.person(who, x, 2, z, yaw)
    P("crocus_gardener", 5, 39, 90), P("crocus_palace_guard", -5, 39, -90), P("job_board_clerk#1", 5, -30, 90)
    return s


def tracks(s, name, roof): track(s, *TRACKS[name], roof=roof)


# ------------------------------------------------------------------------------------------------------------------ Shirotsume

@site
def shirotsume():
    """A small town in the snow: steep white roofs, warm windows, a great lit fir in the square, an ice rink and a bell tower."""
    s = Site("shirotsume", "Snowbell, the Snow Town", 54, 50, 62, -6)
    ground(s, ("snow_block",), "dirt", seed=62)
    way = ("stone_bricks", "cobblestone", "andesite", "snow_block", "stone_bricks")
    s.path([(0, 26), (0, 8)], way, 2.6), s.path([(-46, 4), (46, 4)], way, 2.2), s.path([(0, 8), (0, -44)], way, 2.2), s.path([(-26, 4), (-26, -30)], way, 1.6), s.path([(27, 4), (27, -26)], way, 1.6), s.path([(-24, 25), (24, 25)], way, 2)
    s.disc(0, 1, 0, 12, way), s.disc(0, 1, 0, 12, "polished_andesite", 11), s.disc(0, 2, 0, 4.4, "stone_brick_slab", 3.4), s.disc(0, 1, 0, 3.4, "snow_block")
    s.fir(0, 0, 25, "spruce", True, 1)                                  # the fir, hung with lights
    for i in range(70):
        y, a = 4 + i * 21 / 70, i * 2.4
        r = 25 * .27 * (1 - (y - 3) / 23) ** .85 + .8
        for d in (0, 1, -1):
            x, z = (r + d) * COS(a), (r + d) * SIN(a)
            if s.get(x, y, z) in ("air", "") and s.solid(x - COS(a), y, z - SIN(a)):
                s.set(x, y, z, ("shroomlight", "redstone_lamp[lit=true]", "sea_lantern", "pearlescent_froglight")[i % 4])
                break
    s.box(0, 26, 0, 0, 28, 0, "gold_block"), s.box(-1, 27, 0, 1, 27, 0, "gold_block"), s.set(0, 29, 0, "end_rod")
    looks = (("spruce_planks", "stripped_dark_oak_log"), ("white_terracotta", "dark_oak_log"), ("stripped_spruce_wood", "dark_oak_log"), ("light_gray_terracotta", "spruce_log"), ("brown_terracotta", "stripped_spruce_log"))
    rows = [(-14, -20, 9, 8, 2, "s", "x"), (6, -21, 10, 9, 3, "s", "x"), (-20, 11, 10, 8, 2, "n", "x"), (11, 11, 10, 8, 2, "n", "x"), (-43, -12, 9, 10, 2, "s", "z"), (-22, -14, 7, 9, 2, "w", "z"), (33, -10, 9, 9, 3, "s", "x"),
            (-42, 9, 10, 9, 3, "n", "z"), (32, 11, 10, 9, 2, "n", "z"), (-13, -38, 9, 9, 3, "e", "x"), (6, -39, 10, 9, 2, "w", "x"), (-40, 25, 9, 9, 2, "e", "x"), (32, 26, 9, 9, 2, "w", "x")]
    for i, (x, z, w, d, f, door, axis) in enumerate(rows):
        k = looks[i % 5]
        s.cottage(x, z, x + w, z + d, 1, f, k[0], k[1], "spruce_stairs", "spruce_planks", ("dark_oak_stairs", "dark_oak_planks"), door=door, axis=axis, glass="yellow_stained_glass_pane", flowers=False)
    s.box(-10, 5, -11, -8, 7, -11, "purple_wool"), s.set(-9, 6, -11, "sea_lantern")          # the magic shop's star
    # an ice rink with a bank of snow, lights on poles
    rx, rz = -33, -32
    s.disc(rx, 1, rz, 11, "packed_ice"), s.disc(rx, 1, rz, 8, "blue_ice", 7), s.disc(rx, 1, rz, 2, "blue_ice"), s.disc(rx, 2, rz, 12.2, "snow_block", 11)
    s.box(rx + 9, 2, rz + 2, rx + 13, 2, rz + 5, "air"), s.box(rx + 9, 1, rz + 2, rx + 14, 1, rz + 5, "stone_bricks")
    for i in range(6): s.post(rx + round(12 * COS(i * TAU / 6 + .5)), rz + round(12 * SIN(i * TAU / 6 + .5)), 5, "spruce_fence", "lantern", 1)
    for i in range(6): s.line((rx + round(12 * COS(i * TAU / 6 + .5)), 6, rz + round(12 * SIN(i * TAU / 6 + .5))), (rx + round(12 * COS((i + 1) * TAU / 6 + .5)), 6, rz + round(12 * SIN((i + 1) * TAU / 6 + .5))), "spruce_fence")
    # the bell tower
    bx, bz = 33, -33
    s.box(bx - 4, 1, bz - 4, bx + 4, 24, bz + 4, ("stone_bricks", "stone_bricks", "cracked_stone_bricks", "andesite")), s.box(bx - 3, 2, bz - 3, bx + 3, 23, bz + 3, "air"), s.walls(bx - 5, 16, bz - 5, bx + 5, 16, bz + 5, "polished_andesite"), s.walls(bx - 5, 24, bz - 5, bx + 5, 24, bz + 5, "polished_andesite")
    for y in (18, 19, 20, 21, 22): s.box(bx - 2, y, bz - 4, bx + 2, y, bz + 4, "air"), s.box(bx - 4, y, bz - 2, bx + 4, y, bz + 2, "air")
    s.box(bx - 3, 17, bz - 3, bx + 3, 17, bz + 3, "spruce_planks"), s.set(bx, 23, bz, "gold_block"), s.box(bx - 1, 21, bz - 1, bx + 1, 22, bz + 1, "gold_block"), s.walls(bx - 2, 20, bz - 2, bx + 2, 20, bz + 2, "gold_block"), s.set(bx, 20, bz, "raw_gold_block")
    s.box(bx - 1, 2, bz + 4, bx + 1, 5, bz + 4, "air"), s.set(bx, 6, bz + 5, "lantern"), s.path([(bx, bz + 5), (27, -26)], way, 1.4)
    for y in range(2, 18): s.set(bx - 3, y, bz, "ladder[facing=east]")
    for i in range(16): s.walls(bx - 5 + i // 3, 25 + i, bz - 5 + i // 3, bx + 5 - i // 3, 25 + i, bz + 5 - i // 3, "spruce_planks" if i % 5 else "snow_block")
    s.box(bx, 41, bz, bx, 43, bz, "gold_block")
    # stalls with hot drinks, a sledge, snowmen, stacks of firewood
    stall(s, -11, 6, 1, "red", ("barrel", "cake", "hay_block")), stall(s, 7, 6, 1, "green", ("honey_block", "barrel", "cake"))
    for x, z in ((14, -3), (-15, 0), (21, -31), (-18, 34), (22, 33)): s.set(x, 2, z, "snow_block"), s.set(x, 3, z, "snow_block"), s.set(x, 4, z, "carved_pumpkin[facing=south]")
    s.box(40, 2, -20, 44, 2, -18, "spruce_slab"), s.box(40, 3, -20, 40, 4, -18, "red_wool"), s.box(41, 3, -20, 43, 3, -18, "barrel")
    for x, z in ((-32, 0), (17, 22), (-46, 22)): s.box(x, 2, z, x + 4, 3, z, "spruce_log[axis=z]"), s.box(x + 1, 4, z, x + 3, 4, z, "spruce_log[axis=z]")
    track(s, *TRACKS["shirotsume"], roof=("spruce_planks", "stripped_dark_oak_log", "snow_block"))
    depot(s, "x", 47, -1, 11, "spruce_planks", "dark_oak_log", "spruce_stairs", "spruce_planks", ("dark_oak_stairs", "dark_oak_planks"))
    for x, z in ((-8, 9), (8, -9), (-20, 7), (20, 7), (3, -24), (-24, -20), (24, -20), (-44, 7), (44, 7), (3, -42)): s.lamp(x, z, 4, 1, "spruce_fence")
    s.grove(46, lambda x, z: s.fir(x, z, s.r.randint(9, 18), "spruce", True), 5, [(rx, rz, 16), (bx, bz, 9), (0, 0, 14), (0, 40, 30)], on=("snow_block",))
    snowfall(s)
    s.place("shirotsume_square", 0, 2, 9, 12), s.place("shirotsume_station", 0, 3, 41, 12)
    s.person("shirotsume_innkeeper", 5, 2, 9, 180), s.person("shirotsume_skater", rx + 15, 2, rz + 3, -90), s.person("job_board_clerk#2", -5, 2, 9, 180)
    return s


def snowfall(s):
    """Snow on the roofs: stairs in white patches, a thin layer on every flat top."""
    n = s.fbm(7, 5, 2)
    for z in range(-s.hz, s.hz + 1):
        for x in range(-s.hx, s.hx + 1):
            y = s.top
            while y > 1 and s.get(x, y, z) in ("air", ""): y -= 1
            b = s.get(x, y, z)
            if y >= s.top or not b: continue
            name, _, state = b.partition("[")
            if name in ("spruce_stairs", "dark_oak_stairs") and y > 5 and n[z + s.hz, x + s.hx] > -.45: s.set(x, y, z, "smooth_quartz_stairs" + (_ + state if _ else ""))
            elif y > 5 and name.endswith("_planks") or name == "snow_block" and s.r.random() < .5 or name.endswith("_leaves"): s.set(x, y + 1, z, f"snow[layers={1 if y > 2 else s.r.randint(1, 2)}]")


# ------------------------------------------------------------------------------------------------------------------ Hosenka

def hip(s, x0, z0, x1, z1, y, stair, block, over=2, rows=9):
    """A roof that slopes to all four sides, its corners turned up."""
    a0, b0, a1, b1 = x0 - over, z0 - over, x1 + over, z1 + over
    for i in range(rows):
        if a0 > a1 or b0 > b1: break
        if a1 - a0 < 2 or b1 - b0 < 2: s.box(a0, y, b0, a1, y, b1, block); break
        for x in range(a0, a1 + 1): s.set(x, y, b0, f"{stair}[facing=south]"), s.set(x, y, b1, f"{stair}[facing=north]")
        for z in range(b0, b1 + 1): s.set(a0, y, z, f"{stair}[facing=east]"), s.set(a1, y, z, f"{stair}[facing=west]")
        for x, z in ((a0, b0), (a0, b1), (a1, b0), (a1, b1)): s.set(x, y, z, block), s.set(x, y + 1, z, stair.replace("_stairs", "_slab")) if i == 0 else None
        a0, b0, a1, b1, y = a0 + 1, b0 + 1, a1 - 1, b1 - 1, y + 1
    return y


def inn(s, x0, z0, x1, z1, floors, door, wall="white_terracotta", post="stripped_dark_oak_log", stair="deepslate_tile_stairs", block="deepslate_tiles", y=1):
    """An old wooden inn: paper windows glowing behind dark lattice, a veranda and deep eaves on every floor."""
    s.box(x0 - 2, y + 1, z0 - 2, x1 + 2, y + 1, z1 + 2, "spruce_planks"), s.box(x0 - 2, y, z0 - 2, x1 + 2, y, z1 + 2, "polished_andesite")
    f = y + 1
    for k in range(floors):
        a0, b0, a1, b1 = x0 + k * 2, z0 + k * 2, x1 - k * 2, z1 - k * 2
        s.box(a0, f + 1, b0, a1, f + 4, b1, "air"), s.box(a0, f, b0, a1, f, b1, "spruce_planks"), s.walls(a0, f + 1, b0, a1, f + 5, b1, wall)
        for x in range(a0, a1 + 1):
            for z in (b0, b1):
                u = x - a0
                if u % 4 == 0 or x == a1: s.box(x, f + 1, z, x, f + 5, z, post)
                else: s.box(x, f + 2, z, x, f + 4, z, "yellow_stained_glass" if u % 4 == 2 else "white_stained_glass")
        for z in range(b0, b1 + 1):
            for x in (a0, a1):
                u = z - b0
                if u % 4 == 0 or z == b1: s.box(x, f + 1, z, x, f + 5, z, post)
                else: s.box(x, f + 2, z, x, f + 4, z, "yellow_stained_glass" if u % 4 == 2 else "white_stained_glass")
        for x in range(a0 + 3, a1 - 1, 6):
            for z in range(b0 + 3, b1 - 1, 6): s.set(x, f + 5, z, "spruce_planks"), s.set(x, f + 4, z, "lantern[hanging=true]")
        s.walls(a0, f + 5, b0, a1, f + 5, b1, post)
        if k < floors - 1:                                              # the eaves between two floors
            for i in range(4):
                q = 2 - i
                for x in range(a0 - q, a1 + q + 1): s.set(x, f + 5 + i, b0 - q, f"{stair}[facing=south]"), s.set(x, f + 5 + i, b1 + q, f"{stair}[facing=north]")
                for z in range(b0 - q, b1 + q + 1): s.set(a0 - q, f + 5 + i, z, f"{stair}[facing=east]"), s.set(a1 + q, f + 5 + i, z, f"{stair}[facing=west]")
        for x, z in ((a0 - 2, b0 - 2), (a1 + 2, b0 - 2), (a0 - 2, b1 + 2), (a1 + 2, b1 + 2)): s.set(x, f + 5, z, block), s.set(x, f + 4, z, "red_wool"), s.set(x, f + 3, z, "lantern[hanging=true]")
        f += 6
    a0, b0, a1, b1 = x0 + (floors - 1) * 2, z0 + (floors - 1) * 2, x1 - (floors - 1) * 2, z1 - (floors - 1) * 2
    s.box(a0, f, b0, a1, f, b1, "spruce_planks")
    top = hip(s, a0, b0, a1, b1, f - 1, stair, block, 2, 20)
    mx, mz = (x0 + x1) // 2, (z0 + z1) // 2
    for d in door:
        dx, dz = {"n": (0, -1), "s": (0, 1), "w": (-1, 0), "e": (1, 0)}[d]
        cx, cz = (mx, z0 if d == "n" else z1) if dz else (x0 if d == "w" else x1, mz)
        for q in (-1, 0, 1):
            px, pz = (cx + q, cz) if dz else (cx, cz + q)
            s.box(px, y + 2, pz, px, y + 4, pz, "air"), s.box(px + dx, y + 2, pz + dz, px + 2 * dx, y + 4, pz + 2 * dz, "air")
            s.set(px + dx, y + 5, pz + dz, ("red_wool", "white_wool", "red_wool")[q + 1])
            s.set(px + dx * 3, y + 1, pz + dz * 3, "polished_andesite_slab")
    for x in range(x0 + 3, x1 - 1, 5): s.set(x, y + 2, mz, "red_carpet"), s.set(x + 1, y + 2, mz, "spruce_slab"), s.set(x + 2, y + 2, mz, "red_carpet")
    return top


def spring(s, x, z, r, steam=5):
    """A hot spring: a pool with warm light under milky water, rocks round it, steam rising from between them."""
    n = s.fbm(6, x * 7 + z, 2)
    for a in range(-r - 4, r + 5):
        for b in range(-r - 4, r + 5):
            d = math.hypot(a, b * 1.15) + n[(z + b + s.hz) % n.shape[0], (x + a + s.hx) % n.shape[1]] * 1.6
            if d <= r: s.set(x + a, 1, z + b, "water"), s.set(x + a, 0, z + b, "sea_lantern" if (a * 3 + b * 5) % 11 == 0 else ("light_blue_terracotta", "smooth_stone", "cyan_terracotta")), s.set(x + a, -1, z + b, "stone"), s.box(x + a, 2, z + b, x + a, 6, z + b, "air")
            elif d <= r + 1.4: s.set(x + a, 1, z + b, ("stone", "andesite", "mossy_cobblestone")), s.set(x + a, 2, z + b, ("stone_slab", "andesite_slab", "mossy_cobblestone_slab", "air"))
            elif d <= r + 3: s.set(x + a, 1, z + b, ("gravel", "stone", "andesite"))
    for i in range(steam):
        a = i * TAU / steam + 1
        bx, bz = round(x + (r + 2) * COS(a)), round(z + (r + 2) * SIN(a) / 1.15)
        s.blob(bx, 2, bz, 1.7, ("stone", "andesite", "mossy_cobblestone"), .9, .2, only=None), s.set(bx, 3, bz, "hay_block"), s.set(bx, 4, bz, "campfire[lit=true]"), s.set(bx, 5, bz, "air")
    s.box(x - 1, 2, z + r - 1, x + 1, 2, z + r + 4, "air"), s.box(x - 1, 1, z + r + 1, x + 1, 1, z + r + 4, "spruce_planks")


def bamboo_fence(s, x0, z0, x1, z1, gaps=()):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x not in (x0, x1) and z not in (z0, z1) or any(abs(x - a) <= 1 and abs(z - b) <= 1 for a, b in gaps): continue
            post = (x in (x0, x1)) + (z in (z0, z1)) > 1 or (x + z) % 6 == 0
            s.box(x, 2, z, x, 4 if post else 3, z, "stripped_bamboo_block" if post else "bamboo_planks"), s.set(x, 5, z, "lantern") if post and (x + z) % 12 == 0 else None


def gate(s, x, z, axis="x", w=4, h=8):
    """A red gate over a street."""
    put = (lambda u, y, b: s.set(x + u, y, z, b)) if axis == "x" else (lambda u, y, b: s.set(x, y, z + u, b))
    for q in (-w, w):
        put(q, 1, "polished_blackstone"), put(q, 2, "polished_blackstone")
        for y in range(3, h + 1): put(q, y, "red_terracotta")
    for u in range(-w - 2, w + 3): put(u, h + 1, "red_terracotta"), put(u, h + 2, "polished_blackstone" if abs(u) < w + 2 else "polished_blackstone_slab"), put(u, h - 1, "red_terracotta") if abs(u) <= w + 1 else None
    put(0, h, "gold_block"), put(-w - 3, h + 3, "polished_blackstone_slab"), put(w + 3, h + 3, "polished_blackstone_slab")


@site
def hosenka():
    """The hot spring town: wooden inns with glowing paper windows, steaming pools behind bamboo, red bridges and lanterns over a stream."""
    s = Site("hosenka", "Lanternspring, the Hot Spring Town", 54, 46, 63, -6)
    ground(s, ("grass_block", "moss_block", "grass_block"), seed=63)
    way = ("polished_andesite", "stone_bricks", "andesite", "gravel")
    bed = lambda z: -4 + 7 * SIN(z / 17)                                # the stream through the middle of town
    for z in range(-s.hz, s.hz + 1):
        for x in range(-16, 10):
            d = abs(x - bed(z))
            if (x, z) not in s.ground: continue
            if d <= 3: s.set(x, 1, z, "air"), s.set(x, 0, z, "water"), s.set(x, -1, z, "water"), s.set(x, -2, z, ("gravel", "clay", "sand")), s.ground.update({(x, z): 0})
            elif d <= 4.4: s.set(x, 1, z, ("mossy_stone_bricks", "stone_bricks", "mossy_cobblestone"))
            elif 4.4 < d <= 8.4: s.set(x, 1, z, way)
    for z in (-54, 54):                                                 # it rises and sinks under a stone arch at the edge
        q = 1 if z < 0 else -1
        for k in range(3): s.box(bed(z) - 5, -1, z + q * k, bed(z) + 5, 4 - k, z + q * k, ("mossy_cobblestone", "stone", "andesite"))
        s.box(bed(z) - 2, 0, z + q * 2, bed(z) + 2, 1, z + q * 2, "water")
    s.path([(30, 0), (6, 0)], way, 2.6), s.path([(-14, 0), (-46, 0)], way, 2.2), s.path([(12, -30), (30, -30)], way, 1.7), s.path([(8, 30), (30, 30)], way, 1.7), s.path([(28, -30), (28, 30)], way, 1.7), s.path([(-14, -32), (-40, -32), (-44, 0), (-40, 32), (-6, 32)], way, 1.7)
    for z in (0, -30, 30):                                              # red bridges
        c = round(bed(z))
        for x in range(c - 6, c + 7):
            y = 1 + round(2.2 * COS((x - c) / 6 * math.pi / 2))
            for d in range(-2, 3): s.set(x, y, z + d, "stripped_mangrove_wood" if abs(d) == 2 else "mangrove_planks"), s.box(x, y + 1, z + d, x, y + 4, z + d, "air"), s.ground.update({(x, z + d): y})
            for d in (-2, 2): s.set(x, y + 1, z + d, "mangrove_fence"), s.set(x, y + 2, z + d, "lantern") if abs(x - c) in (0, 6) else None
    inn(s, -40, -12, -22, 12, 3, "ew"), inn(s, 9, -22, 25, -8, 2, "sw", block="dark_prismarine", stair="dark_prismarine_stairs"), inn(s, 9, 8, 25, 22, 2, "nw", wall="light_gray_terracotta")
    inn(s, -34, -50, -18, -38, 2, "s", wall="brown_terracotta"), inn(s, 10, 36, 24, 48, 1, "n"), inn(s, 10, -48, 24, -36, 1, "s", block="dark_prismarine", stair="dark_prismarine_stairs"), inn(s, -30, 38, -16, 50, 1, "n", wall="brown_terracotta")
    for x, z, r in ((-31, -25, 6), (-31, 22, 7), (-47, -18, 4), (-47, 17, 4)): spring(s, x, z, r, 5 if r > 4 else 3)
    bamboo_fence(s, -41, -33, -20, -16, ((-20, -24), (-31, -16), (-31, -33))), bamboo_fence(s, -42, 14, -19, 31, ((-19, 23), (-31, 14), (-31, 31)))
    gate(s, 27, 0, "z", 4, 9), gate(s, -16, 0, "z", 4, 8), gate(s, 28, -26, "x", 3, 7), gate(s, 28, 26, "x", 3, 7)
    # lantern strings over the street, a pagoda, a stall of skewers, a foot bath
    for z in (-24, -12, 12, 24):
        c = round(bed(z))
        for x in (c - 7, c + 7): s.box(x, 2, z, x, 7, z, "stripped_dark_oak_log")
        for x in range(c - 7, c + 8):
            y = 8 - round(1.6 * SIN((x - c + 7) / 14 * math.pi))
            s.set(x, y, z, "dark_oak_fence")
            if (x - c) % 3 == 0: s.set(x, y - 1, z, "red_wool"), s.set(x, y - 2, z, "lantern[hanging=true]")
    px, pz, y = 38, -38, 1
    s.box(px - 6, 1, pz - 6, px + 6, 1, pz + 6, "polished_andesite")
    for k in range(4):
        w = 5 - k
        s.box(px - w, y + 1, pz - w, px + w, y + 5, pz + w, "air"), s.walls(px - w, y + 1, pz - w, px + w, y + 4, pz + w, "red_terracotta"), s.box(px - w, y + 5, pz - w, px + w, y + 5, pz + w, "stripped_dark_oak_wood")
        for q in (-w, w):
            for u in range(-w + 1, w, 2): s.box(px + u, y + 2, pz + q, px + u, y + 3, pz + q, "yellow_stained_glass"), s.box(px + q, y + 2, pz + u, px + q, y + 3, pz + u, "yellow_stained_glass")
        s.set(px, y + 4, pz, "lantern[hanging=true]"), hip(s, px - w, pz - w, px + w, pz + w, y + 5, "deepslate_tile_stairs", "deepslate_tiles", 2, 3)
        y += 7
    s.box(px, y, pz, px, y + 6, pz, "gold_block"), s.box(px - 1, 2, pz + 5, px + 1, 4, pz + 5, "air"), s.path([(px, pz + 6), (px, -30), (28, -30)], way, 1.5)
    stall(s, 30, 6, 1, "red", ("barrel", "cake", "honeycomb_block")), stall(s, 30, -11, 1, "orange", ("melon", "barrel", "pumpkin")), stall(s, 30, 14, 1, "purple", ("azalea", "barrel", "cake"))
    s.box(-21, 1, 34, -13, 1, 36, "water"), s.walls(-22, 1, 33, -12, 1, 37, "smooth_stone"), s.box(-22, 2, 33, -12, 2, 33, "spruce_slab"), s.box(-22, 2, 37, -12, 2, 37, "spruce_slab")
    track(s, *TRACKS["hosenka"], roof=("deepslate_tiles", "stripped_dark_oak_log", "red_terracotta"))
    depot(s, "z", 47, -1, 11, "white_terracotta", "stripped_dark_oak_log", "deepslate_tile_stairs", "deepslate_tiles", ("dark_oak_stairs", "dark_oak_planks"), clock=False)
    for z in (-8, 8, -20, 20, -34, 34): s.lamp(30, z, 3, 1, "dark_oak_fence", "polished_andesite") if not s.solid(30, 2, z) else None
    keep = [(-31, 0, 16), (-31, -24, 13), (-31, 22, 14), (px, pz, 11), (40, 0, 30)]
    s.grove(16, lambda x, z: s.bigtree(x, z, "cherry", s.r.randint(8, 12), 5, 1), 8, keep, lambda x, z: abs(x - bed(z)) > 9)
    for x, z in s.grove(60, lambda x, z: None, 2, keep, lambda x, z: s.fbm(14, 9, 2)[z + s.hz, x + s.hx] > .2, 1):
        h = s.r.randint(6, 10)
        s.box(x, 2, z, x, h, z, "bamboo[leaves=none,age=1]"), s.box(x, h + 1, z, x, h + 2, z, "bamboo[leaves=large,age=1]")
    s.garden(("azure_bluet", "pink_tulip", "lily_of_the_valley"), .6), s.boulders(8)
    s.place("hosenka_square", 9, 2, 0, 12), s.place("hosenka_station", 41, 3, 0, 12)
    s.person("hosenka_bath_keeper", -18, 2, 5, -90), s.person("hosenka_lantern_maker", 12, 2, 4, 90), s.person("job_board_clerk#3", 12, 2, -4, 90)
    return s


# ------------------------------------------------------------------------------------------------------------------ Acalypha

def warehouse(s, x0, z0, x1, z1, colour, door):
    """A brick store with a great sliding door, a hoist over it and crates inside."""
    s.box(x0, 1, z0, x1, 1, z1, "polished_andesite"), s.box(x0, 2, z0, x1, 12, z1, "air"), s.walls(x0, 2, z0, x1, 10, z1, ("bricks", "bricks", "bricks", "granite"))
    for x in range(x0, x1 + 1, 5):
        for z, q in ((z0, -1), (z1, 1)): s.box(x, 2, z + q, x, 10, z + q, "stone_bricks"), s.set(x, 11, z + q, "stone_brick_slab")
    for x in range(x0 + 2, x1 - 1, 5):
        for z in (z0, z1): s.box(x, 6, z, x + 1, 8, z, "yellow_stained_glass_pane")
    s.walls(x0, 11, z0, x1, 11, z1, "stone_bricks"), s.pitched(x0, z0, x1, z1, 12, "deepslate_tile_stairs", "deepslate_tiles", ("stone_brick_stairs", "stone_bricks"), "x", 1, "bricks")
    x, q = (x0, -1) if door == "w" else (x1, 1)
    mz = (z0 + z1) // 2
    s.box(x, 2, mz - 2, x, 6, mz + 2, "air"), s.box(x + q, 7, mz - 3, x + q, 7, mz + 3, "stripped_dark_oak_log[axis=z]"), s.box(x + q, 2, mz + 3, x + q, 6, mz + 5, f"{colour}_concrete"), s.walls(x + q, 2, mz + 3, x + q, 6, mz + 5, "dark_oak_planks")
    s.box(x, 9, mz, x + q * 4, 9, mz, "stripped_dark_oak_log[axis=x]"), s.box(x + q * 4, 6, mz, x + q * 4, 8, mz, "chain"), s.set(x + q * 4, 5, mz, "barrel")
    for i in range(14):
        a, b = s.r.randint(x0 + 2, x1 - 2), s.r.choice((z0 + 1, z0 + 2, z1 - 1, z1 - 2))
        s.box(a, 2, b, a, 1 + s.r.randint(1, 3), b, ("barrel", "spruce_planks", "hay_block", f"{colour}_wool"))
    for a in range(x0 + 4, x1 - 2, 6): s.box(a, 11, z0, a, 11, z1, "stripped_dark_oak_log[axis=z]"), s.set(a, 10, mz, "lantern[hanging=true]")


@site
def acalypha():
    """The merchants' town: a market hall of iron and glass over rows of stalls, brick warehouses with hoists, the traders' tower with its scales."""
    s = Site("acalypha", "Copperlane, the Merchants' Town", 58, 56, 64, -6)
    ground(s, ("grass_block",), seed=64)
    way = ("stone_bricks", "polished_andesite", "granite", "stone_bricks", "andesite", "bricks")
    s.path([(-30, 0), (52, 0)], way, 3.2), s.path([(-26, -48), (-26, 48)], way, 2.4), s.path([(31, -48), (31, 48)], way, 2.6), s.path([(-26, -34), (31, -34)], way, 2.4), s.path([(-26, 34), (31, 34)], way, 2.4)
    for x in range(-14, 23):
        for z in range(-28, 29): s.set(x, 1, z, "polished_andesite" if x % 9 == 4 or z % 9 == 0 else ("smooth_stone", "stone_bricks", "smooth_stone"))
    shed(s, -12, 20, -26, 26, 7, 14, "dark_oak_planks", ("glass", "light_blue_stained_glass", "glass", "white_stained_glass"))
    for z in range(-26, 27, 8):
        for x in (-12, 20): s.box(x, 2, z, x, 7, z, "stripped_dark_oak_log"), s.set(x + (1 if x < 0 else -1), 5, z, "lantern")
    for z in (-26, 26):                                                 # the hall's two fronts, with a clock in the glass
        for u in range(-15, 16):
            t = 7 + round(14 * max(0, 1 - (u / 16) ** 2) ** .5)
            for y in range(11, t): s.set(4 + u, y, z, "dark_oak_planks" if u % 5 == 0 or y == 11 else "yellow_stained_glass" if y % 4 else "dark_oak_planks")
        for u in range(-3, 4):
            for v in range(-3, 4):
                r = math.hypot(u, v)
                if r < 3.5: s.set(4 + u, 16 + v, z + (1 if z > 0 else -1), "gold_block" if r > 2.6 else "black_concrete" if u == 0 and 0 <= v < 3 or v == 0 and 0 <= u < 2 else "smooth_quartz")
        s.box(4, 21, z, 4, 25, z, "gold_block")
    colours = ("red", "yellow", "lime", "light_blue", "orange", "magenta", "cyan", "pink", "blue", "white", "green", "purple")
    goods = (("melon", "pumpkin", "hay_block"), ("barrel", "cake", "honeycomb_block"), ("gold_block", "lapis_block", "emerald_block"), ("red_wool", "yellow_wool", "blue_wool"), ("bookshelf", "cartography_table", "crafting_table"), ("azalea", "flowering_azalea", "moss_block"), ("amethyst_block", "copper_block", "iron_block"))
    n = 0
    for x in (-8, 1, 11):
        for z in (-21, -13, 6, 14): stall(s, x, z, 1, colours[n % 12], goods[n % 7]); n += 1
    fountain(s, 4, 0, 3, "polished_andesite", "gold_block")
    # awnings and stalls out on the south street, carts on the north one
    for i, x in enumerate((-20, -11, -2, 7, 16)): stall(s, x, 38, 1, colours[(i * 5 + 2) % 12], goods[(i * 3) % 7])
    for i, x in enumerate((-18, -8, 2, 12, 22)):
        c = colours[(i * 7 + 1) % 12]
        s.box(x, 2, -39, x + 3, 2, -38, "spruce_planks"), s.box(x, 3, -39, x + 3, 3, -38, goods[(i * 2 + 1) % 7]), s.box(x, 6, -40, x + 3, 6, -37, f"{c}_wool"), [s.box(a, 3, b, a, 5, b, "spruce_fence") for a in (x, x + 3) for b in (-40, -37)]
    warehouse(s, 37, -44, 54, -30, "blue", "w"), warehouse(s, 37, -22, 54, -8, "red", "w"), warehouse(s, 37, 9, 54, 23, "green", "w"), warehouse(s, 37, 31, 54, 45, "yellow", "w")
    # the traders' tower, with a pair of golden scales
    tx, tz = -9, -47
    s.tower(tx, tz, 6, 1, 30, ("bricks", "bricks", "granite"), "smooth_sandstone", ("dark_prismarine", "oxidized_cut_copper"), 15, flare=2)
    s.box(tx - 1, 2, tz + 4, tx + 1, 5, tz + 8, "air"), s.box(tx - 1, 1, tz + 4, tx + 1, 1, tz + 9, "polished_andesite"), s.path([(tx, tz + 9), (tx, -34)], way, 1.8)
    s.box(tx, 16, tz + 7, tx, 26, tz + 7, "gold_block"), s.line((tx - 6, 24, tz + 7), (tx + 6, 26, tz + 7), "gold_block")
    for q, h in ((-6, 24), (6, 26)): s.box(tx + q, h - 5, tz + 7, tx + q, h - 1, tz + 7, "chain"), s.disc(tx + q, h - 6, tz + 7, 2.2, "gold_block"), s.ball(tx + q, h - 5, tz + 7, 1, "emerald_block" if q < 0 else "raw_gold_block")
    looks = (("yellow_terracotta", "spruce_log", "brick", "bricks", "spruce", "spruce_planks"), ("white_terracotta", "dark_oak_log", "mangrove", "mangrove_planks", "dark_oak", "dark_oak_planks"), ("orange_terracotta", "dark_oak_log", "dark_oak", "dark_oak_planks", "spruce", "spruce_planks"), ("cyan_terracotta", "spruce_log", "deepslate_tile", "deepslate_tiles", "birch", "birch_planks"))
    for i, (x, z, w, d, f, door, axis) in enumerate(((10, -52, 10, 9, 3, "s", "x"), (-23, -29, 8, 9, 2, "w", "z"), (-23, -16, 8, 9, 3, "w", "z"), (-23, 6, 8, 9, 3, "w", "z"), (-23, 19, 8, 9, 2, "w", "z"), (-20, 45, 10, 9, 3, "n", "x"), (-5, 45, 10, 9, 2, "n", "x"), (10, 45, 10, 9, 3, "n", "x"), (-41, -46, 10, 10, 2, "e", "z"), (-41, 36, 10, 10, 2, "e", "z"))):
        k = looks[i % 4]
        s.cottage(x, z, x + w, z + d, 1, f, k[0], k[1], k[2] + "_stairs", k[3], (k[4] + "_stairs", k[5]), door=door, axis=axis)
    for z in (-26, 26): bunting(s, (21, z), (36, z), 10, ("red", "yellow", "white"), 2)
    s.box(36, 2, 26, 36, 10, 26, "stripped_dark_oak_log"), s.box(36, 2, -26, 36, 10, -26, "stripped_dark_oak_log")
    track(s, *TRACKS["acalypha"], roof=("orange_terracotta", "stripped_dark_oak_log", "white_terracotta"))
    depot(s, "z", -51, 1, 12, ("bricks", "bricks", "granite"), "stripped_dark_oak_log", "dark_prismarine_stairs", "dark_prismarine", ("smooth_sandstone_stairs", "smooth_sandstone"))
    for z in (-42, -22, -6, 6, 22, 42): s.lamp(34, z, 4, 1), s.lamp(-29, z, 4, 1) if not s.solid(-29, 2, z) and abs(z) > 13 else None
    s.grove(16, lambda x, z: s.bigtree(x, z, "oak", s.r.randint(8, 12), 5, 1), 9, [(4, 0, 32), (-50, 0, 28)], on=("grass_block",)), s.garden(("poppy", "orange_tulip", "dandelion"), .7)
    s.place("acalypha_market", 4, 2, 8 - 14, 14), s.place("acalypha_station", -45, 3, 0, 12)
    s.person("acalypha_trader", 9, 2, 3, 135), s.person("acalypha_porter", 34, 2, 3, 90), s.person("job_board_clerk#4", -1, 2, 3, -135)
    return s


# ------------------------------------------------------------------------------------------------------------------ Onibus

def mask(s, x, y, z, glad, face="smooth_quartz", dark="black_concrete", r=4.4):
    """A theatre mask on a wall that looks south."""
    for u in range(-5, 6):
        for v in range(-6, 6):
            if (u / r) ** 2 + ((v + .3) / (r + 1)) ** 2 > 1: continue
            eye = abs(abs(u) - 2) <= 1 and (v == 1 if abs(u) != 2 else v in (1, 2))
            curve = -2.6 + (1 if glad else -1) * (abs(u) ** 1.6 * .42 - .7)
            s.set(x + u, y + v, z, dark if eye or abs(u) <= 3 and abs(v - curve) < .75 else face)
            if (u / (r - .9)) ** 2 + ((v + .3) / r) ** 2 > 1: s.set(x + u, y + v, z, "gold_block")


@site
def onibus():
    """The theatre town: a grand playhouse with two masks over its doors, an open stage and rows of seats, posters on every wall."""
    s = Site("onibus", "Playhouse Row, the Theatre Town", 56, 58, 65, -6)
    ground(s, ("grass_block",), seed=65)
    way = ("polished_granite", "stone_bricks", "polished_andesite", "stone_bricks")
    for x in range(-16, 17):                                            # the station square, tiled like a star
        for z in range(4, 29):
            a = math.atan2(z - 14, x)
            r = math.hypot(x, z - 14)
            s.set(x, 1, z, "polished_andesite" if abs(x) == 16 or z in (4, 28) else "gold_block" if 9.4 < r < 10.4 and int(a * 10) % 2 else "smooth_sandstone" if r < 9.4 * (.55 + .45 * abs(COS(a * 2.5))) else ("polished_granite", "terracotta", "polished_granite"))
    s.path([(-50, 0), (50, 0)], way, 2.8), s.path([(-26, 0), (-26, 28)], way, 2), s.path([(26, 0), (26, 28)], way, 2), s.path([(-38, 0), (-38, -46)], way, 2), s.path([(39, 0), (39, -46)], way, 2), s.path([(-26, 27), (26, 27)], way, 2)
    # the playhouse
    W, T = ("red_terracotta", "red_terracotta", "terracotta"), "smooth_sandstone"
    s.box(-22, 1, -44, 22, 3, -8, "polished_andesite"), s.box(-22, 4, -44, 22, 26, -10, "air"), s.walls(-22, 4, -44, 22, 24, -10, W), s.box(-22, 3, -44, 22, 3, -10, "dark_oak_planks")
    for i, z in enumerate((-7, -6)): s.box(-12, 1, z, 12, 3 - i - 1, z, "polished_andesite"), s.box(-12, 3 - i, z, 12, 3 - i, z, "polished_andesite_stairs[facing=north]")
    s.box(-12, 1, -5, 12, 1, -5, "polished_andesite")
    for x in (-22, -16, -9, 9, 16, 22): s.box(x, 4, -9, x, 20, -9, "quartz_pillar"), s.set(x, 4, -9, T), s.box(x - 1, 21, -9, x + 1, 21, -8, T)
    s.box(-23, 22, -10, 23, 23, -8, T), s.box(-22, 24, -10, 22, 24, -9, T)
    for i in range(12):                                                 # the gable, with a lit star
        s.box(-22 + i * 2, 25 + i, -10, 22 - i * 2, 25 + i, -9, W), s.box(-23 + i * 2, 25 + i, -8, -21 + i * 2, 25 + i, -8, T), s.box(21 - i * 2, 25 + i, -8, 23 - i * 2, 25 + i, -8, T)
    for i in range(10):
        a, r = i * TAU / 10 + TAU / 20, 4.6 if i % 2 else 2
        b, q = (i + 1) * TAU / 10 + TAU / 20, 2 if i % 2 else 4.6
        s.line((r * SIN(a), 28.5 + r * COS(a), -8), (q * SIN(b), 28.5 + q * COS(b), -8), "gold_block")
    s.box(-1, 28, -8, 1, 29, -8, "shroomlight"), s.box(0, 37, -9, 0, 40, -9, "gold_block")
    for i in range(12): s.box(-23 + i * 2, 25 + i, -45, -22 + i * 2, 25 + i, -10, "deepslate_tiles"), s.box(22 - i * 2, 25 + i, -45, 23 - i * 2, 25 + i, -10, "deepslate_tiles"), s.box(-21 + i * 2, 25 + i, -44, 21 - i * 2, 25 + i, -44, W), s.box(-21 + i * 2, 25 + i, -43, 21 - i * 2, 25 + i, -11, "air") if i < 10 else None
    mask(s, -15.5 + 3, 14, -9, True), mask(s, 12.5, 14, -9, False)
    for x in range(-4, 5): s.box(x, 4, -10, x, 9 + round(2 * COS(x * .35)), -10, "air")
    s.box(-8, 12, -9, 8, 13, -6, "gold_block"), s.box(-7, 12, -5, 7, 13, -5, "shroomlight"), s.box(-7, 12, -8, 7, 12, -6, "smooth_quartz"), [s.set(x, 14, -5, "redstone_lamp[lit=true]") for x in range(-8, 9, 2)]     # the marquee
    s.box(-6, 15, -9, 6, 19, -9, "yellow_stained_glass"), [s.box(x, 15, -9, x, 19, -9, T) for x in (-6, -3, 0, 3, 6)]
    for x in range(-20, 21, 4):                                          # inside: rows of red seats, a balcony, the stage behind its curtain
        for z in range(-26, -13, 2): s.box(x, 4, z, x + 2, 4, z, "mangrove_stairs[facing=south]") if abs(x + 1) > 2 and x + 2 < 22 else None
    s.box(-2, 4, -28, 2, 4, -10, "red_carpet"), s.box(-21, 13, -19, 21, 13, -11, "dark_oak_planks"), s.box(-21, 14, -19, 21, 14, -19, "dark_oak_fence"), s.box(-3, 13, -14, 3, 13, -11, "dark_oak_planks")
    s.box(-21, 4, -43, 21, 6, -31, "spruce_planks"), s.box(-21, 7, -31, 21, 23, -31, T), s.box(-13, 7, -31, 13, 18, -31, "air"), s.box(-21, 7, -43, 21, 22, -43, ("light_blue_wool", "light_blue_wool", "white_wool")), s.ball(9, 17, -43, 2.4, "yellow_wool")
    for x in range(-13, 14):
        h = 18 - round(9 * (abs(x) / 13) ** 2)
        s.box(x, h, -32, x, 19, -32, "red_wool" if x % 2 else "red_concrete")
    for x in (-14, 14): s.box(x, 7, -30, x, 19, -30, "gold_block")
    s.box(-13, 19, -30, 13, 19, -30, "gold_block"), s.box(-3, 4, -30, 3, 4, -30, "spruce_slab"), s.box(-2, 5, -30, 2, 5, -30, "spruce_slab")
    s.box(-10, 7, -40, -7, 11, -39, "oak_leaves[persistent=true]"), s.box(-9, 7, -41, -8, 9, -41, "oak_log"), s.box(5, 7, -41, 11, 12, -41, "stone_bricks"), s.box(7, 7, -41, 9, 10, -41, "black_wool"), [s.set(x, 13, -41, "stone_bricks") for x in (5, 7, 9, 11)]       # scenery: a tree, a castle
    for x in range(-16, 17, 8): s.box(x, 21, -22, x, 24, -22, "chain"), s.disc(x, 20, -22, 1.6, "gold_block", .6), s.set(x, 20, -22, "shroomlight")
    for x in (-21, 21):
        for z in range(-40, -12, 6): s.set(x, 9, z, "lantern"), s.set(x, 8, z, "gold_block")
    for y in range(4, 14): s.set(-21, y, -12, "ladder[facing=east]")
    # an open stage in a half ring of benches
    ox, oz = 40, 18
    s.cyl(ox, 1, 3, oz + 6, 7, "spruce_planks"), s.box(ox - 8, 1, oz + 7, ox + 8, 4, oz + 14, "air"), s.box(ox - 7, 1, oz + 7, ox + 7, 1, oz + 13, "grass_block"), s.box(ox - 7, 4, oz + 6, ox + 7, 9, oz + 6, "purple_wool"), s.box(ox - 7, 4, oz + 6, ox - 7, 11, oz + 6, "stripped_dark_oak_log"), s.box(ox + 7, 4, oz + 6, ox + 7, 11, oz + 6, "stripped_dark_oak_log"), bunting(s, (ox - 7, oz + 5), (ox + 7, oz + 5), 11, ("yellow", "red", "light_blue"), 1.5)
    for r in (10, 12.5, 15):
        for i in range(60):
            a = math.pi * 1.12 + i * math.pi * .76 / 60
            x, z = ox + r * COS(a), oz + 5 + r * SIN(a)
            if z > 4: s.set(x, 2, z, "spruce_slab")
    s.set(ox, 4, oz + 1, "jukebox"), s.set(ox - 5, 4, oz + 3, "lantern"), s.set(ox + 5, 4, oz + 3, "lantern")
    looks = (("white_terracotta", "dark_oak_log", "purpur", "purpur_block", "dark_oak", "dark_oak_planks"), ("light_blue_terracotta", "spruce_log", "dark_oak", "dark_oak_planks", "spruce", "spruce_planks"), ("pink_terracotta", "dark_oak_log", "deepslate_tile", "deepslate_tiles", "dark_oak", "dark_oak_planks"), ("yellow_terracotta", "stripped_dark_oak_log", "brick", "bricks", "birch", "birch_planks"))
    for i, (x, z, w, d, f, door, axis) in enumerate(((-52, -14, 10, 9, 3, "e", "z"), (-52, -29, 10, 10, 2, "e", "z"), (-52, -45, 10, 10, 3, "e", "z"), (-34, -16, 8, 9, 2, "w", "z"), (-34, -31, 8, 10, 3, "w", "z"), (43, -14, 10, 9, 2, "w", "z"), (43, -29, 10, 10, 3, "w", "z"), (43, -45, 10, 10, 2, "w", "z"), (27, -16, 8, 9, 3, "e", "z"), (27, -31, 8, 10, 2, "e", "z"), (-46, 6, 12, 9, 3, "n", "x"), (-46, 20, 12, 9, 2, "e", "x"))):
        k = looks[i % 4]
        s.cottage(x, z, x + w, z + d, 1, f, k[0], k[1], k[2] + "_stairs", k[3], (k[4] + "_stairs", k[5]), door=door, axis=axis)
    # posters on boards along the street
    for i, x in enumerate((-22, -17, 17, 22, 33, -33)):
        c, d = (("red", "yellow"), ("blue", "white"), ("purple", "pink"), ("green", "lime"), ("orange", "black"), ("cyan", "white"))[i]
        s.box(x - 1, 2, 5, x + 1, 5, 5, f"{c}_wool"), s.set(x, 4, 5, f"{d}_wool"), s.set(x, 3, 5, "gold_block"), s.box(x - 2, 2, 5, x - 2, 6, 5, "stripped_dark_oak_log"), s.box(x + 2, 2, 5, x + 2, 6, 5, "stripped_dark_oak_log"), s.box(x - 2, 6, 5, x + 2, 6, 5, "dark_oak_slab")
    # lacrima from the vale lights the square
    for q in (-1, 1):
        for z in (7, 21):
            x = q * 13
            s.disc(x, 1, z, 2, "polished_blackstone"), s.curve([(x, 1, z), (x + q * .6, 6, z)], ("light_blue_stained_glass", "blue_ice", "sea_lantern"), 1.3, .4), s.curve([(x + 1, 1, z + 1), (x + 1.8, 4, z + 1.6)], ("light_blue_stained_glass", "blue_ice"), .6, .4)
    track(s, *TRACKS["onibus"], roof=("purpur_block", "stripped_dark_oak_log", "smooth_sandstone"))
    depot(s, "x", 49, -1, 12, "white_terracotta", "stripped_dark_oak_log", "purpur_stairs", "purpur_block", ("dark_oak_stairs", "dark_oak_planks"))
    for x in (-30, -20, 20, 30, 46, -46): s.lamp(x, 3, 4, 1) if not s.solid(x, 2, 3) else None
    s.grove(18, lambda x, z: s.bigtree(x, z, s.r.choice(("birch", "cherry")), s.r.randint(8, 12), 5, .9), 8, [(ox, oz + 5, 18), (0, 16, 20), (0, -26, 32), (0, 44, 30)], on=("grass_block",)), s.garden(("cornflower", "allium", "blue_orchid"), .7)
    s.place("onibus_square", 0, 2, 14, 14), s.place("onibus_station", 0, 3, 43, 12)
    s.person("onibus_playwright", 6, 2, 2, 0), s.person("onibus_stagehand", 33, 2, 9, 90), s.person("theatre_owner", 3, 2, 5, 0), s.person("job_board_clerk#5", -6, 2, 2, 0)
    return s
