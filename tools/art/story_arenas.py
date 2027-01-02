#!/usr/bin/env python3
"""Generate original story-battle arena structures (.nbt) and quest_arenas/*.json files.

Part 1 arenas (<= 64 x 40 x 64 each, enclosed/dramatic backdrops so no void shows from the floor):
  - hakobe_cave       Ice cave: frozen floor, icicle columns, blue glowing cracks, snowy cave mouth
  - eisenwald_station Old railway station: two platforms, rails, clock gable, broken glass roof, parked train
  - galuna_temple     Ruined jungle temple: round stone floor, broken pillars, vines, purple moonbeam oculus

Run from repository root:
    python3 tools/art/story_arenas.py
Preview with:
    python3 tools/art/spirit/build_preview.py story/hakobe_cave story/eisenwald_station story/galuna_temple
"""
from __future__ import annotations

import gzip
import json
import math
import random
import struct
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
DATA = ROOT / "common" / "src" / "main" / "resources" / "data" / "arcaneguilds"
STRUCT_DIR = DATA / "structure" / "story"
ARENA_DIR = DATA / "quest_arenas"
DATA_VERSION = 3955  # Minecraft 1.21.1


# ---- minimal NBT writer (same format as tools/art/spirit/make_spirit.py) ----
def _name(n: str) -> bytes:
    b = n.encode("utf-8")
    return struct.pack(">H", len(b)) + b


def _payload(v):
    if isinstance(v, bool):
        return 1, struct.pack(">b", int(v))
    if isinstance(v, int):
        return 3, struct.pack(">i", v)
    if isinstance(v, str):
        return 8, _name(v)
    if isinstance(v, list):
        if not v:
            return 9, struct.pack(">bi", 0, 0)
        tid = _payload(v[0])[0]
        return 9, struct.pack(">bi", tid, len(v)) + b"".join(_payload(i)[1] for i in v)
    if isinstance(v, dict):
        out = bytearray()
        for k, val in v.items():
            t, p = _payload(val)
            out.append(t)
            out.extend(_name(k))
            out.extend(p)
        out.append(0)
        return 10, bytes(out)
    raise TypeError(type(v))


def write_nbt(path: Path, root: dict) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    _, body = _payload(root)
    raw = b"\x0a\x00\x00" + body
    path.write_bytes(gzip.compress(raw, mtime=0))


class ArenaBuilder:
    def __init__(self, sx: int, sy: int, sz: int):
        assert 0 < sx <= 64 and 0 < sy <= 40 and 0 < sz <= 64, f"Bad arena size {sx}x{sy}x{sz}"
        self.sx, self.sy, self.sz = sx, sy, sz
        self.blocks: dict[tuple[int, int, int], str] = {}

    def set(self, x: int, y: int, z: int, block: str) -> None:
        if 0 <= x < self.sx and 0 <= y < self.sy and 0 <= z < self.sz:
            self.blocks[(x, y, z)] = block

    def clear(self, x: int, y: int, z: int) -> None:
        self.blocks.pop((x, y, z), None)

    def get(self, x: int, y: int, z: int) -> str | None:
        return self.blocks.get((x, y, z))

    def fill(self, x0: int, y0: int, z0: int, x1: int, y1: int, z1: int, block: str) -> None:
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    self.set(x, y, z, block)

    def clear_box(self, x0: int, y0: int, z0: int, x1: int, y1: int, z1: int) -> None:
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    self.clear(x, y, z)

    def save(self, path: Path) -> int:
        palette_list: list[str] = []
        palette_idx: dict[str, int] = {}
        block_entries = []
        for (x, y, z), spec in sorted(self.blocks.items()):
            idx = palette_idx.get(spec)
            if idx is None:
                idx = len(palette_list)
                palette_idx[spec] = idx
                palette_list.append(spec)
            block_entries.append({"pos": [x, y, z], "state": idx})

        palette_nbt = []
        for spec in palette_list:
            if "[" in spec:
                name, rest = spec.split("[", 1)
                props = {}
                for kv in rest.rstrip("]").split(","):
                    k, v = kv.split("=", 1)
                    props[k] = v
                palette_nbt.append({"Name": name, "Properties": props})
            else:
                palette_nbt.append({"Name": spec})

        root = {
            "DataVersion": DATA_VERSION,
            "size": [self.sx, self.sy, self.sz],
            "palette": palette_nbt,
            "blocks": block_entries,
            "entities": [],
        }
        write_nbt(path, root)
        return len(block_entries)


