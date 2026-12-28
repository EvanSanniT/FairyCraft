#!/usr/bin/env python3
"""The hall of Pandemonium, for the dungeon of that name: a round castle hall of dark stone with six gates the monsters come
from, a gallery with banners, towers that hang upside down from the vault, and the pit's glow under grates. Original.

    python3 tools/art/pandemonium_arena.py      (from the repository root)
"""
import math
import random

from story_arenas import STRUCT_DIR, ArenaBuilder, write_arena_json

S, H, C, R = 63, 34, 31, 25
M = "minecraft:"
TILES, BRICKS, POL, BLACK, GILD = (M + b for b in ("deepslate_tiles", "deepslate_bricks", "polished_deepslate", "polished_blackstone_bricks", "gilded_blackstone"))


def main():
    r = random.Random(100)
    b = ArenaBuilder.__new__(ArenaBuilder)
    b.sx, b.sy, b.sz, b.blocks = S, H, S, {}
    gates = [i * math.tau / 6 + math.tau / 12 for i in range(6)]
    for x in range(S):
        for z in range(S):
            dx, dz = x - C, z - C
            d, a = math.hypot(dx, dz), math.atan2(dz, dx)
            if d > R + 5: continue
            near = min(abs((a - g + math.pi) % math.tau - math.pi) for g in gates) * d
            # floor: rings and six spokes to the gates, and grates over the glow
            b.set(x, 0, z, M + "blackstone")
            floor = TILES if r.random() < .8 else M + "cracked_deepslate_tiles"
            if abs(d - 8) < .7 or abs(d - 17) < .7: floor = GILD if r.random() < .3 else POL
            elif 9 < d < 10.4: floor = M + "red_nether_bricks"
            elif d < 2.2: floor = M + "crying_obsidian"
            elif near < 1.2 and d > 8: floor = M + "red_nether_bricks"
            b.set(x, 1, z, floor)
            # wall with gates, a gallery above, and the vault
            top = 25 - int((d / R) ** 2 * 6)
            if d > R - .5:
                gate = near < 2.6
                for y in range(2, H - 6):
                    if gate and y < 7 and not (near > 1.6 and y == 6):
                        if d > R + 2.6: b.set(x, y, z, M + "black_concrete")
                        continue
                    if d > R + 2.2 and not gate:
                        if near < 5 and y < 9: b.set(x, y, z, M + "black_concrete")
                        continue
                    kind = BRICKS if (y // 3 + int(a * 9)) % 5 else M + "cracked_deepslate_bricks"
                    if y in (8, 15): kind = POL
                    # long red hangings on the wall between the gates
                    side = abs((a % (math.tau / 6)) - math.tau / 12)
                    if d < R + .7 and 10 < y < 23 and not gate and .19 < side < .3 and (y > 12 or .22 < side < .27): kind = M + ("red_wool" if .21 < side < .28 else "yellow_terracotta")
                    if y in (7,) and gate: kind = M + "chiseled_deepslate"
                    b.set(x, y, z, kind)
            else:
                b.set(x, top + 6, z, BRICKS if r.random() < .8 else TILES)
                b.set(x, top + 7, z, BRICKS)
                if R - 3.2 < d: b.set(x, 9, z, M + "polished_blackstone_slab[type=top,waterlogged=false]") if near > 3 else None
                if R - 3.2 < d < R - 2.1 and near > 3: b.set(x, 10, z, M + "polished_blackstone_brick_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]")
    # pillars between the gates, with banners and soul fire
    for i in range(6):
        g = i * math.tau / 6
        px, pz = C + round(math.cos(g) * 19.5), C + round(math.sin(g) * 19.5)
        for y in range(2, 27):
            w = 1 if 4 <= y <= 21 else 2
            for x in range(-w, w + 1):
                for z in range(-w, w + 1):
                    if w == 2 and abs(x) == 2 and abs(z) == 2: continue
                    b.set(px + x, y, pz + z, BLACK if (y + abs(x)) % 6 else M + "chiseled_polished_blackstone")
        for s in (-1, 1):
            lx, lz = C + round(math.cos(g + s * .16) * 21), C + round(math.sin(g + s * .16) * 21)
            b.set(lx, 2, lz, M + "polished_blackstone_bricks"), b.set(lx, 3, lz, M + "soul_campfire[facing=north,lit=true,signal_fire=false,waterlogged=false]")
    # chandeliers of chains, and towers that hang from the vault
    for g, rad, long in [(0, 0, 10)] + [(i * math.tau / 5 + .3, 11, 6 + i % 3 * 2) for i in range(5)]:
        tx, tz = C + round(math.cos(g) * rad), C + round(math.sin(g) * rad)
        roof = 31 - int((rad / R) ** 2 * 6)
        w = 3 if rad == 0 else 2
        for k in range(long):
            y, rr = roof - k, w if k < long - 3 else w - (k - (long - 4)) + (1 if k == long - 3 else 0)
            for x in range(-w - 1, w + 2):
                for z in range(-w - 1, w + 2):
                    if math.hypot(x, z) <= max(0, rr) + .3:
                        b.set(tx + x, y, tz + z, M + "crimson_hyphae" if k >= long - 3 else M + "shroomlight" if (x, z) in ((rr, 0), (-rr, 0), (0, rr), (0, -rr)) and k % 3 == 1 else BRICKS)
        b.set(tx, roof - long, tz, M + "chain[axis=y,waterlogged=false]"), b.set(tx, roof - long - 1, tz, M + "soul_lantern[hanging=true,waterlogged=false]")
    # light nobody sees, so nothing hides in the dark
    for x in range(C - 21, C + 22, 7):
        for z in range(C - 21, C + 22, 7):
            for y in (4, 12):
                if b.get(x, y, z) is None and math.hypot(x - C, z - C) < R - 1: b.set(x, y, z, M + "light[level=13,waterlogged=false]")
    n = b.save(STRUCT_DIR / "pandemonium.nbt")
    spawns = [(C + round(math.cos(g) * d - math.sin(g) * s), 2, C + round(math.sin(g) * d + math.cos(g) * s)) for d in (R, R - 2) for g in gates for s in (0, 1)]
    write_arena_json("pandemonium", "Pandemonium", (C, 2, C - 4), (C, 2, C + 14), spawns, 18000, 1)
    print(n, "blocks;", all(b.get(*p) is None and b.get(p[0], 3, p[2]) is None and b.get(p[0], 1, p[2]) for p in spawns + [(C, 2, C - 4), (C, 2, C + 14)]))


if __name__ == "__main__":
    main()
