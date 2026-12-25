# HANDOFF: shop trades and auction house fixes (server/shop-trades)

**Goal (Brad, Dec 25 2026):** city shopkeepers take money from the bank, their trades look like a villager's and not a
chest, they sell the real magic items, and the `/ah` problems from the shops review are fixed.

**Last agent:** Claude, 2026-12-25

## Done
- `land/TradeShops`, `TradeMenu`, `client/TradeScreen`: the villager-style window for every `ftshop` shopkeeper and any
  `jewelshop.<namespace>.<file>` tag with a file. Bank first, then purse, then carried bills. Works without Jewel Economy.
- Kagura lists the Holder items of the player's own magic, Yukino the silver keys, at the prices in `HolderShop`.
- Yukino's stand-ins (gate key, lacrima, tonic) and the fake Archenemy name are gone: `jewel_shops/yukino.json`.
- Network protocol 29, because the trade window is new to both sides.
- `/ah`: Buy is off the listing slots, closed in fights and to staff test characters, 10 to 20 listings by mage rank.

## Next
- Brad approved the price draft on Dec 25. Evan has not seen it yet, and nothing from it goes in the game before Evan answers. No pull request until Brad says so.
- Draft prices for goods that have none: `docs/land/shop-prices-draft.md`.
- Delete this file in the last commit before the merge.

## Tests
Unit tests pass except WikiTest, which needs a real `python3` (missing on this PC; CI has it). GameTests: 744 of 744.
Seen in the real NeoForge game: all six shops, bank and bill payment, a key bought from Yukino, guns at Kagura's. Fabric only builds; not run.

## How to run
- `./gradlew :common:test`, `./gradlew :neoforge:runGameTestServer`
