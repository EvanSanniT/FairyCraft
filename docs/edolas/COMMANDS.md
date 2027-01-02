# Edolas commands

Every command the Edolas dimension adds. The GameTest `CommandListTests` reads the live command tree and fails if a path is missing here, so this list stays complete.

- **Players:** the commands under "For players" need no permission.
- **Staff:** everything under `/edolas` needs operator level 2. In single player, that means a world with cheats on.

## For players

| Command | What it does |
|---|---|
| `/warp` | Lists the warps and says whether each is ready, or why not. |
| `/warp edolas` | Goes to Edolas after a 3-second warm-up. Moving, being hurt or fighting cancels it. Needs the Anima Gate unlocked (the gate questline and mage level 20). Blocked for 15 s after a fight with a player or hostile mob. No cooldown, but after 15 warp commands (including `/spawn`) in a minute the next one starts a 60 s wait. Staff skip the unlock. |
| `/warp bank` | Goes to the Sky Bank's arrival plaza after a 3-second warm-up, from anywhere in the Overworld. Same fight block and spam limit as the other warps. |
| `/warp training` | Goes to the Training Grounds, where the tutorial has a stop for each lesson. A 3-second warm-up, from anywhere in the Overworld. `/spawn` goes back. |
| `/warp quests` | Goes to the gate of the Quest Village, where the people with quests live. A 3-second warm-up, from anywhere in the Overworld. `/spawn` goes back. |
| `/spawn` | From anywhere in the Overworld, the Sky Bank or Edolas, back to the Overworld spawn after a 3-second warm-up. Same fight block and spam limit as the other warps. |
| `/journey` | Shows the first-visit journey: every step and what to do next. |
| `/journey skip` | Skips the current step, if it is optional. Skipping the parkour skips the black market's steps too. |
| `/journey hide` | Hides or shows the journey panel on the screen. |
| `/parkour leave` | Leaves the Capital Parkour run you are on and takes you back beside its start. No time is recorded. |
| `/parkour top` | The parkour leaderboard: this week's best times. |
| `/reputation edolas` | Your reputation with each Edolas faction. |
| `/reputation wanted` | Your Wanted level with the Royal Army. |
| `/counterpart help` | Agrees to help your Edolas double, once you have found them. |
| `/counterpart fight` | Challenges your Edolas double instead. |

## Staff: setting up Edolas

