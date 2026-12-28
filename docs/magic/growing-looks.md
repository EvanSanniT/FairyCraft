# Looks that grow with you

Evan's pick (Dec 27): looks that show what you have done. Each has five stages and is never sold or found in a crate.

| Look | Grows with | Stages at |
|---|---|---|
| Battle-Worn Cloak | bosses beaten, story bosses and rematches included | 1, 10, 30, 75, 150 |
| Scarf of Broken Scales | parts broken off bosses in rematches | 1, 8, 25, 60, 120 |
| Courier's Hat | finished quests | 5, 25, 75, 200, 500 |

The cloak goes from new to torn, gets bones on its shoulders and ends with a burning hem. The scarf turns from wool into scales, claws and spines. The hat fills with pins and feathers and ends in gold. The last two stages also shed embers, glints or letters. Quests and broken parts from before the update count; bosses count from the update on.

## In the code
- `GrowingLooks`: what counts and the stages. The stage is worked out from the count, never saved. The player's pick is the plain id; `Wardrobe.look`, which everyone is told, adds the stage ("cape_battle_cloak_3"), and that is the name of the model and texture.
- `GrownFx`: what the last two stages shed.
- `LookTab`: shows the look as it is now, and how far the next stage is.
- Drawings: `GROWING` in `tools/art/wardrobe/make_show_pieces.py`.

## Checking it
`FC_BENCH_GROW=1 ./gradlew :neoforge:runBenchClient` takes pictures of every stage from both sides. `GrowingLooksTest` and `GrowingLookTests` check the steps.

![The five stages](media/growing-looks.jpg)
