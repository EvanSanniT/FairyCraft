# HANDOFF — Step 2.1: Data-Driven Move Engine & Four Misc Magics

- **Plan reference:** `origin/claude/project-thread-hpnp8l:docs/magic/phase-2-plan.md` (§3 "Step 2.1", Parts A, B, C + Dec 8 SCOPE note) & `docs/magic/research/r1-misc-magics.md`
- **Branch:** `magic/step-2.1-move-engine` (branched from `main` @ `3477ace`)
- **Last agent:** Antigravity (`Gemini 4 Hydrogen (XHigh)`), 2026-12-08T14:49-06:00

## Done
- `39f3c75`: Initialized `magic/step-2.1-move-engine` and `HANDOFF.md`.
- `f453dda`: Checkpoint 1 — Schema extensions (`MoveDef`, `BehaviorDef`, `Elements`, `KnownBehaviors`, `KnownFxPresets`, `KitJson`, `KitRules`), `ElementsTest`, `KitRulesTest`, and updated all 40 existing move JSONs.
- `8b88751`: Checkpoint 2 — Server `magic/behavior/` registry (17 reusable behaviors), `Casting`/`MagicData`/`ModNetwork` data-driven refactor, Part C server logic (`#10` Element clashes, `#11` 10-tick Struggle + recast boost, `#12` Jump Break Free), `BehaviorMathTest`; 103/103 baseline GameTests passed.
- `86e34f9` + `8bc10d9`: Checkpoint 3 — Client `FxPresets.java`, `KitCatalogNbt` sync on login & reload, jump `break_free` client trigger, ported all common/client/test classes off `Move` enum, and **deleted `Move.java`**; `:common:test` (102/102), `:fabric:build`, `:neoforge:build`, and 103/103 baseline GameTests passed.
- `d1b674a` + `9b2df70`: Checkpoint 4 — Part B (4 Misc Magics: `high_speed`, `teleport`, `titan`, `sensory_link`) + Part C GameTests:
  - Authored `docs/magic/vfx-specs-phase-2.md` for all 8 Misc moves and Part C combat effects (`struggle`, `breakfree`).
  - Added `tools/art/generate_step21.java` and generated original geometric art: expanded `common/src/main/resources/assets/arcaneguilds/textures/fx/seals.png` to `1024x2048` (`8x16` tiles, keeping indices `0..63` intact and painting `60..71`), added 4 SVG circles under `tools/art/circles/`, and added 4 `144x34` Ledger choice strips under `common/src/main/resources/assets/arcaneguilds/textures/gui/`.
  - Updated `Seals.java`, `SealsTrailsTest.java`, `SpellHud.java` (`1024x2048`), `SchoolFx.java` (24 entries), `Materials.java`, `Impacts.java`, `School.java` (23 schools), `SoundStacks.java`, `FxPresets.java`, `Step21Shapes.java`, `en_us.json`, and 4 school + 8 move JSONs (`falcon_heavenward`, `high_speed_rush`, `direct_line`, `direct_line_rescue`, `giant_fist`, `giant_stomp`, `maguilty_sodom`, `maguilty_rays`).
  - Updated `StarterBalanceSheetTest` (all 8 new moves pass within ±15% role medians with zero unreviewed outliers), `KitRulesTest`, `MagicPersistenceTest`, `FxBudgetTest`.
  - Added `neoforge/src/main/java/com/arcaneguilds/neoforge/test/Step21Tests.java` (12 new GameTests covering all 8 Misc moves + rescue self-blink + Part C `#10`, `#11`, `#12`).

## In progress
- Claude (Dec 8 ~21:00 UTC): root cause of the 3 Part C failures = vanilla spawn invulnerability (a newly placed ServerPlayer ignores damage for 60 ticks; BehaviourTests already wait 62). Step21Tests now wait `SPAWN_SAFE = 62` ticks before the clash, struggle and break-free tests, and the pinned-mob check runs 2 ticks after the move. Waiting on CI.
- Debugging the 3 failing Part C GameTests in `neoforge/src/main/java/com/arcaneguilds/neoforge/test/Step21Tests.java` (`112/115` passed; all 103 baseline + all 9 Part B Misc magic move GameTests passed).

