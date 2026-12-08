# HANDOFF — Step 2.1: Data-Driven Move Engine & Four Misc Magics

- **Plan reference:** `origin/claude/project-thread-hpnp8l:docs/magic/phase-2-plan.md` (§3 "Step 2.1", Parts A, B, C + Dec 8 SCOPE note) & `docs/magic/research/r1-misc-magics.md`
- **Branch:** `magic/step-2.1-move-engine` (branched from `main` @ `3477ace`)
- **Last agent:** Antigravity (`Gemini 4 Hydrogen (XHigh)`), 2026-12-08T14:30-06:00

## Done
- `39f3c75`: Initialized `magic/step-2.1-move-engine` and `HANDOFF.md`.
- `f453dda`: Checkpoint 1 — Schema extensions (`MoveDef`, `BehaviorDef`, `Elements`, `KnownBehaviors`, `KnownFxPresets`, `KitJson`, `KitRules`) + all 40 existing move JSONs updated + `ElementsTest` / `KitRulesTest`.
- Checkpoint 2 (pending commit):
  - Created `com.arcaneguilds.magic.behavior.*`: `BehaviorRegistry`, `BehaviorMath`, `BehaviorContext`, `SpellBehavior`, plus all 17 reusable behavior handlers (`Projectile`, `Hitscan`, `Strike`, `Cone`, `Lane`, `Burst`, `DelayedBurst`, `Rain`, `Wall`, `Shield`, `Aura`, `Form`, `Bind`, `Dash`, `Blink`, `Summon`, `Finisher`).
  - Added bundled classpath loader & client catalog holder in `MagicKits.java`.
  - Refactored `Casting.java`, `MagicData.java`, `CastTargets.java`, `ModNetwork.java`, and `Wings.java` to dispatch exclusively through `MoveDef` + `BehaviorRegistry` + data parameters.
  - Implemented Part C combat mechanics in `Casting` & `ModNetwork`: `#10` Element advantage clashes (`Elements.resolveClash`), `#11` 10-tick head-on Clash Struggles with recast power boost + `"struggle"` FX phase, `#12` trap `breakFree(ServerPlayer)` (15 Ethernano, 2s cooldown, stops holds, `"breakfree"` fx burst).
  - Added `BehaviorMathTest.java`; `:common:test` (102/102), `:common:checkCommonImports`, `:common:checkMagicLook` pass.

## In progress
- Running `./gradlew clean :neoforge:runGameTestServer --no-daemon` to verify all 103 baseline NeoForge GameTests pass on the new server behavior engine.

## Next
1. **Part A — Client preset registry, `Move.java` removal, & jump Break-Free input:**
   - Sync `KitCatalog` on login & `/reload` via `ModNetwork.CatalogSync` -> `ClientPayloads`.
   - Extract FX presets (`FxPresets.java`), wire `LedgerEffects`, `MagicFx`, `ImpactFx`, `CastFx`, `PlayerFormLayer`, `SoundStacks`, `SpellHud`, `MagicChoiceScreen`, `LookBench`, `AutoBench`, and `PracticeArena` strictly to `MoveDef` / `KitCatalog` + send `break_free` on jump when pinned.
   - Decouple `School.java` from `Move`, preserve explicit `ModRegistry.FOCI` list for 0.8.x save compatibility, and delete `Move.java`.
2. **Part B — Four Misc Magics (`high_speed`, `teleport`, `titan`, `sensory_link`):**
   - Author VFX spec rows (`docs/magic/vfx-specs-phase-2.md`), 4 school JSONs, 8 move JSONs, SVG circles, `seals.png` extensions + Ledger strips, `en_us.json`, sound stacks, FX presets, balance sheet + Practice Arena updates, and GameTests for all 8 moves + Part C combat mechanics.
3. **Final verification:** `./gradlew clean build :neoforge:runGameTestServer --no-daemon` + CI green on both loaders (`build`, `gametest`, `bench (fabric)`, `bench (neoforge)`).

## Tests
- `:common:test`: 102/102 passed (`2026-12-08`)
- `:common:checkCommonImports`: passed (`2026-12-08`)
- `:common:checkMagicLook`: passed (`2026-12-08`)
- `:neoforge:runGameTestServer`: queued next.

## Decisions and open questions
- Part C combat mechanics (Elements, Struggle, Break Free) are live on server; client `"break_free"` jump trigger + `"struggle"`/`"breakfree"` FX rendering arrive in Checkpoint 3.

## How to run
```bash
JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew clean build :neoforge:runGameTestServer --no-daemon
```
