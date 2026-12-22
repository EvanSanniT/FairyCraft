# HANDOFF — Phase 4 step 4.14: Story arcs 12 to 14 complete (Stop point 2)

- **Branch:** `magic/step-4.14-story-3` (draft PR already open)
- **Stop point:** **Checkpoint 2 — all of section 1 complete (Arcs 12, 13, 14)**, waiting for Claude's review before starting section 2 (town/guild/crafting quests) and section 3 (Mastery Trials).
- **Last agent:** Antigravity (Gemini), 2026-12-22
- **Stay out of:** `land/Duels.java`, `quest/WorldEvents.java`, `quest/QuestGen.java`, `world/tartaros/*`, `magic/client/fx/*`, `Quests.spawnFoe`.

## Done
- **Arc 12 review fixes (`tools/data/story414.py` → `x791.json`):**
  1. `debts_to_twilight_ogre`: collector spawns at `magnolia_windmill_hall` (matching "right outside"); only the boss fight is at `twilight_ogre_hall`.
  2. `debts_to_twilight_ogre` second task text: `"Clear 18 monsters off the road to the windmill"`.
  3. `unlocking_second_origin`: summary, start, and done lines worded as opening Second Origin **all the way** (players already unlock it at Prestige I).
  4. Flag renamed `x791_complete` → `arc_x791_done`.
- **Arc 13 (`grand_magic_games.json`, order `13`, rating `394`, requires `x791`):**
  - NPC `games_herald` (**Games Herald**).
  - 9 quests in exact `NAMES-4.14.md` order, varied task types, zero titles, place text matched to place ids:
    - *The Flower Capital*, *The Sky Labyrinth*, *Day One: Hidden* (`reach`/`dodge`/`hit`), *Day Two: Chariot* (`Raven Guild Cheater` mini-boss), *Day Three: Pandemonium* (12 named `Pandemonium Monster` minions + `Pandemonium Gatekeeper` mini-boss), *Day Four: Naval Battle* (`reach`/`hit`/`dodge`), *Day Five: The Last Team Standing* (`Tiger Guild Champion` mini-boss), *The Eclipse Gate* (`Traveller from a Dark Future` mini-boss), *Night of Seven Dragons* (boss **`Dragon of the Eclipse`**, `minecraft:hoglin` scale `2.2` tint `4A2A7A`, `cache: legendary`, `item_satchel: epic`, `scrolls: ["pool"]`, `cosmetics: ["cape_grand_banner"]`, `flags: ["arc_grand_magic_games_done"]`).
- **Arc 14 (`sun_village.json`, order `14`, rating `473`, requires `grand_magic_games`):**
  - NPC `forest_saint` (**Forest Saint**).
  - 8 quests in exact `NAMES-4.14.md` order, varied task types, zero titles, place text matched to place ids:
    - *The Saint's Request*, *A Village Under Ice*, *Treasure Hunters in the Halls* (`Tomb Raider Chief` mini-boss), *Turned Young* (`Hammer-Wielding Treasure Hunter` mini-boss), *Shadows of Succubus Eye* (`Succubus Eye Warlord` mini-boss), *The Eternal Flame*, *Memory of the Flame Dragon* (6 named `Frozen Echo` minions + `hit 60`), *The Demon of Regression* (boss **`Demon of Regression`**, `minecraft:blaze` scale `1.65` tint `5A1838`, `cache: legendary`, `item_satchel: legendary`, `scrolls: ["pool"]`, `flags: ["arc_sun_village_done"]`).
- **Docs:** `docs/magic/quest-format.md` "Places staff must set" updated for `grand_magic_games` (`crocus_capital`, `sky_labyrinth`, `domus_flau_arena`, `eclipse_gate_plaza`) and `sun_village` (`sun_village_hall`, `eternal_flame_altar`, spawn-only `sun_village_square`).
- **Tests updated:**
  - `QuestPaceTest.arcBossesUseDistinctVanillaBasesWithScaleAndTint`: `12` → `14`.
  - `Step44Tests.arcBossesSpawnWithScaleTintAndLightningFx`: `13` → `15` (arcs 1–14; Edolas has two bosses).
  - `Step414Tests.java`: `arc12StartsByTalking`, `arc13StartsByTalking`, `arc14StartsByTalking`.
- **PR 208 check:** `tools/data/story415.py` and `Step415Tests.java` are **not on `origin/main` yet** (`451d2731`), so merging main + changing `story415.py`'s `requires` to `["sun_village"]` waits until PR 208 merges.

## Tests (2026-12-22)
- `./gradlew build --no-watch-fs --console=plain`: **PASS** (23 s, Fabric + NeoForge, `checkCommonImports`, `checkMagicLook`)
- JUnit: **549/549 passed** (`0` failures, `0` errors; includes `QuestPaceTest` and `everyReachPlaceIsDocumented`)
- `:neoforge:runGameTestServer`: **All 609 required tests passed** (45 s)

## Next (after Claude reviews checkpoint 2)
1. When PR 208 merges to `main`: merge `origin/main`, keep both sides in `docs/magic/quest-format.md`, change `story415.py` `"requires": ["tenrou"]` → `["sun_village"]` (remove TODO), and rerun `story415.py`.
2. Build section 2: `town_growth.json`, `guild_growth.json`, `lacrima_craft.json` + `craft` task type (incl. Engineering Bench) + `outfit_festival_haori` reward on "Bigger Than Before".
3. Build section 3: `quest/Trials.java` (5 timed solo trials, Bronze–Platinum, per-player/per-school bests, full cleanup on end/leave/death/logout/restart, `Trial Virtuoso` title, `aura_breeze_jade` unlock at 10 clears) + JUnit + GameTests.
4. Remove `HANDOFF.md` before marking PR ready.
