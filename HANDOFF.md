# HANDOFF: Step 2.2, power scale (ships in 0.8.8)

Status: **in progress**. Branched from `main @ 7e77928`.
Last agent: Antigravity (`2026-12-08T19:45-06:00`).

## Done (Checkpoint 1)
- Added `data/arcaneguilds/magic/power.json` (`mage_max_health: 100`, `monster_bonus: 10.0`, `mob_damage_taken: 0.5`, `fist_bonus_vs_players: 4.0`, `fist_monster_bonus: 4.0`, `max_mana: 100`) & `data/arcaneguilds/tags/entity_type/bosses.json` (`wither`, `ender_dragon`, `warden`, `elder_guardian`).
- Created `PowerConfig.java` & `Power.java`; wired datapack reload & classpath bundled loading + network catalog sync (`MagicKits`, `KitCatalogNbt`, `ClientPayloads`).
- Wired `Power.syncAttributes` (`mage_max_health` modifier, heal to full only on first application, removed on `/ledger reset`) in `CommonEvents`, `ArcaneGuilds` (`respawn`, `change_dimension`), `ModNetwork` (`bind`, `claim`, reload), and `ModCommands`.
- Wired `Power.damageFor` / `applyMonsterBonus` / `scaleIncoming` in `Casting` (`hitRaw`, `punch`, `PracticeArena` 1000-HP dummy); clashes keep using pre-monster `effectiveDamage`.
- Bumped `MagicData.SCHEMA = 3` (`clashes_won` lifetime counter, `unbind()`, `maxMana()` reads `PowerConfig`, schema 2 -> 3 migration test in `MagicPersistenceTest`).
- Implemented server `Casting.breakFreePress` (3 jump presses within 20 ticks -> cracks 1 & 2 -> break free on 3rd) + `hitFx` final damage/bonus payload + `"clash_won"` award/packet.
- Added `PowerTest.java`; `:common:test`, `:common:checkCommonImports`, `:common:checkMagicLook` pass.

## In progress / Next (Checkpoint 2)
1. Rescale all 48 move JSONs (`starters` non-zero effective damage `10..14`, `cost` `8..10`; pool moves scaled to `12` / `8..10`; `0`-damage defensive moves stay `0`), update `StarterBalanceSheetTest` targets + add JUnit range check (`10..14` dmg, `8..10` cost).
2. Implement Part B client extras:
   - HUD health display (`HP 86 / 100` on `ClientEvents` side panel).
   - Floating damage numbers (`CastFx` + `/fc damagenumbers on|off` + lang keys + `FxBudget` caps).
   - Break-free trap crack particles/sound on `"breakfree_crack"` (`LedgerEffects` / `ImpactFx` / `SoundStacks`).
   - `"Clash won!"` callout on `LabelStack` (`CastFx`).
   - `MagicChoiceScreen` Tell/Move/Result hover card next to hovered move rows (measured, no drop shadow) + `AutoBench` GUI scale 2, 3, 4 captures.
3. Update `Step21Tests` (3-tap mash + 2-press no-break-free test), update `LedgerTests`/`BehaviourTests` assertions for rescaled costs/damages, add `Step22Tests` (all 8 tests from `HANDOFF.md`), verify `./gradlew clean build :neoforge:runGameTestServer --no-daemon` + CI green.

## How to run
```bash
JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon
```
