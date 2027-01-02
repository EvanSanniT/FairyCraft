"""Step 4.14: story arcs 12-14 (X791, Grand Magic Games, Sun Village).
Names from NAMES-4.14.md (sections 1-3, origin/claude/project-thread-esmzyt).
Keep all player-facing names in the constants below so any approval edit is one change.
Bosses and people use descriptive titles only. Run from the repo root: python3 tools/data/story414.py"""
import json

ROOT = 'common/src/main/resources/data/arcaneguilds'

# ---------------------------------------------------------------- Names (NAMES-4.14.md, sections 1-3)
ARC12_TITLE = "X791"
ARC12_GIVER_ID = "seven_years_caretaker"
ARC12_GIVER_TITLE = "Seven-Years Caretaker"
ARC12_MINIBOSS_COLLECTOR = "Ogre Debt Collector"
ARC12_MINIBOSS_BRUISER = "Ogre Club Bruiser"
ARC12_BOSS_NAME = "Twilight Ogre's Boss"
ARC12_QUEST_TITLES = {
    "seven_years_gone": "Seven Years Gone",
    "windmill_guild_hall": "The Windmill Guild Hall",
    "debts_to_twilight_ogre": "Debts to Twilight Ogre",
    "collectors_at_the_door": "Collectors at the Door",
    "home_from_tenrou": "Home from Elderleaf",
    "three_months_in_one_day": "Three Months in One Day",
    "unlocking_second_origin": "Unlocking the Second Origin",
}

ARC13_TITLE = "Grand Magic Games"
ARC13_GIVER_ID = "games_herald"
ARC13_GIVER_TITLE = "Games Herald"
ARC13_MINIBOSS_CHEATER = "Raven Guild Cheater"
ARC13_MINIBOSS_GATEKEEPER = "Pandemonium Gatekeeper"
ARC13_MINIBOSS_TIGER = "Tiger Guild Champion"
ARC13_MINIBOSS_TRAVELLER = "Traveller from a Dark Future"
ARC13_BOSS_NAME = "Dragon of the Eclipse"
ARC13_QUEST_TITLES = {
    "the_flower_capital": "The Flower Capital",
    "the_sky_labyrinth": "The Sky Labyrinth",
    "day_one_hidden": "Day One: Hidden",
    "day_two_chariot": "Day Two: Chariot",
    "day_three_pandemonium": "Day Three: Pandemonium",
    "day_four_naval_battle": "Day Four: Naval Battle",
    "day_five_last_team": "Day Five: The Last Team Standing",
    "the_eclipse_gate": "The Eclipse Gate",
    "night_of_seven_dragons": "Night of Seven Dragons",
}

ARC14_TITLE = "Emberhearth"
ARC14_GIVER_ID = "forest_saint"
ARC14_GIVER_TITLE = "Forest Saint"
ARC14_MINIBOSS_CHIEF = "Tomb Raider Chief"
ARC14_MINIBOSS_HAMMER = "Hammer-Wielding Treasure Hunter"
ARC14_MINIBOSS_WARLORD = "Succubus Eye Warlord"
ARC14_BOSS_NAME = "Demon of Regression"
ARC14_QUEST_TITLES = {
    "the_saints_request": "The Saint's Request",
    "a_village_under_ice": "A Village Under Ice",
    "treasure_hunters_in_the_halls": "Treasure Hunters in the Halls",
    "turned_young": "Turned Young",
    "shadows_of_succubus_eye": "Shadows of Succubus Eye",
    "the_eternal_flame": "The Eternal Flame",
    "memory_of_the_flame_dragon": "Memory of the Flame Dragon",
    "the_demon_of_regression": "The Demon of Regression",
}


def npc(id, title, look, colour, idle):
    with open(f'{ROOT}/quest_npcs/{id}.json', 'w', encoding='utf-8') as f:
        json.dump({"title": title, "look": look, "colour": colour, "idle": idle}, f, indent=2, ensure_ascii=False)
        f.write('\n')


