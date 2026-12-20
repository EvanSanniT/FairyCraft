# HANDOFF — Step 4.4: Story Chapter 1 + Other Quests I

- **Plan section:** [`docs/magic/phase-4-plan.md`](docs/magic/phase-4-plan.md) §2b, §2c, §3, §8, and [`docs/magic/quest-format.md`](docs/magic/quest-format.md)
- **Branch:** `magic/step-4.4-story-1` (branched from `origin/main` @ `9e00ccb8`)
- **Prerequisites confirmed on `main`:**
  - PR #150 (Step 4.3 quest engine) merged @ `ca9e27c9`
  - PR #151 (Step 4.1 spell looks) merged @ `8aa2a7ed`
  - Step 4.7 follow-up (#149) @ `9e00ccb8`
- **Last agent:** Antigravity (Gemini), 2026-12-19

## Done
- Verified PR #150 and PR #151 are merged on `origin/main`.
- Branched `magic/step-4.4-story-1` from `origin/main` (`9e00ccb8`).
- Audited quest engine & hooks:
  - `QuestCatalog.java`: `Kind` (`STORY`, `SIDE`, `TUTORIAL`, `DAILY`, `WEEKLY`), `Role` (`MINION`, `MINIBOSS`, `BOSS`), `TaskType` (`TALK`, `KILL`, `DEFEAT`, `COLLECT`, `REACH`, `HIT`, `RATING`), `Reward` (currently missing a `blueprints` field!).
  - `Quests.java`: UTC daily/weekly repeat stamps already exist (`today()`, `WeeklyBounty.thisWeek()`); `cache` already calls `Armour.grantReward(p, r.cache())`; party sharing up to 4 and repeat XP falloff already exist.
  - `EngineeringBench.grantReward(player, id)` accepts `"magic_mobile"` (and other frame/engine IDs) for the Eisenwald blueprint reward.
  - `WeeklyBounty.java` tracks `arcaneguilds.bounty_week`, `bounty_kills`, `bounty_done`.
  - `quest-format.md` line 92 notes catch-up XP for jobs below chapter rating is not built yet.
- Drafted [`NAMES-4.4.md`](NAMES-4.4.md) listing every proposed non-canon NPC title, mini-boss/boss title, quest title, reward player title, and NPC outfit ID for Evan's approval before wiring them in.

## In progress
- **STOP POINT 1:** Waiting for Evan to approve or rename entries in `NAMES-4.4.md` before wiring new names into JSON or code.

## Next (after Evan approves `NAMES-4.4.md`)
1. Engine hooks for Step 4.4 (small, minimal):
   - Add `blueprints` field to `QuestCatalog.Reward` and call `EngineeringBench.grantReward` in `Quests.complete` (first clear) + `rewardText`.
   - Add a `WeeklyBounty` completion hook (`Quests.onWeeklyBountyDone` or `bounty` task check) so weekly bounty quests complete cleanly when the player finishes the weekly hunt.
   - Add catch-up XP bonus for `SIDE`/`DAILY`/`WEEKLY` jobs done below the player's current story chapter target (per `quest-format.md:92` and `phase-4-plan.md` §2b).
2. Add new outfits in `tools/art/quest_skins.py` and generate PNGs into `common/src/main/resources/assets/arcaneguilds/textures/entity/quest/`.
3. Add new NPC JSONs in `common/src/main/resources/data/arcaneguilds/quest_npcs/` for arcs 1–3 + job board + bounty/daily/weekly givers.
4. **First build batch (then STOP for Claude's review with draft PR):**
   - Extend `hakobe.json` (keep all 6 existing quests, add mini-boss quest `alpha_of_the_ridge`).
   - Add `daybreak.json` (rating 15, `order: 2`).
   - Add `eisenwald.json` (rating 30, `order: 3`, **Magic Mobile blueprint** reward).
   - Add `job_board.json` (`kind: "side"`, repeatable jobs across all rating bands 1–88).
   - Add `dailies.json` (`kind: "daily"`) and `weeklies.json` (`kind: "weekly"`, including weekly bounty hook).
   - Ensure `QuestPaceTest` passes (`budget_to` / `ARCS`, zero broken links), verify `/fc quest info` has no broken links, and add 1 NeoForge GameTest per arc starting its first quest by talking.
   - Build + JUnit + GameTests green, push, open **draft PR**, and **STOP POINT 2: stop for Claude's review before arcs 4–8**.
5. **Second build batch (after Claude's review):**
   - Add arcs 4–8 (`galuna_island.json`, `phantom_lord.json`, `loke.json`, `tower_of_heaven.json`, `battle_of_fairy_tail.json`), their NPCs, skins, and GameTests.

## Tests
- Not run yet (no code or data edits made yet — stopped at `NAMES-4.4.md` approval gate).

## Decisions and open questions
- All proposed original names, boss/NPC descriptive titles, reward titles, and skin IDs are listed in `NAMES-4.4.md` awaiting Evan's approval:
  - `Iron Master of Phantom` (`phase-4-plan.md`) vs `Phantom Lord Master` (prompt example)
  - `Spirit's Trial` (`phase-4-plan.md`) vs `Lion Spirit`
  - `Celestial Mage` and `Festival Steward` titles
  - 4 Phantom element mini-boss titles (`Water/Fire/Wind/Earth Element Mage`)
- Note: `common/logs/` and untracked `docs/magic/media/step-*` dirs exist locally — never run `git add common/` or commit unrelated media.

## How to run
- Branch: `/Library/Developer/CommandLineTools/usr/bin/git checkout magic/step-4.4-story-1`
- Build & test (once implemented):
  ```bash
  JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew clean build :common:checkCommonImports :neoforge:runGameTestServer --no-daemon
  ```
