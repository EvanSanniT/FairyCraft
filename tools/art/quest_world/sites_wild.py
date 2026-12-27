"""Wild places, ruins and hideouts of the quest world."""
import math

import numpy as np

from kit import Site

SITES = {}
STONE = ("stone_bricks", "stone_bricks", "stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks")
MOSSY = ("mossy_stone_bricks", "stone_bricks", "mossy_cobblestone", "cracked_stone_bricks", "mossy_stone_bricks")
ROAD = ("dirt_path", "dirt_path", "coarse_dirt", "gravel")
COS, SIN, TAU = math.cos, math.sin, math.tau


def site(f):
    SITES[f.__name__] = f
    return f


def shard(s, x, y, z, a, lean, length, r, blocks):
    """A crystal growing out of the ground towards angle a: thick at the foot, a point at the end."""
    tip = (x + length * lean * COS(a), y + length * math.sqrt(max(0, 1 - lean * lean)), z + length * lean * SIN(a))
    s.curve([(x, y - 2, z), tip], blocks, r, .4)


def rune_ring(s, x, y, z, r, line, glow, spokes=8, only_solid=False):
    """A magic circle set into the floor: two rings, a star between them and lit runes."""
    put = lambda px, pz, b: s.set(px, y, pz, b) if not only_solid or s.solid(px, y, pz) else None
    for q in (r, r - 3, r * .35):
        for i in range(int(q * 9)): put(x + q * COS(i * TAU / int(q * 9)), z + q * SIN(i * TAU / int(q * 9)), line)
    for i in range(spokes):
        a, b = i * TAU / spokes, (i + 3) * TAU / spokes
        for k in range(int(r * 4)):
            t = k / (r * 4)
            put(x + (r - 3) * (COS(a) * (1 - t) + COS(b) * t), z + (r - 3) * (SIN(a) * (1 - t) + SIN(b) * t), line)
        put(x + (r - 1.5) * COS(a + .2), z + (r - 1.5) * SIN(a + .2), glow), put(x + (r - 1.5) * COS(a), z + (r - 1.5) * SIN(a), glow)


def arch(s, x0, z0, x1, z1, y, h, b, r=1.0):
    """A pointed arch between two feet."""
    mx, mz = (x0 + x1) / 2, (z0 + z1) / 2
    s.curve([(x0, y, z0), (x0, y + h * .5, z0), (x0 + (mx - x0) * .35, y + h * .82, z0 + (mz - z0) * .35), (mx, y + h, mz)], b, r)
    s.curve([(x1, y, z1), (x1, y + h * .5, z1), (x1 + (mx - x1) * .35, y + h * .82, z1 + (mz - z1) * .35), (mx, y + h, mz)], b, r)


def crates(s, x, z, y=None, n=5, things=("barrel[facing=up]", "spruce_planks", "barrel[facing=east]", "oak_planks", "hay_block")):
    y = s.g(x, z) if y is None else y
    for i in range(n):
        a, b = s.r.randint(-1, 1), s.r.randint(-1, 1)
        h = y + 1
        while s.solid(x + a, h, z + b) and h < y + 3: h += 1
        s.set(x + a, h, z + b, things)


