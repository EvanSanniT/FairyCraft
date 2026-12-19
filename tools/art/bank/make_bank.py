#!/usr/bin/env python3
"""Generate the Sky Bank: a domed bank on a floating island in the Overworld sky. Original build, made by code.

  data/arcaneguilds/structure/bank/island_*.nbt  the island in four slices: rock, soil, gardens, plaza, isles
  data/arcaneguilds/structure/bank/bank.nbt      the bank, its towers, the vault under it (with its air)
  data/arcaneguilds/bank/layout.json             where each goes (from the island's centre on its lawn) and
                                                 the named spots: arrival, return pad, bankers, the box

Every position here is relative to the anchor: the island's centre, at the height players stand on the lawn.
The island is placed first and holds no air; the bank goes over it and carries the air of its rooms, so the hall,
the stairs and the vault are carved out of the island's rock and a rebuild clears them again.

The look: white quartz and gold, a weathered-copper dome and spires, a dark blackstone accent. The tellers are
Jewel Economy bankers (any mob tagged ``jewelbank``), placed by SkyBank.java at the ``banker_*`` spots.

Run from the repository root:
    python3 tools/art/bank/make_bank.py
Then preview:
    python3 tools/art/spirit/build_preview.py bank/island bank/bank
"""
import gzip
import json
import math
import struct
from pathlib import Path

DATA = Path("common/src/main/resources/data/arcaneguilds")
DATA_VERSION = 3955          # Minecraft 1.21.1
LAYOUT_VERSION = 1           # raise this to make live servers re-place the build

# ---- the plan, in anchor coordinates (y 0 = the lawn players walk on; north is -z) ----
HALL_Y = 4                   # walk height in the bank (the podium is 4 blocks up)
VAULT_Y = -14                # walk height in the vault
DOME = (0, -8)               # dome centre (x, z)
PLAZA = (0, 33)              # arrival plaza centre
BANKERS = [-10, -5, 0, 5, 10]


# =====================================================================================================
# NBT writer (big-endian, gzip)
# =====================================================================================================
class Byte(int):
    pass


def _name(n):
    b = n.encode()
    return struct.pack(">H", len(b)) + b


def _payload(v):
    if isinstance(v, Byte):
        return 1, struct.pack(">b", int(v))
    if isinstance(v, bool):
        return 1, struct.pack(">b", int(v))
    if isinstance(v, int):
        return 3, struct.pack(">i", v)
    if isinstance(v, str):
        return 8, _name(v)
    if isinstance(v, list):
        if not v:
            return 9, struct.pack(">bi", 0, 0)
        tid = _payload(v[0])[0]
        return 9, struct.pack(">bi", tid, len(v)) + b"".join(_payload(i)[1] for i in v)
    if isinstance(v, dict):
        body = b""
        for k, i in v.items():
            tid, p = _payload(i)
            body += struct.pack(">b", tid) + _name(k) + p
        return 10, body + b"\x00"
    raise TypeError(type(v))


def write_nbt(path, root):
    tid, body = _payload(root)
    path.parent.mkdir(parents=True, exist_ok=True)
    with gzip.open(path, "wb") as f:
        f.write(struct.pack(">b", tid) + _name("") + body)


def noise(x, z, seed=0):
    """Deterministic 0..1 hash noise (same every run)."""
    h = (x * 73856093) ^ (z * 19349663) ^ (seed * 83492791)
    h = (h ^ (h >> 13)) * 1274126177
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def smooth(x, z, scale, seed=0):
    """Smooth value noise 0..1 at a given cell size."""
    fx, fz = x / scale, z / scale
    x0, z0 = math.floor(fx), math.floor(fz)
    tx, tz = fx - x0, fz - z0
    tx, tz = tx * tx * (3 - 2 * tx), tz * tz * (3 - 2 * tz)
    a, b = noise(x0, z0, seed), noise(x0 + 1, z0, seed)
    c, d = noise(x0, z0 + 1, seed), noise(x0 + 1, z0 + 1, seed)
    return (a + (b - a) * tx) * (1 - tz) + (c + (d - c) * tx) * tz


# =====================================================================================================
# A sparse grid with two layers: the island (placed first, no air) and the bank (placed over it, with air)
# =====================================================================================================
AIR = ("minecraft:air", ())


class Build:
    def __init__(self):
        self.grid = {}          # (x, y, z) -> (layer, state)
        self.nbt = {}           # (x, y, z) -> block entity nbt
        self.layer = "island"

    def put(self, x, y, z, name, **props):
        if ":" not in name:
            name = "minecraft:" + name
        self.grid[(x, y, z)] = (self.layer, (name, tuple(sorted((k, str(v).lower()) for k, v in props.items()))))
        self.nbt.pop((x, y, z), None)

    def air(self, x, y, z):
        """Clears a spot. On the bank layer it is carried as air (to carve the island); on the island it is a hole."""
        if self.layer == "bank":
            self.grid[(x, y, z)] = ("bank", AIR)
        else:
            self.grid.pop((x, y, z), None)
        self.nbt.pop((x, y, z), None)

    def get(self, x, y, z):
        g = self.grid.get((x, y, z))
        if not g or g[1] == AIR:
            return None
        return g[1][0].split(":")[1]

    def solid(self, x, y, z):
        return self.get(x, y, z) is not None

    def fill(self, x0, y0, z0, x1, y1, z1, name, **props):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.put(x, y, z, name, **props)

    def clear(self, x0, y0, z0, x1, y1, z1):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.air(x, y, z)

    def sign(self, x, y, z, facing, lines, wood="dark_oak", color="yellow"):
        """A glowing wall sign whose text faces ``facing`` (it hangs on the block behind it)."""
        self.put(x, y, z, f"{wood}_wall_sign", facing=facing, waterlogged=False)
        msgs = [json.dumps({"text": t}) for t in (lines + ["", "", "", ""])[:4]]
        self.nbt[(x, y, z)] = {"id": "minecraft:sign",
                               "front_text": {"messages": msgs, "color": color, "has_glowing_text": Byte(1)},
                               "back_text": {"messages": [json.dumps({"text": ""})] * 4, "color": "black",
                                             "has_glowing_text": Byte(0)},
                               "is_waxed": Byte(1)}

    def banner(self, x, y, z, facing, colour):
        self.put(x, y, z, f"{colour}_wall_banner", facing=facing)
        self.nbt[(x, y, z)] = {"id": "minecraft:banner"}

    def settle_lanterns(self):
        """A lantern drops unless the face it hangs from or stands on is full: swap a slab there for its block."""
        full = {"smooth_quartz_slab": "smooth_quartz", "quartz_slab": "quartz_block",
                "polished_blackstone_slab": "polished_blackstone", "smooth_stone_slab": "smooth_stone",
                "dark_oak_slab": "dark_oak_planks", "waxed_oxidized_cut_copper_slab": "waxed_oxidized_cut_copper"}
        for (x, y, z), (layer, (name, props)) in list(self.grid.items()):
            if name not in ("minecraft:lantern", "minecraft:soul_lantern"):
                continue
            hanging = ("hanging", "true") in props
            pos = (x, y + 1, z) if hanging else (x, y - 1, z)
            under = self.grid.get(pos)
            if under is None or under[1] == AIR:
                if hanging:
                    raise SystemExit(f"hanging lantern at {(x, y, z)} has nothing above it")
                continue
            uname, uprops = under[1]
            if uname.endswith("_slab") and ("type", "top" if hanging else "bottom") in uprops:
                short = uname.split(":")[1]
                if short not in full:
                    raise SystemExit(f"lantern at {(x, y, z)} rests on {short}: add its full block")
                self.grid[pos] = (under[0], ("minecraft:" + full[short], ()))

    def save(self, layer, path, keep_air, keep=lambda p: True):
        cells = {p: s for p, (l, s) in self.grid.items() if l == layer and (keep_air or s != AIR) and keep(p)}
        xs = [p[0] for p in cells]
        ys = [p[1] for p in cells]
        zs = [p[2] for p in cells]
        lo = (min(xs), min(ys), min(zs))
        size = [max(xs) - lo[0] + 1, max(ys) - lo[1] + 1, max(zs) - lo[2] + 1]
        palette, index, blocks = [], {}, []
        for (x, y, z), state in sorted(cells.items(), key=lambda i: (i[0][1], i[0][2], i[0][0])):
            if state not in index:
                index[state] = len(palette)
                entry = {"Name": state[0]}
                if state[1]:
                    entry["Properties"] = dict(state[1])
                palette.append(entry)
            b = {"pos": [x - lo[0], y - lo[1], z - lo[2]], "state": index[state]}
            if (x, y, z) in self.nbt:
                b["nbt"] = self.nbt[(x, y, z)]
            blocks.append(b)
        write_nbt(path, {"size": size, "palette": palette, "blocks": blocks, "entities": [],
                         "DataVersion": DATA_VERSION})
        return lo, size, len(blocks)


B = Build()
OPP = {"north": "south", "south": "north", "east": "west", "west": "east"}


# =====================================================================================================
# The island
# =====================================================================================================
RX, RZ = 50, 54              # half-widths of the main island


def edge_t(x, z):
    """0 at the centre, 1 at the wobbly rim, above 1 outside."""
    a = math.atan2(z, x)
    wob = 1 + 0.06 * math.sin(3 * a + 0.7) + 0.04 * math.sin(7 * a + 2.1) + 0.025 * math.sin(13 * a + 0.3)
    return math.hypot(x / RX, z / RZ) / wob


def lawn_top(x, z):
    """The lawn's y at (x, z): flat, then dropping a few blocks over the outer rim."""
    t = edge_t(x, z)
    if t <= 0.86:
        return -1
    return -1 - int(round((t - 0.86) / 0.14 * 3))


