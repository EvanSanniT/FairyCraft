# HANDOFF: step 2.20 movement forms look and feel

**Goal (Evan, Dec 12 2026):** make the movement forms look better and change how you move.
1. Fire Thrust looked out of place next to the other magic: redo it with the shared VFX toolkit (seal, outlined cel
   flame, our own particle sprites, scorch decal) instead of plain glow balls.
2. Heavenly Body (Meteor) hovers slightly above the ground and floats up 1-block ledges like riding a horse.
3. Forms that ride something (Card Glide, Doll Ride; Earth Slide's slab too) hover above the ground.
4. Evan picked "All five ideas" (Dec 12, 17:19 UTC): Wind air jump + wind burst, Lightning afterimages and
   crackle on fast turns, Fire landing embers, Water skating on water, Earth heavy grounded steps with cracks.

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

- Five ideas (commit after 5f7969b): HoverMotion adds Wind Ride's one air jump (resets on landing) and Water
  Ride skating (held 0.05 above the surface, sneak to dive). TravelFx `feel()`: wind burst on any sudden lift,
  green crackle + spark sprites on High Speed sharp turns, Earth Slide crack decals + chips every 1.2 blocks;
  Lightning Travel yellow afterimages along the bolt + spark sprites; Fire Thrust landing embers, scorch and ring.
  Earth Slide no longer hovers (Evan picked heavy, grounded steps) and gets +0.4 knockback resistance.

## In progress / Next
- Check CI (build, JUnit, GameTests, bench screenshots `travel-held`, `travel-taps`) and fix anything.
- Show Evan screenshots; then the other forms' ideas he picks.

## Tests
- Claude's sandbox cannot reach maven.architectury.dev / neoforged / fabricmc, so nothing was compiled locally.
  CI on push is the build of record (see the Actions run for this branch).

## Decisions and open questions
- Hover is real movement (camera rises too), done client-side because players move themselves in Minecraft.
- Earth Slide: grounded and heavy (it hovered in the first commit; reverted once Evan picked heavy steps).
- "Iron" in the Earth/Iron idea: no Iron school has a movement form yet, so only Earth Slide got it.

## How to run
- `./gradlew build`, `./gradlew :neoforge:runGameTestServer`, `./gradlew :neoforge:runClient`
- In game: Prestige II Heavenly Body / Card / Seith / Fire mage, press V (or B) for the movement form.
