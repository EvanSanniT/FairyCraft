# HANDOFF: step 2.10 full transformations on V (magic/step-2.10-form-key)

Evan (Dec 9, 23:04-23:09 UTC): changing into a form does not take a spell slot; the Forms tab picks the
form to equip; each form's loadout applies while in it. Then clarified: PARTIAL transformations (Iron
Bull, Lizardman, Satan Soul horns/wings) stay ordinary spells in slots; FULL transformations (Full-Body
Take Over: Beast Soul, full Satan Soul) are equipped and taken with V, with their own loadout. Partial-form
spells cast anywhere; "form only" is for full-form spells. Full forms (and souls) can carry their own role.

## Done (uncommitted -> this commit)
- School JSON `full_forms`; behavior `"full": true`, `"prestige": N`, `"role"`. Data: satan_soul_full,
  beast_soul_full (Prestige I, attacker / tank). `FormSlots.isFullForm/prestigeFor/equippable` (full only).
- V (`exit` input): leaves a form or wall, else `Casting.transform` takes the equipped full form.
- Bar swap only for full forms (`Casting.heldForm`); form loadout uses every slot; full forms never slot.
- `MagicData.formRole` (not saved) overrides `MagicKits.role(d)` while in a full form; attributes resync.
- Finisher (Soul Extinctor) also works in full Satan Soul (`"form"` family).
- Removed `form_only` from Evil Explosion, Darkness Stream, Black Bull, Bear (partial-form spells).
- Arsenal: soul `form` = partial form taught as a spell; `full_form` = equippable at Prestige I.
- K menu: Forms tab = full form equip + its loadout line + partial forms listed as slot spells.
  Techniques chips = Normal / full forms. Bench rows Demon fn/fs/hud fs/ff (Prestige I).
- Tests: Step29RulesTest rewritten, FormSlotsTest, counts 92 -> 94, Step29Tests gametests.

## Next
- CI run 48428431998 all green, screenshots checked. PR 67 open; waiting on Evan. Drop HANDOFF.md before merging.
