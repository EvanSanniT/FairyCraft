# HANDOFF: the arrest test that failed now and then

**Goal:** `CouncilTests.theWantedComeAlongAlive` failed in some full GameTest runs. Find the cause, fix it, and check that no player can get stuck.
**Last agent:** Claude, 2026-12-26

**Cause:** the scene itself is fine. `QuestScenes.here(p)` (only used by tests) returned the first scene in a `HashMap` that belongs to the mage. A captain's squad is stored there as a scene too, and so, for three seconds, are the scenes of steps just finished. The order hangs on the mage's random UUID. Missions change with the clock; while the newest arrest mission was one for captains (such as `contracts/n91_333018`, "Follow the Money: the switched verdict"), the test's officer sometimes got the two knights instead of the wanted one, and never beat the wanted one.
Shown on that mission with six mages: squad first in the map = stuck (3 of 3), arrest first = done (3 of 3).
**Players:** not affected. Clicks, blows, the arrow and progress never use `here()`.

**Done:** `here()` and `ripe()` now look up the scene of the step the mage is on. `everybody()` is new, so "nothing stays behind" now covers the squad too. New test `aSquadNeverHidesTheWanted`.
**Next:** full GameTest runs, then the pull request.
**Tests:** pending
**How to run:** `./gradlew :neoforge:runGameTestServer --offline`. Read the log for "required tests passed": Gradle says BUILD SUCCESSFUL even when the test server doesn't start.
