#!/usr/bin/env python3
"""Generate the approved Step 4.9 Arsenal sets. Run from any directory.

The names are kept here so the generated content stays reproducible after the
review file is removed. Existing items, moves, balance bands and VFX are inputs.
"""
from __future__ import annotations
from spell_audit_fixes import apply_spell_fix

import copy
import json
import math
import re
import unicodedata
from pathlib import Path

from balance313 import max_reach, move_kind, score_move

ROOT = Path(__file__).resolve().parents[2]
MAGIC = ROOT / "common/src/main/resources/data/arcaneguilds/magic"
LANG = ROOT / "common/src/main/resources/assets/arcaneguilds/lang/en_us.json"
LOOKS_JAVA = ROOT / "common/src/main/java/com/arcaneguilds/magic/kit/ItemLooks49.java"
MOD = "arcaneguilds:"
RARITIES = {"common": 1, "uncommon": 2, "rare": 2, "epic": 3, "legendary": 4}
ITEMS = {
    'water': (
        ('Rainwater Vial', 'Droplet Dart'),
        ('Reed-Wrapped Flask', 'Reed Current; Backwater Catch'),
        ('Tideglass Bracelet', 'Ebb Shears; Breakwater Ring'),
        ('Cloudburst Pendant', 'Cloudburst Needles; Runoff Spiral; Flood Veil'),
        ('Rain Charm Doll', "Doll's Downpour; Rainwoven Wings; Undercurrent Lash; Shelter from the Rain"),
    ),
    'fire': (
        ('Cinder Flint', 'Flint Spark'),
        ('Wick Lantern', 'Wicklash; Lantern Flare'),
        ('Violet Flame Burner', 'Violet Emberfall; Burner Screen'),
        ('Ember Gauntlet', 'Ember Knuckle; Cinder Fan; Bellows Punch'),
        ('Seven-Coloured Brazier', "Prismflare; Iridescent Firewheel; Violet Furnace; Brazier's Last Coal"),
    ),
    'wind': (
        ('Silk Streamer', 'Streamer Flick'),
        ('Reed Whistle', 'Whistling Dart; Slipstream Step'),
        ('Squall Chime', 'Chime Cut; Crosswind Chime'),
        ('Gale Fan', 'Fan Shear; Folding Gale; Windbreak Sweep'),
        ('Cyclone Scythe', 'Cyclone Reap; Scythe Draft; Eye of the Scythe; Rising Harvest'),
    ),
    'lightning': (
        ('Copper Lightning Rod', 'Copper Spark'),
        ('Coil Bracelet', 'Coil Arc; Coil Snap'),
        ('Thunder Tuning Fork', 'Thunder Resonance; Forked Strike'),
        ('Storm Lacrima Headset', 'Static Feedback; Storm Channel; Pulse Grounding'),
        ('Thunder Palace Relay', 'Relay Bolt; Relay Convergence; Relay Discharge; Live Circuit'),
    ),
    'earth': (
        ('Granite Worry Stone', 'Granite Flick'),
        ('Quarry Mallet', "Mason's Tap; Quarry Shock"),
        ('Slate Ward Tablet', 'Slate Shards; Tablet Bulwark'),
        ('Basalt Prayer Beads', 'Basalt Litany; Bead Circle; Stonefall Verse'),
        ('Iron Rock Prayer Beads', 'Iron Bead Barrage; Pillar Litany; Earthen Sanctuary; Last Bead'),
    ),
    'solid_script': (
        ('Chalk Stub', 'Solid Script: Scratch'),
        ('Leather-Bound Primer', 'Solid Script: Fold; Solid Script: Splinter'),
        ('Rune Typeset', 'Solid Script: Stamp; Solid Script: Visor'),
        ('Silver Nib Quill', 'Solid Script: Stitch; Solid Script: Edge; Solid Script: Seal'),
        ('Gale-Force Reading Glasses', 'Solid Script: Read Ahead; Solid Script: Cross Out; Solid Script: Full Stop; Solid Script: Double Line'),
    ),
    'script_magic': (
        ('Rune Stylus', 'Dark Écriture: Score'),
        ('Inkstone Ring', 'Dark Écriture: Smudge; Dark Écriture: Blot'),
        ('Rulebook Clasp', 'Jutsu Shiki: Boundary Seal; Jutsu Shiki: Closed Clause'),
        ('Rune Rapier', 'Dark Écriture: Etched Lunge; Dark Écriture: Binding Point; Dark Écriture: Steel Margin'),
        ('Black Letter Grimoire', 'Dark Écriture: Redaction; Jutsu Shiki: Final Clause; Dark Écriture: Erasure; Dark Écriture: Dark Margin'),
    ),
    'seith_magic': (
        ('Threaded Wood Totem', 'Totem Tap'),
        ('Carved Soul Spools', 'Spool Lash; Twin Spool Guard'),
        ('Masked Orbit Totems', 'Orbit Crossfire; Mask Phalanx'),
        ('Soul Totem Ring', 'Ring Formation; Orbit Reversal; Totem Interpose'),
        ('Soul Dolls', 'Pinwheel Formation; Doll Encirclement; Marionette Screen; Fivefold Volley'),
    ),
    'edolas_staves': (
        ('Lacrima Reed Staff', 'Reed Pulse'),
        ('Lacrima Fork Staff', 'Fork Pulse; Twin Resonance'),
        ('Illusion Lacrima Staff', 'Mirage Pulse; False Horizon'),
        ('Layered Circle Staves', 'Spiral Array; Circle Intercept; Resonant Chord'),
        ('Five Magic Staves', 'Fivefold Convergence; Lacrima Choir; Linked Circles; Array Overload'),
    ),
    'gravity_sword': (
        ('Weighted Practice Blade', 'Weighted Draw'),
        ('Stone-Weighted Scabbard', 'Falling Edge; Scabbard Check'),
        ('Lodestone Sword', 'Lodestone Sweep; Anchored Point'),
        ('Sealed Gravity Blade', 'Sealed Draw; Downforce Guard; Drawn Weight'),
        ('Archenemy', 'Archenemy: Falling Crescent; Archenemy: Held Horizon; Archenemy: Deep Draw; Archenemy: Severed Gravity'),
    ),
    'heavenly_body': (
        ('Star-Chart Wand', 'First Star'),
        ('Meridian Staff', 'Meridian Ray; Zenith Sweep'),
        ('Cometglass Staff', 'Comet Trail; Aphelion Flash'),
        ('Orrery Staff', 'Orrery Orbit; Conjunction Beam; Zenith Guard'),
        ('Seven-Star Staff', 'Seven-Star Meridian; Dark Starfall; Constellation Gate; Perihelion Lance'),
    ),
    'high_speed': (
        ("Runner's Ankle Wrap", 'Quick Heel'),
        ('Stride Buckle', 'Cutback; Stride Check'),
        ('Slipstream Baton', 'Relay Feint; Baton Pass'),
        ('Sprint Spikes', 'Spike Launch; Corner Cut; Flying Start'),
        ('Velocity Chronograph', 'Split Second; Pursuit Lap; Lead Change; Photo Finish'),
    ),
    'teleport': (
        ('Route Marker', 'Marker Step'),
        ('Crossroads Token', 'Crossing Cut; Short Detour'),
        ('Recall Compass', 'Compass Reversal; Bearing Rescue'),
        ('Folded Map', 'Map Fold; Blank Margin; Redrawn Route'),
        ('Waystone', 'Waystone Recall; Waystone Relay; Waystone Intercept; Waystone Flank'),
    ),
    'titan': (
        ('Iron Hand Wrap', 'Oversized Hook'),
        ("Giant's Wristband", 'Wristband Punch; Broad Guard'),
        ('Titan Belt', 'Titan Knuckle; Heel Quake'),
        ("Giant's Vambrace", 'Colossus Uppercut; Vambrace Hammer; Braced Step'),
        ('Colossus Gauntlets', "Titan's Falling Palm; Colossus Hold; Full-Weight Stomp; Titan's Double Fist"),
    ),
    'sensory_link': (
        ('Binding Thread', 'Thread Prick'),
        ('Twin Signal Rings', 'Second Pulse; Linked Reprieve'),
        ('Resonance Ribbon', 'Rebound Thread; Resonance Rain'),
        ('Sensory Link Spindle', 'Gilded Spindle; Shared Echo; Spun Ward'),
        ('Maguilty Loom', 'Maguilty Weave; Gilded Chorus; Severed Signal; Resonant Blades'),
    ),
    'arc_of_embodiment': (
        ('Sketchbook', 'Sketched Fist'),
        ('Ivory Figure', 'Figure Charge; Ivory Guard'),
        ('Figurine Mould', 'Moulded Talons; Cast Iron Ring'),
        ('Embodiment Seal', 'Seal-Bound Beast; Engraved Bastion; Golden Imprint'),
        ("Architect's Folio", "Imagined Citadel; Brass Sentinels; Architect's Grasp; Unwritten Colossus"),
    ),
    'arc_of_time': (
        ('Ticking Bead', 'Stolen Tick'),
        ('Hourglass Charm', 'Falling Sand; Borrowed Beat'),
        ('Reversing Pocket Watch', 'Backward Hand; Pendulum Snare'),
        ("Timekeeper's Dial", "Dial Reset; Timekeeper's Mark; Frozen Chime"),
        ('Perpetual Orrery', 'Lost Hour; Counterclockwise; Repeating Moment; Closing Epoch'),
    ),
    'crash': (
        ('Cracked Knuckle Ring', 'Hairline Fracture'),
        ('Impact Bracer', 'Impact Knuckle; Bracer Break'),
        ('Faultline Gauntlet', 'Faultline Punch; Fracture Echo'),
        ('Crash Lacrima Maul', 'Maul Crash; Casting Fracture; Magic Rebound'),
        ("Breaker's Fists", "Wardbreaker Crash; Breaker's Cross; Aftershock Fists; Complete Fracture"),
    ),
    'fire_dragon_slayer': (
        ('Soot Band', 'Soot Fang'),
        ('Kiln Tooth Pendant', 'Kiln Claw; Furnace Kicker'),
        ('Flare Bracer', 'Flare Fang; Scorchwheel'),
        ('Dragonfire Knuckle Guard', 'Dragonfire Cross; Flamewing Rush; Burning Backfist'),
        ('Fire Dragon Scale Charm', 'Ruby Scale Burst; Firewyrm Pounce; Scarlet Afterburn; Scarlet Furnace Slash'),
    ),
    'fire_god_slayer': (
        ('Charred Offering Stick', 'Charred Needle'),
        ('Sable Incense Bowl', 'Sable Spark; Incense Pyre'),
        ('Ash Shrine Bell', 'Toll of Ash; Sootfall Ring'),
        ('Black Flame Shrine Relic', 'Shrine Pyre; Onyx Fang; Black Incense Veil'),
        ('Obsidian Censer', 'Obsidian Pyre; Crown of Soot; Black Flame Offering; Dying Censer'),
    ),
    'ice_devil_slayer': (
        ('Hoarfrost Ring', 'Hoarfrost Cut'),
        ('Rime Carving Knife', 'Rime Incision; Frozen Edge Guard'),
        ('Devil-Runed Ice Tablet', 'Frozen Rune Lance; Tablet of Rime'),
        ('Glacial Exorcism Blade', "Exorcist's Slice; Pale Edge Sweep; Glacial Seal"),
        ('Devil Frost Lacrima', "Banishment Frost; Pale Devil's Fang; Absolute Rime; Frostbound Exorcism"),
    ),
    'iron_dragon_slayer': (
        ('Iron Fang Token', 'Token Spike'),
        ('Riveted Vambrace', 'Rivet Shot; Rivet Guard'),
        ('Steel Chain Cuff', 'Chain Lash; Tempered Needle Volley'),
        ('Ironjaw Gauntlet', 'Ironjaw Strike; Ironjaw Hammer; Barbed Iron Club'),
        ('Iron Dragon Scale Charm', 'Tempered Fangs; Steel Scale Rampart; Forged Harpoon; Steel Scale Blade'),
    ),
    'lightning_dragon_slayer': (
        ('Fulgurite Bead', 'Fulgurite Spark'),
        ('Copper Fang Band', 'Copper Fang; Current Bite'),
        ('Storm Dragon Conduit', 'Channelled Fang; Serpentine Bolt'),
        ('Lightning Dragon Horn', 'Hornstrike; Rolling Static; Dragon Channel'),
        ('Lightning Dragon Lacrima Focus', "Red Current Fang; Thundercoil Roar; Conductor's Pounce; Surgeclaw Reversal"),
    ),
    'lightning_god_slayer': (
        ('Black Copper Ring', 'Black Copper Spark'),
        ('Shrine Conductor', 'Shrine Arc; Grounded Oath'),
        ('Obsidian Insulator', 'Insulator Break; Black Static Barrage'),
        ('Black Lightning Shrine Relic', 'Obsidian Conduit; Temple Thunderbolt; Black Current Guard'),
        ('Thunder Shrine Cannon', 'Thunder Shrine Salvo; Black Circuit Break; Ionised Shrine; Obsidian Thunderhead'),
    ),
    'memory_make': (
        ('Reminder Slip', 'Memory-Make: Flash Note'),
        ('Mnemonic Mirror', 'Memory-Make: Mirror Recall; Memory-Make: Reflected Thought'),
        ('Palimpsest Tome', 'Memory-Make: Palimpsest Wave; Memory-Make: Rewritten Guard'),
        ('Recollection Locket', 'Memory-Make: Kept Spark; Memory-Make: Winter Memory; Memory-Make: Burning Refrain'),
        ("Archivist's Memory Lens", 'Memory-Make: Constellation Recall; Memory-Make: Layered Echo; Memory-Make: Unforgotten Flame; Memory-Make: Last Recollection'),
    ),
    'poison_dragon_slayer': (
        ('Venom Bead', 'Venom Prick'),
        ('Serpent Fang Sheath', 'Sheathed Fang; Coiled Venom'),
        ('Miasma Flask', 'Flask Spill; Fume Curtain'),
        ('Toxic Fang Gauntlet', 'Toxin Rake; Spitting Claw; Venom Coil'),
        ('Poison Dragon Lacrima Focus', 'Lacrima Venom Fang; Corrosive Coil; Serpent Cloudburst; Toxin Resonance'),
    ),
    'shadow_dragon_slayer': (
        ('Sootglass Ring', 'Sootglass Slash'),
        ('Umbral Tail Charm', 'Umbral Tail Sweep; Fade Step'),
        ('Blackwing Dagger', 'Blackwing Slice; Umbral Wing Rush'),
        ('Dusk Cloak Clasp', 'Clasp Ambush; Dusk Bind; Eclipse Step'),
        ('Shadow Dragon Lacrima Focus', 'Lacrima Eclipse Fang; Shadowcoil Rush; Midnight Wings; Lightless Roar'),
    ),
    'sky_dragon_slayer': (
        ('Sky Feather Pin', 'Feather Lift'),
        ('Reed Flute', 'Flute Wake; Restoring Note'),
        ('Tailwind Ribbon', 'Tailwind Pulse; Kiteguard'),
        ('Sky Dragon Wind Chimes', 'Chime Mending; Skywake Burst; Restoring Draft'),
        ('Sky Dragon Scale Charm', "Sky Scale Blessing; Azure Wing Sweep; Clearwind Breath; Dragon's Uplift"),
    ),
    'sky_god_slayer': (
        ('Black Feather Cord', 'Black Feather Dart'),
        ('Storm Shrine Chime', 'Shrine Updraft; Black Chime Heal'),
        ('Inkwind Sash', 'Inkwind Slash; Sash Renewal'),
        ('Black Wind Shrine Relic', 'Shrine Tempest; Black Gale Benediction; Shrine Dance'),
        ('Onyx Sky Censer', 'Onyx Skyburst; Black Wind Renewal; Midnight Updraft; Tempest Offering'),
    ),
    'white_dragon_slayer': (
        ('Chalkwhite Fang Pendant', 'Chalk Fang'),
        ('Sunlit Claw Ring', 'Sunlit Talon; Bright Rake'),
        ('Prism Fang Bracer', 'Prism Fang Ray; Shard Halo'),
        ('Stigma Gauntlet', 'Stigma Pounce; White Afterimage; Marked Talon'),
        ('White Dragon Lacrima Focus', 'Lacrima Stigma; White Dawn Fang; Full-Spectrum Roar; Radiant Nova'),
    ),
}

