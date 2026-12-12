# Phase 3 step 3.5 — Devil and God Slayers

[Plan](docs/magic/phase-3-plan.md#35-devil-and-god-slayers)

- Last agent: Codex, 2026-12-12.
- Done: based on main at dcabb483. The 16 move definitions, enabled schools, VFX, and rule/move tests landed in 7d2bd95.
- In progress: draft PR #102. The two player-target fixtures now wait out Minecraft's 60-tick join protection. Fixed the CI diagnostics pipeline to preserve the Gradle exit code.
- Next: verify the corrected GameTests and both benches on CI, inspect the three contact sheets and particle budgets, and update the draft. Remove this handoff before any ready-for-review transition.
- Tests: build and JUnit passed on da223ad (Dec 12). GameTest logs show 228 of 230 tests passed on da223ad, including all 16 move tests. The two player-hit integration fixtures failed despite the job reporting success because tee masked the Gradle exit status. Both fixes are in the following checkpoint. Local Gradle wrapper download was refused.
- Names for Evan: God Slayer Heal, Black Lightning Ball, Lightning God's Armour, Fire God's Scythe.
- How to run: `./gradlew build :neoforge:runGameTestServer`; run each loader's client and the CI benches.
