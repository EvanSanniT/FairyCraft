# HANDOFF: Royal City detail rebuild + Spire Climb (terra/step-2.1-spire-climb-rework)

**Goal:** Brad, Dec 25: fix and harden the Royal City's parkour with checkpoints and `/parkour leave`; then "is the parkour
possible? ... Exterior and interiors need to be redone, adding [more] detail and depth to everything". Plan:
[ROYAL_CITY.md](docs/terraforming/edolas/ROYAL_CITY.md), "The Spire Climb reworked" and "The detail rebuild".

**Last agent:** Claude, 2026-12-25

## Done
- Every building redrawn, inside and out: `tools/art/edolas/city_kit.py` (kit) and `make_royal_city.py` (plan). Layout version 7,
  so a standing city is re-placed at the same spot.
- Spire Climb: 9 sections, 8 checkpoints, 45 jumps; section 1 eased and marked after Brad got stuck on its first jump.
- `SpireClimbTests` (game test): raises the whole city, a player runs all 45 jumps, every block stands as drawn.
- `/parkour leave`; bosses ignore runners.

## Next
- Brad's own look and run.
- No pull request yet: Brad wants to open them all together. Delete this file before the merge.
- Known, not part of this: `/edolas city build` (automatic site) froze Brad's test world about 27 s and found no site; `build here`
  on Royal Plains works.

## Tests
City, course and jump tests pass; the full build was still running at this checkpoint.

## How to run
- `py tools/art/edolas/make_royal_city.py` (writes the layout), `./gradlew build`, `./gradlew :neoforge:runGameTestServer`
- After changing the course: `SPIRE_LINES=<repo>/neoforge/src/main/resources/data/arcaneguilds/edolas/spire_lines.json ./gradlew :common:test
  --tests '*SpireClimbTest'`, then the game tests.
- In game: `/edolas city build here` on Royal Plains, then `/edolas city tp`; the start pad is west of the palace forecourt.
- `WikiTest` needs a `python3` on the PATH. OneDrive can lock `common/build/test-results`: delete that folder and run again.
