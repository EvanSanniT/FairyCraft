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
        self.nbt = {}

    def station(self, x, y, z, kind):
        """A building's service station (see Stations.java): looks like furniture, gives each player something."""
        self.put(x, y, z, f"{NS}:edolas_station", kind=kind)

    def sign(self, x, y, z, facing, lines, wood="spruce"):
        """A glowing wall sign; ``facing`` is the way its text faces (it hangs on the block behind)."""
        self.put(x, y, z, f"{wood}_wall_sign", facing=facing, waterlogged=False)
        msgs = [json.dumps({"text": t}) for t in (lines + ["", "", "", ""])[:4]]
        self.nbt[(x, y, z)] = {"id": "minecraft:sign",
                               "front_text": {"messages": msgs, "color": "yellow", "has_glowing_text": nbtlib.Byte(1)},
                               "back_text": {"messages": [json.dumps({"text": ""})] * 4, "color": "black", "has_glowing_text": nbtlib.Byte(0)},
                               "is_waxed": nbtlib.Byte(1)}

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

    def recentre(self, cx, cz):
        """Shifts the build so (cx, cz) lands in the middle of a square template (the game places templates by
        their middle). Returns the (dx, dz) shift to add to any spot inside the build."""
        half = max(max(abs(x - cx), abs(z - cz)) for (x, _, z) in self.grid)
        dx, dz = half - cx, half - cz
        if dx or dz:
            self.grid = {(x + dx, y, z + dz): v for (x, y, z), v in self.grid.items()}
            self.nbt = {(x + dx, y, z + dz): v for (x, y, z), v in self.nbt.items()}
        self.forced = 2 * half + 1
        return dx, dz

    def save(self, name):
        if getattr(self, "forced", None):
            sx, sy, sz = self.size()
            self.size = lambda: (self.forced, sy, self.forced)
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
            blk = {"pos": [nbtlib.Int(x), nbtlib.Int(y), nbtlib.Int(z)], "state": nbtlib.Int(index[state])}
            if (x, y, z) in self.nbt:
                blk["nbt"] = self.nbt[(x, y, z)]
            blocks.append(blk)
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


# ---------------------------------------------------------------- helpers for detail
def cardinal(dx, dz):
    """The cardinal direction nearest (dx, dz)."""
    if abs(dx) >= abs(dz):
        return "east" if dx > 0 else "west"
    return "south" if dz > 0 else "north"


OPP = {"north": "south", "south": "north", "east": "west", "west": "east"}


def around(cx, cz, r, n, phase=0.0):
    """n points evenly round a circle (rounded to blocks), with the angle."""
    for i in range(n):
        a = (i + phase) / n * 2 * math.pi
        yield round(cx + math.cos(a) * r), round(cz + math.sin(a) * r), a


def lamp_post(b, x, y, z, post="dark_oak_fence", height=3):
    for i in range(height):
        b.put(x, y + i, z, post)
    b.put(x, y + height, z, "lantern", hanging=False, waterlogged=False)


def hedge(b, x, y, z, flowering=False):
    b.put(x, y, z, "flowering_azalea_leaves" if flowering else "azalea_leaves", persistent=True, distance=1, waterlogged=False)


def cherry(b, x, y, z, h=5, r=3.2):
    """A small blossom tree: a short trunk and a domed crown of cherry leaves."""
    for i in range(h):
        b.put(x, y + i, z, "cherry_log", axis="y")
    for dy in range(-1, 3):
        rr = r - abs(dy - 0.5) * 0.9
        for dx in range(-4, 5):
            for dz in range(-4, 5):
                if dx * dx + dz * dz <= rr * rr and (dx, dz) != (0, 0) or dy >= 1 and dx * dx + dz * dz <= rr * rr:
                    if b.at(x + dx, y + h - 1 + dy, z + dz) is None:
                        b.put(x + dx, y + h - 1 + dy, z + dz, "cherry_leaves", persistent=True, distance=1, waterlogged=False)


def fountain(b, cx, y, cz, r=3):
    """A round basin with a rim of stairs-like quartz and a three-tier spout."""
    b.disc(cx, y - 1, cz, r + 0.4, "polished_diorite")
    b.disc(cx, y, cz, r - 0.6, "water", level=0)
    b.ring(cx, y, cz, r + 0.4, "quartz_bricks", width=1)
    for x, z, a in around(cx, cz, r + 0.4, 8):
        b.put(x, y + 1, z, "quartz_slab", type="bottom", waterlogged=False)
    for i, name in enumerate(("quartz_pillar", "quartz_pillar", "chiseled_quartz_block", "quartz_pillar", "sea_lantern")):
        b.put(cx, y + i, cz, name, **({"axis": "y"} if name == "quartz_pillar" else {}))
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        b.put(cx + dx, y + 2, cz + dz, "quartz_stairs", facing=cardinal(-dx, -dz), half="top", shape="straight", waterlogged=False)
    b.put(cx, y + 5, cz, "water", level=0)


def arch_window(b, x, y, z, outward, glass="light_blue_stained_glass_pane", trim="quartz_stairs"):
    """A two-high window with a stepped arch head, set into a wall facing ``outward``."""
    b.put(x, y, z, glass)
    b.put(x, y + 1, z, glass)
    ox, oz = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}[outward]
    # A sill outside and a hood above.
    b.put(x + ox, y - 1, z + oz, trim, facing=OPP[outward], half="top", shape="straight", waterlogged=False)
    b.put(x + ox, y + 2, z + oz, trim, facing=OPP[outward], half="bottom", shape="straight", waterlogged=False)


