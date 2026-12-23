#!/usr/bin/env python3
"""Draws the mainland that fills the sea round the city of the Fiore hub map (v15), laid out like Fiore in the show: coast, hills,
mountains, a river, roads, sandbars, and level ground for every quest landmark. Writes quest_world/mainland.bin (gzip: a height and a
kind for each block column) and quest_world/mainland.json (where each landmark stands). quest/Mainland.java raises it in the game,
and only where there is open water. Run from the repository root with the map's surface (tools/art/quest_world/read_map.py makes it):

    python3 tools/art/quest_world/make_mainland.py surface.npz [--draw picture.png]
"""
import gzip
import json
import sys
from pathlib import Path

import numpy as np
from scipy import ndimage as nd

sys.path.insert(0, str(Path(__file__).parent))
from make_sites import DATA  # noqa: E402

HALF = 1264                                                      # the square covered: -HALF..HALF-1 both ways
SEA = 62                                                         # the water's top block
rng = np.random.default_rng(15)

# Where the landmarks stand: x, z, the ground's top block, the biome round it. "sea": the island version, in open water.
LAND = {
    "hakobe": (-80, -880, 78, "hakobe_snowfields"), "sun_village": (175, -1010, 82, "hakobe_snowfields"),
    "lacrima_mine": (440, -900, 74, "lacrima_vale"),
    "spirit_grave": (300, -640, 66, "moonlit_glade"), "moonlit_shrine": (490, -650, 67, "moonlit_glade"),
    "dragon_grave": (900, -850, 70, "ashen_wastes"), "wizards_crater": (790, -600, 69, "ashen_wastes"), "cube_shadow": (1000, -560, 68, "ashen_wastes"),
    "windmill_hall": (420, -27, 65, "east_forest"), "twilight_ogre": (430, -240, 67, "east_forest"),
    "eisenwald_station": (640, -300, 65, "oshibana_woods"), "oshibana_line": (640, -145, 65, "oshibana_woods"), "oshibana_station": (640, 10, 65, "oshibana_woods"),
    "face_canyon": (985, -170, 68, "desierto"), "clover_canyon": (930, 90, 70, "clover_canyonlands"),
    "clover_valley": (670, 340, 68, "clover_hills"), "sky_labyrinth": (850, 430, 72, "clover_hills"), "exceed_lookout": (500, 440, 70, "clover_hills"),
    "daybreak": (-120, 500, 66, "crocus_fields"), "eclipse_gate": (70, 700, 66, "crocus_fields"), "councillor_house": (230, 500, 66, "crocus_fields"),
    "old_guild_ruins": (480, 760, 67, "tenrou_jungle"),
    "rune_tower": (-500, 130, 66, "worth_woodsea"), "worth_woodsea": (-700, -40, 67, "worth_woodsea"), "nirvana": (-950, 10, 68, "worth_woodsea"),
}
AT_SEA = {"phantom_lord": (-300, -590), "tenrou_airship": (-1010, -270), "akane_resort": (-420, 380), "galuna_village": (-880, 440), "tower_of_heaven": (-520, 660),
          "dark_guild_hideout": (-200, 830), "east_bridge": (273, -27)}
KINDS = ["magnolia", *dict.fromkeys(v[3] for v in LAND.values())]  # kind 0: the green country round the city
BEACH, ROAD, EDGE, PAD = 100, 101, 102, 128                                 # PAD is added to a kind: nothing grows there

TRAINING = (-385, -160, -240, -15)                               # kept level for the training grounds outside the West Gate

# The coast, as the outline of the land. Beyond the square's round sea the land runs on into the land that is there already.
COAST = [(-1264, -190), (-1130, -170), (-1060, -140), (-960, -120), (-860, -190), (-760, -330), (-655, -392), (-560, -380), (-470, -330), (-380, -345), (-290, -330), (-235, -250),
         (-190, -205), (-90, -200), (-80, -380), (80, -380), (90, -205), (170, -230), (190, -330), (170, -470), (90, -560), (-20, -640), (-150, -700), (-290, -745), (-420, -820), (-560, -860),
         (-700, -930), (-840, -1040), (-900, -1264), (1264, -1264), (1120, -900), (1130, -700), (1100, -480), (1140, -260), (1120, -60), (1060, 120), (1110, 260), (1264, 330), (1264, 520),
         (1090, 560), (980, 690), (900, 860), (960, 1000), (1050, 1264), (560, 1264), (600, 1010), (480, 890), (350, 900), (220, 830), (60, 830), (-60, 790), (-120, 700), (-230, 600), (-260, 470), (-255, 360),
         (-330, 270), (-450, 240), (-600, 225), (-720, 190), (-860, 180), (-980, 170), (-1090, 190), (-1264, 230)]
