# Phase 3 step 3.7 — Power-up engine

[Plan](docs/magic/phase-3-plan.md#37-power-up-engine)

- Last agent: Codex, 2026-12-13.
- Done: Based on main at 5ebbbe8. Engine, six definitions, H, Forms cards, HUD, paired form attachments, meshes, sounds, gameplay and persistence coverage, a test datapack for coexistence with V/B, and docs for the sustained rule.
- In progress: Final Fabric and NeoForge benches after tightening the black silhouettes and correcting Dragon Force's elemental palette. The five-player scenes report render timing and UI captures cover the Forms page and HUD.
- Next: Verify both benches, inspect the images, and remove this file before the PR is marked ready.
- Decisions: H power-ups are sustained by Mana per Evan's Dec 13 update. God's Wrath is approved. Dual-element modes are outside step 3.7.
- Tests: On 6d0270a, build passed for both loaders, 242 JUnit tests passed, all 262 NeoForge GameTests passed, and both benches passed. Visual review found the tint issues addressed in this checkpoint. See draft PR #106.
