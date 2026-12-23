#!/usr/bin/env python3
"""Join the bundled spell catalog and an optional release-playtest TSV into a review CSV."""
from __future__ import annotations

import argparse
import ast
import csv
import itertools
import re
import sys
from collections import Counter, defaultdict
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "data"))
from balance313 import MAGIC_DIR, ROOT, load_json, max_reach, move_kind, score_move

KIT = ROOT / "common/src/main/java/com/arcaneguilds/magic/kit"
OUTPUT = ROOT / "docs/magic/audit/spells.csv"
NS = "arcaneguilds:"
NUMBERS = ("damage", "cost", "cooldown_ticks", "range", "radius")
LIVE = ("cast_ok", "hit", "damage_dealt", "effects_applied", "blocks_changed", "live_note")
FIELDS = ("id", "school", "title", "behaviour_type", "shape", "element", *NUMBERS,
          "look_preset", "base_look", "look_owner", "power_band", "power_score", "reach_limit",
          "job", "near_copies", *LIVE, "damage_delta", "FLAGS")

# Multi-element schools use focus-, form- or canon-specific elements. Fixed schools
# have a single standard element, with the explicit alternate affinities below.
ELEMENTS = {
    "arc_of_embodiment": "arcane", "arc_of_time": "time", "crash": "arcane",
    "earth": "earth", "fire": "fire", "fire_dragon_slayer": "fire fire_lightning",
    "fire_god_slayer": "fire", "gravity_sword": "physical gravity",
    "high_speed": "speed physical", "ice_devil_slayer": "ice", "ice_make": "ice",
    "dynamic_ice_make": "ice", "iron_dragon_slayer": "iron iron_shadow",
    "lightning": "lightning", "lightning_dragon_slayer": "lightning",
    "lightning_god_slayer": "lightning", "poison_dragon_slayer": "poison",
    "script_magic": "dark script", "seith_magic": "dark",
    "sensory_link": "arcane light", "shadow_dragon_slayer": "dark light",
    "sky_dragon_slayer": "wind", "sky_god_slayer": "wind", "teleport": "spatial",
    "titan": "physical", "water": "water", "white_dragon_slayer": "light", "wind": "wind",
    "heavenly_body": "celestial light", "edolas_staves": "arcane",
}
# These titles use the word in a different sense or have a specific canon mechanic.
NAME_EXCEPTIONS = {
    "purple_rain": "Canon volley of purple flame bullets",
    "five_layered_sacred_song": "Canon offensive layered-circle beam",
    "turtle_partial": "The transformation grants 60% melee protection in its shell",
    "adamantine_shield_bash": "The shield is the striking weapon",
    "sagittarius_arrow_barrage": "Arrows fall as a rain volley",
    "item_water_shelter_from_the_rain": "Shelter is the defensive action",
    "target_lock": "Aims the gun; it does not restrain the target",
}
# Cases with a recognizable foreign combat idea, including cases where the preset
# alone is ambiguous. A giant may make a rain of fists; a volley of swords is different.
THEME_IDEAS = {
    "high_speed_comet_drop", "high_speed_whirlwind_kick",
    "pool_b_high_speed_burst_tackle",
    "direct_line_scatter", "item_teleport_crossing_cut",
    "item_teleport_waystone_relay", "pool_b_direct_line_jump_cut",
    "giant_clap", "giant_shadow", "item_titan_colossus_uppercut",
    "item_titan_oversized_hook", "item_titan_titans_falling_palm",
    "pool_b_giant_shoulder_drop",
}
# The dark magic subset of Heavenly Body has its own actual affinity.
ELEMENT_EXCEPTIONS = {"altairis", "heavenly_body_abyss_break", "abyss_break", "dark_grab", "darkness_cage", "dark_rondo"}
PROTECTION = {"aura", "shield", "wall"}
SHOTS = {"lane", "projectile", "hitscan"}
JOB_BY_TYPE = {
    "aura": "defence", "shield": "defence", "wall": "defence", "form": "setup",
    "rain": "area", "cone": "area", "lane": "area", "burst": "burst", "delayed_burst": "setup",
    "bind": "control", "blink": "movement", "dash": "movement", "finisher": "finisher",
}


def read_catalog():
    return tuple({
        NS + path.stem: load_json(path) for path in sorted((MAGIC_DIR / folder).glob("*.json"))
    } for folder in ("moves", "schools"))


