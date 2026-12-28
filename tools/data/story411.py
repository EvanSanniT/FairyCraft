"""Step 4.11: story arcs 9-11 (Oracion Seis, Edolas, Tenrou). Names approved by Evan, Dec 20 2026 (NAMES-4.11.md).
Bosses and people use descriptive titles only. Run from the repo root: python3 tools/data/story411.py"""
import json

ROOT = 'common/src/main/resources/data/arcaneguilds'


def npc(id, title, look, colour, idle):
    with open(f'{ROOT}/quest_npcs/{id}.json', 'w') as f:
        json.dump({"title": title, "look": look, "colour": colour, "idle": idle}, f, indent=2)
        f.write('\n')


def T(type, **kw):
    t = {"type": type}
    t.update(kw)
    return t


def boss(target, name, role, scale, tint, at=None, count=1, text=None):
    t = T("defeat", target=target, name=name, role=role, count=count, scale=scale, tint=tint)
    if at: t["at"] = at
    if text: t["text"] = text
    return t


def chapter(id, title, order, rating, requires, summary, quests):
    prev = None
    for i, q in enumerate(quests):
        q["x"], q["y"] = i, i % 2
        if prev: q.setdefault("requires", [prev])
        prev = q["id"]
    with open(f'{ROOT}/quests/{id}.json', 'w') as f:
        json.dump({"title": title, "kind": "story", "order": order, "rating": rating, "requires": [requires],
                   "summary": summary, "quests": quests}, f, indent=2, ensure_ascii=False)
        f.write('\n')


def Q(id, title, giver, summary, start, done, tasks, jewel, size=1, turn_in=None, **rewards):
    r = {"jewel": jewel}
    r.update(rewards)
    return {"id": id, "title": title, "giver": giver, "turn_in": turn_in or giver, "size": size,
            "summary": summary, "start": start, "done": done, "tasks": tasks, "rewards": r}


npc("guild_alliance_envoy", "Guild Alliance Envoy", "rune_knight", "D9C27A",
    ["Four guilds, one enemy. The alliance holds as long as we do."])
npc("anima_survivor", "Rift Survivor", "townsfolk", "6FB7D9",
    ["The sky opened and took the whole town. I was the only one it spat back."])
npc("s_class_trial_proctor", "S-Class Trial Proctor", "guild_master", "F0C060",
    ["Only the best get to sail for the island. Are you one of them?"])

# ---------------------------------------------------------------- Arc 9: Oracion Seis (rating 125)
G = "guild_alliance_envoy"
chapter("oracion_seis", "Oración Seis", 9, 125, "battle_of_fairy_tail",
        "Four light guilds join forces against a dark guild of six, racing to stop the ancient magic Nirvana from waking.", [
    Q("four_guild_alliance", "The Four-Guild Alliance", G, "Join the alliance meeting at the guild mansion.",
      "The Council wants four guilds working as one. Meet the others and prove ours belongs.",
      "Agreed, then. We march into the Deepwood at dawn.",
      [T("talk", target=G, text="Meet the alliance"), T("hit", count=20, text="Show the alliance your magic (land 20 spells)")], 1100),
    Q("ambush_in_worth_woodsea", "Ambush in the Deepwood", G, "Survive the dark guild's ambush in the forest.",
      "They were waiting for us. Two of the six are coming straight at you.",
      "We held, barely. They're after something deeper in the woods.",
      [boss("minecraft:spider", "Venom Serpent Rider", "miniboss", 1.6, "6B8E23", at="worth_woodsea"),
       boss("minecraft:vindicator", "Speed-Bending Outrider", "miniboss", 1.15, "C0C0C0", at="worth_woodsea")], 1200, size=2, cache="rare"),
    Q("girl_from_the_hidden_guild", "The Girl from the Hidden Guild", G, "Protect the young healer from the hidden guild.",
      "The hidden guild's healer is the only one who can cure our poisoned. They want her taken.",
      "She's safe with us. Now she can heal the ones who fell.",
      [T("kill", target="any", count=20, text="Hold off 20 monsters around the healer"),
       boss("minecraft:bogged", "Earth-Softening Treasure Hunter", "miniboss", 1.2, "8B6B3A", at="worth_woodsea")], 1250, size=2),
    Q("poisoned_ally", "Poisoned Ally", G, "Gather what the healer needs for an ally's poison.",
      "One of ours took a venom bite. The healer needs herbs to slow it while she works.",
      "The poison's out. He'll fight again.",
      [T("collect", target="minecraft:spider_eye", count=6), T("collect", target="minecraft:glow_berries", count=8)], 1250),
    Q("nirvana_awakens", "Nirvana Awakens", G, "Stop the six from finishing the ritual.",
      "Light is turning to dark around the ruins. Nirvana is waking, and a thief with silver keys is helping it.",
      "Too late. It's standing up. The whole ruin is standing up.",
      [boss("minecraft:witch", "Silver Key Thief", "miniboss", 1.15, "B5D6E8", at="nirvana_ruins")], 1350, size=2),
    Q("boarding_the_walking_city", "Boarding the Walking City", G, "Climb aboard Nirvana as it walks.",
      "It walks on legs the size of towers, toward the hidden guild's home. Get aboard.",
      "We're on. Now find what drives it.",
      [T("kill", target="any", count=25, text="Fight your way aboard (25 monsters)")], 1350),
    Q("breaking_the_six_prayers", "Breaking the Six Prayers", G, "Beat the dark guild's last mage and break the lacrima legs.",
      "Six lacrima drive the legs. Break them at once, and stop the one who dreams in reflections.",
      "The legs are down. Their master is all that's left.",
      [boss("minecraft:evoker", "Dream-Reflecting Sleeper", "miniboss", 1.2, "7B68EE", at="nirvana_core"),
       T("hit", count=30, text="Break the six lacrima (land 30 spells)")], 1450, size=2, cache="epic"),
    Q("the_last_prayer", "The Last Prayer", G, "Face Nirvana's Master at the heart of the city.",
      "He wants the dark to swallow everything. Light ends him.",
      "Nirvana falls silent. The alliance holds, and the hidden guild owes you its home.",
      [boss("minecraft:husk", "Nirvana's Master", "boss", 1.6, "1E3B2F", at="nirvana_core")], 1600, size=3,
      cache="epic", item_satchel="epic", scrolls=["pool"]),
])

