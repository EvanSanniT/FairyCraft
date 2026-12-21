# Phase 4 Part 8 · 30 distinct pool spells per school

Last agent Codex, 2026-12-21. Branch `magic/p4-pools-30` from `319e5ed9`. See [pool progression](docs/magic/codex-implementation-plan.md#phase-2-magic-progression-and-combos) and Evan’s Part 8 brief.

- Done — opened the branch (a4ff332d). [NAMES-P8.md](NAMES-P8.md) at this commit lists 60 additions and 26 proposed renames. Run `git log -1 --oneline -- NAMES-P8.md` for the proposal hash.
- In progress — Evan approved all names at b1ebbdb1. Building the five pools. Fresh audit at 319e5ed9 has 1,218 near-copy rows (checked-in report has 1,239). Direct wiki requests returned HTTP 402. The 13 canon labels use the checked Gray, Lyon and Lucy lists in the repository.
- Next — implement through generators, retain all other titles while differentiating mechanics, check tune, hold and cooldown floors, reach, sources and PoolLadder. Add individual presets in Part8Looks and KnownFxPresets outside Gemini’s edits. No warning circles. Run the audit, FairFightsRulesTest, builds, GameTests and client checks. Report per-school deltas for Claude.
- Tests — verified 12 additions per short pool, 86 unique titles absent from the CSV after normalization, 26 direct same-pool pairs and unstarred Wave B originals. No runtime changes. Build, JUnit, GameTests and both clients unrun on this branch as of 2026-12-21.
- Decisions — exclude arsenal from the 30. Keep canon names, terrain, Slayer moves and Part 4 fairness fixes unchanged. Restore pool_b_firebreak_guard and pool_b_giant_knee_guard after spell_audit_fixes.main().
- How to run — `git switch magic/p4-pools-30`, then `git diff --check 319e5ed9..HEAD`. Compare NAMES-P8.md against tools/data/pools412.py and inspect docs/magic/audit/spells.csv alongside common/src/main/resources/data/arcaneguilds/magic/schools/.
- Scope discovery — PoolLadder filters out 12 item moves even on schools with 30 raw entries. Before this patch 36 schools have 18 eligible, Fire 19 and Demon 17. Do not count equipment or change Slayers.

## Implementation checkpoint after bd33ce54
Evan accepts item spells toward 30 and wants them visible. The five short schools have 12 new scroll moves each. 26 new titles reuse prior save ids. Generator, basic mechanics and looks in place. Run `python3 tools/data/pools_p8.py` last. Still to do — render drawn school gear, deepen mechanics and differentiate remaining copies, run tests and audit. Build unverified at this checkpoint.
- 48471fe9 added 86 profiles. First common test pass 516/518 including FairFightsRulesTest. Corrected two exact roster counts (+60) and added a waist display for the selected magic item using its existing shelf icon. Pending rerun.
- f236c2bf common tests green. Superseded the flat icon per Evan’s clarification with solid Wardrobe-style geometry on the torso, back, ankle, head or wrist. Updated the dungeon test to require both generations of loot across fixed seeds. Needs visual checks and final rerun.
- 10c4c3b3 replaced shelf sprites with baked 3D models. Added a viewer sync GameTest, 467 explicit secondary combat jobs, distinct spell cadences and direct school presets. The audit now checks direct lookup before donor aliases as the client does. First full GameTest run at f236c2bf had 3 failures of 590 (dungeon scroll assertion updated, Sky Bank warm-up and finale walls pending rerun). Updated tests in progress.
