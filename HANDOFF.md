# HANDOFF: Private Story Battles, More Story Fights, Boss Rematches & Show-Look Add-On

- **Branch:** `magic/story-battles` (from `origin/main` @ `5d7feae6`)
- **Last agent:** Antigravity (Gemini), 2026-12-22
- **Status:** **Complete (Part 1, Part 2 A, Part 2 B, Part 2 C, and Show-Look Add-On)** — pushed to `origin/magic/story-battles`. Never pushed to `main`, merged, tagged, or released.

## What was built

### Part 1: Private story battle warp system + 3 arenas (`5093f716`)
- Empty void dimension `arcaneguilds:story` (no `fixed_time`, per-player `ClientboundSetTimePacket`).
- `StoryBattleRules`, `StoryArenas`, `StoryWarp`, `StoryWarpRenderer`, `StoryBattles` (16 slots max, 1,024-block spacing at Y=64, 12 ms/tick build budget, `/party` invites anywhere via clickable `/quests join <owner>`, late-join HP rescale without healing, `/quests leave`, death interception keeping bag/XP & returning home, logout/restart cleanup, block/explosion/PvP/natural-spawn protections, defensive slot-tag sweep in `end()`).
- First 3 arenas: `hakobe_cave`, `eisenwald_station`, `galuna_temple`. Bumped `BuildCheck.PROTOCOL` 22 → 23.

### Part 2 A: 17 new canon story fights + themed special attacks (`58cd504c`)
- Optional `style` and `together` fields on `QuestCatalog.Task` (`White Twin Dragon` + `Shadow Twin Dragon` fight together in one slot).
- 19 themed, non-terrain, no-warning-circle body-tell specials in `QuestFoeAi.java`.
- All 17 approved fights added via `tools/data/fights_p2a.py` (`loke` untouched, pay/rating preserved).

### Part 2 B: Boss rematches (`58a95df5`)
- `data/arcaneguilds/quest_rematch.json` (Normal `1.0x/1.0x/+0`, Hard `1.5x/1.25x/+1`, Nightmare `2.0x/1.5x/+2`).
- `BossRematchRules`, `BossRematches` (per-player saved unlocks, party unlock enforcement, first-win Hard/Nightmare Item Satchel or Armour Cache +1 rarity band on Nightmare, daily full XP & Jewel once per UTC day with repeat XP halving floor 10%, never alters story progress).
- `RematchScreen` parchment/ink window opened from mode-2 `StoryWarp`; Quest Book tooltip shows `Best rematch beaten`.

### Part 2 C: All 42 remaining story fight arenas (45/45 total) (`2af05580`)
- All 45 story fight places covered (`0` missing JSONs, `0` missing `.nbt`s).

