"""The twelve Zodiac Isles (plan step S1.4). Original builds, made by code; called from make_spirit.py.

Each isle floats out from the Gate Plaza in the direction of its sign's shrine. Every isle has the same bones:

  - a return gate at the front (the side facing the plaza) with the arrival point just inside it;
  - an open lawn in the middle (the Vigil trials happen here);
  - the host's pavilion at the back, and the sign's glyph standing behind it;
  - a ring of floating stepping stones climbing round one side (the Path trials follow it);
  - eight star motes for the trials: four on the ground, four on the stones.

and its own character: wool clouds and ram's-horn curls, standing stones, twin towers, tide pools, a sun terrace,
a garden, a great balance, a stinging arch, an archery range, crags, an urn and canals, two fish ponds.

Builds are made in a local frame (u to the right, v away from the plaza) and turned to face the plaza.
"""
import math

ISLE_SIZE = 37                       # template width and depth
ISLE_F = 30                          # ground level in the template
DIST = 92                            # isle centre from the plaza centre
LIFT = [6, -4, 10, 0, 14, -2, 8, 3, 12, -5, 9, 1]   # walking level above or below the plaza's, per sign
# The isles whose shrines point at the Hall of the King flank its far end instead.
OVERRIDE = {8: (-64, -122), 9: (64, -122)}

SIGN_IDS = ["aries", "taurus", "gemini", "cancer", "leo", "virgo", "libra", "scorpio", "sagittarius", "capricorn",
            "aquarius", "pisces"]

# 7 x 9 glyphs (top row first), drawn for this build from the astrological symbols.
GLYPHS = {
    "aries": [".##.##.", "#..#..#", "#..#..#", "...#...", "...#...", "...#...", "...#...", "...#...", "...#..."],
    "taurus": ["#.....#", ".#...#.", "..###..", ".#...#.", "#.....#", "#.....#", "#.....#", ".#...#.", "..###.."],
    "gemini": ["#######", ".#...#.", ".#...#.", ".#...#.", ".#...#.", ".#...#.", ".#...#.", ".#...#.", "#######"],
    "cancer": ["..####.", ".#....#", "#..##..", "#..##..", ".......", "..##..#", "..##..#", "#....#.", ".####.."],
    "leo": [".###...", "#...#..", "#...#..", ".###.#.", ".....#.", ".....#.", "....#..", "...#..#", "....##."],
    "virgo": ["##.#...", "#.#.#..", "#.#.#..", "#.#.#.#", "#.#.###", "#.#.#.#", "#.#.##.", "....#..", "...#..."],
    "libra": [".......", "..###..", ".#...#.", ".#...#.", "##...##", ".......", "#######", ".......", "......."],
    "scorpio": ["##.#...", "#.#.#..", "#.#.#..", "#.#.#..", "#.#.#..", "#.#.#.#", "#.#..##", "....###", "......."],
    "sagittarius": ["..#####", ".....##", "....#.#", "...#..#", "#.#....", ".##....", ".#.....", "#.#....", "......."],
    "capricorn": ["#...#..", ".#.#.#.", "..#..#.", "..#..#.", ".....#.", "....###", "...#.##", "...#..#", "....##."],
    "aquarius": [".......", ".#...#.", "#.#.#.#", "...#...", ".......", ".#...#.", "#.#.#.#", "...#...", "......."],
    "pisces": ["#.....#", ".#...#.", "..#.#..", "#######", "..#.#..", "..#.#..", ".#...#.", "#.....#", "......."],
}

