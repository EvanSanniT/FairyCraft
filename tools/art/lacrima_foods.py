"""Step 4.11: 16x16 icons for the five lacrima foods (original pixel art). Run from the repo root."""
from PIL import Image

OUT = 'common/src/main/resources/assets/arcaneguilds/textures/item/'
CY, CYD, CYL = (127, 232, 240), (58, 160, 190), (210, 252, 255)
O = (40, 28, 22)


def img():
    return Image.new('RGBA', (16, 16), (0, 0, 0, 0))


def px(im, pts, c):
    for x, y in pts: im.putpixel((x, y), c + (255,) if len(c) == 3 else c)


def rect(im, x0, y0, x1, y1, c):
    px(im, [(x, y) for x in range(x0, x1 + 1) for y in range(y0, y1 + 1)], c)


def outline(im):
    a = im.copy()
    for x in range(16):
        for y in range(16):
            if a.getpixel((x, y))[3]: continue
            if any(0 <= x + dx < 16 and 0 <= y + dy < 16 and a.getpixel((x + dx, y + dy))[3]
                   for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                im.putpixel((x, y), O + (255,))


def shard(im, x, y):
    px(im, [(x, y), (x, y + 1), (x + 1, y + 1)], CY)
    px(im, [(x, y - 1)], CYL)
    px(im, [(x + 1, y + 2)], CYD)


# Lacrima Bread: a loaf with crystal flecks
im = img()
rect(im, 2, 7, 13, 11, (196, 140, 72)); rect(im, 3, 6, 12, 6, (214, 164, 92)); rect(im, 3, 12, 12, 12, (150, 98, 48))
rect(im, 4, 5, 11, 5, (226, 184, 112))
for x in (4, 7, 10): px(im, [(x, 8), (x + 1, 7)], CY)
outline(im); im.save(OUT + 'lacrima_bread.png')

# Ether Stew: bowl with glowing blue stew
im = img()
rect(im, 2, 8, 13, 9, (120, 80, 48)); rect(im, 3, 10, 12, 11, (104, 68, 40)); rect(im, 5, 12, 10, 12, (88, 56, 32))
rect(im, 3, 7, 12, 7, CYD); rect(im, 4, 6, 11, 6, CY)
px(im, [(6, 5), (9, 4), (7, 3)], CYL)
outline(im); im.save(OUT + 'ether_stew.png')

# Shard Candy: a wrapped crystal sweet
im = img()
rect(im, 6, 6, 9, 9, CY); px(im, [(6, 6), (7, 6)], CYL); px(im, [(9, 9), (8, 9)], CYD)
px(im, [(3, 5), (4, 6), (5, 7), (3, 8), (4, 7)], (232, 96, 140)); px(im, [(12, 10), (11, 9), (10, 8), (12, 7), (11, 8)], (232, 96, 140))
outline(im); im.save(OUT + 'shard_candy.png')

# Glowcap Skewer: stick with glowing mushroom caps
im = img()
for i in range(12): px(im, [(2 + i, 13 - i)], (150, 110, 70))
for cx, cy in ((5, 10), (8, 7), (11, 4)):
    rect(im, cx - 1, cy - 1, cx + 1, cy, (92, 210, 170)); px(im, [(cx, cy - 2)], (180, 255, 220)); px(im, [(cx - 1, cy + 1), (cx + 1, cy + 1)], CYD)
outline(im); im.save(OUT + 'glowcap_skewer.png')

# Crystal Honey Tart: golden tart with a crystal on top
im = img()
rect(im, 2, 9, 13, 12, (200, 140, 60)); rect(im, 3, 8, 12, 8, (236, 186, 70)); rect(im, 4, 7, 11, 7, (248, 206, 92))
px(im, [(x, 12) for x in range(2, 14, 2)], (170, 112, 44))
shard(im, 7, 4)
outline(im); im.save(OUT + 'crystal_honey_tart.png')
print('ok')
