# Protected land, guild land, parties and duels

Code: `common/src/main/java/com/arcaneguilds/land/`. Pure rules (unit tested) are in `LandRules`, `DuelRules` and `BetPool`; the game side is `Land`, `GuildClaims`, `Parties`, `Duels`, `Jewels` and `LandData` (saved as `arcaneguilds_land`). In-game tests: `LandTests`.

## Zones (staff)

Staff mark boxes of land with `/zone create`. There are two kinds.

| | Safe zone (spawn, towns) | PvP zone (arenas) |
|---|---|---|
| Players hurt or killed | Never (only `/kill` and the void get through) | By other players, always |
| Fighting | Nobody can attack, or attack from inside | Always allowed, even with `/zone pvp zones` |
| Breaking and placing blocks | Only in creative | Only in creative |
| Chests, furnaces, doors, buttons, beds, crafting | Allowed | Allowed |
| Buckets, flint and steel, bone meal, hoes, axes, shovels, frames, armor stands, spawn eggs on blocks | Stopped | Stopped |
| Animals, villagers, frames and armor stands | Can't be hurt by players | Can't be hurt by players |
| Monsters spawning | Never | Never |
| Explosions | Leave blocks alone | Leave blocks alone |
| Crop trampling | Stopped | Stopped |

- **Overlaps:** where zones overlap, safe wins, then the smaller box. A safe spectator stand inside a big PvP field is safe; a small arena inside a safe town is still safe, so put arenas outside town boxes.
- **PvP elsewhere:** `/zone pvp everywhere` (default) lets players fight anywhere outside safe zones. `/zone pvp zones` limits fighting to PvP zones and duels. `pvp=true` must stay on in server.properties, or nobody can fight anywhere.
- **Always on:** guild mates and party mates never hurt each other outside a duel, as before.
- **Arriving:** crossing into a zone, a guild's land or the wilderness shows "Entering ..." above the hotbar.

## Guild land

Guilds buy Overworld chunks (16 x 16 columns, bedrock to sky) with Jewels. This follows the owners' *Fiore guild land decision plan*.

**Allowance** (shared by the guild, counting every member once, leader included):

| Members | Chunks | Example footprint |
|---|---|---|
| 1 | 4 | 32 x 32 blocks |
| 2 | 9 | 48 x 48 blocks |
| 3 to 5 | 16 | 64 x 64 blocks |
| 6 to 10 | 18, 20, 22, 24, 26 | |
| 11 to 15 | 28, 30, 32, 34, 36 | 96 x 96 at 15 |

From 6 members the allowance is 16 + 2 x (members - 5). Guilds are now capped at 15 members (invites and joins past 15 are refused; bigger guilds from before keep their members). An empty guild gets nothing.

**Price** (Claude's numbers, scaled to Jewel Economy's defaults: a new player's 5,000 J purse, about 1,000 J from a daily chest, a gold ingot worth 1,000 J):

| | Price |
|---|---|
| Chunks 1 to 4 | 1,000 J each |
| Each chunk after that | 250 J more than the one before (chunk 5 is 1,250 J, chunk 16 is 4,000 J) |
| A solo guild's 4 chunks | 4,000 J |
| A 3 to 5 member guild's 16 | 35,500 J |
| A full guild's 36 | 168,000 J |
| Giving a chunk up | Half the price of the last chunk bought |

Every number is a constant in `LandRules` (`BASE_PRICE`, `STEP_PRICE`, `REFUND_PERCENT`), so it's one line to change.

**Paying:** money comes from the leader's own Jewels. With Jewel Economy installed (the server's currency) it is taken from their bank first, then their purse, and refunds go to their bank. Without Jewel Economy, FairyCraft's own Jewel wallet is used.

**Rules:**