SCHOOL_TINTS = {
    "water": "#53C8F4", "script_magic": "#B667F0", "heavenly_body": "#FFD975",
    "teleport": "#C9B3FF", "lightning": "#B8F0FF", "wind": "#BAF6DD", "earth": "#B88456",
    "solid_script": "#FFB957", "edolas_staves": "#CF97FF", "titan": "#E0AF71",
    "gravity_sword": "#BB91F5", "seith_magic": "#AE86EA", "high_speed": "#A8ECFF",
}
GUARD_WORDS = ("guard", "wall", "ward", "screen", "veil", "shield", "bulwark", "shelter", "liturgy",
               "sanctuary", "reversal", "reprieve", "mending", "renewal", "heal", "hold", "braced", "blessing")
BIND_WORDS = ("bind", "trap", "cage", "snare", "anchored", "interpose", "closed clause", "boundary seal")
AREA_WORDS = ("sweep", "burst", "ring", "rain", "barrage", "wave", "circle", "volley", "spiral",
              "gale", "nova", "aftershock", "downpour", "flare", "shock", "salvo")
MOTION_WORDS = ("step", "rescue", "recall", "detour", "reversal", "route", "flank", "rush", "pounce", "lunge")
EXCLUDED_BEHAVIORS = {MOD + value for value in ("form", "finisher", "summon")}
UNSAFE_COPY_KEYS = {"iced_shell", "required_form", "legacy_transform", "persist", "clash_roar"}
ICONS = (
    (("ring", "bead", "lacrima", "focus", "tome", "grimoire", "flask", "vial", "lantern", "staff", "staves",
      "blade", "dagger", "sword", "chime", "charm", "gauntlet", "bracer", "wrap", "glass", "chrono",
      "pendant", "tablet", "token", "compass", "seal", "folio", "map", "doll", "totem"),
     ("amethyst_shard", "prismarine_crystals", "amethyst_shard", "amethyst_shard", "book", "enchanted_book",
      "glass_bottle", "glass_bottle", "lantern", "blaze_rod", "blaze_rod", "iron_sword", "iron_sword",
      "iron_sword", "bell", "echo_shard", "iron_ingot", "iron_ingot", "leather", "spyglass", "clock",
      "echo_shard", "paper", "gold_nugget", "compass", "paper", "book", "map", "totem_of_undying",
      "totem_of_undying")),
)


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


