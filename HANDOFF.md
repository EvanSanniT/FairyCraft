# HANDOFF — Step 4.4: Story Chapter 1 + Other Quests I

- **Plan section:** [`docs/magic/phase-4-plan.md`](docs/magic/phase-4-plan.md) §2b, §2c, §3, §8, and [`docs/magic/quest-format.md`](docs/magic/quest-format.md)
- **Branch:** `magic/step-4.4-story-1` (branched from `origin/main` @ `9e00ccb8`)
- **Last agent:** Antigravity (Gemini), 2026-12-19

## Done
- **Names approved by Evan (2026-12-19)** with 6 changes applied in [`NAMES-4.4.md`](NAMES-4.4.md):
  1. Arc 5 boss: `Phantom Lord Master` (`phantom_lord_master`).
  2. Arc 6 boss: `Lion Spirit` (quest title `"The Lion Spirit's Trial"`).
  3. NPC `celestial_mage_ally`: `"Key Bearer"`.
  4. NPC `town_festival_steward`: `"Magnolia Steward"`.
  5. Arc 8 mini-boss: `Soul Puppeteer` (`souls_in_the_square`, `"Souls in the Square"`).
  6. Arc 7 mini-boss: `Rock Siren` (`song_of_the_keep`, `"Song of the Keep"`).
- **Engine hooks (minimal, cross-loader in `common`):**
  - `QuestCatalog.java`: `Reward.blueprints`, `Chapter.repeatable` (+ `Chapter.repeats()`), `TaskType.BOUNTY`.
  - `QuestRating.java`: `catchUp(player, targetRating)` (up to `2.0x` XP below next story chapter rating).
  - `WeeklyBounty.java`: `isDoneThisWeek(player)` + `Quests.onWeeklyBountyDone(player)` hook.
  - `Quests.java`: `blueprints` reward via `EngineeringBench.grantReward` (first clear) + label in `rewardText`; daily refresh for `repeatable` `side` chapters; `TaskType.BOUNTY` check/trigger/text; catch-up XP multiplier for non-story/non-tutorial quests.
- **NPC skins & data (Batch 1):**
  - Updated `tools/art/quest_skins.py` with the 6 approved outfits (`guild_clerk`, `maid_outfit`, `conductor`, `sailor`, `spirit_herald`, `prisoner_rags`) and generated matching 64×64 PNGs in `common/src/main/resources/assets/arcaneguilds/textures/entity/quest/`.
  - Added 6 NPC JSONs in `common/src/main/resources/data/arcaneguilds/quest_npcs/`: `author_son`, `guild_bounty_warden`, `guild_master_envoy`, `job_board_clerk`, `mansion_maid`, `station_conductor`.
  - Extended `hakobe.json` (kept all 6 existing quests, added `alpha_of_the_ridge` mini-boss `White-Fur Alpha`).
  - Added `daybreak.json` (order 2, rating 15, 7 quests, boss `The Duke's Hired Guard`, title `Truth Seeker`).
  - Added `eisenwald.json` (order 3, rating 30, `budget_to: 43`, 8 quests, mini-bosses `Eisenwald Shadow Mage` & `Reaper of Eisenwald`, boss `Lullaby Demon`, `blueprints: ["magic_mobile"]` on `the_magic_mobile_chase`, title `Flute Breaker`).
  - Added `job_board.json` (`kind: "side"`, `repeatable: true`, 16 jobs across rating bands 1, 15, 30, 43, 58, 67, 75, 88).
  - Added `dailies.json` (`kind: "daily"`, 3 quests resetting UTC day).
  - Added `weeklies.json` (`kind: "weekly"`, 3 quests resetting Monday 00:00 UTC, including `weekly_bounty_contract` with `type: "bounty"` and `weekly_outlaw_chief` with mini-boss `Rogue Captain`).
  - Updated `docs/magic/quest-format.md` to document `repeatable`, `bounty`, `blueprints`, and completed catch-up XP.
- **Tests:**
  - Extended `common/src/test/java/com/arcaneguilds/quest/QuestPaceTest.java` (10 tests).
  - Added `neoforge/src/main/java/com/arcaneguilds/neoforge/test/Step44Tests.java` (5 tests: arc 1–3 start by talking + Magic Mobile blueprint reward, job board/weekly bounty hook, catch-up XP boost vs at-arc baseline).

## In progress
- **STOP POINT 2:** Draft PR open for Claude's review before starting **arcs 4–8** (`galuna_island`, `phantom_lord`, `loke`, `tower_of_heaven`, `battle_of_fairy_tail`).

## Next (after Claude reviews Batch 1)
1. Author arcs 4–8 JSONs (`galuna_island.json`, `phantom_lord.json`, `loke.json`, `tower_of_heaven.json`, `battle_of_fairy_tail.json`) using the approved names in `NAMES-4.4.md` and the remaining NPC JSONs (`galuna_village_chief`, `island_boatman`, `guild_scout`, `celestial_mage_ally`, `spirit_world_herald`, `resort_captive`, `council_watcher`, `town_festival_steward`).
2. Add 1 GameTest per arc (arcs 4–8) in `Step44Tests.java` (remembering `setLevel` + `discardOwnedFoes`!).
3. Re-run `clean build :common:checkCommonImports :neoforge:runGameTestServer --no-daemon`.
4. Remove `NAMES-4.4.md` and `HANDOFF.md` before marking the PR ready for Evan.

## Tests (2026-12-19)
- `./gradlew clean build :common:checkCommonImports :neoforge:runGameTestServer --no-daemon`:
  - `common`, `fabric`, `neoforge` build: **PASS**
  - `:common:checkCommonImports`: **PASS**
  - `:common:checkMagicLook`: **PASS**
  - JUnit: **491/491 passed** (0 failures, 0 errors; `QuestPaceTest`: **10/10**)
  - NeoForge GameTests (re-run after `57514ec0` fixing `Step44Tests` arc levels and quest-foe cleanup): **525/525 passed** (`quests:0` batch: 13/13)
  - `QuestCatalog` load log: `7 chapters, 47 quests, 11 people` (0 warnings, 0 broken links)

## Decisions and open questions
- `NAMES-4.4.md` and `HANDOFF.md` remain on the branch for the draft PR and must be deleted before the PR is marked ready.
- Never run `git add common/` locally (`common/logs/` and unrelated `docs/magic/media/` dirs exist).

## How to run
- Branch: `/Library/Developer/CommandLineTools/usr/bin/git checkout magic/step-4.4-story-1`
- Build & test:
  ```bash
  JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew clean build :common:checkCommonImports :neoforge:runGameTestServer --no-daemon
  ```