# Per sign: glass colour, ground, ground accent, rim, underside (top to tip), roof.
THEMES = {
    "aries": ("pink", "white_concrete_powder", "pink_concrete_powder", "pink_terracotta",
              ("calcite", "white_terracotta", "pink_terracotta", "pink_glazed_terracotta"), "pink_terracotta"),
    "taurus": ("lime", "grass_block", "coarse_dirt", "mossy_stone_bricks",
               ("dirt", "packed_mud", "mud_bricks", "mossy_cobblestone"), "green_terracotta"),
    "gemini": ("yellow", "smooth_quartz", "polished_blackstone", "gold_block",
               ("quartz_bricks", "polished_blackstone_bricks", "blackstone", "gilded_blackstone"), "yellow_terracotta"),
    "cancer": ("light_blue", "sand", "smooth_sandstone", "prismarine_bricks",
               ("sandstone", "prismarine", "dark_prismarine", "sea_lantern"), "light_blue_terracotta"),
    "leo": ("orange", "smooth_sandstone", "cut_sandstone", "chiseled_sandstone",
            ("sandstone", "orange_terracotta", "red_sandstone", "magma_block"), "orange_terracotta"),
    "virgo": ("green", "moss_block", "rooted_dirt", "mossy_stone_bricks",
              ("dirt", "rooted_dirt", "mossy_cobblestone", "moss_block"), "lime_terracotta"),
    "libra": ("pink", "calcite", "smooth_quartz", "quartz_bricks",
              ("calcite", "diorite", "polished_diorite", "pink_terracotta"), "pink_terracotta"),
    "scorpio": ("purple", "red_sand", "crimson_nylium", "purpur_block",
                ("red_sandstone", "purpur_block", "obsidian", "crying_obsidian"), "purple_terracotta"),
    "sagittarius": ("magenta", "grass_block", "dirt_path", "stripped_birch_wood",
                    ("dirt", "stone", "andesite", "magenta_terracotta"), "magenta_terracotta"),
    "capricorn": ("brown", "stone", "andesite", "tuff_bricks",
                  ("stone", "tuff", "deepslate", "snow_block"), "brown_terracotta"),
    "aquarius": ("cyan", "prismarine_bricks", "smooth_quartz", "dark_prismarine",
                 ("quartz_bricks", "prismarine", "dark_prismarine", "sea_lantern"), "cyan_terracotta"),
    "pisces": ("blue", "grass_block", "moss_block", "blue_terracotta",
               ("dirt", "clay", "blue_terracotta", "light_blue_terracotta"), "blue_terracotta"),
}


def noise(x, z, seed=0):
    h = (x * 73856093) ^ (z * 19349663) ^ (seed * 83492791)
    h = (h ^ (h >> 13)) * 1274126177
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def placement(k):
    """World (x, z) of isle k's centre, and its walking level offset from the plaza's."""
    if k in OVERRIDE:
        x, z = OVERRIDE[k]
    else:
        a = math.radians(k * 30 + 15)
        x, z = round(DIST * math.cos(a)), round(DIST * math.sin(a))
    return x, z, LIFT[k]


