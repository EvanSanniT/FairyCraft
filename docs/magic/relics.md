# Numbered relics

The second of the six things to chase that Evan picked on Dec 27: ten of each on the whole server, numbered, with the finder's name on them, and free to trade.

- There are ten kinds and ten copies of each, so a hundred on a server, ever. A number is never given out twice, not even when its relic is lost.
- One mage finds at most one of each kind. Whoever wants more has to trade.
- They do nothing in a fight. Using one lifts it over your head in its own light, with its name, number and finder, for everyone near.
- Every find is announced. `/relics` shows how many of each were found and by whom, and a riddle about where the others are. A kind nobody has found is only a shadow.
- Fire and lava don't hurt them. Crates never hold one.

| Relic | Where | Chance |
|---|---|---|
| Crown of the Hundredth Beast | all hundred monsters of [Pandemonium](pandemonium.md) in one visit | 10% |
| The Keeper's Crooked Compass | the end of the [Sky Labyrinth](sky-labyrinth.md) | 2.5% |
| The Ape King's Toothache | a won rematch with the Ape King | 2% |
| The Flute That Won't Play | a won rematch with the Reaper | 2% |
| Last Bolt of the Great Cannon | a won rematch at Phantom Lord | 2% |
| The Drowned Bell | a treasure map | 1.5% |
| The Golden Boot | fishing | 1 in 700 fish |
| Bottled Moonlight | monsters beaten at night under the open sky | 1 in 2,500, less for farmed ones |
| The First Request Stamp | a finished quest | 1 in 300 |
| The Star That Fell Twice | helping to beat a lord of the wild | 2% |

The chances are first guesses, not tuned from real play.

## In the code
- `Relic`: the kinds, riddles and chances. `RelicData`: who found which number, saved with the world. `Relics`: finding, showing, the commands. `RelicTests` plays it on a server.
- `RelicFx` draws the show, `RelicScreen` the page, `tools/art/crates/MakeRelics.java` makes the models and pictures.
- Staff: `/relics give <player> <relic>` hands out the next real number. `/give` makes a copy without a number.
- `FC_BENCH_RELICS=1 ./gradlew :neoforge:runBenchClient` takes the pictures.

![The ten relics](media/relics.jpg)
