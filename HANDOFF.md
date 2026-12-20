# Step 4.12 Spell pool wave B

See [Phase 4 sections 5 and 5b](docs/magic/phase-4-plan.md#5-spell-pools-every-school-to-30-moves-evan-dec-15).

- **Last agent** Codex, 2026-12-20 UTC.
- **Done** Started the Step 4.12 branch at `fb5c146` from main `59c816e`, which includes Wave A and Step 4.9. This checkpoint adds [NAMES-4.12.md](NAMES-4.12.md) with 304 proposed moves across 38 schools.
- **Done** Pulled approval commit `216f4d9` and merged main `adf669e`.
- **Done** Implemented the approved Wave B data (22 canon, 282 original), first-clear and chest scroll sources, rank reservations, donor looks, scroll GameTest and both-loader contact sheet job. The scroll form of Heavenly Body: Sema has a separate ID from Astral Body’s existing move. Refined donors and tuned recovery using the existing PowerScore generator helper. Added tests for fixed quest and vanilla chest rewards and verified Holder moves use registered school foci.
- **In progress** Verifying balance, reach, exact counts, scrolls and the client bench.
- **Next** Run the generator twice, run the build and GameTests, capture and inspect the bench from both loaders, then open a draft PR for Claude.
- **Tests** Generated 304 moves with unique titles and IDs. CI run 50661379083 caught a stale roster count and an inherited roar flag, both corrected in this checkpoint. The local JUnit suite now passes with 502 tests. The catalog encoded at 143,062 bytes against the 512 KiB limit. Loader packaging, server GameTests and client verification are in progress.
- **Decisions and open questions** The canon names use the repository’s checked Fairy Tail reference entries. The live wiki returned HTTP 402. Rank C is full after Wave A. Wave B fills available B slots, uses A and S for the rest, and adds a Prestige move per school. Fire has 21 school moves and Satan Soul has 19 because they started one above and below the baseline. The other 36 schools have 20 each. The fixed sources split 101 story, 102 other quest, and 101 chest moves. Blink uses the existing mark/return behavior with a 24-block range and a five-second combat lock.
- **How to run** After implementation, run `python3 tools/data/pools412.py`, `./gradlew build :neoforge:runGameTestServer`, and `FC_BENCH_POOLS412_REVIEW=1 ./gradlew :<loader>:runBenchClient` on each loader. CI assembles three sheets per loader under `pools412-sheets` and prints them in the bench log for environments with limited artifact access. Remove this file and the approval list before marking the PR ready.
