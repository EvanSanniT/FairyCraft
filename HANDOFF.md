# HANDOFF: beginner guide and quest pay (branch `server/beginner-guide`)

**Goal** (Brad, Dec 21 2026): FairyCraft teaches a brand-new player without anyone helping, and quests and jobs pay real Jewel Economy money. No plan step or issue; asked for directly.

**Last agent:** Claude, 2026-12-21.

## Done
- **Start:** a mage's first-ever school pick starts `how_it_works/first_spells` once (`ModNetwork.bindSchool` -> `Quests.welcome`). Tutorial quests whose people aren't placed start and finish by themselves.
- **Hands-on tutorial** (`quest/Lessons.java`): every step says what to press, is noticed when done, and leads to the next. New `action` targets `pick_spell`, `cast_spell`, `quest_book`, `guide`; a glowing practice target for `hit` steps. The last lesson pays 50,000 J.
- **One money** (Brad): quests, contracts, world events, guild and magic jobs, board defense, Bellwake, the weekly bounty, `/fc reward jewel`, duplicate finds and town armour all go through `land/Jewels`, so they use Jewel Economy's bank when it is installed. What is left in a player's old wallet moves to their bank one for one at login.
- **Pay** (Brad: 100 J = 1 US dollar, a quest pays 20,000 to 50,000 J): all quest files, keeping their old order (log scale). `QuestRating.pay` for contracts and world events.
- **Claude's numbers, not asked for:** guild jobs 5,000 to 15,000 J, defense 25,000, Bellwake 25,000 / 32,000 / 40,000, weekly bounty 30,000 to 50,000, duplicate finds x100, town armour prices x1000 so gear still costs something.
- **Live keys:** `core/KeyText` turns `{key:cast}` into each player's own key in quest text, hints and move files.
- `/guide` with topics, `docs/PLAYER-GUIDE.md`, README, `docs/COMMANDS.md`, `docs/magic/quest-format.md`, `docs/magic/ftb-quests.md`.

## Tests
- 2026-12-21, in a clone outside OneDrive: `./gradlew build` passes (both loaders, JUnit). `:neoforge:runGameTestServer` 605/605.
- `SkyBankTests.warpBankThenTheWardsThenThePadHome` failed in 2 of 10 full runs of this branch; cause not found. Nothing here touches the warp or the bank. The last 5 runs passed 605/605. `main` had a different one-off failure in 5 runs (`pantherSlicesCutAfterTheWarning`).
- Network protocol is now 22: an older client would show raw key tokens and stick on the "pick a spell" step.
- Not tried in a real client on either loader, or with the real Jewel Economy mod (a GameTest uses a stand-in bank).

## Merging with open PRs
- `origin/main` (with #187, #188, #189, #190 and #193) is merged in.
- **#194** (`/ah`): conflicts in `Welcome.java`. Keep this branch's file: `/guide money` shows its `/ah` line by itself once the command exists.

## Open questions
- Guild land (1,000 J a chunk) and Jewel Economy's own amounts (5,000 J starting purse, 1,000 J gold ingot) are now small next to a 20,000 J quest. Repeating every daily contract and job board quest pays over 1,000,000 J a day. Raising land prices or limiting repeats is Brad's and Evan's call.

## How to run
`./gradlew build` and `./gradlew :neoforge:runGameTestServer`. In OneDrive, Gradle's output folders get locked: build in a clone outside it.
