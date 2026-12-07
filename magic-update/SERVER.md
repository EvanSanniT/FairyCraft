# FairyCraft 0.8.0 server

Use Minecraft Java 1.21.1, NeoForge 21.1.268 and Java 21. Extract this ZIP into the server folder and install that exact NeoForge server build there. Start with `run.bat nogui` or `bash run.sh nogui`. Review the Minecraft EULA before accepting it for your server. Each player imports the matching FairyCraft CurseForge ZIP. [NeoForge installer](https://maven.neoforged.net/releases/net/neoforged/neoforge/21.1.268/neoforge-21.1.268-installer.jar) · [Minecraft EULA](https://www.minecraft.net/en-us/eula)

## Upgrade from 0.7.0

1. Stop the server. Back up the complete world, playerdata, mods, configs and existing pack. Test with a separate copy before upgrading your live server.
2. Replace the previous arcaneguilds JAR with the single 0.8.0 JAR. Upgrade all clients together. Protocol 8 requires matching builds.
3. Each returning player chooses a new school in the Magnolia Guild Ledger. Verify their Jewel and guild, then check their existing port and outstanding claims. Old staves and keys stay in storage as ordinary items. The separate port kit and its input were retired.
4. Use `/ledger recover <player>` as an operator for lost Holder equipment. Previous bound foci become invalid. If inventory is full, the player can claim later with `/ledger claim`.
5. For rollback, stop the server and restore the complete pre-upgrade backup with its matching binaries.

For a private server, keep online authentication enabled and allowlist your players. Use Easy, Normal or Hard for hostile encounters. A guildmate can enter Bellwake with `/port`; its three field jobs support 1–4 players.

## Testing a local 0.8.2 build

Run `./gradlew build` with Java 21. Make a separate copy of the stopped 0.8.0 world for the upgrade test. Keep its `playerdata`, `data`, and `dimensions` folders together. Use the same loader and mod versions on the test server and its clients.

| Minecraft 1.21.1 loader | Install in the server and client mods folders |
| --- | --- |
| NeoForge 21.1.268 | `arcaneguilds-neoforge-0.8.2.jar` and Architectury API 13.0.8 for NeoForge |
| Fabric Loader 0.16.14 | `arcaneguilds-fabric-0.8.2.jar`, Architectury API 13.0.8 for Fabric, and Fabric API 0.116.19+1.21.1 |

Remove the old FairyCraft JAR from the test installation. Join with an existing player, open the Ledger with **K**, and compare their school, Jewel, guild, and Bellwake port against the backup. To roll back, restore the original world with the matching 0.8.0 installation.
