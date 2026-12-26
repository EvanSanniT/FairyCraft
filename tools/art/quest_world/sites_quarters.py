"""The Story Quarters: a street south of the Quest Village with one quarter for every story, each built like its story.

Evan, Dec 26 2026: "if ur going to do a quest village make it an actual village and each section is themed for the arc". A guide
stands in front of every quarter, tells what happened there and shows the way to the story's next quest. What each quarter shows
comes from the show: the arcs' own landmarks, small enough to stand in a garden.
"""
import math

import numpy as np

import sites_village
from kit import Site

SITES = {}
COS, SIN, TAU = math.cos, math.sin, math.tau
PAVE, LANE = sites_village.PAVE, sites_village.LANE
MIDDLE = (-290, 176)                                             # south of the village on the hub map (fiore_v15.json)
Y = 5                                                            # the street's height, that of the village's court


def peak(s, x, z):
    """Mt. Hakobe: a snowy peak with a cave, firs, and the hut on the way up."""
    s.disc(x, Y, z, 9.5, ("snow_block", "snow_block", "packed_ice", "snow_block"))
    for i in range(19):
        r = 7.2 * (1 - i / 19) ** .8 + .5
        s.disc(x + 1.2 * SIN(i * .4), Y + i, z + 2 + COS(i * .5), r, ("stone", "andesite", "stone") if i < 8 else ("snow_block", "snow_block", "stone") if i < 13 else ("snow_block", "packed_ice", "snow_block"))
    s.box(x - 1, Y + 1, z - 7, x + 1, Y + 3, z, "air"), s.set(x, Y + 1, z, "blue_ice"), s.box(x - 1, Y + 2, z + 1, x + 1, Y + 3, z + 1, "sea_lantern")
    for a in (-1, 1): s.curve([(x + a * 2, Y + 5, z - 5), (x + a * 2, Y + 3, z - 6)], "packed_ice", .5), s.fir(x + a * 7, z - 5, 11, snow=True, y=Y), s.fir(x + a * 8, z + 6, 14, snow=True, y=Y)


def book(s, x, z):
    """Daybreak: a giant open book on a stand of the duke's marble, with a quill as tall as a house."""
    s.disc(x, Y, z, 9, ("smooth_quartz", "calcite")), s.disc(x, Y + 1, z, 4.5, "smooth_quartz"), s.disc(x, Y + 2, z, 3, "gold_block"), s.cyl(x, Y + 3, Y + 6, z, 1.5, "smooth_quartz")
    for u in range(-8, 9):
        for d in range(-5, 6):
            h = Y + 8 + round(1.9 * abs(SIN(abs(u) * math.pi / 9))) + round((d + 5) * .35)
            s.set(x + u, h - 1, z + d, "brown_terracotta" if abs(u) < 8 and abs(d) < 5 else "red_terracotta")
            if 0 < abs(u) < 8 and abs(d) < 5: s.set(x + u, h, z + d, "gray_wool" if d % 2 == 0 and 1 < abs(u) < 7 and (u * 7 + d * 3) % 5 else "white_wool")
    s.box(x, Y + 7, z - 5, x, Y + 8, z - 5, "gold_block"), s.box(x, Y + 11, z + 5, x, Y + 12, z + 5, "gold_block")
    s.curve([(x + 5, Y + 11, z + 1), (x + 7, Y + 16, z + 2), (x + 9, Y + 22, z + 4)], "white_wool", .5, 1.5), s.set(x + 5, Y + 11, z + 1, "gold_block")
    for q in (-1, 1): s.box(x + q * 8, Y + 1, z - 6, x + q * 8, Y + 3, z - 6, "bookshelf"), s.set(x + q * 8, Y + 4, z - 6, "lantern"), s.box(x + q * 7, Y + 1, z + 7, x + q * 4, Y + 2, z + 7, "bookshelf")


