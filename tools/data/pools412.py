"""Generate the approved Step 4.12 pool moves after pools46.py and items49.py.

Run from the repository root. Wave B never lends to itself. The titles are kept here
so the generator still works after the approval document is removed.
"""

import copy
from spell_audit_fixes import apply_spell_fix
import json
import math
from pathlib import Path
import re
import unicodedata
import zlib

from balance313 import max_reach, move_kind as power_kind, score_move
from items49 import SCHOOL_TINTS

DATA = Path("common/src/main/resources/data/arcaneguilds")
MAGIC = DATA / "magic"
LANG = Path("common/src/main/resources/assets/arcaneguilds/lang/en_us.json")
LOOKS = Path("common/src/main/java/com/arcaneguilds/magic/kit/PoolLooks412.java")
NAMESPACE = "arcaneguilds:"
PREFIX = "pool_b_"

# Canon entries carry an asterisk. The last entry is the school’s Prestige move.
NAMES = {
    'animal_soul': 'Animal Soul: Quill Flick|Animal Soul: Webbed Sprint|Animal Soul: Spring Heel|Animal Soul: Shell Curl|Animal Soul: Feather Screen|Animal Soul: Burrow Feint|Animal Soul: Prowling Leap|Animal Soul: Migratory Flight',
    'arc_of_embodiment': 'Arc of Embodiment: Marionette Blade|Arc of Embodiment: Paper Drake|Arc of Embodiment: Glass Hound|Arc of Embodiment: Brass Mantis|Arc of Embodiment: Phantom Keep|Arc of Embodiment: Bronze Chariot|Arc of Embodiment: Serpent Ring|Arc of Embodiment: Colossus of Glass',
    'arc_of_time': 'Arc of Time: Deferred Strike|Arc of Time: Borrowed Second|Arc of Time: Sandglass Snare|Arc of Time: Stolen Tempo|Arc of Time: Unspent Hour|Arc of Time: Aftershock Loop|Arc of Time: Stalled Horizon|Arc of Time: Clockfall',
    'beast': 'Beast Arm: Tusk Parry|Beast Arm: Hammer Horn|Beast Arm: Barbed Claw|Beast Arm: Battering Ram|Beast Arm: Scale Mantle|Beast Arm: Pincer Throw|Beast Arm: Twin Antlers|Beast Arm: Behemoth Slam',
    'card_magic': '*Call Cards|Card Magic: Face-Down Seal|Card Magic: Cutting Shuffle|Card Magic: Glass Suit|Card Magic: Fourfold Deal|Card Magic: Falling Court|Card Magic: Crown Draw|Card Magic: Final Hand',
    'celestial_spirit': '*Aqua Metria|*Spica Hole|*Lion Maiden|Celestial Magic: Silver Parry|Celestial Magic: Guiding Thread|Celestial Magic: Astral Lifeline|Celestial Magic: Lantern Constellation|Celestial Magic: Gate of Falling Starlight',
    'crash': 'Crash: Chip Shot|Crash: Buckle|Crash: Fault Line|Crash: Wedge Blow|Crash: Shard Screen|Crash: Split Horizon|Crash: Rebound Fracture|Crash: Thousand Splinters',
    'demon': '*Evil Orb|*Evil Shower|*Explosion Punch|Fiend Step|Nightwing Shear|Hellbrand Tether|Abyssal Counter|Black Crucible',
    'earth': 'Stone Rib|Gravel Bolt|Basalt Half-Dome|Boulder Coil|Falling Slabs|Shale Screen|Bedrock Stamp|Basalt Enclosure',
    'edolas_staves': 'Staff Counterspin|Lacrima Crescent|Mirage Needle|Two-Layered Magic Circle: Prism Screen|Four-Layered Magic Circle: Split Wave|Six-Layered Magic Circle: Crown Array|Staffstorm|Eight-Layered Magic Circle: Lantern Vault',
    'fire': 'Wickline|Cinder Crest|Firebreak Guard|Blue Ember Rake|Violet Wake|Furnace Punch|Incandescent Halo|Crimson Firestorm',
    'fire_dragon_slayer': "*Fire Dragon's Brilliant Flame|Fire Dragon's Scorch Step|Fire Dragon's Backfist|Fire Dragon's Furnace Tail|Fire Dragon's Ember Jaws|Fire Dragon's Kiln Breath|Fire Dragon's Blazing Dive|Crimson Lotus: Caldera Burst",
    'fire_god_slayer': "Fire God's Soot Spear|Fire God's Black Brand|Fire God's Cauterizing Ring|Fire God's Ash Cloak|Fire God's Coalstorm|Fire God's Obsidian Wake|Fire God's Pitchflame Cage|Fire God's Sunless Furnace",
    'gravity_sword': '"Feather" Kata|"Pivot" Kata|"Sink" Kata|"Spiral" Kata|"Orbit" Kata|"Cleave" Kata|"Fall" Kata|"Event Horizon" Kata',
    'guns_magic': 'Bank Shot|Concussive Round|Pincer Shot|Scatter Chamber|Flare Round|Crossfire Round|Counterburst Shot|Full Magazine Salvo',
    'heavenly_body': 'Heavenly Body: Star Needle|Heavenly Body: Umbra|Heavenly Body: Perihelion|Heavenly Body: Lagrange Ward|Heavenly Body: Celestial Meridian|Heavenly Body: Red Giant|Heavenly Body: Zodiac Arc|*Heavenly Body: Sema',
    'high_speed': 'High Speed: Switchback|High Speed: Lateral Cut|High Speed: Stride Break|High Speed: Slip Turn|High Speed: Figure Eight|High Speed: Heel Reversal|High Speed: Burst Tackle|High Speed: Vanishing Lap',
    'ice_devil_slayer': "Ice Devil's Zeroth Hook|Ice Devil's Frost Seal|Ice Devil's Rime Crescent|Ice Devil's Hollow Guard|Ice Devil's Dark Hail|Ice Devil's Zeroth Chain|Ice Devil's Black Glacier|Ice Devil's Zeroth Whiteout",
    'ice_make': '*Ice-Make: Floor|*Ice-Make: Arrows|*Ice-Make: Cocoon|*Ice-Make: Cold Slicer|*Ice-Make: Crescent Blades|*Ice-Make: Heavy Knights|*Ice-Make: Death Scythe|*Ice-Make: Gungnir',
    'iron_dragon_slayer': "*Iron Dragon's Foot Blade|Iron Dragon's Rivet Volley|Iron Dragon's Hammer Heel|Iron Dragon's Caltrop Ring|Iron Dragon's Ironclad Guard|Iron Dragon's Chain Vise|Iron Dragon's Foundry Rush|Iron Dragon's Anvil Drop",
    'lightning': 'Branching Current|Static Needle|Grounded Circuit|Conductor Line|Magnetic Arc|Forked Flash|Thunderhead Mantle|Lightning Magic: Sky Circuit',
    'lightning_dragon_slayer': "Lightning Dragon's Arc Step|Lightning Dragon's Spark Talon|Lightning Dragon's Circuit Break|Lightning Dragon's Coil Rush|Lightning Dragon's Thunderwing|Lightning Dragon's Flash Gauntlet|Lightning Dragon's Chain Fang|Lightning Dragon's Tempest Ascent",
    'lightning_god_slayer': "Lightning God's Black Prong|Lightning God's Grounding Coil|Lightning God's Obsidian Bolt|Lightning God's Midnight Capacitor|Lightning God's Black Sheet Lightning|Lightning God's Thunderwheel|Lightning God's Eclipse Circuit|Lightning God's Thunder Vault",
    'memory_make': 'Memory-Make: Remembered Parry|Memory-Make: Footsteps Recalled|Memory-Make: Echo of the First Blade|Memory-Make: Lessons in Lightning|Memory-Make: The Frozen Archive|Memory-Make: Repeated Barrage|Memory-Make: Mirror of Yesterday|Memory-Make: Vault of a Thousand Echoes',
    'poison_dragon_slayer': "Poison Dragon's Venom Barb|Poison Dragon's Noxious Coil|Poison Dragon's Numbing Scratch|Poison Dragon's Miasma Mantle|Poison Dragon's Corrosive Bite|Poison Dragon's Fang Scatter|Poison Dragon's Viper Wheel|Poison Dragon's Venom Eclipse",
    'script_magic': 'Dark Écriture: Thorn Script|Dark Écriture: Numbness|Jutsu Shiki: Closed Circle|Dark Écriture: Countermark|Dark Écriture: Panic|Dark Écriture: Severance|Jutsu Shiki: Binding Clause|Dark Écriture: Black Edict',
    'seith_magic': 'Chevron Formation|Totem Pinwheel|Spirit Crossbeam|Totem Pincer|Pivot Formation|Orbiting Ward|Star Formation|Grand Convergence Formation',
    'sensory_link': 'Maguilty Echo Needle|Maguilty Suture|Maguilty Tangle|Maguilty Crosslink|Maguilty Second Pulse|Maguilty Empathy Ward|Maguilty Convergence|Maguilty Heartline',
    'shadow_dragon_slayer': "Shadow Dragon's Sable Hook|Shadow Dragon's Veiled Strike|Shadow Dragon's Ink Snare|Shadow Dragon's Nightfold|Shadow Dragon's Dusk Talon|Shadow Dragon's Double Silhouette|Shadow Dragon's Blackout Mantle|Shadow Dragon's Starless Maw",
    'sky_dragon_slayer': "*Deus Eques|*Deus Corona|Sky Dragon's Crosswind Step|Sky Dragon's Spiral Talon|Sky Dragon's Updraft Kick|Sky Dragon's Shelter Current|Sky Dragon's Slipstream Relay|Sky Dragon's Healing Skyway",
    'sky_god_slayer': "Sky God's Black Draft|Sky God's Downburst Palm|Sky God's Sealed Vent|Sky God's Sable Updraft|Sky God's Ashen Wing|Sky God's Black Rainsquall|Sky God's Night Current|Sky God's Hollow Typhoon",
    'solid_script': '*Solid Script: Carriage|Solid Script: Step|Solid Script: Shutter|Solid Script: Prism|Solid Script: Anchor|Solid Script: Echo|Solid Script: Break|Solid Script: Bastion',
    'sword_magic': 'Requip: Buckler Check|Requip: Sabre Feint|Requip: Halberd Hook|Requip: Crossguard|Requip: Bladed Pinwheel|Requip: Greatsword Descent|Requip: Shield March|Requip: Falling Arsenal',
    'teleport': 'Direct Line: Pinpoint|Direct Line: Jump Cut|Direct Line: Backtrack|Direct Line: Far Side|Direct Line: Relay|Direct Line: Intercept|Direct Line: False Exit|Direct Line: Blink',
    'titan': 'Giant: Heel Tap|Giant: Shoulder Drop|Giant: Wide Palm|Giant: Knee Guard|Giant: Double Stomp|Giant: Overhead Clap|Giant: Hammer Sweep|Giant: Basin Slam',
    'water': 'Brackish Coil|Driftwater Lance|Foam Screen|Tidewall Break|Riptide Spiral|Undertow Lash|Water Mantle|Floodgate Spiral',
    'white_dragon_slayer': "White Dragon's Gleam Step|White Dragon's Radiant Claw|White Dragon's Sunlit Brand|White Dragon's Ivory Guard|White Dragon's Halo Scatter|White Dragon's Dazzling Wing|White Dragon's Stigma Burst|White Dragon's Daybreak Pillar",
    'wind': '*Wind Wall|Kitewind Blade|Gust Meridian|Squall Fold|Wind Funnel|Draft Parry|Crosswind Sweep|Rising Jetstream',
}

