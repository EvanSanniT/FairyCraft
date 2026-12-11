# HANDOFF: Dragon Slayer Roars look (branch `magic/roar-voxel-breath`, PR 90)

Last agent: Codex (2026-12-11).

- **Latest request:** Evan approved the three elemental looks and asked for a more continuous stream. This checkpoint emits fourteen closer puffs and stretches them only along the cast. The local software preview shows the puffs overlapping down the stream. The original silhouettes, colors and cast timing are retained.
- **Verified:** Stream commit `343453f` passed the Gradle build, GameTests and both screenshot benches in [CI run 48829094882](https://github.com/EvanSanniT/FairyCraft/actions/runs/48829094882).
- **Visual review:** Inspected close, side and wide captures in day and night for all three Roars on [Fabric](https://github.com/EvanSanniT/FairyCraft/actions/runs/48829094882/artifacts/16550081614) and [NeoForge](https://github.com/EvanSanniT/FairyCraft/actions/runs/48829094882/artifacts/16549836847). The mature impact stream overlaps while the release still shows the puffs forming. Reduced effects were checked in a local software preview. The geometry probe measured 1,282 Fire, 1,360 Iron and 1,236 Lightning peak quads. Per-Roar frame times remain unmeasured.
- **Previous checkpoint:** Took over PR 90 at `0f41a91` and replaced the cube clusters, rays and rods with six original 16×16 silhouettes across the three palettes. The previous eight-puff spacing was verified in [CI run 48805345540](https://github.com/EvanSanniT/FairyCraft/actions/runs/48805345540).
- **Next:** Evan’s visual review on [PR 90](https://github.com/EvanSanniT/FairyCraft/pull/90). A moving-player playtest would check mouth alignment from both player views.
- **Decisions:** The handoff's reference description was used because no image was visible in the current chat. The alpha-blended sprite spans keep their color against daytime sky. Reduced effects retain the puff chain and omit small drift and rotation. The workflow publishes a compact Roar screenshot subset alongside the existing comprehensive bench output.

## The ask (Evan's words)
- "The roars look terrible ... they do not look elemental at all; they need to be way more detailed and look like their element."
- "They need to look more breathe like."
- With a reference picture (Evan will paste it to you): "they need to look like breathe attacks, similar to that but still look 'relative' to how other magic looks in the server."
- The reference shows a Minecraft player breathing fire: a chain of **pixel-art flame puffs** (16x16-texture style, bright yellow-white centres, orange rims, a few red pixels), small at the mouth and **growing** as they fly, with small gaps between puffs, fully lit (glowing), no outlines, ending in a blocky fireball. It reads as a stream *coming out of the mouth*, not a cloud.
- Still not right after 5 rounds by Claude. Evan's verdict on the last one (blocky cube-cluster puffs, PR 90 head 0ec6f5e) was to hand it to you.

## What exists (all visual only; damage, cone and clash logic are done and tested)
- Moves: `fire_dragons_roar`, `iron_dragons_roar`, `lightning_dragons_roar` (JSON in `common/src/main/resources/data/arcaneguilds/magic/moves/`). Preset `arcaneguilds:dragon_roar`, duration 16 ticks, range 12, half angle 24.
- Preset: `common/src/main/java/com/arcaneguilds/magic/client/FxPresets.java`, search `dragon_roar`. `.world(...)` draws in game, `.bench(...)` draws on the screenshot bench. Both call `Step33Shapes.roar(...)`.
- Shapes: `common/src/main/java/com/arcaneguilds/magic/client/fx/Step33Shapes.java`, section `// ---- Roars ----`. Frame: origin at the caster's eye, +Z along the cast; `MOUTH_Z`/`MOUTH_DROP` place the mouth. `roar(...)` advances fourteen overlapping puffs from the mouth and draws camera-facing 16×16 silhouettes with `drawPuff(...)`.
- Toolkit: `Primitives` (slab, sphere, lance, crystal, blade, prism, ring), `MeshFx` (body/outline/glow), `Materials` (Tile textures, colours, `FULL_BRIGHT`), `FxTarget` sinks (solid/translucent/ink/glow). Style guide and VFX specs: `docs/magic/vfx-specs.md`, `docs/magic/vfx-specs-phase-2.md` (cel shading, ink outlines, custom textures, no vanilla particles).
- Custom particles exist too (`FxParticles`, `MagicFx`), if a sprite/billboard approach suits the pixel-flame look better than meshes. That may be the closest match to the reference: textured, camera-facing pixel-flame sprites that grow along the stream.

## What was tried and why Evan rejected it
1. One flat cone, tinted per element: "not elemental", planks.
2. Cel cones, lances and petals: additive glow washed to white in daylight; petals edge-on.
3. Smooth billowing spheres: big balloon blobs, not a stream.
4. Many small inked spheres and flame tongues: read as cartoon blobs.
5. Cube-cluster puffs (current, glowing, no ink on fire and lightning): closest so far, but still not what he wants.
Lessons: additive glow goes white on a bright sky; huge puffs read as clouds; heavy ink on small pieces looks like a mess; the stream must stay narrow and visibly start at the mouth.

## How to see your work
- CI (`.github/workflows/ci.yml`) runs the screenshot bench on every push to `magic/**` (about 25 min). Contact sheets are printed in the bench job log as base64 between `=====FCIMG <name>=====` markers. Useful: `close-fire_dragons_roar-day-release`, sheets `moves-wide-release`, `moves-wide-impact`, `moves-night` (5 columns, tiles in alphabetical move-id order).
- Locally: `./gradlew :fabric:runBenchClient` (see ci.yml for the options.txt it writes).

## Rules
- Original assets only, canon move names only. Magic never changes terrain.
- Keep the Roar clash logic (`Casting.roarMayBeAnswered`) and damage untouched.
- Step 3.4 (White, Shadow, Poison Roars) will reuse `Step33Shapes.roar`, so keep one renderer with per-element palettes.
- Push checkpoints to this branch and keep this file current. Don't merge, tag or release; Evan says yes on PR 90.
- Report with AGENTS.md section 7, and end with numbered recommendations, saying which one or two you recommend.

## Claude touch-up (Dec 11, Evan asked Claude to do it, not Codex)
Evan: the Roars are "basically perfect" but should look a bit more like the other magic. Kept the pixel flame
stream; added in `Step33Shapes.roar`: a soft glow sphere on every other puff (not on low settings) so the breath
shines at night, and glowing magic-circle rings + rune ticks at the mouth while the breath starts. No ink outlines
on the puffs. Pull before editing Step33Shapes.
