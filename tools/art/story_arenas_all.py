#!/usr/bin/env python3
"""
Builds the story battle arenas of the places that have no quest landmark to be cut from (tools/art/quest_world/make_story_arenas.py
cuts the others, and this script leaves those alone) so every
place matches its Fairy Tail show look unmistakably from the inside (see docs/magic/quests/show-look.md).

All arenas are 56x32x56 (well under 64x40x64), enclosed with a landmark backdrop so no void shows
from the fighting floor, well-lit, and guarantee solid floor + 3 free air blocks at every spawn.
"""
from __future__ import annotations
import argparse
import gzip
import json
import math
import struct
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
STRUCT_DIR = ROOT / "common/src/main/resources/data/arcaneguilds/structure/story"
ARENA_DIR = ROOT / "common/src/main/resources/data/arcaneguilds/quest_arenas"

W, H, D = 56, 32, 56
CX, CZ = W // 2, D // 2
PS = (CX, 2, 11)
BS = (CX, 2, 40)
MS = [(CX - 9, 2, 36), (CX + 9, 2, 36), (CX - 13, 2, 30), (CX + 13, 2, 30), (CX - 7, 2, 43), (CX + 7, 2, 43)]


def _nbt_str(s: str) -> bytes:
    b = s.encode("utf-8")
    return struct.pack(">H", len(b)) + b


def _nbt_tag(tag_type: int, name: str, payload: bytes) -> bytes:
    return struct.pack(">B", tag_type) + _nbt_str(name) + payload


def _nbt_int(v: int) -> bytes:
    return struct.pack(">i", v)


def _nbt_list(elem_type: int, items: list[bytes]) -> bytes:
    return struct.pack(">Bi", elem_type, len(items)) + b"".join(items)


def _nbt_compound(fields: list[bytes]) -> bytes:
    return b"".join(fields) + b"\x00"


def _pack_state(block: str) -> bytes:
    return _nbt_compound([_nbt_tag(8, "Name", _nbt_str(block))])


