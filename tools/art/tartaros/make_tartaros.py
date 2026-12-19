#!/usr/bin/env python3
"""Generate the Tartaros builds (plan steps T1.1 and T1.2). Original builds, made by code.

  data/arcaneguilds/structure/tartaros/cube.nbt   the Cube: a floating black fortress, its stair tower, five floors
                                                  inside, the arena on its roof, the bridge and the arrival ledge
  data/arcaneguilds/tartaros/layout.json          where it goes, its named spots and its floors

The floors, bottom to top (inside the 57-block cube):
  0  The Gate Hall         pillared entrance hall, guardian statues, cells, the great seal
  1  The Rebirth Hall      rows of glowing rebirth pods round a great tank, sculk creeping over the floor
  2  The Nine Gates        nine sealed chambers, each in its own element, along dark corridors
  3  The Shade's Room      a library and laboratory: shelves, candles, alchemy, a hanging orrery
  4  Throne of the Book    a tall nave of columns and arches leading to the throne and the great open book
  roof  The Crown          the arena on the roof, ringed by living walls and horned spikes

A spiral stair tower on the east face links every floor and the roof.

Outside, the Cube sits in a giant block of still water behind a glass skin, crusted with purple-black rock, on the
back of a beast: a great toothed maw with tusks under the gate, black legs hanging into the dark, smoke from its mouth.

Walking level on the arrival ledge is y 101 (Tartaros.ARRIVAL). Templates hold no air (the Cube floats in the dark),
except where the layout-3 Cube had blocks that this one doesn't, so that re-placing it over an old world erases them.

Run from the repository root:
    python3 tools/art/tartaros/make_tartaros.py
    python3 tools/art/spirit/build_preview.py tartaros/cube [--cut Y]
"""
import json
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "spirit"))
from make_spirit import Build, noise, DATA, WALK_Y  # noqa: E402


def smooth(x, z, scale, seed):
    """Smooth 0..1 value noise: the hash noise read on a coarse grid and blended between its points."""
    fx, fz = x / scale, z / scale
    ix, iz = math.floor(fx), math.floor(fz)
    tx, tz = fx - ix, fz - iz
    tx, tz = tx * tx * (3 - 2 * tx), tz * tz * (3 - 2 * tz)
    a = noise(ix, iz, seed) * (1 - tx) + noise(ix + 1, iz, seed) * tx
    b = noise(ix, iz + 1, seed) * (1 - tx) + noise(ix + 1, iz + 1, seed) * tx
    return a * (1 - tz) + b * tz

N = 57                          # the cube's edge (7 panels of 8, plus 1)
M = 13                          # margin round it (tower, spikes); every position below is in this frame
SIDE = 5                        # extra template room on each side, and BELOW extra room under it, for the
BELOW = 12                      # water, the beast's legs and the shards. The frame stays put so the noise that
                                # textures the inside (and the cloud spots) reads exactly as in layout 3
APPROACH = 48                   # bridge-head, bridge and ledge south of the cube
F = 40                          # y of the cube's bottom face (the beast and its legs hang below, into BELOW)
JACKET = 5                      # the block of still water round the Cube's sides, glass skin included
OLD_BUILD = "5d6e9b5"           # the last commit with the layout-3 Cube: its leftovers are erased in the world
LEVELS = [0, 9, 18, 30, 40, 56] # floor slabs, relative to the bottom face; the last is the roof
FLOOR_NAMES = ["The Gate Hall", "The Rebirth Hall", "The Nine Gates", "The Shade's Room", "Throne of the Book",
               "The Crown"]

HORIZ = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
OPP = {"north": "south", "south": "north", "east": "west", "west": "east"}
SHELVES = ("bookshelf", "chiseled_bookshelf", "dark_oak_slab")
CANDLES = ("candle", "red_candle", "black_candle", "gray_candle")


def facing_from(dx, dz):
    for k, v in HORIZ.items():
        if v == (dx, dz):
            return k
    return "north"


def axis_props(mat):
    return {"axis": "y"} if any(s in mat for s in ("basalt", "_pillar", "_stem", "_hyphae", "_log", "bone_block",
                                                   "froglight")) else {}


