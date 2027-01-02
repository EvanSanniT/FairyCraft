#!/usr/bin/env python3
"""Writes the wild biomes and the landmarks that stand in them: worldgen/biome, worldgen/structure, worldgen/structure_set,
quest_world/wild.json and the biomes' names. The code that uses them is quest/WildLands.java. Run from the repository root:

    python3 tools/art/quest_world/make_wild.py
"""
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from make_sites import DATA, WILD_LAND  # noqa: E402

LANG = DATA.parents[1] / "assets/arcaneguilds/lang/en_us.json"
SEA = "galuna_village phantom_lord akane_resort tower_of_heaven tenrou_airship dark_guild_hideout".split()

TREES = lambda *t: [{"feature": f, "tries": n} for f, n in t]
# props: kind (see WildProps.java), blocks, how many to try for in a chunk (below 1: a chance), size from and to
P = lambda kind, blocks, tries, lo=0, hi=0: {"kind": kind, "blocks": blocks.split(), "tries": tries, "size": [lo, hi]}
LEAF = "[persistent=true]"

# rock: the layers seen where the ground is steep. folk: who lives there and how often each turns up. camp: how likely a
# chunk of level ground tries for a camp. Every land biome covers land about 3,000 blocks across in the wilds; the sea ones lie in any open sea.
COUNTRIES = {
    "hakobe_snowfields": dict(
        title="Frostspine Snowfields", land="hakobe sun_village", sky=0xA9C4DC, fog=0xDCE8F2, water=0x3D57D6, grass=0x80B497, foliage=0x60A17B, temp=-.6, wet=.6,
        particle=("minecraft:snowflake", .012), music="minecraft:music.overworld.snowy_slopes", spawn="cold", folk="bandit 40, dark_mage 15, vulcan 60, wyvern 28, weretiger 26, golem 14, harpy 10, dire_wolf 40, iron_boar 16, ogre 8, frost_moth 30", camp=.008,
        ground="snow_block snow_block snow_block grass_block packed_ice", soil="dirt", bed="gravel stone", rock="stone packed_ice andesite stone",
        plants=TREES(("spruce", 3), ("pine", 1.4), ("mega_spruce", .25), ("patch_berry_bush", .2)),
        props=[P("spike", "packed_ice blue_ice packed_ice", .12, 6, 18), P("cluster", "blue_ice packed_ice light_blue_stained_glass", .05, 6, 12), P("boulder", "snow_block stone packed_ice", .4, 1.5, 4),
               P("arch", "packed_ice blue_ice", .03, 7, 11), P("giant", f"spruce_wood spruce_leaves{LEAF} snow_block", .03, 24, 34)]),
    "worth_woodsea": dict(
        title="The Deepwood", land="worth_woodsea rune_tower nirvana", sky=0x5C7F86, fog=0x5E7C74, water=0x3E6B57, grass=0x3F6B3A, foliage=0x2F5B34, temp=.6, wet=.9,
        particle=("minecraft:spore_blossom_air", .012), music="minecraft:music.overworld.old_growth_taiga", spawn="forest", folk="bandit 35, dark_mage 55, vulcan 35, goblin 40, weretiger 32, wyvern 14, lizardman 16, dire_wolf 24, mandragora 26, horned_toad 18, ogre 12, bramble_stag 14, lantern_lurker 12, veil_strider 12", camp=.007,
        ground="moss_block podzol grass_block moss_block rooted_dirt", soil="dirt", bed="mud clay", rock="mossy_cobblestone stone tuff",
        plants=TREES(("dark_oak", 6), ("mega_spruce", .8), ("swamp_oak", 1.5), ("huge_brown_mushroom", .4), ("huge_red_mushroom", .3), ("patch_large_fern", 1), ("patch_taiga_grass", 3), ("patch_brown_mushroom", .6)),
        props=[P("boulder", "mossy_cobblestone moss_block mossy_cobblestone cobblestone", .5, 1.5, 3.8), P("snag", "dark_oak_wood", .25, 7, 13), P("tuft", "shroomlight", .3),
               P("giant", f"dark_oak_wood dark_oak_leaves{LEAF} shroomlight", .05, 26, 36), P("ruin", "mossy_stone_bricks cracked_stone_bricks mossy_cobblestone", .015, 5, 9)]),
    "east_forest": dict(
        title="Eastern Pines", land="twilight_ogre windmill_hall", sky=0x86B5D8, fog=0xB9D6C4, water=0x3F9AA8, grass=0x4DA54A, foliage=0x3C9040, temp=.7, wet=.9,
        particle=("minecraft:spore_blossom_air", .006), music="minecraft:music.overworld.forest", spawn="forest", folk="bandit 45, dark_mage 15, vulcan 70, goblin 55, weretiger 28, wyvern 18, iron_boar 34, mandragora 18, ogre 14, bramble_stag 14, veil_strider 8", camp=.008,
        ground="grass_block moss_block grass_block podzol", soil="dirt", bed="clay gravel", rock="mossy_cobblestone stone moss_block andesite",
        plants=TREES(("fancy_oak", 3), ("oak", 1.5), ("birch_tall", 1), ("patch_large_fern", 1.2), ("patch_grass", 4), ("forest_flowers", .4), ("huge_red_mushroom", .15)),
        props=[P("giant", f"oak_wood oak_leaves{LEAF} shroomlight", .14, 30, 44), P("boulder", "mossy_cobblestone stone moss_block", .4, 1.5, 4), P("log", "oak_wood moss_carpet", .12, 7, 12)]),
    "oshibana_woods": dict(
        title="Railford Woods", land="eisenwald_station oshibana_station", sky=0xA8BFD6, fog=0xE3C9A2, water=0x4F7D9C, grass=0xD0A648, foliage=0xFF9A34, temp=.65, wet=.6,
        particle=None, music="minecraft:music.overworld.forest", spawn="forest", folk="bandit 90, dark_mage 25, vulcan 15, goblin 50, weretiger 20, dire_wolf 30, iron_boar 22, mandragora 16, powder_imp 30, veil_strider 8", camp=.012,
        ground="grass_block grass_block podzol coarse_dirt grass_block", soil="dirt", bed="gravel sand", rock="stone andesite granite stone",
        plants=TREES(("oak", 2.6), ("fancy_oak", 2.4), ("dark_oak", .6), ("patch_pumpkin", .08), ("patch_grass", 3), ("patch_brown_mushroom", .3)),
        props=[P("boulder", "stone mossy_cobblestone andesite", .3, 1.3, 3), P("tuft", "hay_block", .08), P("giant", f"oak_wood oak_leaves{LEAF} oak_leaves{LEAF}", .035, 22, 32),
               P("log", "oak_wood brown_mushroom", .1, 5, 9), P("ruin", "stone_bricks cracked_stone_bricks bricks", .012, 5, 8)]),
    "crocus_fields": dict(
        title="Kingsbloom Fields", land="daybreak councillor_house eclipse_gate", sky=0x8FC2F5, fog=0xF6DCEB, water=0x5DB7EF, grass=0xA2D96A, foliage=0x9ED36A, temp=.6, wet=.7,
        particle=("minecraft:cherry_leaves", .004), music="minecraft:music.overworld.cherry_grove", spawn="meadow", folk="bandit 60, dark_mage 15, vulcan 8, goblin 75, harpy 24, wyvern 10, mandragora 40, iron_boar 18, crystal_beetle 10", camp=.009,
        ground="grass_block grass_block grass_block moss_block", soil="dirt", bed="sand clay", rock="calcite diorite calcite moss_block",
        plants=TREES(("cherry", .9), ("fancy_oak", .15), ("flower_cherry", .7), ("flower_flower_forest", 2), ("patch_sunflower", .2), ("patch_grass", 3), ("patch_tall_grass", .4)),
        props=[P("meadow", "pink_tulip white_tulip red_tulip orange_tulip allium cornflower oxeye_daisy lily_of_the_valley", .9, 5, 9), P("tuft", "flowering_azalea azalea", .6),
               P("boulder", "calcite diorite moss_block", .12, 1.2, 2.6), P("giant", f"cherry_wood cherry_leaves{LEAF} cherry_leaves{LEAF}", .02, 20, 28), P("isle", "moss_block calcite diorite", .008, 6, 9)]),
    "clover_hills": dict(
        title="Greenhollow Hills", land="clover_valley exceed_lookout sky_labyrinth", sky=0x79B4FF, fog=0xCDEBD2, water=0x3FA6D9, grass=0x4FC24A, foliage=0x3FA63A, temp=.7, wet=.8,
        particle=None, music="minecraft:music.overworld.meadow", spawn="meadow", folk="bandit 60, dark_mage 15, vulcan 20, goblin 65, golem 22, wyvern 18, harpy 14, iron_boar 34, dire_wolf 16, ogre 14, powder_imp 24, bone_piper 10", camp=.009,
        ground="grass_block moss_block grass_block grass_block", soil="dirt", bed="sand gravel", rock="stone mossy_cobblestone andesite stone",
        plants=TREES(("fancy_oak", .9), ("azalea_tree", .5), ("birch_tall", .4), ("flower_meadow", 1.2), ("forest_flowers", .6), ("patch_grass", 5), ("patch_tall_grass", 1)),
        props=[P("boulder", "mossy_cobblestone stone moss_block", .3, 1.4, 3.6), P("arch", "mossy_stone_bricks stone_bricks cracked_stone_bricks", .02, 6, 10), P("isle", "moss_block stone andesite", .03, 6, 12),
               P("butte", "moss_block stone mossy_cobblestone andesite", .025, 5, 9), P("ruin", "mossy_stone_bricks stone_bricks cracked_stone_bricks", .012, 5, 9)]),
    "clover_canyonlands": dict(
        title="Greenhollow Canyons", land="clover_canyon", sky=0x7CB2F0, fog=0xF0C9A0, water=0x4F9FC2, grass=0xA8A04A, foliage=0x8E9A40, temp=1.6, wet=0, dry=True,
        particle=None, music="minecraft:music.overworld.badlands", spawn="dry", folk="bandit 90, dark_mage 15, harpy 40, lizardman 36, sand_beast 34, golem 14, wyvern 10, giant_scorpion 28, ogre 14, powder_imp 24, dust_djinn 14", camp=.012,
        ground="red_sand terracotta red_sand orange_terracotta coarse_dirt", soil="terracotta", bed="red_sand", rock="terracotta orange_terracotta red_terracotta white_terracotta brown_terracotta yellow_terracotta",
        plants=TREES(("acacia", .4), ("patch_dead_bush", 1.2), ("patch_cactus", .5), ("patch_grass", .6)),
        props=[P("butte", "red_sand terracotta orange_terracotta red_terracotta white_terracotta brown_terracotta yellow_terracotta", .16, 5, 13), P("spike", "terracotta orange_terracotta red_terracotta white_terracotta", .2, 8, 22),
               P("boulder", "red_sandstone orange_terracotta terracotta", .4, 1.6, 4), P("arch", "terracotta orange_terracotta red_terracotta", .05, 8, 13)]),
    "desierto": dict(
        title="Glasswind Desert", land="face_canyon", sky=0xB9CBD8, fog=0xEDE3C8, water=0x6FB0B8, grass=0xBDB37A, foliage=0x9FA35C, temp=1.8, wet=0, dry=True,
        particle=("minecraft:white_ash", .008), music="minecraft:music.overworld.desert", spawn="dry", folk="bandit 80, dark_mage 35, sand_beast 65, lizardman 30, rollidillo 20, golem 8, giant_scorpion 44, mandragora 12, dust_djinn 20", camp=.011,
        ground="sand sand sand smooth_sandstone sand", soil="sandstone", bed="sand", rock="sandstone smooth_sandstone cut_sandstone sandstone calcite",
        plants=TREES(("patch_dead_bush", 1.6), ("patch_cactus", .7), ("acacia", .06)),
        props=[P("butte", "sand sandstone smooth_sandstone calcite cut_sandstone", .05, 5, 11), P("spike", "sandstone calcite smooth_sandstone", .1, 7, 18), P("boulder", "sandstone smooth_sandstone", .3, 1.5, 3.8),
               P("arch", "sandstone calcite", .03, 7, 11), P("ribs", "bone_block", .012, 6, 9), P("ruin", "cut_sandstone chiseled_sandstone sandstone", .025, 5, 9), P("pool", "sandstone moss_block", .015, 3, 5)]),
    "ashen_wastes": dict(
        title="Ashen Wastes", land="dragon_grave wizards_crater cube_shadow", sky=0x6B5F63, fog=0x6E5D58, water=0x4A4F57, grass=0x6A6750, foliage=0x5A5142, temp=1.2, wet=0, dry=True,
        particle=("minecraft:ash", .06), music="minecraft:music.nether.basalt_deltas", loop="minecraft:ambient.basalt_deltas.loop", spawn="dead", folk="bandit 35, dark_mage 90, vulcan 45, golem 40, harpy 28, wyvern 10, dire_wolf 42, giant_scorpion 20, ogre 16, cinder_wraith 40, bone_piper 12", camp=.007,
        ground="coarse_dirt tuff gravel coarse_dirt basalt cobbled_deepslate", soil="tuff", bed="gravel tuff", rock="blackstone basalt smooth_basalt tuff",
        plants=TREES(("patch_dead_bush", 1.5)),
        props=[P("snag", "dark_oak_wood", .8, 5, 12), P("spike", "basalt blackstone smooth_basalt", .3, 5, 18), P("ribs", "bone_block", .05, 7, 11), P("boulder", "blackstone magma_block basalt", .4, 1.4, 3.6),
               P("tuft", "magma_block", .8), P("ruin", "polished_blackstone_bricks cracked_polished_blackstone_bricks blackstone", .015, 5, 10), P("cluster", "crying_obsidian obsidian blackstone", .02, 6, 12)]),
    "lacrima_vale": dict(
        title="Aetherglass Vale", land="lacrima_mine", sky=0x7FA6E0, fog=0xB6D3EE, water=0x45D3E6, grass=0x4FA88A, foliage=0x3F8F86, temp=.5, wet=.5,
        particle=("minecraft:end_rod", .0018), music="minecraft:music.overworld.grove", spawn="forest", folk="bandit 45, dark_mage 40, vulcan 20, golem 48, goblin 35, weretiger 18, crystal_beetle 50, mandragora 14, horned_toad 14, prism_spinner 34", camp=.008,
        ground="podzol grass_block grass_block grass_block grass_block calcite", soil="dirt", bed="calcite clay", rock="calcite stone calcite andesite",
        plants=TREES(("spruce", 2.2), ("pine", 1.2), ("patch_taiga_grass", 2), ("patch_large_fern", .6)),
        props=[P("cluster", "amethyst_block purple_stained_glass amethyst_block magenta_stained_glass", .07, 7, 16), P("cluster", "light_blue_stained_glass sea_lantern cyan_stained_glass", .07, 7, 16),
               P("spike", "amethyst_block purple_stained_glass", .25, 4, 11), P("boulder", "calcite stone amethyst_block", .4, 1.4, 3), P("isle", "moss_block calcite amethyst_block", .025, 6, 11), P("pool", "calcite amethyst_block", .03, 3, 6)]),
    "moonlit_glade": dict(
        title="Moonlit Glade", land="moonlit_shrine spirit_grave", sky=0x5A5FA8, fog=0x8F86C9, water=0x6A7BE8, grass=0x5FA89A, foliage=0x5C8FC0, temp=.6, wet=.7,
        particle=("minecraft:end_rod", .0025), music="minecraft:music.overworld.lush_caves", spawn="meadow", folk="bandit 25, dark_mage 65, vulcan 10, goblin 45, harpy 25, weretiger 24, dire_wolf 30, mandragora 24, crystal_beetle 18, horned_toad 20, bone_piper 22, veil_strider 18", camp=.006,
        ground="grass_block moss_block grass_block grass_block", soil="dirt", bed="sand clay", rock="calcite deepslate calcite tuff",
        plants=TREES(("cherry", 1.2), ("fancy_oak", 1), ("flower_cherry", .5), ("forest_flowers", .6), ("patch_grass", 3)),
        props=[P("tuft", "pearlescent_froglight", .4), P("tuft", "flowering_azalea", .5), P("spike", "calcite quartz_block smooth_quartz", .08, 6, 13), P("pool", "calcite pearlescent_froglight", .07, 3, 6),
               P("giant", f"cherry_wood cherry_leaves{LEAF} pearlescent_froglight", .035, 24, 34), P("isle", "moss_block calcite quartz_block", .02, 5, 9), P("ruin", "quartz_bricks smooth_quartz calcite", .015, 5, 8)]),
    "tenrou_jungle": dict(
        title="Elderleaf Jungle", land="old_guild_ruins", sky=0x6FC3F2, fog=0xBFE6CF, water=0x2FC6C0, grass=0x45B53C, foliage=0x2FA02E, temp=.95, wet=.9,
        particle=None, music="minecraft:music.overworld.jungle", spawn="jungle", folk="bandit 35, dark_mage 25, vulcan 50, rollidillo 45, lizardman 40, doscadon 16, horned_toad 34, mandragora 20, giant_scorpion 14, lantern_lurker 18", camp=.007,
        ground="grass_block moss_block grass_block podzol", soil="dirt", bed="sand clay", rock="mossy_cobblestone stone mossy_cobblestone andesite",
        plants=TREES(("jungle_tree", 4), ("mega_jungle_tree", .5), ("jungle_bush", 4), ("bamboo_some_podzol", .15), ("patch_grass_jungle", 4), ("patch_melon", .05), ("patch_large_fern", 1)),
        props=[P("giant", f"jungle_wood jungle_leaves{LEAF} shroomlight", .07, 32, 44), P("boulder", "mossy_cobblestone moss_block stone", .4, 1.5, 4), P("ruin", "mossy_stone_bricks mossy_cobblestone cracked_stone_bricks", .025, 5, 9),
               P("butte", "moss_block stone mossy_cobblestone", .02, 5, 9)]),
    "sunlit_sea": dict(
        title="Sunlit Sea", sea="akane_resort galuna_village", sky=0x5FC0FF, fog=0xD8F4FF, water=0x2FD9E0, grass=0x7FD05A, foliage=0x5FC04A, temp=.9, wet=.5,
        particle=None, music=None, spawn="warm_sea", folk="sea_serpent 30, harpy 45, wyvern 15, reef_crab 30", ground="sand sand grass_block", soil="sandstone", bed="sand sand sandstone", rock="sandstone calcite",
        plants=TREES(("warm_ocean_vegetation", 1.2), ("sea_pickle", .4), ("seagrass_short", 12)), props=[P("arch", "sandstone calcite", .02, 7, 12)]),
    "storm_sea": dict(
        title="Storm Sea", sea="phantom_lord tower_of_heaven tenrou_airship dark_guild_hideout", sky=0x56616F, fog=0x6C7683, water=0x2B4A5E, grass=0x5C7A58, foliage=0x4C6A4C, temp=.5, wet=.9,
        particle=None, music=None, spawn="cold_sea", folk="sea_serpent 45, harpy 30, wyvern 25, reef_crab 24", ground="stone gravel grass_block", soil="stone", bed="gravel stone tuff", rock="stone tuff andesite",
        plants=TREES(("kelp", 10), ("seagrass_mid", 8)), props=[P("boulder", "stone tuff cobblestone", .3, 2, 4), P("spike", "stone tuff andesite", .1, 12, 34)]),
}

