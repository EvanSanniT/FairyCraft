# HANDOFF — Step 2.1: Data-Driven Move Engine & Four Misc Magics

- **Plan reference:** `origin/claude/project-thread-hpnp8l:docs/magic/phase-2-plan.md` (§3 "Step 2.1", Parts A, B, C + Dec 8 SCOPE note) & `docs/magic/research/r1-misc-magics.md`
- **Branch:** `magic/step-2.1-move-engine` (branched from `main` @ `3477ace`)
- **Last agent:** Antigravity (`Gemini 4 Hydrogen (XHigh)`), 2026-12-08T14:40-06:00

## Done
- `39f3c75`: Initialized `magic/step-2.1-move-engine` and `HANDOFF.md`.
- `f453dda`: Checkpoint 1 — Schema extensions (`MoveDef`, `BehaviorDef`, `Elements`, `KnownBehaviors`, `KnownFxPresets`, `KitJson`, `KitRules`) + all 40 existing move JSONs updated + `ElementsTest` / `KitRulesTest`.
- `8b88751`: Checkpoint 2 — Server `magic/behavior/` registry (17 behaviors), `Casting`/`MagicData`/`ModNetwork` data-driven refactor, Part C server logic (`#10` Element clashes, `#11` Struggle, `#12` Break Free), `BehaviorMathTest`; `:common:test` (102/102) & `:neoforge:runGameTestServer` (103/103) passed.
- Checkpoint 3 (this commit):
  - Added `KitCatalogNbt.java` and `ModNetwork` catalog sync packet on login & datapack reload.
  - Added `FxPresets.java` separating all 40 move visual timelines/renderers/poses from server enums.
  - Ported all client classes (`LedgerEffects`, `MagicFx`, `ImpactFx`, `CastFx`, `SoundStacks`, `BenchTimeline`, `PlayerFormLayer`, `WingsClient`, `SpellHud`, `ClientEvents`, `MagicChoiceScreen`, `LookBench`, `LookScenes`, `AutoBench`) and shared classes (`School`, `MagicKits`, `MagicData`, `ModRegistry`, `CastTargets`, `PracticeArena`, `CommonEvents`) + tests (`BenchTimelineTest`, `MagicPersistenceTest`, `StarterBalanceSheetTest`, `ServerTests`, `LedgerTests`, `BehaviourTests`) off `Move.java`.
  - Wired client jump `break_free` input when pinned + `"breakfree"` and `"struggle"` FX/sound layers.
  - Deleted `common/src/main/java/com/arcaneguilds/magic/Move.java` (Part A move engine decoupling complete).

## In progress
- Running `./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon` to verify Checkpoint 3 compiles cleanly on both loaders and passes all tests with `Move.java` deleted.

## Next
1. **Part B — Four Misc Magics (`high_speed`, `teleport`, `titan`, `sensory_link`):**
   - Author VFX spec rows (`docs/magic/vfx-specs-phase-2.md`), extend `seals.png` (`1024x2048`) + `Seals.java`/`SpellHud.java`/`SchoolFx.java`, generate 4 SVG circles (`tools/art/circles/`) + 4 `144x34` Ledger strips (`textures/gui/`), add 4 school JSONs, 8 move JSONs, FX presets, sound stacks, lang keys, balance sheet / Practice Arena updates.
2. **Part B + Part C GameTests & JUnit Tests:**
   - GameTests for all 8 new Misc moves + `#10` element advantage clash + `#11` head-on clash struggle + `#12` jump break-free.
3. **Final verification:** `./gradlew clean build :neoforge:runGameTestServer --no-daemon` + GitHub Actions CI green on both loaders (`build`, `gametest`, `bench (fabric)`, `bench (neoforge)`).

## Tests
- Prior checkpoint (`8b88751`): `:common:test` 102/102, `:common:checkCommonImports` ✓, `:common:checkMagicLook` ✓, `:neoforge:runGameTestServer` 103/103.
- Current Checkpoint 3: queued immediately after push.

## Decisions and open questions
- Explicit `ModRegistry.FOCUS_IDS` preserves all 0.8.x item registrations without `Move.java`.

## How to run
```bash
JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew clean build :neoforge:runGameTestServer --no-daemon
```
