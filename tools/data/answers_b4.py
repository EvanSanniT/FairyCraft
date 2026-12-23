"""Power balance step B4: 18 spells a matching Slayer can't eat. Names approved by Evan, Dec 22 2026.

Wind, Fire, Lightning, Ice-Make, Script and Seith only had spells of one element, so the Slayer of that element ate
everything they cast. Each gets three that use stone, wood, sound or bare hands instead. They open at ranks C, B and A
on top of the usual ladder (ladder_extra), so no other spell moves to a later rank. Run after pools_p8.py.
"""
from collections import defaultdict

from pools412 import MAGIC, update_translations, CHESTS, NAMESPACE as NS, read, write, save_chests, slug
from pools_p8 import attack, burst, configure, ground, shot, thrust

# title, canon, element, spell whose sound it shares, tint, mechanic
ANSWERS = {
    "wind": [
        ("Gale Shrapnel", False, "earth", "pool_b_gravel_bolt", "#B9C7B4", shot(20, 2.1, 4, count=3, spread_rad=.2)),
        ("Pressure Drop", False, "physical", "pool_b_giant_basin_slam", "#D8F2E8", ground(3, damage=11, vertical_push=-.35)),
        ("Tailwind Kick", False, "physical", "capricorn_goat_kick", "#BAF6DD", attack("dash", 12, 12, knockback=.8)),
    ],
    "fire": [
        ("Cinder Shrapnel", False, "earth", "vulcan_boulder_toss", "#8A5A44", shot(20, 1.9, 11, projectile_blast_radius=2.5)),
        ("Smokescreen Kick", False, "physical", "deer_full_hoof_kick", "#8C8A88", attack("dash", 9, 10, effects="blindness:30:0")),
        ("Ashfall", False, "earth", "gargoyle_full_rubble_storm", "#A39C96",
         attack("rain", 14, 11, 5, 3, waves=3, wave_interval_ticks=8, effects="blindness:30:0")),
    ],
    "lightning": [
        ("Thunder Drum", False, "sound", "vulcan_full_thunder_clap", "#FFE9A0", burst(5, damage=11, knockback=.9)),
        ("Magnet Toss", False, "physical", "gorilla_full_rock_hurl", "#9AA6B2", shot(20, 1.8, 11, knockback=.6, push_on_impact=True)),
        ("Static Palm", False, "physical", "item_titan_titan_knuckle", "#FFE14A", thrust(4, 12, slow_ticks=12)),
    ],
    "ice_make": [
        ("Bare-Knuckle Rush", False, "physical", "gorilla_full_knuckle_rush", "#E8C9A8",
         attack("dash", 8, 10, follow_up_delay=8, follow_up_damage=5)),
        ("Cold Shoulder", False, "physical", "goat_full_ram_charge", "#C9E4F2", attack("dash", 11, 13, 4, 1, pierce=True, knockback=.9)),
        ("Permafrost Stomp", False, "earth", "rhino_full_quake_stomp", "#A9B7BF", burst(4.5, vertical_push=.35)),
    ],
    "script_magic": [
        ("Rapier Lunge", False, "physical", "pool_p8_requip_estoc", "#D9D3E8", thrust(6, 12, width=.4)),
        ("Jutsu Shiki: Weight", False, "arcane", "pool_b_jutsu_shiki_binding_clause", "#B667F0", ground(3.5, damage=11, slow_ticks=24, slow_amp=2)),
        ("Winged Dive", False, "physical", "falcon_heavenward", "#8E6BB5", attack("dash", 14, 12, 4, 1, vertical_push=-.3)),
    ],
    "seith_magic": [
        ("Totem Crash", False, "physical", "forest_vulcan_full_timber_fall", "#B98A5A", attack("delayed_burst", 14, 13, 5, 3, delay_ticks=12)),
        ("Doll Pile-Up", False, "physical", "forest_vulcan_tree_slam", "#C9A06A", ground(3, damage=12, slow_ticks=16)),
        ("Splinter Volley", False, "physical", "squirrel_full_acorn_storm", "#D8B27A", shot(22, 2.4, 4, count=4, spread_rad=.18)),
    ],
}
RANKS = ("C", "B", "A")
PREFIX = "pool_c_"


def main():
    moves = {p.stem: read(p) for p in (MAGIC / "moves").glob("*.json") if not p.stem.startswith(PREFIX)}
    lang = {}
    for name, spells in ANSWERS.items():
        path = MAGIC / "schools" / (name + ".json")
        school = read(path)
        starter = moves[school["starter_moves"][0].removeprefix(NS)]
        school["pool_moves"] = [m for m in school["pool_moves"] if not m.startswith(NS + PREFIX)]
        for index, (title, canon, element, look, tint, spec) in enumerate(spells):
            key = PREFIX + slug(title)
            move = dict(title=title, school=NS + name, element=element, damage_type="magic",
                        behavior=dict(scroll_chest=CHESTS[index]), fx=dict(seal=name, tint=tint), source=dict(canon=canon))
            for field in ("requires_item", "inventory_focus"):
                if field in starter:
                    move[field] = starter[field]
            configure(key, move, school, spec)
            move["behavior"].update(ladder_rank=RANKS[index], ladder_extra=True)
            move["fx"]["preset"] = NS + key   # own look in CasterLookTable; look names the sound it shares (SoundStacks)
            moves[key] = move
            school["pool_moves"].append(NS + key)
            lang["move.arcaneguilds." + key] = title
            write(MAGIC / "moves" / (key + ".json"), move)
            print(key, "damage", move["damage"], "cost", move["cost"], "cooldown", move["cooldown_ticks"])
        write(path, school)
    chests = defaultdict(list)
    for key, move in moves.items():
        if group := move["behavior"].get("scroll_chest"):
            chests[group].append(NS + key)
    save_chests(chests)
    update_translations(lang)


if __name__ == "__main__":
    main()
