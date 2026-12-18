#!/usr/bin/env python3
"""Draw the Anima Fragment item (E1.6; original 16x16 pixel art, generated).

A tilted crystal shard in the Edolas greens: lit left face, shadow right face, ink outline, a few core
highlights (docs/magic/visual-style-guide.md). Run from the repository root:
    python3 tools/art/edolas/make_fragment.py
"""
from pathlib import Path
from PIL import Image

OUT = Path("common/src/main/resources/assets/arcaneguilds/textures/item/anima_fragment.png")
INK = (22, 18, 31, 255)
LIT, SHADOW, CORE = (127, 209, 75, 255), (63, 132, 58, 255), (216, 242, 160, 255)
# (left, right) x span of each row, top to bottom.
ROWS = [(7, 8), (6, 9), (6, 9), (5, 10), (5, 10), (5, 11), (4, 11), (4, 11), (4, 11), (5, 11), (5, 10),
        (6, 10), (6, 9), (7, 9)]


def fragment():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for i, (l, r) in enumerate(ROWS):
        y = 1 + i
        mid = (l + r) // 2 + (1 if i > 6 else 0)
        for x in range(l, r + 1):
            edge = x in (l, r) or i in (0, len(ROWS) - 1)
            img.putpixel((x, y), INK if edge else (LIT if x <= mid else SHADOW))
    for y, x in ((4, 7), (5, 7), (6, 6), (9, 6)):
        img.putpixel((x, y), CORE)
    return img


if __name__ == "__main__":
    OUT.parent.mkdir(parents=True, exist_ok=True)
    fragment().save(OUT)
    print("wrote", OUT)
