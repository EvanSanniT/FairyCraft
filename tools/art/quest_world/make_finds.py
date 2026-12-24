#!/usr/bin/env python3
"""What the wild's ruins, dungeons and buried treasure hold (loot_table/finds), and the treasure map's icon. Every player rolls their own.
Run from the repository root:  python3 tools/art/quest_world/make_finds.py"""
import json
from pathlib import Path

from PIL import Image

RES = Path("common/src/main/resources")
OURS = "arcaneguilds:"


def item(name, low=1, high=1, weight=1):
    e = {"type": "minecraft:item", "name": name if ":" in name else "minecraft:" + name, "weight": weight}
    if high > 1: e["functions"] = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}]
    return e


def pool(*entries, rolls=1, chance=None):
    p = {"rolls": rolls if isinstance(rolls, int) else {"type": "minecraft:uniform", "min": rolls[0], "max": rolls[1]}, "entries": list(entries)}
    if chance: p["conditions"] = [{"condition": "minecraft:random_chance", "chance": chance}]
    return p


SHARDS = OURS + "lacrima_shard"
FOOD = [item("bread", 2, 5, 3), item("cooked_beef", 2, 4, 3), item("golden_apple", weight=1), item("golden_carrot", 2, 5, 2)]
TABLES = {
    # an old chest in a ruin: provisions, some shards, now and then something better
    "ruin": [pool(item(SHARDS, 2, 6)), pool(*FOOD), pool(item("iron_ingot", 2, 6, 4), item("gold_ingot", 2, 5, 3), item("emerald", 1, 4, 3), item("diamond", weight=1), item("experience_bottle", 2, 6, 2), rolls=2),
             pool(item(OURS + "treasure_map"), chance=.3), pool(item(OURS + "item_satchel_common", weight=3), item(OURS + "item_satchel_uncommon"), chance=.15),
             pool(item(OURS + "armour_cache_common", weight=3), item(OURS + "armour_cache_uncommon"), chance=.15)],
    # the vault behind a dungeon's Keeper
    "dungeon": [pool(item(SHARDS, 8, 16)), pool(item("diamond", 2, 5, 3), item("emerald", 6, 12, 2), item("golden_apple", 2, 3, 2), item("enchanted_golden_apple", weight=1), rolls=2),
                pool(item("experience_bottle", 8, 16)), pool(item(OURS + "treasure_map"), chance=.6),
                pool(item(OURS + "item_satchel_uncommon", weight=6), item(OURS + "item_satchel_rare", weight=3), item(OURS + "item_satchel_epic")),
                pool(item(OURS + "armour_cache_uncommon", weight=6), item(OURS + "armour_cache_rare", weight=3), item(OURS + "armour_cache_epic"), chance=.6)],
    # what a treasure map leads to
    "treasure": [pool(item(SHARDS, 5, 10)), pool(item("diamond", 1, 3, 3), item("emerald", 4, 9, 3), item("gold_ingot", 5, 12, 3), item("golden_apple", 1, 2, 1), rolls=2),
                 pool(item(OURS + "item_satchel_common", weight=5), item(OURS + "item_satchel_uncommon", weight=3), item(OURS + "item_satchel_rare"), chance=.5),
                 pool(item(OURS + "armour_cache_common", weight=5), item(OURS + "armour_cache_uncommon", weight=3), item(OURS + "armour_cache_rare"), chance=.35)],
    # what a Keeper leaves to each who fought it
    "key": [pool(item("trial_key"))],
}

ICON = """
................
..oooooooooooo..
.ohhppppppppppo.
.ohpppppgpppppo.
.oppggpppgppqpo.
.opgbbgppppqqpo.
.opgbbgpdppppqo.
..opggpppdppppo.
..opppppppdpppo.
.opppqpppprprpo.
.oppqqqpppprppo.
.opppppppprprpo.
.oqpppppppppppo.
.ooqqppppppppoo.
...ooooooooooo..
................
"""
PAINT = {".": (0, 0, 0, 0), "o": (74, 46, 24, 255), "h": (250, 232, 184, 255), "p": (229, 202, 142, 255), "q": (196, 160, 98, 255), "g": (120, 150, 84, 255), "b": (84, 134, 172, 255), "d": (110, 66, 36, 255), "r": (196, 40, 34, 255)}


def main():
    for name, pools in TABLES.items():
        out = RES / f"data/arcaneguilds/loot_table/finds/{name}.json"
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_text(json.dumps({"type": "minecraft:chest", "pools": pools}, indent=2) + "\n")
    rows = ICON.strip().splitlines()
    im = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows): [im.putpixel((x, y), PAINT[c]) for x, c in enumerate(row)]
    im.save(RES / "assets/arcaneguilds/textures/item/treasure_map.png")
    (RES / "assets/arcaneguilds/models/item/treasure_map.json").write_text(json.dumps({"parent": "minecraft:item/generated", "textures": {"layer0": "arcaneguilds:item/treasure_map"}}, indent=2) + "\n")


if __name__ == "__main__": main()
