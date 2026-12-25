#!/usr/bin/env python3
"""Holder items (Evan, Dec 24 2026): in Holder magic every spell belongs to an item.

`GUNS`, `CARDS` and `REQUIP` say which item holds which spell, in the order they open. `main()` patches the shipped JSON in place and is
safe to run twice; `--table` prints the table for docs/magic/holder-items.md.
"""
from __future__ import annotations

import json
import sys
from pathlib import Path

NS = "arcaneguilds:"
DATA = Path(__file__).resolve().parents[2] / "common/src/main/resources/data/arcaneguilds/magic"

# Item: its spells in opening order. The first two open with the item, then weapon levels 2, 3 and 4.
GUNS = {
    # Start guns: each has a hit, a crowd or control spell, and something defensive.
    "gun_iron_pistol": ["homing_shot", "pool_p8_recoil_vault", "iron_pistol_snap_shot"],
    "gun_brass_revolver": ["tornado_shot", "brass_revolver_quick_six", "pool_p8_covering_fire"],
    "gun_scout_carbine": ["scout_carbine_long_sight", "pool_p8_tracer_round", "pool_p8_grapnel_round"],
    "gun_oak_musket": ["oak_musket_heavy_slug", "pool_b_concussive_round", "pool_p8_breach_load"],
    "gun_buckshot_pistol": ["buckshot_pistol_spray", "pool_p8_splinter_round", "pool_b_scatter_chamber"],
    # Uncommon
    "gun_alzack_revolvers": ["spark_shot", "revolvers_quick_draw", "revolvers_ricochet", "smoke_round"],
    "gun_spark_revolver": ["spark_revolver_spark_shot", "paralyze_bullet", "spark_revolver_static_burst"],
    "gun_cinder_pistol": ["cinder_pistol_cinder_round", "cinder_pistol_flash_powder", "pool_b_flare_round"],
    "gun_gale_rifle": ["gale_rifle_wind_piercer", "gale_rifle_tailwind_focus", "wind_shot"],
    "gun_hunter_rifle": ["hunter_rifle_hawk_shot", "hunter_rifle_trail_snare", "pool_p8_deadeyes_patience",
                         "pool_p8_tripwire_volley"],
    # Rare
    "gun_bisca_rifle": ["sniper_shot", "target_lock", "rifle_pierce_shot", "piercing_shot"],
    "gun_twin_hunter": ["twin_hunter_crossfire", "twin_hunter_quick_reload", "rapid_fire", "pool_b_pincer_shot"],
    "gun_ember_carbine": ["ember_carbine_ember_round", "explosion_shot", "ember_carbine_flare_shot",
                          "pool_b_crossfire_round"],
    "gun_frost_repeater": ["frost_repeater_frost_spray", "freeze_round", "frost_repeater_ice_lock_round",
                           "pool_p8_needle_round"],
    "gun_storm_musket": ["storm_musket_thunder_slug", "pool_p8_interceptor_round", "storm_musket_static_snare",
                         "pool_b_counterburst_shot"],
    # Epic
    "gun_starfall_rifle": ["starfall_rifle_starfall_shot", "starfall_rifle_scope_focus", "starfall_rifle_meteor_volley",
                           "pool_p8_skipping_bullet"],
    "gun_twin_vipers": ["twin_vipers_viper_fang", "twin_vipers_serpent_dance", "twin_vipers_venom_spray", "ricochet"],
    "gun_thunderclap": ["thunderclap_chain_bolt_round", "thunderclap_static_field", "thunderclap_thunderclap",
                        "pool_b_full_magazine_salvo"],
    "gun_glacier_lance": ["glacier_lance_glacier_lance", "glacier_lance_cold_sight", "glacier_lance_frozen_rain",
                          "pool_b_bank_shot"],
    # Legendary
    "gun_royal_fiore": ["royal_fiore_crown_volley", "royal_fiore_regal_pierce", "royal_fiore_last_bullet",
                        "pool_p8_six_at_sundown", "royal_judgement"],
}
CARDS = {
    # Start cards: Cana's Explosion Cards and Thunderbolt's Fate, with a shield and a hold beside them.
    "card_ember": ["explosion_cards", "card_magic_shield_card", "card_ember_flick"],
    "card_spark": ["thunderbolts_fate", "card_magic_bind", "card_static_draw"],
    "card_breeze": ["card_gale_flick", "pool_p8_card_magic_double_down", "pool_p8_card_magic_jokers_switch"],
    "card_brook": ["card_splash_deal", "pool_p8_card_magic_three_of_clubs", "pool_p8_card_magic_cut_the_deck"],
    "card_mist": ["pool_p8_card_magic_diamond_cut", "card_mist_veil", "random_throwing"],
    # Uncommon
    "card_lightning": ["card_summon_lightning", "card_storm", "summoned_lightning"],
    "card_cinder": ["card_flare_deal", "card_cinder_burst", "pool_b_card_magic_falling_court"],
    "card_squall": ["card_squall_cut", "card_conversion", "pool_b_card_magic_cutting_shuffle",
                    "pool_p8_card_magic_wild_suit"],
    "card_rain": ["card_rain_scatter", "card_call_card", "pool_p8_card_magic_ace_of_spades", "pool_b_call_cards"],
    "card_flare": ["card_flame_fan", "card_warm_guard", "pool_p8_card_magic_bottom_deal"],
    # Rare
    "card_the_lovers": ["card_lovers", "card_sleep", "pool_p8_card_magic_pair_of_hearts", "sleep_card"],
    "card_wind": ["card_wind_edge", "card_gust_shuffle", "wind_edge", "pool_p8_card_magic_fold"],
    "card_ice": ["card_icicle", "card_frost_deal", "pool_b_card_magic_glass_suit", "icicle"],
    "card_the_sun": ["card_sunflare", "card_suns_strength", "pool_p8_card_magic_house_rules", "suns_strength"],
    "card_the_tower": ["card_tower_fall", "card_woman_wall", "pool_b_card_magic_fourfold_deal",
                       "pool_b_card_magic_face_down_seal"],
    # Epic
    "card_fortune": ["card_random_throwing", "card_lucky_draw", "card_thunderbolts_fate",
                     "pool_p8_card_magic_straight_flush"],
    "card_fountain": ["card_tide_deal", "card_healing_spring", "card_prayers_fountain", "the_prayers_fountain"],
    "card_the_star": ["card_starlight_hand", "card_wish_card", "card_star_scatter", "pool_b_card_magic_crown_draw"],
    "card_the_moon": ["card_tidal_pull", "card_moonlit_mirage", "card_night_veil", "card_magic_mirror_card"],
    # Legendary
    "card_the_world": ["card_royal_flush", "card_world_deal", "card_full_house", "pool_b_card_magic_final_hand",
                       "card_grand_arcana"],
}

