#!/usr/bin/env python3
"""Generate the placeholder sky builds for Extalia (plan step E3.5). Original builds, made by code.

  data/arcaneguilds/structure/edolas/extalia_palace.nbt    the palace on the island's peak
  data/arcaneguilds/structure/edolas/extalia_house_<n>.nbt  round cat-kingdom houses (two colourways)
  data/arcaneguilds/structure/edolas/lacrima_crystal.nbt    the giant crystal on the Lacrima Isle
  data/arcaneguilds/structure/edolas/exile_farm.nbt         the exiled couple's cottage and fields
  data/arcaneguilds/edolas/sky.json                          island sizes, offsets and the marked spots

The islands themselves (rock, soil, grass) are carved in Java from a seeded shape, so only the buildings are
templates. Templates hold only their solid blocks: the sky around them is left alone.

The look is our own: pale stone, rose and butter terracotta, sky-blue domes, and roofs that end in two small
peaks like ears. No canon emblems. To swap in a hand-built palace, save it as `arcaneguilds:edolas/extalia_palace`
and update the spots in sky.json.

Run from the repository root:
    python3 tools/art/edolas/make_extalia.py
"""
import json
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import make_guild_hall as nbtlib  # noqa: E402  (its minimal NBT writer)

DATA = Path("common/src/main/resources/data/arcaneguilds")
NS = "arcaneguilds"


class Build:
    """A sparse block grid: only what is put is written."""

    def __init__(self):
        self.grid = {}

    def put(self, x, y, z, name, **props):
        if name is None:
            self.grid.pop((x, y, z), None)
            return
        if ":" not in name:
            name = "minecraft:" + name
        self.grid[(x, y, z)] = (name, tuple(sorted((k, str(v).lower()) for k, v in props.items())))

    def fill(self, x0, y0, z0, x1, y1, z1, name, **props):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.put(x, y, z, name, **props)

    def disc(self, cx, y, cz, r, name, **props):
        for x in range(math.floor(cx - r), math.ceil(cx + r) + 1):
            for z in range(math.floor(cz - r), math.ceil(cz + r) + 1):
                if (x - cx) ** 2 + (z - cz) ** 2 <= r * r + 0.5:
                    self.put(x, y, z, name, **props)

    def ring(self, cx, y, cz, r, name, width=1.0, **props):
        for x in range(math.floor(cx - r - 1), math.ceil(cx + r) + 2):
            for z in range(math.floor(cz - r - 1), math.ceil(cz + r) + 2):
                d = math.hypot(x - cx, z - cz)
                if r - width < d <= r + 0.5:
                    self.put(x, y, z, name, **props)

    def at(self, x, y, z):
        return self.grid.get((x, y, z), (None,))[0]

    def size(self):
        xs = [p[0] for p in self.grid]
        ys = [p[1] for p in self.grid]
        zs = [p[2] for p in self.grid]
        return max(xs) + 1, max(ys) + 1, max(zs) + 1

    def save(self, name):
        assert min(p[0] for p in self.grid) >= 0 and min(p[1] for p in self.grid) >= 0 and min(p[2] for p in self.grid) >= 0
        sx, sy, sz = self.size()
        palette, index, blocks = [], {}, []
        for (x, y, z), state in sorted(self.grid.items(), key=lambda kv: (kv[0][1], kv[0][2], kv[0][0])):
            if state not in index:
                index[state] = len(palette)
                entry = {"Name": state[0]}
                if state[1]:
                    entry["Properties"] = {k: v for k, v in state[1]}
                palette.append(entry)
            blocks.append({"pos": [nbtlib.Int(x), nbtlib.Int(y), nbtlib.Int(z)], "state": nbtlib.Int(index[state])})
        root = {"DataVersion": nbtlib.Int(nbtlib.DATA_VERSION), "size": [nbtlib.Int(sx), nbtlib.Int(sy), nbtlib.Int(sz)],
                "palette": palette, "blocks": blocks, "entities": []}
        out = DATA / f"structure/edolas/{name}.nbt"
        nbtlib.write_nbt(out, root)
        print("wrote", out, f"({sx}x{sy}x{sz}, {len(blocks)} blocks, {len(palette)} states)")
        return sx, sy, sz


