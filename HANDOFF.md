# HANDOFF: Step 2.3, levels, ranks and XP (ships in 0.8.9)

- **Branch:** `magic/step-2.3-levels`
- **Last agent:** Antigravity — 2026-12-08 (Checkpoint 1: progression config, XpCurve, MageRank, Progression, schema 4, removed MageLevel, HUD XP bar & low-HP pulse)

## Done
- **Checkpoint 1:**
  - Added reloadable `data/arcaneguilds/magic/progression.json`, `progress/ProgressionConfig`, `progress/MageRank` (`D/C/B/A/S` + prestige Roman numerals), `progress/XpCurve`, and `progress/Progression` (with pure `Tracker` rate limits), synced in `KitCatalogNbt` / `ClientPayloads`.
  - Migrated `MagicData` `SCHEMA` `3 -> 4` (`level`, `xp`, `prestige`), converting old bound `ledger_training` via `clamp(5 * oldLevel, 1, 49)`. Deleted `MageLevel.java`, removed `MageLevel` scaling from `Power.playerDamageFor` and `MagicData.maxMana()`.
  - Added JUnit tests in `ProgressionTest` and schema `3 -> 4` migration in `MagicPersistenceTest`.
  - Updated `ModNetwork` sync (`level`, `xp`, `prestige`, `rank`, `xp_frac` + `sendRankTo` / `broadcastRank` / `sendDummyDps` helpers), `LedgerTests`, `AutoBench` HUD mock (`Lv 63 · B II`, `100` HP), and `ClientEvents` side HUD (rank chip, `Lv X · Rank`, thin XP bar, and `< 25%` pulsing/reduced-motion red HP bar).

## In progress
- **Checkpoint 2:** Wiring XP triggers in `Casting` / `ArcaneGuilds` / `PracticeArena`, adding `/fc rank|xp|prestige` commands, rendering overhead tracked rank/prestige badges + rank-up seal flash + practice dummy 5s DPS readout, adding rank/prestige day/night `AutoBench` scene, and adding `Step23Tests`.

## Next
1. Hook `Progression` awards (`awardSpellHit`, `awardMobKill`, `awardClashWin`, `awardBreakFree`, `awardDummyHit`) and `PracticeArena.recordDummyHit` in `Casting`, `ArcaneGuilds`, and `PracticeArena`; call `ModNetwork.broadcastRank` on login, bind, reset, respawn, dim change.
2. Add client tracked rank/prestige cache & dummy DPS readout (`ClientPayloads` + `CastFx` / `LedgerEffects` / `SoundStacks`) honoring vanilla name-tag hiding rules (`shouldShowName` / sneak / invisibility / team rules), plus big rank-up seal flash + HUD rank badge flash (`ClientEvents`) + day/night bench scene (`LookScenes` + `AutoBench`).
3. Add `/fc rank get|set <player> <level>`, `/fc xp add <player> <n>`, `/fc prestige set <player> <0-5>` in `ModCommands`.
4. Add `Step23Tests` GameTests, run full clean build + JUnit + `:neoforge:runGameTestServer` + `bench`, and verify CI green.

## Tests
- Checkpoint 1: `./gradlew clean :common:test :common:checkCommonImports :common:checkMagicLook --no-daemon` passed (`BUILD SUCCESSFUL`).
- Full build & `:neoforge:runGameTestServer`: pending Checkpoint 2.

## How to run
```bash
JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" \
  ./gradlew clean :common:test :common:checkCommonImports :common:checkMagicLook --no-daemon
```
