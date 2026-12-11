# HANDOFF: Edolas E1 exit gate

- **Step:** the E1 exit gate in `docs/terraforming/edolas/PLAN.md`. This branch merges every E1 step (E1.1 through E1.6) so they can be checked together. Merge the step branches to `main` in order: E1.1, E1.5, E1.4, E1.6, plus E1.2 and E1.3. This branch only adds the load test and these results.
- **Last agent:** Claude, 2026-12-11
- **Done:**
  - Merged E1.2 and E1.3 into E1.6. Only `ModRegistry` (creative tab lines) and `en_us.json` conflicted: both add lines at the same spot, so keep both sides.
  - `EdolasLoadTests`: an opt-in TPS GameTest (`-Dfairycraft.edolasTps=true`)
- **Exit-gate results (2026-12-11):**
  - [x] **Both loaders build and run:**
    - `./gradlew build` ✓
    - NeoForge GameTests 196/196 ✓ (rerun after the fix)
    - Fabric and NeoForge clients enter Edolas headless with no errors from the mod; sky cost 0.042 / 0.037 ms
  - [x] **0.8.x save loads:**
    - The world came from running `main` (0.8.9) GameTests: 7 guilds, 251 players with mod data across 26 schools, Bellwake halls
    - Opened on a NeoForge dedicated server with this branch, then `save-all` and stop
    - Guild data NBT (guilds, Jewel, ports) identical
    - All 251 players' mod data identical
    - Bellwake loads
    - Edolas is added to the old world (`arcaneguilds_edolas.dat` and region files created) and its arrival point resolves
  - [x] **TPS with 10 players spread across Edolas** (640 blocks apart around the arrival point, 4 CPUs in the build container):
    - 20.00 TPS while terrain generated for 60 s
    - 20.00 TPS steady at 1.2 mspt, with 3,681 Edolas chunks loaded
    - Caveat: the test players stand still and have no client, so this is a best case. Real players walking (constant generation) and future E3 mobs will cost more. Repeat it on the real server.
  - [x] **Scripted playthrough in a real client, both loaders** (`-Dfairycraft.benchEdolasOnly=true` on `runBenchClient`, after the sky shots):
    1. `/edolas gate set` builds the ring around the player, who walks through into Edolas (the EDOLAS title and first-visit warning show)
    2. The player stands at the arrival point
    3. `/spawn` takes them home
    4. They die in Edolas and respawn in Edolas
    - Fabric and NeoForge: 4/4 PASS (`journey.txt`)
    - Contact sheets: `docs/terraforming/edolas/media/e1-exit-journey-fabric.jpg`, `e1-exit-journey-neoforge.jpg`
    - The bench player is an operator, so it passes the gate as staff. Non-staff entry rules are covered by `AnimaGateTests`.
  - [x] Fix found during the playthrough: the `/spawn` countdown lingered on the action bar after arriving home. Fixed here and cherry-picked to `terra/edolas-e1.5-spawn`.
  - [ ] A person playing it by hand: nobody has yet
  - [ ] Report to Evan
- **Not checked:** loading a 0.8.x save on Fabric. The test world was made on NeoForge, and Fabric stores player data differently.
- **Decisions still open for Evan:** gate placement in the Fiore Hub, gate level (20 is a placeholder), D5 (`/spawn` outside Edolas)
- **How to run the load test:** `JAVA_TOOL_OPTIONS="$JAVA_TOOL_OPTIONS -Dfairycraft.edolasTps=true" ./gradlew :neoforge:runGameTestServer`, then read `neoforge/build/gametest/edolas-tps.txt`