STORY_QUESTS = (
    "daybreak/the_dukes_guard", "eisenwald/the_lullaby_awakens", "galuna_island/the_ice_demon",
    "phantom_lord/phantom_lord_master", "loke/spirits_trial", "tower_of_heaven/the_towers_holy_mage",
    "battle_of_fairy_tail/lightning_heir",
)
OTHER_QUESTS = ("weeklies/weekly_outlaw_chief", "job_board/band_75_high_hunt", "job_board/band_88_storm_lacrima")
CHESTS = ("common_chest", "temple_chest", "deep_chest")

GUARDS = ("wall", "shield", "parry", "guard", "mantle", "cloak", "ward", "screen",
          "keep", "cocoon", "bastion", "lifeline", "suture", "shutter")
BINDS = ("cage", "pin", "seal", "tangle", "snare", "vise", "tether", "clause", "frost seal")
AREAS = ("rain", "storm", "swirl", "sweep", "shower", "circle", "volley", "salvo",
         "pillars", "spiral", "ring", "crucible", "nova", "burst", "formation", "field",
         "dome", "fold", "vault", "array", "convergence", "furnace", "whiteout", "wave",
         "slabs", "slam", "stomp", "eclipse", "wheel", "maw", "typhoon", "halo")
SHARED_TYPES = {
    "projectile", "burst", "lane", "strike", "rain", "delayed_burst", "bind", "hitscan", "dash", "aura",
}
OWN_TYPES = SHARED_TYPES | {"blink", "cone", "wall", "shield"}
# These change the cast's mode or require a specific downstream implementation.
EXCLUDED = {"form_only", "item", "dodge", "iced_shell", "required_form", "full", "persist",
            "form_ticks", "mini_form_ticks", "look", "ladder_rank", "ladder_prestige"}
