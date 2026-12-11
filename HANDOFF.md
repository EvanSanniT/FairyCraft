# Phase 3 step 3.4 — Dragon Slayers wave 2
[Plan](docs/magic/phase-3-plan.md#34-dragon-slayers-wave-2-white-shadow-poison) · [Canon research](docs/magic/research/phase3-canon.md#r1-lost-magic-move-lists)

**Last agent:** Codex, 2026-12-11.

**Done:** Branch setup and plan at `965d9de`, from main `30028af`. Checkpoint `6537998` enables all three Lost-only kits and adds their twelve moves, original FX built from wave 1 and other shared presets, language keys, rules tests, and twelve GameTests. White Claw's mark gives its caster +15% damage for 80 ticks. Poison uses vanilla Poison I. Shadow Step reuses the safe forward blink with ally swapping disabled. Existing teacher paths and lacrima sources serve the three kits. The current checkpoint fixes stale palette references caught by local compilation.

**In progress:** Local Java 21 compilation and 225 JUnit tests pass. Checkpoint `431c97b` preserved the inner mouth ring for fallback elements and added a dedicated reduced-effects catalog for the twelve moves. This visual checkpoint gives White Claw a light orb and Poison Twin Fang paired low-poly blades, using the original shared toolkit. CI publishes compact three-view day/night captures and reduced-effects shots.

**Next:** Fix any CI failures and review all twelve looks on both loaders. Check reduced motion and capture or disclose remaining footage and frame-time checks. Open a draft PR. Remove this handoff only before marking ready.

**Names for Evan:** Evan explicitly approved the original labels Shadow Step and Poison Mist on 2026-12-11. Poison Dragon's Scale Fangs is the verified name (anime episode 61 and 100 Years Quest chapter 175). Poison Dragon remains the existing generic teacher title.

**Decisions:** White Roar uses a piercing lane and a narrow mouth beam. Shadow and Poison reuse the cone Roar clash path and breath geometry. Poison Roar applies three seconds of Poison on contact. Movement forms are outside this branch.

**Tests:** Local Java 21 compile and 225 JUnit tests passed, including the packaged power bands, StarterBalanceSheetTest, KitRules and save persistence. GitHub Gradle build passed at `536510b`. In that run, 11/12 Wave 2 GameTests passed and Twin Fang reported an unexpected distant target or caster hit. The current test-only fix isolates each arena vertically so nearby 24-block lane attacks cannot trespass. Both client benches and the isolated tests are pending on the current SHA.

**How to run:** `./gradlew build`, `./gradlew :neoforge:runGameTestServer`, and GitHub Actions CI for the Fabric and NeoForge client benches.