RIVER = [(150, -420), (215, -330), (262, -200), (276, -90), (274, -20), (285, 70), (310, 150), (325, 215)]
LAKE = (330, 240, 62)
ROADS = [                                                        # x, z points; the first starts where the training grounds' road ends
    [(-325, -28), (-420, -26), (-560, -5), (-600, -20)], [(-420, -26), (-440, 60), (-470, 110)], [(-800, 5), (-860, 15)], [(-1020, 30), (-1120, 20), (-1250, 40)], [(-600, -20), (-650, -30)],
    [(-440, 60), (-330, 180), (-250, 280), (-170, 330), (-125, 420)], [(-60, 560), (0, 610), (50, 640)], [(-60, 480), (60, 470), (180, 480)], [(290, 500), (380, 470), (470, 445)],
    [(110, 750), (250, 790), (420, 770)], [(-500, 170), (-505, 235)],
    [(335, -27), (370, -27)], [(470, -27), (530, 0), (580, 10)], [(425, -80), (430, -190)], [(500, 0), (510, 150), (560, 270), (610, 320)], [(730, 350), (790, 400), (820, 410)], [(545, 440), (600, 400)],
    [(710, 30), (790, 70), (870, 85)], [(710, 0), (820, -60), (905, -140)], [(470, -290), (520, -380), (500, -500), (490, -590)], [(430, -640), (360, -640)], [(300, -690), (330, -800), (390, -880)],
    [(390, -910), (320, -960), (260, -990)], [(80, -980), (20, -940)], [(555, -660), (640, -640), (720, -610)], [(860, -590), (950, -570)], [(830, -660), (870, -770)], [(480, 830), (540, 930), (700, 1040), (840, 1180), (860, 1250)],
    [(640, 80), (640, 250)], [(930, 175), (1000, 280), (1120, 400), (1250, 430)],
]
BARS = [[(-300, -320), (-320, -430), (-305, -515), (-318, -526)], [(-1070, -100), (-1080, -160), (-1038, -225), (-1035, -264)], [(-420, 190), (-425, 260), (-420, 325)], [(-860, 130), (-850, 280), (-800, 350), (-838, 402), (-857, 419)], [(-840, 440), (-790, 425)],
        [(-220, 560), (-360, 600), (-475, 650), (-490, 656)], [(-30, 750), (-90, 790), (-150, 805)]]


def noise(scale, octaves=4, seed=0):
    """Smooth noise about -1..1 over the square."""
    r, out, amp, total = np.random.default_rng(seed), np.zeros((HALF * 2, HALF * 2)), 1, 0
    for o in range(octaves):
        n = int(np.ceil(HALF * 2 / scale)) + 4
        g = r.uniform(-1, 1, (n, n))
        c = np.arange(HALF * 2) / scale + 1
        out += amp * nd.map_coordinates(g, np.meshgrid(c, c, indexing="ij"), order=3)
        total, amp, scale = total + amp, amp / 2, scale / 2
    return out / total * 1.9


def curve(points):
    """Points a block or so apart along a smooth line through these."""
    p = np.array([points[0], *points, points[-1]], float)
    out = []
    for a, b, c, d in zip(p, p[1:], p[2:], p[3:]):
        n = max(2, int(np.hypot(*(c - b)) * 1.3))
        t = np.linspace(0, 1, n, endpoint=False)[:, None]
        out.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t ** 2 + (3 * b - a - 3 * c + d) * t ** 3))
    return np.vstack([*out, p[-1:]])


def away(lines):
    """How far each block is from these lines."""
    m = np.ones((HALF * 2, HALF * 2), bool)
    for line in lines:
        q = np.round(curve(line)).astype(int) + HALF
        q = q[((q >= 0) & (q < HALF * 2)).all(1)]
        m[q[:, 1], q[:, 0]] = False
    return nd.distance_transform_edt(m)


