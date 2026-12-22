"""Step 4.15: story arc 15, Tartaros. Names approved by Evan, Dec 22 2026 (NAMES-4.14.md, section 4).
Bosses and people use descriptive titles only. Run from the repo root: python3 tools/data/story415.py"""
import json

ROOT = 'common/src/main/resources/data/arcaneguilds'
G = 'last_council_survivor'


def T(type, **kw):
    return {"type": type, **kw}


def foe(target, name, role, count=1, scale=1.0, tint=None, at=None, text=None):
    t = T("defeat", target=target, name=name, role=role, count=count, scale=scale)
    if tint: t["tint"] = tint
    if at: t["at"] = at
    if text: t["text"] = text
    return t


def Q(id, title, summary, start, done, tasks, jewel, size=1, **kw):
    rating = kw.pop("rating", None)
    if "award" in kw: kw["title"] = kw.pop("award")
    q = {"id": id, "title": title, "giver": G, "turn_in": G, "size": size, "summary": summary, "start": start,
         "done": done, "tasks": tasks, "rewards": {"jewel": jewel, **kw}}
    if rating: q["rating"] = rating
    return q


quests = [
    Q("the_council_falls", "The Council Falls", "Hear what happened to the Magic Council.",
      "They walked in smiling and the building was gone. Nine demons, and every one of them hunts the people who ran the Council.",
      "You're strong enough to hear the rest. The old councillors are next.",
      [T("talk", target=G, text="Hear the survivor out"), T("hit", count=50, text="Warm up for war (land 50 spells)")], 5200),
    Q("guard_the_old_councillors", "Guard the Old Councillors", "Protect the retired councillors from the demons' hunters.",
      "They retired years ago. They still know where the weapon is, and the demons know that. Stand at their door.",
      "One of them talked before the end. The weapon is called Face.",
      [foe("minecraft:wither_skeleton", "Cube Soldier", "minion", 8, 1.1, at="councillor_house"),
       foe("minecraft:piglin_brute", "Cube Captain", "miniboss", 1, 1.3, "FF7A2E", at="councillor_house")], 5400, 2, cache="epic"),
    Q("poison_over_magnolia", "Poison over Magnolia", "Gather a cure while the town chokes on Barrier Particles.",
      "The demon burst, and what was inside him is in the air. Anyone with magic is dying of it. Bring me what the healers need.",
      "The fever is breaking. Now we go to them.",
      [T("collect", target="minecraft:honey_bottle", count=8), T("collect", target="minecraft:glistering_melon_slice", count=8),
       T("kill", target="any", count=25, text="Keep monsters off the sick (25)")], 5500),
    Q("the_hidden_island", "The Hidden Island", "Find the Cube, the demons' flying island.",
      "It isn't under us and it isn't beyond the sea. It flies. Follow the trail to where its shadow falls.",
      "There. That's no cloud.",
      [T("reach", target="cube_shadow", text="Find where the Cube's shadow falls"),
       foe("minecraft:vex", "Cube Scout", "minion", 8, 1.2, at="cube_shadow")], 5600,
      flags=["tartaros_reached"]),      # also wakes the Ice Devil's mirror (lost_sources/ice_devil_mirror.json)
    Q("prisoners_of_the_cube", "Prisoners of the Cube", "Break the first gate and free the prisoners.",
      "They took two of ours alive. Go in through the Gate Hall (/tartaros run) and break the first keeper you meet. Bring a party.",
      "They're out. They say the weapon isn't one weapon.",
      [T("gate", target="any", count=1, text="Break a gate of the Cube")], 6000, 2, cache="epic"),
    Q("the_first_face", "The First Face", "Stop the first Face before it wakes.",
      "It's a stone head as tall as a house. When it opens its eyes, all Ethernano near it dies. Something stands guard at its feet.",
      "It cracked from chin to crown. One down.",
      [foe("minecraft:wither_skeleton", "Face Warden", "miniboss", 1, 1.4, "9A8FB0", at="first_face_canyon")], 6200, 2),
    Q("seals_of_the_nine_gates", "Seals of the Nine Gates", "Break five gates of the Cube.",
      "Nine keepers, nine gates. Break enough of them and their king has to stand up.",
      "He felt that. The whole island felt that.",
      [T("gate", target="any", count=5, text="Break 5 gates of the Cube")], 6800, 3, cache="legendary", item_satchel="epic"),
    Q("alegria", "Alegria", "Fight free when the Cube swallows everyone inside.",
      "The king has turned the island into a beast and everyone in it to stone. You're the only one still moving. Make a noise.",
      "A king from the stars answered, and the stone broke. He won't answer twice.",
      [T("hit", count=70, text="Break the living stone (land 70 spells)"),
       foe("minecraft:piglin_brute", "Cube Captain", "miniboss", 2, 1.3, "D2452B")], 7000, 2),
    Q("three_thousand_faces", "Three Thousand Faces", "Silence Faces before the countdown ends.",
      "Three thousand of them, all over the continent, and one clock. Every mage alive will be out there. A countdown begins as soon as you step into the open.",
      "The last one near us is quiet. That leaves the one who built them.",
      [T("face", count=3, text="Silence 3 Faces in the countdown")], 7400, 3, cache="legendary"),
    Q("the_underworld_king", "The Underworld King", "Bring down the king on the Crown of the Cube.",
      "He waits on the Crown for whoever holds the seals of the first five gates. This was made for a party of four at the height of their power. Don't go alone.",
      "The book is closed. The king is gone.",
      [T("gate", target="king", text="Defeat the Underworld King on the Crown")], 9000, 4, rating=600,
      cache="legendary", item_satchel="legendary", scrolls=["pool"], award="Breaker of the Nine Gates", flags=["arc_tartaros_done"]),
    Q("wings_of_the_black_dragon", "Wings of the Black Dragon", "Hold on while two dragons fight over your head.",
      "The black dragon is back. Something older has come out to meet him. This isn't our fight to win. Keep people alive until it's over.",
      "He's gone, and so is the one who saved us. Hats off, all of you.",
      [T("kill", target="any", count=40, text="Drive off what the dragons stirred up (40 monsters)"),
       T("hit", count=80, text="Throw everything at the falling rock (land 80 spells)")], 7600, 2, rating=600),
    Q("the_last_page", "The Last Page", "Come back to the survivor when it's quiet.",
      "Ten seats stand open among the Wizard Saints. After this, nobody will argue if you sign for one (/saints).",
      "Rest. Then find out what comes after the last page.",
      [T("talk", target=G, text="Sit down with the survivor")], 8000, 1, rating=600, cosmetics=["cape_obsidian_tattered"]),
]
prev = None
for i, q in enumerate(quests):
    q["x"], q["y"] = i, i % 2
    if prev: q["requires"] = [prev]
    prev = q["id"]

with open(f'{ROOT}/quest_npcs/{G}.json', 'w') as f:
    json.dump({"title": "Last Council Survivor", "look": "rune_knight", "colour": "C9A0E8",
               "idle": ["I was outside when it happened. That's the only reason.", "Nine gates. Count them twice."]}, f, indent=2)
    f.write('\n')
with open(f'{ROOT}/quests/tartaros.json', 'w') as f:
    # TODO(4.14 merge): requires becomes "sun_village" once arcs 12 to 14 are on main.
    json.dump({"title": "Tartaros", "kind": "story", "order": 15, "rating": 529, "requires": ["tenrou"],
               "summary": "Nine demons wipe out the Magic Council and set three thousand Faces counting down to the end of magic.",
               "quests": quests}, f, indent=2, ensure_ascii=False)
    f.write('\n')