class Isle:
    """One isle's builder in its local frame: u to the right, v away from the plaza, y up from the template floor."""

    def __init__(self, Build, k, x, z):
        self.k, self.sid = k, SIGN_IDS[k]
        self.glass, self.ground, self.accent, self.rim, self.under, self.roof = THEMES[self.sid]
        self.b = Build(ISLE_SIZE, ISLE_F + 36, ISLE_SIZE)
        self.c = ISLE_SIZE // 2
        # v points away from the plaza: along the larger of the isle's own x or z, so the gate faces home.
        if abs(x) >= abs(z):
            self.v = (1 if x > 0 else -1, 0)
        else:
            self.v = (0, 1 if z > 0 else -1)
        self.u = (-self.v[1], self.v[0])
        self.motes = []

    # ---- frame ----
    def tx(self, u, v):
        return (self.c + u * self.u[0] + v * self.v[0], self.c + u * self.u[1] + v * self.v[1])

    def put(self, u, y, v, name, **p):
        if name.endswith("_leaves"):
            p.setdefault("persistent", True)
        if "axis" in p and p["axis"] in ("u", "v"):
            vec = self.u if p["axis"] == "u" else self.v
            p["axis"] = "x" if vec[0] != 0 else "z"
        x, z = self.tx(u, v)
        self.b.put(x, ISLE_F + y, z, name, **p)

    def get(self, u, y, v):
        x, z = self.tx(u, v)
        return self.b.get(x, ISLE_F + y, z)

    def clear(self, u, y, v):
        x, z = self.tx(u, v)
        self.b.clear(x, ISLE_F + y, z)

    def radius(self, u, v):
        """The isle's edge distance in the direction of (u, v)."""
        a = math.atan2(v, u)
        return 13.6 + 1.6 * math.sin(3 * a + self.k) + 0.9 * math.sin(5 * a + 2 * self.k)

    def inside(self, u, v):
        return math.hypot(u, v) <= self.radius(u, v)

    def pool_ok(self, u, v):
        """Water may go here: well inside the rim (so it can't spill) and off the lawn."""
        return math.hypot(u, v) <= self.radius(u, v) - 2.2 and math.hypot(u, v + 2) > 6.6

    def top(self, u, v):
        """Height of the highest block at (u, v), or 0."""
        for y in range(35, -1, -1):
            if self.get(u, y, v) is not None:
                return y
        return None

    # ---- the bones ----
    def body(self):
        R = 16
        for u in range(-R, R + 1):
            for v in range(-R, R + 1):
                if not self.inside(u, v):
                    continue
                r = math.hypot(u, v)
                edge = r > self.radius(u, v) - 1.2
                mat = self.rim if edge else (self.accent if noise(u, v, 40 + self.k) > .78 else self.ground)
                self.put(u, 0, v, mat)
                f = 1 - r / self.radius(u, v)
                depth = int(round(2 + (f ** 1.2) * 17 * (.75 + .5 * noise(u, v, 7 + self.k))))
                for i in range(1, depth + 1):
                    t = i / depth
                    m = self.under[0] if i <= 2 else self.under[1] if t < .55 else self.under[2] if t < .85 else self.under[3]
                    self.put(u, -i, v, m)
                if depth > 9 and noise(u, v, 90 + self.k) > .8:
                    self.put(u, -depth - 1, v, "amethyst_cluster", facing="down", waterlogged=False)
                elif depth > 4 and noise(u, v, 91 + self.k) > .9:
                    self.put(u, -depth - 1, v, "end_rod", facing="down")
                # lamps set in the ground near the edge, and a low rail with gaps
                if edge and noise(u, v, 13) > .55 and not (abs(u) <= 2 and v < 0):
                    self.put(u, 1, v, "smooth_quartz_slab", type="bottom", waterlogged=False)
                elif r > self.radius(u, v) - 2.3 and (u + v) % 5 == 0 and not edge:
                    self.put(u, 0, v, "sea_lantern")

    def gate(self):
        """The return gate at the front: a gold ring on a quartz pad. Walking through it takes you home."""
        gv = -11
        for u in range(-3, 4):
            for v in range(gv - 1, gv + 2):
                self.put(u, 0, v, "chiseled_quartz_block" if (u, v) == (0, gv) else "quartz_bricks")
        for u in range(-2, 3):
            for v in range(gv + 2, -4):
                self.put(u, 0, v, "smooth_quartz" if u else "gold_block")
        RR, cy = 3.4, 5
        for u in range(-5, 6):
            for y in range(1, 9):
                r = math.hypot(u, y - cy)
                if RR - .55 <= r <= RR + .55:
                    self.put(u, y, gv, "gold_block")
                elif RR + .55 < r <= RR + 1.2 and y >= 1:
                    self.put(u, y, gv, self.glass + "_stained_glass")
        for u in range(-1, 2):                    # the way through
            for y in range(1, 4):
                self.clear(u, y, gv)
        self.put(0, int(cy + RR + 2), gv, "sea_lantern")
        self.put(0, int(cy + RR + 3), gv, "end_rod", facing="up")
        for u in (-5, 5):
            for y in range(1, 4):
                self.put(u, y, gv, "quartz_pillar", axis="y")
            self.put(u, 4, gv, "lantern", hanging=False, waterlogged=False)
        self.gate_v = gv

    def lawn(self):
        """A clear round lawn, inlaid with the sign's star; the vigil happens here."""
        for u in range(-6, 7):
            for v in range(-8, 5):
                r = math.hypot(u, v + 2)
                if r <= 5.6:
                    a = (math.degrees(math.atan2(v + 2, u)) + 360) % 30
                    ray = min(a, 30 - a) < 3 and r > 1.5
                    self.put(u, 0, v, "gold_block" if r < 1.2 else (self.glass + "_stained_glass") if ray else self.ground)
                    if ray:
                        self.put(u, -1, v, "sea_lantern")
                    for y in range(1, 6):
                        self.clear(u, y, v)

    def pavilion(self):
        pv = 6
        for u in range(-4, 5):
            for v in range(pv - 4, pv + 5):
                edge = max(abs(u), abs(v - pv)) == 4
                self.put(u, 1, v, "smooth_quartz_slab" if edge else "smooth_quartz",
                         **({"type": "bottom", "waterlogged": False} if edge else {}))
        for u in range(-3, 4):
            for v in range(pv - 3, pv + 4):
                self.put(u, 1, v, "quartz_bricks" if (u + v) % 2 else self.glass + "_stained_glass")
        self.put(0, 1, pv, "gold_block")
        for su in (-3, 3):
            for sv in (-3, 3):
                for y in range(2, 7):
                    self.put(su, y, pv + sv, "quartz_pillar", axis="y")
                self.put(su, 2, pv + sv, "chiseled_quartz_block")
                self.put(su, 7, pv + sv, "gold_block")
        # a stepped roof: rings shrinking upward, then a glass lantern and a spire
        for i, y in enumerate(range(7, 11)):
            w = 4 - i
            for u in range(-w, w + 1):
                for v in range(pv - w, pv + w + 1):
                    if max(abs(u), abs(v - pv)) == w:
                        self.put(u, y, v, "gold_block" if w == 4 else self.roof)
        self.put(0, 11, pv, self.glass + "_stained_glass")
        self.put(0, 12, pv, "sea_lantern")
        self.put(0, 13, pv, "end_rod", facing="up")
        self.put(0, 9, pv, "chain", axis="y", waterlogged=False)
        self.put(0, 8, pv, "lantern", hanging=True, waterlogged=False)
        self.host_v = pv

    def glyph(self):
        gv = 11
        rows = GLYPHS[self.sid]
        for u in range(-5, 6):
            self.put(u, 1, gv, "quartz_bricks")
            self.put(u, 1, gv + 1, "quartz_bricks")
        for i, row in enumerate(rows):
            y = 11 - i
            for j, ch in enumerate(row):
                u = j - 3
                self.put(u, y, gv + 1, self.glass + "_stained_glass")
                if ch == "#":
                    self.put(u, y, gv, "gold_block")
        for u in (-4, 4):
            for y in range(2, 13):
                self.put(u, y, gv + 1, "quartz_pillar", axis="y")
        for u in range(-4, 5):
            self.put(u, 12, gv + 1, "chiseled_quartz_block")
            self.put(u, 2, gv + 1, "sea_lantern")

    def path(self):
        """Stepping stones climbing round the left of the isle, from beside the gate to a gold perch at the back."""
        stones = []
        n = 11
        for i in range(n):
            phi = math.radians(-68 + i * 112 / (n - 1))   # measured from the left (-u) towards the back (+v)
            r = 12
            u, v = round(-r * math.cos(phi)), round(r * math.sin(phi))
            stones.append((u, 2 + i // 2, v))
        for idx, (u, y, v) in enumerate(stones):
            self.put(u, y, v, "gold_block" if idx == len(stones) - 1 else "quartz_bricks")
            self.put(u, y - 1, v, "amethyst_cluster", facing="down", waterlogged=False)
            for dy in (1, 2, 3):
                self.clear(u, y + dy, v)
        # every step must be a jump a player can make: two blocks across on the level, one when it climbs
        for a, b in zip(stones, stones[1:]):
            gap = max(abs(a[0] - b[0]), abs(a[2] - b[2])) - 1
            rise = b[1] - a[1]
            assert rise <= 1 and gap <= (1 if rise == 1 else 2) and gap >= 0, (self.sid, a, b)
        self.stones = stones

    def place_motes(self):
        """Eight star motes: four round the ground, four on the stones (the last on the perch)."""
        ground = [(-7, -6), (8, -5), (9, 4), (-9, 6)]
        for (u, v) in ground:
            # find standing room nearest the wanted spot
            best = None
            for du in range(-3, 4):
                for dv in range(-3, 4):
                    uu, vv = u + du, v + dv
                    if not self.inside(uu, vv) or math.hypot(uu, vv) > self.radius(uu, vv) - 2.5:
                        continue
                    t = self.top(uu, vv)
                    if t is None:
                        continue
                    if all(self.get(uu, t + dy, vv) is None for dy in (1, 2)) and t <= 1:
                        d = abs(du) + abs(dv)
                        if best is None or d < best[0]:
                            best = (d, uu, t + 1, vv)
            assert best, (self.sid, u, v)
            self.motes.append((best[1], best[2], best[3]))
        n = len(self.stones)
        for idx in (n // 4, n // 2, (3 * n) // 4, n - 1):
            u, y, v = self.stones[idx]
            self.motes.append((u, y + 1, v))

    # ---- character ----
    def blob(self, cu, cy, cv, r, mat, flat=1.0):
        for u in range(int(cu - r - 1), int(cu + r + 2)):
            for v in range(int(cv - r - 1), int(cv + r + 2)):
                for y in range(int(cy - r - 1), int(cy + r + 2)):
                    if ((u - cu) ** 2 + (v - cv) ** 2 + ((y - cy) / flat) ** 2) <= r * r and y >= 1:
                        self.put(u, y, v, mat)

    def column(self, u, v, y0, h, mat, cap=None):
        for y in range(y0, y0 + h):
            self.put(u, y, v, mat)
        if cap:
            self.put(u, y0 + h, v, cap)

    def curl(self, cu, cv, base, size, mat, along="u", flip=1):
        """A ram's-horn curl standing up from the ground: a spiral in a vertical plane."""
        for i in range(90):
            t = i / 89
            a = t * 2.6 * math.pi
            r = size * (1 - .72 * t)
            h = size * .9 * t
            du = flip * r * math.cos(a) * (.6)
            dy = h + r * math.sin(a) * .6
            u, v = (cu + du, cv) if along == "u" else (cu, cv + du)
            self.put(round(u), base + round(dy + size * .6), round(v), mat)

    def character(self):
        getattr(self, "char_" + self.sid)()

    def char_aries(self):
        for (u, v, r) in ((-9, -2, 2.6), (-10, 3, 2.2), (9, -1, 2.8), (10, 4, 2.0), (-6, 9, 1.8), (7, 10, 1.8)):
            self.blob(u, 1.2, v, r, "white_wool", .7)
            self.blob(u + .8, 2.2, v - .6, r * .55, "pink_wool", .8)
        for side in (-1, 1):
            self.curl(side * 7, -7, 0, 5, "pink_terracotta", "v", side)
            self.curl(side * 7, -7, 0, 4, "white_terracotta", "v", side)
        for u in range(-12, 13):
            for v in range(-12, 13):
                if self.get(u, 0, v) == self.ground and self.get(u, 1, v) is None and noise(u, v, 77) > .7:
                    self.put(u, 1, v, "pink_carpet")      # petals need soil; powder isn't

    def char_taurus(self):
        for i in range(9):
            a = math.radians(i * 40 + 20)
            u, v = round(10 * math.cos(a)), round(10 * math.sin(a))
            if (v < -6 and abs(u) < 5) or (v > 1 and abs(u) < 6):
                continue
            h = 3 + (i % 3)
            self.column(u, v, 1, h, "mossy_stone_bricks" if i % 2 else "stone_bricks", "moss_carpet")
        for (u, v) in ((-8, -4), (-8, -3), (-7, -4), (8, 2), (9, 2), (8, 3)):
            self.put(u, 1, v, "hay_block", axis="y")
        self.put(-8, 2, -4, "hay_block", axis="u")
        for side in (-1, 1):
            for i in range(10):
                t = i / 9
                self.put(side * round(3 + 3 * math.sin(t * 2.2)), 1 + round(9 * t), 12, "bone_block", axis="y")
        for u in range(-12, 13):
            for v in range(-12, 13):
                if self.get(u, 0, v) == "grass_block" and self.get(u, 1, v) is None and noise(u, v, 5) > .8:
                    self.put(u, 1, v, "short_grass")

    def char_gemini(self):
        for side, (body, trim) in ((-1, ("quartz_bricks", "gold_block")), (1, ("polished_blackstone_bricks", "gold_block"))):
            cu = side * 9
            for y in range(1, 11):
                for u in range(cu - 2, cu + 3):
                    for v in range(-3, 2):
                        if max(abs(u - cu), abs(v + 1)) == 2:
                            win = y in (4, 5, 8) and (u == cu or v == -1)
                            self.put(u, y, v, (self.glass + "_stained_glass") if win else (trim if y in (1, 10) else body))
            for i, y in enumerate(range(11, 15)):
                w = 2 - i // 2
                for u in range(cu - w, cu + w + 1):
                    for v in range(-1 - w, -1 + w + 1):
                        self.put(u, y, v, trim if i == 3 else body)
            self.put(cu, 15, -1, "end_rod", facing="up")
        for u in range(-12, 13):
            for v in range(-12, 13):
                if self.get(u, 0, v) in (self.ground, self.accent) and abs(u) > 6:
                    self.put(u, 0, v, "smooth_quartz" if (u > 0) == ((u + v) % 2 == 0) else "polished_blackstone")

    def char_cancer(self):
        for (cu, cv, r) in ((-8, -1, 2.6), (8, 2, 2.4), (-6, 8, 1.8)):
            for u in range(int(cu - r - 1), int(cu + r + 2)):
                for v in range(int(cv - r - 1), int(cv + r + 2)):
                    d = math.hypot(u - cu, v - cv)
                    if d <= r and self.pool_ok(u, v):
                        self.put(u, 0, v, "water", level=0)
                        self.put(u, -1, v, "sea_lantern" if (u + v) % 3 == 0 else "prismarine")
                    elif d <= r + 1 and self.inside(u, v):
                        self.put(u, 0, v, "prismarine_bricks")
        # a shell dome on the right, and two claws arching over the path
        for u in range(5, 14):
            for v in range(6, 14):
                for y in range(1, 6):
                    d = math.hypot(u - 9.5, v - 10, (y - 1) * 1.3)
                    if 3.6 <= d <= 4.5 and self.inside(u, v):
                        self.put(u, y, v, "prismarine_bricks" if (u + y) % 2 else "dark_prismarine")
        for side in (-1, 1):
            for i in range(14):
                t = i / 13
                a = math.pi * t
                self.put(side * round(4 + 3 * math.sin(a)), 1 + round(6 * math.sin(a)), -6 + round(4 * t), "dark_prismarine")
            self.put(side * 4, 1, -2, "sea_lantern")

    def char_leo(self):
        for u in range(-13, 14):
            for v in range(-13, 14):
                if self.get(u, 0, v) in (self.ground, self.accent):
                    a = (math.degrees(math.atan2(v, u)) + 360) % 22.5
                    if min(a, 22.5 - a) < 2.2 and math.hypot(u, v) > 6:
                        self.put(u, 0, v, "gold_block")
        for (u, v) in ((-10, -4), (10, -4), (-10, 5), (10, 5)):
            self.column(u, v, 1, 7, "cut_sandstone", "gold_block")
            self.put(u, 1, v, "chiseled_sandstone")
            self.put(u, 9, v, "shroomlight")
            self.put(u, 10, v, "end_rod", facing="up")
        for side in (-1, 1):
            cu, cv = side * 8, 0
            self.put(cu, 1, cv, "campfire", lit=True, facing="north", signal_fire=False, waterlogged=False)
            for i in range(10):
                a = math.radians(i * 36)
                self.put(cu + round(2 * math.cos(a)), 1, cv + round(2 * math.sin(a)),
                         "orange_terracotta" if i % 2 else "yellow_terracotta")
                if i % 2 == 0:
                    self.put(cu + round(2 * math.cos(a)), 2, cv + round(2 * math.sin(a)), "orange_terracotta")

    def char_virgo(self):
        for (u, v) in ((-9, -3), (-10, 3), (9, -2), (10, 4), (-6, 9), (7, 10)):
            self.blob(u, 2, v, 2.1, "flowering_azalea_leaves", .9)
            self.column(u, v, 1, 1, "oak_log")
        for u in range(-13, 14):
            for v in range(-13, 14):
                if self.get(u, 0, v) == self.ground and self.get(u, 1, v) is None and self.inside(u, v):
                    n = noise(u, v, 31)
                    if n > .86:
                        self.put(u, 1, v, ["allium", "azure_bluet", "oxeye_daisy", "cornflower", "lily_of_the_valley"][int(n * 1000) % 5])
        for (u, v) in ((7, -7), (8, -7), (9, -6), (7, -6)):           # sheaves of the harvest
            if self.inside(u, v):
                self.put(u, 1, v, "hay_block", axis="y")
        for i in range(11):                                          # a flowering arbor over the path in
            t = i / 10
            u = round(-5 + 10 * t)
            y = 1 + round(5 * math.sin(math.pi * t))
            for v in (-8, -7):
                self.put(u, y, v, "flowering_azalea_leaves")

    def char_libra(self):
        cu = 10
        self.column(cu, 2, 1, 8, "gold_block")
        for u in range(cu - 5, cu + 6):
            if self.inside(u, 2):
                self.put(u, 9, 2, "gold_block")
        for su in (cu - 3, cu + 3):
            for y in range(5, 9):
                self.put(su, y, 2, "chain", axis="y", waterlogged=False)
            for du in range(-1, 2):
                for dv in range(-1, 2):
                    self.put(su + du, 4, 2 + dv, "gold_block" if du == dv == 0 else "smooth_quartz_slab",
                             **({} if du == dv == 0 else {"type": "top", "waterlogged": False}))
        self.put(cu, 10, 2, "sea_lantern")
        # a stone garden on the left: raked calcite and a small blossom tree
        for u in range(-13, -4):
            for v in range(-6, 8):
                if self.get(u, 0, v) in (self.ground, self.accent):
                    self.put(u, 0, v, "smooth_quartz" if (v % 2 == 0) else "calcite")
        for (u, v) in ((-9, -3), (-7, 4)):
            self.blob(u, 1, v, 1.2, "polished_diorite", .8)
        self.column(-10, 3, 1, 4, "cherry_log")
        self.blob(-10, 6, 3, 2.4, "cherry_leaves", .7)

    def char_scorpio(self):
        pts = []
        for i in range(48):
            t = i / 47
            v = round(-7 + 13 * t)
            y = round(1 + 9 * math.sin(math.pi * .85 * t) + 3 * t)
            u = 10 + round(1.5 * math.sin(2 * math.pi * t))
            pts.append((u, y, v))
        for (u, y, v) in pts:
            self.put(u, max(y, 1), v, "purpur_block" if (u + y) % 3 else "purpur_pillar", **({"axis": "y"} if (u + y) % 3 == 0 else {}))
        u, y, v = pts[-1]
        self.put(u, max(y, 1) + 1, v, "amethyst_block")
        self.put(u, max(y, 1) + 2, v, "amethyst_cluster", facing="up", waterlogged=False)
        for (u, v) in ((-10, 5), (9, 6), (-5, 10)):
            self.blob(u, 1, v, 1.6, "obsidian", .8)
            self.put(u, 3, v, "crying_obsidian")

    def char_sagittarius(self):
        for (u, v) in ((9, -6), (11, -1), (10, 4)):
            self.column(u, v, 1, 3, "stripped_oak_log")
            self.put(u, 4, v, "target")
            self.put(u, 5, v, "target")
        # a great arrow, pointing to the sky, on the left
        cu, cv = -7, 4
        self.column(cu, cv, 1, 11, "stripped_birch_wood", )
        for y in range(1, 4):
            for d in (-1, 1):
                self.put(cu + d, y, cv, "magenta_wool")
                self.put(cu, y, cv + d, "magenta_wool")
        for i, y in enumerate(range(12, 16)):
            w = 3 - i
            for d in range(-w, w + 1):
                self.put(cu + d, y, cv, "gold_block")
        self.put(cu, 16, cv, "end_rod", facing="up")

    def char_capricorn(self):
        for (u, v, h) in ((-10, -2, 9), (-8, 4, 6), (9, -3, 8), (10, 4, 11), (-5, 10, 5), (6, 10, 7)):
            for y in range(1, h + 1):
                r = 2.4 * (1 - (y - 1) / h) + .4
                for du in range(-3, 4):
                    for dv in range(-3, 4):
                        if math.hypot(du, dv) <= r and self.inside(u + du, v + dv):
                            m = "snow_block" if y > h - 2 else ("andesite" if noise(u + du, y, v + dv) > .5 else "stone")
                            self.put(u + du, y, v + dv, m)
        for v in range(-6, 2):
            self.put(-6, 1, v, "tuff_bricks")
            self.put(6, 1, v, "tuff_bricks")

    def char_aquarius(self):
        for v in range(-9, 11):                                     # a canal down the left, with a gap to cross
            u = -7
            if not (-4 <= v <= -1) and self.pool_ok(u, v) and self.pool_ok(u - 1, v) and self.pool_ok(u + 1, v):
                self.put(u, 0, v, "water", level=0)
                self.put(u, -1, v, "sea_lantern" if v % 3 == 0 else "prismarine_bricks")
                self.put(u - 1, 0, v, "dark_prismarine")
                self.put(u + 1, 0, v, "dark_prismarine")
        # the urn on the right, tipped, over a round basin; its pour is glass, so nothing spills
        cu, cv = 9, -5
        for u in range(cu - 3, cu + 4):
            for v in range(cv - 3, cv + 4):
                d = math.hypot(u - cu, v - cv)
                if d <= 1.6 and self.pool_ok(u, v):
                    self.put(u, 0, v, "water", level=0)
                    self.put(u, -1, v, "sea_lantern")
                elif 1.6 < d <= 2.6 and self.inside(u, v):
                    self.put(u, 1, v, "cyan_terracotta")
        for y in range(4, 9):
            r = 1.8 - abs(y - 6) * .35
            for du in range(-2, 3):
                for dv in range(-2, 3):
                    if math.hypot(du, dv) <= r:
                        self.put(cu + 2 + du - (y - 4) // 2, y, cv + dv, "cyan_terracotta" if y != 6 else "gold_block")
        for y in range(1, 6):
            self.put(cu, y, cv, "light_blue_stained_glass")
        for (u, v) in ((-11, -5), (-10, 5)):
            self.column(u, v, 1, 5, "prismarine_bricks", "sea_lantern")

    def char_pisces(self):
        for side in (-1, 1):
            cu, cv = side * 8, side * 3 + 2
            for u in range(cu - 5, cu + 6):
                for v in range(cv - 4, cv + 5):
                    du, dv = (u - cu) * side, v - cv
                    body = (du / 3.6) ** 2 + (dv / 2.2) ** 2 <= 1
                    tail = -5 <= du <= -3 and abs(dv) <= (-du - 2)
                    if (body or tail) and self.pool_ok(u, v) and all(
                            self.pool_ok(u + a, v + bb) or self.get(u + a, 0, v + bb) is not None
                            for a, bb in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                        self.put(u, 0, v, "water", level=0)
                        self.put(u, -1, v, "sea_lantern" if (u + v) % 4 == 0 else "clay")
                        if noise(u, v, 61) > .8:
                            self.put(u, 1, v, "lily_pad")
            for u in range(cu - 6, cu + 7):
                for v in range(cv - 5, cv + 6):
                    if self.get(u, 0, v) not in ("water", None) and any(
                            self.get(u + a, 0, v + bb) == "water" for a, bb in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                        self.put(u, 0, v, "blue_terracotta")
            self.put(cu + side * 2, 1, cv - side * 4, "lantern", hanging=False, waterlogged=False)
            self.put(cu + side * 2, 0, cv - side * 4, "blue_terracotta")

    def build(self):
        self.body()
        self.character()
        self.lawn()
        self.gate()
        self.pavilion()
        self.glyph()
        self.path()
        # keep the way from the gate to the lawn and round the pavilion open
        for u in range(-2, 3):
            for v in range(self.gate_v + 2, 3):
                for y in range(1, 5):
                    if self.get(u, y, v) not in (None,) and v > self.gate_v:
                        self.clear(u, y, v)
        self.place_motes()
        # every spot used by the game must be clear to stand in
        for (u, y, v) in self.spots_local().values():
            for dy in (0, 1):
                got = self.get(u, y + dy, v)
                assert got is None or got.endswith(("carpet", "petals", "short_grass")), (self.sid, u, y, v, dy, got)
        return self.b

    def spots_local(self):
        out = {"arrive": (0, 1, self.gate_v + 4), "return": (0, 1, self.gate_v), "host": (0, 2, self.host_v),
               "lawn": (0, 1, -2)}
        for i, m in enumerate(self.motes):
            out[f"mote{i}"] = m
        return out


def build_isles(Build, walk_y, plaza_box, hall_box):
    """Returns {piece name: piece} for the layout, with every spot in world coordinates."""
    pieces, centres = {}, []
    for k, sid in enumerate(SIGN_IDS):
        x, z, lift = placement(k)
        for (x0, z0, x1, z1) in (plaza_box, hall_box):
            m = 20
            assert not (x0 - m < x < x1 + m and z0 - m < z < z1 + m), (sid, x, z)
        for (ox, oz) in centres:
            assert math.hypot(ox - x, oz - z) > 40, (sid, x, z)
        centres.append((x, z))
        isle = Isle(Build, k, x, z)
        b = isle.build()
        b.save(DATA_PATH / f"structure/spirit/isle_{sid}.nbt")
        y = walk_y + lift
        origin = [x - isle.c, y - 1 - ISLE_F, z - isle.c]
        spots = {}
        for name, (u, yy, v) in isle.spots_local().items():
            tx, tz = isle.tx(u, v)
            spots[f"{sid}_{name}"] = [tx + origin[0], ISLE_F + yy + origin[1], tz + origin[2]]
        pieces[f"isle_{sid}"] = {"template": f"arcaneguilds:spirit/isle_{sid}", "origin": origin, "spots": spots}
        print(f"isle_{sid}: {len(b.grid)} blocks at ({x}, {y}, {z})")
    return pieces


DATA_PATH = None
