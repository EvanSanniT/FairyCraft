"""Writes the Royal City into data/arcaneguilds/edolas/royal_city.json (step E2.1).

Original design (docs/terraforming/edolas/ROYAL_CITY.md): a walled "lacrima city" of pale stone with Royal blue, patina and
brass roofs. The building kit (walls with depth, roofs, rooms, furniture) is city_kit.py; this file is the plan of the
city, district by district. The mod places the result after the groundwork (RoyalCity).

Coordinates are local: x and z from the north-west inner corner of the walls (0..191), y from street level (0 is the
first block above the paving).

Things that must stay put, because other systems or the tests use them: the spots, the arenas (plaza, forecourt, hangar
floor), the avenues (x and z 92..99, y 1..3), the palace stairs, the tiers' roofs the Spire Climb lands on, and the
climb's airspace (clear_course() takes away any decoration that gets in its way).

Run from the repo root:  python3 tools/art/edolas/make_royal_city.py
Then run RoyalCityRulesTest and SpireClimbTest.
"""
import json
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from city_kit import *                                               # noqa: E402,F403
import city_kit as kit                                               # noqa: E402

PATH = "common/src/main/resources/data/arcaneguilds/edolas/royal_city.json"
VERSION = 7          # raise to re-place the city on live servers
N = 192


def base(x, y, z):
    """What RoyalCity's groundwork leaves at a cell (None for air)."""
    if not (-8 <= x < N + 8 and -8 <= z < N + 8):
        return None
    inside = 0 <= x < N and 0 <= z < N
    if y < -1:
        return "stone"
    dx, dz = x - 96, z - 96
    gate = z >= N - 2 and -6 <= dx < 6
    tower = z >= N - 2 and not gate and -10 <= dx < 10
    wall = inside and not gate and (x <= 1 or z <= 1 or x >= N - 2 or z >= N - 2)
    if y == -1:
        if not inside:
            return "stone_bricks"
        if wall:
            return "chiseled_stone_bricks"
        if dx * dx + dz * dz <= 18 * 18:
            return "calcite"
        if x in (95, 96) or z in (95, 96):
            return "sea_lantern"
        return "polished_andesite" if gate or abs(dx + .5) <= 4 or abs(dz + .5) <= 4 else "smooth_stone"
    h = 14 if tower else 8 if wall else 0
    return None if y >= h else ("waxed_cut_copper" if tower else "blue_terracotta") if y == h - 1 else "calcite"


LGLASS, PANE = "light_blue_stained_glass", "light_blue_stained_glass_pane"
LIME = Style("~lime", "~lime", "quartz_pillar", "quartz", ROYAL, "spruce", verge=BRASS)
TIMBER = Style("~stone", "white_terracotta", "stripped_dark_oak_log", "dark_oak", ROYAL, "dark_oak", beam="stripped_dark_oak_log")
TIMBER2 = Style("~brick", "calcite", "stripped_spruce_log", "spruce", PATINA, "spruce", beam="stripped_spruce_log", plinth="polished_andesite")
SAND = Style("~sand", "~sand", "cut_sandstone", "smooth_sandstone", TEAL, "spruce", plinth="sandstone")
BRICKY = Style("~brick", "~brick", "polished_andesite", "polished_andesite", TEAL, "dark_oak", plinth="polished_andesite")
GRAND = Style("~quartz", "~lime", "quartz_pillar", "quartz", ROYAL, "dark_oak", verge=BRASS, plinth="polished_andesite")
SLATE = Style("~slate", "~slate", "polished_basalt[axis=y]", "polished_blackstone", "deepslate_tile", "dark_oak", plinth="polished_blackstone")
ARMY = Style("~stone", "~stone", "polished_andesite", "stone_brick", ROYAL, "spruce", verge=BRASS)
WORKS = Style("polished_andesite", "~stone", "waxed_copper_block", BRASS, TEAL, "dark_oak", plinth="polished_andesite", verge=BRASS)
core = set()                                                         # the tiers and spire the climb lands on: never cleared


def solid(x0, y0, z0, x1, y1, z1, block, hollow=True):
    """A tier of the palace: sides and top, kept for the climb."""
    if hollow:
        ringwall(x0, y0, z0, x1, y1, z1, block); fill(x0, y1, z0, x1, y1, z1, block)
    else:
        fill(x0, y0, z0, x1, y1, z1, block)
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            for z in range(z0, z1 + 1):
                if not hollow or y == y1 or x in (x0, x1) or z in (z0, z1):
                    core.add((x, y, z))


