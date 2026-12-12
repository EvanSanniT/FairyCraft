# Phase 3 step 3.5 — Devil and God Slayers

[Plan](docs/magic/phase-3-plan.md#35-devil-and-god-slayers)

- Last agent: Codex, 2026-12-12.
- Done: based on main at dcabb483. The 16 move definitions, enabled schools, VFX, and rule/move tests landed in 7d2bd95.
- In progress: added the Mirror Demon duel snapshot and targeted spell projection, Tartaros offer test, immunity matchup test, and reduced-effects bench page. Validation is pending.
- Next: add move and school data, targeted rules and GameTests, Mirror Demon spell casting and offer coverage, tinted breath visuals, sounds and bench entries. Verify on both loaders and open a draft PR.
- Tests: build, JUnit, GameTests and both client runs pending.
- Names for Evan: God Slayer Heal, Black Lightning Ball, Lightning God's Armour, Fire God's Scythe.
- How to run: `./gradlew build :neoforge:runGameTestServer`; run each loader's client and the CI benches.