def round_tower(b, tx, tz, y0, top, r, wall, band, tile, glass="light_blue_stained_glass_pane", ears=True):
    """A round tower with pilasters, arrow-slit windows, a corbelled walk at the top and an ear roof."""
    for y in range(y0, top):
        b.ring(tx, y, tz, r, band if (y - y0) % 6 == 5 else wall, width=1.2)
    # Pilasters: quartz pillars standing proud of the wall, chiselled caps.
    for x, z, a in around(tx, tz, r + 1, 6, 0.5):
        for y in range(y0, top - 1):
            b.put(x, y, z, "quartz_pillar", axis="y")
        b.put(x, top - 1, z, "chiseled_quartz_block")
    # Slit windows between the pilasters, every few floors.
    for x, z, a in around(tx, tz, r, 6):
        for y in range(y0 + 2, top - 2, 5):
            b.put(x, y, z, glass)
            b.put(x, y + 1, z, glass)
    # Corbels and a walk with a parapet.
    for x in range(math.floor(tx - r - 3), math.ceil(tx + r) + 4):
        for z in range(math.floor(tz - r - 3), math.ceil(tz + r) + 4):
            d = math.hypot(x - tx, z - tz)
            if r + 0.5 < d <= r + 1.6:
                b.put(x, top - 1, z, "quartz_stairs", facing=cardinal(tx - x, tz - z), half="top", shape="straight", waterlogged=False)
            if r - 1 < d <= r + 1.6:
                b.put(x, top, z, "smooth_quartz")
            if r + 1.0 < d <= r + 1.6 and (x + z) % 2 == 0:
                b.put(x, top + 1, z, "polished_diorite_wall", up=True, north="none", south="none", east="none", west="none", waterlogged=False)
    b.ring(tx, top + 1, tz, r - 0.2, wall, width=1.0)
    b.ring(tx, top + 2, tz, r - 0.2, band, width=1.0)
    return ear_roof(b, tx, top + 3, tz, r + 0.8, tile, "white_terracotta", ears_along_x=True) if ears else top + 2


