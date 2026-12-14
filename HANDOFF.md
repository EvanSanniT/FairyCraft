# Phase 3 step 3.8b — Weapon Arts engine

[Plan](docs/magic/phase-3-plan.md#38b-weapon-arts-engine-evan-dec-10)

- Last agent: Codex, 2026-12-14.
- Done: opened the branch from main at 5cedd19 (f968951). This checkpoint adds the weapon/config/save data, shared server combat and input, default Arts, and basic attack scoring.
- In progress: first compile and gameplay tests. No bespoke art added yet.
- Next: cover balance, save migration and in-world combat with rules and GameTests, fix compile/test findings, then add Step38bShapes and the client bench.
- Tests: pending. CI runs ./gradlew build, :neoforge:runGameTestServer, and runBenchClient on both loaders.
- Decision: the four existing weapons receive weapon blocks. Cards and keys stay spell-only. Slow melee combos shorten their between-hit interval and recover the difference on the last swing so the 20-tick combo and listed average rates can coexist.
- Names for Evan: none. Using the six approved Weapon Arts names.
