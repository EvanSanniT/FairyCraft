# Phase 3 step 3.8 — Dual-element modes

[Plan](docs/magic/phase-3-plan.md#38-dual-element-modes)

- Last agent: Codex, 2026-12-13.
- Done: branch base 732c8a9, handoff ebab832. 13e87fe added mode definitions, equip gates, unlock persistence and operator command, shared combat hooks, B dive, and landed-spell attribution to player and teacher duel casts.
- In progress: 4f59fe1 added Step38 rules and GameTests. dbbc1bb adds Step38Shapes, sounds, action effects and a close gallery. 8bf8d58 expands negative and teacher tests and aligns shared H release with Evan’s clean-release rule while polish remains in draft.
- Next: verify the PvP fixtures, check build and both benches, and review the day, night and reduced-motion captures. Check the polish status again before removing this handoff.
- Tests: 4f59fe1 built, and the Mirror fixtures, chain, pierce and dive passed. Four PvP fixtures failed without enabling PvP and waiting for join invulnerability. 8bf8d58 built and passed the new teacher test, but three delayed PvP fixtures exceeded the 100-tick default and White Shadow needed separately timed hits. 51b9a52 passed 245 JUnit tests and all GameTests except the repeat cast in White Shadow’s PvP fixture. This checkpoint uses two different Shadow spells and verifies a third contact on the iron lane. 51b9a52 passed all required GameTests in push run 49140653923 and both benches on that run. Adjusted close-gallery smoke, eyes and body lightning after reviewing NeoForge day and night shots. Final build, GameTests and both benches pending. Run ./gradlew build, :neoforge:runGameTestServer, and both runBenchClient jobs through CI.
- Decisions: 3.7 polish is still draft #107 after refreshing main. Used the polished Step37Shapes on its branch as the visual reference and did not edit it. The existing shared toggle now uses the exact clean-release change from #107. The separate feast and finisher work stays in #107. Dual modes use the expressly requested level 41 threshold. Main still labels level 41 as D and the step 3.7 Drives use the global B threshold of 60. The dual-mode cards show level 41.
- Names for Evan: none. All three mode names are cleared.

- Integration update: 3f4785e passed 245 JUnit tests and all 272 NeoForge GameTests. Evan merged 3.7 polish at 9bc951a while the final benches were running. This checkpoint pulls main into the work branch and integrates its feast, finisher and gallery with the dual modes. Feast uses the same learned-mode gate, and learning preserves its independent timer. Run all four CI jobs on the final integrated branch.
