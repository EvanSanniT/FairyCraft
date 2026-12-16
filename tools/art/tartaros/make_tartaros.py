#!/usr/bin/env python3
"""Generate the Tartaros builds (plan step T1.1). Original builds, made by code.

  data/arcaneguilds/structure/tartaros/cube.nbt   Cube, the floating fortress, with its approach and Gate Hall
  data/arcaneguilds/tartaros/layout.json          where it goes and its named spots

Walking level is y 101 (Tartaros.ARRIVAL). Templates hold no air: they float in the dark.

Run from the repository root:
    python3 tools/art/tartaros/make_tartaros.py
    python3 tools/art/spirit/build_preview.py tartaros/cube
"""
import json
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "spirit"))
from make_spirit import Build, noise, DATA, WALK_Y  # noqa: E402

N = 41                  # the cube's edge
M = 4                   # margin round it in the template
APPROACH = 34           # bridge + ledge length south of the cube
F = 24                  # template y of the Gate Hall floor (walk level is F + 1)
FLOOR_H = 8             # storey height inside the cube (T1.2 adds the upper floors)


def cube():
    SX = N + 2 * M
    SZ = N + 2 * M + APPROACH
    SY = F + N + 6
    b = Build(SX, SY, SZ)
    x0, z0, y0 = M, M, F            # cube corner; the floor slab is the cube's bottom face
    x1, z1, y1 = x0 + N - 1, z0 + N - 1, y0 + N - 1
    cx = x0 + N // 2

    def face_block(u, v, depth_noise):
        """The cube's skin: a grid of panels (every 8) with chiseled crossings, cracked brick and red seams."""
        on_u, on_v = u % 8 == 0, v % 8 == 0
        if on_u and on_v:
            return "chiseled_polished_blackstone"
        if on_u or on_v:
            return "polished_blackstone"
        if (u % 8 == 4) and 2 <= v % 8 <= 6:
            return "shroomlight" if depth_noise > 0.7 else "red_nether_bricks"
        return "cracked_polished_blackstone_bricks" if depth_noise > 0.82 else "polished_blackstone_bricks"

    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            for z in range(z0, z1 + 1):
                ex, ey, ez = x in (x0, x1), y in (y0, y1), z in (z0, z1)
                if not (ex or ey or ez):
                    continue
                edges = (ex + ey + ez) >= 2
                if edges:
                    mat = "obsidian" if (x + y + z) % 6 else "crying_obsidian"
                elif ex:
                    mat = face_block(z - z0, y - y0, noise(z, y, 1 + (x == x1)))
                elif ez:
                    mat = face_block(x - x0, y - y0, noise(x, y, 3 + (z == z1)))
                else:
                    mat = face_block(x - x0, z - z0, noise(x, z, 5 + (y == y1)))
                b.put(x, y, z, mat)

    # The Gate Hall: the bottom storey, with a ceiling at y0 + FLOOR_H (upper storeys come in T1.2).
    ceil = y0 + FLOOR_H
    for x in range(x0 + 1, x1):
        for z in range(z0 + 1, z1):
            b.put(x, y0, z, "polished_deepslate" if (x + z) % 2 else "deepslate_tiles")
            b.put(x, ceil, z, "polished_blackstone_bricks")
    # pillars in a ring, with soul lanterns
    for px in range(x0 + 6, x1 - 4, 7):
        for pz in range(z0 + 6, z1 - 4, 7):
            if abs(px - cx) < 4 and abs(pz - cx) < 4:
                continue
            for y in range(y0 + 1, ceil):
                b.put(px, y, pz, "polished_basalt" if 1 < y - y0 < FLOOR_H - 1 else "chiseled_polished_blackstone",
                      **({"axis": "y"} if 1 < y - y0 < FLOOR_H - 1 else {}))
            b.put(px, ceil - 1, pz + 1, "soul_lantern", hanging=True, waterlogged=False)
    # red runner from the gate to the centre, braziers either side
    for z in range(cx, z1):
        for x in range(cx - 2, cx + 3):
            b.put(x, y0 + 1, z, "red_carpet" if abs(x - cx) < 2 else "black_carpet")
    for z in range(cx + 3, z1, 6):
        for x in (cx - 4, cx + 4):
            b.put(x, y0 + 1, z, "polished_blackstone_wall", up=True, north="none", south="none", east="none", west="none",
                  waterlogged=False)
            b.put(x, y0 + 2, z, "soul_campfire", lit=True, facing="north", signal_fire=False, waterlogged=False)
    # the centre: a sealed seal on the floor where the way up will open (T1.2)
    for x in range(cx - 3, cx + 4):
        for z in range(cx - 3, cx + 4):
            r = math.hypot(x - cx, z - cx)
            if r <= 3.5:
                b.put(x, y0, z, "crying_obsidian" if r > 2.5 else "chiseled_polished_blackstone" if r > 1 else "shroomlight")

    # The gate: a toothed mouth in the south face, 7 wide and 7 tall.
    for x in range(cx - 4, cx + 5):
        for y in range(y0 + 1, y0 + 9):
            dx = abs(x - cx)
            if dx <= 3 and y <= y0 + 7:
                b.clear(x, y, z1)
            elif y <= y0 + 8:
                b.put(x, y, z1, "red_nether_bricks")
    for x in range(cx - 3, cx + 4):
        if (x - cx) % 2 == 0:
            b.put(x, y0 + 7, z1, "pointed_dripstone", thickness="tip", vertical_direction="down", waterlogged=False)
    for side in (-6, 6):
        for y in range(y0 + 1, y0 + 12):
            b.put(cx + side, y, z1 + 1, "polished_blackstone_wall", up=True, north="none", south="none", east="none",
                  west="none", waterlogged=False)
        b.put(cx + side, y0 + 12, z1 + 1, "soul_lantern", hanging=False, waterlogged=False)

    # Jagged root of rock beneath the cube.
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            r = max(abs(x - cx), abs(z - cx)) / (N / 2)
            d = int(round((1 - r) ** 1.2 * 22 * (0.6 + 0.8 * noise(x, z, 9))))
            for i in range(1, d + 1):
                t = i / max(d, 1)
                b.put(x, y0 - i, z, "blackstone" if t < .4 else "basalt" if t < .75 else "magma_block",
                      **({"axis": "y"} if t >= .4 and t < .75 else {}))

    # The approach: a chained bridge south from the gate to a broken ledge, where arrivals land.
    zb0, ledge_c = z1 + 1, z1 + APPROACH - 6
    for z in range(zb0, ledge_c - 5):
        for x in range(cx - 2, cx + 3):
            if abs(x - cx) == 2:
                b.put(x, y0, z, "polished_blackstone_brick_slab", type="top", waterlogged=False)
                b.put(x, y0 + 1, z, "chain", axis="z", waterlogged=False)
            elif noise(x, z, 13) > 0.08:
                b.put(x, y0, z, "polished_blackstone_brick_slab", type="top", waterlogged=False)
        if (z - zb0) % 5 == 0:
            for x in (cx - 2, cx + 2):
                b.put(x, y0 + 1, z, "polished_blackstone_wall", up=True, north="none", south="none", east="none",
                      west="none", waterlogged=False)
                b.put(x, y0 + 2, z, "soul_lantern", hanging=False, waterlogged=False)
    for x in range(cx - 7, cx + 8):
        for z in range(ledge_c - 6, ledge_c + 7):
            r = math.hypot(x - cx, (z - ledge_c) * 1.1)
            if r > 6.5 + noise(x, z, 17) * 1.2:
                continue
            b.put(x, y0, z, "blackstone" if noise(x, z, 19) > .3 else "polished_blackstone")
            d = int(round((6.5 - r) * 1.3)) + 1
            for i in range(1, d + 1):
                b.put(x, y0 - i, z, "blackstone" if i < d - 1 else "basalt", **({"axis": "y"} if i >= d - 1 else {}))
    for (ox, oz) in ((-4, 2), (4, 2), (-3, -3), (3, -3)):
        h = 2 + int(noise(ox, oz, 21) * 3)
        for y in range(y0 + 1, y0 + 1 + h):
            b.put(cx + ox, y, ledge_c + oz, "blackstone")
    b.put(cx, y0 + 1, ledge_c + 4, "soul_campfire", lit=True, facing="north", signal_fire=False, waterlogged=False)

    n = b.save(DATA / "structure/tartaros/cube.nbt")
    origin = [-cx, WALK_Y - 1 - F, -ledge_c]

    def world(x, y, z):
        return [x + origin[0], y + origin[1], z + origin[2]]

    return n, {"template": "arcaneguilds:tartaros/cube", "origin": origin,
               "spots": {"arrival": world(cx, F + 1, ledge_c), "gate": world(cx, F + 1, z1),
                         "hall": world(cx, F + 1, cx), "seal": world(cx, F, cx)}}


def main():
    n, piece = cube()
    layout = {"version": 1, "builds": {"cube": piece}}
    out = DATA / "tartaros/layout.json"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(layout, indent=2) + "\n")
    print(f"cube: {n} blocks")
    print(json.dumps(layout))


if __name__ == "__main__":
    main()
