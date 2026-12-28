# My Look and guild marks

Everything about how a mage looks is on one page: **My Look** in the player menu, or the button under the extra slots in the inventory (E). Nothing here changes stats.

## For players
- One click wears a thing, a second click takes it off. Grey things are locked; the tooltip says how to get them.
- **Shown/Hidden** for each part (mark, cape, outfit, extras, armour) and **Hide all**. Picks are kept while hidden, and picking something in a hidden part shows that part again.
- **Guild mark**: every member wears the same mark, on one of 16 places on the body, in one of three sizes and nine inks, all free. Only guild members have a mark.
- The guild's **leader** chooses it ("Change our mark"): one of twelve emblems, or their own drawing on a 32 x 32 grid. An emblem can be drawn on. Members see the change at once.
- **Exstallian** (Dragon mages only, from Prestige II): its name, 20 colours for the coat, belly, eyes, pattern, clothes and wings, eight coat patterns, five pairs of wings, and hats, glasses, scarves and outfits. Most are open at once, the grander ones at Prestige III, IV and V. Every Exstallian keeps its own look, so changing magic loses nothing. The page shows one part at a time, with everything to pick for it in view; what this Exstallian wears or lacks anyway is not offered, so every click changes something (`ExceedChoicesTest`; Evan, Dec 27 2026: "I picked one and it stayed the same").

- **Spells**: a mage's own spell style, see [Spell styles](spell-styles.md).

## For staff
`/staff names mark <guild> clear` removes a drawing, `block` also stops new ones, `allow` lifts the block. The server log keeps who did it. `/staff names exceed <player> clear`, `block` and `allow` do the same for the name of an Exstallian, and the log keeps every name given.

## In the code
- `Wardrobe`: the catalogue and the picks. `picks(player)` is what they chose, `look(player)` is what everyone else is told: hidden parts are left out, and so is the mark of a mage without a guild. Anything that others see must use `look`.
- `GuildMark`: the mark (`@` and an emblem's name, or 1,024 cells as 256 hex characters, saved on `GuildData.Guild`), the server's checks when a leader saves, and where a mark sits on the body.
- Client: `LookTab` (the page), `GuildMarkScreen` (emblems and drawing), `GuildMarkArt` (one smooth texture for each different mark, darker along its edges, like ink in skin), `WardrobeWorn` (worn on the body).
- `ExceedMotion`: how an Exstallian moves. It gets what its Slayer does and works out a pose; `ExceedShapes` draws it.
- `ExceedLook`: everything that can be picked for an Exstallian, the prestige it opens at and the server's checks (`wish`). A look is saved by name and by colour number, so only ever add to the end of `COLOURS`. `ExceedLooks` saves it, `ExceedShapes` draws it, `ExceedClient` shows its name and the picture on the page.
- `PlayerFormLayer.preview` draws the player with their look inside a menu.
- `tools/art/wardrobe/make_marks.py` draws the emblems. A new one also needs its name in `GuildMark.EMBLEMS`.
- A new place needs a line in `GuildMark`, one in `Wardrobe`, an icon from `tools/art/wardrobe/make_wardrobe_art.py` and its two texts. `GuildMarkTest` checks that it stays on the body.

## Pictures

![Drawing the mark, and the page](media/my-look/drawing-and-page.jpg)
![Ten places, as a second player sees them](media/my-look/marks-second-player.jpg)
![The button in the inventory](media/my-look/inventory-button.jpg)
![Exstallians in some of what they can wear](media/my-look/exceeds.jpg)
![Its page, and the Exstallian beside its Slayer with its name](media/my-look/exceed-page.jpg)
