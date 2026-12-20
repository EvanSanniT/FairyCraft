# Step 4.12 Spell pool wave B

See [Phase 4 sections 5 and 5b](docs/magic/phase-4-plan.md#5-spell-pools-every-school-to-30-moves-evan-dec-15).

- **Last agent** Codex, 2026-12-20 UTC.
- **Done** Started the Step 4.12 branch from main at `59c816e`, which includes pool wave A and Step 4.9.
- **In progress** Check all 38 schools against the merged catalog and prepare `NAMES-4.12.md` for Evan's approval.
- **Next** Stop after pushing the names. After approval, build the idempotent generator and donor looks, check the ladder and catalog size, add the scroll GameTest, and capture one move per school on both loaders.
- **Tests** Branch base verified. Build, GameTests and client benches apply after the approval checkpoint.
- **Decisions and open questions** Use the main catalog for title and ID collision checks. Canon entries need a checked source. Original entries are proposals.
- **How to run** After approval, `python3 tools/data/pools412.py`, `./gradlew build :neoforge:runGameTestServer`, and the two client benches.
