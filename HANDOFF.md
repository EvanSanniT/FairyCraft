# Handoff: fix the 0.9.7 bug hunt findings

- **Goal:** fix bugs 1 to 21 found by the 0.9.7 bug hunt (Brad, Dec 26 2026). The live wiki (22) stays as it is, on Brad's word.
- **Last agent:** Claude, Dec 26 2026
- **Branch:** `server/fix-0.9.7-bug-hunt`, from `main` at `e8b18662`. No pull request yet: Brad says when.

## Done

1. `/edolas city build` searches the mainland (it measured the floating islands above it), in the background, and allows 20 blocks of relief.
2. `server/fetch-mods.ps1` downloads names with brackets.
3. The auction house, bags and money are saved together when somebody leaves after a change.
4. **Monster-free areas work on NeoForge.** Architectury 13.0.11 turns a refused spawn into an allowed one there, so zones, towns, the Sky Bank and story battles never kept monsters out. `NeoFairyCraft.refusedSpawn` puts that right; the Quest Village and the Training Grounds are new areas.
5. Items for a request wait until the owner is alive.
6. "The Challenge" waits for the Grand Magic Games story; "your foes are outside" is said once a minute at most.
7. `/guild claims map` shows all protected land and says where free land starts.
8. Staff commands don't claim Firsts.
9. The message above the hotbar moves clear of the chat (`ActionBarDodge`, with a small mixin on each loader).
10. Three sound names that don't exist; `SoundsExistTest` now checks every layer.
11. to 16. Level-up, world event, menu and rank text; quest names on two lines; `/fc reward` refuses names that don't exist.
17. Staff commands that failed silently say why.
18. A guild that ends frees its founding place.
19. K during a try-out opens the Ledger at that school, with End Try.
20. Every sound has a subtitle.
21. The language file has each key once.

## Not changed

- The bank teller's text belongs to the Jewel Economy mod.
- Monsters already inside an area don't vanish; new ones just stop coming.

## Tests

- All 797 GameTests, both loaders' builds, 798 of 800 unit tests; one is skipped, and `AutoBackupTest.aFileThatCantBeReadDoesNotStopTheBackup` needs the right to make symbolic links, which this Windows PC doesn't give.
- In the game (NeoForge, private worlds): the city was built in 10 s with no freeze; both auction crash cases; a night at the Quest Village (71 monsters in the area before, 0 after); hotbar text at two GUI sizes; the menus; practice; staff rank and Firsts.
- Not looked at in the game: Fabric, and by ear the three sounds.
