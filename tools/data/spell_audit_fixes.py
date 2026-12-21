#!/usr/bin/env python3
"""Restore authored spell mechanics after donor selection without rewriting look data."""
from __future__ import annotations

from collections import defaultdict

from balance313 import MAGIC_DIR, load_json, max_reach, move_kind, score_move

NS = "arcaneguilds:"
TUNING_KEYS = {"ladder_rank", "ladder_prestige", "scroll_quest", "scroll_chest", "step412",
               "step49", "form_only", "item", "weapon_art", "required_form", "long_cooldown",
               "rookie_cooldown_ticks", "rookie_damage_mult", "signature_required"}

WALLS = {
    "demon_wall": (2, False), "wool_shield": (2, False), "card_magic_shield_card": (1, True),
    "shadow_dragons_shade_wall": (2, False), "giant_body_wall": (3, False),
    "arc_shield": (2, True),
}
AURAS = {
    "pool_b_firebreak_guard": {"duration_ticks": 65, "projectile_cut": 0.55},
    "fire_gods_pyre_guard": {"duration_ticks": 55, "spell_cut": 0.6, "thorns": 2},
    "item_gravity_sword_downforce_guard": {"duration_ticks": 55, "melee_cut": 0.55},
    "lightning_dragons_static_guard": {"duration_ticks": 65, "projectile_cut": 0.5, "thorns": 2},
    "pool_b_requip_shield_march": {"duration_ticks": 65, "projectile_cut": 0.55, "self_effects": "speed:65:0"},
    "item_titan_broad_guard": {"duration_ticks": 65, "melee_cut": 0.45, "other_cut": 0.35},
    "pool_b_giant_knee_guard": {"duration_ticks": 60, "melee_cut": 0.55, "projectile_cut": 0.2},
    "sky_gods_healing_wind": {"duration_ticks": 45, "heal_hp": 6, "heal_ally": True},
}
RAIN = {
    # radius, reach, waves, interval, impact params
    "fire_gods_ash_rain": (3.5, 14, 4, 6, {"burn_ticks": 35}),
    "ice_devils_rime_rain": (3, 16, 3, 5, {"effects": "slowness:35:1"}),
    "iron_dragons_scrap_rain": (2.8, 16, 4, 4, {"armor_piercing": True}),
    "lightning_gods_thunder_rain": (3, 16, 3, 5, {"stun_ticks": 5}),
    "poison_dragons_venom_rain": (3.5, 14, 4, 6, {"effects": "poison:70:0"}),
    "item_sensory_link_resonance_rain": (2.6, 18, 3, 6, {"effects": "weakness:35:0"}),
    "maguilty_rain": (3, 16, 3, 5, {"effects": "slowness:25:0"}),
    "shadow_dragons_night_rain": (3.5, 14, 3, 6, {"effects": "blindness:35:0"}),
    "requip_spear_rain": (3, 16, 4, 4, {"armor_piercing": True}),
    "giant_knuckle_rain": (3.5, 14, 3, 7, {"knockback": 0.35}),
    "white_dragons_light_rain": (3, 16, 3, 5, {"stigma_ticks": 50}),
}
SHOTS = {
    # range, speed, width, impact params
    "animal_soul_feather_shot": (18, 2.2, 0.3, {"count": 3, "spread_rad": 0.13}),
    "crash_shatter_shot": (16, 1.7, 0.4, {"area_radius": 2.2}),
    "pool_b_crash_chip_shot": (20, 2.8, 0.28, {"armor_piercing": True}),
    "ember_carbine_flare_shot": (18, 2.0, 0.4, {"area_radius": 2.0, "burn_ticks": 45}),
    "explosion_shot": (18, 2.0, 0.4, {"area_radius": 2.2}),
    "pool_b_counterburst_shot": (16, 2.2, 0.45, {"area_radius": 1.7, "knockback": 0.6, "push_on_impact": True}),
    "spark_shot": (18, 2.6, 0.35, {"area_radius": 2.2, "stun_ticks": 5}),
    "pool_b_bank_shot": (26, 2.8, 0.22, {"ricochets": 1, "per_tick_fx": True}),
    "pool_b_pincer_shot": (22, 2.5, 0.28, {"count": 3, "spread_rad": 0.16, "stun_ticks": 9}),
    "ice_make_super_freeze_arrow": (22, 2.4, 0.39, {"stun_ticks": 12, "effects": "slowness:40:1"}),
    "item_iron_dragon_slayer_rivet_shot": (18, 2.7, 0.3, {"pierce": True, "armor_piercing": True}),
}
HOLDS = {
    "demonic_chains": 45, "pool_b_ice_devils_zeroth_chain": 24,
    "item_iron_dragon_slayer_chain_lash": 26, "pool_b_lightning_dragons_chain_fang": 22,
    "memory_make_shadow_bind": 30, "item_script_magic_dark_ecriture_binding_point": 45,
    "pool_b_jutsu_shiki_binding_clause": 45,
}
DRAWN_KEYS = {"open_gate_taurus": "taurus", "wool_shield": "aries", "pool_b_spica_hole": "virgo"}
CHAIN_SHOTS = {"thunderclap_chain_bolt_round", "lightning_magic_chain_bolt"}
SHOT_HOLDS = {
    "lynx_full_keen_lock": 14, "sprite_full_gloom_lock": 16,
    "frost_repeater_ice_lock_round": 20,
}
# Twenty donor copies selected for distinct functions, prioritizing misplaced ice,
# sword, lightning and movement mechanics over small numeric differences.
CREATIVE = {
    "pool_b_brackish_coil": ("bind", "strike", "single_target", 16, 0, 1,
                             {"duration_ticks": 30, "interval_ticks": 30, "width": 0.65}),
    "pool_b_driftwater_lance": ("projectile", "bolt", "single_target", 22, 0, 1,
                               {"speed": 2.7, "width": 0.32, "knockback": 0.35, "push_on_impact": True}),
    "pool_b_riptide_spiral": ("burst", "burst", "aoe", 0, 3.4, 5,
                              {"centered_on_caster": True, "knockback": 0.6, "effects": "slowness:25:0"}),
    "pool_b_floodgate_spiral": ("lane", "lane", "aoe", 18, 1.3, 6,
                                {"width": 1.3, "knockback": 0.7}),
    "pool_b_animal_soul_quill_flick": ("projectile", "bolt", "single_target", 16, 0, 1,
                                      {"speed": 2.6, "width": 0.3, "count": 3, "spread_rad": 0.13}),
    "pool_b_animal_soul_shell_curl": ("aura", "armor", "defensive", 0, 0, 1,
                                      {"duration_ticks": 55, "melee_cut": 0.7}),
    "pool_b_abyssal_counter": ("shield", "shield", "defensive", 0, 0, 1, {"hits": 2, "reflect": True}),
    "pool_b_hellbrand_tether": ("bind", "strike", "single_target", 17, 0, 1,
                                {"duration_ticks": 36, "interval_ticks": 12, "width": 0.6, "burn_ticks": 24}),
    "pool_b_black_crucible": ("delayed_burst", "burst", "aoe", 14, 3.5, 6,
                             {"delay_ticks": 14, "area_radius": 3.5, "stun_ticks": 8}),
    "pool_b_arc_of_embodiment_glass_hound": ("projectile", "bolt", "single_target", 18, 0, 1,
                                             {"speed": 1.6, "width": 0.55, "homing": True}),
    "pool_b_arc_of_embodiment_phantom_keep": ("wall", "wall", "defensive", 0, 0, 1, {"kind": "rock_wall"}),
    "pool_b_arc_of_time_stolen_tempo": ("bind", "strike", "single_target", 18, 0, 1,
                                       {"duration_ticks": 45, "interval_ticks": 45, "pin": False, "slow_fraction": 0.65}),
    "pool_b_arc_of_time_aftershock_loop": ("lane", "lane", "aoe", 16, 0.9, 4,
                                          {"follow_up_delay": 14, "follow_up_damage": 5, "width": 0.9}),
    "pool_b_spirit_crossbeam": ("lane", "lane", "aoe", 22, 0.5, 5, {"width": 0.5, "pierce": True}),
    "pool_b_basalt_enclosure": ("wall", "wall", "defensive", 0, 0, 1,
                                 {"kind": "pillar_ring", "pillar_count": 6}),
    "high_speed_cross_dash": ("dash", "lane", "aoe", 13, 0.7, 3,
                              {"pierce": True, "width": 0.7, "rush_speed": 1.7, "knockback": 0.5}),
    "pool_b_high_speed_figure_eight": ("dash", "strike", "single_target", 11, 0, 1,
                                       {"width": 0.55, "rush_speed": 1.9, "momentum_ticks": 8,
                                        "knockback": 0.65, "stop_offset": 1.2}),
    "direct_line_ambush": ("blink", "strike", "single_target", 17, 0, 1,
                           {"kind": "behind", "behind_offset": 1.4, "stun_ticks": 6}),
    "giant_ground_pound": ("burst", "burst", "aoe", 0, 3.1, 5,
                           {"centered_on_caster": True, "knockback": 0.7, "slow_ticks": 20}),
    "pool_b_giant_double_stomp": ("rain", "rain", "aoe", 10, 3.4, 5,
                                  {"waves": 2, "wave_interval_ticks": 8, "knockback": 0.3,
                                   "fx_height": 1.0, "reset_immunity": True}),
}
CHANGED = WALLS.keys() | AURAS.keys() | RAIN.keys() | SHOTS.keys() | HOLDS.keys() | SHOT_HOLDS.keys() | CREATIVE.keys() | CHAIN_SHOTS