- **Who claims:** only the leader. `/guild claim` shows the price and outlines the chunk. `/guild claim confirm` within 30 seconds, still standing in it, buys it, after checking everything again. That way two claims can't take one chunk.
- **One estate:** every new chunk must share an edge with the guild's land (not just a corner). Giving a chunk up is refused if it would split the estate.
- **Gaps between estates:** one chunk is kept clear between guild estates, corners included. Change it with `/guild admin buffer`.
- **Never over protected land:** refused in any zone, in the server's spawn protection, in any other protected build (other features add theirs to `Land.PROTECTED_CHUNKS`), outside the Overworld, and on chunks that are mostly water. If staff make a zone over land a guild already holds, those chunks go back to the guild with a full refund of the last chunk's price.
- **Claim range:** `/guild admin range <min> <max>` keeps land inside the published wild range. Example: `/guild admin range 1300 6000` matches `/wild`'s 1,300-block minimum.
- **On guild land:** only members (and staff in creative) build, break, use buckets and the like, open containers (chests, barrels, furnaces, hoppers, shulkers...), change small things (signs, flower pots, repeaters, note blocks, cakes) or hurt animals and villagers. Anyone may use doors, gates, buttons and levers, and their own ender chest. Explosions leave its blocks alone. In a [guild war](../magic/reputation.md#guild-wars) the enemy guild may do all of it, TNT included.
- **Members leaving:** a guild above its allowance after members leave keeps its land and protection but can't claim more until it fits again (the plan's rule).
- **Disbanding** (or the last member leaving): the land is held, still protected, under the old guild's name. A new guild of the same name doesn't inherit it. `/guild admin review` lists it, along with guilds nobody has played in for 90 days. Follow the plan (tell the leader, wait 30 days for an appeal, back up), then `/guild admin release`.

**From outside (Dec 24 2026):** a piston outside a guild's land can't push blocks into it, pull blocks out of it or break blocks on it (the same for zones). Water and lava stop at its border, and fire on it or right next to it neither spreads nor burns. Fire on netherrack or the like stays lit.

Not covered yet:

- Modded machines (none in the pack change blocks today).
- Trusted non-members ("allies").

## Parties

`/party` groups of up to 6, apart from guilds, for challenges.

- **No friendly fire:** party mates can't hurt each other outside a duel, and magic treats them as allies.
- **Tartaros:** `/tartaros enter` asks the whole party, wherever they are, and takes everyone who is ready in together. The party shares every drop evenly.
- **Bring everyone:** in Edolas or Tartaros, the leader's `/party warp` brings the party there after a 5-second countdown. Sneak to stay. The usual rules on who may go in still count.
- **Leadership:** if the leader logs out, another online member takes over.
- **Lifetime:** parties last until the server restarts.

## Duels

`/duel <player> [wager]` challenges someone within 32 blocks in the same world. They have 60 seconds to accept.

- **Start:** both are healed to full. A 5-second countdown follows, during which nobody can hurt the other.
- **Fair duels:** `/duel fair <player> [wager]` brings both to the lower level and prestige of the two, with no armour. Damage, health and Mana are evened out; schools, spells, mastery and skill still count.
- **Real power:** a normal challenge shows the other player's level, prestige and a power score, and says if they are stronger or weaker than you. Prestige restarts levels, so the badge alone can mislead.
- **No farming:** when you are far stronger (1.6 times the power), your hits give no XP and a win stays off both records, except in a fair duel.
- **Nobody dies:** the first blow that would kill wins the duel, and the loser is left on half a heart with everything they carried. Only the void or `/kill` really kill (as a forfeit).
- **Duels override PvP rules:** duellists can hurt each other anywhere, even in safe zones, with PvP off, or as guild or party mates. Nobody else can hurt them, and they can't hurt anyone else, until it ends.
- **Forfeits:** walking more than 48 blocks from where the duel started, changing world, logging out or `/duel cancel`.
- **Time limit:** after 3 minutes the duel is a draw.
- **Wagers:** both players must have the wager. It is taken from both when the duel is accepted. The winner gets both stakes in their bank; a draw returns both. Stakes are written to the save while held, so if the server crashes mid-duel they are paid back at the next start. A server stop counts as a draw.
- **Cooldown:** 60 seconds between duels for each player.
- **Records:** wins, losses and draws are kept for `/duel stats` and for the betting odds below.