class Builder:
    def __init__(self, w: int = W, h: int = H, d: int = D):
        assert w <= 64 and h <= 40 and d <= 64
        self.w, self.h, self.d = w, h, d
        self.blocks: dict[tuple[int, int, int], str] = {}

    def set(self, x: int, y: int, z: int, block: str):
        if 0 <= x < self.w and 0 <= y < self.h and 0 <= z < self.d:
            if block == "minecraft:air":
                self.blocks.pop((x, y, z), None)
            else:
                self.blocks[(x, y, z)] = block

    def box(self, x0: int, y0: int, z0: int, x1: int, y1: int, z1: int, block: str):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    self.set(x, y, z, block)

    def checker(self, x0, z0, x1, z1, y, a, b):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                self.set(x, y, z, a if (x + z) % 2 == 0 else b)

    def pillar(self, x: int, z: int, y0: int, y1: int, shaft: str, cap: str, light: str | None = None):
        for y in range(y0, y1 + 1):
            self.set(x, y, z, cap if y in (y0, y1) else shaft)
        if light:
            self.set(x, (y0 + y1) // 2, z, light)

    def lamp(self, x: int, y: int, z: int, post: str, light: str = "minecraft:glowstone"):
        for dy in range(3):
            self.set(x, y + dy, z, post)
        self.set(x, y + 3, z, light)

    def tree(self, x: int, y: int, z: int, log: str, leaf: str, h: int = 7, r: int = 3):
        for dy in range(h):
            self.set(x, y + dy, z, log)
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                for dy in range(h - 2, h + r - 1):
                    if dx * dx + dz * dz + (dy - h + 0.5) ** 2 <= (r + 0.4) ** 2:
                        if not (dx == 0 and dz == 0 and dy < h):
                            self.set(x + dx, y + dy, z + dz, leaf)

    def ring_disc(self, cx: int, cy: int, cz: int, r_in: float, r_out: float, block: str, axis: str = "z"):
        ri = int(math.ceil(r_out))
        for a in range(-ri, ri + 1):
            for b in range(-ri, ri + 1):
                dist = math.hypot(a, b)
                if r_in <= dist <= r_out:
                    if axis == "z":
                        self.set(cx + a, cy + b, cz, block)
                    elif axis == "y":
                        self.set(cx + a, cy, cz + b, block)
                    else:
                        self.set(cx, cy + b, cz + a, block)

    def enclose(self, wall: str, trim: str, h: int, window: str | None = None, light: str | None = None):
        for y in range(2, h):
            blk = trim if y in (2, h - 1, h // 2) else wall
            for x in range(1, self.w - 1):
                w = window and 5 <= y <= h - 5 and (x % 8 in (3, 4, 5))
                self.set(x, y, 1, window if w else blk)
                self.set(x, y, self.d - 2, window if w else blk)
            for z in range(1, self.d - 1):
                w = window and 5 <= y <= h - 5 and (z % 8 in (3, 4, 5))
                self.set(1, y, z, window if w else blk)
                self.set(self.w - 2, y, z, window if w else blk)
        if light:
            for i in range(6, self.w - 5, 10):
                self.set(i, 5, 2, light)
                self.set(i, 5, self.d - 3, light)
                self.set(2, 5, i, light)
                self.set(self.w - 3, 5, i, light)

    def festival_lights(self, y: int, z_list: list[int], light: str = "minecraft:glowstone"):
        for z in z_list:
            for x in range(3, self.w - 3):
                sag = int(2 * math.sin((x - 3) / (self.w - 6) * math.pi))
                self.set(x, y - sag, z, light if x % 5 == 0 else "minecraft:oak_fence")

    def canal_bridge(self, canal_block: str = "minecraft:water", bridge_block: str = "minecraft:stone_bricks"):
        # Blue canal running crosswise under an arched stone bridge (Magnolia iconic!)
        self.box(2, 1, CZ - 4, self.w - 3, 1, CZ + 4, canal_block)
        # Wide stone bridge down the center so fighting space stays generous
        self.box(CX - 10, 1, CZ - 5, CX + 10, 1, CZ + 5, bridge_block)
        self.box(CX - 11, 2, CZ - 5, CX - 11, 2, CZ + 5, "minecraft:stone_brick_wall")
        self.box(CX + 11, 2, CZ - 5, CX + 11, 2, CZ + 5, "minecraft:stone_brick_wall")

    def orange_houses(self, z_positions: list[int], wall: str = "minecraft:smooth_sandstone", roof: str = "minecraft:orange_terracotta"):
        for hz in z_positions:
            for side_x0, side_x1 in ((2, 9), (self.w - 10, self.w - 3)):
                self.box(side_x0, 2, hz, side_x1, 9, hz + 8, wall)
                # Pitched bright orange roof
                for step in range(4):
                    self.box(side_x0 + step, 10 + step, hz - 1, side_x1 - step, 10 + step, hz + 9, roof)
                # Warm glowing windows facing the fight floor
                wx = side_x1 if side_x0 < CX else side_x0
                for wy in (4, 7):
                    self.set(wx, wy, hz + 2, "minecraft:glowstone")
                    self.set(wx, wy, hz + 6, "minecraft:glowstone")

    def ensure_spawn(self, pos: tuple[int, int, int], floor_block: str):
        x, y, z = pos
        if (x, y - 1, z) not in self.blocks:
            self.set(x, y - 1, z, floor_block)
        for dy in range(3):
            self.set(x, y + dy, z, "minecraft:air")

    def save(self, arena_id: str, title: str, tod: int, floor_block: str,
             ps=PS, bs=BS, ms=MS):
        self.ensure_spawn(ps, floor_block)
        self.ensure_spawn(bs, floor_block)
        for p in ms:
            self.ensure_spawn(p, floor_block)

        palette_list = ["minecraft:air"]
        palette_idx = {"minecraft:air": 0}
        for blk in sorted(set(self.blocks.values())):
            if blk not in palette_idx:
                palette_idx[blk] = len(palette_list)
                palette_list.append(blk)

        block_tags = [
            _nbt_compound([
                _nbt_tag(9, "pos", _nbt_list(3, [_nbt_int(x), _nbt_int(y), _nbt_int(z)])),
                _nbt_tag(3, "state", _nbt_int(palette_idx[blk])),
            ])
            for (x, y, z), blk in self.blocks.items()
        ]
        root = _nbt_compound([
            _nbt_tag(9, "size", _nbt_list(3, [_nbt_int(self.w), _nbt_int(self.h), _nbt_int(self.d)])),
            _nbt_tag(9, "entities", _nbt_list(10, [])),
            _nbt_tag(9, "palette", _nbt_list(10, [_pack_state(s) for s in palette_list])),
            _nbt_tag(9, "blocks", _nbt_list(10, block_tags)),
            _nbt_tag(3, "DataVersion", _nbt_int(3955)),
        ])
        STRUCT_DIR.mkdir(parents=True, exist_ok=True)
        ARENA_DIR.mkdir(parents=True, exist_ok=True)
        (STRUCT_DIR / f"{arena_id}.nbt").write_bytes(gzip.compress(_nbt_tag(10, "", root)))
        meta = {
            "id": arena_id,
            "title": title,
            "structure": f"arcaneguilds:story/{arena_id}",
            "version": 2,
            "time_of_day": tod,
            "player_spawn": list(ps),
            "boss_spawn": list(bs),
            "minion_spawns": [list(p) for p in ms],
        }
        (ARENA_DIR / f"{arena_id}.json").write_text(json.dumps(meta, indent=2) + "\n", encoding="utf-8")
        return len(self.blocks)


def base_floor(b: Builder, f1: str, f2: str, sub: str):
    b.box(0, 0, 0, b.w - 1, 0, b.d - 1, sub)
    b.checker(1, 1, b.w - 2, b.d - 2, 1, f1, f2)


# ---------------------------------------------------------------------------
# Dedicated Show-Look Arena Builders (one distinctive signature per place!)
# ---------------------------------------------------------------------------
def build_show_arena(cfg: dict) -> tuple[Builder, str]:
    aid = cfg["id"]
    b = Builder(W, H, D)
    f1 = cfg["floor"]
    f2 = cfg.get("floor2", f1)
    base_floor(b, f1, f2, cfg.get("sub", "minecraft:deepslate"))

    if aid in ("hakobe_trail", "hakobe_ridge"):
        # Snowy mountain peaks + swirling blizzard walls + pine trees + glowing blue ice fissures
        for i in range(W):
            for z in (0, 1, 2, D - 3, D - 2, D - 1):
                top = 14 + int(8 * abs(math.sin(i * 0.21 + z * 0.3)))
                b.box(i, 1, z, i, top, z, "minecraft:deepslate" if top % 2 == 0 else "minecraft:stone")
                b.box(i, top - 2, z, i, top, z, "minecraft:snow_block")
                if i % 7 == 0:
                    b.set(i, 6, z, "minecraft:blue_ice")
        for i in range(D):
            for x in (0, 1, 2, W - 3, W - 2, W - 1):
                top = 14 + int(8 * abs(math.cos(i * 0.23 + x * 0.3)))
                b.box(x, 1, i, x, top, i, "minecraft:stone" if top % 2 == 0 else "minecraft:deepslate")
                b.box(x, top - 2, i, x, top, i, "minecraft:snow_block")
        # Snowy pines flanking trail
        for tx, tz in [(7, 9), (48, 9), (6, 25), (49, 25), (8, 43), (47, 43)]:
            b.tree(tx, 2, tz, "minecraft:spruce_log", "minecraft:spruce_leaves", 8, 3)
            b.set(tx, 10, tz, "minecraft:snow_block")
            b.lamp(tx + (4 if tx < CX else -4), 2, tz, "minecraft:spruce_fence", "minecraft:sea_lantern")
        b.box(CX - 3, 1, 5, CX + 3, 1, D - 6, "minecraft:packed_ice")
        if aid == "hakobe_ridge":
            # Dramatic frozen cliff arch & ice spire behind boss
            b.ring_disc(CX, 4, D - 8, 8, 12, "minecraft:blue_ice", "z")
            b.box(CX - 1, 2, D - 6, CX + 1, 22, D - 4, "minecraft:packed_ice")

    elif aid == "daybreak_hall":
        # Rich duke's mansion: towering library with bookshelves & gold upper galleries!
        b.enclose("minecraft:quartz_bricks", "minecraft:dark_oak_planks", 22, "minecraft:yellow_stained_glass", "minecraft:glowstone")
        b.box(1, 22, 1, W - 2, 22, D - 2, "minecraft:dark_oak_planks")
        # Stacked bookshelves lining both walls & rear gallery
        for z in range(4, D - 4):
            if z % 6 != 0:
                b.box(2, 2, z, 2, 9, z, "minecraft:bookshelf")
                b.box(W - 3, 2, z, W - 3, 9, z, "minecraft:bookshelf")
                b.box(2, 12, z, 2, 19, z, "minecraft:bookshelf")
                b.box(W - 3, 12, z, W - 3, 19, z, "minecraft:bookshelf")
        # Gold-railed upper gallery walkways
        b.box(2, 10, 2, 6, 10, D - 3, "minecraft:dark_oak_planks")
        b.box(6, 11, 2, 6, 11, D - 3, "minecraft:gold_block")
        b.box(W - 7, 10, 2, W - 3, 10, D - 3, "minecraft:dark_oak_planks")
        b.box(W - 7, 11, 2, W - 7, 11, D - 3, "minecraft:gold_block")
        b.box(CX - 3, 1, 4, CX + 3, 1, D - 5, "minecraft:red_wool")
        b.box(CX - 4, 1, 4, CX - 4, 1, D - 5, "minecraft:gold_block")
        b.box(CX + 4, 1, 4, CX + 4, 1, D - 5, "minecraft:gold_block")
        # Grand golden chandeliers
        for cz in (14, 28, 42):
            b.box(CX, 17, cz, CX, 21, cz, "minecraft:gold_block")
            b.box(CX - 3, 16, cz - 1, CX + 3, 16, cz + 1, "minecraft:glowstone")

    elif aid == "daybreak_courtyard":
        # Big front lawn, trimmed hedges, opulent manor facade + sewer tunnel grate behind boss
        b.enclose("minecraft:smooth_sandstone", "minecraft:gold_block", 12, None, "minecraft:glowstone")
        # Grand manor facade at back wall (Z=D-3..D-6)
        b.box(6, 2, D - 8, W - 7, 18, D - 3, "minecraft:quartz_bricks")
        for x in range(10, W - 9, 8):
            b.box(x, 6, D - 8, x + 3, 12, D - 8, "minecraft:yellow_stained_glass")
        b.box(CX - 4, 2, D - 8, CX + 4, 8, D - 8, "minecraft:deepslate_tiles")  # dark sewer tunnel arch!
        b.box(CX - 3, 2, D - 8, CX + 3, 6, D - 8, "minecraft:black_concrete")
        # Trimmed hedges framing broad green lawn
        b.box(5, 2, 6, 8, 4, D - 12, "minecraft:oak_leaves")
        b.box(W - 9, 2, 6, W - 6, 4, D - 12, "minecraft:oak_leaves")
        b.box(CX - 4, 1, 4, CX + 4, 1, D - 9, "minecraft:smooth_sandstone")
        b.ring_disc(CX, 1, CZ, 3, 5, "minecraft:gold_block", "y")
        b.set(CX, 1, CZ, "minecraft:water")

    elif aid == "oshibana_station":
        # Old town brick station + tracks + TOWERING SWIRLING WALL OF WIND encircling the arena!
        b.enclose("minecraft:light_blue_stained_glass", "minecraft:white_stained_glass", 24, "minecraft:cyan_stained_glass", "minecraft:sea_lantern")
        # Swirling inner wind bands
        for y in (4, 9, 14, 19):
            for x in range(2, W - 2):
                if (x + y) % 3 == 0:
                    b.set(x, y, 2, "minecraft:white_concrete")
                    b.set(x, y, D - 3, "minecraft:white_concrete")
            for z in range(2, D - 2):
                if (z + y) % 3 == 0:
                    b.set(2, y, z, "minecraft:white_concrete")
                    b.set(W - 3, y, z, "minecraft:white_concrete")
        # Station tracks & parked railcar
        b.box(7, 1, 3, 14, 1, D - 4, "minecraft:gravel")
        for z in range(4, D - 4):
            b.set(9, 2, z, "minecraft:iron_bars")
            b.set(12, 2, z, "minecraft:iron_bars")
        b.box(7, 3, 30, 14, 8, 46, "minecraft:red_terracotta")
        b.box(7, 9, 30, 14, 9, 46, "minecraft:deepslate_tiles")
        for z in (12, 26, 40):
            b.lamp(17, 2, z, "minecraft:deepslate_bricks", "minecraft:shroomlight")
            b.lamp(W - 8, 2, z, "minecraft:deepslate_bricks", "minecraft:shroomlight")

    elif aid == "clover_valley":
        # Dramatic stone railway bridge over deep canyon + wooded hills & Guild Masters' meeting hall!
        b.enclose("minecraft:terracotta", "minecraft:stone_bricks", 18, None, "minecraft:shroomlight")
        # Deep canyon walls + soaring railway arch bridge at back
        b.box(2, 1, D - 10, W - 3, 1, D - 3, "minecraft:black_concrete")
        b.box(2, 12, D - 8, W - 3, 14, D - 5, "minecraft:stone_bricks")
        for px in (8, 20, 32, 44):
            b.box(px, 2, D - 8, px + 3, 12, D - 5, "minecraft:cobblestone")
        # Guild Masters' meeting hall perched on right edge
        b.box(W - 14, 2, 14, W - 3, 11, 34, "minecraft:quartz_bricks")
        b.box(W - 14, 12, 14, W - 3, 12, 34, "minecraft:orange_terracotta")
        for tx, tz in [(6, 8), (6, 22), (6, 36), (12, 42)]:
            b.tree(tx, 2, tz, "minecraft:oak_log", "minecraft:oak_leaves", 7, 3)

    elif aid == "galuna_village":
        # Timber-fenced village under an eerie GLOWING PURPLE FULL MOON!
        b.enclose("minecraft:black_concrete", "minecraft:obsidian", 24, None, "minecraft:sea_lantern")
        # Purple full moon glowing high behind boss spawn
        b.ring_disc(CX, 16, D - 3, 0, 5.5, "minecraft:purple_concrete", "z")
        b.ring_disc(CX, 16, D - 4, 0, 4.0, "minecraft:magenta_stained_glass", "z")
        # Timber palisade fence around the village square
        for i in range(4, W - 4):
            b.box(i, 2, 4, i, 5, 4, "minecraft:spruce_log" if i % 2 == 0 else "minecraft:spruce_planks")
            b.box(i, 2, D - 5, i, 5, D - 5, "minecraft:spruce_log" if i % 2 == 0 else "minecraft:spruce_planks")
        for hz in (8, 22, 35):
            for sx0, sx1 in ((5, 12), (W - 13, W - 6)):
                b.box(sx0, 2, hz, sx1, 7, hz + 7, "minecraft:stripped_spruce_wood")
                b.box(sx0, 8, hz, sx1, 9, hz + 7, "minecraft:purple_terracotta")
                b.set(sx1 if sx0 < CX else sx0, 4, hz + 3, "minecraft:sea_lantern")

    elif aid in ("phantom_approach", "phantom_hall_interior", "phantom_summit"):
        # GIANT WALKING CASTLE on mechanical iron legs with the colossal JUPITER CANNON!
        b.enclose("minecraft:deepslate_bricks", "minecraft:iron_block", 24, "minecraft:cyan_stained_glass", "minecraft:sea_lantern")
        b.box(1, 24, 1, W - 2, 24, D - 2, "minecraft:blackstone")
        # Colossal mechanical legs & gears flanking the hall
        for lx in (4, W - 8):
            for lz in (10, 28, 44):
                b.box(lx, 2, lz, lx + 3, 18, lz + 3, "minecraft:iron_block")
                b.box(lx - 1, 7, lz - 1, lx + 4, 9, lz + 4, "minecraft:copper_block")
        # MASSIVE JUPITER CANNON projecting forward behind the boss spawn!
        b.ring_disc(CX, 10, D - 10, 2.5, 4.5, "minecraft:iron_block", "z")
        b.ring_disc(CX, 10, D - 12, 0, 2.4, "minecraft:cyan_concrete", "z")
        b.ring_disc(CX, 10, D - 13, 0, 1.5, "minecraft:sea_lantern", "z")
        for z in range(D - 10, D - 2):
            b.ring_disc(CX, 10, z, 2.5, 4.5, "minecraft:deepslate_tiles", "z")
        b.box(CX - 3, 1, 5, CX + 3, 1, D - 8, "minecraft:cyan_terracotta")

    elif aid == "spirit_grave_hill":
        # Lone carved stone grave perched above a glowing waterfall under starry indigo/gold Spirit sky!
        b.enclose("minecraft:blue_concrete", "minecraft:gold_block", 24, "minecraft:purple_stained_glass", "minecraft:sea_lantern")
        # Starry sky speckles
        for x in range(3, W - 3, 4):
            for y in range(10, 22, 4):
                b.set(x, y, 2, "minecraft:glowstone" if (x + y) % 8 == 0 else "minecraft:sea_lantern")
                b.set(x, y, D - 3, "minecraft:glowstone" if (x + y) % 8 == 0 else "minecraft:sea_lantern")
        # Cascading waterfall curtain on the rear cliff
        b.box(CX - 6, 2, D - 5, CX + 6, 16, D - 4, "minecraft:water")
        b.box(CX - 8, 2, D - 6, CX - 6, 16, D - 3, "minecraft:mossy_stone_bricks")
        b.box(CX + 6, 2, D - 6, CX + 8, 16, D - 3, "minecraft:mossy_stone_bricks")
        # Raised knoll & LONE STONE GRAVE marker
        b.box(CX - 4, 2, D - 10, CX + 4, 2, D - 6, "minecraft:moss_block")
        b.box(CX - 1, 3, D - 8, CX + 1, 7, D - 7, "minecraft:polished_diorite")
        b.box(CX - 2, 5, D - 8, CX + 2, 5, D - 7, "minecraft:gold_block")

    elif aid == "spirit_king_hall":
        # Starry white-and-gold celestial hall sized for the giant ruler!
        b.enclose("minecraft:indigo_concrete" if False else "minecraft:blue_concrete", "minecraft:gold_block", 26, "minecraft:light_blue_stained_glass", "minecraft:sea_lantern")
        b.box(1, 26, 1, W - 2, 26, D - 2, "minecraft:black_concrete")
        for x in range(4, W - 4, 5):
            for z in range(4, D - 4, 5):
                b.set(x, 25, z, "minecraft:glowstone" if (x + z) % 10 == 0 else "minecraft:sea_lantern")
        # Colossal golden star-halo behind boss throne
        b.ring_disc(CX, 12, D - 5, 7, 9, "minecraft:gold_block", "z")
        b.ring_disc(CX, 12, D - 5, 0, 2.5, "minecraft:glowstone", "z")
        b.box(CX - 6, 2, D - 9, CX + 6, 3, D - 3, "minecraft:quartz_block")
        for z in (12, 26, 40):
            b.pillar(9, z, 2, 24, "minecraft:quartz_bricks", "minecraft:gold_block", "minecraft:glowstone")
            b.pillar(W - 10, z, 2, 24, "minecraft:quartz_bricks", "minecraft:gold_block", "minecraft:glowstone")

    elif aid == "akane_resort_pier":
        # Bright sunlit seaside pier over turquoise water + palm trees + resort cabanas!
        b.enclose("minecraft:light_blue_stained_glass", "minecraft:sandstone", 12, None, "minecraft:glowstone")
        b.box(2, 1, 2, W - 3, 1, D - 3, "minecraft:water")
        b.box(9, 1, 3, W - 10, 1, D - 4, "minecraft:oak_planks")
        b.box(9, 2, 3, 9, 2, D - 4, "minecraft:birch_fence")
        b.box(W - 10, 2, 3, W - 10, 2, D - 4, "minecraft:birch_fence")
        for pz in (12, 28, 42):
            b.tree(5, 2, pz, "minecraft:jungle_log", "minecraft:jungle_leaves", 8, 2)
            b.tree(W - 6, 2, pz, "minecraft:jungle_log", "minecraft:jungle_leaves", 8, 2)
        # Striped resort cabanas along far shore
        b.box(CX - 10, 2, D - 8, CX - 4, 6, D - 4, "minecraft:white_wool")
        b.box(CX - 10, 7, D - 8, CX - 4, 7, D - 4, "minecraft:cyan_wool")
        b.box(CX + 4, 2, D - 8, CX + 10, 6, D - 4, "minecraft:white_wool")
        b.box(CX + 4, 7, D - 8, CX + 10, 7, D - 4, "minecraft:orange_wool")

    elif aid in ("heaven_tower_cells", "heaven_card_room", "heaven_stairwell", "heaven_keep_landing", "heaven_tower_summit"):
        # Twisted dark Tower of Heaven spire rising over the sea, ending with glowing R-SYSTEM CRYSTAL!
        b.enclose("minecraft:deepslate_bricks", "minecraft:obsidian", 24, "minecraft:blue_stained_glass", "minecraft:sea_lantern")
        if aid == "heaven_tower_cells":
            for z in (12, 26, 40):
                b.box(2, 2, z, 8, 10, z, "minecraft:iron_bars")
                b.box(W - 9, 2, z, W - 3, 10, z, "minecraft:iron_bars")
        elif aid == "heaven_card_room":
            for px, pz, col in [(12, 16, "minecraft:red_wool"), (W - 13, 16, "minecraft:black_wool"),
                                (12, 36, "minecraft:black_wool"), (W - 13, 36, "minecraft:red_wool")]:
                b.box(px - 1, 2, pz - 1, px + 1, 14, pz + 1, col)
                b.set(px, 8, pz + (2 if pz < CZ else -2), "minecraft:gold_block")
        elif aid == "heaven_stairwell":
            # Sweeping spiraling stair ledge around perimeter
            for k in range(48):
                ang = k * math.pi / 12.0
                sx = int(round(CX + math.cos(ang) * 20))
                sz = int(round(CZ + math.sin(ang) * 20))
                sy = 2 + (k % 18)
                b.box(sx - 1, sy, sz - 1, sx + 1, sy, sz + 1, "minecraft:quartz_bricks")
        elif aid == "heaven_tower_summit":
            # COLOSSAL GLOWING BLUE-CYAN R-SYSTEM LACRIMA CRYSTAL towering over summit altar!
            for y in range(4, 27):
                rad = 5.5 - abs(y - 15) * 0.42
                if rad > 0:
                    b.ring_disc(CX, y, D - 7, 0, rad, "minecraft:cyan_stained_glass" if y % 2 == 0 else "minecraft:sea_lantern", "y")
            b.ring_disc(CX, 2, D - 7, 5, 8, "minecraft:gold_block", "y")
        else:
            b.box(CX - 3, 2, D - 7, CX + 3, 18, D - 3, "minecraft:blue_ice")
            b.box(CX - 1, 4, D - 6, CX + 1, 16, D - 4, "minecraft:sea_lantern")

    elif aid in ("magnolia_east_bridge", "magnolia_central_avenue", "magnolia_square", "magnolia_guild_hall"):
        # Iconic Magnolia: blue canal, stone bridge, BRIGHT ORANGE ROOFS & golden harvest festival lights!
        b.enclose("minecraft:smooth_sandstone", "minecraft:orange_terracotta", 14, "minecraft:yellow_stained_glass", "minecraft:glowstone")
        if aid == "magnolia_guild_hall":
            b.box(1, 20, 1, W - 2, 20, D - 2, "minecraft:spruce_planks")
            b.enclose("minecraft:oak_planks", "minecraft:spruce_log", 20, "minecraft:light_blue_stained_glass", "minecraft:glowstone")
            # Warm tavern interior with damaged breach scar on front wall
            b.box(CX - 6, 2, D - 3, CX + 6, 9, D - 2, "minecraft:cobblestone")
            b.box(CX - 3, 1, 4, CX + 3, 1, D - 5, "minecraft:light_blue_wool")
            for x in range(8, W - 8, 12):
                b.box(x, 2, 5, x + 4, 3, 8, "minecraft:spruce_planks")  # guild tables!
        else:
            b.orange_houses([6, 20, 36])
            if aid in ("magnolia_east_bridge", "magnolia_central_avenue"):
                b.canal_bridge()
            if aid == "magnolia_square":
                b.ring_disc(CX, 1, CZ, 3, 5, "minecraft:light_blue_wool", "y")
                b.box(CX - 1, 2, CZ - 1, CX + 1, 5, CZ + 1, "minecraft:quartz_block")
                b.set(CX, 6, CZ, "minecraft:sea_lantern")
            b.festival_lights(12, [12, 26, 40])

    elif aid == "kardia_cathedral":
        # Massive soaring cathedral interior with GIANT STAINED-GLASS ROSE WINDOW!
        b.enclose("minecraft:stone_bricks", "minecraft:deepslate_tiles", 24, "minecraft:yellow_stained_glass", "minecraft:glowstone")
        b.box(1, 24, 1, W - 2, 24, D - 2, "minecraft:deepslate_tiles")
        # Huge rose window on back wall behind altar
        b.ring_disc(CX, 14, D - 2, 0, 7.5, "minecraft:yellow_stained_glass", "z")
        b.ring_disc(CX, 14, D - 2, 4, 5.5, "minecraft:cyan_stained_glass", "z")
        b.ring_disc(CX, 14, D - 2, 0, 2.0, "minecraft:glowstone", "z")
        # Nave columns & pews
        for z in (10, 18, 26, 34, 42):
            b.pillar(10, z, 2, 23, "minecraft:quartz_bricks", "minecraft:gold_block", "minecraft:glowstone")
            b.pillar(W - 11, z, 2, 23, "minecraft:quartz_bricks", "minecraft:gold_block", "minecraft:glowstone")
        for z in (14, 20, 26, 32):
            b.box(14, 2, z, 20, 2, z, "minecraft:dark_oak_planks")
            b.box(W - 21, 2, z, W - 15, 2, z, "minecraft:dark_oak_planks")
        b.box(CX - 3, 1, 4, CX + 3, 1, D - 5, "minecraft:red_wool")

    elif aid in ("worth_woodsea", "nirvana_ruins", "nirvana_core"):
        if aid == "worth_woodsea":
            b.enclose("minecraft:dark_oak_log", "minecraft:mossy_cobblestone", 20, None, "minecraft:shroomlight")
            for tx, tz in [(7, 7), (18, 6), (38, 6), (48, 7), (6, 22), (49, 22), (7, 40), (48, 40)]:
                b.tree(tx, 2, tz, "minecraft:dark_oak_log", "minecraft:dark_oak_leaves", 12, 4)
                b.set(tx, 4, tz + (1 if tz < CZ else -1), "minecraft:shroomlight")
            b.box(1, 18, 1, W - 2, 19, D - 2, "minecraft:dark_oak_leaves")
        else:
            # ANCIENT STEPPED STONE CITY on GIANT SPIDER LEGS with WHITE-AND-BLACK dual light beams!
            b.enclose("minecraft:cracked_stone_bricks", "minecraft:deepslate_tiles", 20, None, "minecraft:shroomlight")
            # Giant spider legs along corners
            for lx, lz in [(4, 6), (W - 7, 6), (4, D - 9), (W - 7, D - 9)]:
                b.box(lx, 2, lz, lx + 2, 22, lz + 2, "minecraft:deepslate_bricks")
                b.box(lx - 1, 12, lz - 1, lx + 3, 14, lz + 3, "minecraft:gold_block")
            # Stepped pyramid dais + white & black twin beams!
            b.box(CX - 9, 2, D - 10, CX + 9, 3, D - 3, "minecraft:mossy_stone_bricks")
            b.box(CX - 6, 4, D - 9, CX + 6, 5, D - 4, "minecraft:stone_bricks")
            b.box(CX - 5, 6, D - 7, CX - 3, 27, D - 5, "minecraft:white_concrete")
            b.box(CX - 4, 6, D - 7, CX - 4, 27, D - 5, "minecraft:glowstone")
            b.box(CX + 3, 6, D - 7, CX + 5, 27, D - 5, "minecraft:black_concrete")
            b.box(CX + 4, 6, D - 7, CX + 4, 27, D - 5, "minecraft:purple_stained_glass")

    elif aid in ("edolas_forest_hideout", "edolas_royal_city"):
        # Match FairyCraft Edolas palette (floating cyan lacrima shards, crisp white-and-gold royal square)
        if aid == "edolas_forest_hideout":
            b.enclose("minecraft:spruce_log", "minecraft:cyan_terracotta", 18, None, "minecraft:sea_lantern")
            for tx, tz in [(7, 9), (48, 9), (7, 27), (48, 27), (9, 43), (46, 43)]:
                b.tree(tx, 2, tz, "minecraft:birch_log", "minecraft:azalea_leaves", 9, 3)
            # Floating cyan lacrima shards
            for lx, ly, lz in [(16, 12, 34), (40, 14, 34), (CX, 16, D - 5)]:
                b.box(lx - 1, ly, lz - 1, lx + 1, ly + 4, lz + 1, "minecraft:cyan_stained_glass")
                b.set(lx, ly + 2, lz, "minecraft:sea_lantern")
        else:
            b.enclose("minecraft:white_concrete", "minecraft:gold_block", 18, "minecraft:light_blue_stained_glass", "minecraft:sea_lantern")
            for x in range(8, W - 8, 10):
                b.pillar(x, D - 4, 2, 20, "minecraft:quartz_bricks", "minecraft:gold_block", "minecraft:sea_lantern")
            b.box(CX - 5, 2, D - 8, CX + 5, 16, D - 4, "minecraft:light_blue_concrete")
            b.ring_disc(CX, 1, CZ, 4, 6, "minecraft:gold_block", "y")

    elif aid == "tenrou_great_tree":
        # Sacred island with ONE COLOSSAL ANCIENT TREE towering at the back!
        b.enclose("minecraft:mossy_cobblestone", "minecraft:oak_log", 12, None, "minecraft:glowstone")
        # Colossal trunk + flaring roots + giant canopy!
        b.box(CX - 6, 2, D - 10, CX + 6, 22, D - 3, "minecraft:oak_log")
        for dx in range(-12, 13):
            for dy in range(18, 30):
                for dz in range(-10, 7):
                    if (dx / 13.0) ** 2 + ((dy - 24) / 7.0) ** 2 + ((dz + 2) / 9.0) ** 2 <= 1.0:
                        b.set(CX + dx, dy, D - 6 + dz, "minecraft:flowering_azalea_leaves" if (dx + dy + dz) % 5 == 0 else "minecraft:oak_leaves")
        for side in (-1, 1):
            b.box(CX + side * 6, 2, D - 11, CX + side * 12, 4, D - 8, "minecraft:oak_log")
        b.box(CX - 3, 1, 5, CX + 3, 1, D - 11, "minecraft:moss_block")

    elif aid == "tenrou_beach":
        b.enclose("minecraft:sandstone", "minecraft:jungle_log", 12, None, "minecraft:glowstone")
        b.box(2, 1, 2, W - 3, 1, 10, "minecraft:water")
        b.box(2, 1, 11, W - 3, 1, D - 3, "minecraft:sand")
        for tx in (7, 15, 41, 48):
            b.tree(tx, 2, D - 7, "minecraft:jungle_log", "minecraft:jungle_leaves", 9, 3)

    elif aid == "tenrou_airship":
        # Dark guild's massive AIRSHIP DECK with crimson/black rails, 3 rigged sails & brass stacks!
        b.enclose("minecraft:deepslate_bricks", "minecraft:gold_block", 12, None, "minecraft:shroomlight")
        b.box(2, 1, 2, W - 3, 1, D - 3, "minecraft:light_blue_stained_glass")
        b.box(7, 1, 4, W - 8, 1, D - 5, "minecraft:dark_oak_planks")
        b.box(7, 2, 4, 7, 4, D - 5, "minecraft:gold_block")
        b.box(W - 8, 2, 4, W - 8, 4, D - 5, "minecraft:gold_block")
        # 3 towering rigged canvas sails
        for mx, mz in [(5, 16), (W - 6, 16), (CX, D - 5)]:
            b.pillar(mx, mz, 2, 26, "minecraft:dark_oak_log", "minecraft:gold_block", "minecraft:shroomlight")
            b.box(mx - 4 if mx == CX else mx, 12, mz - 1, mx + 4 if mx == CX else mx, 23, mz + 1, "minecraft:purple_wool")

    elif aid == "magnolia_windmill_hall":
        # Small run-down wooden guild hall TOPPED WITH A GIANT 4-BLADE WINDMILL!
        b.enclose("minecraft:oak_leaves", "minecraft:cobblestone", 10, None, "minecraft:glowstone")
        # Modest timber tavern facade behind boss
        b.box(CX - 9, 2, D - 10, CX + 9, 10, D - 3, "minecraft:stripped_spruce_wood")
        b.box(CX - 10, 11, D - 11, CX + 10, 12, D - 2, "minecraft:brown_terracotta")
        b.box(CX - 2, 2, D - 10, CX + 2, 6, D - 10, "minecraft:oak_planks")
        b.set(CX - 5, 6, D - 10, "minecraft:glowstone")
        b.set(CX + 5, 6, D - 10, "minecraft:glowstone")
        # GIANT 4-BLADE WINDMILL mounted high on front gable!
        hub_y, hub_z = 16, D - 11
        b.box(CX - 1, hub_y - 1, hub_z, CX + 1, hub_y + 1, hub_z + 2, "minecraft:dark_oak_log")
        for k in range(1, 10):
            b.set(CX + k, hub_y + k, hub_z, "minecraft:white_wool")
            b.set(CX - k, hub_y - k, hub_z, "minecraft:white_wool")
            b.set(CX + k, hub_y - k, hub_z, "minecraft:white_wool")
            b.set(CX - k, hub_y + k, hub_z, "minecraft:white_wool")
            b.set(CX + k, hub_y + k - 1, hub_z, "minecraft:oak_planks")
            b.set(CX - k, hub_y - k + 1, hub_z, "minecraft:oak_planks")

    elif aid == "twilight_ogre_hall":
        b.enclose("minecraft:bricks", "minecraft:dark_oak_planks", 18, "minecraft:orange_stained_glass", "minecraft:shroomlight")
        b.box(1, 18, 1, W - 2, 18, D - 2, "minecraft:dark_oak_planks")
        for z in (12, 26, 40):
            b.box(3, 2, z, 5, 4, z + 2, "minecraft:barrel")
            b.box(W - 6, 2, z, W - 4, 4, z + 2, "minecraft:barrel")
        b.box(CX - 4, 2, D - 4, CX + 4, 12, D - 3, "minecraft:orange_wool")

    elif aid == "domus_flau_arena":
        # Grand ROUND SANDSTONE COLOSSEUM with tiered stands, royal flags & 4 tall stone GUARDIAN STATUES!
        for x in range(1, W - 1):
            for z in range(1, D - 1):
                dist = math.hypot(x - CX, z - CZ)
                if 20 <= dist <= 26:
                    tier = 2 + int(dist - 20) * 2
                    b.box(x, 2, z, x, tier, z, "minecraft:quartz_bricks" if int(dist) % 2 == 0 else "minecraft:polished_diorite")
                if 24 <= dist <= 26:
                    b.box(x, 10, z, x, 20, z, "minecraft:smooth_sandstone")
                    b.set(x, 21, z, "minecraft:gold_block")
                    if (x + z) % 8 == 0:
                        b.set(x, 16, z, "minecraft:glowstone")
        # 4 tall stone guardian statues flanking the floor
        for sx, sz in [(14, 14), (W - 15, 14), (14, D - 15), (W - 15, D - 15)]:
            b.box(sx - 1, 2, sz - 1, sx + 1, 4, sz + 1, "minecraft:polished_andesite")
            b.box(sx, 5, sz, sx, 11, sz, "minecraft:stone_bricks")
            b.box(sx - 1, 9, sz, sx + 1, 9, sz, "minecraft:gold_block")
            b.set(sx, 12, sz, "minecraft:glowstone")

    elif aid == "crocus_capital":
        # Flower capital at NIGHT: golden streetlamps, pale stone plaza, vibrant flower gardens
        b.enclose("minecraft:quartz_bricks", "minecraft:gold_block", 14, "minecraft:yellow_stained_glass", "minecraft:glowstone")
        for fx, fz, col in [(6, 10, "minecraft:red_wool"), (6, 26, "minecraft:magenta_wool"), (6, 42, "minecraft:yellow_wool"),
                            (W - 7, 10, "minecraft:light_blue_wool"), (W - 7, 26, "minecraft:pink_wool"), (W - 7, 42, "minecraft:orange_wool")]:
            b.box(fx - 2, 2, fz - 3, fx + 2, 2, fz + 3, col)
            b.lamp(fx + (4 if fx < CX else -4), 2, fz, "minecraft:gold_block", "minecraft:glowstone")
        b.ring_disc(CX, 1, CZ, 4, 6, "minecraft:water", "y")

    elif aid == "eclipse_gate_plaza":
        # MONUMENTAL GIANT BRONZE-AND-GOLD CLOCKWORK GATE with glowing violet veil!
        b.enclose("minecraft:quartz_bricks", "minecraft:gold_block", 24, None, "minecraft:shroomlight")
        b.ring_disc(CX, 12, D - 5, 7, 10.5, "minecraft:gold_block", "z")
        b.ring_disc(CX, 12, D - 6, 8, 9.5, "minecraft:copper_block", "z")
        b.ring_disc(CX, 12, D - 5, 0, 6.8, "minecraft:purple_stained_glass", "z")
        b.ring_disc(CX, 12, D - 5, 0, 2.5, "minecraft:magenta_concrete", "z")
        for k in range(12):
            ang = k * math.pi / 6.0
            b.set(int(round(CX + math.cos(ang) * 9)), int(round(12 + math.sin(ang) * 9)), D - 7, "minecraft:glowstone")

    elif aid in ("sun_village_hall", "sun_village_square"):
        # GIANT-SCALE OVERSIZED doors/arches COMPLETELY FROZEN IN THICK PALE-BLUE ICE!
        b.enclose("minecraft:packed_ice", "minecraft:blue_ice", 26, "minecraft:light_blue_stained_glass", "minecraft:sea_lantern")
        if aid == "sun_village_hall":
            b.box(1, 26, 1, W - 2, 26, D - 2, "minecraft:packed_ice")
        # Colossal giant-scale doorway behind boss
        b.box(CX - 9, 2, D - 6, CX + 9, 21, D - 3, "minecraft:blue_ice")
        b.box(CX - 6, 2, D - 5, CX + 6, 17, D - 3, "minecraft:stripped_spruce_wood")
        for z in (12, 28, 42):
            b.pillar(8, z, 2, 22, "minecraft:packed_ice", "minecraft:blue_ice", "minecraft:sea_lantern")
            b.pillar(W - 9, z, 2, 22, "minecraft:packed_ice", "minecraft:blue_ice", "minecraft:sea_lantern")

    elif aid == "eternal_flame_altar":
        # Sacred frozen crater holding a HUGE CARVED STONE FLAME BOWL radiating orange-gold fire!
        b.enclose("minecraft:basalt", "minecraft:blue_ice", 22, None, "minecraft:shroomlight")
        # Giant bowl behind boss spawn
        b.ring_disc(CX, 2, D - 8, 5, 9, "minecraft:deepslate_bricks", "y")
        b.ring_disc(CX, 4, D - 8, 7, 10, "minecraft:polished_deepslate", "y")
        b.ring_disc(CX, 5, D - 8, 0, 7, "minecraft:orange_concrete", "y")
        b.ring_disc(CX, 6, D - 8, 0, 4.5, "minecraft:glowstone", "y")
        b.box(CX - 2, 7, D - 10, CX + 2, 13, D - 6, "minecraft:yellow_stained_glass")
        b.box(CX - 1, 7, D - 9, CX + 1, 11, D - 7, "minecraft:shroomlight")

    elif aid in ("councillor_house", "cube_shadow", "first_face_canyon"):
        # Match FairyCraft Tartaros obsidian/deepslate/magenta rune palette + carved Face monolith!
        b.enclose("minecraft:deepslate_tiles", "minecraft:obsidian", 24, "minecraft:purple_stained_glass", "minecraft:shroomlight")
        if aid == "councillor_house":
            b.box(1, 24, 1, W - 2, 24, D - 2, "minecraft:deepslate_tiles")
            b.box(CX - 3, 1, 4, CX + 3, 1, D - 5, "minecraft:red_terracotta")
        elif aid == "cube_shadow":
            for px, pz in [(10, 14), (W - 11, 14), (10, 38), (W - 11, 38)]:
                b.box(px - 2, 6, pz - 2, px + 2, 11, pz + 2, "minecraft:obsidian")
                b.set(px, 8, pz, "minecraft:magenta_concrete")
        else:
            # TALL CARVED STONE FACE MONOLITH rising at the back of the canyon!
            b.box(CX - 5, 2, D - 7, CX + 5, 23, D - 3, "minecraft:polished_andesite")
            b.box(CX - 3, 15, D - 8, CX - 1, 17, D - 7, "minecraft:magenta_concrete")
            b.box(CX + 1, 15, D - 8, CX + 3, 17, D - 7, "minecraft:magenta_concrete")
            b.box(CX - 2, 9, D - 8, CX + 2, 10, D - 7, "minecraft:deepslate")

    return b, f1


BATCHES = {
    1: [
        dict(id="hakobe_trail", title="Mt. Frostspine Trail", tod=14000, floor="minecraft:snow_block", floor2="minecraft:packed_ice"),
        dict(id="hakobe_ridge", title="Mt. Frostspine Ridge", tod=18000, floor="minecraft:packed_ice", floor2="minecraft:snow_block"),
        dict(id="daybreak_hall", title="Daybreak Manor Library", tod=6000, floor="minecraft:polished_diorite", floor2="minecraft:calcite"),
        dict(id="daybreak_courtyard", title="Daybreak Courtyard", tod=4000, floor="minecraft:grass_block", floor2="minecraft:moss_block"),
        dict(id="oshibana_station", title="Railford Rail Line", tod=13000, floor="minecraft:polished_andesite", floor2="minecraft:stone_bricks"),
        dict(id="clover_valley", title="Greenhollow Canyon", tod=9000, floor="minecraft:coarse_dirt", floor2="minecraft:andesite"),
    ],
    2: [
        dict(id="galuna_village", title="Moonfall Village", tod=18000, floor="minecraft:mossy_cobblestone", floor2="minecraft:grass_block"),
        dict(id="magnolia_guild_hall", title="Rosehaven Guild Hall", tod=6000, floor="minecraft:oak_planks", floor2="minecraft:spruce_planks"),
        dict(id="phantom_approach", title="Phantom Approach", tod=15000, floor="minecraft:deepslate_tiles", floor2="minecraft:cobblestone"),
        dict(id="phantom_hall_interior", title="Phantom Hall Interior", tod=18000, floor="minecraft:polished_deepslate", floor2="minecraft:smooth_basalt"),
        dict(id="phantom_summit", title="Phantom Summit Chamber", tod=18000, floor="minecraft:polished_blackstone", floor2="minecraft:deepslate_tiles"),
        dict(id="spirit_grave_hill", title="Spirit Grave Hill", tod=17000, floor="minecraft:podzol", floor2="minecraft:mossy_cobblestone"),
        dict(id="spirit_king_hall", title="Lion Spirit's Trial Hall", tod=5000, floor="minecraft:quartz_block", floor2="minecraft:calcite"),
    ],
    3: [
        dict(id="akane_resort_pier", title="Sunset Cove Pier", tod=11500, floor="minecraft:oak_planks", floor2="minecraft:sand"),
        dict(id="heaven_tower_cells", title="Tower of Heaven Cells", tod=18000, floor="minecraft:deepslate_tiles", floor2="minecraft:polished_andesite"),
        dict(id="heaven_card_room", title="Tower Card Chamber", tod=18000, floor="minecraft:red_terracotta", floor2="minecraft:black_terracotta"),
        dict(id="heaven_stairwell", title="Tower Spiral Stairwell", tod=18000, floor="minecraft:stone_bricks", floor2="minecraft:polished_diorite"),
        dict(id="heaven_keep_landing", title="Tower Keep Landing", tod=17000, floor="minecraft:polished_diorite", floor2="minecraft:stone_bricks"),
        dict(id="heaven_tower_summit", title="Tower Summit Altar", tod=18000, floor="minecraft:quartz_bricks", floor2="minecraft:polished_deepslate"),
        dict(id="magnolia_east_bridge", title="Rosehaven East Bridge", tod=6000, floor="minecraft:stone_bricks", floor2="minecraft:cobblestone"),
        dict(id="magnolia_central_avenue", title="Rosehaven Central Avenue", tod=6000, floor="minecraft:polished_andesite", floor2="minecraft:cobblestone"),
        dict(id="magnolia_square", title="Rosehaven Square", tod=5000, floor="minecraft:stone_bricks", floor2="minecraft:polished_diorite"),
        dict(id="kardia_cathedral", title="The Bell Cathedral", tod=15000, floor="minecraft:polished_diorite", floor2="minecraft:calcite"),
        dict(id="worth_woodsea", title="The Deepwood", tod=10000, floor="minecraft:grass_block", floor2="minecraft:podzol"),
        dict(id="nirvana_ruins", title="Nirvana Ruins", tod=16000, floor="minecraft:mossy_stone_bricks", floor2="minecraft:polished_basalt"),
        dict(id="nirvana_core", title="Nirvana Core Chamber", tod=18000, floor="minecraft:polished_blackstone", floor2="minecraft:obsidian"),
    ],
    4: [
        dict(id="edolas_forest_hideout", title="Edolas Forest Hideout", tod=14000, floor="minecraft:moss_block", floor2="minecraft:coarse_dirt"),
        dict(id="edolas_royal_city", title="Edolas Royal Plaza", tod=4000, floor="minecraft:quartz_bricks", floor2="minecraft:polished_diorite"),
        dict(id="tenrou_great_tree", title="Elderleaf Great Tree", tod=6000, floor="minecraft:moss_block", floor2="minecraft:grass_block"),
        dict(id="tenrou_beach", title="Elderleaf Isle Beach", tod=12500, floor="minecraft:sand", floor2="minecraft:smooth_sandstone"),
        dict(id="tenrou_airship", title="Dark Guild Airship Deck", tod=16000, floor="minecraft:dark_oak_planks", floor2="minecraft:spruce_planks"),
        dict(id="magnolia_windmill_hall", title="Rosehaven Windmill Hall", tod=6000, floor="minecraft:oak_planks", floor2="minecraft:grass_block"),
        dict(id="twilight_ogre_hall", title="Twilight Ogre Hall", tod=14000, floor="minecraft:polished_andesite", floor2="minecraft:deepslate"),
    ],
    5: [
        dict(id="domus_flau_arena", title="Domus Flau Arena", tod=5000, floor="minecraft:smooth_sandstone", floor2="minecraft:sandstone"),
        dict(id="crocus_capital", title="Kingsbloom Capital Square", tod=18000, floor="minecraft:calcite", floor2="minecraft:smooth_sandstone"),
        dict(id="eclipse_gate_plaza", title="Eclipse Gate Plaza", tod=18000, floor="minecraft:polished_blackstone", floor2="minecraft:deepslate_tiles"),
        dict(id="sun_village_hall", title="Frozen Emberhearth Hall", tod=15000, floor="minecraft:packed_ice", floor2="minecraft:blue_ice"),
        dict(id="sun_village_square", title="Emberhearth Square", tod=14000, floor="minecraft:snow_block", floor2="minecraft:packed_ice"),
        dict(id="eternal_flame_altar", title="Eternal Flame Altar", tod=18000, floor="minecraft:polished_deepslate", floor2="minecraft:blue_ice"),
        dict(id="councillor_house", title="Councillor's Estate", tod=17000, floor="minecraft:dark_oak_planks", floor2="minecraft:polished_diorite"),
        dict(id="cube_shadow", title="Shadow of the Cube", tod=18000, floor="minecraft:polished_blackstone_bricks", floor2="minecraft:obsidian"),
        dict(id="first_face_canyon", title="First Face Canyon", tod=18000, floor="minecraft:basalt", floor2="minecraft:polished_deepslate"),
    ],
}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--batch", type=int, choices=sorted(BATCHES.keys()))
    ap.add_argument("--all", action="store_true")
    args = ap.parse_args()
    targets = list(BATCHES.keys()) if args.all else ([args.batch] if args.batch else [])
    if not targets:
        ap.error("Specify --batch N or --all")
    import sys
    sys.path.insert(0, str(ROOT / "tools/art/quest_world"))
    from make_story_arenas import CUTS, TOWNS, WORLDS
    cut = " ".join(CUTS.values()).split() + TOWNS + WORLDS
    total = 0
    for bn in targets:
        for cfg in BATCHES[bn]:
            if cfg["id"] in cut:
                continue
            b, floor_blk = build_show_arena(cfg)
            n = b.save(cfg["id"], cfg["title"], cfg["tod"], floor_blk)
            print(f"[batch {bn}] {cfg['id']:26s} {W}x{H}x{D}  {n:5d} blocks")
            total += 1
    print(f"Generated {total} show-look arenas.")


if __name__ == "__main__":
    main()
