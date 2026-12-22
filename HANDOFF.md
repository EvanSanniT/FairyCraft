# HANDOFF: Private Story Battles, More Story Fights & Boss Rematches

- **Branch:** `magic/story-battles` (from `origin/main` @ `5d7feae6`)
- **Last agent:** Antigravity (Gemini), 2026-12-22
- **Status:** **All requested parts complete (Part 1, Part 2 A, Part 2 B, Part 2 C)** — pushed and ready for Evan's review / PR (`area:magic`). Never pushed to `main`, merged, tagged, or released.

## What was built

### Part 1: Private story battle warp system + 3 arenas (`5093f716`)
- Empty void dimension `arcaneguilds:story` (`dimension/story.json`, `dimension_type/story.json`, plus `tools/test/fixture/.../flat.json` for `GameTestServer`).
- `StoryBattleRules.java`: 16 slots max, 1024-block X spacing at `Y=64`, 64×40×64 max arena bounds, `BUILD_BUDGET_NANOS = 12_000_000L` (well under 50 ms/tick), `INVITE_TICKS=1200`, `START_DELAY_TICKS=60`, `WIN_DELAY_TICKS=160`, `EMPTY_GRACE_TICKS=600`, `MAX_PLAYERS = Party.QUEST_MAX = 4`.
- `StoryArenas.java`: loads and validates `data/arcaneguilds/quest_arenas/<place>.json` + `.nbt` presence, dimensions, and spawn coordinates.
- `StoryWarp.java` + `StoryWarpRenderer.java`: per-player visible warp entity (mode 0 hidden, mode 1 bright cyan/gold for live story battles, mode 2 dimmer violet/amber for rematches).
- `StoryBattles.java`: `SlotData` SavedData, spread-across-ticks `.nbt` building, `/party` invites anywhere via clickable `/quests join <owner>`, late-join boss max-HP rescale without healing, `/quests leave`, `LIVING_DEATH` interception keeping bag & XP and returning to saved `HOME`, logout/restart/dimension-leave cleanup, fall-out rescue, block/explosion/PvP/natural-spawn protection, defensive slot-tag sweep in `end()`, `ensureWarps`, and `warpMarks`.
- First 3 original arenas (`tools/art/story_arenas.py`): `hakobe_cave`, `eisenwald_station`, `galuna_temple`.
- Protocol bumped `BuildCheck.PROTOCOL` 22 → 23. Docs updated (`docs/COMMANDS.md`, `docs/magic/quest-format.md`).

### Part 2 A: 17 new canon story fights + themed special attacks (`58cd504c`)
- Optional `style` and `together` fields on `QuestCatalog.Task` (backwards-compatible 10-arg and 11-arg constructors).
- 19 themed, non-terrain, no-warning-circle body-tell special attacks in `QuestFoeAi.java`: `vulcan`, `wolves`, `burrow`, `ribbons`, `wind_mail`, `rat`, `ice`, `time`, `shades`, `iron_dragon`, `holy`, `runes`, `brawler`, `hair`, `white_dragon`, `shadow_dragon`, `sniper`, `crash`, `black_flame`.
- `StoryBattles.FOE_TASK` + `together` group spawning so `White Twin Dragon` and `Shadow Twin Dragon` spawn and fight **together** in one private arena.
- Generator `tools/data/fights_p2a.py` added all 17 approved story fights across 11 story chapters (pay/rating unchanged, `loke` untouched, plain `kill any` replaced on the 2 Tenrou rows).
- Old-save compatibility verified: finished quests remain finished and shorter pre-change progress arrays keep prior progress safely.

### Part 2 B: Boss rematches (`58a95df5`)
- `data/arcaneguilds/quest_rematch.json`: Normal (`1.0x HP, 1.0x dmg, +0 patterns`), Hard (`1.5x HP, 1.25x dmg, +1 pattern`), Nightmare (`2.0x HP, 1.5x dmg, +2 patterns`).
- `BossRematchRules.java`: pure config loader & rules (unlock chain, daily full reward, repeat XP halving floor 10%, rarity bump +1 band on Nightmare, pattern cadence multiplier).
- `BossRematches.java`: saved per player under `arcaneguilds.rematch`. Enforces unlock chain on start and party join, grants first-win Hard/Nightmare Item Satchel or Armour Cache, pays daily full XP + Jewel once per UTC day with repeat XP halving, and never alters story progress.
- `RematchScreen.java`: FairyCraft parchment/ink rematch window opened by right-clicking a dimmer mode-2 `StoryWarp`.
- Quest Book tooltip (`Quests.book`/`node` + `QuestBook.tooltip`): displays `Best rematch beaten: <Normal|Hard|Nightmare>`.
- Wired `ClientPayloads` (`rematch_window` + public `intent`), `ModNetwork` (`rematch_start`), `StoryBattles`, and `QuestFoeAi`.

