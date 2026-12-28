"""What fills the smaller landmarks (Evan, Dec 25 2026: "more creative, filled out, expansive"): hamlets, farms, markets, baths and
paths added on top of the first builds. make_sites.py runs MORE[name](site) after the site's own function; its people and
places stay where they were, so quests don't change. A landmark whose plan changes needs a higher number in REVISION: then
/fc quest setup takes the old one back and builds the new one in its place."""
import math

from sites_towns import COBBLE, ROAD, STONE, stall, town_houses

COS, SIN, TAU = math.cos, math.sin, math.tau
MORE, REVISION = {}, {}
#: Quest people added to a landmark that already stands, with no change to its blocks (Evan, Dec 28 2026: quest givers
#: where each story happens). Setup brings a missing person to a standing landmark, so no REVISION is needed. Like
#: everyone else at a landmark they also stand in its copies in the wild. name -> [(person, x, y, z, yaw)].
PEOPLE = {
    "cube_shadow": [("cube_shore_lookout", 3, 4, 2, 180)],
    "face_canyon": [("face_canyon_surveyor", 3, 4, 8, 180)],
    "sky_labyrinth": [("labyrinth_gatekeeper", 0, 130, 37, 180)],
    "eclipse_gate": [("eclipse_gate_scholar", 3, 5, 6, 180)],
    "nirvana": [("nirvana_survivor", 3, 45, 52, 180)],
    "tenrou_airship": [("airship_deserter", 3, 47, 26, 180)],
    "sun_village": [("flame_keeper", 3, 13, 45, 180)],
    "twilight_ogre": [("ogre_hall_clerk", 3, 5, 22, 180)],
}
REVISION["council_hall"] = 1                                        # Dec 26 2026: seats, boards and furniture
REVISION["quest_village"] = 1                                       # Dec 26 2026: the way on to the Story Quarters


#: A chest at every story landmark that waits for each player (FindChests, loot table finds/landmark): Evan, Dec 28 2026,
#: places to explore outside the story. It stands in the shared world and in every copy in the wild. The spot is a place
#: named find_<landmark>; setup puts the chest there. name -> (x, y, z).
FINDS = {
    "hakobe": (-24, 5, 57),
    "daybreak": (0, 5, 60),
    "eisenwald_station": (-4, 3, 0),
    "oshibana_station": (-20, 3, 12),
    "clover_canyon": (7, 25, 0),
    "clover_valley": (20, 5, 24),
    "galuna_village": (13, 5, 0),
    "phantom_lord": (4, 89, -14),
    "spirit_grave": (-4, 27, -20),
    "akane_resort": (4, 4, 78),
    "tower_of_heaven": (5, 5, 0),
    "eclipse_gate": (-4, 5, 6),
    "worth_woodsea": (-4, 6, 14),
    "nirvana": (-4, 46, 52),
    "windmill_hall": (-14, 5, 16),
    "twilight_ogre": (-4, 5, 22),
    "sky_labyrinth": (0, 130, 30),
    "sun_village": (4, 5, -38),
    "councillor_house": (4, 6, 10),
    "face_canyon": (-4, 4, 8),
    "cube_shadow": (-4, 4, 2),
    "tenrou_airship": (-4, 47, 26),
    "old_guild_ruins": (4, 6, 10),
    "lacrima_mine": (4, 5, -18),
    "dragon_grave": (4, 6, 6),
    "rune_tower": (-2, 4, 18),
    "exceed_lookout": (-4, 53, 6),
    "dark_guild_hideout": (4, 5, 26),
    "moonlit_shrine": (4, 5, 2),
    "wizards_crater": (4, 5, 0)
}


def more(revision):
    def add(f):
        MORE[f.__name__], REVISION[f.__name__] = f, revision
        return f
    return add