### Show-Look Add-On (latest commit)
- **Wiki research doc:** `docs/magic/quests/show-look.md` with 3–5 verified facts and Fairy Tail Wiki links for every story place, beast/demon/dragon, and boss spell group.
- **Upgraded all 42 Part 2 C arenas** (`tools/art/story_arenas_all.py`, 56×32×56, `version: 2`) so every place has its signature show landmark:
  - `daybreak_hall` (double-gallery library + bookshelves), `daybreak_courtyard` (hedge lawn + sewer arch), `oshibana_station` (swirling wind wall + tracks), `clover_valley` (railway bridge over canyon + Guild Masters' hall), `galuna_village` (fenced village + purple full moon), `phantom_*` (mechanical iron legs + glowing Jupiter Cannon), `spirit_grave_hill` (lone grave above waterfall), `spirit_king_hall` (starry golden halo dais), `heaven_tower_summit` (colossal glowing cyan R-System crystal), `magnolia_*` (blue canal, stone bridge, bright orange roofs, harvest festival lights), `kardia_cathedral` (stained-glass rose window + nave pews), `nirvana_*` (giant spider legs + white-and-black dual light beams), `tenrou_great_tree` (colossal ancient tree), `tenrou_airship` (dark oak deck + 3 rigged canvas sails), `magnolia_windmill_hall` (weathered tavern + giant 4-blade windmill), `domus_flau_arena` (round colosseum + 4 guardian statues), `crocus_capital` (flower beds + night lamps), `eclipse_gate_plaza` (giant bronze/gold clockwork gate), `sun_village_*` (oversized giant doors frozen in blue ice), `eternal_flame_altar` (huge carved stone flame bowl), `first_face_canyon` (tall carved Face monolith).
- **Custom enemy entities & models:**
  - `StoryMage` (`arcaneguilds:story_mage`) + `StoryMageRenderer` (player model + 3D extra layers: `cape`, `hat`, `hood`, `sword`, `staff`, `hammer`, `axe`, `wings`, `horns`, `crown`, `halo`, `shoulder`).
  - `StoryBeast` (`arcaneguilds:story_beast`) + `StoryBeastRenderer` (custom low-poly blocky models at proper towering sizes: `snow_vulcan`, `white_fur_alpha`, `hakobe_ape_king`, `giant_temple_rat`, `lullaby_demon`, `ice_demon`, `eclipse_dragon`, `dorma_anim`). Base HP preserves exact minion (`20.0`) vs boss (`100.0`) scaling.
  - Extended `tools/art/quest_skins.py` with **82 shaded 64×64 textures** (directional lighting, cloth folds, hair strands, collar/belt buckles, eye glints — never flat colour blocks).
- **Boss Magic:** `BossSpells.java` maps every boss/miniboss/style to **2–4 real `arcaneguilds` spells** (Slayer bosses use Slayer spells!) and broadcasts `windup` → `release` → `impact` via `ModNetwork.broadcastEffect` using our own `SpellMotions` / `ElementFeel` / `Step33Shapes` looks, zero terrain changes, damage inside quest rating.
- **Quest data:** `tools/data/story_looks.py` updated **85/85 story defeat steps** (`0` unmapped, **zero plain vanilla mobs** left in story fights!).
- **Old-save compatibility:** verified that an already-spawned vanilla mob tagged with `arcaneguilds.quest` still counts toward the quest when killed (`oldSaveVanillaMobStillCountsAndBossSpellsStayInBudget`).
- **Numbered proof sheets (`docs/magic/media/story-show/`):**
  - Inside views of all 45 arenas (right-side-up raycaster `tools/art/story_arena_inside.py`): `arenas_sheet_1.png`, `arenas_sheet_2.png`, `arenas_sheet_3.png`.
  - Every custom beast/demon/dragon & boss skin next to a 1.8-block player stand-in (`tools/art/story_boss_sheets.py`): `bosses_sheet_1_beasts.png`, `bosses_sheet_2.png`, `bosses_sheet_3.png`, `bosses_sheet_4.png`.
- **Tests updated/added:** `StoryShowLookTest` (JUnit), updated `QuestPaceTest` & `Step44Tests` (distinct `target:look` across all 14 arcs, no vanilla story bosses), added `StoryBattleTests.oldSaveVanillaMobStillCountsAndBossSpellsStayInBudget` (1 FX packet per viewer within 64 blocks).

## Tests (2026-12-22, final run — 100% GREEN)
- `./gradlew build`: **BUILD SUCCESSFUL** (`checkCommonImports`, `checkMagicLook`, `common:test`, `fabric:build`, `neoforge:build`)
- JUnit (`common:test`): **600/600 passed, 0 failed** (includes `StoryBattleRulesTest`, `BossRematchRulesTest`, `StoryShowLookTest`, `QuestPaceTest`)
- `:neoforge:runGameTestServer`: **All 654 required tests passed :)** (36.66 s)

## Choices for Evan
- `StoryBeast.setLook` sets `MAX_HEALTH` base (`100.0` for bosses, `20.0` for minions) before `Quests.scale(...)` runs so existing HP scaling tests stay exact.
- `StoryBattles.end` sweeps tagged foes in the slot box even if the battle entry was already removed, preventing any stray mobs after death/leave races.
- `gh` CLI is not installed, so please open the draft PR on GitHub (`area:magic`): https://github.com/EvanSanniT/FairyCraft/pull/new/magic/story-battles
- Contact sheets in `docs/magic/media/story-show/` were generated offline from the exact `.nbt` structures and `.png` skins (no graphical client run in this headless session).
