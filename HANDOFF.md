# Phase 4 Part 8 · 30 spells per school

Last agent Codex, 2026-12-21. Branch `magic/p4-pools-30` from `319e5ed9`. [Plan](docs/magic/codex-implementation-plan.md#phase-2-magic-progression-and-combos).

## In progress

Evan requested an immediate stop and push for Claude to take over. No draft PR yet. Do not merge, tag, release or push to main. Claude owns remaining checks and GitHub follow-up.

## Done

- b1ebbdb1 and bd33ce54 record the 60 additions and 26 original renames approved by Evan. Wiki returned 402, so canon labels rely on repo references.
- 48471fe9 through 748cbf8f bring Ice-Make, Requip, Card, Guns and Celestial to 30 ladder spells each with chest scrolls. 467 more entries get combat traits. See tools/data/pools_p8.py, pool_traits.py, Part8Combat, Part8Looks and Part8Presets. 497b16d4 adds targeting and interactions. Preserve Slayer and Part 4 exclusions.
- 10c4c3b3 and 4aaf7282 implement solid, posed accessories for 150 magic_item entries with shared shapes, school colour, rarity trim and viewer sync. Evan accepts equipment spells counting elsewhere and wants 3D cosmetic-style depth. [NeoForge side capture](docs/magic/media/part8/school-gear-side.png) shows Water vial, bracelet and pendant. PoolLadder still excludes equipment.
- This checkpoint updates localization and donor handling, static CSV, comparison tool and front bench setup. The first front shot showed power-ups because scene initialization cleared the wardrobe selection. Fix unverified.

## Tests and decisions

2026-12-21 common JUnit 518/518 including FairFightsRulesTest, Fabric and NeoForge loader builds passed before final bench change. 703 matchups, 183 above 75%, 5 high and 7 low outliers. Review Celestial 76.2%, Guns 70.1%, Requip 35.5%. Previous GameTests 590/591 before Lance slow restoration in 38f52723. Stopped 592-test rerun at Evan's request. NeoForge bench side verified, Fabric client pending. No complete VFX, performance, reduced-motion or old-world check.

Fresh base audit 1,218 near-copy rows (older checked-in CSV 1,239), now 503 of 1,859. Restoring old preset IDs in memory leaves 903. Remaining 268 Slayer and 235 non-Slayer outside pool_moves. No non-Slayer pool flags for near-copies. Static CSV has blank live columns. 704 borrowed looks, 709 theme reviews and 13 theme ideas remain. No name, band, element or reach flags.

## Next and how to run

1. Review behavior against NAMES-P8.md. Some concepts are approximations, including Joker’s Switch (dodge/invisibility), Ice Clone (backstep plus delayed burst) and Evening Wish (immediate healing). Review shared look silhouettes with Gemini.
2. Run the final generator only. Historical pools412.py replay drifts unrelated legacy entries including Slayers. Never commit those. If running spell_audit_fixes.main restore pool_b_firebreak_guard and pool_b_giant_knee_guard afterwards.
3. Run serially on JDK 21, check front and side, then open a draft PR with per-school table for Claude review. Do not wait on GitHub for Evan.

```sh
python tools/data/pools_p8.py
python tools/audit/spell_audit.py
base=$(mktemp -d)
git archive 319e5ed9 tools common/src/main | tar -xC "$base"
(cd "$base" && python tools/audit/spell_audit.py --output /tmp/part8before.csv)
python tools/audit/part8.py /tmp/part8before.csv docs/magic/audit/spells.csv
./gradlew build :common:test :neoforge:runGameTestServer
FC_BENCH_P8_GEAR=1 ./gradlew :fabric:runBenchClient :neoforge:runBenchClient
```
