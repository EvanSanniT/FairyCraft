#!/usr/bin/env python3
"""Pictures of the vault map and its five torn pieces, cut from one drawing, with their item models. All art is made here by code.

    python3 tools/art/quest_world/make_vault_map.py      (from the repository root)
"""
import json
import math
import random
from pathlib import Path
from PIL import Image

RES = Path("common/src/main/resources/assets/arcaneguilds")
S = 32
INK, PAPER, SHADE, EDGE = (52, 30, 58, 255), (236, 214, 170, 255), (212, 182, 134, 255), (150, 108, 84, 255)
VIOLET, GOLD, LIGHT, SEA = (126, 74, 168, 255), (232, 189, 69, 255), (255, 240, 176, 255), (120, 164, 190, 255)


def whole():
    r = random.Random(11)
    im = Image.new("RGBA", (S, S))
    for x in range(S):
        for y in range(S):
            wob = round(math.sin(y * .9) * .8), round(math.cos(x * .8) * .8)
            if 2 + wob[0] <= x <= S - 3 + wob[0] and 2 + wob[1] <= y <= S - 3 + wob[1]:
                im.putpixel((x, y), SHADE if r.random() < .16 or min(x, y, S - 1 - x, S - 1 - y) < 5 else PAPER)
    for x in range(5, 12):                                                   # a bay, hills and a way to the door
        for y in range(5, 11):
            if math.hypot(x - 7, y - 7) < 3.6: im.putpixel((x, y), SEA)
    for hx, hy in ((22, 23), (26, 25), (8, 24)):
        for k in range(4): im.putpixel((hx - 3 + k, hy - k), EDGE), im.putpixel((hx + 1 + k, hy - 3 + k), EDGE)
    for i in range(0, 24, 3):
        im.putpixel((5 + round(i * .62), 27 - round(i * .5 + math.sin(i * .5) * 2)), (196, 40, 34, 255))
    for x in range(18, 27):                                                  # the vault: a round golden door
        for y in range(7, 16):
            d = math.hypot(x - 22, y - 11)
            if d < 4.6: im.putpixel((x, y), INK if d > 3.7 else GOLD if d > 2.4 else VIOLET if d > 1 else LIGHT)
    return im


def outlined(im):
    out = im.copy()
    for x in range(S):
        for y in range(S):
            if im.getpixel((x, y))[3] == 0 and any(0 <= x + a < S and 0 <= y + b < S and im.getpixel((x + a, y + b))[3] for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))): out.putpixel((x, y), INK)
    return out


def main():
    base, r = whole(), random.Random(4)
    seeds = [(8, 8), (23, 8), (16, 16), (8, 24), (24, 24)]
    side = {(x, y): min(range(5), key=lambda i: math.hypot(x - seeds[i][0], y - seeds[i][1]) + r.random() * 1.6) for x in range(S) for y in range(S)}
    pictures = {"vault_map": base.copy()}
    for (x, y), i in side.items():                                           # the joins still show
        if any(side.get((x + a, y + b), i) != i for a, b in ((1, 0), (0, 1))) and base.getpixel((x, y))[3] and not math.hypot(x - 22, y - 11) < 4.6: pictures["vault_map"].putpixel((x, y), EDGE)
    for i in range(5):
        im = Image.new("RGBA", (S, S))
        for (x, y), k in side.items():
            tx, ty = x - seeds[i][0] + 16, y - seeds[i][1] + 16
            if k == i and 0 < tx < S - 1 and 0 < ty < S - 1: im.putpixel((tx, ty), base.getpixel((x, y)))
        # bigger, so that a piece fills its slot
        box = im.getbbox()
        cut = im.crop(box)
        f = min((S - 4) / cut.width, (S - 4) / cut.height)
        cut = cut.resize((round(cut.width * f), round(cut.height * f)), 0)
        im = Image.new("RGBA", (S, S))
        im.paste(cut, ((S - cut.width) // 2, (S - cut.height) // 2))
        pictures[f"map_piece_{i + 1}"] = im
    for name, im in pictures.items():
        outlined(im).save(RES / f"textures/item/{name}.png")
        (RES / f"models/item/{name}.json").write_text(json.dumps({"parent": "minecraft:item/generated", "textures": {"layer0": f"arcaneguilds:item/{name}"}}, indent=2) + "\n")


if __name__ == "__main__":
    main()
