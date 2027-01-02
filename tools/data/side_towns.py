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


person("acalypha_trader", "Caravan Trader", "E0A040", "Everything in Brightmarch passes through Copperlane once. Most of it twice.", "The train is quicker than a caravan, but a train never stopped to haggle.")
person("acalypha_porter", "Station Porter", "8C6CB0", "Mind the gap. And the crates. And the goat.", "The next train west goes to Kingsbloom.")
chapter("acalypha", "The Caravan That Never Came", 29, 30, "A silk caravan left Kingsbloom three days ago and hasn't reached Copperlane. The trader wants to know who has it.",
        ("missing_silk", "Missing Silk", "acalypha_trader", "acalypha_porter", "Ask the station porter if the silk came by train.",
         "Three carts of silk, and not one thread of it here! Ask the porter at the station. That one sees everything that comes in.", "Silk? No. But crates marked with a black goose went out last night, without a ticket.",
         [talk("acalypha_porter", "Ask the Station Porter about the silk")], {}),
        ("black_goose", "The Black Goose Gang", "acalypha_porter", "acalypha_porter", "Beat the smugglers who move crates by night.",
         "They sleep in the hills by day. Wake them up for me.", "They dropped this ticket: Kingsbloom, one way. Somebody there buys what they steal.",
         [foe("pillager", "Black Goose Smuggler", count=6)], {}),
        ("buyer_in_crocus", "The Buyer in Kingsbloom", "acalypha_porter", "acalypha_trader", "Take the train to Kingsbloom and look for the buyer, then tell the trader.",
         "The train to Kingsbloom leaves from right here. Have a look round the square there, then tell the trader what you saw.", "A masked ball in the capital, all in MY silk? The nerve! At least now we know where the gang's boss will be.",
         [reach("crocus_square", "Ride to Kingsbloom and look round the square"), talk("acalypha_trader", "Tell the Caravan Trader")], {}),
        ("goose_boss", "Cooking the Goose", "acalypha_trader", "acalypha_trader", "Beat the boss of the Black Goose Gang.",
         "The boss is coming to collect. Let's be there first. Well, you be there first. I'll be behind you. Far behind you.", "My silk! You shall have the first scarf I cut from it, and a discount for life. A small one.",
         [foe("vindicator", "Black Goose Boss", "boss", 1, scale=1.3, tint="2A2A38")], {"cache": "uncommon", "item_satchel": "uncommon"}))

