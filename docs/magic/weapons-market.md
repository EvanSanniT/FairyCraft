# Weapons market

Kagura Mikazuchi's counter at Mermaid Heel in Fiore Hub sells armour as well as weapons. Every armour set is there, piece by piece: the 32 sets you otherwise find in the world and the 10 the towns already sold. FairyCraft runs the shop (`TradeShops`): the trades open like a villager's, and the price comes from the bank first, then the purse, then any bills you carry. It works without Jewel Economy too, with FairyCraft's own wallet.

Holder mages also see the items of their own magic here, at the prices in `HolderShop`.

Buying a piece doesn't skip levels: each still needs its power rating before it protects you.

## Prices

A set costs `(20,000 + 45 x protection x protection) x rarity`, rounded to 10,000, where protection is defence plus 2.5 x toughness. Rarity counts 1 (Common and town sets), 1.5 (Uncommon), 2.5 (Rare), 5 (Epic) or 10 (Legendary). A piece costs its share of the set: chest 35%, legs 30%, head 20%, feet 15%. A quest pays 20,000 to 50,000 Jewel, so the cheapest set is about one quest and the best Legendary set, at 6,150,000, is about 200.

The towns' own armour in the K menu uses the same prices, about double what it was.

## Changing it

- Change the dials in `tools/data/make_weapons_market.py` and run it. It writes `data/arcaneguilds/jewel_shops/weapons_market.json` and the town prices in `magic/armour.json`. `WeaponsMarketTest` checks that every set is sold and that a better or rarer set never costs less.
- `WeaponsMarket` points Kagura at this shop when she loads. To make someone else sell it too, run `/tag <entity> add jewelshop.arcaneguilds.weapons_market`. If staff give Kagura a different `jewelshop` tag, she keeps theirs.
