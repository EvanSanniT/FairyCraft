"""Writes the Royal City's Phase B blockout into data/arcaneguilds/edolas/royal_city.json (step E2.1).

Original design (docs/terraforming/edolas/ROYAL_CITY.md): a walled "lacrima city" of pale stone with Royal Army blue
and brass roofs. Every building here is a plain box shape; Phase D adds the detail. The mod places the boxes after
the groundwork (RoyalCity), in order, so later boxes cut doors and windows into earlier ones.

Coordinates are local: x and z from the north-west inner corner of the walls (0..191), y from street level (0 is the
first block above the paving). Each box is [x0, y0, z0, x1, y1, z1, block, mode], corners included, with mode:
  fill   every block            shell  sides and top (a building with the street as its floor)
  walls  the four sides only    air    clear it (doors, windows, tunnels)

Run from the repo root:  python3 tools/art/edolas/make_royal_city.py
"""
import json
import math
import os

PATH = "common/src/main/resources/data/arcaneguilds/edolas/royal_city.json"
VERSION = 6          # raise to re-place the city on live servers

boxes = []


def box(x0, y0, z0, x1, y1, z1, block, mode="fill"):
    boxes.append([min(x0, x1), min(y0, y1), min(z0, z1), max(x0, x1), max(y0, y1), max(z0, z1), block, mode])


def air(x0, y0, z0, x1, y1, z1):
    box(x0, y0, z0, x1, y1, z1, "minecraft:air", "air")


ROOF_STAIRS = {
    "minecraft:blue_terracotta": "minecraft:dark_prismarine_stairs",          # Royal blue
    "minecraft:cyan_terracotta": "minecraft:waxed_oxidized_cut_copper_stairs",  # lacrima-teal patina
    "minecraft:light_blue_terracotta": "minecraft:waxed_weathered_cut_copper_stairs",
    "minecraft:waxed_cut_copper": "minecraft:waxed_cut_copper_stairs",          # brass
    "minecraft:deepslate_tiles": "minecraft:deepslate_tile_stairs",
    "minecraft:smooth_stone": "minecraft:stone_brick_stairs",
}
ROOF_RIDGE = {
    "minecraft:dark_prismarine_stairs": "minecraft:dark_prismarine",
    "minecraft:waxed_oxidized_cut_copper_stairs": "minecraft:waxed_oxidized_cut_copper",
    "minecraft:waxed_weathered_cut_copper_stairs": "minecraft:waxed_weathered_cut_copper",
    "minecraft:waxed_cut_copper_stairs": "minecraft:waxed_cut_copper",
    "minecraft:deepslate_tile_stairs": "minecraft:deepslate_tiles",
    "minecraft:stone_brick_stairs": "minecraft:stone_bricks",
}
BASE = "minecraft:polished_andesite"
SILL = "minecraft:spruce_trapdoor[half=top,facing={f}]"
FLAT_ROOF = {"minecraft:waxed_cut_copper"}      # hangars and halls keep a flat brass roof


def gable(x0, z0, x1, z1, y, stairs, wall):
    """A pitched roof of stair blocks over the box x0..x1, z0..z1 starting at height y, with a 1-block eave all round.
    The ridge runs along the longer side; the gable ends are filled with `wall`. Returns the ridge height."""
    along_x = (x1 - x0) >= (z1 - z0)
    ridge = ROOF_RIDGE.get(stairs, stairs.replace("_stairs", ""))
    k = 0
    while True:
        if along_x:
            a, b = z0 - 1 + k, z1 + 1 - k
            if a > b:
                break
            if a == b or a + 1 == b:
                box(x0 - 1, y + k, a, x1 + 1, y + k, b, ridge)
                break
            box(x0 - 1, y + k, a, x1 + 1, y + k, a, stairs + "[facing=south]")
            box(x0 - 1, y + k, b, x1 + 1, y + k, b, stairs + "[facing=north]")
            if b - a >= 3:
                box(x0, y + k, a + 1, x0, y + k, b - 1, wall)
                box(x1, y + k, a + 1, x1, y + k, b - 1, wall)
        else:
            a, b = x0 - 1 + k, x1 + 1 - k
            if a > b:
                break
            if a == b or a + 1 == b:
                box(a, y + k, z0 - 1, b, y + k, z1 + 1, ridge)
                break
            box(a, y + k, z0 - 1, a, y + k, z1 + 1, stairs + "[facing=east]")
            box(b, y + k, z0 - 1, b, y + k, z1 + 1, stairs + "[facing=west]")
            if b - a >= 3:
                box(a + 1, y + k, z0, b - 1, y + k, z0, wall)
                box(a + 1, y + k, z1, b - 1, y + k, z1, wall)
        k += 1
    return y + k


def windows_on(x0, z0, x1, z1, y, sill=True, step=4):
    """Windows two high at height y on all four walls, every `step` blocks, with a sill under each."""
    for x in range(x0 + 2, x1 - 1, step):
        box(x, y, z0, x, y + 1, z0, "minecraft:light_blue_stained_glass")
        box(x, y, z1, x, y + 1, z1, "minecraft:light_blue_stained_glass")
        if sill:
            box(x, y - 1, z0 - 1, x, y - 1, z0 - 1, SILL.format(f="north"))
            box(x, y - 1, z1 + 1, x, y - 1, z1 + 1, SILL.format(f="south"))
    for z in range(z0 + 2, z1 - 1, step):
        box(x0, y, z, x0, y + 1, z, "minecraft:light_blue_stained_glass")
        box(x1, y, z, x1, y + 1, z, "minecraft:light_blue_stained_glass")
        if sill:
            box(x0 - 1, y - 1, z, x0 - 1, y - 1, z, SILL.format(f="west"))
            box(x1 + 1, y - 1, z, x1 + 1, y - 1, z, SILL.format(f="east"))


