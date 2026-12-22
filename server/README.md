# Hosting a FairyCraft server

FairyCraft runs on Minecraft Java **1.21.1** with **Java 21**, on either loader. Every player must use the same FairyCraft version and loader as the server. A client with a different build is turned away with a message naming the version it needs.

| Loader | Put these in the server's `mods/` folder (and in every player's) |
| --- | --- |
| NeoForge 21.1.268 | `arcaneguilds-neoforge-<version>.jar`, Architectury API 13.0.11 for NeoForge, and FTB Library 2101.1.41 |
| Fabric Loader 0.16.14 | `arcaneguilds-fabric-<version>.jar`, Architectury API 13.0.11 for Fabric, and Fabric API 0.116.19+1.21.1 |

The release's `FairyCraft-<version>-<loader>-Server.zip` already holds the right `mods/` folder plus everything in this folder. FTB Library's licence doesn't let us bundle it, so the Server ZIP lists it in `mods/required-mods.txt` and the start scripts download it from CurseForge on first start (`fetch-mods.sh` / `fetch-mods.ps1`). The player pack gets it the same way, through CurseForge.

**Every mod on the server must also be in the player pack**, or players get "The server sent registries with unknown keys" on join. Extra mods both sides need are listed once, in [`pack/mods.json`](../pack/mods.json). The Release workflow builds the pack and the server ZIP from that list and fails if the two ZIPs hold different mods. To add a mod to the server (for example one your host installs), add it to `pack/mods.json` first, never to just one side. Players import the matching `-CurseForge.zip`. Get releases from the [`releases/` folder](../releases/README.md).

## First start

