# HANDOFF — Phase 4 Part 4: Fair fights, v3

- **Branch:** `magic/p4-fair-fights` (merged `origin/main` @ `517121e6`, which includes PR #174 and PR #178)
- **PR:** [#179](https://github.com/EvanSanniT/FairyCraft/pull/179) (Draft — waiting for Claude's review & Evan's approval of `docs/magic/balance/fair-fights.md`)
- **Goal:** Phase 4 Part 4 — softer anti-spam cooldown floors (Evan's Dec 21 decision) in `balance.json`, stun-lock rules unchanged, upgraded sparring bots with role-balanced 4-spell loadouts + strafing + wind-ups + reactive shields/walls/dodges, "Proposed fixes for Evan" (NOT applied yet), fix CI GameTest failure (`cosmeticsneverchangeattributesorspelldamage`), and keep Slayer move data/looks untouched for Claude's Part 6 branch (`magic/p4-slayers`).
- **Last agent:** Antigravity (Gemini), 2026-12-21

## Done
- **Merged `origin/main` (`517121e6`):** cleanly brought in PR #174 (Wardrobe/Requip) and PR #178 (Spell Audit). No conflicts.
- **PR #177 (`magic/p4-spirits-canon`):** fast-forwarded local branch to Claude's merge commit `21e55585` (skipped step 1). Verified `build` ✓, `load-test` ✓, `gametest` ✓ on GitHub Actions; `bench (fabric)` and `bench (neoforge)` still in progress.
- **Softer cooldown floors in `balance.json` (`"fair_fights"`):**
  - `common/src/main/resources/data/arcaneguilds/magic/balance.json`: single source of truth (`cast_gap_ticks=8`, `free_window_ticks=30`, `long_hold_ticks=40`, `long_hold_break_hits=3`, `poke_floor_ticks=10`, `single_target_floor_ticks=30`, `area_floor_ticks=60`, `hold_floor_ticks=120`, `hard_to_dodge_single_floor_ticks=40`, `hard_to_dodge_area_floor_ticks=70`, `finisher_floor_ticks=200`, `boss_party_health=[1.0, 1.7, 2.3, 2.8]`).
  - `common/src/main/java/com/arcaneguilds/magic/balance/FairFights.java`: loads `"fair_fights"` from `balance.json` and exposes `reload(JsonObject)` wired into `MagicKits.loadBalanceBands` so datapack reloads tune values without code edits.
  - Updated counts: **1,321 / 1,799** spells raised (`finisher=35`, `hold=120`, `area=454`, `single-target=712`, `poke=0`, `3x hold=283`, `hard-to-dodge high-dmg=146`).
- **Upgraded `SparringSim.java`:**
  - Role-balanced 4-spell loadouts (1 non-hold damage, 1 area/control, 1 defense shield/wall/aura, 1 movement dodge/blink/teleport, filling gaps with best combat spells).
  - 2D circular arena (`r=20`) with tangential strafing and effective preferred range (never camping outside primary offensive spell reach).
  - Wind-ups before firing + reactive defense within `<= 6` ticks of incoming big hits (`damage >= 10`) or hard holds (dodge `6t` pass-through window or shield/wall mitigation + hold block; shields/walls also usable while pinned).
  - New results: `MATCHUPS=703 OVER_70=439 OVER_75=439` (`teleport` dropped `92.2% -> 55.9%`, `arc_of_time` `71.6% -> 53.2%`, `wind` rose `18.1% -> 60.5%`).
- **`docs/magic/balance/fair-fights.md`:**
  - Updated rules, softer-floor counts, full upgraded sparring report, **Proposed fixes for Evan (NOT applied yet — awaiting approval)** naming top outlier causing spells + all `439` matchups `>75%` with their `1–3` winning causing spells (Slayer moves flagged as proposals only for Claude's Part 6), and all `1,321` raised spells.
- **Fixed CI GameTest failure (`cosmeticsneverchangeattributesorspelldamage`):**
  - Was failing `179.52002 vs 0.0` because `Step413Tests` recast Fire's `start1` while still on cooldown. Added `st.clearCooldownsForTest()` right beside `st.regen(st.maxMana())` in `Step413Tests.java`.
- **Untouched:** zero Slayer move data or Slayer looks modified (reserved for Claude's `magic/p4-slayers` Part 6).

## In progress
- Draft PR #179 updated and waiting for Claude's review and Evan's approval of `docs/magic/balance/fair-fights.md` (specifically the **Proposed fixes for Evan** list).

## Next
1. Merge `origin/main` into `magic/p4-fair-fights` again once PR #177 merges.
2. Claude reviews PR #179; Evan approves/adjusts the **Proposed fixes for Evan** list in `docs/magic/balance/fair-fights.md`.
3. Remove `HANDOFF.md` before final merge.

## Tests
- `./gradlew build --no-watch-fs --console=plain`: **PASS** (13 s, 2026-12-21)
- `:common:test --no-watch-fs --console=plain`: **517/517 PASS** (`fail=0, skip=0`, 2026-12-21)
- `:neoforge:runGameTestServer --no-watch-fs --console=plain`: **574/574 PASS** (`All 574 required tests passed :)`, 2026-12-21 — includes `cosmeticsneverchangeattributesorspelldamage` and all 5 `FairFightsTests`)

## Decisions and open questions
- **Evan's approval needed:** Review `## Proposed fixes for Evan` in `docs/magic/balance/fair-fights.md` (top outliers: `pool_b_magnetic_arc`, `thunder_palace`, `urano_metria`, `star_shot`, `explosion_cards`, `thunderbolts_fate`, `pool_b_wind_funnel`, `vacuum_burst`, `pool_b_arc_of_embodiment_paper_drake`, `beast_arm_stone_bull`, `pool_b_fiend_step`, `demonic_chains`; weak outliers: `talus`, `pool_b_giant_knee_guard`, `pool_b_firebreak_guard`; Slayer entries flagged as proposals only for Part 6).

## How to run
```bash
./gradlew build --no-watch-fs --console=plain
rm -rf neoforge/build/gametest && ./gradlew :neoforge:runGameTestServer --no-watch-fs --console=plain
```
