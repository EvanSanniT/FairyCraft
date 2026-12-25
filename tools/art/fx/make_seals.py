#!/usr/bin/env python3
"""Draw the FairyCraft school seals (original geometric art, generated).

Each seal has three 128x128 layers on textures/fx/seals.png: an outer ring with glyph
marks (spins one way), a middle polygon or star (spins the other way) and the school's
emblem (stays upright so it reads from 15 blocks). Lines are the school's primary and
core colours over the dark ink outline. Run from the repository root:
    python3 tools/art/fx/make_seals.py
Order must match SchoolFx.java: 20 Phase 1 schools, 4 made by generate_step21.java (kept from the
sheet as they are), then OWN, the circles of schools that used to borrow another school's
(SchoolFx.OWN_SEALS). The sheet has room for 42.
"""
import math, random
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageChops

S = 128          # tile size
K = 4            # supersampling
INK = (22, 18, 31, 255)
OUT = Path("common/src/main/resources/assets/arcaneguilds/textures/fx/seals.png")

def hx(c):
    c = c.lstrip("#"); return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) + (255,)

# id, core, primary, edge, polygon sides (negative = star), ring style, glyph count, emblem
SCHOOLS = [
    ("ice_make", "#E7FAFF", "#65DAFF", "#1B5E8C", 6, "double", 12, "snowflake"),
    ("water", "#AAFCF0", "#3FAAFF", "#14407A", 0, "wave", 10, "waves"),
    ("fire", "#FFE08A", "#FF6A1A", "#7A1E06", -5, "double", 10, "flame"),
    ("wind", "#E0FFAF", "#79D995", "#2C6B45", 3, "dashed", 9, "swirl"),
    ("lightning", "#FFF09B", "#FFD43B", "#BCA0FF", -4, "ticks", 16, "bolt"),
    ("earth", "#FFE8A0", "#DF9650", "#5B3A1E", 4, "thick", 8, "mountain"),
    ("sword_magic", "#FFFFFF", "#C9D3E0", "#C0392B", -8, "double", 8, "swords"),
    ("card_magic", "#FFF3C4", "#E74C3C", "#2C1A12", 4, "dots", 13, "card"),
    ("guns_magic", "#FFF7D6", "#F5B041", "#4A3B2A", 0, "ticks", 24, "crosshair"),
    ("beast", "#FFE0B2", "#8D6E63", "#3E2723", 3, "thick", 6, "claws"),
    ("demon", "#F8C8FF", "#6A1B9A", "#1A0526", -6, "spiked", 12, "horns"),
    ("celestial_spirit", "#FFF8E1", "#F4D03F", "#1F3A93", -5, "dots", 12, "key"),
    ("solid_script", "#FFFFFF", "#5DADE2", "#1B2631", 4, "double", 14, "letter"),
    ("script_magic", "#E8D7FF", "#8E44AD", "#1B1036", 8, "runes", 16, "rune"),
    ("animal_soul", "#FFFFFF", "#F5B7B1", "#6E2C00", 0, "dots", 10, "feather"),
    ("seith_magic", "#D4FFE9", "#1ABC9C", "#0B3D2E", 5, "dashed", 10, "soul"),
    ("edolas_staves", "#F2F3F4", "#9B59B6", "#17202A", 5, "double", 5, "staves"),
    ("dynamic_ice_make", "#F0FBFF", "#A9CCE3", "#2E4053", 6, "wave", 12, "wings"),
    ("gravity_sword", "#F5EEF8", "#7D3C98", "#0B0B1A", -3, "thick", 9, "gravity"),
    ("heavenly_body", "#FFFFFF", "#D6EAF8", "#0B1A3A", -7, "dots", 14, "stars"),
]

