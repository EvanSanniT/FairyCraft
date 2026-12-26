# Handoff: /rtp in the wilds

- **Goal:** (Brad's request) FTB Essentials' `/rtp` never lands in Fiore, a zone or near quests and builds, and each player gets 3 every 5 minutes.
- **Branch:** `server/rtp-wilds`, on top of `server/teleport-rules` (#273), which must merge first
- **Last agent:** Claude, 2026-12-26
- **Done:** `RandomTeleport` (where), `RandomLimiter` (how often), hooks in `FtbTravelCommandsMixin`, tests, docs
- **In progress:** build and GameTests
- **Next:** delete this file; pull request
- **Tests:** not run yet
- **Decisions:** at least 5,000 blocks out (Fiore ends at 4,500), 150 blocks clear of quest places, zones and guild land. Only finished teleports count. The limit holds for staff too.
- **How to run:** `./gradlew build`, `./gradlew :neoforge:runGameTestServer`. For `FtbTravelTests`, put the FTB Essentials and FTB Library jars in `neoforge/build/gametest/mods` first.