def train(s, x, z):
    """Eisenwald: a platform, a locomotive, and the three-eyed skull flute over it."""
    s.box(x - 9, Y, z - 8, x + 9, Y, z + 8, ("gravel", "gravel", "andesite")), s.box(x - 9, Y + 1, z - 8, x + 9, Y + 1, z - 5, "smooth_stone")
    s.box(x - 9, Y + 1, z - 5, x + 9, Y + 1, z - 5, "yellow_concrete")
    for u in range(-9, 10): s.box(x + u, Y, z - 3, x + u, Y, z + 4, "spruce_planks") if u % 2 else None
    for d in (-2, 3): s.box(x - 9, Y + 1, z + d, x + 9, Y + 1, z + d, "iron_block")
    s.box(x - 7, Y + 3, z - 2, x + 7, Y + 3, z + 3, "polished_deepslate")
    for u in (-6, -3, 0, 3, 6):
        for d in (-2, 3): s.box(x + u - 1, Y + 2, z + d, x + u, Y + 2, z + d, "polished_blackstone")
    for u in range(-7, 3):
        for h in range(-3, 4):
            for d in range(-3, 4):
                if math.hypot(h, d) < 2.9: s.set(x + u, Y + 6 + h, z + .5 + d, "gold_block" if u in (-5, 0) and math.hypot(h, d) > 2 else ("red_terracotta" if u > -7 else "black_concrete"))
    s.box(x + 3, Y + 4, z - 2, x + 7, Y + 9, z + 3, "red_terracotta"), s.box(x + 4, Y + 5, z - 1, x + 7, Y + 8, z + 2, "air"), s.box(x + 4, Y + 7, z - 2, x + 6, Y + 8, z - 2, "yellow_stained_glass"), s.box(x + 4, Y + 7, z + 3, x + 6, Y + 8, z + 3, "yellow_stained_glass"), s.box(x + 2, Y + 10, z - 3, x + 8, Y + 10, z + 4, "polished_deepslate")
    s.cyl(x - 4, Y + 9, Y + 12, z, 1, "polished_blackstone"), s.disc(x - 4, Y + 13, z, 1.7, "gold_block"), s.set(x - 4, Y + 14, z, "campfire[lit=true]"), s.set(x - 8, Y + 6, z, "sea_lantern"), s.set(x - 8, Y + 6, z + 1, "sea_lantern")
    for u in (-8, 8): s.lamp(x + u, z - 7, 4, Y + 1)
    s.curve([(x - 6, Y + 17, z + 7), (x + 7, Y + 21, z + 7)], "stripped_oak_wood", 1.1, .7), s.ball(x - 7, Y + 17, z + 7, 2.4, "bone_block"), s.box(x - 7, Y, z + 7, x - 7, Y + 15, z + 7, "stripped_dark_oak_log"), s.box(x + 5, Y, z + 7, x + 5, Y + 19, z + 7, "stripped_dark_oak_log")
    for u, h in ((-8, 18), (-6, 18), (-7, 19)): s.set(x + u, Y + h, z + 5, "crying_obsidian")
    s.box(x - 9, Y + 1, z - 4, x + 9, Y + 1, z - 4, "smooth_stone_slab")


def moon(s, x, z):
    """Galuna Island: a palm island in its lagoon under the purple moon, with the demon in the ice."""
    s.disc(x, Y, z, 9.6, "sand"), s.disc(x, Y, z, 8, "water", 5.2), s.disc(x, Y - 1, z, 9, "sand"), s.disc(x, Y, z, 5.4, "sand"), s.box(x - 1, Y, z - 9, x + 1, Y, z - 4, "spruce_planks")
    s.palm(x - 4, z - 1, 9, Y), s.palm(x + 7, z + 7, 10, Y), s.palm(x - 7, z + 7, 8, Y)
    for h in range(9):
        w = 3.2 - h * .25
        s.disc(x + 2, Y + 1 + h, z + 2, w, ("light_blue_stained_glass", "ice", "packed_ice"))
    s.box(x + 1, Y + 1, z + 2, x + 3, Y + 5, z + 2, "cyan_terracotta"), s.box(x + 1, Y + 6, z + 1, x + 3, Y + 7, z + 3, "gray_terracotta"), s.set(x + 1, Y + 7, z + 1, "redstone_block"), s.set(x + 3, Y + 7, z + 1, "redstone_block")
    for a in (-1, 1): s.curve([(x + 2 + a, Y + 8, z + 2), (x + 2 + a * 2.5, Y + 10, z + 2)], "bone_block", .5)
    s.curve([(x - 3, Y, z + 8), (x - 5, Y + 9, z + 8), (x - 3, Y + 17, z + 6)], "end_stone_bricks", .8, .5)
    s.ball(x - 1, Y + 20, z + 5, 4.3, ("purple_stained_glass", "magenta_stained_glass", "purple_stained_glass")), s.ball(x - 1, Y + 20, z + 5, 2.6, "pearlescent_froglight")


