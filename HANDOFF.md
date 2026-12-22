# HANDOFF: server and client lag

- **Step:** measure and fix lag (Evan, 2026-12-22): 10 mages casting with several private battles open, a low-effects setting if needed, and Sodium.
- **Last agent:** Claude, 2026-12-22.
- **Done:** `PrivateBattleLoadTest` (10 mages, 4 private Cube copies, a fifth opened mid-fight); `SlowBuild` raises the Cube copies and the Spirit World in the background instead of freezing the server for over a second; `SlowBuildTests` proves the result is block for block the same.
- **Also done:** "Magic effects" button on the K menu; Sodium in `pack/mods.json` (spells look the same with it); Face Countdown no longer raises a Face where the world isn't loaded.
- **In progress:** Lag test run with the whole pack, and what Minimal effects really save.
- **Next:** delete this file in the last commit before merge. Merging needs Evan's or Brad's yes.
- **Tests:** `:neoforge:runLoadTestServer` passes; GameTests: see the pull request.
- **How to run:** `./gradlew :neoforge:runLoadTestServer`, `./gradlew :neoforge:runGameTestServer`, Actions → Lag test.