# ---------------------------------------------------------------- Arc 10: Edolas (rating 193)
A = "anima_survivor"
chapter("edolas_story", "Edolas", 10, 193, "oracion_seis",
        "The Rift swallows Rosehaven into a world without magic, where a king drains lacrima from ours.", [
    Q("swallowed_by_the_anima", "Swallowed by the Rift", A, "Find a way through the Rift Gate.",
      "The sky took everyone. There's a gate. If you go through, your magic only answers while you're on this hunt.",
      "You made it back with news: they're alive, on the other side.",
      [T("talk", target=A, text="Hear what the Rift took"), T("kill", target="any", count=15, text="Clear the Rift Gate (15 monsters)")], 1900),
    Q("a_guild_without_magic", "A Guild Without Magic", A, "Find the other world's guild, who fight with tools, not magic.",
      "Over there, magic is something you buy. Their guild runs from the king's soldiers. Help them.",
      "They fight with lacrima weapons and courage. They'll help you.",
      [boss("minecraft:stray", "Royal Army Soldier", "minion", 1.0, "C9922A", count=5, at="edolas_forest_hideout"),
       T("collect", target="arcaneguilds:lacrima_shard", count=6, text="Bring the guild 6 lacrima shards")], 2000, size=2),
    Q("lacrima_of_earth_land", "The Lacrima from Home", A, "Find where the stolen people were turned to lacrima.",
      "The king turned the swallowed town into one giant lacrima. Eat well before you go: Mana won't come back here without lacrima food.",
      "It's them. All of them, in the crystal. We can still bring them back.",
      [T("collect", target="arcaneguilds:lacrima_bread", count=4, text="Pack 4 Aetherglass Bread for the road"),
       T("kill", target="any", count=20, text="Fight to the royal plaza (20 monsters)")], 2100, size=2,
      items=[{"id": "arcaneguilds:ether_stew", "count": 3}]),
    Q("escape_from_the_royal_city", "Escape from the Royal City", A, "Break out of the Royal City and beat the king's hunter.",
      "The Crimson Huntress is on your trail. Her spear smothers magic. Beat her before she catches you.",
      "Out, and free. The king is aiming the cannon at the crystal.",
      [boss("minecraft:pillager", "Crimson Huntress", "boss", 1.3, "D4AF37", at="edolas_royal_city")], 2300, size=3, cache="epic"),
    Q("the_dragon_chain_cannon", "The Harpoon Cannon", A, "Stop the cannon before it fires on the crystal.",
      "The cannon chains the crystal to the floating island. If they collide, everyone inside is lost.",
      "The chain snapped. Now the king climbs into his last machine.",
      [boss("minecraft:stray", "Royal Army Soldier", "minion", 1.0, "C9922A", count=6, at="edolas_royal_city"),
       T("hit", count=35, text="Break the cannon's chain (land 35 spells)")], 2400, size=2),
    Q("fall_of_the_mechanical_guardian", "Fall of the Mechanical Guardian", A, "Bring down the king's mechanical guardian.",
      "Only a Dragon mage's magic cuts its armour. Everyone else, keep it busy.",
      "It falls. The Rift reverses, and every last person comes home.",
      [boss("minecraft:zoglin", "Dread Engine", "boss", 2.5, "8C8C8C", at="edolas_royal_city")], 2700, size=3,
      cache="legendary", item_satchel="epic", items=[{"id": "arcaneguilds:crystal_honey_tart", "count": 4}]),
])

