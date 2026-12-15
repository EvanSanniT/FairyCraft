# Phase 3 step 3.14 — 20-mage load test

[Plan](docs/magic/phase-3-plan.md#314-load-test) · [Performance limits](docs/magic/look-update.md#performance-budget-hard-limits)

**Last agent:** Codex, 2026-12-15.

**Done:** Branched from main and pushed the initial plan (`6874bfbd`). Added the server workload and metrics (`36af13c5`), then a 200-client-tick crowd scene and isolated CI job (`3a422ad8`). This checkpoint gives the FakePlayerFactory connection a test-only in-memory channel and measures full server ticks including post-tick spell work.

**In progress:** Compile and run both workloads. Measure the 1,200 server ticks and validate the live client caps on both loaders.

**Next:** Fix runtime and compile failures if needed. Open the draft PR and publish the measured table and screenshot. Keep this handoff while the PR is a draft.

**Decisions:** 16 normal schools and four Lost Magics provide a deterministic sample. Damageable cow dummies take the hits because FakePlayerFactory's bots cannot hurt each other. Packet counts reflect logical effect messages and attempted deliveries before fake connections drop them. Frame figures measure whole client frame intervals, excluding screenshot capture. No content or balance changes.

**Shared files:** Casting.java (opt-in hooks), neoforge/build.gradle (isolated launcher), LedgerEffects.java (bench-only render samples), LookScenes.java and AutoBench.java (crowd-20), .github/workflows/ci.yml (standalone server test and bench verification). The ModNetwork test sink is reused.

**Tests:** Build and JUnit passed on PR run 49648562582. The isolated test registered correctly but failed during setup because NeoForge's fake connection lacked a Netty channel. This checkpoint supplies an embedded channel. Local Java 21 compilation passed before this checkpoint. Local Gradle is blocked by the sandbox's socket restrictions. New CI results pending. Run `./gradlew :neoforge:runLoadTestServer --no-daemon`. Normal verification is `./gradlew build`, `./gradlew :neoforge:runGameTestServer`, and `./gradlew :fabric:runBenchClient :neoforge:runBenchClient` (each bench separately under Xvfb on CI).
