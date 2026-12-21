# Phase 4 Part 8 · 30 distinct pool spells per school

Last agent Codex, 2026-12-21. Branch `magic/p4-pools-30` from `319e5ed9`. See [pool progression](docs/magic/codex-implementation-plan.md#phase-2-magic-progression-and-combos) and Evan’s Part 8 brief.

- Done — opened the branch. This checkpoint covers planning only.
- In progress — compare the audit to pool membership and verify proposed names for NAMES-P8.md.
- Next — push the list and stop for Evan. After approval, implement through generators, check sources and PoolLadder, add individual presets outside Gemini’s files, run the audit, FairFightsRulesTest, builds, GameTests and client checks. Report per-school deltas for Claude.
- Tests — no runtime changes. Build, JUnit, GameTests and both clients unrun on this branch as of 2026-12-21.
- Decisions — never rename canon, count arsenal entries, change terrain or edit Slayer and fairness work. Restore pool_b_firebreak_guard and pool_b_giant_knee_guard after spell_audit_fixes.main().
- How to run — git switch magic/p4-pools-30 and inspect docs/magic/audit/spells.csv alongside common/src/main/resources/data/arcaneguilds/magic/schools/.
