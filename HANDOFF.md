# HANDOFF: step 2.15 spell looks, defensive durations, side panel fit

Branch: `magic/step-2.15-spell-looks`, from `magic/step-2.14-item-loadouts` (PR 71, not merged yet; rebase or merge main once it is). Agent: Claude.

## Ask (Evan, Dec 10 2026)
- Pick 1 after step 2.13: the 8 full-form spells and 15 item spells get their own looks (they borrowed other moves' shapes, e.g. Darkness Wave drew Lyon's ice dragon).
- 03:13 UTC: the side panel HUD text runs past its box.
- 05:00 UTC (supersedes 03:14's 3-5 s): shields and defensive spells last only 2-4 s.

## Built
- Durations: `IceGuard.TAP_LIFE_TICKS` 40, `HELD_LIFE_TICKS` 80, `SIZELESS_LIFE_TICKS` 60, `lifeTicks(wide)`.
  - Every wall and shield (Ice-Make: Shield, Iron Rock Wall, Solid Script: Guard, Reflection, X Formation, Wool Wall) lasts 2 s tapped, 4 s held. JSON `life_ticks` is gone from those moves (WallSizesTest forbids it).
  - Ice-Make: Shield used to last forever (until a 2nd hit or another cast). Now it also times out.
  - Storm Mail 8 s -> 3 s, Iron Hide resistance 6 s -> 3 s. `Casting.MAIL_TICKS` 60, `ROCK_WALL_TICKS` 80, `SCRIPT_GUARD_TICKS` 80 (look lengths).
  - Left alone on purpose: Meteor (speed buff, 6 s), Dark Écriture: Wings (flight, 6 s), Afterimage (already 3 s), Mist Veil.
- Side panel (`ClientEvents.draw`): the box measures every line it draws (try-out role row, "Recovering" line too). Width is capped at a third of the screen (120-220 px). Lines that still don't fit are trimmed with "...". The key hints ("Shift+Scroll · G: items") drop to their own line when the action line is too long, and the box grows down.
- Looks: `client/fx/Step215Shapes` (23 shapes) and `FxPresets.registerStep215()`. Preset id = move id. Each one keeps the flags and frame of the preset it used to borrow, so it lines up with the server hit. Colours come from the JSON tint.
  - `KnownFxPresets` lists the 23 new ids.
  - `SoundStacks.alias` keeps the old sounds for now.
  - `LedgerEffects.groundWall/groundWallTint` give Wool Wall the floor footprint while it winds up.
- Tests: `Step215RulesTest` (every form-only spell has its own registered look), `WallSizesTest.defensivesLastTwoToFourSeconds`.

## Next
- CI on this branch. Check the bench `close-*-day-release` images of the 23 spells (log markers `=====FCIMG close-<move>-day-release=====`), and the HUD shots for the side panel.
- PR (base main after PR 71 merges), merge card naming the PR, numbered recommendations.
- Later steps already approved: stats overhaul (school base stats, steeper curves), rookie balance (Homing Shot, Direct Line nerfs that come back with move level), High Speed vs Teleport split and movement forms.
