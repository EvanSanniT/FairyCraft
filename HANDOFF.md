# HANDOFF: step 2.0 Phase 1 behaviour audit (magic/step-2.0-behaviour-audit, draft PR 54)

Plan: docs/magic/phase-2-plan.md step 2.0 (branch claude/project-thread-hpnp8l, PR 52) and the styled plan page.
Checklist (the work list): docs/magic/research/phase1-behaviour-checklist.md.
Quota cutoff rule (Evan): stop and hand off cleanly if `quota_remaining <= 8%`.

## Done
- **Claude:** Ledger smear fix (`fbd11c2`), Ledger layout WIP (`2790dd3`), behaviour checklist & R8 spec (`2881ebb`, `3441daf`).
- **Gemini:**
  1. **Checklist Fixes (`R4`, `R5`, `R6`, `Iron Rock Spikes`):**
     - Solid `IceWallPart` columns raised for `Dark Écriture: Reflection` and `X Formation`.
     - `Water Lock` (60 t), `Purple Net` (40 t), and `Gravity Change` (40 t) pin both players and mobs via `Casting.enforcePinVelocity` + `holdPinPosition` every server tick across both Fabric and NeoForge.
     - `Storm Mail` cuts incoming enemy spells alongside projectiles to 60%; `Satan Soul` cuts incoming hits to 75% while held.
     - `Iron Rock Spikes` checks only the foot band (`noBlockCollision`) so hovering targets above ground/entities are not hit.
  2. **R8 Travelling `SpellShot`s & Clashes (`9dfdb5a`, `db866e5`):**
     - `SpellGeometry.closestSegments` pure 3D segment-vs-capsule distance (`SpellGeometryTest`).
     - Bolt and lane moves advance via server-side `SpellShot`s (~40 blocks/s) in `CasterState`, resolving mid-air clashes (equal burst, stronger loses weaker's damage, own/guildmate spells never clash, strikes/bursts don't clash).
  3. **`BehaviourTests` (`1a7feb9`):**
     - 37 GameTests in `neoforge/src/main/java/com/arcaneguilds/neoforge/test/BehaviourTests.java` (`batch = "behaviour"`) covering rules R1–R8 and all 28 per-move checklist rows.
  4. **Fire Per-Move Tint, Purple Net Ring, & Ledger Bench Scene:**
     - `MoveDef.Fx` (`fx.tint` `#RRGGBB` / `"rainbow"`, `fx.ring_tint`) + `KitJson` + `Move` + `purple_rain.json` + `purple_net.json` + `KitRulesTest`.
     - `KitShapes.purpleNet` red-orange outer ring (`0xFF5522`) verified in `KitShapesTest`, plus zero-alloc `FxParticles` / `MagicFx` / `ImpactFx` / `CastFx` / `HeroShapes` / `LedgerEffects` per-move tint support.
     - `AutoBench` + `MagicChoiceScreen.benchPreview` + `.github/workflows/ci.yml` capture `ledger` screenshots at GUI scales 2, 3, and 4 (compact width browse + details).

## In progress
- Verifying GitHub Actions CI run (`build`, `gametest`, `bench (fabric)`, `bench (neoforge)`) on the latest push.

## Next
- Once CI passes and Evan / Brad approve PR #54, drop `HANDOFF.md` before merging to `main` (ships as `0.8.6`).

## Tests
- `./gradlew clean build :neoforge:runGameTestServer --no-daemon`: PASS (`checkCommonImports` ✓, `checkMagicLook` ✓, `92/92` JUnit passing `0` failures/`0` errors, `103/103` NeoForge GameTests passing, Fabric & NeoForge JARs built).
- GitHub CI: pending run on latest push.