def fortress(s, x, z):
    """Phantom Lord: the guild's castle standing up on six iron legs, with its cannon."""
    s.disc(x, Y, z, 9.5, ("cobbled_deepslate", "tuff", "cracked_deepslate_bricks"))
    for a in range(6):
        t = a * TAU / 6 + .5
        s.curve([(x + 4 * COS(t), Y + 9, z + 4 * SIN(t)), (x + 8.5 * COS(t), Y + 8, z + 8.5 * SIN(t)), (x + 8 * COS(t), Y, z + 8 * SIN(t))], ("iron_block", "polished_deepslate", "light_gray_concrete"), 1.1, .8)
    s.cyl(x, Y + 8, Y + 9, z, 6.5, "polished_deepslate"), s.cyl(x, Y + 10, Y + 15, z, 5.4, ("deepslate_bricks", "deepslate_tiles")), s.disc(x, Y + 16, z, 6.3, "polished_deepslate")
    for i in range(20): s.set(x + 6 * COS(i * TAU / 20), Y + 17, z + 6 * SIN(i * TAU / 20), "polished_deepslate") if i % 2 else None
    for a, h in ((.8, 20), (2.4, 22), (4, 21), (5.5, 23)): s.cyl(x + 4 * COS(a), Y + 16, Y + h - 2, z + 4 * SIN(a), 1.4, "deepslate_bricks"), s.cone(x + 4 * COS(a), Y + h - 1, z + 4 * SIN(a), 2.3, 5, ("purple_terracotta", "dark_prismarine")), s.set(x + 4 * COS(a), Y + h - 3, z + 4 * SIN(a) - 1.4, "yellow_stained_glass")
    for u in (-3, 0, 3): s.box(x + u, Y + 12, z - 5, x + u, Y + 13, z - 5, "yellow_stained_glass"), s.box(x + u, Y + 12, z - 4, x + u, Y + 13, z - 4, "shroomlight")
    s.curve([(x, Y + 10, z - 4), (x, Y + 10, z - 11)], ("iron_block", "polished_deepslate"), 1.5), s.box(x, Y + 10, z - 13, x, Y + 10, z - 11, "sea_lantern")
    s.box(x, Y + 1, z, x, Y + 7, z, "chain")


def keys(s, x, z):
    """Loke: a golden key stuck in the ground before a gate full of stars."""
    s.disc(x, Y, z, 9.5, ("blue_terracotta", "blue_concrete", "blue_terracotta")), s.disc(x, Y, z, 9, "gold_block", 8.1), s.disc(x, Y, z, 5.4, "gold_block", 4.7)
    for i in range(12): s.set(x + 6.8 * COS(i * TAU / 12), Y, z + 6.8 * SIN(i * TAU / 12), "sea_lantern"), s.set(x + 3 * COS(i * 2.4), Y, z + 3 * SIN(i * 2.4), "white_concrete")
    s.box(x, Y + 1, z - 1, x, Y + 12, z - 1, "gold_block"), s.box(x + 1, Y + 1, z - 1, x + 3, Y + 1, z - 1, "gold_block"), s.box(x + 1, Y + 3, z - 1, x + 2, Y + 3, z - 1, "gold_block"), s.set(x + 3, Y + 2, z - 1, "gold_block")
    for i in range(40):
        a = i * TAU / 40
        s.set(x + 3 * COS(a), Y + 15 + 3 * SIN(a), z - 1, "gold_block")
    s.ball(x, Y + 15, z - 1, 1.2, "orange_stained_glass"), s.set(x, Y + 15, z - 1, "shroomlight")
    for q in (-1, 1): s.cyl(x + q * 6, Y + 1, Y + 13, z + 6, 1.2, "smooth_quartz"), s.disc(x + q * 6, Y + 14, z + 6, 2, "gold_block"), s.ball(x + q * 6, Y + 16, z + 6, 1.2, "yellow_stained_glass")
    for i in range(24):
        a = i * math.pi / 23
        s.box(x + 6 * COS(a), Y + 13 + 5 * SIN(a), z + 5, x + 6 * COS(a), Y + 14 + 5 * SIN(a), z + 7, "gold_block")
    for h in range(1, 18):
        w = 4 if h < 13 else int(math.sqrt(max(0, 25 - (h - 13) ** 2)))
        for u in range(-w, w + 1): s.set(x + u, Y + h, z + 6, "sea_lantern" if (u * 5 + h * 3) % 11 == 0 else "blue_stained_glass" if (u + h) % 3 else "purple_stained_glass"), s.set(x + u, Y + h, z + 7, "black_concrete")


