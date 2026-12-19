# Step 4.10 Engineering Bench and vehicles

See [Phase 4, section 8](docs/magic/phase-4-plan.md#8-build-your-own-engines-and-vehicles).

- **Last agent** Codex, 2026-12-19.
- **Done** Created this branch from main at `483e370`. Recorded the allowed vehicle labels in `NAMES`.
- **In progress** Mapping the Edolas vehicle registry, frames, recipe unlocks, driving and renderer to the Engineering Bench.
- **Next** Build shared assembly with crafted parts and kept blueprints. Add Earth Land Mana fuel and upgrades, then add gameplay tests and bench captures for all four vehicles on both loaders.
- **Tests** Build, JUnit, NeoForge GameTests, Fabric client and NeoForge client pending.
- **Decisions and open questions** The existing Edolas vehicle family stays the basis for both worlds. New labels use the terms in Evan's brief. The guild Airship implementation is reserved for the later collaboration with Brad. The vehicle checks use the existing client bench. No move VFX row applies.
- **How to run** `./gradlew build :neoforge:runGameTestServer`, `./gradlew :fabric:runBenchClient` and `./gradlew :neoforge:runBenchClient`.
