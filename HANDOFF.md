# HANDOFF — Step 4.1: Spell look revamp I (Fix round 2 done — ready for Claude re-review)

- **Step & goal:** Phase 4, Step 4.1 (`docs/magic/phase-4-plan.md`, sections 4 & 10b; `docs/magic/vfx-specs.md`) on branch `magic/step-4.1-spell-looks`, Draft PR #151.
  - **Item 1 — Pilot (approved by Evan):** Hero `Ice-Make: Lance` & `Ice-Make: Snow Dragon` (`PilotIceShapes.java`).
  - **Items 2–5 & canon fixes (done):** Fire redo, Gravity redo, Read at range, shared preset split (`beast_arm` -> 3 school presets, `purple_rain` -> unshared, `flight_kata` -> unshared), `Bat: Swarm`, `Alegria: Carnival`, `Iron Bull` framing, per-school CI contact sheets.
  - **Fix round 2 (done, merged `origin/main` @ `30ebdf4d`):** addressed all 4 items from Claude's PR #151 review (`2026-12-19T21:01:59Z`).
- **Base commit:** `origin/main` @ `30ebdf4d`.
- **Last agent:** Gemini (2026-12-19)
- **Scope guardrails:** Visuals only — no damage, cooldown, or balance changes; never change terrain; canon names only; no vanilla particles or `debugQuads`; original assets only.
- **Done (pushed on `magic/step-4.1-spell-looks`):**
  1. **`20a0b4d` .. `2818609a`** — Pilot, items 2–5, `Bat: Swarm`, `Alegria: Carnival`, centered `Iron Bull`, per-school CI contact sheets (`step41-fire`, `step41-gravity`, `step41-titan-takeover`).
  2. **Merged `origin/main` @ `30ebdf4d`** — zero conflicts.
  3. **`32d0dcfe` & `66196d7a`** — **Fix round 2 (`Step41Shapes.java`, `AutoBench.java`):**
     - **Fire Blast & Lightning Flame Dragon's Brilliant Flame:** removed the solid ink-outlined orange sphere shell and spiky sea-urchin lances completely. Rebuilt both as layered real fire: tight incandescent white-yellow glow core (`.26` / `.42`, no ink shell or oversized halo), swirling orange and deep-red pixel flame licks (`Step33Shapes.risingPuff`), layered red/orange/gold tapering ribbon trail, and flying glowing embers; Brilliant Flame wraps 3 crisp crackling cyan-gold `MoveShapes.bolt` arcs (width `.048`) around the blazing fire core.
     - **Rainbow Fire: Stink Flame (`stinkFlame`):** rebuilt as a segmented rainbow ground ring + flickering layered rainbow pixel flames cycling continuously across red → orange → yellow → green → blue → indigo → violet, with the stink reduced to a thin wispy chartreuse haze (`alpha = 0.26f`, 7 wisps) drifting gently on top.
     - **Gravity Change (`gravityChange`):** removed the sideways bright white/pink additive rings. Rebuilt as a dark-purple translucent dome/pressure field pressing downward from above, contracting concentric violet ground rings pulling inward with radial inward pull lines, and solid fractured stone chunks slammed straight down under vertical dark-violet pressure lines.
     - **Giant Stomp framing:** moved `arcaneguilds:giant_stomp` to the same centered `self-close` camera Iron Bull uses in `AutoBench.java` (`FC_BENCH_41_REVIEW=after` and normal CI `plan()`).
- **In progress:** Waiting on CI run for latest commit and Claude's re-review of Draft PR #151.
- **Next:**
  - Stop for Claude's re-review and Evan's yes before merging PR #151 to `main` (delete `HANDOFF.md` in the final commit before merge per `AGENTS.md` §3a).
  - Step 4.4 (story chapter 1 + job board) waits until Step 4.1 is merged and PR #150 (quest engine) is on `main`.
- **Tests (verified locally on `66196d7a`, 2026-12-19):**
  - `./gradlew clean build :common:checkCommonImports :common:checkMagicLook --no-daemon`: **PASS**
  - JUnit (`:common:test`): **480/480 passed** (`0` skipped, `0` failures, `0` errors)
  - NeoForge GameTests (`:neoforge:runGameTestServer`): **510/510 passed**
  - Fabric review bench (`FC_BENCH_41_REVIEW=after ./gradlew :fabric:runBenchClient --no-daemon`): **PASS** (`59s`, exit `0`)
  - Visually inspected regenerated screenshots under `fabric/run-bench/screenshots/fairycraft-bench/auto/step41-after/`:
    - `fire_blast-day-release.png`, `fire_blast-night-impact.png`
    - `lightning_flame_dragons_brilliant_flame-day-release.png`, `night-release.png`
    - `rainbow_fire_stink_flame-day-impact.png` (on `32d0dcfe`)
    - `gravity_change-day-impact.png`, `gravity_change-night-impact.png` (on `32d0dcfe`)
    - `giant_stomp-day-impact.png` (on `32d0dcfe`)
- **Decisions and open questions:**
  - None blocking; ready for final review and merge decision after CI finishes.
- **How to run:**
  - `JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon`
  - Review bench: `FC_BENCH_41_REVIEW=after JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew :fabric:runBenchClient --no-daemon`

## Claude, Dec 20 (after fix round 2)
- Evan (Dec 19, 6:20 PM CT): "the lightning part [of Lightning Flame] looks bad". Brilliant Flame's arcs were ink-outlined gold rods (`MoveShapes.bolt`). Replaced with `Step41Shapes.crackle`: thin white-hot jagged glow segments in a cyan/blue halo, 1-2 forks, a landing flash, no ink; re-struck every 2 ticks, 5 bolts (3 on low). The wind-up spark uses it too.