ANIMALS = {
    "cold": [("wolf", 8, 2, 4), ("rabbit", 6, 2, 3), ("fox", 8, 2, 4), ("polar_bear", 2, 1, 2), ("goat", 5, 1, 3)],
    "forest": [("wolf", 6, 2, 4), ("fox", 5, 1, 3), ("pig", 8, 2, 4), ("chicken", 8, 2, 4), ("rabbit", 5, 2, 3)],
    "meadow": [("sheep", 10, 2, 4), ("cow", 8, 2, 4), ("horse", 5, 2, 5), ("rabbit", 6, 2, 4), ("chicken", 6, 2, 4)],
    "dry": [("rabbit", 6, 2, 3), ("armadillo", 6, 2, 3), ("donkey", 2, 1, 2), ("camel", 1, 1, 1)],
    "jungle": [("parrot", 20, 1, 2), ("ocelot", 4, 1, 2), ("panda", 3, 1, 2), ("pig", 6, 2, 4), ("chicken", 8, 2, 4)],
    "dead": [], "warm_sea": [], "cold_sea": [],
}
FISH = {"warm_sea": ([("dolphin", 3, 1, 2), ("squid", 6, 1, 4)], [("tropical_fish", 25, 6, 8), ("pufferfish", 10, 1, 3)]),
        "cold_sea": ([("squid", 6, 1, 4)], [("cod", 12, 3, 6), ("salmon", 12, 2, 5)])}

