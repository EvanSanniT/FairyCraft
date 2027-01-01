#!/usr/bin/env python3
"""Generate the four original-named side story chapters (False Dragon, Starlight Clock,
Eclipsed Gates, Sixfold Fracture). Every quest sets turn_in="" so it completes right
where the player stands, and computes Jewel rewards using tools/data/quest_pay.py.

Run from the repo root:
    python3 tools/data/side_stories.py
"""
from __future__ import annotations

import json
from pathlib import Path

import quest_pay

ROOT = Path(__file__).resolve().parents[2]
QUESTS = ROOT / "common/src/main/resources/data/arcaneguilds/quests"
NPCS = ROOT / "common/src/main/resources/data/arcaneguilds/quest_npcs"
QUEST_TEX = ROOT / "common/src/main/resources/assets/arcaneguilds/textures/entity/quest"
STORY_TEX = ROOT / "common/src/main/resources/assets/arcaneguilds/textures/entity/story"


def defeat(target: str, name: str, role: str, count: int, look: str, style: str,
           scale: float | None = None, tint: str | None = None, extra: str | None = None,
           text: str | None = None) -> dict:
    t: dict = {
        "type": "defeat",
        "target": target,
        "name": name,
        "role": role,
        "count": count,
        "look": look,
        "style": style,
    }
    if scale is not None:
        t["scale"] = scale
    if tint is not None:
        t["tint"] = tint
    if extra:
        t["extra"] = extra
    if text:
        t["text"] = text
    return t


def collect(item: str, count: int, text: str | None = None) -> dict:
    t: dict = {"type": "collect", "target": item, "count": count}
    if text:
        t["text"] = text
    return t


def craft(item: str, count: int, text: str | None = None) -> dict:
    t: dict = {"type": "craft", "target": item, "count": count}
    if text:
        t["text"] = text
    return t


def quest(qid: str, title: str, giver: str, rating: int, summary: str, start: str, done: str,
          tasks: list[dict], size: int = 1, x: int = 0, y: int = 0, requires: list[str] | None = None,
          **extra_rewards) -> dict:
    q: dict = {
        "id": qid,
        "title": title,
        "giver": giver,
        "turn_in": "",
        "rating": rating,
        "size": size,
        "x": x,
        "y": y,
        "summary": summary,
        "start": start,
        "done": done,
        "tasks": tasks,
        "rewards": {"jewel": 20000},
    }
    if requires:
        q["requires"] = requires
    q["rewards"].update(extra_rewards)
    return q


def build_chapter(cid: str, title: str, order: int, rating: int, summary: str,
                  quests: list[dict]) -> dict:
    prev: str | None = None
    for i, q in enumerate(quests):
        q["x"] = i
        q["y"] = i % 2
        if prev and "requires" not in q:
            q["requires"] = [prev]
        q["rewards"]["jewel"] = quest_pay.jewel(q["rating"], quest_pay.effort(q, cid))
        prev = q["id"]
    return {
        "title": title,
        "kind": "side",
        "order": order,
        "rating": rating,
        "summary": summary,
        "quests": quests,
    }