| Command | What it does |
|---|---|
| `/edolas spawnpoint` | Shows where players arrive in Edolas. |
| `/edolas spawnpoint set` | Players arrive (and come back after dying) where you stand, facing the way you do. Needs solid ground under you. |
| `/edolas spawnpoint city` | Finds solid ground 200 blocks outside the Royal City and puts the spawnpoint there, facing the city. If no city is marked, it measures from where you stand. |
| `/edolas spawnpoint city <blocks>` | The same, at another distance. |
| `/edolas arrival` | The older name of `/edolas spawnpoint`. |
| `/edolas arrival set` | The older name of `/edolas spawnpoint set`. |
| `/edolas arrival city` | The older name of `/edolas spawnpoint city`. |
| `/edolas arrival city <blocks>` | The older name of `/edolas spawnpoint city <blocks>`. |
| `/edolas gate` | Shows the Anima Gate's state. |
| `/edolas gate set` | Builds the Anima Gate ring where you stand, in the Overworld. |
| `/edolas gate clear` | Turns the gate off (its blocks stay). |
| `/edolas gate level <level>` | The mage level the gate needs (default 20). |
| `/edolas gate unlock <player>` | Completes the gate questline for a player. |
| `/edolas warp` | Says whether `/warp edolas` is open. |
| `/edolas warp open` | Opens `/warp edolas` (the default). |
| `/edolas warp close` | Closes `/warp edolas` for players. The gate still works. |
| `/edolas wanderer` | Places the Masked Wanderer (the gate questline giver) where you stand. |
| `/edolas rift <number>` | Places stray rift 1, 2 or 3 of the gate questline where you stand. |
| `/edolas rift clear` | Removes the stray rifts. |
| `/edolas sky build` | Raises the sky islands: Extalia, the lacrima crystal, the exile farm, and the Royal airship's route. |
| `/edolas sky build here` | The same, centred on where you stand. |
| `/edolas sky status` | Where the sky islands are, or how far building has got. |
| `/edolas sky quest` | Shows your stage in the exiles' questline. |
| `/edolas sky quest <stage>` | Sets your stage in the exiles' questline. |
| `/edolas sky airship launch` | Sends the Royal airship on its route. |
| `/edolas sky airship land` | Brings the airship down. |
| `/edolas sky airship status` | Where the airship is. |
| `/edolas hall` | Shows the moving guild hall's state. |
| `/edolas hall start` | Places the Edolas guild hall in the Hollow Woods and starts it moving every few hours. |
| `/edolas hall stop` | Stops it moving. |
| `/edolas hall move` | Moves it to its next site now. |
| `/edolas hall reset` | Starts the move timer again. |
| `/edolas hall remove` | Removes the hall. |
| `/edolas hall reload` | Reloads `guild_hall.json`. |
| `/edolas hall interval <minutes>` | Time between moves. |
| `/edolas hall site <n> here` | Makes where you stand hall site n. |
| `/edolas hall sigil` | Gives you a Guild Sigil. |
| `/edolas parkour build` | Builds the 8-stage Capital Parkour where you stand. |
| `/edolas parkour board` | Places the leaderboard where you stand. |
| `/edolas parkour stages <n>` | How many checkpoints a run needs. |
| `/edolas parkour reset week` | Clears this week's times. |
| `/edolas parkour reset all` | Clears every time. |
| `/edolas dealer` | Places a Black Market Dealer where you stand. He deals only with players who have finished the Capital Parkour. |
| `/edolas stations` | Lists the building service stations and their refill times. |
| `/edolas journey landmark <name>` | Marks where you stand as a journey landmark. |
| `/edolas journey landmark <name> clear` | Removes a journey landmark. |
| `/edolas journey set <player> <step>` | Puts a player at a journey step. |
| `/edolas journey reset <player>` | Starts a player's journey again. |

## Staff: factions, Wanted and items

| Command | What it does |
|---|---|
| `/edolas faction npc <faction>` | Places a faction contact where you stand. |
| `/edolas city build` | Raises the Royal City (E2.1) on the nearest wide, flat Royal Plains to the arrival point (it looks for the site first, a few seconds, and tells you where), a step a tick (about 20 s), then sets the city box and hands its spots to the captains, the raid hangar, the parkour and the sky islands. `build confirm` re-places a built city (or replaces a hand-marked box). |
| `/edolas city build confirm` / `/edolas city build here confirm` | Builds it again over the one that stands, or replaces a city box that staff marked by hand. The plain command says when this is needed. |
| `/edolas city build here` | Raises the Royal City centred on you instead: on the mainland, or on a floating island if you stand on one. |
| `/edolas city status` / `/edolas city tp` | How far a build has got (and whether Extalia clears the spire); go to the gate. |
| `/edolas city residents` | Tops up the city's posts now (guards, the Royal Quartermaster, the black market dealer); they also top up every 10 s while a player is near. |
| `/royalcity` | Anyone: where the Royal City's gate is, and how far and which way from you in Edolas. |
| `/edolas faction city <from> <to>` | Marks the Royal City area by hand (the box includes both corners). `/edolas city build` sets it for you. |
| `/edolas faction city clear` | Removes the Royal City area. |
| `/edolas faction extalia <radius>` | Marks the Extalia area round where you stand. |
| `/edolas faction extalia clear` | Removes the Extalia area. |
| `/edolas faction set <player> <faction> <value>` | Sets a player's reputation with a faction. |
| `/edolas faction show <player>` | Shows a player's reputation. |
| `/edolas faction reload` | Reloads the faction settings. |
| `/edolas wanted set <player> <stars>` | Sets a player's Wanted stars. |
| `/edolas wanted show <player>` | Shows a player's Wanted level. |
| `/edolas wanted patrol <player>` | Sends a Royal patrol after a player. |
| `/edolas wanted log` | Recent confiscations and arrests. |
| `/edolas legendary give <player> <item>` | Gives a legendary or illegal Edolas item. |
| `/edolas legendary show <player>` | Shows which legendaries a player holds. |
| `/edolas legendary reset <player>` | Clears a player's legendary record. |
| `/edolas mobs spawn` | Spawns one of each Edolas mob round you, for a look. |
| `/edolas mobs mined` | How much ore has been mined round here (mined-out land draws Lacrima Mites). |
| `/edolas mobs clearmined` | Forgets all mined-out land. |
| `/edolas counterpart wake` | Wakes your Edolas double now. |
| `/edolas counterpart where` | Where your double is. |
| `/edolas counterpart reset` | Resets your double's quest. |

