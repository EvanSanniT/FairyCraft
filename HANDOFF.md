# Handoff: duel events with crowd betting

- **Goal:** (Brad's request) staff-run duels the crowd can bet on, as designed in `docs/land/README.md`.
- **Branch:** `server/duel-events`, from `main` @ 6eda7589
- **Last agent:** Claude, 2026-12-26
- **Done:** `DuelEvents` (`/duelevent`, `/bet`), the saved house cut, text, guidebook page, docs, tests
- **In progress:** running all tests
- **Next:** pull request only when Brad says so; delete this file first
- **Decisions:** fights are on fair terms, like the Cup's. The house's cut never exceeds the losing bets, so a win never pays back less than the stake.
- **Tests:** see the last commit message
- **How to run:** `./gradlew :common:test :neoforge:runGameTestServer`
