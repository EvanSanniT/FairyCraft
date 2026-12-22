"""Step 4.14: story arcs 12-14 (X791, Grand Magic Games, Sun Village).
Names from NAMES-4.14.md (sections 1-3, origin/claude/project-thread-esmzyt).
Keep all player-facing names in the constants below so any approval edit is one change.
Bosses and people use descriptive titles only. Run from the repo root: python3 tools/data/story414.py"""
import json

ROOT = 'common/src/main/resources/data/arcaneguilds'

# ---------------------------------------------------------------- Names (NAMES-4.14.md, section 1)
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
    "home_from_tenrou": "Home from Tenrou",
    "three_months_in_one_day": "Three Months in One Day",
    "unlocking_second_origin": "Unlocking the Second Origin",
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
            "Seven years after Tenrou Island vanished, a shrunken guild struggles under Twilight Ogre's debts until the sleepers return and train to reclaim their strength.", [
        Q("seven_years_gone", ARC12_QUEST_TITLES["seven_years_gone"], C,
          "Hear how the town changed during the seven missing years.",
          "Everyone thought the island was gone for good. Walk with me and see what's left of Magnolia's strongest hall.",
          "We never closed the doors, even when the crowd stopped coming.",
          [T("talk", target=C, text="Hear what seven years changed"),
           T("reach", target="magnolia_windmill_hall", text="Visit the small windmill guild hall")],
          3600),
        Q("windmill_guild_hall", ARC12_QUEST_TITLES["windmill_guild_hall"], C,
          "Help patch up the little windmill building the guild works from now.",
          "The roof leaks, the lamp oil runs low, and the old hall isn't ours anymore. Bring timber and iron so we can keep the place standing.",
          "Good as new—well, sturdy enough to outlast another storm.",
          [T("collect", target="minecraft:oak_planks", count=16, text="Bring 16 oak planks to patch the windmill"),
           T("collect", target="minecraft:iron_ingot", count=6, text="Bring 6 iron ingots for the frame"),
           T("action", target="charge_mana", count=3, text="Steady the ward lamp (charge Mana 3 times)")],
          3700),
        Q("debts_to_twilight_ogre", ARC12_QUEST_TITLES["debts_to_twilight_ogre"], C,
          "Stop Twilight Ogre's collectors from harassing the guild's neighbours.",
          "They lent us coin when times turned sour and double the fee every month. Their collector is roughing up the street right outside.",
          "That shut them up for a night—though their boss won't let it slide.",
          [boss("minecraft:pillager", ARC12_MINIBOSS_COLLECTOR, "miniboss", 1.25, "8A3B1E", at="twilight_ogre_hall"),
           T("kill", target="any", count=18, text="Drive off 18 prowlers hanging around the debt sheet")],
          3850, size=2, cache="epic"),
        Q("collectors_at_the_door", ARC12_QUEST_TITLES["collectors_at_the_door"], C,
          "Push back Twilight Ogre's heavy bruisers when they come knocking for the hall.",
          "They brought clubs to take the windmill deeds. Stand firm beside our banner and hold the doorstep.",
          "Bruisers sent packing. Still, their leader is waiting in person.",
          [boss("minecraft:vindicator", ARC12_MINIBOSS_BRUISER, "miniboss", 1.3, "7A4424", count=2, at="magnolia_windmill_hall"),
           T("hit", count=35, text="Keep them off the threshold (land 35 spells)")],
          4000, size=2),
        Q("home_from_tenrou", ARC12_QUEST_TITLES["home_from_tenrou"], C,
          "Clear Twilight Ogre's hall and send their boss packing when the sleepers finally walk home.",
          "The islanders are back—every last one of them! Now finish settling our debt with Twilight Ogre's Boss once and for all.",
          "The bullying ends today. Magnolia remembers who we are.",
          [boss("minecraft:zombified_piglin", ARC12_BOSS_NAME, "boss", 1.45, "9E3D22", at="twilight_ogre_hall"),
           T("talk", target="guild_master", text="Welcome the Guild Master back home")],
          4400, size=3, turn_in="guild_master", cache="legendary", item_satchel="epic", scrolls=["pool"]),
        Q("three_months_in_one_day", ARC12_QUEST_TITLES["three_months_in_one_day"], C,
          "Train hard inside the Celestial Spirit World before the clock catches up.",
          "Seven years left everyone rusty, and the Games start in three months. One day among the stars costs three months out here—make every second count.",
          "The training stuck, even after the stars spat us back three months later.",
          [T("reach", target="spirit_world_training_ground", text="Step onto the starlit training ground"),
           T("kill", target="any", count=30, text="Spar through the starlight waves (30 monsters)"),
           T("action", target="dodge", count=10, text="Sharpen your footwork (dodge 10 times)")],
          4150, size=2, cache="epic"),
        Q("unlocking_second_origin", ARC12_QUEST_TITLES["unlocking_second_origin"], C,
          "Push past your limits to awaken the hidden well of Mana lost to seven years.",
          "There's a second vessel sleeping inside every mage. Hold your focus until it cracks open and proves we're ready for the capital.",
          "Your reserves feel deeper than ever. The Flower Capital is waiting.",
          [T("rating", count=354, text="Reach power rating 354"),
           T("hit", count=50, text="Pour everything into the awakening (land 50 spells)"),
           T("collect", target="arcaneguilds:lacrima_shard", count=8, text="Gather 8 lacrima shards to seal the training")],
          4500, size=2, scrolls=["pool"], flags=["x791_complete"]),
    ])


if __name__ == '__main__':
    build_arc12()
    print('ok')