REQUIP = {
    # Start gear: Erza's everyday armour (cut, guard, two blades) and a halberd for crowds.
    "armor_heart_kreuz": ["heart_kreuz_cross_cut", "requip_guard_shield", "requip_twin_blades"],
    "weapon_knight_halberd": ["knight_halberd_cleave", "pool_p8_requip_swordbreaker", "pool_b_requip_halberd_hook"],
    "armor_piercing": ["piercing_lance_thrust", "pool_p8_requip_pavise", "pool_p8_requip_jousting_lance"],
    "armor_rabbit": ["rabbit_quick_slash", "pool_p8_requip_draw_cut", "pool_p8_requip_rapier_salute"],
    "weapon_iron_crusher": ["iron_crusher_ground_break", "pool_b_requip_shield_march", "requip_hammer_fall"],
    "weapon_tempered_pike": ["tempered_pike_long_thrust", "pool_p8_requip_vaulting_staff", "pool_p8_requip_estoc"],
    # Uncommon
    "armor_giants": ["giants_de_malevo_lance", "giants_titan_brace", "requip_spear_rain"],
    "armor_wind_god": ["wind_god_sword", "wind_god_gale_ward", "requip_axe_cleave"],
    "armor_robe_of_yuen": ["robe_of_yuen_elastic_slash", "robe_of_yuen_silk_snare", "requip_whip_lash"],
    "armor_thousand_arms": ["thousand_arms_scattering_of_spirits", "thousand_arms_multi_guard",
                            "pool_b_requip_falling_arsenal"],
    "blade_benizakura": ["benizakura_crimson_draw", "benizakura_focus_edge", "pool_b_requip_sabre_feint"],
    "armor_seduction": ["seduction_sonic_slash", "seduction_swift_step", "pool_p8_requip_dagger_recall"],
    # Rare. Heaven's Wheel keeps every Heaven's Wheel spell, so it has five; Black Wing has its own three.
    "armor_heavens_wheel": ["heavens_wheel_blumenblatt", "trinity_sword", "heavens_wheel_circle_sword",
                            "heavens_wheel_pentagram_sword", "heavens_wheel_sword_storm"],
    "armor_black_wing": ["black_wing_moon_flash", "black_wing_dive", "armor_black_wing_moon_flash"],
    "armor_flame_empress": ["flame_empress_blaze_cleave", "flame_empress_heat_guard",
                            "pool_p8_requip_executioners_sword"],
    "armor_sea_empress": ["sea_empress_tidal_slash", "sea_empress_undertow_guard", "pool_b_requip_crossguard"],
    "armor_lightning_empress": ["lightning_empress_thunder_spear", "lightning_empress_spear_volley",
                                "pool_p8_requip_chain_flail"],
    "armor_adamantine": ["adamantine_shield_bash", "adamantine_barrier", "pool_b_requip_buckler_check"],
    # Epic
    "armor_morning_star": ["photon_slicer", "morning_star_twin_glow", "morning_star_light_burst", "requip_blade_wheel"],
    "armor_purgatory": ["purgatory_hell_spike", "purgatory_thorn_ring", "purgatory_mace_quake",
                        "pool_b_requip_greatsword_descent"],
    "clothing_clear_heart": ["clear_heart_twin_blade_dance", "clear_heart_focus", "clear_heart_crimson_sakura",
                             "pool_p8_requip_twin_scabbards"],
    "armor_ataraxia": ["ataraxia_calm_thrust", "ataraxia_stillness", "ataraxia_quiet_rain",
                       "pool_b_requip_bladed_pinwheel"],
    # Legendary
    "armor_nakagami": ["nakagami_starlight", "nakagami_robe_guard", "nakagami_magic_sever", "nakagami_heavens_divide",
                       "requip_sword_storm"],
    "armor_armadura_fairy": ["armadura_fairy_glow_charge", "armadura_fairy_shield", "armadura_fairy_twin_swords",
                             "pool_p8_requip_banner_of_the_knight", "armadura_fairy_blade_rain"],
}
SCHOOLS = {
    "guns_magic": (GUNS, ["gun_iron_pistol", "gun_brass_revolver"]),
    "card_magic": (CARDS, ["card_ember", "card_spark"]),
    "sword_magic": (REQUIP, ["armor_heart_kreuz", "weapon_knight_halberd"]),
}


