# HANDOFF: step 2.11 full-form polish

Branch: `magic/step-2.11-full-form-polish` (from main b02f428). Agent: Claude. Evan picked all five 2.10 recommendations.

## Built
1. **Entrance shockwave**: entering a FULL form (`Casting.enterForm`) calls `Casting.entrance`: enemies within 4 blocks are knocked back (no damage, no terrain) and the form's "hit" fx plays.
2. **HUD form timer**: server sends `form_drain` (drain per second of the held full form). `SpellHud.formFrame` draws a border in the form's tint around the spell bar, a thin time-left bar (full = 60 s or more, red pulse at 10 s) and a seconds count.
3. **Beast Soul look**: `beast_soul_full.json` behavior `"look": "beast_soul"`, `"scale": 1.2`. `Casting.setFormScale` adds a transient `Attributes.SCALE` modifier (id `arcaneguilds:form_scale`), removed in `endForm`. `PlayerFormLayer` draws horns + `KitShapes.beastSoulBody/beastSoulArm` (fur mantle, mane, tail, claws).
4. **Full-form spells** (names approved by Evan on a card): `evil_spark.json` (Satan Soul, canon) and `beast_soul_rampage.json` (Beast Soul, original). `behavior.form_only: true` + `form` = the full form's key. `LoadoutRules.known` adds them once the full form is equippable; they lead the unsaved form bar. `KitRules` checks a form-only move names a full form of its magic and is never a starter.
5. **Exhaustion**: running out of Mana in a full form ends it and gives Slowness II for 3 s (`EXHAUST_TICKS`).

## Tests
- JUnit `Step211RulesTest`; `Step29RulesTest` expectations now include Evil Spark; move counts 94 -> 96; `KitRulesTest` counts form-only moves.
- GameTests `Step211Tests` (batch step211): entrance pushes the near zombie only; Beast Soul scale 1.2, Rampage in slot 1, out of Mana -> Slowness and normal size.
- Bench: `loadout-hud-fs` shows Evil Spark and the form timer; `forms-crowd` shows Beast Soul (scaled) and full Satan Soul.

6. **Aquarius splash** (Evan, Dec 10: "that's funny, leave it in"): Aquarius still splashes its caster for 1 until the move reaches Level 5 (`SummonBehavior.splashesCaster`, `self_damage` default now 0). No other move hurts its caster: `LedgerTests.attack` asserts it for every move test, `Step211RulesTest` checks no other move has `self_damage`.
7. **Move levels instead of stars** (Evan, Dec 10): `Mastery` now has Levels 1-5 on the character XP curve (level^3 / xp_divisor x `USE_SCALE`): Lv 2 128 uses, Lv 3 432, Lv 4 1024, Lv 5 2000. Each level above 1: -1 Mana (never below half), +5% damage. Moves grow at Level 2 (`MoveGrowth.GROW_AT`). HUD shows "Lv3" bottom-left of a slot (state key `lvl<n>`), Techniques cards show "Lv n". Saves unchanged (uses still stored).

## Next
- CI green, check bench screenshots, open PR, merge card (needs Evan's yes), numbered recommendations with a pick.