#: How many come together (1 where not said).
GROUP = {"bandit": (1, 4), "dark_mage": (1, 2), "goblin": (2, 5), "lizardman": (1, 3), "weretiger": (1, 2), "rollidillo": (1, 2), "harpy": (1, 3), "dire_wolf": (2, 4), "horned_toad": (1, 2), "mandragora": (1, 2), "powder_imp": (1, 3), "frost_moth": (1, 3), "cinder_wraith": (1, 2), "mana_leech": (3, 6)}
FOLK = "bandit dark_mage vulcan goblin lizardman weretiger sand_beast rollidillo doscadon golem harpy wyvern sea_serpent dire_wolf giant_scorpion horned_toad reef_crab mandragora iron_boar crystal_beetle ogre powder_imp hollow_mail bone_piper lantern_lurker prism_spinner rune_sentry cinder_wraith frost_moth dust_djinn bramble_stag mana_leech veil_strider".split()


def mobs(rows): return [{"type": t if ":" in t else f"minecraft:{t}", "weight": w, "minCount": a, "maxCount": b} for t, w, a, b in rows]


def biome(c):
    effects = {"sky_color": c["sky"], "fog_color": c["fog"], "water_color": c["water"], "water_fog_color": c["water"] >> 1 & 0x7F7F7F,
               "grass_color": c["grass"], "foliage_color": c["foliage"],
               "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 6000, "block_search_extent": 8, "offset": 2.0}}
    if c.get("particle"): effects["particle"] = {"options": {"type": c["particle"][0]}, "probability": c["particle"][1]}
    if c.get("music"): effects["music"] = {"sound": c["music"], "min_delay": 12000, "max_delay": 24000, "replace_current_music": False}
    if c.get("loop"): effects["ambient_sound"] = c["loop"]
    water, small = FISH.get(c["spawn"], ([], []))
    folk = [(f"arcaneguilds:{t}", int(n), *GROUP.get(t, (1, 1))) for t, n in (f.split() for f in c.get("folk", "").split(", ") if f)]
    spawners = {"monster": mobs(folk), "creature": mobs(ANIMALS[c["spawn"]]), "ambient": mobs([("bat", 10, 8, 8)]),
                "axolotls": [], "underground_water_creature": mobs([("glow_squid", 10, 4, 6)]), "water_creature": mobs(water), "water_ambient": mobs(small), "misc": []}
    assert len(folk) >= 4, "four hostile kinds in every biome"
    return {"has_precipitation": not c.get("dry", False), "temperature": c["temp"], "downfall": c["wet"], "effects": effects,
            "spawners": spawners, "spawn_costs": {}, "carvers": {}, "features": FEATURES}


#: Everything Minecraft puts in the plains except what grows there: the ores, caves' rooms and springs, and snow on cold ground.
ORES = """dirt gravel granite_upper granite_lower diorite_upper diorite_lower andesite_upper andesite_lower tuff coal_upper coal_lower iron_upper iron_middle iron_small gold gold_lower
redstone redstone_lower diamond diamond_medium diamond_large diamond_buried lapis lapis_buried copper""".split()
FEATURES = [[f"minecraft:{f}" for f in step] for step in ([], ["lake_lava_underground"], ["amethyst_geode"], ["monster_room", "monster_room_deep"], [], [],
            [f"ore_{o}" for o in ORES] + ["underwater_magma"], [], ["spring_water", "spring_lava"], ["glow_lichen"], ["freeze_top_layer"])]


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n")


def main():
    names, where = {}, {}
    for f in FOLK:
        title = f.replace("_", " ").title()
        names |= {f"entity.arcaneguilds.{f}": title, f"item.arcaneguilds.{f}_spawn_egg": f"{title} Spawn Egg"}
    for name, c in COUNTRIES.items():
        write(DATA / f"worldgen/biome/{name}.json", biome(c))
        names[f"biome.arcaneguilds.{name}"] = c["title"]
        for kind in ("land", "sea"):
            for site in c.get(kind, "").split(): where[site] = (name, kind == "sea")
    assert sorted(where) == sorted(WILD_LAND + SEA), "every wild landmark has one biome"
    assert all(sea == (site in SEA) for site, (_, sea) in where.items())
    for site, (_, sea) in where.items():
        write(DATA / f"worldgen/structure/{site}.json", {"type": "arcaneguilds:wild_landmark", "biomes": "#minecraft:is_overworld", "spawn_overrides": {},
              "step": "top_layer_modification", "terrain_adaptation": "none" if sea else "beard_thin", "site": site})
    write(DATA / "worldgen/structure_set/wild_landmarks.json", {
        "structures": [{"structure": f"arcaneguilds:{s}", "weight": 1} for s in where],
        "placement": {"type": "arcaneguilds:wild_spread", "spacing": 44, "separation": 22, "salt": 71820931}})
    write(DATA / "quest_world/wild.json", {
        "landmarks": {s: {"biome": b, "sea": sea} for s, (b, sea) in where.items()},
        "biomes": {n: {k: c[k].split() if k in ("ground", "bed", "rock") else c[k] for k in ("ground", "soil", "bed", "rock", "plants", "props")}
                       | {"sea": "land" not in c, "camp": c.get("camp", 0)} for n, c in COUNTRIES.items()}})
    tag = DATA.parent / "minecraft/tags/worldgen/biome/is_overworld.json"
    write(tag, {"replace": False, "values": [f"arcaneguilds:{n}" for n in COUNTRIES]})
    old = LANG.read_text(encoding="utf-8")
    have = json.loads(old)
    text = "\n".join(line for line in old.rstrip().splitlines()[:-1] if not any(f'"{k}":' in line for k in names)).rstrip().rstrip(",")
    LANG.write_text(text + "".join(f",\n  {json.dumps(k)}: {json.dumps(v)}" for k, v in names.items()) + "\n}\n", encoding="utf-8")
    assert have.keys() <= json.loads(LANG.read_text(encoding="utf-8")).keys()


if __name__ == "__main__": main()