def read_looks(moves):
    aliases = {}
    for name in ("ItemLooks", "ItemLooks49", "PoolLooks412"):
        aliases.update(re.findall(r'Map\.entry\("([^"]+)", "([^"]+)"\)', (KIT / f"{name}.java").read_text()))
    # FxPresets.lookup resolves directly registered presets before legacy fallback aliases.
    registry = KIT / "Part8Presets.java"
    if registry.exists():
        for direct in re.findall(r'"(arcaneguilds:[a-z0-9_]+)"', registry.read_text()):
            aliases.pop(direct, None)
    wave_a = ast.parse((ROOT / "tools/data/pools46.py").read_text(encoding="utf-8"))
    names = next(ast.literal_eval(node.value) for node in wave_a.body if isinstance(node, ast.Assign)
                 and any(isinstance(target, ast.Name) and target.id == "N" for target in node.targets))
    wave_a_titles = {entry.split(" ", 1)[1] for entries in names.values() for entry in entries.split("|")}
    owners = defaultdict(set)
    for move in moves.values():
        preset = move.get("fx", {}).get("preset", "")
        # Copy waves and item spells do not define an original preset.
        if (preset and preset not in aliases and move["title"] not in wave_a_titles
                and not move["behavior"].get("item")):
            owners[preset].add(move["school"])
    # A preset may share an id with its original move while other schools reuse it.
    for move_id, move in moves.items():
        if move.get("fx", {}).get("preset") == move_id and aliases.get(move_id, move_id) == move_id:
            owners[move_id] = {move["school"]}
    return aliases, owners


def base_look(preset, aliases):
    seen = set()
    while preset in aliases and aliases[preset] != preset:
        if preset in seen:
            raise ValueError(f"Look alias cycle at {preset}")
        seen.add(preset)
        preset = aliases[preset]
    return preset


def name_flags(move_id, move):
    if move_id.removeprefix(NS) in NAME_EXCEPTIONS:
        return []
    behavior = move["behavior"]
    kind = behavior["type"].removeprefix(NS)
    title = move["title"].casefold()
    # The text before the first colon can name the armor, soul or school.
    words = set(re.findall(r"[a-z]+", title.split(":", 1)[-1]))
    held = ((kind == "bind" and behavior.get("pin", True) and not behavior.get("slow_fraction"))
            or behavior.get("pin_ticks", 0) > 0 or behavior.get("stun_ticks", 0) > 0)
    arc_chain = "chain" in words and behavior.get("chain_lightning", False)
    heals = kind == "aura" and (behavior.get("heal_hp", 0) > 0 or behavior.get("restore_ticks", 0) > 0)
    flags = []
    if words & {"wall", "shield", "guard"} and kind not in PROTECTION:
        flags.append("NAME_DEFENCE")
    if words & {"beam", "arrow", "arrows", "shot"} and kind not in SHOTS:
        flags.append("NAME_SHOT")
    if "rain" in words and kind != "rain":
        flags.append("NAME_RAIN")
    if words & {"bind", "binding", "chain", "chains", "lock"} and not (held or arc_chain):
        flags.append("NAME_HOLD")
    if words & {"heal", "healing", "mend", "song"} and move.get("damage", 0) > 0 and not heals:
        flags.append("NAME_HEAL")
    return flags


def band_keys(move_id, move, school, bands):
    b = move["behavior"]
    tiers = set()
    if school:
        for entry in school.get("arsenal", []):
            if ((b.get("item") and b.get("form_only") and entry["id"] == move.get("form"))
                    or move_id == entry.get("form") or move_id in entry.get("moves", ())
                    or move_id in entry.get("full_moves", ())):
                tiers.add(f"item_{entry['rarity'].lower()}")
    if not tiers:
        if b.get("weapon_art"):
            tiers.add("weapon_art")
        elif b.get("form_only") or b.get("full"):
            tiers.add("form")
        else:
            tier = "starter" if school and move_id in school.get("starter_moves", ()) else "pool"
            tiers.add(f"lost_{tier}" if school and school.get("lost_magic") else tier)
    kind = move_kind(move)
    for tier in sorted(tiers):
        yield next((key for key in (f"{move['school']}.{tier}.{kind}", f"{tier}.{kind}",
                                     f"{tier.removeprefix('lost_')}.{kind}", f"any.{kind}") if key in bands), None)


def similar(left, right):
    # Small ranges and zero damage/radius need absolute tolerances.
    for key, floor in zip(NUMBERS, (1, 1, 4, 1, 0.5)):
        a, b = left.get(key, 0), right.get(key, 0)
        if abs(a - b) > max(floor, max(abs(a), abs(b)) * 0.15):
            return False
    return True


def read_live(path, moves):
    if path is None:
        return {}
    with path.open(newline="", encoding="utf-8") as stream:
        reader = csv.DictReader(stream, delimiter="\t")
        if not {"id", *LIVE}.issubset(reader.fieldnames or []):
            raise ValueError("Live TSV must include id and all live result columns")
        live = {}
        for row in reader:
            move_id = row["id"]
            if move_id in live or move_id not in moves:
                raise ValueError(f"Duplicate or unknown live spell: {move_id}")
            live[move_id] = {key: row[key] for key in LIVE}
    missing = moves.keys() - live.keys()
    if missing:
        raise ValueError(f"Missing {len(missing)} live spell rows, first: {min(missing)}")
    return live