LOCAL_ONLY = {"link_share", "tether", "swap_ally", "memory_ticks", "restore_ticks", "reflect",
              "mana_regen_bonus", "mana_discount", "ally_only", "heal_ally", "heal_hp", "ally_radius",
              "stigma_ticks", "heavy_gravity", "cooldown_until_end", "long_cooldown", "spell_cut",
              "other_cut", "melee_cut", "clash_roar", "rookie_cooldown_ticks", "rookie_damage_mult"}
# Named techniques whose defining action needs a particular donor or existing visual.
SIGNATURES = {
    "call_cards": ("card_magic_shield_card", None),
    "aqua_metria": ("water_cyclone", None),
    "spica_hole": ("fleuve_detoiles", None),
    "lion_maiden": ("earth_wave", None),
    "evil_orb": ("abyss_flare", None),
    "evil_shower": ("thunder_crack", None),
    "explosion_punch": ("giant_fist", None),
    "deus_eques": ("vernier", None),
    "deus_corona": ("iron_dragons_scales", None),
    "fire_dragons_brilliant_flame": ("fire_gods_kagutsuchi", None),
    "iron_dragons_foot_blade": ("iron_dragons_sword", None),
    "iron_dragons_anvil_drop": ("ice_devils_zeroth_destruction_bow", "giant_stomp"),
    "ice_make_floor": ("ice_make_ice_impact", None),
    "ice_make_arrows": ("ice_make_lance", None),
    "ice_make_cocoon": ("ice_make_shield", None),
    "ice_make_cold_slicer": ("ice_make_cold_excalibur", None),
    "ice_make_crescent_blades": ("ice_make_hammer", None),
    "ice_make_heavy_knights": ("ice_make_hammer", None),
    "ice_make_death_scythe": ("ice_make_battle_axe", None),
    "ice_make_gungnir": ("ice_make_lance", None),
    "solid_script_carriage": ("solid_script_drill", None),
    "heavenly_body_sema": ("earth_wave", "heavenly_body_sema"),
    "direct_line_blink": ("direct_line_recall", None),
    "sky_dragons_healing_skyway": ("armor", None),
    "wind_wall": ("iron_rock_wall", None),
}
# The signature capstone should match the school's action and target shape.
CAPSTONES = {
    "animal_soul": "animal_soul_bird_dive",
    "arc_of_embodiment": "arc_of_embodiment_golem_fist",
    "arc_of_time": "last_ages",
    "beast": "beast_arm_bear",
    "card_magic": "random_throwing",
    "celestial_spirit": "earth_wave",
    "crash": "crash_rupture",
    "demon": "eclipse_dive",
    "earth": "rock_mountain",
    "edolas_staves": "five_layered_sacred_song",
    "fire": "purple_net",
    "fire_dragon_slayer": "crimson_lotus_exploding_flame_blade",
    "fire_god_slayer": "fire_gods_kagutsuchi",
    "gravity_sword": "crush_kata",
    "guns_magic": "tornado_shot",
    "high_speed": "high_speed_gale_strike",
    "ice_devil_slayer": "ice_devils_zeroth_destruction_bow",
    "lightning": "storm_cell",
    "lightning_dragon_slayer": "lightning_dragons_storm_field",
    "lightning_god_slayer": "lightning_gods_judgment",
    "memory_make": "night_of_falling_stars",
    "poison_dragon_slayer": "poison_dragons_rot_burst",
    "script_magic": "dark_ecriture_suffering",
    "seith_magic": "victory_formation",
    "sensory_link": "maguilty_ward",
    "shadow_dragon_slayer": "shadow_dragons_eclipse",
    "sky_god_slayer": "sky_gods_storm_crown",
    "solid_script": "solid_script_guard",
    "sword_magic": "requip_sword_storm",
    "titan": "giant_stomp",
    "water": "water_cyclone",
    "white_dragon_slayer": "holy_ray",
    "wind": "emera_baram",
}
ANIMALS = ("cat", "penguin", "rabbit", "penguin", "bird", "rabbit", "cat", "bird")


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


