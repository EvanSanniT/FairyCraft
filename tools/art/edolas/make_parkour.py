#!/usr/bin/env python3
"""Generate the placeholder Capital Parkour course (plan step E2.5). Original build, made by code.

  data/arcaneguilds/structure/edolas/capital_parkour.nbt   the template
  data/arcaneguilds/edolas/parkour.json                     where its start, board and stages are

The Royal City (E2.1) isn't built yet, so this stands in for it: eight stages in its spirit.
  1 outer walls   a crenellated wall walk with one-block gaps (easy)
  2 rooftops      flat roofs of town houses, two-block gaps, some up a block (easy)
  3 E-Land rides  carnival pillars and a rail beam, small targets (medium)
  4 tower spiral  single steps spiralling up round a tower, the last loop with wider gaps (hard)
  5 final leap    off the tower top, three blocks across and one down onto a floating isle (hard)
  6 sky lanterns  single-block posts, diagonals and step-ups, then a three-block leap off a beam (hard)
  7 aqueduct      a drop, then diagonal two-by-two jumps onto single blocks and a climb (expert)
  8 royal banners single blocks again, up and across, to the last isle and the finish (expert)

Every jump is checked against vanilla movement before anything is written (see check()): how far across, how
far up, a run-up before long jumps, and head room along the way. When a builder replaces this course in the real
Royal City, the same blocks (start pad, checkpoints with their stage, finish pad) make it work. No code change.

Run from the repository root:
    python3 tools/art/edolas/make_parkour.py
"""
import json
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import make_guild_hall as nbtlib  # noqa: E402  (its minimal NBT writer)

DATA = Path("common/src/main/resources/data/arcaneguilds")
NS = "arcaneguilds"
STAGES = 8

grid = {}


def put(x, y, z, name, **props):
    grid[(x, y, z)] = (name, tuple(sorted((k, str(v).lower()) for k, v in props.items())))


def fill(x0, y0, z0, x1, y1, z1, name, **props):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                put(x, y, z, name, **props)


# ---- the route: platforms in order. (stage, x0, z0, x1, z1, stand_y): the player stands in the air at stand_y,
# on top of blocks at stand_y - 1. Pads (start, checkpoints, finish) sit in the standing cell.
route = []


def step(stage, x0, z0, x1, z1, y):
    route.append((stage, min(x0, x1), min(z0, z1), max(x0, x1), max(z0, z1), y))


# Start plaza (ground level).
PLAZA = (0, 0, 12, 8)
START = (6, 1, 4)
BOARD = (6, 1, 1)
step(0, 2, 2, 10, 8, 1)

# Stage 1: stairs up to the outer wall, then the wall walk with one-block gaps.
for i, z in enumerate(range(9, 14)):
    step(1, 5, z, 7, z, 2 + i)
step(1, 5, 14, 7, 19, 7)
CHECKPOINTS = {1: (6, 7, 15)}
step(1, 5, 21, 7, 25, 7)
step(1, 5, 27, 7, 30, 7)
step(1, 5, 32, 7, 36, 7)

# Stage 2: rooftops.
ROOFS = [(2, 39, 8, 44, 8), (11, 43, 16, 48, 8), (19, 40, 24, 45, 9), (20, 48, 25, 53, 10), (14, 55, 19, 59, 10)]
for x0, z0, x1, z1, y in ROOFS:
    step(2, x0, z0, x1, z1, y)
CHECKPOINTS[2] = (5, 8, 41)

# Stage 3: E-Land rides. A landing, carnival pillars, a rail beam.
step(3, 14, 62, 16, 64, 10)
CHECKPOINTS[3] = (15, 10, 63)
PILLARS = [(18, 66, 11), (21, 68, 11), (23, 66, 12)]
for x, z, y in PILLARS:
    step(3, x, z, x, z, y)
BEAM = (25, 64, 31, 64, 12)
step(3, *BEAM)
step(3, 34, 62, 35, 63, 13)

# Stage 4: the tower spiral. A ledge, then steps round a ring two blocks out from the tower.
TOWER = (38, 55, 44, 61)       # x0, z0, x1, z1
LEDGE = (33, 58, 35, 60, 14)
step(4, *LEDGE)
CHECKPOINTS[4] = (34, 14, 59)
RING = (36, 53, 46, 63)        # the ring's corners


