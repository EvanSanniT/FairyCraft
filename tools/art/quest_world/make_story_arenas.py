#!/usr/bin/env python3
"""Cuts the story's private arenas out of the quest landmarks, so a boss fight happens in a copy of the very place its portal
stands at: data/arcaneguilds/quest_arenas/*.json + structure/story/*.nbt. The other arenas come from tools/art/story_arenas.py
(the ape's cave, the moon temple, the games' arena, the station) and story_arenas_all.py. Run from the repository root:

    python3 tools/art/quest_world/make_story_arenas.py [arena ...]
    python3 tools/art/quest_world/make_story_arenas.py --map <world folder>       those of the towns too, from the map fiore-hub-v15 (read_map.py)
"""
import gzip
import json
import multiprocessing
import random
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).parent))
import kit  # noqa: E402
import make_sites  # noqa: E402

DATA = Path(__file__).resolve().parents[3] / "common/src/main/resources/data/arcaneguilds"
SIZE, UNDER, OVER = 96, 7, 56                                                                   # StoryBattleRules.MAX_WIDTH / MAX_HEIGHT
CUTS = {
    "hakobe": "hakobe_trail hakobe_ridge", "daybreak": "daybreak_hall daybreak_courtyard", "oshibana_station": "oshibana_station",
    "clover_valley": "clover_valley", "galuna_village": "galuna_village", "phantom_lord": "phantom_summit phantom_approach phantom_hall_interior",
    "spirit_grave": "spirit_grave_hill", "akane_resort": "akane_resort_pier", "eclipse_gate": "eclipse_gate_plaza", "worth_woodsea": "worth_woodsea",
    "tower_of_heaven": "heaven_tower_cells heaven_card_room heaven_stairwell heaven_keep_landing heaven_tower_summit",
    "nirvana": "nirvana_ruins nirvana_core", "windmill_hall": "magnolia_windmill_hall", "twilight_ogre": "twilight_ogre_hall",
    "sun_village": "sun_village_hall sun_village_square eternal_flame_altar", "councillor_house": "councillor_house",
    "face_canyon": "first_face_canyon", "cube_shadow": "cube_shadow", "east_bridge": "magnolia_east_bridge"}
#: From the hub's own map: Magnolia, Crocus and Tenrou Island. x, y, z: where the fight is (fiore_v15.json has the places).
TOWNS = "magnolia_guild_hall kardia_cathedral magnolia_square magnolia_central_avenue crocus_capital tenrou_beach tenrou_great_tree".split()
#: From the other worlds' builds, and the woods of Edolas: the Worth Woodsea in that world's colours.
WORLDS = "edolas_royal_city edolas_forest_hideout spirit_king_hall".split()
EDOLAS = {"oak_leaves": "azalea_leaves", "dark_oak_leaves": "flowering_azalea_leaves", "spruce_leaves": "cherry_leaves", "jungle_leaves": "azalea_leaves", "birch_leaves": "cherry_leaves",
          "grass_block": "moss_block", "short_grass": "fern", "oak_log": "mangrove_log", "dark_oak_log": "mangrove_log", "oak_wood": "mangrove_wood", "dark_oak_wood": "mangrove_wood"}
#: Nothing to bump into, and nothing to stand on.
SOFT = """air water carpet short_grass tall_grass fern poppy dandelion tulip torch button rail vine petals banner sign bluet daisy orchid allium lily roots
fungus candle pressure seagrass kelp sapling bush cornflower snow lantern chain mushroom sugar_cane moss_carpet lever tripwire light barrier""".split()
FIRM = "snow_block grass_block mushroom_block mushroom_stem sea_lantern moss_block jack_o_lantern cherry_leaves".split()
#: Hides what is behind it, so what is walled in by it on every side is never seen and isn't placed.
SEE_THROUGH = "glass leaves slab stairs fence wall pane door bars chain lantern lightning anvil ladder scaffold campfire bell rod head azalea bamboo cactus ice".split()


def kinds(pal):
    bare = [p.split("[")[0].split(":")[-1] for p in pal]
    solid = np.array([bool(b) and (b in FIRM or b.endswith("leaves") or not any(b == s or b.endswith("_" + s) or (s in ("tulip", "banner", "sign", "torch", "carpet", "candle", "rail", "button", "roots", "vine", "petals") and s in b) for s in SOFT)) for b in bare])
    full = np.array([bool(b) and s and not (any(k in b for k in SEE_THROUGH) and b not in ("packed_ice", "blue_ice", "snow_block", "sea_lantern", "jack_o_lantern")) for b, s in zip(bare, solid)])
    return bare, solid, full