person("crocus_gardener", "Royal Gardener", "E878A8", "Ten thousand roses, and I know every one of them by name.", "Kingsbloom smells different every month. This month it's lilies.")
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
person("hosenka_lantern_maker", "Lantern Maker", "F08048", "Every lantern in Lanternspring is mine. Four hundred and twelve.", "Paper, bamboo and a little fire. Anything more is showing off.")
chapter("hosenka", "The Spring Gone Cold", 31, 60, "Lanternspring lives from its hot springs, and this morning the biggest one had ice on it.",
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
chapter("shirotsume", "Footprints on the Ice", 32, 85, "Every morning there are footprints on Snowbell's pond. They begin in the middle and end in the middle.",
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
chapter("onibus_play", "A Play With a Real Dragon", 33, 105, "The playwright of Playhouse Row wants the most real battle ever shown on a stage. The script has other ideas.",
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

# ---- the outer ring (Dec 25 2026) ----

person("clover_hall_steward", "Hall Steward", "78C860", "The guild masters meet here every year. Every year we need new chairs.", "Four leaves, four ponds, four hundred plates to wash.")
person("clover_beekeeper", "Beekeeper", "F0B830", "Move slowly. No, slower.", "They only sting people who hurry.")
chapter("clover", "The Uninvited Guild Master", 34, 40, "Somebody nobody knows has signed the guest book for the guild masters' meeting. In honey.",
        ("guest_book", "The Guest Book", "clover_hall_steward", "clover_beekeeper", "Ask the beekeeper about the honey on the guest book.",
         "Look here. 'Master of the Hollow Hive'. There's no such guild! And the page is STICKY. Ask the beekeeper, quickly, before the masters arrive.", "That's my honey, but I never sold any to a guild. Three pots went missing. So did my smoke pot.",
         [talk("clover_beekeeper", "Ask the Beekeeper about the honey")], {}),
        ("calm_the_hives", "Calm the Hives", "clover_beekeeper", "clover_beekeeper", "Bring what it takes to calm the bees.",
         "Without smoke they're wild. A campfire and some flowers will do. The yellow ones. They like yellow.", "Listen to that. Happy bees. And look what they were guarding: a mask. Beeswax, still warm.",
         [bring("campfire", 1), bring("dandelion", 12)], {}),
        ("wax_men", "Men of Wax", "clover_beekeeper", "clover_hall_steward", "Stop the wax men on the road to the hall, then warn the steward.",
         "There are more masks out in the meadow, and they're WALKING. Go!", "Wax? In MY hall? I've just polished the floor!",
         [foe("husk", "Wax Man", count=7, tint="F0C850"), talk("clover_hall_steward", "Warn the Hall Steward")], {}),
        ("hollow_hive", "Master of the Hollow Hive", "clover_hall_steward", "clover_hall_steward", "Throw the uninvited guild master out before the meeting.",
         "It's sitting in the big chair. It has eaten the biscuits. All of the biscuits. Please.", "The meeting can begin! You may sit in the big chair for one minute. I'll count. And take these: the guild masters voted, and your party shall have an airship.",
         [foe("evoker", "Master of the Hollow Hive", "boss", 1, scale=1.3, tint="E8A820")], {"cache": "rare", "item_satchel": "uncommon", "blueprints": ["party_airship", "sky_engine"]}))

person("freesia_perfumer", "Perfumer", "E868B0", "This one is called Regret. Don't smell it.", "A good perfume tells a story. A great one lies.")
person("freesia_flower_picker", "Flower Picker", "F8A0C0", "Two thousand petals make one drop. My back has counted them.", "Pick them before sunrise, or they sulk.")
chapter("freesia", "A Scent of Sleep", 35, 55, "Half of Scentwater is asleep, and everyone who sleeps is smiling.",
        ("sleepers", "Everybody's Asleep", "freesia_perfumer", "freesia_flower_picker", "Find somebody in the fields who is still awake.",
         "My customers fall asleep at the counter! It isn't my perfume, I'd have charged more. See if the picker is awake.", "Mm? Oh! I sat down for a second. On Tuesday. There's a blue flower in my rows that I never planted.",
         [talk("freesia_flower_picker", "Wake the Flower Picker")], {}),
        ("smelling_salts", "Smelling Salts", "freesia_flower_picker", "freesia_perfumer", "Bring the strongest smells you can find to the perfumer.",
         "The perfumer can brew something to wake people. It needs things that stink. You look like you know where to find some.", "Oh, that is VILE. That is a masterpiece. Everyone, open your windows!",
         [bring("fermented_spider_eye", 2), bring("rotten_flesh", 16), talk("freesia_perfumer", "Hand them to the Perfumer")], {}),
        ("dream_moths", "Dream Moths", "freesia_perfumer", "freesia_flower_picker", "Clear out the moths that carry the blue dust.",
         "Moths as big as cats, and blue dust on their wings. Hold your breath and hit them.", "The dust is settling. There's one flower left, and it's looking at me.",
         [foe("phantom", "Dream Moth", count=6, tint="78A0FF")], {}),
        ("blue_queen", "The Flower That Dreams", "freesia_flower_picker", "freesia_perfumer", "Pull out the blue flower. It will mind.",
         "I've pulled weeds all my life. This one has a face.", "Gone! And it left one perfect drop. I'll call it... your name. No? Fine. 'Monday'.",
         [foe("ravager", "The Dreaming Bloom", "boss", 1, scale=1.4, tint="6888F8")], {"cache": "rare", "item_satchel": "rare"}))

person("malba_sand_sailor", "Sand Sailor", "E89040", "A dune is just a wave that takes its time.", "I've crossed the desert forty times and got lost only thirty-nine.")
person("malba_sun_priest", "Keeper of the Sun Temple", "F8D040", "The dome is gold so the sun can find us in the morning.", "Nobody has been late here since the bells were built.")
chapter("malba", "The Day With No Noon", 36, 75, "In Noonreach the sun temple's great mirror has cracked, and every day the shadows get longer, even at noon.",
        ("long_shadows", "Long Shadows", "malba_sun_priest", "malba_sand_sailor", "Ask the sand sailor what crossed the desert the night the mirror cracked.",
         "Noon came and my shadow stayed. It has never done that. The sand sailor sees everything that crosses the dunes. Ask.", "A caravan with no camels. No people, either. Just the shadows of them, going the wrong way.",
         [talk("malba_sand_sailor", "Ask the Sand Sailor")], {}),
        ("mend_the_mirror", "Mend the Mirror", "malba_sand_sailor", "malba_sun_priest", "Bring glass and gold for the temple's mirror.",
         "The priest needs glass and gold to close the crack. Hurry, my shadow just waved at me and I didn't wave first.", "It will hold for a day. After that we need the piece that was stolen.",
         [bring("glass", 32), bring("gold_ingot", 8)], {}),
        ("caravan_of_shadows", "The Shadow Caravan", "malba_sun_priest", "malba_sand_sailor", "Beat the shadows that guard the stolen piece.",
         "They come back every dusk for more light. Let them find you.", "You hit a shadow! I didn't know that was allowed! Here, the plans of my glider. Grass is slow. Sand is WONDERFUL.",
         [foe("wither_skeleton", "Shadow of the Caravan", count=7, tint="2A2038")], {"blueprints": ["dune_glider", "spark_engine"]}),
        ("eclipse_king", "The King of Dusk", "malba_sand_sailor", "malba_sun_priest", "Take back the mirror's last piece from whoever wears it as a crown.",
         "There! On the big dune. It's wearing our noon on its head!", "Look down. No shadow at all. It is noon in Noonreach, thanks to you.",
         [foe("iron_golem", "The King of Dusk", "boss", 1, scale=1.6, tint="4A3068")], {"cache": "epic", "item_satchel": "rare"}))

person("balsam_tea_master", "Tea Master", "68B070", "You're standing too loudly. Sit. Drink.", "The water makes the tea. The hill makes the water. Something in the hill is in a bad mood.")
person("balsam_rice_farmer", "Rice Farmer", "B0C860", "Mind the plants. Mind the frogs, too.", "My grandmother built these pools. The frogs are older.")
chapter("balsam", "The Hill That Snores", 37, 70, "Every night the hill behind Teahill rumbles, and every morning the tea tastes of thunder.",
        ("bad_tea", "Thunder in the Tea", "balsam_tea_master", "balsam_rice_farmer", "Ask the rice farmer where the water comes from.",
         "Taste that. Thunder. My tea has tasted of plum blossom for thirty years. Ask the farmer what happened to the water.", "The pools shake at night. All the frogs have moved to my kitchen. It comes from inside the hill.",
         [talk("balsam_rice_farmer", "Ask the Rice Farmer about the water")], {}),
        ("frog_supper", "A Gift for the Hill", "balsam_rice_farmer", "balsam_tea_master", "Bring what the old custom asks for.",
         "Grandmother left the hill a supper once a year. Rice cakes, honey, a lantern. I may have... forgotten. For nine years.", "Set it by the stair. So. Now we wait, and we do not look round.",
         [bring("bread", 9), bring("honey_bottle", 3), bring("lantern", 1)], {}),
        ("angry_little_ones", "The Hill's Children", "balsam_tea_master", "balsam_rice_farmer", "They came for the supper, and they want seconds. Tire them out.",
         "Small ones first. They're made of the hill, so don't hold back.", "They're giggling. Were they playing? That broke my fence!",
         [foe("slime", "Pebble Imp", count=9, tint="8A9078")], {}),
        ("sleeping_giant", "Good Morning, Hill", "balsam_rice_farmer", "balsam_tea_master", "Wrestle the hill's guardian until it is tired enough to sleep.",
         "It's getting up! It doesn't look angry. It looks BORED. Nobody has wrestled it for a hundred years!", "Plum blossom. Pour yourself a cup. You've earned the good one.",
         [foe("iron_golem", "Guardian of the Hill", "boss", 1, scale=1.9, tint="7C9870")], {"cache": "epic", "item_satchel": "rare"}))

person("margaret_gondolier", "Gondolier", "4898E0", "I sing for free. Stopping costs extra.", "Every canal here leads to the serpent. That's either romantic or worrying.")
person("margaret_stonecarver", "Stone Carver", "A0A8B8", "My family has polished that serpent for two hundred years.", "It moved. Stone doesn't move. I know stone.")
chapter("margaret", "The Serpent's Missing Eye", 38, 95, "One eye of the stone serpent in Serpent Canals has gone, and something in the water is singing.",
        ("empty_eye", "An Empty Eye", "margaret_stonecarver", "margaret_gondolier", "Ask the gondolier what was heard on the water.",
         "Two hundred years it watched this square with two eyes. This morning: one! The gondoliers were out all night. Ask.", "I sang, and something sang BACK. Better than me. I've not been so insulted in years.",
         [talk("margaret_gondolier", "Ask the Gondolier about the night")], {}),
        ("a_new_eye", "A Loan of an Eye", "margaret_gondolier", "margaret_stonecarver", "Bring the carver what a new eye is made of, to keep the serpent asleep.",
         "The carver says a one-eyed serpent wakes up grumpy. Better bring something shiny.", "Not a match. But it will keep this eyelid shut till tomorrow.",
         [bring("prismarine_crystals", 8), bring("lapis_lazuli", 16)], {}),
        ("canal_choir", "The Choir in the Canal", "margaret_stonecarver", "margaret_gondolier", "Silence the singers that sing the serpent awake.",
         "They're singing it a morning song! If they reach the last verse, my family is out of a job, and this town is out of a square.", "The last verse was about to start. I know the tune now. I'll NEVER sing it. Maybe once. Here, my cousin drew a boat that goes under on purpose. You're brave enough for it.",
         [foe("drowned", "Canal Singer", count=9, tint="58C8E0")], {"blueprints": ["submarine", "flame_engine"]}),
        ("serpent_wakes", "The Last Verse", "margaret_gondolier", "margaret_stonecarver", "Win the eye back from the voice under the bridge.",
         "The best voice of them all has the eye round its neck. It's coming up under the bridge. I'm rowing the OTHER way.", "Both eyes shut, both eyes ours. I carved a little figure at the serpent's tail. It has your hair.",
         [foe("evoker", "The Voice Under the Bridge", "boss", 1, scale=1.35, tint="38A8C8")], {"cache": "epic", "item_satchel": "epic"}))

person("oak_lumberjack", "Lumberjack", "A87038", "We only cut what has fallen. The big ones would never forgive us.", "Knock before you lean on a tree here.")
person("oak_castle_watchman", "Castle Watchman", "7860A0", "A guild lived in there once. The town paid for it, one way or another.", "I watch it so that nobody moves in. Nobody has. I think.")
chapter("oak", "Lights in the Empty Castle", 39, 115, "The dark guild's castle in Timberkeep has been empty for years. Last night every window was lit.",
        ("who_lit_them", "Who Lit the Lights?", "oak_castle_watchman", "oak_lumberjack", "Ask the lumberjack about the wood that has gone missing.",
         "Forty windows, all purple, all at once. Somebody's burning wood in there, and I didn't see anyone carry it in. Ask at the saw.", "Half my pile's gone. No cart tracks. The logs walked! There are ROOT prints!",
         [talk("oak_lumberjack", "Ask the Lumberjack")], {}),
        ("into_the_hall", "Into the Hall", "oak_lumberjack", "oak_castle_watchman", "Go into the castle's hall and look round.",
         "The gate's open. It's always been open. That's the bit that worries me.", "A meeting table with fresh candles, and a list of names. Yours is on it. It's spelled right, too.",
         [reach("oak_castle", "Look round the castle's hall")], {}),
        ("phantom_lodgers", "Lodgers Without a Lease", "oak_castle_watchman", "oak_castle_watchman", "Drive the wooden soldiers out of the castle.",
         "They've put on the old guild's colours. Somebody carved themselves a guild! Take it apart.", "Firewood. The lumberjack will be pleased. But who held the knife?",
         [foe("vindicator", "Carved Guildsman", count=9, tint="7A5CA0")], {}),
        ("guild_of_one", "The Guild of One", "oak_castle_watchman", "oak_lumberjack", "Beat the mage who wanted a guild so badly that they carved one.",
         "Up on the dais. One mage, a hundred puppets, and a banner sewn by hand. It would be sad if it weren't pointing at us.", "They asked if they could stay. As the town's carver. I said the first job is to bring back my logs.",
         [foe("evoker", "Master of the Carved Guild", "boss", 1, scale=1.3, tint="8048C8")], {"cache": "epic", "item_satchel": "epic"}))
