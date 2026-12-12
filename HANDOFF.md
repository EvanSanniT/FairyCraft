# Phase 3 step 3.5 — Devil and God Slayers

[Plan](docs/magic/phase-3-plan.md#35-devil-and-god-slayers)

- Last agent: Codex, 2026-12-12.
- Done: based on main at dcabb483. The 16 move definitions, enabled schools, VFX, and rule/move tests landed in 7d2bd95.
- In progress: draft PR #102. The first full client bench found that the Ice Devil sword silhouette was too small and both lane projectiles looked alike. Updated the ice blade, Fire God jaws, Boreas and Lightning Cannon. Added an S-rank snapshot test. The step-branch rerun scopes catalog pages to these 16 spells and still runs scene and particle checks.
- Next: verify the corrected GameTests and both benches on CI, inspect the three contact sheets and particle budgets, and update the draft. Remove this handoff before any ready-for-review transition.
- Tests: 228 JUnit and 230 NeoForge GameTests passed on 9e91560. Full Fabric and NeoForge benches passed with all 16 moves captured in four views. A separate PR run failed the existing Solo Pilot and Ward test; branch GameTests were green. Final visual revision is queued. Local Gradle wrapper download was refused.
- Names for Evan: God Slayer Heal, Black Lightning Ball, Lightning God's Armour, Fire God's Scythe.
- How to run: `./gradlew build :neoforge:runGameTestServer`; run each loader's client and the CI benches.
