# Phase 3 step 3.4 — Dragon Slayers wave 2
[Plan](docs/magic/phase-3-plan.md#34-dragon-slayers-wave-2-white-shadow-poison) · [Canon research](docs/magic/research/phase3-canon.md#r1-lost-magic-move-lists)

**Last agent:** Codex, 2026-12-11.

**Done:** Read project instructions, Phase 3 design and canon table. Branched from latest main at `30028af`.

**In progress:** Map the twelve moves to the existing Wave 1 kits, school/source registrations and shared status and VFX paths.

**Next:** Implement and balance the three Lost kits, add owner-scoped White Claw Stigma, add vanilla Poison and reuse the Shadow blink. Add checks and one GameTest per move. Verify Fabric and NeoForge screenshots using the existing original assets, sound stacks and tinted presets. Open a draft PR. Leave movement-form code and tests alone.

**Names for Evan:** Shadow Step (original label for Rogue's unnamed shadow dive), Poison Mist (original). Keep placeholders while awaiting approval. Poison Dragon's Scale Fangs is the verified name for the scale attack (Fairy Tail anime episode 61, 100 Years Quest chapter 175). Poison Dragon remains the generic teacher title.

**Tests:** Build, JUnit, GameTests, and Fabric/NeoForge screenshots pending as of 2026-12-11.

**How to run:** `./gradlew build`, `./gradlew :neoforge:runGameTestServer`, and GitHub Actions CI for the Fabric and NeoForge client benches.
