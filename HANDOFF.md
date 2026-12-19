# Step 4.10 Engineering Bench and vehicles

See [Phase 4, section 8](docs/magic/phase-4-plan.md#8-build-your-own-engines-and-vehicles).

- **Last agent** Codex, 2026-12-19.
- **Done** Branch and name list in `6fe9a4a`. Shared assembly, the four Earth Land frames, crafted recipes, reward hooks, Mana drive and upgrades in `1952ea0`. Gameplay tests, recipe book unlocks and the vehicle bench gallery in `eb09ef8`. This checkpoint fixes the scope of the client driver key handler.
- **In progress** Running the build, GameTests and in-game bench gallery. Use the bench-only flag for quick captures.
- **Next** Inspect the four captures from each loader, address any regressions reported by the tests, then open a draft PR for Claude.
- **Tests** The first local compile caught the key-handler error fixed in this checkpoint. Build, JUnit, NeoForge GameTests and both client benches are pending on the fix.
- **Decisions and open questions** The existing Edolas vehicle family stays the basis for both worlds. New labels use the terms in Evan's brief. The guild Airship implementation is reserved for the later collaboration with Brad. The bench follows the Refinery interaction by using a held blueprint and inventory parts. Earth Land engine assembly uses amethyst and Edolas keeps using Refined Cores. The driving and upgrade controls use the existing movement, cast and dodge keys. The vehicle checks use the existing client bench. No move VFX row applies.
- **How to run** `./gradlew build :neoforge:runGameTestServer`, `./gradlew :fabric:runBenchClient` and `./gradlew :neoforge:runBenchClient`.
