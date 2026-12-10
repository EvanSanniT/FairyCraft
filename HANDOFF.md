# HANDOFF: step 2.13 full-form kits

Branch: `magic/step-2.13-full-form-kits` (from main 269af1b, after the 0.8.7 release). Agent: Claude. Evan picked 1, 2, 3, 5 of the 2.12 ideas (4 = the 0.8.7 release, done).

## Built
1. **Full-form spells 3 and 4** (names approved by Evan on a card): Satan Soul gets Darkness Wave (wide piercing dark lane, slows) and Demon Grip (bind that holds one foe); Beast Soul gets Beast Soul: Roar (burst around you, Slowness + Weakness) and Iron Hide (Resistance II for 6 s, small push). Each full form now has 4 spells of its own (`LoadoutRules.formSpells`, `FULL_FORM_SPELLS = 4`), which fill its unsaved bar.
2. **Beast Soul look pass 2**: bigger mantle tufts and shoulder ruffs, bigger chest collar, pale `Materials.BONE` horns.
3. **Level-up chime**: `SpellHud.levelChime` (amethyst + note-block chime, pitch rising with level, a level-up sound at Level 5), own screen only.
4. **Forms tab**: under each full form, four chips show its own spells, empty ones marked "Coming"; hover says it only casts in that form.

## Tests
- JUnit `Step211RulesTest.eachFullFormHoldsFourSpellsOfItsOwn`; `Step29RulesTest` expectations; counts 98 -> 102, form-only 4 -> 8.
- GameTest `Step211Tests.ironHideHardensBeastSoul` (batch step213).
- Bench: `loadout-hud-fs` shows the four Satan Soul spells; `forms-crowd` shows the Beast Soul look.

## Next
- CI green, check screenshots, PR, merge card (needs Evan's yes), numbered recommendations with a pick.
