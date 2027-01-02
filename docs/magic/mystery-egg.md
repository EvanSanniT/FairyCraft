# Mystery Egg

The first of the six things to chase that Evan picked on Dec 27. An egg you carry while you play, and which turns into a pet that suits what you did meanwhile. Evan: "not a chicken every time", only a low chance, "like 2%".

## How it plays
- **Choose in My Look → Pets or type `/pet eggs`.** Ask is the default. One offer waits until you take it, skip it or turn eggs off. Ignoring it costs no inventory space. Use `/pet eggs take` or `/pet eggs skip` later. Declining pays nothing and leaves other rewards alone.
- **Ask** keeps hatchlings in your collection until called. **Auto** accepts future finds and calls a hatchling only if you have no pet out. **Off** dismisses offers and pauses warming and hatching without deleting eggs. Use `/pet away` to dismiss a pet already following you.
- **Finding one** starts at 0.5% from a wild or story boss or rematch, 2% from Sky Labyrinth or a Pandemonium visit with at least 30 monsters, 1% from treasure and 5% from the third Hidden Vault chest for its owner. Eligible misses add a quarter of their base rates to a running total. The next roll adds the square of half that total, capped at certainty.
- **Limits.** At least 288,000 server ticks (four hours at 20 TPS) between finds and after claiming. No rolls or luck buildup with an offer waiting, an egg in your player inventory, a full hatchling collection or eggs off. An auto find waits if your bag is full. Crates don't hold eggs.
- **Warming it:** it hatches at 1,000 warmth, an hour or two of play. Only one egg in the bag warms at a time. The item says how far it is and what it likes, never a number.
- **Hatching:** once its carrier is out of a fight it stands before them, knocks three times and bursts. Everyone near sees it.
- What was done most decides. A pet they already have is passed over for the next one. With all of them, the egg is full of Jewel (15,000).
- An egg can be traded or sold, warm or cold.

| Pet | Hatches for | Warmth |
|---|---|---|
| Scrap Pup | monsters beaten by day or indoors | 6 each |
| Midnight Bat | monsters beaten at night under the open sky | 9 each |
| Pebble Golem | bosses | 120 each |
| Pocket Mimic | finished dungeons | 200 each |
| Cloud Lamb | new ground, every 64 blocks | 10 each |
| Tide Turtle | the same in water or a boat, and fish | 25 and 40 each |
| Errand Penguin | finished quests | 80 each |
| Ordinary Chicken | nothing: 2% of all eggs, announced to the whole server | |

- Farmed monsters count for less, by the share satchels use. Ground counts again only after 160 other patches, so riding in circles does nothing.
- The pets follow the rules of all pets: they only look nice, and hide in duels and PvP zones. They can't be bought with gems.

## In the code
- `EggRules`: every number, tested by `EggRulesTest`. `MysteryEggs`: finding, warming, hatching, tested by `MysteryEggTests`. `MysteryEgg`: the item; its warmth is kept in its custom data.
- `PetFx.hatch` shows the egg, `PetPose` moves the pets, `tools/art/crates/MakePets.java` makes the models.
- For staff: `/give <player> arcaneguilds:mystery_egg`, or `/pet give <player> golem`.
- `FC_BENCH_PETS=egg ./gradlew :neoforge:runBenchClient` takes pictures of the egg and its pets.

![The egg and its pets](media/mystery-egg.jpg)
