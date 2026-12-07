# Issue 27 · L7 re-skin the other ten moves (first half of step 1.2, issue #10)
Last agent: Claude, 2026-12-06 (after Codex). [Plan](docs/magic/look-update.md#the-steps) ("After L6, step 1.2 first rebuilds the other 10 existing moves on the toolkit"). Branch `magic/look-l7-reskin`, stacked on L6 (`magic/look-l6-hero`, PR #33) → L5 (#32) → L4 (#31) → L3 (#30) → L2 (#29) → L1 (#28). Nothing merged; merging and the 0.8.2 release need Evan's yes.

**Current checkpoint (2026-12-06)** — Resumed at e053a21 on PR #34. Implement the player render layer on both loaders: main-arm plates follow the punch, horns follow the head, wings and tail follow the torso. Keep the existing original meshes and the established spell budget. Test posed and neutral players in the bench, both arm choices, first-person swings, and the existing build and GameTests. The move spec asks for “the arm visibly changes into metal.” Claude pushed ff8a10d concurrently. It adds main-arm and head transforms; resume from that commit. Remaining work: use the actual player renderer transform and final torso pose, verify animated forms and first-person arm motion.

Claude (same day, after b391f52): added a `forms` bench scene (`LookScenes.Scene.FORMS`, AutoBench jobs `forms` and `forms-side`) with two stand-ins facing the camera, one wearing Iron Bull and punching, one wearing Satan Soul and charging Soul Extinctor, through rest / wind-up / held / release / after. CI prints `forms/forms-day-release`, `forms/forms-day-impact` and `forms-side/forms-day-impact`, plus a `forms` contact sheet. Use it to check whatever player render layer lands next. Claude is not touching the render layer, so Codex can take it without conflicts.

**Gate** — Every one of the ten moves reads at a glance on the bench (`moves-close`, 4 blocks, square to the path) and Evan is happy with them in game.

**Done (CI green on both loaders: run 47674584973 @ c205063)**
- `fx/MoveShapes` (pure geometry, `MoveShapesTest`), drawn from `LedgerEffects.draw()` and `form()`:
  - **Water Slicer**: three low crescent water blades (new `Primitives.crescent`) with glow edges and spray ribbons; a ground lane marker (±1.45, the hit width) during the tell.
  - **Storm Shred**: one upright wind crescent per server pulse (the server sends two strikes 11 ticks apart) with tip streaks; a small spinning crescent at the hand during the tell.
  - **Tornado Shot**: a travelling cone of five spinning wind hoops (gold-tinted every other one), three helix streaks and a gold slug. Drawn per 4-tick flight segment, allowed to reach back behind the segment start.
  - **Homing Shot**: gold slug with a two-layer tracer; the tell puts a spinning lock-on reticle on the locked foe (`t.b`, uses `drawCamera`).
  - **Lightning Magic**: a jagged cel bolt from the hand to the target, re-rolled every tick, two forks, glowing ends, yellow with a violet edge; three tiny bolts crawl round the hand in the tell.
  - **Thunderbolt's Fate**: tell = three cards (Lightning, Reverse Tower, Lovers: original simple glyphs on both faces) floating overhead, fanned then stacking; strike = a violet-gold bolt from 7 blocks up onto the target.
  - **Iron Rock Spikes**: tell = glowing cracks running out on the ground; strike = seven stone spikes snap up leaning in over the target, rubble at the base, sinking in the last 4 ticks of the hold.
  - **Heaven's Wheel: Blumenblatt**: tell = a wheel of twelve swords behind the caster spinning into place; strike = a fan of three swords with white streaks.
  - **Beast Arm: Iron Bull**: plated gauntlet with a fist block, three knuckle horns and a pulsing ready glow (body and first person).
  - **Satan Soul**: flapping bat wings (bones + translucent membranes), two curved horns, a swaying spade tail, faint violet aura; three dark claws in first person.
- Purple Rain (on L6, merged in): bolts arc up and dive, fan out sideways mid-flight and close onto their real lanes, teardrop fireballs, curved purple+gold trails, embers follow the arc. Bench job `rain` films it alone.
- Bench: `moves-close` catalog job; CI prints `moves-close-windup` and one `close-<move>-day-release` frame per move. Frames: project files `magic/look-l7/`.

**Known limits / next ideas**
- Fixed since (92f97c0 to 3b39cc9): forms now attach to the rendered player through `PlayerFormLayer` on both loaders.
- The `moves-close` camera frames the flight path, so effects near the caster sit at the right edge.
- Bench timing drifts a few ticks (real ticks pass while Mesa renders), so beats are approximate.

**Form checks done (Claude, 55dd015 + callout margin, CI green on both loaders)**
- Callouts no longer overlap: `fx/LabelStack` (tests) stacks names in view space, nearest caster lowest, max 4 steps, with a side margin. `CastFx.renderCallouts` uses it.
- Reduced motion: bench job `forms-low` captured on Fabric and NeoForge; every form shape stays (style guide: shapes kept, particles cut).
- Four wearers: bench job `forms-crowd` writes `formcost.txt` (CI prints it after `=====FORMCOST=====`). Mesa software rendering on GitHub runners, so these are upper bounds: Fabric avg 0.23 ms forms / 0.78 ms all magic per frame, NeoForge 0.64 / 1.75 ms. Both under the +2 ms budget on average; single-frame spikes up to ~7 ms on NeoForge look like JIT warm-up (worth a look on a real PC). Forms emit no particles.
- CI now also prints the first-person `hand-beast_arm_iron_bull` and `hand-satan_soul` sheets. Frames: project files `magic/look-l7/forms-checks/`.

**Next** — Show Evan the L7 frames and take his notes (in game: the ten moves, the forms, the L4 sounds). PR #34 (base `magic/look-l6-hero`) is already open. Merging L1 to L7 and releasing 0.8.2 need his yes. Then the data-driven refactor of step 1.2 (#10). Then the data-driven refactor of step 1.2 (#10). Note #10's `TempBlocks` conflicts with the no-terrain rule (AGENTS.md rule 10): walls are magic shapes, never blocks.

**Tests** — 2026-12-06 local: plain fx core JUnit 49/49. Game-side code is only compiled on GitHub (sandbox cannot reach Maven).

Codex implementation checkpoint: ff8a10d was integrated. The player layer samples final posed parts in the entity pass for both skins on both loaders. Rendering still runs through the existing distance/shape cap. The torso carries the wings, tail and aura; head and arm are independent. The main-hand overlay now uses the actual vanilla arm or held-item transform. Previous baseline build and 24 GameTests passed locally. Next: compile this revision, add and capture a bench scene with animated player models, inspect each loader.

92f97c0 passed the local multiloader build, JUnit and all 24 NeoForge GameTests. Claude's 064e27c supplies the animated front and side forms scenes. Codex added a matrix regression for both punching arms and reused the wing, horn and tail work arrays. Next: run that regression and compare the two loaders' in-game captures.

500e3ae passed the multiloader build and GameTests. The original front review frame showed the arm moving, but Soul Extinctor covered the impact camera. Updated the forms fixture to pose the actors without firing a beam, turn and crouch the Demon, show a left-arm beat, and capture the actual first-person swing of each form. Next: view the focused five-beat sets on both loaders and check performance.

a670256 passed 54/54 JUnit and 24/24 GameTests, and the NeoForge client produced the first-person and third-person sets. The third-person punch and crouch and the first-person knuckles and claws have been visually inspected. Use filesystem-safe move names in the hand-shot directories for Windows and Actions artifacts. Remaining verification: Fabric reduced-motion captures and measured four-wearer frame cost.

The local NeoForge hand frames confirm the empty-hand gauntlet and claws follow the swing. Added a held-item final beat to exercise the other vanilla render path, allowing time for the equip animation, and set the test HUD to the corresponding school. These fixtures run only in the disposable automated bench.


## L7 review checkpoint — Codex, 2026-12-07

Resumed at 6c917e4 (issue #27, PR #34). Inspected the ten NeoForge daylight release frames from [push run 47688917011](https://github.com/EvanSanniT/FairyCraft/actions/runs/47688917011). The camera clips Water Slicer, Satan Soul and part of Tornado Shot at the right edge and Iron Rock Spikes at the bottom. Use the forms and side views for transformations. Static frames cannot establish live readability or sound.

Tests: recorded build, GameTests and both loader benches passed at 6c917e4. No local rerun or gameplay change in this review. To reproduce the numbers, open screenshots/fairycraft-bench/auto/formcost.txt inside each bench artifact on that run. Four form draws per frame: Fabric (89 frames) averaged 0.287 ms for forms and 1.257 ms for all magic world rendering, peak 5.070 ms for magic; NeoForge (82 frames) averaged 0.411 and 2.094 ms respectively, peak 9.781 ms. The latter average exceeds 2 ms on this runner. These counters time render sections; they do not establish the change in total frame time versus idle.

Next: compare four wearers against an idle baseline on a real client, especially NeoForge. Review all ten moves in motion, the two forms during swings and L4 sounds with Evan. Record feedback before proceeding to the data-driven part of #10.

## Phase 1 L7 full-lane capture — Codex, 2026-12-07

Resumed from 4626b21. AutoBench now records an additional moves-wide catalog on both loaders. The camera is 11 blocks off the caster-to-target lane and looks down toward its midpoint. Compare the same beat in moves-wide and moves-close to distinguish camera clipping from missing spell geometry. Existing cameras and game effects are preserved.

Reproduce with ./gradlew :fabric:runBenchClient or ./gradlew :neoforge:runBenchClient. Inspect screenshots/fairycraft-bench/auto/moves-wide in the resulting bench artifact. At checkpoint time the new renders and CI results are pending. Real-client four-wearer versus idle timing and Evan’s live spell and sound review remain open.
