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

    def save(self, path):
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
    S = 2 * R + 5            # 49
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

    n = b.save(DATA / "structure/spirit/gate_plaza.nbt")
    origin = [-c, WALK_Y - 1 - F, -c]
    return n, {"template": "arcaneguilds:spirit/gate_plaza", "origin": origin,
               "spots": {"arrival": [0, WALK_Y, 0], "gate": [0, WALK_Y, gz - c]}}, b


# =====================================================================================================
# The Hall of the King
# =====================================================================================================
def kings_hall():
    W, L, BR = 49, 72, 42          # island width, island length, bridge length
    SX, SZ = W, L + BR
    F = 30
    H = 28                         # wall height above the floor
    b = Build(SX, F + 52, SZ)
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

    n = b.save(DATA / "structure/spirit/kings_hall.nbt")
    plaza_north = -22                               # world z of the plaza's north rim
    oz = plaza_north - (SZ - 1)
    origin = [-cx, WALK_Y - 1 - F, oz]

    def world(x, y, z):
        return [x + origin[0], y + origin[1], z + origin[2]]

    return n, {"template": "arcaneguilds:spirit/kings_hall", "origin": origin,
               "spots": {"door": world(cx, F + 1, Z1 + 2), "altar": world(cx, F + 1, az + 3),
                         "throne": world(cx, seat_y + 1, Z0 + 6)}}, b


def main():
    n1, plaza, _ = gate_plaza()
    n2, hall, _ = kings_hall()
    layout = {"version": 1, "builds": {"gate_plaza": plaza, "kings_hall": hall}}
    out = DATA / "spirit/layout.json"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(layout, indent=2) + "\n")
    print(f"gate_plaza: {n1} blocks, kings_hall: {n2} blocks")
    print(json.dumps(layout, indent=1))


if __name__ == "__main__":
    main()
