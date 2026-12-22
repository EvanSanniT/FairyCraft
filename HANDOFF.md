# HANDOFF — Phase 4 step 4.14 (Overnight Run)

- **Branch:** `magic/step-4.14-story-3` (draft PR #209 open)
- **Last agent:** Antigravity (Gemini), 2026-12-22
- **Stay out of:** `land/Duels.java`, `quest/WorldEvents.java`, `quest/QuestGen.java`, `Quests.spawnFoe`, `world/tartaros/*`, `magic/client/fx/*`, PR 208 files (`Seasons`, `MagicCup`, `Arena`, `PlayerRequests`, `Saints`, `FaceCountdown`).
- **PR 208 status:** `common/src/main/java/com/arcaneguilds/quest/Seasons.java` is **not** on `origin/main` (`451d2731`) yet. Will re-check at start of Parts C and D.

## Done
- **Arc 12 (`x791.json`)** — committed at `73d30e65` + review fixes at `38351137`.
- **Arcs 13 & 14 (`grand_magic_games.json`, `sun_village.json`)** — committed at `38351137`.
- **Part A fixes** — committed at `eb2182f6` (`549/549` JUnit, `609/609` GameTests).
- **Part B (`craft` task type + side chapters):**
  - `QuestCatalog.java`: added `TaskType.CRAFT` (`counted()` = true), optional `Predicate<String> knownItem` validation on `build`/`check` (live registry check in `reload()`/`refreshDay()`; invalid resource location error in bundled checks).
  - `Quests.java`: registered Architectury `PlayerEvent.CRAFT_ITEM` with `resolveCrafted` (handles shift-clicks whose `constructed` stack was drained by `moveItemStackTo` without double counting), added `onCraft(ServerPlayer, ItemStack)`, added `taskText` case for `CRAFT`.
  - `EngineeringBench.java` & `LacrimaMachineBlock.java`: call `Quests.onCraft` on vehicle assembly and engine assembly.
  - `tools/data/side414.py`: generated `town_growth.json` (6 quests, ratings 10–90, `outfit_festival_haori` on *Bigger Than Before*), `guild_growth.json` (4 quests, ratings 30–130), `lacrima_craft.json` (5 quests, ratings 15–220, verified recipes: `lacrima_bread` → `engineering_bench` → `vehicle_chassis` + `lacrima_cart` → `charging_station` + `ether_stew` → `magic_four_wheel` + `mounted_lacrima_cannon`), and NPCs (`magnolia_town_planner`, `guild_quartermaster`, `lacrima_smith`).
  - `docs/magic/quest-format.md`: documented `craft` task type and `cosmetics` reward field.

## Choices
- Shift-click safety for `PlayerEvent.CRAFT_ITEM`: `resolveCrafted` looks up the matching crafting recipe from `CraftingContainer` (before `ResultSlot.onTake` consumes ingredients) when `constructed` is empty or smaller than the recipe output, ensuring the real stack count is counted once per craft operation.
- Used `Predicate<String> knownItem` in `QuestCatalog.build`/`check` so plain JUnit tests never touch unbootstrapped `BuiltInRegistries.ITEM`, while live server reload and GameTests catch unknown item ids as errors.
- `side414.py` uses existing documented places (`magnolia_guild_hall`, `kardia_cathedral`) for `reach` tasks so no extra unplaced spots are required.

## Names to approve
- Ordinary side-quest foes (plain descriptions): `Canal Prowler`, `Market Bruiser`, `Cathedral Trespasser`, `Supply Thief`, `Hall Challenger`, `Midnight Raider`, `Workshop Saboteur`.

## Tests (2026-12-22 — Part B)
- `./gradlew build --no-watch-fs --console=plain`: **PASS** (23 s, Fabric + NeoForge, `checkCommonImports`, `checkMagicLook`)
- JUnit: **549/549 passed** (0 failures, 0 errors)
- `:neoforge:runGameTestServer`: **All 609 required tests passed** (45 s)

## Next
1. **Part C:** Wire `TrialRules.java`, `Trials.java`, `trial_master.json`, `/trial` command (`docs/COMMANDS.md`, `CommandListTests`), `QuestNpc.mobInteract`, `ArcaneGuilds.init`, 1-line hook in `Casting.java`, `Wardrobe.java` + `en_us.json` Breeze Jade hint. Build + GameTests + commit & push.
2. **Part D:** Add JUnit tests (`TrialRules` thresholds, pay rules, `craft` parsing/unknown item check) + GameTests in `Step414Tests.java` (chapter starts, craft & Engineering Bench tasks, all 5 trials start/win/cleanup, logout/death cleanup, cross-player hit isolation, second-trial block). Run `:neoforge:runGameTestServer` **twice**. Update `docs/magic/quest-format.md` and `docs/magic/phase-4-plan.md`, final PR 208 check, final `HANDOFF.md` & push.
