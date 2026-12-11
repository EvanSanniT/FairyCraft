# HANDOFF: magic/playtest-dec11-part2 (rest of Evan's Dec 11 playtest list; part 1 = PR 94)

Base: main after PRs 91-93. Model: Codex **Sol (Medium)**. Push WIP checkpoints here; never merge/push main without Evan's yes.
Rules: AGENTS.md, style guide + VFX specs, canon names only (original names need Evan's OK), magic never changes terrain.

## Done on this branch (commit 28e87f7, Claude)
- Fire = normal fire colour (SchoolFx.FIRE); Purple Net orange (#FF7A1E, ring #FFC24A); only Purple Rain purple.
- Movement forms drain Mana the whole time (TravelModes.tick no longer checks `moving`).
- Casting a spell that isn't your partial form's own ends that form: `FormSlots.leavesForm`, called in `Casting.startCast`.
- Bird form: no demon claws (PlayerFormLayer drawArm/heldItem).
- Requip: Blumenblatt = `lane` kind `sweep` (ranged, caster stays put), ranges 10-18, cooldowns 1.5-2 s;
  starters use new kit flag `long_cooldown` (KitRules.MAX_LONG_STARTER_COOLDOWN = 60).
- Teleport Direct Line moves: 2 s cooldown. Staves (Ground-Shattering Wave 14) and Solid Script (14-16) ranges pulled in.

## To do (in order)
1. **Iron Hide plates** (Evan): 5 iron plates circle you for 3 s; each hit you take removes one plate (blocks that hit).
   Server: plates state per player in Casting (count, until, move); check in `Casting.guarded` before aura/form cuts:
   fresh hit (invulnerableTime <= 10) -> amount 0, count--, fx "clash"; at 0 -> fx "end". Behavior param
   `"plates": 5` on beast_soul_iron_hide (drop `resistance:60:1`; update WallSizesTest's Iron Hide check).
   Client: draw remaining plates for the whole life (see guardHits counter for ice_shield in LedgerEffects.receive,
   and Step215Shapes.ironHide: draw `5 - hits` plates, 5 not 8).
2. **Requip partial forms** (canon armours; Evan wants two kinds):
   a) a move-granting partial form like Animal Soul (e.g. Black Wing Armor: its form_only spells are Moon Flash style);
   b) a movement-form-like partial with imbued effects (e.g. Flight Armor: speed + slow fall while worn, drains Mana).
   Use existing `form` behavior + per-form loadouts (step 2.9/2.10). Pick armours from docs/magic/research; names canon.
3. **Dark Écriture full form**: canon "Dark Écriture: Darkness" (Freed). Full form (Prestige I, V key, own 4-spell bar,
   flies like Satan Soul full, distinct look). Spell names: canon first, originals need Evan's OK.
4. **Heavenly Body form**: no canon form for Jellal; propose an original name to Evan before building.
5. **Movement spells** (Evan picked: own dodge key, outside the 4 slots): every school gets 2, a rookie one
   (~5-block dash in the school's style, low Mana, ~1.5 s cooldown, brief shot pass-through) and one at rank C
   (school-specific: blink, air dash, double jump, slide...). Claude posts the 44 names for Evan's OK first.
6. ~~Ledger crash~~ FIXED (Claude): intent codec allowed 12-char actions / 64-char payloads; "practice_loadout" and
   "form_loadout_set" are 16 and loadouts run past 64. Now 32 / 1024 (ModNetwork.Intent, IntentLimitsTest).
7. **Form still shown after leaving it**: Evan saw it with the FULL Beast Soul (beast_soul_full). Find what stays
   (body look track, SCALE attribute, HUD form title/timer, spell bar) after V lets go or Mana runs out.
8. Titan stomp vs players: gametest `giantStrideShovesAPvpFoe` added (Claude); if it passes, the stomp works in PvP.
9. Shift + mouse wheel on Mac: fixed on main in PR 86 (sideways scroll fallback), not in 0.8.9.2 Evan plays.

## Checks
CI runs build, gametests and benches (~30 min). Local: `javac` stub check only (see AGENTS.md).