def smooth(a, b, x): return np.clip((x - a) / (b - a), 0, 1) ** 2 * (3 - 2 * np.clip((x - a) / (b - a), 0, 1))


def main():
    from PIL import Image, ImageDraw
    d = np.load(sys.argv[1])
    o = d["top"].shape[0] // 2 - HALF
    top, bed = (d[k][o:o + HALF * 2, o:o + HALF * 2].astype(float) for k in ("top", "bed"))
    z, x = np.mgrid[-HALF:HALF, -HALF:HALF]
    wet = (top == SEA) & (bed < SEA)
    part, _ = nd.label(wet)
    wet = part == part[HALF - 700, HALF + 450]                    # the sea itself, not the moat or the ponds in the city
    wet &= ~((np.abs(x) < 82) & (z > -402) & (z < -190))          # the harbour stays
    wet &= nd.distance_transform_edt(~(nd.binary_opening(bed == 38, iterations=9) & wet)) < 135   # only the round sea dug for the hub, not the wild one beyond
    solid = (top > -60) & ~wet

    img = Image.new("1", (HALF * 2, HALF * 2))
    ImageDraw.Draw(img).polygon([(a + HALF, b + HALF) for a, b in curve(COAST[:] + COAST[:1])], fill=1)
    land = np.array(img)
    shore = np.where(land, nd.distance_transform_edt(land), -nd.distance_transform_edt(~land))
    shore += noise(110, 4, 1) * 26 * smooth(0, 60, np.abs(shore) + 34)
    river = away([RIVER]) - 13 - 4 * noise(60, 2, 2)
    lake = np.hypot(x - LAKE[0], z - LAKE[1]) - LAKE[2] - 12 * noise(50, 2, 3)
    shore = np.minimum(shore, np.minimum(river, lake))
    sites = json.loads((DATA / "quest_world/sites.json").read_text())
    dry = json.loads((DATA / "quest_world/wild_sites.json").read_text())

    # whose country each spot is in: the nearest landmark's, with wandering borders; the city keeps a green belt
    wx, wz = x + 45 * noise(150, 3, 4), z + 45 * noise(150, 3, 5)
    best, kind = np.full(x.shape, 1e9), np.zeros(x.shape, int)
    for name, (sx, sz, _, biome) in LAND.items():
        q = np.hypot(wx - sx, wz - sz) - (60 if name in ("hakobe", "face_canyon") else 0)
        kind, best = np.where(q < best, KINDS.index(biome), kind), np.minimum(best, q)
    city = np.hypot(np.maximum(np.abs(wx + 20) - 190, 0), np.maximum(np.abs(wz - 20) - 210, 0))
    kind[(city < 95) | (best > 330) & (city < 400)] = 0

    # the land: a beach, then rolling hills, higher in some countries, and a mountain range in the north
    hills = {"magnolia": 5, "hakobe_snowfields": 26, "lacrima_vale": 22, "moonlit_glade": 9, "ashen_wastes": 16, "east_forest": 12, "oshibana_woods": 9, "desierto": 10, "clover_canyonlands": 18, "clover_hills": 15,
             "crocus_fields": 7, "tenrou_jungle": 14, "worth_woodsea": 13}
    amp = nd.gaussian_filter(np.choose(kind, [hills[k] for k in KINDS]).astype(float), 28)
    n = noise(150, 5, 6)
    ridge = 1 - np.abs(noise(230, 4, 7))
    h = 63.5 + 4 * smooth(8, 70, shore) + amp * smooth(20, 130, shore) * (.55 + .75 * n)
    north = smooth(-620, -1000, z.astype(float)) * smooth(30, 160, shore) * smooth(1100, 500, np.abs(x + 0.0))
    h += north * np.clip(ridge, 0, 1) ** 2.2 * 78
    mesa = nd.gaussian_filter((kind == KINDS.index("clover_canyonlands")).astype(float), 10)                     # stepped red rock
    step = np.floor(h / 6) * 6 + 6 * smooth(.55, .95, h / 6 % 1)
    h = h * (1 - mesa) + step * mesa
    h = np.where(shore > 0, np.maximum(h, 62 + smooth(0, 10, shore) * 1.6), 62 - np.clip(-shore * .55, 0, 40))

    # level ground for the landmarks, the training grounds and the roads
    pads = np.zeros(x.shape, bool)
    def level(mask, y, reach, done):
        nonlocal h
        far = nd.distance_transform_edt(~mask)
        w = 1 - smooth(0, reach, far)
        if done.any(): w = np.where(mask, 1, w * smooth(0, 14, nd.distance_transform_edt(~done)))       # ground already level stays so
        h = h * (1 - w) + y * w
    for name, (sx, sz, y, _) in sorted(LAND.items(), key=lambda e: -e[1][2]):
        s = dry.get(name) or sites[name]
        a, b = sx + s["origin"][0], sz + s["origin"][2]
        m = (x >= a - 3) & (x < a + s["size"][0] + 3) & (z >= b - 3) & (z < b + s["size"][2] + 3)
        r = np.hypot((x - a - s["size"][0] / 2) / (s["size"][0] / 2 + 4), (z - b - s["size"][2] / 2) / (s["size"][2] / 2 + 4))
        m &= r < 1.22                                              # their corners are empty
        assert name == "oshibana_line" or (shore[m] > 6).mean() > .97, f"{name} stands in the water: {(shore[m] > 6).mean():.2f}"
        assert name == "oshibana_line" or not (pads & m).any() or (pads & m).sum() < 900, f"{name} stands on another landmark"
        level(m & ~pads, y, 46, pads)
        pads |= m
        kind[m & (city > 20)] = KINDS.index(LAND[name][3])
    far = away(ROADS)
    line = nd.gaussian_filter(h, 11)
    w = 1 - smooth(5, 26, far)
    h = np.where((shore > -6) & ~pads, h * (1 - w) + np.maximum(line, 63) * w, h)
    t = (x >= TRAINING[0]) & (x <= TRAINING[2]) & (z >= TRAINING[1]) & (z <= TRAINING[3])
    level(t, 63, 40, pads)
    kind[nd.binary_dilation(t, iterations=30)] = 0

    # sandbars out to the islands, wide enough to walk side by side
    bar = away(BARS) - 3.2 - 1.6 * noise(40, 2, 8)
    h = np.maximum(h, np.where(bar < 14, 63.2 - np.clip(bar, 0, None) ** 1.25 * .7, 0))

    # run into the land that is there already
    gap, (iz, ix) = nd.distance_transform_edt(~solid, return_indices=True)
    there = np.clip(top[iz, ix], 60, 120)
    there = nd.gaussian_filter(np.where(solid, np.clip(top, 60, 120), there), 5)
    ring = np.hypot(x, z) > 700
    w = (1 - smooth(1, 70, gap)) * ring * (shore > 0) * (np.abs(x + 930) + np.abs(z + 560) > 420)
    w *= smooth(0, 14, nd.distance_transform_edt(~pads))
    h = h * (1 - w) + there * w
    h = np.where((gap < 40) & ~ring & (shore > 0), h * smooth(1, 40, gap) + 63.4 * (1 - smooth(1, 40, gap)), h)

    # islands that stand in the sea keep their water
    for name, (sx, sz) in AT_SEA.items():
        if name == "east_bridge": continue
        s = sites[name]
        a, b = sx + s["origin"][0], sz + s["origin"][2]
        m = (x >= a + 8) & (x < a + s["size"][0] - 8) & (z >= b + 8) & (z < b + s["size"][2] - 8)
        assert (shore[m] < 0).mean() > .9 and wet[m].mean() > .75, f"{name} stands on land: {(shore[m] < 0).mean():.2f} {wet[m].mean():.2f}"
        assert name == "akane_resort" or not pads[m].any()

    y = np.round(h).astype(int)
    road = (far < 3.6) & (y > SEA) & ~pads & ~(t & (x > -325))
    code = kind.copy()
    code[(y <= SEA + 1) & (shore < 9) | (bar < 8) & (shore < 3)] = BEACH
    code[road] = np.where(far[road] < 2.6, ROAD, EDGE)
    s = sites["east_bridge"]
    a, b = AT_SEA["east_bridge"][0] + s["origin"][0], AT_SEA["east_bridge"][1] + s["origin"][2]
    pads |= (x >= a - 4) & (x < a + s["size"][0] + 4) & (z >= b - 4) & (z < b + s["size"][2] + 4)        # no trees where the bridge goes
    calm = nd.binary_dilation(pads, iterations=2) | nd.binary_dilation(t, iterations=8)
    code[calm & (code < 100)] += PAD
    y = np.where(wet & (y > 38), y, 0)
    code = np.where(y > 0, code, 0)
    raw = np.stack([np.diff(y.astype(np.uint8), axis=1, prepend=np.uint8(0)), code.astype(np.uint8)]).astype(np.uint8).tobytes()
    (DATA / "quest_world/mainland.bin").write_bytes(gzip.compress(raw, 9, mtime=0))
    (DATA / "quest_world/mainland.json").write_text(json.dumps({
        "about": "The mainland of the Fiore hub map, drawn by tools/art/quest_world/make_mainland.py. mainland.bin holds a height and a kind for every column of the square.",
        "half": HALF, "kinds": KINDS, "beach": BEACH, "road": ROAD, "edge": EDGE, "pad": PAD,
        "land": {k: v[:3] for k, v in LAND.items()}, "sea": AT_SEA}, indent=1) + "\n")
    print("columns raised", int((y > SEA).sum()), "sea bed raised", int(((y > 0) & (y <= SEA)).sum()), "blocks", int(np.where(y > 0, np.maximum(y - bed, 0), 0).sum()), "highest", y.max(),
          "file", (DATA / "quest_world/mainland.bin").stat().st_size)
    if "--draw" in sys.argv: draw(sys.argv[sys.argv.index("--draw") + 1], top, bed, y, code, wet, sites, dry)


