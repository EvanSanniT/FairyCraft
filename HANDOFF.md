# HANDOFF: Spire Climb rework (terra/step-2.1-spire-climb-rework)

**Goal:** Brad, Dec 25: fix the Royal City's parkour, make it harder, add checkpoints, `/parkour leave`. Plan:
[ROYAL_CITY.md](docs/terraforming/edolas/ROYAL_CITY.md), "The Spire Climb reworked".

**Last agent:** Claude, 2026-12-25

## Done
- Course rebuilt in `tools/art/edolas/make_royal_city.py` (9 sections, 8 checkpoints, layout version 6).
- `SpireClimbTest` + `JumpSim`: every jump played with vanilla movement.
- `/parkour leave`; bosses ignore runners; start pad outside the Chief of Staff's range. GameTests for both.

## Next
- A real run in game (nobody has played it).
- No pull request yet: Brad wants to open them all together. Delete this file before the merge.

## Tests
2026-12-25: `./gradlew build` passes (both loaders); all 737 GameTests pass. `WikiTest` needs a `python3` on the PATH (Windows installs
often lack one).

## How to run
- `py tools/art/edolas/make_royal_city.py` (writes the layout), `./gradlew build`, `./gradlew :neoforge:runGameTestServer`
- In game: `/edolas city build`, then `/edolas city tp`; the start pad is west of the palace forecourt.
