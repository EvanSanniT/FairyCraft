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
