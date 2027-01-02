# Crates, keys, kits and patron ranks: design

Draft for Brad and Evan, Dec 25 2026, written against `origin/main` (19418b78). Every number is a starting point.

**Built so far:** step 1, the six crates with their keys, fragments, prizes, claim list and `/crate` (Dec 26 2026, branch `server/crates`). How it works and how to change it: [README.md](README.md). Step 2, votes, is on branch `server/votes`; how to switch it on: [VOTING.md](VOTING.md). Step 3, pets, is on branch `server/pets`. Step 4, the gem shop, is on branch `server/gems`; how to connect a web store: [STORE.md](STORE.md). Not built: kits, patron ranks, and two of the four guild hall upgrades (the furniture themes and the trophy room).

**See it:** open [preview.html](preview.html) in a browser (it needs the internet for its 3D library). It shows every crate, key and pet at block scale, with openings, idle animations, tricks and the PvP rule. The models in it are the reference for the real ones.

## The short version

- **Keys are built from fragments.** Twelve matching fragments make one key. Fragments are a rare drop and a reward for playing (Brad, Dec 25).
- **Keys are never sold directly** (Brad, Dec 25). Paid gems don't buy keys or fragments either; section 5 says why.
- **A gem shop** sells town festivals, pets, extra homes, guild hall upgrades and one gem-only charm (section 4b).
- **Evan has already made the cosmetic crate's prizes.** The 15 show pieces are finished and say "Found in the Cosmetic Trunk".
- **Kits:** free ones from the start to Prestige, a small weekly one that grows with mage rank, and decoration-only ones for patrons.
- **Paid ranks** (Emberborn, Stormborn, Starborn) give looks, commands, homes, furniture and a timed XP and Jewel boost for the buyer and their guild (section 4). The boost probably breaks Mojang's rules. No capes, keys, gear or food.
- **Build it in FairyCraft**, plus one small server-only mod that listens for votes.

## What exists today

| Thing | State | What it means here |
|---|---|---|
| Crates, keys, `/kit`, `/vote`, paid ranks | None, in the mod or in `pack/mods.json` | Nothing to clash with |
| Show pieces (`ShowPieces`, `docs/magic/show-items.md`) | 15 looks, meant only for this crate | They are the cosmetic crate's prizes |
| Other looks (`Wardrobe`) | Each is tied to a quest or feat, and the code says cosmetics are "earned (never sold)" | Crates never give these. Selling any look needs Evan's yes |
| Magic Item Satchels, armour caches | Sealed, tradable, five rarities, fitted to whoever opens them | The main crate prizes. They already pay Jewel when a player owns everything |
| Gold Zodiac keys, Lost Magic items, S-rank rewards | Tied to quests and hidden teachers | Never in a crate. An ordinary satchel already can't hold a gold Zodiac key |
| `silver_star_key`, `golden_star_key` | Celestial magic items | Crate keys must look clearly different |
| Jewel | A quest pays 20,000 to 50,000. The best Legendary armour set costs 6,150,000 | Used to size the Jewel prizes |
| Mage ranks D to S, Wizard Saints | Earned, shown on names | Paid ranks need another word and another place: "patron" |
| `Permissions` | Falls back to operator level 2 with no permissions mod | Patron ranks are stored by our mod, with no LuckPerms |

## 1. The crates

All six share one body: a chest-sized, chunky low-poly trunk with ink outlines, in the style guide's look, with a floating name. Each gets its own silhouette so it can be recognised from across the plaza. Prize rarity uses the mod's own colours (grey, green, blue, purple, gold).

**The keys** are thick iron-age keys about the size of a hand, with a square bit, a round bow holding a small emblem, and a ribbon in the crate's colour. The Celestial star keys are slim, with a zodiac bow and no ribbon, so the two can't be confused.

**Opening, about 4 seconds:** the key turns, a magic circle in the crate's colour opens under it, the lid lifts, prizes drift past in light, and one stops and grows. Sneak skips it. With reduced motion, the lid opens and the prize appears. Effects use our own particles, and sounds are original or built from vanilla ones. Nearby players see the lid and the light, and only the opener sees the reel.

| Crate | Block id | Key id | Look | Key's emblem and ribbon | Its own opening |
|---|---|---|---|---|---|
| **Vote Crate** (voting) | `crate_vote` | `crate_key_vote` | Teal and gold ballot box with a big tick, a ballot in its slot and a request board behind it. `#1F8F86`, `#F0C040` | Tick, teal | The ballot drops into the slot, the lid lifts, paper confetti bursts out to a bell and a cheer |
| **Harvest Festival Crate** (town festivals) | `crate_harvest` | `crate_key_harvest` | Orange and cream market crate with bunting and paper lanterns. `#E2712E`, `#F4E4BA` | Lantern, orange | Lanterns light one by one, confetti, a festival drum and flute |
| **Moonfall Chest** (rare) | `crate_rare` | `crate_key_rare` | Pale stone chest with a crescent lid and dripping moonlight. `#3A6FC4`, `#CFE0F8` | Crescent, blue | A moonbeam falls on the lid, which melts open to soft chimes |
| **Grand Magic Games Chest** (epic) | `crate_epic` | `crate_key_epic` | Violet and gold trophy case shaped like an arena, with pennants. `#8A3FC0`, `#E8BD45` | Laurel, purple | Pennants snap up, a crowd roars, a drum roll and a brass hit |
| **Dragon's Hoard** (legendary) | `crate_legendary` | `crate_key_legendary` | Dark scaled chest held in a claw, with a shut eye for a lock. `#D49A1A`, `#3A1F1A` | Dragon eye, gold | The eye opens, embers rise, a low growl, then a roar with the lid |
| **Cosmetic Trunk** (cosmetic) | `crate_cosmetic` | `crate_key_cosmetic` | Rose and white travelling wardrobe with stickers and a mirror. `#E86EA0`, `#FFFDF4` | Camera, pink | Doors swing open, camera flashes, the look turns on a stand |

