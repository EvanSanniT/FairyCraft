# Phase 3 step 3.7 — Power-up engine

[Plan](docs/magic/phase-3-plan.md#37-power-up-engine)

- Last agent: Codex, 2026-12-13.
- Done: 5ebbbe8 base. Engine and six data definitions landed in 35f5e8c. Added H, Forms cards, HUD, paired form attachments, meshes, sounds and bench jobs in this checkpoint.
- In progress: engine compiled. First JUnit run found a hardcoded pre-bump schema check; updated it. Gameplay GameTests and live visual review are next.
- Next: build definitions and server runtime, wire H and Forms/HUD, add phase-specific meshes and sound layers, test and review both benches.
- Decisions: H power-ups are sustained by Mana per Evan's Dec 13 update. God's Wrath is approved. Dual-element modes are outside step 3.7.
- Tests: pending. Run `./gradlew build :neoforge:runGameTestServer` and both loaders' `runBenchClient`.
