# HANDOFF — Step 4.1: Spell look revamp I (Pilot stop point)

- **Step & goal:** Phase 4, Step 4.1 (`docs/magic/phase-4-plan.md`, sections 4 & 10b; `docs/magic/vfx-specs.md`) on branch `magic/step-4.1-spell-looks`.
  - **Current milestone (explicit stop point):** Build **Item 1 — Pilot** (`Ice-Make: Lance` and `Ice-Make: Snow Dragon` at hero quality) + print day & night close-ups AND `powerups` / `powerups-dual` in the bench log, push, open a draft PR, and **stop** so Claude can show Evan before continuing to items 2–5 (Fire redo, Gravity, Read at range, remaining shared presets).
- **Base commit:** `origin/main` @ `483e370` (includes Step 4.17 / PR #143).
- **Last agent:** Gemini (2026-12-19)
- **Scope guardrails:** Visuals only — no damage, cooldown, or balance changes; never change terrain; canon names only; no vanilla particles or `debugQuads`.
- **Done (pushed on `magic/step-4.1-spell-looks`):**
  1. **`20a0b4d`** — Branched `magic/step-4.1-spell-looks` from `origin/main` @ `483e370` (includes Step 4.17 / PR #143).
  2. **`084dbcf`** — Added `PilotIceShapes.java`, wired `arcaneguilds:ice_lance` and `arcaneguilds:snow_dragon` in `FxPresets.java`, added `pilot-close` / `pilot-side` / `FC_BENCH_41_PILOT=1` in `AutoBench.java`, and added `Step 4.1 Pilot and powerups screenshots` + `powerups` / `powerups-dual` contact sheets in `.github/workflows/ci.yml`.
  3. **`69728bc`** — Fixed `FC_BENCH_41_PILOT=1` clean exit (skipping `runLedger` / `runMenu` in `AutoBench.java`), added scoped `showLinger` preset flag in `FxPresets.java` + `LedgerEffects.java` so `linger` beats render instead of culling at `elapsed == duration`, removed opaque `c.ink()` outlines on fading seals/debris (`alpha < 0.45–0.52`), boosted linger visibility for frost decals/shards/mist, refined Dragon fangs & jaw roar, and adjusted pilot bench `impactOffset` (`13` / `15`) and `release` flight framing.
  4. **`c3462df`** — Polished `Ice-Make: Snow Dragon` serpentine body: seamlessly overlapping tapered segments along a sweeping 3D S-wave, tall swept-back dorsal crystal ridge spines (`aim(0, .86, -.52)`), flared twin wing blades flanking the shoulders, and removed unused `DRAGON_WING` crescent field.
- **In progress:** None — **Pilot stop point reached.** Waiting for Claude & Evan to review the draft PR screenshots before starting items 2–5.
- **Next (after Evan approves the pilot):**
  1. Item 2: Fire redo checked against canon (Purple Rain volley, Purple Fire sticky burn, Blue Fire cold flame keeping PR #143 flame puffs, Fire Blast heavy orange blast, Yellow Fire stink cloud; no shared `purple_rain` preset).
  2. Item 3: Gravity moves read as gravity (pulls, crushes, meteors, floating debris; Strength Kata already done).
  3. Item 4: Read at range (damage-scaled impact flash/ring, floating damage numbers D6, thicker trails for small spells, hit sound).
  4. Item 5: Remaining shared presets school by school (`beast_arm`, `giant_stomp`) with before/after screenshots.
- **Tests (verified on `c3462df`, 2026-12-19):**
  - `./gradlew clean build :common:checkCommonImports :common:checkMagicLook --no-daemon`: **PASS** (`checkCommonImports` ✓, `checkMagicLook` ✓; both loaders compiled & assembled)
  - JUnit (`:common:test`): **459/459 passed** (`0` skipped, `0` failures, `0` errors)
  - NeoForge GameTests (`:neoforge:runGameTestServer`): **497/497 passed** on rerun (note: unrelated `ironsword` GameTest flaked once on the first run before passing cleanly on rerun)
  - Fabric pilot bench (`FC_BENCH_41_PILOT=1 ./gradlew :fabric:runBenchClient --no-daemon`): **PASS** (`47s`, exit `0`, zero crashes; `powerups` `avgFormMs=0.123 avgMagicWorldMs=0.560`, `powerups-dual` `avgFormMs=0.138 avgMagicWorldMs=0.611`)
  - Visually inspected screenshots in `fabric/run-bench/screenshots/fairycraft-bench/auto/`:
    - `pilot-close/ice_make_lance-day-{wind-up,release,impact,linger}.png` & `night-{release,impact}.png`
    - `pilot-side/ice_make_lance-day-release.png`
    - `pilot-close/ice_make_snow_dragon-day-{wind-up,release,impact,linger}.png` & `night-{release,impact}.png`
    - `pilot-side/ice_make_snow_dragon-day-release.png`
    - `powerups/powerups-{day-release,night-impact}.png` & `powerups-dual/powerups-{day-release,night-impact}.png`
- **Decisions and open questions:**
  - `FxPresets.Preset.showLinger()` is opt-in so only hero pilot moves draw their linger beat at `elapsed == duration` without affecting other moves' existing bench captures.
  - Ink outlines on translucent fading ice seals/debris are skipped below `alpha = 0.45–0.52` because `c.ink()` is an opaque inverted-hull pass.
  - Do not start Step 4.1 items 2–5 until Evan approves the pilot look via Claude.
- **How to run:**
  - `JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon`
  - Pilot bench: `FC_BENCH_41_PILOT=1 JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew :fabric:runBenchClient --no-daemon`
