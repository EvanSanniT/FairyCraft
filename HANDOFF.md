# Step 4.12 Spell pool wave B

See [Phase 4 sections 5 and 5b](docs/magic/phase-4-plan.md#5-spell-pools-every-school-to-30-moves-evan-dec-15).

- **Last agent** Codex, 2026-12-20 UTC.
- **Done** Started the Step 4.12 branch at `fb5c146` from main `59c816e`, which includes Wave A and Step 4.9. This checkpoint adds [NAMES-4.12.md](NAMES-4.12.md) with 304 proposed moves across 38 schools.
- **Done** Pulled approval commit `216f4d9` and merged main `adf669e`.
- **In progress** Names APPROVED by Evan (Dec 20, 18:06 UTC, reviewed by Claude) with one swap: Heavenly Body: Collapsing Star -> canon Heavenly Body: Sema (22 canon, 282 original). Implementing generated moves, fixed first-clear quest and chest sources, rung gating, donor visuals and the review bench.
- **Next** After approval, check for new catalog collisions on main. Add the idempotent generator and donor looks, assign fixed sources and ladder rungs, update exact test counts, verify the catalog size, and add the scroll GameTest. Run the client bench for one move per school on both loaders and open the draft PR for Claude.
- **Tests** Validated eight proposals per school and unique normalized titles and title-derived IDs against all 1,495 move records and the English display names. Gameplay, build, and client verification are pending implementation.
- **Decisions and open questions** The canon names use the repository’s checked Fairy Tail reference entries. The live wiki returned HTTP 402. The C/B/A/S/Prestige split is proposed and needs to be checked against the existing ladder.
- **How to run** After implementation, run `python3 tools/data/pools412.py`, `./gradlew build :neoforge:runGameTestServer`, and the Wave B client benches.
