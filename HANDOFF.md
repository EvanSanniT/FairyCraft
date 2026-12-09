# HANDOFF — Step 2.2: power scale + Part B combat feel extras

- **Step:** Phase 2, Step 2.2 (`power scale`, ships in 0.8.8) on branch `magic/step-2.2-power-scale`
- **Last agent:** Antigravity — 2026-12-08 (Checkpoint 2: move rescale, HUD HP, Part B client UI/VFX, updated NeoForge GameTests & `Step22Tests`)

## Done
- **Checkpoint 1 (`093e88f`):**
  - Reloadable `data/arcaneguilds/magic/power.json`, `tags/entity_type/bosses.json`, `PowerConfig`, `Power`, `PowerTest`, synced via `KitCatalogNbt`/`ClientPayloads`.
  - `MagicData` `SCHEMA = 3` + `"clashes_won"` CODEC + schema 2 -> 3 migration test in `MagicPersistenceTest`.
  - Permanent `arcaneguilds:mage_max_health` `AttributeModifier` synced on login/respawn/dim-change/bind/claim/reload, removed by `/ledger reset <player>` (`ModCommands`).
  - `Casting`: spell & fist `monster_bonus`, `mob_damage_taken` halving, `"hit"` fx damage payload, 3-press 20-tick `breakFreePress`, `"clash_won"` fx + `recordClashWin()`, `PracticeArena` dummy `MAX_HEALTH = 1000.0`.
- **Checkpoint 2 (unverified on GameTest yet — committing before full clean build + GameTest run):**
  - Rescaled all 48 move JSONs (`cost` 8..10, non-zero effective damage 10..14, `0` defensive kept) + updated `StarterBalanceSheetTest` assertions and `Hits(100HP)`.
  - `ClientEvents`: side panel displays numeric `HP <cur> / <max>` and health bar alongside Ethernano without hiding vanilla hearts.
  - Floating damage numbers (`CastFx` via `LabelStack`, school-colored or larger/gold on monster bonus, `/fc damagenumbers on|off` persisted in `config/fairycraft-no-damage-numbers`), `"Clash won!"` callout, and `breakfree_crack` visual/audio (`ImpactFx`, `SoundStacks`, `LedgerEffects`, `en_us.json`).
  - `MagicChoiceScreen` & `AutoBench`: replaced bottom inline art strip with measured non-clipping Tell/Move/Result hover card rendered after `children()` without drop shadows; added GUI scale 2, 3, and 4 hover captures to `AutoBench`.
  - Updated `BehaviourTests`, `Step21Tests` (3-tap break-free), `LedgerTests` for new scale + added `Step22Tests`.

## In progress
- Running clean multiloader build, NeoForge GameTests, and checking GitHub Actions CI (`build`, `gametest`, `bench`).

## Next
1. Run `./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon` and fix any test/compile issues.
2. Push final verified checkpoint and verify GitHub Actions CI passes across `build`, `gametest`, `bench (fabric)`, `bench (neoforge)`.
3. Inspect `AutoBench` screenshots (including `ledger-scale{2,3,4}-hover.png`) if local bench is run or via CI artifacts, then report to Evan.

## Tests
- Checkpoint 1: `./gradlew :common:test :common:checkCommonImports :common:checkMagicLook --no-daemon` passed (`PowerTest`, `MagicPersistenceTest`, etc.).
- Pre-Checkpoint-2 common: `./gradlew clean :common:test :common:checkCommonImports :common:checkMagicLook --no-daemon` passed (including rescaled `StarterBalanceSheetTest` with 48 moves).
- Full build & `:neoforge:runGameTestServer`: pending run right after this commit.

## How to run
```bash
JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" \
  ./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon
```
