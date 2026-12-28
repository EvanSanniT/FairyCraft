# Spell styles

Evan (Dec 27) liked coloured spells but wanted something more creative. A style has four parts that mix freely, all on **My Look, Spells**:

| Part | How many | What it changes |
|---|---|---|
| Colour | 10 | everything a spell draws, from its white core to its shadows |
| Magic circle | 9 | the drawing of the circle; its size, timing and place stay |
| Trail | 11 | what falls behind a spell in flight, such as petals, coins or butterflies |
| Finishing burst | 9 | what goes off when a spell finishes a foe |

## Rules
- Every part is earned with a feat (`SpellStyles.Feat`), counted from the update on. None is sold and none is in a crate.
- Looks only. Ink outlines stay ink and every shape, size and timing stays the same, so a spell reads as before.
- No black colour: black flames belong to the God Slayers. `SpellStylesTest` checks it.
- Three colours react: Last Stand to its mage's health, Starlight to the night, Seven Lacrima runs through the rainbow.
- Everyone near sees a mage's style. **Others: shown/hidden** on the page keeps other mages in their schools' colours (saved in `config/fairycraft-only-my-spell-style`).

## In the code
- `SpellStyles`: the catalogue, the picks and the feats. A new style needs a line there, an icon and texts from `tools/art/wardrobe/make_style_icons.py`, and for a circle a new row at the end of `tools/art/fx/make_style_seals.py`. Feat counts are saved with the wardrobe.
- `SpellPaint`: moves any colour of a spell to the same place in the style's palette.
- `StyleFx`: which paint a mage has now, their circle, trail and burst. `LedgerEffects` puts the paint on `FxCanvas`, `FxParticles` and `MagicFx` around everything one mage's spell draws, so new spells need nothing of their own.
- `StylePreview`: the moving picture on the page.
- The server only adds `finish` to the hit that finished a foe (`Casting.hitFx`).

## Checking it
`FC_BENCH_STYLES=1 ./gradlew :neoforge:runBenchClient` takes pictures of twelve styles and of the page at three sizes. `SpellStyleTests` plays the feats on a server.

![Styles on real spells](media/spell-styles.jpg)
