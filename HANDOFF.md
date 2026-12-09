# HANDOFF: Step 2.3, levels, ranks and XP (ships in 0.8.9)

- **Branch:** `magic/step-2.3-levels`
- **Last agent:** Antigravity — 2026-12-08 (Checkpoint 3: fixed billboard X-axis scale on overhead rank seals & dummy DPS, enabled nameplates during `ranks` bench scene, added 100 HP integrated server sync in `hud` bench scene, and fixed `120 Jewel` HUD width margin)

## Done
- **Checkpoint 1 (`57409f9`):** `progression.json`, `ProgressionConfig`, `MageRank`, `XpCurve`, `Progression`, `MagicData` `SCHEMA = 4` (removed `MageLevel`), `ProgressionTest`, `MagicPersistenceTest` migration, side HUD level/rank/XP bar & low-HP pulse.
- **Checkpoint 2 (`e9fba11`, `7aba6a5`):** Hooked XP triggers, `/fc` op commands, tracked overhead rank/prestige sync & rendering, rank-up flash/banner/broadcast, dummy 5s DPS readout, `AutoBench` `ranks` scene, and `Step23Tests` (110/110 JUnit + 130/130 NeoForge GameTests passed).
- **Checkpoint 3:** Fixed overhead `pose.scale(scale, -scale, scale)` orientation, set `LookBench.keepHud = true` with empty `ClientPayloads.state` during `ranks` bench captures, fixed `100` HP sync in `hud` bench scene, and padded `ClientEvents` `lvlW` for the `18px` rank chip offset.

## In progress
- Running clean verification (`build`, checks, JUnit, `:neoforge:runGameTestServer`, `:fabric:runBenchClient`) and verifying GitHub Actions CI.

## Tests
- Pending final run on `HEAD` right after this commit. (Prior run on `7aba6a5`: clean build green, 110/110 JUnit passed, 130/130 NeoForge GameTests passed, `:fabric:runBenchClient` `budget.txt result=PASS`.)

## How to run
```bash
JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" \
  ./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon
```
