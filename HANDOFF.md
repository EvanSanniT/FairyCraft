# HANDOFF: step 2.9 form loadouts (magic/step-2.9-form-loadouts)

Evan (Dec 9): "transformations should unlock a new loadout for when you are in the said form, each form
should have its own unique loadout" and "some moves should only be available in a transformation".
Also (for 2.14): Take Over souls, cards and weapons each teach their own moves; souls come from mini
boss / legendary boss defeats; up to 16 souls per Take Over magic. Phase 2 builds the hook only.

## Done
- UI fixes from Evan's screenshots: Ledger details centred, STR label no longer over the XP bar (f21639b).
- `MagicData.Loadout.formSlots` (codec field `form_slots`, optional, schema stays 8).
- `LoadoutRules`: `isFormOnly` (move `"form"` + behavior `"form_only": true`), `formKey`, `belongsTo`,
  `formChoices`, `loadoutForms`, `activeInForm` (saved form loadout, else form-only moves then the normal
  moves; the form itself always last so casting it again lets go), `formProblem`, `setForm`.
  `active`/`problem` keep form-only moves out of the normal loadout; `forget` strips form loadouts too.
- `Casting.slotDef(p, d, slot)` swaps to the form loadout while a held form is up; `input` refuses a
  form-only move outside its form; `enterForm`/`endForm` sync the HUD.
- Form-only now: evil_explosion, darkness_stream (Satan Soul), beast_arm_black_bull, beast_arm_bear (Iron Bull).
- Arsenal entries can teach: `form`, `moves`, `full_form`, `full_moves` (Prestige I), `source_mob`
  (entity id or `#tag`). `ArsenalRules.taughtMoves/taughtForms/forMob/onMobDefeated`; LIVING_DEATH calls
  `onMobDefeated` for any player kill. Op grant: existing `/fc arsenal give`. KitRules validates entries.
- Network: `loadout.forms.<formId>.{active,choices}`, `in_form`; intent `form_loadout_set` = `"<form>|a,b"`.
- K menu Techniques: chips on the header pick Normal or a form; the form's own slot is locked last;
  form-only cards show "Form only" and can't go in the normal loadout; Practice is off in form view.
- Tests: JUnit `Step29RulesTest`, GameTest `Step29Tests`; bench rows Demon "fn", "fs", HUD "fs".

## Status
- CI run 48416484351 all green (build+JUnit, gametest, bench fabric+neoforge). Screenshots checked.
- PR 66 open; waiting on Evan's merge yes. Drop this HANDOFF.md in a commit before merging.
