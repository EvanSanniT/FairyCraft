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

Kagura's weapons shop sells the player's own school: every Common (20,000 Jewel) and Uncommon (60,000) and one Rare a day (200,000). Epic and Legendary guns are never sold. They come from Magic Item Satchels, bosses and rare quests. The server checks the price, the school and that Kagura is near (`HolderShop`).

## Mages from before

On their first login they get their two starting guns and every gun that now holds a spell they had on a bar or in a saved loadout, whatever its rarity. Those spells are open and first on that gun's bar. Spells they had learned but didn't use stay learned, so they are open when that gun is found. It runs once for each school.

## Changing it

- Which spell sits on which item: the table in `tools/data/holder_items.py`. Run it to write the move files.
- Strength: the numbers of the school in `balance.json`, checked by the balance table. It plays each item on its own and never swaps mid-fight.
- `HolderItemsTest` holds the rules, and the player text is in the Guidebook page "Magic that lives on items".
- Pictures on the shelf: `tools/art/item_icons.py` draws one for every card, gun, key, sword, doll and staff (`ItemPictures`); Requip armours use `tools/art/voxel/build.py`.
