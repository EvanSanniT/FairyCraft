# Phase 1 look update: making magic look good

Evan approved this direction on 2026-12-06. It runs **before step 1.2** of the [implementation plan](codex-implementation-plan.md) and ships as the **0.8.2** modpack release. The quality bar is still the [visual style guide](visual-style-guide.md) and the [VFX specs](vfx-specs.md). This file says in what order to build it, what was added on top, and the limits that keep servers smooth.

Concept renders are in [`media/look-update/`](media/look-update/). They come from a 3D web renderer that uses the same technique (two-tone cel shading, inverted-hull ink outline, glow). They are mockups, not in-game screenshots.

## Why 0.8.1 still looks flat

- All 13 moves are drawn in `magic/client/LedgerEffects.java` from tapered "rods" and quads with `RenderType.debugQuads()`: no lighting, texture, blending, outline or glow.
- Magic code uses one vanilla particle type and 11 vanilla sounds. There are no seals, decals, hit pause, cast poses or cooldown HUD.
- None of the 17 toolkit pieces in style guide section 6 exist. The old plan built them inside step 1.2, after a large data refactor, so visuals kept slipping.

**Rule from now on:** no `debugQuads` and no hand-rolled particles in magic code. A build check enforces it from step L2.

## Art rules Evan confirmed

1. **Our own particles, not Minecraft's.** Every spark, flake, flame and puff in magic is an original 16×16 pixel sprite in the school's palette, with the same dark ink outline (`#16121F`) as the spell shapes, registered as a FairyCraft particle type. No vanilla particle types in magic effects.
2. **Our own shape textures.** Spell meshes use original 16×16 textures per element (faceted ice, purple flame, veined stone, cracked violet and so on), two-tone cel shaded with an ink outline and full-bright glow parts.
3. **Every move, every phase.** All 40 Phase 1 moves, and later the Phase 2 and Phase 3 moves, are built on this toolkit.
4. **Everyone nearby sees every spell.** Effects are drawn by every player's game within 64 blocks, from one small cast message. Only screen shake, FOV kick and the HUD are personal to one player.
5. **Original assets only**, as AGENTS.md requires.
6. **Magic hits mobs, never terrain** (Evan, 2026-12-06). Moves affect mobs (and players with PvP on) but never break, place or replace blocks. Walls are shapes with hitboxes; world reactions are decals.

First particle set (drawn for the renders, redraw at final quality in L3): ice glint, frost flake, ice shard, purple flame, gold ember, rune, rock chip, dust puff, ore spark, demon wisp, dark star. See [`media/look-update/particle-sheet.webp`](media/look-update/particle-sheet.webp). `00_shield_0.8.1.webp` is a redraw of what 0.8.1 renders today, for comparison.

## The steps

Each step uses the AGENTS.md loop: a shared branch, `HANDOFF.md`, checkpoints, and a report to Evan. Every step ends with screenshots from the L1 bench.

| Step | Branch | What gets built | Gate (it is not done until this passes) |
| --- | --- | --- | --- |
| **L1 Look-dev bench** | `magic/look-l1-bench` | `/fc vfx <move>` replays any move at a dummy with pause, tick-step and ¼ speed. A flat gallery test world with dummies at 3, 10 and 15 blocks, and day, dusk and night presets. Camera presets (caster, side, 10 blocks) and a one-key five-beat screenshot set. Capture the 0.8.1 "before" set for all 13 moves. | One command plays any move and saves its five-beat screenshots by day and by night. |
| **L2 Render core** | `magic/look-l2-render-core` | `FxRenderTypes`, `MeshFx` (lance, crystal, blade, sphere, ring, slab, wall, petal) with two-tone cel shading, an inverted-hull ink outline and glow parts, and `Materials` (original texture, shade and ink colours per element). Remove `debugQuads` from magic and add the build check. | On the bench, an ice lance in game matches the concept render: two tones per face, an unbroken outline, a full-bright core. |
| **L3 Seals, particles, trails** | `magic/look-l3-particles` | The 20 school seals (6 SVGs exist in `tools/art/circles`, draw 14), `CircleRenderer` (spin-in, two-layer counter-spin, pulse, fizzle), `FxParticles` with our sprites and 2 to 4 frame animations, `TrailRenderer`, `BeamRenderer`, `FxBudget`. Built as `fx/Seals`, `fx/FxParticles` (our own pooled system, not vanilla particle types, so the caps hold), `fx/Trails` and `fx/FxBudget`; hits send a `hit` fx phase instead of vanilla particles. | From 15 blocks you can name the school from its seal, and 4 players casting stay under the particle caps. |
| **L4 Impact and sound** | `magic/look-l4-impact` | `HitFlash`, `HitPause` (client only), `ScreenFx` shake, `ShockwaveRenderer`, debris, `Decals`, status tints, clash sparks, a 3-layer sound stack per move (layered vanilla sounds in `sounds.json` for now) and far-away sound tails. | You can hear a hit from a miss with your eyes closed, and a heavy hit visibly lands: flash, pause, ring, debris, mark. |
| **L5 Poses, callouts, silhouette** | `magic/look-l5-poses` | `CastPoses` (fist-on-palm, palm thrust, overhead raise, two-hand charge, sword slash) in first and third person, first-person hand seals, move callouts, the casting silhouette and the out-of-mana fizzle. | A second player can tell which school and move is coming from your pose, seal and silhouette before it fires. |
| **L6 Hero slice and HUD** | `magic/look-l6-hero-slice` | Ice-Make: Shield, Purple Rain and Soul Extinctor rebuilt to final quality (defensive, AoE and beam cover the whole toolkit), plus the two-slot HUD with cooldown sweep and the Ethernano bar. | **Evan plays them and says "this is the look".** Then release 0.8.2. |

