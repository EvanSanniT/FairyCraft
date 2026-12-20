# HANDOFF — Step 4.4: Story Chapter 1 + Other Quests I

- **Plan section:** [`docs/magic/phase-4-plan.md`](docs/magic/phase-4-plan.md) §2b, §2c, §3, §8, and [`docs/magic/quest-format.md`](docs/magic/quest-format.md)
- **Branch:** `magic/step-4.4-story-1` (branched from `origin/main` @ `9e00ccb8`)
- **PR:** https://github.com/EvanSanniT/FairyCraft/pull/159 (draft)
- **Last agent:** Antigravity (Gemini), 2026-12-19

## Done
- **Names approved by Evan (2026-12-19)** with all 6 changes applied in [`NAMES-4.4.md`](NAMES-4.4.md):
  1. Arc 5 boss: `Phantom Lord Master` (`phantom_lord_master`).
  2. Arc 6 boss: `Lion Spirit` (quest title `"The Lion Spirit's Trial"`).
  3. NPC `celestial_mage_ally`: `"Key Bearer"`.
  4. NPC `town_festival_steward`: `"Magnolia Steward"`.
  5. Arc 8 mini-boss: `Soul Puppeteer` (`souls_in_the_square`, `"Souls in the Square"`).
  6. Arc 7 mini-boss: `Rock Siren` (`song_of_the_keep`, `"Song of the Keep"`).
- **Engine hooks (`common`):**
  - `QuestCatalog.java`: `Reward.blueprints`, `Chapter.repeatable` (+ `Chapter.repeats()`), `TaskType.BOUNTY`.
  - `QuestRating.java`: `catchUp(player, targetRating)` (up to `2.0x` XP below next story chapter rating).
  - `WeeklyBounty.java`: `isDoneThisWeek(player)` + `Quests.onWeeklyBountyDone(player)` hook.
  - `Quests.java`: `blueprints` reward via `EngineeringBench.grantReward` (first clear) + `rewardText`; daily refresh for `repeatable` `side` chapters; `TaskType.BOUNTY` check/trigger/text; catch-up XP multiplier for non-story/non-tutorial quests.
  - **PR #159 review fix #1:** For chapters where `repeats()` is true (`job_board`, `dailies`, `weeklies`), `Quests.complete()` pays **full XP** (keeping `falloff` + `catchUp`, no `repeatShare`) and **Jewel** on every new reset stamp; `cache`, `items`, `scrolls`, `blueprints`, and `title` remain first-clear only; omits `"repeat N: x% XP"` from the completion message. Story and non-repeatable side quests keep the halving repeat rule.
- **PR #159 review fix #2:** Listed all 25 `reach` places (plus spawn-only `at` places) under `## Places staff must set` in `docs/magic/quest-format.md` and added `QuestPaceTest.everyReachPlaceIsDocumented()`.
- **NPC skins (6 new original 64×64 outfits):** `guild_clerk`, `maid_outfit`, `conductor`, `sailor`, `spirit_herald`, `prisoner_rags` in `tools/art/quest_skins.py` and `textures/entity/quest/`.
- **All 8 story arcs + 14 new NPCs (19 total with existing 5):**
  1. `hakobe.json` (extended with `alpha_of_the_ridge` mini-boss `White-Fur Alpha`)
  2. `daybreak.json` (order 2, rating 15, 7 quests, boss `The Duke's Hired Guard`, title `Truth Seeker`)
  3. `eisenwald.json` (order 3, rating 30, 8 quests, boss `Lullaby Demon`, `blueprints: ["magic_mobile"]`, title `Flute Breaker`)
  4. `galuna_island.json` (order 4, rating 43, 7 quests, boss `The Ice Demon`, title `Moon Breaker`)
  5. `phantom_lord.json` (order 5, rating 58, 9 quests, 4 Element Mage mini-bosses, boss `Phantom Lord Master`, title `Guild Defender`)
  6. `loke.json` (order 6, rating 67, 6 quests, boss `Lion Spirit`, title `Friend of the Spirits`)
  7. `tower_of_heaven.json` (order 7, rating 75, 8 quests, mini-bosses `Owl Automaton` / `Blade Assassin` / `Rock Siren`, boss `The Tower's Holy Mage`, title `Tower Survivor`)
  8. `battle_of_fairy_tail.json` (order 8, rating 88, `budget_to: 125`, 8 quests, mini-bosses `Green Rune Trickster` / `Stone-Eye Tactician` / `Soul Puppeteer`, boss `Lightning Heir`, title `Magnolia's Shield`)
- **Other Quests I:** `job_board.json` (`kind: "side"`, `repeatable: true`, 16 jobs across rating bands 1–88), `dailies.json` (`kind: "daily"`, 3 quests), `weeklies.json` (`kind: "weekly"`, 3 quests including `weekly_bounty_contract`).
- **Tests:** `QuestPaceTest.java` (11 tests) and `Step44Tests.java` (11 GameTests: arcs 1–8 start by talking, Magic Mobile blueprint reward, weekly bounty hook, catch-up XP, daily repeat across two stamps).

## In progress
- Waiting for **Claude's re-review** of PR #159 (full Step 4.4: arcs 1–8 + Other Quests I + PR #159 fixes).

## Next (before marking PR #159 ready)
- Address any final feedback from Claude's re-review.
- Delete `NAMES-4.4.md` and `HANDOFF.md` before marking PR #159 ready for Evan to merge.

## Tests (2026-12-19)
- `./gradlew clean build :common:checkCommonImports`: **PASS** (`common`, `fabric`, `neoforge`, `checkMagicLook`)
- JUnit: **492/492 passed** (0 failures, 0 errors; `QuestPaceTest`: **11/11**, including `everyReachPlaceIsDocumented()`)
- NeoForge GameTests (`:neoforge:runGameTestServer`): **531/531 passed** (`quests:0`: 19/19; `Step44Tests`: 11/11)
- `QuestCatalog` log: `12 chapters, 85 quests, 19 people` (0 warnings, 0 broken links)

## How to run
- Branch: `/Library/Developer/CommandLineTools/usr/bin/git checkout magic/step-4.4-story-1`
- Build & test:
  ```bash
  JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew clean build :common:checkCommonImports :neoforge:runGameTestServer --no-daemon
  ```
