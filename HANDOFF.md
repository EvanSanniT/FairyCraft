# HANDOFF: magic/playtest-dec11-part3 (PR 98)

Evan's playtest round 3 (Dec 11, ~19:00 UTC). Built and pushed in b190eb4:
Water Lock cooldown until its lock ends, condensed Water Ride wave, Fire Blast (new Fire starter; name awaiting
Evan's OK) with Purple Rain moved to the pool, Fire Thrust movement form, six Blumenblatt blades.

## Still to build on this branch (Sol Medium)

### 1. Demon / Satan Soul (Evan, 19:00 UTC): BUILT (Evan, 22:08 UTC: "build it in this thread")
- `satan_soul_full.json` is titled "Satan Soul"; `moves/satan_soul.json` (the partial spell) is deleted.
  `arcaneguilds:satan_soul` stays as the form key and FX preset (full form, Evil Explosion, Darkness Stream).
- Demon starters: Soul Extinctor + Evil Explosion (Claude's pick for slot 2); pool: Darkness Stream.
- Soul Extinctor: `mini_form_ticks` 30 + `look` satan_soul: FinisherBehavior puts the mage in a 1.5 s Satan Soul
  for the cast (like Penguin) unless they already wear Satan Soul; 2 s cooldown (`long_cooldown`), no "spent".
- Tests moved to Iron Bull / Evil Explosion / full Satan Soul; counts 118 moves, pool 2 per school.

### 2. Heaven's Wheel ranged attack "only works with full Mana" (Evan, 22:08 UTC: "the range attack" = Blumenblatt)
Still no Mana gate in the code (same checks as every spell). Every older gametest cast at full Mana, so
LedgerTests.blumenblattWorksWithoutFullMana now casts it at 40 Mana. If it passes, ask Evan for a clip.

### 3. A movement form for every school (Evan, 18:53 UTC; all 13 APPROVED 19:06 UTC)
Build in TravelModes (MODES, kinds) + TravelFx (one distinct look each: Step219RulesTest wants no shared looks),
sounds (VOICES), bench scene (LookScenes travel), gametests like Step218Tests. Taps use the Fire Thrust pattern
(real push, no teleport) unless noted. Speeds stay below High Speed: Run (RUN_FULL); grow from Level 1 to 100.
1. Earth: "Earth Slide": held, ride a rock slab (run bonus like Ice-Make: Floor).
2. Requip (sword_magic): "Flight Armor" (canon armour): held, fast run.
3. Guns: "Recoil Jump": tap, a shot at the ground kicks the mage back and up.
4. Card Magic: "Card Glide": held, ride a big card (glide, slow fall, some speed).
5. Celestial Spirit: "Star Step": tap, a short star blink (BLINK-style, shorter than Teleport).
6. Edolas Staves: "Staff Vault": tap, pole-vault forward and up.
7. Gravity Sword: "Low Gravity": held, high jumps and slow fall.
8. Heavenly Body: "Meteor" (canon): held, very fast, just under High Speed: Run.
9. Dark Écriture (script_magic): "Wings": held, written wings that GLIDE only.
10. Seith: "Doll Ride": held, stand on floating dolls (hover/slow fall + speed).
11. Sensory Link: "Link Dash": tap, a dash where you look.
12. Solid Script: "Solid Script: Dash": tap, ride the word "DASH".
13. Beast: "Beast Leap": tap, a big pounce (on B: movement forms have their own key since 119e801).
Movement forms open at Prestige II (TravelModes.UNLOCK_PRESTIGE, Evan 19:08 UTC); B always uses the movement form,
V still does when the magic has no full form.
Demon needs none (full Satan Soul flies). Dragon Slayers get NO movement form: they get an Exceed companion instead (real flight, Evan 22:08 UTC)
(Evan, 19:44 UTC; Phase 3 plan item, not built). Other Lost Magic: undecided.
RULE (Evan, 19:06 UTC): partial transformations never fly, only glide (WingsClient already does this: only
full forms with "fly" beat and climb). Movement forms glide, never fly.
