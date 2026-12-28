# Grand entrances

Evan's pick (Dec 27): how you arrive when you warp. Everyone within 64 blocks sees it.

| Entrance | Earned with | What happens |
|---|---|---|
| Through the Circle | 2 boss rematches won | your magic circle opens on the ground and climbs over you |
| Blossom Wind | 150 monsters finished | a whirl of petals |
| Bolt from the Blue | 5 spell clashes won | lightning strikes three times |
| Out of the Ice | 20 boss parts broken | ice grows around you and shatters |
| Hatched | a Mystery Egg hatched | a giant egg cracks and feathers fly |
| Making It Rain | 2 pieces of armour at +10 | it rains coins |
| Fallen Star | 2 Nightmare rematches won | a star falls from the sky and leaves a crater of light |
| The Front Door | the end of the Sky Labyrinth, twice | a door appears behind you, opens and closes |

## Rules
- Only a show: it hurts, pushes and changes nothing, so it is safe in the spawn city. The crater is light, not a hole.
- It plays after every teleport that counts as travel: `/spawn`, `/home`, `/warp`, `/town`, `/drive`, `/port`, party warps and the random teleport.
- Someone invisible or spectating makes no entrance. **Others: hidden** on the Spells page hides other people's.
- It takes the colour of the mage's spell style if they wear one, and Through the Circle uses their own magic circle.

## In the code
- An entrance is the fifth part of a spell style (`SpellStyles`, `Category.STYLE_ENTRANCE`), so feats, saving and the page are shared.
- `Entrances.arrived` is called from `EdolasSpawn.arrived`, which every kind of travel already uses.
- `EntranceFx` draws them. Door, egg and ice: `tools/art/crates/MakeEntrances.java`. Icons: `tools/art/wardrobe/make_style_icons.py`.

## Checking it
`FC_BENCH_ENTRANCES=1 ./gradlew :neoforge:runBenchClient` takes four pictures of each. `EntranceTests` checks the travel side.

![The eight entrances](media/grand-entrances.jpg)