# ---- pieces ----
def garland(s, p, q, lights=("lantern[hanging=true]",), sag=3, every=3):
    """A rope of lanterns between two points."""
    n = max(4, int(math.dist(p, q)))
    for i in range(n + 1):
        t = i / n
        x, y, z = p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t - sag * 4 * t * (1 - t), p[2] + (q[2] - p[2]) * t
        if s.get(x, y, z) in ("air", ""): s.set(x, y, z, "chain[axis=x]" if abs(q[0] - p[0]) > abs(q[2] - p[2]) else "chain[axis=z]")
        if i % every == 1 and s.get(x, y - 1, z) in ("air", ""): s.set(x, y - 1, z, lights[i // every % len(lights)])


def fountain(s, x, z, y, stone="polished_andesite", top="sea_lantern", r=5):
    s.disc(x, y, z, r + 1, COBBLE), s.disc(x, y + 1, z, r, stone, r - 1.3), s.disc(x, y + 1, z, r - 1.3, "water")
    s.box(x, y + 1, z, x, y + 4, z, stone), s.disc(x, y + 4, z, 1.7, stone), s.set(x, y + 5, z, top)


def well(s, x, z, y, roof=("dark_oak_stairs", "dark_oak_planks")):
    s.level(x - 3, z - 3, x + 3, z + 3, y, COBBLE), s.tube(x, y - 2, y + 1, z, 2.3, "mossy_cobblestone"), s.box(x - 1, y - 2, z - 1, x + 1, y, z + 1, "water")
    [s.box(x + q, y + 1, z, x + q, y + 4, z, "oak_fence") for q in (-2, 2)], s.pitched(x - 2, z - 2, x + 2, z + 2, y + 5, *roof, over=0)


def field(s, x0, z0, x1, z1, y, crops=("wheat[age=7]", "carrots[age=7]", "potatoes[age=7]", "beetroots[age=3]"), fence="oak_fence", gate="s"):
    """A fenced field in rows, each crop its own bed, with a ditch every sixth row and a scarecrow."""
    s.level(x0, z0, x1, z1, y, "dirt"), s.walls(x0, y + 1, z0, x1, y + 1, z1, fence)
    mx, mz = (x0 + x1) // 2, (z0 + z1) // 2
    for x in range(x0 + 1, x1):
        for z in range(z0 + 1, z1):
            if (x - x0) % 6 == 0: s.set(x, y, z, "water")
            else: s.set(x, y, z, "farmland[moisture=7]"), s.set(x, y + 1, z, crops[(x - x0) // 6 % len(crops)])
    s.set(mx, y, mz, "dirt"), s.box(mx, y + 1, mz, mx, y + 2, mz, fence), s.box(mx - 1, y + 3, mz, mx + 1, y + 3, mz, "hay_block"), s.set(mx, y + 4, mz, "carved_pumpkin[facing=south]")
    gx, gz = {"s": (mx + 2, z1), "n": (mx + 2, z0), "w": (x0, mz + 2), "e": (x1, mz + 2)}[gate]
    s.set(gx, y + 1, gz, "air")


def pen(s, x0, z0, x1, z1, y, fence="spruce_fence"):
    s.level(x0, z0, x1, z1, y, ("grass_block", "coarse_dirt", "grass_block")), s.walls(x0, y + 1, z0, x1, y + 1, z1, fence)
    s.box(x0 + 1, y + 1, z0 + 1, x0 + 2, y + 1, z0 + 2, "hay_block"), s.set(x1 - 1, y + 1, z0 + 1, "water_cauldron[level=3]")


def square(s, x, z, r, y, floor=COBBLE):
    """A round paved square cut level into the land."""
    s.level(round(x - r), round(z - r), round(x + r), round(z + r), y, ("grass_block", "moss_block", "grass_block")), s.disc(x, y, z, r, floor)


def lane(s, pts, y, floor=COBBLE, w=2):
    """A level street through (x, z) points with clear air over it."""
    for (x0, z0), (x1, z1) in zip(pts, pts[1:]):
        n = max(abs(x1 - x0), abs(z1 - z0)) * 2 + 1
        s.ledge([(x0 + (x1 - x0) * i / n, y, z0 + (z1 - z0) * i / n) for i in range(n + 1)], floor, w, 7, "stone", 4)


def climb_to(s, pts, floor=ROAD, w=1.8):
    """A path through (x, y, z) points, laid as steps no higher than one block."""
    for a, b in zip(pts, pts[1:]):
        n = max(int(max(abs(b[0] - a[0]), abs(b[2] - a[2]))) * 2, abs(b[1] - a[1]) * 2, 2)
        s.ledge([(a[0] + (b[0] - a[0]) * i / n, round(a[1] + (b[1] - a[1]) * i / n), a[2] + (b[2] - a[2]) * i / n) for i in range(n + 1)], floor, w, 6, "stone", 6)


def bath(s, x, z, r, y, rim=("andesite", "stone", "cobblestone", "mossy_cobblestone")):
    """A steaming hot spring among rocks."""
    s.cyl(x, y - 3, y, z, r + 1.6, rim), s.cyl(x, y - 1, y, z, r, "water"), s.disc(x, y - 2, z, r, "magma_block"), s.disc(x, y - 2, z, r - 1, rim)
    s.box(round(x - r - 2), y + 1, round(z - r - 2), round(x + r + 2), y + 6, round(z + r + 2), "air")
    for i in range(9): s.blob(x + (r + 1.6) * COS(i * .7), y + .6, z + (r + 1.6) * SIN(i * .7), 1.2, rim, .8, .2) if i % 9 not in (2, 3) else None


def tent(s, x, z, y, colour="white", w=4, d=5):
    for i in range(w + 1):
        for q in (-1, 1): s.box(x + q * (w - i), y + 1 + i, z - d, x + q * (w - i), y + 1 + i, z + d, f"{colour}_wool")
    s.box(x, y + 1, z - d, x, y + w + 1, z - d, "spruce_log"), s.box(x - 2, y + 1, z, x - 2, y + 1, z + 2, "hay_block"), s.set(x + 1, y + 1, z - 2, "lantern")


def cart(s, x, z, y, load=("hay_block", "pumpkin", "barrel")):
    s.box(x - 2, y + 2, z - 1, x + 2, y + 2, z + 1, "spruce_planks"), [s.set(x + a, y + 1, z + b, "dark_oak_trapdoor[facing=" + ("south" if b > 0 else "north") + ",open=true]") for a in (-1, 1) for b in (-2, 2)]
    [s.set(x + a, y + 3, z + b, load) for a in (-1, 0, 1) for b in (-1, 0, 1) if (a + b) % 2 == 0], s.box(x + 3, y + 2, z, x + 5, y + 2, z, "spruce_fence")


# ---- the landmarks ----
@more(1)
def clover_valley(s):
    """Greenhollow Town below the guild masters' hall: a market square with a clover fountain, terraces of flowers, farms and an inn."""
    y = 6
    square(s, 38, -34, 15, y), square(s, -30, 34, 9, 5)
    looks = (("white_terracotta", "stripped_oak_log", "dark_prismarine", "dark_prismarine", "spruce", "spruce_planks"), ("lime_terracotta", "dark_oak_log", "dark_oak", "dark_oak_planks", "oak", "oak_planks"),
             ("yellow_terracotta", "spruce_log", "dark_prismarine", "dark_prismarine", "dark_oak", "dark_oak_planks"))
    s.town = y
    town_houses(s, [(21, -64, 11, 9, 3, "s", "x"), (37, -64, 10, 9, 2, "s", "x"), (57, -50, 9, 10, 2, "w", "z"), (57, -34, 9, 11, 3, "w", "z"), (10, -48, 9, 10, 2, "e", "z"), (44, -14, 10, 9, 2, "n", "x"), (26, -14, 10, 9, 3, "n", "x")], looks)
    lane(s, [(28, -52), (52, -52), (52, -20), (28, -20), (24, -34), (28, -52)], y), lane(s, [(24, -34), (0, -12), (-10, -8)], y, ROAD)
    fountain(s, 38, -34, y, "smooth_quartz", "sea_lantern")
    for i in range(3):                                                  # the clover over the fountain
        a = i * TAU / 3 - 1.57
        s.ball(38 + 2.6 * COS(a), y + 9, -34 + 2.6 * SIN(a), 2.2, ("lime_stained_glass", "green_stained_glass")), s.set(38 + 2.6 * COS(a), y + 9, -34 + 2.6 * SIN(a), "sea_lantern")
    s.box(38, y + 5, -34, 38, y + 8, -34, "emerald_block")
    for i, (x, z) in enumerate(((28, -44), (45, -44), (28, -28), (45, -28))): stall(s, x, z, y, ("lime", "yellow", "green", "white")[i], (("melon", "cake", "pumpkin"), ("barrel", "hay_block", "bee_nest"), ("flowering_azalea", "melon", "cake"), ("pumpkin", "barrel", "honey_block"))[i])
    posts = [(30, -46), (47, -46), (47, -22), (30, -22)]
    for x, z in posts: s.box(x, y + 1, z, x, y + 8, z, "stripped_oak_log")
    for a, b in zip(posts, posts[1:] + posts[:1]): garland(s, (a[0], y + 8, a[1]), (b[0], y + 8, b[1]))
    for k in range(4):                                                  # flower terraces up the western hill
        for x in range(-70, -46):
            for z in range(14 + k * 6, 20 + k * 6):
                h = s.g(x, z, 0)
                if h > 2 and not s.solid(x, h + 1, z): s.set(x, h, z, "grass_block"), s.set(x, h + 1, z, ("red_tulip", "yellow_carpet", "pink_tulip", "cornflower", "white_tulip")[(k * 2) % 5] if k != 3 else "allium")
    field(s, -26, 48, -8, 62, 4), pen(s, 8, 50, 24, 62, 4), s.level(-46, 26, -36, 38, 5, COBBLE)
    s.town = 5
    town_houses(s, [(-46, 27, 9, 10, 2, "e", "z")], looks[1:]), well(s, -30, 34, 5), cart(s, -28, 43, 5)
    for x, z in ((-4, 60), (-20, 24), (18, -34), (56, -22), (24, -56)): s.lamp(x, z)


@more(1)
def sun_village(s):
    """The giants' children's things and a hot spring under the ice, a tame mammoth's bones, and the treasure hunters' warm camp."""
    y = 4
    ICE = ("packed_ice", "blue_ice", "light_blue_stained_glass", "packed_ice")
    # a giant's hammer, left standing in the ground, and a shield as big as a house
    s.box(66, y - 3, 26, 70, y + 30, 30, "stripped_dark_oak_wood"), s.box(56, y + 26, 21, 80, y + 40, 35, "iron_block"), s.box(61, y + 26, 21, 63, y + 40, 35, "polished_deepslate"), s.box(73, y + 26, 21, 75, y + 40, 35, "polished_deepslate"), s.walls(56, y + 26, 21, 80, y + 28, 35, "gold_block"), s.walls(56, y + 38, 21, 80, y + 40, 35, "gold_block")
    for i in range(18): s.curve([(68 + 6 * COS(i), y, 28 + 6 * SIN(i)), (68 + 3 * COS(i), y + 6 + i % 5 * 3, 28 + 3 * SIN(i))], ICE, 1.6, .4, "free")
    for a in range(-13, 14):
        for b in range(-13, 14):
            d = math.hypot(a, b)
            if d < 13.5: s.box(-66 - round(d * .15), y + 13 + b, 26 + a, -65, y + 13 + b, 26 + a, "gold_block" if d > 11.5 or d < 3 else "red_terracotta" if (a > 0) == (b > 0) else "blue_terracotta")
    # the treasure hunters' camp by the landing: tents in a ring, a big fire, sledges of loot
    s.level(-40, 60, -16, 84, y, "snow_block", "stone")
    for i, c in enumerate(("red", "light_blue", "white", "orange")):
        a = i * TAU / 4 + .5
        tent(s, round(-28 + 8 * COS(a)), round(72 + 8 * SIN(a)), y, c, 3, 3)
    s.disc(-28, y, 72, 3, ("cobblestone", "gravel")), s.set(-28, y + 1, 72, "campfire[lit=true]"), [s.box(-28 + 4 * COS(i * 1.57), y + 1, 72 + 4 * SIN(i * 1.57), -28 + 4 * COS(i * 1.57), y + 1, 72 + 4 * SIN(i * 1.57), "stripped_spruce_log") for i in range(4)]
    cart(s, -20, 64, y, ("gold_block", "barrel", "packed_ice")), s.flag(-38, y + 1, 62, 11, "red"), s.lamp(-18, 82), s.lamp(-38, 82)
    # the giants' bath: a spring warm enough to melt the ice round it, with a wooden bucket like a tower
    bath(s, 36, 46, 8, y), s.tube(50, y + 1, y + 11, 50, 5, "stripped_spruce_wood"), s.disc(50, y + 1, 50, 5, "spruce_planks"), s.cyl(50, y + 2, y + 8, 50, 4, "packed_ice")
    for h in (3, 9): s.tube(50, y + h, y + h, 50, 5.6, "iron_block")
    lane(s, [(-24, 66), (-20, 40), (-8, 34)], y, ("snow_block", "gravel", "packed_ice")), lane(s, [(26, 46), (14, 34), (8, 30)], y, ("snow_block", "gravel", "packed_ice"))
    # a snowman no smaller than its makers
    for r, h in ((8, 6), (6, 17), (4.4, 26)): s.ball(-84, y + h, -10, r, "snow_block")
    s.curve([(-80, y + 26, -10), (-74, y + 25, -10)], "orange_terracotta", 1.2, .4), [s.set(-80, y + 28, -10 + q, "coal_block") for q in (-2, 2)], s.cyl(-84, y + 30, y + 35, -10, 3.4, "black_wool"), s.disc(-84, y + 30, -10, 5.4, "black_wool")
    for q in (-1, 1): s.curve([(-84, y + 18, -10 + q * 6), (-80, y + 23, -10 + q * 14)], "dark_oak_wood", 1, .5)


@more(1)
def galuna_village(s):
    """The village grows out of its palisade: houses on stilts over the lagoon, a fishing pier, and the moon-watchers' stair of stones."""
    for i, (x, z) in enumerate(((-6, 44), (10, 46), (24, 40), (-20, 40))):   # stilt houses joined by walkways
        y = 4
        [s.box(x + a, s.y0 + 8, z + b, x + a, y + 5, z + b, "jungle_log") for a in (-4, 4) for b in (-4, 4)]
        s.box(x - 5, y, z - 5, x + 5, y, z + 5, "jungle_planks"), s.box(x - 5, y + 1, z - 5, x + 5, y + 12, z + 5, "air"), s.walls(x - 5, y + 1, z - 5, x + 5, y + 1, z + 5, "jungle_fence")
        s.walls(x - 3, y + 1, z - 3, x + 3, y + 4, z + 3, ("stripped_jungle_log", "packed_mud", "mud_bricks")), s.box(x, y + 1, z - 3, x + 1, y + 3, z - 3, "air"), s.box(x, y + 1, z - 5, x + 1, y + 1, z - 5, "air"), s.cone(x, y + 5, z, 6.4, 8, "hay_block", True)
        s.set(x, y + 4, z, "soul_lantern[hanging=true]"), s.set(x + 2, y + 1, z + 2, "barrel"), s.box(x - 2, y + 1, z + 1, x - 2, y + 1, z + 2, "purple_wool")
    for x in range(-26, 31):
        for z in (32, 33, 34): s.set(x, 4, z, "jungle_planks"), s.box(x, 5, z, x, 7, z, "air")
        if x % 6 == 0: s.box(x, s.y0 + 8, 33, x, 3, 33, "jungle_log"), s.box(x, 5, 35, x, 6, 35, "jungle_fence"), s.set(x, 7, 35, "soul_lantern")
    for x, z in ((-6, 44), (10, 46), (24, 40), (-20, 40)): s.box(x, 4, 34, x + 1, 4, z - 5, "jungle_planks"), s.box(x, 5, 34, x + 1, 7, z - 5, "air")
    s.box(-1, 4, 26, 1, 4, 34, "jungle_planks"), s.box(-1, 5, 26, 1, 7, 34, "air")
    # the moon-watchers' place on the hill: standing stones round an altar of amethyst
    x, z = -40, -14
    y = max(4, s.g(-32, -14))
    s.pad(-31, -15, 6, y, ("moss_block", "purpur_block", "grass_block"), "stone", 14)
    for i in range(8): s.box(-31 + 5 * COS(i * .785), y + 1, -15 + 5 * SIN(i * .785), -31 + 5 * COS(i * .785), y + 4 + i % 3, -15 + 5 * SIN(i * .785), ("mossy_cobblestone", "stone", "purpur_pillar"))
    s.box(-32, y + 1, -16, -30, y + 1, -14, "purpur_block"), s.set(-31, y + 2, -15, "amethyst_cluster[facing=up]"), s.set(-32, y + 2, -14, "soul_lantern")
    for i, (x, z) in enumerate(((44, 14), (48, 22), (40, 26))): s.boat(x, z, 1, ("purple", "white", "magenta")[i], .5)
    for a in (.3, 1.2, 2.6, 3.7, 4.6, 5.9):
        p, q = (0, 13, 0), (20 * COS(a), 11, 20 * SIN(a))
        garland(s, p, q, ("soul_lantern[hanging=true]", "lantern[hanging=true]"), 2, 4)
    s.box(0, 5, 0, 0, 13, 0, "stripped_jungle_log"), s.disc(0, 14, 0, 1.5, "bone_block")


@more(1)
def windmill_hall(s):
    """Round the shrunken guild's hall: a second little mill on the stream, an orchard, bee-hives, a barn and a table long enough for the whole guild."""
    y = 4
    s.town = y
    town_houses(s, [(-46, -24, 11, 9, 2, "s", "x"), (-6, 32, 10, 9, 2, "n", "x")], (("red_terracotta", "stripped_spruce_log", "spruce", "spruce_planks", "birch", "birch_planks"), ("white_terracotta", "oak_log", "dark_oak", "dark_oak_planks", "spruce", "spruce_planks")))
    lane(s, [(-40, -12), (-30, 6), (-24, 14), (-8, 24)], y, ROAD, 1.6)
    s.box(-28, y + 1, 18, -15, y + 1, 18, "spruce_slab[type=top]"), [s.set(x, y + 2, 18, ("cake", "lantern", "potted_poppy", "candle[candles=3,lit=true]")[i % 4]) for i, x in enumerate(range(-27, -15, 3))]
    for z in (16, 20): [s.set(x, y + 1, z, "spruce_stairs[facing=" + ("south" if z < 18 else "north") + "]") for x in range(-28, -15, 2)]
    for x in (-30, -13): s.box(x, y + 1, 18, x, y + 7, 18, "spruce_fence")
    garland(s, (-30, y + 7, 18), (-13, y + 7, 18), ("lantern[hanging=true]",), 1)
    for i in range(3):                                                  # an orchard in rows with hives between
        for k in range(3):
            x, z = -50 + i * 8, -2 - k * 0 + k * 8 - 40
            h = s.g(x, z, 0)
            if h > 2 and s.free_ground(x, z, 1): s.box(x, h + 1, z, x, h + 4, z, "oak_log"), s.blob(x, h + 6, z, 2.9, ("oak_leaves[persistent=true]", "flowering_azalea_leaves[persistent=true]", "oak_leaves[persistent=true]"), .8, .2, only="free")
    for x, z in ((-34, 12), (-36, 16), (-34, 20)):
        h = s.g(x, z, 0)
        if h > 2: s.box(x, h + 1, z, x, h + 1, z, "spruce_fence"), s.set(x, h + 2, z, "beehive[facing=east]")
    pen(s, -46, 30, -32, 40, y)
    s.level(4, 44, 20, 54, y, ROAD), cart(s, 10, 48, y), tent(s, 17, 50, y, "orange", 3, 3)


@more(1)
def spirit_grave(s):
    """The path to the grave becomes a pilgrims' way: a gate of twelve stars, lanterns down the steps, a chapel of glass, and constellations laid in the ground."""
    signs = ("light_blue_stained_glass", "yellow_stained_glass")
    y = 5
    square(s, -6, 30, 9, y, ("smooth_quartz", "calcite", "smooth_quartz"))
    for i in range(12):                                                 # twelve pillars, one for each golden key
        a = i * TAU / 12 + .26
        x, z = round(-6 + 8 * COS(a)), round(30 + 8 * SIN(a))
        s.box(x, y + 1, z, x, y + 5, z, "quartz_pillar"), s.set(x, y + 6, z, "gold_block"), s.set(x, y + 7, z, "soul_lantern")
    s.disc(-6, y, 30, 5, "blue_terracotta"), s.disc(-6, y, 30, 5.4, "gold_block", 4.6)
    for p in ((-3, -2), (-1, 0), (1, -1), (3, 1), (2, 3), (-2, 2)): s.set(-6 + p[0], y, 30 + p[1], "sea_lantern")
    # the chapel: a small round hall with a dome of coloured glass
    x, z, h = -34, 16, y
    s.level(-43, 8, -25, 26, h, ("grass_block", "moss_block")), s.cyl(x, h, h, z, 7.4, "smooth_quartz"), s.tube(x, h + 1, h + 7, z, 7, ("calcite", "white_terracotta", "calcite")), s.cyl(x, h + 1, h + 7, z, 6, "air")
    for i in range(8):
        a = i * TAU / 8 + .39
        s.box(x + 7 * COS(a), h + 1, z + 7 * SIN(a), x + 7 * COS(a), h + 9, z + 7 * SIN(a), "quartz_pillar")
        for w in (-.2, 0, .2): s.box(x + 6.6 * COS(a + .39 + w), h + 3, z + 6.6 * SIN(a + .39 + w), x + 6.6 * COS(a + .39 + w), h + 6, z + 6.6 * SIN(a + .39 + w), signs[i % 2])
    s.ball(x, h + 8, z, 7, signs, 6, 1), s.cyl(x, h + 1, h + 7, z, 5.6, "air"), s.box(x + 5, h + 1, z - 1, x + 8, h + 4, z + 1, "air"), s.box(x + 5, h, z - 1, x + 9, h, z + 1, "smooth_quartz")
    s.box(x - 4, h + 1, z - 1, x - 3, h + 1, z + 1, "smooth_quartz"), s.set(x - 4, h + 2, z, "sea_lantern"), [s.set(x - 1 + 2 * i, h + 1, z + q, "quartz_stairs[facing=east]") for i in range(2) for q in (-3, -2, 2, 3)], s.set(x, h + 14, z, "gold_block"), s.set(x, h + 15, z, "lightning_rod")
    lane(s, [(-24, 16), (-14, 24), (-8, 28)], y, ("calcite", "dirt_path", "smooth_quartz"), 1.6)
    for a in ((-20, 21), (-12, 40), (2, 36)): s.post(a[0], a[1], 2, "birch_fence", "soul_lantern")


@more(1)
def hakobe(s):
    """A climbers' village at the foot, a halfway lodge with a hot spring, ice sculptures, a wyvern skeleton in the glacier and cairns up the trail."""
    y = 4
    s.level(-62, 58, -46, 74, y, "snow_block", "stone"), s.level(-14, 62, 34, 82, y, "snow_block", "stone")
    s.town = y
    looks = (("spruce_planks", "stripped_spruce_log", "dark_oak", "dark_oak_planks", "spruce", "spruce_planks"), ("white_terracotta", "spruce_log", "spruce", "spruce_planks", "dark_oak", "dark_oak_planks"), ("light_blue_terracotta", "dark_oak_log", "deepslate_tile", "deepslate_tiles", "spruce", "spruce_planks"))
    s.r.seed(8)
    town_houses(s, [(2, 66, 10, 9, 2, "w", "z"), (20, 66, 10, 9, 3, "w", "z")], looks)
    lane(s, [(-28, 58), (-16, 72), (0, 78), (32, 79)], y, ("snow_block", "gravel", "packed_mud", "snow_block"))
    stall(s, -12, 64, y, "red", ("barrel", "cake", "pumpkin")), well(s, 15, 66, y, ("spruce_stairs", "spruce_planks")), tent(s, -54, 66, y, "orange", 4, 4), cart(s, -10, 78, y, ("spruce_log", "coal_block", "barrel"))
    for x, z in ((-6, 74), (15, 76), (30, 76), (-48, 60)): s.lamp(x, z, 4, y)
    # ice sculptures along the lane: a bear, a bird, a fairy's wings
    x, z = 36, 60
    s.pad(x, z, 6, y, "packed_ice", "stone", 16)
    s.box(x - 1, y + 1, z - 1, x + 1, y + 2, z + 1, "snow_block")
    for q in (-1, 1): s.curve([(x, y + 6, z), (x + q * 5, y + 12, z), (x + q * 7, y + 8, z)], ("blue_ice", "packed_ice"), 1.7, .5), s.curve([(x, y + 5, z), (x + q * 4, y + 4, z), (x + q * 6, y + 1, z)], ("light_blue_stained_glass", "packed_ice"), 1.4, .5)
    s.curve([(x, y + 2, z), (x, y + 6, z), (x, y + 9, z)], "packed_ice", 1.4, .8), s.ball(x, y + 11, z, 1.6, "blue_ice"), s.set(x, y + 3, z, "sea_lantern")
    # a wyvern's bones frozen in the glacier
    spine = [(24, s.g(24, 6) + 1, 6), (18, s.g(20, 16) + 4, 16), (22, s.g(22, 26) + 4, 26), (28, s.g(28, 36) + 2, 36)]
    s.curve(spine, "bone_block", 1.3, .6)
    for i in range(7):
        t = i / 6
        k = min(2, int(t * 3))
        u = t * 3 - k
        c = [spine[k][q] + (spine[k + 1][q] - spine[k][q]) * u for q in range(3)]
        for q in (-1, 1): s.curve([c, (c[0] + q * 4, c[1] + 2, c[2]), (c[0] + q * 5, c[1] - 3, c[2])], "bone_block", .7, .4)
    # the halfway lodge: a ledge beside the trail with a log house and a steaming pool
    found = None
    for a in range(0, 360, 6):                                          # a gentle shoulder of the west peak
        X, Z = round(-46 + 26 * COS(math.radians(a))), round(-34 + 26 * SIN(math.radians(a)))
        h = s.g(X, Z, 0)
        if 16 <= h <= 26 and math.hypot(X, Z + 14) > 34: found = (X, Z, h); break
    if found:
        X, Z, h = found
        s.pad(X, Z, 13, h, "snow_block", "stone", 18), s.cottage(X - 9, Z - 5, X + 1, Z + 3, h, 2, "spruce_planks", "stripped_spruce_log", "dark_oak_stairs", "dark_oak_planks", ("spruce_stairs", "spruce_planks"), "spruce_planks", door="s", flowers=False)
        bath(s, X + 7, Z + 2, 3, h), s.set(X - 2, h + 1, Z + 8, "campfire[lit=true]"), s.lamp(X + 2, Z + 9, 4, h)
    for i in range(18):                                                 # cairns and prayer flags on the lower slopes
        a, q = i * 2.4, 52 + i % 5 * 6
        X, Z = round(q * COS(a)), round(-10 + q * SIN(a))
        if s.free_ground(X, Z, 1): h = s.g(X, Z); s.box(X, h + 1, Z, X, h + 2 + i % 2, Z, "mossy_cobblestone"), s.set(X, h + 3 + i % 2, Z, "stone_button[face=floor]" if i % 3 else "lantern")


@more(1)
def eisenwald_station(s):
    """The iron town at work: a foundry with a glowing pour, a crane over the freight yard, water towers, workers' rows and a tavern sign over the square."""
    y = 2
    s.town = y
    # freight yard west of the tracks: crane, stacks of rails and crates, a second siding with wagons
    s.box(-30, y, 30, -16, y, 44, ("gravel", "cobblestone", "andesite"))
    s.box(-26, y + 1, 40, -24, y + 20, 42, "polished_blackstone"), s.box(-27, y + 20, 39, -5 - 10, y + 21, 43, "iron_block"), s.walls(-27, y + 22, 39, -15, y + 22, 43, "iron_bars"), s.box(-17, y + 9, 41, -17, y + 19, 41, "chain"), s.box(-19, y + 6, 39, -15, y + 8, 43, ("spruce_planks", "barrel"))
    for k, (x, z) in enumerate(((-29, 32), (-24, 32), (-20, 35))): s.box(x, y + 1, z, x + 2, y + 1 + k % 2, z + 3, ("iron_block", "raw_iron_block", "coal_block")[k])
    # the foundry: tall hall, open front, crucible pouring into moulds
    s.level(46, -22, 62, 6, y, COBBLE)
    s.box(47, y + 1, -20, 61, y + 13, 4, "bricks"), s.box(48, y + 1, -19, 60, y + 13, 3, "air"), s.pitched(47, -20, 61, 4, y + 14, "deepslate_tile_stairs", "deepslate_tiles", None, "z", 1, "bricks")
    for z in range(-18, 4, 5): s.box(47, y + 4, z, 47, y + 9, z + 2, "orange_stained_glass"), s.box(61, y + 4, z, 61, y + 9, z + 2, "orange_stained_glass")
    s.box(47, y + 1, -10, 47, y + 6, -6, "air"), s.cyl(56, y + 5, y + 9, -12, 3, "polished_blackstone"), s.cyl(56, y + 6, y + 10, -12, 2, "magma_block"), s.disc(56, y + 10, -12, 2, "shroomlight"), [s.box(56 + a, y + 1, -12 + b, 56 + a, y + 5, -12 + b, "polished_blackstone") for a in (-2, 2) for b in (-2, 2)]
    s.box(52, y + 1, -4, 58, y + 1, 1, "polished_blackstone"), s.box(53, y + 1, -3, 57, y + 1, 0, "magma_block"), s.box(50, y + 1, 2, 60, y + 1, 2, "anvil")
    for x, z in ((50, -17), (59, -17)): s.cyl(x, y + 12, y + 30, z, 2.2, "bricks"), s.cyl(x, y + 25, y + 31, z, 1.2, "air"), s.set(x, y + 27, z, "hay_block"), s.set(x, y + 28, z, "campfire[lit=true,signal_fire=true]")
    lane(s, [(36, 20), (54, 14), (56, 8)], y, COBBLE), lane(s, [(20, 4), (36, 6), (54, 10)], y, COBBLE)
    for x, z in ((-36, -32), (40, 42)):                                 # water towers on iron legs
        [s.box(x + a, y, z + b, x + a, y + 9, z + b, "polished_blackstone") for a in (-2, 2) for b in (-2, 2)], s.cyl(x, y + 10, y + 16, z, 3.6, ("dark_oak_planks", "spruce_planks")), s.disc(x, y + 12, z, 3.9, "iron_block", 3), s.disc(x, y + 15, z, 3.9, "iron_block", 3), s.cone(x, y + 17, z, 4.4, 4, "deepslate_tiles")
    fountain(s, -40, 6, y, "polished_deepslate", "lantern", 4)
    for a, b in (((-35, 7, 14), (-35, 7, -34)), ((19, 7, 14), (19, 7, 36))): garland(s, a, b, sag=2)


@more(1)
def oshibana_station(s):
    """The flower town in bloom: an opera of petals round the square, a canal with a stone bridge, a glasshouse, a harbour front and a wall of flower beds."""
    y = 2
    s.town = y
    # the glasshouse
    s.level(38, 20, 54, 42, y, ("grass_block", "moss_block")), s.walls(40, y + 1, 22, 52, y + 5, 40, "glass"), s.box(41, y + 1, 23, 51, y + 9, 39, "air")
    for z in range(22, 41, 3): s.curve([(40, y + 1, z), (40, y + 6, z), (46, y + 12, z), (52, y + 6, z), (52, y + 1, z)], "white_concrete", .5)
    for z in range(22, 41):
        for i in range(21):
            a = math.pi * i / 20
            if s.get(46 + 6 * COS(a), y + 6 + 5 * SIN(a), z) in ("air", ""): s.set(46 + 6 * COS(a), y + 6 + 5 * SIN(a), z, "glass")
    for z in range(24, 39):
        for x in (42, 43, 49, 50): s.set(x, y, z, "podzol"), s.set(x, y + 1, z, ("blue_orchid", "pink_tulip", "allium", "azalea", "flowering_azalea", "orange_tulip")[(x + z // 2) % 6])
    s.box(45, y, 21, 47, y, 40, "smooth_sandstone"), s.box(45, y + 1, 22, 47, y + 3, 22, "air"), s.bigtree(46, 34, "cherry", 7, 3, .7, y)
    # the round square with a stage shaped like an open flower
    square(s, -46, -42 + 0, 0, y)
    square(s, 60, 0, 8, y, ("smooth_sandstone", "polished_andesite", "smooth_sandstone")), lane(s, [(24, 2), (52, 1)], y, COBBLE)
    for i in range(8):
        a = i * TAU / 8
        s.curve([(60 + 3 * COS(a), y + 1, 3 * SIN(a)), (60 + 6 * COS(a), y + 4, 6 * SIN(a)), (60 + 7.4 * COS(a), y + 9, 7.4 * SIN(a))], ("pink_wool", "magenta_wool", "pink_concrete"), 1.5, .8) if i != 4 else None
    s.disc(60, y + 1, 0, 3.4, "yellow_terracotta"), s.set(60, y + 1, 0, "sea_lantern")
    # flower beds along every street and arches of blossom over the main one
    for z in range(-44, 45, 4):
        for x in (13, 25):
            if s.get(x, y + 1, z) == "air" and s.get(x, y + 1, z + 1) == "air" and s.solid(x, y, z): s.box(x, y, z, x, y, z + 1, "moss_block"), s.set(x, y + 1, z, "flowering_azalea"), s.set(x, y + 1, z + 1, ("pink_tulip", "red_tulip", "white_tulip"))
    for z in (-26, 0, 22):
        s.curve([(14, y + 1, z), (14, y + 7, z), (19, y + 10, z), (24, y + 7, z), (24, y + 1, z)], ("cherry_leaves[persistent=true]", "flowering_azalea_leaves[persistent=true]"), 1.1, .9, "free")
    fountain(s, -42, 2, y, "smooth_sandstone", "sea_lantern", 5)
    for q in (-1, 1): s.box(-42 + q * 7, y + 1, -1, -42 + q * 7, y + 1, 5, "spruce_stairs[facing=" + ("west" if q < 0 else "east") + "]")


@more(1)
def old_guild_ruins(s):
    """What stood round the hall: a fallen bell tower, broken houses with trees in them, an arena under moss, and a camp of scholars reading the stones."""
    MOSSY = ("mossy_stone_bricks", "stone_bricks", "mossy_cobblestone", "cracked_stone_bricks")
    y = 5
    # the bell tower, broken off, its top lying across the grass with the bell beside it
    s.pad(-38, 34, 7, 4, ("moss_block", "grass_block"), "stone", 30), s.tube(-38, 4, 19, 34, 5, MOSSY, 1.6)
    for i in range(20): a = i * .314; s.box(-38 + 5 * COS(a), 19, 34 + 5 * SIN(a), -38 + 5 * COS(a), 19 + round(4 + 4 * SIN(a * 2 + 1)), 34 + 5 * SIN(a), MOSSY)
    s.box(-34, 5, 33, -32, 8, 35, "air"), s.curve([(-28, 7, 38), (-14, 7, 46)], MOSSY, 4, 4.4), s.curve([(-29, 7, 38), (-13, 7, 46)], "air", 2.4, 2.8), s.ball(-8, 6, 50, 2.6, "gold_block"), s.ball(-8, 5, 50, 1.8, "air")
    # three houses without roofs
    for x, z, w, d in ((28, 24, 10, 9), (40, 28, 9, 10), (26, -48, 11, 9)):
        h = max(3, s.g(x + w // 2, z + d // 2, 4))
        s.level(x - 1, z - 1, x + w + 1, z + d + 1, h, ("moss_block", "grass_block", "mossy_cobblestone"))
        for u in range(w + 1):
            for v in range(d + 1):
                if u in (0, w) or v in (0, d): s.box(x + u, h + 1, z + v, x + u, h + 1 + (u * 7 + v * 5) % 6, z + v, MOSSY) if not (v == d and abs(u - w // 2) < 2) else None
        s.bigtree(x + w // 2, z + d // 2, "azalea", 8, 4, .9, h), s.set(x + 2, h + 1, z + 2, "decorated_pot")
    # the arena: three rings of seats sunk in the hill
    ax, az, h = -44, -8, 4
    for i in range(4): s.pad(ax, az, 13 - i * 2.4, h - i, ("mossy_stone_bricks", "moss_block", "stone_bricks") if i < 3 else ("sand", "gravel", "grass_block"), "stone", 16)
    for i in range(10):
        a = i * TAU / 10
        if i in (0, 9): continue
        s.box(ax + 12.4 * COS(a), h + 1, az + 12.4 * SIN(a), ax + 12.4 * COS(a), h + 4 + i * 3 % 5, az + 12.4 * SIN(a), ("chiseled_stone_bricks", "mossy_stone_bricks"))
    climb_to(s, [(-22, 4, -4), (-32, 4, -8), (-36, 2, -8), (-40, 1, -8)], ("mossy_stone_bricks", "gravel"))
    # the scholars' camp
    s.level(10, 38, 24, 48, 4, ("grass_block", "coarse_dirt")), tent(s, 14, 43, 4, "yellow", 3, 4), tent(s, 21, 43, 4, "white", 3, 4), s.set(17, 5, 47, "campfire[lit=true]"), s.box(11, 5, 48, 13, 5, 48, "chiseled_bookshelf"), s.set(12, 6, 48, "lantern"), s.lamp(24, 48, 3, 4)


@more(1)
def twilight_ogre(s):
    """A shanty town of debtors and gamblers under the ogre's walls: card tents, a fighting ring, a watch tower of bones and a pawnbroker's cart of heirlooms."""
    y = 4
    lane(s, [(0, 44), (-24, 46), (-34, 42)], y, ("cobbled_deepslate", "gravel", "tuff")), lane(s, [(0, 44), (22, 46), (32, 42)], y, ("cobbled_deepslate", "gravel", "tuff"))
    for i, (x, z, c) in enumerate(((-14, 42, "purple"), (-26, 41, "red"), (13, 42, "black"))): s.level(x - 4, z - 4, x + 4, z + 4, y, ("coarse_dirt", "gravel")), tent(s, x, z, y, c, 3, 3)
    # the ring: ropes, sand and a gong
    s.level(22, 36, 34, 48, y, ("coarse_dirt", "gravel")), s.box(23, y, 37, 33, y, 47, "sand"), [s.box(23 + a * 10, y + 1, 37 + b * 10, 23 + a * 10, y + 4, 37 + b * 10, "stripped_dark_oak_log") for a in (0, 1) for b in (0, 1)]
    for h in (2, 4): s.box(24, y + h, 37, 32, y + h, 37, "chain[axis=x]"), s.box(23, y + h, 38, 23, y + h, 46, "chain[axis=z]"), s.box(33, y + h, 38, 33, y + h, 46, "chain[axis=z]")
    s.box(36, y + 1, 40, 36, y + 5, 40, "dark_oak_log"), s.box(36, y + 1, 44, 36, y + 5, 44, "dark_oak_log"), s.box(36, y + 6, 40, 36, y + 6, 44, "dark_oak_log[axis=z]")
    for a in range(-1, 2):
        for b in range(-1, 2): s.set(36, y + 3 + a, 42 + b, "gold_block")
    cart(s, -18, 50, y, ("gold_block", "bookshelf", "barrel")), garland(s, (-9, 16, 38), (-30, 11, 44), ("soul_lantern[hanging=true]", "lantern[hanging=true]"), 2), garland(s, (9, 16, 38), (33, 9, 37), ("soul_lantern[hanging=true]", "lantern[hanging=true]"), 2)
    for q in (-1, 1): s.lamp(q * 7, 46, 5, y, "dark_oak_fence", "polished_blackstone")


@more(1)
def clover_canyon(s):
    """Life in the canyon: cliff houses with ladders, a rope bridge, a mine head on the rim with its own rails, and a painted wall."""
    rim = 24
    for i, (x, z0) in enumerate(((-34, -1), (28, -1), (-58, -1), (52, -1))):   # houses cut in the northern wall, doors to the river
        z = next((q for q in range(-4, -46, -1) if s.g(x, q, -99) >= 16), None)
        if z is None: continue
        h = 8 + i % 2 * 5
        s.box(x - 5, h, z - 8, x + 5, h, z + 3, "stripped_acacia_log[axis=x]"), s.box(x - 4, h + 1, z - 7, x + 4, h + 4, z - 1, "air"), s.walls(x - 5, h + 1, z - 8, x + 5, h + 5, z, ("orange_terracotta", "terracotta", "mud_bricks")), s.box(x - 5, h + 5, z - 8, x + 5, h + 5, z, "smooth_red_sandstone")
        s.box(x, h + 1, z, x + 1, h + 3, z, "air"), [s.box(x + q, h + 2, z, x + q, h + 3, z, "yellow_stained_glass_pane") for q in (-3, 3)], s.box(x - 5, h + 1, z + 1, x + 5, h + 4, z + 3, "air"), s.walls(x - 5, h + 1, z + 1, x + 5, h + 1, z + 3, "acacia_fence"), s.set(x - 2, h + 4, z - 4, "lantern[hanging=true]"), s.box(x - 3, h + 1, z - 6, x - 3, h + 1, z - 5, "orange_wool"), s.set(x + 3, h + 1, z - 6, "barrel")
        s.set(x + 5, h + 1, z + 2, "air"), s.box(x + 6, 1, z + 2, x + 6, h, z + 2, "acacia_log")
        for yy in range(1, h + 1): s.set(x + 6, yy, z + 3, "ladder[facing=south]")
        for q in range(-4, 5, 4): s.box(x + q, h - 2, z + 2, x + q, h - 1, z + 2, "acacia_fence")
    # the mine head on the southern rim
    x, z = 34, 44
    h = s.g(x, z, rim)
    s.pad(x, z, 11, h, ("coarse_dirt", "red_sand", "gravel"), "terracotta", 20)
    for a, b in ((-3, -3), (3, -3), (-3, 3), (3, 3)): s.curve([(x + a, h, z + b), (x + a * .3, h + 14, z + b * .3)], "dark_oak_log", .9)
    s.disc(x, h + 14, z, 2.4, "dark_oak_planks"), s.curve([(x, h + 15, z - 3), (x, h + 18, z), (x, h + 15, z + 3)], "polished_blackstone", .7), s.box(x - 1, h - 6, z - 1, x + 1, h, z + 1, "air"), s.box(x - 1, h - 7, z - 1, x + 1, h - 7, z + 1, "hay_block"), s.walls(x - 2, h + 1, z - 2, x + 2, h + 1, z + 2, "dark_oak_fence"), s.box(x, h + 1, z + 1, x, h + 13, z + 1, "chain")
    for q in range(-9, -2): s.set(x + q, h + 1, z + 6, "rail[shape=east_west]")
    cart(s, x + 6, z - 5, h, ("raw_iron_block", "raw_copper_block", "coal_block")), s.lamp(x - 7, z - 4, 4, h)
    # the painted wall: suns and beasts in white and red clay
    for u in range(-66, -44):
        z = next((q for q in range(6, 46) if s.g(u, q, -99) >= 14), None)
        if z is None: continue
        for v in range(3, 13):
            if math.hypot((u + 55) / 1.1, v - 8) < 3.6 or (v in (4, 11) and u % 3 == 0) or (abs(u + 55) in (6, 7) and v % 2): s.set(u, v, z, "white_terracotta" if (u + v) % 5 else "red_terracotta") if s.solid(u, v, z) else None


@more(1)
def cube_shadow(s):
    """The ground under the Cube: a crashed skyship, the obelisks of nine gates, a chasm of soul fire and the watchers' last camp."""
    DARK = ("blackstone", "polished_blackstone_bricks", "deepslate_bricks")
    # nine obelisks round the clearing, each with its lit rune
    for i in range(9):
        a = i * TAU / 9 + .2
        x, z = round(26 * COS(a)), round(2 + 26 * SIN(a))
        h = s.g(x, z, 0)
        if h < 1 or abs(a - 1.57) < .35: continue
        s.box(x - 1, h - 1, z - 1, x + 1, h + 9 + i % 4 * 2, z + 1, DARK), s.box(x, h + 10 + i % 4 * 2, z, x, h + 12 + i % 4 * 2, z, "crying_obsidian")
        for q in (-2, 2): s.set(x + (1 if q > 0 else -1), h + 5, z, "shroomlight")
    # the wreck of a Council skyship, bow in the rock
    s.curve([(-34, 5, 12), (-24, 8, 20), (-14, 13, 26)], ("spruce_planks", "dark_oak_planks", "spruce_planks"), 3, 4.6), s.curve([(-34, 6, 12), (-24, 9.5, 20), (-14, 14.5, 26)], "air", 1.6, 3.4)
    for t in range(6): s.curve([(-32 + t * 3.4, 3 + t * 1.8, 16 + t * 2.6), (-35 + t * 3.2, 9 + t * 2, 13 + t * 2.4)], "stripped_dark_oak_log", .7, .4)
    s.curve([(-24, 9, 20), (-20, 24, 14)], "spruce_log", .9, .5), s.curve([(-24, 19, 18), (-17, 22, 10)], "spruce_log", .5)
    for q in range(7): s.box(-23 + q, 20 - q % 3 - q // 2, 17 - q, -23 + q, 22, 17 - q, "white_wool")
    s.box(-28, 4, 26, -27, 5, 27, "barrel"), s.set(-25, s.g(-25, 28, 3) + 1, 28, "blue_wool")
    # veins of soul fire running out from the clearing
    for a in (.7, 2.2, 3.9, 5.3):
        for t in range(15, 34):
            x, z = round(t * COS(a + .15 * SIN(t * .5))), round(2 + t * SIN(a + .15 * SIN(t * .5)))
            h = s.g(x, z, 0)
            if h > 1 and s.get(x, h + 1, z) == "air": s.set(x, h, z, "magma_block" if t % 3 else "crying_obsidian")
    s.pad(20, 26, 5, 3, ("coarse_dirt", "blackstone"), "blackstone", 8), tent(s, 20, 26, 3, "blue", 3, 3), s.set(16, 4, 28, "soul_campfire[lit=true]"), s.flag(23, 4, 29, 8, "white", 5)
