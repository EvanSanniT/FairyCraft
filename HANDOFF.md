# Handoff: livelier Exstallians (`magic/p4-exceed-animations`)

Brad asked for this on Dec 27 2026: more animations for the companions of the seven Dragon Slayer magics. "Give them random
animations while sitting still, and while the player is moving it's animated as well. Run on the ground then fly around the
player." **Merging waits for a yes.**

**Last agent:** Claude, Dec 27 2026.

## Done
- `ExceedMotion`: works out one Exceed's pose from what its Slayer does. Everything blends. `ExceedShapes` draws from it.
- Standing: blinks, looks around, ear flicks, washing, stretching, waving, dancing, and an idle of its own for each of the
  seven, in random order; now and then a lap round its Slayer. It sits after 20 seconds and falls asleep after a minute.
- Moving: trots or runs on the ground, takes off, flies one or two laps with a roll, lands and runs on.
- Carrying: swoops in, beats harder to climb, folds its wings to dive, leans into turns, glides, flattens out in a rush, and
  flips back to its place on landing. Each ability has its own body movement.
- It cheers for spells (once every 3 seconds at most) and flinches when its Slayer is hurt.
- Reduced motion: no flips, spins, circling or idle acts.
- Only drawing on each player's game: nothing new on the network, no server work, saves unchanged.

## Try it
- `FC_EXCEED_GIFS=1 ./gradlew :common:test --tests '*ExceedMotionTest'` puts a picture and a GIF of every movement in
  `common/build/fx-preview/`.
- `FC_BENCH_EXCEEDS=1 FC_BENCH_EXCEED_MOVES=1 ./gradlew :neoforge:runBenchClient` takes pictures in the game.

## Tests (Dec 27 2026)
- CI on 087a876b: build, JUnit and the load test pass. GameTests: 1 failed, `questsAreTakenAndHandedInAtTheBoard`. It wants
  a fresh request on the quest board, and the board fills by the real clock. Nothing here touches quests. CI runs again on
  the pull request.
- After merging main: both loaders compile and the Exceed tests pass.
- NeoForge client: all 21 movements were captured by day and looked at. Not played by hand, and not looked at on Fabric, at
  night or with reduced motion on (a test covers that one).
