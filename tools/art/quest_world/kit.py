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

    # ---- land ----
    def noise(self, scale, seed):
        r = random.Random(seed)
        w = [(r.uniform(.6, 1.4) / scale, r.uniform(0, 6.28), r.uniform(0, 6.28)) for _ in range(5)]
        return lambda x, z: sum(math.sin((x * math.cos(a) + z * math.sin(a)) * f * 6.28 + p) for f, a, p in w) / 5

    def land(self, height, top="grass_block", under="dirt", rock=("stone", "stone", "andesite", "tuff"), beach="sand"):
        """Solid ground: height(x, z) gives the y people stand on, or None for open water."""
        hs = {(x, z): h for z in range(-self.hz, self.hz + 1) for x in range(-self.hx, self.hx + 1) if (h := height(x, z)) is not None}
        hs = {p: min(round(h), self.top) for p, h in hs.items()}
        # low shores step down to the waterline, so a swimmer can walk out of the sea
        for step in (0, 1):
            wet = {p for p, h in hs.items() if step < h <= step + 2 and any(hs.get((p[0] + dx, p[1] + dz), -9) < step for dx in (-1, 0, 1) for dz in (-1, 0, 1))}
            hs.update({p: step for p in wet})
        for (x, z), h in hs.items():
            low = h <= 0
            for y in range(self.y0, h + 1):
                self.set(x, y, z, (beach if h <= 1 and beach else (top(x, h, z) if callable(top) else top) if y == h else
                                   under if y >= h - 2 else rock) if not low else (beach or rock) if y >= h - 1 else rock)
            if h >= 0:
                self.ground[x, z] = h
                for y in range(h + 1, self.top + 1):
                    if self.get(x, y, z) == "": self.set(x, y, z, "air")

    def island(self, radius, height=2.0, rough=.18, seed=0, hills=0.0, **mats):
        """A round islet with a beach; the slope runs down to the seabed so nothing floats."""
        n, m = self.noise(radius * 1.1, seed + 11), self.noise(18, seed + 12)

        def h(x, z):
            d = math.hypot(x, z) / (radius * (1 + rough * n(x, z)))
            if d > 1.45: return None
            if d > 1: return -(d - 1) / .45 * (-self.y0) - .6
            return min(height, .6 + (1 - d) * 14) + hills * max(0, m(x, z)) * min(1, (1 - d) * 4)
        self.land(h, **mats)
        return h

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
    def roof(self, x0, z0, x1, z1, y, stair, block, axis="x", over=1, gable=None):
        """A pitched stair roof whose ridge runs along {axis}."""
        if axis == "x":
            half = (z1 - z0) / 2
            for i in range(int(half) + 1 + over):
                for x in range(x0 - over, x1 + over + 1):
                    a, b = z0 - over + i, z1 + over - i
                    if a > b: break
                    if a == b: self.set(x, y + i, a, block)
                    else: self.set(x, y + i, a, f"{stair}[facing=south]"), self.set(x, y + i, b, f"{stair}[facing=north]")
                if gable and z0 - over + i + 1 <= z1 + over - i - 1:
                    for x in (x0, x1): self.box(x, y + i, z0 - over + i + 1, x, y + i, z1 + over - i - 1, gable)
        else:
            half = (x1 - x0) / 2
            for i in range(int(half) + 1 + over):
                for z in range(z0 - over, z1 + over + 1):
                    a, b = x0 - over + i, x1 + over - i
                    if a > b: break
                    if a == b: self.set(a, y + i, z, block)
                    else: self.set(a, y + i, z, f"{stair}[facing=east]"), self.set(b, y + i, z, f"{stair}[facing=west]")
                if gable and x0 - over + i + 1 <= x1 + over - i - 1:
                    for z in (z0, z1): self.box(x0 - over + i + 1, y + i, z, x1 + over - i - 1, y + i, z, gable)

    def house(self, x0, z0, x1, z1, y, h, wall="white_terracotta", post="dark_oak_log", floor="oak_planks", stair="dark_oak_stairs",
              ridge="dark_oak_planks", door="s", window="glass_pane", axis="x", light="lantern", base="stone_bricks"):
        """A timber-framed house standing on floor level y, open inside, with a two-high doorway."""
        self.box(x0, y - 1, z0, x1, y - 1, z1, base)
        self.box(x0, y, z0, x1, y, z1, floor)
        self.box(x0, y + 1, z0, x1, y + h, z1, "air")
        self.walls(x0, y + 1, z0, x1, y + h, z1, wall)
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                edge = (x in (x0, x1)) + (z in (z0, z1))
                along = x - x0 if z in (z0, z1) else z - z0
                if edge == 2 or edge == 1 and along % 5 == 0: self.box(x, y + 1, z, x, y + h, z, post)
                elif edge == 1 and along % 5 in (2, 3) and h > 2: self.box(x, y + 2, z, x, y + min(3, h - 1), z, window)
        self.walls(x0, y + h, z0, x1, y + h, z1, post)
        self.roof(x0, z0, x1, z1, y + h + 1, stair, ridge, axis, 1, wall)
        mx, mz = (x0 + x1) // 2, (z0 + z1) // 2
        for d in door:
            dx, dz = {"n": (mx, z0), "s": (mx, z1), "w": (x0, mz), "e": (x1, mz)}[d]
            wide = (0, 1)
            for i in wide:
                px, pz = (dx + i, dz) if d in "ns" else (dx, dz + i)
                self.box(px, y + 1, pz, px, y + 2, pz, "air")
                ox, oz = {"n": (0, -1), "s": (0, 1), "w": (-1, 0), "e": (1, 0)}[d]
                if not self.solid(px + ox, y, pz + oz): self.set(px + ox, y, pz + oz, base)
        for x in range(x0 + 3, x1 - 1, 6): self.set(x, y + h, mz, light + "[hanging=true]" if light == "lantern" else light)
        return mx, mz

    def tree(self, x, z, kind="oak", h=6, r=3, y=None):
        y = self.g(x, z) if y is None else y
        self.box(x, y + 1, z, x, y + h, z, f"{kind}_log")
        leaf = f"{kind}_leaves[persistent=true]"
        for dy in range(-2, 3):
            q = r - (abs(dy) if dy > 0 else 0) - (.6 if dy == -2 else 0)
            for dx in range(-r, r + 1):
                for dz in range(-r, r + 1):
                    if math.hypot(dx, dz) <= q + self.r.random() * .5 and not self.solid(x + dx, y + h + dy, z + dz):
                        self.set(x + dx, y + h + dy, z + dz, leaf)

    def pine(self, x, z, h=9, kind="spruce", snow=False, y=None):
        y = self.g(x, z) if y is None else y
        for i in range(h - 1):
            q = (1 - i / (h - 1)) * 2.8 * (1 if i % 2 == 0 else .6) + .3
            self.disc(x, y + 3 + i, z, q, f"{kind}_leaves[persistent=true]")
            if snow and i % 2 == 0:
                for dx in range(-3, 4):
                    for dz in range(-3, 4):
                        if .5 < math.hypot(dx, dz) <= q and not self.solid(x + dx, y + 4 + i, z + dz): self.set(x + dx, y + 4 + i, z + dz, "snow[layers=1]")
        self.box(x, y + 1, z, x, y + h, z, f"{kind}_log")
        self.set(x, y + h + 2, z, f"{kind}_leaves[persistent=true]")

    def scatter(self, n, b, on=("grass_block",), r=None):
        """Small plants (or anything one block high) on open ground."""
        spots = [p for p, h in self.ground.items() if self.get(p[0], h, p[1]) in on and self.get(p[0], h + 1, p[1]) == "air"
                 and (r is None or math.hypot(*p) <= r)]
        for x, z in self.r.sample(sorted(spots), min(n, len(spots))): self.set(x, self.g(x, z) + 1, z, b)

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
        for yy in range(-2, y + 1):
            if not self.solid(x, yy, z - side): self.set(x, yy, z - side, "stone_bricks" if y > 1 else "spruce_planks")
            self.set(x, yy, z, f"ladder[facing={'south' if side > 0 else 'north'},waterlogged={'true' if yy <= 0 else 'false'}]")
        self.box(x, y + 1, z, x, y + 3, z, "air")

    # ---- quests ----
    def place(self, pid, x, y, z, r):
        self.places[pid] = (x, y, z, r)

    def person(self, pid, x, y, z, yaw=0):
        """yaw 0 looks south (+z), 90 west, 180 north, -90 east."""
        self.people[pid] = (x, y, z, yaw)

    def check(self):
        """Every spot must be standable: solid under it, two free blocks to stand in."""
        bad = []
        for pid, (x, y, z, *_) in {**self.places, **self.people}.items():
            passable = lambda n: n == "air" or n == "" and y > 0 or n.split("[")[0] in ("snow", "short_grass", "fern", "rail", "red_carpet", "purple_carpet", "poppy")
            if not self.solid(x, y - 1, z) or not passable(self.get(x, y, z)) or not passable(self.get(x, y + 1, z)):
                bad.append(f"{self.name}/{pid} at {x},{y},{z}: under={self.get(x, y - 1, z)} feet={self.get(x, y, z)} head={self.get(x, y + 1, z)}")
        return bad + self.cut_off()

    def cut_off(self):
        """Every spot must be reachable on foot from the water (one block up at a time, ladders, falls of up to three)."""
        kind = np.array([self._kind(b) for b in self.pal], np.uint8)[self.a]      # 0 solid, 1 open, 2 climbable or water
        k = -self.y0
        kind[:k + 1][self.a[:k + 1] == KEEP] = 2                                     # the sea
        ny, nz, nx = kind.shape

        def free(x, y, z): return 0 <= x < nx and 0 <= z < nz and (y >= ny or y >= 0 and kind[y, z, x] > 0)

        def stand(x, y, z): return free(x, y, z) and free(x, y + 1, z) and (y < ny and kind[y, z, x] == 2 or 0 < y <= ny and kind[y - 1, z, x] == 0)
        todo = [(x, k, z) for z in range(nz) for x in range(nx) if kind[k, z, x] == 2]
        seen = set(todo)
        while todo:
            x, y, z = todo.pop()
            steps = [(x, y + 1, z), (x, y - 1, z)] if y < ny and kind[y, z, x] == 2 or y > 0 and kind[y - 1, z, x] == 2 else []
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                steps += [(x + dx, y + d, z + dz) for d in (1, 0, -1, -2, -3)]
            for q in steps:
                if q not in seen and q[1] < ny and stand(*q) and (q[1] <= y or free(x, y + 2, z)) and all(free(q[0], h, q[2]) for h in range(q[1], y + 2)):
                    seen.add(q), todo.append(q)
        return [f"{self.name}/{pid} at {x},{y},{z}: cannot be walked to" for pid, (x, y, z, *_) in {**self.places, **self.people}.items()
                if (x + self.hx, y + k, z + self.hz) not in seen]

    @staticmethod
    def _kind(b):
        n = b.replace("minecraft:", "").split("[")[0]
        if n in ("water", "ladder", "vine", "scaffolding", "bubble_column"): return 2
        soft = ("", "air", "snow", "short_grass", "fern", "rail", "torch", "dead_bush", "poppy", "dandelion", "allium", "azure_bluet", "cornflower")
        return int(n in soft or n.endswith(("_carpet", "torch", "_petals", "_tulip", "_door", "_sign", "_button", "pressure_plate", "_daisy", "_orchid", "_banner")))

    def data(self):
        # trim empty sides so the file and the area it touches are no bigger than the build
        ys, zs, xs = np.where(self.a > 0)
        lo = (xs.min(), ys.min(), zs.min())
        cut = self.a[ys.min():ys.max() + 1, zs.min():zs.max() + 1, xs.min():xs.max() + 1]
        off = [int(lo[0]) - self.hx, int(lo[1]) + self.y0, int(lo[2]) - self.hz]
        return off, cut

    def save(self, folder):
        off, cut = self.data()
        root = {"size": [cut.shape[2], cut.shape[0], cut.shape[1]], "origin": off, "palette": self.pal, "blocks": cut.tobytes()}
        (folder / f"{self.name}.nbt").write_bytes(gzip.compress(b"\x0a\0\0" + nbt(root)[1], 9, mtime=0))
        return {"title": self.title, "blocks": int((cut > 1).sum()), "size": [int(cut.shape[2]), int(cut.shape[0]), int(cut.shape[1])],
                "origin": off,
                "places": {k: list(v) for k, v in self.places.items()}, "people": {k: list(v) for k, v in self.people.items()}}
