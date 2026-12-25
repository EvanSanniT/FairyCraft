"""The Royal City's building kit (docs/terraforming/edolas/ROYAL_CITY.md, "The detail rebuild").

The city is painted into a grid of blocks, so a detail can be laid over a wall without caring what drew the wall. At the
end every fence, pane, wall and stair gets the connections and corners Minecraft would give it, and the grid is packed
into boxes. Blocks are written without `minecraft:`. A name starting with ~ is a mix, picked per position (MIX).

Two local frames keep details readable:
- Face: one outside wall. t runs along it, d outward (0 is the wall itself, 1 the block in front), y up.
- Room: one room. u runs along the back wall, v from the back wall to the door side.
Direction tokens in block states: a Face has @O out, @I in, @L lower t, @P higher t; a Room piece has @W to its wall,
@A away from it, @L and @P along it.
"""
import math
import random

DIR = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}
OPP = {"north": "south", "south": "north", "east": "west", "west": "east"}
CW = {"north": "east", "east": "south", "south": "west", "west": "north"}
CCW = {v: k for k, v in CW.items()}
SIDE = {"n": "north", "s": "south", "e": "east", "w": "west"}

MIX = {
    "~lime": [("calcite", 80), ("polished_diorite", 9), ("smooth_quartz", 11)],
    "~quartz": [("quartz_bricks", 86), ("smooth_quartz", 14)],
    "~stone": [("stone_bricks", 72), ("cracked_stone_bricks", 10), ("andesite", 12), ("mossy_stone_bricks", 6)],
    "~slate": [("deepslate_bricks", 74), ("cracked_deepslate_bricks", 12), ("deepslate_tiles", 14)],
    "~sand": [("smooth_sandstone", 82), ("cut_sandstone", 18)],
    "~brick": [("bricks", 88), ("polished_granite", 12)],
    "~pave": [("polished_andesite", 62), ("andesite", 22), ("stone_bricks", 16)],
    "~flower": [("cornflower", 30), ("azure_bluet", 22), ("oxeye_daisy", 18), ("allium", 15), ("blue_orchid", 15)],
    "~pot": [("potted_blue_orchid", 30), ("potted_fern", 25), ("potted_allium", 20), ("potted_azure_bluet", 25)],
}


def noise(x, y, z, salt=0):
    h = (x * 374761393 + y * 668265263 + z * 2147483647 + salt * 1274126177) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1103515245) & 0xFFFFFFFF
    return (h ^ (h >> 16)) % 100


grid = {}


def resolve(block, x, y, z):
    if block[0] != "~":
        return block
    n = noise(x, y, z)
    for name, share in MIX[block]:
        n -= share
        if n < 0:
            return name
    return MIX[block][0][0]


def put(x, y, z, block):
    grid[x, y, z] = resolve(block, x, y, z)


def get(x, y, z):
    b = grid.get((x, y, z))
    return None if b == "air" else b


def fill(x0, y0, z0, x1, y1, z1, block):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                put(x, y, z, block)


def ringwall(x0, y0, z0, x1, y1, z1, block):
    fill(x0, y0, z0, x1, y1, z0, block); fill(x0, y0, z1, x1, y1, z1, block)
    fill(x0, y0, z0, x0, y1, z1, block); fill(x1, y0, z0, x1, y1, z1, block)


def air(x0, y0, z0, x1, y1, z1):
    fill(x0, y0, z0, x1, y1, z1, "air")


def soft(x, y, z, block):
    """Puts a block only where there is nothing yet."""
    if get(x, y, z) is None:
        put(x, y, z, block)


# ---- outside walls ----
class Face:
    def __init__(self, side, x0, z0, x1, z1):
        self.side, self.x0, self.z0, self.x1, self.z1 = side, x0, z0, x1, z1
        self.along_x = side in "ns"
        self.a, self.b = (x0, x1) if self.along_x else (z0, z1)
        out = SIDE[side]
        self.dirs = {"@O": out, "@I": OPP[out], "@L": "west" if self.along_x else "north", "@P": "east" if self.along_x else "south"}
        self.axis = "x" if self.along_x else "z"

    def at(self, t, d):
        return {"n": (t, self.z0 - d), "s": (t, self.z1 + d), "w": (self.x0 - d, t), "e": (self.x1 + d, t)}[self.side]

    def put(self, t, d, y, block):
        for k, v in self.dirs.items():
            block = block.replace(k, v)
        x, z = self.at(t, d)
        put(x, y, z, block.replace("@axis", self.axis))

    def soft(self, t, d, y, block):
        x, z = self.at(t, d)
        if get(x, y, z) is None:
            self.put(t, d, y, block)

    def run(self, t0, t1, d, y0, y1, block):
        for t in range(t0, t1 + 1):
            for y in range(y0, y1 + 1):
                self.put(t, d, y, block)


def faces(x0, z0, x1, z1):
    return [Face(s, x0, z0, x1, z1) for s in "nswe"]


class Style:
    """What a building is made of: ground and upper walls, posts, trim (a stair family), roof (a stair family), wood."""

    def __init__(self, ground, upper, post, trim, roof, wood="spruce", verge=None, plinth="stone_brick", beam=None):
        self.ground, self.upper, self.post, self.trim, self.roof = ground, upper, post, trim, roof
        self.wood, self.verge, self.plinth, self.beam = wood, verge or trim, plinth, beam


ROYAL = "dark_prismarine"
TEAL = "waxed_oxidized_cut_copper"
PATINA = "waxed_weathered_cut_copper"
BRASS = "waxed_cut_copper"
FULL = {"quartz": "smooth_quartz", "stone_brick": "stone_bricks", "spruce": "spruce_planks", "dark_oak": "dark_oak_planks",
        "deepslate_brick": "deepslate_bricks", "deepslate_tile": "deepslate_tiles", "smooth_sandstone": "smooth_sandstone",
        "polished_andesite": "polished_andesite", "brick": "bricks", "polished_blackstone": "polished_blackstone",
        "polished_blackstone_brick": "polished_blackstone_bricks", "sandstone": "sandstone", "diorite": "diorite", "oak": "oak_planks",
        "birch": "birch_planks", "polished_diorite": "polished_diorite", "smooth_quartz": "smooth_quartz", "warped": "warped_planks"}


WALLS = {"quartz": "diorite_wall", "polished_andesite": "andesite_wall", "smooth_sandstone": "sandstone_wall"}


def wallof(family):
    return WALLS.get(family, family + "_wall")


def full(family):
    return FULL.get(family, family)


def window(f, t, y, h, style, rng=None, wide=1, box=False, shutters=False, glass="light_blue_stained_glass_pane"):
    """A window set back in the wall: panes, an upside-down stair lintel and a sill standing out, maybe shutters or a
    flower box."""
    f.run(t, t + wide - 1, 0, y, y + h - 1, glass)
    for k in range(wide):
        f.put(t + k, 1, y + h, f"{style.trim}_stairs[facing=@I,half=top]")
        f.put(t + k, 1, y - 1, f"{style.wood}_trapdoor[facing=@I,half=top]" if box else f"{style.trim}_slab[type=top]")
        if box:
            f.put(t + k, 1, y, "~pot")
    if shutters:
        for tt in (t - 1, t + wide):
            for yy in range(y, y + h):
                f.soft(tt, 1, yy, f"{style.wood}_trapdoor[facing=@O,open=true]")


