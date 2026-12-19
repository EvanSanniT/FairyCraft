# HANDOFF: Tartaros Cube, outside look (layout version 4)

- **Step:** Evan asked (Dec 19) for the Cube to sit in a giant block of still water with purple-black rock on and round it, and for its base to look like a monster (toothed mouth, tusks, legs), from two reference pictures. Branch `terra/tartaros-cube-look`.
- **Last agent:** Claude, 2026-12-19
- **Done:**
  - `tools/art/tartaros/make_tartaros.py`:
    - `beast()` replaces `root()`: a purple-veined back, the maw under the gate (teeth, tusks, throat, tongue, signal-fire smoke on the lower lip) and tentacle legs.
    - `water()` adds a 5-block jacket of water behind a glass skin, with sea lanterns. It is sealed by construction: a cell is water only if all six neighbours are blocks or water.
    - `crust()` adds rock patches, corner ridges and shards. The void chains are gone, and the drifting rocks are now purple-black shards.
    - `erase_old()` writes air where the layout-3 Cube (commit `5d6e9b5`) had blocks that this one doesn't.
    - The template grows by `SIDE` (5 blocks on each side) and `BELOW` (12 blocks underneath). The build keeps its old coordinate frame, so the inside is identical to layout 3, block for block (checked), and every spot is unchanged. The layout version is 4.
  - Bench: new views `tartaros-cube-front|maw|legs|west` in `AutoBench`. Shots are in `docs/tartaros/img/ingame-cube-*.jpg`.
- **Checks:** no water or waterlogged block touches open air (script check, 47,941 wet cells). `:common:test` passed, the GameTests passed (487 of 487), and `./gradlew build` passed.
- **Next:** Evan's review of the look; a PR when asked. Delete this file in the final commit before merging.
- **How to run:**
  - Regenerate: `python3 tools/art/tartaros/make_tartaros.py`
  - Bench shots: `FAIRYCRAFT_BENCH_REALMS=1 FAIRYCRAFT_BENCH_ONLY=tartaros-cube xvfb-run -a ./gradlew :neoforge:runBenchClient`
