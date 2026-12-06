# Issue 27 · L2 render core
Last agent: Claude, 2026-12-06. [Goal and gate](docs/magic/look-update.md#the-steps). Branch `magic/look-l2-render-core`, stacked on L1 (`magic/look-l1-bench` @ 4d5c724, PR #28, not merged).

**Gate** — On the bench, an ice lance in game matches the concept render: two tones per face, an unbroken outline, a full-bright core.

**Done**
- `magic/client/fx/` (plain Java core, unit-tested): `FxMesh` (shared-vertex meshes, smooth normals, miter for sharp tips, planar UVs, reusable `Plate`), `Primitives` (lance, crystal, blade, sphere, ring, slab, wall, petal, prism), `FxPose`, `MeshFx` (two-tone cel per face from a key light that is part world, part view; inverted-hull ink outline that thickens with distance; additive glow), `Materials` (14 element materials on one original 16×16 tile sheet), `FxModel` + JSON shapes in `assets/arcaneguilds/vfx_models/`.
- Game side: `FxRenderTypes` (CEL, TRANSLUCENT_WORLD, INK, ADDITIVE_GLOW/BEAM; vanilla `RenderType.create` + text shader only), `FxCanvas` (own fixed buffers, draws the four passes in order), `FxModels` (loads/caches JSON, cleared on resource reload).
- `LedgerEffects`: all 13 moves now draw through MeshFx (legacy rods → outlined cel prisms, flat quads → outlined plates). No `debugQuads` left; `checkMagicLook` in `common` fails the build on `debugQuads` or vanilla `ParticleTypes` in magic (Casting.java's CRIT burst allowed until L3/L4).
- Bench: `/fc vfx lance` (three ice lances to the 10-block dummy) and `/fc vfx shapes` (all primitives and sample shapes). `AutoBench` + `runBenchClient` make a flat world, capture lance (side, caster, ten), shapes and all 13 moves, then quit.
- Texture sheet source: `tools/art/fx/make_materials.py` (original, generated).
- CI: `.github/workflows/ci.yml` builds, runs JUnit, GameTests, and the bench on both loaders under Xvfb, uploading screenshots.

**In progress** — First CI run of this checkpoint.

**Next** — Fix whatever CI finds, review the CI bench screenshots against `docs/magic/media/look-update/` lance concept, then report to Evan.

**Tests** — 2026-12-06: `MeshFxTest` 9/9 locally (plain javac + JUnit, no Gradle: this sandbox cannot reach the Maven hosts). Gradle build, GameTests and clients: see the CI run for this commit.

**Decisions** — New branch for L2 (L1 stays reviewable in #28). Cel key light is half world (from above) and half from the viewer so a shape's visible side always reads. Outline width is constant up to 4.5 blocks, then grows with distance. Legacy moves keep their 0.8.1 shapes, re-skinned only; their real rebuild is L6 / step 1.2.

**How to run** — Java 21. `./gradlew build` (JUnit + checks), `./gradlew :neoforge:runGameTestServer`, `./gradlew :fabric:runBenchClient` / `:neoforge:runBenchClient` (unattended screenshots in `<loader>/run-bench/screenshots/fairycraft-bench/auto/`), or the gallery datapack and `/fc vfx lance`.
