# HANDOFF: Edolas E1.1, dimension and worldgen data

- **Step:** E1.1 in `docs/terraforming/edolas/PLAN.md` (proposal on branch `terra/edolas-plan`, waiting for Evan's yes). Goal: an `arcaneguilds:edolas` dimension with a lime sky, a mainland and a floating-island band, and beds that don't work.
- **Last agent:** Claude, 2026-12-11
- **Done:** branch opened from `main` @ e6e35bf
- **In progress:** first build check (sandbox network just opened to the NeoForge, Fabric and Architectury Maven servers)
- **Next:**
  1. `dimension_type/edolas.json`
  2. Biomes (5 generated + `fallen_isles`) with the Edolas colours
  3. `noise_settings/edolas.json`: mainland + raised floating-island band
  4. `dimension/edolas.json` + `ResourceKey<Level> EDOLAS`
  5. Tests: JUnit for JSON and keys, server start on both loaders
- **Tests:** not run yet
- **Decisions and open questions:** Edolas is not on the roadmap yet. Nothing goes to `main` without Evan's yes.
- **How to run:** `./gradlew build`, then `/execute in arcaneguilds:edolas run tp @s 0 200 0`