# ---------------------------------------------------------------- palace
def palace():
    b = Build()
    C = 24                  # centre (x and z); the template is 49 wide
    GROUND = 2              # y of the courtyard floor; 0..1 is a foundation plug sunk into the island

    # ---- the terrace: a radial paving of quartz and calcite, rose rings, an outer wall with little turrets ----
    for y in range(GROUND):
        b.disc(C, y, C, 23 - (GROUND - y), "stone_bricks")
    for x in range(C - 23, C + 24):
        for z in range(C - 23, C + 24):
            d = math.hypot(x - C, z - C)
            if d > 23.4:
                continue
            a = math.atan2(z - C, x - C)
            sector = int((a + math.pi) / (2 * math.pi) * 16) % 2
            b.put(x, GROUND, z, "smooth_quartz" if sector else "calcite")
    for r in (6, 12, 17):
        b.ring(C, GROUND, C, r, "pink_terracotta")
    b.ring(C, GROUND, C, 21, "yellow_terracotta")
    # The outer wall: three high, quartz with a rose cap, crenellated, a turret every 45 degrees.
    for y in range(GROUND + 1, GROUND + 4):
        b.ring(C, y, C, 23, "quartz_bricks" if y < GROUND + 3 else "pink_terracotta")
    for x in range(C - 24, C + 25):
        for z in range(C - 24, C + 25):
            d = math.hypot(x - C, z - C)
            if 22.5 < d <= 23.5 and (x + z) % 2 == 0:
                b.put(x, GROUND + 4, z, "quartz_slab", type="bottom", waterlogged=False)
    for x, z, a in around(C, C, 23, 8, 0.5):
        b.disc(x, GROUND, z, 1.6, "quartz_bricks")
        for y in range(GROUND + 1, GROUND + 7):
            b.disc(x, y, z, 1.5, "quartz_bricks" if y % 3 else "pink_terracotta")
        b.disc(x, GROUND + 7, z, 2.1, "smooth_quartz")
        for xx, zz, _ in around(x, z, 2, 8):
            b.put(xx, GROUND + 8, zz, "polished_diorite_wall", up=True, north="none", south="none", east="none", west="none", waterlogged=False)
        b.put(x, GROUND + 8, z, "light_blue_concrete")
        b.put(x, GROUND + 9, z, "light_blue_concrete")
        b.put(x, GROUND + 10, z, "gold_block")
        b.put(x, GROUND + 11, z, "lantern", hanging=False, waterlogged=False)

    # ---- the gatehouse (north, -z): two little towers, an arch, a raised portcullis, banners ----
    for x in range(C - 3, C + 4):
        for z in range(0, 3):
            for y in range(GROUND + 1, GROUND + 5):
                b.put(x, y, z, None)
    for s in (-1, 1):
        gx = C + s * 5
        for y in range(GROUND, GROUND + 11):
            b.disc(gx, y, 1, 2.2, "quartz_bricks" if (y - GROUND) % 5 else "pink_terracotta")
        for y in (GROUND + 3, GROUND + 7):
            b.put(gx, y, -1 + 1, "light_blue_stained_glass_pane") if False else b.put(gx, y, 0 if True else 0, "light_blue_stained_glass")
        ear_roof(b, gx, GROUND + 11, 1, 3.0, "pink_terracotta", "white_terracotta", ears_along_x=False)
        b.put(gx - s * 0, GROUND + 4, 0, "light_blue_wall_banner", facing="north")
    for x in range(C - 3, C + 4):
        b.put(x, GROUND + 5, 1, "quartz_bricks")
        b.put(x, GROUND + 6, 1, "pink_terracotta")
        b.put(x, GROUND + 7, 1, "quartz_slab", type="bottom", waterlogged=False)
    for x in (C - 2, C + 2):
        b.put(x, GROUND + 4, 1, "quartz_stairs", facing="east" if x < C else "west", half="top", shape="straight", waterlogged=False)
    for x in range(C - 1, C + 2):
        b.put(x, GROUND + 4, 1, "iron_bars", north="false", south="false", east="true", west="true", waterlogged=False)
    b.put(C, GROUND + 6, 0, "gold_block")
    b.put(C, GROUND + 7, 0, "light_blue_concrete")
    b.put(C, GROUND + 8, 1, "gold_block")

    # ---- the avenue: a sandstone path lined with lamps and hedges, two fountains either side ----
    for z in range(3, C - 9):
        for x in range(C - 2, C + 3):
            b.put(x, GROUND, z, "yellow_terracotta" if x == C else "smooth_sandstone" if abs(x - C) == 1 else "cut_sandstone")
        if z % 4 == 0:
            lamp_post(b, C - 3, GROUND + 1, z)
            lamp_post(b, C + 3, GROUND + 1, z)
        else:
            hedge(b, C - 3, GROUND + 1, z, flowering=z % 4 == 2)
            hedge(b, C + 3, GROUND + 1, z, flowering=z % 4 == 2)
    for s in (-1, 1):
        fountain(b, C + s * 9, GROUND + 1, 9, r=3)
        # The wishing station sits on the fountain's near rim, a sign on the hedge side.
        b.station(C + s * 5, GROUND + 1, 9, "royal_fountain")
        b.put(C + s * 5, GROUND, 9, "polished_diorite")
        b.put(C + s * 5, GROUND + 2, 9, "quartz_pillar", axis="y")
        b.sign(C + s * 5, GROUND + 2, 8, "north", ["Wishing Fountain", "Toss a shard,", "make a wish", "(once a day)"], wood="birch")
        b.put(C + s * 5, GROUND + 1, 8, None) if False else None

    # ---- the keep: a round hall with pilasters, arched windows, a balcony, a drum, a ribbed dome and a cupola ----
    R = 9
    TOP = GROUND + 17
    for y in range(GROUND + 1, TOP):
        wall = "quartz_bricks"
        if y == GROUND + 1:
            wall = "polished_diorite"
        if y in (GROUND + 7, TOP - 1):
            wall = "pink_terracotta"
        b.ring(C, y, C, R, wall, width=1.2)
    for x, z, a in around(C, C, R + 1, 16, 0.5):
        for y in range(GROUND + 1, TOP - 1):
            b.put(x, y, z, "quartz_pillar", axis="y")
        b.put(x, GROUND + 1, z, "chiseled_quartz_block")
        b.put(x, TOP - 1, z, "chiseled_quartz_block")
    for x, z, a in around(C, C, R, 16):
        out = cardinal(x - C, z - C)
        if abs(x - C) <= 1 and z < C:   # the door
            continue
        arch_window(b, x, GROUND + 3, z, out)
        arch_window(b, x, GROUND + 10, z, out)
    # The balcony round the keep at the gallery level, with a balustrade.
    for x in range(C - R - 4, C + R + 5):
        for z in range(C - R - 4, C + R + 5):
            d = math.hypot(x - C, z - C)
            if R + 0.6 < d <= R + 2.6 and b.at(x, GROUND + 8, z) is None:
                b.put(x, GROUND + 8, z, "smooth_quartz_slab", type="top", waterlogged=False)
            if R + 2.0 < d <= R + 2.6:
                b.put(x, GROUND + 9, z, "polished_diorite_wall", up=True, north="none", south="none", east="none", west="none", waterlogged=False)
            if R + 0.6 < d <= R + 2.0:
                b.put(x, GROUND + 7, z, "quartz_stairs", facing=cardinal(C - x, C - z), half="top", shape="straight", waterlogged=False) if b.at(x, GROUND + 7, z) is None else None
    # Drum: a short, narrower ring of windows above the walls.
    for y in range(TOP, TOP + 3):
        b.ring(C, y, C, R - 1, "quartz_bricks" if y != TOP + 1 else "pink_terracotta", width=1.2)
    for x, z, a in around(C, C, R - 1, 12):
        b.put(x, TOP + 1, z, "light_blue_stained_glass")
    b.ring(C, TOP, C, R + 1.6, "pink_terracotta", width=1.6)
    for x in range(C - R - 3, C + R + 4):
        for z in range(C - R - 3, C + R + 4):
            d = math.hypot(x - C, z - C)
            if R + 1.1 < d <= R + 2.1 and (x * 7 + z * 3) % 4 == 0:
                b.put(x, TOP - 1, z, "gold_block")
    D0 = TOP + 3
    DR = R
    for dy in range(0, DR + 1):
        rr = math.sqrt(max(0.0, (DR + 0.5) ** 2 - (dy * 1.2) ** 2))
        if rr < 1.2:
            break
        b.ring(C, D0 + dy, C, rr, "light_blue_concrete" if dy % 3 else "light_blue_terracotta", width=1.6)
        # Gold ribs down the dome.
        for x, z, a in around(C, C, rr - 0.3, 8):
            b.put(x, D0 + dy, z, "gold_block")
    apex = D0 + DR - 1
    b.disc(C, apex, C, 1.6, "light_blue_concrete")
    # Cupola: a little open arcade with a gold cap.
    for dx, dz in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        b.put(C + dx, apex + 1, C + dz, "quartz_pillar", axis="y")
        b.put(C + dx, apex + 2, C + dz, "quartz_pillar", axis="y")
    b.put(C, apex + 1, C, "sea_lantern")
    b.disc(C, apex + 3, C, 1.6, "gold_block")
    b.put(C, apex + 4, C, "gold_block")
    b.put(C, apex + 5, C, "lightning_rod", facing="up", powered=False, waterlogged=False)
    # Two ears on the dome.
    for s in (-1, 1):
        x = C + s * 5
        base = D0 + 4
        for i, y in enumerate(range(base, base + 8)):
            w = 2 if i < 3 else (1 if i < 6 else 0)
            for dx in range(-w, w + 1):
                for dz in range(-w, w + 1):
                    if abs(dx) + abs(dz) <= w:
                        b.put(x + dx, y, C + dz, "light_blue_concrete")
            b.put(x, y, C - 1 if w else C, "pink_concrete" if 1 <= i <= 5 else "light_blue_concrete")
        b.put(x, base + 8, C, "gold_block")
    # The keep's door (north): a tall arch with gold keystone and banners either side.
    for y in range(GROUND + 1, GROUND + 6):
        for x in range(C - 1, C + 2):
            for z in range(C - R - 2, C - R + 2):
                if y == GROUND + 5 and x != C:
                    continue
                b.put(x, y, z, None)
    for x in (C - 2, C + 2):
        for y in range(GROUND + 1, GROUND + 7):
            b.put(x, y, C - R - 1, "quartz_pillar", axis="y")
        b.put(x, GROUND + 4, C - R - 2, "light_blue_wall_banner", facing="north")
    for x in range(C - 2, C + 3):
        b.put(x, GROUND + 6, C - R - 1, "gold_block" if x == C else "pink_terracotta")
    b.put(C - 1, GROUND + 5, C - R - 1, "quartz_stairs", facing="east", half="top", shape="straight", waterlogged=False)
    b.put(C + 1, GROUND + 5, C - R - 1, "quartz_stairs", facing="west", half="top", shape="straight", waterlogged=False)
    for x in range(C - 2, C + 3):
        b.put(x, GROUND, C - R - 3, "quartz_stairs", facing="south", half="bottom", shape="straight", waterlogged=False) if False else None

    # ---- inside the keep: a purple floor with a gold star, a ring of columns, a chandelier, a gallery ----
    b.disc(C, GROUND, C, R - 1, "purpur_block")
    b.disc(C, GROUND, C, R - 3, "smooth_quartz")
    for x, z, a in around(C, C, 3.5, 8):
        b.put(x, GROUND, z, "gold_block")
    b.put(C, GROUND, C, "sea_lantern")
    for x, z, a in around(C, C, R - 3.5, 8, 0.5):
        for y in range(GROUND + 1, GROUND + 8):
            b.put(x, y, z, "quartz_pillar", axis="y")
        b.put(x, GROUND + 7, z, "chiseled_quartz_block")
    b.ring(C, GROUND + 8, C, R - 1, "smooth_quartz", width=2.5)
    for x, z, a in around(C, C, R - 3, 24):
        b.put(x, GROUND + 9, z, "polished_diorite_wall", up=True, north="none", south="none", east="none", west="none", waterlogged=False)
    # The chandelier hangs from the drum.
    for y in range(GROUND + 10, TOP + 3):
        b.put(C, y, C, "chain", axis="y", waterlogged=False)
    b.disc(C, GROUND + 9, C, 1.6, "gold_block")
    b.put(C, GROUND + 9, C, "sea_lantern")
    for x, z, a in around(C, C, 2.5, 6):
        b.put(x, GROUND + 9, z, "chain", axis="y", waterlogged=False) if False else b.put(x, GROUND + 8, z, "lantern", hanging=True, waterlogged=False) if b.at(x, GROUND + 8, z) is None else None
    # A spiral stair up the west wall to the gallery.
    for i in range(8):
        a = math.pi * 0.62 + i * 0.16
        x, z = round(C + math.cos(a) * (R - 1.5)), round(C + math.sin(a) * (R - 1.5))
        b.put(x, GROUND + 1 + i, z, "quartz_slab", type="top", waterlogged=False)
    # Banners between the windows inside, a carpet aisle.
    for x, z, a in around(C, C, R - 1, 8, 0.25):
        if abs(x - C) <= 2 and z < C:
            continue
        b.put(x, GROUND + 5, z, "light_blue_wall_banner", facing=cardinal(C - x, C - z))
    for z in range(C - R + 1, C + 5):
        b.put(C, GROUND + 1, z, "purple_carpet")
        if z % 2 == 0:
            b.put(C - 1, GROUND + 1, z, "magenta_carpet")
            b.put(C + 1, GROUND + 1, z, "magenta_carpet")

    # Throne: on a stepped dais at the back (south) of the keep, under a gold canopy.
    b.fill(C - 3, GROUND + 1, C + 4, C + 3, GROUND + 1, C + 7, "purpur_block")
    b.fill(C - 2, GROUND + 1, C + 4, C + 2, GROUND + 1, C + 4, "purpur_stairs", facing="south", half="bottom", shape="straight", waterlogged=False)
    b.station(C, GROUND + 2, C + 6, "royal_throne")  # the throne seat itself
    b.sign(C - 3, GROUND + 3, C + 5, "north", ["Queen's Audience", "A royal gift", "once a week"], wood="birch")
    b.put(C - 3, GROUND + 3, C + 6, "quartz_bricks")
    b.put(C - 1, GROUND + 2, C + 6, "quartz_stairs", facing="east", half="bottom", shape="straight", waterlogged=False)
    b.put(C + 1, GROUND + 2, C + 6, "quartz_stairs", facing="west", half="bottom", shape="straight", waterlogged=False)
    b.put(C, GROUND + 3, C + 7, "gold_block")
    b.put(C, GROUND + 4, C + 7, "light_blue_concrete")
    b.put(C - 1, GROUND + 4, C + 7, "light_blue_concrete")
    b.put(C + 1, GROUND + 4, C + 7, "light_blue_concrete")
    b.put(C, GROUND + 5, C + 7, "gold_block")
    for x in (C - 2, C + 2):
        for y in range(GROUND + 2, GROUND + 6):
            b.put(x, y, C + 5, "gold_block" if y == GROUND + 5 else "quartz_pillar", **({} if y == GROUND + 5 else {"axis": "y"}))
    for x in range(C - 2, C + 3):
        b.put(x, GROUND + 6, C + 5, "light_blue_carpet") if False else b.put(x, GROUND + 6, C + 5, "smooth_quartz_slab", type="bottom", waterlogged=False)
    b.put(C - 1, GROUND + 2, C + 6, "potted_blue_orchid") if False else None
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
    b.station(C - 2, GROUND + 1, C + 8, "palace_archive")
    b.sign(C - 2, GROUND + 2, C + 7, "north", ["Sealed Shelf", "A chronicle", "to keep"], wood="birch")
    b.put(C + 2, GROUND + 1, C + 8, "chiseled_bookshelf", facing="north", **{f"slot_{i}_occupied": i % 3 == 0 for i in range(6)})
    b.put(AR[0], AR[1], AR[2], "lectern", facing="north", has_book=False, powered=False)
    b.put(C - 2, GROUND + 3, C + 8, "lantern", hanging=False, waterlogged=False)
    b.put(C + 2, GROUND + 3, C + 8, "candle", candles=3, lit=True, waterlogged=False) if False else b.put(C + 2, GROUND + 2, C + 8, "white_candle", candles=3, lit=True, waterlogged=False)

    # ---- four towers round the keep, each with a walk, pilasters and an ear roof; doors face the keep ----
    for ti, (tx, tz, tile) in enumerate(((C - 15, C - 10, "pink_terracotta"), (C + 15, C - 10, "yellow_terracotta"),
                           (C - 15, C + 11, "yellow_terracotta"), (C + 15, C + 11, "pink_terracotta"))):
        b.disc(tx, GROUND, tz, 4.2, "polished_diorite")
        b.disc(tx, GROUND, tz, 3, "smooth_quartz")
        round_tower(b, tx, tz, GROUND + 1, GROUND + 14, 3.6, "quartz_bricks", "pink_terracotta", tile)
        b.put(tx, GROUND + 1, tz, "sea_lantern")
        if ti == 0:
            # The lookout's table, just inside the door.
            b.station(tx + 1, GROUND + 1, tz - 1, "tower_lookout")
        # The door toward the keep, with a little porch roof.
        dx, dz = (1 if tx < C else -1), 0
        door_x = round(tx + dx * 3.6)
        for y in (GROUND + 1, GROUND + 2):
            b.put(door_x, y, tz, None)
            b.put(door_x - dx, y, tz, None)
        b.put(door_x + dx, GROUND + 3, tz, "quartz_slab", type="top", waterlogged=False)
        b.put(door_x + dx, GROUND + 3, tz - 1, "quartz_stairs", facing="south", half="top", shape="straight", waterlogged=False)
        b.put(door_x + dx, GROUND + 3, tz + 1, "quartz_stairs", facing="north", half="top", shape="straight", waterlogged=False)
        b.put(door_x + dx, GROUND + 4, tz, "light_blue_wall_banner", facing="east" if dx > 0 else "west") if False else None
        # A banner on the outer face, high up.
        ox = -dx
        b.put(round(tx + ox * 4.6), GROUND + 10, tz, "light_blue_wall_banner", facing="west" if ox < 0 else "east")

    # ---- gardens: blossom trees and flower beds between the towers, benches, lanterns on the terrace ----
    for x, z in ((C - 15, C), (C + 15, C), (C - 7, C + 18), (C + 7, C + 18), (C - 19, C - 3), (C + 19, C - 3)):
        b.disc(x, GROUND, z, 2.2, "grass_block", snowy=False)
        b.ring(x, GROUND, z, 2.6, "polished_diorite", width=0.8)
        cherry(b, x, GROUND + 1, z, h=4, r=3.0)
        for xx, zz, a in around(x, z, 1.6, 6):
            if (xx, zz) != (x, z):
                b.put(xx, GROUND + 1, zz, ("pink_tulip", "allium", "blue_orchid", "azure_bluet", "oxeye_daisy", "lily_of_the_valley")[int(a * 3) % 6])
    for x, z, a in around(C, C, 19.5, 20, 0.25):
        if abs(x - C) <= 4 and z < C:
            continue
        if b.at(x, GROUND + 1, z) is None:
            b.put(x, GROUND + 1, z, "quartz_stairs", facing=cardinal(C - x, C - z), half="bottom", shape="straight", waterlogged=False) if int(a * 10) % 3 == 0 else lamp_post(b, x, GROUND + 1, z, post="polished_diorite_wall", height=1) if int(a * 10) % 3 == 1 else None

    sx_, sz_ = b.recentre(C, C)
    size = b.save("extalia_palace")
    sh = lambda v: [v[0] + sx_, v[1], v[2] + sz_]
    return {
        "template": f"{NS}:edolas/extalia_palace",
        "size": list(size),
        "ground_level": GROUND,
        "centre": sh([C, GROUND, C]),
        "throne": sh([C, GROUND + 2, C + 6]),
        "archive": sh(list(AR)),
        "gate": sh([C, GROUND + 1, 1]),
    }


