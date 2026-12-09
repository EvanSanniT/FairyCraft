# HANDOFF: Step 2.6, the move loadout (ships in 0.8.12)

Status: **built by Claude, waiting on CI** (Evan, Dec 9: Claude builds it). All three picks are coded; tests written:
`LoadoutRulesTest`, `SpellHudColumnsTest`, `Step26Tests` (GameTests), bench rows `loadout-menu-*` / `loadout-hud-*` in the
`menu` sheet. Next if you resume: read CI (build, gametest, bench), fix what fails, check the loadout screenshots, then the PR.
Code: `LoadoutRules` (rules + swap areas), `MagicData.Loadout` (schema 7), `ModNetwork.loadoutIntent`, `PracticeArena.enterLoadout`,
`ModRegistry.LOADOUT_LACRIMA`, `/fc move grant|revoke`, `/fc loadout bypass`, `PlayerMenuScreen.techniques`, `SpellHud` 2-4 slots.
Branch `magic/step-2.6-loadout` from main 161c760
(steps 2.4, 2.5 and the 2.5 follow-up merged, none released yet). Read AGENTS.md first; push WIP checkpoints often. Scope: magic system only.

## Goal
Pokémon-style loadout: a mage carries a few moves out of everything they know, and swaps them only at the guild hall.
From the plan: **2 slots at rank D, 3 at C, 4 at B and above** (prestiged mages keep 4), **one signature move at most**,
**3 saved presets**, swaps only at the guild hall (an op-placed marker until Brad builds it). Player-facing word for the resource is **Mana** (Evan, Dec 9).

Evan's picks for this step (Dec 9 18:18 UTC): **1** loadout strip in the Techniques tab, **2** Spell HUD grows with the slots, **4** practice a loadout.
Not picked: per-move use counts (leave out).

## Rules
- Known moves = the 2 starters + learned moves (`MagicData` `learned` list). Learning arrives in 2.7; for now ops grant with
  `/fc move grant <player> <move>` and `/fc move revoke <player> <move>` (only moves of the mage's own magic, starters or `pool_moves`).
- Slots by rank: `LoadoutRules.slots(level, prestige)` = 2 (D), 3 (C), 4 (B, A, S), 4 for any prestige >= 1. Never fewer than 2.
- No duplicates; at most one `signature: true` move. (The "one held form" rule was DROPPED: Beast's two starters, Iron Bull and
  Lizardman, are both held forms.) The transformation slot = the LAST held form in the active loadout; it casts the equipped
  transformation (`FormSlots.transformationSlot(catalog, MagicData)`).
- No signature moves exist in the data yet, so the signature limit is covered by a JUnit test with a patched catalog only.
- Empty loadout (old saves) = the 2 starters in their old order, so nothing changes for existing players.
- When the rank drops (prestige resets level) and slots shrink, keep the extra moves saved but only the first N cast.
- Swaps: the server accepts `loadout_set` / `preset_save` / `preset_load` only when `LoadoutRules.canSwap(player)` is true:
  within 6 blocks of a **Loadout Lacrima** block. Make it a registry of area checks (`LoadoutRules.registerSwapArea(predicate)`)
  so Brad's guild hall can add its area later without touching magic code. Ops with `/fc loadout bypass` toggle can swap anywhere.
- Loadout Lacrima: a new block + item, creative tab only (not craftable, ops place it). Original art: a small lacrima crystal on a
  stone base, in the parchment/ink style guide, with a soft glow. No vanilla texture reuse.

## Pick 1: loadout strip in the Techniques tab
- Top of the tab: the slot strip (2-4 boxes, locked boxes show "Rank C" / "Rank B"). Below: cards for every known move.
- Click a card, then a slot (or drag): fills the slot. Click a filled slot then "Clear". "Save" sends `loadout_set`.
- Presets: three small buttons "I II III" with Save / Load. Presets are saved server-side.
- Away from a Lacrima: the strip is read-only and a line says "Visit a Loadout Lacrima at your guild hall to change moves."
- Keep the 2.5 readability rules: ink on parchment, every string measured with `MenuLayout`, school colour stripes.
- Keep the 2.5 rule: never name pool moves the mage hasn't learned (show only "N more to learn").

## Pick 2: Spell HUD grows with the slots
- `SpellHud` draws 2, 3 or 4 slots right of the hotbar; the selected slot sits 3 px higher with a brighter frame. Mana bar spans all slots.
- Shift+scroll cycles through the active slots only. Cast key unchanged (R). Generalise intents to `start1..start4`
  (`Casting.input` currently maps only start1/start2) and state keys `slot1..4`, `cd1..4`, `cdt1..4`, `cost1..4`.
- Side HUD action line shows the selected move as now.

## Pick 4: practice a loadout
- Techniques tab button "Practice": opens the practice arena (dummy, `PracticeArena`) with the **drafted** loadout, without saving it.
  Works anywhere (it's a separate trial state), and for bound mages too (today `PracticeArena.enter` refuses bound players:
  add `enterLoadout(player, List<String> moves)` that uses a trial `MagicData` copy of the mage with those moves).
- Leaving the arena returns the mage exactly as before (position, Mana, cooldowns, saved loadout untouched).

## Data
- `MagicData` schema **7**: nested `loadout` block `{slots:[ids], presets:[[ids],[ids],[ids]], learned:[ids]}` (the main codec is at
  DFU's 16-field cap; nest like `records` and `forms`). Migration test 6 -> 7: empty block = starters.
- Network: protocol bump only if a payload shape changes (new state keys are optional; new intents are strings).

## Tests
- JUnit: `LoadoutRulesTest` (slots by level/prestige, signature limit, one held form, duplicates, unknown or foreign moves refused,
  shrink keeps extras), schema 6 -> 7 migration, presets round-trip, `MenuLayout` fit for the strip at GUI scales 1-4.
- GameTests (`Step26Tests`): swap refused away from a Lacrima and accepted beside one; slot 3 casts the granted move at rank C;
  a rank-D mage can't fill slot 3; signature limit enforced server-side; practice loadout leaves the saved loadout unchanged;
  `/fc move grant` refuses another magic's move.
- Bench: Techniques tab with 2/3/4 slots at GUI scale 2 and 4 (by the Lacrima and away), Spell HUD with 3 and 4 slots, the Lacrima block.

## Done when
CI green (build, gametest, bench both loaders), Claude reviews, Evan says merge. Don't bump mod_version.