def write_arena_json(arena_id: str, title: str, player_spawn, boss_spawn, minion_spawns, time_of_day: int, version: int = 1):
    ARENA_DIR.mkdir(parents=True, exist_ok=True)
    data = {
        "title": title,
        "structure": f"arcaneguilds:story/{arena_id}",
        "player_spawn": list(player_spawn),
        "boss_spawn": list(boss_spawn),
        "minion_spawns": [list(p) for p in minion_spawns],
        "time_of_day": time_of_day,
        "version": version,
    }
    (ARENA_DIR / f"{arena_id}.json").write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


# ---- Arena 1: hakobe_cave ----
def build_hakobe_cave() -> None:
    rng = random.Random(41401)
    sx, sy, sz = 56, 30, 56
    b = ArenaBuilder(sx, sy, sz)
    cx, cz = sx // 2, sz // 2
    floor_y = 4

    # Outer bedrock-free stone shell (vaulted cavern) so zero void shows anywhere inside
    for x in range(sx):
        for z in range(sz):
            dx = (x - cx) / 26.0
            dz = (z - cz) / 26.0
            r = math.sqrt(dx * dx + dz * dz)
            # Cave mouth opening on south side (z >= 48)
            in_mouth = z >= 46 and abs(x - cx) <= 10
            if r > 1.05:
                continue
            # Solid floor under fighting area
            if r <= 0.96:
                b.fill(x, 0, z, x, floor_y - 2, z, "minecraft:deepslate")
                sub = "minecraft:packed_ice" if rng.random() < 0.7 else "minecraft:blue_ice"
                b.set(x, floor_y - 1, z, sub)
                # Cracks glowing blue across the frozen arena
                crack = abs(math.sin((x - cx) * 0.22) * 8 - (z - cz) * 0.35) < 0.85 or abs(
                    math.cos((z - cz) * 0.19) * 9 - (x - cx) * 0.28) < 0.75
                if crack and r < 0.82:
                    b.set(x, floor_y - 1, z, "minecraft:sea_lantern")
                    b.set(x, floor_y, z, "minecraft:blue_stained_glass")
                elif r > 0.72:
                    b.set(x, floor_y, z, "minecraft:snow_block" if rng.random() < 0.65 else "minecraft:packed_ice")
                else:
                    b.set(x, floor_y, z, "minecraft:packed_ice" if rng.random() < 0.8 else "minecraft:blue_ice")
            # Curved cavern dome ceiling & walls
            dome_h = int(floor_y + 2 + 21 * math.sqrt(max(0.0, 1.0 - min(1.0, r * r))))
            for y in range(floor_y + 1, min(sy, dome_h + 1)):
                if in_mouth and y <= floor_y + 11:
                    continue
                is_wall = r >= 0.86 or y >= dome_h - 1
                if is_wall:
                    mat = "minecraft:deepslate" if y > dome_h - 3 else "minecraft:stone"
                    if rng.random() < 0.28:
                        mat = "minecraft:packed_ice"
                    if rng.random() < 0.12:
                        mat = "minecraft:calcite"
                    if rng.random() < 0.04 and y < dome_h - 1:
                        mat = "minecraft:sea_lantern"
                    b.set(x, y, z, mat)
            # Outer mouth snowy frame / backdrop sky wall at z == 55
            if in_mouth:
                b.set(x, floor_y, z, "minecraft:snow_block")
                if z >= 51 and rng.random() < 0.45:
                    b.set(x, floor_y + 1, z, "minecraft:snow[layers=3]")

    # Blue icy sky backdrop outside the cave mouth so no void shows looking south
    for x in range(cx - 12, cx + 13):
        for y in range(floor_y, floor_y + 15):
            b.set(x, y, sz - 1, "minecraft:light_blue_concrete" if y > floor_y + 4 else "minecraft:snow_block")
        b.set(x, floor_y + 15, sz - 1, "minecraft:snow_block")

    # Hanging icicle columns & ground stalagmites around outer ring (keep center open for fighting)
    col_angles = [0.3, 0.9, 1.55, 2.2, 2.85, 3.5, 4.15, 5.25, 5.85]
    for idx, a in enumerate(col_angles):
        dist = 18.5 + (idx % 2) * 1.5
        px = int(cx + math.cos(a) * dist)
        pz = int(cz + math.sin(a) * dist)
        # Floor stalagmite pillar
        h = 6 + (idx % 3) * 3
        for y in range(floor_y + 1, floor_y + h + 1):
            b.set(px, y, pz, "minecraft:blue_ice" if y % 2 == 0 else "minecraft:packed_ice")
            if y < floor_y + h - 2:
                for ox, oz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if rng.random() < 0.55:
                        b.set(px + ox, y, pz + oz, "minecraft:packed_ice")
        # Matching icicle hanging from ceiling (stay inside cavern dome!)
        dx = (px - cx) / 26.0
        dz = (pz - cz) / 26.0
        rr = min(1.0, dx * dx + dz * dz)
        local_dome = int(floor_y + 2 + 21 * math.sqrt(max(0.0, 1.0 - rr)))
        for y in range(floor_y + 14, min(local_dome - 1, floor_y + 23)):
            b.set(px, y, pz, "minecraft:blue_ice")
        if local_dome > floor_y + 15:
            b.set(px, floor_y + 12, pz, "minecraft:pointed_dripstone[thickness=tip,vertical_direction=down]")
            b.set(px, floor_y + 13, pz, "minecraft:packed_ice")

    # Extra ceiling icicles & glowing crystal clusters
    for _ in range(38):
        a = rng.random() * math.pi * 2
        d = rng.uniform(5, 19)
        ix = int(cx + math.cos(a) * d)
        iz = int(cz + math.sin(a) * d)
        top = None
        for y in range(sy - 1, floor_y + 10, -1):
            if b.get(ix, y, iz) is not None:
                top = y - 1
                break
        if top and top > floor_y + 11:
            ln = rng.randint(2, 5)
            for k in range(ln):
                b.set(ix, top - k, iz, "minecraft:blue_ice" if k == 0 else "minecraft:packed_ice")
            if rng.random() < 0.25:
                b.set(ix, top, iz, "minecraft:sea_lantern")

    # Snowbanks near the cave mouth
    for x in range(cx - 10, cx + 11):
        for z in range(43, 52):
            if abs(x - cx) >= 6 or z >= 49:
                if b.get(x, floor_y, z) is not None and rng.random() < 0.55:
                    b.set(x, floor_y + 1, z, "minecraft:snow[layers=2]")

    # Clear headroom at spawns (solid ground at floor_y, free air above!)
    player_spawn = (cx, floor_y + 1, 44)
    boss_spawn = (cx, floor_y + 1, 18)
    minion_spawns = [(cx - 8, floor_y + 1, 22), (cx + 8, floor_y + 1, 22),
                     (cx - 5, floor_y + 1, 14), (cx + 5, floor_y + 1, 14)]
    for sp in [player_spawn, boss_spawn, *minion_spawns]:
        b.set(sp[0], floor_y, sp[2], "minecraft:packed_ice")
        b.clear_box(sp[0] - 1, floor_y + 1, sp[2] - 1, sp[0] + 1, floor_y + 5, sp[2] + 1)

    n = b.save(STRUCT_DIR / "hakobe_cave.nbt")
    write_arena_json("hakobe_cave", "Mt. Frostspine Ice Cave", player_spawn, boss_spawn, minion_spawns, 15000)
    print(f"hakobe_cave: {n} blocks ({sx}x{sy}x{sz})")


