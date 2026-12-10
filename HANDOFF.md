# HANDOFF: step 2.16 rookie balance

Branch: `magic/step-2.16-rookie-balance`, from `magic/step-2.15-spell-looks` (PR 72), which is based on step 2.14 (PR 71). Neither is merged yet. Agent: Claude.

Phase 2 ends after step 2.18 (Evan, Dec 10 05:15 UTC):
- 2.16: rookie balance
- 2.17: stats overhaul
- 2.18: High Speed vs Teleport split and movement forms

Then everything ships as one release.

## Ask (Evan + Brad playtest, Dec 10 04:59-05:01 UTC)
- Direct Line (Teleport) and Homing Shot (Guns) felt overpowered. Fix them with a longer cooldown or a drawback, so all rookies start about equal.
- "As they get stronger the moves can go back to being semi-overpowered."

## Built
- Rookie limits are data in the behavior JSON, read by `Mastery`:
  - `rookie_cooldown_ticks` and `rookie_damage_mult` apply until move Level 3 (`ROOKIE_COOLDOWN_UNTIL`).
  - `rookie_turn` and `rookie_self_slow_ticks` apply until Level 5 (`ROOKIE_DRAWBACK_UNTIL`).
- Homing Shot: 2 s cooldown, and it turns only halfway toward where the target moved (`SpellShot.lockAt`/`turn`, `Casting.homingPoint`), so a sidestep dodges it.
- Direct Line: 2.5 s cooldown, 85% damage, and Slowness II for 0.5 s on landing (`BlinkBehavior`).
- The cooldown is applied in `MagicData.commit` and the HUD's `cdt`. The K menu meta shows the level's cooldown. The next-level tooltip says "shorter cooldown", "full damage" or "drawback gone".
- `KitRules`: a rookie cooldown must be longer than the move's cooldown and at most 3 s (`MAX_ROOKIE_COOLDOWN`). `rookie_damage_mult` must be between 0.5 and 1. `rookie_turn` must be between 0 and 1.

## Tests
- JUnit `Step216RulesTest`. It includes the rookie DPS of both moves against the median of the other slot-1 starters.
- `MagicPersistenceTest` now expects the rookie cooldown.
- GameTest `Step216Tests`: a sidestep dodges Homing Shot, and Direct Line slows its caster and waits out its rookie cooldown.

## Next
- CI. Then step 2.17 (stats overhaul, plan in project memory phase2-progress) and step 2.18.