def ear_roof(b, cx, y0, cz, r, tile, trim, tip="gold_block", ears_along_x=True):
    """A stepped cone roof whose top splits into two little peaks (ears)."""
    y = y0
    rr = r
    while rr > 1.6:
        b.disc(cx, y, cz, rr, tile)
        b.ring(cx, y, cz, rr, trim if y == y0 else tile)
        rr -= 1.0 if rr > 4 else 0.8
        y += 1
    # The two ears: short spires left and right of the apex, a dip between them.
    off = max(1, round(rr + 0.5))
    for s in (-1, 1):
        ex, ez = (cx + s * off, cz) if ears_along_x else (cx, cz + s * off)
        b.put(round(ex), y, round(ez), tile)
        b.put(round(ex), y + 1, round(ez), tile)
        b.put(round(ex), y + 2, round(ez), tip)
    b.put(round(cx), y, round(cz), tile)
    return y + 2


def window_ring(b, cx, y, cz, r, glass, every=4):
    n = 0
    for x in range(math.floor(cx - r - 1), math.ceil(cx + r) + 2):
        for z in range(math.floor(cz - r - 1), math.ceil(cz + r) + 2):
            d = math.hypot(x - cx, z - cz)
            if r - 1 < d <= r + 0.5:
                ang = math.atan2(z - cz, x - cx)
                k = int(round((ang + math.pi) / (2 * math.pi) * every * 4))
                if k % 4 == 0:
                    b.put(x, y, z, glass)
                    n += 1
    return n


