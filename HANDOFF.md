# Quest, rewards, backpacks and squads
Codex • 2026-12-28 • magic/quest-rewards-squads

## Pushed
- Successful armour caches, item satchels, scrolls and Lost unlocks consume one in creative too. Stale requests fail. Shared world finds remain once per player so visitors keep their own loot.
- Verify non-collection objectives and cumulative deliveries at turn-in. Recover finished auto-turn-ins on resumed quests.
- /squad shares /party commands and membership for Light, Dark and Council. Existing session lifetime and nearby quest-sharing limits apply.
- Backpack, eight leather around a chest. 27 slots stored on the item. Right-click either hand. Reject nested packs and prevent moving the active pack.
- Black and Eclipse bosses use TeacherFx geometry scaled to hitbox. Story residents and mages share gear, original accessories and encounter colours. No show replicas. Added guide lineup and enabled content-pictures on this branch.

## Verification and next steps
Direct Java 21 compile with cached Loom libraries (Gradle wrapper lock denied). Local JUnit 899 passed, 1 skipped, 1 wiki failure on Python 3.9. Reran client package on Python 3.12, all 122 passed including wiki. Quest package 112/112 including dependency ordering, progression counters, skins, recipe and biome links. New QuestPassTests compiled. No full in-world playthrough yet.
Check GitHub Actions build, GameTests, load test, Fabric and NeoForge benches, and content-pictures (people-3 and black-dragon). Review both hands and shift-click with a live client. No merge, tag or release. Evan reviews.

Tracker follow-up. Fixed a local name collision in the first tracker checkpoint and confirmed compilation. K > Quests > Hide tracker / Show tracker uses /guide hints. Hides active and suggested panels and their onscreen marker, keeping world events and progress. Added a GameTest. Next: original custom looks for all 30 story residents based on narrative roles.

NPC follow-up. All 97 bundled quest residents have original role-based costume profiles, including 30 story participants and 15 chapter guides. ResidentLayer adds head and torso pieces. StoryOutfits keeps compatible equipment. ContentBench now photographs all residents alphabetically in groups of five. Direct Java 21 compilation and 113/113 quest JUnit tests passed. Next review the latest content-pictures run for clipping, the K menu toggle, and live tests. No show artwork imported.

Reward follow-up, first checkpoint. Mystery Egg rewards default to a single pending choice. /pet eggs ask|auto|off and My Look > Pets. Off pauses carried eggs, Ask never summons a hatchling automatically. No automatic repeat while holding an egg, with an offer waiting, during the 72,000 tick cooldown, or with a complete collection. Base chances 2/7/3/15% boss/dungeon/map/vault, slower bad-luck protection. Java 21 compilation and lang JSON pass. Next: request-board bonus rates, opt-outs and tests.

Reward checkpoint 2. /guild bonuses independently disables the two random delivery bonuses. One 10% cache / 5% satchel roll replaces overlapping 30% and 13% rolls. Guaranteed payouts and progression unchanged. Tests cover every bonus roll, missing-pet and chance rules, Ask/Auto/Off and personal switches. Direct Java 21 compile and guild + pet JUnit 16/16 passed. New GameTests compile and need CI. See docs/magic/mystery-egg.md and quest-world.md.

Evan asked for rarer eggs. Boss 0.5%, dungeon 2%, map 1%, vault 5%. Eligible misses now build luck at one quarter the previous rate. Four hours of server ticks between new offers. Existing offers and banked luck remain. Pet JUnit passed. Next audit Tartaros story access through Ice Devil Slayer acceptance.

Tartaros access checked. The Hidden Island turn-in unlocks the Mirror Demon search, independent of the raid. Eligible students now get the spawn roll even with ineligible players online. Added /tartaros mirror and Survivor guidance. Step32Tests exercises quest turn-in through offer acceptance. Direct compilation, 113 quest and 12 Lost Magic unit tests passed. Live GameTest pending CI. Next add the player tracker command.

Added /quests toggle alongside the existing /quests status command. Shares the Quest Book and /guide hints setting. QuestPassTests now exercises both toggle directions and hidden progress. Java compilation and 113 quest unit tests passed. Next verify live GameTests and client visuals in CI.

CI follow-up. Documented all 13 missing command paths in docs/COMMANDS.md. Verified exact backtick matches locally. Next confirm fullCommandListIsComplete on the new CI run.

