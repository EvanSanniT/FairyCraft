# HANDOFF: character merchants' shops

- **Goal:** eight character merchants sell their own magic and five sell a tavern dish (Brad, Dec 26 2026). See "City shopkeepers" in `docs/land/README.md`.
- **Last agent:** Claude, Dec 26 2026
- **Done:** 13 files in `data/arcaneguilds/jewel_shops/`, `CharacterShopsTest`, a GameTest in `TradeShopTests`, docs.
- **In progress:** nothing.
- **Next:** review, then Evan's yes to merge. Delete this file before merging.
- **Tests (Dec 26 2026):** GameTests 797 of 797; both loaders build; unit tests pass except `WikiTest` (needs Python) and one `AutoBackupTest` (needs a Windows symlink right), which cannot run on this PC. Not played in game.
- **Open questions for Evan:** the dish prices and who sells them (they were Brad's pick from the draft). The other 19 characters' magic items need his yes and a code change.
- **How to run:** `./gradlew :common:test :neoforge:runGameTestServer`
