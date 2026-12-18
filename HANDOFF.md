# HANDOFF — Step 4.17: Spell look revamp II

- **Step & goal:** Phase 4, Step 4.17 (`docs/magic/phase-4-plan.md`, sections 4, 10, 11) — Spell look revamp II on branch `magic/step-4.17-spell-looks`.
- **Scope guardrails:** Gemini's visual-only scope. Did **not** touch `magic/step-4.7-armour` (Codex) or Codex's systems (armour, weapon stats, pools, Engineering Bench, magic items/drops). Zero gameplay stat/cooldown/balance changes and zero edits to `ItemLooks.java`.
- **Last agent:** Gemini (2026-12-18)
- **Base commit:** `origin/main` @ `c64154c`
- **Done:**
  1. **Fire Dragon's Wing Attack (`WingAttackShapes.java`):** dedicated `arcaneguilds:fire_dragons_wing_attack` preset with twin sweeping cel-shaded flame wing arcs swinging from both arms and crossing in an X-burst in front of the Slayer, wired in `fire_dragons_wing_attack.json`, `KnownFxPresets.java`, `FxPresets.java`, and `SoundStacks.java`.
  2. **Dragon Force & God Slayer looks per element (`Step37Shapes.java`, `PowerUpSkin.java`):**
     - Dragon Force: physical cel-shaded overlapping dragon scale plates on forearms, shoulders, and cheeks + shoulder crest fins colored per Slayer element (fire, iron, sky/wind, lightning, poison, white/light, shadow/dark) plus per-element signature accents (lightning arcs, sky wind ribbons, iron ridges, white starlight needles, fire/poison/shadow shoulder plumes).
     - God Slayer wrath: tilted obsidian-black cel halo ring edged in the god element's color with inner dark star sigil + Fire God jagged black-crimson flame crown, Lightning God black-violet thunder arcs, and Sky God twin black-teal tempest crescents; bolder black flame contrast and persistent shoulder flames.
  3. **All 68 Celestial Spirit key moves (`CelestialKeyShapes.java`):** dedicated cel-shaded spirit silhouettes across 40 spirit families (all Zodiac + Silver/other constellation keys) registered directly in `FxPresets.java` and aliased in `SoundStacks.java` so zero Celestial key moves fall back through `ItemLooks.BASE`. Total `celestial_spirit` moves covered: 78/78 (68 new + 10 previously registered).
  4. **41 remaining shared non-dodge spell presets (`Step417Shapes.java`):** dedicated cel-shaded looks wired across Fire, Earth, Sky Dragon Slayer, Card, Sensory Link, Edolas Staves, Titan, Beast, Animal Soul, Water, Wind, Lightning, White Dragon Slayer, Heavenly Body, Script Magic, Ice Devil Slayer, High Speed, Teleport, Shadow Dragon Slayer, Guns, Seith Magic, and Sword Magic (`KnownFxPresets.java`, `FxPresets.java`, `SoundStacks.java`, and `"preset"` fields only in 41 move JSONs).
  5. **Visual check & polish:** Inspected `:fabric:runBenchClient` renders (`powerups` day/night/low, `powerups-dual`, `aquarius_tidal_wave` day/night, `blue_fire` close/side, `holy_ray`, `cassiopeia_starlight_rain`, `andromeda_star_chains`, `caelum_beam`, `corvus_feather_storm`, `cancer_scissor_cut`, `capricorn_goat_kick`) and tightened `CelestialKeyShapes.drawStrike`'s secondary star flash (`.85`/`.75f` → `.42`/`.38f`) so pincer/hoof silhouettes read cleanly without an oversized white backdrop.
  - Left `dragon_roar` presets unchanged (asserted by `Step33RulesTest`/`34`/`35`), `storm_shred.json` unchanged (GameTests), and `beast_arm` Take Over souls unchanged (already routed via `SoulShapes`).
- **In progress:** Running final clean build, checks, JUnit, and NeoForge GameTests after the `CelestialKeyShapes.drawStrike` polish edit.
- **Next:**
  1. Update `HANDOFF.md` with final post-edit test counts and push.
  2. Open a draft PR against `main` for Claude's review before Evan decides on `main` (never push/merge to `main`).
- **Tests:**
  - Pre-polish (`4d2e46b`): `./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon` ✓ — JUnit `442/442` (`0` skipped, `0` failures, `0` errors), GameTests `483/483` (`22.44 s`), `checkCommonImports` ✓, `checkMagicLook` ✓.
  - Visual bench (`4d2e46b`): `./gradlew :fabric:runBenchClient --no-daemon` ✓ — `budget.txt`: `casts=31 peakLive=383 peakPlayer=120 peakCast=60 caps=600/150/90 result=PASS`; `formcost.txt`: `frames=168 formDrawsPerFrame=6.0 avgFormMs=0.346 maxFormMs=2.982 avgLayerMs=0.008 avgMagicWorldMs=0.512 maxMagicWorldMs=3.262 peakLive=0 cap=600`.
  - Post-polish (`drawStrike` tweak): pending run.
- **Open items for reviewer:**
  - `moves-close` bench only iterates a subset of moves in `LookBench.allMoves()`, so `fire_dragons_wing_attack` should be spot-checked in-game or via a targeted `LookBench` filter during review / Step P1.
- **How to run:**
  - `JAVA_HOME="$HOME/Library/Java/JavaVirtualMachines/jdk-21.0.13.1+2/Contents/Home" PATH="$JAVA_HOME/bin:$PATH" ./gradlew clean build :common:checkCommonImports :common:checkMagicLook :neoforge:runGameTestServer --no-daemon`
  - Visual bench: `./gradlew :fabric:runBenchClient --no-daemon`
