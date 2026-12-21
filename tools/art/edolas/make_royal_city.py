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
VERSION = 4          # raise to re-place the city on live servers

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
             upper=None, chimney=False, balcony=False, arcade=False, overhang=True):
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
    if h < 7:                                                     # a one-storey building: base, walls, band, roof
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
building(140, 34, 184, 62, 16, "minecraft:smooth_stone", "minecraft:waxed_cut_copper", trim=GOLD, windows=False)
air(140, 0, 38, 140, 13, 58)                                        # the hangar mouth

# ---- Barracks and Watch (x 0..71, z 64..127) ----
building(14, 66, 60, 84, 8, STONE_B, BLUE, door=("s", 37))
building(14, 108, 60, 124, 8, STONE_B, BLUE, door=("n", 37))
box(4, 0, 64, 12, 27, 74, STONE_B, "shell")                         # the watchtower by the west wall
box(4, 27, 64, 12, 27, 74, COPPER, "walls")
box(5, 28, 65, 11, 28, 73, BLUE)
air(8, 0, 74, 8, 3, 74)
for x in range(16, 60, 6):                                          # the drill yard's posts
    box(x, 0, 90, x, 2, 90, "minecraft:oak_fence")
    box(x, 0, 102, x, 2, 102, "minecraft:oak_fence")

# ---- Lacrima Works (x 120..191, z 64..127) ----
building(128, 68, 184, 88, 14, "minecraft:polished_andesite", COPPER, trim=GOLD, door=("s", 156))
for x in range(134, 182, 8):                                        # pipes along the roof
    box(x, 15, 70, x, 15, 86, "minecraft:waxed_copper_block")
    box(x, 16, 78, x, 18, 78, LACRIMA)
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

