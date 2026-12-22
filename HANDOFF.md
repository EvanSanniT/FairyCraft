# HANDOFF — Phase 4 step 4.14 complete (ready for Claude's review)

- **Branch:** `magic/step-4.14-story-3` (draft PR #209 open)
- **Last agent:** Antigravity (Gemini), 2026-12-22
- **Stay out of (respected throughout):** `land/Duels.java`, `quest/WorldEvents.java`, `quest/QuestGen.java`, `Quests.spawnFoe`, `world/tartaros/*`, `magic/client/fx/*`, PR 208 files (`Seasons`, `MagicCup`, `Arena`, `PlayerRequests`, `Saints`, `FaceCountdown`).
- **PR 208 status (not finished — waiting on merge):** `common/src/main/java/com/arcaneguilds/quest/Seasons.java` is **not** on `origin/main` (`451d2731`) yet. Once PR 208 merges to `main`, merge `origin/main` into this branch (keep both sides in `quest-format.md`, `TaskType`, and `Quests.java`), change `tools/data/story415.py` `"requires": ["tenrou"]` → `["sun_village"]` (removing its TODO), and rerun `story415.py`. Also switch `Trials.grantTitle` to `Quests.grantTitle` if PR 208 provides it.
- **Note for Claude:** `HANDOFF.md` is intentionally left in place for your review (remove it before marking PR #209 ready).

## What was built

### Story arcs 12–14 + Part A fixes (`73d30e65`, `38351137`, `eb2182f6`)
- `tools/data/story414.py` generated `x791.json` (order 12, rating 354, `seven_years_caretaker`), `grand_magic_games.json` (order 13, rating 394, `games_herald`, boss `Dragon of the Eclipse` `minecraft:hoglin` scale `2.2` tint `4A2A7A`, cosmetic `cape_grand_banner`), and `sun_village.json` (order 14, rating 473, `forest_saint`, boss `Demon of Regression` `minecraft:piglin_brute` scale `1.65` tint `5A1838`).
- Part A fixes applied: `Demon of Regression` switched off `minecraft:blaze` (no fire griefing) to `minecraft:piglin_brute`; `A Village Under Ice` switched from packed ice to 16 snowballs; `Day Two: Chariot` & `Day Three: Pandemonium` judge/expulsion lines updated; `The Saint's Request` removed `"far to the south"`.
- Boss counts: `QuestPaceTest` = `14`, `Step44Tests` = `15`.

### Part B — `craft` task type & side chapters (`8e9395a8`)
- `QuestCatalog.java`: added `TaskType.CRAFT` (`counted()` = true) and optional `Predicate<String> knownItem` check in `build`/`check` (live registry check in `reload()`/`refreshDay()`).
- `Quests.java`: registered Architectury `PlayerEvent.CRAFT_ITEM` with `resolveCrafted` (recovers real recipe output count on shift-clicks after `moveItemStackTo` drains `constructed`, without double counting), added `onCraft(ServerPlayer, ItemStack)`, added `taskText` case for `CRAFT`.
- `EngineeringBench.java` & `LacrimaMachineBlock.java`: call `Quests.onCraft` on vehicle assembly and engine assembly.
- `tools/data/side414.py`: generated `town_growth.json` (6 quests, ratings 10–90, `outfit_festival_haori` on *Bigger Than Before*), `guild_growth.json` (4 quests, ratings 30–130, includes weekly `bounty`), `lacrima_craft.json` (5 quests, ratings 15–220, verified mod recipes: `lacrima_bread` → `engineering_bench` → `vehicle_chassis` + `lacrima_cart` → `charging_station` + `ether_stew` → `magic_four_wheel` + `mounted_lacrima_cannon`), and NPCs `magnolia_town_planner`, `guild_quartermaster`, `lacrima_smith`.

### Part C — Mastery Trials (`d38fef46` + Part D hardening)
- `quest/TrialRules.java`: pure rules for all 5 trials (`moving_targets`, `hold_the_line`, `long_dash`, `combo_chain`, `against_the_clock`), Bronze/Silver/Gold/Platinum ranks, `holdScore`, first-clear multi-rank pay + 1/10th daily repeat cap (5/day UTC), `allPlatinum` (`Trial Virtuoso`), 10-clear `aura_breeze_jade` unlock.
- `quest/Trials.java`: solo timed runner at `trial_ground` (if set and within 64 blocks) or around player (no teleport), 3 s countdown, action-bar clock, owner-only hit/be-hit isolation (including trial projectiles tagged on `EntityEvent.ADD` and cleaned up on trial end), zero drops/XP orbs, death interception leaving player at half HP, orphan entity rejection on `EntityEvent.ADD`, cleanup on finish/fail/leave/death/quit/dim-change/>64 blocks/server stop, per-player & per-school bests saved in `arcaneguilds.trials`.
- `quest_npcs/trial_master.json`, `QuestNpc.mobInteract` hook, `ArcaneGuilds.init` + `/trial` commands (`docs/COMMANDS.md`, `CommandListTests.MOD_ROOTS`), 1-line `Trials.onChainCompleted(p)` hook in `Casting.java` (zero changes to `ChainTracker.java`).
- `Wardrobe.java` + `en_us.json`: updated `aura_breeze_jade` hint to `"Clear 10 mastery trials"` and removed its TODO.

### Part D — Tests & docs (this commit)
- `common/src/test/java/com/arcaneguilds/quest/TrialRulesTest.java`: 5 JUnit tests (ordered thresholds & ranks, `holdScore`, payout & daily repeat cap, `allPlatinum`, `craft` parsing + unknown item error validation).
- `neoforge/src/main/java/com/arcaneguilds/neoforge/test/Step414Tests.java`: 13 GameTests covering Arcs 12–14 starts, side chapter starts, `craft` stack count & completion, `EngineeringBench.assemble`, second-trial block & leave cleanup, all 5 trials start/win/cleanup, death interception & cleanup, logout cleanup, cross-player hit isolation.
- `docs/magic/quest-format.md` & `docs/magic/phase-4-plan.md`: documented `craft`, `cosmetics`, `trial_ground`, `trial_master`, and step 4.14 status.

## Choices
- **Shift-click crafting:** `Quests.resolveCrafted` checks the matching crafting recipe from `CraftingContainer` (before `ResultSlot.onTake` consumes ingredients) when `constructed` is empty or smaller than the recipe output, counting the full stack once per craft.
- **Item validation without JUnit bootstrap crashes:** `QuestCatalog.build`/`check` accept `Predicate<String> knownItem` (`null` in plain JUnit; live `BuiltInRegistries.ITEM.containsKey` in `reload()`/`refreshDay()`).
- **Trial rings & targets:** `LONG_DASH` uses `minecraft:text_display` entities (zero blocks, zero barriers, zero vanilla particles). `MOVING_TARGETS` uses 20 `minecraft:zombie` dummies with no AI/gravity (no armor stands, per AGENTS.md rule #10).
- **Title grant pre-PR 208:** `Trial Virtuoso` is saved as the existing `Quests` flag `"title:Trial Virtuoso"`.
- **In-place ring replacement:** `Trials.tickLongDash` replaces the active ring display in-place in `s.entities` so ring order stays `0..11`.
- **Trial projectile isolation & cleanup:** `EntityEvent.ADD` tags projectiles shot by trial foes with `arcaneguilds.trial` and owner UUID so they are filtered in `filterHurt` and discarded with their session.
- **Test world isolation:** `comboChainStartsWinsAndCleansUp` and `holdTheLineStartsWinsAndCleansUp` set `p.setInvulnerable(true)` during the 45 s wait because earlier `quests` batch tests leave stray hostile `Tower Kidnapper` pillagers roaming near `(0, -60, 0)`.

## Names to approve
- Side-quest ordinary foes (Part B): `Canal Prowler`, `Market Bruiser`, `Cathedral Trespasser`, `Supply Thief`, `Hall Challenger`, `Midnight Raider`, `Workshop Saboteur`.
- Trial ordinary foes/targets (Part C): `Training Target`, `Trial Challenger`.

## Unfinished
- Merging `origin/main` + updating `tools/data/story415.py` `"requires"` from `["tenrou"]` to `["sun_village"]` — waiting on PR 208 (`Seasons.java` not on `origin/main` yet).

## Tests (2026-12-22 — Final Part D)
- `./gradlew build --no-watch-fs --console=plain`: **PASS** (19 s, Fabric + NeoForge, `checkCommonImports`, `checkMagicLook`)
- JUnit: **554/554 passed** (`0` failures, `0` errors; includes `QuestPaceTest` and `TrialRulesTest`)
- `:neoforge:runGameTestServer` (after Part D fixes):
  - **Run 1 (`task-5089`):** `All 621 required tests passed :)` (36 s)
  - **Run 2 (`task-5089`):** `620/621` passed (all 13 `Step414Tests` passed; unrelated flake `soldiersignoretheinnocentandchasethewanted`: `"Wanted: the soldier goes after them, target null"`)
  - **Run 3 (`task-5095`):** `All 621 required tests passed :)` (37 s)
  - *(Note: prior pre-fix run `task-5058` saw `orbitstrikeswhoeverpassesbetweenthestars` flake once, `620/621`; Run `task-5071` caught the `Trials` projectile / stray `Tower Kidnapper` arrow interaction in `combochainstartswinsandcleansup`, which was fixed before Runs 1–3 above.)*
- Live catalog check on GameTest boot: `FairyCraft quests: 31 chapters, 185 quests, 41 people`, `0` errors.
