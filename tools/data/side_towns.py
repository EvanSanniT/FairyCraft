#!/usr/bin/env python3
"""Writes the side stories and quest people of the five outer towns: quests/side_<town>.json and quest_npcs/*.json.

Run tools/data/quest_pay.py afterwards: it fills in the Jewel. Original stories in places from the show.
"""
import json
from pathlib import Path

DATA = Path(__file__).resolve().parents[2] / "common/src/main/resources/data/arcaneguilds"


def person(pid, title, colour, *idle):
    (DATA / f"quest_npcs/{pid}.json").write_text(json.dumps({"title": title, "look": pid, "colour": colour, "idle": list(idle)}, indent=2, ensure_ascii=False) + "\n")


def foe(target, name, role="minion", count=5, **more): return {"type": "defeat", "target": "minecraft:" + target, "name": name, "role": role, "count": count, **more}
def bring(item, count): return {"type": "collect", "target": "minecraft:" + item, "count": count}
def reach(place, text): return {"type": "reach", "target": place, "text": text}
def talk(who, text): return {"type": "talk", "target": who, "text": text}


def chapter(town, title, order, rating, summary, *quests):
    out, last = [], None
    for qid, name, giver, turn_in, what, start, done, tasks, rewards in quests:
        q = {"id": qid, "title": name, "giver": giver, "turn_in": turn_in, "size": 3 if any(t.get("role") == "boss" for t in tasks) else 1, "x": 0, "y": 0,
             "summary": what, "start": start, "done": done, "tasks": tasks, "rewards": {"jewel": 20000, **rewards}}
        if last: q["requires"] = [last]
        last = qid
        out.append(q)
    (DATA / f"quests/side_{town}.json").write_text(json.dumps({"title": title, "kind": "side", "order": order, "rating": rating, "summary": summary, "quests": out}, indent=2, ensure_ascii=False) + "\n")


person("acalypha_trader", "Caravan Trader", "E0A040", "Everything in Fiore passes through Acalypha once. Most of it twice.", "The train is quicker than a caravan, but a train never stopped to haggle.")
person("acalypha_porter", "Station Porter", "8C6CB0", "Mind the gap. And the crates. And the goat.", "The next train west goes to Crocus.")
chapter("acalypha", "The Caravan That Never Came", 29, 30, "A silk caravan left Crocus three days ago and hasn't reached Acalypha. The trader wants to know who has it.",
        ("missing_silk", "Missing Silk", "acalypha_trader", "acalypha_porter", "Ask the station porter if the silk came by train.",
         "Three carts of silk, and not one thread of it here! Ask the porter at the station. That one sees everything that comes in.", "Silk? No. But crates marked with a black goose went out last night, without a ticket.",
         [talk("acalypha_porter", "Ask the Station Porter about the silk")], {}),
        ("black_goose", "The Black Goose Gang", "acalypha_porter", "acalypha_porter", "Beat the smugglers who move crates by night.",
         "They sleep in the hills by day. Wake them up for me.", "They dropped this ticket: Crocus, one way. Somebody there buys what they steal.",
         [foe("pillager", "Black Goose Smuggler", count=6)], {}),
        ("buyer_in_crocus", "The Buyer in Crocus", "acalypha_porter", "acalypha_trader", "Take the train to Crocus and look for the buyer, then tell the trader.",
         "The train to Crocus leaves from right here. Have a look round the square there, then tell the trader what you saw.", "A masked ball in the capital, all in MY silk? The nerve! At least now we know where the gang's boss will be.",
         [reach("crocus_square", "Ride to Crocus and look round the square"), talk("acalypha_trader", "Tell the Caravan Trader")], {}),
        ("goose_boss", "Cooking the Goose", "acalypha_trader", "acalypha_trader", "Beat the boss of the Black Goose Gang.",
         "The boss is coming to collect. Let's be there first. Well, you be there first. I'll be behind you. Far behind you.", "My silk! You shall have the first scarf I cut from it, and a discount for life. A small one.",
         [foe("vindicator", "Black Goose Boss", "boss", 1, scale=1.3, tint="2A2A38")], {"cache": "uncommon", "item_satchel": "uncommon"}))