# ---- The Spire Climb (Brad, Dec 21: "parkour going above everything ... ladder jumps and other challenging moves") ----
# An original hard course: from the forecourt up the keep's west side, out over the west wing high above every roof,
# back onto the third tier and up the spire to a gold finish at y 48. It uses the standard hard moves: ladder jumps
# (onto, off and ladder to ladder), a 3-block neo round a wall, head hitters, landings on a fence post, a trapdoor and
# a lone iron bar, and sprint gaps of 3 and 4. A move is (kind, x, y, z, ...); y is the block you stand ON.
# check_course() below measures every jump and checks headroom against the whole city when the script runs.
PK_STEP, PK_PAD, PK_MID, PK_CEIL = "minecraft:smooth_quartz", "minecraft:calcite", "minecraft:gold_block", "minecraft:waxed_cut_copper"
COURSE = [
    # Stage 1: forecourt to the keep's first roof (y 11)
    ("pad", 74, 0, 40, "spire_start"),
    ("step", 70, 1, 40), ("step", 67, 2, 39),
    ("fence", 64, 2, 38), ("trap", 61, 3, 37),
    ("ladder", 58, 4, 37, 9, "east", 0),      # ladder jump onto a free-standing pillar from the street
    ("top", 57, 9, 37),
    ("step", 57, 10, 34), ("ceil", 57, 13, 34),  # head hitter...
    ("step", 61, 10, 34),                    # ...3 gap
    ("step", 65, 10, 34),                    # 3 gap
    ("step", 67, 11, 31),
    ("roof", 70, 11, 30),                    # onto the first roof, and along it to the checkpoint
    ("pad", 73, 11, 28, "spire_cp1"),
    # Stage 2: up the second tier's west wall (y 20)
    ("bars", 73, 12, 24), ("step", 73, 13, 21), ("step", 75, 14, 18),
    ("ladder", 77, 15, 16, 19, "west", None),  # ladder jump onto the wall
    ("pad", 81, 20, 17, "spire_cp2"),
    # Stage 3: out over the west wing, 4 to 19 blocks above its roof, and back to the third tier (y 28)
    ("step", 77, 21, 17), ("trap", 74, 21, 17), ("fence", 71, 20, 16),
    ("step", 67, 21, 16),
    ("wall", 65, 22, 12, 25, 17),            # the neo wall: x 65, y 22..25, z 12..17 (go round its end at z 18)
    ("step", 63, 21, 16),                    # 3-block neo
    ("ladder", 60, 23, 16, 30, "east", 22),  # ladder jump onto a floating pillar...
    ("ladder", 59, 29, 13, 35, "south", 24),  # ...and ladder to ladder
    ("top", 59, 36, 12),
    ("step", 63, 35, 12),                    # 3 gap, down 1
    ("step", 68, 34, 12),                    # 4 gap, down 1
    ("trap", 72, 33, 12), ("fence", 76, 32, 13), ("bars", 80, 31, 13),
    ("step", 83, 30, 14), ("band", 86, 28, 14),
    ("pad", 89, 29, 15, "spire_cp3"),
    # Stage 4: the spire
    ("ladder", 93, 30, 18, 34, "west", None),  # ladder jump onto the glass...
    ("step", 90, 34, 18), ("ceil", 90, 37, 18),  # ...jump back off it, under a head hitter...
    ("step", 90, 34, 14),                    # ...3 gap
    ("step", 93, 35, 13),
    ("ladder", 96, 36, 15, 40, "north", None),  # ladder jump onto the spire's north face
    ("rim", 94, 40, 17),                     # along the glass rim to the core
    ("ladder", 94, 41, 18, 46, "west", None),  # up the lacrima core
    ("core", 97, 46, 19),
    ("finish", 102, 47, 18, "spire_finish"),  # 3 gap, up 1, to the gold finish over the city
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
PK_SPOTS["spire_board"] = [71, 0, 43]                                  # the leaderboard, by the start
box(100, 48, 16, 104, 48, 20, "minecraft:polished_blackstone_wall", "walls")   # a rail round the finish...
air(100, 48, 18, 100, 48, 18)                                                  # ...open towards the spire


def solid_at(x, y, z):
    """The block the city leaves at (x, y, z) once every box is placed (None for air), from the boxes so far."""
    for b in reversed(boxes):
        x0, y0, z0, x1, y1, z1, block, mode = b
        if x0 <= x <= x1 and y0 <= y <= y1 and z0 <= z <= z1:
            side = x in (x0, x1) or z in (z0, z1)
            if mode in ("fill", "air") or (mode == "shell" and (side or y == y1)) or (mode == "walls" and side):
                return None if mode == "air" else block
    return None


TOP = {"fence": 1.5, "trap": 0.1875}


def check_course():
    """Prints each jump (gap in blocks, height change) and fails if a landing has no headroom."""
    stands = [m for m in COURSE if m[0] not in ("ceil", "wall")]
    prev = None
    for m in stands:
        k, x, y, z = m[0], m[1], m[2], m[3]
        if k == "ladder":
            here = (x, (m[2] + m[4]) / 2 + 1, z)
        else:
            here = (x, y + TOP.get(k, 1.0), z)
            for dy in (1, 2):                      # two blocks of air to stand in
                got = solid_at(x, y + dy, z)
                if got and "ladder" not in got and "parkour_" not in got:
                    raise SystemExit(f"Spire Climb: {k} at {x},{y},{z} has {got} at y {y + dy}")
        if prev:
            gap = math.hypot(here[0] - prev[0], here[2] - prev[2]) - 1
            if k in ("pad", "finish") or prev_k in ("pad", "finish"):
                gap -= 1                           # a pad is 3 wide: measure to its edge
            if k in ("roof", "band", "rim", "core") or prev_k in ("roof", "band", "rim", "core"):
                gap = max(gap - 1, 0)                  # a roof or rim runs on: allow a step along it
            print(f"  {prev_k:>6} -> {k:<6} gap {gap:.1f}  up {here[1] - prev[1]:+.1f}")
            if gap > 4.3 or (here[1] - prev[1] > 1.3 and k != "ladder" and prev_k != "ladder"):
                raise SystemExit(f"Spire Climb: impossible jump to {k} at {x},{y},{z} (gap {gap:.1f})")
        prev, prev_k = here, k
    print(f"Spire Climb: {len(stands)} stands checked")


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
mark(52, 27, 70, 44)                                                 # the Spire Climb's first stage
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
layout["spots"].update(PK_SPOTS)
layout["boxes"] = boxes
with open(PATH, "w") as f:
    json.dump(layout, f, indent=2)
    f.write("\n")
print(f"{len(boxes)} boxes, {sum((b[3]-b[0]+1)*(b[4]-b[1]+1)*(b[5]-b[2]+1) for b in boxes):,} blocks of volume -> {PATH}")