# Middle "fangs" = Dragon Slayer, "rays" = God Slayer, "horned" = Devil Slayer.
OWN = [
    ("fire_dragon_slayer", "#FFD66B", "#F2381A", "#7A1E06", "fangs", "spiked", 9, "dragon"),
    ("iron_dragon_slayer", "#F4F8FF", "#8E98A8", "#2E333C", "fangs", "thick", 8, "dragon"),
    ("sky_dragon_slayer", "#FFFFFF", "#8FE6E0", "#2C6B65", "fangs", "wave", 9, "dragon"),
    ("lightning_dragon_slayer", "#FFFBD0", "#FFC81E", "#7A5A00", "fangs", "ticks", 18, "dragon"),
    ("shadow_dragon_slayer", "#D9C2FF", "#5A3A8C", "#160A28", "fangs", "double", 7, "dragon"),
    ("white_dragon_slayer", "#FFFFFF", "#FFE9A0", "#A08A3C", "fangs", "dots", 16, "dragon"),
    ("poison_dragon_slayer", "#E9FFB0", "#8CC63F", "#4A1E5A", "fangs", "dashed", 9, "dragon"),
    ("fire_god_slayer", "#FFB9A0", "#4A2030", "#120508", "rays", "spiked", 10, "flame"),
    ("lightning_god_slayer", "#E6D6FF", "#3A2C5E", "#0D0818", "rays", "ticks", 20, "bolt"),
    ("sky_god_slayer", "#D6F0FF", "#2C4256", "#0A1218", "rays", "wave", 10, "swirl"),
    ("ice_devil_slayer", "#F2FAFF", "#7FA8FF", "#2A1E5C", "horned", "spiked", 13, "snowflake"),
    ("arc_of_time", "#FFF6DC", "#E8B253", "#5C3A10", 0, "ticks", 12, "clock"),
    ("arc_of_embodiment", "#FFF8DC", "#D9A53A", "#4A3208", 6, "double", 12, "eye"),
    ("memory_make", "#F0E0FF", "#B465E8", "#3A1458", 5, "runes", 18, "book"),
    ("crash", "#FFFFFF", "#C79BF0", "#4A2470", 4, "thick", 4, "cubes"),
    # Coloured fires of the Fire mages.
    ("purple_fire", "#FFDD92", "#B04BFF", "#3A0F5C", -5, "double", 10, "flame"),
    ("blue_fire", "#E8F8FF", "#3F98FF", "#10305C", -5, "double", 10, "flame"),
    ("yellow_fire", "#FFFFE0", "#F2D81E", "#5C5200", -5, "double", 10, "flame"),
]

def canvas():
    return Image.new("RGBA", (S * K, S * K), (0, 0, 0, 0))

C = S * K / 2
SCALE = 1.0             # emblems are drawn larger so they read from 15 blocks
def P(x, y):            # unit coords (-1..1) to pixels
    return (C + x * C * 0.94 * SCALE, C + y * C * 0.94 * SCALE)

def line(d, pts, col, w):
    d.line([P(*p) for p in pts], fill=col, width=int(w * K), joint="curve")

def circle(d, r, col, w):
    d.ellipse([P(-r, -r), P(r, r)], outline=col, width=int(w * K))

def glyph(d, cx, cy, size, rnd, col, w):
    # A small original rune: 2-3 strokes snapped to a 3x3 grid.
    grid = [(gx, gy) for gx in (-1, 0, 1) for gy in (-1, 0, 1)]
    for _ in range(rnd.randint(2, 3)):
        a, b = rnd.sample(grid, 2)
        line(d, [(cx + a[0] * size, cy + a[1] * size), (cx + b[0] * size, cy + b[1] * size)], col, w)

def outer(s, rnd):
    _, core, prim, edge, sides, style, glyphs, _e = s
    img = canvas(); d = ImageDraw.Draw(img)
    p, c = hx(prim), hx(core)
    circle(d, 0.98, p, 3)
    if style in ("double", "wave", "runes"): circle(d, 0.86, c, 1.6)
    if style == "thick": circle(d, 0.9, p, 5)
    if style == "dashed":
        for i in range(24):
            a0, a1 = i * math.tau / 24, (i + 0.55) * math.tau / 24
            d.arc([P(-0.88, -0.88), P(0.88, 0.88)], math.degrees(a0), math.degrees(a1), fill=c, width=int(2.4 * K))
    if style == "ticks":
        for i in range(glyphs):
            a = i * math.tau / glyphs
            line(d, [(math.cos(a) * 0.84, math.sin(a) * 0.84), (math.cos(a) * 0.94, math.sin(a) * 0.94)], c, 2)
    if style == "dots":
        for i in range(glyphs):
            a = i * math.tau / glyphs; x, y = P(math.cos(a) * 0.88, math.sin(a) * 0.88); r = 2.6 * K
            d.ellipse([x - r, y - r, x + r, y + r], fill=c)
    if style == "spiked":
        for i in range(glyphs):
            a = i * math.tau / glyphs; b = a + math.tau / glyphs / 2
            line(d, [(math.cos(a) * 0.86, math.sin(a) * 0.86), (math.cos(b) * 0.98, math.sin(b) * 0.98)], c, 1.8)
    if style == "wave":
        pts = [((0.8 + 0.035 * math.sin(i * 0.5)) * math.cos(i * math.tau / 120),
                (0.8 + 0.035 * math.sin(i * 0.5)) * math.sin(i * math.tau / 120)) for i in range(121)]
        line(d, pts, p, 1.8)
    # glyph band
    if style not in ("ticks", "dots"):
        for i in range(glyphs):
            a = (i + 0.5) * math.tau / glyphs
            glyph(d, math.cos(a) * 0.74, math.sin(a) * 0.74, 0.035, rnd, c, 1.4)
    circle(d, 0.64, p, 2)
    return img