# ---------------------------------------------------------------- houses
def house(n, wall, band, roof, trim, accent):
    """A two-storey round Exceed house: a stone footing, timber posts, shuttered windows with flower boxes, a jettied
    upper floor, an ear roof with a dormer, a smoking chimney, a porch, and a furnished inside."""
    b = Build()
    C = 7
    G = 1
    R1, R2 = 4.6, 5.2         # ground-floor and (overhanging) upper-floor radius
    F2 = G + 5                # upper floor level
    # Footing: a stone plinth with a stair skirt, a plank floor with a rug.
    b.disc(C, 0, C, R1 + 0.6, "stone_bricks")
    for x, z, a in around(C, C, R1 + 1.2, 20):
        if b.at(x, 0, z) is None:
            b.put(x, 0, z, "stone_brick_stairs", facing=cardinal(C - x, C - z), half="bottom", shape="straight", waterlogged=False)
    b.disc(C, G, C, R1 - 0.6, "spruce_planks")
    b.disc(C, G, C, 1.6, f"{accent}_wool") if False else None
    # Ground floor walls with six timber posts.
    for y in range(G, F2):
        b.ring(C, y, C, R1, "stone_bricks" if y == G else wall, width=1.2)
    posts = list(around(C, C, R1, 6, 0.5))
    for x, z, a in posts:
        for y in range(G, F2 + 4):
            b.put(x, y, z, "stripped_spruce_log", axis="y")
    # Windows with shutters and window boxes, between the posts (not at the door).
    for x, z, a in around(C, C, R1, 6):
        out = cardinal(x - C, z - C)
        if out == "north" and abs(x - C) <= 1:
            continue
        for y in (G + 2, F2 + 2):
            b.put(x, y, z, "light_blue_stained_glass_pane")
            b.put(x, y + 1, z, "light_blue_stained_glass_pane")
            ox, oz = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}[out]
            side = (oz, ox) if out in ("north", "south") else (oz, ox)
            # Shutters: open trapdoors either side of the window.
            for sgn in (-1, 1):
                sx, sz = x + sgn * (1 if out in ("north", "south") else 0), z + sgn * (1 if out in ("east", "west") else 0)
                if b.at(sx + ox, y, sz + oz) is None:
                    b.put(sx + ox, y, sz + oz, "spruce_trapdoor", facing=out, half="bottom", open=True, powered=False, waterlogged=False)
                    b.put(sx + ox, y + 1, sz + oz, "spruce_trapdoor", facing=out, half="bottom", open=True, powered=False, waterlogged=False)
            if y == G + 2:
                b.put(x + ox, y - 1, z + oz, "spruce_slab", type="top", waterlogged=False)
                b.put(x + ox, y, z + oz, ("potted_red_tulip", "potted_blue_orchid", "potted_allium", "potted_oxeye_daisy")[(x + z) % 4])
    # The band between the floors, and the jetty: the upper floor sits on corbels and overhangs.
    b.ring(C, F2, C, R2, band, width=1.8)
    for x, z, a in around(C, C, R2, 14):
        b.put(x, F2 - 1, z, "spruce_stairs", facing=cardinal(C - x, C - z), half="top", shape="straight", waterlogged=False) if b.at(x, F2 - 1, z) is None else None
    b.disc(C, F2, C, R2 - 1.2, "spruce_planks")
    for y in range(F2 + 1, F2 + 4):
        b.ring(C, y, C, R2, wall, width=1.2)
    for x, z, a in around(C, C, R2, 6, 0.5):
        for y in range(F2 + 1, F2 + 4):
            b.put(x, y, z, "stripped_spruce_log", axis="y")
    for x, z, a in around(C, C, R2, 6):
        b.put(x, F2 + 2, z, "light_blue_stained_glass_pane")
    # Roof: a wide eave of trim, then the stepped ear roof; a dormer on the south side.
    b.ring(C, F2 + 4, C, R2 + 1.2, trim, width=1.6)
    for x, z, a in around(C, C, R2 + 1.6, 18):
        b.put(x, F2 + 3, z, "spruce_stairs", facing=cardinal(C - x, C - z), half="top", shape="straight", waterlogged=False) if b.at(x, F2 + 3, z) is None else None
    top = ear_roof(b, C, F2 + 5, C, R2 + 0.6, roof, trim, tip="gold_block", ears_along_x=True)
    for y in (F2 + 5, F2 + 6):
        b.put(C, y, C + 5, wall)
        b.put(C - 1, y, C + 5, roof)
        b.put(C + 1, y, C + 5, roof)
    b.put(C, F2 + 5, C + 5, "light_blue_stained_glass_pane")
    b.put(C, F2 + 7, C + 5, f"{roof.replace('_terracotta', '')}_terracotta") if False else b.put(C, F2 + 7, C + 5, roof)
    # Chimney on the east side with a campfire on top (it smokes).
    cx, cz = C + 4, C + 2
    for y in range(G, F2 + 9):
        b.put(cx, y, cz, "bricks")
    b.put(cx, F2 + 9, cz, "campfire", lit=True, facing="north", signal_fire=False, waterlogged=False)
    b.put(cx, F2 + 8, cz, "brick_wall", up=True, north="none", south="none", east="none", west="none", waterlogged=False) if False else None
    # Door (north): a porch with steps, an awning and two lanterns, a doormat.
    for y in (G + 1, G + 2):
        b.put(C, y, C - 5, None)
        b.put(C, y, C - 4, None)
    b.put(C, G, C - 4, "spruce_planks")
    b.put(C, G + 1, C - 4, "spruce_door", facing="south", half="lower", hinge="left", open=False, powered=False)
    b.put(C, G + 2, C - 4, "spruce_door", facing="south", half="upper", hinge="left", open=False, powered=False)
    for x in (C - 1, C, C + 1):
        b.put(x, G, C - 5, "spruce_planks")
        b.put(x, G - 1, C - 6, "spruce_stairs", facing="south", half="bottom", shape="straight", waterlogged=False) if False else b.put(x, 0, C - 6, "spruce_stairs", facing="south", half="bottom", shape="straight", waterlogged=False)
        b.put(x, G + 3, C - 5, "spruce_slab", type="top", waterlogged=False)
        b.put(x, G + 3, C - 6, "spruce_stairs", facing="south", half="bottom", shape="straight", waterlogged=False)
    b.put(C, G + 1, C - 5, f"{accent}_carpet")
    b.sign(C - 1, G + 2, C - 5, "north", ["Exstallian Kitchen", "Fish and pie,", "fresh daily", "(oven inside)"], wood="spruce") if False else None
    for x in (C - 2, C + 2):
        b.put(x, G + 1, C - 5, "spruce_fence")
        b.put(x, G + 2, C - 5, "spruce_fence")
        b.put(x, G + 3, C - 5, "lantern", hanging=False, waterlogged=False)
    # Inside, ground floor: a round rug, a bed, a table with chairs, a stove and shelves; a ladder up.
    b.disc(C, G + 1, C, 1.6, f"{accent}_carpet")
    b.put(C, G + 1, C, "white_carpet")
    b.put(C + 2, G + 1, C + 2, f"{accent}_bed", facing="south", part="head", occupied=False)
    b.put(C + 2, G + 1, C + 1, f"{accent}_bed", facing="south", part="foot", occupied=False)
    b.put(C - 2, G + 1, C + 1, "spruce_fence")
    b.put(C - 2, G + 2, C + 1, "spruce_pressure_plate", powered=False)
    b.put(C - 3, G + 1, C + 1, "spruce_stairs", facing="east", half="bottom", shape="straight", waterlogged=False)
    b.put(C - 2, G + 1, C + 2, "spruce_stairs", facing="north", half="bottom", shape="straight", waterlogged=False)
    b.station(C + 3, G + 1, C - 1, "exceed_oven")
    b.put(C + 3, G + 1, C, "barrel", facing="up", open=False)
    b.put(C - 3, G + 1, C - 1, "bookshelf")
    b.put(C - 3, G + 2, C - 1, "potted_fern")
    b.put(C, G + 1, C + 3, "ladder", facing="north", waterlogged=False)
    for y in range(G + 2, F2 + 1):
        b.put(C, y, C + 3, "ladder", facing="north", waterlogged=False)
    b.put(C, G + 4, C, "lantern", hanging=True, waterlogged=False)
    # Upper floor: a second bed, a chest, a desk with a candle.
    b.put(C - 2, F2 + 1, C - 1, f"{accent}_bed", facing="north", part="head", occupied=False)
    b.put(C - 2, F2 + 1, C, f"{accent}_bed", facing="north", part="foot", occupied=False)
    b.put(C + 2, F2 + 1, C - 1, "chest", facing="west", type="single", waterlogged=False)
    b.put(C + 2, F2 + 1, C + 1, "spruce_slab", type="top", waterlogged=False)
    b.put(C + 2, F2 + 2, C + 1, "white_candle", candles=2, lit=True, waterlogged=False)
    b.put(C, F2 + 3, C, "lantern", hanging=True, waterlogged=False)
    # Flowers round the footing.
    for x, z, a in around(C, C, R1 + 2.4, 10, 0.3):
        if not (z < C - 4 and abs(x - C) <= 2) and b.at(x, G, z) is None:
            b.put(x, G, z, ("pink_tulip", "allium", "blue_orchid", "azure_bluet", "oxeye_daisy")[(x * 3 + z) % 5])
    b.recentre(C, C)
    size = b.save(f"extalia_house_{n}")
    return {"template": f"{NS}:edolas/extalia_house_{n}", "size": list(size), "ground_level": G, "door": [size[0] // 2, G, size[0] // 2 - 4]}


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
    # More shards breaking out of the rock all round, some leaning hard.
    for i, (r, h, base) in enumerate(((6.5, 6, 1.0), (7.5, 5, 0.9), (6.0, 7, 1.1), (8.0, 4, 0.8), (7.0, 6, 1.0),
                                      (6.8, 5, 0.9), (7.8, 4, 0.8))):
        a = i / 7 * 2 * math.pi + 0.4
        spike(C + math.cos(a) * r * 0.75, C + math.sin(a) * r * 0.75, base, h, math.cos(a) * 0.3, math.sin(a) * 0.3, 2, glow=False)
    # The rock seat gets strata and lacrima veins.
    for y in range(0, 3):
        for x, z, a in around(C, C, 7 - y * 0.8, 24):
            if (x + z + y) % 4 == 0:
                b.put(x, y, z, f"{NS}:lacrima_ore")
            elif (x * 3 + z) % 5 == 0:
                b.put(x, y, z, "tuff")
    # The Royal Army's mining rig: a dark timber scaffold half way round, chains holding lanterns, a winch, carts.
    for x, z, a in around(C, C, 8.5, 10):
        if not (math.pi * 0.2 < a < math.pi * 1.3):
            continue
        for y in range(1, 14):
            b.put(x, y, z, "dark_oak_fence")
        b.put(x, 0, z, "polished_blackstone")
        b.put(x, 14, z, "dark_oak_planks")
    for x in range(C - 10, C + 11):
        for z in range(C - 10, C + 11):
            d = math.hypot(x - C, z - C)
            a = math.atan2(z - C, x - C) % (2 * math.pi)
            if 7.8 < d <= 9.2 and math.pi * 0.2 < a < math.pi * 1.3:
                b.put(x, 7, z, "dark_oak_slab", type="top", waterlogged=False)
                b.put(x, 14, z, "dark_oak_slab", type="bottom", waterlogged=False)
                if d > 8.7:
                    b.put(x, 8, z, "dark_oak_fence")
    for x, z, a in around(C, C, 8.5, 5, 0.4):
        if math.pi * 0.2 < a < math.pi * 1.3:
            for y in range(10, 14):
                b.put(x, y, z, "chain", axis="y", waterlogged=False)
            b.put(x, 9, z, "lantern", hanging=True, waterlogged=False)
    # A winch and a lacrima cart at the foot of the rig.
    b.station(C - 2, 1, C + 9, "mining_winch")
    b.put(C - 3, 1, C + 9, "dark_oak_fence")
    b.put(C - 3, 2, C + 9, "dark_oak_fence")
    b.sign(C - 3, 2, C + 10, "south", ["Mining Winch", "Crank for", "lacrima shards", "(once a day)"], wood="dark_oak")
    b.put(C - 1, 1, C + 9, "barrel", facing="up", open=False)
    b.put(C, 1, C + 9, "barrel", facing="up", open=False)
    b.put(C + 1, 1, C + 9, "rail", shape="east_west", waterlogged=False)
    b.put(C + 2, 1, C + 9, "rail", shape="east_west", waterlogged=False)
    b.put(C + 1, 0, C + 9, "stone_bricks")
    b.put(C + 2, 0, C + 9, "stone_bricks")
    b.put(C - 2, 0, C + 9, "stone_bricks")
    b.put(C - 1, 0, C + 9, "stone_bricks")
    b.put(C, 0, C + 9, "stone_bricks")
    b.put(C - 3, 1, C + 8, "light_blue_wall_banner", facing="south") if False else None
    b.recentre(C, C)
    size = b.save("lacrima_crystal")
    return {"template": f"{NS}:edolas/lacrima_crystal", "size": list(size), "ground_level": 1, "centre": [size[0] // 2, 2, size[2] // 2]}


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
    b.put(wx, G + 2, wz, "chain", axis="y", waterlogged=False)
    b.put(wx, G + 1, wz, "lantern", hanging=True, waterlogged=False) if False else None

    # Cottage detail: a stone chimney that smokes, shutters, window boxes and a porch bench.
    chx, chz = X0, Z0 + 2
    for y in range(G, G + 12):
        b.put(chx - 1, y, chz, "cobblestone" if y % 3 else "mossy_cobblestone")
    b.put(chx - 1, G + 12, chz, "campfire", lit=True, facing="north", signal_fire=False, waterlogged=False)
    for x in (X0 + 2, X1 - 2):
        for z, out in ((Z1 + 1, "south"), (Z0 - 1, "north")):
            b.put(x - 1, G + 2, z, "spruce_trapdoor", facing=out, half="bottom", open=True, powered=False, waterlogged=False)
            b.put(x + 1, G + 2, z, "spruce_trapdoor", facing=out, half="bottom", open=True, powered=False, waterlogged=False)
            b.put(x, G + 1, z, "potted_red_tulip" if x < door_x else "potted_cornflower")
    b.put(door_x + 2, G + 1, Z1 + 1, "oak_stairs", facing="north", half="bottom", shape="straight", waterlogged=False)
    b.put(door_x + 3, G + 1, Z1 + 1, "oak_stairs", facing="north", half="bottom", shape="straight", waterlogged=False)
    for x in range(X0, X1 + 1):
        b.put(x, G + 4, Z1 + 1, "oak_slab", type="top", waterlogged=False) if b.at(x, G + 4, Z1 + 1) is None else None

    # A little windmill on the north-west corner: a cobble tower, a cap, four wool sails.
    mx, mz = 3, 18
    for y in range(G, G + 9):
        b.disc(mx, y, mz, 1.6, "cobblestone" if y < G + 3 else "white_terracotta")
    b.disc(mx, G + 9, mz, 2.2, "spruce_planks")
    b.disc(mx, G + 10, mz, 1.4, "spruce_planks")
    b.put(mx, G + 11, mz, "spruce_planks")
    hub = (mx, G + 7, mz + 2)
    b.put(*hub, "stripped_spruce_log", axis="z")
    for i in range(1, 6):
        b.put(hub[0], hub[1] + i, hub[2], "white_wool" if i > 1 else "spruce_fence")
        b.put(hub[0], hub[1] - i, hub[2], "white_wool" if i > 1 else "spruce_fence") if hub[1] - i > G else None
        b.put(hub[0] + i, hub[1], hub[2], "white_wool" if i > 1 else "spruce_fence")
        b.put(hub[0] - i, hub[1], hub[2], "white_wool" if i > 1 else "spruce_fence") if hub[0] - i >= 0 else None
    b.put(mx, G + 1, mz - 1, None)
    b.put(mx, G + 2, mz - 1, None)
    b.put(mx, G + 1, mz - 1, "spruce_door", facing="south", half="lower", hinge="left", open=False, powered=False) if False else None

    # A chicken coop and a beehive by the fields' corner; an apple orchard of small oaks.
    cx0, cz0 = 13, 17
    b.fill(cx0, G, cz0, cx0 + 3, G, cz0 + 3, "oak_planks")
    for x in range(cx0, cx0 + 4):
        for z in range(cz0, cz0 + 4):
            if x in (cx0, cx0 + 3) or z in (cz0, cz0 + 3):
                b.put(x, G + 1, z, "oak_fence")
    b.fill(cx0, G + 2, cz0, cx0 + 3, G + 2, cz0 + 3, "spruce_slab", type="bottom", waterlogged=False)
    b.put(cx0 + 1, G + 1, cz0 + 1, "hay_block", axis="y")
    b.put(cx0 + 2, G + 1, cz0 + 2, "composter", level=4)
    b.put(13, G + 1, 13, "beehive", facing="west", honey_level=3)
    for (ox, oz) in ((9, 20), (12, 21)):
        for y in range(G + 1, G + 4):
            b.put(ox, y, oz, "oak_log", axis="y")
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                for dy in (3, 4):
                    if abs(dx) + abs(dz) <= (3 if dy == 3 else 1) and (dx, dz, dy) != (0, 0, 3) and 0 <= ox + dx < W and 0 <= oz + dz < D:
                        b.put(ox + dx, G + dy, oz + dz, "oak_leaves", persistent=True, distance=1, waterlogged=False)
    # The farm stall by the path: a counter under an awning, a sign.
    sx0, sz0 = 11, 14
    b.station(sx0, G + 1, sz0, "farm_stall")
    b.put(sx0 + 1, G + 1, sz0, "barrel", facing="up", open=False)
    b.put(sx0 - 1, G + 1, sz0, "barrel", facing="up", open=False)
    for x in (sx0 - 1, sx0 + 1):
        for z in (sz0, sz0 + 1):
            pass
    for x in (sx0 - 2, sx0 + 2):
        for y in (G + 1, G + 2, G + 3):
            b.put(x, y, sz0, "oak_fence")
    for x in range(sx0 - 2, sx0 + 3):
        b.put(x, G + 4, sz0, "red_wool" if x % 2 else "white_wool")
        b.put(x, G + 4, sz0 - 1, "oak_slab", type="top", waterlogged=False)
    b.put(sx0, G + 1, sz0 + 1, "oak_planks")
    b.put(sx0, G + 2, sz0 + 1, "oak_planks")
    b.sign(sx0, G + 2, sz0 - 1 + 2, "south", [], wood="oak") if False else None
    b.sign(sx0, G + 3, sz0 - 1, "north", ["Farm Stall", "Take what", "you need", "(once a day)"], wood="oak") if False else None
    b.put(sx0, G + 3, sz0, "oak_planks")
    b.sign(sx0, G + 3, sz0 - 1, "north", ["Farm Stall", "Take what", "you need", "(once a day)"], wood="oak")
    # Lamp posts along the path.
    for (lx, lz) in ((door_x + 1, 11), (FX0 - 3, 13)):
        lamp_post(b, lx, G + 1, lz, post="oak_fence", height=2)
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
        "houses": [house(0, "white_terracotta", "pink_terracotta", "pink_terracotta", "white_terracotta", "pink"),
                   house(1, "smooth_sandstone", "light_blue_terracotta", "yellow_terracotta", "white_terracotta", "light_blue")],
        "house_ring": {"radius": 52, "count": 14, "inner_radius": 78, "inner_count": 18},
        "crystal": crystal(),
        "farm": farm(),
    }
    path = DATA / "edolas/sky.json"
    path.write_text(json.dumps(meta, indent=2) + "\n")
    print("wrote", path)


if __name__ == "__main__":
    main()
