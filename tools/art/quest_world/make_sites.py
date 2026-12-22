#!/usr/bin/env python3
"""Builds the quest landmarks for the shared world: data/arcaneguilds/quest_sites/*.nbt + quest_world/sites.json.

These are the outsides players travel to (a mountain, a station, a tower at sea). The private fights inside them are the
story arenas (quest_arenas/). All builds are original; what makes each place recognisable is noted beside it, from the
Fairy Tail wiki where it says. Run from the repository root:

    python3 tools/art/quest_world/make_sites.py            build everything
    python3 tools/art/quest_world/make_sites.py hakobe     build one and draw it to build/quest-sites/
"""
import json
import multiprocessing
import math
import random
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from kit import Site  # noqa: E402

ROOT = Path(__file__).resolve().parents[3]
DATA = ROOT / "common/src/main/resources/data/arcaneguilds"
SITES = {}
STONE = ("stone_bricks", "stone_bricks", "stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks")
ROAD = ("dirt_path", "dirt_path", "coarse_dirt", "gravel")


def site(f):
    SITES[f.__name__] = f
    return f


# ---------------------------------------------------------------- story, in order
@site
def hakobe():
    """Mt. Hakobe: always in a blizzard; a trail with a hut, an open ridge, and the big Vulcan's ice cave under the peak."""
    s = Site("hakobe", "Mt. Hakobe", 62, 74, 3)
    n = s.noise(26, 5)

    def cone(d): return 68 * max(0.0, 1 - d / 56) ** 1.3

    def h(x, z):
        d = math.hypot(x, z) * (1 + .09 * n(x, z))
        return -(d - 53) * 2.6 if d > 55 and d < 64 else None if d >= 64 else max(1.6, cone(d) + 2.5 * n(z, x) * min(1, (56 - d) / 20))
    s.land(h, top=lambda x, y, z: "snow_block" if y > 5 else ("snow_block", "grass_block[snowy=true]"), under=("snow_block", "packed_ice", "stone"),
           rock=("stone", "stone", "andesite", "packed_ice"), beach="snow_block")
    # the climbing ledge winds one and a half times round to the cave
    pts = []
    for i in range(700):
        t = i / 699
        d, a = 47 - 31 * t, math.pi / 2 + 3.2 * math.pi * t
        pts.append((d * math.cos(a), d * math.sin(a), max(2, round(cone(d) - 1))))
    for x, z, y in pts:
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                if math.hypot(dx, dz) <= 2.3:
                    X, Z = round(x + dx), round(z + dz)
                    for yy in range(max(s.y0, y - 6), y): s.set(X, yy, Z, "stone") if not s.solid(X, yy, Z) else None
                    s.set(X, y, Z, ("snow_block", "snow_block", "packed_mud"))
                    for yy in range(y + 1, y + 7): s.set(X, yy, Z, "air")
                    s.ground[X, Z] = y
    # the hut on the lower trail
    hx, hz, hy = -34, 34, 3
    s.level(hx - 8, hz - 7, hx + 8, hz + 7, hy, "snow_block")
    s.house(hx - 5, hz - 4, hx + 5, hz + 4, hy, 4, "spruce_planks", "stripped_spruce_log", "spruce_planks", "spruce_stairs", "spruce_planks", "es", base="cobblestone")
    for i in range(6):                                        # snow lying on the roof's south slope
        s.box(hx - 6, hy + 6 + i, hz + 5 - i, hx + 6, hy + 6 + i, hz + 5 - i, "snow[layers=2]") if s.get(hx, hy + 6 + i, hz + 5 - i) == "air" else None
    s.box(hx - 4, hy + 1, hz - 3, hx - 4, hy + 8, hz - 3, "cobblestone"), s.set(hx - 3, hy + 1, hz - 3, "campfire[lit=true]")
    s.person("hakobe_hut_keeper", hx + 7, hy + 1, hz + 2, -90)
    s.place("hakobe_trail", hx + 7, hy + 1, hz, 14)
    # the ridge: a wide shoulder half way up, where the Vulcans hunt
    k = 330
    rx, rz, ry = (round(v) for v in pts[k])
    for dx in range(-9, 10):
        for dz in range(-9, 10):
            if math.hypot(dx, dz) <= 9:
                for yy in range(s.y0, ry): s.set(rx + dx, yy, rz + dz, "stone") if not s.solid(rx + dx, yy, rz + dz) else None
                s.set(rx + dx, ry, rz + dz, ("snow_block", "snow_block", "snow_block", "packed_ice"))
                for yy in range(ry + 1, ry + 12): s.set(rx + dx, yy, rz + dz, "air")
                s.ground[rx + dx, rz + dz] = ry
    for a in range(0, 360, 60):
        x, z = round(rx + 8 * math.cos(math.radians(a))), round(rz + 8 * math.sin(math.radians(a)))
        s.cone(x, ry + 1, z, 1.4, 4 + a // 60 % 3, "blue_ice")
    s.place("hakobe_ridge", rx, ry + 1, rz, 12)
    # the cave under the peak
    x, z, y = (round(v) for v in pts[-1])
    s.ball(0, y + 5, 0, 13, ("packed_ice", "packed_ice", "blue_ice", "stone"), 11)
    s.ball(0, y + 5, 0, 11, "air")
    s.disc(0, y, 0, 12, ("packed_ice", "packed_ice", "blue_ice", "snow_block"))
    s.cyl(0, y - 5, y - 1, 0, 12, "packed_ice")
    s.line((0, y + 3, 0), (x * 1.3, y + 3, z * 1.3), "air", 3)
    s.line((0, y, 0), (x * 1.2, y, z * 1.2), "packed_ice", 0), s.box(min(0, x), y, min(0, z) - 1, max(0, x), y, max(0, z) + 1, "packed_ice")
    for i in range(9):
        a = i * .7 + .4
        X, Z = round(8.5 * math.cos(a)), round(8.5 * math.sin(a))
        if math.hypot(X - x * .5, Z - z * .5) > 6: s.cone(X, y + 1, Z, 1.2, 3 + i % 3, "blue_ice"), s.set(X, y, Z, "sea_lantern")
        s.box(round(5 * math.cos(a)), y + 12 - i % 3, round(5 * math.sin(a)), round(5 * math.cos(a)), y + 14, round(5 * math.sin(a)), "packed_ice")
    for i in range(8):                                                  # light in the ice: floor and walls
        a = i * .785
        s.set(5 * math.cos(a), y, 5 * math.sin(a), "sea_lantern")
        for r in (11, 12): s.set(r * math.cos(a) * .97, y + 6, r * math.sin(a) * .97, "sea_lantern") if s.get(r * math.cos(a) * .97, y + 6, r * math.sin(a) * .97) not in ("", "air") else None
    s.place("hakobe_cave", 0, y + 1, 0, 10)
    # a hermit's cave on the far side, off the trail
    a = math.radians(-60)
    ex, ez = round(50 * math.cos(a)), round(50 * math.sin(a))
    bx, bz = round(42 * math.cos(a)), round(42 * math.sin(a))
    s.line((ex, 4, ez), (bx, 4, bz), "air", 2), s.ball(bx, 5, bz, 4, "air")
    s.disc(bx, 2, bz, 6, "stone"), s.disc(ex, 2, ez, 2.6, "stone"), s.line((ex, 2, ez), (bx, 2, bz), "stone", 1.5)
    s.ball(bx, 5, bz, 4, "air"), s.line((ex, 5, ez), (bx, 5, bz), "air", 1.8)
    for yy in range(3, 7): s.box(bx - 1, yy, bz - 1, bx + 1, yy, bz + 1, "air")
    s.disc(bx, 2, bz, 6, "stone"), s.line((ex, 2, ez), (bx, 2, bz), "stone", 0)
    for i in range(20): s.disc(bx + (ex - bx) * i / 19, 2, bz + (ez - bz) * i / 19, 1.6, "stone")
    s.set(bx + 2, 3, bz - 2, "campfire[lit=true]"), s.set(bx - 2, 3, bz, "barrel")
    s.person("mountain_cave_hermit", bx, 3, bz, -60)
    for i in range(46):
        a, d = s.r.uniform(0, 6.28), s.r.uniform(26, 50)
        x, z = round(d * math.cos(a)), round(d * math.sin(a))
        if s.get(x, s.g(x, z), z) in ("snow_block", "grass_block[snowy=true]") and all(math.hypot(x - p[0], z - p[1]) > 4.5 for p in pts[::6]) \
                and math.hypot(x - rx, z - rz) > 12 and max(abs(x - hx), abs(z - hz)) > 9 and math.hypot(x - ex, z - ez) > 9:
            s.pine(x, z, s.r.randint(7, 11), snow=True)
    s.dock(x=0)
    return s


@site
def daybreak():
    """The duke's mansion: walled grounds, a big front lawn, a stone manor with a tall library full of galleries."""
    s = Site("daybreak", "The Duke's Mansion", 44, 34, 7)
    s.island(39, 2, .06, 3)
    s.level(-30, -28, 30, 30, 2, "grass_block", "dirt")
    s.walls(-30, 3, -28, 30, 5, 30, "stone_bricks"), s.walls(-30, 6, -28, 30, 6, 30, "iron_bars")
    for x in range(-30, 31, 10):
        for z in (-28, 30): s.box(x, 3, z, x, 7, z, "polished_andesite"), s.set(x, 8, z, "lantern")
    s.box(-3, 3, 30, 3, 6, 30, "air")
    for x in (-4, 4): s.box(x, 3, 30, x, 9, 30, "polished_andesite"), s.set(x, 10, 30, "gold_block")
    s.box(-4, 9, 30, 4, 9, 30, "polished_andesite")
    s.path([(0, 42), (0, 8)], "polished_diorite", 2)
    # manor
    s.box(-24, 2, -24, 24, 2, 4, "spruce_planks"), s.box(-24, 3, -24, 24, 16, 4, "air")
    s.walls(-24, 3, -24, 24, 16, 4, "white_terracotta")
    for x in range(-24, 25, 4):
        for z in (-24, 4): s.box(x, 3, z, x, 16, z, "quartz_pillar")
    for z in range(-24, 5, 4):
        for x in (-24, 24): s.box(x, 3, z, x, 16, z, "quartz_pillar")
    for x in range(-22, 23, 4):
        for y in (4, 11):
            for z in (-24, 4): s.box(x, y, z, x, y + 3, z, "yellow_stained_glass_pane")
    s.box(-23, 9, -23, 7, 9, 3, "spruce_planks")                       # upper floor; the library wing is open to the roof
    s.walls(-24, 9, -24, 24, 9, 4, "chiseled_quartz_block"), s.walls(-24, 17, -24, 24, 17, 4, "chiseled_quartz_block")
    s.roof(-24, -24, 24, 4, 18, "purpur_stairs", "purpur_block", "x", 1, "white_terracotta")
    for x in (-24, 24):
        for z in (-24, 4): s.tube(x, 3, 20, z, 3, "white_terracotta"), s.cone(x, 21, z, 4, 9, "purple_terracotta")
    s.box(-1, 3, 4, 1, 6, 4, "air"), s.box(-1, 3, 5, 1, 3, 5, "air"), s.box(-1, 2, 1, 1, 2, 7, "polished_diorite")
    s.box(-1, 3, -20, 1, 3, 3, "purple_carpet")
    s.box(8, 3, -23, 8, 16, 3, "dark_oak_planks"), s.box(8, 3, -11, 8, 6, -9, "air")
    # library: shelves two storeys up with a gallery all round
    s.walls(9, 3, -23, 23, 15, 3, "bookshelf"), s.box(9, 3, -11, 9, 6, -9, "air")
    for y in (8, 12):
        s.walls(10, y, -22, 22, y, 2, "dark_oak_slab[type=top]"), s.walls(11, y + 1, -21, 21, y + 1, 1, "dark_oak_fence")
    for z in range(-18, 1, 6): s.box(13, 3, z, 19, 5, z, "bookshelf")
    s.box(14, 3, -21, 18, 3, -21, "dark_oak_planks"), s.set(16, 4, -21, "lectern[facing=south]")
    for y in range(3, 13): s.set(22, y, -9, "ladder[facing=west]"), s.set(23, y, -9, "dark_oak_planks")
    s.set(22, 8, -9, "ladder[facing=west]"), s.set(22, 12, -9, "ladder[facing=west]")
    for z in (-15, -3): s.box(16, 13, z, 16, 17, z, "chain"), s.set(16, 12, z, "lantern[hanging=true]")
    # hall: columns, chandeliers, gold statue
    for x in (-18, -6):
        for z in range(-20, 3, 6): s.box(x, 3, z, x, 8, z, "quartz_pillar")
    s.box(-13, 3, -20, -11, 3, -18, "gold_block"), s.box(-12, 4, -19, -12, 6, -19, "gold_block")
    for x in (-12, 3):
        for z in (-14, -4): s.set(x, 8, z, "lantern[hanging=true]")
    for i in range(6): s.box(-23 + i, 3 + i, -22, -23 + i, 3 + i, -20, "spruce_stairs[facing=east]"), s.box(-23 + i, 9, -22, -23 + i, 9, -20, "air")
    # lawn: hedges, fountain, roses
    s.disc(0, 2, 18, 5, "polished_diorite"), s.disc(0, 3, 18, 4, "quartz_block", 3), s.disc(0, 3, 18, 3, "water"), s.box(0, 3, 18, 0, 6, 18, "quartz_pillar"), s.set(0, 7, 18, "gold_block")
    for q in (-1, 1):
        for z in (12, 24): s.box(8 * q, 3, z, 26 * q, 4, z, "azalea_leaves[persistent=true]")
        for x in (12, 20): s.tree(x * q, 18, "cherry", 5, 3)
    s.scatter(90, ("poppy", "allium", "white_tulip", "short_grass"))
    s.place("daybreak_mansion_gate", 0, 3, 34, 8), s.person("mansion_maid", 7, 3, 33, 0)
    s.place("daybreak_hall", -12, 3, -10, 10), s.place("daybreak_library", 16, 3, -8, 8), s.place("daybreak_courtyard", 0, 3, 11, 12)
    s.dock()
    return s


def track(s, x, z0, z1, y, rail=True):
    s.box(x - 1, y - 1, z0, x + 1, y - 1, z1, "gravel")
    for z in range(z0, z1 + 1): s.set(x, y, z, "powered_rail[shape=north_south,powered=false]" if z % 9 == 0 else "rail[shape=north_south]")


def carriage(s, x, z, y, n=9, colour="green_terracotta", engine=False):
    s.box(x - 2, y, z, x + 2, y, z + n, "polished_blackstone_slab"), s.box(x - 2, y + 1, z, x + 2, y + 1, z + n, "dark_oak_planks")
    s.walls(x - 2, y + 2, z, x + 2, y + 4, z + n, colour), s.box(x - 1, y + 2, z + 1, x + 1, y + 4, z + n - 1, "air")
    for zz in range(z + 2, z + n - 1, 2):
        for q in (-2, 2): s.set(x + q, y + 3, zz, "glass")
    s.box(x - 2, y + 5, z, x + 2, y + 5, z + n, "dark_oak_slab[type=bottom]"), s.box(x - 1, y + 5, z, x + 1, y + 5, z + n, "dark_oak_planks")
    if engine:
        s.box(x - 1, y + 1, z + n + 1, x + 1, y + 3, z + n + 8, "polished_blackstone"), s.box(x, y + 4, z + n + 7, x, y + 6, z + n + 7, "blackstone_wall")
        s.box(x, y + 1, z + n + 9, x, y + 1, z + n + 9, "gold_block"), s.set(x, y + 2, z + n + 9, "sea_lantern")


def station_house(s, x0, z0, x1, z1, y, clock=True):
    """Brick town station: a long hall, arched windows, a clock gable."""
    s.box(x0, y, z0, x1, y, z1, "polished_andesite"), s.box(x0, y + 1, z0, x1, y + 8, z1, "air")
    s.walls(x0, y + 1, z0, x1, y + 7, z1, "bricks")
    for z in range(z0 + 3, z1 - 1, 5):
        for x in (x0, x1): s.box(x, y + 2, z, x, y + 5, z + 1, "glass_pane")
    for z in range(z0, z1 + 1, 5):
        for x in (x0, x1): s.box(x, y + 1, z, x, y + 7, z, "stone_bricks")
    s.walls(x0, y + 8, z0, x1, y + 8, z1, "stone_bricks")
    s.roof(x0, z0, x1, z1, y + 9, "deepslate_tile_stairs", "deepslate_tiles", "z", 1, "bricks")
    mz = (z0 + z1) // 2
    for x in (x0, x1): s.box(x, y + 1, mz - 1, x, y + 4, mz + 1, "air")
    if clock:
        for x, q in ((x0, -1), (x1, 1)):
            s.box(x, y + 8, mz - 4, x, y + 14, mz + 4, "bricks"), s.disc(x, y, mz, 0, "polished_andesite")
            for dy in range(-3, 4):
                for dz in range(-3, 4):
                    if math.hypot(dy, dz) <= 3.2: s.set(x + q, y + 11 + dy, mz + dz, "smooth_quartz" if math.hypot(dy, dz) < 2.6 else "gold_block")
            s.box(x + q, y + 11, mz, x + q, y + 13, mz, "black_concrete"), s.box(x + q, y + 11, mz, x + q, y + 11, mz + 2, "black_concrete")
            s.box(x, y + 15, mz - 3, x, y + 15, mz + 3, "deepslate_tiles"), s.set(x, y + 16, mz, "deepslate_tiles"), s.set(x, y + 17, mz, "lightning_rod")
    for z in range(z0 + 4, z1 - 2, 6): s.set((x0 + x1) // 2, y + 9, z, "chain"), s.set((x0 + x1) // 2, y + 8, z, "lantern[hanging=true]")


def platform(s, x0, z0, x1, z1, y):
    s.box(x0, y - 3, z0, x1, y - 1, z1, "stone_bricks"), s.box(x0, y, z0, x1, y, z1, "smooth_stone")
    for x in (x0, x1): s.box(x, y, z0, x, y, z1, "polished_andesite")
    mx = (x0 + x1) // 2
    for z in range(z0 + 3, z1 - 1, 8):
        s.box(mx, y + 1, z, mx, y + 5, z, "dark_oak_fence")
        s.set(mx + 1, y + 1, z, "lantern")
    s.box(x0 - 1, y + 6, z0 + 1, x1 + 1, y + 6, z1 - 1, "deepslate_tile_slab"), s.box(mx, y + 6, z0 + 1, mx, y + 6, z1 - 1, "deepslate_tiles")
    s.box(mx - 1, y + 1, (z0 + z1) // 2 + 2, mx - 1, y + 1, (z0 + z1) // 2 + 4, "spruce_stairs[facing=east]")


@site
def eisenwald_station():
    """An old town station: brick hall with a clock, two platforms, a parked train."""
    s = Site("eisenwald_station", "Eisenwald Station", (40, 44), 30, 11)
    s.island(38, 2, .05, 4)
    s.level(-26, -34, 22, 44, 2, ("stone_bricks", "andesite", "cobblestone"))
    station_house(s, -24, -18, -12, 18, 2)
    s.box(-11, 3, -30, 8, 6, 30, "air")
    platform(s, -10, -30, -5, 30, 4), platform(s, 6, -30, 11, 30, 4)
    s.box(-11, 3, -1, -11, 3, 1, "stone_brick_stairs[facing=east]"), s.box(-10, 4, -1, -10, 4, 1, "smooth_stone")
    s.box(-12, 3, -1, -12, 6, 1, "air")
    for x in (-2, 3): track(s, x, -34, 44, 3)
    carriage(s, 3, -28, 3), carriage(s, 3, -17, 3), carriage(s, 3, -6, 3, engine=True)
    for z in (-10, 8): s.box(-22, 3, z, -14, 3, z, "spruce_slab")
    for x, z in ((-30, -10), (-31, 6), (20, -22), (20, 20), (27, 2)): s.tree(x, z, "oak", 6, 3)
    for z in (-14, 0, 14): s.post(17, z, 4)
    s.path([(-36, 0), (-25, 0)], ROAD, 2), s.scatter(80, ("short_grass", "dandelion", "fern"))
    s.place("eisenwald_station", -7, 5, 0, 12), s.person("station_conductor", -7, 5, 6, -90)
    s.dock(z0=None, x=-30)
    return s


@site
def oshibana_line():
    """The railway between the two stations: a stone viaduct across the water, with the Magic Mobile's road beside it."""
    s = Site("oshibana_line", "The Oshibana Line", (9, 68), 14, 12)
    for z in range(-68, 69):
        arch = abs((z + 68) % 17 - 8)                                   # 0 mid-arch .. 8 at a pier
        low = -1 if arch < 5 else -4 if arch < 7 else s.y0
        for x in range(-5, 7):
            for y in range(low, 3): s.set(x, y, z, STONE)
        s.box(-4, 2, z, 0, 2, z, "gravel"), s.box(1, 2, z, 5, 2, z, ROAD)
        s.set(-5, 3, z, "stone_brick_wall"), s.set(6, 3, z, "stone_brick_wall")
        if arch == 8: s.set(-5, 4, z, "lantern"), s.set(6, 4, z, "lantern")
        for y in range(3, 8):
            for x in range(-4, 6): s.set(x, y, z, "air")
        s.set(-2, 3, z, "powered_rail[shape=north_south,powered=false]" if z % 9 == 0 else "rail[shape=north_south]")
    for z in (-8, 9):                                                   # boat ladders at two piers, with a gap in the wall
        s.box(6, 3, z, 6, 4, z, "air"), s.box(6, -2, z, 6, 2, z, "stone_bricks")
        for y in range(-2, 3): s.set(7, y, z, f"ladder[facing=east,waterlogged={'true' if y <= 0 else 'false'}]")
    s.place("oshibana_line", 3, 3, 0, 16)
    return s


@site
def oshibana_station():
    """Oshibana's station is the middle of a small, friendly town. Four broken anchors still hold scraps of the wind wall."""
    s = Site("oshibana_station", "Oshibana Station", (44, 42), 34, 13)
    s.island(40, 2, .05, 5)
    s.level(-30, -42, 26, 42, 2, ("stone_bricks", "andesite", "cobblestone", "stone_bricks"))
    station_house(s, -24, -20, -10, 20, 2)
    platform(s, -8, -30, -5, 30, 4), platform(s, 6, -30, 9, 30, 4)
    s.box(-9, 3, -1, -9, 3, 1, "stone_brick_stairs[facing=east]"), s.box(-10, 3, -1, -10, 6, 1, "air")
    for x in (-2, 3): track(s, x, -42, 42, 3)
    carriage(s, -2, -26, 3, colour="red_terracotta"), carriage(s, -2, -15, 3, colour="red_terracotta")
    # town houses round the square
    for i, (x, z) in enumerate(((14, -26), (14, -12), (14, 2), (14, 16))):
        s.house(x, z, x + 10, z + 8, 2, 5 + i % 2 * 2, ("yellow_terracotta", "white_terracotta", "orange_terracotta", "light_gray_terracotta")[i],
                stair=("brick_stairs", "dark_oak_stairs")[i % 2], ridge=("bricks", "dark_oak_planks")[i % 2], door="w")
    for x, z in ((-28, -28), (-28, 28), (12, -34), (12, 32)):           # wind-wall anchors
        s.cone(x, 3, z, 2, 6, "polished_deepslate"), s.set(x, 9, z, "lime_stained_glass")
        for i in range(60):
            a = i * .5
            s.set(x + (1.5 + i * .04) * math.cos(a), 5 + i * .28, z + (1.5 + i * .04) * math.sin(a), ("white_stained_glass", "light_gray_stained_glass", "lime_stained_glass"))
    s.scatter(60, ("short_grass", "dandelion", "poppy"))
    s.place("oshibana_station", -17, 3, 0, 12)
    s.dock(x=-34)
    return s


@site
def clover_canyon():
    """The railway crosses a deep canyon on one long bridge."""
    s = Site("clover_canyon", "Clover Canyon", (40, 50), 40, 14)
    n = s.noise(22, 9)

    def h(x, z):
        gap = abs(z + 3 * n(x, 0)) - 15
        side = max(abs(x) - 30, abs(z) - 46) + 3 * n(z, x)
        if side > 6: return None
        if gap < 0: return -6 if side < 0 else None
        return min(20, 1 + gap * 5 + 2 * n(x, z)) if side < 0 else -side * 4
    bands = ("terracotta", "terracotta", "orange_terracotta", "red_sandstone", "brown_terracotta")
    s.land(h, top=("grass_block", "coarse_dirt", "grass_block"), rock=bands, beach=None)
    for z in range(-50, 51):                                            # ramp up from the line's level, over the bridge, down again
        y = 2 + max(0, min(18, round((50 - abs(z)) * .62)))
        for x in range(-6, 8):
            for yy in range(y + 1, min(s.top, y + 12) + 1): s.set(x, yy, z, "air")
            deep = s.y0 if abs(z) > 16 or abs(z) in (0, 1) and x not in range(-3, 5) else y - 2
            for yy in range(deep, y): s.set(x, yy, z, STONE if -5 <= x <= 6 else ("terracotta", "red_sandstone")) if not s.solid(x, yy, z) or yy > y - 3 else None
            s.set(x, y, z, "gravel" if -5 < x < 1 else ROAD), s.ground.__setitem__((x, z), y)
        if abs(z) <= 18: s.set(-6, y + 1, z, "stone_brick_wall"), s.set(7, y + 1, z, "stone_brick_wall")
        up = 2 + max(0, min(18, round((50 - abs(z + (1 if z < 0 else -1))) * .62))) > y
        s.set(-2, y + 1, z, ("rail[shape=ascending_south]" if z < 0 else "rail[shape=ascending_north]") if up else "rail[shape=north_south]")
    for q in (-1, 1):                                                   # trestle under the bridge
        for z in range(-12, 13, 6): s.line((q * 4, 18, z), (q * 8, s.y0 + 6, z), "dark_oak_log")
    for x, z in ((-22, -34), (-16, 34), (20, -30), (24, 36), (14, 26), (-26, 24)): s.pine(x, z, 8) if (x, z) in s.ground else None
    s.scatter(90, ("dead_bush", "short_grass", "fern"), ("grass_block",))
    for z in (-49, 49):                                                 # boat ladders at both ends
        for y in range(-2, s.g(7, z) + 1): s.set(7, y, z, "stone_bricks"), s.set(8, y, z, f"ladder[facing=east,waterlogged={'true' if y <= 0 else 'false'}]")
        s.box(8, s.g(7, z) + 1, z, 8, s.g(7, z) + 3, z, "air")
    s.place("clover_canyon", 3, 21, 0, 14)
    return s


@site
def clover_valley():
    """Hills and woods outside the guild masters' meeting hall."""
    s = Site("clover_valley", "Clover Valley", 50, 34, 15)
    s.island(46, 2, .08, 6, 9)
    s.level(-30, -30, -6, -8, 4, "grass_block", "dirt")
    s.house(-28, -28, -8, -12, 4, 9, "white_terracotta", "stripped_oak_log", "oak_planks", "green_glazed_terracotta" and "dark_prismarine_stairs", "dark_prismarine", "s", axis="x")
    s.tube(-18, 5, 26, -20, 4, "white_terracotta"), s.cyl(-18, 5, 25, -20, 3, "air"), s.cone(-18, 27, -20, 5, 7, "dark_prismarine")
    s.box(-20, 5, -21, -16, 13, -19, "air"), s.disc(-18, 4, -20, 5, "polished_diorite")
    for z in (-26, -14): s.box(-26, 5, z, -10, 5, z, "oak_slab")
    s.disc(16, 3, 14, 15, "grass_block"), s.cyl(16, 4, 20, 14, 15, "air"), s.cyl(16, -2, 2, 14, 15, "dirt")   # the field where it woke
    for (x, z) in [(16 + dx, 14 + dz) for dx in range(-15, 16) for dz in range(-15, 16) if math.hypot(dx, dz) <= 15]: s.ground[x, z] = 3
    for i in range(7):                                                  # giant roots torn out of the ground
        a = i * .9
        s.line((16 + 12 * math.cos(a), 3, 14 + 12 * math.sin(a)), (16 + 15 * math.cos(a + .5), 7 + i % 3, 14 + 15 * math.sin(a + .5)), "dark_oak_wood", 1)
    s.path([(0, -46), (-4, -20), (-14, -9)], ROAD, 1.6), s.path([(-4, -14), (8, 4), (16, 14)], ROAD, 1.6)
    s.disc(16, 3, 14, 4, ("coarse_dirt", "podzol", "coarse_dirt"))
    for i in range(34):
        a, d = s.r.uniform(0, 6.28), s.r.uniform(14, 41)
        x, z = round(d * math.cos(a)), round(d * math.sin(a))
        if s.get(x, s.g(x, z), z) == "grass_block" and math.hypot(x - 16, z - 14) > 18 and not (-33 < x < -3 and -33 < z < -5): s.tree(x, z, ("oak", "birch")[i % 2], s.r.randint(5, 8), 3)
    s.scatter(160, ("short_grass", "short_grass", "oxeye_daisy", "poppy", "fern"))
    s.place("clover_valley", 16, 4, 14, 14)
    s.dock()
    return s


@site
def galuna_village():
    """A fenced village of straw-roofed huts under the purple moon, on the shore beside the island's temple."""
    s = Site("galuna_village", "Galuna Village", (46, 32), 20, 17)
    s.island(26, 3, .1, 8, top=("grass_block", "grass_block", "podzol"))
    s.level(-18, -18, 18, 18, 3, ("grass_block", "grass_block", "coarse_dirt"), "dirt")
    for i in range(140):                                                # sharpened palisade
        a = i / 140 * 6.283
        x, z = round(19 * math.cos(a)), round(19 * math.sin(a))
        if abs(z) < 3 and x > 0: continue
        y = s.g(x, z)
        s.box(x, y - 2, z, x, y + 4 + i % 2, z, "stripped_jungle_log")
    for q in (-3, 3): s.box(19, 1, q, 19, 9, q, "jungle_log"), s.set(19, 10, q, "soul_lantern")
    s.box(19, 9, -3, 19, 9, 3, "jungle_log"), s.box(17, 4, -2, 21, 8, 2, "air")
    for i, (x, z) in enumerate(((-13, -6), (-13, 6), (-4, -13), (5, -13), (-4, 13), (6, 13))):
        s.cyl(x, 3, 3, z, 3.4, "jungle_planks"), s.tube(x, 4, 6, z, 3.4, ("stripped_jungle_log", "mud_bricks", "packed_mud")), s.cyl(x, 4, 6, z, 2.3, "air")
        s.cone(x, 7, z, 5, 5, "hay_block")
        dx, dz = (1, 0) if x < -8 else (0, 1) if z < 0 else (0, -1)
        s.box(x + dx * 2, 4, z + dz * 2, x + dx * 4, 5, z + dz * 4, "air")
        s.set(x, 4, z, "campfire[lit=false]")
    s.disc(0, 3, 0, 4, "gravel"), s.set(0, 4, 0, "campfire[lit=true]")
    for a in range(0, 360, 45): s.set(3 * math.cos(math.radians(a)), 4, 3 * math.sin(math.radians(a)), "stripped_jungle_log[axis=x]") if a % 90 else None
    for x, z in ((12, 9), (12, -9), (-20, 0), (0, 23), (23, 12), (-22, -10)): s.tree(x, z, "jungle", 8, 3) if (x, z) in s.ground else None
    s.scatter(120, ("fern", "short_grass", "blue_orchid", "allium"))
    s.path([(4, 0), (26, 0)], ROAD, 1.5)
    for x in range(22, 47):                                             # a rope bridge towards the temple's island
        for z in (-1, 0, 1):
            if (x, z) not in s.ground: s.set(x, 2, z, "jungle_slab[type=top]")
        for z in (-2, 2):
            if (x, z) not in s.ground: s.set(x, 3, z, "jungle_fence"), s.set(x, 2, z, "jungle_planks") if x % 4 == 0 else s.set(x, 2, z, "jungle_slab[type=top]")
        if (x, 2) not in s.ground and x % 8 == 0:
            for z in (-2, 2): s.box(x, s.y0, z, x, 2, z, "jungle_log"), s.set(x, 4, z, "lantern")
    s.place("galuna_village", 9, 4, 0, 12), s.person("galuna_village_chief", 5, 4, -5, -60)
    return s


@site
def phantom_lord():
    """A guild hall like a castle that walks out of the lake on huge mechanical legs, the great cannon at its front."""
    s = Site("phantom_lord", "The Walking Guild", (44, 50), 78, 19)
    B, D, K = ("polished_blackstone_bricks", "polished_blackstone_bricks", "cracked_polished_blackstone_bricks"), "deepslate_tiles", ("deepslate_bricks", "deepslate_bricks", "cracked_deepslate_bricks")
    F = 22                                                              # the deck the castle stands on
    for q in (-1, 1):                                                   # six jointed legs with claw feet
        for z in (-22, 0, 22):
            s.line((q * 18, F - 2, z), (q * 36, F + 8, z * 1.15), "iron_block", 2.2), s.line((q * 36, F + 8, z * 1.15), (q * 34, -4, z * 1.3), K, 2.4)
            s.ball(q * 36, F + 8, round(z * 1.15), 4, "polished_deepslate"), s.cone(q * 34, s.y0, round(z * 1.3), 6, 22, "polished_deepslate")
            for d in (-3, 0, 3): s.line((q * 34, 2, z * 1.3), (q * 40, s.y0 + 14, z * 1.3 + d * 2), "iron_block", 1)
    s.box(-22, F - 3, -30, 22, F - 1, 30, K), s.box(-22, F, -30, 22, F, 30, ("polished_andesite", "stone_bricks"))
    for i in range(4): s.box(-22 + i * 3, F - 4 - i, -30 + i * 3, 22 - i * 3, F - 4 - i, 30 - i * 3, "polished_blackstone")
    s.walls(-22, F + 1, -30, 22, F + 2, 30, B)
    for x in range(-22, 23, 2): s.set(x, F + 3, -30, B), s.set(x, F + 3, 30, B)
    # main keep, three tiers with red windows and pointed towers
    for x, z, r, h0 in ((0, 0, 16, 18), (0, -4, 11, 30), (0, -6, 7, 40)):
        s.box(x - r, F + 1, z - r, x + r, F + h0, z + r, "air") if r == 16 else None
        s.walls(x - r, F + (1 if r == 16 else h0 - 12), z - r, x + r, F + h0, z + r, B)
        s.box(x - r, F + h0, z - r, x + r, F + h0, z + r, D)
        for a in range(-r + 3, r - 2, 5):
            for y in range(F + h0 - 9, F + h0 - 4):
                for px, pz in ((x + a, z - r), (x + a, z + r), (x - r, z + a), (x + r, z + a)): s.set(px, y, pz, "red_stained_glass")
        for qx in (-1, 1):
            for qz in (-1, 1):
                s.tube(x + qx * r, F + (1 if r == 16 else h0 - 12), F + h0 + 4, z + qz * r, 3, K), s.cone(x + qx * r, F + h0 + 5, z + qz * r, 4, 11, D)
    s.box(-6, F + 1, 16, 6, F + 9, 16, "air"), s.box(-5, F + 1, 15, 5, F + 8, 15, "air")
    for x in (-7, 7): s.box(x, F + 1, 17, x, F + 10, 17, "polished_blackstone"), s.set(x, F + 11, 17, "soul_lantern")
    s.box(-7, F + 10, 17, 7, F + 10, 17, "polished_blackstone")
    # inside: a hall with the cannon's lacrima at its heart, stairs up
    s.box(-15, F, -15, 15, F, 15, ("polished_deepslate", "deepslate_tiles")), s.box(-2, F + 1, -8, 2, F + 1, 14, "red_carpet")
    for x in (-9, 9):
        for z in range(-10, 13, 7): s.box(x, F + 1, z, x, F + 17, z, "polished_basalt"), s.set(x, F + 1, z + 1, "soul_lantern")
    for x in (-9, 9):
        for z in range(-10, 13, 7): s.set(x - x // 9, F + 6, z, "polished_basalt[axis=x]"), s.set(x - x // 9 * 1, F + 5, z, "soul_lantern[hanging=true]")
    for x in (-4, 4):
        for z in (-4, 4, 11): s.box(x, F + 13, z, x, F + 17, z, "chain"), s.set(x, F + 12, z, "lantern[hanging=true]")
    s.ball(0, F + 7, -11, 3, "light_blue_stained_glass", 1.8), s.ball(0, F + 7, -11, 1.8, "sea_lantern"), s.cyl(0, F + 1, F + 3, -11, 2, "iron_block")
    for q in (-1, 1): s.line((q * 5, F + 1, -11), (q * 2, F + 6, -11), "copper_block")
    # the cannon on the lake side (south), reaching out over the bow
    for z in range(17, 48): s.tube(0, F + 13, F + 13, z, 0, "iron_block")
    for z in range(16, 47):
        for dx in range(-5, 6):
            for dy in range(-5, 6):
                d = math.hypot(dx, dy)
                R = 4.6 if z > 42 or z % 9 == 0 else 3.8
                if R - 1.4 < d <= R: s.set(dx, F + 15 + dy, z, "gold_block" if z % 9 == 0 or z > 44 else "polished_blackstone")
                elif d <= R - 1.4: s.set(dx, F + 15 + dy, z, "air" if z > 30 else "sea_lantern" if z < 20 else "light_blue_stained_glass")
    for z in (20, 28): s.box(-1, F + 1, z, 1, F + 10, z, "iron_block")
    # ladder up the keep to the summit
    top = F + 40
    for y in range(F + 1, top + 1): s.set(8, y, -3, "ladder[facing=east]"), s.set(7, y, -3, "polished_blackstone") if not s.solid(7, y, -3) else None
    for y in (F + 18, F + 30, F + 40): s.box(9, y + 1, -3, 9, y + 3, -2, "air")
    s.set(7, top, -3, "polished_blackstone")
    s.box(-5, top + 1, -11, 5, top + 6, -1, "air")
    s.box(0, top + 1, -11, 0, top + 8, -11, "polished_blackstone_wall"), s.box(1, top + 5, -11, 5, top + 8, -11, "purple_wool")
    # a boarding ramp down to a jetty in front
    for i in range(F - 1):
        x = 20 - i
        s.box(x, F - i, 31, x, F - i, 33, "polished_blackstone_brick_stairs[facing=east]"), s.box(x, F - i - 1, 31, x, F - i - 1, 33, B), s.box(x, F - i + 1, 31, x, F - i + 4, 33, "air")
    s.box(19, F + 1, 30, 21, F + 3, 30, "air"), s.box(21, F, 31, 22, F, 33, "stone_bricks")
    s.box(-12, 1, 28, 0, 1, 40, "spruce_planks"), s.box(-12, 2, 28, -1, 5, 40, "air"), s.sea_ladder(-6, 41, 1)
    for x in (-12, 0):
        for z in (28, 40): s.box(x, s.y0, z, x, 1, z, "spruce_log"), s.post(x, z, 1, y=1) if x or z == 40 else None
    s.place("phantom_approach", -6, 2, 36, 12), s.place("phantom_jupiter_room", 0, F + 1, -5, 9), s.place("phantom_hall_interior", 0, F + 1, 8, 12)
    s.place("phantom_summit", 0, top + 1, -6, 8)
    return s


@site
def spirit_grave():
    """A lone grave on a cliff above a waterfall, with a view of the sea."""
    s = Site("spirit_grave", "The Spirit's Grave", 32, 30, 21)
    n = s.noise(20, 3)

    def h(x, z):
        d = math.hypot(x, z) / (25 * (1 + .1 * n(x, z)))
        if d > 1.45: return None
        if d > 1: return -(d - 1) * 50 - .6
        return max(1.4, min(17, 1 + (z * -.42 + 9 + 2 * n(z, x)) * min(1, (1 - d) * 5) * 1.0))
    s.land(h)
    s.disc(0, 15, -14, 6, "grass_block"), s.cyl(0, 16, 26, -14, 6, "air"), s.cyl(0, 6, 14, -14, 6, "stone")
    for (x, z) in [(dx, -14 + dz) for dx in range(-6, 7) for dz in range(-6, 7) if math.hypot(dx, dz) <= 6]: s.ground[x, z] = 15
    s.box(-1, 16, -17, 1, 16, -17, "polished_andesite"), s.box(0, 17, -17, 0, 19, -17, "polished_andesite"), s.box(-1, 18, -17, 1, 18, -17, "polished_andesite")
    s.box(-1, 15, -16, 1, 15, -15, "podzol"), s.set(-1, 16, -16, "white_tulip"), s.set(1, 16, -16, "lily_of_the_valley")
    pts = [(-4 + 9 * math.sin(i * .5), 24 - i * 2) for i in range(17)]
    for i, (x, z) in enumerate(pts):                                    # the old trail
        y = min(15, round(2 + i * .85))
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                X, Z = round(x + dx), round(z + dz)
                if math.hypot(X, Z + 14) < 6 or (X, Z) not in s.ground: continue
                for yy in range(-2, y): s.set(X, yy, Z, "dirt")
                s.set(X, y, Z, ROAD), s.box(X, y + 1, Z, X, y + 5, Z, "air"), s.ground.__setitem__((X, Z), y)
    for x in (12, 13, 14):                                              # the fall and its pool
        gy = 13
        s.box(x, s.y0, -9, x, gy, -14, "stone"), s.set(x, gy, -9, "water"), s.box(x, gy, -13, x, gy, -10, "water")
        s.box(x, 2, -8, x, gy, -8, "water"), s.box(x, 1, -8, x, 1, -2, "water"), s.box(x, 2, -7, x, 16, -2, "air")
    for x in (11, 15): s.box(x, s.y0, -14, x, 14, -8, ("stone", "mossy_cobblestone"))
    s.box(11, 0, -8, 15, 0, -1, "stone")
    for x, z in ((-12, -8), (-16, 2), (18, 4), (8, 14), (-14, 14), (-8, -18)): s.tree(x, z, "cherry" if x == -8 else "oak", 6, 3) if (x, z) in s.ground else None
    s.scatter(150, ("short_grass", "white_tulip", "azure_bluet", "fern"))
    s.place("spirit_grave_hill", 0, 16, -12, 9)
    s.dock()
    return s


@site
def akane_resort():
    """Akane Resort: a seaside hotel with a casino, a white beach with parasols, and a long pier."""
    s = Site("akane_resort", "Akane Resort", (46, 52), 40, 23)
    s.island(40, 2, .06, 9)
    s.level(-28, -30, 28, 0, 3, ("smooth_sandstone", "sandstone"))
    for z in range(1, 34):
        for x in range(-34, 35):
            if (x, z) in s.ground: s.set(x, s.g(x, z), z, "sand")
    # hotel: white tiers with balconies and orange roofs, a dome over the casino
    for i, (r, d, y) in enumerate(((22, 11, 3), (17, 9, 11), (11, 7, 19))):
        s.box(-r, y, -18 - d, r, y, -18 + d, "smooth_quartz"), s.box(-r, y + 1, -18 - d, r, y + 7, -18 + d, "air"), s.walls(-r, y + 1, -18 - d, r, y + 7, -18 + d, "white_concrete")
        for x in range(-r + 2, r - 1, 4):
            for z, q in ((-18 - d, -1), (-18 + d, 1)):
                s.box(x, y + 2, z, x + 1, y + 5, z, "light_blue_stained_glass")
                if q > 0 and i: s.box(x - 1, y, z + 1, x + 2, y, z + 1, "smooth_quartz_slab[type=top]"), s.box(x - 1, y + 1, z + 1, x + 2, y + 1, z + 1, "birch_fence")
        s.walls(-r - 1, y + 8, -19 - d, r + 1, y + 8, -17 + d, "orange_terracotta")
        s.box(-r, y + 8, -18 - d, r, y + 8, -18 + d, "smooth_quartz")
    s.ball(0, 27, -18, 7, "orange_terracotta", 5.6, .9), s.cyl(0, 20, 26, -18, 4, "air"), s.set(0, 34, -18, "gold_block")
    s.box(-2, 4, -7, 2, 8, -7, "air"), s.box(-3, 9, -6, 3, 10, -6, "gold_block"), s.box(-2, 9, -6, 2, 9, -6, "red_concrete")
    for x in range(-18, 19, 6): s.set(x, 10, -18, "lantern[hanging=true]")
    for x, z in ((-12, -20), (-4, -22), (6, -20), (14, -22)): s.box(x, 4, z, x + 2, 4, z + 1, "green_wool"), s.set(x, 5, z, "red_carpet")
    # pool, parasols, palms
    s.box(-24, 3, -4, -10, 3, 4, "smooth_quartz"), s.box(-22, 3, -3, -12, 3, 3, "water"), s.box(-22, 2, -3, -12, 2, 3, "light_blue_concrete"), s.box(-24, 4, -4, -10, 7, 4, "air")
    for i, (x, z) in enumerate(((-26, 14), (-16, 18), (-8, 12), (10, 16), (18, 11), (26, 15))):
        y = s.g(x, z)
        s.box(x, y + 1, z, x, y + 3, z, "birch_fence"), s.disc(x, y + 4, z, 2.3, ("red_wool", "white_wool", "light_blue_wool", "yellow_wool")[i % 4]), s.set(x + 1, y + 1, z, "birch_slab")
    for x, z in ((-30, 4), (-22, 8), (22, 3), (31, 6), (14, 6)):
        y = s.g(x, z)
        s.box(x, y + 1, z, x, y + 7, z, "jungle_log")
        for a in range(8):
            for k in range(1, 5): s.set(x + k * math.cos(a * .785), y + 8 - (k > 2) - (k > 3), z + k * math.sin(a * .785), "jungle_leaves[persistent=true]")
    s.path([(0, -6), (0, 36)], "birch_planks", 1.6)
    s.dock(x=0, wood="birch", y=2)
    for zz in range(26, 53): s.box(-3, 2, zz, 3, 2, zz, "birch_planks"), s.box(-3, 3, zz, 3, 6, zz, "air"), s.box(-3, s.y0, zz, -3, 1, zz, "birch_log") if zz % 6 == 0 else None, s.box(3, s.y0, zz, 3, 1, zz, "birch_log") if zz % 6 == 0 else None
    for zz in range(28, 53, 6): s.post(-3, zz, 1, "birch_fence", y=2), s.post(3, zz, 1, "birch_fence", y=2)
    s.place("akane_resort_pier", 0, 3, 40, 14), s.person("resort_captive", 2, 3, 30, 60)
    return s


@site
def tower_of_heaven():
    """A chaotic, twisted tower of overlapping metal pipes and gold on a tiny island, a stair winding round it to a green
    crystal sphere with red eye marks and a golden spiral on top (wiki: R-System). Etherion's lacrima already shows through."""
    s = Site("tower_of_heaven", "The Tower of Heaven", 40, 118, 25)
    s.island(26, 3, .16, 10, top=("stone", "gravel", "cobblestone"), under="stone", beach="gravel")
    H = 84

    def axis(y): return 3.2 * math.sin(y * .075), 3.2 * math.cos(y * .06) - 3.2

    def rad(y): return 11.5 - 4.5 * min(1, y / 60) + 1.2 * math.sin(y * .35)
    for y in range(3, H + 1):                                           # hollow core
        cx, cz = axis(y)
        r = rad(y)
        s.disc(cx, y, cz, r, ("gray_terracotta", "gray_terracotta", "cyan_terracotta", "polished_deepslate"), r - 2)
        s.disc(cx, y, cz, r - 2, "air")
    for k in range(7):                                                  # overlapping tubes winding up the outside
        for y4 in range(3 * 3, H * 3):
            y = y4 / 3
            cx, cz = axis(y)
            a = k * .9 + y * (.055 + .012 * k) * (1 if k % 2 else -1)
            r = rad(y) + .8
            m = ("oxidized_copper", "polished_deepslate", "gray_concrete", "gold_block", "weathered_copper", "polished_blackstone", "oxidized_cut_copper")[k]
            s.ball(round(cx + r * math.cos(a)), round(y), round(cz + r * math.sin(a)), 1.5 if k != 3 else .6, m)
    for y in (14, 30, 46, 62, 78):                                      # gold rings, lacrima breaking out
        cx, cz = axis(y)
        s.disc(cx, y, cz, rad(y) + 2.4, "gold_block", rad(y) + 1.2)
        for i in range(4):
            a = i * 1.6 + y
            p = (cx + rad(y) * math.cos(a), y + 3, cz + rad(y) * math.sin(a))
            s.line(p, (p[0] + 5 * math.cos(a), y + 10, p[2] + 5 * math.sin(a)), ("light_blue_stained_glass", "amethyst_block", "sea_lantern", "light_blue_stained_glass"), 1)
    floors = {3: "cells", 20: "card", 36: "stairwell", 58: "keep"}
    for y in floors:
        cx, cz = axis(y)
        s.disc(cx, y, cz, rad(y) - 1.5, "polished_deepslate" if y != 20 else ("red_wool", "red_wool", "gold_block"))
    def stair(y, end, a):
        """A spiral against the wall, always two wide; returns the angle it stopped at."""
        while y < end:
            cx, cz = axis(round(y))
            r = rad(round(y)) - 3
            for q in (0, 1, 1.8):
                x, z = round(cx + (r - q) * math.cos(a)), round(cz + (r - q) * math.sin(a))
                for yy in range(1, 5):
                    if yy > 1 or "slab" not in s.get(x, math.floor(y) + yy, z): s.set(x, math.floor(y) + yy, z, "air")
                s.set(x, math.floor(y), z, "polished_deepslate_slab[type=" + ("bottom" if y % 1 < .5 else "top") + "]")
            a += .5 / max(2.5, r)
            y += .25
        return a
    turn = stair(3.0, H - 5, 0.0)
    # the outer door and the cells
    cx, cz = axis(4)
    s.box(-2, 4, 5, 2, 7, 16, "air"), s.box(-2, 3, 5, 2, 3, 22, "polished_deepslate")
    for x in (-3, 3): s.box(x, 4, 11, x, 8, 13, "gold_block")
    for i in range(4): s.box(round(cx - 7), 4, round(cz - 3 + i * 2), round(cx - 5), 6, round(cz - 3 + i * 2), "iron_bars")
    # crown: green sphere, red eyes, crystal spines, golden spiral
    cx, cz = (round(v) for v in axis(H))
    s.disc(cx, H, cz, 11, "polished_deepslate"), s.disc(cx, H, cz, 11, "gold_block", 10), s.disc(cx, H - 1, cz, 9, "gray_terracotta")
    s.box(cx - 4, H, cz - 4, cx + 4, H, cz + 4, "polished_deepslate")
    s.ball(cx, H + 9, cz, 10, ("green_stained_glass", "green_stained_glass", "lime_stained_glass"), 9), s.ball(cx, H + 9, cz, 9, "air"), s.disc(cx, H, cz, 11, "polished_deepslate", -1)
    for yy in range(H - 3, H): s.disc(cx, yy, cz, 1, "polished_deepslate")
    for i in range(6):
        b = i * 1.047
        x, z = cx + 10 * math.cos(b), cz + 10 * math.sin(b)
        s.ball(round(x), H + 11, round(z), 1.2, "red_stained_glass"), s.line((x, H + 4, z), (cx + 17 * math.cos(b), H + 22, cz + 17 * math.sin(b)), ("light_blue_stained_glass", "amethyst_block"), 1)
    for i in range(80):
        r = 3.4 * (1 - i / 80)
        s.ball(round(cx + r * math.cos(i * .45)), H + 18 + round(i * .18), round(cz + r * math.sin(i * .45)), 1, "gold_block")
    s.disc(cx, H + 1, cz, 3, "air"), s.box(cx - 1, H + 1, cz + 7, cx + 1, H + 3, cz + 11, "air")
    stair(H - 5.0, H + 1, turn)                                         # and on through the crown's floor
    for name, y, r in (("heaven_tower_cells", 3, 10), ("heaven_card_room", 20, 8), ("heaven_stairwell", 36, 8), ("heaven_keep_landing", 58, 7)):
        x, z = (round(v) for v in axis(y))
        s.box(x - 1, y, z - 1, x + 1, y, z + 1, "polished_deepslate" if y != 20 else "red_wool"), s.box(x - 1, y + 1, z - 1, x + 1, y + 4, z + 1, "air")
        s.set(x + 2, y + 1, z, "soul_lantern"), s.set(x + 2, y, z, "polished_deepslate"), s.place(name, x, y + 1, z, r)
    x, z = (round(v) for v in axis(58))
    s.person("council_watcher", x, 59, z + 1, 0)
    s.place("heaven_tower_summit", cx, H + 1, cz, 9)
    s.dock()
    return s


@site
def eclipse_gate():
    """The Eclipse Gate: a colossal clockwork double door, standing in a plaza below the palace."""
    s = Site("eclipse_gate", "The Eclipse Gate", 38, 50, 27)
    s.island(34, 2, .04, 12)
    s.disc(0, 2, 0, 28, ("polished_andesite", "stone_bricks", "polished_andesite", "smooth_stone")), s.cyl(0, 3, 40, 0, 28, "air")
    for (x, z) in [(x, z) for x in range(-28, 29) for z in range(-28, 29) if math.hypot(x, z) <= 28]: s.ground[x, z] = 2
    for r in (9, 18, 27): s.disc(0, 2, 0, r, "gold_block" if r == 9 else "polished_deepslate", r - 1)
    for i in range(12): s.line((10 * math.cos(i * .5236), 2, 10 * math.sin(i * .5236)), (17 * math.cos(i * .5236), 2, 17 * math.sin(i * .5236)), "polished_deepslate")
    G = -18
    s.box(-19, 2, G - 4, 19, 4, G + 3, "polished_blackstone_bricks"), s.box(-17, 5, G - 3, 17, 40, G + 2, "polished_deepslate"), s.box(-12, 5, G - 3, 12, 34, G + 2, "deepslate_tiles")
    for x in (-15, 15): s.box(x - 2, 5, G - 4, x + 2, 42, G + 3, "polished_blackstone"), s.box(x, 5, G + 4, x, 42, G + 4, "gold_block"), s.cone(x, 43, G, 3, 6, "gold_block")
    s.box(0, 5, G + 3, 0, 34, G + 3, "gold_block"), s.box(-12, 35, G + 3, 12, 35, G + 3, "gold_block")
    for q in (-1, 1):                                                   # locks and gears on each leaf
        for y in (12, 22):
            for dx in range(-5, 6):
                for dy in range(-5, 6):
                    d, t = math.hypot(dx, dy), math.atan2(dy, dx)
                    if d <= 4.2 or d <= 5.3 and math.cos(t * 8) > 0: s.set(q * 6 + dx, y + dy, G + 3, "gold_block" if 3 < d or d < 1.2 else "copper_block" if d > 2 else "polished_blackstone")
    for dx in range(-9, 10):                                            # the great dial with a sun and moon
        for dy in range(-9, 10):
            d = math.hypot(dx, dy)
            if d <= 9: s.set(dx, 36 + dy * .0 + dy, G + 4, "gold_block" if d > 7.6 or d < 1.6 else "sea_lantern" if d > 6.4 and round(math.atan2(dy, dx) * 6 / 3.1416, 1) % 1 < .25 else "blue_concrete" if dx < 0 else "orange_terracotta")
    for a in (.9, 2.4): s.line((0, 36, G + 5), (6 * math.cos(a), 36 + 6 * math.sin(a), G + 5), "polished_blackstone")
    for i in range(10):
        a = .35 + i * .27
        x, z = round(26 * math.cos(a)), round(26 * math.sin(a))
        s.box(x, 3, z, x, 8, z, "quartz_pillar"), s.set(x, 9, z, "sea_lantern"), s.set(x, 10, z, "gold_block")
    for x, z in ((-31, 4), (31, 4), (-26, 17), (26, 17)): s.tree(x, z, "cherry", 5, 3)
    s.scatter(90, ("pink_tulip", "poppy", "allium", "short_grass"))
    s.place("eclipse_gate_plaza", 0, 3, 2, 16)
    s.dock()
    return s


@site
def worth_woodsea():
    """Worth Woodsea: a forest gone dark from what is sealed in it, with an ancient city and a cave shrine deep inside."""
    s = Site("worth_woodsea", "Worth Woodsea", 54, 40, 29)
    s.island(50, 3, .12, 13, 5, top=("podzol", "podzol", "mycelium", "coarse_dirt"), rock=("stone", "tuff"))
    for x, z, w in ((-4, -20, 7), (12, -24, 5), (-18, -14, 5), (8, -10, 4)):   # broken city blocks
        y = s.g(x, z)
        for yy in range(y - 2, y + 9):
            for dx in range(-w, w + 1):
                for dz in range(-w, w + 1):
                    if max(abs(dx), abs(dz)) == w and s.r.random() > (yy - y) * .09: s.set(x + dx, yy, z + dz, ("mossy_stone_bricks", "cracked_stone_bricks", "stone_bricks", "mossy_cobblestone"))
        s.box(x - 1, y + 1, z + w, x + 1, y + 3, z + w, "air")
    y = s.g(-4, -34)
    s.ball(-4, y + 3, -36, 9, ("stone", "tuff", "mossy_cobblestone")), s.ball(-4, y + 3, -34, 6, "air"), s.box(-7, y + 1, -30, -1, y + 5, -26, "air"), s.box(-10, y - 1, -40, 2, y, -26, "mossy_cobblestone")
    s.box(-5, y + 1, -39, -3, y + 4, -39, "polished_deepslate"), s.set(-4, y + 5, -39, "soul_lantern")
    s.level(-9, 5, 9, 23, 3, ("podzol", "coarse_dirt", "podzol"), "dirt")
    for i in range(130):
        a, d = s.r.uniform(0, 6.28), 48 * math.sqrt(s.r.random())
        x, z = round(d * math.cos(a)), round(d * math.sin(a))
        if (x, z) not in s.ground or s.get(x, s.g(x, z), z) not in ("podzol", "mycelium", "coarse_dirt") or max(abs(x), abs(z - 14)) < 12 or math.hypot(x + 3, z + 24) < 14 or abs(x) < 3 and z > 20: continue
        if any(s.solid(x + dx, s.g(x, z) + 2, z + dz) for dx in (-2, 0, 2) for dz in (-2, 0, 2)): continue
        hh = s.r.randint(11, 20)
        s.tree(x, z, "dark_oak", hh, 4)
        for dx, dz in ((1, 0), (0, 1), (1, 1)): s.box(x + dx, s.g(x, z) - 1, z + dz, x + dx, s.g(x, z) + hh - 1, z + dz, "dark_oak_log")
    s.scatter(200, ("fern", "brown_mushroom", "dead_bush", "fern"), ("podzol", "mycelium", "coarse_dirt"))
    s.path([(0, 48), (0, 14), (-3, -12)], ("coarse_dirt", "mossy_cobblestone"), 1.4)
    s.place("worth_woodsea", 0, 4, 14, 14)
    s.dock()
    return s


@site
def nirvana():
    """Nirvana: an ancient stone city standing on huge legs, its light half white and half black."""
    s = Site("nirvana", "Nirvana", 54, 78, 31)
    F = 30
    for i in range(6):                                                  # six legs with great feet
        a = i * 1.047 + .52
        c, q = math.cos(a), math.sin(a)
        s.line((26 * c, F - 4, 26 * q), (45 * c, F - 1, 45 * q), ("tuff_bricks", "tuff", "polished_tuff"), 4), s.line((45 * c, F - 1, 45 * q), (47 * c, -8, 47 * q), ("tuff_bricks", "tuff", "polished_tuff"), 4)
        s.cone(round(46 * c), s.y0, round(46 * q), 7, 18, "tuff"), s.ball(round(45 * c), F, round(45 * q), 5.4, "polished_tuff")
        s.disc(round(45 * c), F + 4, round(45 * q), 2, "purple_stained_glass" if i % 2 else "sea_lantern")
    for i in range(12): s.disc(0, F - 1 - i, 0, 34 - i * 2.4, ("tuff", "stone", "tuff_bricks"))
    s.disc(0, F, 0, 35, ("stone_bricks", "tuff_bricks", "mossy_stone_bricks", "cracked_stone_bricks")), s.tube(0, F + 1, F + 2, 0, 35, "tuff_bricks")
    s.box(-2, F, -34, 2, F, 34, "polished_tuff"), s.box(-34, F, -2, 34, F, 2, "polished_tuff")
    for i in range(34):                                                 # terraces of empty stone houses
        a, d = i * 2.4, 13 + 19 * math.sqrt(i / 34)
        x, z = round(d * math.cos(a)), round(d * math.sin(a))
        if min(abs(x), abs(z)) < 6: continue
        w, hh = 2 + i % 2, 4 + (i * 7) % 6
        s.box(x - w, F + 1, z - w, x + w, F + hh, z + w, "air"), s.walls(x - w, F + 1, z - w, x + w, F + hh, z + w, ("stone_bricks", "tuff_bricks", "mossy_stone_bricks"))
        s.box(x - w, F + hh, z - w, x + w, F + hh, z + w, "polished_tuff"), s.box(x, F + 1, z + w, x, F + 2, z + w, "air"), s.box(x - w, F + 3, z, x + w, F + 3, z, "air")
        s.ball(x, F + hh, z, w, "tuff_bricks", w - 1.2) if i % 3 == 0 else None
    for y, r in ((F + 1, 10), (F + 2, 9), (F + 3, 8)): s.disc(0, y, 0, r, "polished_tuff")    # the king's dais and its two lights
    s.cyl(0, F + 4, F + 14, 0, 8, "air")
    for i in range(8):
        a = i * .785 + .39
        s.box(round(7 * math.cos(a)), F + 4, round(7 * math.sin(a)), round(7 * math.cos(a)), F + 12, round(7 * math.sin(a)), "polished_tuff")
    s.disc(0, F + 13, 0, 8.5, "tuff_bricks", 3.2), s.disc(0, F + 14, 0, 7, "polished_tuff", 3.2)
    for y in range(F + 15, 78): s.disc(0, y, 0, 2.6, "white_stained_glass" if (y // 3) % 2 else "black_stained_glass", 1.6), s.set(0, y, 0, "sea_lantern")
    for i in range(F - 1):                                              # stair up from the jetty
        x = 30 - i
        s.box(x, F - i, 36, x, F - i, 38, "stone_brick_stairs[facing=east]"), s.box(x, F - i - 1, 36, x, F - i - 1, 38, STONE), s.box(x, F - i + 1, 36, x, F - i + 4, 38, "air")
    s.box(30, F, 14, 33, F, 38, "stone_bricks"), s.box(31, F + 1, 12, 33, F + 4, 38, "air"), s.box(28, F + 1, 12, 33, F + 3, 17, "air"), s.box(27, F, 12, 33, F, 18, "stone_bricks")
    s.box(-9, 1, 34, 1, 1, 42, "spruce_planks"), s.box(-9, 2, 34, -1, 5, 42, "air"), s.sea_ladder(-4, 43, 1)
    for x in (-9, 1):
        for z in (34, 42): s.box(x, s.y0, z, x, 1, z, "spruce_log")
    s.place("nirvana_ruins", 0, F + 1, 20, 12), s.place("nirvana_core", 0, F + 4, 0, 9)
    return s


@site
def windmill_hall():
    """The shrunken guild's hall in X791: a small run-down building with a windmill beside it."""
    s = Site("windmill_hall", "The Windmill Hall", (34, 32), 34, 33)
    s.island(28, 2, .1, 14, 2)
    s.level(-20, -14, 14, 12, 3, ("grass_block", "grass_block", "coarse_dirt"), "dirt")
    s.house(-16, -9, -2, 5, 3, 5, "oak_planks", "stripped_spruce_log", "spruce_planks", "spruce_stairs", "spruce_planks", "s", base="cobblestone")
    for i in range(9): s.set(s.r.randint(-16, -2), s.r.randint(9, 14), s.r.randint(-9, 5), "air") if i % 2 else None       # holes in the roof
    s.box(-14, 4, -7, -4, 4, -7, "spruce_planks"), s.set(-12, 5, -7, "lantern"), s.box(-13, 4, -2, -10, 4, -2, "spruce_slab"), s.box(-8, 4, -2, -5, 4, -2, "spruce_slab")
    s.box(-10, 7, 6, -7, 8, 6, "orange_wool")
    for y in range(3, 20):                                              # the mill
        s.tube(7, y, y, -4, 5.2 - (y - 3) * .1, "white_terracotta" if y > 7 else "cobblestone"), s.disc(7, y, -4, 4.1 - (y - 3) * .1, "air" if y > 3 else "spruce_planks")
    s.cone(7, 20, -4, 5, 6, "spruce_planks"), s.box(7, 4, 1, 7, 5, 1, "air"), s.box(6, 17, 0, 8, 17, 2, "spruce_log[axis=z]")
    for a in range(4):
        t = a * 1.571 + .5
        for k in range(1, 12):
            x, y = 7 + k * math.cos(t), 17 + k * math.sin(t)
            s.set(x, y, 3, "spruce_fence")
            if k > 2:
                for q in (1, 2): s.set(x - q * math.sin(t), y + q * math.cos(t), 3, "white_wool" if (a + k) % 7 else "air")
    s.path([(-9, 6), (-9, 12), (0, 26)], ROAD, 1.4)
    for x, z in ((-22, -6), (-20, 10), (16, 12), (20, -4), (4, -20)): s.tree(x, z, "oak", 6, 3) if (x, z) in s.ground else None
    s.box(-20, 4, 12, -4, 4, 12, "oak_fence"), s.scatter(150, ("short_grass", "dandelion", "fern", "oxeye_daisy"))
    s.place("magnolia_windmill_hall", -8, 4, 10, 14), s.person("seven_years_caretaker", -5, 4, 8, 0)
    s.dock()
    return s


@site
def twilight_ogre():
    """The debt collectors' hall: big, rough and spiked."""
    s = Site("twilight_ogre", "Twilight Ogre's Hall", 32, 34, 35)
    s.island(28, 2, .1, 15)
    s.level(-17, -17, 17, 16, 2, ("cobblestone", "andesite", "gravel"))
    s.house(-12, -13, 12, 5, 2, 8, "purple_terracotta", "dark_oak_log", "dark_oak_planks", "blackstone_stairs", "blackstone", "s", axis="z", base="blackstone")
    for q in (-1, 1):
        s.tube(q * 13, 3, 16, 5, 3, "blackstone"), s.cone(q * 13, 17, 5, 4, 7, "purple_terracotta")
        s.line((q * 5, 20, 6), (q * 10, 29, 6), "bone_block", 1)                                                       # horns over the door
    s.ball(0, 17, 6, 4, "purple_concrete", -1, .9), s.box(-2, 17, 10, -1, 18, 10, "yellow_concrete"), s.box(1, 17, 10, 2, 18, 10, "yellow_concrete")
    for x in (-2, 0, 2): s.box(x, 14, 10, x, 15, 10, "bone_block")
    for i, x in enumerate((-9, -5, 6, 10)): s.box(x, 3, -8, x, 4, -8, "barrel"), s.box(x - 1, 3, -3, x, 3, -2, "dark_oak_slab")
    s.box(-2, 3, -11, 2, 3, -10, "dark_oak_planks"), s.box(-1, 4, -11, 1, 4, -11, "gold_block")
    for x in range(-16, 17, 4): s.box(x, 3, 15, x, 5, 15, "dark_oak_log") if abs(x) > 3 else None, s.set(x, 6, 15, "pointed_dripstone[vertical_direction=up]") if abs(x) > 3 else None
    for x, z in ((-22, 0), (22, -4), (-14, -22), (12, -22)): s.pine(x, z, 9) if (x, z) in s.ground else None
    s.path([(0, 16), (0, 28)], ROAD, 1.6)
    s.place("twilight_ogre_hall", 0, 3, 0, 11)
    s.dock()
    return s


@site
def sky_labyrinth():
    """The preliminary's labyrinth: pieces of Crocus's own streets and houses, turned every way inside a giant ring in the sky."""
    s = Site("sky_labyrinth", "The Sky Labyrinth", 36, 122, 37)
    s.island(16, 2, .08, 16)
    s.disc(0, 2, 0, 11, ("stone_bricks", "polished_andesite")), s.cyl(0, 3, 60, 0, 11, "air")
    M, R = 90, 28
    for tilt in (0, 1.05, -1.05):                                       # three gold rings round it
        for i in range(400):
            a = i * .01571
            x, y, z = (R + 3) * math.cos(a), (R + 3) * math.sin(a) * math.sin(tilt), (R + 3) * math.sin(a) * math.cos(tilt)
            s.set(x, M + y, z, "gold_block"), s.set(x * .97, M + y * .97, z * .97, "polished_blackstone")
    r = s.r
    s.disc(0, M - 1, 0, 22, "stone_bricks"), s.disc(0, M - 2, 0, 18, "deepslate_tiles"), s.disc(0, M - 3, 0, 12, "deepslate_tiles")
    seen, stack, W = {(0, 4)}, [(0, 4)], 4                              # the maze itself, 9 x 9 cells, on the main disc
    inside = lambda c: math.hypot(c[0] * W, c[1] * W) <= 19
    cells = [(i, j) for i in range(-5, 6) for j in range(-5, 6) if inside((i, j))]
    for x in range(-22, 23):
        for z in range(-22, 23):
            if math.hypot(x, z) <= 21.5: s.box(x, M, z, x, M + 3, z, r.choice(("bricks", "white_terracotta", "stone_bricks", "yellow_terracotta")))
    for i, j in cells: s.box(i * W - 1, M, j * W - 1, i * W + 1, M + 3, j * W + 1, "air")
    while stack:
        i, j = stack[-1]
        nxt = [(i + a, j + b, a, b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)) if (i + a, j + b) in cells and (i + a, j + b) not in seen]
        if not nxt: stack.pop(); continue
        p, q, a, b = r.choice(nxt)
        s.box(i * W + a * 2 - abs(b), M, j * W + b * 2 - abs(a), i * W + a * 2 + abs(b), M + 3, j * W + b * 2 + abs(a), "air")
        seen.add((p, q)), stack.append((p, q))
    for i, j in cells:
        if (i + j) % 3 == 0: s.set(i * W + 1, M, j * W + 1, "lantern")
    for i in range(16):                                                 # houses standing on their sides and heads
        a, b = r.uniform(0, 6.28), r.uniform(.35, 1.2) * (1 if i % 2 else -1)
        x, y, z = round(21 * math.cos(a) * math.cos(b)), round(M + 1 + 21 * math.sin(b)), round(21 * math.sin(a) * math.cos(b))
        c, d = r.choice(("white_terracotta", "yellow_terracotta", "orange_terracotta")), ((1, 0, 0), (0, 0, 1), (0, 1, 0), (0, -1, 0))[i % 4]
        s.box(x - 2, y - 2, z - 2, x + 2, y + 2, z + 2, "air"), [s.walls(x - 2, yy, z - 2, x + 2, yy, z + 2, c) for yy in range(y - 2, y + 3)]
        for k in range(3):
            for u in range(-2 + k, 3 - k):
                for v in range(-2, 3):
                    p = [x + d[0] * (3 + k), y + d[1] * (3 + k), z + d[2] * (3 + k)]
                    p = (p[0], p[1] + u, p[2] + v) if d[0] else (p[0] + u, p[1], p[2] + v) if d[1] else (p[0] + u, p[1] + v, p[2])
                    s.set(*p, "bricks")
        s.set(x, y, z, "sea_lantern")
    # the way up: a magic lift of water, straight from the islet to the labyrinth's door
    for y in range(3, M): s.walls(-1, y, 13, 1, y, 15, "light_blue_stained_glass"), s.set(0, y, 14, "water")
    s.box(-2, s.y0, 12, 2, 1, 16, "stone_bricks"), s.box(-2, 2, 12, 2, 2, 16, "stone_bricks"), s.set(0, 2, 14, "soul_sand")
    s.box(0, 3, 13, 0, 4, 13, "air"), s.set(0, 3, 13, "oak_sign[rotation=8]"), s.set(0, 4, 13, "oak_sign[rotation=8]")
    s.box(-1, M, 13, 1, M + 3, 18, "air"), s.box(-1, M - 1, 13, 1, M - 1, 18, "stone_bricks"), s.set(0, M - 1, 14, "water"), s.set(0, M - 2, 14, "water"), s.set(0, M - 3, 14, "water")
    s.place("sky_labyrinth", 0, M, 17, 10)
    s.dock(x=-6)
    return s


@site
def sun_village():
    """A village built for giants, everything many times too big, frozen solid; its Eternal Flame's huge bowl has gone out."""
    s = Site("sun_village", "Sun Village", 60, 58, 39)
    s.island(56, 3, .08, 17, 3, top=("snow_block", "packed_ice", "snow_block", "grass_block[snowy=true]"), under="packed_ice", rock=("stone", "packed_ice"), beach="snow_block")
    s.level(-22, -8, 22, 26, 3, ("packed_ice", "snow_block", "snow_block", "stone"))
    ICE = ("packed_ice", "blue_ice", "light_blue_stained_glass", "packed_ice")

    def giant_hut(x, z, w, hh):
        y = 3
        s.box(x - w, y, z - w, x + w, y, z + w, "spruce_planks"), s.box(x - w, y + 1, z - w, x + w, y + hh, z + w, "air"), s.box(x - w, -3, z - w, x + w, y - 1, z + w, "stone")
        for t in (0, 1): s.walls(x - w + t, y + 1, z - w + t, x + w - t, y + hh, z + w - t, ("oak_planks", "spruce_planks"))
        for qx in (-1, 1):
            for qz in (-1, 1): s.box(x + qx * w - 1, y + 1, z + qz * w - 1, x + qx * w + 1, y + hh + 1, z + qz * w + 1, "spruce_log")
        s.roof(x - w, z - w, x + w, z + w, y + hh + 1, "spruce_stairs", "spruce_planks", "z", 2, "oak_planks")
        s.box(x - 3, y + 1, z + w - 1, x + 3, y + hh - 4, z + w, "air")
        for yy in range(y + 1, y + hh + 6):                             # the ice that swallowed it
            for q in range(-w - 1, w + 2):
                for px, pz in ((x + q, z - w - 1), (x - w - 1, z + q), (x + w + 1, z + q)):
                    if s.r.random() < .6 - (yy - y) * .02 and not s.solid(px, yy, pz): s.set(px, yy, pz, ICE)
        for q in range(-w, w + 1, 2): s.box(x + q, y + hh - s.r.randint(0, 3), z + w + 1, x + q, y + hh, z + w + 1, "packed_ice")
    giant_hut(0, -28, 13, 20), giant_hut(-36, 4, 9, 16), giant_hut(36, 2, 9, 16)
    for x, z, a in ((-14, 14, .4), (15, 12, 2.6)):                      # two giants caught mid-stride
        for q in (-1, 1): s.line((x + q * 2, 4, z + q * 2), (x + q, 12, z), "brown_terracotta", 1.4)
        s.ball(x, 16, z, 4, ("orange_terracotta", "terracotta"), -1, 1.2), s.ball(x, 23, z, 2.6, "terracotta"), s.disc(x, 26, z, 3, "red_terracotta"), s.line((x + 3, 18, z), (x + 3 + 5 * math.cos(a), 21, z + 5 * math.sin(a)), "terracotta", 1.2)
        for i in range(260):
            u, v = s.r.uniform(0, 6.28), s.r.uniform(4, 28)
            p = (x + 5.4 * math.cos(u), v, z + 5.4 * math.sin(u))
            s.set(*p, ICE) if not s.solid(*(round(c) for c in p)) else None
    # the bowl of the Eternal Flame on its stepped altar
    A = (0, 40)
    for i in range(5): s.disc(A[0], 3 + i, A[1], 13 - i * 1.6, ("polished_andesite", "stone_bricks", "packed_ice"))
    s.cyl(A[0], 8, 30, A[1], 7, "air")
    for (x, z) in [(x, z) for x in range(-13, 14) for z in range(27, 54)]: s.ground.pop((x, z), None)
    for i in range(8): s.disc(A[0], 12 + i, A[1] + 1, 3 + i * .8, "polished_deepslate", 1.6 + i * .8), s.disc(A[0], 12 + i, A[1] + 1, 1.6 + i * .8, ("magma_block", "packed_ice", "packed_ice") if i == 5 else "packed_ice" if i < 5 else "air")
    s.disc(A[0], 20, A[1] + 1, 9.6, "gold_block", 8.4), s.cyl(A[0], 8, 11, A[1] + 1, 2, "polished_deepslate")
    for i in range(6): s.box(-2, 3 + i, 26 + i, 2, 3 + i, 27 + i, "stone_bricks") if i < 5 else None, s.box(-2, 4 + i, 26 + i, 2, 8 + i, 26 + i, "air")
    for i in range(26):
        a, d = s.r.uniform(0, 6.28), s.r.uniform(40, 52)
        x, z = round(d * math.cos(a)), round(d * math.sin(a))
        if (x, z) in s.ground and not (abs(x) < 16 and z > 20) and not (abs(abs(x) - 36) < 13 and abs(z - 3) < 13) and not (abs(x) < 17 and z < -12): s.pine(x, z, s.r.randint(14, 20), snow=True)
    s.place("sun_village_hall", 0, 4, -24, 12), s.place("sun_village_square", 0, 4, 8, 14), s.place("eternal_flame_altar", 0, 8, 35, 9)
    s.dock(x=-24)
    return s


@site
def councillor_house():
    """A retired councillor's quiet cottage with a garden."""
    s = Site("councillor_house", "The Councillor's House", 26, 22, 41)
    s.island(22, 2, .1, 18)
    s.level(-12, -12, 12, 10, 3, "grass_block", "dirt")
    s.house(-9, -9, 5, 2, 3, 5, "white_terracotta", "stripped_oak_log", "oak_planks", "brick_stairs", "bricks", "s")
    s.box(6, 4, -5, 6, 14, -4, "bricks"), s.set(6, 15, -5, "campfire[lit=true]")
    s.box(-7, 4, -7, -3, 5, -7, "bookshelf"), s.box(0, 4, -6, 2, 4, -6, "oak_slab"), s.set(1, 5, -6, "lantern")
    s.walls(-12, 4, -12, 12, 4, 10, "oak_fence"), s.box(-3, 4, 10, -1, 4, 10, "air")
    for x in range(-11, 12): s.set(x, 4, 8, ("poppy", "cornflower", "oxeye_daisy")) if not -4 <= x <= 0 else None
    s.box(8, 3, -8, 11, 3, 4, "farmland[moisture=7]"), s.box(8, 4, -8, 11, 4, 4, "carrots[age=7]"), s.box(9, 3, -2, 9, 3, -2, "water"), s.set(9, 4, -2, "air")
    s.path([(-2, 4), (-2, 22)], ROAD, 1.3)
    for x, z in ((-16, -4), (15, 8), (-14, 14)): s.tree(x, z, "oak", 6, 3)
    s.scatter(80, ("short_grass", "dandelion"))
    s.place("councillor_house", -2, 4, 5, 12), s.person("last_council_survivor", 1, 4, 5, 0)
    s.dock()
    return s


@site
def face_canyon():
    """A dry canyon where the first Face stands: a stone head as tall as a house, eyes shut."""
    s = Site("face_canyon", "The First Face", 44, 52, 43)
    n = s.noise(20, 19)

    def h(x, z):
        d = math.hypot(x, z) / (40 * (1 + .06 * n(x, z)))
        if d > 1.1: return None
        if d > 1: return -(d - 1) * 220
        wall = min(1, max(0, (math.hypot(x, z * .75) - 17 + 3 * n(z, x)) / 5)) if z < 22 or abs(x) > 9 else 0
        return max(2, 2 + 22 * wall * min(1, (1 - d) * 9))
    s.land(h, top=("red_sand", "coarse_dirt", "terracotta"), under="red_sandstone", rock=("terracotta", "orange_terracotta", "red_sandstone", "brown_terracotta", "terracotta"), beach="red_sand")
    for y in range(3, 41):                                              # the head
        t = (y - 3) / 37
        w = 8.5 * math.sqrt(max(.05, 1 - max(0, t - .55) ** 2 * 4.6)) * (.72 + .28 * min(1, t * 3))
        for x in range(-11, 12):
            for z in range(-11, 12):
                if (x / w) ** 2 + (z / (w * .95)) ** 2 <= 1: s.set(x, y, z - 6, ("stone", "smooth_stone", "stone", "andesite"))
    for q in (-1, 1):
        s.box(q * 2, 24, 1, q * 6, 26, 3, "air"), s.box(q * 2, 24, 1, q * 6, 24, 2, "polished_deepslate"), s.box(q * 2, 27, 1, q * 7, 28, 3, "smooth_stone")
        s.box(q * 9, 18, -8, q * 10, 28, -3, "smooth_stone")
    s.box(-1, 17, 1, 1, 26, 4, "smooth_stone"), s.box(-2, 17, 3, 2, 18, 4, "smooth_stone"), s.box(-4, 12, 1, 4, 12, 3, "polished_deepslate")
    for x in range(-6, 7, 2): s.box(x, 33, 2 - abs(x) // 3, x, 33, 2 - abs(x) // 3, "redstone_block")
    s.disc(0, 2, -6, 13, "polished_deepslate", 11), s.box(-9, 3, 6, 9, 12, 14, "air")
    s.scatter(40, "dead_bush", ("red_sand", "coarse_dirt", "terracotta"))
    s.place("first_face_canyon", 0, 3, 14, 13)
    s.dock()
    return s


@site
def cube_shadow():
    """The spot under the demons' flying cube: a dead, black islet, and the Cube itself hanging far overhead."""
    s = Site("cube_shadow", "Where the Cube's Shadow Falls", 34, 104, 45)
    s.island(26, 2, .14, 20, 2, top=("blackstone", "coarse_dirt", "gray_concrete_powder", "basalt"), under="blackstone", rock=("blackstone", "basalt"), beach="gravel")
    s.disc(0, 2, 0, 10, ("coarse_dirt", "blackstone"))
    for x, z in ((-14, -6), (12, -12), (15, 8), (-10, 14), (-18, 6), (4, -18)):
        y = s.g(x, z)
        s.box(x, y + 1, z, x, y + 6, z, "dark_oak_log"), s.line((x, y + 5, z), (x + 3, y + 8, z + 1), "dark_oak_wood"), s.line((x, y + 4, z), (x - 2, y + 7, z - 2), "dark_oak_wood")
    C, w = 82, 15
    ROCK = ("obsidian", "polished_blackstone_bricks", "blackstone", "purple_terracotta", "crying_obsidian")
    for t in (0, 1):
        for y in range(C - w, C + w + 1):
            s.walls(-w + t, y, -w + t, w - t, y, w - t, ROCK)
        s.box(-w, C - w + t, -w, w, C - w + t, w, ROCK), s.box(-w, C + w - t, -w, w, C + w - t, w, ROCK)
    for q in range(-9, 10, 6):
        for y in (C - 6, C + 5):
            for x, z in ((q, w), (q, -w), (w, q), (-w, q)): s.box(x, y, z, x, y + 3, z, "red_stained_glass")
    for qx in (-1, 1):
        for qz in (-1, 1): s.line((qx * w, C + w, qz * w), (qx * (w + 4), C + w + 6, qz * (w + 4)), "polished_blackstone", 1), s.line((qx * w, C - w, qz * w), (qx * (w - 4), C - w - 9, qz * (w - 4)), "blackstone", 2)
    s.box(-4, C - 10, w, 4, C - 2, w, "gilded_blackstone"), s.box(-3, C - 10, w, 3, C - 3, w, "polished_blackstone"), s.disc(0, C - w - 1, 0, 11, ROCK), s.disc(0, C - w - 3, 0, 7, ROCK), s.cone(0, C - w - 3, 0, .5, 1, "blackstone")
    for i in range(10): s.disc(0, C - w - 4 - i, 0, 5 - i * .5, ROCK)
    s.place("cube_shadow", 0, 3, 0, 14)
    s.dock()
    return s


@site
def tenrou_airship():
    """The dark guild's airship: a dark boat-like hull under an arched roof like a boat turned over, two long prows with
    monstrous heads, a tower at the back, and glowing glyphs under it (wiki: Grimoire Heart Airship)."""
    s = Site("tenrou_airship", "The Dark Guild's Airship", (26, 46), 62, 47)
    D = 26

    def half(z): return 9.5 * math.sqrt(max(0, 1 - (z / 40) ** 2 * (1 if z > 0 else .8)))
    for z in range(-38, 39):
        w = half(z)
        for y in range(D - 9, D + 1):
            k = w * math.sqrt(max(0, 1 - ((D - y) / 10) ** 2))
            for x in range(-math.floor(k), math.floor(k) + 1):
                edge = abs(x) > k - 1.6 or y == D - 9
                s.set(x, y, z, "dark_oak_planks" if y == D else ("polished_blackstone", "black_terracotta") if edge else "dark_oak_planks" if y < D - 5 else "air")
        for x in (-math.floor(w), math.floor(w)): s.box(x, D + 1, z, x, D + 1, z, "polished_blackstone_wall") if w > 2 else None
        if z % 5 == 0 and w > 5:
            for x in (-1, 1): s.set(x * math.floor(half(z) * .87), D - 4, z, "red_stained_glass")
        if -34 <= z <= 6:                                               # overturned-boat roof over the rear half
            for y in range(D + 8, D + 17):
                k = w * math.sqrt(max(0, 1 - ((y - D - 8) / 9) ** 2))
                for x in range(-math.ceil(k), math.ceil(k) + 1):
                    if abs(x) > k - 1.7 or y > D + 15: s.set(x, y, z, "deepslate_tiles")
            if z % 8 == 0: [s.box(q * math.floor(w - .5), D + 1, z, q * math.floor(w - .5), D + 8, z, "polished_blackstone") for q in (-1, 1)]
    for q in (-1, 1):                                                   # twin prows
        s.line((q * 9, D - 3, 14), (q * 12, D - 1, 40), ("black_terracotta", "polished_blackstone"), 2.6), s.ball(q * 12, D, 42, 3.4, "polished_blackstone")
        s.set(q * 11, D + 1, 45, "red_stained_glass"), s.set(q * 13, D + 1, 45, "red_stained_glass"), s.line((q * 12, D + 3, 41), (q * 14, D + 8, 38), "bone_block")
        for i in range(12): s.box(q * (10 + i), D + 2 + i // 2, 4 - i, q * (10 + i), D + 3 + i // 2, 12 - i, "gray_wool")
    s.tube(0, D + 14, D + 32, -26, 4, "polished_blackstone"), s.ball(0, D + 33, -26, 5.5, "deepslate_tiles", 4), s.tube(0, D + 31, D + 34, -26, 5.4, "yellow_stained_glass")
    for y, r in ((D - 14, 13), (D - 13, 8)):                            # glyph rings that hold it up
        s.disc(0, y, 0, r, "purple_stained_glass", r - 1.2), s.disc(0, y, 0, r - 3, "magenta_stained_glass", r - 3.8)
    for x in range(-6, 7, 4): s.set(x, D + 7, -14, "soul_lantern[hanging=true]"), s.box(x, D + 8, -14, x, D + 15, -14, "chain")
    # a jetty and rope ladder down to the water at the stern's side
    s.box(-13, 1, 0, -9, 1, 6, "spruce_planks"), s.box(-13, s.y0, 0, -13, 0, 0, "spruce_log"), s.box(-13, s.y0, 6, -13, 0, 6, "spruce_log")
    s.sea_ladder(-12, 7, 1)
    for y in range(2, D + 2): s.set(-10, y, 3, "ladder[facing=west]"), s.set(-9, y, 3, "dark_oak_planks") if not s.solid(-9, y, 3) or y > D else None
    s.set(-9, D + 1, 3, "air"), s.set(-9, D + 2, 3, "air"), s.set(-10, D + 1, 3, "air"), s.set(-9, D, 3, "dark_oak_planks")
    s.place("tenrou_airship", 0, D + 1, 16, 14)
    return s


# ---------------------------------------------------------------- side stories and hidden landmarks
@site
def old_guild_ruins():
    """A guild hall nobody has used for a hundred years: broken walls, a fallen sign, trees growing through."""
    s = Site("old_guild_ruins", "Old Guild Hall Ruins", 32, 26, 51)
    s.island(28, 2, .12, 22, 2)
    s.level(-16, -14, 16, 12, 3, ("cobblestone", "grass_block", "mossy_cobblestone", "coarse_dirt"))
    for y in range(4, 14):
        for x in range(-15, 16):
            for z in range(-13, 12):
                if (abs(x) == 15 or z in (-13, 11)) and s.r.random() > (y - 4) * .1 + .25 * math.sin(x * .4 + z * .3) and not (abs(x) < 3 and z == 11): s.set(x, y, z, ("mossy_stone_bricks", "cracked_stone_bricks", "stone_bricks"))
    for x in (-8, 8):
        for z in (-8, 0, 7): s.box(x, 4, z, x, 4 + s.r.randint(2, 9), z, "stripped_dark_oak_log")
    s.line((-8, 11, -8), (5, 4, 2), "dark_oak_log", 0), s.box(-3, 4, 14, 3, 5, 14, "spruce_planks")
    s.box(-6, 4, -11, 6, 4, -10, "dark_oak_slab"), s.set(0, 4, -5, "campfire[lit=false]")
    for x, z in ((4, -4), (-11, 4), (-21, 0), (21, -6), (12, -19)): s.tree(x, z, "oak", 7, 3)
    s.scatter(150, ("fern", "short_grass", "poppy"))
    s.place("old_guild_hall_ruins", 0, 4, 4, 12)
    s.dock()
    return s


@site
def lacrima_mine():
    """An abandoned lacrima mine: a timbered mouth in a hill, cart rails, crystals still glowing inside, a wrecked wagon."""
    s = Site("lacrima_mine", "Abandoned Lacrima Mine", 34, 30, 53)

    def hill(x, z): return 22 * math.exp(-((x * x + (z + 9) ** 2) / 260))
    n = s.noise(16, 7)

    def h(x, z):
        d = math.hypot(x, z) / 29
        return None if d > 1.4 else -(d - 1) * 58 - .6 if d > 1 else max(1.5, min(2.4, .6 + (1 - d) * 14) + (hill(x, z) + n(x, z)) * min(1, (1 - d) * 5))
    s.land(h, top=("grass_block", "coarse_dirt", "stone"))
    s.box(-3, 3, -20, 3, 7, 12, "air"), s.box(-3, 2, -20, 3, 2, 14, ("gravel", "coarse_dirt")), s.ball(0, 5, -14, 8, "air"), s.box(-9, -4, -23, 9, 2, -5, "stone"), s.box(-8, 2, -22, 8, 2, -6, ("gravel", "stone"))
    s.ball(0, 6, -14, 9.2, ("stone", "deepslate"), 8)
    for z in range(4, 30):                                              # the open cutting that leads in from the jetty
        for x in range(-5, 6):
            if (x, z) in s.ground and (s.g(x, z) >= 3 or abs(x) < 4 and z < 15):
                s.box(x, 3, z, x, 28, z, "air"), s.set(x, 2, z, ("gravel", "coarse_dirt")), s.ground.update({(x, z): 2})
    for x in (-6, 6): [s.box(x, 3, z, x, max(4, min(8, s.g(x, z) + 1)), z, ("cobblestone", "mossy_cobblestone")) for z in range(4, 18)]
    s.box(-5, 3, 3, 5, 9, 3, "stripped_oak_log"), s.box(-5, 10, 3, 5, 10, 3, "dark_oak_planks"), s.set(-3, 5, 4, "wall_torch[facing=south]"), s.set(3, 5, 4, "wall_torch[facing=south]")
    s.box(-2, 3, -10, 2, 6, 6, "air")
    for z in range(-6, 7, 4): [s.box(q * 3, 3, z, q * 3, 6, z, "oak_log") for q in (-1, 1)], s.box(-3, 7, z, 3, 7, z, "oak_log[axis=x]"), s.set(0, 6, z, "lantern[hanging=true]") if z % 8 else None
    for z in range(-16, 15): s.set(0, 3, z, "rail[shape=north_south]")
    for i in range(12):
        a = i * .52
        p = (7 * math.cos(a), 3 + i % 4, -14 + 7 * math.sin(a))
        s.line(p, (p[0] * .75, p[1] + 3, -14 + (p[2] + 14) * .75), ("amethyst_block", "light_blue_stained_glass", "sea_lantern"), 0) if p[2] < -9 else None
    s.level(9, 11, 15, 18, 2, "coarse_dirt")
    s.box(9, 3, 12, 13, 3, 14, "spruce_slab"), s.box(9, 4, 12, 11, 4, 12, "white_wool"), s.set(13, 3, 15, "spruce_trapdoor[open=true]"), s.set(10, 3, 16, "barrel"), s.set(12, 3, 17, "barrel")
    for p, q in ((14, 12), (-14, 12), (-16, 6), (19, 4)): s.tree(p, q, "oak", 5, 2) if (p, q) in s.ground and s.g(p, q) < 6 and p != 14 else None
    s.scatter(80, ("short_grass", "dead_bush", "fern"))
    s.place("abandoned_lacrima_mine", 0, 3, -12, 10), s.person("caravan_ghost", 7, s.g(7, 15) + 1, 15, 60)
    s.dock()
    return s


@site
def dragon_grave():
    """A dragon's bones, half buried on a bare hill."""
    s = Site("dragon_grave", "The Dragon Grave", 42, 30, 55)
    s.island(38, 3, .1, 24, 3, top=("grass_block", "coarse_dirt", "gravel", "podzol"))
    B = ("bone_block", "bone_block", "calcite")
    path = [(-26 + t * 52, 4 + 3 * math.sin(t * 3.1), 9 * math.sin(t * 5)) for t in [i / 40 for i in range(41)]]
    for a, b in zip(path, path[1:]): s.line(a, b, B, 1.2)
    for i in range(12, 32, 3):                                          # ribs
        x, y, z = path[i]
        r = 9 - abs(i - 21) * .4
        for q in (-1, 1):
            for k in range(20):
                t = k / 19 * 2.6
                s.ball(round(x), round(y + r * math.sin(t) * 1.25), round(z + q * r * (1 - math.cos(t)) * .62), .9, B)
    x, y, z = path[-1]
    s.ball(round(x) + 4, 7, round(z), 4.6, B, -1, .8), s.box(round(x) + 6, 4, round(z) - 2, round(x) + 12, 7, round(z) + 2, "bone_block"), s.box(round(x) + 6, 5, round(z) - 1, round(x) + 12, 5, round(z) + 1, "air")
    for q in (-1, 1): s.box(round(x) + 6, 8, round(z) + q * 2, round(x) + 7, 9, round(z) + q * 2, "black_concrete"), s.line((x + 2, 10, z + q * 3), (x - 5, 16, z + q * 7), "bone_block", .7)
    for q in (-1, 1):
        s.line((-4, 8, q * 4), (-14, 20, q * 22), B, .9)
        for k in range(3): s.line((-14, 20, q * 22), (4 + k * -12, 4, q * (30 - k * 4)), "bone_block")
    for i in range(7): s.box(-20 + i * 7, 4, 26 - i % 3, -20 + i * 7, 6 + i % 2, 26 - i % 3, "stone_brick_wall") if (-20 + i * 7, 26) in s.ground else None
    s.scatter(120, ("dead_bush", "short_grass", "fern"), ("grass_block", "podzol", "coarse_dirt"))
    X, Z = 8, 18
    s.place("dragon_grave", X, s.g(X, Z) + 1, Z, 14), s.person("dragon_grave_watcher", -16, s.g(-16, 20) + 1, 20, 180)
    for a, b in ((X, Z), (-16, 20)): s.box(a, s.g(a, b) + 1, b, a, s.g(a, b) + 2, b, "air")
    s.dock()
    return s


@site
def rune_tower():
    """A rune mage's tower that fell over and lies broken across a reed swamp, runes still lit. A hag lives in a hut on stilts."""
    s = Site("rune_tower", "The Fallen Rune Tower", 40, 28, 57)
    s.island(36, 2, .16, 26, top=("grass_block", "mud", "mud", "podzol"), under="mud", beach="mud")
    s.tube(-18, 2, 12, 0, 6, STONE, 1.6), s.cyl(-18, 3, 12, 0, 4.4, "air"), s.disc(-18, 2, 0, 5, "stone_bricks")
    for i in range(30): s.set(-18 + s.r.randint(-6, 6), s.r.randint(9, 12), s.r.randint(-6, 6), "air")
    for x in range(-10, 23):                                            # the fallen length
        for dy in range(-6, 7):
            for dz in range(-6, 7):
                d = math.hypot(dy, dz)
                if 4.4 < d <= 6 and not (dy > 2 and s.r.random() < .25): s.set(x, 7 + dy, dz, STONE)
                elif d <= 4.4: s.set(x, 7 + dy, dz, "air" if dy > -4 else "stone_bricks")
        if x % 6 == 0:
            for a in range(10): s.set(x, 7 + 5.6 * math.sin(a * .628), 5.6 * math.cos(a * .628), "sea_lantern" if a % 2 else "purple_concrete")
    for i in range(12): s.disc(23 + i, 7, 0, 0, "deepslate_tiles"), [s.set(23 + i, 7 + dy, dz, "deepslate_tiles") for dy in range(-7, 8) for dz in range(-7, 8) if math.hypot(dy, dz) <= 7 - i * .6 and 7 + dy > 0]
    s.box(-13, 3, -2, -9, 6, 2, "air"), s.box(-14, 2, -2, -9, 2, 2, "stone_bricks"), s.box(-10, 3, -2, -10, 3, 2, "stone_brick_slab"), s.box(-24, 3, -1, -22, 5, 1, "air")
    hx, hz = 6, 22
    for x in (hx - 3, hx + 3):
        for z in (hz - 3, hz + 3): s.box(x, -4, z, x, 9, z, "spruce_log")
    s.box(hx - 3, 5, hz - 3, hx + 3, 5, hz + 3, "spruce_planks"), s.box(hx - 3, 6, hz - 3, hx + 3, 8, hz + 3, "air"), s.walls(hx - 2, 6, hz - 2, hx + 2, 8, hz + 2, "mud_bricks"), s.box(hx - 1, 6, hz - 1, hx + 1, 8, hz + 1, "air"), s.box(hx, 6, hz - 2, hx, 7, hz - 2, "air"), s.cone(hx, 9, hz, 5.5, 6, "spruce_planks")
    for i in range(4): s.set(hx, 2 + i, hz - 7 + i, "spruce_stairs[facing=south]"), s.box(hx, 3 + i, hz - 7 + i, hx, 6 + i, hz - 7 + i, "air")
    for i in range(24):
        a, d = s.r.uniform(0, 6.28), s.r.uniform(14, 33)
        x, z = round(d * math.cos(a)), round(d * math.sin(a))
        if (x, z) in s.ground and abs(z) > 9 and math.hypot(x - hx, z - hz) > 9: s.tree(x, z, "mangrove", 6, 3) if i % 3 == 0 else None
    s.scatter(220, ("fern", "short_grass", "brown_mushroom", "blue_orchid"), ("grass_block", "mud", "podzol"))
    s.place("fallen_rune_tower", 2, 4, 0, 11), s.person("swamp_hag_of_the_reeds", hx, 6, hz, 180)
    s.dock()
    return s


@site
def exceed_lookout():
    """A cat-eared lookout post on a tall rock needle, only easy to reach with wings; a ladder hides at the back."""
    s = Site("exceed_lookout", "The Exceed Lookout", 26, 60, 59)
    s.island(18, 2, .14, 27)
    n = s.noise(12, 2)
    for y in range(s.y0, 40): s.disc(n(y, 0) * 1.5, y, -2 + n(0, y) * 1.5, 7 - 3 * math.sin(min(1, max(0, y) / 40) * 3.1) + (y > 34) * (y - 34) * .7, ("stone", "andesite", "stone", "mossy_cobblestone"))
    s.disc(0, 40, -2, 9, "grass_block"), s.tube(0, 41, 47, -2, 5, "white_terracotta"), s.cyl(0, 41, 47, -2, 4, "air"), s.disc(0, 40, -2, 4, "birch_planks")
    s.ball(0, 48, -2, 5.6, "orange_terracotta", 4.4, .8), s.cyl(0, 41, 47, -2, 4, "air")
    for q in (-1, 1): s.cone(q * 4, 50, -2, 2, 5, "orange_terracotta"), s.set(q * 4, 50, 0, "pink_terracotta"), s.disc(q * 2, 45, 3, .5, "lime_stained_glass")
    s.box(0, 41, 2, 0, 42, 3, "air"), s.set(0, 43, 3, "pink_terracotta")
    for y in range(3, 42): s.set(0, y, -12, "ladder[facing=north]"), s.box(0, y, -11, 0, y, -8, "stone") if y < 40 else None
    s.box(-1, 40, -11, 1, 40, -8, "stone"), s.box(0, 41, -11, 0, 43, -7, "air"), s.set(0, 41, -12, "air"), s.box(-1, 2, -14, 1, 2, -12, "stone"), s.box(-1, 3, -14, 1, 5, -13, "air")
    s.box(6, 41, -3, 8, 41, -3, "birch_fence"), s.set(7, 41, 1, "lantern"), s.scatter(50, ("short_grass", "poppy", "dandelion"))
    s.person("lost_exceed_scout", 11, s.g(11, 7) + 1, 7, 0), s.box(11, s.g(11, 7) + 1, 7, 11, s.g(11, 7) + 3, 7, "air")
    s.place("exceed_lookout", 0, 41, 5, 8), s.box(0, 41, 4, 0, 43, 6, "air")
    s.dock()
    return s


@site
def dark_guild_hideout():
    """A smugglers' den in a gorge: a black hall behind a spiked wall, stolen lacrima stacked outside."""
    s = Site("dark_guild_hideout", "The Smugglers' Hideout", 34, 30, 61)
    n = s.noise(18, 4)

    def h(x, z):
        d = math.hypot(x, z) / 30
        if d > 1.35: return None
        if d > 1: return -(d - 1) * 66 - .6
        wall = max(0, min(1, (math.hypot(x, z + 2) - 16 + 2 * n(x, z)) / 5)) if z < 12 or abs(x) > 8 else 0
        return max(2, 2 + 15 * wall * min(1, (1 - d) * 6))
    s.land(h, top=("podzol", "coarse_dirt", "stone"), rock=("stone", "deepslate", "tuff"))
    s.house(-10, -15, 10, -3, 2, 7, "deepslate_bricks", "dark_oak_log", "dark_oak_planks", "blackstone_stairs", "blackstone", "s", light="soul_lantern", base="blackstone")
    for x in range(-15, 16): s.box(x, 3, 13, x, 6 + x % 2, 13, "stripped_dark_oak_log") if abs(x) > 1 else None
    for q in (-2, 2): s.box(q, 3, 13, q, 9, 13, "dark_oak_log"), s.set(q, 10, 13, "soul_lantern")
    s.box(-2, 9, 13, 2, 9, 13, "dark_oak_log"), s.box(-1, 8, 13, 1, 8, 13, "red_wool")
    for x, z in ((-12, 4), (-11, 6), (12, 3), (11, 7)): s.box(x, 3, z, x + 1, 4, z + 1, "barrel"), s.set(x, 5, z, "amethyst_cluster[facing=up]")
    s.box(-4, 3, 8, -2, 3, 9, "amethyst_block"), s.set(5, 3, 6, "campfire[lit=true]")
    s.place("dark_guild_hideout", 0, 3, 4, 12)
    s.dock()
    return s


@site
def moonlit_shrine():
    """A shrine half sunk in a round pool, white stone and moon arches; its priestess waits in the flooded crypt's doorway."""
    s = Site("moonlit_shrine", "The Moonlit Shrine", 34, 30, 63)
    s.island(30, 3, .08, 29)
    s.disc(0, 3, 0, 18, ("calcite", "smooth_quartz", "calcite"), 14), s.cyl(0, 4, 28, 0, 18, "air"), s.cyl(0, 0, 2, 0, 14, "prismarine"), s.cyl(0, 2, 3, 0, 14, "water")
    s.disc(0, 3, 0, 6, "smooth_quartz"), s.cyl(0, 0, 2, 0, 6, "calcite"), s.box(-1, 3, 6, 1, 3, 15, "smooth_quartz"), s.box(-1, 0, 6, 1, 2, 15, "calcite")
    for i in range(140):                                                # crescent arch
        a = i / 140 * 4.6 - .73
        s.ball(round(11 * math.cos(a)), 15 + round(11 * math.sin(a)), -4, 1 + .9 * math.sin((i / 140) * 3.14), "smooth_quartz")
    s.ball(0, 15, -4, 2, "sea_lantern")
    s.box(-1, 3, -5, 1, 4, -3, "quartz_block"), s.set(0, 5, -4, "amethyst_cluster[facing=up]")
    for i in range(8):
        a = i * .785 + .39
        x, z = round(16 * math.cos(a)), round(16 * math.sin(a))
        hh = 9 if i % 3 else 4
        s.box(x, 4, z, x, 4 + hh, z, "quartz_pillar"), s.set(x, 5 + hh, z, "sea_lantern") if hh > 5 else None
    s.box(-3, 3, -22, 3, 8, -17, "calcite"), s.box(-1, 4, -21, 1, 6, -16, "air"), s.box(-3, 9, -22, 3, 9, -17, "smooth_quartz_slab"), s.set(0, 6, -20, "soul_lantern[hanging=true]"), s.box(-1, 3, -21, 1, 3, -16, "smooth_quartz")
    for x, z in ((-23, 6), (22, -8), (-18, -16), (20, 14)): s.tree(x, z, "cherry", 6, 3)
    s.scatter(120, ("white_tulip", "azure_bluet", "short_grass", "lily_of_the_valley"))
    s.place("moonlit_shrine", 0, 4, 3, 10), s.person("sunken_shrine_priestess", 0, 4, -18, 0)
    s.dock()
    return s


@site
def wizards_crater():
    """A round crater of glassed rock left by a duel, crystals along the rim."""
    s = Site("wizards_crater", "The Wizards' Crater", 36, 22, 65)
    n = s.noise(14, 6)

    def h(x, z):
        d = math.hypot(x, z)
        if d > 45: return None
        if d > 32: return -(d - 32) * 2 - .6
        return max(1.5, 3 + 8 * math.exp(-((d - 21) / 5) ** 2) + n(x, z) - (1 if d < 14 else 0))
    s.land(h, top=("coarse_dirt", "stone", "gravel", "tuff"), rock=("stone", "tuff"))
    s.disc(0, 2, 0, 13, ("black_stained_glass", "obsidian", "tuff", "smooth_basalt")), s.cyl(0, 3, 14, 0, 13, "air"), s.cyl(0, 0, 1, 0, 14, "stone")
    for i in range(10):
        a = i * .628
        s.line((19 * math.cos(a), 9, 19 * math.sin(a)), (23 * math.cos(a), 14 + i % 3 * 2, 23 * math.sin(a)), ("amethyst_block", "purple_stained_glass", "light_blue_stained_glass"), 1)
    for i in range(12):                                                 # a gap to walk in by
        s.box(-2, 3, 12 + i * 2, 2, 12, 13 + i * 2, "air"), s.box(-2, 2, 12 + i * 2, 2, 2, 13 + i * 2, ("gravel", "coarse_dirt"))
    s.scatter(40, "dead_bush", ("coarse_dirt",))
    s.place("wizards_crater", 0, 3, 0, 12)
    s.dock()
    return s


@site
def east_bridge():
    """Magnolia's east bridge: a stone canal-town bridge from the shore outside the East Gate to a small landing."""
    s = Site("east_bridge", "Magnolia's East Bridge", (38, 9), 14, 67)
    for x in range(-38, 39):
        y = 2 + round(4 * math.cos(x / 38 * 1.5708) ** 1.0) if abs(x) < 38 else 2
        a = abs((x + 38) % 19 - 8)
        for z in range(-4, 5):
            for yy in range(s.y0 if a > 6 else y - 2 - (a > 3), y): s.set(x, yy, z, STONE)
            s.set(x, y, z, ("polished_andesite", "stone_bricks", "stone_bricks") if abs(z) < 4 else "stone_bricks")
            for yy in range(y + 1, y + 6): s.set(x, yy, z, "air")
        for z in (-4, 4): s.set(x, y + 1, z, "stone_brick_wall" if x % 8 else "chiseled_stone_bricks"), s.set(x, y + 2, z, "lantern") if x % 8 == 0 else None
        s.ground[x, 0] = y
    for z in (-5, 5): s.box(-24, s.g(-24, 0) + 1, z // 5 * 4, -24, s.g(-24, 0) + 2, z // 5 * 4, "air"), s.sea_ladder(-24, z, s.g(-24, 0), z // 5)
    s.place("magnolia_east_bridge", 0, s.g(0, 0) + 1, 0, 12)
    return s


def build(name, draw_it, out):
    s = SITES[name]()
    row = s.save(out)
    if draw_it:
        from preview import draw
        draw(s, ROOT / f"build/quest-sites/{name}.png")
    return name, row, s.check()


def main():
    """No names: rebuild every site. Names: rebuild those and draw them. --draw: rebuild and draw all."""
    names = [a for a in sys.argv[1:] if a != "--draw"]
    want = names or list(SITES)
    out = DATA / "quest_sites"
    out.mkdir(parents=True, exist_ok=True)
    index_file = DATA / "quest_world/sites.json"
    index_file.parent.mkdir(parents=True, exist_ok=True)
    index = json.loads(index_file.read_text()) if index_file.exists() and names else {}
    bad = []
    with multiprocessing.Pool() as pool:
        for name, row, wrong in pool.starmap(build, [(n, bool(sys.argv[1:]), out) for n in want], 1):
            index[name], bad = row, bad + wrong
            print(f"{name:20s} {row['blocks']:7d} blocks {row['size']} {(out / (name + '.nbt')).stat().st_size // 1024} KB")
    index = {k: index[k] for k in SITES if k in index}
    index_file.write_text("{\n" + ",\n".join(f"  {json.dumps(k)}: {json.dumps(v)}" for k, v in index.items()) + "\n}\n")
    for b in bad: print("BAD SPOT", b)
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
