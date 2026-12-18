# Step 4.7 — Armour slots, Requip armour and weapon stats

[Phase 4 plan, section 7](docs/magic/phase-4-plan.md#7-requip-armour-and-weapons-with-real-stats) and [section 10b](docs/magic/phase-4-plan.md#10b-evans-dec-18-afternoon-list-1913-utc).

- **Last agent** Codex, 2026-12-18 UTC.
- **Done** Planning checkpoint `9d92f92` from `main` at `c64154c`. This checkpoint adds four persisted personal slots, a server-authoritative town purchase and reward API, and a temporary complete Requip set using the existing drawn Arsenal entry. Armour persistence and combat checkpoint `f181dc7`. This checkpoint gives Requip, Guns and Cards individual weapon profiles, level scaling, hit perks and a server-validated card throw with a bounded card effect. The original combined-realms handoff is in `main` at `c64154c`.
- **In progress** Armour and weapon combat and state sync are wired. The Ledger tab and live reward sources still need their callers.
- **Next** Add gear data, persistent personal armour and server-authoritative Requip and weapon effects in `common`. Connect reward content and the Ledger, then add JUnit and NeoForge GameTests. Verify save compatibility and smoke-test the Ledger on both loaders.
- **Tests** The local Gradle wrapper could not download Gradle 8.12.1 (connection refused, 2026-12-18). GitHub Actions runs build, JUnit, GameTests and both clients from pushes to this branch. Current feature checks are pending.
- **Decisions and open questions** The Ledger should show the four hidden slots and equipped stats with the existing interface styling. Step 4.7 adds no spells and the VFX spec has no new move rows for it. A basic card throw uses a seal, a tumbling card, a short trail and the existing weapon impact. Story quest integration depends on the step 4.3 engine, which is absent from this base.
- **How to run** `./gradlew build`, `./gradlew :common:test`, `./gradlew :neoforge:runGameTestServer`, `./gradlew :fabric:runClient` and `./gradlew :neoforge:runClient`.
- **Review** Open a draft PR when the step works so Claude can review and Evan can decide on `main`.