def audit(moves, schools, live):
    aliases, owners = read_looks(moves)
    balance = load_json(MAGIC_DIR / "balance.json")
    bands = balance["bands"]
    groups = defaultdict(list)
    rows = {}
    for move_id, move in moves.items():
        school_id = move["school"]
        school = schools.get(school_id)
        b = move["behavior"]
        kind = b["type"].removeprefix(NS)
        preset = move.get("fx", {}).get("preset", "")
        base = base_look(preset, aliases)
        look_schools = owners.get(base, set())
        flags = name_flags(move_id, move)
        if school is None:
            flags.append("SCHOOL_MISSING")
        allowed = ELEMENTS.get(school_id.removeprefix(NS))
        if allowed and move.get("element") not in allowed.split() and move_id.removeprefix(NS) not in ELEMENT_EXCEPTIONS:
            flags.append("ELEMENT_SCHOOL")
        if look_schools and school_id not in look_schools:
            flags.append("BORROWED_LOOK")
        if not preset:
            flags.append("LOOK_MISSING")
        keys = tuple(dict.fromkeys(key for key in band_keys(move_id, move, school, bands) if key))
        power = score_move(move, school, moves)
        if move_id not in balance["ignore"] and any(
                abs(power / bands[key]["mid"] - 1) > balance["tolerance"] + 1e-9 for key in keys):
            flags.append("BALANCE_BAND")
        limit = max_reach(move)
        if move.get("range", 0) > limit:
            flags.append("REACH")
        if move_id.removeprefix(NS) in THEME_IDEAS:
            flags.append("THEME_IDEA")
        if any(flag.startswith("NAME_") or flag in {"ELEMENT_SCHOOL", "BORROWED_LOOK", "THEME_IDEA"} for flag in flags):
            flags.append("THEME_REVIEW")
        result = live.get(move_id, {})
        delta = ""
        if result:
            delta = f"{float(result['damage_dealt']) - move.get('damage', 0):.2f}"
            if result["cast_ok"] != "true":
                flags.append("LIVE_CAST")
            elif "cast but dealt no damage" in result["live_note"]:
                flags.append("LIVE_NO_DAMAGE")
        if result.get("blocks_changed") and int(result["blocks_changed"]) > 0:
            flags.append("TERRAIN_CHANGED")
        job = JOB_BY_TYPE.get(kind, "poke")
        if b.get("heal_hp", 0) or b.get("restore_ticks", 0):
            job = "support"
        elif b.get("ladder_prestige") or move.get("signature"):
            job = "finisher"
        rows[move_id] = dict(id=move_id, school=school_id, title=move["title"],
                             behaviour_type=kind, shape=move["shape"], element=move.get("element", ""),
                             **{key: move.get(key, 0) for key in NUMBERS}, look_preset=preset, base_look=base,
                             look_owner=";".join(sorted(look_schools)), power_band=";".join(keys),
                             power_score=f"{power:.3f}", reach_limit=limit, job=job, near_copies=[],
                             **result, damage_delta=delta, FLAGS=flags)
        if base:
            groups[school_id, kind, move["shape"], base].append(move_id)
    for ids in groups.values():
        for left, right in itertools.combinations(ids, 2):
            if similar(moves[left], moves[right]):
                rows[left]["near_copies"].append(right)
                rows[right]["near_copies"].append(left)
    for row in rows.values():
        if row["near_copies"]:
            row["FLAGS"].append("NEAR_COPY")
        row["near_copies"] = ";".join(row["near_copies"])
    return sorted(rows.values(), key=lambda row: (row["school"], row["id"]))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--live", type=Path, help="Release playtest spell TSV")
    parser.add_argument("--output", type=Path, default=OUTPUT, help="Use - to write CSV to stdout")
    args = parser.parse_args()
    moves, schools = read_catalog()
    rows = audit(moves, schools, read_live(args.live, moves))
    counts = Counter(flag for row in rows for flag in row["FLAGS"])
    def write(stream):
        writer = csv.DictWriter(stream, fieldnames=FIELDS, lineterminator="\n")
        writer.writeheader()
        writer.writerows(dict(row, FLAGS=";".join(row["FLAGS"])) for row in rows)
    if args.output == Path("-"):
        write(sys.stdout)
    else:
        args.output.parent.mkdir(parents=True, exist_ok=True)
        with args.output.open("w", newline="", encoding="utf-8") as stream:
            write(stream)
    print(f"{len(rows)} spells, {len(schools)} schools, {sum(bool(r['FLAGS']) for r in rows)} flagged spells", file=sys.stderr)
    for flag, count in sorted(counts.items()):
        print(f"{flag}: {count}", file=sys.stderr)


if __name__ == "__main__":
    main()
