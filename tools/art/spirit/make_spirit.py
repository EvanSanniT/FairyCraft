#!/usr/bin/env python3
"""Generate the Celestial Spirit World builds (plan step S1.2). Original builds, made by code.

  data/arcaneguilds/structure/spirit/gate_plaza.nbt   the arrival island and the Celestial Gate (49 x 52 x 49)
  data/arcaneguilds/structure/spirit/kings_hall.nbt   the Hall of the King on its island, with its bridge
  data/arcaneguilds/spirit/layout.json                where each template goes and its named spots

The plaza is centred on the world origin with its walking level at y 101 (SpiritWorld.ARRIVAL). The hall stands
to the north; its bridge meets the plaza's north rim. Templates hold no air, so they float in the void.

Run from the repository root:
    python3 tools/art/spirit/make_spirit.py
Then preview:
    python3 tools/art/spirit/build_preview.py spirit/gate_plaza spirit/kings_hall
"""
import gzip
import json
import math
import struct
from pathlib import Path

DATA = Path("common/src/main/resources/data/arcaneguilds")
DATA_VERSION = 3955                # Minecraft 1.21.1
WALK_Y = 101                       # world y players stand at on both islands


# ---- minimal NBT writer (big-endian, gzip) ----
def _name(n):
    b = n.encode()
    return struct.pack(">H", len(b)) + b


def _payload(v):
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
    """Deterministic 0..1 value noise from a hash (no randomness between runs)."""
    h = (x * 73856093) ^ (z * 19349663) ^ (seed * 83492791)
    h = (h ^ (h >> 13)) * 1274126177
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


class Build:
    def __init__(self, sx, sy, sz):
        self.size = (sx, sy, sz)
        self.grid = {}

    def put(self, x, y, z, name, **props):
        if 0 <= x < self.size[0] and 0 <= y < self.size[1] and 0 <= z < self.size[2]:
            self.grid[(x, y, z)] = ("minecraft:" + name, tuple(sorted((k, str(v).lower()) for k, v in props.items())))

    def get(self, x, y, z):
        g = self.grid.get((x, y, z))
        return g[0][10:] if g else None

    def clear(self, x, y, z):
        self.grid.pop((x, y, z), None)

    def settle_lanterns(self):
        """A lantern pops off as an item unless the face it rests on is full: a top slab can't hold a
        hanging one, a bottom slab can't hold a standing one. Swap such a slab for its full block."""
        full = {"smooth_quartz_slab": "smooth_quartz", "quartz_slab": "quartz_block",
                "smooth_stone_slab": "smooth_stone", "prismarine_brick_slab": "prismarine_bricks"}
        for (x, y, z), (name, props) in list(self.grid.items()):
            if name not in ("minecraft:lantern", "minecraft:soul_lantern"):
                continue
            hanging = ("hanging", "true") in props
            pos = (x, y + 1, z) if hanging else (x, y - 1, z)
            under = self.grid.get(pos)
            if under and under[0].endswith("_slab") and ("type", "top" if hanging else "bottom") in under[1]:
                short = under[0][10:]
                if short not in full:
                    raise SystemExit(f"lantern at {(x, y, z)} rests on {short}: add its full block")
                self.grid[pos] = ("minecraft:" + full[short], ())

    def save(self, path):
        self.settle_lanterns()
        palette, index, blocks = [], {}, []
        for (x, y, z), state in sorted(self.grid.items(), key=lambda i: (i[0][1], i[0][2], i[0][0])):
            if state not in index:
                index[state] = len(palette)
                entry = {"Name": state[0]}
                if state[1]:
                    entry["Properties"] = dict(state[1])
                palette.append(entry)
            blocks.append({"pos": [x, y, z], "state": index[state]})
        write_nbt(path, {"size": list(self.size), "palette": palette, "blocks": blocks, "entities": [],
                         "DataVersion": DATA_VERSION})
        return len(blocks)


def underside(b, cx, cz, F, inside, rmax, depth_scale, seed):
    """A floating island's rocky underside: quartz near the top, calcite, then amethyst toward the tip, with
    crystals hanging off the bottom. inside(x, z) -> distance factor 0 (edge) .. 1 (centre) or None."""
    for (x, z) in [(x, z) for x in range(b.size[0]) for z in range(b.size[2])]:
        f = inside(x, z)
        if f is None:
            continue
        d = int(round(1 + (f ** 1.35) * depth_scale * (0.75 + 0.5 * noise(x, z, seed))))
        for i in range(1, d + 1):
            t = i / max(d, 1)
            mat = "quartz_bricks" if i <= 2 else "calcite" if t < 0.55 else "smooth_basalt" if t < 0.8 else "amethyst_block"
            b.put(x, F - i, z, mat)
        if d > 6 and noise(x, z, seed + 1) > 0.82:
            b.put(x, F - d - 1, z, "amethyst_cluster", facing="down", waterlogged=False)
        elif d > 3 and noise(x, z, seed + 2) > 0.93:
            b.put(x, F - d - 1, z, "end_rod", facing="down")


