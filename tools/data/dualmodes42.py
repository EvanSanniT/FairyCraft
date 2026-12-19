"""Step 4.2 (Evan, Dec 18): dual-element modes get their own 4 spells while active.

Names approved by Evan (card, Dec 18 21:04 UTC): /mnt/project-files/magic/step-4.2/dual-mode-names.md.
Each spell copies the numbers of a template move of the same tier, so it fits the balance bands;
the mode's own damage bonus and second-element puffs (PowerUps.extraElement) sit on top.
Run from the repo root: python3 tools/data/dualmodes42.py
"""
import json, os

ROOT = "common/src/main/resources/data/arcaneguilds/magic"
LANG = "common/src/main/resources/assets/arcaneguilds/lang/en_us.json"

MODES = {
    "lightning_flame_mode": ("arcaneguilds:fire_dragon_slayer", "fire", "#FF9129", "Natsu Dragneel", [
        ("lightning_flame_dragons_roar", "Lightning Flame Dragon's Roar", "fire_dragons_roar", True),
        ("lightning_flame_dragons_brilliant_flame", "Lightning Flame Dragon's Brilliant Flame", "fire_blast", True),
        ("lightning_flame_dragons_thunder_fist", "Lightning Flame Dragon's Thunder Fist", "fire_dragons_claw", False),
        ("lightning_flame_dragons_crimson_bolt_dive", "Lightning Flame Dragon's Crimson Bolt Dive", "thunder_palace", False),
    ]),
    "iron_shadow_mode": ("arcaneguilds:iron_dragon_slayer", "iron", "#4A4A5E", "Gajeel Redfox", [
        ("iron_shadow_dragons_roar", "Iron Shadow Dragon's Roar", "iron_dragons_roar", True),
        ("iron_shadow_dragons_club", "Iron Shadow Dragon's Club", "iron_dragons_club", True),
        ("iron_shadow_dragons_shade_lance", "Iron Shadow Dragon's Shade Lance", "iron_dragons_sword", False),
        ("iron_shadow_dragons_sinking_blade", "Iron Shadow Dragon's Sinking Blade", "shadow_dragons_slash", False),
    ]),
    "white_shadow_mode": ("arcaneguilds:shadow_dragon_slayer", "dark", "#D8D2E8", "Rogue Cheney", [
        ("white_shadow_dragons_rough_silk", "White Shadow Dragon's Rough Silk", "shadow_dragons_roar", True),
        ("white_shadow_dragons_dusk_fang", "White Shadow Dragon's Dusk Fang", "white_dragons_claw", False),
        ("white_shadow_dragons_twilight_wing", "White Shadow Dragon's Twilight Wing", "fire_dragons_wing_attack", False),
        ("white_shadow_dragons_eclipse_burst", "White Shadow Dragon's Eclipse Burst", "holy_nova", False),
    ]),
}

SEALS = {"lightning_flame_mode": "fire", "iron_shadow_mode": "earth", "white_shadow_mode": "script_magic"}

def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)

def dump(path, data):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")

new_lang = {}
for mode, (school, element, tint, character, spells) in MODES.items():
    ids = []
    for slot, (slug, title, template, canon) in enumerate(spells, start=1):
        move = load(f"{ROOT}/moves/{template}.json")
        move["title"] = title
        move["slot"] = slot
        move["school"] = school
        move["element"] = element
        move.pop("form", None)
        move["behavior"].pop("form_only", None)
        fx = move.setdefault("fx", {})
        fx["tint"] = tint
        fx["seal"] = SEALS[mode]
        move["source"] = {"character": character, "canon": canon}
        dump(f"{ROOT}/moves/{slug}.json", move)
        new_lang[f"move.arcaneguilds.{slug}"] = title
        ids.append(f"arcaneguilds:{slug}")
    pu_path = f"{ROOT}/powerups/{mode}.json"
    pu = load(pu_path)
    pu["spells"] = ids
    dump(pu_path, pu)
# Append missing keys as text so the rest of the lang file keeps its escapes.
with open(LANG, encoding="utf-8") as f:
    text = f.read()
existing = json.loads(text)
add = [f"  {json.dumps(k)}: {json.dumps(v)}" for k, v in new_lang.items() if k not in existing]
if add:
    end = text.rstrip().rstrip("}").rstrip()
    text = end + ",\n" + ",\n".join(add) + "\n}\n"
    with open(LANG, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)
