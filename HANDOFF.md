# HANDOFF: Phase 3, step 3.1 Lost Magic engine

- **Model:** GPT-6.2 Astra (Evan, Dec 10). Run order: 3.1 → 3.2 (Astra), then 3.0 and 3.3-3.11 (Sol).
- **Plan:** [docs/magic/phase-3-plan.md](docs/magic/phase-3-plan.md) sections 0-3 and step 3.1. Names: [docs/magic/research/phase3-canon.md](docs/magic/research/phase3-canon.md).
- **Last agent:** Codex, 2026-12-10. Implementation checkpoint at `bff3b60`. Step 3.1 is in progress. Resume from the status below.
- **Branch:** `magic/step-3.1-lost-engine`, from `magic/phase-3-plan` (PR 77). If PR 77 has merged, merge `main` in first. Step 3.0 is a separate branch (`magic/step-3.0-power-budget`); 3.1 does not need it.

## Read first (only these)

1. AGENTS.md sections 2, 3, 3a, 7.
2. The plan: section 1 (decisions, incl. immunity, Full, transformed rule, motion sickness, extras), section 3 (data shapes), step 3.1.
3. `magic/MagicData.java`: records (lines ~26-180), `bind` (~353), `rebind` (~491), `unbind` (~505), CODEC (~231). `magic/progress/Stats.java` `allocateFor`. `magic/School.java` (enum shape). `kit/KitJson.java` ~line 81 (`lost_magic`). `kit/Elements.java`.
4. `core/command/ModCommands.java` only the `/fc magic set` block (~313) as the command pattern.
5. Tests to copy: `common/src/test/.../magic/MagicPersistenceTest.java`, `Step216RulesTest.java`; `neoforge/.../test/Step216Tests.java`.

## Sub-tasks (checkpoint after each)

