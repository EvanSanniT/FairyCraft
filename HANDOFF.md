# HANDOFF: step 4.2, transformations on H, dual-element modes, Mana charge

Branch `magic/step-4.2-transformations`, built on `magic/fixes-dec18` (PR 138). Plan: `docs/magic/phase-4-plan.md` (PR 136), sections 10b and 11. Owner: Claude (Evan's split, Dec 18 19:52 UTC). Codex has 4.7, Gemini 4.1: don't touch this step without saying so here.

## Goal (Evan, Dec 18)
1. Every transformation goes on **H**, not on spell slots: Take Over full and partial souls, Satan Soul, Dragon Force, Lost Magic power-ups. Movement forms stay on Shift+B. A school with more than one picks which one H uses in the K menu.
2. **Dual-element modes** (Lightning Flame, Iron Shadow, White Shadow; today H power-ups that only change damage) swap in about 4 canon-named spells each while active, using the form loadout swap.
3. ~~Lost Magic movement forms~~: DROPPED (Evan, Dec 18 21:04 UTC: "lost magic does not need movement forms").
4. **Mana charge key** (J): hold to stand still and charge Mana about 4x faster; a hit stops it; no casting or moving while charging.
5. Exceed speed by level and rank: done on PR 138 (`Exceeds.cruise`).

## Done
- [x] H routing (ModNetwork `powerup_toggle`): a school with its own power-up toggles it (`PowerUps.hasOwn`); any other school transforms or leaves form, exactly like V (`Casting.input(p, "exit")`). V still works.

## Next
- [x] Partial held forms on H (first pass): the Forms tab picks which partial form H takes (`FormSlots.heldPartials/holdPartial/pickHold`, saved as `forms.hold`, intent `hold_form`, Casting action `transform_key`). Before Prestige I the first partial is on H by default; from Prestige I the mage can choose the full form instead. Partials are STILL castable from slots: Beast's two starters are both partial forms (its attacks), so taking them off slots is a kit redesign that needs Evan's call. GameTest `hTakesThePickedPartialForm`.
- [x] Dual-mode spells (names approved by Evan, Dec 18 21:04 UTC): generator `tools/data/dualmodes42.py` writes 12 moves (4 per mode, numbers copied from a template move so they fit the bands) and `spells` in each power-up JSON. `PowerUpDef.spells`, `PowerUps.spells(p)`, `Casting.slotDef` puts them on the bar (cut to the rank's slots) while the mode runs. Looks reuse the template presets plus the mode's second-element puffs; own looks are a later polish. Tests: `Step38RulesTest.dualModesCarryFourOwnSpells`, GameTest `dualModePutsItsOwnSpellsOnTheBar`.
- [x] Mana charge: `ManaCharge` (hold J, 4x regen, ignores the post-cast pause; moving half a block, a hit, a cast or full Mana stops it), HUD hint, GameTests `Step42Tests`. Aura: `ManaChargeFx` (element motes drift into the body, seen by everyone within 64 blocks, effect phase `mana_charge`). Still to do: block charging in Edolas once step 4.11's lacrima-food rule lands.
- [ ] GameTests for each, then PR.

## Rules
Canon names only (originals go to Evan in one batch). Magic never changes terrain. Ask Evan before main. Keep `KnownFxPresets` and `SoundStacks` in step with new presets.

Last agent: Claude, 2026-12-18.