def depth_at(x, z):
    """How many blocks the rock hangs below the lawn: a long lumpy cone, deepest under the vault."""
    t = edge_t(x, z)
    cone = 54 * max(0.0, 1 - t) ** 1.25
    lumps = 7 * smooth(x, z, 9, 1) + 4 * smooth(x, z, 4, 2)
    spikes = 14 * max(0.0, smooth(x, z, 6, 3) - 0.62) / 0.38 * (1 - t)
    keel = 0
    if abs(x) <= 14 and -20 <= z <= 2:          # the vault needs rock around it
        keel = 24
    return int(max(3, cone + lumps * (1 - t * 0.6) + spikes, keel))


def strata(i, d, x, z):
    """Rock by depth below the lawn: soil, banded stone, deepslate, and calcite and amethyst only at a deep tip."""
    if i <= 3:
        return "dirt" if i > 1 or noise(x, z, 4) < 0.85 else "coarse_dirt"
    band = (i + int(3 * smooth(x, z, 11, 5))) % 7
    if d > 30 and i > d - 4:
        return "amethyst_block" if noise(x, z, i) > 0.5 else "calcite"
    if i < 14:
        return "tuff" if band == 0 else "andesite" if band == 4 else "stone"
    if i < 30:
        return "cobbled_deepslate" if band == 2 else "tuff" if band == 5 else "deepslate"
    return "deepslate" if band % 3 else "smooth_basalt"


def build_island():
    B.layer = "island"
    for x in range(-RX - 6, RX + 7):
        for z in range(-RZ - 6, RZ + 7):
            if edge_t(x, z) > 1:
                continue
            top = lawn_top(x, z)
            d = depth_at(x, z)
            B.put(x, top, z, "grass_block", snowy=False)
            bottom = top - d
            for y in range(top - 1, bottom - 1, -1):
                i = top - y
                B.put(x, y, z, strata(i, d, x, z))
            # the underside: ore showing where the rock thins out, roots and crystals hanging off
            u = noise(x, z, 6)
            if d > 18 and u > 0.9:
                B.put(x, bottom, z, "raw_gold_block")
            elif d > 10 and u > 0.8:
                B.put(x, bottom, z, "deepslate_gold_ore" if d > 25 else "gold_ore")
            elif u < 0.04:
                B.put(x, bottom, z, "glowstone")
            hang = noise(x, z, 7)
            if d < 9 and hang > 0.8:
                B.put(x, bottom - 1, z, "hanging_roots", waterlogged=False)
            elif d > 30 and hang > 0.86:
                dripstone(x, bottom - 1, z, 2 + int(noise(x, z, 8) * 4))
            elif d > 30 and hang > 0.78:
                B.put(x, bottom - 1, z, "amethyst_cluster", facing="down", waterlogged=False)
            elif d > 12 and hang < 0.012:
                for k in range(1, 3 + int(noise(x, z, 9) * 4)):
                    B.put(x, bottom - k, z, "chain", axis="y")
                B.put(x, bottom - 3 - int(noise(x, z, 9) * 4), z, "lantern", hanging=True, waterlogged=False)
    # vines curtain the rim
    for x in range(-RX - 6, RX + 7):
        for z in range(-RZ - 6, RZ + 7):
            if edge_t(x, z) > 1:
                continue
            top = lawn_top(x, z)
            for dx, dz, face in ((1, 0, "west"), (-1, 0, "east"), (0, 1, "north"), (0, -1, "south")):
                nx, nz = x + dx, z + dz
                if edge_t(nx, nz) > 1 and noise(x, z, 10 + dx * 3 + dz) > 0.78:
                    n = 2 + int(noise(nx, nz, 11) * 5)
                    for k in range(n):
                        if not B.solid(nx, top - k, nz):
                            B.put(nx, top - k, nz, "vine", **{face: True, "up": False})


def dripstone(x, y, z, n):
    """A downward stalactite of n pointed dripstone blocks."""
    for k in range(n):
        if k == n - 1:
            th = "tip"
        elif k == n - 2:
            th = "frustum"
        elif k == 0:
            th = "base"
        else:
            th = "middle"
        B.put(x, y - k, z, "pointed_dripstone", vertical_direction="down", thickness=th, waterlogged=False)


def islet(cx, cy, cz, r, seed, top_block="grass_block"):
    """A small outlying isle: lawn at cy - 1, a rocky cone under it."""
    B.layer = "island"
    for x in range(cx - r - 2, cx + r + 3):
        for z in range(cz - r - 2, cz + r + 3):
            dx, dz = x - cx, z - cz
            a = math.atan2(dz, dx)
            rr = r * (1 + 0.12 * math.sin(3 * a + seed) + 0.07 * math.sin(5 * a + 2 * seed))
            t = math.hypot(dx, dz) / rr
            if t > 1:
                continue
            top = cy - 1 - (1 if t > 0.8 else 0)
            d = int(2 + r * 1.8 * (1 - t) ** 1.2 + 3 * smooth(x, z, 3, seed))
            B.put(x, top, z, top_block, **({"snowy": False} if top_block == "grass_block" else {}))
            for i in range(1, d + 1):
                B.put(x, top - i, z, strata(i, d, x, z))
            if d > 6 and noise(x, z, seed + 20) > 0.8:
                B.put(x, top - d - 1, z, "amethyst_cluster", facing="down", waterlogged=False)
            elif noise(x, z, seed + 21) > 0.7:
                B.put(x, top - d - 1, z, "hanging_roots", waterlogged=False)


# =====================================================================================================
# Small pieces
# =====================================================================================================
def lamp_post(x, z, y=0, tall=4):
    """A blackstone lamp post with a gold collar and a hanging lantern on each side."""
    B.layer = "island"
    B.put(x, y, z, "chiseled_polished_blackstone")
    for k in range(1, tall + 1):
        B.put(x, y + k, z, "polished_blackstone_wall", up=True, east="none", west="none", north="none", south="none")
    B.put(x, y + tall - 2, z, "gold_block")
    B.put(x, y + tall + 1, z, "lantern", hanging=False, waterlogged=False)
    along_x = (x + z) % 2 == 1
    for d in (1, -1):
        dx, dz = (d, 0) if along_x else (0, d)
        conn = {"east": "low" if along_x else "none", "west": "low" if along_x else "none",
                "north": "none" if along_x else "low", "south": "none" if along_x else "low"}
        B.put(x + dx, y + tall, z + dz, "polished_blackstone_wall", up=False, **conn)
        B.put(x + dx, y + tall - 1, z + dz, "lantern", hanging=True, waterlogged=False)
    B.put(x, y + tall, z, "polished_blackstone_wall", up=True, east="low" if along_x else "none",
          west="low" if along_x else "none", north="none" if along_x else "low", south="none" if along_x else "low")


def bench(x, z, facing, y=0, length=3, along="x"):
    """A dark oak bench (stairs) with slab arms."""
    B.layer = "island"
    for i in range(length):
        bx, bz = (x + i, z) if along == "x" else (x, z + i)
        B.put(bx, y, bz, "dark_oak_stairs", facing=facing, half="bottom", shape="straight", waterlogged=False)
    a, b = ((x - 1, z), (x + length, z)) if along == "x" else ((x, z - 1), (x, z + length))
    for p in (a, b):
        B.put(p[0], y, p[1], "dark_oak_slab", type="bottom", waterlogged=False)


def fountain(cx, cz, r, y=0):
    """A round basin (enclosed, so the water stays put) with a tiered quartz centre."""
    B.layer = "island"
    for x in range(cx - r - 1, cx + r + 2):
        for z in range(cz - r - 1, cz + r + 2):
            d = math.hypot(x - cx, z - cz)
            if d <= r + 0.5:
                B.put(x, y - 2, z, "smooth_quartz")
                if d > r - 0.5:
                    B.put(x, y - 1, z, "smooth_quartz")
                    B.put(x, y, z, "smooth_quartz_slab", type="bottom", waterlogged=False)
                else:
                    B.put(x, y - 1, z, "water", level=0)
                    B.put(x, y - 3, z, "smooth_quartz")
    B.put(cx, y - 1, cz, "smooth_quartz")
    B.put(cx, y, cz, "quartz_pillar", axis="y")
    B.put(cx, y + 1, cz, "chiseled_quartz_block")
    for dx, dz, f in ((1, 0, "east"), (-1, 0, "west"), (0, 1, "south"), (0, -1, "north")):
        B.put(cx + dx, y + 1, cz + dz, "quartz_stairs", facing=OPP[f], half="top", shape="straight", waterlogged=False)
    B.put(cx, y + 2, cz, "gold_block")
    B.put(cx, y + 3, cz, "lantern", hanging=False, waterlogged=False)


def cherry(x, z, y=0, h=5, seed=0):
    """A cherry tree with a wide pink crown and petals under it."""
    B.layer = "island"
    for k in range(h):
        B.put(x, y + k, z, "cherry_log", axis="y")
    for dy in range(-1, 3):
        rr = 3.6 - abs(dy - 0.5) * 0.9
        for dx in range(-4, 5):
            for dz in range(-4, 5):
                if math.hypot(dx, dz) <= rr and noise(x + dx, z + dz, seed + dy) > 0.12:
                    p = (x + dx, y + h - 1 + dy, z + dz)
                    if not B.solid(*p):
                        B.put(*p, "cherry_leaves", persistent=True, distance=1, waterlogged=False)
    for dx in range(-4, 5):
        for dz in range(-4, 5):
            if 1.5 < math.hypot(dx, dz) <= 4.2 and noise(x + dx, z + dz, seed + 9) > 0.55 \
                    and not B.solid(x + dx, y, z + dz):
                B.put(x + dx, y, z + dz, "pink_petals", facing="north", flower_amount=1 + int(noise(dx, dz, seed) * 4))