# =====================================================================================================
# The Gate Plaza
# =====================================================================================================
def gate_plaza():
    R = 22
    S = 2 * R + 15           # 59: room for the orbiting rings
    c = S // 2               # 24
    F = 30                   # floor layer in the template
    b = Build(S, F + 23, S)

    def radius(x, z):
        return math.hypot(x - c, z - c)

    # Floor with inlays.
    for x in range(S):
        for z in range(S):
            r = radius(x, z)
            if r > R + .5:
                continue
            ang = (math.degrees(math.atan2(z - c, x - c)) + 360) % 360
            mat = "smooth_quartz"
            if r > R - .5:
                mat = "gold_block"
            elif R - 2.5 < r <= R - .5:
                mat = "quartz_bricks"
            elif 13.5 < r <= 14.5:
                mat = "chiseled_quartz_block"
            elif 4.5 < r < 13.5:
                # twelve rays, one per Zodiac sign
                if min((ang - k * 30) % 360 for k in range(12)) < 6 * 6 / max(r, 1) or \
                        min((k * 30 - ang) % 360 for k in range(12)) < 6 * 6 / max(r, 1):
                    mat = "lapis_block"
                if abs(r - 11) < .5 and any(abs(((ang - k * 30 + 180) % 360) - 180) < 3 for k in range(12)):
                    mat = "sea_lantern"
            elif r <= 4.5:
                # a twelve-point star at the centre
                spike = 2.4 + 2.0 * abs(math.cos(math.radians(ang * 6)))
                mat = "gold_block" if r <= spike and r > 1.5 else "chiseled_quartz_block" if r <= 1.5 else "lapis_block"
            b.put(x, F, z, mat)

    def inside(x, z):
        r = radius(x, z)
        return None if r > R + .5 else 1 - r / (R + .5)

    underside(b, c, c, F, inside, R, 26, 7)

    # Twelve pedestals on the rim, between the rays: quartz pillar, gold collar, lantern.
    for k in range(12):
        a = math.radians(k * 30 + 15)
        px, pz = c + round(19 * math.cos(a)), c + round(19 * math.sin(a))
        if pz < c - 15 and abs(px - c) < 5:
            continue  # keep the north way to the bridge clear
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                b.put(px + dx, F + 1, pz + dz, "smooth_quartz_slab", type="bottom", waterlogged=False)
        b.put(px, F + 1, pz, "chiseled_quartz_block")
        b.put(px, F + 2, pz, "quartz_pillar", axis="y")
        b.put(px, F + 3, pz, "quartz_pillar", axis="y")
        b.put(px, F + 4, pz, "gold_block")
        b.put(px, F + 5, pz, "lantern", hanging=False, waterlogged=False)

    # The Celestial Gate: an upright golden ring with a key's bow above it, facing north-south, on the north
    # side of the plaza so arrivals look through it toward the Hall.
    gz, gy, RR = c - 11, F + 9, 7.0
    for x in range(c - 12, c + 13):
        for y in range(F + 1, F + 23):
            dx, dy = x - c, y - gy
            r = math.hypot(dx, dy)
            if RR - .6 <= r <= RR + .6 and y > F:
                mat = "chiseled_quartz_block" if abs(dx) < .5 or abs(dy) < .5 else "gold_block"
                b.put(x, y, gz, mat)
            # inner glow rim
            if RR - 1.6 <= r < RR - .6 and y > F and (round(math.degrees(math.atan2(dy, dx))) % 30 == 0 or abs(dx) < .5):
                b.put(x, y, gz, "end_rod", facing="up")
    # bow of the key: a smaller ring on top
    by, BR = gy + RR + 3.5, 3.2
    for x in range(c - 5, c + 6):
        for y in range(F + 1, F + 23):
            r = math.hypot(x - c, y - by)
            if BR - .55 <= r <= BR + .55:
                b.put(x, y, gz, "gold_block")
    b.put(c, int(round(by)), gz, "sea_lantern")
    # feet of the gate: quartz pillars and stairs
    for sx in (-8, 8):
        for y in range(F + 1, F + 5):
            for dz in (-1, 0, 1):
                b.put(c + sx, y, gz + dz, "quartz_pillar", axis="y")
        b.put(c + sx, F + 5, gz, "gold_block")
    for dz in (-1, 1):
        for x in range(c - 6, c + 7):
            b.put(x, F + 1, gz + dz, "smooth_quartz_slab", type="bottom", waterlogged=False)

    # Benches round the centre (slabs on quartz), facing the star.
    for k in range(4):
        a = math.radians(45 + k * 90)
        bx, bz = c + round(8 * math.cos(a)), c + round(8 * math.sin(a))
        for t in (-1, 0, 1):
            px = bx + round(t * math.cos(a + math.pi / 2))
            pz = bz + round(t * math.sin(a + math.pi / 2))
            b.put(px, F + 1, pz, "quartz_slab", type="bottom", waterlogged=False)

    # Small floating shards in the corners, outside the disc.
    for (sx, sz, sy) in ((4, 4, F - 6), (S - 5, 5, F + 4), (5, S - 5, F + 8), (S - 5, S - 5, F - 3)):
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                if dx * dx + dz * dz <= 4:
                    b.put(sx + dx, sy, sz + dz, "calcite")
                    if dx * dx + dz * dz <= 1:
                        b.put(sx + dx, sy - 1, sz + dz, "amethyst_block")
        b.put(sx, sy - 2, sz, "amethyst_cluster", facing="down", waterlogged=False)
        b.put(sx, sy + 1, sz, "end_rod", facing="up")

    detail_plaza(b, c, F, R, gz, gy, RR)
    n = b.save(DATA / "structure/spirit/gate_plaza.nbt")
    origin = [-c, WALK_Y - 1 - F, -c]
    return n, {"template": "arcaneguilds:spirit/gate_plaza", "origin": origin,
               "spots": {"arrival": [0, WALK_Y, 0], "gate": [0, WALK_Y, gz - c], **shrine_spots(c)}}, b


def shrine_spots(c):
    """The twelve Zodiac shrines on the plaza rim (see detail_plaza): standing on one takes you to its isle."""
    out = {}
    for k in range(12):
        a = math.radians(k * 30 + 15)
        px, pz = c + round(19 * math.cos(a)), c + round(19 * math.sin(a))
        out[f"shrine_{k}"] = [px - c, WALK_Y + 1, pz - c]
    return out


