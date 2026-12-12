# Phase 3 step 3.5 — Devil and God Slayers

[Plan](docs/magic/phase-3-plan.md#35-devil-and-god-slayers)

- Last agent: Codex, 2026-12-12.
- Done: based on main at dcabb483. The 16 move definitions, enabled schools, VFX, and rule/move tests landed in 7d2bd95.
- In progress: the draft is PR #102. The first GameTest run passed all 16 move tests and failed the two integration tests. The Mirror fixture now equips Ice-Make: Lance so its own Slayer immunity cannot absorb the reflected hit. The matchup fixture explicitly enables PvP and waits through the Bellow clash window.
- Next: verify the corrected GameTests and both benches on CI, inspect the three contact sheets and particle budgets, and update the draft. Remove this handoff before any ready-for-review transition.
- Tests: build and JUnit passed on aead02d and 4f0f706 (Dec 12). Initial GameTests failed the two integration fixtures on aead02d. Updated runs pending. Local Gradle distribution download was refused. Use the GitHub connector to fetch Actions logs if the CLI redirect fails.
- Names for Evan: God Slayer Heal, Black Lightning Ball, Lightning God's Armour, Fire God's Scythe.
- How to run: `./gradlew build :neoforge:runGameTestServer`; run each loader's client and the CI benches.