def middle(s, rnd):
    _, core, prim, edge, sides, style, glyphs, _e = s
    img = canvas(); d = ImageDraw.Draw(img)
    p, c = hx(prim), hx(core)
    if isinstance(sides, str):
        circle(d, 0.6, p, 2.4); circle(d, 0.36, c, 1.2)
        n = {"fangs": 8, "rays": 12, "horned": 6}[sides]
        for i in range(n):
            a = i * math.tau / n - math.pi / 2
            half = .5 * math.tau / n * (.62 if sides != "rays" else .4)
            base, tip = (.59, .4) if sides == "fangs" else (.37, .57)
            lean = .16 if sides == "fangs" else .3 * (1 if i % 2 else -1) if sides == "horned" else 0
            pts = [(math.cos(a - half) * base, math.sin(a - half) * base), (math.cos(a + lean) * tip, math.sin(a + lean) * tip),
                   (math.cos(a + half) * base, math.sin(a + half) * base)]
            d.polygon([P(*q) for q in pts], fill=c if sides != "fangs" and i % 2 else p)
            line(d, pts, c, 1)
        return img
    n = abs(sides)
    if n == 0:
        circle(d, 0.58, p, 2.2); circle(d, 0.5, c, 1.2)
    elif sides > 0:
        pts = [(math.cos(i * math.tau / n - math.pi / 2) * 0.6, math.sin(i * math.tau / n - math.pi / 2) * 0.6) for i in range(n + 1)]
        line(d, pts, p, 2.6)
        pts = [(math.cos((i + .5) * math.tau / n - math.pi / 2) * 0.6, math.sin((i + .5) * math.tau / n - math.pi / 2) * 0.6) for i in range(n + 1)]
        line(d, pts, c, 1.4)
    else:
        step = 2 if n % 2 else (n // 2 - 1 if n > 4 else 1)
        if n in (4, 6, 8):  # two overlapping polygons
            for off in (0, 0.5):
                m = n // 2
                pts = [(math.cos((i + off * (2 if m > 2 else 1)) * math.tau / m - math.pi / 2) * 0.6,
                        math.sin((i + off * (2 if m > 2 else 1)) * math.tau / m - math.pi / 2) * 0.6) for i in range(m + 1)]
                if m == 2:
                    pts = [(math.cos(a) * 0.6, math.sin(a) * 0.6) for a in (off * math.pi / 2, off * math.pi / 2 + math.pi)]
                line(d, pts, p if off == 0 else c, 2.2)
        else:
            pts = [(math.cos(i * step * math.tau / n - math.pi / 2) * 0.6, math.sin(i * step * math.tau / n - math.pi / 2) * 0.6) for i in range(n + 1)]
            line(d, pts, p, 2.4)
    circle(d, 0.36, c, 1.2)
    return img

def emblem(s, rnd):
    name, core, prim, edge, *_ , kind = s
    img = canvas(); d = ImageDraw.Draw(img)
    p, c, e = hx(prim), hx(core), hx(edge)
    W = 4.5
    def L(pts, col=c, w=W): line(d, pts, col, w)
    def poly(pts, col):
        d.polygon([P(*q) for q in pts], fill=col)
    if kind == "snowflake":
        for i in range(6):
            a = i * math.pi / 3; ca, sa = math.cos(a), math.sin(a)
            L([(0, 0), (ca * .3, sa * .3)])
            for t in (.17,):
                for sgn in (-1, 1):
                    b = a + sgn * 0.6
                    L([(ca * t, sa * t), (ca * t + math.cos(b) * .09, sa * t + math.sin(b) * .09)], c, 3)
    elif kind == "waves":
        for k, y in enumerate((-.12, 0, .12)):
            L([(x / 10 * .32 - .16, y + .04 * math.sin(x * 1.2 + k)) for x in range(11)])
    elif kind == "flame":
        poly([(.03, -.34), (.07, -.2), (.15, -.1), (.17, -.2), (.24, -.04), (.23, .12), (.14, .24), (0, .3), (-.14, .24),
              (-.23, .12), (-.22, -.02), (-.14, -.13), (-.12, -.02), (-.05, -.12), (-.04, -.24)], p)
        poly([(.01, -.08), (.1, .06), (.1, .16), (0, .24), (-.1, .16), (-.09, .07), (-.04, .08)], c)
    elif kind == "swirl":
        for k in range(3):
            pts = []
            for i in range(14):
                a = k * math.tau / 3 + i * 0.22; r = .04 + i * .019
                pts.append((math.cos(a) * r, math.sin(a) * r))
            L(pts, c, 3.6)
    elif kind == "bolt":
        poly([(.06, -.32), (-.14, .02), (0, .02), (-.08, .32), (.16, -.06), (.02, -.06), (.12, -.32)], c)
    elif kind == "mountain":
        poly([(-.3, .2), (-.1, -.18), (.02, -.02), (.12, -.26), (.32, .2)], p)
        poly([(.12, -.26), (.19, -.12), (.05, -.1)], c)
    elif kind == "swords":
        for sgn in (-1, 1):
            L([(-.22 * sgn, .24), (.22 * sgn, -.24)], c, 4)
            L([(-.16 * sgn - .06, .1), (-.16 * sgn + .06, .2)], e, 4)
    elif kind == "card":
        poly([(-.16, -.26), (.16, -.26), (.16, .26), (-.16, .26)], c)
        poly([(0, -.14), (.09, 0), (0, .14), (-.09, 0)], p)
    elif kind == "crosshair":
        circle(d, .2, c, 3.5)
        for a in range(4):
            ca, sa = math.cos(a * math.pi / 2), math.sin(a * math.pi / 2)
            L([(ca * .1, sa * .1), (ca * .3, sa * .3)], c, 3.5)
    elif kind == "claws":
        for k in (-1, 0, 1):
            L([(-.18 + k * .1, -.24), (.06 + k * .1, .24)], c, 4.5)
    elif kind == "horns":
        L([(-.24, -.26), (-.16, -.04), (0, .06), (.16, -.04), (.24, -.26)], c, 4.5)
        poly([(0, .02), (.07, .14), (0, .28), (-.07, .14)], p)
    elif kind == "key":
        circle(d, .1, c, 4)
        L([(0, .1), (0, .32)], c, 4); L([(0, .22), (.08, .22)], c, 4); L([(0, .3), (.08, .3)], c, 4)
    elif kind == "letter":
        L([(-.16, .24), (0, -.24), (.16, .24)], c, 5); L([(-.09, .06), (.09, .06)], c, 4)
    elif kind == "rune":
        L([(0, -.28), (0, .28)], c, 4); L([(0, -.1), (.16, -.24)], c, 4); L([(0, .06), (-.16, -.08)], c, 4); L([(0, .2), (.14, .3)], c, 4)
    elif kind == "feather":
        L([(.2, -.26), (-.2, .26)], c, 3)
        for t in range(1, 6):
            x, y = .2 - t * .07, -.26 + t * .09
            L([(x, y), (x + .1, y + .06)], c, 2.6); L([(x, y), (x - .06, y - .1)], c, 2.6)
    elif kind == "soul":
        poly([(0, -.3), (.14, -.04), (.16, .14), (0, .26), (-.16, .14), (-.14, -.04)], p)
        for sx in (-.06, .06):
            x, y = P(sx, .06); r = 2.6 * K; d.ellipse([x - r, y - r, x + r, y + r], fill=c)
    elif kind == "staves":
        for k in range(5):
            a = -math.pi / 2 + (k - 2) * 0.32
            L([(0, .26), (math.cos(a) * .32, .26 + math.sin(a) * .56)], c, 3.4)
    elif kind == "wings":
        L([(-.3, -.1), (-.12, .04), (0, -.08), (.12, .04), (.3, -.1)], c, 4)
        L([(-.22, .06), (0, .2), (.22, .06)], c, 3)
    elif kind == "gravity":
        for k, y in enumerate((-.2, -.06, .08)):
            L([(-.18, y), (0, y + .1), (.18, y)], c, 4)
        L([(-.22, .26), (.22, .26)], c, 4)
    elif kind == "dragon":  # a dragon's head from the front: horns, brow, snout, slit eyes
        half = [(0, -.1), (.07, -.16), (.14, -.34), (.17, -.14), (.27, -.12), (.17, .02), (.13, .12), (.07, .28), (0, .33)]
        poly(half + [(-x, y) for x, y in reversed(half)], p)
        L(half + [(-x, y) for x, y in reversed(half)], c, 1.6)
        for g in (-1, 1):
            poly([(.035 * g, .05), (.13 * g, -.05), (.1 * g, .05)], c)
            L([(.03 * g, .24), (.045 * g, .19)], c, 1.6)
        poly([(0, -.02), (.03, .1), (0, .16), (-.03, .1)], c)
    elif kind == "clock":
        circle(d, .27, c, 3.5)
        for k in range(12):
            a = k * math.tau / 12
            L([(math.cos(a) * .2, math.sin(a) * .2), (math.cos(a) * .24, math.sin(a) * .24)], p, 2)
        L([(0, .03), (0, -.18)], c, 3.4); L([(0, 0), (.12, .08)], p, 4)
    elif kind == "eye":  # what the mind sees becomes real
        arc = [(x / 10 * .3, -.17 * math.cos(x / 10 * math.pi / 2)) for x in range(-10, 11)]
        L(arc, c, 3.6); L([(x, -y) for x, y in arc], c, 3.6)
        poly([(0, -.15), (.09, 0), (0, .15), (-.09, 0)], p)
        poly([(0, -.06), (.035, 0), (0, .06), (-.035, 0)], c)
        for x, y in ((-.16, .2), (0, .24), (.16, .2)): L([(x, y), (x * 1.2, y + .09)], p, 3)
    elif kind == "book":
        for g in (-1, 1):
            poly([(0, -.12), (.28 * g, -.2), (.28 * g, .16), (0, .24)], p)
            L([(0, -.12), (.28 * g, -.2), (.28 * g, .16), (0, .24)], c, 3)
            for y in (-.06, .03, .12): L([(.06 * g, y), (.21 * g, y - .045)], c, 2)
        L([(0, -.12), (0, .24)], c, 3)
    elif kind == "cubes":  # Crash: a square coming apart along a net of lines
        for x in range(3):
            for y in range(3):
                g = .02 + .035 * (x + 2 - y)
                X, Y = (x - 1) * (.15 + g * .55), (y - 1) * (.15 + g * .55)
                poly([(X - .06, Y - .06), (X + .06, Y - .06), (X + .06, Y + .06), (X - .06, Y + .06)], c if (x + y) % 2 else p)
    elif kind == "stars":
        pts = [(-.24, .14), (-.1, -.06), (.06, .02), (.2, -.2), (.14, .2)]
        L(pts[:4], c, 2.2); L([pts[2], pts[4]], c, 2.2)
        for x, y in pts:
            X, Y = P(x, y); r = 4.2 * K; d.ellipse([X - r, Y - r, X + r, Y + r], fill=c)
    return img

def inked(img):
    # Dark ink outline under every line, then downsample.
    a = img.split()[3]
    grown = a.filter(ImageFilter.MaxFilter(K * 2 + 1)).filter(ImageFilter.MaxFilter(K * 2 + 1))
    ink = Image.new("RGBA", img.size, INK); ink.putalpha(grown)
    ink.alpha_composite(img)
    return ink.resize((S, S), Image.LANCZOS)

def main():
    cols = 8
    sheet = Image.new("RGBA", (S * cols, S * 16), (0, 0, 0, 0))
    first, own = len(SCHOOLS), len(SCHOOLS) + 4
    with Image.open(OUT) as old:
        for k in range(first * 3, own * 3):
            box = ((k % cols) * S, (k // cols) * S)
            sheet.paste(old.convert("RGBA").crop(box + (box[0] + S, box[1] + S)), box)
    for i, s in [*enumerate(SCHOOLS), *enumerate(OWN, own)]:
        rnd = random.Random(1000 + i * 17)
        global SCALE
        SCALE = 1.0
        layers = [outer(s, rnd), middle(s, rnd)]
        SCALE = 1.4
        layers.append(emblem(s, rnd))
        SCALE = 1.0
        for j, layer in enumerate(layers):
            k = i * 3 + j
            sheet.paste(inked(layer), ((k % cols) * S, (k // cols) * S))
    sheet.save(OUT)
    print(f"wrote {OUT}: {own + len(OWN)} seals x 3 layers")

if __name__ == "__main__":
    main()
