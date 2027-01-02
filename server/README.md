# Hosting a FairyCraft server

FairyCraft runs on Minecraft Java **1.21.1** with **Java 21**. Releases ship for **NeoForge only** since 0.8.9.1, and the live server runs NeoForge; the Fabric scripts here are kept for builds from source. Every player must use the same FairyCraft version and loader as the server. A client with a different build is turned away with a message naming the version it needs.

| Loader | Put these in the server's `mods/` folder (and in every player's) |
| --- | --- |
| NeoForge 21.1.268 | `arcaneguilds-neoforge-<version>.jar`, Architectury API 13.0.11 for NeoForge, and every shared mod in [`pack/mods.json`](../pack/mods.json) (FTB Library, FTB Teams, FTB Quests, Lithium, JEI, the YUNG's mods, Dungeons and Taverns and the rest; `clientOnly` ones stay off the server) |
| Fabric Loader 0.16.14 (source builds only) | `arcaneguilds-fabric-<version>.jar`, Architectury API 13.0.11 for Fabric, and Fabric API 0.116.19+1.21.1 |

The release's `FairyCraft-<version>-<loader>-Server.zip` already holds the right `mods/` folder plus everything in this folder. FTB Library's licence doesn't let us bundle it, so the Server ZIP lists it in `mods/required-mods.txt` and the start scripts download it from CurseForge on first start (`fetch-mods.sh` / `fetch-mods.ps1`). The player pack gets it the same way, through CurseForge.

**Every mod on the server must also be in the player pack**, or players get "The server sent registries with unknown keys" on join. Extra mods both sides need are listed once, in [`pack/mods.json`](../pack/mods.json). The Release workflow builds the pack and the server ZIP from that list and fails if the two ZIPs hold different mods. To add a mod to the server (for example one your host installs), add it to `pack/mods.json` first, never to just one side. Players import the matching `-CurseForge.zip`. Get releases from the [`releases/` folder](../releases/README.md).

## First start

1. Make an empty folder and unzip the Server ZIP into it.
2. Install the loader there:
   - **NeoForge:** download the [21.1.268 installer](https://maven.neoforged.net/releases/net/neoforged/neoforge/21.1.268/neoforge-21.1.268-installer.jar) and run `java -jar neoforge-21.1.268-installer.jar --installServer`.
   - **Fabric:** download the [Fabric installer](https://fabricmc.net/use/server/) and run `java -jar fabric-installer.jar server -mcversion 1.21.1 -loader 0.16.14 -downloadMinecraft`.
3. Start it once with `./start-neoforge.sh` or `./start-fabric.sh` (Windows: the `.bat` files). The first start copies `server.properties.example` to `server.properties` and stops at the EULA.
4. Read the [Minecraft EULA](https://www.minecraft.net/en-us/eula). If you accept it, set `eula=true` in `eula.txt` yourself, then start again.

The scripts use 4 GB to 6 GB of memory with Aikar's G1 flags (`jvm-flags.txt`), enough for testing with a few people. For a public server give it more, for example `MIN_RAM=8G MAX_RAM=8G ./start-neoforge.sh`; the [launch guide](../docs/LAUNCH.md#opening-in-stages) has a starting amount for each player count. On a hosting panel such as Apex, set the memory in the panel instead. On Linux, run the server inside `tmux new -s fairycraft` so `backup.sh` can reach its console.

## Players and operators

The example settings turn the whitelist on (`white-list`, `enforce-whitelist`) and keep `online-mode=true`. For the public opening set `white-list=false` and `enforce-whitelist=false`, or type `whitelist off`. In the server console:

- `whitelist add <name>` / `whitelist remove <name>`
- `op <name>` / `deop <name>` for trusted admins
- `/ledger recover <player>` gives back lost Holder equipment (operators).

## Ranks and staff

FairyCraft's mage ranks (D to S, shown on names and in the tab list) come from each player's level, so they need no setup. The server uses no permissions mod: staff are operators (`/op <name>`, level 2 and up), and the console and command blocks keep every command. Give `/op` only to people you trust, because it covers everything. Staff commands are listed in [docs/COMMANDS.md](../docs/COMMANDS.md).

## Settings

- `server.properties`: `allow-flight=true` must be on, or Minecraft kicks players who fly with an Exstallian or a movement form ("Flying is not enabled on this server"). `pvp=true` lets players hurt each other, with magic too. View distance 8 and simulation distance 6 keep a small host smooth.
- `config/arcaneguilds-server.toml` (written on first start): `magicPvP` (magic can hit players), an on/off flag per magic school, and `cooldownMultiplier` / `damageMultiplier` for every move. Restart the server after editing.
- Game rule `/gamerule arcaneguildsMagicPvP false` turns magic PvP off in that world without a restart. Magic hits players only when `pvp`, `magicPvP` and the game rule are all on.
- `config/arcaneguilds-votes.json` (written on first start): the vote sites behind `/vote`. Setup: [docs/crates/VOTING.md](../docs/crates/VOTING.md). Its listener mod is server only, an exception to "every server mod is in the pack".
- `config/arcaneguilds-store.json` (written on first start): the web store that the **Get gems** button in `/shop` opens. Setup: [docs/crates/STORE.md](../docs/crates/STORE.md). The store's own mod is server only too.
- Magic never breaks or places blocks, so there is no griefing setting.

## Backups

`./backup.sh` zips the world into `backups/` with a timestamp and keeps the newest 14 (`KEEP=30 ./backup.sh` to keep more). While the server runs it pauses saving (`save-off`, `save-all flush`), copies, then runs `save-on`. It reaches the console through the `fairycraft` tmux session, or through RCON when `enable-rcon=true` and `mcrcon` is installed. If neither works it backs up as if the server is stopped, so stop the server first in that case.

Nightly at 04:00 (`crontab -e`):

```
0 4 * * * /path/to/server/backup.sh >> /path/to/server/backups/backup.log 2>&1
```

**Restore:** stop the server, move the broken `world` folder aside, unzip a backup in the server folder (`unzip backups/world-<time>.zip`), and start again. Guilds, Jewel, schools and the Bellwake port all live inside `world/`.

## Edolas commands

Every player and staff command Edolas adds is listed in [docs/COMMANDS.md](../docs/COMMANDS.md#edolas).

## Warping to Edolas

Players who have unlocked the Rift Gate (the gate questline done and the gate's mage level, 20 by default) can type `/warp edolas` from anywhere. They wait 1 second without moving, then arrive at the Edolas arrival point. `/spawn` brings them back, and also works from anywhere in the Overworld. `/warp` lists both warps and says why one isn't ready.

Fights with players or hostile mobs block warps and `/spawn` for 15 seconds. There are 5 seconds between teleports, whichever command is used. The 7th try within 45 seconds brings a warning and the 10th a kick; tries during a fight are refused but not counted, and staff are not kicked. All the rules: [docs/COMMANDS.md](../docs/COMMANDS.md#edolas-for-players). Operators can close it, for example during the Rift event, with `/edolas warp close`; `/edolas warp open` reopens it. The Rift Gate in the guild hall keeps working either way. Like `/spawn`, `/warp` is open to every player (permission level 0).

## The Edolas finale

The finale (The Rift Reversal) changes the world for good, so it only runs when staff run it:

1. When the Magic Reserves fall to 5%, everyone is told it's about a day away; at 0% staff are told it's ready. To pick a date instead, `/edolas finale schedule <hours>` (everyone hears a day before; `unschedule` hands it back to the reserves).
2. Stand where the Exstallian Village should go, in the Overworld and clear of the hub, with about 56×56 blocks of open ground, and run `/edolas finale village`.
3. `/edolas finale dryrun` lists what will change and anything in the way. It changes nothing.
4. Run `./backup.sh`.
5. `/edolas finale run`, then `/edolas finale run confirm` within 60 seconds. It takes a minute or two: the Lacrima Isle and the farm isle fall and leave craters below; Extalia is ruined where it floats (chests and other containers are left alone); the Exstallians move to the village; every lacrima item, X-Ball and engine becomes a drained relic that keeps its name and does nothing. Vehicles lose their fuel and the Royal airship is grounded. `/edolas finale status` shows how far it's got.

If no village spot was set, set one afterwards and run `/edolas finale settle`.

**Undoing it:** stop the server and restore the backup from step 4 (see Restore above). That's the only full undo. Restoring just `world/dimensions/arcaneguilds/edolas/` and deleting `world/data/arcaneguilds_edolas_finale.dat` brings Edolas's sky back, but items already drained stay drained and the village stays in the Overworld.

**Next season:** to open a fresh Edolas, stop the server, back up, delete `world/dimensions/arcaneguilds/edolas/` and the `arcaneguilds_edolas_*.dat` files in `world/data/`, start the server, and run `/edolas sky build`. Drained relics stay as keepsakes.

## Updating to a new FairyCraft version

1. Tell players, then stop the server and run `./backup.sh`.
2. Replace the old `arcaneguilds-*.jar` in `mods/` with the new one, plus any library version the release notes name. Copy `mods/required-mods.txt` from the new server ZIP too: the start script downloads what it lists, but never removes an older version of the same mod, so delete that one yourself. Keep your `world/`, `config/` and `server.properties`.
3. Start the server. Every player updates to the same version before joining.
4. To roll back, stop the server, put back the old JAR and restore the backup.

Worlds from 0.8.0 and later load: guilds, Jewel, Bellwake and each player's school carry over.