# ---------------------------------------------------------------- palace
def palace():
    b = Build()
    C = 24                  # centre (x and z); the template is 49 wide
    GROUND = 2              # y of the courtyard floor; 0..1 is a foundation plug sunk into the island

    # Foundation and courtyard: a round terrace of pale stone with a rose-terracotta rim and a low wall.
    for y in range(GROUND):
        b.disc(C, y, C, 23 - (GROUND - y), "stone_bricks")
    b.disc(C, GROUND, C, 23, "smooth_quartz")
    for r in range(4, 23, 5):
        b.ring(C, GROUND, C, r, "pink_terracotta")
    b.ring(C, GROUND, C, 23, "polished_diorite")
    b.ring(C, GROUND + 1, C, 23, "quartz_bricks")
    for x in range(C - 23, C + 24):
        for z in range(C - 23, C + 24):
            d = math.hypot(x - C, z - C)
            if 22.5 < d <= 23.5 and (x + z) % 3 == 0:
                b.put(x, GROUND + 2, z, "quartz_slab", type="bottom")
    # The gate gap in the low wall (north, -z), with an arch.
    for x in range(C - 2, C + 3):
        for z in range(0, 4):
            b.put(x, GROUND + 1, z, None)
            b.put(x, GROUND + 2, z, None)
    for y in range(GROUND + 1, GROUND + 7):
        b.put(C - 3, y, 1, "quartz_pillar")
        b.put(C + 3, y, 1, "quartz_pillar")
    for x in range(C - 3, C + 4):
        b.put(x, GROUND + 7, 1, "pink_terracotta")
    for x in range(C - 2, C + 3):
        b.put(x, GROUND + 8 if abs(x - C) <= 1 else GROUND + 7, 1, "pink_terracotta")
    b.put(C, GROUND + 9, 1, "gold_block")
    # A path from the gate to the keep.
    for z in range(1, C - 8):
        for x in range(C - 1, C + 2):
            b.put(x, GROUND, z, "yellow_terracotta" if x == C else "smooth_sandstone")

    # The keep: a round tower of quartz with a rose band, blue windows and a sky-blue dome with ears.
    R = 9
    TOP = GROUND + 17
    for y in range(GROUND + 1, TOP):
        wall = "quartz_bricks"
        if y in (GROUND + 1,):
            wall = "polished_diorite"
        if y in (GROUND + 7, TOP - 1):
            wall = "pink_terracotta"
        b.ring(C, y, C, R, wall, width=1.2)
    for y in (GROUND + 3, GROUND + 4, GROUND + 10, GROUND + 11, GROUND + 12):
        window_ring(b, C, y, C, R, "light_blue_stained_glass", every=4)
    b.disc(C, GROUND, C, R - 1, "purpur_block")
    b.disc(C, GROUND, C, R - 3, "smooth_quartz")
    # Upper floor (a gallery ring) and a dome.
    b.ring(C, GROUND + 8, C, R - 1, "smooth_quartz", width=2.5)
    for dy in range(0, R + 1):
        rr = math.sqrt(max(0.0, (R + 1) ** 2 - (dy * 1.15) ** 2))
        if rr < 1:
            break
        b.ring(C, TOP + dy, C, rr, "light_blue_concrete" if dy % 3 else "light_blue_terracotta", width=1.6)
    for dx, dz in ((-1, 0), (1, 0), (0, -1), (0, 1), (0, 0)):
        b.put(C + dx, TOP + R, C + dz, "light_blue_concrete")
    # Two ears on the dome.
    for s in (-1, 1):
        x = C + s * 4
        for i, y in enumerate(range(TOP + R - 3, TOP + R + 4)):
            w = 2 if i < 3 else (1 if i < 6 else 0)
            for dx in range(-w, w + 1):
                for dz in range(-w, w + 1):
                    if abs(dx) + abs(dz) <= w:
                        b.put(x + dx, y, C + dz, "light_blue_concrete")
            b.put(x, y, C, "pink_concrete" if 1 <= i <= 4 else "light_blue_concrete")
        b.put(x, TOP + R + 4, C, "gold_block")
    # Rose eaves under the dome, gold beads.
    b.ring(C, TOP, C, R + 1.6, "pink_terracotta", width=1)
    for x in range(C - R - 2, C + R + 3):
        for z in range(C - R - 2, C + R + 3):
            d = math.hypot(x - C, z - C)
            if R + 1.1 < d <= R + 2.1 and (x * 7 + z * 3) % 5 == 0:
                b.put(x, TOP - 1, z, "gold_block")
    # The keep's door (north), carved through the wall.
    for y in range(GROUND + 1, GROUND + 5):
        for x in range(C - 1, C + 2):
            for z in range(C - R - 1, C - R + 2):
                b.put(x, y, z, None)
    b.put(C - 2, GROUND + 5, C - R, "pink_terracotta")
    b.put(C + 2, GROUND + 5, C - R, "pink_terracotta")
    for x in range(C - 1, C + 2):
        b.put(x, GROUND + 5, C - R, "gold_block" if x == C else "pink_terracotta")

    # Throne: on a dais at the back (south) of the keep.
    b.fill(C - 2, GROUND + 1, C + 5, C + 2, GROUND + 1, C + 7, "purpur_block")
    b.put(C, GROUND + 2, C + 6, "gold_block")
    b.put(C, GROUND + 3, C + 7, "gold_block")
    b.put(C, GROUND + 4, C + 7, "light_blue_concrete")
    b.put(C - 1, GROUND + 2, C + 6, "purple_carpet")
    b.put(C + 1, GROUND + 2, C + 6, "purple_carpet")
    for z in range(C - R + 1, C + 5):
        b.put(C, GROUND + 1, z, "purple_carpet")
    # Lights inside.
    for dx, dz in ((-6, 0), (6, 0), (-5, -4), (5, -4), (-4, 4), (4, 4)):
        b.put(C + dx, GROUND, C + dz, "sea_lantern")

    # The sealed archive: a small room behind the throne, under the gallery, with a lectern among shelves.
    AR = (C, GROUND + 1, C + 8)
    for x in range(C - 3, C + 4):
        for y in range(GROUND + 1, GROUND + 4):
            b.put(x, y, C + 8, None)
    for x in (C - 3, C + 3):
        for y in range(GROUND + 1, GROUND + 4):
            b.put(x, y, C + 8, "bookshelf")
    b.put(AR[0], AR[1], AR[2], "lectern", facing="north", has_book=False, powered=False)
    b.put(C - 2, GROUND + 3, C + 8, "lantern", hanging=False)

    # Four towers around the keep, each with an ear roof. Tower doors face the keep.
    for (tx, tz, tile) in ((C - 15, C - 10, "pink_terracotta"), (C + 15, C - 10, "yellow_terracotta"),
                           (C - 15, C + 11, "yellow_terracotta"), (C + 15, C + 11, "pink_terracotta")):
        th = GROUND + 13
        for y in range(GROUND + 1, th):
            b.ring(tx, y, tz, 3.6, "quartz_bricks" if y % 6 else "pink_terracotta", width=1.2)
        b.disc(tx, GROUND, tz, 3, "smooth_quartz")
        for y in (GROUND + 4, GROUND + 9):
            window_ring(b, tx, y, tz, 3.6, "light_blue_stained_glass", every=2)
        b.ring(tx, th, tz, 4.6, tile, width=1.5)
        ear_roof(b, tx, th + 1, tz, 4.2, tile, "white_terracotta", ears_along_x=True)
        b.put(tx, GROUND + 1, tz, "sea_lantern")
        # A rose bridge from the tower top to the keep's gallery would come with a hand build; here, a flag post.
    # Flower beds and little lanterns around the courtyard.
    for i in range(12):
        a = i / 12 * 2 * math.pi
        x, z = round(C + math.cos(a) * 19), round(C + math.sin(a) * 19)
        if abs(x - C) <= 2 and z < C:
            continue
        b.put(x, GROUND + 1, z, ("pink_tulip", "allium", "blue_orchid", "azure_bluet")[i % 4])
        b.put(x, GROUND, z, "grass_block")
        xl, zl = round(C + math.cos(a + 0.26) * 20.5), round(C + math.sin(a + 0.26) * 20.5)
        b.put(xl, GROUND + 1, zl, "lantern", hanging=False)

    size = b.save("extalia_palace")
    return {
        "template": f"{NS}:edolas/extalia_palace",
        "size": list(size),
        "ground_level": GROUND,
        "centre": [C, GROUND, C],
        "throne": [C, GROUND + 2, C + 6],
        "archive": list(AR),
        "gate": [C, GROUND + 1, 1],
    }


