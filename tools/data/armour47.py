"""Step 4.7 fix round (Evan, Dec 19): fill the story armour gaps and add found / quest armour.

Story sets sit on the plan's arc ratings (docs/magic/phase-4-plan.md story table) and are sold in town.
World sets are found in chests, dropped by mobs and bosses, or given by quests; their Defense follows the
story curve at the same rating times a rarity factor, so a Legendary find beats the town set of its band.
Run from the repo root: python3 tools/data/armour47.py   (idempotent)
"""
import json

PATH = "common/src/main/resources/data/arcaneguilds/magic/armour.json"
LANG = "common/src/main/resources/assets/arcaneguilds/lang/en_us.json"

# id slug, display name, rating, price (story arc in the comment)
STORY = [
    ("allied_forces_gear", "Allied Forces Gear", 125, 80),          # Oracion Seis (the light alliance)
    ("grimoire_heart_robes", "Grimoire Heart Robes", 279, 124),     # Tenrou Island
    ("twilight_ogre_leathers", "Twilight Ogre Leathers", 354, 140), # X791
    ("sabertooth_uniform", "Sabertooth Uniform", 394, 150),          # Grand Magic Games
    ("sun_village_giant_furs", "Sun Village Giant Furs", 473, 166),  # Sun Village
]

WORLD = [
    # band 1-99
    ("hargeon_port_leathers", "Hargeon Port Leathers", "common", 10),
    ("onibus_travellers_coat", "Onibus Traveller's Coat", "common", 30),
    ("clover_town_mage_garb", "Clover Town Mage Garb", "uncommon", 40),
    ("lamia_scale_coat", "Lamia Scale Coat", "uncommon", 60),
    ("blue_pegasus_suit", "Blue Pegasus Suit", "rare", 80),
    ("rune_knight_captains_plate", "Rune Knight Captain's Plate", "epic", 95),
    # band 100-199
    ("fiore_wanderers_cloak", "Fiore Wanderer's Cloak", "common", 110),
    ("mermaid_heel_kimono", "Mermaid Heel Kimono", "uncommon", 120),
    ("quatro_cerberus_vest", "Quatro Cerberus Vest", "rare", 150),
    ("lacrima_crystal_plate", "Lacrima Crystal Plate", "epic", 180),
    # band 200-299
    ("crocus_watch_leathers", "Crocus Watch Leathers", "common", 210),
    ("crocus_royal_guard_armour", "Crocus Royal Guard Armour", "uncommon", 240),
    ("raven_tail_cloak", "Raven Tail Cloak", "rare", 260),
    ("ethernano_woven_robe", "Ethernano-Woven Robe", "epic", 290),
    # band 300-399
    ("bosco_mercenary_gear", "Bosco Mercenary Gear", "common", 310),
    ("crime_sorciere_mantle", "Crime Sorcière Mantle", "rare", 330),
    ("dragon_bone_mail", "Dragon Bone Mail", "epic", 360),
    ("magic_council_ethernano_plate", "Magic Council Ethernano Plate", "legendary", 390),
    # band 400-499
    ("caracole_isle_divers_suit", "Caracole Isle Diver's Suit", "common", 410),
    ("pergrande_knight_plate", "Pergrande Knight Plate", "uncommon", 430),
    ("seven_kin_battle_garb", "Seven Kin Battle Garb", "rare", 460),
    ("etherious_hide_armour", "Etherious Hide Armour", "epic", 480),
    # band 500-600
    ("worth_woodsea_ranger_garb", "Worth Woodsea Ranger Garb", "uncommon", 510),
    ("dragon_scale_mail", "Dragon Scale Mail", "rare", 540),
    ("face_lacrima_plate", "Face Lacrima Plate", "epic", 570),
    ("black_dragon_scale_mail", "Black Dragon Scale Mail", "legendary", 600),
]

# Rarity variants reuse existing canon-themed labels and keep their own save IDs.
VARIANTS = [
    ("blue_pegasus_suit", "Blue Pegasus Suit", "legendary", 99),
    ("mermaid_heel_kimono", "Mermaid Heel Kimono", "legendary", 190),
    ("raven_tail_cloak", "Raven Tail Cloak", "legendary", 295),
    ("crime_sorciere_mantle", "Crime Sorcière Mantle", "uncommon", 341),
    ("seven_kin_battle_garb", "Seven Kin Battle Garb", "legendary", 495),
    ("fiore_wanderers_cloak", "Fiore Wanderer's Cloak", "common", 505),
]
WORLD += [(f"{slug}_{rarity}_{rating}", name, rarity, rating) for slug, name, rarity, rating in VARIANTS]
WORLD.sort(key=lambda entry: entry[3])

RARITY = {"common": 0.85, "uncommon": 0.95, "rare": 1.05, "epic": 1.15, "legendary": 1.25}

def curve(points, rating, key):
    pts = sorted((p["rating"], p[key]) for p in points)
    if rating <= pts[0][0]:
        return pts[0][1]
    for (r0, v0), (r1, v1) in zip(pts, pts[1:]):
        if rating <= r1:
            return v0 + (v1 - v0) * (rating - r0) / (r1 - r0)
    return pts[-1][1]

with open(PATH, encoding="utf-8") as f:
    data = json.load(f)
town = data["town_sets"]
anchors = [t for t in town if t["id"].split(":")[1] not in {s[0] for s in STORY}]
lang_add = {}
for slug, name, rating, price in STORY:
    if not any(t["id"] == f"arcaneguilds:{slug}" for t in town):
        town.append({"id": f"arcaneguilds:{slug}", "rating": rating,
                     "defense": round(curve(anchors, rating, "defense")),
                     "toughness": round(curve(anchors, rating, "toughness")), "price": price})
    lang_add[f"armour.arcaneguilds.{slug}"] = name
town.sort(key=lambda t: t["rating"])
story = town
world = []
for slug, name, rarity, rating in WORLD:
    k = RARITY[rarity]
    world.append({"id": f"arcaneguilds:{slug}", "rarity": rarity, "rating": rating,
                  "defense": min(160, round(curve(story, rating, "defense") * k)),
                  "toughness": min(20, round(curve(story, rating, "toughness") * k))})
    lang_add[f"armour.arcaneguilds.{slug}"] = name
data["world_sets"] = world
with open(PATH, "w", encoding="utf-8", newline="\n") as f:
    json.dump(data, f, indent=2, ensure_ascii=False)
    f.write("\n")

with open(LANG, encoding="utf-8") as f:
    text = f.read()
existing = json.loads(text)
add = [f"  {json.dumps(k)}: {json.dumps(v)}" for k, v in lang_add.items() if k not in existing]
if add:
    text = text.rstrip().rstrip("}").rstrip() + ",\n" + ",\n".join(add) + "\n}\n"
    with open(LANG, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)
