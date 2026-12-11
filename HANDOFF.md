# HANDOFF: Dragon Slayer Roars look (branch `magic/roar-voxel-breath`, PR 90)

Last agent: Codex (2026-12-11).

- **Done:** Took over PR 90 at `0f41a91`. Replaced the cube clusters, rays and surrounding rods with a shared pixel-puff renderer at 04d127f. After the software preview, this checkpoint spreads eight larger puffs along each stream for clearer silhouettes at range. Fire, Iron and Lightning share motion and use six original 16×16 silhouettes across three palettes.
- **In progress:** Verify this checkpoint with the full CI screenshot bench on Fabric and NeoForge. Inspect the day and night close, side and wide captures.
- **Next:** Make any screenshot-driven corrections, check both loader results, and report on PR 90 for Evan’s review.
- **Tests:** The new renderer is pending CI verification. The prior image iteration’s build, GameTests and both client benches passed in run 48711205878. See [PR 90 checks](https://github.com/EvanSanniT/FairyCraft/pull/90/checks) for the current branch.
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
- Shapes: `common/src/main/java/com/arcaneguilds/magic/client/fx/Step33Shapes.java`, section `// ---- Roars ----`. Frame: origin at the caster's eye, +Z along the cast; `MOUTH_Z`/`MOUTH_DROP` place the mouth. `roar(...)` advances eight separate puffs from the mouth and draws camera-facing 16×16 silhouettes with `drawPuff(...)`.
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
