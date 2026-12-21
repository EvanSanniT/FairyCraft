# HANDOFF — Phase 4 Part 7: Requip (`sword_magic`) looks

- **Branch:** `magic/p4-looks-sword_magic` (branched from `origin/main` @ `319e5ed9`, Parts 0–6 merged)
- **Scope:** Phase 4 Part 7, wave 1 — **Requip (`sword_magic`) only** (76/76 spells). One school per PR; stopping after this PR for Claude's review and Evan's contact-sheet sign-off before starting the next school.
- **Last agent:** Antigravity (Gemini), 2026-12-21

## Done
- **`common/src/main/java/com/arcaneguilds/magic/client/fx/RequipShapes.java`:**
  - Unique forged cel-shaded 3D weapon & armour look for **all 76/76** `sword_magic` spells across **26 distinct silhouettes & motions** (`halo_ring`, `sword_cascade`, `pentagram_lock`, `petal_bloom`, `delta_thrust`, `wing_slash`, `meteor_dive`, `blade_rain`, `helix_twins`, `winged_charge`, `crystal_ward`, `sky_cleave`, `star_glaive`, `crescent_sever`, `shield_wall`, `shield_bash`, `spike_lane`, `hammer_slam`, `radial_blades`, `cross_cut`, `axe_sweep`, `saw_wheel`, `blade_whip`, `element_wave`, `evade_parry`, `sabre_feint`) with per-spell scale, count, angle, palette, accent, pixel puff, and variant differences.
  - Built exclusively with the shared toolkit (`FxPose`, `MeshFx`, `Primitives`, `Materials`, `Step33Shapes.risingPuff`, `Step41Shapes.crackle`): two-tone cel bodies, dark ink outlines, full-bright core glints.
  - 4 beats: wind-up (gathering forge shards + emerging weapon silhouette, **NO warning circles**), release forge flash, distinct travel/active silhouette, impact starburst + debris shards + pixel linger puff.
  - Zero per-frame allocations, respects `low` quality for Step 3.14 load budgets, zero terrain edits, zero vanilla particles, modest non-Lost scale.
- **Additive wiring only (safe alongside Codex's Part 8 branch):**
  - `FxPresets.java`: 1 loop registering all 76 `RequipShapes.SPECS` entries (overrides `ItemLooks`/`PoolLooks412` lookups cleanly).
  - `KnownFxPresets.java`: added the 12 previously-shared preset IDs (`black_wing_moon_flash`, `heavens_wheel_blumenblatt`, `parry_step`, `requip_axe_cleave`, `requip_blade_wheel`, `requip_guard_shield`, `requip_hammer_fall`, `requip_spear_rain`, `requip_sword_storm`, `requip_twin_blades`, `requip_whip_lash`, `speed_armor_evade`).
  - Updated ONLY `fx.preset` in those 12 move JSONs (zero move number or behaviour changes).
  - Zero edits to Slayer looks (`SlayerShapes`, `slayers_p6.py`).
- **Contact sheets (`FCIMG`):**
  - `AutoBench.java`: added `FC_BENCH_LOOKS_SWORD_MAGIC` job `p7-sword-magic` (hero view, all 76 `sword_magic` spells).
  - `.github/workflows/ci.yml`: added `FC_BENCH_LOOKS_SWORD_MAGIC` env + `Phase 4 Part 7 Requip contact sheets` step on `neoforge` printing 8-spell (16-tile `4x4`) release+impact contact sheets as `=====FCIMG p7-requip-<page>=====`.
- **Test:** `common/src/test/java/com/arcaneguilds/magic/RequipLooksTest.java` verifying 76/76 unique `fx.preset == move.id()`, registered in `KnownFxPresets`, and present in `RequipShapes.SPECS`.

## In progress
- Running full `./gradlew build` and `:neoforge:runGameTestServer`, then pushing branch and opening Draft PR for Claude's review.

## Next
1. Verify build, JUnit, and GameTests pass locally.
2. Push `magic/p4-looks-sword_magic` and open Draft PR `Phase 4 Part 7: Requip (sword_magic) unique spell looks`.
3. Wait for CI `bench (neoforge)` contact sheets (`p7-requip-*.jpg`) + Claude's review before starting the next school.
4. Remove `HANDOFF.md` before final merge.

## Tests
- Pending verification run.

## How to run
```bash
./gradlew build --no-watch-fs --console=plain
rm -rf neoforge/build/gametest && ./gradlew :neoforge:runGameTestServer --no-watch-fs --console=plain
```
