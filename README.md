# FairyCraft

FairyCraft is a Minecraft 1.21.1 RPG modpack for NeoForge 21.1.268. Its Arcane Guilds mod lets you join a guild, choose Caster or Holder magic, and train an elemental specialty.

## Play 0.5.0-preview.2

- **CurseForge** — Download the [client modpack ZIP](releases/0.5.0-preview.2/FairyCraft-0.5.0-preview.2-CurseForge.zip) and keep it zipped. In the CurseForge desktop app, open **Minecraft → Import → Choose .zip file**. Select the downloaded file, then click **Play** on the FairyCraft profile.
- **Dedicated server** — Extract the [server ZIP](releases/0.5.0-preview.2/FairyCraft-0.5.0-preview.2-Server.zip) and follow the [server setup instructions](magic-update/SERVER.md). Everyone who joins uses the matching client pack.
- **Manual install** — Put the [mod JAR](releases/0.5.0-preview.2/arcaneguilds-0.5.0-preview.2.jar) in the `mods` folder of a matching NeoForge instance.

## Train your magic

In the casting preview, each element has an original animated circle. Primary spells project it along your aim. Secondary spells open it at your feet. Holder windups gather a smaller circle near your staff before release.

Choose Fire, Water, Wind, Earth, Lightning, or Ice. Each element has a two-spell Caster kit and a distinct two-spell Holder kit. The awakening screen previews the exact kit, mana costs, and casting times. Use **Z** and **X** to cast, or use right-click and sneak-right-click with a matching staff in your main hand as a Holder. Some Holder spells need a brief charge.

Each spell earns training from useful casts, up to one point every five seconds per spell. Completing a guild request also awards one point to each spell. Spells improve at **12 points (Adept)** and **36 points (Master)**. Run **`/magictraining`** to see your two spells, ranks, and upgrade effects.

The translucent panel on the left shows your magic type and element, mage level, progress, mana, spell damage bonus, and Jewel balance. Both spells contribute to your mage level. Every eight combined training points grant +5 maximum mana and +2% direct spell damage, up to level 10. Guild jobs award one Jewel per emerald in the listed payout. Existing training counts on upgrade, and your wallet starts at zero. Jewel persists through death and magic resets.

![A level 2 Water Caster with 16 Jewel after completing five guild requests](magic-update/mage-hud.png)

Water primaries release a moving ripple. Ice primaries break their circle into four shards that fly along the cast.

Two mages can chain successful hits on the same enemy. **Rimelock** starts with a Water primary. An Ice primary within three seconds adds one second to its slow. **Cinderlift** starts with a Wind primary. Either Fire spell within three seconds adds knockback away from the Fire mage. The action bar shows the opening and confirms the finisher. Each chain has its own four-second lockout on that enemy.

Caster and Holder kits draw on the different ways Gray shapes ice, Lucy uses magical tools, and Wendy protects teammates. The request board follows the series’ use of guild jobs to bring different mages together. [Gray](https://www.fairytail100yq.com/character/gray-fullbuster.html) · [Lucy](https://www.fairytail100yq.com/character/lucy-heartfilia.html) · [Wendy](https://www.fairytail100yq.com/character/wendy-marvell.html) · [Kodansha series overview](https://licensing.kodansha.com/title/fairy-tail/)

## Defend a guild board

1. Create or join a guild and craft a Guild Request Board. Place it outdoors on level ground with room around it.
2. Open the board and select **Start / Join** under **Board Defense**. Up to four guildmates can sign up at the same board during the first player's 10-second countdown.
3. Defeat the raiders within 90 seconds and stay within 16 blocks of the board. Each guildmate who participates for at least two seconds and is present at the end earns 12 Jewel, training for both spells, and up to two base maximum mana. Each player can earn this reward once per Minecraft day.
4. After completing a defense, Holders can sign the **Waylight** contract at the board for 12 Jewel. Hold the Silver Star Key in your main hand and right-click. Waylight marks nearby visible threats for eight seconds and gives you and nearby guildmates 30 seconds of night vision. It costs 28 mana and has a 40-second cooldown.

## Development

The mod builds from [Java source](magic-update/src) and [resources](magic-update/resources). The missing base classes were recovered from the 0.3.0 release JAR, which included the original 0.1.0 classes. The build also runs checks for legacy saves, spell ranks, and cooldowns. [Fairy Tail research and design notes](docs/magic-research.md)

Install Java 21, Python 3, a local NeoForge 21.1.268 server and client, and [ECJ 3.42.0](https://repo.maven.apache.org/maven2/org/eclipse/jdt/ecj/3.42.0/ecj-3.42.0.jar). Build from the repository root with `python magic-update/build.py <neoforge-server-folder> <neoforge-client-folder> <ecj.jar>`. The resulting archives go into `releases/0.5.0-preview.2`.