def replace(move, behavior, shape, role, reach, radius, targets, params):
    old = move["behavior"]
    retained = {key: old[key] for key in TUNING_KEYS if key in old}
    move.update(shape=shape, role=role, range=reach, radius=radius, max_targets=targets,
                behavior={"type": NS + behavior, **params, **retained})
    if behavior in {"wall", "shield"}:
        # New barriers use the same tap, medium and full-hold sizes as Ice-Make: Shield.
        move["cast"] = {"type": "charge", "windup_ticks": 20}
        move["radius"] = 1.6
    if behavior == "projectile" and role == "single_target" and params.get("count", 1) > 1:
        move["behavior"].update(reset_immunity=True, max_hits_per_target=params["count"])
    if role == "defensive":
        move["damage"] = 0
    elif move["damage"] <= 0:
        move["damage"] = 10


def apply_spell_fix(slug, move, school=None, bands=None):
    """Generator hook. The same patch can also migrate moves that predate the generators."""
    if slug in WALLS:
        hits, reflect = WALLS[slug]
        replace(move, "shield", "shield", "defensive", 0, 0, 1, {"hits": hits, "reflect": reflect})
    elif slug in AURAS:
        replace(move, "aura", "armor", "defensive", 8 if slug == "sky_gods_healing_wind" else 0, 0, 1, AURAS[slug])
    elif slug in RAIN:
        radius, reach, waves, interval, params = RAIN[slug]
        replace(move, "rain", "rain", "aoe", reach, radius, 5,
                {"waves": waves, "wave_interval_ticks": interval, "reset_immunity": True, **params})
    elif slug in SHOTS:
        reach, speed, width, params = SHOTS[slug]
        params = dict(params)
        radius = params.pop("area_radius", 0)
        if radius:
            params["projectile_blast_radius"] = radius
        targets = 4 if radius or params.get("pierce") else 1
        replace(move, "projectile", "bolt", "aoe" if radius else "single_target", reach, radius, targets,
                {"speed": speed, "width": width, **params})
    elif slug in HOLDS:
        duration = HOLDS[slug]
        if move["behavior"]["type"] == NS + "bind" and slug != "memory_make_shadow_bind":
            move["behavior"].update(pin=True)
        else:
            replace(move, "bind", "strike", "single_target", max(move["range"], 12), 0, 1,
                    {"duration_ticks": duration, "interval_ticks": duration, "width": 0.6, "pin": True})
    elif slug in SHOT_HOLDS:
        move["behavior"]["stun_ticks"] = SHOT_HOLDS[slug]
    elif slug in CHAIN_SHOTS:
        move["behavior"]["chain_lightning"] = True
    elif slug in CREATIVE:
        replace(move, *CREATIVE[slug])

    if slug in DRAWN_KEYS:
        move.pop("requires_item", None)
        move.pop("inventory_focus", None)
        move["behavior"]["drawn_key"] = NS + "key_" + DRAWN_KEYS[slug]

    if move["school"] == NS + "edolas_staves" and move.get("element") == "earth":
        move["element"] = "arcane"
    if move["school"] == NS + "heavenly_body" and move.get("element") == "dark":
        if slug not in {"altairis", "heavenly_body_abyss_break", "abyss_break", "dark_grab", "darkness_cage", "dark_rondo"}:
            move["element"] = "celestial"

    from slayers_p6 import CHANGED as SLAYER_CHANGED, apply_slayer_fix
    apply_slayer_fix(slug, move)

    if slug not in CHANGED and slug not in SLAYER_CHANGED:
        return
    move["range"] = min(move["range"], max_reach(move))
    if school is None:
        school = load_json(MAGIC_DIR / "schools" / (move["school"].removeprefix(NS) + ".json"))
    if bands is None:
        bands = load_json(MAGIC_DIR / "balance.json")["bands"]
    tune(slug, move, school, bands)


