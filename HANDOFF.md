# HANDOFF: step 2.17 stats overhaul

Branch: `magic/step-2.17-stats`, from `magic/step-2.16-rookie-balance` (which holds 2.15 and 2.14; PRs 71 and 72 are not merged yet). Agent: Claude.

Phase 2 ends after step 2.18 (Evan, Dec 10 05:15 UTC). 2.16 rookie balance, 2.17 stats overhaul, 2.18 High Speed vs Teleport split and movement forms. Then one release.

## Ask (Evan, Dec 10 03:43-04:57 UTC)
- Stats must be felt in the character's experience, not tiny.
- Level and stat growth curves must be steeper.
- A school's stats reflect its role: speed magics are naturally fast.

## Built
- XP: total XP to a level is `L^3.5 / 63 x (1 + 0.2 x prestige)` (`XpCurve.EXPONENT`, `progression.json` `xp_divisor` 63). Lv10 stays ~50 XP, Lv50 ~14k, Lv100 ~159k (about 3x slower at S).
- Points: every mage starts with 80 school-weighted points at Level 1 (`Stats.BASE_POINTS`). Each level then gives 4 at rank D, 6 at C, 8 at B, 10 at A, 12 at S (`Stats.pointsAtLevel`, `RANK_POINT_STEP`). 754 points at Lv100.
- Bigger effects per point (`stats.json` / `StatsConfig.DEFAULT`): Strength 0.8%, Health +2 HP (cap 600), Defense 0.4% (soft cap 100 points, max 65%), Ethernano +2 Mana (cap 600), Magic Power 0.6%, Focus regen 1.5% / windup 0.4% (max 30%), Speed 0.3% (max +40%).
- Result at Level 1: High Speed runs ~8% faster, Earth starts with ~10% less damage taken.
- `CommonEvents.login` recomputes auto stats, so mages saved before 2.17 get the new numbers. Manual (Prestige III) allocations are kept.
- `Progression.applyProgress` grants manual points with the rank-based rate.

## Tests
- JUnit `StatsTest`, `ProgressionTest` updated to the new numbers.
- GameTests run with no base points (`Stats.overrideBasePointsForTests(0)` in `MagicTrainingTests.survivalPlayer`), because they measure exact damage, Mana and HP from a bare mage. `Step24Tests` updated to the new per-point numbers.
- New GameTest `Step217Tests.schoolBaseStatsAreFeltFromLevelOne` turns base points on around its binds and checks High Speed speed, Earth HP and Defense, and max Mana at Level 1.

## Next
- CI on this branch. Then step 2.18 (High Speed vs Teleport split, movement forms; plan in project memory phase2-progress).
