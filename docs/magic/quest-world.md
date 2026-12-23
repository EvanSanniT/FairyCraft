# The quest world

`/fc quest setup` (staff) puts every quest person and place into the world, so nobody walks to each one. In the staff menu (`/staff`) it is the Place all button under Quests, Not placed yet. The code is `quest/QuestWorld.java`; the data is in `data/arcaneguilds/quest_world` and `quest_sites`.

## How it decides where things go

- **On the Fiore hub map** (recognised by six of its warp lodestones) it follows `fiore_v15.json`: townsfolk and town places stand at spots picked by hand in Magnolia, Tenrou and Galuna, and the places the map doesn't have are built as landmarks in the open sea round the city.
- **On any other world** it follows `anywhere.json`: townsfolk and town places stand round the world spawn, and each landmark looks for open sea, a beach or flat ground further out. If the spawn is out at sea, the townsfolk go to the nearest shore.
- Spirit World spots go to the Gate Plaza and the Hall of the King. The Edolas spots go to the Royal City and near the guild hall's site. Run it again after the Royal City is built and those two spots move there.

It never moves a spot staff already set and never builds over anything but plain terrain. If something is in the way, the landmark moves a little. Wrecks, ruins and mines deep under it stay as they are. All 34 landmarks take about 3.5 minutes on the hub and about 8 on a new world, where the land has to be made first. It works about 12 ms per tick, so people can keep playing, and it goes on after a restart. The ground it covers is saved in the world folder (`arcaneguilds_quest_sites`), and `/fc quest setup undo <name>` or `undo all` puts it back.

Landmarks can't be dug up or claimed by guilds. Fighting and mobs work there as anywhere else.

The Trial Ground (`trial_ground`) is optional and isn't placed: without it, trials run around the player.

## The landmarks

`python3 tools/art/quest_world/make_sites.py` builds all 34 (about 30 seconds). The builds are in `sites_story.py`, `sites_towns.py`, `sites_wild.py` and `sites_training.py`, and the shapes they share (islands, cliffs, trees, cottages, towers) are in `kit.py`. Add names to rebuild only those and draw them, or `--draw` to draw all, in `build/quest-sites/`. The script fails if a spot has no floor or headroom, or can't be walked to from the water. Most landmarks are 120 to 220 blocks wide. They are the outsides in the shared world; private story battle arenas are separate.

The canon ones follow what the Fairy Tail wiki says about each place, built from original designs:

| Landmark | What it follows |
| --- | --- |
| Tower of Heaven | [R-System](https://fairytail.fandom.com/wiki/R-System): overlapping tubes, gold, a twisted stair, a green sphere with red eyes under a golden cone |
| Phantom Lord | [Phantom Lord arc](https://fairytail.fandom.com/wiki/Phantom_Lord_arc): a castle on mechanical legs with a great cannon |
| Oshibana and Eisenwald stations | [Oshibana Town](https://fairytail.fandom.com/wiki/Oshibana_Town): a small town round its station |
| Worth Woodsea | [Worth Woodsea](https://fairytail.fandom.com/wiki/Worth_Woodsea): a dark forest with an old city and a cave shrine |
| Sky Labyrinth | [Grand Magic Games](https://fairytail.fandom.com/wiki/Grand_Magic_Games/X791): a maze made of Crocus's own buildings inside a turning globe |
| Grimoire Heart's airship | [Grimoire Heart Airship](https://fairytail.fandom.com/wiki/Grimoire_Heart_Airship): a dark boat hull, an upturned boat as its roof, two prows with heads, a rear tower |

## The Training Grounds

`training_grounds` is where the tutorial's lessons have their stops, a green rise about 115 blocks across whose edge is level with the city's streets. On the hub it stands just outside the West Gate; players walk there along the West Road (`west_road`, built on the hub only) or use `/warp training`, which chat offers to new mages. Clockwise from the landing: the Spell Range, the Hammer Lane with its Mana spring, the Sparring Ring, the Great Helmet and the Library.

A Guild Trainer stands at four stops and a Guild Master in the Library. They are copies (`guild_trainer#2` in `sites.json`): quests treat them as the same person, the arrow points to the nearest one, and the ones in town stay where they are.

## Adding one

1. Write a function in one of the `sites_*.py` files with `s.place(...)` and `s.person(...)`, add its name to `ORDER` in `make_sites.py`, and run `make_sites.py <name>` to see it.
2. Add its middle to `sites` in `fiore_v15.json`.
3. For a person or place that belongs in town, add it to both layout files instead.

`QuestWorldTest` fails while a quest uses a person or place that neither has.