COLOURS = {"magnolia": (118, 178, 84), "hakobe_snowfields": (232, 240, 248), "lacrima_vale": (92, 160, 140), "moonlit_glade": (120, 130, 200), "ashen_wastes": (110, 96, 92), "east_forest": (58, 130, 62), "oshibana_woods": (222, 146, 58),
           "desierto": (228, 208, 150), "clover_canyonlands": (196, 98, 48), "clover_hills": (84, 196, 78), "crocus_fields": (226, 150, 190), "tenrou_jungle": (40, 150, 50), "worth_woodsea": (56, 92, 52)}


def draw(path, top, bed, y, code, wet, sites, dry):
    from PIL import Image, ImageDraw
    full = np.where(y > SEA, y, np.where(top > -60, top, SEA)).astype(float)
    col = np.array([COLOURS[k] for k in KINDS] + [(0, 0, 0)] * (256 - len(KINDS)), float)
    col[BEACH], col[ROAD], col[EDGE] = (238, 224, 170), (150, 140, 130), (130, 120, 112)
    base = col[np.where(code >= PAD, code - PAD, code)]
    base[~wet] = (140, 160, 120)
    base[~wet & (bed < SEA) & (top == SEA)] = (40, 100, 170)
    dz, dx = np.gradient(full)
    lit = np.clip(1 + (dx + dz) * -.16, .55, 1.4)[..., None]
    deep = np.where(y > 0, SEA - y, SEA - bed)[..., None]
    out = np.where((wet & (y <= SEA))[..., None], np.array((70, 160, 220)) - np.clip(deep, 0, 24) * np.array((1.8, 3, 2.4)), base * np.where((~wet & (top == SEA))[..., None], 1, lit))
    out[top < -60] = 20
    im = Image.fromarray(np.clip(out, 0, 255).astype(np.uint8))
    d = ImageDraw.Draw(im)
    for group in (LAND, AT_SEA):
        for name, v in group.items():
            s = dry.get(name) if group is LAND else None
            s = s or sites[name]
            a, b = v[0] + s["origin"][0] + HALF, v[1] + s["origin"][2] + HALF
            d.rectangle([a, b, a + s["size"][0], b + s["size"][2]], outline=(255, 255, 255), width=3)
            d.text((a + 6, b + 6), s["title"], fill=(0, 0, 0), stroke_width=2, stroke_fill=(255, 255, 255), font_size=24)
    im.resize((1264, 1264), Image.LANCZOS).save(path)


if __name__ == "__main__": main()
