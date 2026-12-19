# Step 4.10 Engineering Bench and vehicles

See [Phase 4, section 8](docs/magic/phase-4-plan.md#8-build-your-own-engines-and-vehicles).

- **Last agent** Codex, 2026-12-19.
- **Done** Branch and name list in `6fe9a4a`. This checkpoint adds shared assembly, the four Earth Land frames, crafted recipes, reward hooks, Mana drive and vehicle upgrades.
- **In progress** Checking compilation and the new assets against both loaders.
- **Next** Add gameplay tests for assembly, blueprint grants, Mana versus shard power, and upgrades. Add bench captures for all four vehicles on both loaders. Verify CI and open a draft PR.
- **Tests** Build, JUnit, NeoForge GameTests, Fabric client and NeoForge client pending.
- **Decisions and open questions** The existing Edolas vehicle family stays the basis for both worlds. New labels use the terms in Evan's brief. The guild Airship implementation is reserved for the later collaboration with Brad. The bench follows the Refinery interaction by using a held blueprint and inventory parts. Earth Land engine assembly uses amethyst and Edolas keeps using Refined Cores. The driving and upgrade controls use the existing movement, cast and dodge keys. The vehicle checks use the existing client bench. No move VFX row applies.
- **How to run** `./gradlew build :neoforge:runGameTestServer`, `./gradlew :fabric:runBenchClient` and `./gradlew :neoforge:runBenchClient`.