def T(type, **kw):
    t = {"type": type}
    t.update(kw)
    return t


def boss(target, name, role, scale, tint, at=None, count=1, text=None):
    t = T("defeat", target=target, name=name, role=role, count=count, scale=scale, tint=tint)
    if at:
        t["at"] = at
    if text:
        t["text"] = text
    return t


def chapter(id, title, order, rating, requires, summary, quests):
    prev = None
    for i, q in enumerate(quests):
        q["x"], q["y"] = i, i % 2
        if prev:
            q.setdefault("requires", [prev])
        prev = q["id"]
    with open(f'{ROOT}/quests/{id}.json', 'w', encoding='utf-8') as f:
        json.dump({"title": title, "kind": "story", "order": order, "rating": rating, "requires": [requires],
                   "summary": summary, "quests": quests}, f, indent=2, ensure_ascii=False)
        f.write('\n')


def Q(id, title, giver, summary, start, done, tasks, jewel, size=1, turn_in=None, **rewards):
    r = {"jewel": jewel}
    r.update(rewards)
    return {"id": id, "title": title, "giver": giver, "turn_in": turn_in or giver, "size": size,
            "summary": summary, "start": start, "done": done, "tasks": tasks, "rewards": r}


# ---------------------------------------------------------------- Arc 12: X791 (rating 354)
def build_arc12():
    npc(ARC12_GIVER_ID, ARC12_GIVER_TITLE, "guild_mage", "D6B27A",
        ["Seven winters passed, and we kept the lantern burning for everyone who slept.",
         "We may be working out of a windmill, but nobody takes our emblem."])
    C = ARC12_GIVER_ID
    chapter("x791", ARC12_TITLE, 12, 354, "tenrou",
            "Seven years after Elderleaf Isle vanished, a shrunken guild struggles under Twilight Ogre's debts until the sleepers return and train to reclaim their strength.", [
        Q("seven_years_gone", ARC12_QUEST_TITLES["seven_years_gone"], C,
          "Hear how the town changed during the seven missing years.",
          "Everyone thought the island was gone for good. Walk with me and see what's left of Rosehaven's strongest hall.",
          "We never closed the doors, even when the crowd stopped coming.",
          [T("talk", target=C, text="Hear what seven years changed"),
           T("reach", target="magnolia_windmill_hall", text="Visit the small windmill guild hall")],
          50000),
        Q("windmill_guild_hall", ARC12_QUEST_TITLES["windmill_guild_hall"], C,
          "Help patch up the little windmill building the guild works from now.",
          "The roof leaks, the lamp oil runs low, and the old hall isn't ours anymore. Bring timber and iron so we can keep the place standing.",
          "Good as new—well, sturdy enough to outlast another storm.",
          [T("collect", target="minecraft:oak_planks", count=16, text="Bring 16 oak planks to patch the windmill"),
           T("collect", target="minecraft:iron_ingot", count=6, text="Bring 6 iron ingots for the frame"),
           T("action", target="charge_mana", count=3, text="Steady the ward lamp (charge Mana 3 times)")],
          50000),
        Q("debts_to_twilight_ogre", ARC12_QUEST_TITLES["debts_to_twilight_ogre"], C,
          "Stop Twilight Ogre's collector from harassing the guild right outside the windmill.",
          "They lent us coin when times turned sour and double the fee every month. Their collector is roughing up the street right outside.",
          "That shut them up for a night—though their boss won't let it slide.",
          [boss("minecraft:pillager", ARC12_MINIBOSS_COLLECTOR, "miniboss", 1.25, "8A3B1E", at="magnolia_windmill_hall"),
           T("kill", target="any", count=18, text="Clear 18 monsters off the road to the windmill")],
          50000, size=2, cache="epic"),
        Q("collectors_at_the_door", ARC12_QUEST_TITLES["collectors_at_the_door"], C,
          "Push back Twilight Ogre's heavy bruisers when they come knocking for the windmill hall.",
          "They brought clubs to take the windmill deeds. Stand firm beside our banner and hold the doorstep.",
          "Bruisers sent packing. Still, their leader is waiting in person at Twilight Ogre's hall.",
          [boss("minecraft:vindicator", ARC12_MINIBOSS_BRUISER, "miniboss", 1.3, "7A4424", count=2, at="magnolia_windmill_hall"),
           T("hit", count=35, text="Keep them off the threshold (land 35 spells)")],
          50000, size=2),
        Q("home_from_tenrou", ARC12_QUEST_TITLES["home_from_tenrou"], C,
          "Storm Twilight Ogre's hall and send their boss packing when the sleepers finally walk home.",
          "The islanders are back—every last one of them! Head to Twilight Ogre's hall and settle our debt with their boss once and for all.",
          "The bullying ends today. Rosehaven remembers who we are.",
          [boss("minecraft:zombified_piglin", ARC12_BOSS_NAME, "boss", 1.45, "9E3D22", at="twilight_ogre_hall"),
           T("talk", target="guild_master", text="Welcome the Guild Master back home")],
          50000, size=3, turn_in="guild_master", cache="legendary", item_satchel="epic", scrolls=["pool"]),
        Q("three_months_in_one_day", ARC12_QUEST_TITLES["three_months_in_one_day"], C,
          "Train hard inside the Celestial Spirit World before the clock catches up.",
          "Seven years left everyone rusty, and the Games start in three months. The Gate of Keys behind the Spirit's Grave will let you through. One day among the stars costs three months out here—make every second count.",
          "The training stuck, even after the stars spat us back three months later.",
          [T("reach", target="spirit_world_training_ground", text="Step onto the starlit training ground"),
           T("kill", target="any", count=30, text="Spar through the starlight waves (30 monsters)"),
           T("action", target="dodge", count=10, text="Sharpen your footwork (dodge 10 times)")],
          50000, size=2, cache="epic"),
        Q("unlocking_second_origin", ARC12_QUEST_TITLES["unlocking_second_origin"], C,
          "Open your Second Origin all the way to recover the edge lost to seven missing years.",
          "Your Second Origin cracked open long ago; now open it all the way. Hold your focus until every drop answers cleanly.",
          "It's wide open now—no ceiling left. The Flower Capital is waiting.",
          [T("rating", count=354, text="Reach power rating 354"),
           T("hit", count=50, text="Pour everything into opening it all the way (land 50 spells)"),
           T("collect", target="arcaneguilds:lacrima_shard", count=8, text="Gather 8 lacrima shards to seal the training")],
          50000, size=2, scrolls=["pool"], flags=["arc_x791_done"]),
    ])


