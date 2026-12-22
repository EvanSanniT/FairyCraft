# Handoff: tutorial, guidebook and wiki

- **Goal:** Evan, Dec 22 2026: a tutorial that gets players started, an in-game guidebook, and a wiki of what players should and can do.
- **Last agent:** Claude, 2026-12-22.
- **Done:** `assets/arcaneguilds/guidebook/en_us.json` (the one text source), Guide tab + Guidebook item + goals page, tutorial lesson "Dress for the Job", `/guide` points at the next story quest, `GuidebookTest`, new `BeginnerTests`.
- **Next:** GameTests, bench pictures of the Guide tab, `tools/wiki/build_wiki.py`, wiki workflow (manual only until Evan says where it may be public).
- **Tests:** JUnit GuidebookTest, QuestPaceTest, WardrobeTest pass. GameTests: not run yet.
- **How to run:** `./gradlew :common:test --tests '*GuidebookTest'`, `./gradlew :neoforge:runGameTestServer`.
