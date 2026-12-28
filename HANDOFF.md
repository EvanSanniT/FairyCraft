# Handoff: crowd test

- **Goal:** measure how many players one server holds, with 20, 50, 100 and 200 simulated players. Asked for by Brad. No server or gameplay changes.
- **Last agent:** Claude, 2026-12-28
- **Done:** the test (`CrowdTest`, `CrowdBot`), the finished-map preparation, the full run. Results and how to run: `docs/CROWD-TEST.md`.
- **In progress:** nothing.
- **Next:** nothing agreed. Ideas: a 30 and 40 player stage, a run with the modpack's performance mods, a run with a lower simulation distance.
- **Tests:** see the commit message. The full GameTest suite was not run for this branch; it only adds test code and one counting method in `LoadTestMeter`.
- **Open question:** `docs/LAUNCH.md` plans steps of 50, 100 and 200 players, which these results do not support yet.