def write(path, obj):
    contents = json.dumps(obj, ensure_ascii=False, indent=2) + "\n"
    if not path.exists() or path.read_text(encoding="utf-8") != contents:
        path.write_text(contents, encoding="utf-8")


def slug(name):
    ascii_name = unicodedata.normalize("NFKD", name.casefold()).encode("ascii", "ignore").decode()
    return re.sub(r"[^a-z0-9]+", "_", ascii_name.replace("'", "")).strip("_")


def title_key(name):
    return slug(name).replace("_", "")


def item_icon(title):
    if title == "Archenemy":
        return "arcaneguilds:archenemy_sword"
    if title == "Waystone":
        return "minecraft:lodestone"
    for names, icons in ICONS:
        for word, icon in zip(names, icons, strict=True):
            if word in title.lower():
                return "minecraft:" + icon
    return "minecraft:quartz"


def usable(move):
    behavior = move["behavior"]
    return (behavior["type"] not in EXCLUDED_BEHAVIORS and not behavior.get("form_only")
            and not behavior.get("dodge") and not behavior.get("item")
            and not any(behavior.get(k) for k in UNSAFE_COPY_KEYS))


def preferred(title):
    word = title.casefold()
    if any(w in word for w in MOTION_WORDS):
        return "motion"
    if any(w in word for w in GUARD_WORDS):
        return "guard"
    if any(w in word for w in BIND_WORDS):
        return "bind"
    if any(w in word for w in AREA_WORDS):
        return "area"
    return "attack"


