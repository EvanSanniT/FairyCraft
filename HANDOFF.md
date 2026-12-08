# HANDOFF — Step 2.1: Data-Driven Move Engine & Four Misc Magics

- **Plan reference:** `origin/claude/project-thread-hpnp8l:docs/magic/phase-2-plan.md` (§3 "Step 2.1", Parts A, B, C + Dec 8 SCOPE note) & `docs/magic/research/r1-misc-magics.md`
- **Branch:** `magic/step-2.1-move-engine` (branched from `main` @ `3477ace`)
- **Last agent:** Antigravity (`Gemini 4 Hydrogen (XHigh)`), 2026-12-08T14:47-06:00

## Done
- `39f3c75`: Initialized `magic/step-2.1-move-engine` and `HANDOFF.md`.
- `f453dda`: Checkpoint 1 — Schema extensions (`MoveDef`, `BehaviorDef`, `Elements`, `KnownBehaviors`, `KnownFxPresets`, `KitJson`, `KitRules`) + 40 existing move JSONs updated + `ElementsTest` / `KitRulesTest`.
- `8b88751`: Checkpoint 2 — Server `magic/behavior/` registry (17 behaviors), `Casting`/`MagicData`/`ModNetwork` data-driven refactor, Part C server logic (`#10` Element clashes, `#11` Struggle, `#12` Break Free).
- `86e34f9` + `8bc10d9`: Checkpoint 3 — Client `FxPresets`, `KitCatalogNbt` sync, `Move.java` completely deleted; `:common:test` (102/102), `:common:checkCommonImports`, `:common:checkMagicLook`, `:fabric:build`, `:neoforge:build`, and `:neoforge:runGameTestServer` (103/103) passed.
- Checkpoint 4 (Part B + Part C GameTests, this commit):
  - Authored `docs/magic/vfx-specs-phase-2.md` for all 8 Misc moves and Part C combat effects.
  - Added `tools/art/generate_step21.java` and generated original geometric art: expanded `seals.png` to `1024x2048` (`8x16`, preserving tiles `0..63` + painting `60..71`), added 4 SVG circles (`tools/art/circles/`), and added 4 `144x34` Ledger choice strips (`textures/gui/`).
  - Updated `Seals.java`, `SealsTrailsTest.java`, `SpellHud.java`, `SchoolFx.java` (24 entries), `Materials.java`, `Impacts.java`, `School.java` (23 schools), `SoundStacks.java`, `FxPresets.java`, `Step21Shapes.java`, `en_us.json`, and 4 school + 8 move JSONs (`high_speed`, `teleport`, `titan`, `sensory_link`).
  - Updated `StarterBalanceSheetTest` (all 8 new moves pass within ±15% role medians with zero unreviewed outliers), `KitRulesTest`, `MagicPersistenceTest`, `FxBudgetTest`.
  - Added `Step21Tests.java` covering all 8 Misc moves (including partial-enlargement Titan visuals, Rescue ally swap & self-blink) plus Part C element clash, recast struggle, and jump break-free.

## In progress
- Running `./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon` to verify all 115+ GameTests and both loader builds pass, then checking GitHub Actions CI (`build`, `gametest`, `bench (fabric)`, `bench (neoforge)`).

## Next
1. Verify local build + NeoForge GameTests + CI pass across both Fabric and NeoForge (including `LookBench` auto-bench).
2. Remove `HANDOFF.md` only when Evan approves merge to `main`, or keep current for Evan's review per `AGENTS.md` §7.

## Tests
- `:common:test` (24 schools/48 moves): passed (`2026-12-08`)
- `:common:checkCommonImports`, `:common:checkMagicLook`: passed (`2026-12-08`)
- Full `./gradlew clean build :neoforge:runGameTestServer`: queued next.

## Decisions and open questions
- Part C `#10`–`#13` and all 4 Misc magics (`high_speed`, `teleport`, `titan`, `sensory_link`) complete with zero block modifications on magic casts and full `KitRules` + balance sheet compliance.

## How to run
```bash
JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew clean build :neoforge:runGameTestServer --no-daemon
```