def spots(ok, py, half, rng, tall):
    """Where the player and the boss start: on the same open ground, well apart and near the middle, with room around the boss."""
    from collections import deque
    start = next(((dx, y, dz) for r in range(9) for dy in (0, 1, -1, 2, -2) for dx in range(-r, r + 1) for dz in range(-r, r + 1) for y in [py + dy] if max(abs(dx), abs(dz)) == r and ok(dx, y, dz, 3)))
    seen, todo = {(start[0], start[2]): start[1]}, deque([start])
    while todo:
        x, y, z = todo.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            n = (x + dx, z + dz)
            if n in seen or max(abs(n[0]), abs(n[1])) > 22: continue
            for Y in (y, y + 1, y - 1):
                if ok(n[0], Y, n[1], 3):
                    seen[n] = Y
                    todo.append((n[0], Y, n[1]))
                    break

    def room(x, z, r, h):
        y = seen[x, z]
        return all((x + i, z + j) in seen and abs(seen[x + i, z + j] - y) <= 1 and ok(x + i, seen[x + i, z + j], z + j, h) for i in range(-r, r + 1) for j in range(-r, r + 1))

    cells = sorted(seen)
    for r, h in ((3, 9), (2, 8), (2, 6), (2, 5), (1, 5), (1, 4)):
        boss = [c for c in cells if room(*c, r, h)]
        if len(boss) >= 30: break
    mine = [c for c in cells if room(*c, 1, 3)]
    best = None
    for _ in range(12000):
        a, b = rng.choice(mine), rng.choice(boss)
        far = ((a[0] - b[0]) ** 2 + (a[1] - b[1]) ** 2) ** .5
        steps = [(round(a[0] + (b[0] - a[0]) * i / 12), round(a[1] + (b[1] - a[1]) * i / 12)) for i in range(13)]
        blocked = sum(s not in seen for s in steps)
        score = -abs(far - 24) - .45 * (abs(a[0] + b[0]) + abs(a[1] + b[1])) - abs(seen[a] - seen[b]) - 5 * blocked
        if best is None or score > best[0]: best = (score, a, b)
    _, a, b = best
    near = sorted((c for c in mine if 4 <= ((c[0] - b[0]) ** 2 + (c[1] - b[1]) ** 2) ** .5 <= 12 and ((c[0] - a[0]) ** 2 + (c[1] - a[1]) ** 2) ** .5 > 9), key=lambda c: rng.random()) or [b]
    help_ = []
    for apart in (5, 3, 1):
        for c in near:
            if len(help_) < 6 and all(max(abs(c[0] - o[0]), abs(c[1] - o[1])) >= apart for o in help_): help_.append(c)
    at = lambda c: (c[0], seen[c], c[1])
    return at(a), at(b), [at(c) for c in help_], len(seen), h


class Volume:
    """A piece of world: numbers a[y, z, x] into pal (0 and 1: nothing), its corner in the world, and where the fight is."""

    def __init__(self, a, pal, corner, at, land=None, sea=None):
        self.a, self.pal, self.corner, self.at = a, pal, corner, at
        self.land, self.sea = land, sea     # how high the plain ground, or the sea, lies round it (None: neither). It isn't in the numbers: 0 is "as the world has it".


def landmark(site, arena):
    kit.LAND = site in make_sites.WILD_LAND
    s = make_sites.SITES[site]()
    return Volume(s.a, s.pal, (-s.hx, s.y0, -s.hz), s.places[arena][:3], 0 if kit.LAND else None, None if kit.LAND else 0)


def town(world, arena):
    """96 blocks and more of the saved map round the place."""
    import struct
    import zlib

    from read_map import nbt, unpack
    px, py, pz, _ = json.loads((DATA / "quest_world/fiore_v15.json").read_text())["places"][arena]
    cx, cz, y0 = (px - 64) >> 4, (pz - 64) >> 4, (py - 16) >> 4
    a, pal, ids = np.zeros((96, 144, 144), np.uint16), ["", "minecraft:air"], {"minecraft:air": 1, "minecraft:cave_air": 1, "minecraft:void_air": 1}
    for x in range(cx, cx + 9):
        for z in range(cz, cz + 9):
            h = Path(f"{world}/region/r.{x >> 5}.{z >> 5}.mca").read_bytes()
            i = (z & 31) * 32 + (x & 31)
            at = int.from_bytes(h[i * 4:i * 4 + 3], "big") * 4096
            if not at: continue
            for sec in nbt(zlib.decompress(h[at + 5:at + 4 + struct.unpack_from(">i", h, at)[0]]))["sections"]:
                if not y0 <= sec["Y"] < y0 + 6 or "block_states" not in sec: continue
                here = []
                for p in sec["block_states"]["palette"]:
                    name = p["Name"] + ("[" + ",".join(f"{k}={v}" for k, v in p["Properties"].items()) + "]" if p.get("Properties") else "")
                    if name not in ids:
                        ids[name] = len(pal)
                        pal.append(name)
                    here.append(ids[name])
                n = np.array(here)[unpack(sec["block_states"]["data"], max(4, (len(here) - 1).bit_length()))] if len(here) > 1 else np.full(4096, here[0])
                a[(sec["Y"] - y0) * 16:(sec["Y"] - y0) * 16 + 16, (z - cz) * 16:(z - cz) * 16 + 16, (x - cx) * 16:(x - cx) * 16 + 16] = n.reshape(16, 16, 16)
    return Volume(a, pal, (cx * 16, y0 * 16, cz * 16), (px, py, pz), None, 62)


