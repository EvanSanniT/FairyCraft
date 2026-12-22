# HANDOFF — Phase 4 step 4.14 (Overnight Run)

- **Branch:** `magic/step-4.14-story-3` (draft PR #209 open)
- **Last agent:** Antigravity (Gemini), 2026-12-22
- **Stay out of:** `land/Duels.java`, `quest/WorldEvents.java`, `quest/QuestGen.java`, `Quests.spawnFoe`, `world/tartaros/*`, `magic/client/fx/*`, PR 208 files (`Seasons`, `MagicCup`, `Arena`, `PlayerRequests`, `Saints`, `FaceCountdown`).
- **PR 208 status:** `common/src/main/java/com/arcaneguilds/quest/Seasons.java` is **not** on `origin/main` (`451d2731`) yet. Will re-check in Part D.

## Done
- **Arc 12 (`x791.json`)** — committed at `73d30e65` + review fixes at `38351137`.
- **Arcs 13 & 14 (`grand_magic_games.json`, `sun_village.json`)** — committed at `38351137`.
- **Part A fixes** — committed at `eb2182f6` (`549/549` JUnit, `609/609` GameTests).
- **Part B (`craft` task type + side chapters)** — committed at `8e9395a8` (`549/549` JUnit, `609/609` GameTests).
- **Part C (Mastery Trials):**
  - `quest/TrialRules.java`: pure rules for all 5 trials (`moving_targets`, `hold_the_line`, `long_dash`, `combo_chain`, `against_the_clock`), Bronze/Silver/Gold/Platinum ranks, `holdScore`, first-clear multi-rank payouts + 1/10th daily repeat cap (5/day UTC), `allPlatinum` (`Trial Virtuoso`), 10-clear `aura_breeze_jade` unlock.
  - `quest/Trials.java`: solo timed runner at `trial_ground` (if set and within 64 blocks) or around player (no teleport), 3 s countdown, action-bar clock, owner-only hit/be-hit isolation, zero drops/XP orbs, death interception leaving player at half HP, orphan entity rejection via `EntityEvent.ADD` + `arcaneguilds.trial` tag, cleanup on finish/fail/leave/death/quit/dim-change/>64 blocks/server stop, per-player & per-school bests saved in `arcaneguilds.trials`.
  - `quest_npcs/trial_master.json`, `QuestNpc.mobInteract` hook, `ArcaneGuilds.init` + `/trial` commands (`docs/COMMANDS.md`, `CommandListTests.MOD_ROOTS`), 1-line `Trials.onChainCompleted(p)` hook in `Casting.java`, `Wardrobe.java` + `en_us.json` Breeze Jade hint updated (TODO removed).

## Choices
- `LONG_DASH` rings use `minecraft:text_display` entities (tagged `arcaneguilds.trial`, billboard center) so zero blocks, barriers, or vanilla particles are ever placed.
- `MOVING_TARGETS` uses 20 `minecraft:zombie` dummies with `setNoAi(true)`, `setNoGravity(true)`, `setSilent(true)`, glowing, named `"Training Target"` (never armor stands, per AGENTS.md rule #10).
- `Trial Virtuoso` title is stored via the existing `Quests` flag `"title:Trial Virtuoso"` because PR 208 (`Quests.grantTitle`) is not on `origin/main` yet.
- `COMBO_CHAIN` hooks `Trials.onChainCompleted(p)` with 1 line inside `Casting.afterChainAndReactionHit` without touching `ChainTracker.java`.
- `Trials` blocks starting during duels, `PracticeArena`, `Tartaros`, `SpiritWorld`, `Raid` (as a raider), or another running trial.

## Names to approve
- Ordinary side-quest foes (Part B): `Canal Prowler`, `Market Bruiser`, `Cathedral Trespasser`, `Supply Thief`, `Hall Challenger`, `Midnight Raider`, `Workshop Saboteur`.
- Ordinary trial foes/targets (Part C): `Training Target`, `Trial Challenger`.

## Tests (2026-12-22 — Part C)
- `./gradlew build --no-watch-fs --console=plain`: **PASS** (21 s, Fabric + NeoForge, `checkCommonImports`, `checkMagicLook`)
- JUnit: **549/549 passed** (pre-`TrialRulesTest`; `TrialRulesTest` runs in Part D)
- `:neoforge:runGameTestServer`: **All 609 required tests passed** (1 m 22 s; includes `CommandListTests.fullCommandListIsComplete` with `/trial`)

## Next
1. **Part D:** Add GameTests in `Step414Tests.java` (new chapter starts, crafting count & Engineering Bench assembly, all 5 trials start/win/cleanup, logout & death cleanup, cross-player hit isolation, second-trial block). Update `docs/magic/quest-format.md` and `docs/magic/phase-4-plan.md`. Run clean build + JUnit (with `TrialRulesTest`) + `:neoforge:runGameTestServer` **twice** back-to-back. Re-check PR 208 (`Seasons.java`), update final `HANDOFF.md`, commit & push.
