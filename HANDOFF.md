# Phase 3 step 3.8 — Dual-element modes

[Plan](docs/magic/phase-3-plan.md#38-dual-element-modes)

- Last agent: Codex, 2026-12-13.
- Done: branch base 732c8a9, handoff ebab832. 13e87fe added mode definitions, equip gates, unlock persistence and operator command, shared combat hooks, B dive, and landed-spell attribution to player and teacher duel casts.
- In progress: Step38 rules and in-world coverage are in this checkpoint. No new visuals yet.
- Next: test combat and persistence, refresh main for the polish before adding Step38Shapes and bench scenes.
- Tests: CI pending for the logic and gameplay checkpoint. Run ./gradlew build, :neoforge:runGameTestServer, and both runBenchClient jobs through CI.
- Decisions: 3.7 polish is still on its own branch. Preserve the shared engine and let its release-behavior change land there. Dual modes use the expressly requested level 41 threshold. Main still labels level 41 as D and the step 3.7 Drives use the global B threshold of 60. The dual-mode cards show level 41.
- Names for Evan: none. All three mode names are cleared.
