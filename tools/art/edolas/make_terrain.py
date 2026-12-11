#!/usr/bin/env python3
"""Generate the Edolas ground blocks (original art): Edolas grass (jade green) and Edolas dirt (dusky brown).

Writes the textures, blockstates, block and item models, loot tables, block tags and lang entries.
Run from the repository root:
    python3 tools/art/edolas/make_terrain.py
"""
import json
import random
from pathlib import Path
from PIL import Image

ASSETS = Path("common/src/main/resources/assets/arcaneguilds")
DATA = Path("common/src/main/resources/data")
NS = "arcaneguilds"

# Jade grass: deeper and bluer than vanilla so it reads against the lime sky. Dirt: cooler, a little violet.
GRASS = [(30, 116, 92), (40, 138, 106), (50, 156, 118), (66, 178, 134), (98, 206, 160)]
DIRT = [(72, 52, 54), (90, 66, 64), (106, 80, 76), (124, 96, 88), (148, 120, 104)]
WEIGHTS = [1, 3, 5, 3, 1]


def noise(seed, palette):
    rnd = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), rnd.choices(palette, WEIGHTS)[0] + (255,))
    return img, rnd


def dirt():
    img, rnd = noise(11, DIRT)
    for _ in range(6):  # small pebbles
        x, y = rnd.randrange(15), rnd.randrange(15)
        img.putpixel((x, y), DIRT[4] + (255,))
        img.putpixel((x + 1, y + 1), DIRT[0] + (255,))
    return img


def grass_top():
    img, rnd = noise(23, GRASS)
    for _ in range(10):  # bright blade tips
        img.putpixel((rnd.randrange(16), rnd.randrange(16)), GRASS[4] + (255,))
    return img


def grass_side():
    img = dirt()
    rnd = random.Random(37)
    top, _ = noise(41, GRASS)
    for x in range(16):
        depth = 3 + rnd.choice([0, 0, 1, 1, 2]) + (1 if x % 5 == 2 else 0)
        for y in range(depth):
            c = top.getpixel((x, y))
            if y == depth - 1:
                c = GRASS[0] + (255,)
            img.putpixel((x, y), c)
    return img


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def merge_tag(path, values):
    data = json.loads(path.read_text()) if path.exists() else {"values": []}
    for v in values:
        if v not in data["values"]:
            data["values"].append(v)
    write_json(path, data)


if __name__ == "__main__":
    tex = ASSETS / "textures/block"
    tex.mkdir(parents=True, exist_ok=True)
    dirt().save(tex / "edolas_dirt.png")
    grass_top().save(tex / "edolas_grass_block_top.png")
    grass_side().save(tex / "edolas_grass_block_side.png")

    models = ASSETS / "models/block"
    write_json(models / "edolas_dirt.json", {"parent": "minecraft:block/cube_all",
                                              "textures": {"all": f"{NS}:block/edolas_dirt"}})
    write_json(models / "edolas_grass_block.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
        "top": f"{NS}:block/edolas_grass_block_top", "side": f"{NS}:block/edolas_grass_block_side",
        "bottom": f"{NS}:block/edolas_dirt", "particle": f"{NS}:block/edolas_dirt"}})
    write_json(models / "edolas_grass_block_snow.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
        "top": "minecraft:block/snow", "side": "minecraft:block/grass_block_snow",
        "bottom": f"{NS}:block/edolas_dirt", "particle": f"{NS}:block/edolas_dirt"}})
    states = ASSETS / "blockstates"
    write_json(states / "edolas_dirt.json", {"variants": {"": [
        {"model": f"{NS}:block/edolas_dirt", "y": r} for r in (0, 90, 180, 270)]}})
    write_json(states / "edolas_grass_block.json", {"variants": {
        "snowy=false": [{"model": f"{NS}:block/edolas_grass_block", "y": r} for r in (0, 90, 180, 270)],
        "snowy=true": {"model": f"{NS}:block/edolas_grass_block_snow"}}})
    for name in ("edolas_dirt", "edolas_grass_block"):
        write_json(ASSETS / f"models/item/{name}.json", {"parent": f"{NS}:block/{name}"})

    loot = DATA / NS / "loot_table/blocks"
    write_json(loot / "edolas_dirt.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0,
        "entries": [{"type": "minecraft:item", "name": f"{NS}:edolas_dirt"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    silk = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [
        {"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
    write_json(loot / "edolas_grass_block.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0,
        "entries": [{"type": "minecraft:alternatives", "children": [
            {"type": "minecraft:item", "name": f"{NS}:edolas_grass_block", "conditions": [silk]},
            {"type": "minecraft:item", "name": f"{NS}:edolas_dirt",
             "conditions": [{"condition": "minecraft:survives_explosion"}]}]}]}]})

    both = [f"{NS}:edolas_grass_block", f"{NS}:edolas_dirt"]
    tags = DATA / "minecraft/tags/block"
    for tag in ("dirt", "mineable/shovel", "enderman_holdable", "azalea_root_replaceable", "moss_replaceable",
                "lush_ground_replaceable", "sniffer_diggable_block", "convertable_to_mud"):
        merge_tag(tags / f"{tag}.json", both)
    for tag in ("animals_spawnable_on", "rabbits_spawnable_on", "foxes_spawnable_on", "wolves_spawnable_on",
                "parrots_spawnable_on", "valid_spawn", "armadillo_spawnable_on", "goats_spawnable_on"):
        merge_tag(tags / f"{tag}.json", [f"{NS}:edolas_grass_block"])

    lang = ASSETS / "lang/en_us.json"
    data = json.loads(lang.read_text())
    data["block.arcaneguilds.edolas_grass_block"] = "Edolas Grass Block"
    data["block.arcaneguilds.edolas_dirt"] = "Edolas Dirt"
    lang.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n")
    print("wrote Edolas ground blocks")
