# Handoff: guild quest boards, guild marks, My Look, towns and trains

Last agent: Claude, 2026-12-24. Branch `claude/project-thread-3poxgj`, based on main e85e92ad. Delete this file before the merge.
No release of 0.9.5 until Evan says so. Protocol stays 28 (not released yet). No fights, events or quests in the spawn city.

## Done
- **Guild Quest Board** (`QuestBoardBlock`, `GuildBoard`, `GuildBoardScreen`, `GuildBoardTests`): 3 x 2 board, given once to a new guild's leader, `/guild board`. Not looked at in the client yet.
- **Lost Magic for staff** (`LostFinder`): `/fc lost list`, `find <what>`, `skip <what>`. Fixed: teachers were invisible on a server unless a spell was running (`TeacherFx.idle`), and all looked like the Fire Dragon (`LostTeacher.LOOK`). Tomes can lie in YUNG's stronghold libraries. Checked in a client on a server.
- **Endless requests** (`QuestGen`): 24 on the board at once, each replaced at a random minute about every 4 hours, 26 kinds of jobs, new task type `FIND` (land, far, deep, peak, night, ruin, dungeon, treasure). A taken one stays valid after its note comes down; `Give it up` on the board drops it.

## Next, in Evan's order
2. **Guild marks.** The leader draws the guild's mark (24 x 24, one colour, 144 hex characters in `GuildData.Guild`); each member picks spot, size and colour; staff can clear or block a drawing (`land/GuildClaims.java` holds the admin commands). More spots, all inks free.
3. **My Look.** Replaces the Wardrobe tab in `PlayerMenuScreen`: live character, click to wear, Show/Hide per part (hiding keeps the pick), one Hide all, a button in the inventory (E). `Wardrobe.look(player)` must leave hidden parts out. Add `Category.ACCESSORY` (saved as `accessory`, empty here) and a marked place after the cape in `WardrobeWorn.render`: branch `claude/project-thread-mclobi` hangs its show items there. Tell that thread when it is pushed.
4. Look at all of it in the client, all tests, one PR with pictures, label `area:magic`.
5. Next PR: a few towns from the show in the outer provinces (`Provinces.ALL`), linked by trains players can ride. Never touch land that was explored already.

## Checks
- `./gradlew :common:test :fabric:compileJava :neoforge:runGameTestServer`. Run so far: `Step32Tests`, `CommandListTests`, `GuildBoardTests`, `MagicTrainingTests`. The full suites have not run on this branch.
