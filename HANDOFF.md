# Phase 4 magic overhaul, Part 3 — Spell audit

[Phase 4 pool plan](docs/magic/phase-4-plan.md) · [Spell CSV](docs/magic/audit/spells.csv) · [Fixes](docs/magic/audit/fixes.md) · [Creative review](docs/magic/audit/creative.md)

**Last agent** — Codex, 2026-12-21. Evan asked to stop here and hand this branch to Claude.

## Done

- `3e82fc1f` branched from `main` at `f50ab9e29`.
- `8ee42822` added the audit and generator fixes, 20 creative gameplay changes, equipment gates, GameTests, and the release sweep and contact-sheet jobs.
- `3e79169e` applied the shared hold dimensions to the new barriers and corrected projectile immunity for three single-target volleys. Both loader jars built locally and all 510 JUnit tests passed at that revision.
- The local release sweep at `3e79169e` completed all 1,974 tasks. The checked-in CSV includes those measurements for all 1,799 moves. There were zero terrain changes, 1,793 commits, 1,497 recorded hits, six rejected casts and 17 committed attacks with zero observed damage.
- All 38 school contact sheets and FCIMG steps passed on the [first release playtest run](https://github.com/EvanSanniT/FairyCraft/actions/runs/50744973588). The hold-size revision queued [another release playtest](https://github.com/EvanSanniT/FairyCraft/actions/runs/50848011115).

## In progress

- Five Step 3.11 chain and Firestorm GameTests failed when the generic shot change started applying unused non-piercing knockback parameters to existing spells like Fire Blast. This checkpoint puts non-piercing knockback behind an opt-in for only the audited Counterburst Shot and Driftwater Lance. The current code also preserves the old block-contact tolerance for ordinary shots. Rerun both suites on this checkpoint. The recorded live columns predate that fix.
- The six rejected casts are generic Weapon Arts. The bot harness finds a move's owner through its form field, but those six moves are shared and have no form. Select an owned weapon where `WeaponArts.art(entry)` resolves to the move under test, draw it, and retry through `weapon_art`.
- Review the 17 `LIVE_NO_DAMAGE` rows. Blood Bite has damage and heal fields, and the current fixture makes its attack target an ally. Use an enemy target for that attack. Other misses should be retried with fresh targets per cast so pins and other runtime state cannot leak between rows.

## Next

1. Finish isolating cast fixtures, rerun the dedicated sweep and replace the live columns with measurements from the final commit. Review any remaining cast or damage flags.
2. Rerun the full NeoForge GameTests and client smoke checks. Verify the final school sheets, the budget checks and visual coverage for the gameplay changes.
3. Open the draft PR for Claude with the final CSV counts. The user requested this handoff before PR creation.

## Tests

2026-12-21. Both loader jars built and JUnit passed 510/510 at `3e79169e`. The GameTest retry using the already-built resources reached five failed Step 3.11 assertions before the handoff. Completion of the new equipment GameTests has not been verified. The first release sweep and NeoForge school bench succeeded in CI. The local smoke runs were stopped before verification. [Build and test workflow](https://github.com/EvanSanniT/FairyCraft/actions/runs/50848011234)

Static CSV counts are 1,034 borrowed looks, 1,239 near copies, 13 mismatched ideas, and 1,034 theme-review rows. There are zero mechanical name, element, balance and reach flags. Flag totals overlap. Live columns record whole-fixture damage, so the difference from listed move damage can include applied stats, multiple targets, multiple hits and damage over time.

## Decisions

Existing FX blocks and preset alias tables belong to Gemini. The creative queue includes a proposal per flagged move. Older bound Celestial keys can be drawn in either hand or through their matching Arsenal entry. Taurus, Wool Shield and Spica Hole use their own drawn key entries. Move titles and IDs were retained.

## Run

- `python3 tools/data/spell_audit_fixes.py`
- `./gradlew build` followed by `./gradlew :neoforge:runGameTestServer`
- `./gradlew :neoforge:runPlaytestServer` followed by `python3 tools/audit/spell_audit.py --live neoforge/build/playtest/playtest/spells.tsv`
- `FC_AUDIT_SCHOOLS=water,fire ./gradlew :neoforge:runBenchClient`
- `python3 tools/audit/contact_sheets.py neoforge/run-bench/screenshots/fairycraft-bench/auto docs/magic/audit/spells.csv <output> water,fire`

Run Gradle launch commands serially in a checkout because NeoForge regenerates transformed resources that a running GameTest server reads.
