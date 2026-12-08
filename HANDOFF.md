# HANDOFF — Step 2.1: Data-Driven Move Engine & Four Misc Magics

- **Plan reference:** `origin/claude/project-thread-hpnp8l:docs/magic/phase-2-plan.md` (§3 "Step 2.1: the move engine, then four Misc magics", Parts A, B, C + SCOPE note Dec 8 2026) & `docs/magic/research/r1-misc-magics.md`
- **Branch:** `magic/step-2.1-move-engine` (branched from `main` @ `3477ace`)
- **Last agent:** Antigravity (`Gemini 4 Hydrogen (XHigh)`), 2026-12-08T14:25-06:00

## Done
- `39f3c75`: Initialized `magic/step-2.1-move-engine` and `HANDOFF.md`.
- Checkpoint 1 (pending commit):
  - Added `Elements.java` (element validation + symmetric ±25% clash window / +50% advantage matchup table), `BehaviorDef.java`, `KnownBehaviors.java`, `KnownFxPresets.java`.
  - Extended `MoveDef.java` (with `behavior`, expanded `fx` `preset`/`seal`/`pose`, `element`, `damageType`, `signature`, `inventoryFocus`), `KitJson.java`, and `KitRules.java` (enforcing known `behavior.type`, `fx.preset`, `element`, `damage_type`, and rainbow signature rule #13).
  - Updated all 40 existing move JSONs (`data/arcaneguilds/magic/moves/*.json`) with `behavior`, `fx.preset`, `fx.seal`, `element`, `damage_type`, and `inventory_focus` on Celestial keys.
  - Added `ElementsTest.java` and new engine/rainbow validation tests in `KitRulesTest.java`; verified `:common:test` (96/96), `:common:checkCommonImports`, `:common:checkMagicLook`.

## In progress
- Checkpoint 2: Build server `magic/behavior/` registry and port `Casting.java` family-by-family without changing starter behavior.

## Next
1. **Part A — Server behavior registry (`magic/behavior/`):**
   - Create `BehaviorRegistry`, `SpellBehavior`, `BehaviorContext` + reusable behavior handlers (`projectile`, `hitscan`, `strike`, `cone`, `lane`, `burst`, `delayed_burst`, `rain`, `wall`, `shield`, `aura`, `form`, `bind`, `dash`, `blink`, `summon`, `finisher`).
   - Add behavior math unit tests verifying every ID in `KnownBehaviors.ALL` is registered.
   - Refactor `Casting.java` to dispatch through `MoveDef` & `BehaviorRegistry` instead of `if (m == Move.X)` chains; verify `:neoforge:runGameTestServer` passes all 103 baseline GameTests.
2. **Part C — Four Combat Feel features:**
   - Element advantage (`Elements.resolveClash`) + head-on 10-tick clash struggles (`struggle` fx phase, 3-tick hit pause, seal flare, recast boosts) in `Casting.advanceShots`.
   - Jump break-free from traps (`15` Ethernano, `2 s` cooldown, `breakfree` fx burst, mobs can't break free, stops DoT holds).
3. **Part A — Client preset registry & `Move.java` removal:**
   - Build bundled + synced `KitCatalog` access for clients/JUnit, FX preset registry (`magic/client/`), decouple `School.java` from `Move`, delete `Move.java`, preserve `ModRegistry.FOCI` and 0.8.5 saves.
4. **Part B — Four Misc Magics (`high_speed`, `teleport`, `titan`, `sensory_link`):**
   - Write VFX spec rows (`docs/magic/vfx-specs-phase-2.md`), 4 school JSONs, 8 move JSONs, SVG circles, `seals.png` tiles + Ledger strips, `en_us.json`, sounds, presets, and GameTests.
5. **Final verification:** Full `./gradlew clean build :neoforge:runGameTestServer --no-daemon` + CI run across both loaders.

## Tests
- `:common:test`: 96/96 passed (`2026-12-08`)
- `:common:checkCommonImports`: passed (`2026-12-08`)
- `:common:checkMagicLook`: passed (`2026-12-08`)
- NeoForge GameTests: baseline `103/103` from `3477ace` (re-running after Checkpoint 2 server refactor).

## Decisions and open questions
- Followed Evan's Dec 8 SCOPE update: Phase 2 implements ONLY the magic system (no quests/trials/NPCs/content); Step 2.1 scope itself is unchanged.
- `KnownBehaviors` and `KnownFxPresets` live in `common/.../magic/kit/` without client imports so `KitRules` validates on dedicated servers, integrated clients, and JUnit cleanly.

## How to run
```bash
JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew clean build :neoforge:runGameTestServer --no-daemon
```
