"""Towns, halls and homes of the quest world, and the railway that joins two of them."""
import math

import numpy as np

from kit import Site

SITES = {}
STONE = ("stone_bricks", "stone_bricks", "stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks")
COBBLE = ("stone_bricks", "andesite", "cobblestone", "stone_bricks", "polished_andesite")
ROAD = ("dirt_path", "dirt_path", "coarse_dirt", "gravel")
COS, SIN, TAU = math.cos, math.sin, math.tau


def site(f):
    SITES[f.__name__] = f
    return f


def viaduct(s, z0, z1, level, joined=False):
    """The railway from z0 to z1 on tall round arches, with the Magic Mobile's road beside it. level(z) is the roadbed's y."""
    for z in range(z0, z1 + 1):
        y, u = level(z), (z - z0) % 16 - 8
        land = s.g(0, z, -99)
        if joined and land >= y: continue
        rise = y - 3 - max(0, abs(u) - 4) ** 2 * (max(2, y - 3) / 14)   # the curve of the arch overhead
        for x in range(-5, 7):
            for yy in range(s.y0, y):
                if abs(u) >= 7 or yy >= rise: s.set(x, yy, z, STONE)
        if abs(u) == 8:
            for x in (-6, 7): s.box(x, s.y0, z, x, y - 1, z, "polished_andesite"), s.set(x, y, z, "stone_brick_slab")
        for x in (-5, 6): s.set(x, y - 1, z, "polished_andesite"), s.set(x, y, z, "stone_bricks"), s.set(x, y + 1, z, "stone_brick_wall")
        s.box(-4, y, z, 0, y, z, "gravel"), [s.set(x, y, z, ("polished_andesite", "andesite", "cobblestone")) for x in range(1, 6)]
        s.box(-4, y + 1, z, 5, y + 7, z, "air")
        if u == 0: [s.box(x, y + 1, z, x, y + 3, z, "stone_brick_wall") or s.set(x, y + 4, z, "lantern") for x in (-5, 6)]
    rails(s, -2, z0, z1, level)


def rails(s, x, z0, z1, level):
    for z in range(z0, z1 + 1):
        y = level(z)
        up, down = (z < z1 and level(z + 1) > y), (z > z0 and level(z - 1) > y)
        s.set(x, y + 1, z, "rail[shape=ascending_south]" if up else "rail[shape=ascending_north]" if down else "powered_rail[shape=north_south,powered=false]" if z % 9 == 0 else "rail[shape=north_south]")


def train(s, x, z, y, cars=3, body=("green_terracotta", "green_concrete"), gold="gold_block"):
    """A magic-powered express: engine to the south, carriages behind, on the rails at y."""
    for c in range(cars):
        a = z - 15 * (c + 1)
        s.box(x - 2, y, a, x + 2, y, a + 12, "polished_blackstone_slab"), s.box(x - 2, y + 1, a, x + 2, y + 1, a + 12, "dark_oak_planks")
        s.walls(x - 2, y + 2, a, x + 2, y + 5, a + 12, body[0]), s.walls(x - 2, y + 5, a, x + 2, y + 5, a + 12, body[1]), s.box(x - 1, y + 2, a + 1, x + 1, y + 5, a + 11, "air")
        for zz in range(a + 2, a + 11):
            if (zz - a) % 3: [s.box(x + q, y + 3, zz, x + q, y + 4, zz, "yellow_stained_glass") for q in (-2, 2)]
        s.box(x - 2, y + 6, a - 1, x + 2, y + 6, a + 13, "dark_oak_slab"), s.box(x - 1, y + 6, a, x + 1, y + 6, a + 12, "dark_oak_planks"), s.box(x, y + 7, a + 3, x, y + 7, a + 9, "dark_oak_slab")
        s.box(x, y + 1, a + 13, x, y + 1, a + 14, "chain[axis=z]"), [s.set(x, y + 5, a + k, "lantern[hanging=true]") for k in (3, 9)]
        for k in (2, 10): [s.box(x + q, y, a + k - 1, x + q, y, a + k + 1, "polished_blackstone") for q in (-2, 2)]
    s.box(x - 2, y, z, x + 2, y + 1, z + 13, "polished_blackstone"), s.box(x - 2, y + 2, z, x + 2, y + 5, z + 4, body[0]), s.box(x - 1, y + 2, z + 1, x + 1, y + 5, z + 3, "air"), s.box(x - 2, y + 4, z + 1, x + 2, y + 4, z + 3, "glass"), s.box(x - 3, y + 6, z - 1, x + 3, y + 6, z + 5, "dark_oak_slab")
    for zz in range(z + 5, z + 14):
        for dx in range(-2, 3):
            for dy in range(-2, 3):
                if math.hypot(dx, dy) < 2.4: s.set(x + dx, y + 3 + dy, zz, gold if zz in (z + 6, z + 10, z + 13) and math.hypot(dx, dy) > 1.5 else "polished_blackstone")
    s.box(x, y + 6, z + 11, x, y + 8, z + 11, "blackstone_wall"), s.set(x, y + 9, z + 11, "polished_blackstone_slab"), s.ball(x, y + 6, z + 8, 1, gold), s.set(x, y + 3, z + 14, "sea_lantern"), s.box(x - 1, y, z + 14, x + 1, y, z + 15, "polished_blackstone_stairs[facing=north]")


def shed(s, x0, x1, z0, z1, y, h, rib="polished_deepslate", glass=("light_gray_stained_glass", "glass", "light_blue_stained_glass")):
    """A great train shed: glass on iron ribs, open at both ends."""
    c, w = (x0 + x1) / 2, (x1 - x0) / 2
    for z in range(z0, z1 + 1):
        r = (z - z0) % 8 == 0
        for i in range(181):
            a = i * math.pi / 180
            px, py = c + w * COS(a), y + h * SIN(a) ** .9
            s.set(px, py, z, rib if r or i % 30 < 3 else glass)
            if r: s.set(c + (w - 1) * COS(a), y + (h - 1) * SIN(a) ** .9, z, rib)
        if r: [s.box(q, y - 5, z, q, y, z, rib) for q in (x0, x1)]
        if (z - z0) % 16 == 8: s.box(c, y + h - 5, z, c, y + h - 1, z, "chain"), s.set(c, y + h - 6, z, "lantern[hanging=true]")


