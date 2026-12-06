# Issue 27 · L1 look-dev bench
Last agent: Codex, 2026-12-06. [Goal and gates](docs/magic/look-update.md#the-steps).

**Done** — Read issue 27 and the project guides. Base is the current main.
**In progress** — L1 baseline gallery for the 13 existing moves.
**Next** — Build replay controls and capture, verify 130 images on both loaders, then stack the L2 through L6 branches in order.
**Tests** — No L1 checks run yet. Step 1.1 passed the clean build, 2 JUnit tests, 23 GameTests and both clients.
**Decisions** — Isolate the operator's bench from ordinary worlds and combat. Keep screenshots out of the mod JAR.
**How to run** — Java 21, `./gradlew build :neoforge:runGameTestServer`, then `:fabric:runClient` and `:neoforge:runClient`.

L1 implementation checkpoint: gallery datapack, client command and shared legacy mesh preview are wired. Use the gallery pack in a disposable world's datapacks, enter with /function fc_bench:enter, then /fc vfx all. Compilation and in-game capture pending.

8fe24ec contains the first runnable bench. Added a timeline regression test and gallery operator instructions. First two-module build reached the GameTests; Fabric and NeoForge screenshots remain the next gate. No later step is started.

L1 validation, 2026-12-06: the build and all three JUnit tests passed at 4ee24db. The 23 NeoForge GameTests passed on the gallery implementation at 8fe24ec. Fabric ran /fc vfx all and captured 130 PNGs. All 13 sets passed filename, dimensions, lit-vs-night sky and release-vs-expiry checks. The side-view shield was visually inspected. NeoForge gallery smoke is running.

L1 gate PASS on Fabric and NeoForge: each client saved all 13 moves × 5 beats × 2 lighting presets. Data is under docs/magic/media/L1 locally and the review archive is FairyCraft-L1-baselines.zip. L2 may now branch from this checkpoint. Issue 27 stays open through L6.