# ---- Arena 2: eisenwald_station ----
def build_eisenwald_station() -> None:
    rng = random.Random(41402)
    sx, sy, sz = 56, 28, 56
    b = ArenaBuilder(sx, sy, sz)
    floor_y = 4
    rail_y = 2

    # Base foundation
    b.fill(0, 0, 0, sx - 1, rail_y - 1, sz - 1, "minecraft:deepslate")

    # Recessed central rail bed (z = 22..33)
    for x in range(2, sx - 2):
        for z in range(22, 34):
            b.set(x, rail_y, z, "minecraft:gravel" if rng.random() < 0.7 else "minecraft:andesite")
            if z in (24, 26, 30, 32):
                b.set(x, rail_y + 1, z, "minecraft:iron_block" if x % 6 == 0 else "minecraft:rail[shape=east_west]")
            elif z in (25, 31) and x % 2 == 0:
                b.set(x, rail_y, z, "minecraft:dark_oak_planks")
        # Platform curb lip
        b.set(x, rail_y + 1, 21, "minecraft:polished_deepslate")
        b.set(x, floor_y, 21, "minecraft:smooth_stone")
        b.set(x, rail_y + 1, 34, "minecraft:polished_deepslate")
        b.set(x, floor_y, 34, "minecraft:smooth_stone")

    # Two raised stone platforms (south: z = 34..52, north: z = 4..21)
    for x in range(2, sx - 2):
        for z in list(range(4, 22)) + list(range(34, 53)):
            b.fill(x, rail_y, z, x, floor_y - 1, z, "minecraft:stone_bricks")
            tile = "minecraft:smooth_stone" if (x + z) % 4 != 0 else "minecraft:polished_andesite"
            if z in (20, 35):
                tile = "minecraft:yellow_concrete" if x % 2 == 0 else "minecraft:smooth_stone"
            b.set(x, floor_y, z, tile)

    # Side walls (west x=2, east x=53) and back station walls (north z=4, south z=52)
    for y in range(floor_y + 1, 20):
        for x in range(2, sx - 2):
            brick = "minecraft:bricks" if rng.random() < 0.75 else "minecraft:granite"
            b.set(x, y, 3, brick)
            b.set(x, y, 53, brick)
            if y == floor_y + 1 or y == 19:
                b.set(x, y, 3, "minecraft:polished_deepslate")
                b.set(x, y, 53, "minecraft:polished_deepslate")
        for z in range(3, 54):
            b.set(2, y, z, "minecraft:stone_bricks" if y < 10 else "minecraft:bricks")
            b.set(53, y, z, "minecraft:stone_bricks" if y < 10 else "minecraft:bricks")

    # Arched glass & iron roof with broken panes (no void visible!)
    for x in range(2, sx - 2):
        rib = (x % 8 == 2)
        for z in range(3, 54):
            dz = (z - 28) / 25.0
            ry = int(19 + 6 * math.sqrt(max(0.0, 1.0 - dz * dz)))
            if rib:
                b.set(x, ry, z, "minecraft:iron_block")
                b.set(x, ry - 1, z, "minecraft:deepslate_tile_wall")
            else:
                if rng.random() < 0.14:
                    b.set(x, ry, z, "minecraft:light_blue_stained_glass")  # sky pane backdrop
                else:
                    b.set(x, ry, z, "minecraft:white_stained_glass" if rng.random() < 0.45 else "minecraft:gray_stained_glass")

    # Grand clock gable on the east wall (x = 52)
    clock_cy, clock_cz = 13, 28
    for y in range(clock_cy - 5, clock_cy + 6):
        for z in range(clock_cz - 5, clock_cz + 6):
            d = math.hypot(y - clock_cy, z - clock_cz)
            if 4.0 <= d <= 5.2:
                b.set(52, y, z, "minecraft:gold_block")
            elif d < 4.0:
                b.set(52, y, z, "minecraft:white_concrete")
    # Clock hands
    for k in range(0, 4):
        b.set(51, clock_cy + k, clock_cz, "minecraft:black_concrete")
    for k in range(0, 3):
        b.set(51, clock_cy, clock_cz - k, "minecraft:black_concrete")
    b.set(51, clock_cy, clock_cz, "minecraft:red_concrete")

    # Parked vintage steam train along north track (back wall backdrop, z = 12..19, x = 8..46)
    # Locomotive on west (x=8..19)
    for x in range(8, 20):
        for z in range(13, 19):
            b.set(x, floor_y + 1, z, "minecraft:deepslate_tiles")
            if x < 15:
                b.fill(x, floor_y + 2, z, x, floor_y + 5, z, "minecraft:black_concrete")
            else:
                b.fill(x, floor_y + 2, z, x, floor_y + 7, z, "minecraft:red_nether_bricks")
    # Smokestack & gold trim
    b.fill(10, floor_y + 6, 15, 11, floor_y + 8, 16, "minecraft:iron_block")
    b.set(7, floor_y + 3, 15, "minecraft:sea_lantern")
    b.set(7, floor_y + 3, 16, "minecraft:sea_lantern")
    # Passenger carriages (x=21..46)
    for c_start in (21, 35):
        for x in range(c_start, c_start + 12):
            b.fill(x, floor_y + 1, 13, x, floor_y + 1, 18, "minecraft:polished_deepslate")
            for z in (13, 18):
                b.fill(x, floor_y + 2, z, x, floor_y + 6, z, "minecraft:crimson_planks")
                if x % 3 == 0:
                    b.set(x, floor_y + 4, z, "minecraft:glowstone")
                    b.set(x, floor_y + 5, z, "minecraft:glass")
            b.fill(x, floor_y + 7, 13, x, floor_y + 7, 18, "minecraft:deepslate_tile_slab")

    # Hanging station lanterns for crisp readability
    for x in range(10, sx - 8, 12):
        for z in (20, 36):
            for y in range(13, 19):
                b.set(x, y, z, "minecraft:iron_bars")
            b.set(x, 12, z, "minecraft:sea_lantern")

    # Walkway bridges across the rails so players & mobs can cross effortlessly between platforms
    for bx in (18, 28, 38):
        for x in range(bx - 3, bx + 4):
            for z in range(21, 35):
                b.set(x, floor_y, z, "minecraft:oak_planks")

    # Station pillars on outer south platform edge
    for x in range(8, sx - 6, 10):
        b.fill(x, floor_y + 1, 47, x, 18, 47, "minecraft:polished_deepslate")
        b.set(x, floor_y + 6, 46, "minecraft:lantern[hanging=false]")

    player_spawn = (28, floor_y + 1, 43)
    boss_spawn = (28, floor_y + 1, 20)
    minion_spawns = [(18, floor_y + 1, 24), (38, floor_y + 1, 24),
                     (22, floor_y + 1, 29), (34, floor_y + 1, 29)]
    for sp in [player_spawn, boss_spawn, *minion_spawns]:
        b.set(sp[0], floor_y, sp[2], "minecraft:smooth_stone")
        b.clear_box(sp[0] - 1, floor_y + 1, sp[2] - 1, sp[0] + 1, floor_y + 5, sp[2] + 1)

    n = b.save(STRUCT_DIR / "eisenwald_station.nbt")
    write_arena_json("eisenwald_station", "Eisenwald Rail Station", player_spawn, boss_spawn, minion_spawns, 5000)
    print(f"eisenwald_station: {n} blocks ({sx}x{sy}x{sz})")


