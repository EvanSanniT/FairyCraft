# Handoff: Holder items, part 1 (guns)
Branch `magic/holder-items-1-guns`, on top of PR 243. Work in progress: compiles, some tests still red.

Rules (approved by Evan, Dec 24): every Holder spell belongs to an item; four items carried; the bar is the spells of
the item in hand plus one quick-draw spell; X = next item, Shift+X = previous, G = change ammo. Common, Uncommon and one
Rare a day are sold at Kagura's shop; Epic and Legendary are only found.

Done: `HolderItems`, `HolderShop`, `ItemKits`, `LoadoutRules`, the menu, old-save migration, all gun data
(`tools/data/holder_items.py`), `HolderItemsTest`.

To do: red unit tests (FairFights, HolderItems, MagicPersistence, KitRules counts), GameTests that start a gun mage with
loose spells, `StoryFightPlaytest` bots, balance table, guidebook, wiki, docs, pictures. Then Cards and Requip,
Celestial, and last Gravity Sword, Seith and Staves.
