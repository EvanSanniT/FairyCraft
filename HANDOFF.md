# Handoff: teleport rules

- **Goal:** (Brad's request) FTB warps and `/spawn`: 1-second delay, 5 seconds between teleports, none during a fight, a kick for 10 tries in 45 seconds, and messages that name the destination. See the teleport rules in docs/COMMANDS.md.
- **Branch:** `server/teleport-rules`, from `main` @ 6fefdae4
- **Last agent:** Claude, 2026-12-26
- **Done:** shared rules (`WarpLimiter`, `EdolasSpawn`, `OutsideTravel`), `/port`, FTB Essentials mixins (NeoForge), tests, docs
- **In progress:** build and GameTests
- **Next:** try it on a server with FTB Essentials; delete this file; pull request
- **Tests:** not run yet
- **Decisions:** the kick counts tries, because the delay and the wait leave no time to finish 10 teleports in 45 seconds. Tries in a fight don't count, or the kick would be a way out of it.
- **How to run:** `./gradlew build`, `./gradlew :neoforge:runGameTestServer`. For `FtbTravelTests`, put the FTB Essentials and FTB Library jars in `neoforge/build/gametest/mods` first.
