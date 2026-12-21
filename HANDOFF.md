# HANDOFF: Edolas Royal City (terra/step-2.1-royal-city)

**Goal:** build the Royal City in Edolas (step E2.1). Brad, Dec 21: "Plan the Royal City".
**Base:** `main` at ada4baa. **Last agent:** Claude, 2026-12-21.

## Done
- Plan: `docs/terraforming/edolas/ROYAL_CITY.md`. It covers what already reads the city box, an original design
  (lacrima city, four districts round a central plaza, palace quarter north, undercity, rooftop parkour), phases A-E
  and four open decisions.

- Phase A (Brad: "Start Phase A", with the plan's proposals): `world/edolas/city/RoyalCity`, `RoyalCityData`,
  `RoyalCityRules`, `data/arcaneguilds/edolas/royal_city.json`, hooks in `ArcaneGuilds` (tick, `/royalcity`,
  block and explosion protection, reset) and `EdolasSpawn` (`/edolas city`). Details in the plan's "Phase A as built".
  Command docs updated.

- Phase B (Brad: "Start Phase B"): the blockout as boxes in `royal_city.json`, from
  `tools/art/edolas/make_royal_city.py`, placed by `RoyalCity` after the groundwork. Layout version 2. Details and
  preview renders in the plan's "Phase B as built".
- Layout pass (Brad: "Denser city", "very indepth" buildings, parkour above the palace): infill rows, layered
  buildings with pitched roofs, the Spire Climb parkour. Layout version 3. See the plan's "Layout pass".

## Next
- Brad or Evan: `/edolas city build` in a test world, then `/edolas city tp`, and send screenshots.
- Brad: play the Spire Climb in game and say which jumps are too hard or too easy.
- Phase C: wire the Spire Climb timer and checkpoints, the bosses, raid hangar, black market dealer, faction NPCs, patrols, parkour and quest spots to the
  layout's spots.

## Tests
- `RoyalCityRulesTest` (14 tests) passes, run with javac and the JUnit console launcher (gson on the classpath).
- Gradle build not run: this sandbox cannot reach the NeoForge/Fabric/Architectury Maven servers. `RoyalCity`,
  `RoyalCityData` and the hooks need Minecraft classes, so they have not been compiled. Please build on CI.
- Not run in game: the site search, the placement, the timing and the protection.