# Requip's old starters sit on the armour they are named after, so the start gear has starters of its own.
STARTERS = {"sword_magic": ["heart_kreuz_cross_cut", "knight_halberd_cleave"]}

# As first spells they follow the starter rules: a quick single hit, then a quick one for crowds.
STARTER_STATS = {
    "heart_kreuz_cross_cut": {"slot": 1, "cost": 9, "cooldown_ticks": 20, "damage": 13, "windup_ticks": 7, "max_targets": 1, "pierce": False},
    "knight_halberd_cleave": {"cost": 10, "cooldown_ticks": 20, "damage": 11},
}


def load(path: Path) -> dict:
    return json.loads(path.read_text())


def save(path: Path, data: dict) -> None:
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n")


def link(name: str, item: str, order: int) -> None:
    """Moves one spell onto an item. An old ladder rung means nothing any more; the weapon level opens it."""
    path = DATA / "moves" / f"{name}.json"
    move = load(path)
    move.pop("requires_item", None)
    move["form"] = NS + item
    behavior = move["behavior"]
    for key in ("ladder_rank", "ladder_prestige", "ladder_extra"):
        behavior.pop(key, None)
    behavior.update(form_only=True, item=True, item_order=order)
    for key, value in STARTER_STATS.get(name, {}).items():
        {"pierce": behavior, "windup_ticks": move["cast"]}.get(key, move)[key] = value
    save(path, move)


def table(items: dict[str, list[str]], school: dict) -> str:
    entries = {e["id"].removeprefix(NS): e for e in school["arsenal"]}
    rows = ["| Item | Rarity | Spells, in the order they open |", "| --- | --- | --- |"]
    for item, spells in items.items():
        titles = [load(DATA / "moves" / f"{s}.json")["title"] for s in spells]
        rows.append(f"| {entries[item]['title']} | {entries[item]['rarity'].title()} | {', '.join(titles)} |")
    return "\n".join(rows)


def main() -> None:
    for school_id, (items, start) in SCHOOLS.items():
        path = DATA / "schools" / f"{school_id}.json"
        school = load(path)
        if "--table" in sys.argv:
            print(table(items, school))
            continue
        for item, spells in items.items():
            for order, name in enumerate(spells, 1):
                link(name, item, order)
        school["start_items"] = [NS + s for s in start]
        starters = [NS + s for s in STARTERS.get(school_id, [])]
        if starters:
            school["starter_moves"] = starters
        school.pop("grows", None)   # a spell opens with its item now, not from another spell
        save(path, school)


if __name__ == "__main__":
    main()
