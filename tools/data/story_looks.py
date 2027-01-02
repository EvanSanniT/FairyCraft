#!/usr/bin/env python3
"""
Idempotently updates ALL 85 story defeat steps so zero story enemies are plain vanilla mobs:
- Beasts, demons & dragons -> arcaneguilds:story_beast + custom low-poly model ("look")
- All human bosses, minibosses & soldier groups -> arcaneguilds:story_mage + shaded 64x64 skin ("look"),
  optional 3D "extra" layer, and matching "style" for BossSpells!
"""
import json
from pathlib import Path

QDIR = Path(__file__).resolve().parents[2] / "common/src/main/resources/data/arcaneguilds/quests"

# name -> (entity_target, look, extra, style_if_blank)
MAP = {
    # Beasts, demons & dragons (StoryBeast custom low-poly models)
    "Snow Vulcan":                ("arcaneguilds:story_beast", "snow_vulcan",     "", "vulcan"),
    "White-Fur Alpha":            ("arcaneguilds:story_beast", "white_fur_alpha", "", "vulcan"),
    "Frostspine Ape King":            ("arcaneguilds:story_beast", "hakobe_ape_king", "", "brawler"),
    "Lullaby Demon":              ("arcaneguilds:story_beast", "lullaby_demon",   "", "dark_demon"),
    "The Ice Demon":              ("arcaneguilds:story_beast", "ice_demon",       "", "ice_demon"),
    "Giant Temple Rat":           ("arcaneguilds:story_beast", "giant_temple_rat","", "rat"),
    "Dragon of the Eclipse":      ("arcaneguilds:story_beast", "eclipse_dragon",  "", "dragon"),
    "Dread Engine":                 ("arcaneguilds:story_beast", "dorma_anim",      "", "lightning"),

    # Daybreak
    "Mansion Guard":              ("arcaneguilds:story_mage", "mansion_guard",         "shoulder",       ""),
    "Mansion Captain":            ("arcaneguilds:story_mage", "mansion_captain",       "cape,sword",     "sword"),
    "The Duke's Hired Guard":     ("arcaneguilds:story_mage", "dukes_hired_guard",     "cape,sword",     "sword"),
    "Southern Wolf Mercenary":    ("arcaneguilds:story_mage", "southern_wolf",         "shoulder,sword", "wolves"),
    "The Burrowing Duke":         ("arcaneguilds:story_mage", "burrowing_duke",        "crown,cape",     "burrow"),

    # Eisenwald
    "Eisenwald Grunt":            ("arcaneguilds:story_mage", "eisenwald_grunt",       "",               ""),
    "Eisenwald Wind Guard":       ("arcaneguilds:story_mage", "eisenwald_grunt",       "hood",           ""),
    "Eisenwald Shadow Mage":      ("arcaneguilds:story_mage", "eisenwald_shadow_mage", "cape,staff",     "shades"),
    "Reaper of Eisenwald":        ("arcaneguilds:story_mage", "storm_reaper",          "hood,cape",      "wind_mail"),
    "Reaper in Storm Mail":       ("arcaneguilds:story_mage", "storm_reaper",          "hood,cape",      "wind_mail"),
    "Ribbon Mage of Eisenwald":   ("arcaneguilds:story_mage", "ribbon_mage",           "cape",           "ribbons"),

    # Galuna
    "Cult Raider":                ("arcaneguilds:story_mage", "cult_raider",           "hood",           ""),
    "Moon-Drip Acolyte":          ("arcaneguilds:story_mage", "cult_raider",           "hood",           ""),
    "Moon-Drip Cultist":          ("arcaneguilds:story_mage", "moon_drip_cultist",     "hood,staff",     "dark_demon"),
    "Scaled Island Warrior":      ("arcaneguilds:story_mage", "island_warrior",        "horns,sword",    "sword"),
    "Rival Ice Mage":             ("arcaneguilds:story_mage", "rival_ice_mage",        "cape",           "ice"),
    "Masked Time Mage":           ("arcaneguilds:story_mage", "masked_time_mage",      "hood,cape",      "time"),

    # Phantom Lord
    "Phantom Raider":             ("arcaneguilds:story_mage", "phantom_raider",        "shoulder",       ""),
    "Shade Soldier":              ("arcaneguilds:story_mage", "shade_soldier",         "hood",           "shades"),
    "Water Element Mage":         ("arcaneguilds:story_mage", "water_element_mage",    "cape,staff",     "water"),
    "Fire Element Mage":          ("arcaneguilds:story_mage", "fire_element_mage",     "cape",           "fire"),
    "Wind Element Mage":          ("arcaneguilds:story_mage", "wind_element_mage",     "cape",           "wind"),
    "Earth Element Mage":         ("arcaneguilds:story_mage", "earth_element_mage",    "shoulder,hammer","earth"),
    "Iron Dragon Mage":           ("arcaneguilds:story_mage", "iron_dragon_mage",      "shoulder",       "iron_dragon"),
    "Phantom Lord Master":        ("arcaneguilds:story_mage", "phantom_lord_master",   "hat,cape,staff", "water"),

    # Loke
    "Graveyard Specter":          ("arcaneguilds:story_mage", "graveyard_specter",     "hood,cape",      "shades"),
    "Lion Spirit":                ("arcaneguilds:story_mage", "lion_spirit",           "cape",           "spirit"),

    # Tower of Heaven
    "Tower Warden":               ("arcaneguilds:story_mage", "tower_warden",          "shoulder",       ""),
    "Tower Sentinel":             ("arcaneguilds:story_mage", "tower_warden",          "shoulder,sword", ""),
    "Tower Guard":                ("arcaneguilds:story_mage", "tower_warden",          "shoulder",       ""),
    "Blade Assassin":             ("arcaneguilds:story_mage", "blade_assassin",        "cape,sword",     "sword"),
    "The Tower's Holy Mage":      ("arcaneguilds:story_mage", "towers_holy_mage",      "cape,halo",      "holy"),
    "Tower Ruler":                ("arcaneguilds:story_mage", "towers_holy_mage",      "cape,halo",      "holy"),
    "Owl-Armored Mage":           ("arcaneguilds:story_mage", "tower_warden",          "wings,shoulder", "wind"),
    "Card-Thrower Mage":          ("arcaneguilds:story_mage", "ribbon_mage",           "hat,cape",       "cards"),
    "Rock-Body Mage":             ("arcaneguilds:story_mage", "earth_element_mage",    "shoulder",       "earth"),
    "Beach-Side Brute":           ("arcaneguilds:story_mage", "ogre_bruiser",          "shoulder",       "brawler"),

    # Battle of Fairy Tail
    "Green Rune Trickster":       ("arcaneguilds:story_mage", "green_rune_trickster",  "cape,sword",     "runes"),
    "Stone-Eye Tactician":        ("arcaneguilds:story_mage", "stone_eye_tactician",   "cape",           "holy"),
    "Soul Puppeteer":             ("arcaneguilds:story_mage", "soul_puppeteer",        "cape,staff",     "shades"),
    "Rune-Bound Guildmate":       ("arcaneguilds:story_mage", "rune_bound_mate",       "shoulder",       "runes"),
    "Lightning Heir":             ("arcaneguilds:story_mage", "lightning_heir",        "cape,shoulder",  "lightning"),

    # Oracion Seis
    "Dark Guild Brawler":         ("arcaneguilds:story_mage", "dark_guild_brawler",    "shoulder",       "brawler"),
    "Speed-Bending Outrider":     ("arcaneguilds:story_mage", "speed_outrider",        "cape",           "speed"),
    "Dream-Reflecting Sleeper":   ("arcaneguilds:story_mage", "dream_sleeper",         "cape,staff",     "wind"),
    "Earth-Softening Treasure Hunter": ("arcaneguilds:story_mage", "earth_treasure_hunter", "shoulder",  "earth"),
    "Silver Key Thief":           ("arcaneguilds:story_mage", "silver_key_thief",      "cape,staff",     "spirit"),
    "Poison-Tainted Slayer":      ("arcaneguilds:story_mage", "dark_guild_brawler",    "cape",           "poison"),
    "Nirvana's Master":           ("arcaneguilds:story_mage", "nirvana_master",        "cape,staff",     "dark_demon"),

    # Edolas
    "Royal Army Soldier":         ("arcaneguilds:story_mage", "royal_army_soldier",    "shoulder",       ""),
    "Crimson Huntress":               ("arcaneguilds:story_mage", "fairy_hunter",          "shoulder,cape,sword", "sword"),

    # Tenrou
    "The Guild's Strongest":      ("arcaneguilds:story_mage", "guilds_strongest",      "cape",           "crash"),
    "Purgatory Kin Sorceress":    ("arcaneguilds:story_mage", "purgatory_sorceress",   "cape,staff",     "time"),
    "Purgatory Kin Captain":      ("arcaneguilds:story_mage", "purgatory_captain",     "shoulder,cape",  "brawler"),
    "Black-Flame God Mage":       ("arcaneguilds:story_mage", "black_flame_god",       "cape,hood",      "black_flame"),
    "Grimoire's Master":          ("arcaneguilds:story_mage", "grimoires_master",      "cape,crown,staff","dark_demon"),

    # X791
    "Ogre Club Bruiser":          ("arcaneguilds:story_mage", "ogre_bruiser",          "shoulder,hammer","brawler"),
    "Ogre Debt Collector":        ("arcaneguilds:story_mage", "ogre_collector",        "",               ""),
    "Twilight Ogre's Boss":       ("arcaneguilds:story_mage", "twilight_ogre_boss",    "shoulder,axe",   "brawler"),

    # Grand Magic Games
    "Tiger Guild Champion":       ("arcaneguilds:story_mage", "tiger_champion",        "cape",           "fire"),
    "White Twin Dragon":          ("arcaneguilds:story_mage", "white_twin_dragon",     "cape",           "white_dragon"),
    "Shadow Twin Dragon":         ("arcaneguilds:story_mage", "shadow_twin_dragon",    "cape",           "shadow_dragon"),
    "Crimson-Haired Duelist":     ("arcaneguilds:story_mage", "crimson_duelist",       "cape",           "hair"),
    "Pandemonium Gatekeeper":     ("arcaneguilds:story_mage", "pandemonium_keeper",    "horns,cape",     "dark_demon"),
    "Pandemonium Monster":        ("arcaneguilds:story_mage", "pandemonium_monster",   "horns",          ""),
    "Raven Guild Cheater":        ("arcaneguilds:story_mage", "raven_cheater",         "hat,cape",       "shades"),
    "Traveller from a Dark Future": ("arcaneguilds:story_mage", "dark_future_traveller","cape",          "shadow_dragon"),

    # Sun Village
    "Treasure Hunter Sniper":     ("arcaneguilds:story_mage", "treasure_sniper",       "cape",           "sniper"),
    "Frozen Echo":                ("arcaneguilds:story_mage", "frozen_echo",           "hood",           "ice"),
    "Succubus Eye Warlord":       ("arcaneguilds:story_mage", "succubus_warlord",      "wings,cape",     "dark_demon"),
    "Demon of Regression":        ("arcaneguilds:story_mage", "demon_of_regression",   "horns,cape,wings","dark_demon"),
    "Tomb Raider Chief":          ("arcaneguilds:story_mage", "tomb_raider_chief",     "hat,cape",       "earth"),
    "Hammer-Wielding Treasure Hunter": ("arcaneguilds:story_mage", "hammer_hunter",    "shoulder,hammer","brawler"),

    # Tartaros
    "Cube Captain":               ("arcaneguilds:story_mage", "cube_captain",          "horns,shoulder,cape", "dark_demon"),
    "Cube Soldier":               ("arcaneguilds:story_mage", "cube_soldier",          "horns",          ""),
    "Face Warden":                ("arcaneguilds:story_mage", "face_warden",           "shoulder,halo",  "holy"),
    "Cube Scout":                 ("arcaneguilds:story_mage", "cube_scout",            "wings",          "shades"),
    "Venom Serpent Rider":        ("arcaneguilds:story_mage", "venom_serpent_rider",   "cape,hood",      "poison"),
    "Tower Kidnapper":            ("arcaneguilds:story_mage", "tower_warden",          "hood,shoulder",  ""),
    "Rock Siren":                 ("arcaneguilds:story_mage", "rock_siren",            "cape,staff",     "earth"),
    "Owl Automaton":              ("arcaneguilds:story_mage", "owl_automaton",         "wings,shoulder", "wind"),
}

unmapped = set()
updated = 0
for p in sorted(QDIR.glob("*.json")):
    d = json.loads(p.read_text(encoding="utf-8"))
    if d.get("kind") != "story":
        continue
    changed = False
    for q in d["quests"]:
        for t in q["tasks"]:
            if t.get("type") != "defeat":
                continue
            name = t.get("name", "")
            if name in MAP:
                target, look, extra, default_style = MAP[name]
                t["target"] = target
                t["look"] = look
                if extra:
                    t["extra"] = extra
                elif "extra" in t:
                    del t["extra"]
                if not t.get("style") and default_style:
                    t["style"] = default_style
                updated += 1
                changed = True
            else:
                unmapped.add((p.stem, q["id"], name))
    if changed:
        p.write_text(json.dumps(d, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

print(f"Updated {updated} story defeat steps.")
if unmapped:
    print("UNMAPPED:", sorted(unmapped))
