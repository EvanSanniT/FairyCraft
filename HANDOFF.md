# Phase 3 step 3.8 — Dual-element modes

[Plan](docs/magic/phase-3-plan.md#38-dual-element-modes)

- Last agent: Codex, 2026-12-13.
- Done: branch base 732c8a9, handoff ebab832. 13e87fe added mode definitions, equip gates, unlock persistence and operator command, shared combat hooks, B dive, and landed-spell attribution to player and teacher duel casts.
- In progress: 4f59fe1 added Step38 rules and GameTests. Current checkpoint adds a separate Step38Shapes implementation, sounds, action effects and a close gallery for the new modes.
- Next: verify the PvP fixtures, check build and both benches, and review the day, night and reduced-motion captures. Check the polish status again before removing this handoff.
- Tests: 4f59fe1 built, and the Mirror fixtures, chain, pierce and dive passed. Four PvP fixtures failed without enabling PvP and waiting for join invulnerability. Updated those fixtures. Bench and final CI pending. Run ./gradlew build, :neoforge:runGameTestServer, and both runBenchClient jobs through CI.
- Decisions: 3.7 polish is still draft #107 after refreshing main. Used the polished Step37Shapes on its branch as the visual reference and did not edit it. Preserve the shared engine and let its release-behavior change land there. Dual modes use the expressly requested level 41 threshold. Main still labels level 41 as D and the step 3.7 Drives use the global B threshold of 60. The dual-mode cards show level 41.
- Names for Evan: none. All three mode names are cleared.
