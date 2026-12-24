# Handoff: Celestial, Requip and transformation magic like the show

Last agent: Claude, 2026-12-24. Next agent: Gemini. Branch: `claude/project-thread-ndylkl` (no pull request yet).
`HANDOFF.md` in this folder belongs to other work (Fiore Living). Leave it alone. Delete THIS file before the merge.

## What Evan asked for (Dec 24)
- The Celestial spirits "look terrible": make them look like the show, and make Celestial magic work like the show. Same for Requip.
- The one sword, gun or key a holder mage uses should be upgradable (faster, more defense, more damage).
- "Yes that's perfect" to the preview pictures and to this plan: every sword, gun, card and key upgrades without limit, leaning faster, stronger or tougher, switchable at any time.
- "Maybe you can redo transformation magic too": Beast Soul, Satan Soul and Animal Soul the same way, as a SECOND pull request after this one.

## State
Compiles (`:common:compileJava`). Full `:common:test` run: 2 of 671 tests failed and 1 was skipped. The 2 failures were `Step214RulesTest` checks of the old item-spell rule; they are updated for the new rule and pass now.
**Not done: no GameTests, no Fabric or NeoForge module build, and nothing has been looked at in the game yet.** Expect visual fixes.

## Done
1. **Bodies.** `tools/art/voxel/` draws 42 spirits, 20 Requip armours with weapons and 12 Star Dress outfits. `python3 build.py` (run inside that folder) exports `assets/arcaneguilds/voxel/**.json`, `textures/entity/voxel/**.png` and the 24x24 `textures/gui/requip/*.png`. Never hand-edit those outputs. The approved pictures are in the project files, `magic/celestial-requip/`.
2. **Drawing.** `client/VoxelModel` (loader), `SpiritFx` (poses, strikes; `flush()` is called in `LedgerEffects.drawWorld` before `canvas.end()`), `RequipWorn` (armour or Star Dress on the player, first-person arm, menu previews), `StarDressFx`. `WeaponFx` skips its own weapon when the armour brings one.
3. **Leaping spirits.** `CompanionFx.cameo/cameos`: a key or gate spell brings the real spirit out of a gold gate beside the mage; it leaps or casts, then goes. If that spirit is already out as a companion, or the mage wears its Star Dress, no second one appears. The old emblem shapes in `CelestialKeyShapes` are gone.
4. **Celestial rules** (`SpiritCompanions`): `perform` (the spirit that is out does its own key's spell), `team` (two spirits strike together every 14 s; Wool Typhoon = Aries + Taurus, Sandstorm Axe Aldebaran = Taurus + Scorpio), `rescue` (Horologium comes on his own below 30% health, against monsters only, once per 5 minutes).
5. **Star Dress** (`StarDress`, `powerups/star_dress_<sign>.json`): V, from Prestige III, needs the sign's gold key and its Zodiac Isles star mark. The drawn key picks the sign. It puts the spirit's spells on the bar.
6. **Requip mid-fight** (`Armour.flash`, `ItemKits.quickDraw`): spells of owned items can sit in any loadout; casting one puts that armour on for the cast plus 50 ticks, with its bonuses, then the previous one returns. This also applies to guns, cards and keys, but only armour changes the look.
7. **Upgrades** (`ItemUpgrades`): level and way per item, paid with Lacrima Shards and Jewel. Full strength against monsters, 0.3% a level against players, off in `/duel fair`. Menu page: `PlayerMenuScreen.itemPage` (click an item on the Arsenal shelf).

## Next, in this order
1. Build both loaders and run the GameTests; fix what the new rules broke. Known weak spots:
   - `VoxelModel.reload()` is not called on a resource reload.
   - `Casting.guarded` has early returns that skip `ItemUpgrades.taken`, so a tougher item does nothing on those paths.
   - Star Dress was added to Celestial's power-ups, so re-check Prestige III and up in the balance table (`BALANCE_TABLE`), not only the unit tests.
2. Look at it in a real client and fix it: every spirit standing, walking and striking; leaping spirits in first and third person (they must not block the view); each armour worn and in first person; Star Dress; the item page at small and large window sizes.
3. Per-armour show behaviour that is still missing: for example Heaven's Wheel's swords circling the mage, Black Wing's dash, and drawn guns or cards showing in the hand for a quick-draw spell. A spirit picture for each key exists only on the item page.
4. Tests: unit tests for `ItemUpgrades`, `StarDress` and `quickDraw`; GameTests for the armour flash returning to the old armour, an upgrade taking its payment, Star Dress refusing without the star mark, the rescue and a team attack.
5. Docs: a page in `docs/magic/`, and the Guidebook and wiki pages on Celestial, Requip and items.
6. Before and after pictures from the game for Evan ("before" spirits: project files, `magic/spirits/spirits-v2.jpg`), then the pull request.
7. Second pull request: Beast Soul, Satan Soul and Animal Soul with the same voxel kit (`FullFormShapes`, `MoveShapes`, `PlayerFormLayer.Attachment` and `FormAura` draw them now). Show Evan pictures before building it in.

## Rules that are easy to miss
- Evan or Brad must say yes before any merge, tag, release or push to main. No release until Evan asks for one.
- Original assets only. Canon move names only; any new name needs Evan's OK first.
- Growth has no caps. No global nerfs. Slayers and Titan still beat Celestial Spirit, but not hopelessly (`FairFightsRulesTest`, `AnswerSpellsTest`).
- Holds reach 16 blocks at most, slows go through `SlowBreak.slow`, magic never changes terrain, `common` has no loader imports.
- Slayer schools use particles; every other school keeps its cel-shaded shapes.

## How to run
- `./gradlew :common:compileJava`, `./gradlew :common:test`, `./gradlew :neoforge:runGameTestServer`
- Art sheet: `cd tools/art/voxel && python3 build.py sheet.png leo,taurus 300,330,6 4`