## Duel events

Staff put two players in front of a crowd, and everyone can bet their own Jewels on the fight. `DuelEvents` runs it, `BetPool` does the betting maths. One event at a time.

### How a fight runs

1. **Setup:** build an arena as a PvP zone, with a safe zone for the stands around or beside it, so spectators can't be hit. Or use the Magic Cup's arena (`/fc quest place cup_arena 24`).
2. **Ask:** `/duelevent start <fighter_a> <fighter_b> [min] [max]`. Both fighters have 60 seconds to accept.
3. **Betting:** `/bet <fighter> <amount>`, for 60 seconds or until staff use `/duelevent fight`. Chat has a button for each fighter, and a boss bar shows both names, the bets and the live odds.
   - **Paying:** each stake is taken at once (bank first, then purse) and written to the save.
   - **Limits:** 100 to 100,000 J for each player unless staff say otherwise.
   - **One side only:** each bettor backs one fighter (no hedging).
   - **Fighters:** they may back themselves but never their opponent, so nobody profits from throwing.
4. **Fight:** betting closes, and the duel starts on fair terms like a Cup fight: no deaths, a 3-minute limit, forfeits.
   - **Where:** the PvP zone both stand in, else the Cup's arena (they are brought in and sent back after), else where they stand if that is within 32 blocks of each other.
   - **Not ready:** a fighter who is in another fight, a realm or has Rune Knights after them is waited for, up to 60 seconds.
5. **Settle:** parimutuel.
   - **Payouts:** the house keeps a cut (5%; `/duelevent cut <percent>`, 0 to 50). The rest of the pool is shared among those who backed the winner, in proportion to their stakes.
   - **A win never loses money:** the cut is never more than the losing bets.
   - **Rounding:** shares round down, and the few leftover Jewels go to the house, so the server never pays out more than came in.
   - **Refunds in full, no cut:** a draw, a staff void, a fighter who backs out, logs out or gives up before the bell, or nobody having backed the winner.
6. **Results:** posted in chat, with the three biggest winners and the fighters' duel records.

### Sign-up sheet

Instead of naming two fighters, staff can let anyone sign up and draw the pairs at random. `SignUpRules` holds the numbers.

1. **Open:** `/duelevent signup` tells everyone how it works before they sign up: random pairs, the even level, the two minutes. It needs the `cup_arena` place.
2. **Sign up:** players type `event join` in public chat (`event leave` takes the name off). The sheet stays open between and during rounds. A muted player's line doesn't count, and logging out takes the name off.
3. **Round:** `/duelround 1`, then 2, up to 5, in order. Two ready players are drawn; each fights once per event.
   - **Even level:** both get Prestige II, level 100 (rank S), automatic stats and four move slots (`EvenLevel`), so health, Mana and speed match too. Armour and item upgrades don't count.
   - **Setup:** two minutes in which the two may change moves anywhere. Bets are open meanwhile, and no other player can fight them.
   - **Backing out:** `/duelevent decline`, a log-out or `/duelevent void` calls the round off. The other fighter stays on the sheet, and staff run the same round again.
4. **Fight:** both are brought to their locker rooms, west and east of the floor, facing it.
   - **Walls:** iron bars close the doorway behind each fighter. An invisible roof (barrier blocks) covers the arena, with a wall down to the parapet. `ArenaWalls` saves what stood there first and puts it back 4 seconds after the round, or at the next start after a crash.
   - **Everyone else:** anyone found inside is moved to the stands. Creative staff and spectators may stay.
5. **End:** after round 5, or when fewer than two names are left, so an odd name sits out. `/duelevent void` with no round on closes the sheet early.

