# HANDOFF — Step 4.1: Spell look revamp I (Merged with main, canon fixes done — ready for Claude review)

- **Step & goal:** Phase 4, Step 4.1 (`docs/magic/phase-4-plan.md`, sections 4 & 10b; `docs/magic/vfx-specs.md`) on branch `magic/step-4.1-spell-looks`, Draft PR #151.
  - **Item 1 — Pilot (approved by Evan):** Hero `Ice-Make: Lance` & `Ice-Make: Snow Dragon` (`PilotIceShapes.java`).
  - **Items 2–5 (complete & verified):** Fire redo, Gravity redo, Read at range, shared preset split (`beast_arm` -> 3 school presets, `purple_rain` -> unshared, `flight_kata` -> unshared, Titan `giant_stomp` upgraded).
  - **Canon/review fixes & `main` merge (done):** Merged `origin/main` @ `18fe2ba4` (PRs #152 vehicles, #153 test fixes incl. Sky Bank teller, #154 player bounties), rebuilt `Bat: Swarm` and `Alegria: Carnival` with dedicated canon visuals, centered `Beast Arm: Iron Bull` with a `self-close` camera, and added per-school CI contact sheets (`step41-fire`, `step41-gravity`, `step41-titan-takeover`).
- **Base commit:** `origin/main` @ `18fe2ba4`.
- **Last agent:** Gemini (2026-12-19)
- **Scope guardrails:** Visuals only — no damage, cooldown, or balance changes; never change terrain; canon names only; no vanilla particles or `debugQuads`.
- **Done (pushed on `magic/step-4.1-spell-looks`):**
  1. **`20a0b4d` .. `03cedd0`** — Pilot (`PilotIceShapes.java`, `showLinger`, ink-fade guard, `FC_BENCH_41_PILOT=1` clean exit).
  2. **`3681111`, `a6781c9`, `4caba06`, `d39c2b3`** — Items 2–5 (`Step41Shapes.java`, `FxPresets.java`, `ImpactFx.java`, `LedgerEffects.java`, `CastFx.java`, `Step417Shapes.java`, `KnownFxPresets.java`, `SoundStacks.java`, `PlayerFormLayer.java`, 101 move JSONs).
  3. **`e35a4b7a`** — Merged `origin/main` @ `18fe2ba4` (resolved single conflict in `.github/workflows/ci.yml`, keeping both `powerups`/`powerups-dual` and `engineering`), plus:
     - **Bat: Swarm (`arcaneguilds:bat_full_swarm`):** removed `card_storm` alias from `ItemLooks.java`, registered in `KnownFxPresets.java` / `FxPresets.java` / `SoundStacks.java`, built dedicated flocking swarm of articulated flapping winged cel-shaded bats with pointed ears, glowing magenta eyes, and slipstream trails.
     - **Alegria: Carnival (`arcaneguilds:alegria_full_carnival`):** removed `maguilty_rays` alias from `ItemLooks.java`, registered in `KnownFxPresets.java` / `FxPresets.java` / `SoundStacks.java`, built canon Tartaros Alegria Curse look (gaping plum ground seal, 6 writhing segmented plum/crimson organic tendrils, 5 blinking rose-gold curse eyes, and dark-magenta miasma).
     - **Beast Arm: Iron Bull framing:** added `self-close` camera (`o + (3.4, 1.35, 3.6)` looking at `o + (0, 1.1, 0.15)`) in `AutoBench.java` for both `FC_BENCH_41_REVIEW=after` and normal CI `plan()`.
     - **CI contact sheets (`.github/workflows/ci.yml`):** added `step41-fire`, `step41-gravity`, and `step41-titan-takeover` contact sheets (`=====FCIMG ...=====`, day release/impact + night impact for all 12 moves) to the Step 4.1 screenshot step.
- **In progress:** None — **STOPPED for Claude's review of Draft PR #151.**
- **Next:**
  - Wait for Claude's review and Evan's approval of Step 4.1 (delete `HANDOFF.md` in the final commit before merging to `main`).
  - Only **after** Evan approves 4.1 **and** PR #150 (quest engine) is merged to `main`, start Step 4.4 from `/mnt/project-files/magic/phase4-prompts/gemini-4.4.md` (story chapter 1 + job board).
- **Tests (verified on `e35a4b7a`, 2026-12-19):**
  - `./gradlew clean build :common:checkCommonImports :common:checkMagicLook --no-daemon`: **PASS** (`checkCommonImports` ✓, `checkMagicLook` ✓; both loaders compiled & assembled)
  - JUnit (`:common:test`): **462/462 passed** (`0` skipped, `0` failures, `0` errors)
  - NeoForge GameTests (`:neoforge:runGameTestServer`): **504/504 passed** (Sky Bank teller test passes after PR #153 merge)
  - Fabric review bench (`FC_BENCH_41_REVIEW=after ./gradlew :fabric:runBenchClient --no-daemon`): **PASS** (`58s`, exit `0`, all 12 moves captured including centered `step41-after-iron-bull`)
  - Visually inspected regenerated screenshots locally under `fabric/run-bench/screenshots/fairycraft-bench/auto/step41-after/`:
    - `bat_full_swarm-day-{release,impact}.png`
    - `alegria_full_carnival-day-{release,impact}.png`, `night-impact.png`
    - `beast_arm_iron_bull-day-release.png`
    - Previously inspected on `4caba06`: `purple_rain`, `fire_blast`, `blue_fire`, `rainbow_fire_stink_flame`, `lightning_flame_dragons_brilliant_flame`, `gravity_change`, `undrawn_slice_kata`, `flight_kata`, `giant_stomp`
- **Decisions and open questions:**
  - `arcaneguilds:beast_arm` remains registered as a backwards-compatibility alias (0 move JSONs reference it).
  - `arcaneguilds:purple_rain` is used only by `purple_rain.json` (1 move).
  - Do not merge to `main` without Evan's yes.
- **How to run:**
  - `JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon`
  - Review bench: `FC_BENCH_41_REVIEW=after JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew :fabric:runBenchClient --no-daemon`