class Cube:
    def __init__(self):
        self.SX = N + 2 * M
        self.SZ = N + 2 * M + APPROACH
        self.SY = F + N + 26
        self.b = Build(self.SX + 2 * SIDE, self.SY + BELOW, self.SZ + 2 * SIDE)
        self.x0 = self.z0 = M
        self.y0 = F
        self.x1, self.z1, self.y1 = self.x0 + N - 1, self.z0 + N - 1, self.y0 + N - 1
        self.c = self.x0 + N // 2                  # centre column (x and z)
        self.tx, self.tz = self.x1 + 5, self.c     # the stair tower's axis
        self.levels = [self.y0 + l for l in LEVELS]
        self.keepers = {}

    # ---------------------------------------------------------------- small helpers
    def put(self, x, y, z, name, **p):
        self.b.put(x + SIDE, y + BELOW, z + SIDE, name, **p)

    def get(self, x, y, z):
        return self.b.get(x + SIDE, y + BELOW, z + SIDE)

    def clear(self, x, y, z):
        self.b.clear(x + SIDE, y + BELOW, z + SIDE)

    def stairs(self, x, y, z, name, facing, half="bottom"):
        self.put(x, y, z, name + "_stairs", facing=facing, half=half, shape="straight", waterlogged=False)

    def slab(self, x, y, z, name, kind="bottom"):
        self.put(x, y, z, name + "_slab", type=kind, waterlogged=False)

    def lantern(self, x, y, z, hanging=False, soul=True):
        self.put(x, y, z, "soul_lantern" if soul else "lantern", hanging=hanging, waterlogged=False)

    def chain(self, x, y, z, axis="y"):
        self.put(x, y, z, "chain", axis=axis, waterlogged=False)

    def candle(self, x, y, z, seed):
        colour = ["", "red_", "black_", "", "gray_"][int(noise(x, z, seed) * 4.99)]
        self.put(x, y, z, colour + "candle", candles=1 + int(noise(z, x, seed + 1) * 3.99), lit=True, waterlogged=False)

    def bars(self, x, y, z, along):
        """Iron bars running along 'x' or 'z'."""
        if along == "x":
            self.put(x, y, z, "iron_bars", east=True, west=True, north=False, south=False, waterlogged=False)
        else:
            self.put(x, y, z, "iron_bars", north=True, south=True, east=False, west=False, waterlogged=False)

    def drip(self, x, y, z, up=False, thickness="tip"):
        self.put(x, y, z, "pointed_dripstone", thickness=thickness, vertical_direction="up" if up else "down",
                 waterlogged=False)

    def hanging_chandelier(self, x, z, ceiling, drop, soul=True, arms=2):
        """Chains from the ceiling down to a cross of lanterns and candles."""
        for y in range(ceiling - drop, ceiling):
            self.chain(x, y, z)
        y = ceiling - drop - 1
        self.put(x, y, z, "chiseled_polished_blackstone")
        self.lantern(x, y - 1, z, hanging=True, soul=soul)
        for dx, dz in HORIZ.values():
            for a in range(1, arms + 1):
                self.put(x + dx * a, y, z + dz * a, "polished_blackstone_brick_wall")
            self.lantern(x + dx * arms, y - 1, z + dz * arms, hanging=True, soul=soul)
            self.candle(x + dx * arms, y + 1, z + dz * arms, 7)

    def spike(self, x, y, z, height, base_r, lean=(0, 0), down=False,
              mats=("blackstone", "polished_blackstone", "crying_obsidian")):
        """A tapering horn. lean is how far the tip drifts from the base."""
        s = -1 if down else 1
        for t in range(height):
            f = t / max(height - 1, 1)
            r = base_r * (1 - f) ** 0.9
            ox, oz = x + lean[0] * f ** 1.6, z + lean[1] * f ** 1.6
            mat = mats[0] if f < .45 else mats[1] if f < .85 else mats[2]
            ri = int(math.ceil(r))
            for dx in range(-ri, ri + 1):
                for dz in range(-ri, ri + 1):
                    if math.hypot(dx, dz) <= r + .35:
                        self.put(int(round(ox + dx)), y + s * t, int(round(oz + dz)), mat, **axis_props(mat))
        self.drip(int(round(x + lean[0])), y + s * height, int(round(z + lean[1])), up=not down)

    def brazier(self, x, y, z, soul=True):
        self.put(x, y, z, "polished_blackstone_wall")
        self.put(x, y + 1, z, "chiseled_polished_blackstone")
        self.put(x, y + 2, z, "soul_campfire" if soul else "campfire", lit=True, facing="north", signal_fire=False,
                 waterlogged=False)
        for dx, dz in HORIZ.values():
            if self.get(x + dx, y + 1, z + dz) is None:
                self.put(x + dx, y + 1, z + dz, "polished_blackstone_button", face="wall",
                         facing=facing_from(dx, dz), powered=False)

    # ---------------------------------------------------------------- the shell
    GLYPHS = [
        ["x.x", ".x.", "x.x"], [".x.", "xxx", ".x."], ["xxx", "x.x", "xxx"], ["x..", ".x.", "..x"],
        ["xx.", "x.x", ".xx"], [".x.", "x.x", ".x."], ["x.x", "x.x", "xxx"], ["xxx", ".x.", ".x."],
    ]

    def face_block(self, u, v, seed, window_rows):
        """One block of a side face. u runs along the face, v up it (0 at the bottom)."""
        pu, pv = u % 8, v % 8
        if pu == 0 or pv == 0:
            return "polished_blackstone"
        if pu == 4 and v in window_rows:                 # tall red slits: each floor's windows
            return "red_stained_glass"
        if pu in (1, 7) or pv in (1, 7):                 # panel border
            return "polished_blackstone_bricks" if noise(u, v, seed) > .18 else "cracked_polished_blackstone_bricks"
        g = self.GLYPHS[int(noise(u // 8, v // 8, seed + 40) * 7.99)]
        if 3 <= pu <= 5 and 3 <= pv <= 5 and noise(u // 8, v // 8, seed + 41) > .35 and g[pv - 3][pu - 3] == "x":
            centre = (pu, pv) == (4, 4) and noise(u // 8, v // 8, seed + 42) > .55
            return "shroomlight" if centre else "red_nether_bricks"
        n = noise(u, v, seed + 3)
        if n > .94:
            return "gilded_blackstone"
        if n > .8:
            return "blackstone"
        return "polished_blackstone_bricks" if n > .25 else "cracked_polished_blackstone_bricks"

    def face_pos(self, face, u):
        """Template x, z of column u on a side face, and the outward direction."""
        if face == "north":
            return self.x0 + u, self.z0, (0, -1)
        if face == "south":
            return self.x0 + u, self.z1, (0, 1)
        if face == "west":
            return self.x0, self.z0 + u, (-1, 0)
        return self.x1, self.z0 + u, (1, 0)

    def shell(self):
        x0, x1, y0, y1, z0, z1 = self.x0, self.x1, self.y0, self.y1, self.z0, self.z1
        window_rows = set()
        for a, b2 in zip(self.levels, self.levels[1:]):
            mid = a + (b2 - a) // 2
            for y in range(mid - 1, mid + 3):
                if a + 2 <= y <= b2 - 2:
                    window_rows.add(y - y0)
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    ex, ey, ez = x in (x0, x1), y in (y0, y1), z in (z0, z1)
                    if not (ex or ey or ez):
                        continue
                    if ex + ey + ez >= 2:
                        mat = "crying_obsidian" if (x + y + z) % 8 == 0 else "obsidian"
                    elif ex:
                        mat = self.face_block(z - z0, y - y0, 1 + (x == x1), window_rows)
                    elif ez:
                        mat = self.face_block(x - x0, y - y0, 3 + (z == z1), window_rows)
                    else:
                        mat = "polished_blackstone_bricks" if y == y0 else self.roof_block(x, z)
                    self.put(x, y, z, mat)
        # Ribs: the grid stands proud of the face; studs where ribs cross; a cornice along each horizontal rib.
        for face in ("north", "south", "east", "west"):
            for u in range(N):
                for v in range(N):
                    pu, pv = u % 8, v % 8
                    if not (pu == 0 or pv == 0):
                        continue
                    x, z, (ox, oz) = self.face_pos(face, u)
                    y = y0 + v
                    edge = u in (0, N - 1)
                    if pu == 0 and pv == 0:
                        self.put(x + ox, y, z + oz, "chiseled_polished_blackstone")
                        if not edge and 0 < v < N - 1:
                            self.put(x + 2 * ox, y, z + 2 * oz, "polished_blackstone_wall")
                    else:
                        self.put(x + ox, y, z + oz, "obsidian" if edge else "polished_blackstone")
                        if pv == 0 and 0 < v < N - 1 and not edge:
                            self.stairs(x + ox, y + 1, z + oz, "polished_blackstone_brick", OPP[face], "bottom") \
                                if self.get(x + ox, y + 1, z + oz) is None else None
                            self.stairs(x + ox, y - 1, z + oz, "polished_blackstone_brick", OPP[face], "top") \
                                if self.get(x + ox, y - 1, z + oz) is None else None
        # thick edge beams down the four vertical edges
        for (ex, ez, dx, dz) in ((x0, z0, -1, -1), (x1, z0, 1, -1), (x0, z1, -1, 1), (x1, z1, 1, 1)):
            for y in range(y0 - 1, y1 + 2):
                self.put(ex + dx, y, ez + dz, "crying_obsidian" if (y - y0) % 8 == 0 else "obsidian")
        # the roof rim: a crenellated parapet
        for i in range(N):
            for (x, z) in ((x0 + i, z0), (x0 + i, z1), (x0, z0 + i), (x1, z0 + i)):
                if i % 4 != 2:
                    self.put(x, y1 + 1, z, "polished_blackstone_wall")
                else:
                    self.put(x, y1 + 1, z, "chiseled_polished_blackstone")
                    self.put(x, y1 + 2, z, "polished_blackstone_wall")

    def roof_block(self, x, z):
        """The roof is the arena floor: rings and a nine-pointed star round a glowing heart."""
        c = self.c
        dx, dz = x - c, z - c
        r = math.hypot(dx, dz)
        a = (math.atan2(dz, dx) + math.pi) / (2 * math.pi)
        if r < 1.6:
            return "shroomlight"
        if r < 3.2:
            return "crying_obsidian"
        if 21.5 <= r < 22.5 or 13.5 <= r < 14.3:
            return "red_nether_bricks"
        if r < 22:
            k = (a * 9) % 1
            if abs(k - .5) < 0.55 / max(r, 1):
                return "crying_obsidian" if r > 4 else "red_nether_bricks"
            if 7.5 <= r < 8.3:
                return "gilded_blackstone"
            return "polished_blackstone" if noise(x, z, 55) > .2 else "blackstone"
        return "polished_blackstone_bricks" if (x + z) % 2 else "polished_blackstone"

    # ---------------------------------------------------------------- the beast the Cube rides on
    def skin(self, x, y, z):
        """Black hide with purple veins and blotches."""
        v = abs(smooth(x + y * .6, z - y * .4, 7, 61) - .5)
        if v < .035:
            return "crying_obsidian"
        n = smooth(x - y * .3, z + y * .5, 5, 62)
        if n > .74:
            return "purple_terracotta"
        if n < .22:
            return "obsidian"
        return "blackstone" if noise(x, y * 31 + z, 63) > .25 else "polished_blackstone"

    def body_depth(self, x, z):
        """How far the beast's back reaches below the Cube's bottom face at (x, z), or 0 off its back."""
        half = N / 2 + JACKET
        dx, dz = abs(x - self.c) / half, abs(z - self.c) / half
        r = (dx ** 4 + dz ** 4) ** .25 * .6 + math.hypot(dx, dz) * .4
        edge = 1.04 + .1 * (smooth(x, z, 5, 64) - .5)
        if r > edge:
            return 0
        return 3 + int(24 * (1 - min(r / edge, 1) ** 2) ** .7 * (.8 + .4 * smooth(x, z, 6, 65)))

    MAW = 22                                             # half the width of the mouth

    def maw_shape(self, dx):
        """Mouth heights at dx from the centre: top lip row, bottom lip row, chin row, and the two jaw fronts."""
        y0, z1 = self.y0, self.z1
        u = min(abs(dx) / self.MAW, 1.0)
        corner = y0 - 10
        top = corner + int(round(5 * (1 - u * u)))
        bot = corner - int(round(11 * (1 - u * u) ** .8))
        chin = bot - 5 - int(round(3 * (1 - u * u)))
        return top, bot, chin, z1 + 10 - int(round(3 * u ** 4)), z1 + 12 - int(round(4 * u ** 4))

    def beast(self):
        x0, x1, z0, z1, y0, c = self.x0, self.x1, self.z0, self.z1, self.y0, self.c
        T = JACKET
        self.depth = {}
        for x in range(x0 - T, x1 + T + 1):              # its back, under the Cube and the water
            for z in range(z0 - T, z1 + T + 1):
                d = self.body_depth(x, z)
                if d:
                    self.depth[(x, z)] = d
                    for i in range(1, d + 1):
                        self.put(x, y0 - i, z, self.skin(x, y0 - i, z))
        # the head under the gate: upper jaw, a gaping mouth, an underbite jaw
        W = self.MAW
        for dx in range(-W - 5, W + 6):
            x = c + dx
            top, bot, chin, zu, zl = self.maw_shape(dx)
            fade = max(0, abs(dx) - W)                   # the head rounds off past the corners of the mouth
            for y in range(chin + fade, y0):
                front = zu if y >= top else zl - max(0, chin + 2 - y) if y <= bot else zu
                front -= fade
                for z in range(z1 - 8, front + 1):
                    if bot < y < top and z >= z1 + 2:
                        continue                         # the mouth
                    inside = bot - 1 <= y <= top + 1 and z >= z1 + 1 and abs(dx) < W
                    if z <= z1 + 1 and bot < y < top:    # the throat at the back of the mouth
                        m = "shroomlight" if abs(dx) < 3 and abs(y - (top + bot) // 2) < 2 else \
                            "magma_block" if noise(x, y, 66) > .45 else "nether_wart_block"
                    elif inside:
                        m = "nether_wart_block" if noise(x, y * 7 + z, 67) > .3 else "red_nether_bricks"
                    else:
                        m = self.skin(x, y, z)
                    self.put(x, y, z, m)
            if abs(dx) < 8 and bot < top - 2:            # a tongue
                for z in range(z1 + 2, z1 + 9 - abs(dx) // 2):
                    self.put(x, bot + 1, z, "crimson_hyphae" if noise(x, z, 68) > .5 else "nether_wart_block",
                             axis="y")
        # teeth: a front row up top, an underbite row below, a short second row behind each
        for dx in range(-W + 2, W - 1):
            x = c + dx
            top, bot, chin, zu, zl = self.maw_shape(dx)
            room = top - bot - 1
            fang = 1.0 if abs(abs(dx) - 12) <= 1 else .65
            if dx % 3 == 0 and room > 2:
                n = max(1, int(room * .45 * fang + noise(x, 1, 69)))
                self.tooth(x, top - 1, zu, n, -1)
                self.tooth(x, top - 1, zu - 3, max(1, n - 2), -1)
            if dx % 3 == 1:
                n = 2 + int(noise(x, 2, 69) * 2) + (3 if fang == 1.0 else 0)
                self.tooth(x, bot + 1, zl - 1, n, 1)
                if room > 2:
                    self.tooth(x, bot + 1, zu - 2, max(1, min(n - 2, room // 2)), 1)
        for side in (-1, 1):                             # two great tusks curling up out of the corners
            top, bot, chin, zu, zl = self.maw_shape(side * (W - 3))
            self.tusk(c + side * (W - 3), bot + 1, zl - 1, side)
        for dx in (-15, -9, 9, 15):                      # smoke: signal fires on the lower lip
            top, bot, chin, zu, zl = self.maw_shape(dx)
            z = zu + 1
            if z < zl:
                self.put(c + dx, bot, z, "hay_block", axis="y")
                self.put(c + dx, bot + 1, z, "campfire", lit=True, facing="south", signal_fire=True,
                         waterlogged=False)
        # legs: black tentacles hanging into the dark, curling at the tips; none under the jaw
        legs = []
        for k in range(11):
            a = 2 * math.pi * k / 11 + .3
            if 40 < math.degrees(a) % 360 < 140:         # +z is south: the jaw
                continue
            legs.append((a, .62))
        legs += [(1.1, .2), (3.9, .25), (5.6, .15)]
        half = N / 2 + JACKET
        for i, (a, rr) in enumerate(legs):
            bx = int(round(c + math.cos(a) * rr * half))
            bz = int(round(c + math.sin(a) * rr * half))
            d = self.depth.get((bx, bz), 3)
            self.leg(bx, y0 - d + 1, bz, a, i)

    def tooth(self, x, y, z, n, s):
        """A pale tooth n long from (x, y, z), downward (s = -1) or upward (s = 1), tapering to a slab."""
        for k in range(n):
            if k == n - 1 and n > 1:
                self.slab(x, y + s * k, z, "quartz", "top" if s < 0 else "bottom")
            else:
                self.put(x, y + s * k, z, "calcite" if k % 3 != 2 else "bone_block", **({"axis": "y"} if k % 3 == 2 else {}))
        if n >= 4:                                       # big ones are two wide at the root
            self.put(x + 1, y, z, "calcite")
            self.put(x + 1, y + s, z, "calcite")

    def tusk(self, x, y, z, side):
        steps = 60
        for k in range(steps + 1):
            t = k / steps
            px = x + side * (5 * t + 4 * t * t)
            py = y + 15 * t ** 1.2
            pz = z + 7 * math.sin(t * math.pi * .85)
            r = 2.3 * (1 - t) ** .8 + .45
            m = "bone_block" if t < .45 else "calcite" if t < .85 else "quartz_block"
            ri = int(math.ceil(r))
            for dx in range(-ri, ri + 1):
                for dy in range(-ri, ri + 1):
                    for dz in range(-ri, ri + 1):
                        if dx * dx + dy * dy + dz * dz <= r * r + .2:
                            self.put(int(round(px + dx)), int(round(py + dy)), int(round(pz + dz)), m,
                                     **axis_props(m))

    def leg(self, x, y, z, a, seed):
        """A tentacle from the beast's belly: down and out, swaying, its tip curled; purple suckers inside."""
        ox, oz = math.cos(a), math.sin(a)
        px, pz = -oz, ox
        length = y + BELOW - 3
        reach = 9 + noise(seed, 1, 70) * 6
        sway = 2 + noise(seed, 2, 70) * 2.5
        phase = noise(seed, 3, 70) * 6.28
        steps = length * 3
        for k in range(steps + 1):
            t = k / steps
            h = reach * t ** .8 + (5 * ((t - .8) / .2) if t > .8 else 0)
            w = sway * math.sin(t * 6.28 * 1.2 + phase)
            cy = y - length * t + (7 * ((t - .8) / .2) ** 2 if t > .8 else 0)
            cx, cz = x + ox * h + px * w, z + oz * h + pz * w
            r = 2.8 * (1 - t) ** .7 + .5
            ri = int(math.ceil(r))
            for dx in range(-ri, ri + 1):
                for dz in range(-ri, ri + 1):
                    if math.hypot(dx, dz) > r + .3:
                        continue
                    inward = -(dx * ox + dz * oz) > r * .55
                    if t > .9:
                        m = "crying_obsidian"
                    elif inward and k % 5 < 2:
                        m = "purple_terracotta" if k % 10 < 5 else "crying_obsidian"
                    else:
                        m = "obsidian" if t > .5 or noise(dx, k, 71 + seed) > .6 else "blackstone"
                    self.put(int(round(cx + dx)), int(round(cy)), int(round(cz + dz)), m)

    # ---------------------------------------------------------------- horns, chains into the void, debris
    def chains_and_horns(self):
        x0, x1, z0, z1, y0, y1, c = self.x0, self.x1, self.z0, self.z1, self.y0, self.y1, self.c
        for (x, z, dx, dz) in ((x0, z0, -1, -1), (x1, z0, 1, -1), (x0, z1, -1, 1), (x1, z1, 1, 1)):
            self.spike(x, y1 + 1, z, 20, 3.2, lean=(dx * 6, dz * 6))
        for i in range(8, N - 1, 8):
            for (x, z, dx, dz) in ((x0 + i, z0, 0, -1), (x0 + i, z1, 0, 1), (x0, z0 + i, -1, 0), (x1, z0 + i, 1, 0)):
                if x == x1 and abs(z - self.tz) < 6:
                    continue
                self.spike(x, y1 + 2, z, 7 + int(noise(x, z, 70) * 5), 1.3, lean=(dx * 2, dz * 2))
        T = JACKET
        for k in range(22):                              # shards of purple-black rock adrift round the water
            px = int(noise(k, 1, 80) * (self.SX + 2 * SIDE - 4)) + 2 - SIDE
            pz = int(noise(k, 2, 80) * (self.z1 + M + SIDE - 4)) + 2 - SIDE
            py = int(self.y0 - 10 + noise(k, 3, 80) * (N + 14))
            if self.x0 - T - 3 < px < self.x1 + T + 3 and self.z0 - T - 3 < pz < self.z1 + T + 3:
                continue
            if abs(px - self.tx) < 8 and abs(pz - self.tz) < 8 or abs(px - c) < 14 and pz > self.z1:
                continue                                 # clear of the tower, the gate and the bridge
            h = 3 + int(noise(k, 4, 80) * 5)
            lean = (int((noise(k, 5, 80) - .5) * 6), int((noise(k, 6, 80) - .5) * 6))
            mats = ("obsidian", "purple_terracotta", "crying_obsidian")
            self.spike(px, py, pz, h, 1.2 + noise(k, 7, 80), lean=lean, mats=mats)
            self.spike(px, py - 1, pz, h // 2 + 2, 1.0 + noise(k, 7, 80) * .8, lean=(-lean[0] // 2, -lean[1] // 2),
                       down=True, mats=mats)

    # ---------------------------------------------------------------- the block of still water round the Cube
    def jacketed(self, x, y, z):
        """Is (x, y, z) in the water's box and not kept clear for the gate, the tower or the Cube itself?"""
        T = JACKET
        if not (self.x0 - T <= x <= self.x1 + T and self.z0 - T <= z <= self.z1 + T and self.y0 <= y <= self.y1 + 1):
            return False
        if self.x0 <= x <= self.x1 and self.z0 <= z <= self.z1:
            return False
        if x > self.x1 and abs(z - self.tz) <= 4:        # the stair tower
            return False
        if z > self.z1 and abs(x - self.c) <= 10 and y <= self.y0 + 10:   # the gate's terrace, cut into the water
            return False
        return True

    def glass(self, x, y, z):
        if noise(x * 3 + z, y, 72) > .97:
            return "glass"
        return "blue_stained_glass" if smooth(x + z, y, 6, 73) > .68 else "light_blue_stained_glass"

    def water(self):
        """Still water: every water block is boxed in by blocks or more water, so it never flows."""
        T = JACKET
        cand = set()
        for x in range(self.x0 - T, self.x1 + T + 1):
            for z in range(self.z0 - T, self.z1 + T + 1):
                for y in range(self.y0, self.y1 + 2):
                    if self.jacketed(x, y, z) and self.get(x, y, z) is None:
                        cand.add((x, y, z))
        wet = set()
        for (x, y, z) in cand:
            outer = x in (self.x0 - T, self.x1 + T) or z in (self.z0 - T, self.z1 + T) or y == self.y1 + 1
            shut = not outer and all(q in cand or self.get(*q) is not None
                                     for q in ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z),
                                               (x, y, z + 1), (x, y, z - 1)))
            if shut:
                wet.add((x, y, z))
            else:
                self.put(x, y, z, self.glass(x, y, z))
        for (x, y, z) in wet:
            off = max(self.x0 - x, x - self.x1, self.z0 - z, z - self.z1)
            if off == 3 and (y - self.y0) % 6 == 3 and (x + z) % 6 == 3:
                self.put(x, y, z, "sea_lantern")         # light hanging in the water
            else:
                self.put(x, y, z, "water", level=0)
        grid = self.b.grid                               # stairs, slabs and chains under water are wet too
        for (x, y, z) in list(wet):
            for q in ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z), (x, y, z + 1), (x, y, z - 1)):
                q = (q[0] + SIDE, q[1] + BELOW, q[2] + SIDE)  # the grid is in template coordinates
                g = grid.get(q)
                qx, qy, qz = q
                boxed = all((qx + a, qy + b2, qz + c2) in grid for a, b2, c2 in
                            ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)))
                if g and boxed and ("waterlogged", "false") in g[1]:
                    grid[q] = (g[0], tuple(sorted((k, "true" if k == "waterlogged" else v) for k, v in g[1])))

    # ---------------------------------------------------------------- purple-black rock grown over the water
    def crust_block(self, x, y, z):
        n = smooth(x - z, y, 4, 75)
        if n > .82:
            return "amethyst_block"
        if n > .72:
            return "purple_concrete"
        if n > .6:
            return "purple_terracotta"
        if abs(smooth(x + z, y * 2, 5, 76) - .5) < .05:
            return "crying_obsidian"
        return "obsidian" if smooth(x + z, y, 3, 77) > .45 else "blackstone"

    def crust(self):
        T, y0, y1 = JACKET, self.y0, self.y1
        L = N + 2 * T
        for face, (ox, oz) in HORIZ.items():
            for u in range(L):
                if face in ("north", "south"):
                    x, z = self.x0 - T + u, self.z0 - T if face == "north" else self.z1 + T
                else:
                    x, z = self.x0 - T if face == "west" else self.x1 + T, self.z0 - T + u
                for y in range(y0, y1 + 2):
                    v = y - y0
                    if face == "south" and abs(x - self.c) <= 12 and y <= y0 + 12:
                        continue
                    if face == "east" and abs(z - self.tz) <= 6:
                        continue
                    edge = max(0.0, 1 - min(u, L - 1 - u) / 9)
                    m = smooth(u, v, 9, 78 + len(face)) + .35 * smooth(u, v, 4, 79 + len(face)) \
                        + .6 * (1 - v / N) ** 2 + .3 * edge
                    if m < .95:
                        continue
                    k = 1 + min(2, int((m - .95) * 6))
                    for i in range(k):
                        qx, qz = x + ox * i, z + oz * i
                        if i == 0 or self.get(qx, y, qz) is None:
                            self.put(qx, y, qz, self.crust_block(qx, y, qz))
                    if k == 3 and noise(x, y + z, 80) > .8:
                        qx, qz = x + ox * 3, z + oz * 3
                        if self.get(qx, y, qz) is None:
                            self.put(qx, y, qz, "amethyst_cluster", facing=face, waterlogged=False)
        # rock ridges climbing the four corners from the beast's back, broken into shards at the top
        for (cx, cz, sx, sz) in ((self.x0 - T, self.z0 - T, -1, -1), (self.x1 + T, self.z0 - T, 1, -1),
                                 (self.x0 - T, self.z1 + T, -1, 1), (self.x1 + T, self.z1 + T, 1, 1)):
            h = int(N * (.45 + .35 * noise(cx, cz, 81)))
            for y in range(y0 - 4, y0 + h):
                f = (y - y0 + 4) / (h + 4)
                r = 3.6 * (1 - f) ** .6 + .8 + smooth(cx, y, 3, 82) * 1.2
                ri = int(math.ceil(r))
                for dx in range(-ri, ri + 1):
                    for dz in range(-ri, ri + 1):
                        if math.hypot(dx, dz) > r:
                            continue
                        q = (cx + dx, y, cz + dz)
                        if max(self.x0 - q[0], q[0] - self.x1, self.z0 - q[2], q[2] - self.z1) < 2:
                            continue                     # keep off the Cube's own wall and ribs
                        self.put(*q, self.crust_block(*q))
            for j in range(3):
                self.spike(cx + sx * (j % 2), y0 + h - 3 + j * 2, cz + sz * (j // 2), 7 + j * 3, 1.6 - j * .3,
                           lean=(sx * (3 + j), sz * (4 - j)), mats=("obsidian", "purple_terracotta", "crying_obsidian"))

    # ---------------------------------------------------------------- leftovers of the layout-3 Cube
    def erase_old(self, origin):
        """Air wherever the old Cube had a block and this one has none, so re-placing it leaves nothing behind."""
        import gzip
        import subprocess
        import tempfile
        from build_preview import read_nbt
        root = Path(__file__).resolve().parents[3]
        try:
            raw = subprocess.run(["git", "show", f"{OLD_BUILD}:common/src/main/resources/data/arcaneguilds/structure/"
                                  "tartaros/cube.nbt"], cwd=root, capture_output=True, check=True).stdout
            old_layout = json.loads(subprocess.run(["git", "show", f"{OLD_BUILD}:common/src/main/resources/data/"
                                                    "arcaneguilds/tartaros/layout.json"], cwd=root,
                                                   capture_output=True, check=True).stdout)
        except (subprocess.CalledProcessError, FileNotFoundError):
            print("warning: no layout-3 Cube in git history; nothing erased")
            return 0
        with tempfile.NamedTemporaryFile(suffix=".nbt") as f:
            f.write(raw)
            f.flush()
            nbt = read_nbt(f.name)
        o = old_layout["builds"]["cube"]["origin"]
        shift = [o[i] - origin[i] for i in range(3)]
        n = 0
        for blk in nbt["blocks"]:
            x, y, z = (blk["pos"][i] + shift[i] for i in range(3))
            if self.get(x, y, z) is None:
                self.put(x, y, z, "air")
                n += 1
        return n

    # ---------------------------------------------------------------- the stair tower
    @staticmethod
    def ring(r):
        """The cells of a square ring of radius r round the tower axis, in walking order."""
        cells = [(r, i) for i in range(-r, r)]
        cells += [(i, r) for i in range(r, -r, -1)]
        cells += [(-r, i) for i in range(r, -r, -1)]
        cells += [(i, -r) for i in range(-r, r)]
        return cells

    def tower(self):
        tx, tz, y0, y1 = self.tx, self.tz, self.y0, self.y1
        top = y1 + 8
        for dx in range(-5, 6):                          # clear ribs and spikes where the tower stands
            for dz in range(-5, 6):
                for y in range(y0, top + 20):            # the beast's back below stays: the root fills it
                    if tx + dx > self.x1:
                        self.clear(tx + dx, y, tz + dz)
        for y in range(y0 - 3, top + 1):
            for (dx, dz) in self.ring(4):
                corner = abs(dx) == 4 and abs(dz) == 4
                slit = (dx == 0 or dz == 0) and (y - y0) % 7 in (3, 4) and dx != -4
                if slit:
                    m = "red_stained_glass"
                elif corner:
                    m = "obsidian" if (y - y0) % 8 else "crying_obsidian"
                elif (y - y0) % 8 == 0:
                    m = "chiseled_polished_blackstone"
                else:
                    m = "polished_blackstone_bricks" if noise(dx * 9 + dz, y, 90) > .2 else \
                        "cracked_polished_blackstone_bricks"
                self.put(tx + dx, y, tz + dz, m)
            if y < top - 2:                              # buttresses on the outer corners
                for (dx, dz) in ((5, 5), (5, -5)):
                    self.put(tx + dx, y, tz + dz, "polished_blackstone")
        for dx in range(-4, 5):                          # base and a tapering root of rock
            for dz in range(-4, 5):
                self.put(tx + dx, y0, tz + dz, "polished_blackstone_bricks")
                d = 4 + int((4 - max(abs(dx), abs(dz))) * 2.5 + noise(dx, dz, 91) * 3)
                for i in range(1, d):
                    mat = "blackstone" if i < 3 else "basalt"
                    self.put(tx + dx, y0 - i, tz + dz, mat, **axis_props(mat))
        self.spike(tx, y0 - 14, tz, 10, 2.2, down=True, mats=("basalt", "blackstone", "magma_block"))
        for y in range(y0 + 1, top + 1):                 # the central column
            for dx in range(-1, 2):
                for dz in range(-1, 2):
                    if (dx, dz) == (0, 0):
                        self.put(tx, y, tz, "polished_basalt", axis="y")
                    else:
                        self.put(tx + dx, y, tz + dz,
                                 "chiseled_polished_blackstone" if (y - y0) % 8 == 0 else "polished_blackstone_bricks")
        for lv in self.levels:                           # a landing ring on every floor
            for (dx, dz) in self.ring(3):
                self.put(tx + dx, lv, tz + dz, "polished_blackstone_bricks")
            for (dx, dz) in ((3, 3), (3, -3)):
                self.lantern(tx + dx, lv + 1, tz + dz)
        # the spiral: half a block per step round the radius-2 ring, so the climb is a walk, not a jump
        cells = self.ring(2)
        steps = 2 * (self.levels[-1] - y0)
        for i in range(steps + 1):
            dx, dz = cells[i % len(cells)]
            if i % 2 == 0:
                self.put(tx + dx, y0 + i // 2, tz + dz, "polished_blackstone_bricks")
            else:
                self.slab(tx + dx, y0 + 1 + i // 2, tz + dz, "polished_blackstone_brick")
            if i % 16 == 4:                              # a glowing stone in the column now and then
                ix = (1 if dx > 0 else -1) if abs(dx) == 2 else 0
                iz = (1 if dz > 0 else -1) if abs(dz) == 2 else 0
                self.put(tx + ix, y0 + 2 + i // 2, tz + iz, "shroomlight")
        for lv in self.levels:                           # a door into every floor, and out onto the roof
            for dz in (-1, 0, 1):
                for y in range(lv + 1, lv + 4):
                    self.clear(self.x1, y, tz + dz)
                    self.clear(self.x1 + 1, y, tz + dz)
                self.put(self.x1, lv, tz + dz, "polished_blackstone_bricks")
                self.put(self.x1 + 1, lv, tz + dz, "polished_blackstone_bricks")
            if lv != self.levels[-1]:
                for y in range(lv + 1, lv + 5):
                    for dz in (-2, 2):
                        self.put(self.x1 - 1, y, tz + dz, "chiseled_polished_blackstone" if y == lv + 4 else
                                 "polished_blackstone_brick_wall")
                for dz in (-1, 0, 1):
                    self.put(self.x1 - 1, lv + 4, tz + dz, "polished_blackstone_bricks")
                self.put(self.x1 - 1, lv + 5, tz, "crying_obsidian")
        for dx in range(-5, 6):                          # the tower's roof, parapet and spire
            for dz in range(-5, 6):
                self.put(tx + dx, top + 1, tz + dz, "polished_blackstone_bricks" if max(abs(dx), abs(dz)) < 5
                         else "chiseled_polished_blackstone")
        for (dx, dz) in self.ring(5):
            if (dx + dz) % 2 == 0:
                self.put(tx + dx, top + 2, tz + dz, "polished_blackstone_wall")
        self.spike(tx, top + 2, tz, 14, 3.6, mats=("polished_blackstone_bricks", "blackstone", "crying_obsidian"))

    # ---------------------------------------------------------------- the gate in the south face
    def gate(self):
        c, y0, z1 = self.c, self.y0, self.z1

        def opening(dx):                                 # pointed: 7 tall at the sides, 10 in the middle
            return 7 + max(0, 3 - abs(dx))

        for dx in range(-4, 5):
            for y in range(y0 + 1, y0 + opening(dx) + 1):
                self.clear(c + dx, y, z1)
        # a deep stepped frame, three blocks proud
        for depth, mat in ((1, "red_nether_bricks"), (2, "polished_blackstone_bricks"),
                           (3, "chiseled_polished_blackstone")):
            reach = 4 + depth                            # each step out frames a little wider
            for dx in range(-reach - 1, reach + 2):
                for y in range(y0 + 1, y0 + 14):
                    inner = abs(dx) <= reach - 1 and y <= y0 + opening(dx) + depth - 1
                    outer = abs(dx) <= reach + 1 and y <= y0 + opening(dx) + depth + 1
                    if outer and not inner:
                        m = "gilded_blackstone" if depth == 2 and (abs(dx) + y) % 5 == 0 else mat
                        self.put(c + dx, y, z1 + depth, m)
        for dx in range(-4, 5, 2):                       # teeth: fangs hanging from the arch
            self.drip(c + dx, y0 + opening(dx), z1 + 1, thickness="frustum")
            self.drip(c + dx, y0 + opening(dx) - 1, z1 + 1)
            self.clear(c + dx, y0 + opening(dx), z1)
        for dx in (-4, 4):
            self.drip(c + dx, y0 + 1, z1 + 1, up=True)
        for dx in range(-4, 5):                          # a portcullis drawn up into the arch
            for y in range(y0 + 8, y0 + opening(dx)):
                self.bars(c + dx, y, z1, "x")
        for row in range(6):                             # the crest: a downward triangle round a burning heart
            for dx in range(-(5 - row), 6 - row):
                m = "crying_obsidian" if abs(dx) == 5 - row or row == 0 else "red_nether_bricks"
                if row == 2 and dx == 0:
                    m = "shroomlight"
                self.put(c + dx, y0 + 19 - row, z1 + 1, m)
        # the bridge-head: a terrace before the gate, guardians and braziers
        zb = z1 + 1
        for x in range(c - 10, c + 11):
            for z in range(zb, zb + 10):
                if z < zb + 4 and abs(x - c) <= 7:
                    pass
                edge = abs(x - c) == 10 or z == zb + 9
                if self.get(x, y0, z) is None or z > zb + 3:
                    self.put(x, y0, z, "chiseled_polished_blackstone" if edge and (x + z) % 3 == 0 else
                             "polished_blackstone_bricks" if edge else
                             ("polished_deepslate" if (x + z) % 2 else "deepslate_tiles"))
                for i in range(1, 4):                    # the beast's upper jaw is under it
                    self.put(x, y0 - i, z, "blackstone" if noise(x, z + i, 95) > .3 else "obsidian")
                if edge and abs(x - c) > 2 and self.get(x, y0 + 1, z) is None:
                    self.put(x, y0 + 1, z, "polished_blackstone_wall")
        for z in range(zb, zb + 10):
            for x in range(c - 1, c + 2):
                if self.get(x, y0 + 1, z) is None:
                    self.put(x, y0 + 1, z, "red_carpet" if x == c else "black_carpet")
        for side in (-1, 1):
            self.guardian(c + side * 7, y0 + 1, zb + 5, "south")
            self.brazier(c + side * 4, y0 + 1, zb + 8)

    def guardian(self, x, y, z, facing):
        """A crouched horned guardian on a plinth: a stone watcher, not anyone in particular."""
        fx, fz = HORIZ[facing]
        sx, sz = -fz, fx                                 # sideways
        for a in range(-2, 3):
            for b2 in range(-2, 3):
                self.put(x + a, y, z + b2, "polished_blackstone_bricks")
                self.put(x + a, y + 1, z + b2, "chiseled_polished_blackstone" if abs(a) == 2 and abs(b2) == 2 else
                         "polished_blackstone")
        for a in range(-2, 3):
            self.stairs(x + fx * 3 + sx * a, y, z + fz * 3 + sz * a, "polished_blackstone_brick", OPP[facing])
        by = y + 2

        def at(f, s, dy):
            return x + fx * f + sx * s, by + dy, z + fz * f + sz * s

        for s in (-1, 1):
            self.put(*at(0, s, 0), "blackstone")             # haunches
            self.put(*at(-1, s, 0), "blackstone")
            self.stairs(*at(1, s, 0), "blackstone", OPP[facing])   # forepaws
            self.put(*at(-1, s, 1), "polished_blackstone")
            self.put(*at(-1, s, 2), "polished_blackstone")
            self.put(*at(0, s, 1), "blackstone")
            for k in range(3):                               # folded wings
                self.put(*at(-1 - k, 2 * s, 1 + k), "polished_blackstone_brick_wall")
                self.stairs(*at(-1 - k, 2 * s, 2 + k), "polished_blackstone", OPP[facing], "top")
            self.put(*at(1, s, 3), "shroomlight")            # eyes
            self.put(*at(0, s, 4), "polished_blackstone_wall")   # horns sweeping back
            self.put(*at(-1, s, 5), "polished_blackstone_wall")
            self.drip(*at(-2, s, 5), up=True)
        for dy in (0, 1, 2):
            self.put(*at(0, 0, dy), "blackstone")
            self.put(*at(-1, 0, dy), "blackstone")
        self.put(*at(1, 0, 3), "blackstone")                 # head, leaning forward
        self.put(*at(0, 0, 3), "blackstone")
        self.slab(*at(2, 0, 3), "polished_blackstone", "top")    # jaw
        self.drip(*at(2, 0, 2))                              # a fang
        self.put(*at(-2, 0, 0), "polished_blackstone_wall")  # tail
        self.drip(*at(-3, 0, 0), up=True)

    # ---------------------------------------------------------------- bridge and the arrival ledge
    def approach(self):
        c, y0 = self.c, self.y0
        zb0 = self.z1 + 11
        ledge_c = self.z1 + APPROACH - 7
        bridge_end = ledge_c - 6
        for z in range(zb0, bridge_end + 1):
            for x in range(c - 3, c + 4):
                ax = abs(x - c)
                if ax == 3:
                    self.slab(x, y0, z, "polished_blackstone_brick", "top")
                    self.chain(x, y0 + 1, z, "z")
                elif ax == 2:
                    self.put(x, y0, z, "polished_blackstone" if noise(x, z, 100) > .15 else "blackstone")
                else:
                    self.put(x, y0, z, "polished_blackstone_bricks" if noise(x, z, 101) > .12 else
                             "cracked_polished_blackstone_bricks")
            depth = int(round(4 * math.sin(math.pi * (z - zb0) / max(bridge_end - zb0, 1)))) + 1
            for x in (c - 2, c + 2):                     # an inverted arch under the deck
                for i in range(1, depth + 1):
                    self.put(x, y0 - i, z, "polished_blackstone_bricks")
            if (z - zb0) % 3 == 0:
                for x in range(c - 1, c + 2):
                    self.put(x, y0 - 1, z, "polished_blackstone_brick_slab", type="top", waterlogged=False)
        pylons = list(range(zb0 + 2, bridge_end, 9))
        for z in pylons:                                 # pylons with lanterns, chains slung between them
            for x in (c - 4, c + 4):
                for y in range(y0 - 2, y0 + 8):
                    self.put(x, y, z, "polished_blackstone_bricks" if y % 3 else "chiseled_polished_blackstone")
                self.put(x, y0 + 8, z, "polished_blackstone_wall")
                self.lantern(x, y0 + 9, z)
                self.spike(x, y0 - 3, z, 5, 1.0, down=True, mats=("blackstone", "basalt", "basalt"))
        for a, b2 in zip(pylons, pylons[1:]):
            for z in range(a + 1, b2):
                sag = int(round(4 * math.sin(math.pi * (z - a) / (b2 - a))))
                for x in (c - 4, c + 4):
                    self.chain(x, y0 + 7 - sag, z, "z")
        # the ledge: a broken island of rock, ruined gateposts, a campfire for those who just arrived
        for x in range(c - 10, c + 11):
            for z in range(ledge_c - 8, ledge_c + 9):
                r = math.hypot(x - c, (z - ledge_c) * 1.05)
                if r > 8.5 + (noise(x, z, 102) - .5) * 2.5:
                    continue
                top = "blackstone" if noise(x, z, 103) > .35 else "polished_blackstone" if noise(x, z, 104) > .4 \
                    else "basalt"
                self.put(x, y0, z, top, **axis_props(top))
                d = int(round((8.5 - r) * 1.6)) + 2
                for i in range(1, d + 1):
                    mat = "blackstone" if i < d * .5 else "basalt" if i < d - 1 else "magma_block"
                    self.put(x, y0 - i, z, mat, **axis_props(mat))
                if d > 8 and noise(x, z, 105) > .8:
                    self.drip(x, y0 - d - 1, z)
        for z in range(ledge_c - 8, bridge_end + 1):
            for x in range(c - 1, c + 2):
                self.put(x, y0, z, "polished_blackstone_bricks")
        for side in (-1, 1):                             # ruined gateposts where the bridge starts
            x = c + side * 3
            h = 9 if side < 0 else 5
            for y in range(y0 + 1, y0 + h):
                self.put(x, y, bridge_end - 1, "polished_blackstone_bricks" if y % 4 else "chiseled_polished_blackstone")
            self.put(x, y0 + h, bridge_end - 1, "polished_blackstone_wall")
            if side < 0:
                self.lantern(x, y0 + h + 1, bridge_end - 1)
            else:
                for (dx, dz) in ((1, 0), (2, 1), (1, 2)):
                    self.put(x + dx, y0 + 1, bridge_end - 1 + dz, "cracked_polished_blackstone_bricks")
        for (ox, oz, h) in ((-6, 3, 4), (6, 2, 2), (-5, -4, 3), (5, -5, 5), (0, 7, 1)):
            for y in range(y0 + 1, y0 + 1 + h):
                self.put(c + ox, y, ledge_c + oz, "polished_blackstone_bricks" if y % 2 else "blackstone")
            self.slab(c + ox + 1, y0 + 1, ledge_c + oz, "polished_blackstone")
        self.put(c, y0 + 1, ledge_c + 3, "soul_campfire", lit=True, facing="north", signal_fire=False, waterlogged=False)
        for (dx, dz) in ((-2, 3), (2, 3), (0, 5)):
            self.slab(c + dx, y0 + 1, ledge_c + dz, "polished_blackstone")
        self.put(c - 3, y0 + 1, ledge_c + 5, "skeleton_skull", rotation=6)
        self.put(c + 4, y0 + 1, ledge_c - 1, "skeleton_skull", rotation=11)
        for (dx, dz) in ((-7, 0), (7, -1)):
            self.put(c + dx, y0 + 1, ledge_c + dz, "polished_blackstone_wall")
            self.lantern(c + dx, y0 + 2, ledge_c + dz)
        return ledge_c

    # ================================================================ the floors
    def slab_floor(self, y):
        for x in range(self.x0 + 1, self.x1):
            for z in range(self.z0 + 1, self.z1):
                self.put(x, y, z, "polished_blackstone_bricks")

    def floor_base(self, y, top, torches):
        """Ceiling ribs and wall pilasters shared by every floor between slab y and ceiling block row top."""
        x0, x1, z0, z1 = self.x0, self.x1, self.z0, self.z1
        for i in range(8, N - 1, 8):
            for j in range(1, N - 1):
                for (x, z) in ((x0 + i, z0 + j), (x0 + j, z0 + i)):
                    if self.get(x, top, z) is None:
                        self.slab(x, top, z, "polished_blackstone_brick", "top")
        for i in range(8, N - 1, 8):
            for (x, z, d) in ((x0 + i, z0 + 1, "south"), (x0 + i, z1 - 1, "north"), (x0 + 1, z0 + i, "east"),
                              (x1 - 1, z0 + i, "west")):
                if x == x1 - 1 and abs(z - self.tz) < 3:
                    continue
                for yy in range(y + 1, top + 1):
                    self.put(x, yy, z, "chiseled_polished_blackstone" if yy in (y + 1, top) else
                             "polished_blackstone_bricks")
                fx, fz = HORIZ[d]
                if torches:
                    self.put(x + fx, top - 2, z + fz, "soul_wall_torch", facing=d)
                else:
                    self.lantern(x + fx, y + 1, z + fz)

    def pillar(self, x, z, y, top, shaft="polished_basalt", light="shroomlight"):
        """A column: stepped 3x3 base, a fluted shaft, a flared capital. y is the floor, top the ceiling row."""
        for dx in range(-1, 2):
            for dz in range(-1, 2):
                self.put(x + dx, y + 1, z + dz, "polished_blackstone_bricks")
                self.put(x + dx, top - 1, z + dz, "chiseled_polished_blackstone")
                self.put(x + dx, top, z + dz, "polished_blackstone_bricks")
        for dx, dz in HORIZ.values():
            self.stairs(x + 2 * dx, y + 1, z + 2 * dz, "polished_blackstone_brick", facing_from(-dx, -dz))
            self.stairs(x + 2 * dx, top - 1, z + 2 * dz, "polished_blackstone_brick", facing_from(-dx, -dz), "top")
            for yy in range(y + 2, top - 1):
                self.put(x + dx, yy, z + dz, "polished_blackstone_wall")
        for yy in range(y + 2, top - 1):
            self.put(x, yy, z, shaft, **axis_props(shaft))
        if top - y > 9:
            self.put(x, y + (top - y) // 2 + 1, z, light)

    def floor0(self, y, top):
        """The Gate Hall."""
        c, x0, x1, z0, z1 = self.c, self.x0, self.x1, self.z0, self.z1
        for x in range(x0 + 1, x1):
            for z in range(z0 + 1, z1):
                g = (x - x0) % 8 == 0 or (z - z0) % 8 == 0
                self.put(x, y, z, "polished_blackstone_bricks" if g else
                         ("polished_deepslate" if (x + z) % 2 else "deepslate_tiles") if noise(x, z, 110) > .1
                         else "cracked_deepslate_tiles")
        self.floor_base(y, top, True)
        for x in range(c - 7, c + 8):                    # the great seal
            for z in range(c - 7, c + 8):
                r = math.hypot(x - c, z - c)
                if r > 7.3:
                    continue
                a = math.atan2(z - c, x - c)
                m = "shroomlight" if r < 1.5 else "crying_obsidian" if r < 2.5 or r >= 6.5 else \
                    "gilded_blackstone" if abs(math.sin(a * 4.5)) < .18 else \
                    "red_nether_bricks" if 4.4 <= r < 5.3 else "chiseled_polished_blackstone"
                self.put(x, y, z, m)
        for (dx, dz) in ((7, 0), (-7, 0), (0, -7), (5, 5), (-5, 5), (5, -5), (-5, -5)):
            self.put(c + dx, y + 1, c + dz, "polished_blackstone_wall")
            self.candle(c + dx, y + 2, c + dz, 111)
        for z in range(c + 8, z1):                       # the runner from the gate to the seal
            for x in range(c - 2, c + 3):
                self.put(x, y + 1, z, "red_carpet" if abs(x - c) <= 1 else "black_carpet")
        for px in (c - 8, c + 8, c - 18, c + 18):        # colonnades
            for pz in range(z0 + 8, z1 - 3, 8):
                if abs(px - c) < 10 and abs(pz - c) < 10:
                    continue
                self.pillar(px, pz, y, top)
        for pz in range(c + 12, z1 - 6, 8):
            for px in (c - 4, c + 4):
                self.brazier(px, y + 1, pz)
        for pz in range(z0 + 12, c - 8, 16):
            self.hanging_chandelier(c, pz, top, 2)
        self.hanging_chandelier(c - 13, c, top, 2)
        self.hanging_chandelier(c + 13, c, top, 2)
        for side in (-1, 1):                             # guardians inside the gate, facing in
            self.guardian(c + side * 7, y + 1, z1 - 5, "north")
        # cells along the west wall: iron bars, chains, the bones of those who came before
        for cz in range(z0 + 3, z1 - 6, 6):
            xa, xb = x0 + 1, x0 + 5
            for yy in range(y + 1, y + 5):
                for x in range(xa, xb + 1):
                    self.put(x, yy, cz, "polished_blackstone_bricks")
                for z in range(cz + 1, cz + 6):
                    self.bars(xb, yy, z, "z")
            for x in range(xa, xb + 1):
                for z in range(cz, cz + 6):
                    self.put(x, y + 5, z, "polished_blackstone_bricks")
            self.chain(xa, y + 4, cz + 2)
            self.chain(xa, y + 3, cz + 2)
            if noise(cz, 1, 112) > .4:
                self.put(xa + 1, y + 1, cz + 3, "skeleton_skull", rotation=int(noise(cz, 2, 112) * 15))
            if noise(cz, 3, 112) > .5:
                self.put(xa, y + 1, cz + 1, "bone_block", axis="x")
            self.put(xa + 2, y, cz + 4, "soul_sand")
            self.put(xa + 2, y + 1, cz + 4, "soul_fire")
        # the north wall: the Cube's sigil carved large
        for x in range(c - 10, c + 11):
            for yy in range(y + 1, top):
                r = math.hypot(x - c, (yy - (y + 4.5)) * 1.3)
                if r > 9.5:
                    continue
                a = math.atan2(yy - (y + 4.5), x - c)
                if r >= 8.5:
                    m = "crying_obsidian"
                elif abs(math.sin(a * 2.5)) < .22 and r > 2:
                    m = "red_nether_bricks"
                elif r < 1.6:
                    m = "shroomlight"
                else:
                    m = "polished_blackstone" if r > 4 else "chiseled_polished_blackstone"
                self.put(x, yy, z0 + 1, m)

    def floor1(self, y, top):
        """The Rebirth Hall: pods in rings round a great tank, sculk creeping over everything."""
        c, x0, x1, z0, z1 = self.c, self.x0, self.x1, self.z0, self.z1
        for x in range(x0 + 1, x1):
            for z in range(z0 + 1, z1):
                r = math.hypot(x - c, z - c)
                sculk = noise(x // 2, z // 2, 120) * 30 > r - 10 + noise(x, z, 121) * 8
                self.put(x, y, z, "sculk" if sculk else "deepslate_tiles" if (x + z) % 3 else "polished_deepslate")
        self.floor_base(y, top, False)
        for yy in range(y + 1, top + 1):                 # the great tank
            for x in range(c - 5, c + 6):
                for z in range(c - 5, c + 6):
                    r = math.hypot(x - c, z - c)
                    if r > 5.3:
                        continue
                    if yy in (y + 1, top):
                        self.put(x, yy, z, "chiseled_polished_blackstone" if r > 4.2 else "polished_blackstone_bricks")
                    elif r > 4.3:
                        self.put(x, yy, z, "polished_blackstone_bricks" if (yy - y) % 4 == 0 else "red_stained_glass")
                    elif r < 1.2 and y + 3 <= yy <= top - 2:
                        # the one taking shape inside: a dark core round a burning heart
                        self.put(x, yy, z, "shroomlight" if yy == y + 5 else "crying_obsidian" if yy > y + 6
                                 else "black_concrete")
                    elif r < 2.2 and yy in (y + 5, y + 6):
                        self.put(x, yy, z, "black_stained_glass")
                    else:
                        self.put(x, yy, z, "water", level=0)
        for dx, dz in HORIZ.values():                    # pipes from the tank out to the pods
            for k in range(6, 25):
                if self.get(c + dx * k, top - 1, c + dz * k) is None:
                    self.chain(c + dx * k, top - 1, c + dz * k, "x" if dx else "z")
        for px in range(c - 21, c + 22, 7):              # pods
            for pz in range(c - 21, c + 22, 7):
                if math.hypot(px - c, pz - c) < 9:
                    continue
                self.pod(px, pz, y, top, int(noise(px, pz, 122) * 10))
        for z in range(z0 + 3, z1 - 2, 4):               # stations along the west wall
            if self.get(x0 + 2, y + 1, z) is not None:
                continue
            k = (z // 4) % 3
            self.put(x0 + 2, y + 1, z, ["water_cauldron", "brewing_stand", "lectern"][k],
                     **[{"level": 3}, {}, {"facing": "east", "has_book": True, "powered": False}][k])

    def pod(self, x, z, y, top, kind):
        """A rebirth pod: a glass column of fluid on a glowing plinth, capped, chained to the pipes."""
        broken = kind < 2
        for dx in range(-1, 2):
            for dz in range(-1, 2):
                self.put(x + dx, y + 1, z + dz, "polished_blackstone_bricks")
                self.put(x + dx, y + 6, z + dz, "chiseled_polished_blackstone" if (dx, dz) == (0, 0)
                         else "polished_blackstone_bricks")
        self.put(x, y + 1, z, "shroomlight")
        for dx, dz in HORIZ.values():
            self.stairs(x + 2 * dx, y + 1, z + 2 * dz, "polished_blackstone_brick", facing_from(-dx, -dz))
            self.stairs(x + 2 * dx, y + 6, z + 2 * dz, "polished_blackstone_brick", facing_from(-dx, -dz), "top")
        for yy in range(y + 2, y + 6):
            for dx in range(-1, 2):
                for dz in range(-1, 2):
                    if (dx, dz) == (0, 0):
                        continue
                    if broken and noise(x + dx * 3, yy + dz, 124) > .45:
                        if yy == y + 2:
                            self.put(x + dx, yy, z + dz, "sculk_vein", down=True, waterlogged=False)
                        continue
                    corner = abs(dx) == 1 and abs(dz) == 1
                    self.put(x + dx, yy, z + dz, "polished_blackstone_wall" if corner else "red_stained_glass")
            if broken:
                continue
            if kind >= 6 and yy in (y + 3, y + 4):
                self.put(x, yy, z, "black_stained_glass")   # someone is in there
            else:
                self.put(x, yy, z, "water", level=0)
        if broken:
            self.put(x, y + 2, z, "skeleton_skull", rotation=int(noise(x, z, 125) * 15))
        for yy in range(y + 7, top):
            self.chain(x, yy, z)

    NINE = [
        # theme, floor, wall, column, light
        ("bomb", "blackstone", "cracked_polished_blackstone_bricks", "magma_block", "shroomlight"),
        ("storm", "oxidized_cut_copper", "weathered_copper", "oxidized_copper", "sea_lantern"),
        ("wing", "bone_block", "smooth_quartz", "quartz_pillar", "pearlescent_froglight"),
        ("soul", "soul_soil", "deepslate_bricks", "sculk", "soul_lantern"),
        ("arms", "polished_andesite", "iron_block", "polished_blackstone_bricks", "lantern"),
        ("frost", "packed_ice", "blue_ice", "snow_block", "sea_lantern"),
        ("thorn", "crimson_nylium", "crimson_planks", "crimson_stem", "shroomlight"),
        ("plague", "warped_nylium", "warped_planks", "warped_stem", "verdant_froglight"),
        ("gates", "obsidian", "polished_blackstone_bricks", "crying_obsidian", "shroomlight"),
    ]

    def floor2(self, y, top):
        """The Nine Gates: nine sealed chambers in a 3 x 3 grid, each in its own element."""
        x0, x1, z0, z1 = self.x0, self.x1, self.z0, self.z1
        for x in range(x0 + 1, x1):
            for z in range(z0 + 1, z1):
                self.put(x, y, z, "polished_blackstone_bricks" if (x + z) % 4 else "chiseled_polished_blackstone")
        self.floor_base(y, top, True)
        size, gap, edge = 15, 2, 3
        starts = [x0 + 1 + edge + i * (size + gap) for i in range(3)]
        order = [(0, 0), (1, 0), (2, 0), (0, 1), (2, 1), (0, 2), (1, 2), (2, 2), (1, 1)]   # the ninth in the middle
        for n, (gi, gj) in enumerate(order):
            self.chamber(starts[gi], starts[gj], size, y, top, self.NINE[n], n + 1)
        corridors_z = [starts[1] - 1, starts[2] - 1, z1 - 2]
        corridors_x = [starts[1] - 1, starts[2] - 1, x1 - 2, x0 + 2]
        for x in range(x0 + 2, x1 - 1):
            for zz in corridors_z:
                if self.get(x, y + 1, zz) is None:
                    self.put(x, y + 1, zz, "red_carpet")
        for z in range(z0 + 2, z1 - 1):
            for xx in corridors_x:
                if self.get(xx, y + 1, z) is None:
                    self.put(xx, y + 1, z, "red_carpet")
        for zz in corridors_z:
            for x in range(x0 + 3, x1 - 2, 6):
                if self.get(x, top, zz) is None or self.get(x, top, zz).endswith("slab"):
                    self.chain(x, top - 1, zz) if self.get(x, top - 1, zz) is None else None
                    self.lantern(x, top - 2, zz, hanging=True) if self.get(x, top - 2, zz) is None else None

    def chamber(self, xa, za, size, y, top, theme, number):
        name, floor, wall, column, light = theme
        xb, zb = xa + size - 1, za + size - 1
        cx, cz = xa + size // 2, za + size // 2
        self.keepers[number - 1] = (cx, y + 2, cz)      # T1.4: the gate keeper stands on the dais
        for x in range(xa, xb + 1):
            for z in range(za, zb + 1):
                on_wall = x in (xa, xb) or z in (za, zb)
                for yy in range(y + 1, top + 1):
                    if on_wall:
                        band = yy in (y + 1, top) or (yy - y) % 4 == 0
                        m = "polished_blackstone_bricks" if band else wall
                        self.put(x, yy, z, m, **axis_props(m))
                    else:
                        self.clear(x, yy, z)
                if not on_wall:
                    self.put(x, y, z, floor, **axis_props(floor))
        for (x, z) in ((xa + 1, za + 1), (xb - 1, za + 1), (xa + 1, zb - 1), (xb - 1, zb - 1)):
            for yy in range(y + 1, top + 1):
                self.put(x, yy, z, column, **axis_props(column))
            if light in ("soul_lantern", "lantern"):
                self.lantern(x + (1 if x == xa + 1 else -1), y + 1, z, soul=light == "soul_lantern")
            else:
                self.put(x, top - 2, z, light, **axis_props(light))
        for x in range(cx - 3, cx + 4):                  # the keeper's dais
            for z in range(cz - 3, cz + 4):
                r = max(abs(x - cx), abs(z - cz))
                if r == 3:
                    self.slab(x, y + 1, z, "polished_blackstone_brick")
                elif r <= 2:
                    self.put(x, y + 1, z, "chiseled_polished_blackstone" if r == 0 else "polished_blackstone_bricks")
        self.put(cx, y + 1, cz, light if light not in ("soul_lantern", "lantern") else "shroomlight", **axis_props(light))
        getattr(self, "deco_" + name)(xa, za, xb, zb, cx, cz, y, top)
        # the gate in the south wall, framed in the chamber's own stone, its number lit above
        for x in range(cx - 2, cx + 3):
            for yy in range(y + 1, y + 7):
                self.clear(x, yy, zb)
            for yy in (y + 5, y + 6):
                self.bars(x, yy, zb, "x")                # half-lowered: sealed until its keeper falls
        fz = zb + 1 if zb + 1 < self.z1 else zb
        for x in range(cx - 3, cx + 4):
            for yy in range(y + 1, y + 9):
                if abs(x - cx) == 3 or yy >= y + 7:
                    m = "chiseled_polished_blackstone" if abs(x - cx) == 3 and yy in (y + 1, y + 8) else column
                    self.put(x, yy, fz, m, **axis_props(m))
        for k in range(number):
            self.put(cx - 4 + k, y + 9, fz, "shroomlight")
        for side in (-5, 5):
            if fz != zb and self.get(cx + side, y + 1, fz) is None:
                self.put(cx + side, y + 1, fz, "polished_blackstone_wall")
                self.put(cx + side, y + 2, fz, "campfire" if name == "bomb" else "soul_campfire", lit=True,
                         facing="north", signal_fire=False, waterlogged=False)

    def free(self, x, y, z):
        return self.get(x, y, z) is None

    def deco_bomb(self, xa, za, xb, zb, cx, cz, y, top):
        """Scorched: blast craters, coal, smouldering magma in the walls."""
        for (ox, oz) in ((-4, -4), (4, 3), (-3, 4), (3, -3)):
            for dx in range(-2, 3):
                for dz in range(-2, 3):
                    r = math.hypot(dx, dz)
                    if r < 2.3:
                        self.put(cx + ox + dx, y, cz + oz + dz, "magma_block" if r < 1 else "coal_block" if r < 1.8
                                 else "blackstone")
        for x in range(xa + 1, xb):
            for z in range(za + 1, zb):
                if noise(x, z, 140) > .88 and self.free(x, y + 1, z):
                    self.slab(x, y + 1, z, "blackstone")
        for yy in range(y + 2, top - 1, 3):
            self.put(xa, yy, cz, "magma_block")
            self.put(xb, yy, cz, "magma_block")

    def deco_storm(self, xa, za, xb, zb, cx, cz, y, top):
        """Copper columns crowned with lightning rods; rods hanging from a lamp-studded ceiling."""
        for (x, z) in ((cx - 4, cz), (cx + 4, cz), (cx, cz - 4), (cx - 4, cz - 4), (cx + 4, cz + 4),
                       (cx + 4, cz - 4), (cx - 4, cz + 4)):
            for yy in range(y + 1, y + 4):
                self.put(x, yy, z, "oxidized_cut_copper")
            self.put(x, y + 4, z, "lightning_rod", facing="up", powered=False, waterlogged=False)
        for x in range(xa + 2, xb - 1, 3):
            for z in range(za + 2, zb - 1, 3):
                self.put(x, top, z, "sea_lantern")
                if self.free(x + 1, top - 1, z):
                    self.put(x + 1, top - 1, z, "lightning_rod", facing="down", powered=False, waterlogged=False)

    def deco_wing(self, xa, za, xb, zb, cx, cz, y, top):
        """A roost: great bone ribs arching over, white feathers drifted on the floor."""
        for z in range(za + 2, zb - 1, 3):
            for x in range(xa + 1, xb):
                t = (x - xa) / (xb - xa)
                self.put(x, y + 2 + int(round(math.sin(math.pi * t) * (top - y - 3))), z, "bone_block", axis="x")
            for yy in range(y + 1, y + 3):
                self.put(xa + 1, yy, z, "bone_block", axis="y")
                self.put(xb - 1, yy, z, "bone_block", axis="y")
        for x in range(xa + 1, xb):
            for z in range(za + 1, zb):
                if noise(x, z, 150) > .72 and self.free(x, y + 1, z):
                    self.put(x, y + 1, z, "white_carpet")
        for (x, z) in ((cx - 2, cz - 5), (cx + 2, cz + 5), (cx + 5, cz - 1)):
            self.put(x, y + 1, z, "white_wool")
            self.put(x, y + 2, z, "white_carpet")

    def deco_soul(self, xa, za, xb, zb, cx, cz, y, top):
        """The deep dark: sculk over the floor and walls, soul fire, sensors and shriekers."""
        for x in range(xa + 1, xb):
            for z in range(za + 1, zb):
                if noise(x, z, 160) > .55:
                    self.put(x, y, z, "sculk")
                if noise(x, z, 161) > .94 and self.free(x, y + 1, z):
                    self.put(x, y + 1, z, "sculk_sensor", sculk_sensor_phase="inactive", power=0, waterlogged=False)
                elif noise(x, z, 162) > .9 and self.free(x, y + 1, z):
                    self.put(x, y, z, "soul_soil")
                    self.put(x, y + 1, z, "soul_fire")
        for (x, z) in ((cx - 4, cz - 4), (cx + 4, cz + 4)):
            self.put(x, y + 1, z, "sculk_catalyst", bloom=False)
        for (x, z) in ((cx + 4, cz - 4), (cx - 4, cz + 4)):
            self.put(x, y + 1, z, "sculk_shrieker", can_summon=False, shrieking=False, waterlogged=False)
        for yy in range(y + 2, top):
            for z in range(za + 2, zb - 1):
                if noise(z, yy, 163) > .7:
                    self.put(xa + 1, yy, z, "sculk_vein", west=True, waterlogged=False) if self.free(xa + 1, yy, z) \
                        else None

    def deco_arms(self, xa, za, xb, zb, cx, cz, y, top):
        """A forge of many hands: a forest of hanging chains, anvils, a blast furnace."""
        for x in range(xa + 2, xb - 1, 2):
            for z in range(za + 2, zb - 1, 2):
                if abs(x - cx) <= 3 and abs(z - cz) <= 3:
                    continue
                drop = 2 + int(noise(x, z, 170) * (top - y - 4))
                for yy in range(top - drop, top + 1):
                    self.chain(x, yy, z)
                if noise(x, z, 171) > .6:
                    self.lantern(x, top - drop - 1, z, hanging=True, soul=False)
        for (x, z) in ((cx - 5, cz + 4), (cx + 5, cz - 4), (cx + 4, cz + 5)):
            self.put(x, y + 1, z, "anvil", facing="north")
        self.put(cx - 5, y + 1, cz - 5, "blast_furnace", facing="east", lit=True)
        self.put(cx - 5, y + 2, cz - 5, "iron_block")

    def deco_frost(self, xa, za, xb, zb, cx, cz, y, top):
        """Ice: frozen spikes up from the floor and down from the ceiling, snow drifts."""
        for k in range(12):
            x = xa + 2 + int(noise(k, 1, 180) * (xb - xa - 4))
            z = za + 2 + int(noise(k, 2, 180) * (zb - za - 4))
            if abs(x - cx) <= 3 and abs(z - cz) <= 3:
                continue
            h = 2 + int(noise(k, 3, 180) * 4)
            for yy in range(y + 1, y + 1 + h):
                self.put(x, yy, z, "packed_ice" if yy < y + h else "blue_ice")
            for yy in range(top - h + 1, top + 1):
                self.put(x + 1, yy, z + 1, "packed_ice")
        for x in range(xa + 1, xb):
            for z in range(za + 1, zb):
                if noise(x, z, 181) > .6 and self.free(x, y + 1, z):
                    self.put(x, y + 1, z, "snow", layers=1 + int(noise(x, z, 182) * 3))

    def deco_thorn(self, xa, za, xb, zb, cx, cz, y, top):
        """Crimson growth: vines hanging from wart, roots and fungus on the floor."""
        for x in range(xa + 1, xb):
            for z in range(za + 1, zb):
                n = noise(x, z, 190)
                if n > .78 and self.free(x, top, z):
                    self.put(x, top, z, "nether_wart_block")
                    ln = 1 + int(noise(x, z, 191) * 5)
                    for k in range(ln):
                        yy = top - 1 - k
                        if not self.free(x, yy, z):
                            break
                        if k == ln - 1:
                            self.put(x, yy, z, "weeping_vines", age=20)
                        else:
                            self.put(x, yy, z, "weeping_vines_plant")
                elif n < .12 and self.free(x, y + 1, z):
                    self.put(x, y + 1, z, "crimson_roots")
                elif .5 < n < .53 and self.free(x, y + 1, z):
                    self.put(x, y + 1, z, "crimson_fungus")

    def deco_plague(self, xa, za, xb, zb, cx, cz, y, top):
        """Green rot: bubbling cauldrons over sickly light, warped growth."""
        for (x, z) in ((cx - 4, cz - 4), (cx + 4, cz - 4), (cx - 4, cz + 4), (cx + 4, cz + 4)):
            self.put(x, y + 1, z, "water_cauldron", level=3)
            self.put(x, y, z, "verdant_froglight", axis="y")
        for x in range(xa + 1, xb):
            for z in range(za + 1, zb):
                n = noise(x, z, 200)
                if n > .85 and self.free(x, y + 1, z):
                    self.put(x, y + 1, z, "warped_roots")
                elif n < .08 and self.free(x, y + 1, z):
                    self.put(x, y + 1, z, "twisting_vines", age=20)
                elif .4 < n < .43 and self.free(x, top - 1, z):
                    self.put(x, top, z, "warped_wart_block")
                    self.put(x, top - 1, z, "shroomlight")

    def deco_gates(self, xa, za, xb, zb, cx, cz, y, top):
        """The ninth gate, the keystone: eight burning keys round a book on a raised altar."""
        for k in range(8):
            a = k * math.pi / 4
            x, z = int(round(cx + 5 * math.cos(a))), int(round(cz + 5 * math.sin(a)))
            self.put(x, y + 1, z, "polished_blackstone_wall")
            self.put(x, y + 2, z, "crying_obsidian")
            self.candle(x, y + 3, z, 210)
        # the book at the back of the dais, so its keeper (the Necromancer Demon) can stand before it
        self.put(cx, y + 2, cz - 2, "lectern", facing="south", has_book=True, powered=False)
        self.put(cx, y + 2, cz, "air")                   # explicit air: clears the old lectern when a live server updates
        self.hanging_chandelier(cx, cz, top, 2)

    def floor3(self, y, top):
        """The Shade's Room: library and laboratory, lit by candles and one hanging world."""
        c, x0, x1, z0, z1 = self.c, self.x0, self.x1, self.z0, self.z1
        for x in range(x0 + 1, x1):
            for z in range(z0 + 1, z1):
                self.put(x, y, z, "dark_oak_planks" if (x // 2 + z) % 5 else "polished_deepslate")
        self.floor_base(y, top, False)
        for i in range(1, N - 1):                        # shelves floor to ceiling on every wall, with ladders
            for (x, z, f) in ((x0 + i, z0 + 1, "south"), (x0 + i, z1 - 1, "north"), (x0 + 1, z0 + i, "east"),
                              (x1 - 1, z0 + i, "west")):
                if not self.free(x, y + 2, z) or (x == x1 - 1 and abs(z - self.tz) < 3):
                    continue
                for yy in range(y + 1, top):
                    if noise(x + yy, z, 220) > .7:
                        self.put(x, yy, z, "chiseled_bookshelf", facing=f, slot_0_occupied=True, slot_2_occupied=True,
                                 slot_4_occupied=noise(x, yy, 221) > .5)
                    else:
                        self.put(x, yy, z, "bookshelf")
                fx, fz = HORIZ[f]
                if i % 9 == 4:
                    for yy in range(y + 1, top):
                        self.put(x + fx, yy, z + fz, "ladder", facing=f, waterlogged=False)
        for side in (-1, 1):                             # free-standing rows
            for row in range(z0 + 5, z1 - 4, 5):
                for k in range(6, 22):
                    x = c + side * k
                    for yy in range(y + 1, y + 5):
                        if noise(x, yy, 222) > .25:
                            self.put(x, yy, row, "bookshelf")
                        else:
                            self.put(x, yy, row, "chiseled_bookshelf", facing="south", slot_1_occupied=True,
                                     slot_3_occupied=True)
                    self.slab(x, y + 5, row, "dark_oak")
                    if noise(x, row, 223) > .7:
                        self.candle(x, y + 6, row, 224)
        for x in range(c - 9, c + 10):                   # the study: a clearing on a red rug
            for z in range(c - 9, c + 10):
                r = math.hypot(x - c, z - c)
                if r >= 9:
                    continue
                self.put(x, y, z, "red_wool" if r < 7 else "black_wool" if r < 8 else "polished_deepslate")
                for yy in range(y + 1, y + 7):
                    if self.get(x, yy, z) in SHELVES + CANDLES:
                        self.clear(x, yy, z)
        for x in range(c - 3, c + 4):                    # a round table with candles and a lectern
            for z in range(c - 3, c + 4):
                if math.hypot(x - c, z - c) < 3.3:
                    self.slab(x, y + 1, z, "dark_oak", "top")
                    if noise(x, z, 225) > .6:
                        self.candle(x, y + 2, z, 226)
        for k in range(8):
            a = k * math.pi / 4
            ca, sa = math.cos(a), math.sin(a)
            x, z = int(round(c + 4.5 * ca)), int(round(c + 4.5 * sa))
            self.stairs(x, y + 1, z, "dark_oak", facing_from(int(round(ca)) if abs(ca) > .5 else 0,
                                                             int(round(sa)) if abs(sa) > .5 else 0))
        self.put(c, y + 2, c, "lectern", facing="south", has_book=True, powered=False)
        oy = top - 4                                     # the orrery: a red world of glass round a burning core
        for dx in range(-2, 3):
            for dy in range(-2, 3):
                for dz in range(-2, 3):
                    r = math.sqrt(dx * dx + dy * dy + dz * dz)
                    if r <= 2.3:
                        self.put(c + dx, oy + dy, c + dz, "shroomlight" if r < 1 else "red_stained_glass")
        for yy in range(oy + 3, top + 1):
            self.chain(c, yy, c)
        for (ox, oz, m) in ((6, 0, "crying_obsidian"), (-4, 4, "gilded_blackstone"), (0, -7, "sea_lantern")):
            self.put(c + ox, oy, c + oz, m)
            for yy in range(oy + 1, top + 1):
                self.chain(c + ox, yy, c + oz)
        for x in range(x0 + 3, x0 + 14):                 # the laboratory in the north-west corner
            for z in range(z0 + 2, z0 + 8):
                for yy in range(y + 1, y + 7):
                    if self.get(x, yy, z) in SHELVES + CANDLES:
                        self.clear(x, yy, z)
            k = (x - x0) % 4
            self.put(x, y + 1, z0 + 3, "polished_blackstone_bricks")
            self.put(x, y + 2, z0 + 3, ["brewing_stand", "water_cauldron", "decorated_pot", "red_stained_glass"][k],
                     **[{}, {"level": 2}, {"facing": "south", "cracked": False, "waterlogged": False}, {}][k])
        for (x, z) in ((x0 + 4, z0 + 6), (x0 + 9, z0 + 6), (x0 + 12, z0 + 6)):
            self.put(x, y + 1, z, "barrel", facing="up", open=False)
            self.put(x, y + 2, z, "barrel", facing="up", open=False)
        for x in range(x0 + 3, x1 - 2):
            for z in range(z0 + 3, z1 - 2):
                if noise(x, z, 227) > .97 and self.free(x, y + 1, z):
                    self.candle(x, y + 1, z, 228)

    def floor4(self, y, top):
        """Throne of the Book: a tall nave of columns and arches, the throne and the great open book."""
        c, x0, x1, z0, z1 = self.c, self.x0, self.x1, self.z0, self.z1
        for x in range(x0 + 1, x1):
            for z in range(z0 + 1, z1):
                nave = abs(x - c) <= 8
                self.put(x, y, z, ("polished_blackstone" if (x + z) % 2 else "polished_blackstone_bricks") if nave
                         else "deepslate_tiles" if noise(x, z, 230) > .1 else "cracked_deepslate_tiles")
        self.floor_base(y, top, True)
        for z in range(z0 + 13, z1):
            for x in range(c - 3, c + 4):
                self.put(x, y + 1, z, "red_carpet" if abs(x - c) <= 2 else "black_carpet")
        cols = list(range(z0 + 15, z1 - 3, 7))
        for side in (-1, 1):                             # columns, banners and pointed arches along the nave
            px = c + side * 10
            for pz in cols:
                self.pillar(px, pz, y, top)
                for yy in (y + 6, y + 10):
                    self.put(px - side * 2, yy, pz, "red_wall_banner", facing="east" if side < 0 else "west")
            for a, b2 in zip(cols, cols[1:]):
                for z in range(a + 2, b2 - 1):
                    rise = int(round(math.sin(math.pi * (z - a) / (b2 - a)) * 3))
                    for yy in range(top - 4 + rise, top + 1):
                        self.put(px, yy, z, "chiseled_polished_blackstone" if yy == top - 4 + rise else
                                 "polished_blackstone_bricks")
        for pz in cols:                                  # arches across the nave
            for x in range(c - 8, c + 9):
                rise = int(round(math.sin(math.pi * (x - (c - 10)) / 20) * 4))
                for yy in range(top - 5 + rise, top + 1):
                    self.put(x, yy, pz, "polished_blackstone_bricks")
        for pz in cols[:-1]:
            self.hanging_chandelier(c, pz + 3, top, 4, arms=3)
        dz0 = z0 + 3                                     # the dais: four steps up to the throne
        for step in range(4):
            w = 11 - step
            zs = dz0 + 8 - step * 2
            for x in range(c - w, c + w + 1):
                for z in range(dz0, zs + 1):
                    if z == zs:
                        self.stairs(x, y + 1 + step, z, "polished_blackstone_brick", "north")
                    else:
                        self.put(x, y + 1 + step, z, "red_nether_bricks" if step == 3 else "polished_blackstone_bricks")
        ty = y + 5                                       # the throne: a tall spiked back, gilded edges
        for x in range(c - 2, c + 3):
            for yy in range(ty, ty + 11):
                edge = abs(x - c) == 2
                if yy > ty + 6 and edge:
                    continue
                self.put(x, yy, dz0, "gilded_blackstone" if edge or yy == ty + 6 else "blackstone")
        for x in range(c - 1, c + 2):
            self.put(x, ty, dz0 + 1, "red_wool")
            self.put(x, ty + 1, dz0 + 1, "red_carpet")
        for x in (c - 2, c + 2):
            self.put(x, ty, dz0 + 1, "blackstone")
            self.put(x, ty + 1, dz0 + 1, "blackstone_wall")
        self.put(c, ty + 7, dz0 + 1, "crying_obsidian")
        self.spike(c, ty + 11, dz0, 5, 1.0)
        for x in (c - 2, c + 2):
            self.spike(x, ty + 7, dz0, 3, .6)
        for side in (-4, 4):
            self.brazier(c + side, ty - 1, dz0 + 2)
        bz = dz0 + 12                                    # the great book, open on its stand
        for x in range(c - 1, c + 2):
            self.put(x, y + 1, bz, "polished_blackstone_wall")
            self.put(x, y + 2, bz, "polished_blackstone_bricks")
        for x in range(c - 5, c + 6):
            for z in range(bz - 2, bz + 3):
                if x == c:
                    self.put(x, y + 3, z, "brown_terracotta")
                    continue
                lift = 1 if abs(x - c) <= 2 else 0
                cover = abs(z - bz) == 2 or abs(x - c) == 5
                self.put(x, y + 3 + lift, z, "brown_terracotta" if cover else "white_wool")
                if not cover and x % 2 == 0:
                    self.put(x, y + 4 + lift, z, "black_carpet")     # lines of writing
        for (x, z) in ((c - 7, bz - 3), (c + 7, bz + 3), (c - 7, bz + 3), (c + 7, bz - 3)):
            self.put(x, y + 1, z, "polished_blackstone_wall")
            self.put(x, y + 2, z, "polished_blackstone_wall")
            self.candle(x, y + 3, z, 231)

    def crown(self):
        """The roof arena: a living wall of flesh-red growth round it, four ways in, four great braziers."""
        c, y1 = self.c, self.y1
        for x in range(self.x0 + 1, self.x1):
            for z in range(self.z0 + 1, self.z1):
                r = math.hypot(x - c, z - c)
                if 24 <= r < 26.5:
                    a = math.degrees(math.atan2(z - c, x - c)) % 360
                    if a < 8 or a > 352 or 172 < a < 188 or 82 < a < 98 or 262 < a < 278:
                        continue
                    h = 2 + int(noise(x // 2, z // 2, 240) * 4)
                    for yy in range(y1 + 1, y1 + 1 + h):
                        n = noise(x, yy * 3 + z, 241)
                        m = "shroomlight" if n > .9 else "nether_wart_block" if n > .4 else \
                            "crimson_hyphae" if n > .15 else "red_nether_bricks"
                        self.put(x, yy, z, m, **axis_props(m))
                    if noise(x, z, 242) > .7:
                        self.put(x, y1 + 1 + h, z, "crimson_roots")
                elif r < 24 and noise(x, z, 243) > .994:
                    self.put(x, y1 + 1, z, "skeleton_skull", rotation=int(noise(x, z, 244) * 15))
        for (dx, dz) in ((26, 2), (-26, 2), (2, 26), (2, -26)):
            self.brazier(c + dx, y1 + 1, c + dz)


# Barrier Particle clouds (T1.3): how many on each floor. None in the Gate Hall, so arriving is safe.
CLOUDS_PER_FLOOR = {1: 2, 2: 3, 3: 2, 4: 2, 5: 2}
CLOUD_SPACING = 14


def pick_clouds(cube):
    """Cloud centres two blocks above each floor, where the air is most open, spread apart.
    Returns (x, y, z) template positions; the script checks each one has room to drift."""
    picked = []
    for k, count in CLOUDS_PER_FLOOR.items():
        y = cube.levels[k] + 2
        cands = []
        for x in range(cube.x0 + 4, cube.x1 - 3, 2):
            for z in range(cube.z0 + 4, cube.z1 - 3, 2):
                box = [(x + dx, y + dy, z + dz) for dx in (-2, 0, 2) for dy in (-1, 0, 1, 2) for dz in (-2, 0, 2)]
                free = sum(1 for q in box if cube.get(*q) is None)
                cands.append((free / len(box), -abs(x - cube.c) - abs(z - cube.c), x, z))
        cands.sort(reverse=True)
        mine = []
        for openness, _, x, z in cands:
            if len(mine) == count:
                break
            if all(abs(x - a) + abs(z - b) >= CLOUD_SPACING for a, _, b in mine):
                assert openness >= .75, (k, x, z, openness)
                mine.append((x, y, z))
        assert len(mine) == count, (k, mine)
        picked += mine
    return picked


def open_arena(cube, y):
    """The clearest 13 x 13 patch of a floor (a gate keeper's chamber is as big), nearest the middle on a tie."""
    best = None
    for x in range(cube.x0 + 8, cube.x1 - 7):
        for z in range(cube.z0 + 8, cube.z1 - 7):
            if any(cube.get(x + dx, y, z + dz) is None for dx in range(-6, 7) for dz in range(-6, 7)):
                continue
            blocked = sum(1 for dx in range(-6, 7) for dz in range(-6, 7) for dy in (1, 2, 3)
                          if (cube.get(x + dx, y + dy, z + dz) or "carpet").endswith("carpet") is False)
            key = (blocked, abs(x - cube.c) + abs(z - cube.c), x, z)
            best = key if best is None or key < best else best
    assert best is not None and best[0] <= 70, (y, best)
    return best[2], best[3]


def landing(cube, x, y, z):
    """Where a party is set down for a fight at (x, y, z): five blocks in front of it (south first), on solid floor
    with two clear blocks to stand in. y is the walking level."""
    def clear(q):
        got = cube.get(*q)
        return got is None or got.endswith("carpet")
    for dz, dx in ((5, 0), (4, 0), (5, 1), (5, -1), (-5, 0), (-4, 0), (0, 5), (0, -5), (4, 2), (4, -2), (3, 0)):
        q = (x + dx, y, z + dz)
        if cube.get(q[0], y - 1, q[2]) not in (None, "air") and clear(q) and clear((q[0], y + 1, q[2])):
            return q
    raise AssertionError(("no landing", x, y, z))


def main():
    cube = Cube()
    cube.beast()
    cube.shell()
    cube.floor0(cube.levels[0], cube.levels[1] - 1)
    for k, fn in enumerate((cube.floor1, cube.floor2, cube.floor3, cube.floor4), start=1):
        lv = cube.levels[k]
        cube.slab_floor(lv)
        fn(lv, cube.levels[k + 1] - 1)
    cube.crown()
    cube.chains_and_horns()
    cube.gate()
    ledge_c = cube.approach()
    cube.tower()
    cube.water()
    cube.crust()

    c, y0 = cube.c, cube.y0
    origin = [-c, WALK_Y - 1 - y0, -ledge_c]

    def world(x, y, z):
        return [x + origin[0], y + origin[1], z + origin[2]]

    spots = {"arrival": world(c, y0 + 1, ledge_c), "gate": world(c, y0 + 1, cube.z1),
             "hall": world(c, y0 + 1, c), "seal": world(c, y0, c), "tower": world(cube.tx + 3, y0 + 1, cube.tz),
             "cube_min": world(cube.x0, y0, cube.z0), "cube_max": world(cube.tx + 4, cube.y1 + 30, cube.z1)}
    for k, lv in enumerate(cube.levels):
        spots[f"floor_{k}"] = world(cube.x1 - 3, lv + 1, cube.tz)
        for dy in (1, 2):                                # every floor's landing spot must be clear to stand in
            got = cube.get(cube.x1 - 3, lv + dy, cube.tz)
            assert got is None or got.endswith("carpet"), (k, dy, got)
    for k in range(9):                                   # T1.4: the nine gate keepers' daises
        x, y, z = cube.keepers[k]
        assert cube.get(x, y - 1, z) is not None and cube.get(x, y, z) in (None, "air") and cube.get(x, y + 1, z) is None, k
        spots[f"keeper_{k}"] = world(x, y, z)
    assert cube.get(c, cube.y1, c) is not None and cube.get(c, cube.y1 + 1, c) is None
    spots["crown"] = world(c, cube.y1 + 1, c)
    # Floor climb (party runs): an open arena on each hall without chambers, and where the party lands for each fight.
    # A spot is the demon's home, a block above the floor as on a keeper's dais, so the Curse marks lie on the floor.
    for k in (0, 1, 3, 4):
        x, z = open_arena(cube, cube.levels[k])
        spots[f"arena_{k}"] = world(x, cube.levels[k] + 2, z)
        spots[f"arena_{k}_entry"] = world(*landing(cube, x, cube.levels[k] + 1, z))
    for k in range(9):
        x, y, z = cube.keepers[k]
        spots[f"keeper_entry_{k}"] = world(*landing(cube, x, y - 1, z))
    for i, (x, y, z) in enumerate(pick_clouds(cube)):
        spots[f"cloud_{i}"] = world(x, y, z)
    erased = cube.erase_old(origin)
    origin = [origin[0] - SIDE, origin[1] - BELOW, origin[2] - SIDE]   # the template's own corner
    n = cube.b.save(DATA / "structure/tartaros/cube.nbt")
    print(f"erased {erased} leftovers of the layout-3 Cube")
    layout = {"version": 4, "floors": FLOOR_NAMES,
              "builds": {"cube": {"template": "arcaneguilds:tartaros/cube", "origin": origin, "spots": spots}}}
    out = DATA / "tartaros/layout.json"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(layout, indent=2) + "\n")
    print(f"cube: {n} blocks, size {cube.SX + 2 * SIDE} x {cube.SY + BELOW} x {cube.SZ + 2 * SIDE}")


if __name__ == "__main__":
    main()
