"""Step 4.11: the 8 original side arcs and the hidden givers' quests (names approved by Evan, Dec 20 2026).

Writes data/arcaneguilds/quests/side_*.json, hidden_paths.json and the new quest_npcs. Run from the repo root:
    python3 tools/data/sidearcs411.py
"""
import json, os

ROOT = 'common/src/main/resources/data/arcaneguilds'


def npc(id, title, look, colour, idle, hidden=False):
    j = {"title": title, "look": look, "colour": colour, "idle": idle}
    if hidden:
        j["hidden"] = True
    with open(f'{ROOT}/quest_npcs/{id}.json', 'w') as f:
        json.dump(j, f, indent=2)
        f.write('\n')


def talk(target, text=None):
    t = {"type": "talk", "target": target}
    if text: t["text"] = text
    return t


def defeat(target, name, role, count=1, scale=None, tint=None, at=None):
    t = {"type": "defeat", "target": target, "name": name, "role": role, "count": count}
    if scale: t["scale"] = scale
    if tint: t["tint"] = tint
    if at: t["at"] = at
    return t


def kill(target, count, text=None):
    t = {"type": "kill", "target": target, "count": count}
    if text: t["text"] = text
    return t


def collect(item, count, text=None):
    t = {"type": "collect", "target": item, "count": count}
    if text: t["text"] = text
    return t


def hit(count):
    return {"type": "hit", "count": count}


def quest(id, title, giver, summary, start, done, tasks, jewel, size=1, x=0, y=0, turn_in=None, requires=None, **extra):
    q = {"id": id, "title": title, "giver": giver, "turn_in": turn_in if turn_in is not None else giver,
         "size": size, "x": x, "y": y, "summary": summary, "start": start, "done": done, "tasks": tasks,
         "rewards": {"jewel": jewel}}
    if requires: q["requires"] = requires
    q["rewards"].update(extra)
    return q


def chapter(id, title, rating, summary, quests, order):
    prev = None
    for i, q in enumerate(quests):
        q.setdefault("x", i)
        if prev and "requires" not in q: q["requires"] = [prev]
        prev = q["id"]
    j = {"title": title, "kind": "side", "order": order, "rating": rating, "summary": summary, "quests": quests}
    with open(f'{ROOT}/quests/{id}.json', 'w') as f:
        json.dump(j, f, indent=2, ensure_ascii=False)
        f.write('\n')


def pay(rating, mult=1.0):
    return int(round((60 + rating * 0.8) * mult))


# ---------------------------------------------------------------- givers
npc("harbour_lamplighter", "Harbour Lamplighter", "sailor", "7FB8D4",
    ["The lamp on the point burns every night. Nobody lights it."])
npc("road_warden", "Rune Knight Road Warden", "rune_knight", "4E6A8E",
    ["Stay on the marked road. Lacrima carts go missing off it."])
npc("theatre_owner", "Playhouse Row Theatre Owner", "townsfolk", "C9922A",
    ["The show must go on, even a mage short."])
npc("carnival_barker", "Carnival Barker", "townsfolk", "E05A47",
    ["Step right up! Mind the gears."])
npc("wyvern_ranch_keeper", "Wyvern Ranch Keeper", "ranger", "4E9A3A",
    ["Wyverns never forget who kept their eggs safe."])
npc("worried_archivist", "Worried Archivist", "village_elder", "6B5B95",
    ["Read quietly. Something down the stacks is listening."])

# ---------------------------------------------------------------- side arcs
R = 20
chapter("side_lighthouse", "The Lighthouse That Wouldn't Go Out", R,
        "A lighthouse on Saltmere's point keeps burning with no keeper. The harbour wants to know why.", [
    quest("strange_light", "A Light With No Keeper", "harbour_lamplighter",
          "Ask around the docks about the lighthouse that lights itself.",
          "Every night the point lights up, and the boats that follow it end on the rocks. Clear the shore first.",
          "Drowned, all of them. The light is calling them up.",
          [kill("minecraft:drowned", 5, "Defeat 5 drowned on the shore")], pay(R, .6)),
    quest("salt_and_oil", "Salt and Lamp Oil", "harbour_lamplighter",
          "Bring what the lamplighter needs to cut the false light.",
          "If I can't put it out, I can outshine it. Bring me glowstone and kelp to pack the lamp.",
          "That'll burn bright enough to draw them away from the boats.",
          [collect("minecraft:glowstone_dust", 6), collect("minecraft:kelp", 8)], pay(R, .7)),
    quest("the_keeper", "The Keeper Who Never Left", "harbour_lamplighter",
          "Climb the point and face what keeps the lamp burning.",
          "The old keeper drowned the night the lamp went out. He's still tending it.",
          "Let him rest. Here, he left this in the lamp room.",
          [defeat("minecraft:drowned", "Drowned Lighthouse Keeper", "boss", scale=1.4, tint="5FB3C9",
                  at="lighthouse_point")], pay(R, 1.5), size=3, cache="uncommon", item_satchel="uncommon"),
], 21)

