# Phase 3 step 3.14 — 20-mage load test

[Plan](docs/magic/phase-3-plan.md#314-load-test) · [Limits](docs/magic/look-update.md#performance-budget-hard-limits)

**Last agent:** Codex, 2026-12-15.

**Done:** Created the work branch from main and read the step specifications.

**In progress:** Locate GameTest registration, cast entry points, effect broadcasts and bench counters.

**Next:** Add the opt-in server workload and timer, build the crowd bench scene, run CI, and publish the measured numbers in the draft PR.

**Tests:** Pending. Normal checks use `./gradlew build` and `./gradlew :neoforge:runGameTestServer`. The isolated workload command will be documented with implementation.

**Decisions:** Measure current gameplay and keep spell data and balance unchanged. Shared files touched: none yet.