## Quest reward safety follow-up to PR #299 (3cb3098)
Codex, 2026-12-29. Separate stacked branch magic/quest-reward-safety. Keep #299 untouched.
- Audit: 304 fixed quests and 30,738 distinct rotating IDs across 672 snapshots passed catalog validation, prerequisite traversal and same-reset lockout. No claim of full manual playthrough. Direct cached Java tests 113 quest, 14 crate, 10 pet, 6 guild passed. Gemini unavailable.
- Evan approved saving overflow, marking first-clear loot and offering one choice instead of both boxes. Preserve progression, XP and required unlocks.
- Plan: use the existing /crate claim queue and a saved per-player choice with clickable chat and /quests rewards. Update quest previews, command docs and regression tests. Next run CI and compare against #299 before review. No changes to main.

Overflow checkpoint after 0a17206. Quest items, scrolls, caches, satchels and blueprint rewards use the existing saved /crate claim queue. Keep temporary staff setup rewards out of the regular save. Protect creative inventory insertion and partial claims. Direct compilation passed. Next implement selection and first-clear labels.

Choice checkpoint after bbe3d21. Added /quests rewards, saved offers by quest ID, clickable buttons, login reminders and marked satchel preservation. Guild Board and Quest Book identify first-clear loot. Step49 now picks a satchel. New GameTests cover stale clicks, another player, replays and partial overflow in survival and creative. Direct Java 21 compilation passed. Next add catalog regression coverage, check CI and review reward display.

Audit checkpoint after 5ff3e24. QuestRewardAuditTest checks a week of board rotations, first-clear labels and reset behavior. QuestRewardTests seeds objective counters for each fixed quest and exercises actual server hand-in, flags and replay rejection without force. This does not test navigating to or fighting every objective. Direct quest JUnit 115/115 passed, GameTests compiled and await CI. Evan wants to keep all items and review a bigger progression redesign before changes. No reward rate or gear balance edits yet.

After 9a25367, protected the actual armour piece and GateSpoils boxes from inventory overflow. Added a full-bag cache GameTest. Reward frequency and the raid drop table are unchanged here. Run ./gradlew :common:test :neoforge:runGameTestServer. Direct Java 21 compile passed. Latest server tests and visual checks pending on branch CI. PR #299 at 3cb3098 passed its GameTests separately.

Evan approved the earned-gear plan and the show matchup pass. Fixed quest offers fall from 145 to 59, Epic or better from 73 to 8. Reduced ordinary board and chest drops. Boss, mini and monster hunt rolls 25%, 7.5%, 0.1% before repeat protection. First-clear XP, Jewels, quest flags and original items remain. Quest package 115 passed. Next two Dark Cube choices, boss sets by piece, five-win targeting, 38-school matchup checks. First experimental Crash increase overshot, smaller tuning under test.

After ad97dc9, added per-piece /quests target, five-clear guarantee, two saved Dark Cube choices, legacy loot recovery, boss pieces and shop restrictions. All 32 existing world sets retained. Show audit at docs/magic/balance/earned-gear-matchups.md. 38 schools, nine progression combinations, 28 configured edges. Local balance suite 9 passed, 1 skipped. Next verify full unit suite and CI. Checked branch separation from #299.

Claude, 2026-12-29. CI fix for PR #300. The build failed on SparringFighterTest: script_magic won 39.5% at Prestige I (floor 40%) because 3dfd918 lowered its PvP dials. Restored script_magic to 1.209 dealt and 0.9 taken, which measures 44.6%. The Crash and Sky Dragon Slayer changes stay. Regenerated the table in earned-gear-matchups.md. Corrected the S-rank reward line in quest-world.md and the boss armour line in README.md. The GameTests then ran for the first time here and one failed: StoryBattleTests aBossOutlastsBursts. Its test punch relied on a Hakobe cache filling the hand, which this branch removed, so the fist bonus applied. It now holds a stick, with the same limit. Local results 2026-12-29 (Windows): both loaders build, GameTests 914 of 914, JUnit 907 passed, 1 skipped, 1 failed (AutoBackupTest needs symlink rights on Windows, passes on GitHub). Next: read the new CI run. Client benches, visual review and the old-save and relog check are still open.

Codex after 2ef3a49. Kept the concurrent boss-test fix and restored base Script Magic settings. Added the tested early-prestige PvP adjustments only (Prestige I Script L50 reached 50.1%) and refreshed that column. Previous local config 908 JUnit passes, 1 skipped. Retesting combined tree. Next backpack quest and egg integration.

Backpack follow-up on #300, stacked on #299. Counts main-inventory and offhand packs, uses loose items first and updates live menu slots to prevent rollback. Stored eggs block both offers and claims without warming. BackpackRewardTests exercises full bags, reconnects, failed delivery, stale replay, open menus and Auto with an old offer. Java compilation passed, server cases await CI.

