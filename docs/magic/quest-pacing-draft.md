# Quest pacing proposal for Evan

Draft only. No quest behavior has changed.

## Give each trip a purpose

A trip should reveal something, put a decision in the player's hands, or change the situation. Keep the guild hall as a place to pick up work, meet people and celebrate a win. Cut trips that only reset the tracker.

The 55 fixed chapter files contain 304 quests. Of those, 230 name the same giver and recipient. That is a screening count, not a count of wasted walks. A fight can happen right beside its giver. Only 21 quests consist entirely of talking and reaching locations. The bigger issue is what happens *between* objectives. Even the 89 same-giver quests made entirely of defeat, kill or hit objectives send the player back to report. Repeatable work can also be reported at a guild board.

## First pilot — The Hill That Moved House

All 12 regional chains follow the same pattern. Four sequential quests each start by finding the same region and each goes back to the same person. Across 48 quests that makes 36 intermediate hand-ins worth testing for removal.

Give the Old Hall Sweeper one opening conversation and one ending. Keep four saved stages, each with its current ID, prerequisites and reward. In Greenhollow Hills the player would experience the following sequence.

1. **One Hill Too Many.** Follow the lead into the hills and drive out the goblins and Rollidillos. The last enemy reveals the shepherd's trail. Offer **Follow the trail** or **Save for later**.
2. **The Shepherd Under the Hill.** Investigate clues, identify the culprit and rescue the shepherd. At camp the shepherd warns that the drums are getting closer. Allow time to regroup before starting the defense.
3. **The Drum Below.** Hold the hill for three waves. Show the direction the drumming comes from. Players choose when to pursue it. Never start a wave or a boss on a timer while somebody is reading.
4. **The Hill Stands Up.** Silence the drummers and fight the Twelfth Hill. Return once to the Sweeper for the resolution. Give the survivor a line that changes after the rescue so the player can see the outcome.

If the player is still in the hills, count their presence immediately. If they left, guide them back to the last unlocked scene. Resume from the local lead or the journal after the original introduction. Keep the tracker's hidden setting. The trail, warning and new dialogue are proposed additions.

## Apply different rules to different work

| Kind | How it should play |
| --- | --- |
| Story | Keep introductions, decisions, reveals and reunions in person. Let a witness at the scene offer the next lead. In Seven Years Gone, count the caretaker's briefing as the opening talk and let the player inspect the windmill to start repairs. Keep the actual materials and Mana task. |
| Town and side quests | Deliver goods to the person who uses them. End rescues at safety and investigations at the reveal. Keep short conversations when they introduce someone important. |
| Daily, weekly and rotating requests | Let the player file completed hunts from the journal. Keep physical deliveries and existing board turn-ins. Show the destination and whether a return is needed before acceptance. Offer nearby jobs together, without accepting them automatically. |
| Guild, faction and high-rank work | Keep existing guild, rank, faction and party checks. Return to headquarters for promotions, verdicts or key decisions. Report routine patrols in the field. |
| Tutorial | Teach one action at a time. Count an opening conversation once. Preserve the fallback for missing tutorial NPCs. |

For variety, rotate the activity that drives each regional chain. Try a rescue-first route in one region and an investigation that uncovers an ambush in another. Reuse existing scene mechanics before adding new ones. Avoid replacing every walk with another kill quota.

## Protect progress and the economy

Use explicit per-quest completion rules. Default old and unknown quests to their existing behavior. Preserve the NPC route as a fallback. Validate completion on the server through the normal reward path. Never grant the next stage from a client click alone. Keep existing XP, unlocks, first-clear choices and saved overflow. No extra box for continuing. Do not consume deliveries remotely. Keep current party sharing rules and validate each player's eligibility for the next offer.

Test old saves at every stage, reconnect after a payout, double-click Continue, return with a full inventory, leave the area, and play in a squad with different progress. Confirm a player who declines can resume without repeating the fight. Check that weekly resets and party credit cannot repeat payouts.

## Decision after the pilot

