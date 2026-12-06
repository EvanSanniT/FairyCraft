# Issue 27 · L6 hero slice and HUD
Last agent: Claude, 2026-12-06. [Goal and gate](docs/magic/look-update.md#the-steps). Branch `magic/look-l6-hero`, stacked on L5 (`magic/look-l5-poses` @ 74f51dc, PR #32) → L4 (#31) → L3 (#30) → L2 (#29) → L1 (#28). Nothing merged; merging and the 0.8.2 release need Evan's yes.

**Gate** — Evan plays them and says "this is the look". Then release 0.8.2.

**Done (CI fully green on both loaders: run 47624739687 @ 0a537de)**
- `fx/HeroShapes` (pure, tested): **Ice-Make: Shield** = 12 translucent outlined crystal petals in the guard oval that snap open (ease-out-back, 3 ticks), a shimmer sweeping round every 10 ticks, a glowing crystal heart, dark cracks after the first blocked hit, and a shatter (20 ice shards + frost puff + frost mark) when it breaks or ends. **Purple Rain** = violet cel fireballs with gold glowing cores and three flickering flame tongues; struck targets keep licking purple flame for 3 s (visual only). **Soul Extinctor** = a black orb with a violet rim that grows during the tell while dark motes are drawn in, a black cel-core beam inside violet glow layers, and a dome blast where it ends (dark core that swells and collapses in a violet shell) with a ring, rune mark, heavy sound and shake.
- `SpellHud`: two slots right of the hotbar with the school's seal (outer ring + emblem) as the icon, a radial cooldown sweep in the edge colour, the Ethernano cost, a 3-tick flash when ready, the cast key on the slot it fires, a padlock for an empty slot, and a slim school-coloured Ethernano bar with a shimmer that flashes red on a failed cast. The old left panel stays for level and Jewel.
- Client tracking: shield hits counted from `clash` messages; shield `end` → shatter; Soul Extinctor `strike` → dome.
- Bench: `/fc vfx hero` (three stand-in casters: shield, Purple Rain at the 10-block dummy, Soul Extinctor; beats = charging, firing, impact, cracks and burns, shatter). AutoBench jobs `hero` (three-quarter camera), `hero-front` (behind the casters), `hud` (last: survival mode, a fake Demon state so the HUD shows over the hero scene). CI prints them.
- JUnit: `HeroShapesTest` (5). Local plain fx core: 44/44.

**In progress** — Evan's first feedback (Dec 6): Ice-Make Shield was too small, so it is now a floating ice wall (`HeroShapes.iceWall`): 2 wide on tap, 3.2 on hold, 2 tall, bottom 0.25 above the ground, five turned facets, leaning crystals on top, icicles below, side spikes, cracks and a shatter across its width. The server hitbox (`IceGuard`) is that exact rectangle (constants HEIGHT, LIFT, REACH, WIDE, NARROW). Shield GameTests centre the caster and use skyAccess so the bigger wall fits the test box. A 3.2-wide wall falls back to 2 wide in tight spaces and needs about 2.3 blocks of headroom. Waiting on Evan to play the three moves again. Frames: project files magic/look-l6/ice-wall/.

**Next** — Ask Evan to play the three moves and say whether "this is the look". Only after his yes: merge the stack (#28 → #32, then L6) and run the Release workflow for 0.8.2.

**Tests** — 2026-12-06 local: plain fx core JUnit 44/44. Game-side code is only compiled on GitHub (sandbox cannot reach Maven).

**Decisions** — Gameplay of the three moves is unchanged (Purple Rain still fires its five bolts as one fan, so the visuals don't stagger them 2 ticks apart like the spec's first draft). The HUD cooldown sweep is drawn pixel by pixel in the GUI (no custom shader). The form-timer ring around the slots is left for when Take Over forms get their own timers (step 1.2+).

**How to run** — Java 21. `./gradlew build`, `./gradlew :neoforge:runGameTestServer`, `./gradlew :fabric:runBenchClient` / `:neoforge:runBenchClient`, or in game `/fc vfx hero`.

---
Earlier steps: L5 PR #32 (gate run 47615321743), L4 PR #31 (47613895491), L3 PR #30 (47611357303), L2 PR #29 (47609406695).
