# Handoff: guild quest boards, guild marks, My Look, towns and trains

Last agent: Claude, 2026-12-24. Branch `claude/project-thread-3poxgj`, based on main e85e92ad. Delete this file before the merge.
No release of 0.9.5 until Evan says so. Protocol stays 28 (not released yet). No fights, events or quests in the spawn city.

## Done
- **Guild Quest Board** (`QuestBoardBlock`, `GuildBoard`, `GuildBoardScreen`, `GuildBoardTests`): 3 x 2 board, given once to a new guild's leader, `/guild board`. Not looked at in the client yet.
- **Lost Magic for staff** (`LostFinder`): `/fc lost list`, `find <what>`, `skip <what>`. Fixed: teachers were invisible on a server unless a spell was running (`TeacherFx.idle`), and all looked like the Fire Dragon (`LostTeacher.LOOK`). Tomes can lie in YUNG's stronghold libraries. Checked in a client on a server.

## Next, in Evan's order
1. **Endless random quests.** Many more non-story quests on the board, varied and creative (fights, hunts, big monsters, ruins, treasure, rescues, rivals, exploring), going up at random times all day, not once at the UTC reset. Today `QuestGen` makes 8 a day, seeded by the day, rebuilt by `QuestCatalog.refreshDay` in `Quests.tick`. Plan: time slots, each with its own seeded posting minute and a life of some hours, spread over the rating bands. A quest somebody took must stay valid after its note leaves the board, also after a restart. Pay through `QuestPay`. Update `QuestGenTest` and `GuildBoardTests` (they expect 8).
2. **Guild marks.** The leader draws the guild's mark (24 x 24, one colour, 144 hex characters in `GuildData.Guild`); each member picks spot, size and colour; staff can clear or block a drawing (`land/GuildClaims.java` holds the admin commands). More spots, all inks free.
3. **My Look.** Replaces the Wardrobe tab in `PlayerMenuScreen`: live character, click to wear, Show/Hide per part (hiding keeps the pick), one Hide all, a button in the inventory (E). `Wardrobe.look(player)` must leave hidden parts out. Add `Category.ACCESSORY` (saved as `accessory`, empty here) and a marked place after the cape in `WardrobeWorn.render`: branch `claude/project-thread-mclobi` hangs its show items there. Tell that thread when it is pushed.
4. Look at all of it in the client, all tests, one PR with pictures, label `area:magic`.
5. Next PR: a few towns from the show in the outer provinces (`Provinces.ALL`), linked by trains players can ride. Never touch land that was explored already.

## Checks
- `./gradlew :common:test :fabric:compileJava :neoforge:runGameTestServer`. Run so far: `Step32Tests`, `CommandListTests`, `GuildBoardTests`, `MagicTrainingTests`. The full suites have not run on this branch.
