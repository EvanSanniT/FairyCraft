# HANDOFF: magic/playtest-dec11-part3 (PR 98)

Evan's playtest round 3 (Dec 11, ~19:00 UTC). Built and pushed in b190eb4:
Water Lock cooldown until its lock ends, condensed Water Ride wave, Fire Blast (new Fire starter; name awaiting
Evan's OK) with Purple Rain moved to the pool, Fire Thrust movement form, six Blumenblatt blades.

## Still to build on this branch (Sol Medium)

### 1. Demon / Satan Soul (Evan, 19:00 UTC)
"name the full transformation satan soul and take out the satan soul spell, just make the soul extinctor spell
have a mini transformation with it similar to the penguin spell in animal takeover magic"
- `satan_soul_full.json`: title "Satan Soul" (was "Satan Soul (full body)").
- Delete `moves/satan_soul.json` (the partial-form spell). Keep the `arcaneguilds:satan_soul` FX preset and form
  key: the full form and Evil Explosion / Darkness Stream still use them.
- `schools/demon.json`: starters `soul_extinctor`, `evil_explosion` (Claude's pick for the slot-2 AoE; tell Evan);
  pool `darkness_stream` only; grows `darkness_stream <- soul_extinctor`. Demon then has 3 kit moves and Fire 5,
  so revert this branch's +1s in KitRulesTest (pool and move totals), StarterBalanceSheetTest (118) and
  MagicPersistenceTest (118). Add a documented outlier for evil_explosion if the sheet flags it.
- `soul_extinctor.json`: no `required_form`; add `"mini_form_ticks": 30, "look": "satan_soul"`, cooldown 40 +
  `long_cooldown`. Update its StarterBalanceSheetTest outlier text.
- `FinisherBehavior`: with `mini_form_ticks > 0` no form is required and nothing is "spent"; if the caster is not
  already in a Satan Soul family form, `ctx.enterForm(now + ticks)` and `ctx.fx("form", ...)` like
  DelayedBurstBehavior (Penguin) does; never end a full Satan Soul. `bypassesCooldown()` must return false now
  (Soul Extinctor has a real cooldown). PlayerFormLayer.Attachment reads `look` so the mini form draws the
  Satan Soul horns/wings.
- Tests built on the partial Satan Soul need a new example partial form (use `beast_arm_iron_bull` /
  `lizardman`): Step29RulesTest, Step211RulesTest, FormSlotsTest, FormExitTest, LoadoutRulesTest (foreign move),
  neoforge Step29Tests, BehaviourTests (lines ~294, ~757), Step26Tests (~116), LedgerTests (~299).
  Client bench lists name it too: AutoBench (~309, ~562), LookScenes (~360, ~364).

### 2. Heaven's Wheel ranged attack "only works with full Mana" (Evan, 18:55 UTC)
Claude found no Mana gate: Blumenblatt (cost 10, lane sweep 14 blocks) goes through the same checks as every
spell (Casting.startCast/commit: `mana < Mastery.cost`). Ask Evan which spell and what he saw (no cast at all,
or a cast with no hit) before changing code. Six blades: done.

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
Demon needs none (full Satan Soul flies). Dragon Slayers get NO movement form: they get an Exceed companion instead
(Evan, 19:44 UTC; Phase 3 plan item, not built). Other Lost Magic: undecided.
RULE (Evan, 19:06 UTC): partial transformations never fly, only glide (WingsClient already does this: only
full forms with "fly" beat and climb). Movement forms glide, never fly.
