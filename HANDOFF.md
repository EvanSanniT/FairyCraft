# HANDOFF: step 2.18 High Speed vs Teleport split, movement forms

Branch: `magic/step-2.18-speed-split`, from `magic/step-2.17-stats` (PR 74), which sits on 2.16 (PR 73), 2.15 (PR 72) and 2.14 (PR 71). None merged yet. Agent: Claude.

Phase 2 ends with this step (Evan, Dec 10 05:15 UTC); then one release (bump mod_version, README line, BuildCheck.PROTOCOL to 12). Ask Evan first.

## Ask (Evan + Brad playtest, Dec 10 04:59-05:01 UTC, approved as listed)
- Teleport and High Speed felt the same. High Speed = sustained speed, rushes, combos. Teleport = instant reposition, swap, drop.
- Movement forms: High Speed run x2, Teleport blink ~8 blocks a tap, Titan Giant, Lightning travel, Wind ride, Animal Soul bird flight.

## Built
- High Speed runs its path: dash moves with `rush_speed` (2.5 blocks a tick) travel over several ticks (`Casting.Rush`, `rushStep`) and hit what the body passes, instead of teleporting. `momentum_ticks` (60): every hit steps Speed up (I, II, III max, `MOMENTUM_MAX_AMP`). Falcon Heavenward, Rush and Kick Barrage use both.
- Teleport stays instant. Direct Line: Recall no longer gives Speed (speed is High Speed's thing).
- `TravelModes`: V takes the movement form when the magic has no full transformation (`Casting.transform`).
  - Held, drain Mana each second, V again lets go: High Speed: Run (x2 speed), Wind Ride (+40% speed, Jump Boost II, Slow Falling), Animal Soul: Bird (Satan Soul's wings via `Wings.active`), Giant (Titan, 2.5x size, +25% speed, +1 step height).
  - Taps with a short cooldown: Teleport: Blink (8 blocks where you look, 4 Mana), Lightning Travel (14 blocks level, 7 Mana).
  - They start low and grow with the mage's level (Evan, Dec 10 05:37 UTC), straight from Level 1 to 100 (`TravelModes.growth`): Run +30% -> +100%, Blink 4 -> 8 blocks, Lightning 6 -> 14, Wind +15% -> +40% (Jump Boost II from halfway), Giant 1.5x -> 2.5x, and held forms drain 1.5x Mana at Level 1 down to 1x at 100.
  - State sync `travel`, `travel_title`, `travel_drain`, `travel_cd`. Side HUD title shows the held form; the hint line shows "V: run/blink/...".
- Movement forms work from Level 1 (Evan, Dec 10 05:37 UTC: "do what's recommended"). `TravelModes.UNLOCK_PRESTIGE` = 0 if that ever changes.

## Added after Evan's picks (Dec 10 05:40-05:42 UTC)
- 2.17 recs 1-3: level-up popup (title + chat line of stat gains, `Progression.levelUpPopup`); each role adds 40 Level 1 points (`Stats.roleBase`, `allocateFor`, `ROLE_BASE_POINTS`); K menu line and XP-bar hover show XP to the next level and next rank (state `xp_to_next`, `next_rank_level`, `xp_to_rank`).
- Water Ride (+15% -> +40%, Dolphin's Grace) and Ice-Make: Floor (+15% -> +45%) movement forms. Evan: other magics' forms beat running but stay well below High Speed/Teleport, and not every magic gets one (now 8 do).
- Merge: Evan said "Yes, merge PRs 71-75, release later" (card, 05:40 UTC). PR 75 holds 2.14-2.18; main is an ancestor. Remove HANDOFF.md before merging.

## Tests
- GameTest `Step218Tests`: the rush takes several ticks, momentum after a hit, Run doubles speed and drains Mana, blink/lightning distances and cooldown, Wind/Giant/Bird forms.

## Next
- CI. Evan's picks from the step recommendations. Then merges 71 -> 74 + this, and the Phase 2 release, each with Evan's yes.
