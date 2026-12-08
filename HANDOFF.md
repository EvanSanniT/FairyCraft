# HANDOFF: step 2.0 Phase 1 behaviour audit (magic/step-2.0-behaviour-audit, draft PR 54)

Plan: docs/magic/phase-2-plan.md step 2.0 (branch claude/project-thread-hpnp8l, PR 52) and the styled plan page.
Checklist (the work list): docs/magic/research/phase1-behaviour-checklist.md.
Quota cutoff rule (Evan): stop and hand off cleanly if `quota_remaining <= 8%`.

## Done
- **Claude:** Ledger smear fix (`fbd11c2`), Ledger layout WIP (`2790dd3`), behaviour checklist & R8 spec (`2881ebb`, `3441daf`).
- **Gemini (Checkpoint 1):**
  - Added pure 3D `SpellGeometry.closestSegments` capsule-vs-capsule math + `SpellGeometryTest`.
  - Added optional `MoveDef.Fx` (`tint`, `ring_tint`, `rainbow`) in `MoveDef`, `KitJson`, `Move`, `KitRulesTest`, plus Fire move tints in `purple_rain.json` (`#B04BFF`) and `purple_net.json` (`#B04BFF`, `#FF5522`).

## In progress
- Implementing `Casting.java` behaviour fixes (R4 solid Reflection/X Formation, R5 trap holds for players & mobs, R6 Storm Mail/Satan Soul spell cuts, R8 `SpellShot` travelling shots & clashes, Iron Rock Spikes ground-only check).

## Next (in order)
1. Finish `Casting.java` checklist fixes + R8 `SpellShot` & clashes; pass `:common:test` + `:neoforge:runGameTestServer`.
2. Add comprehensive `BehaviourTests.java` (`batch = "behaviour"`) covering rules R1–R8 and every per-move row.
3. Wire per-move `fx` tints & Purple Net red-orange outer ring on client (`KitShapes`, `LedgerEffects`, `MagicFx`, `ImpactFx`) + Ledger GUI scale 2/3/4 & compact bench scene (`AutoBench`, `MagicChoiceScreen`, `ci.yml`).
4. Verify full clean build + GameTests + GitHub CI benches on both loaders, then report for review.

## Tests
- `./gradlew :common:check --no-daemon`: PASS (Checkpoint 1).
