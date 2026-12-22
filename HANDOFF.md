# HANDOFF — Phase 4 Part 7: Beast Soul (`beast`) looks

- **Branch:** `magic/p4-looks-beast` (branched from `origin/main` @ `47d186f6`)
- **Scope:** Phase 4 Part 7, wave 2 — **Beast Soul (`beast`) only** (**147/147** spells). Stopping after this branch for Claude to review and take over.
- **Last agent:** Antigravity (Gemini), 2026-12-21

## Done
- **`common/src/main/java/com/arcaneguilds/magic/client/fx/BeastShapes.java`:**
  - Unique forged cel-shaded 3D beast silhouette & motion for **all 147/147** `beast` spells (`preset id = move id`) across **16 distinct archetypes** (`claw_rake`, `jaw_snap`, `horn_charge`, `howl_wave`, `venom_breath`, `wing_dive`, `tail_sweep`, `boulder_hurl`, `sand_vortex`, `thorn_snare`, `hide_plates`, `beast_blade`, `fist_slam`, `partial_shift`, `full_erupt`, `beast_leap`), each with species-matched palette, accent, puff sprite, count, scale, and variant.
  - Built exclusively from the shared toolkit (`FxPose`, `MeshFx`, `Primitives`, `Materials`, `Step33Shapes.risingPuff`): two-tone cel bodies, dark ink outlines, bright core glints, 4 beats (wind-up gathering, release flash, distinct active/travel silhouette, impact + linger puff).
  - Zero per-frame mesh allocations, respects `low` quality for Step 3.14 load budgets, zero warning circles, zero terrain edits, zero vanilla particles, zero `MagicKits.bundled()` calls in client code.
- **Additive wiring only:**
  - `FxPresets.java`: 1 loop registering all `147` `BeastShapes.SPECS` entries.
  - `KnownFxPresets.java`: added the `44` previously-borrowed preset IDs.
  - Updated **only `fx.preset`** in those `44` `beast` move JSONs (zero move number or behaviour changes).
  - Preserved `beast_arm_iron_bull` and `beast_soul_lizardman` body/arm rendering in `PlayerFormLayer.java` and `LedgerEffects.java` (the other `33` form moves already have explicit `behavior.look`).
  - Zero edits to Slayer looks (`SlayerShapes`, `slayers_p6.py`), `Part8Presets`, `Part8Looks`, `tools/data/pools_p8.py`, or Claude's 6 Part 8 spells.
- **Test:** `common/src/test/java/com/arcaneguilds/magic/BeastLooksTest.java` verifying all `147/147` `beast` spells have `fx.preset == move.id()`, are registered in `KnownFxPresets`, and have unique entries in `BeastShapes.SPECS`.
- **Contact sheets (`FCIMG`):** `AutoBench.java` adds `FC_BENCH_LOOKS_BEAST` job `p7-beast` (hero view, all `147` `beast` spells); `.github/workflows/ci.yml` prints 4×4 release+impact contact sheets as `=====FCIMG p7-beast-<page>=====` on `neoforge`.

## Tests (2026-12-21)
- `./gradlew build --no-watch-fs --console=plain`: **PASS** (16 s, Fabric + NeoForge, `checkCommonImports`, `checkMagicLook`)
- JUnit: **527/527 passed** (`0` failures, `0` errors)
- `:neoforge:runGameTestServer`: **All 598 required tests passed** (38 s; re-run after known flake `pantherslicescutafterthewarning` on run 1).

## Next
1. Check CI `bench (neoforge)` contact sheets (`p7-beast-*.jpg`).
2. Claude reviews and takes over for the next school (`animal_soul` has 43 borrowed, `demon` has 42 borrowed).
3. Remove `HANDOFF.md` before final merge.
