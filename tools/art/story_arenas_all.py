#!/usr/bin/env python3
"""
Generates all 42 remaining original story battle arenas (Part 2C) into:
  common/src/main/resources/data/arcaneguilds/structure/story/<id>.nbt
  common/src/main/resources/data/arcaneguilds/quest_arenas/<id>.json

Supports --batch 1..5 (3 chapters per batch) or --all.
Every arena is <= 56x32x56 (well under 64x40x64), enclosed with a backdrop so no void shows
from the fight floor, well-lit, and guarantees solid floor + 3 free air blocks at every spawn.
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


# ---------------------------------------------------------------------------
# Minimal big-endian NBT writer (matching tools/art/story_arenas.py)
# ---------------------------------------------------------------------------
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


def _pack_state(block: str, props: dict | None = None) -> bytes:
    fields = [_nbt_tag(8, "Name", _nbt_str(block))]
    if props:
        pfields = [_nbt_tag(8, k, _nbt_str(str(v))) for k, v in sorted(props.items())]
        fields.append(_nbt_tag(10, "Properties", _nbt_compound(pfields)))
    return _nbt_compound(fields)


class Builder:
    def __init__(self, w: int, h: int, d: int):
        assert w <= 64 and h <= 40 and d <= 64, f"Arena too big: {w}x{h}x{d}"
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

    def clear(self, x0: int, y0: int, z0: int, x1: int, y1: int, z1: int):
        self.box(x0, y0, z0, x1, y1, z1, "minecraft:air")

    def checker(self, x0, z0, x1, z1, y, a, b):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                self.set(x, y, z, a if (x + z) % 2 == 0 else b)

    def pillar(self, x: int, z: int, y0: int, y1: int, shaft: str, cap: str, light: str | None = None):
        for y in range(y0, y1 + 1):
            self.set(x, y, z, cap if (y == y0 or y == y1) else shaft)
        if light:
            self.set(x, (y0 + y1) // 2, z, light)

    def lantern_post(self, x: int, y: int, z: int, post: str, light: str = "minecraft:sea_lantern"):
        self.set(x, y, z, post)
        self.set(x, y + 1, z, post)
        self.set(x, y + 2, z, post)
        self.set(x, y + 3, z, light)

    def tree(self, x: int, y: int, z: int, log: str, leaf: str, height: int = 6):
        for dy in range(height):
            self.set(x, y + dy, z, log)
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                for dy in range(height - 2, height + 2):
                    if abs(dx) + abs(dz) + abs(dy - (height - 1)) <= 3:
                        if not (dx == 0 and dz == 0 and dy < height):
                            self.set(x + dx, y + dy, z + dz, leaf)

    def ensure_spawn(self, pos: tuple[int, int, int], floor_block: str):
        x, y, z = pos
        if (x, y - 1, z) not in self.blocks:
            self.set(x, y - 1, z, floor_block)
        for dy in range(3):
            self.set(x, y + dy, z, "minecraft:air")

    def save(self, arena_id: str, title: str, time_of_day: int,
             player_spawn: tuple[int, int, int], boss_spawn: tuple[int, int, int],
             minion_spawns: list[tuple[int, int, int]], floor_block: str):
        self.ensure_spawn(player_spawn, floor_block)
        self.ensure_spawn(boss_spawn, floor_block)
        for ms in minion_spawns:
            self.ensure_spawn(ms, floor_block)

        palette_list = ["minecraft:air"]
        palette_idx = {"minecraft:air": 0}
        for blk in sorted(set(self.blocks.values())):
            if blk not in palette_idx:
                palette_idx[blk] = len(palette_list)
                palette_list.append(blk)

        block_tags = []
        for (x, y, z), blk in self.blocks.items():
            block_tags.append(_nbt_compound([
                _nbt_tag(9, "pos", _nbt_list(3, [_nbt_int(x), _nbt_int(y), _nbt_int(z)])),
                _nbt_tag(3, "state", _nbt_int(palette_idx[blk])),
            ]))

        palette_tags = [_pack_state(b) for b in palette_list]
        root = _nbt_compound([
            _nbt_tag(9, "size", _nbt_list(3, [_nbt_int(self.w), _nbt_int(self.h), _nbt_int(self.d)])),
            _nbt_tag(9, "entities", _nbt_list(10, [])),
            _nbt_tag(9, "palette", _nbt_list(10, palette_tags)),
            _nbt_tag(9, "blocks", _nbt_list(10, block_tags)),
            _nbt_tag(3, "DataVersion", _nbt_int(3955)),
        ])
        nbt_bytes = _nbt_tag(10, "", root)
        STRUCT_DIR.mkdir(parents=True, exist_ok=True)
        ARENA_DIR.mkdir(parents=True, exist_ok=True)
        (STRUCT_DIR / f"{arena_id}.nbt").write_bytes(gzip.compress(nbt_bytes))

        meta = {
            "id": arena_id,
            "title": title,
            "structure": f"arcaneguilds:story/{arena_id}",
            "version": 1,
            "time_of_day": time_of_day,
            "player_spawn": list(player_spawn),
            "boss_spawn": list(boss_spawn),
            "minion_spawns": [list(p) for p in minion_spawns],
        }
        (ARENA_DIR / f"{arena_id}.json").write_text(json.dumps(meta, indent=2) + "\n", encoding="utf-8")
        return len(self.blocks)


# ---------------------------------------------------------------------------
# Architectural Templates (every arena stays <= 52x26x52, zero void visible!)
# ---------------------------------------------------------------------------
W, H, D = 52, 26, 52
CX, CZ = W // 2, D // 2
PS = (CX, 2, 10)
BS = (CX, 2, 40)
MS = [(CX - 8, 2, 36), (CX + 8, 2, 36), (CX - 12, 2, 30), (CX + 12, 2, 30), (CX - 6, 2, 42), (CX + 6, 2, 42)]


def enclose_walls(b: Builder, wall: str, trim: str, height: int, window: str | None = None, light: str | None = None):
    for y in range(2, height):
        blk = trim if (y == 2 or y == height - 1 or y == height // 2) else wall
        for x in range(1, W - 1):
            win = window and 5 <= y <= height - 5 and (x % 8 in (3, 4, 5))
            b.set(x, y, 1, window if win else blk)
            b.set(x, y, D - 2, window if win else blk)
        for z in range(1, D - 1):
            win = window and 5 <= y <= height - 5 and (z % 8 in (3, 4, 5))
            b.set(1, y, z, window if win else blk)
            b.set(W - 2, y, z, window if win else blk)
    if light:
        for i in range(6, W - 5, 10):
            b.set(i, 5, 2, light)
            b.set(i, 5, D - 3, light)
            b.set(2, 5, i, light)
            b.set(W - 3, 5, i, light)


def build_template(cfg: dict) -> tuple[Builder, str]:
    kind = cfg["kind"]
    b = Builder(W, H, D)
    f1, f2 = cfg["floor"], cfg.get("floor2", cfg["floor"])
    wall, trim = cfg["wall"], cfg["trim"]
    accent = cfg.get("accent", trim)
    light = cfg.get("light", "minecraft:glowstone")

    # Solid subfloor + arena floor
    b.box(0, 0, 0, W - 1, 0, D - 1, trim)
    b.checker(1, 1, W - 2, D - 2, 1, f1, f2)

    if kind == "mountain":
        # Raised snow/rock cliffs all around + spruce pines + glowing ice cracks
        for i in range(0, W):
            for z in (0, 1, 2, D - 3, D - 2, D - 1):
                ridge = 10 + int(6 * abs(math.sin(i * 0.27 + z)))
                b.box(i, 1, z, i, ridge, z, wall if ridge % 2 == 0 else trim)
                b.set(i, ridge + 1, z, accent)
        for i in range(0, D):
            for x in (0, 1, 2, W - 3, W - 2, W - 1):
                ridge = 10 + int(6 * abs(math.cos(i * 0.23 + x)))
                b.box(x, 1, i, x, ridge, i, wall if ridge % 2 == 0 else trim)
                b.set(x, ridge + 1, i, accent)
        for tx, tz in [(7, 8), (44, 8), (6, 26), (45, 26), (8, 43), (43, 43)]:
            b.tree(tx, 2, tz, "minecraft:spruce_log", "minecraft:spruce_leaves", 7)
            b.lantern_post(tx + (3 if tx < CX else -3), 2, tz, "minecraft:spruce_fence", light)
        # Center path runner
        b.box(CX - 3, 1, 6, CX + 3, 1, D - 7, f2)
        for z in range(10, D - 8, 8):
            b.set(CX - 4, 1, z, light)
            b.set(CX + 4, 1, z, light)

    elif kind == "hall":
        win = cfg.get("window", "minecraft:stained_glass" if False else "minecraft:cyan_stained_glass")
        roof = cfg.get("roof", trim)
        enclose_walls(b, wall, trim, 18, win, light)
        # High vaulted roof so no void shows
        b.box(1, 18, 1, W - 2, 18, D - 2, roof)
        for x in range(4, W - 4, 8):
            for z in (12, 26, 40):
                b.set(x, 17, z, light)
        # Grand carpet runner & side colonnades
        b.box(CX - 3, 1, 4, CX + 3, 1, D - 5, accent)
        b.box(CX - 4, 1, 4, CX - 4, 1, D - 5, trim)
        b.box(CX + 4, 1, 4, CX + 4, 1, D - 5, trim)
        for z in (10, 18, 26, 34, 42):
            b.pillar(10, z, 2, 17, wall, trim, light if z == 26 else None)
            b.pillar(W - 11, z, 2, 17, wall, trim, light if z == 26 else None)
        # Dais behind boss spawn
        b.box(CX - 7, 2, D - 8, CX + 7, 2, D - 3, trim)
        b.box(CX - 5, 3, D - 5, CX + 5, 6, D - 3, accent)

    elif kind == "courtyard":
        enclose_walls(b, wall, trim, 14, cfg.get("window", "minecraft:iron_bars"), light)
        # Battlement crest
        for i in range(1, W - 1, 2):
            b.set(i, 14, 1, trim)
            b.set(i, 14, D - 2, trim)
            b.set(1, 14, i, trim)
            b.set(W - 2, 14, i, trim)
        # Decorative corners with lanterns & banners/trees
        for px, pz in [(8, 8), (W - 9, 8), (8, D - 9), (W - 9, D - 9)]:
            b.box(px - 2, 2, pz - 2, px + 2, 2, pz + 2, trim)
            if cfg.get("trees", False):
                b.tree(px, 3, pz, cfg.get("log", "minecraft:oak_log"), cfg.get("leaf", "minecraft:oak_leaves"), 6)
            else:
                b.pillar(px, pz, 3, 10, wall, trim, light)
        # Central inlaid emblem
        for dx in range(-4, 5):
            for dz in range(-4, 5):
                if abs(dx) + abs(dz) <= 5:
                    b.set(CX + dx, 1, CZ + dz, accent)
        b.set(CX, 1, CZ, light)

    elif kind == "village":
        enclose_walls(b, wall, trim, 12, None, light)
        # Low timber-framed house facades flanking the square
        for hz in (6, 20, 34):
            b.box(3, 2, hz, 9, 9, hz + 8, cfg.get("house", "minecraft:white_terracotta"))
            b.box(3, 10, hz, 9, 10, hz + 8, accent)
            b.box(W - 10, 2, hz, W - 4, 9, hz + 8, cfg.get("house", "minecraft:white_terracotta"))
            b.box(W - 10, 10, hz, W - 4, 10, hz + 8, accent)
            b.set(9, 5, hz + 4, light)
            b.set(W - 10, 5, hz + 4, light)
        # Center well/circle & lantern posts
        for lx, lz in [(16, 12), (W - 17, 12), (16, 38), (W - 17, 38)]:
            b.lantern_post(lx, 2, lz, trim, light)
        b.box(CX - 3, 1, CZ - 3, CX + 3, 1, CZ + 3, accent)

    elif kind == "coastal":
        # Water/clouds surrounding a broad pier/deck/beach with tall sea-wall/cliff backdrop
        enclose_walls(b, wall, trim, 12, None, light)
        b.box(2, 1, 2, W - 3, 1, D - 3, cfg.get("surround", "minecraft:water"))
        b.box(8, 1, 4, W - 9, 1, D - 5, f1)
        b.box(8, 2, 4, 8, 2, D - 5, trim)
        b.box(W - 9, 2, 4, W - 9, 2, D - 5, trim)
        for z in (10, 22, 34, 42):
            b.lantern_post(9, 2, z, trim, light)
            b.lantern_post(W - 10, 2, z, trim, light)
        if cfg.get("masts", False):
            for mz in (16, 34):
                b.pillar(5, mz, 2, 20, trim, wall, light)
                b.box(5, 11, mz - 3, 5, 17, mz + 3, accent)
                b.pillar(W - 6, mz, 2, 20, trim, wall, light)
                b.box(W - 6, 11, mz - 3, W - 6, 17, mz + 3, accent)

    elif kind == "forest":
        enclose_walls(b, wall, trim, 13, None, light)
        for tx, tz in [(6, 6), (14, 6), (37, 6), (45, 6), (6, 20), (45, 20), (6, 34), (45, 34), (10, 44), (41, 44)]:
            b.tree(tx, 2, tz, cfg.get("log", "minecraft:dark_oak_log"), cfg.get("leaf", "minecraft:dark_oak_leaves"), 8)
            b.set(tx, 3, tz + (1 if tz < CZ else -1), light)
        # Canopy rim along perimeter
        for x in range(1, W - 1):
            for z in (1, 2, 3, D - 4, D - 3, D - 2):
                b.set(x, 12, z, cfg.get("leaf", "minecraft:dark_oak_leaves"))
                b.set(x, 13, z, cfg.get("leaf", "minecraft:dark_oak_leaves"))
        b.box(CX - 3, 1, 6, CX + 3, 1, D - 7, f2)
        b.box(CX - 6, 1, CZ - 6, CX + 6, 1, CZ + 6, accent)
        b.set(CX, 1, CZ, light)

    elif kind == "tower":
        # Octagonal/circular gothic tower interior with tall roof & glowing runes
        r = 23
        for x in range(1, W - 1):
            for z in range(1, D - 1):
                dist = math.hypot(x - CX, z - CZ)
                if r - 1 <= dist <= r + 1.5:
                    for y in range(2, 21):
                        blk = trim if (y in (2, 10, 20)) else wall
                        if (x + z) % 9 == 0 and 6 <= y <= 15:
                            blk = accent
                        b.set(x, y, z, blk)
                elif dist < r - 1:
                    b.set(x, 21, z, trim)
                    if int(dist) % 6 == 0 and (x == CX or z == CZ):
                        b.set(x, 20, z, light)
        # 8 inner pillars with lights
        for k in range(8):
            ang = k * math.pi / 4.0
            px = int(round(CX + math.cos(ang) * 14))
            pz = int(round(CZ + math.sin(ang) * 14))
            b.pillar(px, pz, 2, 20, wall, accent, light)
        # Center sigil
        for x in range(CX - 6, CX + 7):
            for z in range(CZ - 6, CZ + 7):
                d = math.hypot(x - CX, z - CZ)
                if 4.5 <= d <= 5.5:
                    b.set(x, 1, z, accent)
        b.set(CX, 1, CZ, light)

    elif kind == "colosseum":
        # Tiered circular stadium seating around a clean sandy/stone fight floor
        for x in range(1, W - 1):
            for z in range(1, D - 1):
                dist = math.hypot(x - CX, z - CZ)
                if 19 <= dist <= 24:
                    tier = int(dist - 19) * 2 + 2
                    b.box(x, 2, z, x, tier, z, wall if int(dist) % 2 == 0 else trim)
                if 23 <= dist <= 25:
                    b.box(x, 10, z, x, 17, z, wall)
                    if (x + z) % 7 == 0:
                        b.set(x, 15, z, light)
                    b.set(x, 18, z, accent)
        # Arena banners
        for k in range(8):
            ang = k * math.pi / 4.0
            px = int(round(CX + math.cos(ang) * 18.5))
            pz = int(round(CZ + math.sin(ang) * 18.5))
            b.box(px, 2, pz, px, 7, pz, accent)
            b.set(px, 8, pz, light)

    elif kind == "altar":
        # Circular crater rim with glowing monoliths and sacred central seal
        for x in range(1, W - 1):
            for z in range(1, D - 1):
                dist = math.hypot(x - CX, z - CZ)
                if 20 <= dist <= 25:
                    top = 9 + int(4 * abs(math.sin(math.atan2(z - CZ, x - CX) * 6)))
                    b.box(x, 2, z, x, top, z, wall if top % 2 == 0 else trim)
                    b.set(x, top + 1, z, accent)
        for k in range(6):
            ang = k * math.pi / 3.0
            px = int(round(CX + math.cos(ang) * 15))
            pz = int(round(CZ + math.sin(ang) * 15))
            b.pillar(px, pz, 2, 11, trim, accent, light)
        for x in range(CX - 5, CX + 6):
            for z in range(CZ - 5, CZ + 6):
                if math.hypot(x - CX, z - CZ) <= 4.5:
                    b.set(x, 1, z, accent)
        b.set(CX, 1, CZ, light)

    elif kind == "station":
        enclose_walls(b, wall, trim, 15, "minecraft:iron_bars", light)
        # Twin raised platforms + recessed gravel/iron rail track down the side
        b.box(6, 1, 3, 14, 1, D - 4, "minecraft:gravel")
        for z in range(4, D - 4):
            b.set(8, 2, z, "minecraft:iron_bars")
            b.set(12, 2, z, "minecraft:iron_bars")
        for z in (12, 26, 40):
            b.lantern_post(16, 2, z, trim, light)
            b.lantern_post(W - 8, 2, z, trim, light)
        b.box(16, 1, 4, W - 5, 1, D - 5, f1)

    return b, f1


# ---------------------------------------------------------------------------
# All 42 Remaining Story Fight Arenas (grouped in 3-chapter batches)
# ---------------------------------------------------------------------------
BATCHES = {
    1: [
        # Ch 1 hakobe
        dict(id="hakobe_trail", title="Mt. Hakobe Trail", kind="mountain", tod=14000,
             floor="minecraft:snow_block", floor2="minecraft:packed_ice", wall="minecraft:stone",
             trim="minecraft:deepslate_bricks", accent="minecraft:snow_block", light="minecraft:sea_lantern"),
        dict(id="hakobe_ridge", title="Mt. Hakobe Ridge", kind="mountain", tod=18000,
             floor="minecraft:packed_ice", floor2="minecraft:snow_block", wall="minecraft:deepslate",
             trim="minecraft:blue_ice", accent="minecraft:powder_snow", light="minecraft:sea_lantern"),
        # Ch 2 daybreak
        dict(id="daybreak_hall", title="Daybreak Manor Hall", kind="hall", tod=6000,
             floor="minecraft:polished_diorite", floor2="minecraft:calcite", wall="minecraft:quartz_bricks",
             trim="minecraft:dark_oak_planks", accent="minecraft:red_wool", window="minecraft:yellow_stained_glass",
             roof="minecraft:dark_oak_planks", light="minecraft:glowstone"),
        dict(id="daybreak_courtyard", title="Daybreak Courtyard", kind="courtyard", tod=4000,
             floor="minecraft:smooth_sandstone", floor2="minecraft:stone_bricks", wall="minecraft:stone_bricks",
             trim="minecraft:cut_sandstone", accent="minecraft:emerald_block", trees=True, light="minecraft:glowstone"),
        # Ch 3 eisenwald
        dict(id="oshibana_station", title="Oshibana Rail Line", kind="station", tod=13000,
             floor="minecraft:polished_andesite", floor2="minecraft:stone_bricks", wall="minecraft:bricks",
             trim="minecraft:deepslate_bricks", accent="minecraft:gold_block", light="minecraft:shroomlight"),
        dict(id="clover_valley", title="Clover Canyon", kind="mountain", tod=9000,
             floor="minecraft:coarse_dirt", floor2="minecraft:andesite", wall="minecraft:terracotta",
             trim="minecraft:stone_bricks", accent="minecraft:moss_block", light="minecraft:shroomlight"),
    ],
    2: [
        # Ch 4 galuna_island
        dict(id="galuna_village", title="Galuna Island Village", kind="village", tod=16000,
             floor="minecraft:mossy_cobblestone", floor2="minecraft:grass_block", wall="minecraft:mossy_stone_bricks",
             trim="minecraft:spruce_planks", house="minecraft:stripped_spruce_wood",
             accent="minecraft:purple_terracotta", light="minecraft:sea_lantern"),
        # Ch 5 phantom_lord
        dict(id="magnolia_guild_hall", title="Magnolia Guild Hall", kind="hall", tod=6000,
             floor="minecraft:oak_planks", floor2="minecraft:spruce_planks", wall="minecraft:stone_bricks",
             trim="minecraft:spruce_log", accent="minecraft:light_blue_wool", window="minecraft:light_blue_stained_glass",
             roof="minecraft:spruce_planks", light="minecraft:glowstone"),
        dict(id="phantom_approach", title="Phantom Approach", kind="courtyard", tod=15000,
             floor="minecraft:deepslate_tiles", floor2="minecraft:cobblestone", wall="minecraft:deepslate_bricks",
             trim="minecraft:polished_blackstone", accent="minecraft:purple_concrete", light="minecraft:sea_lantern"),
        dict(id="phantom_hall_interior", title="Phantom Hall Interior", kind="hall", tod=18000,
             floor="minecraft:polished_deepslate", floor2="minecraft:smooth_basalt", wall="minecraft:deepslate_bricks",
             trim="minecraft:polished_blackstone_bricks", accent="minecraft:blue_concrete",
             window="minecraft:purple_stained_glass", roof="minecraft:blackstone", light="minecraft:sea_lantern"),
        dict(id="phantom_summit", title="Phantom Summit Chamber", kind="tower", tod=18000,
             floor="minecraft:polished_blackstone", floor2="minecraft:deepslate_tiles", wall="minecraft:deepslate_bricks",
             trim="minecraft:blackstone", accent="minecraft:cyan_terracotta", light="minecraft:sea_lantern"),
        # Ch 6 loke
        dict(id="spirit_grave_hill", title="Spirit Grave Hill", kind="forest", tod=17000,
             floor="minecraft:podzol", floor2="minecraft:mossy_cobblestone", wall="minecraft:mossy_stone_bricks",
             trim="minecraft:spruce_log", accent="minecraft:light_blue_terracotta", light="minecraft:sea_lantern"),
        dict(id="spirit_king_hall", title="Lion Spirit's Trial Hall", kind="hall", tod=5000,
             floor="minecraft:quartz_block", floor2="minecraft:calcite", wall="minecraft:quartz_bricks",
             trim="minecraft:gold_block", accent="minecraft:yellow_wool", window="minecraft:yellow_stained_glass",
             roof="minecraft:polished_diorite", light="minecraft:glowstone"),
    ],
    3: [
        # Ch 7 tower_of_heaven
        dict(id="akane_resort_pier", title="Akane Resort Pier", kind="coastal", tod=11500,
             floor="minecraft:oak_planks", floor2="minecraft:sand", surround="minecraft:water",
             wall="minecraft:sandstone", trim="minecraft:birch_planks", accent="minecraft:cyan_wool",
             light="minecraft:glowstone"),
        dict(id="heaven_tower_cells", title="Tower of Heaven Cells", kind="tower", tod=18000,
             floor="minecraft:deepslate_tiles", floor2="minecraft:polished_andesite", wall="minecraft:cobbled_deepslate",
             trim="minecraft:iron_block", accent="minecraft:cyan_concrete", light="minecraft:sea_lantern"),
        dict(id="heaven_card_room", title="Tower Card Chamber", kind="hall", tod=18000,
             floor="minecraft:red_terracotta", floor2="minecraft:black_terracotta", wall="minecraft:deepslate_bricks",
             trim="minecraft:gold_block", accent="minecraft:red_wool", window="minecraft:red_stained_glass",
             roof="minecraft:polished_blackstone", light="minecraft:shroomlight"),
        dict(id="heaven_stairwell", title="Tower Spiral Stairwell", kind="tower", tod=18000,
             floor="minecraft:stone_bricks", floor2="minecraft:polished_diorite", wall="minecraft:deepslate_bricks",
             trim="minecraft:quartz_bricks", accent="minecraft:light_blue_concrete", light="minecraft:sea_lantern"),
        dict(id="heaven_keep_landing", title="Tower Keep Landing", kind="courtyard", tod=17000,
             floor="minecraft:polished_diorite", floor2="minecraft:stone_bricks", wall="minecraft:deepslate_bricks",
             trim="minecraft:quartz_block", accent="minecraft:blue_ice", light="minecraft:sea_lantern"),
        dict(id="heaven_tower_summit", title="Tower Summit Altar", kind="altar", tod=18000,
             floor="minecraft:quartz_bricks", floor2="minecraft:polished_deepslate", wall="minecraft:deepslate_tiles",
             trim="minecraft:quartz_block", accent="minecraft:cyan_concrete", light="minecraft:sea_lantern"),
        # Ch 8 battle_of_fairy_tail
        dict(id="magnolia_east_bridge", title="Magnolia East Bridge", kind="coastal", tod=6000,
             floor="minecraft:stone_bricks", floor2="minecraft:cobblestone", surround="minecraft:water",
             wall="minecraft:bricks", trim="minecraft:oak_log", accent="minecraft:green_wool",
             light="minecraft:glowstone"),
        dict(id="magnolia_central_avenue", title="Magnolia Central Avenue", kind="courtyard", tod=6000,
             floor="minecraft:polished_andesite", floor2="minecraft:cobblestone", wall="minecraft:bricks",
             trim="minecraft:smooth_stone", accent="minecraft:orange_terracotta", trees=True, light="minecraft:glowstone"),
        dict(id="magnolia_square", title="Magnolia Square", kind="village", tod=5000,
             floor="minecraft:stone_bricks", floor2="minecraft:polished_diorite", wall="minecraft:bricks",
             trim="minecraft:spruce_planks", house="minecraft:white_concrete", accent="minecraft:blue_wool",
             light="minecraft:glowstone"),
        dict(id="kardia_cathedral", title="Kardia Cathedral", kind="hall", tod=15000,
             floor="minecraft:polished_diorite", floor2="minecraft:calcite", wall="minecraft:stone_bricks",
             trim="minecraft:gold_block", accent="minecraft:yellow_wool", window="minecraft:yellow_stained_glass",
             roof="minecraft:deepslate_tiles", light="minecraft:glowstone"),
        # Ch 9 oracion_seis
        dict(id="worth_woodsea", title="Worth Woodsea", kind="forest", tod=10000,
             floor="minecraft:grass_block", floor2="minecraft:podzol", wall="minecraft:mossy_cobblestone",
             trim="minecraft:dark_oak_log", accent="minecraft:lime_terracotta", light="minecraft:shroomlight"),
        dict(id="nirvana_ruins", title="Nirvana Ruins", kind="tower", tod=16000,
             floor="minecraft:mossy_stone_bricks", floor2="minecraft:polished_basalt", wall="minecraft:cracked_stone_bricks",
             trim="minecraft:deepslate_bricks", accent="minecraft:purple_terracotta", light="minecraft:shroomlight"),
        dict(id="nirvana_core", title="Nirvana Core Chamber", kind="altar", tod=18000,
             floor="minecraft:polished_blackstone", floor2="minecraft:obsidian", wall="minecraft:deepslate_tiles",
             trim="minecraft:purple_concrete", accent="minecraft:magenta_concrete", light="minecraft:shroomlight"),
    ],
    4: [
        # Ch 10 edolas_story
        dict(id="edolas_forest_hideout", title="Edolas Forest Hideout", kind="forest", tod=14000,
             floor="minecraft:moss_block", floor2="minecraft:coarse_dirt", wall="minecraft:spruce_log",
             trim="minecraft:stripped_spruce_wood", log="minecraft:birch_log", leaf="minecraft:azalea_leaves",
             accent="minecraft:cyan_terracotta", light="minecraft:sea_lantern"),
        dict(id="edolas_royal_city", title="Edolas Royal Plaza", kind="courtyard", tod=4000,
             floor="minecraft:quartz_bricks", floor2="minecraft:polished_diorite", wall="minecraft:white_concrete",
             trim="minecraft:gold_block", accent="minecraft:light_blue_concrete", light="minecraft:sea_lantern"),
        # Ch 11 tenrou
        dict(id="tenrou_great_tree", title="Tenrou Great Tree", kind="forest", tod=6000,
             floor="minecraft:moss_block", floor2="minecraft:grass_block", wall="minecraft:oak_log",
             trim="minecraft:mossy_stone_bricks", log="minecraft:oak_log", leaf="minecraft:flowering_azalea_leaves",
             accent="minecraft:emerald_block", light="minecraft:glowstone"),
        dict(id="tenrou_beach", title="Tenrou Island Beach", kind="coastal", tod=12500,
             floor="minecraft:sand", floor2="minecraft:smooth_sandstone", surround="minecraft:water",
             wall="minecraft:sandstone", trim="minecraft:jungle_planks", accent="minecraft:orange_wool",
             light="minecraft:glowstone"),
        dict(id="tenrou_airship", title="Dark Guild Airship Deck", kind="coastal", tod=16000,
             floor="minecraft:dark_oak_planks", floor2="minecraft:spruce_planks", surround="minecraft:light_blue_stained_glass",
             wall="minecraft:deepslate_bricks", trim="minecraft:gold_block", accent="minecraft:purple_wool",
             masts=True, light="minecraft:shroomlight"),
        # Ch 12 x791
        dict(id="magnolia_windmill_hall", title="Magnolia Windmill Hall", kind="village", tod=6000,
             floor="minecraft:oak_planks", floor2="minecraft:grass_block", wall="minecraft:cobblestone",
             trim="minecraft:spruce_log", house="minecraft:birch_planks", accent="minecraft:green_terracotta",
             light="minecraft:glowstone"),
        dict(id="twilight_ogre_hall", title="Twilight Ogre Hall", kind="hall", tod=14000,
             floor="minecraft:polished_andesite", floor2="minecraft:deepslate", wall="minecraft:bricks",
             trim="minecraft:polished_blackstone", accent="minecraft:orange_wool",
             window="minecraft:orange_stained_glass", roof="minecraft:dark_oak_planks", light="minecraft:shroomlight"),
    ],
    5: [
        # Ch 13 grand_magic_games
        dict(id="domus_flau_arena", title="Domus Flau Arena", kind="colosseum", tod=5000,
             floor="minecraft:smooth_sandstone", floor2="minecraft:sandstone", wall="minecraft:quartz_bricks",
             trim="minecraft:polished_diorite", accent="minecraft:gold_block", light="minecraft:glowstone"),
        dict(id="crocus_capital", title="Crocus Capital Square", kind="courtyard", tod=6000,
             floor="minecraft:calcite", floor2="minecraft:smooth_sandstone", wall="minecraft:terracotta",
             trim="minecraft:gold_block", accent="minecraft:light_blue_wool", trees=True, light="minecraft:glowstone"),
        dict(id="eclipse_gate_plaza", title="Eclipse Gate Plaza", kind="altar", tod=18000,
             floor="minecraft:polished_blackstone", floor2="minecraft:deepslate_tiles", wall="minecraft:quartz_bricks",
             trim="minecraft:gold_block", accent="minecraft:purple_concrete", light="minecraft:shroomlight"),
        # Ch 14 sun_village
        dict(id="sun_village_hall", title="Frozen Sun Village Hall", kind="hall", tod=15000,
             floor="minecraft:packed_ice", floor2="minecraft:blue_ice", wall="minecraft:snow_block",
             trim="minecraft:prismarine_bricks", accent="minecraft:cyan_wool",
             window="minecraft:light_blue_stained_glass", roof="minecraft:packed_ice", light="minecraft:sea_lantern"),
        dict(id="sun_village_square", title="Sun Village Square", kind="village", tod=14000,
             floor="minecraft:snow_block", floor2="minecraft:packed_ice", wall="minecraft:blue_ice",
             trim="minecraft:spruce_planks", house="minecraft:packed_ice", accent="minecraft:orange_terracotta",
             light="minecraft:sea_lantern"),
        dict(id="eternal_flame_altar", title="Eternal Flame Altar", kind="altar", tod=18000,
             floor="minecraft:polished_deepslate", floor2="minecraft:blue_ice", wall="minecraft:basalt",
             trim="minecraft:deepslate_bricks", accent="minecraft:orange_concrete", light="minecraft:shroomlight"),
        # Ch 15 tartaros
        dict(id="councillor_house", title="Councillor's Estate", kind="hall", tod=17000,
             floor="minecraft:dark_oak_planks", floor2="minecraft:polished_diorite", wall="minecraft:stone_bricks",
             trim="minecraft:deepslate_bricks", accent="minecraft:red_terracotta",
             window="minecraft:purple_stained_glass", roof="minecraft:deepslate_tiles", light="minecraft:shroomlight"),
        dict(id="cube_shadow", title="Shadow of the Cube", kind="tower", tod=18000,
             floor="minecraft:polished_blackstone_bricks", floor2="minecraft:obsidian", wall="minecraft:blackstone",
             trim="minecraft:deepslate_tiles", accent="minecraft:magenta_terracotta", light="minecraft:shroomlight"),
        dict(id="first_face_canyon", title="First Face Canyon", kind="mountain", tod=18000,
             floor="minecraft:basalt", floor2="minecraft:polished_deepslate", wall="minecraft:deepslate",
             trim="minecraft:obsidian", accent="minecraft:purple_terracotta", light="minecraft:shroomlight"),
    ],
}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--batch", type=int, choices=sorted(BATCHES.keys()), help="Generate one 3-chapter batch (1-5)")
    ap.add_argument("--all", action="store_true", help="Generate all 42 remaining arenas")
    args = ap.parse_args()
    targets = list(BATCHES.keys()) if args.all else ([args.batch] if args.batch else [])
    if not targets:
        ap.error("Specify --batch N or --all")
    total = 0
    for bnum in targets:
        for cfg in BATCHES[bnum]:
            b, floor_blk = build_template(cfg)
            n = b.save(cfg["id"], cfg["title"], cfg["tod"], PS, BS, MS, floor_blk)
            print(f"[batch {bnum}] {cfg['id']:26s} {W}x{H}x{D}  {n:5d} blocks  ({cfg['kind']})")
            total += 1
    print(f"Generated {total} arenas.")


if __name__ == "__main__":
    main()
