"""Phase 3 step 3.12b: 76 per-school movement spells (2 per school x 38 schools) + Dark Ecriture: Darkness + Astral Body full forms (with 4 spells each).
Idempotent: python3 tools/data/playtest312b.py <repo root>"""
import json
import os
import sys

ROOT = sys.argv[1] if len(sys.argv) > 1 else "."
MOVES = os.path.join(ROOT, "common/src/main/resources/data/arcaneguilds/magic/moves")
SCHOOLS = os.path.join(ROOT, "common/src/main/resources/data/arcaneguilds/magic/schools")

# Seal & element & tint & character defaults per school
SCHOOL_STYLE = {
    "animal_soul":             ("animal_soul", "physical", "#F5B7B1", "Lisanna Strauss"),
    "arc_of_embodiment":       ("heavenly_body", "arcane", "#F5D782", "Rustyrose"),
    "arc_of_time":             ("teleport", "time", "#8ED2FF", "Ultear Milkovich"),
    "beast":                   ("beast", "physical", "#C88A4A", "Elfman Strauss"),
    "card_magic":              ("card_magic", "arcane", "#E74C3C", "Cana Alberona"),
    "celestial_spirit":        ("celestial_spirit", "light", "#F4D03F", "Lucy Heartfilia"),
    "crash":                   ("fire", "arcane", "#FF5E3A", "Gildarts Clive"),
    "demon":                   ("demon", "dark", "#8E44AD", "Mirajane Strauss"),
    "earth":                   ("earth", "earth", "#DF9650", "Jura Neekis"),
    "edolas_staves":           ("edolas_staves", "arcane", "#9B59B6", "Mystogan"),
    "fire":                    ("fire", "fire", "#FF6A1A", "Macao Conbolt"),
    "fire_dragon_slayer":      ("fire", "fire", "#FF6A1A", "Natsu Dragneel"),
    "fire_god_slayer":         ("fire", "fire", "#4D1B5A", "Zancrow"),
    "gravity_sword":           ("gravity_sword", "gravity", "#7D3C98", "Kagura Mikazuchi"),
    "guns_magic":              ("guns_magic", "physical", "#F5B041", "Alzack Connell"),
    "heavenly_body":           ("heavenly_body", "light", "#FFD452", "Jellal Fernandes"),
    "high_speed":              ("high_speed", "physical", "#2ECC71", "Racer"),
    "ice_devil_slayer":        ("ice_make", "ice", "#65DAFF", "Gray Fullbuster"),
    "ice_make":                ("ice_make", "ice", "#65DAFF", "Gray Fullbuster"),
    "iron_dragon_slayer":      ("earth", "iron", "#AEB6BF", "Gajeel Redfox"),
    "lightning":               ("lightning", "lightning", "#FFD43B", "Laxus Dreyar"),
    "lightning_dragon_slayer": ("lightning", "lightning", "#FFD43B", "Laxus Dreyar"),
    "lightning_god_slayer":    ("lightning", "lightning", "#5E3B8A", "Orga Nanagear"),
    "memory_make":             ("solid_script", "arcane", "#B37BFF", "Rufus Lore"),
    "poison_dragon_slayer":    ("wind", "poison", "#99C84E", "Cobra"),
    "script_magic":            ("script_magic", "dark", "#A85CFF", "Freed Justine"),
    "seith_magic":             ("seith_magic", "dark", "#1ABC9C", "Bickslow"),
    "sensory_link":            ("sensory_link", "light", "#FF78B4", "Meredy"),
    "shadow_dragon_slayer":    ("script_magic", "dark", "#5B3B8C", "Rogue Cheney"),
    "sky_dragon_slayer":       ("wind", "wind", "#9AE6FF", "Wendy Marvell"),
    "sky_god_slayer":          ("wind", "wind", "#3C2B54", "Chelia Blendy"),
    "solid_script":            ("solid_script", "arcane", "#5DADE2", "Levy McGarden"),
    "sword_magic":             ("sword_magic", "physical", "#E07A68", "Erza Scarlet"),
    "teleport":                ("teleport", "spatial", "#3498DB", "Mest Gryder"),
    "titan":                   ("titan", "physical", "#D35400", "Makarov Dreyar"),
    "water":                   ("water", "water", "#3FAAFF", "Juvia Lockser"),
    "white_dragon_slayer":     ("celestial_spirit", "light", "#FFF3B8", "Sting Eucliffe"),
    "wind":                    ("wind", "wind", "#79D995", "Erigor"),
}

