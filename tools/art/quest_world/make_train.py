#!/usr/bin/env python3
"""Builds the Fiore Railway's train: assets/arcaneguilds/trains/engine.nbt + carriage.nbt.

Both are drawn from ordinary blocks at half their size (RailCarRenderer), so 22 blocks here are 11 in the game. They run
towards +z. y 0 is the bed's top; the wheels aren't in here, the renderer turns those. Original design in the manner of the
show's steam trains: a long dark green boiler with brass bands, red frames, and wood-panelled carriages.

    python3 tools/art/quest_world/make_train.py
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import kit  # noqa: E402

ROOT = Path(__file__).resolve().parents[3]
OUT = ROOT / "common/src/main/resources/assets/arcaneguilds/trains"
GREEN, DARK, RED, BRASS, IRON = "green_concrete", "black_concrete", "red_concrete", "gold_block", "gray_concrete"


def engine():
    s = kit.Site("engine", "Engine", (5, 12), 12, seed=1, depth=0)
    s.box(-3, 2, -11, 3, 2, 8, RED), s.box(-2, 1, -11, 2, 1, 8, DARK)                                    # the frame
    s.box(-4, 3, -10, 4, 3, 8, "red_terracotta"), s.box(-3, 3, -10, 3, 3, 8, DARK)                       # running boards
    for z in range(-3, 9):                                                                              # the boiler, round
        for x in range(-3, 4):
            for y in range(3, 10):
                d = math.hypot(x, y - 6)
                if d <= 3.3: s.set(x, y, z, BRASS if z in (-2, 2, 6) and d > 2.4 else DARK if z > 6 else GREEN)
    for x in range(-3, 4):                                                                              # the smokebox door
        for y in range(3, 10):
            d = math.hypot(x, y - 6)
            if d <= 2.6: s.set(x, y, 9, IRON if d > 1.8 else DARK)
    s.set(0, 6, 9, BRASS), s.set(0, 6, 10, "gold_block")
    s.box(-1, 9, 7, 1, 9, 9 - 1, DARK), s.box(0, 10, 7, 0, 10, 7, DARK)
    for x in (-1, 0, 1):
        for z in (6, 7, 8):                                                                          # the chimney, wider at the top
            if abs(x) + abs(z - 7) < 2: s.box(x, 10, z, x, 11, z, DARK)
            s.set(x, 12, z, "air" if x == 0 and z == 7 else BRASS)
    s.box(-1, 9, 3, 1, 9, 5, GREEN), s.set(0, 10, 4, BRASS)                                             # the steam dome
    s.box(0, 10, 0, 0, 10, 0, BRASS), s.box(0, 9, 0, 0, 9, 0, BRASS)                                    # the whistle
    s.box(-1, 9, 9, 1, 9, 9, IRON), s.set(0, 9, 10, "sea_lantern"), s.set(0, 10, 10, "gold_block"), s.set(-1, 9, 10, BRASS), s.set(1, 9, 10, BRASS)      # the head lamp
    for z, w, y in ((9, 4, 2), (10, 3, 1), (11, 2, 0)):                                                 # the cow catcher
        s.box(-w, 0, z, w, y, z, RED)
        s.box(-w, y, z, w, y, z, BRASS) if z == 9 else None
    for x in (-3, 3): s.set(x, 3, 9, BRASS), s.set(x, 3, 10, IRON)                                      # buffers
    s.box(-4, 3, -10, 4, 9, -4, GREEN), s.box(-3, 4, -9, 3, 9, -5, "air"), s.box(-3, 3, -9, 3, 3, -5, "dark_oak_planks")     # the cab
    s.box(-4, 5, -10, 4, 5, -4, BRASS), s.box(-3, 5, -9, 3, 5, -5, "air")
    for z in (-8, -7, -6):
        for y in (6, 7, 8):
            for x in (-4, 4): s.set(x, y, z, "air" if z < -6 else "glass")
    s.box(-3, 7, -4, -2, 8, -4, "glass"), s.box(2, 7, -4, 3, 8, -4, "glass")
    s.box(-1, 4, -5, 1, 6, -5, DARK), s.set(0, 5, -5, "shroomlight")                                    # the fire
    s.box(-2, 4, -10, 2, 8, -10, "air")
    s.box(-5, 10, -11, 5, 10, -3, "red_terracotta"), s.box(-3, 10, -10, 3, 10, -4, RED)
    s.box(-1, 2, -12, 1, 2, -12, IRON)
    return s


def carriage():
    s = kit.Site("carriage", "Carriage", (5, 12), 11, seed=2, depth=0)
    s.box(-3, 1, -10, 3, 1, 10, DARK), s.box(-4, 2, -10, 4, 2, 10, "spruce_planks")                      # the floor is y 2's top: one block up
    for x in (-1, 0, 1): s.box(x, 2, -10, x, 2, 10, "red_wool" if x == 0 else "red_terracotta")
    for x in (-4, 4):
        s.box(x, 3, -10, x, 4, 10, RED), s.box(x, 5, -10, x, 5, 10, BRASS)
        s.box(x, 6, -10, x, 8, 10, "glass"), s.box(x, 9, -10, x, 9, 10, "spruce_planks")
        for z in range(-10, 11, 4): s.box(x, 3, z, x, 9, z, "dark_oak_planks")
        s.box(x, 2, -10, x, 2, 10, BRASS)
    for z in (-10, 10):
        s.box(-4, 3, z, 4, 9, z, "spruce_planks"), s.box(-4, 5, z, 4, 5, z, BRASS), s.box(-1, 3, z, 1, 7, z, "air"), s.box(-3, 6, z, -2, 8, z, "glass"), s.box(2, 6, z, 3, 8, z, "glass")
        for x in (-4, 4): s.box(x, 3, z, x, 9, z, "dark_oak_planks")
    s.box(-5, 10, -11, 5, 10, 11, "green_concrete"), s.box(-3, 10, -11, 3, 10, 11, "green_terracotta")
    s.box(-2, 11, -10, 2, 11, 10, "green_concrete"), s.box(-1, 11, -9, 1, 11, 9, "green_terracotta")
    for z in range(-8, 9, 8): s.set(0, 9, z, "sea_lantern")                                              # lamps
    for z in range(-8, 9, 4):                                                                           # seats, their backs behind the sitter
        for x in (-3, -2, 2, 3): s.set(x, 3, z, "red_wool"), s.box(x, 3, z - 1, x, 4 + (abs(x) > 2), z - 1, "dark_oak_planks")
    s.box(-1, 2, -12, 1, 2, -11, IRON), s.box(-1, 2, 11, 1, 2, 12, IRON), s.box(-2, 3, -11, 2, 3, -11, DARK), s.box(-2, 3, 11, 2, 3, 11, DARK)
    return s


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    from preview import draw
    for s in (engine(), carriage()):
        row = s.save(OUT)
        draw(s, ROOT / f"build/quest-sites/train-{s.name}.png", sea=False, scale=12)
        print(s.name, row["size"], row["origin"], row["blocks"])


if __name__ == "__main__": main()