- **Own level:** it is saved with the player before the loan and comes back when the round ends, when they leave, or at their next login. XP earned meanwhile is added then. Moves chosen for the round don't replace the player's own.
- **Locker rooms on another map:** they are looked for 8 blocks past the arena's radius, to the west and east. Staff can set their own with `/fc quest place duel_room_a` and `duel_room_b`. Without any, both start on the floor.

### Champion of the month

`DuelChampions` counts tournament duels: rounds from a sign-up sheet and Magic Cup fights. Fighters staff name with `/duelevent start` and ordinary `/duel` fights don't count, so nobody can farm wins with a friend.

- **When:** each calendar month, in UTC. If the server is off when the month turns, the Champion is crowned at the next start.
- **Who:** the most wins. Between equals, fewer losses, then whoever got there first. A month without duels crowns nobody.
- **Prize:** 500 gems, paid once even if they are offline, and a gold, bold "Champion" before their name in chat, the player list and over their head. They wear it until the next Champion is crowned.
- **Kept:** `/titles` lists "Duel Champion, December 2026" for good.
- **Standings:** `/duelevent champion`.

### Why parimutuel

- **The server can't lose money:** payouts come only from stakes, and nobody needs to set odds by hand.
- **Fair odds:** they move with the crowd, so a favourite pays little and an upset pays a lot.
- **The cut** is a Jewel sink that offsets inflation.

### Safeguards

- **Escrow:** every stake is in the save from the moment it is taken. A crash refunds the whole book at the next start, as duel stakes already do.
- **Staff void:** `/duelevent void` refunds everything when collusion is suspected. Once a fight has been settled it can't be undone.
- **Logging:** every bet is written to Jewel Economy's transaction log through its API.
- **Who can bet:** creative players can't bet. Guild and party mates of a fighter may, but only on that fighter, which stops a crew piling onto a planned loss. The per-player cap keeps any one account from moving the odds alone.
- **Alt accounts:** worth an IP check before big events.

### Later

- **Brackets:** tournaments that run fights in turn, with the book reopening between rounds.
- **Leaderboard:** seasonal, from duel records.
- **Stands:** a spectator-only safe zone flag that blocks fighters from entering.
- **Previews:** odds shown on signs or holograms in the arena.

## City shopkeepers

`TradeShops` opens the trades of every villager tagged `ftshop` (the hub's six shopkeepers) in a window like a villager's: pick a trade on the left, take the item on the right. Taking it pays, from the bank first, then the purse, then carried bills.

- **Stock:** a file in `data/<namespace>/jewel_shops/`, the format Jewel Economy uses, picked by the tag `jewelshop.<namespace>.<file>` or by `"keeper": "<name>"` in the file. A shopkeeper with no file sells their own villager trades, with a gold nugget as 100 J, an ingot as 1,000 J and a block as 10,000 J.
- **Magic items:** `"holder_items": "any"` (Ingrid) or a school's id (Iris: `arcaneguilds:celestial_spirit`) adds the player's own Holder items at `HolderShop`'s prices.
- **Character merchants:** 13 of the merchants from Brightmarch Merchants have a file, named like their entity. Point all placed ones at it with `/tag @e[type=fiorecast:<name>] add jewelshop.arcaneguilds.<name>`. The tag replaces their old trades.
  - Own magic, to mages of that magic only: `erza_scarlet`, `lucy_heartfilia`, `loke`, `cana_alberona`, `alzack_connell`, `bisca_connell`, `bickslow`, `mystogan`.
  - One tavern dish at the draft price (needs Brightmarch Living): `happy`, `jenny_realight`, `mavis_vermillion`, `panther_lily`, `carla`.
  - These files have no `keeper` on purpose: Jenny is also a hub shopkeeper, and a name would replace her stock there.
- **Tests:** `TradeShopTests`, `CharacterShopsTest`. Goods without a price yet are in [shop-prices-draft.md](shop-prices-draft.md).
