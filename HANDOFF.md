# /rtp lands on dry, open ground
Claude • 2026-12-29 • `server/rtp-surface` • asked for by Brad

**Goal:** `/rtp` never puts anyone in a cave, in the ground or in water, stays clear of every quest and safe land, shows none of FTB Essentials' own text, and counts down as "Warp wild".

`/rtp` belongs to FTB Essentials. We hook into its search (`FtbTravelCommandsMixin`, `FtbTeleporterMixin`); the rules are ours (`quest/RandomTeleport.java`).

## Done
- `promising`: skips sea, river and disallowed spots before any chunk loads; 6 chunks at most per search (it could load 100).
- `ground` / `surface`: from the sky down to firm natural ground; no water, ice, tree tops, ravines, thin crusts or blocks that hurt.
- `allows`: now also quest places set by staff, the Rift Gate, the rifts, the Sky Bank, spawn, and zones in every world.
- Nowhere safe: the player stays, reads why, and it doesn't count.
- FTB's chat lines are hidden; the countdown says "Warp wild".

- `./gradlew build`, `./gradlew :neoforge:runGameTestServer`
- `FtbTravelTests` only test anything with FTB Essentials and FTB Library added as `modLocalRuntime` by an init script (`-I`).
## Next
- Pull request is up for review. Merge, release and the live server each need Brad's or Evan's yes.

## Tests (2026-12-29)
- GameTests: 920 of 920 passed.
- With the real FTB Essentials 2101.1.9 and FTB Library 2101.1.41: its 8 tests passed on the final code. An earlier full run with them had 917 of 920: the two command-list tests, which always fail over FTB's own commands, and a fault in my own new test, since fixed.
- Real terrain (a throwaway check, not in the branch): 80 real `/rtp` landings on natural land with the final code, half under the Fiore map's rules, 0 bad: none in a cave, under anything, or in or beside water. 40 Nether landings on the version before were fine too. A search took about 0.3 s on average and 0.7 s at worst on land nobody had visited.
- JUnit: 902 of 904 passed, 1 skipped, 1 failed. `AutoBackupTest.aFileThatCantBeReadDoesNotStopTheBackup` needs to make a symbolic link, which Windows doesn't allow on this PC. Because of it `./gradlew build` ends red here, though both loaders' jars build.
- Not done: nobody has tried it by hand in a game client.

## How to run
- `./gradlew build`, `./gradlew :neoforge:runGameTestServer`
- `FtbTravelTests` only test anything with FTB Essentials and FTB Library added as `modLocalRuntime` by an init script (`-I`).
