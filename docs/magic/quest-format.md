# Quest data format (step 4.3)

Quests are data: no code is needed for a new chapter. This is the format Gemini uses for the story chapters (4.4, 4.11, 4.14, 4.15) and for the other quests.

## Files

- `common/src/main/resources/data/arcaneguilds/quests/<chapter>.json`: one chapter and its quests. The chapter id is the file name.
- `common/src/main/resources/data/arcaneguilds/quest_npcs/<person>.json`: one quest giver.
- Examples: `how_it_works.json` (tutorial) and `hakobe.json` (story chapter 1).

## Chapter

| Field | Meaning |
|---|---|
| `title` | Shown in the Quest Book. |
| `kind` | `story`, `side`, `tutorial`, `daily` or `weekly`. Daily and weekly quests can be done again each UTC day or week. |
| `repeatable` | Optional boolean (`false`). Lets a `side` chapter refresh each UTC day like the job board. |
| `order` | Story order, 1 to 15 (plan section 3). |
| `rating` | The power rating the chapter opens at (prestige × 100 + level). For story chapters, use the plan's table (`QuestRating.ARCS`). |
| `budget_to` | Optional. The rating the chapter's XP budget runs to. By default it is the next story chapter's rating. |
| `summary` | One or two lines for the book. |
| `requires` | Chapter ids that must be fully done first. |
| `quests` | The quests, in order. |

## Quest

| Field | Meaning |
|---|---|
| `id` | Short id, unique in the chapter. The full id is `<chapter>/<id>`. |
| `title`, `summary` | Shown in the book. |
| `giver` | The person who offers it (a `quest_npcs` id). Talking to them starts it. |
| `turn_in` | The person who takes it in (defaults to the giver). If empty, it finishes by itself when the last task is done. |
| `requires` | Quests that must be done first: a short id for this chapter, or a full id. |
| `rating` | Defaults to the chapter's rating. Players more than 10% under it are warned first, and can confirm by talking again. Named foes (mini-bosses and bosses) are meant to be 10 to 15% stronger than a mage of this rating, so it pays to come back stronger; `quest_fights.json` holds the numbers. |
| `size` | 1 normal, 2 big, 3 boss, 4 a finale. Season marks count it, and a finale pays the most. |
| `start`, `done` | What the giver says on start, and what the turn-in person says at the end. |
| `x`, `y` | Its node on the chapter's map in the Quest Book (small grid units). |
| `tasks` | Done in order: only the first unfinished task is live. |
| `rewards` | See below. |

## Tasks

Every task can have `text`, which replaces the generated line ("Defeat 4 Snow Vulcan").

| `type` | Fields | Done when |
|---|---|---|
| `talk` | `target`: person | The player talks to them. |
| `kill` | `target`: mob id, or `any` for any monster; `count` | The player kills that many. |
| `defeat` | `target`: mob id; `count`; `name`; `role` (`minion`, `miniboss`, `boss`); `at`: place; optional `scale` (float, sets `Attributes.SCALE`, clamped 0.25–4.0); optional `tint` (hex RGB like `"7CE8FF"`, glowing outline team colour + nameplate colour); optional `fx` (`"lightning"` for visual-only lightning strikes that never damage or change terrain) | The quest raises its own foes, scaled to the quest's rating (mini-boss +5%, boss +10%), at the place once the player is within 64 blocks of it, or around the player if the place isn't set. They come back if they're lost. |
| `collect` | `target`: item id; `count` | The player carries them. They are taken on turn-in. |
| `craft` | `target`: item id; `count` | The player crafts them in a crafting grid (including shift-click) or assembles them at the Engineering Bench / Refinery while the quest is active. |
| `reach` | `target`: place | The player stands inside the place. |
| `hit` | `count`; tutorial quests can add `target` (mob id) and `name` | The player lands that many spells. With a `target`, a glowing practice target stands in front of them until the step is done. |
| `action` | `target`: `pick_spell`, `cast_spell`, `dodge`, `charge_mana`, `quest_book`, `guide` or `wear_armour`; `count` | The player does it that many times: picks another spell, casts one, dodges, presses the charge key, opens the Quest Book, opens the Guide tab or a `/guide` topic, or wears a piece of FairyCraft armour. |
| `gate` | `target`: `any` (any of the nine keepers) or `king`; `count` | The player is there when a keeper of the Cube falls. |
| `face` | `count` | The player helps silence that many Faces. A live `face` task starts a Face countdown by itself (`FaceCountdown`). |
| `find` | `target`: `land:` and an outer province, `far:` and blocks from the city, `ruin`, `dungeon`, `treasure`, `night`, `deep` or `peak`; `count` | The player gets there, or finds that many. Later steps then happen round them. |
| `scene` | `target`: `clues`, `accuse`, `escort`, `sneak`, `seal`, `arrest`, `crates`, `vault`, `smuggle`, `rescue`, `hold` or `horde`; `count`; optional `name`, `look`, `extra`, `style`, `role` | The scene is played to its end (`QuestScenes`). It stands round the player in the open. `rescue`: beat the guards, free the captive (`name`, `look`) and walk them to the camp through two ambushes. `hold`: stand your ground for `count` waves of crooks; a `name` with a `look` leads the last one. `horde`: the same with beasts, `look` being the beast (`iron_boar`), `name` its leader. |
| `rating` | `count`: the rating | The player reaches it. |
| `bounty` | *(none)* | The player finishes this UTC week's server-wide hunt (`/bounty`). |

