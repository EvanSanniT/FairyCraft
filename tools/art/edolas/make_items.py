#!/usr/bin/env python3
"""Draw the Edolas item art (original pixel art, generated).

  textures/item/x_ball.png        16x16  the X-Ball pill
  textures/mob_effect/x_ball.png  18x18  its effect icon
Style: two-tone cel shading, ink outline, a bright core-coloured X (docs/magic/visual-style-guide.md).
Run from the repository root:
    python3 tools/art/edolas/make_items.py
"""
from pathlib import Path
from PIL import Image

ROOT = Path("common/src/main/resources/assets/arcaneguilds/textures")
INK = (22, 18, 31, 255)
LIT, SHADOW, CORE = (232, 211, 106, 255), (176, 140, 58, 255), (255, 248, 214, 255)


def ball(size):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    c = (size - 1) / 2
    r = size / 2 - 1.2
    for y in range(size):
        for x in range(size):
            d = ((x - c) ** 2 + (y - c) ** 2) ** .5
            if d <= r + .5:
                img.putpixel((x, y), INK)
            if d <= r - .6:
                # Light from the upper left: one lit tone, one shadow crescent on the lower right.
                lit = ((x - c + r * .3) ** 2 + (y - c + r * .3) ** 2) ** .5 <= r - .4
                img.putpixel((x, y), LIT if lit else SHADOW)
    # The X, inset from the rim.
    lo, hi = round(c - r * .45), round(c + r * .45)
    for i in range(hi - lo + 1):
        img.putpixel((lo + i, lo + i), CORE)
        img.putpixel((hi - i, lo + i), CORE)
    return img


if __name__ == "__main__":
    for rel, size in (("item/x_ball.png", 16), ("mob_effect/x_ball.png", 18)):
        out = ROOT / rel
        out.parent.mkdir(parents=True, exist_ok=True)
        ball(size).save(out)
        print("wrote", out)
