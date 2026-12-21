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
VERSION = 2          # raise to re-place the city on live servers

boxes = []


def box(x0, y0, z0, x1, y1, z1, block, mode="fill"):
    boxes.append([min(x0, x1), min(y0, y1), min(z0, z1), max(x0, x1), max(y0, y1), max(z0, z1), block, mode])


def air(x0, y0, z0, x1, y1, z1):
    box(x0, y0, z0, x1, y1, z1, "minecraft:air", "air")


def building(x0, z0, x1, z1, h, wall, roof, trim="minecraft:waxed_cut_copper", door=None, windows=True):
    """A hollow building standing on the street: walls of `wall`, a flat `roof` cap and a brass cornice.
    door is (side, at): side n/s/e/w, `at` the x (n/s) or z (e/w) of its middle; doors are 3 wide, 4 high."""
    box(x0, 0, z0, x1, h - 1, z1, wall, "shell")
    box(x0, h - 1, z0, x1, h - 1, z1, trim, "walls")             # the cornice ring
    box(x0 + 1, h, z0 + 1, x1 - 1, h, z1 - 1, roof)                # the roof cap, set in from the cornice
    if windows and h >= 6:
        for x in range(x0 + 3, x1 - 2, 4):
            box(x, 2, z0, x, 3, z0, "minecraft:light_blue_stained_glass")
            box(x, 2, z1, x, 3, z1, "minecraft:light_blue_stained_glass")
        for z in range(z0 + 3, z1 - 2, 4):
            box(x0, 2, z, x0, 3, z, "minecraft:light_blue_stained_glass")
            box(x1, 2, z, x1, 3, z, "minecraft:light_blue_stained_glass")
    if door:
        side, at = door
        if side == "n": air(at - 1, 0, z0, at + 1, 3, z0)
        if side == "s": air(at - 1, 0, z1, at + 1, 3, z1)
        if side == "w": air(x0, 0, at - 1, x0, 3, at + 1)
        if side == "e": air(x1, 0, at - 1, x1, 3, at + 1)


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

with open(PATH) as f:
    layout = json.load(f)
layout["version"] = VERSION
layout["spots"]["hangar"] = [162, 0, 48]
layout["spots"]["black_market"] = [96, -9, 140]
layout["boxes"] = boxes
with open(PATH, "w") as f:
    json.dump(layout, f, indent=2)
    f.write("\n")
print(f"{len(boxes)} boxes, {sum((b[3]-b[0]+1)*(b[4]-b[1]+1)*(b[5]-b[2]+1) for b in boxes):,} blocks of volume -> {PATH}")
