#!/usr/bin/env python3
"""Writes the Edolas dimension's worldgen JSON (plan step E1.1, docs/terraforming/edolas/PLAN.md).

Run from the repo root:  python3 tools/worldgen/edolas_worldgen.py
It overwrites the files listed in OUT below. Edit the tables here, not the JSON.

Everything is written for Minecraft 1.21.1. The density functions and placed features are referenced by vanilla
id (nothing is copied from vanilla files). The terrain is a vanilla-style mainland capped near y 168, with an
original floating-island band (y 180-300) made from the End's base noise, shifted up.
"""
import json
import pathlib

ROOT = pathlib.Path(__file__).resolve().parents[2] / "common/src/main/resources/data/arcaneguilds"
NS = "arcaneguilds"

# Edolas palette (LORE.md section 8): lime sky, pale-green fog, teal water.
SKY, FOG, WATER, WATER_FOG = 0xB5E853, 0xD8F2A0, 0x4FD6C8, 0x2A8F86
# Plant tint matches the jade Edolas grass block (tools/art/edolas/make_terrain.py).
GRASS, FOLIAGE = 0x3FAE88, 0x4AA866

# The island band. Below ISLAND_START and above ISLAND_TOP the band is always air.
ISLAND_START, ISLAND_FULL = 180, 196      # fade in
ISLAND_FADE, ISLAND_TOP = 250, 300        # fade out
ISLAND_BIAS = -0.08                       # lower = fewer, smaller islands
MAINLAND_FADE, MAINLAND_TOP = 128, 168    # mountains flatten into mesas here
SKY_DEPTH = -0.75                         # biome-depth point for sky_isles (boundary lands near y 176)

