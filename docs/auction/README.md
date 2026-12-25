# Auction house (`/ah`)

Players sell the item in their hand for Jewels; everyone else buys it from a chest-style menu, like Jewel Economy's bank and shops.

Code: `common/src/main/java/com/arcaneguilds/auction/`. `AuctionRules` holds the pure rules (unit tested), `AuctionItems` sorts items into types and refuses bound ones, `AuctionData` is the save (`world/data/arcaneguilds_auctions.dat`), `AuctionHouse` has the commands and trades, and `AuctionMenu` is the window. In-game tests: `AuctionTests`.

- **Money** goes through `Jewels`: with Jewel Economy, buyers pay from the bank first, then the purse, and sellers are paid into the bank even when offline. Without it, FairyCraft's own wallet is used and money for an offline seller waits until they log in.
- **Limits** are constants in `AuctionRules`: prices from 1 J to 1,000,000,000 J, 10 listings a player (12 at mage rank C, 14 at B, 17 at A, 20 at S or with a Prestige), 48 hours each (real time, server downtime included). There is no fee.
- **Ended listings** leave the market and wait under *My listings* until the seller takes them back. Nothing is ever deleted.
- **Can't be sold:** magic foci, practice items and soulbound legendaries (also inside shulker boxes and bundles), and anything from creative mode.
- **Closed** in the practice arena, during a duel, within 15 seconds of a fight, to spectators and to staff test characters.
- **Buying asks first.** The answer buttons sit on the bottom row, never where a listing was, so a double click can't buy.
- **Staff:** the tooltip of each listing shows its number; `/ah remove <number>` takes it down and lets the seller collect the item.
