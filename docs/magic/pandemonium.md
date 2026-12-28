# Pandemonium

The castle of a hundred monsters from the Grand Magic Games, as a dungeon to do again and again (Evan, Dec 27: repeated fights must be "entertaining but also engaging"). It is the third part of [the grind](grind.md).

## How it plays
- `/pandemonium` from anywhere, or the portal beside the arena in Kingsbloom, from Level 20. Up to four from one party.
- A hundred monsters: 50 of Class D (1 point), 30 C (2), 15 B (5), 4 A (12) and 1 S (40). Their glow shows the class.
- Each round one mage says how many come out. Which ones is luck, so the Class S monster can come at any time; the page shows the chance.
- Each monster is worth `1 + 2 x (n - 1) / 99` times its points when n come at once: 1.2 times for 10, 2 for 50, 3 for all hundred. That bonus goes in the pot when the round is cleared, and clearing heals a quarter.
- Walk out between rounds with the whole pot. Fall and you keep the plain points of what was beaten; your party fights on.
- About one round in three of five or more brings a golden monster: 25 points if you beat it within 25 seconds.
- At most 8 are out at once (4 more for each other mage), so a hundred at once never slows the server down. The rest wait behind the gates.

## What it pays
- Jewel: a hundred monsters taken one by one are worth half a boss's pay at your own rating, the best run one and a half. Full on the first visit each UTC day, a quarter after that.
- A random armour material for every 20 points and a rare one for every 150, on every visit.
- All hundred: the Castle Gate circle. All hundred in one round: the Falling Swords trail, and the whole server hears of it ([spell styles](spell-styles.md)).
- The best run of the week is on the page and is announced.

## In the code
- `Dungeon`: what it shares with the [Sky Labyrinth](sky-labyrinth.md).
- `PandemoniumRules`: every number, tested by `PandemoniumRulesTest`. `Pandemonium`: the visit, its pot and the week's record. `PandemoniumScreen`: the page.
- It is a `StoryBattles` battle with `rematchLevel` -1, so building the hall, waking up outside, leaving, joining (`/quests join`) and cleaning up are the story battles' own.
- `tools/art/pandemonium_arena.py` builds the hall.
- The monsters are the wild's own beasts, set to the health and damage of story foes at the mage's rating.

## Checking it
- `FC_BENCH_PANDEMONIUM=1 ./gradlew :neoforge:runBenchClient` takes pictures. `PandemoniumTests` plays it on a server.
- `./gradlew :neoforge:runFightPlaytestServer -PfightSizes=10,25,50,100` lets bots play one round of each size and writes `neoforge/build/fight-playtest/dungeons.tsv`.

One bot alone, five magics at four ratings (Dec 27, the last tuning; rounds of 10 and 100 from the run just before it, with ten out at once instead of eight). Bots stand and cast, they hardly dodge, so a person should do better:

| At once | Rounds won | How it feels |
|---|---|---|
| 10 | 17 of 20 | safe |
| 30 | 9 of 20 | a gamble |
| 60 | 1 of 20 | for a party or a very good mage |
| 100 | 0 of 20 | a feat |

![The hall and the page](media/pandemonium.jpg)
