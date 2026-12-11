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

### 3. A movement form for every school (Evan, 18:53 UTC)
Proposed list posted to Evan for OK (names for originals need his OK). Not built.
