#!/usr/bin/env python3
"""The Sky Labyrinth, for the dungeon of that name: nine islands of white stone in the open sky, with stairs and arches between
them that lead nowhere or hang upside down. The middle island is the hall of doors; every room has its own island. Original.
The places the game uses (SkyLabyrinthRules.Spot) follow the constants here.

    python3 tools/art/sky_labyrinth_arena.py      (from the repository root)
"""
import math
import random

from story_arenas import STRUCT_DIR, ArenaBuilder, write_arena_json

S, H, F = 96, 64, 20            # F: the floors' height, feet stand on F + 1
M = "minecraft:"
Q, SM, PIL, CAL, DIO, GOLD, BLUE = (M + b for b in ("quartz_bricks", "smooth_quartz", "quartz_pillar[axis=y]", "calcite", "polished_diorite", "gold_block", "lapis_block"))
SLAB = M + "smooth_quartz_slab[type=bottom,waterlogged=false]"
r = random.Random(8)
b = ArenaBuilder.__new__(ArenaBuilder)
b.sx, b.sy, b.sz, b.blocks = S, H, S, {}


def island(cx, cz, rad, floor, y=F, square=False):
    """A floor with a rim, and its rock hanging below."""
    for x in range(-rad, rad + 1):
        for z in range(-rad, rad + 1):
            d = max(abs(x), abs(z)) if square else math.hypot(x, z)
            if d > rad + .3: continue
            deep = int((1 - (d / (rad + 1)) ** 1.5) * rad * .8 + r.random() * 2.4)
            for k in range(1, deep + 1): b.set(cx + x, y - k, cz + z, CAL if r.random() < .6 else M + ("diorite" if k < 5 else "tuff"))
            b.set(cx + x, y, cz + z, floor(x, z, d) if d < rad - .7 else DIO)


def rail(cx, cz, rad, high=2, gap=lambda x, z: False):
    """A low wall, so nobody is knocked off an island."""
    for x in range(-rad - 1, rad + 2):
        for z in range(-rad - 1, rad + 2):
            if rad - .7 < math.hypot(x, z) <= rad + .3 and not gap(x, z):
                for k in range(1, high + 1): b.set(cx + x, F + k, cz + z, Q)
                b.set(cx + x, F + high + 1, cz + z, SLAB)


def pillar(x, z, high, y=F, broken=False, top=True):
    for k in range(1, high + 1): b.set(x, y + k, z, PIL)
    if broken: b.set(x, y + high + 1, z, SLAB)
    elif top:
        for i in range(-1, 2):
            for j in range(-1, 2): b.set(x + i, y + high + 1, z + j, SM)


def lamp(x, y, z, kind="light[level=15,waterlogged=false]"):
    if b.get(x, y, z) is None: b.set(x, y, z, M + kind)


def rings(*at, tint=GOLD, base=SM):
    def floor(x, z, d):
        if any(abs(d - k) < .55 for k in at): return tint
        return base if (x + z) % 2 else Q
    return floor


def hall(cx, cz):
    """Three doors ahead, the way home behind."""
    def floor(x, z, d):
        a = math.atan2(z, x)
        star = 4 + 4.5 * abs(math.cos(a * 4)) ** 3
        return BLUE if abs(d - star) < .8 else GOLD if d < 1.2 else SM if d < star else Q
    island(cx, cz, 14, floor)
    rail(cx, cz, 14)
    for dx, dz, wide in ((-8, -9, 1), (0, -11, 1), (8, -9, 1), (0, 11, 1)):
        side = 1 if dz < 0 else -1
        for x in range(-2, 3):
            for y in range(1, 7):
                edge = abs(x) == 2 or y == 6
                b.set(cx + dx + x, F + y, cz + dz, (GOLD if y == 6 and x == 0 else Q) if edge else M + "light_blue_concrete" if y < 6 else Q)
                if edge: b.set(cx + dx + x, F + y, cz + dz + side, PIL if abs(x) == 2 and y < 6 else SM)
                b.set(cx + dx + x, F + y, cz + dz - side, Q)
        for y in range(1, 6):
            for x in range(-1, 2): b.clear(cx + dx + x, F + y, cz + dz + side)
    for a in range(8):
        t = math.tau * (a + .5) / 8
        pillar(cx + round(math.cos(t) * 12), cz + round(math.sin(t) * 12), 8 if a % 2 else 10)


def guards(cx, cz):
    island(cx, cz, 14, rings(5, 10, tint=M + "light_blue_terracotta"))
    rail(cx, cz, 14)
    for a in range(6):
        t = math.tau * a / 6
        pillar(cx + round(math.cos(t) * 9), cz + round(math.sin(t) * 9), 3 + a * 5 % 6, broken=a % 2 == 0)


def beast(cx, cz):
    island(cx, cz, 14, lambda x, z, d: M + ("smooth_sandstone" if d > 11 else "smooth_red_sandstone" if r.random() < .75 else "smooth_sandstone"))
    rail(cx, cz, 14, 4)
    for a in range(12):
        t = math.tau * a / 12
        pillar(cx + round(math.cos(t) * 14), cz + round(math.sin(t) * 14), 9)


