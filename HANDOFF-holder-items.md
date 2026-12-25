# Handoff: Holder items, part 1 (guns)
Branch `magic/holder-items-1-guns`, on top of PR 243. Work in progress: unit tests are green.

Rules (approved by Evan, Dec 24): every Holder spell belongs to an item; four items carried; the bar is the spells of
the item in hand plus one quick-draw spell; X = next item, Shift+X = previous, G = change ammo. Common, Uncommon and one
Rare a day are sold at Kagura's shop; Epic and Legendary are only found.

Done: `HolderItems`, `HolderShop`, `ItemKits`, `LoadoutRules`, the menu, old-save migration, all gun data
(`tools/data/holder_items.py`), `HolderItemsTest`.

Unit tests, wiki and balance are done (guns dials in `balance.json`).

To do: GameTests that start a gun mage with loose spells, guidebook, docs, pictures, pull request. Then Cards and
Requip, Celestial, and last Gravity Sword, Seith and Staves.