# (school, lv1_id, lv1_title, lv1_preset, lv1_range, lv1_canon, c_id, c_title, c_beh, c_preset, c_range, c_back, c_lift, c_canon)
DODGES = [
    ("animal_soul", "stag_hop", "Stag Hop", "dodge_dash", 3.5, False, "peregrine_swoop", "Peregrine Swoop", "dash", "dodge_glide", 7.0, False, 0.25, False),
    ("beast", "beast_pounce", "Beast Pounce", "dodge_dash", 3.5, False, "feral_vault", "Feral Vault", "dash", "dodge_back", 6.0, True, 0.34, False),
    ("card_magic", "shuffle_step", "Shuffle Step", "dodge_dash", 3.5, False, "trump_card_slip", "Trump Card: Slip", "blink", "dodge_blink", 7.0, False, 0.0, False),
    ("celestial_spirit", "constellation_step", "Constellation Step", "dodge_dash", 3.5, False, "keyhole_gate", "Keyhole Gate", "blink", "dodge_blink", 7.0, False, 0.0, False),
    ("demon", "demon_skim", "Demon Skim", "dodge_dash", 3.5, False, "abyssal_wingburst", "Abyssal Wingburst", "dash", "dodge_glide", 6.5, True, 0.32, False),
    ("earth", "pebble_skim", "Pebble Skim", "dodge_dash", 3.5, False, "tectonic_vault", "Tectonic Vault", "dash", "dodge_back", 6.0, True, 0.34, False),
    ("edolas_staves", "staff_pivot", "Staff Pivot", "dodge_dash", 3.5, False, "air_form", "Air Form", "blink", "dodge_blink", 6.5, False, 0.0, True),
    ("fire", "flame_sidestep", "Flame Sidestep", "dodge_dash", 3.5, False, "flare_backdraft", "Flare Backdraft", "dash", "dodge_back", 6.0, True, 0.28, False),
    ("gravity_sword", "zero_g_sidestep", "Zero-G Sidestep", "dodge_dash", 3.5, False, "gravity_shift", "Gravity Shift", "dash", "dodge_glide", 6.0, False, 0.34, False),
    ("guns_magic", "tactical_roll", "Tactical Roll", "dodge_dash", 3.5, False, "blast_backstep", "Blast Backstep", "dash", "dodge_back", 6.0, True, 0.28, False),
    ("heavenly_body", "starlight_skim", "Starlight Skim", "dodge_dash", 4.0, False, "comet_veil", "Comet Veil", "dash", "dodge_dash", 6.5, False, 0.2, False),
    ("high_speed", "quickstep", "Quickstep", "dodge_dash", 4.0, False, "mirage_blitz", "Mirage Blitz", "dash", "dodge_dash", 7.5, False, 0.0, False),
    ("ice_make", "frost_slip", "Frost Slip", "dodge_slide", 3.5, False, "ice_make_floor_slide", "Ice-Make: Skate", "dash", "dodge_slide", 6.5, False, 0.0, True),
    ("lightning", "spark_sidestep", "Spark Sidestep", "dodge_dash", 4.0, False, "volt_blink", "Volt Blink", "blink", "dodge_blink", 7.0, False, 0.0, False),
    ("script_magic", "rune_veil_step", "Rune Veil Step", "dodge_dash", 3.5, False, "dark_ecriture_teleportation", "Dark Écriture: Teleportation", "blink", "dodge_blink", 7.0, False, 0.0, True),
    ("seith_magic", "puppet_sway", "Puppet Sway", "dodge_dash", 3.5, False, "doll_switch", "Doll Switch", "blink", "dodge_blink", 6.0, False, 0.0, False),
    ("sensory_link", "sense_thread_step", "Link Step", "dodge_dash", 3.5, False, "sensory_veil", "Sensory Veil", "dash", "dodge_glide", 6.0, False, 0.2, False),
    ("solid_script", "solid_script_slip", "Solid Script: Slip", "dodge_dash", 3.5, False, "solid_script_air", "Solid Script: Air", "dash", "dodge_glide", 6.0, False, 0.34, True),
    ("sword_magic", "parry_step", "Parry Step", "dodge_dash", 3.5, False, "speed_armor_evade", "Requip: Evade", "dash", "dodge_dash", 6.5, False, 0.2, False),
    ("teleport", "phase_step", "Phase Step", "dodge_blink", 4.0, False, "spatial_swap", "Spatial Swap", "blink", "dodge_blink", 8.0, False, 0.0, False),
    ("titan", "heavy_sidestep", "Heavy Sidestep", "dodge_dash", 3.0, False, "earthshaker_bound", "Earthshaker Bound", "dash", "dodge_back", 6.0, True, 0.34, False),
    ("water", "water_slip", "Water Slip", "dodge_slide", 3.5, False, "water_body", "Water Body", "dash", "dodge_slide", 6.5, False, 0.0, True),
    ("wind", "gale_step", "Gale Step", "dodge_glide", 3.5, False, "updraft_vault", "Updraft Vault", "dash", "dodge_glide", 6.0, False, 0.36, False),
    ("arc_of_embodiment", "phantasm_step", "Phantasm Step", "dodge_dash", 3.5, False, "phantom_wingburst", "Phantom Wingburst", "dash", "dodge_glide", 6.5, False, 0.28, False),
    ("arc_of_time", "second_skip", "Second Skip", "dodge_blink", 3.5, False, "temporal_slip", "Temporal Slip", "blink", "dodge_blink", 7.0, False, 0.0, False),
    ("crash", "fracture_step", "Fracture Step", "dodge_dash", 3.5, False, "repulse_vault", "Repulse Vault", "dash", "dodge_back", 6.0, True, 0.32, False),
    ("fire_dragon_slayer", "cinder_dash", "Cinder Dash", "dodge_dash", 4.0, False, "flame_jet_propulse", "Fire Dragon's Flame Jet", "dash", "dodge_back", 7.0, True, 0.3, False),
    ("fire_god_slayer", "black_ash_step", "Black Ash Step", "dodge_dash", 4.0, False, "soot_tempest_vault", "Black Flame Leap", "dash", "dodge_back", 7.0, True, 0.3, False),
    ("ice_devil_slayer", "rime_step", "Rime Step", "dodge_slide", 4.0, False, "zerochill_skate", "Ice Devil's Glide", "dash", "dodge_slide", 7.0, False, 0.0, False),
    ("iron_dragon_slayer", "iron_shunt", "Iron Shunt", "dodge_dash", 3.5, False, "iron_footblade_vault", "Iron Dragon's Spring", "dash", "dodge_back", 6.0, True, 0.34, False),
    ("lightning_dragon_slayer", "thunder_flicker", "Thunder Flicker", "dodge_dash", 4.0, False, "tempest_arc", "Tempest Arc", "blink", "dodge_blink", 7.5, False, 0.0, False),
    ("lightning_god_slayer", "black_spark_step", "Black Spark Step", "dodge_dash", 4.0, False, "umbral_arc", "Umbral Arc", "blink", "dodge_blink", 7.0, False, 0.0, False),
    ("memory_make", "recall_slip", "Recall Slip", "dodge_dash", 3.5, False, "memory_mirror_shift", "Memory-Make: Afterimage", "blink", "dodge_blink", 7.0, False, 0.0, False),
    ("poison_dragon_slayer", "venom_sway", "Venom Sway", "dodge_dash", 3.5, False, "viper_coil_leap", "Viper Coil Leap", "dash", "dodge_dash", 6.0, False, 0.28, False),
    ("shadow_dragon_slayer", "shadow_slip", "Shadow Slip", "dodge_slide", 4.0, False, "shadow_sink", "Shadow Sink", "blink", "dodge_blink", 7.5, False, 0.0, False),
    ("sky_dragon_slayer", "breeze_slip", "Breeze Slip", "dodge_glide", 3.5, False, "momentary_wind", "Momentary Wind", "dash", "dodge_glide", 7.0, False, 0.3, True),
    ("sky_god_slayer", "dark_squall_step", "Dark Squall Step", "dodge_glide", 4.0, False, "black_gale_glide", "Black Gale Glide", "dash", "dodge_glide", 7.0, False, 0.3, False),
    ("white_dragon_slayer", "gleam_step", "Gleam Step", "dodge_dash", 4.0, False, "white_beam_shift", "White Dragon's Flash Step", "blink", "dodge_blink", 7.0, False, 0.0, False),
]