## Next
1. **Fix the 3 Part C GameTest failures in `Step21Tests.java` / `Casting.java`:**
   - `pinnedPlayerBreaksFreeOnJumpAndMobCannot` (`"Pinned mob cannot break free or walk away"`): `Step21Tests` asserted `trappedMob.position().distanceTo(mobStart) < 0.25` synchronously right after `.move(MoverType.SELF, ...)` before `Casting.tickPins` ran on the next tick. Wrap that check in `h.runAfterDelay(2, ...)` (mirroring `BehaviourTests.move07_purpleNetHoldsTargetsInside`), then trigger `"break_free"` and verify `trappedPlayer` moves freely while `trappedMob` stays pinned.
   - `headOnClashStruggleWonByRecast` (`"Recasting side won struggle and hit Mage B"`) and `elementAdvantageFireBeatsIceInEqualClash` (`"Fire advantage over Ice carried Fire shot onto Ice mage"`): In `#11`, `Casting.inStruggle` and recast cost both passed, meaning struggle opened and boosted, then post-struggle shot failed to damage the opposing mock `ServerPlayer` (`mageB` / `iceMage`). Check why the post-struggle `SpellShot` did not damage the target in `Casting.resolveStruggles` / `advanceShots` (verify whether `st.a.pos = st.point` + remaining distance/target homing or `MagicTrainingTests.survivalPlayer` mock player damage/invulnerability or look pitch/collision step missed).
2. **Re-run full verification locally + on CI:**
   - Run `./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon` until `0` failures (`115/115` GameTests passing).
   - Check GitHub Actions CI (`.github/workflows/ci.yml`: `build`, `gametest`, `bench (fabric)`, `bench (neoforge)`) is green and confirm `LookBench` captures + particle `budget.txt` `result=PASS` across all 48 moves on both loaders (`vfx-specs-phase-2.md` visual review + `AGENTS.md` §5/§6 checklist).
3. **Report to Evan** using `AGENTS.md` §7 template and wait for approval before deleting `HANDOFF.md` / merging to `main`.

## Tests
- `./gradlew clean build :common:checkCommonImports :common:checkMagicLook --no-daemon` (`2026-12-08` @ `9b2df70`):
  - `:common:test`: 102/102 passed (includes 23 schools / 48 moves `KitRulesTest`, `StarterBalanceSheetTest` with all 8 Misc moves inside ±15% medians, `FxBudgetTest`, `SealsTrailsTest`, `MagicPersistenceTest`, `ElementsTest`, `BehaviorMathTest`).
  - `:common:checkCommonImports`: passed.
  - `:common:checkMagicLook`: passed.
  - `:fabric:build`: passed.
  - `:neoforge:build`: passed.
- `./gradlew :neoforge:runGameTestServer --no-daemon` (`2026-12-08` @ `9b2df70`):
  - **112/115 passed, 3 failed:**
    - Passed: all 103 baseline tests + all 9 new Step 2.1 Misc magic GameTests (`falconHeavenwardLaunchesAndHitsFoe`, `highSpeedRushPiercesMultipleFoes`, `directLineBlinksBehindFoeAndStrikes`, `directLineRescueSwapsPinnedAllyAndClearsTrap`, `directLineRescueSelfBlinksAndClearsOwnPin`, `giantFistPunchesAndKnocksBackWithoutBreakingBlocks`, `giantStompHitsAoeInsideRadiusAndPreservesTerrain`, `maguiltySodomHitsAcrossRange`, `maguiltyRaysRainsMultipleWavesInsideArea`).
    - Failed (in `Step21Tests`):
      - `pinnedplayerbreaksfreeonjumpandmobcannot` (`Pinned mob cannot break free or walk away`)
      - `headonclashstrugglewonbyrecast` (`Recasting side won struggle and hit Mage B`)
      - `elementadvantagefirebeatsiceinequalclash` (`Fire advantage over Ice carried Fire shot onto Ice mage`)

## Decisions and open questions
- Expanded `seals.png` to `1024x2048` (`8x16`) rather than overwriting any existing `0..63` tiles; updated `Seals.ROWS`, `SealsTrailsTest`, `SpellHud`, and `FxBudgetTest` together so UVs stay exact.
- Step 2.1 `titan` (`Giant: Fist`, `Giant: Stomp`) uses partial limb enlargement visuals via `Step21Shapes` without full-body scaling (reserved for Prestige I per `phase-2-plan.md`) and modifies zero blocks.

## How to run
```bash
JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon
```
