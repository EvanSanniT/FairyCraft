# Step 4.10 Engineering Bench and vehicles

See [Phase 4, section 8](docs/magic/phase-4-plan.md#8-build-your-own-engines-and-vehicles) and [draft PR #152](https://github.com/EvanSanniT/FairyCraft/pull/152).

- **Last agent** Codex, 2026-12-19.
- **Done** Branch and name list in `6fe9a4a`. Shared assembly, four Earth Land vehicles, recipes, blueprint rewards, Mana drive and upgrades in `1952ea0`. Gameplay tests, recipe book unlocks and bench gallery in `eb09ef8`. Client key routing in `b067608`. Centred vehicle shots in `b25e021`.
- **In progress** The normal full client benchmarks run in GitHub Actions. Both local focused client runs completed and the four screenshots per loader were inspected.
- **Next** Claude reviews the draft. Evan decides on merge after the review. Remove this file before merging.
- **Tests** At `b25e021`, the build, 460 JUnit tests, the 501-test NeoForge GameTest suite and the isolated server load test passed in [branch CI](https://github.com/EvanSanniT/FairyCraft/actions/runs/50515479855). The focused Fabric and NeoForge benchmarks passed locally at that revision. The earlier local GameTest suite passed all four engineering tests. It failed the existing Tartaros keeper reset and Spirit World bridge tests, which passed in GitHub Actions. The bench saves its screenshots under `screenshots/fairycraft-bench/auto/engineering/`. The inspected captures are saved locally under `docs/magic/media/step-4.10/`.
- **Decisions and open questions** The bench uses a held blueprint and inventory parts. Earth Land engine assembly uses amethyst. Edolas keeps using Refined Cores and Shard fuel. The Eisenwald story can call `EngineeringBench.grantReward(player, "arcaneguilds:magic_mobile")` when the quest lands. The guild Airship is reserved for the collaboration with Brad. There are no original equipment names awaiting approval.
- **How to run** `./gradlew build :neoforge:runGameTestServer`. Use `FAIRYCRAFT_BENCH_VEHICLES=1 ./gradlew :fabric:runBenchClient :neoforge:runBenchClient` to capture only the vehicle gallery.