R = 45
chapter("side_lacrima_road", "Smugglers of the Lacrima Road", R,
        "Lacrima carts vanish between towns. The Rune Knights want the smugglers' guild found.", [
    quest("missing_carts", "Missing Carts", "road_warden",
          "Find the smugglers' lookouts along the road.",
          "Three carts this week. Their lookouts shoot from the ridges; take them down.",
          "Archers in guild colours. This is organised.",
          [defeat("minecraft:pillager", "Lacrima Smuggler", "minion", count=4)], pay(R, .6)),
    quest("seized_lacrima", "Seized Lacrima", "road_warden",
          "Recover the stolen lacrima shards.",
          "They stash the shards in caves off the road. Bring back what you find.",
          "Raw shards, cut for black-market staves. Good haul.",
          [collect("minecraft:amethyst_shard", 8, "Recover 8 lacrima shards (amethyst)")], pay(R, .7)),
    quest("ringleader", "The Ringleader", "road_warden",
          "Break the smuggler guild at its hideout.",
          "We found their hideout. The ringleader won't come quietly.",
          "The road is clear. The Council sends its thanks, and its Jewel.",
          [defeat("minecraft:vindicator", "Smuggler Guard", "minion", count=3, at="dark_guild_hideout"),
           defeat("minecraft:vindicator", "Smuggler Guild Ringleader", "boss", scale=1.25, tint="7FE8F0",
                  at="dark_guild_hideout")], pay(R, 1.6), size=3, cache="rare"),
], 22)

R = 65
chapter("side_onibus", "The Missing Mage of Playhouse Row", R,
        "The star of Playhouse Row's theatre vanished before opening night, and someone wearing her face took the stage.", [
    quest("empty_stage", "An Empty Stage", "theatre_owner",
          "Help the theatre while the owner looks for the missing mage.",
          "My lead illusion mage is gone, and the show opens tonight. Keep the crowd safe from what's been prowling outside.",
          "Thank you. And... she was seen backstage after she vanished.",
          [kill("any", 10, "Defeat 10 monsters around Playhouse Row")], pay(R, .6)),
    quest("two_faces", "Two of Her", "theatre_owner",
          "Unmask the impostor during the show.",
          "There are two of her now. Only one is real. Hit the fake with real magic and watch the mask slip.",
          "The mask cracked! It ran for the old crater.",
          [hit(20)], pay(R, .7)),
    quest("face_thief", "The Face-Thief", "theatre_owner",
          "Chase the thief and free the real mage.",
          "It keeps the faces it steals. Get hers back.",
          "She's home. The theatre is yours any night you want a seat.",
          [defeat("minecraft:illusioner", "Masked Face-Thief", "boss", scale=1.1, tint="9B59B6",
                  at="wizards_crater")], pay(R, 1.6), size=3, cache="rare", item_satchel="rare"),
], 23)

R = 85
chapter("side_carnival", "Clockwork Carnival", R,
        "A travelling carnival of wind-up rides arrived overnight. Its toys have started walking off on their own.", [
    quest("loose_toys", "Loose Toys", "carnival_barker",
          "Round up the runaway wind-up soldiers.",
          "Our wind-up soldiers wound themselves up! Knock them down before they reach town.",
          "Gears and springs everywhere. Someone rewound them.",
          [defeat("minecraft:skeleton", "Wind-up Soldier", "minion", count=6, tint="B87333")], pay(R, .6)),
    quest("spare_parts", "Spare Parts", "carnival_barker",
          "Bring parts so the barker can jam the master gear.",
          "The Ringmaster built the master gear. Bring me iron and copper and I'll make a wrench to jam it.",
          "That should do it, if you can get close.",
          [collect("minecraft:iron_ingot", 8), collect("minecraft:copper_ingot", 12)], pay(R, .7)),
    quest("ringmaster", "The Ringmaster of Gears", "carnival_barker",
          "Stop the Ringmaster in the big top.",
          "The Ringmaster wants a show that never ends. End it.",
          "The rides are just rides again. Free tickets for life.",
          [defeat("minecraft:vindicator", "Ringmaster of Gears", "boss", scale=1.5, tint="B87333")],
          pay(R, 1.6), size=3, cache="epic"),
], 24)

