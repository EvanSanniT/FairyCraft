#!/usr/bin/env python3
"""Draws the Mage's Guidebook item (16x16, original art): a closed red book with gold corners and a star seal.

Run from the repository root: python3 tools/art/guidebook/make_guidebook.py
"""
from pathlib import Path

from PIL import Image

OUT = Path("common/src/main/resources/assets/arcaneguilds/textures/item/guidebook.png")
COLOURS = {
    ".": (0, 0, 0, 0),
    "k": (43, 16, 20, 255),     # outline
    "d": (104, 26, 34, 255),    # cover in shadow
    "r": (156, 38, 46, 255),    # cover
    "l": (196, 66, 64, 255),    # cover in light
    "g": (232, 184, 74, 255),   # gold
    "h": (255, 230, 150, 255),  # gold in light
    "o": (166, 112, 36, 255),   # gold in shadow
    "p": (240, 226, 190, 255),  # pages
    "q": (200, 178, 136, 255),  # pages in shadow
}
ROWS = [
    "................",
    "...kkkkkkkkkk...",
    "..kdghllllllhgk.",
    "..kdglrrrrrrlgk.",
    "..kdlrrrhrrrrrk.",
    "..kdrrrrgrrrrrk.",
    "..kdrrhggghrrrk.",
    "..kdrrrgggrrrrk.",
    "..kdrrrgrgrrrrk.",
    "..kdrrgrrrgrrrk.",
    "..kdrrrrrrrrrrk.",
    "..kdgrrrrrrrrgk.",
    "..kdogrrrrrrgok.",
    "..kkppppppppppk.",
    "..kdqqqqqqqqqqk.",
    "...kkkkkkkkkkk..",
]

img = Image.new("RGBA", (16, 16))
for y, row in enumerate(ROWS):
    assert len(row) == 16, (y, len(row))
    for x, c in enumerate(row):
        img.putpixel((x, y), COLOURS[c])
img.save(OUT)