def race(cx, cz):
    """Seventeen stones from the start to the flag, round the outside and up over the middle."""
    course = [(-12, 0, 12), (-12, 0, 8), (-12, 1, 4), (-11, 2, 0), (-12, 2, -4), (-11, 3, -8), (-8, 3, -11), (-4, 4, -12), (0, 4, -11), (4, 5, -12), (8, 5, -10),
              (11, 6, -7), (12, 6, -3), (11, 7, 1), (8, 7, 4), (4, 8, 5), (0, 8, 4)]
    for i, (x, y, z) in enumerate(course):
        w = 2 if i == 0 else 1
        last = i == len(course) - 1
        for dx in range(-w, w + 1):
            for dz in range(-w, w + 1):
                if not last and i and abs(dx) + abs(dz) == 2 and i % 3 == 0: continue
                b.set(cx + x + dx, F + y, cz + z + dz, GOLD if last or i == 0 and max(abs(dx), abs(dz)) == 2 else SM if i % 2 else Q)
                if dx == 0 == dz:
                    for k in range(1, 3 + i % 3): b.set(cx + x, F + y - k, cz + z, CAL)
    fx, fy, fz = course[-1]
    for k in range(1, 6): b.set(cx + fx, F + fy + k, cz + fz - 1, M + "quartz_pillar[axis=y]")
    for k in range(3):
        for j in range(2): b.set(cx + fx + 1 + k, F + fy + 5 - j, cz + fz - 1, M + ("blue_wool" if (k + j) % 2 else "white_wool"))
    lamp(cx + fx, F + fy + 3, cz + fz)


def runes(cx, cz):
    island(cx, cz, 13, rings(12))
    rail(cx, cz, 13)
    for i in range(3):
        for j in range(3):
            x, z = cx + (i - 1) * 6, cz + (j - 1) * 6
            for dx in range(-1, 2):
                for dz in range(-1, 2): b.set(x + dx, F, z + dz, M + "chiseled_quartz_block" if dx == 0 == dz else M + "gray_concrete")
    for a in range(4):
        t = math.tau * (a + .5) / 4
        pillar(cx + round(math.cos(t) * 11), cz + round(math.sin(t) * 11), 7)