Compare the current and proposed Greenhollow routes solo and in a party. Record hand-ins, time retracing cleared ground, time spent playing objectives, payouts per hour and any unclear next step. Target four reports down to one, zero repeated objectives, identical total rewards and no forced continuation. If the route works, expand to the other eleven regions. Review the 89 combat-only candidates individually before enabling field reports. Track repeatable earnings separately so shorter travel does not accidentally create a money farm.

## Recommended rollout for review

1. **Connected regional adventures (first priority).** Pilot Greenhollow, then convert the other 11 chains if the playtest meets the targets above. Offer the next lead on site and let the player stop between stages.
2. **Remote reports for routine combat (second priority).** Start with ordinary daily hunts. Show “Report from here” only after the server confirms the final objective. Keep a board option and a single receipt for both routes. Exclude promotions, physical deliveries and story resolutions.
3. **Branching decisions and alternate objectives (later).** Pilot a choice after the shepherd rescue. Defend the camp through three waves or follow the drumbeats to interrupt the attack at its source. Both routes unlock the same finale. Give the shepherd different closing dialogue, store one route per run and pay the stage once. Let a squad agree on the route before starting. A choice must never lock a player out of a canon event, required item or magic unlock.

## Implementation handoff for Gemini Helium (Medium)

This is a specification for a future implementation. Evan has asked for a draft. Wait for approval to change gameplay. After approval, implement milestone A alone unless Evan asks for more. Each milestone below is independently reviewable. This section takes precedence over illustrative examples above.

### Start here

1. Read AGENTS.md and CLAUDE.md. Check whether PRs #299 and #300 have landed. Use the base that contains the backpack, quest validation, first-clear and overflow work. If still stacked, document the base and target the immediate dependency. Work on a separate branch. Never modify the other agent's branch, main or release files.
2. Verify the IDs, counts and methods below against the checkout. The baseline is the quest code on PR #300 at b4d22cc. If an ID has changed, reconcile it with the authoring data before editing. Record the scope, tests and next step in HANDOFF.md.
3. Keep the existing 304 authored quests and generated jobs. Leave combat, loot tables, prices, rewards, quest ratings, names, prerequisites, NPC placement and chapter map coordinates alone. Do not add teleport shortcuts or a second quest log. Keep the task array order and lengths because each active save stores progress by index.

Paths below are relative to common/src/main/java/com/arcaneguilds unless specified.

| Read or edit | Responsibility |
| --- | --- |
| quest/QuestCatalog.java and common/src/main/resources/data/arcaneguilds/quests/ | Read Quest, Chapter, Task and requires. Keep existing giver and turn_in values for dialogue and fallback. |
| quest/QuestFlow.java (new) | Put the explicit field-report IDs, successor map and pure eligibility rules here. Unknown IDs, missing data or unexpected task layouts must retain normal NPC behavior. |
| quest/Quests.java | Use available, current, active, start, track, check, advance, complete, book, node and existing HUD and target helpers. Keep saved progress and payout here. |
| quest/QuestSpots.java and quest/QuestScenes.java | Check where FIND and tracked scenes run. Keep existing scene cleanup, party ownership, area and retry behavior. |
| quest/GuildBoard.java and quest/QuestRewards.java | Preserve board claims, first clears, item choices and saved overflow. Read these before wiring a field action. |
| core/network/ModNetwork.java and magic/client/QuestBook.java | Follow quest_take and quest_track for request routing. Use the existing book synchronization. Add localized labels in common/src/main/resources/assets/arcaneguilds/lang/en_us.json. |

### A. One continuous Greenhollow expedition

Use land_clover_hills.json. Allow exactly these three directed links. Stage 1 still begins with old_hall_sweeper. Stage 4 still ends there. Stage 4 is eligible for a field **start**, never a field **finish**.

