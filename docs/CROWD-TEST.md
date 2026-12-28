# Crowd test: how many players one server holds

`:neoforge:runCrowdTestServer` fills one server with simulated players in stages and measures how long each server update (tick) takes. A server keeps full speed, 20 updates a second, while an update takes 50 ms or less. The test reports numbers and never fails on them, because they depend on the machine.

## Results, 27 December 2026

A fast desktop PC (Intel Core Ultra 7 265K), 8 GB of memory, the full Fiore map, view distance 8, simulation distance 6, always midnight.

| Players | Updates a second | Typical update | 95% are under | Mobs, items and players |
| ---: | ---: | ---: | ---: | ---: |
| 20 | 20.0 | 35 ms | 41 ms | 1,488 |
| 50 | 11.6 | 85 ms | 90 ms | 3,323 |
| 100 | 6.1 | 162 ms | 174 ms | 5,424 |
| 200 | 2.6 | 384 ms | 431 ms | 9,606 |

- **The limit is somewhere between 20 and 50 players for this mix.** A straight line between those two stages crosses 50 ms at about 29. That is an estimate; no stage was run there.
- **Casting is not the cause here.** `Casting.tick` took under 0.6 ms in 95% of updates at every size. Few spells hit anything, so use `runLoadTestServer` for the cost of busy fights.
- **Mobs** take 24 to 40% of the time, and **keeping land running** (random ticks, spawning, loading, saving) 19 to 44%.
- **Working out who can see which mob** grows fastest: 7% at 20 players, 52% at 200. Minecraft checks every tracked entity each time a player moves (`ChunkMap.move`).
- At 100 players 30 were still waiting for land when measuring began, and at 200 it was 98, so those two stages would be somewhat slower with everything loaded.

## What it does and does not cover

- Of ten players four walk about in town, three hunt monsters in parties, two run through far-off land and one duels. More players in one place, or fewer awake in the wild, cost less.
- Only FairyCraft and its required libraries are loaded, not the rest of the modpack. Lithium may lower the numbers and other mods may raise them.
- The simulated players are real server players with real movement packets, but nothing goes over a network.
- Naturally generated structures are off outside the hub.
- A rented server can be slower or faster than this PC.

## Running it

It needs a world with the finished Fiore map. Make one once from a copy of a world that has the hub (`region`, `entities` and `poi` are enough). This took 95 minutes:

```
./gradlew :neoforge:runCrowdTestServer -PcrowdWorld=<copy of the hub world> -PcrowdPrepare
```

Copy `neoforge/build/crowd-test/world` somewhere safe, then use it for every run:

```
./gradlew :neoforge:runCrowdTestServer -PcrowdWorld=<finished world> -PcrowdMemory=8G
```

`-PcrowdPlayers=20,50`, `-PcrowdSeconds=30` and `-PcrowdProfile` (a Java Flight Recorder file) change the run. The report is printed and written to `neoforge/build/crowd-test/crowd-test.md`. Your own world folder is only read. Close heavy programs first.

## Traps

- Don't use `helper.onEachTick` in a GameTest with a huge time limit: it walks one entry per tick of the limit every tick, which added about 40 ms to each update in the first runs.
- After the 200-player stage the server never finished closing: `ChunkMap.processUnloads` kept putting the same work back while land was still being made. The test now exits without saving, since its world is a throwaway copy. Whether a real, overloaded server can hang this way when stopped is not known.
