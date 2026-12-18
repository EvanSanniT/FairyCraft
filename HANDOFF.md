# HANDOFF: release playtest (Evan, Dec 18 2026)

**Goal:** test everything before the public release (in 2 days) without Evan playing: bots cast every spell,
power-up, travel mode and item and report each; the headless client films every move as MP4 clips.
Branch: `claude/project-thread-nqn9mr` (thread "Playtest everything before public release").

**Last agent:** Claude, 2026-12-18 ~15:05 UTC

## Done
- `neoforge/.../test/ReleasePlaytest.java`: GameTest namespace `arcaneguilds_playtest`, 24 lanes, one fresh
  level-100 Prestige V bot per task, a 1024-HP cow 6 blocks ahead. Rows: PASS/WARN/FAIL + dealt, mana, cooldown, moved, blocks changed.
- `:neoforge:runPlaytestServer` (neoforge/build.gradle).
- Film mode: `LookBench.film` (every tick of every move, by day) + `AutoBench` `FC_FILM=1`, `FC_FILM_SHARD/S`.
- `tools/test/playtest/make_films.py` turns frames into captioned MP4s per move and per school.
- `.github/workflows/playtest.yml`: `sweep` job + 10-shard `film` job; prints report TSV and base64 MP4s in logs.

- Live playtest: `LivePlaytest.java` (FC_LIVE=1) casts every spell for real at husks from a side camera;
  `make_live.py` cuts the Xvfb recording per spell. Run 50319699334 = 38 school videos (in project files playtest/).
- Results (main 0.9.0): 819/819 spells cast, 818 hit, 0 crashes, 0 blocks changed, 43 items OK, server ZIP boots 6.6 s.
  Report: https://claude.ai/artifact/3BD5T9cusSVCZiqWXLLP4R

## Next
1. Evan's call: merge the harness to main (CI only, plus LookBench/AutoBench film/live modes) or keep it on this branch.
2. Optional quick wins from the report: V-key hint for the 16 Lost Magic schools with no movement form; bigger hit flash.
3. Real-graphics check on Evan's Mac (he allowed computer use, Dec 18).
4. Husk max health caps at 1024: set LivePlaytest TARGET_HP to 1000 so name tags read right.

## Tests
- Sandbox can't reach Maven/Mojang hosts: everything runs on GitHub Actions (playtest.yml, ci.yml).
- 2026-12-18: playtest.yml sweep ✓, server-boot ✓, live 10/10 ✓. ci.yml (JUnit, GameTests, bench) not run on this branch yet.

## How to run
- `./gradlew :neoforge:runPlaytestServer` → `neoforge/build/playtest/playtest/report.tsv`
- `FC_FILM=1 FC_FILM_SHARD=0 FC_FILM_SHARDS=1 ./gradlew :neoforge:runBenchClient` → `run-bench/screenshots/fairycraft-bench/auto/film/`

## Lost Magic playtest (Dec 18, Evan: "show me how to obtain lost magic and make sure everything works", every school)
- `LostPathPlaytest` (namespace arcaneguilds_lostpath, `:neoforge:runLostPathServer`): bots walk all 30 paths (7 dragons x 1st/2nd/3rd gen, 3 shrines, mirror at Lv40 and Lv100 PV, 4 tomes, decline). Result: 29 PASS, mirror Lv40 WARN (bot lost 3/3). Loot rolls: lacrima 0.16-0.24%, tomes 0.46-0.5%.
- `LairCheck` (`:neoforge:runLairServer`, normal world): found that peak teachers never got a lair (real peaks rarely >= y 180). Fix 21fed29 (IS_MOUNTAIN biome + min_y 120) - taken onto magic/fixes-dec18 as 641094b.
- `/fc teacher lair <source>`: op command, reports where nature would place a lair (nothing spawned).
- `LostTour` (bench client, FC_LOST=1, workflow input `lost`): 29 captioned videos via tools/test/playtest/make_lost.py. Copies in project files playtest/lost-magic/.
- Guide doc: https://claude.ai/artifact/MM1UEWHwypQxdviJic5Zt5
