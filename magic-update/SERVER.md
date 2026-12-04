# FairyCraft 0.2.0 dedicated server

You need Java 21 and a Minecraft Java Edition client for each player. The server and all players use Minecraft **1.21.1**, NeoForge **21.1.268**, and FairyCraft **0.2.0**.

1. Extract the server ZIP into a new folder. Run the official NeoForge 21.1.268 installer with **Install server** selected and choose that folder. From a terminal in that folder, you can run `java -jar neoforge-21.1.268-installer.jar --installServer .`. [NeoForge installer](https://maven.neoforged.net/releases/net/neoforged/neoforge/21.1.268/neoforge-21.1.268-installer.jar)
2. Start the server with `run.bat nogui` on Windows or `bash run.sh nogui` on Linux or macOS. Read and accept the Minecraft server EULA before starting for play. [Minecraft EULA](https://www.minecraft.net/en-us/eula)
3. Import **FairyCraft-0.2.0-CurseForge.zip** on each player's computer. In Minecraft, add the server's address under **Multiplayer**. For a private server, run `whitelist on` in the server console and add each Minecraft username with `whitelist add <username>`.
4. Use `/magictraining` in game to see both spells, their mastery and effects. Guild Request Board turn-ins also award training.

For an existing Arcane Guilds 0.1.0 server, back up the world and server configuration before upgrading. Stop the server and replace its old Arcane Guilds JAR with the new one. Have everyone upgrade their client pack before joining the upgraded world.