| Completed stage | Required work after the existing land:clover_hills check | Next ID | Button on the next available quest |
| --- | --- | --- | --- |
| one_hill_too_many | 6 Hill Goblins and 3 Tunnel Rollidillos | the_missing_shepherd | Follow the trail |
| the_missing_shepherd | 3 clues, accuse the culprit, rescue the shepherd and reach camp | the_drum_below | Defend the hill |
| the_drum_below | Survive all 3 horde waves | the_hill_stands_up | Pursue the drummers |
| the_hill_stands_up | 5 Goblin Drummers and the Twelfth Hill | None | Return to the Old Hall Sweeper |

**Exact interaction.** After the last objective of stages 1–3, show “Stage complete · Report here” in the journal and a nonblocking hint if tracking is visible. Use one explicit Report action to commit that stage in the field. No chat command required. After the server confirms success, show the next lead and the table's action beside “Save for later”. Never require the next stage to claim the previous reward. Save for later dismisses the offer without starting, tracking or dropping anything. The next available journal node must offer the same action after relog. Keep the ordinary NPC option. Do not open a blocking screen during combat.

**Suggested lead text** after each successful stage, in order

- “The tracks lead away from the tunnels. Someone was dragged uphill.”
- “The shepherd is safe. Drums are closing in on the camp.”
- “The last wave has broken. Follow the drums to the twelfth hill.”

Present these as journal observations. Do not spawn a second shepherd or add new physical trail items. Use the existing rescue and horde scenes. Survivor dialogue can use the existing completion record when the NPC is present. A missing scene actor must never block continuation.

**Server contract**

1. Derive two booleans per book node, fieldReport and fieldStart, plus an optional localized action key. Retain states 0 locked, 1 available, 2 active and 3 done. Hide both actions when absent. Use the existing node click for tracking. Give the action its own hit area. Never mark the book paid optimistically.
2. For quest_report, send only the active quest ID. On the server thread resolve the current catalog and sending player again. Require a live nonspectator, an explicitly supported chapter and ID, active progress with every task satisfied, no delivery tasks, and no prior payment in the applicable period. Reject stale or unsupported requests without changing progress. Use Quests.complete(p, q) exactly once. Never call its forced overload from a packet. Return a refreshed book after success or stale failure.
3. For quest_continue, send only the desired next ID. Resolve its single allowed predecessor on the server. Require a completed predecessor in this player's log, correct chapter and requires link, normal availability, visibility and applicable start checks. Reject unrelated, hidden, already active or finished quests. Never allow a client to supply task indices, credit, party members or payouts. Use the existing start and track paths. A normal quest_take must still respect the original giver.
4. Preserve the FIND task at index 0. Quests.at checks the Overworld biome. If already there, let check credit it immediately. Otherwise point to the land and withhold all later objectives until arrival. QuestSpots.of uses a prior FIND to keep the following fight local. QuestScenes.check requires the tracked step. Verify tracking is set before the next scene check. Never start defense or the final encounter until the player explicitly accepts that stage.
5. For ready field stages, replace the return instruction in advance, the book, tracker, navigation target and map pin with a local report hint. Clear obsolete NPC arrows. Keep the actual return arrow on the finale. Respect /quests when hidden, including after a relog. Never turn tracking back on silently. Display distant completion text as a journal entry rather than speech from an absent NPC.
6. Keep the existing completion transaction, including party sharing, runs, flags, unlocks, first-clear selection and overflow. Quests.complete already visits nearby party members. Do not loop over them again. Only offer a successor to each player who individually qualifies. One person's Continue cannot enroll the squad. Preserve existing helper XP. Do not award extra points, rolls or boxes for travel saved.
7. Reconstruct offers from existing done, runs, requires and active progress. No new pending reward record. Old active saves remain at their existing task. A player already traveling back can use the NPC or Report here, whichever succeeds first. A player with the previous stage already paid sees the successor without another reward. On abandon use the existing drop rules. Never silently advance a ready quest on login.

### B. Remote reports for two daily hunts

