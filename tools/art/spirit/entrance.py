#!/usr/bin/env python3
"""The Gate of Keys: the way into the Spirit World that stands in the Overworld (original build, made by code).

  data/arcaneguilds/structure/spirit/key_gate.nbt   the gate on its floating islet, with the walk to it
  data/arcaneguilds/spirit/entrance.json            where the template goes and its named spots
  textures/block/star_veil.png (+ .mcmeta)          the veil of starlight in the ring

Offsets are from the ground a visitor walks on in the middle of the ring (SpiritEntrance places it there). The gate
faces south: its walk runs SOUTH blocks that way, to the cliff behind the Spirit's Grave. The template clears the air
over its own floor, so grass and branches never stand in the way.

Run from the repository root:
    python3 tools/art/spirit/entrance.py
"""
import json
import math
import random
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from make_spirit import DATA, Build, noise, underside  # noqa: E402

ASSETS = Path("common/src/main/resources/assets/arcaneguilds")
SOUTH, R = 14, 10                                          # how far the walk runs, and the islet's radius
CX, CZ, F = 13, 12, 14                                     # the ring's middle in the template, and the floor's y
SIGNS = ["red", "green", "yellow", "light_blue", "orange", "lime", "pink", "purple", "blue", "brown", "cyan", "magenta"]
RING_Y, RING = F + 7, 6.0


def stairs(b, x, y, z, facing, half="bottom"):
    b.put(x, y, z, "quartz_stairs", facing=facing, half=half, shape="straight", waterlogged=False)


def gate():
    b = Build(2 * CX + 1, F + 24, CZ + SOUTH + 1)
    at = lambda x, z: math.hypot(x - CX, z - CZ)

    def inside(x, z):
        d = at(x, z)
        return None if d > R + .4 else max(0, 1 - d / (R + .4))
    # the islet, and the walk across from the cliff with a thin underside of its own
    underside(b, CX, CZ, F, inside, R, 11, 7)
    for x in range(b.size[0]):
        for z in range(b.size[2]):
            d, walk = at(x, z), abs(x - CX) <= 3 and z > CZ
            if d > R + .4 and not walk:
                continue
            for y in range(F + 1, F + (24 if d <= R + .4 and z <= CZ + 1 else 9)):
                b.put(x, y, z, "air")
            if d <= R + .4:
                ang = math.degrees(math.atan2(z - CZ, x - CX)) % 30
                ray = min(ang, 30 - ang) * math.pi / 180 * d < .62
                b.put(x, F, z, "gold_block" if R - .9 < d else "lapis_block" if R - 1.9 < d or (ray and d > 6.6) else "smooth_quartz")
            else:
                side = abs(x - CX)
                b.put(x, F, z, "gold_block" if side == 3 and z % 4 == 0 else "quartz_bricks" if side == 3 else "lapis_block" if side == 0 else "smooth_quartz")
                if side <= 2 and z < CZ + SOUTH - 3:
                    b.put(x, F - 1, z, "quartz_bricks")
                if side <= 1 and z % 4 == 0 and z < CZ + SOUTH - 4:
                    b.put(x, F - 2, z, "amethyst_block")
    for z in range(CZ + R, CZ + SOUTH - 1):                 # low rails along the walk, a soul lantern every fourth block
        for x in (CX - 3, CX + 3):
            b.put(x, F + 1, z, "quartz_pillar" if z % 4 == 0 else "smooth_quartz_slab", **({"axis": "y"} if z % 4 == 0 else {"type": "bottom", "waterlogged": False}))
            if z % 4 == 0:
                b.put(x, F + 2, z, "soul_lantern", hanging=False, waterlogged=False)
    # a round step up to the ring
    for x in range(b.size[0]):
        for z in range(b.size[2]):
            d = at(x, z)
            if d <= 5.5:
                b.put(x, F + 1, z, "chiseled_quartz_block" if d < 1 else "smooth_quartz")
            elif d <= 6.5:
                dx, dz = x - CX, z - CZ
                stairs(b, x, F + 1, z, ("west" if dx > 0 else "east") if abs(dx) > abs(dz) else ("north" if dz > 0 else "south"))
    # moss and white flowers behind the ring and at its sides, as on the grave
    flowers = ("lily_of_the_valley", "white_tulip", "azure_bluet", "oxeye_daisy")
    for x in range(b.size[0]):
        for z in range(b.size[2]):
            d = at(x, z)
            if 7 <= d <= R - 1.9 and z < CZ + 5 and noise(x, z, 3) > .3:
                b.put(x, F, z, "moss_block")
                n = noise(x, z, 9)
                if n > .45:
                    b.put(x, F + 1, z, flowers[int(n * 997) % 4])
    # the ring: gold, a marble ring behind and round it, a jewel for each of the twelve signs
    for x in range(b.size[0]):
        for y in range(F + 1, F + 16):
            d = math.hypot(x - CX, y - RING_Y)
            if d < RING - .5 and y > F + 1:
                b.grid[(x, y, CZ)] = ("arcaneguilds:star_veil", ())
            elif RING - .5 <= d < RING + .5:
                b.put(x, y, CZ, "gold_block")
            elif RING + .5 <= d < RING + 1.5:
                b.put(x, y, CZ, "quartz_bricks")
                b.put(x, y, CZ - 1, "smooth_quartz")
    b.put(CX, F + 1, CZ, "gold_block")
    for k in range(12):
        a = math.radians(k * 30)
        x, y = CX + round(7 * math.cos(a)), RING_Y + round(7 * math.sin(a))
        if y > F + 1:
            b.put(x, y, CZ, SIGNS[k] + "_stained_glass")
            b.put(x, y, CZ + 1, "end_rod", facing="south")
            b.put(x, y, CZ - 1, "sea_lantern")
    # the bow of a key on top of it: three rings round a star
    top = RING_Y + 8
    b.put(CX, top, CZ, "chiseled_quartz_block")
    for ox, oy, r in ((0, top + 5, 2), (-3, top + 2, 2), (3, top + 2, 2)):
        for x in range(CX + ox - 3, CX + ox + 4):
            for y in range(oy - 3, oy + 4):
                d = math.hypot(x - CX - ox, y - oy)
                if 1.5 <= d <= 2.4:
                    b.put(x, y, CZ, "gold_block")
                elif d < 1.5:
                    b.put(x, y, CZ, "light_blue_stained_glass")
        b.put(CX + ox, oy, CZ, "sea_lantern")
    # two great keys standing on their tips, one each side
    for s in (-1, 1):
        x = CX + s * 9
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                b.put(x + dx, F, CZ + dz, "quartz_bricks")
                b.put(x + dx, F + 1, CZ + dz, "smooth_quartz" if dx == dz == 0 else "smooth_quartz_slab", **({} if dx == dz == 0 else {"type": "bottom", "waterlogged": False}))
        for y in range(F + 2, F + 10):
            b.put(x, y, CZ, "gold_block")
        for y, n in ((F + 3, 2), (F + 5, 1)):
            for i in range(1, n + 1):
                b.put(x + s * i, y, CZ, "gold_block")
                if n == 2 and i == 2:
                    b.put(x + s * i, y + 1, CZ, "gold_block")
        b.put(x, F + 9, CZ, "chiseled_quartz_block")
        for dx in range(-2, 3):
            for dy in range(-2, 3):
                d = math.hypot(dx, dy)
                if 1.5 <= d <= 2.4:
                    b.put(x + dx, F + 12 + dy, CZ, "gold_block")
                elif d < 1.5:
                    b.put(x + dx, F + 12 + dy, CZ, "sea_lantern" if d == 0 else "purple_stained_glass")
        b.put(x, F + 15, CZ, "end_rod", facing="up")
    # lanterns on posts where the walk meets the islet
    for s in (-1, 1):
        x, z = CX + s * 5, CZ + 8
        b.put(x, F + 1, z, "chiseled_quartz_block"), b.put(x, F + 2, z, "quartz_pillar", axis="y"), b.put(x, F + 3, z, "gold_block"), b.put(x, F + 4, z, "soul_lantern", hanging=False, waterlogged=False)
    return b


