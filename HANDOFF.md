# Handoff: long days, short nights

- **Goal:** (Brad's request) day and night at 5:1. A cycle still takes 20 minutes: 16:40 of day, 3:20 of night. The rules are in `common/.../world/DayCycle.java`.
- **Branch:** `server/longer-days`, from `main` @ e8b18662
- **Last agent:** Claude, 2026-12-26
- **Done:** DayCycle, a mixin per loader, palace bell fix, JUnit tests, GameTest, player guide line
- **In progress:** nothing
- **Next:** watch a sunset in a real client on each loader; Evan reviews (delete this file before the merge)
- **Tests:** 2026-12-26: both loaders compile and package; GameTests 797/797; JUnit 792 of 795 passed, 1 skipped, 2 failed. The same 2 fail on unchanged `main` on this PC: `WikiTest` (needs Python) and `AutoBackupTest` (needs the Windows symlink permission). Fabric client reached the title screen with both mixins applied, but no world was loaded, so the Fabric clock has not been seen running. A sunset has not been watched on either loader, and the NeoForge client was not run.
- **Decisions:** the whole cycle stays 20 minutes so daily things keep their pace. Night is the sleeping hours (12542 to 23460). Not a config setting, because each player's game needs the same numbers.
- **How to run:** `./gradlew build`, `./gradlew :neoforge:runGameTestServer`