protected = set()
for sf in os.listdir(SCHOOLS):
    if not sf.endswith(".json"):
        continue
    sd = json.load(open(os.path.join(SCHOOLS, sf)))
    for m in sd.get("starter_moves", []):
        protected.add(m.split(":")[-1])

def write_move(mid, data):
    if mid in protected:
        raise RuntimeError(f"Refusing to overwrite protected starter {mid}")
    with open(os.path.join(MOVES, mid + ".json"), "w") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")

written_dodges = 0
for (school, lv1_id, lv1_title, lv1_preset, lv1_range, lv1_canon,
     c_id, c_title, c_beh, c_preset, c_range, c_back, c_lift, c_canon) in DODGES:
    seal, elem, tint, char = SCHOOL_STYLE[school]
    write_move(lv1_id, {
        "title": lv1_title,
        "school": f"arcaneguilds:{school}",
        "slot": 0,
        "role": "defensive",
        "shape": "shield",
        "cast": {"type": "instant", "windup_ticks": 2},
        "cost": 5,
        "cooldown_ticks": 30,
        "damage": 0,
        "range": lv1_range,
        "radius": 0,
        "max_targets": 1,
        "behavior": {
            "type": "arcaneguilds:dash",
            "dodge": True,
            "dodge_tier": 1,
            "pass_through_ticks": 6,
            "duration_ticks": 10,
        },
        "fx": {"preset": f"arcaneguilds:{lv1_preset}", "seal": seal, "tint": tint},
        "element": elem,
        "damage_type": "magic",
        "source": {"character": char, "canon": lv1_canon},
    })
    beh = {
        "type": f"arcaneguilds:{c_beh}",
        "dodge": True,
        "dodge_tier": 2,
        "rank": "C",
        "pass_through_ticks": 6,
        "duration_ticks": 12,
    }
    if c_back:
        if c_beh == "blink":
            beh["kind"] = "back"
        else:
            beh["direction"] = "back"
    elif c_beh == "blink":
        beh["kind"] = "rescue"
        beh["swap_ally"] = False
    if c_lift > 0:
        beh["lift"] = c_lift
    write_move(c_id, {
        "title": c_title,
        "school": f"arcaneguilds:{school}",
        "slot": 0,
        "role": "defensive",
        "shape": "shield",
        "cast": {"type": "instant", "windup_ticks": 2},
        "cost": 7,
        "cooldown_ticks": 40,
        "damage": 0,
        "range": c_range,
        "radius": 0,
        "max_targets": 1,
        "behavior": beh,
        "fx": {"preset": f"arcaneguilds:{c_preset}", "seal": seal, "tint": tint},
        "element": elem,
        "damage_type": "magic",
        "source": {"character": char, "canon": c_canon},
    })
    written_dodges += 2

    spath = os.path.join(SCHOOLS, school + ".json")
    sd = json.load(open(spath))
    sd["movement_moves"] = [f"arcaneguilds:{lv1_id}", f"arcaneguilds:{c_id}"]
    with open(spath, "w") as f:
        json.dump(sd, f, indent=2, ensure_ascii=False)
        f.write("\n")

