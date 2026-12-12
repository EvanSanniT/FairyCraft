# Phase 3 step 3.5 — Devil and God Slayers

[Plan](docs/magic/phase-3-plan.md#35-devil-and-god-slayers)

- Last agent: Codex, 2026-12-12.
- Done: read AGENTS.md, CLAUDE.md, the Phase 3 plan and canon rows. Based on main at dcabb483.
- In progress: implemented 16 move definitions, enabled all four kits, added palettes, VFX and sound-stack reuse, and authored move tests. Mirror Demon and bench setup still pending.
- Next: add move and school data, targeted rules and GameTests, Mirror Demon spell casting and offer coverage, tinted breath visuals, sounds and bench entries. Verify on both loaders and open a draft PR.
- Tests: build, JUnit, GameTests and both client runs pending.
- Names for Evan: God Slayer Heal, Black Lightning Ball, Lightning God's Armour, Fire God's Scythe.
- How to run: `./gradlew build :neoforge:runGameTestServer`; run each loader's client and the CI benches.