def station_hall(s, x0, z0, x1, z1, y, brick, trim, roof, tower_h=38):
    """A long station hall with tall arched windows, a pitched roof with dormers, and a clock tower at its middle."""
    s.box(x0, y - 2, z0, x1, y, z1, "polished_andesite"), s.box(x0, y + 1, z0, x1, y + 11, z1, "air"), s.walls(x0, y + 1, z0, x1, y + 11, z1, brick)
    for z in range(z0, z1 + 1, 6):
        for x, q in ((x0, -1), (x1, 1)):
            s.box(x, y + 1, z, x + q, y + 10, z, trim), s.set(x + q, y + 11, z, trim)
            if z + 4 < z1: s.box(x, y + 3, z + 2, x, y + 7, z + 4, "yellow_stained_glass_pane"), s.set(x, y + 8, z + 3, "yellow_stained_glass_pane"), s.box(x + q, y + 2, z + 2, x + q, y + 2, z + 4, trim)
    s.walls(x0 - 1, y + 12, z0 - 1, x1 + 1, y + 12, z1 + 1, trim)
    s.pitched(x0, z0, x1, z1, y + 13, roof + "_stairs", roof + "s", ("polished_deepslate_stairs", "polished_deepslate"), "z", 1, brick)
    mz, cx = (z0 + z1) // 2, x0 + 4
    s.box(cx - 5, y + 1, mz - 5, cx + 5, y + tower_h, mz + 5, brick), s.box(cx - 4, y + 1, mz - 4, cx + 4, y + tower_h - 1, mz + 4, "air")
    for yy in range(y + 1, y + tower_h + 1):
        for a in (-5, 5):
            for b in (-5, 5): s.set(cx + a, yy, mz + b, trim)
        if yy % 12 == 0: s.walls(cx - 6, yy, mz - 6, cx + 6, yy, mz + 6, trim)
    for face in range(4):                                               # clock faces, lit from inside
        for u in range(-4, 5):
            for v in range(-4, 5):
                d = math.hypot(u, v)
                if d > 4.4: continue
                b = "gold_block" if d > 3.5 else "black_concrete" if (u == 0 and 0 <= v <= 3) or (v == 0 and 0 <= u <= 2) else "smooth_quartz"
                px, pz = ((cx + u, mz + 6) if face == 0 else (cx - u, mz - 6) if face == 1 else (cx + 6, mz - u) if face == 2 else (cx - 6, mz + u))
                s.set(px, y + tower_h - 6 + v, pz, b)
    s.walls(cx - 6, y + tower_h, mz - 6, cx + 6, y + tower_h, mz + 6, trim)
    for i in range(14): s.walls(cx - 6 + i // 2, y + tower_h + 1 + i, mz - 6 + i // 2, cx + 6 - i // 2, y + tower_h + 1 + i, mz + 6 - i // 2, roof + "s")
    s.box(cx, y + tower_h + 14, mz, cx, y + tower_h + 17, mz, "gold_block"), s.set(cx, y + tower_h + 18, mz, "lightning_rod")
    for x in (x0 - 1, x0, x0 + 1, cx - 5, cx + 5, x1): s.box(x, y + 1, mz - 1, x, y + 5, mz + 1, "air")
    s.box(x0 - 2, y, mz - 2, x0, y, mz + 2, "polished_andesite"), s.box(x0 - 3, y + 6, mz - 3, x0 - 1, y + 6, mz + 3, roof + "_slab")
    for z in range(z0 + 5, z1 - 3, 8):
        if abs(z - mz) > 6: s.box((x0 + x1) // 2, y + 9, z, (x0 + x1) // 2, y + 14, z, "chain"), s.set((x0 + x1) // 2, y + 8, z, "lantern[hanging=true]"), s.box(x0 + 2, y + 1, z, x0 + 2, y + 1, z + 3, "spruce_stairs[facing=west]")


def platform(s, x0, z0, x1, z1, y):
    s.box(x0, y - 3, z0, x1, y - 1, z1, "stone_bricks"), [s.set(x, y, z, ("smooth_stone", "polished_andesite", "smooth_stone")) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1)]
    s.box(x0, y + 1, z0, x1, y + 6, z1, "air")
    for x in (x0, x1): s.box(x, y, z0, x, y, z1, "polished_andesite")
    mx = (x0 + x1) // 2
    for z in range(z0 + 5, z1 - 3, 11): s.lamp(mx, z, 3, y), s.box(mx, y + 1, z + 4, mx, y + 1, z + 6, "spruce_stairs[facing=east]"), s.set(mx, y + 1, z + 8, "barrel[facing=up]") if z % 2 else None


def stall(s, x, z, y, colour, goods):
    """A market stall with a striped awning."""
    for a in (0, 4):
        for b in (0, 3): s.box(x + a, y + 1, z + b, x + a, y + 3, z + b, "spruce_fence")
    for a in range(-1, 6):
        for b in range(-1, 5): s.set(x + a, y + 4 + (b in (1, 2)), z + b, f"{colour}_wool" if a % 2 else "white_wool")
    s.box(x + 1, y + 1, z + 3, x + 3, y + 1, z + 3, "spruce_planks"), [s.set(x + 1 + k, y + 2, z + 3, goods[k % len(goods)]) for k in range(3)], s.set(x + 2, y + 1, z, "barrel[facing=up]"), s.set(x + 2, y + 3, z + 1, "air")


@site
def daybreak():
    """The duke's mansion: a rose-roofed palace round a court, with a domed library tower, parterres, a hedge maze and a lake."""
    s = Site("daybreak", "The Duke's Mansion", (100, 96), 66, 7)
    s.isle(78, 4, 3, .13, hills=[(-60, -36, 20, 14, .4), (62, -44, 20, 16, .4)], flats=[(-50, -58, 50, 50, 4)], stacks=7)
    W, T, G, R = ("white_terracotta", "smooth_quartz", "yellow_stained_glass", "purpur")
    s.walls(-50, 3, -58, 50, 7, 50, "stone_bricks"), s.walls(-50, 8, -58, 50, 9, 50, "iron_bars"), s.box(-6, 5, 50, 6, 14, 50, "air")
    for k in range(-50, 51, 10):
        for x, z in ((k, -58), (k, 50), (-50, k * 54 // 50 - 4), (50, k * 54 // 50 - 4)):
            if abs(x) < 7 and z == 50: continue
            s.box(x - 1, 4, z - 1, x + 1, 9, z + 1, "polished_andesite"), s.set(x, 10, z, "chiseled_quartz_block"), s.set(x, 11, z, "lantern")
    for q in (-1, 1): s.box(q * 7 - 1, 4, 49, q * 7 + 1, 15, 51, T), s.set(q * 7, 16, 50, "gold_block"), s.set(q * 7, 17, 50, "sea_lantern")
    s.curve([(-7, 14, 50), (0, 18, 50), (7, 14, 50)], "gold_block", .5), s.curve([(-7, 13, 50), (0, 16, 50), (7, 13, 50)], "iron_bars", .5)

    def wing(x0, z0, x1, z1, floors, axis, ends=True):                  # a wing: pilasters, tall windows, cornices, mansard roof, dormers
        h = 8 * floors
        s.box(x0, 2, z0, x1, 4, z1, "polished_andesite"), s.box(x0, 5, z0, x1, 4 + h, z1, "air"), s.walls(x0, 5, z0, x1, 4 + h, z1, W), s.walls(x0, 5, z0, x1, 5, z1, "polished_andesite")
        for f in range(floors):
            if f: s.box(x0 + 1, 4 + 8 * f, z0 + 1, x1 - 1, 4 + 8 * f, z1 - 1, "spruce_planks")
            s.walls(x0 - 1, 4 + 8 * (f + 1), z0 - 1, x1 + 1, 4 + 8 * (f + 1), z1 + 1, T)
        for x in range(x0, x1 + 1):
            for z, d in ((z0, -1), (z1, 1)):
                k = (x - x0) % 6
                if k == 0 or x == x1: s.box(x, 5, z + d, x, 4 + h, z + d, "quartz_pillar")
                elif k in (2, 3, 4):
                    for f in range(floors): s.box(x, 7 + 8 * f, z, x, (10 if k != 3 else 11) + 8 * f, z, G), s.set(x, 6 + 8 * f, z + d, T), s.set(x, 11 + 8 * f, z - d, "ochre_froglight") if k == 3 else None
        for z in range(z0, z1 + 1):
            for x, d in ((x0, -1), (x1, 1)):
                k = (z - z0) % 6
                if k == 0 or z == z1: s.box(x + d, 5, z, x + d, 4 + h, z, "quartz_pillar")
                elif k in (2, 3, 4):
                    for f in range(floors): s.box(x, 7 + 8 * f, z, x, (10 if k != 3 else 11) + 8 * f, z, G), s.set(x + d, 6 + 8 * f, z, T), s.set(x - d, 11 + 8 * f, z, "ochre_froglight") if k == 3 else None
        y = 5 + h
        for i in range(8):                                              # mansard: steep, then flat with a rail
            k = i // 2
            s.walls(x0 + k, y + i, z0 + k, x1 - k, y + i, z1 - k, R + "_block" if i % 4 else "purple_terracotta")
        s.box(x0 + 4, y + 8, z0 + 4, x1 - 4, y + 8, z1 - 4, "purple_terracotta"), s.walls(x0 + 3, y + 8, z0 + 3, x1 - 3, y + 8, z1 - 3, T)
        for x in range(x0 + 3, x1 - 2, 6):
            for z, d in ((z0, -1), (z1, 1)): s.box(x - 1, y, z, x + 2, y + 3, z - d * 2, W), s.box(x, y + 1, z, x + 1, y + 2, z, G), s.box(x - 1, y + 4, z + d, x + 2, y + 4, z - d * 3, R + "_slab"), s.box(x, y + 5, z, x + 1, y + 5, z - d * 3, R + "_slab")
        for x in range(x0 + 6, x1 - 3, 12):
            for f in range(floors): s.set(x, 3 + 8 * (f + 1), (z0 + z1) // 2, "lantern[hanging=true]")
    wing(-38, -52, -20, 6, 2, "z"), wing(20, -52, 38, 6, 2, "z"), wing(-20, -52, 20, -26, 3, "x")
    for x in (-20, 20): s.box(x, 5, -44, x, 10, -36, "air"), s.box(x, 13, -44, x, 18, -36, "air")
    # corner towers and the domed library tower
    for x, z, r, h in ((-38, 6, 6, 26), (38, 6, 6, 26), (-38, -52, 6, 30), (-20, -26, 4, 34), (20, -26, 4, 34)): s.tower(x, z, r, 4, h, W, T, ("purpur_block", "purpur_block", "purple_terracotta"), 16, G, flare=0, spike=1.4)
    lx, lz = 38, -40
    s.cyl(lx, 5, 44, lz, 15, "air")
    for y in range(4, 45): s.disc(lx, y, lz, 15.5, W if y % 13 else T, 13.6)
    for i in range(12):
        a = i * TAU / 12
        s.box(lx + 16 * COS(a), 4, lz + 16 * SIN(a), lx + 16 * COS(a), 44, lz + 16 * SIN(a), "quartz_pillar")
        for y in (8, 21, 34):
            for d in (-.1, 0, .1):
                for r in (14, 14.8, 15.4): s.box(lx + r * COS(a + .26 + d), y, lz + r * SIN(a + .26 + d), lx + r * COS(a + .26 + d), y + 6, lz + r * SIN(a + .26 + d), G)
    s.disc(lx, 44, lz, 17, T, 13), s.ball(lx, 45, lz, 15.5, ("purpur_block", "purpur_block", "purple_terracotta"), 14), s.disc(lx, 4, lz, 14, ("spruce_planks", "dark_oak_planks"))
    s.cyl(lx, 30, 44, lz, 13.4, "air")
    for a in range(12): s.curve([(lx + 15.5 * COS(a * TAU / 12), 45, lz + 15.5 * SIN(a * TAU / 12)), (lx + 11.5 * COS(a * TAU / 12), 56, lz + 11.5 * SIN(a * TAU / 12)), (lx, 61, lz)], "gold_block", .5)
    s.box(lx, 61, lz, lx, 65, lz, "gold_block")
    for y in (5, 13, 21, 29):                                           # shelves round the wall, a gallery at each floor
        s.tube(lx, y, y + 5, lz, 13.4, "bookshelf"), s.disc(lx, y + 7, lz, 13.4, "dark_oak_planks", 9.4) if y < 29 else None, s.disc(lx, y + 8, lz, 10, "dark_oak_fence", 9) if y < 29 else None
    s.box(20, 5, -43, 27, 9, -38, "air"), s.box(22, 5, -43, 28, 9, -38, "air"), s.box(19, 4, -43, 30, 4, -38, "polished_andesite")
    for y in range(5, 30): s.set(lx, y, lz - 11, "ladder[facing=south]"), s.set(lx, y, lz - 12, "dark_oak_planks")
    for y in (12, 20, 28): s.box(lx - 1, y + 1, lz - 11, lx + 1, y + 3, lz - 10, "air"), s.set(lx, y, lz - 11, "ladder[facing=south]")
    s.box(lx, 34, lz, lx, 59, lz, "chain"), s.disc(lx, 33, lz, 4, "gold_block", 3), s.box(lx - 3, 33, lz, lx + 3, 33, lz, "gold_block"), s.box(lx, 33, lz - 3, lx, 33, lz + 3, "gold_block")
    for i in range(8): s.set(lx + 4 * COS(i * .785), 34, lz + 4 * SIN(i * .785), "lantern")
    for i in range(12):                                                 # lamps under each gallery, light behind the tall windows
        a = i * TAU / 12
        for y in (12, 20, 28): s.set(lx + 11 * COS(a), y - 1, lz + 11 * SIN(a), "lantern[hanging=true]") if s.solid(lx + 11 * COS(a), y, lz + 11 * SIN(a)) and abs(COS(a)) > .3 else None
        for y in (14, 27, 40): s.set(lx + 13.4 * COS(a + .26), y, lz + 13.4 * SIN(a + .26), "ochre_froglight")
    for i in range(6): s.box(lx - 5 + (i % 3) * 5, 5, lz - 4 + i // 3 * 8, lx - 4 + (i % 3) * 5, 6, lz - 4 + i // 3 * 8, "dark_oak_planks" if i % 2 else "bookshelf")
    s.set(lx, 5, lz + 1, "lectern[facing=south]")
    # the hall: a double stair, columns, chandeliers and his own golden statue
    s.box(-19, 4, -51, 19, 4, -27, ("polished_diorite", "smooth_quartz")), s.box(-19, 12, -50, 19, 12, -28, "air"), s.box(-2, 5, -48, 2, 5, -26, "purple_carpet")
    for x in (-13, -6, 6, 13):
        for z in (-46, -32): s.box(x, 5, z, x, 19, z, "quartz_pillar")
    s.box(-2, 5, -49, 2, 7, -46, T), s.box(-1, 8, -48, 1, 11, -47, "gold_block"), s.ball(0, 13, -47, 1.4, "gold_block"), s.box(-3, 11, -47, 3, 11, -47, "gold_block")
    for x in (-10, 0, 10): s.box(x, 15, -38, x, 19, -38, "chain"), s.disc(x, 14, -38, 2, "gold_block", 1), s.set(x, 14, -38, "sea_lantern")
    s.box(-3, 5, -26, 3, 11, -26, "air"), s.box(-3, 5, -25, 3, 11, -25, "air"), s.box(-6, 4, -26, 6, 4, -18, "polished_diorite")
    for x in (-6, 6): s.box(x, 5, -20, x, 13, -20, "quartz_pillar"), s.box(x, 5, -23, x, 13, -23, "quartz_pillar")
    s.box(-8, 14, -26, 8, 14, -18, T), s.walls(-8, 15, -26, 8, 15, -18, "quartz_pillar"), s.box(-7, 15, -25, 7, 15, -19, "air")
    # the garden: avenue, fountain, clipped parterres, roses, a hedge maze, statues
    s.path([(0, -18), (0, 74)], ("polished_diorite", "smooth_quartz", "polished_diorite"), 2.6), s.path([(-44, 24), (44, 24)], "polished_diorite", 1.6)
    s.disc(0, 4, 24, 11, "polished_diorite"), s.disc(0, 5, 24, 8, "smooth_quartz", 6.8), s.disc(0, 4, 24, 6.9, "light_blue_concrete"), s.disc(0, 5, 24, 6.9, "water"), s.cyl(0, 5, 8, 24, 1.6, "quartz_pillar"), s.disc(0, 9, 24, 3.6, "smooth_quartz"), s.disc(0, 10, 24, 3.6, "smooth_quartz_slab", 2.6), s.box(0, 9, 24, 0, 13, 24, "quartz_pillar"), s.set(0, 14, 24, "gold_block")
    for i in range(4): s.box(4 * COS(i * 1.571 + .785), 5, 24 + 4 * SIN(i * 1.571 + .785), 4 * COS(i * 1.571 + .785), 6, 24 + 4 * SIN(i * 1.571 + .785), "sea_lantern")
    for q in (-1, 1):
        for x0, z0 in ((8, -14), (13, 8), (13, 32), (30, 8 if q > 0 else 32)):
            x0, x1 = q * x0, q * (x0 + 13)
            if z0 == -14: x1 = q * 17
            s.walls(x0, 5, z0, x1, 5, z0 + (12 if z0 > -14 else 18), "azalea_leaves[persistent=true]")
            for x in range(min(x0, x1) + 1, max(x0, x1)):
                for z in range(z0 + 1, z0 + (12 if z0 > -14 else 18)):
                    if (x + z) % 5 == 0 or (x - z) % 5 == 0: s.set(x, 5, z, "flowering_azalea_leaves[persistent=true]")
                    else: s.set(x, 5, z, ("allium", "red_tulip", "white_tulip", "pink_tulip")[(abs(x) // 4 + z // 4) % 4])
        for z in (-4, 14, 40): s.cone(q * 8, 5, z, 1.6, 6, "oak_leaves[persistent=true]")
        for z in (0, 46): s.box(q * 6, 5, z, q * 6, 6, z, T), s.box(q * 6, 7, z, q * 6, 9, z, "calcite"), s.set(q * 6, 10, z, "chiseled_quartz_block")
    for x in range(-46, -28):                                           # the maze
        for z in range(8, 28):
            if x in (-46, -29) or z in (8, 27) or (x % 4 == 0 and z % 12 != 9) or (x % 8 == 2 and z % 6 == 0): s.box(x, 5, z, x, 7, z, "oak_leaves[persistent=true]")
    s.box(-29, 5, 16, -29, 8, 18, "air")
    s.place("daybreak_mansion_gate", 0, 5, 56, 8), s.person("mansion_maid", 5, 5, 54, 0), s.person("author_son", -5, 5, 55, 0)
    s.place("daybreak_hall", 0, 5, -36, 10), s.place("daybreak_library", 38, 5, -40, 8), s.place("daybreak_courtyard", 0, 5, 6, 12)
    s.box(-2, 5, 54, 7, 8, 58, "air"), s.pad(0, 56, 4, 4, "polished_diorite", "dirt", 4), s.box(-2, 5, 50, 2, 9, 54, "air")
    keep = [(0, 60, 10), (0, 72, 8)]
    s.grove(16, lambda x, z: s.bigtree(x, z, "cherry", s.r.randint(9, 13), 6, 1), 10, keep, lambda x, z: max(abs(x), abs(z + 4) * .92) > 56), s.grove(12, lambda x, z: s.bigtree(x, z, "oak", 13, 7, 1.3), 11, keep, lambda x, z: max(abs(x), abs(z + 4) * .92) > 56)
    s.garden(("allium", "pink_tulip", "poppy", "white_tulip"), .35), s.dock()
    return s


def town_houses(s, rows, looks, keep=()):
    for i, (x, z, w, d, f, door, axis) in enumerate(rows):
        k = looks[i % len(looks)]
        s.level(x - 1, z - 1, x + w + 1, z + d + 1, s.town, COBBLE, "stone")
        s.cottage(x, z, x + w, z + d, s.town, f, k[0], k[1], k[2] + "_stairs", k[3], (k[4] + "_stairs", k[5]), door=door, axis=axis)


@site
def eisenwald_station():
    """An old iron town round its station: a glass-roofed train shed, a clock tower, smoking chimneys and autumn trees."""
    s = Site("eisenwald_station", "Eisenwald Station", (86, 80), 70, 11)
    s.isle(66, 3, 4, .14, hills=[(-60, -30, 20, 16, .5), (58, 34, 18, 12, .5)], flats=[(-52, -46, 44, 46, 2)], stacks=6, top=("grass_block", "podzol", "coarse_dirt", "grass_block"))
    s.town = 2
    for x in range(-52, 45):
        for z in range(-46, 47):
            if s.g(x, z) == 2 and s.get(x, 3, z) == "air" and (abs(x + 12) < 30 or abs(z) < 5 or 16 < x < 23): s.set(x, 2, z, COBBLE)
    viaduct(s, -80, 80, lambda z: 2, True)
    for x in (-2, 3): s.box(x - 1, 2, -46, x + 1, 2, 46, "gravel"), rails(s, x, -80 if x < 0 else -46, 80 if x < 0 else 46, lambda z: 2)
    platform(s, -11, -40, -5, 40, 4), platform(s, 6, -40, 11, 40, 4), shed(s, -13, 13, -38, 38, 8, 14)
    station_hall(s, -30, -26, -16, 26, 2, "bricks", "stone_bricks", "deepslate_tile")
    s.box(-15, 3, -2, -12, 7, 2, "air"), s.box(-13, 3, -2, -13, 7, 2, "air"), s.box(-12, 3, -2, -12, 3, 2, "stone_brick_stairs[facing=east]"), s.box(-15, 2, -3, -12, 2, 3, "polished_andesite")
    train(s, 3, 18, 3, 3, ("green_terracotta", "black_terracotta"))
    looks = (("white_terracotta", "dark_oak_log", "deepslate_tile", "deepslate_tiles", "dark_oak", "dark_oak_planks"), ("brown_terracotta", "spruce_log", "brick", "bricks", "spruce", "spruce_planks"), ("light_gray_terracotta", "dark_oak_log", "dark_oak", "dark_oak_planks", "polished_blackstone", "polished_blackstone"))
    town_houses(s, [(25, -42, 10, 9, 3, "w", "z"), (25, -26, 9, 10, 2, "w", "z"), (25, 8, 10, 9, 2, "w", "z"), (25, 24, 9, 11, 3, "w", "z"), (-50, -40, 10, 10, 2, "e", "x"), (-50, 22, 10, 11, 3, "e", "x"), (-50, -20, 8, 10, 2, "e", "x")], looks)
    for x, z in ((37, -14), (40, 2)): s.cyl(x, 2, 22, z, 2.6, "bricks"), s.cyl(x, 3, 22, z, 1.4, "air"), s.disc(x, 22, z, 3.4, "polished_blackstone", 1.6), s.set(x, 21, z, "campfire[lit=true,signal_fire=true]"), s.disc(x, 20, z, 1.6, "hay_block")   # the ironworks' stacks
    s.level(30, -17, 43, 5, 2, COBBLE), s.box(31, 3, -9, 36, 7, -2, "bricks"), s.box(32, 3, -8, 35, 6, -3, "air"), s.pitched(31, -9, 36, -2, 8, "deepslate_tile_stairs", "deepslate_tiles", None, "z", 1, "bricks"), s.box(31, 3, -6, 31, 5, -5, "air"), s.box(35, 3, -7, 35, 5, -4, "furnace[facing=west,lit=true]"), s.cyl(37, 2, 22, -14, 2.6, "bricks"), s.cyl(40, 2, 20, 2, 2.6, "bricks")
    for x, z in ((37, -14), (40, 2)): s.cyl(x, 16, 24, z, 1.4, "air"), s.set(x, 20, z, "hay_block"), s.set(x, 21, z, "campfire[lit=true,signal_fire=true]")
    for z in (-34, -12, 14, 36): s.lamp(19, z, 4, 2), s.lamp(-35, z, 4, 2)
    stall(s, -44, 2, 2, "orange", ("pumpkin", "melon", "hay_block")), stall(s, -44, 10, 2, "brown", ("barrel", "hay_block", "pumpkin"))
    keep = [(0, 0, 0)]
    s.grove(26, lambda x, z: autumn(s, x, z), 9, keep, lambda x, z: abs(x - .5) > 9), s.garden(("orange_tulip", "dandelion"), .4), s.boulders(8)
    s.place("eisenwald_station", -8, 5, 0, 12), s.person("station_conductor", -8, 5, 6, -90), s.person("guild_master_envoy", -8, 5, -6, -90)
    s.dock(x=-46)
    return s


def autumn(s, x, z):
    """An autumn tree: vanilla has no red leaves, so its crown is wool and terracotta over real branches."""
    s.bigtree(x, z, "dead", s.r.randint(10, 14), 6, 1.1, wood="oak_wood")
    y = s.g(x, z)
    for _ in range(7): s.blob(x + s.r.uniform(-4, 4), y + s.r.uniform(9, 14), z + s.r.uniform(-4, 4), s.r.uniform(2, 3.2), s.r.choice((("orange_terracotta", "orange_wool"), ("red_terracotta", "orange_terracotta"), ("yellow_terracotta", "orange_wool"))), .7, .25)


@site
def oshibana_line():
    """The railway between the two stations: a tall stone viaduct arching over the open sea, with a road beside the track."""
    s = Site("oshibana_line", "The Railford Line", (14, 74), 26, 12)
    level = lambda z: 2 + round(11 * COS(z / 74 * math.pi / 2) ** 1.5)
    viaduct(s, -74, 74, level)
    s.box(6, level(2) + 1, 1, 6, level(2) + 3, 3, "air"), s.box(7, level(2), 0, 10, level(2), 4, "stone_bricks"), s.walls(7, level(2) + 1, 0, 10, level(2) + 1, 4, "stone_brick_wall"), s.box(7, level(2) + 1, 1, 9, level(2) + 4, 3, "air")
    y = level(2)
    s.box(8, s.y0, 1, 9, y - 1, 3, STONE), s.sea_ladder(8, 4, y, 1), s.box(8, y + 1, 3, 8, y + 3, 4, "air")
    for z in (-40, 40): s.flag(7, level(z) + 1, z, 7, "red" if z < 0 else "blue", 5)
    s.place("oshibana_line", 3, level(0) + 1, 0, 16)
    return s


@site
def oshibana_station():
    """Railford: a small flower-filled town round its station. Four broken anchors still hold scraps of the wind wall."""
    s = Site("oshibana_station", "Railford Station", (88, 80), 66, 13)
    s.isle(68, 3, 5, .15, hills=[(-62, 22, 20, 16, .5), (60, -34, 20, 14, .5)], flats=[(-54, -48, 50, 48, 2)], bays=[(74, 30, 14)], stacks=7)
    s.town = 2
    for x in range(-54, 51):
        for z in range(-48, 49):
            if s.g(x, z) == 2 and s.get(x, 3, z) == "air" and (-40 < x < 24 or abs(z) < 5): s.set(x, 2, z, COBBLE)
    viaduct(s, -80, 80, lambda z: 2, True)
    for x in (-2, 3): s.box(x - 1, 2, -46, x + 1, 2, 46, "gravel"), rails(s, x, -80 if x < 0 else -46, 80 if x < 0 else 46, lambda z: 2)
    platform(s, -10, -38, -5, 38, 4), platform(s, 6, -38, 11, 38, 4)
    for x0, x1 in ((-11, -4), (5, 12)):                                 # striped canopies instead of a shed
        for z in range(-34, 35):
            for x in range(x0, x1 + 1): s.set(x, 10 + (1 if min(x - x0, x1 - x) > 1 else 0), z, ("red_terracotta" if x0 < 0 else "blue_terracotta") if z // 3 % 2 else "white_terracotta")
            if z % 11 == 1: s.box((x0 + x1) // 2, 5, z, (x0 + x1) // 2, 10, z, "dark_oak_log")
    station_hall(s, -32, -22, -15, 22, 2, "yellow_terracotta", "smooth_sandstone", "brick", 32)
    s.box(-14, 3, -2, -11, 7, 2, "air"), s.box(-11, 3, -2, -11, 3, 2, "stone_brick_stairs[facing=east]"), s.box(-14, 2, -3, -11, 2, 3, "polished_andesite")
    train(s, -2, 16, 3, 3, ("red_terracotta", "white_terracotta"))
    looks = (("yellow_terracotta", "spruce_log", "brick", "bricks", "spruce", "spruce_planks"), ("white_terracotta", "dark_oak_log", "dark_prismarine", "dark_prismarine", "dark_oak", "dark_oak_planks"),
             ("orange_terracotta", "spruce_log", "dark_oak", "dark_oak_planks", "birch", "birch_planks"), ("pink_terracotta", "dark_oak_log", "purpur", "purpur_block", "dark_oak", "dark_oak_planks"), ("light_blue_terracotta", "spruce_log", "brick", "bricks", "spruce", "spruce_planks"))
    town_houses(s, [(27, -46, 9, 9, 2, "w", "z"), (27, -32, 10, 9, 3, "w", "z"), (27, -18, 9, 9, 2, "w", "z"), (27, 9, 9, 10, 3, "w", "z"), (27, 25, 10, 9, 2, "w", "z"), (40, -30, 9, 9, 2, "s", "x"), (-52, -34, 10, 9, 2, "e", "z"), (-52, -18, 9, 9, 3, "e", "z"), (-52, 10, 10, 9, 2, "e", "z"), (-52, 26, 9, 10, 3, "e", "z")], looks)
    for i, (x, z) in enumerate(((16, -30), (16, -12), (16, 10), (16, 28))): stall(s, x, z, 2, ("red", "blue", "yellow", "lime")[i], (("poppy", "melon", "pumpkin"), ("hay_block", "barrel", "cake"), ("pumpkin", "cake", "melon"), ("barrel", "melon", "hay_block"))[i])
    s.disc(-42, 2, 2, 5, "polished_andesite"), s.disc(-42, 3, 2, 3.4, "smooth_sandstone", 2.4), s.disc(-42, 3, 2, 2.4, "water"), s.box(-42, 3, 2, -42, 6, 2, "smooth_sandstone"), s.set(-42, 7, 2, "sea_lantern")
    for x, z in ((-36, -40), (-36, 40), (18, -42), (18, 42)):           # wind-wall anchors, their whirl still turning
        s.disc(x, 2, z, 4, "polished_deepslate"), s.curve([(x, 2, z), (x + 1, 8, z), (x, 13, z + 1)], ("polished_deepslate", "deepslate_bricks"), 2, .8), s.ball(x, 14, z + 1, 1.4, "lime_stained_glass"), s.set(x, 14, z + 1, "sea_lantern")
        s.curve([(x + (2.5 + i * .11) * COS(i * .55), 5 + i * .5, z + (2.5 + i * .11) * SIN(i * .55)) for i in range(64)], ("white_stained_glass", "light_gray_stained_glass", "white_stained_glass", "lime_stained_glass"), .5)
    for z in (-24, -4, 22, 44): s.lamp(23, z, 4, 2), s.lamp(-37, z, 4, 2)
    s.boat(66, 32, 1, "white"), s.boat(74, 24, 1, "red", .8)
    s.grove(14, lambda x, z: s.bigtree(x, z, "cherry", s.r.randint(8, 12), 5, .9), 9, [], lambda x, z: abs(x) > 14), s.grove(12, lambda x, z: s.bigtree(x, z, "birch", s.r.randint(10, 14), 4, .7), 9, [], lambda x, z: abs(x) > 14)
    s.garden(("red_tulip", "poppy", "dandelion", "cornflower", "pink_tulip"), .7), s.boulders(6)
    s.place("oshibana_station", -24, 3, 12, 12)
    s.dock(x=-44)
    return s


@site
def clover_canyon():
    """The railway leaps a deep red canyon on one long timber trestle, between stacked mesas, with a river running to the sea."""
    s = Site("clover_canyon", "Greenhollow Canyon", (84, 84), 66, 14)
    X, Z = s.XZ
    n = s.fbm(30, 9)
    bands = ("terracotta", "orange_terracotta", "terracotta", "red_sandstone", "brown_terracotta", "white_terracotta", "terracotta", "yellow_terracotta")
    T = 24                                                              # the rim, where the train crosses

    def shape(X, Z, H, inland):
        wall = np.abs(Z + 6 * SIN(1) + 9 * np.sin(X / 26) + 5 * n) - 13
        mesa = np.where(wall > 0, np.minimum(T, 2 + wall * 3.2), -5.5)
        mesa = np.where((wall > 0) & (wall < 5), np.minimum(mesa, 10), mesa)                                # a ledge half way up
        butte = np.maximum(0, s.fbm(22, 31) - .15) * 70
        high = np.where((wall > 14) & (np.abs(X) > 16), np.minimum(np.floor(butte / 7) * 7, 28), 0) * np.clip((inland - 4) / 6, 0, 1)
        return np.where(inland > 0, np.minimum(mesa + high, np.where(mesa < 0, mesa, 1 + inland * 3.4)), H)
    H = s.isle(70, 3, 14, .12, shape=shape, flats=(), stacks=10, top=("grass_block", "coarse_dirt", "red_sand", "grass_block", "coarse_dirt"), rock=bands, thick=2, beach=("red_sand", "sand"), under="red_sandstone")
    river = (s.hi <= 0) & (s.hi > -99) & (s.inland > 0)
    for zz, xx in zip(*np.where(river)): s.box(int(xx) - s.hx, s.hi[zz, xx] + 1, int(zz) - s.hz, int(xx) - s.hx, 0, int(zz) - s.hz, "water"), s.ground.pop((int(xx) - s.hx, int(zz) - s.hz), None)
    level = lambda z: 2 + max(0, min(T - 2, round((84 - abs(z)) * .42)))
    for z in range(-84, 85):                                            # the roadbed: cut through the rim, banked up on the way in
        y = level(z)
        for x in range(-7, 9):
            for yy in range(y + 1, min(s.top, y + 13)): s.set(x, yy, z, "air")
            if abs(z) > 24:
                for yy in range(s.y0, y): s.set(x, yy, z, STONE if x in (-7, -6, 7, 8) or s.g(x, z, -99) < 0 else ("terracotta", "red_sandstone")) if not s.solid(x, yy, z) else None
            else: s.set(x, y - 1, z, "dark_oak_planks"), s.set(x, y - 2, z, "stripped_dark_oak_log[axis=z]") if x in (-7, -3, 1, 5, 8) else None
            s.set(x, y, z, "gravel" if -5 < x < 1 else ("polished_andesite", "andesite", "cobblestone") if 0 < x < 7 else "stone_bricks" if abs(z) > 24 else "dark_oak_planks"), s.ground.__setitem__((x, z), y)
        for x in (-7, 8): s.set(x, y + 1, z, "stone_brick_wall" if abs(z) > 24 else "dark_oak_fence"), s.set(x, y + 2, z, "lantern") if z % 9 == 0 else None
    rails(s, -2, -84, 84, level)
    for z in range(-22, 23, 11):                                        # the trestle: splayed legs and cross braces
        low = min(s.g(-10, z, -6), -4)
        for q in (-1, 1): s.curve([(q * 6 + .5, T - 3, z), (q * 12 + .5, low, z)], "dark_oak_log", 1.1), s.curve([(q * 2 + .5, T - 3, z), (q * 4 + .5, low, z)], "dark_oak_log", .8)
        for y in range(T - 8, low, -7):
            w = 6 + (T - 3 - y) * 6 / (T + 2)
            s.curve([(-w, y, z), (w + 1, y, z)], "stripped_dark_oak_log[axis=x]", .5), s.curve([(-w, y, z), (w + 1, y - 6, z)], "dark_oak_log", .5) if y - 6 > low else None
        if z < 22: s.curve([(-7, T - 4, z), (-9, T - 12, z + 11)], "dark_oak_log", .5), s.curve([(8, T - 4, z), (10, T - 12, z + 11)], "dark_oak_log", .5)
    for x, z, w in ((-50, 6, 3), (46, -8, 3)):                          # waterfalls off the rim
        zz = next((q for q in range(z + 40, z - 40, -1) if s.g(x, q, -99) < 6 and s.g(x, q + 1, -99) >= 12), None)
        if zz is not None: s.box(x - w // 2, 1, zz, x + w // 2, s.g(x, zz + 4, T), zz, "water"), s.box(x - w // 2, 0, zz - 2, x + w // 2, 0, zz + 1, "water")
    s.grove(10, lambda x, z: s.bigtree(x, z, "acacia", s.r.randint(7, 10), 6, .9), 11, [], lambda x, z: s.g(x, z) > 12 and abs(x) > 12), s.grove(14, lambda x, z: s.fir(x, z, s.r.randint(9, 14)), 8, [], lambda x, z: s.g(x, z) > 12 and abs(x) > 12)
    s.garden(("dead_bush", "orange_tulip"), .3), s.boulders(12, ("terracotta", "red_sandstone", "orange_terracotta"))
    for z in (-83, 83): s.sea_ladder(9, z, level(z), 1), [s.set(9, y, z - 1, "stone_bricks") for y in range(-2, level(z) + 1)], s.box(8, level(z) + 1, z - 1, 9, level(z) + 3, z, "air"), s.set(8, level(z), z, "stone_bricks")
    s.place("clover_canyon", 3, level(0) + 1, 0, 14), s.person("wyvern_ranch_keeper", 3, level(4) + 1, 4, 180)
    return s


@site
def clover_valley():
    """Hills, wild flowers and great oaks round the guild masters' meeting hall, and the torn field where something woke."""
    s = Site("clover_valley", "Greenhollow Valley", (94, 92), 60, 15)
    s.isle(76, 4, 6, .16, hills=[(-54, 26, 30, 26, .3), (52, -44, 30, 28, .3), (-10, -58, 26, 20, .3), (60, 30, 18, 12, .3)], flats=[(-42, -40, -4, -8, 6), (24, 24, 19, 4)], stacks=6, top=("grass_block", "moss_block", "grass_block", "grass_block"))
    roof, W, T = "dark_prismarine", "white_terracotta", "stripped_oak_log"
    s.box(-40, 3, -36, -8, 6, -16, STONE), s.box(-40, 7, -36, -8, 17, -16, "air"), s.walls(-40, 7, -36, -8, 17, -16, W), s.walls(-40, 7, -36, -8, 9, -16, STONE), s.box(-39, 6, -35, -9, 6, -17, ("oak_planks", "spruce_planks"))
    for x in range(-40, -7, 4):                                         # the hall: a long nave with tall windows and buttresses
        for z, d in ((-36, -1), (-16, 1)):
            s.box(x, 7, z, x, 17, z, T), s.box(x, 7, z + d, x, 13, z + d, STONE), s.set(x, 14, z + d, "stone_brick_slab")
            if x < -9: s.box(x + 1, 10, z, x + 3, 15, z, "green_stained_glass_pane"), s.set(x + 2, 16, z, "yellow_stained_glass_pane")
    s.pitched(-40, -36, -8, -16, 18, roof + "_stairs", roof, ("spruce_stairs", "spruce_planks"), "x", 2, W, True)
    for x in (-34, -26, -14):
        for z, d in ((-15, 1),): s.box(x, 19, z - 3, x + 3, 22, z - 3, W), s.box(x + 1, 20, z - 3, x + 2, 21, z - 3, "yellow_stained_glass"), s.pitched(x, z - 6, x + 3, z - 3, 23, roof + "_stairs", roof, None, "z", 1)
    s.tower(-6, -30, 7, 6, 44, W, "stripped_oak_wood", (roof, roof, "prismarine_bricks"), 18, "yellow_stained_glass", flare=2, spike=1.4)
    s.box(-12, 7, -28, -8, 11, -26, "air")
    s.box(-27, 7, -16, -22, 12, -14, "air"), s.box(-29, 6, -15, -20, 6, -9, "polished_andesite"), [s.box(x, 7, -11, x, 12, -11, T) for x in (-29, -20)], s.pitched(-29, -15, -20, -11, 13, roof + "_stairs", roof, ("spruce_stairs", "spruce_planks"), "z", 1, W)
    s.box(-34, 7, -27, -15, 8, -25, "dark_oak_slab[type=top]"), [s.box(x, 7, z, x, 7, z, "oak_stairs[facing=" + ("south" if z < -26 else "north") + "]") for x in range(-34, -14, 2) for z in (-29, -23)], [s.box(x, 14, -26, x, 24, -26, "chain") or s.set(x, 13, -26, "lantern[hanging=true]") for x in (-36, -30, -24, -18, -12)]
    for x in range(-34, -14, 5): s.set(x, 9, -26, "lantern")
    # the field where it woke: a crater of torn earth, roots standing like ribs
    for i in range(16):
        a = i * TAU / 16
        q = 17 + i % 3
        s.curve([(24 + q * COS(a), 1, 24 + q * SIN(a)), (24 + (q + 3) * COS(a), 9 + i % 4 * 2, 24 + (q + 3) * SIN(a)), (24 + (q - 5) * COS(a + .4), 15 + i % 5 * 2, 24 + (q - 5) * SIN(a + .4)), (24 + (q - 9) * COS(a + .7), 12 + i % 5, 24 + (q - 9) * SIN(a + .7))], ("dark_oak_wood", "mangrove_roots", "dark_oak_wood"), 2, .5) if abs(a - 3.9) > .45 else None
    s.disc(24, 4, 24, 13, ("coarse_dirt", "podzol", "rooted_dirt", "coarse_dirt")), s.disc(24, 4, 24, 5, "podzol")
    for i in range(6): s.curve([(24 + 3 * COS(i), 4, 24 + 3 * SIN(i)), (24 + 12 * COS(i + .4), 4, 24 + 12 * SIN(i + .4))], "mangrove_roots", .5)
    s.path([(0, 78), (-4, 40), (-14, 10), (-24, -9)], ROAD, 1.8), s.path([(-11, 14), (4, 12), (14, 15)], ROAD, 1.6)
    for x, z in ((-8, 30), (-17, 2), (-3, 50)): s.lamp(x, z)
    keep = [(24, 24, 24), (-24, -25, 26), (-14, 10, 5), (-5, 38, 5), (0, 68, 8), (-6, -30, 14)]
    s.grove(20, lambda x, z: s.bigtree(x, z, "oak", s.r.randint(13, 18), 8, 1.6), 13, keep), s.grove(22, lambda x, z: s.bigtree(x, z, "birch", s.r.randint(10, 14), 4, .7), 8, keep), s.boulders(14, keep=keep)
    s.garden(("oxeye_daisy", "poppy", "cornflower", "dandelion", "allium"), .8)
    s.place("clover_valley", 24, 5, 24, 14), s.person("carnival_barker", 27, 5, 27, 135)
    s.dock()
    return s


@site
def galuna_village():
    """A palisaded village of tall straw roofs under jungle giants, beside the island of the temple. Purple moonlight pools in it."""
    s = Site("galuna_village", "Moonfall Village", (62, 56), 50, 17)
    s.isle(38, 4, 8, .12, hills=[(-26, -18, 16, 14, .5)], flats=[(0, 0, 24, 4)], stacks=5, top=("grass_block", "moss_block", "podzol", "grass_block"))
    for i in range(230):                                                # palisade of sharpened logs with watch platforms
        a = i * TAU / 230
        x, z = round(25 * COS(a)), round(25 * SIN(a))
        if abs(z) < 4 and x > 0 or abs(x) < 3 and z > 0: continue
        y = s.g(x, z)
        s.box(x, y - 2, z, x, y + 6 + i % 3, z, ("stripped_jungle_log", "jungle_log")[i % 7 == 0])
    for a in (.8, 2.4, 4.0, 5.4):
        x, z = 22 * COS(a), 22 * SIN(a)
        [s.box(x + p, 4, z + q, x + p, 13, z + q, "jungle_log") for p in (-2, 2) for q in (-2, 2)], s.box(x - 3, 10, z - 3, x + 3, 10, z + 3, "jungle_planks"), s.walls(x - 3, 11, z - 3, x + 3, 11, z + 3, "jungle_fence"), s.cone(round(x), 14, round(z), 5, 6, "hay_block"), s.set(x, 13, z, "soul_lantern[hanging=true]"), [s.set(x - 1, y, z - 3, "jungle_log") or s.set(x - 1, y, z - 2, "ladder[facing=south]") for y in range(5, 11)]
    for q in (-4, 4): s.curve([(25, 2, q), (26, 10, q * 1.1), (25, 16, q * .4)], "jungle_wood", 1.3, .8), s.set(25, 14, q * .7, "soul_lantern")
    s.box(22, 5, -3, 28, 11, 3, "air"), s.curve([(25, 12, -4), (25, 13, 0), (25, 12, 4)], "bone_block", .8), s.box(25, 9, 0, 25, 11, 0, "bone_block")
    for i, (x, z, r) in enumerate(((-15, -8, 4), (-16, 7, 4), (-3, -16, 4), (10, -15, 4), (-9, 16, 3.6), (9, 16, 4), (-3, 2, 0))):
        if not r: continue
        s.cyl(x, 2, 5, z, r + .6, ("cobblestone", "stone", "mossy_cobblestone")), s.tube(x, 6, 9, z, r + .4, ("stripped_jungle_log", "mud_bricks", "packed_mud", "mud_bricks"), 1.2), s.cyl(x, 6, 9, z, r - .8, "air"), s.disc(x, 5, z, r, "jungle_planks")
        for k in range(12): s.disc(x, 9 + k, z, (r + 3) * (1 - k / 12) ** 1.15 + .4, "hay_block" if k % 4 else "stripped_jungle_wood", (r + 3) * (1 - k / 12) ** 1.15 - 1.6 if k < 10 else -1)
        s.curve([(x, 19, z), (x + 1, 23, z)], "bone_block", .6)
        a = math.atan2(-z, -x)
        dx, dz = (round(COS(a)), 0) if abs(COS(a)) > abs(SIN(a)) else (0, round(SIN(a)))
        for k in range(2, 8): s.box(x + dx * k - abs(dz) * 0, 6, z + dz * k, x + dx * k + abs(dz), 8, z + dz * k + abs(dx), "air"), s.box(x + dx * k, max(4, 5 - max(0, k - 5)), z + dz * k, x + dx * k + abs(dz), max(4, 5 - max(0, k - 5)), z + dz * k + abs(dx), "jungle_planks") if k < 6 else None
        s.set(x, 6, z, "soul_campfire[lit=false]"), s.set(x - dx * 2, 9, z - dz * 2, "lantern[hanging=true]")
    s.disc(0, 4, 0, 6, ("gravel", "coarse_dirt", "gravel")), s.disc(0, 4, 0, 6.4, "purpur_block", 5.4), s.set(0, 5, 0, "campfire[lit=true]")
    for i in range(8): s.box(4 * COS(i * .785 + .4), 5, 4 * SIN(i * .785 + .4), 4 * COS(i * .785 + .4), 5, 4 * SIN(i * .785 + .4), "stripped_jungle_log[axis=x]")
    for x, z in ((-6, -6), (6, 7), (7, -7)): s.curve([(x, 4, z), (x, 10, z)], ("jungle_log",), .8), s.box(x - 1, 9, z, x + 1, 9, z, "bone_block"), s.box(x, 10, z, x, 12, z, "purple_terracotta"), s.set(x, 13, z, "amethyst_cluster[facing=up]"), s.set(x, 11, z + 1, "soul_lantern")   # moon totems
    for i in range(9): s.disc(round(16 * COS(i * 2.4 + 1)), 4, round(14 * SIN(i * 2.4 + 1)), 1.2, "purple_concrete_powder") if s.get(round(16 * COS(i * 2.4 + 1)), 5, round(14 * SIN(i * 2.4 + 1))) == "air" else None
    s.path([(5, 0), (38, 0)], ROAD, 1.8), s.path([(0, 5), (0, 40)], ROAD, 1.4)
    for x in range(26, 63):                                             # a sagging rope bridge towards the temple's island
        if (x, 0) in s.ground and s.g(x, 0) >= 2: continue
        y = 2
        for z in range(-2, 3): s.set(x, y, z, "jungle_slab[type=top]" if abs(z) < 2 else "stripped_jungle_log[axis=x]"), s.box(x, y + 1, z, x, y + 4, z, "air")
        for z in (-2, 2): s.set(x, y + 1, z, "jungle_fence")
        if x % 9 == 0:
            for z in (-3, 3): s.box(x, s.y0, z, x, y + 4, z, "jungle_log"), s.set(x, y + 5, z, "lantern")
        elif x % 9 in (1, 8): [s.set(x, y + 3, z, "jungle_fence") for z in (-3, 3)]
    keep = [(0, 0, 27), (34, 0, 9), (0, 34, 7)]
    s.grove(12, lambda x, z: s.bigtree(x, z, "jungle", s.r.randint(16, 24), 8, 1.7, vines=1), 10, keep), s.grove(8, lambda x, z: s.palm(x, z), 7, keep, on=("sand", "grass_block"))
    s.garden(("blue_orchid", "allium", "pink_tulip"), .7), s.boulders(6, keep=keep)
    s.place("galuna_village", 9, 5, 0, 12), s.person("galuna_village_chief", 5, 5, -6, -60)
    s.dock(wood="jungle")
    return s


@site
def spirit_grave():
    """A lone grave under a white tree, on a cliff where a waterfall drops to a pool; the sea all round."""
    s = Site("spirit_grave", "The Spirit's Grave", (70, 68), 62, 21)

    def shape(X, Z, H, inland):
        up = np.clip((-Z + 4 + 7 * s.fbm(18, 3)) / 7, 0, 1)             # the north half is one high headland
        return np.where(inland > 0, H * (1 - up) + np.minimum(26 + 3 * s.fbm(20, 4), 2 + inland * 4.5) * up, H)
    s.isle(48, 4, 21, .2, shape=shape, flats=(), stacks=9, top=("grass_block", "moss_block", "grass_block"), bays=[(26, 34, 12)])
    s.pad(0, -20, 9, 26, ("grass_block", "moss_block", "grass_block"), "stone", 16)
    P = s.climb(0, -14, 1.9, 1.9 + 2.6, 5, 26, ("coarse_dirt", "gravel", "dirt_path"), 2, 6, far=60)
    s.ledge([(P[-1][0] * (1 - i / 40), 26, P[-1][2] + (-20 - P[-1][2]) * i / 40) for i in range(41)], ("dirt_path", "gravel", "grass_block"), 1.6)
    s.ledge([(8 + (P[0][0] - 8) * i / 30, 5, 26 + (P[0][2] - 26) * i / 30) for i in range(31)], ("dirt_path", "gravel"), 1.8) if P[0][2] < 40 else None
    for i in range(10): s.set(P[i * 100][0] + 1, P[i * 100][1] + 1, P[i * 100][2], "lantern") if i % 2 and s.get(P[i * 100][0] + 1, P[i * 100][1], P[i * 100][2]) not in ("", "air") else None
    # the grave: a pale stone, a key laid on it, white flowers
    s.box(-1, 27, -26, 1, 27, -22, "smooth_quartz_slab"), s.box(-2, 27, -27, 2, 27, -27, "smooth_quartz"), s.box(-1, 28, -27, 1, 30, -27, "chiseled_quartz_block"), s.set(0, 31, -27, "gold_block")
    for q in (-3, 3): s.box(q, 27, -27, q, 28, -27, "quartz_pillar"), s.set(q, 29, -27, "soul_lantern")
    s.bigtree(-10, -29, "cherry", 15, 9, 1.8), s.bigtree(9, -31, "birch", 13, 5, .9)
    s.disc(0, 26, -20, 7, "moss_block"), [s.set(6.5 * COS(i * .33), 27, -21 + 6.5 * SIN(i * .33), ("white_tulip", "lily_of_the_valley", "azure_bluet")) for i in range(19) if abs(i * .33 - 1.57) > .5 and s.get(6.5 * COS(i * .33), 27, -21 + 6.5 * SIN(i * .33)) == "air"]
    # the fall: from a spring on the headland down the cliff to a round pool with a stream to the bay
    fx = 14
    fz = next(z for z in range(20, -40, -1) if s.g(fx, z) > 18)
    s.disc(fx + 1, 5, fz + 7, 7, ("stone", "mossy_cobblestone")), s.cyl(fx + 1, 5, 16, fz + 7, 6, "air"), s.cyl(fx + 1, 3, 5, fz + 7, 5.4, "water"), s.disc(fx + 1, 2, fz + 7, 6, "clay")
    top = s.g(fx, fz - 2)
    s.box(fx - 1, 5, fz + 1, fx + 2, top + 1, fz + 2, "air"), s.box(fx - 1, 5, fz + 1, fx + 2, top, fz + 1, "water"), s.box(fx - 1, top, fz - 9, fx + 2, top, fz, "water"), s.box(fx - 2, top - 1, fz - 10, fx + 3, top - 1, fz, "stone")
    keep = [(0, -22, 13), (fx, fz + 4, 12), (0, 50, 8)] + [(p[0], p[2], 4) for p in P[::60]]
    s.grove(8, lambda x, z: s.bigtree(x, z, "cherry", s.r.randint(8, 12), 5, .9), 10, keep), s.grove(9, lambda x, z: s.bigtree(x, z, "birch", s.r.randint(10, 13), 4, .7), 8, keep), s.boulders(9, keep=keep)
    s.garden(("white_tulip", "azure_bluet", "lily_of_the_valley", "oxeye_daisy"), .7)
    s.place("spirit_grave_hill", 0, 27, -20, 9), s.person("celestial_mage_ally", 3, 27, -17, 45)
    s.dock()
    return s


@site
def akane_resort():
    """Sunset Cove: a white terraced hotel with a casino dome, a wheel, a water slide, a pool lagoon and a long pier of lights."""
    s = Site("akane_resort", "Sunset Cove", (100, 104), 82, 23)
    s.isle(78, 4, 9, .14, hills=[(-56, -44, 24, 26, .5), (0, -72, 24, 18, .5)], flats=[(-46, -54, 48, 20, 4)], bays=[(-44, 56, 18)], stacks=7, top=("grass_block", "sand", "grass_block"))
    for (x, z), h in list(s.ground.items()):
        if h >= 1 and z > 14 + 5 * SIN(x * .09): s.set(x, h, z, "sand"), s.set(x, h - 1, z, "sand")
    Q, O = "smooth_quartz", ("orange_terracotta", "orange_terracotta", "red_terracotta")
    for i, (r, d, y, h) in enumerate(((34, 15, 4, 9), (28, 12, 14, 9), (21, 10, 24, 9), (14, 8, 34, 9))):       # the hotel: curved, tiered, all balconies
        cz = -34
        X, Z = s.XZ
        for yy in range(y, y + h + 2):
            e = (np.abs(X) / r) ** 2.6 + (np.abs(Z - cz) / d) ** 2.6
            m, inner = e <= 1, (np.abs(X) / (r - 1.4)) ** 2.6 + (np.abs(Z - cz) / (d - 1.4)) ** 2.6 <= 1
            s.a[yy - s.y0][m] = s.id("air")
            s.a[yy - s.y0][m & ~inner] = s.id("white_concrete")
            if yy == y: s.a[yy - s.y0][m] = s.id(Q if i else "polished_diorite")
            if yy == y + h: s.a[yy - s.y0][(np.abs(X) / (r + 2)) ** 2.6 + (np.abs(Z - cz) / (d + 2)) ** 2.6 <= 1] = s.id(Q)
            if yy == y + h + 1: s.a[yy - s.y0][((np.abs(X) / (r + 2)) ** 2.6 + (np.abs(Z - cz) / (d + 2)) ** 2.6 <= 1) & ((np.abs(X) / (r + .8)) ** 2.6 + (np.abs(Z - cz) / (d + .8)) ** 2.6 > 1)] = s.id("orange_terracotta")
        for k in range(int(2.6 * (r + d))):                             # windows and balconies round the curve
            a = k * TAU / int(2.6 * (r + d))
            x, z = r * abs(COS(a)) ** (2 / 2.6) * (1 if COS(a) > 0 else -1), d * abs(SIN(a)) ** (2 / 2.6) * (1 if SIN(a) > 0 else -1)
            if k % 5 in (0, 1, 2):
                for q in (.95, .975, 1): s.box(x * q, y + 2, cz + z * q, x * q, y + 6, cz + z * q, "light_blue_stained_glass")
                if k % 5 == 1: s.set(x * .9, y + 6, cz + z * .86, "ochre_froglight")
                if SIN(a) > .1 and i: s.set(x * 1.05, y + 1, cz + z * 1.07 + .6, "flowering_azalea_leaves[persistent=true]")
            elif k % 5 == 4: s.box(x * 1.02, y + 1, cz + z * 1.03, x * 1.02, y + h - 1, cz + z * 1.03, "quartz_pillar")
        for x in range(-r + 6, r - 4, 9): s.set(x, y + h - 1, cz, "lantern[hanging=true]")
    s.ball(0, 46, -34, 11, O, 9.6, .9), s.cyl(0, 45, 45, -34, 11, Q), s.box(0, 56, -34, 0, 62, -34, "gold_block"), [s.curve([(11 * COS(a * TAU / 10), 46, -34 + 11 * SIN(a * TAU / 10)), (7.6 * COS(a * TAU / 10), 53, -34 + 7.6 * SIN(a * TAU / 10)), (0, 56, -34)], "gold_block", .5) for a in range(10)]
    s.box(-4, 5, -20, 4, 11, -16, "air"), [s.box(q * 6, 5, -14, q * 6, 13, -14, "quartz_pillar") for q in (-1, 1)], s.box(-9, 14, -20, 9, 15, -12, Q), s.box(-7, 16, -12, 7, 18, -12, "red_concrete"), [s.set(x, 17, -11, "shroomlight" if x % 2 else "gold_block") for x in range(-6, 7)]
    s.box(-4, 4, -20, 4, 4, -10, "red_wool"), s.box(-1, 5, -40, 1, 5, -18, "red_carpet")
    for x, z in ((-18, -38), (-10, -40), (10, -40), (18, -38), (-20, -30), (20, -30)): s.box(x - 2, 5, z - 1, x + 2, 5, z + 1, "green_wool"), s.walls(x - 2, 6, z - 1, x + 2, 6, z + 1, "dark_oak_slab"), s.set(x, 6, z, "red_carpet")   # casino tables
    # the wheel: twelve cabins on a spoked ring, lit
    wx, wz, wy, R = 62, -14, 36, 26
    for k in (-2, 2):
        for i in range(520):
            a = i * TAU / 520
            s.set(wx + k, wy + R * SIN(a), wz + R * COS(a), "white_concrete" if i % 26 else "shroomlight"), s.set(wx + k, wy + (R - 8) * SIN(a), wz + (R - 8) * COS(a), "white_concrete")
        for i in range(12): s.line((wx + k, wy, wz), (wx + k, wy + R * SIN(i * TAU / 12), wz + R * COS(i * TAU / 12)), "light_gray_concrete")
        for q in (-1, 1): s.curve([(wx + k * 2, 3, wz + q * 15), (wx + k * 1.5, wy, wz)], "white_concrete", 1.3, 1)
    s.box(wx - 4, wy, wz, wx + 4, wy, wz, "gold_block")
    for i in range(12):
        a = i * TAU / 12
        y, z = round(wy + R * SIN(a)), round(wz + R * COS(a))
        c = ("red", "yellow", "lime", "light_blue", "magenta", "orange")[i % 6]
        s.box(wx - 1, y - 4, z - 1, wx + 1, y - 1, z + 1, f"{c}_concrete"), s.box(wx - 1, y - 3, z, wx + 1, y - 2, z, "air"), s.box(wx, y - 3, z - 1, wx, y - 2, z + 1, "glass"), s.set(wx, y - 2, z, "lantern[hanging=true]"), s.set(wx, y, z, "iron_block")
    s.level(54, -18, 70, -6, 4, "polished_diorite", "sandstone") if s.g(62, -12) < 30 else None
    # pool lagoon and slide
    n = s.fbm(10, 77)
    for x in range(-44, -12):
        for z in range(-8, 14):
            e = math.hypot((x + 28) / 15, (z - 3) / 9.5) + n[z + s.hz, x + s.hx] * .1
            if e < 1: s.box(x, 5, z, x, 9, z, "air"), s.box(x, 2, z, x, 4, z, "water"), s.set(x, 1, z, ("light_blue_concrete", "cyan_concrete")), s.set(x, 1, z, "sea_lantern") if (x * 3 + z * 5) % 17 == 0 else None
            elif e < 1.16: s.set(x, 4, z, Q), s.box(x, 5, z, x, 8, z, "air")
    s.disc(-28, 4, 3, 2.6, "sand"), s.palm(-28, 3, 7, 4)
    s.cyl(-42, 5, 26, -16, 1.6, "white_concrete"), s.disc(-42, 26, -16, 4, "white_concrete"), s.disc(-42, 27, -16, 4, "birch_fence", 3), s.cone(-42, 31, -16, 5, 4, "red_wool"), [s.box(-42 + p, 27, -16 + q, -42 + p, 30, -16 + q, "birch_fence") for p in (-3, 3) for q in (-2, 2)]
    s.curve([(-42 + (6 + i * .02) * COS(i * .32), 25 - i * .5, -14 + i * .3 + 6 * SIN(i * .32)) for i in range(41)], ("light_blue_concrete", "light_blue_concrete", "white_concrete"), 1.3)
    cols = ("red", "yellow", "light_blue", "lime", "orange", "magenta")
    spots = s.grove(22, lambda x, z: None, 8, [(0, 40, 6), (0, 60, 6)], lambda x, z: z > 20, on=("sand",))
    for i, (x, z) in enumerate(spots):                                  # parasols in two colours, with loungers
        y = s.g(x, z)
        s.box(x, y + 1, z, x, y + 4, z, "birch_fence")
        for a in range(-3, 4):
            for b in range(-3, 4):
                d = math.hypot(a, b)
                if d <= 3.3: s.set(x + a, y + 6 - round(d * .6), z + b, f"{cols[i % 6]}_wool" if int((math.atan2(b, a) + 3.2) * 1.9) % 2 else "white_wool")
        s.box(x + 2, y + 1, z - 1, x + 2, y + 1, z + 1, "birch_slab") if s.g(x + 2, z) == y else None
    s.grove(20, lambda x, z: s.palm(x, z, s.r.randint(7, 11)), 7, [(0, 40, 6), (0, 10, 7), (62, -14, 12), (-28, 3, 17)], on=("sand", "grass_block"))
    s.path([(0, -12), (0, 80)], ("birch_planks", "birch_planks", "stripped_birch_wood"), 2.6)
    end = max(z for (x, z), h in s.ground.items() if x == 0 and h >= 1) - 1
    for z in range(end - 6, 103):                                       # the pier, with an arch of lanterns and a round end
        for x in range(-4, 5): s.set(x, 2 if z > end - 2 else s.g(x, z), z, "birch_planks" if x % 4 else "stripped_birch_wood"), s.box(x, 3 if z > end - 2 else s.g(x, z) + 1, z, x, 9, z, "air")
        if z % 8 == 0 and z > end: [s.box(q * 4, s.y0, z, q * 4, 7, z, "stripped_birch_log") for q in (-1, 1)], s.curve([(-4, 7, z), (0, 10, z), (4, 7, z)], "birch_fence", .5), s.set(0, 9, z, "lantern[hanging=true]"), [s.set(q * 3, 7, z, "lantern[hanging=true]") for q in (-1, 1)]
        elif z > end: [s.set(q * 4, 3, z, "birch_fence") for q in (-1, 1)]
    s.disc(0, 2, 94, 9, "birch_planks"), s.disc(0, 3, 94, 9, "birch_fence", 8), s.box(-3, 3, 84, 3, 6, 87, "air"), s.cyl(0, 3, 6, 94, 7.4, "air"), [s.box(8 * COS(i * .785 + .39), s.y0, 94 + 8 * SIN(i * .785 + .39), 8 * COS(i * .785 + .39), 8, 94 + 8 * SIN(i * .785 + .39), "stripped_birch_log") for i in range(8)], s.cone(0, 9, 94, 11, 7, ("orange_terracotta",), True), s.set(0, 14, 94, "lantern[hanging=true]"), s.disc(0, 8, 94, 9, "birch_planks", 8)
    s.sea_ladder(5, 90, 2, 1), s.box(4, 3, 89, 6, 6, 90, "air"), s.set(5, 2, 89, "birch_planks"), s.set(4, 2, 89, "birch_planks"), s.set(4, 2, 90, "birch_planks")
    s.boat(-44, 70, 1, "white"), s.boat(22, 92, 1, "orange", .8)
    s.garden(("pink_tulip", "orange_tulip", "allium"), .6)
    s.place("akane_resort_pier", 0, 3, 78, 14), s.person("resort_captive", 2, 3, 82, 60)
    return s