def building(x0, z0, x1, z1, h, wall, roof, trim="minecraft:waxed_cut_copper", door=None, windows=True,
             upper=None, chimney=False, balcony=False, arcade=False, overhang=True, floors=True, furnish=True):
    """A layered building standing on the street:
    - a polished andesite base course, then `wall` up to the first floor (4 high);
    - a `trim` band at the first floor, and above it the upper storey in `upper` (default calcite), jutting out one
      block over the door side when `overhang` is on;
    - windows two high on each storey with spruce sills;
    - a pitched stair roof with eaves in the colour of `roof` (flat brass caps stay flat), a chimney if asked;
    - a door 3 wide (or an open arcade along the door side), and a balcony over the door if the front is wide enough.
    door is (side, at): side n/s/e/w, `at` the x (n/s) or z (e/w) of its middle."""
    upper = upper or ("minecraft:calcite" if wall != "minecraft:calcite" else "minecraft:white_terracotta")
    side = door[0] if door else None
    if h >= 7 and not floors:                                     # one tall storey (the hangar, the Works hall)
        box(x0, 0, z0, x1, 0, z1, BASE, "walls")
        box(x0, 1, z0, x1, h - 2, z1, wall, "walls")
        box(x0, h - 1, z0, x1, h - 1, z1, trim, "walls")
        if windows:
            windows_on(x0, z0, x1, z1, 2)
            windows_on(x0, z0, x1, z1, h - 5, step=6)
        top = h
        ux0, uz0, ux1, uz1 = x0, z0, x1, z1
    elif h < 7:                                                   # a one-storey building: base, walls, band, roof
        box(x0, 0, z0, x1, 0, z1, BASE, "walls")
        box(x0, 1, z0, x1, h - 2, z1, wall, "walls")
        box(x0, h - 1, z0, x1, h - 1, z1, trim, "shell")
        if windows:
            windows_on(x0, z0, x1, z1, 2)
        top = h
        ux0, uz0, ux1, uz1 = x0, z0, x1, z1
    else:
        f = 4
        box(x0, 0, z0, x1, 0, z1, BASE, "walls")
        box(x0, 1, z0, x1, f - 1, z1, wall, "walls")
        ux0, uz0, ux1, uz1 = x0, z0, x1, z1
        if overhang and side:
            if side == "n": uz0 -= 1
            if side == "s": uz1 += 1
            if side == "w": ux0 -= 1
            if side == "e": ux1 += 1
        box(ux0, f, uz0, ux1, f, uz1, trim, "shell")              # the band, which is also the upper floor
        box(ux0, f + 1, uz0, ux1, h - 1, uz1, upper, "walls")
        if windows:
            windows_on(x0, z0, x1, z1, 2)
            windows_on(ux0, uz0, ux1, uz1, f + 2)
        box(ux0, h - 1, uz0, ux1, h - 1, uz1, trim, "walls")      # a cornice under the eaves
        top = h
    if roof in FLAT_ROOF or (ux1 - ux0) > 30 or (uz1 - uz0) > 30:
        box(ux0, top, uz0, ux1, top, uz1, roof if roof in FLAT_ROOF else ROOF_RIDGE.get(ROOF_STAIRS.get(roof, ""), roof))
        box(ux0, top + 1, uz0, ux1, top + 1, uz1, "minecraft:polished_andesite_slab", "walls")   # a parapet
        ridge = top + 1
    else:
        stairs = ROOF_STAIRS.get(roof, "minecraft:dark_prismarine_stairs")
        ridge = gable(ux0, uz0, ux1, uz1, top, stairs, upper)
    if chimney:
        cx, cz = (ux1 - 2, uz0 + 2) if (ux1 - ux0) >= (uz1 - uz0) else (ux0 + 2, uz1 - 2)
        box(cx, top, cz, cx, ridge + 1, cz, "minecraft:bricks")
        box(cx, ridge + 2, cz, cx, ridge + 2, cz, "minecraft:campfire[lit=true,signal_fire=false]")
    if door:
        at = door[1]
        if arcade:                                                # an open arcade: pillars every third block
            if side in "ns":
                z = z0 if side == "n" else z1
                for x in range(x0 + 1, x1):
                    if (x - x0) % 3:
                        air(x, 0, z, x, 2, z)
            else:
                x = x0 if side == "w" else x1
                for z in range(z0 + 1, z1):
                    if (z - z0) % 3:
                        air(x, 0, z, x, 2, z)
        else:
            if side == "n": air(at - 1, 0, z0, at + 1, 3, z0); box(at - 2, 4, z0 - 1, at + 2, 4, z0 - 1, trim)
            if side == "s": air(at - 1, 0, z1, at + 1, 3, z1); box(at - 2, 4, z1 + 1, at + 2, 4, z1 + 1, trim)
            if side == "w": air(x0, 0, at - 1, x0, 3, at + 1); box(x0 - 1, 4, at - 2, x0 - 1, 4, at + 2, trim)
            if side == "e": air(x1, 0, at - 1, x1, 3, at + 1); box(x1 + 1, 4, at - 2, x1 + 1, 4, at + 2, trim)
        if balcony and h >= 7:
            f = 4
            if side == "s":
                box(at - 2, f, uz1 + 1, at + 2, f, uz1 + 1, "minecraft:spruce_slab[type=top]")
                box(at - 2, f + 1, uz1 + 1, at + 2, f + 1, uz1 + 1, "minecraft:spruce_fence")
                air(at, f + 1, uz1, at, f + 2, uz1)
            if side == "n":
                box(at - 2, f, uz0 - 1, at + 2, f, uz0 - 1, "minecraft:spruce_slab[type=top]")
                box(at - 2, f + 1, uz0 - 1, at + 2, f + 1, uz0 - 1, "minecraft:spruce_fence")
                air(at, f + 1, uz0, at, f + 2, uz0)


    interior(x0, z0, x1, z1, h, side, floors, furnish and not arcade, roof)