def category(move):
    kind = move["behavior"]["type"]
    if kind in {MOD + "blink", MOD + "dash"}:
        return "motion"
    if kind == MOD + "bind":
        return "bind"
    if move_kind(move) == "defense":
        return "guard"
    return "area" if move["role"] == "aoe" else "attack"


def select_donor(donors, name, used):
    if name == "Waystone Recall":
        return MOD + "direct_line_recall"
    desired = preferred(name)
    return min(donors, key=lambda mid: (
        category(donors[mid]) != desired, used.get(mid, 0),
        not (desired == "attack" and donors[mid].get("damage", 0) > 0), mid))


def tune(move, school, bands, rarity, all_moves):
    mid = bands[f"item_{rarity}.{move_kind(move)}"]["mid"]
    original_cost = max(1, move["cost"])
    original_cooldown = max(10, move["cooldown_ticks"])
    best = None
    for cost in range(1, 49):
        move["cost"] = cost
        move["cooldown_ticks"] = 20
        score = score_move(move, school, all_moves)
        cooldown = max(10, round(20 * score / mid))
        if cooldown > 200:
            continue
        move["cooldown_ticks"] = cooldown
        error = abs(score_move(move, school, all_moves) / mid - 1)
        if error <= 0.04:
            drift = abs(math.log(cost / original_cost)) + abs(math.log(cooldown / original_cooldown))
            option = (drift, error, cost, cooldown)
            best = option if best is None else min(best, option)
    if best is None:
        raise ValueError(f"No balanced cost and cooldown for {move['title']}")
    _, _, move["cost"], move["cooldown_ticks"] = best


