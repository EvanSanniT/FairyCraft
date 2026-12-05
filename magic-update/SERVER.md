# FairyCraft 0.7.0 dedicated server

You need Java 21 and a Minecraft Java Edition client for each player. The server and all players use Minecraft **1.21.1**, NeoForge **21.1.268**, and FairyCraft **0.7.0**.

1. Extract the server ZIP into a new folder. Run the official NeoForge 21.1.268 installer with **Install server** selected and choose that folder. From a terminal in that folder, you can run `java -jar neoforge-21.1.268-installer.jar --installServer .`. [NeoForge installer](https://maven.neoforged.net/releases/net/neoforged/neoforge/21.1.268/neoforge-21.1.268-installer.jar)
2. Start the server with `run.bat nogui` on Windows or `bash run.sh nogui` on Linux or macOS. Read and accept the Minecraft server EULA before starting for play. [Minecraft EULA](https://www.minecraft.net/en-us/eula)
3. In the CurseForge desktop app, select **Minecraft → Import → Choose .zip file** and pick **FairyCraft-0.7.0-CurseForge.zip**. Click **Play** on the FairyCraft profile. In Minecraft, add the server address under **Multiplayer**. For a private server, keep `online-mode=true` in `server.properties`, run `whitelist on` in the server console, and add each Minecraft username with `whitelist add <username>`.
4. Use `/magictraining` in game to see both spells and their mastery. On Normal, Easy, or Hard difficulty, guildmates can start a Board Defense at a Guild Request Board placed on clear ground.

Before upgrading an existing server, back up the world and server configuration. Stop the server and replace its old Arcane Guilds JAR with the new one. Have everyone upgrade their client pack before joining the upgraded world. Existing magic, guild memberships, training, and Jewel carry over.

For the Bellwake playtest, create a guild with `/guild create <name>` and have its members visit `/port`. The port generates on first entry. Choose harbor kits at the lectern, take one shared contract, and have the rest of the crew join before leaving. Use Easy, Normal, or Hard difficulty for the Warden.
