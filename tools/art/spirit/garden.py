"""The Silver Garden and the Banquet Terrace (plan step S1.5), and the Star Bridge that leads there. Original builds,
made by code; called from make_spirit.py.

The bridge leaves the Gate Plaza's south rim and runs straight south between the Gemini and Cancer isles to an
island of its own. On its west half, the Silver Garden: ten raised flower beds, four lamp posts, silver birches and a
fountain, kept by the Head Gardener. On its east half, the Banquet Terrace: a long laid table under a striped awning,
where the Banquet Steward serves one feast per stay.

Spots: garden_arrive, gardener, steward, tend_0..tend_13 (ten beds, then four lamps).
"""
import math

S = 51                         # garden template width and depth
F = 30                         # ground level in the template
R = 22.5                       # island radius
CENTRE_Z = 152                 # world z of the island's centre (x is 0)
BRIDGE_FROM, BRIDGE_W = 22, 2  # the bridge starts at the plaza rim (z 22) and is 2 * 2 + 1 = 5 wide


def noise(x, z, seed=0):
    h = (x * 73856093) ^ (z * 19349663) ^ (seed * 83492791)
    h = (h ^ (h >> 13)) * 1274126177
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


FLOWERS = ["lily_of_the_valley", "oxeye_daisy", "azure_bluet", "white_tulip"]


