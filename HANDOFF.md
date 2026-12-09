# HANDOFF: Step 2.3, levels, ranks and XP (ships in 0.8.9)

- **Step & Goal:** Phase 2, Step 2.3 — levels, mage ranks (`D/C/B/A/S`), prestige (`0–5`), XP curve & sources, `MagicData` schema 4 migration (removing `MageLevel`), rank-up broadcast/flash/banner, overhead rank badges + gold prestige Roman numerals, practice dummy rolling 5s DPS readout, `<25%` low-HP HUD warning pulse, side HUD level/rank/XP bar, and `/fc rank|xp|prestige` op commands (branched from `magic/step-2.2-power-scale @ 87ed5fc`).
- **Branch:** `magic/step-2.3-levels` @ `58ac0f5` (plus this `HANDOFF.md` commit)
- **Last agent:** Antigravity — 2026-12-08

## Done
- **Checkpoint 1 (`57409f9`):** Added `data/arcaneguilds/magic/progression.json`, `ProgressionConfig`, `MageRank`, `XpCurve`, `Progression`; wired catalog sync in `MagicKits`, `KitCatalogNbt`, `ClientPayloads`; bumped `MagicData` `SCHEMA = 4` with schema `<= 3` migration (`clamp(5 * ledger_training, 1, 49)`) and removed `MageLevel` + scaling from `Power`; added `ProgressionTest` and schema 3 → 4 `MagicPersistenceTest`.
- **Checkpoint 2 (`e9fba11`, `7aba6a5`):** Hooked XP triggers (`Casting` mob/PvP/clash/break-free/dummy, `ArcaneGuilds` `LIVING_DEATH` / `SERVER_STOPPED` reset, `Progression.awardGuildJob`); added `/fc rank get|set`, `/fc xp add`, `/fc prestige set` (`ModCommands`); added tracked rank & dummy DPS sync (`ModNetwork`); added side HUD rank/level/XP bar + `<25%` low-HP warning + rank-up banner (`ClientEvents`), rank-up sound/rings/overhead badges & dummy DPS readout (`CastFx`, `ImpactFx`, `SoundStacks`), `LookScenes.Scene.RANKS` + `AutoBench` `"ranks"` job + `.github/workflows/ci.yml` `ranks` sheet, `en_us.json` keys, and `Step23Tests`.
- **Checkpoint 3 (`58ac0f5`):** Fixed `CastFx.renderOverhead` & `dummyDps` X-axis billboard scale (`pose.scale(scale, -scale, scale)` instead of `-scale`), enabled nameplates during `AutoBench` `"ranks"` (`LookBench.keepHud = true` with empty `ClientPayloads.state`), set integrated-server player `Attributes.MAX_HEALTH = 100` in `AutoBench` `"hud"`, and padded `ClientEvents` `lvlW` for the `18px` rank chip offset.

## In progress
- Visual verification on `58ac0f5` (`hud` and `ranks` PNGs inspected cleanly, but spotted one bug in `CastFx.render` noted below) and diagnosing why GitHub Actions `gametest` failed on CI while local NeoForge GameTests pass `130/130`.

## Next
1. **Fix `CastFx.java:270` rank flash early-return:**
   - Currently `CastFx.render` has `if (mc.level == null || STATES.isEmpty()) return;` at line `270` before calling `renderRankFlashes(canvas, camera, now, partial, sphere)` at line `289`. Because `STATES` is empty during `LookScenes.ranks` (and during out-of-combat rank-ups like `/fc xp add` or guild jobs), the glowing 3D rank-up flash rings in `renderRankFlashes` never draw in `ranks-day-impact.png` or `ranks-night-impact.png`.
   - Update `CastFx.render` so `renderRankFlashes` runs whenever any entry in `RANK_FLASHES` is active even when `STATES.isEmpty()`, and re-check `ranks-day-impact.png` / `ranks-night-impact.png` in `:fabric:runBenchClient`.