# Dark Ecriture: Darkness full form + 4 spells
write_move("dark_ecriture_darkness_full", {
    "title": "Dark Écriture: Darkness",
    "school": "arcaneguilds:script_magic",
    "slot": 0,
    "role": "defensive",
    "shape": "armor",
    "cast": {"type": "instant", "windup_ticks": 10},
    "cost": 20,
    "cooldown_ticks": 100,
    "damage": 0,
    "range": 0,
    "radius": 0,
    "max_targets": 0,
    "form": "arcaneguilds:dark_ecriture_darkness",
    "behavior": {
        "type": "arcaneguilds:form",
        "persist": True,
        "full": True,
        "prestige": 1,
        "role": "control",
        "drain_per_sec": 6.0,
        "melee_damage": 13.0,
        "melee_cut": 0.7,
        "other_cut": 0.75,
        "wings": True,
        "fly": True,
        "look": "dark_ecriture_darkness",
        "scale": 1.08,
        "hud_name": "Darkness",
        "already_hint": "Already in Dark Écriture: Darkness. Press V to let it go."
    },
    "fx": {"preset": "arcaneguilds:dark_ecriture_darkness_full", "seal": "script_magic", "tint": "#C85CFF"},
    "element": "dark",
    "damage_type": "magic",
    "source": {"character": "Freed Justine", "canon": True},
})
for mid, title, slot, role, shape, windup, cost, cd, dmg, rng, rad, tgts, beh, elem, canon in [
    ("dark_ecriture_death", "Dark Écriture: Death", 1, "single_target", "strike", 6, 12, 22, 13, 14, 0, 1,
     {"type": "arcaneguilds:strike", "form_only": True, "width": 0.8, "effects": "wither:60:0"}, "dark", True),
    ("dark_ecriture_destruction", "Dark Écriture: Destruction", 2, "aoe", "burst", 8, 13, 24, 13, 0, 3.5, 6,
     {"type": "arcaneguilds:burst", "form_only": True, "area_radius": 3.5, "knockback": 0.4, "vertical_push": 0.12, "duration_ticks": 14}, "dark", True),
    ("dark_ecriture_absolute_shadow", "Dark Écriture: Absolute Shadow", 3, "defensive", "armor", 6, 11, 40, 0, 0, 2.5, 1,
     {"type": "arcaneguilds:aura", "form_only": True, "damage_reduction": 0.35, "duration_ticks": 60}, "dark", True),
    ("dark_ecriture_doom", "Dark Écriture: Doom", 4, "single_target", "lane", 8, 12, 24, 12, 16, 0.9, 4,
     {"type": "arcaneguilds:lane", "form_only": True, "width": 0.9, "pierce": True, "effects": "weakness:60:0"}, "dark", False),
]:
    write_move(mid, {
        "title": title,
        "school": "arcaneguilds:script_magic",
        "slot": slot,
        "role": role,
        "shape": shape,
        "cast": {"type": "instant", "windup_ticks": windup},
        "cost": cost,
        "cooldown_ticks": cd,
        "damage": dmg,
        "range": rng,
        "radius": rad,
        "max_targets": tgts,
        "form": "arcaneguilds:dark_ecriture_darkness",
        "behavior": beh,
        "fx": {"preset": f"arcaneguilds:{mid}", "seal": "script_magic", "tint": "#C85CFF"},
        "element": elem,
        "damage_type": "magic",
        "source": {"character": "Freed Justine", "canon": canon},
    })

