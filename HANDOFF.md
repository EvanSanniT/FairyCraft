# Handoff: /spawn and warp fixes

- **Goal:** (Brad's request) `/spawn` works in Earth Land; warm-ups take 3 s; no cooldown between warps unless a player makes 15 attempts in a minute; no warping mid-fight.
- **Branch:** `server/fix-spawn-warps`, from `main` @ 319e5ed9
- **Last agent:** Claude, 2026-12-21
- **Done:** code, JUnit tests, GameTests and docs (3217315c)
- **In progress:** nothing
- **Next:** try it in a real client, open a PR, Evan reviews and merges (delete this file first)
- **Tests:** 2026-12-21: `./gradlew build` passed on both loaders with JUnit; GameTests 592/592. Fabric and NeoForge clients not run.
- **Decisions:** every typed warp command counts as an attempt; the 16th in a minute starts a 60 s wait. The 15 s fight block still covers hostile mobs as well as players. `/spawn` stays refused in the practice arena and in other dimensions (Tartaros, Spirit World, Bellwake, Nether, End).
- **How to run:** `./gradlew build`, `./gradlew :neoforge:runGameTestServer`
