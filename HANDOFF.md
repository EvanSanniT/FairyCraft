# /rtp lands on dry, open ground
Claude • 2026-12-29 • `server/rtp-surface` • asked for by Brad

**Goal:** `/rtp` never puts anyone in a cave, in the ground or in water, stays clear of every quest and safe land, shows none of FTB Essentials' own text, and counts down as "Warp wild".

`/rtp` belongs to FTB Essentials. We hook into its search (`FtbTravelCommandsMixin`, `FtbTeleporterMixin`); the rules are ours (`quest/RandomTeleport.java`).

## Done
- `promising`: skips sea, river and disallowed spots before any chunk loads; 6 chunks at most per search (it could load 100).
- `ground` / `surface`: from the sky down to firm natural ground; no water, ice, tree tops, ravines, thin crusts or blocks that hurt.
- `allows`: now also quest places set by staff, the Rift Gate, the rifts, the Sky Bank, spawn, and zones in every world.
- Nowhere safe: the player stays, reads why, and it doesn't count.
- FTB's chat lines are hidden; the countdown says "Warp wild".

## In progress
- First full test run.

## Next
- Try it on real terrain with the real FTB Essentials. Docs. Then Brad decides on a pull request.

## Tests
- Compiles. GameTests not run yet.

## How to run
- `./gradlew build`, `./gradlew :neoforge:runGameTestServer`
- `FtbTravelTests` only test anything with FTB Essentials and FTB Library added as `modLocalRuntime` by an init script (`-I`).
