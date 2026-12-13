# Phase 3 step 3.7 — Power-up engine

[Plan](docs/magic/phase-3-plan.md#37-power-up-engine)

- Last agent: Codex, 2026-12-13.
- Done: 5ebbbe8 base. Engine and six data definitions landed in 35f5e8c. Added H, Forms cards, HUD, paired form attachments, meshes, sounds and bench jobs in this checkpoint.
- In progress: engine, client and visuals implemented. Added gameplay and persistence coverage, including a test datapack for coexistence with V/B. Updated docs for Evan's sustained rule.
- Next: build definitions and server runtime, wire H and Forms/HUD, add phase-specific meshes and sound layers, test and review both benches.
- Decisions: H power-ups are sustained by Mana per Evan's Dec 13 update. God's Wrath is approved. Dual-element modes are outside step 3.7.
- Tests: first UI checkpoint built successfully. Existing mirror offer test raced two other tests registering the same source; moved the offer test to its own batch. Current build, JUnit, GameTests and loader benches pending. Run `./gradlew build :neoforge:runGameTestServer` and each loader's `runBenchClient`.