After A is accepted, reuse quest_report with an explicit daily allowlist. In dailies.json enable daily_monster_sweep only at 10/10 kills and daily_big_game only after all four Pack Wolves **and** the Pack Leader. The miniboss is part of that second hunt. Leave daily_spell_practice, daily_supply_gather, daily_hold_the_road and daily_wanted_alive unchanged. No generated, S-rank, faction or weekly jobs in the pilot. Never infer eligibility from a matching giver or a combat task alone.

Show “Report from here” only when complete. Keep the guild board and NPC working. Use existing chapter stamp and reset rules. Attach the server-issued period to daily report requests and reject a stale period on receipt, even if the same ID has since been accepted again. Verify current progress independently. A field report followed by a board click, relog or replay must not pay the old run again. Compare total earnings over equal playtime. Report any increase without adjusting prices or rewards.

### C. Optional branch prototype after separate approval

Use the_drum_below only. Keep the existing three-wave defense as the default for old active saves. Offer a second route before stage start, never halfway through a wave. Proposal for the alternate route is three guarded drum sites using the existing seal scene with drum-themed text. Verify that the scene supports this before building it. No terrain edits. Both paths satisfy the same scene index and count of three, grant the same three Beast Hides once and open the_hill_stands_up. Preserve the finale's five drummers and boss. Do not add another quest ID or reward.

Store the accepted route with this player's active run, separate from the task array. Restore it on reconnect. Clear it on successful completion or genuine abandonment. Prevent changing routes after credit starts. For cooperative play, show the proposed route to eligible nearby members. Begin a shared route only for consenting members. Do not let existing shared scene lookup or forced party completion credit a conflicting route. If that isolation cannot be proved, defer the alternate route and leave defense intact. Confirm the choice in the closing line, with no exclusive power unlock.

### Test and review checklist

Add QuestFlowTest under common/src/test/java/com/arcaneguilds/quest and QuestFlowTests under neoforge/src/main/java/com/arcaneguilds/neoforge/test. Use QuestCatalog.bundled(), QuestPaceTest, QuestCompletionTest, GuildBoardTests and BackpackRewardTests as patterns. Keep existing coverage. Exercise real entry points, not only eligibility predicates.

| Case | Pass condition |
| --- | --- |
| Catalog and boundaries | Exactly three links in A. No cycles, skipped prerequisites, remote first pickup or remote finale. Unknown or changed content falls back to its giver. |
| Solo run | One opening visit, three local reports, one final return. At every transition the next stage waits for a click. No repeated biome travel while still there. |
| Interrupted play | Pause at all three boundaries, reconnect, leave the biome, die and return. No repeated paid stage, missing lead, lost partial counter or duplicated encounter. |
| Squad | Test two eligible players, a late joiner, a distant member and a previously cleared helper. Match existing credit and helper rules. No double payout or forced next quest. |
| Invalid actions | Try 5/6 goblins, 2/3 waves, an unrelated ID, a skipped stage, simultaneous NPC and journal claims and replay after reconnect. No early credit. |
| Inventory and rewards | Compare fresh equivalent saves on original and proposed routes. Same total base XP, Jewels, flags, items and choices. Full bags preserve overflow once. A delivery from a backpack still requires physical turn-in. |
| Daily boundaries | Reject 9/10, missing leader, stale day and a supply delivery. Accept the two valid hunts once each per period. Board-first and journal-first give the same result. |
| Client | Capture both loaders at normal and small GUI sizes, tracker visible and hidden, ready report, pause, resume and final arrow. No overlapping buttons or stale pins. |

Run ./gradlew :common:test --tests 'com.arcaneguilds.quest.*', ./gradlew build and ./gradlew :neoforge:runGameTestServer. Check Fabric and NeoForge bench logs and do the two-player test. Record unavailable checks explicitly. Keep a checkpoint per milestone and update HANDOFF.md. No merge, tag or release.

**Expansion gate.** After the pilot, compare old and new time spent retracing the route, active objective time, reward totals, reports and any blocked steps. Require three fewer NPC returns per chain and no regressions. Review each remaining land file individually. Do not bulk-enable based on the filename. Story rewrites, including Seven Years Gone, are separate review items.