def heaven(s, x, z):
    """Tower of Heaven: the crooked tower that turned to lacrima, by a strip of beach."""
    s.disc(x, Y, z, 9.6, "sand"), s.disc(x, Y, z + 1, 6.4, ("blackstone", "basalt", "tuff"))
    for i in range(25):
        a, r = i * .32, 4.6 * (1 - i / 34)
        glass = i > 11
        s.disc(x + 1.3 * COS(a), Y + 1 + i, z + 1 + 1.3 * SIN(a), r, ("light_blue_stained_glass", "blue_ice", "cyan_stained_glass") if glass else ("blackstone", "tuff", "light_blue_stained_glass"))
        s.set(x + 1.3 * COS(a), Y + 1 + i, z + 1 + 1.3 * SIN(a), "sea_lantern")
        for q in range(2): s.set(x + (r + 1.3) * COS(a * 2 + q * math.pi) + 1.3 * COS(a), Y + 1 + i, z + 1 + (r + 1.3) * SIN(a * 2 + q * math.pi) + 1.3 * SIN(a), "polished_blackstone")
    for a in (.6, 2.7, 4.8): s.curve([(x + 5 * COS(a), Y + 14, z + 1 + 5 * SIN(a)), (x + 6 * COS(a), Y + 20, z + 1 + 6 * SIN(a)), (x + 3 * COS(a), Y + 29, z + 1 + 3 * SIN(a))], ("blue_ice", "light_blue_stained_glass"), .9, .4)
    for q, c in ((-1, "red"), (1, "yellow")):
        s.box(x + q * 7, Y + 1, z - 6, x + q * 7, Y + 3, z - 6, "stripped_birch_log"), s.disc(x + q * 7, Y + 4, z - 6, 2.4, f"{c}_wool"), s.disc(x + q * 7, Y + 5, z - 6, 1.2, "white_wool"), s.box(x + q * 7 - 1, Y + 1, z - 4, x + q * 7 + 1, Y + 1, z - 4, "light_blue_carpet")


