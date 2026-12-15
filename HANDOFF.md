# Phase 3 step 3.12 — Unison Raids

[Plan](docs/magic/phase-3-plan.md#312-unison-raids) · [Proposed raid names](NAMES-3.12.md)

**Last agent:** Codex, 2026-12-14.

**Done:** Branched from PR 120 main `2803978`. Names checkpoint `cd8a2e0` is ready for Evan.

**In progress:** Inspect scoped hooks for server-side pairing, scripted move geometry, data sync, Records and the client bench.

**Next:** Implement catalog and balance data, atomic cast pairing/targeting and discovery, payloads and Ledger UI, then effects, tests and both client benches.

**Decisions:** Use R4 placeholders until Evan approves the non-canon names. Step 3.11 is parallel and the second branch to land needs the integration check. No edits to Elements or Casting.hitRaw. Shared files touched so far: none.

**Tests:** Pending. Run `./gradlew build`, `./gradlew :neoforge:runGameTestServer`, and the Fabric and NeoForge GitHub CI benches.