person("crocus_gardener", "Royal Gardener", "E878A8", "Ten thousand roses, and I know every one of them by name.", "Crocus smells different every month. This month it's lilies.")
person("crocus_palace_guard", "Palace Guard", "F0C040", "The palace is closed to visitors. You may admire it from here.", "I've stood here for nine years. The ducks know me.")
chapter("crocus", "Thorns in the Capital", 30, 45, "Black thorns grow overnight in the flower capital, and every morning they're nearer to the palace.",
        ("black_thorns", "Black Thorns", "crocus_gardener", "crocus_gardener", "Bring the gardener what the thorns can't stand.",
         "Look at this! Black thorns, right through my roses. My grandmother burned them with blaze powder and bone meal. Bring me some.", "It works, but they grow back towards the palace. Somebody is steering them.",
         [bring("bone_meal", 16), bring("blaze_powder", 4)], {}),
        ("night_watch", "Night Watch", "crocus_gardener", "crocus_palace_guard", "Tell the palace guard, and clear what crawls out of the thorns.",
         "Things crawl out of them at night. Clear them away, and warn the guard at the bridge. That one never listens to me.", "Things with thorns, near MY bridge? I should have listened about the ducks, too. They left yesterday.",
         [foe("cave_spider", "Thorn Crawler", count=8), talk("crocus_palace_guard", "Warn the Palace Guard")], {}),
        ("thorn_witch", "The Queen of Thorns", "crocus_palace_guard", "crocus_gardener", "Stop the mage who grows the thorns.",
         "A mage in a black dress stands in the fields and calls herself queen. We have a queen's palace. We don't need another queen.", "The thorns are crumbling. And look, under them the roses kept growing all the time. Take the first one.",
         [foe("evoker", "Queen of Thorns", "boss", 1, scale=1.15, tint="5A1E5A")], {"cache": "rare", "item_satchel": "uncommon"}))

person("hosenka_bath_keeper", "Bath Keeper", "78C8D8", "Shoes off, please. Yes, magic shoes too.", "The big spring is hottest at dusk.")
person("hosenka_lantern_maker", "Lantern Maker", "F08048", "Every lantern in Hosenka is mine. Four hundred and twelve.", "Paper, bamboo and a little fire. Anything more is showing off.")
chapter("hosenka", "The Spring Gone Cold", 31, 60, "Hosenka lives from its hot springs, and this morning the biggest one had ice on it.",
        ("cold_water", "Cold Water", "hosenka_bath_keeper", "hosenka_bath_keeper", "Keep the baths warm the old way.",
         "Ice! In a HOT spring! Bring me coal and magma, or forty guests will catch a cold and it'll be your fault for being slow.", "Warm enough for today. But hot springs don't freeze by themselves.",
         [bring("coal", 24), bring("magma_block", 6)], {}),
        ("four_hundred_thirteen", "Lantern 413", "hosenka_bath_keeper", "hosenka_lantern_maker", "The lantern maker saw a light in the hills that isn't one of theirs.",
         "Go and see the lantern maker. They count every light in town and last night they counted one too many.", "Yes! Number 413. Blue, up in the hills, and it walked. My lanterns don't walk.",
         [talk("hosenka_lantern_maker", "Ask the Lantern Maker about the light")], {}),
        ("blue_light", "The Blue Light", "hosenka_lantern_maker", "hosenka_lantern_maker", "Follow the blue light and beat the ghosts round it.",
         "Bamboo rustles when they pass. Hit whatever rustles.", "Snow ghosts? Here? Then something drove them down from the mountain, and it's sitting in our spring.",
         [foe("stray", "Lantern Ghost", count=7, tint="7CC8FF")], {}),
        ("spring_spirit", "The Uninvited Guest", "hosenka_lantern_maker", "hosenka_bath_keeper", "Throw the frost spirit out of the spring.",
         "It's as big as a bathhouse and it didn't pay. The keeper is furious about the second part.", "Steam! Beautiful steam! You bathe here for free from now on. Shoes off.",
         [foe("polar_bear", "Frost Spirit of the Spring", "boss", 1, scale=1.9, tint="A8E8FF")], {"cache": "rare", "item_satchel": "rare"}))

