"""Building kit for the quest landmarks (see make_sites.py).

A Site is a block of voxels round its own middle. y 0 is the sea's surface block (or, on dry land, one block under
the grass), so people walk on y 1 or 2. Index 0 means "leave the world alone", 1 is air (clears a hill or a tree).
"""
import gzip
import math
import random
import struct

import numpy as np

KEEP, AIR = 0, 1
SEABED = -24
#: The wild copies of the landmarks that stand on dry land: no beach, reef, sea stacks, jetties or boats (make_sites.py sets it).
LAND = False


def nbt(v):
    """(tag id, payload) for the few NBT types the sites need."""
    if isinstance(v, int): return 3, struct.pack(">i", v)
    if isinstance(v, bytes): return 7, struct.pack(">i", len(v)) + v
    if isinstance(v, str):
        b = v.encode()
        return 8, struct.pack(">H", len(b)) + b
    if isinstance(v, list):
        return 9, struct.pack(">bi", nbt(v[0])[0] if v else 0, len(v)) + b"".join(nbt(i)[1] for i in v)
    out = b""
    for k, x in v.items():
        t, p = nbt(x)
        out += bytes([t]) + nbt(k)[1] + p
    return 10, out + b"\0"


def mc(name):
    return name if ":" in name else "minecraft:" + name


