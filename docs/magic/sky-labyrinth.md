# Sky Labyrinth

The maze in the sky over Kingsbloom from the Grand Magic Games, as a dungeon to do again and again (Evan, Dec 27: rooms that shuffle, and doors you choose by their danger and prize). It is the second dungeon of [the grind](grind.md), after [Pandemonium](pandemonium.md).

## How it plays
- `/labyrinth` from anywhere, or the portal beside the arena in Kingsbloom, from Level 30. Up to four from one party.
- In the hall three doors say what is behind them, how dangerous it is (one of each: green, yellow, red) and what it brings. The first mage to walk into one takes the party along.
- After every room the labyrinth turns: three new doors, and never the same room twice in a row. The eighth room is the Keeper's.

| Room | What to do | Danger changes |
|---|---|---|
| Guards | beat every wave | 2, 3 or 4 waves, how many, how strong |
| Beast | beat one big one | how strong |
| Race | reach the flag over 17 floating stones | 33, 26 or 19 seconds |
| Runes | step on them in the order they lit up; three mistakes lose it | 4, 5 or 6 runes |
| Falling floor | stay up until the bell | 20, 25 or 30 seconds, and how fast it goes |
| Climb | jump up the tower while you weigh little | 55, 45 or 35 seconds |
| Secret | behind a door that says ???, one hall in eight or so | nothing dangerous |

- In the race, the runes, the falling floor and the climb magic and movement forms sleep, so every school has the same chance.
- A room that is lost brings nothing, and the run goes on. The prizes: half again as much Jewel, armour materials, or a rest that heals half.
- From the hall you can go home with the pot at any time. A mage who is beaten in a fight keeps half of it.

## What it pays
- Jewel: a whole run through any doors is worth about one boss at your own rating. Full on the first visit each UTC day, a quarter after that.
- Armour materials behind some doors, one more for every 12 points in the pot and a rare one for every 70.
- Reaching the end: the Maze magic circle. All eight rooms beaten: the Little Clouds trail ([spell styles](spell-styles.md)).
- The best run of the week is on the page and is announced.

## In the code
- `SkyLabyrinthRules`: every number, tested by `SkyLabyrinthRulesTest`. `SkyLabyrinth`: the hall, the rooms and the pot. `SkyLabyrinthScreen`: the page.
- Its place is called `labyrinth`: `sky_labyrinth` is the landmark of the Grand Magic Games quest.
- `Dungeon` is what both dungeons share: a private battle of `StoryBattles`, its foes, materials and the week's record. A third dungeon implements it, takes the next number below zero and joins `Dungeon.ALL`.
- `tools/art/sky_labyrinth_arena.py` builds the nine islands. The places in `SkyLabyrinth` (doors, flag, runes, tower) follow it.

## Checking it
- `FC_BENCH_LABYRINTH=1 ./gradlew :neoforge:runBenchClient` takes pictures of every room. `SkyLabyrinthTests` plays a whole run on a server.
- `./gradlew :neoforge:runFightPlaytestServer -PfightRooms=guards,beast,keeper` lets bots fight in those rooms, each danger, first room of a run. Rooms won of 20 by bots alone (Dec 27; five magics, four ratings; nearly all lost ones are the sword bot, which stands in every blow): guards 20, 18 and 16, beast 17, 16 and 14, and the Keeper 11.
- Not yet played by a person: the times of the race and the climb are worked out from jump heights and distances.

![The hall and some rooms](media/sky-labyrinth.jpg)
