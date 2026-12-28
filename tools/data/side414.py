#!/usr/bin/env python3
"""Generate Step 4.14 Part B side chapters: town_growth, guild_growth, lacrima_craft + their NPCs.

All quest and NPC names come from NAMES-4.14.md sections 10 and 11 (approved by Evan).
Every mod recipe output referenced by a `craft` task is verified in data/arcaneguilds/recipe/.
"""
from __future__ import annotations

import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
QUESTS_DIR = ROOT / "common" / "src" / "main" / "resources" / "data" / "arcaneguilds" / "quests"
NPCS_DIR = ROOT / "common" / "src" / "main" / "resources" / "data" / "arcaneguilds" / "quest_npcs"
RECIPES_DIR = ROOT / "common" / "src" / "main" / "resources" / "data" / "arcaneguilds" / "recipe"


def write_json(path: Path, data: dict) -> None:
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def verify_mod_recipe(item_id: str) -> None:
    if not item_id.startswith("arcaneguilds:"):
        return
    name = item_id.split(":", 1)[1]
    recipe_path = RECIPES_DIR / f"{name}.json"
    if not recipe_path.exists():
        raise FileNotFoundError(f"Missing mod recipe for craft task target {item_id}: {recipe_path}")
    data = json.loads(recipe_path.read_text(encoding="utf-8"))
    res_id = data.get("result", {}).get("id")
    if res_id != item_id:
        raise ValueError(f"Recipe {recipe_path} yields {res_id}, expected {item_id}")


def npcs() -> dict[str, dict]:
    return {
        "magnolia_town_planner": {
            "title": "Rosehaven Town Planner",
            "look": "townsfolk",
            "colour": "F2B233",
            "idle": [
                "Straight rafters and lit canals make a proud town.",
                "Every festival starts with a week of honest work."
            ],
        },
        "guild_quartermaster": {
            "title": "Guild Quartermaster",
            "look": "guild_clerk",
            "colour": "E8C27A",
            "idle": [
                "Banners mended, tables sturdy, lanterns trimmed.",
                "A guild hall takes as much care as a quest."
            ],
        },
        "lacrima_smith": {
            "title": "Lacrima Smith",
            "look": "ranger",
            "colour": "5CC8E8",
            "idle": [
                "Keep your shards dry and your axles tight.",
                "A good bench turns rough crystal into road power."
            ],
        },
    }


