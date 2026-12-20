#!/usr/bin/env python3
"""Step 4.8: the Second Origin seal marks, an original 64x64 overlay in the player skin layout.

White on transparent so the game tints it with the school's colour. Thin rune lines run down the torso, arms and
legs, with a small seal (a diamond in a ring) over the heart and on each forearm. The head stays clear.
"""
from pathlib import Path
from PIL import Image

OUT = Path(__file__).resolve().parents[3] / "common/src/main/resources/assets/arcaneguilds/textures/entity/powerup/second_origin_seals.png"
W = (255, 255, 255, 255)
SOFT = (255, 255, 255, 150)

im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
px = im.load()


def line(x, y0, y1, c=W):
    for y in range(y0, y1):
        px[x, y] = c


def seal(cx, cy):
    for dx, dy in ((0, -2), (1, -1), (2, 0), (1, 1), (0, 2), (-1, 1), (-2, 0), (-1, -1)):
        px[cx + dx, cy + dy] = W
    px[cx, cy] = SOFT


# Torso front (20..28 x 20..32): a centre line, a seal over the heart, rune ticks.
line(23, 21, 32)
seal(25, 23)
for y in (26, 29):
    px[21, y] = W; px[22, y] = SOFT; px[26, y] = SOFT; px[27, y] = W
# Torso back (32..40 x 20..32): a spine line and a seal between the shoulders.
line(35, 21, 32)
seal(36, 23)
# Right arm (44..48 front, 40..52 around, 20..32) and left arm (36..40 front, 32..48 around, 52..64).
for x0, y0 in ((44, 20), (36, 52)):
    line(x0 + 1, y0, y0 + 12, SOFT)
    line(x0 + 2, y0 + 3, y0 + 12)
    seal(x0 + 2, y0 + 8)
# Legs: right (4..8 front, 20..32), left (20..24 front, 52..64).
for x0, y0 in ((4, 20), (20, 52)):
    line(x0 + 1, y0 + 1, y0 + 10)
    px[x0 + 2, y0 + 4] = SOFT
    px[x0, y0 + 7] = SOFT
im.save(OUT)
print("wrote", OUT)
