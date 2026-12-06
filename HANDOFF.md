# Issue 27 · L4 impact and sound
Last agent: Claude, 2026-12-06. [Goal and gate](docs/magic/look-update.md#the-steps). Branch `magic/look-l4-impact`, stacked on L3 (`magic/look-l3-particles` @ c0b25d8, PR #30) → L2 (PR #29) → L1 (PR #28). Nothing merged; merging needs Evan's yes.

**Gate** — You can hear a hit from a miss with your eyes closed, and a heavy hit visibly lands: flash, pause, ring, debris, mark.

**L4 gate: PASS for the visual half (2026-12-06, CI run 47613895491 @ df27a9c).** Bench `impact-close` on Fabric and NeoForge shows a heavy hit landing in order: white flash during the hit pause, then ring + debris + status tint, then falling debris, then the crack and rune marks left behind. The sound half (hit vs miss) is built from distinct stacks (HIT/HEAVY sharp, MISS dull) but CI has no audio: Evan should listen in game (`/fc vfx impact`, or cast at a mob and then at the air).

**Done**
- Pure, unit-tested (`magic/client/fx/`): `Decals` (32 ground marks: scorch, crack, frost, splash, star, slash, rune, claw; fade over the last 30%; same mark refreshes instead of stacking), `Debris` (48 outlined cel chunks in the move's material that fly, tumble, bounce on the ground and shrink away), `Impacts` (shockwave rings, hit-flash alpha with status tints frost/burn/shock/curse, `Pause` ≤3 ticks, `Shake` ≤0.3° for 4 ticks within 6 blocks).
- Art: `tools/art/fx/make_decals.py` → `textures/fx/decals.png` (original, generated). New `DECAL` render type (world-lit, view-offset layering) drawn after ink.
- `ImpactFx` (client): heavy hit = flash on the struck entity + status tint, 3-tick hit pause of magic effects (fx clock; server time never pauses), ground ring, 7 debris (4 Balanced, 0 Minimal), mark, shake. Normal hit = flash + small mark. Miss = dull sound + small mark near ground. Clash = two-colour sparks + clang.
- `SoundStacks` (client): windup / release / impact / end layers per move from vfx-specs (layered vanilla events, ±8% pitch), shared HIT, HEAVY, MISS, CLASH, FIZZLE stacks, far tail 16–48 blocks for big moves. The server no longer plays the tell cue; every client plays the stacks from the fx messages it already gets.
- Hit vs miss: the client remembers hits per caster+move; a strike that ends with no hit plays MISS once per cast.
- Server: `Casting` sends a `clash` fx phase when the Ice-Make Shield stops a projectile (same payload, protocol 8 kept).
- Camera shake hooks: NeoForge `ViewportEvent.ComputeCameraAngles`, Fabric `CameraShakeMixin` on `Camera.setup`. Off with reduced motion or `/fc shake off`.
- Bench: `/fc vfx impact` (heavy earth hit at 10 blocks, heavy demon hit at 15, normal purple-flame hit at 3, a miss, a clash); captured beats show stages 40/0/3/6/16 ticks after the hits. AutoBench jobs `impact-side`, `impact-close`; CI prints them.
- JUnit: `ImpactsTest` (10). Local plain fx core: 34/34.

**In progress** — Nothing. Waiting for Evan's review of the L4 PR.

**Next** — L5 poses, callouts, silhouette (`magic/look-l5-poses`).

**Tests** — 2026-12-06 GitHub Actions run 47613895491: build ✓ (both loaders), JUnit ✓, NeoForge GameTests 24/24 ✓ (new `magicHitsMobsButNotNpcsOrPets`), Fabric and NeoForge bench clients ✓, budget ✓. Local plain fx core JUnit 34/34.

**Answered by Evan (2026-12-06)** — (1) Yes, magic hits passive and neutral mobs too: `Casting.enemy` now allows any mob except villagers/NPCs (Bellwake quest actors), armor stands, invulnerable mobs and the caster's own pets; GameTest `magicHitsMobsButNotNpcsOrPets`. (2) Yes, walls are solid MeshFx shapes with server hitboxes, not blocks.

**Decisions** — Hit pause freezes our magic effects (particles, debris, rings, flashes) for 3 ticks, not entity animations: freezing vanilla entity animation needs invasive mixins on both loaders. Hit flash is an additive glow hull over the struck entity's box rather than a recolour of its model, for the same reason. Sounds are client-side layered vanilla events by id (no new registry entries yet; custom sounds come later). Shield "crack" visuals on each blocked hit are left for the hero-slice shield rebuild in L6. The slot-2 edge vignette is part of the HUD work in L6.

**How to run** — Java 21. `./gradlew build`, `./gradlew :neoforge:runGameTestServer`, `./gradlew :fabric:runBenchClient` / `:neoforge:runBenchClient`, or in game `/fc vfx impact`, `/fc shake off`, `/fc effects balanced`.

---
Previous step (L3) passed its gate on CI run 47611357303; see PR #30.
