# HANDOFF — `magic/even-out-balance`

- **Task:** Gemini: even out every school in player fights (Phase 4 balance pass)
- **Branch:** `magic/even-out-balance` (branched from `658c7b8a`, PR #220; will merge `origin/main` once PR #220 lands)
- **Last agent:** Antigravity, 2026-12-23

## Done
- Verified PR #220 (`658c7b8a`) and merged `origin/main` (`6d20a96d`) cleanly (`857fab1e`).
- Step 0: added 4A / 3A+M / 2A+M+D loadout-style breakdown to `BalanceTableTest` (with precomputed `Fighter`/`sampleLoadouts`). Captured 11-point baseline (`1:0,50:0,100:0,1:1,50:1,100:1,1:3,50:3,100:3,50:2,50:5`).
- Step 1: Spell Pass 1 & 2 — curbed top carrying outliers + added 2–6t windup; lifted crushed `pool_b_spirit_crossbeam` & `pool_b_high_speed_figure_eight`; made 68 non-starter dodges (`cost 4/6, cd 27/34`) and 121 non-starter defenses (`cost*0.80, cd*0.88`, shields ≤ 3 s, `pool/lost_pool/any.defense` mid `1.55 → 2.20`); fixed `pool_p8_gottfried` (`cd=70`, `cost=5`) and `direct_line_recall` (`cd=40`, `cost=4`) to pass `Part8RulesTest` & `Step313RulesTest`.
  - Quest DPS change across all 38 schools: `−1.9%` to `+0.1%` (well within ~5%).
  - `Step30RulesTest`, `StarterBalanceSheetTest`, `SpellReachTest`, `Part8RulesTest`, `Step313RulesTest` all green.
- Step 2: 6 dial rounds in `balance.json` (`pvp_dials`, `pvp_dials_prestige`, `form_dials`, `slayer_edges`, `slayer_edges_prestige`).
  - `FairFightsRulesTest` and `AnswerSpellsTest` all green (0 `EATEN >= 48%` across all 11 points!).
  - Lopsided pairs (before 120d → final 300d): `1:0` 21→12, `50:0` 36→22, `100:0` 29→28, `1:1` 24→17, `50:1` 48→23, `100:1` 80→50, `1:3` 127→16, `50:3` 134→23, `100:3` 185→79, `50:2` 46→32, `50:5` 132→28.
  - All `lightning_dragon v lightning_god` hopeless fights eliminated.
- Step 3: Quest DPS/Mana table at L1/L50/L100 included in `docs/magic/balance/even-everything.md` (3 tank schools flagged ≥30% below bare Magic Power median at L100; note Strength scales spells at Prestige III+).
- Added `common/src/test/java/com/arcaneguilds/magic/balance/EvenSchoolsTest.java` (passed in 24s combined with Step30/Part8/Step313).
- Generated `docs/magic/balance/even-everything.md` with full before/after tables, spell & dial diffs, quest DPS/Mana table, honest explanation of missed targets (3, 4, 8), and 5 `/duel fair` fights for Evan & Brad.

## In progress
- Ready for Claude's review and Evan's merge decision (delete `HANDOFF.md` before merging to `main`).

## Next
- Claude review of `magic/even-out-balance` (see `docs/magic/balance/even-everything.md`).
- Evan & Brad `/duel fair` check of the 5 matchups listed at the end of `even-everything.md`.
- Delete `HANDOFF.md` before merging to `main`.

## Tests
- `EvenSchoolsTest` ✓, `Part8RulesTest` ✓, `Step313RulesTest` ✓, `Step30RulesTest` ✓, `StarterBalanceSheetTest` ✓, `SpellReachTest` ✓, `FairFightsRulesTest` ✓, `AnswerSpellsTest` ✓.
- `:common:test`: 632/635 passed before the 2 fixes above (`Part8RulesTest` + `Step313RulesTest` now fixed & green; `WikiTest` fails locally only because `/usr/bin/python3` hits Xcode license exit 69 and CommandLineTools is Python 3.9 vs `build_wiki.py` 3.12 syntax — CI on Linux runs it cleanly).
- `:neoforge:runGameTestServer`: **659/659 passed** (clean build).

## Decisions and open questions
- Branched from `658c7b8a` (PR #220) per Evan's go-ahead; separate from `magic/story-battles`.
- Will not change `SparringSim` sampling, `Fighter`, `Allies`, or loosen existing test limits.

## How to run
```bash
BALANCE_TABLE="1:0,50:0,100:0,1:1,50:1,100:1,1:3,50:3,100:3" ./gradlew :common:test --tests '*BalanceTableTest'
./gradlew :common:test :neoforge:runGameTestServer
```
