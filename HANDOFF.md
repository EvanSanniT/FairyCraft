# HANDOFF: beginner guide (branch `server/beginner-guide`)

**Goal** (Brad, Dec 21 2026): FairyCraft teaches a brand-new player without anyone helping. No plan step or issue; asked for directly.

**Last agent:** Claude, 2026-12-21.

## Done
- A mage's first-ever school pick starts and tracks `how_it_works/first_spells` (`ModNetwork.bindSchool` -> `Quests.welcome`).
- Tutorial quests whose giver or turn-in person isn't placed start and finish by themselves (`Quests.selfServed`, `startLesson`, `openBook`). With the person placed, nothing changes.
- A removed quest giver is forgotten by `QuestPlaces`, so nobody is sent to an empty spot.
- `/guide` shows the next thing to do and clickable topics: basics, magic, guilds, money, realms. `/guide tutorial` starts the tutorial on request.
- `docs/PLAYER-GUIDE.md`, README release line and link, `docs/COMMANDS.md`, `docs/magic/quest-format.md`.
- GameTests: `BeginnerTests`; `Step43Tests.spellHitsCountForHitTasks` adjusted.

## Tests
- 2026-12-21, in a clone outside OneDrive: `./gradlew build` passes (both loaders, JUnit). `:neoforge:runGameTestServer` 595/595.
- Not tried in a real client on either loader.

## Merging with open PRs
- **#188** (tutorial step "Mana and Footwork"): `how_it_works.json` is untouched here on purpose. `BeginnerTests` walks the chapter as loaded, so the extra quest is covered. Its new quest also runs without the trainer.
- **#194** (`/ah`): conflicts in `Welcome.java`, where it adds a line to the old `GUIDE` array. Keep this branch's file: `/guide money` shows its `/ah` line by itself once the command exists.

## Open questions
- The tutorial's quest texts name keys as letters (R, C, K) in the JSON. #188 owns that file; making them live keybinds is a follow-up.
- Quests, jobs and bounties pay FairyCraft's own wallet, while land, duels and player bounties use Jewel Economy. The guide explains both; whether to merge them is Evan's and Brad's call.

## How to run
`./gradlew build` and `./gradlew :neoforge:runGameTestServer`. In OneDrive, Gradle's output folders get locked: build in a clone outside it.