def topiary(x, z, y=0):
    """A clipped cone of leaves in a quartz planter."""
    B.layer = "island"
    B.put(x, y, z, "smooth_quartz")
    for k, rr in ((1, 1.0), (2, 1.0), (3, 0.0)):
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                if math.hypot(dx, dz) <= rr + 0.01:
                    B.put(x + dx, y + k, z + dz, "azalea_leaves", persistent=True, distance=1, waterlogged=False)
    B.put(x, y + 4, z, "flowering_azalea_leaves", persistent=True, distance=1, waterlogged=False)


def hedge(x0, z0, x1, z1, y=0):
    B.layer = "island"
    B.fill(x0, y, z0, x1, y, z1, "oak_leaves", persistent=True, distance=1, waterlogged=False)


FONT = {
    "S": ["###", "#..", "###", "..#", "###"],
    "K": ["#.#", "##.", "#..", "##.", "#.#"],
    "Y": ["#.#", "#.#", ".#.", ".#.", ".#."],
    "B": ["##.", "#.#", "##.", "#.#", "##."],
    "A": [".#.", "#.#", "###", "#.#", "#.#"],
    "N": ["#.#", "###", "###", "###", "#.#"],
}


def letters(text, x0, ytop, z, block):
    """Writes 3x5 letters on the plane z, left to right from x0, top row at ytop."""
    x = x0
    for ch in text:
        if ch == " ":
            x += 2
            continue
        rows = FONT[ch]
        for r, row in enumerate(rows):
            for c, px in enumerate(row):
                if px == "#":
                    B.put(x + c, ytop - r, z, block)
        x += 4


def text_width(text):
    return sum(2 if c == " " else 4 for c in text) - 1


