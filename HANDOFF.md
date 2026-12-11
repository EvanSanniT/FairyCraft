# HANDOFF: Edolas E1.1, dimension and worldgen data

- **Step:** E1.1 in `docs/terraforming/edolas/PLAN.md` (proposal on branch `terra/edolas-plan`, waiting for Evan's yes). Goal: an `arcaneguilds:edolas` dimension with a lime sky, a mainland and a floating-island band, and beds that don't work.
- **Last agent:** Claude, 2026-12-11
- **Done:**
  - `tools/worldgen/edolas_worldgen.py` generates every Edolas JSON (edit the script, not the JSON)
  - `dimension_type/edolas.json`, `dimension/edolas.json`, `worldgen/noise_settings/edolas.json`
  - 6 biomes: sycca_coast, royal_plains, hollow_woods, lacrima_highlands, sky_isles (y 180-300 band), fallen_isles (registered, not generated)
  - `Edolas.java` keys; `EdolasDataTest` (JUnit); `EdolasTests` (NeoForge GameTests)
- **In progress:** first `:neoforge:runGameTestServer` run with the Edolas GameTests
- **Next:**
  1. Fix anything the GameTests find
  2. Fabric server start check, then `./gradlew build`
  3. Look-dev: fly over at y 200 to tune the island density (`ISLAND_BIAS`) and mainland height
- **Tests:** `:common:test --tests '*EdolasDataTest*'` 6/6 passed. GameTests: running.
- **Decisions and open questions:** Edolas is not on the roadmap yet. Nothing goes to `main` without Evan's yes.
- **How to run:** `./gradlew build`, then `/execute in arcaneguilds:edolas run tp @s 0 200 0`