def write(path, value):
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def update_translations(additions):
    """Only replace move keys in this wave, preserving unrelated translations and formatting."""
    text = LANG.read_text(encoding="utf-8")
    pending = dict(additions)

    def translate(match):
        key = match.group(2)
        if key not in pending:
            return match.group(0)
        return match.group(1) + json.dumps(pending.pop(key), ensure_ascii=False)

    text = re.sub(r'(?m)^( *"(move\.arcaneguilds\.[a-z0-9_]+)": *)"[^\n]*?"(?=,?$)', translate, text)
    if pending:
        rows = [f"  {json.dumps(key)}: {json.dumps(title, ensure_ascii=False)}" for key, title in pending.items()]
        text = text.rstrip().removesuffix("}").rstrip() + ",\n" + ",\n".join(rows) + "\n}\n"
    assert json.loads(text).items() >= additions.items()
    LANG.write_text(text, encoding="utf-8")


def slug(title):
    ascii_title = unicodedata.normalize("NFKD", title.casefold()).encode("ascii", "ignore").decode()
    return re.sub(r"[^a-z0-9]+", "_", ascii_title.replace("'", "")).strip("_")


def data_id(value):
    return value.removeprefix(NAMESPACE)


def type_of(move):
    return data_id(move["behavior"]["type"])