1. Make an empty folder and unzip the Server ZIP into it.
2. Install the loader there:
   - **NeoForge:** download the [21.1.268 installer](https://maven.neoforged.net/releases/net/neoforged/neoforge/21.1.268/neoforge-21.1.268-installer.jar) and run `java -jar neoforge-21.1.268-installer.jar --installServer`.
   - **Fabric:** download the [Fabric installer](https://fabricmc.net/use/server/) and run `java -jar fabric-installer.jar server -mcversion 1.21.1 -loader 0.16.14 -downloadMinecraft`.
3. Start it once with `./start-neoforge.sh` or `./start-fabric.sh` (Windows: the `.bat` files). The first start copies `server.properties.example` to `server.properties` and stops at the EULA.
4. Read the [Minecraft EULA](https://www.minecraft.net/en-us/eula). If you accept it, set `eula=true` in `eula.txt` yourself, then start again.

The scripts use 4 GB to 6 GB of memory with Aikar's G1 flags (`jvm-flags.txt`). Change memory with `MAX_RAM=8G ./start-fabric.sh`. On Linux, run the server inside `tmux new -s fairycraft` so `backup.sh` can reach its console.

## Players and operators

The example settings turn the whitelist on (`white-list`, `enforce-whitelist`) and keep `online-mode=true`. In the server console:

- `whitelist add <name>` / `whitelist remove <name>`
- `op <name>` / `deop <name>` for trusted admins
- `/ledger recover <player>` gives back lost Holder equipment (operators, or a rank with its permission node: see below).

## Ranks and permissions (LuckPerms)

FairyCraft's mage ranks (D to S, shown on names and in the tab list) come from each player's level, so they need no setup. For server ranks such as Member, Mod and Admin, add [LuckPerms](https://luckperms.net/download). On a NeoForge or Fabric server it is a **mod**: download the build for your loader and Minecraft 1.21.1 and put it in `mods/`. On Fabric it also needs Fabric API, which FairyCraft already uses. Restart, then manage ranks from the console with `lp`, or run `lp editor` for a web editor.

```
lp creategroup mod
lp group mod parent add default
lp group mod meta setprefix 100 "&9[Mod] "
lp group mod permission set arcaneguilds.command.ledger.recover true
lp user <name> parent add mod
```

FairyCraft's staff commands each have a permission node, so a rank can use them without `/op`. Operators (level 2 and up), the console and command blocks keep every command, with or without LuckPerms. A node only adds access.

| Node | Command |
| --- | --- |
| `arcaneguilds.command.ledger.recover` | `/ledger recover <player>` |
| `arcaneguilds.command.ledger.reset` | `/ledger reset <player>` |
| `arcaneguilds.command.fc.<sub>` | `/fc <sub> ...`, where `<sub>` is one of `rank`, `xp`, `prestige`, `move`, `scroll`, `arsenal`, `mastery`, `loadout`, `lost`, `teacher`, `magic`, `devmode`, `balance` or `stats` |

`arcaneguilds.command.fc.*` grants all of `/fc`. A player with any `fc` node sees `/fc`, but only the subcommands they have. After changing someone's permissions, they may need to rejoin before the new commands appear in tab-completion.

LuckPerms keeps the prefix; it doesn't change chat by itself. To show `[Mod]` in chat, add a chat-formatting mod for your loader that reads LuckPerms prefixes.

## Settings

- `server.properties`: `pvp=true` lets players hurt each other, with magic too. View distance 8 and simulation distance 6 keep a small host smooth.
- `config/arcaneguilds-server.toml` (written on first start): `magicPvP` (magic can hit players), an on/off flag per magic school, and `cooldownMultiplier` / `damageMultiplier` for every move. Restart the server after editing.
- Game rule `/gamerule arcaneguildsMagicPvP false` turns magic PvP off in that world without a restart. Magic hits players only when `pvp`, `magicPvP` and the game rule are all on.
- Magic never breaks or places blocks, so there is no griefing setting.

## Backups

`./backup.sh` zips the world into `backups/` with a timestamp and keeps the newest 14 (`KEEP=30 ./backup.sh` to keep more). While the server runs it pauses saving (`save-off`, `save-all flush`), copies, then runs `save-on`. It reaches the console through the `fairycraft` tmux session, or through RCON when `enable-rcon=true` and `mcrcon` is installed. If neither works it backs up as if the server is stopped, so stop the server first in that case.

Nightly at 04:00 (`crontab -e`):

```
0 4 * * * /path/to/server/backup.sh >> /path/to/server/backups/backup.log 2>&1
```

**Restore:** stop the server, move the broken `world` folder aside, unzip a backup in the server folder (`unzip backups/world-<time>.zip`), and start again. Guilds, Jewel, schools and the Bellwake port all live inside `world/`.

## Edolas commands

Every player and staff command Edolas adds is listed in [docs/edolas/COMMANDS.md](../docs/edolas/COMMANDS.md).

## Warping to Edolas

Players who have unlocked the Anima Gate (the gate questline done and the gate's mage level, 20 by default) can type `/warp edolas` from anywhere. They wait 3 seconds without moving, then arrive at the Edolas arrival point. `/spawn` (or `/warp earthland`) brings them back, and also works from anywhere in the Overworld. `/warp` lists both warps and says why one isn't ready.

Fights with players or hostile mobs block warps and `/spawn` for 15 seconds. There is no cooldown between warps, but after 15 warp commands in a minute the next one starts a 60-second wait. Operators can close it, for example during the Anima Rift event, with `/edolas warp close`; `/edolas warp open` reopens it. The Anima Gate in the guild hall keeps working either way. Like `/spawn`, `/warp` is open to every player (permission level 0).

## The Edolas finale

The finale (Reverse Anima) changes the world for good, so it only runs when staff run it:

1. When the Magic Reserves fall to 5%, everyone is told it's about a day away; at 0% staff are told it's ready. To pick a date instead, `/edolas finale schedule <hours>` (everyone hears a day before; `unschedule` hands it back to the reserves).
2. Stand where the Exceed Village should go, in the Overworld and clear of the hub, with about 56×56 blocks of open ground, and run `/edolas finale village`.
3. `/edolas finale dryrun` lists what will change and anything in the way. It changes nothing.
4. Run `./backup.sh`.
5. `/edolas finale run`, then `/edolas finale run confirm` within 60 seconds. It takes a minute or two: the Lacrima Isle and the farm isle fall and leave craters below; Extalia is ruined where it floats (chests and other containers are left alone); the Exceed move to the village; every lacrima item, X-Ball and engine becomes a drained relic that keeps its name and does nothing. Vehicles lose their fuel and the Royal airship is grounded. `/edolas finale status` shows how far it's got.

If no village spot was set, set one afterwards and run `/edolas finale settle`.

**Undoing it:** stop the server and restore the backup from step 4 (see Restore above). That's the only full undo. Restoring just `world/dimensions/arcaneguilds/edolas/` and deleting `world/data/arcaneguilds_edolas_finale.dat` brings Edolas's sky back, but items already drained stay drained and the village stays in the Overworld.

**Next season:** to open a fresh Edolas, stop the server, back up, delete `world/dimensions/arcaneguilds/edolas/` and the `arcaneguilds_edolas_*.dat` files in `world/data/`, start the server, and run `/edolas sky build`. Drained relics stay as keepsakes.

## Updating to a new FairyCraft version

1. Tell players, then stop the server and run `./backup.sh`.
2. Replace the old `arcaneguilds-*.jar` in `mods/` with the new one, plus any library version the release notes name. Keep your `world/`, `config/` and `server.properties`.
3. Start the server. Every player updates to the same version before joining.
4. To roll back, stop the server, put back the old JAR and restore the backup.

Worlds from 0.8.0 and later load: guilds, Jewel, Bellwake and each player's school carry over.