# =====================================================================================================
# The Hall of the King
# =====================================================================================================
def kings_hall():
    W, L, BR = 49, 72, 42          # island width, island length, bridge length
    SX, SZ = W, L + BR
    F = 30
    H = 28                         # wall height above the floor
    b = Build(SX, F + 70, SZ)
    cx = W // 2                    # 24
    X0, X1, Z0, Z1 = 6, 42, 4, 64  # outer walls

    # Island: an ellipse round the hall.
    ia, ib, icz = W / 2 - .2, L / 2 - .2, L / 2 - .5

    def inside(x, z):
        if z >= L:
            return None
        e = ((x - cx) / ia) ** 2 + ((z - icz) / ib) ** 2
        return None if e > 1 else 1 - math.sqrt(e)

    for x in range(SX):
        for z in range(L):
            f = inside(x, z)
            if f is not None:
                edge = f < 0.06
                b.put(x, F, z, "gold_block" if edge else "smooth_quartz")
    underside(b, cx, icz, F, inside, max(ia, ib), 30, 11)

    # The bridge: 7 wide, gold rails, a lantern post every 6 blocks, a shallow arch under it.
    for z in range(L - 2, SZ):
        for x in range(cx - 3, cx + 4):
            edge = abs(x - cx) == 3
            b.put(x, F, z, "gold_block" if edge else "smooth_quartz")
            span = (z - (L - 2)) / (SZ - (L - 2))
            sag = int(round(3 * (1 - (2 * span - 1) ** 2)))
            for i in range(1, 2 + (3 - sag)):
                b.put(x, F - i, z, "quartz_bricks" if i == 1 else "calcite")
        for x in (cx - 3, cx + 3):
            b.put(x, F + 1, z, "smooth_quartz_slab", type="bottom", waterlogged=False)
            if (z - L) % 6 == 0:
                b.put(x, F + 1, z, "quartz_pillar", axis="y")
                b.put(x, F + 2, z, "quartz_pillar", axis="y")
                b.put(x, F + 3, z, "lantern", hanging=False, waterlogged=False)
        if (z - L) % 6 == 3:
            b.put(cx, F - 4, z, "end_rod", facing="down")

    # ---- the hall shell ----
    half = (X1 - X0) / 2
    mid = (X0 + X1) / 2

    def roof_at(x):
        dx = (x - mid) / (half + 1)
        return F + H + int(round(11 * math.sqrt(max(0, 1 - dx * dx))))

    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1):
            wall_x = x in (X0, X1)
            wall_z = z in (Z0, Z1)
            b.put(x, F, z, "smooth_quartz")
            if wall_x or wall_z:
                pil = (wall_x and (z - Z0) % 6 == 0) or (wall_z and (x - X0) % 6 == 0)
                for y in range(F + 1, F + H + 1):
                    if y == F + 1:
                        mat = "blue_terracotta"
                    elif y in (F + 2, F + H):
                        mat = "gold_block"
                    elif pil:
                        mat = "quartz_pillar"
                    else:
                        mat = "quartz_bricks"
                    b.put(x, y, z, mat, **({"axis": "y"} if mat == "quartz_pillar" else {}))
            # roof: a navy barrel vault with a gold ridge, starlight panes set in it
            ry = roof_at(x)
            ridge = abs(x - mid) < .6
            star = noise(x, z, 3) > 0.955 and not (wall_x or wall_z)
            b.put(x, ry, z, "gold_block" if ridge else "light_blue_stained_glass" if star else "blue_terracotta")
            # fill down to the wall top at the gable ends, and the roof's thickness along the sides
            if wall_z:
                for y in range(F + H + 1, ry):
                    b.put(x, y, z, "quartz_bricks")
            if x in (X0, X1):
                for y in range(F + H + 1, ry):
                    b.put(x, y, z, "blue_terracotta")
            # star lights in the vault
            if not (wall_x or wall_z) and noise(x, z, 5) > 0.965:
                b.put(x, ry - 1, z, "end_rod", facing="down")

    # Tall windows between the pilasters on the long walls.
    for x in (X0, X1):
        for z in range(Z0 + 1, Z1):
            k = (z - Z0) % 6
            if k in (2, 3, 4):
                for y in range(F + 7, F + 22):
                    arch_top = F + 21 if k == 3 else F + 20
                    if y <= arch_top:
                        b.put(x, y, z, "light_blue_stained_glass" if y % 5 else "purple_stained_glass")
                b.put(x, F + 6, z, "gold_block")

    # Rose window behind the throne (north wall), radius 10.
    ry0 = F + 18
    for x in range(X0 + 1, X1):
        for y in range(F + 6, F + H + 10):
            r = math.hypot(x - cx, y - ry0)
            if r <= 10.5:
                ang = (math.degrees(math.atan2(y - ry0, x - cx)) + 360) % 360
                if r > 9.5:
                    mat = "gold_block"
                elif r < 2:
                    mat = "sea_lantern"
                elif abs(((ang + 15) % 30) - 15) < 2.2 * 10 / max(r, 1) * 0.5:
                    mat = "gold_block"
                elif r < 5:
                    mat = "yellow_stained_glass"
                elif r < 8:
                    mat = "purple_stained_glass"
                else:
                    mat = "light_blue_stained_glass"
                b.put(x, y, Z0, mat)

    # The entrance: an arch 7 wide and 13 tall in the south wall, gold-framed.
    for x in range(cx - 4, cx + 5):
        for y in range(F + 1, F + 15):
            dx = x - cx
            top = F + 10 + int(round(4 * math.sqrt(max(0, 1 - (dx / 4.5) ** 2))))
            if abs(dx) <= 3 and y <= top - 1:
                b.clear(x, y, Z1)
            elif y <= top:
                b.put(x, y, Z1, "gold_block")
    # A star window over the door: a gold ring with a twelve-point star of glass.
    sy0 = F + 21
    for x in range(cx - 6, cx + 7):
        for y in range(sy0 - 6, sy0 + 7):
            r = math.hypot(x - cx, y - sy0)
            if r > 5.6:
                continue
            ang = math.degrees(math.atan2(y - sy0, x - cx))
            spike = 2.2 + 2.6 * abs(math.cos(math.radians(ang * 6)))
            mat = "gold_block" if r > 4.6 else "sea_lantern" if r < 1 else \
                "yellow_stained_glass" if r <= spike else "light_blue_stained_glass"
            b.put(x, y, Z1, mat)
    # pilaster pairs flanking the door, and a gold band at the gable
    for px in (cx - 6, cx + 6, cx - 12, cx + 12):
        for y in range(F + 1, F + H + 1):
            b.put(px, y, Z1 + 1, "quartz_pillar" if F + 2 < y < F + H else "gold_block", **({"axis": "y"} if F + 2 < y < F + H else {}))
    for x in range(X0 + 1, X1):
        if roof_at(x) - 2 > F + H:
            b.put(x, roof_at(x) - 1, Z1 + 1, "gold_block")
    # steps down from the doorway onto the island
    for x in range(cx - 4, cx + 5):
        b.put(x, F + 1, Z1 + 1, "smooth_quartz_slab", type="bottom", waterlogged=False)

    # Twin towers at the front corners with gold pyramid caps.
    for tx in (X0, X1):
        for x in range(tx - 3, tx + 4):
            for z in range(Z1 - 3, Z1 + 4):
                edge = x in (tx - 3, tx + 3) or z in (Z1 - 3, Z1 + 3)
                if not edge:
                    continue
                for y in range(F + 1, F + 40):
                    corner = x in (tx - 3, tx + 3) and z in (Z1 - 3, Z1 + 3)
                    mat = "quartz_pillar" if corner else "blue_terracotta" if y == F + 1 else \
                        "gold_block" if y in (F + 2, F + H, F + 39) else "quartz_bricks"
                    if not corner and (y - F) % 8 in (4, 5, 6) and (x == tx or z == Z1):
                        mat = "light_blue_stained_glass"
                    b.put(x, y, z, mat, **({"axis": "y"} if mat == "quartz_pillar" else {}))
        for step in range(5):
            y = F + 40 + step
            for x in range(tx - 3 + step, tx + 4 - step):
                for z in range(Z1 - 3 + step, Z1 + 4 - step):
                    b.put(x, y, z, "gold_block")
        b.put(tx, F + 45, Z1, "end_rod", facing="up")
        b.put(tx, F + 46, Z1, "end_rod", facing="up")

    # ---- inside ----
    # A blue runner with gold edges from the door to the dais.
    for z in range(Z0 + 18, Z1):
        for x in range(cx - 3, cx + 4):
            b.put(x, F + 1, z, "yellow_carpet" if abs(x - cx) == 3 else "blue_carpet")

    # Two rows of columns with gold capitals, and an alcove with a lantern pedestal between each pair.
    for colx in (X0 + 6, X1 - 6):
        for z in range(Z0 + 6, Z1 - 3, 6):
            for y in range(F + 1, F + H + 1):
                mat = "chiseled_quartz_block" if y == F + 1 else "gold_block" if y in (F + H - 1, F + H) else "quartz_pillar"
                b.put(colx, y, z, mat, **({"axis": "y"} if mat == "quartz_pillar" else {}))
    for wx, step in ((X0 + 1, 1), (X1 - 1, -1)):
        for z in range(Z0 + 9, Z1 - 3, 6):
            b.put(wx, F + 1, z, "chiseled_quartz_block")
            b.put(wx, F + 2, z, "quartz_pillar", axis="y")
            b.put(wx, F + 3, z, "gold_block")
            b.put(wx, F + 4, z, "lantern", hanging=False, waterlogged=False)
            b.put(wx + step, F + 1, z, "smooth_quartz_slab", type="bottom", waterlogged=False)
    # Hanging lights down the nave.
    for z in range(Z0 + 10, Z1 - 3, 8):
        for x in (cx - 7, cx + 7):
            top = roof_at(x) - 1
            for y in range(F + 18, top):
                b.put(x, y, z, "chain", axis="y", waterlogged=False)
            b.put(x, F + 17, z, "sea_lantern")

    # The dais: four wide steps up to the throne.
    for step in range(4):
        zt = Z0 + 17 - step * 2
        for x in range(cx - 13 + step, cx + 14 - step):
            for z in range(Z0 + 1, zt + 1):
                b.put(x, F + 1 + step, z, "gold_block" if z == zt and step == 0 else "quartz_bricks")
            b.put(x, F + 1 + step, zt, "smooth_quartz" if step else "gold_block")
    D = F + 4                                     # dais top layer
    for x in range(cx - 9, cx + 10):
        for z in range(Z0 + 1, Z0 + 12):
            b.put(x, D, z, "blue_carpet" if abs(x - cx) < 6 and z > Z0 + 3 else "smooth_quartz")

    # The throne: giant scale, for a king many times a mage's height.
    seat_y = D + 6
    for x in range(cx - 7, cx + 8):
        for z in range(Z0 + 2, Z0 + 9):
            for y in range(D + 1, seat_y + 1):
                front = z == Z0 + 8
                mat = "gold_block" if (y == seat_y and front) or abs(x - cx) == 7 else \
                    "lapis_block" if y == seat_y else "quartz_bricks"
                b.put(x, y, z, mat)
    # back: tapering to a crown of points
    for x in range(cx - 7, cx + 8):
        dx = abs(x - cx)
        top = seat_y + 20 - int(dx * 0.9) + (3 if dx in (0, 4, 7) else 0)
        for y in range(seat_y + 1, top + 1):
            for z in (Z0 + 2, Z0 + 3):
                edge = dx == 7 or y == top
                inner = z == Z0 + 3 and dx < 6 and y < top - 2
                mat = "gold_block" if edge else "lapis_block" if inner else "quartz_bricks"
                b.put(x, y, z, mat)
    for dx in (0, 4, 7, -4, -7):
        top = seat_y + 20 - int(abs(dx) * 0.9) + 3
        b.put(cx + dx, top + 1, Z0 + 2, "end_rod", facing="up")
    # armrests
    for ax in (cx - 7, cx + 7):
        for z in range(Z0 + 4, Z0 + 10):
            for y in range(seat_y + 1, seat_y + 5):
                b.put(ax, y, z, "gold_block" if y == seat_y + 4 else "quartz_bricks")
    # a star above the crown
    b.put(cx, seat_y + 26, Z0 + 2, "sea_lantern")

    # The pact altar, in front of the dais: a gold-ringed plinth with a lectern.
    az = Z0 + 22
    for x in range(cx - 2, cx + 3):
        for z in range(az - 2, az + 3):
            ring = max(abs(x - cx), abs(z - az)) == 2
            b.put(x, F + 1, z, "gold_block" if ring else "chiseled_quartz_block")
    b.put(cx, F + 2, az, "lectern", facing="south", has_book=False, powered=False)
    for (ex, ez) in ((cx - 2, az - 2), (cx + 2, az - 2), (cx - 2, az + 2), (cx + 2, az + 2)):
        b.put(ex, F + 2, ez, "end_rod", facing="up")

    detail_hall(b, locals())
    n = b.save(DATA / "structure/spirit/kings_hall.nbt")
    plaza_north = -22                               # world z of the plaza's north rim
    oz = plaza_north - (SZ - 1)
    origin = [-cx, WALK_Y - 1 - F, oz]

    def world(x, y, z):
        return [x + origin[0], y + origin[1], z + origin[2]]

    return n, {"template": "arcaneguilds:spirit/kings_hall", "origin": origin,
               "spots": {"door": world(cx, F + 1, Z1 + 2), "altar": world(cx, F + 1, az + 3),
                         "throne": world(cx, seat_y + 1, Z0 + 6)}}, b