# ---------------------------------------------------------------- Arc 11: Tenrou (rating 279)
P = "s_class_trial_proctor"
chapter("tenrou", "Elderleaf Isle", 11, 279, "edolas_story",
        "The S-Class Trial on the guild's holy island turns into a war when a dark guild lands, and a black dragon follows.", [
    Q("s_class_trial_notice", "The S-Class Trial Notice", P, "Earn a place in the S-Class Trial.",
      "Eight are chosen to sail for the island. Show me you're one of them.",
      "You're on the list. Pick a partner; nobody takes the trial alone.",
      [T("rating", count=279, text="Reach power rating 279"), T("hit", count=40, text="Prove it (land 40 spells)")], 2600),
    Q("choose_your_partner", "Choose Your Partner", P, "Train with a partner before sailing.",
      "Your partner watches your back. Train together until it's instinct.",
      "Good pair. The boat leaves at first light.",
      [T("kill", target="any", count=30, text="Train together (30 monsters)")], 2650),
    Q("eight_paths_of_tenrou", "Eight Paths of Elderleaf", P, "Choose a path on the island and beat its examiner.",
      "Eight paths, eight trials. Some meet an examiner, some meet each other.",
      "Through. Wait. Is that smoke on the shore?",
      [T("kill", target="any", count=25, text="Clear your path (25 monsters)")], 2700, size=2),
    Q("the_dark_guild_lands", "The Dark Guild Lands", P, "Hold the beach against the dark guild's landing.",
      "Their airship anchored off the island. The trial is over; this is a war now.",
      "The beach holds. Their elite are coming for the great tree.",
      [boss("minecraft:vindicator", "Purgatory Kin Captain", "miniboss", 1.25, "4B0082", at="tenrou_beach"),
       T("kill", target="any", count=20, text="Push them off the beach (20 monsters)")], 2800, size=2, cache="epic"),
    Q("kin_of_purgatory", "Kin of Purgatory", P, "Defeat the dark guild's sorceress before she burns the great tree.",
      "If the great tree falls, our marks stop protecting us. Stop her.",
      "The tree stands. Only their master is left on the airship.",
      [boss("minecraft:evoker", "Purgatory Kin Sorceress", "miniboss", 1.25, "8B0000", at="tenrou_great_tree")], 2900, size=2),
    Q("grimoires_master", "The Grimoire's Master", P, "Board the airship and beat the dark guild's master.",
      "He was one of us, long ago. Finish it.",
      "His heart engine stops. And then the sky goes black.",
      [boss("minecraft:skeleton", "Grimoire's Master", "boss", 1.4, "4B0082", at="tenrou_airship")], 3100, size=3,
      cache="legendary", item_satchel="legendary"),
    Q("the_black_dragon_descends", "The Black Dragon Descends", P, "Survive the black dragon's attack.",
      "Don't fight it. Nobody can. Hold hands, hold the line, and live.",
      "A light from the island's first master covered us all.",
      [T("kill", target="any", count=30, text="Hold the line (30 monsters)"), T("hit", count=50, text="Give everything (land 50 spells)")], 3200, size=2),
    Q("seven_years_asleep", "Seven Years Asleep", P, "Wake up, seven years later.",
      "...",
      "Seven years. The town grew up without us. Time to catch up.",
      [T("talk", target="guild_master", text="Find the Guild Master back in Rosehaven")], 3400,
      turn_in="guild_master", scrolls=["pool"]),
])
print('ok')