class Site:
    def __init__(self, name, title, half, top, seed=1, depth=None):
        self.name, self.title = name, title
        hx, hz = half if isinstance(half, tuple) else (half, half)
        self.lit = False                                             # whether light() has run
        self.hx, self.hz, self.y0, self.top = hx, hz, SEABED if depth is None else depth, top
        self.a = np.zeros((top - self.y0 + 1, 2 * hz + 1, 2 * hx + 1), np.uint8)
        self.pal = ["", "minecraft:air"]
        self.idx = {"minecraft:air": 1}
        self.r = random.Random(seed)
        self.places, self.people = {}, {}
        self.ground = {}

    # ---- single blocks ----
    def id(self, b):
        if isinstance(b, (list, tuple)): b = b[self.r.randrange(len(b))]
        b = mc(b)
        if b not in self.idx:
            assert len(self.pal) < 255
            self.idx[b] = len(self.pal)
            self.pal.append(b)
        return self.idx[b]

    def set(self, x, y, z, b):
        x, y, z = round(x), round(y), round(z)
        if abs(x) <= self.hx and abs(z) <= self.hz and self.y0 <= y <= self.top:
            self.a[y - self.y0, z + self.hz, x + self.hx] = self.id(b)

    def get(self, x, y, z):
        x, y, z = round(x), round(y), round(z)
        if abs(x) <= self.hx and abs(z) <= self.hz and self.y0 <= y <= self.top:
            return self.pal[self.a[y - self.y0, z + self.hz, x + self.hx]].replace("minecraft:", "")
        return ""

    def solid(self, x, y, z):
        return self.get(x, y, z) not in ("", "air", "water")

    # ---- shapes ----
    def box(self, x0, y0, z0, x1, y1, z1, b):
        x0, y0, z0, x1, y1, z1 = (round(v) for v in (x0, y0, z0, x1, y1, z1))
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1):
                for x in range(min(x0, x1), max(x0, x1) + 1): self.set(x, y, z, b)

    def walls(self, x0, y0, z0, x1, y1, z1, b):
        self.box(x0, y0, z0, x1, y1, z0, b), self.box(x0, y0, z1, x1, y1, z1, b)
        self.box(x0, y0, z0, x0, y1, z1, b), self.box(x1, y0, z0, x1, y1, z1, b)

    def disc(self, cx, y, cz, r, b, inner=-1.0):
        R = math.ceil(r)
        for dz in range(-R, R + 1):
            for dx in range(-R, R + 1):
                d = math.hypot(dx, dz)
                if inner < d <= r: self.set(cx + dx, y, cz + dz, b)

    def tube(self, cx, y0, y1, cz, r, b, thick=1.0):
        for y in range(y0, y1 + 1): self.disc(cx, y, cz, r, b, r - thick)

    def cyl(self, cx, y0, y1, cz, r, b):
        for y in range(y0, y1 + 1): self.disc(cx, y, cz, r, b)

    def cone(self, cx, y0, cz, r, h, b, hollow=False):
        for i in range(h + 1):
            q = r * (1 - i / h)
            self.disc(cx, y0 + i, cz, max(q, .4), b, q - 1.5 if hollow else -1)

    def ball(self, cx, cy, cz, r, b, inner=-1.0, squash=1.0):
        R = math.ceil(r)
        for dy in range(-R, R + 1):
            for dz in range(-R, R + 1):
                for dx in range(-R, R + 1):
                    d = math.sqrt(dx * dx + dz * dz + (dy / squash) ** 2)
                    if inner < d <= r: self.set(cx + dx, cy + dy, cz + dz, b)

    def line(self, p, q, b, r=0.0):
        n = int(max(abs(q[i] - p[i]) for i in range(3)) * 1.5) + 1
        for i in range(n + 1):
            c = [p[k] + (q[k] - p[k]) * i / n for k in range(3)]
            if r < .6: self.set(*c, b)
            else: self.ball(round(c[0]), round(c[1]), round(c[2]), r, b)

    # ---- ground ----
    def g(self, x, z, default=2):
        """The ground's y at a column."""
        return self.ground.get((round(x), round(z)), default)

    def level(self, x0, z0, x1, z1, y, b, under="stone"):
        """A flat floor cut into (or raised out of) the land."""
        for z in range(z0, z1 + 1):
            for x in range(x0, x1 + 1):
                for yy in range(self.y0, y): self.set(x, yy, z, under) if not self.solid(x, yy, z) or yy > y - 3 else None
                self.set(x, y, z, b)
                for yy in range(y + 1, self.top + 1): self.set(x, yy, z, "air")
                self.ground[x, z] = y

    # ---- buildings ----

    def path(self, pts, b, w=1.2):
        """Lays a path along the ground through (x, z) points."""
        for (x0, z0), (x1, z1) in zip(pts, pts[1:]):
            n = int(max(abs(x1 - x0), abs(z1 - z0)) * 2) + 1
            for i in range(n + 1):
                cx, cz = x0 + (x1 - x0) * i / n, z0 + (z1 - z0) * i / n
                for dx in range(-2, 3):
                    for dz in range(-2, 3):
                        X, Z = round(cx + dx), round(cz + dz)
                        if math.hypot(X - cx, Z - cz) <= w and (X, Z) in self.ground:
                            y = self.g(X, Z)
                            self.set(X, y, Z, b)
                            if y < self.top and self.get(X, y + 1, Z).split("[")[0] in ("snow", "short_grass", "fern"): self.set(X, y + 1, Z, "air")

    def post(self, x, z, h=3, wood="spruce_fence", light="lantern", y=None):
        y = self.g(x, z) if y is None else y
        self.box(x, y + 1, z, x, y + h, z, wood)
        self.set(x, y + h + 1, z, light)

    def dock(self, z0=None, x=0, wood="spruce", y=1):
        """A jetty running south to deep water, so every islet has a place to land a boat."""
        if LAND: return
        z = max((q for (p, q), h in self.ground.items() if p == x and h >= y), default=0) if z0 is None else z0
        end = min(z + 14, self.hz - 1)
        self.box(x, -2, end, x, y, end, f"{wood}_planks")
        for yy in range(-2, y + 1): self.set(x, yy, end + 1, f"ladder[facing=south,waterlogged={'true' if yy <= 0 else 'false'}]")
        for zz in range(z - 1, end + 1):
            for dx in (-1, 0, 1): self.set(x + dx, y, zz, f"{wood}_planks"), self.box(x + dx, y + 1, zz, x + dx, y + 3, zz, "air")
            if zz % 5 == 0:
                for dx in (-1, 1): self.box(x + dx, self.y0, zz, x + dx, y - 1, zz, f"{wood}_log"), self.post(x + dx, zz, 1, f"{wood}_fence", y=y) if zz % 10 == 0 else None

    def sea_ladder(self, x, z, y, side=1):
        """A ladder out of the water up to level y, on the wall one block north (side 1) or south (side -1) of z."""
        wet = "false" if LAND else "true"
        for yy in range(-2, y + 1):
            if not self.solid(x, yy, z - side): self.set(x, yy, z - side, "stone_bricks" if y > 1 else "spruce_planks")
            self.set(x, yy, z, f"ladder[facing={'south' if side > 0 else 'north'},waterlogged={wet if yy <= 0 else 'false'}]")
        self.box(x, y + 1, z, x, y + 3, z, "air")

    # ---- whole arrays: land, trees and rocks with a natural shape ----
    @property
    def XZ(self):
        return np.meshgrid(np.arange(-self.hx, self.hx + 1, dtype=float), np.arange(-self.hz, self.hz + 1, dtype=float))

    def fbm(self, scale, seed, octaves=4, at=None):
        """Smooth random hills over the whole site, about -1 to 1."""
        X, Z = at or self.XZ
        out, amp, total = 0, 1.0, 0
        for o in range(octaves):
            g = np.random.default_rng(abs(seed) * 31 + o).random((64, 64)) * 2 - 1
            u, v = X / scale * 2 ** o + 1000.3, Z / scale * 2 ** o + 1000.7
            i, j = np.floor(u).astype(int), np.floor(v).astype(int)
            f, k = u - i, v - j
            f, k = f * f * (3 - 2 * f), k * k * (3 - 2 * k)
            G = lambda a, b: g[a % 64, b % 64]
            out = out + amp * ((G(j, i) * (1 - f) + G(j, i + 1) * f) * (1 - k) + (G(j + 1, i) * (1 - f) + G(j + 1, i + 1) * f) * k)
            total, amp = total + amp, amp * .5
        return np.clip(out / total * 1.9, -1, 1)

    def patches(self, blocks, scale=9, seed=1, grain=.22):
        """Blocks in soft patches that run into each other (random noise per block looks like static)."""
        n = self.fbm(scale, seed, 3) + (np.random.default_rng(abs(seed)).random(self.a.shape[1:]) - .5) * 2 * grain
        ids = np.array([self.id(b) for b in blocks], np.uint8)
        rank = np.searchsorted(np.quantile(n, np.linspace(0, 1, len(blocks) + 1)[1:-1]), n) if len(blocks) > 1 else np.zeros(n.shape, int)
        return ids[rank]

    def strata(self, blocks, seed=1, thick=3.0, wave=3.0):
        """Rock in layers: gives y -> blocks for that level."""
        n = self.fbm(40, seed, 3) * wave
        order = np.random.default_rng(abs(seed)).integers(0, len(blocks), 128)
        ids = np.array([self.id(b) for b in blocks], np.uint8)
        return lambda y: ids[order[np.floor((y + 60 + n) / thick).astype(int) % 128]]

    def terrain(self, H, top=("grass_block",), under="dirt", rock=("stone", "andesite", "stone", "tuff"), beach=("sand",), steep=3, thick=3.0, seed=1, bed=("sand", "gravel", "sand"), snow=None):
        """Ground of height H (nan: open water): turf on the flats, layered rock on the cliffs, a beach where it meets the sea."""
        hi = np.where(np.isnan(H), -99, np.minimum(np.round(np.nan_to_num(H, nan=-99)), self.top)).astype(int)

        def near(f, a, fill):
            q = np.pad(a, 1, constant_values=fill)
            return f.reduce([q[1 + dz:q.shape[0] - 1 + dz, 1 + dx:q.shape[1] - 1 + dx] for dx in (-1, 0, 1) for dz in (-1, 0, 1)])
        if LAND: beach = None
        for step in (1, 2) if LAND else ():                             # so do the edges on dry land: no wall to climb
            hi = np.where((hi > step) & (hi <= step + 3) & (near(np.minimum, hi, -99) < step), step, hi)
        for step in () if LAND else (0, 1):                             # low shores step out of the sea
            hi = np.where((hi > step) & (hi <= step + 2) & (near(np.minimum, hi, -99) < step), step, hi)
        drop = hi - near(np.minimum, hi, 99)
        tops, unders, sand, floor = self.patches(top, 11, seed), self.id(under), self.patches(beach or rock, 8, seed + 1), self.patches(bed, 7, seed + 2)
        layer = self.strata(rock, seed + 3, thick)
        dry = -1 if LAND else 1                                         # land this low is beach
        lap = near(np.minimum, hi, 99) <= 0
        for y in range(self.y0, self.top + 1):
            d, k = hi - y, y - self.y0
            b = layer(y)
            soft = drop < steep
            b = np.where((d <= 2) & soft & (hi > dry), unders, b)
            b = np.where((d == 0) & soft & (hi > dry), tops, b)
            if beach: b = np.where((d <= 2) & (hi <= 1 + (lap & (drop < 3))) & (hi >= -2), sand, b)
            b = np.where((d <= 1) & (hi < -2) & soft, floor, b)
            if snow is not None: b = np.where((d <= 1) & (y >= snow + self.fbm(20, seed + 9, 2) * 6) & (drop < steep + 3), self.id("snow_block"), b)
            m = d >= 0
            self.a[k][m] = b[m]
            clear = (d < 0) & (hi >= 0) & (self.a[k] == KEEP)
            self.a[k][clear] = AIR
        for zz, xx in zip(*np.where(hi > -99)): self.ground[int(xx) - self.hx, int(zz) - self.hz] = int(hi[zz, xx])
        self.hi = hi
        return hi

    def isle(self, R, h=3, seed=1, warp=.22, hills=(), flats=(), stacks=6, reef=1.0, stretch=(1, 1), lumps=1.0, shape=None, bays=(), grow=0.0, **mats):
        """An island with a ragged coast, a shallow shelf with a reef round it, and rocks standing off shore.
        hills: (x, z, radius, height, ruggedness). flats: (x0, z0, x1, z1, y) or (x, z, radius, y). bays: (x, z, radius)."""
        if LAND: stacks, reef = 0, 0
        X, Z = self.XZ
        n, f = self.fbm(R * .95, seed), self.fbm(13, seed + 1, 3)
        d = np.hypot(X / stretch[0], Z / stretch[1]) / (R * (1 + warp * n + .035 * f))
        for bx, bz, br in bays: d = np.maximum(d, 1 + (br - np.hypot(X - bx, Z - bz) + 2 * f) / R)
        inland = (1 - d) * R                                            # blocks from the shore
        H = np.minimum(h + lumps * (self.fbm(24, seed + 2) + .6), .7 + np.maximum(inland, 0) * .3)
        rise = np.clip(inland / 14, 0, 1)
        for x, z, r, up, rug in hills:
            q = np.hypot(X - x, Z - z) / (r * (1 + .25 * self.fbm(r, seed + int(x) + 7)))
            ridge = 1 - np.abs(self.fbm(r * .7, seed + int(z) + 9))
            H = H + np.where(q < 1, np.clip(1 - q ** 1.6, 0, 1) ** 1.5, 0) * up * (1 - rug + rug * 1.35 * ridge) * (rise if grow == 0 else np.clip(inland / grow, 0, 1))
        if shape: H = shape(X, Z, H, inland)
        for fl in flats:
            if len(fl) == 5:
                x0, z0, x1, z1, y = fl
                away = np.hypot(np.maximum(np.maximum(x0 - X, X - x1), 0), np.maximum(np.maximum(z0 - Z, Z - z1), 0))
            else:
                y = fl[3]
                away = np.maximum(np.hypot(X - fl[0], Z - fl[1]) - fl[2], 0)
            k = np.clip(away / 7, 0, 1) ** 1.4
            H = np.where(inland > -2, y * (1 - k) + H * k, H)
            inland = np.where(away < 2, np.maximum(inland, 1), inland)
        s = -inland
        deep = np.where(s < 9, -1.2 - s * .33, -4.2 - (s - 9) * 2.4) + f * .8
        H = np.where(inland > 0, np.maximum(H, .6), deep)
        r = np.random.default_rng(abs(seed))
        for i in range(stacks):                                         # sea stacks
            a = 6.283 * (i + r.random() * .7) / max(1, stacks)
            ring = np.abs(np.arctan2(Z, X) - (a if a < math.pi else a - 6.283)) < .03
            edge = np.where(ring & (inland < -6) & (inland > -9))
            if not len(edge[0]): continue
            j = r.integers(len(edge[0]))
            sx, sz = X[edge][j], Z[edge][j]
            if abs(sx) < 12 and sz > 0: continue                        # keep the landing clear
            q = np.hypot(X - sx, Z - sz) / (r.uniform(2.6, 5) * (1 + .25 * f))
            H = np.where(q < 1, np.maximum(H, r.uniform(4, 13) * (1 - q ** 5)), np.where(q < 1.7, np.maximum(H, -1.5 - (q - 1) * 6), H))
        H = np.where((H < self.y0) | (LAND & (inland <= 0)), np.nan, H)
        self.terrain(H, seed=seed, **mats)
        self.inland = inland
        if reef: self.reef(reef, seed)
        return H

    CORAL = ("tube", "brain", "bubble", "fire", "horn")

    def reef(self, much=1.0, seed=1, cold=False):
        """Kelp, seagrass and coral on the shelf round an island."""
        n, r = self.fbm(12, seed + 40, 2), self.r
        for zz, xx in zip(*np.where((self.hi <= -2) & (self.hi >= -14))):
            x, z, h, q = int(xx) - self.hx, int(zz) - self.hz, int(self.hi[zz, xx]), n[zz, xx]
            if self.get(x, h + 1, z) != "" or r.random() > much: continue
            if q > .28 and h >= -7 and not cold:
                c = self.CORAL[int((n[zz, xx] * 40 + (xx // 6) + zz // 7)) % 5]
                k = r.random()
                if k < .42: self.set(x, h + 1, z, f"{c}_coral_block"), self.set(x, h + 2, z, f"{c}_coral{'_fan' if k < .2 else ''}[waterlogged=true]") if h < -3 else None
                elif k < .7: self.set(x, h + 1, z, f"{c}_coral{'_fan' if k < .5 else ''}[waterlogged=true]")
                elif k < .76: self.set(x, h + 1, z, "sea_pickle[pickles=3,waterlogged=true]")
            elif q < -.3 and h < -4 and r.random() < .16:
                t = r.randint(h + 2, -1)
                self.box(x, h + 1, z, x, t - 1, z, "kelp_plant"), self.set(x, t, z, "kelp[age=25]")
            elif r.random() < .22: self.set(x, h + 1, z, "seagrass")

    def climb(self, cx, cz, a0, a1, y0, y1, floor, width=2.4, room=6, support="stone", smooth=25, n=1000, far=None):
        """A walkable ledge that winds round a mountain from (angle, height) to (angle, height), following its shape."""
        far = far or min(self.hx, self.hz)
        rs = []
        for i in range(n):
            a, y = a0 + (a1 - a0) * i / (n - 1), y0 + (y1 - y0) * i / (n - 1)
            r = far
            while r > 3 and self.g(cx + r * math.cos(a), cz + r * math.sin(a), -99) < y: r -= .5
            rs.append(r)
        k = np.pad(np.array(rs), smooth, mode="edge")
        rs = np.convolve(k, np.ones(2 * smooth + 1) / (2 * smooth + 1), "valid")
        pts = [(cx + (r - 1) * math.cos(a0 + (a1 - a0) * i / (n - 1)), round(y0 + (y1 - y0) * i / (n - 1)), cz + (r - 1) * math.sin(a0 + (a1 - a0) * i / (n - 1))) for i, r in enumerate(rs)]
        self.ledge(pts, floor, width, room, support)
        return pts

    def ledge(self, pts, floor, width=2.4, room=6, support="stone", deep=9):
        """Cuts (or props up) a walkable strip through points, each at most one step above the last."""
        w = math.ceil(width)
        for x, y, z in pts:
            for dx in range(-w, w + 1):
                for dz in range(-w, w + 1):
                    if math.hypot(dx, dz) > width: continue
                    X, Z = round(x + dx), round(z + dz)
                    for yy in range(max(self.y0, y - deep + int(2 * math.hypot(dx, dz))), y):
                        if not self.solid(X, yy, Z): self.set(X, yy, Z, support)
                    self.set(X, y, Z, floor)
                    for yy in range(y + 1, y + room + 1): self.set(X, yy, Z, "air")
                    self.ground[X, Z] = y

    def pad(self, x, z, r, y, floor, support="stone", room=12, deep=14):
        """A round level place cut into a slope."""
        self.ledge([(x, y, z)], floor, r, room, support, deep)

    def stamp(self, cx, cy, cz, mask, ids, only=None):
        """Puts a small (y, z, x) shape round a middle; only: 'free' leaves what is built there alone, 'solid' only repaints."""
        cx, cy, cz = round(cx), round(cy), round(cz)
        r = [n // 2 for n in mask.shape]
        lo = [cy - r[0] - self.y0, cz - r[1] + self.hz, cx - r[2] + self.hx]
        a = [max(0, -v) for v in lo]
        b = [min(mask.shape[i], self.a.shape[i] - lo[i]) for i in range(3)]
        if any(b[i] <= a[i] for i in range(3)): return
        cut = tuple(slice(a[i], b[i]) for i in range(3))
        to = self.a[tuple(slice(lo[i] + a[i], lo[i] + b[i]) for i in range(3))]
        m = mask[cut]
        if only == "free": m = m & (to <= AIR)
        if only == "solid": m = m & (to > AIR)
        to[m] = (ids[cut] if isinstance(ids, np.ndarray) else ids)[m] if isinstance(ids, np.ndarray) else ids

    def blob(self, cx, cy, cz, r, blocks, squash=.75, rough=.3, hollow=False, only="free"):
        """A lumpy ball: leaves, boulders, clouds, smoke."""
        blocks = blocks if isinstance(blocks, (list, tuple)) else (blocks,)
        g = np.random.default_rng(self.r.randrange(1 << 30))
        R = math.ceil(r * (1 + rough)) + 1
        v = np.arange(-R, R + 1, dtype=float)
        Y, Z, X = np.meshgrid(v, v, v, indexing="ij")
        n = sum(np.sin((X * a + Y * b + Z * c) / r * 2.4 + p) for a, b, c, p in g.uniform(-1.6, 1.6, (5, 4)) * (1, 1, 1, 2)) / 3
        d = np.sqrt(X * X + Z * Z + (Y / squash) ** 2) / r + rough * n + g.random(X.shape) * .16
        m = d < 1
        if hollow: m &= d > 1 - 2.6 / r
        q = np.clip(((Y / r / squash + 1) / 2 + n * .25 + (g.random(X.shape) - .5) * .5) * len(blocks), 0, len(blocks) - 1).astype(int)
        self.stamp(cx, cy, cz, m, np.array([self.id(b) for b in blocks], np.uint8)[q], only)

    def curve(self, pts, b, r0=1.0, r1=None, only=None, step=.6):
        """A smooth pipe, root, branch or bone through points, thinning from r0 to r1."""
        r1 = r0 if r1 is None else r1
        P = [np.array(p, float) for p in (pts[0], *pts, pts[-1])]
        total = sum(np.linalg.norm(b_ - a_) for a_, b_ in zip(pts and P[1:-2], P[2:-1])) or 1
        done, out = 0, []
        for i in range(1, len(P) - 2):
            L = np.linalg.norm(P[i + 1] - P[i])
            n = max(2, int(L / step))
            for k in range(n + (i == len(P) - 3)):
                t = k / n
                p = .5 * (2 * P[i] + (P[i + 1] - P[i - 1]) * t + (2 * P[i - 1] - 5 * P[i] + 4 * P[i + 1] - P[i + 2]) * t * t + (3 * P[i] - P[i - 1] - 3 * P[i + 1] + P[i + 2]) * t ** 3)
                r = r0 + (r1 - r0) * (done + L * t) / total
                out.append(tuple(p))
                if r < .75:
                    if only != "free" or not self.solid(*p): self.set(*p, b)
                else:
                    R = math.ceil(r)
                    v = np.arange(-R, R + 1)
                    Y, Z, X = np.meshgrid(v, v, v, indexing="ij")
                    m = X * X + Y * Y + Z * Z <= r * r + .3
                    ids = np.array([self.id(b) for _ in range(m.size)], np.uint8).reshape(m.shape) if isinstance(b, (list, tuple)) else self.id(b)
                    self.stamp(*p, m, ids, only)
            done += L
        return out

    LEAF = {"oak": ("oak_leaves", "oak_leaves", "azalea_leaves"), "dark_oak": ("dark_oak_leaves", "dark_oak_leaves", "spruce_leaves"),
            "cherry": ("cherry_leaves",), "birch": ("birch_leaves", "azalea_leaves"), "jungle": ("jungle_leaves", "jungle_leaves", "oak_leaves"),
            "mangrove": ("mangrove_leaves", "oak_leaves"), "acacia": ("acacia_leaves",), "azalea": ("azalea_leaves", "flowering_azalea_leaves"), "dead": ()}

    def bigtree(self, x, z, kind="oak", h=14, spread=6, thick=1.2, y=None, vines=0.0, wood=None):
        """A tree with roots, a bent trunk, real branches and a crown of leaf clouds."""
        r, y = self.r, self.g(x, z) if y is None else y
        log = wood or {"azalea": "oak_wood", "dead": "dark_oak_wood"}.get(kind, f"{kind}_wood")
        leaves = [f"{q}[persistent=true]" for q in self.LEAF[kind]]
        lean = r.uniform(0, 6.28)
        tip = (x + math.cos(lean) * h * .16, y + h, z + math.sin(lean) * h * .16)
        mid = (x - math.cos(lean) * h * .05, y + h * .5, z - math.sin(lean) * h * .05)
        for i in range(5):
            a = lean + i * 1.257 + r.uniform(-.3, .3)
            q = thick + (1.6 + r.random() * 1.4) * min(1, thick - .3)
            self.curve([(x, y + 2.5, z), (x + q * .6 * math.cos(a), y + 1.2, z + q * .6 * math.sin(a)), (x + q * math.cos(a), max(y - 3, self.g(x + q * math.cos(a), z + q * math.sin(a), y)) - .4, z + q * math.sin(a))], log, thick * .6, .4)
        clouds = [(tip, spread * .62)]
        for i in range(max(4, int(spread * .9))):
            a, up = lean + i * 2.4 + r.uniform(-.4, .4), r.uniform(.5, .88)
            q = spread * r.uniform(.6, .95) * (1.25 - up * .5)
            s = [mid[k] + (tip[k] - mid[k]) * (up - .5) * 2 for k in range(3)]
            e = (s[0] + q * math.cos(a), s[1] + q * .42, s[2] + q * math.sin(a))
            self.curve([s, ((s[0] + e[0]) / 2, s[1] + q * .1, (s[2] + e[2]) / 2), e], log, max(.5, thick * .55), .4)
            clouds.append((e, spread * r.uniform(.4, .56)))
        self.curve([(x, y, z), mid, tip], log, thick, max(.5, thick * .5))
        if leaves:
            for p, q in clouds: self.blob(p[0], p[1] + q * .25, p[2], max(2.3, q), leaves, .8 if spread < 5 else .68, .22)
        if vines:
            for p, q in clouds:
                for _ in range(int(q * 6 * vines)):
                    a = r.uniform(0, 6.28)
                    vx, vz, vy = round(p[0] + q * .8 * math.cos(a)), round(p[2] + q * .8 * math.sin(a)), round(p[1])
                    while self.solid(vx, vy, vz) and vy > p[1] - 6: vy -= 1
                    if self.get(vx, vy + 1, vz).split("[")[0].endswith("leaves"):
                        for k in range(r.randint(2, 6)):
                            if self.get(vx, vy - k, vz) != "air": break
                            self.set(vx, vy - k, vz, leaves[0])

    def fir(self, x, z, h=16, kind="spruce", snow=False, y=None):
        """A tall conifer with drooping tiers."""
        y = self.g(x, z) if y is None else y
        leaf, R = self.id(f"{kind}_leaves[persistent=true]"), h * .27
        for i in range(2, h + 1):
            t = (i - 2) / (h - 2)
            q = R * (1 - t) ** .85 * (1 - .45 * ((i % 3) / 2)) + .5
            v = np.arange(-math.ceil(q), math.ceil(q) + 1)
            Z, X = np.meshgrid(v, v, indexing="ij")
            m = (np.hypot(X, Z) + np.random.default_rng(self.r.randrange(1 << 30)).random(X.shape) * .7 <= q + .2)[None]
            self.stamp(x, y + i, z, m, leaf, "free")
            if snow and i % 3 == 0: self.stamp(x, y + i + 1, z, m & (self.r.random() < .95), self.id("snow[layers=1]"), "free")
        self.box(x, y + 1, z, x, y + h - 1, z, f"{kind}_log"), self.set(x, y + h + 1, z, f"{kind}_leaves[persistent=true]")
        if h > 18: [self.box(x + a, y - 1, z + b, x + a, y + h // 2, z + b, f"{kind}_log") for a, b in ((1, 0), (0, 1), (1, 1))]

    def palm(self, x, z, h=9, y=None):
        y, a = self.g(x, z) if y is None else y, self.r.uniform(0, 6.28)
        tip = (x + 3.2 * math.cos(a), y + h, z + 3.2 * math.sin(a))
        self.curve([(x, y - 1, z), (x + .6 * math.cos(a), y + h * .55, z + .6 * math.sin(a)), tip], "stripped_jungle_wood", .9, .5)
        for i in range(9):
            b, q = i * .698 + a, 4.6 + (i % 2)
            self.curve([tip, (tip[0] + q * .5 * math.cos(b), tip[1] + 1.8, tip[2] + q * .5 * math.sin(b)), (tip[0] + q * math.cos(b), tip[1] - 1.4 - i % 2, tip[2] + q * math.sin(b))], "jungle_leaves[persistent=true]", .5, .5, "free")
        for d in ((1, 0), (-1, 0), (0, 1)): self.set(tip[0] + d[0], tip[1] - 1, tip[2] + d[1], "brown_terracotta")

    def free_ground(self, x, z, r=1):
        """Open, fairly flat ground with nothing built on it."""
        y = self.g(x, z, None)
        return y is not None and y > 1 and all(abs(self.g(x + a, z + b, -9) - y) <= 2 and not self.solid(x + a, max(y, self.g(x + a, z + b, -9)) + 1, z + b) for a in (-r, 0, r) for b in (-r, 0, r))

    def grove(self, n, make, gap=6, keep=(), where=None, r=2, on=("grass_block", "podzol", "moss_block", "coarse_dirt", "snow_block", "mycelium", "rooted_dirt", "grass_block[snowy=true]", "mud", "sand")):
        """Up to n trees, each apart from the others and from the (x, z, radius) circles in keep."""
        spots = sorted(p for p, h in self.ground.items() if h > 1 and self.get(p[0], h, p[1]) in on and (where is None or where(*p)))
        self.r.shuffle(spots)
        out = []
        for x, z in spots:
            if len(out) >= n: break
            if any(math.hypot(x - a, z - b) < c for a, b, c in keep) or any(math.hypot(x - a, z - b) < gap for a, b in out) or not self.free_ground(x, z, r): continue
            out.append((x, z))
        for x, z in out: make(x, z)
        return out

    def garden(self, flowers=("poppy", "dandelion", "oxeye_daisy"), much=.5, seed=3, on=("grass_block", "moss_block", "podzol"), tall=True, bush=("azalea_leaves", "oak_leaves")):
        """Grass and flowers in drifts, with low bushes between."""
        n, m, r = self.fbm(11, seed + 60, 2), self.fbm(17, seed + 61, 2), self.r
        for (x, z), h in sorted(self.ground.items()):
            if h < 1 or self.get(x, h, z) not in on or self.get(x, h + 1, z) != "air" or r.random() > much: continue
            q, w = n[z + self.hz, x + self.hx], m[z + self.hz, x + self.hx]
            if q > .35 and r.random() < .6: self.set(x, h + 1, z, flowers[int((w + 1) * 5) % len(flowers)] if r.random() < .8 else r.choice(flowers))
            elif w < -.55 and bush and r.random() < .5: self.set(x, h + 1, z, r.choice(bush) + "[persistent=true]")
            elif tall and r.random() < .07 and self.get(x, h + 2, z) == "air": self.set(x, h + 1, z, "tall_grass[half=lower]"), self.set(x, h + 2, z, "tall_grass[half=upper]")
            elif r.random() < .75: self.set(x, h + 1, z, "short_grass" if r.random() < .7 else "fern")

    def boulders(self, n, blocks=("stone", "andesite", "mossy_cobblestone"), size=(1.4, 3.2), keep=()):
        self.grove(n, lambda x, z: self.blob(x, self.g(x, z) + .5, z, self.r.uniform(*size), blocks, .8, .25), 9, keep, on=("grass_block", "podzol", "moss_block", "coarse_dirt", "sand", "gravel", "snow_block", "stone"))

    # ---- buildings with depth ----
    def pitched(self, x0, z0, x1, z1, y, stair, block, trim=None, axis="x", over=2, gable=None, steep=False):
        """A roof with a darker edge along the gables, deep eaves, and (steep) two blocks up for each one in."""
        trim = trim or (stair, block)
        put = (lambda a, h, b, v: self.set(a, h, b, v)) if axis == "x" else (lambda a, h, b, v: self.set(b, h, a, v))
        a0, a1, b0, b1 = (x0, x1, z0, z1) if axis == "x" else (z0, z1, x0, x1)
        lo, hi = ("south", "north") if axis == "x" else ("east", "west")
        i, h = 0, y - over * (2 if steep else 1) + (1 if steep else 0)
        while b0 - over + i <= b1 + over - i:
            l, r = b0 - over + i, b1 + over - i
            for a in range(a0 - over, a1 + over + 1):
                st, bl = trim if a in (a0 - over, a1 + over) or i == 0 else (stair, block)
                if l == r: put(a, h, l, bl), put(a, h + 1, l, bl) if steep else None
                else:
                    put(a, h, l, f"{st}[facing={lo}]"), put(a, h, r, f"{st}[facing={hi}]")
                    if steep:
                        put(a, h, l, bl), put(a, h, r, bl)
                        put(a, h + 1, l, f"{st}[facing={lo}]"), put(a, h + 1, r, f"{st}[facing={hi}]")
            if gable:
                for a in (a0, a1):
                    for b in range(max(l + 1, b0), min(r - 1, b1) + 1):
                        for q in range(2 if steep else 1): put(a, h + q, b, gable) if h + q >= y else None
            i, h = i + 1, h + (2 if steep else 1)
        for a in (a0 - over, a1 + over): put(a, h, (b0 + b1) // 2, trim[1])
        return h

    def cottage(self, x0, z0, x1, z1, y, floors=2, wall="white_terracotta", post="dark_oak_log", stair="dark_oak_stairs", ridge="dark_oak_planks", trim=("spruce_stairs", "spruce_planks"),
                floor="oak_planks", base=("cobblestone", "stone_bricks", "mossy_cobblestone"), door="s", axis="x", glass="glass_pane", shutter="spruce_trapdoor", steep=True, chimney=True, high=4, flowers=True, jetty=True):
        """A timber-framed town house: stone foot, each floor leaning out over the last, shutters, flower boxes, a steep roof."""
        self.box(x0 - 1, y - 2, z0 - 1, x1 + 1, y - 1, z1 + 1, base), self.box(x0, y, z0, x1, y, z1, floor)
        out, f = ((0, -1), (0, 1), (-1, 0), (1, 0)), y
        X0, Z0, X1, Z1 = x0, z0, x1, z1
        for k in range(floors):
            if k == 1 and jetty:
                X0, Z0, X1, Z1 = x0 - 1, z0 - 1, x1 + 1, z1 + 1
            self.box(X0, f + 1, Z0, X1, f + high, Z1, "air")
            if k: self.box(X0, f, Z0, X1, f, Z1, floor), self.walls(X0, f, Z0, X1, f, Z1, post + "[axis=x]"), self.box(x1 - 2, f, z0 + 1, x1 - 1, f, z0 + 1, "air")
            self.walls(X0, f + 1, Z0, X1, f + high, Z1, wall if k or floors == 1 else base if floors > 2 else wall)
            for side, (dx, dz) in zip("nswe", out):
                long = X1 - X0 if side in "ns" else Z1 - Z0
                for u in range(long + 1):
                    px, pz = (X0 + u, Z0 if side == "n" else Z1) if side in "ns" else (X0 if side == "w" else X1, Z0 + u)
                    if u in (0, long): self.box(px, f + 1, pz, px, f + high, pz, post)
                    elif u % 5 == 0 and long - u > 2: self.box(px, f + 1, pz, px, f + high, pz, post)
                    elif u % 5 in (2, 3) and long - u > 1 and not (k == 0 and side in door and abs(u - long // 2) < 3):
                        self.box(px, f + 2, pz, px, f + 3, pz, glass)
                        face = {"n": "north", "s": "south", "w": "west", "e": "east"}[side]
                        if flowers and u % 5 == 2:
                            for q in (0, 1):
                                ax, az = (q, 0) if side in "ns" else (0, q)
                                if not self.solid(px + dx + ax, f + 1, pz + dz + az): self.set(px + dx + ax, f + 1, pz + dz + az, ("flowering_azalea_leaves[persistent=true]", "azalea_leaves[persistent=true]"))
                        if shutter:
                            for q in (-1 if u % 5 == 2 else 1,):
                                ax, az = (q, 0) if side in "ns" else (0, q)
                                for h in (2, 3): self.set(px + dx + ax, f + h, pz + dz + az, f"{shutter}[facing={face},open=true]") if not self.solid(px + dx + ax, f + h, pz + dz + az) else None
            mx, mz = (x0 + x1) // 2, (z0 + z1) // 2
            self.set(mx, f + high, mz, "lantern[hanging=true]")
            f += high + 1
        self.walls(X0, f, Z0, X1, f, Z1, post + "[axis=x]"), self.box(X0 + 1, f, Z0 + 1, X1 - 1, f, Z1 - 1, floor)
        top = self.pitched(X0, Z0, X1, Z1, f + 1, stair, ridge, trim, axis, 1, wall, steep)
        for d in door:
            dx, dz = dict(zip("nswe", out))[d]
            cx, cz = (mx, z0 if d == "n" else z1) if d in "ns" else (x0 if d == "w" else x1, mz)
            for q in (-1, 0, 1, 2):
                px, pz = (cx + q, cz) if d in "ns" else (cx, cz + q)
                if q in (0, 1):
                    self.box(px, y + 1, pz, px, y + 3, pz, "air"), self.set(px, y, pz, floor)
                    self.set(px + dx, y, pz + dz, base) if self.g(px + dx, pz + dz, y) < y or not self.solid(px + dx, y, pz + dz) else None
                    self.box(px + dx, y + 1, pz + dz, px + dx, y + 3, pz + dz, "air")
                    self.set(px + dx, y + 4, pz + dz, trim[1].replace("planks", "slab").replace("bricks", "brick_slab"))
                else: self.box(px, y + 1, pz, px, y + 4, pz, post), self.set(px + dx, y + 3, pz + dz, "air"), self.set(px + dx, y + 4, pz + dz, trim[1]), self.set(px + dx, y + 3, pz + dz, "lantern[hanging=true]")
        for yy in range(y + 1, y + (high + 1) * (floors - 1) + 1): self.set(x1 - 1, yy, z0 + 1, "ladder[facing=south]")
        if chimney:
            cx, cz = (x0 + 1, z0 + 2) if axis == "z" else (x0 + 2, z0 + 1)
            self.box(cx, y + 1, cz, cx + 1, top + 1, cz + 1, ("bricks", "bricks", "granite")), self.walls(cx - 1, top + 1, cz - 1, cx + 2, top + 1, cz + 2, "brick_slab")
            self.set(cx, top + 2, cz, "campfire[lit=true]"), self.set(cx + 1, top + 2, cz + 1, "campfire[lit=true]"), self.set(cx, y + 1, cz + 2, "furnace[facing=south,lit=true]")
        return top

    def tower(self, x, z, r, y0, y1, wall, trim, roof, roof_h=0, glass="yellow_stained_glass", floor="spruce_planks", flare=2, every=9, finial="lightning_rod", spike=1.2, inside=True):
        """A round tower: spreading foot, bands, lit slit windows, a jutting top and a curved pointed roof."""
        for y in range(y0, y1 + 1):
            q = r + flare * max(0, 1 - (y - y0) / 5) ** 1.5
            self.disc(x, y, z, q, wall, r - 1.6 if inside else -1)
            if inside: self.disc(x, y, z, r - 1.6, "air" if (y - y0) % every else floor)
            if (y - y0) % every == every - 1: self.disc(x, y, z, r + .9, trim, r - 1.2)
        for y in range(y0 + 4, y1 - 3, every):
            for i in range(max(4, int(r))):
                a = i * 6.283 / max(4, int(r)) + y
                for yy in range(3):
                    for q in (0, .8, 1.5):
                        px, pz = x + (r - q) * math.cos(a), z + (r - q) * math.sin(a)
                        if self.solid(px, y + yy, pz): self.set(px, y + yy, pz, glass if q else "air")
        for k in range(3): self.disc(x, y1 + k - 1, z, r + .6 + k * .7, trim if k == 2 else wall, r - 1.6)
        for i in range(int(6.3 * (r + 2))):
            a = i / (r + 2)
            if i % 2: self.set(x + (r + 2) * math.cos(a), y1 + 2, z + (r + 2) * math.sin(a), trim)
        if roof_h:
            for i in range(roof_h + 1):
                q = (r + 2.6) * (1 - i / roof_h) ** spike
                self.disc(x, y1 + 2 + i, z, max(.4, q), roof[i % len(roof)] if isinstance(roof, tuple) else roof, q - 1.9)
            self.set(x, y1 + roof_h + 3, z, "gold_block"), self.set(x, y1 + roof_h + 4, z, finial)

    def lamp(self, x, z, h=4, y=None, wood="dark_oak_fence", foot="stone_bricks"):
        """A street lamp with two hanging lanterns."""
        y = self.g(x, z) if y is None else y
        self.set(x, y + 1, z, foot), self.box(x, y + 2, z, x, y + h + 1, z, wood)
        for q in (-1, 1): self.set(x + q, y + h + 1, z, wood), self.set(x + q, y + h, z, "lantern[hanging=true]")

    def flag(self, x, y, z, h=10, colour="red", length=6, pole="spruce_fence"):
        self.box(x, y, z, x, y + h, z, pole), self.set(x, y + h + 1, z, "gold_block")
        for i in range(1, length + 1):
            for j in range(4 - i * 3 // (length + 1)): self.set(x + i, y + h - j - (1 if 2 < i % 6 < 5 else 0), z + round(math.sin(i * .8)), f"{colour}_wool")

    def boat(self, x, z, y=1, sail="white", big=1.0):
        """A small sailing boat lying at anchor."""
        if LAND: return
        L = round(6 * big)
        for i in range(-L, L + 1):
            w = 2.4 * big * (1 - (i / (L + .6)) ** 2) ** .6
            for j in range(-3, 4):
                if abs(j) <= w: self.set(x + j, y - 1, z + i, "spruce_planks"), self.set(x + j, y, z + i, "dark_oak_planks" if abs(j) > w - 1 or abs(i) >= L - 1 else "air")
        self.box(x, y, z, x, y + round(11 * big), z, "spruce_log")
        for j in range(round(8 * big)):
            for i in range(-round((8 * big - j) * .5), round((8 * big - j) * .6) + 1): self.set(x + (1 if abs(i) < 3 and j < 5 else 0), y + 3 + j, z + i, f"{sail}_wool")

    # ---- quests ----
    def place(self, pid, x, y, z, r):
        self.places[pid] = (round(x), round(y), round(z), r)

    def person(self, pid, x, y, z, yaw=0):
        """yaw 0 looks south (+z), 90 west, 180 north, -90 east."""
        self.people[pid] = (round(x), round(y), round(z), round(yaw))

    def check(self):
        """Every spot must be standable: solid under it, two free blocks to stand in."""
        bad = []
        for x, y, z, *_ in [*self.places.values(), *self.people.values()]:    # nobody stands in a flower bed
            for h in (y, y + 1):
                if self._kind(self.get(x, h, z)) == 1 or self.get(x, h, z).split("[")[0].endswith("azalea_leaves"): self.set(x, h, z, "air")
        for pid, (x, y, z, *_) in {**self.places, **self.people}.items():
            passable = lambda n: n == "air" or n.startswith("light[") or n == "" and y > 0 or n.split("[")[0] in ("snow", "short_grass", "fern", "rail", "red_carpet", "purple_carpet", "poppy")
            if not self.solid(x, y - 1, z) or not passable(self.get(x, y, z)) or not passable(self.get(x, y + 1, z)):
                bad.append(f"{self.name}/{pid} at {x},{y},{z}: under={self.get(x, y - 1, z)} feet={self.get(x, y, z)} head={self.get(x, y + 1, z)}")
        return bad + self.cut_off()

    def cut_off(self):
        """Every spot must be reachable on foot from the water, or from the land round it (one block up at a time, ladders, falls of up to three)."""
        kind = np.array([self._kind(b) for b in self.pal], np.uint8)[self.a]      # 0 solid, 1 open, 2 climbable or water
        k = -self.y0
        up = getattr(self, "street", 0)                                             # how high the ground round it is
        kind[:k + 1 + up][self.a[:k + 1 + up] == KEEP] = 0 if LAND else 2                      # the ground, or the sea
        ny, nz, nx = kind.shape

        def free(x, y, z): return 0 <= x < nx and 0 <= z < nz and (y >= ny or y >= 0 and kind[y, z, x] > 0)

        def stand(x, y, z): return free(x, y, z) and free(x, y + 1, z) and (y < ny and kind[y, z, x] == 2 or 0 < y <= ny and kind[y - 1, z, x] == 0)
        if LAND: todo = [(x, k + 1 + up, z) for z in range(nz) for x in range(nx) if self.a[k + up, z, x] == KEEP and stand(x, k + 1 + up, z)]
        else: todo = [(x, k, z) for z in range(nz) for x in range(nx) if kind[k, z, x] == 2]
        seen = set(todo)
        while todo:
            x, y, z = todo.pop()
            steps = [(x, y + 1, z), (x, y - 1, z)] if y < ny and kind[y, z, x] == 2 or y > 0 and kind[y - 1, z, x] == 2 else []
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                steps += [(x + dx, y + d, z + dz) for d in (1, 0, -1, -2, -3)]
            for q in steps:
                if q not in seen and q[1] < ny and stand(*q) and (q[1] <= y or free(x, y + 2, z)) and all(free(q[0], h, q[2]) for h in range(q[1], y + 2)):
                    seen.add(q), todo.append(q)
        self.reached = {(x - self.hx, y - k, z - self.hz) for x, y, z in seen}
        return [f"{self.name}/{pid} at {x},{y},{z}: cannot be walked to" for pid, (x, y, z, *_) in {**self.places, **self.people}.items()
                if (x + self.hx, y + k, z + self.hz) not in seen]

    @staticmethod
    def _kind(b):
        n = b.replace("minecraft:", "").split("[")[0]
        if n in ("water", "ladder", "vine", "scaffolding", "bubble_column", "seagrass", "kelp", "kelp_plant") or n.endswith(("_coral", "_coral_fan")): return 2
        soft = ("", "air", "snow", "short_grass", "tall_grass", "fern", "large_fern", "rail", "powered_rail", "torch", "dead_bush", "poppy", "dandelion", "allium", "azure_bluet", "cornflower", "lily_of_the_valley", "seagrass", "kelp", "kelp_plant", "sweet_berry_bush", "glow_lichen", "peony", "lilac", "rose_bush", "sunflower", "nether_sprouts", "warped_roots", "crimson_roots")
        return int(n in soft or n == "light" or n.endswith(("_carpet", "torch", "_petals", "_tulip", "_door", "_sign", "_button", "pressure_plate", "_daisy", "_orchid", "_banner")))

    def data(self):
        # a waterfall is one spring at the lip with falling water under it, so it stays a waterfall when the game updates it
        if "minecraft:water" in self.idx:
            k = 1 - self.y0
            wet, dry = self.a == self.idx["minecraft:water"], np.pad(self.a, ((0, 0), (1, 1), (1, 1)), constant_values=AIR) <= AIR
            side = dry[:, :-2, 1:-1] | dry[:, 2:, 1:-1] | dry[:, 1:-1, :-2] | dry[:, 1:-1, 2:]
            fall = np.zeros_like(wet)
            fall[k:-1] = wet[k:-1] & wet[k + 1:] & side[k:-1]
            if fall.any(): self.a[fall] = self.id("water[level=8]")
        # trim empty sides so the file and the area it touches are no bigger than the build
        ys, zs, xs = np.where(self.a > 0)
        lo = (xs.min(), ys.min(), zs.min())
        cut = self.a[ys.min():ys.max() + 1, zs.min():zs.max() + 1, xs.min():xs.max() + 1]
        off = [int(lo[0]) - self.hx, int(lo[1]) + self.y0, int(lo[2]) - self.hz]
        return off, cut

    # ---- light ----

    LAMPS = dict(lantern=15, soul_lantern=10, sea_lantern=15, glowstone=15, shroomlight=15, ochre_froglight=15, verdant_froglight=15, pearlescent_froglight=15,
                 jack_o_lantern=15, beacon=15, end_rod=14, torch=14, wall_torch=14, soul_torch=10, soul_wall_torch=10, light=14, campfire=15, soul_campfire=10,
                 lava=15, fire=15, soul_fire=10, magma_block=3, crying_obsidian=10, amethyst_cluster=5, end_portal_frame=1, conduit=15)
    #: Parts of names of blocks that light goes through. "stained_glass" and "leaves" too, but not "tinted".
    THIN = ("air", "light", "lantern", "glass", "pane", "chain", "stairs", "slab", "wall", "carpet", "rod", "torch", "fence", "bars", "sign", "banner", "water", "lever",
            "leaves", "door", "ladder", "rail", "candle", "campfire", "fire", "flower", "grass", "fern", "vine", "sapling", "cluster", "bud", "button", "plate", "head", "skull",
            "chest", "lectern", "anvil", "cauldron", "pot", "snow", "scaffolding", "cobweb", "tulip", "poppy", "azalea", "roots", "kelp", "seagrass", "coral", "petals")
    THICK = ("grass_block", "snow_block", "light_blue_c", "light_gray_c", "light_blue_t", "light_gray_t", "light_blue_w", "light_gray_w", "sandstone", "glowstone", "redstone_block", "coral_block",
             "tinted", "dripstone_block", "powder_snow", "end_stone_bricks", "froglight")

    def light(self, least=8, sky=True):
        """Puts light nobody can see wherever somebody could stand in the dark (Evan: "add invisible lights to dark places so we can see").
        What the sky lights by day counts as bright unless ``sky`` is false."""
        names = [n.split("[")[0].replace("minecraft:", "") for n in self.pal]
        def cells(test, kind=bool): return np.array([kind(test(n)) if i else kind(0) for i, n in enumerate(names)])[self.a]
        clear = cells(lambda n: any(t in n for t in self.THIN) and not any(t in n for t in self.THICK))
        air = cells(lambda n: n == "air")
        floor = cells(lambda n: n not in ("air", "water", "light", "chain", "lava"))
        glow = np.array([0] + [15 if "lit=true" in self.pal[i] and "candle" not in n else self.LAMPS.get(n, 0) for i, n in enumerate(names) if i], np.int8)[self.a]
        feet = np.zeros_like(air)
        feet[1:-1] = air[1:-1] & air[2:] & floor[:-2]
        if sky:
            keep = self.a == 0
            wet = cells(lambda n: n == "water")
            seen = np.logical_and.accumulate((keep | clear & ~wet)[::-1], 0)[::-1]
            if self.y0 <= 0: seen[:1 - self.y0] &= ~keep[:1 - self.y0]             # that is the ground, or the sea
            glow = np.maximum(glow, np.where(seen, 15, 0)).astype(np.int8)
        def spread(l, c):
            while True:
                best = l.copy()
                for ax in range(3):
                    m, b, o = np.moveaxis(l, ax, 0), np.moveaxis(best, ax, 0), np.moveaxis(c, ax, 0)
                    b[1:] = np.maximum(b[1:], np.where(o[1:], m[:-1] - 1, 0)); b[:-1] = np.maximum(b[:-1], np.where(o[:-1], m[1:] - 1, 0))
                if (best == l).all(): return
                l[:] = best
        spread(glow, clear)
        lamp, n = None, 0
        todo = np.argwhere(feet & (glow < least))
        for y, z, x in todo[np.lexsort((todo[:, 2], todo[:, 1], todo[:, 2] // 7, todo[:, 1] // 7, todo[:, 0]))] if todo.size else ():
            if glow[y, z, x] >= least: continue
            for d in (2, 1, 0, None):                                        # rather in the open than in the corner
                c = (y, z, x) if d is None else (y + 1, min(z + d, self.a.shape[1] - 1), min(x + d, self.a.shape[2] - 1))
                if not air[c]: continue
                if lamp is None: lamp = self.id("light[level=14]")
                self.a[c], air[c], glow[c], n = lamp, False, 14, n + 1
                box = tuple(slice(max(0, v - 14), v + 15) for v in c)
                spread(glow[box], clear[box])
                if glow[y, z, x] >= least: break
        return n

    def save(self, folder):
        if not self.lit: self.light()
        off, cut = self.data()
        root = {"size": [cut.shape[2], cut.shape[0], cut.shape[1]], "origin": off, "palette": self.pal, "blocks": cut.tobytes()}
        (folder / f"{self.name}.nbt").write_bytes(gzip.compress(b"\x0a\0\0" + nbt(root)[1], 9, mtime=0))
        return {"title": self.title, "blocks": int((cut > 1).sum()), "size": [int(cut.shape[2]), int(cut.shape[0]), int(cut.shape[1])],
                "origin": off,
                "places": {k: list(v) for k, v in self.places.items()}, "people": {k: list(v) for k, v in self.people.items()}}
