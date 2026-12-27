# Handoff: duel events with crowd betting and a sign-up sheet

- **Goal:** (Brad's request) staff-run duels the crowd can bet on, and a sign-up sheet that draws up to 5 random rounds at one even level in the closed Coliseum. Both are described in `docs/land/README.md`.
- **Branch:** `server/duel-events`, from `main` @ 6eda7589
- **Last agent:** Claude, 2026-12-26
- **Done:** `DuelEvents` (`/duelevent`, `/bet`, `/duelevent signup`, `/duelround`), `EvenLevel`, `ArenaWalls`, `Arena`'s closed round, text, guidebook page, docs, tests
- **In progress:** nothing
- **Next:** pull request only when Brad says so; delete this file first
- **Decisions:** fighters are lent real level 100, Prestige II data rather than scaled hits, so health, Mana and move slots match too. The original is saved with the player. Staff can't skip a sign-up round's two minutes, since players are promised them.
- **Tests:** GameTests 853 of 853. JUnit 855 run: `WikiTest` (no Python) and `AutoBackupTest` (no symbolic links) fail on Brad's PC only. Both loaders package. The walls were checked against the real Coliseum's blocks (no way in or out). Not tried in a real client, with Jewel Economy itself, or on Fabric.
- **How to run:** `./gradlew :common:test :neoforge:runGameTestServer`
