"""The great landmarks of the main story. Every build is original; the notes say what makes each place recognisable."""
import math

import numpy as np

from kit import Site

SITES = {}
STONE = ("stone_bricks", "stone_bricks", "stone_bricks", "cracked_stone_bricks", "mossy_stone_bricks")
ROAD = ("dirt_path", "dirt_path", "coarse_dirt", "gravel")
COS, SIN, TAU = math.cos, math.sin, math.tau


def site(f):
    SITES[f.__name__] = f
    return f


@site
def hakobe():
    """Mt. Hakobe: a whole range under snow. The trail winds from the hut over the Vulcans' ridge, past the frozen fall and
    a rope bridge, to the great ice cave under the main peak."""
    s = Site("hakobe", "Mt. Frostspine", (104, 100), 150, 3)
    s.isle(82, 3, 5, .2, hills=[(0, -14, 64, 138, .5), (-46, -34, 36, 84, .6), (44, -30, 34, 72, .6), (36, 26, 24, 26, .5), (-20, -58, 24, 44, .6)], flats=[(-46, 38, -14, 62, 4)],
           top=("snow_block", "snow_block", "grass_block[snowy=true]", "snow_block"), under="snow_block", rock=("stone", "stone", "andesite", "tuff", "stone", "packed_ice"),
           beach=("snow_block", "gravel", "packed_ice"), steep=4, snow=16, stacks=9, reef=.6)
    ice = ("packed_ice", "packed_ice", "blue_ice", "packed_ice")
    # a glacier and a frozen waterfall run down between the peaks
    for i in range(46):
        x, z = 22 + 7 * SIN(i * .13), -18 + i * 1.35
        for d in range(-6, 7):
            X, Z = round(x + d), round(z)
            if (X, Z) in s.ground and abs(d) < 5.5 + SIN(i) * .8: s.box(X, s.g(X, Z) - 2, Z, X, s.g(X, Z), Z, ("blue_ice", "packed_ice", "light_blue_stained_glass", "packed_ice", "packed_ice"))
    P = s.climb(0, -14, 1.75, 1.75 + 1.55 * TAU, 4, 56, ("snow_block", "snow_block", "packed_mud", "gravel"), 2.6, 7, far=96)
    for i in range(12, len(P) - 20, 34):                                # trail poles with lanterns on the outer edge
        x, y, z = P[i]
        a = math.atan2(z + 14, x)
        X, Z = round(x + 2.4 * COS(a)), round(z + 2.4 * SIN(a))
        if s.solid(X, y, Z) and s.get(X, y + 1, Z) == "air": s.box(X, y + 1, Z, X, y + 2, Z, "spruce_fence"), s.set(X, y + 3, Z, "lantern")
    # the hut: stone and spruce, snow on the roof, woodpile, sled
    s.level(-44, 40, -16, 60, 4, "snow_block", "stone")
    s.cottage(-38, 43, -26, 51, 4, 2, "spruce_planks", "stripped_spruce_log", "spruce_stairs", "spruce_planks", ("dark_oak_stairs", "dark_oak_planks"), "spruce_planks", door="s", flowers=False)
    for x in range(-41, -22):
        for z in range(40, 55):
            for y in range(28, 5, -1):
                n = s.get(x, y, z)
                if n == "air" or n == "": continue
                if "stairs" in n or "planks" in n: s.set(x, y + 1, z, "snow[layers=1]") if "planks" in n and s.get(x, y + 1, z) == "air" else None
                break
    for i in range(5): s.box(-22, 5, 44 + i, -20, 5 + (i % 2), 44 + i, "spruce_log[axis=x]")
    s.set(-24, 5, 56, "campfire[lit=true]"), s.set(-26, 5, 56, "stripped_spruce_log[axis=z]"), s.set(-22, 5, 56, "stripped_spruce_log[axis=z]")
    s.lamp(-40, 56), s.lamp(-18, 56), s.flag(-18, 5, 41, 9, "light_blue")
    s.place("hakobe_trail", -28, 5, 57, 14), s.person("hakobe_hut_keeper", -30, 5, 55, 0)
    s.ledge([(-24 + i * .5, 4, 57 - i * .1) for i in range(34)], "snow_block", 3)
    s.ledge([(-7 + (P[0][0] + 7) * i / 30, 4, 54 + (P[0][2] - 54) * i / 30) for i in range(31)], "snow_block", 3)
    # the ridge where the Vulcans hunt: a wide shelf ringed with ice fangs and old bones
    rx, ry, rz = P[430]
    rx, rz = round(rx), round(rz)
    s.pad(rx, rz, 11, ry, ("snow_block", "snow_block", "packed_ice"))
    for i in range(11):
        a = i * TAU / 11
        x, z = rx + 10 * COS(a), rz + 10 * SIN(a)
        if all(math.hypot(x - p[0], z - p[2]) > 4 for p in P[380:480:3]): s.curve([(x, ry, z), (x + COS(a), ry + 4, z + SIN(a)), (x - 1.5 * COS(a), ry + 7 + i % 4, z - 1.5 * SIN(a))], ice, 1.5, .5)
    for i in range(4): s.curve([(rx - 4 + i * 2, ry + 1, rz - 4), (rx - 4 + i * 2, ry + 3, rz - 3), (rx - 4 + i * 2, ry + 2, rz - 1)], "bone_block", .5)
    s.place("hakobe_ridge", rx, ry + 1, rz, 12)
    s.ledge(P[415:431], "snow_block", 2.4), s.ledge(P[431:445], "snow_block", 2.4), s.box(rx - 1, ry + 1, rz - 1, rx + 1, ry + 4, rz + 1, "air"), s.box(rx - 1, ry, rz - 1, rx + 1, ry, rz + 1, "snow_block")
    # the cave: a hall of ice inside the peak, lit blue
    x, y, z = P[-1]
    x, z, C = round(x), round(z), (0, 56, -14)
    s.blob(0, y + 8, -14, 19, ice, .8, .12, only=None), s.blob(0, y + 8, -14, 15.5, "air", .8, .14, only=None)
    s.cyl(0, y - 6, y - 1, -14, 17, "packed_ice"), s.disc(0, y, -14, 16, ("packed_ice", "packed_ice", "blue_ice", "snow_block"))
    for q in range(25): s.pad(x * (1 - q / 24), -14 + (z + 14) * (1 - q / 24), 2.6, y, "packed_ice", "packed_ice", 6, 4)
    a0 = math.atan2(z + 14, x)
    for i in range(22):
        a = i * 2.4
        r = 8 + (i * 5 % 7)
        X, Z = r * COS(a), -14 + r * SIN(a)
        if abs((a - a0 + math.pi) % TAU - math.pi) < .5: continue
        if i % 2: s.curve([(X, y, Z), (X * 1.05, y + 3 + i % 5, -14 + (Z + 14) * 1.05)], ("blue_ice", "light_blue_stained_glass", "blue_ice"), 1.4, .5), s.set(X, y, Z, "sea_lantern")
        else: s.curve([(X, y + 20, Z), (X, y + 13 - i % 4, Z)], ice, 1.3, .5, "free")
    s.box(-2, y + 1, -28, 2, y + 1, -25, "packed_ice"), s.box(-2, y + 2, -28, 2, y + 5, -28, "blue_ice"), s.set(0, y + 6, -28, "sea_lantern")   # the big one's seat
    for i in range(12): s.set(9 * COS(i * .524), y, -14 + 9 * SIN(i * .524), "sea_lantern")
    s.place("hakobe_cave", 0, y + 1, -14, 10)
    # the hermit's cave at the foot of the back side
    for a in (-2.2, -2.3, -2.1, -2.4, -2.0):
        r = 96
        while r > 30 and s.g(r * COS(a), -14 + r * SIN(a), -99) < 5: r -= .5
        if r > 40: break
    ex, ez, bx, bz = r * COS(a), -14 + r * SIN(a), (r - 17) * COS(a), -14 + (r - 17) * SIN(a)
    s.blob(bx, 6, bz, 7, "air", .7, .1, only=None)
    s.pad(bx, bz, 5, 3, ("stone", "gravel"), room=5), s.ledge([(ex + (bx - ex) * i / 20, max(0, min(3, 2 + i // 4)), ez + (bz - ez) * i / 20) for i in range(-12, 21)], ("stone", "gravel"), 2.2, 4)
    s.set(bx + 2, 4, bz + 2, "campfire[lit=true]"), s.set(bx - 3, 4, bz, "barrel"), s.set(bx, 4, bz - 3, "red_bed[facing=east,part=foot]"), s.set(bx + 1, 4, bz - 3, "red_bed[facing=east,part=head]"), s.set(bx - 2, 4, bz - 2, "lantern")
    s.person("mountain_cave_hermit", bx, 4, bz, math.degrees(math.atan2(-(ex - bx), ez - bz)))
    near = [(p[0], p[2], 5) for p in P[::14]] + [(rx, rz, 14), (-30, 50, 19), (ex, ez, 9), (0, -14, 24)]
    s.grove(70, lambda x, z: s.fir(x, z, s.r.randint(10, 20), snow=True), 6, near, lambda x, z: s.g(x, z) < 40)
    s.boulders(14, ("stone", "andesite", "snow_block"), (1.5, 3.4), near)
    s.dock(x=0)
    return s


@site
def phantom_lord():
    """A guild hall like a castle that walks out of the lake on six jointed legs, the great cannon at its bow."""
    s = Site("phantom_lord", "The Walking Guild", (72, 80), 128, 19)
    B = ("polished_blackstone_bricks", "polished_blackstone_bricks", "polished_blackstone_bricks", "cracked_polished_blackstone_bricks")
    K = ("deepslate_bricks", "deepslate_bricks", "deepslate_bricks", "cracked_deepslate_bricks")
    D, F = ("deepslate_tiles", "deepslate_tiles", "polished_deepslate"), 32
    for q in (-1, 1):                                                   # legs: hip, knee, shin with pistons, clawed foot
        for i, z in enumerate((-34, -2, 32)):
            hip, knee, foot = (q * 24, F - 4, z * .9), (q * 50, F + 14, z * 1.12), (q * 54, -6, z * 1.3)
            s.curve([hip, (q * 38, F + 8, z), knee], K, 4.2, 3.4), s.curve([(q * 24, F - 9, z * .9), (q * 46, F + 6, z * 1.1)], "polished_basalt", 1.4)
            s.curve([knee, (q * 57, F - 6, z * 1.2), foot], B, 3.8, 3), s.curve([(q * 46, F + 8, z * 1.1), (q * 51, 4, z * 1.27)], "polished_basalt", 1.3)
            s.ball(*(round(v) for v in knee), 6, "polished_deepslate"), s.ball(*(round(v) for v in knee), 6, ("gilded_blackstone",), 5.4)
            for a in range(0, 360, 30): s.set(knee[0] + 6.4 * q, knee[1] + 4 * SIN(math.radians(a)), knee[2] + 4 * COS(math.radians(a)), "gold_block")
            s.cone(round(foot[0]), s.y0, round(foot[2]), 9, 26, K)
            for a in range(5):
                b = a * TAU / 5 + .3
                s.curve([(foot[0], 4, foot[2]), (foot[0] + 7 * COS(b), 0, foot[2] + 7 * SIN(b)), (foot[0] + 11 * COS(b), s.y0 + 4, foot[2] + 11 * SIN(b))], "polished_blackstone", 2, .8)
    X, Z = s.XZ                                                         # a hull like a ship's, narrowing below and at the bow
    for y in range(F - 14, F + 1):
        t = (F - y) / 14
        w = 27 * (1 - t ** 1.7 * .75) * np.where(Z > 20, np.clip(1 - ((Z - 20) / 34) ** 2, 0, 1), 1)
        m = (np.abs(X) <= w) & (Z > -42 + t * 12) & (Z < 52 - t * 14)
        edge = m & ((np.abs(X) > w - 2) | (y < F - 11))
        lay = s.patches(K if y % 5 else ("polished_blackstone",), 5, y)
        s.a[y - s.y0][m] = (s.patches(("polished_andesite", "stone_bricks", "polished_andesite"), 6, 4) if y == F else lay)[m]
        if y in (F - 3, F - 7):
            for x, z in zip(*[v.astype(int) for v in (X[edge], Z[edge])]):
                if z % 6 == 0 and abs(x) > 6: s.set(x, y, z, "red_stained_glass"), s.set(x - (1 if x > 0 else -1), y, z, "shroomlight")
    rim = [(x, z) for x in range(-28, 29) for z in range(-43, 53) if s.solid(x, F, z) and any(not s.solid(x + a, F, z + b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
    for x, z in rim: s.box(x, F + 1, z, x, F + (3 if (x + z) % 3 else 2), z, B)
    # the castle: a great keep in four steps, buttressed, with a crown of towers
    def tier(cx, cz, rx, rz, y0, y1, seed):
        s.walls(cx - rx, y0, cz - rz, cx + rx, y1, cz + rz, B), s.box(cx - rx, y1, cz - rz, cx + rx, y1, cz + rz, D)
        for side in range(4):
            L = rx if side < 2 else rz
            for u in range(-L + 2, L - 1, 6):
                for k in range(2):
                    px, pz = ((cx + u, cz + (rz + k) * (1 if side else -1)) if side < 2 else (cx + (rx + k) * (1 if side == 3 else -1), cz + u))
                    s.box(px, y0, pz, px, y1 - 3 - k * 5, pz, "polished_blackstone")
                if u + 3 <= L - 2:
                    for v in (0, 1):
                        px, pz = ((cx + u + 3 + v - (v > 0) * 0, cz + rz * (1 if side else -1)) if side < 2 else (cx + rx * (1 if side == 3 else -1), cz + u + 3 + v))
                        s.box(px, y1 - 11, pz, px, y1 - 5, pz, "red_stained_glass"), s.set(px, y1 - 4, pz, "polished_blackstone_brick_wall")
        for x in range(cx - rx - 1, cx + rx + 2):
            for z in (cz - rz - 1, cz + rz + 1): s.set(x, y1, z, "polished_blackstone"), s.set(x, y1 + 1, z, B) if x % 2 else None
        for z in range(cz - rz - 1, cz + rz + 2):
            for x in (cx - rx - 1, cx + rx + 1): s.set(x, y1, z, "polished_blackstone"), s.set(x, y1 + 1, z, B) if z % 2 else None
    s.box(-20, F + 1, -36, 20, F + 26, 16, "air")
    tier(0, -10, 20, 26, F + 1, F + 26, 1), tier(0, -14, 14, 17, F + 26, F + 42, 2), tier(0, -16, 9, 11, F + 42, F + 56, 3)
    for x, z, r, y0, y1, h in ((-20, 16, 5, F, F + 36, 18), (20, 16, 5, F, F + 36, 18), (-20, -36, 5, F, F + 40, 18), (20, -36, 5, F, F + 40, 18), (-14, 3, 3.4, F + 26, F + 52, 15), (14, 3, 3.4, F + 26, F + 52, 15),
                               (-14, -31, 3.4, F + 26, F + 56, 15), (14, -31, 3.4, F + 26, F + 56, 15), (-9, -27, 2.6, F + 42, F + 66, 14), (9, -27, 2.6, F + 42, F + 66, 14)):
        s.tower(x, z, r, y0, y1, K, "polished_blackstone", ("deepslate_tiles", "deepslate_tiles", "polished_deepslate"), h, "red_stained_glass", flare=0, inside=False, spike=1.35)
    for x in (-24, 24): s.flag(x, F + 1, 24, 14, "purple", 7, "dark_oak_fence")
    # the gate: a toothed mouth under the guild's crest
    s.box(-6, F + 1, 13, 6, F + 11, 18, "air")
    for q in (-1, 1): s.curve([(q * 7, F + 1, 18), (q * 8, F + 8, 19), (q * 4, F + 14, 19), (0, F + 16, 19)], "polished_blackstone", 1.6, 1), s.box(q * 7, F + 1, 13, q * 7, F + 12, 16, B)
    for x in (-5, -3, 3, 5): s.box(x, F + 9, 17, x, F + 11, 17, "bone_block")
    for q in (-1, 1): s.box(q * 9, F + 1, 20, q * 9, F + 4, 20, "polished_blackstone_wall"), s.set(q * 9, F + 5, 20, "soul_campfire[lit=true]")
    # inside: a nave with braziers, chandeliers, galleries; at its end the cannon's lacrima
    s.box(-19, F, -35, 19, F, 15, ("polished_deepslate", "deepslate_tiles")), s.box(-2, F + 1, -22, 2, F + 1, 14, "red_carpet"), s.box(-19, F + 1, -35, 19, F + 25, 15, "air")
    for q in (-1, 1):
        for z in range(-30, 14, 8):
            s.box(q * 11, F + 1, z, q * 11, F + 25, z, "polished_basalt"), s.box(q * 11 - 1, F + 1, z - 1, q * 11 + 1, F + 1, z + 1, "polished_blackstone"), s.set(q * 11 - q, F + 7, z, "soul_lantern"), s.set(q * 11 - q, F + 6, z, "polished_basalt[axis=x]")
            for k in range(5): s.set(q * (10 - k), F + 21 + k, z, "polished_basalt[axis=x]")
        s.box(q * 13, F + 11, -35, q * 19, F + 11, 15, "dark_oak_planks"), s.box(q * 13, F + 12, -34, q * 13, F + 12, 14, "polished_blackstone_brick_wall")
        for z in range(-26, 12, 9): s.box(q * 19, F + 13, z, q * 19, F + 19, z + 1, "red_stained_glass"), s.set(q * 16, F + 10, z, "soul_lantern[hanging=true]"), s.box(q * 18, F + 4, z + 3, q * 18, F + 8, z + 3, "purple_wool")
    for z in (-18, -4, 8):
        s.box(0, F + 16, z, 0, F + 25, z, "chain")
        for a in range(8): s.set(3 * COS(a * .785), F + 16, z + 3 * SIN(a * .785), "polished_blackstone_slab"), s.set(3 * COS(a * .785), F + 17, z + 3 * SIN(a * .785), "lantern") if a % 2 else None
        s.box(-2, F + 16, z, 2, F + 16, z, "polished_blackstone_slab"), s.box(0, F + 16, z - 2, 0, F + 16, z + 2, "polished_blackstone_slab")
    for i in range(4): s.disc(0, F + 1 + i // 2, -29, 6 - i, "iron_block" if i % 2 else "polished_blackstone")
    s.ball(0, F + 9, -29, 5, ("light_blue_stained_glass", "light_blue_stained_glass", "cyan_stained_glass"), 3.6), s.ball(0, F + 9, -29, 3, "sea_lantern")
    for a in range(6): s.curve([(8 * COS(a * 1.047), F + 1, -29 + 6 * SIN(a * 1.047)), (8 * COS(a * 1.047), F + 9, -29 + 6 * SIN(a * 1.047)), (0, F + 15, -29)], ("waxed_copper_block", "waxed_exposed_copper"), .9, .6)
    # the cannon: fluted barrel, gold bands, runes, on a carriage over the bow
    for z in range(16, 78):
        band = z % 10 < 2 or z > 73
        R = 5 + (1 if band else 0) + max(0, z - 70) * .25
        for dx in range(-8, 9):
            for dy in range(-8, 9):
                d = math.hypot(dx, dy)
                if R - 1.8 < d <= R: s.set(dx, F + 21 + dy, z, "gold_block" if band else "purple_stained_glass" if z % 10 in (5, 6) and d < R - .4 and (dx * dy == 0) else ("polished_blackstone", "polished_deepslate")[(round(math.atan2(dy, dx) * 4) % 2)])
                elif d <= R - 1.8: s.set(dx, F + 21 + dy, z, "air" if z > 46 else "sea_lantern" if z < 24 else "light_blue_stained_glass")
    for z in (22, 32, 42): [s.curve([(q * 7, F + 1, z), (q * 5, F + 10, z), (q * 3, F + 17, z)], "polished_basalt", 1.4) for q in (-1, 1)], s.box(-4, F + 14, z, 4, F + 15, z, "polished_blackstone")
    # up the keep: a ladder shaft in the corner to the roof garden of the summit
    top = F + 56
    for y in range(F + 1, top + 1): s.set(8, y, -10, "polished_blackstone"), s.set(8, y, -9, "ladder[facing=south]")
    for y in (F + 26, F + 42, top): s.box(7, y + 1, -9, 9, y + 3, -6, "air")
    s.box(6, F + 27, -30, -6, F + 41, 2, "air"), s.box(-8, F + 43, -26, 8, F + 55, -6, "air")
    for y in range(F + 1, top + 1): s.set(8, y, -10, "polished_blackstone"), s.set(8, y, -9, "ladder[facing=south]")
    s.disc(0, top, -16, 6, "crying_obsidian", 5), s.disc(0, top, -16, 3, "purple_glazed_terracotta")
    for q in (-1, 1): s.box(q * 7, top + 1, -25, q * 7, top + 7, -25, "polished_blackstone_wall"), s.set(q * 7, top + 8, -25, "soul_lantern")
    s.place("phantom_summit", 0, top + 1, -14, 8)
    # the landing: a jetty by the front leg and a stair of planks up to the deck
    s.box(-34, 1, 54, -14, 1, 66, "dark_oak_planks"), s.box(-34, 2, 54, -14, 6, 66, "air")
    for x in (-34, -24, -14):
        for z in (54, 66): s.box(x, s.y0, z, x, 2, z, "dark_oak_log"), s.set(x, 3, z, "soul_lantern")
    for i in range(F * 2 - 1):                                          # a long stair hung from the hull
        px, pz, y = -30, round(54 - i / 2), 1 + i // 2
        for dx in range(-2, 3): s.set(px + dx, y, pz, "dark_oak_planks"), s.box(px + dx, y + 1, pz, px + dx, y + 4, pz, "air")
        if i % 8 == 0: s.box(px - 2, y + 1, pz, px - 2, y + 2, pz, "dark_oak_fence"), s.set(px - 2, y + 3, pz, "lantern"), s.curve([(px + 2, y, pz), (-20, F - 6, pz)], "chain", .4) if y < F - 8 else None
    s.box(-32, F, 19, -24, F, 23, "dark_oak_planks"), s.box(-32, F + 1, 19, -24, F + 4, 23, "air"), s.box(-28, F, 18, -22, F, 23, "dark_oak_planks"), s.box(-28, F + 1, 20, -22, F + 4, 23, "air")
    s.sea_ladder(-28, 67, 1)
    s.place("phantom_approach", -22, 2, 60, 12), s.place("phantom_hall_interior", 0, F + 1, 6, 12), s.place("phantom_jupiter_room", 0, F + 1, -18, 9), s.person("guild_scout", -24, 2, 63, 180)
    return s


@site
def tower_of_heaven():
    """A chaotic, twisted tower of overlapping pipes and gold on a rocky island, a stair winding up inside it to a green
    crystal sphere with red eye marks and a golden spiral on top (wiki: R-System). Etherion's lacrima bursts through it."""
    s = Site("tower_of_heaven", "The Tower of Heaven", 74, 176, 25)
    s.isle(48, 4, 10, .3, hills=[(-26, -22, 20, 16, .6), (28, -16, 16, 12, .6)], flats=[(0, 0, 22, 4)], stacks=10, top=("stone", "gravel", "cobblestone", "moss_block"), under="stone",
           rock=("stone", "deepslate", "stone", "tuff"), beach=("gravel", "stone", "gravel"), bays=[(30, 32, 12)])
    H = 128

    def axis(y): return 5 * SIN(y * .05), 5 * COS(y * .042) - 5

    def rad(y): return 15.5 - 5 * min(1, y / 90) + 1.5 * SIN(y * .22) + max(0, 14 - y) * .5
    pipes = [("oxidized_copper", 2.2), ("polished_deepslate", 2.4), ("gray_concrete", 1.8), ("waxed_weathered_copper", 1.9), ("polished_blackstone", 2.3), ("oxidized_cut_copper", 1.7), ("cyan_terracotta", 2.0), ("deepslate_tiles", 1.8), ("waxed_exposed_copper", 1.4)]
    skin = ("gray_terracotta", "gray_terracotta", "polished_deepslate", "cyan_terracotta")
    for y in range(4, H + 1):
        (cx, cz), r = axis(y), rad(y)
        s.disc(cx, y, cz, r, skin, r - 2.2), s.disc(cx, y, cz, r - 2.2, "air")
    for k, (m, w) in enumerate(pipes):                                  # pipes wind round it, swing out and dive back in
        pts = []
        for y in range(3, H + 1, 6):
            (cx, cz), a = axis(y), k * .7 + y * (.034 + .006 * k) * (1 if k % 2 else -1)
            r = rad(y) + 1 + (3.5 * max(0, SIN(y * .09 + k * 1.7)) ** 2)
            pts.append((cx + r * COS(a), y, cz + r * SIN(a)))
        s.curve(pts, m, w, w * .8)
        for j in range(2, len(pts), 4): s.ball(*(round(v) for v in pts[j]), w + .8, "gold_block" if k % 3 == 0 else "polished_deepslate", w - .2)
    for k in range(7):                                                  # roots of pipe clutch the rock
        a = k * .9 + .5
        if abs(SIN(a) - 1) < .25: continue
        s.curve([(12 * COS(a), 16, 12 * SIN(a)), (21 * COS(a), 15, 21 * SIN(a)), (29 * COS(a + .3), 7, 29 * SIN(a + .3)), (33 * COS(a + .4), -4, 33 * SIN(a + .4))], pipes[k][0], 2.6, 2)
    for i in range(420):                                                # one thin gold band spirals all the way up
        y = 6 + i * .29
        (cx, cz), a = axis(y), i * .12
        s.ball(round(cx + (rad(y) + 2.8) * COS(a)), round(y), round(cz + (rad(y) + 2.8) * SIN(a)), .9, "gold_block")
    crystal = ("light_blue_stained_glass", "amethyst_block", "light_blue_stained_glass", "blue_stained_glass")
    for j, y in enumerate(range(22, 122, 9)):                           # Etherion's lacrima, breaking out through the walls
        (cx, cz), r = axis(y), rad(y)
        for i in range(3):
            a, L = i * 2.1 + j * .9, 7 + (i * 3 + j) % 6
            p, q = (cx + (r - 1) * COS(a), y, cz + (r - 1) * SIN(a)), (cx + (r + L) * COS(a), y + L * .9, cz + (r + L) * SIN(a))
            s.curve([p, q], crystal, 2.4, .5), s.curve([p, ((p[0] + q[0]) / 2, (p[1] + q[1]) / 2, (p[2] + q[2]) / 2)], "sea_lantern", .4)
            s.curve([p, (q[0] - 4 * SIN(a), y + L * .4, q[2] + 4 * COS(a))], crystal, 1.5, .5)
    floors = {4: ("heaven_tower_cells", 10), 30: ("heaven_card_room", 8), 56: ("heaven_stairwell", 8), 88: ("heaven_keep_landing", 7)}
    for y in floors: s.disc(*(axis(y)[0], y, axis(y)[1]), rad(y) - 1.5, ("polished_deepslate", "deepslate_tiles") if y != 30 else ("red_wool", "black_wool", "red_wool"))

    def stair(y, end, a):
        while y < end:
            cx, cz = axis(round(y))
            r = rad(round(y)) - 3.4
            for q in (0, 1, 2):
                x, z = round(cx + (r - q) * COS(a)), round(cz + (r - q) * SIN(a))
                for yy in range(1, 5):
                    if yy > 1 or "slab" not in s.get(x, math.floor(y) + yy, z): s.set(x, math.floor(y) + yy, z, "air")
                s.set(x, math.floor(y), z, "polished_deepslate_slab[type=" + ("bottom" if y % 1 < .5 else "top") + "]")
            a += .5 / max(2.5, r)
            y += .25
        return a
    turn = stair(4.0, H - 5, 0.0)
    for y in range(12, H - 6, 9):                                       # light shafts of lacrima inside
        (cx, cz), r = axis(y), rad(y) - 2
        for i in range(3): s.box(round(cx + r * COS(i * 2.1 + y)), y, round(cz + r * SIN(i * 2.1 + y)), round(cx + r * COS(i * 2.1 + y)), y + 2, round(cz + r * SIN(i * 2.1 + y)), "sea_lantern")
    s.box(-3, 5, 8, 3, 10, 30, "air"), s.box(-3, 4, 8, 3, 4, 34, ("polished_deepslate", "deepslate_tiles"))
    for q in (-1, 1): s.curve([(q * 5, 4, 24), (q * 6, 12, 23), (q * 3, 17, 22), (0, 18, 22)], "gold_block", 1.5, 1.1), s.set(q * 5, 5, 29, "soul_campfire[lit=true]"), s.set(q * 5, 4, 29, "polished_blackstone")
    for i in range(5): s.box(-8, 5, -6 + i * 2, -8, 8, -6 + i * 2, "iron_bars"), s.box(-10, 5, -7 + i * 2, -8, 5, -7 + i * 2, "iron_bars")
    cx, cz = (round(v) for v in axis(30))
    for i, c in enumerate(("white_concrete", "red_concrete", "white_concrete", "black_concrete")): s.box(cx - 5 + i * 3, 31, cz - 8, cx - 4 + i * 3, 34, cz - 8, c)
    # the crown: a platform of gold, the eyed sphere, spines of crystal, the golden spiral
    cx, cz = (round(v) for v in axis(H))
    for i in range(6): s.disc(cx, H - 6 + i, cz, 10 + i * 1.3, "gold_block" if i == 3 else ("polished_deepslate", "gray_terracotta"), 9.6 + i * .8)
    s.disc(cx, H, cz, 17, ("polished_deepslate", "deepslate_tiles")), s.disc(cx, H, cz, 17, "gold_block", 15.8)
    s.ball(cx, H + 13, cz, 14, ("green_stained_glass", "green_stained_glass", "lime_stained_glass", "emerald_block"), 12.8), s.ball(cx, H + 13, cz, 12.8, "air"), s.disc(cx, H, cz, 15, ("polished_deepslate", "deepslate_tiles"))
    s.disc(cx, H, cz, 6, "lime_stained_glass", 5), s.disc(cx, H, cz, 3, "emerald_block")
    for i in range(6):
        b = i * 1.047 + .5
        x, z = cx + 13.6 * COS(b), cz + 13.6 * SIN(b)
        s.ball(round(x), H + 15, round(z), 2.6, "red_stained_glass"), s.ball(round(x), H + 15, round(z), 1.4, "shroomlight")
        for q in (-1, 1): s.curve([(cx + 13.8 * COS(b + q * .1), H + 13, cz + 13.8 * SIN(b + q * .1)), (cx + 14 * COS(b + q * .26), H + 8, cz + 14 * SIN(b + q * .26))], "gold_block", .5)
        s.curve([(cx + 15 * COS(b + .5), H, cz + 15 * SIN(b + .5)), (cx + 24 * COS(b + .5), H + 14, cz + 24 * SIN(b + .5)), (cx + 21 * COS(b + .6), H + 34, cz + 21 * SIN(b + .6))], crystal, 2.4, .5)
    s.curve([(cx + 6 * (1 - i / 60) * COS(i * .42), H + 26 + i * .33, cz + 6 * (1 - i / 60) * SIN(i * .42)) for i in range(61)], "gold_block", 1.5, .6)
    s.box(cx - 2, H + 1, cz + 9, cx + 2, H + 5, cz + 15, "air")
    stair(H - 5.0, H + 1, turn)
    for y, (name, r) in floors.items():
        x, z = (round(v) for v in axis(y))
        s.box(x - 1, y, z - 1, x + 1, y, z + 1, "polished_deepslate" if y != 30 else "red_wool"), s.box(x - 1, y + 1, z - 1, x + 1, y + 4, z + 1, "air")
        s.set(x + 2, y + 1, z, "soul_lantern"), s.set(x + 2, y, z, "polished_deepslate"), s.place(name, x, y + 1, z, r)
    x, z = (round(v) for v in axis(88))
    s.person("council_watcher", x, 89, z + 1, 0), s.place("heaven_tower_summit", cx, H + 1, cz, 9)
    s.grove(7, lambda x, z: s.bigtree(x, z, "dead", 9, 5, .8), 10, [(0, 0, 26), (0, 36, 9)]), s.boulders(12, ("stone", "deepslate", "tuff"), keep=[(0, 0, 25), (0, 36, 8)])
    s.dock()
    return s


@site
def nirvana():
    """Nirvana: an ancient stone city on six colossal legs, terraces of empty houses climbing to the king's seat, and over it
    a column of light that is half white and half black."""
    s = Site("nirvana", "Nirvana", (108, 112), 124, 31)
    F, T = 44, ("tuff_bricks", "tuff", "polished_tuff", "tuff_bricks")
    OLD = BASE = ("stone_bricks", "stone_bricks", "tuff_bricks", "mossy_stone_bricks", "cracked_stone_bricks")
    for i in range(6):                                                  # legs like a beast's, banded, with splayed toes
        a = i * 1.047
        c, q = COS(a), SIN(a)
        s.curve([(34 * c, F - 12, 34 * q), (60 * c, F + 6, 60 * q), (80 * c, F + 4, 80 * q)], T, 7.5, 6.5), s.curve([(80 * c, F + 4, 80 * q), (88 * c, F - 20, 88 * q), (84 * c, -10, 84 * q)], T, 6.5, 5)
        s.ball(round(79 * c), F + 4, round(79 * q), 9.5, ("polished_tuff", "tuff_bricks")), s.disc(round(79 * c), F + 13, round(79 * q), 5, "chiseled_tuff_bricks"), s.disc(round(79 * c), F + 14, round(79 * q), 3, "purple_stained_glass" if i % 2 else "white_stained_glass"), s.disc(round(79 * c), F + 13, round(79 * q), 2, "sea_lantern")
        for h in (8, 18, 28): s.disc(round(88 * c - (28 - h) * .1 * c), h, round(88 * q - (28 - h) * .1 * q), 7.4, "chiseled_tuff", 5)
        for k in range(5):
            b = a + (k - 2) * .5
            s.curve([(84 * c, 2, 84 * q), (84 * c + 9 * COS(b), 1, 84 * q + 9 * SIN(b)), (84 * c + 13 * COS(b), s.y0 + 3, 84 * q + 13 * SIN(b))], "polished_tuff", 3, 1.6)
        s.cone(round(84 * c), s.y0, round(84 * q), 9, 26, "tuff")
    X, Z = s.XZ
    d, n = np.hypot(X, Z), s.fbm(16, 5)
    lay = s.strata(T, 8, 4)
    for y in range(F - 30, F + 1):                                      # the underside hangs like a torn-up hill
        r = 58 * np.clip(1 - ((F - y) / 31) ** 1.5, 0, 1) + n * 4 * (F - y > 1)
        m = d <= r
        s.a[y - s.y0][m] = lay(y)[m]
    step = [(58, 0), (45, 4), (33, 8), (22, 12)]                        # four terraces
    for r, h in step:
        for y in range(F + h - 3, F + h + 1): s.disc(0, y, 0, r, OLD if y < F + h else ("stone_bricks", "tuff_bricks", "polished_tuff", "mossy_stone_bricks"))
        moss = (s.fbm(14, r, 2) > .25) & (np.hypot(X, Z) < r - 1)
        s.a[F + h - s.y0][moss] = s.id("moss_block")
        for (x, z) in ((x, z) for x in range(-r, r + 1) for z in range(-r, r + 1)): s.ground.__setitem__((x, z), F + h) if math.hypot(x, z) <= r else None
        s.disc(0, F + h + 1, 0, r, "tuff_brick_wall", r - 1)
    for a in (0, 1, 2, 3):                                              # four stairways up the terraces, along the axes
        dx, dz = ((0, 1), (1, 0), (0, -1), (-1, 0))[a]
        for u in range(58, 12, -1):
            h = 0
            for rr, hh in step[1:]: h = max(h, min(hh, hh - 4 + max(0, min(4, rr + 4 - u)))) if u <= rr + 3 else h
            for v in range(-4, 5):
                x, z = dx * u + dz * v, dz * u + dx * v
                s.box(x, F + h + 1, z, x, F + h + 6, z, "air"), s.box(x, F + h - 2, z, x, F + h, z, "polished_tuff"), s.ground.__setitem__((x, z), F + h)
                if abs(v) == 4: s.set(x, F + h + 1, z, "tuff_brick_wall") if u % 6 else (s.box(x, F + h + 1, z, x, F + h + 3, z, "chiseled_tuff_bricks"), s.set(x, F + h + 4, z, "soul_lantern"))
    r = s.r
    for i in range(190):                                                # the empty city: domed, stepped and broken houses with dark doors
        a, u = i * 2.39996, 15 + 41 * math.sqrt((i + .5) / 190)
        x, z = round(u * COS(a)), round(u * SIN(a))
        if min(abs(x), abs(z)) < 9: continue
        base = max(h for rr, h in step if u <= rr)
        if any(abs(u - rr) < 3.2 for rr, _ in step): continue
        w, hh, y = 2 + i % 2, r.randint(5, 14), F + base
        OLD = (("stone_bricks", "tuff_bricks", "mossy_stone_bricks", "cracked_stone_bricks"), ("calcite", "calcite", "diorite", "polished_diorite"), ("mud_bricks", "packed_mud", "mud_bricks"), ("smooth_sandstone", "cut_sandstone", "sandstone"))[i * 7 % 4]
        if any(s.solid(x + p, y + 2, z + q) for p in range(-w - 1, w + 2) for q in range(-w - 1, w + 2)): continue
        broken = r.random() < .3
        for yy in range(y + 1, y + hh + 1):
            for p in range(-w, w + 1):
                for q in range(-w, w + 1):
                    if max(abs(p), abs(q)) == w and not (broken and yy > y + hh * .4 and r.random() < (yy - y) / hh * .8): s.set(x + p, yy, z + q, OLD)
        if not broken:
            s.box(x - w - 1, y + hh, z - w - 1, x + w + 1, y + hh, z + w + 1, "polished_tuff")
            if i % 3 == 0: s.ball(x, y + hh, z, w + .5, "tuff_bricks"), s.set(x, y + hh + w + 1, z, "chiseled_tuff")
            elif i % 3 == 1: [s.box(x - w + k, y + hh + k, z - w + k, x + w - k, y + hh + k, z + w - k, "tuff_bricks") for k in range(1, w + 1)]
            else: [s.set(x + p, y + hh + 1, z + q, "tuff_brick_wall") for p in range(-w - 1, w + 2) for q in range(-w - 1, w + 2) if max(abs(p), abs(q)) == w + 1 and (p + q) % 2]
        for p, q in ((w, 0), (-w, 0), (0, w), (0, -w)): s.set(x + p, y + hh - 1, z + q, "purple_stained_glass" if i % 2 else "white_stained_glass") if not broken and hh > 6 else None
        s.box(x, y + 1, z - w, x, y + 3, z + w, "air"), s.box(x - w, y + 4, z, x + w, y + 5, z, "air")
        if i % 7 == 0: s.set(x, y + 1, z, "soul_lantern")
    OLD = BASE
    s.cyl(0, F + 13, F + 40, 0, 14, "air")                              # the king's court: a ring of tall fins round the light
    for i, (rr, y) in enumerate(((13, F + 13), (11, F + 14), (9.5, F + 15))): s.disc(0, y, 0, rr, ("polished_tuff", "chiseled_tuff_bricks", "polished_tuff")[i])
    for i in range(12):
        a = i * TAU / 12 + .26
        s.curve([(17 * COS(a), F + 12, 17 * SIN(a)), (19 * COS(a), F + 24, 19 * SIN(a)), (15 * COS(a), F + 38, 15 * SIN(a)), (8 * COS(a), F + 46, 8 * SIN(a))], T, 2, .8)
        s.set(17 * COS(a), F + 20, 17 * SIN(a), "sea_lantern")
    s.disc(0, F + 46, 0, 9, "polished_tuff", 6.4), s.disc(0, F + 47, 0, 9, "gold_block", 8)
    for y in range(F + 34, s.top + 1):                                  # the light, two strands twisting round each other
        w = 3.6 + ((y - F - 34) / 46) ** 2 * 5
        for dx in range(-10, 11):
            for dz in range(-10, 11):
                q = math.hypot(dx, dz)
                if w - 1.3 < q <= w: s.set(dx, y, dz, "white_stained_glass" if SIN(math.atan2(dz, dx) + y * .12) > 0 else "black_stained_glass")
        s.set(2 * COS(y * .12), y, 2 * SIN(y * .12), "sea_lantern"), s.set(-2 * COS(y * .12), y, -2 * SIN(y * .12), "obsidian")
    for i in range(16):                                                 # vines and roots under the rim, old trees on top
        a = i * .39 + .1
        s.curve([(56 * COS(a), F - 1, 56 * SIN(a)), (57 * COS(a), F - 8, 57 * SIN(a)), (54 * COS(a), F - 14 - i % 5 * 3, 54 * SIN(a))], "mangrove_roots[waterlogged=false]", .9, .4)
    s.grove(12, lambda x, z: s.bigtree(x, z, "azalea", r.randint(7, 10), 4, .8), 14, [(0, 0, 24)], lambda x, z: min(abs(x), abs(z)) > 8, on=("moss_block",)), s.garden(("azure_bluet", "white_tulip"), .4)
    # a mooring at the south leg's foot and a long stair up to the south street
    s.box(-8, 1, 96, 8, 1, 108, "spruce_planks"), s.box(-8, 2, 96, 8, 6, 108, "air")
    for x in (-8, 8):
        for zz in (96, 108): s.box(x, s.y0, zz, x, 2, zz, "spruce_log"), s.set(x, 3, zz, "lantern")
    pts = []
    for i in range(F):                                                  # switchback on tall stone piers
        lap, k = divmod(i, 22)
        pts.append((-14 + k if lap % 2 == 0 else 7 - k, 1 + i, 92 if lap % 2 == 0 else 84))
    s.box(-16, 1, 90, -8, 1, 100, "spruce_planks"), s.box(-16, 2, 90, -8, 6, 100, "air")
    for x, y, z in pts:
        for q in range(-2, 3): s.set(x, y, z + q, "stone_bricks"), s.set(x, y - 1, z + q, OLD), s.box(x, y + 1, z + q, x, y + 5, z + q, "air")
        if x % 7 == 0: s.box(x, y + 1, z - 2, x, y + 1, z - 2, "stone_brick_wall"), s.set(x, y + 2, z - 2, "lantern")
        if x % 11 == 0: s.box(x, s.y0, z - 1, x, y - 2, z + 1, OLD)
    s.box(8, 22, 82, 13, 22, 94, OLD), s.box(8, 23, 82, 13, 28, 94, "air")
    s.box(-20, F, 82, -14, F, 86, OLD), s.box(-20, F + 1, 82, -14, F + 5, 86, "air")
    for zz in range(56, 87):
        for x in range(-19, -14): s.set(x, F, zz, OLD), s.box(x, F + 1, zz, x, F + 5, zz, "air"), s.set(x, F - 1, zz, "stone_bricks")
        for x in (-20, -14): s.set(x, F + 1, zz, "stone_brick_wall"), s.set(x, F, zz, "stone_bricks")
    s.box(-15, F + 1, 82, -14, F + 5, 86, "air"), s.box(-15, F, 82, -14, F, 86, OLD), s.box(-19, F + 1, 50, -15, F + 5, 60, "air"), s.box(-19, F, 50, -15, F, 58, "polished_tuff")
    for zz in (60, 72, 84): s.curve([(-17, F - 2, zz), (-17, F - 14, zz - 6), (-17, F - 20, 50)], T, 1.6)
    s.sea_ladder(0, 109, 1)
    s.place("nirvana_ruins", 0, F + 1, 52, 12), s.place("nirvana_core", 0, F + 16, 0, 9)
    s.box(-2, F + 1, 51, 2, F + 4, 53, "air")
    for k, zz in enumerate((13, 11, 9)): s.box(-2, F + 13 + k, zz, 2, F + 13 + k, zz + 1, "polished_tuff")
    return s


@site
def sky_labyrinth():
    """The preliminary's labyrinth: whole streets of Kingsbloom torn up and turned every way inside a giant globe in the sky."""
    s = Site("sky_labyrinth", "The Sky Labyrinth", 66, 200, 37)
    s.isle(34, 3, 16, .25, hills=[(-16, -14, 16, 12, .5)], flats=[(0, 6, 15, 4)], stacks=7, top=("grass_block", "moss_block", "grass_block"))
    M, R, r = 130, 46, s.r
    s.disc(0, 4, 6, 14, ("stone_bricks", "polished_andesite", "stone_bricks")), s.disc(0, 4, 6, 14, "gold_block", 13), s.disc(0, 4, 6, 9, "polished_deepslate", 8)
    for i in range(12): s.box(13 * COS(i * .524), 5, 6 + 13 * SIN(i * .524), 13 * COS(i * .524), 8 + i % 2 * 3, 6 + 13 * SIN(i * .524), "quartz_pillar") if i != 3 else None
    for i in range(12): s.set(13 * COS(i * .524), 9 + i % 2 * 3, 6 + 13 * SIN(i * .524), "sea_lantern") if i != 3 else None
    for k, (tilt, turn) in enumerate(((0, 0), (1.05, .4), (-1.05, 1.1), (1.57, 0))):   # an armillary globe with beads of light
        for i in range(620):
            a = i * TAU / 620
            x, y, z = (R + 6) * COS(a), (R + 6) * SIN(a) * SIN(tilt), (R + 6) * SIN(a) * COS(tilt)
            x, z = x * COS(turn) - z * SIN(turn), x * SIN(turn) + z * COS(turn)
            for q, b in ((1, "gold_block"), (.975, "polished_blackstone"), (1.022, "gold_block" if i % 4 else "sea_lantern")): s.set(x * q, M + y * q, z * q, b)
        for i in range(8):
            a = i * TAU / 8 + .2
            x, y, z = (R + 6) * COS(a), (R + 6) * SIN(a) * SIN(tilt), (R + 6) * SIN(a) * COS(tilt)
            s.ball(x * COS(turn) - z * SIN(turn), round(M + y), x * SIN(turn) + z * COS(turn), 2.2, "gold_block" if i % 2 else "light_blue_stained_glass")
    X, Z = s.XZ                                                         # the main street floats on a slab of torn-up ground
    n = s.fbm(12, 8)
    for y in range(M - 16, M):
        m = np.hypot(X, Z) < 33 * np.clip(1 - ((M - 1 - y) / 16) ** 1.4, 0, 1) + n * 3 * (y < M - 2)
        s.a[y - s.y0][m] = s.patches(("stone_bricks", "polished_andesite", "stone_bricks") if y == M - 1 else ("dirt", "coarse_dirt", "stone", "deepslate"), 7, y)[m]
    W, inside = 5, lambda c: math.hypot(c[0] * 5, c[1] * 5) <= 29
    cells = {(i, j) for i in range(-6, 7) for j in range(-6, 7) if inside((i, j))}
    skins = [("white_terracotta", "dark_oak_log"), ("yellow_terracotta", "spruce_log"), ("bricks", "stone_bricks"), ("orange_terracotta", "dark_oak_log"), ("light_gray_terracotta", "spruce_log"), ("pink_terracotta", "stripped_dark_oak_log")]
    look = {}
    for x in range(-33, 34):                                            # its walls are house fronts
        for z in range(-33, 34):
            if math.hypot(x, z) > 32: continue
            k = look.setdefault((x // 7, z // 7), r.choice(skins))
            top = 6 + (x // 7 * 5 + z // 7 * 3) % 4
            for y in range(M, M + top): s.set(x, y, z, k[1] if x % 7 in (0,) or z % 7 in (0,) or y == M + top - 1 else "yellow_stained_glass" if y - M in (3, 4) and (x % 7 in (3, 4) or z % 7 in (3, 4)) else k[0])
            s.set(x, M + top, z, ("brick_slab", "dark_oak_slab", "deepslate_tile_slab")[(x // 7 + z // 7) % 3])
    for i, j in cells: s.box(i * W - 1, M, j * W - 1, i * W + 1, M + 12, j * W + 1, "air")
    seen, stack = {(0, 5)}, [(0, 5)]
    while stack:
        i, j = stack[-1]
        nxt = [(i + a, j + b, a, b) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)) if (i + a, j + b) in cells and (i + a, j + b) not in seen]
        if not nxt: stack.pop(); continue
        p, q, a, b = r.choice(nxt)
        for u in (2, 3): s.box(i * W + a * u - abs(b), M, j * W + b * u - abs(a), i * W + a * u + abs(b), M + 12, j * W + b * u + abs(a), "air")
        seen.add((p, q)), stack.append((p, q))
    for i, j in sorted(cells):
        if (i * 2 + j) % 5 == 0: s.box(i * W + 1, M, j * W + 1, i * W + 1, M + 2, j * W + 1, "dark_oak_fence"), s.set(i * W + 1, M + 3, j * W + 1, "lantern")

    def house(c, up, side, w, d, h, wall, post, roof):                  # a house whose "up" points anywhere
        fwd = np.cross(up, side)
        P = lambda a, b, e: tuple(int(v) for v in np.array(c) + np.array(side) * a + np.array(up) * b + np.array(fwd) * e)
        for a in range(-w, w + 1):
            for e in range(-d, d + 1):
                s.set(*P(a, -1, e), "stone_bricks"), s.set(*P(a, -2, e), "dirt") if abs(a) < w and abs(e) < d else None
                for b in range(h):
                    if abs(a) == w or abs(e) == d:
                        s.set(*P(a, b, e), post if abs(a) == w and abs(e) == d or b == h - 1 or b == h // 2 else "yellow_stained_glass" if b % (h // 2 + 1) in (1, 2) and (a % 3 == 1 or e % 3 == 1) else wall)
                    else: s.set(*P(a, b, e), "air" if b else "oak_planks")
        for k in range(w + 2):
            for e in range(-d - 1, d + 2):
                for a in range(-w - 1 + k, w + 2 - k): s.set(*P(a, h + k, e), roof if abs(a) == w + 1 - k or abs(e) == d + 1 else wall if abs(e) == d else "air")
        s.set(*P(0, 1, 0), "sea_lantern"), [s.set(*P(w - 1, h + b, d - 1), "bricks") for b in range(w + 3)]
    axes = [(1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1), (0, -1, 0), (0, 1, 0)]
    done = []
    for i in range(420):
        a, b = i * 2.39996, math.asin(max(-1, min(1, 1 - 2 * (i % 60 + .5) / 60)))
        q = 31 + (i * 7) % 9
        c = np.array([round(q * COS(a) * COS(b)), round(M + q * SIN(b)), round(q * SIN(a) * COS(b))])
        if abs(c[1] - M) < 15 and math.hypot(c[0], c[2]) < 44 or any(np.abs(c - o).max() < 13 for o in done) or math.hypot(c[0], c[2] - 38) < 9: continue
        done.append(c)
        up = axes[len(done) % 5]
        side = next(v for v in axes[(len(done) * 3) % 4:] + axes if not np.dot(v, up))
        k = skins[len(done) % 6]
        house(c, up, side, 2 + len(done) % 2, 3, 6 + len(done) % 3 * 2, k[0], k[1], ("bricks", "dark_oak_planks", "deepslate_tiles", "dark_prismarine")[len(done) % 4])
        if len(done) % 3 == 0: s.blob(c[0] - up[0] * 4, c[1] - up[1] * 4, c[2] - up[2] * 4, 4.2, ("stone", "dirt", "coarse_dirt"), .9, .3)
    for i in range(9):                                                  # bridges and stairs that lead nowhere
        a = i * .7
        p, q = (24 * COS(a), M - 20 + i * 5, 24 * SIN(a)), (30 * COS(a + 1.2), M - 14 + i * 5, 30 * SIN(a + 1.2))
        if abs(p[1] - M) > 9 and abs(q[1] - M) > 9: s.curve([p, ((p[0] + q[0]) / 2, max(p[1], q[1]) + 4, (p[2] + q[2]) / 2), q], ("stone_bricks", "stone_bricks", "mossy_stone_bricks"), 1.2)
    for y in range(4, M):                                               # the way up: a lift of water in a glass column, bound with gold
        s.walls(-1, y, 37, 1, y, 39, "light_blue_stained_glass" if y % 12 else "gold_block"), s.set(0, y, 38, "water")
        if y % 12 == 0: s.set(-2, y, 38, "sea_lantern"), s.set(2, y, 38, "sea_lantern")
    s.box(-4, s.y0, 34, 4, 3, 42, ("stone_bricks", "stone_bricks", "mossy_stone_bricks")), s.box(-4, 4, 34, 4, 9, 36, "air")
    for z in range(18, 37):
        for x in range(-2, 3): s.set(x, 4 if z < 35 else 3, z, "stone_bricks"), s.box(x, s.y0 if z % 6 == 0 else 2, z, x, 3, z, "stone_bricks"), s.box(x, 5 if z < 35 else 4, z, x, 9, z, "air")
    s.box(-1, 3, 37, 1, 3, 39, "stone_bricks"), s.set(0, 3, 38, "soul_sand"), s.box(0, 4, 37, 0, 5, 37, "air"), s.set(0, 4, 37, "oak_sign[rotation=8]"), s.set(0, 5, 37, "oak_sign[rotation=8]")
    s.box(-2, M - 1, 27, 2, M - 1, 41, "polished_andesite"), s.box(-2, M, 27, 2, M + 9, 41, "air"), s.box(0, M - 3, 38, 0, M - 1, 38, "water")
    for z in range(33, 42): [s.set(q * 3, M - 1, z, "stone_bricks") or s.set(q * 3, M, z, "stone_brick_wall") for q in (-1, 1)]
    s.box(-3, M - 1, 42, 3, M - 1, 42, "stone_bricks"), s.box(-3, M, 42, 3, M, 42, "stone_brick_wall")
    for q in (-3, 3): s.set(q, M + 1, 33, "lantern"), s.set(q, M + 1, 42, "lantern")
    s.place("sky_labyrinth", 0, M, 34, 10)
    s.grove(5, lambda x, z: s.bigtree(x, z, "cherry", 9, 5, .9), 9, [(0, 6, 18), (0, 30, 9)]), s.garden(("pink_tulip", "white_tulip", "azure_bluet"))
    s.sea_ladder(0, 43, 3), s.box(-4, 3, 40, 4, 3, 42, "stone_bricks"), s.box(-4, 4, 40, 4, 7, 42, "air")
    return s


@site
def eclipse_gate():
    """The Eclipse Gate: a colossal clockwork double door between two dragon-crested towers, over a plaza inlaid like a sundial."""
    s = Site("eclipse_gate", "The Eclipse Gate", (84, 80), 92, 27)
    s.isle(60, 4, 12, .16, hills=[(-44, -30, 20, 20, .5), (46, -28, 18, 16, .5)], flats=[(0, 6, 42, 4), (-34, -44, 34, -16, 4)], stacks=9)
    for y, r, b in ((4, 42, ("polished_andesite", "stone_bricks", "smooth_stone", "polished_andesite")),): s.disc(0, y, 6, r, b)
    for r0, b in ((41, "polished_deepslate"), (33, "gold_block"), (32, "polished_deepslate"), (22, "polished_deepslate"), (12, "gold_block"), (11, "polished_deepslate")): s.disc(0, 4, 6, r0, b, r0 - 1)
    for i in range(24):
        a = i * TAU / 24
        s.line((13 * COS(a), 4, 6 + 13 * SIN(a)), ((21 if i % 2 else 31) * COS(a), 4, 6 + (21 if i % 2 else 31) * SIN(a)), "polished_deepslate" if i % 2 else "gold_block")
        if i % 2 == 0: s.disc(round(27 * COS(a + .13)), 4, round(6 + 27 * SIN(a + .13)), 2, ("blue_glazed_terracotta", "orange_glazed_terracotta")[i // 2 % 2])
    for dx in range(-9, 10):                                            # the sun and the moon in the middle, one biting the other
        for dz in range(-9, 10):
            d = math.hypot(dx, dz)
            if d <= 9: s.set(dx, 4, 6 + dz, "blue_concrete" if math.hypot(dx + 4, dz) < 7 else ("yellow_concrete" if d < 7 or round(math.atan2(dz, dx) * 5) % 2 else "orange_concrete"))
    G = -30
    # steps, then the gate itself: leaves 40 wide and 58 tall
    for i in range(4): s.box(-32 + i, 5 + i, G - 8 + i, 32 - i, 5 + i, G + 14 - i * 2, "polished_blackstone_bricks" if i % 2 else "polished_deepslate")
    s.box(-24, 9, G - 5, 24, 74, G + 2, "deepslate_tiles"), s.box(-21, 9, G - 4, 21, 66, G + 3, ("polished_deepslate", "polished_deepslate", "deepslate_bricks"))
    for y in range(9, 67):                                              # an arched head
        t = max(0, (y - 46) / 20)
        w = 21 * math.sqrt(max(0, 1 - t * t))
        for x in range(-24, 25):
            if abs(x) > w: s.box(x, y, G + 3, x, y, G + 5, "polished_blackstone_bricks" if abs(x) - w > 2 else "gold_block")
    s.box(0, 9, G + 4, 0, 66, G + 4, "gold_block")
    for y in range(12, 60, 8): s.box(-20, y, G + 4, 20, y, G + 4, "waxed_cut_copper" if y % 16 else "gold_block")

    def gear(cx, cy, R, z, b, teeth, hub="gold_block"):
        for dx in range(-R - 2, R + 3):
            for dy in range(-R - 2, R + 3):
                d, t = math.hypot(dx, dy), math.atan2(dy, dx)
                if d <= R and (d > R - 2.2 or d < 2.2 or abs(SIN(t * 2.5)) * d < 1.1) or R < d <= R + 1.8 and COS(t * teeth) > .1: s.set(cx + dx, cy + dy, z, hub if d < 2 else b)
    for q in (-1, 1):
        for cy, cx, R, b, n in ((18, 10, 6, "waxed_copper_block", 10), (34, 11, 7, "gold_block", 12), (50, 9, 6, "waxed_copper_block", 10), (26, 3, 1, "gold_block", 5), (27, 18, 1, "gold_block", 5), (43, 18, 1, "gold_block", 5)): gear(q * cx, cy, R, G + 5, b, n)
        s.box(q * 2, 22, G + 5, q * 3, 26, G + 6, "gold_block")
    for q in (-1, 1):                                                   # towers with a stone dragon's head each
        x = q * 30
        s.box(x - 6, 5, G - 8, x + 6, 70, G + 5, ("polished_blackstone_bricks", "polished_blackstone_bricks", "deepslate_bricks"))
        for y in range(5, 71):
            for c, d in ((-6, -8), (6, -8), (-6, 5), (6, 5)): s.set(x + c, y, G + d, "polished_blackstone"), s.set(x + c + (1 if c > 0 else -1), y, G + d, "polished_blackstone") if y < 12 or y % 16 < 2 else None
            if y % 16 < 2: s.walls(x - 7, y, G - 9, x + 7, y, G + 6, "gold_block" if y % 16 else "polished_blackstone")
            if y % 16 in (6, 7, 8, 9, 10): s.box(x - 1, y, G + 5, x + 1, y, G + 5, "orange_stained_glass" if q > 0 else "blue_stained_glass"), s.box(x - 1, y, G + 4, x + 1, y, G + 4, "shroomlight" if q > 0 else "sea_lantern")
        s.box(x - 8, 71, G - 10, x + 8, 72, G + 7, "polished_blackstone")
        for i in range(15): s.box(x - 7 + i // 2, 73 + i, G - 9 + i // 2, x + 7 - i // 2, 73 + i, G + 6 - i // 2, "deepslate_tiles" if i % 5 else "gold_block")
        s.box(x, 88, G - 2, x, 91, G - 2, "gold_block")
        s.curve([(x, 60, G + 5), (x, 63, G + 11), (x, 60, G + 16)], "polished_andesite", 3.2, 2.2), s.curve([(x, 58, G + 6), (x, 58, G + 13)], "andesite", 1.6, .8)
        for w in (-1, 1): s.curve([(x + w * 2, 64, G + 9), (x + w * 4, 68, G + 5), (x + w * 4, 71, G + 3)], "bone_block", 1.1, .4), s.set(x + w * 2, 63, G + 14, "shroomlight" if q > 0 else "sea_lantern")
    # the great dial on top of the door
    cy = 74
    for dx in range(-16, 17):
        for dy in range(-16, 17):
            d, t = math.hypot(dx, dy), math.atan2(dy, dx)
            if d > 16: continue
            b = "gold_block" if d > 14.4 or 9.4 < d <= 10.4 else ("polished_blackstone" if (t * 12 / TAU + .5) % 1 > .22 else "sea_lantern") if d > 10.4 else "blue_concrete" if dx < 0 else "orange_concrete"
            if d <= 9.4 and dx < 0 and (dx * 7 + dy * 11) % 23 == 0: b = "sea_lantern"
            if d <= 9.4 and dx >= 0 and round(t * 6) % 2 == 0 and d > 5: b = "yellow_concrete"
            for z in range(-3, 4 + (d > 14.4)): s.set(dx, cy + dy, G + z, b if z >= 3 else "polished_deepslate")
    for a, L in ((1.1, 9), (2.5, 12)): s.curve([(0, cy, G + 5), (L * COS(a), cy + L * SIN(a), G + 5)], "polished_blackstone", .9, .4)
    s.ball(0, cy, G + 5, 1.6, "gold_block")
    for i in range(18):                                                 # a colonnade round the plaza, broken by the road
        a = -.42 + i * (math.pi + .84) / 17
        x, z = round(38 * COS(a)), round(6 + 38 * SIN(a))
        if abs(x) < 6: continue
        s.box(x - 1, 5, z - 1, x + 1, 5, z + 1, "smooth_quartz"), s.box(x, 6, z, x, 15, z, "quartz_pillar"), s.box(x - 1, 16, z - 1, x + 1, 16, z + 1, "chiseled_quartz_block"), s.set(x, 17, z, "sea_lantern"), s.set(x, 18, z, "gold_block")
        a2 = -.42 + (i + 1) * (math.pi + .84) / 17
        if i < 17 and abs(38 * COS(a2)) >= 6: s.curve([(x, 16, z), ((x + 38 * COS(a2)) / 2, 17.4, (z + 6 + 38 * SIN(a2)) / 2), (38 * COS(a2), 16, 6 + 38 * SIN(a2))], "smooth_quartz", .5)
    s.path([(0, 46), (0, 66)], "polished_andesite", 3)
    s.place("eclipse_gate_plaza", 0, 5, 6, 16)
    s.grove(12, lambda x, z: s.bigtree(x, z, "cherry", s.r.randint(9, 13), 6, 1), 9, [(0, 6, 46), (0, 60, 9), (-30, -33, 12), (30, -33, 12)]), s.grove(6, lambda x, z: s.bigtree(x, z, "oak", 12, 6), 10, [(0, 6, 46), (0, 60, 9), (-30, -33, 12), (30, -33, 12)])
    s.garden(("pink_tulip", "poppy", "allium", "white_tulip")), s.boulders(6, keep=[(0, 6, 46)])
    s.dock()
    return s


@site
def sun_village():
    """A village built for giants, everything many times too big and frozen solid: huts like cathedrals, mugs like towers,
    giants caught mid-stride, and the Eternal Flame's huge bowl gone out."""
    s = Site("sun_village", "Emberhearth", (122, 118), 92, 39)
    s.isle(96, 4, 17, .16, hills=[(-70, -50, 30, 34, .6), (66, -56, 32, 38, .6), (-78, 34, 20, 18, .5), (80, 30, 18, 16, .5)], flats=[(-60, -58, 60, 34, 4), (0, 56, 26, 4)],
           top=("snow_block", "packed_ice", "snow_block", "grass_block[snowy=true]", "snow_block"), under="packed_ice", rock=("stone", "packed_ice", "stone", "andesite"), beach=("snow_block", "packed_ice"), steep=4, stacks=12, reef=.5)
    ICE, r = ("packed_ice", "blue_ice", "light_blue_stained_glass", "packed_ice"), s.r

    def giant_hut(x, z, w, d, hh, face="s"):
        y = 4
        s.box(x - w - 2, -4, z - d - 2, x + w + 2, y, z + d + 2, ("cobblestone", "stone", "andesite")), s.box(x - w, y, z - d, x + w, y, z + d, "spruce_planks"), s.box(x - w, y + 1, z - d, x + w, y + hh, z + d, "air")
        for t in (0, 1, 2):                                             # walls three thick, each plank three blocks wide
            for yy in range(y + 1, y + hh + 1):
                for q in range(-w + t, w - t + 1): [s.set(x + q, yy, zz, "spruce_planks" if (q // 4) % 2 else "oak_planks") for zz in (z - d + t, z + d - t)]
                for q in range(-d + t, d - t + 1): [s.set(xx, yy, z + q, "spruce_planks" if (q // 4) % 2 else "oak_planks") for xx in (x - w + t, x + w - t)]
        for qx in (-1, 1):
            for qz in (-1, 0, 1): s.cyl(x + qx * w, y + 1, y + hh + 4, z + qz * d, 2.6, "spruce_log"), s.disc(x + qx * w, y + hh + 5, z + qz * d, 1.6, "stripped_spruce_log")
        for yy in (y + hh // 2, y + hh): s.walls(x - w - 1, yy, z - d - 1, x + w + 1, yy + 1, z + d + 1, "dark_oak_planks")
        for i in range(w + 5):                                          # a roof of logs two thick with crossed ends, thick with snow
            for zz in range(z - d - 4, z + d + 5):
                for q in (-1, 1): s.box(x + q * (w + 4 - i), y + hh + 1 + i, zz, x + q * (w + 4 - i), y + hh + 2 + i, zz, "stripped_spruce_wood" if (zz // 3) % 2 else "spruce_wood"), s.set(x + q * (w + 4 - i), y + hh + 3 + i, zz, "snow_block" if s.r.random() < .85 else "packed_ice")
            for zz in (z - d, z + d): s.box(x - w - 3 + i, y + hh + 1 + i, zz, x + w + 3 - i, y + hh + 1 + i, zz, "oak_planks") if i < w + 3 else None
        for zz in (z - d - 4, z + d + 4): [s.curve([(x, y + hh + w + 4, zz), (x + q * 6, y + hh + w + 11, zz)], "dark_oak_wood", 1.3) for q in (-1, 1)]
        s.box(x - 4, y + 1, z + d - 3, x + 4, y + hh - 5, z + d + 2, "air"), s.box(x - 4, y, z + d - 2, x + 4, y, z + d + 2, "spruce_planks")
        for q in (-6, 6): s.box(x + q - 1, y + 1, z + d + 1, x + q + 1, y + hh - 4, z + d + 1, "dark_oak_log")
        for q in (-1, 1):                                               # round windows
            for zz in range(-d + 8, d - 6, 12):
                for a in range(-3, 4):
                    for b in range(-3, 4):
                        if math.hypot(a, b) < 3.4: [s.set(x + q * (w - t), y + hh // 2 + 6 + a, z + zz + b, "light_blue_stained_glass" if t == 1 else "air") for t in (0, 1, 2)]
        for i in range(w * 14):                                         # the ice that swallowed it: spikes and sheets climbing the walls
            u = r.uniform(0, TAU)
            px, pz = x + (w + 3) * max(-1, min(1, 1.4 * COS(u))), z + (d + 3) * max(-1, min(1, 1.4 * SIN(u)))
            if pz > z + d and abs(px - x) < 8: continue
            t = 2 + hh * .9 * r.random() ** 2.2
            s.curve([(px, 3, pz), (px + (x - px) * .03, y + t, pz + (z - pz) * .03)], ICE, 1.6 if t > 8 else 1.1, .4, "free")
        for q in range(-w - 4, w + 5, 2): s.box(x + q, y + hh - 1 - r.randint(1, 5) + max(0, w + 4 - abs(q)), z + d + 4, x + q, y + hh + max(0, w + 4 - abs(q)), z + d + 4, "packed_ice")
        for zz in range(z - d + 8, z + d - 4, 10): s.box(x, y + hh - 2, zz, x, y + hh + 6, zz, "chain"), s.ball(x, y + hh - 4, zz, 2, "light_blue_stained_glass"), s.set(x, y + hh - 4, zz, "sea_lantern")
    giant_hut(0, -46, 20, 18, 28), giant_hut(-54, -6, 14, 14, 20), giant_hut(54, -10, 14, 14, 20)
    # in the hall: a table, a bench and a mug for giants
    s.box(-8, 14, -56, 8, 15, -44, "dark_oak_planks")
    for x in (-7, 7):
        for z in (-55, -45): s.box(x - 1, 5, z - 1, x + 1, 13, z + 1, "dark_oak_log")
    s.tube(4, 16, 21, -50, 3, "stripped_spruce_wood"), s.disc(4, 20, -50, 2, "packed_ice"), s.curve([(7, 17, -50), (9, 18, -50), (9, 20, -50), (7, 21, -50)], "stripped_spruce_wood", .6)

    def giant(x, z, turn, skin, hair, arm):                             # a giant frozen in the middle of a step
        c, q = COS(turn), SIN(turn)
        P = lambda a, y, b: (x + a * c - b * q, 4 + y, z + a * q + b * c)
        for w, st in ((-1, 5), (1, -4)): s.curve([P(w * 3, 0, st), P(w * 3, 7, st * .6 + 1), P(w * 2, 15, 0)], "brown_terracotta", 2.4, 2.6), s.curve([P(w * 3, 1, st), P(w * 3, 1, st + 3)], "dark_oak_wood", 2)
        s.curve([P(0, 15, 0), P(0, 22, 0), P(0, 29, 1)], "orange_terracotta", 5, 5.6), s.curve([P(0, 17, 0), P(0, 18, 0)], "dark_oak_planks", 5.6)
        for w in (-1, 1): s.curve([P(w * 6, 29, 1), P(w * 10, 24 + (8 if w == arm else 0), 3), P(w * 10, 19 + (22 if w == arm else 0), 7)], skin, 2.2, 1.7)
        s.ball(*(round(v) for v in P(0, 38, 2)), 4.6, skin), s.blob(*P(0, 41, 0), 5, hair, .8, .2), s.blob(*P(0, 34, 6), 3, hair, 1.2, .2)
        for w in (-1, 1): s.set(*P(w * 2, 39, 6.4), "light_blue_stained_glass")
        for i in range(130):
            u, v = r.uniform(0, TAU), r.random() ** 2 * 34
            s.curve([(x + (8 + r.random()) * COS(u), 4, z + (8 + r.random()) * SIN(u)), (x + (7 - v * .05) * COS(u), 5 + v, z + (7 - v * .05) * SIN(u))], ICE, .9, .4, "free") if i % 3 == 0 else None
    giant(-30, 20, .5, "terracotta", ("red_terracotta", "brown_wool"), 1), giant(32, 14, -.8, "terracotta", ("black_terracotta", "brown_terracotta"), -1), giant(-14, -16, 2.6, "white_terracotta", ("orange_wool", "yellow_terracotta"), 1)
    # the Eternal Flame's bowl on a stepped altar, one ember still red under the ice
    A = 56
    for i in range(8): s.disc(0, 5 + i, A, 24 - i * 1.6, ("polished_andesite", "stone_bricks", "polished_andesite", "packed_ice"))
    for i in range(12): s.disc(0, 13 + i, A, 6 + max(0, i - 3) * 1.15, ("polished_deepslate", "deepslate_tiles"), -1), s.disc(0, 13 + i, A, 4 + max(0, i - 3) * 1.15, "packed_ice" if i < 8 else "air") if i > 4 else None
    s.disc(0, 25, A, 16.4, "gold_block", 13.6), s.disc(0, 24, A, 15.6, "gold_block", 13), s.disc(0, 20, A, 9, ("magma_block", "magma_block", "packed_ice", "blue_ice"), -1), s.disc(0, 21, A, 8, ("light_blue_stained_glass", "packed_ice", "light_blue_stained_glass")), s.ball(0, 21, A, 2.4, "shroomlight"), s.ball(0, 21, A, 3.4, "orange_stained_glass", 2.4)
    for i in range(9):                                                  # flames caught in ice
        a = i * .7
        s.curve([(6 * COS(a), 21, A + 6 * SIN(a)), (8 * COS(a + .3), 28, A + 8 * SIN(a + .3)), (3 * COS(a + .9), 36 + i % 3 * 5, A + 3 * SIN(a + .9))], ("light_blue_stained_glass", "blue_ice", "light_blue_stained_glass", "packed_ice"), 2.2, .5)
    for i in range(8):
        a = i * TAU / 8 + .39
        s.curve([(22 * COS(a), 5, A + 22 * SIN(a)), (23 * COS(a), 14, A + 23 * SIN(a)), (18 * COS(a), 20, A + 18 * SIN(a))], ("polished_andesite", "stone"), 1.8, 1), s.set(17 * COS(a), 21, A + 17 * SIN(a), "sea_lantern")
    for i in range(9): s.box(-4, 4 + i, A - 27 + i, 4, 4 + i, A - 26 + i * 1 + 6, "stone_bricks") if i else None, s.box(-4, 5 + i, A - 27 + i, 4, 12 + i, A - 26 + i, "air")
    for x, z in ((-40, 28), (40, 30), (-22, -26), (24, -24), (-12, 26), (14, 28)): s.curve([(x, 4, z), (x + 2, 11, z - 1), (x - 1, 18 + abs(x) % 7, z)], ICE, 2.6, .5), s.set(x, 5, z, "sea_lantern")
    keep = [(0, 56, 30), (0, -46, 32), (-54, -6, 25), (54, -10, 25), (0, 8, 46), (-30, 96, 9)]
    s.grove(40, lambda x, z: s.fir(x, z, r.randint(22, 34), snow=True), 9, keep), s.boulders(14, ("stone", "packed_ice", "snow_block"), (2, 5), keep)
    s.place("sun_village_hall", 0, 5, -38, 12), s.place("sun_village_square", 0, 5, 4, 14), s.place("eternal_flame_altar", 0, 13, 45, 9), s.person("forest_saint", 4, 5, 8, 180)
    s.dock(x=-30)
    return s


@site
def tenrou_airship():
    """The dark guild's airship: a dark boat-like hull under an arched roof like a boat turned over, two long prows with
    monstrous heads, a tower at the back, and glowing glyphs under it (wiki: Grimoire Heart Airship)."""
    s = Site("tenrou_airship", "The Dark Guild's Airship", (62, 92), 118, 47)
    D, X, Z = 46, *s.XZ
    dark, L = ("polished_blackstone_bricks", "polished_blackstone_bricks", "black_terracotta", "blackstone"), 66.0
    W = 19 * np.sqrt(np.clip(1 - np.where(Z > 0, (Z / L) ** 2, (Z / (L * 1.05)) ** 4), 0, 1))
    for y in range(D - 20, D + 1):
        t = (D - y) / 21
        k = W * math.sqrt(max(0, 1 - t * t))
        m = (np.abs(X) <= k) & (W > 1.5)
        edge = m & ((np.abs(X) > k - 2.2) | (y < D - 17))
        ribs = edge & (Z.astype(int) % 11 == 0)
        s.a[y - s.y0][m & ~edge] = s.id("dark_oak_planks") if y in (D, D - 9) else s.id("air")
        s.a[y - s.y0][edge] = s.patches(dark, 6, y)[edge]
        s.a[y - s.y0][ribs] = s.id("polished_deepslate")
        if y in (D - 5, D - 13):
            for x, z in zip(X[edge].astype(int), Z[edge].astype(int)):
                if z % 11 in (4, 5, 6) and abs(x) > 4: s.set(x, y, z, "red_stained_glass"), s.set(x, y + 1, z, "red_stained_glass")
    deck = np.abs(X) <= W - 1
    s.a[D - s.y0][deck & (W > 1.5)] = s.patches(("dark_oak_planks", "spruce_planks", "dark_oak_planks"), 5, 3)[deck & (W > 1.5)]
    for z in range(-64, 65):
        w = float(W[z + s.hz, s.hx])
        if w > 3:
            for q in (-1, 1): s.box(q * math.floor(w), D + 1, z, q * math.floor(w), D + 2, z, "polished_blackstone_wall" if z % 6 else "polished_blackstone"), s.set(q * math.floor(w), D + 3, z, "soul_lantern") if z % 12 == 0 else None
        s.curve([(0, D - 20, z), (0, D - 22, z)], "polished_blackstone", 1.1) if z % 2 == 0 and abs(z) < 58 else None
        if -62 <= z <= 6:                                               # the overturned boat over the rear, keel up, with spines
            for y in range(D + 13, D + 31):
                k = (w + 2) * math.sqrt(max(0, 1 - ((y - D - 13) / 17.5) ** 2))
                for x in range(-math.ceil(k), math.ceil(k) + 1):
                    if abs(x) > k - 2 or y > D + 28: s.set(x, y, z, "polished_blackstone" if z % 10 == 0 else ("deepslate_tiles", "deepslate_tiles", "cracked_deepslate_tiles"))
            if z % 10 == 0:
                for q in (-1, 1): s.curve([(q * (w - 1), D, z), (q * (w + 1), D + 7, z), (q * (w + 1), D + 14, z)], "polished_blackstone", 1.4), s.set(q * (w - 1), D + 8, z, "soul_lantern")
                s.curve([(0, D + 30, z), (0, D + 36, z - 4)], "polished_deepslate", 1.8, .5)
    for q in (-1, 1):                                                   # twin serpent prows
        neck = [(q * 12, D - 6, 24), (q * 20, D - 7, 46), (q * 24, D + 1, 66), (q * 22, D + 11, 76)]
        s.curve(neck, dark, 5, 3.4)
        for i in range(9): s.curve([(q * (13 + i * 1.3), D - 3 + max(0, i - 5) * 3, 26 + i * 5.4), (q * (14 + i * 1.3), D + 2 + max(0, i - 5) * 3, 24 + i * 5.4)], "bone_block", .9, .4)
        h = (q * 22, D + 14, 80)
        s.blob(*h, 5.6, "polished_blackstone", .8, .1, only=None), s.curve([(h[0], h[1] + 1, h[2]), (h[0], h[1], h[2] + 9)], "polished_blackstone", 3.6, 2), s.curve([(h[0], h[1] - 4, h[2]), (h[0], h[1] - 6, h[2] + 8)], "blackstone", 2, 1.1)
        for e in (-1, 1): s.ball(h[0] + e * 4, h[1] + 2, h[2] + 3, 1.2, "red_stained_glass"), s.set(h[0] + e * 3, h[1] + 2, h[2] + 3, "shroomlight"), s.curve([(h[0] + e * 3, h[1] + 4, h[2] - 1), (h[0] + e * 6, h[1] + 11, h[2] - 5), (h[0] + e * 5, h[1] + 15, h[2] - 12)], "bone_block", 1.4, .4)
        for i in range(5): s.set(h[0] + (i % 2) * 2 - 1, h[1] - 2, h[2] + 4 + i, "bone_block")
        for k in range(3):                                              # bat-ribbed fins with torn cloth
            root = (q * 18, D - 4 + k * 3, 14 - k * 18)
            tips = [(q * (46 - k * 5), D + 14 - j * 9 + k * 4, root[2] - 4 - j * 9) for j in range(3)]
            for a, b in zip(tips, tips[1:]):
                for u in np.linspace(0, 1, 26):
                    e = [a[i] + (b[i] - a[i]) * u for i in range(3)]
                    e = [e[i] + (root[i] - e[i]) * .16 * SIN(u * math.pi) for i in range(3)]
                    s.line(root, e, ("gray_wool", "gray_wool", "black_wool", "light_gray_wool"))
            for tp in tips: s.curve([root, ((root[0] + tp[0]) / 2, (root[1] + tp[1]) / 2 + 3, (root[2] + tp[2]) / 2), tp], "polished_blackstone", 1.5, .5)
    # the tower at the stern, with a crown of windows
    s.tower(0, -44, 7, D + 26, D + 54, ("polished_blackstone_bricks", "deepslate_bricks"), "polished_blackstone", ("deepslate_tiles",), 14, "red_stained_glass", flare=4, inside=False)
    for y in range(D + 47, D + 52): s.disc(0, y, -44, 7.8, "yellow_stained_glass" if y < D + 51 else "gold_block", 6.6), s.disc(0, y, -44, 6.6, "shroomlight", 5.6)
    for y, R in ((D - 26, 26), (D - 29, 18), (D - 32, 10)):             # glyph rings that hold it up
        s.disc(0, y, 0, R, "purple_stained_glass", R - 1.6), s.disc(0, y, 0, R - 3.4, "magenta_stained_glass", R - 4.4)
        for i in range(R // 2): s.line((R * COS(i * 2 * TAU / R), y, R * SIN(i * 2 * TAU / R)), ((R - 5) * COS(i * 2 * TAU / R + .3), y, (R - 5) * SIN(i * 2 * TAU / R + .3)), "magenta_stained_glass"), s.set((R - 1) * COS(i * 2 * TAU / R), y, (R - 1) * SIN(i * 2 * TAU / R), "pearlescent_froglight")
    s.disc(0, D, 26, 9, "purple_terracotta", 8), s.disc(0, D, 26, 5, "magenta_glazed_terracotta")
    for x in range(-8, 9, 8):
        for z in (-50, -34, -18, -2): s.box(x, D + 18, z, x, D + 29 - abs(x) // 3, z, "chain"), s.set(x, D + 17, z, "soul_lantern[hanging=true]")
    s.box(-5, D + 1, -58, 5, D + 2, -53, "polished_blackstone"), s.box(-2, D + 3, -58, 2, D + 8, -57, "polished_deepslate"), s.box(-1, D + 3, -56, 1, D + 3, -55, "red_wool")    # the master's throne
    s.box(-1, D, -52, 1, D, 20, "red_wool")
    # a raft of planks below, and a ladder in a hanging shaft to the deck
    s.box(-30, 1, -4, -14, 1, 10, "spruce_planks"), s.box(-30, 2, -4, -14, 6, 10, "air")
    for x in (-30, -14):
        for z in (-4, 10): s.box(x, s.y0, z, x, 2, z, "spruce_log"), s.set(x, 3, z, "soul_lantern")
    for y in range(2, D + 2):
        s.set(-21, y, 3, "dark_oak_planks"), s.set(-22, y, 3, "ladder[facing=west]")
        if y % 8 == 0: s.box(-23, y, 2, -21, y, 2, "dark_oak_fence"), s.box(-23, y, 4, -21, y, 4, "dark_oak_fence")
    s.box(-24, D, 1, -17, D, 5, "dark_oak_planks"), s.set(-22, D, 3, "ladder[facing=west]"), s.box(-24, D + 1, 1, -15, D + 4, 5, "air"), s.set(-22, D + 1, 3, "ladder[facing=west]"), s.set(-21, D + 1, 3, "dark_oak_slab")
    s.sea_ladder(-26, 11, 1)
    s.place("tenrou_airship", 0, D + 1, 26, 14)
    return s


@site
def cube_shadow():
    """The spot under the demons' flying cube: a dead, black islet of thorns, and the Cube itself hanging far overhead."""
    s = Site("cube_shadow", "Where the Cube's Shadow Falls", (66, 64), 182, 45)
    ROCK = ("blackstone", "basalt", "blackstone", "deepslate", "smooth_basalt")
    s.isle(44, 3, 20, .3, hills=[(-22, -20, 18, 16, .7), (24, -14, 16, 13, .7)], flats=[(0, 2, 15, 3)], bays=[(-34, 22, 10)], stacks=11, top=("blackstone", "coarse_dirt", "gray_concrete_powder", "basalt", "soul_soil"), under="blackstone", rock=ROCK, beach=("gravel", "black_concrete_powder", "gravel"), reef=0, bed=("gravel", "blackstone"))
    s.disc(0, 3, 2, 14, ("coarse_dirt", "soul_soil", "blackstone")), s.disc(0, 3, 2, 14, "crying_obsidian", 13.2)
    for i in range(14):                                                 # great thorns curling in over the clearing
        a = i * TAU / 14
        if abs(a - 1.57) < .4: continue
        q = 17 + i % 3 * 3
        s.curve([(q * COS(a), 1, 2 + q * SIN(a)), ((q + 4) * COS(a), 9 + i % 4 * 2, 2 + (q + 4) * SIN(a)), ((q - 5) * COS(a + .2), 17 + i % 4 * 4, 2 + (q - 5) * SIN(a + .2))], ROCK, 2.4, .4)
    s.grove(14, lambda x, z: s.bigtree(x, z, "dead", s.r.randint(8, 13), 6, 1), 9, [(0, 2, 22), (0, 38, 8)], on=("blackstone", "coarse_dirt", "soul_soil", "basalt"))
    for i in range(16):
        a, q = i * 2.4, 12 + i * 1.9
        x, z = round(q * COS(a)), round(2 + q * SIN(a))
        if s.free_ground(x, z): s.set(x, s.g(x, z), z, "soul_soil"), s.set(x, s.g(x, z) + 1, z, "soul_fire")
    # the Cube: a slab-sided fortress with a palace grown over its top, roots and chains hanging under it
    C, w = 110, 26
    SKIN = ("polished_blackstone_bricks", "blackstone", "obsidian", "polished_blackstone_bricks", "deepslate_bricks")
    n1, n2 = s.fbm(9, 3), s.fbm(9, 4)
    for t in range(3):
        for y in range(C - w, C + w + 1):
            for q in range(-w + t, w - t + 1):
                for x, z in ((q, w - t), (q, -w + t), (w - t, q), (-w + t, q)): s.set(x, y, z, SKIN[int((n1[(y * 3) % 129, q + 60] + 1) * 2.4) % 5] if t == 0 else "blackstone")
        for y in (C - w + t, C + w - t): s.box(-w, y, -w, w, y, w, SKIN)
    for f in range(4):                                                  # each face: a deep-cut eye of a window, ribs, glowing cracks
        R = lambda u, y, o: ((u, y, w + o), (w + o, y, -u), (-u, y, -w - o), (-w - o, y, u))[f]
        for u in range(-w, w + 1, 13): s.curve([R(u, C - w - 2, 1), R(u, C, 2.4), R(u, C + w + 3, 1)], "polished_deepslate", 1.5)
        for y in (C - 13, C + 13): s.curve([R(-w, y, 1), R(w, y, 1)], "polished_deepslate", 1.2)
        for a in range(-9, 10):
            for b in range(-9, 10):
                d = math.hypot(a, b * 1.5)
                if d < 9: s.set(*R(a, C + b, 0), "red_stained_glass" if d > 3.4 else "crying_obsidian"), s.set(*R(a, C + b, -1), "shroomlight" if d < 7 else "red_nether_bricks")
                elif d < 11: s.set(*R(a, C + b, 1), "gilded_blackstone"), s.set(*R(a, C + b, 0), "gilded_blackstone")
        for k in range(5):
            u, y = s.r.randint(-22, 22), s.r.randint(C - 22, C + 20)
            for _ in range(16):
                s.set(*R(u, y, 0), "magma_block")
                u, y = max(-w, min(w, u + s.r.choice((-1, 0, 1)))), max(C - w, min(C + w, y + s.r.choice((-1, 1))))
    for x, z, r, h in ((0, 0, 7, 22), (-16, -14, 4, 14), (15, -16, 4, 16), (-17, 13, 4, 12), (16, 14, 3.4, 13), (0, -20, 3, 11), (-8, 20, 3, 9)):
        s.tower(x, z, r, C + w, C + w + h - 8, ("polished_blackstone_bricks", "deepslate_bricks"), "polished_blackstone", ("purple_terracotta", "deepslate_tiles"), 15, "red_stained_glass", flare=2, inside=False, spike=1.4)
    for i in range(30):                                                 # hanging roots
        a, q = i * 2.4, 4 + i * .85
        x, z = q * COS(a), q * SIN(a)
        s.curve([(x, C - w, z), (x * 1.1, C - w - 8, z * 1.1), (x * .8, C - w - 12 - (30 - i) * 1.1, z * .8)], ROCK, 3.4 - i * .07, .4)
    for q in (-1, 1): [s.box(q * w, C - w - 26, p * w, q * w, C - w, p * w, "chain") or s.ball(q * w, C - w - 28, p * w, 2, "polished_blackstone") for p in (-1, 1)]
    s.place("cube_shadow", 0, 4, 2, 14)
    s.dock()
    return s