# ---------------------------------------------------------------- houses
def house(n, wall, band, roof, trim):
    b = Build()
    C = 5
    G = 1
    b.disc(C, 0, C, 4.4, "stone_bricks")
    b.disc(C, G, C, 3.8, "spruce_planks")
    for y in range(G + 1, G + 6):
        b.ring(C, y, C, 4.2, band if y == G + 5 else wall, width=1.2)
    window_ring(b, C, G + 3, C, 4.2, "light_blue_stained_glass", every=2)
    # Door (north).
    for y in (G + 1, G + 2):
        b.put(C, y, C - 4, None)
    b.put(C, G + 1, C - 4, "spruce_door", facing="south", half="lower", hinge="left", open=False, powered=False)
    b.put(C, G + 2, C - 4, "spruce_door", facing="south", half="upper", hinge="left", open=False, powered=False)
    b.put(C - 1, G + 3, C - 5, "lantern", hanging=False)
    b.put(C, G, C - 5, "spruce_slab", type="bottom")
    # Roof.
    b.ring(C, G + 6, C, 5.2, roof, width=1.4)
    ear_roof(b, C, G + 7, C, 4.6, roof, trim, tip=band, ears_along_x=True)
    # Inside: a bed of cushions, a table, a lamp.
    b.put(C + 2, G + 1, C + 1, "white_wool")
    b.put(C + 2, G + 1, C + 2, f"{'pink' if n == 0 else 'yellow'}_carpet")
    b.put(C - 2, G + 1, C + 1, "spruce_fence")
    b.put(C - 2, G + 2, C + 1, "spruce_pressure_plate")
    b.put(C, G + 5, C, "lantern", hanging=True)
    # A window box outside.
    for x in (C - 2, C + 2):
        b.put(x, G + 1, C - 5, "potted_blue_orchid" if x < C else "potted_red_tulip")
    size = b.save(f"extalia_house_{n}")
    return {"template": f"{NS}:edolas/extalia_house_{n}", "size": list(size), "ground_level": G, "door": [C, G, C - 4]}


