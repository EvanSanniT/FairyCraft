# Phase 3 step 3.14 — 20-mage load test

[Plan](docs/magic/phase-3-plan.md#314-load-test) · [Performance limits](docs/magic/look-update.md#performance-budget-hard-limits)

**Last agent:** Codex, 2026-12-15.

**Done:** Started from main, checkpoint `6874bfbd`. Added the isolated NeoForge workload and server metrics instrumentation in this checkpoint.

**In progress:** Client crowd-20 scene and CI wiring. Server test has not run.

**Next:** Capture the client bench, validate the load job and full CI, then add the result tables to the draft PR. All data and existing GameTests remain untouched.

**Decisions:** 16 normal schools and four Lost Magics exercise different kits. NeoForge fake players use damageable cow dummies. Count attempted fan-out before fake connections discard packets. Loaders' regular GameTest namespace stays separate.

**Shared files:** Casting.java (opt-in hooks for bot advancement, timings and effects), neoforge/build.gradle (isolated launcher). Other hooks use the existing ModNetwork test sink.

**Tests:** Pending. Run `./gradlew :neoforge:runLoadTestServer --no-daemon` for the server test. Normal checks use `./gradlew build` and `./gradlew :neoforge:runGameTestServer`.
