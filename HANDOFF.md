# HANDOFF: Private Story Battles, More Story Fights & Boss Rematches

- **Branch:** `magic/story-battles` (from `origin/main` @ `5d7feae6`)
- **Last agent:** Antigravity (Gemini), 2026-12-22
- **Plan:** Part 1 (warp system + 3 arenas) → Part 2 A (17 new story fights) → Part 2 B (boss rematches) → Part 2 C (all remaining story arenas)

## Done

### Part 1: Private story battle warp system + 3 arenas
- New empty void dimension `arcaneguilds:story` (`data/arcaneguilds/dimension/story.json`, `dimension_type/story.json`).
  - No `fixed_time` on `dimension_type`, so concurrent arenas receive per-player `ClientboundSetTimePacket` time of day.
  - Added `arcaneguilds:story` to `tools/test/fixture/data/minecraft/worldgen/world_preset/flat.json` so `GameTestServer` loads it.
- `StoryBattleRules.java`: pure slot spacing (1024 blocks, 16 slots max, Y=64), arena size checks (64×40×64), timers (`INVITE_TICKS=1200`, `START_DELAY_TICKS=60`, `WIN_DELAY_TICKS=160`, `EMPTY_GRACE_TICKS=600`), party cap (`Party.QUEST_MAX = 4`), `BUILD_BUDGET_NANOS = 12_000_000L`.
- `StoryArenas.java`: loads/validates `data/arcaneguilds/quest_arenas/<place>.json` and checks `.nbt` presence, bounds, and spawn coordinates.
- `StoryWarp.java` + `StoryWarpRenderer.java`: per-player visible warp entity (hidden when mode 0, bright cyan/gold for live story battle mode 1, dimmer violet/amber for rematch mode 2).
- `StoryBattles.java`: 16-slot battle manager with `SlotData` SavedData, spread-across-ticks `.nbt` building (12 ms/tick budget), `/party` invites anywhere in the world via clickable `/quests join <owner>`, late-join boss max-HP rescale without healing, `/quests leave`, `LIVING_DEATH` interception keeping bag & XP and waking at saved `HOME`, logout/restart/dimension-leave cleanup, fall-out rescue, block/explosion/PvP/natural-spawn protections, `ensureWarps`, and `warpMarks`.
- `tools/art/story_arenas.py`: generated original `.nbt` structures and `quest_arenas/*.json` for:
  - `hakobe_cave` (56×30×56, night/blizzard mouth)
  - `eisenwald_station` (56×28×56, brick station, broken glass roof, parked train)
  - `galuna_temple` (56×32×56, circular mossy temple, purple moon-drip cap)
- Preview images saved in `docs/magic/media/story-battles/story_{hakobe_cave,eisenwald_station,galuna_temple}-0.png`.
- Bumped `BuildCheck.PROTOCOL` 22 → 23.
- Updated `docs/COMMANDS.md` and `docs/magic/quest-format.md`.
- Tests: `StoryBattleRulesTest` (4 JUnit tests) and `StoryBattleTests` (6 GameTests).

## In progress
- Starting **Part 2 A**: 17 new canon story fights with themed `style` special attacks in `QuestFoeAi.java`.

## Next
1. **Part 2 A:** Add optional `style` field on `QuestCatalog.Task`, implement themed non-terrain special attacks in `QuestFoeAi.java`, add the 17 story fights (leaving `loke` untouched, preserving pay/rating), add old-save progress compatibility GameTest.
2. **Part 2 B:** Boss rematches (Normal / Hard / Nightmare config JSON, per-player per-boss unlock tracking, first-win Item Satchel / Armour Cache rewards, daily full XP+Jewel + repeat halving floor 10%, party unlock check, rematch UI window, Quest Book tooltip, JUnit + GameTests).
3. **Part 2 C:** All remaining story fight arenas (`.nbt` + `quest_arenas/*.json` + previews), committing/testing every 3 chapters.
4. Final full `./gradlew build` + `:neoforge:runGameTestServer`, push, and summarize for Evan.

## Tests
- **2026-12-22 (Part 1):**
  - `./gradlew build`: **BUILD SUCCESSFUL** (includes `checkCommonImports`, `checkMagicLook`, `common:test`, `fabric:build`, `neoforge:build`)
  - `:neoforge:runGameTestServer`: **All 649 required tests passed** (38.36 s)
  - Note: `Step415Tests.silencingEveryFacePaysAndLeavesNothingBehind` failed intermittently in earlier runs when a 6th Face Warden wasn't silenced, then passed cleanly in the final 649/649 run.

## Choices for Evan
- `dimension_type/story.json` omits `fixed_time` so players in concurrent slots each receive their arena's own `time_of_day` via `ClientboundSetTimePacket`.
- Part 1 uses `BUILD_BUDGET_NANOS = 12_000_000L` (12 ms/tick) — well under the 50 ms cap — so arena construction stays smooth.
- `hakobe_cave` preview shows a flat bright snow-mouth backdrop from the outside; from inside the cave it reads as a glowing snowy entrance with zero void visible.
- `StoryBattleTests.deathLeaveAndSlotReuseKeepBagAndHome` calls `p.hasChangedDimension()` and ticks `p.tick()` 65 times because mock players don't send `ServerboundMovePlayerPacket` or run `ServerPlayer.tick()` after a cross-dimension teleport.
- `gh` CLI is not installed in this environment, so PR creation must be done on GitHub (or by Claude) after push.

## Wiki / Canon Notes
- In `oracion_seis / poisoned_ally`, the 2 `Dark Guild Brawler` (Naked Mummy) fight is placed there per the approved Dec 22 table. In the anime/manga, Naked Mummy ambushed at the alliance meeting earlier before the poison incident.

## How to run
```bash
./gradlew build --no-watch-fs --console=plain
rm -rf neoforge/build/gametest && ./gradlew :neoforge:runGameTestServer --no-watch-fs --console=plain
python3 tools/art/story_arenas.py
python3 tools/art/spirit/build_preview.py story/hakobe_cave --angle 0 --scale 4
```
