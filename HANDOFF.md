# Spirit King quests for every school
Last agent: Claude • 2027-01-01 • `claude/project-thread-0v1ht2` • asked for by Evan

**Goal:** the stories that go through the Spirit World (`loke`, `x791`) can be finished by a mage of any school. First part of [the beta improvements plan](docs/magic/beta-improvements-plan.md), which also says who builds the rest (Codex and Gemini work on their own branches from `main`).

## Done
- Story battle portals work inside the Spirit World (`Arena.storyRefusal`); duels and the Cup still refuse mages there.
- `quest/SpiritQuests.java`: a mage whose next step is in the Spirit World crosses without Celestial magic or a key. `/drive` opens the gate and takes them home again, and chat offers it once per step. They bring no guests.
- A guest on their own story stays when their host leaves, and guests stay while the host is in a story battle.
- `three_months_in_one_day` is fought in its own arena (`quest_arenas/spirit_world_training_ground.json`, in the king's hall build); `Your Own Shadow` at the windmill hall.

## Next
- Pull request review. Merge and release need Evan's or Brad's yes.
- Then the quest flow, travel, movement speed and hidden bug parts of the plan.

## Decisions and open questions
- The training ground borrows the king's hall build. A build of its own would be nicer.

## How to run
- `./gradlew build`, `./gradlew :neoforge:runGameTestServer` (`SpiritQuestTests`). In a cloud session, point Maven Central at its Google mirror with an init script.

## Tests
- New GameTests: 6 of 6 pass, and all 6 fail on the old code.
- 2027-01-01 run: `./gradlew build` passes for both loaders with JUnit. Full GameTests 939 of 941 before the last test edit: the gate test here forgot to place the Herald (fixed, passes twice since), and `WarpTests.warpTakesYouToEdolasAndSpawnBringsYouBack`, which fails the same way on `main` in this cloud session.
- Nobody has played it in a game client yet.