def town_growth() -> dict:
    return {
        "title": "Growing Rosehaven",
        "kind": "side",
        "order": 30,
        "rating": 10,
        "summary": "Help Rosehaven expand its market, light the canals, and prepare for a grander festival.",
        "quests": [
            {
                "id": "raise_the_rafters",
                "title": "Raise the Rafters",
                "giver": "magnolia_town_planner",
                "turn_in": "magnolia_town_planner",
                "rating": 10,
                "size": 1,
                "x": 0,
                "y": 0,
                "summary": "Supply fresh timber and rails for the new stalls.",
                "start": "The west stalls need new timbers before dusk. Bring oak planks and fence rails.",
                "done": "Clean cuts and sturdy rails. Those booths will stand for years.",
                "tasks": [
                    {"type": "collect", "target": "minecraft:oak_planks", "count": 16, "text": "Bring 16 oak planks"},
                    {"type": "craft", "target": "minecraft:oak_fence", "count": 4, "text": "Craft 4 oak fences"},
                    {"type": "talk", "target": "magnolia_town_planner", "text": "Report back to the Town Planner"},
                ],
                "rewards": {"jewel": 21500},
            },
            {
                "id": "stock_the_market",
                "title": "Stock the Market",
                "giver": "magnolia_town_planner",
                "turn_in": "magnolia_town_planner",
                "rating": 22,
                "size": 1,
                "x": 1,
                "y": 0,
                "requires": ["raise_the_rafters"],
                "summary": "Bake fresh bread and check in at the guild hall.",
                "start": "The bakers are behind schedule. Gather wheat, bake a couple loaves, and stop by the guild hall.",
                "done": "Warm loaves on every counter—the morning crowd will be happy.",
                "tasks": [
                    {"type": "collect", "target": "minecraft:wheat", "count": 8, "text": "Bring 8 wheat"},
                    {"type": "craft", "target": "minecraft:bread", "count": 2, "text": "Craft 2 loaves of bread"},
                    {"type": "reach", "target": "magnolia_guild_hall", "text": "Take word to the guild hall gate"},
                ],
                "rewards": {"jewel": 23000},
            },
            {
                "id": "lights_for_the_canal",
                "title": "Lights for the Canal",
                "giver": "magnolia_town_planner",
                "turn_in": "magnolia_town_planner",
                "rating": 36,
                "size": 1,
                "x": 2,
                "y": 0,
                "requires": ["stock_the_market"],
                "summary": "Craft lanterns and test your spark along the bridge lamps.",
                "start": "Evenings by the water get dark fast. Craft four lanterns, bring four blocks of glass, and warm up your casting.",
                "done": "The whole canal glows like a ribbon of stars.",
                "tasks": [
                    {"type": "craft", "target": "minecraft:lantern", "count": 4, "text": "Craft 4 lanterns"},
                    {"type": "collect", "target": "minecraft:glass", "count": 4, "text": "Bring 4 glass blocks"},
                    {"type": "hit", "count": 6, "text": "Land 6 spells to test the evening watch"},
                ],
                "rewards": {"jewel": 25000},
            },
            {
                "id": "watch_over_the_night_market",
                "title": "Watch over the Night Market",
                "giver": "magnolia_town_planner",
                "turn_in": "magnolia_town_planner",
                "rating": 52,
                "size": 2,
                "x": 3,
                "y": 0,
                "requires": ["lights_for_the_canal"],
                "summary": "Keep prowlers away from the late-night stalls.",
                "start": "Pickpockets and hired thugs have been circling the canal stalls. Clear them out before closing time.",
                "done": "Not a single stall lost a coin tonight. Thank you.",
                "tasks": [
                    {"type": "defeat", "target": "minecraft:pillager", "name": "Canal Prowler", "role": "minion", "count": 4},
                    {"type": "defeat", "target": "minecraft:vindicator", "name": "Market Bruiser", "role": "miniboss", "count": 1, "scale": 1.15, "tint": "D97A2E"},
                    {"type": "hit", "count": 8, "text": "Land 8 spells"},
                ],
                "rewards": {"jewel": 26500, "cache": "uncommon"},
            },
            {
                "id": "a_bell_for_kardia",
                "title": "A Bell for the Cathedral",
                "giver": "magnolia_town_planner",
                "turn_in": "magnolia_town_planner",
                "rating": 70,
                "size": 2,
                "x": 4,
                "y": 0,
                "requires": ["watch_over_the_night_market"],
                "summary": "Deliver bronze-bright gold for the cathedral chime and drive off trespassers.",
                "start": "The Bell Cathedral's chime cracked last winter. Bring gold up to it and chase off the intruders hanging around the steps.",
                "done": "Listen to that ring—you can hear it down by the station.",
                "tasks": [
                    {"type": "collect", "target": "minecraft:gold_ingot", "count": 8, "text": "Bring 8 gold ingots"},
                    {"type": "reach", "target": "kardia_cathedral", "text": "Go to the Bell Cathedral gate"},
                    {"type": "defeat", "target": "minecraft:stray", "name": "Cathedral Trespasser", "role": "minion", "count": 3},
                ],
                "rewards": {"jewel": 28000},
            },
            {
                "id": "bigger_than_before",
                "title": "Bigger Than Before",
                "giver": "magnolia_town_planner",
                "turn_in": "magnolia_town_planner",
                "rating": 90,
                "size": 2,
                "x": 5,
                "y": 0,
                "requires": ["a_bell_for_kardia"],
                "summary": "Finish the town's grand festival preparations.",
                "start": "Rosehaven is ready to outshine every past year. Craft a parade banner, bring glowstone dust, and put on a bright show.",
                "done": "Take this festival haori—you helped build every street it marches down.",
                "tasks": [
                    {"type": "craft", "target": "minecraft:white_banner", "count": 1, "text": "Craft a parade banner"},
                    {"type": "collect", "target": "minecraft:glowstone_dust", "count": 8, "text": "Bring 8 glowstone dust"},
                    {"type": "hit", "count": 12, "text": "Land 12 spells"},
                ],
                "rewards": {"jewel": 29500, "cache": "rare", "cosmetics": ["outfit_festival_haori"]},
            },
        ],
    }


