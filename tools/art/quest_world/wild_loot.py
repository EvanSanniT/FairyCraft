"""Regenerate just wild entity loot from the repository root, without the art dependencies."""
import json
from pathlib import Path

OUTPUT = Path("common/src/main/resources/data/arcaneguilds/loot_table/entities")
# One weighted draw. Weights are per thousand for player kills. Missing weight means no drop.
# Only ordinary materials can fill extra slots, so a kill never rolls two prizes.
COMMON = {
    "bandit": ({"bread": 70, "gunpowder": 100, "gold_nugget": 125, "arrow": 200, "leather": 130},
               {"lacrima_shard": 12, "emerald": 10, "treasure_map": 3}),
    "goblin": ({"apple": 180, "stick": 80, "rotten_flesh": 120, "gold_nugget": 100}, {"sweet_berries": 114, "lacrima_shard": 6}),
    "dire_wolf": ({"leather": 270, "bone": 222, "mutton": 200}, {"lacrima_shard": 8}),
    "harpy": ({"feather": 350, "chicken": 130, "string": 60, "egg": 100}, {"wind_charge": 60}),
    "horned_toad": ({"slime_ball": 400, "leather": 200}, {"lily_pad": 100}),
    "mandragora": ({"stick": 170, "bone_meal": 250, "spider_eye": 100}, {"glow_berries": 160, "golden_carrot": 20}),
    "weretiger": ({"leather": 250, "bone": 150, "rabbit": 180}, {"string": 120}),
    "lizardman": ({"leather": 300, "cod": 200}, {"iron_nugget": 150, "prismarine_shard": 50}),
    "powder_imp": ({"gunpowder": 520, "coal": 120}, {"firework_rocket": 60}),
    "bone_piper": ({"bone": 480, "bone_meal": 220}, {"disc_fragment_5": 20}),
    "frost_moth": ({"snowball": 420, "feather": 260}, {"blue_ice": 40}),
    "mana_leech": ({"slime_ball": 360}, {"glowstone_dust": 60}),
}
STRONG = {
    "dark_mage": ({"redstone": 230, "glowstone_dust": 300, "paper": 180},
                  {"ender_pearl": 120, "bread": 80, "lacrima_shard": 60, "emerald": 30}),
    "vulcan": ({"leather": 400, "bone": 200, "mutton": 300}, {"sweet_berries": 100}),
    "sand_beast": ({"leather": 440, "mutton": 400}, {"gold_nugget": 150, "goat_horn": 10}),
    "rollidillo": ({"bone": 250, "armadillo_scute": 500, "melon_slice": 250}, {}),
    "giant_scorpion": ({"string": 420, "spider_eye": 400}, {"gold_nugget": 150, "lacrima_shard": 30}),
    "reef_crab": ({"cod": 450, "prismarine_shard": 490}, {"nautilus_shell": 20, "lacrima_shard": 40}),
    "iron_boar": ({"porkchop": 400, "leather": 400}, {"iron_nugget": 200}),
    "crystal_beetle": ({"amethyst_shard": 550, "glowstone_dust": 300}, {"lacrima_shard": 150}),
    "sea_serpent": ({"cod": 350, "salmon": 300}, {"prismarine_crystals": 250, "lacrima_shard": 70, "nautilus_shell": 30}),
    "hollow_mail": ({"iron_ingot": 340, "iron_nugget": 400, "chain": 190}, {"chainmail_helmet": 20, "chainmail_chestplate": 15, "chainmail_leggings": 15, "chainmail_boots": 20}),
    "lantern_lurker": ({"slime_ball": 420, "leather": 330}, {"glow_ink_sac": 250}),
    "prism_spinner": ({"string": 400, "spider_eye": 250}, {"amethyst_shard": 350}),
    "rune_sentry": ({"paper": 500, "cobblestone": 350}, {"lacrima_shard": 150}),
    "cinder_wraith": ({"blaze_powder": 450, "coal": 350}, {"blaze_rod": 200}),
    "dust_djinn": ({"gold_nugget": 540, "glass": 450}, {"treasure_map": 10}),
    "bramble_stag": ({"leather": 400, "oak_sapling": 280, "honeycomb": 220}, {"honey_bottle": 70, "bramble_antler": 30}),
    "veil_strider": ({"phantom_membrane": 200, "string": 380}, {"ender_pearl": 420}),
    "wyvern": ({"leather": 380, "beef": 200, "bone": 150}, {"phantom_membrane": 200, "lacrima_shard": 70}),
}
# Pandemonium's A-class miniboss species. Named world bosses also pay their own encounter rewards.
MINI = {
    "doscadon": ({"bone": 200, "beef": 350, "leather": 370}, {"emerald": 80}),
    "golem": ({"cobblestone": 300}, {"lacrima_shard": 150, "raw_iron": 350, "amethyst_shard": 190, "diamond": 10}),
    "ogre": ({"beef": 400, "bone": 390}, {"emerald": 100, "lacrima_shard": 100, "treasure_map": 10}),
}


def entry(item, weight, player=False):
    namespace = "arcaneguilds" if item in ("lacrima_shard", "treasure_map", "bramble_antler") else "minecraft"
    result = {"type": "minecraft:item", "name": f"{namespace}:{item}", "weight": weight}
    if player:
        result["conditions"] = [{"condition": "minecraft:killed_by_player"}]
    return result


def generate():
    for minimum, tier in enumerate((COMMON, STRONG, MINI)):
        for mob, (materials, prizes) in tier.items():
            base = [entry(k, v) for k, v in materials.items()]
            choices = base + [entry(k, v, True) for k, v in prizes.items()]
            remaining = 1000 - sum(e["weight"] for e in choices)
            if minimum == 0 and remaining > 0:
                choices.append({"type": "minecraft:empty", "weight": remaining})
            elif remaining != 0:
                raise ValueError(mob)
            pools = [{"rolls": 1, "entries": choices}]
            if minimum == 2:
                pools.append({"rolls": 1, "entries": base})
            if minimum:
                pools.append({"rolls": 1, "entries": base, "conditions": [
                    {"condition": "minecraft:killed_by_player"},
                    {"condition": "minecraft:random_chance", "chance": 0.35}]})
            data = {"type": "minecraft:entity", "pools": pools}
            (OUTPUT / f"{mob}.json").write_text(json.dumps(data, indent=2) + "\n")


if __name__ == "__main__":
    generate()
