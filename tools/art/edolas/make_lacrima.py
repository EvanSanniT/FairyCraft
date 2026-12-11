#!/usr/bin/env python3
"""Draw the E2.3 lacrima economy art and write its block/item JSON (original pixel art, generated).

  textures/block/lacrima_ore.png                stone with teal crystal veins
  textures/block/lacrima_{crusher,refinery}*.png  machine top/side
  textures/block/charging_station*.png
  textures/item/{raw_lacrima,lacrima_shard,refined_lacrima_core}.png
Style: two-tone cel shading with ink outline (docs/magic/visual-style-guide.md). Seeded, so runs are repeatable.
Run from the repository root:
    python3 tools/art/edolas/make_lacrima.py
"""
import json
import random
from pathlib import Path
from PIL import Image

RES = Path("common/src/main/resources")
TEX = RES / "assets/arcaneguilds/textures"
INK = (22, 18, 31, 255)
STONE, STONE_D = (128, 128, 132, 255), (100, 100, 106, 255)
CRYS, CRYS_D, CRYS_HI = (86, 224, 208, 255), (40, 150, 150, 255), (220, 255, 246, 255)
METAL, METAL_D, BRASS = (150, 132, 112, 255), (104, 88, 76, 255), (214, 176, 84, 255)


def stone(seed):
    rnd = random.Random(seed)
    img = Image.new("RGBA", (16, 16), STONE)
    for y in range(16):
        for x in range(16):
            if rnd.random() < .28:
                img.putpixel((x, y), STONE_D)
    return img


def crystal(img, x, y, h):
    """A small upright crystal: ink edge, lit left half, shadow right half, one highlight."""
    for i in range(h):
        w = 1 if i == 0 else 2
        for dx in range(-w, w + 1):
            px, py = x + dx, y + i
            if 0 <= px < 16 and 0 <= py < 16:
                edge = abs(dx) == w
                img.putpixel((px, py), INK if edge else (CRYS if dx < 0 else CRYS_D))
    img.putpixel((x - 1 if h > 2 else x, y + 1), CRYS_HI)


def ore():
    img = stone(7)
    for x, y, h in ((4, 2, 5), (11, 6, 6), (5, 10, 4)):
        crystal(img, x, y, h)
    return img


def machine(seed, face):
    img = Image.new("RGBA", (16, 16), METAL)
    for i in range(16):
        for p in ((i, 0), (i, 15), (0, i), (15, i)):
            img.putpixel(p, INK)
        for p in ((i, 14), (14, i)):
            if 0 < i < 15:
                img.putpixel(p, METAL_D)
    for p in ((2, 2), (13, 2), (2, 13), (13, 13)):
        img.putpixel(p, BRASS)
    face(img)
    return img


def grinder(img):
    for x in range(4, 12):
        for y in range(4, 12):
            img.putpixel((x, y), INK if (x + y) % 3 == 0 else METAL_D)


def window(img):
    for x in range(5, 11):
        for y in range(4, 12):
            edge = x in (5, 10) or y in (4, 11)
            img.putpixel((x, y), INK if edge else (CRYS if x < 8 else CRYS_D))
    img.putpixel((6, 5), CRYS_HI)


def bolt(img):
    for x, y in ((9, 3), (8, 4), (7, 5), (6, 6), (7, 7), (8, 7), (9, 7), (8, 8), (7, 9), (6, 10), (5, 11)):
        img.putpixel((x, y), CRYS_HI)
        if x + 1 < 15:
            img.putpixel((x + 1, y), CRYS)


def top(img):
    for x in range(6, 10):
        for y in range(6, 10):
            img.putpixel((x, y), CRYS_D if (x, y) != (6, 6) else CRYS_HI)


def item(shape):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    shape(img)
    return img


def raw(img):
    rnd = random.Random(3)
    pts = [(x, y) for y in range(4, 13) for x in range(3, 13) if (x - 8) ** 2 / 25 + (y - 8.5) ** 2 / 16 <= 1]
    for x, y in pts:
        img.putpixel((x, y), STONE if rnd.random() < .5 else STONE_D)
    crystal(img, 7, 4, 5)
    crystal(img, 10, 7, 4)
    outline(img)


def shard(img):
    """A diagonal crystal sliver, tip at the upper right: lit upper-left face, shadow lower-right face."""
    for y in range(16):
        for x in range(16):
            along = (x - y) / 2 ** .5           # position along the lower-left -> upper-right axis
            across = (x + y - 15) / 2 ** .5     # signed distance from that axis
            t = (along + 7) / 14                 # 0 at the base, 1 at the tip
            if 0 <= t <= 1 and abs(across) <= 2.2 * (1 - t ** 2) + .2 * (t < .15):
                img.putpixel((x, y), CRYS if across < 0 else CRYS_D)
    for x, y in ((6, 9), (7, 8), (9, 6)):
        img.putpixel((x, y), CRYS_HI)
    outline(img)