# ---------------------------------------------------------------- lacrima crystal
def crystal():
    b = Build()
    C = 10
    # A rocky seat with amethyst at its rim.
    for y in range(0, 3):
        b.disc(C, y, C, 7 - y * 0.8, "deepslate_tiles" if y else "cobbled_deepslate")
    for i in range(10):
        a = i / 10 * 2 * math.pi
        x, z = round(C + math.cos(a) * 6), round(C + math.sin(a) * 6)
        b.put(x, 1, z, "amethyst_cluster", facing="up", waterlogged=False)

    def spike(cx, cz, base_r, height, tilt_x, tilt_z, y0, glow=True):
        for i in range(height):
            t = i / height
            r = base_r * (1 - t ** 1.6) if t > 0.15 else base_r * (0.75 + t / 0.15 * 0.25)
            x = cx + tilt_x * i
            z = cz + tilt_z * i
            if r < 0.6:
                b.put(round(x), y0 + i, round(z), "light_blue_stained_glass")
                continue
            for dx in range(-math.ceil(r), math.ceil(r) + 1):
                for dz in range(-math.ceil(r), math.ceil(r) + 1):
                    # A faceted (diamond-ish) section rather than a round one.
                    if abs(dx) + abs(dz) * 0.8 <= r + 0.3:
                        inner = abs(dx) + abs(dz) * 0.8 <= r - 1.2
                        name = ("sea_lantern" if glow else "blue_ice") if inner else (
                            "light_blue_stained_glass" if (dx + dz + i) % 5 else "blue_stained_glass")
                        b.put(round(x + dx), y0 + i, round(z + dz), name)

    spike(C, C, 4.6, 34, 0.0, 0.03, 2)
    spike(C - 4, C + 2, 2.4, 16, -0.18, 0.06, 2, glow=False)
    spike(C + 4, C - 1, 2.0, 13, 0.2, -0.05, 2, glow=False)
    spike(C + 1, C + 5, 1.6, 10, 0.03, 0.22, 2, glow=False)
    spike(C - 2, C - 5, 1.6, 9, -0.05, -0.22, 2, glow=False)
    size = b.save("lacrima_crystal")
    return {"template": f"{NS}:edolas/lacrima_crystal", "size": list(size), "ground_level": 1, "centre": [C, 2, C]}