def main():
    schools = {file.stem: read(file) for file in sorted((MAGIC / "schools").glob("*.json"))}
    all_moves = {MOD + file.stem: read(file) for file in sorted((MAGIC / "moves").glob("*.json"))}
    base = {mid: move for mid, move in all_moves.items() if not move.get("behavior", {}).get("step49")}
    bands = read(MAGIC / "balance.json")["bands"]
    titles = {title_key(m["title"]) for m in base.values()}
    translations = {}
    made = {}
    looks = {}
    school_edits = {}
    for school_id, items in ITEMS.items():
        school = schools[school_id]
        existing = [entry for entry in school.get("arsenal", []) if not entry["id"].startswith(MOD + "gear_" + school_id + "_")]
        if existing:
            raise ValueError(f"{school_id} already has an Arsenal before Step 4.9")
        face = base[school["starter_moves"][0]]
        donors = {mid: base[mid] for mid in school["pool_moves"] + school["starter_moves"]
                  if mid in base and usable(base[mid])}
        used = {}
        arsenal = []
        item_moves = []
        for rarity, (title, spell_names) in zip(RARITIES, items, strict=True):
            item_id = MOD + "gear_" + school_id + "_" + slug(title)
            names = spell_names.split("; ")
            if len(names) != RARITIES[rarity]:
                raise ValueError(f"Wrong number of spells for {title}")
            entry = {"id": item_id, "title": title, "rarity": rarity, "kind": "magic_item",
                     "source": "Bosses, loot caches and quest rewards", "icon": item_icon(title), "moves": []}
            for slot, name in enumerate(names, 1):
                mid = MOD + "item_" + school_id + "_" + slug(name)
                if mid in base or mid in made or title_key(name) in titles:
                    raise ValueError(f"Move collision: {mid} ({name})")
                titles.add(title_key(name))
                donor = select_donor(donors, name, used)
                used[donor] = used.get(donor, 0) + 1
                move = copy.deepcopy(base[donor])
                move.update(title=name, school=MOD + school_id, slot=slot, form=item_id,
                            requires_item=[item_id], element=face["element"],
                            damage_type=face.get("damage_type", "magic"), source={"canon": False})
                move.pop("signature", None)
                move.pop("inventory_focus", None)
                behavior = move["behavior"]
                for key in ("ladder_prestige", "rookie_cooldown_ticks", "rookie_damage_mult", "rookie_turn",
                            "rookie_self_slow_ticks", "clash_roar"):
                    behavior.pop(key, None)
                behavior.update(item=True, form_only=True, step49=True)
                if name == "Waystone Recall":
                    behavior["kind"] = "waystone"
                    move["range"] = 16
                move["range"] = min(move["range"], max_reach(move))
                fx = move["fx"]
                # Each item spell draws its own preset (= move id, the Step 2.15 rule) that borrows the donor's look.
                looks[mid] = fx.get("preset") or donor
                fx["preset"] = mid
                fx["seal"] = face["fx"].get("seal", school_id)
                fx["tint"] = face["fx"].get("tint") or SCHOOL_TINTS[school_id]
                fx.pop("rainbow", None)
                fx.pop("ring_tint", None)
                tune(move, school, bands, rarity, base)
                made[mid] = move
                entry["moves"].append(mid)
                translations["move." + mid.replace(":", ".")] = name
            arsenal.append(entry)
            item_moves.extend(entry["moves"])
        school["arsenal"] = arsenal
        school["arsenal_target"] = dict.fromkeys(RARITIES, 1)
        school["pool_moves"] = [mid for mid in school["pool_moves"] if mid not in made] + item_moves
        school_edits[school_id] = school
    if len(school_edits) != 30 or len(made) != 360:
        raise ValueError("Step 4.9 must add exactly 30 schools of 12 item spells")
    for mid, move in made.items():
        apply_spell_fix(mid.removeprefix(MOD), move, schools[move["school"].removeprefix(MOD)], bands)
        write(MAGIC / "moves" / (mid.removeprefix(MOD) + ".json"), move)
    for school_id, school in school_edits.items():
        write(MAGIC / "schools" / (school_id + ".json"), school)
    from slayers_p6 import ROAR_LOOK_ITEMS  # Part 6: item Roars are breath cones and draw the roar look
    for mid in ROAR_LOOK_ITEMS:
        if MOD + mid in looks:
            looks[MOD + mid] = MOD + "dragon_roar"
    rows = ",\n".join(f'            Map.entry("{mid}", "{look}")' for mid, look in sorted(looks.items()))
    LOOKS_JAVA.write_text(
        "package com.arcaneguilds.magic.kit;\n\nimport java.util.Map;\n\n"
        "/**\n * Step 4.9 item spells: each has its own preset id (= move id), drawn with the look it names here and\n"
        " * recoloured by the move's fx tint. Generated by tools/data/items49.py; do not edit by hand.\n */\n"
        "public final class ItemLooks49 {\n    private ItemLooks49() {}\n\n"
        "    public static final Map<String, String> BASE = Map.ofEntries(\n" + rows + ");\n}\n", encoding="utf-8")
    text = LANG.read_text(encoding="utf-8")
    lang = json.loads(text)
    extra = [f"  {json.dumps(k)}: {json.dumps(v, ensure_ascii=False)}" for k, v in translations.items() if k not in lang]
    if extra:
        LANG.write_text(text.rstrip()[:-1].rstrip() + ",\n" + ",\n".join(extra) + "\n}\n", encoding="utf-8")
    print(f"Generated {len(school_edits) * len(RARITIES)} Arsenal items and {len(made)} unique item spells.")


if __name__ == "__main__":
    main()