def arch_window(f, t, wide, y0, y1, trim="quartz", glass="light_blue_stained_glass_pane", keystone="gold_block"):
    """A tall window with a rounded head, a deep sill and a keystone."""
    f.run(t, t + wide - 1, 0, y0, y1, glass)
    if wide >= 2:
        f.put(t, 1, y1, f"{trim}_stairs[facing=@L,half=top]")
        f.put(t + wide - 1, 1, y1, f"{trim}_stairs[facing=@P,half=top]")
    f.run(t, t + wide - 1, 1, y0 - 1, y0 - 1, f"{trim}_stairs[facing=@I,half=top]")
    f.run(t, t + wide - 1, 1, y1 + 1, y1 + 1, f"{trim}_slab[type=bottom]")
    if keystone and wide % 2:
        f.put(t + wide // 2, 1, y1 + 1, keystone)


def cornice(f, y, family, reach=1, gold=False):
    f.run(f.a - reach, f.b + reach, 1, y, y, f"{family}_stairs[facing=@I,half=top]")
    if gold:
        f.run(f.a, f.b, 0, y + 1, y + 1, "gold_block")


def door(f, t, style, wide=1, hood=True, lamp=True):
    """A door in a stone surround: posts, a hood on brackets and a lamp beneath it."""
    ccw_is_low = CCW[f.dirs["@I"]] == f.dirs["@L"]
    for k in range(wide):
        hinge = "left" if (k == 0) == ccw_is_low else "right"
        if wide == 1:
            hinge = "left"
        f.put(t + k, 0, 0, f"{style.wood}_door[facing=@I,half=lower,hinge={hinge}]")
        f.put(t + k, 0, 1, f"{style.wood}_door[facing=@I,half=upper,hinge={hinge}]")
        f.put(t + k, 0, 2, "light_blue_stained_glass_pane")
        for y in (0, 1, 2):
            f.put(t + k, 1, y, "air")
    for tt in (t - 1, t + wide):
        f.put(tt, 1, 0, full(style.plinth))
        f.put(tt, 1, 1, wallof(style.plinth))
        f.put(tt, 1, 2, f"{style.trim}_stairs[facing=@I,half=top]")
    if hood:
        f.run(t - 1, t + wide, 1, 3, 3, f"{style.roof}_stairs[facing=@I]")
        for tt in (t - 2, t + wide + 1):
            f.soft(tt, 1, 3, f"{style.roof}_slab[type=bottom]")
        if lamp and wide == 1:
            f.put(t, 1, 2, "lantern[hanging=true]")
        elif lamp:
            f.put(t - 1, 1, 2, "lantern[hanging=true]"); f.put(t + wide, 1, 2, "lantern[hanging=true]")


def awning(f, t0, t1, y, a=TEAL, b="quartz"):
    """A striped shop awning over the pavement."""
    for i, t in enumerate(range(t0, t1 + 1)):
        m = a if i % 2 else b
        f.put(t, 1, y, f"{m}_stairs[facing=@I]")
        f.soft(t, 2, y, f"{m}_slab[type=bottom]")


# ---- roofs ----
def gable(x0, z0, x1, z1, y, style, wall, dormers=False, finials=True, lights=True):
    """A pitched roof with a trimmed verge, a capped ridge, a window in each gable end and dormers along the slopes."""
    ax = (x1 - x0) >= (z1 - z0)
    lo, hi = (z0, z1) if ax else (x0, x1)
    e0, e1 = (x0, x1) if ax else (z0, z1)
    back, front = ("south", "north") if ax else ("east", "west")

    def p(e, yy, s, block):
        put(*((e, yy, s) if ax else (s, yy, e)), block)
    k = 0
    while True:
        a, b = lo - 1 + k, hi + 1 - k
        if a > b:
            k -= 1
            break
        for e in range(e0 - 1, e1 + 2):
            fam = style.verge if e in (e0 - 1, e1 + 1) else style.roof
            if b - a <= 1:
                for s in (a, b):
                    p(e, y + k, s, full(fam))
                    p(e, y + k + 1, s, f"{style.verge}_slab[type=bottom]")
            else:
                p(e, y + k, a, f"{fam}_stairs[facing={back}]"); p(e, y + k, b, f"{fam}_stairs[facing={front}]")
                if e in (e0 - 1, e1 + 1) and k:                  # the underside of the verge
                    p(e, y + k - 1, a, f"{fam}_stairs[facing={front},half=top]"); p(e, y + k - 1, b, f"{fam}_stairs[facing={back},half=top]")
        if b - a <= 1:
            break
        for e in (e0, e1):
            for s in range(a + 1, b):
                p(e, y + k, s, wall)
        k += 1
    ridge = y + k
    mid = (lo + hi) // 2
    if ridge - y >= 4:                                            # a window high in each gable end
        for e in (e0, e1):
            for s in {mid, (lo + hi + 1) // 2}:
                p(e, y + 1, s, "light_blue_stained_glass_pane"); p(e, y + 2, s, "light_blue_stained_glass_pane")
    if finials:
        for e in (e0 - 1, e1 + 1):
            p(e, ridge + 1, mid, "end_rod[facing=up]")
    if dormers and hi - lo >= 6:
        for e in range(e0 + 4, e1 - 2, 7):
            for s, d in ((lo, -1), (hi, 1)):
                face_dir = {(True, -1): "north", (True, 1): "south", (False, -1): "west", (False, 1): "east"}[ax, d]
                l, r = ("west", "east") if ax else ("north", "south")
                for i in range(3):                                # cheeks, window, little roof running back into the slope
                    ss = s - d * i
                    p(e - 1, y + 1, ss, wall); p(e + 1, y + 1, ss, wall); p(e - 1, y + 2, ss, wall); p(e + 1, y + 2, ss, wall)
                    p(e - 1, y + 3, ss, f"{style.roof}_stairs[facing={r}]"); p(e + 1, y + 3, ss, f"{style.roof}_stairs[facing={l}]")
                    p(e, y + 3, ss, wall if i == 0 else full(style.roof)); p(e, y + 4, ss, f"{style.verge}_slab[type=bottom]")
                p(e, y + 1, s, "light_blue_stained_glass_pane"); p(e, y + 2, s, "light_blue_stained_glass_pane")
                p(e, y, s + d, f"{style.verge}_stairs[facing={OPP[face_dir]},half=top]")
                for i in (1, 2):
                    p(e, y + 1, s - d * i, "air"); p(e, y + 2, s - d * i, "air")
    return ridge


def hip(x0, z0, x1, z1, y, family, cap="gold_block", steep=1, rod=True):
    """A four-sided roof with a one-block eave; steep=2 stands a course of blocks under each ring of stairs."""
    a, b, c, d, k = x0 - 1, z0 - 1, x1 + 1, z1 + 1, 0
    while a < c and b < d:
        for x in range(a, c + 1):
            put(x, y + k, b, f"{family}_stairs[facing=south]"); put(x, y + k, d, f"{family}_stairs[facing=north]")
        for z in range(b + 1, d):
            put(a, y + k, z, f"{family}_stairs[facing=east]"); put(c, y + k, z, f"{family}_stairs[facing=west]")
        a, b, c, d = a + 1, b + 1, c - 1, d - 1
        k += 1
        if steep == 2 and k > 1 and a < c and b < d:
            ringwall(a, y + k, b, c, y + k, d, full(family))
            k += 1
    for x in range(a, c + 1):
        for z in range(b, d + 1):
            put(x, y + k, z, cap)
    if rod:
        put((a + c) // 2, y + k + 1, (b + d) // 2, "end_rod[facing=up]")
    return y + k


def disc(cx, cz, r, y0, y1, block, inner=None):
    R = int(math.ceil(r))
    for x in range(cx - R, cx + R + 1):
        for z in range(cz - R, cz + R + 1):
            q = math.hypot(x - cx, z - cz)
            if q <= r and (inner is None or q > inner):
                for y in range(y0, y1 + 1):
                    put(x, y, z, block)


def cone(cx, cz, r, y, family, cap="gold_block"):
    """A round pointed roof."""
    k = 0
    while r > .4:
        disc(cx, cz, r, y + k, y + k, full(family), r - 1.6 if r > 1.6 else None)
        k += 1
        r -= .62
    put(cx, y + k, cz, cap); put(cx, y + k + 1, cz, "end_rod[facing=up]")
    return y + k + 1


def battlements(f, y, block, cap, every=3, reach=0):
    for t in range(f.a - reach, f.b + reach + 1):
        f.put(t, 0, y, block)
        if (t - f.a) % every != every - 1:
            f.put(t, 0, y + 1, block); f.put(t, 0, y + 2, f"{cap}_slab[type=bottom]")


def chimney(x, z, y0, y1):
    fill(x, y0, z, x, y1, z, "~brick"); put(x, y1 + 1, z, "brick_wall")
    put(x, y1 + 2, z, "campfire[lit=true,signal_fire=false]")


# ---- things that stand outside ----
def lamp(x, z, h=4, arms="x"):
    """A brass street lamp: a stepped foot, a slim mast and two hanging lanterns under a lacrima head."""
    put(x, 0, z, "polished_andesite"); put(x, 1, z, "waxed_cut_copper")
    for y in range(2, h + 1):
        put(x, y, z, "polished_blackstone_wall")
    put(x, h + 1, z, "sea_lantern"); put(x, h + 2, z, "waxed_cut_copper_slab[type=bottom]")
    for s in (-1, 1):
        dx, dz = (s, 0) if arms == "x" else (0, s)
        soft(x + dx, h + 1, z + dz, "waxed_cut_copper_slab[type=top]")
        soft(x + dx, h, z + dz, "lantern[hanging=true]")


def tree(x, z, y=0, h=5, r=2.6, log="birch_log", leaf="birch_leaves", blossom=None):
    fill(x, y, z, x, y + h, z, log)
    R = int(r + 1)
    for dx in range(-R, R + 1):
        for dy in range(-2, 4):
            for dz in range(-R, R + 1):
                q = math.sqrt(dx * dx + (dy * 1.35 - .3) ** 2 + dz * dz) + noise(x + dx, dy, z + dz) / 160
                if q <= r:
                    b = blossom if blossom and noise(x + dx, dy, z + dz, 5) < 25 else leaf
                    soft(x + dx, y + h + dy, z + dz, b + "[persistent=true]")


def planter(x0, z0, x1, z1, y=0, edge="polished_andesite", plant=True):
    fill(x0, y, z0, x1, y, z1, "grass_block")
    ringwall(x0 - 1, y, z0 - 1, x1 + 1, y, z1 + 1, f"{edge}_slab[type=bottom]")
    if plant:
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                n = noise(x, 3, z)
                soft(x, y + 1, z, "~flower" if n < 55 else "azalea" if n < 75 else "flowering_azalea" if n < 85 else "short_grass")


def bench(x, z, facing, wood="spruce"):
    """Three seats whose backs are toward `facing`."""
    l = DIR[CW[facing]]
    for k in (-1, 0, 1):
        put(x + l[0] * k, 0, z + l[1] * k, f"{wood}_stairs[facing={facing}]")
    for k, d in ((-2, CCW[facing]), (2, CW[facing])):
        soft(x + l[0] * k, 0, z + l[1] * k, f"{wood}_trapdoor[facing={d},open=true]")


# ---- rooms ----
class Room:
    """The open floor of a room, x0..x1 and z0..z1, feet at y, ceiling (the lowest solid block) at y + h."""

    def __init__(self, x0, z0, x1, z1, y, h, side="s", rng=None):
        self.x0, self.z0, self.x1, self.z1, self.y, self.h, self.side = x0, z0, x1, z1, y, h, side
        self.W, self.D = ((x1 - x0) + 1, (z1 - z0) + 1) if side in "sn" else ((z1 - z0) + 1, (x1 - x0) + 1)
        self.rng = rng or random.Random(x0 * 1009 + z0 * 31 + y)
        self.taken = set()
        self.shaft = set()

    def floor(self, main, border=None, rug=None, trim=None):
        for x in range(self.x0, self.x1 + 1):
            for z in range(self.z0, self.z1 + 1):
                edge = x in (self.x0, self.x1) or z in (self.z0, self.z1)
                put(x, self.y - 1, z, border if border and edge else main)
        if rug and self.x1 - self.x0 >= 4 and self.z1 - self.z0 >= 4:
            m = 2 if min(self.x1 - self.x0, self.z1 - self.z0) >= 6 else 1
            for x in range(self.x0 + m, self.x1 - m + 1):
                for z in range(self.z0 + m, self.z1 - m + 1):
                    edge = x in (self.x0 + m, self.x1 - m) or z in (self.z0 + m, self.z1 - m)
                    if (x, z) not in self.taken:
                        soft(x, self.y, z, (trim if trim and edge else rug) + "_carpet")

    def beams(self, wood="dark_oak", every=3):
        """Ceiling beams across the short side, on brackets, with a lantern under every other one."""
        y = self.y + self.h - 1
        ax = (self.x1 - self.x0) >= (self.z1 - self.z0)
        lo, hi = (self.x0, self.x1) if ax else (self.z0, self.z1)
        for i, e in enumerate(range(lo + 1, hi, every)):
            if ax:
                for z in range(self.z0, self.z1 + 1):
                    if (e, z) not in self.shaft:
                        soft(e, y, z, f"stripped_{wood}_log[axis=z]")
                self.hang(e, (self.z0 + self.z1) // 2, y - 1)
            else:
                for x in range(self.x0, self.x1 + 1):
                    if (x, e) not in self.shaft:
                        soft(x, y, e, f"stripped_{wood}_log[axis=x]")
                self.hang((self.x0 + self.x1) // 2, e, y - 1)

    def hang(self, x, z, y, block="lantern[hanging=true]"):
        if get(x, y + 1, z) and "carpet" not in get(x, y + 1, z):
            soft(x, y, z, block)

    def wall_frame(self, w):
        """(length, map, dirs) of one wall; map(t, d) gives x, z with d inward from the wall."""
        if w == "north":
            return self.x1 - self.x0 + 1, lambda t, d: (self.x0 + t, self.z0 + d), ("north", "south", "west", "east")
        if w == "south":
            return self.x1 - self.x0 + 1, lambda t, d: (self.x0 + t, self.z1 - d), ("south", "north", "west", "east")
        if w == "west":
            return self.z1 - self.z0 + 1, lambda t, d: (self.x0 + d, self.z0 + t), ("west", "east", "north", "south")
        return self.z1 - self.z0 + 1, lambda t, d: (self.x1 - d, self.z0 + t), ("east", "west", "north", "south")

    def place(self, wall, t, piece):
        """Stands a piece against a wall if its cells are free and it covers no window or door. True if it fits."""
        width, cells = piece
        n, at, (W, A, L, P) = self.wall_frame(wall)
        if t < 0 or t + width > n:
            return False
        spots = []
        for dt, d, y, block in cells:
            x, z = at(t + dt, d)
            if not (self.x0 <= x <= self.x1 and self.z0 <= z <= self.z1) or y >= self.h or (x, z) in self.taken:
                return False
            if get(x, self.y + y, z) is not None:
                return False
            if d == 0:
                bx, bz = x + DIR[W][0], z + DIR[W][1]
                behind = get(bx, self.y + y, bz) or ""
                if "door" in behind and "trapdoor" not in behind or "pane" in behind and full_cube(block):
                    return False
            spots.append((x, self.y + y, z, block.replace("@W", W).replace("@A", A).replace("@L", L).replace("@P", P)))
        for x, y, z, block in spots:
            put(x, y, z, block)
            self.taken.add((x, z))
        return True

    def line(self, pieces, walls=None, gap=0):
        """Works round the walls, placing each piece at the first place it fits. Returns the pieces placed."""
        done = 0
        walls = walls or [w for w in ("north", "south", "west", "east") if w != SIDE[self.side]] + [SIDE[self.side]]
        for piece in pieces:
            hit = False
            for w in walls:
                n = self.wall_frame(w)[0]
                for t in range(0, n - piece[0] + 1):
                    if self.place(w, t, piece):
                        hit = True
                        if gap:
                            _, at, _ = self.wall_frame(w)
                            for g in range(gap):
                                self.taken.add(at(t + piece[0] + g, 0))
                        break
                if hit:
                    break
            done += hit
        return done

    def keep(self, x0, z0, x1, z1):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                self.taken.add((x, z))

    def middle(self, wood="spruce", big=False, top="lantern"):
        """A table with chairs in the middle of the floor, on its own patch of rug."""
        cx, cz = (self.x0 + self.x1) // 2, (self.z0 + self.z1) // 2
        n = 1 if big else 0
        cells = [(cx + i, cz) for i in range(-n, n + 1)]
        seats = [(x, cz - 1, "north") for x, _ in cells] + [(x, cz + 1, "south") for x, _ in cells]
        if any((x, z) in self.taken or get(x, self.y, z) for x, z in cells + [s[:2] for s in seats]):
            return False
        for i, (x, z) in enumerate(cells):
            put(x, self.y, z, f"{wood}_fence" if i % 2 == 0 and big or not big else f"{wood}_slab[type=top]")
            put(x, self.y + 1, z, "~pot" if i == n and top == "pot" else "lantern" if i == n else f"{wood}_pressure_plate")
            self.taken.add((x, z))
        for x, z, d in seats:
            put(x, self.y, z, f"{wood}_stairs[facing={d}]"); self.taken.add((x, z))
        return True


# Furniture: (width along the wall, [(t, depth, y, block)]).
def shelfrow(w, wood="spruce", y=2):
    tops = ["~pot", "candle[candles=2,lit=true]", "decorated_pot", "flower_pot", "candle[candles=3,lit=true]"]
    return w, [(i, 0, y, f"{wood}_slab[type=top]") for i in range(w)] + [(i, 0, y + 1, tops[i % 5]) for i in range(w) if i % 2 == 0]


def bookcase(w, h=3):
    c = []
    for i in range(w):
        for y in range(h):
            c.append((i, 0, y, "bookshelf" if (i + y) % 4 else "chiseled_bookshelf[facing=@A,slot_0_occupied=true,slot_2_occupied=true,slot_4_occupied=true]"))
    return w, c


BED = {c: (2, [(0, 0, 0, f"{c}_bed[facing=@W,part=head]"), (0, 1, 0, f"{c}_bed[facing=@W,part=foot]"),
               (1, 0, 0, "barrel[facing=up]"), (1, 0, 1, "lantern")]) for c in ("blue", "light_blue", "white", "cyan", "gray", "red", "yellow")}
DOUBLE = {c: (4, [(0, 0, 0, "dark_oak_slab[type=top]"), (0, 0, 1, "lantern"), (3, 0, 0, "dark_oak_slab[type=top]"), (3, 0, 1, "~pot"),
                  (1, 0, 0, f"{c}_bed[facing=@W,part=head]"), (1, 1, 0, f"{c}_bed[facing=@W,part=foot]"),
                  (2, 0, 0, f"{c}_bed[facing=@W,part=head]"), (2, 1, 0, f"{c}_bed[facing=@W,part=foot]")]) for c in ("blue", "light_blue", "white", "purple")}
WARDROBE = (2, [(0, 0, 0, "stripped_dark_oak_log"), (1, 0, 0, "stripped_dark_oak_log"), (0, 0, 1, "dark_oak_planks"), (1, 0, 1, "dark_oak_planks"),
                (0, 0, 2, "dark_oak_slab[type=bottom]"), (1, 0, 2, "dark_oak_slab[type=bottom]")])
DESK = (2, [(0, 0, 0, "dark_oak_slab[type=top]"), (1, 0, 0, "dark_oak_slab[type=top]"), (0, 0, 1, "lantern"), (0, 1, 0, "dark_oak_stairs[facing=@A]")])
HEARTH = (3, [(0, 0, 0, "bricks"), (2, 0, 0, "bricks"), (1, 0, 0, "campfire[facing=@A,lit=true]"), (0, 0, 1, "bricks"), (2, 0, 1, "bricks"),
              (1, 0, 1, "brick_stairs[facing=@W,half=top]"), (0, 0, 2, "stone_brick_slab[type=bottom]"), (1, 0, 2, "bricks"), (2, 0, 2, "stone_brick_slab[type=bottom]"),
              (1, 0, 3, "bricks")])
KITCHEN = (4, [(0, 0, 0, "smoker[facing=@A,lit=true]"), (1, 0, 0, "water_cauldron[level=3]"), (2, 0, 0, "barrel[facing=@A]"), (3, 0, 0, "crafting_table"),
               (0, 0, 1, "iron_trapdoor"), (2, 0, 1, "~pot"), (3, 0, 1, "candle[candles=2,lit=true]")])
LARDER = (2, [(0, 0, 0, "barrel[facing=up]"), (1, 0, 0, "barrel[facing=@A]"), (1, 0, 1, "barrel[facing=up]"), (0, 0, 1, "melon")])
CRATES = (2, [(0, 0, 0, "barrel[facing=up]"), (1, 0, 0, "spruce_planks"), (0, 0, 1, "barrel[facing=@A]")])
PLANT = (1, [(0, 0, 0, "decorated_pot"), ])
FERN = (1, [(0, 0, 0, "spruce_slab[type=top]"), (0, 0, 1, "~pot")])
SOFA = (3, [(i, 0, 0, "waxed_oxidized_cut_copper_stairs[facing=@W]") for i in range(3)])
TAPESTRY = (2, [(0, 0, 1, "blue_wall_banner[facing=@A]"), (1, 0, 1, "yellow_wall_banner[facing=@A]")])
ANVIL = (3, [(0, 0, 0, "blast_furnace[facing=@A,lit=true]"), (0, 0, 1, "blast_furnace[facing=@A,lit=true]"), (1, 0, 0, "lava_cauldron"), (2, 0, 0, "smithing_table"), (1, 2, 0, "anvil[facing=@L]")])
TOOLS = (3, [(0, 0, 0, "grindstone[face=floor,facing=@A]"), (1, 0, 0, "stonecutter[facing=@A]"), (2, 0, 0, "barrel[facing=up]"), (2, 0, 1, "lantern")])
LOOMS = (3, [(0, 0, 0, "loom[facing=@A]"), (1, 0, 0, "loom[facing=@A]"), (2, 0, 0, "blue_wool"), (2, 0, 1, "yellow_wool"), (2, 0, 2, "light_blue_wool")])
CLOTH = (3, [(0, 0, 0, "white_wool"), (1, 0, 0, "cyan_wool"), (2, 0, 0, "blue_wool"), (0, 0, 1, "light_blue_wool"), (1, 0, 1, "white_wool")])
POTIONS = (3, [(0, 0, 0, "dark_oak_slab[type=top]"), (1, 0, 0, "dark_oak_slab[type=top]"), (2, 0, 0, "water_cauldron[level=2]"), (0, 0, 1, "brewing_stand"), (1, 0, 1, "~pot")])
GLASSWARE = (3, [(0, 0, 0, "dark_oak_planks"), (1, 0, 0, "dark_oak_planks"), (2, 0, 0, "dark_oak_planks"), (0, 0, 1, "light_blue_stained_glass"), (1, 0, 1, "amethyst_cluster[facing=up]"), (2, 0, 1, "cyan_stained_glass")])
MAPS = (3, [(0, 0, 0, "cartography_table"), (1, 0, 0, "dark_oak_slab[type=top]"), (2, 0, 0, "lectern[facing=@A]"), (1, 0, 1, "lantern")])
FLETCH = (3, [(0, 0, 0, "fletching_table"), (1, 0, 0, "barrel[facing=up]"), (2, 0, 0, "target"), (1, 0, 1, "flower_pot")])
BREAD = (4, [(0, 0, 0, "smoker[facing=@A,lit=true]"), (0, 0, 1, "bricks"), (1, 0, 0, "smoker[facing=@A,lit=true]"), (1, 0, 1, "bricks"), (2, 0, 0, "hay_block"), (3, 0, 0, "composter"), (2, 0, 1, "hay_block")])
PRODUCE = (4, [(0, 0, 0, "pumpkin"), (1, 0, 0, "melon"), (2, 0, 0, "hay_block"), (3, 0, 0, "composter[level=5]"), (0, 0, 1, "melon")])
STAGE = (3, [(0, 0, 0, "note_block"), (1, 0, 0, "jukebox"), (2, 0, 0, "note_block")])
KEGS = (4, [(i, 0, y, "barrel[facing=@A]") for i in range(4) for y in (0, 1)])
GEMS = (3, [(0, 0, 0, "polished_blackstone"), (1, 0, 0, "polished_blackstone"), (2, 0, 0, "polished_blackstone"), (0, 0, 1, "amethyst_cluster[facing=up]"), (1, 0, 1, "glass"), (2, 0, 1, "medium_amethyst_bud[facing=up]")])


def _isle(kind, i, wood):
    """What stands in the middle of a room, as (dx, y, dz, block) round a centre; at most 3 by 3."""
    S = f"{wood}_slab[type=top]"
    chairs = [(dx, 0, dz, f"{wood}_stairs[facing={f}]") for dx in (-1, 0, 1) for dz, f in ((-1, "north"), (1, "south"))]
    if kind == "table":
        return [(-1, 0, 0, S), (0, 0, 0, S), (1, 0, 0, S), (0, 1, 0, "~pot" if i % 2 else "lantern"), (1, 1, 0, "candle[candles=3,lit=true]")] + chairs
    if kind == "books":
        return [(dx, y, 0, "bookshelf" if (dx + y + i) % 4 else "chiseled_bookshelf[facing=north]") for dx in (-1, 0, 1) for y in (0, 1)] + [(-1, 2, 0, f"{wood}_slab[type=bottom]"), (0, 2, 0, "lantern"), (1, 2, 0, f"{wood}_slab[type=bottom]")]
    if kind == "forge":
        return [(-1, 0, -1, "polished_blackstone"), (0, 0, -1, "lava_cauldron"), (1, 0, -1, "polished_blackstone"), (-1, 1, -1, "iron_bars"), (1, 1, -1, "iron_bars"),
                (0, 0, 1, "anvil[facing=east]"), (-1, 0, 1, "water_cauldron[level=3]"), (1, 0, 1, "smithing_table")]
    if kind == "goods":
        a, b, c = (("hay_block", "melon", "pumpkin"), ("barrel[facing=up]", "composter[level=6]", "barrel[facing=up]"))[i % 2]
        return [(-1, 0, 0, a), (0, 0, 0, b), (1, 0, 0, c), (-1, 1, 0, f"{wood}_pressure_plate"), (0, 1, 0, "lantern")]
    if kind == "cloth":
        c = ("blue", "yellow", "white", "cyan", "purple", "light_blue")
        return [(-1, 0, 0, S), (0, 0, 0, S), (1, 0, 0, S)] + [(dx, 1, 0, c[(i * 3 + dx) % 6] + "_carpet") for dx in (-1, 1)] + [(0, 1, 0, "lantern")]
    if kind == "case":                                               # a glazed display case
        g = ("amethyst_cluster[facing=up]", "gold_block", "potted_blue_orchid", "decorated_pot")[i % 4]
        return [(0, 0, 0, "chiseled_quartz_block"), (0, 1, 0, g), (0, 2, 0, "glass"), (-1, 0, 0, "quartz_slab[type=bottom]"), (1, 0, 0, "quartz_slab[type=bottom]"),
                (0, 0, -1, "quartz_slab[type=bottom]"), (0, 0, 1, "quartz_slab[type=bottom]")]
    if kind == "plants":
        return [(dx, 0, dz, "moss_block" if (dx or dz) else "grass_block") for dx in (-1, 0, 1) for dz in (0,)] + [(-1, 1, 0, "azalea"), (0, 1, 0, "flowering_azalea"), (1, 1, 0, "~flower")]
    if kind == "crates":
        return [(-1, 0, 0, "barrel[facing=up]"), (0, 0, 0, "spruce_planks"), (0, 0, 1, "barrel[facing=south]"), (0, 1, 0, "barrel[facing=up]"), (-1, 1, 0, "lantern"), (1, 0, 0, "waxed_copper_block")]
    if kind == "alembic":
        return [(-1, 0, 0, S), (0, 0, 0, S), (1, 0, 0, S), (0, 1, 0, "brewing_stand"), (-1, 1, 0, "amethyst_cluster[facing=up]"), (1, 1, 0, "lantern")]
    raise KeyError(kind)


def islands(room, kinds, wood="dark_oak", sx=5, sz=4):
    """Fills the middle of a big room with rows of furniture, leaving aisles all round each."""
    i = 0
    nx, nz = (room.x1 - room.x0 - 4) // sx, (room.z1 - room.z0 - 4) // sz
    ox, oz = (room.x0 + room.x1 - nx * sx) // 2, (room.z0 + room.z1 - nz * sz) // 2
    for a in range(nx + 1):
        for b in range(nz + 1):
            x, z = ox + a * sx, oz + b * sz
            cells = _isle(kinds[i % len(kinds)], i, wood)
            clear = {(x + c[0] + dx, z + c[2] + dz) for c in cells for dx in (-1, 0, 1) for dz in (-1, 0, 1)}
            foot = {(x + c[0], z + c[2]) for c in cells}
            if any(not (room.x0 <= u <= room.x1 and room.z0 <= v <= room.z1) for u, v in clear) or foot & room.taken or \
                    any(get(u, room.y + y, v) for u, v in clear for y in (0, 1)) or len(clear & room.taken) > 3:
                continue
            for dx, y, dz, block in cells:
                put(x + dx, room.y + y, z + dz, block)
            room.taken |= foot
            i += 1
    return i


ISLES = {"home": ["table"], "study": ["books", "table"], "tavern": ["table"], "smithy": ["forge", "crates"], "tailor": ["cloth", "table"], "bookshop": ["books", "books", "table"],
         "apothecary": ["alembic", "plants", "case"], "mapmaker": ["table", "crates"], "bakery": ["goods", "table"], "grocer": ["goods", "crates"], "fletcher": ["crates", "table"],
         "jeweller": ["case"], "florist": ["plants"]}


def counter(room, wood="dark_oak", v=3):
    """A shop counter across the room, v in from the back wall, with a gap at one end."""
    w = OPP[SIDE[room.side]]
    n, at, (W, A, L, P) = room.wall_frame(w)
    if n < 4:
        return
    for t in range(0, n - 1):
        x, z = at(t, v)
        if (x, z) in room.taken or get(x, room.y, z):
            continue
        put(x, room.y, z, f"stripped_{wood}_log" if t % 3 == 0 else f"{wood}_planks" if t % 3 == 1 else "barrel[facing=%s]" % W)
        put(x, room.y + 1, z, "lantern" if t == 1 else f"{wood}_trapdoor[facing={A}]" if t % 2 else "~pot" if t == n - 2 else f"{wood}_trapdoor[facing={A}]")
        room.taken.add((x, z))


TRADES = {
    # name: (pieces round the walls, floor, border, rug, has a counter)
    "home": ([HEARTH, KITCHEN, bookcase(2), SOFA, LARDER, FERN, PLANT], "spruce_planks", "stripped_spruce_log", "light_blue", False),
    "study": ([bookcase(4), DESK, HEARTH, bookcase(3), MAPS, FERN], "dark_oak_planks", "stripped_dark_oak_log", "blue", False),
    "tavern": ([KEGS, HEARTH, KEGS, STAGE, KITCHEN, CRATES, PLANT], "spruce_planks", "dark_oak_planks", None, True),
    "smithy": ([ANVIL, TOOLS, CRATES, HEARTH, TOOLS], "polished_andesite", "stone_bricks", None, False),
    "tailor": ([LOOMS, CLOTH, WARDROBE, CLOTH, DESK, FERN], "birch_planks", "stripped_birch_log", "white", True),
    "bookshop": ([bookcase(5), bookcase(4), bookcase(3), DESK, bookcase(3), FERN], "dark_oak_planks", "stripped_dark_oak_log", "cyan", True),
    "apothecary": ([POTIONS, GLASSWARE, shelfrow(4, "dark_oak", 1), POTIONS, FERN, FERN], "polished_diorite", "polished_andesite", None, True),
    "mapmaker": ([MAPS, bookcase(3), DESK, MAPS, CRATES], "spruce_planks", "dark_oak_planks", "light_blue", True),
    "bakery": ([BREAD, LARDER, BREAD, CRATES, shelfrow(3)], "smooth_sandstone", "bricks", None, True),
    "grocer": ([PRODUCE, LARDER, PRODUCE, CRATES, LARDER], "oak_planks", "stripped_oak_log", None, True),
    "fletcher": ([FLETCH, CRATES, TOOLS, FLETCH, CLOTH], "spruce_planks", "stripped_spruce_log", None, True),
    "jeweller": ([GEMS, GLASSWARE, GEMS, DESK, WARDROBE], "polished_blackstone", "polished_diorite", "blue", True),
    "florist": ([FERN] * 5 + [PRODUCE, FERN, FERN, PLANT, PLANT], "mossy_cobblestone", "polished_andesite", None, True),
}


def furnish(room, trade, wood="spruce"):
    pieces, main, border, rug, till = TRADES[trade]
    big = room.W * room.D > 110
    room.line(pieces * 2 if big else pieces)
    if till and room.D >= 6 and room.W >= 5:
        counter(room, "dark_oak" if wood == "spruce" else "spruce", 3)
    elif not till:
        room.middle(wood, big=room.W >= 8 and room.D >= 6, top="pot")
    elif trade == "tavern":
        room.middle(wood)
    if big:
        islands(room, ISLES[trade], wood)
    room.floor(main, border, rug, "yellow" if rug == "blue" else None)
    room.beams("dark_oak" if wood != "dark_oak" else "spruce")


def bedroom(room, rng, wood="spruce", grand=False):
    c = rng.choice(["blue", "light_blue", "white", "cyan", "gray"])
    main = DOUBLE.get(c, DOUBLE["blue"]) if room.W >= 6 or grand else BED[c]
    room.line([main, WARDROBE, DESK, bookcase(2, 2), BED[rng.choice(["yellow", "white", "light_blue"])] if room.W >= 7 else FERN, SOFA, FERN, PLANT, TAPESTRY])
    room.floor(f"{wood}_planks", f"stripped_{wood}_log", rng.choice(["light_blue", "white", "cyan"]))
    room.beams("dark_oak" if wood != "dark_oak" else "spruce")


def stairs_up(room, wood="spruce"):
    """A stair along the wall left of the door, up through the ceiling, or a ladder in a small room. The floor above
    must exist already."""
    back = OPP[SIDE[room.side]]
    n, at, (W, A, L, P) = room.wall_frame("west" if room.side in "sn" else "north")
    rise = room.h + 1
    if n >= rise + 2 and room.W >= 6:
        # climb away from the door
        order = range(n - 2, n - 2 - rise, -1) if room.side in "se" else range(1, 1 + rise)
        climb = L if room.side in "se" else P
        cells = [at(t, 0) for t in order]
        for i, (x, z) in enumerate(cells):
            for y in range(room.y, room.y + rise + 2):
                if y > room.y + i:
                    put(x, y, z, "air")
            put(x, room.y + i, z, f"{wood}_stairs[facing={climb}]")
            if i:
                put(x, room.y + i - 1, z, f"{wood}_stairs[facing={OPP[climb]},half=top]")
            room.taken.add((x, z)); room.shaft.add((x, z))
        t0 = order[0] - (1 if climb == P else -1)
        if 0 <= t0 < n:
            room.taken.add(at(t0, 0)); room.taken.add(at(t0, 1))
        landing = [(x, z) for x, z in cells] + [at(order[-1] + (1 if climb == P else -1), 0)]
        rail = [at(t, 1) for t in list(order)[1:]]
        return landing, rail
    x, z = at(n - 1, 0) if room.side in "se" else at(0, 0)
    for y in range(room.y, room.y + rise):
        put(x, y, z, f"ladder[facing={A}]")
    room.shaft.add((x, z)); room.taken.add((x, z)); room.taken.add(at(n - 1, 1) if room.side in "se" else at(0, 1))
    return [(x, z), at(n - 1, 1) if room.side in "se" else at(0, 1)], []


def house(x0, z0, x1, z1, side, at, heights, style, trade="home", roof="gable", rng=None, jetty=True, chim=True, balcony=False, awn=False,
          dormers=False, wide_door=None, furnish_it=True, windows=True, shutters=True):
    """A whole building: walls with depth, windows, door, roof, floors, stairs and furnished rooms. The footprint is the
    wall line; plinth, sills, hoods and eaves stand one block outside it."""
    rng = rng or random.Random(x0 * 7919 + z0)
    S = style
    y, tops, planes = 0, [], []
    for k, h in enumerate(heights):
        a, b, c, d = x0, z0, x1, z1
        if k and jetty:
            if side == "n": b -= 1
            if side == "s": d += 1
            if side == "w": a -= 1
            if side == "e": c += 1
        planes.append((a, b, c, d, y, h)); y += h + 1
    eave = y
    for k, (a, b, c, d, y, h) in enumerate(planes):
        wall = S.ground if k == 0 else S.upper
        ringwall(a, y, b, c, y + h - 1, d, wall)
        fill(a, y + h, b, c, y + h, d, full(S.trim) if k < len(planes) - 1 else full(S.wood))
        for f in faces(a, b, c, d):
            L = f.b - f.a
            f.run(f.a, f.a, 0, y, y + h, S.post); f.run(f.b, f.b, 0, y, y + h, S.post)
            if S.beam and k:                                      # a timber frame, flush, with the panels between
                f.run(f.a, f.b, 0, y + h, y + h, f"{S.beam}[axis=@axis]")
                f.run(f.a, f.b, 0, y, y, f"{S.beam}[axis=@axis]")
            n = max(1, round((L - 1) / 4))                          # bays
            if L < 5:
                n = 1
            for i in range(n):
                p0 = f.a + round(i * L / n); p1 = f.a + round((i + 1) * L / n)
                if i:
                    f.run(p0, p0, 0, y, y + h, S.post)
                    if k == 0:
                        f.run(p0, p0, 1, 1, h - 1, wallof(S.plinth))
                mid = (p0 + p1) // 2
                if windows and p1 - p0 >= 3:
                    w = 2 if (p1 - p0) % 2 and p1 - p0 >= 5 else 1
                    window(f, mid, y + 1, 2 if h <= 5 else h - 4, S, rng, w, box=k > 0 and rng.random() < .5, shutters=shutters and k > 0)
            if k == 0:
                f.run(f.a - 1, f.b + 1, 1, 0, 0, f"{S.plinth}_stairs[facing=@I]")
            cornice(f, y + h, S.trim) if k == len(planes) - 1 or not (jetty and SIDE[side] == f.dirs["@O"]) else \
                [f.put(t, 1, y + h - 1, f"{S.wood}_stairs[facing=@I,half=top]") for t in range(f.a, f.b + 1, 2)]
    f = Face(side, x0, z0, x1, z1)
    w = wide_door or (2 if f.b - f.a >= 9 else 1)
    at = max(f.a + 2, min(at, f.b - 1 - w))
    f.run(at - 1, at + w, 0, 0, 2, S.ground)
    for t in range(at - 2, at + w + 2):                              # the door takes the place of any window there
        for yy in range(1, 4):
            x, z = f.at(t, 1)
            put(x, yy, z, "air")
    door(f, at, S, w, hood=not awn)
    if awn:
        awning(f, f.a, f.b, 3, *rng.choice([(TEAL, "quartz"), (BRASS, "quartz"), (PATINA, "smooth_sandstone")]))
    top = planes[-1]
    if roof == "gable":
        ridge = gable(*top[:4], eave, S, S.upper if len(heights) > 1 else S.ground, dormers=dormers)
    elif roof == "hip":
        ridge = hip(*top[:4], eave, S.roof, steep=1)
    elif roof == "spire":
        ridge = hip(*top[:4], eave, S.roof, steep=2)
    else:
        fill(top[0], eave, top[1], top[2], eave, top[3], full(S.roof))
        for ff in faces(*top[:4]):
            battlements(ff, eave + 1, full(S.trim) if S.ground[0] != "~" else S.ground, S.trim)
        ridge = eave + 2
    if balcony and len(heights) > 1:
        g = Face(side, *planes[1][:4])
        for t in range(at - 2, at + w + 2):
            for dd in (1, 2):
                g.put(t, dd, 4, f"{S.wood}_slab[type=top]")
            g.put(t, 2, 5, f"{S.wood}_fence")
            for yy in (5, 6, 7):
                g.put(t, 1, yy, "air")
        g.put(at - 2, 1, 5, f"{S.wood}_fence"); g.put(at + w + 1, 1, 5, f"{S.wood}_fence")
        g.run(at, at, 0, 5, 5, f"{S.wood}_door[facing=@I,half=lower]"); g.run(at, at, 0, 6, 6, f"{S.wood}_door[facing=@I,half=upper]")
    # inside
    if furnish_it:
        spare = None
        for k, (a, b, c, d, y, h) in enumerate(planes):
            room = Room(a + 1, b + 1, c - 1, d - 1, y, h, side, rng)
            dx, dz = f.at(at, -1); ex, ez = f.at(at + w - 1, -2)
            if k == 0 or balcony and k == 1:
                room.keep(dx, dz, ex, ez)
            if spare:
                for x, z in spare[0]:
                    room.taken.add((x, z))
                for x, z in spare[1]:
                    if room.x0 <= x <= room.x1 and room.z0 <= z <= room.z1:
                        room.taken.add((x, z)); put(x, y, z, f"{S.wood}_fence")
            nxt = stairs_up(room, S.wood) if k < len(planes) - 1 else None
            if k == 0:
                furnish(room, trade, S.wood)
            elif k == len(planes) - 1 or trade in ("home", "study") or k % 2:
                bedroom(room, rng, "dark_oak" if k % 2 else "spruce", grand=trade == "study")
            else:
                furnish(room, "study", "dark_oak")
            if spare:                                             # the floor fill closed the stairwell: open it again
                for x, z in spare[0][:-1] if len(spare[0]) > 2 else spare[0][:1]:
                    b_ = spare_blocks.get((x, y - 1, z), "air")
                    put(x, y - 1, z, b_)
                    if (get(x, y, z) or "").endswith("carpet"):
                        put(x, y, z, "air")
            spare = nxt
            if nxt:
                spare_blocks = {(x, y + h, z): grid.get((x, y + h, z), "air") for x, z in nxt[0]}
    if chim:
        cx, cz = (x1 - 2, z0 + 1) if (x1 - x0) >= (z1 - z0) else (x0 + 1, z1 - 2)
        chimney(cx, cz, eave, ridge + 1)
    return ridge


# ---- finishing: connections and corners, then packing ----
NOT_FULL = ("stairs", "slab", "pane", "fence", "_wall", "iron_bars", "trapdoor", "_door", "carpet", "lantern", "chain", "candle", "potted", "flower_pot",
            "bed[", "ladder", "campfire", "lectern", "stonecutter", "grindstone", "anvil", "brewing", "cauldron", "banner", "button", "pressure_plate",
            "rod", "cluster", "bud", "water", "decorated_pot", "bluet", "daisy", "allium", "orchid", "cornflower", "azalea", "short_grass", "chest",
            "bell", "parkour_", "torch", "air", "vine", "lily", "head", "fern", "sign", "hopper", "composter", "dead_bush", "sculk", "conduit", "farmland", "path")


def full_cube(b):
    if b in ("sea_lantern",) or b.startswith("azalea_leaves"):
        return True
    return not any(k in b for k in NOT_FULL)


def prop(b, k, default=None):
    if "[" not in b:
        return default
    for p in b[b.index("[") + 1:-1].split(","):
        a, v = p.split("=")
        if a == k:
            return v
    return default


def with_props(b, **kw):
    name, _, rest = b.partition("[")
    d = dict(p.split("=") for p in rest[:-1].split(",")) if rest else {}
    d.update(kw)
    return name + "[" + ",".join(f"{k}={v}" for k, v in sorted(d.items())) + "]"


def hold(base):
    """Makes sure what hangs or stands has something to hold it: Minecraft drops a lantern under a top slab, or a door on air."""
    def at(x, y, z):
        b = grid.get((x, y, z))
        return (base(x, y, z) or "") if b is None else "" if b == "air" else b
    for (x, y, z), b in list(grid.items()):
        if "lantern[hanging=true]" in b:
            up = at(x, y + 1, z)
            if up.endswith("_slab[type=top]"):
                put(x, y + 1, z, up.replace("type=top", "type=double" if at(x, y + 2, z) else "type=bottom"))
            elif not up or "open=true" in up:
                put(x, y, z, "air")
        elif b in ("lantern", "soul_lantern"):
            under = at(x, y - 1, z)
            if not under or "type=bottom" in under or "stairs" in under and "half=top" not in under:
                put(x, y, z, "air")
        elif "_door[" in b and "half=lower" in b and (not at(x, y - 1, z) or "_slab" in at(x, y - 1, z)):
            put(x, y - 1, z, "spruce_planks" if y > 0 else "polished_andesite")


def finish(base):
    """Works out what Minecraft would: which way fences, panes, bars and walls join, and which stairs turn a corner."""
    def at(x, y, z):
        b = grid.get((x, y, z))
        return base(x, y, z) if b is None else None if b == "air" else b

    def sturdy(b, toward):
        if b is None or "leaves" in b or b.startswith(("pumpkin", "melon")):
            return b is not None and b.startswith("melon") and False
        if full_cube(b):
            return True
        if "stairs" in b:
            return prop(b, "facing") == toward
        return "slab" in b and prop(b, "type") == "double"
    out = {}
    for (x, y, z), b in grid.items():
        name = b.split("[")[0]
        n = {d: at(x + v[0], y, z + v[1]) for d, v in DIR.items()} if any(k in name for k in ("fence", "pane", "iron_bars", "_wall", "stairs")) else None
        if name.endswith("_fence"):
            out[x, y, z] = with_props(b, **{d: "true" if q and (q.split("[")[0].endswith("_fence") or "fence_gate" in q or sturdy(q, OPP[d])) else "false" for d, q in n.items()})
        elif name.endswith("pane") or name == "iron_bars":
            out[x, y, z] = with_props(b, **{d: "true" if q and ("pane" in q or "iron_bars" in q or q.split("[")[0].endswith("_wall") or sturdy(q, OPP[d])) else "false" for d, q in n.items()})
        elif name.endswith("_wall") and "banner" not in name:
            above = at(x, y + 1, z)
            j = {d: bool(q and (q.split("[")[0].endswith("_wall") or "pane" in q or "iron_bars" in q or sturdy(q, OPP[d]))) for d, q in n.items()}
            tall = bool(above and full_cube(above))
            line = (j["north"] and j["south"] and not j["east"] and not j["west"]) or (j["east"] and j["west"] and not j["north"] and not j["south"])
            post = not line or bool(above and not tall and ("_wall" in above or "lantern" in above or "rod" in above))
            out[x, y, z] = with_props(b, up="true" if post else "false", **{d: ("tall" if tall else "low") if v else "none" for d, v in j.items()})
        elif name.endswith("_stairs"):
            f, h = prop(b, "facing", "north"), prop(b, "half", "bottom")

            def st(q):
                return q is not None and q.split("[")[0].endswith("_stairs") and prop(q, "half", "bottom") == h

            def can(d):
                q = n[d]
                return not (st(q) and prop(q, "facing", "north") == f)
            shape = "straight"
            q = n[f]
            if st(q) and prop(q, "facing", "north") in (CW[f], CCW[f]) and can(OPP[prop(q, "facing", "north")]):
                shape = "outer_left" if prop(q, "facing", "north") == CCW[f] else "outer_right"
            else:
                q = n[OPP[f]]
                if st(q) and prop(q, "facing", "north") in (CW[f], CCW[f]) and can(prop(q, "facing", "north")):
                    shape = "inner_left" if prop(q, "facing", "north") == CCW[f] else "inner_right"
            if shape != "straight":
                out[x, y, z] = with_props(b, shape=shape)
    grid.update(out)


def pack(base_air):
    """The grid as boxes [x0, y0, z0, x1, y1, z1, block], bottom to top. Air is kept only where the ground had a block."""
    left = {p: b for p, b in grid.items() if b != "air" or not base_air(*p)}
    boxes = []
    for p in sorted(left, key=lambda q: (q[1], q[2], q[0])):
        if p not in left:
            continue
        b = left[p]
        x0, y0, z0 = p
        x1 = x0
        while left.get((x1 + 1, y0, z0)) == b:
            x1 += 1
        z1 = z0
        while all(left.get((x, y0, z1 + 1)) == b for x in range(x0, x1 + 1)):
            z1 += 1
        y1 = y0
        while all(left.get((x, y1 + 1, z)) == b for x in range(x0, x1 + 1) for z in range(z0, z1 + 1)):
            y1 += 1
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    del left[x, y, z]
        boxes.append([x0, y0, z0, x1, y1, z1, b])
    boxes.sort(key=lambda b: b[6] == "water")                         # water last, once whatever holds it is there
    return boxes


# ---- light ----
def glow(b):
    n = b.split("[")[0]
    if n in ("sea_lantern", "lava_cauldron", "campfire") or n == "lantern":
        return 15
    if n == "waxed_copper_bulb":
        return 15 if prop(b, "lit") == "true" else 0
    if n.endswith("candle"):
        return 3 * int(prop(b, "candles", "1")) if prop(b, "lit") == "true" else 0
    return {"end_rod": 14, "wall_torch": 14, "soul_lantern": 10, "amethyst_cluster": 5, "medium_amethyst_bud": 2}.get(n, 0)


def light_up(base, y0=-11, y1=46, room=5, fix=True):
    """No dark corners: monsters spawn where block light is 0. Floods light from every lamp, then hangs a lantern over (or
    sets a lacrima light in the paving under) each spot a monster could stand in the dark. Returns how many were added."""
    X, Z, Y = 208, 208, y1 - y0 + 1
    at = lambda x, y, z: ((y - y0) * Z + z + 8) * X + x + 8
    wall, lit = bytearray(X * Z * Y), bytearray(X * Z * Y)
    cell = {}

    def look(x, y, z):
        b = grid.get((x, y, z))
        return base(x, y, z) if b is None else None if b == "air" else b
    lamps = []
    for y in range(y0, y1 + 1):
        for z in range(-8, 200):
            for x in range(-8, 200):
                b = look(x, y, z)
                if b is None:
                    continue
                g = cell.get(b)
                if g is None:
                    e = glow(b)
                    g = cell[b] = (e, bool(full_cube(b)) and "glass" not in b and "leaves" not in b and "grate" not in b)
                if g[1]:
                    wall[at(x, y, z)] = 1
                if g[0]:
                    lamps.append((x, y, z, g[0]))
    near = (1, -1, X, -X, X * Z, -X * Z)
    size = len(lit)

    def flood(srcs):
        layers = [[] for _ in range(16)]
        for x, y, z, v in srcs:
            i = at(x, y, z)
            if lit[i] < v:
                lit[i] = v; layers[v].append(i)
        for v in range(15, 1, -1):
            for i in layers[v]:
                if lit[i] != v:
                    continue
                for d in near:
                    j = i + d
                    if 0 <= j < size and lit[j] < v - 1 and not wall[j]:
                        lit[j] = v - 1; layers[v - 1].append(j)
    flood(lamps)
    added, dark = 0, []
    for y in range(y0 + 1, y1 - 1):
        for z in range(-7, 199):
            for x in range(-7, 199):
                i = at(x, y, z)
                if not wall[i - X * Z] or wall[i] or lit[i] >= room or look(x, y, z) or look(x, y + 1, z):
                    continue
                roof = next((h for h in range(2, 6) if y + h <= y1 and look(x, y + h, z)), None)
                if lit[i] and roof is None:
                    continue
                dark.append((x, y, z))
                if not fix:
                    continue
                if roof is not None and wall[at(x, y + roof, z)] and roof >= 3:
                    put(x, y + roof - 1, z, "lantern[hanging=true]"); flood([(x, y + roof - 1, z, 15)])
                else:
                    put(x, y - 1, z, "sea_lantern"); flood([(x, y, z, 14)])
                added += 1
    return added if fix else dark
