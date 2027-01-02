#!/usr/bin/env python3
"""Sets every quest's Jewel from how hard it is. The rules are QuestPay.java's; QuestPayTest compares the two.

Run it after adding or changing a quest: python3 tools/data/quest_pay.py (add --list to print the pay of every quest).
The tutorial keeps its own pay.
"""
import json
import math
import pathlib
import re
import sys

QUESTS = pathlib.Path(__file__).resolve().parents[2] / "common/src/main/resources/data/arcaneguilds/quests"
EFFORT = {"talk": 1, "reach": 1, "rating": 1, "action": 1, "collect": 1.5, "craft": 1.5, "hit": 1.5, 
          "find": 2.5, "bounty": 5, "gate": 6, "face": 6}


def task_effort(t):
    kind, count = t.get("type", "talk"), max(1, t.get("count", 1))
    if kind == "defeat" and t.get("role") == "boss":
        return 6
    if kind == "defeat" and t.get("role") == "miniboss":
        return 4 + min(1, (count - 1) * .25)
    if kind in ("kill", "defeat"):
        return 2 + min(2, count / 10)
    if kind == "scene":
        return 3.5 if t.get("role", "minion") == "minion" else 5
    return EFFORT[kind]


def effort(q, chapter):
    if q.get("size", 1) >= 4:
        return 7.0
    each = [task_effort(t) for t in q["tasks"]]
    work = min(7.0, max(1.0, max(each) + (sum(each) - max(each)) * .15))
    return max(5.0, work) if chapter == "weeklies" else work


def jewel(rating, work):
    far = math.sqrt(min(600, max(0, rating)) / 600)
    share = .10 * far + (work - 1) / 6 * (.45 + .45 * far)
    return 20_000 + 500 * math.floor(60 * share + .5)


def main():
    for path in sorted(QUESTS.glob("*.json")):
        text = path.read_text()
        chapter = json.loads(text)
        if chapter["kind"] == "tutorial":
            continue
        pays = [jewel(q.get("rating", chapter["rating"]), effort(q, path.stem)) for q in chapter["quests"]]
        if "--list" in sys.argv:
            for q, pay in zip(chapter["quests"], pays):
                print(f"{path.stem}/{q['id']}\t{effort(q, path.stem):.2f}\t{pay}")
        # One "jewel" per quest, in order: only the numbers change, so the files keep their hand-made layout.
        found = re.findall(r'"jewel":\s*\d+', text)
        if len(found) != len(pays):
            raise SystemExit(f"{path.name}: {len(found)} jewel lines for {len(pays)} quests")
        new = iter(pays)
        path.write_text(re.sub(r'("jewel":\s*)\d+', lambda m: m.group(1) + str(next(new)), text))


if __name__ == "__main__":
    main()