def is_defense(move):
    return move["role"] == "defensive" or type_of(move) in ("aura", "wall", "shield")


def move_kind(move):
    if is_defense(move):
        return "guard"
    if type_of(move) == "bind":
        return "bind"
    return "area" if move["role"] == "aoe" else "attack"


def name_kind(name):
    text = name.lower()
    for kind, words in (("guard", GUARDS), ("bind", BINDS), ("area", AREAS)):
        if any(word in text for word in words):
            return kind
    return "attack"


def school_pool(school, moves):
    taught = {move_id for item in school.get("arsenal", [])
              for move_id in (*item.get("moves", []), *item.get("full_moves", []),
                              item.get("form"), item.get("full_form")) if move_id}
    return [
        data_id(move_id) for move_id in school["pool_moves"]
        if not data_id(move_id).startswith((PREFIX, "pool_p8_")) and move_id not in taught
        and not ({"item", "form_only"} & moves[data_id(move_id)]["behavior"].keys())
    ]


def usable(move, own_school):
    behavior = move["behavior"]
    if EXCLUDED & behavior.keys() or not move.get("fx", {}).get("preset"):
        return False
    if own_school:
        return type_of(move) in OWN_TYPES
    return (type_of(move) in SHARED_TYPES and not (LOCAL_ONLY & behavior.keys())
            and move.get("range", 0) <= 24
            and "speed:120:3" not in behavior.get("self_effects", ""))


def choose_donor(title, index, school_id, schools, moves, pool, used):
    name = slug(title)
    if name in SIGNATURES:
        return SIGNATURES[name][0]
    if index == 7 and school_id in CAPSTONES:
        return CAPSTONES[school_id]
    kind = name_kind(title)
    tier = schools[school_id].get("lost_magic", False)
    seed = zlib.crc32(name.encode())
    groups = {}
    for donor in pool[tier]:
        move = moves[donor]
        own = data_id(move["school"]) == school_id
        if usable(move, own):
            groups.setdefault((own, move_kind(move)), []).append(donor)
    for desired in (kind, "attack"):
        for own in (True, False):
            choices = groups.get((own, desired), ())
            fresh = [donor for donor in choices if donor not in used]
            if fresh:
                return fresh[seed % len(fresh)]
    raise ValueError(f"No eligible donor for {title}")


