# HANDOFF — Step 4.1: Spell look revamp I (Pilot stop point)

- **Step & goal:** Phase 4, Step 4.1 (`docs/magic/phase-4-plan.md`, sections 4 & 10b; `docs/magic/vfx-specs.md`) on branch `magic/step-4.1-spell-looks`.
  - **Current milestone (explicit stop point):** Build **Item 1 — Pilot** (`Ice-Make: Lance` and `Ice-Make: Snow Dragon` at hero quality) + print day & night close-ups AND `powerups` / `powerups-dual` in the bench log, push, open a draft PR, and **stop** so Claude can show Evan before continuing to items 2–5 (Fire redo, Gravity, Read at range, remaining shared presets).
- **Base commit:** `origin/main` @ `483e370` (includes Step 4.17 / PR #143).
- **Last agent:** Gemini (2026-12-19)
- **Scope guardrails:** Visuals only — no damage, cooldown, or balance changes; never change terrain; canon names only; no vanilla particles or `debugQuads`.
- **Done (committed, verifying now):**
  1. **`PilotIceShapes.java`:** hero-quality cel-shaded visuals for both pilot spells:
     - **Big seals (`iceSeal`):** counter-rotating double geometric ice-make hex seal with ink rim, glowing crystal star, and 6 perimeter diamond nodes (hand seal for Lance; ground + vertical summoning gate for Snow Dragon).
     - **Ice-Make: Lance:** 10 spiraling wind-up shards + mini lance tips + frost core curl -> 3 bold multi-part crystal lances (spearhead + flared crossguard collar + faceted rear shaft + dark ink outline + two-layer tapered frost ribbons) converging onto target -> shatter starburst, shockwave ring, 12 tumbling crystal debris shards, visual-only ground frost decal crust, and lingering cold mist.
     - **Ice-Make: Snow Dragon:** ground + vertical summoning seals + exact 1.6-block lane marker + emerging roaring dragon head -> 10-segment undulating serpentine ice dragon (sculpted head with open jaw, fangs, swept horns & glowing eyes; swept crystalline wing-fins; dorsal diamond spines; flanking snow puffs) -> explosive shatter starburst, wide frost shockwave ring, 16 tumbling crystal debris shards, lane + crash frost decals, and dense lingering cold mist.
  2. **Wired in `FxPresets.java`:** updated `arcaneguilds:ice_lance` (`duration(22)`) and `arcaneguilds:snow_dragon` (`duration(24)`) for both live world and bench rendering. Existing `SoundStacks.java` already matches `vfx-specs.md`.
  3. **Bench & CI log printing (`AutoBench.java`, `.github/workflows/ci.yml`):**
     - Added `pilot-close` and `pilot-side` jobs to normal CI bench + fast `FC_BENCH_41_PILOT=1` local mode (`pilot-close`, `pilot-side`, `powerups`, `powerups-dual`).
     - Added `Step 4.1 Pilot and powerups screenshots` CI step printing day/night close-ups of `ice_make_lance` and `ice_make_snow_dragon`, side views, `powerups`, and `powerups-dual` as `=====FCIMG ...=====` blocks.
     - Added `powerups` and `powerups-dual` to the general `Contact sheets in the log` step.
- **In progress:** Running clean build, `:common:checkCommonImports`, `:common:checkMagicLook`, JUnit, `:neoforge:runGameTestServer`, and `FC_BENCH_41_PILOT=1 :fabric:runBenchClient`.
- **Next:**
  1. Inspect all generated day/night pilot screenshots + `powerups` / `powerups-dual`; polish if anything looks off.
  2. Record final verified results in `HANDOFF.md`, push, open a draft PR, and **stop** for Claude/Evan review before starting items 2–5.
- **Tests:** Pending run.
- **How to run:**
  - `JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon`
  - Pilot bench: `FC_BENCH_41_PILOT=1 JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew :fabric:runBenchClient --no-daemon`
