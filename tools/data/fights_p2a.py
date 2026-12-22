#!/usr/bin/env python3
"""Idempotently adds the 17 approved Part 2A story fights (preserving pay, rating, and leaving loke untouched)."""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2] / "common/src/main/resources/data/arcaneguilds/quests"


def load(chapter):
    return json.loads((ROOT / f"{chapter}.json").read_text(encoding="utf-8"))


def save(chapter, data):
    (ROOT / f"{chapter}.json").write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def quest(data, qid):
    return next(q for q in data["quests"] if q["id"] == qid)


def has_named(q, name):
    return any(t.get("name") == name for t in q["tasks"])


def insert_after_reach(q, task):
    if has_named(q, task["name"]):
        return
    idx = 0
    for i, t in enumerate(q["tasks"]):
        if t.get("type") == "reach":
            idx = i + 1
            break
    q["tasks"].insert(idx, task)


def insert_before_index(q, idx, task):
    if has_named(q, task["name"]):
        return
    q["tasks"].insert(idx, task)


def insert_before_boss(q, task):
    if has_named(q, task["name"]):
        return
    idx = next((i for i, t in enumerate(q["tasks"]) if t.get("role") == "boss"), len(q["tasks"]))
    q["tasks"].insert(idx, task)


def defeat(target, name, role, count, at, scale, tint, style, text, together=False):
    out = {
        "type": "defeat",
        "target": target,
        "count": count,
        "name": name,
        "role": role,
        "at": at,
        "scale": scale,
        "tint": tint,
        "style": style,
        "text": text,
    }
    if together:
        out["together"] = True
    return out


