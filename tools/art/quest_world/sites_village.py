"""The Quest Village: everybody with a quest, and the gates to the town's story battles, in one place outside the city.

Evan, Dec 23 2026: no quests in the city where everybody joins. The village lies south of the West Road, across from the
Training Grounds: a gate with a giant "!", the guild people round a request board, storytellers along the lane, and six gates,
each shaped like the place it leads to.
"""
import gzip
import math

import numpy as np

from kit import Site

SITES = {}
COS, SIN, TAU = math.cos, math.sin, math.tau
PAVE = ("stone_bricks", "polished_andesite", "stone_bricks", "andesite", "cobblestone")
LANE = ("dirt_path", "dirt_path", "dirt_path", "dirt_path", "packed_mud", "gravel")
MIDDLE = (-290, 45)                                              # where the hub map has it (fiore_v15.json)


def site(f):
    SITES[f.__name__] = f
    return f


def mainland(hx, hz):
    """How high the mainland is round the village, so its edges run on into the country round it (y 1: the city's streets)."""
    from make_sites import DATA
    d = np.frombuffer(gzip.decompress((DATA / "quest_world/mainland.bin").read_bytes()), np.uint8)
    n = round(math.sqrt(len(d) / 2))
    h = np.cumsum(d[:n * n].reshape(n, n), axis=1, dtype=np.uint8).astype(float)
    x, z = MIDDLE[0] + n // 2, MIDDLE[1] + n // 2
    return np.maximum(h[z - hz:z + hz + 1, x - hx:x + hx + 1] - 62, 1)


def turned(s, x, z, face):
    """Puts a block at (across, height, depth) of something whose front looks the way face says."""
    way = {"n": lambda u, d: (-u, d), "s": lambda u, d: (u, -d), "e": lambda u, d: (-d, -u), "w": lambda u, d: (d, u)}[face]

    def put(u, h, d, b):
        dx, dz = way(u, d)
        s.set(x + dx, h, z + dz, b)
    return put


