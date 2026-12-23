# HANDOFF — `magic/even-out-balance`

- **Task:** Gemini: even out every school in player fights (Phase 4 balance pass)
- **Branch:** `magic/even-out-balance` (branched from `658c7b8a`, PR #220; will merge `origin/main` once PR #220 lands)
- **Last agent:** Antigravity, 2026-12-23

## Done
- Verified PR #220 (`658c7b8a`) state and Evan's approval to branch from it.
- Read `AGENTS.md`, `transformations-and-spirits.md`, `even-schools.md`, `balance.json`, `SparringSim.java`, `Fighter.java`, `Allies.java`, `FairFights.java`, `BalanceBands.java`, `BalanceTableTest.java`, `FairFightsRulesTest.java`, `AnswerSpellsTest.java`, `Step30RulesTest.java`, `ShieldBehavior.java`, `IceGuard.java`.
- Checked `origin/main` (`d2e3bbb1`, PR #220 not merged yet).

## In progress
- Step 0: adding the 3 loadout-style breakdown (4 attacks, 3 attacks + 1 movement, 2 attacks + 1 movement + 1 defence; 40 random loadouts per school vs usual mix) to `BalanceTableTest` and capturing the baseline table across all 9 level:prestige points (+ sanity check at P2 and P5).

## Next
1. Capture baseline `BALANCE_TABLE` (save to scratch / `docs/magic/balance/even-everything.md` before data).
2. Audit flagged carrying spells, worst-loadout weak spells, and whether bots block/dodge fairly vs real game mechanics.
3. Tune spells (no new spells/names, keep shields ≤ 3 s, keep quest DPS within ~5%, keep `BalanceBands` green).
4. Tune dials in `balance.json` (`pvp_dials_prestige` → `form_dials` → `pvp_dials` → `slayer_edges` / `slayer_edges_prestige` / `slayer_edge_fade`), up to ~6 rounds.
5. Check Prestige II vs III and V; compute quest DPS/Mana table at L1/L50/L100.
6. Add JUnit test covering targets 1, 2, 3, 5, 8 at L50 P0/P1/P3 (< 1 min).
7. Final `BALANCE_DUELS=300` run, write `docs/magic/balance/even-everything.md`, run `./gradlew :common:test :neoforge:runGameTestServer`.
8. Merge `origin/main` when PR #220 lands, remove `HANDOFF.md` before merge, push and report PR.

## Tests
- Baseline not run yet.

## Decisions and open questions
- Branched from `658c7b8a` (PR #220) per Evan's go-ahead; separate from `magic/story-battles`.
- Will not change `SparringSim` sampling, `Fighter`, `Allies`, or loosen existing test limits.

## How to run
```bash
BALANCE_TABLE="1:0,50:0,100:0,1:1,50:1,100:1,1:3,50:3,100:3" ./gradlew :common:test --tests '*BalanceTableTest'
./gradlew :common:test :neoforge:runGameTestServer
```
