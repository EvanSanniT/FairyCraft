#!/usr/bin/env python3
"""Holder items (Evan, Dec 24 2026): in Holder magic every spell belongs to an item.

`GUNS` says which gun holds which spell, in the order they open. `main()` patches the shipped JSON in place and is
safe to run twice; `--table` prints the table for docs/magic/holder-items.md.
"""
from __future__ import annotations

import json
import sys
from pathlib import Path

NS = "arcaneguilds:"
DATA = Path(__file__).resolve().parents[2] / "common/src/main/resources/data/arcaneguilds/magic"

# Gun: its spells in opening order. The first two open with the gun, then weapon levels 2, 3 and 4.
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
SCHOOLS = {"guns_magic": (GUNS, ["gun_iron_pistol", "gun_brass_revolver"])}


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
        school.pop("grows", None)   # a spell opens with its item now, not from another spell
        save(path, school)


if __name__ == "__main__":
    main()
