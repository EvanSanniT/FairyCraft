# Items from the show

Fifteen pieces for the My Look page, worn by people in the show, each with effects that fit whoever wore it. They change looks only: no stats, no damage, and no block is ever touched.

- **Everyday effect:** it answers to what you do, such as walking, landing, standing still or getting rained on.
- **Trick:** sneak twice quickly. The outcome is random, and everyone near you sees the same one. If you wear several pieces, one of them is picked. Wait five seconds between tricks.
- **How to get one:** only from the cosmetic crate, opened with a key (Evan, Dec 24 2026). The crate is not built yet, so for now only staff can give them.
- **For staff:** `/fc cosmetic give <player> <id>`.

| Piece | Id | Everyday effect | Trick |
|---|---|---|---|
| Natsu's Travel Cloak | `cape_natsu_cloak` | Embers rise from the rags, your steps leave flames and snow turns to steam | A whirl of fire, a pillar of flame or just a cough of smoke |
| Laxus's Fur Coat | `cape_laxus_coat` | Sparks crawl over the fur, and you land like a thunderclap | Lightning strikes you, a ball of static or a ring of sparks |
| Gildarts's Tattered Cloak | `cape_gildarts_cloak` | The ground seems to crack into squares wherever you walk or land | The ground round you comes apart in cubes and falls back into place |
| Mystogan's Cloak | `cape_mystogan_cloak` | Sleepy mist curls round your feet | Five magic circles, a wall of fog or a yawn |
| Zeref's Robes | `outfit_zeref_robe` | Shadow drifts round you and grey petals fall where you walk | A dark wave, lost souls or a storm of dead petals |
| Frosch's Frog Suit | `outfit_frosch_suit` | Every step and jump makes ripples, as if the ground were a pond | A croak and a random number of tiny frogs |
| Laxus's Sound Pod | `acc_sound_pod` | Music notes float up while you stand still | One of six tunes that everyone near you hears |
| Gale-Force Reading Glasses | `acc_gale_glasses` | Pages and letters whirl round your head while you stand still | A random reading speed from 2x to 120x and a whirl of pages |
| Mavis's Wing Ornaments | `acc_mavis_wings` | Flowers of light bloom in your footsteps | Butterflies, a fairy ring or a burst of flowers |
| Happy's Bundle | `acc_happy_bundle` | Smells of fish: one tries to jump out now and then | Fishing in the bundle: a fish, a golden fish, bones or an old boot |
| Juvia's Rain Doll | `acc_rain_doll` | A little cloud rains on you, but when it really rains you get your own sun | A rainbow, a burst of sun or a tiny thunderstorm |
| Loke's Sunglasses | `acc_loke_shades` | The lenses flash and golden glitter follows you | Hearts, a golden flare or a lion's mane of light |
| Lucy's Key Ring | `acc_lucy_keys` | Stars twinkle round the keys, and more of them at night | One of the twelve zodiac signs shines behind you |
| Gray's Necklace | `acc_gray_necklace` | Snow drifts round you and frost grows under your feet | A snow flurry, and your cape and outfit vanish for a moment |
| Mato's Pumpkin Head | `acc_mato_head` | Confetti pops out of the hat when you jump | Confetti and a random Magic Power Finder score up to 9999 |

## For the crate (Brad is building it)

- `ShowPieces.ALL` is the list to draw from, by id.
- `Wardrobe.unlockedIds(player).contains(id)` tells whether the player already has a piece, so the crate can skip it or pay something else.
- `Wardrobe.grant(player, id)` gives it.
- The pieces have no rarity yet.

## Where things are

- `tools/art/wardrobe/make_show_pieces.py` paints the textures and icons, and writes `ShowPieceModels` and the texts. Run it again after a change.
- `ShowPieces` lists the pieces. `WardrobeTest` fails if a quest gives one.
- `ShowPieceShapes` draws the effects, `ShowPieceFx` decides when they play, and `ShowPieceWorn` puts the piece on the body.
- `ShowPieceShapesTest` keeps each everyday effect under 3,500 points and each trick under 9,000.
- For pictures, run `:neoforge:runBenchClient` with `FC_BENCH_SHOW=1`.

Natsu's cloak is the tattered dark one he comes back in after his year of training ([Natsu Dragneel, Fairy Tail Wiki](https://fairytail.fandom.com/wiki/Natsu_Dragneel)). The colour of Happy's bundle has not been checked against a source.