def veil():
    """Eight frames of slow starlight: deep indigo with drifting violet bands, and stars that swell and fade."""
    n, frames = 32, 8
    rng = random.Random(1207)
    stars = [(rng.randrange(n), rng.randrange(n), rng.random(), rng.choice(((255, 246, 214), (190, 214, 255), (255, 206, 240)))) for _ in range(26)]
    img = Image.new("RGBA", (n, n * frames))
    for f in range(frames):
        t = f / frames
        for y in range(n):
            for x in range(n):                              # whole waves across the tile, so blocks join without a seam
                u, v = x / n * math.tau, y / n * math.tau
                w = .5 + .25 * math.sin(u + 2 * v + t * math.tau) + .25 * math.sin(2 * u - v - t * math.tau)
                c = tuple(round(a + (b - a) * w) for a, b in zip((34, 22, 96), (142, 96, 226)))
                img.putpixel((x, y + f * n), c + (round(150 + 50 * w),))
        for x, y, p, c in stars:
            k = .5 + .5 * math.sin((t + p) * math.tau)
            for dx, dy, q in ((0, 0, 1), (1, 0, .4), (-1, 0, .4), (0, 1, .4), (0, -1, .4)):
                X, Y = (x + dx) % n, (y + dy) % n + f * n
                old = img.getpixel((X, Y))
                img.putpixel((X, Y), tuple(round(a + (b - a) * k * q) for a, b in zip(old[:3], c)) + (round(old[3] + (245 - old[3]) * k * q),))
    return img


def main():
    b = gate()
    blocks = b.save(DATA / "structure/spirit/key_gate.nbt")
    layout = {"version": 1, "builds": {"key_gate": {"template": "arcaneguilds:spirit/key_gate", "origin": [-CX, -F - 2, -CZ],
                                                    "spots": {"ring": [0, 0, 0], "centre": [0, RING_Y - F - 2, 0], "front": [0, -1, 8], "walk": [0, -1, SOUTH]}}}}
    (DATA / "spirit/entrance.json").write_text(json.dumps(layout, indent=2) + "\n")
    tex = ASSETS / "textures/block"
    veil().save(tex / "star_veil.png")
    (tex / "star_veil.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 6, "interpolate": True}}, indent=2) + "\n")
    face = {"uv": [0, 0, 16, 16], "texture": "#veil"}
    (ASSETS / "models/block/star_veil.json").write_text(json.dumps({
        "render_type": "minecraft:translucent", "ambientocclusion": False, "textures": {"veil": "arcaneguilds:block/star_veil", "particle": "arcaneguilds:block/star_veil"},
        "elements": [{"from": [0, 0, 7], "to": [16, 16, 9], "shade": False, "faces": {"north": face, "south": face}}]}, indent=2) + "\n")
    (ASSETS / "blockstates/star_veil.json").write_text(json.dumps({"variants": {"": {"model": "arcaneguilds:block/star_veil"}}}, indent=2) + "\n")
    solid = sum(1 for s in b.grid.values() if s[0] != "minecraft:air")
    print(f"key_gate: {solid} blocks ({blocks} with air), size {b.size}")


if __name__ == "__main__":
    main()
