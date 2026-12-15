# HANDOFF — Phase 3 step 3.13: Balance pass

- **Plan:** [docs/magic/phase-3-plan.md](docs/magic/phase-3-plan.md) sections 0–3, step 3.0, and step 3.13
- **Branch:** `magic/step-3.13-balance` (branched from `origin/main` @ `e98fb12`, after step 3.12b PR #125 merged)
- **Last agent:** Antigravity (Gemini), 2026-12-15
- **Parallel work boundary:** Step 3.14 (`magic/step-3.14-load-test`) may run in parallel. Keep edits to shared Java files minimal (listed below).

## Done
- Generated & committed baseline [docs/magic/balance-3.13-before.csv](docs/magic/balance-3.13-before.csv) (`849` rows, `560` pre-3.13 warnings) and tuned final [docs/magic/balance-3.13-after.csv](docs/magic/balance-3.13-after.csv) (`849` rows, `0` warnings, `0` failures).
- **Engine & scoring (`PowerScore.java`, `BalanceReport.java`, `ModNetwork.java`):**
  - Added `SchoolDef`-aware `PowerScore.score(move, school, moves)` so 1st-gen Dragon Slayer `+10%` counts in `PowerScore`, `/fc balance report`, and `/fc devmode` tooltips.
  - Added explicit `lost_starter.*` & `lost_pool.*` bands in `balance.json` (updating `Step33RulesTest`, `Step34RulesTest`, `Step35RulesTest`, `Step36RulesTest` to check dedicated Lost bands rather than inherited `substring(5)`).
  - Kept `Step216` rookie curves (`homing_shot`, `direct_line`) and `SpellReach` bounds intact (`SpellReachTest`), credited `cooldown_until_end` cycle cost for `Water Lock`, credited multi-strike persistence on `persist: true` melee forms (`Beast Arm: Iron Bull` & 48 `*_partial` souls), credited `swap_ally` protection on `Direct Line: Rescue` (plus brief Resistance II self-brace), grouped `weapon_art: true` moves into `weapon_art.attack` (preserving `Step38b`'s 15 Mana / 6 s spec), and matched `item.isSoul() && item.form()` partial soul forms to `item_<rarity>`.
- **Flagged & non-item balance pass (`tools/data/balance313.py` -> `moves/*.json`, `balance.json`):**
  - Tuned over-band moves (`rock_avalanche` 76->42, `storm_bringer` 79->43, `water_lock` 77->38 while keeping `60 + 100 = 8 s` lock+5 s cooldown, `ice_make_snow_dragon` 73->40, `water_slicer` 67->39, `high_speed_rush` 66->47) and under-band moves (`sensory_link` 14->42, `darkness_stream` 16->45, plus remaining Phase 1/2/3.12b starters, pools, walls within 1/2/3 s size limit, Teleport spells keeping 2 s cooldowns, and full forms).
  - Kept area volleys (`revolvers_ricochet`, `card_storm`, `heavens_wheel_circle_sword`, `heavens_wheel_sword_storm`) as true 1-hit-per-target wide AoE spreads (`reset_immunity` off) and tuned per-shot stats into their bands.
  - Tuned all Common/Uncommon/Rare/Epic/Legendary item & soul moves so item rarity climbs strictly (`Common 28 < Uncommon 33 < Rare 38 < Epic 43 < Legendary 48` for attacks; `26 < 29 < 32 < 35 < 38` for defenses) and tuned `weapons.json` so all 6 weapon kinds fit `item_*.weapon`.
- **Movement forms (`TravelModes.java`):**
  - Raised `Lightning Travel` from `7 Mana / 1.5 s` to `14 Mana / 2.5 s` (`50` ticks, dist `6..12`).
  - Aligned `Star Step` (`10 Mana / 2.0 s`), kept `Teleport: Blink` (`12 Mana / 2.0 s`), lowered `Flight Armor` (`0.20..0.55`) and `Meteor` (`0.25..0.75`, drain `7`) below `High Speed: Run` (`0.30..1.00`), keeping Water & Ice cleanly faster than walking and well below High Speed and Teleport.
- **Tests & Playtest checklist:**
  - Hardened `Step30RulesTest` so ANY move > 15% outside its band fails (no more Phase 1/2/item warning exemptions) and item rarity order (`BalanceReport.rarityOrderProblems` + mean escalation) is a hard failure; added `Step313RulesTest` and `Step313Tests` (5 `@GameTest`s).
  - Authored `PLAYTEST-3.13.md` at repo root (to be moved to `docs/magic/` before marking PR ready for merge).

## In progress
- Running final post-edit checks and waiting on GitHub Actions CI (`build`, `gametest`, `bench (fabric)`, `bench (neoforge)`).

## Next
- Remove `HANDOFF.md` and move `PLAYTEST-3.13.md` -> `docs/magic/PLAYTEST-3.13.md` only when marking the PR ready to merge after Evan's review.

## Tests
- `./gradlew :common:clean :common:test`: PASS (271/271, 0 failed, 0 skipped, 2026-12-15)
- `./gradlew build`: PASS (`checkCommonImports`, `checkMagicLook`, `:common:build`, `:fabric:build`, `:neoforge:build`, 2026-12-15)
- `./gradlew :neoforge:runGameTestServer`: PASS (326/326 required GameTests, 0 failed, 2026-12-15)

## Shared files touched (for parallel 3.14 coordination)
- `common/src/main/java/com/arcaneguilds/magic/balance/PowerScore.java`
- `common/src/main/java/com/arcaneguilds/magic/balance/BalanceReport.java`
- `common/src/main/java/com/arcaneguilds/core/network/ModNetwork.java`
- `common/src/main/java/com/arcaneguilds/magic/TravelModes.java`

## How to run
- `./gradlew :common:clean :common:test`
- `./gradlew build`
- `./gradlew :neoforge:runGameTestServer`
