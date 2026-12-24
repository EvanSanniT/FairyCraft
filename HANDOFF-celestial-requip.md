# Handoff: Celestial, Requip and transformation magic like the show

Last agent: Gemini, 2026-12-24. Branch: `claude/project-thread-ndylkl` (no pull request yet).
`HANDOFF.md` in this folder belongs to other work (Fiore Living). Leave it alone. Delete THIS file before the merge.

## What Evan asked for (Dec 24)
- The Celestial spirits "look terrible": make them look like the show, and make Celestial magic work like the show. Same for Requip.
- The one sword, gun or key a holder mage uses should be upgradable (faster, more defense, more damage).
- "Yes that's perfect" to the preview pictures and to this plan: every sword, gun, card and key upgrades without limit, leaning faster, stronger or tougher, switchable at any time.
- "Maybe you can redo transformation magic too": Beast Soul, Satan Soul and Animal Soul the same way, as a SECOND pull request after this one.

## State
**Part 1 is ready for Claude's review and Evan's merge decision.**
- Both loaders build cleanly (`:common:jar`, `:fabric:remapJar`, `:neoforge:build`).
- Unit tests pass: `CelestialRequipRulesTest`, `Step214RulesTest`, `FairFightsRulesTest`, `AnswerSpellsTest`, `GuidebookTest`.
- **All 715/715 NeoForge GameTests pass** (including updated `SpellEquipmentTests` and 5 new `CelestialRequipTests`).
- Real-client visual bench (`FC_BENCH_CELESTIAL_REQUIP=1 ./gradlew :neoforge:runBenchClient`) ran at 57 FPS on Apple M5 GL 4.1 Metal and captured all 42 spirits, all 20 Requip armours (front & back), the Requip swap flash, and all 12 Star Dress outfits (front & back). Contact sheets saved in `docs/magic/media/celestial-requip/`:
  - `spirits-after.jpg` (all 42 spirits; compare with "before" `magic/spirits/spirits-v2.jpg`)
  - `requip-front.jpg`, `requip-back.jpg` (all 20 armours + Heaven's Wheel circling swords + swap flash)
  - `stardress-front.jpg`, `stardress-back.jpg` (all 12 Star Dress outfits)
- Balance table (`BALANCE_TABLE="50:3,100:3,50:5" ./gradlew :common:test --tests '*BalanceTableTest'`) ran cleanly:
  - `celestial_spirit`: L50 P3 **53.7%** | L100 P3 **66.8%** (top school; `demon v celestial_spirit` 10%) | L50 P5 **53.7%**
  - `sword_magic` (Requip): L50 P3 **48.1%** | L100 P3 **46.7%** | L50 P5 **47.8%**
  - Flagged for review: `celestial_spirit` spikes at L100 P3 (`star_dress_*.json` gives `damage: 0.3, speed: 0.12`). No global nerfs applied.

### Visual fixes made after inspecting real-client screenshots
1. `spirits-0` showed power-up auras instead of Leo/Aries/Aquarius/Gemini/Capricorn/Taurus/Cancer/Virgo because `LookBench.show(...)` clears `spiritPage` on scene entry. Moved `LookScenes.spiritPage = p` after `LookBench.show(...)` in both `AutoBench` loops and verified clean re-capture.
2. Heaven's Wheel's 8 floating steel blades were pointed forward (foreshortened from the front). Re-oriented them radially outward around a wider halo (`radius = 1.38`, `back = 0.72`) and verified crisp silhouettes from both front and back.
3. Added `FAIRYCRAFT_BENCH_ONLY` filtering inside `FC_BENCH_CELESTIAL_REQUIP=1` for fast re-captures, and multi-player `Map<Integer, String>` support in `StarDressFx.bench` (`clearBench()` called in `LookScenes.removeFormers()`).

### Not tested live in client
- `PlayerMenuScreen.itemPage` and Arsenal shelf hover spirit previews at small/large window sizes (compiled & logic reviewed, not captured in AutoBench).
- Leaping spirit cameo mid-jump in first person, Black Wing mid-sprint feather trail, and quick-draw gun/card in hand mid-cast (tested on server side via GameTests for armour flash / quick-draw; not screenshot-captured in client).
- `WikiTest.everySpellOnTheWikiMatchesTheGame` fails locally only because `/usr/bin/python3` is blocked by the macOS Xcode license prompt (exit 69) and CommandLineTools Python is 3.9 vs `build_wiki.py`'s Python 3.12 f-string syntax; CI runs it on Linux.

## Done
1. **Bodies.** `tools/art/voxel/` draws 42 spirits, 20 Requip armours with weapons and 12 Star Dress outfits. `python3 build.py` (run inside that folder) exports `assets/arcaneguilds/voxel/**.json`, `textures/entity/voxel/**.png` and the 24x24 `textures/gui/requip/*.png`. Never hand-edit those outputs. The approved pictures are in the project files, `magic/celestial-requip/`.
2. **Drawing.** `client/VoxelModel` (loader; now reloaded in `ClientEvents` resource reload), `SpiritFx` (poses, strikes; `flush()` is called in `LedgerEffects.drawWorld` before `canvas.end()`), `RequipWorn` (armour or Star Dress on the player, first-person arm, menu previews), `StarDressFx`. `WeaponFx` skips its own weapon when the armour brings one.
3. **Leaping spirits.** `CompanionFx.cameo/cameos`: a key or gate spell brings the real spirit out of a gold gate beside the mage; it leaps or casts, then goes. If that spirit is already out as a companion, or the mage wears its Star Dress, no second one appears. The old emblem shapes in `CelestialKeyShapes` are gone.
4. **Celestial rules** (`SpiritCompanions`): `perform` (the spirit that is out does its own key's spell), `team` (two spirits strike together every 14 s; Wool Typhoon = Aries + Taurus, Sandstorm Axe Aldebaran = Taurus + Scorpio), `rescue` (Horologium comes on his own below 30% health, against monsters only, once per 5 minutes).
5. **Star Dress** (`StarDress`, `powerups/star_dress_<sign>.json`): V, from Prestige III, needs the sign's gold key and its Zodiac Isles star mark. The drawn key picks the sign. It puts the spirit's spells on the bar.
6. **Requip mid-fight** (`Armour.flash`, `ItemKits.quickDraw`): spells of owned items can sit in any loadout; casting one puts that armour on for the cast plus 50 ticks, with its bonuses, then the previous one returns. Fixed `Casting.guarded` early returns (`lesson`) via `finishGuard` so `ItemUpgrades.taken` and `PowerUps.mods(p).damageTaken()` always run.
7. **Missing show behaviours added.** Heaven's Wheel circling steel blades (8, or 4 on reduced motion) and Black Wing dark-feather dash trail in `RequipFx` (and `!GearLook.requips().isEmpty()` guard in `LedgerEffects.drawWorld`), timed `weapon_draw` packets for quick-drawn guns/cards (`WeaponArts.quickDrawEffect`, `WeaponFx`, `Casting`), and 24x24 Requip icons + hovered 3D spirit previews on the Arsenal shelf (`PlayerMenuScreen`).
8. **Upgrades** (`ItemUpgrades`): level and way per item, paid with Lacrima Shards and Jewel. Full strength against monsters, 0.3% a level against players, off in `/duel fair`. Menu page: `PlayerMenuScreen.itemPage` (click an item on the Arsenal shelf).
9. **Tests.** Updated `SpellEquipmentTests` for the Dec 24 quick-draw/armour-flash rule (still blocks unowned items and losing ownership mid-wind-up). Added `CelestialRequipRulesTest` (unit tests for `ItemUpgrades`, `StarDress`, `quickDraw`) and `CelestialRequipTests` (5 GameTests: armour flash return, upgrade payment + lean swap, Star Dress locked without star mark, Horologium rescue, Aries+Taurus team attack). All 715 GameTests pass.
10. **Docs.** Added `docs/magic/celestial-requip.md`, updated `common/src/main/resources/assets/arcaneguilds/guidebook/en_us.json` and `tools/wiki/build_wiki.py`.

## Next, in this order
1. **STOP here for Claude's review and Evan's approval** of the Part 1 PR (`claude/project-thread-ndylkl` -> `main`). Delete `HANDOFF-celestial-requip.md` right before merging.
2. Second pull request (do NOT start until Part 1 is merged): Beast Soul, Satan Soul and Animal Soul with the same voxel kit (`FullFormShapes`, `MoveShapes`, `PlayerFormLayer.Attachment` and `FormAura` draw them now). Show Evan pictures before building it in.

## Rules that are easy to miss
- Evan or Brad must say yes before any merge, tag, release or push to main. No release until Evan asks for one.
- Original assets only. Canon move names only; any new name needs Evan's OK first.
- Growth has no caps. No global nerfs. Slayers and Titan still beat Celestial Spirit, but not hopelessly (`FairFightsRulesTest`, `AnswerSpellsTest`).
- Holds reach 16 blocks at most, slows go through `SlowBreak.slow`, magic never changes terrain, `common` has no loader imports.
- Slayer schools use particles; every other school keeps its cel-shaded shapes.

## How to run
- `./gradlew :common:compileJava`, `./gradlew :common:test`, `./gradlew :neoforge:runGameTestServer`
- Art sheet: `cd tools/art/voxel && python3 build.py sheet.png leo,taurus 300,330,6 4`
