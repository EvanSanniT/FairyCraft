# Quest, rewards, backpacks and squads
Codex • 2026-12-28 • magic/quest-rewards-squads

## Pushed
- Successful armour caches, item satchels, scrolls and Lost unlocks consume one in creative too. Stale requests fail. Shared world finds remain once per player so visitors keep their own loot.
- Verify non-collection objectives and cumulative deliveries at turn-in. Recover finished auto-turn-ins on resumed quests.
- /squad shares /party commands and membership for Light, Dark and Council. Existing session lifetime and nearby quest-sharing limits apply.
- Backpack, eight leather around a chest. 27 slots stored on the item. Right-click either hand. Reject nested packs and prevent moving the active pack.
- Black and Eclipse bosses use TeacherFx geometry scaled to hitbox. Story residents and mages share gear, original accessories and encounter colours. No show replicas. Added guide lineup and enabled content-pictures on this branch.

## Verification and next steps
Direct Java 21 compile with cached Loom libraries (Gradle wrapper lock denied). Local JUnit 899 passed, 1 skipped, 1 wiki failure on Python 3.9. Reran client package on Python 3.12, all 122 passed including wiki. Quest package 112/112 including dependency ordering, progression counters, skins, recipe and biome links. New QuestPassTests compiled. No full in-world playthrough yet.
Check GitHub Actions build, GameTests, load test, Fabric and NeoForge benches, and content-pictures (people-3 and black-dragon). Review both hands and shift-click with a live client. No merge, tag or release. Evan reviews.

Tracker follow-up. Fixed a local name collision in the first tracker checkpoint and confirmed compilation. K > Quests > Hide tracker / Show tracker uses /guide hints. Hides active and suggested panels and their onscreen marker, keeping world events and progress. Added a GameTest. Next: original custom looks for all 30 story residents based on narrative roles.
