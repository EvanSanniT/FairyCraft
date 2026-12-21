#!/usr/bin/env python3
"""
Step 3.13: Idempotent balance pass across weapons.json, moves/*.json, and balance.json.
Preserves names, ids, elements, SpellReach limits, WallSizesTest invariants,
Step216 rookie-level curves, StarterBalanceSheetTest ranges, and Step38b Weapon Art specs.
"""
from __future__ import annotations

import json
import math
import statistics
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
MAGIC_DIR = ROOT / "common/src/main/resources/data/arcaneguilds/magic"
MOVES_DIR = MAGIC_DIR / "moves"
SCHOOLS_DIR = MAGIC_DIR / "schools"
WEAPONS_PATH = MAGIC_DIR / "weapons.json"
BALANCE_PATH = MAGIC_DIR / "balance.json"

RARITY_ATK_TARGET = {
    "item_common": 1.40,     # disp 28 [23.8..32.2]
    "item_uncommon": 1.65,   # disp 33 [28.1..38.0]
    "item_rare": 1.90,       # disp 38 [32.3..43.7]
    "item_epic": 2.15,       # disp 43 [36.6..49.5]
    "item_legendary": 2.40,  # disp 48 [40.8..55.2]
}

RARITY_DEF_TARGET = {
    "item_common": 1.30,     # disp 26 [22.1..29.9]
    "item_uncommon": 1.45,   # disp 29 [24.7..33.4]
    "item_rare": 1.60,       # disp 32 [27.2..36.8]
    "item_epic": 1.75,       # disp 35 [29.8..40.3]
    "item_legendary": 1.90,  # disp 38 [32.3..43.7]
}

TIER_TARGETS = {
    "starter.attack": 2.086956521739131,
    "starter.defense": 2.828571428571429,
    "pool.attack": 2.171489361702128,
    "pool.defense": 1.5522222222222224,
    "form.attack": 2.1565217391304348,
    "form.defense": 1.9854320987654321,
    "form.transform": 2.0866666666666664,
    "lost_starter.attack": 2.24,
    "lost_starter.defense": 2.75,
    "lost_pool.attack": 2.19,
    "lost_pool.defense": 1.562,
    "raid.attack": 5.42872340425532,
    "weapon_art.attack": 0.258,
    **{f"{t}.attack": v for t, v in RARITY_ATK_TARGET.items()},
    **{f"{t}.defense": v for t, v in RARITY_DEF_TARGET.items()},
}


def load_json(p: Path) -> dict:
    return json.loads(p.read_text(encoding="utf-8"))


def save_json(p: Path, data: dict) -> None:
    p.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


# ---------------- Exact mirror of PowerScore.java ---------------- #

def parse_effects(raw: str) -> list[tuple[str, float, int]]:
    out = []
    for part in raw.split(","):
        toks = part.strip().split(":")
        if len(toks) != 3:
            continue
        try:
            out.append((toks[0], float(toks[1]), int(toks[2])))
        except ValueError:
            pass
    return out


def move_kind(m: dict) -> str:
    b = m.get("behavior", {})
    bt = b.get("type", "")
    if bt == "arcaneguilds:form":
        return "transform" if (m.get("damage", 0) <= 0 or b.get("full", False)) else "attack"
    if bt in ("arcaneguilds:wall", "arcaneguilds:shield", "arcaneguilds:aura") or m.get("role") == "defensive":
        return "defense"
    return "attack"


def move_utility(m: dict) -> float:
    b = m.get("behavior", {})
    bt = b.get("type", "")
    slow_ticks = max(float(b.get("slow_ticks", 0)), float(b.get("slow_players_ticks", 0)))
    u = 0.0
    if int(b.get("restore_ticks", 0)) > 0:
        u += 12 * 0.04
    if float(b.get("slow_fraction", 0)) > 0:
        slow_ticks = max(slow_ticks, float(b.get("duration_ticks", 0)))
    for name, ticks, amp in parse_effects(b.get("effects", "")):
        sec = ticks / 20.0
        lvl = amp + 1
        if name == "slowness":
            slow_ticks = max(slow_ticks, ticks)
        elif name in ("poison", "wither"):
            u += 0.05 * sec * lvl
        elif name in ("nausea", "blindness", "weakness"):
            u += 0.1 * sec
    for name, ticks, amp in parse_effects(b.get("self_effects", "")):
        sec = ticks / 20.0
        lvl = amp + 1
        if name == "speed":
            u += 0.03 * sec * lvl
        elif name == "resistance":
            u += 0.08 * sec * lvl
        elif name == "invisibility":
            u += 0.08 * sec
        else:
            u += 0.02 * sec

    bind_ticks = float(b.get("pin_ticks", 0))
    if bt == "arcaneguilds:bind" and b.get("pin", True):
        bind_ticks = max(bind_ticks, float(b.get("duration_ticks", 0)))
    u += slow_ticks / 20.0 * 0.1 + bind_ticks / 20.0 * 0.3
    u += max(float(b.get("burn_ticks", 0)), 0.0) / 20.0 * 0.04
    u += max(float(b.get("heal_hp", 0)), 0.0) * 0.04
    u += max(float(b.get("stun_ticks", 0)), 0.0) / 20.0 * 0.25
    if int(b.get("stigma_ticks", 0)) > 0:
        u += 0.15
    if b.get("armor_piercing", False):
        u += 0.1
    if b.get("homing", False):
        u += 0.2
    if bt in ("arcaneguilds:dash", "arcaneguilds:blink"):
        u += 0.2
    if b.get("pierce", False):
        u += 0.1
    u += min(0.2, float(b.get("knockback", 0)) * 0.2)
    if b.get("reflect", False):
        u += 0.3
    if float(b.get("thorns", 0)) > 0:
        u += 0.2
    if b.get("swap_ally", False):
        u += 0.2
    if b.get("link_share", False):
        u += 0.2
    if b.get("form_only", False):
        u -= 0.1
    sd = float(b.get("self_damage", 0))
    if sd > 0:
        u -= sd / max(float(m.get("damage", 0)), 1.0)
    return u


