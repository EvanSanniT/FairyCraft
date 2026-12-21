#!/usr/bin/env python3
"""Phase 4 Part 6 (Evan, Dec 21 2026): Slayer moves behave like the show.

Iron Fist is a real punch (lunge + fist), Wing Attack is a wide sweep of both arms,
Brilliant Flame is a big thrown fireball, Crushing Fang is a wide claw swipe and
Sword Horn is a launching headbutt. Each changed move gets its own look preset (its own id), drawn by client/fx/SlayerShapes.java.

`apply_slayer_fix` is called from spell_audit_fixes.apply_spell_fix, so every
generator keeps these changes; `main()` patches the shipped JSON in place.
"""
from __future__ import annotations

import json
from pathlib import Path

NS = "arcaneguilds:"
MOVES = Path(__file__).resolve().parents[2] / "common/src/main/resources/data/arcaneguilds/magic/moves"

# Behaviour keys that belong to the old shape and would mean nothing (or the wrong thing) after the swap.
SHAPE_KEYS = {"kind", "width", "centered_on_caster", "area_radius", "half_angle_deg", "speed",
              "stop_offset", "launch_y", "rush_speed", "pierce", "duration_ticks", "vertical_push",
              "projectile_blast_radius", "knockback", "clash_roar", "spike_radius", "spike_height"}

PUNCH = {  # lunge about 3 blocks, hit what's in front hard
    "fire_dragons_iron_fist", "lightning_dragons_iron_fist", "white_dragons_iron_fist",
    "crimson_lotus_fire_dragons_fist", "ice_devils_zeroth_destruction_fist", "lightning_dragons_breakdown_fist",
}
WING = {  # both arms sweep the element out to the sides
    "fire_dragons_wing_attack", "sky_dragons_wing_attack", "white_shadow_dragons_twilight_wing",
}
BRILLIANT = {"pool_b_fire_dragons_brilliant_flame", "lightning_flame_dragons_brilliant_flame"}
FANG = {"fire_dragons_crushing_fang", "sky_dragons_crushing_fang"}  # wide claw swipe of the hands
HORN = {"fire_dragons_sword_horn", "poison_dragons_sharp_horn"}  # headbutt charge that throws the target up
# Part 6 canon pass: every Roar is a breath cone from the mouth, like Fire Dragon's Roar.
# Sky Dragon's Roar was a dash; the others were point-blank fist strikes. They keep their element and
# effects and use the shared roar look (dragon_roar preset, own seal and tint).
ROAR = {
    "sky_dragons_roar", "shadow_dragons_hollow_roar", "item_lightning_dragon_slayer_thundercoil_roar",
    "item_shadow_dragon_slayer_lightless_roar", "item_white_dragon_slayer_full_spectrum_roar",
}

# Form-only item spells must keep their own preset id (Step215RulesTest); ItemLooks49 points these at the roar look.
ROAR_LOOK_ITEMS = {s for s in ROAR if s.startswith("item_")}

CHANGED = PUNCH | WING | BRILLIANT | FANG | HORN | ROAR
# Evan approved this look (Dec 20: Step41Shapes.crackle lightning on Brilliant Flame); keep it.
KEEP_LOOK = {"lightning_flame_dragons_brilliant_flame"} | ROAR


def _keep(beh: dict) -> dict:
    """Effects (burn, stun, ladder tags...) survive; shape-only keys go."""
    return {k: v for k, v in beh.items() if k not in SHAPE_KEYS and k != "type"}


def _set(move: dict, behavior: str, shape: str, role: str, rng: float, radius: float, targets: int,
         params: dict) -> None:
    move["behavior"] = {"type": NS + behavior, **params, **_keep(move["behavior"])}
    move["shape"] = shape
    move["role"] = role
    move["range"] = rng
    move["radius"] = radius
    move["max_targets"] = targets


def apply_slayer_fix(slug: str, move: dict) -> None:
    if slug in CHANGED and slug not in KEEP_LOOK:
        # Own look per move (client/fx/SlayerShapes.java registers one preset per move id).
        move.setdefault("fx", {})["preset"] = NS + slug
    if slug in PUNCH:
        _set(move, "dash", "strike", "single_target", 4.5, 0, 1,
             {"width": 0.95, "stop_offset": 1.1, "knockback": 1.1, "launch_y": 0.2, "duration_ticks": 10})
    elif slug in WING:
        _set(move, "cone", "cone", "aoe", 8, 3, 6,
             {"half_angle_deg": 75, "duration_ticks": 14, "knockback": 0.8, "vertical_push": 0.15})
    elif slug in BRILLIANT:
        _set(move, "projectile", "bolt", "aoe", 10, 5, 8,
             {"speed": 1.3, "width": 0.7, "projectile_blast_radius": 5, "knockback": 0.6})
        move["cast"]["windup_ticks"] = max(move["cast"].get("windup_ticks", 0), 12)
    elif slug in FANG:
        _set(move, "cone", "cone", "aoe", 5, 2, 4,
             {"half_angle_deg": 50, "duration_ticks": 10, "knockback": 0.5, "vertical_push": 0.1})
    elif slug in ROAR:
        move.setdefault("fx", {})["preset"] = NS + (slug if slug in ROAR_LOOK_ITEMS else "dragon_roar")
        # Big single hits spread over a cone: damage drops to the Roar line (Fire Dragon's Roar deals 8).
        move["damage"] = min(move["damage"], 11)
        _set(move, "cone", "cone", "aoe", 12, 3, 4,
             {"half_angle_deg": 24, "duration_ticks": 16, "knockback": 0.25, "vertical_push": 0.1})
        move["cast"]["windup_ticks"] = max(move["cast"].get("windup_ticks", 0), 10)
    elif slug in HORN:
        _set(move, "dash", "strike", "single_target", max(move.get("range", 6), 6), 0, 1,
             {"width": 0.9, "stop_offset": 1.0, "knockback": 1.3, "launch_y": 0.45, "duration_ticks": 12})


def main() -> None:
    # Through the audit hook, so reach and the balance band are refit (cost/cooldown, damage kept).
    from spell_audit_fixes import apply_spell_fix
    for slug in sorted(CHANGED):
        p = MOVES / f"{slug}.json"
        move = json.loads(p.read_text(encoding="utf-8"))
        apply_spell_fix(slug, move)
        p.write_text(json.dumps(move, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        print("patched", slug)


if __name__ == "__main__":
    main()
