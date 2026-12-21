# HANDOFF: Tartaros boss not spawning (terra/step-1.8c-tartaros-boss-spawn)

**Goal:** Brad, Dec 21: "the boss isn't automatically spawning when I go in".

**Base:** `main` at ada4baa. **Last agent:** Claude, 2026-12-21.

## Cause
In a party run (`/tartaros run`, T1.8 floor climb) the first boss rises 3 s after the party steps into the Gate
Hall, at `arena_0` (0, 102, -88): the far end of the hall, about 35-47 blocks from the gate. But the demon only
counted players inside a 13 x 13 square round that spot (`GateBossRules.inChamber`). So it stood idle, saw an empty
arena and discarded itself after 20 s (`EMPTY_TICKS`), usually before the player got there. It only rose again once
someone walked into that square. The same applied to the Rebirth Hall, Shade's Room and Throne arenas.

## Done
- `GateBosses.arena`: an open hall arena of the climb (a demon whose home is not its own keeper chamber, and not the
  King) now counts every fighting player on that floor of the same copy (`Tartaros.floorOf`). Keeper chambers and the
  Crown are unchanged. That makes the demon chase the party, stops the 20 s reset while they are on the floor, and
  pays everyone on the floor when it falls.
- `Tartaros.floorHeights` is package-private so GateBosses can use it.

- `/tartaros enter` now starts a run (Brad, Dec 21, picked "Enter starts a run"): `Tartaros.tryEnter` rejoins the
  player's run if they have one, else calls `CubeRuns.start` (claims a copy, invites a /party or players beside
  them). If all 8 copies are busy it falls back to the shared Cube with `CubeRunRules.SHARED_FALLBACK`.
  `CubeRuns.hasRoom` added. Status text, NO_ROOM text, javadocs and docs/tartaros/PLAN.md (T1.8) updated.
- Brad had used `/tartaros enter`: the shared Cube never had a Gate Hall boss (walk-in keepers on the Nine Gates
  only), which was the real reason nothing rose.

## Tests
- Gradle build not run: this sandbox cannot reach the NeoForge/Fabric/Architectury Maven servers. Please build on CI
  or locally, then in game: `/tartaros run`, walk in through the gate and check the Bomb Demon rises after 3 s and
  stays until you reach it. Also `/tartaros enter` (should start a run and print "The Cube opens a way for your
  party alone"), and with all 8 copies busy (`/tartaros runs`) it should drop you in the shared Cube.