# ---------------------------------------------------------------- Arc 13: Grand Magic Games (rating 394)
def build_arc13():
    npc(ARC13_GIVER_ID, ARC13_GIVER_TITLE, "rune_knight", "F0C850",
        ["Welcome to Kingsbloom, the Flower Capital. Only the sharpest eight guilds reach Domus Flau.",
         "Five days of trials, one banner at the summit."])
    H = ARC13_GIVER_ID
    chapter("grand_magic_games", ARC13_TITLE, 13, 394, "x791",
            "In Kingsbloom's Domus Flau arena, Brightmarch's guilds clash over five days of trials—until a deception opens the Eclipse Gate and dragons pour into the night.", [
        Q("the_flower_capital", ARC13_QUEST_TITLES["the_flower_capital"], H,
          "Register your guild in Kingsbloom before the midnight preliminary begins.",
          "Every banner in Brightmarch flies above Kingsbloom tonight. Sign the roll at the capital gate and be ready when the horn blows.",
          "You're on the roster. Stay sharp—midnight comes fast.",
          [T("talk", target=H, text="Register with the Games Herald"),
           T("reach", target="crocus_capital", text="Go to the gate to Kingsbloom, the Flower Capital")],
          50000),
        Q("the_sky_labyrinth", ARC13_QUEST_TITLES["the_sky_labyrinth"], H,
          "Survive the shifting corridors of the Sky Labyrinth preliminary to earn a top-eight seat.",
          "A spinning maze hangs high above the city. Race the other guilds through the Sky Labyrinth before the final eight slots close.",
          "Top eight! Domus Flau opens for you at sunrise.",
          [T("reach", target="sky_labyrinth", text="Enter the Sky Labyrinth above Kingsbloom"),
           T("kill", target="any", count=20, text="Clear 20 labyrinth guardians blocking the exit"),
           T("action", target="dodge", count=8, text="Slip through the shifting walls (dodge 8 times)")],
          50000, size=2),
        Q("day_one_hidden", ARC13_QUEST_TITLES["day_one_hidden"], H,
          "Out-dodge and out-strike your rivals inside the crowded mirage streets of Hidden.",
          "The arena turns into a hall of mirrors where every shadow might be a rival. Stay light on your feet and land clean hits first.",
          "Clean footwork! The crowd finally remembers your guild's name.",
          [T("reach", target="domus_flau_arena", text="Go to the Domus Flau gate"),
           T("action", target="dodge", count=12, text="Slip past rival ambushes (dodge 12 times)"),
           T("hit", count=30, text="Score clean strikes in the mirage (land 30 spells)")],
          50000),
        Q("day_two_chariot", ARC13_QUEST_TITLES["day_two_chariot"], H,
          "Hold your footing across the speeding Chariot course and expose a cheating guild.",
          "The carriages race across the sky—and someone from a shadowy guild is tampering with the track from the rails. Stop their cheater before the judges catch the rigging.",
          "Caught red-handed! One more stunt gets their guild thrown out of the Games.",
          [T("reach", target="domus_flau_arena", text="Go to the Domus Flau gate for the Chariot race"),
           boss("minecraft:illusioner", ARC13_MINIBOSS_CHEATER, "miniboss", 1.25, "3B1E4E", at="domus_flau_arena"),
           T("action", target="charge_mana", count=4, text="Steady your stance on the swaying carts (charge Mana 4 times)")],
          50000, size=2, cache="epic"),
        Q("day_three_pandemonium", ARC13_QUEST_TITLES["day_three_pandemonium"], H,
          "Enter the monster-filled castle of Pandemonium and clear a hundred beasts at once.",
          "One hundred monsters pack the castle walls of Domus Flau. Tear through the swarm until only its gatekeeper still stands.",
          "Silence in the stands—then a roar that shakes all of Kingsbloom! And after another rigged trick, the judges have thrown the cheating guild out of the Games.",
          [boss("minecraft:skeleton", "Pandemonium Monster", "minion", 1.0, "5A4A6A", count=12, at="domus_flau_arena",
                text="Cut down the Pandemonium swarm (12 named monsters)"),
           boss("minecraft:wither_skeleton", ARC13_MINIBOSS_GATEKEEPER, "miniboss", 1.45, "2E2338", at="domus_flau_arena")],
          50000, size=2, cache="epic"),
        Q("day_four_naval_battle", ARC13_QUEST_TITLES["day_four_naval_battle"], H,
          "Knock rivals out of the floating water sphere hovering over Domus Flau.",
          "The arena swells into a suspended sphere of water. Keep your balance, dodge the ripples, and drive every challenger past the surface.",
          "Last fighter floating inside the sphere—maximum points for Day Four!",
          [T("reach", target="domus_flau_arena", text="Go to the Domus Flau gate for the water sphere"),
           T("hit", count=40, text="Force rivals past the boundary (land 40 spells)"),
           T("action", target="dodge", count=12, text="Ride clear of incoming waves (dodge 12 times)")],
          50000),
        Q("day_five_last_team", ARC13_QUEST_TITLES["day_five_last_team"], H,
          "Defeat the reigning champions in the grand final across the streets of Kingsbloom.",
          "Five days come down to one final battle. Bring down the Tiger Guild Champion and claim the banner over Domus Flau.",
          "Victory! Wait—why is the palace sky turning violet?",
          [boss("minecraft:vindicator", ARC13_MINIBOSS_TIGER, "miniboss", 1.35, "F2D45C", at="crocus_capital"),
           T("hit", count=45, text="Outlast the reigning champions (land 45 spells)")],
          50000, size=2, cache="epic"),
        Q("the_eclipse_gate", ARC13_QUEST_TITLES["the_eclipse_gate"], H,
          "Confront the traveller whose warning hides a darker plan at the Eclipse Gate.",
          "A stranger from a ruined future pushed the palace to open the Eclipse Gate. Stop them at the plaza before the doors swing wide!",
          "Too late—the gate cracked wide open, and shadows with wings are spilling through!",
          [T("reach", target="eclipse_gate_plaza", text="Race to the Eclipse Gate plaza"),
           boss("minecraft:evoker", ARC13_MINIBOSS_TRAVELLER, "miniboss", 1.3, "1E1E30", at="eclipse_gate_plaza"),
           T("collect", target="arcaneguilds:lacrima_shard", count=10, text="Gather 10 lacrima shards to jam the gate locks")],
          50000, size=2),
        Q("night_of_seven_dragons", ARC13_QUEST_TITLES["night_of_seven_dragons"], H,
          "Repel the Dragon of the Eclipse and slam the gate shut before Kingsbloom burns.",
          "The gate unleashed ancient beasts upon the night sky. Stand with every guild in Kingsbloom and bring down the Dragon of the Eclipse!",
          "The gate shuts with a thunderclap. Dawn breaks over the Flower Capital, and the banner is yours.",
          [boss("minecraft:hoglin", ARC13_BOSS_NAME, "boss", 2.2, "4A2A7A", at="eclipse_gate_plaza"),
           T("talk", target=H, text="Report back to the Games Herald")],
          50000, size=3, cache="legendary", item_satchel="epic", scrolls=["pool"],
          cosmetics=["cape_grand_banner"], flags=["arc_grand_magic_games_done"]),
    ])


