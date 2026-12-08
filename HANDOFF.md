# HANDOFF: step 2.0 Phase 1 behaviour audit (magic/step-2.0-behaviour-audit, draft PR 54)

Plan: docs/magic/phase-2-plan.md step 2.0 (branch claude/project-thread-hpnp8l, PR 52) and the styled plan page.
Checklist (the work list): docs/magic/research/phase1-behaviour-checklist.md.
Quota cutoff rule (Evan): stop and hand off cleanly if `quota_remaining <= 8%`.

## Done
- **Claude:** Ledger smear fix (`fbd11c2`), Ledger layout WIP (`2790dd3`), behaviour checklist & R8 spec (`2881ebb`, `3441daf`).
- **Gemini (Checkpoint 1, `9dfdb5a`):** `SpellGeometry.closestSegments` + `SpellGeometryTest`; optional `MoveDef.Fx` (`tint`, `ring_tint`, `rainbow`) + Fire move JSONs.
- **Gemini (Checkpoint 2, `db866e5`):** Solid barriers on Reflection / X Formation (`R4`), player+mob pins for Water Lock / Purple Net / Gravity Change (`R5`), Storm Mail & Satan Soul enemy spell cuts (`R6`), foot-only ground check on Iron Rock Spikes, travelling `SpellShot` + R8 mid-air clashes.
- **Gemini (Checkpoint 3):**
  - Fixed `Casting.standingOnGround` to test only the foot band `[minY - 0.35, minY - 0.01]` via `noBlockCollision` so overhead ceilings/entities don't falsely count as standing on ground.
  - Added `neoforge/src/main/java/com/arcaneguilds/neoforge/test/BehaviourTests.java` with 37 GameTests in `batch = "behaviour"` covering R1–R8 and every row 1–28 of the per-move checklist (`103/103` total NeoForge GameTests passing).

## In progress
- Wiring client per-move `fx` tints & Purple Net red-orange outer ring (`KitShapes`, `LedgerEffects`, `MagicFx`, `ImpactFx`) + Ledger bench scene (`GUI scale 2/3/4` & compact width) in `AutoBench`, `MagicChoiceScreen`, `.github/workflows/ci.yml`.

## Next (in order)
1. Implement Fire per-move `fx` tints + Purple Net red-orange outer ring (`0xFF5522`) + `KitShapesTest` assertion.
2. Add `ledger` bench scene (scale 2/3/4 & compact width) to `AutoBench` / `MagicChoiceScreen` and `ci.yml`.
3. Verify full `./gradlew clean build :neoforge:runGameTestServer`, push, verify GitHub CI on both loaders (`build`, `gametest`, `bench (fabric)`, `bench (neoforge)`), update checklist, and report to Evan for merge approval.

## Tests
- `./gradlew clean :neoforge:runGameTestServer --no-daemon`: PASS (`All 103 required tests passed`).
