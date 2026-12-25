# My Look and guild marks

Everything about how a mage looks is on one page: **My Look** in the player menu, or the button under the extra slots in the inventory (E). Nothing here changes stats.

## For players
- One click wears a thing, a second click takes it off. Grey things are locked; the tooltip says how to get them.
- **Shown/Hidden** for each part (mark, cape, outfit, extras, armour) and **Hide all**. Picks are kept while hidden, and picking something in a hidden part shows that part again.
- **Guild mark**: every member wears the same mark, on one of 16 places on the body, in one of three sizes and nine inks, all free. Only guild members have a mark.
- The guild's **leader** chooses it ("Change our mark"): one of eleven emblems, or their own drawing on a 32 x 32 grid. An emblem can be drawn on. Members see the change at once.

## For staff
`/guild admin mark <guild> clear` removes a drawing, `block` also stops new ones, `allow` lifts the block. The server log keeps who did it.

## In the code
- `Wardrobe`: the catalogue and the picks. `picks(player)` is what they chose, `look(player)` is what everyone else is told: hidden parts are left out, and so is the mark of a mage without a guild. Anything that others see must use `look`.
- `GuildMark`: the mark (`@` and an emblem's name, or 1,024 cells as 256 hex characters, saved on `GuildData.Guild`), the server's checks when a leader saves, and where a mark sits on the body.
- Client: `LookTab` (the page), `GuildMarkScreen` (emblems and drawing), `GuildMarkArt` (one smooth texture for each different mark, darker along its edges, like ink in skin), `WardrobeWorn` (worn on the body).
- `PlayerFormLayer.preview` draws the player with their look inside a menu.
- `tools/art/wardrobe/make_marks.py` draws the emblems. A new one also needs its name in `GuildMark.EMBLEMS`.
- A new place needs a line in `GuildMark`, one in `Wardrobe`, an icon from `tools/art/wardrobe/make_wardrobe_art.py` and its two texts. `GuildMarkTest` checks that it stays on the body.

## Pictures

![Drawing the mark, and the page](media/my-look/drawing-and-page.jpg)
![Ten places, as a second player sees them](media/my-look/marks-second-player.jpg)
![The button in the inventory](media/my-look/inventory-button.jpg)
