#!/usr/bin/env python3
"""Gives every FairyCraft mob a drop worth hunting it for (content review, Dec 28 2026).

The armour upgrade materials used to come only from three story bosses, so the open world gave nothing toward the grind.
Each mob now has a small chance of the upgrade material that fits it (beasts: Beast Hide, mages and outlaws: Spell Thread,
stone and crystal: Magic Steel), a rarer chance of the core, and the toughest a chance of a rare key fragment. Edolas
creatures, which had no drops at all, get tables of their own. Only player kills count. Run it again after changing a
table: it replaces the pools it wrote before and leaves the rest alone.
"""
import json
import pathlib

ENTITIES = pathlib.Path(__file__).resolve().parents[2] / "common/src/main/resources/data/arcaneguilds/loot_table/entities"
OURS = {f"arcaneguilds:{n}" for n in ("beast_hide", "beast_heart", "spell_thread", "spell_core", "magic_steel", "steel_core",
                                      "key_fragment_rare", "key_fragment_epic")}
HIDE, THREAD, STEEL = ("beast_hide", "beast_heart"), ("spell_thread", "spell_core"), ("magic_steel", "steel_core")
# mob: (material, chance of the basic one, chance of the core, chance of a rare key fragment). Bigger, rarer mobs give more.
MOBS = {
    "goblin": (THREAD, .05, .004, 0), "bandit": (THREAD, .08, .008, .01), "dark_mage": (THREAD, .12, .015, .015),
    "mandragora": (THREAD, .08, .008, 0), "vulcan": (HIDE, .10, .01, .01), "harpy": (HIDE, .06, .005, 0),
    "dire_wolf": (HIDE, .08, .006, 0), "weretiger": (HIDE, .10, .01, .005), "lizardman": (HIDE, .10, .01, .005),
    "horned_toad": (HIDE, .08, .006, 0), "iron_boar": (HIDE, .10, .01, .005), "rollidillo": (HIDE, .10, .01, .005),
    "giant_scorpion": (HIDE, .10, .01, .005), "sand_beast": (HIDE, .14, .015, .01), "sea_serpent": (HIDE, .14, .015, .01),
    "reef_crab": (STEEL, .12, .012, .005), "wyvern": (HIDE, .20, .03, .02), "doscadon": (HIDE, .25, .04, .03),
    "golem": (STEEL, .18, .025, .015), "crystal_beetle": (STEEL, .14, .015, .01), "ogre": (HIDE, .25, .04, .03),
    # Edolas
    "lacrima_mite": (STEEL, .08, .008, 0), "drained_husk": (THREAD, .10, .01, .005), "legion": (HIDE, .12, .012, 0),
    "skyfin_ray": (HIDE, .10, .01, 0),
}
# Edolas creatures had no table at all: a plain drop of what they are made of, then the pools above.
EDOLAS = {
    "lacrima_mite": [("arcaneguilds:lacrima_shard", 1, 2)], "drained_husk": [("minecraft:rotten_flesh", 0, 2), ("arcaneguilds:lacrima_shard", 0, 1)],
    "legion": [("minecraft:leather", 1, 3), ("minecraft:feather", 0, 2)], "skyfin_ray": [("minecraft:phantom_membrane", 0, 1), ("minecraft:cod", 1, 2)],
}


def chance(item, p):
    return {"rolls": 1, "conditions": [{"condition": "minecraft:killed_by_player"},
                                       {"condition": "minecraft:random_chance_with_enchanted_bonus", "enchantment": "minecraft:looting",
                                        "unenchanted_chance": p, "enchanted_chance": {"type": "minecraft:linear", "base": p * 1.25, "per_level_above_first": p * .25}}],
            "entries": [{"type": "minecraft:item", "name": item}]}


def plain(item, lo, hi):
    return {"rolls": 1, "entries": [{"type": "minecraft:item", "name": item,
                                     "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]}]}


def main():
    for mob, (mat, basic, core, key) in MOBS.items():
        path = ENTITIES / f"{mob}.json"
        table = json.loads(path.read_text()) if path.exists() else {"type": "minecraft:entity", "pools": [plain(*d) for d in EDOLAS[mob]]}
        table["pools"] = [p for p in table["pools"] if not any(e.get("name") in OURS for e in p["entries"])]
        table["pools"] += [chance("arcaneguilds:" + mat[0], basic), chance("arcaneguilds:" + mat[1], core)]
        if key: table["pools"].append(chance("arcaneguilds:key_fragment_rare", key))
        path.write_text(json.dumps(table, indent=2) + "\n")


if __name__ == "__main__":
    main()