# =====================================================================================================
# Detail passes (S1.2b): depth and character on top of the base builds
# =====================================================================================================
SIGNS = ["red", "lime", "yellow", "light_blue", "orange", "green", "pink", "purple", "magenta", "brown", "cyan", "blue"]
H4 = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}


def _facing(dx, dz):
    for k, v in H4.items():
        if v == (dx, dz):
            return k
    return "north"


def _stairs(b, x, y, z, name, facing, half="bottom"):
    b.put(x, y, z, name + "_stairs", facing=facing, half=half, shape="straight", waterlogged=False)


def _lantern(b, x, y, z, hanging=False):
    b.put(x, y, z, "lantern", hanging=hanging, waterlogged=False)


def _chain(b, x, y, z):
    b.put(x, y, z, "chain", axis="y", waterlogged=False)


def _spike(b, x, y, z, height, r0, mats, down=True, tip="end_rod", band=None):
    s = -1 if down else 1
    for t in range(height):
        f = t / max(height - 1, 1)
        r = r0 * (1 - f) ** (1.0 if band else .85)
        ri = int(math.ceil(r))
        for dx in range(-ri, ri + 1):
            for dz in range(-ri, ri + 1):
                if math.hypot(dx, dz) <= r + .3:
                    m = mats[0] if f < .4 else mats[1] if f < .8 else mats[2]
                    if band and t % 4 == 3:
                        m = band
                    b.put(x + dx, y + s * t, z + dz, m)
    if tip == "end_rod":
        b.put(x, y + s * height, z, "end_rod", facing="down" if down else "up")
    elif tip:
        b.put(x, y + s * height, z, tip, facing="down" if down else "up", waterlogged=False)