def convert(move, target, index):
    result = copy.deepcopy(move)
    result.pop("signature", None)
    result["behavior"].pop("clash_roar", None)
    result["behavior"].pop("technique", None)
    for key in ("form", "requires_item", "inventory_focus"):
        result.pop(key, None)
        if key in target:
            result[key] = target[key]
    school_id = data_id(target["school"])
    if school_id == "animal_soul":
        result["form"] = NAMESPACE + "animal_soul_" + ANIMALS[index]
    result["school"] = target["school"]
    result["element"] = target["element"]
    result["damage_type"] = target.get("damage_type", "magic")
    target_fx = target.get("fx", {})
    result["fx"] = {
        "seal": target_fx.get("seal", school_id),
        "tint": target_fx.get("tint") or SCHOOL_TINTS.get(school_id, "#E0E8FF"),
    }
    if index == 7 and result.get("damage", 0) > 0:
        # A harder hit on the capstone can cost more recovery time within the same band.
        result["damage"] = round(result["damage"] * 1.25, 1)
    return result


def tune(move, school, bands):
    prefix = "lost_" if school.get("lost_magic", False) else ""
    band = bands[prefix + "pool." + power_kind(move)]
    move["range"] = min(move.get("range", 0), max_reach(move))
    target = band * (1.10 if move["behavior"].get("ladder_prestige") else 0.98)
    move["cooldown_ticks"] = 20
    cooldown = 20 * score_move(move, school, {}) / target
    if cooldown < 10:
        move["cost"] = max(1, math.floor(move["cost"] * cooldown / 10))
        cooldown = 20 * score_move(move, school, {}) / target
    move["cooldown_ticks"] = max(10, round(cooldown))
    if abs(score_move(move, school, {}) / band - 1) > 0.15:
        raise ValueError(f"PowerScore outside pool band: {move['title']}")


def save_looks(aliases):
    entries = ",\n".join(f'            Map.entry("{move}", "{alias}")' for move, alias in sorted(aliases.items()))
    LOOKS.write_text(
        "package com.arcaneguilds.magic.kit;\n\n"
        "import java.util.Map;\n\n"
        "/** Wave B preset IDs and their donor looks. Generated by tools/data/pools412.py. */\n"
        "public final class PoolLooks412 {\n"
        "    private PoolLooks412() {}\n\n"
        "    public static final Map<String, String> BASE = Map.ofEntries(\n"
        f"{entries});\n"
        "}\n",
        encoding="utf-8",
    )


def save_chests(chests):
    folder = DATA / "loot_table/pool_scrolls"
    folder.mkdir(exist_ok=True)
    for group, ids in chests.items():
        entries = [
            {
                "type": "minecraft:item",
                "name": NAMESPACE + "spell_scroll",
                "functions": [{"function": "minecraft:set_custom_data", "tag": {"move": move_id}}],
            }
            for move_id in sorted(ids)
        ]
        write(folder / f"{group}.json", {
            "type": "minecraft:chest",
            "pools": [{"rolls": 1, "entries": entries}],
        })


