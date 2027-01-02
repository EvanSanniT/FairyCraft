# The quest world

`/fc quest setup` (staff) puts every quest person and place into the world, so nobody walks to each one. In the staff menu (`/staff`) it is the Place all button under Quests, Not placed yet. The code is `quest/QuestWorld.java`; the data is in `data/arcaneguilds/quest_world` and `quest_sites`.

## How it decides where things go

- **On the Fiore hub map** (recognised by six of its warp lodestones) it follows `fiore_v15.json`: the quest people and the town's story gates stand in [the Quest Village](#the-quest-village) outside the West Gate, a few spots are picked by hand on Tenrou, Galuna and at the harbour, and the places the map doesn't have are built as landmarks. First the sea round the city becomes [the mainland](#the-mainland), and most landmarks stand on it.
- **On any other world** it follows `anywhere.json`: the Cup's arena, the harbour and the two islands' places stand round the world spawn, and each landmark, the Quest Village too, looks for open sea, a beach or flat ground further out. If the spawn is out at sea, the townsfolk go to the nearest shore.
- Spirit World spots go to the Gate Plaza and the Hall of the King. The Edolas spots go to the Royal City and near the guild hall's site. Run it again after the Royal City is built and those two spots move there.

It never moves a spot staff set themselves and never builds over anything but plain terrain. If something is in the way, the landmark moves a little. Wrecks, ruins and mines deep under it stay as they are. The hub takes about 15 minutes with players online (the mainland is most of it) and about 8 with nobody on; a new world takes about 8, because its land has to be made first. It works about 12 ms per tick, so people can keep playing, and it goes on after a restart. The ground it covers is saved in the world folder (`arcaneguilds_quest_sites`), and `/fc quest setup undo <name>` or `undo all` puts it back.

Landmarks can't be dug up or claimed by guilds. Fighting and mobs work there as anywhere else.

The Trial Ground (`trial_ground`) is optional and isn't placed: without it, trials run around the player.

## The mainland

On the Fiore hub map the round sea becomes one country, laid out like Fiore in the show: snowy mountains with Mt. Hakobe in the north, the Worth Woodsea in the west, stations and autumn woods in the east, desert and red canyons beyond them, meadows and Crocus's palaces in the south, and Galuna, Akane Resort and the Tower of Heaven out at sea, reached over sandbars. Paved roads run from the city gates, so nobody has to swim or fly to a landmark.

- **Back up the world first.** The mainland has no undo (the landmarks do).
- It only fills open water. A column stays exactly as it is if it isn't water at sea level, if anything is built in it or over it, or if a guild has claimed the chunk.
- If landmarks already stand in the sea from an earlier setup, it says so and leaves the sea alone. Run `/fc quest setup undo all`, then `/fc quest setup`.
- It goes on after a restart where it stopped. `/fc quest setup status` shows how far it is.
- None of the wild's mobs appear on the mainland or within 420 blocks of the world spawn.

`tools/art/quest_world/read_map.py` reads the map's surface and `make_mainland.py` draws the land (coast, roads, heights, where each landmark stands) into `quest_world/mainland.bin` and `mainland.json`. `quest/Mainland.java` raises it. `Mainland.height(server, x, z)` gives the ground's height, or 0 where there is none. `WildLandsTest` walks from the gates to every landmark and fails if one is cut off.

## The outer provinces

On the hub map Fiore goes on past the mainland, to 4,500 blocks from the city. First come twelve provinces, one for each of our land biomes, each some 1,500 blocks across and placed where the show has its like. Hakobe is in the north, then clockwise Lacrima Vale, Ashen Wastes, Desierto, Clover Canyonlands, Clover Hills, Tenrou Jungle, Crocus Fields, Oshibana Woods, Worth Woodsea, East Forest and Moonlit Glade. The south-west stays sea.

- Beyond them, from about 3,000 blocks out, lie the **marches** (`Provinces.MARCHES`): thirteen more, the same countries again, in another order; only the desert goes straight on.
- They appear by themselves as players walk there. No command is needed and nothing is rebuilt. Land that was explored before the update keeps its shape and stays open to build on.
- The world's own hills and rivers stay. Where the generator would make open sea, new land rises (`Provinces.top`), and it sinks to a shore near older land.
- The quest landmarks stand there too, as in the wilds, and so do the wild's mobs and camps. Round the city there are still none.
- `/rtp` belongs to FTB Essentials, but `quest/RandomTeleport.java` says where it may land: at least 5,000 blocks out, 150 blocks from quest places, zones, guild land, spawn, the Rift Gate and the Sky Bank, and only on dry, open ground. Seas and rivers are skipped by the biome tag `arcaneguilds:watery`: add any new water biome to it. Set `min_distance` to 5000 under `rtp` in `serverconfig/ftbessentials.snbt` as well: if an update of that mod ever breaks our hook, its own setting still keeps players out of Fiore.
- `quest/Provinces.java` is the drawing, `WildLands.raise` makes the land.

## The outer towns and the Fiore Railway

Evan's wish (Dec 24 2026): towns from the show in the outer provinces, linked by trains you can ride. `/fc quest setup` builds them after the landmarks and only on land nobody has explored, so nothing players know changes.

![Shirotsume, Hosenka, Onibus and Acalypha](media/railway/towns.jpg)

![A train at Crocus station](media/railway/train.jpg)

![Walking down the aisle while the train drives](media/railway/walking-inside.jpg)

![The six towns of the marches](media/bigger-world/towns.jpg)

| Town | Where (x, z) | What it is |
| --- | --- | --- |
| Crocus | -240, 2256 | the flower capital: the palace in its round lake, ring streets, flower beds |
| Hosenka | -2160, -48 | the hot spring town in the hills: bath houses, bamboo, lanterns |
| Shirotsume | -160, -1792 | the snow town: log inns round a frozen pond |
| Onibus | 880, -1760 | the theatre town |
| Acalypha | 1360, 1536 | the merchants' town: market halls and a clock tower |
| Oak | -900, -3352 | the town under the giant oaks, with walks in the branches and the empty castle of a fallen guild |
| Malba | 3352, -640 | the desert city: an oasis, a sun temple with a golden dome, a covered bazaar |
| Clover | 3352, 1040 | the meadow town: a square like a four-leaf clover, the round meeting hall, dairies |
| Margaret | 1200, 3352 | canals and arches: a stone serpent round the fountain, an aqueduct, stepped gardens |
| Freesia | -160, 3352 | the perfume town: striped flower fields, glass houses, copper stills under a giant freesia |
| Balsam | -3352, 640 | the terrace village: baths and tea houses on green steps under a waterfall |

- **Towns** (`tools/art/quest_world/sites_outer.py` and `sites_ring.py`) are fitted to the ground by `Groundwork.Town`: 26 blocks of hillside round each are blended up or down to its streets. Each has two people with a side story, a job board clerk and town life like the older towns.
- **The line** (`Railway`, `RailRoute`) is one round trip: Acalypha, Crocus, over the sea to Hosenka, Shirotsume, Onibus, east and round the marches by Malba, Clover, Margaret and Freesia, under the Southern Sea to Balsam (`Data.dark`, a tunnel with no track in it), Oak, then the old viaduct through Eisenwald and Oshibana. It follows where the towns really stand. The bed keeps near the ground, never climbs more than 1 in 9, and is laid in pieces of about 48 blocks (`Groundwork.Track`): banks, viaducts, cuttings and lit tunnels. On the hub map that is about 11,000 blocks and takes four to five minutes.
- **Dark stretches:** a piece on land that is claimed or was explored before is left out. Stone gates (`Groundwork.Mouth`) close the ends, and the train takes its riders from one to the next in five seconds of darkness. That is also how it gets from Onibus to the viaduct and from Oshibana to Acalypha, so no track is laid near the city.
- **Trains** (`Trains`, `RailCar`): an engine and two carriages of ten seats. Where each one is follows from the world's time alone, so nothing runs where nobody is; its three entities exist only near players and are never saved. A train comes to each station about every two minutes and waits 15 seconds. Riders can't be hurt, can't fight and can't get off between stations.
- **Walking about** (`Aisle`, Evan Dec 26 2026): riders stay passengers, and their own keys move their place in the carriage. They walk down the aisle and through the open door into the next carriage, push towards a free seat to sit, and any other way to get up. The server decides; one's own client only runs ahead of it. Fists, pistons and explosions do nothing to a train.
- Whoever logs out comes back on the next platform.
- The train is drawn from blocks at half size (`tools/art/quest_world/make_train.py`, `RailCarRenderer`).
- **Undo:** `/fc quest setup undo railway` takes the track away. Undoing one of the towns takes the track along; run setup again to lay it anew.
- On other worlds the outer towns stand a third as far from the spawn, without a railway.

## The map's signs

The hub map's own signs came in small bold dark letters on dark wood. `HubSigns` writes each one again when a player first comes near: the same words, not bold, in a light shade of the same colour with a dark outline. It is saved with the world. Signs players wrote have no styling and are left alone.

## Fiore is locked

On the hub map players can walk, ride, fight, quest, sit down, open doors and chests everywhere in Fiore, but they can't change it: everything within 1,240 blocks of the middle of the world, the mainland and its islands, and the outer provinces (except land that was explored before they came). That covers breaking and placing, buckets, fire, TNT and creepers, endermen and withers (NeoForge), trampled fields, item frames, paintings, armour stands, flower pots, signs, candles, and arrows shot at pots. Fire goes out and never spreads. The code is `Land.lockedBlocks` and `QuestWorld.inFiore`.

- Staff in creative build as before.
- Guilds can't claim land in Fiore. Land a guild already holds there stays theirs to build on.
- `/fc quest setup lock` says whether it is on; `off` and `auto` switch it.
- Outside, players build and dig as they like, except at the wild landmarks.

## The wilds

Outside Fiore the Overworld is open country to build and live in, like normal Minecraft. Land that nobody has explored yet is a random mix, about half Minecraft's own biomes and half Fairy Tail ones, so `/rtp` can land in either. Land from before the update stays as it is: `quest/WildLands.java` notes which chunks existed (`data/arcaneguilds_old_land_2.dat` in the world folder, noted afresh when the map grew), and nothing within 1,240 blocks of the middle of the world changes. Land that was made ahead with a tool such as Chunky counts as explored.

- Minecraft's Overworld biomes keep their plants and animals. FairyCraft mobs replace hostile biome spawns, including in caves. Minecraft's own monsters don't come by themselves in the Overworld or any of our worlds, Edolas included, whatever would bring them: the dark, spawners, structures, sieges, patrols, raids, phantoms or the warden (`quest/VanillaMobs.java`). Spawn eggs, `/summon`, quests and spells still work, and trial chambers keep theirs. The Nether and the End keep theirs until staff say `/fc wild vanilla nether off` or `end off`. The hub map's generator only knows plains, so there `WildLands` picks from 18 land and 5 sea biomes and grows what belongs in them. `VANILLA` in that file is the share, in percent.
- There are 14 Fairy Tail biomes, each about 3,000 blocks across in the wilds: Hakobe Snowfields, Worth Woodsea, East Forest, Oshibana Woods, Crocus Flower Fields, Clover Hills, Clover Canyonlands, Desierto Desert, Ashen Wastes, Lacrima Vale, Moonlit Glade, Tenrou Jungle, Sunlit Sea and Storm Sea. Caves, ores and heights are Minecraft's own.
- Each of ours has its own ground, trees, rocks and landmarks, with quest people who give and take the same quests as the ones round the city. `/locate structure arcaneguilds:hakobe` finds one.
- Bandits pitch camps with a chest in ours, and there is more to find (next).

### What there is to find

In our biomes, in the wilds and in Fiore's outer provinces. `WildFinds` builds these while the land is made, from the stone of each biome.

- **Ruins:** a broken watchtower, a shrine with a magic circle, a guild hall without a roof, and a sunken court. Each has a few guards and a chest, about one every 300 blocks.
- **Dungeons:** under a broken gate a stair leads down to a great hall, two guard rooms and a vault. The guards come from Minecraft's trial spawners, so there are more for more players and they come back after half an hour. The last one, the Keeper, leaves a key for each player who fought it, and the key opens the vault, once for each player.
- **Chests for everyone:** Ruin and camp chests open a private loot window. Take individual stacks and click the gold nugget in the bottom right to collect Jewels once. Unclaimed loot stays in that chest for you. Other players have separate loot. Treasure maps without a physical chest still pay on discovery.
- **Lords of the wild:** every 25 to 45 minutes a giant beast turns up near someone out there, one kind for each biome (`WildLords.ALL`). Everyone within 1,000 blocks hears of it. It is as strong as the mages near it and as tough as a story boss. Everyone who hurts it is paid by their share and gets a treasure map; the top helper also gets an Item Satchel. It leaves after 20 minutes, or when nobody comes for 4.
- **Treasure maps:** from chests, lords and now and then a bandit. Using one marks a spot 220 to 520 blocks away. Hold it to see the way, and use it there to dig up the treasure. One time in three somebody was watching. No block changes, so they work in Fiore too, but never within 520 blocks of the world spawn.
- Staff: `/fc wild lord`, `/fc wild stop` and `/fc wild build <tower|shrine|hall|court|dungeon>` (no undo).
- `tools/art/quest_world/make_finds.py` writes what they hold (`loot_table/finds`).

### Along the roads

Country roads join the towns of the outer provinces (`Roads.WAYS`), paved with what the biome has, with lamp posts and plank bridges. Every 105 blocks there is something beside them, about 230 places in all, and beyond Fiore the same kinds turn up here and there (`Waysides`). They are made with the land, so only land nobody has seen yet has them.

- **Farms:** the farmer gives each player some food once a day.
- **Inns:** a meal and a rest once a day: full health, food and Mana.
- **Caravans:** the peddler sells treasure maps, golden apples and the like for Lacrima Shards.
- **Robbed carts:** the traveller asks for help and four robbers or goblins come. Beating them pays 4,000 to 7,000 J and some shards or a treasure map, once a day.
- **Roadside shrines:** ring the bell once a day for a short blessing, 500 to 1,500 J or a rest. They never give Lost Magic; that stays with the heavenly shrines, which look different.
![Farms, inns, caravans and busy towns](media/bigger-world/lived-in.jpg)

- The people are `Wayfarer`s. What they say is in `data/arcaneguilds/town_life/waysides.json`.
- Staff: `/fc wild build <way_farm|way_inn|way_caravan|way_shrine|way_wreck>` (no undo).

### Who lives there

Every biome of the wilds has at least four hostile kinds, from weak to strong (at sea look for reef crabs), by day and by night. The kinds are the show's; the designs are our own. Every heavy blow is shown before it lands and can be sidestepped, and none of them breaks blocks. There are spawn eggs for all.

For crafting, hunt bandits for gunpowder, dark mages for ender pearls, goblins for rotten flesh, harpies for string, mandragoras for spider eyes, dire wolves for bones and horned toads for slimeballs. These share existing loot rolls.

![The new monsters](media/bigger-world/monsters.jpg)

| Kind | Health | How it fights |
| --- | --- | --- |
| Goblin (field, horned) | 14 | in groups of 2 to 5, with clubs |
| Bandit (raider, archer, brute) | 20 to 48 | sword, bow or axe |
| Harpy | 22 | from the air, with gusts of wind; rests on the ground after three |
| Dark mage (shadow, flame, frost, storm) | 26 | bolts; fire burns, frost slows, lightning is quicker |
| Weretiger | 30 | fast, leaps |
| Lizardman (spiked, crocodile) | 32 | blade; the spiked one hurts whoever strikes it |
| Dire wolf (frost, ember, shade) | 26 | in packs; the frost one slows, the ember one burns |
| Mandragora (rose, ghost, ember) | 28 | roots burst from the ground where its target stood |
| Horned toad (green, violet) | 36 | leaps on you |
| Giant scorpion (sand, red) | 45 | claws, and a sting that poisons |
| Iron boar (bristle, frost) | 50 | charges, tusks first |
| Reef crab (coral, storm) | 55 | on the shore; slams, so jump |
| Crystal beetle (amethyst, azure) | 65 | hard shell, charges with its horn |
| Ogre (moss, clay) | 130 | a club that shakes the ground |
| Rollidillo | 40 | curls up and rolls over you |
| Sea serpent | 50 | bites and turns away, only in water |
| Sand Beast | 60 | charges, horns down |
| Vulcan | 60 | leaps and swats |
| Wyvern (green, Blizzardvern, red) | 70 | dives, then sits on the ground a moment; leaves you alone beyond 16 blocks |
| Golem (stone, lacrima, ash, frost) | 80 | slams the ground; jump to avoid it |
| Doscadon | 110 | rams with its head |

- **Size:** a fifth are young (0.6 to 0.8 of the usual size), 15% big (1.25 to 1.55) and 3% giants (1.75 to 2.3). Health, damage and XP grow with size. Giants pay four times the XP. People differ by a tenth at most. The code is `WildSize`.
- **When:** they come because somebody is after them, not because it is dark, and never by themselves in caves. `quest/WildSpawns.java` holds the whole formula and its numbers:
  1. a live step of a quest or a Lost Magic trial about them ("Defeat 10 monsters", or an item they drop such as gunpowder or string): they come at once, by day or night, at most one group every 20 seconds in one place;
  2. this week's hunt (`/bounty`) until the player has finished it: its quarry, now and then, where it lives;
  3. otherwise a quarter as often as before January 2027, so that what they drop can still be gathered (Evan). Staff change it with `/fc wild roam <percent>`: 0 is never, 100 is as before.
- Foes that a quest raises itself, guards at ruins, camps and dungeons, lords of the wild, robbers on the road and town attacks are as before.
- **How many:** `WildMobs.tick` puts a group 30 to 80 blocks from the player, on the surface. At most 6 by day and 10 by night within 56 blocks, and after a group appears no other comes there for a minute (half of that at night). Big ones (Vulcans, Sand Beasts, Rollidillos, Doscadons, golems, Wyverns, sea serpents, scorpions, crabs, boars, beetles, ogres) keep 96 blocks apart. On a test server that made 1 to 6 within 64 blocks by day and 1 to 7 by night. `doMobSpawning` and Peaceful turn it off.
- **Which where:** `folk` in `make_wild.py` for our biomes, `WildMobs.visit` for Minecraft's.
- **Drops:** food, leather, bones and the like, with Lacrima Shards from mages, golems, Wyverns, sea serpents, bandits and goblins. `LOOT` in `make_wild_beasts.py`.

`python3 tools/art/quest_world/make_wild.py` writes the biomes, structures and `quest_world/wild.json`; `make_wild_mobs.py` makes the bandits, mages and Vulcans, and `make_wild_beasts.py` the beasts and calls `wild_loot.py` for the drops. Run the latter alone to regenerate only the 21 wild loot tables.

Common enemies drop 0–1 items from their table, stronger enemies 1–2, and ogres, golems and Doscadons 2–3. The last slot on stronger enemies and minibosses has a 35% chance on player kills. Only the first slot can award a prize. Neither Looting nor giant size multiplies these items. Separate hunt bonuses and named boss payouts still apply.


## Life in the towns

Seventeen landmarks are towns where people live: the Quest Village, Clover Valley, Oshibana, Galuna Village, Sun Village, Akane Resort and the eleven outer towns (`data/arcaneguilds/town_life/towns.json` holds who lives there, what they say and who attacks them). The city everybody joins in is none of them and stays clear.

- **People** (`Townsperson`, `TownLife`): 16 to 24 in each town by day, fewer at night and in the rain. They stroll through the streets, talk to each other, and answer a right-click with the talk of the town or with news. They exist only while a player is near and nothing hurts them.
- **Festivals** (`Festival`): 15 minutes, with a drum tower, dancers, lanterns, fireworks and four stalls that each give a player food once. Finding all eight wish lanterns pays, and so does hitting ten straw ogres with spells. Everything is made of display entities, so no block changes.
- **Attacks by a dark guild** (`TownAttack`): the server hears of it, and it begins when the first mage arrives. Four waves come from the edge of the town, the last with the captain. Raiders nobody fights walk to the square and stand there until the town gives up. Pay goes by share of the damage, half of it when the town falls. Those who save it are called "Defender of" the town. The Quest Village is never attacked.
- On a server one or the other starts every 35 to 55 minutes, in turn. Chat has a button, and `/town` does the same.
- World events don't start in the city, near it, at the Training Grounds or at the Quest Village (`QuestWorld.calm`).
- Staff: `/fc town festival <town>`, `/fc town attack <town>`, `/fc town stop`.

## The landmarks

`python3 tools/art/quest_world/make_sites.py` builds all 40 (about 30 seconds). The builds are in `sites_story.py`, `sites_towns.py`, `sites_wild.py`, `sites_training.py`, `sites_village.py` and `sites_outer.py`, and the shapes they share (islands, cliffs, trees, cottages, towers) are in `kit.py`. Add names to rebuild only those and draw them, or `--draw` to draw all, in `build/quest-sites/`. The script fails if a spot has no floor or headroom, or can't be walked to from the water. Most landmarks are 120 to 220 blocks wide. They are the outsides in the shared world; private story battle arenas are separate.

The canon ones follow what the Fairy Tail wiki says about each place, built from original designs:

| Landmark | What it follows |
| --- | --- |
| Tower of Heaven | [R-System](https://fairytail.fandom.com/wiki/R-System): overlapping tubes, gold, a twisted stair, a green sphere with red eyes under a golden cone |
| Phantom Lord | [Phantom Lord arc](https://fairytail.fandom.com/wiki/Phantom_Lord_arc): a castle on mechanical legs with a great cannon |
| Oshibana and Eisenwald stations | [Oshibana Town](https://fairytail.fandom.com/wiki/Oshibana_Town): a small town round its station |
| Worth Woodsea | [Worth Woodsea](https://fairytail.fandom.com/wiki/Worth_Woodsea): a dark forest with an old city and a cave shrine |
| Sky Labyrinth | [Grand Magic Games](https://fairytail.fandom.com/wiki/Grand_Magic_Games/X791): a maze made of Crocus's own buildings inside a turning globe |
| Grimoire Heart's airship | [Grimoire Heart Airship](https://fairytail.fandom.com/wiki/Grimoire_Heart_Airship): a dark boat hull, an upturned boat as its roof, two prows with heads, a rear tower |

## Light in dark places

Evan's wish (Dec 25 2026): nobody should have to feel their way through a dark room, so dark places get invisible lights (Minecraft's light block).

- Every landmark and town carries its own: `Site.light` in `kit.py` sets them when `make_sites.py` builds.
- `/fc quest setup` goes through the city and the landmarks that stood before once (`quest/DarkPlaces.java`). It lights spots where people can stand and the light is below 8, but only near something built. Natural caves stay dark, and outdoors the night stays night.
- Anywhere else, staff use `/fc lights <radius>`, and `/fc lights clear <radius>` takes them away again.

## How a quest leads you (Dec 26 2026)

- **Starting one**: a click on a gold quest in the Quest Book (`Quests.take`, intent `quest_take`) doesn't start it but leads to its giver ("lead" in the quest log); talking there starts it. Requests are taken off the board at once. `/drive` and "Take me there" work from anywhere in the Overworld.
- **No quest happens where it was taken** (`QuestSpots`): a step without a place of its own gets one, from its chapter's place (`HOMES`) or a landmark (`FIELDS`) picked per player and quest. Foes come up there, and what is asked for is delivered there. Only in worlds that were set up.
- **Handing in** (`GuildBoard.takesBack`, Evan, Jan 1 2027): every request board and every Job Board Clerk takes any finished request, daily, weekly or side quest, whoever asked for it. The arrow leads to whichever is closer: the person or a clerk. Mages without a guild can hand in at a guild's board but not take work there. Story and tutorial quests still end with their people; Council missions and dark jobs stay with their own boards.
- **Cursed requests** (`CursedRequests`): about one fresh request in twelve, never for a new mage. Marked on the paper. While a mage has one they get hungry faster (never below 8) and keep 75% of their Mana regen; it pays 1.5 times as much. It rests in duels, practice and story battles, and ends when the work is handed in or given up.
- **Few at first** (`Quests.few`, `Quests.sides`, `GuildBoard.papers`): five requests, one side story below rating 10, one locked quest ahead. More as the rating grows. On the board the closest fresh request always hangs too, as an extra paper if the first jobs and the dailies take every place (`GuildBoard.pick`). Rare and S-rank papers are always up.

## The Story Quarters (Dec 26 2026)

South of the village's court lies `story_quarters` (`sites_quarters.py`): one street with a garden for each of the 15 story chapters, four in a row in the order of the story. Each is built like its story (the snowy peak, the train and the flute, the fortress on legs, the black cube). In front stands a guide (`quest_npcs/guide_<chapter>.json` with `"arc"`): they say what the story is about and lead to its next quest (`Quests.guide`). Nothing fights there. The Games' herald and the two places of the Grand Magic Games moved from the village to Crocus.

![The street from the village](media/quests/quarters-street.jpg)

## The Quest Village

Nobody gets a quest in the city where everybody joins (Evan, Dec 23 2026: "too complicated"). `quest_village` stands on the south side of the West Road across from the Training Grounds. It holds the people whose stories have no place of their own; since Dec 26 2026 twelve others stand where their story happened (the Eisenwald envoy at the haunted station, the ranch keeper in Clover Canyon, the S-Class proctor on Tenrou, …). Setup moves them on a world that was set up before. `/warp quests` goes to its gate.

- **The square:** the request board with the Job Board Clerk and the Bounty Warden, the inn with the Guild Master, and the envoys' hall.
- **The lane:** a stage, a library tower, carts, a carnival tent and a wyvern's roost, each with its storyteller. By the gate are the trainer's yard, a smithy and a star dome.
- **The court:** four gates, each shaped like the place it leads to (the guild hall, Kardia Cathedral, the square, the central avenue). The story's battles open there. The Coliseum in the city keeps only the Magic Cup.

A world set up with 0.9.3 has those people in the city. Run `/fc quest setup` again: the village is built, and everyone the setup placed in the city moves there. People staff placed by hand stay. The mainland isn't touched.

Where the Training Grounds stand, signing a first magic no longer starts First Spells; chat offers a button that goes there, and the lessons begin on arrival. The village is drawn in `sites_village.py`; its rim follows the mainland's heights.

## The Training Grounds

`training_grounds` is where the tutorial's lessons have their stops, a green rise about 115 blocks across whose edge is level with the city's streets. On the hub it stands just outside the West Gate; players walk there along the West Road (`west_road`, built on the hub only) or use `/warp training`, which chat offers to new mages. Clockwise from the landing: the Spell Range, the Hammer Lane with its Mana spring, the Sparring Ring, the Great Helmet and the Library.

A Guild Trainer stands at four stops and a Guild Master in the Library. They are copies (`guild_trainer#2` in `sites.json`): quests treat them as the same person, the arrow points to the nearest one, and the ones in town stay where they are.

## Adding one

1. Write a function in one of the `sites_*.py` files with `s.place(...)` and `s.person(...)`, add its name to `ORDER` in `make_sites.py`, and run `make_sites.py <name>` to see it.
2. Add its middle to `sites` in `fiore_v15.json` and to `LAND` or `AT_SEA` in `make_mainland.py`, and to a biome in `make_wild.py`. Run both.
3. For a person or place that belongs in town, add it to both layout files instead.

`QuestWorldTest` fails while a quest uses a person or place that neither has.

## S-rank quests and how strong quest foes are

- **S-rank quests** (`SRankQuests`): one goes up each hour at a random minute and stays for 30 minutes. S-Class (level 85) and each prestige have four stories of their own. A prestige starts again at level 1, so its quests come in four strengths (levels 15, 40, 70 and 95), and a mage is shown the one near their level. A party member's S-rank quest of a lower tier can be taken too. Rewards grow with the prestige: an Epic item satchel, more Jewels and, at most prestiges, Spell Scrolls. From Prestige IV each player picks an Epic satchel or an Epic armour cache. Only the strongest Prestige V quests make that choice Legendary.
- **Gold Zodiac keys** come only out of satchels from story, rare and S-rank quests. Those are marked on the item. Every other satchel gives a Celestial mage a silver key instead. A satchel always holds an item of the opener's own magic, and stays sealed while their shelf is full.
- **Quest foes** in the world use the same numbers as story battles (`quest_fights.json`). At a quest's rating, test bots lose about half to two thirds of the boss fights from the second chapter on, and win again about ten levels later. The first chapter is softer. After a prestige, older quests come down to the mage's own strength (`QuestRating.foes`). Lords of the wild and town attack captains hit a third as hard as a quest's boss.
- Check changes with `:neoforge:runFightPlaytestServer -Pfights=eisenwald -PfightSchools=fire,titan`; `-PfightAhead=15` sends mages 15% over the rating.

## Optional guild delivery bonuses

Use `/guild bonuses` to switch random armour caches and item satchels on or off separately. Each completed guild delivery rolls once. With both enabled, 8% give a Common cache, 2% an Uncommon cache, 4% a Common satchel and 1% an Uncommon satchel. The other 85% have no such bonus. Turning one off skips it with no reroll or cash replacement. Promised job pay and named quest rewards stay unchanged.

Use `/quests` for your current objective. Use `/quests toggle` to hide or restore the top-right tracker. This saves the same personal setting as the Quest Book button and `/guide hints`. Quests keep progressing while hidden.

## First-clear rewards and full inventories

When a quest offers both an armour cache and a magic item satchel, each eligible player chooses one. Click the preferred reward in chat or use `/quests rewards` later. The choice stays available after logout and board rotation. The quest finishes immediately. XP, Jewels, scrolls, story flags, blueprints and other unlocks follow the existing rules. First-clear items do not return when a daily or weekly resets.

Use `/crate claim` after making room for overflow items. This also covers the piece inside a cache and the boxes awarded by a Tartaros gate. A partial claim keeps only the remainder. An item already collected cannot be claimed again.

## Earning high-end equipment

59 of the 304 fixed quests offer a gear box. The seven Epic milestones and the Legendary finale are story boss wins. Early training and daily practice keep their Common starter rewards. Ordinary generated jobs focus on XP and Jewels. Rare jobs, S-rank bosses and the highest Prestige V S-rank bracket are the paths to stronger gear. Eligible boss, mini-boss and ordinary monster satchel odds start at 25%, 7.5% and 0.1% before local repeat reductions.

The fourth and final fights of a Dark Cube climb offer one box each, Rare then Epic. Every stage still pays seals, XP and currency. Shares owed under the old system use their original rewards. The Fairy Hunter and Underworld King each grant one missing set piece per win. Boss sets and Legendary armour at the market are replacements for pieces earned by that character.

Use `/quests target` to select a missing Legendary armour piece once you meet its rating. Each successful Tartaros climb counts, as does one Nightmare win per boss per UTC day at or above the rating shown. The first four qualifying wins have 5%, 10%, 15% and 20% chances. The fifth guarantees the piece. Switching targets preserves progress separately. No extra inventory token is required.

Collection quests count loose inventory items and the contents of backpacks carried in your inventory or offhand. Turn-ins use loose items first, then only the remaining amount from packs. An incomplete delivery takes nothing. A Mystery Egg stowed in a pack prevents another offer or claim. Take it out to warm it.