@site
def worth_woodsea():
    """Worth Woodsea: trees as tall as towers over a drowned-in-moss old city, black roots arching over the road, and a
    sealed cave shrine whose purple light has got into the ground."""
    s = Site("worth_woodsea", "The Deepwood", (98, 98), 76, 29)
    s.isle(78, 5, 5, .2, hills=[(0, -48, 32, 26, .55), (-54, 16, 22, 12, .4), (56, -6, 22, 14, .5)], flats=[(0, 14, 17, 5)], stacks=8,
           top=("podzol", "moss_block", "grass_block", "moss_block", "podzol"), rock=("deepslate", "tuff", "deepslate", "cobbled_deepslate"), beach=("gravel", "coarse_dirt", "gravel"))
    GLOW = ("purple_stained_glass", "crying_obsidian", "amethyst_block")
    n = s.fbm(9, 91, 2)
    for (x, z), h in list(s.ground.items()):                            # veins of purple light in the ground, thicker near the shrine
        if h > 1 and abs(n[z + s.hz, x + s.hx]) < .05 * max(0, 1 - math.hypot(x, z + 30) / 60): s.set(x, h, z, GLOW)
    # the old city: a ring of broken pillars, half walls and a stair up to the shrine
    s.disc(0, 5, 14, 16, ("mossy_stone_bricks", "stone_bricks", "moss_block", "cracked_stone_bricks", "mossy_cobblestone")), rune_ring(s, 0, 5, 14, 14, "chiseled_deepslate", "crying_obsidian")
    for i in range(14):
        a = i * TAU / 14 + .22
        x, z = round(19 * COS(a)), round(14 + 19 * SIN(a))
        if abs(x) < 6: continue
        h = s.r.choice((4, 7, 13, 13, 16))
        s.cyl(x, 3, 5, z, 2.4, MOSSY), s.cyl(x, 6, 5 + h, z, 1.5, ("deepslate_bricks", "mossy_stone_bricks", "polished_deepslate"))
        if h > 12: s.disc(x, 6 + h, z, 2.4, "chiseled_deepslate"), s.set(x, 7 + h, z, "soul_lantern")
        else: s.curve([(x + 3, 6, z + 2), (x + 3 + 5 * COS(a), 6, z + 2 + 5 * SIN(a))], MOSSY, 1.3)
    for x, z, w, d in ((-40, -8, 8, 6), (38, 22, 7, 8), (-34, 40, 7, 6), (30, 50, 8, 5), (44, -34, 6, 6), (-20, -26, 6, 5)):   # roofless houses
        y = s.g(x, z)
        for px in range(x - w, x + w + 1):
            for pz in range(z - d, z + d + 1):
                e = px in (x - w, x + w) or pz in (z - d, z + d)
                s.set(px, y, pz, ("mossy_stone_bricks", "moss_block", "cobblestone"))
                if e and not (abs(px - x) < 2 and pz > z):
                    top = 7 + 6 * n[pz + s.hz, px + s.hx]
                    s.box(px, s.g(px, pz) - 1, pz, px, y + top, pz, MOSSY)
                    if (px + pz) % 5 == 0 and top > 6: s.box(px, y + 3, pz, px, y + 4, pz, "air")
                elif not e: s.box(px, y + 1, pz, px, y + 8, pz, "air")
        s.set(x, y + 1, z, "soul_lantern")
    # the shrine: a black mouth in the hill, a stair, chains over a crack that glows
    y, zz = 5, -6
    s.ledge([(0, 5 + max(0, -z - 6) // 2, z) for z in range(-2, -33, -1)], ("deepslate_tiles", "cracked_deepslate_tiles", "mossy_stone_bricks"), 3.4, 12, "cobbled_deepslate")
    s.cyl(0, 19, 36, -40, 11, "air"), s.ball(0, 30, -40, 12, "air", squash=.8), s.disc(0, 18, -40, 12, ("deepslate_tiles", "polished_deepslate", "cracked_deepslate_tiles")), s.cyl(0, 14, 17, -40, 12, "deepslate")
    s.ledge([(0, 18, z) for z in range(-26, -34, -1)], "deepslate_tiles", 3.4, 9, "cobbled_deepslate")
    for q in (-1, 1): s.curve([(q * 7, 14, -26), (q * 8, 24, -26), (q * 5, 33, -26), (0, 36, -26)], ("polished_deepslate", "deepslate_bricks"), 1.8), s.set(q * 5, 20, -25, "soul_lantern"), s.set(q * 5, 19, -25, "polished_deepslate")
    s.ball(0, 33, -26, 2, "crying_obsidian"), rune_ring(s, 0, 18, -40, 10, "chiseled_deepslate", "crying_obsidian")
    s.box(-2, 19, -48, 2, 27, -46, "obsidian"), s.box(-1, 20, -46, 1, 26, -46, "purple_stained_glass"), s.box(-1, 20, -47, 1, 26, -47, "shroomlight")
    for q in (-1, 1):
        for h in (22, 26): s.line((q * 3, h, -46), (q * 9, h + 5, -38), "chain")
    # trees like towers, roots over the road, lit mushrooms
    keep = [(0, 14, 23), (0, -18, 9), (0, -40, 15), (0, 50, 7), (0, 70, 7), (-40, -8, 11), (38, 22, 11), (-34, 40, 10), (30, 50, 11), (44, -34, 9), (-20, -26, 9)]
    big = s.grove(15, lambda x, z: s.bigtree(x, z, "dark_oak", s.r.randint(26, 38), s.r.randint(11, 15), 3, vines=.8), 19, keep, r=2)
    for q in (-1, 1):
        for z in (34, 46, 57): s.curve([(q * 9, 2, z + q), (q * 6, 11, z), (0, 14 - (z % 3), z - q), (-q * 7, 9, z), (-q * 10, 2, z + 2)], "dark_oak_wood", 1.7, .7) if z % 2 == (q > 0) else None
    s.grove(26, lambda x, z: s.bigtree(x, z, s.r.choice(("dark_oak", "mangrove")), s.r.randint(9, 14), 5, 1), 9, keep)

    def shroom(x, z):
        h, y = s.r.randint(3, 7), s.g(x, z)
        s.box(x, y + 1, z, x, y + h, z, "mushroom_stem"), s.disc(x, y + h + 1, z, 2.3, ("purple_wool", "magenta_terracotta")), s.disc(x, y + h, z, 3, ("purple_wool", "purple_terracotta"), 2), s.set(x + 1, y + h, z, "shroomlight")
    s.grove(16, shroom, 8, keep, r=1), s.boulders(14, ("mossy_cobblestone", "tuff", "moss_block"), keep=keep)
    s.path([(0, 78), (2, 52), (0, 30)], ("coarse_dirt", "mossy_cobblestone", "gravel", "podzol"), 2.4)
    s.garden(("allium", "blue_orchid", "red_mushroom", "brown_mushroom"), .6, bush=("dark_oak_leaves", "azalea_leaves"))
    s.place("worth_woodsea", 0, 6, 14, 14), s.person("guild_alliance_envoy", 3, 6, 17, 180)
    s.dock(wood="dark_oak")
    return s


@site
def windmill_hall():
    """The shrunken guild's hall in X791: a patched old barn of a hall under a great creaking windmill, with wheat, sheep walls and a stream."""
    s = Site("windmill_hall", "The Windmill Hall", (78, 76), 66, 33)
    s.isle(56, 4, 35, .16, hills=[(22, -22, 24, 12, .2), (-38, -20, 18, 9, .3)], flats=[(-26, -8, 8, 24, 4), (22, -22, 9, 15)], stacks=6)
    # the hall: wide, low, patched roof, a leaning sign
    s.cottage(-24, -6, 4, 9, 4, 2, "white_terracotta", "spruce_log", "spruce_stairs", "spruce_planks", ("dark_oak_stairs", "dark_oak_planks"), jetty=False, high=5)
    for x, y, z in ((-18, 17, 11), (-6, 19, 10), (-12, 21, 9), (0, 16, 11), (-20, 20, -6)):     # patches nailed on the roof
        for a in range(3):
            for b in range(3):
                h = next((h for h in range(38, 8, -1) if s.solid(x + a, h, z + b)), None)
                if h: s.set(x + a, h, z + b, "birch_planks" if (x + y) % 2 else "oak_planks")
    s.box(-14, 9, 11, -6, 13, 11, "dark_oak_planks"), s.box(-13, 10, 12, -7, 12, 12, "orange_terracotta"), s.box(-11, 11, 12, -9, 11, 12, "gold_block"), s.box(-10, 13, 12, -10, 13, 12, "gold_block")
    s.box(-15, 9, 11, -15, 14, 11, "spruce_fence"), s.box(-5, 8, 11, -5, 13, 11, "spruce_fence")
    s.box(-22, 5, -3, -18, 5, -3, "spruce_slab"), [s.box(x, 5, 3, x + 2, 5, 3, "spruce_slab") for x in (-20, -14, -3)], s.box(-1, 5, -4, 2, 6, -4, "bookshelf"), crates(s, 2, 6, 4)
    # the windmill on its hill: tapering tower, wooden cap, four lattice sails
    wx, wz, B = 22, -22, 15
    for i in range(31):
        q = 7.5 - i * .1
        s.disc(wx, B + i, wz, q, ("cobblestone", "stone_bricks", "andesite", "mossy_cobblestone") if i < 6 else ("white_terracotta", "white_terracotta", "calcite") if i % 10 else "spruce_planks", q - 1.5), s.disc(wx, B + i, wz, q - 1.5, "air" if i % 10 else "spruce_planks")
    for i in range(3):
        for a in (0, 1.57, 3.14, 4.71):
            for q in (0, 1, 2): s.box(wx + (7.2 - i - q) * COS(a), B + 4 + i * 10, wz + (7.2 - i - q) * SIN(a), wx + (7.2 - i - q) * COS(a), B + 6 + i * 10, wz + (7.2 - i - q) * SIN(a), "yellow_stained_glass" if q else "air") if i or a != 1.57 else None
    s.disc(wx, B + 13, wz, 9.6, "spruce_planks", 6), s.disc(wx, B + 14, wz, 9.6, "spruce_fence", 8.7)
    s.box(wx - 1, B + 1, wz + 4, wx + 1, B + 3, wz + 9, "air"), s.box(wx - 1, B, wz + 4, wx + 1, B, wz + 9, "spruce_planks"), s.box(wx - 2, B + 4, wz + 7, wx + 2, B + 4, wz + 9, "spruce_slab")
    for i in range(10): s.disc(wx, B + 31 + i, wz, 7.4 * (1 - (i / 10) ** 1.6) + .4, ("dark_oak_planks", "spruce_planks"))
    s.box(wx, B + 41, wz, wx, B + 44, wz, "gold_block")
    hub = (wx, B + 30, wz + 10)
    s.line((wx, B + 30, wz), hub, "stripped_spruce_wood", 1.2), s.ball(*hub, 2, "dark_oak_wood")
    for k in range(4):
        a = k * TAU / 4 + .42
        ux, uy, vx, vy = COS(a), SIN(a), -SIN(a), COS(a)
        s.line(hub, (hub[0] + 24 * ux, hub[1] + 24 * uy, hub[2]), "stripped_spruce_wood")
        for t in range(10, 49):
            for w in range(0, 13):
                e = t % 12 in (0, 1) or w in (0, 12)
                torn = (t * 7 + w * 5 + k * 3) % 41 < 3 and not e
                if not torn: s.set(hub[0] + t / 2 * ux + w / 2 * vx, hub[1] + t / 2 * uy + w / 2 * vy, hub[2] + 1 if e else hub[2], "stripped_spruce_wood" if e else ("white_wool", "white_wool", "light_gray_wool"))
    # wheat in strips with stone walls, scarecrow, hay
    for x0, z0, x1, z1 in ((-46, 8, -31, 26), (12, 8, 30, 26), (14, 30, 28, 42)):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                y = s.g(x, z, 0)
                if y < 2: continue
                e = x in (x0, x1) or z in (z0, z1)
                if e: s.set(x, y + 1, z, "mossy_cobblestone_wall") if not (abs(x - (x0 + x1) // 2) < 2) else None
                else: s.set(x, y, z, "farmland[moisture=7]" if (x - x0) % 6 else "water") if s.g(x + 1, z) >= y and s.g(x - 1, z) >= y and s.g(x, z + 1) >= y and s.g(x, z - 1) >= y else None; s.set(x, y + 1, z, ("wheat[age=7]", "wheat[age=7]", "wheat[age=6]")) if (x - x0) % 6 and s.get(x, y, z).startswith("farmland") else None
        cx, cz = (x0 + x1) // 2, (z0 + z1) // 2
        y = s.g(cx, cz, 0)
        if y > 1: s.set(cx, y, cz, "dirt"), s.box(cx, y + 1, cz, cx, y + 3, cz, "spruce_fence"), s.box(cx - 1, y + 3, cz, cx + 1, y + 3, cz, "hay_block"), s.set(cx, y + 4, cz, "carved_pumpkin[facing=south]")
    s.grove(7, lambda x, z: s.cyl(x, s.g(x, z) + 1, s.g(x, z) + 2, z, 1.5, "hay_block[axis=y]"), 10, [(-10, 8, 26), (22, -22, 13), (0, 40, 7)])
    for x in (-32, -29, -26): s.box(x, s.g(x, 2) + 1, 2, x, s.g(x, 2) + 4, 2, "spruce_fence") if x != -29 else [s.set(x + q, s.g(x, 2) + 4, 2, "chain[axis=x]") or s.set(x + q, s.g(x, 2) + 3, 2, c) for q, c in ((-2, "white_wool"), (-1, "light_blue_wool"), (0, "white_wool"), (1, "orange_wool"), (2, "white_wool"))]     # washing
    s.ledge([(22 - 14 * COS(i / 60 * 1.57), round(5 + 10 * i / 60), -2 - 10 * SIN(i / 60 * 1.57)) for i in range(61)], ROAD, 1.8, 6, "dirt")
    keep = [(-10, 4, 24), (22, -22, 14), (12, -6, 9), (0, 40, 7), (-38, 17, 13), (21, 17, 13), (21, 36, 11)]
    s.path([(0, 60), (0, 26), (-10, 14)], ROAD, 1.8), s.path([(0, 24), (8, -2)], ROAD, 1.6), [s.lamp(x, z) for x, z in ((-16, 16), (4, 15), (3, 34))]
    s.grove(12, lambda x, z: s.bigtree(x, z, "oak", s.r.randint(10, 14), 6, 1.1), 11, keep), s.grove(5, lambda x, z: s.bigtree(x, z, "birch", 11, 4, .7), 9, keep), s.boulders(7, keep=keep)
    s.garden(("cornflower", "poppy", "dandelion", "oxeye_daisy"), .7)
    s.boat(-14, 58, 1, "orange", .7) if s.g(-14, 58, -9) < -1 else None
    s.place("magnolia_windmill_hall", -10, 5, 16, 14), s.person("seven_years_caretaker", -6, 5, 14, 0)
    s.dock()
    s.a[:, s.hz - 24:s.hz + 25, :s.hx - 57] = s.a[:, :, :s.hx - 62] = 0    # on the hub the east bridge comes ashore here
    return s


@site
def twilight_ogre():
    """The debt collectors' stronghold: a hall whose whole front is an ogre's roaring face, horns over the roof, spiked walls, chained coin chests."""
    s = Site("twilight_ogre", "Twilight Ogre's Hall", (76, 76), 70, 35)
    s.isle(56, 4, 47, .18, hills=[(-34, -34, 20, 18, .7), (36, -34, 20, 22, .7)], flats=[(-34, -36, 34, 34, 4)], stacks=8, top=("coarse_dirt", "grass_block", "gravel", "podzol"), rock=("deepslate", "tuff", "blackstone", "deepslate"), beach=("gravel", "tuff", "gravel"))
    W, D, H = ("dark_oak_planks", "dark_oak_planks", "spruce_planks"), ("blackstone", "polished_blackstone_bricks", "cracked_polished_blackstone_bricks"), 20
    s.box(-34, 4, -36, 34, 4, 34, ("cobbled_deepslate", "gravel", "tuff", "coarse_dirt"))
    s.box(-20, 2, -32, 20, 4, 4, D), s.box(-19, 5, -31, 19, 4 + H, 3, "air"), s.walls(-20, 5, -32, 20, 4 + H, 4, W), s.walls(-20, 5, -32, 20, 8, 4, D)
    for z in range(-32, 5, 6):
        for q in (-1, 1): s.box(q * 21, 3, z, q * 22, 4 + H - 4, z + 1, "polished_blackstone_bricks"), s.curve([(q * 22, 20, z), (q * 26, 25, z), (q * 27, 31, z)], "bone_block", 1, .4), s.box(q * 20, 11, z + 3, q * 20, 14, z + 4, "red_stained_glass")
    s.pitched(-20, -32, 20, 4, 5 + H, "deepslate_tile_stairs", "deepslate_tiles", ("polished_blackstone_brick_stairs", "polished_blackstone_bricks"), "z", 3, W)
    for z in range(-34, 7, 5): s.curve([(0, 45, z), (0, 49, z), (0, 52, z + 2)], ("polished_blackstone", "iron_block"), 1, .4)
    # the face on the front gable (z 4..11): skin, brow, eyes, nose, fanged mouth that is the door
    f = 6
    X, Z = s.XZ
    for y in range(5, 42):
        for x in range(-19, 20):
            t = (y - 24) / 19
            if abs(x) > 19 * (1 - abs(t) ** 3) ** .5 if abs(t) < 1 else True: continue
            bulge = 5 * math.sqrt(max(0, 1 - (x / 20) ** 2 - t * t * .8))
            for z in range(4, round(f + bulge)): s.set(x, y, z, ("green_terracotta", "green_terracotta", "lime_terracotta") if (x * x + y * 3) % 11 else "moss_block")
            m = (x / 13) ** 2 + ((y - 12) / 9) ** 2
            if m < 1: s.box(x, y, 3, x, y, f + 9, "air")
            elif m < 1.35: s.box(x, y, 4, x, y, f + bulge + 1, ("red_terracotta", "brown_terracotta"))
    for x in range(-11, 12, 3):                                         # teeth
        n = 5 - abs(x) // 4
        if abs(x) > 3: s.curve([(x, 5, f + 5), (x, 5 + n, f + 5.5)], "bone_block", 1, .4)
        s.curve([(x, 21 - abs(x) * abs(x) // 24, f + 5), (x, 15 + abs(x) // 3, f + 5.5)], "bone_block", 1, .4)
    for q in (-1, 1):
        s.curve([(q * 11, 4, f + 6), (q * 12, 14, f + 8), (q * 11, 22, f + 9)], "bone_block", 1.9, .5)                    # tusks
        s.ball(q * 8, 29, f + 3, 3.6, "black_concrete"), s.ball(q * 8, 29, f + 4.6, 2.6, "shroomlight"), s.ball(q * 7.6, 29, f + 6.4, 1.2, "red_concrete")
        s.curve([(q * 2, 31, f + 7), (q * 8, 34, f + 6), (q * 15, 36, f + 2)], ("green_terracotta", "moss_block"), 2, 1.2)     # angry brows
        s.curve([(q * 14, 38, 5), (q * 24, 42, 4), (q * 29, 52, 3), (q * 25, 62, 5)], ("bone_block", "bone_block", "smooth_sandstone"), 3.4, .5)       # horns
        s.curve([(q * 18, 28, 5), (q * 26, 32, 4)], "green_terracotta", 2.6, .6), s.set(q * 25, 29, 4, "gold_block"), s.set(q * 25, 28, 4, "gold_block")
        s.curve([(q * 6, 41, 6), (q * 9, 47, 5), (q * 7, 52, 6)], "black_wool", 1.8, .5)
    s.ball(0, 25, f + 6, 2.8, "green_terracotta"), s.set(-1, 23, f + 8, "black_concrete"), s.set(1, 23, f + 8, "black_concrete"), s.curve([(-2, 22, f + 8), (0, 20, f + 9), (2, 22, f + 8)], "gold_block", .5)
    s.box(-3, 4, 0, 3, 4, 22, "red_terracotta"), s.box(-3, 5, 2, 3, 10, 16, "air")
    s.ledge([(0, 4, z) for z in range(4, 22)], "red_terracotta", 1, 6)
    # inside: long tables, a throne on a heap of coin, braziers
    for q in (-1, 1): s.box(q * 9, 5, -22, q * 11, 5, -4, "dark_oak_slab[type=top]"), [s.set(q * 10, 6, z, "lantern") for z in (-20, -13, -6)], [s.box(q * 15, 5, z, q * 15, 16, z, "dark_oak_log") for z in range(-28, 0, 7)]
    s.blob(0, 5, -27, 8, ("gold_block", "raw_gold_block", "gold_block", "yellow_terracotta"), .4, .2), s.box(-2, 5, -28, 2, 9, -26, "polished_blackstone"), s.box(-1, 9, -26, 1, 9, -26, "red_wool"), s.box(-2, 9, -28, 2, 16, -28, "polished_blackstone"), [s.curve([(q * 2, 16, -28), (q * 4, 20, -28)], "bone_block", .8, .4) for q in (-1, 1)]
    for z in (-24, -12, 0): s.set(0, 5 + H, z, "chain"), s.set(0, 4 + H, z, "lantern[hanging=true]"), s.box(-20, 5 + H, z, 20, 5 + H, z, "dark_oak_log[axis=x]")
    # the yard: spiked log wall, gate towers, braziers, cages
    for i in range(-34, 35, 2):
        for x, z, dx, dz in ((i, 34, 0, 1), (i, -36, 0, -1), (-34, i, -1, 0), (34, i, 1, 0)):
            if z == 34 and abs(i) < 6: continue
            h = 10 + i % 3
            s.box(x, 1, z, x, h, z, "dark_oak_log"), s.box(x + abs(dz), 1, z + abs(dx), x + abs(dz), h - 2, z + abs(dx), "stripped_dark_oak_log"), s.set(x, h + 1, z, "pointed_dripstone[vertical_direction=up,thickness=tip]")
            if i % 6 == 0: s.curve([(x, 4, z), (x + dx * 4, 9, z + dz * 4)], "stripped_spruce_wood", .8, .4)
    for q in (-1, 1):
        x = q * 9
        s.box(x - 3, 2, 31, x + 3, 16, 37, W), s.walls(x - 3, 5, 31, x + 3, 5, 37, D), s.box(x - 4, 16, 30, x + 4, 16, 38, "dark_oak_planks"), s.walls(x - 4, 17, 30, x + 4, 17, 38, "polished_blackstone_brick_wall"), [s.curve([(x + a * 4, 16, 34 + b * 4), (x + a * 6, 23, 34 + b * 6)], "bone_block", 1, .4) for a in (-1, 1) for b in (-1, 1)], s.set(x, 17, 34, "campfire[lit=true]"), s.box(x - 1, 8, 38, x + 1, 13, 38, "red_wool"), s.box(x, 9, 38, x, 12, 38, "black_wool")
        for z in (14, 26): s.cyl(q * 14, 5, 7, z, 1.6, "polished_blackstone"), s.disc(q * 14, 8, z, 2.4, "polished_blackstone_bricks"), s.disc(q * 14, 9, z, 1.4, "netherrack"), s.disc(q * 14, 10, z, 1.2, "campfire[lit=true]")
    s.box(-5, 15, 33, 5, 15, 35, "dark_oak_planks"), s.box(-5, 4, 28, 5, 4, 42, ("cobbled_deepslate", "gravel")), s.box(-5, 5, 30, 5, 14, 42, "air")
    for x, z in ((-26, 20), (26, 20), (-26, 8), (27, 6)): s.box(x - 2, 5, z - 2, x + 2, 5, z + 2, "dark_oak_planks"), s.box(x - 2, 6, z - 2, x + 2, 8, z + 2, "iron_bars"), s.box(x - 1, 6, z - 1, x + 1, 8, z + 1, "air"), s.box(x - 2, 9, z - 2, x + 2, 9, z + 2, "polished_blackstone_brick_slab"), s.set(x, 6, z, ("gold_block", "barrel[facing=up]"))
    for x, z in ((-20, 28), (22, 28), (-29, -2), (28, -6)): crates(s, x, z, 4, 7)
    keep = [(0, 0, 40), (0, 48, 7)]
    s.path([(0, 40), (0, 62)], ROAD, 2), s.grove(12, lambda x, z: s.bigtree(x, z, "dead", s.r.randint(9, 14), 5, 1), 8, keep, r=1), s.grove(7, lambda x, z: s.fir(x, z, s.r.randint(14, 20)), 8, keep, r=1), s.boulders(10, ("blackstone", "tuff", "deepslate"), keep=keep)
    s.garden(("dead_bush",), .4)
    s.place("twilight_ogre_hall", 0, 5, 22, 11)
    s.dock(wood="dark_oak")
    return s


@site
def councillor_house():
    """A retired councillor's hideaway: a rambling cottage, a glasshouse, vine terraces, a lily pond with a bridge and a little star tower."""
    s = Site("councillor_house", "The Councillor's House", (74, 74), 56, 41)
    s.isle(54, 4, 71, .16, hills=[(-22, -34, 30, 18, .3), (34, -20, 16, 10, .3)], flats=[(-14, -14, 22, 26, 5)], stacks=6)
    s.cottage(-10, -10, 8, 2, 5, 2, "white_terracotta", "stripped_dark_oak_log", "dark_prismarine_stairs", "dark_prismarine", ("dark_oak_stairs", "dark_oak_planks"), high=4)
    s.cottage(8, -14, 18, -2, 5, 1, "calcite", "dark_oak_log", "dark_prismarine_stairs", "dark_prismarine", ("dark_oak_stairs", "dark_oak_planks"), axis="z", door="s", chimney=False)
    # star tower with an open dome and a brass telescope
    s.tower(-18, -8, 5, 4, 26, ("stone_bricks", "stone_bricks", "andesite"), "smooth_quartz", None, 0, flare=1.6), s.ball(-18, 29, -8, 6, ("oxidized_copper", "weathered_copper", "oxidized_copper"), 4.6)
    s.box(-20, 28, -8, -17, 36, -1, "air"), s.curve([(-18, 28, -9), (-18, 37, 1)], ("copper_block", "gold_block"), 1.4), s.set(-18, 38, 2, "light_blue_stained_glass")
    # glasshouse
    s.box(-13, 4, 12, -3, 4, 24, "moss_block"), s.walls(-13, 5, 12, -3, 5, 24, "stone_bricks")
    for z in range(12, 25):
        for i in range(61):
            a = i * math.pi / 60
            s.set(-8 + 5.4 * COS(a), 6 + 6.4 * SIN(a), z, "stripped_birch_wood" if z % 4 == 0 or i == 30 else "glass")
        s.box(-13, 6, z, -13, 6, z, "glass"), s.box(-3, 6, z, -3, 6, z, "glass")
    for z in (12, 24):
        for x in range(-12, -3):
            for y in range(6, 12):
                if ((x + 8) / 5.2) ** 2 + ((y - 6) / 6.2) ** 2 < 1: s.set(x, y, z, "glass" if x % 3 else "stripped_birch_wood")
    s.box(-9, 5, 24, -7, 8, 24, "air"), s.box(-9, 4, 24, -7, 4, 26, "stone_bricks")
    for x in (-11, -5): [s.set(x, 5, z, ("flowering_azalea", "azalea", "blue_orchid", "allium", "pink_tulip")) for z in range(14, 23)]
    s.box(-9, 4, 13, -7, 4, 23, "gravel"), s.set(-8, 11, 18, "lantern[hanging=true]")
    # terraces of vines up the hill
    for k in range(6):
        for (x, z), h in list(s.ground.items()):
            if h == 8 + k * 2 and -46 < x < 4 and z < -18 and s.free_ground(x, z, 1) and (x + 100) % 3 == 0: s.box(x, h + 1, z, x, h + 2, z, "spruce_fence" if x % 6 == 0 else "azalea_leaves[persistent=true]"), s.set(x, h + 3, z, "purple_wool" if (x * 7 + z) % 5 == 0 else "oak_leaves[persistent=true]")
    # the pond, a red bridge, lilies, a gazebo
    n = s.fbm(12, 5)
    for x in range(14, 40):
        for z in range(4, 32):
            e = math.hypot((x - 27) / 11, (z - 18) / 11) + n[z + s.hz, x + s.hx] * .12
            if e < 1.25 and s.g(x, z) > 0:
                s.box(x, 6, z, x, 14, z, "air"), s.box(x, -4, z, x, 4, z, "stone")
                s.set(x, 5, z, ("stone", "mossy_cobblestone", "grass_block") if e > 1 else "water"), s.ground.__setitem__((x, z), 5)
                if e < 1: s.box(x, 3, z, x, 4, z, "water"), s.set(x, 2, z, ("clay", "gravel")), s.set(x, 6, z, "lily_pad") if s.r.random() < .1 else None
    for z in range(5, 32):
        y = 5 + round(3 * SIN(max(0, min(1, (z - 5) / 26)) * math.pi))
        for x in (26, 27, 28): s.set(x, y, z, "crimson_planks"), s.box(x, y + 1, z, x, y + 4, z, "air")
        for x in (25, 29): s.set(x, y, z, "crimson_planks"), s.set(x, y + 1, z, "crimson_fence"), s.set(x, y + 2, z, "lantern") if z % 8 == 2 else None
    s.disc(4, 5, 34, 5, "smooth_quartz"), [s.box(4 + 4.4 * COS(i * 1.047), 6, 34 + 4.4 * SIN(i * 1.047), 4 + 4.4 * COS(i * 1.047), 10, 34 + 4.4 * SIN(i * 1.047), "birch_fence") for i in range(6)], s.cone(4, 11, 34, 6, 5, "dark_prismarine", True), s.set(4, 10, 34, "lantern[hanging=true]"), s.set(4, 6, 34, "smooth_quartz_slab"), s.cyl(4, 1, 4, 34, 5, "stone_bricks")
    for x in range(-14, 23):                                            # low garden wall
        for z in range(-14, 30):
            if (x in (-23, 22) or z == 29) and abs(x) > 2 and s.get(x, s.g(x, z) + 1, z) == "air" and s.get(x, s.g(x, z), z) != "water": s.set(x, s.g(x, z) + 1, z, "mossy_cobblestone_wall")
    s.path([(0, 60), (0, 28), (0, 4)], ("gravel", "stone_bricks", "mossy_cobblestone", "dirt_path"), 1.7), s.path([(0, 8), (13, 0)], ("gravel", "dirt_path"), 1.3), s.path([(0, 26), (26, 33)], ("gravel", "dirt_path"), 1.3)
    s.curve([(-3, 5, 29), (-3, 10, 29), (0, 12, 29), (3, 10, 29), (3, 5, 29)], ("flowering_azalea_leaves[persistent=true]", "azalea_leaves[persistent=true]"), 1), s.box(-1, 6, 28, 1, 9, 30, "air")
    [s.lamp(x, z) for x, z in ((-3, 12), (4, 20), (-4, 34))], s.box(5, 6, 7, 8, 6, 7, "spruce_stairs[facing=north]"), s.box(11, 6, 5, 11, 6, 8, "barrel[facing=up]")
    keep = [(0, 6, 22), (27, 18, 16), (0, 44, 6), (-8, 18, 10), (4, 34, 9), (-18, -8, 9), (13, -8, 10)]
    s.grove(9, lambda x, z: s.bigtree(x, z, "cherry", s.r.randint(9, 13), 6, 1.1), 11, keep), s.grove(9, lambda x, z: s.bigtree(x, z, "oak", s.r.randint(10, 14), 6, 1.1), 10, keep), s.boulders(6, keep=keep)
    s.garden(("cornflower", "allium", "pink_tulip", "oxeye_daisy", "poppy"), .9)
    s.place("councillor_house", 0, 6, 10, 12), s.person("last_council_survivor", 2, 6, 7, 0)
    s.dock()
    return s


@site
def face_canyon():
    """A dry, pale canyon where the first Face stands: a stone head as tall as a tower rising out of the rock, eyes shut, marks faintly lit."""
    s = Site("face_canyon", "The First Face", (98, 98), 84, 43)

    def shape(X, Z, H, inland):
        w = 13 + 6 * s.fbm(26, 8) + np.clip((Z - 40) / 3, 0, 14)
        path = 9 * np.sin(Z / 17)
        away = np.abs(X - path) - w
        bowl = np.hypot(X, Z + 6) - 33 - 4 * s.fbm(20, 12)
        side = np.minimum(np.where(Z > -10, away, 99), bowl)             # 0 at the canyon's foot
        wall = np.clip(side / 3.2, 0, 1) * 15 + np.clip((side - 9) / 3, 0, 1) * 13 + np.clip((side - 22) / 4, 0, 1) * (9 + 7 * s.fbm(17, 14))
        return np.where(inland > 0, np.minimum(3 + s.fbm(15, 3) * .8 + wall, 2 + inland * 3.2), H)
    s.isle(80, 4, 43, .16, shape=shape, stacks=10, top=("sand", "coarse_dirt", "smooth_sandstone", "sand"), under="sandstone", thick=2.2, reef=.5,
           rock=("sandstone", "white_terracotta", "smooth_sandstone", "calcite", "light_gray_terracotta", "sandstone", "diorite", "cut_sandstone"), flats=[(0, -6, 26, 3)])
    # the head
    fz, F = -26, 3
    skin = ("calcite", "smooth_stone", "light_gray_concrete", "smooth_stone", "diorite", "stone")
    P = s.patches(skin, 5, 7, .3)
    X, Z = s.XZ
    for y in range(0, 63):
        t = y / 62
        w = 21 * (1 - abs(t - .56) ** 2.6 * 5.2) ** .5 if abs(t - .56) < .5 else 5
        w = max(w, 12 if t < .16 else 4 if t > .97 else 0)              # neck and crown
        if t > .8: w = 21 * math.sqrt(max(0, 1 - ((t - .56) / .45) ** 2))
        d = w * .85
        cz = fz - 6
        m = (np.abs(X) / max(w, .1)) ** 2.4 + (np.abs(Z - cz) / max(d, .1)) ** 2.4 <= 1
        k = F + y - s.y0
        s.a[k][m] = np.roll(P, (y * 5 // 3, y * 7 // 4), (0, 1))[m]
    front = lambda x, y: max((z for z in range(fz - 6, fz + 30) if s.solid(x, y, z)), default=fz)
    for x in range(-17, 18):                                            # brow, eye hollows and shut lids, mouth
        zf = lambda y: front(x, y)
        u = abs(x)
        if 4 <= u <= 15:
            yb = 45 + round((u - 9) * .25) + (1 if u > 12 else 0)
            z0 = front(x, yb)
            for q in range(3): s.box(x, yb + q, z0, x, yb + q, z0 + 3 - q, skin)
            for y in range(37, 45):
                z1 = zf(y)
                s.box(x, y, z1 - 1, x, y, z1 + 3, "air") if y > 38 else None
            lid = 39 + round(2 * (1 - ((u - 9.5) / 5.5) ** 2))
            z1 = zf(lid)
            for y in range(39, lid + 3): s.set(x, y, zf(y) + 1, skin)
            s.set(x, 39 + max(0, round(((u - 9.5) / 3.4) ** 2) - 1), z1 + 2, "black_concrete"), s.set(x, 39 + max(0, round(((u - 9.5) / 3.4) ** 2) - 1), z1 + 1, "black_concrete")
        if u <= 9:
            y = 19 + round((u / 9) ** 2 * -2)
            z1 = front(x, y)
            s.box(x, y, z1 - 1, x, y, z1, "black_concrete"), s.box(x, y + 1, z1, x, y + 2, z1 + 2, skin), s.box(x, y - 2, z1, x, y - 1, z1 + (2 if u < 6 else 1), skin)
    for i in range(24):                                                 # nose
        y, q = 23 + i, 6.5 * (1 - i / 24) ** .8
        w = 1.4 + 3.4 * max(0, 1 - i / 10)
        z1 = front(0, y)
        for x in range(-5, 6):
            if abs(x) <= w: s.box(x, y, z1 - 2, x, y, z1 + q * (1 - (abs(x) / (w + 1)) ** 2), skin)
    for q in (-1, 1):                                                   # lit marks: tears down the cheeks, a spiral on the brow, ears
        for i in range(60):
            y = 36 - i * .42
            x = q * (9.5 + 2 * SIN(i * .12))
            s.set(x, y, front(round(x), round(y)), "light_blue_stained_glass"), s.set(x, y, front(round(x), round(y)) - 1, "sea_lantern")
        s.curve([(q * 20, 30, fz - 7), (q * 25, 40, fz - 8), (q * 21, 48, fz - 8)], skin, 2.6, 1.6)
        for i in range(70):
            a, r = i * .2, 1 + i * .085
            x, y = q * (r * COS(a)) * .9, 55 + r * SIN(a) * .8
            z1 = front(round(x), round(y))
            s.set(x, y, z1, "sea_lantern" if i % 3 == 0 else "light_blue_stained_glass") if q > 0 else None
    for i in range(13):                                                 # a broken stone crown
        a = i * TAU / 13 + .1
        s.curve([(17 * COS(a), 52, fz - 6 + 14 * SIN(a)), (21 * COS(a), 62, fz - 6 + 18 * SIN(a)), (19 * COS(a), 68 + i * 5 % 9, fz - 6 + 16 * SIN(a))], ("stone", "andesite", "polished_andesite"), 2.6, .7)
    for i in range(18): s.curve([((14 + i % 3 * 3) * COS(i * .35), 1, fz - 4 + (14 + i % 3 * 3) * SIN(i * .35)), ((17 + i % 4 * 2) * COS(i * .35 + .1), 4 + i % 5 * 2, fz - 4 + (17 + i % 4 * 2) * SIN(i * .35 + .1))], ("sandstone", "stone", "calcite"), 2.6, .8)
    # the bowl floor: a magic circle, old camp of the searchers, bones and scaffolds
    s.disc(0, 3, 8, 15, ("smooth_sandstone", "cut_sandstone", "smooth_sandstone", "sandstone")), s.cyl(0, 4, 16, 8, 15, "air"), rune_ring(s, 0, 3, 8, 14, "chiseled_sandstone", "sea_lantern", 10)
    for i in range(10):
        a = i * TAU / 10 + .3
        x, z = 19 * COS(a), 8 + 19 * SIN(a)
        if s.g(x, z, 0) <= 5 and not s.solid(x, 5, z) and abs(x) > 4: s.box(x - 1, 2, z - 1, x + 1, 5, z + 1, "chiseled_sandstone"), s.curve([(x, 4, z), (x, 13 + i % 3 * 3, z)], ("light_gray_concrete", "smooth_stone"), 1.4, .5), s.set(x, 8, z + 1.6, "sea_lantern")
    s.grove(10, lambda x, z: s.box(x, s.g(x, z) + 1, z, x, s.g(x, z) + s.r.randint(2, 5), z, "cactus") if s.get(x, s.g(x, z), z) == "sand" and not any(s.solid(x + a, s.g(x, z) + h, z + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)) for h in range(1, 6)) else None, 8, [(0, 8, 20), (0, 50, 9)], on=("sand",))
    s.grove(12, lambda x, z: s.bigtree(x, z, "acacia", s.r.randint(6, 9), 5, .8), 10, [(0, 8, 24), (0, -12, 34), (0, 45, 9), (0, 70, 9)], r=1)
    s.boulders(14, ("sandstone", "calcite", "smooth_sandstone"), keep=[(0, 8, 18)] + [(9 * SIN(z / 17), z, 7) for z in range(26, 80, 6)])
    s.garden(("dead_bush",), .35, on=("sand", "coarse_dirt"), tall=False)
    s.place("first_face_canyon", 0, 4, 8, 13)
    s.dock()
    return s


@site
def old_guild_ruins():
    """A guild hall nobody has used for a hundred years: roofless gothic arches, a giant tree grown through the nave, a broken round window."""
    s = Site("old_guild_ruins", "Old Guild Hall Ruins", (80, 80), 66, 51)
    s.isle(60, 4, 53, .2, hills=[(-36, -30, 20, 14, .5), (38, 12, 14, 9, .5)], flats=[(-20, -36, 20, 36, 5)], stacks=8, top=("grass_block", "moss_block", "podzol", "grass_block"))
    n, m = s.fbm(17, 3), s.fbm(5, 4, 2)
    N = lambda x, z: n[round(z) + s.hz, round(x) + s.hx] + .35 * m[round(z) + s.hz, round(x) + s.hx]
    for x in range(-18, 19):                                            # floor with grass in its cracks, walls broken off at every height
        for z in range(-34, 31):
            s.set(x, 5, z, ("mossy_stone_bricks", "stone_bricks", "cracked_stone_bricks") if N(z, x) < .25 else ("moss_block", "grass_block"))
            side, end = abs(x) >= 17, z in (-34, -33, 29, 30)
            if not side and not end: continue
            h = 14 + 11 * N(x, z) + (8 if z < -20 else 0)
            if end and z > 0 and abs(x) < 5: h = 0
            for y in range(6, round(6 + h)):
                k = (z + 34) % 9 - 4
                if side and abs(k) <= 2 and 9 <= y <= 18 + (2 - abs(k)): continue          # tall pointed windows
                if end and z < 0 and math.hypot(x, y - 22) < 7.6: continue               # the round window
                s.set(x, y, z, MOSSY)
    for i in range(12):                                                 # what is left of the glass
        a = i * TAU / 12
        s.line((0, 22, -33), (7.4 * COS(a), 22 + 7.4 * SIN(a), -33), "stone_brick_wall") if i not in (2, 3) else None
        for q in range(2, 7):
            for w in (.12, .26, .4):
                if N(i * 7, q * 5) < .35 and i not in (2, 3, 4): s.set(q * COS(a + w), 22 + q * SIN(a + w), -34, ("orange_stained_glass", "red_stained_glass", "yellow_stained_glass", "blue_stained_glass")[(i + q) % 4])
    for z in range(-30, 30, 9):                                         # pillars, ribs that still meet, buttresses outside
        for q in (-1, 1):
            whole = N(q * 9, z) > -.25
            s.cyl(q * 9, 6, 20 if whole else 9 + z % 5, z, 1.5, ("stone_bricks", "polished_andesite", "mossy_stone_bricks")), s.disc(q * 9, 6, z, 2.3, "polished_andesite")
            s.box(q * 19, 3, z, q * 21, 14 + round(4 * N(q * 19, z)), z + 1, MOSSY), s.curve([(q * 21, 14, z), (q * 19, 19, z), (q * 17, 22, z)], MOSSY, 1.2, .7) if whole else None
        if z != -3 and N(0, z) > -.45: arch(s, -9, z, 9, z, 18, 14, ("stone_bricks", "mossy_stone_bricks"), .9)
        elif z != -3: [s.curve([(q * 9, 18, z), (q * 9, 24, z), (q * 5, 29, z)], MOSSY, .9, .6) for q in (-1, 1)]
    s.bigtree(0, -10, "oak", 44, 14, 3.6, y=5, vines=.5)                 # the tree
    for a in (.4, 1.5, 2.3, 3.5, 4.4, 5.6): s.curve([(0, 8, -8), (7 * COS(a), 7, -8 + 7 * SIN(a)), (14 * COS(a + .2), 5.6, -8 + 14 * SIN(a + .2)), (20 * COS(a + .1), 6, -8 + 19 * SIN(a + .1))], "oak_wood", 1.6, .6)
    # the fallen sign, the bar, the old request board, candles somebody still lights
    s.box(-6, 6, 16, 3, 6, 21, "dark_oak_planks"), s.set(-4, 7, 18, "gold_block"), s.set(-1, 7, 19, "gold_block"), s.box(-3, 7, 18, -2, 7, 18, "yellow_terracotta"), s.line((-7, 6, 15), (5, 8, 23), "dark_oak_log")
    s.box(-15, 6, -26, -8, 6, -26, "dark_oak_slab[type=top]"), s.box(-15, 6, -30, -9, 8, -30, ("bookshelf", "dark_oak_planks", "chiseled_bookshelf")), s.box(11, 6, -28, 15, 9, -28, "spruce_planks"), [s.set(x, y, -27, ("birch_wall_sign[facing=south]",)) for x, y in ((12, 8), (14, 7), (13, 9))]
    for x, z in ((-14, 0), (13, 6), (-12, 24), (14, -18), (4, 26)): s.set(x, 6, z, "candle[candles=3,lit=true]") if s.get(x, 6, z) == "air" else None
    for x, z in ((-13, -14), (12, -4), (-13, 10)): s.box(x - 1, 6, z, x + 2, 6, z, "spruce_slab[type=top]"), s.set(x + 3, 6, z, "spruce_stairs[facing=east]")
    # an overgrown cemetery and well outside
    for i in range(16):
        x, z = 27 + i % 4 * 5, -22 + i // 4 * 6
        if s.free_ground(x, z, 1): s.set(x, s.g(x, z) + 1, z, ("mossy_cobblestone_wall", "stone_brick_wall", "chiseled_stone_bricks")), s.set(x, s.g(x, z) + 2, z, "stone_brick_slab") if i % 3 else None
    y = s.g(-28, 18)
    s.tube(-28, y - 1, y + 2, 18, 2.4, "mossy_cobblestone"), s.set(-28, y, 18, "water"), [s.box(-28 + q, y + 1, 18, -28 + q, y + 5, 18, "oak_fence") for q in (-2, 2)], s.pitched(-30, 16, -26, 20, y + 6, "dark_oak_stairs", "dark_oak_planks", over=0)
    s.path([(0, 64), (0, 26)], ("mossy_stone_bricks", "stone_bricks", "coarse_dirt", "grass_block", "dirt_path"), 2.6)
    for q in (-1, 1): s.cyl(q * 5, 3, 13 + q * 3, 44, 1.7, MOSSY), s.set(q * 5, 14 + q * 3, 44, "chiseled_stone_bricks")
    keep = [(0, -2, 38), (0, 48, 7), (35, -13, 13), (-28, 18, 7)]
    s.grove(14, lambda x, z: s.bigtree(x, z, "oak", s.r.randint(11, 17), 7, 1.3, vines=.3), 11, keep), s.grove(9, lambda x, z: s.bigtree(x, z, "dark_oak", s.r.randint(10, 14), 6, 1.1), 9, keep), s.boulders(12, ("mossy_cobblestone", "stone", "moss_block"), keep=keep)
    s.garden(("azure_bluet", "poppy", "oxeye_daisy", "lily_of_the_valley"), .7)
    s.place("old_guild_hall_ruins", 0, 6, 10, 12)
    s.dock()
    return s


@site
def lacrima_mine():
    """An abandoned lacrima mine: a mountain cut open to a hall of giant glowing crystals, a timber head frame, trestles and dead carts."""
    s = Site("lacrima_mine", "Abandoned Lacrima Mine", (84, 82), 78, 53)
    C = (("light_blue_stained_glass", "blue_ice", "light_blue_stained_glass"), ("purple_stained_glass", "amethyst_block", "magenta_stained_glass"), ("cyan_stained_glass", "diamond_block", "cyan_stained_glass"), ("pink_stained_glass", "amethyst_block", "white_stained_glass"))
    s.isle(64, 4, 55, .2, hills=[(0, -26, 44, 52, .6), (-40, 6, 18, 16, .7), (42, 2, 18, 20, .7)], flats=[(-20, 20, 24, 38, 4)], stacks=9, top=("grass_block", "coarse_dirt", "stone", "grass_block", "gravel"), rock=("stone", "tuff", "andesite", "deepslate", "stone", "granite"))
    # the cut: a huge cave open to the south
    X, Z = s.XZ
    n = s.fbm(13, 5)
    for y in range(4, 44):
        w = 21 * math.sqrt(max(0, 1 - ((y - 4) / 40) ** 2))
        m = (np.hypot(X, (Z + 16) * .85) < w * (1 + .16 * np.roll(n, y // 2, 0))) | ((np.abs(X + 2 * n) < w * .72) & (Z > -16) & (Z < 34))
        s.a[y - s.y0][m & (s.a[y - s.y0] > 0)] = 1
        if y == 4: s.a[y - s.y0][m] = s.patches(("gravel", "stone", "tuff", "coarse_dirt"), 6, 4)[m]
    for zz, xx in zip(*np.where((np.hypot(X, (Z + 16) * .85) < 26) | (np.abs(X) < 18) & (Z > -16) & (Z < 34))):
        if s.get(xx - s.hx, 4, zz - s.hz) and s.get(xx - s.hx, 5, zz - s.hz) == "air": s.ground[int(xx) - s.hx, int(zz) - s.hz] = 4
    # crystals: from the floor, the walls and the roof, and breaking out of the mountain top
    for i, (x, z, a, lean, L, r) in enumerate(((-13, -26, .9, .25, 26, 3), (12, -29, 2.4, .2, 30, 3.4), (0, -34, 1.57, .1, 22, 2.6), (-17, -12, .3, .45, 15, 2), (17, -14, 2.9, .4, 17, 2.2), (-8, -32, 1.2, .5, 17, 1.8), (6, -31, 1.8, .55, 16, 1.8), (-15, 2, .2, .35, 9, 1.5), (15, 4, 3, .4, 10, 1.6))):
        shard(s, x, 5, z, a, lean, L, r, C[i % 4]), s.set(x, 6, z, "sea_lantern")
        for k in range(3): shard(s, x + 3 * COS(k * 2.1), 5, z + 3 * SIN(k * 2.1), k * 2.1, .5, L * .3, 1.1, C[i % 4])
    for i in range(9):
        a = i * TAU / 9
        x, z = 11 * COS(a), -17 + 11 * SIN(a)
        y = next((h for h in range(8, 60) if s.solid(x, h, z)), None)
        if y: s.curve([(x, y + 2, z), (x + COS(a), y - 6 - i % 3 * 3, z)], C[(i + 1) % 4], 1.7, .4)
    for i, (x, z, a, L) in enumerate(((-6, -38, 4, 20), (9, -36, 5.4, 24), (22, -26, 6, 16), (-22, -26, 3.4, 17), (0, -50, 4.7, 15), (-46, 4, 3, 13), (46, 0, .2, 14))): [shard(s, x + k * 2, s.g(x + k * 2, z + k), z + k, a + k * .8, .35 + k * .12, L * (1 - k * .25), 2.6 - k * .6, C[i % 4]) for k in range(3)]
    # timber: sets along the mouth, a trestle with rails that crosses the cave, the head frame over the shaft
    for z in (32, 26, 20, 14):
        for q in (-1, 1): s.box(q * 13, 4, z, q * 13, 17, z, "dark_oak_log"), s.line((q * 13, 12, z), (q * 7, 18, z), "dark_oak_wood")
        s.box(-15, 18, z, 15, 19, z, "stripped_dark_oak_log[axis=x]"), s.set(0, 17, z, "lantern[hanging=true]") if z != 20 else None
    s.box(-7, 20, 33, 7, 24, 33, "spruce_planks"), s.box(-6, 21, 34, 6, 23, 34, "dark_oak_planks"), [s.set(x, 22, 35, "light_blue_stained_glass" if x % 2 else "amethyst_block") for x in range(-4, 5)]
    for x in range(-21, 22):
        z = -8
        if x % 6 == 0: [s.box(x, 5, z + q, x, 14, z + q, "spruce_log") for q in (-1, 2)], s.line((x, 5, z - 1), (x, 14, z + 2), "spruce_fence")
        if x not in (7, 8, 9): s.box(x, 15, z - 1, x, 15, z + 2, "spruce_planks"), s.set(x, 16, z, "rail[shape=east_west]"), s.set(x, 16, z + 2, "spruce_fence")
        s.box(x, 17, z - 1, x, 19, z + 2, "air")
    for z in range(-20, 48): s.set(-3, 4, z, "gravel"), s.set(-3, 5, z, "rail[shape=north_south]") if s.get(-3, 5, z) == "air" and z < 38 else None
    hx, hz = 14, 30
    for q in (-5, 5):
        for w in (-5, 5): s.curve([(hx + q, 4, hz + w), (hx + q * .4, 30, hz + w * .4)], "dark_oak_log", .8, .6)
    for y in (11, 18, 25): k = 5 - (y - 4) * .115; s.walls(hx - k, y, hz - k, hx + k, y, hz + k, "stripped_dark_oak_log[axis=x]")
    for y in (4, 11, 18): k, j = 5 - (y - 4) * .115, 5 - (y + 3) * .115; [s.line((hx - k * q, y, hz + w * k), (hx + j * q, y + 7, hz + w * j), "spruce_fence") for q in (-1, 1) for w in (-1, 1)]
    s.box(hx - 3, 30, hz - 3, hx + 3, 30, hz + 3, "dark_oak_planks")
    for i in range(60): a = i * TAU / 60; s.set(hx, 34 + 4 * SIN(a), hz + 4 * COS(a), "iron_block"), s.set(hx, 34 + 2 * SIN(a) * (i % 2), hz + 2 * COS(a) * (i % 2), "dark_oak_fence")
    s.tube(hx, 4, 5, hz, 3, "stone_bricks"), s.cyl(hx, -8, 4, hz, 2, "air"), s.disc(hx, -9, hz, 2.4, "deepslate"), s.disc(hx, -8, hz, 2, "water"), s.tube(hx, -8, 3, hz, 3, ("deepslate", "stone")), s.box(hx, -2, hz, hx, 33, hz, "chain"), s.box(hx - 1, -4, hz - 1, hx + 1, -3, hz + 1, "spruce_planks"), s.disc(hx, 6, hz, 3, "dark_oak_fence", 2)
    s.cottage(-20, 24, -11, 32, 4, 1, "stripped_spruce_log", "dark_oak_log", "cobbled_deepslate_stairs", "cobbled_deepslate", ("dark_oak_stairs", "dark_oak_planks"), door="e", axis="z", flowers=False)
    for x, z in ((2, 38), (6, 26)):                                     # carts and heaps of stone and lacrima
        s.box(x - 1, 5, z - 2, x + 1, 5, z + 2, "iron_block"), s.walls(x - 1, 6, z - 2, x + 1, 6, z + 2, "dark_oak_planks"), s.box(x, 6, z - 1, x, 7, z + 1, C[z % 4])
    s.blob(-8, 5, 38, 3, ("tuff", "gravel", "amethyst_block", "stone"), .7), s.blob(24, 5, 20, 3.4, ("gravel", "stone", "blue_ice"), .7), crates(s, -8, 25, 4), crates(s, 20, 38, None)
    s.path([(0, 62), (0, 34)], ROAD, 2), [s.lamp(x, z) for x, z in ((-5, 44), (6, 44))]
    keep = [(0, 20, 26), (0, 50, 7), (hx, hz, 9)]
    s.grove(20, lambda x, z: s.fir(x, z, s.r.randint(11, 20)), 7, keep, lambda x, z: s.g(x, z) < 34), s.boulders(16, ("stone", "tuff", "andesite"), keep=keep), s.garden(("cornflower", "azure_bluet"), .4)
    s.place("abandoned_lacrima_mine", 0, 5, -18, 10), s.person("caravan_ghost", 6, 5, 40, 60)
    s.box(6, 5, 40, 6, 6, 40, "air"), s.box(6, 5, 41, 6, 6, 41, "air")
    s.dock()
    return s


@site
def dragon_grave():
    """A dragon's bones curled round a whole island: ribs like a cathedral you walk through, a skull as big as a house, old swords in the ash."""
    s = Site("dragon_grave", "The Dragon Grave", (100, 98), 62, 55)
    s.isle(80, 5, 59, .18, hills=[(0, -56, 26, 24, .7), (-58, 4, 20, 18, .7), (58, -6, 20, 16, .6)], flats=[(0, 6, 22, 5)], stacks=11, top=("gravel", "coarse_dirt", "tuff", "podzol", "grass_block"), rock=("tuff", "deepslate", "andesite", "tuff", "basalt"), beach=("gravel", "tuff", "gravel"))
    B = ("bone_block", "bone_block", "calcite", "bone_block", "smooth_sandstone")
    # the spine: from the skull in the south-west, up the island and round to the tail in the south-east
    spine = [(-30, 13, 40), (-36, 20, 26), (-30, 28, 8), (-14, 33, -8), (6, 33, -14), (26, 26, -10), (42, 17, 4), (50, 10, 22), (44, 7, 40), (30, 7, 50), (20, 6, 48)]
    P = s.curve(spine, B, 2.6, .8)
    T = len(P)
    for i in range(0, T, 7):                                            # vertebrae with a spike each
        x, y, z = P[i]
        r = 3.4 * (1 - i / T) + 1
        s.ball(round(x), round(y), round(z), r, B), s.curve([(x, y + r, z), (x, y + r + 5 * (1 - i / T) + 2, z)], B, 1.2 * (1 - i / T) + .4, .4)
    for i in range(int(T * .2), int(T * .63), 13):                       # ribs
        x, y, z = P[i]
        dx, dz = P[min(T - 1, i + 4)][0] - P[i - 4][0], P[min(T - 1, i + 4)][2] - P[i - 4][2]
        L = math.hypot(dx, dz) or 1
        nx, nz = -dz / L, dx / L
        w = 19 * SIN((i / T - .12) / .6 * math.pi) + 3
        for q in (-1, 1):
            tip = (x + q * nx * w * .55, z + q * nz * w * .55)
            foot = max(1, s.g(tip[0], tip[1], 1) - 1)
            if math.hypot(tip[0], tip[1] - 6) < 12: continue             # keep the clearing open
            broken = (i * 7 + q) % 5 == 0
            pts = [(x, y, z), (x + q * nx * w * .7, y + 1, z + q * nz * w * .7), (x + q * nx * w, y * .6 + 2, z + q * nz * w)]
            s.curve(pts if broken else pts + [(x + q * nx * w * .9, foot + 3, z + q * nz * w * .9), (tip[0], foot, tip[1])], B, 1.7, .7)
    # wing bones thrown out over the hills
    for q, base in ((-1, P[int(T * .3)]), (1, P[int(T * .5)])):
        x, y, z = base
        el = (x + q * 30, y + 14, z - 26)
        s.curve([(x, y, z), (x + q * 14, y + 12, z - 14), el], B, 2.4, 1.6), s.ball(round(el[0]), round(el[1]), round(el[2]), 3, B)
        for k in range(4): e = (el[0] + q * (12 - k * 9), 5, el[2] + 4 + k * 9); s.curve([el, ((el[0] + e[0]) / 2 + q * 5, el[1] * .75, (el[2] + e[2]) / 2 - 3), e], B, 1.3, .5)
    # the skull, resting on the shore side, jaws open wide enough to walk into
    hx, hz = -29, 50
    for i in range(33):
        t = i / 32
        z, w, h = hz - 8 + i, 9 * (1 - t) ** .6 + 3.4, 8 * (1 - t) ** .5 + 2.4
        for x in range(-14, 15):
            for y in range(0, 14):
                e = (x / w) ** 2 + (y / h) ** 2
                if e < 1: s.set(hx + x, 14 + y - round(t * 3), z, B if e > .45 or y < 2 else "air")
        for q in (-1, 1): s.curve([(hx + q * w * .85, 6, z), (hx + q * w * .85, 7, z + 1)], B, 1.3, 1) if i > 4 else None
        if i % 4 == 2 and i > 6: [s.curve([(hx + q * w * .85, 14 - round(t * 3), z), (hx + q * w * .8, 9, z + .5)], "calcite", 1, .4) for q in (-1, 1)]
        if i % 4 == 0 and i > 8: [s.curve([(hx + q * w * .85, 7, z), (hx + q * w * .85, 10, z)], "calcite", .8, .4) for q in (-1, 1)]
    for q in (-1, 1):
        s.ball(hx + q * 8, 18, hz + 2, 3.2, "air"), s.ball(hx + q * 6, 18, hz + 2, 1.4, "soul_lantern"), s.ball(hx + q * 3, 14, hz + 21, 1.2, "black_concrete")
        s.curve([(hx + q * 7, 20, hz - 6), (hx + q * 14, 27, hz - 14), (hx + q * 15, 36, hz - 18), (hx + q * 11, 42, hz - 16)], B, 2.6, .5), s.curve([(hx + q * 9, 16, hz - 6), (hx + q * 17, 18, hz - 12), (hx + q * 21, 24, hz - 14)], B, 1.6, .5)
        s.curve([(hx + q * 8, 14, hz - 4), (hx + q * 8, 7, hz - 3), (hx + q * 7, 6, hz + 3)], B, 1.8, 1.2)
    # claws, swords, a cairn with blue fire where people still bow
    for x, z, a in ((-6, 24, 1.2), (36, 26, .4), (-52, -18, 2.6)):
        for k in (-.4, 0, .4): s.curve([(x, s.g(x, z) + 1, z), (x + 5 * COS(a + k), s.g(x, z) + 5, z + 5 * SIN(a + k)), (x + 9 * COS(a + k), s.g(x, z), z + 9 * SIN(a + k))], B, 1.4, .4)

    def sword(x, z):
        y, h = s.g(x, z), s.r.randint(5, 9)
        s.box(x, y + 1, z, x, y + h, z, "iron_bars"), s.box(x - 1, y + h + 1, z, x + 1, y + h + 1, z, "polished_blackstone_slab"), s.box(x, y + h + 1, z, x, y + h + 3, z, "polished_blackstone_wall")
    s.grove(16, sword, 6, [(0, 6, 9), (0, 40, 8), (hx, hz, 22)], r=1, on=("gravel", "coarse_dirt", "tuff", "podzol"))
    s.cyl(0, 6, 14, 6, 9, "air"), s.disc(0, 5, 6, 9, ("tuff", "polished_tuff", "gravel")), s.disc(0, 5, 6, 9.5, "deepslate_tiles", 8.4)
    for i in range(7): a = i * TAU / 7; s.box(8 * COS(a), 6, 6 + 8 * SIN(a), 8 * COS(a), 7, 6 + 8 * SIN(a), "polished_deepslate") if abs(8 * COS(a)) > 3 or SIN(a) < 0 else None; s.set(8 * COS(a), 8, 6 + 8 * SIN(a), "soul_lantern") if abs(8 * COS(a)) > 3 or SIN(a) < 0 else None
    s.curve([(0, 5, -2), (0, 12, -3)], ("polished_deepslate", "deepslate"), 2, .8), s.set(0, 8, 0, "soul_lantern"), s.set(0, 7, 0, "polished_deepslate"), s.set(0, 6, 0, "polished_deepslate")
    s.path([(0, 80), (4, 44), (0, 12)], ("gravel", "coarse_dirt", "tuff"), 2.4)
    keep = [(0, 6, 14), (3, 50, 8), (0, 72, 8), (hx, hz, 24)]
    s.grove(16, lambda x, z: s.bigtree(x, z, "dead", s.r.randint(8, 13), 5, .9), 9, keep, r=1), s.boulders(18, ("tuff", "deepslate", "basalt"), keep=keep), s.garden(("dead_bush", "wither_rose", "white_tulip"), .35, tall=False)
    s.place("dragon_grave", 0, 6, 6, 14), s.person("dragon_grave_watcher", -6, s.g(-6, 34) + 1, 34, 0)
    x = -6
    s.box(x, s.g(x, 34) + 1, 34, x, s.g(x, 34) + 2, 34, "air")
    s.dock()
    return s


@site
def rune_tower():
    """A rune mage's tower snapped in half: its foot still stands, the top lies in three pieces across the swamp, and rubble still hangs in the air on lit runes."""
    s = Site("rune_tower", "The Fallen Rune Tower", (86, 84), 66, 57)

    def shape(X, Z, H, inland):
        n = s.fbm(15, 61)
        return np.where(inland > 5, np.clip(1.4 + n * 2.6 + np.clip((18 - np.hypot(X + 18, Z + 20)) / 3, 0, 3), -2, 6), H)      # hummocks and black water
    s.isle(66, 2, 61, .2, shape=shape, stacks=7, top=("moss_block", "mud", "grass_block", "podzol", "muddy_mangrove_roots"), under="mud", beach=("mud", "coarse_dirt"), bed=("mud", "clay", "mud"), flats=[(-18, -20, 13, 4), (2, 18, 10, 3)])
    W, R = ("deepslate_bricks", "stone_bricks", "cracked_deepslate_bricks", "mossy_stone_bricks", "deepslate_tiles"), "crying_obsidian"
    tx, tz, n = -18, -20, s.fbm(9, 7)

    def runes(cx, cy, cz, r, ax, y0, y1, seed):                         # lit marks winding round a drum
        for t in range(y0, y1, 1):
            for k in range(3):
                a = t * .23 + k * 2.09 + seed
                if (t + k * 2) % 5 < 3: yield a, t
    for y in range(3, 40):                                              # the standing foot, torn off slantwise
        for i in range(100):
            a = i * TAU / 100
            top = 27 + 9 * COS(a - 3.6) + 5 * SIN(a * 5) + 3 * SIN(a * 11)
            if y > top: continue
            for q in (0, 1, 2): s.set(tx + (11 - q + max(0, 7 - y) * .5) * COS(a), y, tz + (11 - q + max(0, 7 - y) * .5) * SIN(a), W)
        s.disc(tx, y, tz, 8.6, "air") if y > 4 else s.disc(tx, y, tz, 8.6, ("deepslate_tiles", "polished_deepslate"))
    for a, y in runes(tx, 0, tz, 11, 0, 8, 26, 0): s.set(tx + 11 * COS(a), y, tz + 11 * SIN(a), R), s.set(tx + 10 * COS(a), y, tz + 10 * SIN(a), "magenta_stained_glass")
    for i in range(90):                                                 # stair inside
        a, y = i * .13, 5 + i // 4
        for q in (6, 7, 8): s.set(tx + q * COS(a), y, tz + q * SIN(a), "deepslate_tiles")
    s.box(tx - 2, 5, tz + 7, tx + 2, 10, tz + 15, "air"), s.box(tx - 2, 4, tz + 5, tx + 2, 4, tz + 15, "polished_deepslate"), arch(s, tx - 3, tz + 12, tx + 3, tz + 12, 4, 9, "polished_deepslate", .8)
    # the fallen drums, lying east and south, hollow enough to walk through
    for k, (x0, z0, x1, z1, r) in enumerate(((-2, -14, 16, -8, 9.5), (22, -4, 40, 4, 8.5), (45, 8, 56, 13, 7.5))):
        L = math.hypot(x1 - x0, z1 - z0)
        ux, uz = (x1 - x0) / L, (z1 - z0) / L
        for i in range(int(L * 1.6)):
            t = i / 1.6
            for j in range(90):
                a = j * TAU / 90
                rag = 3 * SIN(a * 4 + k) + 2 * SIN(a * 9)
                if t < max(0, rag) or t > L - max(0, 2.5 * SIN(a * 5 + 2 * k)): continue
                for q in (0, .9, 1.7):
                    h = r * .62 + 2 + (r - q) * SIN(a)
                    x, z = x0 + ux * t - uz * (r - q) * COS(a), z0 + uz * t + ux * (r - q) * COS(a)
                    if h > s.y0 + 4: s.set(x, h, z, W if int(t) % 8 else "polished_deepslate")
            for q in np.arange(-r + 2.2, r - 2, .7):
                for h in np.arange(-r + 2.2, r - 2, .8):
                    if math.hypot(q, h) < r - 2.4 and s.solid(x0 + ux * t - uz * q, r * .62 + 2 + h, z0 + uz * t + ux * q) and r * .62 + 2 + h > 3: s.set(x0 + ux * t - uz * q, r * .62 + 2 + h, z0 + uz * t + ux * q, "air")
        for t in range(1, int(L)):
            for j in range(3):
                a = t * .35 + j * 2.1
                if t % 4: s.set(x0 + ux * t - uz * r * COS(a), r * .62 + 2 + r * SIN(a), z0 + uz * t + ux * r * COS(a), R)
    s.curve([(58, 6, 14), (66, 5, 17), (74, 3, 19)], ("purple_terracotta", "purpur_block"), 7, .6)      # its pointed roof, half drowned
    # rubble hanging in the air
    for i in range(26):
        a, y = i * 2.4, 32 + i * 1.0
        r = 4 + (i * 5) % 13
        x, z = tx + r * COS(a), tz + r * SIN(a)
        s.blob(x, y, z, 1.1 + (i * 3 % 5) * .45, W, .9, .4), s.set(x, y, z, R), s.set(x, y - 2, z, "amethyst_block") if i % 3 == 0 else None
    for y, r in ((38, 14), (47, 10), (55, 6)):
        for i in range(int(r * 7)):
            a = i * TAU / int(r * 7)
            if i % 9 < 7: s.set(tx + r * COS(a), y, tz + r * SIN(a), "magenta_stained_glass" if i % 3 else "pearlescent_froglight")
    # the clearing between, the hag's hut on bent legs, planks over the water
    s.disc(2, 3, 18, 11, ("mud", "moss_block", "packed_mud", "gravel")), s.cyl(2, 4, 12, 18, 10, "air"), rune_ring(s, 2, 3, 18, 9, "deepslate_tiles", R, 7)
    hx, hz, F = -34, 22, 9
    for a, b in ((-4, -4), (4, -4), (-4, 4), (4, 4)): s.curve([(hx + a * 1.7, -1, hz + b * 1.7), (hx + a * 1.9, 5, hz + b * 1.9), (hx + a, F, hz + b)], "mangrove_wood", 1.2, .9), [s.curve([(hx + a * 1.7, 2, hz + b * 1.7), (hx + a * 1.7 + 3 * COS(k), 1, hz + b * 1.7 + 3 * SIN(k))], "mangrove_wood", .7, .5) for k in (.5, 2.6, 4.7)]
    s.box(hx - 6, F, hz - 6, hx + 6, F, hz + 6, "mangrove_planks"), s.box(hx - 4, F + 1, hz - 4, hx + 4, F + 5, hz + 4, "air"), s.walls(hx - 4, F + 1, hz - 4, hx + 4, F + 5, hz + 4, ("mangrove_planks", "spruce_planks", "mud_bricks")), [s.box(hx + a, F + 1, hz + b, hx + a, F + 5, hz + b, "mangrove_log") for a in (-4, 4) for b in (-4, 4)]
    s.walls(hx - 6, F + 1, hz - 6, hx + 6, F + 1, hz + 6, "mangrove_fence")
    for i in range(13): q = 7.4 * (1 - i / 12) ** .8 + .3; s.box(hx - q + i * .25, F + 6 + i, hz - q, hx + q + i * .25, F + 6 + i, hz + q, ("dark_oak_planks", "spruce_planks", "moss_block"))
    s.box(hx, F + 1, hz + 4, hx + 1, F + 3, hz + 4, "air"), s.box(hx - 2, F + 2, hz - 4, hx + 2, F + 3, hz - 4, "lime_stained_glass"), s.box(hx + 4, F + 2, hz - 1, hx + 4, F + 3, hz + 1, "lime_stained_glass"), s.set(hx - 2, F + 1, hz - 2, "water_cauldron[level=3]"), s.set(hx - 2, F, hz - 2, "shroomlight"), s.box(hx + 2, F + 1, hz - 3, hx + 3, F + 2, hz - 3, "bookshelf"), s.set(hx, F + 5, hz, "soul_lantern[hanging=true]"), s.set(hx - 5, F + 2, hz + 5, "lantern"), s.set(hx + 5, F + 2, hz + 5, "lantern")
    s.box(hx + 6, F + 1, hz + 3, hx + 6, F + 3, hz + 5, "air")
    for (x0, z0), (x1, z1) in zip(((0, 66), (0, 40), (2, 26)), ((0, 40), (2, 26), (2, 18))):
        for i in range(61):
            x, z = round(x0 + (x1 - x0) * i / 60), round(z0 + (z1 - z0) * i / 60)
            if s.g(x, z, -9) < 3 and z < 62 and s.g(x, z, -9) > -7: [s.set(x + q, 2, z, "mangrove_planks") or s.box(x + q, 3, z, x + q, 5, z, "air") for q in (-1, 0, 1)], s.box(x + 2, 0, z, x + 2, 4, z, "mangrove_fence") if z % 7 == 0 else None, s.set(x + 2, 5, z, "lantern") if z % 7 == 0 else None
    for i in range(41): x, z = round(2 - 20 * i / 40), round(10 - 16 * i / 40); s.g(x, z, 0) < 3 and [s.set(x + q, 2 + (i > 30), z, "mangrove_planks") or s.box(x + q, 3 + (i > 30), z, x + q, 6, z, "air") for q in (-1, 0, 1)]
    keep = [(tx, tz, 16), (2, 18, 13), (hx, hz, 13), (0, 40, 5), (0, 56, 6), (8, -11, 12), (31, 0, 12), (50, 10, 11), (-8, 4, 6), (-14, 25, 6)]
    s.grove(17, lambda x, z: s.bigtree(x, z, "mangrove", s.r.randint(10, 17), 7, 1.2, vines=1.2), 10, keep, r=1), s.boulders(8, ("mossy_cobblestone", "mud_bricks", "tuff"), keep=keep), s.garden(("blue_orchid", "red_mushroom", "brown_mushroom"), .5)
    for (x, z), h in list(s.ground.items()):                            # reeds and lilies in the pools
        if h in (-1, -2) and abs(x) < 60 and abs(z) < 58 and s.get(x, 0, z) == "" and s.r.random() < .05 and math.hypot(x, z) < 58: s.set(x, 0, z, "water"), s.set(x, 1, z, "lily_pad")
    s.ledge([(hx + 6 + i, F - max(0, i - 1) * 6 // 12, hz + 4 - i // 8) for i in range(15)], "mangrove_planks", 1, 5, "mangrove_wood", 1), s.ledge([(hx + 20 + i, 3, hz + 3 - i // 5) for i in range(17)], ("mud_bricks", "packed_mud"), 1.4, 5, "mud")
    s.cyl(2, 4, 9, 18, 8, "air")
    s.place("fallen_rune_tower", 2, 4, 18, 11), s.person("worried_archivist", 5, s.g(5, 21) + 1, 21, 180), s.person("swamp_hag_of_the_reeds", hx + 1, F + 1, hz + 5, 0)
    s.dock(wood="mangrove", y=2)
    return s


@site
def exceed_lookout():
    """The Exceed Lookout: cat-headed tree houses on three rock needles far above the sea, joined by rope bridges, with a ladder for those without wings."""
    s = Site("exceed_lookout", "The Exstallian Lookout", (66, 64), 96, 59)
    s.isle(34, 4, 63, .22, stacks=9, top=("grass_block", "moss_block", "grass_block"), flats=[(0, 16, 6, 4)])
    needles = ((0, -4, 9, 52), (-25, -16, 6, 38), (24, -18, 7, 66))
    n = s.fbm(7, 9)
    layer = s.strata(("stone", "andesite", "stone", "tuff", "calcite"), 4, 4)
    X, Z = s.XZ
    for cx, cz, r, h in needles:                                        # needles: narrow waist, wide mossy head
        for y in range(-20, h + 1):
            t = max(0, y) / h
            q = r * (1.5 - 1.5 * t + 1.35 * t * t + max(0, t - .88) * 3)
            m = np.hypot(X - cx - 2 * SIN(t * 5 + cx), Z - cz) < q * (1 + .28 * np.roll(n, y // 3, 1))
            s.a[y - s.y0][m] = layer(y)[m]
        for zz, xx in zip(*np.where(m)): s.set(xx - s.hx, h, zz - s.hz, ("grass_block", "moss_block", "grass_block")), s.ground.__setitem__((int(xx) - s.hx, int(zz) - s.hz), h)
        for i in range(26):
            a = i * 2.4
            for y in range(h - 1, h - 14, -1):
                x, z = cx + r * 1.5 * COS(a), cz + r * 1.5 * SIN(a)
                if s.get(x, y, z) == "": s.set(x, y, z, "azalea_leaves[persistent=true]" if (i + y) % 7 else "flowering_azalea_leaves[persistent=true]") if (h - y) < 4 + i % 9 else None

    def cat_house(cx, cz, y, r, fur, inner, eye):                       # a round house that is a cat's face
        for dy in range(0, 2 * r + 1):
            q = r * math.sqrt(max(0, 1 - ((dy - r * .8) / (r * 1.25)) ** 2)) * 1.12
            s.disc(cx, y + dy, cz, q, fur, q - 1.4), s.disc(cx, y + dy, cz, q - 1.4, "air") if dy else s.disc(cx, y, cz, q, "birch_planks")
        top = y + 2 * r
        s.disc(cx, top, cz, r * .55, fur)
        for q in (-1, 1):
            for i in range(r + 1):                                      # ears
                w = (r - i) * .42
                for a in np.arange(-w, w + .1, 1):
                    for b in (-1, 0, 1): s.set(cx + q * (r * .62 + i * .22) + a, top - 3 + i, cz + b, inner if b == 1 and abs(a) < w - 1 else fur)
            for a in range(-1, 2):
                for b in range(-2, 3):                                  # eyes
                    if abs(a) + abs(b) * .6 > 1.9: continue
                    ex, ey = round(cx + q * r * .48 + a), round(y + r * 1.05 + b)
                    z = max((k for k in range(cz, cz + r + 3) if s.solid(ex, ey, k)), default=cz)
                    s.box(ex, ey, cz + r - 3, ex, ey, z, eye if a else "black_stained_glass")
            for k in (-1, 1): s.line((cx + q * r * .7, y + r * .7 + k * .6, cz + r * .85), (cx + q * r * 1.5, y + r * .7 + k * 2, cz + r * 1.05), "white_concrete")
        z = max((k for k in range(cz, cz + r + 3) if s.solid(cx, round(y + r * .7), k)), default=cz + r)
        s.box(cx - 1, y + round(r * .75), z, cx + 1, y + round(r * .75), z + 1, "pink_concrete"), s.set(cx, y + round(r * .75) - 1, z + 1, "pink_concrete")
        s.box(cx - 1, y + 1, cz + r - 3, cx + 1, y + 3, cz + r + 3, "air"), s.box(cx - 1, y, cz + r - 3, cx + 1, y, cz + r + 3, "birch_planks"), s.set(cx, top - 1, cz, "lantern[hanging=true]")
        s.disc(cx + r - 4, y + 1, cz - 2, 1.6, "pink_wool"), s.set(cx - r + 4, y + 1, cz - 2, "barrel[facing=up]"), s.set(cx - r + 4, y + 2, cz - 2, "lantern")
        s.curve([(cx, y + 3, cz - r), (cx + r * .6, y + 5, cz - r - 4), (cx + r * 1.1, y + 12, cz - r - 4), (cx + r * .7, y + 16, cz - r - 3)], fur, 1.6, 1)
    cat_house(0, -6, 53, 9, ("light_blue_concrete", "light_blue_terracotta", "light_blue_concrete"), "pink_terracotta", "yellow_stained_glass")
    cat_house(-25, -18, 39, 6, ("white_concrete", "white_wool"), "pink_wool", "blue_stained_glass")
    cat_house(24, -20, 67, 7, ("gray_concrete", "black_terracotta", "gray_wool"), "red_terracotta", "lime_stained_glass")
    # look-out deck on the middle needle, with a bell, a star glass and fish drying
    s.disc(0, 52, 2, 11, ("birch_planks", "birch_planks", "stripped_birch_wood")), s.cyl(0, 53, 57, 7, 6, "air")
    for i in range(70):
        a = i * TAU / 70
        x, z = round(11 * COS(a)), round(2 + 11 * SIN(a))
        if s.get(x, 53, z) in ("", "air") and z > -3: s.set(x, 53, z, "birch_fence"), s.set(x, 54, z, "lantern") if i % 7 == 0 else None
    for i in range(6): s.curve([(11 * COS(i * .6 + .1), 51, 2 + 11 * SIN(i * .6 + .1)), (7 * COS(i * .6 + .1), 43, 7 * SIN(i * .6 + .1) - 1)], "stripped_birch_wood", .8)
    s.box(7, 53, 6, 7, 55, 6, "birch_fence"), s.line((6, 56, 5), (9, 58, 8), "gold_block"), s.box(-8, 53, 5, -8, 56, 5, "birch_fence"), s.box(-6, 53, 8, -6, 56, 8, "birch_fence"), s.line((-8, 57, 5), (-6, 57, 8), "birch_fence")

    def bridge(p, q):                                                   # a sagging rope bridge in walkable steps
        L = int(max(abs(q[0] - p[0]), abs(q[2] - p[2]), abs(q[1] - p[1]) * 1.3))
        for i in range(L + 1):
            t = i / L
            x, z, y = p[0] + (q[0] - p[0]) * t, p[2] + (q[2] - p[2]) * t, round(p[1] + (q[1] - p[1]) * t)
            for a in (-1, 0, 1): s.set(x, y, z + a, "birch_planks"), s.box(x, y + 1, z + a, x, y + 4, z + a, "air")
            for a in (-2, 2): s.set(x, y, z + a, "stripped_birch_log[axis=x]"), s.set(x, y + 1, z + a, "birch_fence"), s.set(x, y + 2, z + a, "lantern") if i % 6 == 3 else None
    bridge((-11, 52, 2), (-25, 39, -8)), bridge((11, 52, 2), (25, 67, -9))
    # the way up: ladders and landings up the needle's front, a red basket lift beside them
    lad = 13
    s.box(-1, 3, lad - 1, 1, 52, lad - 1, "stripped_birch_wood"), s.box(0, 3, lad - 2, 0, 52, lad - 2, "stripped_birch_wood")
    for y in range(5, 53): s.set(0, y, lad, "ladder[facing=south]")
    s.box(0, 53, lad, 0, 56, lad, "air"), s.box(0, 53, lad - 3, 0, 56, lad - 1, "air"), s.box(-1, 52, lad - 2, 1, 52, lad - 1, "birch_planks"), s.set(0, 52, lad, "ladder[facing=south]")
    for y in (17, 30, 42): [s.box(q * 2, y, lad, q * 3, y, lad + 1, "birch_planks") for q in (-1, 1)], [s.line((q * 1, y - 2, lad - 1), (q * 4 * COS(.3), y - 5, 4), "birch_fence") for q in (-1, 1)], [s.set(q * 3, y + 1, lad + 1, "lantern") for q in (-1, 1)]
    s.disc(6, 9, 15, 2.4, "red_wool"), s.disc(6, 10, 15, 2.4, "red_wool", 1.4), s.box(6, 11, 15, 6, 57, 12, "air"), s.box(6, 11, 14, 6, 55, 14, "chain"), s.line((6, 56, 14), (4, 52, 8), "stripped_birch_wood")
    # a cherry on each head, flags with paws
    s.bigtree(-30, -21, "cherry", 9, 5, .9, y=38), s.bigtree(31, -21, "cherry", 9, 5, .9, y=66)
    s.flag(18, 67, -13, 11, "light_blue", 6), s.flag(8, 53, -1, 12, "orange", 6)
    keep = [(0, 16, 9), (0, 30, 5)]
    s.grove(9, lambda x, z: s.bigtree(x, z, "cherry", s.r.randint(7, 11), 5, 1), 8, keep, lambda x, z: s.g(x, z) < 9), s.boulders(6, keep=keep), s.path([(0, 40), (0, 14)], ROAD, 1.5)
    s.garden(("cornflower", "pink_tulip", "azure_bluet"), .8)
    s.person("lost_exceed_scout", 4, 53, 5, 0), s.place("exceed_lookout", 0, 53, 6, 8)
    s.dock(wood="birch")
    return s


@site
def dark_guild_hideout():
    """The smugglers' hideout: a cliff shaped like a skull, its open mouth a sea cave with a black ship, a gang hall and stolen lacrima by the crate."""
    s = Site("dark_guild_hideout", "The Smugglers' Hideout", (84, 82), 72, 61)

    def shape(X, Z, H, inland):
        q = ((X / 40) ** 2 + ((Z + 14) / 32) ** 2) ** .5 * (1 + .12 * s.fbm(16, 5))
        dome = np.where(q < 1, 52 * np.clip(1 - q ** 3.4, 0, 1) ** .55, 0)
        return np.where(inland > -4, np.maximum(H, dome), H)
    s.isle(62, 4, 63, .18, shape=shape, stacks=12, top=("gravel", "coarse_dirt", "grass_block", "stone"), rock=("stone", "andesite", "stone", "diorite", "stone", "tuff"), beach=("gravel", "stone", "gravel"), flats=[(-12, 18, 12, 40, 4)])
    X, Z = s.XZ
    front = lambda x, y: max((z for z in range(-20, 40) if s.solid(x, y, z)), default=0)
    P = s.patches(("calcite", "diorite", "smooth_stone", "calcite", "stone"), 5, 3, .3)
    for y in range(5, 60):                                              # bleach the skull's face
        m = (Z > -2) & (s.a[y - s.y0] > 1) & (np.abs(X) < 38) & (Z < 22)
        s.a[y - s.y0][m] = np.roll(P, (y * 5 // 3, y * 7 // 4), (0, 1))[m]
    for q in (-1, 1):
        for z in range(-4, 24): s.ball(q * 14, 31, z, 8.4 + z * .06, "air", squash=.95)       # eye sockets, each with a lit window deep inside
        s.disc(q * 14, 23, 4, 9, "smooth_stone"), s.ball(q * 14, 31, -5, 3.4, "red_stained_glass"), s.ball(q * 14, 31, -6, 2.6, "shroomlight")
        s.curve([(q * 4, 41, front(q * 4, 41)), (q * 14, 44, front(q * 14, 44)), (q * 26, 38, front(q * 26, 38)), (q * 29, 28, front(q * 28, 28))], ("calcite", "diorite"), 3, 2)
        s.curve([(q * 7, 22, front(q * 7, 22)), (q * 20, 20, front(q * 18, 20)), (q * 30, 24, front(q * 28, 24))], ("calcite", "diorite"), 2.6, 2)
    for y in range(18, 28):                                             # nose
        w = (28 - y) * .42
        for x in range(-5, 6):
            if .4 < abs(x) <= w: s.box(x, y, front(x, y) - 5, x, y, front(x, y) + 2, "air")
    for y in range(3, 18):                                              # the mouth: a hall behind the teeth
        w = 20 * math.sqrt(max(.05, 1 - ((y - 3) / 15) ** 2.4))
        m = (np.abs(X) < w) & (Z > -34 + (y - 3) * .5) & (Z < 34) & (s.a[y - s.y0] > 0)
        if y > 4: s.a[y - s.y0][m] = 1
        if y == 4: s.a[y - s.y0][(np.abs(X) < 21) & (Z > -35) & (Z < 24)] = s.patches(("cobbled_deepslate", "gravel", "tuff", "deepslate_tiles"), 6, 4)[(np.abs(X) < 21) & (Z > -35) & (Z < 24)]
        if y == 3: s.a[y - s.y0][(np.abs(X) < 21) & (Z > -35) & (Z < 24)] = s.id("stone")
    for i, x in enumerate(range(-18, 19, 5)):
        z = max(front(x, 19), 10)
        s.curve([(x, 19, z - 1), (x, 11 + abs(x) * .16, z + .6)], "calcite", 2.1, 1.5)
        if abs(x) > 4: s.curve([(x, 3, z), (x, 7 + i % 2, z + .4)], "calcite", 2, 1.3)
    s.box(-3, 5, 4, 3, 12, 34, "air")
    # cracks and a crown of dead trees, chains out of the eyes
    s.curve([(4, 52, front(4, 50)), (8, 47, front(8, 47)), (5, 43, front(5, 43)), (10, 40, front(10, 40))], "black_concrete", .6)
    # inside: gang hall, bar, stolen lacrima, cages, a throne of crates under a banner
    s.box(-14, 4, -30, 14, 4, -8, ("dark_oak_planks", "spruce_planks")), s.box(-10, 5, -28, 10, 5, -26, "dark_oak_planks"), s.box(-2, 6, -28, 2, 9, -28, "polished_blackstone"), s.box(-1, 6, -27, 1, 6, -27, "red_wool"), s.box(-3, 10, -29, 3, 15, -29, "black_wool"), s.box(-1, 11, -28, 1, 14, -28, "purple_wool")
    for q in (-1, 1):
        s.box(q * 9, 5, -20, q * 11, 5, -12, "dark_oak_slab[type=top]"), [s.set(q * 10, 6, z, "lantern") for z in (-19, -13)], [s.box(q * 8, 5, z, q * 8, 5, z, "barrel[facing=up]") for z in (-19, -16, -13)]
        for z in (-6, 4, 14): crates(s, q * 15, z, 4, 9, ("barrel[facing=up]", "light_blue_stained_glass", "spruce_planks", "amethyst_block", "dark_oak_planks", "sea_lantern"))
    for z in (-24, -14, -4, 6): y = next((h for h in range(6, 30) if s.solid(0, h, z)), 18); s.box(0, 13, z, 0, y - 1, z, "chain") if y > 13 else None; s.set(0, 12, z, "lantern[hanging=true]") if y > 13 else None
    # the black ship lying in a cut on the east side
    bx, bz = 44, 34
    for x in range(bx - 12, bx + 13):
        for z in range(bz - 26, bz + 24):
            if math.hypot((x - bx) / 11, (z - bz) / 25) < 1 and s.get(x, 0, z) not in ("",): s.box(x, -5, z, x, 0, z, "water"), s.box(x, 1, z, x, 30, z, "air")
    for i in range(-17, 18):
        w = 5.4 * (1 - abs(i / 18.5) ** 2.6) ** .7
        for y in range(-2, 5):
            k = w * (.55 + .45 * min(1, (y + 3) / 5))
            for x in range(-6, 7):
                if abs(x) <= k: s.set(bx + x, y + (1 if abs(i) > 13 else 0), bz + i, "dark_oak_planks" if abs(x) > k - 1.1 or y in (-2, 2) else "air")
        s.set(bx + round(w), 5, bz + i, "dark_oak_fence"), s.set(bx - round(w), 5, bz + i, "dark_oak_fence")
    s.curve([(bx, 5, bz + 16), (bx, 9, bz + 25)], "stripped_dark_oak_wood", .9, .5), s.box(bx - 4, 3, bz - 16, bx + 4, 7, bz - 9, "dark_oak_planks"), s.box(bx - 3, 3, bz - 15, bx + 3, 6, bz - 10, "air"), s.box(bx - 2, 4, bz - 16, bx + 2, 5, bz - 16, "red_stained_glass"), s.box(bx, 3, bz - 9, bx, 5, bz - 9, "air")
    for mz, h in ((-4, 28), (9, 24)):
        s.box(bx, 3, bz + mz, bx, h + 3, bz + mz, "dark_oak_log")
        for y0, hh, w in ((8, 9, 7), (19, 6, 5)):
            for y in range(hh):
                for x in range(-w, w + 1): s.set(bx + x, y0 + y, bz + mz + 1 + round(2.4 * SIN((y + .5) / hh * math.pi) * (1 - abs(x) / (w + 3))), "black_wool" if (x * 5 + y * 3 + mz) % 23 else "gray_wool")
            s.box(bx - w, y0 + hh, bz + mz, bx + w, y0 + hh, bz + mz, "stripped_dark_oak_log[axis=x]")
    for x, y in ((-2, 13), (2, 13), (-1, 12), (0, 12), (1, 12), (-2, 14), (2, 14), (-1, 15), (0, 15), (1, 15), (0, 14), (0, 10), (-2, 9), (2, 9), (-1, 10), (1, 10)): z = max((z for z in range(bz + 8, bz + 15) if s.solid(bx + x, y, z)), default=None); s.set(bx + x, y, z, "white_wool") if z else None
    # the front: palisade, watch platforms, torches, a plank road from the jetty
    for x in range(-40, 41, 2):
        z = 42 - x * x // 90
        if abs(x) > 4 and s.g(x, z, 0) > 1 and s.g(x, z) < 9: s.box(x, 1, z, x, s.g(x, z) + 7 + x % 3, z, "dark_oak_log"), s.box(x + 1, 1, z, x + 1, s.g(x, z) + 5, z, "stripped_dark_oak_log")
    for q in (-1, 1): s.box(q * 7 - 2, 3, 40, q * 7 + 2, 12, 44, "dark_oak_log"), s.box(q * 7 - 3, 13, 39, q * 7 + 3, 13, 45, "dark_oak_planks"), s.walls(q * 7 - 3, 14, 39, q * 7 + 3, 14, 45, "dark_oak_fence"), s.set(q * 7, 14, 42, "campfire[lit=true]"), s.ball(q * 7, 10, 45, 1.4, "bone_block"), s.disc(q * 9, 5, 26, 1.6, "polished_blackstone"), s.set(q * 9, 6, 26, "campfire[lit=true]")
    s.box(-4, 5, 36, 4, 12, 46, "air"), s.box(-4, 13, 42, 4, 14, 42, "dark_oak_planks")
    s.path([(0, 64), (0, 30), (0, 16)], ("dark_oak_planks", "gravel", "coarse_dirt"), 2)
    keep = [(0, 22, 22), (0, 50, 8), (bx, bz, 26)]
    s.grove(15, lambda x, z: s.bigtree(x, z, "dead", s.r.randint(8, 13), 5, .9), 8, keep, r=1, on=("gravel", "coarse_dirt", "grass_block", "stone")), s.boulders(14, ("stone", "calcite", "tuff"), keep=keep), s.garden(("dead_bush",), .4)
    s.place("dark_guild_hideout", 0, 5, 26, 12)
    s.person("black_market_broker", 0, 5, -22)
    s.dock(wood="dark_oak")
    return s


@site
def moonlit_shrine():
    """The Moonlit Shrine: a white crescent moon standing over a round lake, moon gates one inside another, a half drowned crypt that glows."""
    s = Site("moonlit_shrine", "The Moonlit Shrine", (82, 82), 66, 63)
    s.isle(62, 4, 67, .16, hills=[(-34, -36, 22, 20, .5), (34, -36, 22, 24, .5), (0, -54, 20, 16, .5)], flats=[(0, 0, 32, 4)], stacks=8, top=("grass_block", "moss_block", "grass_block"), rock=("calcite", "diorite", "stone", "andesite"))
    W, G = ("smooth_quartz", "calcite", "quartz_bricks", "smooth_quartz"), "pearlescent_froglight"
    s.cyl(0, -6, 3, 0, 29, "stone"), s.cyl(0, -3, 4, 0, 26, "water"), s.disc(0, -4, 0, 26, ("light_blue_terracotta", "blue_terracotta", "lapis_block", "clay")), s.tube(0, 3, 5, 0, 28, W, 2), s.cyl(0, 5, 40, 0, 26, "air")
    n = s.fbm(6, 8)
    for i in range(60): a, r = i * 2.4, 3.2 * math.sqrt(i); s.set(r * COS(a), -4, r * SIN(a), "sea_lantern")
    # the moon's phases round the rim, on pillars
    for i in range(12):
        a = i * TAU / 12
        x, z = 31 * COS(a), 31 * SIN(a)
        if abs(x) < 5: continue
        s.cyl(x, 3, 5, z, 2.4, W), s.curve([(x, 5, z), (x, 15, z)], W, 1.3, 1)
        for u in range(-3, 4):
            for v in range(-3, 4):
                if math.hypot(u, v) > 3.4: continue
                lit = math.hypot(u - (i - 5.5) * 1.2, v) > 3.2 if i not in (5, 6) else True
                s.set(x - u * SIN(a), 19 + v, z + u * COS(a), G if lit else "blue_terracotta")
    # the island in the middle, causeways, rings
    s.cyl(0, -4, 4, 0, 12, W), s.disc(0, 4, 0, 12.5, "smooth_quartz"), rune_ring(s, 0, 4, 0, 10, "light_blue_concrete", G, 8)
    s.box(-3, -3, 10, 3, 4, 30, W), s.box(-3, 5, 10, 3, 12, 34, "air"), s.box(-3, -3, -30, 3, 4, -10, W), s.box(-2, 4, 10, 2, 4, 34, ("quartz_bricks", "light_blue_terracotta", "quartz_bricks"))
    for q in (-1, 1):
        for z in (*range(12, 28, 3), *range(-26, -11, 3)): s.set(q * 3, 5, z, "quartz_pillar" if z % 2 else "end_stone_brick_wall"), s.set(q * 3, 6, z, "soul_lantern") if z % 2 else None
    for z, r in ((33, 9), (22, 8), (12, 7), (-14, 8), (-24, 10)):       # moon gates: circles you walk through
        for i in range(int(r * 14)):
            a = i * TAU / int(r * 14)
            for q in (r, r + 1): s.box(q * COS(a), 6 + r * .7 + q * SIN(a), z, q * COS(a), 6 + r * .7 + q * SIN(a), z + 1, W if q > r or i % 9 else G) if 6 + r * .7 + q * SIN(a) > 3 else None
        s.box(-3, 5, z, 3, 8, z + 1, "air"), s.box(-3, 4, z, 3, 4, z + 1, "quartz_bricks")
    # the great crescent, facing south behind the crypt
    cz, cy, R = -36, 38, 23
    for x in range(-R - 1, R + 2):
        for y in range(-R - 1, R + 2):
            d, e = math.hypot(x, y), math.hypot(x - 9, y - 5)
            if d <= R and e > R - 5:
                th = 1 + (e - R + 5) * .22
                for k in range(-round(th), round(th) + 1): s.set(x, cy + y, cz + k, ("smooth_quartz", "calcite", "smooth_quartz") if d < R - 1.2 else "gold_block" if k == 0 else "smooth_quartz")
                if (x * 7 + y * 11) % 19 == 0: s.set(x, cy + y, cz + round(th), G)
    for i in range(3): s.curve([((i - 1) * 9, 4, cz - 1), ((i - 1) * 6, 12, cz), ((i - 1) * 4 - 2, 18, cz)], W, 3, 2)
    for i, (x, y) in enumerate(((13, 54), (20, 48), (6, 46), (16, 38), (22, 58), (10, 34))): s.ball(x, y, cz, 1.2, G), [s.set(x + a, y + b, cz, "gold_block") for a, b in ((2, 0), (-2, 0), (0, 2), (0, -2))], s.box(x, y + 3, cz, x, y + 3, cz, "gold_block")
    # the crypt: a white temple front sunk to its knees, blue light, water over the floor
    s.box(-12, 1, -34, 12, 4, -27, W), s.box(-11, 5, -34, 11, 15, -28, "air"), s.walls(-12, 5, -34, 12, 15, -27, W)
    for x in range(-12, 13, 4): s.box(x, 5, -26, x, 14, -26, "quartz_pillar") if abs(x) > 3 else None
    s.box(-13, 15, -35, 13, 16, -25, "smooth_quartz"), s.pitched(-12, -34, 12, -26, 17, "dark_prismarine_stairs", "dark_prismarine", ("quartz_stairs", "smooth_quartz"), "z", 1, W)
    s.box(-3, 5, -28, 3, 11, -25, "air"), arch(s, -4, -26, 4, -26, 4, 10, "gold_block", .5), s.disc(0, 21, -25, 0, G)
    for u in range(-3, 4):
        for v in range(-3, 4):
            if math.hypot(u, v) < 3.3 and math.hypot(u - 1.6, v) > 2.4: s.set(u, 20 + v, -24, G)
    s.box(-10, 4, -33, -5, 4, -29, "water"), s.box(5, 4, -33, 10, 4, -29, "water"), s.box(-10, 3, -33, -5, 3, -29, "sea_lantern"), s.box(5, 3, -33, 10, 3, -29, "sea_lantern"), s.box(-1, 5, -33, 1, 6, -33, "smooth_quartz"), s.set(0, 7, -33, "amethyst_cluster[facing=up]"), [s.set(q * 3, 5, -32, "soul_lantern") for q in (-1, 1)]
    for a in (.7, 2.45, 3.6, 5.8): x, z = 19 * COS(a), 19 * SIN(a); s.cyl(x, -3, 4, z, 3.4, ("calcite", "stone")), s.disc(x, 4, z, 3.6, "moss_block"), s.bigtree(round(x), round(z), "cherry", 11, 6, 1, y=4)
    for (x, z) in [(x, z) for x in range(-25, 26) for z in range(-25, 26)]:
        if s.get(x, 4, z) == "water" and s.get(x, 5, z) in ("", "air") and s.r.random() < .06: s.set(x, 5, z, "lily_pad")
    s.path([(0, 66), (0, 34)], ("quartz_bricks", "gravel", "calcite", "grass_block"), 2.4), [s.lamp(q * 5, z, 4, None, "birch_fence", "quartz_bricks") for q in (-1, 1) for z in (40, 50)]
    keep = [(0, 0, 36), (0, 48, 7), (0, -36, 26)]
    s.grove(17, lambda x, z: s.bigtree(x, z, "cherry", s.r.randint(10, 15), 7, 1.3), 10, keep), s.grove(9, lambda x, z: s.bigtree(x, z, "birch", s.r.randint(10, 14), 4, .7), 8, keep), s.boulders(9, ("calcite", "diorite", "stone"), keep=keep)
    s.garden(("blue_orchid", "white_tulip", "lily_of_the_valley", "allium"), .8)
    s.place("moonlit_shrine", 0, 5, 2, 10), s.person("sunken_shrine_priestess", 0, 5, -23, 0)
    s.dock(wood="birch")
    return s


@site
def wizards_crater():
    """The Wizards' Crater: where two great mages met. One half is frozen in mid blast, the other still burns, and the ground between hangs in the air."""
    s = Site("wizards_crater", "The Wizards' Crater", (92, 90), 66, 65)

    def shape(X, Z, H, inland):
        d = np.hypot(X, Z) * (1 + .1 * s.fbm(24, 6))
        rim = 3 + 19 * np.exp(-((d - 40) / 8) ** 2) * (1 + .4 * s.fbm(12, 7)) + np.where(d < 34, .06 * d, 0)
        gap = np.clip((np.abs(X + 3 * np.sin(Z / 8)) - 5) / 6, 0, 1)
        rim = np.where(Z > 20, 4 + (rim - 4) * gap, rim)
        return np.where(inland > 0, np.minimum(np.maximum(np.minimum(H, 7), rim), 1.5 + inland * 1.5), H)
    s.isle(70, 4, 67, .18, shape=shape, stacks=10, flats=[(0, 0, 14, 4)], top=("coarse_dirt", "gravel", "tuff", "stone", "podzol"), rock=("stone", "tuff", "deepslate", "andesite"))
    X, Z = s.XZ
    n, d = s.fbm(14, 3), np.hypot(X, Z)
    side = X + 9 * n                                                    # below 0: ice, above 0: fire
    ice, fire = s.patches(("packed_ice", "blue_ice", "snow_block", "packed_ice", "light_blue_stained_glass"), 7, 1), s.patches(("blackstone", "basalt", "magma_block", "smooth_basalt", "blackstone", "netherrack"), 7, 2)
    for (x, z), h in list(s.ground.items()):
        i, j = z + s.hz, x + s.hx
        k = d[i, j] + 7 * n[i, j]
        if k > 58 or h < 2 or abs(side[i, j]) < 3: continue
        b = (ice if side[i, j] < 0 else fire)[i, j]
        for y in range(h, h - (4 if k < 50 else 1), -1): s.a[y - s.y0, i, j] = b
    for i in range(34):                                                 # everything thrown outwards from the middle
        a = i * TAU / 34 + .05
        if abs(COS(a)) < .16: continue
        r = 21 + (i * 7) % 15
        x, z = r * COS(a), r * SIN(a)
        L = 9 + (i * 5) % 15
        if COS(a) < 0: shard(s, x, s.g(x, z), z, a, .62, L * 1.25, 1.4 + L * .1, ("packed_ice", "light_blue_stained_glass", "blue_ice", "packed_ice"))
        else: shard(s, x, s.g(x, z), z, a, .7, L, 1.6 + L * .1, ("basalt", "blackstone", "magma_block", "basalt")), s.set(x + L * .7 * COS(a), s.g(x, z) + L * .72 + 1, z + L * .7 * SIN(a), "campfire[lit=true]") if i % 3 == 0 else None
    for i in range(9):                                                  # rivers of fire down the east rim, frozen waves on the west
        a = -1.1 + i * .28
        pts = [(q * COS(a), s.g(q * COS(a), q * SIN(a)), q * SIN(a)) for q in range(18, 46, 3)]
        if i % 2 == 0: s.curve(pts, ("magma_block", "orange_stained_glass", "shroomlight", "magma_block"), 1.2, .8)
        a = math.pi + a
        x, z = 33 * COS(a), 33 * SIN(a)
        y = s.g(x, z)
        s.curve([(x, y, z), (x * .9, y + 9, z * .9), (x * .72, y + 12, z * .72), (x * .6, y + 8, z * .6)], ("light_blue_stained_glass", "packed_ice", "white_stained_glass"), 2.6, .8) if i % 2 else None
    # the floor: glassed ground split down the middle, the last magic circle still faintly there
    for x in range(-15, 16):
        for z in range(-15, 16):
            if math.hypot(x, z) < 15: s.set(x, 4, z, "crying_obsidian" if abs(side[z + s.hz, x + s.hx]) < 1.2 else ("black_stained_glass", "obsidian", "smooth_basalt") if side[z + s.hz, x + s.hx] > 0 else ("light_blue_concrete", "packed_ice", "cyan_terracotta")), s.set(x, 3, z, "shroomlight" if (x * 5 + z * 3) % 11 == 0 else "obsidian")
    rune_ring(s, 0, 4, 0, 13, "gilded_blackstone", "sea_lantern", 9)
    for i in range(24):                                                 # ground that never came down
        a, r, y = i * 2.4, 4 + (i * 7) % 19, 22 + i * 1.5
        x, z = r * COS(a), r * SIN(a)
        s.blob(x, y, z, 1.3 + (i % 5) * .55, ("deepslate", "tuff", "packed_ice" if x < 0 else "magma_block", "coarse_dirt"), .8, .35)
    for y, r, c in ((26, 17, "light_blue_stained_glass"), (34, 12, "orange_stained_glass"), (42, 8, "light_blue_stained_glass"), (49, 4, "orange_stained_glass")):
        for i in range(int(r * 8)):
            if i * 11 // int(r * 8) % 3: s.set(r * COS(i * TAU / int(r * 8)), y + 2 * SIN(i * TAU / int(r * 8) + r), r * SIN(i * TAU / int(r * 8)), c)
    s.path([(0, 74), (0, 14)], ("gravel", "coarse_dirt", "tuff"), 2)
    keep = [(0, 0, 50), (0, 58, 8)]
    s.grove(14, lambda x, z: s.fir(x, z, s.r.randint(11, 17), snow=True), 7, keep, lambda x, z: x < -8, r=1), s.grove(14, lambda x, z: s.bigtree(x, z, "dead", s.r.randint(8, 13), 5, .9), 8, keep, lambda x, z: x > 4, r=1), s.boulders(12, ("stone", "tuff", "deepslate"), keep=keep), s.garden(("dead_bush", "azure_bluet"), .3, tall=False)
    s.place("wizards_crater", 0, 5, 0, 12), s.person("anima_survivor", 5, s.g(5, 5) + 1, 5, 135)
    s.dock()
    return s


@site
def east_bridge():
    """Rosehaven's east bridge: a long stone bridge with crooked shop houses built on it, a gate tower at each side and boats under its arches."""
    s = Site("east_bridge", "Rosehaven's East Bridge", (62, 24), 48, 67)
    top = lambda x: 2 + round(6 * COS(min(1, abs(x) / 58) * 1.5708))
    for x in range(-62, 63):
        y, u = top(x), (x + 62) % 20 - 10
        rise = y - 2 - max(0, abs(u) - 4) ** 2 * .22
        for z in range(-8, 9):
            for yy in range(s.y0, y):
                if abs(u) >= 8 or yy >= rise: s.set(x, yy, z, STONE)
            s.set(x, y, z, ("polished_andesite", "stone_bricks", "andesite", "stone_bricks") if abs(z) < 6 else "stone_bricks"), s.box(x, y + 1, z, x, y + 9, z, "air")
            s.ground[x, z] = y
        for z in (-8, 8): s.set(x, y + 1, z, "stone_brick_wall" if x % 5 else "chiseled_stone_bricks"), s.set(x, y + 2, z, "lantern") if x % 10 == 0 else None
        if abs(u) == 10 or u == 9:                                      # cutwaters with little half round bays
            for q in (-1, 1): s.cyl(x, s.y0, y, q * 9, 2.6, STONE), s.tube(x, y + 1, y + 1, q * 10, 2, "stone_brick_wall") if u != 9 else None
    # shop houses hanging over the water on brackets
    looks = (("orange_terracotta", "brick"), ("white_terracotta", "dark_prismarine"), ("yellow_terracotta", "purpur"), ("light_blue_terracotta", "deepslate_tile"), ("white_terracotta", "brick"), ("pink_terracotta", "dark_prismarine"))
    for i, (x, q) in enumerate(((-34, -1), (-20, 1), (-22, -1), (22, 1), (20, -1), (34, 1))):
        w, r = looks[i]
        z0, z1 = (-13, -6) if q < 0 else (6, 13)
        y = top(x)
        s.box(x - 5, y, z0, x + 4, y + 2, z1, "stone_bricks"), [s.line((x + a, y - 5, q * 8), (x + a, y - 1, q * 13), "dark_oak_wood") for a in (-5, -1, 4)]
        s.cottage(x - 5, z0, x + 4, z1, y, 2, w, "dark_oak_log", r + "_stairs", {"brick": "bricks", "purpur": "purpur_block", "deepslate_tile": "deepslate_tiles"}.get(r, r), door="s" if q < 0 else "n", jetty=False, high=4)
        for a in range(-4, 4): s.set(x + a, y + 5, -5 if q < 0 else 5, f"{('red', 'blue', 'green', 'purple', 'orange', 'cyan')[i]}_wool" if a % 2 else "white_wool")
    for x in (-52, 52):                                                 # gate towers with an arch, banners
        y = top(x)
        for q in (-1, 1): s.box(x - 4, s.y0, q * 7 - 3, x + 4, y + 16, q * 7 + 3, STONE), s.box(x - 5, y + 16, q * 7 - 4, x + 5, y + 17, q * 7 + 4, "polished_andesite"), s.cone(x, y + 18, q * 7, 6, 10, "bricks"), s.set(x, y + 29, q * 7, "gold_block"), s.set(x, y + 30, q * 7, "lightning_rod"), [s.box(x + a * 4, y + 9, q * 7 - 1, x + a * 4, y + 12, q * 7 + 1, "yellow_stained_glass") for a in (-1, 1)], [s.box(x + a * 5, y + 3, q * 6, x + a * 5, y + 8, q * 6, "red_wool") for a in (-1, 1)]
        s.box(x - 3, y + 10, -4, x + 3, y + 14, 4, STONE), s.box(x - 4, y + 15, -4, x + 4, y + 15, 4, "polished_andesite"), arch(s, x + 4, -4, x + 4, 4, y, 10, "polished_andesite", .7), arch(s, x - 4, -4, x - 4, 4, y, 10, "polished_andesite", .7)
        for xx in range(x - 5, x + 6): s.box(xx, top(xx) + 1, -3, xx, top(xx) + 6, 3, "air")
        s.set(x, y + 9, 0, "lantern[hanging=true]")
    # the middle: a wider plaza with a fountain-less open floor for the fight, statues on the rails
    s.box(-9, 6, -11, 9, 8, 11, STONE), s.box(-9, 8, -11, 9, 8, 11, ("polished_andesite", "stone_bricks", "andesite")), s.box(-9, 9, -11, 9, 16, 11, "air"), rune_ring(s, 0, 8, 0, 7, "smooth_quartz", "sea_lantern", 5)
    for z in (-11, 11): s.box(-9, 9, z, 9, 9, z, "stone_brick_wall"), [s.box(x, 9, z, x, 11, z, "quartz_pillar") or s.set(x, 12, z, "gold_block") or s.set(x, 13, z, "lantern") for x in (-9, 9)]
    for x in (-9, 9): [s.box(x, 9, q * 9, x, 9, q * 11, "stone_brick_wall") for q in (-1, 1)]
    for q in (-1, 1): s.boat(q * 26, q * 18 if q > 0 else -18, 1, ("white", "red")[q > 0], .55)
    for x, z in ((-42, 1), (42, -1)): s.box(x, s.y0, 0, x, s.y0, 0, STONE)
    for z in (-1, 1):                                                   # stairs out of the water on both sides
        y = top(-42)
        s.box(-43, s.y0, z * 9, -41, y, z * 9, STONE), s.box(-43, y + 1, z * 8, -41, y + 3, z * 9, "air"), s.sea_ladder(-42, z * 10, y, z)
    s.place("magnolia_east_bridge", 0, 9, 0, 12)
    return s