def main():
    moves = {path.stem: read(path) for path in sorted((MAGIC / "moves").glob("*.json"))}
    schools = {path.stem: read(path) for path in sorted((MAGIC / "schools").glob("*.json"))}
    if set(NAMES) != schools.keys():
        raise ValueError("The approval list must cover every school")
    bands = {key: value["mid"] for key, value in read(MAGIC / "balance.json")["bands"].items()}
    school_pools = {school_id: school_pool(school, moves) for school_id, school in schools.items()}
    if any(len(move_ids) < 9 for move_ids in school_pools.values()):
        raise ValueError("Generate Wave A before generating Wave B")
    pool = {
        lost: sorted(move_id for school_id, school in schools.items() if school.get("lost_magic", False) == lost
                     for move_id in school_pools[school_id])
        for lost in (False, True)
    }
    old_titles = {slug(move["title"]) for move_id, move in moves.items() if not move_id.startswith(PREFIX)}
    titles = set()
    aliases = {}
    additions = {}
    chests = {group: [] for group in CHESTS}
    for order, (school_id, line) in enumerate(NAMES.items()):
        school = schools[school_id]
        entries = line.split("|")
        if len(entries) != 8:
            raise ValueError(f"{school_id} must have eight approved names")
        target = moves[data_id(school["starter_moves"][0])]
        original_pool = [move_id for move_id in school_pools[school_id]
                         if not moves[move_id]["behavior"].get("ladder_prestige")]
        # Rank C is full after Wave A. Fill the remaining B slots, give two new moves
        # to S and use A for the rest. No Wave A move changes its rank or prestige.
        rank_b = 11 - len(original_pool)
        if not 0 <= rank_b <= 2:
            raise ValueError(f"Unexpected Wave A rank layout for {school_id}: {rank_b}")
        ranks = ["B"] * rank_b + ["A"] * (5 - rank_b) + ["S", "S"]
        used = set()
        ids = []
        for index, entry in enumerate(entries):
            title = entry.removeprefix("*")
            name = slug(title)
            if name in old_titles or name in titles:
                raise ValueError(f"Title collision: {title}")
            titles.add(name)
            move_id = PREFIX + name
            full_id = NAMESPACE + move_id
            ids.append(full_id)
            donor = choose_donor(title, index, school_id, schools, moves, pool, used)
            used.add(donor)
            base = moves[donor]
            result = convert(base, target, index)
            result["title"] = title
            result["source"] = {"canon": entry.startswith("*")}
            params = result["behavior"]
            params["step412"] = True
            if index == 7:
                params["ladder_prestige"] = {"heavenly_body": 5, "ice_make": 4}.get(school_id, order % 5 + 1)
            else:
                params["ladder_rank"] = ranks[index]
            kind = (order + index) % 3
            if name == "heavenly_body_sema":
                params["scroll_quest"] = "tower_of_heaven/the_towers_holy_mage"
            elif name == "heavenly_body_zodiac_arc":
                params["scroll_quest"] = "job_board/band_88_storm_lacrima"
            elif kind == 0:
                params["scroll_quest"] = STORY_QUESTS[(order + index // 3) % len(STORY_QUESTS)]
            elif kind == 1:
                params["scroll_quest"] = OTHER_QUESTS[(order + index // 3) % len(OTHER_QUESTS)]
            else:
                group = CHESTS[index // 3]
                params["scroll_chest"] = group
                chests[group].append(full_id)
            alias = SIGNATURES.get(name, (None, None))[1]
            aliases[full_id] = NAMESPACE + alias if alias else base["fx"]["preset"]
            result["fx"]["preset"] = full_id
            if name == "aqua_metria":
                result["requires_item"] = NAMESPACE + "celestial_key_aquarius"
            if name == "direct_line_blink":
                # The bounded mark-and-return branch already used by the Waystone.
                params.update(kind="waystone", combat_lock_ticks=100)
                result["range"] = 24
            if name == "ice_make_floor":
                # Only the hit area and chill are copied. No ice blocks are placed.
                params["slow_ticks"] = max(params.get("slow_ticks", 0), 25)
            tune(result, school, bands)
            apply_spell_fix(move_id, result, school, bands)
            write(MAGIC / "moves" / f"{move_id}.json", result)
            additions[f"move.arcaneguilds.{move_id}"] = title
        school["pool_moves"] = [old for old in school["pool_moves"] if not data_id(old).startswith(PREFIX)] + ids
        write(MAGIC / "schools" / f"{school_id}.json", school)

    save_looks(aliases)
    save_chests(chests)
    # Part 8 preserves these ids and replaces approved original titles in its final pass.
    from pools_p8 import RENAMES
    for key, (title, _) in RENAMES.items():
        additions["move.arcaneguilds." + key] = title
    update_translations(additions)
    print(f"Generated {len(aliases)} Wave B moves across {len(schools)} schools")
    import pools_p8
    pools_p8.main()


if __name__ == "__main__":
    main()