Places are named spots that staff set in the world with `/fc quest place <id> [radius]`. A place that isn't set yet doesn't block a quest: reach tasks pass, and foes gather around the player.

## Keys in text

Never write a key as a letter: players rebind them. Write `{key:cast}` in any quest or person text and each player reads their own key. FairyCraft keys: `cast`, `ledger` (the mage menu), `dodge_key`, `charge_mana_hold`, `exit_form` (transform), `swap_item`, `movement_form`. Minecraft keys: `sneak`, `chat`, `inventory`, `jump`, `use`, `attack`.

## Rewards

| Field | Meaning |
|---|---|
| `xp` | Optional. Leave it out for story quests: 55% of the chapter's budget is split by how hard each quest is. Other quests default to an eighth of a level per point of effort at their rating. |
| `jewel` | Jewel, paid into Jewel Economy's bank (the mage wallet without that mod). 100 J is worth 1 US dollar and every quest pays **20,000 to 50,000** (Brad, Dec 21 2026; checked by `QuestPaceTest`). Don't pick a number: run `python3 tools/data/quest_pay.py`, which sets it from the tasks and the rating (Evan, Dec 23 2026: easy quests must not pay like hard ones). Errands pay least, then gathering and crafting, hunting, mini-bosses, bosses (`QuestPay`). Tutorial lessons pay nothing until the last one, which pays 50,000. |
| `cache` | An armour cache: `common` to `legendary`. |
| `item_satchel` | A Magic Item Satchel (step 4.9): `common` to `legendary`. Opening it adds an item from the player's own magic. |
| `items` | `[{"id": "minecraft:bread", "count": 4}]` |
| `scrolls` | Spell Scrolls: a move id, or `pool` for a random pool move of the player's school. |
| `blueprints` | Vehicle or engine blueprint ids granted via `EngineeringBench.grantReward` (e.g. `["magic_mobile"]`). |
| `cosmetics` | Ids of looks for the My Look page, unlocked via `Wardrobe.grant` (e.g. `["outfit_festival_haori"]`). |
| `flags` | Story flags other systems read (`Quests.flag`). |
| `title` | A title the player earns. Original titles need Evan's approval. |

## Person

```json
{"title": "Mountain Hut Keeper", "look": "ranger", "colour": "B5D6E8", "idle": ["Keep to the ridge."]}
```

- `title`: always descriptive, never a character's name (Evan's rule).
- `look`: an outfit in `textures/entity/quest/`. Existing outfits: guild_master, guild_mage, barkeep, townsfolk, ranger, rune_knight and village_elder. Add more with `tools/art/quest_skins.py`.
- `idle`: lines the person says when they have nothing for the player.

## Checks

`QuestPaceTest` (JUnit) fails on broken links: unknown people, requirements or chapters. It also fails if a story chapter's XP doesn't carry a player to the next chapter within 10%. `/fc quest info` lists the same problems in game.

## Parties and repeats (Evan, Dec 19 2026)

