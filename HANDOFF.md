# Handoff: fresh requests on every mage's quest board (`server/fix-quest-board-test`)

Brad asked for this on Dec 27 2026, after the GameTest `questsAreTakenAndHandedInAtTheBoard` failed on pull request 291.
**Merging waits for a yes.**

**Last agent:** Claude, Dec 27 2026.

## Cause
A new mage's board has five places. Two first jobs and three dailies have rating 1 and always took all five; fresh requests
start at rating 3. New mages only saw a request when a rare one happened to be up, so the test passed or failed by the clock.

## Done
- `GuildBoard.pick`: two in five places are kept for the fresh requests that suit the mage best. The board isn't any bigger,
  so a brand-new mage sees two dailies fewer there. They are still in the Quest Book.
- `QuestGenTest` checks it at 400 different times for nine ratings. The GameTest now wants two requests, not one.

## Tests (Dec 27 2026)
- All 104 quest JUnit tests pass, and both loaders compile. The full build and the GameTests run on CI.
