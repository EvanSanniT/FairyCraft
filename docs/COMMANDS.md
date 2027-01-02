# FairyCraft commands

Every command FairyCraft adds, for the combined build (0.9.0 plus Edolas, the Celestial Spirit World and the Dark Cube). The GameTest `CommandListTests.fullCommandListIsComplete` reads the live command tree and fails if any server command path is missing here, so this list stays complete.

- **Players:** commands in a "players" table need no permission.
- **Staff:** everything else needs operator level 2 (`/op <name>`); the console and command blocks can run them too. The server no longer uses LuckPerms, so the `arcaneguilds.command.*` permission nodes are not needed.
- `<player>` is a player name or selector, `[x]` is optional.

## The staff menu (start here)

Built for playtesting. `/staff` alone opens a menu that does all of this with buttons. Typed, a player name at the end is optional: without it, it is you. Needs operator level 2.

| Command | What it does |
|---|---|
| `/staff` | Opens the staff menu: Quests, Player, Give, Test setups, World. Every button runs a command from this page. |
| `/staff quest next`, `/staff quest next <player>` | Finishes the current step of the quest you follow. |
| `/staff quest start <quest>`, `/staff quest start <quest> <player>` | Starts a quest, even a locked one, and follows it. |
| `/staff quest step <quest>`, `/staff quest step <quest> <player>` | Finishes only the current step of that quest. |
| `/staff quest finish <quest>`, `/staff quest finish <quest> <player>` | Finishes the whole quest and pays it. |
| `/staff quest goto <quest>`, `/staff quest goto <quest> <player>` | Teleports to where the quest happens now (or to who gives it). |
| `/staff quest forget <quest>`, `/staff quest forget <quest> <player>` | Forgets a quest so it can be taken again. |
| `/staff quest forget_all`, `/staff quest forget_all <player>` | Forgets every quest. |
| `/staff quest open <chapter>`, `/staff quest open <chapter> <player>` | Opens a chapter: everything before it counts as done and pays nothing. |
| `/staff level <level>`, `/staff level <level> <player>` | Sets the level (1 to 100), keeping the prestige. |
| `/staff prestige <prestige>`, `/staff prestige <prestige> <player>` | Sets the prestige (0 to 5). |
| `/staff school <school>`, `/staff school <school> <player>` | Switches magic, Lost Magic too. |
| `/staff names mark <guild> clear`, `/staff names mark <guild> block`, `/staff names mark <guild> allow` | Removes the mark a guild's leader drew, also stops new ones, or allows them again. |
| `/staff names pet <player> clear`, `/staff names pet <player> block`, `/staff names pet <player> allow` | The same for the names a player gave their pets. |
| `/staff names exceed <player> clear`, `/staff names exceed <player> block`, `/staff names exceed <player> allow` | The same for the names a Dragon mage gave their Exstallians. |
| `/staff heal`, `/staff heal <player>` | Full health, food and Mana, and no cooldowns. |
| `/staff xp <amount>`, `/staff xp <amount> <player>` | Gives magic XP. |
| `/staff jewel <amount>`, `/staff jewel <amount> <player>` | Gives Jewel; a minus number takes it. |
| `/staff learn all`, `/staff learn all <player>` | Teaches every spell of their magic. |
| `/staff learn spell <spell>`, `/staff learn spell <spell> <player>` | Teaches one spell of their magic. |
| `/staff mastery <level>`, `/staff mastery <level> <player>` | Sets every spell of their magic to one level (1 to 5; 5 is the most). |
| `/staff scroll <spell>`, `/staff scroll <spell> <player>` | Gives the scroll of any spell. |
| `/staff item all`, `/staff item all <player>` | Fills their Arsenal, the rarest items first. |
| `/staff item give <item>`, `/staff item give <item> <player>` | Gives one magic item of their magic. |
| `/staff armour <set>`, `/staff armour <set> <player>` | Gives a full FairyCraft armour set. |
| `/staff cosmetic <look>`, `/staff cosmetic <look> <player>` | Unlocks a look for the My Look page, or `all`. |
| `/staff loadout`, `/staff loadout <player>` | Turns changing spells anywhere on or off (no Loadout Lacrima needed). |
| `/staff goto <spot>`, `/staff goto <spot> <player>` | Teleports to `spawn`, `edolas`, `spirit_world`, `tartaros`, `sky_bank` or any placed quest spot. |
| `/staff test new`, `/staff test new <player>` | Test character: a new mage with nothing. The real character is saved first. |
| `/staff test mid`, `/staff test mid <player>` | Test character: Level 50. |
| `/staff test tartaros`, `/staff test tartaros <player>` | Test character: ready for the Dark Cube (Prestige V Level 29). |
| `/staff test max`, `/staff test max <player>` | Test character: Prestige V Level 100 with every spell, item and look. |
| `/staff restore`, `/staff restore <player>` | Brings the real character back. |
| `/staff place <spot>` | Puts a quest person or place where you stand (radius 6). |
| `/staff place <spot> <radius>` | The same with another radius. |
| `/staff unplace <spot>` | Removes a placed person or place. |
| `/staff clear_monsters` | Removes hostile monsters within 100 blocks of you. |

## Keeping the server safe (moderation, block log, backups)

For a public server. Every player can `/report`; the rest needs operator level 2 (the staff node). Guild land is also safe from pistons, water, lava and fire coming in from outside (see [docs/land/README.md](land/README.md)).

