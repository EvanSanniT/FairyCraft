# My Look and guild marks

Everything about how a mage looks is on one page: **My Look** in the player menu, or the button under the extra slots in the inventory (E). Nothing here changes stats.

## For players
- One click wears a thing, a second click takes it off. Grey things are locked; the tooltip says how to get them.
- **Shown/Hidden** for each part (mark, cape, outfit, extras, armour) and **Hide all**. Picks are kept while hidden, and picking something in a hidden part shows that part again.
- **Guild mark**: 16 places on the body, three sizes, a small nudge, nine inks and four designs, all free. Only guild members have a mark.
- The guild's **leader** draws the guild's own mark on a 24 x 24 grid ("Draw our mark"). Members see the change at once.

## For staff
`/guild admin mark <guild> clear` removes a drawing, `block` also stops new ones, `allow` lifts the block. The server log keeps who did it.

## In the code
- `Wardrobe`: the catalogue and the picks. `picks(player)` is what they chose, `look(player)` is what everyone else is told: hidden parts are left out, and so is the mark of a mage without a guild. Anything that others see must use `look`.
- `GuildMark`: the drawing (576 cells as 144 hex characters, saved on `GuildData.Guild`), the server's checks when a leader saves, and where a mark sits on the body.
- Client: `LookTab` (the page), `GuildMarkScreen` and `MarkShapes` (drawing), `GuildMarkArt` (one texture for each different drawing), `WardrobeWorn` (worn on the body).
- `PlayerFormLayer.preview` draws the player with their look inside a menu.
- A new place needs a line in `GuildMark`, one in `Wardrobe`, an icon from `tools/art/wardrobe/make_wardrobe_art.py` and its two texts. `GuildMarkTest` checks that it stays on the body.

## Pictures

![Drawing the mark, and the page](media/my-look/drawing-and-page.jpg)
![Ten places, as a second player sees them](media/my-look/marks-second-player.jpg)
![The button in the inventory](media/my-look/inventory-button.jpg)
