#!/usr/bin/env python3
"""The hidden vault a mended map opens: a round treasury with heaps of gold, five chests on daises, a great round door behind the
mages and a dome with stars of gold. Original.

    python3 tools/art/vault_arena.py      (from the repository root)
"""
import math
import random

from story_arenas import STRUCT_DIR, ArenaBuilder, write_arena_json

S, H, C, R = 49, 26, 24, 19
M = "minecraft:"


def main():
    r = random.Random(5)
    b = ArenaBuilder(S, H, S)
    chests = [(C + round(math.sin(a) * 14), C - round(math.cos(a) * 14), a) for a in (-2 * math.tau / 7, -math.tau / 7, 0, math.tau / 7, 2 * math.tau / 7)]
    door = (C, C + R)
    for x in range(S):
        for z in range(S):
            dx, dz = x - C, z - C
            d, a = math.hypot(dx, dz), math.atan2(dx, -dz)
            if d > R + 4: continue
            b.set(x, 0, z, M + "deepslate_tiles")
            floor = M + ("polished_deepslate" if (x + z) % 2 else "deepslate_tiles")
            if abs(d - 6) < .6 or abs(d - 17) < .6: floor = M + "gold_block"
            elif d < 5.4: floor = M + ("yellow_glazed_terracotta[facing=north]" if d < 1.2 else "polished_blackstone" if r.random() < .8 else "gilded_blackstone")
            elif d > 17.6: floor = M + "polished_blackstone_bricks"
            b.set(x, 1, z, floor)
            roof = 13 + round(8 * math.sqrt(max(0, 1 - (d / (R + 1)) ** 2)))
            if d > R - .5:
                for y in range(2, H - 1):
                    kind = M + ("polished_blackstone_bricks" if r.random() < .85 else "cracked_polished_blackstone_bricks")
                    if y in (2, 8, 14): kind = M + "gold_block" if y == 8 else M + "chiseled_polished_blackstone"
                    rib = abs(((a + math.tau / 24) % (math.tau / 12)) - math.tau / 24) * d
                    if rib < .9 and y < 15: kind = M + "gilded_blackstone" if y % 4 == 1 else M + "polished_basalt[axis=y]"
                    elif d < R + .5 and rib > 2.6 and 4 <= y <= 6: kind = M + ("raw_gold_block" if r.random() < .35 else "amethyst_block" if r.random() < .3 else "deepslate_tiles")
                    b.set(x, y, z, kind)
            else:
                star = (x * 7 + z * 13) % 11 == 0 and d < R - 2
                b.set(x, roof, z, M + ("gold_block" if star else "blue_concrete" if d < R - 1 else "polished_blackstone"))
                b.set(x, roof + 1, z, M + "deepslate_tiles")
                if star and (x + z) % 3 == 0: b.set(x, roof, z, M + "glowstone")
    # the way in: a great round door of iron and gold, shut behind them
    for x in range(C - 5, C + 6):
        for y in range(2, 13):
            d = math.hypot(x - C, y - 7)
            for z in range(C + R - 2, C + R + 1):
                if d < 5.4: b.set(x, y, z, M + ("gold_block" if 4.4 < d or d < 1.2 or x == C or y == 7 else "iron_block"))
    for x, y in ((C - 3, 7), (C + 3, 7), (C, 4), (C, 10)): b.set(x, y, C + R - 3, M + "gold_block")
    b.set(C, 7, C + R - 3, M + "netherite_block")
    # heaps of gold against the wall, lower towards the middle, never near a chest
    for _ in range(16):
        a, far = r.random() * math.tau, r.uniform(15.6, 18)
        hx, hz, high = C + math.sin(a) * far, C - math.cos(a) * far, r.choice((2, 3, 3, 4))
        if abs(math.remainder(a - math.pi, math.tau)) < .5 or any(math.hypot(hx - x, hz - z) < 4.5 for x, z, _ in chests): continue
        for x in range(int(hx) - 4, int(hx) + 5):
            for z in range(int(hz) - 4, int(hz) + 5):
                if math.hypot(x - C, z - C) > R - .6: continue
                top = round(high - math.hypot(x - hx, z - hz) * 1.05 + r.random() * .5)
                for y in range(top):
                    b.set(x, 2 + y, z, M + ("gold_block" if r.random() < .6 else "raw_gold_block" if r.random() < .8 else "emerald_block" if r.random() < .5 else "diamond_block"))
                if top == 0 and r.random() < .5: b.set(x, 2, z, M + "yellow_carpet")
    # each chest on two steps, with lanterns
    for x, z, a in chests:
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                far = max(abs(dx), abs(dz))
                if abs(dx) + abs(dz) < 4: b.set(x + dx, 2, z + dz, M + ("polished_blackstone_brick_slab[type=bottom,waterlogged=false]" if far == 2 else "polished_blackstone"))
        b.set(x, 2, z, M + "gold_block")
        turn = math.degrees(math.atan2(C - x, C - z)) % 360
        facing = ("south", "east", "north", "west")[round(turn / 90) % 4]
        b.set(x, 3, z, M + f"chest[facing={facing},type=single,waterlogged=false]")
        for s in (-1, 1):
            lx, lz = x + round(math.cos(a) * 3 * s + math.sin(a) * 1.2), z + round(math.sin(a) * 3 * s - math.cos(a) * 1.2)
            if math.hypot(lx - C, lz - C) < R - .6: b.set(lx, 2, lz, M + "polished_blackstone_bricks"), b.set(lx, 3, lz, M + "polished_blackstone_brick_wall[east=none,north=none,south=none,up=true,waterlogged=false,west=none]"), b.set(lx, 4, lz, M + "lantern[hanging=false,waterlogged=false]")
    # a chandelier of coins, and light nobody sees
    for y in range(17, 21): b.set(C, y, C, M + "chain[axis=y,waterlogged=false]")
    for x in range(-2, 3):
        for z in range(-2, 3):
            if abs(x) + abs(z) in (1, 2): b.set(C + x, 16, C + z, M + ("glowstone" if abs(x) + abs(z) == 2 else "gold_block"))
    for x in range(C - 15, C + 16, 6):
        for z in range(C - 15, C + 16, 6):
            for y in (5, 11):
                if b.get(x, y, z) is None and math.hypot(x - C, z - C) < R - 1: b.set(x, y, z, M + "light[level=13,waterlogged=false]")
    n = b.save(STRUCT_DIR / "hidden_vault.nbt")
    guards = [(C + round(math.sin(i * math.tau / 8 + .4) * 8), 2, C + round(math.cos(i * math.tau / 8 + .4) * 8)) for i in range(8)]
    start, boss = (C, 2, C + 11), (C, 2, C - 6)
    write_arena_json("hidden_vault", "Hidden Vault", start, boss, guards + [(x, 3, z) for x, z, _ in chests], 18000, 1)
    print(n, "blocks;", all(b.get(*p) is None and b.get(p[0], 3, p[2]) is None and b.get(p[0], 1, p[2]) for p in guards + [start, boss]), [b.get(x, 3, z) for x, z, _ in chests])


if __name__ == "__main__":
    main()
