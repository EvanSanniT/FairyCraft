# HANDOFF — Step 4.17: Spell look revamp II

- **Step & goal:** Phase 4, Step 4.17 (`docs/magic/phase-4-plan.md`, sections 4, 10, 11) — Spell look revamp II on branch `magic/step-4.17-spell-looks`:
  1. **Fire Dragon's Wing Attack:** dedicated `arcaneguilds:fire_dragons_wing_attack` preset with two sweeping arcs of flame swung from both arms, crossing in front of the Slayer (instead of sharing `arcaneguilds:storm_shred`).
  2. **Dragon Force & God Slayer wrath looks per element:** cel-shaded overlapping dragon scales and elemental flame patterns for Dragon Force in each Slayer's element colors; richer black flames + a tilted god-element halo behind the head/shoulders for Fire, Lightning, and Sky God Slayers.
  3. **Every Celestial key move using its own spirit:** register dedicated presets + procedural cel-shaded spirit silhouettes in `CelestialKeyShapes` for every Celestial Spirit key move currently falling back through `ItemLooks.BASE` (all 68 keys/moves in `ItemLooks.BASE`).
  4. **Every remaining school:** give distinct visual silhouettes/presets to the remaining non-unique shared spell presets (`storm_shred`, `dragon_roar`, `purple_rain`, `giant_stomp`, `giant_fist`, `storm_mail`, `sacred_song`, `dark_ecriture_pain`, `high_speed_rush`, `dragon_fist`, `direct_line`, `maguilty_rays`, etc.) inside the performance budget.
- **Scope guardrails:** Gemini's visual-only scope. Do **not** touch `magic/step-4.7-armour` (Codex) or Codex's systems (armour, weapon stats, pools, Engineering Bench, magic items/drops). Do not modify gameplay stats, cooldowns, balance bands, or `ItemLooks.java`.
- **Last agent:** Gemini (2026-12-18)
- **Base commit:** `origin/main` @ `c64154c` (shallow fetch `--depth 1`)
- **Done:**
  - Switched cleanly from `origin/main` (`c64154c`) to branch `magic/step-4.17-spell-looks`.
  - Audited `moves/*.json` presets, `ItemLooks.BASE`, `FxPresets.java`, `PowerUpAura.java`, `PowerUpSkin.java`, `Step37Shapes.java`, `Step38Shapes.java`, `PlayerFormLayer.java`, and `checkMagicLook`.
- **In progress:** Initial checkpoint push of `magic/step-4.17-spell-looks`.
- **Next:**
  1. Build `arcaneguilds:fire_dragons_wing_attack` preset & sound stack and wire `fire_dragons_wing_attack.json`.
  2. Revamp Dragon Force (elemental scales & flame patterns) and God Slayer wrath (black flames + god-element halo) in `Step37Shapes.java`, `PowerUpSkin.java`, `PowerUpAura.java`, and `Step38Shapes.java`.
  3. Build `CelestialKeyShapes.java` covering every Celestial Spirit key move and register every preset directly in `FxPresets.java` (+ sound stack aliases in `SoundStacks.java`) so zero Celestial key moves fall back to `ItemLooks.BASE`.
  4. Replace remaining shared non-dodge spell presets (`storm_shred`, `giant_stomp`, `giant_fist`, `dragon_roar`, `purple_rain`, `storm_mail`, `sacred_song`, `dark_ecriture_pain`, `dragon_fist`, etc.) with distinct school-matched visuals.
  5. Run `./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon` and visual bench checks (`:fabric:runBenchClient` / screenshots).
  6. Update `HANDOFF.md`, push final commit, and open a draft PR for Claude's review before Evan decides on `main`.
- **Tests:** Not run yet (initial checkpoint).
- **Decisions and open questions:**
  - Leaving `ItemLooks.java` untouched ("do not edit by hand"); `FxPresets.lookup(id)` checks `PRESETS.get(id)` first, so registering each Celestial key preset directly in `FxPresets.java` cleanly overrides the fallback with zero edits to `ItemLooks.java`.
  - `beast_arm` appears on 99 Take Over form JSONs only as a placeholder preset; `PlayerFormLayer` already routes Take Over souls through `SoulShapes` (will inspect non-soul `beast_arm` cases during step 4).
- **How to run:**
  - Build/tests: `JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon`
  - Visual bench: `./gradlew :fabric:runBenchClient --no-daemon`