def elsewhere(arena):
    if arena == "edolas_forest_hideout":
        v = landmark("worth_woodsea", "worth_woodsea")
        for i, p in enumerate(v.pal):
            name, bracket, rest = p.removeprefix("minecraft:").partition("[")
            if name in EDOLAS: v.pal[i] = "minecraft:" + EDOLAS[name] + (bracket + rest if name.endswith(("log", "wood", "leaves")) else "")
        v.at = (v.at[0] - 34, v.at[1], v.at[2] - 6)
        return v
    pal, ids = ["", "minecraft:air"], {"minecraft:air": 1}

    def of(name):
        if name not in ids:
            ids[name] = len(pal)
            pal.append(name)
        return ids[name]

    if arena == "edolas_royal_city":
        city = json.loads((DATA / "edolas/royal_city.json").read_text())
        a = np.zeros((city["depth"] + city["height"] + 32, city["size"], city["size"]), np.uint16)
        n, mid = city["size"], city["size"] // 2                                                # the streets, as RoyalCityRules.ground lays them
        z, x = np.mgrid[:n, :n]
        dx, dz = x - mid, z - mid
        a[11] = of("minecraft:smooth_stone")
        a[11][(abs(dx + .5) <= 4) | (abs(dz + .5) <= 4)] = of("minecraft:polished_andesite")
        a[11][((dx == 0) | (dx == -1) | (dz == 0) | (dz == -1))] = of("minecraft:sea_lantern")
        a[11][dx * dx + dz * dz <= 18 * 18] = of("minecraft:calcite")
        for x0, y0, z0, x1, y1, z1, block, mode in city["boxes"]:
            box = a[max(0, y0 + 12):y1 + 13, max(0, z0):z1 + 1, max(0, x0):x1 + 1]
            if mode in ("fill", "air"):
                box[:] = 1 if mode == "air" else of(block)
                continue
            if mode == "shell":
                box[:] = 1
                box[[0, -1]] = of(block)
            box[:, [0, -1]] = of(block)
            box[:, :, [0, -1]] = of(block)
        return Volume(a, pal, (0, -12, 0), tuple(city["spots"]["palace_forecourt"]))
    from read_map import nbt
    t = nbt(gzip.decompress((DATA / "structure/spirit/kings_hall.nbt").read_bytes()))
    names = [of(p["Name"] + ("[" + ",".join(f"{k}={v}" for k, v in p["Properties"].items()) + "]" if p.get("Properties") else "")) for p in t["palette"]]
    w, h, d = t["size"]
    a = np.zeros((h, d, w), np.uint16)
    for b in t["blocks"]: a[b["pos"][1], b["pos"][2], b["pos"][0]] = names[b["state"]]
    hall = json.loads((DATA / "spirit/layout.json").read_text())["builds"]["kings_hall"]
    return Volume(a, pal, tuple(hall["origin"]), tuple(hall["spots"]["altar"][:3]))