def festival(s, x, z):
    """Battle of Fairy Tail: the parade's float under the ring of thunder lacrima."""
    s.disc(x, Y, z, 9.5, ("stone_bricks", "polished_andesite", "stone_bricks")), s.box(x - 6, Y + 2, z - 3, x + 6, Y + 3, z + 4, "red_terracotta"), s.box(x - 6, Y + 3, z - 3, x + 6, Y + 3, z + 4, "spruce_planks")
    for u in (-5, 5): [s.box(x + u - 1, Y + 1, z + d, x + u + 1, Y + 1, z + d, "dark_oak_planks") for d in (-3, 4)]
    for u in range(-6, 7, 2): s.box(x + u, Y + 2, z - 3, x + u, Y + 2, z - 3, "gold_block"), s.set(x + u, Y + 4, z + 4, ("pink_wool", "yellow_wool")[u // 2 % 2])
    s.box(x - 5, Y + 4, z + 3, x + 5, Y + 11, z + 3, "orange_terracotta"), s.box(x - 5, Y + 12, z + 3, x + 5, Y + 12, z + 3, "gold_block")
    for u, h in ((0, 5), (0, 6), (0, 7), (0, 8), (0, 9), (0, 10), (-1, 9), (-2, 10), (1, 8), (2, 9), (3, 10), (-1, 6), (-2, 5), (1, 5), (1, 6)): s.set(x + u, Y + h, z + 2, "white_wool")         # a bird taking wing
    for u in (-4, 4): s.set(x + u, Y + 4, z - 1, "note_block"), s.set(x + u, Y + 4, z, "jukebox")
    for i in range(10):
        a = i * TAU / 10
        s.ball(x + 8 * COS(a), Y + 18 + SIN(a * 3), z + 8 * SIN(a), 1.3, ("yellow_stained_glass", "orange_stained_glass")), s.set(x + 8 * COS(a), Y + 18 + SIN(a * 3), z + 8 * SIN(a), "ochre_froglight")
    for q in (-1, 1): s.box(x + q * 8, Y + 1, z - 7, x + q * 8, Y + 8, z - 7, "stripped_dark_oak_log"), s.box(x + q * 8, Y + 4, z - 8, x + q * 8, Y + 8, z - 8, "red_wool"), s.set(x + q * 8, Y + 9, z - 7, "gold_block"), s.box(x + q * 7, Y + 1, z + 7, x + q * 7, Y + 2, z + 7, "red_concrete")


def nirvana(s, x, z):
    """Oración Seis: light and darkness winding up out of the Worth Woodsea."""
    s.disc(x, Y, z, 9.5, ("moss_block", "podzol", "moss_block")), s.disc(x, Y, z, 4.5, ("white_concrete",)), s.disc(x + .5, Y, z, 2.3, "black_concrete")
    for i in range(110):
        a, h = i * .2, i * .22
        for q, b in ((0, ("white_stained_glass", "smooth_quartz", "sea_lantern")), (math.pi, ("black_stained_glass", "obsidian", "crying_obsidian"))):
            r = 2.6 + .8 * SIN(h * .35)
            s.ball(x + r * COS(a + q), Y + 1 + h, z + r * SIN(a + q), .9, b)
    s.disc(x, Y + 25, z, 4.5, "polished_deepslate"), s.disc(x, Y + 26, z, 5.5, ("stone_bricks", "mossy_stone_bricks"), 3.8), s.disc(x, Y + 26, z, 3.8, "sea_lantern", 2.5)
    for a in range(6): s.curve([(x + 5 * COS(a * TAU / 6), Y + 25, z + 5 * SIN(a * TAU / 6)), (x + 8 * COS(a * TAU / 6), Y + 26, z + 8 * SIN(a * TAU / 6)), (x + 9 * COS(a * TAU / 6), Y + 21, z + 9 * SIN(a * TAU / 6))], ("stone_bricks", "polished_deepslate"), .8, .5)
    for u, d, h in ((-7, -4, 12), (7, -5, 13), (-7, 6, 15), (7, 6, 14)): s.bigtree(x + u, z + d, "dark_oak", h, 4, 1, Y)


def edolas(s, x, z):
    """Edolas: an island adrift over purple grass, a river falling off it, and trees that grow like mushrooms."""
    s.disc(x, Y, z, 9.5, ("warped_nylium", "warped_nylium", "cyan_terracotta")), s.disc(x, Y, z, 3, "water")
    for i in range(7): s.disc(x + .4 * i, Y + 17 - i, z + 1, 7 - i * .95, ("stone", "calcite", "tuff") if i > 1 else "dirt")
    s.disc(x, Y + 18, z + 1, 7.4, ("grass_block", "moss_block"))
    s.box(x, Y + 1, z - 6, x + 1, Y + 18, z - 6, "light_blue_stained_glass"), s.box(x, Y + 19, z - 5, x + 1, Y + 19, z + 1, "light_blue_stained_glass"), s.disc(x, Y, z - 6, 2, "water")
    s.cottage(x - 5, z, x - 1, z + 5, Y + 18, 1, "smooth_sandstone", "stripped_birch_log", "purpur_stairs", "purpur_block", door="n", chimney=False, flowers=False, shutter=None, high=3)
    for u, d, h, c in ((-7, -3, 7, "magenta"), (7, -3, 9, "purple"), (-6, 7, 8, "blue"), (7, 6, 6, "pink")): s.box(x + u, Y + 1, z + d, x + u, Y + h, z + d, "mushroom_stem"), s.disc(x + u, Y + h, z + d, 2.7, f"{c}_wool", 1.6), s.disc(x + u, Y + h + 1, z + d, 2, f"{c}_wool"), s.set(x + u, Y + h - 1, z + d + 1, "shroomlight")
    s.box(x + 4, Y + 19, z + 3, x + 4, Y + 23, z + 3, "mushroom_stem"), s.disc(x + 4, Y + 24, z + 3, 2.4, "magenta_wool")


def tenrou(s, x, z):
    """Tenrou Island: the island on the island, held up by its great tree."""
    s.disc(x, Y, z, 9.6, "sand"), s.disc(x, Y, z, 8.2, ("grass_block", "moss_block", "podzol"))
    s.curve([(x, Y, z), (x + 1, Y + 8, z), (x, Y + 15, z)], "jungle_wood", 2.6, 1.7)
    for a in range(7): t = a * TAU / 7; s.curve([(x, Y + 5, z), (x + 3.5 * COS(t), Y + 2, z + 3.5 * SIN(t)), (x + 7 * COS(t), Y - 1, z + 7 * SIN(t))], "jungle_wood", 1.1, .6), s.curve([(x, Y + 13, z), (x + 4 * COS(t), Y + 15, z + 4 * SIN(t)), (x + 6.5 * COS(t), Y + 16, z + 6.5 * SIN(t))], "jungle_wood", .9, .5)
    s.disc(x, Y + 16, z, 6.5, ("dirt", "rooted_dirt")), s.disc(x, Y + 17, z, 7.6, ("moss_block", "grass_block"))
    for a in range(9): t = a * TAU / 9; s.blob(x + 6 * COS(t), Y + 17, z + 6 * SIN(t), 2.6, ("jungle_leaves[persistent=true]", "oak_leaves[persistent=true]"))
    s.blob(x, Y + 22, z, 5, ("jungle_leaves[persistent=true]", "oak_leaves[persistent=true]", "azalea_leaves[persistent=true]"))
    s.box(x - 7, Y + 1, z - 7, x - 4, Y + 1, z - 5, "red_wool"), s.box(x - 7, Y + 2, z - 6, x - 4, Y + 2, z - 6, "red_wool"), s.set(x + 5, Y + 1, z - 6, "campfire[lit=true]"), s.flag(x + 8, Y + 1, z - 4, 7, "red", 4)


def seven_years(s, x, z):
    """X791: the little windmill hall on the hill that was all the guild had left."""
    for i in range(4): s.disc(x, Y + i, z + 1, 9 - i * 1.3, ("grass_block", "grass_block", "coarse_dirt"))
    s.path([(x, z - 9), (x, z - 4)], LANE, 1.2)
    s.tower(x, z + 2, 3.4, Y + 4, Y + 15, ("cobblestone", "mossy_cobblestone", "stone_bricks"), "stripped_oak_log", ("orange_terracotta", "red_terracotta"), 6)
    for a in range(4):
        t = a * TAU / 4 + .5
        for k in range(1, 9):
            for w in (0, 1) if k > 2 else (0,): s.set(x + k * COS(t) - w * SIN(t), Y + 13 + k * SIN(t) + w * COS(t), z - 3, "white_wool" if w else "stripped_spruce_log")
    s.box(x, Y + 13, z - 3, x, Y + 13, z - 1, "gold_block"), s.box(x - 1, Y + 4, z - 3, x + 1, Y + 7, z - 1, "air"), s.box(x - 1, Y + 3, z - 4, x + 1, Y + 3, z - 1, "oak_planks")
    s.box(x + 5, Y + 1, z - 5, x + 5, Y + 6, z - 5, "stripped_dark_oak_log"), s.box(x + 3, Y + 5, z - 5, x + 4, Y + 6, z - 5, "orange_wool"), s.bigtree(x - 7, z - 3, "oak", 9, 4, 1, Y), s.bigtree(x + 7, z + 6, "dead", 9, 4, 1, Y)


def games(s, x, z):
    """Grand Magic Games: the arena in small, with the water ball of the naval battle hanging over it."""
    s.disc(x, Y, z, 9.5, "smooth_sandstone"), s.disc(x, Y, z, 5, ("sand", "sand", "sandstone"))
    for i in range(90):
        a = i * TAU / 90
        if abs(((a + math.pi / 2 + math.pi) % TAU) - math.pi) < .28: continue                          # the gate, to the street
        for k in range(3): s.box(x + (6 + k * 1.2) * COS(a), Y + 1, z + (6 + k * 1.2) * SIN(a), x + (6 + k * 1.2) * COS(a), Y + 1 + k * 2, z + (6 + k * 1.2) * SIN(a), ("smooth_sandstone", "cut_sandstone") if k < 2 else "smooth_sandstone")
        if i % 9 == 4: s.box(x + 8.6 * COS(a), Y + 1, z + 8.6 * SIN(a), x + 8.6 * COS(a), Y + 9, z + 8.6 * SIN(a), "chiseled_sandstone"), s.box(x + 8.6 * COS(a), Y + 10, z + 8.6 * SIN(a), x + 8.6 * COS(a), Y + 13, z + 8.6 * SIN(a), f"{('red', 'blue', 'green', 'yellow', 'pink')[i // 9 % 5]}_wool")
    s.ball(x, Y + 13, z, 4.6, "light_blue_stained_glass", 3.7), s.ball(x, Y + 13, z, 3.7, "blue_stained_glass", 2.8), s.set(x, Y + 13, z, "sea_lantern"), s.box(x, Y + 1, z, x, Y + 2, z, "chiseled_sandstone")
    for a in range(4): s.curve([(x + 7 * COS(a * TAU / 4 + .8), Y + 5, z + 7 * SIN(a * TAU / 4 + .8)), (x + 5 * COS(a * TAU / 4 + .8), Y + 12, z + 5 * SIN(a * TAU / 4 + .8))], "gold_block", .5)


def giants(s, x, z):
    """Sun Village: a giant's table and stool round the Eternal Flame, half of it still in ice."""
    s.disc(x, Y, z, 9.6, ("grass_block", "packed_ice", "snow_block", "packed_ice"))
    for q in (-1, 1): [s.box(x - 6 + q * 2, Y + 1, z + d, x - 6 + q * 2, Y + 8, z + d, "stripped_oak_log") for d in (1, 6)]
    s.box(x - 9, Y + 9, z, x - 3, Y + 10, z + 7, "oak_planks"), s.cyl(x - 6, Y + 11, Y + 14, z + 3, 1.7, "bricks"), s.cyl(x - 6, Y + 13, Y + 14, z + 3, .8, "water")
    s.cyl(x + 4, Y + 1, Y + 2, z + 1, 4.5, ("stone_bricks", "mossy_stone_bricks")), s.disc(x + 4, Y + 3, z + 1, 4.5, "polished_blackstone", 3.2), s.disc(x + 4, Y + 3, z + 1, 3.2, "magma_block")
    for i in range(16):
        r = 3 * (1 - i / 16) ** .7 * (1 + .18 * SIN(i * 1.3))
        s.disc(x + 4 + .8 * SIN(i * .7), Y + 4 + i, z + 1 + .6 * COS(i * .9), max(.5, r), ("orange_stained_glass", "red_stained_glass", "yellow_stained_glass", "shroomlight")), s.set(x + 4 + .8 * SIN(i * .7), Y + 4 + i, z + 1, "ochre_froglight")
    for a in (0, 1.9, 3.8): s.curve([(x + 4 + 5 * COS(a), Y, z + 1 + 5 * SIN(a)), (x + 4 + 5.4 * COS(a), Y + 5, z + 1 + 5.4 * SIN(a)), (x + 4 + 4 * COS(a), Y + 10, z + 1 + 4 * SIN(a))], ("packed_ice", "blue_ice"), 1, .4)
    s.curve([(x - 8, Y + 1, z - 6), (x - 3, Y + 1, z - 6)], "stripped_spruce_wood", 1.2), s.box(x - 9, Y + 1, z - 7, x - 9, Y + 4, z - 5, "iron_block")


def cube(s, x, z):
    """Tartaros: the black cube overhead, and a Face looking up out of the ground."""
    s.disc(x, Y, z, 9.6, ("soul_soil", "blackstone", "gravel", "cracked_deepslate_bricks"))
    s.box(x - 6, Y + 16, z - 4, x + 6, Y + 28, z + 8, ("black_concrete", "blackstone", "polished_blackstone"))
    for h in range(16, 29):
        for u in range(-6, 7):
            if (u * u + h * 3) % 7 == 0 or u in (-2, 3) and h % 4: s.set(x + u, Y + h, z - 4, "crying_obsidian")
            if (u + h) % 5 == 0: s.set(x - 6, Y + h, z + 2 + u, "purple_stained_glass"), s.set(x + 6, Y + h, z + 2 + u, "purple_stained_glass")
    for u, d in ((-6, -4), (6, -4), (-6, 8), (6, 8)): s.box(x + u, Y + 13, z + d, x + u, Y + 31, z + d, "polished_blackstone"), s.curve([(x + u, Y + 13, z + d), (x + u * .6, Y + 6, z + 2 + (d - 2) * .6)], "chain", .5)
    s.ball(x, Y + 2, z + 2, 5, ("stone", "andesite", "stone"), squash=1.35)                              # the Face
    s.box(x - 1, Y + 2, z - 4, x, Y + 5, z - 3, "andesite"), s.box(x - 2, Y + 1, z - 3, x + 2, Y + 1, z - 3, "polished_blackstone")
    for q in (-1, 1): s.box(x + q * 2 - 1, Y + 5, z - 3, x + q * 2 + (q > 0), Y + 6, z - 2, "polished_blackstone"), s.set(x + q * 2, Y + 5, z - 3, "soul_lantern"), s.set(x + q * 2, Y + 5, z - 3, "sea_lantern")
    for a in (.3, 2, 3.4, 5): s.set(x + 8 * COS(a), Y, z + 8 * SIN(a), "soul_soil"), s.set(x + 8 * COS(a), Y + 1, z + 8 * SIN(a), "soul_campfire[lit=true]")


#: Story by story down the street, four in a row: the build, its colour, the chapter
QUARTERS = ((peak, "light_blue", "hakobe"), (book, "brown", "daybreak"), (train, "gray", "eisenwald"), (moon, "purple", "galuna_island"),
            (fortress, "black", "phantom_lord"), (keys, "yellow", "loke"), (heaven, "cyan", "tower_of_heaven"), (festival, "orange", "battle_of_fairy_tail"),
            (nirvana, "white", "oracion_seis"), (edolas, "magenta", "edolas_story"), (tenrou, "green", "tenrou"), (seven_years, "red", "x791"),
            (games, "blue", "grand_magic_games"), (giants, "lime", "sun_village"), (cube, "black", "tartaros"))
COLUMNS, ROWS = (-14, 14, -38, 38), (-44, -16, 12, 40)


def story_quarters():
    """One street, one garden for every story, and somebody in front of each who knows the way there."""
    s = Site("story_quarters", "The Story Quarters", (50, 64), 40, 53)
    X, Z = s.XZ
    sites_village.MIDDLE, keep = MIDDLE, sites_village.MIDDLE
    around = sites_village.mainland(s.hx, s.hz)
    sites_village.MIDDLE = keep
    k = np.clip(np.maximum(np.abs(X) - 47, np.where(Z < 0, -Z - 55, Z - 53)) / 9, 0, 1)
    s.terrain(Y * (1 - k) + around * k, beach=(), seed=53)

    s.a[:, 128, 0] = 0                                                   # a step out of the water at one corner, on other maps
    s.ground.pop((-50, 64), None), s.set(-49, 1, 64, "grass_block"), [s.set(-49, y, 64, "air") for y in (2, 3, 4, 5, 6)], s.ground.update({(-49, 64): 1})
    s.path([(0, -64), (0, 50)], PAVE, 2.4)
    for q in (-1, 1): s.path([(q * 3, -62), (q * 3, 50)], LANE, 1.4), s.path([(q * 26, -57), (q * 26, 50)], LANE, 1.8)
    for z in (-57, -30, -2, 26, 51): s.path([(-26, z), (26, z)], LANE, 1.9)
    for q in (-1, 1):                                                    # an arch over the way in, with a book on it
        s.box(q * 6 - 1, Y - 1, -60, q * 6 + 1, Y + 9, -58, "white_terracotta"), [s.box(q * 6 + a, Y - 1, b, q * 6 + a, Y + 9, b, "stripped_dark_oak_log") for a in (-1, 1) for b in (-60, -58)]
        s.cone(q * 6, Y + 10, -59, 3, 5, ("red_terracotta", "orange_terracotta")), s.set(q * 6, Y + 15, -59, "gold_block"), s.set(q * 6 - 2 * q, Y + 6, -59, "lantern")
    s.box(-5, Y + 9, -60, 5, Y + 10, -58, "stripped_dark_oak_wood")
    for u in range(-4, 5): s.box(u, Y + 11 + abs(u) // 2, -60, u, Y + 12 + abs(u) // 2, -58, "white_wool" if u else "gold_block"), s.box(u, Y + 10, -60, u, Y + 10 + abs(u) // 2, -58, "red_terracotta")

    for i, (build, colour, chapter) in enumerate(QUARTERS):
        x, z = COLUMNS[i % 4], ROWS[i // 4]
        q = 1 if x > 0 else -1
        s.box(x - 10, Y, z - 10, x + 10, Y, z + 10, "grass_block"), s.box(x - 10, Y + 1, z - 10, x + 10, s.top, z + 10, "air")
        for u in range(-10, 11):                                         # a low hedge round every garden, open to its street
            for a, b in ((x + u, z + 10), (x + u, z - 10), (x - 10, z + u), (x + 10, z + u)):
                if abs(u) > 2: s.set(a, Y + 1, b, ("azalea_leaves[persistent=true]", "flowering_azalea_leaves[persistent=true]", "azalea_leaves[persistent=true]"))
        build(s, x, z)
        front = x - q * 10                # the garden's side towards its lane
        gx = front - q * 2
        for a in (-3, 3):
            s.box(front, Y + 1, z + a, front, Y + 5, z + a, "stripped_dark_oak_log"), s.set(front, Y + 6, z + a, "lantern")
        s.box(front, Y + 5, z - 3, front, Y + 5, z + 3, f"{colour}_wool"), s.box(front, Y + 6, z - 2, front, Y + 6, z + 2, f"{colour}_wool"), s.box(front, Y + 7, z, front, Y + 7, z, "gold_block")
        s.box(front, Y + 1, z - 2, front, Y + 4, z + 2, "air")
        s.level(min(gx, front), z - 2, max(gx, front), z + 2, Y, PAVE, "dirt"), s.box(front, Y + 5, z - 3, front, Y + 5, z + 3, f"{colour}_wool"), s.box(front, Y + 6, z - 2, front, Y + 6, z + 2, f"{colour}_wool"), s.set(front, Y + 7, z, "gold_block")
        for a in (-3, 3): s.box(front, Y + 1, z + a, front, Y + 5, z + a, "stripped_dark_oak_log"), s.set(front, Y + 6, z + a, "lantern")
        s.person("guide_" + chapter, gx, Y + 1, z, 90 if q > 0 else -90)

    x, z = COLUMNS[3], ROWS[3]                                           # the last garden is for whoever comes back from all of them
    s.bigtree(x, z, "cherry", 13, 8, 1.8, Y), s.disc(x, Y + 1, z, 4.6, "spruce_slab", 3.6)
    for a in (.8, 2.4, 4, 5.6): s.set(x + 7 * COS(a), Y + 1, z + 7 * SIN(a), "crafting_table"), s.set(x + 7 * COS(a), Y + 2, z + 7 * SIN(a), "lantern")
    for z in (-50, -36, -23, -9, 5, 19, 33, 47): s.lamp(-5, z, 4, Y), s.lamp(5, z, 4, Y)
    s.garden(("poppy", "dandelion", "cornflower", "oxeye_daisy", "allium", "orange_tulip"), .6)
    s.place("story_quarters", 0, Y + 1, -54, 6)
    return s


SITES["story_quarters"] = story_quarters
