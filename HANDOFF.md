# Phase 3 step 3.8b — Weapon Arts engine

[Plan](docs/magic/phase-3-plan.md#38b-weapon-arts-engine-evan-dec-10) · [Draft PR #112](https://github.com/EvanSanniT/FairyCraft/pull/112)

- Last agent: Codex, 2026-12-14.
- Engine: six weapon kinds, rarity perks, default Arts, ammo, weapon XP (schema 11), and Step30 weapon scoring. The four existing weapons have data blocks. Cards and keys keep their existing spells. The branch includes the Step 3.8 merge at 766f554.
- Tests: 23f7997 passed the build and NeoForge GameTests in run 49198509238. That commit loads fixture items only for the weapon GameTest batch and restores the prior kit afterward. The latest tests use the fixture to check all 30 kind/rarity combinations against the plan values.
- Visuals: Step38bShapes adds procedural cel-shaded weapons, trails, muzzle seals and pixel slash-mark bursts. Both loaders now have day/night weapon bench jobs with full and reduced-motion variants and an observer camera at 10 blocks.
- Next: verify the visual checkpoint in GitHub Actions on both loaders, inspect galleries and cost logs, update the PR description and remove this file before marking the PR ready. Keep the PR in draft for Evan.
- Decisions: axe and hammer recover after the last combo hit so the 20-tick combo window can coexist with the listed sustained rates. A Legendary gun gets its signature move's element as a round.
- Names for Evan: none.
