# Story NPCs & Fighters — Visual Review Pilot (`magic/story-npc-visual-review`)

Antigravity • 2026-12-29 • Pilot stopped for Evan's review before repainting the rest of the cast.

## Baseline
- **Work branch:** `magic/story-npc-visual-review`
- **Base SHA (`origin/main`):** `663a9ef4` (PR #299 merged, PRs #301 & #302 merged)
- **Latest release tag:** `v0.9.beta`
- **Installed pack JAR (untouched):** `arcaneguilds-neoforge-0.9.beta.jar` (dated Dec 29 04:01, predates PR #299 resident layers)
- **Concurrent branch overlap:** Checked `origin/magic/quest-reward-safety` and `origin/server/menu-names` — zero overlap on `quest/client`, `quest_skins.py`, `ContentBench`, `QuestProbe`, or `textures/entity/quest/`.

## Recomputed Cast Audit (`663a9ef4`)
- **Residents:** `97` (`49` distinct base look keys) — `30` directly referenced in story chapters (`giver`, `turn_in`, `talk`), `15` `guide_*`, `52` others.
- **Story chapters:** `15`
- **Story defeat tasks:** `119` (`108` `story_mage` across `74` distinct looks; `11` `story_beast` across `9` distinct looks; `0` other).
- **Missing textures:** `0` NPC, `0` `story_mage`, `0` `story_beast` (both `.png` and `_glow.png` present for all 9 beasts).
- **Missing `quest_npcs/*.json` for story refs:** `0`

## Pilot Review Table (6-Actor Set + Collision Check)
| Category | Total | Reviewed (Rendered) | Kept | Revised | Pending (Unseen) | Blocked |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Residents | 97 | 5 (`guild_master`, `s_class_trial_proctor`, `celestial_mage_ally`, `author_son`, `black_market_broker`) | 2 (`guild_master`, `black_market_broker`) | 3 (`s_class_trial_proctor`, `celestial_mage_ally`, `author_son`) | 92 | 0 |
| Story Encounters | 119 | 6 (`daybreak`: `Mansion Guard`, `Mansion Captain`, `Duke's Hired Guard`; `x791`: `Ogre Debt Collector`, `Ogre Doorman`, `Club Carrier`) | 4 (`Duke's Hired Guard` texture kept; `x791` ogre trio untouched) | 2 (`Mansion Guard`, `Mansion Captain` — plus shared `cape` yoke/clasp) | 113 | 0 |

### Changes in Pilot (one sentence each)
- `guild_master`: **Keep** — weathered face, grey beard, and rounded purple mantle remain intact with zero edits to `guild_master.png`.
- `s_class_trial_proctor`: **Revise** — added scoped texture `s_class_trial_proctor.png` (clean-shaven younger official, sharp crimson-gold collar) via `QuestNpcRenderer.PERSON_TEXTURES` plus an asymmetric right-shoulder `trial_shoulder` panel so he no longer reads as the Guild Master in a wig (even on old-save NBT).
- `celestial_mage_ally`: **Revise** — removed the floating rectangular `halo` (leaving `guide_loke` untouched) and added scoped texture `celestial_mage_ally.png` with a split teal/navy/cream hem and brass waist clasp so her gold key and book read cleanly.
- `author_son`: **Revise** — refined `ResidentLayer` `SPECS` to thin open frames around the eye row (no bar across pupils) and added scoped texture `author_son.png` with separated brows and a dark ink-stained left cuff, leaving `townsfolk.png` untouched.
- `daybreak/slip_past_the_patrol` #1 (`Mansion Guard`, 1 user): **Revise** — updated `mansion_guard.png` with an open V-neckline slate patrol uniform and slimmed `StoryMageRenderer` `shoulder` pads slightly for a cleaner patrol silhouette.
- `daybreak/captain_of_the_hired` #1 (`Mansion Captain`, 3 users incl. 2 side captains): **Revise** — replaced the solid black mouth block in `mansion_captain.png` with a connected dark mustache, chin tuft, and gold frog-clasp officer collar, and added a tapered yoke and collar clasp to `StoryMageRenderer` `cape`.
- `ogre_collector` collision check (`black_market_broker` + 3 X791 fighters): **Keep** — untouched and verified pixel-identical in before/after captures.

## Verification
- **Texture stability:** `python3 tools/art/quest_skins.py --only ...` run twice with identical SHA-256 checksums; only the 5 pilot PNGs changed (zero unrelated PNG churn).
- **JUnit (`--offline`):** `ResidentLooksTest`, `StoryShowLookTest`, `StoryVisualReviewTest` — **all passed**.
- **Compilation (`--offline`):** `:fabric:compileJava` and `:neoforge:compileJava` — **passed**.
- **Visual captures (`FC_BENCH_PILOT=1 ./gradlew --offline :neoforge:runBenchClient`):** 17 before + 17 after 1280×720 PNGs captured under `neoforge/run-bench/screenshots/fairycraft-bench/auto/content/` (52–53 fps, kept outside Git); labeled comparison sheet saved to artifact dir `pilot-before-after.png`.
- **Not run yet (full rollout / pre-merge checks):** Full `./gradlew build`, NeoForge `runGameTestServer` on this branch, Fabric client bench, live `!`/`?` quest marker screenshot, relog/resource-reload/old-save world test, and the remaining 92 residents + 113 story encounters.

## Files Changed
- `common/src/main/java/com/arcaneguilds/quest/client/QuestNpcRenderer.java`
- `common/src/main/java/com/arcaneguilds/quest/client/ResidentLayer.java`
- `common/src/main/java/com/arcaneguilds/quest/client/StoryMageRenderer.java`
- `common/src/main/java/com/arcaneguilds/quest/client/StoryOutfits.java`
- `common/src/main/java/com/arcaneguilds/quest/QuestProbe.java`
- `common/src/main/java/com/arcaneguilds/magic/client/ContentBench.java`
- `common/src/test/java/com/arcaneguilds/quest/client/StoryVisualReviewTest.java`
- `tools/art/quest_skins.py`
- `common/src/main/resources/assets/arcaneguilds/textures/entity/quest/{author_son,celestial_mage_ally,s_class_trial_proctor,mansion_guard,mansion_captain}.png`
- `HANDOFF.md`

## Local-Only Skin Pack Hook (`StorySkinPack`, 2026-12-29)
- **Redistribution check:** `Fairy_Tail_Minecraft_Skins.zip` contains 119 unique third-party fan skins from Nova Skin (88 listings) and The Skindex (43 listings) with **no redistribution license**. Zero third-party PNGs are committed to Git.
- **What was added in `common` (original code only):**
  - `common/src/main/java/com/arcaneguilds/quest/client/StorySkinPack.java`: optional client resource-pack manifest (`arcaneguilds:textures/entity/quest/skin_pack.json`) reloaded via `ClientEvents` (`CLIENT_RESOURCES`), supporting Classic/Slim model switching, `hide_layer` (hides overlapping `ResidentLayer` hair/beards), `hide_extra` (hides overlapping `ExtraLayer` equipment), and visual-only `scale` (clamped `0.45..1.6`, zero server/hitbox/combat-reach change).
  - Wired into `QuestNpcRenderer.java`, `ResidentLayer.java`, `StoryMageRenderer.java`, and `ClientEvents.java`.
  - When no local pack supplies `skin_pack.json`, the built-in original skins, layers, and scales render unchanged.
- **Local-only pack built (gitignored under `**/run-*/`):**
  - `neoforge/run-client/resourcepacks/FairyTailSkinsLocal/` and `neoforge/run-bench/resourcepacks/FairyTailSkinsLocal/` (enabled in `neoforge/run-bench/options.txt`), expanded to **63 unique RGBA 64×64 PNGs** (`22` residents, `38` fighter looks, `8` exact encounter overrides — including mirrored `64×32 → 64×64` conversions for `Hades` and `Shade soldiers`) + `CREDITS_DO_NOT_REDISTRIBUTE.txt` with source URLs/authors.
  - Visual-only show-accurate heights set in the local manifest (Makarov `0.58`, Happy `0.52`, Romeo `0.68`, Mavis `0.70`, Ichiya `0.78`, Levy `0.84`, Celestial Spirit King `1.38`, Elfman `1.22`, Warrod `1.12`, Orga `1.12`, Bickslow `1.10`, Arcadios `1.08`, Hoteye `1.08`, Laxus `1.06`, Azuma `1.06`, Gajeel `1.06`, Gildarts `1.05`, Hades `1.05`, etc.).
  - Includes clearly flagged `Variant uncertain` (`Romeo young`, `Virgo maid`, `Macao GM`, `Juvia PL`, `Gajeel PL`, `Hades`, `Minerva Succubus`) and humanoid `Stand-in` matches (`Twilight Ogre`, `Galuna villager`, `Mansion guard`, `Vanish Brothers`, `Eisenwald`, `Phantom Lord`, `Shade`, `Tower guard`, `Raven Tail`, `Pandemonium`, `Cube soldier`); custom `story_beast` 3D meshes (`Dorma Anim`, `Acnologia`, `Deliora`, `Vulcan`, `Angelica`, dragons) remain on 3D meshes.
- **Verification:** `ResidentLooksTest`, `StoryShowLookTest`, `StoryVisualReviewTest` passed; `:fabric:compileJava` and `:neoforge:compileJava` passed; `FC_BENCH_SKINPACK=1 ./gradlew --offline :neoforge:runBenchClient` loaded `22 residents, 38 fighters, 8 encounters` cleanly and rendered all 14 lineup PNGs at 52 fps.
- **Flagged for Evan's eye:** `galuna_village_chief` uses a female tropical villager stand-in (`Galuna villagers - stand-in.png`); `reformed_debt_collector` and the X791 fighters use a green-skinned ogre stand-in (`Crast`).

## Next (after Evan approves this pilot)
1. Confirm `mansion_captain`'s shared side-quest users (`Iron Raider Captain`, `Ringmaster of Gears`) look right with the refined face/cape.
2. Confirm whether `author_son`'s thinner `SPECS` frames should stay global across all other `SPECS` residents (check `guide_daybreak`, `gate_clocksmith`, `guide_tartaros`, `clover_hall_steward`, `council_records_keeper`, `guild_quartermaster`, `job_board_clerk`, `magnolia_town_planner`).
3. Batch 1 next: `daybreak` remaining cast (`mansion_maid`, `guide_daybreak`, `southern_wolf`, `burrowing_duke`) + `hakobe` (`worried_boy`, `hakobe_hut_keeper`, `guide_hakobe`, and 3 `story_beast` apes).
4. Batch 2 next: `eisenwald` (`station_conductor`, `railford_signal_keeper`, `guild_master_envoy`, `guide_eisenwald`, plus `eisenwald_grunt` / `eisenwald_shadow_mage` / `ribbon_mage` / `storm_reaper` / `lullaby_demon`).