def guild_growth() -> dict:
    return {
        "title": "Strengthening the Guild",
        "kind": "side",
        "order": 31,
        "rating": 30,
        "summary": "Outfitting the guild hall from fresh banners to the late-night watch.",
        "quests": [
            {
                "id": "banners_on_the_wall",
                "title": "Banners on the Wall",
                "giver": "guild_quartermaster",
                "turn_in": "guild_quartermaster",
                "rating": 30,
                "size": 1,
                "x": 0,
                "y": 0,
                "summary": "Sew fresh banners to hang above the request board.",
                "start": "The old banners are frayed from too many brawls. Craft two fresh ones and bring sturdy string.",
                "done": "Sharp stitching. Up on the east rafters they go.",
                "tasks": [
                    {"type": "craft", "target": "minecraft:white_banner", "count": 2, "text": "Craft 2 white banners"},
                    {"type": "collect", "target": "minecraft:string", "count": 6, "text": "Bring 6 string"},
                    {"type": "talk", "target": "guild_quartermaster", "text": "Hand the banners to the Quartermaster"},
                ],
                "rewards": {"jewel": 24000},
            },
            {
                "id": "a_table_for_everyone",
                "title": "A Table for Everyone",
                "giver": "guild_quartermaster",
                "turn_in": "guild_quartermaster",
                "rating": 60,
                "size": 1,
                "x": 1,
                "y": 0,
                "requires": ["banners_on_the_wall"],
                "summary": "Build extra benches and stop thieves grabbing our supplies.",
                "start": "We have more newcomers than seats. Craft oak stairs for benches, build a supply barrel, and catch the thieves eyeing the yard.",
                "done": "Pull up a seat—everyone has a spot at this table now.",
                "tasks": [
                    {"type": "craft", "target": "minecraft:oak_stairs", "count": 4, "text": "Craft 4 oak stairs"},
                    {"type": "craft", "target": "minecraft:barrel", "count": 1, "text": "Craft 1 barrel"},
                    {"type": "defeat", "target": "minecraft:vindicator", "name": "Supply Thief", "role": "minion", "count": 3},
                ],
                "rewards": {"jewel": 26500},
            },
            {
                "id": "trophies_for_the_hall",
                "title": "Trophies for the Hall",
                "giver": "guild_quartermaster",
                "turn_in": "guild_quartermaster",
                "rating": 95,
                "size": 2,
                "x": 2,
                "y": 0,
                "requires": ["a_table_for_everyone"],
                "summary": "Prove your mettle against a rival challenger and bring hall gems.",
                "start": "Every hall needs a story on the mantle. Best the challenger waiting outside and bring back two emeralds for the trophy case.",
                "done": "We will carve the date right beneath it.",
                "tasks": [
                    {"type": "defeat", "target": "minecraft:evoker", "name": "Hall Challenger", "role": "miniboss", "count": 1, "scale": 1.2, "tint": "D4A843"},
                    {"type": "collect", "target": "minecraft:emerald", "count": 2, "text": "Bring 2 emeralds"},
                    {"type": "hit", "count": 15, "text": "Land 15 spells"},
                ],
                "rewards": {"jewel": 29000, "cache": "rare"},
            },
            {
                "id": "the_guild_that_never_sleeps",
                "title": "The Guild That Never Sleeps",
                "giver": "guild_quartermaster",
                "turn_in": "guild_quartermaster",
                "rating": 130,
                "size": 2,
                "x": 3,
                "y": 0,
                "requires": ["trophies_for_the_hall"],
                "summary": "Hold the night watch and complete this week's bounty hunt.",
                "start": "Work never stops in a busy guild. Hang fresh lanterns, turn back the midnight raiders, and finish this week's bounty.",
                "done": "Day or night, this roof stays strong because of mages like you.",
                "tasks": [
                    {"type": "craft", "target": "minecraft:lantern", "count": 2, "text": "Craft 2 lanterns"},
                    {"type": "defeat", "target": "minecraft:pillager", "name": "Midnight Raider", "role": "minion", "count": 4},
                    {"type": "bounty", "text": "Finish this week's bounty hunt"},
                ],
                "rewards": {"jewel": 31000, "item_satchel": "rare"},
            },
        ],
    }