def story_gate(s, x, z, y, face, look):
    """A gate to one of the story's places: an opening seven wide and eight high with still magic behind it, in a front like that place's."""
    put = turned(s, x, z, face)

    def box(u0, h0, d0, u1, h1, d1, b):
        for h in range(h0, h1 + 1):
            for d in range(d0, d1 + 1):
                for u in range(u0, u1 + 1): put(u, y + h, d, b)
    hole = lambda u, h: abs(u) <= 3 and h <= 5 or math.hypot(u, h - 5) < 3.6
    wall, trim, magic, mote = {
        "guild": (("white_terracotta",), "stripped_dark_oak_log", "orange_stained_glass", "shroomlight"),
        "cathedral": (("calcite", "smooth_quartz", "calcite"), "polished_andesite", "purple_stained_glass", "pearlescent_froglight"),
        "square": (("bricks", "bricks", "granite"), "smooth_sandstone", "lime_stained_glass", "verdant_froglight"),
        "avenue": (("light_gray_concrete", "stone_bricks"), "polished_deepslate", "light_blue_stained_glass", "sea_lantern"),
        "arena": (("smooth_sandstone", "cut_sandstone", "smooth_sandstone"), "chiseled_sandstone", "yellow_stained_glass", "ochre_froglight"),
        "palace": (("smooth_quartz",), "gold_block", "pink_stained_glass", "pearlescent_froglight")}[look]
    box(-7, -3, -1, 7, 0, 4, PAVE)
    box(-7, 1, 0, 7, 11, 3, wall)
    for h in range(1, 10):
        for u in range(-4, 5):
            if hole(u, h):
                for d in range(3): put(u, y + h, d, "air")
                swirl = (math.atan2(h - 4.5, u) * 1.6 + math.hypot(u, h - 4.5) * 1.1) % TAU
                put(u, y + h, 3, mote if swirl < 1.1 else magic)
                put(u, y + h, 4, wall)
            elif hole(u - 1, h) or hole(u + 1, h) or hole(u, h - 1): put(u, y + h, 0, trim), put(u, y + h, -1, trim)
    for u in (-7, 7): box(u, 1, -1, u, 11, -1, trim)
    for u in (-6, 6): put(u, y + 1, -1, trim), put(u, y + 2, -1, "lantern")
    if look == "guild":                                             # the hall's stacked eaves, a bell and banners
        for k, (w, h) in enumerate(((9, 12), (7, 17), (4, 22))):
            box(-w + 2, h, 0, w - 2, h + 3, 3, "white_terracotta")
            for u in range(-w + 2, w - 1, 3): box(u, h, -1, u, h + 3, -1, "stripped_dark_oak_log")
            for u in range(-w + 3, w - 2, 3): box(u + 1, h + 1, 0, u + 1, h + 2, 0, "yellow_stained_glass") if u + 1 < w - 2 else None
            for q in range(3): box(-w - 1 + q, h - 1 + q // 2, -2 + q, w + 1 - q, h - 1 + q // 2, 5 - q, ("red_terracotta", "orange_terracotta", "red_terracotta")[q])
            for u in (-w - 1, w + 1): put(u, y + h, -2, "red_terracotta"), put(u, y + h - 2, -2, "lantern[hanging=true]")
        for q in range(4): box(-5 + q, 26 + q, -1 + q // 2, 5 - q, 26 + q, 4 - q // 2, "red_terracotta" if q % 2 == 0 else "orange_terracotta")
        box(0, 30, 1, 0, 33, 1, "gold_block"), box(-5, 6, -1, -5, 10, -1, "red_wool"), box(5, 6, -1, 5, 10, -1, "red_wool"), put(-5, y + 6, -1, "gold_block"), put(5, y + 6, -1, "gold_block")
    elif look == "cathedral":                                        # two spires and a rose window
        for q in (-1, 1):
            box(q * 7 - 2, 1, -1, q * 7 + 2, 20, 3, wall)
            for h in (12, 20): box(q * 7 - 3, h, -2, q * 7 + 3, h, 4, trim)
            for h in (4, 14): box(q * 7, h, -2, q * 7, h + 4, -2, "purple_stained_glass"), box(q * 7, h, -1, q * 7, h + 4, -1, "shroomlight")
            for k in range(13):
                w = 2 - k // 5
                box(q * 7 - w, 21 + k, 1 - w, q * 7 + w, 21 + k, 1 + w, "purpur_block" if k % 4 else "polished_andesite")
            box(q * 7, 34, 1, q * 7, 36, 1, "gold_block")
        for h in range(12, 23): box(-5 + max(0, h - 17), h, 0, 5 - max(0, h - 17), h, 3, wall)
        for h in range(-4, 5):
            for u in range(-4, 5):
                r = math.hypot(u, h)
                if r < 4.4: put(u, y + 15 + h, -1, "gold_block" if r > 3.5 else ("magenta_stained_glass", "blue_stained_glass", "red_stained_glass")[int((math.atan2(h, u) + math.pi) * 6 / TAU * 1.5) % 3] if r > 1 else "sea_lantern"), put(u, y + 15 + h, 0, "shroomlight" if r < 3.5 else wall)
        box(0, 23, 1, 0, 28, 1, "gold_block"), box(-1, 26, 1, 1, 26, 1, "gold_block")
    elif look == "square":                                           # the park's clock under a blossom tree
        box(-3, 12, 0, 3, 23, 4, wall), [box(u, 12, -1, u, 23, -1, trim) for u in (-3, 3)], box(-4, 24, -2, 4, 24, 6, trim)
        for h in range(-3, 4):
            for u in range(-3, 4):
                r = math.hypot(u, h)
                if r < 3.5: put(u, y + 19 + h, -2, "gold_block" if r > 2.6 else "black_concrete" if u == 0 and 0 <= h < 3 or h == 0 and 0 <= u < 2 else "smooth_quartz")
        for k in range(7): box(-4 + k // 2 + k % 2, 25 + k, -2 + k // 2 + k % 2, 4 - k // 2 - k % 2, 25 + k, 6 - k // 2 - k % 2, "green_terracotta" if k % 2 else "oxidized_copper")
        box(0, 32, 2, 0, 34, 2, "gold_block"), box(-7, 12, -1, 7, 12, 4, trim)
        for q in (-1, 1): box(q * 6 - 1, 13, 0, q * 6 + 1, 13, 3, "moss_block"), [put(q * 6 + u, y + 14, d, ("flowering_azalea_leaves[persistent=true]", "cherry_leaves[persistent=true]")) for u in (-1, 0, 1) for d in range(4)]
    elif look == "avenue":                                           # two tall town houses leaning together over a lit street
        for q, (paint, roof) in ((-1, ("light_blue_terracotta", "dark_prismarine")), (1, ("yellow_terracotta", "deepslate_tiles"))):
            a, b = (-9, -2) if q < 0 else (2, 9)
            box(a, 11, -1, b, 20, 4, paint), box(a, 11, -2, b, 11, 4, "stripped_spruce_wood"), box(a, 16, -2, b, 16, 4, "stripped_spruce_wood")
            for u in (a, b): box(u, 11, -2, u, 20, -2, "stripped_spruce_wood")
            for h in (13, 18): box(a + 2, h, -1, a + 2, h + 1, -1, "yellow_stained_glass"), box(b - 2, h, -1, b - 2, h + 1, -1, "yellow_stained_glass"), box(a + 2, h, 0, b - 2, h + 1, 0, "shroomlight")
            for k in range(5): box(a - 1 + k, 21 + k * 2, -2, b + 1 - k, 22 + k * 2, 5, roof), box(a + k, 21 + k * 2, -1, b - k, 22 + k * 2, 4, paint) if k < 4 else None
        box(-1, 11, 0, 1, 14, 3, "stone_bricks"), box(-1, 15, 0, 1, 15, 3, "gold_block"), box(0, 9, -2, 0, 10, -2, "chain"), put(0, y + 8, -2, "lantern[hanging=true]")
    elif look == "arena":                                            # a piece of the arena's wall: arcades, torches, a laurel crown
        for t, h in enumerate((12, 18)):
            box(-9 + t, h, 0, 9 - t, h + 5, 3, wall), box(-10 + t, h - 1, -2, 10 - t, h - 1, 4, trim)
            for u in range(-7 + t, 8 - t, 3):
                box(u, h + 1, 0, u, h + 3, 1, "air"), box(u, h + 1, 2, u, h + 3, 2, "orange_terracotta")
                box(u - 1, h, -1, u - 1, h + 4, -1, trim)
        box(-9, 24, -1, 9, 24, 4, trim)
        for u in range(-9, 10, 2): put(u, y + 25, 0, "smooth_sandstone")
        for q in (-1, 1): box(q * 9 - 1, 1, -1, q * 9 + 1, 17, 3, wall), box(q * 9 - 2, 17, -2, q * 9 + 2, 17, 4, trim), box(q * 9 - 1, 18, 0, q * 9 + 1, 18, 2, "polished_blackstone"), put(q * 9, y + 19, 1, "campfire[lit=true]")
        for i in range(26):
            a = math.pi / 2 + .6 + i * (TAU - 1.2) / 25                      # open at the top
            put(round(4.4 * COS(a)), y + 30 + round(4.4 * SIN(a)), 1, "gold_block")
        box(-1, 25, 0, 1, 26, 2, "gold_block")
    else:                                                            # the flower capital's palace: green domes and roses
        box(-9, 12, -2, 9, 12, 4, trim), box(-8, 13, 0, 8, 15, 3, wall)
        for q, r, h in ((-1, 3, 20), (1, 3, 20), (0, 4, 24)):
            box(q * 7 - r + 1, 1 if q else 13, 0, q * 7 + r - 1, h, 3, wall), box(q * 7 - r, h, -1, q * 7 + r, h, 4, trim)
            for w in range(h - 5, h - 1): box(q * 7, w, -1, q * 7, w, -1, "pink_stained_glass"), box(q * 7, w, 0, q * 7, w, 0, "shroomlight")
            for k in range(r + 3):
                w = round(math.sqrt(max(0, 1 - (k / (r + 3)) ** 2)) * r)
                for u in range(-w, w + 1):
                    for d in range(-w, w + 1):
                        if math.hypot(u, d) <= w + .3: put(q * 7 + u, y + h + 1 + k, 1 + d, "oxidized_cut_copper" if (u + d) % 3 else "oxidized_copper")
            box(q * 7, h + r + 4, 1, q * 7, h + r + 7, 1, "gold_block")
        for u in range(-8, 9): put(u, y + 13, -1, ("flowering_azalea_leaves[persistent=true]", "azalea_leaves[persistent=true]")), put(u, y + 11, -1, "flowering_azalea_leaves[persistent=true]") if abs(u) > 4 and u % 2 else None


def ivy(s, x, z, y, face):
    """Leaves climbing the back of a gate, thick at the foot and thin at the top."""
    put, n = turned(s, x, z, face), s.fbm(5, x + z, 2)
    for u in range(-7, 8):
        top = 3 + 9 * n[(u * 3 + 60) % n.shape[0], (x + u * 5) % n.shape[1]]
        for h in range(1, 12):
            if h < top + s.r.random() * 2: put(u, y + h, 5, ("oak_leaves[persistent=true]", "azalea_leaves[persistent=true]", "flowering_azalea_leaves[persistent=true]"))


def notice_board(s, x, z, y):
    """The request board: two long faces full of notices under a shingled roof, on a round step."""
    s.disc(x, y + 1, z, 5.5, "smooth_stone_slab", 4.4)
    for u in (-6, 0, 6): s.box(x + u, y + 1, z, x + u, y + 10, z, "stripped_dark_oak_log")
    s.box(x - 5, y + 3, z, x + 5, y + 9, z, "spruce_planks"), s.box(x - 5, y + 2, z, x + 5, y + 2, z, "dark_oak_planks"), s.box(x - 6, y + 10, z, x + 6, y + 10, z, "stripped_dark_oak_log[axis=x]")
    notes = ((-4, 3, 2, 2, "white"), (-1, 3, 1, 3, "yellow"), (1, 4, 2, 2, "white"), (4, 3, 1, 2, "orange"), (-4, 6, 1, 3, "white"), (-2, 7, 2, 2, "light_blue"), (2, 7, 1, 2, "red"), (4, 6, 1, 3, "white"))
    for q in (-1, 1):
        for u, h, w, t, c in notes: s.box(x + u * q, y + h, z + q, x + (u + w - 1) * q, y + h + t - 1, z + q, f"{c}_wool"), s.set(x + u * q, y + h + t - 1, z + q, "gold_block") if t == 3 else None
    for k in range(4): s.box(x - 8, y + 11 + k, z - 3 + k, x + 8, y + 11 + k, z + 3 - k, "red_terracotta" if k % 2 == 0 else "orange_terracotta")
    for u in (-7, 7): s.set(x + u, y + 10, z, "lantern[hanging=true]")
    bang(s, x, y + 16, z)


def bang(s, x, y, z, big=1):
    """A gold exclamation mark: the sign over everybody with a quest."""
    w = 1 if big > 1 else 0
    s.box(x - w, y, z, x + w, y + 1 * big, z, "gold_block"), s.box(x - w, y + 1 + 2 * big, z, x + w, y + 5 * big, z, "gold_block"), s.box(x - w - 1, y + 5 * big - 1, z, x + w + 1, y + 5 * big + big, z, "gold_block")


def cart(s, x, z, y, colour, goods, axis="x"):
    """A hand cart under an awning, with something to sell on it."""
    for a in (-2, 2):
        for b in (-1, 1):
            q = (a, b) if axis == "x" else (b, a)
            s.box(x + q[0], y + 1, z + q[1], x + q[0], y + 4, z + q[1], "stripped_spruce_log")
    for a in range(-3, 4):
        for b in range(-2, 3):
            q = (a, b) if axis == "x" else (b, a)
            s.set(x + q[0], y + 5 + (b == 0), z + q[1], f"{colour}_wool" if a % 2 else "white_wool")
    for a in (-1, 0, 1):
        for b in (-1, 0, 1):
            q = (a, b) if axis == "x" else (b, a)
            s.set(x + q[0], y + 1, z + q[1], "spruce_planks"), s.set(x + q[0], y + 2, z + q[1], goods[(a + b * 2) % len(goods)])


@site
def quest_village():
    """A gate with a giant gold "!", the guild people round a request board, a lane of storytellers, and six story gates round a court."""
    s = Site("quest_village", "The Quest Village", (50, 66), 50, 47)
    X, Z = s.XZ
    # level ground, a little higher at the court; its rim is the height of the country round it
    flat = 3 + 2 * np.clip((Z - 15) / 8, 0, 1)
    walk = np.minimum(np.where(Z < 0, 66 + Z, 99), 99)                    # the way in climbs from the road
    k = np.clip((np.maximum(np.abs(X) - 41, np.where(Z > 0, Z - 61, -Z - 57))) / 8, 0, 1)
    H = flat * (1 - k) + mainland(s.hx, s.hz) * k
    H = np.where((np.abs(X) < 5) & (Z < -52), np.minimum(1 + np.clip((walk - 2) / 4, 0, 2), 3), H)
    s.terrain(H, beach=(), seed=47)
    for (x, z), y in s.ground.items():
        if y <= 1: s.set(x, 1, z, "grass_block"), s.set(x, 0, z, "dirt"), s.ground.update({(x, z): 1})
    for x in (9, 10):                                                    # a gutter by the road; on other maps the step out of the water
        s.a[:, 0, x + s.hx] = 0
        s.set(x, 1, -65, "air"), s.set(x, 0, -65, "stone_bricks"), s.ground.pop((x, -66)), s.ground.update({(x, -65): 0})

    # the ways: from the road through the gate and the square to the court, with side paths to every door
    s.path([(0, -65), (0, 24)], PAVE, 2.4)
    for q in (-1, 1): s.path([(q * 3, -56), (q * 3, 22)], LANE, 1.5)
    s.disc(0, 3, -14, 16, PAVE), s.disc(0, 3, -14, 16, "polished_deepslate", 15), s.disc(0, 3, -14, 9, "smooth_sandstone", 8)
    for z, w in ((-42, 30), (4, 30), (16, 34)): s.path([(-w, z), (w, z)], LANE, 2.3)
    for q in (-1, 1): s.path([(q * 34, 16), (q * 26, 26)], LANE, 2.3)
    for x in range(-2, 3):                                               # steps up to the court
        for z in range(14, 26):
            if s.g(x, z) == s.g(x, z - 1) + 1: s.set(x, s.g(x, z), z, "stone_brick_stairs[facing=south]")

    # the gate, with the sign every new mage has to know
    for q in (-1, 1):
        s.box(q * 8 - 2, 0, -56, q * 8 + 2, 6, -52, ("cobblestone", "stone_bricks", "mossy_cobblestone")), s.box(q * 8 - 1, 7, -55, q * 8 + 1, 15, -53, "white_terracotta")
        for a in (-2, 2):
            for b in (-56, -52): s.set(q * 8 + a, 7, b, "lantern")
        for a in (-1, 1):
            for b in (-55, -53): s.box(q * 8 + a, 7, b, q * 8 + a, 15, b, "stripped_dark_oak_log")
        s.box(q * 8, 10, -55, q * 8, 12, -55, "yellow_stained_glass"), s.box(q * 8, 10, -53, q * 8, 12, -53, "yellow_stained_glass"), s.box(q * 8, 10, -54, q * 8, 12, -54, "shroomlight")
        for k in range(7): s.box(q * 8 - 3 + k // 2, 16 + k, -57 + k // 2, q * 8 + 3 - k // 2, 16 + k, -51 - k // 2, "red_terracotta" if k % 2 == 0 else "orange_terracotta")
        s.box(q * 8, 23, -54, q * 8, 25, -54, "gold_block")
    for x in range(-6, 7):
        h = 12 + round(1.6 * COS(x * .26))
        s.box(x, h, -55, x, h + 1, -53, "stripped_dark_oak_wood"), s.set(x, h + 2, -54, "red_terracotta"), s.set(x, h - 1, -54, "chain") if abs(x) == 4 else None
    for x in (-4, 4): s.set(x, 11, -54, "lantern[hanging=true]")
    bang(s, 0, 16, -54, 2)

    # by the gate: the trainer's yard and an old tree to the west, the lacrima smithy and the star dome to the east
    s.box(-33, 3, -51, -13, 3, -45, ("sand", "sand", "packed_mud")), [s.box(x, 4, z, x, 4, z, "spruce_fence") for x in range(-33, -12) for z in (-51,)]
    for i, x in enumerate((-30, -24, -18)):
        s.box(x, 4, -49, x, 6, -49, "hay_block" if i % 2 else "stripped_oak_log"), s.box(x - 1, 6, -49, x + 1, 6, -49, "target" if i % 2 == 0 else "hay_block"), s.set(x, 7, -49, "carved_pumpkin[facing=south]")
    s.box(-14, 4, -46, -14, 7, -46, "stripped_dark_oak_log"), s.set(-14, 8, -46, "lantern")
    s.bigtree(-39, -43, "oak", 19, 11, 2.4), s.disc(-39, s.g(-39, -38) + 1, -43, 5.2, "spruce_slab", 4.3)
    s.box(-39, s.g(-39, -37), -38, -38, s.g(-39, -37) + 3, -37, "air")
    s.cottage(12, -53, 23, -45, 3, 1, ("bricks", "bricks", "granite"), "stripped_dark_oak_log", "deepslate_tile_stairs", "deepslate_tiles", door="s", flowers=False, shutter=None, high=5)
    s.box(25, 3, -52, 31, 3, -46, "polished_andesite"), [s.box(x, 4, z, x, 7, z, "stripped_dark_oak_log") for x in (25, 31) for z in (-52, -46)], s.box(24, 8, -53, 32, 8, -45, "deepslate_tiles"), s.box(25, 9, -52, 31, 9, -46, "deepslate_tile_slab")
    s.set(28, 4, -50, "blast_furnace[facing=south,lit=true]"), s.set(27, 4, -50, "blast_furnace[facing=south,lit=true]"), s.set(29, 4, -47, "anvil"), s.set(30, 4, -50, "smithing_table"), s.curve([(26, 4, -51), (26, 8, -51)], ("blue_ice", "light_blue_stained_glass"), .5)
    for a, h in ((0, 5), (1.3, 7), (2.7, 4), (4.2, 6)): s.curve([(33 + 1.5 * COS(a), 3, -55 + 1.5 * SIN(a)), (33 + 2.6 * COS(a), 3 + h, -55 + 2.6 * SIN(a))], ("blue_ice", "light_blue_stained_glass", "sea_lantern"), .9, .4)
    ox, oz = 40, -36                                                  # the star dome
    s.cyl(ox, 0, 3, oz, 7, "stone_bricks"), s.tube(ox, 4, 9, oz, 6, ("calcite", "smooth_quartz"), 1.5), s.cyl(ox, 4, 9, oz, 4.5, "air"), s.disc(ox, 3, oz, 4.6, "blue_terracotta"), s.disc(ox, 10, oz, 7, "gold_block", 4.6)
    for yy in range(0, 7): s.disc(ox, 10 + yy, oz, math.sqrt(max(.2, 36 - yy * yy)), ("blue_terracotta", "blue_concrete", "blue_terracotta"), math.sqrt(max(.2, 36 - yy * yy)) - 1.7) if yy else None
    for a, up in ((.4, 3), (1.5, 5), (2.4, 2), (3.3, 4), (4.4, 3), (5.4, 5)): s.set(ox + math.sqrt(36 - up * up) * COS(a), 10 + up, oz + math.sqrt(36 - up * up) * SIN(a), "sea_lantern")
    s.line((ox - 1, 12, oz), (ox - 8, 19, oz), "gold_block", 1.1), s.set(ox - 9, 20, oz, "light_blue_stained_glass"), s.disc(ox, 3, oz, 2, "gold_block", 1)
    s.box(ox - 7, 4, oz - 1, ox - 4, 7, oz + 1, "air"), s.box(ox - 7, 3, oz - 1, ox - 4, 3, oz + 1, PAVE), s.set(ox, 9, oz, "sea_lantern")
    s.path([(30, -42), (31, -36)], LANE, 1.6)

    # the square: a request board in the middle, the guild people's inn to the west, the envoys' hall to the east
    notice_board(s, 0, -14, 3)
    s.cottage(-38, -24, -21, -5, 3, 3, "white_terracotta", "stripped_dark_oak_log", "mangrove_stairs", "mangrove_planks", ("dark_oak_stairs", "dark_oak_planks"), door="e", axis="z", high=4)
    s.box(-20, 8, -17, -17, 8, -11, "mangrove_slab"), [s.box(-17, 4, z, -17, 7, z, "stripped_dark_oak_log") for z in (-18, -10)], s.box(-18, 9, -15, -18, 10, -14, "gold_block"), s.box(-18, 9, -16, -18, 9, -13, "gold_block")     # a mug over the door
    s.set(-18, 11, -15, "white_wool"), s.set(-18, 11, -14, "white_wool")
    for z in (-22, -7): s.set(-17, 4, z, "barrel[facing=up]"), s.set(-16, 4, z, "spruce_stairs[facing=west]"), s.set(-17, 5, z, "lantern")
    s.cottage(21, -24, 38, -5, 3, 2, ("stone_bricks", "stone_bricks", "cracked_stone_bricks"), "stripped_birch_log", "dark_prismarine_stairs", "dark_prismarine", ("polished_deepslate_stairs", "polished_deepslate"), door="w", axis="z", high=5, shutter=None)
    for i, z in enumerate((-22, -18, -10, -6)): s.flag(18, 4, z, 9, ("blue", "red", "green", "yellow")[i], 1, "stripped_birch_log"), s.box(18, 9, z, 18, 12, z, f"{('blue', 'red', 'green', 'yellow')[i]}_wool")
    for a, b, h in ((14, -26, 2), (15, -26, 1), (14, -27, 1), (-14, -27, 1), (-13, -26, 2), (-15, -26, 1)): s.box(a, 4, b, a, 3 + h, b, "barrel[facing=up]" if h > 1 else "chest[facing=south]")

    # the lane of storytellers: a stage, a library tower, festival carts, and the stone of a town that was taken
    s.box(-38, 3, 0, -24, 5, 11, "spruce_planks"), s.box(-39, 6, -1, -38, 16, 12, "red_wool"), s.box(-38, 6, -1, -26, 16, -1, "red_terracotta"), s.box(-38, 6, 12, -26, 16, 12, "red_terracotta"), s.box(-37, 6, 0, -24, 16, 11, "air")
    s.box(-39, 17, -2, -25, 17, 13, "dark_oak_planks"), s.box(-25, 14, -1, -25, 16, 12, "gold_block")
    for z in range(-1, 13):
        drop = round(3.4 * abs(COS((z - 5.5) * math.pi / 7)))
        s.box(-26, 13 - drop, z, -26, 16, z, "red_wool")
    s.box(-26, 6, -1, -25, 13, -1, "gold_block"), s.box(-26, 6, 12, -25, 13, 12, "gold_block"), s.cone(-32, 18, 5.5, 8, 7, ("dark_oak_planks", "red_terracotta")), s.box(-32, 25, 5, -32, 27, 5, "gold_block")
    s.box(-37, 6, 4, -37, 10, 7, "light_blue_wool"), s.ball(-37, 12, 9, 1.6, "yellow_wool"), s.set(-35, 6, 2, "oak_leaves[persistent=true]"), s.set(-35, 7, 2, "oak_leaves[persistent=true]")
    for z in (2, 5, 8): s.set(-24, 6, z, "lantern")
    for z in (1, 10): s.set(-23, 4, z, "spruce_stairs[facing=west]"), s.set(-23, 5, z, "air")
    for x in (-19, -16): [s.box(x, 4, a, x, 4, b, "spruce_stairs[facing=east]") for a, b in ((0, 1), (7, 11))]
    s.tower(33, 5, 6, 1, 22, ("bricks", "bricks", "granite"), "smooth_sandstone", ("purple_terracotta", "purpur_block"), 14)
    s.box(25, 3, 4, 31, 3, 6, PAVE), s.box(25, 4, 4, 30, 6, 6, "air"), [s.box(27, 4, z, 27, 7, z, "stripped_dark_oak_log") for z in (3, 7)], s.box(26, 8, 3, 27, 8, 7, "purpur_slab")
    for a in range(12): s.box(33 + 4 * COS(a * TAU / 12), 4, 5 + 4 * SIN(a * TAU / 12), 33 + 4 * COS(a * TAU / 12), 7, 5 + 4 * SIN(a * TAU / 12), "bookshelf") if abs(a - 6) > 1 else None
    s.set(33, 4, 5, "lectern[facing=west]"), s.set(33, 9, 5, "lantern[hanging=true]"), s.box(23, 4, 0, 24, 4, 1, "bookshelf"), s.set(23, 5, 0, "bookshelf"), s.set(24, 4, 9, "lectern[facing=west]")
    cart(s, 10, 9, 3, "pink", ("flowering_azalea", "azalea", "pink_wool", "yellow_wool"), "z"), cart(s, -10, 9, 3, "blue", ("birch_planks", "crafting_table", "cartography_table"), "z"), cart(s, 9, -35, 3, "orange", ("pumpkin", "melon", "hay_block"), "z"), cart(s, -9, -35, 3, "lime", ("moss_block", "flowering_azalea", "honeycomb_block"), "z")
    ax, az = 14, 19
    s.pad(ax, az, 3, s.g(ax, az), "polished_blackstone_bricks", room=6), s.box(ax, s.g(ax, az) + 1, az + 1, ax, s.g(ax, az) + 5, az + 1, "polished_blackstone"), s.box(ax - 1, s.g(ax, az) + 1, az + 1, ax + 1, s.g(ax, az) + 3, az + 1, "polished_blackstone"), s.set(ax, s.g(ax, az) + 6, az + 1, "amethyst_block")
    for q in (-2, 2): s.curve([(ax + q, s.g(ax, az), az + 1), (ax + q * 1.4, s.g(ax, az) + 3, az + 1)], ("amethyst_block", "purple_stained_glass"), .7, .4)

    # a carnival tent and a wyvern's roost, one each side of the court
    tx, tz = -39, 23
    ty = s.g(tx, tz)
    s.pad(tx, tz, 7, ty, ("packed_mud", "coarse_dirt"), room=20)
    for i in range(130):
        a = i * TAU / 130
        c = "red" if int(a * 14 / TAU) % 2 else "white"
        if abs(((a + math.pi) % TAU) - math.pi) > .42: s.box(tx + 6.6 * COS(a), ty + 1, tz + 6.6 * SIN(a), tx + 6.6 * COS(a), ty + 5, tz + 6.6 * SIN(a), f"{c}_wool")
        for k in range(11):
            r = 7.6 * (1 - k / 10) ** 1.35
            s.set(tx + r * COS(a), ty + 6 + k, tz + r * SIN(a), f"{c}_wool")
    s.box(tx, ty + 1, tz, tx, ty + 17, tz, "stripped_spruce_log"), s.flag(tx, ty + 17, tz, 3, "yellow", 4), s.set(tx + 1, ty + 5, tz, "lantern"), s.set(tx + 3, ty + 1, tz - 3, "note_block"), s.set(tx - 2, ty + 1, tz + 3, "barrel[facing=up]")
    s.box(tx + 6, ty + 1, tz - 1, tx + 8, ty + 4, tz + 1, "air")
    wx, wz = 41, 22
    wy = s.g(wx, wz)
    s.blob(wx + 2, wy + 3, wz, 5.5, ("stone", "andesite", "mossy_cobblestone"), 1.5, .25), s.disc(wx + 2, wy + 11, wz, 4.6, ("stripped_oak_wood", "hay_block", "stripped_dark_oak_wood")), s.disc(wx + 2, wy + 12, wz, 4.8, ("stripped_oak_wood", "hay_block", "stripped_dark_oak_wood"), 3.4)
    for a, c in ((0, "lime"), (2.1, "green"), (4.2, "cyan")): s.ball(wx + 2 + 1.7 * COS(a), wy + 13, wz + 1.7 * SIN(a), 1.2, f"{c}_terracotta" if c != "lime" else "lime_concrete")
    for x in range(wx - 9, wx - 4): s.set(x, s.g(x, wz + 6) + 1, wz + 6, "spruce_fence"), s.set(x, s.g(x, wz - 5) + 1, wz - 5, "spruce_fence")

    # the court of story gates round a lacrima that shows the way
    cy = 5
    s.level(-31, 25, 31, 53, cy, PAVE, "dirt")
    for x in range(-31, 32):
        for z in range(25, 54):
            d = math.hypot(x, z - 39)
            if x in (-31, 31) or z in (25, 53): s.set(x, cy, z, "polished_deepslate")
            elif 11 < d < 12.2: s.set(x, cy, z, "gold_block" if int(math.atan2(z - 39, x) * 8) % 2 else "polished_deepslate")
            elif d <= 11: s.set(x, cy, z, ("smooth_sandstone", "calcite", "smooth_sandstone"))
    gates = (("magnolia_guild_hall", "guild", -36, 39, "e"), ("kardia_cathedral", "cathedral", -30, 58, "n"), ("magnolia_square", "square", -10, 58, "n"),
             ("magnolia_central_avenue", "avenue", 10, 58, "n"), ("crocus_capital", "palace", 30, 58, "n"), ("domus_flau_arena", "arena", 36, 39, "w"))
    for pid, look, x, z, face in gates:
        for t in range(int(math.hypot(x, z - 39))):                       # a coloured vein from the lacrima to each gate
            u = 3 + t
            if u < math.hypot(x, z - 39) - 1: s.set(x * u / math.hypot(x, z - 39), cy, 39 + (z - 39) * u / math.hypot(x, z - 39), {"guild": "orange", "cathedral": "purple", "square": "lime", "avenue": "light_blue", "arena": "yellow", "palace": "pink"}[look] + "_concrete")
        ax_, az_ = {"n": (0, -1), "e": (1, 0), "w": (-1, 0)}[face]
        for side in range(-8, 9):                                        # level ground in front and under it
            for d in range(-4, 6):
                gx, gz = (x + side, z + d) if face == "n" else (x + d, z + side)
                front = d * (az_ or ax_) > 0
                if (gx, gz) in s.ground and (front and s.get(gx, cy, gz).split("_")[0] == "grass" or s.g(gx, gz) != cy): s.level(gx, gz, gx, gz, cy, PAVE if front else "grass_block", "dirt")
        story_gate(s, x, z, cy, face, look), ivy(s, x, z, cy, face)
        s.place(pid, x + ax_ * 2, cy + 1, z + az_ * 2, 6)
    s.disc(0, cy + 1, 39, 3.4, "polished_deepslate_slab", 2.4), s.disc(0, cy, 39, 2.4, "sea_lantern")
    for yy in range(1, 13):
        r = 2.1 * min(1, yy / 4) * min(1, (13.5 - yy) / 6)
        s.disc(0, cy + yy, 39, max(.4, r), ("light_blue_stained_glass", "blue_ice", "sea_lantern"))
    for i in range(48):
        a = i * TAU / 48
        s.set(4.2 * COS(a), cy + 8 + 1.7 * SIN(a), 39 + 4.2 * SIN(a), "gold_block"), s.set(3.2 * COS(a), cy + 11 - 1.3 * SIN(a), 39 + 3.2 * SIN(a), "gold_block")
    for x, z in ((-22, 29), (22, 29), (-22, 49), (22, 49), (-8, 28), (8, 28)): s.lamp(x, z, 4, cy)

    # light, trees and flowers
    for x, z in ((-5, -48), (5, -48), (-5, -38), (5, -38), (-12, -25), (12, -25), (-12, -3), (12, -3), (-5, 6), (5, 6), (-5, 16), (5, 16), (-20, -42), (27, -40), (20, 9), (-20, 13), (-30, 17), (30, 17)): s.lamp(x, z)
    keep = [(0, z, 7) for z in range(-66, 26, 6)] + [(0, -14, 20), (-30, -14, 17), (30, -14, 17), (-31, 5, 13), (33, 5, 12), (-39, 23, 11), (42, 22, 11), (40, -36, 10), (22, -49, 13), (-23, -48, 13), (-39, -43, 9), (0, 39, 34), (-36, 39, 13), (36, 39, 13), (-30, 58, 12), (-10, 58, 12), (10, 58, 12), (30, 58, 12), (14, 19, 6), (32, -42, 6), (21, 5, 12), (-21, 5, 9), (-8, 9, 7), (8, 9, 7)]
    s.grove(12, lambda x, z: s.bigtree(x, z, "cherry", s.r.randint(8, 11), 5, 1), 9, keep, lambda x, z: abs(x) < 46 and abs(z) < 62), s.grove(12, lambda x, z: s.bigtree(x, z, "oak", s.r.randint(8, 12), 5, 1), 8, keep, lambda x, z: abs(x) < 46 and abs(z) < 62)
    s.garden(("poppy", "dandelion", "cornflower", "oxeye_daisy", "pink_tulip", "orange_tulip"), .75)

    for x in (-6, 6): s.pad(x, 9, 1.5, 3, PAVE, room=3)
    s.place("quest_village", 0, 4, -46, 6)
    P = lambda who, x, z, yaw: s.person(who, x, s.g(x, z) + 1, z, yaw)
    P("job_board_clerk", 3, -21, 180), P("guild_bounty_warden", -3, -21, 180)                               # the board, first thing in sight
    P("guild_master", -14, -14, -90), P("guild_barkeep", -14, -9, -90), P("worried_boy", -14, -19, -90)      # in front of the inn
    P("s_class_trial_proctor", 15, -14, 90), P("guild_alliance_envoy", 15, -20, 90), P("guild_master_envoy", 15, -8, 90)      # and of the envoys' hall
    P("guild_quartermaster", 12, -27, 135), P("guild_scout", -11, -27, -135)
    P("guild_trainer", -16, -44, 0), P("trial_master", -24, -44, 0), P("forest_saint", -33, -40, -90)
    P("lacrima_smith", 28, -44, 0), P("celestial_mage_ally", 32, -36, 90)
    P("theatre_owner", -21, 5, -90), P("author_son", 23, 7, 90), P("worried_archivist", 23, 3, 90)
    P("town_festival_steward", 6, 9, 90), P("magnolia_town_planner", -6, 9, -90), P("anima_survivor", 14, 18, 180)
    P("carnival_barker", -30, 23, -90), P("wyvern_ranch_keeper", 33, 22, 90), P("games_herald", 24, 34, 90)
    return s
