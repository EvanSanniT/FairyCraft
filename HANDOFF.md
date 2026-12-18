# HANDOFF: step 4.2, transformations on H, dual-element modes, Lost Magic movement forms, Mana charge

Branch `magic/step-4.2-transformations`, built on `magic/fixes-dec18` (PR 138). Plan: `docs/magic/phase-4-plan.md` (PR 136), sections 10b and 11. Owner: Claude (Evan's split, Dec 18 19:52 UTC). Codex has 4.7, Gemini 4.1: don't touch this step without saying so here.

## Goal (Evan, Dec 18)
1. Every transformation goes on **H**, not on spell slots: Take Over full and partial souls, Satan Soul, Dragon Force, Lost Magic power-ups. Movement forms stay on Shift+B. A school with more than one picks which one H uses in the K menu.
2. **Dual-element modes** (Lightning Flame, Iron Shadow, White Shadow; today H power-ups that only change damage) swap in about 4 canon-named spells each while active, using the form loadout swap.
3. **Lost Magic movement forms** for the God Slayers, Ice Devil Slayer, Crash, Memory-Make and both Arcs (8 forms).
4. **Mana charge key** (J): hold to stand still and charge Mana about 4x faster; a hit stops it; no casting or moving while charging.
5. Exceed speed by level and rank: done on PR 138 (`Exceeds.cruise`).

## Done
- [x] H routing (ModNetwork `powerup_toggle`): a school with its own power-up toggles it (`PowerUps.hasOwn`); any other school transforms or leaves form, exactly like V (`Casting.input(p, "exit")`). V still works.

## Next
- [x] Partial held forms on H (first pass): the Forms tab picks which partial form H takes (`FormSlots.heldPartials/holdPartial/pickHold`, saved as `forms.hold`, intent `hold_form`, Casting action `transform_key`). Before Prestige I the first partial is on H by default; from Prestige I the mage can choose the full form instead. Partials are STILL castable from slots: Beast's two starters are both partial forms (its attacks), so taking them off slots is a kit redesign that needs Evan's call. GameTest `hTakesThePickedPartialForm`.
- [ ] Dual-mode spells: new move JSONs with `form` set to the mode, loadout swap while the power-up runs. Canon names found so far (Fairy Tail Wiki, Dec 18; the mode pages list few spells): Lightning Flame Dragon's Roar and Lightning Flame Dragon's Brilliant Flame (Natsu); Iron Shadow Dragon's Roar and Iron Shadow Dragon's Club (Gajeel; verify Club); White Shadow Dragon's Rough Silk (Rogue, with Sting). The rest of each 4-spell set must be originals: list them for Evan in ONE batch before building them (canon-names rule).
- [ ] Lost Magic movement forms (TravelModes entries, TravelFx looks).
- [x] Mana charge: `ManaCharge` (hold J, 4x regen, ignores the post-cast pause; moving half a block, a hit, a cast or full Mana stops it), HUD hint, GameTests `Step42Tests`. Still to do: an aura look while charging; block charging in Edolas once step 4.11's lacrima-food rule lands.
- [ ] GameTests for each, then PR.

## Rules
Canon names only (originals go to Evan in one batch). Magic never changes terrain. Ask Evan before main. Keep `KnownFxPresets` and `SoundStacks` in step with new presets.

Last agent: Claude, 2026-12-18.