def chapters() -> dict[str, dict]:
    return {
        "side_false_dragon": build_chapter(
            "side_false_dragon",
            "The False Dragon",
            order=53,
            rating=110,
            summary="A renegade artificer hides an iron furnace in the hills and plans to wake a metal dragon powered by stolen fire shards.",
            quests=[
                quest(
                    "rumors_at_the_inn",
                    "Rumors at the Inn",
                    "lacrima_smith",
                    110,
                    "Drive off the artificer's scouts sneaking around the roads.",
                    "A tinkerer bought out an old mountain inn and locked the shutters. Her scouts are stealing coal and lamp oil off the road.",
                    "Those brass badges carry a furnace stamp. The real forge can't be far.",
                    [defeat("arcaneguilds:story_mage", "Artificer's Scout", "minion", 5,
                            "dark_guild_brawler", "brawler", extra="hood",
                            text="Defeat 5 Artificer's Scouts")],
                ),
                quest(
                    "stolen_fire_shards",
                    "Stolen Fire Shards",
                    "lacrima_smith",
                    120,
                    "Break the furnace guards and recover the stolen shards.",
                    "She stripped three crates of raw lacrima from my cart. Stop her guards and grab what shards you can.",
                    "Enough crystal to keep a workshop burning for a winter. Someone built something huge down there.",
                    [defeat("arcaneguilds:story_mage", "Furnace Guard", "minion", 4,
                            "fire_element_mage", "fire", extra="shoulder",
                            text="Defeat 4 Furnace Guards"),
                     collect("minecraft:amethyst_shard", 8, "Recover 8 stolen lacrima shards")],
                ),
                quest(
                    "blueprints_in_the_ash",
                    "Blueprints in the Ash",
                    "lacrima_smith",
                    125,
                    "Stop the couriers carrying furnace plans and salvage their iron plates.",
                    "My guildmates caught wind of courier packs leaving the ridge. Take the raiders down and bring back the spare iron plating.",
                    "These sketches show fire-fed ribs around an iron spine. She's copying dragon bone out of boiler plate.",
                    [defeat("arcaneguilds:story_mage", "Boiler Courier", "minion", 4,
                            "phantom_raider", "fire", extra="hood,cape",
                            text="Defeat 4 Boiler Couriers"),
                     collect("minecraft:iron_ingot", 8, "Recover 8 forged iron plates")],
                ),
                quest(
                    "the_hidden_kiln",
                    "The Hidden Kiln",
                    "lacrima_smith",
                    130,
                    "Topple the furnace overseer guarding the artificer's kiln.",
                    "The kiln smokes all night now. Bring down the overseer before the boiler seals.",
                    "The pressure dropped—and something inside the iron shell just roared awake.",
                    [defeat("arcaneguilds:story_mage", "Kiln Tender", "minion", 4,
                            "eisenwald_grunt", "brawler", extra="hood",
                            text="Defeat 4 Kiln Tenders"),
                     defeat("arcaneguilds:story_mage", "Furnace Overseer", "miniboss", 1,
                            "purgatory_captain", "fire", scale=1.25, tint="E86A2C", extra="shoulder,cape",
                            text="Defeat the Furnace Overseer")],
                    size=2,
                ),
                quest(
                    "the_false_dragon",
                    "The False Dragon",
                    "lacrima_smith",
                    145,
                    "Shatter the iron dragon built inside the hidden kiln.",
                    "No alloy beats a real dragon—don't let her test it on a town. Put the machine down.",
                    "The furnace cools and the gears fall still. No town burns under a counterfeit roar today.",
                    [defeat("arcaneguilds:story_beast", "The False Dragon", "boss", 1,
                            "dorma_anim", "fire", scale=2.4, tint="E86A2C",
                            text="Defeat the False Dragon")],
                    size=3,
                    cache="rare",
                    item_satchel="rare",
                ),
            ],
        ),
        "side_starlight_clock": build_chapter(
            "side_starlight_clock",
            "The Starlight Clock",
            order=54,
            rating=360,
            summary="A splinter choir gathers forbidden brass gears to reassemble an ancient clock that bends time and memory.",
            quests=[
                quest(
                    "the_missing_hand",
                    "The Missing Hand",
                    "gate_clocksmith",
                    360,
                    "Stop the chime raiders making off with clockwork parts.",
                    "My oldest bench gears vanished at midnight. Raiders in bell-marked cloaks ran east—stop them before they scatter.",
                    "Half the teeth are filed down to fit a much bigger dial.",
                    [defeat("arcaneguilds:story_mage", "Chime Raider", "minion", 5,
                            "cult_raider", "speed", extra="hood,cape",
                            text="Defeat 5 Chime Raiders")],
                ),
                quest(
                    "fragments_of_the_dial",
                    "Fragments of the Dial",
                    "gate_clocksmith",
                    375,
                    "Assemble a tuning dial and push past the vault sentinels.",
                    "Forge a simple brass clock to track the resonance, then clear the sentinels hanging around the old bell tower.",
                    "The hand points straight through the stone. They're locking the final gear in place.",
                    [craft("minecraft:clock", 1, "Craft a brass tuning clock"),
                     defeat("arcaneguilds:story_mage", "Vault Sentinel", "minion", 4,
                            "shade_soldier", "shades", extra="hood",
                            text="Defeat 4 Vault Sentinels")],
                ),
                quest(
                    "chime_of_borrowed_hours",
                    "Chime of Borrowed Hours",
                    "gate_clocksmith",
                    382,
                    "Silence the bell-keepers holding the outer chimes.",
                    "Three outer chimes are still spinning in reverse. Stop the keepers before they sync with the main dial.",
                    "Two chimes slowed, one shattered—now the winding hall stands open.",
                    [defeat("arcaneguilds:story_mage", "Outer Bell-Keeper", "minion", 5,
                            "cult_raider", "time", extra="cape",
                            text="Defeat 5 Outer Bell-Keepers")],
                ),
                quest(
                    "the_reborn_choir",
                    "The Reborn Choir",
                    "gate_clocksmith",
                    390,
                    "Break the two captains leading the reborn choir.",
                    "Two captains guard the winding hall—one sings with echoes of stopped hours, the other fights with a pendulum blade.",
                    "Both bells cracked. Only the warden holding the mainspring stands between us and silence.",
                    [defeat("arcaneguilds:story_mage", "Voice of the Bell", "miniboss", 1,
                            "dream_sleeper", "time", scale=1.2, tint="C59BFF", extra="cape,staff",
                            text="Defeat the Voice of the Bell"),
                     defeat("arcaneguilds:story_mage", "Blade of the Pendulum", "miniboss", 1,
                            "crimson_duelist", "sword", scale=1.2, tint="B87333", extra="cape,sword",
                            text="Defeat the Blade of the Pendulum")],
                    size=2,
                ),
                quest(
                    "the_final_chime",
                    "The Final Chime",
                    "gate_clocksmith",
                    410,
                    "Stop the warden before the Starlight Clock completes its last turn.",
                    "If the minute hand locks at twelve, hours will tear loose across the valley. Break the warden and hush the dial.",
                    "The hands drop slack and the air stops humming. Time keeps its honest pace again.",
                    [defeat("arcaneguilds:story_mage", "Warden of the Starlight Clock", "boss", 1,
                            "pandemonium_keeper", "time", scale=1.65, tint="B090F0", extra="cape,horns,staff",
                            text="Defeat the Warden of the Starlight Clock")],
                    size=3,
                    cache="epic",
                    item_satchel="rare",
                ),
            ],
        ),
        "side_eclipsed_gates": build_chapter(
            "side_eclipsed_gates",
            "The Eclipsed Gates",
            order=55,
            rating=435,
            summary="A dark eclipse warps the astral gates, turning loyal star spirits wild until someone breaks the shadow crown.",
            quests=[
                quest(
                    "unsettled_stars",
                    "Unsettled Stars",
                    "celestial_mage_ally",
                    435,
                    "Calm the astral shades spilling through cracked star gates.",
                    "My keys rattle on their ring even indoors. Something eclipsed the gate sky—beat back the shades before they break the latch.",
                    "Their light runs cold and violet. The gate spirits themselves are being bent out of shape.",
                    [defeat("arcaneguilds:story_mage", "Eclipsed Shade", "minion", 6,
                            "graveyard_specter", "spirit", extra="hood",
                            text="Defeat 6 Eclipsed Shades")],
                ),
                quest(
                    "shattered_sigils",
                    "Shattered Sigils",
                    "celestial_mage_ally",
                    450,
                    "Defeat the twin mirror spirit and the raging tide spirit.",
                    "Two astral guardians broke their own contracts and struck out at the road. Remind them who they used to be.",
                    "Their sigils dimmed back to silver. Only the deeper gatekeepers remain under the shadow.",
                    [defeat("arcaneguilds:story_mage", "Mirror of the Twins", "miniboss", 1,
                            "ribbon_mage", "speed", scale=1.2, tint="8AD4FF", extra="cape",
                            text="Defeat the Mirror of the Twins"),
                     defeat("arcaneguilds:story_mage", "Fury of the Tides", "miniboss", 1,
                            "water_element_mage", "water", scale=1.25, tint="2C82C9", extra="cape,staff",
                            text="Defeat the Fury of the Tides")],
                    size=2,
                ),
                quest(
                    "scales_of_the_eclipse",
                    "Scales of the Eclipse",
                    "celestial_mage_ally",
                    458,
                    "End the warped judgement of the balance spirit.",
                    "The balance spirit tilts every duel against honest mages while the eclipse holds. Break its false scales.",
                    "The weights level back out. Ahead, the gilded lion waits at the gate.",
                    [defeat("arcaneguilds:story_mage", "Judge of the Eclipse", "miniboss", 1,
                            "masked_time_mage", "holy", scale=1.25, tint="D4AF37", extra="cape,staff",
                            text="Defeat the Judge of the Eclipse")],
                    size=2,
                ),
                quest(
                    "the_gilded_duel",
                    "The Gilded Duel",
                    "celestial_mage_ally",
                    465,
                    "Push past the gatekeepers and subdue the eclipsed lion.",
                    "The lion spirit always guarded the gate's pride, and now it bars everyone equally. Stand your ground and win the duel.",
                    "The lion nods once and fades into clean starlight. Beyond it waits the crowned shadow.",
                    [defeat("arcaneguilds:story_mage", "Gate Keeper", "minion", 4,
                            "towers_holy_mage", "spirit", extra="cape",
                            text="Defeat 4 Gate Keepers"),
                     defeat("arcaneguilds:story_mage", "Eclipsed Lion", "miniboss", 1,
                            "lion_spirit", "holy", scale=1.35, tint="F5C542", extra="shoulder,cape",
                            text="Defeat the Eclipsed Lion")],
                    size=2,
                ),
                quest(
                    "crown_of_the_eclipsed_realm",
                    "Crown of the Eclipsed Realm",
                    "celestial_mage_ally",
                    485,
                    "Break the eclipsed sovereign ruling behind the shadowed gate.",
                    "All twelve gates tremble under one borrowed crown. Shatter it so the stars return to their true oaths.",
                    "The shadow crown cracks into bright dust, and every key warms in its ring once more.",
                    [defeat("arcaneguilds:story_mage", "The Eclipsed Sovereign", "boss", 1,
                            "black_flame_god", "dark_demon", scale=1.85, tint="4B2E83", extra="cape,horns,sword",
                            text="Defeat the Eclipsed Sovereign")],
                    size=3,
                    cache="epic",
                    item_satchel="epic",
                ),
            ],
        ),
        "side_sixfold_fracture": build_chapter(
            "side_sixfold_fracture",
            "The Sixfold Fracture",
            order=56,
            rating=500,
            summary="A fractured seal inside the ruined prayer grounds wakes a darker personality sworn to unmake every guild bond.",
            quests=[
                quest(
                    "echoes_of_the_six",
                    "Echoes of the Six",
                    "guild_alliance_envoy",
                    500,
                    "Clear the cultists probing the cracked prayer seal.",
                    "Our alliance scouts heard chanting from the old ruins again. Clear out the disciples before the seal snaps.",
                    "They aren't trying to wake the walking city—they're trying to wake the mind that kept it locked.",
                    [defeat("arcaneguilds:story_mage", "Fracture Disciple", "minion", 6,
                            "moon_drip_cultist", "shades", extra="hood",
                            text="Defeat 6 Fracture Disciples")],
                ),
                quest(
                    "broken_restraints",
                    "Broken Restraints",
                    "guild_alliance_envoy",
                    515,
                    "Put down two echoed wardens defending the fractured seal.",
                    "Two shades spun straight out of the seal's poison and earth bands. Break both before the third chain gives.",
                    "Two restraints gone quiet—and the ground trembles under a far heavier voice.",
                    [defeat("arcaneguilds:story_mage", "Whisper of Venom", "miniboss", 1,
                            "venom_serpent_rider", "poison", scale=1.25, tint="5A8F32", extra="cape,hood",
                            text="Defeat the Whisper of Venom"),
                     defeat("arcaneguilds:story_mage", "Breaker of Horizons", "miniboss", 1,
                            "earth_treasure_hunter", "earth", scale=1.25, tint="8B6B3A", extra="shoulder",
                            text="Defeat the Breaker of Horizons")],
                    size=2,
                ),
                quest(
                    "the_hollow_seal",
                    "The Hollow Seal",
                    "guild_alliance_envoy",
                    530,
                    "Overcome the rune tactician and sentries inside the hollow seal.",
                    "One herald keeps the seal inverted with black runes. Cut through his sentries and shatter the circle.",
                    "The inverted runes vanish. Nothing holds the Seal-Breaker back now—ready your strongest spells.",
                    [defeat("arcaneguilds:story_mage", "Unmade Sentry", "minion", 5,
                            "cube_soldier", "dark_demon", extra="hood",
                            text="Defeat 5 Unmade Sentries"),
                     defeat("arcaneguilds:story_mage", "Herald of Unmaking", "miniboss", 1,
                            "stone_eye_tactician", "runes", scale=1.3, tint="7B68EE", extra="cape,staff",
                            text="Defeat the Herald of Unmaking")],
                    size=2,
                ),
                quest(
                    "genesis_of_ruin",
                    "Genesis of Ruin",
                    "guild_alliance_envoy",
                    555,
                    "Defeat the Seal-Breaker before his unmaking light consumes the guild.",
                    "He calls himself the end of every promise. Stand together, stand firm, and silence him for good.",
                    "The dark light dissolves into ordinary wind. The sixfold seal holds—and every guild stands intact.",
                    [defeat("arcaneguilds:story_mage", "The Seal-Breaker", "boss", 1,
                            "nirvana_master", "dark_demon", scale=1.8, tint="231032", extra="cape,horns,staff",
                            text="Defeat the Seal-Breaker")],
                    size=3,
                    cache="epic",
                    item_satchel="epic",
                    scrolls=["pool"],
                ),
            ],
        ),
    }


def validate(data: dict[str, dict]) -> None:
    for cid, ch in data.items():
        for q in ch["quests"]:
            assert q["turn_in"] == "", f"{cid}/{q['id']} must finish in place"
            assert (NPCS / f"{q['giver']}.json").exists(), f"missing npc {q['giver']}"
            for t in q["tasks"]:
                if t["type"] == "defeat":
                    if t["target"] == "arcaneguilds:story_mage":
                        assert (QUEST_TEX / f"{t['look']}.png").exists(), f"missing quest skin {t['look']}"
                    elif t["target"] == "arcaneguilds:story_beast":
                        assert t["look"] == "dorma_anim" or (STORY_TEX / f"{t['look']}.png").exists(), f"missing beast {t['look']}"


def main() -> None:
    data = chapters()
    validate(data)
    for cid, ch in data.items():
        out = QUESTS / f"{cid}.json"
        out.write_text(json.dumps(ch, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        print(f"wrote {out.name}: {len(ch['quests'])} quests")


if __name__ == "__main__":
    main()