def _chandelier(b, x, y, z, ceiling, arms=2):
    """Gold chains down to a ring of lanterns round a glowing heart."""
    for yy in range(y + 1, ceiling):
        _chain(b, x, yy, z)
    b.put(x, y, z, "gold_block")
    b.put(x, y - 1, z, "sea_lantern")
    _lantern(b, x, y - 2, z, hanging=True)
    for dx, dz in H4.values():
        for a in range(1, arms + 1):
            b.put(x + dx * a, y, z + dz * a, "smooth_quartz_slab", type="top", waterlogged=False)
        _lantern(b, x + dx * arms, y - 1, z + dz * arms, hanging=True)
        b.put(x + dx * arms, y + 1, z + dz * arms, "end_rod", facing="up")


def _key(b, px, y, pz, tx, tz, colour):
    """A great golden key standing on its tip: shaft, two teeth, a bow round a coloured jewel.
    (tx, tz) is the direction the bow faces across."""
    for yy in range(y, y + 4):
        b.put(px, yy, pz, "gold_block")
    for (u, v) in ((1, 0), (1, 1)):                      # teeth at the bottom of the shaft
        b.put(px + round(u * tx), y + v, pz + round(u * tz), "gold_block")
    b.put(px, y + 3, pz, "chiseled_quartz_block")       # collar
    cy = y + 6
    for a in range(0, 360, 15):                          # the bow: a ring, radius 2
        u, v = 2 * math.cos(math.radians(a)), 2 * math.sin(math.radians(a))
        b.put(px + round(u * tx), cy + round(v), pz + round(u * tz), "gold_block")
    b.put(px, cy, pz, colour + "_stained_glass")
    for (u, v) in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        b.put(px + round(u * tx), cy + v, pz + round(u * tz), colour + "_stained_glass")
    b.put(px, cy + 3, pz, "end_rod", facing="up")


