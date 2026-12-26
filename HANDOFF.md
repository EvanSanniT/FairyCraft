# HANDOFF: character merchants' shops

- **Goal:** eight character merchants sell their own magic and five sell a tavern dish (Brad, Dec 26 2026). See "City shopkeepers" in `docs/land/README.md`.
- **Last agent:** Claude, Dec 26 2026
- **Done:** 13 files in `data/arcaneguilds/jewel_shops/`, `CharacterShopsTest`, a GameTest in `TradeShopTests`, docs.
- **In progress:** first full test run.
- **Next:** Brad says when to open the pull request. Delete this file before merging.
- **Tests:** not run yet.
- **Open questions for Evan:** the dish prices and who sells them (they were Brad's pick from the draft). The other 19 characters' magic items need his yes and a code change.
- **How to run:** `./gradlew :common:test :neoforge:runGameTestServer`
