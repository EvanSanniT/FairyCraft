# Step 4.7 — Armour slots, Requip armour and weapon stats

[Phase 4 plan, section 7](docs/magic/phase-4-plan.md#7-requip-armour-and-weapons-with-real-stats) and [section 10b](docs/magic/phase-4-plan.md#10b-evans-dec-18-afternoon-list-1913-utc).

- **Last agent** Codex, 2026-12-18 UTC.
- **Done** Read the step and repository instructions on `main` at `c64154c` and recovered a clean checkout from the archive for that revision after two Git download errors.
- **In progress** Trace the Arsenal, Ledger, player save and combat entry points to implement equipment without changing existing item IDs or spells.
- **Next** Add gear data, persistent personal armour and server-authoritative Requip and weapon effects in `common`. Connect reward content and the Ledger, then add JUnit and NeoForge GameTests. Verify save compatibility and smoke-test the Ledger on both loaders.
- **Tests** Build, JUnit, GameTests, Fabric and NeoForge clients pending as of 2026-12-18.
- **Decisions and open questions** The Ledger should show the four hidden slots and equipped stats with the existing interface styling. Step 4.7 adds no spells and the VFX spec has no new move rows for it. Story quest integration depends on the step 4.3 engine, which is absent from this base.
- **How to run** `./gradlew build`, `./gradlew :common:test`, `./gradlew :neoforge:runGameTestServer`, `./gradlew :fabric:runClient` and `./gradlew :neoforge:runClient`.
- **Review** Open a draft PR when the step works so Claude can review and Evan can decide on `main`.
