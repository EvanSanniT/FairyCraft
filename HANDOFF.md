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

## Next
- Brad or Evan: `/edolas city build` in a test world, then `/edolas city tp`, and send screenshots.
- Phase B: blockout of the districts and the palace as templates (`tools/art/edolas/make_royal_city.py`), placed
  after the groundwork.

## Tests
- `RoyalCityRulesTest` (8 tests) passes, run with javac and the JUnit console launcher (gson on the classpath).
- Gradle build not run: this sandbox cannot reach the NeoForge/Fabric/Architectury Maven servers. `RoyalCity`,
  `RoyalCityData` and the hooks need Minecraft classes, so they have not been compiled. Please build on CI.
- Not run in game: the site search, the placement, the timing and the protection.