| Command | What it does |
|---|---|
| `/report` | Says how to report a player. |
| `/report <player> <reason>` | Anyone: sends a report to staff online and keeps it for `/staff reports`. One a minute, also when the name was wrong. Works for players who are offline too. |
| `/staff reports` | The 10 newest open reports, with buttons to look up, mute or close. |
| `/staff reports done <id>` | Closes one report. |
| `/staff reports clear` | Closes every report. |
| `/staff mute <player> <time>` | Stops their chat, whispers (`/msg`, `/tell`, `/w`, `/me`), party chat and team chat. Time: `30m`, `2h`, `1d`, `1w`. |
| `/staff mute <player> <time> <reason>` | The same, telling them why. |
| `/staff unmute <player>` | Ends a mute early. |
| `/staff tempban <player> <time> <reason>` | Kicks and bans them for that long (Minecraft's own ban list, so it lifts itself). Not for operators. Use `/ban` for good. |
| `/staff unban <player>` | Ends a ban early (the same as `/pardon`). |
| `/staff guild rename <guild> <name>` | Gives a guild a new name. Its members, land and jobs stay. |
| `/staff guild remove <guild>` | Ends a guild. |
| `/staff inspect` | Inspector on or off: hit a block to see who broke or placed it, and when. |
| `/staff lookup <player>` | What they broke, placed and blew up in the last 24 hours, newest first. |
| `/staff lookup <player> <hours>` | The same for another number of hours (up to 14 days). |
| `/staff rollback <player> <hours>` | Undoes everything they broke, placed or blew up in that time, everywhere, with their buckets, fires, doors and what they took from or put into chests. Chests come back with what was in them. A block someone else changed since is left alone. |
| `/staff rollback <player> <hours> <radius>` | The same, only within that many blocks of you. |
| `/staff extinguish` | Puts out fire and removes lava within 16 blocks of you. |
| `/staff extinguish <radius>` | The same with another radius (up to 48). |
| `/staff backup` | Makes a backup of the world now, into `backups/` beside the server. Saving pauses only while the world is copied. If something couldn't be read, the file is called `...-INCOMPLETE.zip`, staff are told, and older backups stay. |
| `/staff backup status` | Shows how often backups run, how many are kept and where. |
| `/staff backup every <hours>` | Automatic backup every so many hours, counted from the last one, also across restarts (6 at first; 0 turns them off). |
| `/staff backup keep <count>` | How many automatic backups to keep (4 at first); older ones are deleted. |

The block log is in `world/arcaneguilds_blocklog/`, one file a day, kept 14 days. Automatic backups only run on a dedicated server, and pause saving for a moment while the world is copied.

## Setting up a server (once)

1. `./backup.sh`, then put the new jar in `mods/`. Every player needs the same version.
2. **Protected land:** stand at spawn and `/zone create spawn safe radius <blocks>` (or `/zone create <name> safe <from> <to>`) for every town and hub; `/zone create <name> pvp <from> <to>` for arenas. Choose `/zone pvp everywhere` or `/zone pvp zones`. Keep `pvp=true` in server.properties. If guild land should only be claimed in a ring of wilderness, `/guild admin range <min> <max>`. See [docs/land/README.md](land/README.md).
3. **Sky Bank:** `/skybank build` once (or `/skybank build here` over open sky). Its tellers need Jewel Economy on the server. The Brightmarch hub map v15 (the file is called Fiore Hub) with the Sky Bank already has it built over the sea east of the city (560, 220, -80): nothing to do.
4. **Spirit World:** nothing to do. Its builds place themselves on the first visit, it starts open, and its entrance (the Gate of Keys) raises itself behind the Spirit's Grave once `/fc quest setup` has built that. To have it somewhere else: `/spiritworld entrance set`. To look first: `/spiritworld send <you>`.
5. **The Dark Cube:** `/tartaros send <you>` places the shared Cube. At a quiet time, `/tartaros runs prepare` places the 8 party copies (about 0.8 s each, a short stall). It starts open; players need Prestige IV. If its fights turn out too long or too short for your server, `/tartaros boss health <percent>` sets every demon's and soldier's health.
6. **Edolas**, in this order:
   1. In Edolas: stand on the spot and use `/edolas spawnpoint set`, or let `/edolas spawnpoint city` find solid ground 200 blocks outside the Royal City.
   2. In the Overworld: `/edolas gate set`, `/edolas wanderer`, and `/edolas rift 1`, `2`, `3` where each stray rift should be.
   3. In Edolas: `/edolas sky build`, `/edolas hall start`, `/edolas city build` first, so the sky isles go over it (the Royal City brings its own parkour course, raid hangar and dealer; `/edolas parkour build` and `/edolas raid anchor` are only for a world without it), `/edolas faction extalia <radius>`, `/edolas reserves sign`.
   4. In the Overworld: `/edolas finale village`.
   5. The launch event: `/edolas rift region <from> <to>` round the guild building, `/edolas rift rehearse`, then `/edolas rift schedule <minutes>`.

## Players

| Command | What it does |
|---|---|
| `/ledger` | Opens the Ledger: choose your magic. |
| `/ledger claim` | Takes your bound focus set. |
| `/ledger leave` | Leaves the practice arena. |
| `/war` | How your guild's war stands, and every other one. |
| `/war declare <guild>`, `/war declare <guild> <jewel>` | Guild Master: challenges another guild. Each Guild Master puts 10,000 Jewel, or the amount named, in a pot for the winner. The war starts when its Guild Master accepts within 10 minutes. |
| `/war accept <guild> <jewel>`, `/war decline <guild>` | Guild Master: answers a challenge. The guild can be left out while only one has challenged yours. With the amount, it only goes through for that amount. A challenge lapses after 10 minutes, or when its guild gets another Guild Master. |
| `/war surrender` | Guild Master: claims defeat, after asking once more. The other guild wins. |
| `/war peace` | Guild Master: offers peace without a winner; the war ends when the other one types it too. |
| `/war staff end <guild>` | Staff: ends a guild's war without a winner. |
| `/guild create <name>` | Founds a guild. You are on one side only: a guild, a dark guild or the Magic Council. One new guild a day; rude names and staff names are refused. For a dark guild, use `/guild dark` afterwards. |
| `/guild invite <player>` | Invites a player (Guild Master). |
| `/guild join <name>` | Joins a guild that is open, invited you or said yes to you. |
| `/guild ask <name>` | Asks a guild to let you in. The request waits a week, also for a Guild Master who isn't online. |
| `/guild asks`, `/guild accept <name>`, `/guild refuse <name>` | Guild Master: who would like to join, and the answer. |
| `/guild open`, `/guild close` | Guild Master: whether everyone may join without asking. Somebody who was kicked can't walk back in. |
| `/guild leave`, `/guild leave confirm` | Leaves your guild, after asking once more. |
| `/guild kick <player>` | Removes a member (leader), online or not. |
| `/guild master <player>` | Makes another member the Guild Master (leader). The title, the Coat, the Crown and the golden aura go with it. |
| `/guild disband` | Asks if you are sure (leader). |
| `/guild disband confirm` | Disbands your guild for good (leader). |
| `/guild color <color>` | Sets your guild's colour (leader). |
| `/guild info` | Your guild's details. |
| `/guild info <name>` | Another guild's details. |
| `/guild list` | All guilds, with a button to join or to ask. |
| `/guild goals` | Your guild's level, and how far it is with this week's three goals. |
| `/guild board` | Gives the leader the Quest Board that comes with a guild, if it didn't fit in their inventory yet. |
| `/guild request <index>` | Turns in one of today's three guild requests (0, 1 or 2). |
| `/guild bonuses` | Shows your bonus reward settings for guild deliveries. |
| `/guild bonuses caches on`, `/guild bonuses caches off` | Enables or disables bonus armour caches for you. |
| `/guild bonuses satchels on`, `/guild bonuses satchels off` | Enables or disables bonus item satchels for you. |
| `/guild magic <index>` | Claims one of today's three magic guild jobs (0, 1 or 2) for Guild XP, fame, and player XP. |
| `/guild defend` | Joins the defense request nearby. |
| `/guild claim` | Shows the price of the chunk you stand in and outlines it (leader). |
| `/guild claim confirm` | Buys that chunk with your Jewels (within 30 s, standing in it). |
| `/guild unclaim` | Gives up the chunk you stand in for half its price back (leader). |
| `/guild claims` | Your guild's land: chunks held, allowance, next price, the table. |
| `/guild claims map` | A map of the land around you: yours, other guilds', protected. |
| `/party` | Your party: members, health and where they are. Up to 4 members within 64 blocks share a quest, and each gets the full quest reward. |
| `/party create` | Starts a party (up to 6). |
| `/party invite <player>` | Invites a player (starts a party if you have none; leader). |
| `/party join <leader>` | Joins a party that invited you (60 s). |
| `/party leave` | Leaves your party. |
| `/party kick <player>` | Removes a member (leader). |
| `/party leader <player>` | Hands the party to another member (leader). |
| `/party warp` | From Edolas or the Dark Cube: brings your party to you there (leader). Everyone sees a 5-second countdown and can sneak to stay. They need to be allowed in themselves, and nobody is taken out of a fight. In Edolas they arrive at the arrival point, in the Dark Cube at your party's fight. Every 30 seconds at most. |
| `/party disband` | Ends the party (leader). |
| `/party chat <message>` | Talks to your party only. |
| `/duel <player>` | Challenges a player within 32 blocks to a duel for fun. Not within 15 seconds of a fight. |
| `/duel <player> <wager>` | Challenges them for Jewels: both stake the wager, the winner takes both. |
| `/duel fair <player>` | Challenges them to a fair duel: levels, prestige and armour are evened out. |
| `/duel fair <player> <wager>` | The same, for Jewels. |
| `/duel accept` | Accepts the newest challenge. |
| `/duel accept <player>` | Accepts that player's challenge. |
| `/duel decline` | Declines the newest challenge. |
| `/duel decline <player>` | Declines that player's challenge. |
| `/duel cancel` | Withdraws your challenge, or forfeits a duel in progress. |
| `/duel stats` | Your duels won, lost and drawn. |
| `/duel stats <player>` | Another player's. |
| `/bet` | The duel event's bets, what each side would pay, and your own bet. Betting is off unless staff turn it on. |
| `/bet <fighter> <amount>` | Bets on a fighter while betting is open. Bet again to add to it; you can't switch sides or bet against a guild or party mate. |
| `/duelevent` | The same as `/bet`. |
| `/duelevent accept` | Fighters: agrees to the duel staff asked you to. |
| `/duelevent decline` | Fighters: says no, or backs out before the fight begins. |
| `/event join`, `/event leave` | Puts your name on the sign-up sheet of a duel event, or takes it off. The same as typing "event join" in chat. |
| `/duelevent champion` | The duel Champion, and who has won the most tournament duels this month. |
| `/port` | Goes to your guild's Bellwake port. |
| `/port board` | Shows the contract board. |
| `/port join` | Joins your guild's contract crew. |
| `/port home` | Goes back from Bellwake. |
| `/port deliver` | Delivers the crew's report at the lectern. |
| `/port cancel` | Clears the contract (captain or leader). |
| `/port status` | The current objective. |
| `/port escort` | Takes the escort contract (25,000 Jewel). |
| `/port retrieval` | Takes the mansion retrieval contract (32,000 Jewel). |
| `/port warden` | Takes the island boss contract (40,000 Jewel). |
| `/port vote beacon` | Votes for the beacon hall upgrade (after the Warden contract). |
| `/port vote library` | Votes for the library hall upgrade. |
| `/firsts` | The Hall of Firsts (the first player to reach each milestone) and the 4 Founding Guilds. |
| `/firsts reset <key>` | Staff: clears a wrong first or founding guild by its key. What staff commands give a player never counts as a First. |
| `/bounty clear <player>` | Staff: takes every bounty off a player and gives each poster their Jewel back. |
| `/bounty` | This week's bounty hunt and your progress (Jewel and XP, once a week, Monday to Sunday UTC), and how many players are wanted. |
| `/bounty set <player> <amount>` | Puts Jewel from your Jewel Economy bank on a player's head (500 J to 10,000,000 J at a time; bounties on one player add up). Whoever kills them is paid the lot into their bank. Their own guild can't claim it (guildmates can't hurt each other anyway). Not refundable. |
| `/bounty list` | The 10 most wanted players and their bounties. |
| `/bounty check` | The bounty on your own head. |
| `/bounty check <player>` | The bounty on a player. |
| `/reputation` | Your reputation, bounty, stars and debt, your guild's rank, the top guilds and the most wanted. Also on the Character page of the mage menu and on every quest board. |
| `/reputation <name>` | The same in one line for another mage or guild. |
| `/reputation edolas` | Your reputation with each Edolas faction. |
| `/reputation wanted` | Your Wanted level with the Royal Army in Edolas. |
| `/reputation pay` | Pays your whole bounty to the Magic Council, in the city. |
| `/council` | Officers: the Magic Council's missions for your rank, anywhere. |
| `/council join`, `/council leave` | Joins the Magic Council (clean record, level 20, no guild), or leaves it. |
| `/council list` | Who serves the Council, highest rank first. |
| `/council staff trust <player> <amount>` | Staff: sets an officer's trust and so their rank (0, 15, 60, 160). -1 takes them out. |
| `/guild dark` | Guild Master: makes the guild a dark guild, which takes level 50 (or a Prestige), 25 finished quests and 200,000 J (it lists what is missing), after asking once more (`/guild dark confirm`). |
| `/guild market` | Dark guilds and outlaws: where the Black Market Broker trades. |
| `/guild admin dark <guild> <dark>` | Staff: makes a guild dark (`true`) or lawful (`false`). |
| `/reputation staff clear <player>` | Staff: takes the law's bounty, the debt and the record off a player. |
| `/reputation staff add <player> <amount>` | Staff: changes a player's reputation. |
| `/reputation staff guild <name> <amount>` | Staff: changes a guild's reputation, or its infamy while it is a dark guild. |
| `/reputation staff bounty <player> <amount>` | Staff: sets the law's bounty on a player. |
| `/reputation staff crime <player> <crime>` | Staff: records a crime, to try things out. |
| `/reputation staff hunt <player>` | Staff: sends the Rune Knights now. |
| `/quests` | Your tracked quest and its next task. The whole Quest Book is in the mage menu (K by default), Quests tab. |
| `/quests target`, `/quests target <set> <slot>` | Pick a missing Legendary piece by clicking it, or use a set ID and head, chest, legs or feet. Progress stays with the piece. A qualifying Nightmare win per boss per UTC day or a Tartaros climb counts. The fifth clear guarantees it. |
| `/quests rewards` | Lists up to ten pending choices. Click one box per quest. Choices survive logout and board rotation. |
| `/quests rewards cache <quest>`, `/quests rewards satchel <quest>` | Picks the armour cache or magic item satchel for that quest ID. Collect overflow with `/crate claim`. |
| `/quests toggle` | Hides or restores quest, event and journey panels, directions and quest NPC marks. Progress and portal access continue. |
| `/quests toggle arrow` | Toggles arrows and destination markers separately. Keeps text, distances and quest NPC marks. Both settings persist. |
| `/drive` | The magic four-wheeler: a free ride from anywhere in the Overworld to where your tracked quest leads (or to the person who starts the one you picked in the Quest Book), if that is more than 160 blocks away. A 1-second warm-up. The tracker shows a key for it (J by default), and chat and the Quest Book offer it as "Take me there". |
| `/town` | Takes you to the town that has a festival or is under attack. Chat says when there is one. A 1-second warm-up. |
| `/quests leave` | Leaves your current private story battle (or rematch) and returns you to where you stood. |
| `/quests join <owner>` | Joins a party mate's invited story battle or rematch. |
| `/titles` | Every title you have earned. |
| `/season` | This week's theme, the season, and your Season Marks. |
| `/season top` | The ten mages with the most Season Marks. |
| `/cup` | The Rosehaven Cup: when it is, who is in, or which fight is on. Fights are on fair terms, like `/duel fair`. |
| `/cup join` | Joins the Cup while sign-up is open (Saturdays from 19:30 UTC, and Wednesdays and Fridays from 00:30 UTC for the Little Cup). |
| `/cup leave` | Leaves before it starts. |
| `/request` | The Player Request Board. |
| `/request post <item> <count> <jewel>` | Asks other players for items. The Jewel is taken now and held until someone fills it, or returned after 7 days. |
| `/request fill <id>` | Hands the items in from your inventory and takes the Jewel. Only plain items count. |
| `/request cancel <id>` | Takes your request down and returns the Jewel (staff: anyone's). |
| `/saints` | The Saints' Register: the Ten Wizard Saints. |
| `/saints claim` | Takes the best empty seat (Prestige V, after beating the Underworld King). |
| `/saints challenge <seat>` | Calls out the holder of a seat. They have 7 days to answer. |
| `/saints accept` | Answers a challenge for your seat: both of you are brought to the arena. |
| `/saints resign` | Gives up your seat. |
| `/trial` | Lists the five mastery trials, your best rank on each, and clears toward Breeze Jade. |
| `/trial start <trial>` | Starts a solo mastery trial (`moving_targets`, `hold_the_line`, `long_dash`, `combo_chain`, `against_the_clock`). |
| `/trial leave` | Leaves your running mastery trial and clears its entities. |
| `/ah` | The auction house: a front page with the browser, your bids and your own auctions. The browser has the item types down the left, and search, sort, item tier and buy-it-now filters along the bottom. Create Auction puts an item of your bag up, at a fixed price (BIN) or for bids. It asks before any Jewels move. |
| `/ah sell <price>` | Sells the whole stack in your hand for that many Jewels in total. `500`, `10k` and `1.5m` all work. Listings last 48 hours (the window offers less), up to 10 at a time, and up to 20 as your mage rank grows. |
| `/ah sell <price> <count>` | Sells only that many of the held stack; the price is for the lot. |
| `/ah search <text>`, `/ahs <text>` | Opens the auction house showing only items or sellers that match. |
| `/ah listings` | Your own auctions. Click one to look at it or cancel it, or to take it back once it has ended. |
| `/ah bids` | What you have bid on, and what you won and can collect. |
| `/ah help` | These commands in chat. |
| `/ah sell` | Says how to sell. |
| `/ah remove <id>` | Staff: takes a listing down; the seller collects the item. The number is in the item's tooltip for staff. |
| `/crate` | Your crate keys and fragments, and how to earn more. |
| `/crate odds <crate>` | A crate's prizes with your exact chance of each. The crates are `vote`, `harvest`, `rare`, `epic`, `legendary` and `cosmetic`. |
| `/crate claim` | Collects prizes and keys that didn't fit in your bags, or that came while you were away. |
| `/crate give <player> <crate>` | Staff: gives the crate itself, to place in the world. Only operators can place one, and only an operator in creative can break one. |
| `/crate podium <player> <crate>` | Staff: gives the podium made for that crate, to stand the crate on. The same rules as the crate for placing and breaking. |
| `/crate key <player> <crate>`, `/crate key <player> <crate> <count>` | Staff: gives keys, locked to that player. They wait in `/crate claim` if the player is away. |
| `/crate fragment <player> <crate>`, `/crate fragment <player> <crate> <count>` | Staff: gives key fragments (not for the vote and harvest crates, whose keys only come whole). |
| `/crate log <player>` | Staff: the last 20 crates that player opened, and what they won. |
| `/shop` (or `/gems`) | The gem shop: pets, festivals, homes and guild upgrades. |
| `/gems history` | Your balance and your last 20 purchases and deliveries. |
| `/gems give <player> <gems>`, `/gems give <player> <gems> <order>` | Console or level 4: adds gems. `<player>` can be an account id. The web store runs this; an order number pays only once. |
| `/gems take <player> <gems>`, `/gems refund <order>` | Console or level 4: takes gems away, or takes back exactly what an order gave. The balance can go below zero. |
| `/gems log <player>` | Console or level 4: a player's balance and history. |
| `/gems lacrima on`, `/gems lacrima off` | Console or level 4: whether the Wayfarer's Lacrima is sold in the shop. Off by default: Minecraft's usage guidelines forbid selling an advantage. Whoever has one keeps it. |
| `/gems reload` | Console or level 4: reads the store address from `config/arcaneguilds-store.json` again. |
| `/home`, `/home <home>` | Takes you to a home after 3 seconds standing still. Not during a fight or for 15 seconds after, and with the same wait and kick as every teleport (see Teleport rules). |
| `/sethome`, `/sethome <home>`, `/delhome <home>` | Sets a home where you stand, or removes one. You can have 2 to 5 by mage rank, plus up to 3 from the gem shop. |
| `/guildhall` | What your guild bought in the gem shop. |
| `/guildhall welcome <text>`, `/guildhall music <song>` | Guild leader: the greeting and the music on your guild's land (`off` for none). |
| `/guildhall clear <guild>` | Staff: removes a guild's welcome message. |
| `/pet` | Your pets, with buttons to call one or put it away. |
| `/pet eggs` | Shows your Mystery Egg settings and any pending offer. |
| `/pet eggs ask` | Lets you decide whether to take each egg (default). |
| `/pet eggs auto` | Accepts new egg rewards automatically. |
| `/pet eggs off` | Declines any pending offer, stops new offers and pauses hatching. |
| `/pet eggs take`, `/pet eggs skip` | Accepts or declines the pending egg without changing your preference. |
| `/pet out <pet>`, `/pet away` | Calls that pet, or puts yours away. |
| `/pet name <name>` | Names the pet that is out. |
| `/pet give <player> <pet>`, `/pet take <player> <pet>` | Staff: gives or takes a pet (`cat`, `sprout`, `rabbit`, `snail`, `fox`, `owl`, `drake`, `jelly` or `all`). Works for offline players. |
| `/vote` | Links to the vote sites, your votes today and your streak. Each vote gives a Vote Key. |
| `/crate vote <player>`, `/crate vote <player> <site>` | Server console only: what the vote listener runs for each vote it has checked. |
| `/crate reload` | Staff: reads the prize tables and the list of vote sites again and says if one has a mistake. A crate with a mistake stays shut and takes no keys. |
| `/guide` | What to do next, and a clickable list of the topics below. |
| `/guide hints` | Turns the "Next" panel off or on. With no quest on the go it shows where your next one waits. |
| `/guide book` | Opens the Guidebook: your next steps, and every part of the game explained. Also in the mage menu (K), Guide tab. |
| `/wiki` | A link to the player wiki: every spell, quest, town, recipe and command. |
| `/guide basics` | The mage menu, XP and ranks, quests, the weekly bounty. |
| `/guide magic` | Casting, Mana, dodging, transformations and Spell Scrolls, with your own keys. |
| `/guide guilds` | Joining or founding a guild, and guild jobs. |
| `/guide money` | Earning and spending Jewels. |
| `/guide realms` | Edolas, the Celestial Spirit World, the Dark Cube and Lost Magic. |
| `/guide tutorial` | Repeats your current tutorial step, or starts the next lesson when no Guild Trainer has been placed. New mages start it by themselves; finishing it pays 50,000 Jewel. |
| `/top <board>` | Server top 10: `level`, `prestige`, `mastery`, `bosses` or `duels`. |
| `/stats` | Your own school, level, prestige, Second Origin, mastery stars, top 4 spells and duel record. |
| `/stats <player>` | The same for another player. |
| `/spiritworld` | The Spirit World's status and your training time this week. |
| `/spiritworld enter` | Opens a gate where you stand; the Gate of Keys behind the Spirit's Grave is the way in on foot (Celestial Spirit mages with a gold key; stand still 5 s; up to 4 others in the circle come too). |
| `/spiritworld leave` | Goes home. |
| `/spiritworld marks` | Your Zodiac marks. |
| `/spiritworld tasks` | Today's star tasks: three things to do in the Spirit World. |
| `/spiritworld trial abandon` | Gives up your current Zodiac trial or Star Climb. |
| `/tartaros` | Whether the Dark Cube is open, where your party's climb is, and your gate seals. |
| `/tartaros mirror` | Checks your Ice Devil Slayer trial progress and gives a clue to finding the Mirror Demon. Finish The Hidden Island in the Tartaros story to unlock the search. |
| `/tartaros enter` | Takes you and your `/party` into the Dark Cube (Prestige IV and up). Everyone in the party gets an **I'm ready** button, and all who are ready go in together. If your party is already inside, it takes you to them. Alone, you go straight in. It is also the **I'm ready** button, and takes you back in after you left; from whoever called the party it means go now. Sneak in the 5-second countdown to stay behind. |
| `/tartaros enter <leader>` | The button of an invitation: joins that player's run. Without a `/party`, players within 8 blocks get one. |

To leave, use `/spawn` (not within 15 seconds of a fight), jump into the void, or die. Your place in the run is kept while it lasts: it ends once nobody has been inside for 5 minutes. A conquered Cube sends everyone home after a minute.

Client settings (only on your own screen):

| Command | What it does |
|---|---|
| `/fc effects full`, `/fc effects balanced`, `/fc effects minimal` | How many magic particles you see. The same setting is the "Magic effects" button on the K menu's Character tab. A player who never picked one gets a lighter step by itself when the game stays under 28 frames a second for 20 seconds. |
| `/fc shake on`, `/fc shake off` | Screen shake on hits. |
| `/fc callouts on`, `/fc callouts off` | Spell name callouts. |
| `/fc damagenumbers on`, `/fc damagenumbers off` | Floating damage numbers. |

Edolas player commands are in the Edolas section below.

## Staff: protected land and guild land

Operator level 2. How zones and claims behave is in [docs/land/README.md](land/README.md).

| Command | What it does |
|---|---|
| `/cup open little` | Opens a Little Cup now: three to eight mages, smaller prizes. |
| `/cup open` | Opens a Cup now, starting in 5 minutes. Set the arena first: `/fc quest place cup_arena 24`. |
| `/cup start` | Starts the open Cup at once. |
| `/cup stop` | Calls the Cup off. |
| `/duelevent start <fighter_a> <fighter_b>` | Asks two players to a duel the crowd can bet on, 100 to 100,000 J each. They fight in the PvP zone both stand in, else in the Cup's arena, else where they stand if that is within 32 blocks of each other. |
| `/duelevent start <fighter_a> <fighter_b> <min>` | The same with another smallest bet. |
| `/duelevent start <fighter_a> <fighter_b> <min> <max>` | The same with the smallest and largest total bet for each player. |
| `/duelevent signup` | Opens a sign-up sheet: players type "event join" in public chat ("event leave" takes a name off). Needs the `cup_arena` place. |
| `/duelround <round>` | Draws two random names for that round (1 to 5, in order). Both get Prestige II, rank S and even stats, and 2 minutes to set up moves while bets are open; then they fight in the closed arena. |
| `/duelevent bets on`, `/duelevent bets off` | Whether the crowd can bet on duel events. Off by default, because Minecraft's [usage guidelines](https://www.minecraft.net/en-us/usage-guidelines) advise against gambling, in-game money included. |
| `/duelevent fight` | Closes betting now and starts the fight. It closes by itself after a minute. |
| `/duelevent void` | Calls it off at any point and returns every bet in full. A fight that has begun ends as a draw. With no duel on, closes the sign-up sheet. |
| `/duelevent cut <percent>` | What the house keeps of the pot (0 to 50, 5 at first), from the next event on. Never more than the losing bets. |
| `/saints remove <seat>` | Empties a Saint's seat. |
| `/fc faces start` | Starts a Face countdown round you (Overworld). |
| `/fc faces stop` | Stops it, with no pay and no pulse. |
| `/zone` | Says what land you're standing in. |
| `/zone create <name> <type> <from> <to>` | Makes a `safe` or `pvp` zone between two corners in your world (replaces a zone of that name). Guild land inside it goes back with a full refund. |
| `/zone create <name> <type> radius <blocks>` | The same, a square around you, bedrock to sky. |
| `/zone remove <name>` | Deletes a zone. |
| `/zone list` | Every zone and the PvP setting. |
| `/zone show <name>` | Outlines a zone with particles at your height. |
| `/zone pvp` | Shows whether players can fight outside zones. |
| `/zone pvp everywhere` | Players fight anywhere except safe zones (the default). |
| `/zone pvp zones` | Players fight only in PvP zones and duels. |
| `/guild admin unclaim` | Frees the chunk you stand in from any guild (no refund). |
| `/guild admin release <guild>` | Frees all of a guild's land, or a disbanded guild's held land (no refund). |
| `/guild admin review` | Land held by disbanded guilds, and guilds nobody has played in for 90 days. |
| `/guild admin range` | Shows where guild land may be claimed. |
| `/guild admin range <min> <max>` | Guild land only between these distances from spawn (0 = no limit). |
| `/guild admin buffer <chunks>` | Chunks kept clear between guild estates (default 1). |

## Staff: Spirit World

| Command | What it does |
|---|---|
| `/spiritworld send <player>` | Sends a player in (staff skip the key ritual). |
| `/spiritworld open` | Opens the Spirit World (the default). |
| `/spiritworld close` | Closes it to players. |
| `/spiritworld entrance` | Where the Gate of Keys stands, the entrance in the Overworld. |
| `/spiritworld entrance set` | Raises the Gate of Keys where you stand, facing south (it also raises itself behind the Spirit's Grave). |
| `/spiritworld entrance clear` | Turns the Gate of Keys off; its blocks stay. |
| `/spiritworld rebuild` | Re-places the plaza, hall, isles and garden, and puts the Celestial Gate block back. |
| `/spiritworld isle <sign>` | Takes you to a Zodiac Isle (aries, taurus, …). |
| `/spiritworld isle <sign> <player>` | Sends a player to a Zodiac Isle. |
| `/spiritworld marks <player>` | A player's Zodiac marks. |
| `/spiritworld hosts lineup <first> <count>` | Lines up Spirit hosts in front of you for a look. |
| `/spiritworld hosts lineup <first> <count> <distance>` | The same, with the spacing in blocks. |
| `/spiritworld hosts clear` | Removes the lineup. |

## Staff: the Sky Bank

A domed bank on a floating island in the Overworld sky, far from spawn. Players reach it with `/warp bank` and leave with `/spawn` or by standing on the lodestone in the middle of the arrival plaza for 3 seconds. Its five tellers are Jewel Economy bankers: right-click one to open your bank account (needs Jewel Economy on the server). Only creative players can change its blocks, hostile mobs don't spawn on it, explosions don't break it, and anyone who falls off is caught and set down on the plaza.

| Command | What it does |
|---|---|
| `/skybank` | Says whether the Sky Bank is built, where, its layout version, how many tellers stand there, and whether Jewel Economy is installed. |
| `/skybank build` | Builds the Sky Bank: where it already stands, else 640 blocks east and 640 north of the world spawn, with its lawn at y 220. Takes a few seconds (it loads about 120 chunks, then places five pieces a tick apart); the server may pause briefly. |
| `/skybank build here` | Builds it over where you stand, with its lawn at y 220. Pick open sky: the island hangs 66 blocks below the lawn and its spires rise 58 above. |
| `/skybank build at <x> <y> <z>` | Builds it with the island's centre at x, z and its lawn at y (kept between the world's floor and roof). |
| `/skybank tellers` | Puts the five tellers back behind the counter (after a `/kill`, say). |
| `/skybank tp` | Takes you to the arrival plaza at once. |

## Staff: The Dark Cube

The boss commands act on the copy of the Cube you stand in.

| Command | What it does |
|---|---|
| `/tartaros send <player>` | Sends a player into the shared Cube. |
| `/tartaros open` | Opens the Dark Cube (the default). |
| `/tartaros close` | Closes it to players. |
| `/tartaros rebuild` | Re-places the Cube; party copies refresh on their next run. |
| `/tartaros runs` | Lists the party runs. |
| `/tartaros runs prepare` | Places all 8 party copies now. |
| `/tartaros run end <run>` | Ends a party's run. |
| `/tartaros seals <player>` | A player's seals. |
| `/tartaros boss <gate>` | Raises the keeper of gate 1 to 9. |
| `/tartaros boss <gate> curse <n>` | Makes it mark Curse n now. |
| `/tartaros boss <gate> special` | Makes it call its signature attack now. |
| `/tartaros boss <gate> guards` | Makes it call its Captain and soldiers now. |
| `/tartaros boss king` | Raises the Underworld King on the Crown. |
| `/tartaros boss king curse <n>` | Makes the King mark Curse n now. |
| `/tartaros boss king special` | The King calls his signature attack now. |
| `/tartaros boss king guards` | The King calls his Captain and guards now. |
| `/tartaros boss king alegria` | The King casts Alegria now. |
| `/tartaros boss king memento` | The King casts Memento Mori now. |
| `/tartaros boss health <percent>` | Sets the health of demons and soldiers that rise from now on (100 is normal; 10 to 1000). Saved with the world. |
| `/tartaros boss reset` | Clears every gate fight. |
| `/tartaros boss clear <player>` | Wipes a player's seals. |
| `/tartaros clouds` | Lists the Barrier Particle clouds. |
| `/tartaros clouds restore` | Brings every cleared cloud back. |

## Edolas

### Edolas: for players

| Command | What it does |
|---|---|
| `/warp` | Lists the warps and says whether each is ready, or why not. |
| `/warp edolas` | Goes to Edolas after a 1-second warm-up. Moving, being hurt or fighting cancels it. Needs the Rift Gate unlocked (the gate questline and mage level 20). Blocked for 15 s after a fight with a player or hostile mob. See the teleport rules below. Staff skip the unlock. |
| `/warp bank` | Goes to the Sky Bank's arrival plaza after a 1-second warm-up, from anywhere in the Overworld. Same fight block, wait and spam limit as the other warps. |
| `/warp training` | Goes to the Training Grounds, where the tutorial has a stop for each lesson. A 1-second warm-up, from anywhere in the Overworld. `/spawn` goes back. |
| `/warp quests` | Goes to the gate of the Quest Village, where the people with quests live. A 1-second warm-up, from anywhere in the Overworld. `/spawn` goes back. |
| `/spawn` | From anywhere in the Overworld, the Sky Bank or Edolas, back to the Overworld spawn after a 1-second warm-up. Same fight block, wait and spam limit as the other warps. |
| `/journey` | Shows the first-visit journey: every step and what to do next. |
| `/journey skip` | Skips the current step, if it is optional. Skipping the parkour skips the black market's steps too. |
| `/journey hide` | Hides or shows the journey panel on the screen. |
| `/discoveries` | Lists the landmarks, towns and provinces you have seen, the ones still out there, and the next explorer's prize. |
| `/parkour leave` | Leaves the Capital Parkour run you are on and takes you back beside its start. No time is recorded. |
| `/parkour top` | The parkour leaderboard: this week's best times. |
| `/counterpart help` | Agrees to help your Edolas double, once you have found them. |
| `/counterpart fight` | Challenges your Edolas double instead. |

**Teleport rules.** `/spawn`, `/warp`, `/drive`, `/town`, `/port` and, on NeoForge, FTB Essentials' own `/warp`, `/tpa`, `/back`, `/rtp` and `/spawn` share these. So does our `/home`, with a 3-second warm-up. FTB Essentials' `/home`, `/sethome`, `/delhome` and `/listhomes` are switched off, because ours have the same names. Homes players set with them are copied into ours once, when they next join: all in the Overworld, even past the most a player may have, with names changed to fit ours (\"My Base\" becomes `my_base`). Those in other worlds stay behind.
- A 1-second warm-up (`/port` has none). Moving or being hurt stops it. The countdown says where you are going.
- 5 seconds between teleports, whichever command you use.
- No teleporting for 15 seconds after a fight with a player or hostile mob.
- 10 tries in 45 seconds kicks the player, with the reason; a warning comes at the 7th. Tries during a fight are refused but not counted, so a kick is never a way out. Staff are not kicked.
- `/rtp`: 3 every 5 minutes for each player. Cancelled ones don't count, and joining again doesn't refill them. On the Brightmarch map it lands at least 5,000 blocks from the middle of the world and inside the world border, so never in Brightmarch. Everywhere in the Overworld it keeps 150 blocks away from quest places and landmarks, every `/zone` (safe or PvP), guild land, spawn, the Rift Gate and the Sky Bank. It always lands on solid ground under the open sky: never in a cave, a ravine or the ground, never in or on water or ice, never on a tree. If it finds no safe place, the player stays where they are, is told so, and it doesn't count. It doesn't start from Edolas or our other realms.
- For FTB Essentials these replace the warm-up and cooldown in `ftbessentials.snbt`, except that `/back` keeps its own cooldown on top.

### Edolas staff: setting up Edolas

| Command | What it does |
|---|---|
| `/edolas spawnpoint` | Shows where players arrive in Edolas. |
| `/edolas spawnpoint set` | Players arrive (and come back after dying) where you stand, facing the way you do. Needs solid ground under you. |
| `/edolas spawnpoint city` | Finds solid ground 200 blocks outside the Royal City and puts the spawnpoint there, facing the city. If no city is marked, it measures from where you stand. |
| `/edolas spawnpoint city <blocks>` | The same, at another distance. |
| `/edolas arrival` | The older name of `/edolas spawnpoint`. |
| `/edolas arrival set` | The older name of `/edolas spawnpoint set`. |
| `/edolas arrival city` | The older name of `/edolas spawnpoint city`. |
| `/edolas arrival city <blocks>` | The older name of `/edolas spawnpoint city <blocks>`. |
| `/edolas gate` | Shows the Rift Gate's state. |
| `/edolas gate set` | Builds the Rift Gate ring where you stand, in the Overworld. |
| `/edolas gate clear` | Turns the gate off (its blocks stay). |
| `/edolas gate level <level>` | The mage level the gate needs (default 20). |
| `/edolas gate unlock <player>` | Completes the gate questline for a player. |
| `/edolas warp` | Says whether `/warp edolas` is open. |
| `/edolas warp open` | Opens `/warp edolas` (the default). |
| `/edolas warp close` | Closes `/warp edolas` for players. The gate still works. |
| `/edolas wanderer` | Places the Masked Wanderer (the gate questline giver) where you stand. |
| `/edolas rift <number>` | Places stray rift 1, 2 or 3 of the gate questline where you stand. |
| `/edolas rift clear` | Removes the stray rifts. |
| `/edolas sky build` | Raises the sky islands: Extalia, the lacrima crystal, the exile farm, and the Royal airship's route. |
| `/edolas sky build here` | The same, centred on where you stand. |
| `/edolas sky status` | Where the sky islands are, or how far building has got. |
| `/edolas sky quest` | Shows your stage in the exiles' questline. |
| `/edolas sky quest <stage>` | Sets your stage in the exiles' questline. |
| `/edolas sky airship launch` | Sends the Royal airship on its route. |
| `/edolas sky airship land` | Brings the airship down. |
| `/edolas sky airship status` | Where the airship is. |
| `/edolas hall` | Shows the moving guild hall's state. |
| `/edolas hall start` | Places the Edolas guild hall in the Hollow Woods and starts it moving every few hours. |
| `/edolas hall stop` | Stops it moving. |
| `/edolas hall move` | Moves it to its next site now. |
| `/edolas hall reset` | Starts the move timer again. |
| `/edolas hall remove` | Removes the hall. |
| `/edolas hall reload` | Reloads `guild_hall.json`. |
| `/edolas hall interval <minutes>` | Time between moves. |
| `/edolas hall site <n> here` | Makes where you stand hall site n. |
| `/edolas hall sigil` | Gives you a Guild Sigil. |
| `/edolas parkour build` | Builds the 8-stage Capital Parkour where you stand. |
| `/edolas parkour board` | Places the leaderboard where you stand. |
| `/edolas parkour stages <n>` | How many checkpoints a run needs. |
| `/edolas parkour reset week` | Clears this week's times. |
| `/edolas parkour reset all` | Clears every time. |
| `/edolas dealer` | Places a Black Market Dealer where you stand. He deals only with players who have finished the Capital Parkour. |
| `/edolas stations` | Lists the building service stations and their refill times. |
| `/edolas journey landmark <name>` | Marks where you stand as a journey landmark. |
| `/edolas journey landmark <name> clear` | Removes a journey landmark. |
| `/edolas journey set <player> <step>` | Puts a player at a journey step. |
| `/edolas journey reset <player>` | Starts a player's journey again. |

### Edolas staff: factions, Wanted and items

| Command | What it does |
|---|---|
| `/edolas faction npc <faction>` | Places a faction contact where you stand. |
| `/edolas city build` | Raises the Royal City (E2.1) on the nearest wide, flat Royal Plains to the arrival point, a step a tick (about 20 s), then sets the city box and hands its spots to the captains, the raid hangar, the parkour and the sky islands. `build confirm` re-places a built city (or replaces a hand-marked box). |
| `/edolas city build confirm` / `/edolas city build here confirm` | Builds it again over the one that stands, or replaces a city box that staff marked by hand. The plain command says when this is needed. |
| `/edolas city build here` | Raises the Royal City centred on you instead. |
| `/edolas city status` / `/edolas city tp` | How far a build has got (and whether Extalia clears the spire); go to the gate. |
| `/edolas city residents` | Tops up the city's posts now (guards, the Royal Quartermaster, the black market dealer); they also top up every 10 s while a player is near. |
| `/royalcity` | Anyone: where the Royal City's gate is, and how far and which way from you in Edolas. |
| `/edolas faction city <from> <to>` | Marks the Royal City area by hand (the box includes both corners). `/edolas city build` sets it for you. |
| `/edolas faction city clear` | Removes the Royal City area. |
| `/edolas faction extalia <radius>` | Marks the Extalia area round where you stand. |
| `/edolas faction extalia clear` | Removes the Extalia area. |
| `/edolas faction set <player> <faction> <value>` | Sets a player's reputation with a faction. |
| `/edolas faction show <player>` | Shows a player's reputation. |
| `/edolas faction reload` | Reloads the faction settings. |
| `/edolas wanted set <player> <stars>` | Sets a player's Wanted stars. |
| `/edolas wanted show <player>` | Shows a player's Wanted level. |
| `/edolas wanted patrol <player>` | Sends a Royal patrol after a player. |
| `/edolas wanted log` | Recent confiscations and arrests. |
| `/edolas legendary give <player> <item>` | Gives a legendary or illegal Edolas item. |
| `/edolas legendary show <player>` | Shows which legendaries a player holds. |
| `/edolas legendary reset <player>` | Clears a player's legendary record. |
| `/edolas mobs spawn` | Spawns one of each Edolas mob round you, for a look. |
| `/edolas mobs mined` | How much ore has been mined round here (mined-out land draws Lacrima Mites). |
| `/edolas mobs clearmined` | Forgets all mined-out land. |
| `/edolas counterpart wake` | Wakes your Edolas double now. |
| `/edolas counterpart where` | Where your double is. |
| `/edolas counterpart reset` | Resets your double's quest. |

### Edolas staff: the Magic Reserves

| Command | What it does |
|---|---|
| `/edolas reserves` | The Magic Reserves now. |
| `/edolas reserves set <percent>` | Sets the reserves. |
| `/edolas reserves reload` | Reloads the drain and refill rates. |
| `/edolas reserves sign` | Places a sign that shows the reserves (updates every 10 s). |

### Edolas staff: bosses and the raid

| Command | What it does |
|---|---|
| `/edolas boss status` | Each boss: where it waits and when it can wake again. |
| `/edolas boss summon <boss>` | Summons a boss where you stand. |
| `/edolas boss anchor <boss>` | Makes where you stand a boss's home. |
| `/edolas boss anchor <boss> clear` | Removes a boss's home. |
| `/edolas boss hunt <player>` | Sends the Crimson Huntress after a player. |
| `/edolas boss ready <boss>` | Lets a boss wake again now. |
| `/edolas raid status` | The Dread Engine raid's state and lockouts. |
| `/edolas raid anchor` | Makes where you stand the raid arena (the palace hangar). |
| `/edolas raid anchor clear` | Removes the raid arena. |
| `/edolas raid start` | Starts the raid, if enough players are there. |
| `/edolas raid start force` | Starts it whatever the numbers. |
| `/edolas raid stop` | Ends the raid. |

### Edolas staff: events

**The Rift.** This is the launch event that takes everyone in the guild building to Edolas.

| Command | What it does |
|---|---|
| `/edolas rift region <from> <to>` | Marks the guild building (the box includes both corners). |
| `/edolas rift schedule` | Opens the rift in 10 minutes, with warnings. |
| `/edolas rift schedule <minutes>` | Opens it in that many minutes. |
| `/edolas rift rehearse` | A rehearsal in 10 minutes: everything happens, but no rewards are given. |
| `/edolas rift rehearse <minutes>` | A rehearsal in that many minutes. |
| `/edolas rift now` | Opens the rift at once. |
| `/edolas rift cancel` | Calls it off. |
| `/edolas rift status` | The region, the time left, and who is inside. |

**The finale (The Rift Reversal).** It changes the world for good. Run `./backup.sh` first and read `server/README.md`.

| Command | What it does |
|---|---|
| `/edolas finale status` | Whether it has been warned, is ready, or is done, and how far a run has got. |
| `/edolas finale village` | Makes where you stand (Overworld) the Exstallian Village site. |
| `/edolas finale village clear` | Removes the village site. |
| `/edolas finale schedule <hours>` | Sets a date instead of waiting for the reserves. |
| `/edolas finale unschedule` | Hands the timing back to the reserves. |
| `/edolas finale dryrun` | Lists what would change. It changes nothing. |
| `/edolas finale run` | Asks to run it. |
| `/edolas finale run confirm` | Runs it (within 60 s of `run`). |
| `/edolas finale settle` | Moves the Exstallians to the village afterwards, if no site was set before. |

## Staff: magic and progress (`/fc`)

| Command | What it does |
|---|---|
| `/ledger recover <player>` | Reissues a player's bound focus set. |
| `/ledger reset <player>` | Resets a player's magic binding. |
| `/fc rank get <player>` | A player's level, rank and XP. |
| `/fc rank set <player> <level>` | Sets a player's level. |
| `/fc xp add <player> <amount>` | Gives XP. |
| `/fc prestige set <player> <prestige>` | Sets prestige. |
| `/fc magic set <player> <school>` | Switches a player's magic, keeping level and records. |
| `/fc move grant <player> <move>` | Teaches a move. |
| `/fc move revoke <player> <move>` | Takes a move away. |
| `/fc scroll give <player> <move>` | Gives a move scroll. |
| `/fc arsenal give <player> <entry>` | Adds an item to a player's Arsenal. |
| `/fc arsenal remove <player> <entry>` | Removes an item from a player's Arsenal. |
| `/fc mastery add <player> <uses> <move>` | Adds mastery uses to a move. |
| `/fc powerup unlock <player> <id>` | Unlocks a power-up. |
| `/fc cosmetic give <player> <cosmetic>` | Unlocks a cosmetic (`all` for every cosmetic) for testing. |
| `/fc cosmetic list` | Lists your unlocked looks. |
| `/fc cosmetic list <player>` | Lists a player's unlocked looks. |
| `/fc stats <player>` | Shows a player's school, level, prestige, Second Origin, mastery stars, top 4 spells, and duel record. |
| `/fc stats get <player>` | A player's stat points. |
| `/fc stats set <player> <stat> <points>` | Sets a stat. |
| `/fc stats auto <player>` | Undoes `stats set`: stats grow from level again. |
| `/fc top <board>` | Shows the cached top-10 server leaderboard (`level`, `prestige`, `mastery`, `bosses`, or `duels`). |
| `/fc loadout bypass` | Lets you change your loadout anywhere (toggle). |
| `/fc lost list` | Every Lost Magic and where it is now. Click one to go there. |
| `/fc lost find <what>` | Takes you to a Lost Magic teacher (it wakes one up in a fitting place if none is awake). For a tome or lacrima: gives you one and says where the nearest chests are that can hold it. |
| `/fc lost skip <what>` | Finishes the step of its trial that you are on, for testing. |
| `/fc lost offer <player> <magic> <gen>` | Offers a player a Lost Magic. |
| `/fc lost undo <player>` | Undoes a Lost Magic switch. |
| `/fc lost clear <player>` | Clears a pending Lost Magic offer. |
| `/fc lost tartaros <player>` | Sets the "reached the Dark Cube" story flag (opens the Ice Devil Slayer's mirror duel). |
| `/fc quest npc <person>` | Staff: puts a quest giver (from `data/arcaneguilds/quest_npcs`) where you stand, facing your way. Saved with the world. |
| `/fc quest place <id>` | Staff: names the spot you stand on as a quest place (radius 6), e.g. `hakobe_cave`. |
| `/fc quest place <id> <radius>` | Staff: the same with a radius (2 to 128 blocks). |
| `/fc quest unplace <id>` | Staff: forgets a quest place. |
| `/fc quest start <player> <quest>` | Staff: starts a quest by id (`hakobe/a_worried_son`). |
| `/fc quest srank <prestige>` | Staff: gives you this hour's S-rank quest for S-Class (`0`) or a prestige (`1` to `5`), whatever your rank. |
| `/fc quest srank <prestige> <hours_ago>` | Staff: the same for an earlier hour, which is another story. |
| `/fc quest complete <player> <quest>` | Staff: finishes a quest now and pays its rewards (no items taken). |
| `/fc quest reset <player>` | Staff: forgets every quest of a player. |
| `/fc quest reset <player> <quest>` | Staff: forgets one quest, so it can be taken again. |
| `/fc quest setup` | Staff: puts every quest person and place that isn't set yet into the world, over a few minutes, while people keep playing. On the hub map the quest people go to the Quest Village outside the West Gate, none of them into the city (people an earlier setup put in the city move there), the sea round the city becomes the mainland (no undo, so back up first), and the places the map lacks are built as landmarks on it. On any other world the landmarks find open sea or flat ground and the townsfolk stand round the world spawn. Spots staff set are never moved, builds are never covered, and it goes on after a restart. Run it again any time to fill gaps. A landmark that got a better shape in an update is rebuilt in the same place. It also builds the eleven outer towns and the railway between them ([quest-world.md](magic/quest-world.md#the-outer-towns-and-the-fiore-railway)). |
| `/fc quest setup status` | Staff: how far it is, which landmarks stand, what isn't set, and anything that went wrong. |
| `/fc quest setup lock` | Staff: says whether Brightmarch is locked, so players in survival can walk, fight and quest there but change nothing. Creative players can always build. |
| `/fc quest setup lock auto` | Staff: locks Brightmarch when this is the hub map (the default). |
| `/fc quest setup lock on` | Staff: locks it on any map. |
| `/fc quest setup lock off` | Staff: unlocks it. |
| `/fc quest setup banners` | Staff: hangs our own crests on the flags and banners of the hub map's seven guild halls. The buildings don't change, and anything built there since stays. |
| `/fc quest setup banners undo` | Staff: puts the map's old banners back. |
| `/fc quest setup site <name>` | Staff: builds one landmark round you, e.g. `hakobe`, and sets its people and places. |
| `/fc quest setup undo <name>` | Staff: takes one landmark away and puts the ground back as it was. `railway` takes the Brightmarch Railway's track, `all` undoes the whole setup. Spots staff set stay. |
| `/fc quest info` | Staff: chapters, quests, people and places loaded, and any broken links in the quest data. |
| `/fc event start` | Staff: starts a random world event near you (step 4.11). |
| `/fc event start <kind>` | Staff: starts that world event: dragon_sighting, dark_guild_raid, lacrima_meteor, rune_knight_call, monster_stampede, edolas_rift. |
| `/fc event status` | Staff: the running world event, its wave, foes left and helpers. |
| `/fc town attack <town>` | Staff: a dark guild attacks a town: clover_valley, oshibana_station, galuna_village, sun_village or akane_resort. It begins when the first mage arrives. |
| `/fc town festival <town>` | Staff: starts a festival in a town, quest_village included. |
| `/fc town stop` | Staff: ends the festival or the attack that is on. |
| `/fc wild build <kind>` | Staff: builds a find of the wild where you stand: tower, shrine, hall, court or dungeon, or a place by the road: way_farm, way_inn, way_caravan, way_shrine or way_wreck. There is no undo. |
| `/fc lights <radius>` | Staff: puts invisible lights in dark places somebody built, up to that many blocks from you. Natural caves stay dark. |
| `/fc lights clear <radius>` | Staff: takes those lights away again. |
| `/fc wild lord` | Staff: calls the lord of the wild of this biome to somewhere near you. |
| `/fc wild roam` | Staff: says whether the wild's monsters come only for quests and the weekly hunt, or roam by themselves too (the default: 25). |
| `/fc wild roam <percent>` | Staff: how often they come for players with no quest about them. 0 is never, 100 is how it was before January 2027. |
| `/fc wild stop` | Staff: sends the lord of the wild away. |
| `/fc wild vanilla` | Staff: says where Minecraft's own monsters still come by themselves. They never do in the Overworld or Edolas. |
| `/fc wild vanilla end on` | Staff: lets them come in the End (the default). |
| `/fc wild vanilla end off` | Staff: keeps them out of the End. |
| `/fc wild vanilla nether on` | Staff: lets them come in the Nether (the default). |
| `/fc wild vanilla nether off` | Staff: keeps them out of the Nether too. Blaze rods then stop, and the weekly hunts for Blazes, Magma Cubes and Wither Skeletons can't be done. |
| `/fc event stop` | Staff: ends the running world event now (helpers get half pay). |
| `/fc reward <players> xp <amount>` | Staff and FTB Quests command rewards: FairyCraft XP. From staff it never counts as a First. |
| `/fc reward <players> jewel <amount>` | Staff and FTB Quests: Jewel, into the player's Jewel Economy bank (their mage wallet without that mod). |
| `/fc reward <players> scroll <id>` | Staff and FTB Quests: a spell scroll (a move id, or `pool` for a random older scroll of their school). |
| `/fc reward <players> cache <id>` | Staff and FTB Quests: an Armour Cache of that rarity. |
| `/fc reward <players> satchel <id>` | Staff and FTB Quests: a Magic Item Satchel of that rarity. |
| `/fc teacher spawn <source>` | Spawns a Lost Magic teacher where you stand. |
| `/fc teacher where` | Where the teachers are. |
| `/fc teacher rumour` | Today's teacher rumour. |
| `/fc devmode` | Dev mode on or off for you. |
| `/fc balance report` | The balance report. |
| `/fc balance calibrate` | Re-runs balance calibration. |

## Brightmarch field journal and [Civic Hall](civic.md)

- `/atlas` opens your discovery map. Select a location and press Pin on map for a Xaero waypoint link. The rail line connects known stops schematically. Revisit a previously known region to set its pin.
- `/bestiary`, `/bestiary <page>` show wild creature records, tips and notable loot.
- `/civic` shows your local patron ranking, guild treasury and homestead.
- `/civic donate <amount>` contributes Jewels. `/civic sponsor` lets a guild leader fund their current region.
- `/civic house` buys a deed at a bed. `/civic move` changes that address. `/civic furnish` buys a furniture kit.
- `/civic sell <price>` lists a stack from your homestead. `/civic cancel` returns the goods.
- `/civic market`, `/civic market <page>` browse offers. `/civic buy <lot>` buys one listed stack.