class Garden:
    def __init__(self, Build):
        self.b = Build(S, F + 24, S)
        self.c = S // 2
        self.tend = []

    def put(self, x, y, z, name, **p):
        """x, z relative to the island's centre (z south), y relative to the ground."""
        if name.endswith("_leaves"):
            p.setdefault("persistent", True)
        self.b.put(self.c + x, F + y, self.c + z, name, **p)

    def get(self, x, y, z):
        return self.b.get(self.c + x, F + y, self.c + z)

    def clear(self, x, y, z):
        self.b.clear(self.c + x, F + y, self.c + z)

    def edge(self, x, z):
        a = math.atan2(z, x)
        return R + 1.3 * math.sin(3 * a + 1) + .8 * math.sin(7 * a)

    def inside(self, x, z):
        return math.hypot(x, z) <= self.edge(x, z)

    def body(self):
        for x in range(-self.c, self.c + 1):
            for z in range(-self.c, self.c + 1):
                if not self.inside(x, z):
                    continue
                r = math.hypot(x, z)
                rim = r > self.edge(x, z) - 1.2
                if rim:
                    mat = "polished_diorite"
                elif x < -1:
                    mat = "moss_block" if noise(x, z, 3) > .2 else "grass_block"
                elif x > 1:
                    mat = "smooth_quartz" if (x + z) % 2 else "calcite"
                else:
                    mat = "iron_block" if z % 4 == 0 else "smooth_quartz"       # the silver path, north to south
                self.put(x, 0, z, mat)
                f = 1 - r / self.edge(x, z)
                depth = int(round(2 + (f ** 1.2) * 22 * (.75 + .5 * noise(x, z, 9))))
                for i in range(1, depth + 1):
                    t = i / depth
                    m = "quartz_bricks" if i <= 2 else "calcite" if t < .5 else "diorite" if t < .8 else "amethyst_block"
                    self.put(x, -i, z, m)
                if depth > 9 and noise(x, z, 4) > .82:
                    self.put(x, -depth - 1, z, "amethyst_cluster", facing="down", waterlogged=False)
                elif depth > 4 and noise(x, z, 5) > .9:
                    self.put(x, -depth - 1, z, "end_rod", facing="down")
                if rim and noise(x, z, 6) > .5 and not (abs(x) <= 2 and z < 0):
                    self.put(x, 1, z, "smooth_quartz_slab", type="bottom", waterlogged=False)

    # ---- the Silver Garden (west) ----
    def beds(self):
        """Ten raised beds in two rows; each one's tend spot is on the path side, in front of it."""
        k = 0
        for row, bx in ((0, -6), (1, -14)):
            for i, bz in enumerate((-12, -6, 0, 6, 12)):
                for dx in range(-1, 2):
                    for dz in range(-2, 3):
                        edge = abs(dx) == 1 or abs(dz) == 2
                        self.put(bx + dx, 1, bz + dz, "stone_bricks" if edge else "moss_block")
                        if not edge:
                            self.put(bx + dx, 2, bz + dz, FLOWERS[(k + dz) % 4])
                self.put(bx - 1, 2, bz - 2, "iron_bars")                  # little silver finials
                self.put(bx + 1, 2, bz + 2, "iron_bars")
                self.tend.append((bx + 2, 1, bz))                          # stand east of the bed, on the walk
                k += 1

    def lamps(self):
        for (x, z) in ((-10, -17), (-10, 17), (-18, -9), (-18, 9)):
            for y in range(1, 4):
                self.put(x, y, z, "iron_bars" if y > 1 else "polished_diorite")
            self.put(x, 4, z, "chiseled_quartz_block")
            self.put(x, 5, z, "lantern", hanging=False, waterlogged=False)
            self.tend.append((x + 1, 1, z))

    def trees(self):
        for (x, z, h) in ((-20, 0, 6), (-15, -17, 5), (-15, 17, 5), (-3, 19, 4)):
            if not self.inside(x, z):
                continue
            for y in range(1, h + 1):
                self.put(x, y, z, "birch_log", axis="y")
            for dx in range(-2, 3):
                for dz in range(-2, 3):
                    for dy in range(h - 1, h + 3):
                        if dx * dx + dz * dz + (dy - h) ** 2 <= 6 and self.get(x + dx, dy, z + dz) is None:
                            self.put(x + dx, dy, z + dz, "birch_leaves")

    def fountain(self):
        cx, cz = -10, 0
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                d = math.hypot(dx, dz)
                if d <= 2.2:
                    self.put(cx + dx, 0, cz + dz, "water", level=0)
                    self.put(cx + dx, -1, cz + dz, "sea_lantern")
                elif d <= 3.2:
                    self.put(cx + dx, 1, cz + dz, "iron_block" if (dx + dz) % 2 else "polished_diorite")
        for y in range(1, 5):
            self.put(cx, y, cz, "iron_block" if y < 4 else "sea_lantern")
        self.put(cx, 5, cz, "end_rod", facing="up")
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            self.put(cx + dx, 3, cz + dz, "iron_bars")

    # ---- the Banquet Terrace (east) ----
    def terrace(self):
        for x in range(3, 20):
            for z in range(-11, 12):
                if self.inside(x, z) and math.hypot(x, z) < self.edge(x, z) - 1.5:
                    self.put(x, 1, z, "smooth_quartz" if (x + z) % 3 else "quartz_bricks")
                    for y in range(2, 6):
                        self.clear(x, y, z)
        for z in range(-11, 12):                                        # a half step up from the path
            if self.get(3, 1, z) is not None:
                self.put(3, 1, z, "smooth_quartz_slab", type="bottom", waterlogged=False)
        # the long table: quartz top, a white cloth, cakes, candles and lanterns; stools either side
        tx = 11
        for z in range(-8, 9):
            self.put(tx, 2, z, "smooth_quartz")
            self.put(tx + 1, 2, z, "smooth_quartz")
            item = z % 4
            top = ("cake" if item == 0 else "white_candle" if item == 2 else "white_carpet")
            for x in (tx, tx + 1):
                if top == "white_candle":
                    self.put(x, 3, z, "white_candle", candles=3, lit=True, waterlogged=False)
                elif top == "cake":
                    self.put(x, 3, z, "cake", bites=0)
                else:
                    self.put(x, 3, z, "white_carpet")
            if z % 2 == 0:
                self.put(tx - 1, 2, z, "dark_oak_slab", type="bottom", waterlogged=False)
                self.put(tx + 2, 2, z, "dark_oak_slab", type="bottom", waterlogged=False)
        # the head of the table, north end: the steward's place, a gold-trimmed dais
        for x in range(tx - 1, tx + 3):
            self.put(x, 1, -10, "gold_block")
        # a striped awning on posts
        for (x, z) in ((6, -10), (6, 10), (17, -10), (17, 10), (6, 0), (17, 0)):
            if self.get(x, 1, z) is None:
                continue
            for y in range(2, 7):
                self.put(x, y, z, "dark_oak_log", axis="y")
            self.put(x, 7, z, "chiseled_quartz_block")
        for x in range(5, 19):
            for z in range(-11, 12):
                if self.get(x, 1, z) is None:
                    continue
                roof_y = 8 + (1 if 9 <= x <= 14 else 0)
                self.put(x, roof_y, z, "blue_wool" if (z // 2) % 2 == 0 else "white_wool")
        for z in (-6, 0, 6):
            self.put(tx, 7, z, "lantern", hanging=True, waterlogged=False)
            self.put(tx, 8, z, "chain", axis="y", waterlogged=False)

    # ---- the landing ----
    def landing(self):
        """Where the bridge arrives: an open court at the north edge with a silver arch."""
        z0 = -int(self.edge(0, -1)) - 1
        for x in range(-3, 4):
            for z in range(z0, z0 + 6):
                self.put(x, 0, z, "smooth_quartz" if abs(x) < 3 else "iron_block")
                for y in range(1, 6):
                    self.clear(x, y, z)
        for x in (-3, 3):
            for y in range(1, 7):
                self.put(x, y, z0 + 1, "quartz_pillar", axis="y")
        for x in range(-3, 4):
            self.put(x, 7, z0 + 1, "iron_block" if abs(x) < 3 else "chiseled_quartz_block")
        self.put(0, 8, z0 + 1, "sea_lantern")
        self.z0 = z0

    def build(self):
        self.body()
        self.beds()
        self.lamps()
        self.fountain()
        self.trees()
        self.terrace()
        self.landing()
        # keep the silver path clear from the landing to the far edge
        for z in range(self.z0 + 1, int(self.edge(0, 1))):
            for x in range(-1, 2):
                for y in range(1, 5):
                    self.clear(x, y, z)
        spots = {"garden_arrive": (0, 1, self.z0 + 4), "gardener": (-10, 1, -4), "steward": (12, 2, -10)}
        for i, t in enumerate(self.tend):
            spots[f"tend_{i}"] = t
        for name, (x, y, z) in spots.items():
            for dy in (0, 1):
                got = self.get(x, y + dy, z)
                assert got is None or got.endswith("carpet"), ("garden", name, x, y, z, dy, got)
            assert self.get(x, y - 1, z) is not None, ("garden: nothing to stand on", name)
        return spots


def bridge(Build, land_z):
    """The Star Bridge from the plaza rim (world z BRIDGE_FROM) to the garden's landing (world z land_z)."""
    L = land_z - BRIDGE_FROM + 2
    W = 2 * BRIDGE_W + 9
    cx = W // 2
    b = Build(W, F + 12, L)
    for z in range(L):
        t = z / max(L - 1, 1)
        for x in range(cx - BRIDGE_W, cx + BRIDGE_W + 1):
            mid = x == cx
            b.put(x, F, z, "iron_block" if mid and z % 4 == 0 else "smooth_quartz" if abs(x - cx) < BRIDGE_W else "quartz_bricks")
            b.put(x, F - 1, z, "quartz_bricks")
        # a shallow arch under the deck, deepest midway
        sag = int(round(6 * math.sin(math.pi * t)))
        for y in range(F - 2, F - 2 - sag - 1, -1):
            for x in (cx - BRIDGE_W, cx + BRIDGE_W):
                b.put(x, y, z, "calcite" if y > F - 2 - sag else "amethyst_block")
        # rails, with lamp posts every eight blocks and silver stars between
        for x in (cx - BRIDGE_W - 1, cx + BRIDGE_W + 1):
            if z % 8 == 4:
                b.put(x, F, z, "quartz_bricks")
                b.put(x, F + 1, z, "chiseled_quartz_block")
                b.put(x, F + 2, z, "iron_bars")
                b.put(x, F + 3, z, "lantern", hanging=False, waterlogged=False)
                b.put(x, F - 1, z, "chain", axis="y", waterlogged=False)
                b.put(x, F - 2, z, "lantern", hanging=True, waterlogged=False)
            else:
                b.put(x, F, z, "quartz_bricks")
                b.put(x, F + 1, z, "smooth_quartz_slab", type="bottom", waterlogged=False)
        # floating stars to either side
        for side in (-1, 1):
            if z % 12 == 2:
                b.put(cx + side * (BRIDGE_W + 4), F + 3 + (z // 12) % 3, z, "sea_lantern")
                b.put(cx + side * (BRIDGE_W + 4), F + 2 + (z // 12) % 3, z, "end_rod", facing="down")
    return b, cx


def build_garden(Build, walk_y, data_path, plaza):
    """Builds the garden and the bridge; returns their layout pieces. {@code plaza} is the plaza's Build, to check the
    bridge's way off the rim is open."""
    g = Garden(Build)
    local = g.build()
    gb = g.b
    gb.save(data_path / "structure/spirit/silver_garden.nbt")
    origin = [-g.c, walk_y - 1 - F, CENTRE_Z - g.c]
    spots = {k: [x + g.c + origin[0], F + y + origin[1], z + g.c + origin[2]] for k, (x, y, z) in local.items()}
    land_z = CENTRE_Z + g.z0
    bb, bcx = bridge(Build, land_z)
    bb.save(data_path / "structure/spirit/star_bridge.nbt")
    b_origin = [-bcx, walk_y - 1 - F, BRIDGE_FROM - 1]
    # the plaza must leave the way onto the bridge open (its template is centred on the world origin)
    pc = plaza.size[0] // 2
    for x in range(-BRIDGE_W, BRIDGE_W + 1):
        for z in range(14, BRIDGE_FROM + 1):
            for y in (1, 2):
                got = plaza.get(pc + x, 30 + y, pc + z)
                assert got is None, ("plaza blocks the bridge", x, z, y, got)
    print(f"silver_garden: {len(gb.grid)} blocks; star_bridge: {len(bb.grid)} blocks, {bb.size[2]} long")
    return {"star_bridge": {"template": "arcaneguilds:spirit/star_bridge", "origin": b_origin, "spots": {}},
            "silver_garden": {"template": "arcaneguilds:spirit/silver_garden", "origin": origin, "spots": spots}}
