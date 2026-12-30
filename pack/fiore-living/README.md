# Brightmarch Living 1.2.4

Minecraft Java Edition 1.21.1 • NeoForge 21.1.268 • Java 21

## Install

1. Back up the world and stop the server. Move any old Fiore Living or Brightmarch Living JAR to a backup outside mods. Put **fioreliving-1.21.1-1.2.4.jar** in the server's mods directory and in the mods directory of each player's matching CurseForge profile. For single player, use just the profile. The NeoForge release includes this JAR on both sides once the pack update ships.
2. Start with a test world. Open the Brightmarch Living creative tab or use `/give @s fioreliving:fairy_tail_flag_5`. The original 82 entries have shapeless recipes in [Recipes.md](Recipes.md). See [Tavern-Menu.md](Tavern-Menu.md) for the 12 merchant-only specials and sixteen fish species. Each fish has a raw item, a bucket, and a Creative spawn egg. There are 142 entries in total. Use the crafting table even if a recipe is not yet shown in the book.
3. Enable the existing Fiore resource pack for its wood, wool and stone. The mod also runs with default materials. It does not place anything automatically in Fiore Hub.

## Fishing journal

Use `/fiorefish` for your discovery list, record lengths and lure clues. Try pink petals in your offhand outdoors during the day. At the chime, tap sneak or tilt your view up 40 degrees within 1.75 seconds, then reel at the usual bite. Use `/fiorefish live` to toggle live catches with a water bucket in hotbar slot 9. See Tavern-Menu.md for all challenges and odds.

## Guild standards

The 16 flag models use our own eight crests. Place the center block facing you with one clear block on every side for 3×3 or two for 5×5. Only the center occupies a block. Mount it against a wall or on a suspended support. Outer fabric is visual and can overlap neighboring blocks. Click the center to edit or break it.

- Craft a colored banner + stick + gold nugget for 3×3. Add two strings for 5×5. A plain banner gives that crest. A patterned banner consumes the banner and transfers its loom layers.
- Right-click an installed flag with any vanilla banner to copy its base and layers without spending it. The cloth fits a square, so tall designs stretch. Use an empty hand to restore the default crest and a feather to toggle movement. Break and replace a customized flag to move its pattern.
- Black gives Ember Fox, gray gives Iron Stag, blue gives Breakwater, purple gives Dawntower, brown gives Lantern Moth, white gives Thornwheel, red gives Oakhammer and light blue gives Frost Owl.
- The item ids are unchanged from 1.2.0, so `fairy_tail_flag_5` is now the Ember Fox flag.

## Guild hall

Right-click to sit. Sneak to get up. The bench has a left and right seat. Click a quadrant on a guild or banquet table to deposit a single item. Click the same spot empty-handed to take it back. Place matching tables and counters side by side facing the same way to join them. The single display table slowly turns its item. Display slots accept ordinary item stacks one unit at a time. Sneak to place another block against furniture.

Clock faces use the same center clearance as flags. Click to cycle world time with redstone-enabled chimes, world time with always-on chimes, UTC with redstone-enabled chimes and UTC with always-on chimes. Powered mode rings on the hour while receiving power. UTC hands use the client clock and chimes use the server clock.

A renamed item sets a tavern sign. Retrieve it empty-handed. The quest board and weapon rack have two display spaces. A trophy case holds one. Cabinets, counters and wine racks have 12 spaces and unload newest first. A tripwire hook toggles an interaction lock. A server operator or a player with the scoreboard tag `guild_<owner UUID>` may access locked storage. This is a manual access hook. Use your server's claims to protect breaking and explosions. The lock does not import guild membership.

## Cellar

- Place individual Fiore drinks into mugs, bottles or tankards. Retrieve them empty-handed to drink. Rack up to 12, or load a keg with 32 matching servings. Each empty-hand click pours one.
- Put wheat, sweet berries, an apple or a honey bottle in a brewing barrel. Wait 10 real minutes and collect with a glass bottle for ale, wine, cider or reserve respectively.
- Put one drink in an aging barrel. Collect after 30 minutes, 2 hours, 8 hours or 24 hours to extend a timed effect to 110%, 125%, 150% or 175%. Real elapsed time counts across restarts. No chunk loader needed. Instant drinks get no duration benefit.
- Cheese has six servings. A cut wheel cannot be picked back up. The cellar arch, tap, fireplace, chandelier, lamps, fountain parts and candle holder are architectural decorations. The pot and oven hold an item for staging. They do not smelt. Craft menu items using Recipes.md.

## Balance and compatibility

One timed meal and one timed drink slot per player. New choices replace the corresponding slot. Health boosts cap at +4 HP. Instant tea and juice share a 60-second cooldown. Tag a player with `/tag <player> add fiore_tournament` to disable dining buffs, then remove that tag after the match. Food still feeds them. Vanilla status effects share Minecraft's normal effect handling. Test tournament rules before competitive play.

With Arcane Guilds 0.9.3, tea restores 15% of max mana, regeneration dishes add 0.10% or 0.15% of maximum per second, and the Games feast grants a 10% refill reserve within the meal duration. The reserve is not an increase to spell cost capacity. Without the magic mod, tea gives nutrition and the mana-only bonuses are dormant. No currency or automatic merchant pricing is included.

## Pack verification

The [merchant catalogue](Merchant-IDs.csv) lists item IDs and leaves Jewel prices for server staff to choose. Installing this version does not create merchant offers.

1.2.1 changes only the flags, and 1.2.2 and 1.2.3 only food, fish and journal names and the author. 1.2.4 is the new mod name. None of the four has been tried in game yet. 1.2.0 was verified with the FairyCraft 0.9.3 NeoForge server dependencies in isolated test worlds. All three Fiore Living suites passed, including 54 blocks, 142 entries, 12 specials, 16 fish bucket releases, fishing challenges, mana and guild fame. The bucket test needs an active chunk. Use a flat test world with spawn near the origin or place the test water near world spawn.

Before rollout, join a staging server with a matching client and check fish rendering, journal sync and existing furniture on a world copy.

JAR SHA-256 `1ef673b8bb733e236f69d2efbcddd89a90375d3a65ec36cfd22ab067fd58a38a`
