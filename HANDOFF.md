# Phase 3 step 3.7 — Power-up engine

[Plan](docs/magic/phase-3-plan.md#37-power-up-engine)

- Last agent: Codex, 2026-12-13.
- Done: branch based on 5ebbbe8. Read AGENTS, CLAUDE, Phase 3 plan and canon R2.
- In progress: authored the six definitions and wired shared kit loading, schema 10, held Mana drain, activation validation, combat modifiers, cooldown, and lifecycle cleanup. Next is the client and tests.
- Next: build definitions and server runtime, wire H and Forms/HUD, add phase-specific meshes and sound layers, test and review both benches.
- Decisions: H power-ups are sustained by Mana per Evan's Dec 13 update. God's Wrath is approved. Dual-element modes are outside step 3.7.
- Tests: pending. Run `./gradlew build :neoforge:runGameTestServer` and both loaders' `runBenchClient`.
