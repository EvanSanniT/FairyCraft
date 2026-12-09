# HANDOFF: Step 2.3, levels, ranks and XP (ships in 0.8.9)

- **Branch:** `magic/step-2.3-levels`
- **Last agent:** Antigravity — 2026-12-08 (Checkpoint 2: XP triggers, `/fc` op commands, overhead tracked rank/prestige badges, rank-up flash & broadcast, dummy DPS readout, AutoBench ranks day/night scene, and `Step23Tests`)

## Done
- **Checkpoint 1 (`57409f9`):** `progression.json`, `ProgressionConfig`, `MageRank`, `XpCurve`, `Progression`, `MagicData` `SCHEMA = 4` (removed `MageLevel`), `ProgressionTest`, `MagicPersistenceTest` migration, side HUD level/rank/XP bar & low-HP pulse.
- **Checkpoint 2 (committing before full build + GameTest run):**
  - Hooked `Progression` XP triggers in `Casting` (`hitRaw` 3-mob-per-cast limit via `s.stamp`, `breakFree`, `recordClashWin`), `ArcaneGuilds` (`LIVING_DEATH` magic kill XP + `reset`), and `PracticeArena` (2 XP per dummy hit, rolling 5s DPS + last-hit readout via `ModNetwork.sendDummyDps`).
  - Added tracked overhead rank & prestige sync (`ModNetwork.sendRankTo` / `broadcastRank` hooked into `CommonEvents.login`, `Casting.track`, `bind`, `/ledger reset`, respawn, dim change) and `ClientPayloads` cache.
  - Added overhead rank seal + gold prestige Roman numeral rendering (`CastFx.renderOverhead`) obeying vanilla name-tag visibility rules (`sneaking`, `invisibility`, scoreboard team visibility), 5s rank-up pop, dummy 5s DPS readout, glowing rank-up flash (`CastFx`, `ImpactFx`, `SoundStacks.RANK_UP`, `LedgerEffects`), and HUD rank-up banner (`ClientEvents`).
  - Added `Scene.RANKS` (`Apprentice` Lv 18 D & `GuildAce` Lv 92 S IV) to `LookScenes` / `AutoBench` (day & night) + `.github/workflows/ci.yml` contact sheet.
  - Added `/fc rank get|set <player> <level>`, `/fc xp add <player> <amount>`, `/fc prestige set <player> <0-5>` (`ModCommands`) and `Step23Tests`.

## In progress
- Running clean multiloader build, checks, JUnit, `:neoforge:runGameTestServer`, and verifying bench visuals.

## Next
1. Fix any build/GameTest/bench issues if any appear.
2. Verify CI green (`build`, `gametest`, `bench (fabric)`, `bench (neoforge)`).
3. Present final Step 2.3 report to Evan.

## Tests
- Checkpoint 1 JUnit + checks passed (`BUILD SUCCESSFUL in 6s`).
- Full build & `:neoforge:runGameTestServer`: running right after this commit.

## How to run
```bash
JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" \
  ./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon
```
