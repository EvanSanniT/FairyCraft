# HANDOFF — Phase 3 step 3.13: Balance pass

- **Plan:** [docs/magic/phase-3-plan.md](docs/magic/phase-3-plan.md) sections 0–3, step 3.0, and step 3.13
- **Branch:** `magic/step-3.13-balance` (created from `origin/main` @ `e98fb12`, after step 3.12b PR #125 merged)
- **Last agent:** Antigravity (Gemini), 2026-12-15
- **Parallel work boundary:** Step 3.14 (`magic/step-3.14-load-test`) may run in parallel. Keep edits to shared Java files minimal (`PowerScore.java`, `BalanceReport.java`, `BalanceBands.java`, `ModNetwork.java`, `TravelModes.java`).

## Done
- Generated baseline `docs/magic/balance-3.13-before.csv` from `Step30RulesTest` (`849` scored rows across moves, 76 movement spells, full forms, items, and weapon kinds).
- Audited baseline findings against step 3.13 requirements:
  - Phase 3 Lost Magic (wave 1-4) and step 3.12b movement spells (`76`) fit within current bands, EXCEPT `PowerScore` does not yet include 1st-gen Dragon Slayer `+10%`, and `balance.json` lacks dedicated `lost_starter.*` and `lost_pool.*` bands.
  - Flagged over-band moves: `rock_avalanche` (`76`), `storm_bringer` (`79`), `water_lock` (`77`), `ice_make_snow_dragon` (`73`), `water_slicer` (`67`), `high_speed_rush` (`66`).
  - Flagged under-band moves: `sensory_link` (`14`), `darkness_stream` (`16`), `direct_line` / `direct_line_rescue` / `direct_line_drop` / `direct_line_recall` (`10–20`), `beast_arm_iron_bull` / `*_partial` soul forms (`14–19`), `animal_soul_harpy` (`23`), `satan_soul_full` (`31`), `dark_ecriture_*` / `heavenly_body_*` (`16–37`).
  - Area volleys (`revolvers_ricochet`, `card_storm`, `heavens_wheel_circle_sword`, `heavens_wheel_sword_storm`): AoE wide-fan spreads hit 1x per target (`reset_immunity` off); `PowerScore` already scores them as 1 hit per target, so per-shot stats need tuning (`Circle Sword`, `Sword Storm`, `Ricochet`) rather than turning them into single-target shotguns.
  - Item rarity order: `item_epic.attack` (`34`) < `item_rare.attack` (`37`) and `item_uncommon.attack` (`35`) < `item_rare.attack`; `item_common.attack`, `item_legendary.attack`, and `item_*.defense` lack calibrated bands in `balance.json`, and 3.9/3.10 item/soul spells sit mostly around Display `22–28` (`item_*.defense` at `4–23`).
  - Weapon Arts (`weapon_*`) have 6s/15-Mana spec in `Step38bRulesTest` (`score 3–7`), scored against `item_epic.attack` unless given a `"weapon_art.attack"` band; weapon kinds (`sword` `+21%`, `spear` `-18%`, `pistol` `+67%`, `rifle` `-33%`) need `weapons.json` rate/mana tuning.
  - Movement forms (`TravelModes.MODES`): `Lightning Travel` is `7` Mana / `1.5 s` (`30t`) vs target `14` Mana / `2.5 s` (`50t`); `Star Step` and others need parity check against `Teleport: Blink` (`12` Mana, `2 s`).

## In progress
- Designing & applying data + minimal Java updates for step 3.13.

## Next
1. Update `PowerScore.java`, `BalanceReport.java`, and `ModNetwork.java` so 1st-gen Dragon Slayer `+10%` counts in `PowerScore`, Lost Magic uses its own `lost_starter` / `lost_pool` bands, and Weapon Arts use `weapon_art.attack`.
2. Tune `TravelModes.MODES` (`Lightning Travel` 14 Mana / 2.5 s cd, line up all movement forms).
3. Tune `weapons.json` + move JSONs (starters, pools, walls/shields within 1/2/3 s rule, Teleport 2 s cd rule, Water Lock lock+5 s rule, partial & full forms, item attacks climbing Common < Uncommon < Rare < Epic < Legendary, item defenses, volleys, Weapon Arts) and update `balance.json`.
4. Harden `Step30RulesTest` so ALL moves outside ±15% fail (not just Phase 3) and item rarity order failure is a hard test assertion; update `Step33-36RulesTest`, `StarterBalanceSheetTest`, and add `Step313RulesTest` + `Step313Tests`.
5. Generate & commit `docs/magic/balance-3.13-after.csv` and write `PLAYTEST-3.13.md`.
6. Run `./gradlew :common:test`, `./gradlew build`, `:neoforge:runGameTestServer`, verify green CI, and open Draft PR.

## Tests
- Baseline `./gradlew :common:cleanTest :common:test --tests com.arcaneguilds.magic.Step30RulesTest`: PASS with 560 pre-step-3.13 warnings (Phase 1/2/items/weapons).

## Shared files touched
- None committed yet (plan: `PowerScore.java`, `BalanceReport.java`, `ModNetwork.java`, `TravelModes.java`).

## How to run
- `./gradlew :common:test`
- `./gradlew build`
- `./gradlew :neoforge:runGameTestServer`