# ---------------------------------------------------------------- Arc 14: Sun Village (rating 473)
def build_arc14():
    npc(ARC14_GIVER_ID, ARC14_GIVER_TITLE, "village_elder", "68B078",
        ["When a Wizard Saint asks a guild for help, the whole mountain listens.",
         "An old flame never truly dies while someone still remembers it."])
    S = ARC14_GIVER_ID
    chapter("sun_village", ARC14_TITLE, 14, 473, "grand_magic_games",
            "Sent by one of the Ten Wizard Saints to a frozen giants' village, you clash with treasure hunters and Succubus Eye to rekindle the Eternal Flame.", [
        Q("the_saints_request", ARC14_QUEST_TITLES["the_saints_request"], S,
          "Accept a quiet request from one of the Ten Wizard Saints.",
          "A village of giants was encased in solid ice overnight. Prove you can carry a Saint's commission and set out.",
          "Follow the frost line straight into the mountains—and keep warm.",
          [T("talk", target=S, text="Listen to the Forest Saint's request"),
           T("rating", count=473, text="Reach power rating 473")],
          50000),
        Q("a_village_under_ice", ARC14_QUEST_TITLES["a_village_under_ice"], S,
          "Survey the frozen halls of Emberhearth and gather loose samples of the strange frost.",
          "Nothing natural freezes giants mid-stride. Scoop up loose frost from the ground around Emberhearth and test how it reacts to your magic.",
          "This frost smells like demon-touched ice—and treasure hunters already broke inside.",
          [T("reach", target="sun_village_hall", text="Enter the frozen halls of Emberhearth"),
           T("collect", target="minecraft:snowball", count=16, text="Scoop up 16 handfuls of the strange frost"),
           T("hit", count=25, text="Test the strange frost with your magic (land 25 spells)")],
          50000),
        Q("treasure_hunters_in_the_halls", ARC14_QUEST_TITLES["treasure_hunters_in_the_halls"], S,
          "Drive out the treasure-hunting band trying to steal the village's unlit flame.",
          "A crew of tomb raiders heard rumours of an undying flame and brought explosives to pry it loose. Stop their chief inside the hall!",
          "Their chief backed off, cursing that something worse is waiting in the square.",
          [boss("minecraft:pillager", ARC14_MINIBOSS_CHIEF, "miniboss", 1.35, "A8682A", at="sun_village_hall"),
           T("kill", target="any", count=22, text="Clear 22 raiders lurking through the frozen halls")],
          50000, size=2, cache="epic"),
        Q("turned_young", ARC14_QUEST_TITLES["turned_young"], S,
          "Survive a spell that turns fighters into children while dodging the hammer hunter.",
          "A strange curse is shrinking mages back to childhood right inside the hall! Stay agile until the hammer-wielding hunter swings himself off balance.",
          "The shrinking curse wore off—good thing you never stopped moving.",
          [boss("minecraft:vindicator", ARC14_MINIBOSS_HAMMER, "miniboss", 1.3, "7C8A98", at="sun_village_hall"),
           T("action", target="dodge", count=12, text="Weave clear of the shrinking curse (dodge 12 times)")],
          50000, size=2),
        Q("shadows_of_succubus_eye", ARC14_QUEST_TITLES["shadows_of_succubus_eye"], S,
          "Push back the dark guild Succubus Eye before they claim the village square.",
          "The dark guild Succubus Eye pulled the strings behind the raiders. Break their warlord holding Emberhearth's square!",
          "Succubus Eye scatters, whispering about a demon from the Dark Cube who cursed the flame.",
          [boss("minecraft:witch", ARC14_MINIBOSS_WARLORD, "miniboss", 1.35, "8A1E5A", at="sun_village_square"),
           T("kill", target="any", count=24, text="Drive off 24 shadows around the village square")],
          50000, size=2, cache="epic"),
        Q("the_eternal_flame", ARC14_QUEST_TITLES["the_eternal_flame"], S,
          "Reach the cold altar of the Eternal Flame and feed it fresh sparks.",
          "Climb to the frozen altar at the heart of Emberhearth. Gather ember dust and steady your Mana beside the extinguished brazier.",
          "Wait—the embers aren't just fire. A voice is waking inside the ash.",
          [T("reach", target="eternal_flame_altar", text="Climb to the Eternal Flame altar"),
           T("collect", target="minecraft:blaze_powder", count=8, text="Bring 8 blaze powder to feed the brazier"),
           T("action", target="charge_mana", count=5, text="Channel steady warmth into the altar (charge Mana 5 times)")],
          50000),
        Q("memory_of_the_flame_dragon", ARC14_QUEST_TITLES["memory_of_the_flame_dragon"], S,
          "Clear the frozen echoes guarding the flame dragon's waking memory.",
          "The Eternal Flame is the lingering memory of a flame dragon! Shatter the frost echoes locking it down so the ice can finally melt.",
          "The village thaws in a single golden wave—and a furious shadow drops onto the altar!",
          [boss("minecraft:stray", "Frozen Echo", "minion", 1.1, "7CE8FF", count=6, at="eternal_flame_altar",
                text="Shatter 6 Frozen Echoes around the altar"),
           T("hit", count=60, text="Melt the lingering frost seal (land 60 spells)")],
          50000, size=2),
        Q("the_demon_of_regression", ARC14_QUEST_TITLES["the_demon_of_regression"], S,
          "Defeat the Demon of Regression behind the curse on Emberhearth.",
          "A demon linked to the Dark Cube steps onto the altar to snuff the dragon's memory for good. End the Demon of Regression right here!",
          "The Eternal Flame blazes tall again, and the giants wake free. Yet a darker shadow waits in the Dark Cube.",
          [boss("minecraft:piglin_brute", ARC14_BOSS_NAME, "boss", 1.65, "5A1838", at="eternal_flame_altar"),
           T("talk", target=S, text="Return to the Forest Saint")],
          50000, size=3, cache="legendary", item_satchel="legendary", scrolls=["pool"],
          flags=["arc_sun_village_done"]),
    ])


if __name__ == '__main__':
    build_arc12()
    build_arc13()
    build_arc14()
    print('ok')