# =====================================================================================================
# The grounds: plaza, avenue, gardens, overlooks, the orchard
# =====================================================================================================
def build_grounds():
    B.layer = "island"
    px, pz = PLAZA
    # the arrival plaza: a round deepslate court with gold rings and a sixteen-point star
    for x in range(px - 12, px + 13):
        for z in range(pz - 12, pz + 13):
            d = math.hypot(x - px, z - pz)
            a = math.atan2(z - pz, x - px)
            if d > 11.5:
                continue
            ray = abs(math.cos(8 * a)) > 0.93 and 3 < d < 9.5
            if d > 10.5:
                mat = "polished_blackstone_bricks"
            elif d > 9.5:
                mat = "gold_block"
            elif ray:
                mat = "gold_block" if d > 7 else "yellow_glazed_terracotta"
            elif 5.5 < d <= 6.5:
                mat = "lapis_block"
            elif d <= 2.5:
                mat = "chiseled_quartz_block"
            else:
                mat = "polished_deepslate" if (x + z) % 2 else "deepslate_tiles"
            B.put(x, -1, z, mat)
            for k in range(2, 4):
                B.put(x, -k, z, "deepslate_bricks")
    # the return pad: a lodestone in a ring of gold, with glow under glass around it
    B.put(px, -1, pz, "lodestone")
    for dx, dz in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
        B.put(px + dx, -1, pz + dz, "ochre_froglight")
    # low balustrade on the plaza's south half, with lamp posts at the gaps
    for a10 in range(0, 360, 4):
        a = math.radians(a10)
        if math.sin(a) < 0.15:
            continue
        x, z = round(px + 11 * math.cos(a)), round(pz + 11 * math.sin(a))
        B.put(x, 0, z, "diorite_wall", up=True, east="low", west="low", north="low", south="low")
    for a10 in (45, 135):
        a = math.radians(a10)
        lamp_post(round(px + 11 * math.cos(a)), round(pz + 11 * math.sin(a)), tall=5)
    # the avenue north to the bank steps: blackstone kerbs, quartz paving, gold strip down the middle
    for z in range(17, pz - 10):
        for x in range(-4, 5):
            mat = "smooth_quartz" if abs(x) < 4 else "polished_blackstone"
            if x == 0:
                mat = "gold_block" if z % 4 == 0 else "smooth_quartz"
            B.put(x, -1, z, mat)
        for sx in (-6, 6):
            B.put(sx, -1, z, "grass_block", snowy=False)
            B.put(sx, 0, z, "oak_leaves", persistent=True, distance=1, waterlogged=False)
    for z in (18, 22):
        for sx in (-5, 5):
            lamp_post(sx, z, tall=4)
    # flower beds either side of the avenue
    flowers = ["allium", "cornflower", "oxeye_daisy", "lily_of_the_valley", "white_tulip", "azure_bluet"]
    for z in range(17, 23):
        for x in list(range(-14, -7)) + list(range(8, 15)):
            B.put(x, -1, z, "grass_block", snowy=False)
            if noise(x, z, 30) > 0.35:
                B.put(x, 0, z, flowers[int(noise(x, z, 31) * len(flowers))])
    # the forecourt between avenue and steps
    for z in range(14, 17):
        for x in range(-20, 21):
            B.put(x, -1, z, "smooth_quartz" if (x + z) % 3 else "polished_diorite")
    # paths around the bank: a ring road of quartz
    for x in range(-29, 30):
        for z in range(-31, 17):
            ring = (25 <= abs(x) <= 29 and -31 <= z <= 16) or (-31 <= z <= -28 and abs(x) <= 29)
            if ring:
                B.put(x, -1, z, "smooth_quartz" if abs(x) not in (25, 29) and z not in (-31,) else "polished_blackstone")
    for z in range(-27, 15, 14):
        for sx in (-27, 27):
            lamp_post(sx, z, tall=4)

    # the east and west gardens: hedged parterres around a fountain, benches, topiary at the corners
    for sx in (-1, 1):
        cx, cz = 40 * sx, -6
        fountain(cx, cz, 4)
        for x in range(cx - 10, cx + 11):
            for z in range(cz - 14, cz + 15):
                if edge_t(x, z) > 0.86:
                    continue
                d = math.hypot(x - cx, z - cz)
                if 5.5 < d < 7.5:
                    B.put(x, -1, z, "gravel" if (x + z) % 5 else "smooth_quartz")
                elif abs(x - cx) <= 1 or abs(z - cz) <= 1:
                    if d >= 7.5:
                        B.put(x, -1, z, "gravel")
                elif d >= 7.5 and (abs(x - cx) in (2, 9) or abs(z - cz) in (2, 13)):
                    B.put(x, 0, z, "oak_leaves", persistent=True, distance=1, waterlogged=False)
                elif d >= 7.5 and noise(x, z, 32) > 0.5:
                    B.put(x, 0, z, ["red_tulip", "pink_tulip", "orange_tulip", "poppy", "peony"][int(noise(x, z, 33) * 4)])
        for dx, dz in ((-8, -11), (8, -11), (-8, 11), (8, 11)):
            topiary(cx + dx, cz + dz)
        bench(cx - 1, cz - 8, "north", length=3)
        bench(cx - 1, cz + 8, "south", length=3)
        lamp_post(cx - 6, cz, tall=4)
        lamp_post(cx + 6, cz, tall=4)
        # overlook terraces off the garden rims, with a balustrade and a pair of benches
        ox = 46 * sx
        for x in range(min(ox, ox + 6 * sx), max(ox, ox + 6 * sx) + 1):
            for z in range(cz - 5, cz + 6):
                B.put(x, -1, z, "polished_deepslate" if (x + z) % 2 else "deepslate_tiles")
                for k in range(2, 6 - abs(z - cz) // 2):
                    B.put(x, -k, z, "deepslate_bricks")
                edge = x == ox + 6 * sx or abs(z - cz) == 5
                if edge:
                    B.put(x, 0, z, "diorite_wall", up=True, east="low", west="low", north="low", south="low")
        lamp_post(ox + 6 * sx, cz - 5, tall=4)
        lamp_post(ox + 6 * sx, cz + 5, tall=4)
        bench(ox + 2 * sx, cz - 3, "east" if sx < 0 else "west", length=2, along="z")
        bench(ox + 2 * sx, cz + 2, "east" if sx < 0 else "west", length=2, along="z")

    # the orchard behind the bank: cherry trees round a long reflecting pool
    for z in range(-46, -35):
        for x in range(-9, 10):
            rim = abs(x) == 9 or z in (-46, -36)
            B.put(x, -1, z, "smooth_quartz" if rim else "water", **({} if rim else {"level": 0}))
            B.put(x, -2, z, "smooth_quartz")
            if rim:
                B.put(x, 0, z, "smooth_quartz_slab", type="bottom", waterlogged=False)
    for i, (x, z) in enumerate([(-16, -36), (-17, -45), (16, -36), (17, -45), (-24, -40), (24, -40), (0, -51)]):
        cherry(x, z, y=lawn_top(x, z) + 1, h=5 + i % 2, seed=40 + i)
    lamp_post(-11, -41, tall=4)
    lamp_post(11, -41, tall=4)

    # lamps out on the lawn so the grass stays lit at night
    for (x, z) in [(-36, 24), (36, 24), (-22, 36), (22, 36), (-38, -30), (38, -30), (0, 47), (-30, -44), (30, -44)]:
        if edge_t(x, z) < 0.84 and not B.solid(x, 0, z):
            lamp_post(x, z, tall=4)
    # scattered flowers and grass on the open lawn
    for x in range(-RX, RX + 1):
        for z in range(-RZ, RZ + 1):
            if edge_t(x, z) > 0.97:
                continue
            top = lawn_top(x, z)
            if B.get(x, top, z) != "grass_block" or B.solid(x, top + 1, z):
                continue
            n = noise(x, z, 34)
            if n > 0.92:
                B.put(x, top + 1, z, ["dandelion", "poppy", "azure_bluet", "oxeye_daisy", "cornflower"][int(noise(x, z, 35) * 5)])
            elif n > 0.7:
                B.put(x, top + 1, z, "short_grass")


def build_islets():
    # five outlying isles at different heights; the west one carries a pavilion and a rope bridge back
    islet(-64, 0, 14, 7, 51)
    islet(60, 6, -12, 6, 52)
    islet(22, 16, -66, 5, 53)
    islet(-34, -12, -60, 5, 54)
    islet(54, 10, 40, 4, 55)
    # the pavilion: six quartz pillars under a copper roof
    cx, cz = -64, 14
    B.layer = "island"
    for x in range(cx - 4, cx + 5):
        for z in range(cz - 4, cz + 5):
            if math.hypot(x - cx, z - cz) <= 4.3:
                B.put(x, -1, z, "smooth_quartz" if math.hypot(x - cx, z - cz) > 1.5 else "gold_block")
    for k in range(6):
        a = k * math.pi / 3
        x, z = round(cx + 3.5 * math.cos(a)), round(cz + 3.5 * math.sin(a))
        for y in range(0, 4):
            B.put(x, y, z, "quartz_pillar", axis="y")
    for x in range(cx - 5, cx + 6):
        for z in range(cz - 5, cz + 6):
            d = math.hypot(x - cx, z - cz)
            if d <= 5.2:
                y = 4 + int((5.2 - d) / 1.8)
                B.put(x, y, z, "waxed_oxidized_cut_copper")
    B.put(cx, 7, cz, "gold_block")
    B.put(cx, 8, cz, "lightning_rod", facing="up", powered=False, waterlogged=False)
    B.put(cx, 3, cz, "lantern", hanging=True, waterlogged=False)
    B.put(cx, 4, cz, "gold_block")
    bench(cx - 1, cz + 2, "south", length=3)
    # the rope bridge from the west lawn out to the pavilion isle, sagging a block in the middle
    for x in range(-57, -41):
        sag = -1 if -54 <= x <= -47 else 0
        for z in (13, 14, 15):
            B.put(x, -1 + sag, z, "spruce_slab", type="top", waterlogged=False)
        for z in (12, 16):
            B.put(x, sag, z, "spruce_fence", north=False, south=False, east=True, west=True, waterlogged=False)
            B.put(x, sag + 1, z, "chain", axis="x")
    # a lamp on each isle so they glow at night
    for (x, y, z) in [(60, 6, -12), (22, 16, -66), (-34, -12, -60), (54, 10, 40)]:
        lamp_post(x, z, y=y, tall=3)


# =====================================================================================================
# The bank
# =====================================================================================================
X0, X1 = -18, 18             # outer walls
Z0, Z1 = -26, 8              # back and front walls
TOP = 24                     # hall ceiling (walk height 4 -> 20 tall)
COLS = [-15, -9, -3, 3, 9, 15]


def column(x, z, y0, y1):
    """A round quartz column: plinth, fluted shaft, gold-banded capital."""
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            B.put(x + dx, y0, z + dz, "polished_diorite")
    for dx, dz, f in ((1, 0, "east"), (-1, 0, "west"), (0, 1, "south"), (0, -1, "north")):
        B.put(x + dx, y0 + 1, z + dz, "quartz_stairs", facing=OPP[f], half="bottom", shape="straight", waterlogged=False)
    B.put(x, y0 + 1, z, "quartz_pillar", axis="y")
    for y in range(y0 + 2, y1 - 1):
        B.put(x, y, z, "quartz_pillar", axis="y")
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            B.put(x + dx, y, z + dz, "quartz_pillar", axis="y")
    for dx, dz, f in ((1, 0, "east"), (-1, 0, "west"), (0, 1, "south"), (0, -1, "north")):
        B.put(x + dx, y1 - 1, z + dz, "gold_block")
    B.put(x, y1 - 1, z, "quartz_pillar", axis="y")
    for dx in (-1, 0, 1):
        for dz in (-1, 0, 1):
            B.put(x + dx, y1, z + dz, "chiseled_quartz_block")
    for dx, dz in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
        B.put(x + dx, y1 - 1, z + dz, "quartz_stairs", facing="north" if dz > 0 else "south", half="top",
              shape="straight", waterlogged=False)


def arch_window(x_or_z, along, fixed, y0, h, w=3, frame="quartz_pillar"):
    """A tall round-headed window of glass panes on a wall plane.
    along='z': the wall is the plane x=fixed, the window centred at z=x_or_z; along='x' likewise."""
    half = w // 2
    for i in range(-half - 1, half + 2):
        for y in range(y0 - 1, y0 + h + 2):
            px, pz = (fixed, x_or_z + i) if along == "z" else (x_or_z + i, fixed)
            inside = abs(i) <= half and y0 <= y < y0 + h
            top_arch = abs(i) <= half - 1 and y == y0 + h
            if inside or top_arch:
                B.put(px, y, pz, "glass_pane", **panes(along))
            elif abs(i) == half + 1 and y0 - 1 <= y < y0 + h:
                B.put(px, y, pz, frame, axis="y")
            elif y == y0 - 1 and abs(i) <= half:
                B.put(px, y, pz, "chiseled_quartz_block")
            elif y >= y0 + h and abs(i) <= half + 1:
                B.put(px, y, pz, "gold_block" if (abs(i) == half + 1 and y == y0 + h) or (i == 0 and y == y0 + h + 1)
                      else "smooth_quartz")


def panes(along):
    if along == "z":
        return dict(north=True, south=True, east=False, west=False, waterlogged=False)
    return dict(east=True, west=True, north=False, south=False, waterlogged=False)


def build_bank():
    B.layer = "bank"
    # -- the podium and the great steps --
    for x in range(X0 - 2, X1 + 3):
        for z in range(Z0 - 2, Z1 + 6):
            for y in range(-1, HALL_Y):
                edge = x in (X0 - 2, X1 + 2) or z in (Z0 - 2,)
                B.put(x, y, z, "polished_andesite" if y == HALL_Y - 1 and edge else
                      "smooth_stone" if (y + 1) % 2 == 0 else "stone_bricks")
            B.put(x, HALL_Y - 1, z, "polished_andesite" if x in (X0 - 2, X1 + 2) else "smooth_quartz")
    for k in range(HALL_Y):
        z = Z1 + 6 + (HALL_Y - 1 - k)            # lowest step furthest south
        for x in range(-13, 14):
            for y in range(-1, k):
                B.put(x, y, z, "stone_bricks")
            B.put(x, k, z, "quartz_stairs", facing="north", half="bottom", shape="straight", waterlogged=False)
        for sx in (-14, 14):                      # cheek walls with gold-capped piers
            for y in range(-1, k + 2):
                B.put(sx, y, z, "polished_diorite")
    for sx in (-14, 14):
        B.put(sx, 2, Z1 + 9, "gold_block")
        B.put(sx, 3, Z1 + 9, "lantern", hanging=False, waterlogged=False)

    # -- the hall: floor, walls, interior air --
    B.clear(X0 + 1, HALL_Y, Z0 + 1, X1 - 1, TOP - 1, Z1 - 1)
    for x in range(X0 + 1, X1):
        for z in range(Z0 + 1, Z1):
            d = math.hypot(x - DOME[0], z - DOME[1])
            a = math.atan2(z - DOME[1], x - DOME[0])
            if d <= 9.5:
                if d > 8.5:
                    m = "gold_block"
                elif d > 7.5:
                    m = "polished_blackstone"
                elif abs(math.cos(4 * a)) > 0.97 and d > 1.5:
                    m = "ochre_froglight" if 6.5 < d <= 7.5 else "gold_block"
                elif abs(math.sin(4 * a)) > 0.985 and d > 2.5:
                    m = "yellow_glazed_terracotta"
                elif 2.5 < d <= 3.5:
                    m = "lapis_block"
                elif d <= 1.5:
                    m = "gold_block"
                else:
                    m = "smooth_quartz"
            elif abs(x) in (X1 - 1,) or z in (Z0 + 1, Z1 - 1):
                m = "polished_blackstone"
            elif (x // 2 + z // 2) % 2:
                m = "polished_diorite"
            else:
                m = "polished_andesite"
            B.put(x, HALL_Y - 1, z, m)
    # walls: rusticated base, quartz above, pilasters outside
    for y in range(HALL_Y, TOP + 1):
        for x in range(X0, X1 + 1):
            for z in (Z0, Z1):
                B.put(x, y, z, wall_mat(x, y, z))
        for z in range(Z0, Z1 + 1):
            for x in (X0, X1):
                B.put(x, y, z, wall_mat(x, y, z))
    for z in range(Z0, Z1 + 1, 6):           # pilasters on the side walls
        for sx in (X0 - 1, X1 + 1):
            for y in range(HALL_Y, TOP):
                B.put(sx, y, z, "quartz_pillar", axis="y")
            B.put(sx, TOP - 1, z, "chiseled_quartz_block")
            B.put(sx, HALL_Y, z, "polished_diorite")
    for x in range(X0, X1 + 1, 6):           # and on the back wall
        for y in range(HALL_Y, TOP):
            B.put(x, y, Z0 - 1, "quartz_pillar", axis="y")
    # tall arched windows between the pilasters
    for z in range(Z0 + 9, Z1 - 1, 6):         # above the balconies; the back corners belong to the towers
        arch_window(z, "z", X0, HALL_Y + 7, 9)
        arch_window(z, "z", X1, HALL_Y + 7, 9)
    for x in (-9, 9):
        arch_window(x, "x", Z0, HALL_Y + 7, 9)
    # the cornice and roof parapet
    for x in range(X0 - 1, X1 + 2):
        for z in range(Z0 - 1, Z1 + 1):
            if x in (X0 - 1, X1 + 1) or z in (Z0 - 1,):
                B.put(x, TOP + 1, z, "smooth_quartz")
    for x in range(X0 - 2, X1 + 3):
        for z, f in ((Z0 - 2, "north"),):
            B.put(x, TOP + 1, z, "quartz_stairs", facing="south", half="top", shape="straight", waterlogged=False)
    for z in range(Z0 - 2, Z1 + 1):
        B.put(X0 - 2, TOP + 1, z, "quartz_stairs", facing="east", half="top", shape="straight", waterlogged=False)
        B.put(X1 + 2, TOP + 1, z, "quartz_stairs", facing="west", half="top", shape="straight", waterlogged=False)
    # the flat roof and its balustrade with urns
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1):
            B.put(x, TOP + 1, z, "smooth_quartz" if math.hypot(x - DOME[0], z - DOME[1]) > 11.5 else B.get(x, TOP + 1, z) or "smooth_quartz")
    for x in range(X0 - 1, X1 + 2):
        for z in (Z0 - 1, Z1):
            B.put(x, TOP + 2, z, "diorite_wall", up=x % 4 == 0, east="low", west="low", north="none", south="none")
    for z in range(Z0 - 1, Z1 + 1):
        for x in (X0 - 1, X1 + 1):
            B.put(x, TOP + 2, z, "diorite_wall", up=z % 4 == 0, east="none", west="none", north="low", south="low")
    for x, z in ((X0 - 1, Z0 - 1), (X1 + 1, Z0 - 1), (X0 - 1, Z1), (X1 + 1, Z1)):
        B.put(x, TOP + 2, z, "gold_block")
        B.put(x, TOP + 3, z, "decorated_pot", facing="south", waterlogged=False, cracked=False)

    build_ceiling()
    build_dome()
    build_portico()
    build_towers()
    build_interior()
    build_vault()


def wall_mat(x, y, z):
    if y < HALL_Y + 3:
        return "polished_andesite" if (y - HALL_Y) == 2 else ("stone_bricks" if (x + z + y) % 2 else "smooth_stone")
    if y == HALL_Y + 3:
        return "gold_block" if (x + z) % 3 == 0 else "smooth_quartz"
    if y >= TOP - 2:
        return "chiseled_quartz_block" if (x + z) % 2 == 0 and y == TOP - 1 else "smooth_quartz"
    return "quartz_bricks"


def build_ceiling():
    """A coffered ceiling, glowstone at the heart of each coffer, open in a ring under the drum."""
    for x in range(X0 + 1, X1):
        for z in range(Z0 + 1, Z1):
            d = math.hypot(x - DOME[0], z - DOME[1])
            if d <= 10.5:
                continue
            gx, gz = (x - X0) % 4, (z - Z0) % 4
            if gx == 0 or gz == 0:
                m = "smooth_quartz"
            elif gx == 2 and gz == 2:
                m = "glowstone"
            else:
                m = "quartz_bricks"
            B.put(x, TOP, z, m)
            if gx == 0 and gz == 0:
                B.put(x, TOP - 1, z, "chiseled_quartz_block")


def build_dome():
    cx, cz = DOME
    R = 11
    base = TOP + 1
    drum_top = base + 10
    # the drum: a ring wall with round windows between gold ribs
    for x in range(cx - R - 1, cx + R + 2):
        for z in range(cz - R - 1, cz + R + 2):
            d = math.hypot(x - cx, z - cz)
            a = math.degrees(math.atan2(z - cz, x - cx)) % 360
            if R - 0.5 < d <= R + 0.5:
                for y in range(base - 1, drum_top + 1):
                    rib = int((a + 11.25) // 22.5) % 2 == 0 and abs(((a + 11.25) % 22.5) - 11.25) < 3.2
                    window = not rib and (base + 1 <= y <= base + 3 or base + 6 <= y <= drum_top - 2)
                    if y in (base - 1, drum_top, base + 4):
                        m = "gold_block" if y != base - 1 else "smooth_quartz"
                    elif rib:
                        m = "quartz_pillar"
                    elif window:
                        m = "yellow_stained_glass" if y == drum_top - 2 else "glass"
                    else:
                        m = "quartz_bricks"
                    B.put(x, y, z, m, **({"axis": "y"} if m == "quartz_pillar" else {}))
            elif d <= R - 0.5:
                for y in range(base - 1, drum_top + 1):
                    B.air(x, y, z)
                if R - 1.5 < d <= R - 0.5:            # a gallery ledge round the drum, lanterns on it
                    B.put(x, base + 4, z, "smooth_quartz")
                    a = math.degrees(math.atan2(z - cz, x - cx)) % 360
                    if abs(((a + 22.5) % 45) - 22.5) < 4:
                        B.put(x, base + 5, z, "lantern", hanging=False, waterlogged=False)
    # the dome: a weathered copper shell with eight gold ribs and a ring of dormers
    top = 0
    for x in range(cx - R - 1, cx + R + 2):
        for z in range(cz - R - 1, cz + R + 2):
            d = math.hypot(x - cx, z - cz)
            if d > R + 0.5:
                continue
            h = math.sqrt(max(0.0, (R + 0.5) ** 2 - d * d))
            inner = math.sqrt(max(0.0, (R - 0.6) ** 2 - d * d)) if d < R - 0.6 else 0
            a = math.degrees(math.atan2(z - cz, x - cx)) % 360
            rib = abs(((a + 22.5) % 45) - 22.5) < (3.5 / max(d, 1)) * 57.3 / 4
            for y in range(int(inner), int(round(h)) + 1):
                m = "gold_block" if rib else ("waxed_oxidized_copper" if (y + int(a // 15)) % 3 else "waxed_oxidized_cut_copper")
                if y == int(inner) and d < R - 0.6:  # the dome's inside: gold coffers lit from within
                    m = "ochre_froglight" if rib and y % 3 == 1 else "gold_block" if rib else "smooth_quartz" if y % 2 else "quartz_bricks"
                B.put(x, drum_top + 1 + y, z, m)
                top = max(top, drum_top + 1 + y)
            for y in range(0, int(inner)):
                B.air(x, drum_top + 1 + y, z)
    # the lantern on top: a gold and glass cupola over a beacon, whose beam shows for miles
    ly = top + 1
    for x in range(cx - 2, cx + 3):
        for z in range(cz - 2, cz + 3):
            B.put(x, ly - 1, z, "gold_block")                     # the beacon's base, inside the dome's crown
    for x in range(cx - 1, cx + 2):
        for z in range(cz - 1, cz + 2):
            B.put(x, ly - 2, z, "gold_block")
    B.put(cx, ly, cz, "beacon")
    B.nbt[(cx, ly, cz)] = {"id": "minecraft:beacon"}
    for dx, dz in ((2, 2), (2, -2), (-2, 2), (-2, -2)):
        for y in range(ly, ly + 4):
            B.put(cx + dx, y, cz + dz, "quartz_pillar", axis="y")
    for x in range(cx - 2, cx + 3):
        for z in range(cz - 2, cz + 3):
            if abs(x - cx) == 2 or abs(z - cz) == 2:
                if not (abs(x - cx) == 2 and abs(z - cz) == 2):
                    for y in range(ly, ly + 3):
                        B.put(x, y, z, "glass")
                B.put(x, ly + 4, z, "gold_block")
            else:
                if (x, z) != (cx, cz):
                    B.air(x, ly, z)
                    B.put(x, ly + 4, z, "gold_block")
    for y in range(ly + 1, ly + 4):
        B.air(cx, y, cz)
    B.put(cx, ly + 4, cz, "yellow_stained_glass")
    B.put(cx, ly + 5, cz, "yellow_stained_glass")
    # the chandelier: a chain from the crown, two rings of lanterns over the mosaic
    chain_top = drum_top + int(math.sqrt((R - 0.6) ** 2))
    for y in range(TOP - 6, chain_top + 1):
        B.put(cx, y, cz, "chain", axis="y")
    hub = TOP - 7
    B.put(cx, hub, cz, "gold_block")
    for r, y, n in ((4, hub, 8), (2, hub + 3, 4)):
        for k in range(n):
            a = 2 * math.pi * k / n
            x, z = round(cx + r * math.cos(a)), round(cz + r * math.sin(a))
            B.put(x, y, z, "gold_block")
            B.put(x, y - 1, z, "lantern", hanging=True, waterlogged=False)
            # spokes of chain-like end rods back to the hub
            steps = max(abs(x - cx), abs(z - cz))
            for s in range(1, steps):
                px = round(cx + (x - cx) * s / steps)
                pz = round(cz + (z - cz) * s / steps)
                if not B.solid(px, y, pz):
                    B.put(px, y, pz, "end_rod", facing="east" if abs(x - cx) >= abs(z - cz) else "south")
        if y != hub:
            for dy in range(1, 3):
                pass
    for y in (hub + 1, hub + 2, hub + 3):
        B.put(cx, y, cz, "chain", axis="y")
    B.put(cx, hub - 1, cz, "lantern", hanging=True, waterlogged=False)


def build_portico():
    fz0, fz1 = Z1 + 1, Z1 + 5               # portico floor from the front wall to the column line's front
    for x in range(X0 - 1, X1 + 2):
        for z in range(fz0, fz1 + 1):
            B.put(x, HALL_Y - 1, z, "polished_diorite" if (x + z) % 2 else "smooth_quartz")
            for y in range(HALL_Y, TOP - 1):
                B.air(x, y, z)
    for x in COLS:
        column(x, Z1 + 3, HALL_Y, TOP - 2)
    # entablature: architrave, a frieze with the name in gold, a cornice
    B.fill(X0 - 1, TOP, Z1, X1 + 1, TOP + 6, fz1 - 1, "smooth_quartz")
    for x in range(X0 - 1, X1 + 2):
        for z in range(fz0, fz1 + 1):
            B.put(x, TOP - 1, z, "smooth_quartz")                       # coffered portico ceiling
        for y in range(TOP - 1, TOP + 6):
            m = "smooth_quartz" if y not in (TOP - 1, TOP + 5) else "chiseled_quartz_block"
            B.put(x, y, fz1, m)
        B.put(x, TOP + 6, fz1 + 1, "quartz_stairs", facing="north", half="top", shape="straight", waterlogged=False)
        B.put(x, TOP - 1, fz1 + 1, "quartz_stairs", facing="north", half="top", shape="straight", waterlogged=False)
        if x % 2 == 0:
            B.put(x, TOP + 5, fz1 + 1, "gold_block" if x % 4 == 0 else "smooth_quartz")   # dentils
    for x in range(X0 - 1, X1 + 2, 6):
        for z in range(fz0, fz1):
            B.put(x, TOP - 2, z, "lantern", hanging=True, waterlogged=False)
    name = "SKY BANK"
    letters(name, -(text_width(name) // 2), TOP + 4, fz1 + 1, "gold_block")
    # the pediment: a low triangle with copper roof slopes, a gold coin and wings in the tympanum
    py = TOP + 7
    half = X1 + 2
    for x in range(-half, half + 1):
        h = (half - abs(x)) // 2
        for y in range(py, py + h + 1):
            for z in range(Z1, fz1 + 1):
                if y == py + h:
                    B.put(x, y, z, "waxed_oxidized_cut_copper_stairs", facing="east" if x < 0 else "west",
                          half="bottom", shape="straight", waterlogged=False) if x != 0 else B.put(x, y, z, "waxed_oxidized_cut_copper")
                else:
                    B.put(x, y, z, "smooth_sandstone" if z == fz1 else "quartz_bricks")
        if x != 0:
            B.put(x, py + h, fz1 + 1, "quartz_stairs", facing="east" if x < 0 else "west", half="bottom",
                  shape="straight", waterlogged=False)
    B.put(0, py + half // 2 + 1, fz1, "gold_block")
    B.put(0, py + half // 2 + 2, fz1, "lightning_rod", facing="up", powered=False, waterlogged=False)
    # the coin and wings, in relief one block proud of the tympanum
    cy = py + 4
    for x in range(-3, 4):
        for y in range(cy - 3, cy + 4):
            d = math.hypot(x, y - cy)
            if d <= 3.2:
                m = "raw_gold_block" if d > 2.3 else "gold_block"
                if x == 0 and y == cy:
                    m = "emerald_block"
                elif abs(x) + abs(y - cy) == 1:
                    m = "diamond_block"
                B.put(x, y, fz1 + 1, m)
    for sx in (-1, 1):
        for i in range(1, 12):
            x = sx * (3 + i)
            y0 = cy + 1 - i // 3
            for k in range(0, max(1, 4 - i // 3)):
                if py + (half - abs(x)) // 2 - 1 >= y0 - k >= py + 1:
                    B.put(x, y0 - k, fz1 + 1, "white_concrete" if k == 0 else "calcite" if k == 1 else "quartz_bricks")
    # the doors: a tall arch with open bronze-dark gates and a fanlight of bars
    B.clear(-2, HALL_Y, Z1, 2, HALL_Y + 7, Z1)
    for x in range(-3, 4):
        for y in range(HALL_Y, HALL_Y + 10):
            if abs(x) == 3 and y < HALL_Y + 8:
                B.put(x, y, Z1, "polished_blackstone_bricks")
            elif y == HALL_Y + 8 and abs(x) <= 3:
                B.put(x, y, Z1, "gold_block" if x == 0 else "chiseled_polished_blackstone")
            elif y == HALL_Y + 9 and abs(x) <= 2:
                B.put(x, y, Z1, "polished_blackstone_bricks")
    for x in (-2, 2):
        for y in range(HALL_Y, HALL_Y + 7):
            B.put(x, y, Z1 + 1, "iron_bars", north=False, south=False, east=x < 0, west=x > 0, waterlogged=False)
    for x in range(-2, 3):
        B.put(x, HALL_Y + 7, Z1, "iron_bars", east=x < 2, west=x > -2, north=False, south=False, waterlogged=False)
    B.sign(4, HALL_Y + 4, Z1 + 1, "south", ["", "THE SKY BANK", "Tellers inside", ""])
    B.sign(-4, HALL_Y + 4, Z1 + 1, "south", ["", "Vault tours", "down the stairs", "at the back"])


def build_towers():
    """Two clock towers at the back corners, with belfries and copper spires."""
    for sx in (-1, 1):
        x0 = X1 + 1 if sx > 0 else X0 - 7
        x1 = x0 + 6
        z0, z1 = Z0 - 1, Z0 + 5
        cx, cz = (x0 + x1) // 2, (z0 + z1) // 2
        top = TOP + 18
        for y in range(-1, top + 1):
            for x in range(x0, x1 + 1):
                for z in range(z0, z1 + 1):
                    edge = x in (x0, x1) or z in (z0, z1)
                    corner = x in (x0, x1) and z in (z0, z1)
                    if y < HALL_Y:
                        B.put(x, y, z, "stone_bricks")
                    elif not edge:
                        B.air(x, y, z)
                    elif corner:
                        B.put(x, y, z, "chiseled_quartz_block" if y % 4 == 0 else "quartz_pillar",
                              **({"axis": "y"} if y % 4 else {}))
                    elif y in (TOP, TOP + 1):
                        B.put(x, y, z, "gold_block" if y == TOP + 1 else "smooth_quartz")
                    else:
                        B.put(x, y, z, wall_mat(x, y, z) if y < TOP else "quartz_bricks")
        # the inner room joins the hall through a doorway; a ladder climbs to the belfry
        door_x = x0 if sx > 0 else x1
        for y in range(HALL_Y, HALL_Y + 4):
            for z in (cz - 1, cz, cz + 1):
                B.air(door_x, y, z)
                B.air(X1 if sx > 0 else X0, y, z)
        for y in range(HALL_Y, TOP + 12):
            B.put(cx, y, z0 + 1, "ladder", facing="south", waterlogged=False)
        for y in range(TOP + 2, TOP + 12, 5):
            for x in range(x0 + 1, x1):
                for z in range(z0 + 1, z1):
                    if (x, z) != (cx, z0 + 1):
                        B.put(x, y, z, "dark_oak_planks")
        # clock faces on the south and outer sides
        cyc = TOP + 6
        for face in ("south", "east" if sx > 0 else "west"):
            for i in range(-2, 3):
                for j in range(-2, 3):
                    d = math.hypot(i, j)
                    if d > 2.6:
                        continue
                    m = "gold_block" if d > 1.9 else "white_concrete"
                    if (i, j) == (0, 0):
                        m = "black_concrete"
                    if (i == 0 and j in (1,)) or (i == 1 and j == 0):
                        m = "black_concrete"
                    if face == "south":
                        B.put(cx + i, cyc + j, z1 + 1, m)
                    else:
                        B.put(x1 + 1 if sx > 0 else x0 - 1, cyc + j, cz + i, m)
        # the belfry: open arches, a bell under the spire
        by = TOP + 12
        for y in range(by, by + 4):
            for x in range(x0, x1 + 1):
                for z in range(z0, z1 + 1):
                    edge = x in (x0, x1) or z in (z0, z1)
                    corner = x in (x0, x1) and z in (z0, z1)
                    if edge and not corner:
                        if y == by + 3 or (x in (x0, x1) and z in (z0 + 1, z1 - 1)) or (z in (z0, z1) and x in (x0 + 1, x1 - 1)):
                            B.put(x, y, z, "smooth_quartz")
                        else:
                            B.air(x, y, z)
                    elif not edge:
                        B.air(x, y, z)
        B.put(cx, by - 1 + 0, cz, "dark_oak_planks")
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                B.put(x, by + 4, z, "smooth_quartz")
        B.put(cx, by + 3, cz, "bell", attachment="ceiling", facing="south", powered=False)
        # the spire: a steep copper pyramid with gold bands and a finial
        sy = by + 5
        for k in range(0, 12):
            r = 3 - k // 3
            if r < 0:
                break
            for x in range(cx - r, cx + r + 1):
                for z in range(cz - r, cz + r + 1):
                    if abs(x - cx) == r or abs(z - cz) == r or k % 3 == 2:
                        B.put(x, sy + k, z, "gold_block" if k % 3 == 2 and (abs(x - cx) == r or abs(z - cz) == r)
                              else "waxed_oxidized_cut_copper")
        B.put(cx, sy + 12, cz, "gold_block")
        B.put(cx, sy + 13, cz, "lightning_rod", facing="up", powered=False, waterlogged=False)
        for x, z in ((x0 - 1, z1 + 1), (x1 + 1, z1 + 1)):
            pass


def build_interior():
    y = HALL_Y
    # interior colonnades carrying the balconies
    for sx in (-1, 1):
        cxo = 13 * sx
        for z in range(Z1 - 4, Z0 + 2, -5):
            for yy in range(y, y + 6):
                B.put(cxo, yy, z, "quartz_pillar", axis="y")
            B.put(cxo, y, z, "polished_diorite")
            B.put(cxo, y + 6, z, "chiseled_quartz_block")
        # the balcony floor and its rail
        for x in range(min(cxo, 17 * sx), max(cxo, 17 * sx) + 1):
            for z in range(Z0 + 1, Z1):
                B.put(x, y + 6, z, "dark_oak_planks" if abs(x) > 13 else "smooth_quartz")
        for z in range(Z0 + 1, Z1):
            if (Z1 - 4 - z) % 5:
                B.put(cxo, y + 7, z, "diorite_wall", up=False, north="low", south="low", east="none", west="none")
            else:
                B.put(cxo, y + 7, z, "gold_block")
            if z % 3 == 0:
                B.put(cxo + sx, y + 5, z, "lantern", hanging=True, waterlogged=False)
        # balcony stairs along the front wall, rising toward the outer wall
        for k in range(6):
            x = (7 + k) * sx
            for z in (Z1 - 1, Z1 - 2):
                B.put(x, y + k, z, "dark_oak_stairs", facing="east" if sx > 0 else "west", half="bottom",
                      shape="straight", waterlogged=False)
                for yy in range(y, y + k):
                    B.put(x, yy, z, "dark_oak_planks")
                for yy in range(y + k + 1, y + k + 4):
                    B.air(x, yy, z)
        for z in (Z1 - 1, Z1 - 2):
            for x in range(13 * sx, 13 * sx + sx, sx):
                for yy in range(y + 7, y + 10):
                    B.air(x, yy, z)
        # the balcony offices: desks, shelves, ledgers on lecterns
        for z in range(Z0 + 2, Z1 - 3):
            B.put(17 * sx, y + 7, z, "bookshelf" if z % 4 else "chiseled_bookshelf", **({} if z % 4 else
                  {"facing": "west" if sx > 0 else "east", "slot_0_occupied": True, "slot_1_occupied": True,
                   "slot_2_occupied": False, "slot_3_occupied": True, "slot_4_occupied": False, "slot_5_occupied": True}))
            B.put(17 * sx, y + 8, z, "bookshelf")
        for z in range(Z0 + 4, Z1 - 4, 6):
            B.put(15 * sx, y + 7, z, "dark_oak_slab", type="top", waterlogged=False)
            B.put(15 * sx, y + 7, z + 1, "dark_oak_slab", type="top", waterlogged=False)
            B.put(15 * sx, y + 8, z, "lantern", hanging=False, waterlogged=False)
            B.put(15 * sx, y + 7, z + 1, "dark_oak_planks")
            B.put(15 * sx, y + 8, z + 1, "lectern", facing="west" if sx < 0 else "east", has_book=False, powered=False)
            B.nbt[(15 * sx, y + 8, z + 1)] = {"id": "minecraft:lectern"}
            B.put(14 * sx, y + 7, z, "dark_oak_stairs", facing="east" if sx > 0 else "west", half="bottom",
                  shape="straight", waterlogged=False)
        # banners between the windows below the balcony
        for z in range(Z0 + 6, Z1 - 1, 6):
            B.banner(17 * sx, y + 4, z, "west" if sx > 0 else "east", "yellow")
        # waiting benches facing in, between the columns
        for z in range(Z1 - 6, Z0 + 12, -5):
            for zz in (z, z - 1, z - 2):
                B.put(11 * sx, y, zz, "dark_oak_stairs", facing="east" if sx > 0 else "west", half="bottom",
                      shape="straight", waterlogged=False)
        # planters with flowering azalea at the corners of the rotunda
        for zz in (DOME[1] - 10, DOME[1] + 10):
            B.put(9 * sx, y, zz, "smooth_quartz")
            B.put(9 * sx, y + 1, zz, "potted_flowering_azalea_bush")

    # the teller counter: blackstone and gold, a bronze-dark screen of bars with five open windows
    cz = Z0 + 8                       # -18
    for x in range(-13, 14):
        B.put(x, y, cz, "polished_blackstone_bricks")
        B.put(x, y + 1, cz, "smooth_quartz_slab", type="bottom", waterlogged=False)
        teller = any(abs(x - t) <= 0 for t in BANKERS)
        for yy in range(y + 2, y + 5):
            if teller and yy < y + 4:
                B.air(x, yy, cz)
            else:
                B.put(x, yy, cz, "iron_bars", east=True, west=True, north=False, south=False, waterlogged=False)
        B.put(x, y + 5, cz, "dark_oak_planks" if not teller else "gold_block")
        B.put(x, y + 6, cz, "dark_oak_slab", type="bottom", waterlogged=False)
    for t in BANKERS:
        B.sign(t, y + 5, cz + 1, "south", ["", "TELLER", "Deposits and", "withdrawals"], color="yellow")
        B.put(t, y + 7, cz, "lantern", hanging=False, waterlogged=False)
        B.put(t, y + 6, cz, "dark_oak_planks")
    for sx in (-14, 14):
        for yy in range(y, y + 7):
            B.put(sx, yy, cz, "polished_blackstone_bricks")
        B.put(sx, y + 7, cz, "gold_block")
    # behind the counter: the bankers' floor, desks, a wall of strongboxes and the bank's ledgers
    for x in range(-12, 13):
        for z in range(Z0 + 1, cz):
            B.put(x, y - 1, z, "dark_oak_planks")
    for t in BANKERS:
        B.put(t, y, Z0 + 4, "dark_oak_slab", type="top", waterlogged=False)
        B.put(t + 1, y, Z0 + 4, "dark_oak_slab", type="top", waterlogged=False)
        B.put(t, y + 1, Z0 + 4, "lantern", hanging=False, waterlogged=False)
        B.put(t + 1, y, Z0 + 4, "dark_oak_planks")
        B.put(t + 1, y + 1, Z0 + 4, "lectern", facing="south", has_book=False, powered=False)
        B.nbt[(t + 1, y + 1, Z0 + 4)] = {"id": "minecraft:lectern"}
    for x in range(-12, 13):
        for yy in range(y, y + 5):
            if abs(x) <= 4:                   # the strongboxes: iron doors in a blackstone frame
                B.put(x, yy, Z0 + 1, "polished_blackstone_bricks")
                if abs(x) <= 3 and yy < y + 4 and (x, yy) != (0, y + 2) and (x, yy) != (0, y + 3):
                    B.put(x, yy, Z0 + 2, "iron_trapdoor", facing="south", half="bottom", open=True, powered=False,
                          waterlogged=False)
            else:
                B.put(x, yy, Z0 + 1, "bookshelf" if yy < y + 4 else "chiseled_bookshelf",
                      **({} if yy < y + 4 else {"facing": "south", "slot_0_occupied": True, "slot_1_occupied": False,
                         "slot_2_occupied": True, "slot_3_occupied": True, "slot_4_occupied": True, "slot_5_occupied": False}))
        B.put(x, y + 5, Z0 + 1, "gold_block" if abs(x) <= 4 else "dark_oak_slab", **({} if abs(x) <= 4 else {"type": "bottom", "waterlogged": False}))
    B.put(0, y + 2, Z0 + 2, "gold_block")
    B.sign(0, y + 3, Z0 + 2, "south", ["", "STRONGBOXES", "staff only", ""])
    # the vault stairs: two flights down along the side walls, behind gold-capped rails
    for sx in (-1, 1):
        for k in range(0, 19):
            z = Z0 + 10 + k                   # -16 .. 2
            for x in range(15 * sx, 18 * sx, sx):
                B.put(x, y - 1 - k, z, "polished_deepslate_stairs", facing="north", half="bottom",
                      shape="straight", waterlogged=False)
                for yy in range(y - k, min(y, y - k + 4)):
                    B.air(x, yy, z)
                B.put(x, y - 2 - k, z, "polished_deepslate")
            for yy in range(y - k - 1, y):    # the stairwell's walls, lit by froglights set in them
                B.put(14 * sx, yy, z, "polished_deepslate" if k % 4 else "deepslate_tiles")
                B.put(18 * sx, yy, z, "polished_deepslate" if k % 4 else "deepslate_tiles")
            if k % 4 == 2:
                B.put(18 * sx, y - k + 1, z, "ochre_froglight")
        for z in range(Z0 + 10, Z0 + 15):     # the rail round the opening in the hall floor
            B.put(14 * sx, y, z, "diorite_wall", up=False, north="low", south="low", east="none", west="none")
        B.put(14 * sx, y, Z0 + 15, "gold_block")
        B.put(14 * sx, y + 1, Z0 + 15, "lantern", hanging=False, waterlogged=False)


def build_vault():
    y = VAULT_Y
    # corridors from the stair feet to the antechamber
    for sx in (-1, 1):
        for x in range(7 * sx, 18 * sx, sx):
            for z in range(3, 6):
                B.put(x, y - 1, z, "polished_deepslate" if (x + z) % 2 else "deepslate_tiles")
                for yy in range(y, y + 4):
                    B.air(x, yy, z)
                B.put(x, y + 4, z, "deepslate_tiles")
            if abs(x) < 15:                   # the stairs come down at x 15..17, so no wall there
                for yy in range(y, y + 4):
                    B.put(x, yy, 2, "polished_deepslate")
            for yy in range(y, y + 4):
                B.put(x, yy, 6, "polished_deepslate")
            if x % 3 == 0:
                B.put(x, y + 3, 4, "lantern", hanging=True, waterlogged=False)
        B.put(18 * sx, y, 4, "deepslate_tiles")
        # the laser grid: red glass set in the corridor walls
        for x in (10 * sx, 11 * sx):
            for yy in range(y, y + 3):
                B.put(x, yy, 2, "red_stained_glass")
                B.put(x, yy, 6, "red_stained_glass")
        for yy in range(y, y + 4):            # an open iron gate where each corridor meets the antechamber
            B.put(8 * sx, yy, 2, "iron_bars", north=False, south=True, east=False, west=False, waterlogged=False)
            B.put(8 * sx, yy, 6, "iron_bars", north=True, south=False, east=False, west=False, waterlogged=False)
    # the antechamber
    for x in range(-7, 8):
        for z in range(3, 12):
            B.put(x, y - 1, z, "polished_blackstone" if (x + z) % 2 else "polished_deepslate")
            for yy in range(y, y + 7):
                B.air(x, yy, z)
            B.put(x, y + 7, z, "ochre_froglight" if x % 4 == 0 and z in (5, 9) else "deepslate_tiles")
    for x in range(-8, 9):
        for yy in range(y - 1, y + 8):
            B.put(x, yy, 12, "polished_deepslate" if yy % 3 else "deepslate_tiles")
    for z in range(3, 12):
        for yy in range(y - 1, y + 8):
            for x in (-8, 8):
                if not (3 <= z <= 5 and y <= yy < y + 4):
                    B.put(x, yy, z, "polished_deepslate" if yy % 3 else "deepslate_tiles")
    for x in (-6, 6):
        B.put(x, y + 6, 11, "lantern", hanging=True, waterlogged=False)
        B.put(x, y + 6, 7, "lantern", hanging=True, waterlogged=False)
    for z in (4, 8, 11):                      # gold pilasters down the antechamber walls
        for x in (-8, 8):
            if not (3 <= z <= 5):
                for yy in range(y, y + 7):
                    B.put(x, yy, z, "gold_block" if yy in (y, y + 6) else "polished_blackstone_bricks")
    B.sign(0, y + 2, 11, "north", ["", "THE VAULT", "Look, don't touch", ""])
    # the vault wall, two blocks of iron and blackstone, with a round doorway
    dcx, dcy, R = 0, y + 4, 4
    for x in range(-12, 13):
        for yy in range(y - 1, y + 10):
            for z in (1, 2):
                d = math.hypot(x - dcx, yy - dcy)
                if d <= R - 0.3 and yy >= y:
                    B.air(x, yy, z)
                elif d <= R + 0.8:
                    B.put(x, yy, z, "gold_block" if z == 2 else "iron_block")
                elif yy in (y - 1, y + 9) or abs(x) in (7, 11):
                    B.put(x, yy, z, "iron_block" if abs(x) not in (7, 11) or yy in (y - 1, y + 9) else "chiseled_polished_blackstone")
                else:
                    B.put(x, yy, z, "polished_blackstone_bricks")
    for x in range(-3, 4):
        B.put(x, y - 1, 1, "iron_block")
        B.put(x, y - 1, 2, "iron_block")
    # the vault itself
    vx0, vx1, vz0, vz1 = -12, 12, -18, 0
    for x in range(vx0, vx1 + 1):
        for z in range(vz0, vz1 + 1):
            B.put(x, y - 1, z, "gold_block" if (x % 6 == 0 and z % 6 == 0) else
                  "polished_blackstone_bricks" if (x + z) % 2 else "polished_blackstone")
            for yy in range(y, y + 10):
                B.air(x, yy, z)
            gx, gz = x % 3, z % 3
            B.put(x, y + 10, z, "ochre_froglight" if gx == 0 and gz == 0 else
                  "gold_block" if gx == 0 or gz == 0 else "polished_blackstone")
    # walls of deposit boxes: iron trapdoor doors on a blackstone grid
    for yy in range(y - 1, y + 11):
        for z in range(vz0 - 1, vz1 + 1):
            for x, f in ((vx0 - 1, "east"), (vx1 + 1, "west")):
                B.put(x, yy, z, "polished_blackstone")
                inner = x + (1 if f == "east" else -1)
                if y <= yy <= y + 7 and z >= vz0:
                    if (z + yy) % 3:
                        B.put(inner, yy, z, "iron_trapdoor", facing=f, half="bottom", open=True, powered=False,
                              waterlogged=False)
                    else:
                        B.put(inner, yy, z, "polished_blackstone_bricks")
        for x in range(vx0 - 1, vx1 + 2):
            B.put(x, yy, vz0 - 1, "polished_blackstone")
            if y <= yy <= y + 7 and vx0 <= x <= vx1:
                if (x + yy) % 3:
                    B.put(x, yy, vz0, "iron_trapdoor", facing="south", half="bottom", open=True, powered=False,
                          waterlogged=False)
                else:
                    B.put(x, yy, vz0, "polished_blackstone_bricks")
    for x in range(vx0, vx1 + 1):
        B.put(x, y + 8, vz0, "gold_block")
    for z in range(vz0, vz1 + 1):
        B.put(vx0, y + 8, z, "gold_block")
        B.put(vx1, y + 8, z, "gold_block")
    # the great round door, swung open into the vault on its hinge at x +5
    hx, dz0 = 5, -4
    for z in range(dz0 - 5, dz0 + 6):
        for yy in range(y, y + 9):
            d = math.hypot(z - dz0, yy - dcy)
            if d > R + 0.4:
                continue
            for x in (hx, hx + 1):
                if d > R - 0.5:
                    m = "polished_blackstone_bricks"
                elif d < 1.2:
                    m = "gold_block"
                elif z == dz0 or yy == dcy:
                    m = "chiseled_polished_blackstone"
                else:
                    m = "iron_block"
                B.put(x, yy, z, m)
    for z in range(dz0 - 4, dz0 + 5):       # bolt heads round the door's face
        for yy in range(y + 1, y + 8):
            d = math.hypot(z - dz0, yy - dcy)
            if 3.0 <= d <= 3.6 and (z + yy) % 2 == 0:
                B.put(hx - 1, yy, z, "polished_blackstone_button", face="wall", facing="west", powered=False)
    B.put(hx - 1, dcy, dz0, "lever", face="wall", facing="west", powered=True)
    # the glass floor over the shaft that drops through the island to the open sky
    sz = -11
    for x in range(-2, 3):
        for z in range(sz - 2, sz + 3):
            ring = abs(x) == 2 or abs(z - sz) == 2
            B.put(x, y - 1, z, "gold_block" if ring else "glass")
            bottom = lawn_top(x, z) - depth_at(x, z)
            for yy in range(y - 2, bottom - 9, -1):
                if ring and yy >= bottom:
                    B.put(x, yy, z, "amethyst_block" if yy % 5 else "sea_lantern")
                elif not ring:
                    B.air(x, yy, z)
                else:
                    B.layer, was = "island", B.layer
                    B.air(x, yy, z)
                    B.layer = was
    # piles of gold either side of the shaft, jewels set in them, candles round the floor
    for sx in (-1, 1):
        cx, cz = 7 * sx, sz
        for k, r in enumerate((3, 2, 1, 0)):
            for x in range(cx - r, cx + r + 1):
                for z in range(cz - r, cz + r + 1):
                    m = "gold_block" if noise(x, z, k) > 0.25 else "raw_gold_block"
                    if k == 1 and noise(x, z, 60) > 0.85:
                        m = "emerald_block"
                    if k == 2 and (x + z) % 2 == 0:
                        m = "diamond_block"
                    B.put(x, y + k, z, m)
        B.put(cx, y + 4, cz, "gold_block")
        for x in range(cx - 4, cx + 5):
            for z in range(cz - 4, cz + 5):
                if (abs(x - cx) == 4 or abs(z - cz) == 4) and noise(x, z, 61) > 0.55 and not B.solid(x, y, z):
                    B.put(x, y, z, "light_weighted_pressure_plate", power=0)
        for (dx, dz) in ((-4, -4), (4, -4), (-4, 4), (4, 4)):
            B.put(cx + dx, y, cz + dz, "candle", candles=3, lit=True, waterlogged=False)
    # lanterns on chains down the aisle, froglights in the floor round the glass
    for z in (-16, -6, -2):
        for yy in (y + 8, y + 9):
            B.put(0, yy, z, "chain", axis="y")
        B.put(0, y + 7, z, "lantern", hanging=True, waterlogged=False)
    for x in range(-2, 3):
        for z in range(sz - 2, sz + 3):
            if (abs(x) == 2) != (abs(z - sz) == 2) and (x + z) % 2 == 0:
                B.put(x, y - 1, z, "ochre_froglight")
    for sx in (-1, 1):
        B.put(7 * sx, y + 5, sz, "lantern", hanging=False, waterlogged=False)
    # gold stacks on quartz shelves at the back
    for x in range(-9, 10, 3):
        B.put(x, y, vz0 + 2, "gold_block")
        B.put(x, y + 1, vz0 + 2, "smooth_quartz_slab", type="bottom", waterlogged=False)


# =====================================================================================================
def main():
    build_island()
    build_islets()
    build_grounds()
    build_bank()
    B.layer = "island"
    B.settle_lanterns()
    out = DATA / "structure" / "bank"
    # the island goes in four slices (west, deep core, middle, east) so a live server places it over several ticks
    slices = {"island_west": lambda p: p[0] < -24, "island_core": lambda p: -24 <= p[0] <= 24 and p[1] < -20,
              "island_middle": lambda p: -24 <= p[0] <= 24 and p[1] >= -20, "island_east": lambda p: p[0] > 24}
    placed = {}
    for name, keep in slices.items():
        placed[name] = B.save("island", out / f"{name}.nbt", keep_air=False, keep=keep)
    old = out / "island.nbt"
    if old.exists():
        old.unlink()
    lo_b, size_b, n_b = B.save("bank", out / "bank.nbt", keep_air=True)
    px, pz = PLAZA
    spots = {
        "arrival": [px, 0, pz - 4],
        "return_pad": [px, 0, pz],
        "box_min": [-RX - 30, -90, -RZ - 30],
        "box_max": [RX + 30, 70, RZ + 30],
    }
    for i, x in enumerate(BANKERS):
        spots[f"banker_{i}"] = [x, HALL_Y, Z0 + 7]
    layout = {
        "version": LAYOUT_VERSION,
        "builds": {**{name: {"template": f"arcaneguilds:bank/{name}", "origin": list(v[0])} for name, v in placed.items()},
                   "bank": {"template": "arcaneguilds:bank/bank", "origin": list(lo_b), "spots": spots}},
    }
    (DATA / "bank").mkdir(parents=True, exist_ok=True)
    (DATA / "bank" / "layout.json").write_text(json.dumps(layout, indent=2) + "\n")
    for name, (lo, size, n) in placed.items():
        print(f"{name}: {n} blocks, size {size}, origin {lo}")
    print(f"bank:   {n_b} blocks, size {size_b}, origin {lo_b}")


if __name__ == "__main__":
    main()