def ring_cells(start, clockwise_from_west=True):
    """The ring's cells in walking order: north up the west side, east along the north, and so on."""
    x0, z0, x1, z1 = RING
    cells = [(x0, z) for z in range(z1, z0, -1)] + [(x, z0) for x in range(x0, x1)] \
        + [(x1, z) for z in range(z0, z1)] + [(x, z1) for x in range(x1, x0, -1)]
    i = cells.index(start)
    return cells[i:] + cells[:i]


cells = ring_cells((36, 56)) * 2
y, i, n = 15, 0, 0
spiral = []
while y <= 39:
    x, z = cells[i]
    spiral.append((x, z, y))
    # The first loop and a bit: every other cell (one-block gaps). The last stretch: every third (two-block gaps).
    i += 2 if y < 32 else 3
    y += 1
for x, z, sy in spiral:
    step(4, x, z, x, z, sy)
last_x, last_z, last_y = spiral[-1]
TOP_Y = last_y + 1
step(5, TOWER[0], TOWER[1], TOWER[2], TOWER[3], TOP_Y)
CHECKPOINTS[5] = ((TOWER[0] + TOWER[2]) // 2, TOP_Y, (TOWER[1] + TOWER[3]) // 2)

# Stage 5: the final leap east onto a floating isle, three across and one down.
ISLE = (48, 55, 54, 61, TOP_Y - 1)
step(5, *ISLE)
Y0 = TOP_Y - 1
CHECKPOINTS[6] = (51, Y0, 58)

# Stage 6: sky lanterns. Single-block posts (diagonals, step-ups), a beam for a run-up, a three-block leap.
LANTERNS = [(57, 58, 0), (59, 56, 1), (62, 56, 1), (64, 58, 2), (67, 60, 2), (69, 62, 3)]
for x, z, dy in LANTERNS:
    step(6, x, z, x, z, Y0 + dy)
LANTERN_BEAM = (71, 62, 73, 62, Y0 + 3)
step(6, *LANTERN_BEAM)
PLAT7 = (77, 60, 79, 64, Y0 + 3)
step(6, *PLAT7)
CHECKPOINTS[7] = (78, Y0 + 3, 62)

# Stage 7: the broken aqueduct. Down one and three across, then two-by-two diagonals onto single blocks.
AQUEDUCT = [(83, 62, 2), (86, 65, 2), (89, 68, 2), (91, 70, 3), (93, 72, 4), (95, 74, 5)]
for x, z, dy in AQUEDUCT:
    step(7, x, z, x, z, Y0 + dy)
AQ_BEAM = (97, 74, 100, 74, Y0 + 5)
step(7, *AQ_BEAM)
PLAT8 = (104, 72, 106, 76, Y0 + 5)
step(7, *PLAT8)
CHECKPOINTS[8] = (105, Y0 + 5, 74)

# Stage 8: royal banners. Single blocks up and across, one more two-by-two diagonal, then the last isle.
BANNERS = [(108, 71, 6), (110, 69, 7), (113, 66, 7), (115, 64, 8), (118, 64, 8), (121, 62, 8)]
for x, z, dy in BANNERS:
    step(8, x, z, x, z, Y0 + dy)
LAST_ISLE = (124, 58, 130, 64, Y0 + 6)
step(8, *LAST_ISLE)
FINISH = (127, Y0 + 6, 61)

SX, SZ = 134, 80
SY = TOP_Y + 14


# ---- the build ----
def isle(ix0, iz0, ix1, iz1, iy):
    """A small floating isle: Edolas grass on top, a tapering underside."""
    cx, cz = (ix0 + ix1) / 2, (iz0 + iz1) / 2
    for depth in range(0, 7):
        r = 3.6 - depth * 0.55
        for x in range(ix0 - 1, ix1 + 2):
            for z in range(iz0 - 1, iz1 + 2):
                if (x - cx) ** 2 + (z - cz) ** 2 <= r * r or (depth == 0 and ix0 <= x <= ix1 and iz0 <= z <= iz1):
                    name = f"{NS}:edolas_grass_block" if depth == 0 else f"{NS}:edolas_dirt" if depth < 3 else "minecraft:stone"
                    put(x, iy - 1 - depth, z, name, **({"snowy": False} if depth == 0 else {}))


def build():
    # Ground: the plaza, and a grass floor under the whole course so a fall lands somewhere.
    fill(0, 0, 0, SX - 1, 0, SZ - 1, f"{NS}:edolas_grass_block", snowy=False)
    fill(PLAZA[0], 0, PLAZA[1], PLAZA[2], 0, PLAZA[3], "minecraft:polished_andesite")
    for x in range(PLAZA[0], PLAZA[2] + 1, 4):
        put(x, 1, PLAZA[1], "minecraft:lantern", hanging=False, waterlogged=False)

    # Stage 1: stairs (as full blocks so every step is a clean jump) and the wall with merlons on both sides.
    for (_, x0, z0, x1, z1, y) in route[1:6]:
        fill(x0, 1, z0, x1, y - 1, z1, "minecraft:stone_bricks")
    for (_, x0, z0, x1, z1, y) in route[6:10]:
        fill(x0, 1, z0, x1, y - 1, z1, "minecraft:stone_bricks")
        fill(x0, y - 1, z0, x1, y - 1, z1, "minecraft:polished_andesite")
        for z in range(z0, z1 + 1, 2):
            put(x0 - 1, y - 2, z, "minecraft:stone_bricks")
            put(x0 - 1, y - 1, z, "minecraft:stone_bricks")
            put(x1 + 1, y - 2, z, "minecraft:stone_bricks")
            put(x1 + 1, y - 1, z, "minecraft:stone_bricks")
        put(x0 - 1, y, z0, "minecraft:stone_brick_wall", up=True)

    # Stage 2: town houses. Walls of terracotta with windows, a dark-oak roof deck.
    colours = ["white_terracotta", "light_blue_terracotta", "yellow_terracotta", "pink_terracotta", "lime_terracotta"]
    for (x0, z0, x1, z1, y), colour in zip(ROOFS, colours):
        fill(x0, 1, z0, x1, y - 2, z1, f"minecraft:{colour}")
        for wy in range(2, y - 2, 3):
            for x in range(x0 + 1, x1, 2):
                put(x, wy, z0, "minecraft:glass")
                put(x, wy, z1, "minecraft:glass")
        fill(x0, y - 1, z0, x1, y - 1, z1, "minecraft:dark_oak_planks")
        put(x0 + 1, 1, z0, "minecraft:dark_oak_door", facing="north", half="lower", hinge="left", open=False,
            powered=False)
        put(x0 + 1, 2, z0, "minecraft:dark_oak_door", facing="north", half="upper", hinge="left", open=False,
            powered=False)

    # Stage 3: carnival pillars in bright concrete, a rail beam on striped posts.
    landing = route[[r[0] for r in route].index(3)]
    fill(landing[1], 1, landing[2], landing[3], landing[5] - 1, landing[4], "minecraft:red_concrete")
    fill(landing[1], landing[5] - 1, landing[2], landing[3], landing[5] - 1, landing[4], "minecraft:white_concrete")
    for (x, z, y), c in zip(PILLARS, ["yellow", "cyan", "magenta"]):
        for py in range(1, y):
            put(x, py, z, f"minecraft:{c if py % 2 else 'white'}_concrete")
    bx0, bz, bx1, _, by = BEAM
    fill(bx0, by - 1, bz, bx1, by - 1, bz, "minecraft:orange_concrete")
    for x in range(bx0, bx1 + 1):
        put(x, by, bz, "minecraft:rail", shape="east_west", waterlogged=False)
    for x in (bx0, bx1):
        for py in range(1, by - 1):
            put(x, py, bz, "minecraft:red_concrete" if py % 2 else "minecraft:white_concrete")
    lst = [r for r in route if r[0] == 3][-1]
    fill(lst[1], 1, lst[2], lst[3], lst[5] - 1, lst[4], "minecraft:purple_concrete")

    # Stage 4: the tower (white, with a lacrima-blue band), its ledge, and the spiral steps on thin posts.
    tx0, tz0, tx1, tz1 = TOWER
    for x in range(tx0, tx1 + 1):
        for z in range(tz0, tz1 + 1):
            corner = (x in (tx0, tx1)) and (z in (tz0, tz1))
            for ty in range(1, TOP_Y):
                if corner and ty < TOP_Y - 1:
                    continue
                band = ty % 8 == 0
                put(x, ty, z, "minecraft:light_blue_concrete" if band else "minecraft:white_concrete")
    lx0, lz0, lx1, lz1, ly = LEDGE
    fill(lx0, 1, lz0, lx1, ly - 1, lz1, "minecraft:quartz_bricks")
    for x, z, sy in spiral:
        put(x, sy - 1, z, "minecraft:quartz_block")
        put(x, sy - 2, z, "minecraft:quartz_pillar", axis="y")
    # The tower top: a deck with lamps set into its corners.
    fill(tx0, TOP_Y - 1, tz0, tx1, TOP_Y - 1, tz1, "minecraft:smooth_quartz")
    for x, z in ((tx0, tz0), (tx1, tz0), (tx0, tz1), (tx1, tz1)):
        put(x, TOP_Y - 1, z, "minecraft:sea_lantern")  # set into the deck, flush

    # Stage 5: the floating isle (checkpoint 6), and the last isle at the end of stage 8.
    isle(*ISLE)
    put(ISLE[2], ISLE[4], ISLE[1], f"{NS}:lacrima_ore")
    put(ISLE[2], ISLE[4], ISLE[3], "minecraft:lantern", hanging=False, waterlogged=False)
    isle(*LAST_ISLE)
    lx0, lz0, lx1, lz1, ly = LAST_ISLE
    for x, z in ((lx0, lz0), (lx1, lz0), (lx0, lz1), (lx1, lz1)):
        put(x, ly, z, "minecraft:gold_block")
        put(x, ly + 1, z, "minecraft:end_rod", facing="up")
    put(lx1, ly, (lz0 + lz1) // 2, f"{NS}:lacrima_ore")

    # Stage 6: lantern posts: a lacrima-blue glass cap on a quartz post, with a lantern hung under the cap's
    # neighbour so the posts glow at night. The beam is a quartz slab-like walk on two posts.
    for x, z, dy in LANTERNS + [(LANTERN_BEAM[0], LANTERN_BEAM[1], 3), (LANTERN_BEAM[2], LANTERN_BEAM[1], 3)]:
        y = Y0 + dy
        put(x, y - 1, z, "minecraft:light_blue_stained_glass")
        put(x, y - 2, z, "minecraft:sea_lantern")
        for py in range(y - 8, y - 2):
            put(x, py, z, "minecraft:chain", axis="y", waterlogged=False)
    bx0, bz, bx1, _, by = LANTERN_BEAM
    fill(bx0, by - 1, bz, bx1, by - 1, bz, "minecraft:smooth_quartz")
    px0, pz0, px1, pz1, py = PLAT7
    fill(px0, py - 1, pz0, px1, py - 1, pz1, "minecraft:quartz_bricks")
    fill(px0, py - 2, pz0, px1, py - 2, pz1, "minecraft:chiseled_quartz_block")
    for x, z in ((px0, pz0), (px1, pz0), (px0, pz1), (px1, pz1)):
        put(x, py - 3, z, "minecraft:lantern", hanging=True, waterlogged=False)

    # Stage 7: the broken aqueduct: stone-brick piers down to the ground, mossy and cracked, arches between the
    # last few, the beam as the aqueduct's surviving channel.
    import random
    rnd = random.Random(7)
    piers = AQUEDUCT + [(AQ_BEAM[0], AQ_BEAM[1], 5), (AQ_BEAM[2], AQ_BEAM[1], 5)]
    for x, z, dy in piers:
        top = Y0 + dy - 1
        for py in range(1, top + 1):
            r = rnd.random()
            name = "minecraft:mossy_stone_bricks" if r < 0.25 else "minecraft:cracked_stone_bricks" if r < 0.45 else "minecraft:stone_bricks"
            put(x, py, z, name)
        put(x, top, z, "minecraft:chiseled_stone_bricks")
    ax0, az, ax1, _, ay = AQ_BEAM
    fill(ax0, ay - 1, az, ax1, ay - 1, az, "minecraft:stone_bricks")
    for x in range(ax0 + 1, ax1):
        put(x, ay - 2, az, "minecraft:stone_brick_stairs", facing="west" if x == ax0 + 1 else "east", half="top",
            shape="straight", waterlogged=False)
    px0, pz0, px1, pz1, py = PLAT8
    fill(px0, 1, pz0, px1, py - 1, pz1, "minecraft:stone_bricks")
    fill(px0, py - 1, pz0, px1, py - 1, pz1, "minecraft:polished_andesite")
    for z in range(pz0, pz1 + 1):
        if z % 2 == 0:
            put(px0 - 1, 1, z, "minecraft:mossy_stone_bricks")

    # Stage 8: royal banners: polished blackstone posts with gold caps, a red banner on each post's side.
    for x, z, dy in BANNERS:
        y = Y0 + dy
        put(x, y - 1, z, "minecraft:gold_block")
        for py in range(y - 7, y - 1):
            put(x, py, z, "minecraft:polished_blackstone_wall", up=True, north="none", south="none", east="none",
                west="none", waterlogged=False)
        put(x, y - 3, z - 1, "minecraft:red_wall_banner", facing="north")

    # Pads.
    put(*START, f"{NS}:parkour_start")
    for stage, (x, y, z) in CHECKPOINTS.items():
        put(x, y, z, f"{NS}:parkour_checkpoint", stage=stage)
    put(*FINISH, f"{NS}:parkour_finish")


# ---- the jump check ----
PASSABLE = ("minecraft:air", "minecraft:rail", "minecraft:end_rod", "minecraft:red_wall_banner", f"{NS}:parkour_start", f"{NS}:parkour_checkpoint",
            f"{NS}:parkour_finish", "minecraft:lantern")


def solid(x, y, z):
    return grid.get((x, y, z), ("minecraft:air",))[0] not in PASSABLE


def gap(a, b):
    """Air blocks between two platforms' edges, horizontally (diagonals by Pythagoras)."""
    gx = max(0, b[1] - a[3] - 1, a[1] - b[3] - 1)
    gz = max(0, b[2] - a[4] - 1, a[2] - b[4] - 1)
    return math.hypot(gx, gz), gx, gz


# What vanilla movement allows (with a sprint jump), kept a little inside the real limits.
def allowed(dy):
    return 3.0 if dy == 0 else 2.0 if dy == 1 else 4.0 if dy < 0 else -1


def check():
    problems = []
    for a, b in zip(route, route[1:]):
        dy = b[5] - a[5]
        g, gx, gz = gap(a, b)
        if dy > 1:
            problems.append(f"{a} -> {b}: {dy} up is too high")
        elif g > allowed(dy):
            problems.append(f"{a} -> {b}: gap {g:.2f} with dy {dy} (allowed {allowed(dy)})")
        if g >= 2.9:  # a long jump needs a run-up on the take-off platform
            run = (a[3] - a[1] + 1) if gx >= gz else (a[4] - a[2] + 1)
            if run < 3:
                problems.append(f"{a} -> {b}: no run-up for a {g:.1f} gap")
        # Head room along the jump line (nearest edges; the middle of any overlap): the take-off and landing
        # columns need two clear blocks above their own surface, the air between needs clearing up to two
        # blocks above the higher platform.
        p, q = [], []
        for lo_a, hi_a, lo_b, hi_b in ((a[1], a[3], b[1], b[3]), (a[2], a[4], b[2], b[4])):
            lo, hi = max(lo_a, lo_b), min(hi_a, hi_b)
            if lo <= hi:
                p.append((lo + hi) // 2); q.append((lo + hi) // 2)
            elif hi_a < lo_b:
                p.append(hi_a); q.append(lo_b)
            else:
                p.append(lo_a); q.append(hi_b)
        steps_n = max(abs(q[0] - p[0]), abs(q[1] - p[1]), 1) * 4
        top = max(a[5], b[5]) + 2
        seen = set()
        for k in range(steps_n + 1):
            t = k / steps_n
            x, z = round(p[0] + (q[0] - p[0]) * t), round(p[1] + (q[1] - p[1]) * t)
            if (x, z) in seen:
                continue
            seen.add((x, z))
            on_a = a[1] <= x <= a[3] and a[2] <= z <= a[4]
            on_b = b[1] <= x <= b[3] and b[2] <= z <= b[4]
            floor = a[5] if on_a else b[5] if on_b else min(a[5], b[5])
            for y in range(floor, top + 1):
                if solid(x, y, z):
                    problems.append(f"{a} -> {b}: blocked at {x},{y},{z} by {grid[(x, y, z)][0]}")
                    break
    # Every pad stands on something solid.
    for (x, y, z) in [START, FINISH, *CHECKPOINTS.values()]:
        if not solid(x, y - 1, z):
            problems.append(f"pad at {x},{y},{z} floats")
    return problems


# ---- the pads' art and data, the advancements, lang ----
ASSETS = Path("common/src/main/resources/assets/arcaneguilds")
INK = (22, 18, 31)


def pad_textures():
    from PIL import Image
    out = {}
    # Start: a green plate with a gold arrow pointing on.
    img = Image.new("RGBA", (16, 16), (70, 170, 120, 255))
    for i in range(16):
        img.putpixel((i, 0), INK + (255,)); img.putpixel((i, 15), INK + (255,))
        img.putpixel((0, i), INK + (255,)); img.putpixel((15, i), INK + (255,))
    for y in range(3, 13):
        w = max(0, 5 - abs(y - 5)) if y < 8 else 1
        for x in range(8 - w, 8 + w + 1):
            img.putpixel((x, y), (242, 214, 134, 255))
    out["parkour_start"] = img
    # Checkpoint: a teal plate with a ring and a lacrima diamond.
    img = Image.new("RGBA", (16, 16), (52, 130, 140, 255))
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if x in (0, 15) or y in (0, 15):
                img.putpixel((x, y), INK + (255,))
            elif 5.2 < d < 6.6:
                img.putpixel((x, y), (150, 248, 232, 255))
            elif abs(x - 7.5) + abs(y - 7.5) <= 3:
                img.putpixel((x, y), (86, 224, 208, 255))
    out["parkour_checkpoint"] = img
    # Finish: gold and ink checks.
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), (242, 200, 90, 255) if (x // 4 + y // 4) % 2 == 0 else (40, 34, 52, 255))
    out["parkour_finish"] = img
    return out


def course():
    """Every jump, for the game to tell a landing from a fall (ParkourCourse): stage, from, to as [x0, z0, x1, z1, feet y].
    Same form as royal_city.json's. Section n ends on checkpoint n, and the next one starts there."""
    jumps, section = [], 1
    for a, b in zip(route, route[1:]):
        jumps.append({"stage": section, "from": [a[1], a[2], a[3] + 1, a[4] + 1, a[5]], "to": [b[1], b[2], b[3] + 1, b[4] + 1, b[5]]})
        cp = CHECKPOINTS.get(section)
        if cp and b[1] <= cp[0] <= b[3] and b[2] <= cp[2] <= b[4] and b[5] == cp[1]:
            section += 1
    assert section == len(CHECKPOINTS) + 1, "a checkpoint isn't on the route"
    return jumps


def pads_and_data():
    for name, img in pad_textures().items():
        img.save(ASSETS / f"textures/block/{name}.png")
        (ASSETS / f"models/block/{name}.json").write_text(json.dumps(
            {"parent": "minecraft:block/pressure_plate_up", "textures": {"texture": f"{NS}:block/{name}"}}, indent=2) + "\n")
        (ASSETS / f"models/item/{name}.json").write_text(json.dumps({"parent": f"{NS}:block/{name}"}, indent=2) + "\n")
        variants = {f"stage={i}": {"model": f"{NS}:block/{name}"} for i in range(1, 10)}
        (ASSETS / f"blockstates/{name}.json").write_text(json.dumps({"variants": variants}, indent=2) + "\n")
        (DATA / f"loot_table/blocks/{name}.json").write_text(json.dumps({"type": "minecraft:block", "pools": [
            {"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": f"{NS}:{name}"}],
             "conditions": [{"condition": "minecraft:survives_explosion"}]}]}, indent=2) + "\n")
    adv = DATA / "advancement/edolas"
    adv.mkdir(parents=True, exist_ok=True)
    (adv / "root.json").write_text(json.dumps({
        "display": {"icon": {"id": f"{NS}:lacrima_shard"}, "title": "Edolas",
                    "description": "Cross into the world where magic runs out",
                    "background": f"{NS}:textures/block/edolas_grass_block_top.png",
                    "show_toast": False, "announce_to_chat": False},
        "criteria": {"entered": {"trigger": "minecraft:changed_dimension", "conditions": {"to": f"{NS}:edolas"}}}},
        indent=2) + "\n")
    (adv / "wall_runner.json").write_text(json.dumps({
        "parent": f"{NS}:edolas/root",
        "display": {"icon": {"id": "minecraft:feather"}, "title": "Wall Runner",
                    "description": "Clear the Capital Parkour", "frame": "challenge",
                    "show_toast": True, "announce_to_chat": True},
        "criteria": {"cleared": {"trigger": "minecraft:impossible"}}}, indent=2) + "\n")
    lang = ASSETS / "lang/en_us.json"
    data = json.loads(lang.read_text())
    data.update({f"block.{NS}.parkour_start": "Parkour Start Pad", f"block.{NS}.parkour_checkpoint": "Parkour Checkpoint",
                 f"block.{NS}.parkour_finish": "Parkour Finish Pad"})
    lang.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n")
    print("wrote the pads, advancements and lang")


def main():
    pads_and_data()
    build()
    problems = check()
    if problems:
        print("\n".join(problems))
        raise SystemExit(f"{len(problems)} problem(s) with the course")
    # Air is written only near the route (and over the plaza), so trees there are cleared out of every jump line
    # without the template carrying half a million air blocks (placing that stalls a server for seconds).
    near = set()
    for (_, x0, z0, x1, z1, y) in route:
        for x in range(x0 - 3, x1 + 4):
            for z in range(z0 - 3, z1 + 4):
                near.add((x, z))
    for x in range(PLAZA[0] - 2, PLAZA[2] + 3):
        for z in range(PLAZA[1] - 2, PLAZA[3] + 3):
            near.add((x, z))
    palette, index, blocks = [], {}, []
    for y in range(SY):
        for z in range(SZ):
            for x in range(SX):
                if (x, y, z) not in grid and ((x, z) not in near or y == 0):
                    continue
                state = grid.get((x, y, z), ("minecraft:air", ()))
                if state not in index:
                    index[state] = len(palette)
                    entry = {"Name": state[0]}
                    if state[1]:
                        entry["Properties"] = {k: v for k, v in state[1]}
                    palette.append(entry)
                blocks.append({"pos": [nbtlib.Int(x), nbtlib.Int(y), nbtlib.Int(z)], "state": nbtlib.Int(index[state])})
    root = {"DataVersion": nbtlib.Int(nbtlib.DATA_VERSION), "size": [nbtlib.Int(SX), nbtlib.Int(SY), nbtlib.Int(SZ)],
            "palette": palette, "blocks": blocks, "entities": []}
    out = DATA / "structure/edolas/capital_parkour.nbt"
    nbtlib.write_nbt(out, root)
    jumps = len(route) - 1
    widest = max(gap(a, b)[0] for a, b in zip(route, route[1:]))
    print("wrote", out, f"({SX}x{SY}x{SZ}, {len(palette)} block states, {jumps} jumps, widest gap {widest:.1f})")
    meta = {
        "_comment": "Positions are inside the template (x, y, z from its corner). Placed with the start pad at the "
                    "staff member's feet. A hand-built course only needs the pads; this file is for the placeholder.",
        "template": f"{NS}:edolas/capital_parkour",
        "start": list(START),
        "board": list(BOARD),
        "stages": STAGES,
        "finish": list(FINISH),
        "checkpoints": {str(k): list(v) for k, v in CHECKPOINTS.items()},
    }
    path = DATA / "edolas/parkour.json"
    text = json.dumps(meta, indent=2)[:-2] + ',\n  "course": [\n' + ",\n".join("    " + json.dumps(j) for j in course()) + "\n  ]\n}\n"
    json.loads(text)
    path.write_text(text)
    print("wrote", path)


if __name__ == "__main__":
    main()
