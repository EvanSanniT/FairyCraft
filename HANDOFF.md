# HANDOFF: release playtest (Evan, Dec 18 2026)

**Goal:** test everything before the public release (in 2 days) without Evan playing: bots cast every spell,
power-up, travel mode and item and report each; the headless client films every move as MP4 clips.
Branch: `claude/project-thread-nqn9mr` (thread "Playtest everything before public release").

**Last agent:** Claude, 2026-12-18 ~14:45 UTC

## Done
- `neoforge/.../test/ReleasePlaytest.java`: GameTest namespace `arcaneguilds_playtest`, 24 lanes, one fresh
  level-100 Prestige V bot per task, a 1024-HP cow 6 blocks ahead. Rows: PASS/WARN/FAIL + dealt, mana, cooldown, moved, blocks changed.
- `:neoforge:runPlaytestServer` (neoforge/build.gradle).
- Film mode: `LookBench.film` (every tick of every move, by day) + `AutoBench` `FC_FILM=1`, `FC_FILM_SHARD/S`.
- `tools/test/playtest/make_films.py` turns frames into captioned MP4s per move and per school.
- `.github/workflows/playtest.yml`: `sweep` job + 10-shard `film` job; prints report TSV and base64 MP4s in logs.

## Next
1. Read the first run; fix harness false alarms, then real bugs found (release blockers first).
2. Static balance pass over move JSON (damage per mana, per second) and list outliers.
3. Report to Evan with clips + findings + Phase 4 ideas from his TikToks.

## Tests
- Sandbox can't reach Maven/Mojang hosts: everything runs on GitHub Actions (playtest.yml, ci.yml).

## How to run
- `./gradlew :neoforge:runPlaytestServer` → `neoforge/build/playtest/playtest/report.tsv`
- `FC_FILM=1 FC_FILM_SHARD=0 FC_FILM_SHARDS=1 ./gradlew :neoforge:runBenchClient` → `run-bench/screenshots/fairycraft-bench/auto/film/`
