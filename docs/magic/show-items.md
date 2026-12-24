# Items from the show

Fifteen Wardrobe pieces worn by people in the show, each with effects that fit whoever wore it. They change looks only: no stats, no damage, and no block is ever touched.

- **Everyday effect:** it answers to what you do, such as walking, landing, standing still or getting rained on.
- **Trick:** sneak twice quickly. The outcome is random, and everyone near you sees the same one. If you wear several pieces, one of them is picked. Wait five seconds between tricks.
- **How to get one:** finish its quest once. Players who already finished it get the piece when they next join.
- **For staff:** `/fc cosmetic give <player> <id>`.

| Piece | Id | Quest | Everyday effect | Trick |
|---|---|---|---|---|
| Natsu's Travel Cloak | `cape_natsu_cloak` | "The Last Page" (Tartaros) | Embers rise from the rags, your steps leave flames and snow turns to steam | A whirl of fire, a pillar of flame or just a cough of smoke |
| Laxus's Fur Coat | `cape_laxus_coat` | "Lightning Heir" (Battle of Fairy Tail) | Sparks crawl over the fur, and you land like a thunderclap | Lightning strikes you, a ball of static or a ring of sparks |
| Gildarts's Tattered Cloak | `cape_gildarts_cloak` | "Eight Paths of Tenrou" (Tenrou Island) | The ground seems to crack into squares wherever you walk or land | The ground round you comes apart in cubes and falls back into place |
| Mystogan's Cloak | `cape_mystogan_cloak` | "Fall of the Mechanical Guardian" (Edolas) | Sleepy mist curls round your feet | Five magic circles, a wall of fog or a yawn |
| Zeref's Robes | `outfit_zeref_robe` | "Kin of Purgatory" (Tenrou Island) | Shadow drifts round you and grey petals fall where you walk | A dark wave, lost souls or a storm of dead petals |
| Frosch's Frog Suit | `outfit_frosch_suit` | "Day Two: Chariot" (Grand Magic Games) | Every step and jump makes ripples, as if the ground were a pond | A croak and a random number of tiny frogs |
| Laxus's Sound Pod | `acc_sound_pod` | "Parade of Lights" (Battle of Fairy Tail) | Music notes float up while you stand still | One of six tunes that everyone near you hears |
| Gale-Force Reading Glasses | `acc_gale_glasses` | "Runes Across Magnolia" (Battle of Fairy Tail) | Pages and letters whirl round your head while you stand still | A random reading speed from 2x to 120x and a whirl of pages |
| Mavis's Wing Ornaments | `acc_mavis_wings` | "Seven Years Asleep" (Tenrou Island) | Flowers of light bloom in your footsteps | Butterflies, a fairy ring or a burst of flowers |
| Happy's Bundle | `acc_happy_bundle` | "Pack for the Snow" (Mt. Hakobe) | Smells of fish: one tries to jump out now and then | Fishing in the bundle: a fish, a golden fish, bones or an old boot |
| Juvia's Rain Doll | `acc_rain_doll` | "Trial of the Water Mage" (Phantom Lord) | A little cloud rains on you, but when it really rains you get your own sun | A rainbow, a burst of sun or a tiny thunderstorm |
| Loke's Sunglasses | `acc_loke_shades` | "The Lion Spirit's Trial" (Loke) | The lenses flash and golden glitter follows you | Hearts, a golden flare or a lion's mane of light |
| Lucy's Key Ring | `acc_lucy_keys` | "The Golden Lion's Promise" (Loke) | Stars twinkle round the keys, and more of them at night | One of the twelve zodiac signs shines behind you |
| Gray's Necklace | `acc_gray_necklace` | "Under the Same Sky" (Galuna Island) | Snow drifts round you and frost grows under your feet | A snow flurry, and your cape and outfit vanish for a moment |
| Mato's Pumpkin Head | `acc_mato_head` | "Day Three: Pandemonium" (Grand Magic Games) | Confetti pops out of the hat when you jump | Confetti and a random Magic Power Finder score up to 9999 |

## Where things are

- `tools/art/wardrobe/make_show_pieces.py` paints the textures and icons, and writes `ShowPieceModels` and the texts. Run it again after a change.
- `ShowPieces` lists the pieces and their quests. The quest files hand them out through `rewards.cosmetics`.
- `ShowPieceShapes` draws the effects, `ShowPieceFx` decides when they play, and `ShowPieceWorn` puts the piece on the body.
- `ShowPieceShapesTest` keeps each everyday effect under 3,500 points and each trick under 9,000.
- For pictures, run `:neoforge:runBenchClient` with `FC_BENCH_SHOW=1`.

Natsu's cloak is the tattered dark one he comes back in after his year of training ([Natsu Dragneel, Fairy Tail Wiki](https://fairytail.fandom.com/wiki/Natsu_Dragneel)). The colour of Happy's bundle has not been checked against a source.
