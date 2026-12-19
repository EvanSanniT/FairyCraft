# HANDOFF — Step 4.1: Spell look revamp I (Pilot stop point)

- **Step & goal:** Phase 4, Step 4.1 (`docs/magic/phase-4-plan.md`, sections 4 & 10b; `docs/magic/vfx-specs.md`) on branch `magic/step-4.1-spell-looks`.
  - **Current milestone (explicit stop point):** Build **Item 1 — Pilot** (`Ice-Make: Lance` and `Ice-Make: Snow Dragon` at hero quality: big seal, real wind-up, cel-shaded ice shape with ink outline, crystal debris, frost decals, shatter impact, lingering mist) + print day & night close-ups AND `powerups` / `powerups-dual` in the bench log, verify, push, open a draft PR, and **stop** so Claude can show Evan before continuing to items 2–5 (Fire redo, Gravity, Read at range, remaining shared presets).
- **Base commit:** `origin/main` @ `483e370` (includes Step 4.17 / PR #143).
- **Last agent:** Gemini (2026-12-19)
- **Scope guardrails:** Visuals/looks only — no damage, cooldown, or balance changes; never change terrain; canon names only; no vanilla particles or `debugQuads`.
- **Done:**
  - Fetched latest `origin/main` (`483e370`) and created branch `magic/step-4.1-spell-looks`.
  - Audited `docs/magic/vfx-specs.md`, `KitShapes.java`, `Step14Shapes.java`, `FxPresets.java`, `Decals.java`, `Debris.java`, `Impacts.java`, and `.github/workflows/ci.yml`.
- **In progress:** Building `PilotIceShapes.java` for hero-quality `Ice-Make: Lance` and `Ice-Make: Snow Dragon`.
- **Next:**
  1. Implement `PilotIceShapes.java` and wire into `FxPresets.java` (+ check `SoundStacks.java`).
  2. Add `pilot-close` / `pilot-side` bench captures (`FC_BENCH_41_PILOT=1` + normal CI bench) and add pilot day/night close-ups + `powerups` + `powerups-dual` to `.github/workflows/ci.yml` log printing.
  3. Run `./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon` and `FC_BENCH_41_PILOT=1 ./gradlew :fabric:runBenchClient --no-daemon`.
  4. Visually inspect all generated day/night pilot screenshots + `powerups` / `powerups-dual`.
  5. Update `HANDOFF.md`, push, open a draft PR, and stop for Claude/Evan review before items 2–5.
- **Tests:** Not run yet (initial checkpoint).
- **How to run:**
  - `JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon`
  - Pilot bench: `FC_BENCH_41_PILOT=1 JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew :fabric:runBenchClient --no-daemon`
