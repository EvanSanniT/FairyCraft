# Handoff: homes from FTB Essentials

- **Goal:** (Brad's request) copy the homes players saved with FTB Essentials into ours, once.
- **Branch:** `server/import-ftb-homes`, from `main` @ 2a7eb50e
- **Last agent:** Claude, 2026-12-26
- **Done:** `Homes.bring`, `FtbEssentials.bringHomes` at login, tests, docs
- **In progress:** GameTests with and without FTB Essentials, JUnit
- **Next:** delete this file; pull request when Brad says so
- **Tests:** not run yet
- **Decisions:** all homes in the Overworld come, even past a player's limit. Those in other worlds stay behind. FTB Essentials' files are only read.
- **How to run:** `./gradlew :common:test :neoforge:runGameTestServer`. Gradle empties `neoforge/build/gametest/mods`, so for the real mod add its jar and FTB Library's to `:neoforge` as `modLocalRuntime` from an init script.
