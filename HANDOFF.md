# HANDOFF — Phase 4 step 4.14 (Overnight Run)

- **Branch:** `magic/step-4.14-story-3` (draft PR #209 open)
- **Last agent:** Antigravity (Gemini), 2026-12-22
- **Stay out of:** `land/Duels.java`, `quest/WorldEvents.java`, `quest/QuestGen.java`, `Quests.spawnFoe`, `world/tartaros/*`, `magic/client/fx/*`, PR 208 files (`Seasons`, `MagicCup`, `Arena`, `PlayerRequests`, `Saints`, `FaceCountdown`).
- **PR 208 status:** `common/src/main/java/com/arcaneguilds/quest/Seasons.java` is **not** on `origin/main` (`451d2731`) yet. Will re-check at start of each part.

## Done
- **Arc 12 (`x791.json`)** — committed at `73d30e65` + review fixes at `38351137`.
- **Arcs 13 & 14 (`grand_magic_games.json`, `sun_village.json`)** — committed at `38351137`.
- **Part A fixes (`tools/data/story414.py`, regenerated `grand_magic_games.json` & `sun_village.json`):**
  - `Demon of Regression` changed from `minecraft:blaze` to `minecraft:piglin_brute` (scale `1.65`, tint `5A1838`) so it never sets blocks on fire.
  - `A Village Under Ice` changed from 16 `minecraft:packed_ice` to 16 `minecraft:snowball` (`"Scoop up 16 handfuls of the strange frost"`) with updated summary/start lines so players never chip village blocks.
  - `Day Two: Chariot`: dropped `"before the Council throws them out"` (now `"before the judges catch the rigging"`); done line says caught red-handed and one more stunt gets them thrown out.
  - `Day Three: Pandemonium`: done line notes the cheating guild has been thrown out by the judges.
  - `The Saint's Request`: removed `"far to the south"`.

## Choices
- Part A follows Claude's review instructions directly.

## Names to approve
- None yet beyond approved `NAMES-4.14.md` sections 1, 2, 3, 10, 11, 12.

## Tests (2026-12-22 — Part A)
- `./gradlew build --no-watch-fs --console=plain`: **PASS** (21 s, Fabric + NeoForge, `checkCommonImports`, `checkMagicLook`)
- JUnit: **549/549 passed** (0 failures, 0 errors)
- `:neoforge:runGameTestServer`: **All 609 required tests passed** (47 s)

## Next
1. **Part B:** `craft` task type (`QuestCatalog`, `Quests`, `EngineeringBench`, `LacrimaMachineBlock`), `tools/data/side414.py` generating `town_growth.json`, `guild_growth.json`, `lacrima_craft.json` + NPCs (`magnolia_town_planner`, `guild_quartermaster`, `lacrima_smith`), `outfit_festival_haori` reward on *Bigger Than Before*, `quest-format.md`.
2. **Part C:** `quest/TrialRules.java` + `quest/Trials.java` + `trial_master.json` + `/trial` command (`docs/COMMANDS.md`, `CommandListTests`) + 1-line hook in `Casting.java` for completed chains + `Trial Virtuoso` title + `aura_breeze_jade` unlock at 10 clears.
3. **Part D:** JUnit + GameTests for Parts B & C, double `:neoforge:runGameTestServer` run, docs (`quest-format.md`, `phase-4-plan.md`), final PR 208 check, final `HANDOFF.md` & push.