def tune(slug, move, school, bands):
    """Fit the existing band while retaining damage and prioritizing the authored cost."""
    move_id = NS + slug
    b = move["behavior"]
    starter = move_id in school.get("starter_moves", [])
    tiers = sorted({f"item_{entry['rarity'].lower()}" for entry in school.get("arsenal", [])
                    if ((b.get("item") and move.get("form") == entry["id"]) or move_id in entry.get("full_moves", [])
                        or move_id in entry.get("moves", []))})
    if tiers:
        tier = tiers[0]
    elif b.get("form_only"):
        tier = "form"
    else:
        tier = ("lost_" if school.get("lost_magic") else "") + ("starter" if starter else "pool")
    kind = move_kind(move)
    band = bands.get(f"{tier}.{kind}", bands[f"any.{kind}"])
    midpoint = band["mid"] if isinstance(band, dict) else band
    original_cost, original_cd = move["cost"], move["cooldown_ticks"]
    score = score_move(move, school, {})
    if abs(score / midpoint - 1) <= 0.15:
        return
    candidates = []
    for cost in range(4, 25):
        for cd in range(10, 21 if starter else 121):
            move.update(cost=cost, cooldown_ticks=cd)
            error = abs(score_move(move, school, {}) / midpoint - 1)
            distance = abs(cost - original_cost) + abs(cd - original_cd) / 5
            candidates.append((error > 0.145, distance if error <= 0.145 else error, error, cost, cd))
    _, _, _, cost, cd = min(candidates)
    move.update(cost=cost, cooldown_ticks=cd)


def main():
    import copy
    import json

    changed = defaultdict(list)
    bands = load_json(MAGIC_DIR / "balance.json")["bands"]
    schools = {NS + path.stem: load_json(path) for path in (MAGIC_DIR / "schools").glob("*.json")}
    for path in sorted((MAGIC_DIR / "moves").glob("*.json")):
        old = load_json(path)
        updated = copy.deepcopy(old)
        apply_spell_fix(path.stem, updated, schools[old["school"]], bands)
        if old != updated:
            path.write_text(json.dumps(updated, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
            changed[old["school"]].append(path.stem)
    print(f"Updated {sum(map(len, changed.values()))} moves in {len(changed)} schools")


if __name__ == "__main__":
    main()