# ---- Arena 3: galuna_temple ----
def build_galuna_temple() -> None:
    rng = random.Random(41403)
    sx, sy, sz = 56, 32, 56
    b = ArenaBuilder(sx, sy, sz)
    cx, cz = sx // 2, sz // 2
    floor_y = 4

    for x in range(sx):
        for z in range(sz):
            d = math.hypot(x - cx, z - cz)
            if d > 26.5:
                continue
            # Stepped circular mossy stone floor
            b.fill(x, 0, z, x, floor_y - 2, z, "minecraft:deepslate")
            b.set(x, floor_y - 1, z, "minecraft:stone_bricks")
            if d < 5.5:
                b.set(x, floor_y, z, "minecraft:purpur_block" if d < 3.0 else "minecraft:amethyst_block")
                if 2.6 <= d <= 3.6:
                    b.set(x, floor_y, z, "minecraft:sea_lantern")
            elif 12.0 <= d <= 13.0:
                b.set(x, floor_y, z, "minecraft:cracked_stone_bricks")
            else:
                mat = "minecraft:mossy_stone_bricks" if rng.random() < 0.45 else "minecraft:stone_bricks"
                if rng.random() < 0.16:
                    mat = "minecraft:cracked_stone_bricks"
                b.set(x, floor_y, z, mat)

            # High ruined temple perimeter walls so zero void shows from the floor
            if d >= 23.8:
                wall_top = 22 + int(math.sin(math.atan2(z - cz, x - cx) * 6) * 2)
                for y in range(floor_y + 1, min(sy, wall_top)):
                    mat = "minecraft:mossy_stone_bricks" if rng.random() < 0.5 else "minecraft:stone_bricks"
                    if y >= wall_top - 3 and rng.random() < 0.4:
                        mat = "minecraft:jungle_leaves[persistent=true]"
                    b.set(x, y, z, mat)
            # Outer jungle canopy backdrop rim
            if 22.5 <= d < 24.5 and rng.random() < 0.28:
                h = rng.randint(2, 6)
                for y in range(floor_y + 1, floor_y + 1 + h):
                    b.set(x, y, z, "minecraft:vine" if y > floor_y + 2 else "minecraft:mossy_cobblestone")

            # Dome roof with dramatic circular oculus in the middle for the purple moonbeam
            if 8.5 <= d <= 25.5:
                ry = int(20 + 9 * math.cos(((d - 8.5) / 17.0) * math.pi * 0.5))
                if ry < sy:
                    b.set(x, ry, z, "minecraft:mossy_stone_bricks" if rng.random() < 0.5 else "minecraft:stone_bricks")
                    if rng.random() < 0.18:
                        b.set(x, ry - 1, z, "minecraft:jungle_leaves[persistent=true]")
            # Purple night-sky cap high above the oculus (zero void!)
            if d < 9.5:
                b.set(x, sy - 1, z, "minecraft:purple_concrete")
                if d < 6.5:
                    b.set(x, sy - 2, z, "minecraft:magenta_stained_glass")

    # Hanging jungle vines around the oculus rim
    for i in range(24):
        a = (i / 24.0) * math.pi * 2
        vx = int(cx + math.cos(a) * 9.5)
        vz = int(cz + math.sin(a) * 9.5)
        ln = rng.randint(3, 8)
        for k in range(ln):
            b.set(vx, 25 - k, vz, "minecraft:jungle_leaves[persistent=true]" if k < 2 else "minecraft:moss_block")

    # Dramatic purple moonbeam falling straight onto the center floor (pass-through glass? No, light column of open air + glowing rim!)
    # Use a hollow translucent stained-glass veil only high above head height (y >= 11), plus glowing purple floor core
    for y in range(floor_y + 7, sy - 2):
        for i in range(16):
            a = (i / 16.0) * math.pi * 2
            bx = int(cx + math.cos(a) * 3.5)
            bz = int(cz + math.sin(a) * 3.5)
            if y % 3 == 0:
                b.set(bx, y, bz, "minecraft:purple_stained_glass")
    b.set(cx, floor_y, cz, "minecraft:sea_lantern")
    b.set(cx, floor_y + 1, cz, "minecraft:purple_stained_glass")

    # 8 broken fluted stone pillars around radius 16
    for i in range(8):
        a = (i / 8.0) * math.pi * 2 + 0.2
        px = int(cx + math.cos(a) * 16.0)
        pz = int(cz + math.sin(a) * 16.0)
        ph = 7 + (i % 3) * 4
        b.fill(px - 1, floor_y + 1, pz - 1, px + 1, floor_y + 1, pz + 1, "minecraft:chiseled_stone_bricks")
        for y in range(floor_y + 2, floor_y + ph + 1):
            b.set(px, y, pz, "minecraft:mossy_stone_bricks" if y % 2 == 0 else "minecraft:stone_bricks")
            b.set(px + 1, y, pz, "minecraft:stone_brick_wall")
            b.set(px - 1, y, pz, "minecraft:stone_brick_wall")
        if i % 2 == 0:
            b.set(px, floor_y + ph + 1, pz, "minecraft:sea_lantern")

    # Braziers for readable silhouette light around outer edge
    for i in range(8):
        a = (i / 8.0) * math.pi * 2 + 0.6
        bx = int(cx + math.cos(a) * 20.5)
        bz = int(cz + math.sin(a) * 20.5)
        b.set(bx, floor_y + 1, bz, "minecraft:chiseled_stone_bricks")
        b.set(bx, floor_y + 2, bz, "minecraft:purple_stained_glass")
        b.set(bx, floor_y + 1, bz, "minecraft:glowstone")

    player_spawn = (cx, floor_y + 1, 44)
    boss_spawn = (cx, floor_y + 1, 18)
    minion_spawns = [(cx - 7, floor_y + 1, 22), (cx + 7, floor_y + 1, 22),
                     (cx - 6, floor_y + 1, 14), (cx + 6, floor_y + 1, 14)]
    for sp in [player_spawn, boss_spawn, *minion_spawns]:
        b.set(sp[0], floor_y, sp[2], "minecraft:stone_bricks")
        b.clear_box(sp[0] - 1, floor_y + 1, sp[2] - 1, sp[0] + 1, floor_y + 5, sp[2] + 1)

    n = b.save(STRUCT_DIR / "galuna_temple.nbt")
    write_arena_json("galuna_temple", "Moonfall Temple", player_spawn, boss_spawn, minion_spawns, 18000)
    print(f"galuna_temple: {n} blocks ({sx}x{sy}x{sz})")


def main() -> None:
    build_hakobe_cave()
    build_eisenwald_station()
    build_galuna_temple()


if __name__ == "__main__":
    main()
