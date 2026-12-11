# Phase 3 step 3.4 — Dragon Slayers wave 2
[Plan](docs/magic/phase-3-plan.md#34-dragon-slayers-wave-2-white-shadow-poison) · [Canon research](docs/magic/research/phase3-canon.md#r1-lost-magic-move-lists)

**Last agent:** Codex, 2026-12-11.

**Done:** Branch setup and plan at `965d9de`, from main `30028af`. Checkpoint `6537998` enables all three Lost-only kits and adds their twelve moves, original FX built from wave 1 and other shared presets, language keys, rules tests, and twelve GameTests. White Claw's mark gives its caster +15% damage for 80 ticks. Poison uses vanilla Poison I. Shadow Step reuses the safe forward blink with ally swapping disabled. Existing teacher paths and lacrima sources serve the three kits. The current checkpoint fixes stale palette references caught by local compilation.

**In progress:** Draft [PR #99](https://github.com/EvanSanniT/FairyCraft/pull/99) is open. The branch includes the existing main sync at `0316935`. Review the normal and reduced-effect captures after the CI bench rerun.

**Next:** Finish both screenshot benches, inspect the twelve looks and record any video and frame-time gaps. Keep the PR drafted and remove this handoff only before marking ready.

**Names for Evan:** Evan explicitly approved the original labels Shadow Step and Poison Mist on 2026-12-11. Poison Dragon's Scale Fangs is the verified name (anime episode 61 and 100 Years Quest chapter 175). Poison Dragon remains the existing generic teacher title.

**Decisions:** White Roar uses a piercing lane and a narrow mouth beam. Shadow and Poison reuse the cone Roar clash path and breath geometry. Poison Roar applies three seconds of Poison on contact. Movement forms are outside this branch.

**Tests:** [CI run 48864537921](https://github.com/EvanSanniT/FairyCraft/actions/runs/48864537921) passed the Gradle build, all 225 JUnit tests and all 207 GameTests (including 12/12 new moves). Both client benches stopped at the render step near the existing 25-minute limit. The next checkpoint extends the timeout and uploads concise diagnostics and contact sheets. Local Gradle could not bind its daemon socket, so GitHub remains the verification source.

**How to run:** `./gradlew build`, `./gradlew :neoforge:runGameTestServer`, and GitHub Actions CI for the Fabric and NeoForge client benches.