def cut(source, arena):
    v = elsewhere(arena) if source == "worlds" else town(source[4:], arena) if source.startswith("map:") else landmark(source, arena)
    (px, py, pz), (cx, cy, cz) = v.at, v.corner
    v.pal = ["minecraft:gold_block" if b.startswith("arcaneguilds:parkour") else b for b in v.pal]   # no races in the middle of a fight
    bare, solid, full = kinds(v.pal)
    S, sea = solid[v.a], np.array([b == "water" for b in bare])[v.a]

    def ok(dx, y, dz, h):
        i, j, l = y - cy, pz + dz - cz, px + dx - cx
        return 0 < i < v.a.shape[0] - h and 0 <= j < v.a.shape[1] and 0 <= l < v.a.shape[2] and S[i - 1, j, l] and not S[i:i + h, j, l].any() and not sea[i, j, l]

    me, boss, others, open_cells, tall = spots(ok, py, 22, random.Random(arena), 8)
    # The window: 96 x 96 round the fight, slid inwards where the landmark ends.
    slide = lambda c, low, size: max(low, min(c - SIZE // 2, low + size - SIZE))
    x0, z0, y0 = slide(px, cx, v.a.shape[2]), slide(pz, cz, v.a.shape[1]), py - UNDER
    level = v.land if v.land is not None else v.sea
    if level is not None and level - 3 < y0 <= level + 20: y0 = level - 3                       # low enough to see the ground or the sea below
    y0 = max(y0, cy) if level is None else y0
    a = v.a[max(0, y0 - cy):y0 - cy + UNDER + OVER, z0 - cz:z0 - cz + SIZE, x0 - cx:x0 - cx + SIZE].astype(np.uint16)
    if y0 < cy: a = np.pad(a, ((cy - y0, 0), (0, 0), (0, 0)))
    pal = list(v.pal)
    if v.land is not None and y0 <= v.land:                                                     # the plain round a landmark is of what its own edge is of
        top = v.a[v.land - cy]
        count = np.bincount(top[~S[v.land - cy + 1]].astype(int), minlength=len(pal))
        plain = max((i for i, b in enumerate(bare) if b in ("grass_block", "moss_block", "snow_block", "sand", "red_sand", "podzol", "coarse_dirt")), key=lambda i: count[i])
        low = a[:v.land - y0 + 1]
        low[low == 0] = plain
    elif v.sea == 0 and y0 <= 0:
        if "minecraft:water" not in pal: pal.append("minecraft:water")
        low = a[:1 - y0]
        low[low == 0] = pal.index("minecraft:water")
        bare = [b.split("[")[0].split(":")[-1] for b in pal]
        full = np.array([*full, False][: len(pal)])
    barrier = len(pal)
    pal += ["minecraft:barrier", "minecraft:sandstone"]
    loose = np.array([b in ("sand", "red_sand", "gravel", "suspicious_sand", "suspicious_gravel") or b.endswith("concrete_powder") for b in bare] + [False, False])
    a[a == 1] = 0
    water = np.array([b == "water" for b in bare] + [False, False])
    wet = water[a]
    a[0][wet[0]] = barrier + 1                                                                  # the sea gets a floor and unseen sides, so it can't pour out
    for face in (np.s_[:, 0, :], np.s_[:, -1, :], np.s_[:, :, 0], np.s_[:, :, -1]):
        f = a[face]
        f[water[f]] = barrier
        side = f[: py - y0 + 26]
        side[(side == 0)] = barrier                                                             # and nobody walks off the edge
    opaque = np.append(full, [False, True])[a]
    hide = opaque.copy()
    for axis in range(3):
        for step in (1, -1):
            n = np.roll(opaque, step, axis)
            edge = [slice(None)] * 3
            edge[axis] = 0 if step == 1 else -1
            n[tuple(edge)] = True
            hide &= n
    hide[:-1] &= ~loose[a[1:]]                                                                  # there is nothing below an arena: what falls needs something to lie on
    a[hide] = 0
    a[0][loose[a[0]]] = barrier + 1
    a[:-1][loose[a[1:]] & (a[:-1] == 0)] = barrier + 1
    ys, zs, xs = np.nonzero(a)
    used = sorted(set(a[ys, zs, xs].tolist()))
    where = {v: i + 1 for i, v in enumerate(used)}

    def state(p):
        name, _, props = p.partition("[")
        return {"Name": name, **({"Properties": dict(kv.split("=") for kv in props.rstrip("]").split(","))} if props else {})}

    blocks = [{"pos": [int(x), int(y), int(z)], "state": where[int(a[y, z, x])]} for y, z, x in zip(ys, zs, xs)]
    root = {"size": [a.shape[2], a.shape[0], a.shape[1]], "entities": [], "palette": [{"Name": "minecraft:air"}] + [state(pal[v]) for v in used], "blocks": blocks, "DataVersion": 3955}
    (DATA / f"structure/story/{arena}.nbt").write_bytes(gzip.compress(b"\x0a\0\0" + kit.nbt(root)[1], mtime=0))
    local = lambda p: [px + p[0] - x0, p[1] - y0, pz + p[2] - z0]
    old = json.loads((DATA / f"quest_arenas/{arena}.json").read_text())
    old.update(version=5, player_spawn=local(me), boss_spawn=local(boss), minion_spawns=[local(o) for o in others])
    (DATA / f"quest_arenas/{arena}.json").write_text(json.dumps(old, indent=2) + "\n")
    return f"{arena:24s} {root['size']} {len(blocks):6d} blocks, open {open_cells}, me {local(me)} boss {local(boss)} ({tall} tall), {len(others)} helpers"


def main():
    args = sys.argv[1:]
    world = args.pop(args.index("--map") + 1) if "--map" in args else None
    want = {a for a in args if a != "--map"}
    jobs = [(s, a) for s, names in CUTS.items() for a in names.split()] + [("worlds", a) for a in WORLDS] + [(f"map:{world}", a) for a in TOWNS if world]
    with multiprocessing.Pool() as pool:
        for line in pool.starmap(cut, [j for j in jobs if not want or j[1] in want], 1): print(line)


if __name__ == "__main__": main()
