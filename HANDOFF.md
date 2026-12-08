# HANDOFF: step 2.0 Phase 1 behaviour audit (magic/step-2.0-behaviour-audit, draft PR 54)

Plan: docs/magic/phase-2-plan.md step 2.0 (branch claude/project-thread-hpnp8l, PR 52) and the styled plan page.
Checklist (the work list): docs/magic/research/phase1-behaviour-checklist.md.
Quota cutoff rule (Evan): stop and hand off cleanly if `quota_remaining <= 8%`.

## Done
- **Claude:** Ledger smear fix (`fbd11c2`), Ledger layout WIP (`2790dd3`), behaviour checklist & R8 spec (`2881ebb`, `3441daf`).
- **Gemini (Checkpoint 1, `9dfdb5a`):**
  - Added pure 3D `SpellGeometry.closestSegments` capsule-vs-capsule math + `SpellGeometryTest`.
  - Added optional `MoveDef.Fx` (`tint`, `ring_tint`, `rainbow`) in `MoveDef`, `KitJson`, `Move`, `KitRulesTest`, plus Fire move tints in `purple_rain.json` (`#B04BFF`) and `purple_net.json` (`#B04BFF`, `#FF5522`).
- **Gemini (Checkpoint 2):**
  - R4: Added solid `IceWallPart` columns to `Dark Écriture: Reflection` and `X Formation`.
  - R5: Updated `Water Lock` (60t), `Purple Net` (40t), and `Gravity Change` (40t) to hold/pin both players and mobs in place (`Casting.enforcePinVelocity` + `holdPinPosition` running both per-entity and every server tick across Fabric/NeoForge).
  - R6: Updated `Storm Mail` (`MAIL_PROJECTILE = 0.6f`) to reduce incoming enemy spells alongside projectiles, and added `Satan Soul` (`SATAN_DAMAGE = 0.75f`) damage cut while held.
  - Iron Rock Spikes: Added ground-standing check and wall-sight `clip` protection.
  - R8: Replaced instant bolt/lane hits with tick-stepped `SpellShot`s (~40 blocks/s) in `CasterState.shots` (`Casting.advanceShots`), resolving mid-air capsule-vs-capsule clashes (equal burst, stronger weakened, own/party never clash, strikes/bursts don't clash).

## In progress
- Writing `BehaviourTests.java` (`batch = "behaviour"`) covering rules R1–R8 and all 28 rows of the per-move checklist.

## Next (in order)
1. Finish `BehaviourTests.java` (`batch = "behaviour"`) and pass `:neoforge:runGameTestServer`.
2. Wire per-move `fx` tints & Purple Net red-orange outer ring on client (`KitShapes`, `LedgerEffects`, `MagicFx`, `ImpactFx`) + Ledger GUI scale 2/3/4 & compact bench scene (`AutoBench`, `MagicChoiceScreen`, `ci.yml`).
3. Verify full clean build + GameTests + GitHub CI benches on both loaders, then report for review.

## Tests
- `./gradlew clean build :neoforge:runGameTestServer --no-daemon`: PASS (all JUnit + 66/66 NeoForge GameTests green).
