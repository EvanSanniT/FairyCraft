# Handoff: one /home

- **Goal:** (Brad's request) FTB Essentials' home commands no longer clash with ours.
- **Branch:** `server/homes-ftb`, on top of `server/rtp-wilds` (#277), which must merge first
- **Last agent:** Claude, 2026-12-26
- **Done:** FTB's home commands switched off (`FtbHomeMixin`); our `/home` counts tries and starts the shared wait; tests, docs
- **In progress:** GameTests with and without FTB Essentials
- **Next:** delete this file; pull request when Brad says so
- **Tests:** not run yet
- **Decisions:** our `/home` keeps its 3-second warm-up. Homes saved with FTB Essentials are not copied over.
- **How to run:** `./gradlew :neoforge:runGameTestServer`. Gradle empties `neoforge/build/gametest/mods`, so for the real mod add its jar and FTB Library's to `:neoforge` as `modLocalRuntime` from an init script.