sm_path = os.path.join(SCHOOLS, "script_magic.json")
sm = json.load(open(sm_path))
sm["full_forms"] = ["arcaneguilds:dark_ecriture_darkness_full"]
with open(sm_path, "w") as f:
    json.dump(sm, f, indent=2, ensure_ascii=False)
    f.write("\n")

# Astral Body (Heavenly Body) full form + 4 canon Jellal spells
write_move("astral_body_full", {
    "title": "Astral Body",
    "school": "arcaneguilds:heavenly_body",
    "slot": 0,
    "role": "defensive",
    "shape": "armor",
    "cast": {"type": "instant", "windup_ticks": 10},
    "cost": 20,
    "cooldown_ticks": 100,
    "damage": 0,
    "range": 0,
    "radius": 0,
    "max_targets": 0,
    "form": "arcaneguilds:astral_body",
    "behavior": {
        "type": "arcaneguilds:form",
        "persist": True,
        "full": True,
        "prestige": 1,
        "role": "attacker",
        "drain_per_sec": 6.0,
        "melee_damage": 14.0,
        "melee_cut": 0.75,
        "other_cut": 0.75,
        "wings": True,
        "fly": True,
        "look": "astral_body",
        "scale": 1.08,
        "hud_name": "Astral Body",
        "already_hint": "Already in Astral Body. Press V to let it go."
    },
    "fx": {"preset": "arcaneguilds:astral_body_full", "seal": "heavenly_body", "tint": "#FFD452"},
    "element": "light",
    "damage_type": "magic",
    "source": {"character": "Jellal Fernandes", "canon": False},
})
for mid, title, slot, role, shape, windup, cost, cd, dmg, rng, rad, tgts, beh, elem, canon in [
    ("heavenly_body_jiu_leixing", "Jiu Leixing", 1, "single_target", "bolt", 6, 11, 22, 4.0, 20, 0, 4,
     {"type": "arcaneguilds:projectile", "form_only": True, "speed": 2.4, "width": 0.35, "count": 5, "spread_rad": 0.25, "duration_ticks": 12, "reset_immunity": True, "max_hits_per_target": 3}, "light", True),
    ("heavenly_body_sema", "True Heavenly Body Magic: Sema", 2, "aoe", "burst", 10, 14, 30, 15, 12, 4.0, 8,
     {"type": "arcaneguilds:delayed_burst", "form_only": True, "delay_ticks": 18, "duration_ticks": 34}, "light", True),
    ("heavenly_body_abyss_break", "Abyss Break", 3, "aoe", "lane", 9, 13, 26, 14, 18, 1.1, 6,
     {"type": "arcaneguilds:lane", "form_only": True, "width": 1.1, "pierce": True}, "dark", True),
    ("heavenly_body_bind_snake", "Bind Snake", 4, "single_target", "strike", 6, 11, 35, 6, 14, 0, 1,
     {"type": "arcaneguilds:bind", "form_only": True, "duration_ticks": 20, "interval_ticks": 10, "width": 0.7, "pin": True, "reset_immunity": True}, "dark", True),
]:
    write_move(mid, {
        "title": title,
        "school": "arcaneguilds:heavenly_body",
        "slot": slot,
        "role": role,
        "shape": shape,
        "cast": {"type": "instant", "windup_ticks": windup},
        "cost": cost,
        "cooldown_ticks": cd,
        "damage": dmg,
        "range": rng,
        "radius": rad,
        "max_targets": tgts,
        "form": "arcaneguilds:astral_body",
        "behavior": beh,
        "fx": {"preset": f"arcaneguilds:{mid}", "seal": "heavenly_body", "tint": "#FFD452"},
        "element": elem,
        "damage_type": "magic",
        "source": {"character": "Jellal Fernandes", "canon": canon},
    })

hb_path = os.path.join(SCHOOLS, "heavenly_body.json")
hb = json.load(open(hb_path))
hb["full_forms"] = ["arcaneguilds:astral_body_full"]
with open(hb_path, "w") as f:
    json.dump(hb, f, indent=2, ensure_ascii=False)
    f.write("\n")

print(f"Wrote {written_dodges} movement spells across {len(DODGES)} schools + 2 full forms + 8 form spells.")
