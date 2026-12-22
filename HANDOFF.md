# Handoff: auction house

- **Goal:** (Brad's request) an auction house: `/ah` opens a menu to buy from, sortable by price and item type; `/ah sell <price>` sells the held item. See docs/auction/README.md.
- **Branch:** `server/auction-house`, from `main` @ 319e5ed9
- **Last agent:** Claude, 2026-12-21
- **Done:** code, JUnit tests, GameTests and docs written
- **In progress:** first build and test run
- **Next:** run the tests, try it in a real client, open a PR, Evan reviews and merges (delete this file first)
- **Tests:** not run yet
- **Decisions:** a chest-style menu to match Jewel Economy's bank and shops. 10 listings a player, 48 h, no fee, no broadcast: Evan or Brad can change these in `AuctionRules`.
- **How to run:** `./gradlew build`, `./gradlew :neoforge:runGameTestServer`
