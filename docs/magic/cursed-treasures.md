# Cursed treasures

Evan's pick (Dec 27): treasures that are powerful against monsters but have a funny catch.

| Treasure | Good | Catch |
|---|---|---|
| The Loudmouth | spells hit monsters 25% harder | shouts your name and coordinates to the server, at most every 3 minutes while you fight |
| Greedy Gloves | quests and fights pay double, up to 10,000 Jewel extra a day | every monster within 32 blocks comes for you |
| The Hungry Spoon | each monster beaten heals a tenth of your health | your hunger drains much faster, and it asks for more |
| Crown of the Rooster | one hit in ten is three times as strong (20% more on average) | you cluck and lay eggs, and chickens follow you |
| Two-Faced Coin | each hit is doubled or halved (25% more on average) | swaps two hotbar slots while you fight, never the one in your hand |
| The Frog King's Boots | higher jumps, no fall damage, 10% harder hits | they hop when they feel like it; sneaking holds them still |

## Rules
- Using one wakes it; it works from anywhere in the bag. One at a time. Once awake it clings for ten minutes, so nobody wakes the gloves only for the moment a quest pays.
- Nothing helps against players. They sleep in fair duels and the practice arena.
- Found with bosses (3%), at the end of a dungeon (6%), under a treasure map (4%) and with a lord of the wild (8%). Finds are announced. They can be traded; none is sold or in a crate.
- In a dungeon or a private battle the Loudmouth only shouts to people nearby.
- The gloves only wake monsters that have no target and are free to roam, not the foes of someone else's quest.

## In the code
- `com.arcaneguilds.curse`: `Curse` (the six and their numbers), `CurseItem`, `Curses` (finding, waking, the good and the catch). `Curses.earn` pays quests and fights; new fights should use it instead of `Jewels.pay`.
- `CurseFx` draws the waking treasure by its owner's shoulder.
- Drawings: `tools/art/crates/MakeCurses.java`.

## Checking it
`FC_BENCH_CURSES=1 ./gradlew :neoforge:runBenchClient` takes pictures of all six. `CurseTests` tries every good and every catch.

![The six cursed treasures](media/cursed-treasures.jpg)