- The party is the one `/party` makes (Brad's, `land/Parties`). A party and a Tartaros raid can be 6, but a quest is shared by at most **4**: the player and their 3 nearest mates.
- Members within 64 blocks, in the same world, share kill and quest-foe credit.
- When one member finishes a quest, every member there who is on it finishes too. Nothing is split: each member gets the full XP and rewards, by their own first-clear and repeat rules.
- A member who already finished the quest and came to help gets the repeat XP for it.
- Redoing a story or non-repeatable side quest: each clear after the first pays half the XP of the one before (100%, 50%, 25%, ... down to 10%). Items, Jewel, caches, satchels, scrolls, blueprints and titles come only with the first clear.
- Repeating a daily, weekly or `repeatable: true` side chapter on a **new** UTC reset stamp: pays **full XP** (with falloff and catch-up still applied) and **Jewel** every time. Armour caches, items, scrolls, blueprints and titles stay first-clear only, and a player cannot repeat the same job inside the same reset stamp.

## The tutorial (`"kind": "tutorial"`)

- A player who picks their very first magic starts `how_it_works/first_spells` by themselves, once; where the Training Grounds stand, chat offers the way there instead and the lesson starts on arrival. Existing mages and staff resets don't; they can type `/guide tutorial`.
- If a tutorial quest's giver hasn't been placed, it starts by itself after the quest before it. If its `turn_in` person hasn't been placed, it finishes on its last task.
- A tutorial `talk` task with someone who hasn't been placed is skipped.
- Each step is announced in chat and on the action bar, with a chime and a banner when it is done. The quest panel shows "step 2/3".
- With the Training Grounds built (`/fc quest setup`, landmark `training_grounds`), chat offers `/warp training`. On the grounds every lesson has its own stop: the arrow leads there, its steps start once the player arrives, and the next lesson starts when the last is handed in. Anywhere else lessons happen where the player stands. The stops are in `quest/TrainingGrounds.java`.
- Placing the person (`/fc quest npc guild_trainer`, `guild_master`) brings back the normal talk-to-them flow.

## Places staff must set

`/fc quest setup` places every person and place below in one go ([quest-world.md](quest-world.md)). Until staff place these spots with `/fc quest place <id> [radius]`, `reach` tasks auto-complete and `defeat` foes gather around the player. Every `reach` target in `data/arcaneguilds/quests/*.json` must be listed here (checked by `QuestPaceTest`).

- **Mt. Hakobe (`hakobe`):** `hakobe_trail`, `hakobe_ridge`, `hakobe_cave`
- **Daybreak (`daybreak`):** `daybreak_mansion_gate`, `daybreak_library`, `daybreak_courtyard` *(spawn-only: `daybreak_hall`)*
- **Eisenwald (`eisenwald`):** `eisenwald_station`, `oshibana_line`, `clover_canyon`, `clover_valley` *(spawn-only: `oshibana_station`)*
- **Galuna Island (`galuna_island`):** `galuna_shore`, `galuna_village`, `galuna_temple`
- **Phantom Lord (`phantom_lord`):** `phantom_approach`, `phantom_jupiter_room`, `phantom_summit` *(spawn-only: `phantom_hall_interior`)*
- **Loke (`loke`):** `spirit_grave_hill`, `spirit_gate_plaza`, `spirit_king_hall`. Nothing can be hurt in the Spirit World, so every fight there needs an arena file. A mage of any school whose next step is there crosses the gate without a key (`SpiritQuests`): `/drive`, `/spiritworld enter` or a Celestial Gate.
- **Tower of Heaven (`tower_of_heaven`):** `akane_resort_pier`, `heaven_tower_cells`, `heaven_tower_summit` *(spawn-only: `heaven_card_room`, `heaven_stairwell`, `heaven_keep_landing`)*
- **Battle of Fairy Tail (`battle_of_fairy_tail`):** `magnolia_guild_hall`, `magnolia_east_bridge`, `kardia_cathedral` *(spawn-only: `magnolia_central_avenue`, `magnolia_square`)*
- **Oración Seis (`oracion_seis`):** *(spawn-only: `worth_woodsea`, `nirvana_ruins`, `nirvana_core`)*
- **Edolas (`edolas_story`):** *(spawn-only, in Edolas: `edolas_forest_hideout`, `edolas_royal_city`)*. While a quest of this chapter is active, magic works in Edolas without an X-Ball; Mana only regenerates there after eating lacrima food.
- **Tenrou Island (`tenrou`):** *(spawn-only: `tenrou_beach`, `tenrou_great_tree`, `tenrou_airship`)*
- **X791 (`x791`):** `magnolia_windmill_hall`, `spirit_world_training_ground` *(spawn-only: `twilight_ogre_hall`)*
- **Grand Magic Games (`grand_magic_games`):** `crocus_capital`, `sky_labyrinth`, `domus_flau_arena`, `eclipse_gate_plaza`
- **Sun Village (`sun_village`):** `sun_village_hall`, `eternal_flame_altar` *(spawn-only: `sun_village_square`)*
- **Mastery Trials (`Trials`):** `trial_ground` *(optional: if unset or more than 64 blocks away, trials run around the player with no teleport; staff place the Trial Master with `/fc quest npc trial_master`)*
- **Side chapters (step 4.14):** `town_growth` (`magnolia_town_planner`), `guild_growth` (`guild_quartermaster`), and `lacrima_craft` (`lacrima_smith`) reuse `magnolia_guild_hall` and `kardia_cathedral`.
- **Tartaros (`tartaros`):** `cube_shadow` *(spawn-only: `councillor_house`, `first_face_canyon`)*
- **The outer towns (`side_acalypha`, `side_crocus`, `side_hosenka`, `side_shirotsume`, `side_onibus_play`, `side_clover`, `side_freesia`, `side_malba`, `side_balsam`, `side_margaret`, `side_oak`):** `crocus_square`, `oak_castle`. Their people stand in the towns `/fc quest setup` builds ([quest-world.md](quest-world.md#the-outer-towns-and-the-fiore-railway)); made by `tools/data/side_towns.py`.
- **The arena (Magnolia Magic Cup and Wizard Saint duels):** `cup_arena`, the middle of the arena floor, set with radius 24. Until it is set, no Cup opens and Saint duels can't start.

## Side arcs, hidden givers and landmarks (step 4.11)

- Eight original side arcs (`side_*.json`, made by `tools/data/sidearcs411.py`), each ending in its own boss. Their givers need placing with `/fc quest npc`: `harbour_lamplighter`, `road_warden`, `theatre_owner`, `carnival_barker`, `wyvern_ranch_keeper`, `worried_archivist` (the Falling Stars and Rival Guild arcs use `town_festival_steward` and `guild_master`).
- Hidden givers (`"hidden": true` in `quest_npcs`) never get a "!" or "?" and are never pointed at; players find them by exploring. Brad places each one at its landmark: `mountain_cave_hermit`, `sunken_shrine_priestess`, `lost_exceed_scout`, `caravan_ghost`, `dragon_grave_watcher`, `swamp_hag_of_the_reeds` (chapter `hidden_paths`).
- Landmark place ids (spawn-only, set with `/fc quest place <id> <radius>` once Brad builds them): `old_guild_hall_ruins`, `abandoned_lacrima_mine`, `dragon_grave`, `fallen_rune_tower`, `exceed_lookout`, `dark_guild_hideout`, `moonlit_shrine`, `wizards_crater`, plus `lighthouse_point`.

## Province stories, the rival and discoveries (second content pass)

- Twelve chapters `land_<biome>.json`, one for each outer province, ratings 35 to 560. Each giver stands at a landmark of the main story that had nobody to talk to (Railford Station, the old guild hall, Nirvana, the Eclipse Gate, the Sky Labyrinth, Twilight Ogre's hall, the mine, the shrine, the first Face, the flame altar, the airship, the Cube's shore), and several hand in or give the story quests that happen there.
- `side_rival.json`: one rival who comes back stronger six times, ratings 25 to 500, from the Duel Reporter in the Quest Village.
- Staff run `/fc quest setup` once after the update: it adds the new people to the landmarks that stand already.
- `/discoveries` lists landmarks, towns and provinces. The first visit to each pays Jewel and XP; 5, 12, 24, 36 and all of them pay a prize (`Discoveries.PRIZES`).
- Every request, daily and weekly on the board has a fight in it. Repeatable work far below a mage pays less Jewel, down to 40% (`QuestRating.payShare`).

## How hard story battles are (`quest_fights.json`)

`data/arcaneguilds/quest_fights.json` sets the foes of private story battles; `quest/StoryFights.java` applies it. Spells hit monsters ten times as hard and Minecraft stops health at 1,024, so without it every boss fell in one to three seconds.

| Key | What it does |
| --- | --- |
| `roles.<role>.health`, `damage` | Times the health and damage a foe of the quest's rating has. What doesn't fit in 1,024 becomes toughness: hits count for that much less. |
| `roles.<role>.easier_health` | Optional: this role's own share of its health at rating 1, instead of `easier`. Minions keep most of it, so that they stand two or three spells. |
| `roles.<role>.lasts` | Seconds of steady damage before the foe braces. Ten times the damage wins about twice as fast, never at once. |
| `roles.<role>.special_every`, `speed` | Ticks between big attacks, and the least speed it runs at. |
| `easier_until`, `easier` | Fights below this rating are softer, down to this share at rating 1. |
| `angry_below`, `angry_special` | Below this share of its health a boss's big attacks come faster. |

Mini-bosses and bosses jump after a mage who stays out of reach, show a health bar, and grow with the party. A foe that is stuck, out of sight or has fallen out leaps back to the nearest mage. Everybody starts a fight with full health and Mana.

**Testing them:** `./gradlew :neoforge:runFightPlaytestServer` sends bots through every story fight and writes `neoforge/build/fight-playtest/fights.tsv` (result, seconds, health left, where they got stuck). Options: `-Pfights=hakobe,loke`, `-PfightSchools=fire,titan`, `-PfightParty=3`. The bots carry a plain deck and dodge half of the big attacks. Aim for groups of 10 to 30 seconds, mini-bosses of 20 to 60 and bosses of 40 to 120.

## Private story battle arenas (`quest_arenas/`)

Story-chapter `defeat` steps whose `at` place has a file at `common/src/main/resources/data/arcaneguilds/quest_arenas/<place_id>.json` run inside private copies in the `arcaneguilds:story` dimension (16 slots max, 1,024 blocks apart along X, built incrementally with a per-tick budget so the server never stalls past 50 ms). Places without an arena file, side quests, job board, dailies, weeklies, events, and trials stay in the shared world unchanged.

```json
{
  "title": "Mt. Hakobe Ice Cave",
  "structure": "arcaneguilds:story/hakobe_cave",
  "player_spawn": [28, 5, 44],
  "boss_spawn": [28, 5, 18],
  "minion_spawns": [[20, 5, 22], [36, 5, 22]],
  "time_of_day": 15000,
  "version": 1
}
```

- All spawns are offsets inside the structure (`<= 96 x 64 x 96`) and must sit on solid ground with 3 free air blocks above.
- `StoryArenas.validateStructures` reports missing `.nbt` files, oversized structures, and out-of-bounds spawns.
- Bumping `version` makes the next battle in a slot rebuild its arena.
- `python3 tools/art/quest_world/make_story_arenas.py --map <Fiore Hub v15 folder>` cuts 40 of the arenas out of the real places (about 30 seconds): the quest landmarks, Magnolia, Crocus and Tenrou from the hub's map, the Royal City and the Celestial Spirit King's hall. Without `--map` the seven town arenas stay as they are. Run it again after a landmark changes. The ape's cave, the moon temple, the games' arena, Eisenwald's station and the airship come from `tools/art/story_arenas.py` and `story_arenas_all.py`.
- Nothing lies below an arena, so the script puts a floor under water, sand and gravel.
- The big beasts' models come from `tools/art/quest_world/make_story_beasts.py`.

## Not built yet (after step 4.3)

- Ranged mob damage scaling: only melee `ATTACK_DAMAGE` is scaled now.
- A bot GameTest that a player at a quest's rating can win it (step 4.18 and P3).
- Quest givers placed in the real world (Brad's builds), plus `/fc quest place` for every place in the data.

## Weekly themes, seasons, the Cup and player requests (step 4.14)

- **Weekly theme** (`SeasonRules.Theme`): one each UTC week. Daily, weekly and `repeatable` quests that fit it pay 50% more Jewel and 25% more XP. Story and side quests never change. In World in Peril Week, world events come twice as often.
- **Season:** four weeks. Season Marks come from quests, world events, Face countdowns and the Cup. Five tiers pay once each.
- **Magnolia Magic Cup** (`MagicCup`): Saturdays at 20:00 UTC, 4 to 16 mages. A restart during a Cup calls it off, and everyone is sent back to where they were when they log in.
- **Player Request Board** (`PlayerRequests`): the Jewel is held from the moment a request is posted.
