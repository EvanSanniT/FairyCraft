# HANDOFF: step 2.20 movement forms look and feel

**Goal (Evan, Dec 12 2026):** make the movement forms look better and change how you move.
1. Fire Thrust looked out of place next to the other magic: redo it with the shared VFX toolkit (seal, outlined cel
   flame, our own particle sprites, scorch decal) instead of plain glow balls.
2. Heavenly Body (Meteor) hovers slightly above the ground and floats up 1-block ledges like riding a horse.
3. Forms that ride something (Card Glide, Doll Ride; Earth Slide's slab too) hover above the ground.
4. More ideas for the other forms are proposals only (Evan to pick), see Decisions.

**Last agent:** Claude, 2026-12-12

## Done
- `TravelModes.hover(look)`: meteor 0.45, card 0.5, dolls 0.5, earth_slide 0.3 blocks; `HOVER_MAX` 0.5 (vanilla kicks
  players floating > ~0.6 blocks for 4 s), `HOVER_STEP` 1.0. Server resets fall distance while hovering.
- `client/HoverMotion` (ClientTickEvent.CLIENT_PRE): on the mage's own client, probes the ground under the body
  and one stride ahead (keys, else velocity), eases the mage to the hover height, lifts over ledges up to 1 block,
  leaves taller walls and real drops alone, counts as on-ground for speed/jumps. Others see the real position.
- `TravelFx`: Fire Thrust rewritten (Fire seal on the ground, heat ring, scorch decal, outlined flame-tongue jet that
  follows the mage's feet while flying, FIRE flame/ember sprites). Meteor redrawn (outlined star disc under the feet,
  orbiting outlined stars, school palette white/pale blue, star sprites trail). Card, dolls and earth slab drawn
  under the hovering feet with a ground glow. Tap payload now passes the owner id to the client.
- `Primitives.star(points, inner)`; `ImpactFx.scorch(...)`; bench raises hovering stand-ins.
- Tests: `Step220RulesTest`, `client/fx/StarMeshTest`.

## In progress / Next
- Check CI (build, JUnit, GameTests, bench screenshots `travel-held`, `travel-taps`) and fix anything.
- Show Evan screenshots; then the other forms' ideas he picks.

## Tests
- Claude's sandbox cannot reach maven.architectury.dev / neoforged / fabricmc, so nothing was compiled locally.
  CI on push is the build of record (see the Actions run for this branch).

## Decisions and open questions
- Hover is real movement (camera rises too), done client-side because players move themselves in Minecraft.
- Earth Slide hovers too (Claude's reading of "if you're riding something"); easy to drop.
- Proposed, not built: Wind ring underfoot + double-jump lift, Lightning afterimages, Fire embers on landing,
  Water skating on water, Earth/Iron heavy cracked steps.

## How to run
- `./gradlew build`, `./gradlew :neoforge:runGameTestServer`, `./gradlew :neoforge:runClient`
- In game: Prestige II Heavenly Body / Card / Seith / Fire mage, press V (or B) for the movement form.
