# Step 4.12 Spell pool wave B

See [Phase 4 sections 5 and 5b](docs/magic/phase-4-plan.md#5-spell-pools-every-school-to-30-moves-evan-dec-15).

- **Last agent** Codex, 2026-12-20 UTC.
- **Done** Started the Step 4.12 branch at `fb5c146` from main `59c816e`, which includes Wave A and Step 4.9. This checkpoint adds [NAMES-4.12.md](NAMES-4.12.md) with 304 proposed moves across 38 schools.
- **Done** Pulled approval commit `216f4d9` and merged main `adf669e`.
- **Done** Implemented the approved Wave B data (22 canon, 282 original), first-clear and chest scroll sources, rank reservations, donor looks, scroll GameTest and both-loader contact sheet job. The scroll form of Heavenly Body: Sema has a separate ID from Astral Body’s existing move. Refined donors and tuned recovery using the existing PowerScore generator helper. Added tests for fixed quest and vanilla chest rewards.
- **In progress** Verifying balance, reach, exact counts, scrolls and the client bench.
- **Next** Run the generator twice, run the build and GameTests, capture and inspect the bench from both loaders, then open a draft PR for Claude.
- **Tests** Generated 304 moves with unique titles and IDs. CI run 50661379083 caught a stale roster count and an inherited roar flag, both corrected in this checkpoint. Updated build, JUnit, GameTests and client verification are pending.
- **Decisions and open questions** The canon names use the repository’s checked Fairy Tail reference entries. The live wiki returned HTTP 402. Rank C is full after Wave A. Wave B fills available B slots, uses A and S for the rest, and adds a Prestige move per school. Fire and Satan Soul retain the extra and missing legacy move respectively.
- **How to run** After implementation, run `python3 tools/data/pools412.py`, `./gradlew build :neoforge:runGameTestServer`, and the Wave B client benches.