# Vanilla placed-feature ids per decoration step, and spawn lists, by vanilla look-alike biome.
BASE = {'beach': {'ambient': [{'maxCount': 8, 'minCount': 8, 'type': 'minecraft:bat', 'weight': 10}],
           'creature': [{'maxCount': 5, 'minCount': 2, 'type': 'minecraft:turtle', 'weight': 5}],
           'features': [[], ['minecraft:lake_lava_underground', 'minecraft:lake_lava_surface'],
                        ['minecraft:amethyst_geode'], ['minecraft:monster_room', 'minecraft:monster_room_deep'], [],
                        [],
                        ['minecraft:ore_dirt', 'minecraft:ore_gravel', 'minecraft:ore_granite_upper',
                         'minecraft:ore_granite_lower', 'minecraft:ore_diorite_upper', 'minecraft:ore_diorite_lower',
                         'minecraft:ore_andesite_upper', 'minecraft:ore_andesite_lower', 'minecraft:ore_tuff',
                         'minecraft:ore_coal_upper', 'minecraft:ore_coal_lower', 'minecraft:ore_iron_upper',
                         'minecraft:ore_iron_middle', 'minecraft:ore_iron_small', 'minecraft:ore_gold',
                         'minecraft:ore_gold_lower', 'minecraft:ore_redstone', 'minecraft:ore_redstone_lower',
                         'minecraft:ore_diamond', 'minecraft:ore_diamond_medium', 'minecraft:ore_diamond_large',
                         'minecraft:ore_diamond_buried', 'minecraft:ore_lapis', 'minecraft:ore_lapis_buried',
                         'minecraft:ore_copper', 'minecraft:underwater_magma', 'minecraft:disk_sand',
                         'minecraft:disk_clay', 'minecraft:disk_gravel'],
                        [], ['minecraft:spring_water', 'minecraft:spring_lava'],
                        ['minecraft:glow_lichen', 'minecraft:flower_default', 'minecraft:patch_grass_badlands',
                         'minecraft:brown_mushroom_normal', 'minecraft:red_mushroom_normal',
                         'minecraft:patch_sugar_cane', 'minecraft:patch_pumpkin'],
                        ['minecraft:freeze_top_layer']],
           'monster': [{'maxCount': 4, 'minCount': 4, 'type': 'minecraft:spider', 'weight': 100},
                       {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:zombie', 'weight': 95},
                       {'maxCount': 1, 'minCount': 1, 'type': 'minecraft:zombie_villager', 'weight': 5},
                       {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:skeleton', 'weight': 100},
                       {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:creeper', 'weight': 100},
                       {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:slime', 'weight': 100},
                       {'maxCount': 4, 'minCount': 1, 'type': 'minecraft:enderman', 'weight': 10},
                       {'maxCount': 1, 'minCount': 1, 'type': 'minecraft:witch', 'weight': 5}]},
 'dark_forest': {'ambient': [{'maxCount': 8, 'minCount': 8, 'type': 'minecraft:bat', 'weight': 10}],
                 'creature': [{'maxCount': 4, 'minCount': 4, 'type': 'minecraft:sheep', 'weight': 12},
                              {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:pig', 'weight': 10},
                              {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:chicken', 'weight': 10},
                              {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:cow', 'weight': 8}],
                 'features': [[], ['minecraft:lake_lava_underground', 'minecraft:lake_lava_surface'],
                              ['minecraft:amethyst_geode'], ['minecraft:monster_room', 'minecraft:monster_room_deep'],
                              [], [],
                              ['minecraft:ore_dirt', 'minecraft:ore_gravel', 'minecraft:ore_granite_upper',
                               'minecraft:ore_granite_lower', 'minecraft:ore_diorite_upper',
                               'minecraft:ore_diorite_lower', 'minecraft:ore_andesite_upper',
                               'minecraft:ore_andesite_lower', 'minecraft:ore_tuff', 'minecraft:ore_coal_upper',
                               'minecraft:ore_coal_lower', 'minecraft:ore_iron_upper', 'minecraft:ore_iron_middle',
                               'minecraft:ore_iron_small', 'minecraft:ore_gold', 'minecraft:ore_gold_lower',
                               'minecraft:ore_redstone', 'minecraft:ore_redstone_lower', 'minecraft:ore_diamond',
                               'minecraft:ore_diamond_medium', 'minecraft:ore_diamond_large',
                               'minecraft:ore_diamond_buried', 'minecraft:ore_lapis', 'minecraft:ore_lapis_buried',
                               'minecraft:ore_copper', 'minecraft:underwater_magma', 'minecraft:disk_sand',
                               'minecraft:disk_clay', 'minecraft:disk_gravel'],
                              [], ['minecraft:spring_water', 'minecraft:spring_lava'],
                              ['minecraft:glow_lichen', 'minecraft:dark_forest_vegetation',
                               'minecraft:forest_flowers', 'minecraft:flower_default', 'minecraft:patch_grass_forest',
                               'minecraft:brown_mushroom_normal', 'minecraft:red_mushroom_normal',
                               'minecraft:patch_sugar_cane', 'minecraft:patch_pumpkin'],
                              ['minecraft:freeze_top_layer']],
                 'monster': [{'maxCount': 4, 'minCount': 4, 'type': 'minecraft:spider', 'weight': 100},
                             {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:zombie', 'weight': 95},
                             {'maxCount': 1, 'minCount': 1, 'type': 'minecraft:zombie_villager', 'weight': 5},
                             {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:skeleton', 'weight': 100},
                             {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:creeper', 'weight': 100},
                             {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:slime', 'weight': 100},
                             {'maxCount': 4, 'minCount': 1, 'type': 'minecraft:enderman', 'weight': 10},
                             {'maxCount': 1, 'minCount': 1, 'type': 'minecraft:witch', 'weight': 5}]},
 'plains': {'ambient': [{'maxCount': 8, 'minCount': 8, 'type': 'minecraft:bat', 'weight': 10}],
            'creature': [{'maxCount': 4, 'minCount': 4, 'type': 'minecraft:sheep', 'weight': 12},
                         {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:pig', 'weight': 10},
                         {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:chicken', 'weight': 10},
                         {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:cow', 'weight': 8},
                         {'maxCount': 6, 'minCount': 2, 'type': 'minecraft:horse', 'weight': 5},
                         {'maxCount': 3, 'minCount': 1, 'type': 'minecraft:donkey', 'weight': 1}],
            'features': [[], ['minecraft:lake_lava_underground', 'minecraft:lake_lava_surface'],
                         ['minecraft:amethyst_geode'], ['minecraft:monster_room', 'minecraft:monster_room_deep'], [],
                         [],
                         ['minecraft:ore_dirt', 'minecraft:ore_gravel', 'minecraft:ore_granite_upper',
                          'minecraft:ore_granite_lower', 'minecraft:ore_diorite_upper', 'minecraft:ore_diorite_lower',
                          'minecraft:ore_andesite_upper', 'minecraft:ore_andesite_lower', 'minecraft:ore_tuff',
                          'minecraft:ore_coal_upper', 'minecraft:ore_coal_lower', 'minecraft:ore_iron_upper',
                          'minecraft:ore_iron_middle', 'minecraft:ore_iron_small', 'minecraft:ore_gold',
                          'minecraft:ore_gold_lower', 'minecraft:ore_redstone', 'minecraft:ore_redstone_lower',
                          'minecraft:ore_diamond', 'minecraft:ore_diamond_medium', 'minecraft:ore_diamond_large',
                          'minecraft:ore_diamond_buried', 'minecraft:ore_lapis', 'minecraft:ore_lapis_buried',
                          'minecraft:ore_copper', 'minecraft:underwater_magma', 'minecraft:disk_sand',
                          'minecraft:disk_clay', 'minecraft:disk_gravel'],
                         [], ['minecraft:spring_water', 'minecraft:spring_lava'],
                         ['minecraft:glow_lichen', 'minecraft:patch_tall_grass_2', 'minecraft:trees_plains',
                          'minecraft:flower_plains', 'minecraft:patch_grass_plain', 'minecraft:brown_mushroom_normal',
                          'minecraft:red_mushroom_normal', 'minecraft:patch_sugar_cane', 'minecraft:patch_pumpkin'],
                         ['minecraft:freeze_top_layer']],
            'monster': [{'maxCount': 4, 'minCount': 4, 'type': 'minecraft:spider', 'weight': 100},
                        {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:zombie', 'weight': 95},
                        {'maxCount': 1, 'minCount': 1, 'type': 'minecraft:zombie_villager', 'weight': 5},
                        {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:skeleton', 'weight': 100},
                        {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:creeper', 'weight': 100},
                        {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:slime', 'weight': 100},
                        {'maxCount': 4, 'minCount': 1, 'type': 'minecraft:enderman', 'weight': 10},
                        {'maxCount': 1, 'minCount': 1, 'type': 'minecraft:witch', 'weight': 5}]},
 'windswept_hills': {'ambient': [{'maxCount': 8, 'minCount': 8, 'type': 'minecraft:bat', 'weight': 10}],
                     'creature': [{'maxCount': 4, 'minCount': 4, 'type': 'minecraft:sheep', 'weight': 12},
                                  {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:pig', 'weight': 10},
                                  {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:chicken', 'weight': 10},
                                  {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:cow', 'weight': 8},
                                  {'maxCount': 6, 'minCount': 4, 'type': 'minecraft:llama', 'weight': 5}],
                     'features': [[], ['minecraft:lake_lava_underground', 'minecraft:lake_lava_surface'],
                                  ['minecraft:amethyst_geode'],
                                  ['minecraft:monster_room', 'minecraft:monster_room_deep'], [], [],
                                  ['minecraft:ore_dirt', 'minecraft:ore_gravel', 'minecraft:ore_granite_upper',
                                   'minecraft:ore_granite_lower', 'minecraft:ore_diorite_upper',
                                   'minecraft:ore_diorite_lower', 'minecraft:ore_andesite_upper',
                                   'minecraft:ore_andesite_lower', 'minecraft:ore_tuff', 'minecraft:ore_coal_upper',
                                   'minecraft:ore_coal_lower', 'minecraft:ore_iron_upper',
                                   'minecraft:ore_iron_middle', 'minecraft:ore_iron_small', 'minecraft:ore_gold',
                                   'minecraft:ore_gold_lower', 'minecraft:ore_redstone',
                                   'minecraft:ore_redstone_lower', 'minecraft:ore_diamond',
                                   'minecraft:ore_diamond_medium', 'minecraft:ore_diamond_large',
                                   'minecraft:ore_diamond_buried', 'minecraft:ore_lapis',
                                   'minecraft:ore_lapis_buried', 'minecraft:ore_copper', 'minecraft:underwater_magma',
                                   'minecraft:disk_sand', 'minecraft:disk_clay', 'minecraft:disk_gravel',
                                   'minecraft:ore_emerald'],
                                  ['minecraft:ore_infested'], ['minecraft:spring_water', 'minecraft:spring_lava'],
                                  ['minecraft:glow_lichen', 'minecraft:trees_windswept_hills',
                                   'minecraft:flower_default', 'minecraft:patch_grass_badlands',
                                   'minecraft:brown_mushroom_normal', 'minecraft:red_mushroom_normal',
                                   'minecraft:patch_sugar_cane', 'minecraft:patch_pumpkin'],
                                  ['minecraft:freeze_top_layer']],
                     'monster': [{'maxCount': 4, 'minCount': 4, 'type': 'minecraft:spider', 'weight': 100},
                                 {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:zombie', 'weight': 95},
                                 {'maxCount': 1, 'minCount': 1, 'type': 'minecraft:zombie_villager', 'weight': 5},
                                 {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:skeleton', 'weight': 100},
                                 {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:creeper', 'weight': 100},
                                 {'maxCount': 4, 'minCount': 4, 'type': 'minecraft:slime', 'weight': 100},
                                 {'maxCount': 4, 'minCount': 1, 'type': 'minecraft:enderman', 'weight': 10},
                                 {'maxCount': 1, 'minCount': 1, 'type': 'minecraft:witch', 'weight': 5}]}}

# biome -> (look-alike, temperature, downfall, multi_noise parameters or None if never generated)
FULL = [-1.0, 1.0]
BIOMES = {
    "sycca_coast":       ("beach",           0.8, 0.4, dict(continentalness=[-1.2, -0.11])),
    "royal_plains":      ("plains",          0.8, 0.4, dict(continentalness=[-0.11, 1.0], erosion=[-0.2, 1.0], humidity=[-1.0, 0.1])),
    "hollow_woods":      ("dark_forest",     0.7, 0.8, dict(continentalness=[-0.11, 1.0], erosion=[-0.2, 1.0], humidity=[0.1, 1.0])),
    "lacrima_highlands": ("windswept_hills", 0.4, 0.3, dict(continentalness=[0.2, 1.0], erosion=[-1.0, -0.2])),
    "sky_isles":         ("plains",          0.7, 0.5, dict(depth=SKY_DEPTH)),
    "fallen_isles":      ("plains",          0.7, 0.5, None),   # placed only by the E4 finale
}


def g(from_y, to_y, from_value, to_value):
    return {"type": "minecraft:y_clamped_gradient", "from_y": from_y, "to_y": to_y,
            "from_value": from_value, "to_value": to_value}


def add(a, b):
    return {"type": "minecraft:add", "argument1": a, "argument2": b}


def mul(a, b):
    return {"type": "minecraft:mul", "argument1": a, "argument2": b}


def taper(lo, hi_fade, hi, edge, inner):
    """inner between lo and hi_fade, easing to `edge` (air) below lo and above hi."""
    return add(edge, mul(g(lo[0], lo[1], 0.0, 1.0), add(-edge, add(-23.4375, mul(g(hi_fade, hi, 1.0, 0.0),
                                                                              add(23.4375, inner))))))


def biome(name):
    like, temp, down, _ = BIOMES[name]
    b = BASE[like]
    features = [list(step) for step in b["features"]]
    features[1] = [f for f in features[1] if f != "minecraft:lake_lava_surface"]  # no lava pools on islands
    while len(features) < 7:
        features.append([])
    features[6] += LACRIMA_ORE.get(name, [])  # E2.3: step 6 is underground_ores
    return {
        "has_precipitation": True, "temperature": temp, "downfall": down,
        "effects": {"sky_color": SKY, "fog_color": FOG, "water_color": WATER, "water_fog_color": WATER_FOG,
                    "grass_color": GRASS, "foliage_color": FOLIAGE,
                    "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 6000,
                                   "block_search_extent": 8, "offset": 2.0}},
        "spawners": {"monster": b["monster"], "creature": b["creature"], "ambient": b["ambient"],
                     "water_creature": [], "underground_water_creature": [], "water_ambient": [],
                     "misc": [], "axolotls": []},
        "spawn_costs": {},
        "carvers": {"air": ["minecraft:cave", "minecraft:cave_extra_underground", "minecraft:canyon"]},
        "features": features,
    }


# E2.3 Lacrima Ore (PLAN.md): veins in the Lacrima Highlands, and seams under the floating islands.
LACRIMA_ORE = {"lacrima_highlands": [f"{NS}:lacrima_ore"], "sky_isles": [f"{NS}:lacrima_ore_isles"],
               "fallen_isles": [f"{NS}:lacrima_ore_isles"]}


def ore_configured():
    target = lambda tag, b: {"target": {"predicate_type": "minecraft:tag_match", "tag": tag},
                             "state": {"Name": b}}
    ore = f"{NS}:lacrima_ore"
    return {"type": "minecraft:ore", "config": {"size": 7, "discard_chance_on_air_exposure": 0.0, "targets": [
        target("minecraft:stone_ore_replaceables", ore), target("minecraft:deepslate_ore_replaceables", ore)]}}


def ore_placed(count, lo, hi):
    return lambda: {"feature": f"{NS}:lacrima_ore", "placement": [
        {"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"},
        {"type": "minecraft:height_range", "height": {"type": "minecraft:trapezoid",
                                                      "min_inclusive": {"absolute": lo},
                                                      "max_inclusive": {"absolute": hi}}},
        {"type": "minecraft:biome"}]}


def noise_settings():
    mainland_core = {"type": "minecraft:min", "argument1": "minecraft:overworld/sloped_cheese",
                     "argument2": mul(5.0, "minecraft:overworld/caves/entrances")}
    # Solid floor at the bottom, mainland in the middle, air above MAINLAND_TOP.
    mainland = add(0.1171875, mul(g(-64, -40, 0.0, 1.0), add(-0.1171875,
                   add(-0.078125, mul(g(MAINLAND_FADE, MAINLAND_TOP, 1.0, 0.0), add(0.078125, mainland_core))))))
    islands = taper((ISLAND_START, ISLAND_FULL), ISLAND_FADE, ISLAND_TOP, -0.234375,
                    add(ISLAND_BIAS, "minecraft:end/base_3d_noise"))
    terrain = {"type": "minecraft:max", "argument1": mainland, "argument2": islands}
    final = {"type": "minecraft:min",
             "argument1": {"type": "minecraft:squeeze", "argument": mul(0.64, {"type": "minecraft:interpolated",
                           "argument": {"type": "minecraft:blend_density", "argument": terrain}})},
             "argument2": "minecraft:overworld/caves/noodle"}
    initial = add(0.1171875, mul(g(-64, -40, 0.0, 1.0), add(-0.1171875, add(-0.078125,
              mul(g(MAINLAND_FADE, MAINLAND_TOP, 1.0, 0.0), add(0.078125, {"type": "minecraft:clamp",
                  "min": -64.0, "max": 64.0, "input": add(-0.703125, mul(4.0, {"type": "minecraft:quarter_negative",
                  "argument": mul("minecraft:overworld/depth", {"type": "minecraft:cache_2d",
                                  "argument": "minecraft:overworld/factor"})}))}))))))

    def climate(noise):
        return {"type": "minecraft:shifted_noise", "noise": noise, "shift_x": "minecraft:shift_x", "shift_y": 0.0,
                "shift_z": "minecraft:shift_z", "xz_scale": 0.25, "y_scale": 0.0}

    router = {
        "barrier": {"type": "minecraft:noise", "noise": "minecraft:aquifer_barrier", "xz_scale": 1.0, "y_scale": 0.5},
        "fluid_level_floodedness": {"type": "minecraft:noise", "noise": "minecraft:aquifer_fluid_level_floodedness",
                                    "xz_scale": 1.0, "y_scale": 0.67},
        "fluid_level_spread": {"type": "minecraft:noise", "noise": "minecraft:aquifer_fluid_level_spread",
                               "xz_scale": 1.0, "y_scale": 0.7142857142857143},
        "lava": {"type": "minecraft:noise", "noise": "minecraft:aquifer_lava", "xz_scale": 1.0, "y_scale": 1.0},
        "temperature": climate("minecraft:temperature"),
        "vegetation": climate("minecraft:vegetation"),
        "continents": "minecraft:overworld/continents",
        "erosion": "minecraft:overworld/erosion",
        # Biome depth follows height only, so sky_isles is chosen in the island band and nowhere else.
        "depth": g(-64, 320, 1.5, -1.5),
        "ridges": "minecraft:overworld/ridges",
        "initial_density_without_jaggedness": initial,
        "final_density": final,
        "vein_toggle": 0.0, "vein_ridged": 0.0, "vein_gap": 0.0,   # no copper/iron veins: Edolas ore is lacrima (E2.3)
    }
    return {
        "sea_level": 63, "disable_mob_generation": False, "aquifers_enabled": True, "ore_veins_enabled": False,
        "legacy_random_source": False,
        "default_block": {"Name": "minecraft:stone"},
        "default_fluid": {"Name": "minecraft:water", "Properties": {"level": "0"}},
        "noise": {"min_y": -64, "height": 384, "size_horizontal": 1, "size_vertical": 2},
        "noise_router": router,
        "spawn_target": [],
        "surface_rule": surface_rule(),
    }


def block(name):
    return {"type": "minecraft:block", "result_state": {"Name": name}}


def when(condition, result):
    return {"type": "minecraft:condition", "if_true": condition, "then_run": result}


def surface_rule():
    coast = {"type": "minecraft:biome", "biome_is": [f"{NS}:sycca_coast"]}
    dry = {"type": "minecraft:water", "offset": -1, "surface_depth_multiplier": 0, "add_stone_depth": False}
    floor = {"type": "minecraft:stone_depth", "offset": 0, "add_surface_depth": False, "secondary_depth_range": 0,
             "surface_type": "floor"}
    under_floor = {"type": "minecraft:stone_depth", "offset": 0, "add_surface_depth": True, "secondary_depth_range": 0,
                   "surface_type": "floor"}
    return {"type": "minecraft:sequence", "sequence": [
        when({"type": "minecraft:vertical_gradient", "random_name": "minecraft:bedrock_floor",
              "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}},
             block("minecraft:bedrock")),
        when({"type": "minecraft:above_preliminary_surface"}, {"type": "minecraft:sequence", "sequence": [
            when(floor, {"type": "minecraft:sequence", "sequence": [
                when(coast, block("minecraft:sand")),
                when(dry, block(f"{NS}:edolas_grass_block")),
                block(f"{NS}:edolas_dirt"),
            ]}),
            when(under_floor, {"type": "minecraft:sequence", "sequence": [
                when(coast, block("minecraft:sandstone")),
                block(f"{NS}:edolas_dirt"),
            ]}),
        ]}),
    ]}


def dimension_type():
    return {
        "ultrawarm": False, "natural": False, "coordinate_scale": 1.0, "has_skylight": True, "has_ceiling": False,
        "ambient_light": 0.1, "piglin_safe": True, "bed_works": False, "respawn_anchor_works": False,
        "has_raids": False, "logical_height": 384, "min_y": -64, "height": 384,
        "infiniburn": "#minecraft:infiniburn_overworld", "effects": "minecraft:overworld",
        "monster_spawn_light_level": 0, "monster_spawn_block_light_limit": 0,
    }


def dimension():
    full = {k: FULL for k in ("temperature", "humidity", "continentalness", "erosion", "weirdness")}
    entries = []
    for name, (_, _, _, params) in BIOMES.items():
        if params is None:
            continue
        p = dict(full, depth=0.0, offset=0.0)
        p.update(params)
        entries.append({"biome": f"{NS}:{name}", "parameters": p})
    return {"type": f"{NS}:edolas", "generator": {"type": "minecraft:noise", "settings": f"{NS}:edolas",
            "biome_source": {"type": "minecraft:multi_noise", "biomes": entries}}}


OUT = {
    "dimension_type/edolas.json": dimension_type,
    "dimension/edolas.json": dimension,
    "worldgen/noise_settings/edolas.json": noise_settings,
    "worldgen/configured_feature/lacrima_ore.json": ore_configured,
    "worldgen/placed_feature/lacrima_ore.json": ore_placed(14, -32, 160),
    "worldgen/placed_feature/lacrima_ore_isles.json": ore_placed(10, 180, 232),
    **{f"worldgen/biome/{name}.json": (lambda n=name: biome(n)) for name in BIOMES},
}

if __name__ == "__main__":
    for rel, make in OUT.items():
        path = ROOT / rel
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps(make(), indent=2) + "\n")
        print("wrote", path.relative_to(ROOT.parents[5]))
    # The GameTest world uses a flat preset that lists its dimensions, so Edolas must be in it too.
    preset = ROOT.parents[5] / "tools/test/fixture/data/minecraft/worldgen/world_preset/flat.json"
    data = json.loads(preset.read_text())
    data["dimensions"][f"{NS}:edolas"] = dimension()
    preset.write_text(json.dumps(data))
    print("wrote", preset.relative_to(ROOT.parents[5]))
