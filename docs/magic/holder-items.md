# Holder items

In Holder magic every spell belongs to an item (Evan, Dec 24 2026). All seven Holder schools work this way: Guns, Cards, Requip, Celestial Spirit, Gravity Sword, Seith and Edolas Staves. A school joins when its file has `start_items`; the rules are in `HolderItems` and `ItemKits`.

## How it plays

Written for guns; cards and Requip armour follow the same rules.

- A new gun mage has the Iron Flintlock and the Brass Revolver, and carries up to four guns. They pick the four in the mage menu, out of a fight.
- X draws the next gun, Shift + X the one before. With empty hands the cast key draws the first one. G changes ammo.
- The bar is the spells of the gun in hand plus one quick draw, a spell of another carried gun. Empty hands have only the dodges.
- A gun opens with two spells. The third, fourth and fifth open at item levels 2, 3 and 4 (a sixth at 4, a seventh at 5). Hits with the gun and casts of its spells both raise it. A Spell Scroll opens the next spell at once, and pays 10,000 Jewel when none is left.
- Card mages start with the Ember and Spark Cards. Requip mages start with Heart Kreuz Armor and Knight's Halberd; Moon Flash and Blumenblatt now belong to Black Wing Armor and Heaven's Wheel Armor.
- Celestial mages start with Taurus and Plue (Canis Minor). Gold keys have four spells, silver keys two, and four small silver keys one. A key with fewer than three spells leaves its empty places for more quick draws (`HolderItems.quickDrawRoom`), so a small key never means an empty bar. Gold keys are never sold: they come from story, rare and S-rank quests (`ItemFinds.goldKey`).
- Gravity Sword, Seith and Staves have only five items each, so each item holds six or seven spells. New mages start with the Common and the Uncommon one: Weighted Practice Blade and Stone-Weighted Scabbard, Threaded Wood Totem and Carved Soul Spools, Lacrima Reed Staff and Lacrima Fork Staff.
- Seith's totems and dolls that hit with their wood are physical, its soul spells stay dark. A Shadow Dragon Slayer eats the dark ones, so every Seith item has something that still hurts.
- New items join the four on their own while there is room. The two starting items have shelf room of their own, so a new mage can still collect three more.

## Where guns come from

Kagura's weapons shop sells the player's own school (and Yukino sells Celestial mages their silver keys): every Common (20,000 Jewel) and Uncommon (60,000) and one Rare a day (200,000). Epic and Legendary guns are never sold. They come from Magic Item Satchels, bosses and rare quests. The server checks the price, the school and that a shopkeeper who sells it is near (`HolderShop`).

## Mages from before

On their first login they get their two starting guns and every gun that now holds a spell they had on a bar or in a saved loadout, whatever its rarity. Those spells are open and first on that gun's bar. Spells they had learned but didn't use stay learned, so they are open when that gun is found. It runs once for each school.

## In the hand

Evan (Dec 25 2026) asked how the items look when held. Each of the 97 guns, cards, keys, swords, dolls and staffs has its own 3D model that matches its menu picture. Everyone sees it, in first and third person.

- Models: `tools/art/voxel/held.py` (colours come from `tools/art/item_icons.py`). Run `tools/art/voxel/build.py` to write them.
- Drawing and arm poses: `HeldItems`. Guns, keys, cards, dolls and staves stay level; swords follow the arm. Guns come up to aim when they fire.
- The item is hidden while a real item is in the main hand, a Requip armour is worn, or a spell swings the weapon itself.
- The legendary dolls float beside the mage, and Mystogan's spare staves hang on the back.
- The 135 magic items of the other schools have models too (`tools/art/voxel/magic_items.py`). Lanterns, tomes, staves and blades are held; gauntlets, rings, pendants, belts, glasses and shoes are worn (flag `worn`) and stay on while the hands are busy. Their menu pictures are drawn from the models by `tools/art/item_icons.py`.
- Pictures: `FC_BENCH_HELD=gun_,key_leo`, with `FC_BENCH_FIRST=1` for the player's own hand.

## Changing it

- Which spell sits on which item: the table in `tools/data/holder_items.py`. Run it to write the move files.
- Strength: the numbers of the school in `balance.json`, checked by the balance table. It plays each item on its own and never swaps mid-fight.
- `HolderItemsTest` holds the rules, and the player text is in the Guidebook page "Magic that lives on items".
- Pictures on the shelf: `tools/art/item_icons.py` draws one for every card, gun, key, sword, doll and staff (`ItemPictures`); Requip armours use `tools/art/voxel/build.py`.

## Keeping it cheap for the server (0.9.8)

In 0.9.7 the server froze and shut itself down: each time a mage's Mana came back, it worked out every spell of every
item they own again, by looking through all 1,877 spells for each pair. A Celestial mage with all 42 keys took 30 s.

- `KitCatalog.movesOfForm` finds the spells of an item, key or form directly. Don't walk `catalog.moves()` per item.
- `ModNetwork.kitTag` keeps what the K menu shows about spells, forms and items, and works it out again only when the
  mage's magic, level, loadouts or items change. Anything that changes by itself (Mana, cooldowns, shops) stays out of it.
- `ModNetwork.syncMana` sends only the Mana bar. Use it for anything that happens every second or more often.
- `MagicSyncCostTest` and `SyncCostTests` fail when a mage who owns everything gets slow again.

## Empty hands (playtest of 0.9.7)

A Holder mage with nothing in hand casts nothing, but the spell bar stays filled with the spells of the item the cast key
or X draws first (`Casting.shownSlot`). An empty bar read as "the loadout symbols are gone".