def detail_plaza(b, c, F, R, gz, gy, RR):
    # A balustrade round the rim: a low quartz wall with a slab rail, posts with gold caps and lanterns.
    for x in range(b.size[0]):
        for z in range(b.size[2]):
            r = math.hypot(x - c, z - c)
            if not (R - 1.45 < r <= R - .45):
                continue
            if z < c and abs(x - c) <= 3:
                continue                                 # the way north, to the bridge
            if z > c and abs(x - c) <= 3:
                continue                                 # the way south, to the Star Bridge and the Silver Garden
            ang = (math.degrees(math.atan2(z - c, x - c)) + 360) % 360
            post = min(ang % 15, 15 - ang % 15) < 1.6
            if post:
                b.put(x, F + 1, z, "chiseled_quartz_block")
                b.put(x, F + 2, z, "quartz_pillar", axis="y")
                b.put(x, F + 3, z, "gold_block")
                if round(ang) % 30 < 15:
                    _lantern(b, x, F + 4, z)
                else:
                    b.put(x, F + 4, z, "end_rod", facing="up")
            else:
                b.put(x, F + 1, z, "quartz_bricks")
                b.put(x, F + 2, z, "smooth_quartz_slab", type="bottom", waterlogged=False)
    # Lanterns on chains under the rim.
    for k in range(36):
        a = math.radians(k * 10 + 5)
        x, z = c + round((R - .5) * math.cos(a)), c + round((R - .5) * math.sin(a))
        drop = 2 + int(noise(k, 1, 301) * 4)
        for i in range(1, drop + 1):
            if b.get(x, F - i, z) is None:
                _chain(b, x, F - i, z)
        _lantern(b, x, F - drop - 1, z, hanging=True)
    # The twelve Zodiac shrines replace the plain pedestals: a stepped plinth, a column, and a floating key.
    for k in range(12):
        a = math.radians(k * 30 + 15)
        px, pz = c + round(19 * math.cos(a)), c + round(19 * math.sin(a))
        if pz < c - 15 and abs(px - c) < 5:
            continue
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                for y in range(F + 1, F + 6):
                    if b.get(px + dx, y, pz + dz) in ("smooth_quartz_slab", "chiseled_quartz_block", "quartz_pillar",
                                                      "gold_block", "lantern"):
                        b.clear(px + dx, y, pz + dz)
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                ring = max(abs(dx), abs(dz)) == 2
                if ring:
                    out = (dx // 2 if abs(dx) == 2 else 0, dz // 2 if abs(dz) == 2 else 0)
                    if abs(dx) == 2 and abs(dz) == 2:
                        b.put(px + dx, F + 1, pz + dz, "quartz_bricks")
                    else:
                        _stairs(b, px + dx, F + 1, pz + dz, "smooth_quartz", _facing(-out[0], -out[1]))
                else:
                    b.put(px + dx, F + 1, pz + dz, "chiseled_quartz_block" if (dx, dz) == (0, 0) else "quartz_bricks")
                    b.put(px + dx, F + 2, pz + dz, "smooth_quartz_slab", type="bottom", waterlogged=False)
        b.put(px, F + 2, pz, "quartz_pillar", axis="y")
        b.put(px, F + 3, pz, "quartz_pillar", axis="y")
        b.put(px, F + 4, pz, SIGNS[k] + "_stained_glass")
        b.put(px, F + 5, pz, "sea_lantern")
        for dx, dz in H4.values():
            b.put(px + dx, F + 4, pz + dz, "gold_block") if False else None
        tx, tz = -math.sin(a), math.cos(a)
        _key(b, px, F + 7, pz, tx, tz, SIGNS[k])
    # A ring of starlit water round the centre, lit from beneath, crossed by four bridges.
    for x in range(c - 8, c + 9):
        for z in range(c - 8, c + 9):
            r = math.hypot(x - c, z - c)
            if 5.6 <= r < 7.0 and abs(x - c) > 1 and abs(z - c) > 1:
                b.put(x, F, z, "water", level=0)
                b.put(x, F - 1, z, "sea_lantern")
                b.put(x, F - 2, z, "quartz_bricks")
            elif 7.0 <= r < 7.7 or 5.0 <= r < 5.6:
                if abs(x - c) > 1 and abs(z - c) > 1:
                    b.put(x, F, z, "gold_block")
    # The Celestial Gate made three deep, jewelled with the twelve signs, on a stepped base.
    for x in range(c - 12, c + 13):
        for y in range(F + 1, F + 23):
            dx, dy = x - c, y - gy
            r = math.hypot(dx, dy)
            if RR - .6 <= r <= RR + .6:
                for dz in (-1, 1):
                    b.put(x, y, gz + dz, "smooth_quartz")
            if RR + .6 < r <= RR + 1.3 and y > F + 1:
                b.put(x, y, gz, "quartz_bricks" if noise(x, y, 302) > .3 else "chiseled_quartz_block")
    for k in range(12):
        ang = math.radians(k * 30)
        x, y = c + round(RR * math.cos(ang)), gy + round(RR * math.sin(ang))
        if y <= F:
            continue
        b.put(x, y, gz, "sea_lantern")
        for dz in (-1, 1):
            b.put(x, y, gz + dz, SIGNS[k] + "_stained_glass")
    for dz in (-2, 2):
        for x in range(c - 9, c + 10):
            if abs(x - c) <= 3:
                continue
            _stairs(b, x, F + 1, gz + dz, "smooth_quartz", "south" if dz < 0 else "north")
    # Crystal spikes under the island.
    for (ox, oz, h) in ((0, 0, 0), (-7, 4, 14), (8, -5, 12), (3, 9, 10), (-9, -8, 11), (10, 7, 9)):
        top = F - 1
        while b.get(c + ox, top - 1, c + oz) is not None:
            top -= 1
        if h:
            _spike(b, c + ox, top, c + oz, h, 1.8, ("calcite", "amethyst_block", "amethyst_block"))
    # Two thin gold rings orbit the island, tilted.
    for (rad, tilt, yaw, seed) in ((25.5, 14, 20, 0), (27.0, -10, 75, 1)):
        for k in range(360):
            a = math.radians(k)
            x, z0, y0 = rad * math.cos(a), rad * math.sin(a), 0.0
            t = math.radians(tilt)
            y1, z1 = z0 * math.sin(t), z0 * math.cos(t)
            w = math.radians(yaw)
            x2, z2 = x * math.cos(w) - z1 * math.sin(w), x * math.sin(w) + z1 * math.cos(w)
            if True:
                b.put(c + round(x2), F - 6 + round(y1), c + round(z2), "gold_block" if k % 30 else "sea_lantern")


def detail_hall(b, d):
    F, H, cx, X0, X1, Z0, Z1 = d["F"], d["H"], d["cx"], d["X0"], d["X1"], d["Z0"], d["Z1"]
    L, SZ, roof_at, seat_y, az = d["L"], d["SZ"], d["roof_at"], d["seat_y"], d["az"]
    mid = (X0 + X1) / 2
    # Buttresses down the long walls, stepping in as they rise, each crowned with a pinnacle.
    for wx, out in ((X0, -1), (X1, 1)):
        for z in range(Z0 + 6, Z1 - 3, 6):
            for depth in (1, 2, 3):
                hgt = F + H - (depth - 1) * 7
                for y in range(F + 1, hgt + 1):
                    b.put(wx + out * depth, y, z, "quartz_bricks" if y > F + 1 else "blue_terracotta")
                _stairs(b, wx + out * depth, hgt + 1, z, "smooth_quartz", "east" if out < 0 else "west")
            for y in range(F + H + 1, F + H + 5):
                b.put(wx, y, z, "quartz_pillar", axis="y")
            b.put(wx, F + H + 5, z, "gold_block")
            b.put(wx, F + H + 6, z, "end_rod", facing="up")
            b.put(wx + out, F + H + 2, z, "chiseled_quartz_block")  # the lantern's bracket
            b.put(wx + out, F + H + 3, z, "lantern", hanging=False, waterlogged=False)
        # window sills and a gold star at the head of every window
        for z in range(Z0 + 1, Z1):
            k = (z - Z0) % 6
            if k in (2, 3, 4):
                _stairs(b, wx + out, F + 6, z, "smooth_quartz", "east" if out > 0 else "west", "top")
            if k == 3:
                b.put(wx, F + 22, z, "sea_lantern")
                b.put(wx, F + 23, z, "gold_block")
    # Gold ribs over the vault in line with the buttresses.
    for z in range(Z0, Z1 + 1, 6):
        for x in range(X0, X1 + 1):
            b.put(x, roof_at(x), z, "gold_block")
            b.put(x, roof_at(x) + 1, z, "smooth_quartz_slab", type="bottom", waterlogged=False) \
                if abs(x - mid) > 1 else None
    # The flèche: an open lantern-spire astride the ridge, halfway down the roof.
    fz = (Z0 + Z1) // 2
    ry = roof_at(cx)
    for y in range(ry, ry + 9):
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                edge = max(abs(dx), abs(dz)) == 2
                corner = abs(dx) == 2 and abs(dz) == 2
                if y < ry + 2:
                    b.put(cx + dx, y, fz + dz, "quartz_bricks")
                elif corner:
                    b.put(cx + dx, y, fz + dz, "quartz_pillar", axis="y")
                elif edge and y in (ry + 2, ry + 8):
                    b.put(cx + dx, y, fz + dz, "gold_block")
    b.put(cx, ry + 2, fz, "sea_lantern")
    b.put(cx, ry + 3, fz, "end_rod", facing="up")
    _spike(b, cx, ry + 9, fz, 16, 2.6, ("blue_terracotta", "blue_terracotta", "gold_block"), down=False,
           band="gold_block")
    # Tall pointed spires on the towers in place of the flat caps, with an open belfry beneath.
    for tx in (X0, X1):
        for y in range(F + 40, F + 48):
            for x in range(tx - 4, tx + 5):
                for z in range(Z1 - 4, Z1 + 5):
                    b.clear(x, y, z)
        for x in range(tx - 2, tx + 3):
            for z in range(Z1 - 2, Z1 + 3):
                for y in range(F + 31, F + 37):
                    if max(abs(x - tx), abs(z - Z1)) == 2 or True:
                        pass
        for x in range(tx - 3, tx + 4):
            for z in range(Z1 - 3, Z1 + 4):
                corner = abs(x - tx) == 3 and abs(z - Z1) == 3
                edge = max(abs(x - tx), abs(z - Z1)) == 3
                if edge and not corner:
                    for y in range(F + 32, F + 38):
                        if abs(x - tx) <= 1 or abs(z - Z1) <= 1:
                            b.clear(x, y, z)       # belfry arches
                b.put(x, F + 40, z, "gold_block" if edge else "quartz_bricks")
        for x in range(tx - 4, tx + 5):
            for z in range(Z1 - 4, Z1 + 5):
                if max(abs(x - tx), abs(z - Z1)) == 4 and (x + z) % 2 == 0:
                    b.put(x, F + 40, z, "smooth_quartz_slab", type="top", waterlogged=False)
        _lantern(b, tx, F + 35, Z1, hanging=False)
        b.put(tx, F + 34, Z1, "gold_block")
        _spike(b, tx, F + 41, Z1, 22, 3.4, ("blue_terracotta", "blue_terracotta", "gold_block"), down=False,
               band="gold_block")
        for (dx, dz) in ((3, 3), (3, -3), (-3, 3), (-3, -3)):
            _spike(b, tx + dx, F + 41, Z1 + dz, 5, .8, ("quartz_bricks", "gold_block", "gold_block"), down=False)
    # A portico before the door: columns, a gold entablature, a balustrade on top with lanterns.
    for x in range(cx - 10, cx + 11):
        for z in range(Z1 + 1, Z1 + 6):
            b.put(x, F, z, "smooth_quartz" if (x + z) % 2 else "quartz_bricks")
            b.put(x, F + 13, z, "smooth_quartz")
            if z == Z1 + 5 or abs(x - cx) == 10:
                b.put(x, F + 12, z, "gold_block")
                b.put(x, F + 14, z, "quartz_bricks" if (x + z) % 3 else "chiseled_quartz_block")
                b.put(x, F + 15, z, "smooth_quartz_slab", type="bottom", waterlogged=False)
    for x in (cx - 10, cx - 6, cx + 6, cx + 10):
        for y in range(F + 1, F + 12):
            b.put(x, y, Z1 + 5, "chiseled_quartz_block" if y in (F + 1, F + 11) else "quartz_pillar",
                  **({"axis": "y"} if F + 1 < y < F + 11 else {}))
        b.put(x, F + 15, Z1 + 5, "chiseled_quartz_block")  # a lantern needs a full top face, not a slab
        _lantern(b, x, F + 16, Z1 + 5)
    for x in (cx - 6, cx + 6):
        _lantern(b, x, F + 12, Z1 + 3, hanging=True)
    # The path from the bridge to the door, gold-edged, with lamp posts; star gardens either side.
    for z in range(Z1 + 6, L):
        for x in range(cx - 3, cx + 4):
            if b.get(x, F, z) is not None:
                b.put(x, F, z, "gold_block" if abs(x - cx) == 3 else "smooth_quartz")
    for x in range(1, b.size[0] - 1):
        for z in range(1, L - 1):
            if b.get(x, F, z) != "smooth_quartz" or b.get(x, F + 1, z) is not None:
                continue
            inside_walls = X0 - 3 <= x <= X1 + 3 and Z0 - 1 <= z <= Z1 + 5
            if inside_walls or abs(x - cx) <= 4:
                continue
            n = noise(x, z, 310)
            b.put(x, F, z, "moss_block")
            if n > .55:
                b.put(x, F + 1, z, ["cornflower", "azure_bluet", "lily_of_the_valley", "allium",
                                    "white_tulip"][int(noise(z, x, 311) * 4.99)])
            elif n < .08:
                b.put(x, F + 1, z, "flowering_azalea", )
    for z in range(Z1 + 7, L - 1, 4):
        for x in (cx - 5, cx + 5):
            if b.get(x, F, z) is None:
                continue
            b.put(x, F + 1, z, "quartz_pillar", axis="y")
            b.put(x, F + 2, z, "quartz_pillar", axis="y")
            b.put(x, F + 3, z, "gold_block")
            _lantern(b, x, F + 4, z)
    # two fountains in the gardens before the portico
    for fx in (cx - 14, cx + 14):
        fz2 = Z1 + 4
        for x in range(fx - 3, fx + 4):
            for z in range(fz2 - 3, fz2 + 4):
                r = math.hypot(x - fx, z - fz2)
                if r <= 3.4:
                    b.clear(x, F + 1, z)
                    if r > 2.5:
                        b.put(x, F + 1, z, "quartz_bricks")
                        b.put(x, F, z, "gold_block")
                    else:
                        b.put(x, F + 1, z, "water", level=0)
                        b.put(x, F, z, "sea_lantern" if r < 1 else "smooth_quartz")
        for y in range(F + 1, F + 4):
            b.put(fx, y, fz2, "quartz_pillar", axis="y")
        b.put(fx, F + 4, fz2, "amethyst_block")
        b.put(fx, F + 5, fz2, "amethyst_cluster", facing="up", waterlogged=False)
    # The bridge: balusters, hanging lanterns under its arch, a towered gateway at the plaza end.
    for z in range(L, SZ):
        for x in (cx - 3, cx + 3):
            if (z - L) % 2 == 0 and b.get(x, F + 1, z) == "smooth_quartz_slab":
                b.put(x, F + 1, z, "quartz_pillar", axis="y")
                b.put(x, F + 2, z, "smooth_quartz_slab", type="bottom", waterlogged=False)
        if (z - L) % 6 == 0:
            low = F - 1
            while b.get(cx, low - 1, z) is not None:
                low -= 1
            for i in range(1, 3):
                _chain(b, cx - 2, low - i + 1, z) if False else None
            _lantern(b, cx, low - 1, z, hanging=True)
    for x in (cx - 4, cx + 4):
        zg = SZ - 3
        for y in range(F, F + 10):
            for dz in (-1, 0, 1):
                for dx in (-1, 0, 1):
                    if y < F + 9 and (abs(dx) == 1 and abs(dz) == 1):
                        b.put(x + dx, y, zg + dz, "quartz_pillar", axis="y")
                    elif y in (F, F + 9) or (dx, dz) == (0, 0):
                        b.put(x + dx, y, zg + dz, "quartz_bricks" if y < F + 9 else "gold_block")
        _spike(b, x, F + 10, zg, 5, 1.2, ("quartz_bricks", "gold_block", "gold_block"), down=False)
    for x in range(cx - 3, cx + 4):
        rise = int(round(math.sqrt(max(0, 1 - ((x - cx) / 4.2) ** 2)) * 3))
        b.put(x, F + 8 + rise, SZ - 3, "gold_block")
        b.put(x, F + 9 + rise, SZ - 3, "smooth_quartz_slab", type="bottom", waterlogged=False)
    b.put(cx, F + 7, SZ - 3, "lantern", hanging=True, waterlogged=False)
    _chain(b, cx, F + 8, SZ - 3) if b.get(cx, F + 8, SZ - 3) is None else None

    # Slim turrets on the two back corners.
    for tx in (X0, X1):
        for y in range(F + 1, F + H + 8):
            for dx in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    corner = abs(dx) == 1 and abs(dz) == 1
                    m = "gold_block" if (y - F) % 9 == 0 else "quartz_pillar" if corner else "quartz_bricks"
                    if not corner and (y - F) % 9 in (4, 5) and (dx == 0) != (dz == 0):
                        m = "light_blue_stained_glass"
                    b.put(tx + dx, y, Z0 + dz, m, **({"axis": "y"} if m == "quartz_pillar" else {}))
        _spike(b, tx, F + H + 8, Z0, 11, 1.8, ("blue_terracotta", "blue_terracotta", "gold_block"), down=False,
               band="gold_block")
    # ---- inside ----
    # Galleries along both side aisles at mid-height, railed, reached by stairs by the door.
    GY = F + 12
    for (xa, xb, colx, inner) in ((X0 + 1, X0 + 5, X0 + 6, 1), (X1 - 5, X1 - 1, X1 - 6, -1)):
        for x in range(xa, xb + 1):
            for z in range(Z0 + 1, Z1):
                stairwell = z >= Z1 - 13 and x in ((xa, xa + 1) if inner > 0 else (xb - 1, xb))
                if not stairwell:
                    b.put(x, GY, z, "smooth_quartz_slab", type="top", waterlogged=False)
        for z in range(Z0 + 1, Z1):
            rx = colx - inner
            if b.get(rx, GY + 1, z) is None:
                b.put(rx, GY + 1, z, "quartz_bricks" if z % 2 else "smooth_quartz")
                b.put(rx, GY + 2, z, "smooth_quartz_slab", type="bottom", waterlogged=False)
            if (z - Z0) % 6 == 3:
                b.put(rx, GY - 1, z, "blue_wall_banner", facing="east" if inner > 0 else "west")
                b.put(rx, GY + 2, z, "gold_block")  # a full block, so the lantern stays put
                _lantern(b, rx, GY + 3, z)
        # the stair: one step a block, climbing north from the door end
        sx = (xa, xa + 1) if inner > 0 else (xb - 1, xb)
        for i in range(12):
            z = Z1 - 2 - i
            for x in sx:
                _stairs(b, x, F + 1 + i, z, "smooth_quartz", "north")
                for y in range(F + 1, F + 1 + i):
                    b.put(x, y, z, "quartz_bricks")
    # chandeliers down the nave in place of the bare lanterns
    for z in range(Z0 + 10, Z1 - 3, 8):
        for x in (cx - 7, cx + 7):
            for y in range(F + 16, roof_at(x)):
                if b.get(x, y, z) in ("chain", "sea_lantern"):
                    b.clear(x, y, z)
        _chandelier(b, cx, F + 22, z, roof_at(cx), arms=3)
    # gold capitals spreading from every nave column into the vault
    for colx in (X0 + 6, X1 - 6):
        for z in range(Z0 + 6, Z1 - 3, 6):
            for dx, dz in H4.values():
                _stairs(b, colx + dx, F + H - 1, z + dz, "smooth_quartz", _facing(-dx, -dz), "top")
            b.put(colx, F + 1, z, "chiseled_quartz_block")
            for dx, dz in H4.values():
                _stairs(b, colx + dx, F + 1, z + dz, "smooth_quartz", _facing(-dx, -dz))
    # a field of stars in the nave floor
    for x in range(X0 + 8, X1 - 7):
        for z in range(Z0 + 18, Z1):
            if abs(x - cx) <= 3:
                continue
            n = noise(x, z, 320)
            if n > .92:
                b.put(x, F, z, "sea_lantern" if n > .985 else "gold_block")
            elif n < .25:
                b.put(x, F, z, "lapis_block")
    # a canopy over the throne on four gold posts
    cy = seat_y + 25
    for (dx, dz) in ((-9, 0), (9, 0), (-9, 11), (9, 11)):
        for y in range(F + 5, cy):
            b.put(cx + dx, y, Z0 + 1 + dz, "gold_block" if y % 4 == 0 else "quartz_pillar",
                  **({"axis": "y"} if y % 4 else {}))
    for x in range(cx - 9, cx + 10):
        for z in range(Z0 + 1, Z0 + 13):
            edge = abs(x - cx) == 9 or z in (Z0 + 1, Z0 + 12)
            if cy < roof_at(x):
                b.put(x, cy, z, "gold_block" if edge else "blue_terracotta")
            if edge and (x + z) % 2 == 0 and cy - 1 > seat_y + 22 and b.get(x, cy - 1, z) is None:
                b.put(x, cy - 1, z, "end_rod", facing="down")
    b.clear(cx, seat_y + 26, Z0 + 2)
    b.put(cx, cy - 1, Z0 + 6, "sea_lantern")
    # twelve pedestals round the pact altar, each with a candle in its sign's colour
    for k in range(12):
        a = math.radians(k * 30)
        x, z = cx + round(5 * math.cos(a)), az + round(5 * math.sin(a))
        if b.get(x, F + 1, z) is not None:
            continue
        b.put(x, F + 1, z, "chiseled_quartz_block")
        b.put(x, F + 2, z, SIGNS[k] + "_candle", candles=3, lit=True, waterlogged=False)


def main():
    n1, plaza, plaza_b = gate_plaza()
    n2, hall, _ = kings_hall()
    import isles
    isles.DATA_PATH = DATA
    hall_box = (hall["origin"][0], hall["origin"][2], hall["origin"][0] + 49, hall["origin"][2] + 114)
    plaza_box = (-29, -29, 30, 30)
    pieces = isles.build_isles(Build, WALK_Y, plaza_box, hall_box)
    import garden
    for k in range(12):                                   # the garden must clear every isle
        x, z, _ = isles.placement(k)
        assert math.hypot(x, z - garden.CENTRE_Z) > garden.R + 20, ("garden meets isle", k)
        assert abs(x) > garden.BRIDGE_W + 18, ("bridge meets isle", k) if garden.BRIDGE_FROM < z < garden.CENTRE_Z else None
    pieces.update(garden.build_garden(Build, WALK_Y, DATA, plaza_b))
    layout = {"version": 5, "builds": {"gate_plaza": plaza, "kings_hall": hall, **pieces}}
    out = DATA / "spirit/layout.json"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(layout, indent=2) + "\n")
    print(f"gate_plaza: {n1} blocks, kings_hall: {n2} blocks")



if __name__ == "__main__":
    main()
