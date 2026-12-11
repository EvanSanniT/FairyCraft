# Phase 3 step 3.4 — Dragon Slayers wave 2
[Plan](docs/magic/phase-3-plan.md#34-dragon-slayers-wave-2-white-shadow-poison) · [Canon research](docs/magic/research/phase3-canon.md#r1-lost-magic-move-lists)

**Last agent:** Codex, 2026-12-11.

**Done:** Branch and plan at `965d9de`. The twelve Lost-only moves and their tests were added at `6537998`, the final elemental looks at `536510b`, and the GameTest arenas were isolated at `48639f7`. The current gameplay and rendering tree was verified at `0f8d1aa`. Existing teacher and lacrima routes serve the three enabled kits.

**In progress:** [PR #99](https://github.com/EvanSanniT/FairyCraft/pull/99) is drafted for Evan. Reviewed day and night impact sheets and the reduced-effects sheet on both loaders. Poison Mist is faint from a wide nighttime view, and Scale Fangs' projectile travels out of the close camera by impact. Full-size individual captures are in the [Fabric](https://github.com/EvanSanniT/FairyCraft/actions/runs/48869925743/artifacts/16569676182) and [NeoForge](https://github.com/EvanSanniT/FairyCraft/actions/runs/48869925743/artifacts/16567519359) artifacts.

**Next:** Live cast and cooldown-HUD videos, per-move frame-time measurement, and Evan's review. Remove this handoff before marking the PR ready.

**Names for Evan:** Evan explicitly approved the original labels Shadow Step and Poison Mist on 2026-12-11. Poison Dragon's Scale Fangs is the verified name (anime episode 61 and 100 Years Quest chapter 175). Poison Dragon remains the existing generic teacher title.

**Decisions:** White Roar uses a piercing lane and a narrow mouth beam. Shadow and Poison reuse the cone Roar clash path and breath geometry. Poison Roar applies three seconds of Poison on contact. Movement forms are outside this branch.

**Tests:** [CI run 48869925743](https://github.com/EvanSanniT/FairyCraft/actions/runs/48869925743) passed the build, all 225 JUnit tests, all 207 GameTests (including 12/12 Wave 2 moves), and both client benches. GameTests passed on retry after the existing Bellwake solo warden test flaked. Both loaders captured 480 Wave 2 frames each and passed the four-caster particle check (385 live total, 119 per caster, and 60 per cast versus caps of 600, 150, and 90). The 2 ms in-game frame-cost target and live clips remain unverified. Local Gradle could not bind its daemon socket.

**How to run:** `./gradlew build`, `./gradlew :neoforge:runGameTestServer`, and GitHub Actions CI for the Fabric and NeoForge client benches.
