# HANDOFF — Step 4.1: Spell look revamp I (Complete — ready for review)

- **Step & goal:** Phase 4, Step 4.1 (`docs/magic/phase-4-plan.md`, sections 4 & 10b; `docs/magic/vfx-specs.md`) on branch `magic/step-4.1-spell-looks`, Draft PR #151.
  - **Item 1 — Pilot (approved by Evan):** Hero `Ice-Make: Lance` & `Ice-Make: Snow Dragon` (`PilotIceShapes.java`).
  - **Items 2–5 (built & verified):** Fire redo, Gravity redo, Read at range, and shared preset split (`beast_arm` -> 3 school presets, `purple_rain` -> unshared, `flight_kata` -> unshared, Titan `giant_stomp` upgraded).
- **Base commit:** `origin/main` @ `483e370` (includes Step 4.17 / PR #143).
- **Last agent:** Gemini (2026-12-19)
- **Scope guardrails:** Visuals only — no damage, cooldown, or balance changes; never change terrain; canon names only; no vanilla particles or `debugQuads`.
- **Done (pushed on `magic/step-4.1-spell-looks`):**
  1. **`20a0b4d`, `084dbcf`, `69728bc`, `c3462df`, `03cedd0`** — **Pilot (approved):** `PilotIceShapes.java`, `showLinger` flag in `FxPresets.java` + `LedgerEffects.java`, ink-fade guard, `FC_BENCH_41_PILOT=1` clean exit, `pilot-close`/`pilot-side`/`powerups`/`powerups-dual` CI prints.
  2. **`3681111`** — **Items 2–5 implementation:**
     - **Fire (`Step41Shapes.java`, `FxPresets.java`):** rebuilt `purple_rain` (5-bullet arcing purple flame volley with thick trails & impact licks), `fire_blast` (heavy roaring orange fireball with jagged flame tongues, double heat rings & smoke), `stink_flame` (bold yellow flame ring + dense billowing yellow-green stink cloud + glowing stink orbs); kept PR #143's blue pixel flame billows on `blue_fire` while adding a cold-frost impact decal/mist/crystal layer; split `lightning_flame_dragons_brilliant_flame` onto its own `arcaneguilds:lightning_flame_brilliant` preset (`purple_rain` now has 1 move).
     - **Gravity (`Step41Shapes.java`, `FxPresets.java`):** rebuilt `gravity_change` (downward compression rings, plunging gravity spears, floating stone chunks, dark crater seal) and `undrawn_slice_kata` (wide black-violet katana crescent, gravity halo, pulled-in stone slivers); split `flight_kata` onto its own `arcaneguilds:flight_kata` preset off `direct_line`. (`Strength Kata` left as-is.)
     - **Read at range (`ImpactFx.java`, `LedgerEffects.java`, `CastFx.java`, `Step417Shapes.java`):** passed `dmg` into `ImpactFx.hit` for damage-scaled starburst impact flashes, ground rings, and decals; added cold-blue `FROST_LICK` for `blue_fire` hits alongside purple `LICK`; added distance-boosted floating damage numbers (`distBoost` 1.0–2.2×); thickened trails for small projectiles (`spark_cone`, `needle_round`, `speed_arrows`).
     - **Shared presets split (101 move JSONs, preset field only):** split all 99 `arcaneguilds:beast_arm` moves into `arcaneguilds:beast_takeover` (34), `arcaneguilds:animal_soul_takeover` (33), and `arcaneguilds:demon_takeover` (32), leaving **0 moves** on `beast_arm`; upgraded Titan `giant_stomp` with radial cel-shaded ground crack spokes, tumbling stone debris, and dust puffs.
  3. **`a6781c9`** — Registered the 5 new preset IDs in `KnownFxPresets.java`, aliased sounds in `SoundStacks.java`, wired them in `PlayerFormLayer.java` and `LedgerEffects.java` (previewing takeover bursts alongside forms), and qualified `FxMesh` in `ImpactFx.java`.
  4. **`4caba06`** — Fixed `Step33Shapes.risingPuff` palette keys (`"dark"` for Demon, tinted `"wind"` for purple/earth/amber billows so no unintended orange fire puffs appear), kept `gravity_change` floating rocks opaque until late fade, and replaced washed-out white `STAR6` overhead on `demon_takeover` with a crimson halo ring.
- **In progress:** None — **ready for Claude & Evan review on Draft PR #151.**
- **Next:**
  - Review Draft PR #151; after Evan approves, merge to `main` (delete `HANDOFF.md` in the final commit before merge per `AGENTS.md` §3a).
- **Tests (verified on `4caba06`, 2026-12-19):**
  - `./gradlew clean build :common:checkCommonImports :common:checkMagicLook --no-daemon`: **PASS** (`checkCommonImports` ✓, `checkMagicLook` ✓; both loaders compiled & assembled)
  - JUnit (`:common:test`): **459/459 passed** (`0` skipped, `0` failures, `0` errors)
  - NeoForge GameTests (`:neoforge:runGameTestServer`): **497/497 passed**
  - Fabric review benches (`FC_BENCH_41_REVIEW=before` & `FC_BENCH_41_REVIEW=after`): **PASS** (exit `0`, all 13 target moves captured before and after)
  - Fabric pilot bench (on `c3462df`): **PASS** (`47s`, exit `0`; `powerups` `avgFormMs=0.123 avgMagicWorldMs=0.560`, `powerups-dual` `avgFormMs=0.138 avgMagicWorldMs=0.611`)
  - Visually inspected before/after screenshots under `fabric/run-bench/screenshots/fairycraft-bench/auto/step41-{before,after}/`:
    - Fire: `purple_rain`, `fire_blast`, `blue_fire`, `rainbow_fire_stink_flame`, `lightning_flame_dragons_brilliant_flame`
    - Gravity: `gravity_change`, `undrawn_slice_kata`, `flight_kata`
    - Titan & Take Over: `giant_stomp`, `beast_arm_iron_bull`, `bat_full`, `alegria_full`
- **Decisions and open questions:**
  - `arcaneguilds:beast_arm` remains registered in `KnownFxPresets` / `FxPresets` / `SoundStacks` for backwards compatibility, with 0 move JSONs referencing it.
  - `purple_rain` is now used only by `purple_rain.json` (1 move).
  - Do not merge to `main` without Evan's yes.
- **How to run:**
  - `JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon`
  - Review bench: `FC_BENCH_41_REVIEW=after JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew :fabric:runBenchClient --no-daemon`
  - Pilot bench: `FC_BENCH_41_PILOT=1 JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew :fabric:runBenchClient --no-daemon`