### How keys are earned: 12 fragments make a key

Each crate except the Vote Crate and the Harvest Festival Crate has its own fragment, a broken piece of its key with the same ribbon: `key_fragment_rare`, `key_fragment_epic`, `key_fragment_legendary` and `key_fragment_cosmetic`. They stack to 64. Right-click with 12 or more to join them into a key. (A crafting grid has only 9 slots, so this isn't a recipe.) The crate's screen shows your progress, such as 7/12. A vote gives a whole vote key, because one vote opens one crate. A festival game gives a whole Harvest Festival key.

**Rare drops**

| From | Moonfall | Grand Magic Games | Dragon's Hoard | Cosmetic |
|---|---|---|---|---|
| Ordinary monster | 1.5% | - | - | 0.25% |
| Mini-boss | - | 20% | - | 5% |
| Boss | - | 50% | 10% | 10% |

Each chance is for one fragment. Drops follow the rules satchels already use: the player must have hit the monster in the last 5 seconds, crowded farm mobs don't count, and killing the same kind in one place pays less and less.

**Sure rewards**

| Reward | For |
|---|---|
| 6 Moonfall fragments | The weekly `/bounty` |
| 6 Moonfall fragments | Voting 7 days in a row |
| 1 Moonfall fragment | Each treasure map dug up |
| 6 Grand Magic Games fragments | Fighting a match in the Rosehaven Cup (once a week) |
| 3 Dragon's Hoard fragments | Beating the Underworld King (once a week) |
| 1 whole Dragon's Hoard key | Winning the Cup |
| 6 Cosmetic fragments | A party's first finished Dark Cube run each week |
| 6 Cosmetic fragments | Voting 14 days in a row |
| 1 whole Vote key | Each vote |
| 1 whole Harvest Festival key | Winning a game at a town festival, once a week. Festivals bought with gems don't count (section 4b) |

**What that adds up to:** someone who does the bounty, votes daily and has 300 counted kills in a week gets about 16 Moonfall fragments, a little over one key. With the weekly Dark Cube run they also get about 10 Cosmetic fragments a week, close to one key. The 300 kills are a guess, to be tuned from real play.

**Missing a few?** Fragments can be traded and sold in `/ah`, so a player with 9 can buy the last 3 from someone else for Jewel. The finished key is locked to whoever joined it. Crates and kits still give whole keys where the tables say so.

### Reward tables

One prize per key. Jewel is paid into the bank. Ids starting `fioreliving:` need Brightmarch Living, which only runs on NeoForge; without it that line pays 5,000 Jewel instead.

**Vote Crate and Harvest Festival Crate**

Both use this table for now. Each has its own file, so they can differ later.

| Prize | Id | Amount | Chance |
|---|---|---|---|
| Jewel | `jewel` | 3,000 | 22% |
| Jewel | `jewel` | 7,500 | 12% |
| Emeralds | `minecraft:emerald` | 6 | 12% |
| Gold ingots | `minecraft:gold_ingot` | 8 | 10% |
| Lacrima shards | `arcaneguilds:lacrima_shard` | 4 | 10% |
| Rosehaven Strawberry Cake | `fioreliving:magnolia_strawberry_cake` | 2 | 10% |
| Bottles o' Enchanting | `minecraft:experience_bottle` | 12 | 8% |
| Common armour cache | `arcaneguilds:armour_cache_common` | 1 | 6% |
| Common Magic Item Satchel | `arcaneguilds:item_satchel_common` | 1 | 4% |
| Treasure map | `arcaneguilds:treasure_map` | 1 | 3% |
| Moonfall key | `arcaneguilds:crate_key_rare` | 1 | 2.5% |
| Cosmetic key | `arcaneguilds:crate_key_cosmetic` | 1 | 0.5% |

**Moonfall Chest (rare)**

| Prize | Id | Amount | Chance |
|---|---|---|---|
| Jewel | `jewel` | 15,000 | 20% |
| Jewel | `jewel` | 30,000 | 10% |
| Diamonds | `minecraft:diamond` | 3 | 14% |
| Uncommon armour cache | `arcaneguilds:armour_cache_uncommon` | 1 | 12% |
| Lacrima shards | `arcaneguilds:lacrima_shard` | 10 | 10% |
| Treasure maps | `arcaneguilds:treasure_map` | 2 | 10% |
| Uncommon Magic Item Satchel | `arcaneguilds:item_satchel_uncommon` | 1 | 9% |
| Rare armour cache | `arcaneguilds:armour_cache_rare` | 1 | 5% |
| Moonfall Sushi | `fioreliving:galuna_moonlit_sushi` | 2 | 4% |
| Rare Magic Item Satchel | `arcaneguilds:item_satchel_rare` | 1 | 3% |
| Grand Magic Games key | `arcaneguilds:crate_key_epic` | 1 | 2% |
| Cosmetic key | `arcaneguilds:crate_key_cosmetic` | 1 | 1% |

**Grand Magic Games Chest (epic)**

| Prize | Id | Amount | Chance |
|---|---|---|---|
| Jewel | `jewel` | 50,000 | 20% |
| Jewel | `jewel` | 90,000 | 8% |
| Rare armour cache | `arcaneguilds:armour_cache_rare` | 1 | 16% |
| Diamonds | `minecraft:diamond` | 8 | 12% |
| Rare Magic Item Satchel | `arcaneguilds:item_satchel_rare` | 1 | 12% |
| Netherite scrap | `minecraft:netherite_scrap` | 2 | 8% |
| Treasure maps | `arcaneguilds:treasure_map` | 4 | 8% |
| Epic armour cache | `arcaneguilds:armour_cache_epic` | 1 | 5% |
| Golden apples | `minecraft:golden_apple` | 6 | 4% |
| Epic Magic Item Satchel | `arcaneguilds:item_satchel_epic` | 1 | 3% |
| Cosmetic key | `arcaneguilds:crate_key_cosmetic` | 1 | 2.5% |
| Dragon's Hoard key | `arcaneguilds:crate_key_legendary` | 1 | 1.5% |

**Dragon's Hoard (legendary)**

| Prize | Id | Amount | Chance |
|---|---|---|---|
| Jewel | `jewel` | 150,000 | 24% |
| Jewel | `jewel` | 300,000 | 8% |
| Epic armour cache | `arcaneguilds:armour_cache_epic` | 1 | 18% |
| Epic Magic Item Satchel | `arcaneguilds:item_satchel_epic` | 1 | 13% |
| Netherite ingots | `minecraft:netherite_ingot` | 2 | 10% |
| Diamond blocks | `minecraft:diamond_block` | 3 | 10% |
| Cosmetic keys | `arcaneguilds:crate_key_cosmetic` | 2 | 7% |
| Legendary armour cache | `arcaneguilds:armour_cache_legendary` | 1 | 5% |
| Legendary Magic Item Satchel | `arcaneguilds:item_satchel_legendary` | 1 | 3% |
| Enchanted golden apple | `minecraft:enchanted_golden_apple` | 1 | 2% |

**Cosmetic Trunk**

These chances are for someone who owns none of the pieces. Evan gave them no rarity, so the split is my suggestion.

| Prize | Id | Amount | Chance |
|---|---|---|---|
| Humming Headphones | `acc_sound_pod` | 1 | 9% |
| Gale-Force Reading Glasses | `acc_gale_glasses` | 1 | 9% |
| Angler's Bundle | `acc_happy_bundle` | 1 | 9% |
| Rain Charm | `acc_rain_doll` | 1 | 9% |
| Sunflare Shades | `acc_loke_shades` | 1 | 9% |
| Frostbite Pendant | `acc_gray_necklace` | 1 | 9% |
| Stargazer's Key Ring | `acc_lucy_keys` | 1 | 6% |
| Petal Wing Clips | `acc_mavis_wings` | 1 | 6% |
| Harvest Pumpkin Head | `acc_mato_head` | 1 | 6% |
| Pond Frog Suit | `outfit_frosch_suit` | 1 | 6% |
| Mistwalker's Cloak | `cape_mystogan_cloak` | 1 | 6% |
| Wanderer's Torn Cloak | `cape_natsu_cloak` | 1 | 4% |
| Storm Coat | `cape_laxus_coat` | 1 | 4% |
| Faultline Cloak | `cape_gildarts_cloak` | 1 | 4% |
| Ashen Petal Robes | `outfit_zeref_robe` | 1 | 4% |

**Duplicates never happen.** A piece the player owns drops out and the others share its chance. Fifteen keys complete the set, roughly four months for a steady player. After that each key pays 25,000 Jewel.

## 2. How it works

**Placing and protecting**
- Only operators (level 2) can place a crate, and only an operator in creative can break one. It has no recipe. If a player somehow gets the block, it won't place.
- Explosions, pistons, water and fire can't move or break it. Magic never breaks blocks anyway.
- Suggested spot: a small plaza near spawn, inside the existing safe zone.

**Using a crate**
- **Right-click without its key:** a preview of every prize with its exact chance, how to earn the key, and how many you hold.
- **Right-click with its key:** the same screen with an Open button. A click on the block never spends a key by accident.
- **One key, one prize.** The server picks the prize, takes the key and saves the result before the animation starts. Lag, a crash or logging out can't lose or repeat it.
- Several players can use one crate at once. A second opening waits until your first ends.

**Full inventory:** the prize waits in a claim list saved with the world. Chat says so, and `/crate claim` collects it. Nothing drops on the ground. Keys that don't fit wait there too.

**Keys belong to whoever earned them, and fragments don't.** The key remembers its owner. It can't be used by someone else, and `/ah` refuses it (it already turns away items marked with an owner). This stops people from voting on spare accounts to sell keys. Fragments and prizes can be traded. Fragments from vote streaks are locked too, for the same reason.

**Changing odds:** each crate is one JSON file under `data/arcaneguilds/crates/`, which a datapack can replace. If the chances don't add up to 100 or an item is missing, the crate stays shut and the log says why.

**Commands**

| Command | Who | What it does |
|---|---|---|
| `/crate` | Players | Your keys, and how to earn more |
| `/crate odds <crate>` | Players | Every prize and chance |
| `/crate claim` | Players | Collects waiting prizes and keys |
| `/vote` | Players | Links to the vote sites, your streak, what you can still vote on today |
| `/crate give <player> <crate>` | Staff | Gives the crate block |
| `/crate key <player> <crate> <count>` | Staff | Gives keys. Works for offline players |
| `/crate fragment <player> <crate> <count>` | Staff | Gives fragments. Works for offline players |
| `/crate log <player>` | Staff | Their last 20 openings |
| `/crate reload` | Staff | Reads the files again and lists mistakes |
| `/crate vote <player> <site>` | Console only | What the vote listener runs |

Each one goes into `docs/COMMANDS.md`, because a GameTest fails if a command is missing there.

**How a vote becomes a key**
1. The player clicks a link in `/vote` and votes on the site with their Minecraft name.
2. The site sends a signed message to the server's vote port.
3. The listener checks the signature and runs `/crate vote <player> <site>`.
   Modded Votifier turned out not to say which site a vote came from, so `<site>` can be left out. Votes without one count up to the number of listed sites a day.
4. FairyCraft counts one vote per site per day, adds to the streak, and gives the key and any streak fragments. If they are offline, the key waits in their claim list.
5. Chat thanks them, at most once a minute, so votes don't flood it.

You will need to register on each site, paste in the server's vote token, and have the host open the port (usually 8192). I haven't checked whether your Apex plan allows a second port. Mojang's page says nothing about vote rewards. Check each site's own rules on rewarding votes too.

## 3. Kits

`/kit` opens a menu showing each kit, its contents and when it is ready. Cooldowns run in real time. If the inventory is full the kit waits in the claim list.

**Free**

| Kit | Who | How often | Contents |
|---|---|---|---|
| **Traveller** | Everyone | Once | 16 `minecraft:bread`, 16 `minecraft:torch`, `minecraft:white_bed`, `minecraft:oak_boat`, `arcaneguilds:guidebook` |
| **Tavern** | Everyone | Every 20 hours | 8 `minecraft:cooked_beef`, 1 `fioreliving:wizards_tea`, 8 `minecraft:torch` |
| **Guild Hall** | Members of a guild | Every 7 days | 4 `fioreliving:tavern_chair`, 1 `fioreliving:guild_table`, 1 `fioreliving:chandelier`, 32 `minecraft:spruce_planks` |

The free Guild Uniform already covers starting armour, and Jewel Economy already has daily chests, so these kits add neither.

**Level kits, free, once each.** D rank lasts until level 50, so these give new players something sooner.

| Kit | Level | Contents |
|---|---|---|
| **Apprentice** | 10 | `arcaneguilds:armour_cache_common`, 8 `minecraft:cooked_beef` |
| **Gate** | 20 (Edolas opens) | `arcaneguilds:treasure_map`, 3 `arcaneguilds:key_fragment_rare` |
| **Job Board** | 30 | `arcaneguilds:item_satchel_common`, 3 `arcaneguilds:key_fragment_rare` |
| **Cube** | 40 (the Dark Cube opens) | `arcaneguilds:armour_cache_uncommon`, 4 `minecraft:golden_apple` |

**Mage rank kits, free, once each.** They reward reaching a rank and can't be bought.

| Kit | Level | Contents |
|---|---|---|
| **C-Rank** | 50 | `arcaneguilds:armour_cache_uncommon`, `arcaneguilds:crate_key_rare` |
| **B-Rank** | 60 | `arcaneguilds:item_satchel_uncommon`, 2 `arcaneguilds:treasure_map` |
| **A-Rank** | 70 | `arcaneguilds:armour_cache_rare`, `arcaneguilds:crate_key_rare` |
| **S-Class** | 85 | `arcaneguilds:item_satchel_rare`, `arcaneguilds:crate_key_epic` |
| **Prestige** | First Prestige | `arcaneguilds:crate_key_legendary`, `arcaneguilds:crate_key_cosmetic` |

**Perks that grow with mage rank, free.** They stay after a Prestige. The Jewel is small on purpose: one quest pays 20,000 to 50,000.

| Rank | Homes | Auction listings | New command | Weekly kit |
|---|---|---|---|---|
| D | 2 | 10 (as now) | None | 5,000 Jewel |
| C | 3 | 12 | `/craft` | 10,000 Jewel, 1 Moonfall fragment |
| B | 3 | 14 | `/trash` | 15,000 Jewel, 1 fragment |
| A | 4 | 17 | `/ec` | 20,000 Jewel, 2 fragments |
| S | 5 | 20 | `/hat` | 30,000 Jewel, 3 fragments |

`/fly`, `/feed` and `/back` are left out: they would spoil fights and parkour. `/ec` is blocked in fights, duels and parkour.

**Patron kits: decoration only.** Anyone can craft every item in them.

| Kit | Rank | How often | Contents |
|---|---|---|---|
| **Ember** | Emberborn | Every 7 days | 2 `fioreliving:stool`, 1 `fioreliving:keg`, 2 `fioreliving:candle_holder` |
| **Storm** | Stormborn | Every 7 days | 1 `fioreliving:fireplace_mantel`, 1 `fioreliving:bookshelf`, 1 `fioreliving:clock_3` |
| **Star** | Starborn | Every 7 days | 1 `fioreliving:guildmaster_chair`, 1 `fioreliving:banquet_table`, 2 `fioreliving:crystal_lamp`, 1 `fioreliving:trophy_case` |

A higher rank also gets the kits below it. Patron items can't be sold in `/ah`. Food is left out on purpose: most Brightmarch Living dishes give Strength, extra hearts, Mana or XP. So are fireworks, which boost an elytra.

## 4. Patron ranks

They are called **patrons**, not ranks, in the game. "Rank", "S-Class", "Wizard Saint" and "Guild Master" stay things you earn. The badge sits after the name, so it never looks like a mage rank.

The names are our own, with no Fairy Tail words, because they are sold for money.

| | **Emberborn** | **Stormborn** | **Starborn** |
|---|---|---|---|
| Price idea (one time) | $5 | $12 | $25 |
| Badge and name | Flame, ember red | Lightning, electric blue | Star, gold to violet |
| Commands | `/craft`, `/trash`, `/hat` | `/ec`, `/stonecutter`, `/condense` | `/nick`, `/ptime`, `/pweather` |
| Extra homes | +1 | +2 | +3 |
| Extra auction listings | +3 | +6 | +10 |
| Looks | Spell circle at spawn and after a warp | Chat colours, two guild mark inks | Join message, one accessory |
| Furniture kit | Ember | Storm | Star |
| Guild boost | See below | See below | See below |

Each rank includes the looks, commands and kits below it; homes, listings and boosts are totals, not added up. An upgrade costs the difference. One-time prices are kinder to young players than a subscription. The inks and accessory would be original designs: no capes and no show pieces. `/nick` always shows staff the real name and never allows another player's name.

### Guild boosts

A patron types `/boost` to start one. It covers **the buyer and their guild** (Brad, Dec 25).

| | Emberborn | Stormborn | Starborn |
|---|---|---|---|
| XP | +5% | +10% | +10% |
| Jewel | None | +5% | +10% |
| Lasts | 30 minutes | 45 minutes | 60 minutes |
| Boosts a month | 1 | 2 | 3 |
| Total a month | 30 minutes | 1 hour 30 minutes | 3 hours |

- The clock runs in real time and doesn't pause when someone logs out. Members who log in partway get the time that is left.
- One boost at a time per guild, and they never add up. A second one waits until the first ends.
- **At most 2 hours of boosts per guild per day.** A guild holds 15 members, so 15 Starborn could otherwise run 45 hours a month.
- A member must have been in the guild for 24 hours, so nobody hops between guilds for boosts. A patron with no guild boosts only themselves.
- Unused boosts carry over for one month, then expire.
- **XP** means level XP from spells, kills and quests. **Jewel** means Jewel paid by quests, monsters and bosses. Never auction sales, the bank, crates, kits, parkour, Season Marks, spell mastery or anything from a duel or the Cup.
- A bar at the top of the screen shows the boost and the time left. The guild gets a message when it starts and 5 minutes before it ends.

**Known risk.** Buyers and their guildmates level and earn faster than everyone else, and that reaches `/fc top` and `/firsts`. This is probably a paid advantage under Mojang's rules. A boost shared by everyone online would be the safer version, with the same times.

**Left out on purpose:** Jewel itself, any key or fragment, satchels, caches, armour, scrolls, Mana, shorter spell cooldowns, cheaper guild land, faster warps, `/fly`, `/feed`, `/back`, and a reserved place on a full server.

Staff set a patron with `/patron set <player> <rank>`, which also works from the console so a web store can run it.

## 4b. The gem shop

Gems are bought with real money. `/shop` or `/gems` opens the shop, where every item has a fixed price and shows exactly what you get. Nothing is random. Prices are ideas, at 100 gems = $1.

Gems are a balance on the account, not an item. They can't be traded, sold in `/ah`, turned into Jewel or cashed out.

| Item | Gems | What it does | Limits |
|---|---|---|---|
| **Town festival** | 500 | Starts a 15-minute festival for the whole server, in a town the buyer picks, with their name in the announcement | One at a time, and one bought festival every 2 hours. Free food, dancing and games as usual, but **the games pay no Jewel, XP, Season Marks or keys.** Otherwise gems would buy all of those |
| **Pet** | 500 to 800 | A small companion that follows you. Eight original designs, below | Looks only: no fighting, carrying, picking up or blocking hits. Hidden in duels and PvP zones |
| **Extra home** | 300 each | One more `/home` | Up to 3 bought, on top of the 2 to 5 earned by mage rank and up to 3 from a patron rank. A 3-second warm-up, and blocked for 15 seconds after a fight, like `/warp`. Not in the Dark Cube, story battles or land you can't build on |
| **Guild hall upgrade** | 500 to 1,000 | A hall theme (furniture set), hall music, a trophy room or a welcome message | Belongs to the guild. No stats, land, fame or extra members |
| **Wayfarer's Lacrima** | 1,000 | The gem-only magic item, below | One per player, locked to its owner |

**As built, different from the table:** the town of a bought festival is drawn at random, not picked. A welcome message costs 500 and hall music 750. Themes and the trophy room are not built.

**Commands:** `/gems`, `/gems history`, `/home`, `/sethome` and `/delhome` for players. `/gems give`, `/gems take` and `/gems log` for staff and the web store's console.

### The pets

Eight original designs. They have plain names on purpose: they are sold for money, so they don't use Fairy Tail characters or places. None has wings and a cat's body, so nobody mistakes one for an Exceed.

| Pet | Gems | Look | Everyday effect | Trick |
|---|---|---|---|---|
| **Harbour Cat** | 500 | Four-legged calico cat, blue neckerchief, brass bell | Bell jingles as it trots | Bats at a ball of yarn |
| **Sproutling** | 500 | Round seed on two stubby legs, two leaves on its head | Leaves droop at night and perk up in rain | A flower pops open on its head |
| **Moon Rabbit** | 600 | Pale blue rabbit, long ears, crescent on its brow | Leaves glowing pawprints at night | Leaps in a slow, floating arc |
| **Crystal Snail** | 600 | Lilac snail with a cluster of crystals for a shell | Shell glows brighter in the dark, and lights nothing | Crystals chime a short tune |
| **Storm Fox** | 700 | Navy fox, zigzag gold tail tip, gold ears | Tiny sparks jump along its tail as you run | Dashes a circle round you |
| **Paper Owl** | 700 | Folded parchment owl, ink-line feathers, reading glasses | Flutters by your shoulder and drops a loose page | Folds into a paper plane, loops and comes back |
| **Ember Drake** | 800 | Chubby red baby dragon, stubby wings, cream belly | Embers drift off its wings as it waddles | Sneezes a small flame |
| **Lantern Jelly** | 800 | Floating paper-lantern jellyfish, ribbon tentacles | Bobs beside you and glows from dusk | Releases a few small floating lanterns |

**Standing still.** Three seconds after you stop, the pet starts its own idle: about 5 seconds of animation, a short rest, then again. Moving ends it at once. All of them blink and breathe.

| Pet | Idle animation | Particles |
|---|---|---|
| Harbour Cat | Folds its legs, tucks its head and tail in and naps | Drifting Zs, now and then a bell note |
| Sproutling | Sits, shuts its eyes, spreads its leaves to the sun and sways | Leaves and pollen rising |
| Moon Rabbit | Stands on its hind legs looking for the moon, ears twitching in turn | Tiny crescents and stars circling |
| Crystal Snail | Pulls in its head and eyestalks and naps while light runs through the crystals | Glints off the shell |
| Storm Fox | Drops into a play bow and wags hard | Small lightning bolts off the tail |
| Paper Owl | Lands, folds its wings, and reads a page held in front of it | Loose pages fluttering down |
| Ember Drake | Sits breathing slowly, lifts its head and puffs | Smoke rings, a few embers |
| Lantern Jelly | Turns one slow twirl with its ribbons fanned out | Little lantern lights rising |

Particles are our own 16×16 pixel sprites with an ink outline, about 1 to 7 a second per pet, inside the particle budget. With reduced motion the pet holds its idle pose and makes no particles.

**Hidden in PvP**
- A pet vanishes in a small puff of light when its owner's duel begins (at the countdown) or its owner enters a PvP zone. It is hidden from everyone, not only the owner.
- It comes back 3 seconds after the duel ends or the owner leaves the zone, so walking along a border doesn't make it flicker.
- The server decides, using checks that already exist: `Duels.inDuel(player)`, and `Land.zoneType(player)` for zones made with `/zone create <name> pvp`. Cup and Wizard Saint fights run as duels, so they are covered.
- A pet never walks into a PvP zone while its owner stands outside. It waits at the border.
- Not covered: `/zone pvp everywhere` (the default) lets players fight in the open wilderness, which is not a zone. Pets stay out there.

**How they behave**
- One pet out at a time, picked on the My Look page. You can hide your own, and hide everyone else's on your screen.
- They follow on foot or float, sit when you stop, and catch up at once if left behind.
- They can't be hit, block a path or a spell, draw monsters or set off pressure plates. They step aside while you fight.
- Sneak twice quickly while looking at one for its trick, with a five-second wait. This matches the show pieces.
- They are drawn on each player's own game, in the mod's chunky ink-outlined style, inside the particle budget.
- Each has a name tag its owner can write. The chat rules apply, and staff can clear it.

### The Wayfarer's Lacrima

**Not sold since Jan 2 2027** (launch audit; `/gems lacrima on` brings it back): a gem-only buff that works in monster fights is a paid advantage, which Mojang's guidelines forbid.

**Look:** a palm-sized teardrop crystal in a brass travelling case, with a small light turning inside. It hovers beside your shoulder while active. **Id:** `wayfarers_lacrima`.

**Use:** carry it anywhere in your inventory; right-click turns it on or off. It stays with you on death.

**It only works in PvE.** It switches off in a duel, in a PvP zone, during the Cup and Wizard Saint fights, and for 15 seconds after you hit or are hit by a player. The light goes out so everyone can see it is off.

**Explorer buffs** (chosen by Brad, Dec 25):
- See in the dark.
- Hunger drains 25% slower.
- Falls hurt 30% less.
- Hold your breath twice as long.
- **Mana comes back 25% faster, also while fighting monsters:** about 7.5 a second instead of 6, before stats.
- **Health comes back 50% faster, only between fights**, on top of the normal healing from a full food bar.

**"Between fights"** means 10 seconds since you last hit a monster or were hit by one. Any hit stops the health buff at once. In a fight with a player the whole item is off, Mana included. The Mana buff doesn't add to holding C to charge, which every player can do for free and is already 4 times faster than normal. It also does nothing where Mana doesn't come back by itself, such as Edolas.

**Known risk: Mana during fights.** Brad chose this on Dec 25, against my advice. More Mana means more spells against monsters, so more loot, Jewel and leaderboard progress. It is as large as the Mana recovery bonus from Second Origin, which players earn. Sold only for gems, it probably counts as a paid advantage under Mojang's rules. Brad also decided that it stays gems only, with no version to earn by playing. The risk could still be lowered by switching the Mana buff off in the Dark Cube, raids, trials and boss rematches.

The item gives no extra damage or defence.

## 5. What Mojang's rules mean for this

Read on Dec 25 2026: [Minecraft Usage Guidelines](https://www.minecraft.net/en-us/usage-guidelines) and [EULA](https://www.minecraft.net/en-us/eula). They can change at any time, Mojang doesn't pre-approve projects, and this is my reading, not legal advice.

| Idea | Verdict | Why |
|---|---|---|
| Selling crates or keys | **Don't** | The page never names loot boxes. It does list gambling as unsuitable, and says anything it doesn't cover is probably not wanted. Paying for a random prize is the riskiest thing on this list |
| Selling cosmetic keys | **Don't** | As above, and four of the 15 prizes are capes |
| Selling gems that can buy a key | **Don't** | The same as selling the key, with one step in between. Details below |
| Selling gems that buy a look you choose | **Allowed** | In-game currency may be sold, and so may cosmetics except capes |
| Festivals, pets, hall upgrades for gems | **Allowed** | Looks, or something the whole server shares |
| Extra homes for gems | **Probably fine** | It affects play but gives no edge in a fight. Everyone gets two free |
| A gem-only item with travel buffs | **Probably fine** | The same reasoning. This is my judgement, not something the page spells out |
| Faster health recovery between fights | **Borderline** | It shortens waiting and doesn't help in a fight |
| Faster Mana recovery during monster fights, gem-only | **Probably not allowed** | More spells means more loot. Chosen anyway; see the known risk in section 4b |
| A gem-only item with combat buffs, even PvE only | **Don't** | Faster kills bring gear, Jewel and leaderboard places |
| A paid XP and Jewel boost for the buyer and their guild | **Probably not allowed** | Faster levels and Jewel for people who paid, and their friends. Chosen anyway; see the known risk in section 4 |
| The same boost for everyone online | **Probably fine** | Nobody gains on anyone else. This is my judgement; check the page again before selling it |
| Selling capes | **Not allowed** | Cosmetics may be sold "except for capes" or anything acting like one |
| Selling Jewel | **Don't** | Selling in-game currency is allowed, but Jewel buys the best armour, and advantages may not be sold |
| Selling gear, satchels, scrolls, XP | **Not allowed** | A competitive advantage |
| Giving a donor a private perk | **Not allowed** | Donations can't buy something only the donor gets. Patron ranks must be sold as purchases, not called donations |
| Selling a badge, name colour, inks, furniture | **Allowed** | Cosmetic, no advantage |
| Donation goals that reward the whole server | **Allowed** | Named as fine, for example a town festival for everyone when a goal is met |

### Why gems don't buy keys

Someone would be paying money, by way of gems, for a random prize. The gear crates would also become a paid advantage, and the cosmetic crate holds four capes, which can't be sold. Taking the gear and capes out would still leave a paid random prize. Buying fragments with gems has the same problem. Laws on this differ by country, and many players will be children.

A player short of fragments buys them from other players in `/ah` for Jewel, which is earned by playing.

### If you sell anything

You must also show all content and prices before people join, give buyers a payment history, name who runs the server with a contact that isn't only chat or a forum, state that it isn't an official Minecraft service, and keep everything suitable for all ages.

**Fairy Tail itself is a separate problem.** Mojang can't give permission for it. Names such as Magnolia and Sorcerer Weekly belong to its rights holders, and charging money for them carries more risk than a free fan server does. The safest way to raise money is whole-server donation goals. The next safest is patron ranks with names of our own, as in section 4. Get proper advice before selling anything with Fairy Tail names.

## 6. Build it or use a mod?

**Recommended: build crates, keys, kits, the gem shop and patrons in FairyCraft, and use Modded Votifier only to receive votes.**

| Option | For | Against |
|---|---|---|
| **In FairyCraft + [Modded Votifier](https://www.curseforge.com/minecraft/mc-mods/modded-votifier)** | Works with Jewel, My Look, satchels and `/ah`. Our art. Both loaders. The vote mod is MIT, server only, on both loaders, checks signed votes and holds them for offline players | We write and maintain it. The vote mod is small (about 1,500 downloads, last updated in March) |
| **[Townhall](https://www.curseforge.com/minecraft/mc-mods/townhall)** (votes, crates, kits in one) | Closest match, and quick to try. Shows odds, streaks, vote parties | Ten days old with 115 downloads. NeoForge only. All Rights Reserved, so no restyling its files. Pays Lightman's Currency, not Jewel. Overlaps our `/warp`, `/spawn` and moderation. Every player must install it. Show pieces would need command prizes with no duplicate check |
| **All in FairyCraft, vote listener too** | No other mod | We would maintain code that listens on the open internet |

If Modded Votifier disappoints, [Votifier for Neoforge](https://www.curseforge.com/minecraft/mc-mods/votifier-for-neo) does the same job through the same command, though its page doesn't mention signed v2 votes. None of these mods has been tested with our pack.

**Order:** (1) crates, keys, fragments and claim list, with the Cosmetic Trunk first since its prizes are finished; (2) votes; (3) kits; (4) the gem shop, festivals first since they exist; (5) patrons. Steps 4 and 5 only happen if you and Evan decide to sell anything. Each is its own branch and pull request. New saves add data without changing old data, so 0.9.3 worlds keep loading.

## 7. Decisions

| # | Choice | Status |
|---|---|---|
| 1 | Keys are never sold directly, and 12 fragments make one | **Decided** (Brad, Dec 25) |
| 1a | Gem shop: festivals, pets, extra homes, guild hall upgrades, and no keys | **Decided** (Brad, Dec 25) |
| 1b | Wayfarer's Lacrima: Explorer buffs, 25% faster Mana in PvE, 50% faster health between fights | **Decided** (Brad, Dec 25) |
| 1c | The Lacrima is sold for gems only, with no version to earn | **Decided** (Brad, Dec 25) |
| 1d | Fragments can be traded, except those from vote streaks | **Decided** (Brad, Dec 25) |
| 1e | All eight pets, as described in section 4b | **Decided** (Brad, Dec 25) |
| 1f | Pets have a standing-still animation with particles, and are hidden in duels and PvP zones | **Decided** (Brad, Dec 25) |
| 1g | A separate Vote Crate; the other crate designs stay; the Sorcerer Weekly Trunk is now the Cosmetic Trunk | **Decided** (Brad, Dec 25) |
| 1h | The Harvest Festival Crate, no longer the vote crate, opens with a key won at town festivals and shares the Vote Crate's prizes | **Decided** (Brad, Dec 25) |
| 2 | Build in FairyCraft, with Modded Votifier only receiving votes | **Decided** (Brad, Dec 25) |
| 3 | Keys are locked to whoever made or earned them | **Decided** (Brad, Dec 25) |
| 4 | Crate names and looks as above | **Decided** (Brad, Dec 25) |
| 5 | Reward tables, drop chances and fragment rewards as above, tuned after two weeks of play | **Decided** (Brad, Dec 25) |
| 6 | Start with the gem shop; patron ranks come after it | **Decided** (Brad, Dec 25) |
| 7 | Patron ranks include convenience commands and an XP and Jewel boost for the buyer and their guild | **Decided** (Brad, Dec 25) |
| 7a | The names Emberborn, Stormborn and Starborn; three ranks instead of four | **Decided** (Brad, Dec 25) |
| 7b | Boost sizes, times and limits in section 4 | **Decided** (Brad, Dec 25) |
| 7c | Level kits, and perks and weekly kits by mage rank, in section 3 | **Decided** (Brad, Dec 25) |

**For Evan**
- **Guild boosts for patrons.** They probably break Mojang's rule on paid advantages (section 4). Is he willing to run the server with that risk, or should a boost cover everyone online?
- The rarity split of his 15 show pieces.
- Whether anything may be sold for real money, looks included. His code says cosmetics are "earned (never sold)".
- **The Wayfarer's Lacrima.** Its gem-only Mana buff works during monster fights and probably breaks Mojang's rule on paid advantages (section 4b). Is he willing to run the server with that risk?
- **A second character slot with a different magic, for gems.** It could sell well, because players can't change schools. The risk is swapping to counter an opponent. It would start at Level 1, switch only at spawn with a cooldown, share no items or Jewel, and be earnable by playing too. Is that wanted at all?
- Whether this work may start now, since AGENTS.md keeps phases in order.