person("shirotsume_innkeeper", "Snow Inn Keeper", "C8E0F8", "Soup's hot, beds are warm, wind's free of charge.", "On clear nights you can see the whole railway from the ridge.")
person("shirotsume_skater", "Pond Skater", "68A8E8", "Watch this! ... Watch it again, I slipped.", "The ice holds. It always holds. Mostly.")
chapter("shirotsume", "Footprints on the Ice", 32, 85, "Every morning there are footprints on Shirotsume's pond. They begin in the middle and end in the middle.",
        ("one_way_steps", "One-Way Steps", "shirotsume_skater", "shirotsume_innkeeper", "Ask the innkeeper about the footprints.",
         "They're as long as my sledge! And they don't come from anywhere! The innkeeper knows all the old stories. Ask.", "In the middle and gone again. That's how my grandfather told it. The Winter Walker, looking for its shield.",
         [talk("shirotsume_innkeeper", "Ask the Snow Inn Keeper")], {}),
        ("old_shield", "What the Snow Keeps", "shirotsume_innkeeper", "shirotsume_innkeeper", "Bring what is needed to mend the old shield.",
         "The shield hangs over my bar! Has for a hundred years. It's broken, though. Iron and blue ice will mend it, and then maybe the thing will take it and go.", "There. Good as new. It hums, do you hear that?",
         [bring("iron_ingot", 12), bring("blue_ice", 4)], {}),
        ("snow_wolves", "The Walker's Wolves", "shirotsume_innkeeper", "shirotsume_skater", "Its wolves came down first. Keep them off the pond.",
         "They smelled the shield. Wolves first, then their master. Get the skater off that pond!", "I wasn't scared. I was going home anyway. Fast.",
         [foe("wolf", "Winter Wolf", count=8, scale=1.4, tint="D8F0FF"), talk("shirotsume_skater", "See that the Pond Skater is safe")], {}),
        ("winter_walker", "The Winter Walker", "shirotsume_skater", "shirotsume_innkeeper", "Prove that you are worth its shield.",
         "It's here. It's looking at the shield, and it's looking at YOU.", "It bowed to you and walked into the ice. The shield is yours to guard now, it seems. Soup is on the house.",
         [foe("iron_golem", "The Winter Walker", "boss", 1, scale=1.5, tint="9CD4F0")], {"cache": "epic", "item_satchel": "rare"}))

person("onibus_playwright", "Playwright", "D04858", "All the world's a stage. This one has better curtains.", "I have an ending. What I need is a middle.")
person("onibus_stagehand", "Stagehand", "A0785A", "If you can see me during the show, something's on fire.", "Trapdoor. Trapdoor. Trapdoor. Not a trapdoor.")
chapter("onibus_play", "A Play With a Real Dragon", 33, 105, "The playwright of Onibus wants the most real battle ever shown on a stage. The script has other ideas.",
        ("cast_wanted", "Cast Wanted", "onibus_playwright", "onibus_stagehand", "Join the company and see the stagehand for your costume.",
         "You! That stance! That scowl! You're my hero. Tell the stagehand to find you a cape.", "Another hero. That's the fifth this week. The other four ran out of the back door. Didn't say why.",
         [talk("onibus_stagehand", "Ask the Stagehand for a costume")], {}),
        ("props", "Paint and Thunder", "onibus_stagehand", "onibus_stagehand", "Bring what the big scene needs.",
         "The script asks for thunder, smoke and a red sky. Every night it asks for a bit more. I don't remember anyone writing that.", "That'll do. Funny, the script just turned a page. By itself.",
         [bring("gunpowder", 12), bring("red_dye", 8), bring("glowstone_dust", 12)], {}),
        ("rehearsal", "Dress Rehearsal", "onibus_stagehand", "onibus_playwright", "The villains step out of the script. Send them back.",
         "Those aren't actors. I hire the actors. HIT THEM!", "Bravo! What passion! What do you mean, they were made of ink?",
         [foe("vex", "Ink Villain", count=9, tint="201830")], {}),
        ("last_act", "The Last Act", "onibus_playwright", "onibus_playwright", "Beat the dragon that the living script wrote for itself.",
         "I never wrote a dragon! The script did! It says here the hero falls in the last act. Do something about that!", "The final page is blank now. 'And then the hero won.' There. I wrote it by hand. Take your bow!",
         [foe("ravager", "The Paper Dragon", "boss", 1, scale=1.6, tint="F0E0B0")], {"cache": "epic", "item_satchel": "epic"}))
