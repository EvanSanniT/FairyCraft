# HANDOFF — Phase 4 Part 4: Fair fights, v3

- **Branch:** `magic/p4-fair-fights` (merged `origin/main` @ `517121e6`, which includes PR #174 and PR #178)
- **PR:** [#179](https://github.com/EvanSanniT/FairyCraft/pull/179) (Draft — second review round complete; stopping for Claude's review)
- **Last agent:** Antigravity (Gemini), 2026-12-21

## Done (second review round)
- **Upgraded `SparringSim.java` to trustworthy multi-loadout sim:**
  - `5` sampled role-balanced loadouts per school (full eligible pool incl. `pool_b`, fixed seed `42L`), **`30` duels per pair (`21,090` duels total)**.
  - Accounts for multi-hit `reset_immunity` volley damage (matching `PowerScore.java`).
  - Reports per school: `avg`, `best`, `worst` win rate + best/worst loadout. Only schools with **`avg > 65%` or `avg < 35%`** count as outliers. Only spells with `games >= 180`, `winRate >= 58%`, and `lift >= +6%` vs own school average count as causes.
- **Applied Claude's targeted non-Slayer fixes (NO Slayer edits):**
  - `demonic_chains.json` & `pool_b_jutsu_shiki_binding_clause.json`: `duration_ticks` `45 → 34` (`-25%`), `slowness` `100 → 75` (`-25%`), `damage` `3 → 4` (keeps `pool.attack` band in `Step30RulesTest`).
  - `pool_b_wind_funnel.json`: `windup_ticks` `5 → 6` (no warning circle). `pool_b_magnetic_arc.json`: already `windup_ticks: 7` (`>= 6`, no warning circle). Neither exceeds 75% in the 5-loadout sim → kept range `20`.
  - `beast_arm_stone_bull.json`: `range` `14 → 6` (fist strike, damage kept at `16`).
  - `pool_b_giant_knee_guard.json` & `pool_b_firebreak_guard.json`: converted `:aura` → small `:shield` (`charge`, `windup_ticks: 16`, `radius: 1.6`, `hits: 1`, `reflect: false`; 1 s small shield per `IceGuard`), added to `WallSizesTest.WALLS`.
  - **`talus.json` catch:** kept `damage: 4` because it is a 4-shot `reset_immunity` volley (`max_hits_per_target: 3` = **`12` real damage/cast**); bumping to `10` would make it `30` damage/cast and break `Step30RulesTest`. Now in Earth's best loadout (`earth` avg `45.3%`).
- **Updated `docs/magic/balance/fair-fights.md`:**
  - BEFORE / AFTER table right at the top comparing `sparring-before.txt` vs `sparring-summary.txt`:
    - `OVER_75`: `205 / 703` → `206 / 703`
    - `HIGH_OUTLIERS (avg > 65%)`: **`6` → `5`**
    - `LOW_OUTLIERS (avg < 35%)`: `6` → `6`
    - `titan` avg `37.0% → 41.6%` (`best 59.5% → 62.6%`); `beast` `best 67.6% → 59.0%`; `wind` `best 76.6% → 71.2%`; `lightning` `best 75.2% → 73.4%`.
  - All other proposals marked `"waiting for the better sim"`; Slayer moves marked untouched for Claude's Part 6 (`magic/p4-slayers`).

## In progress
- Waiting for Claude's review of PR #179.

## Next
1. Merge `origin/main` into `magic/p4-fair-fights` after PR #177 merges (Claude will confirm).
2. Remove `HANDOFF.md` before final merge.
3. Next after approval: Phase 4 Part 5 (combat feel, per `gemini-magic-overhaul.md`).

## Tests
- `./gradlew build --no-watch-fs --console=plain`: **PASS** (11 s, 2026-12-21)
- `:common:test --no-watch-fs --console=plain`: **517/517 PASS** (`fail=0, skip=0`, 2026-12-21 — includes `Step30RulesTest`, `WallSizesTest`, `SpellReachTest`, `KitRulesTest`, `FairFightsRulesTest`)
- `:neoforge:runGameTestServer --no-watch-fs --console=plain`: **574/574 PASS** (`All 574 required tests passed :)`, 2026-12-21)

## How to run
```bash
./gradlew build --no-watch-fs --console=plain
rm -rf neoforge/build/gametest && ./gradlew :neoforge:runGameTestServer --no-watch-fs --console=plain
```
