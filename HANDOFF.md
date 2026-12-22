# HANDOFF — Phase 4 step 4.14: Story arc 12 (X791) checkpoint

- **Branch:** `magic/step-4.14-story-3` (branched from `origin/main` @ `975c63f5`)
- **Stop point:** **Checkpoint 1 — after Arc 12 (`x791.json`)**, waiting for Claude's review before starting Arcs 13–14, town/guild/crafting quests, and Mastery Trials.
- **Last agent:** Antigravity (Gemini), 2026-12-22
- **Stay out of:** `land/Duels.java`, `quest/WorldEvents.java`, `quest/QuestGen.java`, `world/tartaros/*`, `magic/client/fx/*`.

## Done
- **`tools/data/story414.py`:** generator matching `story411.py` format with all player-facing names from `origin/claude/project-thread-esmzyt:NAMES-4.14.md` section 1 stored in top-level constants (one edit if Evan tweaks a name).
- **Arc 12 (`common/src/main/resources/data/arcaneguilds/quests/x791.json`):**
  - Order `12`, rating `354`, requires `tenrou`, no `xp` field (uses chapter XP budget).
  - 7 quests in exact `NAMES-4.14.md` order with varied task types (no "kill N monsters" only):
    1. `seven_years_gone` (`talk`, `reach`)
    2. `windmill_guild_hall` (`collect` oak planks + iron ingots, `action` charge_mana)
    3. `debts_to_twilight_ogre` (miniboss `Ogre Debt Collector` `minecraft:pillager`, `kill` any)
    4. `collectors_at_the_door` (miniboss `Ogre Club Bruiser` x2 `minecraft:vindicator`, `hit` 35)
    5. `home_from_tenrou` (boss `Twilight Ogre's Boss` `minecraft:zombified_piglin` scale `1.45` tint `9E3D22`, `talk` `guild_master`, rewards `cache: legendary`, `item_satchel: epic`, `scrolls: ["pool"]`)
    6. `three_months_in_one_day` (`reach` `spirit_world_training_ground`, `kill` any, `action` dodge)
    7. `unlocking_second_origin` (`rating` 354, `hit` 50, `collect` lacrima shards, flag `x791_complete`)
- **NPC:** `common/src/main/resources/data/arcaneguilds/quest_npcs/seven_years_caretaker.json` (`Seven-Years Caretaker`, descriptive title only).
- **Docs:** `docs/magic/quest-format.md` "Places staff must set" updated with `magnolia_windmill_hall`, `spirit_world_training_ground`, and spawn-only `twilight_ogre_hall`.
- **Tests updated:**
  - `QuestPaceTest.arcBossesUseDistinctVanillaBasesWithScaleAndTint`: `11` → `12`.
  - `Step44Tests.arcBossesSpawnWithScaleTintAndLightningFx`: `12` → `13` (arcs 1–12; Edolas has two bosses).
  - Added `neoforge/src/main/java/com/arcaneguilds/neoforge/test/Step414Tests.java` (`arc12StartsByTalking`).

## Tests (2026-12-22)
- `./gradlew build --no-watch-fs --console=plain`: **PASS** (clean rebuild on Fabric + NeoForge, `checkCommonImports`, `checkMagicLook`)
- JUnit: **549/549 passed** (`0` failures, `0` errors; includes `QuestPaceTest` and `everyReachPlaceIsDocumented`)
- `:neoforge:runGameTestServer`: **All 607 required tests passed** (37 s; includes `Step414Tests.arc12StartsByTalking` and `Step44Tests.arcBossesSpawnWithScaleTintAndLightningFx`)

## Next (after Claude reviews checkpoint 1)
1. Add Arc 13 (`grand_magic_games.json`, order 13, rating 394, boss `Dragon of the Eclipse`, cosmetic `cape_grand_banner`) and Arc 14 (`sun_village.json`, order 14, rating 473, boss `Demon of Regression`) in `tools/data/story414.py` and raise boss base count tests to 14 (and 15 in `Step44Tests`). Stop again after section 1.
2. Add `town_growth.json`, `guild_growth.json`, `lacrima_craft.json` + `craft` task type (including Engineering Bench work) + `outfit_festival_haori` reward on "Bigger Than Before".
3. Add `quest/Trials.java` (5 timed solo trials, Bronze–Platinum, per-player/per-school bests, cleanup on end/leave/death/logout/restart, `Trial Virtuoso` title, `aura_breeze_jade` unlock at 10 clears) + JUnit + GameTests.
4. Remove `HANDOFF.md` before marking PR ready.
