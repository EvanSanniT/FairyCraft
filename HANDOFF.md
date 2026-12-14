# Phase 3 step 3.8b — Weapon Arts engine

[Plan](docs/magic/phase-3-plan.md#38b-weapon-arts-engine-evan-dec-10)

- Last agent: Codex, 2026-12-14.
- Done: opened the branch from main at 5cedd19 (f968951). ae4c6ff adds the weapon/config/save data, shared server combat and input, default Arts, and basic attack scoring.
- In progress: ac3e9f9 adds the first test suite covering the six kinds and Arts, ammo, marks, Requip Strike, terrain, balance and saves. No bespoke art added yet.
- Next: cover balance, save migration and in-world combat with rules and GameTests, fix compile/test findings, then add Step38bShapes and the client bench.
- Tests: ae4c6ff compiled. Catalog tests failed while the shared Arts lacked their engine preset registrations and KitRules handling. Both are in this checkpoint. ac3e9f9 found a checked-exception declaration missing in the new Step30 test. 508863a fixed it and added wall and clash cases. The next build found four assertions assuming only the original moves or comparing all decoded school fields. This checkpoint checks the closed legacy roster, the separate six Arts, and the actual Arsenal entries in kit sync. 340b725 passed build and JUnit. NeoForge loaded the test move but NeoForge’s bundled mod pack took priority over the test school files, so the fixture items were absent. GameTestServer ignored the initial pack priority. The weapon batch now installs a KitRules-validated catalog from isolated resources and restores the server catalog afterward. This also keeps the fixture signature out of other batches. CI runs ./gradlew build, :neoforge:runGameTestServer, and runBenchClient on both loaders.
- Decision: the four existing weapons receive weapon blocks. Cards and keys stay spell-only. Slow melee combos shorten their between-hit interval and recover the difference on the last swing so the 20-tick combo and listed average rates can coexist.
- Names for Evan: none. Using the six approved Weapon Arts names.

- Integration: PR #108 landed at 766f554 directly after the step opened. The work branch now includes it. Both weapon and dual-mode hooks remain in Casting, and schema 11 preserves existing Lost data.
