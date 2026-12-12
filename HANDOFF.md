# Phase 3 step 3.5 — Devil and God Slayers

[Plan](docs/magic/phase-3-plan.md#35-devil-and-god-slayers)

- Last agent: Codex, 2026-12-12.
- Done: based on main at dcabb483. The 16 move definitions, enabled schools, VFX, and rule/move tests landed in 7d2bd95.
- In progress: Mirror Demon spell casting, Tartaros offer, immunity matchup, bench page, and original sound layers are authored. CI first passed build and JUnit on aead02d but reported a GameTest failure. This checkpoint adds annotations so the failure is visible even when GitHub logs cannot be fetched.
- Next: add move and school data, targeted rules and GameTests, Mirror Demon spell casting and offer coverage, tinted breath visuals, sounds and bench entries. Verify on both loaders and open a draft PR.
- Tests: build and JUnit passed in GitHub Actions on aead02d. GameTests failed on that checkpoint and logs are inaccessible from Cloud. Updated runs pending. Local Gradle distribution download was refused. Fabric and NeoForge visuals remain unverified.
- Names for Evan: God Slayer Heal, Black Lightning Ball, Lightning God's Armour, Fire God's Scythe.
- How to run: `./gradlew build :neoforge:runGameTestServer`; run each loader's client and the CI benches.