## Staff: the Magic Reserves

| Command | What it does |
|---|---|
| `/edolas reserves` | The Magic Reserves now. |
| `/edolas reserves set <percent>` | Sets the reserves. |
| `/edolas reserves reload` | Reloads the drain and refill rates. |
| `/edolas reserves sign` | Places a sign that shows the reserves (updates every 10 s). |

## Staff: bosses and the raid

| Command | What it does |
|---|---|
| `/edolas boss status` | Each boss: where it waits and when it can wake again. |
| `/edolas boss summon <boss>` | Summons a boss where you stand. |
| `/edolas boss anchor <boss>` | Makes where you stand a boss's home. |
| `/edolas boss anchor <boss> clear` | Removes a boss's home. |
| `/edolas boss hunt <player>` | Sends the Fairy Hunter after a player. |
| `/edolas boss ready <boss>` | Lets a boss wake again now. |
| `/edolas raid status` | The Dorma Anim raid's state and lockouts. |
| `/edolas raid anchor` | Makes where you stand the raid arena (the palace hangar). |
| `/edolas raid anchor clear` | Removes the raid arena. |
| `/edolas raid start` | Starts the raid, if enough players are there. |
| `/edolas raid start force` | Starts it whatever the numbers. |
| `/edolas raid stop` | Ends the raid. |

## Staff: events

**The Anima Rift.** This is the launch event that takes everyone in the guild building to Edolas.

| Command | What it does |
|---|---|
| `/edolas rift region <from> <to>` | Marks the guild building (the box includes both corners). |
| `/edolas rift schedule` | Opens the rift in 10 minutes, with warnings. |
| `/edolas rift schedule <minutes>` | Opens it in that many minutes. |
| `/edolas rift rehearse` | A rehearsal in 10 minutes: everything happens, but no rewards are given. |
| `/edolas rift rehearse <minutes>` | A rehearsal in that many minutes. |
| `/edolas rift now` | Opens the rift at once. |
| `/edolas rift cancel` | Calls it off. |
| `/edolas rift status` | The region, the time left, and who is inside. |

**The finale (Reverse Anima).** It changes the world for good. Run `./backup.sh` first and read `server/README.md`.

| Command | What it does |
|---|---|
| `/edolas finale status` | Whether it has been warned, is ready, or is done, and how far a run has got. |
| `/edolas finale village` | Makes where you stand (Overworld) the Exceed Village site. |
| `/edolas finale village clear` | Removes the village site. |
| `/edolas finale schedule <hours>` | Sets a date instead of waiting for the reserves. |
| `/edolas finale unschedule` | Hands the timing back to the reserves. |
| `/edolas finale dryrun` | Lists what would change. It changes nothing. |
| `/edolas finale run` | Asks to run it. |
| `/edolas finale run confirm` | Runs it (within 60 s of `run`). |
| `/edolas finale settle` | Moves the Exceed to the village afterwards, if no site was set before. |