def lacrima_craft() -> dict:
    craft_targets = [
        "arcaneguilds:lacrima_bread",
        "arcaneguilds:engineering_bench",
        "arcaneguilds:vehicle_chassis",
        "arcaneguilds:lacrima_cart",
        "arcaneguilds:charging_station",
        "arcaneguilds:ether_stew",
        "arcaneguilds:magic_four_wheel",
        "arcaneguilds:mounted_lacrima_cannon",
    ]
    for target in craft_targets:
        verify_mod_recipe(target)
    return {
        "title": "Lacrima and Workshop",
        "kind": "side",
        "order": 32,
        "rating": 15,
        "summary": "Learn lacrima crafting from your first shard infusion to an armed four-wheel carriage.",
        "quests": [
            {
                "id": "first_spark",
                "title": "First Spark",
                "giver": "lacrima_smith",
                "turn_in": "lacrima_smith",
                "rating": 15,
                "size": 1,
                "x": 0,
                "y": 0,
                "summary": "Bake your first lacrima-infused ration and gather iron.",
                "start": "Start small before touching heavy gear. Bake a loaf of lacrima bread and gather four iron ingots.",
                "done": "Feel that faint hum in the crust? Now you know what live lacrima feels like.",
                "tasks": [
                    {"type": "craft", "target": "arcaneguilds:lacrima_bread", "count": 1, "text": "Craft 1 Aetherglass Bread"},
                    {"type": "collect", "target": "minecraft:iron_ingot", "count": 4, "text": "Bring 4 iron ingots"},
                ],
                "rewards": {"jewel": 22500, "items": [{"id": "arcaneguilds:lacrima_shard", "count": 4}]},
            },
            {
                "id": "bench_and_hammer",
                "title": "Bench and Hammer",
                "giver": "lacrima_smith",
                "turn_in": "lacrima_smith",
                "rating": 45,
                "size": 1,
                "x": 1,
                "y": 0,
                "requires": ["first_spark"],
                "summary": "Build an Engineering Bench to assemble real vehicles.",
                "start": "You cannot bolt an axle together on a kitchen table. Craft an Engineering Bench and bring word back.",
                "done": "Fine work. Take these blueprints—you can assemble your own bike and engine on that bench anytime.",
                "tasks": [
                    {"type": "craft", "target": "arcaneguilds:engineering_bench", "count": 1, "text": "Craft 1 Engineering Bench"},
                    {"type": "talk", "target": "lacrima_smith", "text": "Show the Lacrima Smith your bench"},
                ],
                "rewards": {"jewel": 25500, "blueprints": ["magic_bike", "spark_engine"]},
            },
            {
                "id": "built_to_roll",
                "title": "Built to Roll",
                "giver": "lacrima_smith",
                "turn_in": "lacrima_smith",
                "rating": 90,
                "size": 2,
                "x": 2,
                "y": 0,
                "requires": ["bench_and_hammer"],
                "summary": "Build a chassis and your first lacrima cart.",
                "start": "Time to put wheels on the ground. Craft a Vehicle Chassis and a Lacrima Cart, then test your guard with a few spells.",
                "done": "She rolls straight and true. Now you need a reliable way to keep her charged.",
                "tasks": [
                    {"type": "craft", "target": "arcaneguilds:vehicle_chassis", "count": 1, "text": "Craft 1 Vehicle Chassis"},
                    {"type": "craft", "target": "arcaneguilds:lacrima_cart", "count": 1, "text": "Craft 1 Lacrima Cart"},
                    {"type": "hit", "count": 10, "text": "Land 10 spells"},
                ],
                "rewards": {"jewel": 28500, "cache": "uncommon"},
            },
            {
                "id": "fuel_for_the_road",
                "title": "Fuel for the Road",
                "giver": "lacrima_smith",
                "turn_in": "lacrima_smith",
                "rating": 150,
                "size": 2,
                "x": 3,
                "y": 0,
                "requires": ["built_to_roll"],
                "summary": "Build a Charging Station and pack ether stew for long trips.",
                "start": "Empty tanks strand mages miles from home. Build a Charging Station, cook a bowl of Mana Stew, and keep six shards on hand.",
                "done": "You are ready for the heavy workshop line now.",
                "tasks": [
                    {"type": "craft", "target": "arcaneguilds:charging_station", "count": 1, "text": "Craft 1 Charging Station"},
                    {"type": "craft", "target": "arcaneguilds:ether_stew", "count": 1, "text": "Craft 1 Mana Stew"},
                    {"type": "collect", "target": "arcaneguilds:lacrima_shard", "count": 6, "text": "Bring 6 Lacrima Shards"},
                ],
                "rewards": {"jewel": 31000, "item_satchel": "rare"},
            },
            {
                "id": "masterwork",
                "title": "Masterwork",
                "giver": "lacrima_smith",
                "turn_in": "lacrima_smith",
                "rating": 220,
                "size": 3,
                "x": 4,
                "y": 0,
                "requires": ["fuel_for_the_road"],
                "summary": "Build a Magic Four-Wheel and a mounted cannon while stopping a saboteur.",
                "start": "A rival smith sent a saboteur after our plans. Drive them off, then finish a Magic Four-Wheel and a Mounted Lacrima Cannon.",
                "done": "That is masterwork steel and clean crystal. Every road in Brightmarch is yours.",
                "tasks": [
                    {"type": "craft", "target": "arcaneguilds:magic_four_wheel", "count": 1, "text": "Craft 1 Magic Four-Wheel"},
                    {"type": "defeat", "target": "minecraft:vindicator", "name": "Workshop Saboteur", "role": "miniboss", "count": 1, "scale": 1.25, "tint": "44CCFF"},
                    {"type": "craft", "target": "arcaneguilds:mounted_lacrima_cannon", "count": 1, "text": "Craft 1 Mounted Lacrima Cannon"},
                ],
                "rewards": {"jewel": 33500, "cache": "rare", "item_satchel": "epic"},
            },
        ],
    }


def main() -> None:
    for npc_id, data in npcs().items():
        write_json(NPCS_DIR / f"{npc_id}.json", data)
    write_json(QUESTS_DIR / "town_growth.json", town_growth())
    write_json(QUESTS_DIR / "guild_growth.json", guild_growth())
    write_json(QUESTS_DIR / "lacrima_craft.json", lacrima_craft())
    print("Generated side414 NPCs and chapters: town_growth, guild_growth, lacrima_craft")


if __name__ == "__main__":
    main()