def score_move(m: dict, school: dict | None, all_moves: dict[str, dict]) -> float:
    b = m.get("behavior", {})
    bt = b.get("type", "")
    kind = move_kind(m)
    cost = max(float(m.get("cost", 0)), 1.0)
    cd_ticks = float(m.get("cooldown_ticks", 0))
    if b.get("cooldown_until_end", False):
        cd_ticks += float(b.get("cooldown_after_end_ticks", 0)) / 6.0
    req = b.get("required_form", "")
    if req and cd_ticks == 0:
        best = None
        for cm in all_moves.values():
            cb = cm.get("behavior", {})
            if cb.get("type") == "arcaneguilds:form" and cm.get("form") == req:
                if best is None or cm.get("cost", 0) < best.get("cost", 0):
                    best = cm
        if best is not None:
            cost += max(float(best.get("cost", 0)), 1.0)
            cd_ticks = max(float(best.get("cooldown_ticks", 0)), float(best.get("cast", {}).get("windup_ticks", 0)))
    cd = max(cd_ticks / 20.0, 0.5)
    wu = 1.0 + max(float(m.get("cast", {}).get("windup_ticks", 0)), 0.0) / 40.0
    u = move_utility(m)

    if kind == "attack":
        targets = min(2.5, 1.0 + 0.15 * (max(int(m.get("max_targets", 1)), 1) - 1))
        rng = 1.0 + max(float(m.get("range", 0)), float(m.get("radius", 0))) / 40.0
        hits = 1.0
        cnt = int(b.get("count", 1))
        if cnt > 1 and b.get("reset_immunity", False):
            cap = int(b.get("max_hits_per_target", 0))
            hits = min(cnt, cap) if cap > 0 else float(cnt)
        hits *= max(int(b.get("combo_hits", 1)), 1)
        if bt == "arcaneguilds:form" and b.get("persist", False) and float(b.get("melee_damage", 0)) > 0:
            hits = max(hits, 2.0)
        iv = int(b.get("interval_ticks", 0))
        dur = int(b.get("duration_ticks", 0))
        if iv > 0 and dur > 0:
            hits *= max(1.0, dur / iv)
        base = max(float(m.get("damage", 0)), float(b.get("melee_damage", 0)))
        gen_mult = 1.0
        if base > 0 and school and school.get("lost_magic") and school.get("lost", {}).get("family") == "dragon" and 1 in school.get("lost", {}).get("generations", []):
            gen_mult = 1.1
        dmg = 10.0 if base <= 0 else (base * hits + float(b.get("follow_up_damage", 0))) * gen_mult
        val = dmg * targets * rng
        pure_ctrl = base <= 0
    elif kind == "defense":
        sec = int(b.get("duration_ticks", 0)) / 20.0 if int(b.get("duration_ticks", 0)) > 0 else 3.0
        prot = 0.0
        if bt in ("arcaneguilds:wall", "arcaneguilds:shield"):
            hits = int(b.get("hits", 0))
            blocked = (hits if hits > 0 else 3) * 12.0
            size = max(1.0, max(float(m.get("radius", 0)) * 2.0, float(b.get("width", 0)))) / 2.0
            prot += blocked * max(size, 1.0) * 1.5
        cuts = float(b.get("melee_cut", 0)) + float(b.get("projectile_cut", 0)) + float(b.get("spell_cut", 0)) + float(b.get("other_cut", 0))
        cuts += 4.0 * min(1.0, max(0.0, float(b.get("damage_reduction", 0))))
        prot += cuts * 100.0 * sec / 10.0
        if float(b.get("mana_regen_bonus", 0)) > 0:
            prot += 5.0 * sec * int(m.get("max_targets", 0)) * (float(b.get("mana_regen_bonus", 0)) + 0.5 * float(b.get("mana_discount", 0)))
        plates = int(b.get("plates", 0))
        if plates > 0:
            prot += plates * 12.0 * 1.5
        if b.get("swap_ally", False):
            prot = max(prot, 20.0) + 12.0 * 2.0
        if b.get("dodge", False):
            prot += 12.0 * (2.9 if int(b.get("dodge_tier", 1)) >= 2 else 1.5)
        val = max(prot, 20.0) * 0.55
        pure_ctrl = False
    else:  # transform
        form_id = m.get("form")
        spells = sum(
            1 for om in all_moves.values()
            if om.get("behavior", {}).get("form_only", False)
            and not om.get("behavior", {}).get("item", False)
            and form_id is not None and om.get("form") == form_id
        ) if b.get("full", False) and form_id else 0
        tv = (
            1.0
            + max(0.0, float(b.get("melee_bonus", 1.0)) - 1.0)
            + float(b.get("melee_damage", 0)) / 20.0
            + (float(b.get("melee_cut", 0)) + float(b.get("other_cut", 0))) / 2.0
            + (0.3 if b.get("wings", False) else 0.0)
            + 0.2 * spells
        )
        val = tv * 15.0
        pure_ctrl = False

    drain = float(b.get("drain_per_sec", 0))
    price = max(max(drain, cost), 1.0) if kind == "transform" else cost * cd
    gain = u if pure_ctrl else 1.0 + u
    return max(val * max(gain, 0.05) / (price * wu), 1e-4)