After L6, the rest of Phase 1 continues on the toolkit:

- **Step 1.2 (#10)** first rebuilds the other 10 existing moves on the toolkit, then does the data-driven refactor. Each move's look moves into its JSON `visual` block.
- **Steps 1.3 and 1.4 (#11, #12)** add the 28 new moves using only the toolkit, and the pick screen gains Try before you pick.
- **Step 1.5 (#22)** server work does not depend on this and can run in parallel.

## Enhancements that made the cut

| Enhancement | What it does | Cost |
| --- | --- | --- |
| Move callouts | The move name flashes on screen in school colours as you cast. Other players see a small name tag over your head for 1 s. | Text only |
| Hit stop and impact stars | 2 to 3 tick freeze, white flash and an outlined star burst on heavy hits. | Tiny |
| Release punch | 1 to 2 frames of speed lines and a small FOV kick when a move fires. Off in reduced motion. | Tiny, caster only |
| Status tints | Frost crust when frozen, purple flicker when burning, sparks when shocked, on the hit-flash overlay. | Tiny |
| Clash sparks | A two-colour spark burst and a distinct clang when a move hits a shield or wall, or two moves meet. | One burst |
| World reactions (visual only) | Frost on grass, steam when fire hits water, cracks from earth moves, darkened ground from demon magic. Decals and puffs only, never real block changes. | Capped decals |
| Casting silhouette | **Only while casting**, your outline glows in your school colour and particles pull into your hands. Gone when the move ends. | One outline pass during a cast |
| Out-of-mana fizzle | At 0 Ethernano the seal sputters and cracks with a dull sound and grey smoke for 1 s. | Tiny |
| Far-away sound tails | Big moves add a quiet echo layer heard to 48 blocks. | One sound |
| Seal signatures | Each school's seal has its own glyph ring, reused on its HUD slots, Ledger page and pick screen. | Art only |
| Try before you pick | The pick screen's Try button opens a small practice arena with a dummy where you cast that school's **two starter moves only**. Players never see the rest of a school's move pool. | One practice area |
| Starter balance sheet | Dev-only sheet of all 40 starter moves (damage, cost, cooldown, range, DPS, hits to defeat a player). A JUnit test flags any move more than 15% off the median of its role. Players never see it. | None in game |
| Shader-pack bloom | With Iris shaders on, glow parts become emissive and bloom. Without shaders, nothing changes. | None |

**Later, after Phase 1:** a guided first five minutes for new players (arrive, pick a school, first job). Not part of this work.

## Left out on purpose

| Idea | Why |
| --- | --- |
| Real block changes (freeze water, melt snow, burn grass) | Server work, griefing risk, save changes. Visual-only reactions cover it. |
| Dynamic light from spells | Needs a light mod and costs frame time. |
| Particles that collide with blocks | CPU cost per particle. Ours follow a fixed arc and fade. |
| Full-screen tints and weather | Tiring and bad for photosensitive players. A small edge flash on slot 2 stays. |
| Long particle clouds and smoke walls | They hide the fight and pile up. Lingers stay under 1 s; decals do the remembering. |
| Ragdolls and custom mob knock-back animations | Fights vanilla mob AI and adds a dependency. |

## Performance budget (hard limits)

These replace style guide section 9. Check them on the bench and on a test server with 4 players casting. A move that goes over is not done.

**Server**

- The server never spawns, ticks or simulates visuals.
- At most 3 `CastFx` messages per cast (cast, impact, end), about 32 bytes each, sent to every player within 64 blocks so they all see the effect. No per-particle messages.
- Casting stays under 1 ms per tick (p95) with 4 players casting non-stop.
- Server config: effect broadcast range (default 64).

**Each player's game**

| Limit | Cap |
| --- | --- |
| Particles per cast (heavy moves) | 60 (90) |
| Live particles from one player | 150 |
| Live magic particles in total | 600 |
| Live spell shapes / faces per shape | 40 / 400 |
| Ground decals (fade after 10 s) | 32 |
| Extra frame time while casting | 2 ms |

Over a cap, `FxBudget` thins the oldest and farthest effects first. Your own casts and moves aimed at you always draw in full. Particles and meshes are pooled, so casting allocates nothing per frame.

**Detail by distance:** 0–24 blocks everything; 24–48 shapes, seals, impacts and 30% of particles; 48–64 shapes and seals; nothing past 64.

**Player setting "Magic effects":** Full (default: everything, for everyone's spells), Balanced (half the particles, decals last 5 s), Minimal (shapes, seals, impacts and HUD only). It changes only that player's screen. Separate switches: screen shake, callouts, reduced motion. The vanilla Particles setting also scales our particles.

## Quality gates (every move, every step)

| Check | Pass when |
| --- | --- |
| Readable | Someone 15 blocks away can name the move and see where it lands, day and night |
| On style | Two tones per face, ink outline, glow only on core colours, our own sprites |
| Punchy | Flash, pause, ring, debris and a mark on heavy hits |
| Fair | The visual reach matches the GameTest hit area exactly |
| Balanced | Starter moves within 15% of their role on the balance sheet |
| Comfortable | Reduced motion keeps seal, shape and impact; no shake; fewer particles |
| Cheap | Inside every cap above, and no visual code on the server |
| Clean code | No `debugQuads` and no hand-rolled particles in magic code |
