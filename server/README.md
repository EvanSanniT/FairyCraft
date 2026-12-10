# Hosting a FairyCraft server

FairyCraft runs on Minecraft Java **1.21.1** with **Java 21**, on either loader. Every player must use the same FairyCraft version and loader as the server. A client with a different build is turned away with a message naming the version it needs.

| Loader | Put these in the server's `mods/` folder (and in every player's) |
| --- | --- |
| NeoForge 21.1.268 | `arcaneguilds-neoforge-<version>.jar` and Architectury API 13.0.8 for NeoForge |
| Fabric Loader 0.16.14 | `arcaneguilds-fabric-<version>.jar`, Architectury API 13.0.8 for Fabric, and Fabric API 0.116.19+1.21.1 |

The release's `FairyCraft-<version>-<loader>-Server.zip` already holds the right `mods/` folder plus everything in this folder. Players import the matching `-CurseForge.zip`. Get releases from the [`releases/` folder](../releases/README.md).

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
- `/ledger recover <player>` gives back lost Holder equipment (operators only).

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

## Updating to a new FairyCraft version

1. Tell players, then stop the server and run `./backup.sh`.
2. Replace the old `arcaneguilds-*.jar` in `mods/` with the new one, plus any library version the release notes name. Keep your `world/`, `config/` and `server.properties`.
3. Start the server. Every player updates to the same version before joining.
4. To roll back, stop the server, put back the old JAR and restore the backup.

Worlds from 0.8.0 and later load: guilds, Jewel, Bellwake and each player's school carry over.


## Apex client pack for FairyCraft 0.8.7

Use this build with the Apex server running FairyCraft 0.8.7, Minecraft 1.21.1, NeoForge 21.1.268, and FTB Library 2101.1.30. The Apex server’s FTB Library registers items that joining clients need.

From the repository root, run this in PowerShell with the official NeoForge CurseForge export:

```powershell
.\server\build-apex-client-pack.ps1 -SourceZip .\FairyCraft-0.8.7-NeoForge-CurseForge.zip
```

The script creates `FairyCraft-0.8.7-Apex-CurseForge.zip` beside the source ZIP. In CurseForge, import that ZIP as a separate profile and launch it to join. CurseForge downloads the pinned [FTB Library file](https://www.curseforge.com/minecraft/mc-mods/ftb-library-forge/files/7420412) during import.

Keep a single FairyCraft release on the live server. To test an older release, use a separate server profile with its matching loader, mod files, and client profile. Stop and back up the live server before copying its save. Give the test profile its own save directory. To roll back after an update, restore the complete backup made before the update so the save, mod files, and configuration match.
