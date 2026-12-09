# HANDOFF — Step 2.2: power scale + Part B combat feel extras

- **Step:** Phase 2, Step 2.2 (`power scale`, ships in 0.8.8) on branch `magic/step-2.2-power-scale`
- **Last agent:** Antigravity — 2026-12-08 (Checkpoint 4: HUD box width & Ledger hover-card effective damage fixes after visual inspection)

## Done
- **Part A (Power Scale):**
  - Reloadable `data/arcaneguilds/magic/power.json`, `tags/entity_type/bosses.json`, `PowerConfig`, `Power`, `PowerTest`, synced via `KitCatalogNbt`/`ClientPayloads`.
  - Permanent `arcaneguilds:mage_max_health` `AttributeModifier` synced on login/respawn/dim-change/bind/claim/reload, removed on reset (`/ledger reset <player>`).
  - Spell & fist `monster_bonus`, `mob_damage_taken` halving for mages (`Mob` attackers only; PvP/fall/fire/void stay full), weapon separation, Practice Dummy `1000` HP.
  - Rescaled all 48 move JSONs (`cost` 8..10, non-zero effective damage 10..14, `0` defensive kept) + `StarterBalanceSheetTest` assertions and `Hits(100HP)`.
  - Fixed `LaneBehavior` + `Casting.queueShot` sharing `castHits` so follow-up gusts respect `max_targets` even when target #1 dies on initial hit.
  - Side HUD displays numeric `HP <cur> / <max>` and health bar alongside Ethernano while keeping vanilla hearts visible; panel width measures all lines including school title and `Lv/Power/Jewel`.
- **Part B (Combat Feel Extras):**
  - Floating damage numbers via `CastFx` & `LabelStack` (school-colored or larger/gold on monster bonus, attacker screen only, `/fc damagenumbers on|off` persisted in `config/fairycraft-no-damage-numbers`).
  - 3-tap jump break-free (`20` tick mash window) with `breakfree_crack` shard burst & sound on presses 1 and 2 (`SoundStacks`, `ImpactFx`, `LedgerEffects`).
  - `"Clash won!"` callout on winner's screen (`CastFx`, `en_us.json`) + `MagicData` `SCHEMA = 3` (`clashes_won`) with migration test.
  - Replaced bottom inline Ledger art strip with measured non-clipping Tell/Move/Result hover card rendered after `children()` without drop shadows, showing effective damage breakdown (`12 dmg (4x3)`, etc.); added GUI scale 2, 3, and 4 hover captures to `AutoBench`.

## In progress
- Running final clean verification (`build`, checks, JUnit, `:neoforge:runGameTestServer`, `:fabric:runBenchClient`) and verifying GitHub Actions CI (`build`, `gametest`, `bench (fabric)`, `bench (neoforge)`).

## Tests
- Pending final run on `HEAD` right after this commit. (Prior run on `830d9dd`: clean build green, 106/106 JUnit passed, 123/123 NeoForge GameTests passed, `:fabric:runBenchClient` green with `budget.txt result=PASS`.)

## How to run
```bash
JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" \
  ./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon
```
