# HANDOFF: step 2.12 form and move-level polish

Branch: `magic/step-2.12-form-level-polish` (from main 227f5ed). Agent: Claude. Evan picked all five 2.11 recommendations.

## Built
1. **Beast Soul fur**: new `Materials.BEAST_SOUL` (warm tawny) used by `KitShapes.beastSoulBody/beastSoulArm`, a chest collar of fur so it reads from the front, and bone-over-brown horns (`MoveShapes.demonHorns` material overload).
2. **HUD title**: in any full form the side HUD title shows `FormSlots.shortName` ("Satan Soul", "Beast Soul"; behavior `hud_name` overrides).
3. **Level-up flash**: `SpellHud.levelledUp` + `levelFlash`: gold pulsing ring and a rising "LEVEL UP" tag for 2 s when the same move in a slot gains a level. Drawn after the Mana bar and form frame so neither covers it.
4. **Next-level preview**: `Mastery.nextLevelGain` in the Techniques tooltip, e.g. "(80 → 70 Mana, +5% damage)".
5. **Second full-form spells** (names approved by Evan on a card): `demon_blast.json` (Satan Soul, canon; dark burst around the caster) and `beast_soul_charge.json` (Beast Soul, original; charging tackle). Evan (Dec 10): each full form should eventually hold 4 spells of its own. `LoadoutRules.known` orders a form's spells by slot then id.

6. **CI fix (guilds test only)**: `BellwakeTests.soloPilotAndWard` failed now and then ("Meet the pilot" / "Solo warden should spawn" with phase "field" and no death): the far island chunk loads slower than the test server ticks, so the actor isn't visible yet. The test now waits (`waitFor`, up to 400 ticks each) for the pilot and the warden instead of fixed 20/50 tick delays; timeout 425 -> 1100. Bellwake code unchanged (a spawn guard was tried and reverted).

## Tests
- JUnit `Step212HudTest`, `Step211RulesTest.eachFullFormNowHasTwoSpellsInOrder`; counts 96 -> 98, form-only 2 -> 4.
- Bench: `loadout-hud-fs` shows Evil Spark at Lv 3 with the level-up flash, Demon Blast in slot 2, and "Satan Soul" as the HUD title; `forms-crowd` shows the new fur.

## Next
- CI green, check screenshots, PR, merge card (needs Evan's yes), numbered recommendations with a pick.