# ================= Streets =================
def streets():
    for t in range(4, N - 3):                                          # both avenues: a kerb, brass-edged conduits, inlaid panels
        for p in (91, 100):
            for a, b in ((p, t), (t, p)):
                if base(a, -1, b) not in ("calcite", "sea_lantern"):
                    put(a, -1, b, "polished_diorite")
        for p in (94, 97):
            for a, b in ((p, t), (t, p)):
                if base(a, -1, b) == "polished_andesite":
                    put(a, -1, b, "waxed_cut_copper")
        if t % 8 == 4:
            for p in (92, 93, 98, 99):
                for a, b in ((p, t), (t, p)):
                    if base(a, -1, b) == "polished_andesite":
                        put(a, -1, b, "chiseled_stone_bricks")
    for x in range(2, N - 2):                                          # the open paving is worn stone, not one flat sheet
        for z in range(2, N - 2):
            if base(x, -1, z) == "smooth_stone" and grid.get((x, -1, z)) is None:
                n = noise(x // 2, 0, z // 2, 9)
                put(x, -1, z, "smooth_stone" if n < 62 else "polished_andesite" if n < 80 else "stone_bricks" if n < 94 else "andesite")


def avenue_furniture():
    """Lamps, benches, planters and trees along the avenues, and brass arches over them."""
    for t in range(8, 184, 16):
        for p in (89, 102):
            if 74 <= t <= 118:
                continue
            if t > 50:
                lamp(p, t, 5, "x")
            lamp(t, p, 5, "z")
    for t in list(range(54, 72, 8)) + list(range(122, 172, 8)):
        for p, d in ((88, "west"), (103, "east")):
            if (t // 8) % 2:
                planter(p, t, p, t + 2); tree(p, t + 1, 1, 4, 2.2, "cherry_log", "cherry_leaves")
            elif not (p == 103 and 156 <= t <= 172):
                bench(p, t, d)
    for t in (16, 32, 48, 64, 128, 144, 160, 176):
        for p, d in ((88, "north"), (103, "south")):
            if any(get(x, 0, z) not in (None, "air") for x in range(t - 2, t + 3) for z in range(p - 1, p + 2)):
                continue
            if t % 32:
                planter(t - 1, p, t + 1, p)
            else:
                bench(t, p, d)
    for z in (62, 124, 156):                                          # arches: slim masts, a brass span, hanging lights
        arch(90, 101, z, "z")
    for x in (62, 130, 160):
        arch(90, 101, x, "x")


def arch(a, b, t, along):
    def p(s, y, block):
        put(*((s, y, t) if along == "z" else (t, y, s)), block)
    ax = "x" if along == "z" else "z"
    lo, hi = ("west", "east") if along == "z" else ("north", "south")
    for s in (a, b):
        p(s, 0, "chiseled_quartz_block")
        for y in range(1, 6):
            p(s, y, "quartz_pillar")
        p(s, 6, "gold_block")
    p(a + 1, 6, f"quartz_stairs[facing={lo},half=top]"); p(b - 1, 6, f"quartz_stairs[facing={hi},half=top]")
    for s in range(a, b + 1):
        p(s, 7, "waxed_cut_copper" if s in (a, b) or s % 3 else "sea_lantern")
        p(s, 8, "waxed_cut_copper_slab[type=bottom]")
    for s in (a + 3, (a + b) // 2, (a + b + 1) // 2, b - 3):
        p(s, 6, f"chain[axis=y]"); p(s, 5, "lantern[hanging=true]")
    p(a, 8, "end_rod[facing=up]"); p(b, 8, "end_rod[facing=up]")


# ================= The city walls and the gate =================
def city_walls():
    for f in (Face("n", 0, 0, N - 1, N - 1), Face("s", 0, 0, N - 1, N - 1), Face("w", 0, 0, N - 1, N - 1), Face("e", 0, 0, N - 1, N - 1)):
        for t in range(0, N):
            if f.side == "s" and 85 <= t <= 106:
                continue
            for d in (0, -1):                                          # dressed stone: a dark foot, pale courses, a blue band
                for y in range(0, 7):
                    f.put(t, d, y, "~stone" if y < 2 else "~lime")
                f.put(t, d, 7, "blue_concrete" if d == 0 else "polished_andesite")
            f.put(t, 1, 0, "stone_brick_stairs[facing=@I]")
            f.put(t, 1, 6, "quartz_stairs[facing=@I,half=top]")          # corbels carrying the parapet
            f.put(t, 1, 7, "~lime")
            if t % 4 != 3:
                f.put(t, 1, 8, "~lime"); f.put(t, 1, 9, "waxed_cut_copper_slab[type=bottom]")
            else:
                f.put(t, 1, 8, "quartz_slab[type=bottom]")
            if t % 8 == 0:                                             # buttresses, inside and out
                for y in range(0, 5):
                    f.put(t, 1, y, "quartz_pillar")
                f.put(t, 2, 0, "stone_brick_stairs[facing=@I]"); f.put(t, 1, 5, "chiseled_quartz_block")
                f.put(t, 2, 1, "stone_brick_wall")
                if 6 < t < N - 6 and not 90 <= t <= 101:
                    for y in range(0, 5):
                        f.put(t, -2, y, "polished_andesite")
                    f.put(t, -2, 5, "stone_brick_stairs[facing=@O]")
            elif t % 8 == 4 and 6 < t < N - 6 and not 90 <= t <= 101:                         # blind arches and lights on the inner face
                f.put(t, 1, 3, PANE) if False else None
                f.put(t, -2, 4, "lantern[hanging=true]"); f.put(t, -2, 5, "quartz_slab[type=top]")
            if t % 2 == 0 and 6 < t < N - 6:
                f.put(t, -1, 8, "stone_brick_wall")
    for cx, cz in ((1, 1), (N - 2, 1), (1, N - 2), (N - 2, N - 2)):
        round_tower(cx, cz, 4.6, 14)
    for t in (48, 144):
        for cx, cz in ((t, 0), (0, t), (N - 1, t)):
            round_tower(cx, cz, 3.6, 12)
        round_tower(t, N - 1, 3.6, 12)


def round_tower(cx, cz, r, h):
    R = int(r)
    disc(cx, cz, r, 0, h, "~lime", r - 1.2)
    disc(cx, cz, r, 0, 1, "~stone", r - 1.2)
    disc(cx, cz, r + .9, 0, 0, "polished_andesite", r)
    disc(cx, cz, r, 7, 7, "blue_concrete", r - 1.2)
    disc(cx, cz, r - 1.2, h - 4, h - 4, "spruce_planks")
    for s, d in (("north", (0, -1)), ("south", (0, 1)), ("west", (-1, 0)), ("east", (1, 0))):
        for y in (3, 4, h - 2, h - 1):
            put(cx + d[0] * R, y, cz + d[1] * R, PANE)
        put(cx + d[0] * R, 2, cz + d[1] * R, "chiseled_quartz_block")
    disc(cx, cz, r + .9, h, h, "waxed_cut_copper", r - 1.2)
    disc(cx, cz, r - 1.2, h, h, "spruce_planks")
    put(cx, h - 1, cz, "lantern[hanging=true]"); put(cx, h - 5, cz, "lantern[hanging=true]")
    cone(cx, cz, r + .9, h + 1, ROYAL)


def gate():
    """The main gate: two drum towers, a deep arch with a raised portcullis, a gallery and the city's colours."""
    for x0, x1 in ((84, 89), (102, 107)):
        fill(x0, 0, N - 4, x1, 17, N + 1, "~lime"); fill(x0, 0, N - 4, x1, 1, N + 1, "~stone")
        air(x0 + 1, 0, N - 3, x1 - 1, 4, N); fill(x0 + 1, 5, N - 3, x1 - 1, 5, N, "spruce_planks")
        air(x0 + 1, 6, N - 3, x1 - 1, 11, N); fill(x0 + 1, 12, N - 3, x1 - 1, 12, N, "spruce_planks"); air(x0 + 1, 13, N - 3, x1 - 1, 16, N)
        for f in faces(x0, N - 4, x1, N + 1):
            for t in (f.a, f.b):
                f.run(t, t, 0, 2, 17, "quartz_pillar")
            f.run(f.a - 1, f.b + 1, 1, 0, 0, "stone_brick_stairs[facing=@I]")
            f.run(f.a, f.b, 0, 11, 11, "blue_concrete"); f.run(f.a, f.b, 0, 12, 12, "gold_block")
            f.run(f.a - 1, f.b + 1, 1, 17, 17, "quartz_stairs[facing=@I,half=top]")
            for t in (f.a + 2, f.a + 3):
                f.run(t, t, 0, 7, 9, PANE); f.run(t, t, 0, 14, 15, PANE)
                f.put(t, 1, 6, "quartz_slab[type=top]"); f.put(t, 1, 10, "quartz_stairs[facing=@I,half=top]")
        hip(x0, N - 4, x1, N + 1, 18, ROYAL, steep=2)
        air(x0 + 2, 0, N - 4, x0 + 3, 2, N - 4)                         # the guardroom's door, on the city side
        r = Room(x0 + 1, N - 3, x1 - 1, N, 0, 5, "n")
        r.keep(x0 + 1, N - 3, x1 - 1, N - 3)
        r.line([(1, [(0, 0, y, "ladder[facing=@A]") for y in range(6)])], ["west"])
        put(x0 + 1, 5, N, "ladder[facing=east]") if get(x0 + 1, 0, N) else None
        r.line([DESK, CRATES, TAPESTRY], ["south", "east"]); r.floor("polished_andesite"); r.hang(x0 + 3, N - 1, 4)
        r = Room(x0 + 1, N - 3, x1 - 1, N, 6, 6, "n"); r.line([BED["blue"], CRATES]); r.floor("spruce_planks"); r.hang(x0 + 3, N - 2, 11)
        put(x0 + 2, 13, N - 2, "lantern")
    for z in range(N - 4, N + 2):                                       # the arch between them
        for x in range(90, 102):
            h = 7 + (1 if x in (91, 100) else 2 if 92 <= x <= 99 else 0) + (1 if 94 <= x <= 97 else 0)
            for y in range(h, 14):
                put(x, y, z, "~lime" if y < 12 else "blue_concrete" if y == 12 else "waxed_cut_copper")
            put(x, h, z, "smooth_quartz")
        put(90, 0, z, "chiseled_quartz_block"); put(101, 0, z, "chiseled_quartz_block")
        for y in range(1, 7):
            put(90, y, z, "quartz_pillar"); put(101, y, z, "quartz_pillar")
    for x in range(91, 101):                                            # the portcullis, hauled up
        for y in range(6, 10):
            soft(x, y, N - 2, "iron_bars")
    for x in range(90, 102):
        for z, d in ((N - 5, "south"), (N + 2, "north")):
            put(x, 13, z, f"quartz_stairs[facing={d},half=top]")
        for z in (N - 5, N + 2):
            put(x, 14, z, "~lime" if x % 3 else "quartz_slab[type=bottom]")
            if x % 3:
                put(x, 15, z, "waxed_cut_copper_slab[type=bottom]")
    for x in (93, 98):
        put(x, 5 + 4, N, "chain[axis=y]"); put(x, 8, N, "chain[axis=y]"); put(x, 7, N, "lantern[hanging=true]")
    for z, d in ((N + 2, "south"), (N - 5, "north")):                    # a lacrima crest over the arch
        for x, y, b in ((95, 11, "sea_lantern"), (96, 11, "sea_lantern"), (94, 11, "gold_block"), (97, 11, "gold_block"), (95, 12, "gold_block"),
                        (96, 12, "gold_block"), (95, 10, "gold_block"), (96, 10, "gold_block")):
            put(x, y, z, b)
        for x in (86, 87, 104, 105):
            put(x, 10, z, f"blue_wall_banner[facing={d}]")
    for x in (80, 111):                                                 # the square inside
        planter(x - 1, N - 10, x + 1, N - 8); tree(x, N - 9, 1, 5, 2.8, "cherry_log", "cherry_leaves")
    for x in (76, 115):
        lamp(x, N - 9, 5)


# ================= The palace =================
def balustrade(x0, z0, x1, z1, y, skip=lambda x, z: False):
    for f in faces(x0, z0, x1, z1):
        for t in range(f.a, f.b + 1):
            x, z = f.at(t, 0)
            if skip(x, z):
                continue
            if (t - f.a) % 6 == 0:
                put(x, y, z, "chiseled_quartz_block"); put(x, y + 1, z, "quartz_slab[type=bottom]")
            else:
                put(x, y, z, "diorite_wall")


def tier_face(f, y0, y1, bay, wide, win0, win1, gold=True):
    """A palace front: pillars standing out between deep round-headed windows, a carved band and a gilded cornice."""
    n = max(2, round((f.b - f.a) / bay))
    for i in range(n + 1):
        t = f.a + round(i * (f.b - f.a) / n)
        f.run(t, t, 1, y0, y1 - 2, "quartz_pillar")
        f.put(t, 1, y0, "chiseled_quartz_block"); f.put(t, 1, y1 - 1, "gold_block" if gold else "chiseled_quartz_block")
        if i < n:
            u = f.a + round((i + 1) * (f.b - f.a) / n)
            m = (t + u + 1) // 2 - wide // 2
            arch_window(f, m, wide, win0, win1)
            for k in range(t + 1, u):
                if m <= k < m + wide:
                    continue
                f.soft(k, 1, win1 + 2, "quartz_slab[type=top]")
    f.run(f.a - 1, f.b + 1, 1, y1, y1, "quartz_stairs[facing=@I,half=top]")


def palace():
    solid(70, 0, 6, 122, 11, 30, "~quartz"); ringwall(70, 11, 6, 122, 11, 30, "gold_block")
    solid(78, 12, 9, 114, 20, 27, "~quartz"); ringwall(78, 20, 9, 114, 20, 27, "gold_block")
    solid(86, 21, 12, 106, 28, 24, "~quartz"); ringwall(86, 28, 12, 106, 28, 24, "gold_block")
    solid(87, 29, 13, 105, 29, 23, "blue_concrete", False)
    for f in faces(70, 6, 122, 30):
        tier_face(f, 2, 11, 6, 3, 3, 7)
        f.run(f.a - 1, f.b + 1, 1, 0, 1, "~stone")
        f.run(f.a - 2, f.b + 2, 2, 0, 0, "stone_brick_stairs[facing=@I]")
        f.run(f.a - 1, f.b + 1, 1, 2, 2, "polished_andesite_slab[type=bottom]")
    for f in faces(78, 9, 114, 27):
        tier_face(f, 12, 20, 6, 3, 14, 17)
    for f in faces(86, 12, 106, 24):
        tier_face(f, 21, 28, 5, 2, 23, 25)
    # terraces on the first two tiers: a balustrade, hedged beds, trees and lamps
    balustrade(70, 6, 122, 30, 12)
    for x in (73, 119):
        for z in (10, 18, 26):
            planter(x, z - 1, x, z + 1, 12)
    for x in (74, 118):
        for z in (14, 22):
            tree(x, z, 12, 3, 1.9, "cherry_log", "cherry_leaves") if x == 118 else None
    balustrade(78, 9, 114, 27, 21, lambda x, z: x < 80 or z > 25 and x < 98)
    for z in (13, 23):
        planter(111, z - 1, 111, z + 1, 21)
    # corner turrets on the second tier (not the west ones: the climb passes there)
    for cx, cz in ((112, 11), (112, 25)):
        disc(cx, cz, 2.9, 12, 24, "~quartz", 1.7); disc(cx, cz, 3.6, 24, 24, "gold_block", 1.7); disc(cx, cz, 1.7, 24, 24, "smooth_quartz")
        for d in DIR.values():
            for y in (15, 16, 17, 21, 22):
                put(cx + d[0] * 2, y, cz + d[1] * 2, PANE)
        cone(cx, cz, 3.6, 25, ROYAL)
    # the third tier's crown and the spire
    for x, z in ((104, 14), (104, 22)):
        fill(x, 30, z, x, 33, z, "quartz_pillar"); put(x, 34, z, "gold_block"); put(x, 35, z, "sea_lantern"); put(x, 36, z, "end_rod[facing=up]")
        for i, y in enumerate((33, 34, 35)):
            put(103 - i, y, z + (1 if z < 18 else -1) * min(i, 2), "quartz_stairs[facing=west]")
    solid(94, 29, 16, 98, 40, 20, LGLASS)
    air(95, 40, 17, 97, 40, 19)
    solid(95, 29, 17, 97, 46, 19, "sea_lantern", False)
    for x in (94, 98):
        for z in (16, 20):
            fill(x, 29, z, x, 39, z, "quartz_pillar")
    ringwall(94, 30, 16, 98, 30, 20, "gold_block"); ringwall(94, 35, 16, 98, 35, 20, "gold_block")
    fill(96, 47, 18, 96, 49, 18, "gold_block")
    # the great door: a columned porch with a pediment, steps and a pair of lamps
    air(93, 0, 30, 99, 6, 31); air(90, 0, 31, 102, 2, 32)
    for x in range(92, 100):
        put(x, 7, 30, "smooth_quartz")
    air(92, 0, 30, 99, 6, 30)
    for x in (88, 91, 100, 103):
        for z in ((34, 32) if x in (88, 103) else (34,)):
            put(x, 0, z, "chiseled_quartz_block"); fill(x, 1, z, x, 5, z, "quartz_pillar"); put(x, 6, z, "gold_block")
    fill(87, 7, 31, 104, 7, 35, "smooth_quartz"); ringwall(86, 7, 31, 105, 7, 36, "quartz_slab[type=top]")
    for i in range(3):
        for z in (33, 34, 35):
            fill(88 + 3 * i, 8 + i, z, 103 - 3 * i, 8 + i, z, "smooth_quartz")
        for k in range(3):
            pass
    for z in (35,):
        fill(94, 8, z, 97, 9, z, "gold_block"); fill(95, 8, z, 96, 9, z, "sea_lantern")
    for x in (90, 95, 96, 101):
        put(x, 6, 33, "lantern[hanging=true]") if x not in (95, 96) else None
    for x in (89, 102):
        put(x, 5, 31, "blue_wall_banner[facing=south]")
    # Inside
    throne_hall(); library(); war_room()


def throne_hall():
    X0, X1, Z0, Z1 = 71, 121, 7, 29
    for x in range(X0, X1 + 1):                                         # an inlaid floor
        for z in range(Z0, Z1 + 1):
            c = (x - 96) % 6, (z - 18) % 6
            put(x, -1, z, "blue_concrete" if c == (0, 0) else "polished_andesite" if 0 in c else "polished_diorite")
    fill(94, -1, 13, 98, -1, 29, "smooth_quartz")
    fill(94, 0, 12, 98, 0, 29, "yellow_carpet"); fill(95, 0, 12, 97, 0, 29, "blue_carpet")
    # coffered ceiling
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1):
            if (x - 96) % 5 == 0 or (z - 18) % 5 == 0:
                put(x, 10, z, "smooth_quartz" if (x - 96) % 5 or (z - 18) % 5 else "gold_block")
    for x in range(X0 + 2, X1, 5):
        for z in (15, 20, 25, 10):
            put(x + 1 if (x - 96) % 5 == 0 else x, 11, z + 1, "sea_lantern")
    # two arcades with galleries over the side aisles
    for x in (81, 86, 91, 101, 106, 111):
        for z in ((14, 19, 24, 28) if x in (86, 106) else ()):
            put(x, 0, z, "chiseled_quartz_block"); fill(x, 1, z, x, 8, z, "quartz_pillar"); put(x, 9, z, "gold_block")
    for x in (86, 106):
        for z in range(Z0, Z1 + 1):
            if get(x, 6, z) is None:
                put(x, 6, z, "smooth_quartz")
                put(x, 5, z, "quartz_stairs[facing=%s,half=top]" % ("north" if (z - 14) % 5 in (4,) else "south")) if (z - 14) % 5 in (1, 4) else None
            soft(x, 7, z, "diorite_wall")
    fill(71, 6, 7, 85, 6, 29, "spruce_planks")                             # the west gallery's floor (the east side holds the stairs)
    for x in range(72, 86, 4):
        fill(x, 5, 7, x, 5, 29, "stripped_dark_oak_log[axis=z]")
        put(x, 4, 13, "lantern[hanging=true]"); put(x, 4, 23, "lantern[hanging=true]")
    air(72, 6, 23, 72, 6, 27)
    for i in range(7):                                                  # the stair up to it
        for z in range(28 - i, 21, -1) if False else ():
            pass
        put(72, i, 28 - i, "quartz_stairs[facing=north]"); put(73, i, 28 - i, "quartz_stairs[facing=north]")
        for y in range(i + 1, i + 4):
            put(72, y, 28 - i, "air"); put(73, y, 28 - i, "air")
        for y in range(0, i):
            put(72, y, 28 - i, "smooth_quartz"); put(73, y, 28 - i, "smooth_quartz")
    put(72, 5, 22, "stripped_dark_oak_log[axis=z]")
    for z in range(23, 29):
        soft(74, 7, z, "diorite_wall")
    g = Room(71, 7, 85, 29, 7, 3, "e"); g.keep(71, 21, 74, 29); g.keep(83, 7, 85, 29)
    g.line([bookcase(4), SOFA, DESK, bookcase(3), SOFA, FERN, FERN, TAPESTRY], ["north", "west", "south"])
    # a council table under the gallery
    r = Room(74, 8, 84, 28, 0, 5, "e"); r.keep(80, 13, 84, 23)
    fill(77, 0, 13, 77, 0, 21, "dark_oak_slab[type=top]"); fill(76, 0, 14, 76, 0, 20, "dark_oak_stairs[facing=west]"); fill(78, 0, 14, 78, 0, 20, "dark_oak_stairs[facing=east]")
    for z in (14, 17, 20):
        put(77, 1, z, "candle[candles=3,lit=true]")
    for z in (10, 26):
        put(76, 0, z, "chiseled_quartz_block"); put(76, 1, z, "~pot"); put(80, 0, z, "decorated_pot")
    # the dais: three broad steps, a canopied throne, gold rails, a lacrima window behind
    for i in range(3):
        fill(87 + 2 * i, i, 7, 105 - 2 * i, i, 12 - i, "smooth_quartz")
        fill(87 + 2 * i, i, 12 - i, 105 - 2 * i, i, 12 - i, "quartz_stairs[facing=north]")
    fill(94, 3, 7, 98, 3, 8, "blue_carpet"); fill(94, 2, 9, 98, 2, 9, "smooth_quartz"); fill(95, 3, 9, 97, 3, 9, "blue_carpet")
    put(96, 3, 8, "gold_block"); put(96, 3, 9, "quartz_stairs[facing=north]"); fill(96, 4, 8, 96, 6, 8, "gold_block"); put(96, 7, 8, "sea_lantern")
    for x in (95, 97):
        put(x, 3, 9, "quartz_stairs[facing=%s]" % ("west" if x == 95 else "east")); put(x, 4, 8, "waxed_cut_copper"); put(x, 5, 8, "gold_block"); put(x, 3, 8, "waxed_cut_copper")
    for x in (93, 99):
        put(x, 3, 9, "chiseled_quartz_block"); fill(x, 4, 9, x, 7, 9, "quartz_pillar")
    fill(92, 8, 7, 100, 8, 9, "blue_wool"); ringwall(92, 8, 7, 100, 8, 10, "gold_block")
    for x in (90, 102):
        put(x, 2, 8, "gold_block"); put(x, 3, 8, "waxed_copper_bulb[lit=true]"); put(x, 4, 8, "end_rod[facing=up]")
    for x in (88, 104):                                                 # statues of robed guards, no one in particular
        fill(x, 1, 8, x, 1, 8, "chiseled_quartz_block"); put(x, 2, 8, "quartz_pillar"); put(x, 3, 8, "smooth_quartz"); put(x, 4, 8, "polished_diorite"); put(x, 5, 8, "gold_block")
    for x in (109, 114, 119):
        put(x, 8, 7, "blue_wall_banner[facing=south]")
    # chandeliers
    for x, z in ((91, 16), (101, 16), (91, 22), (101, 22), (96, 25)):
        put(x, 9, z, "chain[axis=y]"); put(x, 8, z, "waxed_cut_copper")
        for d in DIR.values():
            put(x + d[0], 8, z + d[1], "waxed_cut_copper_slab[type=top]"); put(x + d[0], 7, z + d[1], "lantern[hanging=true]")
        put(x, 7, z, "sea_lantern")
    # the stair to the library (kept where the tests and players expect it), with a balustrade
    for i in range(12):
        fill(107, i, 13 + i, 109, i, 13 + i, "quartz_stairs[facing=south]")
        if i:
            fill(107, 0, 13 + i, 109, i - 1, 13 + i, "smooth_quartz")
        air(107, i + 1, 13 + i, 109, i + 3, 13 + i)
        put(110, i, 13 + i, "smooth_quartz"); put(110, i + 1, 13 + i, "diorite_wall")
        if i:
            fill(110, 0, 13 + i, 110, i - 1, 13 + i, "~quartz")
    air(107, 11, 20, 109, 11, 23); fill(107, 12, 25, 109, 13, 26, "air")
    r = Room(112, 8, 121, 29, 0, 9, "w"); r.line([bookcase(3), GEMS, PLANT, SOFA, bookcase(3), GEMS, FERN], ["east", "north", "south"])
    for z in (11, 18, 25):
        put(116, 9, z, "chain[axis=y]"); put(116, 8, z, "lantern[hanging=true]")


def library():
    r = Room(79, 10, 113, 26, 12, 8, "s")
    r.keep(105, 10, 110, 26); r.keep(98, 10, 102, 22)
    for x in range(79, 114):
        for z in range(10, 27):
            if not (107 <= x <= 109 and 20 <= z <= 24):
                put(x, 11, z, "dark_oak_planks" if (x + z) % 7 else "stripped_dark_oak_log[axis=x]")
    for z in range(10, 27):                                             # book stacks two shelves deep, a ladder rail to each
        for x in (79, 80):
            if z % 6 != 0:
                fill(x, 12, z, x, 12 + (4 if x == 79 else 1), z, "bookshelf")
    for x in range(82, 98):
        if x % 5 != 2:
            for y in range(12, 14):
                soft(x, y, 10, "bookshelf")
    for x in range(83, 97, 5):                                          # free-standing cases with reading tables between
        for z in (13, 14, 22, 23):
            fill(x, 12, z, x, 14, z, "bookshelf")
        fill(x, 15, 13, x, 15, 14, "dark_oak_slab[type=bottom]"); fill(x, 15, 22, x, 15, 23, "dark_oak_slab[type=bottom]")
        for z in (18,):
            fill(x - 1, 12, z, x + 1, 12, z, "dark_oak_slab[type=top]"); put(x, 13, z, "lantern"); put(x - 1, 13, z, "candle[candles=2,lit=true]")
            for xx in (x - 1, x + 1):
                put(xx, 12, z - 1, "dark_oak_stairs[facing=north]"); put(xx, 12, z + 1, "dark_oak_stairs[facing=south]")
    disc(105, 16, 1.5, 12, 12, "waxed_cut_copper"); put(105, 13, 16, "waxed_oxidized_cut_copper"); put(105, 14, 16, "blue_glazed_terracotta"); put(105, 15, 16, "end_rod[facing=up]")
    fill(112, 12, 14, 113, 14, 22, "bookshelf"); fill(112, 15, 14, 112, 15, 22, "dark_oak_slab[type=bottom]")
    for x in range(83, 113, 5):                                         # timber ribs with lights
        for z in range(10, 27):
            soft(x, 19, z, "stripped_dark_oak_log[axis=z]")
        for z in (13, 18, 23):
            soft(x, 18, z, "lantern[hanging=true]")
    for i in range(9):                                                  # the stair to the war room
        fill(99, 12 + i, 12 + i, 101, 12 + i, 12 + i, "quartz_stairs[facing=south]")
        if i:
            fill(99, 12, 12 + i, 101, 11 + i, 12 + i, "smooth_quartz")
        air(99, 13 + i, 12 + i, 101, 15 + i, 12 + i)
        for x in (98, 102):
            fill(x, 12, 12 + i, x, 12 + i, 12 + i, "~quartz"); put(x, 13 + i, 12 + i, "diorite_wall")
    air(99, 20, 17, 101, 20, 19)
    for x in (106, 110):                                                # rails round the well from the throne hall
        for z in range(19, 25):
            soft(x, 12, z, "diorite_wall")
    fill(107, 12, 19, 109, 12, 19, "diorite_wall")


def war_room():
    for x in range(87, 106):
        for z in range(13, 24):
            if not (99 <= x <= 101 and 17 <= z <= 20):
                put(x, 20, z, "polished_blackstone" if x in (87, 105) or z in (13, 23) else "dark_oak_planks" if (x + z) % 2 else "spruce_planks")
    # a map table of the city itself: walls, quarters, the palace and its spire in little
    fill(89, 21, 15, 95, 21, 21, "stripped_dark_oak_log")
    fill(90, 22, 16, 94, 22, 20, "green_carpet"); fill(92, 22, 16, 92, 22, 20, "light_blue_carpet"); fill(90, 22, 18, 94, 22, 18, "light_blue_carpet")
    put(92, 22, 16, "end_rod[facing=up]"); put(90, 22, 16, "candle"); put(94, 22, 17, "blue_candle[candles=3]"); put(90, 22, 20, "yellow_candle[candles=2]"); put(94, 22, 20, "white_candle[candles=4]")
    r = Room(87, 13, 105, 23, 21, 7, "e"); r.keep(88, 14, 97, 22); r.keep(98, 16, 102, 21)
    r.line([MAPS, bookcase(2, 4), DESK, GEMS, bookcase(2, 4), FERN], ["east", "north", "south"])
    for x in range(88, 106, 4):
        fill(x, 27, 13, x, 27, 23, "stripped_dark_oak_log[axis=z]")
        put(x, 26, 15, "lantern[hanging=true]"); put(x, 26, 21, "lantern[hanging=true]")
    for z in range(16, 21):
        for x in (98, 102):
            soft(x, 21, z, "diorite_wall")
    fill(98, 21, 16, 102, 21, 16, "diorite_wall") if False else None


def wings():
    """West wing: the royal apartments. East wing: treasury, armoury and guest rooms."""
    for x0, x1, at, name in ((40, 69, 54, "west"), (123, 152, 138, "east")):
        house(x0, 10, x1, 26, "s", at, [4, 4], GRAND, roof="none", furnish_it=False, chim=False, jetty=False, shutters=False)
        for y in (10, 11, 12, 13):
            ringwall(x0, y, 10, x1, y, 26, "air"); ringwall(x0 - 1, y, 9, x1 + 1, y, 27, "air")
        fill(x0, 9, 10, x1, 9, 26, "spruce_planks"); ringwall(x0, 9, 10, x1, 9, 26, "gold_block")
        gable(x0, 10, x1, 26, 8 if False else 10, GRAND, "~lime", dormers=name == "east")
        f = Face("s", x0, 10, x1, 26)
        for d, y in ((1, 0),):                                          # a small porch
            for t in (at - 2, at + 3):
                f.put(t, 2, 0, "chiseled_quartz_block"); f.run(t, t, 2, 1, 2, "quartz_pillar")
            f.run(at - 2, at + 3, 2, 3, 3, "smooth_quartz"); f.run(at - 2, at + 3, 1, 3, 3, "smooth_quartz"); f.run(at - 2, at + 3, 2, 4, 4, "quartz_slab[type=bottom]")
        xa, xb = x0 + 10, x0 + 19                                      # three rooms a floor, with doorways between
        for y, h in ((0, 4), (5, 4)):
            for xx in (xa, xb):
                fill(xx, y, 11, xx, y + h - 1, 25, "~lime"); air(xx, y, 20, xx, y + 1, 20)
                put(xx, y, 20, "dark_oak_door[facing=east,half=lower]"); put(xx, y + 1, 20, "dark_oak_door[facing=east,half=upper]")
        hall = Room(xa + 1, 11, xb - 1, 25, 0, 4, "s"); hall.keep(at - 1, 21, at + 2, 25); hall.keep(xa + 1, 19, xb - 1, 21)
        for i in range(5):                                              # the stair, back to front along the hall's west side
            zz = 12 + i
            fill(xa + 1, i, zz, xa + 2, i, zz, "quartz_stairs[facing=south]")
            if i:
                fill(xa + 1, 0, zz, xa + 2, i - 1, zz, "smooth_quartz")
            air(xa + 1, i + 1, zz, xa + 2, i + 3, zz)
        hall.keep(xa + 1, 11, xa + 3, 17)
        hall.line([SOFA, FERN, PLANT, bookcase(3), FERN, TAPESTRY], ["north", "east"])
        hall.floor("polished_diorite", "polished_andesite", "blue", "yellow")
        for z in (14, 18, 23):
            hall.hang(xa + 6, z, 3)
        for z in range(11, 17):
            put(xa + 3, 5, z, "diorite_wall")
        upper = Room(xa + 1, 11, xb - 1, 25, 5, 4, "s"); upper.keep(xa + 1, 11, xa + 3, 18); upper.keep(xa + 1, 19, xb - 1, 21)
        upper.line([bookcase(4), DESK, SOFA, FERN, MAPS], ["south", "east", "north"])
        for x in range(xa + 1, xb):
            for z in range(11, 26):
                if not (x <= xa + 2 and z <= 16) and get(x, 4, z):
                    put(x, 4, z, "dark_oak_planks")
        for z in (13, 19, 24):
            upper.hang(xa + 6, z, 8)
        L0 = Room(x0 + 1, 11, xa - 1, 25, 0, 4, "e"); R0 = Room(xb + 1, 11, x1 - 1, 25, 0, 4, "w")
        L1 = Room(x0 + 1, 11, xa - 1, 25, 5, 4, "e"); R1 = Room(xb + 1, 11, x1 - 1, 25, 5, 4, "w")
        for room in (L0, R0, L1, R1):
            room.keep(xa - 1, 19, xa - 1, 21); room.keep(xb + 1, 19, xb + 1, 21)
        if name == "west":
            for i, z in enumerate(range(14, 22)):                       # the dining room's long table
                put(x0 + 5, 0, z, "dark_oak_slab[type=top]"); put(x0 + 5, 1, z, "candle[candles=3,lit=true]" if i % 3 == 1 else "~pot" if i % 4 == 3 else "air")
                put(x0 + 4, 0, z, "dark_oak_stairs[facing=west]"); put(x0 + 6, 0, z, "dark_oak_stairs[facing=east]")
            L0.keep(x0 + 3, 13, x0 + 7, 22)
            L0.line([HEARTH, KITCHEN, KITCHEN, LARDER, FERN, PLANT, TAPESTRY]); L0.floor("dark_oak_planks", "stripped_dark_oak_log", "blue", "yellow")
            R0.line([bookcase(4), HEARTH, STAGE, SOFA, SOFA, DESK, bookcase(3), FERN]); R0.middle("dark_oak", True, "pot"); R0.floor("birch_planks", "stripped_birch_log", "light_blue", "white")
            L1.line([DOUBLE["blue"], HEARTH, WARDROBE, WARDROBE, SOFA, DESK, bookcase(3), FERN, TAPESTRY]); L1.floor("dark_oak_planks", "stripped_dark_oak_log", "blue", "yellow")
            fill(x1 - 5, 5, 13, x1 - 2, 5, 16, "smooth_quartz"); fill(x1 - 4, 5, 14, x1 - 3, 5, 15, "water")    # a sunken bath
            R1.keep(x1 - 6, 12, x1 - 1, 17)
            R1.line([DOUBLE["purple"], WARDROBE, DESK, SOFA, FERN, FERN, FERN]); R1.floor("polished_diorite", "smooth_quartz", None)
        else:
            for x in (x0 + 3, x0 + 5, x0 + 7):                           # the treasury, behind bars
                for z in (12, 14, 16):
                    put(x, 0, z, "gold_block" if (x + z) % 4 else "waxed_cut_copper"); put(x, 1, z, "raw_gold_block" if z == 14 else "waxed_cut_copper_slab[type=bottom]")
            fill(x0 + 1, 0, 18, xa - 1, 2, 18, "iron_bars"); fill(x0 + 1, 3, 18, xa - 1, 3, 18, "polished_blackstone"); air(x0 + 5, 0, 18, x0 + 5, 1, 18)
            put(x0 + 5, 0, 18, "iron_door[facing=north,half=lower]"); put(x0 + 5, 1, 18, "iron_door[facing=north,half=upper]")
            L0.keep(x0 + 1, 11, xa - 1, 19); L0.line([GEMS, DESK, CRATES, MAPS]); islands(L0, ["case"]); L0.floor("polished_blackstone", "polished_andesite", None)
            R0.line([ANVIL, TOOLS, FLETCH, CRATES, TOOLS, FLETCH, TAPESTRY]); islands(R0, ["forge", "crates", "table"]); R0.floor("polished_andesite", "stone_bricks", None)
            bedroom(L1, random.Random(4), "spruce", True); bedroom(R1, random.Random(5), "dark_oak", True)
        for room in (L0, R0, L1, R1):
            room.beams("dark_oak")


def forecourt():
    for z in (32, 48):
        for x in (74, 82, 110, 118):
            if z == 48 or x >= 108:
                lamp(x, z, 5)
    for x in range(74, 119):                                            # an inlaid border round the arena floor
        for z in range(37, 49):
            if abs(x - 96) > 5 and (z in (37, 48) or x in (74, 118)):
                put(x, -1, z, "blue_concrete")
            elif abs(x - 96) > 5 and (x + z) % 5 == 0:
                put(x, -1, z, "polished_diorite")
    for x in (106, 114):
        planter(x - 1, 50, x + 1, 50); planter(210 - x - 21, 50, 212 - x - 21, 50)


# ================= Prison =================
def prison():
    house(8, 8, 36, 36, "e", 24, [4, 4], SLATE, roof="flat", furnish_it=False, chim=False, jetty=False, windows=False, wide_door=2)
    for f in faces(8, 8, 36, 36):
        for t in range(f.a + 3, f.b - 1, 4):
            if f.side == "e" and 20 <= t <= 29:
                continue
            for y in (2, 7):
                f.run(t, t, 0, y, y + 1, "iron_bars"); f.put(t, 1, y - 1, "polished_blackstone_slab[type=top]")
                f.put(t, 1, y + 2, "polished_blackstone_stairs[facing=@I,half=top]")
    for cx, cz in ((8, 8), (36, 8), (8, 36), (36, 36)):                    # corner bartizans
        disc(cx, cz, 2.4, 0, 13, "~slate"); disc(cx, cz, 3.2, 13, 13, "polished_blackstone"); cone(cx, cz, 3.2, 14, "deepslate_tile", "polished_blackstone")
    for y, h in ((0, 4), (5, 4)):
        for x in range(9, 36):
            for z in range(9, 36):
                put(x, y - 1, z, "~slate" if (x + z) % 3 else "polished_deepslate")
        for zc, inner, d in ((9, 13, "north"), (35, 31, "south")):         # cells along both long walls
            lo, hi = min(zc, inner), max(zc, inner)
            for x in range(9, 34, 5):
                fill(x + 4, y, lo, x + 4, y + h - 1, hi, "~slate")
                fill(x, y, inner, x + 3, y + h - 2, inner, "iron_bars"); fill(x, y + h - 1, inner, x + 3, y + h - 1, inner, "polished_blackstone")
                put(x + 1, y, inner, f"iron_door[facing={d},half=lower]"); put(x + 1, y + 1, inner, f"iron_door[facing={d},half=upper]")
                e = zc
                s = 1 if d == "north" else -1
                soft(x + 3, y, e, f"gray_bed[facing={d},part=head]"); soft(x + 3, y, e + s, f"gray_bed[facing={d},part=foot]")
                soft(x, y, e, "cauldron"); soft(x + 2, y + 3, e + s, "soul_lantern[hanging=true]")
                if noise(x, y, zc) < 40:
                    soft(x, y + 3, e + s, "cobweb")
        for x in range(12, 34, 7):
            soft(x, y + 3, 22, "soul_lantern[hanging=true]"); soft(x, y + 3, 26, "soul_lantern[hanging=true]")
    for x in range(12, 32, 6):                                          # pillars down the middle, a guard post, the warden's desk
        for z in (19, 28):
            fill(x, 0, z, x, 3, z, "polished_basalt[axis=y]"); fill(x, 5, z, x, 8, z, "polished_basalt[axis=y]")
    r = Room(9, 15, 35, 30, 0, 4, "e"); r.keep(28, 22, 35, 27)
    r.line([DESK, bookcase(2), CRATES], ["west"])
    fill(18, 0, 23, 22, 0, 23, "dark_oak_slab[type=top]"); put(19, 1, 23, "lantern"); put(21, 1, 23, "candle[candles=2,lit=true]")
    fill(18, 0, 24, 22, 0, 24, "dark_oak_stairs[facing=south]")
    for i in range(5):                                                  # stairs to the upper block
        put(26 - i, i, 17, "polished_blackstone_stairs[facing=west]"); put(26 - i, i, 16, "polished_blackstone_stairs[facing=west]")
        for zz in (16, 17):
            for y in range(0, i):
                put(26 - i, y, zz, "polished_blackstone")
            for y in range(i + 1, i + 4):
                put(26 - i, y, zz, "air")
    r = Room(9, 15, 35, 30, 5, 4, "e"); r.keep(20, 15, 28, 18); r.line([MAPS, DESK, bookcase(3), WARDROBE], ["west", "east"])
    for x in range(22, 27):
        put(x, 5, 18, "polished_blackstone_wall")


# ================= Hangar =================
def hangar():
    """One great vaulted shed open to the west: ribs, a glazed crown, a gantry crane and workshops along the walls. The
    floor between z 38 and 58 stays clear for the raid."""
    x0, z0, x1, z1 = 140, 34, 184, 62
    ringwall(x0, 0, z0, x1, 15, z1, "~stone"); ringwall(x0, 0, z0, x1, 1, z1, "polished_andesite"); ringwall(x0, 14, z0, x1, 14, z1, "waxed_cut_copper"); ringwall(x0, 15, z0, x1, 15, z1, "gold_block")
    cz, r = 48, 15
    for x in range(x0 - 1, x1 + 2):                                      # the vault
        rib = (x - x0) % 6 == 0
        last = None
        for dz in range(-r, r + 1):
            y = 15 + int(round(math.sqrt(max(0, r * r - dz * dz)) * .62))
            lo = min(y, last if last is not None else y)
            glazed = not rib and abs(dz) <= 3
            for yy in range(min(lo + 1, y) if last is not None else 16, y + 1):
                put(x, yy, cz + dz, "gold_block" if rib and dz % 5 == 0 else "waxed_cut_copper" if rib else LGLASS if glazed else "waxed_oxidized_cut_copper" if (dz + r) % 6 < 4 else "waxed_weathered_cut_copper")
            if rib and x0 < x < x1:
                put(x, y - 1, cz + dz, "waxed_copper_block") if y > 16 else None
            last = y
        for dz in (r, ):
            pass
    for dz in range(r, 0, -1):                                           # mirror the southern half so both sides match
        for x in range(x0 - 1, x1 + 2):
            for y in range(16, 27):
                a = grid.get((x, y, cz - dz))
                if a is not None:
                    grid[x, y, cz + dz] = a
    for x in (x0, x1):                                                   # the gable ends: a great fan window
        for dz in range(-r + 1, r):
            top = 15 + int(round(math.sqrt(max(0, r * r - dz * dz)) * .62))
            for y in range(16, top):
                put(x, y, cz + dz, "waxed_cut_copper" if dz % 5 == 0 or y == 20 else PANE if abs(dz) < 11 else "~stone")
    for f in faces(x0, z0, x1, z1):
        if f.side == "w":
            continue
        for t in range(f.a, f.b + 1, 6):
            f.run(t, t, 1, 0, 13, "polished_andesite"); f.put(t, 1, 14, "waxed_cut_copper"); f.put(t, 2, 0, "stone_brick_stairs[facing=@I]"); f.run(t, t, 2, 1, 4, "stone_brick_wall")
            if t + 6 <= f.b:
                arch_window(f, t + 2, 3, 6, 11, "stone_brick", keystone="waxed_cut_copper")
        f.run(f.a - 1, f.b + 1, 1, 15, 15, "waxed_cut_copper_stairs[facing=@I,half=top]")
    air(x0, 0, 38, x0, 13, 58)                                           # the mouth, framed in brass
    f = Face("w", x0, z0, x1, z1)
    for t in (36, 37, 59, 60):
        f.run(t, t, 1, 0, 14, "waxed_cut_copper" if t in (37, 59) else "polished_andesite")
    f.run(36, 60, 1, 14, 14, "waxed_cut_copper"); f.run(36, 60, 1, 15, 15, "gold_block")
    for t in range(38, 59):
        if t in (38, 58):
            f.put(t, 0, 13, "waxed_cut_copper_stairs[facing=%s,half=top]" % ("north" if t == 38 else "south"))
        if t % 4 == 0:
            f.put(t, 1, 13, "lantern[hanging=true]")
    for x in range(x0 + 1, x1):                                          # floor: plates, a painted guide line, hazard edges
        for z in range(z0 + 1, z1):
            put(x, -1, z, "yellow_terracotta" if z in (38, 58) else "sea_lantern" if z == 48 and x % 4 == 0 else "smooth_stone" if (x // 3 + z // 3) % 2 else "polished_andesite")
    for z in (37, 59):                                                   # crane rails and the gantry above the floor
        fill(x0 + 1, 13, z, x1 - 1, 13, z, "waxed_cut_copper")
        for x in range(146, 184, 6):
            soft(x, 12, z, "waxed_cut_copper_stairs[facing=%s,half=top]" % ("north" if z == 37 else "south"))
    fill(176, 14, 37, 177, 14, 59, "waxed_copper_block"); fill(176, 13, 47, 177, 13, 49, "iron_block")
    r = Room(141, 35, 183, 61, 0, 9, "w"); r.keep(141, 38, 183, 58)
    row = [ANVIL, TOOLS, CRATES, LOOMS, MAPS, KEGS, TOOLS, CRATES, FLETCH, KEGS, CRATES]
    r.line([(w, [(t, d, y, b) for t, d, y, b in c if d < 2]) for w, c in row], ["north"], gap=1)
    r.line([(w, [(t, d, y, b) for t, d, y, b in c if d < 2]) for w, c in reversed(row)], ["south"], gap=1)
    for z in (35, 61):                                                   # a mezzanine of spare parts over the benches
        fill(142, 5, z, 182, 5, z, "spruce_slab[type=top]")
        for x in range(143, 182, 5):
            fill(x, 6, z, x + 1, 6, z, "barrel[facing=up]"); put(x + 3, 6, z, "waxed_copper_block"); put(x + 2, 4, z, "lantern[hanging=true]")
    for i, half in enumerate((5, 6, 6, 5)):                              # an airship's bow on the stocks against the back wall
        x = 180 + i
        rib = i % 2 == 0
        for dz in range(-half, half + 1):
            low = 1 if abs(dz) <= 1 else 2 if abs(dz) <= half - 2 else 3
            edge = abs(dz) == half
            for y in range(low, 7):
                shell = edge or y == low or i == 0
                if shell and (rib or y < 5 or i == 0 and y < 6):
                    put(x, y, 48 + dz, "stripped_dark_oak_log" if rib and (edge or dz == 0) else "spruce_planks" if (y + i) % 3 else "stripped_spruce_log[axis=z]")
        for dz in (-half, half):
            put(x, 7, 48 + dz, "waxed_cut_copper_slab[type=bottom]")
    fill(179, 1, 48, 179, 7, 48, "stripped_dark_oak_log"); put(179, 8, 48, "end_rod[facing=up]"); put(179, 5, 48, "gold_block")
    for z in (43, 48, 53):
        fill(181, 0, z, 183, 0, z, "stripped_oak_log[axis=x]")
    for z in (41, 55):
        fill(181, 0, z, 181, 6, z, "spruce_fence"); fill(180, 7, z, 183, 7, z, "spruce_slab[type=bottom]"); put(181, 8, z, "lantern")
    fill(180, 6, 45, 183, 6, 51, "spruce_slab[type=top]")
    for z in range(40, 58, 4):
        put(150, 14, z, "chain[axis=y]"); put(164, 14, z, "chain[axis=y]"); put(150, 13, z, "lantern[hanging=true]"); put(164, 13, z, "lantern[hanging=true]")


# ================= Barracks and Watch =================
def barracks():
    house(14, 66, 60, 84, "s", 36, [4, 4], ARMY, furnish_it=False, chim=False, dormers=True, jetty=False, wide_door=2)
    house(14, 108, 60, 124, "n", 36, [4, 4], ARMY, furnish_it=False, chim=False, dormers=True, jetty=False, wide_door=2)
    for cx, cz, top in ((17, 67, 21), (57, 67, 21), (17, 123, 20), (57, 123, 20)):
        chimney(cx, cz, 10, top)
    for y in (0, 5):                                                     # the garrison's hall: bunks in bays, an armoury at one end
        r = Room(15, 67, 59, 83, y, 4, "s")
        if y == 0:
            r.keep(33, 76, 40, 83)
        for x in range(17, 58, 4):
            if y == 0 and 45 <= x:
                break
            for z, d, s in ((67, "north", 1), (83, "south", -1)):
                if z == 83 and 32 <= x <= 41 and y == 0 or any((xx, z) in r.taken for xx in (x, x + 1)):
                    continue
                if "pane" in (get(x, y + 1, z - s) or ""):
                    pass
                soft(x, y, z, f"blue_bed[facing={d},part=head]"); soft(x, y, z + s, f"blue_bed[facing={d},part=foot]")
                soft(x + 1, y, z, "barrel[facing=up]"); soft(x + 1, y + 1, z, "lantern" if x % 8 == 1 else "candle[candles=2,lit=true]")
                soft(x + 2, y, z, "spruce_planks"); soft(x + 2, y + 1, z, "spruce_fence"); soft(x + 2, y + 2, z, "spruce_fence")
                r.keep(x, z, x + 2, z + s)
        for x in range(19, 58, 8):                                       # posts and beams down the middle
            for z in (72, 78):
                fill(x, y, z, x, y + 3, z, "stripped_spruce_log"); r.keep(x, z, x, z)
        for x in range(21, 40, 8):
            fill(x, y, 75, x + 3, y, 75, "spruce_slab[type=top]"); fill(x, y, 74, x + 3, y, 74, "spruce_stairs[facing=north]"); fill(x, y, 76, x + 3, y, 76, "spruce_stairs[facing=south]")
            put(x + 1, y + 1, 75, "lantern"); r.keep(x, 74, x + 3, 76)
        if y == 0:
            fill(45, 0, 67, 45, 3, 83, "~stone"); air(45, 0, 74, 45, 2, 76); r2 = Room(46, 67, 59, 83, 0, 4, "w")
            r2.keep(46, 73, 48, 77); r2.keep(52, 76, 59, 83)
            r2.line([ANVIL, TOOLS, FLETCH, CRATES, TAPESTRY, TOOLS]); islands(r2, ["forge", "crates"]); r2.floor("polished_andesite", "stone_bricks"); r2.beams("dark_oak")
            for i in range(5):                                           # the stair up, in the armoury's corner
                for zz in (82, 83):
                    put(53 + i, i, zz, "spruce_stairs[facing=east]")
                    for yy in range(0, i):
                        put(53 + i, yy, zz, "spruce_planks")
                    for yy in range(i + 1, i + 4):
                        put(53 + i, yy, zz, "air")
        else:
            for x in range(52, 58):
                put(x, 5, 81, "spruce_fence")
        r.keep(52, 81, 59, 83)
        for x in range(15, 60):
            for z in range(67, 84):
                if not (y and 53 <= x <= 56 and z >= 82) and not (y == 0 and x > 45):
                    put(x, y - 1, z, "spruce_planks" if z % 5 else "stripped_spruce_log[axis=x]")
        for x in range(19, 58, 8):
            for z in range(67, 84):
                if not (x > 50 and z > 80):
                    soft(x, y + 3, z, "stripped_spruce_log[axis=z]")
            soft(x, y + 2, 75, "lantern[hanging=true]"); soft(x + 1, y + 3, 70, "lantern[hanging=true]"); soft(x + 1, y + 3, 80, "lantern[hanging=true]")
    # the mess and kitchen, with officers' rooms above
    r = Room(15, 109, 59, 123, 0, 4, "n"); r.keep(33, 109, 40, 114)
    for x0 in (17, 43):
        for z in (113, 119):
            fill(x0, 0, z, x0 + 12, 0, z, "spruce_slab[type=top]"); fill(x0, 0, z - 1, x0 + 12, 0, z - 1, "spruce_stairs[facing=north]"); fill(x0, 0, z + 1, x0 + 12, 0, z + 1, "spruce_stairs[facing=south]")
            for x in range(x0 + 1, x0 + 12, 3):
                put(x, 1, z, "candle[candles=3,lit=true]" if x % 2 else "flower_pot")
            r.keep(x0 - 1, z - 2, x0 + 13, z + 2)
    r.keep(56, 109, 59, 116)
    r.line([KITCHEN, HEARTH, BREAD, KEGS, LARDER, KITCHEN, HEARTH, CRATES, KEGS, TAPESTRY, TAPESTRY])
    r.floor("stone_bricks", "polished_andesite"); r.beams("dark_oak", 6)
    fill(15, 4, 109, 59, 4, 123, "spruce_planks")
    for i in range(5):
        put(59, i, 115 - i, "spruce_stairs[facing=north]"); put(58, i, 115 - i, "spruce_stairs[facing=north]")
        for xx in (58, 59):
            for yy in range(0, i):
                put(xx, yy, 115 - i, "spruce_planks")
            for yy in range(i + 1, i + 4):
                put(xx, yy, 115 - i, "air")
    for z in range(110, 116):
        put(57, 5, z, "spruce_fence")
    for i, x in enumerate(range(15, 57, 10)):
        x1 = min(x + 9, 56)
        fill(x1, 5, 113, x1, 8, 123, "~lime") if x1 < 56 else None
        fill(x, 5, 113, x1, 8, 113, "~lime"); put(x + 4, 5, 113, "spruce_door[facing=south,half=lower]"); put(x + 4, 6, 113, "spruce_door[facing=south,half=upper]")
        room = Room(x, 114, x1 - 1, 123, 5, 4, "n"); room.keep(x + 3, 114, x + 5, 115); bedroom(room, random.Random(60 + i), "spruce")
    c = Room(15, 109, 56, 112, 5, 4, "n"); c.floor("spruce_planks", None, "blue"); c.line([FERN, CRATES, FERN], ["west", "north"], gap=6)
    for x in range(18, 56, 8):
        c.hang(x, 111, 8)
    fill(57, 4, 116, 59, 4, 123, "spruce_planks"); soft(58, 8, 119, "lantern[hanging=true]"); put(58, 8, 112, "lantern[hanging=true]")
    fill(56, 5, 113, 56, 8, 113, "~lime")
    # drill yard: rails, straw targets, racks and a sand ring
    for x in range(15, 60):
        for z in range(89, 104):
            put(x, -1, z, "packed_mud" if noise(x, 1, z) < 70 else "coarse_dirt") if x < 88 and not (92 <= z <= 99) else None
    for x in range(16, 60, 4):
        for z in (90, 102):
            if 34 <= x <= 38:
                continue
            put(x, 0, z, "stripped_spruce_log"); put(x, 1, z, "spruce_fence"); put(x, 2, z, "lantern") if x % 8 == 0 else None
    for x in (20, 28, 44, 52):
        put(x, 0, 104, "hay_block"); put(x, 1, 104, "target"); put(x, 2, 104, "spruce_trapdoor[facing=north,half=bottom]")
        put(x + 2, 0, 88, "hay_block[axis=x]"); put(x + 2, 1, 88, "carved_pumpkin[facing=south]")


def watchtower():
    x0, z0, x1, z1 = 4, 64, 12, 74
    ringwall(x0, 0, z0, x1, 27, z1, "~stone"); air(x0 + 1, 0, z0 + 1, x1 - 1, 26, z1 - 1)
    for f in faces(x0, z0, x1, z1):
        for t in (f.a, f.b):
            f.run(t, t, 0, 0, 27, "polished_andesite"); f.run(t, t, 1, 0, 8, "~stone"); f.put(t, 1, 9, "stone_brick_stairs[facing=@I]")
        f.run(f.a - 1, f.b + 1, 1, 0, 0, "stone_brick_stairs[facing=@I]")
        for y in (9, 18):
            f.run(f.a, f.b, 0, y, y, "blue_concrete"); f.run(f.a - 1, f.b + 1, 1, y, y, "quartz_stairs[facing=@I,half=top]")
        m = (f.a + f.b) // 2
        for y in (4, 12, 21):
            window(f, m, y, 3, ARMY)
        f.run(f.a - 1, f.b + 1, 1, 27, 27, "stone_brick_stairs[facing=@I,half=top]"); f.run(f.a - 1, f.b + 1, 1, 28, 28, "~stone")
        for t in range(f.a - 1, f.b + 2):
            f.put(t, 1, 29, "~stone" if t % 3 else "stone_brick_slab[type=bottom]")
        for t in (f.a, f.b):
            f.run(t, t, 0, 28, 32, "stripped_spruce_log")
    air(8, 0, z1, 8, 2, z1); put(8, 0, z1, "spruce_door[facing=north,half=lower]"); put(8, 1, z1, "spruce_door[facing=north,half=upper]"); air(8, 0, z1 + 1, 8, 2, z1 + 1)
    put(7, 2, z1 + 1, "wall_torch[facing=south]"); put(9, 2, z1 + 1, "wall_torch[facing=south]")
    for y in (9, 18, 27):
        fill(x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, "spruce_planks")
    for y in range(0, 28):
        put(5, y, 65, "ladder[facing=east]")
    for y, items in ((0, [CRATES, DESK, HEARTH, CRATES]), (10, [BED["blue"], WARDROBE, DESK, bookcase(2)]), (19, [MAPS, CRATES, TELESCOPE, SOFA])):
        r = Room(5, 65, 11, 73, y, 8, "s"); r.keep(5, 65, 6, 66); r.keep(7, 72, 9, 73); r.line(items); r.hang(8, 69, y + 8); r.floor("spruce_planks", "stripped_spruce_log", "blue" if y else None)
        put(5, y - 1, 65, "ladder[facing=east]") if y else None
    hip(x0, z0, x1, z1, 33, ROYAL, steep=2)
    fill(x0 + 1, 32, z0 + 1, x1 - 1, 32, z1 - 1, "spruce_planks"); put(8, 31, 69, "chain[axis=y]"); put(8, 30, 69, "bell[attachment=ceiling]")
    put(10, 28, 71, "lantern")


TELESCOPE = (1, [(0, 0, 0, "polished_andesite"), (0, 0, 1, "waxed_copper_bulb[lit=false]"), (0, 0, 2, "end_rod[facing=@A]")])


# ================= Lacrima Works =================
def works():
    x0, z0, x1, z1 = 128, 68, 184, 88
    ringwall(x0, 0, z0, x1, 13, z1, "~brick"); ringwall(x0, 0, z0, x1, 1, z1, "~stone"); ringwall(x0, 7, z0, x1, 7, z1, "polished_andesite")
    for f in faces(x0, z0, x1, z1):
        n = 8 if f.along_x else 3
        for i in range(n + 1):
            t = f.a + round(i * (f.b - f.a) / n)
            f.run(t, t, 1, 0, 12, "polished_andesite"); f.put(t, 2, 0, "stone_brick_stairs[facing=@I]"); f.run(t, t, 1, 7, 7, "waxed_copper_block"); f.put(t, 1, 13, "waxed_copper_bulb[lit=true]")
            if i < n and not (f.side == "s" and t <= 156 <= t + 7):
                arch_window(f, t + 2, 3, 3, 10, "polished_andesite", keystone="waxed_cut_copper")
                f.run(t + 2, t + 4, 0, 7, 7, "waxed_cut_copper")
        f.run(f.a - 1, f.b + 1, 1, 14, 14, "waxed_cut_copper_stairs[facing=@I,half=top]"); f.run(f.a, f.b, 0, 14, 14, "waxed_cut_copper")
    for k, a in enumerate(range(x0, x1, 7)):                               # a saw-tooth roof with north lights
        b = min(a + 6, x1)
        for i in range(b - a + 1):
            h = 15 + i // 2
            for z in range(z0, z1 + 1):
                put(a + i, h, z, "waxed_oxidized_cut_copper_slab[type=%s]" % ("bottom" if i % 2 == 0 else "top"))
                if i and z in (z0, z1):
                    for y in range(15, h):
                        put(a + i, y, z, "~brick")
        for z in range(z0, z1 + 1):
            for y in range(15, 15 + (b - a) // 2 + 1):
                if y > 15 or b == x1:
                    put(b, y, z, "waxed_cut_copper" if (z - z0) % 5 == 0 or z in (z0, z1) else PANE)
            put(b, 15 + (b - a) // 2 + 1, z, "waxed_cut_copper_slab[type=bottom]")
    for x, z in ((133, 72), (133, 84), (179, 72)):                         # three stacks, ringed in brass
        disc(x, z, 1.5, 15, 30, "~brick", .8); disc(x, z, 2.3, 15, 16, "polished_andesite", .8)
        for y in (21, 26, 30):
            disc(x, z, 1.5, y, y, "waxed_cut_copper", .8)
        put(x, 29, z, "hay_block"); put(x, 30, z, "campfire[lit=true,signal_fire=true]")
    air(155, 0, z1, 158, 5, z1)
    f = Face("s", x0, z0, x1, z1)
    for t in (153, 154, 159, 160):
        f.run(t, t, 1, 0, 6, "waxed_copper_block" if t in (154, 159) else "polished_andesite")
    f.run(153, 160, 1, 6, 6, "waxed_cut_copper"); f.run(155, 158, 1, 7, 9, "sea_lantern"); f.run(154, 154, 1, 7, 9, "gold_block"); f.run(159, 159, 1, 7, 9, "gold_block")
    f.put(155, 1, 5, "lantern[hanging=true]"); f.put(158, 1, 5, "lantern[hanging=true]")
    # inside: tanks on brass feet, mains overhead, catwalks, a control desk
    for x in range(x0 + 1, x1):
        for z in range(z0 + 1, z1):
            put(x, -1, z, "waxed_copper_grate" if z in (77, 79) else "sea_lantern" if z == 78 and x % 3 == 0 else "waxed_cut_copper" if z == 78 else "polished_andesite" if (x + z) % 4 else "smooth_stone")
    for x in range(134, 182, 8):
        for z in (73, 83):
            disc(x, z, 2.3, 0, 0, "waxed_copper_block"); disc(x, z, 2.3, 1, 5, LGLASS, 1.3); disc(x, z, 1.3, 1, 5, "water"); fill(x, 1, z, x, 5, z, "sea_lantern")
            disc(x, z, 2.3, 6, 6, "waxed_cut_copper"); disc(x, z, 1.3, 7, 7, "waxed_copper_bulb[lit=true]"); fill(x, 8, z, x, 11, z, "waxed_copper_block")
            for d, v in DIR.items():
                put(x + v[0] * 3, 0, z + v[1] * 3, f"waxed_cut_copper_stairs[facing={OPP[d]}]")
    for z in (73, 83):
        fill(x0 + 1, 12, z, x1 - 1, 12, z, "waxed_copper_block")
        for x in range(x0 + 3, x1, 6):
            put(x, 12, z, "waxed_cut_copper"); put(x, 13, z, "chain[axis=y]"); put(x, 11, z, "lantern[hanging=true]") if get(x, 11, z) is None else None
    fill(130, 8, 77, 182, 8, 79, "waxed_copper_grate")
    for x in range(130, 183):
        for z in (77, 79):
            put(x, 9, z, "iron_bars")
    for x in (130, 182):
        put(x, 9, 78, "iron_bars")
    for x in range(136, 182, 16):
        for z in (77, 79):
            fill(x, 0, z, x, 7, z, "waxed_cut_copper")
    for y in range(0, 9):
        put(131, y, 78, "ladder[facing=east]")
    fill(130, 0, 78, 130, 8, 78, "waxed_cut_copper")
    r = Room(129, 69, 183, 87, 0, 9, "s"); r.keep(151, 80, 162, 87)
    ctrl = (4, [(0, 0, 0, "waxed_copper_block"), (1, 0, 0, "observer[facing=@A]"), (2, 0, 0, "observer[facing=@A]"), (3, 0, 0, "waxed_copper_block"), (0, 0, 1, "waxed_copper_bulb[lit=true]"),
                (1, 0, 1, "lever[face=wall,facing=@A]"), (2, 0, 1, "daylight_detector"), (3, 0, 1, "waxed_copper_bulb[lit=true]")])
    r.line([ctrl, TOOLS, ANVIL, ctrl, CRATES, KEGS, TOOLS], ["west", "east"])
    # the two sheds: a charging garage and a lacrima laboratory
    house(128, 104, 150, 124, "n", 138, [5], WORKS, furnish_it=False, chim=False, wide_door=3)
    house(162, 104, 184, 124, "n", 172, [5], WORKS, furnish_it=False, chim=False, wide_door=3)
    g = Room(129, 105, 149, 123, 0, 5, "n"); g.keep(136, 105, 143, 110)
    for x in (132, 139, 146):
        fill(x - 1, -1, 114, x + 1, -1, 118, "sea_lantern"); ringwall(x - 2, -1, 113, x + 2, -1, 119, "waxed_cut_copper"); g.keep(x - 2, 112, x + 2, 120)
        put(x, 0, 121, "waxed_copper_block"); put(x, 1, 121, "waxed_copper_bulb[lit=true]"); put(x, 2, 121, "end_rod[facing=up]"); g.keep(x, 121, x, 121)
    g.line([TOOLS, KEGS, ANVIL, CRATES, KEGS, TOOLS, CRATES]); g.beams("dark_oak", 5)
    for x in range(129, 150):
        for z in range(105, 124):
            soft(x, -1, z, "polished_andesite")
    lab = Room(163, 105, 183, 123, 0, 5, "n"); lab.keep(170, 105, 176, 110)
    for x in (167, 173, 179):
        fill(x - 1, 0, 115, x + 1, 0, 116, "dark_oak_slab[type=top]"); put(x, 1, 115, "brewing_stand"); put(x - 1, 1, 116, "amethyst_cluster[facing=up]"); put(x + 1, 1, 115, "lantern")
        lab.keep(x - 2, 113, x + 2, 118)
    islands(lab, ["case", "alembic", "plants"])
    lab.line([POTIONS, bookcase(4), GLASSWARE, DESK, POTIONS, bookcase(3), GEMS, MAPS, GLASSWARE, FERN]); lab.floor("polished_diorite", "polished_andesite"); lab.beams("dark_oak", 5)
    # the yard: a charging pad (kept off the avenue) and stacked crates
    fill(153, -1, 103, 159, -1, 109, "waxed_cut_copper"); fill(154, -1, 104, 158, -1, 108, LGLASS); fill(156, 0, 106, 156, 2, 106, "sea_lantern"); put(156, 3, 106, "waxed_cut_copper"); put(156, 4, 106, "end_rod[facing=up]")
    fill(154, -2, 104, 158, -2, 108, "sea_lantern")
    for x in (153, 159):
        for z in (103, 109):
            fill(x, 0, z, x, 1, z, "polished_blackstone_wall"); put(x, 2, z, "lantern")
    for x, z in ((124, 72), (124, 76), (125, 74), (187, 74), (187, 80)):
        put(x, 0, z, "barrel[facing=up]"); put(x, 1, z, "barrel[facing=up]") if z % 4 == 0 else None


# ================= Plaza =================
def plaza():
    for x in range(77, 116):                                             # a star laid in the paving
        for z in range(77, 116):
            d = math.hypot(x - 96, z - 96)
            if d > 18.4:
                continue
            a = (math.degrees(math.atan2(z - 96, x - 96)) + 360) % 45
            star = d < 5 + 12 * abs(a - 22.5) / 22.5
            put(x, -1, z, "waxed_cut_copper" if 17 < d else "blue_concrete" if 15.6 < d <= 16.6 else "smooth_quartz" if star else "polished_diorite" if (x + z) % 2 else "calcite")
    disc(96, 96, 2.3, -1, -1, "gold_block"); disc(96, 96, 1.3, -1, -1, "sea_lantern")
    # the ring fountain: a carved rim round a moat, dry in the middle for the arena
    disc(96, 96, 9.9, -2, -2, "sea_lantern", 5.2)
    disc(96, 96, 9.5, 0, 0, "quartz_slab[type=bottom]", 7.5); disc(96, 96, 7.4, -1, -1, "water", 5.5); disc(96, 96, 5.4, -1, -1, "chiseled_quartz_block", 4.6)
    for x in range(86, 107):                                              # the avenues cross it on low bridges
        for z in range(86, 107):
            if (92 <= x <= 99 or 92 <= z <= 99) and get(x, 0, z):
                put(x, 0, z, "air"); put(x, -1, z, "smooth_quartz")
    for a in range(8):
        x, z = 96 + round(15 * math.cos((a + .5) * math.pi / 4)), 96 + round(15 * math.sin((a + .5) * math.pi / 4))
        put(x, 0, z, "chiseled_quartz_block"); fill(x, 1, z, x, 4, z, "quartz_pillar"); put(x, 5, z, "gold_block"); put(x, 6, z, "sea_lantern"); put(x, 7, z, "waxed_cut_copper_slab[type=bottom]")
        for d in DIR.values():
            soft(x + d[0], 0, z + d[1], "quartz_slab[type=bottom]"); soft(x + d[0], 5, z + d[1], "waxed_cut_copper_slab[type=top]")
            soft(x + d[0], 4, z + d[1], "lantern[hanging=true]")
    for sx in (-1, 1):                                                   # corner gardens outside the ring
        for sz in (-1, 1):
            x, z = 96 + 17 * sx, 96 + 17 * sz
            planter(x - 1, z - 1, x + 1, z + 1); tree(x, z, 1, 6, 3.1, "cherry_log", "cherry_leaves")
            bench(x - 4 * sx, z + 2 * sz, "south" if sz > 0 else "north")


# ================= Market =================
def market():
    disc(48, 152, 14.5, -1, -1, "polished_andesite", 0); disc(48, 152, 14.5, -1, -1, "spruce_planks", 6.5); disc(48, 152, 13.5, -1, -1, "stripped_spruce_log[axis=x]", 12.4)
    disc(48, 152, 6.5, -1, -1, "smooth_stone"); disc(48, 152, 4.4, -1, -1, "waxed_cut_copper", 3.5)
    goods = [("melon", "pumpkin", "hay_block"), ("blue_wool", "white_wool", "yellow_wool"), ("barrel[facing=up]", "composter[level=6]", "barrel[facing=up]"),
             ("amethyst_block", "waxed_copper_bulb[lit=true]", "glass"), ("decorated_pot", "flower_pot", "decorated_pot"), ("~pot", "~pot", "~pot"),
             ("bookshelf", "lectern[facing=south]", "cartography_table"), ("honeycomb_block", "bee_nest", "hay_block"), ("cyan_glazed_terracotta", "blue_glazed_terracotta", "white_glazed_terracotta"),
             ("fletching_table", "target", "barrel[facing=up]")]
    for a in range(10):
        x, z = 48 + round(10 * math.cos(a * math.pi / 5)), 152 + round(10 * math.sin(a * math.pi / 5))
        m = (TEAL, BRASS, "quartz", ROYAL)[a % 4]
        for dx, dz in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
            fill(x + dx, 0, z + dz, x + dx, 2, z + dz, "spruce_fence")
        hip(x - 1, z - 1, x + 1, z + 1, 3, m, rod=False)
        put(x, 3, z, "lantern[hanging=true]") if False else None
        north = z > 152                                                  # each stall opens toward the ring's middle
        zz = z - 1 if north else z + 1
        for k, dx in enumerate((-1, 0, 1)):
            if dx == 0:
                put(x, 0, zz, "barrel[facing=up]")
            back = z + 1 if north else z - 1
            soft(x + dx, 0, back, goods[a][k]); soft(x + dx, 1, back, "candle[candles=2,lit=true]") if dx == 0 and "pot" not in goods[a][k] and full_cube(goods[a][k]) else None
        put(x, 1, zz, "lantern"); soft(x - 1, 0, z, goods[a][0]); soft(x + 1, 0, z, goods[a][2])
    for x, z, side, at, trade, st in ((6, 132, "e", 138, "bakery", BRICKY), (6, 160, "e", 166, "smithy", ARMY), (70, 132, "w", 138, "apothecary", LIME), (70, 160, "w", 166, "bookshop", TIMBER)):
        x1 = 26 if x == 6 else 88
        house(x, z, x1, z + 12, side, at, [4, 4], st, trade=trade, awn=True, dormers=True, wide_door=2)
    for x, z in ((33, 140), (63, 140), (33, 164), (63, 164)):
        lamp(x, z, 4)
    tree(32, 152, 0, 5, 2.8, "oak_log", "oak_leaves"); tree(64, 152, 0, 5, 2.8, "oak_log", "oak_leaves")


# ================= Gardens and Homes =================
def homes():
    i = 0
    styles = [LIME, TIMBER, SAND, BRICKY, TIMBER2, LIME, SAND]
    for row_z, side in ((132, "s"), (164, "n")):
        for x in range(104, 186, 12):
            st = styles[(i * 3 + (side == "n")) % 7]
            house(x, row_z, x + 9, row_z + 8, side, x + 4, [4, 4] if i % 3 else [4, 4, 3], st, trade=("home", "study", "home")[i % 3], balcony=i % 2 == 0, dormers=False)
            gz = row_z + 11 if side == "s" else row_z - 3                  # a front garden
            planter(x + 7, gz, x + 8, gz)
            i += 1
    # the park: a lily pond with a lacrima spring, a gazebo, winding paths, beds and trees
    for x in range(130, 159):
        for z in range(145, 160):
            d = math.hypot((x - 144) / 1.35, z - 152)
            if d <= 8.6:
                put(x, -1, z, "grass_block"); n = noise(x, 7, z)
                if d > 4.6 and n < 30:
                    soft(x, 0, z, "~flower" if n < 14 else "short_grass")
    disc(144, 152, 4.4, -2, -2, "sea_lantern"); disc(144, 152, 4.4, -1, -1, "smooth_quartz"); disc(144, 152, 3.4, -1, -1, "water")
    disc(144, 152, 4.4, 0, 0, "air"); disc(144, 152, 4.4, 0, 0, "quartz_slab[type=bottom]", 3.4)
    put(144, -1, 152, "chiseled_quartz_block"); put(144, 0, 152, "sea_lantern"); put(144, 1, 152, "air")
    for x, z in ((142, 150), (146, 154), (145, 150)):
        put(x, 0, z, "lily_pad")
    for x in range(131, 158):
        if not (138 <= x <= 150):
            put(x, -1, 152, "~pave"); put(x, 0, 152, "air")
    for z in range(143, 162):
        if not (147 <= z <= 157):
            put(144, -1, z, "~pave"); put(144, 0, z, "air"); put(143, -1, z, "~pave"); put(143, 0, z, "air")
    for x, z in ((134, 147), (154, 147), (134, 157), (154, 157)):
        tree(x, z, 0, 5, 2.7, "cherry_log", "cherry_leaves")
    for x, z, d in ((139, 146, "north"), (149, 146, "north"), (139, 158, "south"), (149, 158, "south")):
        bench(x, z, d)
    for x, z in ((131, 151), (157, 151)):
        lamp(x, z, 4)
    for dx in (-2, 2):                                                   # a gazebo over the west path
        for dz in (-2, 2):
            fill(126 + dx, 0, 152 + dz, 126 + dx, 2, 152 + dz, "quartz_pillar")
    fill(124, -1, 150, 128, -1, 154, "polished_diorite"); ringwall(124, 3, 150, 128, 3, 154, "smooth_quartz"); hip(124, 150, 128, 154, 4, TEAL); put(126, 5, 152, "sea_lantern"); put(126, 4, 152, "lantern[hanging=true]")


# ================= Gate square, stables, vehicle yard =================
def gate_square():
    house(20, 178, 50, 186, "n", 34, [5], TIMBER2, furnish_it=False, chim=False, windows=True, wide_door=3)
    r = Room(21, 179, 49, 185, 0, 5, "n"); r.keep(32, 179, 38, 181)
    for x in range(22, 49, 4):                                            # stalls with straw, troughs and tack
        if 31 <= x <= 38:
            continue
        fill(x + 3, 0, 182, x + 3, 1, 185, "spruce_fence"); put(x, 0, 185, "hay_block"); put(x + 1, 0, 185, "water_cauldron[level=3]"); fill(x, 0, 182, x + 1, 0, 182, "spruce_fence"); put(x + 2, 0, 182, "spruce_fence_gate[facing=north]")
    for x in range(21, 50):
        for z in range(179, 186):
            put(x, -1, z, "packed_mud" if noise(x, 2, z) < 60 else "coarse_dirt")
    r.line([CRATES, TOOLS, LARDER], ["west", "east"]); r.beams("dark_oak", 4)
    for f in faces(140, 178, 176, 186):                                   # the vehicle yard
        for t in range(f.a, f.b + 1):
            x, z = f.at(t, 0)
            if 156 <= x <= 160 and z == 178:
                continue
            put(x, 0, z, "stone_bricks" if (t - f.a) % 6 == 0 else "stone_brick_wall")
            if (t - f.a) % 6 == 0:
                put(x, 1, z, "stone_brick_wall"); put(x, 2, z, "lantern")
            else:
                put(x, 1, z, "iron_bars")
    for x in range(141, 176):
        for z in range(179, 186):
            put(x, -1, z, "yellow_terracotta" if x % 9 == 6 else "gray_concrete" if noise(x, 1, z) < 85 else "light_gray_concrete")
    for x in (145, 154, 163, 172):
        put(x, 0, 185, "waxed_copper_block"); put(x, 1, 185, "waxed_copper_bulb[lit=true]")


# ================= Undercity =================
def undercity():
    # a brick-vaulted tunnel: ribs, a channel of old conduit, niches and drips
    for z in range(99, 178):
        for x in range(92, 101):
            for y in range(-10, -4):
                edge = x in (92, 100) or y in (-10, -5) or (x in (93, 99) and y == -6)
                put(x, y, z, "~slate" if edge else "air")
        for x in (93, 99):
            put(x, -9, z, "polished_deepslate_stairs[facing=%s]" % ("west" if x == 93 else "east")) if z % 2 and not (133 <= z <= 147) else None
        put(96, -10, z, "sea_lantern" if z % 7 == 0 else "waxed_oxidized_cut_copper"); put(95, -10, z, "waxed_oxidized_cut_copper")
        if z % 6 == 0:
            for x in (93, 99):
                fill(x, -9, z, x, -7, z, "polished_basalt[axis=y]")
            put(94, -6, z, "deepslate_brick_stairs[facing=west,half=top]"); put(98, -6, z, "deepslate_brick_stairs[facing=east,half=top]")
        if z % 12 == 3:
            put(96, -6, z, "soul_lantern[hanging=true]")
        if noise(z, 4, 1) < 18:
            put(94, -6, z, "cobweb")
    # the vault: the black market
    fill(88, -11, 132, 104, -4, 148, "~slate"); air(90, -9, 134, 102, -5, 146)
    for x in range(90, 103):
        for z in range(134, 147):
            put(x, -10, z, "polished_deepslate" if (x + z) % 2 else "deepslate_tiles")
    fill(95, -10, 134, 96, -10, 146, "waxed_oxidized_cut_copper")
    for x in (92, 100):
        for z in (136, 144):
            fill(x, -9, z, x, -5, z, "polished_basalt[axis=y]")
    for z0_, m in ((134, "north"), (146, "south")):
        air(94, -9, z0_ - (1 if m == "north" else -1), 98, -7, z0_ - (2 if m == "north" else -2))
    r = Room(90, 134, 102, 146, -9, 5, "s"); r.keep(93, 134, 99, 146)
    r.line([CRATES, GEMS, KEGS, POTIONS, CRATES, bookcase(2), GEMS, MAPS, KEGS], ["west", "east"])
    for x0_, c in ((91, "purple"), (100, "gray")):
        fill(x0_, -6, 139, x0_ + 1, -6, 141, f"{c}_wool")
    for x, z in ((94, 137), (98, 137), (94, 143), (98, 143)):
        put(x, -5, z, "soul_lantern[hanging=true]")
    fill(95, -9, 141, 97, -9, 141, "dark_oak_slab[type=top]"); put(95, -8, 141, "soul_lantern"); put(97, -8, 141, "candle[candles=3,lit=true]")
    air(96, -4, 140, 96, -2, 140); put(96, -5, 140, "air"); put(96, -1, 140, "iron_bars")
    # the way down beside the avenue
    for i in range(9):
        z, y = 160 + i, -1 - i
        fill(103, y - 1, z, 107, y - 1, z, "~slate"); fill(103, y, z, 103, -1, z, "~slate"); fill(107, y, z, 107, -1, z, "~slate")
        fill(104, y, z, 106, y, z, "polished_deepslate_stairs[facing=north]")
        air(104, y + 1, z, 106, max(y + 3, 2), z)
        if i % 3 == 2:
            put(103, y + 3, z, "sea_lantern")
    fill(98, -10, 168, 107, -10, 172, "polished_deepslate"); fill(98, -9, 168, 107, -5, 172, "~slate")
    air(99, -9, 169, 106, -6, 171); air(104, -9, 168, 106, -6, 168); air(97, -9, 169, 100, -7, 171)
    put(105, -5, 170, "sea_lantern"); put(101, -6, 170, "soul_lantern[hanging=true]")
    for x in (103, 107):
        fill(x, 0, 160, x, 0, 169, "polished_blackstone_wall"); put(x, 0, 159, "polished_blackstone"); put(x, 1, 159, "lantern")
        put(x, 0, 169, "polished_blackstone"); put(x, 1, 169, "lantern")
    fill(104, 0, 169, 106, 0, 169, "polished_blackstone_wall"); air(104, 0, 159, 106, 2, 159)


# ================= Infill =================
occupied = [[False] * N for _ in range(N)]


def mark(x0, z0, x1, z1, pad=0):
    for x in range(max(0, x0 - pad), min(N - 1, x1 + pad) + 1):
        for z in range(max(0, z0 - pad), min(N - 1, z1 + pad) + 1):
            occupied[x][z] = True


def mark_circle(cx, cz, r):
    for x in range(max(0, cx - r), min(N - 1, cx + r) + 1):
        for z in range(max(0, cz - r), min(N - 1, cz + r) + 1):
            if math.hypot(x - cx, z - cz) <= r:
                occupied[x][z] = True


def pocket(x, z, i):
    """A small corner of life: eight kinds, in turn."""
    k = i % 8
    if k in (0, 4):
        planter(x, z, x + 1, z + 1); tree(x, z, 1, 4, 2.1, *(("birch_log", "birch_leaves") if k else ("cherry_log", "cherry_leaves")))
    elif k == 1:                                                         # a well
        ringwall(x - 1, 0, z - 1, x + 1, 0, z + 1, "stone_bricks"); put(x, 0, z, "water_cauldron[level=3]")
        for dx in (-1, 1):
            fill(x + dx, 1, z, x + dx, 2, z, "spruce_fence")
        fill(x - 1, 3, z, x + 1, 3, z, "spruce_slab[type=bottom]"); put(x, 2, z, "lantern[hanging=true]")
    elif k == 2:                                                         # a handcart of goods
        for dz in (-1, 1):
            put(x - 1, 0, z + dz, "spruce_trapdoor[facing=%s,open=true]" % ("north" if dz < 0 else "south")); put(x + 1, 0, z + dz, "spruce_trapdoor[facing=%s,open=true]" % ("north" if dz < 0 else "south"))
        fill(x - 1, 0, z, x + 1, 0, z, "stripped_spruce_log[axis=x]"); put(x - 1, 1, z, "hay_block[axis=x]"); put(x, 1, z, "barrel[facing=up]"); put(x, 2, z, "lantern"); put(x + 2, 0, z, "spruce_fence")
    elif k == 3:                                                         # crates waiting to be moved
        put(x, 0, z, "barrel[facing=up]"); put(x + 1, 0, z, "barrel[facing=south]"); put(x, 1, z, "barrel[facing=east]"); put(x, 0, z + 1, "spruce_planks"); put(x, 1, z + 1, "lantern"); put(x + 1, 0, z + 1, "decorated_pot")
    elif k == 5:                                                         # a lacrima obelisk
        ringwall(x - 1, 0, z - 1, x + 1, 0, z + 1, "quartz_slab[type=bottom]"); put(x, 0, z, "chiseled_quartz_block"); put(x, 1, z, "quartz_pillar"); put(x, 2, z, "sea_lantern"); put(x, 3, z, "waxed_cut_copper"); put(x, 4, z, "end_rod[facing=up]")
    elif k == 6:                                                         # a kitchen garden
        fill(x, -1, z, x + 1, -1, z + 1, "coarse_dirt"); ringwall(x - 1, 0, z - 1, x + 2, 0, z + 2, "spruce_trapdoor[half=bottom]"); fill(x, 0, z, x + 1, 0, z + 1, "moss_block")
        put(x, 1, z, "azalea"); put(x + 1, 1, z + 1, "fern"); put(x + 1, 1, z, "~flower"); put(x, 1, z + 1, "pumpkin")
    else:
        bench(x, z + 1, "south"); lamp(x, z - 1, 3)


def infill():
    """Rows of smaller buildings with lanes between them, packed into whatever ground is left."""
    rng = random.Random(2126)
    for x, y, z in list(grid):
        if y >= 0 and 0 <= x < N and 0 <= z < N and grid[x, y, z] != "air":
            mark(x, z, x, z, 1)
    mark(0, 0, N - 1, 4); mark(0, N - 5, N - 1, N - 1); mark(0, 0, 4, N - 1); mark(N - 5, 0, N - 1, N - 1)
    mark(87, 0, 104, N - 1); mark(0, 87, N - 1, 104); mark_circle(96, 96, 25)
    mark(68, 31, 124, 51); mark(118, 34, 139, 62); mark(12, 86, 62, 106); mark_circle(48, 152, 17); mark(122, 143, 160, 161)
    mark(66, 174, 126, N - 1); mark(50, 27, 70, 48); mark(100, 157, 108, 172); mark(153, 100, 160, 110)

    def free(x0, z0, x1, z1):
        return x0 >= 0 and z0 >= 0 and x1 < N and z1 < N and all(not occupied[x][z] for x in range(x0, x1 + 1) for z in range(z0, z1 + 1))
    styles = [LIME, TIMBER, SAND, BRICKY, TIMBER2]
    trades = ["tavern", "tailor", "home", "mapmaker", "home", "grocer", "fletcher", "study", "jeweller", "home", "florist", "smithy", "home", "bakery", "bookshop", "apothecary"]
    count = 0
    for zx0, zz0, zx1, zz1 in [(5, 5, 86, 86), (105, 5, 186, 86), (5, 105, 86, 186), (105, 105, 186, 186)]:
        z = zz0
        while z + 6 <= zz1:
            depth = rng.randint(8, 10)
            x, placed = zx0, False
            while x + 6 <= zx1:
                w = rng.randint(8, 13)
                x1, z1 = min(x + w - 1, zx1), min(z + depth - 1, zz1)
                while x1 - x >= 6 and not free(x - 1, z - 1, x1 + 1, min(z1 + 3, N - 1)):
                    x1 -= 1
                if x1 - x >= 6 and z1 - z >= 6 and free(x - 1, z - 1, x1 + 1, min(z1 + 3, N - 1)):
                    st, trade = styles[(count * 2 + rng.randint(0, 1)) % 5], trades[count % len(trades)]
                    small = x1 - x <= 8
                    tower = small and rng.random() < .3
                    heights = [4, 4, 4] if tower else [4, 4] if rng.random() < .75 else [4, 3, 3]
                    till = TRADES[trade][4]
                    house(x, z, x1, z1, "s", (x + x1) // 2, heights, st, trade=trade, roof="spire" if tower else "gable", rng=rng, awn=till, balcony=not till and rng.random() < .5,
                          dormers=(x1 - x) >= 10, chim=not tower)
                    mark(x - 1, z - 1, x1 + 1, z1 + 1, 1)
                    count += 1
                    placed = True
                    x = x1 + rng.randint(3, 4)
                else:
                    x += 1
            if placed:
                lz0, lz1 = min(z + depth + 1, zz1), min(z + depth + 3, zz1)
                for lz in range(lz0, lz1 + 1):
                    for lx in range(zx0, zx1 + 1):
                        if not occupied[lx][lz]:
                            put(lx, -1, lz, "~pave" if lz != lz0 + 1 else "stone_bricks")
                mark(zx0, lz0, zx1, lz1)
                z += depth + 4
            else:
                z += 1
    print(f"infill: {count} buildings")
    # what's left: pocket gardens
    pockets = 0
    for x in range(6, N - 9, 3):
        for z in range(6, N - 9, 3):
            if free(x - 1, z - 1, x + 3, z + 3):
                pocket(x, z, pockets); mark(x - 1, z - 1, x + 3, z + 3, 1)
                pockets += 1
    print(f"pocket gardens: {pockets}")


# ---- The Spire Climb (Brad, Dec 21: "parkour going above everything"; Dec 25: "fix and harden it, also add checkpoints") ----
# An original hard course in nine short sections with a checkpoint after each of the first eight: up beside the
# forecourt, across the palace front, out over the west wing, back to the third tier, round the spire and off its top to
# a gold finish at y 48. A move is (kind, x, y, z, ...); y is the block you stand ON.
# - The start pad is more than 32 blocks from the forecourt's centre, so reaching it doesn't wake the Chief of Staff.
# - The course keeps clear of the roofs you can walk on (the wing's ridge, the tiers), so they don't bypass a jump.
# - check_course() only measures. The real check is SpireClimbTest: it plays every jump with Minecraft's movement and
#   fails on one that can't be made. Run it after any change here.
PK_STEP, PK_PAD, PK_MID, PK_CEIL = "sea_lantern", "calcite", "gold_block", "waxed_cut_copper"
COURSE = [
    # 1: up from the street, by the west side of the forecourt
    ("pad", 62, 0, 42, "spire_start"),
    ("step", 58, 1, 42),                      # a warm-up: 2 gap, up 1
    ("step", 54, 1, 40),                      # 3 gap
    ("bars", 54, 2, 37),
    ("ladder", 57, 4, 36, 9, "west", 0),
    ("top", 58, 9, 36),
    ("pad", 62, 10, 38, "spire_cp1"),
    # 2: along the forecourt's edge, too far out to cut across the roofs
    ("step", 67, 10, 38), ("ceil", 67, 13, 38),
    ("step", 71, 10, 38),                     # head hitter, 3 gap
    ("step", 71, 11, 42),                     # 3 gap, up 1
    ("bars", 74, 12, 40),
    ("pad", 76, 13, 37, "spire_cp2"),
    # 3: across the palace front, up to the second tier
    ("trap", 82, 13, 37),                     # 4 gap
    ("fence", 86, 12, 37),                    # 3 gap onto a post
    ("step", 86, 13, 33),                     # 3 gap off it, up
    ("ladder", 89, 15, 32, 21, "west", 14),
    ("top", 90, 21, 32),
    ("roof", 90, 20, 27, 86, 25, 94, 27),     # 4 gap, down 1
    ("pad", 81, 20, 17, "spire_cp3"),
    # 4: out over the west wing
    ("step", 74, 21, 17),                     # 3 gap, up 1
    ("fence", 70, 21, 17),                    # 3 gap onto a post
    ("step", 67, 22, 17),
    ("wall", 65, 23, 12, 26, 17),             # the neo wall: x 65, z 12..17; bow out round its end at z 18
    ("step", 63, 22, 17),                     # the hardest jump here; a longer wall makes it impossible
    ("ladder", 60, 24, 17, 30, "east", 23),
    ("top", 59, 30, 17),
    ("pad", 60, 30, 12, "spire_cp4"),
    # 5: back to the third tier, high over the wing
    ("step", 66, 30, 12), ("ceil", 66, 33, 12),   # 4 gap
    ("step", 70, 30, 12),                     # head hitter, 3 gap
    ("trap", 74, 30, 12),
    ("fence", 78, 29, 12),                    # 3 gap onto a post
    ("bars", 81, 30, 14),
    ("roof", 86, 28, 14, 86, 13, 86, 23),     # 4 gap down onto the brass edge
    ("pad", 89, 29, 15, "spire_cp5"),
    # 6: the spire's west face
    ("ladder", 93, 31, 18, 34, "west", None),
    ("step", 90, 34, 18), ("ceil", 90, 37, 18),   # jump back off the ladder's top, under a head hitter
    ("step", 86, 34, 18),                     # 3 gap
    ("step", 86, 35, 14),                     # 3 gap, up 1
    ("pad", 86, 35, 9, "spire_cp6"),
    # 7: back to the spire's north face and up onto the glass rim
    ("fence", 91, 35, 9),                     # 3 gap onto a post
    ("step", 91, 36, 13),                     # 3 gap off it, up
    ("ladder", 95, 37, 15, 40, "north", None),
    ("rim", 95, 40, 16, 94, 20, 98, 20),
    ("pad", 98, 40, 24, "spire_cp7"),
    # 8: back round to the core
    ("step", 93, 41, 24), ("ceil", 93, 44, 24),   # 3 gap, up 1
    ("step", 89, 41, 24),                     # head hitter, 3 gap
    ("fence", 89, 41, 20),                    # 3 gap onto a post
    ("step", 91, 42, 18),
    ("ladder", 94, 44, 18, 46, "west", None),
    ("core", 95, 46, 18, 95, 17, 97, 19),
    ("pad", 96, 46, 13, "spire_cp8"),
    # 9: off the top of the city
    ("step", 102, 46, 13),                    # 4 gap
    ("fence", 102, 46, 17),                   # 3 gap onto a post
    ("finish", 107, 47, 17, "spire_finish"),  # 2 gap off it onto the gold
]
PK_SPOTS = {}
LADDER_BACK = {"east": (-1, 0), "west": (1, 0), "south": (0, -1), "north": (0, 1)}


def stand(m):
    """Where a runner can stand after move `m`: [x0, z0, x1, z1, feet y]."""
    k, x, y, z = m[:4]
    if k in ("pad", "finish"):
        return [x - 1, z - 1, x + 2, z + 2, y + 1]
    if k == "fence":
        return [x + .375, z + .375, x + .625, z + .625, y + 1.5]
    if k == "bars":
        return [x + .4375, z + .4375, x + .5625, z + .5625, y + 1]
    if k == "trap":
        return [x, z, x + 1, z + 1, y + .1875]
    if k in ("roof", "rim", "core"):
        return [m[4], m[5], m[6] + 1, m[7] + 1, y + 1]
    if k == "ladder":                          # on top of the ladder, against its wall
        dx, dz = LADDER_BACK[m[5]]
        thin = 3 / 16
        return [x + (1 - thin if dx > 0 else 0), z + (1 - thin if dz > 0 else 0),
                x + (thin if dx < 0 else 1), z + (thin if dz < 0 else 1), m[4] + 1]
    return [x, z, x + 1, z + 1, y + 1]


def course_jumps():
    """The jumps for SpireClimbTest: stage, name, where from, where to (or the ladder to catch: x, z, y0, y1)."""
    jumps, stage, prev = [], 1, None
    for m in COURSE:
        if m[0] in ("ceil", "wall"):
            continue
        k = m[0]
        climb = prev and prev[0] == "ladder" and k in ("top", "rim", "core")
        walk = prev and prev[0] == "roof" and k == "pad"
        if prev and not climb and not walk:
            j = {"stage": stage, "name": f"{prev[0]} to {k} at {m[1]},{m[2]},{m[3]}", "from": stand(prev)}
            if k == "ladder":
                j["ladder"] = [m[1], m[3], m[2], m[4]]
            else:
                j["to"] = stand(m)
            jumps.append(j)
        if k == "pad" and prev:
            stage += 1
        prev = m
    return jumps


def clear_course():
    """Takes away any decoration in the climb's airspace: round every stand, and along every jump. The tiers and the spire
    it lands on (`core`) stay."""
    gone = 0

    def sweep(cx, cz, y0, y1, r):
        n = 0
        R = int(r + 1)
        for x in range(int(cx) - R, int(cx) + R + 1):
            for z in range(int(cz) - R, int(cz) + R + 1):
                if math.hypot(x + .5 - cx, z + .5 - cz) > r:
                    continue
                for y in range(y0, y1 + 1):
                    if y >= 0 and (x, y, z) not in core and get(x, y, z):
                        put(x, y, z, "air"); n += 1
        return n
    for j in course_jumps():
        a = j["from"]
        b = j.get("to") or [j["ladder"][0], j["ladder"][1], j["ladder"][0] + 1, j["ladder"][1] + 1, j["ladder"][2]]
        bx, bz = max(a[0], min(a[2], (b[0] + b[2]) / 2)), max(a[1], min(a[3], (b[1] + b[3]) / 2))
        ex, ez = max(b[0], min(b[2], bx)), max(b[1], min(b[3], bz))
        lo, hi = int(min(a[4], b[4])), int(max(a[4], b[4])) + 3
        for i in range(9):
            gone += sweep(bx + (ex - bx) * i / 8, bz + (ez - bz) * i / 8, lo, hi, 2.6)
    for m in COURSE:                                                   # ledges beside the climb would be shortcuts
        if m[0] in ("ceil", "wall", "roof", "rim", "core"):
            continue
        top = m[4] if m[0] == "ladder" else m[2]
        gone += sweep(m[1] + .5, m[3] + .5, m[2] if m[0] != "pad" or m[2] else 1, top + 3, 3.2)
    print(f"cleared {gone} blocks of decoration out of the climb's way")


def spire_climb():
    for m in COURSE:
        k, x, y, z = m[:4]
        if k in ("step", "top"):
            put(x, y, z, PK_STEP)
        elif k == "fence":
            put(x, y, z, "spruce_fence")
        elif k == "trap":
            put(x, y, z, "spruce_trapdoor[half=bottom,open=false]")
        elif k == "bars":
            put(x, y, z, "iron_bars")
        elif k == "ceil":
            put(x, y, z, PK_CEIL)
        elif k == "wall":
            fill(x, y, z, x, m[4], m[5], "calcite"); fill(x, m[4] + 1, z, x, m[4] + 1, m[5], "gold_block")
        elif k in ("pad", "finish"):
            fill(x - 1, y, z - 1, x + 1, y, z + 1, "gold_block" if k == "finish" else PK_PAD)
            put(x, y, z, "sea_lantern" if k == "finish" else PK_MID)
            name = m[4]
            PK_SPOTS[name] = [x, y + 1, z]
            put(x, y + 1, z, "arcaneguilds:parkour_start" if name == "spire_start" else "arcaneguilds:parkour_finish" if k == "finish"
                else f"arcaneguilds:parkour_checkpoint[stage={name[-1]}]")
        elif k == "ladder":
            y1, facing, pillar = m[4], m[5], m[6]
            if pillar is not None:            # a free-standing pillar behind the ladder
                dx, dz = LADDER_BACK[facing]
                fill(x + dx, pillar, z + dz, x + dx, y1, z + dz, "quartz_pillar")
            fill(x, y, z, x, y1, z, f"ladder[facing={facing}]")
    x, z = COURSE[0][1], COURSE[0][3]                                   # the start points at the first jump: a gold arrow, west
    for dx, dz in ((-1, 0), (0, -1), (0, 1)):
        put(x + dx, 0, z + dz, "gold_block")
    for dx, dz in ((-3, 0), (-2, 0), (-2, -1), (-2, 1), (-1, -2), (-1, 2)):
        put(x + dx, -1, z + dz, "sea_lantern")
    PK_SPOTS["spire_board"] = [62, 0, 45]
    fx, fy, fz = next(m[1:4] for m in COURSE if m[0] == "finish")       # the finish: a railed gold deck, open to the west
    fill(fx - 1, fy, fz - 2, fx + 2, fy, fz + 2, "gold_block"); put(fx, fy, fz, "sea_lantern")
    for zz in (fz - 2, fz + 2):
        fill(fx - 1, fy + 1, zz, fx + 2, fy + 1, zz, "polished_blackstone_wall")
    fill(fx + 2, fy + 1, fz - 1, fx + 2, fy + 1, fz + 1, "polished_blackstone_wall")


def check_course():
    """Fails if a landing has no headroom. Whether each jump can be made is SpireClimbTest's job."""
    for k, x, y, z, *_ in (m for m in COURSE if m[0] not in ("ceil", "wall", "ladder")):
        for dy in (1, 2):
            got = get(x, y + dy, z)
            if got and "ladder" not in got and "parkour_" not in got:
                raise SystemExit(f"Spire Climb: {k} at {x},{y},{z} has {got} at y {y + dy}")
    print(f"Spire Climb: {len(course_jumps())} jumps")


streets()
city_walls(); gate()
wings(); palace(); forecourt()
prison(); hangar()
barracks(); watchtower()
works(); plaza(); market(); homes(); gate_square(); undercity()
avenue_furniture()
infill()
hold(base)
print("lights added in dark corners:", light_up(base))
clear_course(); spire_climb(); check_course()
hold(base)
finish(base)


def base_air(x, y, z):
    return base(x, y, z) is None


boxes = pack(base_air)
top = max(b[4] for b in boxes if b[6] != "air")
palette = sorted({b[6] for b in boxes})
index = {b: i for i, b in enumerate(palette)}
with open(PATH) as f:
    layout = json.load(f)
layout["_comment"] = ("Edolas Royal City, step E2.1 (docs/terraforming/edolas/ROYAL_CITY.md), written by tools/art/edolas/make_royal_city.py. Positions are local: "
                      "x and z from the north-west inner corner of the walls, y from street level. A box is two corners and a palette index; "
                      "raise version to re-place the city on live servers.")
layout["version"] = VERSION
layout["spots"].update({"hangar": [162, 0, 48], "black_market": [96, -9, 143], "undercity_stairs": [105, 0, 158], "park": [144, 1, 152], "works_hall": [156, 0, 78]})
layout["spots"].update(PK_SPOTS)
for k in ("course", "palette", "boxes"):
    layout.pop(k, None)
rows = ",\n".join("    " + json.dumps(b[:6] + [index[b[6]]], separators=(",", ":")) for b in boxes)
text = json.dumps(layout, indent=2)[:-2]
text += ',\n  "course": [\n' + ",\n".join("    " + json.dumps(j) for j in course_jumps()) + "\n  ]"
text += ',\n  "palette": ' + json.dumps([b if ":" in b else "minecraft:" + b for b in palette]) + ',\n  "boxes": [\n' + rows + "\n  ]\n}\n"
with open(PATH, "w", newline="\n") as f:
    f.write(text)
print(f"{len(boxes)} boxes, {len(palette)} block states, {sum((b[3]-b[0]+1)*(b[4]-b[1]+1)*(b[5]-b[2]+1) for b in boxes):,} blocks, top y {top} -> {PATH}")
