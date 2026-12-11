# HANDOFF: Edolas E1.2, sky and moons (client)

- **Step:** E1.2 in `docs/terraforming/edolas/PLAN.md` (branch `terra/edolas-plan`). Based on `terra/edolas-e1.1-dimension` (needs `Edolas.LEVEL`); merge E1.1 first.
- **Last agent:** Claude, 2026-12-11
- **Done:**
  - Art: `tools/art/edolas/make_sky.py` → `textures/environment/edolas_sky.png` (5 tiles of 64 px: great pale moon, lavender `#C9A7F5`, amber `#F2B84B`, blue `#9FD3F0`, ringed planet). Two-tone cel shading with an ink outline, per the style guide. The plan said SVG; I used a PIL generator like `tools/art/fx/make_seals.py`.
  - `world/edolas/client/EdolasSky`: draws after the vanilla sky through `EdolasSkyMixin` (TAIL of `LevelRenderer.renderSky`, same file in both loaders). Each body sits on its own tilted arc: day has lavender, amber and the planet; dusk has the great moon and amber; night has the great moon and blue.
  - Reduced motion (`LedgerEffects.low()`, now public) or Fast graphics drops the planet layer
  - `EdolasSkyTest` (JUnit)
- **In progress:** headless screenshots (day, dusk, night) and frame cost through the bench client
- **Next:**
  1. Bench job: `-Dfairycraft.benchEdolasOnly=true` captures Edolas at day, dusk and night and writes `skycost.txt`
  2. Run on both loaders under Xvfb, then attach the screenshots to the report
- **Tests:** `:common:test --tests '*EdolasSkyTest*'` 5/5 passed; `:fabric:compileJava` and `:neoforge:compileJava` passed
- **Decisions and open questions:** Nothing goes to `main` without Evan's yes.
- **How to run:** `/execute in arcaneguilds:edolas run tp @s 0 220 0`, then `/time set 6000`, `12500` or `18000`
