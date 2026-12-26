# Handoff: long days, short nights

- **Goal:** (Brad's request) day and night at 5:1. A cycle still takes 20 minutes: 16:40 of day, 3:20 of night. The rules are in `common/.../world/DayCycle.java`.
- **Branch:** `server/longer-days`, from `main` @ e8b18662
- **Last agent:** Claude, 2026-12-26
- **Done:** DayCycle, a mixin per loader, palace bell fix, JUnit tests, GameTest, player guide line
- **In progress:** build and GameTests
- **Next:** watch a sunset in a real client on each loader; Evan reviews (delete this file before the merge)
- **Tests:** not run yet
- **Decisions:** the whole cycle stays 20 minutes so daily things keep their pace. Night is the sleeping hours (12542 to 23460). Not a config setting, because each player's game needs the same numbers.
- **How to run:** `./gradlew build`, `./gradlew :neoforge:runGameTestServer`
