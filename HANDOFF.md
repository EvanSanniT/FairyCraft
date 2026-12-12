# Phase 3 step 3.6 — Other Lost Magic

[Plan](docs/magic/phase-3-plan.md#36-other-lost-magic)

- Last agent: Codex, 2026-12-12.
- Done: based on main at fe6a1f7. Part A private duel boss bar and phase GameTest checkpoint a6feecf.
- In progress: authored and enabled the 16 moves. Added guard shattering, spell memory, health history, Mana aura, slow, pillars and timed summon support. The new effects and tests are next.
- Next: author and enable four kits, implement shape breaking, Memory Copy, Restore, Second Origin, and pillar ring, verify tome offers and mirror compatibility, then add VFX, sound and bench coverage.
- Tests: Part A build and GameTests passed on a6feecf. Part B first build found a duplicate local variable in Casting.commit; fixed here. Added Step36RulesTest and move/source GameTests, pending CI. Run `./gradlew build :neoforge:runGameTestServer` and both loaders' `runBenchClient`.
- Names for Evan: Crash Wave, Crash Fist, Shatter Line, Memory Copy, Embodied Beast, Iron Maiden.