R = 120
chapter("side_wyvern_egg", "The Wyvern Egg Escort", R,
        "A ranch's wyvern egg was stolen by poachers. Get it back before its mother comes looking.", [
    quest("poachers", "Poachers on the Ridge", "wyvern_ranch_keeper",
          "Drive the poachers off the ranch.",
          "Poachers took an egg last night. Their crew is still on the ridge.",
          "They had the egg in a cart headed for the Dragon Grave.",
          [defeat("minecraft:pillager", "Egg Poacher", "minion", count=5)], pay(R, .6)),
    quest("warm_nest", "A Warm Nest", "wyvern_ranch_keeper",
          "Make a nest to keep the egg warm on the way back.",
          "An egg that cools won't hatch. Bring wool and hay for a travelling nest.",
          "Soft and warm. Now go get it.",
          [collect("minecraft:white_wool", 6), collect("minecraft:hay_block", 3)], pay(R, .7)),
    quest("mother_wyvern", "Mother Wyvern", "wyvern_ranch_keeper",
          "The mother found the poachers' trail, and you're on it. Calm her down.",
          "She thinks you took it. Hold her off until she smells the nest.",
          "She took the egg home. The ranch owes you, and so does she.",
          [defeat("minecraft:zoglin", "Mother Wyvern", "boss", scale=2.0, tint="4E9A3A", at="dragon_grave")],
          pay(R, 1.6), size=3, cache="epic", item_satchel="epic"),
], 25)

R = 200
chapter("side_falling_stars", "Festival of Falling Stars", R,
        "Rosehaven's star festival brings a meteor shower, and this year something is eating the stars.", [
    quest("star_shards", "Star Shards", "town_festival_steward",
          "Collect the fallen star shards before the crowd does.",
          "The shards are hot and some of them move. Clear the ones that bite.",
          "These glow like lacrima. The festival can use them.",
          [defeat("minecraft:magma_cube", "Star Shard", "minion", count=6, tint="F5D76E")], pay(R, .6)),
    quest("lanterns", "Festival Lanterns", "town_festival_steward",
          "Bring lanterns for the night parade.",
          "The parade needs light the star-eater can't swallow. Lanterns, please.",
          "Beautiful. Now the sky looks back at us.",
          [collect("minecraft:lantern", 8)], pay(R, .7)),
    quest("star_eater", "The Star-Eater Golem", "town_festival_steward",
          "Stop the golem eating the meteor shower.",
          "It came down with the meteors and it's swallowing them. The festival ends if it gets them all.",
          "The sky is full again. Rosehaven will talk about this for years.",
          [defeat("minecraft:wither_skeleton", "Star-Eater Golem", "boss", scale=2.0, tint="F5D76E")],
          pay(R, 1.6), size=3, cache="epic"),
], 26)

R = 300
chapter("side_ink_library", "The Library That Eats Readers", R,
        "Readers vanish between the stacks of an old library. The books are hungry.", [
    quest("vanished", "Vanished Readers", "worried_archivist",
          "Search the stacks for the missing readers.",
          "Three readers walked into the far stacks and never came out. Ink spirits guard the shelves now.",
          "Ink everywhere. They were pulled into the pages.",
          [defeat("minecraft:vex", "Ink Wisp", "minion", count=6, tint="1B1B2F")], pay(R, .6)),
    quest("blank_pages", "Blank Pages", "worried_archivist",
          "Bring blank books to trap the ink.",
          "Ink fills empty pages. Bring me books and I'll set a trap.",
          "Ready. Lure it out with magic and it will come.",
          [collect("minecraft:book", 10), hit(25)], pay(R, .7)),
    quest("ink_wyrm", "The Ink Wyrm", "worried_archivist",
          "Face the wyrm at the heart of the library.",
          "It has swallowed every story in the building. Make it give them back.",
          "The readers woke up on the reading-room floor. Take this from the restricted shelf.",
          [defeat("minecraft:breeze", "Ink Wyrm", "boss", scale=2.5, tint="1B1B2F")],
          pay(R, 1.6), size=3, cache="legendary", item_satchel="epic"),
], 27)

