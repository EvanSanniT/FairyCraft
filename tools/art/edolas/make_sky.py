#!/usr/bin/env python3
"""Draw the Edolas sky bodies (original art, generated).

Five 64x64 tiles in one row on textures/environment/edolas_sky.png:
  0 the great pale moon, 1 lavender moon, 2 amber moon, 3 blue moon, 4 faint ringed planet.
Style follows docs/magic/visual-style-guide.md: two-tone cel shading (one lit tone, one shadow
crescent, no gradients), a dark ink outline and a few flat crater spots.
Run from the repository root:
    python3 tools/art/edolas/make_sky.py
Order must match EdolasSky.Body.
"""
import math, random
from pathlib import Path
from PIL import Image, ImageDraw

T, K = 64, 4                       # tile size, supersampling
INK = (22, 18, 31, 255)
OUT = Path("common/src/main/resources/assets/arcaneguilds/textures/environment/edolas_sky.png")

def hx(c, a=255):
    c = c.lstrip("#"); return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) + (a,)

def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (c[3],)

# name, lit colour, shadow factor, crater count, seed
MOONS = [
    ("great", "#EEF0E2", .74, 7, 11),
    ("lavender", "#C9A7F5", .70, 4, 23),
    ("amber", "#F2B84B", .68, 4, 37),
    ("blue", "#9FD3F0", .70, 4, 41),
]

def moon(lit, f, craters, seed):
    S = T * K
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    r = S * .44; c = S / 2
    lit = hx(lit); dark = shade(lit, f)
    d.ellipse([c - r, c - r, c + r, c + r], fill=INK)
    ri = r - 2.2 * K
    d.ellipse([c - ri, c - ri, c + ri, c + ri], fill=dark)
    # Lit face: the disc where it overlaps a copy nudged toward the light (upper left), which leaves
    # a single shadow crescent on the lower right.
    o = ri * .3
    a = Image.new("L", (S, S), 0); ImageDraw.Draw(a).ellipse([c - ri, c - ri, c + ri, c + ri], fill=255)
    b = Image.new("L", (S, S), 0); ImageDraw.Draw(b).ellipse([c - ri - o, c - ri - o, c + ri - o, c + ri - o], fill=255)
    from PIL import ImageChops
    mask = ImageChops.multiply(a, b)
    img.paste(Image.new("RGBA", (S, S), lit), (0, 0), mask)
    rnd = random.Random(seed)
    for _ in range(craters):
        a = rnd.uniform(0, 2 * math.pi); dist = rnd.uniform(0, ri * .7)
        cr = rnd.uniform(ri * .08, ri * .2)
        x = c + math.cos(a) * dist; y = c + math.sin(a) * dist
        col = shade(lit, f * 1.06) if mask.getpixel((int(x), int(y))) else shade(dark, .86)
        d.ellipse([x - cr, y - cr, x + cr, y + cr], fill=col)
    return img.resize((T, T), Image.LANCZOS)

def planet():
    S = T * K
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = S / 2; r = S * .26
    body = hx("#E9C6A6"); dark = shade(body, .72); ring = hx("#F6E7C8"); ink = INK
    def ringband(back):
        layer = Image.new("RGBA", (S, S), (0, 0, 0, 0)); ld = ImageDraw.Draw(layer)
        w, h = S * .47, S * .12
        ld.ellipse([c - w, c - h, c + w, c + h], outline=ink, width=int(5 * K))
        ld.ellipse([c - w + 2 * K, c - h + 2 * K, c + w - 2 * K, c + h - 2 * K], outline=ring, width=int(2 * K))
        return layer.rotate(-18, resample=Image.BICUBIC, center=(c, c))
    img.alpha_composite(ringband(True))
    d = ImageDraw.Draw(img)
    d.ellipse([c - r, c - r, c + r, c + r], fill=ink)
    ri = r - 2.2 * K
    d.ellipse([c - ri, c - ri, c + ri, c + ri], fill=dark)
    d.chord([c - ri, c - ri, c + ri, c + ri], 120, 330, fill=body)
    for k, y in enumerate((-.35, .05, .4)):
        d.line([c - ri * .8, c + ri * y, c + ri * .8, c + ri * y], fill=shade(body, .86), width=int(2 * K))
    front = Image.new("RGBA", (S, S), (0, 0, 0, 0)); fd = ImageDraw.Draw(front)
    w, h = S * .47, S * .12
    fd.ellipse([c - w, c - h, c + w, c + h], outline=ink, width=int(5 * K))
    fd.ellipse([c - w + 2 * K, c - h + 2 * K, c + w - 2 * K, c + h - 2 * K], outline=ring, width=int(2 * K))
    fd.rectangle([0, 0, S, c + 1], fill=(0, 0, 0, 0))
    img.alpha_composite(front.rotate(-18, resample=Image.BICUBIC, center=(c, c)))
    return img.resize((T, T), Image.LANCZOS)

if __name__ == "__main__":
    sheet = Image.new("RGBA", (T * 5, T), (0, 0, 0, 0))
    for i, (_, lit, f, n, seed) in enumerate(MOONS):
        sheet.alpha_composite(moon(lit, f, n, seed), (i * T, 0))
    sheet.alpha_composite(planet(), (4 * T, 0))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(OUT)
    print("wrote", OUT)