def apply_all():
    # 1. hakobe / the_mountain_hut
    d = load("hakobe")
    insert_after_reach(quest(d, "the_mountain_hut"),
                       defeat("minecraft:zombie", "Snow Vulcan", "minion", 3, "hakobe_trail",
                              1.15, "E0F7FA", "vulcan", "Defeat the 3 Snow Vulcans"))
    save("hakobe", d)

    # 2 & 3. daybreak
    d = load("daybreak")
    insert_after_reach(quest(d, "the_library_vault"),
                       defeat("minecraft:vindicator", "Southern Wolf Mercenary", "miniboss", 2, "daybreak_hall",
                              1.15, "A5B4FC", "wolves", "Defeat the 2 Southern Wolf Mercenaries"))
    insert_before_index(quest(d, "secret_of_daybreak"), 0,
                        defeat("minecraft:husk", "The Burrowing Duke", "miniboss", 1, "daybreak_courtyard",
                               1.2, "F59E0B", "burrow", "Defeat The Burrowing Duke"))
    save("daybreak", d)

    # 4 & 5. eisenwald
    d = load("eisenwald")
    insert_after_reach(quest(d, "the_magic_mobile_chase"),
                       defeat("minecraft:witch", "Ribbon Mage of Eisenwald", "miniboss", 1, "oshibana_station",
                              1.15, "C084FC", "ribbons", "Defeat the Ribbon Mage of Eisenwald"))
    insert_after_reach(quest(d, "flight_to_clover"),
                       defeat("minecraft:breeze", "Reaper in Storm Mail", "miniboss", 1, "clover_valley",
                              1.3, "64748B", "wind_mail", "Defeat the Reaper in Storm Mail"))
    save("eisenwald", d)

    # 6 & 7. galuna_island
    d = load("galuna_island")
    insert_after_reach(quest(d, "village_under_the_moon"),
                       defeat("minecraft:silverfish", "Giant Temple Rat", "miniboss", 1, "galuna_village",
                              2.8, "40E0D0", "rat", "Defeat the Giant Temple Rat"))
    q7 = quest(d, "stop_the_revival")
    if not has_named(q7, "Masked Time Mage"):
        insert_after_reach(q7, defeat("minecraft:evoker", "Masked Time Mage", "miniboss", 1, "galuna_temple",
                                      1.2, "A855F7", "time", "Defeat the Masked Time Mage"))
    if not has_named(q7, "Rival Ice Mage"):
        insert_after_reach(q7, defeat("minecraft:stray", "Rival Ice Mage", "miniboss", 1, "galuna_temple",
                                      1.2, "7DD3FC", "ice", "Defeat the Rival Ice Mage"))
    save("galuna_island", d)

    # 8 & 9. phantom_lord
    d = load("phantom_lord")
    insert_before_index(quest(d, "wounds_in_the_guild"), 0,
                        defeat("minecraft:wither_skeleton", "Shade Soldier", "minion", 6, "magnolia_guild_hall",
                               1.0, "475569", "shades", "Repel the 6 Shade Soldiers"))
    insert_before_boss(quest(d, "phantom_lord_master"),
                       defeat("minecraft:vindicator", "Iron Dragon Mage", "miniboss", 1, "phantom_summit",
                              1.25, "94A3B8", "iron_dragon", "Defeat the Iron Dragon Mage"))
    save("phantom_lord", d)

    # 10. tower_of_heaven
    d = load("tower_of_heaven")
    insert_after_reach(quest(d, "etherion_countdown"),
                       defeat("minecraft:illusioner", "The Tower's Holy Mage", "miniboss", 1, "heaven_tower_summit",
                              1.25, "FDE68A", "holy", "Defeat The Tower's Holy Mage"))
    save("tower_of_heaven", d)

    # 11. battle_of_fairy_tail
    d = load("battle_of_fairy_tail")
    insert_after_reach(quest(d, "stone_in_the_hall"),
                       defeat("minecraft:pillager", "Rune-Bound Guildmate", "miniboss", 2, "magnolia_guild_hall",
                              1.15, "4ADE80", "runes", "Stop the 2 Rune-Bound Guildmates"))
    save("battle_of_fairy_tail", d)

    # 12. oracion_seis
    d = load("oracion_seis")
    insert_before_index(quest(d, "poisoned_ally"), 0,
                        defeat("minecraft:piglin_brute", "Dark Guild Brawler", "miniboss", 2, "worth_woodsea",
                               1.2, "F97316", "brawler", "Defeat the 2 Dark Guild Brawlers"))
    save("oracion_seis", d)

    # 13 & 14. grand_magic_games
    d = load("grand_magic_games")
    insert_after_reach(quest(d, "day_one_hidden"),
                       defeat("minecraft:witch", "Crimson-Haired Duelist", "miniboss", 1, "domus_flau_arena",
                              1.2, "EF4444", "hair", "Defeat the Crimson-Haired Duelist"))
    q14 = quest(d, "day_four_naval_battle")
    if not has_named(q14, "Shadow Twin Dragon"):
        insert_after_reach(q14, defeat("minecraft:wither_skeleton", "Shadow Twin Dragon", "miniboss", 1,
                                       "domus_flau_arena", 1.2, "334155", "shadow_dragon",
                                       "Defeat the Shadow Twin Dragon", together=True))
    else:
        for t in q14["tasks"]:
            if t.get("name") == "Shadow Twin Dragon":
                t["together"] = True
    if not has_named(q14, "White Twin Dragon"):
        insert_after_reach(q14, defeat("minecraft:vindicator", "White Twin Dragon", "miniboss", 1,
                                       "domus_flau_arena", 1.2, "F8FAFC", "white_dragon",
                                       "Defeat the White Twin Dragon"))
    save("grand_magic_games", d)

    # 15. sun_village
    d = load("sun_village")
    insert_after_reach(quest(d, "a_village_under_ice"),
                       defeat("minecraft:skeleton", "Treasure Hunter Sniper", "miniboss", 1, "sun_village_hall",
                              1.2, "38BDF8", "sniper", "Defeat the Treasure Hunter Sniper"))
    save("sun_village", d)

    # 16 & 17. tenrou (replaces plain kill tasks)
    d = load("tenrou")
    q16 = quest(d, "eight_paths_of_tenrou")
    q16["tasks"] = [
        defeat("minecraft:vindicator", "The Guild's Strongest", "miniboss", 1, "tenrou_great_tree",
               1.35, "F59E0B", "crash", "Face The Guild's Strongest")
    ]
    q17 = quest(d, "the_dark_guild_lands")
    q17["tasks"] = [t for t in q17["tasks"] if t.get("type") != "kill"]
    if not has_named(q17, "Black-Flame God Mage"):
        q17["tasks"].append(
            defeat("minecraft:wither_skeleton", "Black-Flame God Mage", "miniboss", 1, "tenrou_beach",
                   1.3, "1E1B4B", "black_flame", "Defeat the Black-Flame God Mage")
        )
    save("tenrou", d)

    print("Updated all 17 Part 2A story fights.")


if __name__ == "__main__":
    apply_all()
