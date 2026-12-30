# The Lantern & Ladle · Brightmarch Living 1.2.4

## Merchant specials

No crafting recipes, loot drops or preconfigured vendors. Use the full ID prefix **fioreliving:** for future offers. Example command: /give @s fioreliving:magnolia_honey_roast 1

One meal at a time, plus one drink. Replacing a meal ends the earlier benefit. The fiore_tournament tag blocks dining bonuses. Time is counted in online game ticks. These foods restore hunger even when their optional FairyCraft integrations are unavailable.

|Dish|Food points|Duration|Perk|Item ID suffix|
|---|---:|---|---|---|
|Rosehaven Honey Roast|10|10 min|25% chance of one extra crop when breaking ripe wheat, beetroot, potatoes or carrots.|magnolia_honey_roast|
|Fishmonger’s Harbor Platter|9|10 min|25% chance to double a fish catch. Excludes treasure and junk.|happys_harbor_platter|
|Blacksmith’s Beef Pie|9|5 min|Repair 1 durability on the held item every 10 seconds.|blacksmiths_beef_pie|
|Starlight Cheesecake|6|10 min|10% more magic XP in FairyCraft.|celestial_cheesecake|
|Elderleaf Forest Stew|8|10 min|50% chance of one extra apple, stick or sapling from a qualifying leaf drop.|tenrou_forest_stew|
|Guildmaster’s Banquet|14|15 min|The next guild fame gain earns 1 extra fame in FairyCraft. Once per meal.|guildmasters_banquet|
|Dragonfire Barbecue|10|5 min|Recover 10% of net mana spent when casting in FairyCraft.|dragonfire_barbecue|
|Breakwater Truffle Pasta|9|10 min|Get 1 emerald back per 10 spent on villager purchases. Maximum 5. Excludes Jewel shops.|blue_pegasus_truffle_pasta|
|Mermaid’s Pearl Chowder|8|8 min|Recover 10 air each second underwater.|mermaids_pearl_chowder|
|Moonfall Sushi|7|10 min|Gain 3 extra vanilla XP for each successful fish catch.|galuna_moonlit_sushi|
|Iron Dragon Hotpot|10|5 min|Smelt up to 32 raw iron, copper or gold drops directly from ore. Whole stacks only.|iron_dragon_hotpot|
|Frostforge Berry Parfait|6|5 min|Extinguish yourself automatically up to three times.|ice_make_berry_parfait|

Fame is observed once a second from the current guild. The bonus applies once per participating diner. Dragonfire uses the measured mana decrease when the regeneration timer advances. Both depend on FairyCraft APIs verified with 0.9.3. Merchant rebates apply to vanilla emerald costs only. The Jewel merchant catalogue is unchanged.

## Fish market

|Catch|Chance|Natural water habitats|Item ID suffix|
|---|---:|---|---|
|Rosehaven Koi|10%|plains, river|magnolia_koi|
|Harbor Bream|8%|ocean, beach|harbor_bream|
|Emberfin Trout|6%|plains, river|emberfin_trout|
|Elderleaf Carp|4%|swamp, mangrove swamp, plains|tenrou_leafcarp|
|Moonfall Perch|3%|ocean|galuna_moonperch|
|Crystal Glassfin|1%|river, ocean|lacrima_glassfin|

## Specialist fishing

|Catch|Offhand lure|Where or how|Item ID suffix|
|---|---|---|---|
|Sakura Ribbonfin|Pink Petals|Cast under open sky during daylight.|sakura_ribbonfin|
|Raijin Voltfin|Copper Ingot|Find water where rain is hitting the bobber.|raijin_voltfin|
|Frostveil Char|Snowball|Land within 4 blocks of ice, packed ice or blue ice.|frostveil_char|
|Cinderjaw Snapper|Magma Cream|Land within 4 blocks of a lit campfire.|cinderjaw_snapper|
|Pegasus Sailfin|Feather|Cast at least 8 horizontal blocks from a boat.|pegasus_sailfin|
|Starlight Lanternfish|Glow Ink Sac|Fish under open sky at night.|starlight_lanternfish|
|Ironwyrm Sturgeon|Iron Nugget|Find a water column at least 5 blocks deep.|iron_dragon_sturgeon|
|Mermaid Pearlscale|Nautilus Shell|Cast close to seagrass or kelp.|mermaid_pearlscale|
|Echo Cavefish|Amethyst Shard|Find covered water below Y 55.|echo_cavefish|
|Elderleaf Crownfish|Gold Ingot|Log 5 different specialist catches, then hit the chime.|tenrou_crownfish|

Use /fiorefish to see your records and the lure clues. Hold a vanilla rod in the main hand. Keep the same lure in the offhand until you reel in. Lures are reusable. Habitat is checked at splashdown, including a four-block radius for nearby features.

After a valid splashdown wait for a white ring, chime and NOW prompt. Start sneaking or tilt your camera up at least 40 degrees within 1.75 seconds. Look up in boats to avoid dismounting. Green particles confirm success. Reel at the ordinary bite, even if it comes before the cue.

On normal fish rolls with a valid lure and habitat, specialists have a 35% chance or 80% with the timing bonus. The third qualifying attempt for that species after two misses is guaranteed. The Elderleaf Crownfish requires five distinct specialist species logged and a successful cue. It replaces the next eligible fish on that cast and cannot be doubled. Failed targeting rolls use the classic table. Treasure and junk never advance pity. Records use simulated lengths in cm, stored per player across deaths.

Use /fiorefish live to toggle live collection. A normal, unmodified water bucket in the ninth hotbar slot becomes a live bucket on a Fiore catch. Extra platter fish stay raw. Empty the bucket into a pond. The original six species also spawn naturally, the new ten require fishing or Creative access.

The classic shares apply only to normal single-fish rod drops. Treasure and junk stay unchanged. Fishing is possible throughout the world. Natural schools need appropriate water depth near sea level and room under the water mob cap. Capture with a water bucket, or append _bucket or _spawn_egg to a fish ID for a Creative test. All sixteen raw catches are edible and give 2 food points. They cannot be crafted into the tavern specials.