R = 420
chapter("side_rival_guild", "Rival Guild Showdown", R,
        "The Copper Hound guild calls our guild weak and challenges its best mages.", [
    quest("challenge", "The Challenge", "guild_master",
          "Answer the Copper Hound's challenge.",
          "The Copper Hounds want to prove they're better than us. Show them otherwise, politely.",
          "They're not done. Their champion wants you personally.",
          [defeat("minecraft:vindicator", "Copper Hound Mage", "minion", count=4, tint="B87333"),
           defeat("minecraft:pillager", "Copper Hound Archer", "minion", count=3, tint="B87333")], pay(R, .6),
          requires=["grand_magic_games/night_of_seven_dragons"]),     # not for a new mage on the last tutorial step
    quest("training", "Sharpen Up", "guild_master",
          "Train before the final duel.",
          "Their champion is fast. Land your spells until it's instinct.",
          "Ready. Go show them what our guild is.",
          [hit(40)], pay(R, .7)),
    quest("champion", "The Copper Hound Champion", "guild_master",
          "Beat the Copper Hound Champion.",
          "Win this and they'll never doubt us again.",
          "They sent a gift with their apology. Our guild's name means something.",
          [defeat("minecraft:evoker", "Copper Hound Champion", "boss", scale=1.2, tint="B87333")],
          pay(R, 1.6), size=3, cache="legendary", item_satchel="legendary"),
], 28)

# ---------------------------------------------------------------- hidden givers (Brad places them; unmarked)
HIDDEN = [
    ("mountain_cave_hermit", "Mountain Cave Hermit", "village_elder", "A8A39D", 30, "old_guild_hall_ruins",
     "The Hermit's Errand", "Clear the ruins the hermit once guarded.", "minecraft:skeleton", "Ruin Sentinel"),
    ("sunken_shrine_priestess", "Sunken Shrine Priestess", "spirit_herald", "6FB7D9", 60, "moonlit_shrine",
     "The Shrine's Light", "Cleanse the moonlit shrine.", "minecraft:drowned", "Shrine Defiler"),
    ("lost_exceed_scout", "Lost Exstallian Scout", "ranger", "F2EEE6", 90, "exceed_lookout",
     "A Scout Far From Home", "Help a lost Exstallian get back to the lookout.", "minecraft:phantom", "Night Glider"),
    ("caravan_ghost", "Caravan Ghost", "townsfolk", "B5D6E8", 140, "abandoned_lacrima_mine",
     "The Last Caravan", "Finish the delivery a ghost never made.", "minecraft:zombie", "Mine Ghoul"),
    ("dragon_grave_watcher", "Dragon Grave Watcher", "rune_knight", "D8452B", 250, "dragon_grave",
     "Watch Over the Grave", "Keep grave robbers out of the Dragon Grave.", "minecraft:wither_skeleton", "Grave Robber"),
    ("swamp_hag_of_the_reeds", "Swamp Hag of the Reeds", "village_elder", "5E7A3A", 380, "fallen_rune_tower",
     "The Hag's Bargain", "Fetch what the hag wants from the fallen rune tower.", "minecraft:witch", "Tower Hexer"),
]
hq = []
for i, (pid, title, look, colour, rating, place, qtitle, summary, mob, foe) in enumerate(HIDDEN):
    npc(pid, title, look, colour, ["You found me. Not many do."], hidden=True)
    hq.append({"id": pid, "title": qtitle, "giver": pid, "turn_in": pid, "rating": rating, "size": 2,
               "x": i, "y": 0, "summary": summary,
               "start": "You found me. Do something for me and I'll teach you something no school will.",
               "done": "As promised. Don't tell the others where I am.",
               "tasks": [defeat(mob, foe, "miniboss", count=1, scale=1.2, at=place)],
               "rewards": {"jewel": pay(rating), "scrolls": ["pool"], "item_satchel":
                           "legendary" if rating >= 300 else "epic" if rating >= 100 else "rare"}})
with open(f'{ROOT}/quests/hidden_paths.json', 'w') as f:
    json.dump({"title": "Hidden Paths", "kind": "side", "order": 30, "rating": 30,
               "summary": "People who don't want to be found, out in the world. Find them and they have work, and secrets.",
               "quests": hq}, f, indent=2, ensure_ascii=False)
    f.write('\n')
print("side arcs written")
