# Auction house (`/ah`)

Players sell the item in their hand for Jewels; everyone else buys it, or bids on it, from chest-style menus laid out like the auction house of Hypixel SkyBlock.

Code: `common/src/main/java/com/arcaneguilds/auction/`. `AuctionRules` holds the pure rules (unit tested), `AuctionItems` sorts items into types and refuses bound ones, `AuctionData` is the save (`world/data/arcaneguilds_auctions.dat`), `AuctionHouse` has the commands and trades, `AuctionMenu` has the windows and `AuctionInput` the anvil a price or search is typed in. In-game tests: `AuctionTests`.

## The windows

| Window | What is where |
|---|---|
| Auction House | Auctions Browser, View Bids, Manage Auctions (Create Auction when you have none) |
| Auctions Browser | Six item types down the left, 24 listings, and along the bottom: pages, reset, search, back, sort, item tier, BIN filter. A second click on a type shows everything |
| BIN Auction View, Auction View | The item, then *Buy Item Right Now*; or *Submit Bid*, *Bid Amount* and *Bid History* |
| Confirm Purchase, Confirm Bid | The only place where Jewels move |
| Your Bids, Manage Auctions | Everything of yours, and *Claim All* for what has ended |
| Create BIN Auction, Create Auction | Click an item of your bag, set the price and the duration (1, 6, 12 or 24 hours, or 2 days), submit |

## How it works

- **Bids** start at the seller's price, and each new one is at least 15% higher. The Jewels are taken at once. Whoever is outbid gets theirs back at once, also when offline. A bid in the last two minutes moves the end to two minutes later. An auction with a bid can't be cancelled.
- **At the end** the seller is paid and the winner collects the item under View Bids. Nothing ticks for this: it happens when anyone next uses the auction house or joins.
- **Money** goes through `Jewels`: with Jewel Economy, buyers pay from the bank first, then the purse, and sellers are paid into the bank even when offline. Without it, FairyCraft's own wallet is used and money for an offline seller waits until they log in.
- **Limits** are constants in `AuctionRules`: prices from 1 J to 1,000,000,000 J, 10 listings a player (12 at mage rank C, 14 at B, 17 at A, 20 at S or with a Prestige), at most 48 hours each (real time, server downtime included). There is no fee.
- **Ended listings** leave the market and wait under *Manage Auctions* until the seller takes them back. Nothing is ever deleted.
- **Can't be sold:** magic foci, practice items and soulbound legendaries (also inside shulker boxes and bundles), and anything from creative mode.
- **Closed** in the practice arena, during a duel, within 15 seconds of a fight, to spectators and to staff test characters.
- **Buying asks first.** A listing opens its own page first, and that asks again, so a double click can't buy.
- **Staff:** the tooltip of each listing shows its number; `/ah remove <number>` takes it down and lets the seller collect the item. A bid on it goes back to the bidder.