# ---------------------------------------------------------------- the exiles' farm
def farm():
    b = Build()
    G = 1
    W, D = 27, 23
    # A dirt plug under everything (the island's grass is replaced by the template's top).
    b.fill(0, 0, 0, W - 1, 0, D - 1, "dirt")
    b.fill(0, G, 0, W - 1, G, D - 1, "grass_block", snowy=False)
    # Cottage: low, timber and cream, a thatch (hay) roof with two little peaks.
    X0, Z0, X1, Z1 = 2, 2, 12, 10
    b.fill(X0, G, Z0, X1, G, Z1, "oak_planks")
    for y in range(G + 1, G + 5):
        for x in range(X0, X1 + 1):
            for z in range(Z0, Z1 + 1):
                edge = x in (X0, X1) or z in (Z0, Z1)
                if not edge:
                    continue
                corner = x in (X0, X1) and z in (Z0, Z1)
                b.put(x, y, z, "stripped_oak_log" if corner else ("white_terracotta" if y < G + 4 else "oak_planks"))
    for x in (X0 + 2, X1 - 2):
        b.put(x, G + 2, Z1, "glass_pane")
        b.put(x, G + 2, Z0, "glass_pane")
    b.put(X0, G + 2, (Z0 + Z1) // 2, "glass_pane")
    b.put(X1, G + 2, (Z0 + Z1) // 2, "glass_pane")
    door_x = (X0 + X1) // 2
    b.put(door_x, G + 1, Z1, "oak_door", facing="south", half="lower", hinge="left", open=False, powered=False)
    b.put(door_x, G + 2, Z1, "oak_door", facing="south", half="upper", hinge="left", open=False, powered=False)
    b.put(door_x - 1, G + 3, Z1 + 1, "lantern", hanging=False)
    for i in range(0, 5):
        for x in range(X0 - 1 + i, X1 + 2 - i):
            b.put(x, G + 5 + i, Z0 - 1 + i, "hay_block", axis="x")
            b.put(x, G + 5 + i, Z1 + 1 - i, "hay_block", axis="x")
        for z in range(Z0 - 1 + i, Z1 + 2 - i):
            b.put(X0 - 1 + i, G + 5 + i, z, "hay_block", axis="z")
            b.put(X1 + 1 - i, G + 5 + i, z, "hay_block", axis="z")
    for x in range(X0 + 4, X1 - 3):
        for z in range(Z0 + 4, Z1 - 3):
            b.put(x, G + 9, z, "hay_block", axis="y")
    for x in (X0 + 4, X1 - 4):
        b.put(x, G + 10, (Z0 + Z1) // 2, "hay_block", axis="y")
        b.put(x, G + 11, (Z0 + Z1) // 2, "brown_terracotta")
    # Inside: a table, a hearth, a shelf of jars.
    b.put(X0 + 2, G + 1, Z0 + 2, "campfire", lit=True, facing="south", signal_fire=False, waterlogged=False)
    b.put(X1 - 2, G + 1, Z0 + 2, "barrel", facing="up", open=False)
    b.put(X1 - 3, G + 1, Z0 + 2, "barrel", facing="up", open=False)
    b.put(door_x, G + 1, (Z0 + Z1) // 2, "oak_fence")
    b.put(door_x, G + 2, (Z0 + Z1) // 2, "oak_pressure_plate")
    b.put(door_x, G + 4, (Z0 + Z1) // 2, "lantern", hanging=True)
    for z in range(Z0 + 1, Z1):
        b.put(X0 + 1, G + 1, z, "brown_carpet")
    # Fields to the east: four strips with a water channel between each pair.
    FX0, FZ0, FX1, FZ1 = 15, 2, 25, 20
    crops = ("wheat", "carrots", "potatoes", "beetroots")
    for x in range(FX0, FX1 + 1):
        for z in range(FZ0, FZ1 + 1):
            col = x - FX0
            if col in (2, 8):
                b.put(x, G, z, "water", level=0)
                continue
            b.put(x, G, z, "farmland", moisture=7)
            crop = crops[(col // 3) % 4] if col < 9 else crops[3]
            age = 3 if crop == "beetroots" else 7
            b.put(x, G + 1, z, crop, age=age)
    # A fence around the fields with a gate on the path side.
    for x in range(FX0 - 1, FX1 + 2):
        b.put(x, G + 1, FZ0 - 1, "oak_fence")
        b.put(x, G + 1, FZ1 + 1, "oak_fence")
    for z in range(FZ0 - 1, FZ1 + 2):
        b.put(FX0 - 1, G + 1, z, "oak_fence")
        b.put(FX1 + 1, G + 1, z, "oak_fence")
    b.put(FX0 - 1, G + 1, 12, "oak_fence_gate", facing="east", open=False, powered=False, in_wall=False)
    # A scarecrow with a sky-blue scarf.
    sx, sz = 20, 11
    b.put(sx, G + 1, sz, None)
    b.put(sx, G + 1, sz, "oak_fence")
    b.put(sx, G + 2, sz, "oak_fence")
    b.put(sx, G + 3, sz, "carved_pumpkin", facing="west")
    b.put(sx, G + 2, sz - 1, "light_blue_wool")
    b.put(sx, G + 2, sz + 1, "light_blue_wool")
    # Path from the door to the gate, hay bales, a well.
    for z in range(Z1 + 1, 13):
        b.put(door_x, G, z, "dirt_path")
    for x in range(door_x, FX0 - 1):
        b.put(x, G, 12, "dirt_path")
    for (x, z) in ((3, 14), (4, 14), (3, 15)):
        b.put(x, G + 1, z, "hay_block", axis="y")
    wx, wz = 8, 17
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            b.put(wx + dx, G, wz + dz, "water" if dx == 0 and dz == 0 else "cobblestone")
            if dx or dz:
                b.put(wx + dx, G + 1, wz + dz, "cobblestone_wall", up=True, north="none", south="none", east="none",
                      west="none", waterlogged=False)
    for dx, dz in ((-1, -1), (1, 1)):
        b.put(wx + dx, G + 2, wz + dz, "oak_fence")
    b.fill(wx - 1, G + 3, wz - 1, wx + 1, G + 3, wz + 1, "oak_slab", type="bottom")
    size = b.save("exile_farm")
    return {
        "template": f"{NS}:edolas/exile_farm",
        "size": list(size),
        "ground_level": G,
        "farmer": [door_x + 0.5, G + 1, Z1 + 2.5],
        "herbalist": [FX0 - 2.5, G + 1, 10.5],
    }


def main():
    meta = {
        "_comment": "E3.5 sky builds. Template spots are inside each template (x, y, z from its corner). Island "
                    "offsets are from Extalia's centre (top surface). Change these with the templates.",
        "extalia": {"radius": 118, "depth": 72, "height": 200, "seed": 7177},
        "lacrima_isle": {"offset": [170, 6, -40], "radius": 26, "depth": 30},
        "farm_isle": {"offset": [-60, -18, 175], "radius": 30, "depth": 26},
        "palace": palace(),
        "houses": [house(0, "white_terracotta", "pink_terracotta", "pink_terracotta", "white_terracotta"),
                   house(1, "smooth_sandstone", "light_blue_terracotta", "yellow_terracotta", "white_terracotta")],
        "house_ring": {"radius": 52, "count": 14, "inner_radius": 78, "inner_count": 18},
        "crystal": crystal(),
        "farm": farm(),
    }
    path = DATA / "edolas/sky.json"
    path.write_text(json.dumps(meta, indent=2) + "\n")
    print("wrote", path)


if __name__ == "__main__":
    main()