FACING = {"s": "south", "n": "north", "e": "east", "w": "west"}
BACK = {"s": "north", "n": "south", "e": "west", "w": "east"}


def interior(x0, z0, x1, z1, h, side, floors, furnish, roof):
    """Phase D: lights in every building (so nothing spawns in a dark room), a ladder to the upper floor, and for a
    small building with a door a bed, a table and chair, a barrel and a shelf of books upstairs."""
    flat = roof in FLAT_ROOF or (x1 - x0) > 30 or (z1 - z0) > 30
    xs = list(range(x0 + 4, x1 - 2, 10)) or [(x0 + x1) // 2]
    zs = list(range(z0 + 4, z1 - 2, 10)) or [(z0 + z1) // 2]
    for x in xs:
        for z in zs:
            if h < 7:
                box(x, h - 2, z, x, h - 2, z, "minecraft:lantern[hanging=true]")
            elif floors:
                box(x, 3, z, x, 3, z, "minecraft:lantern[hanging=true]")
                box(x, 5, z, x, 5, z, "minecraft:lantern")
            elif flat:
                box(x, h - 2, z, x, h - 2, z, "minecraft:chain")
                box(x, h - 3, z, x, h - 3, z, "minecraft:lantern[hanging=true]")
            else:
                box(x, 0, z, x, 0, z, "minecraft:lantern")
    if not side:
        return
    # local frame: u along the back wall (1 = first column), v in from the back wall (1 = first row)
    if side in "sn":
        W, D = x1 - x0 - 1, z1 - z0 - 1
    else:
        W, D = z1 - z0 - 1, x1 - x0 - 1

    def at(u, v):
        return {"s": (x0 + u, z0 + v), "n": (x1 - u, z1 - v), "e": (x0 + v, z1 - u), "w": (x1 - v, z0 + u)}[side]

    def put(u, v, y, block):
        x, z = at(u, v)
        box(x, y, z, x, y, z, block)

    ladder_facing = {"s": "west", "n": "east", "e": "south", "w": "north"}[side]
    if h >= 7 and floors and W >= 5 and D >= 4:                   # a ladder up through the floor in a front corner
        x, z = at(W, D)
        box(x, 0, z, x, 4, z, f"minecraft:ladder[facing={ladder_facing}]")
    if not furnish or not (4 <= W <= 14 and 4 <= D <= 14):
        return
    put(1, 1, 0, f"minecraft:blue_bed[facing={BACK[side]},part=head]")
    put(1, 2, 0, f"minecraft:blue_bed[facing={BACK[side]},part=foot]")
    put(W, 1, 0, "minecraft:spruce_slab[type=top]")
    put(W, 1, 1, "minecraft:potted_blue_orchid")
    put(W, 2, 0, f"minecraft:spruce_stairs[facing={FACING[side]}]")
    put(1, D, 0, "minecraft:barrel[facing=up]")
    if h >= 7 and floors:
        for u in range(2, W - 1):
            put(u, 1, 5, "minecraft:bookshelf")


def ring(cx, cz, r0, r1, y0, y1, block):
    """A ring of blocks between radii r0 and r1, as one-column boxes merged along z."""
    R = int(math.ceil(r1))
    for x in range(cx - R, cx + R + 1):
        run = None
        for z in range(cz - R, cz + R + 2):
            d = math.hypot(x - cx, z - cz)
            inside = z <= cz + R and r0 <= d <= r1
            if inside and run is None:
                run = z
            if not inside and run is not None:
                box(x, y0, run, x, y1, z - 1, block)
                run = None


CALCITE, QUARTZ = "minecraft:calcite", "minecraft:quartz_bricks"
BLUE, COPPER, GOLD = "minecraft:blue_terracotta", "minecraft:waxed_cut_copper", "minecraft:gold_block"
LACRIMA, LGLASS = "minecraft:sea_lantern", "minecraft:light_blue_stained_glass"
WHITE_T, STONE_B = "minecraft:white_terracotta", "minecraft:stone_bricks"

# ---- Palace Quarter (z 0..63) ----
# The palace: a stepped white keep of three tiers, each topped by a brass band, a lacrima spire, two low wings.
box(70, 0, 6, 122, 11, 30, QUARTZ, "shell")
box(70, 11, 6, 122, 11, 30, GOLD, "walls")
box(78, 12, 9, 114, 20, 27, QUARTZ, "shell")
box(78, 20, 9, 114, 20, 27, GOLD, "walls")
box(86, 21, 12, 106, 28, 24, QUARTZ, "shell")
box(86, 28, 12, 106, 28, 24, GOLD, "walls")
box(87, 29, 13, 105, 29, 23, BLUE)
box(94, 29, 16, 98, 40, 20, LGLASS, "walls")                       # the spire: a glass shaft round a lacrima core
box(95, 29, 17, 97, 46, 19, LACRIMA)
box(96, 47, 18, 96, 50, 18, GOLD)
for x in range(74, 120, 6):                                         # tall windows on the keep's south face
    box(x, 2, 30, x + 1, 8, 30, LGLASS)
air(93, 0, 30, 99, 6, 30)                                           # the great door onto the forecourt
box(69, 0, 5, 123, 1, 31, "minecraft:stone_bricks", "walls")          # a two-high plinth round the keep
box(69, 2, 5, 123, 2, 31, "minecraft:polished_andesite_slab", "walls")
air(90, 0, 31, 102, 2, 31)                                          # the plinth opens across the avenue at the great door
for x in (73, 79, 85, 107, 113, 119):                               # pilasters between the tall windows
    box(x, 2, 31, x, 10, 31, "minecraft:quartz_pillar")
    box(x, 11, 31, x, 11, 31, GOLD)
for cx, cz in ((80, 11), (112, 11), (112, 25)):                     # turrets on tier two's corners (the south-west one
    box(cx - 2, 12, cz - 2, cx + 2, 23, cz + 2, QUARTZ, "shell")    #  is left out: the parkour climbs past it)
    box(cx - 2, 23, cz - 2, cx + 2, 23, cz + 2, GOLD, "walls")
    box(cx - 1, 18, cz - 2, cx + 1, 20, cz - 2, LGLASS)
    for k in range(4):
        box(cx - 2 + k, 24 + k, cz - 2 + k, cx + 2 - k, 24 + k, cz + 2 - k, "minecraft:waxed_oxidized_cut_copper")
box(93, 7, 30, 99, 7, 30, GOLD)                                      # a gold lintel over the great door
# Phase D: inside the keep. The throne hall (tier one): a blue runner from the great door to a gold throne on a
# dais, two rows of quartz pillars, the King's blue banners on the north wall, lacrima lights in the ceiling.
# Stairs climb to the library (tier two) and on to the war room (tier three) under the spire.
box(71, -1, 7, 121, -1, 29, "minecraft:polished_diorite")
box(95, 0, 13, 97, 0, 29, "minecraft:blue_carpet")
box(89, 0, 7, 103, 0, 12, QUARTZ)                                    # the dais
box(89, 0, 12, 103, 0, 12, "minecraft:quartz_stairs[facing=north]")
box(93, 1, 7, 99, 1, 10, "minecraft:smooth_quartz")
box(93, 1, 10, 99, 1, 10, "minecraft:quartz_stairs[facing=north]")
box(96, 2, 8, 96, 2, 8, "minecraft:gold_block")                     # the throne: a gold seat with a tall back
box(96, 2, 9, 96, 2, 9, "minecraft:quartz_stairs[facing=north]")
box(96, 3, 8, 96, 5, 8, GOLD)
box(96, 6, 8, 96, 6, 8, LACRIMA)
box(95, 2, 9, 95, 2, 9, "minecraft:quartz_slab[type=bottom]")
box(97, 2, 9, 97, 2, 9, "minecraft:quartz_slab[type=bottom]")
box(92, 0, 13, 100, 0, 13, "minecraft:blue_carpet")
for z in range(14, 29, 5):                                          # the pillar rows
    for x in (86, 106):
        box(x, 0, z, x, 9, z, "minecraft:quartz_pillar")
        box(x, 10, z, x, 10, z, GOLD)
for x in (78, 86, 106, 114):                                        # banners on the north wall
    box(x, 3, 7, x, 9, 7, "minecraft:blue_wool")
    box(x, 10, 7, x, 10, 7, GOLD)
    box(x, 2, 7, x, 2, 7, "minecraft:yellow_wool")
for x in range(82, 113, 8):                                         # lacrima lights set in the ceiling
    for z in (12, 18, 24):
        box(x, 11, z, x, 11, z, LACRIMA)
for i in range(12):                                                 # stairs up to the library (tier two)
    box(107, i, 13 + i, 109, i, 13 + i, "minecraft:quartz_stairs[facing=south]")
air(107, 11, 20, 109, 11, 23)
box(110, 0, 13, 110, 10, 24, "minecraft:quartz_pillar")             # a wall beside the stairs
# The library (tier two): bookshelves round the walls, reading tables, lacrima lights.
box(79, 12, 10, 113, 13, 10, "minecraft:bookshelf")
box(79, 12, 26, 107, 13, 26, "minecraft:bookshelf")
box(79, 12, 11, 79, 13, 25, "minecraft:bookshelf")
box(113, 12, 11, 113, 13, 12, "minecraft:bookshelf")
for x in (86, 94):
    box(x, 12, 15, x + 4, 12, 15, "minecraft:dark_oak_slab[type=top]")
    box(x, 12, 21, x + 4, 12, 21, "minecraft:dark_oak_slab[type=top]")
    box(x + 2, 13, 15, x + 2, 13, 15, "minecraft:lantern")
    box(x + 2, 13, 21, x + 2, 13, 21, "minecraft:lantern")
for x, z in ((90, 13), (90, 23), (106, 13), (106, 23)):
    box(x, 20, z, x, 20, z, LACRIMA)
for i in range(9):                                                  # stairs up to the war room (tier three)
    box(99, 12 + i, 12 + i, 101, 12 + i, 12 + i, "minecraft:quartz_stairs[facing=south]")
air(99, 20, 17, 101, 20, 19)
# The war room (tier three): a map table of Edolas under the spire's core, lacrima light.
box(91, 21, 16, 93, 21, 20, "minecraft:cartography_table")
box(92, 22, 18, 92, 22, 18, "minecraft:lectern[facing=east]")
for x in (89, 103):
    box(x, 27, 18, x, 27, 18, "minecraft:lantern[hanging=true]")
box(88, 21, 14, 88, 22, 14, "minecraft:blue_wool")
box(104, 21, 22, 104, 22, 22, "minecraft:blue_wool")
building(40, 10, 69, 26, 8, CALCITE, BLUE, door=("s", 54))           # west wing
building(123, 10, 152, 26, 8, CALCITE, BLUE, door=("s", 138))        # east wing
# Forecourt (z 31..47, the Chief of Staff's arena): open, edged by brass lamp masts.
for z in (33, 45):
    for x in (76, 116):
        box(x, 0, z, x, 4, z, COPPER)
        box(x, 5, z, x, 5, z, LACRIMA)
# Prison block (north-west): dark stone, barred windows; the cells are Phase D.
building(8, 8, 36, 36, 9, "minecraft:deepslate_bricks", "minecraft:deepslate_tiles", trim="minecraft:polished_blackstone",
         door=("e", 24), windows=False)
for z in range(12, 34, 4):
    box(8, 3, z, 8, 5, z, "minecraft:iron_bars")
    box(36, 3, z, 36, 5, z, "minecraft:iron_bars")
# Airship hangar (east): a tall hall open to the west, the raid's hangar.
building(140, 34, 184, 62, 16, "minecraft:smooth_stone", "minecraft:waxed_cut_copper", trim=GOLD, windows=False, floors=False)
air(140, 0, 38, 140, 13, 58)                                        # the hangar mouth

# ---- Barracks and Watch (x 0..71, z 64..127) ----
building(14, 66, 60, 84, 8, STONE_B, BLUE, door=("s", 37))
building(14, 108, 60, 124, 8, STONE_B, BLUE, door=("n", 37))
box(4, 0, 64, 12, 27, 74, STONE_B, "shell")                         # the watchtower by the west wall
box(4, 27, 64, 12, 27, 74, COPPER, "walls")
box(5, 28, 65, 11, 28, 73, BLUE)
air(8, 0, 74, 8, 3, 74)
# Phase D: the north hall is the barracks (two rows of bunks, foot lockers), the south hall the mess (long tables).
for x in range(16, 59, 3):
    if 35 <= x <= 39:
        continue
    box(x, 0, 67, x, 0, 67, "minecraft:blue_bed[facing=north,part=head]")
    box(x, 0, 68, x, 0, 68, "minecraft:blue_bed[facing=north,part=foot]")
    box(x, 0, 69, x, 0, 69, "minecraft:barrel[facing=up]")
    box(x, 5, 67, x, 5, 67, "minecraft:blue_bed[facing=north,part=head]")
    box(x, 5, 68, x, 5, 68, "minecraft:blue_bed[facing=north,part=foot]")
box(16, 0, 82, 30, 0, 82, "minecraft:smithing_table")
box(44, 0, 82, 58, 0, 82, "minecraft:barrel[facing=up]")
for z in (113, 119):
    for x0 in (18, 42):
        box(x0, 0, z, x0 + 14, 0, z, "minecraft:spruce_slab[type=top]")
        box(x0, 0, z - 1, x0 + 14, 0, z - 1, "minecraft:spruce_stairs[facing=north]")
        box(x0, 0, z + 1, x0 + 14, 0, z + 1, "minecraft:spruce_stairs[facing=south]")
box(16, 0, 123, 24, 0, 123, "minecraft:smoker[facing=north]")
box(50, 0, 123, 58, 0, 123, "minecraft:barrel[facing=up]")
for x in range(16, 60, 6):                                          # the drill yard's posts
    box(x, 0, 90, x, 2, 90, "minecraft:oak_fence")
    box(x, 0, 102, x, 2, 102, "minecraft:oak_fence")

# ---- Lacrima Works (x 120..191, z 64..127) ----
building(128, 68, 184, 88, 14, "minecraft:polished_andesite", COPPER, trim=GOLD, door=("s", 156), floors=False)
for x in range(134, 182, 8):                                        # pipes along the roof
    box(x, 15, 70, x, 15, 86, "minecraft:waxed_copper_block")
    box(x, 16, 78, x, 18, 78, LACRIMA)
# Phase D: inside the pumping hall, two rows of lacrima tanks on copper plinths under a gantry.
for x in range(134, 182, 8):
    for z in (73, 83):
        box(x - 1, 0, z - 1, x + 1, 0, z + 1, "minecraft:waxed_copper_block")
        box(x - 1, 1, z - 1, x + 1, 4, z + 1, LGLASS, "walls")
        box(x, 1, z, x, 4, z, LACRIMA)
        box(x - 1, 5, z - 1, x + 1, 5, z + 1, "minecraft:waxed_cut_copper")
        box(x, 6, z, x, 12, z, "minecraft:waxed_copper_bulb[lit=true]" if x % 16 == 6 else "minecraft:chain")
box(130, 8, 78, 182, 8, 78, "minecraft:waxed_cut_copper_slab[type=top]")   # the gantry over the aisle
box(130, 9, 78, 182, 9, 78, "minecraft:iron_bars")
building(128, 104, 150, 124, 7, "minecraft:polished_andesite", BLUE, door=("n", 139))
building(162, 104, 184, 124, 7, "minecraft:polished_andesite", BLUE, door=("n", 173))
box(154, -1, 100, 158, -1, 102, LGLASS)                             # a charging pad in the yard, off the avenue
box(156, 0, 101, 156, 2, 101, LACRIMA)

# ---- Central Plaza: a ring fountain, dry in the middle (the Rose Captain's arena) ----
ring(96, 96, 7.5, 9.5, 0, 0, CALCITE)
ring(96, 96, 5.5, 7.4, -1, -1, "minecraft:water")
for a in range(8):                                                  # eight lacrima lamps round the plaza
    x, z = 96 + round(15 * math.cos(a * math.pi / 4)), 96 + round(15 * math.sin(a * math.pi / 4))
    if 92 <= x <= 99 or 92 <= z <= 99:
        continue
    box(x, 0, z, x, 4, z, COPPER)
    box(x, 5, z, x, 5, z, LACRIMA)

# ---- Market Ring (x 0..95, z 128..175) ----
ring(48, 152, 11.5, 13.5, 0, 0, "minecraft:oak_planks")             # a raised boardwalk round the stalls
for a in range(10):                                                 # ten stalls round the ring
    x, z = 48 + round(10 * math.cos(a * math.pi / 5)), 152 + round(10 * math.sin(a * math.pi / 5))
    for dx, dz in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        box(x + dx, 0, z + dz, x + dx, 2, z + dz, "minecraft:oak_fence")
    box(x - 1, 3, z - 1, x + 1, 3, z + 1, "minecraft:blue_wool" if a % 2 else "minecraft:yellow_wool")
building(6, 132, 26, 144, 7, WHITE_T, BLUE, door=("e", 138))
building(6, 160, 26, 172, 7, WHITE_T, BLUE, door=("e", 166))
building(70, 132, 88, 144, 7, WHITE_T, BLUE, door=("w", 138))
building(70, 160, 88, 172, 7, WHITE_T, BLUE, door=("w", 166))


def shop(x0, z0, x1, z1, side):
    """Phase D: a counter across the shop three blocks in from the door, shelves and barrels behind it."""
    inner = x0 + 4 if side == "e" else x1 - 4                  # e: the door is on the east wall (x1)
    cx = x1 - 4 if side == "e" else x0 + 4
    box(cx, 0, z0 + 2, cx, 0, z1 - 2, "minecraft:spruce_slab[type=top]")
    air(cx, 0, (z0 + z1) // 2, cx, 0, (z0 + z1) // 2)           # a gap to walk round
    back = x0 + 1 if side == "e" else x1 - 1
    box(back, 0, z0 + 1, back, 2, z1 - 1, "minecraft:bookshelf")
    box(inner, 0, z0 + 1, inner, 0, z0 + 3, "minecraft:barrel[facing=up]")
    box(inner, 0, z1 - 3, inner, 0, z1 - 1, "minecraft:barrel[facing=up]")
    box(cx, 1, z0 + 3, cx, 1, z0 + 3, "minecraft:lantern")


shop(6, 132, 26, 144, "e"); shop(6, 160, 26, 172, "e"); shop(70, 132, 88, 144, "w"); shop(70, 160, 88, 172, "w")

# ---- Gardens and Homes (x 96..191, z 128..175) ----
for row_z, door_side in ((132, "s"), (164, "n")):
    for x in range(104, 186, 12):
        building(x, row_z, x + 9, row_z + 8, 7, WHITE_T, BLUE, door=(door_side, x + 4))
ring(144, 152, 8.5, 9.5, 0, 1, "minecraft:oak_leaves")              # the fountain park's hedge
box(143, 0, 151, 145, 0, 153, LACRIMA)
air(144, 0, 143, 144, 1, 143)                                       # gaps in the hedge
air(144, 0, 161, 144, 1, 161)

# ---- Gate Plaza (z 176..191) ----
building(20, 178, 50, 187, 6, "minecraft:spruce_planks", BLUE, trim="minecraft:stripped_spruce_log", door=("n", 35))
box(140, 0, 178, 176, 1, 187, "minecraft:oak_fence", "walls")       # the vehicle yard
air(157, 0, 178, 159, 1, 178)

# ---- Lamp masts along both avenues, every 16 blocks ----
for t in range(8, 184, 16):
    for p in (90, 101):
        if 80 <= t <= 112:
            continue                                                # the plaza has its own lamps
        if not (31 <= t <= 47):                                     # none on the forecourt's edge masts
            box(p, 0, t, p, 4, t, COPPER); box(p, 5, t, p, 5, t, LACRIMA)
        if not (0 <= t <= 2):
            box(t, 0, p, t, 4, p, COPPER); box(t, 5, p, t, 5, p, LACRIMA)

# ---- Undercity: a tunnel under the south avenue to the black market's vault ----
air(94, -9, 100, 98, -6, 176)
box(93, -10, 100, 99, -10, 176, "minecraft:polished_deepslate")
air(90, -9, 134, 102, -5, 146)                                      # the black market's vault
box(89, -10, 133, 103, -10, 147, "minecraft:polished_deepslate")
box(96, -5, 140, 96, -2, 140, "minecraft:air", "air")               # a shaft up to a grate in the avenue
box(96, -1, 140, 96, -1, 140, "minecraft:iron_bars")
box(96, -6, 101, 96, -6, 101, LACRIMA)
# Phase C: the way down. A stairwell beside the south avenue (railed at the street), a landing, and a passage west into
# the tunnel. Spot `undercity_stairs` is its top; the dealer stands in the vault at `black_market`.
for i in range(9):
    z, y = 160 + i, -1 - i
    box(104, y, z, 106, y, z, "minecraft:polished_deepslate_stairs[facing=north]")
    air(104, y + 1, z, 106, max(y + 3, 2), z)                          # headroom, open to the street at the top
box(103, -10, 169, 106, -10, 171, "minecraft:polished_deepslate")
air(99, -9, 169, 106, -6, 171)
box(99, -10, 169, 103, -10, 171, "minecraft:polished_deepslate")
box(103, 0, 160, 103, 0, 169, "minecraft:polished_blackstone_wall")
box(107, 0, 160, 107, 0, 169, "minecraft:polished_blackstone_wall")
box(104, 0, 169, 106, 0, 169, "minecraft:polished_blackstone_wall")
box(105, -6, 170, 105, -6, 170, LACRIMA)

# ---- The Spire Climb (Brad, Dec 21: "parkour going above everything"; Dec 25: "fix and harden it, also add checkpoints") ----
# An original hard course in nine short sections with a checkpoint after each of the first eight: up beside the
# forecourt, across the palace front, out over the west wing, back to the third tier, round the spire and off its top to
# a gold finish at y 48. A move is (kind, x, y, z, ...); y is the block you stand ON.
# - The start pad is more than 32 blocks from the forecourt's centre, so reaching it doesn't wake the Chief of Staff.
# - The course keeps clear of the roofs you can walk on (the wing's ridge, the tiers), so they don't bypass a jump.
# - check_course() only measures. The real check is SpireClimbTest: it plays every jump with Minecraft's movement and
#   fails on one that can't be made. Run it after any change here.
PK_STEP, PK_PAD, PK_MID, PK_CEIL = "minecraft:smooth_quartz", "minecraft:calcite", "minecraft:gold_block", "minecraft:waxed_cut_copper"
COURSE = [
    # 1: up from the street, by the west side of the forecourt
    ("pad", 62, 0, 42, "spire_start"),
    ("step", 57, 1, 42),                      # 3 gap, up 1
    ("fence", 54, 1, 40),
    ("bars", 54, 2, 37),                      # post to bar, 3 gap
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
PK_PADS = []
LADDER_BACK = {"east": (-1, 0), "west": (1, 0), "south": (0, -1), "north": (0, 1)}
for m in COURSE:
    k = m[0]
    if k in ("step", "top"):
        box(m[1], m[2], m[3], m[1], m[2], m[3], PK_STEP)
    elif k == "fence":
        box(m[1], m[2], m[3], m[1], m[2], m[3], "minecraft:spruce_fence")
    elif k == "trap":
        box(m[1], m[2], m[3], m[1], m[2], m[3], "minecraft:spruce_trapdoor")
    elif k == "bars":
        box(m[1], m[2], m[3], m[1], m[2], m[3], "minecraft:iron_bars")
    elif k == "ceil":
        box(m[1], m[2], m[3], m[1], m[2], m[3], PK_CEIL)
    elif k == "wall":
        box(m[1], m[2], m[3], m[1], m[4], m[5], CALCITE)
        box(m[1], m[4] + 1, m[3], m[1], m[4] + 1, m[5], GOLD)
    elif k in ("pad", "finish"):
        x, y, z = m[1], m[2], m[3]
        box(x - 1, y, z - 1, x + 1, y, z + 1, GOLD if k == "finish" else PK_PAD)
        box(x, y, z, x, y, z, LACRIMA if k == "finish" else PK_MID)
        PK_SPOTS[m[4]] = [x, y + 1, z]
        PK_PADS.append((x, y + 1, z, m[4]))
    elif k == "ladder":
        x, y0, z, y1, facing, pillar = m[1], m[2], m[3], m[4], m[5], m[6]
        if pillar is not None:                # a free-standing pillar behind the ladder, one above its top
            dx, dz = LADDER_BACK[facing]
            box(x + dx, pillar, z + dz, x + dx, y1, z + dz, "minecraft:quartz_pillar")
        box(x, y0, z, x, y1, z, f"minecraft:ladder[facing={facing}]")
# Phase C: the Capital Parkour's pads sit on the checkpoint pads' gold centres (the start, 3 checkpoints, the finish).
for x, y, z, name in PK_PADS:
    if name == "spire_start":
        box(x, y, z, x, y, z, "arcaneguilds:parkour_start")
    elif name == "spire_finish":
        box(x, y, z, x, y, z, "arcaneguilds:parkour_finish")
    else:
        box(x, y, z, x, y, z, f"arcaneguilds:parkour_checkpoint[stage={name[-1]}]")
PK_SPOTS["spire_board"] = [62, 0, 45]                                  # the leaderboard, by the start
FX, FY, FZ = next(m[1:4] for m in COURSE if m[0] == "finish")            # the finish: a railed gold deck, open to the west
box(FX - 1, FY, FZ - 2, FX + 2, FY, FZ + 2, GOLD)
box(FX, FY, FZ, FX, FY, FZ, LACRIMA)
box(FX - 1, FY + 1, FZ - 2, FX + 2, FY + 1, FZ - 2, "minecraft:polished_blackstone_wall")
box(FX - 1, FY + 1, FZ + 2, FX + 2, FY + 1, FZ + 2, "minecraft:polished_blackstone_wall")
box(FX + 2, FY + 1, FZ - 1, FX + 2, FY + 1, FZ + 1, "minecraft:polished_blackstone_wall")


def solid_at(x, y, z):
    """The block the city leaves at (x, y, z) once every box is placed (None for air), from the boxes so far."""
    for b in reversed(boxes):
        x0, y0, z0, x1, y1, z1, block, mode = b
        if x0 <= x <= x1 and y0 <= y <= y1 and z0 <= z <= z1:
            side = x in (x0, x1) or z in (z0, z1)
            if mode in ("fill", "air") or (mode == "shell" and (side or y == y1)) or (mode == "walls" and side):
                return None if mode == "air" else block
    return None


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


def check_course():
    """Fails if a landing has no headroom. Whether each jump can be made is SpireClimbTest's job."""
    stands = [m for m in COURSE if m[0] not in ("ceil", "wall", "ladder")]
    for k, x, y, z, *_ in stands:
        for dy in (1, 2):                          # two blocks of air to stand in
            got = solid_at(x, y + dy, z)
            if got and "ladder" not in got and "parkour_" not in got:
                raise SystemExit(f"Spire Climb: {k} at {x},{y},{z} has {got} at y {y + dy}")
    print(f"Spire Climb: {len(stands)} stands, {len(course_jumps())} jumps")


# ---- Infill (Brad, Dec 21: "Denser city"): rows of smaller buildings with lanes between them ----
# Everything above is kept. An occupancy grid marks what stands already (plus 2 blocks round it) and what must stay
# open: inside the walls, both avenues and their lamps, the plaza, the forecourt, the hangar mouth, the drill yard,
# the market ring, the fountain park and the gate square. The free ground is then packed row by row: each row is a
# line of buildings with a 3-block lane (paved in andesite) on its south side, and every door faces its lane.
import random
rng = random.Random(2101)
N = 192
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


for b in boxes:
    if b[7] != "air" and b[4] >= 0 and not b[6].endswith("trapdoor[half=top,facing=north]"):
        mark(b[0], b[2], b[3], b[5], pad=1)
mark(0, 0, N - 1, 3); mark(0, N - 4, N - 1, N - 1); mark(0, 0, 3, N - 1); mark(N - 4, 0, N - 1, N - 1)   # by the walls
mark(88, 0, 103, N - 1); mark(0, 88, N - 1, 103)                     # the avenues and their lamp masts
mark_circle(96, 96, 25)                                              # the plaza and a ring round it
mark(68, 31, 124, 50)                                                # the forecourt
mark(118, 34, 139, 62)                                               # in front of the hangar mouth
mark(12, 86, 62, 106)                                                # the drill yard
mark_circle(48, 152, 16)                                             # the market ring
mark_circle(144, 152, 12)                                            # the fountain park
mark(66, 174, 126, N - 1)                                            # the gate square (gate and parkour start)
mark(52, 27, 70, 46)                                                 # the Spire Climb's first stage
mark(100, 157, 108, 172)                                             # the undercity stairwell

WALLS = [WHITE_T, WHITE_T, CALCITE, "minecraft:smooth_sandstone", "minecraft:light_gray_terracotta"]
ROOFS = [BLUE, BLUE, BLUE, "minecraft:cyan_terracotta", "minecraft:light_blue_terracotta"]
LANE = "minecraft:polished_andesite"
infill_count = 0


def free(x0, z0, x1, z1):
    if x0 < 0 or z0 < 0 or x1 >= N or z1 >= N:
        return False
    return all(not occupied[x][z] for x in range(x0, x1 + 1) for z in range(z0, z1 + 1))


def pave_lane(x0, x1, z0, z1):
    """Paves the free stretches of a lane (never under a building)."""
    for z in range(z0, z1 + 1):
        run = None
        for x in range(x0, x1 + 2):
            ok = x <= x1 and not occupied[x][z]
            if ok and run is None:
                run = x
            if not ok and run is not None:
                if x - run >= 4:
                    box(run, -1, z, x - 1, -1, z, LANE)
                run = None


for zone in [(4, 4, 87, 87), (104, 4, 187, 87), (4, 104, 87, 187), (104, 104, 187, 187)]:
    zx0, zz0, zx1, zz1 = zone
    z = zz0
    while z + 5 <= zz1:
        depth = rng.randint(6, 9)
        x, placed = zx0, False
        while x + 5 <= zx1:
            w = rng.randint(6, 12)
            x1 = min(x + w - 1, zx1)
            z1 = min(z + depth - 1, zz1)
            # room for the building, its eaves (1 round) and a doorstep lane on the south (3)
            if x1 - x >= 5 and z1 - z >= 5 and free(x - 1, z - 1, x1 + 1, min(z1 + 3, N - 1)):
                tower = rng.random() < .12 and x1 - x <= 8
                h = rng.randint(12, 15) if tower else rng.choice([5, 6, 8, 9, 9, 10])
                wall = rng.choice(WALLS)
                roof = rng.choice(["minecraft:cyan_terracotta", "minecraft:waxed_cut_copper"]) if tower else rng.choice(ROOFS)
                building(x, z, x1, z1, h, wall, roof, door=("s", (x + x1) // 2), windows=True,
                         chimney=rng.random() < .35, balcony=(x1 - x) >= 9 and rng.random() < .5)
                mark(x - 1, z - 1, x1 + 1, z1 + 1, pad=1)
                infill_count += 1
                placed = True
                x = x1 + rng.randint(3, 4)
            else:
                x += 1
        if placed:
            pave_lane(zx0, zx1, min(z + depth + 1, zz1), min(z + depth + 3, zz1))
            mark(zx0, min(z + depth + 1, zz1), zx1, min(z + depth + 3, zz1))     # keep the lane open
            z += depth + 4
        else:
            z += 1
print(f"infill: {infill_count} buildings")
check_course()

with open(PATH) as f:
    layout = json.load(f)
layout["version"] = VERSION
layout["spots"]["hangar"] = [162, 0, 48]
layout["spots"]["black_market"] = [96, -9, 143]
layout["spots"]["undercity_stairs"] = [105, 0, 158]
layout["spots"]["park"] = [144, 1, 152]                                # Phase D: sound sources
layout["spots"]["works_hall"] = [156, 0, 78]
layout["spots"].update(PK_SPOTS)
layout["course"] = course_jumps()
layout["boxes"] = boxes
with open(PATH, "w") as f:
    json.dump(layout, f, indent=2)
    f.write("\n")
print(f"{len(boxes)} boxes, {sum((b[3]-b[0]+1)*(b[4]-b[1]+1)*(b[5]-b[2]+1) for b in boxes):,} blocks of volume -> {PATH}")