def max_reach(m: dict) -> float:
    b = m.get("behavior", {})
    bt = b.get("type", "")
    rng = float(m.get("range", 0))
    if rng > 0:
        aimed = (
            bt.endswith("rain")
            or bt.endswith("delayed_burst")
            or (bt.endswith("summon") and b.get("kind", "single_shot") == "wave" and max(float(m.get("radius", 0)), float(b.get("area_radius", 0))) > 0)
            or (bt.endswith("burst") and (b.get("aimed_ground", False) or b.get("aimed_lane_spot", False)))
        )
        if aimed:
            ar = max(float(m.get("radius", 0)), float(b.get("area_radius", 0)))
            return min(24.0, 2.0 * math.floor((26.0 - 3.0 * ar) / 2.0))
    if m.get("form") and "rifle" in m["form"]:
        return 32.0
    if m.get("school") == "arcaneguilds:guns_magic":
        return 28.0
    return 24.0


def main() -> None:
    from spell_audit_fixes import apply_spell_fix

    # 1. Weapons tuning
    weapons = load_json(WEAPONS_PATH)
    weapons["kinds"]["sword"]["rate"] = 1.55
    weapons["kinds"]["spear"]["rate"] = 1.6
    weapons["kinds"]["axe"]["rate"] = 1.1
    weapons["kinds"]["hammer"]["rate"] = 0.9
    weapons["kinds"]["pistol"]["rate"] = 2.5
    weapons["kinds"]["pistol"]["mana"] = 2
    weapons["kinds"]["rifle"]["rate"] = 0.9
    weapons["kinds"]["rifle"]["mana"] = 2
    save_json(WEAPONS_PATH, weapons)

    schools = {}
    for sp in sorted(SCHOOLS_DIR.glob("*.json")):
        schools[f"arcaneguilds:{sp.stem}"] = load_json(sp)

    moves = {}
    for mp in sorted(MOVES_DIR.glob("*.json")):
        moves[f"arcaneguilds:{mp.stem}"] = load_json(mp)

    def patch(slug: str, top: dict | None = None, beh: dict | None = None, remove_beh: list[str] | None = None) -> None:
        m = moves[f"arcaneguilds:{slug}"]
        if top:
            m.update(top)
        b = m.setdefault("behavior", {})
        if beh:
            b.update(beh)
        if remove_beh:
            for k in remove_beh:
                b.pop(k, None)

    # 2. Specific handcrafted fixes for Phase 1/2/3/3.12b non-item moves & volleys & Weapon Arts
    # Flagged too strong:
    patch("rock_avalanche", {"damage": 14, "cost": 11, "cooldown_ticks": 30}, {"pin": False, "slow_ticks": 40})
    patch("storm_bringer", {"damage": 14, "cost": 12, "cooldown_ticks": 30, "range": 22})
    patch("water_lock", {"cost": 10, "cast": {"type": "instant", "windup_ticks": 6}, "range": 20}, {"slow_players_ticks": 60})
    patch("ice_make_snow_dragon", {"damage": 10, "cost": 10, "cooldown_ticks": 20, "cast": {"type": "instant", "windup_ticks": 10}, "range": 18, "max_targets": 4}, {"slow_ticks": 20})
    patch("water_slicer", {"damage": 10, "cost": 10, "cast": {"type": "instant", "windup_ticks": 6}, "range": 16, "max_targets": 4})
    patch("high_speed_rush", {"damage": 10, "cost": 10, "cast": {"type": "instant", "windup_ticks": 10}, "range": 14, "max_targets": 5})

    # Flagged too weak:
    patch("sensory_link", {"damage": 3, "cost": 8, "cast": {"type": "instant", "windup_ticks": 5}, "range": 20}, {"duration_ticks": 60, "interval_ticks": 20, "slow_ticks": 40, "reset_immunity": True})
    patch("darkness_stream", {"damage": 12, "cost": 9, "cast": {"type": "instant", "windup_ticks": 6}, "range": 22}, {"slow_ticks": 30})

    # Starters:
    patch("altairis", {"cast": {"type": "instant", "windup_ticks": 6}})
    patch("animal_soul_cat", {"cast": {"type": "instant", "windup_ticks": 4}, "range": 14})
    patch("black_wing_moon_flash", {"cooldown_ticks": 20, "cost": 10, "cast": {"type": "instant", "windup_ticks": 6}, "range": 12}, remove_beh=["long_cooldown"])
    patch("dark_ecriture_pain", {"cast": {"type": "instant", "windup_ticks": 5}}, {"slow_ticks": 20})
    patch("direct_line", {"damage": 14, "cost": 8, "cast": {"type": "instant", "windup_ticks": 3}, "range": 24}, {"armor_piercing": True, "slow_ticks": 30})
    patch("direct_line_rescue", {"cost": 8, "cast": {"type": "instant", "windup_ticks": 4}}, {"self_effects": "resistance:80:1"})
    patch("direct_line_drop", {"damage": 16, "cost": 8, "cast": {"type": "instant", "windup_ticks": 4}, "range": 24}, {"stun_ticks": 10, "slow_ticks": 40})
    patch("direct_line_recall", {"cost": 6, "cast": {"type": "instant", "windup_ticks": 4}}, {"self_effects": "speed:60:1,resistance:60:0"})
    patch("evil_explosion", {"damage": 11, "cost": 10, "cast": {"type": "instant", "windup_ticks": 8}, "range": 14, "max_targets": 5})
    patch("giant_fist", {"damage": 12, "cost": 8, "cast": {"type": "instant", "windup_ticks": 4}, "range": 14})
    patch("ground_shattering_wave", {"cost": 8, "cast": {"type": "instant", "windup_ticks": 4}}, {"knockback": 0.4})
    patch("heavens_wheel_blumenblatt", {"damage": 11, "cooldown_ticks": 20, "cost": 10, "cast": {"type": "instant", "windup_ticks": 10}, "range": 14, "max_targets": 6}, remove_beh=["long_cooldown"])
    patch("ice_make_eagle", {"cost": 10, "cast": {"type": "instant", "windup_ticks": 8}}, {"slow_ticks": 20})
    patch("open_gate_leo", {"cost": 8, "cast": {"type": "instant", "windup_ticks": 4}})
    patch("solid_script_fire", {"cost": 8, "cast": {"type": "instant", "windup_ticks": 8}, "range": 24}, {"burn_ticks": 60})
    patch("soul_extinctor", {"cooldown_ticks": 20, "cost": 9, "cast": {"type": "instant", "windup_ticks": 10}}, {"slow_ticks": 20}, remove_beh=["long_cooldown"])
    patch("thunder_palace", {"cost": 10, "cast": {"type": "instant", "windup_ticks": 8}, "max_targets": 5})
    patch("thunderbolts_fate", {"damage": 12, "cost": 10, "cast": {"type": "instant", "windup_ticks": 14}})
    patch("tornado_shot", {"cost": 10, "cast": {"type": "instant", "windup_ticks": 10}, "range": 24, "max_targets": 4})
    patch("undrawn_slice_kata", {"cost": 8, "cast": {"type": "instant", "windup_ticks": 4}, "range": 18})
    patch("yuri_lightning_magic", {"damage": 10, "cost": 8, "cast": {"type": "instant", "windup_ticks": 6}, "range": 24}, {"slow_ticks": 10})

    # Starter defenses:
    patch("iron_rock_wall", {"cost": 10, "cast": {"type": "charge", "windup_ticks": 20}})
    patch("solid_script_guard", {"cost": 10, "cast": {"type": "charge", "windup_ticks": 20}})
    patch("x_formation", {"cost": 10, "cast": {"type": "charge", "windup_ticks": 20}})
    patch("storm_mail", {"cost": 8})
    patch("dark_ecriture_reflection", {"cost": 8}, {"self_effects": "resistance:60:1,speed:60:0"})

    # Non-item pools & forms:
    patch("beast_arm_black_bull", {"damage": 14, "cost": 8, "cast": {"type": "instant", "windup_ticks": 4}, "range": 10})
    patch("beast_soul_lizardman", {"cost": 10, "cast": {"type": "instant", "windup_ticks": 14}}, {"melee_cut": 0.5, "other_cut": 0.75, "thorns": 2.0})
    patch("blue_fire", {"damage": 11, "cost": 9, "cast": {"type": "instant", "windup_ticks": 7}})
    patch("dark_ecriture_fear", {"damage": 3, "cost": 10, "cast": {"type": "instant", "windup_ticks": 8}}, {"duration_ticks": 45, "interval_ticks": 15})
    patch("flight_kata", {"damage": 13, "cost": 8, "cast": {"type": "instant", "windup_ticks": 6}, "range": 14})
    patch("giant_grip", {"damage": 10, "cost": 8, "cast": {"type": "instant", "windup_ticks": 5}, "range": 12})
    patch("heavens_wheel_pentagram_sword", {"damage": 16, "cost": 8, "cooldown_ticks": 20, "cast": {"type": "instant", "windup_ticks": 6}, "range": 14})
    patch("high_speed_kick_barrage", {"damage": 14, "cost": 8, "cast": {"type": "instant", "windup_ticks": 5}, "range": 10})
    patch("human_possession", {"damage": 4, "cost": 8, "cast": {"type": "instant", "windup_ticks": 5}}, {"duration_ticks": 40, "interval_ticks": 20, "pin": True, "slow_ticks": 20})
    patch("ice_make_lance", {"damage": 11, "cost": 9, "cast": {"type": "instant", "windup_ticks": 6}})
    patch("lightning_body", {"damage": 7, "cost": 8, "cast": {"type": "instant", "windup_ticks": 5}, "range": 14, "max_targets": 4})
    patch("lightning_magic_chain_bolt", {"damage": 10, "cost": 9, "cast": {"type": "instant", "windup_ticks": 5}})
    patch("magic_wind_palm", {"damage": 10, "cost": 9, "cast": {"type": "instant", "windup_ticks": 5}})
    patch("maguilty_lash", {"damage": 13, "cost": 8, "cast": {"type": "instant", "windup_ticks": 5}})
    patch("open_gate_taurus", {"damage": 11, "cost": 11, "cast": {"type": "instant", "windup_ticks": 8}, "max_targets": 5})
    patch("pleiades", {"damage": 11, "cost": 10, "cast": {"type": "instant", "windup_ticks": 8}})
    patch("rainbow_fire_stink_flame", {"cost": 10, "cast": {"type": "instant", "windup_ticks": 6}})
    patch("solid_script_storm", {"damage": 10, "cost": 11, "cast": {"type": "instant", "windup_ticks": 8}})
    patch("spark_shot", {"damage": 11, "cost": 10, "cast": {"type": "instant", "windup_ticks": 8}})
    patch("the_prayers_fountain", {"damage": 12, "cost": 11, "cast": {"type": "instant", "windup_ticks": 8}})
    patch("water_nebula", {"damage": 12, "cost": 11, "cast": {"type": "instant", "windup_ticks": 8}})
    patch("mist_veil", {"cost": 10})
    patch("meteor", {"cost": 11}, {"duration_ticks": 80})

    # Volleys (AoE wide-spread stays 1 hit per target):
    patch("card_storm", {"damage": 8, "cost": 10, "cooldown_ticks": 20})
    patch("revolvers_ricochet", {"damage": 9, "cost": 10, "cooldown_ticks": 20})
    patch("heavens_wheel_circle_sword", {"damage": 12, "cost": 10, "cooldown_ticks": 24, "range": 18})
    patch("heavens_wheel_sword_storm", {"damage": 12, "cost": 11, "cooldown_ticks": 26, "range": 18})

    # Full forms & form moves (3.12b + Beast + Demon):
    patch("beast_soul_charge", {"damage": 13, "cost": 13, "cooldown_ticks": 24, "cast": {"type": "instant", "windup_ticks": 10}, "max_targets": 5})
    patch("beast_soul_rampage", {"damage": 22, "cost": 10, "cooldown_ticks": 20, "cast": {"type": "instant", "windup_ticks": 6}})
    patch("beast_soul_roar", {"damage": 7, "cost": 12, "cooldown_ticks": 20, "cast": {"type": "instant", "windup_ticks": 8}})
    patch("beast_soul_iron_hide", {"cost": 14, "cooldown_ticks": 28})
    patch("demon_grip", {"damage": 6, "cost": 10, "cooldown_ticks": 20, "cast": {"type": "instant", "windup_ticks": 5}}, {"duration_ticks": 40, "interval_ticks": 20})
    patch("animal_soul_harpy", {"cost": 12})
    patch("satan_soul_full", {"cost": 15}, {"melee_bonus": 1.3})

    # Dark Ecriture: Darkness + Astral Body full form spells
    patch("dark_ecriture_death", {"damage": 18, "cost": 10, "cooldown_ticks": 20, "cast": {"type": "instant", "windup_ticks": 6}})
    patch("dark_ecriture_destruction", {"damage": 15, "cost": 10, "cooldown_ticks": 20, "cast": {"type": "instant", "windup_ticks": 7}})
    patch("dark_ecriture_doom", {"damage": 13, "cost": 11, "cooldown_ticks": 24, "cast": {"type": "instant", "windup_ticks": 8}})
    patch("dark_ecriture_absolute_shadow", {"cost": 10, "cooldown_ticks": 20}, {"damage_reduction": 0.40})
    patch("heavenly_body_abyss_break", {"damage": 14, "cost": 12, "cooldown_ticks": 24, "cast": {"type": "instant", "windup_ticks": 8}})
    patch("heavenly_body_bind_snake", {"damage": 8, "cost": 10, "cooldown_ticks": 24, "cast": {"type": "instant", "windup_ticks": 6}}, {"duration_ticks": 40, "interval_ticks": 20})
    patch("heavenly_body_jiu_leixing", {"damage": 4.5, "cost": 10, "cooldown_ticks": 20, "cast": {"type": "instant", "windup_ticks": 6}})
    patch("heavenly_body_sema", {"damage": 16, "cost": 11, "cooldown_ticks": 24, "cast": {"type": "instant", "windup_ticks": 8}})

    # Weapon Arts (keep 15 Mana & 120t cooldown per Step38bRulesTest):
    patch("weapon_charged_shot", {"damage": 17})
    patch("weapon_cleave", {"damage": 18})
    patch("weapon_dash_slash", {"damage": 17})
    patch("weapon_fan_shot", {"damage": 13})
    patch("weapon_lunge", {"damage": 17, "cast": {"type": "instant", "windup_ticks": 4}})
    patch("weapon_slam", {"damage": 14})

    # Lost Magic outliers with 1st-gen +10% counted:
    patch("fire_dragons_iron_fist", {"damage": 15, "cost": 8, "cast": {"type": "instant", "windup_ticks": 6}})
    patch("sky_dragons_wing_attack", {"damage": 10, "cost": 9, "cast": {"type": "instant", "windup_ticks": 8}})
    patch("crash", {"cast": {"type": "instant", "windup_ticks": 5}})
    patch("memory_copy", {"cast": {"type": "instant", "windup_ticks": 5}})
    patch("iron_maiden", {"damage": 7})

    # Make every Take Over full form (48 souls) match ~40 disp cleanly instead of 36
    for mid, m in moves.items():
        mb = m.get("behavior", {})
        if mb.get("type") == "arcaneguilds:form" and mb.get("full", False) and mid.endswith("_full") and mid not in ("arcaneguilds:satan_soul_full", "arcaneguilds:beast_soul_full"):
            if m.get("cast", {}).get("windup_ticks", 14) > 8:
                m["cast"]["windup_ticks"] = 8

    # Map every item move to its rarity tier and balance cleanly within ±10% of climbing targets
    item_moves: list[tuple[str, str]] = []
    for school_id, sd in schools.items():
        for entry in sd.get("arsenal", []):
            tier = f"item_{entry['rarity'].lower()}"
            eid = entry["id"]
            form_id = entry.get("form", "")
            for mid, m in moves.items():
                mb = m.get("behavior", {})
                if mb.get("weapon_art", False):
                    continue
                is_item_spell = mb.get("item", False) and mb.get("form_only", False) and m.get("form") == eid
                is_partial_soul = bool(entry.get("full_form")) and form_id == mid
                is_listed = mid in entry.get("moves", []) or mid in entry.get("full_moves", [])
                if is_item_spell or is_partial_soul or is_listed:
                    item_moves.append((mid, tier))

    seen_item = set()
    for mid, tier in sorted(set(item_moves)):
        if mid in seen_item or mid in (
            "arcaneguilds:card_storm",
            "arcaneguilds:revolvers_ricochet",
            "arcaneguilds:heavens_wheel_sword_storm",
        ):
            continue
        seen_item.add(mid)
        m = moves[mid]
        school = schools.get(m.get("school", ""))
        b = m.setdefault("behavior", {})
        bt = b.get("type", "")
        kind = move_kind(m)
        rar_idx = ["item_common", "item_uncommon", "item_rare", "item_epic", "item_legendary"].index(tier)

        if kind == "attack":
            target = RARITY_ATK_TARGET[tier]
            lo, hi = target * 0.90, target * 1.10
            # Normalize cadence cleanly so rarer items feel sharper & hit harder
            if m.get("cooldown_ticks", 20) > 35:
                m["cooldown_ticks"] = 25 if bt != "arcaneguilds:rain" else 30
            if m.get("cooldown_ticks", 20) < 20:
                m["cooldown_ticks"] = 20
            m["cost"] = max(7, min(11, 8 + (rar_idx // 2)))
            cur = score_move(m, school, moves)
            if cur < lo or cur > hi:
                # Adjust cost/cd first if windup is high, keep WallSizes/persist intact
                wu = m.get("cast", {}).get("windup_ticks", 6)
                if wu > 10 and not m.get("cast", {}).get("type") == "charge":
                    m["cast"]["windup_ticks"] = 8
                # Pick best cost + cooldown_ticks + damage combo around rarity power
                best_diff = 1e9
                best_cfg = None
                cur_base = float(b.get("melee_damage", m.get("damage", 10))) if bt == "arcaneguilds:form" else float(m.get("damage", 10))
                if cur_base <= 0:
                    # zero-dmg control move: scale cooldown / cost / slow
                    for cd in (20, 24, 30):
                        for cst in (7, 8, 9, 10, 11):
                            m["cooldown_ticks"] = cd
                            m["cost"] = cst
                            sc = score_move(m, school, moves)
                            if abs(sc - target) < best_diff:
                                best_diff = abs(sc - target)
                                best_cfg = (cur_base, cd, cst, m.get("range", 0))
                else:
                    dmg_lo = max(3.0, cur_base * 0.5) if cur_base <= 6 else (7.0 + rar_idx)
                    dmg_hi = cur_base * 2.5
                    # Generate clean 0.5-step or int candidate damages
                    dmg_candidates = sorted({round(x * 0.5, 1) for x in range(int(dmg_lo * 2), int(dmg_hi * 2) + 1)})
                    cd_candidates = [20, 25, 30] if m.get("cooldown_ticks", 20) <= 30 else [25, 30, 35]
                    if mid.endswith("_partial") or m.get("cooldown_ticks") == 20:
                        cd_candidates = [20, 25]
                    cost_candidates = [7, 8, 9, 10, 11]
                    for dmg in dmg_candidates:
                        for cd in cd_candidates:
                            for cst in cost_candidates:
                                m["damage"] = int(dmg) if dmg == int(dmg) else dmg
                                if bt == "arcaneguilds:form" and b.get("melee_damage", 0) > 0:
                                    b["melee_damage"] = float(dmg)
                                m["cooldown_ticks"] = cd
                                m["cost"] = cst
                                sc = score_move(m, school, moves)
                                diff = abs(sc - target) / target + 0.005 * abs(cd - 25) / 10.0 + 0.004 * abs(cst - (8 + rar_idx // 2))
                                if diff < best_diff:
                                    best_diff = diff
                                    best_cfg = (dmg, cd, cst, m.get("range", 0))
                    # Ensure range still obeys SpellReach
                if best_cfg:
                    dmg, cd, cst, _ = best_cfg
                    if cur_base > 0:
                        m["damage"] = int(dmg) if dmg == int(dmg) else dmg
                        if bt == "arcaneguilds:form" and b.get("melee_damage", 0) > 0:
                            b["melee_damage"] = float(dmg)
                    m["cooldown_ticks"] = cd
                    m["cost"] = cst
                # Fine check for pure control item moves (e.g. crux_search)
                if cur_base <= 0 and score_move(m, school, moves) < lo:
                    # Zero-damage aura/search: add minor damage or bump slow/stun utility within identity
                    m["damage"] = 6 + rar_idx
                    for cd in (20, 25, 30):
                        for cst in (7, 8, 9, 10):
                            m["cooldown_ticks"] = cd
                            m["cost"] = cst
                            if lo <= score_move(m, school, moves) <= hi:
                                break
                        else:
                            continue
                        break

        elif kind == "defense":
            target = RARITY_DEF_TARGET[tier]
            lo, hi = target * 0.90, target * 1.10
            if bt in ("arcaneguilds:wall", "arcaneguilds:shield"):
                # Keep WallSizesTest intact: charge=true, windup=16, radius=1.6, no life_ticks/reach/half_height
                best_diff = 1e9
                best_cfg = None
                hit_opts = [0, 2, 3] if int(b.get("hits", 0)) == 0 else [1, 2, 3]
                for hits in hit_opts:
                    for cd in (20, 25, 30, 35, 40, 45):
                        for cst in (7, 8, 9, 10, 11):
                            b["hits"] = hits
                            m["cooldown_ticks"] = cd
                            m["cost"] = cst
                            sc = score_move(m, school, moves)
                            diff = abs(sc - target) / target + 0.002 * abs(cst - 9)
                            if diff < best_diff:
                                best_diff = diff
                                best_cfg = (hits, cd, cst)
                b["hits"], m["cooldown_ticks"], m["cost"] = best_cfg
            else:
                # Aura or non-wall defense: scale duration/reduction/cooldown fairly
                b["duration_ticks"] = 60
                if float(b.get("damage_reduction", 0)) == 0 and float(b.get("melee_cut", 0)) == 0 and float(b.get("projectile_cut", 0)) == 0 and float(b.get("spell_cut", 0)) == 0:
                    b["damage_reduction"] = round(0.18 + 0.03 * rar_idx, 2)
                best_diff = 1e9
                best_cfg = None
                has_dr = "damage_reduction" in b
                dr_opts = [round(0.05 + 0.03 * i, 2) for i in range(18)] if has_dr else [0.0]
                scale_cuts = (not has_dr) and (
                    float(b.get("melee_cut", 0)) > 0 or float(b.get("projectile_cut", 0)) > 0
                    or float(b.get("spell_cut", 0)) > 0 or float(b.get("other_cut", 0)) > 0
                )
                extra_dr_opts = dr_opts if has_dr else ([round(0.05 * i, 2) for i in range(8)] if scale_cuts else [0.0])
                for dr in extra_dr_opts:
                    if has_dr or dr > 0:
                        b["damage_reduction"] = dr
                    for cd in (20, 24, 30, 35, 40):
                        for cst in (7, 8, 9, 10, 11):
                            m["cooldown_ticks"] = cd
                            m["cost"] = cst
                            sc = score_move(m, school, moves)
                            diff = abs(sc - target) / target + 0.003 * abs(cd - 30) / 10.0
                            if diff < best_diff:
                                best_diff = diff
                                best_cfg = (dr, cd, cst)
                if has_dr or best_cfg[0] > 0:
                    b["damage_reduction"] = best_cfg[0]
                else:
                    b.pop("damage_reduction", None)
                m["cooldown_ticks"], m["cost"] = best_cfg[1], best_cfg[2]

    # Clamp all ranges to SpellReach.maxReach
    for mid, m in moves.items():
        mr = max_reach(m)
        if float(m.get("range", 0)) > mr:
            m["range"] = int(mr) if mr == int(mr) else mr

    # Save all moves
    active_bands = load_json(BALANCE_PATH)["bands"]
    for mid, m in moves.items():
        slug = mid.split(":", 1)[1]
        apply_spell_fix(slug, m, schools[m["school"]], active_bands)
        save_json(MOVES_DIR / f"{slug}.json", m)

    # 4. Calibrate & write balance.json cleanly
    # Weapon bands from updated weapons.json:
    rar_mults = weapons["rarities"]
    weapon_rows = defaultdict_list = {}
    for rar, mult in rar_mults.items():
        wscores = []
        for k, atk in weapons["kinds"].items():
            cd = max(1, round(20.0 / float(atk["rate"])))
            ws = float(atk["damage"]) * float(mult) * (20.0 / cd) * (1.0 + float(atk["reach"]) / 40.0) / max(1.0, float(atk["mana"]))
            wscores.append(ws)
        TIER_TARGETS[f"item_{rar}.weapon"] = statistics.median(wscores)

    # Recompute exact any.* medians across all authored moves
    all_rows_by_key = {"any.attack": [], "any.defense": [], "any.transform": [], "any.weapon": []}
    for mid, m in sorted(moves.items()):
        school = schools.get(m.get("school", ""))
        sc = score_move(m, school, moves)
        k = move_kind(m)
        all_rows_by_key[f"any.{k}"].append(sc)
    for rar in rar_mults:
        all_rows_by_key["any.weapon"].append(TIER_TARGETS[f"item_{rar}.weapon"])

    bands_out = {
        "tolerance": 0.15,
        "bands": {k: {"mid": v} for k, v in sorted({
            **{k: statistics.median(v) for k, v in all_rows_by_key.items()},
            **TIER_TARGETS,
        }.items())},
        "ignore": [
            "arcaneguilds:direct_line",
            "arcaneguilds:homing_shot",
        ],
    }
    save_json(BALANCE_PATH, bands_out)

    # Summary check
    out_of_band = []
    for mid, m in sorted(moves.items()):
        school = schools.get(m.get("school", ""))
        mb = m.get("behavior", {})
        tier = None
        if school:
            for e in school.get("arsenal", []):
                if not mb.get("weapon_art", False) and (
                    (mb.get("item", False) and mb.get("form_only", False) and m.get("form") == e["id"])
                    or (bool(e.get("full_form")) and e.get("form") == mid)
                    or mid in e.get("moves", []) or mid in e.get("full_moves", [])
                ):
                    tier = f"item_{e['rarity'].lower()}"
                    break
        if tier is None:
            if mb.get("weapon_art", False):
                tier = "weapon_art"
            elif mb.get("form_only", False) or mb.get("full", False):
                tier = "form"
            elif m.get("school") == "arcaneguilds:raid" or mid.startswith("arcaneguilds:raid_"):
                tier = "raid"
            else:
                starter = school and mid in school.get("starter_moves", [])
                tier = "starter" if starter else "pool"
                if school and school.get("lost_magic"):
                    tier = f"lost_{tier}"
        # Check raid prefix from school/file
        if mid.startswith("arcaneguilds:raid_"):
            tier = "raid"
        k = move_kind(m)
        band_mid = bands_out["bands"].get(f"{tier}.{k}", bands_out["bands"][f"any.{k}"])["mid"]
        sc = score_move(m, school, moves)
        if sc < band_mid * 0.85 or sc > band_mid * 1.15:
            out_of_band.append((mid, f"{tier}.{k}", round(sc * 20, 1), round(band_mid * 20, 1), round((sc - band_mid) / band_mid * 100, 1)))
    print(f"Total moves checked={len(moves)}, python out_of_band={len(out_of_band)}")
    for row in out_of_band[:30]:
        print("  OUT:", row)


if __name__ == "__main__":
    main()