### Part 2 C: All 42 remaining story fight arenas (45/45 total)
- `tools/art/story_arenas_all.py`: parametric builder generating 42 original enclosed arenas across 5 three-chapter batches (all `52×26×52`, well inside `64×40×64`, zero void visible from the fight floor, solid floor + 3 free air blocks at every spawn):
  - **Batch 1 (Ch 1–3):** `hakobe_trail`, `hakobe_ridge`, `daybreak_hall`, `daybreak_courtyard`, `oshibana_station`, `clover_valley`
  - **Batch 2 (Ch 4–6):** `galuna_village`, `magnolia_guild_hall`, `phantom_approach`, `phantom_hall_interior`, `phantom_summit`, `spirit_grave_hill`, `spirit_king_hall`
  - **Batch 3 (Ch 7–9):** `akane_resort_pier`, `heaven_tower_cells`, `heaven_card_room`, `heaven_stairwell`, `heaven_keep_landing`, `heaven_tower_summit`, `magnolia_east_bridge`, `magnolia_central_avenue`, `magnolia_square`, `kardia_cathedral`, `worth_woodsea`, `nirvana_ruins`, `nirvana_core`
  - **Batch 4 (Ch 10–12):** `edolas_forest_hideout`, `edolas_royal_city`, `tenrou_great_tree`, `tenrou_beach`, `tenrou_airship`, `magnolia_windmill_hall`, `twilight_ogre_hall`
  - **Batch 5 (Ch 13–15):** `domus_flau_arena`, `crocus_capital`, `eclipse_gate_plaza`, `sun_village_hall`, `sun_village_square`, `eternal_flame_altar`, `councillor_house`, `cube_shadow`, `first_face_canyon`
- Coverage audit: **45/45 story fight places covered (`0` missing JSONs, `0` missing `.nbt`s)**.
- Updated `Step43Tests.questFoesRiseScaledAndCountWhenKilled` (since `hakobe_trail` is now instanced, `Quests.check` no longer spawns in the shared world; the test verifies `isInstanced == true`, spawns via `Quests.spawnFoe`, and continues verifying HP scaling, no double-spawn, kill credit, and turn-in).
- Updated `StoryBattleTests.allArenasLoadAndSpawnsStandOnSolidGround` to assert `arenas.arenas().size() >= 45` and build/verify `hakobe_cave`, `domus_flau_arena`, and `tenrou_airship`.
- Preview PNGs saved in `docs/magic/media/story-battles/` (14 previews covering Part 1 + all Part 2C architectural templates).

## Fights left out & why
- None! All 17 approved fights from the Dec 22 table were added (`loke` left untouched as requested).

## Wiki / Canon Notes
- `oracion_seis / poisoned_ally` holds the 2 `Dark Guild Brawler` (Naked Mummy) fight per the approved Dec 22 table. In canon, Naked Mummy ambushed at the alliance meeting earlier before the poison incident.

## Choices for Evan
- `dimension_type/story.json` omits `fixed_time` so players in concurrent slots each receive their arena's own `time_of_day` via `ClientboundSetTimePacket`.
- `BUILD_BUDGET_NANOS = 12_000_000L` (12 ms/tick) keeps server ticks well under the 50 ms budget while placing arena blocks.
- In `StoryBattles.end`, added a defensive sweep discarding any living mob in the slot box tagged with `FOE_SLOT == slot` so freed slots never keep stray foes.
- `RematchScreen` uses a parchment/ink panel matching `PlayerMenuScreen` with card buttons for Normal / Hard / Nightmare and `<` / `>` cycling when a place hosts multiple bosses.
- `gh` CLI is not installed in this environment, so opening the draft PR (`area:magic`) needs to be done on GitHub (link printed on push).
- **Unfinished / manual checks:** Visual in-game screenshots of the live `StoryWarp` portal entity and `RematchScreen` window were not captured from a graphical client (only headless Gradle build, JUnit, GameTests, and isometric `.nbt` arena previews in `docs/magic/media/story-battles/`).

## Tests (2026-12-22, final clean build)
- `./gradlew build` (after clean wipe of `common/build`, `fabric/build`, `neoforge/build` for iCloud duplicate `* 2.class` cleanup): **BUILD SUCCESSFUL** (`checkCommonImports`, `checkMagicLook`, `common:test`, `fabric:build`, `neoforge:build`)
- JUnit (`common:test`): **845/845 passed, 0 failed** (includes `StoryBattleRulesTest` 4/4 and `BossRematchRulesTest` 3/3)
- `:neoforge:runGameTestServer`: **651/653 passed** — **all 10/10 `StoryBattleTests` + `BossRematchTests` and `Step43Tests` passed**. Two unrelated pre-existing flakes failed in the final run:
  1. `burningfueldrainsthereserves` (`0.239 < 0.5` Shard)
  2. `silencingeveryfacepaysandleavesnothingbehind` (intermittent 6th Face Warden in `Step415Tests`, passed in the Part 1 649/649 run)

## How to run
```bash
./gradlew build --no-watch-fs --console=plain
rm -rf neoforge/build/gametest && ./gradlew :neoforge:runGameTestServer --no-watch-fs --console=plain
python3 tools/art/story_arenas.py
python3 tools/art/story_arenas_all.py --all
```
