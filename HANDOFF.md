# Phase 4 magic overhaul, Part 3 — Spell audit

[Phase 4 pool plan](docs/magic/phase-4-plan.md) · [Canon reference](docs/magic/research/fairy-tail-reference.md)

**Last agent** — Codex, initial checkpoint.

## Done

- Branched from `main` at `f50ab9e29` and located Claude's release playtest branch.

## In progress

- Trace generated move data, `SpellReach`, balance scoring and the live harness against main.

## Next

1. Add the static audit, triage findings and apply reproducible generator corrections.
2. Exercise every move through real bot casts and add drawn-kit GameTests. Generate school contact sheets.
3. Verify build, tests, gameplay and visuals. Open a draft PR for Claude.

## Tests

Build, JUnit, GameTests and both loader clients are pending.

## Decisions

The Part 3 work is on `magic/p4-spell-audit`. Keep move IDs and titles and preserve the existing FX blocks. For existing walls, the spec requires “blocks projectiles, and crumbles at the end without leaving any blocks.” Water Lock should appear “trapped in a bubble of water for the full duration.”

## How to run

`./gradlew build :neoforge:runGameTestServer`
