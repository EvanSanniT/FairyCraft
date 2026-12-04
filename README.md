# FairyCraft

FairyCraft is a Minecraft 1.21.1 RPG modpack for NeoForge 21.1.268. Its Arcane Guilds mod lets you join a guild, choose Caster or Holder magic, and train an elemental specialty.

## Play 0.2.0

- **CurseForge** — Import the [client modpack ZIP](releases/0.2.0/FairyCraft-0.2.0-CurseForge.zip) as a profile.
- **Dedicated server** — Extract the [server ZIP](releases/0.2.0/FairyCraft-0.2.0-Server.zip) and follow the [server setup instructions](magic-update/SERVER.md). Everyone who joins uses the matching client pack.
- **Manual install** — Put the [mod JAR](releases/0.2.0/arcaneguilds-0.2.0.jar) in the `mods` folder of a matching NeoForge instance.

## Train your magic

Choose Fire, Water, Wind, Earth, Lightning, or Ice. Each element has a two-spell Caster kit and a distinct two-spell Holder kit. Use **Z** and **X** to cast, or use right-click and sneak-right-click with a matching staff in your main hand as a Holder. Some Holder spells need a brief charge.

Each spell earns training from useful casts, up to one point every five seconds per spell. Completing a guild request also awards one point to each spell. Spells improve at **12 points (Adept)** and **36 points (Master)**. Run **`/magictraining`** to see your two spells, ranks, and upgrade effects.

Water magic can soak a target so an Ice spell can slow it for longer. Two guildmates can use the combo together. Caster and Holder kits draw on the different ways Gray shapes ice, Lucy uses magical tools, and Wendy protects teammates. The request board follows the series’ use of guild jobs to bring different mages together. [Gray](https://www.fairytail100yq.com/character/gray-fullbuster.html) · [Lucy](https://www.fairytail100yq.com/character/lucy-heartfilia.html) · [Wendy](https://www.fairytail100yq.com/character/wendy-marvell.html) · [Kodansha series overview](https://licensing.kodansha.com/title/fairy-tail/)

## Development

The original project is present as the [0.1.0 release JAR](releases/0.1.0/arcaneguilds-0.1.0.jar). The editable magic update is in [magic-update](magic-update). The build uses the original release for the rest of the mod and replaces the updated Java classes and English strings. It checks legacy saves, spell ranks, and cooldowns before packaging both ZIPs.

Install Java 21, Python 3, a local NeoForge 21.1.268 server, and [ECJ 3.42.0](https://repo.maven.apache.org/maven2/org/eclipse/jdt/ecj/3.42.0/ecj-3.42.0.jar). Build from the repository root with `python magic-update/build.py <neoforge-server-folder> <ecj.jar>`. The resulting archives go into `releases/0.2.0`.
