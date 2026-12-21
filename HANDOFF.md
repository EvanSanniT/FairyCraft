# Phase 4 magic overhaul, Part 3 — Spell audit

[Phase 4 pool plan](docs/magic/phase-4-plan.md) · [Spell data](docs/magic/audit/spells.csv) · [Fixes](docs/magic/audit/fixes.md) · [Creative review](docs/magic/audit/creative.md)

**Last agent** — Codex, 2026-12-21.

## Done

- `3e82fc1f` branched from `main` at `f50ab9e29`. The current checkpoint audits 1,799 move definitions across 38 schools and applies gameplay and element fixes at the generators.
- Ported Claude's release sweep from `12fc5f19`. Changed the sweep and recording fixture to equip matching items, enter the required form and drive the server cast. Added school contact-sheet jobs.
- Added NeoForge GameTests for wrong armour, sheathing during the tell, drawn soul without active form, wrong Arsenal key, and a wrong bound key in hand.

## In progress

- Run both loader builds and the GameTests. The first local Gradle invocation could not download the wrapper directly. The task-local JDK and Cloud HTTP proxy are now resolving dependencies.
- Collect the release sweep TSV and merge it into the review CSV. Collect the AutoBench sheets and verify coverage.

## Tests

2026-12-21 static audit covers all 1,799 definitions. Mechanical name, element, balance and reach flag counts are zero. The generator migration has been checked for a clean second run. The initial JUnit run passed 508 of 510 tests. This checkpoint adds the shared hold-to-widen and volley immunity settings identified by WallSizesTest and VolleyRulesTest. Rerun pending.

## Decisions

Existing FX blocks and preset alias tables are owned by Gemini. The creative queue includes a proposal per flagged move, with 20 pool gameplay changes in this checkpoint. Earlier bound Celestial focuses can be drawn physically in either hand. A matching Arsenal key can also authorize its bound focus from inventory. Taurus, Wool Shield and Spica Hole use their own key entries. No move titles or ids were changed.

## How to run

- `python3 tools/data/spell_audit_fixes.py`
- `python3 tools/audit/spell_audit.py`
- `./gradlew build :neoforge:runGameTestServer`
- `./gradlew :neoforge:runPlaytestServer`
- `python3 tools/audit/spell_audit.py --live neoforge/build/playtest/playtest/spells.tsv`
- `FC_AUDIT_SCHOOLS=water,fire ./gradlew :neoforge:runBenchClient`
- `python3 tools/audit/contact_sheets.py neoforge/run-bench/screenshots/fairycraft-bench/auto docs/magic/audit/spells.csv <output> water,fire`