1. **Data:** 15 school JSONs in `data/arcaneguilds/magic/schools/` with `"lost_magic": true`, `"wip": true`, `role`, `stat_weights` borrowed per plan section 1, the `lost` block (family, element, generations, meal, slays, slay_bonus, immune incl. `not_from` God-over-Dragon pairs), `chain_name` left out (3.11). Starter/pool ids from canon R1; move files come later, so make `KitRules` skip `"wip": true` schools.
2. **Enum + elements:** 15 `School` entries (Path.CASTER); hide them from `SchoolMenu` and the first-join Ledger; `Elements.VALID_ELEMENTS` += iron, poison, time.
3. **Save:** `MagicData.Lost` record + `Records` raid-collection list; `SCHEMA = 9`; old saves load with empty values (`MagicPersistenceTest` case for a schema 8 blob).
4. **LostMagic.java:** `offer` (7 in-game days, shown on the K menu Character tab), `accept` (two-step confirm; drop active form/movement form/item bar; `rebind` + clear `collection` and `forms.unlocked`; keep level, XP, prestige, Jewel, records, ETHERNANO points; manual-stat players keep all points), `decline` (final per source). Server-wide awakening line on accept (teacher fly-off fx is 3.2).
5. **Slayer passives:** meals, element immunity + `not_from`, the transformed rule (stub `PowerUps.active(player)` → false), Full (3 eaten hits in 200 ticks → 200 ticks full), Slayer senses (Dragon Slayers, crouch, mobs only, own screen), slay bonus vs new empty tags `dragons`, `demons`, `gods`, 1st gen +10% Lost move damage, motion sickness + `MotionSickness.cure(player, ticks)` (Troia 600 ticks = 30 s; other heals and Healing/Regeneration potions 300 ticks = 15 s).
6. **Commands (op):** `/fc lost offer <player> <magic> <gen>`, `/fc lost clear <player>`.
7. **Tests:** `Step31RulesTest` (reset keeps/clears the right fields; immunity table incl. God-over-Dragon and transformed stub; Full counter) and `Step31Tests` GameTests (lava doesn't hurt a Fire Dragon Slayer and feeds Mana; Fire God spell hurts them; boat for 30 s hurts a Slayer; schema 8 save loads).

## Done when

The plan's 3.1 acceptance list passes on CI; protocol bumped once (offer card payload) and noted in the PR. Report with AGENTS.md section 7; wait for Evan's or Brad's yes. Delete this file before merge.

## Claude checkpoint (Dec 10, after Codex)

- **Last agent:** Claude, 2026-12-10 ~17:45 UTC. PR 78 opened (base `magic/phase-3-plan`).
- Fixed: Step31RulesTest XP fixture (setProgress clamps lifetime XP to the level minimum; production was right). World element damage (lava etc.) never counts toward Full and never hurts. Added `neoforge/.../test/Step31Tests.java` (lava + meal, Fire God vs Fire Dragon vs Fire mage, boat sickness). Schema 8 load is covered by `MagicPersistenceTest` (JUnit).
- **Next:** CI green on PR 78; Evan smoke-tests the K-menu offer card on both loaders (`/fc lost offer @s arcaneguilds:fire_dragon_slayer 1`) and sends screenshots; then merge with his or Brad's yes. Then step 3.2 on **GPT-6.2 Astra**.

## Earlier: handoff from Codex to Claude

- All implementation and rules-test changes through `bff3b60` are pushed. The owner requested an immediate handoff. Keep working on this branch only. No merge, tag or release.
- First run `./gradlew :common:test --tests '*Step31RulesTest'`. Latest full JUnit run: 203/204 passed. In `switchPreservesProgressButDropsTheEntireOldKit`, the XP assertion (line 46 at this commit) expected 120 but the codec round trip returned 72882. Check the fixture’s actual XP *before* switching and compare it after both switch and reload. Determine whether the fixture uses level-relative XP or lifetime XP before changing production code.
- Both loaders compiled at checkpoint 091a95b. Baseline build and 165 GameTests passed before implementation. The latest implementation still needs full build, JUnit and in-world verification. Add the four `Step31Tests` GameTests from sub-task 7: lava immunity and Mana gain, Fire God spell piercing Fire Dragon immunity, boat sickness after 30 seconds, schema 8 load. Verify the offer’s two-step confirmation on a live server.
- Smoke-test the K-menu offer card on both Fabric and NeoForge, including review/decline/accept and ordinary Character access while an offer is pending. Capture visual evidence and check reduced motion/frame cost. Verify CI and open the review PR against the plan branch if PR 77 remains open. No step 3.1 PR has been opened by this agent.
- The original move IDs and unimplemented future-step hooks are recorded below. Do not begin step 3.2. Report with AGENTS.md section 7 and wait for approval.

## Decisions and open questions

All in plan section 1 (Evan's decisions and Claude's choices). Original names go to Evan in a batch (plan section 6).

## How to run

`./gradlew build`, `./gradlew :common:test --tests '*Step31*'`, `./gradlew :neoforge:runGameTestServer`.

## Current checkpoint
Codex, Dec 10: resumed c675860. PR 77 is open; the planned base is current. Implement the school data, schema migration, offer lifecycle, Slayer passives, op commands and tests in the listed order. All runtime hooks use the existing shared mage state. Placeholder move IDs stay unplayable until their later steps.

Data checkpoint: all 15 Lost definitions, role weights, meals, immunity and target tags are in school JSON. Missing WIP Lost move references are deferred; slot counts and present move definitions still validate. Names for Evan before their move waves ship: the R1 originals and check-marked-as-uncertain entries (including Shadow Step, Poison Mist, God Slayer Heal, Crash Wave and Memory Copy) remain IDs only.

b5bc7b1 contains the school data. Added all 15 enum identities, elemental vocabulary, server-side starter binding/practice guards and first-join filtering. The client receives the WIP flag when the kit catalog syncs. Next: schema 9 and the offer lifecycle.
Correction: 4779a58 recorded the plan only; the enum and selection changes are included in this checkpoint.

07a4e83 includes the enum, element and first-join changes. Added schema 9 Lost state, distinct active/pending generations, raid collection retention and a schema 8 migration fixture. Next: transactional offer handling and Character-tab actions. Base build/GameTests were started on c675860.

8680baf contains schema 9. Added timed, source-specific offers and a server-confirmed switch card, plus awakening broadcast and protocol 13 → 14. Declines survive school changes; manual stat allocations, progression, wallet and records survive acceptance. An operator can clear a pending offer without blacklisting its source. Next: passives, commands and acceptance tests.

e5453bf compiles. Added server meal/Full logic, vanilla and spell immunity, target tags and generation damage, riding sickness and potion cure, local crouch senses, and the inactive 3.7 power-up hook. The existing baseline suite has fixed-roster/schema assertions to update for Phase 3. Next: compile both loader hooks, wire operator commands and cover the acceptance table.

091a95b compiles on Fabric and NeoForge. Added the permission-level-2 offer/clear commands; dragon generations are 1–3, other magics take 0. Next: run the targeted rules and in-world fixtures, check both clients and CI, then report.

c19a0f7 added op commands. Added rules tests for all schools, reset and codec round trips, God/transformed exceptions, Full and expiry. Retained Mana stat points now survive later automatic stat recomputation; starter IDs are saved for the later move waves. Existing roster tests still enforce the original 23 schools and the 117 shipped moves. Next: in-world acceptance, client smoke and CI.
