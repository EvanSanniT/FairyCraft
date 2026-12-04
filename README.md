# FairyCraft

FairyCraft is a Minecraft 1.21.1 RPG modpack for NeoForge 21.1.268. Its Arcane Guilds mod lets you join a guild, choose Caster or Holder magic, and train an elemental specialty.

## Play 0.5.0-preview.3

- **CurseForge** — Download the [client modpack ZIP](releases/0.5.0-preview.3/FairyCraft-0.5.0-preview.3-CurseForge.zip) and keep it zipped. In the CurseForge desktop app, open **Minecraft → Import → Choose .zip file**. Select the downloaded file, then click **Play** on the FairyCraft profile.
- **Dedicated server** — Extract the [server ZIP](releases/0.5.0-preview.3/FairyCraft-0.5.0-preview.3-Server.zip) and follow the [server setup instructions](magic-update/SERVER.md). Everyone who joins uses the matching client pack.
- **Manual install** — Put the [mod JAR](releases/0.5.0-preview.3/arcaneguilds-0.5.0-preview.3.jar) in the `mods` folder of a matching NeoForge instance.

## Train your magic

In the casting preview, each element has an original animated circle. Primary spells project it along your aim. Secondary spells open it at your feet. Holder windups gather a smaller circle near your staff before release.

Choose Fire, Water, Wind, Earth, Lightning, or Ice. Each element has a two-spell Caster kit and a distinct two-spell Holder kit. The awakening screen previews the exact kit, mana costs, and casting times. Use **Z** and **X** to cast, or use right-click and sneak-right-click with a matching staff in your main hand as a Holder. Some Holder spells need a brief charge.

Each spell earns training from useful casts, up to one point every five seconds per spell. Completing a guild request also awards one point to each spell. Spells improve at **12 points (Adept)** and **36 points (Master)**. Run **`/magictraining`** to see your two spells, ranks, and upgrade effects.

The translucent panel on the left shows your magic type and element, mage level, progress, mana, Magic Power, and Jewel balance. Both spells contribute to your mage level. Every eight combined training points grant +5 maximum mana and +8 Magic Power, up to level 10. Guild jobs award one Jewel per emerald in the listed payout. Existing training counts on upgrade, and your wallet starts at zero. Jewel persists through death and magic resets.

![A level 2 Water Caster with 16 Jewel after completing five guild requests](magic-update/mage-hud.png)

Water primaries release a moving ripple. Ice primaries break their circle into four shards that fly along the cast.

Two mages can chain successful hits on the same enemy. **Rimelock** starts with a Water primary. An Ice primary within three seconds adds one second to its slow. **Cinderlift** starts with a Wind primary. Either Fire spell within three seconds adds knockback away from the Fire mage. The action bar shows the opening and confirms the finisher. Each chain has its own four-second lockout on that enemy.

### Fixed spell kits and Magic Power

Choose an element and how you channel it at awakening. The two techniques and their Adept and Master upgrades are fixed. All 24 elemental techniques use original names and artwork. The Silver Key scouting pact takes inspiration from Lucy’s use of contracts to call on a companion with a particular ability. [Lucy’s official profile](https://www.fairytail100yq.com/character/lucy-heartfilia.html)

| Element | Caster techniques | Holder techniques | Inspiration and adaptation |
| --- | --- | --- | --- |
| Fire | Flame Lance, Blaze Burst | Ember Pierce, Ember Fan | Macao shapes colored flame. The aimed techniques twist violet fire around a hot core, while the close-range cast drives enemies out in a burning ring. [Purple Flare](https://fairytail.fandom.com/wiki/Purple_Flare) |
| Water | Water Jet, Tidal Mend | Undertow, Purifying Tide | Juvia shapes water into cutting streams. A ribbon pushes or pulls its target. The two healing tides combine water control with the support role Wendy demonstrates. [Water Slicer](https://fairytail.fandom.com/wiki/Water_Slicer) · [Wendy](https://www.fairytail100yq.com/character/wendy-marvell.html) |
| Wind | Gale Blast, Sky Leap | Jetstream, Tailwind | Erigor controls air currents around himself and others. A helix marks the gust, while the leap and group tailwind use air for mobility. [Erigor](https://fairytail.fandom.com/wiki/Erigor) |
| Earth | Stone Spike, Stone Skin | Fault Line, Terra Bastion | Earth mages such as Jura shape solid defenses and raise stone to attack. A ridge of stone chips marks the strike, and protective fragments gather around the mage or guildmates. [Earth Magic](https://fairytail.fandom.com/wiki/Earth_Magic) |
| Lightning | Thunder Strike, Spark Dash | Chain Bolt, Grounding Pulse | Laxus uses lightning for both attack and movement. A jagged arc traces each strike and branches between the targets of Chain Bolt. The dash and the pulse adapt movement and discharge into fixed techniques. [Lightning Magic](https://fairytail.fandom.com/wiki/Lightning_Magic) |
| Ice | Ice Lance, Ice Wall | Rime Fan, Angled Ice Wall | Gray shapes ice into weapons and cover. The lance leaves a faceted trail, the staff opens a fan, and fragments rise only where wall blocks actually form. [Gray’s official profile](https://www.fairytail100yq.com/character/gray-fullbuster.html) |

**Direct spell damage = ranked base damage × Magic Power / 100**, before target defenses. Power starts at 100 and reaches 172 at mage level 10. Spell mastery improves the individual technique; mage level benefits every damaging technique, including every target struck by a piercing or chained hit. Vanilla burn ticks follow Minecraft’s fire rules. Healing, movement, control and scouting retain their own effects. The HUD displays the Power used by the server. Existing characters get the new value from their saved training.

## Defend a guild board

1. Create or join a guild and craft a Guild Request Board. Place it outdoors on level ground with room around it.
2. Open the board and select **Start / Join** under **Board Defense**. Up to four guildmates can sign up at the same board during the first player's 10-second countdown.
3. Defeat the raiders within 90 seconds and stay within 16 blocks of the board. Each guildmate who participates for at least two seconds and is present at the end earns 12 Jewel, training for both spells, and up to two base maximum mana. Each player can earn this reward once per Minecraft day.
4. After completing a defense, Holders can sign the **Waylight** contract at the board for 12 Jewel. Hold the Silver Star Key in your main hand and right-click. Waylight marks nearby visible threats for eight seconds and gives you and nearby guildmates 30 seconds of night vision. It costs 28 mana and has a 40-second cooldown.

## Development

The mod builds from [Java source](magic-update/src) and [resources](magic-update/resources). The missing base classes were recovered from the 0.3.0 release JAR, which included the original 0.1.0 classes. The build also runs checks for legacy saves, spell ranks, and cooldowns. [Fairy Tail research and design notes](docs/magic-research.md)

Install Java 21, Python 3, a local NeoForge 21.1.268 server and client, and [ECJ 3.42.0](https://repo.maven.apache.org/maven2/org/eclipse/jdt/ecj/3.42.0/ecj-3.42.0.jar). Build from the repository root with `python magic-update/build.py <neoforge-server-folder> <neoforge-client-folder> <ecj.jar>`. The resulting archives go into `releases/0.5.0-preview.3`.
