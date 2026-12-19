# HANDOFF: step 4.3, the quest engine (Claude)

Branch `magic/step-4.3-quests`, made from main after PR 143. The data format is in `docs/magic/quest-format.md`.

## Built

- `quest/QuestCatalog`: chapters, quests and people read from data (`data/arcaneguilds/quests`, `quest_npcs`), with a bundled copy for JUnit.
- `quest/QuestRating`:
  - rating = prestige × 100 + level;
  - cumulative XP across prestiges;
  - story quests give 55% of the chapter budget, split by size;
  - the plan's arc table (`ARCS`);
  - foe scaling (mini-boss +5%, boss +10%);
  - the start margin and fall-off.
- `quest/Quests`: the engine.
  - The log is saved in the player's extra data under `arcaneguilds.quests`.
  - It covers talk, turn-in, offers and the under-rated warning.
  - Task types: kill, defeat (raises scaled foes), collect, reach, hit and rating.
  - Rewards: XP, Jewel, cache, items, scrolls, flags and title.
  - It sends the HUD line in the state sync and the book as effect phase `quest_book`.
- `quest/QuestNpc`: the quest giver entity (saved and invulnerable), rendered on the player model with `textures/entity/quest/<look>.png`.
- `quest/QuestPlaces`: named places, saved per world. Staff set them with `/fc quest place`.
- `quest/QuestCommands`: `/fc quest npc|place|unplace|start|complete|reset|info` and `/quests`.
- Client:
  - `magic/client/QuestBook`: K menu tab "Quests" with a chapter list, a node map and tooltips. Clicking an active node tracks it.
  - A HUD line at top right, under the Edolas journey panel.
- Hooks: `Progression.awardSpellHit` → `Quests.onSpellHit`; `ModNetwork` intents `quest_book` and `quest_track`.
- Data: tutorial `how_it_works` (3 quests) and story chapter 1 `hakobe` (6 quests). 5 people, 7 original outfits (`tools/art/quest_skins.py`).
- Tests: `QuestPaceTest` (JUnit) and `Step43Tests` (6 GameTests). Commands are listed in `docs/COMMANDS.md`.

## Left for later steps

- Catch-up XP for jobs below the chapter rating: step 4.4, with the job board.
- Party credit for quest foes: today only the owner gets credit.
- Ranged mob damage scaling: only melee `ATTACK_DAMAGE` is scaled now.
- Bot GameTest that a player at a quest's rating can win it: step 4.18 and P3.
- NPC placement in the real world (Brad's builds) and `/fc quest place` for every place in the data.
- When PR 149 merges, `ArmourFinds.questReward` becomes `Armour.grantReward(p, rarity)`. Update `Quests.complete` at that point.