def falling(cx, cz):
    """A sheet of blocks high up; the game takes it away piece by piece."""
    for x in range(-9, 10):
        for z in range(-9, 10): b.set(cx + x, F + 10, cz + z, M + ("light_blue_concrete" if (x // 3 + z // 3) % 2 else "white_concrete"))
    for sx in (-1, 1):
        for sz in (-1, 1):
            pillar(cx + sx * 12, cz + sz * 12, 18, y=F - 2)
            for k in range(1, 5): b.set(cx + sx * 12, F - 2 - k, cz + sz * 12, CAL)
    island(cx, cz, 6, rings(4), y=F - 4)


def climb(cx, cz):
    """A tower of ledges, four high each: only for those who weigh little."""
    island(cx, cz, 11, rings(3, 8, tint=M + "light_blue_glazed_terracotta[facing=north]"))
    for y in range(1, 34):
        for x in range(-2, 3):
            for z in range(-2, 3):
                if abs(x) + abs(z) < 4: b.set(cx + x, F + y, cz + z, (GOLD if y % 8 == 0 else Q) if abs(x) == 2 or abs(z) == 2 else CAL)
    for i in range(8):
        t = math.tau * i / 5
        x, z, y = round(math.cos(t) * 6), round(math.sin(t) * 6), 4 + 4 * i
        for dx in range(-1, 2):
            for dz in range(-1, 2): b.set(cx + x + dx, F + y, cz + z + dz, SM if (dx + dz) % 2 else DIO)
        b.set(cx + x, F + y - 1, cz + z, CAL)
    for x in range(-4, 5):
        for z in range(-4, 5):
            if math.hypot(x, z) < 4.6: b.set(cx + x, F + 34, cz + z, GOLD if math.hypot(x, z) > 3.6 else SM)
    b.set(cx, F + 35, cz, M + "sea_lantern")


def secret(cx, cz):
    island(cx, cz, 10, lambda x, z, d: M + ("moss_block" if r.random() < .7 else "grass_block[snowy=false]"))
    for x in range(-9, 10):
        for z in range(-9, 10):
            d = math.hypot(x, z)
            if 3 < d < 9 and r.random() < .28:
                b.set(cx + x, F + 1, cz + z, M + r.choice(["azure_bluet", "oxeye_daisy", "cornflower", "short_grass", "allium"]))
                b.set(cx + x, F, cz + z, M + "grass_block[snowy=false]")
    for y in range(1, 7): b.set(cx - 5, F + y, cz - 4, M + "cherry_log[axis=y]")
    for x in range(-4, 5):
        for y in range(-1, 4):
            for z in range(-4, 5):
                if math.sqrt(x * x + (y * 1.5) ** 2 + z * z) < 4.1 + r.random() * .5 and b.get(cx - 5 + x, F + 6 + y, cz - 4 + z) is None:
                    b.set(cx - 5 + x, F + 6 + y, cz - 4 + z, M + "cherry_leaves[distance=1,persistent=true,waterlogged=false]")
    for x, z, k in ((0, 0, 2), (1, 0, 1), (0, 1, 1), (-1, 0, 1), (0, -1, 1), (1, 1, 1)):
        for y in range(1, k + 1): b.set(cx + x, F + y, cz + z, GOLD)


def keeper(cx, cz):
    """The face of a great clock."""
    def floor(x, z, d):
        a = math.atan2(z, x) % (math.tau / 12)
        if 10 < d < 12.6 and min(a, math.tau / 12 - a) * d < .8: return GOLD
        if abs(d - 13) < .6 or abs(d - 9.5) < .5: return BLUE
        if (x == 0 and -8 < z <= 0) or (z == 0 and 0 <= x < 6): return M + "black_concrete"
        return SM if d < 9.5 else Q
    island(cx, cz, 15, floor)
    rail(cx, cz, 15, 3)
    for a in range(12):
        t = math.tau * a / 12
        pillar(cx + round(math.cos(t) * 15), cz + round(math.sin(t) * 15), 12, top=a % 3 == 0)


def stairs(x, y, z, dx, dz, n, up=1, flip=False):
    """A flight of stairs in the empty sky, sometimes upside down."""
    face = {(1, 0): "east", (-1, 0): "west", (0, 1): "south", (0, -1): "north"}[(dx, dz) if up > 0 else (-dx, -dz)]
    for i in range(n):
        for w in range(-1, 2):
            px, pz, py = x + dx * i + dz * w, z + dz * i + dx * w, y + i * up
            if b.get(px, py, pz) is None:
                b.set(px, py, pz, f"{M}quartz_stairs[facing={face},half={'top' if flip else 'bottom'},shape=straight,waterlogged=false]")
                k = py + 1 if flip else py - 1
                if b.get(px, k, pz) is None: b.set(px, k, pz, Q)


def main():
    c = [16, 48, 80]
    guards(c[0], c[0]), runes(c[1], c[0]), race(c[2], c[0])
    falling(c[0], c[1]), hall(c[1], c[1]), climb(c[2], c[1])
    beast(c[0], c[2]), secret(c[1], c[2]), keeper(c[2], c[2])
    # stairs and arches that lead nowhere, above and below the islands
    for x, y, z, dx, dz, n, up, flip in [(30, 44, 30, 1, 0, 12, 1, False), (66, 40, 34, 0, 1, 10, 1, True), (34, 48, 62, 1, 0, 11, -1, True), (31, 6, 34, 0, 1, 11, 1, False),
                                         (62, 4, 60, 1, 0, 10, 1, False), (20, 50, 34, 0, 1, 9, 1, True), (58, 50, 64, 0, 1, 9, 1, False), (40, 5, 64, 0, 1, 10, 1, True)]:
        stairs(x, y, z, dx, dz, n, up, flip)
    for x, y, z, turn in [(32, 40, 16, 0), (64, 48, 16, 1), (32, 46, 80, 1), (64, 42, 80, 0), (48, 52, 32, 0), (16, 52, 64, 1)]:
        for k in range(-4, 5):
            for t in range(9):
                edge = abs(k) == 4 or t + abs(k) > 9 or t in (0, 8)
                if edge and t + abs(k) < 12:
                    for w in range(2): b.set(x + (w if turn else k), y + t, z + (k if turn else w), GOLD if t == 8 and k == 0 else Q)
    # clouds
    for _ in range(26):
        x, y, z, n = r.randrange(3, 92), r.choice([2, 3, 4, 58, 59, 60, 61]), r.randrange(3, 92), r.randrange(3, 7)
        for i in range(-n, n + 1):
            for j in range(-n // 2, n // 2 + 1):
                if (i / n) ** 2 + (j / (n / 2 + .5)) ** 2 < 1.1 and b.get(x + i, y, z + j) is None: b.set(x + i, y, z + j, M + "white_stained_glass" if r.random() < .3 else M + "snow_block")
    feet = [(c[1], F + 1, c[1] + 4), (c[2], F + 1, c[2] - 8)]
    n = b.save(STRUCT_DIR / "sky_labyrinth.nbt")
    spawns = [(c[0] + round(math.cos(a * math.tau / 8 + .4) * 6), F + 1, c[0] + round(math.sin(a * math.tau / 8 + .4) * 6)) for a in range(8)]
    write_arena_json("sky_labyrinth", "Sky Labyrinth", feet[0], feet[1], spawns, 6000, 1)
    print(n, "blocks;", all(b.get(*p) is None and b.get(p[0], F, p[2]) for p in spawns + feet))


if __name__ == "__main__":
    main()