Codex chest follow-up. Physical finds now open a private take-only menu. Loot persists by player and chest location, including the separate Jewel claim. Old opened receipts remain spent. Map finds still pay on discovery, with overflow protection. Direct Java compilation and 118 quest unit tests passed. QuestPassTests now checks selective loot, full inventory, reopen, repeat clicks and a second visitor. Next verify GameTests and both clients in CI.

Codex wild loot. Updated all 21 generated tables and removed giant rerolls from WildBeast and WildVulcan. XP scaling and Wild Lord payouts remain. All 90 previous mob/item pairs verified against 879bbf2. Java 21 incremental compile and 119/119 quest unit tests passed. Run CI and check normal and giant drops in game. Quest pacing is draft only, pending Evan's review.

Exceed landing follow-up. NeoForge client logged two multiplayer.disconnect.flying kicks. Server tick hooks in both loaders let vanilla clear its floating counter during a timed Exceed descent with Slow Falling. No flight permission changes. Changed sources and Step312cTests compile with Java 21. Run step312c on CI and verify dismissal and mana loss over a long drop on a dedicated server with allow-flight=false. Still needs a live client check.

Gemini Helium (Medium) planning handoff is docs/magic/quest-pacing-draft.md. Draft only. Read the implementation section first. A is the four-stage Greenhollow pilot, B covers two daily hunts and C needs separate route approval. No quest behavior changed.

## Milestone A: Greenhollow Hills continuous expedition (`magic/quest-flow-greenhollow`)
Antigravity • 2026-12-29 • Stacked on `origin/magic/quest-reward-safety @ 334f572e` (PR #300, open).

- **Scope:** Implemented Milestone A only (exact 3 directed links in `land_clover_hills.json`: `one_hill_too_many` → `the_missing_shepherd` → `the_drum_below` → `the_hill_stands_up`). No authored quest JSON, reward, rating, NPC, task array, combat, price, loot, or chapter map coordinate changed.
- **Files:**
  - `common/src/main/java/com/arcaneguilds/quest/QuestFlow.java` (pure link/layout/eligibility helpers)
  - `common/src/main/java/com/arcaneguilds/quest/Quests.java` (`reportField`, `continueField`, journal text, HUD/arrow clearing on reportable stages 1–3, `node` flags)
  - `common/src/main/java/com/arcaneguilds/core/network/ModNetwork.java` (`quest_report`, `quest_continue`)
  - `common/src/main/java/com/arcaneguilds/magic/client/QuestBook.java` (compact non-blocking action strip, `Save for later` local dismissal, tooltips)
  - `common/src/main/resources/assets/arcaneguilds/lang/en_us.json` (`quest.arcaneguilds.flow.*`)
  - `common/src/test/java/com/arcaneguilds/quest/QuestFlowTest.java` (3 JUnit tests with registry bootstrap)
  - `neoforge/src/main/java/com/arcaneguilds/neoforge/test/QuestFlowTests.java` (5 GameTests)
- **Verification (macOS, `--offline` after clearing stale iCloud `compressed,dataless` `* 2` copies in gitignored `*/build/`):**
  - `:common:test --tests 'com.arcaneguilds.quest.*'`: **122/122 passed** (including 3/3 `QuestFlowTest`).
  - `:common:jar`, `:fabric:compileJava`, `:neoforge:compileJava`: **passed**.
  - `:neoforge:runGameTestServer`: **5/5 `QuestFlowTests` passed** (`919/922` overall; unrelated `everyruinhasachestforeveryone` failed on all 3 runs, and `fourwheelexhaustburnsmobsbehindit` + `warptakesyoutoedolasandspawnbringsyouback` passed on the first two runs and flaked on the third).
  - **Not run:** live client screenshots / GUI-scale QuestBook visual check, live two-player session, full `./gradlew build` packaging.
- **Pre-existing quirk noticed (left untouched per Milestone A rules):** `QuestRating.between(100, 101)` returns `0` because `prestige(100)=0, level(100)=100` and `prestige(101)=1, level(101)=1` with `xpForLevel(1, 1)=0`, so `QuestRating.xp` returns `0` for rating-100 side quests (`land_clover_hills` included). `squadRulesAndNoForcedEnroll` asserts `runs == 2` and exact repeat XP delta rather than assuming `> 0`.
- **Next:** Evan review/PR targeting `magic/quest-reward-safety`. Do not start Milestone B or C without Evan's go-ahead.