2. **Diagnose & fix GitHub Actions `gametest` failure on CI:**
   - CI run `48218359286` (on `58ac0f5`, job `148012898099`, `https://github.com/EvanSanniT/FairyCraft/actions/runs/48218359286/job/148012898099`) and run `48216918045` (on `7aba6a5`) both failed the `NeoForge GameTests` step (`Process completed with exit code 1`), while `build` passed (`48218359286`) and local clean `rm -rf neoforge/run-gametest && ./gradlew :neoforge:runGameTestServer --no-daemon` passed `130/130` (`BUILD SUCCESSFUL in 18s`).
   - Could not read raw CI logs from this sandbox (unauthenticated Actions log download returns 403 and the local webview browser hit `ISOLATED_WORLD_UNAVAILABLE`). Check job `148012898099` logs to see which test failed on Linux CI and fix it.
3. **Final visual & CI verification:**
   - Verify the practice dummy owner-only 5s DPS + last-hit floating readout and `<25%` HP low-health pulsing HUD bar (screenshots/clip).
   - Confirm all 4 CI jobs (`build`, `gametest`, `bench (fabric)`, `bench (neoforge)`) succeed.
   - Delete `HANDOFF.md` on the final commit before merging into `main` (and check whether Step 2.2 `PR 56` has been merged by Evan).

## Tests
- **Local `58ac0f5` build, checks, JUnit & GameTests:**
  - `./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon` → `BUILD SUCCESSFUL in 23s`
  - JUnit (`common/build/test-results/test/TEST-*.xml`): `22` suites, `110` tests, `0` skipped, `0` failures, `0` errors (`110/110` passed)
  - NeoForge GameTests: `All 130 required tests passed :)` (`130/130` passed)
  - Clean NeoForge GameTests re-run (`rm -rf neoforge/run-gametest && ./gradlew :neoforge:runGameTestServer --no-daemon`): `All 130 required tests passed :)`, `BUILD SUCCESSFUL in 18s`
- **Local `58ac0f5` Fabric AutoBench (`./gradlew :fabric:runBenchClient --no-daemon`):**
  - `BUILD SUCCESSFUL in 9m 5s`
  - `budget.txt`: `casts=30 peakLive=385 peakPlayer=119 peakCast=60 caps=600/150/90 result=PASS`
  - `formcost.txt`: `frames=171 formDrawsPerFrame=4.0 avgFormMs=0.083 maxFormMs=0.106 avgLayerMs=0.001 avgMagicWorldMs=0.164 maxMagicWorldMs=0.287 peakLive=0 cap=600`
  - Visually inspected `fabric/run-bench/screenshots/fairycraft-bench/auto/`:
    - `hud/hero-day-impact.png` ✓ (`Demon`, `[B] Lv 63 · B II  120 Jewel` cleanly inside box, `HP 100 / 100`, thin gold XP bar, `Ethernano 38/100`)
    - `ranks/ranks-day-wind-up.png`, `ranks/ranks-day-impact.png`, `ranks/ranks-night-impact.png` (nameplates `[D] Apprentice` and `[S] GuildAce IV` un-mirrored and `[S]` popped on beat 2 ✓; missing 3D rank flash ring due to `CastFx.java:270` early-return bug noted above)
- **Local NeoForge client:** Not run locally on Mac (`glfwGetPrimaryMonitor` headless display issue on EarlyDisplay); covered by CI `bench (neoforge)`.
- **GitHub Actions CI (`58ac0f5`, run `48218359286`):**
  - `build`: `success`
  - `gametest` (`148012898099`): `failure` (needs log inspection)
  - `bench (fabric)` / `bench (neoforge)`: still `in_progress` at handoff push time (this `HANDOFF.md` push triggers a new CI run due to `cancel-in-progress: true`).

## Decisions and open questions
- Kept deprecated no-op `MagicData.study()` stub so untouched `Bellwake.java:229` and `Requests.java:140` keep compiling without modifying `guild/`/`port/` behavior (`AGENTS.md` §2 rule 8).
- Left Step 2.2 `PR 56` (`magic/step-2.2-power-scale @ 87ed5fc`) untouched for Evan's merge decision; `magic/step-2.3-levels` was branched directly from it (`5c5c4e3`).

## How to run
```bash
JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" \
  ./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon
JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" \
  ./gradlew :fabric:runBenchClient --no-daemon
```
