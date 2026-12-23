# HANDOFF — `magic/even-out-balance`

- **Task:** Gemini: even out every school in player fights (Phase 4 balance pass)
- **Branch:** `magic/even-out-balance` (branched from `658c7b8a`, PR #220; will merge `origin/main` once PR #220 lands)
- **Last agent:** Antigravity, 2026-12-23

## Done
- Verified PR #220 (`658c7b8a`) state and Evan's approval to branch from it.
- Read `AGENTS.md`, `transformations-and-spirits.md`, `even-schools.md`, `balance.json`, `SparringSim.java`, `Fighter.java`, `Allies.java`, `FairFights.java`, `BalanceBands.java`, `BalanceTableTest.java`, `FairFightsRulesTest.java`, `AnswerSpellsTest.java`, `Step30RulesTest.java`, `ShieldBehavior.java`, `IceGuard.java`.
- Step 0 complete: added 4A / 3A+M / 2A+M+D loadout-style breakdown to `BalanceTableTest` (with precomputed `Fighter`/`sampleLoadouts` so it runs fast) and captured full 11-point baseline (`1:0,50:0,100:0,1:1,50:1,100:1,1:3,50:3,100:3,50:2,50:5`).
  - Baseline highlights: 4A averages 62.6–64.9%; 3A+M 58.7–62.7%; 2A+M+D 47.1–48.3%.
  - Lopsided pairs: P0 21/36/29, P1 24/48/80, P3 127/134/185, P2 50:2=46, P5 50:5=132.
  - Top carrying spells identified (+28 to +49% lift): `pool_b_ice_make_arrows`, `pool_p8_gottfried`, `animal_soul_feather_shot`, `pool_b_animal_soul_quill_flick`, `pool_p8_card_magic_straight_flush`, `purple_rain`, `pool_b_arc_of_time_deferred_strike`, `arc_of_time_rewind_strike`, `pool_b_arc_of_time_aftershock_loop`, `maguilty_rain`/`pulse`, `overcharge`, `gale_lance`, `animal_soul_penguin_slide`, `pool_b_giant_shoulder_drop`, `pool_p8_ice_make_titan_feet`, `pool_p8_requip_executioners_sword`, `urano_metria`.
  - Key root cause for Target 8: `pool.defense` mid was 1.55 vs `starter.defense` 2.83 (45% weaker!), and shields/walls averaged 9.7 Mana while dodges cost 5–7 Mana / 30–40t CD.
- Spell Pass 1 & 2 complete and green on `Step30RulesTest`, `StarterBalanceSheetTest`, and `SpellReachTest`:
  - Curbed top carrying outlier attacks + added 2–6t windup (plus `giant_shadow`, `arc_of_time_age`, `beast_arm_stone_bull` in Pass 2); lifted crushed `pool_b_spirit_crossbeam` and `pool_b_high_speed_figure_eight`.
  - Cheaper/quicker non-starter dodges (`cost 4/6, cd 27/34`) and defenses (`cost * 0.80, cd * 0.88`, shields/walls min 20t), lifted `pool.defense` / `lost_pool.defense` / `any.defense` mid `1.55 -> 2.20` (still below `starter.defense` 2.83).
  - Average quest DPS change ≤ 2.3% across all 38 schools.
  - Finding on Target 8 (`4A <= 58%`): making pool defenses/dodges 20% cheaper only lowered `4A` by ~1% (63.8% → 62.8%) because `SparringSim`'s `usual mix` bot only has 2 attack buttons (vs 4 for `4A`), reacts 45% of the time without interrupting cast gap/windup, and blocks 40–72% (vs real `IceGuard` blocking 100% and dodges living outside the 4 slots on Z/C!). We do NOT alter `SparringSim` to game Target 8; we will report this plainly.
- Dial Round 2 cut lopsided pairs dramatically: `50:0` 36→24, `50:1` 48→13, `50:3` 134→59, `1:1` 24→21, `1:3` 127→67. Zero `lightning_dragon v lightning_god` hopeless fights remain.

## In progress
- Dial Round 3 `BALANCE_TABLE` (`1:0,50:0,100:0,1:1,50:1,100:1,1:3,50:3,100:3`) running to tighten the few P3 overshoots and `EATEN >= 48%` pairs.

## Next
1. Analyze Round 1 results; tune any remaining outlier spells / defense costs.
2. Tune dials in `balance.json` (`pvp_dials_prestige` → `form_dials` → `pvp_dials` → `slayer_edges` / `slayer_edges_prestige` / `slayer_edge_fade`), including Dragon vs God Slayer hopeless pairs (keeping God Slayer advantage and canon `not_from`).
3. Check Prestige II vs III and V; write quest DPS/Mana table at L1/L50/L100.
4. Add JUnit test covering targets 1, 2, 3, 5, 8 at L50 P0/P1/P3 (< 1 min).
5. Final `BALANCE_DUELS=300` run, write `docs/magic/balance/even-everything.md`, run `./gradlew :common:test :neoforge:runGameTestServer`.
6. Check if PR #220 merged to `origin/main` and merge `main` if so; remove `HANDOFF.md` before merge, push and report PR.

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
