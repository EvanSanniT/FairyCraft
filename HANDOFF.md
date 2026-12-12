# Phase 3 step 3.6 — Other Lost Magic

[Plan](docs/magic/phase-3-plan.md#36-other-lost-magic)

- Last agent: Codex, 2026-12-12.
- Done: based on main at fe6a1f7. Part A boss bar a6feecf. Gameplay and data fa74e5a, initial tests 3430367, effects and benches a7cff25. Draft PR #104.
- In progress: clarified Crash guard ownership and Mirror fallback handling, and expanded tests for the red bar, delayed impact, and radius-limited shatter. CI rerun pending.
- Next: author and enable four kits, implement shape breaking, Memory Copy, Restore, Second Origin, and pillar ring, verify tome offers and mirror compatibility, then add VFX, sound and bench coverage.
- Tests: build, JUnit and NeoForge GameTests passed on a7cff25. Both loader benches started, then a new checkpoint was pushed. Run `./gradlew build :neoforge:runGameTestServer` and each loader's `runBenchClient`.
- Names for Evan: Crash Wave, Crash Fist, Shatter Line, Memory Copy, Embodied Beast, Iron Maiden.