def core(img):
    for y in range(16):
        for x in range(16):
            d = abs(x - 7.5) + abs(y - 7.5)
            if d <= 6:
                img.putpixel((x, y), CRYS if x + y < 15 else CRYS_D)
    for x in range(5, 11):
        img.putpixel((x, 7), BRASS)
        img.putpixel((x, 8), BRASS)
    img.putpixel((6, 5), CRYS_HI)
    outline(img)


def outline(img):
    solid = {(x, y) for y in range(16) for x in range(16) if img.getpixel((x, y))[3] and img.getpixel((x, y)) != INK}
    for x, y in list(solid):
        for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if 0 <= nx < 16 and 0 <= ny < 16 and (nx, ny) not in solid and img.getpixel((nx, ny))[3] == 0:
                img.putpixel((nx, ny), INK)


TEXTURES = {
    "block/lacrima_ore": ore,
    "block/lacrima_crusher_side": lambda: machine(1, grinder),
    "block/lacrima_crusher_top": lambda: machine(2, top),
    "block/lacrima_refinery_side": lambda: machine(3, window),
    "block/lacrima_refinery_top": lambda: machine(4, top),
    "block/charging_station_side": lambda: machine(5, bolt),
    "block/charging_station_top": lambda: machine(6, top),
    "item/raw_lacrima": lambda: item(raw),
    "item/lacrima_shard": lambda: item(shard),
    "item/refined_lacrima_core": lambda: item(core),
}
MACHINES = ("lacrima_crusher", "lacrima_refinery", "charging_station")


def write(rel, data):
    path = RES / rel
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def self_drop(name):
    return {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0,
            "entries": [{"type": "minecraft:item", "name": f"arcaneguilds:{name}"}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]}]}


def ore_drop():
    silk = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [
        {"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
    return {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{
        "type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "name": "arcaneguilds:lacrima_ore", "conditions": [silk]},
            {"type": "minecraft:item", "name": "arcaneguilds:raw_lacrima", "functions": [
                {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune",
                 "formula": "minecraft:ore_drops"},
                {"function": "minecraft:explosion_decay"}]}]}]}]}


if __name__ == "__main__":
    for rel, make in TEXTURES.items():
        out = TEX / f"{rel}.png"
        out.parent.mkdir(parents=True, exist_ok=True)
        make().save(out)
        print("wrote", out)
    a = "assets/arcaneguilds"
    write(f"{a}/blockstates/lacrima_ore.json", {"variants": {"": {"model": "arcaneguilds:block/lacrima_ore"}}})
    write(f"{a}/models/block/lacrima_ore.json", {"parent": "minecraft:block/cube_all",
                                                 "textures": {"all": "arcaneguilds:block/lacrima_ore"}})
    write(f"{a}/models/item/lacrima_ore.json", {"parent": "arcaneguilds:block/lacrima_ore"})
    for m in MACHINES:
        write(f"{a}/blockstates/{m}.json", {"variants": {"": {"model": f"arcaneguilds:block/{m}"}}})
        write(f"{a}/models/block/{m}.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
            "side": f"arcaneguilds:block/{m}_side", "top": f"arcaneguilds:block/{m}_top",
            "bottom": f"arcaneguilds:block/{m}_top"}})
        write(f"{a}/models/item/{m}.json", {"parent": f"arcaneguilds:block/{m}"})
        write(f"data/arcaneguilds/loot_table/blocks/{m}.json", self_drop(m))
    for i in ("raw_lacrima", "lacrima_shard", "refined_lacrima_core"):
        write(f"{a}/models/item/{i}.json", {"parent": "minecraft:item/generated",
                                           "textures": {"layer0": f"arcaneguilds:item/{i}"}})
    write("data/arcaneguilds/loot_table/blocks/lacrima_ore.json", ore_drop())
    blocks = ["arcaneguilds:lacrima_ore"] + [f"arcaneguilds:{m}" for m in MACHINES]
    write("data/minecraft/tags/block/mineable/pickaxe.json", {"replace": False, "values": blocks})
    write("data/minecraft/tags/block/needs_iron_tool.json", {"replace": False, "values": ["arcaneguilds:lacrima_ore"]})
    write("data/minecraft/tags/block/needs_stone_tool.json", {"replace": False, "values": blocks[1:]})
    print("wrote models, blockstates, loot tables, tags")
